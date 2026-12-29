"""Assemble pinned functions for the ephemeral Jobly project. No connection to hosted services."""
import os, pathlib, re
P=pathlib.Path
assert os.environ['GITHUB_REPOSITORY']=='kenzimayaka-glitch/NAXA' and os.environ['GITHUB_ACTIONS']=='true'
assert os.environ['API_URL']=='http://127.0.0.1:54321' and '@127.0.0.1:54322/' in os.environ['DB_URL']
def draft(name):
    return P('supabase/drafts/'+name+'.sql').read_text()
def include(name):
    if name in ('naxa_services_v1','naxa_services_control_promoter_v1'):
        data=draft(name).rstrip()
        assert data.endswith('rollback;')
        print(data[:-9]+'commit;')
        return
    print(r'\i supabase/drafts/'+name+'.sql')
def function(name,identifier,delimiter='$function$'):
    source=draft(name)
    start=re.search(r'create (?:or replace )?function '+re.escape(identifier)+r'\(',source,re.I).start()
    end=source.index(delimiter+';',start)+len(delimiter)+1
    print(source[start:end])
print("""do $$begin
 if current_database()<>'postgres' or to_regnamespace('naxa_control_private') is not null
 or exists(select from auth.users) then raise exception 'requires empty project'; end if;
end $$;""")
include('0001_famille_core_proposed')
include('naxa_services_v1')
print("""
create schema naxa_control_private;
create schema famille_private;
create schema kiosko_private;
grant usage on schema kiosko_private to authenticated;
create table famille_private.account_app_access(user_id uuid);
create table naxa_control_private.operators(user_id uuid primary key,role_code text,active boolean,
 created_at timestamptz default now(),sessions_valid_after timestamptz);
create table naxa_control_private.ba_activity(user_id uuid,last_confirmed_renewal timestamptz,reactivated_at timestamptz);
create table naxa_control_private.password_lifecycle(user_id uuid primary key,state text);
create table naxa_control_private.action_log(actor uuid,action_code text,target uuid,reason text);
update famille_core.applications set status='active' where code='kiosko';
-- The isolated common schema starts with an empty catalogue. Insert the role
-- definition only. The real owner_request routine must create the assignment.
insert into famille_core.role_catalog(app_id,role_code,display_name,scope_type)
select id,'owner','Owner','organization' from famille_core.applications where code='kiosko';
""")
function('naxa_control_staff_lifecycle_v3','naxa_control_private.operator_eligible','$$')
for f in ['session_allowed','staff_password_session','operator_role']:
    function('naxa_control_staff_password_v13','naxa_control_private.'+f)
function('naxa_control_staff_password_only_v8','naxa_control_private.native_client_admin')
include('naxa_services_control_promoter_v1')
include('naxa_control_ns_password_only_adapter_v9')
print("""
create function public.naxa_control_password_status() returns jsonb language sql stable security definer set search_path=pg_catalog as $$
 select jsonb_build_object('state','ready','mfa_required',not naxa_control_private.session_allowed()) $$;
create function public.naxa_control_dashboard(p_app uuid default null) returns jsonb language sql stable security definer set search_path=pg_catalog as $$
 select jsonb_build_object('role',naxa_control_private.operator_role()) $$;
revoke all on function public.naxa_control_password_status(),public.naxa_control_dashboard(uuid) from public,anon;
grant execute on function public.naxa_control_password_status(),public.naxa_control_dashboard(uuid) to authenticated;
notify pgrst,'reload schema';
""")

print("""
alter table public.ns_members add column preferred_locale text, add column discovery_completed_at timestamptz, add column tour_completed_at timestamptz;
alter table public.ns_organizations add column activity_profile text, add column activity_profile_selected_at timestamptz, add column activity_profile_selected_by uuid;
create table public.ns_legal_acceptances (
id uuid not null default gen_random_uuid(),
org_id uuid not null,
member_id uuid not null,
document_type text not null,
document_version text not null,
locale text not null,
accepted_at timestamptz not null default now(),
created_at timestamptz not null default now(),
CHECK ((document_type = ANY (ARRAY['terms'::text, 'privacy'::text]))),
CHECK ((locale = ANY (ARRAY['fr'::text, 'en'::text, 'ar'::text]))),
UNIQUE (member_id, document_type, document_version),
FOREIGN KEY (member_id) REFERENCES ns_members(id) ON DELETE RESTRICT,
FOREIGN KEY (org_id) REFERENCES ns_organizations(id) ON DELETE RESTRICT,
PRIMARY KEY (id));
alter table public.ns_legal_acceptances enable row level security;
revoke all on table public.ns_legal_acceptances from anon,authenticated;
grant select,insert on public.ns_legal_acceptances to service_role;
notify pgrst,'reload schema';
""")

print('create table naxa_control_private.client_login_aliases (app_code text not null,public_login text not null,native_login text not null,user_id uuid not null,provision_id uuid not null,assigned_by uuid not null,assigned_at timestamptz not null,primary key(app_code,public_login));')

print(r"""\i supabase/migrations/20261228100300_services_activation_personal_login.sql
-- Test projection only. No sending, credit, FCM or subscription provider.
create table public.ns_subscription_admin_devices(id uuid primary key,auth_user_id uuid,channel text,session_id text,destination_reference text,active boolean,sms_capture_allowed boolean);
alter table public.ns_subscription_admin_devices enable row level security;
revoke all on public.ns_subscription_admin_devices from public,anon,authenticated;
grant select on public.ns_subscription_admin_devices to service_role;
notify pgrst,'reload schema';
""")
