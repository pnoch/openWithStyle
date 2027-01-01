# Open With Style

A Java fork of [Better Open With](https://github.com/Giorgi/BetterOpenWith) by Giorgi Dalakishvili. [MIT license](LICENSE). The package `app.openwithstyle.selector` has its own settings and can coexist with the original. Minimum SDK 15, compile and target SDK 31.

## Test36: release candidate

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test36/OpenWithStyle-2.0.0-test36-streaming.apk) over test35 to keep Huawei Preview downloads, or use the [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test36/OpenWithStyle-2.0.0-test36.apk) for zero permissions. [Complete source and checksums](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test36).

This release candidate adds no new selector controls. It adds repeatable release checking, a larger stress scenario, a [Huawei and EMUI device checklist](docs/HUAWEI-CHECKLIST.md), and safe lint cleanup. The countdown and checkbox labels now use string resources. Manifest registrations, permissions and signing behavior are unchanged.

Run the offline release check from a clean checkout with JDK 17 and an Android SDK:

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/Android/Sdk
python3 scripts/release_check.py --artifacts-dir dist \
  --source-zip dist/OpenWithStyle-2.0.0-test36-source.zip \
  --expected-cert 344a548d21a8e0446ae0e161be8a4e2c39b9efa55a0dc98a2103164fbabc1dba
```

The script builds both APKs offline, checks all unit-test variants, lint errors, 36 intent filters, package identity, permissions, signing certificates and version names. With a source archive it also rebuilds the extracted source and compares every APK ZIP entry.

The stress test installs temporary HTTP apps, imports 100 rules through a backup file and checks 7-9 wide columns, long labels, 1.5 font scale and phone, narrow and landscape-like windows. Run it only on a disposable emulator with SDK build-tools and the debug keystore available.

Known limits remain: the genuine Huawei Preview proxy stream fails to read data on the reported device, so temporary downloads remain the confirmed method; native HAP enumeration and targeting arbitrary individual HarmonyOS apps are incomplete; direct AncoShareJumpActivity targeting was not matched by ordinary share tests; HUAWEI Docs and Music playback issues remain device-side; the exact HarmonyOS host environment is unconfirmed.

Previews use the same shared Android debug signing certificate (`344a548d21a8e0446ae0e161be8a4e2c39b9efa55a0dc98a2103164fbabc1dba`). A future production key would require uninstalling before installing a differently signed build. Do not treat this release candidate as a long-term production signing setup.

## Test35: reliability and cleanup

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test35/OpenWithStyle-2.0.0-test35-streaming.apk) over test34 to keep Huawei Preview downloads, or use the [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test35/OpenWithStyle-2.0.0-test35.apk) for zero permissions. [Complete source and checksums](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test35).

After hiding an app, the selector shows an undo button for that request. Delete a rule from its editor and the rules screen offers **Undo delete rule N** until another rule is deleted. These actions do not change other choices.

**Settings backup** now lists how many rules, website preferences, renamed apps, groups and shortcuts a file contains before you tap **Replace**. The backup still replaces all rules and preferences after confirmation.

**General → Reset current type** offers **Layout and appearance**, **App choices and routing**, or **Everything for Video** (using the selected type's name). Layout resets panel, spacing, columns, compact and appearance preferences. App choices resets hidden and favorite apps, names, opening modes, sort order, saved websites, usage counts and temporary defaults. Everything also resets suggested history. Theme, accent, global routing rules and other content types stay unchanged.

**General → Usage history** shows the number of apps with usage counts and the number of locally stored site suggestions. **Clear usage counts** affects Most used, Recent and Smart sorting. **Clear suggested history** erases site hashes and app pairings without turning off Suggested apps or clearing usage counts.

Setting rows now expose a combined label and value to accessibility services. Buttons remain at least 48 dp, and the selector was checked at 1.5 system font scale. A bounded process icon cache reuses rendered selector and settings icons until the app process ends or the package update time changes. The emulator test records cold-start times and checks their median stays below four seconds.

## Test34: advanced routing

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test34/OpenWithStyle-2.0.0-test34-streaming.apk) over test33 to keep Huawei Preview downloads, or use the [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test34/OpenWithStyle-2.0.0-test34.apk) for zero permissions. [Complete source and checksums](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test34).

Rules can use literal IPv4 or bracketed IPv6 CIDR ranges in the host field, for example `192.168.1.0/24` or `[fd00::]/8`. Ranges cannot include a port, and the app never resolves hostnames to evaluate them. The rules screen distinguishes duplicates, conflicts where the first rule wins, and rules fully covered by an earlier rule. **Test rules** lists every matching rule. Use **Import rule** to paste one validated rule JSON, and **Copy saved rule** in the editor to export one. These actions do not import or export full settings.

On a web link, hold an app, open **Quick access**, and choose **Choose apps for this website**. The selected eligible apps become the only choices for that website and content type. Routing rules still take priority. **Options → Ignore website once** reveals other eligible apps for the current request. Saving an automatic website preference replaces its app list, and saving a list replaces the automatic preference. Website app lists are included in backups.

Temporary defaults now offer 5 minutes, 15 minutes, 1 hour or 4 hours. The main settings screen shows the remaining time beside **Clear temporary default**. Temporary defaults remain device-only and outside backups.

## Test33: panel, labels and custom icons

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test33/OpenWithStyle-2.0.0-test33-streaming.apk) over test32 for Huawei Preview downloads, or choose the [zero-permission APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test33/OpenWithStyle-2.0.0-test33.apk). [Complete source and SHA-256 checksums](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test33).

Choose **Theme → HarmonyOS light** or **HarmonyOS dark** for a fixed palette. The existing **HarmonyOS style** follows system night mode. Theme and accent apply to all content types.

Choose a content type and search settings for **Panel and labels**, or open it under **Selector style**. The preview uses a colored background to illustrate transparency and dimming. Adjust corner radius, panel opacity (100%, 95% or 85%), background dimming, icon-only grid, label size and maximum lines. These controls follow the active phone or wide layout. **Reset appearance** resets just those six controls. Default sizing, opacity and colors are unchanged on upgrade. Icon-only grid keeps accessibility names. Edit mode shows labels, and pinned rows keep their own icon-only switch.

Hold an Android app in the selector and choose **Custom icon**. Choose a symbol or select an image through Android's picker (up to 4 MiB and 4096 pixels per side). The selector keeps a private thumbnail up to 128 pixels per side for this package and content type, shared between screen sizes. It discards the source URI and does not change the launcher icon. Choose **Original icon** to remove the override. Custom icons stay outside settings backups. The new appearance settings are included, so older builds may reject a new backup.

## Test32: customize the selector and find settings

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test32/OpenWithStyle-2.0.0-test32-streaming.apk) over test31 to keep Preview downloads, or use the [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test32/OpenWithStyle-2.0.0-test32.apk) for zero permissions. [Complete source and checksums](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test32).

**Options → Customize selector** changes the current type's icon size, columns, spacing, panel width, position and favorites row. Layout changes follow the active phone or wide layout. Opening Options stops the countdown. In **Options → Edit apps**, pin your favorites, then hold and drag them to rearrange them. Moving a pinned app keeps the other apps' sort mode. Long-press a favorite and choose **Move earlier** or **Move later** as an alternative.

Two optional controls are also available in **Quick access**:

- **Suggested apps** moves up to three eligible, unpinned apps into a row when space allows. It ranks successful choices for this site first, then usage counts for the content type. It never selects an app automatically. Each type can keep up to 64 recent site hashes paired with app package names on this device. The hash covers scheme, host and explicit port. It excludes paths, queries and fragments. Hashes can still reveal predictable sites. Disable suggestions for that type to erase its site history. Site history and the opt-in stay outside JSON backups. Ordinary per-type usage counts remain available for sorting.
- **Focus web links** applies to Links. It keeps pinned and previously used apps, the current default and system entries. It shows the full eligible list when none of those match. **Options → Show all once** restores other choices for this request. Hidden apps stay hidden, and allowlist rules take priority. This filter uses your choices, so pin the browsers and downloaders you want to keep. The filter and favorite order are included in backups.

Use **Search settings** in the main settings header to find controls by name. Search indexes fixed labels only. Results open the relevant screen. For example, search for `width` to reach Panel and screens, or `EMUI` to reach Web links.

## Test31: EMUI preset and separate screen layouts

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test31/OpenWithStyle-2.0.0-test31-streaming.apk) over test30 to keep Preview downloads, or use the [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test31/OpenWithStyle-2.0.0-test31.apk) for zero permissions. [Source archive and SHA-256 checksums](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test31).

### One entry for EMUI web links

Open **Web links → Link handlers → EMUI and LAN → Apply EMUI preset**. This turns on General web links and EMUI compatibility and turns off HTML pages. It leaves video, downloads, GitHub and the LAN prompt alone. The preset applies only when tapped. If both optional web handlers are on, Web links warns that a page can match both.

On the reported EMUI device, the same combination in test30 produced a single Open With Style entry for a local HTML page and opened the selector with 15 apps. Other senders, devices and link types may show different choices. The preset does not request the default browser role. The registrations remain device settings outside the JSON backup.

### Customize the selector

1. Pick **Content type** in General. For ordinary web pages, choose **Links**.
2. Open **App layout** on a wide screen or **Layout and preview** on a phone, then **Panel and screens**.
3. Choose Automatic, 80%, 90% or 100% width, a bottom, center or top position, and tight, standard or wide tile spacing. Percentage widths keep at least 360 dp when space allows. Automatic retains the previous panel sizing. The default position is bottom.
4. Turn on **Separate wide layout** to edit the phone and wide layouts independently for this content type. The first time, the app copies the current layout. Fold, unfold or resize, then check the active layout name before changing settings. Android windows at least 600 dp wide use the wide layout, including in landscape and split screen. The app does not read a hinge sensor.

The layout includes grid or list, columns, sizing, spacing, panel placement, compact mode, tile style, expansion and the favorites and recent rows. The apps themselves, ordering, rules, preview privacy, theme and accent stay shared. Turn separation off to use the phone layout everywhere. Turn it back on to reuse your saved wide settings. Both layouts are included in settings backups. Older versions may reject backups containing the new fields.

## Test30: optional EMUI and HTML link handlers

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test30/OpenWithStyle-2.0.0-test30-streaming.apk) to keep Preview downloads, or the [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test30/OpenWithStyle-2.0.0-test30.apk) for zero permissions. Both update test29 in place. [Source and SHA-256 checksums](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test30).

Open **Web links → Link handlers → EMUI and LAN**. All three options start off. Each change takes effect immediately and closes the dialog.

1. For a link ending in `play.html#full`, try **HTML pages** first. It registers lowercase `.html` and `.htm` paths on HTTP and HTTPS, including custom ports. The path match ignores the query and fragment. Forwarding retains both. Older Android versions may miss paths with several dots. A page that embeds a video still opens as a page.
2. If the app is missing, try **EMUI compatibility**. This adds a plain VIEW handler for **all HTTP and HTTPS sites**, including extensionless pages. Requests carrying the BROWSABLE category skip this extra handler. The existing browser registration stays independent. Android can filter these entries or show more than one choice. Test with **Just once**. EMUI device results are pending.
3. **Always ask for LAN pages** pauses automatic opening for local HTTP(S) requests classified as Links, including local IPs on custom ports. It keeps app restrictions in force. Android cannot register only private IP ranges. This switch applies after delivery, so use a web handler or share the link first. Dedicated media and download settings remain separate.

