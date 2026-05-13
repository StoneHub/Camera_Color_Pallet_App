# Camera Color Pallet Finish Line Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Turn the current camera palette prototype into a reliable, installable Android MVP that captures colors, lets users act on them, and has enough test/build coverage to maintain.

**Architecture:** Keep the app native Android with Jetpack Compose and CameraX. Extract palette/image logic into testable Kotlin units, move UI state into a ViewModel, and add a small local persistence layer for saved palettes. Defer cloud sync, accounts, and advanced design tooling until after the core capture-save-share loop is stable.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, CameraX, AndroidX Palette, AndroidX Lifecycle ViewModel, Room or DataStore, Gradle, GitHub Actions.

---

## Current Environment Finding

The host has no system-registered Java runtime. `java -version` and `/usr/libexec/java_home -V` fail because `/usr/bin/java` is only Apple's Java shim. Android Studio does include a working JBR at:

```bash
/Applications/Android Studio.app/Contents/jbr/Contents/Home
```

Gradle works when run with:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" sh gradlew testDebugUnitTest
```

On May 13, 2026, that command completed successfully against the dirty working tree.

## Resource Estimate

**Solo developer MVP:** 5-8 focused working days.

**With agent help:** 2-4 days if tasks are split cleanly and tested after each slice.

**Device resources needed:**
- One physical Android phone with camera access.
- Optional second Android device or emulator for layout/permission checks.
- Android Studio installed, or a standalone JDK 17/21 configured.
- GitHub Actions access for CI and release artifacts.
- A release signing keystore when preparing real distribution.

**Design/product resources needed:**
- App name decision: keep `CameraColorPallet` or rename to the correctly spelled `CameraColorPalette`.
- Minimal visual direction: utilitarian color tool vs. more creator/designer-oriented app.
- Decision on persistence scope: saved palettes only, or saved palettes plus captured thumbnail.

## Phase 0: Build and Repo Hygiene

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `gradle/wrapper/gradle-wrapper.properties`
- Modify: `app/build.gradle.kts`
- Modify: `CLAUDE.md`
- Modify: `.gitignore`

- [ ] **Step 1: Decide JDK strategy**

Use one of these two choices and document it in `CLAUDE.md`:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

or install a normal JDK and verify:

```bash
java -version
/usr/libexec/java_home -V
```

- [ ] **Step 2: Normalize wrapper usage**

Make the wrapper executable:

```bash
chmod +x gradlew
```

- [ ] **Step 3: Reconcile dependency versions**

Choose either the committed stable stack or the current upgraded stack. The current dirty tree builds with Gradle `9.5.1`, AGP `9.2.1`, Kotlin `2.3.21`, and Android Studio JBR `21.0.10`. Update `CLAUDE.md` to match whichever stack is retained.

- [ ] **Step 4: Remove accidental IDE churn from the commit**

Review `.idea/*` changes and keep only files intentionally tracked by the project. Add generated/local-only IDE files to `.gitignore` if needed.

- [ ] **Step 5: Verify baseline**

Run:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug
```

Expected: both tasks pass.

- [ ] **Step 6: Commit**

```bash
git add gradle app/build.gradle.kts build.gradle.kts settings.gradle.kts CLAUDE.md .gitignore gradlew
git commit -m "chore: stabilize Android build environment"
```

## Phase 1: Make Capture Reliable

**Files:**
- Modify: `app/src/main/java/com/stonecode/cameracolorpallet/ui/screens/CameraScreen.kt`
- Create: `app/src/main/java/com/stonecode/cameracolorpallet/palette/ImageBitmapConverter.kt`
- Create: `app/src/test/java/com/stonecode/cameracolorpallet/palette/HexColorFormatterTest.kt`
- Create: `app/src/main/java/com/stonecode/cameracolorpallet/palette/HexColorFormatter.kt`

- [ ] **Step 1: Extract hex formatting**

Create `HexColorFormatter.kt`:

```kotlin
package com.stonecode.cameracolorpallet.palette

fun rgbIntToHex(rgb: Int): String = "#%06X".format(0xFFFFFF and rgb)
```

- [ ] **Step 2: Add formatter tests**

Create `HexColorFormatterTest.kt`:

```kotlin
package com.stonecode.cameracolorpallet.palette

import org.junit.Assert.assertEquals
import org.junit.Test

class HexColorFormatterTest {
    @Test
    fun formatsBlack() {
        assertEquals("#000000", rgbIntToHex(0xFF000000.toInt()))
    }

    @Test
    fun formatsWhite() {
        assertEquals("#FFFFFF", rgbIntToHex(0xFFFFFFFF.toInt()))
    }

    @Test
    fun ignoresAlpha() {
        assertEquals("#336699", rgbIntToHex(0x12336699))
    }
}
```

- [ ] **Step 3: Run test**

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
```

Expected: formatter tests pass.

- [ ] **Step 4: Fix image capture conversion**

Replace the direct `image.planes[0]` decode path with a reliable CameraX image path. Preferred MVP option: configure `ImageCapture` for JPEG output where available, or save to an in-memory/file output and decode from the JPEG. Avoid assuming `ImageProxy` planes are JPEG bytes.

- [ ] **Step 5: Add error recovery**

Ensure `isProcessing` is reset in both success and error paths. Add a visible capture error message instead of only `printStackTrace()`.

- [ ] **Step 6: Physical device smoke test**

Install and test:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew installDebug
```

Expected: app opens, camera preview renders, capture returns colors, failed capture does not lock the button.

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java app/src/test/java
git commit -m "fix: make camera palette capture reliable"
```

## Phase 2: ViewModel and UI State

**Files:**
- Create: `app/src/main/java/com/stonecode/cameracolorpallet/palette/PaletteAnalyzer.kt`
- Create: `app/src/main/java/com/stonecode/cameracolorpallet/ui/screens/CameraUiState.kt`
- Create: `app/src/main/java/com/stonecode/cameracolorpallet/ui/screens/CameraViewModel.kt`
- Modify: `app/src/main/java/com/stonecode/cameracolorpallet/ui/screens/CameraScreen.kt`
- Test: `app/src/test/java/com/stonecode/cameracolorpallet/palette/PaletteAnalyzerTest.kt`

- [ ] **Step 1: Define UI state**

Create `CameraUiState.kt`:

```kotlin
package com.stonecode.cameracolorpallet.ui.screens

data class CameraUiState(
    val colors: List<ColorInfo> = emptyList(),
    val isProcessing: Boolean = false,
    val errorMessage: String? = null
)
```

- [ ] **Step 2: Extract palette analyzer**

Move palette-to-`ColorInfo` conversion out of the composable. Keep AndroidX `Palette` usage behind `PaletteAnalyzer` so UI code only receives domain data.

- [ ] **Step 3: Add ViewModel**

Create `CameraViewModel` to own `CameraUiState`, start/finish capture, clear errors, and receive generated palettes from the camera layer.

- [ ] **Step 4: Simplify composable**

Make `CameraScreen` render `CameraUiState` and call callbacks. Keep CameraX binding in the screen only if extracting it would create too much churn for the MVP.

- [ ] **Step 5: Test state transitions**

Add unit tests for processing start, successful palette result, and capture failure.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java app/src/test/java
git commit -m "refactor: move palette state into viewmodel"
```

## Phase 3: Save, Copy, and Share

**Files:**
- Create: `app/src/main/java/com/stonecode/cameracolorpallet/palette/SavedPalette.kt`
- Create: `app/src/main/java/com/stonecode/cameracolorpallet/palette/PaletteRepository.kt`
- Create: `app/src/main/java/com/stonecode/cameracolorpallet/palette/InMemoryPaletteRepository.kt`
- Modify: `app/src/main/java/com/stonecode/cameracolorpallet/ui/screens/CameraScreen.kt`
- Create: `app/src/main/java/com/stonecode/cameracolorpallet/ui/screens/SavedPalettesScreen.kt`

- [ ] **Step 1: Add saved palette model**

Create a model with ID, timestamp, and color list:

```kotlin
package com.stonecode.cameracolorpallet.palette

import com.stonecode.cameracolorpallet.ui.screens.ColorInfo

data class SavedPalette(
    val id: String,
    val createdAtMillis: Long,
    val colors: List<ColorInfo>
)
```

- [ ] **Step 2: Add copy hex action**

Each color row should expose a copy action for the hex value. Use Android clipboard APIs through a small callback from UI.

- [ ] **Step 3: Add share palette action**

Use Android `ACTION_SEND` with a text payload like:

```text
Vibrant #AABBCC
Muted #334455
Dark Muted #112233
```

- [ ] **Step 4: Add save palette action**

For MVP, begin with an in-memory repository to validate UI flow. Upgrade to Room/DataStore in Phase 4.

- [ ] **Step 5: Add saved palettes screen**

Add a simple two-tab or two-screen Compose flow: Camera and Saved. Saved palettes should show color swatches, hex values, share, and delete.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java
git commit -m "feat: add palette actions and saved palettes flow"
```

## Phase 4: Persistence

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`
- Create: Room/DataStore files under `app/src/main/java/com/stonecode/cameracolorpallet/palette/storage/`
- Test: repository tests

- [ ] **Step 1: Choose persistence**

Use Room if saved palettes may include multiple rows, thumbnails, search, notes, or sorting. Use DataStore only if saved data remains a small serialized list. Recommended: Room.

- [ ] **Step 2: Add dependencies**

Add Room runtime, KSP/compiler, and testing dependencies if Room is chosen.

- [ ] **Step 3: Implement repository**

Persist palettes with color hex values and labels. Keep captured images out of scope unless the product decision requires thumbnails.

- [ ] **Step 4: Test repository**

Add tests for save, list, delete, and replacement behavior.

- [ ] **Step 5: Commit**

```bash
git add gradle app/build.gradle.kts app/src/main/java app/src/test/java
git commit -m "feat: persist saved palettes"
```

## Phase 5: Product Polish and Release

**Files:**
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/mipmap-*`
- Modify: `app/build.gradle.kts`
- Modify: `.github/workflows/android-build.yml`
- Modify: `.github/workflows/release.yml`
- Modify: `CLAUDE.md`

- [ ] **Step 1: Fix naming**

Decide whether to rename `CameraColorPallet` to `CameraColorPalette`. If renaming, update app label, package naming only if worth the migration cost, docs, and repo copy.

- [ ] **Step 2: Improve permission UX**

Handle first ask, denied, and permanently denied states. Permanently denied should offer a settings deep link.

- [ ] **Step 3: Add empty and failure states**

Show useful UI when no palette is generated or capture fails.

- [ ] **Step 4: Add release versioning**

Update version before first distributable build:

```kotlin
versionCode = 2
versionName = "0.1.0"
```

- [ ] **Step 5: Configure signing**

Create a keystore, store secrets in GitHub Actions, and verify release build artifact is signed.

- [ ] **Step 6: Final verification**

Run:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew clean testDebugUnitTest assembleDebug assembleRelease
```

Then install debug on a physical phone and verify:
- Permission request works.
- Preview appears.
- Capture succeeds.
- Palette displays.
- Hex copy works.
- Share works.
- Save works.
- Saved palette persists after app restart.

- [ ] **Step 7: Commit and tag**

```bash
git add .
git commit -m "chore: prepare first MVP release"
git tag v0.1.0
git push origin main --tags
```

## Definition of Done

- Local Gradle test/build passes with documented JDK setup.
- GitHub Actions build passes.
- A debug APK can be installed from CI artifacts.
- A signed release APK can be produced when secrets are configured.
- Camera capture works on at least one physical Android device.
- Failed capture does not wedge the UI.
- Users can capture, view, copy, share, save, reopen, and delete palettes.
- Basic unit tests cover color formatting, palette state, and repository behavior.
- Docs describe current versions and real install/release steps.
