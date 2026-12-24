-- ========================================================
-- 1. USER PROFILES & AUTOMATIC REGISTRATION TRIGGER
-- ========================================================
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null,
  display_name text,
  is_active boolean not null default true,
  deactivated_at timestamptz,
  created_at timestamptz default now()
);

-- Automatically create a profile when a new user signs up
create or replace function public.handle_new_user()
returns trigger as $$
begin
  insert into public.profiles (id, email, display_name)
  values (new.id, new.email, new.raw_user_meta_data->>'display_name')
  on conflict (id) do nothing;
  return new;
end;
$$ language plpgsql security definer;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- ========================================================
-- 2. PET PROFILES
-- ========================================================
create table if not exists public.pets (
  id uuid primary key,
  owner_id uuid not null references public.profiles(id) on delete cascade,
  name text not null,
  species text not null,
  breed text,
  birth_date date,
  gender text check (gender in ('male', 'female', 'unknown')),
  is_neutered boolean default false,
  microchip_id text,
  avatar_url text,
  target_weight numeric(5,2),
  weight_unit text default 'kg' check (weight_unit in ('kg', 'lbs')),
  activity_goal_mins integer default 45,
  daily_meals integer default 2,
  is_active boolean not null default true,
  created_at timestamptz default now()
);

-- ========================================================
-- 3. MEDICAL & PREVENTATIVE TABLES
-- ========================================================
create table if not exists public.weight_logs (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  weight numeric(5,2) not null,
  logged_at timestamptz not null,
  notes text,
  created_at timestamptz default now()
);

create table if not exists public.vaccinations (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  name text not null,
  administered_date date not null,
  next_due_date date,
  clinic_name text,
  document_path text,
  created_at timestamptz default now()
);

create table if not exists public.medications (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  name text not null,
  dosage text not null,
  frequency text not null,
  reminder_times text[] not null,
  start_date date not null,
  end_date date,
  instructions text,
  is_active boolean default true,
  created_at timestamptz default now()
);

create table if not exists public.vet_visits (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  visit_date date not null,
  clinic_name text not null,
  veterinarian text,
  visit_type text not null,
  diagnosis text,
  notes text,
  cost numeric(8,2),
  invoice_path text,
  document_path text,
  created_at timestamptz default now()
);

-- ========================================================
-- 4. DAILY WELLNESS & HABIT TABLES
-- ========================================================
create table if not exists public.meal_logs (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  food_type text not null,
  portion_value numeric(6,2) not null,
  portion_unit text not null,
  appetite text not null check (appetite in ('all', 'half', 'little', 'refused')),
  logged_at timestamptz not null,
  notes text
);

create table if not exists public.activity_logs (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  activity_type text not null,
  duration_minutes integer not null check (duration_minutes > 0),
  logged_at timestamptz not null,
  notes text
);

create table if not exists public.bathroom_logs (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  elimination_type text not null check (elimination_type in ('urine', 'stool', 'both')),
  stool_score text check (stool_score in ('hard', 'normal', 'soft', 'diarrhea')),
  has_abnormality boolean default false,
  logged_at timestamptz not null,
  notes text
);

create table if not exists public.mood_logs (
  id uuid primary key,
  pet_id uuid not null references public.pets(id) on delete cascade,
  energy_level text not null check (energy_level in ('lethargic', 'low', 'normal', 'high')),
  mood text not null check (mood in ('happy', 'calm', 'anxious', 'restless', 'aggressive')),
  logged_at timestamptz not null,
  notes text
);

-- ========================================================
-- 5. ROW-LEVEL SECURITY (RLS) POLICIES
-- ========================================================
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

-- Drop existing policies if re-running
drop policy if exists "Users own their profile" on public.profiles;
create policy "Users own their profile" on public.profiles for all using (auth.uid() = id);

drop policy if exists "Active users own pets" on public.pets;
create policy "Active users own pets" on public.pets for all 
  using (exists (select 1 from public.profiles where profiles.id = auth.uid() and profiles.is_active = true) and auth.uid() = owner_id);

drop policy if exists "Users own weight logs" on public.weight_logs;
create policy "Users own weight logs" on public.weight_logs for all
  using (exists (select 1 from public.pets join public.profiles on profiles.id = pets.owner_id where pets.id = weight_logs.pet_id and pets.owner_id = auth.uid() and profiles.is_active = true));

