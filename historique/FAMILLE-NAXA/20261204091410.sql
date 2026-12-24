CREATE OR REPLACE FUNCTION grillad_private.central_provision(p_event uuid, p_operator uuid, p_user uuid, p_phone text, p_org_name text, p_site_name text, p_plan text)
 RETURNS jsonb
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'pg_catalog'
AS $function$
declare a uuid; pl uuid; amount bigint; o uuid; s uuid; m uuid; sub uuid; old grillad_private.central_operations%rowtype; v jsonb; data jsonb;
begin
 if p_event is null or not exists(select 1 from auth.users where id=p_operator) or p_user is null or p_phone is null or p_phone!~'^\+[1-9][0-9]{7,14}$' or length(coalesce(btrim(p_org_name),'')) not between 2 and 160 or length(coalesce(btrim(p_site_name),'')) not between 2 and 160 then raise exception 'GRILLAD_PROVISION_INPUT' using errcode='22023';end if;
 data:=jsonb_build_object('user',p_user,'phone',p_phone,'org',btrim(p_org_name),'site',btrim(p_site_name),'plan',p_plan);
 perform pg_advisory_xact_lock(hashtextextended('grillad-central:'||p_user::text,0));
 select * into old from grillad_private.central_operations where id=p_event;
 if found then if old.kind<>'owner' or old.operator_id<>p_operator or old.payload<>data then raise exception 'GRILLAD_CENTRAL_REPLAY' using errcode='22023';end if;return old.result;end if;
 -- Keep verified phone identities. Central internal aliases use the same deterministic identity as the commercial login.
 if not exists(
  select 1 from auth.users u
  cross join lateral (select to_jsonb(u) as identity) source
  cross join lateral (select source.identity->'raw_app_meta_data' as claims) metadata
  where u.id=p_user and (
   (ltrim(source.identity->>'phone','+')=ltrim(p_phone,'+') and source.identity->>'phone_confirmed_at' is not null)
   or (
    source.identity->>'email_confirmed_at' is not null
    and coalesce(source.identity->>'is_anonymous','false')='false'
    and metadata.claims->'grillad_internal'='true'::jsonb
    and metadata.claims->>'grillad_username' ~ '^[a-z][a-z0-9_.-]{3,31}$'
    and u.email='grillad-'||left(encode(sha256(convert_to('grillad:internal:'||(metadata.claims->>'grillad_username'),'UTF8')),'hex'),48)||'@accounts.grillad.invalid'
    and metadata.claims->>'control_client_request'=p_event::text
    and metadata.claims->>'grillad_central_phone_hash'=encode(sha256(convert_to('grillad:central:'||p_event::text||':'||p_phone,'UTF8')),'hex')
   )
  )
 ) then raise exception 'GRILLAD_IDENTITY_UNVERIFIED' using errcode='42501';end if;
 select id into a from famille_core.applications where code='grillad' and status in ('planned','active') for update;
 select id,amount_fcfa into pl,amount from famille_core.plans where app_id=a and code=p_plan and status='active' and code in ('grillad_access_month','grillad_access_year','grillad_premium_month','grillad_premium_year');
 if pl is null then raise exception 'GRILLAD_PLAN' using errcode='22023';end if;
 if exists(select 1 from famille_core.memberships where user_id=p_user and app_id=a and status in ('active','invited','suspended')) or exists(select 1 from famille_core.client_app_access where user_id=p_user and app_id=a and status<>'granted') then raise exception 'GRILLAD_EXISTING_ACCOUNT' using errcode='22023';end if;
 update famille_core.applications set status='active' where id=a and status='planned';
 insert into famille_core.organizations(legal_name,organization_type,status,created_by) values(btrim(p_org_name),'retail','active',p_operator) returning id into o;
 insert into famille_core.organization_apps(organization_id,app_id,status,activated_at) values(o,a,'active',now());
 insert into famille_core.locations(organization_id,name) values(o,btrim(p_site_name)) returning id into s;
 insert into grillad_private.enabled_sites(org,site) values(o,s);
 insert into famille_core.memberships(user_id,organization_id,app_id,status,invited_by,joined_at) values(p_user,o,a,'active',p_operator,now()) returning id into m;
 insert into famille_core.role_assignments(membership_id,app_id,organization_id,role_code,granted_by) values(m,a,o,'owner',p_operator);
 insert into famille_core.client_app_access(user_id,app_id,status,granted_by) values(p_user,a,'granted',p_operator) on conflict(user_id,app_id) do nothing;
 insert into famille_private.account_app_access(user_id,app_code,account_kind,organization_id,role_code,granted_by) values(p_user,'grillad','professional',o,'owner',p_operator);
 -- No trial or free activation: the initial workspace is billing-only until payment confirmation.
 insert into famille_core.subscriptions(organization_id,app_id,plan_id,status,ends_at) values(o,a,pl,'expired',now()-interval '1 second') returning id into sub;
 insert into grillad_private.central_requests(id,org,site,actor,kind,details) values(p_event,o,s,p_user,'renewal',jsonb_build_object('plan',p_plan,'amount',amount,'currency','FCFA'));
 v:=jsonb_build_object('org',o,'site',s,'subscription',sub,'request',p_event,'status','billing_only');
 insert into grillad_private.central_operations values(p_event,'owner',p_operator,data,v,now());return v;
