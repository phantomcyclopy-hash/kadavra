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
- **F-Droid**: not possible as things stand — F-Droid takes only free-software apps, and Kadavra's `LICENSE` (1.6.0)
  reserves all rights to Numinal.
- **Google Play**: see section 6.

## 6. Google Play (1.5.7)

The app is ready for it: it targets Android 16 (API 36, which Google Play asks of new apps and updates since 31 August 2026),
it has no native code (so the 16 KB page rule does not concern it), and the **release** workflow (step 3) now uploads,
beside the APK, **`Kadavra-<version>.aab`** — the app bundle Google Play takes — signed with the same key and checked not
to be a debug key.

1. **The key.** The key of step 1 becomes the **upload key**. In Play Console, keep **Play App Signing** on (the default):
   Google keeps the key that signs what users install; you sign only what you upload. If the upload key is ever lost,
   Google can replace it (Play Console → Test and release → App integrity).
2. **The account.** A Play Console developer account (a one-time fee). A **personal** account created after
   13 November 2023 must, before its first app goes to everyone, run a **closed test with at least 12 testers opted in
   for 14 days in a row**, then apply for production access (Play Console asks a few questions about the test). An
   organisation account does not have this step but needs the organisation verified.
3. **Create the app**: name *Kadavra*, default language English (United States), app (not game), and **free or paid** —
   a choice still open (1.6.0). Google Play lets a paid app become free, never a free app become paid: an app published
   free stays free (a new app with another ID would be needed). A paid app needs a payments profile in Play Console
   first, and its price is set per country.
4. **App content** (Play Console → Policy → App content):
   - **Privacy policy**: the public link to `PRIVACY.md` in this repository.
   - **Ads**: no ads.
   - **App access**: everything is available without an account.
   - **Data safety**: no data collected, no data shared (the app has no internet permission). The microphone is used
     only to record into the project on the phone.
   - **Content rating**: the questionnaire (a tool for making music: no violence, no user-to-user content, no in-app
     purchases).
   - **Target audience**: adults or 13+ (not designed for children).
5. **Store listing** — everything is in `fastlane/metadata/android/en-US/`: `title.txt`, `short_description.txt`,
   `full_description.txt`, and in `images/`: `icon.png` (512 × 512), `featureGraphic.png` (1024 × 500), and
   `phoneScreenshots/` (800 × 1600: Google Play wants the long side at most twice the short one, so the emulator's shots
   are padded at the sides). `tools/store/make_art.py` draws the icon and the feature graphic again from the launcher
   icon. Category: Music & Audio.
6. **Upload**: Test and release → Testing → **Closed testing** → create a release → upload `Kadavra-<version>.aab`, the
   release notes from `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`. Add the testers (an email list or a
   Google Group) and send them the opt-in link. After the 14 days: apply for production, then promote the release.
7. **Every update**: raise `versionCode` (the version scripts do), run the release workflow, upload the new `.aab`.

