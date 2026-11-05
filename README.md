# LIFEQUEST — Android

LIFEQUEST is being developed as a native Android application, not as a mobile website.

## Android foundation
- Kotlin, Jetpack Compose, and Material 3
- Room database; offline-first
- Player XP and levels
- Custom quests in six life categories
- Transactional one-time quest completion rewards
- Daily activity streak
- Starter quests on first launch
- Unit tests for progression rules
- GitHub Actions workflow to test and assemble a debug APK

## Build
Open the repository in Android Studio with JDK 17 and Android SDK 36. The repository includes Gradle launch scripts that download Gradle 8.13 on first use.

Run:
    ./gradlew :app:testDebugUnitTest
    ./gradlew :app:assembleDebug

The debug APK is produced at app/build/outputs/apk/debug/app-debug.apk.

## Data and privacy
The app is offline-first. Progress is stored in the app's private Room database. The first milestone has no account, analytics, advertising, or cloud sync.

## Legacy prototype
The root index.html is the earlier browser prototype retained for reference. It is not the Android application.

## Project notes
- Product scope: docs/PRODUCT.md
- Architecture: docs/ARCHITECTURE.md
