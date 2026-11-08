# Petio UI Overhaul Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Overhaul Petio's user interface to a modern minimalist Apple Health/Fitness aesthetic with custom design tokens, adaptive fitness rings, a 7-day timeline calendar, 1-tap quick logging, multi-pet management, and complete repository data wiring.

**Architecture:** Custom Compose Multiplatform `PetioTheme` providing light and OLED dark semantic color palettes. Concentric Canvas fitness rings calculating species-aware daily completion. Zero-pet first-run onboarding screen. Reusable components for calendar strip, timeline nodes, and medical cards connecting to SQLDelight and Supabase via ViewModels and Kotlin Coroutine Flows.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform 1.10+, Material 3, SQLDelight 2.0.2, Supabase-kt 3.1.1, Coroutines & Flow.

**Spec:** `docs/superpowers/specs/2026-11-08-petio-ui-overhaul-design.md`

## Global Constraints
- Target platforms: Android and iOS (Compose Multiplatform).
- Must run cleanly with `./gradlew :sharedLogic:testAndroidHostTest :sharedUI:testAndroidHostTest` and `./gradlew :androidApp:assembleDebug`.
- Zero third-party UI library bloat; all custom visualizations (rings, calendar strip, charts) implemented using native Compose Canvas and Foundation.
- Preserves offline-first SQLDelight persistence and Supabase sync.

## Review Focus
1. Pets with 0 active medications must adapt Ring 3 to a Daily Wellness/Hydration check without throwing division-by-zero or showing an empty ring.
2. Logging for a past date selected on the 7-day strip must record `logged_at` with that selected day's date rather than today's timestamp.
3. Multi-pet logging must generate distinct UUID v4 records for each selected pet.
4. Switching active pet in `PetSwitcherBottomSheet` must immediately re-query and update all rings, timeline events, and medical records.
5. First-run zero-pet onboarding must automatically transition to the dashboard once the first pet is saved.

---

### Task 1: Design System Tokens & Theming (`PetioTheme`)

**Files:**
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/theme/PetioColors.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/theme/PetioTypography.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/theme/PetioTheme.kt`
- Test: `sharedUI/src/commonTest/kotlin/dev/thomascheng/petio/petio/ui/theme/PetioThemeTest.kt`

**Interfaces:**
- Produces: `PetioTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)`, `PetioTheme.colors`, `PetioColors` with semantic tokens (`background`, `surface`, `cardBorder`, `activityGreen`, `nutritionAmber`, `careBlue`, `wellnessPurple`, `alertRed`, `textPrimary`, `textSecondary`).

- [ ] **Step 1: Write failing test verifying theme tokens and light/dark color definitions**
- [ ] **Step 2: Run test to verify it fails**
  Run: `./gradlew :sharedUI:testAndroidHostTest`
- [ ] **Step 3: Implement `PetioColors`, `PetioTypography`, and `PetioTheme`**
- [ ] **Step 4: Run test to verify it passes**
  Run: `./gradlew :sharedUI:testAndroidHostTest`
- [ ] **Step 5: Commit**
  ```bash
  git add sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/theme/ sharedUI/src/commonTest/kotlin/dev/thomascheng/petio/petio/ui/theme/
  git commit -m "feat(ui): add Apple-style PetioTheme design system tokens"
  ```

---

### Task 2: Adaptive Concentric Fitness Rings (`PetioFitnessRings`)

**Files:**
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/PetioFitnessRings.kt`
- Test: `sharedUI/src/commonTest/kotlin/dev/thomascheng/petio/petio/ui/components/PetioFitnessRingsTest.kt`

**Interfaces:**
- Consumes: `PetioTheme.colors`
- Produces: `PetioFitnessRings(activityProgress: Float, nutritionProgress: Float, careProgress: Float, modifier: Modifier = Modifier)`

- [ ] **Step 1: Write failing test verifying progress clamping and calculation logic**
- [ ] **Step 2: Run test to verify it fails**
  Run: `./gradlew :sharedUI:testAndroidHostTest`
- [ ] **Step 3: Implement `PetioFitnessRings` with Canvas sweep angles, glowing stroke caps, and center percentage summary**
- [ ] **Step 4: Run test to verify it passes**
  Run: `./gradlew :sharedUI:testAndroidHostTest`
- [ ] **Step 5: Commit**
  ```bash
  git add sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/PetioFitnessRings.kt sharedUI/src/commonTest/kotlin/dev/thomascheng/petio/petio/ui/components/PetioFitnessRingsTest.kt
  git commit -m "feat(ui): implement adaptive concentric fitness rings canvas component"
  ```

---

