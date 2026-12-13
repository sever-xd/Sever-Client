-- Assignments are internal verification records. Clients receive only the
-- public_profiles projection, which filters hidden badges.
DROP POLICY IF EXISTS ubadges_select ON public.user_badges;
REVOKE ALL ON TABLE public.user_badges FROM anon, authenticated;
