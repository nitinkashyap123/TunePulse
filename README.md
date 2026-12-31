# TunePulse

A modern, lightweight **Android music player** built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Media3 ExoPlayer**, and **Room**. Stream music, discover similar songs with **Smart Radio**, download tracks for offline playback, manage custom playlists, and play local audio files saved on your phone.

## Features

- **Original Midnight Aurora UI** — sleek dark navy aesthetic (`#0B0D14`) with electric violet (`#7C5CFC`) and cyan (`#22D3EE`) accents, dynamic artwork gradients, and a floating glass bottom dock
- **Smart Back Navigation** — pressing Back smoothly exits Lyrics/Queue, collapses the Now Playing player back to your exact previous screen, and asks before closing the app
- **Reliable Audio Streaming** — automatic multi-candidate fallback (M4A, WebM, HLS, muxed MP4) with fresh URL retry on errors and `Media3 ExoPlayer` background playback
- **Instant Queue Preloading** — automatically pre-resolves stream URLs, lyrics, and buffers the opening ~1.5 MB of the next 2 queued songs into a shared 120 MB LRU cache so skipping plays fast
- **Smart Radio & Autoplay** — tap **Play Similar** (or enable **Auto**) to continuously discover and shuffle fresh songs based on whatever you're listening to
- **Offline Downloads** — save tracks for instant in-app offline playback **and** export playable copies to **`Music/TunePulse/`** on your device
- **Local Music Library** — scan and play audio files stored directly on your smartphone via `MediaStore`, complete with album art, Favorites, and playlists
- **Custom Playlists** — create, rename, delete playlists and freely add/remove online, downloaded, or local songs
- **Synced Lyrics** — auto-scrolling synced lyrics via [LRCLIB](https://lrclib.net) (tap any line to seek)
- **In-App Updates & Notifications** — automatically detects new releases, pushes a notification, and lets you download and install updates right from the app (or check manually from **Your Library**)

## Download APK

Download the latest single APK directly: **[TunePulse.apk (Latest Release)](https://github.com/nitinkashyap123/TunePulse/releases/latest/download/TunePulse.apk)**

## Tech Stack

- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose + Material 3 + Coil + AndroidX Palette
- **Audio Engine:** AndroidX Media3 (`ExoPlayer` + `MediaSessionService`)
- **Stream & Metadata Extraction:** NewPipeExtractor v0.26.5 + OkHttp
- **Local Persistence:** Room Database (v2 with non-destructive migration)
- **Lyrics:** LRCLIB REST API + LRC timestamp parser
- **CI/CD:** GitHub Actions (JDK 17, Gradle 8.11.1, Android SDK 35)

## Build Locally

1. Open this folder in Android Studio (JDK 17, Android SDK 35).
2. Let Gradle sync.
3. Run on a device/emulator, or run `gradle assembleDebug assembleRelease`.

## Note

TunePulse is an independent open-source personal project for audio playback and library management.
