-- Synthetic relations used by the unchanged BOOTIK client, service and scope functions.
create schema bootik;
set search_path=bootik,public;
create table bk_members(organization_id uuid,app_id uuid,user_id uuid,active boolean,role text,primary key(organization_id,app_id,user_id));
create table bk_member_sites(organization_id uuid,app_id uuid,user_id uuid,location_id uuid,activity_restricted boolean default false,valid_from timestamptz,valid_until timestamptz);
create table bk_locations(id uuid primary key,organization_id uuid,app_id uuid,display_name text);
create table bk_credentials(organization_id uuid,app_id uuid,user_id uuid,identifier text unique,salt_hex text,verifier_hex text);
create table bk_password_controls(organization_id uuid,app_id uuid,user_id uuid,version bigint,requires_change boolean,activation_expires_at timestamptz,activation_used_at timestamptz,activation_attempts integer);
create table bk_sessions(organization_id uuid,app_id uuid,user_id uuid,token_hash text primary key,refresh_hash text,expires_at timestamptz,refresh_expires_at timestamptz,revoked_at timestamptz,installation_id uuid,platform text,device_session_id uuid default gen_random_uuid());
create table bk_security_audit(organization_id uuid,app_id uuid,actor uuid,action text,target uuid);
create table bk_security_settings(organization_id uuid,app_id uuid,offline_minutes integer,max_member_sessions integer);
create table bk_member_functions(organization_id uuid,app_id uuid,user_id uuid,function_code text);
create table bk_member_activity_scopes(organization_id uuid,app_id uuid,user_id uuid,location_id uuid,activity_id uuid);
create table bk_member_resource_rules(organization_id uuid,app_id uuid,user_id uuid,location_id uuid,resource_kind text,resources uuid[]);
create table bk_notification_preferences(organization_id uuid,app_id uuid,user_id uuid,approval_enabled boolean,primary key(organization_id,app_id,user_id));
create table bk_onboarding(organization_id uuid,app_id uuid,user_id uuid,discovery_at timestamptz,tour_at timestamptz);
create table bk_legal_acceptances(organization_id uuid,app_id uuid,user_id uuid,document_kind text,version text,sha256 text);
