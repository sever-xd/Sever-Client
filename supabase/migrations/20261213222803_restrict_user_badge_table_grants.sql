-- PostgREST table grants included non-RLS privileges (including TRUNCATE).
-- Keep badge assignments read-only for signed-in clients and inaccessible to
-- anonymous clients; the trusted backend retains its service_role access.
REVOKE ALL ON TABLE public.user_badges FROM anon, authenticated;
GRANT SELECT ON TABLE public.user_badges TO authenticated;
