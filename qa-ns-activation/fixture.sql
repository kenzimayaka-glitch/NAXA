create role service_role;
create role authenticated;
create role anon;
create schema ns_control_private;
grant usage on schema ns_control_private to service_role;
create table ns_control_private.promoter_requests(id uuid primary key, login_id text, account_id uuid, auth_user_id uuid);
create table public.ns_accounts(id uuid primary key,login_id text unique,auth_user_id uuid,status text,password_change_required boolean);
create function ns_control_private.promoter_finish(r uuid,a uuid,s uuid,u uuid) returns jsonb language plpgsql as $$
declare login text:='NS-'||upper(left(replace(r::text,'-',''),12));
begin
 insert into ns_control_private.promoter_requests values(r,login,r,u);
 insert into public.ns_accounts values(r,login,u,'active',true);
 return jsonb_build_object('login_id',login,'status','onboarding_required','created',true);
end $$;

create schema naxa_control_private;
create table naxa_control_private.client_login_aliases(app_code text,public_login text);
create function naxa_control_private.resolve_client_login_alias(text,text) returns text language sql as $$select null::text$$;
