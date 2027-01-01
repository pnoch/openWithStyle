# Changelog

## 2.0.0-test36

- Add an offline release check for builds, unit tests, lint, manifest filters, permissions, signing certificates and source archive payloads.
- Add a stress test with 24 temporary apps, 100 imported rules, long labels, larger system text and narrow, phone, landscape and wide windows.
- Add a Huawei and EMUI device checklist and document known platform limits and the shared preview signing certificate.
- Move remaining countdown and checkbox literals to string resources and use the copyright symbol in the license text. Manifest filters and permissions stay unchanged.

## 2.0.0-test35

- Add one-request undo after hiding apps, including multi-app edits, and undo after deleting a rule.
- Show counts of rules, website preferences, renamed apps, groups and shortcuts before replacing settings from a backup.
- Reset layout and appearance, app choices and routing, or everything for one content type without changing other types or global rules.
- Add a Usage history screen with separate clearing for usage counts and suggested-site history.
- Expose combined setting labels and values to accessibility services and verify large-font layouts and minimum touch bounds.
- Cache rendered icons within the process by size, theme colors and package update time.

## 2.0.0-test34

- Match literal IPv4 and bracketed IPv6 CIDR ranges in routing rules without DNS resolution. Validate ranges in the editor and backups.
- Report duplicate rules, conflicting outcomes and covered rules separately. Show all matching rules in the offline tester.
- Copy a saved rule as JSON and import a validated rule without replacing settings.
- Add per-website app lists in **Quick access**, with one-request bypass and settings backup support.
- Extend temporary defaults to four hours and show remaining minutes on the settings screen.
- Pause an active countdown in place on touch so holding an app still opens its menu without a layout shift.
- Skip redundant row-zero scroll restoration when returning from the quick-rule editor, avoiding a `GridView` crash.

## 2.0.0-test33

- Add fixed HarmonyOS light and dark palettes alongside the system-following option.
- Preview and reset panel corners, opacity, dimming, icon-only grid, label size and line limits for the active layout. Include these settings in backups.
- Customize Android selector icons by content type with built-in symbols or private image thumbnails. No new permissions.
- Prevent emulator tests from reading stale screen data during activity changes.

## 2.0.0-test32

- Search setting names and jump to the relevant page. Adjust the selector from Options while choosing an app.
- Reorder favorites independently of the main sort. Save favorite order in settings backups.
- Add opt-in suggested apps based on local site and content-type usage. Disable suggestions to clear the site history for that type.
- Add **Focus web links** to reduce unused choices and **Show all once** to reveal other eligible apps. Keep hidden apps and allowlist rules in force.

## 2.0.0-test31

- Add **Apply EMUI preset** and warn when EMUI compatibility and HTML pages overlap. The preset enables general and plain web links and disables the extra HTML registration.
- Add selector width and vertical position controls alongside tile spacing in **Panel and screens**. Existing installations keep automatic width and bottom placement.
- Allow a separate layout per content type for windows at least 600 dp wide. Save both layouts in backups and keep routing and URL visibility shared.
- Preserve the test30 manifest registrations, permissions and signing certificate.

## 2.0.0-test30

- Add disabled-by-default HTTP(S) handlers for plain VIEW requests and `.html` or `.htm` pages. The 34 previous filters remain unchanged.
- Add an optional pause for automatic opening of LAN pages in Links. Android cannot select private IP ranges in an intent filter.
- Compare synthetic HTML and extensionless requests under **Web links → Link handlers → EMUI and LAN**. The report omits the test addresses.
- Keep both APK permission sets and the update signing certificate. EMUI chooser behavior still needs device testing.

## 2.0.0-test29

- Add a sidebar to main settings at 600 dp and wider. The active section and content type carry over when the app switches to the phone layout.
- Show a live sample in Appearance and App layout sized for the detail pane. Scroll settings independently of navigation.
- Keep the existing HarmonyOS tools screen, backup dialog and rule forms. Both APKs retain the test28 signing certificate, permissions and 34 intent filters.

## 2.0.0-test28

- Make Search, List/Grid and Options quiet header controls and tighten their spacing while keeping 48 dp touch targets.
- Cap wide tiles at 104 dp and center the grid when fewer columns fit, with ripple feedback for buttons, tiles, rows and list entries on Android 5 and newer.
- Both builds update test27 in place with unchanged permission sets and all 34 intent filters. Tested on Android 15 at phone and 1024x768 dp sizes.

