-- GRILLAD baseline, pinned 728f877311133a7ae96f66ebcbb30a8ddca19dd9. No account or business data provisioning.
do $guard$ begin
if exists(select 1 from pg_namespace where nspname in ('famille_core','famille_private','grillad_private')) then raise exception 'GRILLAD_BASELINE_SCHEMA_ALREADY_EXISTS';end if;
if exists(select 1 from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname like 'grillad\_%' escape '\') then raise exception 'GRILLAD_RPC_ALREADY_EXISTS';end if;
end $guard$;

-- source supabase/drafts/0001_famille_core_proposed.sql blob 644ea1147af242bf27e13ec95161f3c400b470b4
-- DRAFT ONLY: Famille NAXA shared schema proposal.
-- NOT APPLIED. NOT EXECUTABLE / NOT APPROVED FOR MIGRATION.
-- Do not execute before cross-tenant constraints, grants, RLS policies, tests,
-- app-by-app domain mapping, Auth lifecycle, and security review are complete.
-- This draft intentionally has no grants and no policies: RLS is enabled as default-deny.
-- Missing invariants currently include membership/app consistency, role/location/org consistency,
-- subscription/plan app consistency, session selection, invitation lifecycle and domain-specific sync.
-- Supabase Replay security findings are documented in docs/architecture-360/PROMPT_0_2_SCHEMA_DONNEES_COMMUN.md.
-- This file has never been applied to Replay or Production.
-- PostgreSQL 17 / Supabase.

create schema if not exists famille_core;
comment on schema famille_core is 'Famille NAXA shared core; keep unexposed until grants and RLS are reviewed.';

create table if not exists famille_core.applications (
 id uuid primary key default gen_random_uuid(),
 code text not null unique check (code in ('kiosko','bootik','zipple','naxa_services','cotiz','loyable','naxa_hotel','campus237','naxa_security','grillad')),
 display_name text not null,
 status text not null default 'planned' check (status in ('planned','active','paused','retired')),
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
insert into famille_core.applications(code,display_name) values
 ('kiosko','Kiosko'),('bootik','Bootik'),('zipple','Zipple'),('naxa_services','NAXA Services'),('cotiz','CotiZ'),
 ('loyable','Loyable'),('naxa_hotel','NAXA Hotel'),('campus237','Campus237'),('naxa_security','NAXA Security'),('grillad','GrillaD')
on conflict (code) do nothing;

create table if not exists famille_core.identities (
 user_id uuid primary key references auth.users(id) on delete restrict,
 display_name text, phone_e164 text,
 locale text not null default 'fr' check(locale in ('fr','en')),
 status text not null default 'active' check(status in ('active','suspended','closed')),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now(), deleted_at timestamptz
);
create table if not exists famille_core.organizations (
 id uuid primary key default gen_random_uuid(), legal_name text not null, organization_type text not null,
 country_code char(2) not null default 'CM',
 status text not null default 'pending' check(status in ('pending','active','suspended','closed')),
 created_by uuid references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(), updated_at timestamptz not null default now(), deleted_at timestamptz
);
create table if not exists famille_core.organization_apps (
 organization_id uuid not null references famille_core.organizations(id) on delete restrict,
 app_id uuid not null references famille_core.applications(id) on delete restrict,
 status text not null default 'pending' check(status in ('pending','active','suspended','closed')),
 activated_at timestamptz, created_at timestamptz not null default now(),
 primary key(organization_id,app_id)
);
create table if not exists famille_core.locations (
 id uuid primary key default gen_random_uuid(),
 organization_id uuid not null references famille_core.organizations(id) on delete restrict,
 code text, name text not null, address text, city text,
 latitude numeric(9,6), longitude numeric(9,6),
 timezone text not null default 'Africa/Douala',
 status text not null default 'active' check(status in ('active','inactive','closed')),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now(), deleted_at timestamptz,
 unique(organization_id,code),
 unique(id,organization_id)
);
create table if not exists famille_core.memberships (
 id uuid primary key default gen_random_uuid(),
 user_id uuid not null references auth.users(id) on delete restrict,
 organization_id uuid not null references famille_core.organizations(id) on delete restrict,
 app_id uuid not null references famille_core.applications(id) on delete restrict,
 status text not null default 'invited' check(status in ('invited','active','suspended','revoked')),
 invited_by uuid references auth.users(id) on delete restrict,
 joined_at timestamptz, created_at timestamptz not null default now(), updated_at timestamptz not null default now(),
 unique(user_id,organization_id,app_id),
 unique(id,app_id,organization_id)
);
create table if not exists famille_core.role_catalog (
 app_id uuid not null references famille_core.applications(id) on delete restrict,
 role_code text not null, display_name text not null,
 scope_type text not null check(scope_type in ('platform','organization','location','self')),
 is_system boolean not null default true, created_at timestamptz not null default now(),
 primary key(app_id,role_code)
);
create table if not exists famille_core.role_assignments (
 id uuid primary key default gen_random_uuid(),
 membership_id uuid not null,
 app_id uuid not null references famille_core.applications(id) on delete restrict,
 organization_id uuid not null,
 role_code text not null, location_id uuid,
 status text not null default 'active' check(status in ('active','suspended','revoked','expired')),
 granted_by uuid references auth.users(id) on delete restrict, granted_at timestamptz not null default now(),
 starts_at timestamptz not null default now(), expires_at timestamptz,
 revoked_by uuid references auth.users(id) on delete restrict, revoked_at timestamptz,
 foreign key(membership_id,app_id,organization_id) references famille_core.memberships(id,app_id,organization_id) on delete restrict,
 foreign key(app_id,role_code) references famille_core.role_catalog(app_id,role_code) on delete restrict,
 foreign key(location_id,organization_id) references famille_core.locations(id,organization_id) on delete restrict,
 check(expires_at is null or expires_at > starts_at)
);
create table if not exists famille_core.client_app_access (
 user_id uuid not null references auth.users(id) on delete restrict,
 app_id uuid not null references famille_core.applications(id) on delete restrict,
 status text not null default 'granted' check(status in ('pending','granted','suspended','revoked')),
 granted_by uuid references auth.users(id) on delete restrict, granted_at timestamptz not null default now(),
 revoked_at timestamptz, primary key(user_id,app_id)
);
create table if not exists famille_core.devices (
 id uuid primary key default gen_random_uuid(), user_id uuid not null references auth.users(id) on delete restrict,
 device_public_id text not null, platform text not null check(platform in ('android','web')),
 device_label text, public_key_fingerprint text,
 status text not null default 'active' check(status in ('active','revoked','lost')),
 last_seen_at timestamptz, created_at timestamptz not null default now(), revoked_at timestamptz,
 unique(user_id,device_public_id)
);
create table if not exists famille_core.app_installations (
 id uuid primary key default gen_random_uuid(), device_id uuid not null references famille_core.devices(id) on delete restrict,
 app_id uuid not null references famille_core.applications(id) on delete restrict,
 installation_id text not null, app_version text not null, push_token text, signing_certificate_sha256 text,
 status text not null default 'active' check(status in ('active','outdated','revoked')),
 installed_at timestamptz not null default now(), last_seen_at timestamptz,
 unique(device_id,app_id,installation_id)
);
create table if not exists famille_core.plans (
 id uuid primary key default gen_random_uuid(), app_id uuid not null references famille_core.applications(id) on delete restrict,
 code text not null, name text not null, amount_fcfa bigint not null check(amount_fcfa>=0),
 billing_period text not null check(billing_period in ('monthly','quarterly','yearly','one_time')),
 status text not null default 'active' check(status in ('active','inactive')),
 created_at timestamptz not null default now(), unique(app_id,code), unique(id,app_id)
);
create table if not exists famille_core.subscriptions (
 id uuid primary key default gen_random_uuid(), organization_id uuid not null,
 app_id uuid not null,
 plan_id uuid not null,
 status text not null default 'pending' check(status in ('pending','active','past_due','suspended','cancelled','expired')),
 starts_at timestamptz, ends_at timestamptz,
 created_at timestamptz not null default now(), updated_at timestamptz not null default now(),
 foreign key(organization_id,app_id) references famille_core.organization_apps(organization_id,app_id) on delete restrict,
 foreign key(plan_id,app_id) references famille_core.plans(id,app_id) on delete restrict
);
create table if not exists famille_core.payment_intents (
 id uuid primary key default gen_random_uuid(),
 subscription_id uuid not null references famille_core.subscriptions(id) on delete restrict,
 expected_amount_fcfa bigint not null check(expected_amount_fcfa>0),
 currency text not null default 'FCFA' check(currency='FCFA'),
 channel text not null,
 status text not null default 'pending' check(status in ('pending','submitted','matched','rejected','expired','cancelled')),
 created_at timestamptz not null default now(), expires_at timestamptz
);
create table if not exists famille_core.payment_matches (
 id uuid primary key default gen_random_uuid(),
 payment_intent_id uuid not null references famille_core.payment_intents(id) on delete restrict,
 provider text not null, transaction_reference text not null,
 amount_fcfa bigint not null check(amount_fcfa>0), occurred_at timestamptz,
 verified_by uuid references auth.users(id) on delete restrict, verified_at timestamptz,
 status text not null default 'pending' check(status in ('pending','confirmed','rejected')),
 created_at timestamptz not null default now(), unique(provider,transaction_reference)
);
create table if not exists famille_core.notifications (
 id uuid primary key default gen_random_uuid(), user_id uuid not null references auth.users(id) on delete restrict,
 app_id uuid not null references famille_core.applications(id) on delete restrict,
 event_code text not null, title_key text not null, body_key text not null,
 payload jsonb not null default '{}'::jsonb, read_at timestamptz, created_at timestamptz not null default now()
);
create table if not exists famille_core.notification_preferences (
 user_id uuid not null references auth.users(id) on delete restrict,
 app_id uuid not null references famille_core.applications(id) on delete restrict,
 channel text not null check(channel in ('in_app','push','email')),
 enabled boolean not null default true, updated_at timestamptz not null default now(),
 primary key(user_id,app_id,channel)
);
create table if not exists famille_core.audit_events (
 id bigint generated always as identity primary key,
 app_id uuid references famille_core.applications(id) on delete restrict,
 organization_id uuid references famille_core.organizations(id) on delete restrict,
 location_id uuid references famille_core.locations(id) on delete restrict,
 actor_id uuid references auth.users(id) on delete restrict,
 action_code text not null, entity_type text not null, entity_id text, correlation_id uuid,
 metadata jsonb not null default '{}'::jsonb, occurred_at timestamptz not null default now()
);
create table if not exists famille_core.app_versions (
 id uuid primary key default gen_random_uuid(), app_id uuid not null references famille_core.applications(id) on delete restrict,
 platform text not null check(platform in ('android','web')), version text not null, minimum_supported_version text,
 release_channel text not null default 'stable' check(release_channel in ('stable','beta','internal')),
 released_at timestamptz, unique(app_id,platform,version,release_channel)
);
create table if not exists famille_core.payment_parser_rules (
 id uuid primary key default gen_random_uuid(), app_id uuid not null references famille_core.applications(id) on delete restrict,
 provider text not null, version integer not null check(version>0), rules jsonb not null,
 status text not null default 'draft' check(status in ('draft','active','retired')),
 created_at timestamptz not null default now(), unique(app_id,provider,version)
);
comment on table famille_core.payment_parser_rules is 'Parser metadata only; never store raw SMS, PIN or OTP content.';
create table if not exists famille_core.support_tickets (
 id uuid primary key default gen_random_uuid(), user_id uuid not null references auth.users(id) on delete restrict,
 app_id uuid not null references famille_core.applications(id) on delete restrict,
 organization_id uuid references famille_core.organizations(id) on delete restrict,
 subject text not null, description text not null,
 status text not null default 'open' check(status in ('open','in_progress','waiting_user','resolved','closed')),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now(), deleted_at timestamptz
);
create table if not exists famille_core.sync_receipts (
 id uuid primary key default gen_random_uuid(), app_id uuid not null references famille_core.applications(id) on delete restrict,
 device_id uuid not null references famille_core.devices(id) on delete restrict,
 operation_id uuid not null, aggregate_type text not null, aggregate_id text not null,
 result_code text not null, server_version bigint, received_at timestamptz not null default now(),
 unique(app_id,device_id,operation_id)
);

create index if not exists idx_famille_memberships_user_app on famille_core.memberships(user_id,app_id,status);
create index if not exists idx_famille_memberships_org_app on famille_core.memberships(organization_id,app_id,status);
create index if not exists idx_famille_locations_org on famille_core.locations(organization_id,status);
create index if not exists idx_famille_roles_membership_status on famille_core.role_assignments(membership_id,status);
create index if not exists idx_famille_roles_org_location on famille_core.role_assignments(organization_id,location_id);
create index if not exists idx_famille_subscriptions_plan_app on famille_core.subscriptions(plan_id,app_id);
create index if not exists idx_famille_installations_app_status on famille_core.app_installations(app_id,status);
create index if not exists idx_famille_subscriptions_org_app on famille_core.subscriptions(organization_id,app_id,status);
create index if not exists idx_famille_audit_scope_time on famille_core.audit_events(app_id,organization_id,occurred_at desc);
create index if not exists idx_famille_notifications_user_app_time on famille_core.notifications(user_id,app_id,created_at desc);
create index if not exists idx_famille_sync_receipts_device_time on famille_core.sync_receipts(device_id,received_at desc);

-- DEFAULT-DENY ONLY: this is not a deployable security configuration.
-- RLS enabled; no grants and no policies in this draft. Do not expose this schema via Data API.
-- Before migration, add table-specific policies and explicit least-privilege grants,
-- then test anon/authenticated/service actors and cross-app/org/location denial paths.
do $$
declare r record;
begin
 for r in select tablename from pg_tables where schemaname='famille_core'
 loop execute format('alter table famille_core.%I enable row level security',r.tablename);
 end loop;
end $$;


-- source supabase/migrations/0002_famille_core_rls.sql blob bd4a63bfba53393a3bef8d3b67e4600f5663204c
-- Prompt 0.3 candidate migration after 0001; NOT APPLIED to Supabase.

alter table famille_core.role_catalog add column if not exists can_read_transaction_details boolean not null default false, add column if not exists can_write_transactions boolean not null default false, add column if not exists can_read_financial_aggregates boolean not null default false, add column if not exists can_manage_billing boolean not null default false, add column if not exists is_platform_admin boolean not null default false, add column if not exists is_commercial boolean not null default false, add column if not exists is_partner boolean not null default false;
alter table famille_core.subscriptions add column if not exists grace_until timestamptz;
comment on column famille_core.subscriptions.grace_until is 'Approved grace cutoff; set only by trusted billing workflow; NULL means no grace.';
insert into famille_core.role_catalog(app_id,role_code,display_name,scope_type,is_system,can_read_transaction_details,can_write_transactions,can_read_financial_aggregates,can_manage_billing,is_platform_admin,is_commercial,is_partner)
select a.id,r.c,r.n,r.s,true,r.rd,r.wr,r.ag,r.bl,r.ad,r.co,r.pa from famille_core.applications a cross join (values
('owner','Propriétaire / compte mère','organization',true,true,true,true,false,false,false),
('manager','Gérant / point de vente','location',true,true,false,false,false,false,false),
('platform_admin','Administrateur plateforme','platform',false,false,true,false,true,false,false),
('commercial','Commercial','organization',false,false,false,false,false,true,false),
('partner','Partenaire','organization',false,false,false,false,false,false,true)
) r(c,n,s,rd,wr,ag,bl,ad,co,pa) on conflict(app_id,role_code) do nothing;
create or replace function famille_core.is_admin() returns boolean language sql stable security definer set search_path=pg_catalog,famille_core,auth as $$
select exists(select 1 from famille_core.memberships m join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code where m.user_id=auth.uid() and m.status='active' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) and rc.is_platform_admin);
$$;
create or replace function famille_core.outlet_ids() returns setof uuid language sql stable security definer set search_path=pg_catalog,famille_core,auth as $$
select distinct l.id from famille_core.locations l join famille_core.memberships m on m.organization_id=l.organization_id and m.user_id=auth.uid() and m.status='active' join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code where l.status='active' and ((rc.scope_type='organization' and ra.location_id is null) or (rc.scope_type='location' and ra.location_id=l.id));
$$;
create or replace function famille_core.has_organization_access(p_org uuid) returns boolean language sql stable security definer set search_path=pg_catalog,famille_core,auth as $$
select exists(select 1 from famille_core.memberships m join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code where m.user_id=auth.uid() and m.organization_id=p_org and m.status='active' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) and ((rc.scope_type='organization' and ra.location_id is null) or (rc.scope_type='location' and ra.location_id is not null)));
$$;
create or replace function famille_core.subscription_allows_workspace(p_org uuid,p_app uuid) returns boolean language sql stable security definer set search_path=pg_catalog,famille_core as $$
select exists(select 1 from famille_core.subscriptions s where s.organization_id=p_org and s.app_id=p_app and ((s.status='active' and (s.starts_at is null or s.starts_at<=now()) and (s.ends_at is null or s.ends_at>=now())) or (s.status='past_due' and s.grace_until is not null and s.grace_until>=now())));
$$;
create or replace function famille_core.can_access_outlet(p_org uuid,p_app uuid,p_loc uuid) returns boolean language sql stable security definer set search_path=pg_catalog,famille_core,auth as $$
select exists(select 1 from famille_core.locations l join famille_core.memberships m on m.organization_id=l.organization_id and m.app_id=p_app and m.user_id=auth.uid() and m.status='active' join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code join famille_core.organization_apps oa on oa.organization_id=m.organization_id and oa.app_id=m.app_id and oa.status='active' where l.id=p_loc and l.organization_id=p_org and l.status='active' and ((rc.scope_type='organization' and ra.location_id is null) or (rc.scope_type='location' and ra.location_id=l.id)));
$$;
create or replace function famille_core.can_read_transaction_details(p_org uuid,p_app uuid,p_loc uuid) returns boolean language sql stable security definer set search_path=pg_catalog,famille_core,auth as $$
select not famille_core.is_admin() and famille_core.subscription_allows_workspace(p_org,p_app) and famille_core.can_access_outlet(p_org,p_app,p_loc) and exists(select 1 from famille_core.memberships m join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code where m.user_id=auth.uid() and m.organization_id=p_org and m.app_id=p_app and m.status='active' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) and rc.can_read_transaction_details and not rc.is_platform_admin and not rc.is_commercial and not rc.is_partner and ((rc.scope_type='organization' and ra.location_id is null) or (rc.scope_type='location' and ra.location_id=p_loc)));
$$;
create or replace function famille_core.can_write_transactions(p_org uuid,p_app uuid,p_loc uuid) returns boolean language sql stable security definer set search_path=pg_catalog,famille_core,auth as $$
select not famille_core.is_admin() and famille_core.subscription_allows_workspace(p_org,p_app) and famille_core.can_access_outlet(p_org,p_app,p_loc) and exists(select 1 from famille_core.memberships m join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code where m.user_id=auth.uid() and m.organization_id=p_org and m.app_id=p_app and m.status='active' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) and rc.can_write_transactions and not rc.is_platform_admin and not rc.is_commercial and not rc.is_partner and ((rc.scope_type='organization' and ra.location_id is null) or (rc.scope_type='location' and ra.location_id=p_loc)));
$$;
create or replace function famille_core.can_read_financial_aggregates(p_org uuid,p_app uuid) returns boolean language sql stable security definer set search_path=pg_catalog,famille_core,auth as $$
select famille_core.is_admin() or (famille_core.subscription_allows_workspace(p_org,p_app) and exists(select 1 from famille_core.memberships m join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code where m.user_id=auth.uid() and m.organization_id=p_org and m.app_id=p_app and m.status='active' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) and rc.can_read_financial_aggregates and not rc.is_commercial and not rc.is_partner and not rc.is_platform_admin and rc.scope_type='organization' and ra.location_id is null));
$$;
create or replace function famille_core.can_manage_billing(p_org uuid,p_app uuid) returns boolean language sql stable security definer set search_path=pg_catalog,famille_core,auth as $$
select exists(select 1 from famille_core.memberships m join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code where m.user_id=auth.uid() and m.organization_id=p_org and m.app_id=p_app and m.status='active' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) and rc.can_manage_billing and rc.scope_type='organization' and ra.location_id is null);
$$;
create or replace function famille_core.can_manage_billing_for_intent(p_id uuid) returns boolean language sql stable security definer set search_path=pg_catalog,famille_core,auth as $$
select exists(select 1 from famille_core.payment_intents pi join famille_core.subscriptions s on s.id=pi.subscription_id where pi.id=p_id and famille_core.can_manage_billing(s.organization_id,s.app_id));
$$;
create or replace function famille_core.submit_payment_intent(p_id uuid) returns boolean language plpgsql security definer set search_path=pg_catalog,famille_core,auth as $$
declare v_status text; begin
if auth.uid() is null or not famille_core.can_manage_billing_for_intent(p_id) then raise exception 'not_authorized' using errcode='42501'; end if;
select status into v_status from famille_core.payment_intents where id=p_id for update;
if not found then raise exception 'payment_intent_not_found' using errcode='P0002'; end if;
if v_status='submitted' then return true; end if;
if v_status not in ('pending','rejected') then raise exception 'payment_intent_not_submittable' using errcode='22023'; end if;
update famille_core.payment_intents set status='submitted' where id=p_id; return true;
end $$;
revoke all on schema famille_core from public,anon; grant usage on schema famille_core to authenticated;
revoke all on all tables in schema famille_core from public,anon,authenticated; revoke all on all sequences in schema famille_core from public,anon,authenticated;
grant select on famille_core.applications,famille_core.identities,famille_core.organizations,famille_core.organization_apps,famille_core.locations,famille_core.memberships,famille_core.role_catalog,famille_core.role_assignments,famille_core.client_app_access,famille_core.devices,famille_core.app_installations,famille_core.plans,famille_core.subscriptions,famille_core.payment_intents,famille_core.notifications,famille_core.notification_preferences,famille_core.audit_events,famille_core.app_versions,famille_core.payment_parser_rules,famille_core.support_tickets,famille_core.sync_receipts to authenticated;
grant update(read_at) on famille_core.notifications to authenticated; grant insert on famille_core.support_tickets to authenticated; revoke all on famille_core.payment_matches from public,anon,authenticated;
drop policy if exists applications_read_active on famille_core.applications; create policy applications_read_active on famille_core.applications for select to authenticated using(status='active' or famille_core.is_admin());
drop policy if exists identities_read_self on famille_core.identities; create policy identities_read_self on famille_core.identities for select to authenticated using(user_id=auth.uid() or famille_core.is_admin());
drop policy if exists organizations_read_scope on famille_core.organizations; create policy organizations_read_scope on famille_core.organizations for select to authenticated using(famille_core.is_admin() or famille_core.has_organization_access(id));
drop policy if exists organization_apps_read_scope on famille_core.organization_apps; create policy organization_apps_read_scope on famille_core.organization_apps for select to authenticated using(famille_core.is_admin() or famille_core.can_manage_billing(organization_id,app_id));
drop policy if exists locations_read_scope on famille_core.locations; create policy locations_read_scope on famille_core.locations for select to authenticated using(famille_core.is_admin() or id in(select famille_core.outlet_ids()));
drop policy if exists memberships_read_scope on famille_core.memberships; create policy memberships_read_scope on famille_core.memberships for select to authenticated using(user_id=auth.uid() or famille_core.is_admin() or famille_core.has_organization_access(organization_id));
drop policy if exists role_catalog_read on famille_core.role_catalog; create policy role_catalog_read on famille_core.role_catalog for select to authenticated using(true);
drop policy if exists role_assignments_read_scope on famille_core.role_assignments; create policy role_assignments_read_scope on famille_core.role_assignments for select to authenticated using(famille_core.is_admin() or exists(select 1 from famille_core.memberships m where m.id=membership_id and m.user_id=auth.uid()) or famille_core.has_organization_access(organization_id));
drop policy if exists client_app_access_read_scope on famille_core.client_app_access; create policy client_app_access_read_scope on famille_core.client_app_access for select to authenticated using(user_id=auth.uid() or famille_core.is_admin());
drop policy if exists devices_read_scope on famille_core.devices; create policy devices_read_scope on famille_core.devices for select to authenticated using(user_id=auth.uid() or famille_core.is_admin());
drop policy if exists app_installations_read_scope on famille_core.app_installations; create policy app_installations_read_scope on famille_core.app_installations for select to authenticated using(famille_core.is_admin() or exists(select 1 from famille_core.devices d where d.id=device_id and d.user_id=auth.uid()));
drop policy if exists plans_read_active on famille_core.plans; create policy plans_read_active on famille_core.plans for select to authenticated using(status='active');
drop policy if exists subscriptions_read_scope on famille_core.subscriptions; create policy subscriptions_read_scope on famille_core.subscriptions for select to authenticated using(famille_core.is_admin() or famille_core.can_manage_billing(organization_id,app_id));
drop policy if exists payment_intents_read_scope on famille_core.payment_intents; create policy payment_intents_read_scope on famille_core.payment_intents for select to authenticated using(famille_core.is_admin() or famille_core.can_manage_billing_for_intent(id));
drop policy if exists notifications_read_self on famille_core.notifications; create policy notifications_read_self on famille_core.notifications for select to authenticated using(user_id=auth.uid());
drop policy if exists notifications_update_self on famille_core.notifications; create policy notifications_update_self on famille_core.notifications for update to authenticated using(user_id=auth.uid()) with check(user_id=auth.uid());
drop policy if exists notification_preferences_read_self on famille_core.notification_preferences; create policy notification_preferences_read_self on famille_core.notification_preferences for select to authenticated using(user_id=auth.uid());
drop policy if exists audit_events_read_scope on famille_core.audit_events; create policy audit_events_read_scope on famille_core.audit_events for select to authenticated using(actor_id=auth.uid() or (organization_id is not null and famille_core.has_organization_access(organization_id)));
drop policy if exists app_versions_read_released on famille_core.app_versions; create policy app_versions_read_released on famille_core.app_versions for select to authenticated using(released_at is not null);
drop policy if exists payment_parser_rules_read_active on famille_core.payment_parser_rules; create policy payment_parser_rules_read_active on famille_core.payment_parser_rules for select to authenticated using(status='active');
drop policy if exists support_tickets_read_self on famille_core.support_tickets; create policy support_tickets_read_self on famille_core.support_tickets for select to authenticated using(user_id=auth.uid() or famille_core.is_admin());
drop policy if exists support_tickets_insert_self on famille_core.support_tickets; create policy support_tickets_insert_self on famille_core.support_tickets for insert to authenticated with check(user_id=auth.uid());
drop policy if exists sync_receipts_read_device on famille_core.sync_receipts; create policy sync_receipts_read_device on famille_core.sync_receipts for select to authenticated using(famille_core.is_admin() or exists(select 1 from famille_core.devices d where d.id=device_id and d.user_id=auth.uid()));
revoke all on function famille_core.is_admin() from public,anon,authenticated; revoke all on function famille_core.outlet_ids() from public,anon,authenticated; revoke all on function famille_core.has_organization_access(uuid) from public,anon,authenticated; revoke all on function famille_core.subscription_allows_workspace(uuid,uuid) from public,anon,authenticated; revoke all on function famille_core.can_access_outlet(uuid,uuid,uuid) from public,anon,authenticated; revoke all on function famille_core.can_read_transaction_details(uuid,uuid,uuid) from public,anon,authenticated; revoke all on function famille_core.can_write_transactions(uuid,uuid,uuid) from public,anon,authenticated; revoke all on function famille_core.can_read_financial_aggregates(uuid,uuid) from public,anon,authenticated; revoke all on function famille_core.can_manage_billing(uuid,uuid) from public,anon,authenticated; revoke all on function famille_core.can_manage_billing_for_intent(uuid) from public,anon,authenticated; revoke all on function famille_core.submit_payment_intent(uuid) from public,anon,authenticated;
grant execute on all functions in schema famille_core to authenticated;


-- source supabase/drafts/0003_prompt_0_3_contextual_rls.sql blob 36b5363a1d732c8c911d97d35035186547b5aa9e
-- CANDIDATE ONLY — contextualize every authorization helper by signed app claim.
-- Requires 0001 + 0002; test only on an isolated PostgreSQL 17 database.
-- NEVER apply to NAXA Supabase before server-side Auth claim issuance is implemented.

create or replace function famille_core.current_app_id()
returns uuid language plpgsql stable security invoker
set search_path = pg_catalog, auth
as $$
declare v text;
begin
  v := auth.jwt() -> 'app_metadata' ->> 'active_app_id';
  if v is null or v = '' then return null; end if;
  begin return v::uuid;
  exception when invalid_text_representation then return null;
  end;