**Compare web pages** queries synthetic HTML and extensionless requests without opening a connection. Compare the plain and browsable lists with the package-restricted list. Use **Check next link** on the Web links screen to confirm actual delivery. **Video links only** disables both new registrations. **Restore defaults** also turns off the LAN pause. These device options stay outside JSON backups.

## Test29: two-pane settings

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test29/OpenWithStyle-2.0.0-test29-streaming.apk) over test28 to keep Preview downloads, or use the [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test29/OpenWithStyle-2.0.0-test29.apk) for zero permissions. [Source archive and checksums](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test29).

At 600 dp or wider, choose **General → Content type**, then **Appearance** or **App layout** to see a live sample beside the navigation menu. The sample fits the detail pane, so the full selector may show more columns. The sidebar and settings scroll independently. Resize the window to switch between two panes and the phone layout while keeping your main section and content type.

HarmonyOS tools, Web links and rule forms still open separately. Backup opens a dialog. Finish editing a rule before resizing because unsaved form fields can be lost. The layout uses the available Android window width. Test29 still needs confirmation on Huawei hardware.

![Appearance settings on the Android 15 emulator at 1024 dp wide](docs/test29-settings.png)

## Test28: quieter header and tighter wide tiles

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test28/OpenWithStyle-2.0.0-test28-streaming.apk) over test27. The [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test28/OpenWithStyle-2.0.0-test28.apk) still requests zero permissions and excludes network features. Both keep the same signing certificate and update test27 in place.

On wide windows, header controls are now quiet text buttons with a transparent background, smaller spacing, and the same 48 dp touch targets. Tiles on wide layouts are capped at 104 dp and centered when there are fewer columns than available width. Buttons, tiles, rows and list entries now use ripple feedback on Android 5 and newer, with the existing pressed color retained on older versions. The dim background and panel elevation remain in place.

The selector still uses 94% of wide windows, balances automatic columns, and preserves edit selection and scroll position across folds. Tested on an Android 15 emulator at phone and 1024x768 dp sizes. Huawei foldable hardware confirmation remains pending.

## Test27: wide selector for foldable and large screens

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test27/OpenWithStyle-2.0.0-test27-streaming.apk) over test26. The [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test27/OpenWithStyle-2.0.0-test27.apk) still requests zero permissions and excludes network features. Both retain the same signing certificate and update test26 in place.

