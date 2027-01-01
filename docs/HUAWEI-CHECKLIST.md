# Huawei and EMUI device checklist

Use this checklist on a device where Open With Style is installed. Record the phone, tablet or foldable model, the HarmonyOS or EMUI version, and the Android API level reported by the environment. Do not send private URLs, tokens or screenshots with personal data.

## Install and upgrade

- [ ] Install the streaming APK over the previous test build. Confirm settings, favorites, rules and custom layouts remain.
- [ ] Install the standard APK over the streaming build and confirm the same settings remain. Reinstall streaming if Huawei Preview downloads are needed.
- [ ] Open **About and license** and confirm the expected version.

## Web links and EMUI

- [ ] Open **Web links → Link handlers**. Tap **Restore defaults**, then **Apply EMUI preset**.
- [ ] Open a local page ending in `.html` from the sender that previously showed duplicates.
- [ ] Confirm only one Open With Style entry appears where expected, and the selector opens with compatible apps.
- [ ] Enable **HTML pages** and **EMUI compatibility** together and confirm the duplicate-handler warning appears.
- [ ] Restore the recommended preset after testing.

## Forwarding and downloads

- [ ] Send a Telegram video link and confirm Open With Style opens the selector.
- [ ] Choose VLC and confirm the complete URL, query parameters and fragment reach VLC.
- [ ] Choose ADM for a download link and confirm the download starts.
- [ ] Open a GitHub `/releases/tag/` page and confirm it uses the Links group rather than Downloads.
- [ ] Use **Open copied link** and paste a copied URL. Confirm the selector opens with automatic launching paused.

## Huawei Preview

- [ ] Open a local MP4, MP3 or PDF in Huawei Preview from the selector.
- [ ] In the main selector, choose the Huawei Preview download action for a direct media URL. Confirm the temporary file opens in Preview.
- [ ] If **Apps → Stream to Huawei Preview** opens but does not play, record the device model and firmware version. Streaming remains experimental on some devices; temporary download is the confirmed fallback.

## Layouts and accessibility

- [ ] Fold and unfold the device. At 600 dp or wider, confirm **Separate wide layout** uses the wide settings and the phone view uses the phone settings.
- [ ] Test Automatic, 80%, 90% and 100% width and Top, Center and Bottom positions.
- [ ] Enable icon-only grid and confirm the app names remain available to TalkBack or the screen reader.
- [ ] Increase system font size and confirm selector labels and settings rows remain readable and usable.

## Apps, rules and history

- [ ] Hold an app on a webpage, open **Quick access**, and choose **Choose apps for this website**. Confirm only selected eligible apps appear.
- [ ] Tap **Options → Ignore website once** and confirm other eligible apps appear for that request only.
- [ ] Hide an app and use **Undo hiding**.
- [ ] Delete a rule and use **Undo delete rule**.
- [ ] Open **General → Usage history** and clear usage counts and suggested history separately.
- [ ] Open **General → Reset current type** and confirm the selected reset option affects only that content type.

## Backup and privacy

- [ ] Export settings, change a rule or layout, then import the backup. Confirm the summary counts and replacement dialog.
- [ ] Confirm streaming is the only APK requesting Internet permission and standard requests none.
- [ ] Confirm no analytics, account, tracking or external backend is requested by the app.
- [ ] Confirm custom icon thumbnails survive deleting the original picked image, and **Original icon** removes the override.

## Report

Include the device model, HarmonyOS or EMUI version, Android API level, Open With Style version, exact reproduction steps, and whether the issue also happens in the standard APK. Omit private URLs, signed parameters and tokens.