end;
$$;

create or replace function famille_core.is_admin()
returns boolean language sql stable security definer
set search_path = pg_catalog, famille_core, auth
as $$
  select famille_core.current_app_id() is not null and exists (
    select 1 from famille_core.memberships m
    join famille_core.role_assignments ra
      on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id
    join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code
    where m.user_id=auth.uid() and m.app_id=famille_core.current_app_id()
      and m.status='active' and ra.status='active' and ra.starts_at<=now()
      and (ra.expires_at is null or ra.expires_at>now()) and rc.is_platform_admin
  );
$$;

create or replace function famille_core.outlet_ids()
returns setof uuid language sql stable security definer
set search_path = pg_catalog, famille_core, auth
as $$
  select distinct l.id from famille_core.locations l
  join famille_core.memberships m on m.organization_id=l.organization_id
    and m.user_id=auth.uid() and m.app_id=famille_core.current_app_id() and m.status='active'
  join famille_core.organization_apps oa on oa.organization_id=m.organization_id
    and oa.app_id=m.app_id and oa.status='active'
  join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id
    and ra.organization_id=m.organization_id and ra.status='active'
    and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now())
  join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code
  where famille_core.current_app_id() is not null and l.status='active'
    and famille_core.subscription_allows_workspace(l.organization_id,m.app_id)
    and ((rc.scope_type='organization' and ra.location_id is null)
      or (rc.scope_type='location' and ra.location_id=l.id));
$$;

create or replace function famille_core.has_organization_access(p_org uuid)
returns boolean language sql stable security definer
set search_path = pg_catalog, famille_core, auth
as $$
  select famille_core.current_app_id() is not null and exists (
    select 1 from famille_core.memberships m
    join famille_core.role_assignments ra on ra.membership_id=m.id
      and ra.app_id=m.app_id and ra.organization_id=m.organization_id
    join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code
    where m.user_id=auth.uid() and m.organization_id=p_org
      and m.app_id=famille_core.current_app_id() and m.status='active'
      and ra.status='active' and ra.starts_at<=now()
      and (ra.expires_at is null or ra.expires_at>now())
      and rc.scope_type='organization' and ra.location_id is null
      and famille_core.subscription_allows_workspace(p_org,m.app_id)
  );
$$;

create or replace function famille_core.subscription_allows_workspace(p_org uuid,p_app uuid)
returns boolean language sql stable security definer
set search_path = pg_catalog, famille_core
as $$
  select famille_core.current_app_id()=p_app and exists (
    select 1 from famille_core.subscriptions s
    where s.organization_id=p_org and s.app_id=p_app
      and ((s.status='active' and (s.starts_at is null or s.starts_at<=now())
        and (s.ends_at is null or s.ends_at>=now()))
        or (s.status='past_due' and s.grace_until is not null and s.grace_until>=now()))
  );
$$;

create or replace function famille_core.can_access_outlet(p_org uuid,p_app uuid,p_loc uuid)
returns boolean language sql stable security definer
set search_path = pg_catalog, famille_core, auth
as $$
  select famille_core.current_app_id()=p_app and exists (
    select 1 from famille_core.locations l
    join famille_core.memberships m on m.organization_id=l.organization_id
      and m.app_id=p_app and m.user_id=auth.uid() and m.status='active'
    join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id
      and ra.organization_id=m.organization_id and ra.status='active'
      and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now())
    join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code
    join famille_core.organization_apps oa on oa.organization_id=m.organization_id
      and oa.app_id=m.app_id and oa.status='active'
    where l.id=p_loc and l.organization_id=p_org and l.status='active'
      and ((rc.scope_type='organization' and ra.location_id is null)
        or (rc.scope_type='location' and ra.location_id=l.id))
  );
$$;

create or replace function famille_core.can_read_transaction_details(p_org uuid,p_app uuid,p_loc uuid)
returns boolean language sql stable security definer
set search_path = pg_catalog, famille_core, auth
as $$
  select famille_core.current_app_id()=p_app and not famille_core.is_admin()
    and famille_core.subscription_allows_workspace(p_org,p_app)
    and famille_core.can_access_outlet(p_org,p_app,p_loc)
    and exists (
      select 1 from famille_core.memberships m
      join famille_core.role_assignments ra on ra.membership_id=m.id
        and ra.app_id=m.app_id and ra.organization_id=m.organization_id
      join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code
      where m.user_id=auth.uid() and m.organization_id=p_org and m.app_id=p_app
        and m.status='active' and ra.status='active' and ra.starts_at<=now()
        and (ra.expires_at is null or ra.expires_at>now())
        and rc.can_read_transaction_details and not rc.is_platform_admin
        and not rc.is_commercial and not rc.is_partner
        and ((rc.scope_type='organization' and ra.location_id is null)
          or (rc.scope_type='location' and ra.location_id=p_loc))
    );
$$;

create or replace function famille_core.can_write_transactions(p_org uuid,p_app uuid,p_loc uuid)
returns boolean language sql stable security definer
set search_path = pg_catalog, famille_core, auth
as $$
  select famille_core.current_app_id()=p_app and not famille_core.is_admin()
    and famille_core.subscription_allows_workspace(p_org,p_app)
    and famille_core.can_access_outlet(p_org,p_app,p_loc)
    and exists (
      select 1 from famille_core.memberships m
      join famille_core.role_assignments ra on ra.membership_id=m.id
        and ra.app_id=m.app_id and ra.organization_id=m.organization_id
      join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code
      where m.user_id=auth.uid() and m.organization_id=p_org and m.app_id=p_app
        and m.status='active' and ra.status='active' and ra.starts_at<=now()
        and (ra.expires_at is null or ra.expires_at>now())
        and rc.can_write_transactions and not rc.is_platform_admin
        and not rc.is_commercial and not rc.is_partner
        and ((rc.scope_type='organization' and ra.location_id is null)
          or (rc.scope_type='location' and ra.location_id=p_loc))
    );
$$;

create or replace function famille_core.can_read_financial_aggregates(p_org uuid,p_app uuid)
returns boolean language sql stable security definer
set search_path = pg_catalog, famille_core, auth
as $$
  select famille_core.current_app_id()=p_app and (
    famille_core.is_admin() or (
      famille_core.subscription_allows_workspace(p_org,p_app) and exists (
        select 1 from famille_core.memberships m
        join famille_core.role_assignments ra on ra.membership_id=m.id
          and ra.app_id=m.app_id and ra.organization_id=m.organization_id
        join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code
        where m.user_id=auth.uid() and m.organization_id=p_org and m.app_id=p_app
          and m.status='active' and ra.status='active' and ra.starts_at<=now()
          and (ra.expires_at is null or ra.expires_at>now())
          and rc.can_read_financial_aggregates and not rc.is_commercial
          and not rc.is_partner and not rc.is_platform_admin
          and rc.scope_type='organization' and ra.location_id is null
      )
    )
  );
$$;

create or replace function famille_core.can_manage_billing(p_org uuid,p_app uuid)
returns boolean language sql stable security definer
set search_path = pg_catalog, famille_core, auth
as $$
  select famille_core.current_app_id()=p_app and exists (
    select 1 from famille_core.memberships m
    join famille_core.role_assignments ra on ra.membership_id=m.id
      and ra.app_id=m.app_id and ra.organization_id=m.organization_id
    join famille_core.role_catalog rc on rc.app_id=ra.app_id and rc.role_code=ra.role_code
    where m.user_id=auth.uid() and m.organization_id=p_org and m.app_id=p_app
      and m.status='active' and ra.status='active' and ra.starts_at<=now()
      and (ra.expires_at is null or ra.expires_at>now())
      and rc.can_manage_billing and rc.scope_type='organization' and ra.location_id is null
  );
$$;

create or replace function famille_core.can_manage_billing_for_intent(p_id uuid)
returns boolean language sql stable security definer
set search_path = pg_catalog, famille_core, auth
as $$
  select exists (
    select 1 from famille_core.payment_intents pi
    join famille_core.subscriptions s on s.id=pi.subscription_id
    where pi.id=p_id and s.app_id=famille_core.current_app_id()
      and famille_core.can_manage_billing(s.organization_id,s.app_id)
  );
$$;

create or replace function famille_core.submit_payment_intent(p_id uuid)
returns boolean language plpgsql security definer
set search_path = pg_catalog, famille_core, auth
as $$
declare v_status text;
begin
  if auth.uid() is null or famille_core.current_app_id() is null
     or not famille_core.can_manage_billing_for_intent(p_id) then
    raise exception 'not_authorized' using errcode='42501';
  end if;
  select status into v_status from famille_core.payment_intents where id=p_id for update;
  if not found then raise exception 'payment_intent_not_found' using errcode='P0002'; end if;
  if v_status='submitted' then return true; end if;
  if v_status not in ('pending','rejected') then
    raise exception 'payment_intent_not_submittable' using errcode='22023';
  end if;
  update famille_core.payment_intents set status='submitted' where id=p_id;
  return true;
end;
$$;

-- Remove the broad 0002 EXECUTE grant; expose only helpers used by RLS/RPC.
revoke all on all functions in schema famille_core from public, anon, authenticated;
grant execute on function famille_core.current_app_id() to authenticated;
grant execute on function famille_core.is_admin() to authenticated;
grant execute on function famille_core.outlet_ids() to authenticated;
grant execute on function famille_core.has_organization_access(uuid) to authenticated;
grant execute on function famille_core.can_read_transaction_details(uuid,uuid,uuid) to authenticated;
grant execute on function famille_core.can_write_transactions(uuid,uuid,uuid) to authenticated;
grant execute on function famille_core.can_read_financial_aggregates(uuid,uuid) to authenticated;
grant execute on function famille_core.can_manage_billing(uuid,uuid) to authenticated;
grant execute on function famille_core.can_manage_billing_for_intent(uuid) to authenticated;
grant execute on function famille_core.submit_payment_intent(uuid) to authenticated;

comment on function famille_core.current_app_id() is
'Reads only signed app_metadata.active_app_id. NULL/malformed claims fail closed; never trust user_metadata or client GUC.';


-- source supabase/drafts/grillad_business_v1.sql blob 4920eb4226776aacad2740a43ec7a6179ccaa4a2
-- CANDIDATE ONLY. Execute on isolated PostgreSQL 17 after shared drafts 0001/0002/0003.
-- No hosted migration, no client service key. grillad_private must remain unexposed.

create schema grillad_private;
revoke all on schema grillad_private from public,anon,authenticated;
-- Explicit provisioning boundary: shared family locations alone do not grant GRILLAD access.
create table grillad_private.enabled_sites(org uuid not null,site uuid not null,enabled boolean not null default true,primary key(org,site),foreign key(site,org) references famille_core.locations(id,organization_id));
alter table grillad_private.enabled_sites enable row level security;
-- Exact product plan identifiers. Do not overwrite an existing catalog price.
insert into famille_core.plans(app_id,code,name,amount_fcfa,billing_period)
select a.id,p.code,p.name,p.amount,p.cycle from famille_core.applications a cross join (values
 ('grillad_access_month','GRILLAD ACCÈS mensuel',2000,'monthly'),
 ('grillad_access_year','GRILLAD ACCÈS annuel',24000,'yearly'),
 ('grillad_premium_month','GRILLAD PREMIUM mensuel',6000,'monthly'),
 ('grillad_premium_year','GRILLAD PREMIUM annuel',60000,'yearly')
) p(code,name,amount,cycle) where a.code='grillad' on conflict(app_id,code) do nothing;
create table grillad_private.items(
 id uuid primary key, org uuid not null, site uuid not null, name text not null check(length(name) between 1 and 160),
 family text not null check(family in ('Porc','Poulet','Poisson','Brochettes','Omelettes')),
 price bigint not null check(price between 1 and 1000000000), cost bigint check(cost between 0 and 1000000000),
 cost_basis text not null default 'manual' check(cost_basis in ('manual','composition_estimate')),cost_components jsonb,cost_batch_units integer not null default 1 check(cost_batch_units between 1 and 1000000),
 adjustment_net bigint not null default 0,
 prepared bigint not null default 0 check(prepared>=0), sold bigint not null default 0 check(sold between 0 and prepared),connect_reserved bigint not null default 0 check(connect_reserved>=0 and sold+connect_reserved<=prepared),
 active boolean not null default true, unique(id,org,site),
 foreign key(site,org) references famille_core.locations(id,organization_id)
);
create table grillad_private.cash(
 id uuid primary key,org uuid not null,site uuid not null,opening bigint not null check(opening>=0),
 opened_by uuid not null,opened_at timestamptz not null default now(), closed_at timestamptz,
 counted bigint check(counted>=0),expected bigint, close_reason text,
 unique(id,org,site),foreign key(site,org) references famille_core.locations(id,organization_id)
);
-- One approved recount per closed register; original closure is immutable.
create table grillad_private.cash_recounts(
 id uuid primary key,org uuid not null,site uuid not null,cash uuid not null,requester uuid not null,proposed_count bigint not null check(proposed_count>=0),reason text not null check(length(reason) between 1 and 300),created_at timestamptz not null default now(),
 status text not null default 'pending' check(status in ('pending','approved','rejected')),decided_by uuid,decided_at timestamptz,decision_reason text,
 foreign key(cash,org,site) references grillad_private.cash(id,org,site),
 check((status='pending' and decided_by is null and decided_at is null and decision_reason is null) or (status<>'pending' and decided_by is not null and decided_by<>requester and decided_at is not null and decision_reason is not null)));
create unique index grillad_recount_active on grillad_private.cash_recounts(cash) where status in ('pending','approved');
alter table grillad_private.cash_recounts enable row level security;
create unique index grillad_one_cash on grillad_private.cash(org,site) where closed_at is null;
create table grillad_private.preparations(
 id uuid primary key,org uuid not null,site uuid not null,item uuid not null,qty bigint not null check(qty>0),
 actor uuid not null,created_at timestamptz not null default now(),
 foreign key(item,org,site) references grillad_private.items(id,org,site)
);
create table grillad_private.stock_adjustments(
 id uuid primary key,org uuid not null,site uuid not null,item uuid not null,delta bigint not null check(delta<>0),reason text not null check(length(reason) between 1 and 300),actor uuid not null,created_at timestamptz not null default now(),foreign key(item,org,site) references grillad_private.items(id,org,site)
);
create table grillad_private.sales(
 id uuid primary key,org uuid not null,site uuid not null,item uuid not null,cash uuid not null,
 actor uuid not null,qty bigint not null check(qty>0),price bigint not null check(price>0),
 cost bigint, total bigint generated always as (qty*price) stored,
 source text not null default 'direct' check(source in ('direct','connect')),connect_order uuid,direct_order uuid,check((source='connect')=(connect_order is not null)),check(direct_order is null or source='direct'),created_at timestamptz not null default now(),cancelled_at timestamptz,cancelled_by uuid,cancel_reason text,
 foreign key(item,org,site) references grillad_private.items(id,org,site),
 foreign key(cash,org,site) references grillad_private.cash(id,org,site)
);
-- One net cash declaration per direct sale/basket or independent Connect order.
create table grillad_private.cash_receipts(
 id uuid not null,org uuid not null,site uuid not null,cash uuid not null,actor uuid not null,
 source text not null check(source in ('direct','connect')),amount bigint not null check(amount>0),method text not null default 'cash' check(method='cash'),
 recorded_at timestamptz not null default now(),reversed_at timestamptz,reversed_by uuid,reverse_reason text,
 primary key(org,site,source,id),foreign key(cash,org,site) references grillad_private.cash(id,org,site),
 check((reversed_at is null and reversed_by is null and reverse_reason is null) or (reversed_at is not null and reversed_by is not null and reverse_reason is not null)));
alter table grillad_private.cash_receipts enable row level security;
create table grillad_private.expenses(
 id uuid primary key,org uuid not null,site uuid not null,cash uuid not null,
 actor uuid not null,label text not null check(length(label) between 1 and 160),value bigint not null check(value>0),
 category text not null default 'Autres' check(length(category) between 1 and 80),receipt_reference text check(length(receipt_reference) between 1 and 160),
 created_at timestamptz not null default now(),cancelled_at timestamptz,cancelled_by uuid,cancel_reason text,
 check((cancelled_at is null and cancelled_by is null and cancel_reason is null) or (cancelled_at is not null and cancelled_by is not null and length(cancel_reason) between 1 and 300)),foreign key(cash,org,site) references grillad_private.cash(id,org,site)
);
-- Documentary purchase register: no stock of raw materials, automatic charge or accounting valuation.
create table grillad_private.purchases(
 id uuid primary key,org uuid not null,site uuid not null,actor uuid not null,
 supplier text not null check(length(supplier) between 1 and 160),input_name text not null check(length(input_name) between 1 and 160),
 unit text not null check(length(unit) between 1 and 40),quantity numeric(15,3) not null check(quantity>0),amount bigint not null check(amount>0),
 receipt_reference text check(length(receipt_reference) between 1 and 160),received_at timestamptz not null default now(),
 cancelled_at timestamptz,cancelled_by uuid,cancel_reason text,
 foreign key(site,org) references famille_core.locations(id,organization_id),
 check((cancelled_at is null and cancelled_by is null and cancel_reason is null) or (cancelled_at is not null and cancelled_by is not null and length(cancel_reason) between 1 and 300)));
alter table grillad_private.purchases enable row level security;
create table grillad_private.events(
 org uuid not null,site uuid not null,id uuid not null,actor uuid not null,action text not null,payload jsonb not null,
 result jsonb not null,created_at timestamptz not null default now(),primary key(org,site,id),
 foreign key(site,org) references famille_core.locations(id,organization_id)
);
create table grillad_private.targets(org uuid not null,site uuid not null,day date not null,amount bigint not null check(amount>=0),primary key(org,site,day),foreign key(site,org) references famille_core.locations(id,organization_id));
alter table grillad_private.items enable row level security;
alter table grillad_private.cash enable row level security;
alter table grillad_private.preparations enable row level security;
alter table grillad_private.stock_adjustments enable row level security;
alter table grillad_private.sales enable row level security;
alter table grillad_private.expenses enable row level security;
alter table grillad_private.events enable row level security;
create table grillad_private.dimension_targets(
 org uuid not null,site uuid not null,day date not null,kind text not null check(kind in ('seller','family','item')),
 subject text not null,amount bigint not null check(amount between 0 and 1000000000),changed_by uuid not null,changed_at timestamptz not null default now(),
 primary key(org,site,day,kind,subject),foreign key(site,org) references famille_core.locations(id,organization_id));
alter table grillad_private.dimension_targets enable row level security;
alter table grillad_private.targets enable row level security;
revoke all on all tables in schema grillad_private from public,anon,authenticated;
-- Scope requires live session, signed GRILLAD app claim, active client grant, subscription and membership.
create function grillad_private.scope(p_org uuid,p_site uuid) returns text
language plpgsql stable security definer set search_path=pg_catalog as $$
declare u uuid:=auth.uid(); a uuid; sid uuid; r text; plan_code text; plan_count bigint;
begin
 if u is null or coalesce(auth.jwt()->>'is_anonymous','false')='true' then raise exception 'GRILLAD_AUTH' using errcode='42501'; end if;
 begin sid:=(auth.jwt()->>'session_id')::uuid; exception when invalid_text_representation then raise exception 'GRILLAD_AUTH' using errcode='42501'; end;
 if sid is null or not exists(select 1 from auth.sessions where id=sid and user_id=u) then raise exception 'GRILLAD_SESSION' using errcode='42501'; end if;
 select id into a from famille_core.applications where code='grillad' and status='active';
 if a is null or famille_core.current_app_id() is distinct from a or
 not exists(select 1 from famille_core.client_app_access where user_id=u and app_id=a and status='granted') or
 not exists(select 1 from famille_core.organizations where id=p_org and status='active') or
 not exists(select 1 from grillad_private.enabled_sites where org=p_org and site=p_site and enabled) or
 not famille_core.can_access_outlet(p_org,a,p_site) or not famille_core.subscription_allows_workspace(p_org,a) then
 raise exception 'GRILLAD_SCOPE' using errcode='42501'; end if;
 select count(*),min(p.code) into plan_count,plan_code from famille_core.subscriptions s join famille_core.plans p on p.id=s.plan_id and p.app_id=s.app_id
 where s.organization_id=p_org and s.app_id=a and p.status='active'
 and ((s.status='active' and (s.starts_at is null or s.starts_at<=now()) and (s.ends_at is null or s.ends_at>=now())) or (s.status='past_due' and s.grace_until is not null and s.grace_until>=now()))
 and ((p.code='grillad_access_month' and p.amount_fcfa=2000 and p.billing_period='monthly') or (p.code='grillad_access_year' and p.amount_fcfa=24000 and p.billing_period='yearly') or (p.code='grillad_premium_month' and p.amount_fcfa=6000 and p.billing_period='monthly') or (p.code='grillad_premium_year' and p.amount_fcfa=60000 and p.billing_period='yearly'));
 if plan_count<>1 or (plan_code like 'grillad_access_%' and (select count(*) from grillad_private.enabled_sites where org=p_org and enabled)<>1) then raise exception 'GRILLAD_ENTITLEMENT' using errcode='42501';end if;
 select ra.role_code into r from famille_core.memberships m join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id
 where m.user_id=u and m.app_id=a and m.organization_id=p_org and m.status='active' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now())
 and ((ra.role_code='owner' and ra.location_id is null) or (ra.role_code in ('manager','seller') and ra.location_id=p_site))
 order by case ra.role_code when 'owner' then 1 when 'manager' then 2 else 3 end limit 1;
 if r is null then raise exception 'GRILLAD_ROLE' using errcode='42501'; end if;
 return r;
end $$;
insert into famille_core.role_catalog(app_id,role_code,display_name,scope_type,is_system)
 select id,'seller','Vendeur GRILLAD','location',true from famille_core.applications where code='grillad'
 on conflict(app_id,role_code) do nothing;
create function grillad_private.run(p_org uuid,p_site uuid,p_event uuid,p_action text,p_payload jsonb)
returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare r text; u uuid:=auth.uid(); old grillad_private.events%rowtype; x grillad_private.items%rowtype; c grillad_private.cash%rowtype; v grillad_private.sales%rowtype;expense_row grillad_private.expenses%rowtype;
 item_id uuid; qty bigint; line jsonb; basket_total bigint; basket_count int; n bigint; cost bigint; new_cost_value bigint; component_total bigint;component_unknown boolean;component_value bigint;label text; reason text; v_expected bigint; result jsonb; d date;