On a wide window (600 dp or wider), the selector now uses 94 percent of the available width instead of the 560 dp phone panel. Automatic grid columns balance between seven and nine columns where space permits. The selector header groups the title and summary on the left, adds a **Search** shortcut, and keeps the 48 dp touch targets. Settings pages use the same adaptive width with a 920 dp maximum. **Grid columns** now accepts explicit choices up to 10. The panel has a subtle elevation and a lighter dim behind it.

The selector declares resize support and handles orientation, fold, and split-screen changes without recreating its activity. Open selector state, including edit selection and scroll position, survives a fold or resize. A resize cancels an in-progress countdown rather than opening another app unexpectedly.

This was checked on an Android 15 emulator at 2048x1536 (1024x768 dp at 320 dpi) and phone sizes. Huawei foldable hardware confirmation is still pending.

## Test26: reopen a Preview download offline

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test26/OpenWithStyle-2.0.0-test26-streaming.apk) over test25. The [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test26/OpenWithStyle-2.0.0-test26.apk) still requests zero permissions and excludes the network features.

After a successful download, open the same link and tap **Huawei Preview → Open cached**. This opens the last private copy without contacting the server or extending its cleanup timer. It can be stale or remain readable after the server link expires. Choose **Download again** to request a fresh copy. The link must match exactly, including signed parameters and fragment, with the same MIME type. The app keeps the link in memory only. Deletion, replacement, expiry, missing or truncated files and process restarts prevent reuse.

Keep the selector open during downloads. If a read fails after some data arrives and the server supplied a strong ETag, the app tries once to fetch the remainder from the same URL using Range and If-Range. It requires a 206 response with the same ETag and the exact remaining range and total size. A changed response or another interruption discards the partial file. Cancellation and app restart do not resume downloads.

## Test25: choose Huawei Preview in the selector

Install the [streaming APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test25/OpenWithStyle-2.0.0-test25-streaming.apk) over test12 through test24. It requests Internet access. The [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test25/OpenWithStyle-2.0.0-test25.apk) requests zero permissions and omits both network actions. The two builds share settings and replace each other.

1. On Android 8 or later, enable **HarmonyOS integration → Enable system tools** and **Huawei entries → Show matching Huawei entries**.
2. Open a compatible direct link, tap **Huawei Preview** in the main grid or list and check the server before tapping **Download**. No network request starts before confirmation. Keep the selector open. The progress dialog shows average transfer speed and estimated time remaining once data arrives. Short downloads may finish before the first estimate.
3. **HarmonyOS integration → Preview cache** shows the current temporary file's generic name, size and remaining time. Choose 5 minutes, 15 minutes, 1 hour or 4 hours (default), then tap **Save**. The timer starts when the file is handed off. Shortening it can delete the current file immediately. **Delete file** removes the copy and revokes the URI grant. The next download, stream, sample through the bridge or app process restart also clears the old file. Preview may retain an open descriptor or a copy.

Downloads support MP4, WebM, MKV, MP3, M4A, FLAC, WAV, AAC, Ogg, Opus, JPEG, PNG, GIF, WebP, HEIC, AVIF and PDF when the corresponding Android MIME type matches the exact Huawei Preview activity. The selector uses the supplied type or infers it from the path. Device support varies. A hidden Preview entry, hidden Huawei framework or app allowlist suppresses the download shortcut. **Apps → Download for Preview** remains available for eligible links. **Apps → Stream to Huawei Preview** stays experimental and video-only. Local files still open directly.

On one HarmonyOS 7 device, the owner confirmed playback with test24's temporary download (33,834,467 bytes). Test25 uses that same regular read-only file handoff. The new MP3, PNG and PDF link paths were tested with an Android 15 simulated receiver; Huawei device confirmation is pending.

## Test24: download a temporary file for Huawei Preview

Install [**OpenWithStyle-2.0.0-test24-streaming.apk**](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test24/OpenWithStyle-2.0.0-test24-streaming.apk) over test12 through test23 for both download and streaming. This APK requests Internet access. The [standard APK](https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test24/OpenWithStyle-2.0.0-test24.apk) requests zero permissions and excludes both network features. Both APKs use the same package and signing certificate, replace each other and share settings.

On a HarmonyOS 7 phone, Preview opened a test23 proxy descriptor but the bridge received zero read calls. **Download for Preview** uses a regular file descriptor like the working local sample.

1. On Android 8+, enable **HarmonyOS integration → Enable system tools** and **Huawei entries → Show matching Huawei entries**. Open a direct MP4, MKV or WebM link. A matching Huawei Preview file handler must be available and visible. An active app allowlist hides the menu.
2. Tap **Apps → Download for Preview** or **Options → HarmonyOS apps → Download for Preview**. Verify the server and port, then tap **Download**. Prefer HTTPS. HTTP exposes the video and any access tokens to network observers. No network request occurs before confirmation.
3. Keep the progress window open. Cancelling or leaving the selector stops the download. In-flight reads may take until the network timeout to finish. Only a completed download opens in Preview. Use a direct link with an HTTP 200 response and a known file size up to 4 GiB. No byte-range support is required. Redirects are blocked. The initial space check requires space for the video plus 128 MiB free.

The copy lives in the app's private cache. **HarmonyOS integration → Stream diagnostics** shows bytes downloaded and whether a read-only descriptor opened. **Delete file** removes the current copy and revokes the grant. A replacement session also removes it. Access expires after four hours. Cleanup runs on a timer while the process is active and at the next process startup in either APK. The OS may evict cache files sooner. Preview can keep an already-open descriptor or copy the video. No storage permission is needed.

## Test23: diagnose Huawei Preview streaming

The original **Stream to Huawei Preview** action remains available in the streaming APK. It reads ranges on demand and does not save a video file.

On one HarmonyOS 7 device, test22 opened Preview but Preview reported a failure. The cause is unknown. Test23 handles servers that return shorter ranges (at least 4 KiB unless the range reaches the end). The Android emulator reproduced that particular failure on test22 and passed on test23.

After attempting a stream, open **HarmonyOS integration → Stream diagnostics**. Capture the report before starting another test. It records only the latest attempt in memory, with launch status, file requests, read counts, bytes, range counts and a fixed error category or HTTP status. It contains no URL or server address. Reopen it to refresh. Process termination clears it.

Use **Test sample → Open** in that report to pass the bundled MP4 through the same proxy file descriptor without a network request. This replaces the stream and report. Compare with **Local samples → Video → Huawei Preview**, which uses a regular file descriptor. A successful launch or byte count alone cannot establish playback.

1. On Android 8 or newer, enable **HarmonyOS integration → Enable system tools** and **Huawei entries → Show matching Huawei entries**.
2. Open a trusted direct MP4 link and tap **Apps** beside the blue button, or **Options → HarmonyOS apps**. Tap **Stream to Huawei Preview**. The option requires a matching local Preview handler. Hidden apps and app allowlists still apply.
3. Check the server and port, then tap **Stream**. Prefer HTTPS. HTTP is supported for private servers and exposes tokens and video to network observers. Only confirm a server you recognize. The app buffers up to 64 KiB in memory and opens Preview if the server returns a valid range. Cancelling the dialog before confirmation sends nothing. Cancelling an in-progress check prevents launch but the request may already have reached the server.

