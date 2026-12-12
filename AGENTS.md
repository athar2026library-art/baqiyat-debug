# Baqiyat (الباقيات) repository instructions

- Standing owner authorization (2026-12-12): after every requested or appropriate in-scope code change, review the diff, run relevant tests/checks, and push verified changes directly to the repository's `main` branch immediately. Do not ask the owner for routine push approval again. If a platform requires separate authorization, report that requirement honestly.
- Do not push known broken changes; do not force-push or overwrite concurrent changes. Inspect upstream changes before pushing.
- Do not build or deliver a separate APK unless the owner explicitly requests one; normal CI validation may compile the app.
- If a check, build, authentication, or push fails, report it accurately and preserve the work; do not claim a successful release or device test.
- Do not bundle paid API keys or depend on a paid narration service without the owner's approval.
- Keep religious text and source attributions unchanged. Label synthetic speech distinctly from human recitation, and verify audio/text matching and redistribution rights before shipping recordings.