begin
 r:=grillad_private.scope(p_org,p_site);
 if p_event is null or p_action is null or p_payload is null or jsonb_typeof(p_payload)<>'object' or octet_length(p_payload::text)>8192 then raise exception 'GRILLAD_INPUT' using errcode='22023';end if;
 if r='seller' and p_action not in ('sell','sell_basket','prepare','attendance_request','missing_departure_request','missing_arrival_request') then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 -- Serialize all mutations for the same site; no cross-site stock or drawer race.
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text,0));
 r:=grillad_private.scope(p_org,p_site);
 if r='seller' and p_action not in ('sell','sell_basket','prepare','attendance_request','missing_departure_request','missing_arrival_request') then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 select * into old from grillad_private.events where org=p_org and site=p_site and id=p_event;
 if found then
  if old.actor is distinct from u or old.action is distinct from p_action or old.payload is distinct from p_payload then raise exception 'GRILLAD_REPLAY_CONFLICT' using errcode='22023'; end if;
  return old.result;
 end if;
 if p_action in ('prepare','sell') then
  item_id:=(p_payload->>'item')::uuid; qty:=(p_payload->>'qty')::bigint;
  if qty is null or qty not between 1 and 1000000 then raise exception 'GRILLAD_QTY' using errcode='22023';end if;
  select * into x from grillad_private.items where id=item_id and org=p_org and site=p_site and active;
  if not found then raise exception 'GRILLAD_ITEM' using errcode='42501';end if;
 end if;
 if p_action in ('sell','sell_basket','expense','cancel_expense','close_cash','cancel_sale','cancel_basket') then
  select * into c from grillad_private.cash where org=p_org and site=p_site and closed_at is null;
  if not found then raise exception 'GRILLAD_CASH_CLOSED' using errcode='22023';end if;
 end if;
 case p_action
 when 'add_item' then
  label:=btrim(p_payload->>'name');n:=(p_payload->>'price')::bigint;cost:=(p_payload->>'cost')::bigint;
  if label is null or length(label) not between 1 and 160 or n is null or n not between 1 and 1000000000 or (cost is not null and cost not between 0 and 1000000000) then raise exception 'GRILLAD_ITEM' using errcode='22023';end if;
  insert into grillad_private.items(id,org,site,name,family,price,cost) values(p_event,p_org,p_site,label,p_payload->>'family',n,cost);
  result:=jsonb_build_object('id',p_event);
 when 'change_price' then
  item_id:=(p_payload->>'item')::uuid;n:=(p_payload->>'price')::bigint;reason:=btrim(p_payload->>'reason');
  if n is null or n not between 1 and 1000000000 or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_PRICE' using errcode='22023';end if;
  select * into x from grillad_private.items where id=item_id and org=p_org and site=p_site and active;
  if not found then raise exception 'GRILLAD_ITEM' using errcode='42501';end if;
  update grillad_private.items set price=n where id=x.id;
  result:=jsonb_build_object('id',x.id,'old_price',x.price,'new_price',n,'effective_at',now());
 when 'change_cost' then
  item_id:=(p_payload->>'item')::uuid;new_cost_value:=(p_payload->>'cost')::bigint;reason:=btrim(p_payload->>'reason');
  if not(p_payload?'cost') or (new_cost_value is not null and new_cost_value not between 0 and 1000000000) or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_COST' using errcode='22023';end if;
  select * into x from grillad_private.items where id=item_id and org=p_org and site=p_site and active;
  if not found then raise exception 'GRILLAD_ITEM' using errcode='42501';end if;
  update grillad_private.items set cost=new_cost_value,cost_basis='manual',cost_components=null,cost_batch_units=1 where id=x.id;
  result:=jsonb_build_object('id',x.id,'old_cost',x.cost,'new_cost',new_cost_value,'effective_at',now());
 when 'set_cost_composition' then
  item_id:=(p_payload->>'item')::uuid;reason:=btrim(p_payload->>'reason');
  if jsonb_typeof(p_payload->'components') is distinct from 'array' or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_COST_COMPOSITION' using errcode='22023';end if;
  if jsonb_array_length(p_payload->'components') not between 1 and 30 then raise exception 'GRILLAD_COST_COMPOSITION' using errcode='22023';end if;
  select * into x from grillad_private.items where id=item_id and org=p_org and site=p_site and active;
  if not found then raise exception 'GRILLAD_ITEM' using errcode='42501';end if;
  qty:=1;if p_payload?'batch_units' then if jsonb_typeof(p_payload->'batch_units') is distinct from 'number' or (p_payload->>'batch_units') !~ '^[0-9]{1,7}$' then raise exception 'GRILLAD_COST_BATCH' using errcode='22023';end if;qty:=(p_payload->>'batch_units')::bigint;end if;
  if qty not between 1 and 1000000 then raise exception 'GRILLAD_COST_BATCH' using errcode='22023';end if;
  component_total:=0;component_unknown:=false;
  for line in select value from jsonb_array_elements(p_payload->'components') loop
   if jsonb_typeof(line) is distinct from 'object' or jsonb_typeof(line->'label') is distinct from 'string' or length(btrim(line->>'label')) not between 1 and 160 or not(line?'amount') or jsonb_typeof(line->'amount') not in ('number','null') then raise exception 'GRILLAD_COST_COMPONENT' using errcode='22023';end if;
   if line->'amount'='null'::jsonb then component_unknown:=true;
   else
    if (line->>'amount') !~ '^[0-9]{1,10}$' then raise exception 'GRILLAD_COST_COMPONENT' using errcode='22023';end if;
    component_value:=(line->>'amount')::bigint;if component_value>1000000000 then raise exception 'GRILLAD_COST_COMPONENT' using errcode='22023';end if;
    component_total:=component_total+component_value;
   end if;
  end loop;
  if component_total>1000000000 then raise exception 'GRILLAD_COST_COMPONENT' using errcode='22023';end if;
  new_cost_value:=case when component_unknown then null else (component_total+qty-1)/qty end;
  update grillad_private.items set cost=new_cost_value,cost_basis='composition_estimate',cost_components=p_payload->'components',cost_batch_units=qty::integer where id=x.id;
  result:=jsonb_build_object('id',x.id,'old_cost',x.cost,'new_cost',new_cost_value,'batch_units',qty,'batch_total',case when component_unknown then null else component_total end,'quality',case when component_unknown then 'incomplete' else 'estimated' end);
 when 'set_item_active' then
  item_id:=(p_payload->>'item')::uuid;reason:=btrim(p_payload->>'reason');
  if jsonb_typeof(p_payload->'active') is distinct from 'boolean' or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_ITEM_STATE' using errcode='22023';end if;
  select * into x from grillad_private.items where id=item_id and org=p_org and site=p_site;
  if not found then raise exception 'GRILLAD_ITEM' using errcode='42501';end if;
  if not (p_payload->>'active')::boolean and (x.prepared<>x.sold or x.connect_reserved<>0) then raise exception 'GRILLAD_ITEM_HAS_STOCK' using errcode='22023';end if;
  update grillad_private.items set active=(p_payload->>'active')::boolean where id=x.id;
  result:=jsonb_build_object('id',x.id,'active',(p_payload->>'active')::boolean,'old_active',x.active);
 when 'prepare' then
  update grillad_private.items set prepared=prepared+qty where id=x.id;
  insert into grillad_private.preparations values(p_event,p_org,p_site,x.id,qty,u,now());
  result:=jsonb_build_object('id',p_event,'remaining',x.prepared+qty-x.sold-x.connect_reserved);
 when 'adjust_stock' then
  item_id:=(p_payload->>'item')::uuid;n:=(p_payload->>'delta')::bigint;reason:=btrim(p_payload->>'reason');
  if n is null or n=0 or n not between -1000000 and 1000000 or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_ADJUSTMENT' using errcode='22023';end if;
  select * into x from grillad_private.items where id=item_id and org=p_org and site=p_site and active;
  if not found then raise exception 'GRILLAD_ITEM' using errcode='42501';end if;
  if x.prepared+n<x.sold+x.connect_reserved then raise exception 'GRILLAD_STOCK' using errcode='22023';end if;
  insert into grillad_private.stock_adjustments(id,org,site,item,delta,reason,actor) values(p_event,p_org,p_site,x.id,n,reason,u);
  update grillad_private.items set prepared=prepared+n,adjustment_net=adjustment_net+n where id=x.id;
  result:=jsonb_build_object('id',p_event,'delta',n,'remaining',x.prepared+n-x.sold-x.connect_reserved);
 when 'open_cash' then
  n:=(p_payload->>'opening')::bigint;if n is null or n not between 0 and 1000000000 then raise exception 'GRILLAD_AMOUNT' using errcode='22023';end if;
  insert into grillad_private.cash(id,org,site,opening,opened_by) values(p_event,p_org,p_site,n,u);
  result:=jsonb_build_object('id',p_event);
 when 'sell' then
  if (p_payload->>'price')::bigint is distinct from x.price or (p_payload->>'received')::bigint is distinct from qty*x.price then raise exception 'GRILLAD_CASH_DECLARATION' using errcode='22023';end if;
  if qty>x.prepared-x.sold-x.connect_reserved then raise exception 'GRILLAD_STOCK' using errcode='22023';end if;
  insert into grillad_private.sales(id,org,site,item,cash,actor,qty,price,cost) values(p_event,p_org,p_site,x.id,c.id,u,qty,x.price,x.cost);
  update grillad_private.items set sold=sold+qty where id=x.id;
  insert into grillad_private.cash_receipts(id,org,site,cash,actor,source,amount) values(p_event,p_org,p_site,c.id,u,'direct',qty*x.price);
  result:=jsonb_build_object('id',p_event,'total',qty*x.price,'received',qty*x.price,'remaining',x.prepared-x.sold-x.connect_reserved-qty);
 when 'sell_basket' then
  if jsonb_typeof(p_payload->'lines') is distinct from 'array' then raise exception 'GRILLAD_BASKET' using errcode='22023';end if;
  basket_count:=jsonb_array_length(p_payload->'lines');
  if basket_count not between 1 and 20 or (select count(distinct z->>'item') from jsonb_array_elements(p_payload->'lines') z)<>basket_count then raise exception 'GRILLAD_BASKET' using errcode='22023';end if;
  basket_total:=0;
  for line in select value from jsonb_array_elements(p_payload->'lines') loop
   item_id:=(line->>'item')::uuid;qty:=(line->>'qty')::bigint;n:=(line->>'price')::bigint;
   if qty is null or qty not between 1 and 1000000 or n is null then raise exception 'GRILLAD_QTY' using errcode='22023';end if;
   select * into x from grillad_private.items where id=item_id and org=p_org and site=p_site and active;
   if not found then raise exception 'GRILLAD_ITEM' using errcode='42501';end if;
   if n<>x.price or qty>x.prepared-x.sold-x.connect_reserved then raise exception 'GRILLAD_PRICE_OR_STOCK' using errcode='22023';end if;
   insert into grillad_private.sales(id,org,site,item,cash,actor,qty,price,cost,direct_order) values(gen_random_uuid(),p_org,p_site,x.id,c.id,u,qty,x.price,x.cost,p_event);
   update grillad_private.items set sold=sold+qty where id=x.id;
   basket_total:=basket_total+qty*x.price;
  end loop;
  if (p_payload->>'received')::bigint is distinct from basket_total then raise exception 'GRILLAD_CASH_DECLARATION' using errcode='22023';end if;
  insert into grillad_private.cash_receipts(id,org,site,cash,actor,source,amount) values(p_event,p_org,p_site,c.id,u,'direct',basket_total);
  result:=jsonb_build_object('id',p_event,'total',basket_total,'received',basket_total,'lines',basket_count);
 when 'cancel_basket' then
  reason:=btrim(p_payload->>'reason');item_id:=(p_payload->>'sale')::uuid;
  if reason is null or length(reason) not between 1 and 300 or item_id is null then raise exception 'GRILLAD_REASON' using errcode='22023';end if;
  if not exists(select 1 from grillad_private.sales where org=p_org and site=p_site and direct_order=item_id and cash=c.id and cancelled_at is null) then raise exception 'GRILLAD_SALE' using errcode='22023';end if;
  for v in select * from grillad_private.sales where org=p_org and site=p_site and direct_order=item_id and cash=c.id and cancelled_at is null loop
   update grillad_private.sales set cancelled_at=now(),cancelled_by=u,cancel_reason=reason where id=v.id;
   update grillad_private.items set sold=sold-v.qty where id=v.item;
  end loop;
  update grillad_private.cash_receipts set reversed_at=now(),reversed_by=u,reverse_reason=reason where id=item_id and org=p_org and site=p_site and source='direct' and cash=c.id and reversed_at is null;
  if not found then raise exception 'GRILLAD_CASH_RECEIPT_MISSING' using errcode='22023';end if;
  result:=jsonb_build_object('id',item_id,'cancelled',true);
 when 'cancel_sale' then
  reason:=btrim(p_payload->>'reason');if reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_REASON' using errcode='22023';end if;
  select * into v from grillad_private.sales where id=(p_payload->>'sale')::uuid and org=p_org and site=p_site and cash=c.id and cancelled_at is null and source='direct' and direct_order is null;
  if not found then raise exception 'GRILLAD_SALE' using errcode='22023';end if;
  update grillad_private.sales set cancelled_at=now(),cancelled_by=u,cancel_reason=reason where id=v.id;
  update grillad_private.items set sold=sold-v.qty where id=v.item;
  update grillad_private.cash_receipts set reversed_at=now(),reversed_by=u,reverse_reason=reason where id=v.id and org=p_org and site=p_site and source='direct' and cash=c.id and reversed_at is null;
  if not found then raise exception 'GRILLAD_CASH_RECEIPT_MISSING' using errcode='22023';end if;
  result:=jsonb_build_object('id',v.id,'cancelled',true);
 when 'record_purchase' then
  label:=btrim(p_payload->>'supplier');reason:=btrim(p_payload->>'input_name');n:=(p_payload->>'amount')::bigint;
  if label is null or length(label) not between 1 and 160 or reason is null or length(reason) not between 1 and 160 or length(coalesce(btrim(p_payload->>'unit'),'')) not between 1 and 40 or n is null or n not between 1 and 1000000000 or length(btrim(p_payload->>'receipt_reference'))>160 or jsonb_typeof(p_payload->'quantity') is distinct from 'number' or (p_payload->>'quantity') !~ '^[0-9]{1,9}(\.[0-9]{1,3})?$' or (p_payload->>'quantity')::numeric<=0 then raise exception 'GRILLAD_PURCHASE_INPUT' using errcode='22023';end if;
  insert into grillad_private.purchases(id,org,site,actor,supplier,input_name,unit,quantity,amount,receipt_reference) values(p_event,p_org,p_site,u,label,reason,btrim(p_payload->>'unit'),(p_payload->>'quantity')::numeric,n,nullif(btrim(p_payload->>'receipt_reference'),''));
  result:=jsonb_build_object('id',p_event,'status','received','unit_cost_estimate',round(n/(p_payload->>'quantity')::numeric,2));
 when 'cancel_purchase' then
  item_id:=(p_payload->>'purchase')::uuid;reason:=btrim(p_payload->>'reason');
  if reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_REASON' using errcode='22023';end if;
  update grillad_private.purchases set cancelled_at=now(),cancelled_by=u,cancel_reason=btrim(p_payload->>'reason') where id=item_id and org=p_org and site=p_site and cancelled_at is null;
  if not found then raise exception 'GRILLAD_PURCHASE_DENIED' using errcode='42501';end if;
  result:=jsonb_build_object('id',item_id,'status','cancelled');
 when 'expense' then
  label:=btrim(p_payload->>'label');n:=(p_payload->>'value')::bigint;
  if label is null or length(label) not between 1 and 160 or n is null or n not between 1 and 1000000000 then raise exception 'GRILLAD_EXPENSE' using errcode='22023';end if;
  reason:=coalesce(nullif(btrim(p_payload->>'category'),''),'Autres');
  if length(reason)>80 or length(btrim(p_payload->>'receipt_reference'))>160 then raise exception 'GRILLAD_EXPENSE_DETAIL' using errcode='22023';end if;
  insert into grillad_private.expenses(id,org,site,cash,actor,label,value,category,receipt_reference) values(p_event,p_org,p_site,c.id,u,label,n,reason,nullif(btrim(p_payload->>'receipt_reference'),''));
  result:=jsonb_build_object('id',p_event,'category',reason,'status','paid');
 when 'cancel_expense' then
  item_id:=(p_payload->>'expense')::uuid;reason:=btrim(p_payload->>'reason');
  if reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_REASON' using errcode='22023';end if;
  select * into expense_row from grillad_private.expenses where id=item_id and org=p_org and site=p_site and cash=c.id and cancelled_at is null;
  if not found then raise exception 'GRILLAD_EXPENSE' using errcode='22023';end if;
  update grillad_private.expenses set cancelled_at=now(),cancelled_by=u,cancel_reason=reason where id=expense_row.id;
  result:=jsonb_build_object('id',expense_row.id,'cancelled',true,'amount',expense_row.value);
 when 'close_cash' then
  n:=(p_payload->>'counted')::bigint;reason:=btrim(p_payload->>'reason');
  if n is null or n<0 then raise exception 'GRILLAD_AMOUNT' using errcode='22023';end if;
  v_expected:=c.opening+coalesce((select sum(amount) from grillad_private.cash_receipts where cash=c.id and reversed_at is null),0)-coalesce((select sum(value) from grillad_private.expenses where cash=c.id and cancelled_at is null),0);
  if n<>v_expected and (reason is null or length(reason) not between 1 and 300) then raise exception 'GRILLAD_REASON' using errcode='22023';end if;
  update grillad_private.cash set counted=n,expected=v_expected,closed_at=now(),close_reason=reason where id=c.id;
  result:=jsonb_build_object('id',c.id,'expected',v_expected,'counted',n,'difference',n-v_expected);
 when 'cash_recount_request' then
  item_id:=(p_payload->>'cash')::uuid;n:=(p_payload->>'counted')::bigint;reason:=btrim(p_payload->>'reason');
  select * into c from grillad_private.cash where id=item_id and org=p_org and site=p_site and closed_at is not null;
  if not found then raise exception 'GRILLAD_CLOSED_CASH_DENIED' using errcode='42501';end if;
  if n is null or n<0 or n>1000000000000 or n=c.counted or reason is null or length(reason) not between 1 and 300 or exists(select 1 from grillad_private.cash_recounts cr where cr.cash=c.id and cr.status in ('pending','approved')) then raise exception 'GRILLAD_RECOUNT_INPUT' using errcode='22023';end if;
  insert into grillad_private.cash_recounts(id,org,site,cash,requester,proposed_count,reason) values(p_event,p_org,p_site,c.id,u,n,reason);
  result:=jsonb_build_object('id',p_event,'status','pending');
 when 'cash_recount_decide' then
  if r<>'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
  item_id:=(p_payload->>'request')::uuid;label:=p_payload->>'decision';reason:=btrim(p_payload->>'reason');
  if label is null or label not in ('approved','rejected') or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_RECOUNT_DECISION' using errcode='22023';end if;
  if not exists(select 1 from grillad_private.cash_recounts cr where cr.id=item_id and cr.org=p_org and cr.site=p_site and cr.requester<>u) then raise exception 'GRILLAD_RECOUNT_DENIED' using errcode='42501';end if;
  update grillad_private.cash_recounts set status=label,decided_by=u,decided_at=now(),decision_reason=btrim(p_payload->>'reason') where id=item_id and org=p_org and site=p_site and status='pending';
  if not found then raise exception 'GRILLAD_RECOUNT_CLOSED' using errcode='22023';end if;
  result:=jsonb_build_object('id',item_id,'status',label);
 when 'create_site' then
  if r<>'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
  label:=btrim(p_payload->>'name');reason:=btrim(p_payload->>'reason');
  if label is null or length(label) not between 1 and 160 or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_SITE_INPUT' using errcode='22023';end if;
  perform pg_advisory_xact_lock(hashtextextended('grillad-network:'||p_org::text,0));
  if not exists(select 1 from famille_core.subscriptions s join famille_core.plans p on p.id=s.plan_id and p.app_id=s.app_id join famille_core.applications a on a.id=s.app_id where s.organization_id=p_org and a.code='grillad' and p.status='active' and ((s.status='active' and (s.starts_at is null or s.starts_at<=now()) and (s.ends_at is null or s.ends_at>=now())) or (s.status='past_due' and s.grace_until>=now())) and ((p.code='grillad_premium_month' and p.amount_fcfa=6000 and p.billing_period='monthly') or (p.code='grillad_premium_year' and p.amount_fcfa=60000 and p.billing_period='yearly'))) then raise exception 'GRILLAD_PREMIUM_REQUIRED' using errcode='42501';end if;
  if exists(select 1 from grillad_private.enabled_sites e join famille_core.locations l on l.id=e.site and l.organization_id=e.org where e.org=p_org and lower(l.name)=lower(label)) then raise exception 'GRILLAD_SITE_DUPLICATE' using errcode='22023';end if;
  insert into famille_core.locations(id,organization_id,name) values(p_event,p_org,label);
  insert into grillad_private.enabled_sites(org,site) values(p_org,p_event);
  result:=jsonb_build_object('id',p_event,'name',label,'enabled',true);
 when 'set_site_enabled' then
  result:=grillad_private.set_site_enabled(p_org,p_site,p_payload);
 when 'set_team_assignment' then
  result:=grillad_private.set_team_assignment(p_org,p_site,p_payload);
 when 'set_network_mode' then
  if r<>'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
  reason:=btrim(p_payload->>'reason');
  if jsonb_typeof(p_payload->'centralized') is distinct from 'boolean' or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_NETWORK_INPUT' using errcode='22023';end if;
  perform pg_advisory_xact_lock(hashtextextended('grillad-network:'||p_org::text,0));
  insert into grillad_private.pilotage_policy(org,centralized) values(p_org,(p_payload->>'centralized')::boolean) on conflict(org) do update set centralized=excluded.centralized;
  result:=jsonb_build_object('centralized',(p_payload->>'centralized')::boolean);
 when 'set_service_hours' then
  if r<>'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
  n:=(p_payload->>'start_minute')::bigint;d:=(p_payload->>'effective_from')::date;reason:=btrim(p_payload->>'reason');
  if n is null or n not between 0 and 1439 or d is null or d<(now() at time zone 'Africa/Douala')::date or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_SERVICE_INPUT' using errcode='22023';end if;
  if exists(select 1 from grillad_private.service_policy where org=p_org and site=p_site) then raise exception 'GRILLAD_SERVICE_ALREADY_CONFIGURED' using errcode='22023';end if;
  insert into grillad_private.service_policy(org,site,start_minute,effective_from,enabled) values(p_org,p_site,n::integer,d,true);
  result:=jsonb_build_object('start_minute',n,'effective_from',d,'enabled',true);
 when 'employee_request' then
  result:=grillad_private.central_request(p_org,p_site,p_event,p_action,p_payload);
 when 'renewal_request' then
  result:=grillad_private.central_request(p_org,p_site,p_event,p_action,p_payload);
 when 'central_request_cancel' then
  result:=grillad_private.central_request(p_org,p_site,p_event,p_action,p_payload);
 when 'schedule_service_hours' then
  if r<>'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
  n:=(p_payload->>'start_minute')::bigint;d:=(p_payload->>'effective_from')::date;reason:=btrim(p_payload->>'reason');
  if n is null or n not between 0 and 1439 or d is null or d<=(now() at time zone 'Africa/Douala')::date or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_SERVICE_INPUT' using errcode='22023';end if;
  if not exists(select 1 from grillad_private.service_policy p where p.org=p_org and p.site=p_site and p.enabled and p.effective_from<d) or exists(select 1 from grillad_private.service_revisions sr where sr.org=p_org and sr.site=p_site and sr.effective_from>=d) or exists(select 1 from grillad_private.daily_summary ds where ds.org=p_org and ds.site=p_site and ds.service_day>=d-1) then raise exception 'GRILLAD_SERVICE_HISTORY' using errcode='22023';end if;
  insert into grillad_private.service_revisions(org,site,effective_from,start_minute,reason,actor) values(p_org,p_site,d,n::integer,reason,u);
  result:=jsonb_build_object('start_minute',n,'effective_from',d,'scheduled',true);
 when 'connect_item_set' then
  result:=grillad_private.connect_configure(p_org,p_site,p_action,p_payload);
 when 'connect_link_set' then
  result:=grillad_private.connect_configure(p_org,p_site,p_action,p_payload);
 when 'set_attendance_policy' then
  result:=grillad_private.set_attendance_policy(p_org,p_site,p_payload);
 when 'missing_arrival_request' then
  result:=grillad_private.missing_arrival(p_org,p_site,p_event,p_action,p_payload);
 when 'missing_arrival_decide' then
  result:=grillad_private.missing_arrival(p_org,p_site,p_event,p_action,p_payload);
 when 'missing_departure_request' then
  result:=grillad_private.missing_departure(p_org,p_site,p_event,p_action,p_payload);
 when 'missing_departure_decide' then
  result:=grillad_private.missing_departure(p_org,p_site,p_event,p_action,p_payload);
 when 'attendance_request' then
  result:=grillad_private.attendance_correct(p_org,p_site,p_event,p_action,p_payload);
 when 'attendance_decide' then
  result:=grillad_private.attendance_correct(p_org,p_site,p_event,p_action,p_payload);
 when 'dimension_target' then
  d:=(p_payload->>'day')::date;n:=(p_payload->>'amount')::bigint;label:=p_payload->>'kind';reason:=btrim(p_payload->>'reason');
  if d is null or n is null or n not between 0 and 1000000000 or label is null or label not in ('seller','family','item') or reason is null or length(reason) not between 1 and 300 then raise exception 'GRILLAD_TARGET_INPUT' using errcode='22023';end if;
  if label='family' then
   if coalesce(p_payload->>'subject','') not in ('Porc','Poulet','Poisson','Brochettes','Omelettes') then raise exception 'GRILLAD_TARGET_SUBJECT' using errcode='22023';end if;
  elsif label='item' then
   if not exists(select 1 from grillad_private.items i where i.id=(p_payload->>'subject')::uuid and i.org=p_org and i.site=p_site and i.active) then raise exception 'GRILLAD_TARGET_SUBJECT' using errcode='42501';end if;
  else
   if not exists(select 1 from famille_core.memberships m join famille_core.role_assignments a on a.membership_id=m.id and a.app_id=m.app_id and a.organization_id=m.organization_id join famille_core.client_app_access ca on ca.user_id=m.user_id and ca.app_id=m.app_id and ca.status='granted' where m.user_id=(p_payload->>'subject')::uuid and m.organization_id=p_org and m.app_id=famille_core.current_app_id() and m.status='active' and a.status='active' and a.starts_at<=now() and (a.expires_at is null or a.expires_at>now()) and a.location_id=p_site and a.role_code='seller') then raise exception 'GRILLAD_TARGET_SUBJECT' using errcode='42501';end if;
  end if;
  insert into grillad_private.dimension_targets(org,site,day,kind,subject,amount,changed_by) values(p_org,p_site,d,label,case when label='family' then p_payload->>'subject' else ((p_payload->>'subject')::uuid)::text end,n,u) on conflict(org,site,day,kind,subject) do update set amount=excluded.amount,changed_by=excluded.changed_by,changed_at=now();
  result:=jsonb_build_object('day',d,'kind',label,'subject',p_payload->>'subject','amount',n);
 when 'target' then
  d:=(p_payload->>'day')::date;n:=(p_payload->>'amount')::bigint;
  if d is null or n is null or n not between 0 and 1000000000 then raise exception 'GRILLAD_TARGET' using errcode='22023';end if;
  insert into grillad_private.targets values(p_org,p_site,d,n) on conflict(org,site,day) do update set amount=excluded.amount;
  result:=jsonb_build_object('day',d,'amount',n);
 else raise exception 'GRILLAD_ACTION' using errcode='22023';
 end case;
 insert into grillad_private.events values(p_org,p_site,p_event,u,p_action,p_payload,result,now());
 return result;
end $$;
-- Read only own site; seller gets no costs, expenses, manager totals, or other sellers' sales.
create function grillad_private.snapshot(p_org uuid,p_site uuid,p_from date,p_to date)
returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text;u uuid:=auth.uid();v_items jsonb;v_sales jsonb;v_finance jsonb;v_cash jsonb;v_expenses jsonb;v_forecasts jsonb;v_target bigint;v_notices jsonb;v_inactive_items jsonb;v_cash_history jsonb;v_adjustments jsonb;v_dimensions jsonb;v_receipts jsonb;v_purchases jsonb;
begin
 r:=grillad_private.scope(p_org,p_site);
 if p_from is null or p_to is null or p_to<p_from or p_to-p_from>366 then raise exception 'GRILLAD_PERIOD' using errcode='22023';end if;
 select coalesce(jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'family',i.family,'price',i.price,'prepared',i.prepared-i.adjustment_net,'adjustment_net',i.adjustment_net,'sold',i.sold,'remaining',i.prepared-i.sold-i.connect_reserved)||case when r='seller' then '{}'::jsonb else jsonb_build_object('cost',i.cost,'cost_basis',i.cost_basis,'cost_components',i.cost_components,'cost_batch_units',i.cost_batch_units,'cost_quality',case when i.cost is null then 'incomplete' else 'estimated' end) end order by i.name),'[]'::jsonb) into v_items from grillad_private.items i where org=p_org and site=p_site and active;
 select coalesce(jsonb_agg(jsonb_build_object('id',s.id,'item',s.item,'qty',s.qty,'total',s.total,'actor',s.actor,'at',s.created_at,'cancelled',s.cancelled_at is not null,'source',s.source,'direct_order',s.direct_order) order by s.created_at desc),'[]'::jsonb) into v_sales from (select * from grillad_private.sales where org=p_org and site=p_site and (r<>'seller' or actor=u) and (created_at at time zone 'Africa/Douala')::date between p_from and p_to order by created_at desc limit 200) s;
 if r<>'seller' then
 select coalesce(jsonb_agg(to_jsonb(a) order by a.created_at desc),'[]'::jsonb) into v_adjustments from (select id,item,delta,reason,actor,created_at from grillad_private.stock_adjustments where org=p_org and site=p_site and (created_at at time zone 'Africa/Douala')::date between p_from and p_to order by created_at desc limit 200) a;
 select coalesce(jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'family',i.family,'price',i.price) order by i.name),'[]'::jsonb) into v_inactive_items from grillad_private.items i where i.org=p_org and i.site=p_site and not i.active;
 select coalesce(jsonb_agg(to_jsonb(h) order by h.closed_at desc),'[]'::jsonb) into v_cash_history from (select c.id,c.opened_at,c.closed_at,c.opening,c.expected,c.counted,c.counted-c.expected as difference,c.close_reason,coalesce((select cr.proposed_count from grillad_private.cash_recounts cr where cr.cash=c.id and cr.status='approved'),c.counted) as reviewed_counted,coalesce((select cr.proposed_count from grillad_private.cash_recounts cr where cr.cash=c.id and cr.status='approved'),c.counted)-c.expected as reviewed_difference,coalesce((select jsonb_agg(jsonb_build_object('id',cr.id,'requester',cr.requester,'proposed_count',cr.proposed_count,'reason',cr.reason,'status',cr.status,'decision_reason',cr.decision_reason) order by cr.created_at desc) from grillad_private.cash_recounts cr where cr.cash=c.id),'[]'::jsonb) as recounts from grillad_private.cash c where c.org=p_org and c.site=p_site and c.closed_at is not null and (c.closed_at at time zone 'Africa/Douala')::date between p_from and p_to order by c.closed_at desc limit 200) h;
 select jsonb_build_object('ca',coalesce(sum(total),0),'encaissements',(select coalesce(sum(amount),0) from grillad_private.cash_receipts where org=p_org and site=p_site and reversed_at is null and (recorded_at at time zone 'Africa/Douala')::date between p_from and p_to),'sales_count',count(distinct (site,coalesce(direct_order,id))) filter(where source='direct')+count(distinct connect_order) filter(where source='connect'),'direct_ca',coalesce(sum(total) filter(where source='direct'),0),'connect_ca',coalesce(sum(total) filter(where source='connect'),0),'cost',case when count(*) filter(where cost is null)>0 then null else coalesce(sum(qty*cost),0) end,'charges',(select coalesce(sum(value),0) from grillad_private.expenses where org=p_org and site=p_site and cancelled_at is null and (created_at at time zone 'Africa/Douala')::date between p_from and p_to)) into v_finance from grillad_private.sales where org=p_org and site=p_site and cancelled_at is null and (created_at at time zone 'Africa/Douala')::date between p_from and p_to;
 select jsonb_build_object('id',c.id,'opening',c.opening,'expected',c.opening+coalesce((select sum(amount) from grillad_private.cash_receipts where cash=c.id and reversed_at is null),0)-coalesce((select sum(value) from grillad_private.expenses where cash=c.id and cancelled_at is null),0)) into v_cash from grillad_private.cash c where org=p_org and site=p_site and closed_at is null;
 select coalesce(jsonb_agg(to_jsonb(e) order by e.created_at desc),'[]'::jsonb) into v_expenses from (select id,label,value,cash,actor,category,receipt_reference,case when cancelled_at is null then 'paid' else 'cancelled' end status,created_at,cancelled_at,cancelled_by,cancel_reason from grillad_private.expenses where org=p_org and site=p_site and (created_at at time zone 'Africa/Douala')::date between p_from and p_to order by created_at desc limit 200) e;
 select coalesce(jsonb_agg(to_jsonb(q) order by q.recorded_at desc),'[]'::jsonb) into v_receipts from (select id,source,amount,method,cash,actor,recorded_at,reversed_at,reverse_reason from grillad_private.cash_receipts where org=p_org and site=p_site and (recorded_at at time zone 'Africa/Douala')::date between p_from and p_to order by recorded_at desc limit 200) q;
 if r<>'seller' then select coalesce(jsonb_agg(to_jsonb(q) order by q.received_at desc),'[]'::jsonb) into v_purchases from (select id,supplier,input_name,unit,quantity,amount,round(amount/quantity,2) unit_cost_estimate,actor,receipt_reference,received_at,cancelled_at,cancel_reason from grillad_private.purchases where org=p_org and site=p_site and (received_at at time zone 'Africa/Douala')::date between p_from and p_to order by received_at desc limit 200)q;end if;
 select amount into v_target from grillad_private.targets where org=p_org and site=p_site and day=p_to;
 select coalesce(jsonb_agg(jsonb_build_object('kind',t.kind,'subject',t.subject,'day',t.day,'amount',t.amount,'actual',coalesce(a.actual,0),'label',case when t.kind='item' then coalesce((select i.name from grillad_private.items i where i.org=p_org and i.site=p_site and i.id::text=t.subject),t.subject) else t.subject end) order by t.kind,t.subject),'[]'::jsonb) into v_dimensions from grillad_private.dimension_targets t left join lateral(select sum(s.total) actual from grillad_private.sales s join grillad_private.items i on i.id=s.item and i.org=s.org and i.site=s.site where s.org=t.org and s.site=t.site and s.cancelled_at is null and (s.created_at at time zone 'Africa/Douala')::date=t.day and ((t.kind='item' and s.item::text=t.subject) or (t.kind='family' and i.family=t.subject) or (t.kind='seller' and s.actor::text=t.subject))) a on true where t.org=p_org and t.site=p_site and t.day=p_to;
 select coalesce(jsonb_agg(jsonb_build_object('item',i.id,'name',i.name,'quantity',case when d.observed>=3 then ceil(d.mean)::bigint else null end,'days',d.observed)),'[]'::jsonb) into v_forecasts
 from grillad_private.items i cross join lateral (select count(*) observed,avg(q) mean from (select sum(s.qty) q from grillad_private.sales s where s.org=p_org and s.site=p_site and s.item=i.id and s.cancelled_at is null and (s.created_at at time zone 'Africa/Douala')::date<(now() at time zone 'Africa/Douala')::date and (s.created_at at time zone 'Africa/Douala')::date>=(now() at time zone 'Africa/Douala')::date-7 group by (s.created_at at time zone 'Africa/Douala')::date) daily) d
 where i.org=p_org and i.site=p_site and i.active;
 select coalesce(jsonb_agg(z),'[]'::jsonb) into v_notices from (select 'stock:'||id id,name||' : quantité épuisée' text from grillad_private.items where org=p_org and site=p_site and active and prepared=sold+connect_reserved union all select 'cash:'||id,'Écart de caisse à vérifier' from grillad_private.cash where org=p_org and site=p_site and closed_at is not null and counted<>expected and (closed_at at time zone 'Africa/Douala')::date=p_to) z;
 else select jsonb_build_object('id',c.id) into v_cash from grillad_private.cash c where org=p_org and site=p_site and closed_at is null;
 end if;
 return jsonb_build_object('role',r,'items',v_items,'sales',v_sales,'finance',v_finance,'cash',v_cash,'cash_receipts',coalesce(v_receipts,'[]'::jsonb),'purchases',coalesce(v_purchases,'[]'::jsonb),'cash_history',coalesce(v_cash_history,'[]'::jsonb),'inactive_items',coalesce(v_inactive_items,'[]'::jsonb),'stock_adjustments',coalesce(v_adjustments,'[]'::jsonb),'expenses',coalesce(v_expenses,'[]'::jsonb),'forecasts',coalesce(v_forecasts,'[]'::jsonb),'notices',coalesce(v_notices,'[]'::jsonb),'target',v_target,'dimension_targets',coalesce(v_dimensions,'[]'::jsonb),'from',p_from,'to',p_to,'generated_at',now());