The streaming build requests `android.permission.INTERNET` and permits HTTP. The bridge contacts the selected server only after confirmation. Each request uses the original path and query, including signed parameters. URL fragments stay on the device. Preview receives an opaque `content://` URI with temporary read access to the video. The app keeps the source URL in memory and caches up to 512 KiB per open descriptor, with four descriptors maximum. It creates no video file. Preview may read or copy the entire video. Repeated seeks can use extra data. A new stream replaces the previous one. The session expires after four hours or ends when the process stops. Force-stop Open With Style to end it immediately.

Supported inputs are direct MP4, WebM and MKV files with a known video type, byte-range support (`206 Partial Content` with a total size), and no redirects. Playlists, login pages, embedded credentials and servers requiring app-specific cookies or headers are unsupported. Expired links, network failures and Android process termination can interrupt playback. The Android 15 emulator test uses a simulated Preview reading and seeking through a local HTTP server. Real Huawei playback and support for Android proxy file descriptors in the compatibility environment remain unverified.

## Test21: choose a Huawei app

Install [test21](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test21) over test12 through test20. In **HarmonyOS integration**, enable system tools. Under **Huawei entries**, turn on **Show matching Huawei entries**.

1. Open a video link. Tap **Apps** beside **Open in HarmonyOS**, or select **Options → HarmonyOS apps**. The blue button still lets Huawei choose. The menu lists known, visible Huawei activities that Android reports for this request. It cannot list every native app. An active app allowlist hides the menu.
2. Choose **Huawei Preview** if available and confirm. For HTTP(S) video links, the selector checks the exact Preview activity with a concrete video MIME type when known, then checks the plain URL if needed. It sends one request with the complete URL only after confirmation. Playback on Huawei hardware remains unverified.
3. If the menu says **Preview unavailable for this link**, tap **Handler checks** and look under **Huawei Preview**. The report uses synthetic links. To check local playback separately, try **HarmonyOS integration → Local samples → Video**. If Preview only handles local content, download the video first and open the saved file.

## Test20: selector controls and copied links

The default selector layout stays the same.

- Select a content type and open **Layout and preview**. Turn on **Expandable selector** to start with one row. Swipe up or down on **Expand** or **Collapse**, or tap the label. The app list still scrolls normally. The control appears when at least two rows are needed and fit.
- **Recent apps row** shows up to five eligible apps using existing per-type usage times. It skips apps in the favorites strip and leaves the full list available. Short windows can omit the strip. Both layout switches are included in settings backups.
- Under **HarmonyOS integration**, enable system tools and tap **Button order**. Tap any button name to move it to the front. **Selector actions** still controls visibility. The separate HarmonyOS action keeps its own placement. Experimental settings stay outside backups.
- Tap **Open copied link** on the launcher screen to read one HTTP(S) text link and choose an app manually. This uses the same validation and automatic-opening safeguards as sharing text. The recipient receives the complete URL, including any tokens.
- **Routing rules** marks a rule covered by an earlier rule. Check the order or narrow the first rule. The check recognizes duplicates, broader conditions and MIME wildcards. It skips uncertain cases such as partial overlaps between different URL patterns. Warnings never change routing.

## Test19: quick access

Hold an Android app in the selector and choose **Quick access**.

- **Use for this website** saves an automatic choice for the current content type, scheme, exact host and explicit port. For example, a browser saved for GitHub **Links** does not take over GitHub **Downloads**. The preference stores no path, query or fragment. URLs with embedded credentials are ineligible. Routing rules win, followed by website preferences, temporary defaults and then normal defaults. Hidden or unavailable targets leave the selector open. The normal countdown and shared-link safeguards still apply. Cancel a countdown and choose **Options → Ignore website once** to bypass the preference for one request.
- **Download shortcut** and **Browser shortcut** each pin a single Android app for HTTP(S) links. For example, assign ADM to Download and Firefox to Browse. These shortcuts use the same URL, grants and opening mode as tapping the app itself. The receiving app decides what to do. Open With Style never downloads the file itself.
- **App groups** lets an app belong to Players, Browsers, Downloaders or groups you name. Tap a group above the grid to choose a member. Scroll the row sideways for more choices. On short screens open **Options → Quick access**. Groups and shortcuts apply across types and show only compatible, visible Android apps allowed by the active rule.

In launcher settings, **Quick access** manages both shortcuts, group membership and the selected content type's website preferences. The offline rule tester also reports a matching website preference when no rule wins. JSON backups include these choices and website addresses. Keep backups private.

## Test18: GitHub release pages

Install [test18](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test18) over test12 through test17. **Web links → Link handlers → GitHub release pages** is on by default. It registers HTTP and HTTPS pages at `github.com/<owner>/<repo>/releases/tag/<tag>` for any repository. The switch works independently of **General web links** and **Download links**. Turning it off removes just this registration. Other handlers can still receive the link.

For example, the [test17 release page](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test17) uses **Links** preferences. Version dots and file-like tag names do not trigger extension rules. Choose a browser or another compatible app to view the page. Direct APK assets under `/releases/download/` still use **Downloads**. Repository homepages, release lists and `/releases/latest` keep their existing handling.

Android 15 emulator checks confirmed the dedicated path match and exact forwarding, including query parameters and fragments. Verified app links, Telegram's internal browser and device defaults may bypass the selector. If this happens, share just the URL to Open With Style. **Web links → Compare GitHub release handlers → Copy** reports Android's candidates for the fixed test17 page without opening it. Huawei device confirmation is pending.

## Test17: direct download links

Install [test17](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test17) over test12 through test16. **Web links → Link handlers → Download links** is on by default. Tap a GitHub release APK link in Telegram and choose a compatible app, such as ADM or a browser. The chosen app handles the download. Open With Style does not fetch, verify or install the file.

- Supported HTTP(S) path endings: `apk`, `xapk`, `apkm`, `apks`, `zip`, `rar`, `7z`, `tar`, `gz`, `pdf`, `docx`, `xlsx`, `pptx`, `iso`, `img`, `exe`, `msi`, `dmg`, `torrent`. Android registration uses lowercase suffixes. Android 12+ supports multi-dot paths. On older versions the fallback covers single-dot paths, APK paths with up to five dots and two-dot gzip paths. Redirects, filenames in query strings and server headers are not inspected.
- **Content type → Downloads** has separate favorites, hidden apps, layout and defaults. Supported web paths use this group even when received via a general, typed, PDF or Share entry. Local files keep their original categories. Existing matching rules take priority. Leave **Opening → Always ask** to choose each time. The original URL, query and fragment are forwarded intact.
- The switch controls only the new untyped download registration. General web, PDF, MIME and Share handlers remain independent. **Video links only** leaves the download switch unchanged. **Restore defaults** enables all four switches. Registration switches are device settings outside the JSON backup.
- If Telegram still offers ADM directly, leave **Always allow** unchecked. Use **Web links → Check next link**, tap the APK link again, then check the receipt. **Compare APK handlers → Copy** reports Android's query order for a fixed public GitHub release URL without opening it. The report contains no incoming URL. Telegram, verified links and system defaults can bypass the selector. As a fallback, share the URL alone to Open With Style.

