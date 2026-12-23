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

## Mandatory authentication policy for the `rebuild` branch

This policy is mandatory and takes precedence over UI convenience, legacy behavior, merges, and copied code.

- Registration/authentication is required before a user can enter the Пульс application in `rebuild`. There must be no guest mode or anonymous bypass in that branch.
- Test/development branches and temporary test builds MAY contain a clearly identified skip-registration button or guest mode when needed for testing. This permission applies only outside `rebuild` and does not authorize carrying the bypass into `rebuild`.
- Before transferring, merging, cherry-picking, rebasing, synchronizing, or copying any code from a test/development branch into `rebuild`, remove the skip-registration button and every equivalent UI route, link, deep link, automatic fallback, guest-mode handler, temporary-user state, and unauthenticated entry path. Remove associated guest-mode functions and default-user fallbacks as well.
- In `rebuild`, never add or restore a button, link, menu item, deep link, automatic fallback, or other route that lets a user skip registration or continue without an authenticated account. This includes wording such as "Временно пропустить регистрацию", "Продолжить без регистрации", "Пропустить", "Гостевой режим", "Войти как гость", and any equivalent wording or behavior.
- All account data and sessions must remain scoped to the authenticated account, never merely to the device or a shared local default user.
- Before every change to this branch, inspect the affected authentication and startup flow. After every change, search the entire branch for guest-mode identifiers, skip-registration UI/text, unauthenticated entry paths, and default-user fallbacks.
- Repeat these checks after merges, cherry-picks, rebases, branch synchronization, file restoration, or conflict resolution. Never assume another branch follows this policy; when bringing code into `rebuild`, enforce this policy on the resulting code.
- If a requested change conflicts with this policy, do not implement the bypass. Preserve mandatory authentication and explain the conflict.
- Do not claim this policy is enforced or verified unless the branch contents have actually been inspected and the relevant checks have passed.

This policy applies specifically to `rebuild` and must remain in force for all future work on that branch.
