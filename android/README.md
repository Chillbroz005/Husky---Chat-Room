# Husky Chat Room for Android

The native client uses the existing Husky HTTPS API. It targets Android 16 and runs on Android 10 or later. Android protects chat screens with a secure window, and room sharing sends the invite code and link. The app keeps the Husky session encrypted with Android Keystore and reads messages while a room is open.

Husky for Android is for users 18 and older. The app uses https://chat-room-ee5.pages.dev. Signed-out users choose **Sign in** or **Sign up** on the welcome screen, and users with a valid saved session go directly to their rooms. The app does not ask for an age, date of birth, identity document, or server address.

## Build

Use JDK 17 or later, Gradle 8.14.6, and Android SDK platform 36.

    gradle :app:assembleDebug :app:lintDebug

Set the HTTPS origin at build time to use a different Husky server for development or testing.

    gradle :app:assembleDebug -PhuskyBackendUrl=https://your-project.pages.dev

GitHub Actions builds and lints an APK on pushes to main. The repository variable HUSKY_BACKEND_URL overrides the production address in Actions.

## Play internal testing

Set the HUSKY_UPLOAD_KEYSTORE, HUSKY_UPLOAD_STORE_PASSWORD, HUSKY_UPLOAD_KEY_ALIAS, and HUSKY_UPLOAD_KEY_PASSWORD environment variables with the Play upload key configuration. Build an AAB with an increasing version code.

    gradle :app:bundleRelease -PhuskyVersionCode=4 -PhuskyVersionName=0.2.2

Upload app/build/outputs/bundle/release/app-release.aab to the internal track in Play Console and share its opt-in link with the invited Google accounts.

To enable subsequent automatic releases, configure a Play Developer API service account with release access to this app and add these secrets to the GitHub environment play-internal.

- HUSKY_PLAY_SERVICE_ACCOUNT_JSON
- HUSKY_UPLOAD_KEYSTORE_BASE64
- HUSKY_UPLOAD_STORE_PASSWORD
- HUSKY_UPLOAD_KEY_ALIAS
- HUSKY_UPLOAD_KEY_PASSWORD

Set the repository variable HUSKY_PLAY_INTERNAL_ENABLED to true. Set HUSKY_BACKEND_URL only to override the built-in production address. Push a tag such as android-v1.2.3 to send the signed bundle to the internal track. The tag's version code is major × 1,000,000 + minor × 1,000 + patch and must exceed the existing Play version code.

## Device verification

Sign in or register, create a room, share the invite, and join from a second client. Verify on a physical device that received text cannot be selected, that screenshots and screen sharing omit open chats and their dialogs, and that Android Overview hides the conversation. Then return to Rooms and verify screenshots work there and in Settings and the welcome screen.

Open **Settings → Privacy and safety** to review the bundled policies. Message actions include reporting to Husky Support and blocking on the phone. Verify that public policy links, support intake, and manual deletion fulfilment work before distribution. See the [launch compliance notes](COMPLIANCE.md).

## Android 10 compatibility branch

Pushes to `android-10-support` run the Android build, lint and unit tests. To publish a signed compatibility prerelease, update `android/RELEASE_NOTES.md` with one short sentence per feature and tag the tested commit `android10-vX.Y.Z`. Use a higher version code and the same signing key as the installed app. The updater checks the latest 30 releases for this tag and the `-android10.apk` suffix.

Apply D1 migration `0014_google_identity.sql` and deploy the matching Pages backend before testing. Configure `GOOGLE_CLIENT_ID` in Pages with the Google **Web** OAuth client ID. The Android app uses this ID as the server audience. No website origin or redirect URI is needed for this flow. Register an Android OAuth client for `com.chillbroz.huskychat` and each test or release signing certificate SHA-1 in the same Google project. No Google client secret belongs in the APK. Existing password accounts continue to use passwords. Google sign-in does not merge accounts by email.

Test Android 10, 11 and a current Android version. Open the keyboard, rotate, select and format text, swipe to reply, long-press and choose Select, then verify notifications and vibration. Send messages before and after renaming, sign in, and verify the previous sender labels on a second device.
