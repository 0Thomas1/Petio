# Daily Wellness Logging

Daily Wellness lets a user log meals, walks/activities, bathroom events, and mood entries for the active pet on the selected date, updating the daily fitness rings, the reverse-chronological timeline feed, and local SQLite tables, and delete timeline entries cleanly.

## Sub-features

- `wellness-log-meal` logs a meal via the `Meal` quick action and updates the `Nutrition` ring and timeline.
- `wellness-log-walk` logs an activity via the `Walk` quick action and updates the `Activity` ring and timeline.
- `wellness-log-potty` logs a bathroom entry via the `Potty` quick action and appends it to the timeline.
- `wellness-log-mood` logs an energy/mood check-in via the `Mood` quick action and appends it to the timeline.
- `wellness-timeline-delete` prompts with `Delete Entry` and removes the confirmed entry from the UI and SQLite while queuing a `DELETE` sync action.

## How to get to it (user POV)

- Open the `Wellness` tab in the bottom navigation bar (default landing screen once at least one pet exists).
- Tap `Meal`, `Walk`, `Potty`, or `Mood` in the quick-action row on HomeScreen.
- Tap any card in `Today's Activity` to open the `Delete Entry` confirmation dialog.

## Driving it with petio-verify

Preconditions:

- `petio-verify doctor --env "$PETIO_RUN_DIR/env.sh"` reports all checks `PASS`.
- At least one pet (`Mochi`) exists and the app is on the `Wellness` tab (`Activity`, `Nutrition`, `Care & Meds` visible).

- **Log a meal.** Open `Meal` and save:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Meal"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Save Meal"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Save Meal"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Meal"
  ```
- **Log a walk, potty, and mood entry.** Drive the remaining quick actions:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Walk"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Activity Type"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" scroll --direction down
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Save Activity"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Walk"

  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Potty"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Save Bathroom Log"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Save Bathroom Log"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Potty"

  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Mood"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Save Mood"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Save Mood"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Mood"
  ```
- **Confirm chronological timeline and SQLite rows.** Scroll down to the timeline, capture UI evidence, and verify all four tables:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" scroll --direction down
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" dump --out "$PETIO_EVIDENCE_DIR/wellness/timeline-before-delete.xml"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" screenshot --out "$PETIO_EVIDENCE_DIR/wellness/timeline-before-delete.png"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT id, food_type, portion_value, portion_unit, appetite, logged_at, sync_status FROM meal_logs;" \
    --out "$PETIO_EVIDENCE_DIR/wellness/db-meals.txt"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT id, activity_type, duration_minutes, logged_at, sync_status FROM activity_logs;" \
    --out "$PETIO_EVIDENCE_DIR/wellness/db-activities.txt"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT id, elimination_type, stool_score, has_abnormality, logged_at, sync_status FROM bathroom_logs;" \
    --out "$PETIO_EVIDENCE_DIR/wellness/db-bathroom.txt"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT id, energy_level, mood, logged_at, sync_status FROM mood_logs;" \
    --out "$PETIO_EVIDENCE_DIR/wellness/db-mood.txt"
  ```
  Timeline renders newest-first (`Mood: Happy` above `Stool Elimination` above `Walk • 30m` above `Meal • 150g Dry`) and each SQLite dump contains 1 persisted row.
- **Delete a timeline entry and verify removal.** Tap `Mood: Happy`, confirm `Delete`, and verify both UI count and SQLite:
  ```bash
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Mood: Happy" --contains
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "Delete Entry"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" tap --text "Delete"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" wait --text "3 logged"
  .agents/skills/verify/scripts/petio-verify ui --env "$PETIO_RUN_DIR/env.sh" screenshot --out "$PETIO_EVIDENCE_DIR/wellness/timeline-after-delete.png"
  .agents/skills/verify/scripts/petio-verify db --env "$PETIO_RUN_DIR/env.sh" query \
    --sql "SELECT COUNT(*) AS remaining_moods FROM mood_logs;" \
    --out "$PETIO_EVIDENCE_DIR/wellness/db-mood-after-delete.txt"
  ```
  `db-mood-after-delete.txt` returns `0` and `timeline-after-delete.png` shows `3 logged`.

## Gotchas

- `HomeScreen` renders a default hardcoded `"Heartworm Chewable Due"` urgent alert card even when no medications exist; do not confuse it for a real medication record.
- Use `portion_value` (not `portion_amount`) on `meal_logs` and `duration_minutes` (not `duration_mins`) on `activity_logs` when querying SQLite.
