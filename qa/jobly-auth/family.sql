-- Isolated fixture only. Does not represent the full hosted schema.
CREATE TABLE public.sec_sites (id uuid primary key default gen_random_uuid(),
 organization_id uuid not null default gen_random_uuid(), name text not null, owner_id uuid not null references auth.users);
ALTER TABLE public.sec_sites ENABLE ROW LEVEL SECURITY;
GRANT SELECT ON public.sec_sites TO authenticated;
GRANT ALL ON public.sec_sites TO service_role;
CREATE POLICY own_site ON public.sec_sites FOR SELECT TO authenticated
 USING ((select auth.uid())=owner_id and ((select auth.jwt())->'app_metadata'->>'client')='vigil');
CREATE FUNCTION public.kiosko_gateway(p_operation text,p_args jsonb,p_actor uuid) RETURNS jsonb LANGUAGE sql STABLE AS $$
 SELECT CASE WHEN p_operation='workspace_context' AND p_actor IS NULL AND auth.uid() IS NOT NULL
 AND auth.jwt()->'app_metadata'->>'client'='kiosko' THEN
 jsonb_build_object('app_code','kiosko','actor',auth.uid(),'app_id','70bf144e-5712-4947-a697-9361c5054121','sites','[]'::jsonb,'billing_orgs','[]'::jsonb)
 ELSE NULL END
$$;
REVOKE ALL ON FUNCTION public.kiosko_gateway(text,jsonb,uuid) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.kiosko_gateway(text,jsonb,uuid) TO authenticated;
NOTIFY pgrst,'reload schema';
