# Arabic narrator options — December 2026

Purpose: improve intelligibility and naturalness without a paid dependency or exposing service keys. The following candidates are evaluated from published documentation, not measured on the target Redmi.

| Candidate | Cost and constraints | Role |
|---|---|---|
| [Nabra-82M](https://huggingface.co/oddadmix/Nabra-82M-v0.1) / [Sherpa-ONNX conversion](https://huggingface.co/marwanelamami/nabra-82m-sherpa-onnx) | Apache-2.0 model card; diacritized MSA input; one female voice; 57 MB INT4 conversion | First offline neural prototype to audition, subject to runtime/model license and Arabic phonemizer compatibility checks. |
| [Piper Arabic kareem](https://github.com/rhasspy/piper-samples/blob/master/samples/ar/ar_JO/kareem/medium/MODEL_CARD) | Local male voice; training-data license must be reviewed before redistribution | Compare with Nabra on Android. |
| [Azure Speech F0](https://azure.microsoft.com/en-us/pricing/details/speech/) | 500,000 neural characters/month, account and service limits | Optional offline asset production after cost and redistribution terms checks. |
| [Google Cloud Chirp 3 HD](https://cloud.google.com/text-to-speech/pricing) | 1 million free characters per month; billed beyond allowance | Compare exported samples; do not add live paid API to APK. |
| [ElevenLabs](https://elevenlabs.io/pricing) | 10,000 credits/month free; commercial license on paid plans | Personal audition/demo, not a free production distribution dependency. |

Do not treat synthetic narration as Qur'an recitation. For verses and adhkar prefer independently checked human recordings with explicit redistribution rights; preserve text, tashkeel, source and repeat count. AI voices can make pronunciation errors. Test the same vocalized Arabic sample on the target device before choosing a neural engine.

Acceptance checks: pronunciation of ع/ح/ق, short vowels, shadda, pause placement; startup time, memory, offline playback, stop/repeat, source attribution. Do not publish generated religious readings without human review. Keep the existing Android offline voice as fallback.

## Online narration and saved audio
- The Android setting is opt-in. The selected text is sent to the installed speech engine only when online narration is enabled and a user plays it.
- Select an Arabic network voice using Android's supported Voice API; synthesize a complete WAV to a temporary file, validate it, and move it into a private, non-backed-up bounded cache. Subsequent plays use the saved WAV. On failure or unavailable internet, use only an installed offline Arabic voice.
- The [Nabra MSA public demo](https://huggingface.co/spaces/oddadmix/Nabra-82M-Demo) is linked for listening and comparison. It is not a production API and is not the Android network voice. A dedicated Nabra model integration needs its own tested Arabic G2P pipeline and inference runtime/hosting.
- Human recordings remain first choice when available. No claimed perfect pronunciation or theological review of synthetic audio.