## 2.0.0-test27

- Expand the selector to 94 percent of wide windows, balance automatic grid columns between seven and nine, and add a **Search** shortcut in the header. Settings pages adapt to wide windows with a 920 dp maximum, and explicit grid columns now go up to 10.
- Declare resize support and handle fold, rotation and split-screen changes in the selector without losing edit selection or scroll position. A resize cancels an in-progress countdown.
- Both builds update test26 in place with unchanged permission sets and all 34 intent filters. Tested on Android 15 at phone and 1024x768 dp sizes; Huawei foldable confirmation is pending.

## 2.0.0-test26

- In the streaming APK, choose **Open cached** for the same link and MIME type or **Download again** for a fresh copy. Reopening keeps the original expiry time.
- Retry an interrupted foreground download once when the server can verify the remaining bytes with a strong ETag and an exact byte range.
- Verified on an Android 15 emulator with a simulated Preview handler. Both APKs retain their permissions and all 34 intent filters.

## 2.0.0-test25

- Tap **Huawei Preview** directly in the main selector for a confirmed temporary download in the streaming build. This uses the regular file handoff that played a video on the owner's HarmonyOS 7 phone with test24. The separate streaming option remains experimental.
- Support direct audio, image and PDF downloads when the device exposes a matching Preview handler. Downloads show speed and estimated remaining time.
- Under **HarmonyOS integration → Preview cache**, inspect or delete the temporary file and set cleanup to 5 minutes, 15 minutes, 1 hour or 4 hours (default).
- Both APKs update test24 with unchanged permission sets and all 34 intent filters. New paths tested on an Android 15 emulator with a simulated Huawei receiver.

## 2.0.0-test24

- In the streaming APK, tap **Apps → Download for Preview** for a private temporary copy. Preview opens the finished download through a regular read-only descriptor. **Stream to Huawei Preview** remains available separately.
- The download needs a direct URL with a known size up to 4 GiB. Keep the progress window open. Cancel to discard the partial copy. **Stream diagnostics → Delete file** removes the current download. Replacement, session expiry and startup also trigger cleanup.
- Both builds update test23 in place. No permission or intent filter changes. Huawei playback of downloaded videos needs device confirmation.

## 2.0.0-test23

- The streaming APK buffers up to 64 KiB before opening Preview and supports shorter HTTP ranges down to 4 KiB or the end of the file. A simulated receiver reproduced a 32 KiB server limit failure on test22 and passed on test23.
- **HarmonyOS integration → Stream diagnostics** shows the latest attempt without URLs. **Test sample → Open** uses the same proxy descriptor with the bundled MP4 and no network requests.
- A Huawei user reported that Preview opened but failed on test22. The device-specific cause remains unknown. Both APKs update test22 in place with unchanged permissions.

## 2.0.0-test22

- The optional **streaming APK** adds **Apps → Stream to Huawei Preview** for direct MP4, WebM and MKV links on Android 8+. It requires Internet permission, a matching local Preview handler and a server supporting byte ranges. Confirm the server before streaming. HTTP is unencrypted. Redirects are blocked.
- Preview receives a temporary read-only content URI. The original URL stays out of the URI and the app writes no video file. The session lasts up to four hours, ends on process death and is replaced by the next stream.
- The standard APK still requests zero permissions. Both builds retain the application ID, signing certificate and 34 intent filters. They replace each other in place.
- Tested random access with a simulated Preview on Android 15. Playback on HarmonyOS needs device confirmation.

## 2.0.0-test21

- Tap **Apps** beside **Open in HarmonyOS** with matching Huawei entries enabled, or use **Options → HarmonyOS apps**. The blue button keeps its existing behavior.
- Offer **Huawei Preview** for HTTP(S) video links when its exact activity matches a typed or plain URL request. Links always require confirmation. Hidden entries stay hidden and app allowlists suppress the new menu.
- Add typed and plain HTTP and HTTPS MP4 probes to **Handler checks**. Direct online playback needs Huawei device confirmation. Android 15 emulator tests used simulated handlers.
- Install over test12 through test20. The preview signing key, all 34 filters and zero requested permissions remain unchanged.

## 2.0.0-test20

