# Sky Glass

An Android-only weather application built with **Kotlin** and **Jetpack Compose**.

## Tech Stack & Configuration

- **Language:** Kotlin `2.0.21`
- **UI Toolkit:** Jetpack Compose (Material 3, Compose BOM)
- **Android Gradle Plugin (AGP):** `8.7.3`
- **Gradle:** `8.10.2`
- **Java / JVM Target:** `17`
- **SDK Versions:**
  - `compileSdk`: `35`
  - `minSdk`: `26`
  - `targetSdk`: `35`
- **Application ID:** `com.skyglass.app`
- **Key Libraries:** Jetpack Glance (App Widgets), DataStore, WorkManager, Google Play Services Location, Kotlinx Coroutines

## Features

- **Weather UI & Animations:** Glassmorphic interface components (`LiquidGlassCard`, `DynamicIslandPill`, `LiquidIosToggle`, `WeatherAnimationCanvas`), hourly temperature and rain chart, and settings dialog.
- **App Shortcuts:** Quick launcher shortcuts defined in `shortcuts.xml` for **Rain Radar** (`radar`) and **Air Quality / AQI** (`aqi`).
- **Home Screen Widgets:** Built with Jetpack Glance (`androidx.glance`).
- **Background Updates & Location:** Periodic background work via WorkManager, location access via Google Play Services Location, local preferences via DataStore, and notification support.

## Project Structure

```text
sky-glass/
├── .github/workflows/
│   └── android-build.yml          # GitHub Actions CI/CD workflow
├── app/
│   ├── build.gradle.kts           # App module configuration & dependencies
│   └── src/main/
│       ├── AndroidManifest.xml    # Permissions, MainActivity, & app metadata
│       ├── java/com/skyglass/app/
│       │   ├── MainActivity.kt
│       │   ├── data/local/
│       │   ├── domain/
│       │   ├── service/
│       │   ├── ui/                # Screens & Compose components
│       │   ├── utils/
│       │   └── work/
│       └── res/xml/
│           └── shortcuts.xml      # Rain Radar & AQI app shortcuts
├── gradle/wrapper/
│   └── gradle-wrapper.properties  # Gradle 8.10.2 wrapper
├── build.gradle.kts               # Root project plugins
└── settings.gradle.kts            # Project & module settings (SkyGlass)
```

## Build Instructions

Requires JDK 17. Run the Gradle Wrapper from the project root to build the Debug APK:

```bash
./gradlew assembleDebug
```

## CI/CD

The `.github/workflows/android-build.yml` GitHub Actions workflow runs on `ubuntu-latest` with JDK 17 (Temurin) and Gradle `8.10.2`. It compiles the Debug APK (`./gradlew assembleDebug --stacktrace`), uploads the APK as a build artifact (`sky-glass-debug-apk`, retained for 30 days), and publishes a GitHub Release.

## Stable signing (CI)

Add repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
