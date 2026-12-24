<div align="center">

# 🎯 Target Uninstaller

### Drag. Drop. Gone.

**Uninstall any app by dropping a floating crosshair on its icon.**

No settings menus. No long-press hunting. No scrolling through a list of 200 apps.
Tap one icon, drag the target, and Android asks the only question that matters.

[![Latest release](https://img.shields.io/github/v/release/Ibrahimdalxa/Target-Uninstaller?label=Download%20APK&color=e63946)](https://github.com/Ibrahimdalxa/Target-Uninstaller/releases)
[![Android 8+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)](https://github.com/Ibrahimdalxa/Target-Uninstaller/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-Material%203-7F52FF?logo=kotlin&logoColor=white)](#-build-from-source)
[![Open source](https://img.shields.io/badge/Source-Open%20on%20GitHub-181717?logo=github)](https://github.com/Ibrahimdalxa/Target-Uninstaller)

**[⬇️ Download the APK from Releases](https://github.com/Ibrahimdalxa/Target-Uninstaller/releases)**

</div>

---

## 😩 The old way vs. 🎯 the Target way

| Uninstalling an app today | With Target Uninstaller |
|---|---|
| 1. Long-press the icon | 1. **Drag the target pill onto the icon** |
| 2. Hunt for the tiny ⓘ or "Uninstall" in a popup | 2. **Tap OK on Android's own uninstall dialog** |
| 3. Land in App info | ✅ Done |
| 4. Find the Uninstall button | |
| 5. Confirm | |
| …repeat for every app 😮‍💨 | …repeat in two moves, every time |

Cleaning up a phone full of forgotten apps stops being a chore. It becomes a game of aim.

---

## ✨ What it does

- 🎯 **Floating crosshair pill** — tap the app icon and a target appears over your home screen. That's the whole interface. No windows, no menus, no clutter.
- 🖱️ **Drag & drop to uninstall** — drag the pill onto any home-screen app icon and release. Target Uninstaller identifies the app under the crosshair and opens **Android's official uninstall dialog**. You always confirm — nothing is ever removed silently.
- ⚡ **Fast and physical** — the pill grows and buzzes when you pick it up, snaps to the screen edge when you let go, and a ✕ dismiss zone appears while you drag.
- 🗂️ **Built-in app grid fallback** — tap the pill (without dragging) to open a clean grid of your installed apps. Tap one, same system dialog.
- 👋 **Dismiss your way** — long-press the pill, drop it on the ✕ zone, or tap the app icon again.
- 🌑 **Material 3 dark design** — a small, focused Kotlin app that does one job well.

---

## 🚀 Install in under a minute

> Target Uninstaller is **not on the Play Store** (see [Why sideload?](#-faq)). You install it directly from GitHub — the source code is right here for anyone to inspect first.

1. **[Download the APK](https://github.com/Ibrahimdalxa/Target-Uninstaller/releases)** from the Releases page.
2. Open it and allow **"Install unknown apps"** for your browser/file manager when Android asks.
3. Launch **Target Uninstaller** once and grant the two permissions (explained below).
4. Done. From now on, tapping the app icon shows **no UI at all** — just the target pill, ready to aim.

**Requirements:** Android 8.0 (API 26) or newer.

> ⚠️ **Updating:** release APKs are self-signed with a fresh CI key, so each release has a different signature. Uninstall the old version before installing a newer one, then re-grant the two permissions. Your other apps are untouched.

---

## 🎮 How to use

| Gesture | Result |
|---|---|
| **Tap app icon** | Target pill appears (tap again to dismiss) |
| **Drag pill onto an icon + release** | Android's uninstall dialog for that app |
| **Tap the pill** | App grid opens — pick any app to uninstall |
| **Long-press pill** | Pill dismissed |
| **Drag pill to ✕ zone** | Pill dismissed |

Always check the app name in Android's dialog before tapping OK — that dialog is your safety net, and it can never be bypassed.

---

## 🔐 Permissions — and exactly why

Target Uninstaller asks for two permissions. No accounts, no ads, no tracking, no internet use.

| Permission | Why it's needed |
|---|---|
| **Display over other apps** (overlay) | To float the target pill above your home screen so you can drag it onto icons. |
| **Accessibility service** | To read the **label of the icon under the pill at the moment you drop it**, so the app knows which app you targeted. That's all it reads. |

### 🛡️ Privacy, plainly

- The accessibility service reads home-screen icon labels **only at the drop point, only when you release the pill**.
- It does **not** read messages, passwords, notifications, or content inside other apps.
- **Nothing leaves your phone.** There is no server, no analytics, no network code to phone home with.
- Don't take our word for it — [read the source](https://github.com/Ibrahimdalxa/Target-Uninstaller). It's a small Kotlin codebase, and the accessibility logic is in one file: [`TargetAccessibilityService.kt`](app/src/main/java/com/ibrahimdalxa/targetuninstaller/TargetAccessibilityService.kt).

Android may warn that this is a "restricted setting" when you enable accessibility for a sideloaded app. That's standard for any app installed outside the Play Store: go to **App info → ⋮ → Allow restricted settings**, then enable it.

---

## ❓ FAQ

**Is it on the Play Store?**
No. Google Play heavily restricts apps that combine overlay + accessibility, even for honest tools like this one. So Target Uninstaller is distributed as a direct APK from GitHub Releases, with full source available to judge for yourself.

**Can it uninstall apps silently?**
No — and that's by design. Android always shows its own confirmation dialog naming the app. Target Uninstaller only *aims*; you pull the trigger.

**It dropped on an icon but said "No app found there." Why?**
Identification depends on your launcher exposing icon labels to accessibility services. Stock Pixel and Samsung launchers usually do; folders, widgets, dock icons, and some third-party launchers may not. When that happens, just tap the pill and pick the app from the grid instead.

**Could it target the wrong app?**
If two apps have very similar names, label matching could pick the wrong one — which is exactly why Android's dialog shows the app name before anything happens. Check it, tap Cancel if it's wrong, use the grid.

**Why does updating need an uninstall first?**
Each release APK is signed with a fresh key generated in CI (no signing secrets stored anywhere). Different signature = Android treats it as a different app, so the old one must go first. Two minutes, permissions re-granted, done.

**Does it work on system apps?**
It targets launchable apps and hands off to Android's dialog. For pre-installed system apps, Android may offer "Disable" or refuse — that's the system's call, not the app's.

---

## 🛠️ Build from source

```bash
git clone https://github.com/Ibrahimdalxa/Target-Uninstaller.git
```

Open in Android Studio, or build the same way CI does (JDK 17, Gradle 8.9):

```bash
gradle assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Every release is built in the open by [GitHub Actions](.github/workflows/build.yml) from the tagged source — what you download is what you see in this repo.

**Stack:** Kotlin · Material 3 · minSdk 26 / targetSdk 35 · overlay `WindowManager` pill · accessibility label matching · foreground service

---

<div align="center">

## 👨‍💻 Developer

**Developed by MD Ibrahim Khalilullah**
[@Ibrahimdalxa](https://github.com/Ibrahimdalxa) · [Portfolio](https://ibrahimdalxa.github.io/mdibrahim/)

*Built as a personal tool, shared openly. If it saves you a few minutes of menu-diving, a ⭐ on the repo is appreciated.*

**[🎯 Download Target Uninstaller](https://github.com/Ibrahimdalxa/Target-Uninstaller/releases)**

</div>