### Task 3: 7-Day Calendar Strip & High-Priority Alert Banner

**Files:**
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/PetioCalendarStrip.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/PetioNeedsAttentionCard.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/PetioQuickActionRow.kt`

**Interfaces:**
- Consumes: `PetioTheme`
- Produces:
  - `PetioCalendarStrip(selectedDate: String, onDateSelected: (String) -> Unit)`
  - `PetioNeedsAttentionCard(title: String, subtitle: String, actionLabel: String, onAction: () -> Unit)`
  - `PetioQuickActionRow(onMealClick: () -> Unit, onWalkClick: () -> Unit, onBathroomClick: () -> Unit, onMoodClick: () -> Unit)`

- [ ] **Step 1: Implement `PetioCalendarStrip` with horizontal day pills and ring badges**
- [ ] **Step 2: Implement `PetioNeedsAttentionCard` for medical alerts**
- [ ] **Step 3: Implement `PetioQuickActionRow` with 4 pill buttons**
- [ ] **Step 4: Verify compilation with `./gradlew :sharedUI:compileKotlinAndroidMain`**
- [ ] **Step 5: Commit**
  ```bash
  git add sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/
  git commit -m "feat(ui): add 7-day calendar strip, medical alert banner, and quick action row"
  ```

---

### Task 4: Timeline Item & Edit/Delete Dialog

**Files:**
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/PetioTimelineItem.kt`
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/HomeScreen.kt`

**Interfaces:**
- Produces: `PetioTimelineItem(icon: String, title: String, time: String, notes: String?, tags: List<String>, onEditClick: () -> Unit, onDeleteClick: () -> Unit)`

- [ ] **Step 1: Implement `PetioTimelineItem` with connected vertical indicator line and Apple-style card styling**
- [ ] **Step 2: Update `HomeScreen.kt` to assemble `PetioCalendarStrip`, `PetioNeedsAttentionCard`, `PetioFitnessRings`, category filter chips, and daily timeline**
- [ ] **Step 3: Verify tests and compilation**
  Run: `./gradlew :sharedUI:testAndroidHostTest`
- [ ] **Step 4: Commit**
  ```bash
  git add sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/PetioTimelineItem.kt sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/HomeScreen.kt
  git commit -m "feat(ui): implement daily timeline feed and connect to HomeScreen"
  ```

---

### Task 5: Pet Switcher Bottom Sheet & Zero-Pet Onboarding

**Files:**
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/PetSwitcherBottomSheet.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/OnboardingScreen.kt`
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/PetioTopBar.kt`

**Interfaces:**
- Produces:
  - `PetSwitcherBottomSheet(pets: List<Pet>, activePetId: String, onSelectPet: (Pet) -> Unit, onEditPet: (Pet) -> Unit, onAddNewPet: () -> Unit, onDismiss: () -> Unit)`
  - `OnboardingScreen(onAddFirstPet: () -> Unit)`
  - `PetioTopBar` with offline status pill and unified active pet controller pill (no external `+ Pet` button).

- [ ] **Step 1: Implement `PetSwitcherBottomSheet` listing all pets with species badges, quick "✏️ Edit" shortcut, and "+ Add Pet" action**
- [ ] **Step 2: Implement `OnboardingScreen` with welcoming graphics and call-to-action button**
- [ ] **Step 3: Update `PetioTopBar` with unified pet controller pill and offline cloud indicator**
- [ ] **Step 4: Verify compilation**
  Run: `./gradlew :sharedUI:compileAndroidMain`
- [ ] **Step 5: Commit**
  ```bash
  git add sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/
  git commit -m "feat(ui): add pet switcher bottom sheet and first-run onboarding screen"
  ```

---

### Task 6: Add Pet Screen (`AddPetScreen`) & Avatar Selector

**Files:**
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/AddPetScreen.kt`
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/navigation/PetioNavGraph.kt`

**Interfaces:**
- Produces: `AddPetScreen(onPetSaved: (Pet) -> Unit, onCancel: () -> Unit)`
- Inputs: Name, Species chips (`Dog`, `Cat`, `Rabbit`, `Bird`, `Other`), Breed, Target Weight, Unit (`kg`/`lbs`), Daily Walk Goal, Feeding Frequency, Avatar emoji selector (`🐕`, `🐩`, `🐈`, `🐈‍⬛`, `🐇`, `🦜`, `🐾`).

- [ ] **Step 1: Implement `AddPetScreen` form with validation and species-aware defaults**
- [ ] **Step 2: Add avatar selector supporting 7 illustrated icons**
- [ ] **Step 3: Connect navigation route `Screen.AddPet`**
- [ ] **Step 4: Verify test suite and compilation**
  Run: `./gradlew :sharedUI:testAndroidHostTest`
- [ ] **Step 5: Commit**
  ```bash
  git add sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/AddPetScreen.kt sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/navigation/PetioNavGraph.kt
  git commit -m "feat(ui): create AddPetScreen with species chips and avatar selector"
  ```

---

### Task 7: 1-Tap Quick Repeat & Multi-Pet Logging Bottom Sheets

**Files:**
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/LogMealBottomSheet.kt`
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/LogActivityBottomSheet.kt`
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/LogBathroomBottomSheet.kt`
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/LogMoodBottomSheet.kt`

**Interfaces:**
- Adds:
  - Top `⚡ Quick Log (Same as Last Time)` 1-tap repeat button.
  - Multi-pet selector chips `[✓ Max] [✓ Luna]`.
  - Contextual past-day banner when logging for a selected past date.

- [ ] **Step 1: Enhance `LogMealBottomSheet` with quick repeat and multi-pet selection**
- [ ] **Step 2: Enhance `LogActivityBottomSheet` with quick repeat (e.g. 30m Walk)**
- [ ] **Step 3: Enhance `LogBathroomBottomSheet` and `LogMoodBottomSheet`**
- [ ] **Step 4: Verify compilation**
  Run: `./gradlew :sharedUI:compileKotlinAndroidMain`
- [ ] **Step 5: Commit**
  ```bash
  git add sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/
  git commit -m "feat(ui): add 1-tap quick repeat and multi-pet chips to logging sheets"
  ```

---

### Task 8: Medical Screen Upgrades, Vet Visit History & Document Attachments

**Files:**
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/VetVisitCard.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/LogVetVisitBottomSheet.kt`
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/WeightTrendCanvasChart.kt`
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/MedicalScreen.kt`