end $function$
;
-- Candidate: My NAXA client provisioning, GrillaD pilot. No product writes during installation.

create table naxa_control_private.client_provision_requests(
 id uuid primary key, actor uuid not null references auth.users(id), phone text not null unique,
 organization_name text not null, site_name text not null, plan_code text not null,
 identity_note text not null, state text not null check(state in ('reserved','complete','review')),
 target_user uuid references auth.users(id), result jsonb, created_at timestamptz not null default clock_timestamp()
);
alter table naxa_control_private.client_provision_requests enable row level security;
revoke all on naxa_control_private.client_provision_requests from public,anon,authenticated,service_role;
-- Reserve before the Auth call. No password or token is stored; uncertain requests require review.
create function naxa_control_private.client_grillad_reserve(p_id uuid,p_phone text,p_org text,p_site text,p_plan text,p_note text) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
begin
 if naxa_control_private.operator_role() is distinct from 'administrator' or auth.jwt()->>'aal' is distinct from 'aal2' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_id is null or p_phone is null or p_phone !~ '^[+][1-9][0-9]{7,14}$' or length(coalesce(btrim(p_org),'')) not between 2 and 160 or length(coalesce(btrim(p_site),'')) not between 2 and 160 or length(coalesce(btrim(p_note),'')) not between 15 and 500 or not exists(select 1 from famille_core.plans p join famille_core.applications a on a.id=p.app_id where a.code='grillad' and a.status in ('active','planned') and p.code=p_plan and p.status='active' and p.code in ('grillad_access_month','grillad_access_year','grillad_premium_month','grillad_premium_year')) then raise exception 'CONTROL_INVALID_CLIENT' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended('control-client:'||p_phone,0));
 if exists(select 1 from auth.users u where ltrim(u.phone,'+')=ltrim(p_phone,'+')) then raise exception 'CONTROL_EXISTING_IDENTITY_REVIEW' using errcode='42501';end if;
 insert into naxa_control_private.client_provision_requests(id,actor,phone,organization_name,site_name,plan_code,identity_note,state) values(p_id,auth.uid(),p_phone,btrim(p_org),btrim(p_site),p_plan,btrim(p_note),'reserved');
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(auth.uid(),'client.grillad.reserve',p_id,'Verified identity and customer consent attested by administrator');
 return true;
