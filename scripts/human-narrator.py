"""Validate and prepare individually reviewed human recordings without changing religious text."""
import argparse
import hashlib
import json
import re
import subprocess
import unicodedata
from pathlib import Path
from narrator import ROOT, catalog

ASSETS = ROOT / "app/src/main/assets/human-narrator"
MANIFEST = ROOT / "scripts/human-narrator-approved.json"
RECITERS = {"أحمد النفيس", "بدر النفيس", "قارئ من التسجيلات المقدمة"}
RECITER_LABELS = ASSETS / "reciters.json"

def normalized_transcript(value):
    # Ignore punctuation and vowel diacritics, never reorder or replace letters.
    text = unicodedata.normalize("NFKC", value).replace("ـ", "").replace("ٱ", "ا")
    return "".join(c for c in unicodedata.normalize("NFD", text) if c.isalpha())


def validate():
    """Only explicit reviewed, rights-cleared recordings can enter the APK."""
    approved = json.loads(MANIFEST.read_text())
    known = catalog()
    actual = {p.stem: p for p in ASSETS.glob("*.m4a")}
    labels = json.loads(RECITER_LABELS.read_text()) if RECITER_LABELS.exists() else {}
    if labels != {k: v.get("reciter") for k, v in approved.items()}:
        raise ValueError("Reciter labels must match reviewed manifest")
    if set(actual) != set(approved):
        raise ValueError("Human recordings must exactly match the reviewed manifest")
    for key, record in approved.items():
        if key not in known or not re.fullmatch(r"[a-f0-9]{64}", key):
            raise ValueError("Unknown or changed text hash: " + key)
        if record.get("reciter") not in RECITERS or record.get("reviewed_text_sha256") != key:
            raise ValueError("Wrong reciter or unmatched text: " + key)
        for field in ("source", "reviewer", "redistribution_permission"):
            if not isinstance(record.get(field), str) or not record[field].strip():
                raise ValueError(f"Missing {field}: {key}")
        if record.get("verification") == "automated_exact":
            transcript = record.get("transcript")
            if not isinstance(transcript, str) or not normalized_transcript(transcript) or normalized_transcript(transcript) != normalized_transcript(known[key]["text"]):
                raise ValueError("Automated transcript does not match text: " + key)
        if hashlib.sha256(actual[key].read_bytes()).hexdigest() != record.get("audio_sha256"):
            raise ValueError("Audio hash mismatch: " + key)
    print(f"{len(actual)} human recordings approved")


def cut(source, candidates, out, clean=False):
    """Cut draft clips by verified or proposed time bounds; never publishes them."""
    out.mkdir(parents=True, exist_ok=True)
    records = json.loads(candidates.read_text())
    known = catalog()
    for item in records:
        key = item["text_sha256"]
        start, end = float(item["start"]), float(item["end"])
        if key not in known or not 0 <= start < end or end - start > 240:
            raise ValueError(f"Invalid candidate {item}")
        target = out / (key + ".m4a")
        command = ["ffmpeg", "-v", "error", "-y", "-ss", str(start), "-i", str(source),
                   "-t", str(end-start), "-map", "0:a:0", "-vn"]
        if clean:
            # Gentle rumble removal, bounded noise reduction, consistent level.
            # No speed, pitch, silence deletion, voice cloning or word replacement.
            command += ["-af", "highpass=f=65,afftdn=nr=5:nf=-45:tn=1,loudnorm=I=-18:TP=-1.5:LRA=11",
                        "-ar", "44100"]
        command += ["-c:a", "aac", "-b:a", "96k", "-movflags", "+faststart", str(target)]
        subprocess.run(command, check=True)
    print(f"{len(records)} candidate cuts (not approved)")


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("command", choices=["validate", "cut"])
    p.add_argument("--source", type=Path)
    p.add_argument("--candidates", type=Path)
    p.add_argument("--out", type=Path)
    p.add_argument("--clean", action="store_true", help="Apply gentle draft audio cleanup; listen before approval")
    a = p.parse_args()
    if a.command == "validate":
        validate()
    else:
        cut(a.source, a.candidates, a.out, clean=a.clean)
