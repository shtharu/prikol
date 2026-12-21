# Repository instructions

## Product direction
PRIKOL now ships Пульс — a personal finance manager for Android. The launcher app is an offline-first income, expense, budget, debt and financial-insights tool. The former LIFEQUEST experience remains in the source tree as legacy code, but is no longer the launcher experience.

## Android stack
- Kotlin + Jetpack Compose + Material 3
- Room for persistent local data
- Min SDK 26; compile/target SDK 36
- JDK 17; Gradle 8.13

## Engineering rules
- Preserve offline-first behavior. No bank connections, internet permission, analytics, ads, cloud sync, or remote AI without a separate explicit product decision.
- Voice entry uses Android's system speech-recognition activity; always show the parsed transaction for confirmation before saving.
- Financial calculations must be deterministic and derived from stored transactions; never invent missing balances or imply bank synchronization.
- Keep currency in integer rubles; do not use floating-point values for stored money.
- Keep database migrations non-destructive and add focused tests for parsing and calculations.
- Run :app:testDebugUnitTest before calling tests verified. Do not create a release APK without explicit approval.
