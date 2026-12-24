# Petio verification map

This directory is the maintained source for verifying the user-facing behavior of Petio. Read this index before driving the app, then use the matching feature file as the recipe.

## Baseline preconditions

- `local.properties` defines `sdk.dir` (Android SDK with `android-35` arm64 system image), `supabase.url`, and `supabase.key`.
- Launch Petio in an isolated disposable emulator via `.agents/skills/verify/scripts/petio-verify launch --run-id <RUN_ID>` and `source /tmp/petio-verify-<RUN_ID>/env.sh`.
- Run `.agents/skills/verify/scripts/petio-verify lint --env "$PETIO_RUN_DIR/env.sh"` and require exit code `0` (0 Android Lint errors).
- Run `.agents/skills/verify/scripts/petio-verify doctor --env "$PETIO_RUN_DIR/env.sh"` and require all checks (`emulator_pid_alive`, `adb_device_online`, `android_boot_completed`, `app_installed`, `app_process_running`, `apk_matches_launch_build`, `supabase_ping`, `lint_report_clean`) to report `PASS`.
- Never drive an emulator or physical device whose serial does not match `$PETIO_ADB_SERIAL`.

## Driving conventions

- Start every recipe from the baseline clean-install state (`Welcome to Petio` onboarding screen) unless its `Preconditions:` say a pet must already exist.
- Prefer stable text and content-description handles (`ui tap --text`, `ui type --text`, `ui wait --text`) over coordinates.
- Treat every command as literal. Keep quoted labels and flags unchanged.
- Verify every persisted mutation with a second read-only check: both a UI view and `petio-verify db query`.
- Run `petio-verify cleanup --env "$PETIO_RUN_DIR/env.sh"` after every run. Never delete `.verify-artifacts/$PETIO_RUN_ID/`.

## Proof and skip reporting

- Capture the user action and the resulting state, not only the final screen.
- UI proof includes a `uiautomator` XML dump (`ui dump --out`) and a PNG screenshot (`ui screenshot --out`) showing the app screen and data.
- Mutation proof includes a read-only SQLite query (`db query --out`) confirming the persisted rows and `pending_sync` entries.
- Pre-flight proof includes `supabase-ping.txt` and `lint/lint-results-debug.txt`.
- Record the feature ID and entry point used with every artifact.
- Report an unreachable or broken path with the attempted command and observed output. Do not report a skipped entry point as verified through another path.

## Feature entry contract

Each feature file starts with an H1 title and one paragraph describing the user-visible behavior. It then uses exactly four H2 sections in this order:

1. `Sub-features` lists short IDs with one line for each behavior.
2. `How to get to it (user POV)` lists every user entry point.
3. `Driving it with petio-verify` starts with `Preconditions:` and uses labeled bullets pairing each user action with an exact command and observable result.
4. `Gotchas` lists traps and known defects that can waste or invalidate a verification run.

## Features

- [Onboarding & Add Pet](./onboarding-and-add-pet.md) covers first-run welcome, creating a pet profile with goals, cancellation, top-bar pet pill display, and SQLite persistence.
- [Daily Wellness Logging](./daily-wellness-logging.md) covers logging meals, activities, bathroom, and mood from HomeScreen, updating daily fitness rings and the timeline, and date-filtered views.
- [Medical Records & Medications](./medical-records-and-medications.md) covers weight logging on the trend chart, vet visits, active prescriptions, medication toggling, and Vet Health Summary export.
- [Auth & Supabase Sync](./auth-and-supabase-sync.md) covers live Supabase ping, reaching Sign In / Sign Up from Onboarding or Profile, sign-in/recovery UI, and offline/online status visibility.
