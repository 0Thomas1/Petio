# Petio UI Overhaul Design Specification

**Date:** 2026-11-08  
**Scope:** Full Application UI & Design System Overhaul (Compose Multiplatform)  
**Target Aesthetic:** Modern Minimalist (Apple Health & Fitness Style)  

---

## 1. Design System Tokens & Theming (`PetioTheme`)

### 1.1 Color Palette
- **Canvas / Background:**
  - Light: `#F2F2F7` (Apple System Grouped Background)
  - OLED Dark: `#000000` (Pure Black)
- **Surfaces / Cards:**
  - Light: `#FFFFFF` with 1dp border `#E5E5EA`
  - Dark: `#1C1C1E` with 1dp border `#2C2C2E`
- **Text & Hierarchy:**
  - Primary: `#1C1C1E` (Light) / `#FFFFFF` (Dark)
  - Secondary / Caption: `#8E8E93` (Light) / `#98989D` (Dark)
  - Dividers: `#C6C6C8` (Light) / `#38383A` (Dark)
- **Semantic Accent Tokens:**
  - 🟢 **Activity / Exercise:** Emerald Green (`#30D158`)
  - 🟠 **Nutrition / Meals:** Warm Amber (`#FF9F0A`)
  - 🔵 **Care / Medications:** iOS Sky Blue (`#0A84FF`)
  - 🟣 **Wellness / Mood:** Soft Violet (`#BF5AF2`)
  - 🔴 **Alert / Danger:** Crimson Red (`#FF453A`)

### 1.2 Shapes & Elevation
- Cards: Continuous 16dp rounded corners (`RoundedCornerShape(16.dp)`), minimal 0-2dp elevation, subtle border stroke.
- Bottom Sheets: 24dp top corner radius (`RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)`).
- Action Buttons & Chips: 28dp pill shape (`RoundedCornerShape(28.dp)` or `CircleShape`).

---

## 2. Navigation & Shell

### 2.1 Top App Bar (`PetioTopBar`)
- **Unified Pet Selection Pill:** Clean, single controller pill displaying active pet emoji/avatar + pet name + chevron indicator (e.g., `[🐶 Max ▾]`).
  - No redundant standalone `+ Pet` button on the top right.
  - If 0 pets exist, automatically renders as an inviting `[➕ Add Your Pet]` pill.
- **Offline / Sync Status:** Subtle cloud indicator displaying *"Offline • Saved locally"* when disconnected, animating to green checkmark when synced.
- **Add / Switch Action:** Tapping the pet pill slides up `PetSwitcherBottomSheet`.

### 2.2 Pet Switcher Bottom Sheet (`PetSwitcherBottomSheet`)
- Lists all registered pets with photo/avatar, species, breed, and current active status indicator.
- **Quick Edit Shortcut:** `✏️ Edit` button on each pet row to quickly modify weights, daily goals, or avatar without navigating to the Profile tab.
- Prominent `➕ Add New Pet` button navigating to `AddPetScreen`.

### 2.3 Bottom Navigation (`PetioBottomBar`)
- 3 Tabs with subtle haptic/visual feedback:
  1. 🐾 **Wellness** (`Screen.Home`)
  2. 🩺 **Medical** (`Screen.Medical`)
  3. 👤 **Profile** (`Screen.Profile`)

---

## 3. Home Screen (Daily Wellness Dashboard)

### 3.1 7-Day Calendar Strip (`PetioCalendarStrip`)
- Compact horizontal row showing the current 7-day window.
- Displays day abbreviations (M, T, W, T, F, S, S) and day numbers.
- Mini concentric rings indicate daily completion status.
- Tapping a past date switches the timeline to that day and shows a banner: *"Logging for <Date>"*.

### 3.2 High-Priority Alert Banner (`PetioNeedsAttentionCard`)
- Appears conditionally above the timeline when:
  - An active medication is due within 2 hours.
  - A vaccination or vet checkup is due within 7 days.
- Includes a 1-tap `[Mark as Taken]` button.

### 3.3 Adaptive Concentric Fitness Rings (`PetioFitnessRings`)
- Custom Compose Canvas rendering 3 concentric rings:
  1. Outer Ring: **Activity / Play** (minutes logged vs daily goal, e.g. 45 min dog walk, 15 min cat play).
  2. Middle Ring: **Nutrition** (meals logged vs daily feeding target, e.g. 2/2).
  3. Inner Ring: **Care Routine** (medications taken vs due today; if no active meds, daily hydration/wellness check).
- Interactive readout in the center showing percentage completed.

### 3.4 Quick-Action Pill Row (`PetioQuickActionRow`)
- 4 prominent pill buttons: `[🍲 Meal]`, `[🦮 Walk]`, `[💩 Bathroom]`, `[😊 Mood]`.