end $$;
-- Server-derived workspace list. No arbitrary organization/site values from login.
create function grillad_private.workspace() returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare s record;r text;out jsonb:='[]'::jsonb;
begin
 if auth.uid() is null or not exists(select 1 from famille_core.applications where code='grillad' and id=famille_core.current_app_id()) then raise exception 'GRILLAD_SCOPE' using errcode='42501';end if;
 for s in select e.org,e.site,l.name,o.legal_name from grillad_private.enabled_sites e join famille_core.locations l on l.id=e.site and l.organization_id=e.org join famille_core.organizations o on o.id=e.org where e.enabled and exists(select 1 from famille_core.memberships m where m.user_id=auth.uid() and m.organization_id=e.org and m.app_id=famille_core.current_app_id() and m.status='active') order by l.name,e.site loop
  begin r:=grillad_private.scope(s.org,s.site);out:=out||jsonb_build_array(jsonb_build_object('org',s.org,'site',s.site,'name',s.name,'organization',s.legal_name,'role',r));exception when insufficient_privilege then null;end;
 end loop;
 return out;
end $$;
create function public.grillad_workspace() returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.workspace()$$;
-- Explicit narrow public RPCs are invoker wrappers. All authorization lives inside private functions.
create function public.grillad_action(p_org uuid,p_site uuid,p_event uuid,p_action text,p_payload jsonb)
returns jsonb language sql security invoker set search_path=pg_catalog as $$select grillad_private.run(p_org,p_site,p_event,p_action,p_payload)$$;
create function public.grillad_snapshot(p_org uuid,p_site uuid,p_from date,p_to date)
returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.snapshot(p_org,p_site,p_from,p_to)$$;
revoke all on all functions in schema grillad_private from public,anon,authenticated;
grant usage on schema grillad_private to authenticated;
grant execute on function grillad_private.workspace() to authenticated;
revoke all on function public.grillad_workspace() from public,anon,authenticated;
grant execute on function public.grillad_workspace() to authenticated;
grant execute on function grillad_private.run(uuid,uuid,uuid,text,jsonb),grillad_private.snapshot(uuid,uuid,date,date) to authenticated;
revoke all on function public.grillad_action(uuid,uuid,uuid,text,jsonb),public.grillad_snapshot(uuid,uuid,date,date) from public,anon,authenticated;
grant execute on function public.grillad_action(uuid,uuid,uuid,text,jsonb),public.grillad_snapshot(uuid,uuid,date,date) to authenticated;
-- Complete direct-sale receipt, independent of the 200-row history window.
create function grillad_private.receipt(p_org uuid,p_site uuid,p_sale uuid) returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text; u uuid:=auth.uid(); out jsonb;
begin
 r:=grillad_private.scope(p_org,p_site);
 select jsonb_build_object('id',p_sale,'organization',o.legal_name,'site',l.name,
 'at',min(s.created_at),'currency','FCFA','cancelled',bool_or(s.cancelled_at is not null),
 'total',sum(s.total),'net_total',coalesce(sum(s.total) filter(where s.cancelled_at is null),0),
 'lines',jsonb_agg(jsonb_build_object('name',i.name,'qty',s.qty,'price',s.price,'total',s.total) order by s.id))
 into out from grillad_private.sales s join grillad_private.items i on i.id=s.item and i.org=s.org and i.site=s.site
 join famille_core.locations l on l.id=s.site and l.organization_id=s.org
 join famille_core.organizations o on o.id=s.org
 where s.org=p_org and s.site=p_site and s.source='direct' and coalesce(s.direct_order,s.id)=p_sale
 and (r<>'seller' or s.actor=u) group by o.legal_name,l.name;
 if out is null then raise exception 'GRILLAD_RECEIPT' using errcode='42501';end if;
 return out||jsonb_build_object('cash_declaration',(select jsonb_build_object('method',c.method,'amount',c.amount,'net',case when c.reversed_at is null then c.amount else 0 end,'reversed',c.reversed_at is not null) from grillad_private.cash_receipts c where c.org=p_org and c.site=p_site and c.source='direct' and c.id=p_sale and (r<>'seller' or c.actor=u)));
end $$;
create function public.grillad_receipt(p_org uuid,p_site uuid,p_sale uuid) returns jsonb
language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.receipt(p_org,p_site,p_sale)$$;
revoke all on function grillad_private.receipt(uuid,uuid,uuid),public.grillad_receipt(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function grillad_private.receipt(uuid,uuid,uuid),public.grillad_receipt(uuid,uuid,uuid) to authenticated;


-- source supabase/drafts/grillad_attendance_v1.sql blob 5ace1306d37410264e294381443407370ecfcd61
-- Candidate: private attendance proof, no continuous tracking, no production activation.

create table grillad_private.attendance_policy(
 org uuid not null,site uuid not null,enabled boolean not null default false,
 latitude double precision not null check(latitude between -90 and 90),longitude double precision not null check(longitude between -180 and 180),
 radius_m integer not null check(radius_m between 1 and 10000),max_accuracy_m integer not null check(max_accuracy_m between 1 and 1000),
 max_age_seconds integer not null check(max_age_seconds between 30 and 300),photo_retention_days integer not null check(photo_retention_days between 1 and 365),
 primary key(org,site),foreign key(org,site) references grillad_private.enabled_sites(org,site)
);
create table grillad_private.attendance(
 id uuid primary key,org uuid not null,site uuid not null,actor uuid not null,
 kind text not null check(kind in ('arrival','departure','departure_without_arrival')),captured_at timestamptz not null,received_at timestamptz not null default now(),
 latitude double precision not null,longitude double precision not null,accuracy double precision not null,
 photo bytea,photo_hash text not null,photo_until timestamptz not null,paired_arrival uuid references grillad_private.attendance(id),
 foreign key(org,site) references grillad_private.enabled_sites(org,site),
 check((kind='departure')=(paired_arrival is not null))
);
-- Approved regularization is distinct from captured evidence; no synthetic GPS or photo.
create table grillad_private.attendance_corrections(
 id uuid primary key,org uuid not null,site uuid not null,departure uuid not null references grillad_private.attendance(id),
 requester uuid not null,proposed_seconds bigint not null check(proposed_seconds>=0),reason text not null check(length(reason) between 1 and 300),
 requested_at timestamptz not null default now(),status text not null default 'pending' check(status in ('pending','approved','rejected')),
 decided_by uuid,decided_at timestamptz,decision_reason text,decision_event uuid,
 foreign key(org,site) references grillad_private.enabled_sites(org,site),
 check((status='pending' and decided_by is null and decided_at is null and decision_reason is null and decision_event is null) or
 (status in ('approved','rejected') and decided_by is not null and decided_by<>requester and decided_at is not null and decision_reason is not null and decision_event is not null))
);
create unique index grillad_pending_attendance_correction on grillad_private.attendance_corrections(departure) where status in ('pending','approved');
alter table grillad_private.attendance_corrections enable row level security;
revoke all on grillad_private.attendance_corrections from public,anon,authenticated;
-- Manual close of a proved arrival; never creates a photographic/GPS departure.
create table grillad_private.missing_departures(
 id uuid primary key,org uuid not null,site uuid not null,arrival uuid not null references grillad_private.attendance(id),
 requester uuid not null,proposed_at timestamptz not null,seconds bigint not null check(seconds>0),reason text not null check(length(reason) between 1 and 300),requested_at timestamptz not null default now(),
 status text not null default 'pending' check(status in ('pending','approved','rejected')),decided_by uuid,decided_at timestamptz,decision_reason text,
 foreign key(org,site) references grillad_private.enabled_sites(org,site),
 check((status='pending' and decided_by is null and decided_at is null and decision_reason is null) or (status<>'pending' and decided_by is not null and decided_by<>requester and decided_at is not null and decision_reason is not null)));
create unique index grillad_missing_departure_one on grillad_private.missing_departures(arrival) where status in ('pending','approved');
alter table grillad_private.missing_departures enable row level security;
revoke all on grillad_private.missing_departures from public,anon,authenticated;
create table grillad_private.missing_arrivals(
 id uuid primary key,org uuid not null,site uuid not null,departure uuid not null references grillad_private.attendance(id),
 requester uuid not null,proposed_at timestamptz not null,seconds bigint not null check(seconds>0),reason text not null check(length(reason) between 1 and 300),requested_at timestamptz not null default now(),
 status text not null default 'pending' check(status in ('pending','approved','rejected')),decided_by uuid,decided_at timestamptz,decision_reason text,
 foreign key(org,site) references grillad_private.enabled_sites(org,site),
 check((status='pending' and decided_by is null and decided_at is null and decision_reason is null) or (status<>'pending' and decided_by is not null and decided_by<>requester and decided_at is not null and decision_reason is not null)));
create unique index grillad_missing_arrival_one on grillad_private.missing_arrivals(departure) where status in ('pending','approved');
alter table grillad_private.missing_arrivals enable row level security;
revoke all on grillad_private.missing_arrivals from public,anon,authenticated;
create unique index grillad_attendance_pair on grillad_private.attendance(paired_arrival) where paired_arrival is not null;
create index grillad_attendance_actor on grillad_private.attendance(org,actor,captured_at desc);
alter table grillad_private.attendance_policy enable row level security;
alter table grillad_private.attendance enable row level security;
revoke all on grillad_private.attendance_policy,grillad_private.attendance from public,anon,authenticated;
create function grillad_private.attendance_status(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text;enabled boolean;out jsonb;corrections jsonb;missing jsonb;missing_arrival jsonb;settings jsonb;
begin
 r:=grillad_private.scope(p_org,p_site);
 select p.enabled into enabled from grillad_private.attendance_policy p where org=p_org and site=p_site;
 if r='owner' then select to_jsonb(p)-'org'-'site' into settings from grillad_private.attendance_policy p where org=p_org and site=p_site;end if;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.captured_at desc),'[]'::jsonb) into out from (
 select a.id,a.actor,a.kind,a.captured_at,a.received_at,a.paired_arrival,a.photo is not null and a.photo_until>now() as photo_available,
 (a.kind='arrival' and not exists(select 1 from grillad_private.attendance d where d.paired_arrival=a.id) and not exists(select 1 from grillad_private.missing_departures m where m.arrival=a.id and m.status='approved')) as open_arrival,
 case when a.kind='departure' then extract(epoch from a.captured_at-b.captured_at)::bigint else null end as duration_seconds,
 case when a.kind='departure' then coalesce(c.proposed_seconds,extract(epoch from a.captured_at-b.captured_at)::bigint) else null end as effective_duration_seconds
 from grillad_private.attendance a left join grillad_private.attendance b on b.id=a.paired_arrival left join grillad_private.attendance_corrections c on c.departure=a.id and c.org=a.org and c.site=a.site and c.status='approved'
 where a.org=p_org and a.site=p_site and (r in ('owner','manager') or a.actor=auth.uid()) order by a.captured_at desc limit 100) x;
 select coalesce(jsonb_agg(to_jsonb(c) order by c.requested_at desc),'[]'::jsonb) into corrections from (select id,departure,requester,proposed_seconds,reason,requested_at,status,decided_by,decided_at,decision_reason from grillad_private.attendance_corrections where org=p_org and site=p_site and (r in ('owner','manager') or requester=auth.uid()) order by requested_at desc limit 100)c;
 select coalesce(jsonb_agg(to_jsonb(m) order by m.requested_at desc),'[]'::jsonb) into missing from (select id,arrival,requester,proposed_at,seconds,reason,requested_at,status,decided_by,decided_at,decision_reason from grillad_private.missing_departures where org=p_org and site=p_site and (r in ('owner','manager') or requester=auth.uid()) order by requested_at desc limit 100)m;
 select coalesce(jsonb_agg(to_jsonb(m) order by m.requested_at desc),'[]'::jsonb) into missing_arrival from (select id,departure,requester,proposed_at,seconds,reason,requested_at,status,decided_by,decided_at,decision_reason from grillad_private.missing_arrivals where org=p_org and site=p_site and (r in ('owner','manager') or requester=auth.uid()) order by requested_at desc limit 100)m;
 return jsonb_build_object('enabled',coalesce(enabled,false),'history',out,'corrections',corrections,'missing_departures',missing,'missing_arrivals',missing_arrival,'settings',settings);
end $$;
create function grillad_private.attendance_capture(p_org uuid,p_site uuid,p_event uuid,p_kind text,p_at timestamptz,p_lat double precision,p_lon double precision,p_accuracy double precision,p_photo text)
returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare r text;u uuid:=auth.uid();policy grillad_private.attendance_policy%rowtype;old grillad_private.attendance%rowtype;arrival grillad_private.attendance%rowtype;bytes bytea;h text;distance double precision;
begin
 r:=grillad_private.scope(p_org,p_site);
 if p_event is null or p_kind is null or p_kind not in ('arrival','departure','departure_without_arrival') or p_at is null or p_lat is null or p_lon is null or p_accuracy is null or not(p_lat between -90 and 90) or not(p_lon between -180 and 180) or not(p_accuracy>0 and p_accuracy<=1000) or p_photo is null or length(p_photo)>480000 then raise exception 'GRILLAD_PROOF' using errcode='22023';end if;
 bytes:=decode(p_photo,'base64');if octet_length(bytes) not between 16 and 350000 or substring(bytes from 1 for 3)<>decode('ffd8ff','hex') or substring(bytes from octet_length(bytes)-1 for 2)<>decode('ffd9','hex') then raise exception 'GRILLAD_PHOTO' using errcode='22023';end if;
 h:=encode(sha256(bytes),'hex');
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text,0));
 r:=grillad_private.scope(p_org,p_site);
 perform pg_advisory_xact_lock(hashtextextended('grillad-attendance:'||p_org::text||':'||u::text,0));
 select * into old from grillad_private.attendance where id=p_event;
 if found then
  if old.org<>p_org or old.site<>p_site or old.actor<>u or old.kind<>p_kind or old.captured_at<>p_at or old.latitude<>p_lat or old.longitude<>p_lon or old.accuracy<>p_accuracy or old.photo_hash<>h then raise exception 'GRILLAD_REPLAY_CONFLICT' using errcode='22023';end if;
  return jsonb_build_object('id',old.id,'confirmed',true,'kind',old.kind);
 end if;
 select * into policy from grillad_private.attendance_policy where org=p_org and site=p_site and enabled;
 if not found then raise exception 'GRILLAD_ATTENDANCE_DISABLED' using errcode='42501';end if;
 if p_at>now()+interval '10 seconds' or p_at<now()-make_interval(secs=>policy.max_age_seconds) or p_accuracy>policy.max_accuracy_m then raise exception 'GRILLAD_STALE_OR_IMPRECISE' using errcode='22023';end if;
 distance:=6371000*2*asin(least(1,sqrt(power(sin(radians(p_lat-policy.latitude)/2),2)+cos(radians(policy.latitude))*cos(radians(p_lat))*power(sin(radians(p_lon-policy.longitude)/2),2))));
 if distance+p_accuracy>policy.radius_m then raise exception 'GRILLAD_OUTSIDE_SITE' using errcode='22023';end if;
 if exists(select 1 from grillad_private.attendance where org=p_org and actor=u and photo_hash=h) then raise exception 'GRILLAD_PHOTO_REUSED' using errcode='22023';end if;
 select a.* into arrival from grillad_private.attendance a where a.org=p_org and a.actor=u and a.kind='arrival' and not exists(select 1 from grillad_private.attendance b where b.paired_arrival=a.id) and not exists(select 1 from grillad_private.missing_departures m where m.arrival=a.id and m.status='approved') order by a.captured_at desc limit 1;
 if p_kind='arrival' and (exists(select 1 from grillad_private.attendance d where d.org=p_org and d.actor=u and d.kind in ('departure','departure_without_arrival') and d.captured_at>=p_at) or exists(select 1 from grillad_private.missing_departures m where m.org=p_org and m.requester=u and m.status='approved' and m.proposed_at>=p_at)) then raise exception 'GRILLAD_OVERLAP' using errcode='22023';end if;
 if p_kind='arrival' and arrival.id is not null then raise exception 'GRILLAD_ALREADY_PRESENT' using errcode='22023';end if;
 if p_kind='departure_without_arrival' and (arrival.id is not null or exists(select 1 from grillad_private.attendance d where d.org=p_org and d.actor=u and d.captured_at>=p_at) or exists(select 1 from grillad_private.missing_departures m where m.org=p_org and m.requester=u and m.status='approved' and m.proposed_at>=p_at)) then raise exception 'GRILLAD_OVERLAP' using errcode='22023';end if;
 if p_kind='departure' and (arrival.id is null or arrival.site<>p_site or p_at<=arrival.captured_at) then raise exception 'GRILLAD_NO_ARRIVAL' using errcode='22023';end if;
 insert into grillad_private.attendance(id,org,site,actor,kind,captured_at,latitude,longitude,accuracy,photo,photo_hash,photo_until,paired_arrival)
 values(p_event,p_org,p_site,u,p_kind,p_at,p_lat,p_lon,p_accuracy,bytes,h,now()+make_interval(days=>policy.photo_retention_days),case when p_kind='departure' then arrival.id else null end);
 return jsonb_build_object('id',p_event,'confirmed',true,'kind',p_kind);
end $$;
-- No public direct table access, and no photos or coordinates in routine lists.
create table grillad_private.attendance_photo_access(id bigint generated always as identity primary key,org uuid not null,site uuid not null,proof_id uuid not null references grillad_private.attendance(id),viewer uuid not null,viewed_at timestamptz not null default now(),foreign key(org,site) references grillad_private.enabled_sites(org,site));
alter table grillad_private.attendance_photo_access enable row level security;
revoke all on grillad_private.attendance_photo_access from public,anon,authenticated;
create function grillad_private.attendance_photo(p_org uuid,p_site uuid,p_id uuid) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare r text;proof grillad_private.attendance%rowtype;
begin
 r:=grillad_private.scope(p_org,p_site);
 select * into proof from grillad_private.attendance where id=p_id and org=p_org and site=p_site and photo_until>now() and photo is not null and (r in ('owner','manager') or actor=auth.uid());
 if not found then raise exception 'GRILLAD_PROOF_DENIED' using errcode='42501';end if;
 insert into grillad_private.attendance_photo_access(org,site,proof_id,viewer) values(p_org,p_site,proof.id,auth.uid());
 return jsonb_build_object('id',proof.id,'jpeg',encode(proof.photo,'base64'));
