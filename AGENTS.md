# Repository instructions

## Product direction
The repository contains Пульс — a non-bank personal-finance application. The current product is a web interface shared across browser, Telegram Mini App, and Android WebView. Do not treat the old LIFEQUEST/Room-only description as the current product architecture.

## Current architecture
- Root `index.html` is the canonical web application source (HTML, CSS, JavaScript).
- `telegram/index.html` embeds the root web application in Telegram Mini App.
- `app/src/main/assets/index.html` is the Android WebView copy of the canonical root file. Keep it byte-for-byte synchronized with root `index.html` whenever the web app changes.
- Android host: Kotlin, WebView, JDK 17, compile/target SDK 36, min SDK 26.
- Android JavaScript bridges provide native speech recognition and backup file access.
- Backend: Supabase Auth and PostgreSQL. User financial data is stored in `public.user_data` and scoped to the authenticated user; RLS is mandatory.
- Supabase client-side code may contain only the public/publishable key. Never expose service-role keys, bot tokens, or other secrets in client files.

## Product and data rules
- Пульс is not a bank. Do not add bank credentials, pretend to have bank synchronization, or imply that the app makes payments.
- Preserve account-level data isolation. Never scope financial data only to a device, Telegram profile string, or shared local default user.
- Financial calculations must be deterministic and derived from stored user data. Do not invent missing balances or transactions.
- Preserve user-entered records during migrations, imports, and synchronization.
- When editing financial data flows, consider offline behavior, retry safety, concurrent sessions/devices, and conflict handling.
- Voice entry must show parsed transaction details for confirmation before saving.
- Do not claim end-to-end encryption: financial records currently rely on the configured Supabase/database security and transport, without a separate app-level E2EE layer.
- Keep UI aligned with the established restrained green visual direction; dark theme must not use bright white text, backgrounds, or accents.

## Canonical web file workflow
1. Make web-interface changes in root `index.html`.
2. Copy the complete resulting file to `app/src/main/assets/index.html` for Android WebView.
3. Verify both files are identical after synchronization.
4. Check the Telegram wrapper still points to the root application.
5. Search the entire `rebuild` branch for stale or duplicate flows affected by the change.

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
