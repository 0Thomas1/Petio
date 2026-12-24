# Medical Records & Medications

Medical Records lets a user track weight check-ins on a trend chart, log vet visits with optional linked vaccines, add active prescriptions with local reminder scheduling, mark daily doses taken without deactivating prescriptions, and view or share a Vet Health Summary.

## Sub-features

- `medical-log-weight` records a weigh-in via `+ Log` and persists it to `weight_logs`.
- `medical-log-vet-visit` records a vet visit (clinic, type, cost, optional linked vaccines) into `vet_visits` and `vaccinations`.
- `medical-add-medication` records an active prescription with dosage, frequency, and reminder times into `medications` and schedules Android local alarms via `AndroidReminderScheduler`.
- `medical-toggle-medication` toggles today's `Taken` checkbox on `MedicationCard`, persisting `med_taken:<medId>:<yyyy-MM-dd>` in `app_state` while keeping `medications.is_active = 1`.
- `medical-archive-medication` archives an active prescription via `Archive <medName>` confirmation dialog, setting `medications.is_active = 0` and canceling scheduled local alarms.
- `medical-standalone-vaccine` logs a vaccination directly via `➕ Vaccine` (`Add Vaccination`) with dynamic today and +1 year booster defaults.
- `medical-document-picker-and-share` launches the Android system document picker from `Choose File` (uploading to `medical-records` when authenticated) and shares attached reports via `📤 Send to Insurance / Share`.
- `medical-vet-summary` opens `Vet Health Summary` from `Profile`, displays weights, vaccinations, and active medications, and launches the Android share chooser via `📤 Share with Vet`.

## How to get to it (user POV)

- Tap the `Medical` tab in the bottom navigation bar.
- From `Medical`, tap `+ Log` (on the weight trend card), `➕ Log Visit` (on the vet history card), or `➕ Add` (on the active prescriptions card).
- Tap the `Profile` tab and choose `📋 View & Export Vet Health Summary`.

## Driving it with petio-verify

Preconditions:

- `petio-verify doctor --env "$PETIO_RUN_DIR/env.sh"` reports all checks `PASS`.
- At least one pet (`Mochi`) exists.

- **Navigate to Medical tab.** Run `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Medical"` and `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Log Visit" --contains`. The Medical screen loads with the vet spend card, weight trend chart, and prescriptions section.
- **Log a weight entry.** Tap exact `+ Log` (avoids matching `➕ Log Visit`), enter `10.8`, and save:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "+ Log"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Save Weigh-in"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" type --text "Weight (" --contains --value "10.8" --hide-keyboard
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Save Weigh-in"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "10.8" --contains
  ```
- **Log a vet visit with a linked vaccine.** Tap `➕ Log Visit`, fill `Clinic / Hospital Name *` and `Total Cost ($)`, select `Rabies`, and save:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Log Visit" --contains
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Clinic / Hospital Name *"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" type --text "Clinic / Hospital Name *" --value "BayVet" --hide-keyboard
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" type --text "Total Cost ($)" --value "120" --hide-keyboard
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" scroll --direction down
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Rabies"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Save Vet Visit"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "BayVet" --contains
  ```
- **Add an active prescription and toggle `Taken`.** Scroll to prescriptions, tap `➕ Add`, enter `Heartgard` and `1chew`, save, and toggle the `CheckBox` twice (check then uncheck to confirm the prescription stays active):
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" scroll --direction down
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Add" --contains
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Medication Name *"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" type --text "Medication Name *" --value "Heartgard" --hide-keyboard
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" type --text "Dosage *" --value "1chew" --hide-keyboard
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" scroll --direction down
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Save Prescription"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Heartgard"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --class CheckBox
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" dump --out "$PETIO_EVIDENCE_DIR/medical/medical.xml"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" screenshot --out "$PETIO_EVIDENCE_DIR/medical/medical.png"
  ```
- **Verify Vet Health Summary and native share.** Navigate to `Profile`, open `View & Export Vet Health Summary`, confirm `Heartgard` is listed, and tap `Share with Vet`:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Profile"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "View & Export Vet Health Summary" --contains
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "View & Export Vet Health Summary" --contains
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Heartgard" --contains
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" screenshot --out "$PETIO_EVIDENCE_DIR/medical/vet-summary.png"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Share with Vet" --contains
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" dump --out "$PETIO_EVIDENCE_DIR/medical/share-sheet.xml"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" back
  ```
- **Confirm SQLite persistence.** Inspect `weight_logs`, `vet_visits`, `vaccinations`, `medications`, and `app_state`:
  ```bash
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query --sql "SELECT id, weight, logged_at, sync_status FROM weight_logs;" --out "$PETIO_EVIDENCE_DIR/medical/db-weights.txt"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query --sql "SELECT id, clinic_name, visit_date, cost, sync_status FROM vet_visits;" --out "$PETIO_EVIDENCE_DIR/medical/db-vet-visits.txt"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query --sql "SELECT id, name, administered_date, next_due_date, sync_status FROM vaccinations;" --out "$PETIO_EVIDENCE_DIR/medical/db-vaccinations.txt"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query --sql "SELECT id, name, dosage, frequency, reminder_times, is_active, sync_status FROM medications;" --out "$PETIO_EVIDENCE_DIR/medical/db-medications.txt"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query --sql "SELECT key, value FROM app_state WHERE key LIKE 'med_taken:%';" --out "$PETIO_EVIDENCE_DIR/medical/db-med-taken.txt"
  ```
  All five queries show the saved records, `medications.is_active` remains `1`, and `app_state` records `med_taken:<medId>:<today> = 1`.

## Gotchas

- Always match exact `+ Log` (not `--text "Log" --contains`) on `MedicalScreen` because `➕ Log Visit` renders above the weight trend card.
- On `MedicationCard`, `Text("Taken")` is a non-clickable sibling of the `CheckBox` (which has no `contentDescription`). Tap `--class CheckBox` rather than `--text "Taken"`.
- `Choose File` on `LogVetVisitBottomSheet` launches Android's `OpenDocument` system picker when running in `MainActivity`; authenticated sessions upload picked bytes to Supabase Storage `medical-records/<ownerId>/<petId>/<filename>`.
- `WeightTrendCanvasChart` filters `WeightLog` entries by the selected timeframe pill (`1M`, `6M`, `1Y`, `All`).
- Vet Care Spend sums visits matching the current calendar year formatted with cents (`$125.75`), and default visit / booster dates compute dynamically from the local calendar date.