end $$;
create function grillad_private.purge_attendance_photos() returns bigint language plpgsql security definer set search_path=pg_catalog as $$
declare n bigint;begin update grillad_private.attendance set photo=null where photo is not null and photo_until<=now();get diagnostics n=row_count;return n;end $$;
create function public.grillad_attendance_status(p_org uuid,p_site uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.attendance_status(p_org,p_site)$$;
create function public.grillad_attendance_capture(p_org uuid,p_site uuid,p_event uuid,p_kind text,p_at timestamptz,p_lat double precision,p_lon double precision,p_accuracy double precision,p_photo text) returns jsonb language sql security invoker set search_path=pg_catalog as $$select grillad_private.attendance_capture(p_org,p_site,p_event,p_kind,p_at,p_lat,p_lon,p_accuracy,p_photo)$$;
-- Explicit audited photo access; caller scope is enforced before returning bytes.
create function public.grillad_attendance_photo(p_org uuid,p_site uuid,p_id uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $$select grillad_private.attendance_photo(p_org,p_site,p_id)$$;
revoke all on function public.grillad_attendance_photo(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.grillad_attendance_photo(uuid,uuid,uuid) to authenticated;
revoke all on function grillad_private.attendance_status(uuid,uuid),grillad_private.attendance_capture(uuid,uuid,uuid,text,timestamptz,double precision,double precision,double precision,text),grillad_private.attendance_photo(uuid,uuid,uuid),grillad_private.purge_attendance_photos() from public,anon,authenticated;
grant execute on function grillad_private.attendance_status(uuid,uuid),grillad_private.attendance_capture(uuid,uuid,uuid,text,timestamptz,double precision,double precision,double precision,text),grillad_private.attendance_photo(uuid,uuid,uuid) to authenticated;
revoke all on function public.grillad_attendance_status(uuid,uuid),public.grillad_attendance_capture(uuid,uuid,uuid,text,timestamptz,double precision,double precision,double precision,text) from public,anon,authenticated;
grant execute on function public.grillad_attendance_status(uuid,uuid),public.grillad_attendance_capture(uuid,uuid,uuid,text,timestamptz,double precision,double precision,double precision,text) to authenticated;
create function grillad_private.attendance_correct(p_org uuid,p_site uuid,p_event uuid,p_action text,p_payload jsonb)
returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare r text;u uuid:=auth.uid();dep grillad_private.attendance%rowtype;arr grillad_private.attendance%rowtype;c grillad_private.attendance_corrections%rowtype;seconds bigint;why text;decision text;
begin
 r:=grillad_private.scope(p_org,p_site);
 why:=btrim(p_payload->>'reason');if why is null or length(why) not between 1 and 300 then raise exception 'GRILLAD_REASON' using errcode='22023';end if;
 if p_action='attendance_request' then
  select * into dep from grillad_private.attendance where id=(p_payload->>'departure')::uuid and org=p_org and site=p_site and kind='departure' and actor=u;
  if not found then raise exception 'GRILLAD_PROOF_DENIED' using errcode='42501';end if;
  select * into arr from grillad_private.attendance where id=dep.paired_arrival and org=p_org and site=p_site and actor=u and kind='arrival';
  if not found then raise exception 'GRILLAD_PROOF_DENIED' using errcode='42501';end if;
  seconds:=(p_payload->>'seconds')::bigint;
  -- Conservative candidate: only reduce a closed, confirmed interval; no missing-punch or extension fabricated.
  if seconds is null or seconds<0 or seconds>=extract(epoch from dep.captured_at-arr.captured_at)::bigint then raise exception 'GRILLAD_CORRECTION_DURATION' using errcode='22023';end if;
  if exists(select 1 from grillad_private.attendance_corrections where departure=dep.id and status in ('pending','approved')) then raise exception 'GRILLAD_CORRECTION_EXISTS' using errcode='22023';end if;
  insert into grillad_private.attendance_corrections(id,org,site,departure,requester,proposed_seconds,reason) values(p_event,p_org,p_site,dep.id,u,seconds,why);
  return jsonb_build_object('id',p_event,'status','pending','proposed_seconds',seconds);
 elsif p_action='attendance_decide' then
  if r not in ('owner','manager') then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
  decision:=p_payload->>'decision';if decision is null or decision not in ('approved','rejected') then raise exception 'GRILLAD_CORRECTION_DECISION' using errcode='22023';end if;
  select * into c from grillad_private.attendance_corrections where id=(p_payload->>'request')::uuid and org=p_org and site=p_site for update;
  if not found or c.requester=u then raise exception 'GRILLAD_CORRECTION_DENIED' using errcode='42501';end if;
  if c.status<>'pending' then raise exception 'GRILLAD_CORRECTION_CLOSED' using errcode='22023';end if;
  update grillad_private.attendance_corrections set status=decision,decided_by=u,decided_at=now(),decision_reason=why,decision_event=p_event where id=c.id;
  return jsonb_build_object('id',c.id,'status',decision,'proposed_seconds',c.proposed_seconds);
 else raise exception 'GRILLAD_ACTION' using errcode='22023';end if;
end $$;
-- Called only inside the already scoped, locked and idempotent business RPC.
revoke all on function grillad_private.attendance_correct(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;

create function grillad_private.missing_departure(p_org uuid,p_site uuid,p_event uuid,p_action text,p_payload jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare r text;u uuid:=auth.uid();a grillad_private.attendance%rowtype;m grillad_private.missing_departures%rowtype;duration bigint;why text;decision text;end_at timestamptz;
begin
 r:=grillad_private.scope(p_org,p_site);why:=btrim(p_payload->>'reason');
 if why is null or length(why) not between 1 and 300 then raise exception 'GRILLAD_REASON' using errcode='22023';end if;
 if p_action='missing_departure_request' then
  perform pg_advisory_xact_lock(hashtextextended('grillad-attendance:'||p_org::text||':'||u::text,0));
  select * into a from grillad_private.attendance where id=(p_payload->>'arrival')::uuid and org=p_org and site=p_site and actor=u and kind='arrival';
  if not found then raise exception 'GRILLAD_PROOF_DENIED' using errcode='42501';end if;
  duration:=(p_payload->>'seconds')::bigint;
  if duration is null or duration<=0 or duration>extract(epoch from now()-a.captured_at) then raise exception 'GRILLAD_MANUAL_TIME' using errcode='22023';end if;
  end_at:=a.captured_at+make_interval(secs=>duration::double precision);
  if exists(select 1 from grillad_private.attendance where paired_arrival=a.id) or exists(select 1 from grillad_private.missing_departures where arrival=a.id and status in ('pending','approved')) then raise exception 'GRILLAD_ARRIVAL_ALREADY_CLOSED_OR_PENDING' using errcode='22023';end if;
  insert into grillad_private.missing_departures(id,org,site,arrival,requester,proposed_at,seconds,reason) values(p_event,p_org,p_site,a.id,u,end_at,duration,why);
  return jsonb_build_object('id',p_event,'status','pending','source','manual');
 elsif p_action='missing_departure_decide' then
  if r not in ('owner','manager') then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
  decision:=p_payload->>'decision';if decision is null or decision not in ('approved','rejected') then raise exception 'GRILLAD_DECISION' using errcode='22023';end if;
  select * into m from grillad_private.missing_departures where id=(p_payload->>'request')::uuid and org=p_org and site=p_site;
  if not found or m.requester=u then raise exception 'GRILLAD_CORRECTION_DENIED' using errcode='42501';end if;
  perform pg_advisory_xact_lock(hashtextextended('grillad-attendance:'||p_org::text||':'||m.requester::text,0));
  select * into m from grillad_private.missing_departures where id=m.id for update;
  if m.status<>'pending' then raise exception 'GRILLAD_CORRECTION_CLOSED' using errcode='22023';end if;
  if decision='approved' and exists(select 1 from grillad_private.attendance where paired_arrival=m.arrival) then raise exception 'GRILLAD_ARRIVAL_ALREADY_CLOSED' using errcode='22023';end if;
  update grillad_private.missing_departures set status=decision,decided_by=u,decided_at=now(),decision_reason=why where id=m.id;
  return jsonb_build_object('id',m.id,'status',decision,'source','manual');
 else raise exception 'GRILLAD_ACTION' using errcode='22023';end if;
end $$;
revoke all on function grillad_private.missing_departure(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;

-- The departure proof remains real; the missing arrival is a separately approved declaration.
create function grillad_private.missing_arrival(p_org uuid,p_site uuid,p_event uuid,p_action text,p_payload jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare r text;u uuid:=auth.uid();dep grillad_private.attendance%rowtype;m grillad_private.missing_arrivals%rowtype;duration bigint;why text;decision text;start_at timestamptz;subject uuid;
begin
 r:=grillad_private.scope(p_org,p_site);why:=btrim(p_payload->>'reason');
 if why is null or length(why) not between 1 and 300 then raise exception 'GRILLAD_REASON' using errcode='22023';end if;
 if p_action='missing_arrival_request' then
  subject:=u;
  select * into dep from grillad_private.attendance where id=(p_payload->>'departure')::uuid and org=p_org and site=p_site and actor=u and kind='departure_without_arrival';
  if not found then raise exception 'GRILLAD_PROOF_DENIED' using errcode='42501';end if;
  duration:=(p_payload->>'seconds')::bigint;
  if duration is null or duration<=0 or duration>86400 then raise exception 'GRILLAD_MANUAL_TIME' using errcode='22023';end if;
  start_at:=dep.captured_at-make_interval(secs=>duration::double precision);
 elsif p_action='missing_arrival_decide' then
  if r not in ('owner','manager') then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
  decision:=p_payload->>'decision';if decision is null or decision not in ('approved','rejected') then raise exception 'GRILLAD_DECISION' using errcode='22023';end if;
  select * into m from grillad_private.missing_arrivals where id=(p_payload->>'request')::uuid and org=p_org and site=p_site;
  if not found or m.requester=u then raise exception 'GRILLAD_CORRECTION_DENIED' using errcode='42501';end if;
  subject:=m.requester;start_at:=m.proposed_at;
  select * into dep from grillad_private.attendance where id=m.departure and org=p_org and site=p_site and actor=subject and kind='departure_without_arrival';
  if not found then raise exception 'GRILLAD_PROOF_DENIED' using errcode='42501';end if;
 else raise exception 'GRILLAD_ACTION' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended('grillad-attendance:'||p_org::text||':'||subject::text,0));
 if p_action='missing_arrival_request' or decision='approved' then
  -- Refuse any previously recorded boundary within the claimed interval and any intersecting manual close.
  if exists(select 1 from grillad_private.attendance a where a.org=p_org and a.actor=subject and a.id<>dep.id and a.captured_at>=start_at and a.captured_at<=dep.captured_at)
  or exists(select 1 from grillad_private.missing_departures md join grillad_private.attendance a on a.id=md.arrival where md.org=p_org and md.requester=subject and md.status='approved' and a.captured_at<dep.captured_at and md.proposed_at>start_at)
  or exists(select 1 from grillad_private.missing_arrivals ma join grillad_private.attendance a on a.id=ma.departure where ma.org=p_org and ma.requester=subject and ma.departure<>dep.id and ma.status in ('pending','approved') and ma.proposed_at<dep.captured_at and a.captured_at>start_at) then raise exception 'GRILLAD_OVERLAP' using errcode='22023';end if;
 end if;
 if p_action='missing_arrival_request' then
  if exists(select 1 from grillad_private.missing_arrivals where departure=dep.id and status in ('pending','approved')) then raise exception 'GRILLAD_CORRECTION_EXISTS' using errcode='22023';end if;
  insert into grillad_private.missing_arrivals(id,org,site,departure,requester,proposed_at,seconds,reason) values(p_event,p_org,p_site,dep.id,u,start_at,duration,why);
  return jsonb_build_object('id',p_event,'status','pending','source','manual_arrival');
 end if;
 update grillad_private.missing_arrivals set status=decision,decided_by=u,decided_at=now(),decision_reason=why where id=m.id and status='pending';
 if not found then raise exception 'GRILLAD_CORRECTION_CLOSED' using errcode='22023';end if;
 return jsonb_build_object('id',m.id,'status',decision,'source','manual_arrival');
end $$;
revoke all on function grillad_private.missing_arrival(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;

-- Explicit site configuration; prior proof retention remains unchanged.
create function grillad_private.set_attendance_policy(p_org uuid,p_site uuid,p_payload jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare lat double precision;lon double precision;radius integer;accuracy integer;age integer;retention integer;onoff boolean;why text;
begin
 if grillad_private.scope(p_org,p_site)<>'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 if jsonb_typeof(p_payload->'enabled') is distinct from 'boolean' or jsonb_typeof(p_payload->'latitude') is distinct from 'number' or jsonb_typeof(p_payload->'longitude') is distinct from 'number' then raise exception 'GRILLAD_ATTENDANCE_POLICY' using errcode='22023';end if;
 lat:=(p_payload->>'latitude')::double precision;lon:=(p_payload->>'longitude')::double precision;radius:=(p_payload->>'radius_m')::integer;accuracy:=(p_payload->>'max_accuracy_m')::integer;age:=(p_payload->>'max_age_seconds')::integer;retention:=(p_payload->>'photo_retention_days')::integer;onoff:=(p_payload->>'enabled')::boolean;why:=btrim(p_payload->>'reason');
 if not(lat between -90 and 90) or not(lon between -180 and 180) or radius is null or radius not between 1 and 10000 or accuracy is null or accuracy not between 1 and least(radius,1000) or age is null or age not between 30 and 300 or retention is null or retention not between 1 and 365 or why is null or length(why) not between 1 and 300 or (onoff and p_payload->'staff_informed' is distinct from 'true'::jsonb) then raise exception 'GRILLAD_ATTENDANCE_POLICY' using errcode='22023';end if;
 if exists(select 1 from grillad_private.attendance a where a.org=p_org and a.site=p_site and a.kind='arrival' and not exists(select 1 from grillad_private.attendance d where d.paired_arrival=a.id) and not exists(select 1 from grillad_private.missing_departures m where m.arrival=a.id and m.status='approved')) then raise exception 'GRILLAD_ATTENDANCE_OPEN' using errcode='22023';end if;
 insert into grillad_private.attendance_policy(org,site,enabled,latitude,longitude,radius_m,max_accuracy_m,max_age_seconds,photo_retention_days) values(p_org,p_site,onoff,lat,lon,radius,accuracy,age,retention)
 on conflict(org,site) do update set enabled=excluded.enabled,latitude=excluded.latitude,longitude=excluded.longitude,radius_m=excluded.radius_m,max_accuracy_m=excluded.max_accuracy_m,max_age_seconds=excluded.max_age_seconds,photo_retention_days=excluded.photo_retention_days;
 return jsonb_build_object('enabled',onoff,'site',p_site);
end $$;
revoke all on function grillad_private.set_attendance_policy(uuid,uuid,jsonb) from public,anon,authenticated;


-- source supabase/drafts/0004_prompt_0_4_account_lifecycle.sql blob 27f9102b46c5d499da816995f5adb82788f4f55b
-- Prompt 0.4 — additive account lifecycle candidate.
-- DRAFT ONLY: never apply to the shared NAXA project without an explicit migration approval.
-- auth.users and public.profiles remain canonical. This schema stores only Famille grants,
-- one-time invitations, device registrations and security workflow metadata.

create schema if not exists famille_private;
comment on schema famille_private is 'Private Famille account lifecycle metadata; never expose through PostgREST.';
create table if not exists famille_private.account_app_access (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete restrict,
  app_code text not null check (app_code in ('kiosko','bootik','zipple','naxa_services','cotiz','loyable','naxa_hotel','campus237','naxa_security','grillad')),
  account_kind text not null check (account_kind in ('client','professional','employee')),
  organization_id uuid,
  location_id uuid,
  role_code text,
  plan_code text,
  duration_days integer check (duration_days is null or duration_days > 0),
  discount_percent numeric(5,2) not null default 0 check (discount_percent between 0 and 100),
  trial_days integer not null default 0 check (trial_days >= 0),
  starts_at timestamptz not null default now(),
  ends_at timestamptz,
  status text not null default 'active' check (status in ('pending','active','suspended','revoked')),
  granted_by uuid references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (ends_at is null or ends_at > starts_at),
  unique nulls not distinct (user_id, app_code, organization_id, location_id)
);
create index if not exists account_app_access_scope_idx on famille_private.account_app_access(user_id,app_code,status);
create table if not exists famille_private.account_invites (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  user_id uuid not null references auth.users(id) on delete restrict,
  token_hash bytea not null unique,
  app_code text not null check (app_code in ('kiosko','bootik','zipple','naxa_services','cotiz','loyable','naxa_hotel','campus237','naxa_security','grillad')),
  account_kind text not null check (account_kind in ('client','professional','employee')),
  organization_id uuid,
  location_id uuid,
  role_code text,
  status text not null default 'pending' check (status in ('pending','accepted','revoked','expired')),
  created_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  expires_at timestamptz not null,
  accepted_at timestamptz,
  accepted_by uuid references auth.users(id) on delete restrict,
  revoked_at timestamptz,
  check (expires_at > created_at),
  check ((status='accepted') = (accepted_at is not null))
);
create index if not exists account_invites_pending_idx on famille_private.account_invites(expires_at) where status='pending';
create table if not exists famille_private.account_devices (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete restrict,
  app_code text not null check (app_code in ('kiosko','bootik','zipple','naxa_services','cotiz','loyable','naxa_hotel','campus237','naxa_security','grillad')),
  organization_id uuid,
  location_id uuid,
  installation_id text not null,
  auth_session_id uuid,
  platform text not null check (platform in ('android','web')),
  device_label text,
  status text not null default 'active' check (status in ('active','revoked','lost')),
  created_at timestamptz not null default now(),
  last_seen_at timestamptz not null default now(),
  revoked_at timestamptz,
  revoked_by uuid references auth.users(id) on delete restrict,
  unique(user_id,app_code,installation_id),
  check ((status='active' and revoked_at is null) or (status in ('revoked','lost') and revoked_at is not null))
);
create index if not exists account_devices_scope_idx on famille_private.account_devices(user_id,app_code,organization_id,location_id,status,created_at);
create table if not exists famille_private.login_guard (
  login_hash text not null,
  app_code text not null check (app_code in ('kiosko','bootik','zipple','naxa_services','cotiz','loyable','naxa_hotel','campus237','naxa_security','grillad')),
  failed_attempts integer not null default 0 check (failed_attempts between 0 and 5),
  locked_until timestamptz,
  updated_at timestamptz not null default now(),
  primary key(login_hash,app_code)
);
create table if not exists famille_private.recovery_requests (
  id uuid primary key default gen_random_uuid(),
  user_id uuid references auth.users(id) on delete restrict,
  login_hash text not null,
  app_code text not null check (app_code in ('kiosko','bootik','zipple','naxa_services','cotiz','loyable','naxa_hotel','campus237','naxa_security','grillad')),
  channel text not null check(channel in ('email','whatsapp')),
  status text not null default 'pending' check(status in ('pending','identity_check','approved','rejected','completed')),
  reviewed_by uuid references auth.users(id) on delete restrict,
  review_reason text,
  created_at timestamptz not null default now(),
  reviewed_at timestamptz,
  completed_at timestamptz
);
create table if not exists famille_private.account_audit_log (
  id bigint generated always as identity primary key,
  actor_id uuid references auth.users(id) on delete restrict,
  subject_user_id uuid references auth.users(id) on delete restrict,
  app_code text,
  event_code text not null,
  outcome text not null check(outcome in ('success','denied','failed')),
  reason_code text,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
create index if not exists account_audit_subject_idx on famille_private.account_audit_log(subject_user_id,created_at desc);
alter table famille_private.account_app_access enable row level security;
alter table famille_private.account_invites enable row level security;
alter table famille_private.account_devices enable row level security;
alter table famille_private.login_guard enable row level security;
alter table famille_private.recovery_requests enable row level security;
alter table famille_private.account_audit_log enable row level security;
revoke all on schema famille_private from public,anon,authenticated;
revoke all on all tables in schema famille_private from public,anon,authenticated;
grant usage on schema famille_private to service_role;
grant select,insert,update,delete on all tables in schema famille_private to service_role;
grant usage,select on all sequences in schema famille_private to service_role;

create or replace function famille_private.register_device(
  p_user_id uuid,p_app_code text,p_organization_id uuid,p_location_id uuid,
  p_installation_id text,p_auth_session_id uuid,p_platform text,p_device_label text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,famille_private
as $$
declare v_device uuid; v_evicted uuid; v_device_status text; v_evicted_user uuid; v_app_id uuid; v_notify_user uuid;
begin
  if p_user_id is null or p_installation_id is null or length(p_installation_id)<16
     or p_auth_session_id is null
     or p_app_code not in ('kiosko','bootik','zipple','naxa_services','cotiz','loyable','naxa_hotel','campus237','naxa_security','grillad')
     or p_platform not in ('android','web') then
    raise exception 'invalid_device_registration' using errcode='22023';
  end if;
  perform pg_advisory_xact_lock(hashtextextended(
    p_app_code||':'||coalesce(p_organization_id::text,'-')||':'||coalesce(p_location_id::text,'-')||':'||
    case when p_organization_id is null and p_location_id is null then p_user_id::text else 'shared-point' end,0));
  select id,status into v_device,v_device_status from famille_private.account_devices
    where user_id=p_user_id and app_code=p_app_code and installation_id=p_installation_id;
  if v_device is not null and v_device_status<>'active' then
    raise exception 'device_revoked' using errcode='42501';
  end if;
  if v_device is not null then
    update famille_private.account_devices set organization_id=p_organization_id,location_id=p_location_id,
      auth_session_id=p_auth_session_id,platform=p_platform,device_label=p_device_label,last_seen_at=now()
      where id=v_device;
  else
    insert into famille_private.account_devices(user_id,app_code,organization_id,location_id,installation_id,auth_session_id,platform,device_label)
      values(p_user_id,p_app_code,p_organization_id,p_location_id,p_installation_id,p_auth_session_id,p_platform,p_device_label)
      returning id into v_device;
  end if;
  if (select count(*) from famille_private.account_devices
      where app_code=p_app_code and organization_id is not distinct from p_organization_id
        and location_id is not distinct from p_location_id and status='active'
        and ((p_organization_id is not null or p_location_id is not null) or user_id=p_user_id)) > 2 then
    select id into v_evicted from famille_private.account_devices
      where app_code=p_app_code and organization_id is not distinct from p_organization_id
        and location_id is not distinct from p_location_id and status='active'
        and ((p_organization_id is not null or p_location_id is not null) or user_id=p_user_id)
      order by created_at asc,id asc limit 1;
  end if;
  if v_evicted is not null then
    select user_id into v_evicted_user from famille_private.account_devices where id=v_evicted;
    update famille_private.account_devices set status='revoked',revoked_at=now() where id=v_evicted;
  end if;
  select id into v_app_id from famille_core.applications where code=p_app_code;
  select case when account_kind='employee' then granted_by else p_user_id end into v_notify_user
    from famille_private.account_app_access where user_id=p_user_id and app_code=p_app_code
      and organization_id is not distinct from p_organization_id and location_id is not distinct from p_location_id
      and status='active' order by created_at desc limit 1;
  v_notify_user:=coalesce(v_notify_user,p_user_id);
  insert into famille_core.notifications(user_id,app_id,event_code,title_key,body_key,payload)
    values(v_notify_user,v_app_id,'security.device_registered','security.device_registered.title','security.device_registered.body',
      jsonb_build_object('device_id',v_device,'platform',p_platform,'device_label',p_device_label,'revoked_device_id',v_evicted));
  if v_evicted_user is not null and v_evicted_user<>v_notify_user then
    insert into famille_core.notifications(user_id,app_id,event_code,title_key,body_key,payload)
      values(v_evicted_user,v_app_id,'security.device_revoked','security.device_revoked.title','security.device_revoked.body',
        jsonb_build_object('device_id',v_evicted,'reason','active_device_limit'));
  end if;
  return jsonb_build_object('device_id',v_device,'revoked_oldest_device_id',v_evicted,'active_limit',2);
end $$;
create or replace function famille_private.record_login_failure(p_login_hash text,p_app_code text)
returns timestamptz language plpgsql security definer
set search_path=pg_catalog,famille_private
as $$
declare v_count integer; v_locked timestamptz;
begin
  insert into famille_private.login_guard(login_hash,app_code,failed_attempts,updated_at)
  values(p_login_hash,p_app_code,1,now())
  on conflict(login_hash,app_code) do update set
    failed_attempts=case when famille_private.login_guard.locked_until>now() then 5 else least(5,famille_private.login_guard.failed_attempts+1) end,
    locked_until=case when (case when famille_private.login_guard.locked_until>now() then 5 else least(5,famille_private.login_guard.failed_attempts+1) end)>=5
      then greatest(coalesce(famille_private.login_guard.locked_until,now()),now())+interval '15 minutes' else null end,
    updated_at=now()
  returning failed_attempts,locked_until into v_count,v_locked;
  if v_count>=5 and v_locked is null then
    update famille_private.login_guard set locked_until=now()+interval '15 minutes'
      where login_hash=p_login_hash and app_code=p_app_code returning locked_until into v_locked;
  end if;
  return v_locked;
end $$;
create or replace function famille_private.login_is_locked(p_login_hash text,p_app_code text)
returns boolean language sql stable security definer
set search_path=pg_catalog,famille_private
as $$ select exists(select 1 from famille_private.login_guard where login_hash=p_login_hash and app_code=p_app_code and locked_until>now()) $$;
create or replace function famille_private.clear_login_failures(p_login_hash text,p_app_code text)
returns void language sql security definer set search_path=pg_catalog,famille_private
as $$ delete from famille_private.login_guard where login_hash=p_login_hash and app_code=p_app_code $$;
create or replace function famille_private.revoke_device(p_device_id uuid,p_actor_id uuid)
returns boolean language plpgsql security definer set search_path=pg_catalog,famille_private
as $$
begin
  update famille_private.account_devices set status='revoked',revoked_at=now(),revoked_by=p_actor_id
    where id=p_device_id and status='active';
  return found;
end $$;

create or replace function famille_private.bind_auth_session(p_user_id uuid,p_session_id uuid,p_app_code text)
returns boolean language plpgsql security definer
set search_path=pg_catalog,auth,famille_private
as $$
begin
  if p_user_id is null or p_session_id is null or p_app_code not in ('kiosko','bootik','zipple','naxa_services','cotiz','loyable','naxa_hotel','campus237','naxa_security','grillad') then
    raise exception 'invalid_session_binding' using errcode='22023';
  end if;
  update auth.sessions set tag='famille:'||p_app_code where id=p_session_id and user_id=p_user_id;
  return found;
end $$;
revoke all on function famille_private.bind_auth_session(uuid,uuid,text) from public,anon,authenticated;
grant execute on function famille_private.bind_auth_session(uuid,uuid,text) to service_role;

-- The signed Supabase session id is bound server-side to one app and one active device.
-- Revoking/evicting the device makes current_app_id() NULL on the very next RLS check.
create or replace function famille_core.current_app_id()
returns uuid language sql stable security definer
set search_path=pg_catalog,famille_core,famille_private,auth
as $$
  select a.id
  from auth.sessions s
  join famille_core.applications a on s.tag='famille:'||a.code
  where s.id = case when coalesce(auth.jwt()->>'session_id','') ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
                    then (auth.jwt()->>'session_id')::uuid else null end
    and s.user_id=auth.uid()
    and exists (
      select 1 from famille_private.account_devices d
      where d.auth_session_id=s.id and d.user_id=s.user_id
        and d.app_code=a.code and d.status='active'
    )
  limit 1
$$;
revoke all on function famille_core.current_app_id() from public,anon,authenticated;
grant usage on schema famille_core to service_role;
grant execute on function famille_core.current_app_id() to service_role;

revoke all on all functions in schema famille_private from public,anon,authenticated;
grant execute on function famille_private.register_device(uuid,text,uuid,uuid,text,uuid,text,text) to service_role;
grant execute on function famille_private.record_login_failure(text,text) to service_role;
grant execute on function famille_private.login_is_locked(text,text) to service_role;
grant execute on function famille_private.clear_login_failures(text,text) to service_role;
grant execute on function famille_private.revoke_device(uuid,uuid) to service_role;


-- source supabase/drafts/grillad_auth_bridge_v1.sql blob 7165107a2025c63a913ec1d6703a185fe56cc770
-- Candidate after 0004 account lifecycle + GRILLAD business and attendance.
-- Reuses family login guard, grants, device registry and bound session. No public service credential.

create function grillad_private.auth_begin(p_hash text,p_recovery boolean) returns boolean language plpgsql security definer set search_path=pg_catalog as $$
begin
 if p_hash is null or p_hash !~ '^[0-9a-f]{64}$' then return false;end if;
 perform pg_advisory_xact_lock(hashtextextended('grillad-login:'||p_hash,0));
 delete from famille_private.login_guard where app_code='grillad' and login_hash=p_hash and locked_until<=now();
 if famille_private.login_is_locked(p_hash,'grillad') then return false;end if;
 perform famille_private.record_login_failure(p_hash,'grillad');
 if p_recovery then
  if not exists(select 1 from famille_private.recovery_requests where app_code='grillad' and login_hash=p_hash and status in ('pending','identity_check')) then
   insert into famille_private.recovery_requests(login_hash,app_code,channel) values(p_hash,'grillad','whatsapp');
  end if;
 end if;
 return true;
end $$;
create function grillad_private.auth_finish(p_hash text,p_user uuid,p_session uuid,p_installation uuid,p_platform text) returns boolean language plpgsql security definer set search_path=pg_catalog as $$
declare d famille_private.account_devices%rowtype;tag_value text;
begin
 if p_hash is null or p_hash !~ '^[0-9a-f]{64}$' or p_user is null or p_session is null or p_installation is null or p_platform not in ('android','web') then return false;end if;
 perform pg_advisory_xact_lock(hashtextextended('grillad-device:'||p_user::text,0));
 select tag into tag_value from auth.sessions where id=p_session and user_id=p_user for update;
 if not found or (tag_value is not null and tag_value<>'famille:grillad') then return false;end if;
 if not exists(select 1 from famille_private.account_app_access g where g.user_id=p_user and g.app_code='grillad' and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now())) then return false;end if;
 select * into d from famille_private.account_devices where user_id=p_user and app_code='grillad' and installation_id=p_installation::text;
 if found and d.status<>'active' then return false;end if;
 -- Adapt the family's two-device protection per individual, not per shop.
 -- Never evict a different seller or automatically revoke an active device.
 if d.id is null and (select count(*) from famille_private.account_devices where user_id=p_user and app_code='grillad' and status='active')>=2 then return false;end if;
 if not famille_private.bind_auth_session(p_user,p_session,'grillad') then return false;end if;
 if d.id is null then
  insert into famille_private.account_devices(user_id,app_code,installation_id,auth_session_id,platform,device_label) values(p_user,'grillad',p_installation::text,p_session,p_platform,'GRILLAD');
 else update famille_private.account_devices set auth_session_id=p_session,last_seen_at=now(),platform=p_platform where id=d.id;
 end if;
 perform famille_private.clear_login_failures(p_hash,'grillad');
 insert into famille_private.account_audit_log(actor_id,subject_user_id,app_code,event_code,outcome) values(p_user,p_user,'grillad','device.registered','success');
 return true;
end $$;
-- Keep previously tested business scope, add lifecycle grant validation per org and site.
alter function grillad_private.scope(uuid,uuid) rename to business_scope_base;
create function grillad_private.scope(p_org uuid,p_site uuid) returns text language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text;
begin
 r:=grillad_private.business_scope_base(p_org,p_site);
 if not exists(select 1 from famille_private.account_app_access g where g.user_id=auth.uid() and g.app_code='grillad' and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now()) and g.organization_id=p_org and (g.location_id is null or g.location_id=p_site)) then raise exception 'GRILLAD_LIFECYCLE_GRANT' using errcode='42501';end if;
 return r;
end $$;
revoke all on function grillad_private.scope(uuid,uuid),grillad_private.business_scope_base(uuid,uuid),grillad_private.auth_begin(text,boolean),grillad_private.auth_finish(text,uuid,uuid,uuid,text) from public,anon,authenticated;
grant usage on schema grillad_private to service_role;
grant execute on function grillad_private.auth_begin(text,boolean),grillad_private.auth_finish(text,uuid,uuid,uuid,text) to service_role;
create function public.grillad_auth_begin(p_hash text,p_recovery boolean) returns boolean language sql security invoker set search_path=pg_catalog as $$select grillad_private.auth_begin(p_hash,p_recovery)$$;
create function public.grillad_auth_finish(p_hash text,p_user uuid,p_session uuid,p_installation uuid,p_platform text) returns boolean language sql security invoker set search_path=pg_catalog as $$select grillad_private.auth_finish(p_hash,p_user,p_session,p_installation,p_platform)$$;
revoke all on function public.grillad_auth_begin(text,boolean),public.grillad_auth_finish(text,uuid,uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.grillad_auth_begin(text,boolean),public.grillad_auth_finish(text,uuid,uuid,uuid,text) to service_role;
-- Scheduled retention wrapper: service-only, no photo bytes returned.
create function public.grillad_purge_attendance_photos() returns bigint language sql security invoker set search_path=pg_catalog as $$select grillad_private.purge_attendance_photos()$$;
revoke all on function public.grillad_purge_attendance_photos() from public,anon,authenticated;
grant execute on function public.grillad_purge_attendance_photos(),grillad_private.purge_attendance_photos() to service_role;
-- Owner may assign only an already active GRILLAD collaborator in the same organization.
-- No new auth user, no change to the central user lifecycle or other app.
create function grillad_private.set_team_assignment(p_org uuid,p_site uuid,p_payload jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare u uuid:=auth.uid();target_user uuid;app uuid;member uuid;desired text;why text;source_grant famille_private.account_app_access%rowtype;site_grant famille_private.account_app_access%rowtype;
begin
 if grillad_private.scope(p_org,p_site)<>'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 target_user:=(p_payload->>'user')::uuid;desired:=p_payload->>'role';why:=btrim(p_payload->>'reason');
 if target_user is null or target_user=u or desired is null or desired not in ('seller','manager','none') or why is null or length(why) not between 1 and 300 then raise exception 'GRILLAD_ASSIGNMENT' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended('grillad-network:'||p_org::text,0));
 select id into app from famille_core.applications where code='grillad' and status='active';
 select m.id into member from famille_core.memberships m join famille_core.client_app_access a on a.user_id=m.user_id and a.app_id=m.app_id and a.status='granted' where m.user_id=target_user and m.organization_id=p_org and m.app_id=app and m.status='active';
 if member is null or exists(select 1 from famille_core.role_assignments r where r.membership_id=member and r.app_id=app and r.organization_id=p_org and r.role_code='owner' and r.status='active') then raise exception 'GRILLAD_COLLABORATOR_DENIED' using errcode='42501';end if;
 if desired<>'none' then
  select g.* into source_grant from famille_private.account_app_access g where g.user_id=target_user and g.app_code='grillad' and g.organization_id=p_org and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now()) order by g.ends_at desc nulls first limit 1;
  if not found then raise exception 'GRILLAD_COLLABORATOR_DENIED' using errcode='42501';end if;
  select g.* into site_grant from famille_private.account_app_access g where g.user_id=target_user and g.app_code='grillad' and g.organization_id=p_org and g.location_id=p_site;
  if found and (site_grant.status<>'active' or site_grant.starts_at>now() or site_grant.ends_at<=now()) then raise exception 'GRILLAD_CENTRAL_GRANT_DENIED' using errcode='42501';end if;
  if not exists(select 1 from famille_private.account_app_access g where g.user_id=target_user and g.app_code='grillad' and g.organization_id=p_org and (g.location_id is null or g.location_id=p_site) and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now())) then
   insert into famille_private.account_app_access(user_id,app_code,account_kind,organization_id,location_id,role_code,starts_at,ends_at,granted_by) values(target_user,'grillad',source_grant.account_kind,p_org,p_site,desired,now(),source_grant.ends_at,u);
  end if;
 end if;
 update famille_core.role_assignments set status='revoked',revoked_by=u,revoked_at=now() where membership_id=member and app_id=app and organization_id=p_org and location_id=p_site and role_code in ('seller','manager') and status='active';
 if desired<>'none' then
  insert into famille_core.role_assignments(membership_id,app_id,organization_id,role_code,location_id,granted_by,expires_at) values(member,app,p_org,desired,p_site,u,source_grant.ends_at);
 end if;
 return jsonb_build_object('user',target_user,'site',p_site,'role',desired);
end $$;
revoke all on function grillad_private.set_team_assignment(uuid,uuid,jsonb) from public,anon,authenticated;

-- Suspension GRILLAD only. Keep historical rows, other applications and their locations unchanged.
create function grillad_private.set_site_enabled(p_org uuid,p_anchor uuid,p_payload jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare target uuid;desired boolean;why text;before_state boolean;
begin
 if grillad_private.scope(p_org,p_anchor)<>'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 target:=(p_payload->>'site')::uuid;why:=btrim(p_payload->>'reason');
 if target is null or target=p_anchor or jsonb_typeof(p_payload->'enabled') is distinct from 'boolean' or why is null or length(why) not between 1 and 300 then raise exception 'GRILLAD_SITE_STATE' using errcode='22023';end if;
 desired:=(p_payload->>'enabled')::boolean;
 perform pg_advisory_xact_lock(hashtextextended('grillad-network:'||p_org::text,0));
 -- Do not wait for another site while holding an anchor and network lock.
 if not pg_try_advisory_xact_lock(hashtextextended(p_org::text||':'||target::text,0)) then raise exception 'GRILLAD_SITE_BUSY' using errcode='22023';end if;
 if not famille_core.can_access_outlet(p_org,famille_core.current_app_id(),target) or not exists(select 1 from famille_private.account_app_access g where g.user_id=auth.uid() and g.app_code='grillad' and g.organization_id=p_org and (g.location_id is null or g.location_id=target) and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now())) then raise exception 'GRILLAD_SITE_DENIED' using errcode='42501';end if;
 select enabled into before_state from grillad_private.enabled_sites where org=p_org and site=target for update;
 if not found then raise exception 'GRILLAD_SITE_DENIED' using errcode='42501';end if;
 if desired and not before_state and not exists(select 1 from famille_core.subscriptions s join famille_core.plans p on p.id=s.plan_id and p.app_id=s.app_id where s.organization_id=p_org and s.app_id=famille_core.current_app_id() and p.status='active' and ((s.status='active' and (s.starts_at is null or s.starts_at<=now()) and (s.ends_at is null or s.ends_at>=now())) or (s.status='past_due' and s.grace_until>=now())) and ((p.code='grillad_premium_month' and p.amount_fcfa=6000 and p.billing_period='monthly') or (p.code='grillad_premium_year' and p.amount_fcfa=60000 and p.billing_period='yearly'))) then raise exception 'GRILLAD_PREMIUM_REQUIRED' using errcode='42501';end if;
 if not desired and before_state then
  if exists(select 1 from grillad_private.cash c where c.org=p_org and c.site=target and c.closed_at is null)
  or exists(select 1 from grillad_private.attendance a where a.org=p_org and a.site=target and a.kind='arrival' and not exists(select 1 from grillad_private.attendance b where b.paired_arrival=a.id) and not exists(select 1 from grillad_private.missing_departures m where m.arrival=a.id and m.status='approved'))
  or exists(select 1 from grillad_private.attendance a where a.org=p_org and a.site=target and a.kind='departure_without_arrival' and not exists(select 1 from grillad_private.missing_arrivals m where m.departure=a.id and m.status in ('approved','rejected')))
  or exists(select 1 from grillad_private.connect_orders o where o.org=p_org and o.site=target and o.status in ('submitted','accepted','preparing','ready'))
  then raise exception 'GRILLAD_SITE_OPEN_OPERATIONS' using errcode='22023';end if;
 end if;
 update grillad_private.enabled_sites set enabled=desired where org=p_org and site=target;
 return jsonb_build_object('site',target,'enabled',desired,'previous',before_state);
end $$;
revoke all on function grillad_private.set_site_enabled(uuid,uuid,jsonb) from public,anon,authenticated;

-- Owner requests central onboarding or renewal; never grants access or confirms money locally.
create table grillad_private.central_requests(
 id uuid primary key,org uuid not null,site uuid not null,actor uuid not null,
 kind text not null check(kind in ('employee','renewal')), details jsonb not null,
 status text not null default 'pending' check(status in ('pending','cancelled','processed','rejected')),
 created_at timestamptz not null default now(),resolved_at timestamptz,resolution text,
 foreign key(org,site) references grillad_private.enabled_sites(org,site));
create unique index grillad_central_pending_employee on grillad_private.central_requests(org,site,(details->>'phone')) where kind='employee' and status='pending';
create unique index grillad_central_pending_renewal on grillad_private.central_requests(org) where kind='renewal' and status='pending';
alter table grillad_private.central_requests enable row level security;
revoke all on grillad_private.central_requests from public,anon,authenticated;
-- Narrow renewal scope for an expired subscription, never a business workspace.
create function grillad_private.renewal_workspace() returns jsonb language sql stable security definer set search_path=pg_catalog as $$
 select coalesce(jsonb_agg(to_jsonb(x) order by x.organization,x.site),'[]'::jsonb) from (
 select distinct on(e.org) e.org,e.site,l.name,o.legal_name organization,'owner'::text role
 from grillad_private.enabled_sites e join famille_core.locations l on l.id=e.site and l.organization_id=e.org
 join famille_core.organizations o on o.id=e.org and o.status='active'
 join famille_core.applications a on a.code='grillad' and a.id=famille_core.current_app_id() and a.status='active'
 join famille_core.memberships m on m.user_id=auth.uid() and m.organization_id=e.org and m.app_id=a.id and m.status='active'
 join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=a.id and ra.organization_id=e.org and ra.role_code='owner' and ra.location_id is null and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now())
 join famille_core.client_app_access ca on ca.user_id=m.user_id and ca.app_id=a.id and ca.status='granted'
 where e.enabled and coalesce(auth.jwt()->>'is_anonymous','false')<>'true'
 and famille_core.can_access_outlet(e.org,a.id,e.site)
 and exists(select 1 from famille_private.account_app_access g where g.user_id=auth.uid() and g.app_code='grillad' and g.organization_id=e.org and (g.location_id is null or g.location_id=e.site) and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now()))
 and not famille_core.subscription_allows_workspace(e.org,a.id)
 and exists(select 1 from famille_core.subscriptions s join famille_core.plans p on p.id=s.plan_id and p.app_id=s.app_id where s.organization_id=e.org and s.app_id=a.id and s.status in ('expired','past_due','active') and s.ends_at<now() and p.code in ('grillad_access_month','grillad_access_year','grillad_premium_month','grillad_premium_year'))
 and not exists(select 1 from famille_core.subscriptions s where s.organization_id=e.org and s.app_id=a.id and s.status='suspended')
 order by e.org,e.site)x
$$;
revoke all on function grillad_private.renewal_workspace() from public,anon,authenticated;
grant execute on function grillad_private.renewal_workspace() to authenticated;
create function public.grillad_renewal_workspace() returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.renewal_workspace()$$;
revoke all on function public.grillad_renewal_workspace() from public,anon,authenticated;
grant execute on function public.grillad_renewal_workspace() to authenticated;
create function grillad_private.renewal_guard(p_org uuid,p_site uuid) returns void language plpgsql stable security definer set search_path=pg_catalog as $$
begin
 if not exists(select 1 from jsonb_array_elements(grillad_private.renewal_workspace()) x where x->>'org'=p_org::text and x->>'site'=p_site::text) then raise exception 'GRILLAD_RENEWAL_DENIED' using errcode='42501';end if;
end $$;
revoke all on function grillad_private.renewal_guard(uuid,uuid) from public,anon,authenticated;
create function grillad_private.central_request(p_org uuid,p_site uuid,p_event uuid,p_action text,p_payload jsonb,p_billing_only boolean default false) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare u uuid:=auth.uid();k text;d jsonb;phone text;desired text;why text;price bigint;r grillad_private.central_requests%rowtype;
begin
 if p_billing_only then perform grillad_private.renewal_guard(p_org,p_site);if p_action not in ('renewal_request','central_request_cancel') then raise exception 'GRILLAD_RENEWAL_DENIED' using errcode='42501';end if;
 elsif grillad_private.scope(p_org,p_site)<>'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended('grillad-network:'||p_org::text,0));
 if p_action='central_request_cancel' then
  select * into r from grillad_private.central_requests where id=(p_payload->>'request')::uuid and org=p_org and (site=p_site or (p_billing_only and kind='renewal')) and (not p_billing_only or kind='renewal') for update;
  if not found then raise exception 'GRILLAD_REQUEST_DENIED' using errcode='42501';end if;
  why:=btrim(p_payload->>'reason');
  if r.status<>'pending' or why is null or length(why) not between 1 and 300 then raise exception 'GRILLAD_REQUEST_STATE' using errcode='22023';end if;
  update grillad_private.central_requests set status='cancelled',resolved_at=now(),resolution=why where id=r.id;
  return jsonb_build_object('id',r.id,'status','cancelled');
 elsif p_action='employee_request' then
  k:='employee';phone:=p_payload->>'phone';desired:=p_payload->>'role';why:=btrim(p_payload->>'name');
  if phone is null or phone !~ '^\+[1-9][0-9]{7,14}$' or desired is null or desired not in ('seller','manager') or why is null or length(why) not between 2 and 100 then raise exception 'GRILLAD_EMPLOYEE_INPUT' using errcode='22023';end if;
  d:=jsonb_build_object('phone',phone,'name',why,'role',desired);
 elsif p_action='renewal_request' then
  k:='renewal';desired:=p_payload->>'plan';
  price:=case desired when 'grillad_access_month' then 2000 when 'grillad_access_year' then 24000 when 'grillad_premium_month' then 6000 when 'grillad_premium_year' then 60000 else null end;
  if price is null or not exists(select 1 from famille_core.plans p join famille_core.applications a on a.id=p.app_id where a.code='grillad' and p.code=desired and p.status='active' and p.amount_fcfa=price) then raise exception 'GRILLAD_PLAN' using errcode='22023';end if;
  d:=jsonb_build_object('plan',desired,'amount',price,'currency','FCFA');
 else raise exception 'GRILLAD_ACTION' using errcode='22023';end if;
 if exists(select 1 from grillad_private.central_requests x where x.org=p_org and x.status='pending' and x.kind=k and (k='renewal' or (x.site=p_site and x.details->>'phone'=phone))) then raise exception 'GRILLAD_REQUEST_PENDING' using errcode='22023';end if;
 insert into grillad_private.central_requests(id,org,site,actor,kind,details) values(p_event,p_org,p_site,u,k,d);
 return jsonb_build_object('id',p_event,'status','pending','kind',k);
end $$;
revoke all on function grillad_private.central_request(uuid,uuid,uuid,text,jsonb,boolean) from public,anon,authenticated;
create function grillad_private.renewal_status(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
begin
 perform grillad_private.renewal_guard(p_org,p_site);
 return jsonb_build_object('central_requests',(select coalesce(jsonb_agg(jsonb_build_object('id',x.id,'kind',x.kind,'status',x.status,'label',x.details->>'plan','amount',x.details->'amount','created_at',x.created_at) order by x.created_at desc),'[]'::jsonb) from (select * from grillad_private.central_requests where org=p_org and kind='renewal' order by created_at desc limit 50)x));
end $$;
create function grillad_private.renewal_action(p_org uuid,p_site uuid,p_event uuid,p_action text,p_payload jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare old grillad_private.events%rowtype;result jsonb;u uuid:=auth.uid();
begin
 if p_event is null or p_action is null or p_action not in ('renewal_request','central_request_cancel') or p_payload is null or jsonb_typeof(p_payload)<>'object' or octet_length(p_payload::text)>8192 then raise exception 'GRILLAD_RENEWAL_INPUT' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text,0));
 -- A completed billing request can be replayed after subscription renewal, but only by the currently authorized owner.
 begin perform grillad_private.renewal_guard(p_org,p_site);exception when insufficient_privilege then if grillad_private.scope(p_org,p_site)<>'owner' then raise exception 'GRILLAD_RENEWAL_DENIED' using errcode='42501';end if;end;
 select * into old from grillad_private.events where org=p_org and site=p_site and id=p_event;
 if found then if old.actor<>u or old.action<>p_action or old.payload<>p_payload then raise exception 'GRILLAD_REPLAY_CONFLICT' using errcode='22023';end if;return old.result;end if;
 perform grillad_private.renewal_guard(p_org,p_site);
 result:=grillad_private.central_request(p_org,p_site,p_event,p_action,p_payload,true);
 insert into grillad_private.events(org,site,id,actor,action,payload,result) values(p_org,p_site,p_event,u,p_action,p_payload,result);
 return result;
end $$;
create function public.grillad_renewal_status(p_org uuid,p_site uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.renewal_status(p_org,p_site)$$;
create function public.grillad_renewal_action(p_org uuid,p_site uuid,p_event uuid,p_action text,p_payload jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $$select grillad_private.renewal_action(p_org,p_site,p_event,p_action,p_payload)$$;
revoke all on function grillad_private.renewal_status(uuid,uuid),public.grillad_renewal_status(uuid,uuid),grillad_private.renewal_action(uuid,uuid,uuid,text,jsonb),public.grillad_renewal_action(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function grillad_private.renewal_status(uuid,uuid),public.grillad_renewal_status(uuid,uuid),grillad_private.renewal_action(uuid,uuid,uuid,text,jsonb),public.grillad_renewal_action(uuid,uuid,uuid,text,jsonb) to authenticated;
-- Central service integration contract. Only central service may read unmasked requests.
create function public.grillad_central_queue(p_limit integer) returns jsonb language plpgsql security invoker set search_path=pg_catalog as $$
begin
 if p_limit is null or p_limit not between 1 and 100 then raise exception 'GRILLAD_LIMIT' using errcode='22023';end if;
 return (select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at),'[]'::jsonb) from (select id,org,site,kind,details,created_at from grillad_private.central_requests where status='pending' order by created_at limit p_limit)x);
end $$;
revoke all on function public.grillad_central_queue(integer) from public,anon,authenticated;
grant select on grillad_private.central_requests to service_role;
grant execute on function public.grillad_central_queue(integer) to service_role;
-- A processed request requires a matching central fact, not an arbitrary reference.
create unique index grillad_central_processed_reference on grillad_private.central_requests(kind,resolution) where status='processed';
create function grillad_private.central_resolve(p_request uuid,p_status text,p_reference text) returns boolean language plpgsql security definer set search_path=pg_catalog as $$
declare q grillad_private.central_requests%rowtype;ref_id uuid;
begin
 if p_status is null or p_status not in ('processed','rejected') or p_reference is null or length(btrim(p_reference)) not between 1 and 160 then raise exception 'GRILLAD_RESOLUTION' using errcode='22023';end if;
 select * into q from grillad_private.central_requests where id=p_request for update;
 if not found then return false;end if;
 if q.status=p_status and q.resolution=btrim(p_reference) then return true;end if;
 if q.status<>'pending' then return false;end if;
 if p_status='processed' then
  begin ref_id:=btrim(p_reference)::uuid;exception when invalid_text_representation then raise exception 'GRILLAD_CENTRAL_EVIDENCE' using errcode='22023';end;
  if q.kind='employee' then
   if not exists(select 1 from famille_private.account_invites i join auth.users u on u.id=i.user_id
    join famille_core.applications a on a.code='grillad' and a.status='active'
    join famille_core.memberships m on m.user_id=u.id and m.app_id=a.id and m.organization_id=q.org and m.status='active'
    join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=a.id and ra.organization_id=q.org and ra.location_id=q.site and ra.role_code=q.details->>'role' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now())
    join famille_core.client_app_access ca on ca.user_id=u.id and ca.app_id=a.id and ca.status='granted'
    join famille_private.account_app_access g on g.user_id=u.id and g.app_code='grillad' and g.organization_id=q.org and g.location_id=q.site and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now())
    where i.id=ref_id and i.request_id=q.id and i.app_code='grillad' and i.organization_id=q.org and i.location_id=q.site and i.role_code=q.details->>'role' and i.status='accepted' and i.accepted_by=u.id and i.accepted_at>=q.created_at and ltrim(to_jsonb(u)->>'phone','+')=ltrim(q.details->>'phone','+')) then raise exception 'GRILLAD_CENTRAL_EVIDENCE' using errcode='22023';end if;
  else
   if not exists(select 1 from famille_core.payment_matches pm join famille_core.payment_intents pi on pi.id=pm.payment_intent_id join famille_core.subscriptions s on s.id=pi.subscription_id
    join famille_core.plans p on p.id=s.plan_id and p.app_id=s.app_id join famille_core.applications a on a.id=s.app_id and a.code='grillad'
    where pm.id=ref_id and pm.status='confirmed' and pm.verified_at>=q.created_at and pi.status='matched' and pi.created_at>=q.created_at and pi.currency='FCFA'
    and pi.expected_amount_fcfa=(q.details->>'amount')::bigint and pm.amount_fcfa=pi.expected_amount_fcfa and s.organization_id=q.org and s.status='active' and s.ends_at>now() and p.code=q.details->>'plan' and p.amount_fcfa=pi.expected_amount_fcfa) then raise exception 'GRILLAD_CENTRAL_EVIDENCE' using errcode='22023';end if;
  end if;
  if exists(select 1 from grillad_private.central_requests x where x.kind=q.kind and x.status='processed' and x.resolution=ref_id::text and x.id<>q.id) then raise exception 'GRILLAD_CENTRAL_EVIDENCE_USED' using errcode='22023';end if;
 end if;
 update grillad_private.central_requests set status=p_status,resolved_at=now(),resolution=case when p_status='processed' then ref_id::text else btrim(p_reference) end where id=p_request and status='pending';
 return found;
end $$;
revoke all on function grillad_private.central_resolve(uuid,text,text) from public,anon,authenticated;
grant execute on function grillad_private.central_resolve(uuid,text,text) to service_role;
create function public.grillad_central_resolve(p_request uuid,p_status text,p_reference text) returns boolean language sql security invoker set search_path=pg_catalog as $$select grillad_private.central_resolve(p_request,p_status,p_reference)$$;
revoke all on function public.grillad_central_resolve(uuid,text,text) from public,anon,authenticated;
grant execute on function public.grillad_central_resolve(uuid,text,text) to service_role;

-- Reconcile only existing, uniquely matched central evidence. This job never
-- creates accounts, invites, payments, subscriptions or grants.
create function grillad_private.central_reconcile(p_limit integer) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $$
declare q record; n integer:=0; deferred integer:=0;
begin
 if p_limit is null or p_limit not between 1 and 100 then raise exception 'GRILLAD_LIMIT' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended('grillad-central-reconcile',0));
 for q in
  with evidence as (
   select c.id request_id,i.id proof_id,c.kind,c.created_at
   from grillad_private.central_requests c join famille_private.account_invites i on i.request_id=c.id
   join auth.users u on u.id=i.user_id
   join famille_core.applications a on a.code='grillad' and a.status='active'
   join famille_core.memberships m on m.user_id=u.id and m.app_id=a.id and m.organization_id=c.org and m.status='active'
   where c.status='pending' and c.kind='employee' and i.app_code='grillad' and i.organization_id=c.org and i.location_id=c.site
   and i.role_code=c.details->>'role' and i.status='accepted' and i.accepted_by=u.id and i.accepted_at>=c.created_at
   and ltrim(to_jsonb(u)->>'phone','+')=ltrim(c.details->>'phone','+')
   and exists(select 1 from famille_core.role_assignments ra where ra.membership_id=m.id and ra.app_id=a.id and ra.organization_id=c.org and ra.location_id=c.site and ra.role_code=c.details->>'role' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()))
   and exists(select 1 from famille_core.client_app_access ca where ca.user_id=u.id and ca.app_id=a.id and ca.status='granted')
   and exists(select 1 from famille_private.account_app_access g where g.user_id=u.id and g.app_code='grillad' and g.organization_id=c.org and g.location_id=c.site and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now()))
   union
   select c.id,pm.id,c.kind,c.created_at
   from grillad_private.central_requests c
   join famille_core.subscriptions s on s.organization_id=c.org and s.status='active' and s.ends_at>now()
   join famille_core.applications a on a.id=s.app_id and a.code='grillad'
   join famille_core.plans p on p.id=s.plan_id and p.app_id=s.app_id and p.code=c.details->>'plan'
   join famille_core.payment_intents pi on pi.subscription_id=s.id and pi.status='matched' and pi.created_at>=c.created_at and pi.currency='FCFA'
   join famille_core.payment_matches pm on pm.payment_intent_id=pi.id and pm.status='confirmed' and pm.verified_at>=c.created_at
   where c.status='pending' and c.kind='renewal' and pi.expected_amount_fcfa=(c.details->>'amount')::bigint and pm.amount_fcfa=pi.expected_amount_fcfa and p.amount_fcfa=pi.expected_amount_fcfa
  ), unused as (
   select e.* from evidence e where not exists(select 1 from grillad_private.central_requests x where x.kind=e.kind and x.status='processed' and x.resolution=e.proof_id::text)
  )
  select request_id,(array_agg(proof_id order by proof_id))[1] proof_id
  from unused group by request_id having count(distinct proof_id)=1 order by min(created_at),request_id limit p_limit
 loop
  begin
   if grillad_private.central_resolve(q.request_id,'processed',q.proof_id::text) then n:=n+1;else deferred:=deferred+1;end if;
  exception when invalid_parameter_value or unique_violation then deferred:=deferred+1;
  end;
 end loop;
 return jsonb_build_object('processed',n,'deferred',deferred);
end $$;
revoke all on function grillad_private.central_reconcile(integer) from public,anon,authenticated;
grant execute on function grillad_private.central_reconcile(integer) to service_role;
create function public.grillad_central_reconcile(p_limit integer) returns jsonb language sql security invoker set search_path=pg_catalog as $$select grillad_private.central_reconcile(p_limit)$$;
revoke all on function public.grillad_central_reconcile(integer) from public,anon,authenticated;
grant execute on function public.grillad_central_reconcile(integer) to service_role;


-- source supabase/drafts/grillad_daily_v1.sql blob 498db3b54bf01bc92e39cd30a9425a46679d4dff
-- Candidate only; service hours must be configured by authorized provisioning.

create table grillad_private.service_policy(
 org uuid not null,site uuid not null,start_minute integer not null check(start_minute between 0 and 1439),
 effective_from date not null,enabled boolean not null default false,primary key(org,site),
 foreign key(org,site) references grillad_private.enabled_sites(org,site)
);
create table grillad_private.service_revisions(
 org uuid not null,site uuid not null,effective_from date not null,start_minute integer not null check(start_minute between 0 and 1439),reason text not null check(length(reason) between 1 and 300),actor uuid not null,created_at timestamptz not null default now(),
 primary key(org,site,effective_from),foreign key(org,site) references grillad_private.service_policy(org,site));
alter table grillad_private.service_revisions enable row level security;
revoke all on grillad_private.service_revisions from public,anon,authenticated;
create function grillad_private.service_boundary(p_org uuid,p_site uuid,p_day date) returns timestamptz language sql stable security invoker set search_path=pg_catalog as $$
 select (p_day::timestamp+make_interval(mins=>coalesce((select r.start_minute from grillad_private.service_revisions r where r.org=p_org and r.site=p_site and r.effective_from<=p_day order by r.effective_from desc limit 1),p.start_minute))) at time zone 'Africa/Douala'
 from grillad_private.service_policy p where p.org=p_org and p.site=p_site and p.enabled and p.effective_from<=p_day
$$;
revoke all on function grillad_private.service_boundary(uuid,uuid,date) from public,anon,authenticated;
create table grillad_private.daily_summary(
 org uuid not null,site uuid not null,service_day date not null,version integer not null check(version>0),
 starts_at timestamptz not null,ends_at timestamptz not null,data jsonb not null,generated_at timestamptz not null default now(),
 primary key(org,site,service_day,version),foreign key(org,site) references grillad_private.enabled_sites(org,site)
);
create table grillad_private.notice_read(
 org uuid not null,site uuid not null,actor uuid not null,notice_id text not null,read_at timestamptz not null default now(),
 primary key(org,site,actor,notice_id),foreign key(org,site) references grillad_private.enabled_sites(org,site)
);
create table grillad_private.notice_preference(
 org uuid not null,site uuid not null,actor uuid not null,category text not null check(category in ('sales','stock','cash','daily','attendance','connect','security','target','subscription')),
 enabled boolean not null,primary key(org,site,actor,category),foreign key(org,site) references grillad_private.enabled_sites(org,site)
);
alter table grillad_private.service_policy enable row level security;
alter table grillad_private.daily_summary enable row level security;
alter table grillad_private.notice_read enable row level security;
alter table grillad_private.notice_preference enable row level security;
revoke all on grillad_private.service_policy,grillad_private.daily_summary,grillad_private.notice_read,grillad_private.notice_preference from public,anon,authenticated;
create function grillad_private.generate_daily(p_org uuid,p_site uuid,p_day date) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare p grillad_private.service_policy%rowtype;old grillad_private.daily_summary%rowtype;lo timestamptz;hi timestamptz;v jsonb;n integer;
begin
 select * into p from grillad_private.service_policy where org=p_org and site=p_site and enabled and effective_from<=p_day;
 if not found then raise exception 'GRILLAD_SERVICE_POLICY_REQUIRED' using errcode='22023';end if;
 lo:=grillad_private.service_boundary(p_org,p_site,p_day);hi:=grillad_private.service_boundary(p_org,p_site,p_day+1);
 if hi>now() then raise exception 'GRILLAD_SERVICE_OPEN' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text,0));
 select * into old from grillad_private.daily_summary where org=p_org and site=p_site and service_day=p_day order by version desc limit 1;
 select jsonb_build_object('ca',coalesce(sum(s.total),0),'sales_count',count(distinct (s.site,coalesce(s.direct_order,s.id))) filter(where s.source='direct')+count(distinct s.connect_order) filter(where s.source='connect'),'sold',coalesce(sum(s.qty),0),
 'encaissements',(select coalesce(sum(c.amount),0) from grillad_private.cash_receipts c where c.org=p_org and c.site=p_site and c.reversed_at is null and c.recorded_at>=lo and c.recorded_at<hi),
 'cost',case when count(*) filter(where s.cost is null)>0 then null else coalesce(sum(s.qty*s.cost),0) end,
 'expenses',(select coalesce(sum(e.value),0) from grillad_private.expenses e where e.cancelled_at is null and e.org=p_org and e.site=p_site and e.created_at>=lo and e.created_at<hi),
 'prepared',(select coalesce(sum(a.qty),0) from grillad_private.preparations a where a.org=p_org and a.site=p_site and a.created_at>=lo and a.created_at<hi),
 'stock_adjustments',(select coalesce(sum(a.delta),0) from grillad_private.stock_adjustments a where a.org=p_org and a.site=p_site and a.created_at>=lo and a.created_at<hi),
 'cash_difference',(select coalesce(sum(c.counted-c.expected),0) from grillad_private.cash c where c.org=p_org and c.site=p_site and c.closed_at>=lo and c.closed_at<hi),
 'reviewed_cash_difference',(select coalesce(sum(coalesce(cr.proposed_count,c.counted)-c.expected),0) from grillad_private.cash c left join grillad_private.cash_recounts cr on cr.cash=c.id and cr.status='approved' where c.org=p_org and c.site=p_site and c.closed_at>=lo and c.closed_at<hi),
 'open_cash_count',(select count(*) from grillad_private.cash c where c.org=p_org and c.site=p_site and c.opened_at<hi and (c.closed_at is null or c.closed_at>=hi)),
 'unpaired_arrivals',(select count(*) from grillad_private.attendance a where a.org=p_org and a.site=p_site and a.kind='arrival' and a.captured_at<hi and a.captured_at>=lo and not exists(select 1 from grillad_private.attendance b where b.paired_arrival=a.id and b.captured_at<hi) and not exists(select 1 from grillad_private.missing_departures m where m.arrival=a.id and m.status='approved' and m.proposed_at<hi)),
 'manual_arrivals',(select count(*) from grillad_private.missing_arrivals m join grillad_private.attendance a on a.id=m.departure where m.org=p_org and m.site=p_site and m.status='approved' and a.captured_at>=lo and a.captured_at<hi),
 'unpaired_departures',(select count(*) from grillad_private.attendance a where a.org=p_org and a.site=p_site and a.kind='departure_without_arrival' and a.captured_at>=lo and a.captured_at<hi and not exists(select 1 from grillad_private.missing_arrivals m where m.departure=a.id and m.status='approved')),
 'manual_departures',(select count(*) from grillad_private.missing_departures m where m.org=p_org and m.site=p_site and m.status='approved' and m.proposed_at>=lo and m.proposed_at<hi),
 'target',(select amount from grillad_private.targets where org=p_org and site=p_site and day=p_day),
 'direct_ca',coalesce(sum(s.total) filter(where s.source='direct'),0),'connect_ca',coalesce(sum(s.total) filter(where s.source='connect'),0),'basis','server_confirmed_only') into v from grillad_private.sales s where s.org=p_org and s.site=p_site and s.created_at>=lo and s.created_at<hi and s.cancelled_at is null;
 v:=v||jsonb_build_object('provisional',((v->>'open_cash_count')::bigint>0 or (v->>'unpaired_arrivals')::bigint>0 or (v->>'unpaired_departures')::bigint>0),'margin',case when v->'cost'='null'::jsonb then null else (v->>'ca')::bigint-(v->>'cost')::bigint end,'operating_result',case when v->'cost'='null'::jsonb then null else (v->>'ca')::bigint-(v->>'cost')::bigint-(v->>'expenses')::bigint end);
 if old.version is not null and old.data=v and old.starts_at=lo and old.ends_at=hi then return jsonb_build_object('version',old.version,'changed',false);end if;
 n:=coalesce(old.version,0)+1;
 insert into grillad_private.daily_summary(org,site,service_day,version,starts_at,ends_at,data) values(p_org,p_site,p_day,n,lo,hi,v);
 return jsonb_build_object('version',n,'changed',true);