On Android 15 AOSP the test16 release path matched the new download handler ahead of the general web entry in a package-scoped query. Telegram interception on Huawei still needs device confirmation.

## Test16: customize the selector

Install [test16](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test16) over test12 through test15. Your existing theme and layout stay selected.

- **Theme** adds AMOLED black and HarmonyOS style. The latter follows system light/dark mode and uses rounded controls and a blue accent. It is a visual theme only.
- Select a **Content type**, then open **Layout and preview → Selector style**. A sample row updates when you change tile height, spacing, transparent backgrounds, compact controls or icon-only favorites. The sample uses placeholder icons and never opens anything. Compact controls keep 48 dp touch targets. Icon-only favorites enables the favorites row and keeps accessible names.
- **Accent color** applies to all types. Choose a preset or enter six hexadecimal digits, optionally starting with `#`. The app adjusts text brightness for contrast. Choose **Theme default** to clear the override.
- Hold an Android app in the selector and tap **Rename app**. The name applies to that content type only. Hold it again to see the package name or use **Rename app → Reset**. Rules still use package names. Review imported backups carefully because they can change display names and routing rules.

## Test15: selector layout

Install [test15](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test15) over test12, test13 or test14. With **Grid columns** set to **Automatic**, a 460 dp phone at normal font size fits four columns in both standard and compact mode. Larger text or a narrower window can reduce the count. Manual column preferences remain in place where space permits. Grid icons line up across short and long names. The footer has smaller gaps and keeps 48 dp minimum touch targets.

## Test14: link routing

Install [test14](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test14) over test12 or test13. Existing opening behavior stays in place until you change it.

Hold an Android app in the selector:

- **Opening mode** applies to HTTP(S) links for this app and content type. Automatic keeps the existing discovery-based MIME choice. Original uses the incoming MIME, including an absent type. URL only removes the MIME. Video stream and Audio stream use a matching MIME when known, otherwise `video/*` or `audio/*`. The selected activity receives the same URI, extras and grants. An app can reject a forced type. Switch back to Automatic if it does. HarmonyOS handoffs and local files keep their existing behavior.
- **Remember for Video** (or another type) opens the item and sets a temporary default for 5, 15 or 60 minutes. This covers the whole type, including files. Saved rules take priority. The usual countdown and safety checks apply on subsequent opens. Use **Clear temporary default** under that content type in Settings to end it early. Backups include link modes and rules. Import clears temporary defaults.
- **Create rule** starts an auto-open rule for that package with available host, port and extension or MIME. Review before saving: it goes first. **Options → Search apps** filters visible apps by name or package.

In **Routing rules**, select LAN or Internet to limit a rule to HTTP(S) links. LAN recognizes private, loopback and link-local IP literals, localhost, `.localhost` and `.local`. Internet covers other parsed web hosts, including names that might resolve privately. This offline check cannot establish reachability or trust. Use an exact host and port for sensitive routes. **Test rules** shows the first matching saved rule using an optional source package and MIME. It neither launches an app nor tests app availability. Omit tokens when testing.

## Test13: updating and customizing the selector

Install [test13](https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test13) over test12. It keeps the same application ID, preview signing certificate, settings and 32 intent filters. The launcher now says **Open With Style**. Test11 and earlier use a separate package (`org.openwithstyle.selector`). For those versions, export **Settings backup** from the old installation and import into the new one before removing the old app. HarmonyOS switches, consent and Android defaults stay separate. Confirm the version in **About and license** if the launcher shows two copies.

- **Options → Compact mode** reduces icon size, spacing and label height for the current content type. Choose **Standard mode** to switch back. Editing uses full-size labels.
- **Layout and preview → Favorites row** places pinned apps in a horizontally scrollable row. Hold an app to favorite it. Each appears once. On short screens and while editing, favorites stay first in the main list instead.
- **Sort → Smart** keeps favorites first, gives priority within each group to packages found by a MIME type query, then sorts by last use and name. **Recent** prioritizes the last used app regardless of type match. Sorting never enables automatic opening.
- **HarmonyOS integration → Enable system tools** offers a button when the Huawei chooser matches. Hold it and select **Show as grid icon** to place it in the grid. List mode keeps the button. Find reports under **Advanced**. The icon was tested with a stand-in recipient on Android 15 and awaits Huawei hardware verification.

**Device results:** On one HarmonyOS 7 device, the owner reported ADM downloads and VLC playback with test1 after opening VLC directly. Test3 opened the system share panel and a browser. With test6, Huawei Preview played the bundled MP3 and MP4 and displayed the PDF. Huawei Music opened but failed to play the MP3. HUAWEI Docs reported a regional restriction. These results do not establish general native app discovery. See the [upstream audit](docs/upstream-audit.md) and [changelog](CHANGELOG.md).

With test7 on the same phone, **Huawei Open With** opened a web link directly in a browser, played the MP4 and opened the JPEG and PDF. The owner did not report a native application picker. The MP3 result above covers Preview only. Test8 reuses the wrapped Android VIEW request. Its dedicated button was tested with stand-in recipients on Android 15 and awaits device verification.

## Package order experiment (test12)

On the owner's HarmonyOS 7 device, Telegram offered Open With Style directly after installing test12. The MP4 opened the video selector with 16 apps. This supports the package ordering hypothesis for this device. The result does not establish how other phones or senders break ties.

On an Android 15 emulator, test12 came before both other selectors in plain MP4 `MATCH_ALL` and typed video results. All 32 compiled intent filters and their priorities matched test11. The emulator excluded all three path entries for the Telegram-style request and the non-browser launch failed. The phone's query and actual launch must be checked separately. The new selector excludes both other selectors from its own grid. Test11 predates the experiment and may list test12; avoid choosing it as an automatic target.

## Copy the MP4 report (test11)

Choose **Web links → Compare handlers → Copy**. The dialog stays open. The clipboard receives the full report, including offscreen sections and installed app identifiers. Review it before sharing. The report uses synthetic requests and contains no incoming link.

## Telegram MP4 routing experiment (test10)

On the owner's HarmonyOS phone, Telegram offered ADM or, with Better Open With installed, Better Open With. Both entries for Open With Style inside Better Open With opened the video selector. The original selection remains unexplained. These controls help check where the request goes.

