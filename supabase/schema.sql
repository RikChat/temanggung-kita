-- Temanggung Kita — skema Supabase (PostgreSQL) + Row Level Security
-- Jalankan di Supabase SQL Editor saat project Supabase tersedia.
-- Auth: Supabase Auth (OTP email / email+password). profiles.id = auth.users.id.

create extension if not exists pgcrypto;

create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null,
  email text,
  favorite_districts text[] not null default '{}',
  reputation int not null default 0,
  role text not null default 'warga' check (role in ('warga','moderator','admin')),
  suspended boolean not null default false,
  created_at timestamptz not null default now()
);

create table public.posts (
  id uuid primary key default gen_random_uuid(),
  author_id uuid not null references public.profiles(id) on delete cascade,
  title text not null check (char_length(title) between 3 and 160),
  body text not null default '',
  category text not null check (category in ('Kejadian','Info Warga','Tanya Jawab','Kehilangan/Temuan','Komunitas/Budaya','Fasilitas')),
  district text not null,
  status text not null default 'Aktif' check (status in ('Aktif','Butuh Konfirmasi','Selesai/Sudah Beres','Terverifikasi')),
  -- Pin perkiraan tingkat kecamatan (privacy mask), bukan alamat rumah eksak.
  lat double precision, lng double precision,
  photo_paths text[] not null default '{}', -- path di bucket Storage "post-photos" (maks 3, cek di aplikasi/Edge Function)
  tags text[] not null default '{}',
  pinned boolean not null default false,
  moderation text not null default 'pending' check (moderation in ('pending','approved','rejected','hidden')),
  report_count int not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index posts_feed_idx on public.posts (moderation, district, category, created_at desc);
create index posts_fts_idx on public.posts using gin (to_tsvector('simple', title || ' ' || body || ' ' || district));

create table public.post_confirmations (
  post_id uuid not null references public.posts(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  kind text not null check (kind in ('still','done')),
  created_at timestamptz not null default now(),
  primary key (post_id, user_id) -- unik per pengguna
);

create table public.comments (
  id uuid primary key default gen_random_uuid(),
  post_id uuid not null references public.posts(id) on delete cascade,
  parent_id uuid references public.comments(id) on delete cascade,
  author_id uuid not null references public.profiles(id) on delete cascade,
  body text not null check (char_length(body) between 1 and 1000),
  level int not null default 0 check (level between 0 and 2), -- maks 3 level
  upvotes int not null default 0,
  created_at timestamptz not null default now()
);
create index comments_post_idx on public.comments (post_id, created_at);

create table public.reports (
  id uuid primary key default gen_random_uuid(),
  post_id uuid not null references public.posts(id) on delete cascade,
  reporter_id uuid not null references public.profiles(id) on delete cascade,
  reason text not null check (reason in ('Hoaks/Misinformasi','SARA/Provokasi','Spam/Iklan','Doxxing/Privasi','Konten Sensitif/Korban')),
  created_at timestamptz not null default now(),
  unique (post_id, reporter_id)
);

create table public.facilities (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  type text not null check (type in ('Tempat Ibadah','Air Minum Gratis','Toilet Aksesibel','Ruang Laktasi','Rest Area','Posko')),
  district text not null,
  address_hint text not null default '',
  open_hours text not null default '',
  accessibility_tags text[] not null default '{}',
  lat double precision, lng double precision,
  verified_count int not null default 0,
  created_by uuid references public.profiles(id) on delete set null,
  created_at timestamptz not null default now()
);

create table public.facility_verifications (
  facility_id uuid not null references public.facilities(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  still_valid boolean not null,
  created_at timestamptz not null default now(),
  primary key (facility_id, user_id)
);

create table public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  title text not null, body text not null default '',
  kind text not null default 'info',
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);
create index notifications_user_idx on public.notifications (user_id, created_at desc);

-- Auto-hide postingan pada >= 3 laporan unik
create or replace function public.on_report_insert() returns trigger language plpgsql security definer as $$
begin
  update public.posts
     set report_count = report_count + 1,
         moderation = case when report_count + 1 >= 3 then 'hidden' else moderation end,
         updated_at = now()
   where id = new.post_id;
  return new;
end $$;
create trigger reports_after_insert after insert on public.reports
  for each row execute function public.on_report_insert();

create or replace function public.is_moderator() returns boolean language sql stable security definer as $$
  select exists (select 1 from public.profiles where id = auth.uid() and role in ('moderator','admin') and not suspended);
$$;

alter table public.profiles enable row level security;
alter table public.posts enable row level security;
alter table public.post_confirmations enable row level security;
alter table public.comments enable row level security;
alter table public.reports enable row level security;
alter table public.facilities enable row level security;
alter table public.facility_verifications enable row level security;
alter table public.notifications enable row level security;

-- profiles: baca publik terbatas, ubah hanya milik sendiri
create policy profiles_read on public.profiles for select using (true);
create policy profiles_insert_own on public.profiles for insert with check (id = auth.uid());
create policy profiles_update_own on public.profiles for update using (id = auth.uid() or public.is_moderator());

-- posts: publik hanya approved; penulis lihat miliknya; moderator semua
create policy posts_read on public.posts for select
  using (moderation = 'approved' or author_id = auth.uid() or public.is_moderator());
create policy posts_insert_own on public.posts for insert
  with check (author_id = auth.uid()
    and not exists (select 1 from public.profiles p where p.id = auth.uid() and p.suspended));
create policy posts_update_own_or_mod on public.posts for update
  using (author_id = auth.uid() or public.is_moderator());
create policy posts_delete_own_or_mod on public.posts for delete
  using (author_id = auth.uid() or public.is_moderator());

create policy confirmations_read on public.post_confirmations for select using (true);
create policy confirmations_write_own on public.post_confirmations for all
  using (user_id = auth.uid()) with check (user_id = auth.uid());

create policy comments_read on public.comments for select using (true);
create policy comments_insert_own on public.comments for insert with check (author_id = auth.uid());
create policy comments_update_own_or_mod on public.comments for update
  using (author_id = auth.uid() or public.is_moderator());
create policy comments_delete_own_or_mod on public.comments for delete
  using (author_id = auth.uid() or public.is_moderator());

create policy reports_insert_own on public.reports for insert with check (reporter_id = auth.uid());
create policy reports_read_mod on public.reports for select using (public.is_moderator() or reporter_id = auth.uid());

create policy facilities_read on public.facilities for select using (true);
create policy facilities_insert_auth on public.facilities for insert with check (auth.uid() is not null);
create policy facilities_update_mod on public.facilities for update using (public.is_moderator());

create policy facility_verifications_read on public.facility_verifications for select using (true);
create policy facility_verifications_write_own on public.facility_verifications for all
  using (user_id = auth.uid()) with check (user_id = auth.uid());

create policy notifications_own on public.notifications for all
  using (user_id = auth.uid()) with check (user_id = auth.uid());

-- Realtime: aktifkan publication untuk feed & notifikasi
alter publication supabase_realtime add table public.posts, public.comments, public.notifications;

-- Storage: buat bucket "post-photos" (public read, authenticated write, maks 3 foto/postingan
-- ditegakkan di aplikasi + Edge Function validasi). FCM: Edge Function kirim push per topik
-- kecamatan/kategori memakai service-role key di server, jangan pernah di aplikasi.