end $$;
create function grillad_private.daily_tick(p_limit integer default 100) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare s record;n int:=0;changed int:=0;v jsonb;
begin
 if p_limit is null or p_limit not between 1 and 500 then raise exception 'GRILLAD_LIMIT';end if;
 -- Seven-day revision sweep; older missing services are processed before recent ones.
 for s in select p.org,p.site,d::date service_day from grillad_private.service_policy p
 join grillad_private.enabled_sites e on e.org=p.org and e.site=p.site and e.enabled
 cross join lateral generate_series(p.effective_from::timestamp,(now() at time zone 'Africa/Douala')::date::timestamp,interval '1 day') d
 where p.enabled and grillad_private.service_boundary(p.org,p.site,d::date+1)<=now()
 and (d::date>=(now() at time zone 'Africa/Douala')::date-7 or not exists(select 1 from grillad_private.daily_summary x where x.org=p.org and x.site=p.site and x.service_day=d::date))
 order by d,p.org,p.site limit p_limit loop
  v:=grillad_private.generate_daily(s.org,s.site,s.service_day);n:=n+1;if (v->>'changed')::boolean then changed:=changed+1;end if;
 end loop;
 return jsonb_build_object('processed',n,'changed',changed);
end $$;
create function grillad_private.daily_list(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text;out jsonb;
begin
 r:=grillad_private.scope(p_org,p_site);if r='seller' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.service_day desc),'[]'::jsonb) into out from (select distinct on(service_day) service_day,version,starts_at,ends_at,data,generated_at from grillad_private.daily_summary where org=p_org and site=p_site order by service_day desc,version desc limit 30) x;
 return out;