1. Keep the installed apps and Telegram settings unchanged. Open **Web links → Compare handlers**. This shows Android's query order, package, activity, priority and filter matches for synthetic MP4 links. On Android 11+ it includes the [Telegram external-app request](https://github.com/DrKLO/Telegram/blob/master/TMessagesProj/src/main/java/org/telegram/messenger/browser/Browser.java) with `FLAG_ACTIVITY_REQUIRE_NON_BROWSER`. Telegram can use other paths. No URL is opened. Reports show installed app identifiers, so redact unrelated entries before sharing.
2. Tap **Check next link**. Within five minutes, tap the MP4 in Telegram. If prompted for another app, cancel before it forwards the request. Return to **Web links**. **Received** identifies the entry, whether a type was supplied, and the browsable and non-browser flags. **Waiting** means no eligible web VIEW has been recorded yet. The check cannot identify the sender. It ignores Share, marked returns and local files. The first result stays on the device until **Clear check**. No URL, caller or actual MIME string is recorded.
3. Clear the check. Choose **Link handlers → Video links only** and repeat steps 1 and 2. This disables the general browser entry and enables both video link entries. Other specialized filters and Share remain active. Android may remove your browser default. **Restore defaults** enables all three handlers. Select your browser again if needed. Android manages these settings outside the JSON backup.

**Video extensions** handles supported URL suffixes without a supplied type. **Typed video links** handles HTTP(S) `video/*`. Local `video/*` files now use a separate alias so they remain available when both are off. Existing saved local associations may need to be selected again.

On an Android 15 emulator the package-specific checks matched both selectors, while an unrestricted lookup returned a browser and the non-browser launch failed even with general browsing disabled. Query order alone cannot predict the phone's choice. This build does not force Telegram to select a recipient.

## When a link skips the selector (test9)

Open **Web links** in the launcher. The MP4 check asks Android where a plain link, a browser link and a typed video would go. It uses a synthetic address with a port and nested path. It never opens the address. These results describe Android's routing for the samples. A sender may use different flags or choose an app directly.

1. In the same Android environment as the sending app, use **Request browser role** (Android 10+) or **Open default apps**. Choosing Open With Style affects ordinary web links across that environment, including non-video sites. Use Default apps to switch back. HarmonyOS compatibility environments may limit access to these controls.
2. In Telegram, choose the system default browser if available. Check for saved defaults in the app that currently opens. On an Android 15 emulator both selectors matched MP4 links, but the browser-style request went to whichever one held the browser role.
3. If the sender bypasses Android's default browser, share a single HTTP or HTTPS URL as plain text to **Open With Style**. The selector waits for a tap even with automatic opening configured. It builds a fresh VIEW request, keeping the URL including its query and fragment, and drops sender extras and grants. Shared captions, multiple URLs and file streams are unsupported.

## Open in HarmonyOS in test8

Enable **HarmonyOS integration → Enable system tools**. The blue **Open in HarmonyOS** button appears below the apps when the Huawei chooser matches. Huawei decides which app receives the request and may open it immediately. The separate **Huawei Preview** entry still uses its own handler.

- **Selector actions** toggles the button globally. Tap **By type**, choose a content type and select a position, preference or **Hide for this type**. Holding the blue button opens the same settings for the current type. The global switch takes priority.
- **Pin above apps** moves the button above the grid. **Prefer (confirm first)** also replaces the type's opening preference. When no rule matches, the app asks for confirmation after the configured delay, including when set to Immediate. Cancel to choose another app. Select **Options → Always ask** to stop the prompt and leave the button pinned.
- App allowlists suppress the button because the final recipient is unknown. Hiding FeatureFramework also hides it. If the handler is unavailable, normal app selection remains available. Bundled samples never start a countdown.
- On Android 9+, eligible manual file taps can remember consent per file type for the Huawei chooser. This trusts Huawei to select the receiving app. The preference never skips confirmation for links or countdown prompts. Placement and consent stay on the device. The opening preference is included in settings backups.

### Handler checks

Open **HarmonyOS integration → Advanced → Handler checks**. The report tests standard Android requests against the chooser, share and preview activities. It compares HTTP, HTTPS, RTSP and 14 local MIME types without opening files or links. It cannot enumerate every supported scheme. The last direct launch result records a fixed destination label and whether Android accepted the request. Check the receiving app to confirm playback or display.

Use **Try a public link → HarmonyOS integration** or **Local samples → PDF → Options → System tools → HarmonyOS integration**. **Huawei Open With** appears for a matching Android chooser or view request. **Huawei Share** requires a matching send request. Both menu actions always ask for confirmation. If absent, use **System open** or **System share**. The dedicated Huawei Share activity did not match the tested requests on the owner's device.

### Individual selector entries

1. Open **HarmonyOS integration → Enable system tools → Huawei entries**. Turn on **Show matching Huawei entries** and tap **Done**. This second switch starts off, including on upgrades.
2. Tap **Local samples** and pick **Audio**. Try **Huawei Music** and **Huawei Preview** separately. The MP3 plays a quiet two-second tone. Try **Video** with Preview, then **PDF** with Preview and HUAWEI Docs. The JPEG image checks whether another handler is available. These four bundled files work offline. The private sample provider grants read-only access to individual examples. Automatic launch is suspended for samples.
3. Open an HTTP(S) link through the selector to try **Huawei Browser**. It receives the complete URL without a MIME type. The confirmation identifies the package and activity even when renamed.
4. Hold an entry to pin it, hide it for this type, or choose **Change name or icon**. The six icon options use Android system drawables. Names and icons apply across types and stay outside backups. Use **Options → Edit apps** to drag entries within their pinned or unpinned group.
5. **Huawei entries → Exported activities** lists exported activities Android reports for the FeatureFramework package, including disabled or permission-protected ones. The report launches nothing. Only known matching handlers appear as individual selector entries.

Selector entries respect package allowlists and package hiding. An existing automatic package target keeps its original entry and forwarding behavior. If no activity matches, normal Android selection remains available. Duplicate visible names get numbers in package order. Hold a numbered entry to identify it.

**Show details** reveals the package and activity. On Android 9 or later, eligible manual file opens from the selector offer a checkbox to skip future confirmation for that activity and MIME type. This includes real files of the same type if you opt in while testing a sample. Each open still requires a tap. The choice is local, excluded from backups and tied to the current signer, install time and update time. Use **Huawei entries → Forget trusted destinations** to reset all choices. Links and actions from the integration menu always ask.

### System tools and link tests

Enable system tools, tap **Try a public video → HarmonyOS integration**, then compare **FeatureFramework · Browser**, **SearchApps**, **Open as URL** and **Open as video**. The first two send an untyped web link to a specific Android activity. The URL action opens the system picker without a MIME type, while video uses a detected video type or `video/*`. All preserve the complete original link. **System share** uses the system share panel.

For real requests, use **Options → System tools → HarmonyOS integration**. Try **HUAWEI Docs** with a harmless local PDF. The selector grants read access only. A handler that accepts local files may be absent for HTTPS PDF links. **Advanced diagnostics** compares synthetic typed and untyped HTTPS video requests, RTSP, HTTPS PDF and local content types. It sends nothing to handlers.

Direct actions appear only when the expected exported Android component matches the request. Open With Style checks again after confirmation. It does not authenticate the publisher or retry with a different app. Use public samples until you trust the destination. The menu is independent of normal app rules and hidden apps.

System tools start disabled. If you enabled them in test3, the selector now shows quick actions. Use **Selector actions** to hide any or all buttons. Each action stops the countdown and asks before sending or copying real data.

