create table if not exists public.appearance_profiles (
  user_id uuid primary key references auth.users (id) on delete cascade,
  avatar_frame text null check (avatar_frame is null or length(avatar_frame) <= 80),
  banner text null check (banner is null or length(banner) <= 80),
  nickname_style jsonb null,
  hide_badge boolean not null default false,
  updated_at timestamptz not null default now()
);

create table if not exists public.user_roles (
  user_id uuid not null references auth.users (id) on delete cascade,
  role text not null check (role in ('User', 'Developer', 'Founder', 'Beta')),
  assigned_by uuid null references auth.users (id),
  assigned_at timestamptz not null default now(),
  primary key (user_id, role)
);

alter table public.appearance_profiles enable row level security;
alter table public.user_roles enable row level security;

drop policy if exists "users read their own appearance" on public.appearance_profiles;
create policy "users read their own appearance"
  on public.appearance_profiles for select to authenticated using (auth.uid() = user_id);

drop policy if exists "appearance is publicly readable" on public.appearance_profiles;
create policy "appearance is publicly readable"
  on public.appearance_profiles for select to anon, authenticated using (true);

drop policy if exists "users write their own appearance" on public.appearance_profiles;
create policy "users write their own appearance"
  on public.appearance_profiles for all to authenticated
  using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "users read their own roles" on public.user_roles;
create policy "users read their own roles"
  on public.user_roles for select to authenticated using (auth.uid() = user_id);

drop policy if exists "badges are publicly readable" on public.user_roles;
create policy "badges are publicly readable"
  on public.user_roles for select to anon, authenticated using (true);

create or replace view public.public_profiles
with (security_invoker = true)
as
select
  user_id,
  jsonb_build_object(
    'avatarFrame', avatar_frame,
    'banner', banner,
    'nicknameStyle', nickname_style,
    'hideBadge', hide_badge
  ) as appearance,
  case when hide_badge then '[]'::jsonb
       else coalesce((select jsonb_agg(role order by role) from public.user_roles where user_id = appearance_profiles.user_id), '[]'::jsonb)
  end as badges
from public.appearance_profiles;

grant select on public.public_profiles to anon, authenticated;
grant select on public.appearance_profiles to anon, authenticated;
grant select on public.user_roles to anon, authenticated;
grant select, insert, update, delete on public.appearance_profiles to authenticated;