- Enable **Expandable selector** and **Recent apps row** per content type under **Layout and preview**. Tap or swipe the Expand or Collapse label.
- Reorder the three system buttons under **HarmonyOS integration → Button order**.
- Tap **Open copied link** to choose an app for a single HTTP(S) text link. Clipboard access requires a tap. Automatic opening stays paused.
- **Routing rules** warns when an earlier rule covers a later one. Partial overlaps can go undetected.
- Install over test12 through test19. Huawei device confirmation is pending.

## 2.0.0-test19

- Hold an Android app and choose **Quick access** to save a website preference, assign a browser or download shortcut, or organize apps into named groups.
- Website preferences apply to the exact scheme, host, explicit port and content type. Existing rules take priority. Shortcuts and groups respect hidden apps and allowlists.
- Install over test12 through test18. All 34 intent filters and the preview signing key are unchanged. Android 15 emulator checks passed. Huawei device validation is pending.

## 2.0.0-test18

- Handle GitHub `/releases/tag/` pages across repositories using **Links** preferences. Direct APK downloads still use **Downloads**.
- **Web links → Link handlers → GitHub release pages** is enabled by default. Use **Compare GitHub release handlers** to check Android's candidates without opening a page.
- Install over test12 through test17 with the same preview key. The 33 existing intent filters remain unchanged. Android 15 emulator checks passed. Telegram routing on Huawei needs device confirmation.

## 2.0.0-test17

- Register 19 HTTP(S) download extensions, including multi-dot GitHub release APK paths on Android 12+. Keep the 32 existing filters and add one download filter.
- Use **Content type → Downloads** for independent preferences. **Web links → Link handlers → Download links** is enabled by default. The selected app handles the download.
- Add **Web links → Compare APK handlers** and a download receipt in **Check next link**. Android 15 emulator checks passed. Telegram routing on Huawei needs device confirmation.
- Install over test12 through test16 with the same preview signing key. No additional permissions.

## 2.0.0-test16

- Add AMOLED black and HarmonyOS-inspired themes, accent presets and custom hex colors.
- Open **Layout and preview → Selector style** for a live sample, adjustable tile height and spacing, transparent tiles, compact controls and icon-only favorites.
- Hold an Android app to rename it for one content type. Settings backups include names and style choices.
- Install over test12 through test15. Existing themes, routing and HarmonyOS handoffs remain available. Tested on Android emulators. Huawei device validation is pending.

## 2.0.0-test15

- Automatic layout fits four columns on a 460 dp phone at normal font size. Larger fonts get wider tiles. Manual column choices still apply.
- Align icons and labels across the grid. Reduce footer gaps while preserving 48 dp minimum touch targets.
- Install over test12 through test14. Link handling and HarmonyOS actions are unchanged. Huawei device validation is pending.

## 2.0.0-test14

- Choose how each Android app receives web links per content type. Automatic remains the default.
- Search visible apps, create a rule for a specific app, or remember a choice for 5, 15 or 60 minutes.
- Match LAN and Internet links offline and test saved rules without opening a URL.
- Keep the test13 package, filters, preview signing key and HarmonyOS handoffs. Install over test12 or test13. Huawei device validation is pending.

## 2.0.0-test13

- Made test12's `app.openwithstyle.selector` the standard application ID after the owner confirmed direct Telegram MP4 selection on HarmonyOS 7. Kept the same intent filters and signing certificate.
- Added per-type compact mode, a scrollable favorites row and Smart sorting. Updated backup validation and made the FeatureFramework label easier to read.
- Added an optional HarmonyOS grid icon and grouped diagnostics under **HarmonyOS integration → Advanced**. Existing confirmations and controls remain in place.

## 2.0.0-test12

- Published a separate package-order experiment (`app.openwithstyle.selector`). Install alongside test11. The launcher and settings heading identify test12.
- Kept all 32 intent filters and priorities unchanged. Excluded the two fork packages and upstream from the new selector's recipients.
- Added an emulator comparison for query order, independent settings and signed URL delivery. The Telegram outcome still needs device verification.

## 2.0.0-test11

- Added **Copy** beside **Close** in the MP4 handlers dialog. It copies the full report and keeps the dialog open.

## 2.0.0-test10

- Added independent registration controls for general browsing, video extensions and typed video links. All three start enabled. Local video now has its own alias.
- Added synthetic MP4 handler comparisons and an optional five-minute check for a single incoming web request. The check records only the entry and three yes/no properties.
- Documented the Telegram routing experiment. Direct selection on HarmonyOS remains unverified.

