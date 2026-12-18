# Arrow Escape

**Arrow Escape** is an offline, deterministic grid-based logic puzzle game for Android, built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Gameplay

- Tap an arrow only when every cell along its straight or diagonal ray to the board edge is empty.
- Walls stay in place and block arrow paths.
- Stacked arrows (layers 2 or 3) reveal the next arrow underneath when the top arrow escapes.
- In Strict mode, each tier gives 2 or 3 hearts. Tapping a blocked arrow costs a heart.
- The game is designed to work offline.

## Android compatibility

| Setting | Value |
| --- | --- |
| Application ID | `com.laxmikantsah.arrowescape` |
| Minimum Android version | Android 11 (API 30) |
| Target SDK | 36 |
| Version | 1.0 (versionCode 2) |

## Download and install

### Download the latest APK

1. Open the repository's [Actions](../../actions/workflows/android-apk.yml) page.
2. Select the latest successful **Android APK** workflow run.
3. Under **Artifacts**, download **Arrow-Escape-debug-apk**.
4. Extract the ZIP and install `app-debug.apk` on your Android device.

For tagged versions, check the repository's [Releases](../../releases) page for the APK attached to the release.

> **Important (Launcher Icon Cache):** Android home screen launchers cache app icons by package name. If you previously installed an earlier build, **uninstall the old app completely before installing the new APK** (`adb uninstall com.laxmikantsah.arrowescape`) so the updated launcher icon appears.
>
> The automated workflow produces a debug-signed APK for testing and direct installation. It is not a Play Store production-signed release. Android may ask you to allow installation from your browser or file manager.

## Build locally

1. Install Android Studio and a compatible JDK 17.
2. Clone this repository and open it in Android Studio, or use the included Gradle wrapper.
3. Run unit tests:

   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

4. Build the debug APK:

   ```bash
   ./gradlew :app:assembleDebug
   ```

5. Find the APK at:

   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```

The Android build uses the Gradle wrapper included in this repository.

## Automated APK builds

The GitHub Actions workflow at `.github/workflows/android-apk.yml`:

- Runs on pushes to `main`, version tags (`v*`), and manual dispatch.
- Runs the unit tests and builds the debug APK.
- Uploads the APK as a downloadable Actions artifact.
- Attaches the APK to a GitHub Release when a `v*` tag is pushed.

You can start a build manually from **Actions → Android APK → Run workflow**.

## Project structure

- `app/` — Android application source, resources, and tests.
- `gradle/` — Gradle version catalog and wrapper configuration.
- `app/build.gradle.kts` — Android application build configuration.

## Permissions

The app manifest currently declares the Android vibration permission. No account or sign-in is required to play the offline puzzle game.

## License

No license file is currently included. All rights remain with the repository owner unless a license is added.
