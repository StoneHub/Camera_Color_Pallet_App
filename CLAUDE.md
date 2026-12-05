# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**CameraColorPallet** is an Android app that uses the device camera to capture scenes and extract color palettes using the AndroidX Palette library. Users point their camera, tap capture, and get a breakdown of dominant colors (vibrant, muted, light/dark variants) with hex values.

- **Package**: `com.stonecode.cameracolorpallet`
- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Camera**: CameraX (camera2 backend)
- **Color extraction**: AndroidX Palette KTX
- **Min SDK**: 24 (Android 7.0) | **Target SDK**: 36
- **Build system**: Gradle 8.13 with Kotlin DSL
- **JVM target**: 11
- **AGP**: 8.13.0 | **Kotlin**: 2.0.21

## Build Commands

```bash
./gradlew assembleDebug          # Debug APK
./gradlew assembleRelease        # Release APK (unsigned)
./gradlew build                  # Full build
./gradlew clean build            # Clean + full build
./gradlew installDebug           # Install on connected device
```

## Testing

```bash
./gradlew testDebugUnitTest      # Unit tests (JVM)
./gradlew test                   # All unit tests
./gradlew connectedAndroidTest   # Instrumented tests (needs device/emulator)
```

Run a specific test:
```bash
./gradlew test --tests com.stonecode.cameracolorpallet.ExampleUnitTest
```

## Project Structure

```
app/src/main/java/com/stonecode/cameracolorpallet/
├── MainActivity.kt              # Entry point, camera permission handling, Compose host
└── ui/
    ├── screens/
    │   ├── CameraScreen.kt      # Camera preview, capture, palette extraction
    │   └── PermissionDeniedScreen.kt  # Permission request UI
    └── theme/
        ├── Color.kt             # Color definitions
        ├── Theme.kt             # Material 3 theme (supports dynamic color)
        └── Type.kt              # Typography
```

## Architecture

- **Single Activity**: `MainActivity` manages camera permissions and hosts Compose UI
- **CameraScreen**: Sets up CameraX preview + image capture, uses `Palette.from(bitmap)` to extract color swatches (Vibrant, Light Vibrant, Dark Vibrant, Muted, Light Muted, Dark Muted)
- **No ViewModel yet**: State is managed directly in composables with `remember`/`mutableStateOf`
- **No navigation library**: Simple conditional rendering based on permission state

### Key data type
`ColorInfo(color: Color, hex: String, name: String)` in `CameraScreen.kt` holds extracted palette entries.

## CI/CD - GitHub Actions

Two workflows in `.github/workflows/`:

### `android-build.yml` - Continuous Integration
- **Triggers**: Push to main/master/develop, PRs, manual dispatch
- **Steps**: Unit tests -> Debug APK -> Release APK (unsigned)
- **Artifacts**: `debug-apk` and `release-apk-unsigned` (30-day retention)
- **Download APKs**: Go to Actions tab -> click run -> scroll to Artifacts

### `release.yml` - Release Builds
- **Calls** the shared `StoneHub/fdroid` android-release workflow, which builds the release APK, signs it with this app's own key and checks the signer against the pinned `cert-sha256`, the versionName against the tag and the versionCode against the previous release
- **Triggers**: Version tags (`vX.Y.Z`, equal to `versionName`) publish a GitHub release with the signed APK; manual dispatch and PRs that change `release.yml` do a dry run (no release)
- **Signing**: Repo secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`, set by `scripts/app-key.sh` in `StoneHub/fdroid` (the key is also kept in the MacBook Pro Keychain). Never replace the key once a release exists.
- **Store listing**: `fastlane/metadata/android/en-US/` feeds Monroe's F-Droid repo

### Email notifications
GitHub sends email notifications for workflow runs by default. To ensure you receive them:
1. Go to GitHub Settings -> Notifications
2. Enable **Actions** notifications
3. Select "Send notifications for: All workflows" or "Only failures"

### Installing APK on your phone
1. Go to the **Actions** tab on GitHub
2. Click the latest successful workflow run
3. Download the `debug-apk` artifact
4. Transfer to your phone (email it to yourself, Google Drive, USB, etc.)
5. Enable "Install from unknown sources" if prompted
6. Open the APK to install

## Dependencies (gradle/libs.versions.toml)

All versions are centralized in the version catalog:
- **Core**: AndroidX Core KTX, AppCompat, Material
- **Compose**: BOM-managed (UI, Material 3, Activity Compose, Lifecycle ViewModel Compose)
- **CameraX**: camera-core, camera-camera2, camera-lifecycle, camera-view (v1.4.0)
- **Image**: AndroidX Palette KTX
- **Test**: JUnit, AndroidX Test, Espresso, Compose UI Test

When adding dependencies, always update `gradle/libs.versions.toml` first, then reference via `libs.*` in `build.gradle.kts`.

## Known Issues & Future Work

- App needs a ViewModel layer to properly separate camera/palette logic from UI
- No persistent storage for saved palettes
- No share/export functionality for color palettes
- No color naming beyond swatch type labels (e.g., actual color names like "Coral Red")
- `LocalLifecycleOwner` usage in CameraScreen may need updating for newer Compose lifecycle APIs

## Development Environment

Developed on WSL2. Always use the Gradle wrapper:
```bash
chmod +x gradlew   # If permission issues
./gradlew <task>
```
