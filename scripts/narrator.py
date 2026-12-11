"""Generate review-only speech, and import explicitly reviewed audio into Android assets."""
import argparse
import hashlib
import json
import re
import shutil
import subprocess
import sys
import unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "app/src/main/java/com/example/data"
ASSETS = ROOT / "app/src/main/assets/narrator"
APPROVALS = ROOT / "scripts/narrator-approved.json"
MODEL = "oddadmix/tiny-voca-arabic-v2.1"
FRONTEND = "oddadmix/tiny-voca-arabic-v2"
VOICE = "sm3"
PREVIEW = "مَرْحَبًا بِكَ فِي تَطْبِيقِ الْبَاقِيَاتِ. هَذِهِ مُعَايَنَةٌ لِجَوْدَةِ الصَّوْتِ الْعَرَبِيِّ."
ENTRY = re.compile(r'Zekr\(\s*(?:id\s*=\s*)?(\d+)\s*,\s*(?:text\s*=\s*)?("(?:[^"\\]|\\.)*")\s*,\s*(?:source\s*=\s*)?("(?:[^"\\]|\\.)*")')
MARKS = set("\u064b\u064c\u064d\u064e\u064f\u0650\u0651\u0652\u0670")


def digest(data):
    return hashlib.sha256(data).hexdigest()


def key(text):
    return digest(unicodedata.normalize("NFC", text).encode())


def catalog():
    rows = {}
    seen = set()
    for path in sorted(DATA.glob("*AzkarData.kt")) + [DATA / "HisnAlMuslimData.kt"]:
        for match in ENTRY.finditer(path.read_text()):
            ident, text, source = match.groups()
            ident, text, source = int(ident), json.loads(text), json.loads(source)
            if ident in seen:
                raise ValueError(f"duplicate id {ident}")
            seen.add(ident)
            row = rows.setdefault(key(text), {"text": text, "ids": [], "sources": [], "excluded": False})
            row["ids"].append(ident)
            row["sources"].append(source)
            # Do not synthesize identified Quran passages or visibly incomplete excerpts.
            row["excluded"] |= bool(re.search(r"القرآن|سورة|آية|المعوذات|[۝…]|\.\.\.", source + " " + text))
    if len(seen) < 350:
        raise ValueError(f"unexpected catalog size: {len(seen)}")
    rows[key(PREVIEW)] = {"text": PREVIEW, "ids": [], "sources": ["preview"], "excluded": False}
    return rows


def preserve_marks(original, predicted):
    """Fill missing marks only; refuse changed Arabic letters or word boundaries."""
    def parse(value):
        pairs = []
        for char in unicodedata.normalize("NFC", value):
            if char in MARKS and pairs:
                pairs[-1][1].add(char)
            else:
                pairs.append([char, set()])
        return pairs
    src, dst = parse(original), parse(predicted)
    if [p[0] for p in src] != [p[0] for p in dst]:
        return original
    vowels = MARKS - {"\u0651", "\u0670"}
    result = []
    for (char, given), (_, guessed) in zip(src, dst):
        if given & vowels:
            guessed -= vowels | {"\u0651"}
        result.append(char + "".join(sorted(given | guessed)))
    return unicodedata.normalize("NFC", "".join(result))


