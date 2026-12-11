<p align="center">
  <img src="docs/banner.gif" alt="SQAppsFreezer — no-root app freezer" width="100%">
</p>

<h1 align="center">SQAppsFreezer 🧊</h1>
<p align="center"><b>Freeze background apps to save RAM, CPU and battery — with <i>no root</i>. Just Shizuku.</b></p>

<p align="center">
  <img alt="license" src="https://img.shields.io/badge/license-GPL--3.0-blue.svg">
  <img alt="platform" src="https://img.shields.io/badge/platform-Android%2010%2B-3ddc84.svg">
  <img alt="root" src="https://img.shields.io/badge/root-not%20required-brightgreen.svg">
  <img alt="network" src="https://img.shields.io/badge/network-none-critical.svg">
  <img alt="ads" src="https://img.shields.io/badge/ads-none-informational.svg">
  <img alt="size" src="https://img.shields.io/badge/apk-~3.3%20MB-9cf.svg">
</p>

---

> **SQAppsFreezer** puts misbehaving apps to sleep — permanently, per app, with
> levels from *soft* to *uninstall-for-current-user*. It runs on an ordinary,
> un-rooted phone by driving the **Shizuku** shell. Everything happens
> **on-device**: no account, no cloud, **no internet permission at all**.

## ✨ Why you'll love it

| | |
|---|---|
| 🧊 **Real freeze, no root** | Shizuku-powered `pm` freeze. Durable — survives reboots (with the watchdog). |
| 🎚️ **4 freeze levels** | L1 soft → L2/L3 hard → **L4 nuclear** (`uninstall --user 0`, double-confirmed). |
| 🚀 **Bulk actions** | **Freeze All / Unfreeze All** with haptic feedback + a result notification. |
| 👥 **Profiles** | Group apps, pick a level, apply in one tap. Import/export as JSON. |
| ⏰ **Schedules** | Freeze automatically on screen-off or at a set time. |
| 🤖 **Zombie Detector** | Finds heavy **background** apps you rarely open (real RAM hogs) and offers to freeze them. |
| 📊 **Live RAM monitor** | Watch memory in real time, tap for a per-app breakdown. |
| 👯 **Clone / dual-app aware** | Detects and freezes apps per Android user. |
| 🎨 **Glassy UI** | Four premium navigation styles, themes, and a **live animated backdrop**. |
| 🧑‍🏫 **AI Live Demo** | An animated walkthrough that shows every button — first run & after each update. |
| 🪶 **Tiny & fast** | ~3.3 MB, R8-shrunk, no bloat. |

## 📦 Download & install

1. Grab the latest **`SQAppsFreezer-vX.Y.Z.apk`** from the
   [**Releases**](../../releases/latest) page.
2. Allow *“Install unknown apps”* for your browser/file manager when prompted.
3. Open the APK and install.
4. Verify the download (optional but recommended):

```bash
sha256sum SQAppsFreezer-vX.Y.Z.apk
# compare with the SHA-256 published in the release notes
```

> The APK is universal (arm64-v8a, armeabi-v7a, x86, x86_64) and works on
> **Android 10 (API 29) and newer**.

## ⚙️ Setup (2 minutes)

1. **Install [Shizuku](https://shizuku.rikka.app/)** and start it
   (Wireless debugging on Android 11+).
2. In SQAppsFreezer open **Setup & Permissions**:
   - Grant **Shizuku permission** ✅
   - **Battery**: exclude from optimisation (keeps the watchdog alive) 🔋
   - **Notifications**: for results & Panic Unfreeze All 🔔
   - **Usage Access**: powers the Zombie Detector 👀
3. You're set — open **Apps** and start freezing. *Nothing is frozen
   automatically.* You are always in control.

> **Accessibility Service** is an **optional** fallback engine, used only when
> Shizuku isn't available. It never reads your screen content. Best results come
> from Shizuku.

## 🎚️ Freeze levels

| Level | What it does | Reversible |
|-------|--------------|------------|
| **L1** Soft | Suspends the app’s background work | ✅ instantly |
| **L2** Hard | `pm disable` — app can’t run until unfrozen | ✅ one tap |
| **L3** Deep | Aggressive disable + stop | ✅ one tap |
| **L4** Nuclear | `pm uninstall --user 0` — removes for the current user | ✅ reinstall/restore |

L4 asks for **double confirmation**.

## 🔒 Privacy

- **No internet permission.** The app literally cannot phone home.
- No analytics, no ads, no trackers, no accounts.
- All data (freeze state, profiles, logs) stays in the app’s local storage.
- Full details in [PRIVACY.md](PRIVACY.md).

## 🛠️ Build from source

```bash
git clone https://github.com/alinor2pundamdag/SQAppsFreezer.git
cd SQAppsFreezer
# Android SDK 35 + JDK 17
./gradlew assembleRelease
# output: app/build/outputs/apk/release/app-release.apk
```

Signing: create `keystore.properties` (kept out of git by `.gitignore`):

```properties
storeFile=your-release.jks
storePassword=****
keyAlias=****
keyPassword=****
```

## 🧩 Tech

Kotlin · Jetpack Compose · Room · **Shizuku** (`dev.rikka.shizuku`) ·
minSdk 29 · targetSdk 35 · GPL-3.0.

## 📄 License

Licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE).

## ❤️ Credits

Made with **BANNERISM · VibeCoding**. Backdrop & loading animation by BVC.

<p align="center"><sub>If this saved your phone's battery, consider starring ⭐ the repo.</sub></p>
