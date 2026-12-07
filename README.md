# Gallereels

**A privacy-first, offline Reels-style feed for the videos and photos already on your Android device.**

Gallereels turns your local gallery into a full-screen, swipeable vertical feed. No account, no upload, no internet permission — just the media stored on your phone.

<p align="center">
  <img src="docs/icon.png" alt="Gallereels icon" width="120">
</p>

<p align="center">
  <a href="https://github.com/TheRealAliz/Gallereels/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/TheRealAliz/Gallereels?label=release"></a>
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white">
  <img alt="minSdk" src="https://img.shields.io/badge/minSdk-26-blue">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.12.01-4285F4?logo=jetpackcompose&logoColor=white">
</p>

---

## Overview

Gallereels is a single-activity Android app built with Kotlin and Jetpack Compose. It reads videos and images from `MediaStore` and presents them in a full-screen vertical pager with Instagram-Reels-style gestures. Everything runs on-device; the app declares no network permission.

The in-app interface is currently in Persian (RTL). The launcher label is localized to English (`Gallereels`) and Persian (`گالریلز`).

## Screenshots

<p align="center">
  <img src="docs/screenshots/feed.jpg" alt="Full-screen vertical media feed" width="250">
  <img src="docs/screenshots/settings-content.jpg" alt="Content and sorting settings" width="250">
  <img src="docs/screenshots/settings-playback.jpg" alt="Playback and image settings" width="250">
</p>

<p align="center"><em>Feed · Content and sorting settings · Playback and image settings</em></p>

## Features

### Feed and playback

- Full-screen vertical feed with swipe up/down navigation (`VerticalPager`).
- A single shared `ExoPlayer` instance for the whole feed, released when leaving the feed, to avoid multiple video decoders and reduce memory pressure.
- Adjacent pages stay composed for smooth paging; the active player is attached only to the visible video page.
- First-frame video covers rendered with Coil while the player prepares.
- Tap to play/pause.
- Double-tap on the left or right third of the screen to seek 5 seconds back or forward.
- Double-tap in the center to like the current item.
- Long-press the right half of a video to temporarily play at 2× speed.
- Draggable progress bar; tap anywhere on the bar to seek.
- Video end behavior: loop the current video or automatically advance to the next item.
- Playback speed: 0.5×, 0.75×, 1×, 1.25×, 1.5×, 2×.
- Start muted, mute/unmute toggle, and fit-to-screen or fill-screen display.
- Minimum video duration filter.
- Images advance automatically after a configurable delay and show a progress bar.
- Playback pauses automatically when the app goes to the background or the settings screen is open.
- Keep-screen-on option.

### Discovery and organization

- Content type: videos only, videos + images, or images only.
- Sort order: random, newest, oldest, file name, or file size.
- Random feed uses a persisted seed; reshuffle manually or on every launch.
- Folder filtering: show only selected folders, or show everything except selected folders. Folder list is expandable and shows video/image counts.
- MediaStore scan excludes pending (partially written) and trashed items.
- Manual "rescan storage" action for newly downloaded or recorded files.

### Personalization and sharing

- Favorites persisted across launches; optional "favorites only" feed.
- Share the current video or image through the Android share sheet.
- File details bottom sheet: name, folder, type, duration, size, dimensions, aspect ratio, date added, MIME type, and path.
- Show or hide the file name/folder overlay.
- Resume from the last viewed item.
- Crash report dialog on the next launch after an unexpected exit, with the option to share the report text.

## Tech stack

| Area | Technology |
| --- | --- |
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose (BOM 2024.12.01), Material 3 |
| Architecture | Single-activity Compose app, `AndroidViewModel`, repository + preferences store |
| Video | AndroidX Media3 ExoPlayer 1.5.1, `media3-ui` |
| Images | Coil 2.7.0 (`coil-compose`, `coil-video` for video thumbnails) |
| AndroidX | Core KTX 1.15.0, Activity Compose 1.9.3, Lifecycle 2.8.7 |
| Build | Android Gradle Plugin 8.10.1, Gradle 8.14.3 (wrapper), JDK 17 target |
| Storage | `MediaStore` for media queries, `SharedPreferences` for settings and favorites |
| Minimum SDK | 26 (Android 8.0) |
| Compile / target SDK | 36 (Android 16) |

## Architecture

```
MediaStore ──► MediaRepository ──► AppViewModel ──► Compose UI
                                      │
                                      ├── SettingsStore (SharedPreferences + StateFlow)
                                      └── Feed state: filter, sort, favorites, resume key
```

