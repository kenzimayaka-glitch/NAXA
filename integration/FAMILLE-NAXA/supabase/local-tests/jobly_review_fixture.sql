\set ON_ERROR_STOP on
-- One-use database, local runner only. The candidate functions and grants stay unmodified.
do $$begin
 if current_database()<>'control_jobly_test' or inet_server_addr() is null then raise exception 'TEST_DATABASE_REQUIRED';end if;
end $$;
\i supabase/local-tests/0002_bootstrap_local_auth.sql
create role service_role nologin;
alter table auth.users add column email_confirmed_at timestamptz;
\i supabase/drafts/0001_famille_core_proposed.sql
create schema if not exists famille_private;
create table famille_private.recovery_requests(id uuid,app_code text,channel text,status text,created_at timestamptz);
create table famille_private.account_app_access(user_id uuid,app_code text,organization_id uuid,role_code text,location_id uuid,status text,starts_at timestamptz,ends_at timestamptz);
\i supabase/drafts/naxa_control_v1.sql
\i supabase/drafts/naxa_control_staff_v2.sql
\i supabase/drafts/naxa_control_staff_lifecycle_v3.sql
\i supabase/drafts/naxa_control_collection_receiver_v1.sql
\i supabase/drafts/naxa_control_collection_admin_v1.sql
\i supabase/drafts/naxa_control_collection_claim_v1.sql

-- Synthetic identities. Real role lookup through auth.uid(), auth.jwt() and auth.sessions.
insert into auth.users(id,email,email_confirmed_at,raw_app_meta_data)
 select ('19000000-0000-4000-8000-00000000000'||i)::uuid,'fixture-'||i||'@example.invalid',now(),'{"app_code":"naxa-control"}'
 from generate_series(1,3) i;
insert into auth.sessions(id,user_id) select ('29000000-0000-4000-8000-00000000000'||i)::uuid,('19000000-0000-4000-8000-00000000000'||i)::uuid from generate_series(1,3) i;
insert into naxa_control_private.operators(user_id,role_code) values
 ('19000000-0000-4000-8000-000000000001','administrator'),
 ('19000000-0000-4000-8000-000000000002','brand_ambassador');

-- Native product boundaries are synthetic: the control schema, claim, pilot and RPCs above/below are the drafts.
create schema bootik;
create schema grillad_private;
create table public.ly_auth_accounts(id uuid,auth_user_id uuid,org_id uuid,active boolean,reset_pending boolean,password_change_required boolean,role_code text);
create table public.ly_bill_intent(id uuid,org_id uuid,channel text,amount bigint,created_at timestamptz,status text,actor uuid);
create table public.ly_bill_declaration(intent_id uuid,channel text,reference text,payer text,occurred_at timestamptz);
create table public.ly_bill_payment(channel text,provider_ref text);
create table public.ly_bill_market_payment(channel text,reference text);
create table public.zp_members(auth_user_id uuid,org_id uuid,active boolean,reset_pending boolean);
create table public.zp_subscription_intents(provider text,provider_reference text,status text);
create table bootik.bk_members(user_id uuid,organization_id uuid,app_id uuid,active boolean);
create table bootik.bk_paid_periods(provider_reference text);
create table public.ns_accounts(id uuid,auth_user_id uuid,status text,password_change_required boolean);
create table public.ns_members(account_id uuid,org_id uuid,status text);
create table public.ns_subscription_intents(id uuid,org_id uuid,created_at timestamptz,status text,channel text,amount_xaf bigint,
 transaction_reference text,payer_number text,payer_auth_user uuid,expires_at timestamptz,payer_occurred_at timestamptz);
create table grillad_private.renewal_payment_links(request_id uuid,intent_id uuid);
create table grillad_private.central_requests(id uuid,org uuid,actor uuid,status text,kind text);
create table grillad_private.subscription_intent_destinations(intent uuid,channel text,reference text);
create table grillad_private.subscription_proofs(intent uuid,level smallint,actor uuid,channel text,reference text,amount bigint,payer_tail text,destination text,occurred_at timestamptz);
create table public.ns_subscription_destinations(channel text,beneficiary text,destination_reference text,merchant_code text,active boolean);
insert into public.ns_subscription_destinations values ('mtn_momo','TEST','699000001','123456',false),('orange_money','TEST','699000002','123457',false);
create table bootik.bk_payment_destinations as select channel,beneficiary,destination_reference as reference,active from public.ns_subscription_destinations;
create table grillad_private.subscription_destinations as select channel,beneficiary,destination_reference as reference,active as enabled from public.ns_subscription_destinations;
\i supabase/drafts/naxa_control_collection_internal_pilot_v1.sql
\i supabase/drafts/naxa_control_collection_manual_review_v1.sql

insert into naxa_control_private.collection_receiver_events(version_id,action,actor_id,evidence_reference)
 select id,'verified',created_by,'synthetic-only' from naxa_control_private.collection_receiver_versions where provider='mtn_momo';
insert into naxa_control_private.collection_receiver_active(purpose,receiver_id,provider,version_id)
 select purpose,receiver_id,provider,id from naxa_control_private.collection_receiver_versions where provider='mtn_momo';
insert into public.ns_accounts values('39000000-0000-4000-8000-000000000001','19000000-0000-4000-8000-000000000003','active',false);
insert into public.ns_members values('39000000-0000-4000-8000-000000000001','39000000-0000-4000-8000-000000000002','active');
insert into public.ns_subscription_intents values('49000000-0000-4000-8000-000000000001','39000000-0000-4000-8000-000000000002',now(),'submitted','mtn_momo',5000,'FIXTURE0001','699000003','19000000-0000-4000-8000-000000000003',now()+interval '1 hour',now());
-- Preserve the original event time for exact replays. No actual transfer or provider involved.
select set_config('fixture.occurred',(select payer_occurred_at::text from public.ns_subscription_intents),false);
set role authenticated;
select set_config('request.jwt.claim.sub','19000000-0000-4000-8000-000000000001',false);
select set_config('request.jwt.claims','{"aal":"aal2","session_id":"29000000-0000-4000-8000-000000000001"}',false);
select public.naxa_control_collection_pilot_enroll('naxa-services','19000000-0000-4000-8000-000000000003','39000000-0000-4000-8000-000000000002',1);
do $$begin
 if public.naxa_control_collection_pending_declarations()->0->>'status' is distinct from 'ready_for_review' then raise exception 'MISSING_READY_DECLARATION';end if;
end $$;
reset role;
