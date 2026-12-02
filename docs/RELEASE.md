# Releasing Kadavra (F9.5)

The debug APKs that every push builds (workflow `build`) are signed with a **shared debug key** that is public on purpose
(`app/kadavra-debug.keystore.b64`). They are for testing. A **release** is signed with **your own key**, which never enters
the repository: the build reads it from GitHub secrets or from your machine.

## 1. Make the key (once, keep it forever)

On a computer with Java:

```
keytool -genkeypair -v -keystore kadavra-release.jks -alias kadavra -keyalg RSA -keysize 4096 -validity 36500
```

Choose a strong password. **Keep `kadavra-release.jks` and the password in two safe places** (a password manager and an
offline copy): every later update must be signed with this same key, and a lost key means users can only install a new app
from scratch. Never put the file in the repository (`.gitignore` already refuses `*.jks` and `*.keystore`).

## 2. Give it to GitHub

```
base64 -w0 kadavra-release.jks > kadavra-release.jks.b64      # on macOS: base64 -i kadavra-release.jks
```

Repository → Settings → Secrets and variables → Actions → New repository secret, four times:

| Secret | Value |
|---|---|
| `KADAVRA_RELEASE_KEYSTORE_B64` | the content of `kadavra-release.jks.b64` |
| `KADAVRA_RELEASE_STORE_PASSWORD` | the keystore password |
| `KADAVRA_RELEASE_KEY_ALIAS` | `kadavra` (the alias above) |
| `KADAVRA_RELEASE_KEY_PASSWORD` | the key password (the same as the store password if you were not asked for another) |

Then delete `kadavra-release.jks.b64`.

## 3. Build it

Either Actions → **release** → Run workflow, or push a tag that matches the version (`versionName` in
`app/build.gradle.kts`), for example `v1.0.0`. The workflow runs the unit tests, builds the release APK, checks that it is
signed and **not** with a debug key, and uploads `Kadavra-<version>.apk`, its SHA-256 and the certificate printout as an
artifact (kept 30 days). It does not publish anything: attach those files to a GitHub release yourself when you want.

On your own machine instead: put the four values in `~/.gradle/gradle.properties` (with `KADAVRA_RELEASE_KEYSTORE=/path/to/
kadavra-release.jks` in place of the base64) and run `gradle assembleRelease`.

## 4. Check it on a clean phone

1. A phone (or a second user profile) without Kadavra: install `Kadavra-<version>.apk`. It must install and open.
2. `sha256sum Kadavra-<version>.apk` equals the `.sha256` file.
3. Install the next release over it: it must update without uninstalling (same key).

**From the debug builds to the release:** the two are signed with different keys, so Android will not install one over
the other. Before switching, save your work: Projects → export each project (a .kadavra file); then uninstall the debug
app, install the release, and import the projects.

## 5. Where to publish

- **GitHub releases**: the files from step 3.
- **F-Droid**: needs the project's licence to be a free-software licence stated in a `LICENSE` file (still to be chosen);
  the store texts are already in `fastlane/metadata/android/en-US/`. F-Droid builds from the source with its own key
  unless the build is made reproducible; the inclusion request is opened at gitlab.com/fdroid/rfp.
- **Google Play** (optional): a developer account, an app bundle (`gradle bundleRelease`), this repository's
  `PRIVACY.md` as the privacy policy, and in the Data safety form: no data collected or shared.