end $$;
-- Finalize from service runtime only, rechecking live administrator session and target markers.
create function naxa_control_private.client_grillad_finish(p_id uuid,p_actor uuid,p_session uuid,p_user uuid) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $$
declare r naxa_control_private.client_provision_requests%rowtype; result jsonb;
begin
 select * into r from naxa_control_private.client_provision_requests where id=p_id for update;
 if not found or r.actor<>p_actor or r.state<>'reserved' then raise exception 'CONTROL_STALE_REQUEST' using errcode='42501';end if;
 if not naxa_control_private.native_client_admin(p_actor,p_session) then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if not exists(select 1 from auth.users u where u.id=p_user and u.raw_app_meta_data->>'control_client_request'=r.id::text and (
  (ltrim(u.phone,'+')=ltrim(r.phone,'+') and u.phone_confirmed_at is not null)
  or (u.email_confirmed_at is not null and u.phone is null and u.raw_app_meta_data->'grillad_internal'='true'::jsonb
   and u.raw_app_meta_data->>'grillad_username'='gr-'||left(replace(r.id::text,'-',''),20))
 )) or exists(select 1 from naxa_control_private.operators where user_id=p_user) or exists(select 1 from famille_core.memberships where user_id=p_user) or exists(select 1 from famille_core.client_app_access where user_id=p_user) or exists(select 1 from famille_private.account_app_access where user_id=p_user) then raise exception 'CONTROL_IDENTITY_REVIEW' using errcode='42501';end if;
 -- Product-native provisioning, no duplicate subscription or payment fabrication.
 result:=public.grillad_central_provision(r.id,p_actor,p_user,r.phone,r.organization_name,r.site_name,r.plan_code);
 if result->>'status' is distinct from 'billing_only' then raise exception 'CONTROL_NATIVE_RESULT';end if;
 update naxa_control_private.client_provision_requests set state='complete',target_user=p_user,result=client_grillad_finish.result where id=r.id;
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(p_actor,'client.grillad.provision',r.id,'Native GrillaD billing-only account');
 return result;
end $$;
revoke all on function naxa_control_private.client_grillad_reserve(uuid,text,text,text,text,text),naxa_control_private.client_grillad_finish(uuid,uuid,uuid,uuid) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.client_grillad_reserve(uuid,text,text,text,text,text) to authenticated;
grant execute on function naxa_control_private.client_grillad_finish(uuid,uuid,uuid,uuid) to service_role;
create function public.naxa_control_client_grillad_reserve(p_id uuid,p_phone text,p_org text,p_site text,p_plan text,p_note text) returns boolean language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.client_grillad_reserve(p_id,p_phone,p_org,p_site,p_plan,p_note)$$;
create function public.naxa_control_client_grillad_finish(p_id uuid,p_actor uuid,p_session uuid,p_user uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.client_grillad_finish(p_id,p_actor,p_session,p_user)$$;
revoke all on function public.naxa_control_client_grillad_reserve(uuid,text,text,text,text,text),public.naxa_control_client_grillad_finish(uuid,uuid,uuid,uuid) from public,anon,authenticated,service_role;
grant execute on function public.naxa_control_client_grillad_reserve(uuid,text,text,text,text,text) to authenticated;
grant execute on function public.naxa_control_client_grillad_finish(uuid,uuid,uuid,uuid) to service_role;
create function naxa_control_private.client_grillad_status(p_id uuid) returns text
language plpgsql stable security definer set search_path=pg_catalog as $$
begin
 if naxa_control_private.operator_role() is distinct from 'administrator' or auth.jwt()->>'aal' is distinct from 'aal2' then
  raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';
 end if;
 return coalesce((select r.state from naxa_control_private.client_provision_requests r
  where r.id=p_id and r.actor=auth.uid()),'not_found');
end
$$;
create function public.naxa_control_client_grillad_status(p_id uuid) returns text
language sql stable security invoker set search_path=pg_catalog as $$
 select naxa_control_private.client_grillad_status(p_id)
$$;
revoke all on function naxa_control_private.client_grillad_status(uuid),public.naxa_control_client_grillad_status(uuid) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.client_grillad_status(uuid),public.naxa_control_client_grillad_status(uuid) to authenticated;

do $$ begin if not (select relrowsecurity from pg_class where oid='naxa_control_private.client_provision_requests'::regclass) then raise exception 'GRILLAD_RLS'; end if;
if has_table_privilege('authenticated','naxa_control_private.client_provision_requests','SELECT') or has_function_privilege('anon','public.naxa_control_client_grillad_reserve(uuid,text,text,text,text,text)','EXECUTE') or has_function_privilege('authenticated','public.naxa_control_client_grillad_finish(uuid,uuid,uuid,uuid)','EXECUTE') or not has_function_privilege('service_role','public.naxa_control_client_grillad_finish(uuid,uuid,uuid,uuid)','EXECUTE') then raise exception 'GRILLAD_ACL';end if;
if position('grillad_central_phone_hash' in pg_get_functiondef('grillad_private.central_provision(uuid,uuid,uuid,text,text,text,text)'::regprocedure))=0 then raise exception 'GRILLAD_ALIAS';end if;end $$;