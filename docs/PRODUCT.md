# LIFEQUEST — product brief

## Product
A native Android RPG that turns real-life actions into meaningful game progression. The app should make personal development rewarding without turning every minute into a productivity contest.

## Implemented foundation
- Native Android UI built with Kotlin and Jetpack Compose.
- Offline-first operation; progress stays in the device's local Room database.
- Player level, XP progression, and daily activity streak.
- Custom one-time quests grouped by six life categories, with filters and safe deletion.
- Daily habits with individual streaks, one check-in per local day, repeatable XP rewards, archive, and confirmed permanent deletion.
- Seven automatically evaluated achievements covering quests, level, streak, and habits.
- Progress indicators and achievement unlock states on the home screen.
- Starter quests for a new installation.

## Design principles
- Game atmosphere, not a spreadsheet.
- One obvious primary action on the home screen.
- Short readable cards and large touch targets.
- Reward consistency, not perfection.
- No account, analytics SDK, ads, or network permission in the first release.

## Remaining release requirements
- Backup/export and restore with integrity checks.
- Habit editing, archiving, and deletion.
- Notifications with user-controlled schedules and exact-alarm-free defaults.
- Accessibility, small-screen, large-font, rotation, and lifecycle QA.
- Room migration instrumentation tests and physical-device testing.
- Release signing, privacy policy, store listing, and final release build.

Cloud sync, social features, payments, public profiles, AI coach, and leaderboards remain out of scope until separately designed.
