# Play submission checklist

- [ ] Build passes: `./gradlew build` (CI), then run the **Play bundle** workflow to get the signed .aab
- [x] Launcher icon replaced (adaptive icon in app/src/main/res/drawable-nodpi + gradient background). Play icon + feature graphic: docs/play/assets
- [ ] Privacy policy URL set (Store settings and Data safety): https://belalmomani.github.io/GitHubPages/momani-smart-transfer/privacy-policy.html
- [ ] Data safety form filled as in DATA-SAFETY.md; content rating questionnaire; target audience 18+ (not for children)
- [ ] Store listing from STORE-LISTING.md. No other companies' logos or brand names in the title, icon, screenshots or feature graphic
- [ ] Screenshots from the real app (phone), without YouTube/Netflix/Google logos on screen
- [ ] "App access" notes + short demo video link (see DATA-SAFETY.md, Reviewer notes)
- [ ] New personal developer account (created after 13 Nov 2023): closed test with 12+ testers for 14 continuous days, then apply for production
- [ ] Re-check the current Developer Program Policies and Android developer verification requirements before submitting
- [ ] Keep: NOTICE, LICENSE and the "based on Tellyscope" credit; source code stays public (GPL-3.0)

Already handled in this build: no self-update check, no ads/analytics, Private DNS described neutrally (no ad-blocking claims),
Debloat reviewable and reversible, ADB helper code bundled in the app (nothing executable is downloaded).
