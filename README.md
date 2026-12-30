# My-apk 1.0

Android 7.0+ viewer/organizer for Instagram links. Native Android UI and browser Custom Tabs, with **no INTERNET permission**, third-party SDKs, advertising, analytics, background services, or collection of Instagram credentials. This is not an official Instagram client or an independent implementation of its feed.

## Functions

- Open the official web feed, Explore and Reels in a supported browser. Browser fallback is disclosed.
- Separate ephemeral browsing via the Custom Tabs service category advertised by the installed browser. No downgrade to regular browsing if unsupported. Instagram may still account for views, serve ads, and receive network/usage information. Never promises invisibility to other users.
- Save explicit Instagram post, Reel or profile links with custom title, author and topic; remove URL query/fragment tracking. Search, sort, edit, delete. AES-GCM with a local Android Keystore key; no app backup or device transfer. Clear collection also deletes its key.
- Optional system screen-lock confirmation and screenshot blocking for the app itself. Does not lock the external browser or prevent it from storing regular session data.
- Open authorized direct CDN media URLs via browser. Copy a selected or shared actual image/video unchanged using Android's document picker. No watermark addition or removal, no third-party download servers. No automatic extraction from posts, arbitrary Reels downloads, or Instagram ad blocking. User-selected cloud document providers can sync files.
- HTTPS-only link validation, user confirmation on saving or exporting, no broad media permissions.

## Build

Use JDK 17, Android SDK platform 35, build-tools 35.0.0, Gradle 8.9: `gradle --no-daemon assembleRelease` (unsigned). Sign with the private project key, which must not be committed. Existing workflow produces an independently signed debug build, not an upgrade for this signed release.

The delivered release was also compiled directly with the official Android SDK aapt2, javac and d8; aligned and signed with apksigner. Signed release updates require the same signing certificate. Previous 0.1 uses a different debug certificate; uninstall that prototype before installing this release. Keep the source and private signing backup separate.

## Test link validation

```sh
mkdir -p /tmp/myapk-test
javac -d /tmp/myapk-test app/src/main/java/com/example/myapk/Links.java tests/LinksTest.java
java -cp /tmp/myapk-test com.example.myapk.LinksTest
```

The browser contract uses the platform Intent extras and feature discovery defined in the AndroidX Browser 1.9.0 source, avoiding a runtime dependency. Browser must actually support the requested privacy mode: https://developer.chrome.com/docs/android/custom-tabs/guide-ephemeral-tab
