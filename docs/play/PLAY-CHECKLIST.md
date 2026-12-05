# Play submission checklist

- [ ] `./gradlew :app:assembleDebug` builds and the app connects to a real TV (see docs/ROADMAP.md, "Unverified")
- [ ] Run the **Play bundle** workflow for the signed .aab (needs the RELEASE_* secrets; see docs/SIGNING.md)
- [ ] Privacy policy URL: https://belalmomani.github.io/GitHubPages/momani-smart-transfer/privacy-policy.html (update the site text to match this version)
- [ ] Data safety form: see DATA-SAFETY.md. If AdMob is added: ads = Yes, collects Device or other IDs (advertising ID), shared with Google
- [ ] Store listing from STORE-LISTING.md; real phone screenshots without other companies' logos; icon + feature graphic in docs/play/assets
- [ ] New personal developer account: closed test with 12+ testers for 14 continuous days before production
- [ ] Re-check current Google Play Developer Program Policies and Android developer verification requirements
- [ ] Ads rules when added: no interstitial during transfers or remote use, always dismissible, UMP consent for the EU