def generate(out):
    import numpy as np
    import imageio_ffmpeg
    import onnxruntime as ort
    from huggingface_hub import snapshot_download
    frontend = snapshot_download(FRONTEND, repo_type="space", revision="e342d3b297215bb3d56c01e2f0f63a13406dea72",
                                 allow_patterns=["tiny_voca_ar/*", "catt_tashkeel/*"])
    sys.path.insert(0, frontend)
    from tiny_voca_ar import arabic_frontend as af, text as frontend_text
    from tiny_voca_ar.numbers import expand_numbers
    original_diacritize = af.diacritize
    def protected(phrases):
        return [preserve_marks(p, d) for p, d in zip(phrases, original_diacritize(phrases))]
    af.diacritize = protected
    model = Path(snapshot_download(MODEL, revision="a0e332b4db8adc2d7f6119116dcf8d87a620238c", allow_patterns=["onnx/*"]))
    meta = json.loads((model / "onnx/model.json").read_text())
    voice = meta["voices"].index(VOICE)
    if voice != 5:
        raise ValueError("unexpected male voice index")
    rate = meta["sample_rate"]
    options = ort.SessionOptions()
    options.intra_op_num_threads = 2
    session = ort.InferenceSession(str(model / "onnx/model.onnx"), options, providers=["CPUExecutionProvider"])
    out.mkdir(parents=True, exist_ok=True)
    records = {}
    failed = []
    for sha, row in catalog().items():
        if row["excluded"]:
            records[sha] = {**row, "status": "excluded"}
            continue
        try:
            raw = row["text"].replace("ﷺ", "صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ").replace("ـ", "")
            raw = re.sub(r"[,،؛:]", r"\g<0> ", raw)
            raw = expand_numbers(raw)
            chunks = re.split(r"(?<=[.!?؟،؛])\s+", raw.strip())
            waves, spoken = [], []
            def read(piece):
                if not piece.strip():
                    return
                phones = frontend_text.phonemize(piece)
                if len(phones.ids) > min(480, meta["max_tokens"] - 12):
                    words = piece.split()
                    if len(words) < 2:
                        raise ValueError("overlong token")
                    mid = len(words) // 2
                    read(" ".join(words[:mid]))
                    read(" ".join(words[mid:]))
                    return
                one = lambda n: np.array([n], dtype=np.float32)
                audio, _ = session.run(None, {"tokens": np.array([phones.ids], dtype=np.int64),
                    "stress": np.array([phones.stress], dtype=np.int64), "voice": np.array([voice], dtype=np.int64),
                    "speed": one(0.9), "pitch_shift": one(0), "pitch_range": one(0.85)})
                wav = np.asarray(audio[0], dtype=np.float32).reshape(-1)
                if not len(wav) or not np.isfinite(wav).all() or np.abs(wav).max() < 0.001:
                    raise ValueError("empty or invalid audio")
                waves.extend([wav, np.zeros(int(rate * .15), dtype=np.float32)])
                spoken.extend(phones.diacritized)
            for chunk in chunks:
                read(chunk)
            audio = np.concatenate(waves[:-1])
            audio *= .85 / np.abs(audio).max()
            target = out / (sha + ".mp3")
            subprocess.run([imageio_ffmpeg.get_ffmpeg_exe(), "-hide_banner", "-loglevel", "error", "-y", "-f", "f32le",
                            "-ar", str(rate), "-ac", "1", "-i", "pipe:0", "-codec:a", "libmp3lame",
                            "-b:a", "64k", str(target)], input=audio.astype("<f4").tobytes(), check=True)
            records[sha] = {**row, "status": "draft", "read_text": spoken,
                            "audio_sha256": digest(target.read_bytes()), "seconds": round(len(audio) / rate, 2)}
        except Exception as exc:
            failed.append(sha)
            records[sha] = {**row, "status": "failed", "error": str(exc)}
    (out / "manifest.json").write_text(json.dumps({"model": MODEL, "voice": VOICE,
        "records": records}, ensure_ascii=False, indent=2))
    print(f"Generated {sum(r['status']=='draft' for r in records.values())} drafts; {len(failed)} failures")
    if failed:
        raise SystemExit(1)


def approved():
    return json.loads(APPROVALS.read_text())


def validate():
    rows = catalog()
    approvals = approved()
    actual = {p.stem: p for p in ASSETS.glob("*.mp3")}
    if set(actual) != set(approvals):
        raise ValueError("asset files and reviewed manifest must match exactly")
    for sha, path in actual.items():
        if sha not in rows or rows[sha]["excluded"] or digest(path.read_bytes()) != approvals[sha]:
            raise ValueError(f"stale, excluded or unapproved audio: {sha}")
    print(f"{len(rows)} distinct texts; {len(actual)} reviewed recordings bundled")


def publish(draft):
    rows = catalog()
    manifest = json.loads((draft / "manifest.json").read_text())
    if manifest["model"] != MODEL or manifest["voice"] != VOICE:
        raise ValueError("unexpected model or voice")
    approvals = approved()
    if not approvals:
        raise ValueError("No explicitly reviewed recordings in narrator-approved.json")
    ASSETS.mkdir(parents=True, exist_ok=True)
    for sha, audio_hash in approvals.items():
        if not re.fullmatch(r"[a-f0-9]{64}", sha) or sha not in rows or rows[sha]["excluded"]:
            raise ValueError("invalid or excluded text hash")
        existing = ASSETS / (sha + ".mp3")
        if existing.is_file() and digest(existing.read_bytes()) == audio_hash:
            continue
        item = manifest["records"][sha]
        source = draft / (sha + ".mp3")
        if item["status"] != "draft" or key(item["text"]) != sha or item["audio_sha256"] != audio_hash or digest(source.read_bytes()) != audio_hash:
            raise ValueError(f"review hash mismatch: {sha}")
        shutil.copyfile(source, existing)
    validate()


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("command", choices=["validate", "generate", "publish"])
    parser.add_argument("--draft", type=Path, default=Path("narrator-drafts"))
    args = parser.parse_args()
    {"validate": validate, "generate": lambda: generate(args.draft),
     "publish": lambda: publish(args.draft)}[args.command]()
