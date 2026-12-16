# Arrow Escape

An offline, deterministic logic puzzle game built with Kotlin and Jetpack Compose (Material 3).

## Game Rules
- Tap an arrow only when every cell along its straight or diagonal ray to the board edge is empty.
- Walls (`Cell.Wall`) never move and block rays.
- Stacked arrows (`layer` 2 or 3) reveal the next arrow underneath when the top arrow escapes.
- Strict mode gives 2 or 3 hearts depending on tier; tapping a blocked arrow costs a heart.

## Build & Run
1. Open the project in Android Studio (or use the included Gradle wrapper).
2. Run unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
3. Build debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. Run on an Android device or emulator (minSdk 24, targetSdk 36).
