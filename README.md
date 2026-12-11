<div align="center">

# Amberol for Android

**A minimalist, adaptive local music player for Android with a macOS/iOS-inspired glass UI and a built-in YouTube / YouTube Music audio downloader.**

Created and maintained by **[Arman (@armancodes38)](https://github.com/armancodes38)**.

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(arm64--v8a)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/armancodes38/amberol-android/releases/latest)
[![Built with Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20Media3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Latest Release](https://img.shields.io/github/v/release/armancodes38/amberol-android?style=for-the-badge&color=F5A623&label=Download%20APK)](https://github.com/armancodes38/amberol-android/releases/latest)

</div>

---

## Overview

**Amberol for Android** is a ground-up native Android music player written in **Kotlin**, **Jetpack Compose**, and **AndroidX Media3 (ExoPlayer)**, inspired by the distraction-free aesthetic of GNOME Amberol and refined with smooth macOS/iOS-style motion and glass controls.

It pairs a luminous adaptive cover-art player with a built-in `yt-dlp` + `FFmpeg` audio downloader so you can save single tracks and full playlists directly into `Music/Amberol` with crisp `1:1` square cover art and clean metadata.

---

## Features

| Feature | Description |
| :--- | :--- |
| **Luminous Adaptive Cover-Art Gradient** | Extracts each song's dominant palette via AndroidX `Palette` and smoothly animates a 3-stop gradient with a soft radial ambient glow behind the cover art (even on dark/monochrome covers). |
| **macOS / iOS Floating Glass Dock** | Minimalist, uncluttered Now Playing screen with a sleek translucent floating dock (`Library`, `Shuffle`, `Repeat`, `Downloader`) and spring-animated micro-interactions. |
| **Independent App-Specific Volume** | Ultra-minimal Windows-Amberol-style volume bar with a subtle animated `%` readout that adjusts **only Amberol's software volume** (perceptual curve, persisted across restarts & track changes) without touching system or game volume — works on every Android device. |
| **Smart Audio Focus & Auto-Resume** | Automatically pauses for phone calls, headphone unplug, or videos in YouTube/Instagram, and seamlessly resumes playback when you leave those apps. |
| **Interactive Hairline Waveform Scrubber** | Tap or drag across the fine 74-bar vertical waveform to seek with crisp elapsed and remaining time readouts. |
| **Apple Music–Style Spring Cover Art** | Automatically center-crops widescreen (16:9) thumbnails into crisp `1:1` square album art that gently expands with spring physics when playing and relaxes when paused. |
| **Smart Library (`All Songs`, `Playlists`, `Artists`)** | Browse your full library, create unlimited persistent custom playlists with a searchable song picker, or jump through Artists using a Contacts-style **A–Z quick-jump sidebar** with preserved scroll position. |
| **Live Refresh, Search & Sorting** | Refresh your library anytime without interrupting playback, filter instantly, and sort by Title (A–Z / Z–A), Artist, Album, Duration, or Recently Added. |
| **Built-in Music Downloader (`yt-dlp` + `FFmpeg`)** | Paste any YouTube or YouTube Music link — or use Android's **Share → Amberol** menu — to download single songs or full playlists as `.opus` with embedded `720×720` square artwork into `Music/Amberol` via Scoped-Storage–safe `MediaStore` export. Includes a 1-tap **Update yt-dlp** button. |
| **Background & Lock-Screen Playback** | Powered by Media3 `MediaSessionService` with media notification controls and automatic pause on headphone unplug. |

---

## Gestures & Controls

| Gesture / Control | Action |
| :--- | :--- |
| **Tap / Drag Waveform** | Seek to any timestamp |
| **Share → Amberol** *(from YouTube / YT Music)* | Opens the built-in Music Downloader with the link pre-filled |
| **Tap / Drag `A–Z` Bar** *(Artists tab)* | Instantly jump to artists starting with that letter |

---

## Download & Install

1. Open the [**Latest Release**](https://github.com/armancodes38/amberol-android/releases/latest).
2. Download **`Amberol-Android.apk`**.
3. Tap the APK on your Android device to install (allow *Install unknown apps* if prompted).
4. Grant audio permission when prompted, then enjoy your local music or tap the **Download** icon in the dock to add new tracks.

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
