do $$ begin
if to_regprocedure('public.naxa_control_integration_inventory()') is not null or to_regclass('naxa_control_private.native_client_requests') is not null then raise exception 'CONTROL_ALREADY_INSTALLED'; end if;
end $$;
-- B0/B4/B7: source inventory, not a product activation or an authorization grant.

create function naxa_control_private.integration_inventory() returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $inventory$
declare ly_record boolean;
begin
 if auth.uid() is null or naxa_control_private.operator_role() is distinct from 'administrator' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if to_regclass('naxa_control_private.loyable_owner_requests') is not null then
  select exists(select 1 from naxa_control_private.loyable_owner_requests r where r.state='complete') into ly_record;
 end if;
 return jsonb_build_object('version',1,'observed_at',now(),'items',coalesce((
 select jsonb_agg(to_jsonb(x) order by x.product) from (
 select a.id as app_id,coalesce(a.code,m.code) as code,coalesce(a.display_name,m.product) as product,coalesce(a.status,'unregistered') as registry_status,
 coalesce((select jsonb_agg(jsonb_build_object('relation',r,'present',to_regclass(r) is not null) order by r) from unnest(m.sources) r),'[]'::jsonb) as native_sources,
 case when a.id is null then null else exists(select 1 from naxa_control_private.kyc_policies p where p.app_id=a.id and p.approved_at is not null and p.retired_at is null) end as kyc_policy_present,
 case when a.id is null then null else exists(select 1 from famille_core.plans p where p.app_id=a.id and p.status='active') end as central_plan_present,
 case when a.id is null then null else exists(select 1 from famille_core.plans p join naxa_control_private.ba_plan_tiers t on t.plan_id=p.id where p.app_id=a.id and p.status='active') end as ba_mapping_present,
 case when a.id is null then null else exists(select 1 from naxa_control_private.crm_portfolio_projection p where p.app_id=a.id and p.source_as_of between now()-interval '24 hours' and now()) end as recent_portfolio_projection,
 case when a.code='loyable' then ly_record else null end as native_provision_record_present
 from famille_core.applications a full join (values
 ('loyable','LOYABLE',array['public.ly_auth_accounts','public.ly_auth_orgs','public.ly_bill_subscription','public.ly_bill_payment']::text[]),
 ('naxa_services','NAXA SERVICES',array['public.ns_organizations','public.ns_accounts','public.ns_subscriptions','public.ns_subscription_intents']),
 ('zipple','ZIPPLE',array['public.zp_organizations','public.zp_subscription_periods','public.zp_subscription_intents']),
 ('grillad','GRILLAD',array['grillad_private.subscription_proofs','grillad_private.subscription_reference_claims']),
 ('bootik','BOOTIK',array[]::text[]),
 ('widemeet','WIDEMEET',array['public.wm_accounts','public.wm_workspaces','public.wm_room_entitlements','public.wm_billing_intents']),
 (null::text,'NAXA+',array[]::text[])
 ) m(code,product,sources) on a.code=m.code
 )x),'[]'::jsonb));
end $inventory$;
create function public.naxa_control_integration_inventory() returns jsonb
language sql stable security invoker set search_path=pg_catalog as $inventory$select naxa_control_private.integration_inventory()$inventory$;
revoke all on function naxa_control_private.integration_inventory(),public.naxa_control_integration_inventory() from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.integration_inventory(),public.naxa_control_integration_inventory() to authenticated;

-- Control-side reservation for the two native provisioning calls with separate transaction boundaries.

create table naxa_control_private.native_client_requests (
  id uuid primary key,
  app_code text not null check (app_code in ('bootik','zipple')),
  actor uuid not null references auth.users(id),
  auth_session uuid not null,
  state text not null default 'reserved' check (state in ('reserved','complete')),
  native_user uuid references auth.users(id),
  native_organization uuid,
  created_at timestamptz not null default clock_timestamp()
);
alter table naxa_control_private.native_client_requests enable row level security;
revoke all on naxa_control_private.native_client_requests from public, anon, authenticated, service_role;

create function naxa_control_private.native_client_admin(p_actor uuid,p_session uuid)
returns boolean language sql stable security definer set search_path=pg_catalog as $$
  select exists (
    select 1
    from naxa_control_private.operators o
    join auth.users u on u.id=o.user_id
    join auth.sessions s on s.user_id=u.id
    left join naxa_control_private.password_lifecycle w on w.user_id=o.user_id
    where o.user_id=p_actor and o.active and o.role_code='administrator'
      and s.id=p_session and s.aal::text='aal2'
      and (s.not_after is null or s.not_after>now())
      and (o.sessions_valid_after is null or s.created_at>o.sessions_valid_after)
      and u.raw_app_meta_data->>'app_code'='naxa-control'
      and (w.state='ready' or (w.user_id is null and u.raw_app_meta_data->>'control_password_managed' is distinct from 'true'))
  )
$$;

create function naxa_control_private.native_client_reserve(p_id uuid,p_app text,p_actor uuid,p_session uuid)
returns boolean language plpgsql security definer set search_path=pg_catalog as $$
begin
  if not naxa_control_private.native_client_admin(p_actor,p_session) then
    raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';
  end if;
  insert into naxa_control_private.native_client_requests(id,app_code,actor,auth_session)
  values(p_id,p_app,p_actor,p_session) on conflict(id) do nothing;
  if not found then return false; end if;
  insert into naxa_control_private.action_log(actor,action_code,target,reason)
  values(p_actor,'client.'||p_app||'.reserve',p_id,'Identity and consent confirmed by administrator');
  return true;
