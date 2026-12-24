---
name: verify
description: "Verify the Petio Android (KMP + Compose) app end to end: run Android Lint, ping live Supabase Auth/PostgREST endpoints, launch an isolated headless Android emulator with a fresh database, drive real UI journeys, inspect SQLite side effects, and preserve proof artifacts. Reach for this whenever proving a feature, bug fix, or pre-merge state in Petio."
---

# Verify Petio

Petio is a Kotlin Multiplatform pet wellness and medical tracking app. Its primary user-facing surface is the **Android Compose app** (`dev.thomascheng.petio.petio`, built from `:androidApp` + `:sharedUI` + `:sharedLogic`), backed by local SQLite (`petio.db` via SQLDelight) and **Supabase** (Auth, PostgREST, Storage). Secondary surfaces are the shared KMP logic tests (`:sharedLogic:testAndroidHostTest`, `:sharedLogic:iosSimulatorArm64Test`) and Compose UI host tests (`:sharedUI:testAndroidHostTest`); `iosApp/` is currently still the KMP template shell and is not a live UI verification target yet.

All verification runs use the executable helper `.agents/skills/verify/scripts/petio-verify`, which isolates every run in its own disposable AVD (`/tmp/petio-verify-<RUN_ID>/avd`) on a dedicated emulator port (`5570`–`5598`), never touches `~/.android/avd` or any unowned device/emulator, and stores surviving proof under `.verify-artifacts/<RUN_ID>/`.

Read [features/README.md](./features/README.md) before driving a feature.

## Launch

Start a clean, isolated Petio instance from an empty database (builds `:androidApp:assembleDebug`, creates a disposable Android 35 arm64 AVD under `/tmp/petio-verify-<RUN_ID>/avd`, boots headless detached from the shell session, disables animations, installs the APK, runs `pm clear dev.thomascheng.petio.petio`, launches `.MainActivity`, and waits until `Welcome to Petio` renders in `uiautomator`):

```bash
.agents/skills/verify/scripts/petio-verify launch --run-id verify-$(date +%Y%m%d-%H%M%S)
```

Pass `--skip-build` only when reusing an already-built `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

**Ready signal:** stdout prints `READY` along with `env_file: /tmp/petio-verify-<RUN_ID>/env.sh`, `adb_serial`, `emulator_pid`, and `evidence_dir`. Source the exported environment file before running subsequent commands (or pass `--env <env_file>`):

```bash
source /tmp/petio-verify-<RUN_ID>/env.sh
```

**Isolation:** Each run owns a unique `/tmp/petio-verify-<RUN_ID>` scratch directory and console port in `5570`–`5598`. Never drive an emulator serial not recorded in `$PETIO_ADB_SERIAL`. Always run [Cleanup](#cleanup) when finished, including after failed runs.

## Doctor

Run this read-only health check first after `launch` and whenever anything looks off:

```bash
.agents/skills/verify/scripts/petio-verify doctor --env "$PETIO_RUN_DIR/env.sh"
```

`doctor` exits `0` only when every check passes:
1. `emulator_pid_alive` — recorded `$PETIO_EMULATOR_PID` is still running.
2. `adb_device_online` & `android_boot_completed` — `$PETIO_ADB_SERIAL` is `device` with `sys.boot_completed=1`.
3. `app_installed` & `app_process_running` — `dev.thomascheng.petio.petio` is installed and has a live PID.
4. `apk_matches_launch_build` — on-disk debug APK SHA-256 still matches `$PETIO_APK_SHA256` (catches stale installs after edits).
5. `supabase_ping` — live read-only HTTP probe against Supabase Auth and PostgREST (details below).
6. `lint_report_clean` — checks the latest Android Lint report for zero errors (prompts you to run `petio-verify lint` if not generated yet).

### Pre-flight gates: Linting & Supabase Ping

Run both standalone gates as part of every verification pass (they write proof into `$PETIO_EVIDENCE_DIR` when `--env` is supplied, and also work without an emulator):

- **Android Lint** (analyzes `:androidApp`, `:sharedUI`, and `:sharedLogic` via `:androidApp:lintDebug` and archives `lint-results-debug.txt` + Gradle output):
  ```bash
  .agents/skills/verify/scripts/petio-verify lint --env "$PETIO_RUN_DIR/env.sh"
  ```
- **Supabase Ping** (reads `supabase.url` / `supabase.key` from `local.properties` or `SUPABASE_URL` / `SUPABASE_KEY`, redacts the key, verifies `GET /auth/v1/health` returns HTTP 200 with GoTrue metadata, and verifies `GET /rest/v1/pets?select=id&limit=1` returns HTTP 200 `[]` confirming PostgREST reachability and active RLS):
  ```bash
  .agents/skills/verify/scripts/petio-verify supabase-ping --env "$PETIO_RUN_DIR/env.sh"
  ```
- **Automated KMP & UI tests** (run alongside live driving when verifying logic/data changes):
  ```bash
  ./gradlew :sharedLogic:testAndroidHostTest :sharedUI:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --no-daemon --console=plain
  ```

## Drive

Drive the live Android UI via `uiautomator` accessibility text and content descriptions—never hardcoded pixel coordinates:

- **Inspect current UI tree:**
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" dump --out "$PETIO_EVIDENCE_DIR/screen.xml"
  ```
