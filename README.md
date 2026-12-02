# Momani Smart Transfer

Control an Android TV from your phone over Wi-Fi: remote and file transfer today; app install, debloat, tweaks and more on the roadmap.
Arabic and English. **Apache-2.0.**

Version 2 is a new implementation (see `docs/PROVENANCE.md`). The earlier GPL-3.0 fork of Tellyscope is preserved in this repository's
history under the tag `legacy-gpl-1.0` (create it before replacing the files: `git tag legacy-gpl-1.0 && git push origin legacy-gpl-1.0`).

- Build: `./gradlew :app:assembleDebug` (JDK 17+, Android SDK 37)
- Roadmap and known gaps: `docs/ROADMAP.md`
- Play submission: `docs/play/`

> The Android module lives in `momani-app/` (Gradle module `:app`). If your repository still has the old `app/`, `adb/`, `cli/` folders, delete them: see `CLEAN-OLD-FILES.txt`.
