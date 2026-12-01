# Roadmap (all current features, in phases)

Phase 1 (done): foundation - connect (saved / mDNS / manual), remote keys, send files.
Phase 2 (done, untested on a TV): install APK / split APKs / .apks .xapk .apkm bundles; Apps tab (turn apps off, Restore for exactly what
this app turned off, core system apps protected); persistent transfer log; Arabic typing through a helper that runs on the TV
(the app pushes its own APK once and runs `app_process ... TextInjector`; needs Android 11+ style shell access and may fail on some TVs).

## Next steps, in order
1. **Pairing (Android 11+).** Kadb's pairing needs spake2-java (GPL-3.0), which is excluded here. Options:
   (a) ask the spake2-java author for an Apache-2.0/MIT licence; (b) write a SPAKE2 (Ed25519, AOSP-compatible) implementation
   behind `adb/Pairing.kt` and verify it against real TVs. Until then the app only connects to already-authorised TVs.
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