- **`MainActivity`** — edge-to-edge host that sets the Compose content.
- **`AppViewModel`** — loads media on `Dispatchers.IO`, groups folders, filters and sorts the feed, and tracks the current item for resume.
- **`MediaRepository`** — queries `MediaStore` for videos and images, including display name, folder, date, duration, size, dimensions, MIME type, and path.
- **`SettingsStore`** — persists `AppSettings`, favorites, and the last viewed item using `SharedPreferences`, exposed as `StateFlow`.
- **`FeedScreen`** — vertical pager, gesture handling, shared `ExoPlayer`, progress/seek UI, details sheet, and sharing.
- **`SettingsScreen`** — filter, sorting, playback, image, favorites, and general preferences.
- **`GallereelsApp`** — application-level Coil image loader (video frame decoder, 10% memory cache) and crash handler.
- **`Theme`** — dark Material 3 theme with the Vazirmatn font family.

## Requirements

- **JDK 17 or newer** (the module targets Java 17).
- **Android SDK Platform 36** and **Build-Tools 36.0.0**.
- **Gradle 8.14.3** — provided by the Gradle wrapper; no local Gradle installation is required.
- **Android Studio** (optional) with support for Android Gradle Plugin 8.10.1.
- An Android device or emulator running **Android 8.0 (API 26) or newer** with local media.

## Build and run

### Android Studio

1. Open the project folder in Android Studio.
2. Let Gradle sync complete. Android Studio creates `local.properties` with your SDK path.
3. Select the `app` run configuration and a device/emulator.
4. Press **Run**.

### Command line

Set `ANDROID_HOME` (or create `local.properties` with `sdk.dir=/path/to/Android/Sdk`), then:

```bash
# Debug build
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

# Release build
./gradlew assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

Install the debug build directly on a connected device:

```bash
./gradlew installDebug
# or
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On first launch, grant the requested media permission. On Android 14+, choosing "Select photos and videos" gives the app access only to the selected items; choose "Allow all" to include the whole library.

### Release signing

Release signing is optional. The build reads four Gradle properties:

```properties
GALLEREELS_STORE_FILE=/absolute/path/to/upload-keystore.jks
GALLEREELS_STORE_PASSWORD=...
GALLEREELS_KEY_ALIAS=...
GALLEREELS_KEY_PASSWORD=...
```

Put them in your user-level `~/.gradle/gradle.properties`, **not** in the project. When they are absent, the release build falls back to the debug signing key so the APK remains installable for local testing. Never commit keystores or credentials; `.gitignore` excludes common signing files.

### Continuous integration

`.github/workflows/build.yml` builds a release APK on every push to `main`/`master` and on manual dispatch, then uploads it as the `Gallereels-apk` workflow artifact. CI builds use the debug-key fallback because no signing properties are configured on the runner.

## Permissions

| Permission | Declared for | Purpose |
| --- | --- | --- |
| `READ_MEDIA_VIDEO` | API 33+ | Read videos from the device library |
| `READ_MEDIA_IMAGES` | API 33+ | Read images from the device library |
| `READ_MEDIA_VISUAL_USER_SELECTED` | API 34+ | Support Android's limited "selected media" access |
| `READ_EXTERNAL_STORAGE` | API ≤ 32 (`maxSdkVersion=32`) | Legacy read access to external media |

Gallereels does **not** request `INTERNET`, and it does not include analytics, ads, or cloud services. Media never leaves the device.

## Project structure

```
.
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/tamadon/gallereels/
│       │   ├── MainActivity.kt        # Activity entry point
│       │   ├── App.kt                 # Root UI, permissions, crash dialog
│       │   ├── FeedScreen.kt          # Vertical feed, gestures, playback
│       │   ├── SettingsScreen.kt      # In-app settings
│       │   ├── AppViewModel.kt        # Feed state and media loading
│       │   ├── MediaRepository.kt     # MediaStore queries
│       │   ├── SettingsStore.kt       # Settings, favorites, resume state
│       │   ├── Models.kt              # Data models and enums
│       │   ├── GallereelsApp.kt       # Coil image loader and crash handler
│       │   └── Theme.kt               # Dark theme and typography
│       └── res/                       # Strings, theme, fonts, icons, player layout
├── docs/
│   ├── icon.png
│   └── screenshots/
├── gradle/wrapper/                    # Gradle wrapper
├── .github/workflows/build.yml        # CI build
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Configuration

There is no external configuration file for app behavior. Preferences are managed in the in-app settings screen and stored in `SharedPreferences` under the `local_reels` preference file. Signing configuration is read from Gradle properties as described above.

## Version

- **Version name:** 1.1
- **Version code:** 2
- **Package name:** `com.tamadon.gallereels`

## Download

Prebuilt APKs are published under [Releases](https://github.com/TheRealAliz/Gallereels/releases/latest). Release assets are debug-signed builds intended for sideloading and testing; build from source for your own signed distribution.

## Contributing

Bug reports and feature suggestions are welcome via [GitHub Issues](https://github.com/TheRealAliz/Gallereels/issues). Pull requests should stay focused, keep the existing code style, and avoid introducing network dependencies or committed secrets.

## Author

Maintainer: **Ali** ([@TheRealAliz](https://github.com/TheRealAliz))
