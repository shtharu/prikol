# Architecture

## Stack
Kotlin, Android Gradle Plugin, Jetpack Compose, Material 3, ViewModel, StateFlow, Room, and Kotlin coroutines.

## Layers
- UI: Compose screens render immutable UI state and send actions to the ViewModel.
- ViewModel: coordinates UI events and exposes StateFlow.
- Repository: owns quest completion and progression transactions.
- Data: Room entities, DAO, database, and explicit schema migrations.
- Habits: recurring habit definitions and dated check-ins, protected by a unique `(habitId, date)` index; archive hides a habit without deleting its history, while permanent deletion removes its check-ins transactionally.
- Domain: pure progression calculations and deterministic achievement evaluation.

## Data flow
Compose -> ViewModel -> Repository -> Room
Room Flow -> ViewModel StateFlow -> Compose

Quest completion and XP award are committed in one Room transaction. A quest can only be completed once. Habit check-ins and XP awards are also committed in one transaction; a unique database index prevents duplicate daily rewards. Habit and player streaks use the device's local date. Room migration 1→2 adds habit tables without deleting existing quest or player data.

Achievements are derived from the current local player profile, completed quests, active habits, and today's habit check-ins. They do not require a separate persistence table, so unlock state stays consistent with source progress and does not introduce duplicate state to migrate.

## Privacy
The app requests no internet permission and stores progress in the app's private local database. Uninstalling the app removes its local data. Backup/export is a planned release requirement.
