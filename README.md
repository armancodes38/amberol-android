<div align="center">

# Amberol for Android

**A minimalist, adaptive local music player for Android with a built-in YouTube / YouTube Music audio downloader.**

Created and maintained by **[Arman (@armancodes38)](https://github.com/armancodes38)**.

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(arm64--v8a)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/armancodes38/amberol-android/releases/latest)
[![Built with Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20Media3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Latest Release](https://img.shields.io/github/v/release/armancodes38/amberol-android?style=for-the-badge&color=F5A623&label=Download%20APK)](https://github.com/armancodes38/amberol-android/releases/latest)

</div>

---

## Overview

**Amberol for Android** is a ground-up native Android music player written in **Kotlin**, **Jetpack Compose**, and **AndroidX Media3 (ExoPlayer)**, inspired by the clean, distraction-free aesthetic of GNOME Amberol.

It combines an adaptive album-art player with a built-in `yt-dlp` + `FFmpeg` audio downloader so you can save tracks and playlists directly to your phone's `Music/Amberol` folder with crisp `1:1` square cover art and clean metadata.

---

## Features

| Feature | Description |
| :--- | :--- |
| **Adaptive Cover-Art Gradient** | Extracts each song's dominant palette via AndroidX `Palette` and smoothly animates a luminous 3-stop gradient with a soft radial ambient glow behind the cover art. |
| **macOS / iOS-Style Floating Glass Dock** | Minimalist, uncluttered Now Playing screen with a sleek translucent floating dock (`Library`, `Shuffle`, `Repeat`, `Downloader`) and spring-animated micro-interactions. |
| **Interactive Hairline Waveform Scrubber** | Tap or drag across the fine 74-bar vertical waveform to seek with crisp elapsed and remaining time readouts. |
| **Apple Music–Style Spring Cover Art** | Automatically center-crops widescreen (16:9) thumbnails into crisp `1:1` square album art that gently scales with spring physics when playing or paused. |
| **Library Tabs (`All Songs`, `Playlists`, `Artists`)** | Browse your full library, create persistent custom playlists with a searchable song picker, or jump through Artists using a Contacts-style **A–Z quick-jump sidebar** with preserved scroll position. |
| **Live Refresh & Sorting** | Refresh your library anytime without interrupting playback, search instantly, and sort by Title, Artist, Album, Duration, or Recently Added. |
| **Built-in Music Downloader** | Paste any YouTube or YouTube Music link — or use Android's **Share → Amberol** menu — to download single songs or full playlists as `.opus` with embedded `720×720` square artwork into `Music/Amberol`. Includes a 1-tap **Update yt-dlp** button. |
| **Background & Lock-Screen Playback** | Powered by Media3 `MediaSessionService` with media notification controls and headphone-unplug auto-pause. |

---

## Download & Install

1. Open the [**Latest Release**](https://github.com/armancodes38/amberol-android/releases/latest).
2. Download **`Amberol-Android.apk`**.
3. Tap the APK on your Android device to install (allow *Install unknown apps* if prompted).
4. Grant audio access when prompted, then enjoy your local music or tap the **Download** icon to add new tracks.

---

## Building from Source

Requirements: **JDK 17** and **Android SDK (API 35)**.

```bash
git clone https://github.com/armancodes38/amberol-android.git
cd amberol-android
./gradlew assembleRelease
```

The compiled APK is output to `app/build/outputs/apk/release/app-release.apk`.

---

## Credits

- **Creator & Maintainer (Android Edition):** [Arman (@armancodes38)](https://github.com/armancodes38)
- **Design Inspiration:** GNOME Amberol by Emmanuele Bassi
- **Built With:** Kotlin, Jetpack Compose, AndroidX Media3 (ExoPlayer), AndroidX Palette, Coil, and `youtubedl-android` (`yt-dlp` + `FFmpeg`)