end
$$;

create function naxa_control_private.native_client_finish(p_id uuid,p_app text,p_actor uuid,p_session uuid,p_user uuid,p_org uuid)
returns boolean language plpgsql security definer set search_path=pg_catalog as $$
begin
  if not naxa_control_private.native_client_admin(p_actor,p_session) or p_org is null then
    raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';
  end if;
  if not exists(
    select 1 from auth.users u where u.id=p_user and u.email_confirmed_at is not null
      and not u.is_anonymous and u.raw_app_meta_data->>'app_code'=p_app
      and case p_app
        when 'zipple' then u.raw_app_meta_data->>'zipple_provision_request'
        when 'bootik' then u.raw_app_meta_data->>'bootik_provision_request'
      end=p_id::text
  ) then raise exception 'CONTROL_NATIVE_IDENTITY_MISMATCH' using errcode='42501'; end if;
  update naxa_control_private.native_client_requests
    set state='complete',native_user=p_user,native_organization=p_org
    where id=p_id and app_code=p_app and actor=p_actor and auth_session=p_session and state='reserved';
  if not found then return false; end if;
  insert into naxa_control_private.action_log(actor,action_code,target,reason)
  values(p_actor,'client.'||p_app||'.provision',p_id,'Native linkage acknowledged');
  return true;
end
$$;

create function naxa_control_private.native_client_status(p_id uuid,p_app text,p_actor uuid,p_session uuid)
returns text language plpgsql security definer set search_path=pg_catalog as $$
begin
  if not naxa_control_private.native_client_admin(p_actor,p_session) then
    raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';
  end if;
  return coalesce((select r.state from naxa_control_private.native_client_requests r
    where r.id=p_id and r.app_code=p_app and r.actor=p_actor),'not_found');
end
$$;

create function public.naxa_control_native_client_reserve(p_id uuid,p_app text,p_actor uuid,p_session uuid)
returns boolean language sql security invoker set search_path=pg_catalog as $$
  select naxa_control_private.native_client_reserve(p_id,p_app,p_actor,p_session)
$$;
create function public.naxa_control_native_client_finish(p_id uuid,p_app text,p_actor uuid,p_session uuid,p_user uuid,p_org uuid)
returns boolean language sql security invoker set search_path=pg_catalog as $$
  select naxa_control_private.native_client_finish(p_id,p_app,p_actor,p_session,p_user,p_org)
$$;
create function public.naxa_control_native_client_status(p_id uuid,p_app text,p_actor uuid,p_session uuid)
returns text language sql security invoker set search_path=pg_catalog as $$
  select naxa_control_private.native_client_status(p_id,p_app,p_actor,p_session)
$$;

revoke all on function naxa_control_private.native_client_reserve(uuid,text,uuid,uuid),
  naxa_control_private.native_client_finish(uuid,text,uuid,uuid,uuid,uuid),
  naxa_control_private.native_client_status(uuid,text,uuid,uuid) from public,anon,authenticated,service_role;
grant usage on schema naxa_control_private to service_role;
grant execute on function naxa_control_private.native_client_reserve(uuid,text,uuid,uuid),
  naxa_control_private.native_client_finish(uuid,text,uuid,uuid,uuid,uuid),
  naxa_control_private.native_client_status(uuid,text,uuid,uuid) to service_role;

revoke all on function naxa_control_private.native_client_admin(uuid,uuid) from public,anon,authenticated,service_role;
revoke all on function public.naxa_control_native_client_reserve(uuid,text,uuid,uuid),
  public.naxa_control_native_client_finish(uuid,text,uuid,uuid,uuid,uuid),
  public.naxa_control_native_client_status(uuid,text,uuid,uuid) from public,anon,authenticated,service_role;
grant execute on function public.naxa_control_native_client_reserve(uuid,text,uuid,uuid),
  public.naxa_control_native_client_finish(uuid,text,uuid,uuid,uuid,uuid),
  public.naxa_control_native_client_status(uuid,text,uuid,uuid) to service_role;

do $$ begin
if not has_function_privilege('authenticated','public.naxa_control_integration_inventory()','EXECUTE') or has_function_privilege('anon','public.naxa_control_integration_inventory()','EXECUTE') then raise exception 'INVENTORY_ACL'; end if;
if not (select relrowsecurity from pg_class where oid='naxa_control_private.native_client_requests'::regclass) or has_table_privilege('authenticated','naxa_control_private.native_client_requests','SELECT') or has_table_privilege('anon','naxa_control_private.native_client_requests','SELECT') then raise exception 'NATIVE_RLS';end if;
if exists(select 1 from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname like 'naxa_control_native_client_%' and (p.prosecdef or has_function_privilege('anon',p.oid,'EXECUTE') or has_function_privilege('authenticated',p.oid,'EXECUTE') or not has_function_privilege('service_role',p.oid,'EXECUTE'))) then raise exception 'NATIVE_ACL';end if;
begin perform public.naxa_control_integration_inventory(); raise exception 'INVENTORY_NOAUTH_ALLOWED'; exception when insufficient_privilege then null; end;
end $$;