# Petio: System Architecture & Design Specification

**Date:** 2026-11-08
**Status:** Approved

## 1. System Overview & Technology Stack

Petio is a cross-platform pet care mobile application targeting iOS and Android, designed to help pet owners track preventative health records and daily wellness habits.

* **Frontend Client (`sharedUI`):** Kotlin Multiplatform (Compose Multiplatform).
  * Navigation: `androidx.navigation:navigation-compose` (Type-safe Compose Multiplatform routing).
  * State Management: `androidx.lifecycle:lifecycle-viewmodel-compose` + Coroutines `StateFlow`.
* **Domain & Data Layer (`sharedLogic`):**
  * Local Cache: **SQLDelight** with native SQLite platform drivers (`AndroidSqliteDriver`, `NativeSqliteDriver`).
  * Cloud Networking: **`supabase-kt`** (Auth, PostgREST, Storage).
  * Primary Keys: **Client-generated v4 UUIDs** (`com.benasher44:uuid`) for immediate local identity and offline upserts.
* **Backend & Cloud:** **Direct Supabase (Serverless)**.
  * PostgreSQL database with Row-Level Security (RLS) on all tables.
  * Supabase Auth (Email/Password baseline, Apple & Google OAuth-ready).
  * Supabase Storage: Public bucket (`pet-avatars`) + Private bucket (`medical-records` with 1-hr signed URLs).
* **Reminders & Alarms:**
  * Zero third-party cloud push dependency.
  * 100% on-device scheduling: Android `AlarmManager` (with `RECEIVE_BOOT_COMPLETED` receiver) and iOS `UNUserNotificationCenter`.
  * **Rolling 7-day schedule window** to prevent exceeding Apple's 64-notification limit.

---

## 2. PostgreSQL Schema & Row-Level Security (RLS)

All tables strictly enforce row-level security: a user can only read and write rows tied to their `user_id`.