end $$;
create function grillad_private.notice_feed(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text;u uuid:=auth.uid();out jsonb;preferences jsonb;security_events jsonb:='[]'::jsonb;
begin
 r:=grillad_private.scope(p_org,p_site);
 if r in ('owner','manager') then security_events:=coalesce(grillad_private.security_list(p_org,p_site)->'incidents','[]'::jsonb);end if;
 with all_events as (
 select 'event:'||e.id as id,case when action in ('sell','sell_basket') then 'sales' when action in ('prepare','adjust_stock') then 'stock' else 'cash' end as category,
 case when action in ('sell','sell_basket') then 'Vente confirmée' when action='prepare' then 'Préparation enregistrée' when action='adjust_stock' then 'Ajustement de stock enregistré' when action='cancel_expense' then 'Dépense annulée' when action='cash_recount_request' then 'Demande de recomptage enregistrée' when action='cash_recount_decide' then 'Décision de recomptage enregistrée' when action='close_cash' then 'Clôture de caisse enregistrée' else 'Dépense enregistrée' end as text,e.created_at at
 from grillad_private.events e where org=p_org and site=p_site and action in ('sell','sell_basket','prepare','adjust_stock','close_cash','expense','cancel_expense','cash_recount_request','cash_recount_decide') and (r<>'seller' or (e.actor=u and action in ('sell','sell_basket','prepare')))
 union all select 'zero-stock:'||i.id||':'||(now() at time zone 'Africa/Douala')::date,'stock','Article sans quantité disponible',((now() at time zone 'Africa/Douala')::date::timestamp at time zone 'Africa/Douala') from grillad_private.items i where i.org=p_org and i.site=p_site and i.active and i.prepared>0 and i.prepared-i.sold-i.connect_reserved=0 and r<>'seller'
 union all select 'cash-gap:'||c.id,'cash','Écart de caisse à examiner',c.closed_at from grillad_private.cash c where c.org=p_org and c.site=p_site and c.closed_at is not null and c.counted<>c.expected and r<>'seller'
 union all select 'target:'||t.day,'target','Objectif de chiffre d’affaires atteint',t.day::timestamp at time zone 'Africa/Douala' from grillad_private.targets t where t.org=p_org and t.site=p_site and t.amount>0 and t.day=(now() at time zone 'Africa/Douala')::date and r<>'seller' and (select coalesce(sum(s.total),0) from grillad_private.sales s where s.org=p_org and s.site=p_site and s.cancelled_at is null and (s.created_at at time zone 'Africa/Douala')::date=t.day)>=t.amount
 union all select 'subscription:'||s.id||':'||s.ends_at::date,'subscription','Abonnement proche de son échéance',s.ends_at-interval '3 days' from famille_core.subscriptions s join famille_core.applications a on a.id=s.app_id where s.organization_id=p_org and a.code='grillad' and s.status='active' and s.ends_at between now() and now()+interval '3 days' and r='owner'
 union all select 'daily:'||service_day,'daily','Point journalier disponible',max(generated_at) from grillad_private.daily_summary where org=p_org and site=p_site and r<>'seller' group by service_day
 union all select 'attendance:'||a.id,'attendance','Pointage confirmé',a.received_at from grillad_private.attendance a where org=p_org and site=p_site and (r<>'seller' or a.actor=u)
 union all select 'correction:'||c.id,'attendance','Régularisation de pointage demandée',c.requested_at from grillad_private.attendance_corrections c where c.org=p_org and c.site=p_site and (r<>'seller' or c.requester=u)
 union all select 'decision:'||c.id,'attendance',case when c.status='approved' then 'Régularisation approuvée' else 'Régularisation refusée' end,c.decided_at from grillad_private.attendance_corrections c where c.org=p_org and c.site=p_site and c.status<>'pending' and (r<>'seller' or c.requester=u)
 union all select 'missing-arrival:'||m.id,'attendance','Arrivée manquante déclarée',m.requested_at from grillad_private.missing_arrivals m where m.org=p_org and m.site=p_site and (r<>'seller' or m.requester=u)
 union all select 'missing-arrival-decision:'||m.id,'attendance','Décision arrivée manquante',m.decided_at from grillad_private.missing_arrivals m where m.org=p_org and m.site=p_site and m.status<>'pending' and (r<>'seller' or m.requester=u)
 union all select 'missing:'||m.id,'attendance','Départ manquant déclaré',m.requested_at from grillad_private.missing_departures m where m.org=p_org and m.site=p_site and (r<>'seller' or m.requester=u)
 union all select 'missing-decision:'||m.id,'attendance',case when m.status='approved' then 'Départ manuel approuvé' else 'Départ manuel refusé' end,m.decided_at from grillad_private.missing_departures m where m.org=p_org and m.site=p_site and m.status<>'pending' and (r<>'seller' or m.requester=u)
 union all select 'connect:'||o.id,'connect','Commande GRILLAD Connect reçue',o.created_at from grillad_private.connect_orders o where o.org=p_org and o.site=p_site and r<>'seller'
 union all select 'connect:'||h.order_id||':'||h.event,'connect','Statut GRILLAD Connect actualisé',h.created_at from grillad_private.connect_history h join grillad_private.connect_orders o on o.id=h.order_id where o.org=p_org and o.site=p_site and r<>'seller'
 union all select 'security:'||(i->>'id'),'security','Incident de sécurité signalé',(i->>'observed_at')::timestamptz from jsonb_array_elements(security_events) i where r<>'seller'
 ),recent as(select e.* from all_events e left join grillad_private.notice_preference p on p.org=p_org and p.site=p_site and p.actor=u and p.category=e.category where coalesce(p.enabled,true) order by e.at desc,e.id limit 100)
 select coalesce(jsonb_agg(jsonb_build_object('id',e.id,'category',e.category,'text',e.text,'at',e.at,'read',rr.read_at is not null) order by e.at desc,e.id),'[]'::jsonb) into out from recent e left join grillad_private.notice_read rr on rr.org=p_org and rr.site=p_site and rr.actor=u and rr.notice_id=e.id;
 select coalesce(jsonb_object_agg(category,enabled),'{}'::jsonb) into preferences from grillad_private.notice_preference where org=p_org and site=p_site and actor=u;
 return jsonb_build_object('items',out,'preferences',preferences);
end $$;
create function grillad_private.notice_ack(p_org uuid,p_site uuid,p_id text) returns boolean language plpgsql security definer set search_path=pg_catalog as $$
begin
 if p_id is null or not exists(select 1 from jsonb_array_elements(grillad_private.notice_feed(p_org,p_site)->'items') a where a->>'id'=p_id) then raise exception 'GRILLAD_NOTICE' using errcode='42501';end if;
 insert into grillad_private.notice_read(org,site,actor,notice_id) values(p_org,p_site,auth.uid(),p_id) on conflict do nothing;return true;
end $$;
create function grillad_private.notice_set(p_org uuid,p_site uuid,p_category text,p_enabled boolean) returns boolean language plpgsql security definer set search_path=pg_catalog as $$
begin
 perform grillad_private.scope(p_org,p_site);
 insert into grillad_private.notice_preference values(p_org,p_site,auth.uid(),p_category,p_enabled) on conflict(org,site,actor,category) do update set enabled=excluded.enabled;
 return true;
end $$;
create function public.grillad_daily_tick(p_limit integer) returns jsonb language sql security invoker set search_path=pg_catalog as $$select grillad_private.daily_tick(p_limit)$$;
create function public.grillad_daily_list(p_org uuid,p_site uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.daily_list(p_org,p_site)$$;
create function public.grillad_notice_feed(p_org uuid,p_site uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.notice_feed(p_org,p_site)$$;
create function public.grillad_notice_ack(p_org uuid,p_site uuid,p_id text) returns boolean language sql security invoker set search_path=pg_catalog as $$select grillad_private.notice_ack(p_org,p_site,p_id)$$;
create function public.grillad_notice_set(p_org uuid,p_site uuid,p_category text,p_enabled boolean) returns boolean language sql security invoker set search_path=pg_catalog as $$select grillad_private.notice_set(p_org,p_site,p_category,p_enabled)$$;
revoke all on function grillad_private.generate_daily(uuid,uuid,date),grillad_private.daily_tick(integer),public.grillad_daily_tick(integer),grillad_private.daily_list(uuid,uuid),public.grillad_daily_list(uuid,uuid),grillad_private.notice_feed(uuid,uuid),public.grillad_notice_feed(uuid,uuid),grillad_private.notice_ack(uuid,uuid,text),public.grillad_notice_ack(uuid,uuid,text),grillad_private.notice_set(uuid,uuid,text,boolean),public.grillad_notice_set(uuid,uuid,text,boolean) from public,anon,authenticated;
grant execute on function grillad_private.daily_tick(integer),public.grillad_daily_tick(integer) to service_role;
grant execute on function grillad_private.daily_list(uuid,uuid),public.grillad_daily_list(uuid,uuid),grillad_private.notice_feed(uuid,uuid),public.grillad_notice_feed(uuid,uuid),grillad_private.notice_ack(uuid,uuid,text),public.grillad_notice_ack(uuid,uuid,text),grillad_private.notice_set(uuid,uuid,text,boolean),public.grillad_notice_set(uuid,uuid,text,boolean) to authenticated;


-- source supabase/drafts/grillad_connect_v1.sql blob d55a65a833906d33e4c45eedb3599cabfb975564
-- GRILLAD side only, local candidate. Do not activate links before the bilateral contract is reviewed.

create table grillad_private.connect_links(
 id uuid primary key default gen_random_uuid(),org uuid not null,site uuid not null,zipple_org uuid not null,zipple_site uuid not null,
 token_hash text not null unique check(token_hash~'^[0-9a-f]{64}$'),enabled boolean not null default false,
 grillad_approved boolean not null default false,zipple_approved boolean not null default false,expires_at timestamptz not null,
 foreign key(org,site) references grillad_private.enabled_sites(org,site),foreign key(zipple_site,zipple_org) references famille_core.locations(id,organization_id),
 unique(id,org,site)
);
create table grillad_private.connect_catalog(
 link uuid not null,org uuid not null,site uuid not null,item uuid not null,
 primary key(link,item),foreign key(link,org,site) references grillad_private.connect_links(id,org,site),
 foreign key(item,org,site) references grillad_private.items(id,org,site)
);
create table grillad_private.connect_orders(
 id uuid primary key,link uuid not null,org uuid not null,site uuid not null,
 status text not null default 'submitted' check(status in ('submitted','accepted','preparing','ready','handed','refused','cancelled')),
 request jsonb not null,total bigint not null check(total>0),created_at timestamptz not null default now(),updated_at timestamptz not null default now(),
 foreign key(link,org,site) references grillad_private.connect_links(id,org,site),unique(id,org,site)
);
create table grillad_private.connect_lines(
 order_id uuid not null,org uuid not null,site uuid not null,item uuid not null,qty bigint not null check(qty>0),
 price bigint not null check(price>0),cost bigint,primary key(order_id,item),
 foreign key(order_id,org,site) references grillad_private.connect_orders(id,org,site),
 foreign key(item,org,site) references grillad_private.items(id,org,site)
);
create table grillad_private.connect_history(
 order_id uuid not null references grillad_private.connect_orders(id),event uuid not null,actor uuid not null,
 status text not null,request jsonb not null,created_at timestamptz not null default now(),primary key(order_id,event)
);
alter table grillad_private.connect_links enable row level security;
alter table grillad_private.connect_catalog enable row level security;
alter table grillad_private.connect_orders enable row level security;
alter table grillad_private.connect_lines enable row level security;
alter table grillad_private.connect_history enable row level security;
revoke all on grillad_private.connect_links,grillad_private.connect_catalog,grillad_private.connect_orders,grillad_private.connect_lines,grillad_private.connect_history from public,anon,authenticated;
-- No authorization by QR alone beyond the limited public catalogue/order/status routes.
create function grillad_private.connect_active(p_link uuid) returns boolean language sql stable security definer set search_path=pg_catalog as $$
 select exists(select 1 from grillad_private.connect_links l
 join grillad_private.enabled_sites e on e.org=l.org and e.site=l.site and e.enabled
 join famille_core.locations zs on zs.id=l.zipple_site and zs.organization_id=l.zipple_org and zs.status='active'
 join famille_core.applications za on za.code='zipple' and za.status='active'
 join famille_core.organization_apps zo on zo.organization_id=l.zipple_org and zo.app_id=za.id and zo.status='active'
 join famille_core.applications ga on ga.code='grillad' and ga.status='active'
 join famille_core.organization_apps goa on goa.organization_id=l.org and goa.app_id=ga.id and goa.status='active'
 where l.id=p_link and l.enabled and l.grillad_approved and l.zipple_approved and l.expires_at>now()
 and exists(select 1 from famille_core.subscriptions s join famille_core.plans p on p.id=s.plan_id and p.app_id=s.app_id where s.organization_id=l.org and s.app_id=ga.id and s.status='active' and (s.starts_at is null or s.starts_at<=now()) and s.ends_at>now() and p.status='active' and ((p.code='grillad_premium_month' and p.amount_fcfa=6000 and p.billing_period='monthly') or (p.code='grillad_premium_year' and p.amount_fcfa=60000 and p.billing_period='yearly')))
 and exists(select 1 from famille_core.subscriptions s where s.organization_id=l.zipple_org and s.app_id=za.id and s.status='active' and (s.starts_at is null or s.starts_at<=now()) and s.ends_at>now()))
$$;
create function grillad_private.connect_qr(p_hash text) returns grillad_private.connect_links language plpgsql stable security definer set search_path=pg_catalog as $$
declare l grillad_private.connect_links%rowtype;
begin
 select * into l from grillad_private.connect_links where token_hash=p_hash;
 if not found or not grillad_private.connect_active(l.id) then raise exception 'GRILLAD_PARTNER_UNAVAILABLE' using errcode='42501';end if;
 return l;
end $$;
create function grillad_private.connect_public_catalog(p_hash text) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare l grillad_private.connect_links%rowtype;v jsonb;
begin
 l:=grillad_private.connect_qr(p_hash);
 select coalesce(jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'family',i.family,'price',i.price,'available',i.prepared-i.sold-i.connect_reserved>0) order by i.name),'[]'::jsonb) into v from grillad_private.connect_catalog c join grillad_private.items i on i.id=c.item and i.org=c.org and i.site=c.site where c.link=l.id and i.active;
 return jsonb_build_object('merchant','GRILLAD','currency','FCFA','payment','separate_cash_candidate','items',v);
end $$;
create function grillad_private.connect_submit(p_hash text,p_order uuid,p_lines jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare l grillad_private.connect_links%rowtype;o grillad_private.connect_orders%rowtype;i grillad_private.items%rowtype;line jsonb;item_id uuid;q bigint;t bigint:=0;
begin
 l:=grillad_private.connect_qr(p_hash);
 if p_order is null or p_lines is null or jsonb_typeof(p_lines)<>'array' or jsonb_array_length(p_lines) not between 1 and 20 or octet_length(p_lines::text)>10000 then raise exception 'GRILLAD_ORDER' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended(l.org::text||':'||l.site::text,0));
 l:=grillad_private.connect_qr(p_hash);
 select * into o from grillad_private.connect_orders where id=p_order;
 if found then
  if o.link<>l.id or o.request<>p_lines then raise exception 'GRILLAD_REPLAY_CONFLICT' using errcode='22023';end if;
  return jsonb_build_object('id',o.id,'status',o.status,'total',o.total);
 end if;
 -- Abuse guard on unconfirmed QR requests, not a commercial point/seller limit.
 if (select count(*) from grillad_private.connect_orders where link=l.id and status='submitted')>=50 or (select count(*) from grillad_private.connect_orders where link=l.id and created_at>now()-interval '1 minute')>=10 then raise exception 'GRILLAD_QUEUE_BUSY' using errcode='22023';end if;
 for line in select value from jsonb_array_elements(p_lines) loop
  item_id:=(line->>'item')::uuid;q:=(line->>'qty')::bigint;
  if q is null or q not between 1 and 1000 or (select count(*) from jsonb_array_elements(p_lines) z where z->>'item'=item_id::text)<>1 then raise exception 'GRILLAD_ORDER_LINE' using errcode='22023';end if;
  select x.* into i from grillad_private.items x join grillad_private.connect_catalog c on c.item=x.id and c.org=x.org and c.site=x.site where c.link=l.id and x.id=item_id and x.active;
  if not found or q>i.prepared-i.sold-i.connect_reserved then raise exception 'GRILLAD_NOT_AVAILABLE' using errcode='22023';end if;
  t:=t+q*i.price;
 end loop;
 insert into grillad_private.connect_orders(id,link,org,site,request,total) values(p_order,l.id,l.org,l.site,p_lines,t);
 for line in select value from jsonb_array_elements(p_lines) loop
  item_id:=(line->>'item')::uuid;q:=(line->>'qty')::bigint;
  select * into i from grillad_private.items where id=item_id and org=l.org and site=l.site;
  insert into grillad_private.connect_lines values(p_order,l.org,l.site,i.id,q,i.price,i.cost);
 end loop;
 return jsonb_build_object('id',p_order,'status','submitted','total',t,'reserved',false);
end $$;
create function grillad_private.connect_public_status(p_hash text,p_order uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare l grillad_private.connect_links%rowtype;o grillad_private.connect_orders%rowtype;
begin
 l:=grillad_private.connect_qr(p_hash);select * into o from grillad_private.connect_orders where id=p_order and link=l.id;
 if not found then raise exception 'GRILLAD_ORDER_DENIED' using errcode='42501';end if;
 return jsonb_build_object('id',o.id,'status',o.status,'total',o.total);
end $$;
create function grillad_private.connect_list(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text;v jsonb;links jsonb;
begin
 r:=grillad_private.scope(p_org,p_site);
 if r='seller' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc),'[]'::jsonb) into v from (
 select o.id,o.status,o.total,o.created_at,o.updated_at,(select coalesce(jsonb_agg(jsonb_build_object('name',i.name,'qty',c.qty,'price',c.price)),'[]'::jsonb) from grillad_private.connect_lines c join grillad_private.items i on i.id=c.item where c.order_id=o.id) lines
 from grillad_private.connect_orders o where o.org=p_org and o.site=p_site order by o.created_at desc limit 100) x;
 if r='owner' then select coalesce(jsonb_agg(jsonb_build_object('id',l.id,'partner',z.name,'enabled',l.enabled,'available',grillad_private.connect_active(l.id),'grillad_approved',l.grillad_approved,'zipple_approved',l.zipple_approved,'expires_at',l.expires_at,'items',coalesce((select jsonb_agg(c.item order by c.item) from grillad_private.connect_catalog c where c.link=l.id),'[]'::jsonb)) order by z.name,l.id),'[]'::jsonb) into links from grillad_private.connect_links l join famille_core.locations z on z.id=l.zipple_site and z.organization_id=l.zipple_org where l.org=p_org and l.site=p_site;end if;
 return jsonb_build_object('available',exists(select 1 from grillad_private.connect_links l where org=p_org and site=p_site and grillad_private.connect_active(l.id)),'orders',v,'links',coalesce(links,'[]'::jsonb));
end $$;
create function grillad_private.connect_transition(p_org uuid,p_site uuid,p_order uuid,p_event uuid,p_next text,p_received bigint,p_reason text) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare r text;o grillad_private.connect_orders%rowtype;c grillad_private.cash%rowtype;x record;prev grillad_private.connect_history%rowtype;req jsonb;
begin
 r:=grillad_private.scope(p_org,p_site);if r='seller' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 if p_event is null or p_next not in ('accepted','preparing','ready','handed','refused','cancelled') or p_next is null then raise exception 'GRILLAD_STATUS' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text,0));
 r:=grillad_private.scope(p_org,p_site);if r='seller' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 select * into o from grillad_private.connect_orders where id=p_order and org=p_org and site=p_site;
 if not found then raise exception 'GRILLAD_ORDER_DENIED' using errcode='42501';end if;
 req:=jsonb_build_object('next',p_next,'received',p_received,'reason',p_reason);
 select * into prev from grillad_private.connect_history where order_id=p_order and event=p_event;
 if found then
  if prev.actor<>auth.uid() or prev.request<>req then raise exception 'GRILLAD_REPLAY_CONFLICT' using errcode='22023';end if;
  return jsonb_build_object('id',p_order,'status',prev.status);
 end if;
 if p_next='accepted' and o.status='submitted' then
  if not grillad_private.connect_active(o.link) then raise exception 'GRILLAD_PARTNER_UNAVAILABLE' using errcode='42501';end if;
  for x in select l.*,i.prepared-i.sold-i.connect_reserved remaining,i.price current_price,i.active from grillad_private.connect_lines l join grillad_private.items i on i.id=l.item where l.order_id=p_order loop
   if not x.active or x.qty>x.remaining or x.price<>x.current_price then raise exception 'GRILLAD_STOCK_OR_PRICE_CHANGED' using errcode='22023';end if;
   update grillad_private.items set connect_reserved=connect_reserved+x.qty where id=x.item;
  end loop;
 elsif p_next='preparing' and o.status='accepted' then null;
 elsif p_next='ready' and o.status='preparing' then null;
 elsif p_next='handed' and o.status='ready' then
  if p_received is null or p_received<>o.total then raise exception 'GRILLAD_SEPARATE_CASH_REQUIRED' using errcode='22023';end if;
  select * into c from grillad_private.cash where org=p_org and site=p_site and closed_at is null;
  if not found then raise exception 'GRILLAD_CASH_CLOSED' using errcode='22023';end if;
  for x in select * from grillad_private.connect_lines where order_id=p_order loop
   update grillad_private.items set connect_reserved=connect_reserved-x.qty,sold=sold+x.qty where id=x.item;
   insert into grillad_private.sales(id,org,site,item,cash,actor,qty,price,cost,source,connect_order) values(gen_random_uuid(),p_org,p_site,x.item,c.id,auth.uid(),x.qty,x.price,x.cost,'connect',p_order);
  end loop;
  insert into grillad_private.cash_receipts(id,org,site,cash,actor,source,amount) values(p_order,p_org,p_site,c.id,auth.uid(),'connect',p_received);
 elsif (p_next='refused' and o.status='submitted') or (p_next='cancelled' and o.status in ('submitted','accepted','preparing','ready')) then
  if p_reason is null or length(btrim(p_reason)) not between 1 and 300 then raise exception 'GRILLAD_REASON' using errcode='22023';end if;
  if o.status in ('accepted','preparing','ready') then
   for x in select * from grillad_private.connect_lines where order_id=p_order loop update grillad_private.items set connect_reserved=connect_reserved-x.qty where id=x.item;end loop;
  end if;
 else raise exception 'GRILLAD_STATUS' using errcode='22023';end if;
 update grillad_private.connect_orders set status=p_next,updated_at=now() where id=p_order;
 insert into grillad_private.connect_history(order_id,event,actor,status,request) values(p_order,p_event,auth.uid(),p_next,req);
 return jsonb_build_object('id',p_order,'status',p_next);
