# Auth & Supabase Sync

Auth & Supabase Sync connects the local offline-first Petio database to the configured Supabase project for account sign-in/sign-up, password reset, 30-day soft deactivation/reactivation, guest pet migration, and cloud synchronization under Row-Level Security.

## Sub-features

- `supabase-health-ping` confirms the configured Supabase Auth (`/auth/v1/health`) and PostgREST (`/rest/v1/pets`) endpoints are reachable and enforce RLS.
- `auth-screen-entry` opens `AuthScreen` from Onboarding (`Already have an account? Sign In`) or `Profile` (`Sign Out`).
- `auth-password-reset-ui` opens the `Reset Password` modal bottom sheet via `Forgot Password?` in Sign In mode.
- `connectivity-badge` shows `Synced` (online) or `Offline` in `PetioTopBar`.

## How to get to it (user POV)

- Tap `Already have an account? Sign In` on the first-run `Welcome to Petio` onboarding screen.
- Tap the `Profile` tab in the bottom navigation bar and tap `Sign Out` under `Account & Cloud Sync`.

## Driving it with petio-verify

Preconditions:

- `local.properties` contains valid `supabase.url` and `supabase.key` values (or `SUPABASE_URL` / `SUPABASE_KEY` are exported).
- `petio-verify launch` is running and `petio-verify doctor --env "$PETIO_RUN_DIR/env.sh"` passed.

- **Ping Supabase directly.** Run:
  ```bash
  .agents/skills/verify/scripts/petio-verify supabase-ping --env "$PETIO_RUN_DIR/env.sh"
  ```
  Exit code `0`, `auth_health: PASS http=200 ... GoTrue`, `postgrest_rls_probe: PASS http=200 ... body=[]`, and `$PETIO_EVIDENCE_DIR/supabase-ping.txt` is written with a redacted API key.
- **Open Auth screen from Onboarding.** Run:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Already have an account? Sign In"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Email Address"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" dump --out "$PETIO_EVIDENCE_DIR/auth/auth-screen.xml"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" screenshot --out "$PETIO_EVIDENCE_DIR/auth/auth-screen.png"
  ```
  `AuthScreen` renders `Email Address`, `Password (min 6 characters)`, `Forgot Password?`, and `Continue as Guest (Offline Mode)`.
- **Open Reset Password sheet without submitting credentials.** Tap `Forgot Password?`, verify `Send Reset Link`, capture a screenshot, and dismiss:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Forgot Password?"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Send Reset Link"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" screenshot --out "$PETIO_EVIDENCE_DIR/auth/reset-password-sheet.png"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" back
  ```
- **Return via guest bypass and inspect persisted state.** Tap `Continue as Guest (Offline Mode)` and verify `app_state` and `pending_sync`:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Continue as Guest (Offline Mode)"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Welcome to Petio"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT key, value FROM app_state ORDER BY key;" \
    --out "$PETIO_EVIDENCE_DIR/auth/app-state.txt"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT id, entity_type, entity_id, action, owner_id FROM pending_sync;" \
    --out "$PETIO_EVIDENCE_DIR/auth/pending-sync.txt"
  ```
  After creating a pet, `PetioTopBar` renders `Synced` while online, and `Profile` -> `Sign Out` routes back to `AuthScreen`.

## Gotchas

- Never use personal or production credentials in automated verification scripts; `supabase-ping` performs read-only `GET` requests only.
- `PetioTopBar` shows `Synced` whenever `networkMonitor.isOnline` is true (even if guest `pending_sync` rows remain local); it reflects connectivity, not queue emptiness.
- `SyncEngine.flushPendingSync()` intentionally skips syncing while in guest mode (`currentSessionOrNull() == null`) and scopes flushes to the signed-in user's `owner_id`, preserving guest and other accounts' queued rows.
- `ActivePetManager` persists `last_active_owner_id` and `last_active_pet_id` in SQLite `app_state`. Signing out or dismissing a `Deactivated` account prompt via `Continue as Guest (Offline Mode)` signs out the Supabase session and clears both keys.
- In guest mode, tapping `Deactivate Account (30-Day Recovery)` on `ProfileScreen` fails quietly in `AuthRepository` because no authenticated session exists.
