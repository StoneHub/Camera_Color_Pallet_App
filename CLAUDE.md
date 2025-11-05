# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**CameraColorPallet** is an Android application built with Kotlin that appears to be designed for camera-based color palette functionality. This is a fresh Android Studio project using modern Android development practices.

- **Package name**: `com.stonecode.cameracolorpallet`
- **Language**: Kotlin
- **Min SDK**: 24 (Android 7.0)
- **Target SDK**: 36
- **Build system**: Gradle with Kotlin DSL
- **Java version**: 11

## Build Configuration

### Version Catalog (gradle/libs.versions.toml)
This project uses Gradle's version catalog for dependency management. Key versions:
- Android Gradle Plugin: 8.13.0
- Kotlin: 2.0.21
- Core dependencies managed via `libs.versions.toml`

### Build Commands

**Build the project:**
```bash
./gradlew build
```

**Clean build:**
```bash
./gradlew clean build
```

**Assemble debug APK:**
```bash
./gradlew assembleDebug
```

**Assemble release APK:**
```bash
./gradlew assembleRelease
```

**Install on connected device/emulator:**
```bash
./gradlew installDebug
```

## Testing

### Run all tests:
```bash
./gradlew test
```

### Run unit tests only:
```bash
./gradlew testDebugUnitTest
```

### Run instrumented tests (requires device/emulator):
```bash
./gradlew connectedAndroidTest
```

### Run specific test class:
```bash
./gradlew test --tests com.stonecode.cameracolorpallet.ExampleUnitTest
```

### Run instrumented test class:
```bash
./gradlew connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.stonecode.cameracolorpallet.ExampleInstrumentedTest
```

## Project Structure

```
app/
├── src/
│   ├── main/
│   │   ├── java/com/stonecode/cameracolorpallet/  # Main Kotlin source files
│   │   ├── res/                                     # Resources (layouts, drawables, values)
│   │   └── AndroidManifest.xml
│   ├── test/                                        # Unit tests (JVM)
│   └── androidTest/                                 # Instrumented tests (Android)
├── build.gradle.kts                                 # App-level build configuration
└── proguard-rules.pro                               # ProGuard rules for release builds
```

## Architecture Notes

This is a fresh Android project template. As development progresses:
- Main application code will be in `app/src/main/java/com/stonecode/cameracolorpallet/`
- The app currently has no activities defined in the manifest - these will be added as the app is developed
- UI layouts will be in `app/src/main/res/layout/`
- The project follows the standard Android single-module structure

## Gradle Properties

- **JVM heap**: 2GB (`-Xmx2048m`)
- **AndroidX**: Enabled
- **Kotlin code style**: Official
- **Non-transitive R class**: Enabled (for smaller R classes)

## Development Environment

This project is configured for development in Android Studio on WSL2 (Windows Subsystem for Linux).

### Gradle Wrapper
Always use the Gradle wrapper (`./gradlew`) instead of a system-installed Gradle to ensure version consistency.

### On Windows (WSL2):
The gradlew script is executable. If you encounter permission issues:
```bash
chmod +x gradlew
```

## Dependencies

Current dependencies are minimal (starter template):
- AndroidX Core KTX
- AndroidX AppCompat
- Material Design Components
- JUnit (unit testing)
- AndroidX Test (instrumented testing)
- Espresso (UI testing)

When adding new dependencies, update `gradle/libs.versions.toml` to maintain centralized version management.
