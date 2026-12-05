# Roadmap (all current features, in phases)

Phase 1 (done): foundation - connect (saved / mDNS / manual), remote keys, send files.
Phase 2 (done, untested on a TV): install APK / split APKs / .apks .xapk .apkm bundles; Apps tab (turn apps off, Restore for exactly what
this app turned off, core system apps protected); persistent transfer log; Arabic typing through a helper that runs on the TV
(the app pushes its own APK once and runs `app_process ... TextInjector`; needs Android 11+ style shell access and may fail on some TVs).

Phase 3 (done, untested on a TV): Android 11+ pairing (own SPAKE2), favorites, send speed / time left / SHA-256 check,
Tweaks tab (Private DNS with automatic rollback, faster animations, clear caches, screenshot to the phone, list of trusted ADB keys), About with privacy links.

Phase 4 (done, untested on a TV): suggested debloat lists (cleanyourtv, downloaded on demand and reviewed by the user), per-app Restore history,
remote "My apps" dock, Report a problem (prefilled GitHub issue), first-run welcome screen, more unit tests.

Phase 5 (done, untested on a TV): fixed debug signing key (updates install over each other), TV tab with live RAM / storage / screen / load / uptime,
Arabic typing through a screen-less keyboard that the app installs on the TV (replaces the earlier injection attempt, which Android ignores).

## Still missing compared with the old (GPL) app
- Default launcher switch, connected devices list, removing a trusted key from inside the app, TV/streaming-stick icons per device type

## Next steps, in order
1. **Pairing (Android 11+)** - DONE, untested on a TV: our own Apache-2.0 SPAKE2 (checked against RFC 8032 curve vectors and Alice/Bob agreement in unit tests)
   plugged in under Kadb's pairing code. Verify on a real TV; if Kadb's call into the SPAKE2 classes differs, see docs/PAIRING.md.
2. **Debloat lists.** Optional curated lists (cleanyourtv, MIT) layered on the Apps tab, shown for review before applying.
3. **Tweaks, Who has access, Connected devices, favorites.**
4. **Hardening of phase 2** after real-TV testing (install edge cases, helper on Android 14+).
5. **Ads (AdMob).** Bottom banner on non-critical screens, one dismissible interstitial after a finished transfer, UMP consent,
   then update the privacy policy, website and Play "Data safety" form (ads + advertising ID).
6. **Release.** Enable R8, unit tests, signed AAB, Play listing.

## Unverified (cannot be built in the authoring environment)
- Kadb call signatures (`Kadb.create`, `push`, `shell`, `KadbCert.configure`) were taken from the previous app's usage of Kadb 2.1.5.
- Kadb may reference spake2 classes at class-load time; if the app crashes on first connect with a missing-class error, add a
  stub `Pairing`-free build of Kadb or keep R8 off and report the stack trace.