- **Wait for text (replaces fixed sleeps):**
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Save Pet Profile" --timeout 30
  ```
- **Tap by exact text, substring, content description, or Android class name:**
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Add Your Pet"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Medical" --contains
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --class CheckBox
  ```
- **Focus a labeled text field and enter text:**
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" type --text "Pet Name *" --value "Mochi" --hide-keyboard
  ```
- **Scroll long forms or press Back:**
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" scroll --direction down
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" back
  ```
- **Capture PNG screenshot:**
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" screenshot --out "$PETIO_EVIDENCE_DIR/after-save.png"
  ```
- **Inspect persisted SQLite database (read-only copy via `run-as`):**
  ```bash
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT id, owner_id, name, species, sync_status FROM pets;" \
    --out "$PETIO_EVIDENCE_DIR/db-pets.txt"
  ```
- **Capture app logcat:**
  ```bash
  .agents/skills/verify/scripts/petio-verify logcat --env "$PETIO_RUN_DIR/env.sh" --out "$PETIO_EVIDENCE_DIR/logcat.txt"
  ```

Follow the feature recipes in [features/README.md](./features/README.md) for exact user flows, handles, and gotchas.

## Evidence

Every verification run saves its surviving proof artifacts under `.verify-artifacts/<RUN_ID>/` (gitignored, outside `/tmp/petio-verify-<RUN_ID>` so cleanup never touches them).

Proof standards:
- Exercise the real user UI path on the running Android app—never mutate SQLite directly to fabricate a pass.
- Capture **both** the action and the resulting state: UI hierarchy XML (`ui dump --out`), PNG screenshot (`ui screenshot --out`), and persisted SQLite side effects (`db query --out`).
- Include pre-flight gate artifacts: `supabase-ping.txt` and `lint/lint-results-debug.txt` (+ `lint/gradle-lint.log`).
- Record the feature ID and entry point alongside each artifact. If a journey fails due to a real bug or unwired UI callback (see feature `Gotchas`), report the failure with the command and evidence—never weaken the journey to make it pass.
- Note on network side effects: `supabase-ping` performs read-only `GET` requests only. Guest-mode writes in Petio still attempt a background `POST` to Supabase (see feature gotchas); never use real user credentials during automated runs.

## Cleanup

Always tear down the disposable emulator and `/tmp` scratch AVD after every run (including failed runs):

```bash
.agents/skills/verify/scripts/petio-verify cleanup --env "$PETIO_RUN_DIR/env.sh"
```

`cleanup` sends `adb -s "$PETIO_ADB_SERIAL" emu kill`, terminates **only** `$PETIO_EMULATOR_PID` if still alive (never `pkill` by process name), deletes `/tmp/petio-verify-<RUN_ID>`, and prints the preserved files still present in `.verify-artifacts/<RUN_ID>/`. Confirm those files exist after cleanup completes.

## Helpers

| Helper | Path | Purpose |
|---|---|---|
| `petio-verify` | `.agents/skills/verify/scripts/petio-verify` | Executable Python 3 CLI wrapping `launch`, `doctor`, `lint`, `supabase-ping`, `ui` (`dump`, `wait`, `tap`, `type`, `scroll`, `back`, `screenshot`), `db query`, `logcat`, and `cleanup`. |

Run `.agents/skills/verify/scripts/petio-verify --help` or `<subcommand> --help` for full flags.
