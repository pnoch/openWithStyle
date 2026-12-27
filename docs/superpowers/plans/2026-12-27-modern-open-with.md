# Modern Open With implementation plan

**Goal:** Preserve upstream Android routing while adding private local rules and a compact selector.

**Architecture:** Keep the manifest aliases, Java dialog activities, PackageManager discovery and explicit forwarding. Separate matching from launch. Use native widgets and private preferences for per-type settings and ordered rules.

**Spec:** User brief and [baseline](../../upstream-audit.md). Keep API 15/31, MIT attribution, no permissions. No HarmonyOS claim before owner tests.

- [x] Audit, build, inspect signatures and run original on disposable AOSP 35.
- [x] Check package identity, set `app/build.gradle` application ID, install both apps, compare typed and untyped MP4 and PDF resolution.
- [x] Add failing routing and emulator tests. Cover lookalike hosts, absent caller, signed query, typed-only handlers and recursion.
- [x] Update `FileHandlerActivity` and `SiteHandlerActivity` to show a themed, responsive grid/list. Preserve original URI and grants, filter handlers before decisions, stop timers on departure.
- [x] Add local rules, per-type sorting and management, extra manifest filters and settings. Remove reporting and backup.
- [x] Run unit tests, emulator receiver tests, inspect merged APK, sign, verify and checksum. Document build and pending owner tests.
- [ ] Owner device acceptance on HarmonyOS 7, including real OpenCode, MX Player Pro, VLC, ADM and Web Video Caster.