```sql
-- 1. Profiles & Account State (with Soft Deactivation / Recovery)
create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null,
  display_name text,
  is_active boolean not null default true,
  deactivated_at timestamptz,
  created_at timestamptz default now()
);

-- 2. Pets
create table public.pets (
  id uuid primary key, -- Client-generated UUID v4
  owner_id uuid not null references public.profiles(id) on delete cascade,
  name text not null,
  species text not null, -- 'dog', 'cat', etc.
  breed text,
  birth_date date,
  gender text check (gender in ('male', 'female', 'unknown')),
  is_neutered boolean default false,
  microchip_id text,
  avatar_url text, -- Points to public bucket
  target_weight numeric(5,2),
  weight_unit text default 'kg' check (weight_unit in ('kg', 'lbs')),
  is_active boolean not null default true,
  created_at timestamptz default now()
);

-- 3. Weight Tracking
create table public.weight_logs (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  weight numeric(5,2) not null,
  logged_at timestamptz not null, -- UTC timestamp
  notes text,
  created_at timestamptz default now()
);

-- 4. Vaccinations
create table public.vaccinations (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  name text not null,
  administered_date date not null,
  next_due_date date,
  clinic_name text,
  document_path text, -- Path in private bucket 'medical-records'
  created_at timestamptz default now()
);

-- 5. Medications & Schedules
create table public.medications (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  name text not null,
  dosage text not null,
  frequency text not null, -- 'daily', 'twice_daily', 'weekly', etc.
  reminder_times text[] not null, -- Wall-clock strings, e.g. ['08:00', '20:00']
  start_date date not null,
  end_date date,
  instructions text,
  is_active boolean default true,
  created_at timestamptz default now()
);

-- 6. Vet Visits
create table public.vet_visits (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  visit_date date not null,
  clinic_name text not null,
  veterinarian text,
  visit_type text not null, -- 'routine', 'emergency', 'surgery', etc.
  diagnosis text,
  notes text,
  cost numeric(8,2),
  invoice_path text, -- Path in private bucket 'medical-records'
  created_at timestamptz default now()
);

-- 7. Discrete Typed Daily Logs (No loose JSONB)
create table public.meal_logs (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  food_type text not null, -- 'dry', 'wet', 'raw', 'treat'
  portion_value numeric(6,2) not null,
  portion_unit text not null, -- 'grams', 'cups', 'ounces'
  appetite text not null check (appetite in ('all', 'half', 'little', 'refused')),
  logged_at timestamptz not null, -- UTC
  notes text
);

create table public.activity_logs (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  activity_type text not null, -- 'walk', 'run', 'play', 'training'
  duration_minutes integer not null check (duration_minutes > 0),
  logged_at timestamptz not null, -- UTC
  notes text
);

create table public.bathroom_logs (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  elimination_type text not null check (elimination_type in ('urine', 'stool', 'both')),
  stool_score text check (stool_score in ('hard', 'normal', 'soft', 'diarrhea')),
  has_abnormality boolean default false,
  logged_at timestamptz not null, -- UTC
  notes text
);

create table public.mood_logs (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  energy_level text not null check (energy_level in ('lethargic', 'low', 'normal', 'high')),
  mood text not null check (mood in ('happy', 'calm', 'anxious', 'restless', 'aggressive')),
  logged_at timestamptz not null, -- UTC
  notes text
);

-- Enable RLS
alter table public.profiles enable row level security;
alter table public.pets enable row level security;
alter table public.weight_logs enable row level security;
alter table public.vaccinations enable row level security;
alter table public.medications enable row level security;
alter table public.vet_visits enable row level security;
alter table public.meal_logs enable row level security;
alter table public.activity_logs enable row level security;
alter table public.bathroom_logs enable row level security;
alter table public.mood_logs enable row level security;

-- Policies (Only active profiles can read/write data)
create policy "Active users own profile" on public.profiles for all 
  using (auth.uid() = id);

create policy "Active users own pets" on public.pets for all 
  using (exists (select 1 from public.profiles where profiles.id = auth.uid() and profiles.is_active = true) and auth.uid() = owner_id);

create policy "Active users own pet subdata" on public.weight_logs for all 
  using (exists (select 1 from public.pets where pets.id = weight_logs.pet_id and pets.owner_id = auth.uid()));

create policy "Active users own vaccinations" on public.vaccinations for all 
  using (exists (select 1 from public.pets where pets.id = vaccinations.pet_id and pets.owner_id = auth.uid()));

create policy "Active users own medications" on public.medications for all 
  using (exists (select 1 from public.pets where pets.id = medications.pet_id and pets.owner_id = auth.uid()));

create policy "Active users own vet visits" on public.vet_visits for all 
  using (exists (select 1 from public.pets where pets.id = vet_visits.pet_id and pets.owner_id = auth.uid()));

create policy "Active users own meal logs" on public.meal_logs for all 
  using (exists (select 1 from public.pets where pets.id = meal_logs.pet_id and pets.owner_id = auth.uid()));

create policy "Active users own activity logs" on public.activity_logs for all 
  using (exists (select 1 from public.pets where pets.id = activity_logs.pet_id and pets.owner_id = auth.uid()));

create policy "Active users own bathroom logs" on public.bathroom_logs for all 
  using (exists (select 1 from public.pets where pets.id = bathroom_logs.pet_id and pets.owner_id = auth.uid()));

create policy "Active users own mood logs" on public.mood_logs for all 
  using (exists (select 1 from public.pets where pets.id = mood_logs.pet_id and pets.owner_id = auth.uid()));
```

---

## 3. Client Architecture & Data Flow

### Repository Pattern with Optimistic Caching
1. **User Action:** UI invokes `viewModel.logMeal(...)`.
2. **Local Write:** `sharedLogic` generates UUID v4, inserts record into SQLDelight local SQLite DB with `sync_status = PENDING`.
3. **UI Update:** Local SQLDelight `asFlow().mapToList()` immediately emits the updated list to the Compose screen.
4. **Remote Upsert:** Coroutine launches a background network call via `supabase-kt`:
   * If online: sends upsert to Supabase PostgREST. On HTTP 200/201, marks `sync_status = SYNCED` in SQLite.
   * If offline or fails: row remains `PENDING`. Connectivity listener triggers batch flush when internet is restored.

### Local Notification Bridge (`sharedLogic` -> Platform)
```kotlin
interface ReminderScheduler {
    fun scheduleReminder(id: String, title: String, message: String, triggerTimestamp: Long)
    fun cancelReminder(id: String)
}
```
* **Android:** `AlarmManager` with `setExactAndAllowWhileIdle()` and a `BootReceiver` for `BOOT_COMPLETED`.
* **iOS:** `UNUserNotificationCenter` with `UNCalendarNotificationTrigger` or `UNTimeIntervalNotificationTrigger`, maintaining a rolling 7-day window.

### Storage Buckets & Policies
* `pet-avatars` (Public): Avatar images resized to max 1280px and WebP/JPEG compressed (<800KB).
* `medical-records` (Private): Vaccine certificates and vet invoices, accessed via 1-hour signed URLs.