- **System browser** asks for a browsable HTTP(S) handler with the complete URL and no MIME type. The system may offer other link handlers. For streams and files, **System open** keeps the supplied type. **System share** uses the system picker. **Copy URL** appears only for links.
- **Try a public video** and **Try a public PDF** use an MDN flower clip and a W3C sample document. Opening sends a typed HTTPS link. Sharing sends the link as text. To test local file access separately, open a harmless PDF from a file manager and use **System open**. Verify that the recipient displays the document.
- Diagnostics show exported activity names for synthetic requests. Compare the entries under FeatureFramework, SearchApps and HUAWEI Docs if present. A component name alone cannot identify a native bridge.

1. Open **HarmonyOS integration → Advanced** in the launcher. **Compatibility diagnostics** lists the Android API, manufacturer, model and Android-visible packages for synthetic requests. It does not open links, upload results or identify native apps. A handler may appear in Android discovery but be unavailable in the system picker. Redact app names if sharing screenshots.
2. Turn on **Enable system tools**. Use **Try a public link** to try opening and sharing `https://example.com/` separately. Compare the available apps and whether the chosen app receives the link in DroiTong and EasyAbroad. Do not assume the environments share settings. A system picker can open a sole handler immediately.
3. For an actual HTTP(S), RTSP(S), RTMP or `content://` VIEW request use **Options → System tools**. These manual actions bypass the selector's hidden-app and rule filters. Opening sends the original URI and supplied type. Sharing sends plain text for URLs or a read-only stream for content. No arbitrary incoming extras are copied. File access may not cross environments. On Android API 24+ the chooser is asked to exclude both selector packages. The return marker guards against recursion.
4. **Copy original URL** includes all parameters. The app marks the clipboard sensitive on API 24+ but other software may still read it. Use only with trusted recipients. For **Add shortcut**, use the target app's documented custom scheme, e.g. `player://open?url={url}`. The example is illustrative. One percent-encoded URL replaces `{url}` in a path or query. A prefix ending in `/` or `=` can omit the placeholder. Any app can register a scheme. Confirm the destination before sending sensitive links. Shortcuts and opt-in are local and excluded from settings backups.

The standard APK requests no permissions. An Android package visibility query for text sharing supports diagnostics. Android and the receiving app may process URLs, previews or files outside the selector. Normal direct forwarding remains independent of these tools.

## Use

Install the preview APK and open **Open With Style** to configure it. When another app opens a link or file, select Open With Style in the system chooser. Prefer **Just once** while testing. Some Android versions require selecting it as the default browser for ordinary web links. Android may send verified links directly to their associated app. Embedded browsers, explicit intents to another package and apps outside a compatibility environment can bypass the selector.

- Tap an app to open. Hold it to favorite, hide, move or set it for automatic opening. Favorites stay pinned first. In **Options → Edit apps**, tap several apps to pin, unpin or hide them. Hold and drag within the pinned or unpinned group to save a manual order. Use **Hidden apps** to restore individual apps. Usage counts and times reflect successful launches requested through this selector.
- In **Options**, change sorting, restore this type's apps or open settings. The launcher can also restore all hidden apps. The default is always ask, including when one app matches. Auto-open delays range from immediate to 30 seconds. Tap Cancel to stop a countdown. Returning from the background cancels automatic opening.
- Choose a content type, then **Layout and preview** to adjust grid/list, columns, icon size, sheet height and preview separately. Columns fit the available width. The theme is global. Test1's layout becomes the default. An enabled test1 preview becomes filename-only. Host and path remain available by choice. Network queries, credentials and fragments are excluded.
- **Options → Create rule** opens an allowlist draft using the current host, port and extension. With no extension, the draft uses MIME if available. Pick compatible apps, review the conditions and save. Quick rules go first. **Ignore rule once** shows all compatible, non-hidden apps for this request and stops automatic opening. For an immediate rule, edit it in the launcher.

### Backups

**Settings backup** uses the Android system document picker on API 19 or later. Select a local folder. The unencrypted JSON contains preferences, app package IDs, usage counts, times and routing conditions including private hosts. Keep it private. Import validates the document and asks before replacing all settings. Only import trusted files. The size limit is 1 MiB. No storage permission is requested.

### Example: private server MP4

1. In **Routing rules**, tap **Add rule**. Name it and enter the server IP or hostname, optionally followed by `:port`. Omit the protocol here. Without a port the host matches any port. Use `mp4` for the extension. An optional pattern such as `http://*/media/*` matches the entire scheme, host, port and encoded path. `*` matches any sequence. Hostnames are lowercased; paths are case sensitive. Query and fragment are ignored. MIME accepts exact values or `video/*` style wildcards.
2. Select OpenCode as the source if visible, or enter its installed package name. Android often supplies no `getCallingPackage()` for ordinary VIEW requests. Enable **If source is unknown** to fall back to the other conditions. A known different caller still fails. Leave source empty to apply to every caller. Never treat this as an access-control mechanism.
3. Select **Show selected apps only** and pick MX Player Pro, VLC, ADM and Web Video Caster. If the app picker misses an installed app, enter its exact package ID in the comma-separated list. Save. Rules run top to bottom, first match wins. Edit a rule to move it up. Apps must still be visible to the OS and resolve a compatible intent. An empty allowlist result does not silently fall back to other apps.
4. For **Open automatically**, select one package. The delay for the detected type applies. If unavailable or hidden, the selector asks. **Always ask** rules override automatic opening. Avoid saving access tokens in any field.

## Architecture and privacy

`app/src/main/AndroidManifest.xml` retains the upstream aliases and metadata IDs. `FileHandlerActivity` and its browser subclass `SiteHandlerActivity` host the compact dialog. `Resolver` performs provider metadata and package queries off the UI thread. It tries the original action, data and type first, then supplemental MIME or untyped probes for media and links, and a scheme fallback. `Utils` retains upstream dispatcher exclusions. The first matching exported activity per package wins. Both selector packages are excluded.

`Routing` derives local metadata from the path, optional provider display name and MIME type. `Choices` stores rules, preferences and usage per category in private SharedPreferences. `HandlerListActivity` edits these settings. No upstream database migration is needed. Uninstalling or clearing the fork removes this state.

Forwarding clones the incoming Intent, clears package/component/selector restrictions, addresses the selected activity, and keeps the original URI, extras, ClipData and grants. Only supplemental matches may change the MIME type. A security failure retries within the same package. A marker rejects returned intents and a short cooldown suppresses immediate repeated automatic launches. Apps that build fresh intents and discard extras can still return to the chooser.

**Requested permissions: none for standard, Internet only for streaming.** Neither build requires storage, installed-app inventory permission, usage access, root or a background service. Manifest `queries` allow discovery of relevant handlers under Android package visibility rules. The app picker reads OS-visible apps locally. Content access relies on a sender-provided URI grant. The legacy `file://` workaround cannot grant file access. No analytics, crash sender or app logging. Cloud backup and preference transfer are disabled. Android itself and recipient apps control their own logging and network access.

## Build and verify

