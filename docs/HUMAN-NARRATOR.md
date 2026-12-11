# Individual human adhkar recordings

Selected human readers: أحمد النفيس and بدر النفيس (when identified by the supplied file). Other supplied recordings retain a neutral label unless their reader is confirmed. His original morning and evening recordings
are available on his verified channel:
- https://www.youtube.com/watch?v=fD4uDIoCn3M
- https://www.youtube.com/watch?v=rQnNno3Do60

The application plays a reviewed clip for its **exact** vocalized text, regardless
of the source recording's order. No full-section recording is assigned to an
individual dhikr. Counts remain in the existing application data, and a clip should
usually contain one complete rendition.

The owner supplied the two full source recordings. Before publishing any binary,
listen to the proposed cut, compare every word with the app text, verify the
speaker, and document redistribution permission from the rights holder. Do not
silently use another voice or relabel synthetic speech as a human recording.

- Candidates are a JSON array with `text_sha256`, `start` and `end` (seconds).
- Run `python3 scripts/human-narrator.py cut --source FILE --candidates JSON --out DRAFTS`.
- Add `--clean` for conservative rumble/noise filtering and level normalization.
  This is a draft-only operation; compare with the original for consonants,
  breaths and natural decay, and keep the original if filtering damages it.
- After checking the audio and rights, move the file to
  `app/src/main/assets/human-narrator/<text_sha256>.m4a` and record `reciter`,
  `source`, `reviewer`, `redistribution_permission`, `reviewed_text_sha256`, and
  `audio_sha256` in `scripts/human-narrator-approved.json`.
- Run `python3 -B scripts/human-narrator.py validate` before commit.
- Human recordings take priority over other audio only when a matching asset exists.

The owner confirmed permission to redistribute the supplied recordings on 2026-12-11. Each asset retains source and permission metadata; automated exact-transcript checks are explicitly labeled, not treated as human review. Pronunciation and vowel marks still require listening review. The APK uses reciters.json to display the actual attribution.
