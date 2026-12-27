# Changelog

## 2.0.0-test1

- Forked Better Open With 1.4.16 under `org.openwithstyle.selector`. Retained upstream intent aliases and SDK levels.
- Replaced the legacy dialog and settings with native Java views. Added system theme, optional preview, favorites, manual ordering, local usage sorting and per-type automatic opening.
- Added ordered rules, private server matching, media discovery probes and extra stream, APK and archive filters. Removed early launch shortcuts and guarded against forwarding loops.
- Removed ACRA and all runtime libraries. Replaced upstream database preferences and predefined site groups with new local preferences and editable rules. Settings are separate. The new interface is English only; upstream translations and the legacy settings UI remain in repository history.
- Added JVM tests, emulator fixtures and a signed preview build. HarmonyOS validation is pending.
