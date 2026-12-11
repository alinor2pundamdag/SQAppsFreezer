# SQAppsFreezer v1.3.27 🧊

Bug-fix release — several real bugs found by a full audit, all fixed.

## 🐞 Fixed
- **Profile app picker now selects.** Tapping an app toggles its circle
  (before, the selection was mutated in place so the UI never updated).
- **Quick Settings tiles work.** Panic Unfreeze / Gaming tiles were collecting an
  infinite database Flow, so they never finished (and repeated on every change).
- **Boot & Panic receivers** no longer loop forever on a Flow.
- **Panic Unfreeze All** now waits and reports the **real** success count,
  with a notification + haptic.
- **L1 Throttle** no longer always says “Failed”; **L2 Suspend** no longer
  reports a false success.

## 🔧 Changed
- Schedules: **all profiles** are selectable (was only the first 3); gradient title.

## 📲 Install
Download `SQAppsFreezer-v1.3.27.apk` below, install Shizuku, then open
**Setup & Permissions**. Requires **Android 10 (API 29)+**. Universal APK.

## 🔐 Verify
```
SHA-256: 79a8dcc51a10983bc4ee8b98ed503b38df1f8f8b7ba514254dffeae565c6da35
```
Signed with APK Signature Scheme **v3**.

Details: [CHANGELOG.md](CHANGELOG.md) · [PRIVACY.md](PRIVACY.md)