**Interfaces:**
- Produces:
  - `VetVisitCard(visit: VetVisit, onViewDocument: (String) -> Unit)`
  - `LogVetVisitBottomSheet(onDismiss: () -> Unit, onSaveVisit: (date: String, clinic: String, doctor: String?, type: String, diagnosis: String?, notes: String?, cost: Double?, invoicePath: String?, documentPath: String?, alsoVaccines: List<String>) -> Unit)`
  - `MedicalScreen` with segmented filter pills (`[All]`, `[Visits]`, `[Vaccines]`, `[Meds]`), annual vet spend summary, and document attachments with insurance share trigger.

- [ ] **Step 1: Implement `VetVisitCard` with clinic, doctor, visit type chips, cost badge, and document link**
- [ ] **Step 2: Implement `LogVetVisitBottomSheet` with type chips, cost, document attachment, and vaccine auto-linker**
- [ ] **Step 3: Update `WeightTrendCanvasChart` with timeframe filters and low-data card**
- [ ] **Step 4: Update `MedicalScreen` with top segmented controls, annual vet spend card, and vet visit history**
- [ ] **Step 5: Verify tests and compilation**
  Run: `./gradlew :sharedUI:testAndroidHostTest`
- [ ] **Step 6: Commit**
  ```bash
  git add sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/ sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/ sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/MedicalScreen.kt
  git commit -m "feat(ui): add VetVisitCard, LogVetVisitBottomSheet, and segmented medical history"
  ```

---

### Task 9: Full Data Wiring in `App.kt` & End-to-End Verification

**Files:**
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/App.kt`

**Interfaces:**
- Consumes: All repositories (`PetRepository`, `MealRepository`, `ActivityRepository`, `BathroomRepository`, `MoodRepository`, `WeightRepository`, `VaccinationRepository`).
- Wires:
  - Active pet loading & switching.
  - Zero-pet state -> `OnboardingScreen`.
  - Logging sheet submissions -> repository writes to SQLite & Supabase.
  - Timeline feed and fitness rings reactivity.

- [ ] **Step 1: Wrap `App.kt` in `PetioTheme`**
- [ ] **Step 2: Wire real repository queries and state into `App.kt`**
- [ ] **Step 3: Verify all test suites pass**
  Run: `./gradlew :sharedLogic:testAndroidHostTest :sharedUI:testAndroidHostTest`
- [ ] **Step 4: Verify Android Debug APK builds successfully**
  Run: `./gradlew :androidApp:assembleDebug`
- [ ] **Step 5: Verify iOS compilation**
  Run: `./gradlew :sharedLogic:compileKotlinIosSimulatorArm64`
- [ ] **Step 6: Commit**
  ```bash
  git add sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/App.kt
  git commit -m "feat: complete end-to-end wiring of Petio UI overhaul"
  ```
