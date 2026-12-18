# Changelog — SQAppsFreezer

All notable changes are listed here. Format loosely follows
[Keep a Changelog](https://keepachangelog.com/). Versions use a `__BANNERISM__`
suffix shown in the system App info.

## [1.3.30] — 2026-12-18 (OFFICIAL RELEASE)
### Fixed — Clones
- **Clone freeze state now sticks.** Clone apps are persisted in the database
  (keyed `pkg@uN`), so after freezing a clone the button flips to **Thaw** —
  and stays correct across app restarts.
- **Thaw works on clones.** Unfreeze targets the clone's real package + user.
- **Clone scan is fast** — 2 shell queries per user (was 1 per app), and the
  frozen state of every clone is read in the same scan.
- Clone verify (L3/L4) now uses targeted per-package queries; L4 Nuclear
  reports success correctly (uninstalled-for-user = frozen).
- Integrity check skips clone rows (no startup shell spam).
- **Scanning with Shizuku offline no longer wipes saved clone rows.**
- **L4 Nuclear-frozen apps are never pruned** from the app list (they are
  uninstalled-for-user by design, so they can always be unfrozen here).
- **Integrity Check requires Shizuku** — running it offline can no longer
  flip every frozen app to unfrozen.
- **Clones appear only in the CLONES tab** (no more double entries), and
  Freeze All no longer bulk-freezes clones — manage them individually.
- One failing app can no longer cancel a parallel Freeze/Unfreeze All batch.

### Changed — Speed
- **Freeze All / Unfreeze All are now parallel** (4 concurrent Shizuku
  commands) instead of one-by-one — dramatically faster on large lists.

## [1.3.29] — 2026-12-15 (shipped in v1.3.30)
### Fixed (v1.3.28 regression — freeze was completely broken)
- **`runShell` timed-wait deadlock**: the v1.3.28 rewrite used
  `Process.waitFor(60, SECONDS)`. Shizuku's `ShizukuRemoteProcess` does not
  override that method — the default waits on a lock that only its own
  no-arg `waitFor()` notifies, so every shell command timed out after 60s
  and returned -1. Every freeze failed, fell through to Accessibility
  (opening App Info per app), and clone scan returned empty. Fixed with a
  waiter thread calling the no-arg `waitFor()` (the concurrent stdout/stderr
  drain threads are kept, so the pipe-deadlock protection remains).
- **EngineRouter fall-through**: when Shizuku is available but its freeze
  fails, its error is now returned immediately — Accessibility is only used
  when Shizuku is offline, so a failed freeze can never spam App Info.
- **Accessibility `tapForceStop`**: the Settings-window check now polls
  inside the timeout instead of one snapshot right after `startActivity`
  (which always saw our own window and bailed), and a successful first
  "Force stop" tap counts as success even without a confirmation dialog.
- **L1 Throttle command** reverted to the proven v1.3.27 form
  (`am set-inactive <pkg> true`, no `--user`); unfreeze likewise.
- **Clone-scan message** now distinguishes "Shizuku OFFLINE" from "no dual
  apps on this device" instead of always blaming Shizuku.
- Package-name regex relaxed to allow digit-leading segments (quoting still
  provides the injection defense).

## [1.3.28] — 2026-12-15 (shipped in v1.3.30)
### Security
- **Shell-injection hardened**: package names are validated
  (`^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+$`) and single-quoted before
  reaching `sh -c`; imported profile JSON drops anything else. A malicious
  shared profile can no longer execute shell commands as UID 2000.
- **No cloud backup**: `allowBackup=false` + data-extraction rules exclude the
  DB, prefs, and crash log from backup/device-transfer.
- **Crash log** is internal-only now (was also written to external storage)
  and rotates at 256KB.
- **Accessibility service** trimmed to `typeWindowStateChanged` only; it now
  verifies it is on the system Settings screen before tapping Force stop, and
  the description honestly states it taps Force stop/OK there.
- **WebViews** (loader + background animation): JS disabled, file/content
  access disabled (the bundled animation is pure CSS), loader WebView destroyed
  on dispose.
- **Signing**: v1 scheme off (minSdk 29); build fails fast with a clear message
  if `keystore.properties` is missing/incomplete instead of an unsigned APK.
### Fixed
- `runShell` no longer deadlocks on large stderr (drains both streams;
  60s timeout via a waiter thread — see the 1.3.29 fix above for why the
  timed `waitFor(timeout)` form must never be used with Shizuku processes).
- EngineRouter no longer lets Accessibility's "nothing to undo" success mask a
  failed Shizuku unfreeze; `isFrozen` prefers the Shizuku verdict.
- L1 Throttle / L2 Suspend verification corrected (enabled-state can't verify
  them; shell exit code is trusted, integrity checks never flip their state).
- Boot/Panic receivers use `goAsync()`; boot reconcile only runs with Shizuku;
  PanicReceiver now unfreezes clones with the right userId.
- Deleting a profile cancels its schedules/alarms and clears `profileId` on apps.
- Freeze failures no longer flip a frozen app's DB state to unfrozen.
- Scan prunes uninstalled apps (clone `@` keys excluded) and logs older than 30d.
- Shizuku binder listeners removed in `onCleared()`; RAM-detail scans are
  single-flight; Setup crash-log read moved off the main thread.
- Watchdog no longer double-registers the screen-off receiver.
- Gaming QS tile uses the profile's own level and records `profileId`.
### Changed
- Room: `exportSchema=true` (schemas in `app/schemas`), destructive-migration
  fallback removed — future bumps need real migrations, data is never wiped.
- `gradle.properties`: Termux aapt2 override moved to `~/.gradle/` (user-level),
  so the repo builds on any machine / F-Droid.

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
