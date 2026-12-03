# Google Play — Data safety form answers

Play Console → App content → Data safety. These answers match the code (version 2.0.0-alpha1: no analytics/ads/accounts; data stays on the phone and the user's own TV; the only internet requests are the optional public debloat-list downloads from GitHub (api.github.com, raw.githubusercontent.com) when the user taps "Find a list for my TV"; links open in the browser; a problem report is a GitHub page the user posts themselves).

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | n/a (nothing collected) |
| Do you provide a way for users to request that their data is deleted? | n/a (nothing collected); data is local — uninstall or clear storage |
| Data shared with third parties | **None** |
| Ads | **No ads** |

Why "No" is accurate: Play defines "collect" as transmitting data off the device to you or a third
party. Files, commands and device info go only to the user's own TV on their LAN, at their request;
the ADB key, TV list, history and transfer log never leave the phone.

If you ever add crash reporting, analytics or an update server, this form and docs/privacy-policy.html
must be updated first.

## Other App content declarations
- **Privacy policy URL:** `https://belalmomani.github.io/GitHubPages/momani-smart-transfer/privacy-policy.html`
  (site repo belalmomani/GitHubPages → Settings → Pages → Deploy from branch → `main` / root).
- **Ads:** No.
- **Target audience:** 18+ (or 13+). Not "designed for children".
- **News app / Health / Financial / Government:** No.
- **App access:** all functionality is available without login. Tell the reviewer it needs an Android TV
  (or Google TV) on the same Wi-Fi with Developer options → Wireless debugging on. See REVIEWER-NOTES below.
- **Content rating (IARC questionnaire):** utility app, no violence/sex/gambling/user-generated content → expect "Everyone".
- **Permissions declaration:** none of the restricted permissions are used (no SMS, call log, location,
  all-files access, accessibility, install packages, VPN).
- **Government / financial / health features:** none.
- **Category:** Tools. **Tags:** Utilities / Remote control.

## Reviewer notes (paste in "App access" instructions)
> Momani Smart Transfer is a utility that manages the user's own Android TV from the phone over the local
> network using ADB (Wireless debugging), after the user pairs the phone with the TV through the TV's
> own approval prompt. It does not run any shell on the phone, install anything on the phone, or
> access other apps' data. No login is required. Without a TV on the same Wi-Fi the app shows
> its welcome, scan and "no TV found" screens. A short demo video is at: <ADD YOUR VIDEO LINK>.
> Debloat disables (never uninstalls) packages the user reviews and confirms first, with a one-tap Restore.

- **Data deletion page (optional but recommended):** `https://belalmomani.github.io/GitHubPages/momani-smart-transfer/delete-data.html`


> Version 2 has no ads yet. When AdMob is added, change: Ads = Yes; Data collected = Device or other IDs (advertising ID), for Advertising; shared with Google; and update the privacy policy.
