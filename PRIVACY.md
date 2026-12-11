# Privacy Policy — SQAppsFreezer

_Last updated: 2026-12-11_

SQAppsFreezer is a **100% offline, on-device** application. It has **no internet
permission** and cannot transmit anything anywhere.

## What we collect

**Nothing.** There is no account, no analytics, no crash reporting SDK, no ads,
and no telemetry. The app does not request the `INTERNET` permission at all.

## What stays on your device

All data the app creates lives only on your device:

| Data | Where | Purpose |
|------|-------|---------|
| App list & freeze state | Local Room database | Remember what you froze |
| Profiles & schedules | Local database | Apply freeze groups/automation |
| Action log | Local database | Show "Recent activity" |
| Crash log | App's private storage | Help you diagnose a crash |
| Theme & settings | Private SharedPreferences | Remember your choices |

None of this is ever uploaded, shared, or sold.

## Permissions & why

- **Shizuku (`moe.shizuku.manager.permission.API_V23`)** — runs freeze commands with
  elevated privilege through the Shizuku app *you* installed and approved. No root.
- **`QUERY_ALL_PACKAGES`** — list installed apps so you can choose what to freeze.
- **`PACKAGE_USAGE_STATS`** — power the Zombie Detector and last-used times.
- **Accessibility Service (optional)** — a fallback freeze engine used **only** if
  Shizuku is unavailable. It never reads or stores screen content, text, passwords,
  or personal data. You can disable it anytime in **Settings ▸ Accessibility**.
- **`POST_NOTIFICATIONS`** — show freeze/unfreeze results.
- **`RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, `WAKE_LOCK`, `SCHEDULE_EXACT_ALARM`** —
  keep the freeze watchdog and your schedules working.
- **`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** — so your OEM doesn't kill the watchdog.
- **`VIBRATE`** — haptic feedback on bulk actions.

## Children

Not directed at children. No data is collected from anyone.

## Changes

Any change will be published in this repository's history.

## Contact

Open an issue on the project's GitHub repository.
