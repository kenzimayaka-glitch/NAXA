-- Runner fixture only. Never applied to either historical project.
CREATE TABLE public.profiles(id uuid PRIMARY KEY REFERENCES auth.users, username text UNIQUE, actif boolean, role text, pharmacie_id uuid, first_name text, last_name text, phone text, date_of_birth date, age_verified boolean, consent_accepted_at timestamptz);
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
GRANT ALL ON public.profiles TO service_role;
GRANT SELECT ON public.profiles TO authenticated;
CREATE POLICY own_profile ON public.profiles FOR SELECT TO authenticated USING (id=auth.uid());
CREATE FUNCTION public.naxa_business_function() RETURNS text LANGUAGE sql STABLE AS $$ SELECT role FROM public.profiles WHERE id=auth.uid() $$;
CREATE FUNCTION public.naxa_select_active_role(p_role_code text,p_pharmacie_id uuid,p_partner_id uuid) RETURNS bool LANGUAGE plpgsql AS $$
BEGIN
IF auth.uid() IS NULL OR p_role_code <> 'client' OR public.naxa_business_function() IS DISTINCT FROM 'client' THEN RAISE EXCEPTION 'unavailable'; END IF;
RETURN true;
END $$;
-- The limiter contract is simulated. This test does not qualify rate limiting.
CREATE FUNCTION public.naxa_rate_limit_v1(p_scope text,p_key_hash text,p_action text,p_limit int,p_window_seconds int,p_base_block_seconds int,p_max_block_seconds int) RETURNS TABLE(allowed bool,retry_after int,failures int) LANGUAGE sql AS $$ SELECT true,0,0 $$;
NOTIFY pgrst,'reload schema';