drop policy if exists "Users own vaccinations" on public.vaccinations;
create policy "Users own vaccinations" on public.vaccinations for all
  using (exists (select 1 from public.pets join public.profiles on profiles.id = pets.owner_id where pets.id = vaccinations.pet_id and pets.owner_id = auth.uid() and profiles.is_active = true));

drop policy if exists "Users own medications" on public.medications;
create policy "Users own medications" on public.medications for all
  using (exists (select 1 from public.pets join public.profiles on profiles.id = pets.owner_id where pets.id = medications.pet_id and pets.owner_id = auth.uid() and profiles.is_active = true));

drop policy if exists "Users own vet visits" on public.vet_visits;
create policy "Users own vet visits" on public.vet_visits for all
  using (exists (select 1 from public.pets join public.profiles on profiles.id = pets.owner_id where pets.id = vet_visits.pet_id and pets.owner_id = auth.uid() and profiles.is_active = true));

drop policy if exists "Users own meal logs" on public.meal_logs;
create policy "Users own meal logs" on public.meal_logs for all
  using (exists (select 1 from public.pets join public.profiles on profiles.id = pets.owner_id where pets.id = meal_logs.pet_id and pets.owner_id = auth.uid() and profiles.is_active = true));

drop policy if exists "Users own activity logs" on public.activity_logs;
create policy "Users own activity logs" on public.activity_logs for all
  using (exists (select 1 from public.pets join public.profiles on profiles.id = pets.owner_id where pets.id = activity_logs.pet_id and pets.owner_id = auth.uid() and profiles.is_active = true));

drop policy if exists "Users own bathroom logs" on public.bathroom_logs;
create policy "Users own bathroom logs" on public.bathroom_logs for all
  using (exists (select 1 from public.pets join public.profiles on profiles.id = pets.owner_id where pets.id = bathroom_logs.pet_id and pets.owner_id = auth.uid() and profiles.is_active = true));

drop policy if exists "Users own mood logs" on public.mood_logs;
create policy "Users own mood logs" on public.mood_logs for all
  using (exists (select 1 from public.pets join public.profiles on profiles.id = pets.owner_id where pets.id = mood_logs.pet_id and pets.owner_id = auth.uid() and profiles.is_active = true));

-- ========================================================
-- 6. STORAGE BUCKETS & POLICIES
-- ========================================================
insert into storage.buckets (id, name, public) 
values ('pet-avatars', 'pet-avatars', true)
on conflict (id) do nothing;

insert into storage.buckets (id, name, public) 
values ('medical-records', 'medical-records', false)
on conflict (id) do nothing;

drop policy if exists "Avatars are public" on storage.objects;
create policy "Avatars are public" on storage.objects for select 
  using (bucket_id = 'pet-avatars');

drop policy if exists "Auth users can upload avatars" on storage.objects;
create policy "Auth users can upload avatars" on storage.objects for insert 
  with check (bucket_id = 'pet-avatars' and auth.role() = 'authenticated');

drop policy if exists "Auth users can access medical records" on storage.objects;
drop policy if exists "Users can read own medical records" on storage.objects;
create policy "Users can read own medical records" on storage.objects for select
  using (
    bucket_id = 'medical-records'
    and owner_id = auth.uid()::text
    and exists (select 1 from public.profiles where id = auth.uid() and is_active = true)
  );

drop policy if exists "Users can upload own medical records" on storage.objects;
create policy "Users can upload own medical records" on storage.objects for insert
  with check (
    bucket_id = 'medical-records'
    and auth.role() = 'authenticated'
    and owner_id = auth.uid()::text
    and exists (select 1 from public.profiles where id = auth.uid() and is_active = true)
  );

drop policy if exists "Users can update own medical records" on storage.objects;
create policy "Users can update own medical records" on storage.objects for update
  using (
    bucket_id = 'medical-records'
    and owner_id = auth.uid()::text
    and exists (select 1 from public.profiles where id = auth.uid() and is_active = true)
  )
  with check (
    bucket_id = 'medical-records'
    and owner_id = auth.uid()::text
    and exists (select 1 from public.profiles where id = auth.uid() and is_active = true)
  );

drop policy if exists "Users can delete own medical records" on storage.objects;
create policy "Users can delete own medical records" on storage.objects for delete
  using (
    bucket_id = 'medical-records'
    and owner_id = auth.uid()::text
    and exists (select 1 from public.profiles where id = auth.uid() and is_active = true)
  );
