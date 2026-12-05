# Signing

**Debug builds (what you install while testing)** use `app/debug.keystore`, committed on purpose. Every build, on any machine,
has the same signature, so a new APK installs over the old one without uninstalling.

**Google Play upload builds** are signed with your *upload key* (kept outside the repository). Use Play App Signing: Google keeps the
real app-signing key and you only keep the upload key.

1. In the GitHub repository: Settings > Secrets and variables > Actions > environment `release`, add
   `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`, `RELEASE_STORE_PASSWORD`.
2. Actions > "Play bundle" > Run workflow. Download the `.aab` from the run and upload it in Play Console.
3. Locally: `RELEASE_KEYSTORE=/path/upload-keystore.jks RELEASE_KEY_ALIAS=upload RELEASE_KEY_PASSWORD=... RELEASE_STORE_PASSWORD=... ./gradlew :app:bundleRelease`

Never commit the upload keystore or its passwords. If it is lost, Google can reset the upload key (Play Console > App integrity).
Do not publish a debug-signed build: Play rejects it.
