# Better Open With upstream audit

## Fork baseline follow-up

Commit `c74d8e2` is an intermediate comparison point only. With both APKs installed, the fork matched typed and untyped MP4 and PDF probes. The launcher initially reported `Status: ok`, but its asynchronous `HandlerListActivity.onLoadFinished` then failed with `Resources$NotFoundException`. It looked up strings using the Java package rather than the new application ID. The modern settings activity has no dynamic resource lookup. The UI smoke test checks actual controls after launch.

Source: [Giorgi/BetterOpenWith at 6a9ef8e](https://github.com/Giorgi/BetterOpenWith/tree/6a9ef8e608b8952be876c259765323e850046278), version 1.4.16 (59). MIT, copyright 2014 Giorgi Dalakishvili. The installed version on the owner's phone is unknown. This audit describes source behavior, not a HarmonyOS test.

## How a request reaches another app

1. Android resolves the incoming intent. `app/src/main/AndroidManifest.xml` declares 20 activity aliases for files, streams and actions such as dialing and taking a photo. The aliases target `FileHandlerActivity`. `SiteHandlerActivity` extends it for general HTTP and HTTPS links. A URL ending in `.mp4` can match the video path filter, a typed HTTP `video/*` request has a stream filter, and a plain web link can reach the site handler. The OS decides which matching component receives the request. Explicit launches of another app bypass the selector.
2. In `app/src/main/java/com/aboutmycode/betteropenwith/`, `FileHandlerActivity.getItemId()` reads manifest metadata. `getHandleItem()` uses that ID to load the preferred component, last choice and hidden packages via Cupboard and SQLite. `SiteHandlerActivity.getCurrentItem()` looks up the host first and falls back to browser preferences. Shared preferences control the dialog, grid, theme and timer.
3. `prepareDataAndLaunch()` saves a copy of the original and builds a separate discovery intent with action, data and MIME type. `Utils.resolveIntent()` queries Android's package manager with `MATCH_ALL` and removes three browser activities. When only the selector resolves, `getMatchingActivities()` retries with a scheme-only URI. `setData()` drops the MIME type on that probe. Visibility restrictions can limit what Android returns.
4. Normally the selector filters its own package and hidden apps, checks preferences, then opens an app or displays the list. A tap saves the last component. `makeMyIntent()` clears the original component and recents exclusion. `startIntentFromResolveInfo()` copies that intent, adds forwarding flags and addresses the chosen component. On `SecurityException` it retries with the chosen package. This path avoids rebuilding the URL and retains extras, ClipData and URI grant flags.

## Risks to check before changing the UI

- `getMatchingActivities()` launches immediately for two results, before filtering, assumes one is self and returns the list after `finish()`. The caller can launch again. One remaining result also launches before the timer setting is read. Test zero, one and two results, multiple aliases, hidden targets, both chooser packages installed and always-ask mode.
- Site matching uses `contains`, so an unrelated host can match. Malformed URL exceptions can include sensitive input in stack traces. `BetterOpenWithApplication` configures ACRA email reports, and the manifest allows backup. Review these before storing private rules. The source manifest declares no permissions. Verify the merged APK separately.
- The application attempts a reflective StrictMode workaround for `file://` on API 24+. It cannot grant filesystem access. Test both legacy files and temporary `content://` read grants.
- Test discovery and forwarding separately. A player may advertise typed video only. Compare the received URI byte for byte using synthetic signed queries with repeated keys and escaped characters. Never send real credentials to test receivers. Distinguish caller identity supplied by Android from spoofable referrer extras.

## Baseline build inputs

Android 15 AOSP emulator, read-only session: the APK installed and `HandlerListActivity` remained resumed after a cold launch. Package-scoped `cmd package query-activities` checks for `ACTION_VIEW` returned:

| Synthetic input | Upstream components |
| --- | --- |
| HTTP `.mp4` with port and query, no type | VideoFileHandlerActivity and SiteHandlerActivity |
| Private HTTP `.mp4` with port and query, `video/mp4` | VideoStreamHandlerActivity |
| `content://` with `application/pdf` | PdfFileHandlerActivity |
| RTSP without type | None |

These checks establish filter matches only. They do not exercise system defaults, external players, file access, signed URL delivery or HarmonyOS. ADB was used only for emulator testing.

The unmodified debug build succeeded. `apksigner verify --verbose` verified v1 and v2. `aapt dump badging` confirmed package `com.aboutmycode.betteropenwith`, minimum 15 and target 31. `aapt dump permissions` showed no requested permissions. The SHA-256 of this local upstream debug APK was `ddb9da857756a3471a3f8e401310c3b5eed04823f16869b799fb58525a14e928`. This identifies only this build, signed with the local debug key.

JDK 17, Gradle wrapper 7.5, Android Gradle plugin 7.4.2, compile and target API 31, minimum API 15. Run `bash gradlew --no-daemon :app:assembleDebug --console=plain` with `JAVA_HOME` and `ANDROID_HOME` set. The upstream build references JCenter and JitPack and uses a dynamic SQLiteAssetHelper version. No automated test sources were found. Do not install an independently signed upstream build over the owner's working copy.
