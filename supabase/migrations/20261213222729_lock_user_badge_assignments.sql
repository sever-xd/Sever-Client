-- Badge assignments represent Sever-verified roles and must be managed by the
-- trusted backend. Users can hide their badge through appearance_profiles;
-- they must not create, change, or delete their own assignment rows.
DROP POLICY IF EXISTS ubadges_insert_own ON public.user_badges;
DROP POLICY IF EXISTS ubadges_update_own ON public.user_badges;
DROP POLICY IF EXISTS ubadges_delete_own ON public.user_badges;
