# Onboarding & Add Pet

Onboarding welcomes a first-time user with zero pets and leads them into creating a pet profile (name, species, breed, target weight, daily activity/meal goals) that unlocks the main Wellness, Medical, and Profile tabs and persists locally in SQLite alongside active pet selection.

## Sub-features

- `onboarding-welcome` shows the `Welcome to Petio` screen when local SQLite has zero pets.
- `add-pet-validation` rejects saving a blank pet name and keeps the user on the form.
- `add-pet-save` persists a new pet to SQLite (`pets` and `pending_sync`), records `last_active_pet_id` in `app_state`, navigates to Home, and displays the pet in the top-bar pet pill.
- `add-pet-cancel` returns from the Add Pet screen without inserting a row into SQLite.
- `pet-switcher-add` opens Add Pet from the top-bar pet switcher (`➕ Add New Pet`) when at least one pet already exists.
- `edit-and-archive-pet` opens `Edit Pet Profile` from `PetSwitcherBottomSheet` (`Edit <petName>`), updates fields in place without duplicating rows, and soft-archives a pet via `Archive Pet` (`is_active = 0`).

## How to get to it (user POV)

- Tap `Add Your Pet` on the first-run `Welcome to Petio` onboarding screen.
- Tap the active pet pill in the top bar (for example `Mochi`), then tap `➕ Add New Pet` inside the `Switch Pet` bottom sheet.

## Driving it with petio-verify

Preconditions:

- `petio-verify launch` reached `Welcome to Petio` with an empty database (`0` rows in `pets`).
- `petio-verify doctor --env "$PETIO_RUN_DIR/env.sh"` reported all checks `PASS`.
- `source "$PETIO_RUN_DIR/env.sh"` has exported `PETIO_RUN_DIR` and `PETIO_EVIDENCE_DIR`.

- **Capture initial onboarding state.** Run `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" screenshot --out "$PETIO_EVIDENCE_DIR/onboarding/01-welcome.png"` and `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" dump --out "$PETIO_EVIDENCE_DIR/onboarding/01-welcome.xml"`. Hierarchy contains `Welcome to Petio` and `Add Your Pet`.
- **Open Add Pet form.** Tap `Add Your Pet`. Run `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Add Your Pet"` and `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Pet Name *"`. The Add Pet form appears with `Pet Name *` and `Breed (Optional)`.
- **Verify blank-name validation.** Scroll down and tap `Save Pet Profile` without entering a name. Run `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" scroll --direction down`, `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Save Pet Profile"`, and `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Please enter a pet name."`. Validation error appears and the user stays on Add Pet.
- **Enter pet details.** Scroll back up and enter name `Mochi`, breed `Shiba`, and target weight `10.5`. Run:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" scroll --direction up
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" type --text "Pet Name *" --value "Mochi" --hide-keyboard
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" type --text "Breed (Optional)" --value "Shiba" --hide-keyboard
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" type --text "Target Weight" --value "10.5" --hide-keyboard
  ```
- **Save pet profile.** Scroll down and tap `Save Pet Profile`. Run `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" scroll --direction down`, `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Save Pet Profile"`, and `.agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Mochi"`. Home renders with `Mochi` in the top bar and the `Wellness`, `Medical`, and `Profile` tabs visible.
- **Verify Pet Switcher entry and Cancel.** Open the switcher, enter `➕ Add New Pet`, and cancel without saving:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Mochi"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Switch Pet"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Add New Pet" --contains
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Pet Name *"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" scroll --direction down
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Cancel"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Mochi"
  ```
- **Confirm persisted state and proof.** Capture Home UI evidence and inspect SQLite (`pets`, `pending_sync`, and `app_state`):
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" dump --out "$PETIO_EVIDENCE_DIR/onboarding/02-home-mochi.xml"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" screenshot --out "$PETIO_EVIDENCE_DIR/onboarding/02-home-mochi.png"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT id, owner_id, name, species, breed, target_weight, sync_status FROM pets;" \
    --out "$PETIO_EVIDENCE_DIR/onboarding/03-db-pets.txt"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT entity_type, entity_id, action, owner_id FROM pending_sync;" \
    --out "$PETIO_EVIDENCE_DIR/onboarding/04-db-pending-sync.txt"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT key, value FROM app_state ORDER BY key;" \
    --out "$PETIO_EVIDENCE_DIR/onboarding/05-db-app-state.txt"
  ```
  `03-db-pets.txt` contains 1 row (`name=Mochi`, `breed=Shiba`, `target_weight=10.5`, `owner_id=guest_owner`, `sync_status=PENDING`), `04-db-pending-sync.txt` contains 1 matching `pets` `INSERT` row with `owner_id=guest_owner`, and `05-db-app-state.txt` contains `last_active_pet_id` matching Mochi's `id`.

## Gotchas

- `AddPetScreen` is vertically scrollable; `Save Pet Profile` and `Cancel` sit below the fold on 1080x2400 screens, so always `ui scroll --direction down` before tapping them.
- `adb shell input text` with `%s` spaces can drop trailing characters while Gboard initializes on Compose `OutlinedTextField`. Prefer single-word inputs for deterministic assertions and inspect the saved value in SQLite.
- Leaving `Target Weight` blank defaults the saved `target_weight` to `0.0`.
- Guest mode writes stay local without firing remote Supabase requests until the user signs in and migrates guest pets.
- Edit (`Edit <petName>`) and Archive (`Archive Pet`) flows are wired via `Screen.EditPet(petId)` and `PetRepository.updatePet` / `deletePet`.
