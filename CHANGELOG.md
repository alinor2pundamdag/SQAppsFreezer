# Changelog — SQAppsFreezer

All notable changes are listed here. Format loosely follows
[Keep a Changelog](https://keepachangelog.com/). Versions use a `__BANNERISM__`
suffix shown in the system App info.

## [1.3.27] — 2026-12-11
### Fixed
- **Profile editor app picker now works** — tapping an app toggles its check
  circle (previously a set was mutated in place, so the UI never updated).
- **Quick Settings tiles** (Panic Unfreeze, Gaming) now run **once** — they were
  collecting an infinite Room `Flow`, so the work never finished / repeated.
- **Boot + Panic broadcast receivers** no longer collect an infinite Flow.
- **Panic Unfreeze All** now awaits each app and reports the **real** success
  count (with notification + haptic), instead of claiming success instantly.
- **L1 Throttle** no longer always reports “Failed”; **L2 Suspend** no longer
  reports a false success.
### Changed
- Schedules: **all profiles** are selectable (was limited to the first 3) and
  the header uses the animated gradient title.

## [1.3.26] — 2026-12-11
### Profiles v2 — full rebuild
- **App picker** with search + filters (All / Frozen / Selected) — build a profile from any apps.
- **Edit / rename** a profile and change its level or members.
- **Thaw** a profile (unfreeze all of its apps).
- **Accurate Apply** — awaits each app, reports the real success count, with notification + haptic.
- **Delete confirmation** dialog.
- **Copy JSON · Share · Export to file · Import paste + Import file.**
- Persisted active profile, empty state, and schedule-usage count per profile.
- No more auto-apply on create. No DB migration required.

## [1.3.24] — 2026-12-11
### Changed
- **R8 minify + resource shrink enabled** — APK reduced ~20 MB → ~3.3 MB.
- Removed an unused launcher drawable.

### Added
- **AI Live Demo** — an animated, self-playing walkthrough (10 steps) on first
  launch and after every update; replayable from Help.
- Background Animation now **pauses** whenever the app is in the background.

### Accessibility
- Full, human-readable Accessibility Service description (label, summary,
  privacy) visible in Android **Settings ▸ Accessibility**.

## [1.3.23] — 2026-12-11
### Added
- **Settings ▸ Background Animation**: ON = live SQAF neon backdrop, OFF = BVC logo.
- Version name now carries the **`__BANNERISM__`** tag.
### Changed
- All opaque card/row backgrounds are now transparent so the backdrop shows
  through; item separation via subtle borders.

## [1.3.22] — 2026-12-11
### Changed
- Release hardening: removed unused WorkManager dependency and the unused
  `SYSTEM_ALERT_WINDOW` permission (permissions 14 → 12).

## [1.3.21] — 2026-12-11
### Changed
- Zombie Detector rows mirror the Apps tab (frozen = red name + "Thaw").
- Gradient animated header for the Zombie Detector.

## [1.3.20] — 2026-12-11
### Fixed
- **Zombie Detector rewrite** — previous version listed your *most-used* apps.
  Now uses per-app RAM (`dumpsys meminfo` via Shizuku) + UsageStats to find real
  background memory hogs; skips system/blocked/foreground apps.

## [1.3.13 – 1.3.19]
- Clone / dual-app detection and per-user freeze.
- Per-app RAM breakdown + compact Monitor.
- Full About & Help pages (swipeable, animated gradient headers).
- BVC backdrop on every screen; frozen app names turn red.
- Cold-start SQAF loading animation (first launch / after reboot / after update).

## [1.0.0 – 1.3.12]
- Shizuku-first freeze engine with L1–L4 levels (L4 = uninstall for user 0).
- Profiles, schedules, watchdog, quick-settings tiles, panic unfreeze-all.
- Glassy navigation (4 styles), hamburger menu, filters, live RAM HUD.
- Setup & Permissions screen, integrity check, on-device crash logging.