Use Linux, JDK 17 and the Android SDK with accepted licenses. Set `JAVA_HOME` to JDK 17 and `ANDROID_HOME` to the SDK root. Install the command-line tools and run:

```sh
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/35.0.0:$PATH"
sdkmanager 'platforms;android-31' 'build-tools;30.0.3' 'build-tools;35.0.0' 'platform-tools'
bash gradlew --no-daemon clean :app:test :app:lintDebug :app:lintStreaming :app:assemblePreview :app:assembleStreaming :app:assembleDebugAndroidTest
apk=app/build/outputs/apk/preview/app-preview.apk
# For the optional network build, use apk=app/build/outputs/apk/streaming/app-streaming.apk
apksigner verify --verbose "$apk"
aapt dump permissions "$apk"
sha256sum "$apk"
```

The standard build now uses `app.openwithstyle.selector` without a Gradle flag. Gradle 7.5 and Android Gradle plugin 7.4.2 are pinned. First build downloads dependencies. `preview` is non-debuggable and signed with the local Android debug key for testing. Reuse the same keystore for updates. Other keys will change the checksum and require a fresh install. For distribution, build `:app:assembleRelease` and sign the unsigned APK with your own secure release key. No key is in this repository.

### Emulator regression checks

Use a disposable AOSP 35 phone emulator with English UI and a software keyboard. These developer tests use ADB. Normal operation does not. The smoke script **clears the fork's data**. The separate test APK contains a synthetic sender, file provider and MIME-only test player. Do not install it on your phone.

```sh
export ANDROID_SERIAL=emulator-5586  # replace with your disposable emulator
adb install -r app/build/outputs/apk/preview/app-preview.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
bash tests/resolve.sh
python3 tests/test3.py  # start with experiments off and no saved shortcuts
python3 tests/test4.py  # clears selector settings on the disposable emulator
python3 tests/test5.py  # clears settings; expects no Huawei handlers
python3 tests/test6.py  # clears settings; checks read-only access to all four samples
python3 tests/test7.py  # clears settings; checks diagnostics and missing handlers
python3 tests/test8.py  # clears settings; checks visibility controls and normal forwarding
python3 tests/test9.py  # also install upstream 1.4.16 first; clears settings and temporarily changes the browser role
python3 tests/test10.py # clears settings, switches link handlers, restores defaults and checks a synthetic receipt
python3 tests/test11.py # replaces emulator clipboard and checks the complete pasted report
python3 tests/smoke.py
python3 tests/test14.py # clears settings; checks link modes, temporary default, search and rules
python3 tests/test17.py # resets registrations and checks download paths, delivery, isolation and APK report
python3 tests/test18.py # resets registrations and checks release pages, switch isolation, forwarding and report
python3 tests/test19.py # clears settings and checks quick access, website precedence, hiding and allowlists
python3 tests/test20.py # 1080x2400 at 320 dpi, clears settings and checks selector controls, clipboard and rule warnings
python3 tests/test21.py # same size, fresh AOSP only; clears settings, installs and removes a simulated Huawei framework
# Test temporary downloads and range streaming on a fresh AOSP emulator. The test uses 10.0.2.2 to reach a loopback HTTP server on the host.
adb install -r app/build/outputs/apk/streaming/app-streaming.apk
python3 tests/test21.py --stream
python3 tests/test21.py --selector # checks hiding, signed forwarding and unsupported image handling
python3 tests/test27.py # fresh emulator; checks wide panel, capped tiles, Search, edit selection and fold resize
python3 tests/test29.py # disposable emulator; clears settings and resets display size and density after testing two-pane navigation
python3 tests/test30.py # disposable AOSP 35 at 1080x2400, 320 dpi; clears settings, resets registrations, requires current test player
python3 tests/test31.py # disposable AOSP 35 with test player; clears settings, resets handlers and display overrides, checks preset and panel bounds
python3 tests/test32.py # disposable AOSP 35 with test player at 1080x2400, 320 dpi; clears settings, checks search, customization, favorites, suggestions and web filtering
python3 tests/favorite_drag.py # same disposable setup; checks a real drag gesture and persistence without changing the main sort mode
python3 tests/test33.py # same disposable setup; clears settings and checks themes, panel, labels, reset and signed URL delivery
python3 tests/icon_picker.py # same setup with Pillow and DocumentsUI; creates and removes Download/ows33-icon-test.png and verifies rendered pixels
python3 tests/test34.py # same disposable setup; clears settings and checks CIDR rules, conflicts, rule copy/import, website lists and four-hour temporary routing
python3 tests/test35.py # same disposable setup; clears settings, resets font scale and checks undo, history clearing, resets, large text and startup timing
python3 tests/test36.py # disposable AOSP 35 with SDK build-tools and debug keystore; installs 24 temporary apps, imports 100 rules and checks long labels, large text and resized windows
python3 scripts/release_check.py --skip-build # offline artifact, unit, lint, manifest, permission and signing check after a build
# For startup cleanup, install the debug APK temporarily so run-as can seed a stale file.
bash gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
python3 tests/cache_cleanup.py
adb install -r app/build/outputs/apk/preview/app-preview.apk
# Run these two tests on a disposable emulator at 920x1600 and 320 dpi with default font scale.
python3 tests/test15.py # clears settings, installs two temporary handlers and removes them
python3 tests/test16.py # clears settings and exercises themes, accents, preview, names and pinned delivery
python3 tests/test13.py pinned # checks multi-pin and delivery in list mode
python3 tests/test12.py # additionally install test11 alongside upstream and test13 for this ordering check
```

For upgrade coverage on a fresh disposable emulator with the current fixture installed, install the saved test12 APK first and run `python3 tests/test13.py seed`. Install test13 using `adb install -r`, then run `python3 tests/test13.py check`. Separately run `python3 tests/test2.py seed` on test13, then repeat with `check`, `backup`, `drag` and `theme` as arguments. The backup test expects an unused `OpenWithStyle.json` filename in Downloads. The theme test uses Python Pillow. These tests clear app data.

The fixture checks exact URL delivery and forwarding of PDF ClipData and grant flags. Its provider and receiver share a UID, so it cannot prove independent file readability. The sender targets an alias explicitly. The resolution tests exercise manifest matching separately.

### Device acceptance checklist

- Keep the original installed. Confirm the fork appears inside the same Android environment as OpenCode and the intended players. Check that neither selector appears inside the fork.
- From OpenCode, try an ordinary HTTP MP4 on a private address and nonstandard port. Repeat with a disposable signed link. Test MX Player Pro, VLC, ADM and Web Video Caster individually. Verify playback or download at the recipient; do not share the real URL in a bug report.
- Compare host-only, strict source and unknown-source fallback rules. Try a different host, missing player, cancellation, rotation, returning from a player, and repeat opens. Check for duplicate launches.
- Open downloaded PDFs, images, audio, office documents, archives and an APK through a file manager. Verify actual readability. Try MKV, WebM, HLS and RTSP. Check grid/list, themes, large fonts, folding and split-screen. Record OS version, app versions and redacted outcomes.
