# Architecture

## Stack
Kotlin, Android Gradle Plugin, Jetpack Compose, Material 3, ViewModel, StateFlow, Room, and Kotlin coroutines.

## Layers
- UI: Compose screens render immutable UI state and send actions to the ViewModel.
- ViewModel: coordinates UI events and exposes StateFlow.
- Repository: owns quest completion and progression transactions.
- Data: Room entities, DAO, and database.
- Domain: pure progression calculations.

## Data flow
Compose -> ViewModel -> Repository -> Room
Room Flow -> ViewModel StateFlow -> Compose

Quest completion and XP award are committed in one Room transaction. A quest can only be completed once. The player streak is updated in the same transaction using the device's local date.

## Privacy
The initial app requests no internet permission and stores progress in the app's private local database. Uninstalling the app removes its local data. Backup/export is a planned follow-up.
