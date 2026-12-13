-- Limit default grants to the operations used by the public profile and owner API.
revoke all on public.user_roles, public.public_profiles, public.appearance_profiles
    from public, anon, authenticated;
grant select(user_id, role) on public.user_roles to anon, authenticated;
grant select on public.public_profiles, public.appearance_profiles to anon, authenticated;
grant insert, update, delete on public.appearance_profiles to authenticated;

alter table public.appearance_profiles
  add constraint sever_nickname_size check (octet_length(nickname_style::text) <= 2048);
