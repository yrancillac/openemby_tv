<div align="center">

<img src="./img-show/banner-yaya.png" alt="OpenEmby YaYa" width="560" />

# OpenEmby YaYa

**A personal fork of [OpenEmby TV](https://github.com/shareven/openemby_tv), an open-source Emby client for Android TV boxes and TVs**

[![Android](https://img.shields.io/badge/Android-6.0+-3DDC84?logo=android&style=flat-square)](https://www.android.com)
[![Release](https://img.shields.io/github/v/release/yrancillac/openemby_tv?style=flat-square)](https://github.com/yrancillac/openemby_tv/releases/latest)
[![License](https://img.shields.io/badge/License-CC%20BY--NC%204.0-e85d4f?style=flat-square)](https://creativecommons.org/licenses/by-nc/4.0/)

</div>

> This fork is non-commercial and kept for personal use. All credit for the original app goes to [shareven](https://github.com/shareven) and the OpenEmby TV project.

---

## 📥 Download

Get the latest APK from [Releases](https://github.com/yrancillac/openemby_tv/releases/latest).
It installs **next to** the original OpenEmby TV (different application id: `com.yaya.openemby`).
Once installed, the app shows "new version available" on the home screen and updates itself from this fork's releases.

---

## 🔀 Changes compared to the original app

This list grows with each release. Details per version: [CHANGELOG-fork.md](CHANGELOG-fork.md).

### Playback
- **Audio output mode** (Settings → Playback): *Auto* (direct play, passthrough allowed), *Decode in the app* (PCM, no passthrough), or *Server converts surround audio* (EAC3 / DTS / TrueHD converted to AAC by Emby, video untouched). Fixes films with EAC3 5.1 audio that froze at 00:00 on some Xiaomi TVs.
- **Tunneled playback** on/off setting, **off by default** (the original enabled it automatically).
- **Max streaming quality** setting (original, 60, 40, 20, 10, 6 or 3 Mbps).
- **Automatic FFmpeg audio fallback**: when the TV's own audio decoder fails on a track (e.g. AAC Main profile), playback restarts at the same position with the built-in FFmpeg decoder.
- **Automatic server conversion** when a file can't be read directly by the device (e.g. unusual MKV files).
- **Crash report** shown on the next start after an unexpected close, with a Copy button.
- **Stop button** in the player bar (Favorite removed from it).
- **Offline library** laid out like the online one, with Continue watching, Resume / Play from start, series group actions and a full offline player.
- **Downloaded badge** on items available offline; **library filters remembered**.
- **Liquid Glass theme** (soft gradient, translucent glass cards), applied to every screen, window and button.
- **Playback errors are shown** on screen and in Playback info (error code, cause and stream address) instead of failing silently.

### Player controls
- **Quality tab** in the player menu: switch to original, server conversion or 20 / 10 / 6 / 3 Mbps while watching (this item only).
- **Controls laid out like the official Emby app**: OK / up / down shows a seek bar with elapsed time, remaining time and end time, and a row of round buttons: previous, −10 s, play/pause, +30 s, next, episodes, audio, subtitles, favorite, playback info, settings. They hide after 5 s.
- The **Menu** key still opens the full player menu, which can now open directly on the tab chosen from the controls.

### Browsing
- **Offline downloads** like the official app: download a film, an episode or a whole series/season (original file + poster + external subtitles) in the background with pause / resume, then watch it without network from the **Downloads** screen. Offline progress is synced back to Emby.
- **Phones and tablets**: touch support (tap, long press, tap to show the player controls, tap the progress bar to seek), free rotation and a scaled layout; TVs and projectors stay in landscape. Settings, menus, popups and player controls have a dedicated phone layout.
- **Offline folder** and downloaded items in **Continue watching** on the home screen; **Download series / Download season** on the series page.
- **Lighter poster cards** for smoother navigation on low-power devices.
- **Long-press menu on media cards** (home, libraries, search, episodes), like the official app: play / resume / play from beginning, open, go to series, mark played or unplayed, add to or remove from favorites, remove from Continue Watching, **delete** (with confirmation; needs the "Allow media deletion" permission in Emby). The **Menu** key on a card opens the same menu.

### Look
- New app icon (adaptive icon, sharp at any size) and new TV banner.
- App name **OpenEmby YaYa**.

### Build and updates
- **Robust in-app updater**: resumable download with automatic retries, visible errors and a Retry button, using the app's proxy / certificate settings.
- Own application id, so both apps can be installed side by side.
- In-app updater reads this fork's GitHub releases.
- GitHub Actions builds a signed APK and publishes a release whenever `versionName` changes in `app/build.gradle.kts` (`.github/workflows/release.yml`). The signing key is stored encrypted in `signing/` and decrypted with the `SIGNING_PASSWORD` Actions secret.

---

## ⭐ Features from the original app

| | Feature |
|:-:|:--|
| 🔐 | Scan a QR code to enter login information |
| 🎨 | Multiple theme colors |
| 🔍 | Search across multiple servers and accounts |
| 📺 | Hardware decoding of 4K HDR video, with automatic server transcoding fallback |
| ⚡️ | Lightning icon when the server uses hardware acceleration |
| 🌈 | Dolby Vision hardware decoding with info display |
| 🎮 | Focus and key handling for TV remotes |
| ▶️ | Player with direct stream / transcode info |
| 📋 | Series and episode navigation |
| 🌐 | English and Simplified Chinese (follows the system language) |
| ❤️ | Favorites on the home screen |
| ⏭️ | Skip intros |
| 💾 | Buffer settings |
| 🔊 | Extra audio formats decoded locally with FFmpeg (`flac`, `alac`, `pcm_mulaw`, `pcm_alaw`, `mp3`, `aac`, `ac3`, `eac3`, `dca`, `mlp`, `truehd`) |
| 🌐 | HTTP / SOCKS5 proxy (Emby traffic only) |
| 💬 | Search and download online subtitles during playback |

---

## 🛠️ Building

Requirements: JDK 17+, Android SDK 36.

```bash
./gradlew assembleDebug        # debug APK, signed with the debug key
./gradlew assembleRelease      # release APK; uses key.properties if present, else the debug key
```

`key.properties` (not committed) can contain `storeFile`, `storePassword`, `keyAlias`, `keyPassword`.
Strings live in `app/src/main/res/values/strings.xml` (English) and `values-zh/strings.xml` (Chinese).

---

## 🔗 External services

| API | Purpose |
|:--|:--|
| `GET https://api.github.com/repos/yrancillac/openemby_tv/releases/latest` | Check for a new version |

Everything else goes to the Emby server you configure. The app collects no personal data.

---

## 📜 License

<a rel="license" href="https://creativecommons.org/licenses/by-nc/4.0/"><img alt="CC BY-NC 4.0 License" src="https://i.creativecommons.org/l/by-nc/4.0/88x31.png" /></a>

Like the original project, this fork is licensed under **Creative Commons Attribution-NonCommercial 4.0 International (CC BY-NC 4.0)**: you may copy, share and adapt it, with attribution, but not for commercial use. Full text: https://creativecommons.org/licenses/by-nc/4.0/legalcode

`SPDX-License-Identifier: CC-BY-NC-4.0`