## 2.0.0-test9

- Added **Web links** to check Android's default browser and compare three sample MP4 routes without opening a URL. The screen offers the system browser role prompt and a shortcut to settings.
- Added a manual Share destination for a single plain-text HTTP or HTTPS link. Shared links wait for a choice and retain signed parameters.
- Compared both selectors on Android 15. The sending app and HarmonyOS environment still need device verification.

## 2.0.0-test8

- Added **Open in HarmonyOS** directly to the selector for matching Huawei chooser requests. Hold the button to pin, hide or prefer it per content type. **Selector actions** controls global visibility.
- Added optional remembered consent for manual file taps. Links and preferred countdown prompts always require confirmation. App allowlists suppress the button. Huawei Preview remains separate.
- Documented test7 device results for web links, JPEG, PDF and MP4. The test8 button was verified with Android emulator stand-ins.

## 2.0.0-test7

- Added Handler checks for Huawei Open With, Huawei Share and Preview. The integration menu offers chooser and sharing actions only for matching standard Android requests. A local status records whether Android accepted the last direct launch.
- Simplified direct confirmations with expandable details. Android 9+ can remember manual file choices per activity and MIME type. Added a reset button. Links and sharing still require confirmation.
- Added color to Huawei icons, numbered duplicate names and adjusted the initial grid height to fit complete rows. Marked Music and Docs as experimental in confirmations.

## 2.0.0-test6

- Added opt-in selector entries for matching Huawei Browser, Preview, Music and Docs activities. Pin, hide, reorder, rename or choose an icon for each. Package rules still apply.
- Added a local report of Android-visible exported FeatureFramework activities and bundled PDF, MP4, MP3 and JPEG samples with read-only grants. No new permissions.
- Verified routing with stand-in recipients on Android 15. Native destinations and file access on HarmonyOS remain unverified.

## 2.0.0-test5

- Added **HarmonyOS integration** to public samples and the opt-in System tools menu. FeatureFramework, SearchApps and HUAWEI Docs appear when their Android activities match. Each direct action requires confirmation.
- Added separate URL and video modes, system sharing and synthetic handler comparisons for HTTPS, RTSP and local content. Normal forwarding and permissions are unchanged.

## 2.0.0-test4

- Added configurable system opening, sharing and URL copying to the selector when system tools are enabled. Existing opt-in settings carry over. Each action pauses automatic opening and requires confirmation.
- Added public MP4 and PDF link tests and activity names in compatibility diagnostics. The normal Android resolver and forwarding path are unchanged.

## 2.0.0-test3

- Added optional system opening, sharing, URL copy and custom app link shortcuts. Experimental actions start disabled. The public example link supports device testing without disclosing private URLs.
- Added local Android-visible handler diagnostics and an emulator fixture for signed URL, share, clipboard, shortcut and read-only file handoffs.
- Retained the normal resolver, application ID, SDK levels and signing identity. No requested permissions. Native app availability in DroiTong and EasyAbroad remains unverified.

## 2.0.0-test2

- Added per-type layouts, icon sizes, column counts, sheet heights and filename previews. Refined spacing, rounded icons, updated the launcher icon on API 21+ and fixed theme changes when returning from settings.
- Added drag reordering, pinned favorites, batch hiding and selective restore.
- Added prefilled quick rules, icon pickers, one-request bypass and local JSON settings transfer on API 19+.
- Kept test1's intent discovery, forwarding, filters, signing identity and SDK levels. No requested permissions. Test2 still needs device verification.

## 2.0.0-test1

- Forked Better Open With 1.4.16 under `org.openwithstyle.selector`. Retained upstream intent aliases and SDK levels.
- Replaced the legacy dialog and settings with native Java views. Added system theme, optional preview, favorites, manual ordering, local usage sorting and per-type automatic opening.
- Added ordered rules, private server matching, media discovery probes and extra stream, APK and archive filters. Removed early launch shortcuts and guarded against forwarding loops.
- Removed ACRA and all runtime libraries. Replaced upstream database preferences and predefined site groups with new local preferences and editable rules. Settings are separate. The new interface is English only; upstream translations and the legacy settings UI remain in repository history.
- Added JVM tests, emulator fixtures and a signed preview build. HarmonyOS validation is pending.