end $$;
create function public.grillad_connect_catalog(p_hash text) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.connect_public_catalog(p_hash)$$;
create function public.grillad_connect_submit(p_hash text,p_order uuid,p_lines jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $$select grillad_private.connect_submit(p_hash,p_order,p_lines)$$;
create function public.grillad_connect_status(p_hash text,p_order uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.connect_public_status(p_hash,p_order)$$;
create function public.grillad_connect_list(p_org uuid,p_site uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.connect_list(p_org,p_site)$$;
create function public.grillad_connect_transition(p_org uuid,p_site uuid,p_order uuid,p_event uuid,p_next text,p_received bigint,p_reason text) returns jsonb language sql security invoker set search_path=pg_catalog as $$select grillad_private.connect_transition(p_org,p_site,p_order,p_event,p_next,p_received,p_reason)$$;
revoke all on function grillad_private.connect_active(uuid),grillad_private.connect_qr(text),grillad_private.connect_public_catalog(text),grillad_private.connect_submit(text,uuid,jsonb),grillad_private.connect_public_status(text,uuid),grillad_private.connect_list(uuid,uuid),grillad_private.connect_transition(uuid,uuid,uuid,uuid,text,bigint,text),public.grillad_connect_catalog(text),public.grillad_connect_submit(text,uuid,jsonb),public.grillad_connect_status(text,uuid),public.grillad_connect_list(uuid,uuid),public.grillad_connect_transition(uuid,uuid,uuid,uuid,text,bigint,text) from public,anon,authenticated;
grant execute on function grillad_private.connect_public_catalog(text),grillad_private.connect_submit(text,uuid,jsonb),grillad_private.connect_public_status(text,uuid),public.grillad_connect_catalog(text),public.grillad_connect_submit(text,uuid,jsonb),public.grillad_connect_status(text,uuid) to service_role;
grant execute on function grillad_private.connect_list(uuid,uuid),grillad_private.connect_transition(uuid,uuid,uuid,uuid,text,bigint,text),public.grillad_connect_list(uuid,uuid),public.grillad_connect_transition(uuid,uuid,uuid,uuid,text,bigint,text) to authenticated;
-- Manage only an already provisioned bilateral link. Neither partner approval nor QR secrets are changed here.
create function grillad_private.connect_configure(p_org uuid,p_site uuid,p_action text,p_payload jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare link_row grillad_private.connect_links%rowtype;item_id uuid;desired boolean;why text;
begin
 if grillad_private.scope(p_org,p_site)<>'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 why:=btrim(p_payload->>'reason');if why is null or length(why) not between 1 and 300 or jsonb_typeof(p_payload->'enabled') is distinct from 'boolean' then raise exception 'GRILLAD_CONNECT_CONFIG' using errcode='22023';end if;
 desired:=(p_payload->>'enabled')::boolean;
 select * into link_row from grillad_private.connect_links where id=(p_payload->>'link')::uuid and org=p_org and site=p_site for update;
 if not found then raise exception 'GRILLAD_PARTNER_UNAVAILABLE' using errcode='42501';end if;
 if p_action='connect_item_set' then
  item_id:=(p_payload->>'item')::uuid;
  if not exists(select 1 from grillad_private.items where id=item_id and org=p_org and site=p_site and (active or not desired)) then raise exception 'GRILLAD_ITEM' using errcode='42501';end if;
  if desired then
   if not grillad_private.connect_active(link_row.id) then raise exception 'GRILLAD_PARTNER_UNAVAILABLE' using errcode='42501';end if;
   insert into grillad_private.connect_catalog(link,org,site,item) values(link_row.id,p_org,p_site,item_id) on conflict(link,item) do nothing;
  else delete from grillad_private.connect_catalog where link=link_row.id and item=item_id and org=p_org and site=p_site;end if;
  return jsonb_build_object('link',link_row.id,'item',item_id,'enabled',desired);
 elsif p_action='connect_link_set' then
  if not desired and exists(select 1 from grillad_private.connect_orders where link=link_row.id and status in ('submitted','accepted','preparing','ready')) then raise exception 'GRILLAD_CONNECT_OPEN_ORDERS' using errcode='22023';end if;
  update grillad_private.connect_links set enabled=desired where id=link_row.id;
  if desired and not grillad_private.connect_active(link_row.id) then raise exception 'GRILLAD_PARTNER_UNAVAILABLE' using errcode='42501';end if;
  return jsonb_build_object('link',link_row.id,'enabled',desired);
 end if;
 raise exception 'GRILLAD_ACTION' using errcode='22023';
end $$;
revoke all on function grillad_private.connect_configure(uuid,uuid,text,jsonb) from public,anon,authenticated;


-- source supabase/drafts/grillad_pilotage_v1.sql blob 80b40bbd2df5bd52b798281678d243f0c15b027c
-- Candidate, no production migration. Independent by default, consolidation explicitly provisioned.

create table grillad_private.pilotage_policy(org uuid primary key references famille_core.organizations(id),centralized boolean not null default false);
alter table grillad_private.pilotage_policy enable row level security;
revoke all on grillad_private.pilotage_policy from public,anon,authenticated;
create function grillad_private.report(p_org uuid,p_site uuid,p_from date,p_to date,p_network boolean,p_family text,p_actor uuid,p_item uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text;site_ids uuid[];v jsonb;detail jsonb;lo timestamptz;hi timestamptz;
begin
 r:=grillad_private.scope(p_org,p_site);
 if r='seller' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 if p_from is null or p_to is null or p_to<p_from or p_to-p_from>366 or p_network is null or (p_family is not null and p_family not in ('Porc','Poulet','Poisson','Brochettes','Omelettes')) then raise exception 'GRILLAD_REPORT_FILTER' using errcode='22023';end if;
 if p_network then
  if r<>'owner' or not exists(select 1 from grillad_private.pilotage_policy where org=p_org and centralized) then raise exception 'GRILLAD_NETWORK_DENIED' using errcode='42501';end if;
  select array_agg(q.site) into site_ids from (select (x->>'site')::uuid site from jsonb_array_elements(grillad_private.workspace()) x where (x->>'org')::uuid=p_org and x->>'role'='owner'
  union select e.site from grillad_private.enabled_sites e where e.org=p_org and not e.enabled and famille_core.can_access_outlet(p_org,famille_core.current_app_id(),e.site) and exists(select 1 from famille_private.account_app_access g where g.user_id=auth.uid() and g.app_code='grillad' and g.organization_id=p_org and (g.location_id is null or g.location_id=e.site) and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now())) and exists(select 1 from famille_core.subscriptions s join famille_core.plans p on p.id=s.plan_id and p.app_id=s.app_id where s.organization_id=p_org and s.app_id=famille_core.current_app_id() and ((s.status='active' and (s.starts_at is null or s.starts_at<=now()) and s.ends_at>=now()) or (s.status='past_due' and s.grace_until>=now())) and p.code in ('grillad_premium_month','grillad_premium_year') and p.status='active'))q;
 else site_ids:=array[p_site];end if;
 if coalesce(cardinality(site_ids),0)=0 then raise exception 'GRILLAD_SCOPE' using errcode='42501';end if;
 lo:=p_from::timestamp at time zone 'Africa/Douala';hi:=(p_to+1)::timestamp at time zone 'Africa/Douala';
 -- Costs of a filtered slice may be known; site expenses are not attributed to articles/sellers without a rule.
 with selected as (
 select s.*,i.family from grillad_private.sales s join grillad_private.items i on i.id=s.item and i.org=s.org and i.site=s.site
 where s.org=p_org and s.site=any(site_ids) and not(s.cancelled_at is not null) and s.created_at>=lo and s.created_at<hi
 and (p_family is null or i.family=p_family) and (p_actor is null or s.actor=p_actor) and (p_item is null or s.item=p_item))
 select jsonb_build_object('ca',coalesce(sum(total),0),'encaissements',case when p_family is not null or p_actor is not null or p_item is not null then null else (select coalesce(sum(c.amount),0) from grillad_private.cash_receipts c where c.org=p_org and c.site=any(site_ids) and c.reversed_at is null and c.recorded_at>=lo and c.recorded_at<hi) end,'sales_count',count(distinct (site,coalesce(direct_order,id))) filter(where source='direct')+count(distinct connect_order) filter(where source='connect'),'quantity',coalesce(sum(qty),0),
 'direct_ca',coalesce(sum(total) filter(where source='direct'),0),'connect_ca',coalesce(sum(total) filter(where source='connect'),0),
 'cost',case when count(*) filter(where cost is null)>0 then null else coalesce(sum(qty*cost),0) end,
 'expenses',case when p_family is not null or p_actor is not null or p_item is not null then null else (select coalesce(sum(e.value),0) from grillad_private.expenses e where e.cancelled_at is null and e.org=p_org and e.site=any(site_ids) and e.created_at>=lo and e.created_at<hi) end,
 'expenses_by_category',case when p_family is not null or p_actor is not null or p_item is not null then null else (select coalesce(jsonb_agg(to_jsonb(q) order by q.category),'[]'::jsonb) from (select category,sum(value) amount,count(*) count from grillad_private.expenses e where e.org=p_org and e.site=any(site_ids) and e.cancelled_at is null and e.created_at>=lo and e.created_at<hi group by category)q) end,
 'purchase_amount',case when p_family is not null or p_actor is not null or p_item is not null then null else (select coalesce(sum(p.amount),0) from grillad_private.purchases p where p.org=p_org and p.site=any(site_ids) and p.cancelled_at is null and p.received_at>=lo and p.received_at<hi) end,
 'purchases_by_supplier',case when p_family is not null or p_actor is not null or p_item is not null then null else (select coalesce(jsonb_agg(to_jsonb(q) order by q.supplier),'[]'::jsonb) from (select supplier,sum(amount) amount,count(*) count from grillad_private.purchases p where p.org=p_org and p.site=any(site_ids) and p.cancelled_at is null and p.received_at>=lo and p.received_at<hi group by supplier)q) end,
 'by_family',coalesce((select jsonb_agg(to_jsonb(q) order by q.family) from (select family,coalesce(sum(total),0) ca,sum(qty) quantity from selected group by family)q),'[]'::jsonb),
 'by_seller',coalesce((select jsonb_agg(to_jsonb(q) order by q.actor) from (select actor,coalesce(sum(total),0) ca,sum(qty) quantity from selected group by actor)q),'[]'::jsonb)) into v from selected;
 select coalesce(jsonb_agg(jsonb_build_object('site',l.id,'name',l.name,'enabled',(select e.enabled from grillad_private.enabled_sites e where e.org=p_org and e.site=l.id),'ca',coalesce(s.ca,0),'expenses',case when p_family is not null or p_actor is not null or p_item is not null then null else coalesce(e.charges,0) end) order by l.name,l.id),'[]'::jsonb) into detail
 from famille_core.locations l left join lateral(select sum(a.total) ca from grillad_private.sales a join grillad_private.items i on i.id=a.item where a.org=p_org and a.site=l.id and a.cancelled_at is null and a.created_at>=lo and a.created_at<hi and (p_family is null or i.family=p_family) and (p_actor is null or a.actor=p_actor) and (p_item is null or a.item=p_item))s on true
 left join lateral(select sum(value) charges from grillad_private.expenses where cancelled_at is null and org=p_org and site=l.id and created_at>=lo and created_at<hi)e on true where l.organization_id=p_org and l.id=any(site_ids);
 return v||jsonb_build_object('sites',detail,'network',p_network,'from',p_from,'to',p_to,'generated_at',now(),'basis','confirmed_server_only','cash_assumption','cash_candidate_only');
end $$;
create function grillad_private.pilotage_status(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text;plan text;v jsonb;service jsonb;candidates jsonb:='[]'::jsonb;site_directory jsonb:='[]'::jsonb;service_revisions jsonb:='[]'::jsonb;central_requests jsonb:='[]'::jsonb;
begin
 r:=grillad_private.scope(p_org,p_site);
 select p.code into plan from famille_core.subscriptions s join famille_core.plans p on p.id=s.plan_id and p.app_id=s.app_id join famille_core.applications a on a.id=s.app_id where a.code='grillad' and s.organization_id=p_org and ((s.status='active' and (s.starts_at is null or s.starts_at<=now()) and (s.ends_at is null or s.ends_at>=now())) or (s.status='past_due' and s.grace_until>=now())) and p.status='active' and p.code in ('grillad_access_month','grillad_access_year','grillad_premium_month','grillad_premium_year') limit 1;
 if r='seller' then return jsonb_build_object('role',r,'network_allowed',false);end if;
 select coalesce(jsonb_agg(jsonb_build_object('id',m.user_id,'role',ra.role_code) order by m.user_id),'[]'::jsonb) into v from famille_core.memberships m join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id where m.organization_id=p_org and m.app_id=famille_core.current_app_id() and m.status='active' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) and (ra.location_id=p_site or (ra.role_code='owner' and ra.location_id is null));
 select jsonb_build_object('start_minute',coalesce(v.start_minute,p.start_minute),'effective_from',coalesce(v.effective_from,p.effective_from),'enabled',p.enabled) into service from grillad_private.service_policy p left join lateral(select start_minute,effective_from from grillad_private.service_revisions where org=p_org and site=p_site and effective_from<=(now() at time zone 'Africa/Douala')::date order by effective_from desc limit 1)v on true where p.org=p_org and p.site=p_site;
 select coalesce(jsonb_agg(jsonb_build_object('start_minute',v.start_minute,'effective_from',v.effective_from,'reason',v.reason) order by v.effective_from),'[]'::jsonb) into service_revisions from grillad_private.service_revisions v where v.org=p_org and v.site=p_site;
 if r='owner' then
  select coalesce(jsonb_agg(jsonb_build_object('id',x.id,'kind',x.kind,'status',x.status,'created_at',x.created_at,'label',case when x.kind='employee' then x.details->>'name' else x.details->>'plan' end,'amount',x.details->'amount','role',x.details->>'role','site',x.site) order by x.created_at desc),'[]'::jsonb) into central_requests from (select * from grillad_private.central_requests where org=p_org and site=p_site order by created_at desc limit 50)x;
  select coalesce(jsonb_agg(jsonb_build_object('site',e.site,'name',l.name,'enabled',e.enabled) order by l.name),'[]'::jsonb) into site_directory from grillad_private.enabled_sites e join famille_core.locations l on l.id=e.site and l.organization_id=e.org where e.org=p_org and famille_core.can_access_outlet(p_org,famille_core.current_app_id(),e.site) and exists(select 1 from famille_private.account_app_access g where g.user_id=auth.uid() and g.app_code='grillad' and g.organization_id=p_org and (g.location_id is null or g.location_id=e.site) and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now()));
  select coalesce(jsonb_agg(jsonb_build_object('id',m.user_id,'role',coalesce((select ra.role_code from famille_core.role_assignments ra where ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=p_org and ra.location_id=p_site and ra.status='active' and ra.role_code in ('manager','seller') and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) order by case when ra.role_code='manager' then 0 else 1 end limit 1),'none')) order by m.user_id),'[]'::jsonb) into candidates
  from famille_core.memberships m join famille_core.client_app_access a on a.user_id=m.user_id and a.app_id=m.app_id and a.status='granted'
  where m.organization_id=p_org and m.app_id=famille_core.current_app_id() and m.status='active' and m.user_id<>auth.uid()
  and not exists(select 1 from famille_core.role_assignments ra where ra.membership_id=m.id and ra.role_code='owner' and ra.status='active')
  and exists(select 1 from famille_private.account_app_access g where g.user_id=m.user_id and g.app_code='grillad' and g.organization_id=p_org and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now()));
 end if;
 return jsonb_build_object('role',r,'plan',plan,'service',service,'service_revisions',service_revisions,'central_requests',central_requests,'team_candidates',candidates,'site_directory',site_directory,'network_allowed',r='owner' and coalesce((select centralized from grillad_private.pilotage_policy where org=p_org),false),'team',v);
end $$;
create function public.grillad_report(p_org uuid,p_site uuid,p_from date,p_to date,p_network boolean,p_family text,p_actor uuid,p_item uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.report(p_org,p_site,p_from,p_to,p_network,p_family,p_actor,p_item)$$;
create function public.grillad_pilotage_status(p_org uuid,p_site uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.pilotage_status(p_org,p_site)$$;
revoke all on function grillad_private.report(uuid,uuid,date,date,boolean,text,uuid,uuid),public.grillad_report(uuid,uuid,date,date,boolean,text,uuid,uuid),grillad_private.pilotage_status(uuid,uuid),public.grillad_pilotage_status(uuid,uuid) from public,anon,authenticated;
grant execute on function grillad_private.report(uuid,uuid,date,date,boolean,text,uuid,uuid),public.grillad_report(uuid,uuid,date,date,boolean,text,uuid,uuid),grillad_private.pilotage_status(uuid,uuid),public.grillad_pilotage_status(uuid,uuid) to authenticated;


-- source supabase/drafts/grillad_security_v1.sql blob a74c117c2d3f4d6df52945141105fb51c6554b7d
-- GRILLAD read-only boundary for NAXA SECURITY; actual gateway not present in audited source.

create table grillad_private.security_links(org uuid not null,site uuid not null,security_site uuid not null,security_org uuid not null,enabled boolean not null default false,
 primary key(org,site),foreign key(org,site) references grillad_private.enabled_sites(org,site),
 foreign key(security_site,security_org) references famille_core.locations(id,organization_id));
create table grillad_private.camera_inventory(org uuid not null,site uuid not null,camera uuid not null,label text not null check(length(label) between 1 and 120),health text not null check(health in ('online','offline','unknown')),observed_at timestamptz not null,primary key(org,site,camera),foreign key(org,site) references grillad_private.security_links(org,site));
create table grillad_private.security_incidents(org uuid not null,site uuid not null,id uuid not null,camera uuid,category text not null check(category in ('intrusion','offline','tamper','fire','other')),observed_at timestamptz not null,primary key(org,site,id),foreign key(org,site) references grillad_private.security_links(org,site));
alter table grillad_private.security_links enable row level security;
alter table grillad_private.camera_inventory enable row level security;
alter table grillad_private.security_incidents enable row level security;
revoke all on grillad_private.security_links,grillad_private.camera_inventory,grillad_private.security_incidents from public,anon,authenticated;
create function grillad_private.security_list(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text;linked boolean;multi boolean;cams jsonb;incidents jsonb;
begin
 r:=grillad_private.scope(p_org,p_site);if r='seller' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 select exists(select 1 from famille_core.memberships m join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id where m.organization_id=p_org and m.app_id=famille_core.current_app_id() and m.status='active' and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now()) and ra.role_code in ('manager','seller') and ra.location_id=p_site) or (select count(*) from grillad_private.enabled_sites where org=p_org and enabled)>1 into multi;
 if not multi then return jsonb_build_object('available',false,'reason','MULTILEVEL_REQUIRED','cameras','[]'::jsonb,'incidents','[]'::jsonb);end if;
 select exists(select 1 from grillad_private.security_links l join famille_core.applications a on a.code='naxa_security' and a.status='active' join famille_core.organization_apps o on o.organization_id=l.security_org and o.app_id=a.id and o.status='active' join famille_core.locations s on s.id=l.security_site and s.organization_id=l.security_org and s.status='active' where l.org=p_org and l.site=p_site and l.enabled and exists(select 1 from famille_core.subscriptions b where b.organization_id=l.security_org and b.app_id=a.id and b.status='active' and (b.starts_at is null or b.starts_at<=now()) and b.ends_at>now())) into linked;
 if not linked then return jsonb_build_object('available',false,'reason','PARTNER_NOT_LINKED','cameras','[]'::jsonb,'incidents','[]'::jsonb);end if;
 select coalesce(jsonb_agg(jsonb_build_object('id',camera,'name',label,'status',case when observed_at<now()-interval '2 minutes' then 'unknown' else health end,'observed_at',observed_at) order by label),'[]'::jsonb) into cams from grillad_private.camera_inventory where org=p_org and site=p_site;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.observed_at desc),'[]'::jsonb) into incidents from (select id,camera,category,observed_at from grillad_private.security_incidents where org=p_org and site=p_site order by observed_at desc limit 50)x;
 return jsonb_build_object('available',true,'live_available',false,'reason','VIDEO_GATEWAY_NOT_QUALIFIED','cameras',cams,'incidents',incidents);
end $$;
create function public.grillad_security_list(p_org uuid,p_site uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.security_list(p_org,p_site)$$;
revoke all on function grillad_private.security_list(uuid,uuid),public.grillad_security_list(uuid,uuid) from public,anon,authenticated;
grant execute on function grillad_private.security_list(uuid,uuid),public.grillad_security_list(uuid,uuid) to authenticated;


-- source supabase/drafts/grillad_push_v1.sql blob 61ae967ff6916e5d4c18282fa3a95af3569a281c
-- Dedicated Firebase registration; no production project or delivery assumed.

create table grillad_private.push_devices(
 device_id uuid primary key references famille_private.account_devices(id),user_id uuid not null references auth.users(id),session_id uuid not null,token text not null unique check(length(token) between 30 and 4096 and token !~ '[[:space:]]'),project_id text not null check(project_id~'^[a-z][a-z0-9-]{4,28}[a-z0-9]$' and project_id<>'naxatechnologie'),
 enabled boolean not null default true,updated_at timestamptz not null default now()
);
alter table grillad_private.push_devices enable row level security;
revoke all on grillad_private.push_devices from public,anon,authenticated;
create function grillad_private.push_register(p_org uuid,p_site uuid,p_token text,p_project text,p_enabled boolean) returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare d uuid;sid uuid;u uuid:=auth.uid();
begin
 perform grillad_private.scope(p_org,p_site);
 sid:=(auth.jwt()->>'session_id')::uuid;
 select id into d from famille_private.account_devices where user_id=u and app_code='grillad' and platform='android' and auth_session_id=sid and status='active';
 if d is null then raise exception 'GRILLAD_DEVICE' using errcode='42501';end if;
 if p_enabled is null then raise exception 'GRILLAD_PUSH_INPUT' using errcode='22023';end if;
 if not p_enabled then delete from grillad_private.push_devices where device_id=d and user_id=u;return jsonb_build_object('registered',false);end if;
 if p_token is null or length(p_token) not between 30 and 4096 or p_token~'[[:space:]]' or p_project is null or p_project!~'^[a-z][a-z0-9-]{4,28}[a-z0-9]$' or p_project='naxatechnologie' then raise exception 'GRILLAD_PUSH_INPUT' using errcode='22023';end if;
 -- A token may only be rebound by the same user/device; never take over another user's registration.
 if exists(select 1 from grillad_private.push_devices where token=p_token and device_id<>d) then raise exception 'GRILLAD_PUSH_TOKEN_BOUND' using errcode='42501';end if;
 insert into grillad_private.push_devices(device_id,user_id,session_id,token,project_id,enabled) values(d,u,sid,p_token,p_project,true)
 on conflict(device_id) do update set session_id=excluded.session_id,token=excluded.token,project_id=excluded.project_id,enabled=true,updated_at=now() where grillad_private.push_devices.user_id=u;
 return jsonb_build_object('registered',true,'delivery_qualified',false);
end $$;
create function public.grillad_push_register(p_org uuid,p_site uuid,p_token text,p_project text,p_enabled boolean) returns jsonb language sql security invoker set search_path=pg_catalog as $$select grillad_private.push_register(p_org,p_site,p_token,p_project,p_enabled)$$;
revoke all on function grillad_private.push_register(uuid,uuid,text,text,boolean),public.grillad_push_register(uuid,uuid,text,text,boolean) from public,anon,authenticated;
grant execute on function grillad_private.push_register(uuid,uuid,text,text,boolean),public.grillad_push_register(uuid,uuid,text,text,boolean) to authenticated;


-- source supabase/drafts/grillad_prediction_v1.sql blob 78ecb5e302ef3bd6ddc1c30202ad6a9c95c39502
-- Deterministic forecast of observed sales, not a guarantee of demand. Candidate only.

create function grillad_private.prediction(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text;out jsonb;total bigint;known int;active_count int;today date:=(now() at time zone 'Africa/Douala')::date; family_totals jsonb; service_start timestamptz; service_end timestamptz; active_day date; current_ca bigint; projection bigint; elapsed numeric; baseline_days int; partial boolean;
begin
 r:=grillad_private.scope(p_org,p_site);if r='seller' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 with services as (
 select q.service_day,q.starts_at,q.ends_at from (select distinct on(ds.service_day) ds.service_day,ds.starts_at,ds.ends_at,ds.data from grillad_private.daily_summary ds
 where ds.org=p_org and ds.site=p_site and ds.service_day<today and ds.service_day>=today-14 order by ds.service_day desc,ds.version desc)q where not coalesce((q.data->>'provisional')::boolean,true)
 ), observations as (
 select i.id,i.name,i.family,i.price,i.prepared-i.sold-i.connect_reserved remaining,d.service_day,
 coalesce(s.qty,0) sold,greatest(0,coalesce(p.qty,0)+coalesce(adj.qty,0)) prepared
 from grillad_private.items i cross join services d
 left join lateral(select sum(qty) qty from grillad_private.sales where org=p_org and site=p_site and item=i.id and cancelled_at is null and created_at>=d.starts_at and created_at<d.ends_at)s on true
 left join lateral(select sum(qty) qty from grillad_private.preparations where org=p_org and site=p_site and item=i.id and created_at>=d.starts_at and created_at<d.ends_at)p on true
 left join lateral(select sum(delta) qty from grillad_private.stock_adjustments where org=p_org and site=p_site and item=i.id and created_at>=d.starts_at and created_at<d.ends_at)adj on true
 where i.org=p_org and i.site=p_site and i.active
 ), estimates as (
 select id,count(*) filter(where prepared>0 or sold>0) observed,
 count(*) filter(where prepared>0 and sold>=prepared) possible_shortages,
 ceil(avg(sold) filter(where prepared>0 or sold>0))::bigint estimate
 from observations group by id
 ), details as (
 select i.id item,i.name,i.family,i.price,i.prepared-i.sold-i.connect_reserved remaining,coalesce(e.observed,0) days,coalesce(e.possible_shortages,0) possible_shortages,
 case when e.observed>=3 then e.estimate else null end quantity
 from grillad_private.items i left join estimates e on e.id=i.id where i.org=p_org and i.site=p_site and i.active
 )
 select coalesce(jsonb_agg(jsonb_build_object('item',item,'name',name,'family',family,'quantity',quantity,'observed_days',days,'possible_shortages',possible_shortages,'remaining',remaining,'ca_estimate',quantity*price,
 'additional_preparation',case when quantity is null then null else greatest(quantity-remaining,0) end,'quality',case when quantity is null then 'insufficient' when possible_shortages>0 then 'limited_stock' else 'indicative' end) order by family,name),'[]'::jsonb),
 sum(quantity*price),count(quantity),count(*) into out,total,known,active_count from details;
 select coalesce(jsonb_agg(jsonb_build_object('family',q.family,'estimated_quantity',case when q.known=q.total then q.qty else null end,'ca_estimate',case when q.known=q.total then q.ca else null end,'known_items',q.known,'active_items',q.total) order by q.family),'[]'::jsonb) into family_totals from (select x->>'family' family,count(*) total,count(x->>'quantity') known,sum((x->>'quantity')::bigint) qty,sum((x->>'ca_estimate')::bigint) ca from jsonb_array_elements(out)x group by x->>'family')q;
 select count(*) into baseline_days from (select distinct on(service_day) service_day,data from grillad_private.daily_summary where org=p_org and site=p_site and service_day<today and service_day>=today-14 order by service_day desc,version desc) q where not coalesce((q.data->>'provisional')::boolean,true) and (q.data->>'sales_count')::bigint>0;
 select q.d,q.lo,q.hi into active_day,service_start,service_end from (select d::date d,grillad_private.service_boundary(p_org,p_site,d::date) lo,grillad_private.service_boundary(p_org,p_site,d::date+1) hi from generate_series(today-1,today,interval '1 day')d)q where now()>=q.lo and now()<q.hi limit 1;
 if service_start is not null then
  select coalesce(sum(s.total),0) into current_ca from grillad_private.sales s where s.org=p_org and s.site=p_site and s.cancelled_at is null and s.created_at>=service_start and s.created_at<=now();
  elapsed:=extract(epoch from now()-service_start)/nullif(extract(epoch from service_end-service_start),0);
  partial:=baseline_days<3 or elapsed<0.25 or current_ca=0;
  if not partial then projection:=greatest(current_ca,round(current_ca/elapsed)::bigint);end if;
 end if;
 return jsonb_build_object('families',family_totals,'current_service',jsonb_build_object('day',active_day,'starts_at',service_start,'ends_at',service_end,'realized_ca',current_ca,'projection',projection,'elapsed_fraction',elapsed,'reference_days',baseline_days,'method','linear_confirmed_sales_pace','quality',case when projection is null then 'insufficient' else 'indicative' end),'items',out,'ca_estimate',case when known=active_count and known>0 then total else null end,'known_items',known,'active_items',active_count,'partial_ca_estimate',total,'from',today-14,'to',today-1,'method','mean_observed_completed_service_days','generated_at',now(),'warning','Estimation de ventes observées, pas de demande garantie; ruptures possibles et jours sans activité excluant toute certitude.');
end $$;
create function public.grillad_prediction(p_org uuid,p_site uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select grillad_private.prediction(p_org,p_site)$$;
revoke all on function grillad_private.prediction(uuid,uuid),public.grillad_prediction(uuid,uuid) from public,anon,authenticated;
grant execute on function grillad_private.prediction(uuid,uuid),public.grillad_prediction(uuid,uuid) to authenticated;

-- Keep the newly installed common schema inaccessible directly to client roles.
-- GRILLAD private definer functions remain the only business entrypoints.
revoke all on schema famille_core from public,anon,authenticated;
revoke all on all tables in schema famille_core from public,anon,authenticated;
revoke all on all sequences in schema famille_core from public,anon,authenticated;
revoke all on all functions in schema famille_core from public,anon,authenticated;
do $verify$ begin
if exists(select 1 from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname in ('famille_core','famille_private','grillad_private') and c.relkind in ('r','p') and not c.relrowsecurity) then raise exception 'RLS_REQUIRED';end if;
if exists(select 1 from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname like 'grillad\_%' escape '\' and (p.prosecdef or has_function_privilege('anon',p.oid,'EXECUTE'))) then raise exception 'UNSAFE_RPC';end if;
if exists(select 1 from famille_core.organizations) or exists(select 1 from grillad_private.enabled_sites) then raise exception 'UNEXPECTED_PROVISIONING';end if;
end $verify$;