### 3.5 Category Filter & Daily Timeline
- Filter chips: `[All]`, `[Meals]`, `[Activity]`, `[Meds]`, `[Potty]`.
- Reverse-chronological feed with rich card formatting:
  - Time badge (e.g. `08:30 AM`).
  - Action icon with colored background.
  - Primary details (e.g. `Breakfast • 200g Kibble`).
  - Secondary tags (e.g. `Ate all`, `Normal stool`, `High energy`).
  - Tapping any card opens an edit/delete dialog.

---

## 4. Logging Bottom Sheets

### 4.1 1-Tap Quick Repeat
- Prominent top card: `⚡ Quick Log (Same as Last Time)` pre-populated with the previous log's portion/duration.
- Tapping it saves the entry in under 2 seconds.

### 4.2 Multi-Pet Shared Logging
- Pet selector row (`[✓ Max] [✓ Luna]`) allowing owners of multiple pets to log shared walks or feeding sessions to multiple pets simultaneously.

### 4.3 Detailed Accordion
- Expandable fields for custom grams/duration, appetite rating, Bristol stool consistency, and notes.

---

## 5. Pet Management & Onboarding

### 5.1 Zero-Pet First Run Onboarding
- Automatically displayed when the database has 0 active pets.
- Welcoming splash card: *"Welcome to Petio! Let's meet your pet."* with an instant "Get Started" button opening `AddPetScreen`.

### 5.2 Add Pet / Edit Pet Form (`AddPetScreen`)
- Avatar selection: Camera/photo picker (uploading to Supabase `pet-avatars` bucket) OR one of 7 illustrated animal avatars (`🐕`, `🐩`, `🐈`, `🐈‍⬛`, `🐇`, `🦜`, `🐾`).
- Required inputs: Name, Species chips (`Dog`, `Cat`, `Rabbit`, `Bird`, `Other`), Breed.
- Health targets: Target Weight & Unit toggle (`kg` / `lbs`).
- Daily goals: Activity Target Minutes (pre-filled with species default) and Feeding Frequency (meals/day).
- Client UUID generated deterministically on save; immediately persisted to SQLite and synced to Supabase.

---

## 6. Medical Suite, Vet Visits & Document Attachments

### 6.1 Top Segmented Filter Control
- Apple Health-style segmented filter pills at the top of the Medical screen:
  `[ All ]` `[ 🩺 Vet Visits ]` `[ 💉 Vaccines ]` `[ 💊 Medications ]`
- Allows pet parents to jump straight into their full Vet Visit history or isolate records with 1 tap.

### 6.2 Annual Vet Spend Summary
- Calculates total vet expenditure for the current calendar year from all recorded `vet_visits.cost` (e.g. `2026 Vet Spend: $420.00`).

### 6.3 Canvas Weight Chart (`WeightTrendCanvasChart`)
- Timeframe filter pills: `1M`, `6M`, `1Y`, `All`.
- Smooth Bezier line connecting weigh-in data points.
- Dashed horizontal line indicating the target weight.
- Milestone low-data card for pets with fewer than 3 weight entries.

### 6.4 Vet Visit History & Checkups
- Cards displaying:
  - Visit Date & Clinic Name (e.g. `Oct 14, 2026 • Downtown Animal Hospital`).
  - Veterinarian (e.g. `Dr. Sarah Jenkins`).
  - Visit Type Chip (`Routine Checkup`, `Vaccination`, `Sick/Urgent`, `Dental`, `Surgery`).
  - Diagnosis & Care Notes.
  - Cost Pill (e.g. `$145.00`).
  - Document Attachment Badge (`[📄 View Invoice / Lab Report]`).
- Quick `[+ Log Vet Visit]` floating or header action.
- Form includes a `[💉 Vaccines administered today]` auto-linker to simultaneously log vaccinations and vet visit in 1 tap without duplicate data entry.

### 6.5 Offline Document Attachments & In-App Viewer
- Invoices, lab reports, and vaccination certificates support photos (JPEG/PNG) and PDFs.
- Cached locally in device storage first for 100% offline reliability in clinic basements, background synced to Supabase private storage bucket `medical-records`.
- Tapping any document badge opens an in-app viewer with an instant `[📤 Send to Insurance / Share]` native system Share Sheet action.

### 6.6 Medications & Vaccinations Cards
- Medications: Dosage, frequency, countdown timer, and 1-tap "Taken" toggle.
- Vaccinations: Expiry warning tags (`Up to date` in green, `Due in X days` in amber/red).
- Document attachments: `[📄 View Certificate]` linking to Supabase storage.

### 6.7 Comprehensive Vet Summary (`VetSummaryScreen`)
- Compiled 5-part report: Pet bio & microchip, weight trend & target, active medications, vaccination status, and 14-day habit averages.
- Native system Share Sheet export (plain text, formatted PDF, or clipboard).
