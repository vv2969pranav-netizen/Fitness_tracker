# Fitness Tracker

Offline-first native Android fitness tracker built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Room**, **DataStore**, and **osmdroid** (OpenStreetMap).

No account required — all workouts, GPS routes, body measurements, and progress photos stay strictly on-device.

## Features

- **Strength Training:** Routines, live set logging (`SET · PREV · KG/LB · REPS`), warm-up toggle, rest timer with notifications & haptics, 80 seeded offline exercises + custom exercises, and Epley estimated 1RM PR detection.
- **Cardio & GPS Tracking:** Foreground GPS route tracking using framework `LocationManager` (no Play Services required), offline-cached OpenStreetMap route view (`osmdroid`), per-km splits, pace/elevation stats, and manual cardio logging.
- **Body Metrics & Private Photos:** Weight trend, body measurements, and app-private progress photos (`filesDir/progress_photos/`) with side-by-side comparison.
- **Progress & Settings:** Custom Compose `Canvas` charts (`4W / 12W / 1Y / ALL`), customizable start screen, Dark/Light theme toggle, and lossless Metric (`kg/km/cm`) ↔ Imperial (`lb/mi/in`) conversion.

## Dependencies

Android/Gradle manages dependencies automatically via the version catalog (no Python `requirements.txt` is needed):
- [`gradle/libs.versions.toml`](gradle/libs.versions.toml)
- [`app/build.gradle.kts`](app/build.gradle.kts)

**Requirements on your laptop:**
- Android Studio (Ladybug or newer recommended)
- JDK 17 (bundled with Android Studio)
- Android SDK 35 (API 26+ device or emulator to run)

## Build & Run

```bash
# Run unit tests (1RM, unit conversion, Haversine pace & splits)
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Install directly onto a USB-connected Android phone
./gradlew installDebug
```

Or open the cloned folder in **Android Studio**, wait for Gradle sync, select your phone/emulator, and click **Run**.

## Design Notes

- Dark-default palette with **Deep Burnt Copper** (`#A34E18` dark / `#8A3F12` light) accent and **oval pill buttons** (`CircleShape`).
- Strict spacing tokens (`4 / 8 / 12 / 16 / 24 / 32 dp`), tabular numerals for aligned metrics, zero gradients or drop shadows.
- All measurements are stored internally in SI units (`kg`, `meters`, `cm`) and converted only at the UI boundary.
