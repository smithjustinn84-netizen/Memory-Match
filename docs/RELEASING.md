# Releasing

## Android: Play internal testing

[`release-android.yml`](../.github/workflows/release-android.yml) builds a signed release bundle and uploads it to the **internal** track. It runs when a `v*` tag is pushed (`v1.0.1`) or by hand from the Actions tab.

- **versionCode** is `github.run_number + 1`, so every upload is higher than the last. Local builds stay at 1.
- **versionName** comes from `androidApp/build.gradle.kts`; bump it there before tagging.
- The bundle and the R8 `mapping.txt` are kept as a run artifact for 30 days; the mapping is also sent to Play for deobfuscated crash reports.
- Without the keystore variables, the release build is unsigned, so local and CI builds need no secrets.

### One-time setup

1. **Upload key.** Create it once and keep a backup outside the repo (`*.jks` is gitignored):

   ```bash
   keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
   ```

   Enrol in Play App Signing so Google holds the app signing key and this is only the upload key (it can be reset if lost).

2. **Create the app in Play Console** with package `io.github.smithjustinn.androidApp`, and upload the first bundle by hand (the API cannot create an app). Until the app's first release is published, run the workflow by hand with status `draft`.

3. **Service account.** In Google Cloud, create a service account and a JSON key. In Play Console, Users and permissions, invite its email with release permissions for this app.

4. **GitHub.** In the repository settings, create an environment named `play-internal` (add yourself as a required reviewer if every upload should wait for approval) and these secrets in it:

   | Secret | Value |
   | :--- | :--- |
   | `UPLOAD_KEYSTORE_BASE64` | `base64 -i upload.jks` |
   | `UPLOAD_KEYSTORE_PASSWORD` | keystore password |
   | `UPLOAD_KEY_ALIAS` | `upload` (or the alias you chose) |
   | `UPLOAD_KEY_PASSWORD` | key password |
   | `PLAY_SERVICE_ACCOUNT_JSON` | contents of the service-account JSON key |

### Before a public release

`admob_app_id` in `androidApp/src/main/res/values/strings.xml` is Google's sample ID, which only serves test ads. Internal testing is fine with it; replace it (and the ad unit IDs) before production.
