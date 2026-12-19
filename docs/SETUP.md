# Setup on your personal accounts

Do all of this signed in to your **personal** Google account, not a work account. Open the links in a private window or switch the account in the top-right of each console to be sure.

## 1. Google Cloud project (for Drive sync)

1. Go to <https://console.cloud.google.com/projectcreate> and create a project, e.g. `dueminder`.
2. Enable the Drive API: <https://console.cloud.google.com/apis/library/drive.googleapis.com> → **Enable**.
3. Set up the OAuth consent screen (Google Auth Platform → Branding / Audience / Data access):
   - App name: Dueminder, your personal email as support and developer contact.
   - Audience: **External**.
   - Data access: add the scope `https://www.googleapis.com/auth/drive.appdata`. It is a non-sensitive scope, so no security assessment is needed.
   - While in **Testing**, add your Google account (and anyone else testing) as a test user. Before the Play release, click **Publish app** to move it to production.
4. Create OAuth clients (Google Auth Platform → Clients → Create client → **Android**), one per signing key:
   - Package name: the app's `applicationId` (see `app/build.gradle.kts`).
   - SHA-1 of the key. For your debug key on Windows:
     `keytool -list -v -keystore %USERPROFILE%\.android\debug.keystore -alias androiddebugkey -storepass android`
   - After the first Play upload, add another Android client with the **App signing key** SHA-1 from Play Console → Test and release → App integrity.

No client ID goes into the code: Google matches the package name and signing certificate.

## 2. Release signing key

Create an upload key once and keep it safe (not in git):

```
keytool -genkeypair -v -keystore dueminder-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

Then add a `signingConfigs` block reading from a local `keystore.properties` (ignored by git), or sign the bundle from Android Studio: Build → Generate Signed App Bundle.

## 3. Google Play

1. Use your Play Console developer account (personal), or create one at <https://play.google.com/console/signup> (one-time fee, identity verification).
2. Create the app, then upload `app-release.aab` to an internal testing track first.
3. **Personal accounts created after November 2023 must run a closed test with at least 12 testers for 14 continuous days** before they can publish to production. If your account already published another app, check whether this still applies to you in Play Console.
4. Fill in the store listing, content rating, Data safety (data: user-entered household items, stored in the user's own Google Drive, not shared with you) and a privacy policy URL.

## 4. Choosing the application id

`applicationId` can never change after the first Play upload. Set it in `app/build.gradle.kts` before then, e.g. `com.<yourname>.dueminder`.
