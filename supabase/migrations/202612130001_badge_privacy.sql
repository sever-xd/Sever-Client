-- Apply the visibility preference even to direct PostgREST table reads.
-- The separate owner policy still permits users to see their own roles.
drop policy if exists "badges are publicly readable" on public.user_roles;
drop policy if exists "visible badges" on public.user_roles;
create policy "visible badges" on public.user_roles
for select to anon, authenticated using (
    exists (
        select 1 from public.appearance_profiles p
        where p.user_id = user_roles.user_id and not p.hide_badge
    )
);
revoke select on public.user_roles from anon, authenticated;
grant select(user_id, role) on public.user_roles to anon, authenticated;
