# SQAppsFreezer v1.3.30 🧊

Security hardening + clone fixes + speed. Everything since v1.3.27, fully tested.

## 🔒 Security & Robustness (v1.3.28–29 work)
- **Shell command injection blocked** — package names are validated and
  single-quoted before any shell command (a malicious shared profile can no
  longer run commands as shell UID 2000).
- **No more false engine results** — failed unfreeze is no longer masked as
  success; freeze falls through to Accessibility only when Shizuku is truly
  offline (no more App-Info spam).
- **Shell deadlock fixed** — concurrent stdout/stderr drain with a hard
  60-second cap; a chatty command can no longer hang the app.
- **Database is migration-safe** — schema is exported; destructive fallback
  removed (your profiles/schedules/logs survive future updates).
- **Privacy** — `allowBackup=false` + data-extraction rules (DB, prefs and
  crash log are excluded from cloud backup/device transfer); crash log is
  internal-only and rotates at 256 KB.
- **Accessibility service de-privileged** — only window-state events, taps
  are verified against system Settings packages, honest description.
- **Receivers/tiles hardened** — one-shot reads instead of infinite Flow
  collection; boot reconcile only when Shizuku is available; `goAsync`-safe.
- **Profile delete now cleans up** — cancels its schedules/alarms and clears
  membership; old logs pruned after 30 days.
- **Signing fail-fast** — build refuses to produce a silently-unsigned APK.

## 🧬 Clones / Dual Apps (v1.3.30)
- **Clone freeze state now sticks** — clones are persisted in the database,
  so the button flips to **Thaw** after freezing and stays correct across
  app restarts.
- **Thaw works on clones** — targets the clone's real package + user.
- **Clone scan is ~10× faster** — 2 shell queries per user (was 1 per app),
  with each clone's frozen state read in the same scan.
- **L4 Nuclear verify fixed** for clones (uninstalled-for-user = frozen).
- Offline-scan / integrity-check guards: saved clone rows and frozen state
  can no longer be wiped when Shizuku is offline; L4-frozen apps are never
  pruned; clones show only in the CLONES tab.

## ⚡ Speed
- **Freeze All / Unfreeze All are parallel** — 4 concurrent Shizuku commands
  instead of one-by-one. Dramatically faster on large app lists.

## 🆕 In-app info
- **About ▸ WHAT'S NEW** — highlights of this release.
- **About ▸ DOWNLOAD & UPDATES** + **Help** — tappable link to the official
  GitHub releases page (the only place to download signed APKs).

## 📲 Install
1. Download `SQAppsFreezer-v1.3.30.apk` below.
2. Install and start **[Shizuku](https://shizuku.rikka.app/)**.
3. Open **Setup & Permissions** → Shizuku, battery exemption, notifications,
   Usage Access.

Requires **Android 10 (API 29)+**. Universal APK.

## 🔐 Verify
```
SHA-256: 8f14792055661786a026ca545e483a5d6d616279eed95528a1f58751b319e4a3
```
Signed with APK Signature Scheme **v3**.

Full details: [CHANGELOG.md](CHANGELOG.md) · [PRIVACY.md](PRIVACY.md)
