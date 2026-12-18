# Platform and Forward-Compatibility Support — Arrow Escape

## 1. SDK & Toolchain Configuration

| Setting | Value | Rationale |
|---|---|---|
| `minSdk` | **30** (Android 11) | Matches modern Android baselines (edge-to-edge WindowInsets, `HapticFeedbackConstants.CONFIRM`, scoped storage). |
| `targetSdk` | **36** | Targets Android 16 (API 36) platform behavior and Play Store compliance. |
| `compileSdk` | **36** | Compiles against Android 16 (API 36) public SDK APIs. |
| AGP | **9.1.1** | Latest stable Android Gradle Plugin with built-in Kotlin support. |
| Kotlin | **2.4.21** | Stable Kotlin 2.x compiler targeting **JVM 17**. |
| Gradle | **9.3.1** | Latest stable Gradle wrapper configured with `gradle/libs.versions.toml`. |
| Compose BOM | **2024.09.00** | Stable Material 3 + WindowSizeClass artifacts with zero alpha/beta dependencies. |
| `applicationId` | `com.laxmikantsah.arrowescape` | `versionCode = 2`, `versionName = "1.0"`. |

---

## 2. Version-Guarded APIs & API 30 Fallbacks

| File | API Guard | API 31+ Behavior | API 30 Fallback |
|---|---|---|---|
| `MainActivity.kt` | `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)` | Registers a custom fade-out `OnExitAnimationListener` on `SplashScreen`. | Uses `androidx.core.splashscreen.SplashScreen` default immediate dismissal without touching API 31+ platform splash exit animations. |
| `util/Haptics.kt` | `minSdk = 30` (`HapticFeedbackConstants.CONFIRM`) | Uses `HapticFeedbackConstants.CONFIRM` natively (introduced in API 30). | Supported natively on the API 30 minimum SDK baseline without obsolete `SDK_INT >= R` branching. |
| `MainActivity.kt` & `Theme.kt` | `enableEdgeToEdge()` + `WindowCompat.getInsetsController` | AndroidX Activity and Core handle API 35+ enforced edge-to-edge, transparent bars, and contrast protection internally via `SDK_INT` checks. | Transparent/scrimmed bars and light/dark bar icon polarity applied identically on API 30+. |
| `AndroidManifest.xml` & Compose Screens | `android:enableOnBackInvokedCallback="true"` + `BackHandler` | Participates in Android 13/14/15/16+ Predictive Back system animations (`OnBackInvokedDispatcher`), letting root `HomeScreen` animate back-to-home. | AndroidX `BackHandler` routes through `OnBackPressedDispatcher` seamlessly on API 30–32. |

---

## 3. Architecture Compliance Summary

- **Edge-to-Edge & WindowInsets**: Every `Scaffold` consumes `WindowInsets.safeDrawing` (status bars, navigation bars, display cutout, IME) and applies `consumeWindowInsets(innerPadding)`. `GameScreen` unions horizontal `WindowInsets.systemGestures` so gesture-navigation edges never overlap board tiles. Dialog scrims apply `windowInsetsPadding(WindowInsets.safeDrawing)`.
- **Large Screens & Foldables**: No `screenOrientation` or `resizeableActivity="false"` locks. `HomeScreen`, `LevelSelectScreen`, and `GameScreen` adapt across `Compact`, `Medium`, and `Expanded` via `WindowSizeClass` and `BoxWithConstraints`.
- **Storage & Permissions**: Only `android.permission.VIBRATE` is declared. All player progress and settings persist in app-private storage via **Jetpack DataStore Preferences** (`ProgressRepository`, `SettingsRepository`) with automatic `SharedPreferencesMigration`.
- **16 KB Page Size**: Pure Kotlin/AndroidX/Compose codebase with zero `.so` native libraries.
- **Launcher Icons & SplashScreen**: Legacy raster launcher icons (`mipmap-mdpi` through `mipmap-xxxhdpi` for `ic_launcher.png` and `ic_launcher_round.png`, derived from `store/icon-1024.png`) ensure full-tile artwork across launchers, while in-app branding and `Theme.SplashScreen` (`ic_splash_icon.xml`) share the matching `ic_launcher_art.png` artwork.

---

## 4. What to Check When Android 17 Ships

1. **Bump `compileSdk` & `targetSdk`**: Install SDK 37 via `sdkmanager`, update `compileSdk` and `targetSdk` in `app/build.gradle.kts`, and run `./gradlew :app:lintDebug` with `abortOnError = true` and `warningsAsErrors = true`.
2. **Platform Behavior Changes**: Review Android 17 release notes for any new runtime/background/broadcast/intent restrictions; confirm no hardcoded OS-version assumptions exist.
3. **Edge-to-Edge & Display Cutouts**: Test on Android 17 phone, foldable, and tablet emulators (portrait, landscape, multi-window) to confirm `WindowInsets.safeDrawing` and `systemGestures` still keep all interactive tiles and controls unobstructed.
4. **Predictive Back**: Verify back-to-home and in-app `BackHandler` transitions in `GameScreen`, `LevelSelectScreen`, `SettingsScreen`, and `HowToPlayScreen` on Android 17 gesture navigation.
5. **Permissions & Storage**: Confirm no new permission requirements affect `VIBRATE` or app-private `DataStore` files, and verify `bundleRelease` produces a clean 16 KB–compatible AAB.
