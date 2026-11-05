# LIFEQUEST — Android

LIFEQUEST is a native Android RPG that turns real-life actions into meaningful game progression.

## Current features
- Native Kotlin + Jetpack Compose + Material 3 interface.
- Offline-first local storage with Room; no account, analytics, ads, or network permission.
- Player XP, levels, and daily activity streak.
- Custom one-time quests across six life categories, with filters and safe deletion.
- Daily habits with individual streaks, archive support, permanent deletion, and one reward per habit per local day.
- Seven live achievements with progress indicators and automatic unlock evaluation.
- Starter quests for a new installation.
- Unit tests for progression, streaks, rewards, and achievement thresholds.
- GitHub Actions tests and assembles a debug APK.

## Build
Open in Android Studio with JDK 17 and Android SDK 36.

    ./gradlew :app:testDebugUnitTest
    ./gradlew :app:assembleDebug

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

## Data and privacy
Progress is stored in the app's private Room database and works offline. Uninstalling the app removes local data. Backup/export and device-to-device transfer remain planned before a production release.

## Legacy prototype
The root `index.html` is the earlier browser prototype retained for reference. It is not the Android application.

## Project notes
- Product scope: `docs/PRODUCT.md`
- Architecture: `docs/ARCHITECTURE.md`
