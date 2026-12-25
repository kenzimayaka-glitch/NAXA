-- Test-only contracts. No production migrations or external infrastructure.
create table public.grillad_grants_fixture (
  uid uuid primary key references auth.users, org uuid not null, site uuid not null,
  role text not null check(role in ('owner','seller'))
);
alter table public.grillad_grants_fixture enable row level security;
grant select on public.grillad_grants_fixture to authenticated;
grant all on public.grillad_grants_fixture to service_role;
create policy own_grant on public.grillad_grants_fixture for select to authenticated using (uid=(select auth.uid()));

-- The rate limiter and installation policies are deliberately not qualified here.
create function public.grillad_auth_begin(p_hash text,p_recovery boolean) returns boolean
language sql stable as $$ select length(p_hash)=64 and not p_recovery $$;
create function public.grillad_auth_finish(p_hash text,p_user uuid,p_session uuid,p_installation uuid,p_platform text)
returns boolean language sql stable security definer set search_path='' as $$
  select length(p_hash)=64 and p_installation is not null and p_platform='web'
    and exists (select 1 from auth.sessions where id=p_session and user_id=p_user)
$$;
revoke all on function public.grillad_auth_begin(text,boolean), public.grillad_auth_finish(text,uuid,uuid,uuid,text) from public, anon, authenticated;
grant execute on function public.grillad_auth_begin(text,boolean), public.grillad_auth_finish(text,uuid,uuid,uuid,text) to service_role;

create function public.grillad_workspace() returns setof public.grillad_grants_fixture language sql stable as $$
  select * from public.grillad_grants_fixture
$$;
create function public.grillad_renewal_workspace() returns setof public.grillad_grants_fixture language sql stable as $$
  select * from public.grillad_grants_fixture where false
$$;
-- Report actual role to the production gateway, which enforces the owner-only policy.
create function public.grillad_employee_delegation_authority(p_org uuid,p_site uuid) returns jsonb language sql stable as $$
  select jsonb_build_object('actor',uid,'org',org,'sites',jsonb_build_array(site),'role',role,'active',true,'plan','grillad_access_month')
  from public.grillad_grants_fixture where org=p_org and site=p_site
$$;
revoke all on function public.grillad_workspace(),public.grillad_renewal_workspace(),public.grillad_employee_delegation_authority(uuid,uuid) from public,anon;
grant execute on function public.grillad_workspace(),public.grillad_renewal_workspace(),public.grillad_employee_delegation_authority(uuid,uuid) to authenticated;
notify pgrst,'reload schema';
