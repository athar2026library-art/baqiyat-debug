# Male Arabic narrator

The fixed voice is synthetic `sm3` (male storytelling voice), from
[oddadmix/tiny-voca-arabic-v2.1](https://huggingface.co/oddadmix/tiny-voca-arabic-v2.1)
(Apache-2.0). [Original sample](https://huggingface.co/oddadmix/tiny-voca-arabic-v2.1/resolve/main/samples/sm3-0.wav).
No paid API or phone synthesis is needed for reviewed clips. GitHub Actions downloads the model
and creates review drafts; the app only reads approved MP3 files already packaged in its assets.

1. Open Actions → Male Arabic narrator → latest generation → artifact `male-narrator-review`.
2. Listen to every selected MP3 with a qualified Arabic reviewer, comparing its exact text,
   source, and `read_text` in manifest.json. Verify redistribution rights; the model is
   Apache-2.0 and requires synthetic speech disclosure. Do not approve Quran recitation,
   incomplete quotes, incorrect vocalization, altered words or unsuitable recordings.
3. Run the workflow manually on main, setting the successful draft run ID and
   `reviewed_hashes` to a JSON object mapping each reviewed text hash to its audio_sha256.
   The job verifies both hashes and commits the MP3 plus manifest directly to main.
4. Future APK builds include approved audio automatically. Identified Quran texts are excluded
   from generation; use appropriate verified human recitation. The app does not silently
   use the device's arbitrary (possibly female) speech voice for religious content.
   New/custom AI answers not matching an approved asset show a clear unavailable message.

Existing human recording links retain priority. A text change invalidates its audio key.
No sample or religious recording is considered approved just because generation succeeded.
