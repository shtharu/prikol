# Repository instructions

## Product direction
LIFEQUEST is a native Android app. The root index.html is a legacy browser prototype; do not extend it as the primary product.

## Android stack
- Kotlin + Jetpack Compose + Material 3
- ViewModel + StateFlow
- Room for persistent local data
- Min SDK 26; compile/target SDK 36
- JDK 17; Gradle 8.13

## Engineering rules
- Preserve offline-first behavior. Do not add network access, analytics, ads, or cloud sync without an explicit product decision.
- Put progression rules in the domain layer, not composables.
- Keep quest completion and XP changes transactional.
- Never award XP twice for the same quest.
- Add focused unit tests for progression rules and boundary cases.
- Run :app:testDebugUnitTest and :app:assembleDebug before calling a build verified.
