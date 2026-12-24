begin;
do $guard$ begin
 if exists(select 1 from pg_tables where schemaname='public' and left(tablename,3)='wm_') or exists(select 1 from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,3)='wm_') then raise exception 'WideMeet schema not empty'; end if;
end $guard$;
-- Source widemeet_n1_identity.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- WideMeet N1 draft ONLY. Run on disposable Replay, never hosted production.
-- Adapted from NAXA SERVICES ns_accounts and ZIPPLE opaque device sessions.
-- No grants to anon/authenticated; dedicated Edge gateway verifies credentials.

create table public.wm_accounts (
 id uuid primary key default gen_random_uuid(),
 auth_user_id uuid not null unique references auth.users(id) on delete restrict,
 login_id text not null unique check(login_id ~ '^WM-[A-Z0-9]{8,24}$'),
 auth_alias text not null unique check(length(auth_alias) between 3 and 254),
 display_name text not null check(length(btrim(display_name)) between 1 and 120),
 enabled boolean not null default true,
 password_change_required boolean not null default false,
 created_at timestamptz not null default now()
);
create table public.wm_workspaces (
 id uuid primary key default gen_random_uuid(),
 kind text not null check(kind in ('individual','enterprise')),
 name text not null check(length(btrim(name)) between 1 and 120),
 enabled boolean not null default true
);
create table public.wm_memberships (
 account_id uuid not null references public.wm_accounts(id),
 workspace_id uuid not null references public.wm_workspaces(id),
 role text not null check(role in ('owner','promoteur','manager','staff')),
 enabled boolean not null default true,
 primary key(account_id,workspace_id)
);
create unique index wm_one_owner_per_workspace on public.wm_memberships(workspace_id) where role in ('owner','promoteur') and enabled;
create table public.wm_device_sessions (
 id uuid primary key default gen_random_uuid(),
 account_id uuid not null references public.wm_accounts(id),
 installation_id uuid not null,
 workspace_id uuid not null,
 token_hash text not null unique check(token_hash ~ '^[a-f0-9]{64}$'),
 refresh_hash text unique check(refresh_hash ~ '^[a-f0-9]{64}$'),
 refresh_until timestamptz,
 remember_me boolean not null default false,
 check((refresh_hash is null)=(refresh_until is null)),
 expires_at timestamptz not null,
 revoked_at timestamptz,
 created_at timestamptz not null default now(),
 foreign key(account_id,workspace_id) references public.wm_memberships(account_id,workspace_id),
 check(expires_at>created_at)
);
create index wm_device_sessions_account_idx on public.wm_device_sessions(account_id,installation_id);
alter table public.wm_accounts enable row level security;
alter table public.wm_workspaces enable row level security;
alter table public.wm_memberships enable row level security;
alter table public.wm_device_sessions enable row level security;
revoke all on public.wm_accounts,public.wm_workspaces,public.wm_memberships,public.wm_device_sessions from public,anon,authenticated;
grant select,insert,update,delete on public.wm_accounts,public.wm_workspaces,public.wm_memberships,public.wm_device_sessions to service_role;
-- Atomic issuance: serialize per account; validate membership and role at source.
create function public.wm_issue_device_session(p_account uuid,p_installation uuid,p_workspace uuid,p_hash text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare v_id uuid;
begin
 perform 1 from public.wm_accounts where id=p_account and enabled for update;
 if not found then raise exception 'account unavailable'; end if;
 if not exists(select 1 from public.wm_memberships m join public.wm_workspaces w on w.id=m.workspace_id where m.account_id=p_account and m.workspace_id=p_workspace and m.enabled and w.enabled and ((w.kind='individual' and m.role='owner') or (w.kind='enterprise' and m.role in ('promoteur','manager','staff')))) then raise exception 'scope unavailable'; end if;
 update public.wm_device_sessions set revoked_at=clock_timestamp() where account_id=p_account and installation_id=p_installation and revoked_at is null;
 insert into public.wm_device_sessions(account_id,installation_id,workspace_id,token_hash,expires_at) values(p_account,p_installation,p_workspace,p_hash,clock_timestamp()+interval '30 minutes') returning id into v_id;
 return v_id;
end $$;
revoke all on function public.wm_issue_device_session(uuid,uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.wm_issue_device_session(uuid,uuid,uuid,text) to service_role;
-- Revalidate authority on EVERY sensitive action; this function does not confer client SQL access.
create function public.wm_session_context(p_hash text)
returns table(session_id uuid,account_id uuid,installation_id uuid,workspace_id uuid,expires_at timestamptz,password_change_required boolean)
language sql security invoker stable set search_path=pg_catalog,public as $$
 select s.id,s.account_id,s.installation_id,s.workspace_id,s.expires_at,a.password_change_required
 from public.wm_device_sessions s
 join public.wm_accounts a on a.id=s.account_id and a.enabled
 join public.wm_memberships m on m.account_id=s.account_id and m.workspace_id=s.workspace_id and m.enabled
 join public.wm_workspaces w on w.id=m.workspace_id and w.enabled
 where s.token_hash=p_hash and s.revoked_at is null and s.expires_at>now()
 and ((w.kind='individual' and m.role='owner') or (w.kind='enterprise' and m.role in ('promoteur','manager','staff')))
$$;
revoke all on function public.wm_session_context(text) from public,anon,authenticated;
grant execute on function public.wm_session_context(text) to service_role;
-- Serialize rotation with login, then recheck OLD token under the lock; never accept client account IDs.
create function public.wm_switch_workspace(p_old_hash text,p_workspace uuid,p_new_hash text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare v_account uuid;v_installation uuid;v_old public.wm_device_sessions%rowtype;v_new uuid;
begin
 select s.account_id into v_account from public.wm_device_sessions s where s.token_hash=p_old_hash;
 if not found then raise exception 'invalid session';end if;
 perform 1 from public.wm_accounts a where a.id=v_account and a.enabled and not a.password_change_required for update;
 if not found then raise exception 'account unavailable';end if;
 select * into v_old from public.wm_device_sessions s where s.token_hash=p_old_hash and s.account_id=v_account and s.revoked_at is null and s.expires_at>clock_timestamp() for update;
 if not found then raise exception 'invalid session';end if;
 if not exists(select 1 from public.wm_session_context(p_old_hash)) then raise exception 'scope unavailable';end if;
 if not exists(select 1 from public.wm_memberships m join public.wm_workspaces w on w.id=m.workspace_id where m.account_id=v_account and m.workspace_id=p_workspace and m.enabled and w.enabled and ((w.kind='individual' and m.role='owner') or (w.kind='enterprise' and m.role in ('promoteur','manager','staff')))) then raise exception 'scope unavailable';end if;
 update public.wm_device_sessions set revoked_at=clock_timestamp(),refresh_hash=null,refresh_until=null where id=v_old.id;
 -- Preserve the original access and refresh deadlines. Switching is not refresh.
 insert into public.wm_device_sessions(account_id,installation_id,workspace_id,token_hash,expires_at,refresh_hash,refresh_until,remember_me) values(v_account,v_old.installation_id,p_workspace,p_new_hash,v_old.expires_at,v_old.refresh_hash,v_old.refresh_until,v_old.remember_me) returning id into v_new;
 return v_new;
end $$;
revoke all on function public.wm_switch_workspace(text,uuid,text) from public,anon,authenticated;
grant execute on function public.wm_switch_workspace(text,uuid,text) to service_role;
-- N1 anti-brute-force: reserve attempt BEFORE credential lookup, including unknown accounts.
-- Adapted from NAXA SERVICES isLimited; database upsert serializes each bucket.
create table public.wm_auth_attempt_buckets (
 bucket_key text primary key check(bucket_key ~ '^[a-f0-9]{64}$'),
 window_start timestamptz not null,
 attempts integer not null check(attempts between 1 and 21)
);
alter table public.wm_auth_attempt_buckets enable row level security;
revoke all on public.wm_auth_attempt_buckets from public,anon,authenticated;
grant select,insert,update,delete on public.wm_auth_attempt_buckets to service_role;
create function public.wm_reserve_auth_attempt(p_identifier_hash text,p_installation_hash text)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare
 k text; n integer; t timestamptz:=clock_timestamp(); allowed boolean:=true;
begin
 if p_identifier_hash is null or p_installation_hash is null or p_identifier_hash !~ '^[a-f0-9]{64}$' or p_installation_hash !~ '^[a-f0-9]{64}$' or p_identifier_hash=p_installation_hash then raise exception 'invalid bucket'; end if;
 -- Fixed order prevents deadlocks across concurrent reservations.
 for k in select unnest(array[p_identifier_hash,p_installation_hash]) order by 1 loop
  insert into public.wm_auth_attempt_buckets as b(bucket_key,window_start,attempts) values(k,t,1)
  on conflict(bucket_key) do update set
   attempts=case when b.window_start<=t-interval '15 minutes' then 1 else least(b.attempts+1,21) end,
   window_start=case when b.window_start<=t-interval '15 minutes' then t else b.window_start end
  returning attempts into n;
  if n>(case when k=p_identifier_hash then 5 else 20 end) then allowed:=false;end if;
 end loop;
 return allowed;
end $wm$;
revoke all on function public.wm_reserve_auth_attempt(text,text) from public,anon,authenticated;
grant execute on function public.wm_reserve_auth_attempt(text,text) to service_role;
-- N1 supervised recovery intake, adapted from NS. A request never resets a password.
create table public.wm_recovery_requests(
 id uuid primary key default gen_random_uuid(),
 account_id uuid not null references public.wm_accounts(id) on delete restrict,
 requested_at timestamptz not null default clock_timestamp(),
 status text not null default 'pending' check(status in ('pending','resolved','rejected'))
);
create unique index wm_recovery_one_pending on public.wm_recovery_requests(account_id) where status='pending';
alter table public.wm_recovery_requests enable row level security;
revoke all on public.wm_recovery_requests from public,anon,authenticated;
grant select,insert,update,delete on public.wm_recovery_requests to service_role;
create function public.wm_request_recovery(p_identifier text)
returns void language plpgsql security invoker set search_path=pg_catalog,public as $wm$
begin
 -- No response distinguishes an existing, disabled or unknown account.
 if p_identifier is null or p_identifier !~ '^WM-[A-Z0-9]{8,24}$' then return;end if;
 insert into public.wm_recovery_requests(account_id)
 select id from public.wm_accounts where login_id=p_identifier and enabled
 on conflict(account_id) where status='pending' do nothing;
end $wm$;
revoke all on function public.wm_request_recovery(text) from public,anon,authenticated;
grant execute on function public.wm_request_recovery(text) to service_role;
-- Autonomous registration candidate (disabled outside Replay until anti-abuse/recovery/legal qualification).
-- GoTrue user provision is separate; this RPC atomically creates the product account, workspace and receipt.
create table public.wm_registration_receipts(
 installation_id uuid not null,
 request_id uuid not null,
 account_id uuid not null unique references public.wm_accounts(id),
 workspace_id uuid not null unique references public.wm_workspaces(id),
 auth_user_id uuid not null unique references auth.users(id),
 display_name text not null,
 workspace_name text not null,
 workspace_kind text not null check(workspace_kind in ('individual','enterprise')),
 terms_version text not null,
 privacy_version text not null,
 created_at timestamptz not null default clock_timestamp(),
 primary key(installation_id,request_id)
);
alter table public.wm_registration_receipts enable row level security;
revoke all on public.wm_registration_receipts from public,anon,authenticated;
grant select,insert,update,delete on public.wm_registration_receipts to service_role;
create function public.wm_register_account(p_installation uuid,p_request uuid,p_auth_user uuid,p_login text,p_alias text,p_display text,p_kind text,p_workspace text,p_terms text,p_privacy text)
returns text language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare receipt public.wm_registration_receipts%rowtype; aid uuid; wid uuid; result text;
begin
 if p_installation is null or p_request is null or p_auth_user is null or p_kind is null or p_kind not in ('individual','enterprise') or p_display is null or length(trim(p_display)) not between 1 and 120 or p_workspace is null or length(trim(p_workspace)) not between 1 and 120 or p_terms is distinct from 'wm-replay-draft-20261126' or p_privacy is distinct from 'wm-replay-draft-20261126' then raise exception 'invalid registration';end if;
 perform pg_advisory_xact_lock(hashtextextended('wm-register:'||p_installation::text||':'||p_request::text,0));
 select * into receipt from public.wm_registration_receipts x where x.installation_id=p_installation and x.request_id=p_request;
 if found then
  if receipt.auth_user_id<>p_auth_user or receipt.display_name<>trim(p_display) or receipt.workspace_kind<>p_kind or receipt.workspace_name<>trim(p_workspace) or receipt.terms_version<>p_terms or receipt.privacy_version<>p_privacy then raise exception 'registration conflict';end if;
  select a.login_id into result from public.wm_accounts a where a.id=receipt.account_id and a.enabled;
  if result is null then raise exception 'account unavailable';end if;
  return result;
 end if;
 if p_login is null or p_login !~ '^WM-[A-Z0-9]{8,24}$' or p_alias is null or length(p_alias) not between 3 and 254 then raise exception 'invalid registration';end if;
 insert into public.wm_accounts(auth_user_id,login_id,auth_alias,display_name,password_change_required)
 values(p_auth_user,p_login,p_alias,trim(p_display),false) returning id into aid;
 insert into public.wm_workspaces(kind,name) values(p_kind,trim(p_workspace)) returning id into wid;
 insert into public.wm_memberships(account_id,workspace_id,role) values(aid,wid,case when p_kind='individual' then 'owner' else 'promoteur' end);
 insert into public.wm_registration_receipts(installation_id,request_id,account_id,workspace_id,auth_user_id,display_name,workspace_name,workspace_kind,terms_version,privacy_version)
 values(p_installation,p_request,aid,wid,p_auth_user,trim(p_display),trim(p_workspace),p_kind,p_terms,p_privacy);
 return p_login;
end $wm$;
revoke all on function public.wm_register_account(uuid,uuid,uuid,text,text,text,text,text,text,text) from public,anon,authenticated;
grant execute on function public.wm_register_account(uuid,uuid,uuid,text,text,text,text,text,text,text) to service_role;
-- Credential rotation fence: password verified before session issuance must match the
-- account epoch observed before GoTrue. A pending change blocks new sessions.
alter table public.wm_accounts add column credential_epoch bigint not null default 0;
alter table public.wm_accounts add column password_change_id uuid;
alter table public.wm_accounts add column password_change_session uuid;
alter table public.wm_accounts add constraint wm_password_change_pair check ((password_change_id is null)=(password_change_session is null));
create function public.wm_issue_verified_session(p_account uuid,p_installation uuid,p_workspace uuid,p_hash text,p_epoch bigint)
returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $wm$
begin
 perform 1 from public.wm_accounts a where a.id=p_account and a.enabled and a.credential_epoch=p_epoch and a.password_change_id is null for update;
 if not found then raise exception 'credential changed';end if;
 return public.wm_issue_device_session(p_account,p_installation,p_workspace,p_hash);
end $wm$;
revoke all on function public.wm_issue_verified_session(uuid,uuid,uuid,text,bigint) from public,anon,authenticated;
grant execute on function public.wm_issue_verified_session(uuid,uuid,uuid,text,bigint) to service_role;
create function public.wm_begin_password_change(p_hash text,p_request uuid,p_epoch bigint)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a public.wm_accounts%rowtype; s record;
begin
 if p_request is null or p_epoch is null then return false;end if;
 select * into s from public.wm_session_context(p_hash);
 if not found then return false;end if;
 select * into a from public.wm_accounts where id=s.account_id and enabled for update;
 if not found then return false;end if;
 if not exists(select 1 from public.wm_session_context(p_hash) c where c.account_id=a.id and c.session_id=s.session_id) then return false;end if;
 if a.password_change_id is not null then
  return false; -- one writer; a retry can only prove the already changed password
 end if;
 if a.credential_epoch<>p_epoch then return false;end if;
 update public.wm_accounts set credential_epoch=credential_epoch+1,password_change_required=true,password_change_id=p_request,password_change_session=s.session_id where id=a.id;
 update public.wm_device_sessions set revoked_at=clock_timestamp() where account_id=a.id and id<>s.session_id and revoked_at is null;
 return true;
end $wm$;
revoke all on function public.wm_begin_password_change(text,uuid,bigint) from public,anon,authenticated;
grant execute on function public.wm_begin_password_change(text,uuid,bigint) to service_role;
create function public.wm_finish_password_change(p_hash text,p_request uuid)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found then return false;end if;
 perform 1 from public.wm_accounts a where a.id=s.account_id and a.enabled and a.password_change_id=p_request and a.password_change_session=s.session_id for update;
 if not found then return false;end if;
 if not exists(select 1 from public.wm_session_context(p_hash) c where c.session_id=s.session_id) then return false;end if;
 update public.wm_accounts set password_change_required=false,password_change_id=null,password_change_session=null where id=s.account_id;
 update public.wm_device_sessions set revoked_at=clock_timestamp() where account_id=s.account_id and revoked_at is null;
 return true;
end $wm$;
revoke all on function public.wm_finish_password_change(text,uuid) from public,anon,authenticated;
grant execute on function public.wm_finish_password_change(text,uuid) to service_role;

-- N1 private account profile and onboarding. The profile belongs to the identity,
-- favorites belong to an identity within a particular workspace.
alter table public.wm_accounts add column locale text not null default 'fr' check(locale in ('fr','en'));
-- Account-wide declared preferences, not evidence of language support.
alter table public.wm_accounts
 add column spoken_language text not null default 'auto' check(spoken_language in ('auto','fr','en','ff','es','it','zh','wes','ewo','dua','bas','bbj','bum','bax','ybb','mhk','ar','pt','de')),
 add column listening_language text not null default 'original' check(listening_language in ('original','fr','en','ff','es','it','zh','wes','ewo','dua','bas','bbj','bum','bax','ybb','mhk','ar','pt','de')),
 add column subtitle_language text not null default 'original' check(subtitle_language in ('original','fr','en','ff','es','it','zh','wes','ewo','dua','bas','bbj','bum','bax','ybb','mhk','ar','pt','de')),
 add column pdf_language text not null default 'fr' check(pdf_language in ('fr','en')),
 add column speech_rate text not null default '1' check(speech_rate in ('0.75','1','1.25','1.5'));

alter table public.wm_accounts add column onboarding_step integer not null default 0 check(onboarding_step between 0 and 5);
create table public.wm_favorites(
 account_id uuid not null, workspace_id uuid not null, contact_id uuid not null,
 primary key(account_id,workspace_id,contact_id),
 foreign key(account_id,workspace_id) references public.wm_memberships(account_id,workspace_id),
 foreign key(contact_id,workspace_id) references public.wm_memberships(account_id,workspace_id),
 check(account_id<>contact_id)
);
create table public.wm_membership_invites(
 id uuid primary key default gen_random_uuid(),
 workspace_id uuid not null references public.wm_workspaces(id),
 target_id uuid not null references public.wm_accounts(id),
 sender_id uuid not null references public.wm_accounts(id),
 role text not null check(role in ('manager','staff')),
 status text not null default 'pending' check(status in ('pending','accepted','declined','revoked')),
 created_at timestamptz not null default now(),
 expires_at timestamptz not null default (now()+interval '7 days'),
 check(expires_at>created_at)
);
create unique index wm_invite_pending on public.wm_membership_invites(workspace_id,target_id) where status='pending';
alter table public.wm_favorites enable row level security;
alter table public.wm_membership_invites enable row level security;
revoke all on public.wm_favorites,public.wm_membership_invites from public,anon,authenticated;
grant select,insert,update,delete on public.wm_favorites,public.wm_membership_invites to service_role;
-- Personal contact groups within one active workspace. No client table access.
create table public.wm_contact_groups(
 id uuid primary key,
 account_id uuid not null,
 workspace_id uuid not null,
 name text not null check(length(btrim(name)) between 1 and 80),
 member_ids uuid[] not null default '{}'::uuid[] check(cardinality(member_ids)<=100),
 foreign key(account_id,workspace_id) references public.wm_memberships(account_id,workspace_id) on delete cascade,
 unique(account_id,workspace_id,name)
);
alter table public.wm_contact_groups enable row level security;
revoke all on public.wm_contact_groups from public,anon,authenticated;
grant select,insert,update,delete on public.wm_contact_groups to service_role;
-- Every mutation revalidates opaque session and current scope. No account IDs or
-- workspace IDs submitted by the client may override the trusted context.

-- One directly assigned manager per staff member, within the same enterprise.
-- The ordinary contact directory remains workspace-scoped; management is narrower.
create table public.wm_manager_assignments(
 workspace_id uuid not null,
 staff_id uuid not null,
 manager_id uuid not null,
 primary key(workspace_id,staff_id),
 foreign key(staff_id,workspace_id) references public.wm_memberships(account_id,workspace_id) on delete cascade,
 foreign key(manager_id,workspace_id) references public.wm_memberships(account_id,workspace_id) on delete cascade,
 check(staff_id<>manager_id)
);
alter table public.wm_manager_assignments enable row level security;
revoke all on public.wm_manager_assignments from public,anon,authenticated;
grant select,insert,update,delete on public.wm_manager_assignments to service_role;

create function public.wm_identity_action(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record; a public.wm_accounts%rowtype; w public.wm_workspaces%rowtype;
 v_role text; v_target uuid; v_inv public.wm_membership_invites%rowtype; v_step integer; v_newrole text;
 v_name text; v_result jsonb; v_manager uuid;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required then return null;end if;
 -- Serialize N1 mutations, including invite acceptance and cancellation, without
 -- cross-account lock order inversion. Candidate scoped to this application.
 perform pg_advisory_xact_lock(hashtextextended('wm-identity-action-v1',0));
 select * into a from public.wm_accounts where id=s.account_id and enabled and not password_change_required for update;
 if not found then return null;end if;
 if not exists(select 1 from public.wm_session_context(p_hash) c where c.session_id=s.session_id and not c.password_change_required) then return null;end if;
 select * into w from public.wm_workspaces where id=s.workspace_id and enabled;
 if not found then return null;end if;
 select role into v_role from public.wm_memberships where account_id=a.id and workspace_id=w.id and enabled;
 if not found then return null;end if;
 case p_action
 when 'devices' then
  select coalesce(jsonb_agg(jsonb_build_object('id',d.id,'current',d.id=s.session_id,'created_at',d.created_at,'expires_at',d.expires_at,'remembered',d.remember_me,'refresh_until',d.refresh_until) order by d.created_at desc),'[]'::jsonb) into v_result
  from public.wm_device_sessions d where d.account_id=a.id and d.revoked_at is null and (d.expires_at>clock_timestamp() or d.refresh_until>clock_timestamp());
  return jsonb_build_object('devices',v_result);
 when 'revoke-device' then
  v_target:=(p_data->>'id')::uuid;
  if v_target is null or v_target=s.session_id then return null;end if;
  update public.wm_device_sessions set revoked_at=clock_timestamp(),refresh_hash=null,refresh_until=null where account_id=a.id and id=v_target and revoked_at is null;
  if not found then return null;end if;
  return jsonb_build_object('updated',true);
 when 'profile' then
  return jsonb_build_object('display_name',a.display_name,'login_id',a.login_id,'locale',a.locale,'onboarding_step',a.onboarding_step,'workspace_name',w.name,'workspace_kind',w.kind,'role',v_role);

 when 'dashboard-identity' then
  return jsonb_build_object(
   'pending_invitation_count',(select count(*) from public.wm_membership_invites i join public.wm_workspaces x on x.id=i.workspace_id and x.enabled join public.wm_memberships m on m.account_id=i.sender_id and m.workspace_id=i.workspace_id and m.enabled join public.wm_accounts c on c.id=m.account_id and c.enabled where i.target_id=a.id and i.status='pending' and i.expires_at>clock_timestamp() and (m.role='promoteur' or (m.role='manager' and i.role='staff'))),
   'favorite_count',(select count(*) from public.wm_favorites f join public.wm_memberships m on m.workspace_id=f.workspace_id and m.account_id=f.contact_id and m.enabled join public.wm_accounts c on c.id=m.account_id and c.enabled where f.account_id=a.id and f.workspace_id=w.id),
   'group_count',(select count(*) from public.wm_contact_groups g where g.account_id=a.id and g.workspace_id=w.id),
   'team_count',case when v_role='promoteur' then (select count(*) from public.wm_memberships m join public.wm_accounts c on c.id=m.account_id and c.enabled where m.workspace_id=w.id and m.enabled and m.role in ('manager','staff'))
    when v_role='manager' then (select count(*) from public.wm_manager_assignments ma join public.wm_memberships m on m.workspace_id=ma.workspace_id and m.account_id=ma.staff_id and m.enabled and m.role='staff' join public.wm_accounts c on c.id=m.account_id and c.enabled where ma.workspace_id=w.id and ma.manager_id=a.id) else null end);
 when 'language-preferences' then
  if p_data is distinct from '{}'::jsonb then return null;end if;
  return jsonb_build_object('interface',a.locale,'spoken',a.spoken_language,'listening',a.listening_language,'subtitles',a.subtitle_language,'pdf',a.pdf_language,'rate',a.speech_rate);
 when 'language-save' then
  if jsonb_typeof(p_data) is distinct from 'object' or (select count(*) from jsonb_object_keys(p_data))<>6 or not (p_data ?& array['interface','spoken','listening','subtitles','pdf','rate']) then return null;end if;
  if exists(select 1 from jsonb_each(p_data) x where jsonb_typeof(x.value) is distinct from 'string') then return null;end if;
  if p_data->>'interface' not in ('fr','en') or p_data->>'spoken' not in ('auto','fr','en','ff','es','it','zh','wes','ewo','dua','bas','bbj','bum','bax','ybb','mhk','ar','pt','de') or p_data->>'listening' not in ('original','fr','en','ff','es','it','zh','wes','ewo','dua','bas','bbj','bum','bax','ybb','mhk','ar','pt','de') or p_data->>'subtitles' not in ('original','fr','en','ff','es','it','zh','wes','ewo','dua','bas','bbj','bum','bax','ybb','mhk','ar','pt','de') or p_data->>'pdf' not in ('fr','en') or p_data->>'rate' not in ('0.75','1','1.25','1.5') then return null;end if;
  update public.wm_accounts set locale=p_data->>'interface',spoken_language=p_data->>'spoken',listening_language=p_data->>'listening',subtitle_language=p_data->>'subtitles',pdf_language=p_data->>'pdf',speech_rate=p_data->>'rate' where id=a.id;
  return p_data;
 when 'language-reset' then
  if p_data is distinct from '{}'::jsonb then return null;end if;
  update public.wm_accounts set spoken_language='auto',listening_language='original',subtitle_language='original',pdf_language=locale,speech_rate='1' where id=a.id;
  return jsonb_build_object('interface',a.locale,'spoken','auto','listening','original','subtitles','original','pdf',a.locale,'rate','1');
 when 'profile-update' then
  v_name:=btrim(p_data->>'display_name');
  if v_name is null or length(v_name) not between 1 and 120 or p_data->>'locale' not in ('fr','en') or p_data->>'locale' is null then return null;end if;
  update public.wm_accounts set display_name=v_name,locale=p_data->>'locale' where id=a.id;
  return jsonb_build_object('updated',true);
 when 'onboarding-step' then
  if jsonb_typeof(p_data->'step') is distinct from 'number' or p_data->>'step' !~ '^[0-5]$' then return null;end if;
  v_step:=(p_data->>'step')::integer;
  if v_step>a.onboarding_step+1 then return null;end if;
  update public.wm_accounts set onboarding_step=greatest(onboarding_step,v_step) where id=a.id returning onboarding_step into v_step;
  return jsonb_build_object('step',v_step);
 when 'contacts' then
  select coalesce(jsonb_agg(q order by q->>'display_name',q->>'member_id'),'[]'::jsonb) into v_result from (
   select jsonb_build_object('member_id',m.account_id,'display_name',c.display_name,'role',m.role,'favorite',f.contact_id is not null,'manager_id',case when v_role='promoteur' or ma.manager_id=a.id then ma.manager_id else null end,'can_revoke',m.role in ('manager','staff') and (v_role='promoteur' or (v_role='manager' and m.role='staff' and ma.manager_id=a.id))) q
   from public.wm_memberships m join public.wm_accounts c on c.id=m.account_id and c.enabled
   left join public.wm_favorites f on f.account_id=a.id and f.workspace_id=w.id and f.contact_id=m.account_id
   left join public.wm_manager_assignments ma on ma.workspace_id=m.workspace_id and ma.staff_id=m.account_id
   where m.workspace_id=w.id and m.enabled and m.account_id<>a.id
   order by c.display_name,m.account_id limit 200
  ) q;
  return jsonb_build_object('contacts',v_result);
 when 'favorite' then
  v_target:=(p_data->>'member_id')::uuid;
  if v_target is null or v_target=a.id or jsonb_typeof(p_data->'enabled') is distinct from 'boolean' or not exists(select 1 from public.wm_memberships m join public.wm_accounts c on c.id=m.account_id and c.enabled where m.account_id=v_target and m.workspace_id=w.id and m.enabled) then return null;end if;
  if (p_data->>'enabled')::boolean then insert into public.wm_favorites values(a.id,w.id,v_target) on conflict do nothing;
  else delete from public.wm_favorites where account_id=a.id and workspace_id=w.id and contact_id=v_target;end if;
  return jsonb_build_object('updated',true);
 when 'groups' then
  select coalesce(jsonb_agg(jsonb_build_object('id',g.id,'name',g.name,'member_ids',
   coalesce((select jsonb_agg(mid order by mid) from unnest(g.member_ids) mid
   join public.wm_memberships m on m.account_id=mid and m.workspace_id=w.id and m.enabled
   join public.wm_accounts c on c.id=mid and c.enabled),'[]'::jsonb)) order by g.name,g.id),'[]'::jsonb) into v_result
  from public.wm_contact_groups g where g.account_id=a.id and g.workspace_id=w.id;
  return jsonb_build_object('groups',v_result);
 when 'group-save' then
  v_target:=(p_data->>'id')::uuid;v_name:=btrim(p_data->>'name');
  if v_target is null or v_name is null or length(v_name) not between 1 and 80 or jsonb_typeof(p_data->'member_ids') is distinct from 'array' then return null;end if;
  if jsonb_array_length(p_data->'member_ids')>100 then return null;end if;
  if exists(select 1 from jsonb_array_elements_text(p_data->'member_ids') as x(mid) where mid::uuid=a.id or not exists(select 1 from public.wm_memberships m join public.wm_accounts c on c.id=m.account_id and c.enabled where m.account_id=mid::uuid and m.workspace_id=w.id and m.enabled)) then return null;end if;
  if exists(select 1 from public.wm_contact_groups g where g.id=v_target and (g.account_id<>a.id or g.workspace_id<>w.id)) then return null;end if;
  if exists(select 1 from public.wm_contact_groups g where g.account_id=a.id and g.workspace_id=w.id and g.name=v_name and g.id<>v_target) then return null;end if;
  if not exists(select 1 from public.wm_contact_groups g where g.id=v_target) and (select count(*) from public.wm_contact_groups g where g.account_id=a.id and g.workspace_id=w.id)>=50 then return null;end if;
  insert into public.wm_contact_groups(id,account_id,workspace_id,name,member_ids)
   values(v_target,a.id,w.id,v_name,array(select distinct mid::uuid from jsonb_array_elements_text(p_data->'member_ids') as x(mid) order by mid::uuid))
   on conflict(id) do update set name=excluded.name,member_ids=excluded.member_ids where wm_contact_groups.account_id=a.id and wm_contact_groups.workspace_id=w.id;
  return jsonb_build_object('updated',true,'id',v_target);
 when 'group-delete' then
  v_target:=(p_data->>'id')::uuid;
  delete from public.wm_contact_groups where id=v_target and account_id=a.id and workspace_id=w.id;
  if not found then return null;end if;
  return jsonb_build_object('updated',true);
 when 'invite' then
  v_newrole:=p_data->>'role';
  if w.kind<>'enterprise' or v_role not in ('promoteur','manager') or v_newrole not in ('manager','staff') or v_newrole is null or (v_role='manager' and v_newrole<>'staff') then return null;end if;
  if coalesce(p_data->>'login_id','') !~ '^WM-[A-Z0-9]{8,24}$' then return null;end if;
  select id into v_target from public.wm_accounts where login_id=p_data->>'login_id' and enabled;
  -- Neutral success avoids exposing whether a global identifier exists.
  if not found or v_target=a.id or exists(select 1 from public.wm_memberships where account_id=v_target and workspace_id=w.id and enabled) then return jsonb_build_object('accepted',true);end if;
  update public.wm_membership_invites set status='revoked' where workspace_id=w.id and target_id=v_target and status='pending' and expires_at<=clock_timestamp();
  insert into public.wm_membership_invites(workspace_id,target_id,sender_id,role) values(w.id,v_target,a.id,v_newrole) on conflict do nothing;
  return jsonb_build_object('accepted',true);
 when 'invitations' then
  select coalesce(jsonb_agg(jsonb_build_object('id',i.id,'workspace_name',x.name,'role',i.role,'expires_at',i.expires_at) order by i.created_at desc),'[]'::jsonb) into v_result
  from public.wm_membership_invites i join public.wm_workspaces x on x.id=i.workspace_id and x.enabled
  join public.wm_memberships m on m.account_id=i.sender_id and m.workspace_id=i.workspace_id and m.enabled
  where i.target_id=a.id and i.status='pending' and i.expires_at>clock_timestamp() and (m.role='promoteur' or (m.role='manager' and i.role='staff'));
  return jsonb_build_object('invitations',v_result);
 when 'respond-invite' then
  if jsonb_typeof(p_data->'accept') is distinct from 'boolean' then return null;end if;
  select * into v_inv from public.wm_membership_invites where id=(p_data->>'id')::uuid and target_id=a.id and status='pending' and expires_at>clock_timestamp() for update;
  if not found then return null;end if;
  if not exists(select 1 from public.wm_workspaces x join public.wm_memberships m on m.workspace_id=x.id join public.wm_accounts c on c.id=m.account_id and c.enabled where x.id=v_inv.workspace_id and x.enabled and x.kind='enterprise' and m.account_id=v_inv.sender_id and m.enabled and (m.role='promoteur' or (m.role='manager' and v_inv.role='staff'))) then return null;end if;
  if (p_data->>'accept')::boolean then
   -- Preserve existing active memberships; a disabled membership cannot
   -- silently be revived by an old invitation.
   if exists(select 1 from public.wm_memberships where account_id=a.id and workspace_id=v_inv.workspace_id) then return null;end if;
   insert into public.wm_memberships(account_id,workspace_id,role) values(a.id,v_inv.workspace_id,v_inv.role);
   if v_inv.role='staff' and exists(select 1 from public.wm_memberships m where m.account_id=v_inv.sender_id and m.workspace_id=v_inv.workspace_id and m.enabled and m.role='manager') then
    insert into public.wm_manager_assignments(workspace_id,staff_id,manager_id) values(v_inv.workspace_id,a.id,v_inv.sender_id);
   end if;
   update public.wm_membership_invites set status='accepted' where id=v_inv.id;
  else update public.wm_membership_invites set status='declined' where id=v_inv.id;end if;
  return jsonb_build_object('updated',true);
 when 'manager-assign' then
  if w.kind<>'enterprise' or v_role<>'promoteur' or not (p_data ? 'manager_id') then return null;end if;
  v_target:=(p_data->>'member_id')::uuid;v_manager:=(p_data->>'manager_id')::uuid;
  if not exists(select 1 from public.wm_memberships m join public.wm_accounts c on c.id=m.account_id and c.enabled where m.workspace_id=w.id and m.account_id=v_target and m.enabled and m.role='staff') then return null;end if;
  if v_manager is null then delete from public.wm_manager_assignments where workspace_id=w.id and staff_id=v_target;
  else
   if not exists(select 1 from public.wm_memberships m join public.wm_accounts c on c.id=m.account_id and c.enabled where m.workspace_id=w.id and m.account_id=v_manager and m.enabled and m.role='manager') then return null;end if;
   insert into public.wm_manager_assignments(workspace_id,staff_id,manager_id) values(w.id,v_target,v_manager)
   on conflict(workspace_id,staff_id) do update set manager_id=excluded.manager_id;
  end if;
  return jsonb_build_object('updated',true);
 when 'member-role' then
  v_target:=(p_data->>'member_id')::uuid;v_newrole:=p_data->>'role';
  if w.kind<>'enterprise' or v_role<>'promoteur' or v_newrole is null or v_newrole not in ('manager','staff') or v_target=a.id then return null;end if;
  update public.wm_memberships set role=v_newrole where workspace_id=w.id and account_id=v_target and role in ('manager','staff') and enabled;
  if not found then return null;end if;
  delete from public.wm_manager_assignments where workspace_id=w.id and (staff_id=v_target or manager_id=v_target);
  update public.wm_device_sessions set revoked_at=clock_timestamp() where workspace_id=w.id and account_id=v_target and revoked_at is null;
  update public.wm_membership_invites set status='revoked' where workspace_id=w.id and sender_id=v_target and status='pending';
  return jsonb_build_object('updated',true);
 when 'revoke-member' then
  v_target:=(p_data->>'member_id')::uuid;
  if w.kind<>'enterprise' or v_target=a.id or not (v_role='promoteur' or (v_role='manager' and exists(select 1 from public.wm_manager_assignments ma where ma.workspace_id=w.id and ma.staff_id=v_target and ma.manager_id=a.id))) then return null;end if;
  update public.wm_memberships set enabled=false where workspace_id=w.id and account_id=v_target and (role='staff' or (v_role='promoteur' and role='manager')) and enabled;
  if not found then return null;end if;
  update public.wm_device_sessions set revoked_at=clock_timestamp() where workspace_id=w.id and account_id=v_target and revoked_at is null;
  update public.wm_membership_invites set status='revoked' where workspace_id=w.id and (sender_id=v_target or target_id=v_target) and status='pending';
  delete from public.wm_manager_assignments where workspace_id=w.id and (staff_id=v_target or manager_id=v_target);
  delete from public.wm_favorites where workspace_id=w.id and (account_id=v_target or contact_id=v_target);
  delete from public.wm_contact_groups where workspace_id=w.id and account_id=v_target;
  update public.wm_contact_groups set member_ids=array_remove(member_ids,v_target) where workspace_id=w.id and v_target=any(member_ids);
  return jsonb_build_object('updated',true);
 else return null;
 end case;
end $wm$;
revoke all on function public.wm_identity_action(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_identity_action(text,text,jsonb) to service_role;
-- Separate rotating opaque refresh credentials. The refresh secret is never
-- stored in clear text on the server, and its absolute deadline is preserved.
create function public.wm_attach_refresh(p_hash text,p_refresh_hash text,p_remember boolean)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record;
begin
 if p_refresh_hash is null or p_refresh_hash !~ '^[a-f0-9]{64}$' or p_refresh_hash=p_hash or p_remember is null then return false;end if;
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required then return false;end if;
 perform 1 from public.wm_accounts where id=s.account_id and enabled and not password_change_required for update;
 if not found then return false;end if;
 update public.wm_device_sessions set refresh_hash=p_refresh_hash,refresh_until=clock_timestamp()+case when p_remember then interval '30 days' else interval '8 hours' end,remember_me=p_remember
 where id=s.session_id and revoked_at is null and expires_at>clock_timestamp() and refresh_hash is null
 and exists(select 1 from public.wm_session_context(p_hash) c where c.session_id=s.session_id and not c.password_change_required);
 return found;
end $wm$;
revoke all on function public.wm_attach_refresh(text,text,boolean) from public,anon,authenticated;
grant execute on function public.wm_attach_refresh(text,text,boolean) to service_role;

create function public.wm_rotate_refresh(p_old text,p_installation uuid,p_access text,p_refresh text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare v_account uuid; d public.wm_device_sessions%rowtype; v_id uuid; t timestamptz;
begin
 if p_old is null or p_access is null or p_refresh is null or p_access !~ '^[a-f0-9]{64}$' or p_refresh !~ '^[a-f0-9]{64}$' or p_access=p_refresh or p_old=p_access or p_old=p_refresh then return null;end if;
 select account_id into v_account from public.wm_device_sessions where refresh_hash=p_old;
 if not found then return null;end if;
 perform 1 from public.wm_accounts where id=v_account and enabled and not password_change_required and password_change_id is null for update;
 if not found then return null;end if;
 select * into d from public.wm_device_sessions where refresh_hash=p_old and account_id=v_account and installation_id=p_installation and revoked_at is null for update;
 if not found then return null;end if;
 t:=clock_timestamp();
 if d.refresh_until<=t or not exists(select 1 from public.wm_memberships m join public.wm_workspaces w on w.id=m.workspace_id and w.enabled where m.account_id=d.account_id and m.workspace_id=d.workspace_id and m.enabled and ((w.kind='individual' and m.role='owner') or (w.kind='enterprise' and m.role in ('promoteur','manager','staff')))) then return null;end if;
 update public.wm_device_sessions set revoked_at=t,refresh_hash=null,refresh_until=null where id=d.id;
 insert into public.wm_device_sessions(account_id,installation_id,workspace_id,token_hash,expires_at,refresh_hash,refresh_until,remember_me)
 values(d.account_id,d.installation_id,d.workspace_id,p_access,least(t+interval '30 minutes',d.refresh_until),p_refresh,d.refresh_until,d.remember_me) returning id into v_id;
 return v_id;
end $wm$;
revoke all on function public.wm_rotate_refresh(text,uuid,text,text) from public,anon,authenticated;
grant execute on function public.wm_rotate_refresh(text,uuid,text,text) to service_role;

-- Private self-profile thumbnail. No public Storage URL or cross-account access.
create table public.wm_profile_photos(
 account_id uuid primary key references public.wm_accounts(id) on delete cascade,
 jpeg bytea not null check(octet_length(jpeg) between 4 and 65536),
 updated_at timestamptz not null default clock_timestamp()
);
alter table public.wm_profile_photos enable row level security;
revoke all on public.wm_profile_photos from public,anon,authenticated;
grant select,insert,update,delete on public.wm_profile_photos to service_role;
create function public.wm_profile_photo(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record; b bytea; raw text;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required then return null;end if;
 perform 1 from public.wm_accounts where id=s.account_id and enabled and not password_change_required for update;
 if not found or not exists(select 1 from public.wm_session_context(p_hash) c where c.session_id=s.session_id and not c.password_change_required) then return null;end if;
 if p_data is null or jsonb_typeof(p_data)<>'object' then return null;end if;
 if p_action='photo-read' then
  if p_data<>'{}'::jsonb then return null;end if;
  select jpeg into b from public.wm_profile_photos where account_id=s.account_id;
  return jsonb_build_object('jpeg',case when b is null then null else replace(encode(b,'base64'),chr(10),'') end);
 elsif p_action='photo-delete' then
  if p_data<>'{}'::jsonb then return null;end if;
  delete from public.wm_profile_photos where account_id=s.account_id;
  return jsonb_build_object('updated',true);
 elsif p_action='photo-save' then
  if not (p_data ? 'jpeg') or p_data-'jpeg'<>'{}'::jsonb or jsonb_typeof(p_data->'jpeg')<>'string' then return null;end if;
  raw:=p_data->>'jpeg';
  if length(raw)>87384 or length(raw)%4<>0 or raw !~ '^[A-Za-z0-9+/]+={0,2}$' then return null;end if;
  begin b:=decode(raw,'base64');exception when others then return null;end;
  if octet_length(b) not between 4 and 65536 or substring(b from 1 for 2)<>decode('ffd8','hex') or substring(b from octet_length(b)-1 for 2)<>decode('ffd9','hex') then return null;end if;
  insert into public.wm_profile_photos(account_id,jpeg) values(s.account_id,b)
  on conflict(account_id) do update set jpeg=excluded.jpeg,updated_at=clock_timestamp();
  return jsonb_build_object('updated',true);
 end if;
 return null;
end $wm$;
revoke all on function public.wm_profile_photo(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_profile_photo(text,text,jsonb) to service_role;
-- Offline recovery proof: generated after GoTrue reauthentication, never stored plaintext.
-- Internal service RPCs only. The Edge gateway must verify the current password before enrollment.
create table public.wm_recovery_keys(
 account_id uuid primary key references public.wm_accounts(id) on delete cascade,
 key_hash text not null unique check(key_hash ~ '^[a-f0-9]{64}$'),
 epoch bigint not null,
 created_at timestamptz not null default clock_timestamp(),
 operation_id uuid,
 password_commitment text check(password_commitment is null or password_commitment ~ '^[a-f0-9]{64}$'),
 write_started_at timestamptz,
 consumed_at timestamptz,
 completed_at timestamptz,
 check((operation_id is null)=(consumed_at is null)),
 check((operation_id is null)=(password_commitment is null)),
 check(completed_at is null or consumed_at is not null)
);
alter table public.wm_recovery_keys enable row level security;
revoke all on public.wm_recovery_keys from public,anon,authenticated;
grant select,insert,update,delete on public.wm_recovery_keys to service_role;
create function public.wm_enroll_recovery_key(p_hash text,p_key_hash text,p_epoch bigint)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record; a public.wm_accounts%rowtype;
begin
 if p_key_hash is null or p_key_hash !~ '^[a-f0-9]{64}$' then return false;end if;
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required then return false;end if;
 select * into a from public.wm_accounts where id=s.account_id and enabled for update;
 if not found or a.password_change_required or a.password_change_id is not null or a.credential_epoch is distinct from p_epoch then return false;end if;
 if not exists(select 1 from public.wm_session_context(p_hash) c where c.session_id=s.session_id and not c.password_change_required) then return false;end if;
 insert into public.wm_recovery_keys(account_id,key_hash,epoch) values(a.id,p_key_hash,a.credential_epoch)
 on conflict(account_id) do update set key_hash=excluded.key_hash,epoch=excluded.epoch,created_at=clock_timestamp(),operation_id=null,password_commitment=null,write_started_at=null,consumed_at=null,completed_at=null;
 return true;
end $wm$;
revoke all on function public.wm_enroll_recovery_key(text,text,bigint) from public,anon,authenticated;
grant execute on function public.wm_enroll_recovery_key(text,text,bigint) to service_role;
create function public.wm_begin_key_recovery(p_identifier text,p_key_hash text,p_request uuid,p_commitment text)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a public.wm_accounts%rowtype; k public.wm_recovery_keys%rowtype;
begin
 if p_request is null or p_key_hash is null or p_key_hash !~ '^[a-f0-9]{64}$' or p_commitment is null or p_commitment !~ '^[a-f0-9]{64}$' then return null;end if;
 select * into a from public.wm_accounts where login_id=p_identifier and enabled for update;
 if not found then return null;end if;
 select * into k from public.wm_recovery_keys where account_id=a.id and key_hash=p_key_hash for update;
 if not found or k.completed_at is not null then return null;end if;
 if k.operation_id is not null then
  if k.operation_id=p_request and k.password_commitment=p_commitment and a.password_change_id=p_request and a.password_change_session=p_request and a.credential_epoch=k.epoch+1 then
   return jsonb_build_object('mode',case when k.write_started_at is null then 'start' else 'verify' end,'account_id',a.id,'auth_user_id',a.auth_user_id,'auth_alias',a.auth_alias);
  end if;
  return null;
 end if;
 if a.password_change_id is not null or a.credential_epoch<>k.epoch then return null;end if;
 update public.wm_recovery_keys set operation_id=p_request,password_commitment=p_commitment,consumed_at=clock_timestamp() where account_id=a.id;
 update public.wm_accounts set credential_epoch=credential_epoch+1,password_change_required=true,password_change_id=p_request,password_change_session=p_request where id=a.id;
 update public.wm_device_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()),refresh_hash=null,refresh_until=null where account_id=a.id;
 return jsonb_build_object('mode','start','account_id',a.id,'auth_user_id',a.auth_user_id,'auth_alias',a.auth_alias);
end $wm$;
revoke all on function public.wm_begin_key_recovery(text,text,uuid,text) from public,anon,authenticated;
grant execute on function public.wm_begin_key_recovery(text,text,uuid,text) to service_role;
create function public.wm_prepare_key_recovery_write(p_account uuid,p_key_hash text,p_request uuid,p_commitment text)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
begin
 perform 1 from public.wm_accounts where id=p_account and enabled and password_change_id=p_request and password_change_session=p_request for update;
 if not found then return false;end if;
 update public.wm_recovery_keys set write_started_at=clock_timestamp() where account_id=p_account and key_hash=p_key_hash and operation_id=p_request and password_commitment=p_commitment and completed_at is null and write_started_at is null;
 return found;
end $wm$;
revoke all on function public.wm_prepare_key_recovery_write(uuid,text,uuid,text) from public,anon,authenticated;
grant execute on function public.wm_prepare_key_recovery_write(uuid,text,uuid,text) to service_role;
create function public.wm_finish_key_recovery(p_account uuid,p_key_hash text,p_request uuid,p_commitment text)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a public.wm_accounts%rowtype; k public.wm_recovery_keys%rowtype;
begin
 select * into a from public.wm_accounts where id=p_account and enabled for update;
 if not found then return false;end if;
 select * into k from public.wm_recovery_keys where account_id=a.id and key_hash=p_key_hash and operation_id=p_request and password_commitment=p_commitment and completed_at is null for update;
 if not found or a.password_change_id is distinct from p_request or a.password_change_session is distinct from p_request or a.credential_epoch<>k.epoch+1 then return false;end if;
 update public.wm_recovery_keys set completed_at=clock_timestamp() where account_id=a.id;
 update public.wm_accounts set password_change_required=false,password_change_id=null,password_change_session=null where id=a.id;
 update public.wm_recovery_requests set status='resolved' where account_id=a.id and status='pending';
 return true;
end $wm$;
revoke all on function public.wm_finish_key_recovery(uuid,text,uuid,text) from public,anon,authenticated;
grant execute on function public.wm_finish_key_recovery(uuid,text,uuid,text) to service_role;

-- Source widemeet_n2_n3_rooms.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- WideMeet N2/N3 transactional room storage candidate. No media/provider or payment activation.

create table public.wm_room_entitlements(
 workspace_id uuid primary key references public.wm_workspaces(id),
 plan text not null check(plan in ('access','premium')),
 valid_until timestamptz not null,
 enabled boolean not null default false
);
create table public.wm_rooms(
 id uuid primary key,
 workspace_id uuid not null references public.wm_workspaces(id),
 host_id uuid not null,
 revision bigint not null check(revision>=1),
 state jsonb not null check(jsonb_typeof(state)='object'),
 foreign key(host_id,workspace_id) references public.wm_memberships(account_id,workspace_id),
 check((state->>'id') is not distinct from id::text and (state->>'workspaceId') is not distinct from workspace_id::text and (state->>'hostId') is not distinct from host_id::text and (state->>'revision')::bigint is not distinct from revision),
 check(octet_length(state::text)<=1048576)
);
create index wm_rooms_workspace on public.wm_rooms(workspace_id);
-- A named external guest is never made a member of the host workspace.
create table public.wm_external_guests(
 id uuid primary key,room_id uuid not null references public.wm_rooms(id),account_id uuid not null references public.wm_accounts(id),
 token_hash text not null unique check(token_hash~'^[a-f0-9]{64}$'),expires_at timestamptz not null,
 created_at timestamptz not null default clock_timestamp(),redeemed_at timestamptz,revoked_at timestamptz,
 unique(room_id,account_id),check(expires_at>created_at)
);
alter table public.wm_external_guests enable row level security;
revoke all on public.wm_external_guests from public,anon,authenticated;
grant select,insert,update on public.wm_external_guests to service_role;
create function public.wm_external_guest_valid(p_room uuid,p_account uuid)
returns boolean language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select exists(select 1 from public.wm_external_guests g join public.wm_rooms r on r.id=g.room_id join public.wm_accounts a on a.id=g.account_id and a.enabled and not a.password_change_required
 where g.room_id=p_room and g.account_id=p_account and g.redeemed_at is not null and g.revoked_at is null
 and (r.state->>'hardEndMs')::bigint>floor(extract(epoch from now())*1000)::bigint
 and not exists(select 1 from public.wm_memberships m where m.workspace_id=r.workspace_id and m.account_id=g.account_id))
$wm$;
revoke all on function public.wm_external_guest_valid(uuid,uuid) from public,anon,authenticated;
grant execute on function public.wm_external_guest_valid(uuid,uuid) to service_role;

alter table public.wm_room_entitlements enable row level security;
alter table public.wm_rooms enable row level security;
revoke all on public.wm_room_entitlements,public.wm_rooms from public,anon,authenticated;
grant select,insert,update,delete on public.wm_room_entitlements,public.wm_rooms to service_role;
-- Trusted server context, not caller-provided role or plan. No client execution grant.
create function public.wm_room_actor(p_hash text)
returns table(account_id uuid,workspace_id uuid,role text,plan text,entitlement_end_ms bigint)
language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select s.account_id,s.workspace_id,m.role,e.plan,floor(extract(epoch from e.valid_until)*1000)::bigint
 from public.wm_session_context(p_hash) s
 join public.wm_memberships m on m.account_id=s.account_id and m.workspace_id=s.workspace_id and m.enabled
 join public.wm_room_entitlements e on e.workspace_id=s.workspace_id and e.enabled and e.valid_until>now()
 where not s.password_change_required
$wm$;
revoke all on function public.wm_room_actor(text) from public,anon,authenticated;
grant execute on function public.wm_room_actor(text) to service_role;
-- Room-specific entitlement boundary; billing draft replaces this default with paid-pass support.
create function public.wm_room_actor_for(p_hash text,p_room uuid)
returns table(account_id uuid,workspace_id uuid,role text,plan text,entitlement_end_ms bigint)
language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select * from public.wm_room_actor(p_hash)
$wm$;
revoke all on function public.wm_room_actor_for(text,uuid) from public,anon,authenticated;
grant execute on function public.wm_room_actor_for(text,uuid) to service_role;
-- Lock workspace entitlement and current account, membership and session before write.
-- Ordering account -> workspace -> membership -> device matches identity account lock.
create function public.wm_lock_room_actor_for(p_hash text,p_room uuid)
returns table(account_id uuid,workspace_id uuid,role text,plan text,entitlement_end_ms bigint)
language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a uuid; w uuid;
begin
 select s.account_id,s.workspace_id into a,w from public.wm_device_sessions s where s.token_hash=p_hash;
 if not found then return;end if;
 perform 1 from public.wm_accounts x where x.id=a and x.enabled and not x.password_change_required for share;
 if not found then return;end if;
 perform 1 from public.wm_workspaces x where x.id=w and x.enabled for share;
 if not found then return;end if;
 perform 1 from public.wm_memberships x where x.account_id=a and x.workspace_id=w and x.enabled for share;
 if not found then return;end if;
 perform 1 from public.wm_device_sessions x where x.token_hash=p_hash and x.revoked_at is null and x.expires_at>clock_timestamp() for share;
 if not found then return;end if;
 -- A guest's target workspace grant must remain active through the write.
 perform 1 from public.wm_workspaces x where x.id=(select r.workspace_id from public.wm_rooms r where r.id=p_room) and x.enabled for share;
 perform 1 from public.wm_room_entitlements x where x.workspace_id=(select r.workspace_id from public.wm_rooms r where r.id=p_room) and x.enabled and x.valid_until>clock_timestamp() for share;
 -- A global subscription can change only after its shared lock is released.
 perform 1 from public.wm_room_entitlements x where x.workspace_id=w and x.enabled and x.valid_until>clock_timestamp() for share;
 return query select c.account_id,c.workspace_id,c.role,c.plan,c.entitlement_end_ms from public.wm_room_actor_for(p_hash,p_room) c;
end $wm$;
revoke all on function public.wm_lock_room_actor_for(text,uuid) from public,anon,authenticated;
grant execute on function public.wm_lock_room_actor_for(text,uuid) to service_role;
create function public.wm_room_create(p_hash text,p_state jsonb)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a record; rid uuid;
begin
 select * into a from public.wm_lock_room_actor_for(p_hash,null);
 if not found or a.role not in ('owner','promoteur','manager') then return false;end if;
 if p_state is null or p_state->>'workspaceId' is distinct from a.workspace_id::text or p_state->>'hostId' is distinct from a.account_id::text or p_state->>'status' is distinct from 'scheduled' or p_state->>'revision' is distinct from '1' or jsonb_typeof(p_state->'participants') is distinct from 'array' or (p_state->>'hardEndMs')::bigint>a.entitlement_end_ms then return false;end if;
 if not exists(select 1 from jsonb_array_elements(p_state->'participants') p where p->>'memberId'=a.account_id::text and p->>'response'='accepted') then return false;end if;
 if exists(select 1 from jsonb_array_elements(p_state->'participants') p where not exists(select 1 from public.wm_memberships m join public.wm_accounts ac on ac.id=m.account_id and ac.enabled where m.workspace_id=a.workspace_id and m.enabled and m.account_id::text=p->>'memberId')) then return false;end if;
 rid:=(p_state->>'id')::uuid;
 insert into public.wm_rooms(id,workspace_id,host_id,revision,state) values(rid,a.workspace_id,a.account_id,1,p_state) on conflict(id) do nothing;
 return found;
end $wm$;
revoke all on function public.wm_room_create(text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_room_create(text,jsonb) to service_role;
-- Raw state is private service-to-service only; gateway must project permitted fields.
create function public.wm_room_read(p_hash text,p_room uuid)
returns jsonb language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select r.state from public.wm_rooms r join lateral public.wm_room_actor_for(p_hash,r.id) a on a.workspace_id=r.workspace_id
 where r.id=p_room and exists(select 1 from jsonb_array_elements(r.state->'participants') p where p->>'memberId'=a.account_id::text and p->>'excluded'='false')
$wm$;
revoke all on function public.wm_room_read(text,uuid) from public,anon,authenticated;
grant execute on function public.wm_room_read(text,uuid) to service_role;
-- The trusted gateway calls domain policy before CAS. SQL rejects scope, revoked session and stale version.
create function public.wm_room_write(p_hash text,p_room uuid,p_expected bigint,p_role text,p_plan text,p_state jsonb)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a record; v_old public.wm_rooms%rowtype; v_now_ms bigint; v_limit integer;
begin
 select * into a from public.wm_lock_room_actor_for(p_hash,p_room);
 if not found or a.role is distinct from p_role or a.plan is distinct from p_plan then return false;end if;
 -- Serialize all room transitions per workspace, including concurrent starts in different rooms.
 perform pg_advisory_xact_lock(hashtextextended('wm-room-quota:'||a.workspace_id::text,0));
 v_now_ms:=floor(extract(epoch from clock_timestamp())*1000)::bigint;
 select * into v_old from public.wm_rooms r where r.id=p_room and r.workspace_id=a.workspace_id for update;
 if not found or v_old.revision<>p_expected or not exists(select 1 from jsonb_array_elements(v_old.state->'participants') p where p->>'memberId'=a.account_id::text and p->>'excluded'='false') then return false;end if;
 if p_state is null or p_state->>'id' is distinct from v_old.id::text or p_state->>'workspaceId' is distinct from v_old.workspace_id::text or p_state->>'hostId' is distinct from v_old.host_id::text or (p_state->>'revision')::bigint is distinct from p_expected+1 or jsonb_typeof(p_state->'participants') is distinct from 'array' then return false;end if;
 if p_state->>'recording'='requested' and a.plan<>'premium' then return false;end if;
 if p_state->>'lobbyRequired' is distinct from 'true' and exists(select 1 from public.wm_external_guests g where g.room_id=p_room and g.revoked_at is null and (g.redeemed_at is not null or g.expires_at>clock_timestamp())) then return false;end if;
 if a.workspace_id<> (select s.workspace_id from public.wm_session_context(p_hash) s) and not public.wm_external_guest_valid(p_room,a.account_id) then return false;end if;
 -- A revoked participant must not block every subsequent legitimate transition.
 select jsonb_set(p_state,'{participants}',coalesce(jsonb_agg(case when p->>'memberId'<>v_old.host_id::text and not exists(select 1 from public.wm_memberships m join public.wm_accounts ac on ac.id=m.account_id and ac.enabled where m.workspace_id=a.workspace_id and m.enabled and m.account_id::text=p->>'memberId') and not public.wm_external_guest_valid(v_old.id,(p->>'memberId')::uuid) and exists(select 1 from jsonb_array_elements(v_old.state->'participants') oldp where oldp->>'memberId'=p->>'memberId') then p||jsonb_build_object('excluded',true,'consent',false,'moderatorPermissions','[]'::jsonb) else p end order by ord),'[]'::jsonb)) into p_state from jsonb_array_elements(p_state->'participants') with ordinality as x(p,ord);
 if exists(select 1 from jsonb_array_elements(p_state->'participants') p where p->>'excluded'='true' and exists(select 1 from jsonb_array_elements(v_old.state->'participants') oldp where oldp->>'memberId'=p->>'memberId' and oldp->>'excluded'='false')) then p_state:=p_state||jsonb_build_object('recording','off');end if;
 if p_state->>'status' in ('open','paused') then
  if (p_state->>'endMs')::bigint is null or (p_state->>'endMs')::bigint>least(a.entitlement_end_ms,(p_state->>'hardEndMs')::bigint) then return false;end if;
  if v_old.state->>'status' not in ('open','paused') then
   if (p_state->>'endMs')::bigint<=v_now_ms then return false;end if;
   -- Conservative test-tier capacity: Access=1, Premium=3; negotiated tier not yet configured.
   v_limit:=case when a.plan='access' then 1 else 3 end;
   if (select count(*) from public.wm_rooms r where r.workspace_id=a.workspace_id and r.id<>p_room and r.state->>'status' in ('open','paused') and (r.state->>'endMs')::bigint>v_now_ms)>=v_limit then return false;end if;
  end if;
 end if;
 if exists(select 1 from jsonb_array_elements(p_state->'participants') p where not exists(select 1 from public.wm_memberships m join public.wm_accounts ac on ac.id=m.account_id and ac.enabled where m.workspace_id=a.workspace_id and m.enabled and m.account_id::text=p->>'memberId') and not public.wm_external_guest_valid(v_old.id,(p->>'memberId')::uuid) and p->>'excluded' is distinct from 'true') then return false;end if;
 -- Persist the trusted starting entitlement for deterministic expiry archival.
 if v_old.state->>'status'='scheduled' and p_state->>'status' in ('open','paused') then
  p_state:=p_state||jsonb_build_object('startPlan',a.plan,'startEntitlementEndMs',a.entitlement_end_ms);
 end if;
 update public.wm_rooms set revision=p_expected+1,state=p_state where id=p_room and revision=p_expected;
 return found;
end $wm$;
revoke all on function public.wm_room_write(text,uuid,bigint,text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_room_write(text,uuid,bigint,text,text,jsonb) to service_role;
-- Agenda summaries: no raw room state, chat, ballots or consent in list responses.
create function public.wm_room_list(p_hash text)
returns table(id uuid,title text,status text,scheduled_ms bigint,duration_minutes integer,revision bigint,host_id uuid,response text)
language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select r.id,r.state->>'title',r.state->>'status',(r.state->>'scheduledMs')::bigint,(r.state->>'durationMinutes')::integer,r.revision,r.host_id,p->>'response'
 from public.wm_rooms r join lateral public.wm_room_actor_for(p_hash,r.id) a on a.workspace_id=r.workspace_id
 cross join lateral jsonb_array_elements(r.state->'participants') p
 where p->>'memberId'=a.account_id::text and p->>'excluded'='false'
 order by (r.state->>'scheduledMs')::bigint desc nulls last,r.id limit 200
$wm$;
revoke all on function public.wm_room_list(text) from public,anon,authenticated;
grant execute on function public.wm_room_list(text) to service_role;
create function public.wm_room_contacts(p_hash text)
returns table(member_id uuid,display_name text,role text)
language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select m.account_id,ac.display_name,m.role
 from public.wm_room_actor(p_hash) a
 join public.wm_memberships m on m.workspace_id=a.workspace_id and m.enabled and m.account_id<>a.account_id
 join public.wm_accounts ac on ac.id=m.account_id and ac.enabled
 order by ac.display_name,m.account_id limit 200
$wm$;
revoke all on function public.wm_room_contacts(text) from public,anon,authenticated;
grant execute on function public.wm_room_contacts(text) to service_role;

-- B2 Connect: private ledger. Explicit host permission; only standard rooms initially.
create table public.wm_display_policy(
 room_id uuid primary key references public.wm_rooms(id),
 enabled boolean not null default false
);
create table public.wm_display_offers(
 code_hash text primary key check(code_hash~'^[a-f0-9]{64}$'),
 receiver_session uuid not null references public.wm_device_sessions(id),
 receiver_name text not null check(length(receiver_name) between 1 and 80),
 created_at timestamptz not null default clock_timestamp(),
 expires_at timestamptz not null,
 used_at timestamptz
);
create table public.wm_display_leases(
 id uuid primary key, room_id uuid not null references public.wm_rooms(id),
 source_session uuid not null references public.wm_device_sessions(id),
 receiver_session uuid not null references public.wm_device_sessions(id),
 offer_hash text not null unique references public.wm_display_offers(code_hash),
 expires_at timestamptz not null, revoked_at timestamptz,
 check(source_session<>receiver_session)
);
create index wm_display_source_idx on public.wm_display_leases(source_session,room_id);
alter table public.wm_display_policy enable row level security;
alter table public.wm_display_offers enable row level security;
alter table public.wm_display_leases enable row level security;
revoke all on public.wm_display_policy,public.wm_display_offers,public.wm_display_leases from public,anon,authenticated;
grant select,insert,update on public.wm_display_policy,public.wm_display_offers,public.wm_display_leases to service_role;

-- Only trusted Edge/proxy calls this function. Never send source_hash to a client.
create function public.wm_display_context(p_id uuid) returns jsonb
language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare l public.wm_display_leases%rowtype; ss public.wm_device_sessions%rowtype; rs public.wm_device_sessions%rowtype; r public.wm_rooms%rowtype; a record; p jsonb; now_ms bigint;
begin
 select * into l from public.wm_display_leases where id=p_id and revoked_at is null and expires_at>clock_timestamp();if not found then return null;end if;
 select * into ss from public.wm_device_sessions where id=l.source_session;
 select * into rs from public.wm_device_sessions where id=l.receiver_session;
 if ss.id is null or rs.id is null or ss.account_id<>rs.account_id or ss.workspace_id<>rs.workspace_id or ss.installation_id=rs.installation_id
 or not exists(select 1 from public.wm_session_context(ss.token_hash) x where not x.password_change_required)
 or not exists(select 1 from public.wm_session_context(rs.token_hash) x where not x.password_change_required) then return null;end if;
 select * into r from public.wm_rooms where id=l.room_id and workspace_id=ss.workspace_id;
 if not found then return null; end if;
 if jsonb_extract_path_text(r.state,'status') is distinct from 'open' then return null; end if;
 if coalesce(jsonb_extract_path_text(r.state,'confidentiality'),'standard') <> 'standard' then return null; end if;
 if not exists(select 1 from public.wm_display_policy d where d.room_id=r.id and d.enabled) then return null; end if;
 select * into a from public.wm_room_actor_for(ss.token_hash,r.id);if not found or a.account_id<>ss.account_id or a.workspace_id<>r.workspace_id then return null;end if;
 now_ms:=floor(extract(epoch from clock_timestamp())*1000)::bigint;
 if coalesce((r.state->>'endMs')::bigint,0)<=now_ms or a.entitlement_end_ms<=now_ms then return null;end if;
 select x into p from jsonb_array_elements(r.state->'participants') x where x->>'memberId'=ss.account_id::text and x->>'excluded'='false' and x->>'response'='accepted';
 if p is null or (r.state->>'lobbyRequired'='true' and ss.account_id<>r.host_id and p->>'lobbyStatus' is distinct from 'admitted') then return null;end if;
 return jsonb_build_object('source_hash',ss.token_hash,
 'ctx',jsonb_build_object(
 'meeting',jsonb_build_object('id',r.id,'orgId',r.workspace_id,'status','open','endMs',least((r.state->>'endMs')::bigint,a.entitlement_end_ms),'confidentiality','standard'),
 'actor',jsonb_build_object('enabled',true,'displayAllowed',true,'orgId',r.workspace_id,'meetingId',r.id,'memberId',ss.account_id),
 'source',jsonb_build_object('active',true,'orgId',r.workspace_id,'meetingId',r.id,'memberId',ss.account_id,'id',ss.id),
 'receiver',jsonb_build_object('approved',true,'active',true,'kind','widemeet_receiver','memberId',rs.account_id,'orgId',rs.workspace_id,'id',rs.id),
 'policy',jsonb_build_object('displayEnabled',true,'confidentialDisplayAllowed',false)),
 'lease',jsonb_build_object('id',l.id,'orgId',r.workspace_id,'meetingId',r.id,'memberId',ss.account_id,'sourceId',ss.id,'receiverId',rs.id,
 'expiresMs',least(floor(extract(epoch from l.expires_at)*1000)::bigint,(r.state->>'endMs')::bigint,a.entitlement_end_ms),'revoked',false,
 'canSubscribe',true,'canPublish',false,'canRecord',false,'canChat',false,'canControl',false));
end $wm$;
revoke all on function public.wm_display_context(uuid) from public,anon,authenticated;
grant execute on function public.wm_display_context(uuid) to service_role;

create function public.wm_display_action(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record; a record; r public.wm_rooms%rowtype; o public.wm_display_offers%rowtype; rs public.wm_device_sessions%rowtype; l public.wm_display_leases%rowtype; rid uuid; lid uuid; ch text; n text; v jsonb; now_at timestamptz;
begin
 perform pg_advisory_xact_lock(hashtextextended('wm-identity-action-v1',0));
 select * into s from public.wm_session_context(p_hash) where not password_change_required;
 if not found then return null;end if;
 now_at:=clock_timestamp();
 if p_action='offer' then
  ch:=p_data->>'code_hash';n:=btrim(p_data->>'name');
  if ch is null or ch!~'^[a-f0-9]{64}$' or n is null or length(n) not between 1 and 80 then return null;end if;
  select * into o from public.wm_display_offers where code_hash=ch;
  if found then if o.receiver_session=s.session_id and o.receiver_name=n and o.used_at is null and o.expires_at>now_at then return jsonb_build_object('offered',true);end if;return null;end if;
  if (select count(*) from public.wm_display_offers where receiver_session=s.session_id and created_at>now_at-interval '1 minute')>=5 then return null;end if;
  insert into public.wm_display_offers(code_hash,receiver_session,receiver_name,expires_at) values(ch,s.session_id,n,now_at+interval '60 seconds');
  return jsonb_build_object('offered',true);
 end if;
 if p_action='receive' then
  ch:=p_data->>'code_hash';
  select * into o from public.wm_display_offers where code_hash=ch and receiver_session=s.session_id;
  if not found then return null;end if;
  if o.used_at is null then if o.expires_at>now_at then return jsonb_build_object('pending',true);end if;return null;end if;
  select * into l from public.wm_display_leases where offer_hash=ch and receiver_session=s.session_id for update;
  if not found then return null;end if;
  v:=public.wm_display_context(l.id);if v is null then update public.wm_display_leases set revoked_at=coalesce(revoked_at,now_at) where id=l.id;return null;end if;
  -- Renew only before expiration, never resurrect revoked or expired leases.
  update public.wm_display_leases set expires_at=now_at+interval '30 seconds' where id=l.id;
  return public.wm_display_context(l.id);
 end if;
 if p_action='receiver-stop' then
  ch:=p_data->>'code_hash';
  select * into o from public.wm_display_offers where code_hash=ch and receiver_session=s.session_id;
  if not found then return null;end if;
  update public.wm_display_offers set used_at=coalesce(used_at,now_at) where code_hash=ch;
  update public.wm_display_leases set revoked_at=coalesce(revoked_at,now_at) where offer_hash=ch and receiver_session=s.session_id;
  return jsonb_build_object('stopped',true);
 end if;
 rid:=(p_data->>'room_id')::uuid;if rid is null then return null;end if;
 select * into a from public.wm_lock_room_actor_for(p_hash,rid);if not found or a.workspace_id<>s.workspace_id then return null;end if;
 select * into r from public.wm_rooms where id=rid and workspace_id=s.workspace_id for share;
 if not found then return null;end if;
 if p_action='source-stop' then
  update public.wm_display_leases set revoked_at=coalesce(revoked_at,now_at) where source_session=s.session_id and room_id=rid;
  return jsonb_build_object('stopped',true);
 end if;
 if jsonb_extract_path_text(r.state,'status') is distinct from 'open' then return null; end if;
 if coalesce(jsonb_extract_path_text(r.state,'confidentiality'),'standard') <> 'standard' then return null; end if;
 if coalesce(jsonb_extract_path_text(r.state,'endMs')::bigint,0)<=floor(extract(epoch from now_at)*1000)::bigint then return null; end if;
 if not exists(select 1 from jsonb_array_elements(r.state->'participants') x where x->>'memberId'=s.account_id::text and x->>'excluded'='false' and x->>'response'='accepted' and (coalesce(r.state->>'lobbyRequired','false')<>'true' or s.account_id=r.host_id or x->>'lobbyStatus'='admitted')) then return null;end if;
 if p_action='policy' then
  if s.account_id<>r.host_id or jsonb_typeof(p_data->'enabled') is distinct from 'boolean' then return null;end if;
  insert into public.wm_display_policy(room_id,enabled) values(rid,(p_data->>'enabled')::boolean) on conflict(room_id) do update set enabled=excluded.enabled;
  if not (p_data->>'enabled')::boolean then update public.wm_display_leases set revoked_at=coalesce(revoked_at,now_at) where room_id=rid;end if;
  return jsonb_build_object('enabled',(p_data->>'enabled')::boolean);
 end if;
 if p_action='source-status' then
  select * into l from public.wm_display_leases x where x.source_session=s.session_id and x.room_id=rid and x.revoked_at is null and x.expires_at>now_at order by x.expires_at desc limit 1;
  if found and public.wm_display_context(l.id) is not null then
   select * into o from public.wm_display_offers where code_hash=l.offer_hash;
   return jsonb_build_object('enabled',true,'receiver_name',o.receiver_name,'lease_id',l.id);
  end if;
  return jsonb_build_object('enabled',exists(select 1 from public.wm_display_policy d where d.room_id=rid and d.enabled));
 end if;
 if not exists(select 1 from public.wm_display_policy d where d.room_id=rid and d.enabled) then return null;end if;
 if p_action not in ('preview','confirm') then return null;end if;
 ch:=p_data->>'code_hash';
 select * into o from public.wm_display_offers where code_hash=ch and used_at is null and expires_at>now_at for update;
 if not found then return null;end if;
 select * into rs from public.wm_device_sessions where id=o.receiver_session;
 if not found or rs.account_id<>s.account_id or rs.workspace_id<>s.workspace_id or rs.installation_id=s.installation_id
 or not exists(select 1 from public.wm_session_context(rs.token_hash) x where not x.password_change_required) then return null;end if;
 if p_action='preview' then return jsonb_build_object('receiver_name',o.receiver_name);end if;
 if p_data->>'receiver_name' is distinct from o.receiver_name then return null;end if;
 lid:=(p_data->>'lease_id')::uuid;if lid is null then return null;end if;
 -- A new receiver replaces the old one; a used code can never be redeemed twice.
 update public.wm_display_leases set revoked_at=coalesce(revoked_at,now_at) where revoked_at is null and (source_session=s.session_id or receiver_session=rs.id);
 update public.wm_display_offers set used_at=now_at where code_hash=ch;
 insert into public.wm_display_leases(id,room_id,source_session,receiver_session,offer_hash,expires_at) values(lid,rid,s.session_id,rs.id,ch,now_at+interval '30 seconds');
 return jsonb_build_object('confirmed',true,'receiver_name',o.receiver_name,'lease_id',lid);
exception when invalid_text_representation or unique_violation then return null;
end $wm$;
-- Trusted SFU fencing is persistent: loss of the source must not permit automatic reactivation.
create function public.wm_display_transport_revoke(p_id uuid) returns boolean
language plpgsql security invoker set search_path=pg_catalog,public as $wm$
begin
 update public.wm_display_leases set revoked_at=coalesce(revoked_at,clock_timestamp()) where id=p_id;
 return found;
end $wm$;
revoke all on function public.wm_display_transport_revoke(uuid) from public,anon,authenticated;
grant execute on function public.wm_display_transport_revoke(uuid) to service_role;
revoke all on function public.wm_display_action(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_display_action(text,text,jsonb) to service_role;
-- Durable fence: even a pause/reopen between SFU polling ticks invalidates the old lease.
create function public.wm_display_room_fence() returns trigger
language plpgsql security invoker set search_path=pg_catalog,public as $wm$
begin
 if new.state->>'status' is distinct from 'open' or coalesce(new.state->>'confidentiality','standard')<>'standard'
 or coalesce((new.state->>'endMs')::bigint,0)<=floor(extract(epoch from clock_timestamp())*1000)::bigint then
  update public.wm_display_leases set revoked_at=coalesce(revoked_at,clock_timestamp()) where room_id=new.id and revoked_at is null;
 else
  update public.wm_display_leases l set revoked_at=clock_timestamp()
  where l.room_id=new.id and l.revoked_at is null and not exists(
   select 1 from public.wm_device_sessions ss, jsonb_array_elements(new.state->'participants') p
   where ss.id=l.source_session and p->>'memberId'=ss.account_id::text and p->>'excluded'='false' and p->>'response'='accepted'
   and (new.state->>'lobbyRequired' is distinct from 'true' or ss.account_id=new.host_id or p->>'lobbyStatus'='admitted'));
 end if;
 return new;
end $wm$;
revoke all on function public.wm_display_room_fence() from public,anon,authenticated;
grant execute on function public.wm_display_room_fence() to service_role;
create trigger wm_display_room_fence after update of state on public.wm_rooms for each row when (old.state is distinct from new.state) execute function public.wm_display_room_fence();

-- Source widemeet_n1_billing.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- N1 billing draft: no payment provider, transfer, or production activation.
-- Adapted from NAXA SERVICES intent/cancel/verified settlement separation.
-- Load after widemeet_n2_n3_rooms.sql because entitlement is defined there.

create table public.wm_billing_intents(
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null,
 workspace_id uuid not null references public.wm_workspaces(id),
 payer_id uuid not null references public.wm_accounts(id),
 offer text not null check(offer in ('access','premium','pass')),
 period text not null check(period in ('month','year','once')),
 capacity integer not null check(capacity between 1 and 100),
 channel text not null check(channel in ('OM','MOMO')),
 amount integer not null check(amount>0),
 currency text not null default 'XAF' check(currency='XAF'),
 status text not null default 'pending' check(status in ('pending','cancelled','confirmed')),
 created_at timestamptz not null default now(),
 expires_at timestamptz not null default (now()+interval '24 hours'),
 provider_ref text,
 proof_hash text check(proof_hash is null or proof_hash ~ '^[a-f0-9]{64}$'),
 confirmed_at timestamptz,
 unique(workspace_id,request_id),
 unique(channel,provider_ref),
 check((status='confirmed')=(provider_ref is not null and proof_hash is not null and confirmed_at is not null)),
 check(expires_at>created_at)
);
create table public.wm_paid_passes(
 intent_id uuid primary key references public.wm_billing_intents(id),
 workspace_id uuid not null references public.wm_workspaces(id),
 capacity integer not null check(capacity between 1 and 100),
 issued_at timestamptz not null,
 -- A paid pass is atomically bound to a single room by wm_pass_room_create.
 consumed_room_id uuid unique references public.wm_rooms(id),
 consumed_at timestamptz,
 valid_until timestamptz,
 check((consumed_at is null)=(consumed_room_id is null)),
 check((consumed_at is null)=(valid_until is null)),
 check(valid_until is null or (valid_until>consumed_at and valid_until<=consumed_at+interval '24 hours'))
);
alter table public.wm_billing_intents enable row level security;
alter table public.wm_paid_passes enable row level security;
revoke all on public.wm_billing_intents,public.wm_paid_passes from public,anon,authenticated;
grant select,insert,update on public.wm_billing_intents,public.wm_paid_passes to service_role;
create function public.wm_quote(p_kind text,p_offer text,p_period text,p_capacity integer)
returns integer language sql immutable security invoker set search_path=pg_catalog,public as $wm$
 select case
 when p_kind='enterprise' and p_offer='access' and p_capacity=20 and p_period='month' then 5000
 when p_kind='enterprise' and p_offer='access' and p_capacity=20 and p_period='year' then 50000
 when p_kind='enterprise' and p_offer='premium' and p_capacity=50 and p_period='month' then 10000
 when p_kind='enterprise' and p_offer='premium' and p_capacity=50 and p_period='year' then 100000
 when p_kind='individual' and p_offer='pass' and p_period='once' and p_capacity in (20,50,100) then case p_capacity when 20 then 1000 when 50 then 3000 else 5000 end
 else null end
$wm$;
revoke all on function public.wm_quote(text,text,text,integer) from public,anon,authenticated;
grant execute on function public.wm_quote(text,text,text,integer) to service_role;

create function public.wm_billing_action(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record; w public.wm_workspaces%rowtype; x public.wm_billing_intents%rowtype; v_role text; v_amount integer; v_capacity integer; v_request uuid; v_result jsonb;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required then return null;end if;
 perform 1 from public.wm_accounts where id=s.account_id and enabled and not password_change_required for update;
 if not found then return null;end if;
 if not exists(select 1 from public.wm_session_context(p_hash) c where c.session_id=s.session_id and not c.password_change_required) then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('wm-billing:'||s.workspace_id::text,0));
 select * into w from public.wm_workspaces where id=s.workspace_id and enabled;
 if not found then return null;end if;
 select role into v_role from public.wm_memberships where account_id=s.account_id and workspace_id=w.id and enabled;
 if not found or (w.kind='enterprise' and v_role<>'promoteur') or (w.kind='individual' and v_role<>'owner') then return null;end if;
 if p_action='billing-list' then
  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at desc),'[]'::jsonb) into v_result from (
   select id,offer,period,capacity,channel,amount,currency,status,created_at,expires_at,confirmed_at from public.wm_billing_intents where workspace_id=w.id order by created_at desc limit 100
  ) q;
  return jsonb_build_object('intents',v_result);
 elsif p_action='billing-create' then
  if jsonb_typeof(p_data->'capacity') is distinct from 'number' or coalesce(p_data->>'capacity','') !~ '^[0-9]{1,3}$' or coalesce(p_data->>'channel','') not in ('OM','MOMO') then return null;end if;
  v_capacity:=(p_data->>'capacity')::integer;v_request:=(p_data->>'request_id')::uuid;
  if v_request is null then return null;end if;
  v_amount:=public.wm_quote(w.kind,p_data->>'offer',p_data->>'period',v_capacity);
  if v_amount is null then return null;end if;
  -- Exact replay returns the existing intent, never a second payable order.
  select * into x from public.wm_billing_intents where workspace_id=w.id and request_id=v_request;
  if found then
   if x.payer_id<>s.account_id or x.offer is distinct from p_data->>'offer' or x.period is distinct from p_data->>'period' or x.capacity<>v_capacity or x.channel is distinct from p_data->>'channel' then return null;end if;
  else
   if (select count(*) from public.wm_billing_intents where workspace_id=w.id and status='pending' and expires_at>clock_timestamp())>=3 then return null;end if;
   insert into public.wm_billing_intents(request_id,workspace_id,payer_id,offer,period,capacity,channel,amount)
   values(v_request,w.id,s.account_id,p_data->>'offer',p_data->>'period',v_capacity,p_data->>'channel',v_amount) returning * into x;
  end if;
  return jsonb_build_object('id',x.id,'amount',x.amount,'currency',x.currency,'status',x.status,'expires_at',x.expires_at);
 elsif p_action='billing-cancel' then
  select * into x from public.wm_billing_intents where id=(p_data->>'id')::uuid and workspace_id=w.id and payer_id=s.account_id for update;
  if not found or x.status='confirmed' then return null;end if;
  update public.wm_billing_intents set status='cancelled' where id=x.id and status='pending';
  return jsonb_build_object('id',x.id,'status','cancelled');
 end if;
 return null;
end $wm$;
revoke all on function public.wm_billing_action(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_billing_action(text,text,jsonb) to service_role;

-- Internal adapter boundary. No public/client Edge action calls this function.
-- Only a future qualified central payment verifier may supply an independently
-- authenticated receipt, never client-declared SMS or a client success boolean.
create function public.wm_settle_verified_receipt(p_id uuid,p_channel text,p_reference text,p_amount integer,p_currency text,p_proof_hash text,p_paid_at timestamptz)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare x public.wm_billing_intents%rowtype; e public.wm_room_entitlements%rowtype; w uuid; t timestamptz:=clock_timestamp(); start_at timestamptz;
begin
 if p_reference is null or length(p_reference) not between 5 and 160 or p_proof_hash is null or p_proof_hash !~ '^[a-f0-9]{64}$' or p_currency is distinct from 'XAF' or p_paid_at is null or p_paid_at>t+interval '5 minutes' then return false;end if;
 select workspace_id into w from public.wm_billing_intents where id=p_id;
 if not found then return false;end if;
 perform pg_advisory_xact_lock(hashtextextended('wm-billing:'||w::text,0));
 select * into x from public.wm_billing_intents where id=p_id for update;
 if not found or x.channel is distinct from p_channel or x.amount is distinct from p_amount or p_paid_at<x.created_at-interval '5 minutes' or p_paid_at>x.expires_at then return false;end if;
 if x.status='confirmed' then return x.provider_ref=p_reference and x.proof_hash=p_proof_hash and x.confirmed_at=p_paid_at;end if;
 if x.status<>'pending' then return false;end if;
 if not exists(select 1 from public.wm_accounts a join public.wm_memberships m on m.account_id=a.id and m.enabled join public.wm_workspaces ws on ws.id=m.workspace_id and ws.enabled where a.id=x.payer_id and a.enabled and ws.id=x.workspace_id and ((ws.kind='enterprise' and m.role='promoteur') or (ws.kind='individual' and m.role='owner'))) then return false;end if;
 if exists(select 1 from public.wm_billing_intents b where b.channel=p_channel and b.provider_ref=p_reference and b.id<>x.id) then return false;end if;
 if x.offer='pass' then
  insert into public.wm_paid_passes(intent_id,workspace_id,capacity,issued_at) values(x.id,x.workspace_id,x.capacity,p_paid_at);
 else
  if (select count(*) from public.wm_memberships m where m.workspace_id=x.workspace_id and m.enabled and m.role<>'promoteur')>x.capacity then return false;end if;
  select * into e from public.wm_room_entitlements where workspace_id=x.workspace_id for update;
  if found and e.enabled and e.valid_until>t and e.plan<>x.offer then return false;end if;
  start_at:=greatest(t,coalesce(e.valid_until,t));
  insert into public.wm_room_entitlements(workspace_id,plan,valid_until,enabled)
  values(x.workspace_id,x.offer,start_at+case when x.period='year' then interval '1 year' else interval '1 month' end,true)
  on conflict(workspace_id) do update set plan=excluded.plan,valid_until=excluded.valid_until,enabled=true;
 end if;
 update public.wm_billing_intents set status='confirmed',provider_ref=p_reference,proof_hash=p_proof_hash,confirmed_at=p_paid_at where id=x.id;
 return true;
exception when unique_violation then return false;
end $wm$;
revoke all on function public.wm_settle_verified_receipt(uuid,text,text,integer,text,text,timestamptz) from public,anon,authenticated;
grant execute on function public.wm_settle_verified_receipt(uuid,text,text,integer,text,text,timestamptz) to service_role;

-- Enforce paid enterprise collaborator capacity on membership activation,
-- including direct trusted writes. The promoter is excluded from "added members".
create function public.wm_guard_member_capacity()
returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare lim integer;
begin
 if not new.enabled or new.role in ('owner','promoteur') then return new;end if;
 perform pg_advisory_xact_lock(hashtextextended('wm-billing:'||new.workspace_id::text,0));
 select case when e.plan='access' then 20 else 50 end into lim
 from public.wm_room_entitlements e join public.wm_workspaces w on w.id=e.workspace_id and w.kind='enterprise'
 where e.workspace_id=new.workspace_id and e.enabled and e.valid_until>clock_timestamp();
 if found and (select count(*) from public.wm_memberships m where m.workspace_id=new.workspace_id and m.enabled and m.role not in ('owner','promoteur') and m.account_id<>new.account_id)>=lim then
  raise exception 'workspace collaborator capacity reached' using errcode='23514';
 end if;
 return new;
end $wm$;
revoke all on function public.wm_guard_member_capacity() from public,anon,authenticated;
grant execute on function public.wm_guard_member_capacity() to service_role;
create trigger wm_membership_capacity_guard before insert or update of enabled,role,workspace_id on public.wm_memberships for each row execute function public.wm_guard_member_capacity();
-- A paid individual pass is bound to exactly one room at creation, not to an
-- unrestricted workspace entitlement. Clock starts at binding (conservative).
create function public.wm_pass_list(p_hash text)
returns jsonb language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select coalesce(jsonb_agg(jsonb_build_object('id',p.intent_id,'capacity',p.capacity,'room_id',p.consumed_room_id,'valid_until',p.valid_until) order by p.issued_at),'[]'::jsonb)
 from public.wm_session_context(p_hash) s join public.wm_workspaces w on w.id=s.workspace_id and w.kind='individual' and w.enabled
 join public.wm_memberships m on m.account_id=s.account_id and m.workspace_id=w.id and m.role='owner' and m.enabled
 join public.wm_paid_passes p on p.workspace_id=w.id
 where not s.password_change_required and (p.consumed_at is null or p.valid_until>now())
$wm$;
revoke all on function public.wm_pass_list(text) from public,anon,authenticated;
grant execute on function public.wm_pass_list(text) to service_role;
create function public.wm_pass_actor(p_hash text,p_intent uuid)
returns table(account_id uuid,workspace_id uuid,role text,plan text,entitlement_end_ms bigint,capacity integer)
language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select s.account_id,s.workspace_id,m.role,'premium'::text,floor(extract(epoch from now()+interval '24 hours')*1000)::bigint,p.capacity
 from public.wm_session_context(p_hash) s join public.wm_workspaces w on w.id=s.workspace_id and w.kind='individual' and w.enabled
 join public.wm_memberships m on m.account_id=s.account_id and m.workspace_id=w.id and m.role='owner' and m.enabled
 join public.wm_paid_passes p on p.workspace_id=w.id and p.intent_id=p_intent and p.consumed_at is null
 where not s.password_change_required
$wm$;
revoke all on function public.wm_pass_actor(text,uuid) from public,anon,authenticated;
grant execute on function public.wm_pass_actor(text,uuid) to service_role;
create function public.wm_pass_room_create(p_hash text,p_intent uuid,p_state jsonb)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a record; p public.wm_paid_passes%rowtype; rid uuid; t timestamptz; until_at timestamptz;
begin
 select * into a from public.wm_pass_actor(p_hash,p_intent);
 if not found then return false;end if;
 perform 1 from public.wm_accounts where id=a.account_id and enabled and not password_change_required for share;
 if not found then return false;end if;
 perform 1 from public.wm_workspaces where id=a.workspace_id and enabled and kind='individual' for share;
 if not found then return false;end if;
 perform 1 from public.wm_memberships where account_id=a.account_id and workspace_id=a.workspace_id and role='owner' and enabled for share;
 if not found then return false;end if;
 perform 1 from public.wm_device_sessions where token_hash=p_hash and revoked_at is null and expires_at>clock_timestamp() for share;
 if not found then return false;end if;
 select * into p from public.wm_paid_passes where intent_id=p_intent and workspace_id=a.workspace_id for update;
 if not found or p.consumed_at is not null then return false;end if;
 t:=clock_timestamp();until_at:=to_timestamp((p_state->>'hardEndMs')::bigint/1000.0);
 if p_state is null or p_state->>'workspaceId' is distinct from a.workspace_id::text or p_state->>'hostId' is distinct from a.account_id::text or p_state->>'status' is distinct from 'scheduled' or p_state->>'revision' is distinct from '1' or jsonb_typeof(p_state->'participants') is distinct from 'array' or until_at is null or until_at<=t or until_at>t+interval '24 hours' then return false;end if;
 if jsonb_array_length(p_state->'participants')>p.capacity or not exists(select 1 from jsonb_array_elements(p_state->'participants') x where x->>'memberId'=a.account_id::text and x->>'response'='accepted') then return false;end if;
 if exists(select 1 from jsonb_array_elements(p_state->'participants') x where not exists(select 1 from public.wm_memberships m join public.wm_accounts ac on ac.id=m.account_id and ac.enabled where m.workspace_id=a.workspace_id and m.enabled and m.account_id::text=x->>'memberId')) then return false;end if;
 rid:=(p_state->>'id')::uuid;
 insert into public.wm_rooms(id,workspace_id,host_id,revision,state) values(rid,a.workspace_id,a.account_id,1,p_state) on conflict(id) do nothing;
 if not found then return false;end if;
 update public.wm_paid_passes set consumed_room_id=rid,consumed_at=t,valid_until=until_at where intent_id=p_intent;
 return true;
end $wm$;
revoke all on function public.wm_pass_room_create(text,uuid,jsonb) from public,anon,authenticated;
grant execute on function public.wm_pass_room_create(text,uuid,jsonb) to service_role;
create or replace function public.wm_room_actor_for(p_hash text,p_room uuid)
returns table(account_id uuid,workspace_id uuid,role text,plan text,entitlement_end_ms bigint)
language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select a.* from public.wm_room_actor(p_hash) a join public.wm_workspaces w on w.id=a.workspace_id and w.kind='enterprise' where p_room is null or not public.wm_external_guest_valid(p_room,a.account_id) or exists(select 1 from public.wm_rooms rr where rr.id=p_room and rr.workspace_id=a.workspace_id)
 union all
 select s.account_id,s.workspace_id,m.role,'premium'::text,floor(extract(epoch from p.valid_until)*1000)::bigint
 from public.wm_session_context(p_hash) s join public.wm_workspaces w on w.id=s.workspace_id and w.kind='individual' and w.enabled
 join public.wm_memberships m on m.account_id=s.account_id and m.workspace_id=w.id and m.enabled
 join public.wm_paid_passes p on p.workspace_id=w.id and p.consumed_room_id=p_room and p.valid_until>now()
 where not s.password_change_required and m.role='owner'
 union all
 select s.account_id,r.workspace_id,'staff'::text,case when w.kind='individual' then 'premium' else e.plan end,
 floor(extract(epoch from case when w.kind='individual' then p.valid_until else e.valid_until end)*1000)::bigint
 from public.wm_session_context(p_hash) s join public.wm_rooms r on r.id=p_room
 join public.wm_workspaces w on w.id=r.workspace_id and w.enabled
 join public.wm_accounts h on h.id=r.host_id and h.enabled and not h.password_change_required
 join public.wm_memberships hm on hm.account_id=r.host_id and hm.workspace_id=r.workspace_id and hm.enabled and hm.role in ('owner','promoteur','manager')
 left join public.wm_room_entitlements e on e.workspace_id=w.id and e.enabled and e.valid_until>now()
 left join public.wm_paid_passes p on p.consumed_room_id=r.id and p.valid_until>now()
 where not s.password_change_required and public.wm_external_guest_valid(r.id,s.account_id)
 and ((w.kind='enterprise' and e.workspace_id is not null) or (w.kind='individual' and p.intent_id is not null))
$wm$;
revoke all on function public.wm_room_actor_for(text,uuid) from public,anon,authenticated;
grant execute on function public.wm_room_actor_for(text,uuid) to service_role;
-- Exact replay of a creation that was committed before a network response was lost.
-- No new charge or pass consumption. A changed request cannot read a previous creation.
create function public.wm_room_creation_replay(p_hash text,p_room uuid,p_digest text,p_intent uuid)
returns jsonb language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select r.state from public.wm_rooms r join lateral public.wm_room_actor_for(p_hash,r.id) a on a.workspace_id=r.workspace_id and a.account_id=r.host_id
 where r.id=p_room and a.role in ('owner','promoteur','manager') and p_digest~'^[a-f0-9]{64}$' and r.state->>'creationDigest'=p_digest
 and (p_intent is null and not exists(select 1 from public.wm_paid_passes p where p.consumed_room_id=r.id) or p_intent is not null and exists(select 1 from public.wm_paid_passes p where p.consumed_room_id=r.id and p.intent_id=p_intent))
$wm$;
revoke all on function public.wm_room_creation_replay(text,uuid,text,uuid) from public,anon,authenticated;
grant execute on function public.wm_room_creation_replay(text,uuid,text,uuid) to service_role;

-- Source widemeet_n2_external.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- Registered-account invitation, single recipient, single room, no tenant membership.
-- Token is high entropy, hash only at rest. Lobby required before issue.

create function public.wm_external_invite(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record;a record;r public.wm_rooms%rowtype;g public.wm_external_guests%rowtype;rid uuid;gid uuid;target_id uuid;digest text;cap integer;deadline timestamptz;t timestamptz:=clock_timestamp();next_state jsonb;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required or jsonb_typeof(p_data) is distinct from 'object' then return null;end if;
 perform 1 from public.wm_accounts where id=s.account_id and enabled and not password_change_required for share;if not found then return null;end if;
 perform 1 from public.wm_workspaces where id=s.workspace_id and enabled for share;if not found then return null;end if;
 perform 1 from public.wm_memberships where account_id=s.account_id and workspace_id=s.workspace_id and enabled for share;if not found then return null;end if;
 perform 1 from public.wm_device_sessions where id=s.session_id and revoked_at is null and expires_at>clock_timestamp() for share;if not found then return null;end if;
 if not exists(select 1 from public.wm_session_context(p_hash)) then return null;end if;
 begin rid:=(p_data->>'room_id')::uuid;gid:=(p_data->>'invite_id')::uuid;exception when invalid_text_representation then return null;end;
 digest:=p_data->>'digest';
 if p_action='redeem' then
  if digest is null or digest!~'^[a-f0-9]{64}$' then return null;end if;
  select * into g from public.wm_external_guests where token_hash=digest and account_id=s.account_id and revoked_at is null;
  if not found then return null;end if;
  rid:=g.room_id;gid:=g.id;
  select * into r from public.wm_rooms where id=rid for update;
  if not found or r.state->>'lobbyRequired' is distinct from 'true' or r.state->>'status' not in ('scheduled','open') or (r.state->>'hardEndMs')::bigint<=floor(extract(epoch from t)*1000)::bigint or r.state->>'status'='open' and ((r.state->>'endMs')::bigint<=floor(extract(epoch from t)*1000)::bigint or r.state->>'admissionLocked'='true') then return null;end if;
  select * into g from public.wm_external_guests where id=gid and account_id=s.account_id and token_hash=digest and revoked_at is null for update;
  if not found or exists(select 1 from public.wm_memberships where workspace_id=r.workspace_id and account_id=s.account_id) then return null;end if;
  if not exists(select 1 from public.wm_workspaces w join public.wm_memberships hm on hm.workspace_id=w.id and hm.account_id=r.host_id and hm.enabled and hm.role in ('owner','promoteur','manager') join public.wm_accounts ha on ha.id=r.host_id and ha.enabled and not ha.password_change_required where w.id=r.workspace_id and w.enabled and (exists(select 1 from public.wm_room_entitlements e where e.workspace_id=w.id and e.enabled and e.valid_until>t and w.kind='enterprise') or exists(select 1 from public.wm_paid_passes p where p.consumed_room_id=r.id and p.valid_until>t and w.kind='individual'))) then return null;end if;
  if g.redeemed_at is not null then
   if exists(select 1 from jsonb_array_elements(r.state->'participants') p where p->>'memberId'=s.account_id::text and p->>'excluded'='false') then return jsonb_build_object('room_id',rid);end if;
   return null;
  end if;
  if g.expires_at<=t or jsonb_array_length(r.state->'participants')>=coalesce((r.state->>'capacity')::integer,20) or exists(select 1 from jsonb_array_elements(r.state->'participants') p where p->>'memberId'=s.account_id::text) then return null;end if;
  update public.wm_external_guests set redeemed_at=t where id=gid;
  next_state:=jsonb_set(r.state,'{participants}',r.state->'participants'||jsonb_build_array(jsonb_build_object('memberId',s.account_id,'response','accepted','excluded',false,'chat',true,'mic',true,'screen',false,'consent',false,'lobbyStatus',case when r.state->>'status'='open' then 'waiting' else 'pending' end)));
  update public.wm_rooms set revision=r.revision+1,state=next_state||jsonb_build_object('revision',r.revision+1,'recording','off','events',coalesce(next_state->'events','[]'::jsonb)||jsonb_build_array(jsonb_build_object('id',gen_random_uuid(),'actor',s.account_id,'action','external_redeem','payload',jsonb_build_array('external_redeem',null,null,r.revision)::text,'at',floor(extract(epoch from t)*1000)::bigint))) where id=rid;
  return jsonb_build_object('room_id',rid);
 end if;
 select * into a from public.wm_lock_room_actor_for(p_hash,rid);
 if not found or a.role not in ('owner','promoteur','manager') then return null;end if;
 select * into r from public.wm_rooms where id=rid and workspace_id=a.workspace_id and host_id=s.account_id for update;
 if not found then return null;end if;
 if p_action='list' then
  return jsonb_build_object('items',coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'name',ac.display_name,'expires_at',x.expires_at,'redeemed_at',x.redeemed_at,'revoked_at',x.revoked_at) order by x.created_at desc) from public.wm_external_guests x join public.wm_accounts ac on ac.id=x.account_id where x.room_id=rid),'[]'::jsonb));
 end if;
 if r.state->>'status' not in ('scheduled','open') then return null;end if;
 if p_action='issue' then
  if r.state->>'lobbyRequired' is distinct from 'true' or gid is null or digest is null or digest!~'^[a-f0-9]{64}$' or coalesce(p_data->>'login_id','')!~'^WM-[A-Z0-9]{6,64}$' then return null;end if;
  select id into target_id from public.wm_accounts where login_id=p_data->>'login_id' and enabled and not password_change_required;
  if not found or target_id=s.account_id or exists(select 1 from public.wm_memberships where workspace_id=r.workspace_id and account_id=target_id) then return null;end if;
  select * into g from public.wm_external_guests where id=gid;
  if found then
   if g.room_id=rid and g.account_id=target_id and g.token_hash=digest and g.revoked_at is null and g.expires_at>t then return jsonb_build_object('id',gid,'expires_at',g.expires_at);end if;
   return null;
  end if;
  cap:=coalesce((r.state->>'capacity')::integer,20);
  if jsonb_array_length(r.state->'participants')+(select count(*) from public.wm_external_guests where room_id=rid and redeemed_at is null and revoked_at is null and expires_at>t)>=cap then return null;end if;
  deadline:=least(t+interval '24 hours',to_timestamp((r.state->>'hardEndMs')::double precision/1000));
  if deadline<=t then return null;end if;
  insert into public.wm_external_guests(id,room_id,account_id,token_hash,expires_at) values(gid,rid,target_id,digest,deadline) on conflict do nothing;
  if not found then return null;end if;
  return jsonb_build_object('id',gid,'expires_at',deadline);
 elsif p_action='revoke' then
  select * into g from public.wm_external_guests where id=gid and room_id=rid for update;if not found then return null;end if;
  if g.revoked_at is not null then return jsonb_build_object('revoked',true);end if;
  update public.wm_external_guests set revoked_at=t where id=gid;
  if g.redeemed_at is not null then
   select jsonb_set(r.state,'{participants}',coalesce(jsonb_agg(case when p->>'memberId'=g.account_id::text then p||jsonb_build_object('excluded',true,'consent',false,'moderatorPermissions','[]'::jsonb) else p end order by ord),'[]'::jsonb)) into next_state from jsonb_array_elements(r.state->'participants') with ordinality as x(p,ord);
   update public.wm_rooms set revision=r.revision+1,state=next_state||jsonb_build_object('revision',r.revision+1,'recording','off','events',coalesce(next_state->'events','[]'::jsonb)||jsonb_build_array(jsonb_build_object('id',gen_random_uuid(),'actor',s.account_id,'action','external_revoke','payload',jsonb_build_array('external_revoke',g.account_id,null,r.revision)::text,'at',floor(extract(epoch from t)*1000)::bigint))) where id=rid;
  end if;
  return jsonb_build_object('revoked',true);
 end if;
 return null;
end $wm$;
revoke all on function public.wm_external_invite(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_external_invite(text,text,jsonb) to service_role;

-- Source widemeet_n3_recording.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- Isolated qualification only. Provider IDs and private paths are never returned to clients.

create table public.wm_recording_runs(
 id uuid primary key default gen_random_uuid(),
 room_id uuid not null references public.wm_rooms(id),
 request_id uuid not null,
 phase text not null default 'starting' check(phase in ('starting','active','stopping','complete','discarded','failed')),
 disposition text not null default 'retain' check(disposition in ('retain','discard')),
 provider_id text unique,
 object_name text not null unique,
 started_at timestamptz,
 finished_at timestamptz,
 content_sha256 text,
 bytes bigint,
 stored_at timestamptz,
 storage_key text unique,
 check((stored_at is null)=(storage_key is null)),
 check(storage_key is null or storage_key=room_id::text||'/'||id::text||'.ogg'),
 created_at timestamptz not null default clock_timestamp(),
 unique(room_id,request_id),
 check(phase<>'complete' or (content_sha256 is not null and length(content_sha256)=64 and bytes>0 and finished_at is not null and disposition='retain'))
);
create unique index wm_one_live_recording on public.wm_recording_runs(room_id) where phase in ('starting','active','stopping');
alter table public.wm_recording_runs enable row level security;
revoke all on public.wm_recording_runs from public,anon,authenticated;
grant select,insert,update on public.wm_recording_runs to service_role;

-- The room, host, members and paid entitlement must still be valid.
create function public.wm_recording_policy(p_room uuid)
returns jsonb language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select jsonb_build_object(
  'room_id',r.id,
  'request_id',(select (e->>'id')::uuid from jsonb_array_elements(r.state->'events') with ordinality as x(e,n) where e->>'action'='record' and (e->>'payload')::jsonb->2='true'::jsonb order by n desc limit 1),
  'permitted',r.state->>'status'='open' and r.state->>'recording'='requested'
    and (r.state->>'endMs')::bigint>floor(extract(epoch from now())*1000)::bigint
    and exists(select 1 from public.wm_workspaces w where w.id=r.workspace_id and w.enabled)
    and exists(select 1 from public.wm_accounts a join public.wm_memberships m on m.account_id=a.id and m.workspace_id=r.workspace_id and m.enabled where a.id=r.host_id and a.enabled and not a.password_change_required and m.role in ('owner','promoteur','manager'))
    and (exists(select 1 from public.wm_room_entitlements e where e.workspace_id=r.workspace_id and e.enabled and e.plan='premium' and e.valid_until>now())
      or exists(select 1 from public.wm_paid_passes p where p.consumed_room_id=r.id and p.workspace_id=r.workspace_id and p.valid_until>now()))
    and not exists(select 1 from jsonb_array_elements(r.state->'participants') p where p->>'response'='accepted' and p->>'excluded'='false' and (p->>'consent' is distinct from 'true' or not exists(select 1 from public.wm_accounts a join public.wm_memberships m on m.account_id=a.id and m.workspace_id=r.workspace_id and m.enabled where a.id::text=p->>'memberId' and a.enabled) and not public.wm_external_guest_valid(r.id,(p->>'memberId')::uuid))),
  'normal_stop',coalesce((select (e->>'action' in ('record_pause','end') or e->>'action'='record' and (e->>'payload')::jsonb->2='false'::jsonb) and e->>'actor'=r.host_id::text from jsonb_array_elements(r.state->'events') with ordinality as x(e,n) where e->>'action' in ('record','record_pause','consent','respond','exclude','pause','end','cancel','lobby_admit','lobby_reject','external_revoke','external_redeem') order by n desc limit 1),false)
   and not exists(select 1 from jsonb_array_elements(r.state->'participants') q where q->>'response'='accepted' and q->>'excluded'='false' and (q->>'consent' is distinct from 'true' or not exists(select 1 from public.wm_accounts ac join public.wm_memberships m on m.account_id=ac.id and m.workspace_id=r.workspace_id and m.enabled where ac.id::text=q->>'memberId' and ac.enabled) and not public.wm_external_guest_valid(r.id,(q->>'memberId')::uuid)))
 ) from public.wm_rooms r where r.id=p_room
$wm$;
revoke all on function public.wm_recording_policy(uuid) from public,anon,authenticated;
grant execute on function public.wm_recording_policy(uuid) to service_role;

create function public.wm_recording_claim(p_room uuid,p_request uuid)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare policy jsonb; rid uuid:=gen_random_uuid(); x public.wm_recording_runs%rowtype;
begin
 perform 1 from public.wm_rooms where id=p_room for update;
 if not found then return null;end if;
 policy:=public.wm_recording_policy(p_room);
 if policy->>'permitted' is distinct from 'true' or policy->>'request_id' is distinct from p_request::text then return null;end if;
 insert into public.wm_recording_runs(id,room_id,request_id,object_name)
 values(rid,p_room,p_request,rid::text||'.ogg') on conflict do nothing returning * into x;
 if not found then return null;end if;
 return to_jsonb(x);
end $wm$;
revoke all on function public.wm_recording_claim(uuid,uuid) from public,anon,authenticated;
grant execute on function public.wm_recording_claim(uuid,uuid) to service_role;

-- Every change that removes consent or room availability fences recording state
-- immediately in the same transaction. Provider stop is handled by the worker.
create function public.wm_recording_room_guard()
returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare p jsonb;unsafe boolean;
begin
 p:=public.wm_recording_policy(new.id);
 unsafe:=exists(select 1 from jsonb_array_elements(new.state->'participants') q where q->>'excluded'='true' and exists(select 1 from jsonb_array_elements(old.state->'participants') z where z->>'memberId'=q->>'memberId' and z->>'excluded'='false'));
 if p->>'permitted' is distinct from 'true' then
  update public.wm_recording_runs
   set phase='stopping',disposition=case when disposition='discard' or unsafe or p->>'normal_stop' is distinct from 'true' then 'discard' else 'retain' end
   where room_id=new.id and phase in ('starting','active','stopping');
 else
  update public.wm_recording_runs set phase='stopping',disposition='discard'
   where room_id=new.id and phase in ('starting','active','stopping') and request_id::text is distinct from p->>'request_id';
 end if;
 return new;
end $wm$;
revoke all on function public.wm_recording_room_guard() from public,anon,authenticated;
grant execute on function public.wm_recording_room_guard() to service_role;
create trigger wm_recording_guard after update of state on public.wm_rooms for each row execute function public.wm_recording_room_guard();

-- Public projection is limited to an admitted room member, never provider ID or path.
create function public.wm_recording_status(p_hash text,p_room uuid)
returns jsonb language plpgsql security invoker stable set search_path=pg_catalog,public as $wm$
declare r jsonb; x public.wm_recording_runs%rowtype; a record; p jsonb;
begin
 r:=public.wm_room_read(p_hash,p_room);
 if r is null then return null;end if;
 select * into a from public.wm_room_actor_for(p_hash,p_room);
 if not found or not exists(select 1 from jsonb_array_elements(r->'participants') as member_row(participant) where member_row.participant->>'memberId'=a.account_id::text and member_row.participant->>'response'='accepted' and member_row.participant->>'excluded'='false' and (r->>'lobbyRequired' is distinct from 'true' or r->>'hostId'=a.account_id::text or member_row.participant->>'lobbyStatus'='admitted')) then return null;end if;
 select * into x from public.wm_recording_runs where room_id=p_room order by created_at desc limit 1;
 if not found then return jsonb_build_object('phase','off');end if;
 p:=public.wm_recording_policy(p_room);
 return jsonb_build_object('phase',case when x.phase in ('starting','active') and p->>'permitted' is distinct from 'true' then 'stopping' else x.phase end,'started_at',x.started_at,'finished_at',x.finished_at);
end $wm$;
revoke all on function public.wm_recording_status(text,uuid) from public,anon,authenticated;
grant execute on function public.wm_recording_status(text,uuid) to service_role;

-- Source widemeet_n3_recording_archive.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- Host-only recording export candidate; explicit request audit, not delivery proof.

create table public.wm_recording_exports(
 request_id uuid primary key,recording_id uuid not null references public.wm_recording_runs(id),
 account_id uuid not null references public.wm_accounts(id),requested_at timestamptz not null default clock_timestamp()
);
alter table public.wm_recording_exports enable row level security;
revoke all on public.wm_recording_exports from public,anon,authenticated;
grant select,insert on public.wm_recording_exports to service_role;
create function public.wm_recording_archive(p_hash text,p_room uuid,p_action text,p_recording uuid default null,p_request uuid default null)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record;r public.wm_rooms%rowtype;v public.wm_recording_runs%rowtype;role_name text;prior public.wm_recording_exports%rowtype;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required then return null;end if;
 perform 1 from public.wm_accounts where id=s.account_id and enabled and not password_change_required for share;
 if not found then return null;end if;
 perform 1 from public.wm_workspaces where id=s.workspace_id and enabled for share;
 if not found then return null;end if;
 select role into role_name from public.wm_memberships where account_id=s.account_id and workspace_id=s.workspace_id and enabled for share;
 if not found or role_name not in ('owner','promoteur','manager') then return null;end if;
 perform 1 from public.wm_device_sessions where id=s.session_id and revoked_at is null and expires_at>clock_timestamp() for share;
 if not found or not exists(select 1 from public.wm_session_context(p_hash)) then return null;end if;
 select * into r from public.wm_rooms where id=p_room and workspace_id=s.workspace_id and host_id=s.account_id and state->>'status'='ended' and state->>'cancelled' is distinct from 'true' for share;
 if not found then return null;end if;
 if p_action='list' then
  return jsonb_build_object('items',coalesce((select jsonb_agg(jsonb_build_object('recording_id',x.id,'started_at',x.started_at,'finished_at',x.finished_at,'bytes',x.bytes,'sha256',x.content_sha256) order by x.created_at) from public.wm_recording_runs x where x.room_id=p_room and x.phase='complete' and x.disposition='retain' and x.storage_key is not null and x.finished_at>clock_timestamp()-interval '90 days'),'[]'::jsonb));
 end if;
 if p_action<>'read' or p_recording is null or p_request is null then return null;end if;
 select * into v from public.wm_recording_runs where id=p_recording and room_id=p_room and phase='complete' and disposition='retain' and storage_key is not null and finished_at>clock_timestamp()-interval '90 days' for share;
 if not found then return null;end if;
 insert into public.wm_recording_exports(request_id,recording_id,account_id) values(p_request,p_recording,s.account_id) on conflict do nothing;
 select * into prior from public.wm_recording_exports where request_id=p_request;
 if prior.recording_id<>p_recording or prior.account_id<>s.account_id then return null;end if;
 return jsonb_build_object('key',v.storage_key,'bytes',v.bytes,'sha256',v.content_sha256);
end $wm$;
revoke all on function public.wm_recording_archive(text,uuid,text,uuid,uuid) from public,anon,authenticated;
grant execute on function public.wm_recording_archive(text,uuid,text,uuid,uuid) to service_role;

-- Source widemeet_n4_minutes.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- N4 isolated candidate: manual minutes, explicit validation/publication and
-- private archives. Not an AI transcription claim. No hosted migration.

create table public.wm_minutes_eligibility(
 room_id uuid primary key references public.wm_rooms(id),
 premium boolean not null,
 closed_at timestamptz not null,
 retain_until timestamptz not null,
 snapshot jsonb not null
);
create table public.wm_minutes_versions(
 id uuid primary key,
 room_id uuid not null references public.wm_minutes_eligibility(room_id),
 version integer not null check(version>0),
 author_id uuid not null references public.wm_accounts(id),
 body text not null check(length(body) between 1 and 8000),
 created_at timestamptz not null default clock_timestamp(),
 approved_at timestamptz,
 published_at timestamptz,
 revoked_at timestamptz,
 unique(room_id,version),
 check(published_at is null or approved_at is not null)
);
create table public.wm_minutes_recipients(
 version_id uuid not null references public.wm_minutes_versions(id),
 account_id uuid not null references public.wm_accounts(id),
 published_at timestamptz not null default clock_timestamp(),
 read_at timestamptz,
 revoked_at timestamptz,
 primary key(version_id,account_id)
);
create table public.wm_minutes_exports(
 request_id uuid primary key,version_id uuid not null references public.wm_minutes_versions(id),account_id uuid not null references public.wm_accounts(id),requested_at timestamptz not null default clock_timestamp()
);
alter table public.wm_minutes_exports enable row level security;
revoke all on public.wm_minutes_exports from public,anon,authenticated;
grant select,insert on public.wm_minutes_exports to service_role;
alter table public.wm_minutes_eligibility enable row level security;
alter table public.wm_minutes_versions enable row level security;
alter table public.wm_minutes_recipients enable row level security;
revoke all on public.wm_minutes_eligibility,public.wm_minutes_versions,public.wm_minutes_recipients from public,anon,authenticated;
grant select,insert,update on public.wm_minutes_eligibility,public.wm_minutes_versions,public.wm_minutes_recipients to service_role;
-- Snapshot at actual closure: entitlement checked then, archive access remains
-- independent of current subscription. 90 days is a test-only retention ceiling.
create function public.wm_minutes_on_close()
returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare eligible boolean; snap jsonb;
begin
 if new.state->>'status' is distinct from 'ended' or old.state->>'status'='ended' or old.state->>'status' not in ('open','paused') then return new;end if;
 eligible:=exists(select 1 from public.wm_room_entitlements e where e.workspace_id=new.workspace_id and e.enabled and e.plan='premium' and e.valid_until>clock_timestamp())
 or exists(select 1 from public.wm_paid_passes p where p.consumed_room_id=new.id and p.valid_until>clock_timestamp());
 -- Expiry is a normal end of the purchased meeting, not a retroactive loss of
 -- minutes. Only a trusted recorded start and deadline, not revocation, qualify.
 if new.state->>'closeReason'='deadline' and old.state->>'startPlan'='premium' and (old.state->>'startEntitlementEndMs')::bigint>=(old.state->>'endMs')::bigint and exists(select 1 from public.wm_workspaces w where w.id=new.workspace_id and w.enabled) and (exists(select 1 from public.wm_room_entitlements e where e.workspace_id=new.workspace_id and e.enabled and e.plan='premium' and e.valid_until>=to_timestamp((old.state->>'endMs')::double precision/1000)) or exists(select 1 from public.wm_paid_passes p where p.consumed_room_id=new.id and p.valid_until>=to_timestamp((old.state->>'endMs')::double precision/1000))) then eligible:=true;end if;
 snap:=jsonb_build_object('title',new.state->>'title','description',new.state->>'description','scheduled_ms',new.state->'scheduledMs','started_ms',new.state->'startedMs','closed_ms',floor(extract(epoch from clock_timestamp())*1000)::bigint,
 'participants',(select coalesce(jsonb_agg(jsonb_build_object('member_id',p->>'memberId','response',p->>'response','excluded',p->'excluded','attendance','unknown')),'[]') from jsonb_array_elements(new.state->'participants') p));
 insert into public.wm_minutes_eligibility(room_id,premium,closed_at,retain_until,snapshot)
 values(new.id,eligible,clock_timestamp(),clock_timestamp()+interval '90 days',snap) on conflict do nothing;
 return new;
end $wm$;
revoke all on function public.wm_minutes_on_close() from public,anon,authenticated;
grant execute on function public.wm_minutes_on_close() to service_role;
create trigger wm_minutes_close after update of state on public.wm_rooms for each row execute function public.wm_minutes_on_close();

create function public.wm_minutes_action(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record; a_role text; r public.wm_rooms%rowtype; e public.wm_minutes_eligibility%rowtype; v public.wm_minutes_versions%rowtype; rid uuid; vid uuid; latest integer; selected uuid[]; member uuid; host boolean; txt text; result jsonb; export_id uuid; prior public.wm_minutes_exports%rowtype;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required or jsonb_typeof(p_data) is distinct from 'object' then return null;end if;
 -- Serialize against account/session revocation and role changes.
 perform 1 from public.wm_accounts where id=s.account_id and enabled and not password_change_required for share;
 if not found then return null;end if;
 perform 1 from public.wm_workspaces where id=s.workspace_id and enabled for share;
 if not found then return null;end if;
 select role into a_role from public.wm_memberships where account_id=s.account_id and workspace_id=s.workspace_id and enabled for share;
 if not found then return null;end if;
 perform 1 from public.wm_device_sessions where id=s.session_id and revoked_at is null and expires_at>clock_timestamp() for share;
 if not found or not exists(select 1 from public.wm_session_context(p_hash)) then return null;end if;
 if p_action='list' then
  if p_data<>'{}'::jsonb then return null;end if;
  return jsonb_build_object('items',coalesce((select jsonb_agg(to_jsonb(q)) from (
   select rr.id as room_id,ee.snapshot->>'title' as title,ee.closed_at,ee.premium,ee.retain_until,
    (rr.host_id=s.account_id and a_role in ('owner','promoteur','manager')) as can_manage,
    vv.id as version_id,vv.version,vv.published_at,
    coalesce(pr.read_at is null and pr.account_id is not null,false) as unread
   from public.wm_minutes_eligibility ee join public.wm_rooms rr on rr.id=ee.room_id
   left join lateral (select x.* from public.wm_minutes_versions x where x.room_id=rr.id and x.revoked_at is null and
     (rr.host_id=s.account_id and a_role in ('owner','promoteur','manager') or (x.published_at is not null and exists(select 1 from public.wm_minutes_recipients y where y.version_id=x.id and y.account_id=s.account_id and y.revoked_at is null))) order by x.version desc limit 1) vv on true
   left join public.wm_minutes_recipients pr on pr.version_id=vv.id and pr.account_id=s.account_id and pr.revoked_at is null
   where rr.workspace_id=s.workspace_id and ee.retain_until>clock_timestamp() and (rr.host_id=s.account_id and a_role in ('owner','promoteur','manager') or pr.account_id is not null)
   order by ee.closed_at desc limit 100) q),'[]'::jsonb));
 end if;
 begin rid:=(p_data->>'room_id')::uuid;vid:=(p_data->>'version_id')::uuid;exception when invalid_text_representation then return null;end;
 select * into r from public.wm_rooms where id=rid and workspace_id=s.workspace_id for update;
 if not found then return null;end if;
 select * into e from public.wm_minutes_eligibility where room_id=rid and retain_until>clock_timestamp();
 if not found then return null;end if;
 host:=r.host_id=s.account_id and a_role in ('owner','promoteur','manager');
 if p_action='prepare' then
  if not host then return null;end if;
  select coalesce(max(version),0) into latest from public.wm_minutes_versions where room_id=rid;
  return jsonb_build_object('room_id',rid,'latest_version',latest,'premium',e.premium,'snapshot',e.snapshot,'recipients',coalesce((select jsonb_agg(jsonb_build_object('member_id',m.account_id,'display_name',ac.display_name) order by ac.display_name) from public.wm_memberships m join public.wm_accounts ac on ac.id=m.account_id and ac.enabled where m.workspace_id=r.workspace_id and m.enabled and exists(select 1 from jsonb_array_elements(r.state->'participants') p where p->>'memberId'=m.account_id::text and p->>'response'='accepted' and p->>'excluded'='false' and (r.state->>'lobbyRequired' is distinct from 'true' or p->>'memberId'=r.host_id::text or p->>'lobbyStatus'='admitted'))),'[]'::jsonb));
 end if;
 if p_action in ('read','export') then
  select * into v from public.wm_minutes_versions where id=vid and room_id=rid and revoked_at is null;
  if not found then return null;end if;
  if not host then
   if v.published_at is null or not exists(select 1 from public.wm_minutes_recipients where version_id=vid and account_id=s.account_id and revoked_at is null) then return null;end if;
   update public.wm_minutes_recipients set read_at=coalesce(read_at,clock_timestamp()) where version_id=vid and account_id=s.account_id and revoked_at is null;
  end if;
  if p_action='export' then
   if v.published_at is null or v.approved_at is null then return null;end if;
   begin export_id:=(p_data->>'request_id')::uuid;exception when invalid_text_representation then return null;end;
   if export_id is null then return null;end if;
   insert into public.wm_minutes_exports(request_id,version_id,account_id) values(export_id,v.id,s.account_id) on conflict do nothing;
   select * into prior from public.wm_minutes_exports where request_id=export_id;
   if prior.version_id<>v.id or prior.account_id<>s.account_id then return null;end if;
   return jsonb_build_object('room_id',rid,'version_id',v.id,'version',v.version,'body',v.body,'approved_at',v.approved_at,'published_at',v.published_at,'snapshot',e.snapshot-'participants','recipient_name',(select display_name from public.wm_accounts where id=s.account_id),'verification_id',v.id,'origin','human_draft','pdf_locale',(select pdf_language from public.wm_accounts where id=s.account_id));
  end if;
  return jsonb_build_object('room_id',rid,'version_id',v.id,'version',v.version,'body',v.body,'approved_at',v.approved_at,'published_at',v.published_at,'snapshot',case when host then e.snapshot else e.snapshot-'participants' end,'can_manage',host,'origin','human_draft','publication_recipients',case when host then coalesce((select jsonb_agg(jsonb_build_object('member_id',mr.account_id,'display_name',ma.display_name)) from public.wm_minutes_recipients mr join public.wm_accounts ma on ma.id=mr.account_id and ma.enabled join public.wm_memberships mm on mm.account_id=mr.account_id and mm.workspace_id=r.workspace_id and mm.enabled where mr.version_id=v.id and mr.revoked_at is null),'[]'::jsonb) else '[]'::jsonb end);
 end if;
 if not host or not e.premium then return null;end if;
 if p_action='draft' then
  txt:=btrim(p_data->>'body');
  if vid is null or txt is null or length(txt) not between 1 and 8000 then return null;end if;
  select * into v from public.wm_minutes_versions where id=vid;
  if found then
   if v.room_id<>rid or v.body<>txt or v.author_id<>s.account_id then return null;end if;
   return jsonb_build_object('version_id',v.id,'version',v.version);
  end if;
  select coalesce(max(version),0) into latest from public.wm_minutes_versions where room_id=rid;
  if p_data->>'expected_version' is distinct from latest::text or latest>=100 then return null;end if;
  insert into public.wm_minutes_versions(id,room_id,version,author_id,body) values(vid,rid,latest+1,s.account_id,txt);
  return jsonb_build_object('version_id',vid,'version',latest+1);
 end if;
 select * into v from public.wm_minutes_versions where id=vid and room_id=rid and revoked_at is null for update;
 if not found then return null;end if;
 if p_action='approve' then
  if exists(select 1 from public.wm_minutes_versions where room_id=rid and version>v.version) then return null;end if;
  update public.wm_minutes_versions set approved_at=coalesce(approved_at,clock_timestamp()) where id=vid;
  return jsonb_build_object('approved',true);
 elsif p_action='publish' then
  if v.approved_at is null or exists(select 1 from public.wm_minutes_versions where room_id=rid and version>v.version) or jsonb_typeof(p_data->'recipients') is distinct from 'array' or jsonb_array_length(p_data->'recipients') not between 1 and 100 then return null;end if;
  begin select array_agg(distinct x::uuid order by x::uuid) into selected from jsonb_array_elements_text(p_data->'recipients') x;exception when invalid_text_representation then return null;end;
  if cardinality(selected)<>jsonb_array_length(p_data->'recipients') then return null;end if;
  foreach member in array selected loop
   if not exists(select 1 from public.wm_memberships m join public.wm_accounts a on a.id=m.account_id and a.enabled where m.workspace_id=r.workspace_id and m.account_id=member and m.enabled) or not exists(select 1 from jsonb_array_elements(r.state->'participants') p where p->>'memberId'=member::text and p->>'response'='accepted' and p->>'excluded'='false' and (r.state->>'lobbyRequired' is distinct from 'true' or p->>'memberId'=r.host_id::text or p->>'lobbyStatus'='admitted')) then return null;end if;
  end loop;
  if v.published_at is not null then
   if selected is distinct from (select array_agg(account_id order by account_id) from public.wm_minutes_recipients where version_id=vid and revoked_at is null) then return null;end if;
   return jsonb_build_object('published',true);
  end if;
  update public.wm_minutes_recipients set revoked_at=coalesce(revoked_at,clock_timestamp()) where version_id in(select id from public.wm_minutes_versions where room_id=rid and version<v.version);
  update public.wm_minutes_versions set revoked_at=coalesce(revoked_at,clock_timestamp()) where room_id=rid and version<v.version and published_at is not null;
  insert into public.wm_minutes_recipients(version_id,account_id) select vid,x from unnest(selected) x;
  update public.wm_minutes_versions set published_at=clock_timestamp() where id=vid;
  return jsonb_build_object('published',true);
 elsif p_action='revoke' then
  update public.wm_minutes_versions set revoked_at=clock_timestamp() where id=vid;
  update public.wm_minutes_recipients set revoked_at=coalesce(revoked_at,clock_timestamp()) where version_id=vid;
  return jsonb_build_object('revoked',true);
 end if;
 return null;
end $wm$;
revoke all on function public.wm_minutes_action(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_minutes_action(text,text,jsonb) to service_role;

-- Source widemeet_n4_tasks.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- Isolated N4 task workflow: explicit human assignment, no inferred decisions.

create table public.wm_tasks(
 id uuid primary key, room_id uuid not null references public.wm_minutes_eligibility(room_id),
 version_id uuid not null references public.wm_minutes_versions(id),
 assignee_id uuid not null references public.wm_accounts(id), created_by uuid not null references public.wm_accounts(id),
 title text not null check(length(title) between 1 and 200),
 due_at timestamptz not null, state text not null default 'assigned' check(state in ('assigned','submitted','done','cancelled')),
 evidence text check(evidence is null or length(evidence) between 1 and 2000),
 revision integer not null default 1 check(revision>0), created_at timestamptz not null default clock_timestamp(),
 changed_at timestamptz not null default clock_timestamp()
);
create index wm_tasks_assignee on public.wm_tasks(assignee_id,due_at);
alter table public.wm_tasks enable row level security;
revoke all on public.wm_tasks from public,anon,authenticated;
grant select,insert,update on public.wm_tasks to service_role;
create function public.wm_task_action(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record; role_name text; t public.wm_tasks%rowtype; r public.wm_rooms%rowtype; v public.wm_minutes_versions%rowtype; tid uuid; rid uuid; vid uuid; assignee uuid; deadline timestamptz; title_text text; evidence_text text; host boolean;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required or jsonb_typeof(p_data) is distinct from 'object' then return null;end if;
 perform 1 from public.wm_accounts where id=s.account_id and enabled and not password_change_required for share;
 if not found then return null;end if;
 perform 1 from public.wm_workspaces where id=s.workspace_id and enabled for share;
 if not found then return null;end if;
 select role into role_name from public.wm_memberships where account_id=s.account_id and workspace_id=s.workspace_id and enabled for share;
 if not found then return null;end if;
 perform 1 from public.wm_device_sessions where id=s.session_id and revoked_at is null and expires_at>clock_timestamp() for share;
 if not found or not exists(select 1 from public.wm_session_context(p_hash)) then return null;end if;
 if p_action='list' then
  return jsonb_build_object('items',coalesce((select jsonb_agg(to_jsonb(q)) from (
   select k.id,k.room_id,k.version_id,k.title,k.due_at,k.state,k.evidence,k.revision,k.assignee_id,ac.display_name as assignee_name,rr.state->>'title' as meeting_title,
   rr.host_id=s.account_id and role_name in ('owner','promoteur','manager') as can_manage
   from public.wm_tasks k join public.wm_rooms rr on rr.id=k.room_id join public.wm_minutes_eligibility e on e.room_id=rr.id
   join public.wm_minutes_versions mv on mv.id=k.version_id and mv.revoked_at is null
   join public.wm_accounts ac on ac.id=k.assignee_id
   where rr.workspace_id=s.workspace_id and e.retain_until>clock_timestamp()
   and (rr.host_id=s.account_id and role_name in ('owner','promoteur','manager') or k.assignee_id=s.account_id and exists(select 1 from public.wm_minutes_recipients m where m.version_id=k.version_id and m.account_id=s.account_id and m.revoked_at is null))
   order by k.due_at,k.id limit 100) q),'[]'::jsonb));
 end if;
 begin tid:=(p_data->>'id')::uuid;rid:=(p_data->>'room_id')::uuid;vid:=(p_data->>'version_id')::uuid;assignee:=(p_data->>'assignee_id')::uuid;deadline:=(p_data->>'due_at')::timestamptz;exception when invalid_text_representation or invalid_datetime_format or datetime_field_overflow then return null;end;
 if tid is null then return null;end if;
 if p_action<>'create' then
  select * into t from public.wm_tasks where id=tid;
  if not found then return null;end if;
  rid:=t.room_id;vid:=t.version_id;
 end if;
 select * into r from public.wm_rooms where id=rid and workspace_id=s.workspace_id for update;
 if not found then return null;end if;
 if not exists(select 1 from public.wm_minutes_eligibility e where e.room_id=rid and e.premium and e.retain_until>clock_timestamp()) then return null;end if;
 select * into v from public.wm_minutes_versions where id=vid and room_id=rid and published_at is not null and revoked_at is null;
 if not found then return null;end if;
 host:=r.host_id=s.account_id and role_name in ('owner','promoteur','manager');
 if p_action='create' then
  title_text:=btrim(p_data->>'title');
  if not host or title_text is null or length(title_text) not between 1 and 200 or deadline is null or deadline<=clock_timestamp() or deadline>clock_timestamp()+interval '90 days' or assignee is null then return null;end if;
  if not exists(select 1 from public.wm_minutes_recipients m join public.wm_memberships mb on mb.account_id=m.account_id and mb.workspace_id=r.workspace_id and mb.enabled join public.wm_accounts ac on ac.id=m.account_id and ac.enabled where m.version_id=vid and m.account_id=assignee and m.revoked_at is null) then return null;end if;
  select * into t from public.wm_tasks where id=tid;
  if found then
   if t.room_id=rid and t.version_id=vid and t.assignee_id=assignee and t.title=title_text and t.due_at=deadline and t.created_by=s.account_id then return jsonb_build_object('id',tid,'revision',t.revision);end if;
   return null;
  end if;
  if (select count(*) from public.wm_tasks where room_id=rid)>=100 then return null;end if;
  insert into public.wm_tasks(id,room_id,version_id,assignee_id,created_by,title,due_at) values(tid,rid,vid,assignee,s.account_id,title_text,deadline);
  return jsonb_build_object('id',tid,'revision',1);
 end if;
 select * into t from public.wm_tasks where id=tid and room_id=rid for update;
 if not found or p_data->>'expected_revision' is distinct from t.revision::text then return null;end if;
 if p_action='submit' then
  evidence_text:=btrim(p_data->>'evidence');
  if t.assignee_id<>s.account_id or t.state<>'assigned' or evidence_text is null or length(evidence_text) not between 1 and 2000 or not exists(select 1 from public.wm_minutes_recipients where version_id=vid and account_id=s.account_id and revoked_at is null) then return null;end if;
  update public.wm_tasks set state='submitted',evidence=evidence_text,revision=revision+1,changed_at=clock_timestamp() where id=tid;
 elsif p_action='approve' and host and t.state='submitted' then
  update public.wm_tasks set state='done',revision=revision+1,changed_at=clock_timestamp() where id=tid;
 elsif p_action='return' and host and t.state='submitted' then
  update public.wm_tasks set state='assigned',revision=revision+1,changed_at=clock_timestamp() where id=tid;
 elsif p_action='cancel' and host and t.state in ('assigned','submitted') then
  update public.wm_tasks set state='cancelled',revision=revision+1,changed_at=clock_timestamp() where id=tid;
 else return null;end if;
 return jsonb_build_object('id',tid,'revision',t.revision+1);
end $wm$;
revoke all on function public.wm_task_action(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_task_action(text,text,jsonb) to service_role;

-- Source widemeet_n2_series.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- Atomic enterprise series; every occurrence independently remains under normal room policy.

create table public.wm_room_series(
 id uuid primary key,workspace_id uuid not null references public.wm_workspaces(id),
 host_id uuid not null references public.wm_accounts(id),states jsonb not null,
 created_at timestamptz not null default clock_timestamp(),cancelled_at timestamptz
);
alter table public.wm_room_series enable row level security;
revoke all on public.wm_room_series from public,anon,authenticated;
grant select,insert,update on public.wm_room_series to service_role;
create function public.wm_series_create(p_hash text,p_series uuid,p_states jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a record;old public.wm_room_series%rowtype;item jsonb;
begin
 select * into a from public.wm_lock_room_actor_for(p_hash,null);
 if not found or a.role not in ('promoteur','manager') or not exists(select 1 from public.wm_workspaces where id=a.workspace_id and kind='enterprise') then return null;end if;
 if p_series is null or jsonb_typeof(p_states) is distinct from 'array' or jsonb_array_length(p_states) not between 2 and 12 then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('wm-room-quota:'||a.workspace_id::text,0));
 select * into old from public.wm_room_series where id=p_series;
 if found then
  if old.workspace_id=a.workspace_id and old.host_id=a.account_id and old.states=p_states and old.cancelled_at is null then return jsonb_build_object('series_id',p_series,'count',jsonb_array_length(p_states));end if;
  return null;
 end if;
 -- PL/pgSQL exception block rolls back every insert if any occurrence fails.
 begin
  for item in select value from jsonb_array_elements(p_states) loop
   if item->>'seriesId' is distinct from p_series::text or item->>'status' is distinct from 'scheduled' or (item->>'scheduledMs')::bigint<floor(extract(epoch from clock_timestamp()-interval '5 seconds')*1000)::bigint or (item->>'scheduledMs')::bigint+(item->>'durationMinutes')::bigint*60000>a.entitlement_end_ms or not public.wm_room_create(p_hash,item) then raise exception 'series occurrence denied' using errcode='P0001';end if;
  end loop;
  insert into public.wm_room_series(id,workspace_id,host_id,states) values(p_series,a.workspace_id,a.account_id,p_states);
 exception when raise_exception or unique_violation or check_violation or foreign_key_violation then return null;
 end;
 return jsonb_build_object('series_id',p_series,'count',jsonb_array_length(p_states));
end $wm$;
revoke all on function public.wm_series_create(text,uuid,jsonb) from public,anon,authenticated;
grant execute on function public.wm_series_create(text,uuid,jsonb) to service_role;
create function public.wm_series_cancel(p_hash text,p_series uuid)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a record;s public.wm_room_series%rowtype;total integer;
begin
 select * into a from public.wm_lock_room_actor_for(p_hash,null);
 if not found or a.role not in ('promoteur','manager') then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('wm-room-quota:'||a.workspace_id::text,0));
 select * into s from public.wm_room_series where id=p_series and workspace_id=a.workspace_id and host_id=a.account_id for update;
 if not found then return null;end if;
 update public.wm_rooms set revision=revision+1,state=state||jsonb_build_object('revision',revision+1,'status','ended','cancelled',true,'recording','off') where workspace_id=a.workspace_id and host_id=a.account_id and state->>'seriesId'=p_series::text and state->>'status'='scheduled';
 get diagnostics total=row_count;
 update public.wm_room_series set cancelled_at=coalesce(cancelled_at,clock_timestamp()) where id=p_series;
 return jsonb_build_object('series_id',p_series,'cancelled',total);
end $wm$;
revoke all on function public.wm_series_cancel(text,uuid) from public,anon,authenticated;
grant execute on function public.wm_series_cancel(text,uuid) to service_role;

-- Source widemeet_n4_presence.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- Isolated candidate: trusted SFU observations, not continuous attendance proof.

create table public.wm_presence_samples(
 id uuid primary key,room_id uuid not null references public.wm_rooms(id),
 observed_at timestamptz not null default clock_timestamp(),observed uuid[] not null,
 check(cardinality(observed)<=100)
);
create index wm_presence_room_time on public.wm_presence_samples(room_id,observed_at);
alter table public.wm_presence_samples enable row level security;
revoke all on public.wm_presence_samples from public,anon,authenticated;
grant select,insert on public.wm_presence_samples to service_role;
create function public.wm_presence_record(p_room uuid,p_sample uuid,p_accounts uuid[])
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare r public.wm_rooms%rowtype;members uuid[];t timestamptz:=clock_timestamp();
begin
 if p_sample is null or p_accounts is null or cardinality(p_accounts)>100 then return false;end if;
 select * into r from public.wm_rooms where id=p_room for update;
 if not found or r.state->>'status'<>'open' or (r.state->>'endMs')::bigint<=floor(extract(epoch from t)*1000)::bigint then return false;end if;
 if exists(select 1 from public.wm_presence_samples where room_id=p_room and observed_at>t-interval '500 milliseconds') then return false;end if;
 select coalesce(array_agg(distinct a.id order by a.id),'{}'::uuid[]) into members
 from public.wm_accounts a where a.enabled and not a.password_change_required and a.id=any(p_accounts) and (exists(select 1 from public.wm_memberships m where m.workspace_id=r.workspace_id and m.account_id=a.id and m.enabled) or public.wm_external_guest_valid(r.id,a.id))
 and exists(select 1 from jsonb_array_elements(r.state->'participants') p where p->>'memberId'=a.id::text and p->>'response'='accepted' and p->>'excluded'='false'
 and (r.state->>'lobbyRequired' is distinct from 'true' or a.id=r.host_id or p->>'lobbyStatus'='admitted'));
 insert into public.wm_presence_samples(id,room_id,observed_at,observed) values(p_sample,p_room,t,members) on conflict do nothing;
 return found;
end $wm$;
revoke all on function public.wm_presence_record(uuid,uuid,uuid[]) from public,anon,authenticated;
grant execute on function public.wm_presence_record(uuid,uuid,uuid[]) to service_role;
create function public.wm_presence_report(p_hash text,p_room uuid)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record;r public.wm_rooms%rowtype;role_name text;host boolean;report jsonb;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required then return null;end if;
 select role into role_name from public.wm_memberships where account_id=s.account_id and workspace_id=s.workspace_id and enabled;
 if not found then return null;end if;
 select * into r from public.wm_rooms where id=p_room and workspace_id=s.workspace_id and state->>'status'='ended';
 if not found or not exists(select 1 from public.wm_minutes_eligibility e where e.room_id=p_room and e.retain_until>clock_timestamp()) then return null;end if;
 host:=r.host_id=s.account_id and role_name in ('owner','promoteur','manager');
 if not host and not exists(select 1 from jsonb_array_elements(r.state->'participants') p where p->>'memberId'=s.account_id::text and p->>'response'='accepted' and p->>'excluded'='false' and (r.state->>'lobbyRequired' is distinct from 'true' or p->>'lobbyStatus'='admitted')) then return null;end if;
 with samples as(
  select observed_at,observed,lead(observed_at) over(order by observed_at,id) as next_at,lead(observed) over(order by observed_at,id) as next_members from public.wm_presence_samples where room_id=p_room
 ), intervals as(
  select *,floor(extract(epoch from(next_at-observed_at))*1000)::bigint as gap_ms from samples
 ), members as(
  select (p->>'memberId')::uuid as mid,p->>'response' as response,(p->>'excluded')::boolean as excluded from jsonb_array_elements(r.state->'participants') p where host or p->>'memberId'=s.account_id::text
 ), report_rows as(
  select m.mid as member_id,a.display_name,m.response,m.excluded,
   (select count(*) from samples x where m.mid=any(x.observed)) as samples_seen,
   (select min(observed_at) from samples x where m.mid=any(x.observed)) as first_seen,
   (select max(observed_at) from samples x where m.mid=any(x.observed)) as last_seen,
   coalesce((select sum(gap_ms) from intervals x where x.gap_ms between 1 and 10000 and m.mid=any(x.observed) and m.mid=any(x.next_members)),0)::bigint as estimated_ms
  from members m join public.wm_accounts a on a.id=m.mid
 )
 select jsonb_build_object('room_id',p_room,'basis','sfu_samples_not_continuous_presence','samples',(select count(*) from samples),
 'coverage_ms',coalesce((select sum(gap_ms) from intervals where gap_ms between 1 and 10000),0),
 'rows',coalesce((select jsonb_agg(to_jsonb(q)||jsonb_build_object('attendance',case when q.samples_seen>0 then 'observed' else 'unknown' end) order by q.display_name,q.member_id) from report_rows q),'[]'::jsonb))
 into report;return report;
end $wm$;
revoke all on function public.wm_presence_report(text,uuid) from public,anon,authenticated;
grant execute on function public.wm_presence_report(text,uuid) to service_role;

-- Source widemeet_n2_expiry.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- Service-only idempotent deadline closure; no client can supply a clock.

create function public.wm_close_due_rooms(p_limit integer default 100)
returns table(room_id uuid) language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare item public.wm_rooms%rowtype;cutoff bigint:=floor(extract(epoch from clock_timestamp())*1000)::bigint;
begin
 if p_limit is null or p_limit not between 1 and 100 then return;end if;
 for item in select r.* from public.wm_rooms r where r.state->>'status' in ('open','paused') and (r.state->>'endMs')::bigint<=cutoff order by (r.state->>'endMs')::bigint,r.id limit p_limit for update skip locked loop
  update public.wm_rooms set revision=item.revision+1,state=item.state||jsonb_build_object('revision',item.revision+1,'status','ended','recording','off','closedMs',(item.state->>'endMs')::bigint,'closeReason','deadline') where id=item.id and revision=item.revision;
  if found then room_id:=item.id;return next;end if;
 end loop;
end $wm$;
revoke all on function public.wm_close_due_rooms(integer) from public,anon,authenticated;
grant execute on function public.wm_close_due_rooms(integer) to service_role;

-- Source widemeet_n4_notifications.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- Authorized, derived in-app inbox. No external push or delivery claim.

create table public.wm_notice_reads(
 workspace_id uuid not null references public.wm_workspaces(id),
 account_id uuid not null references public.wm_accounts(id),
 notice_key text not null check(length(notice_key) between 1 and 180),
 read_at timestamptz not null default clock_timestamp(),
 primary key(workspace_id,account_id,notice_key)
);
alter table public.wm_notice_reads enable row level security;
revoke all on public.wm_notice_reads from public,anon,authenticated;
grant select,insert on public.wm_notice_reads to service_role;
create function public.wm_notices(p_hash text,p_read text default null)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record; role_name text; items jsonb; t timestamptz:=clock_timestamp();
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required then return null;end if;
 select role into role_name from public.wm_memberships where account_id=s.account_id and workspace_id=s.workspace_id and enabled;
 if not found then return null;end if;
 with notices as(
  select 'invite:'||r.id||':'||(r.state->>'scheduledMs') as k,'invitation' as kind,r.id as ref,r.state->>'title' as title,to_timestamp((r.state->>'scheduledMs')::double precision/1000) as due
  from public.wm_rooms r where r.workspace_id=s.workspace_id and r.state->>'status'='scheduled' and r.host_id<>s.account_id and exists(select 1 from public.wm_room_actor_for(p_hash,r.id))
   and exists(select 1 from jsonb_array_elements(r.state->'participants') p where p->>'memberId'=s.account_id::text and p->>'response' in ('pending','maybe') and p->>'excluded'='false')
  union all
  select 'reminder:'||r.id||':'||(r.state->>'scheduledMs'),'meeting_reminder',r.id,r.state->>'title',to_timestamp((r.state->>'scheduledMs')::double precision/1000)
  from public.wm_rooms r where r.workspace_id=s.workspace_id and r.state->>'status'='scheduled' and to_timestamp((r.state->>'scheduledMs')::double precision/1000) between t and t+interval '24 hours' and exists(select 1 from public.wm_room_actor_for(p_hash,r.id))
   and exists(select 1 from jsonb_array_elements(r.state->'participants') p where p->>'memberId'=s.account_id::text and p->>'response'='accepted' and p->>'excluded'='false')
  union all
  select 'minutes:'||v.id,'minutes_published',r.id,r.state->>'title',v.published_at
  from public.wm_minutes_recipients x join public.wm_minutes_versions v on v.id=x.version_id and v.revoked_at is null and v.published_at is not null join public.wm_minutes_eligibility e on e.room_id=v.room_id and e.retain_until>t join public.wm_rooms r on r.id=v.room_id
  where x.account_id=s.account_id and x.revoked_at is null and r.workspace_id=s.workspace_id
  union all
  select 'task:'||k.id||':'||k.revision,case when k.state='done' then 'task_done' when k.state='submitted' then 'task_review' when k.due_at<t then 'task_overdue' else 'task_assigned' end,k.id,k.title,k.due_at
  from public.wm_tasks k join public.wm_rooms r on r.id=k.room_id and r.workspace_id=s.workspace_id join public.wm_minutes_eligibility e on e.room_id=k.room_id and e.retain_until>t join public.wm_minutes_versions v on v.id=k.version_id and v.revoked_at is null
  where k.state<>'cancelled' and ((k.assignee_id=s.account_id and exists(select 1 from public.wm_minutes_recipients x where x.version_id=k.version_id and x.account_id=s.account_id and x.revoked_at is null)) or (r.host_id=s.account_id and role_name in ('owner','promoteur','manager') and k.state='submitted'))
  union all
  select 'subscription:'||e.workspace_id||':'||extract(epoch from e.valid_until)::bigint,'subscription_expiring',e.workspace_id,null,e.valid_until
  from public.wm_room_entitlements e where e.workspace_id=s.workspace_id and e.enabled and role_name='promoteur' and e.valid_until between t and t+interval '72 hours'
 ), visible as (
  select n.k,n.kind,n.ref,n.title,n.due,r.read_at from notices n left join public.wm_notice_reads r on r.workspace_id=s.workspace_id and r.account_id=s.account_id and r.notice_key=n.k
  where n.k is not null and n.due is not null order by (r.read_at is not null),n.due,n.k limit 100
 )
 select coalesce(jsonb_agg(to_jsonb(v)),'[]'::jsonb) into items from visible v;
 if p_read is not null then
  if length(p_read)>180 or not exists(select 1 from jsonb_array_elements(items) x where x->>'k'=p_read) then return null;end if;
  insert into public.wm_notice_reads(workspace_id,account_id,notice_key) values(s.workspace_id,s.account_id,p_read) on conflict do nothing;
  return jsonb_build_object('read',true);
 end if;
 return jsonb_build_object('items',items);
end $wm$;
revoke all on function public.wm_notices(text,text) from public,anon,authenticated;
grant execute on function public.wm_notices(text,text) to service_role;

-- B2.9: adapted from the NAXA SERVICES per-installation notification ledger.
-- No account identifiers, provider secrets, content or read receipts are accepted from the client.
create table public.wm_push_devices(
 session_id uuid primary key references public.wm_device_sessions(id),
 account_id uuid not null references public.wm_accounts(id),workspace_id uuid not null references public.wm_workspaces(id),
 installation_id uuid not null,platform text not null check(platform in ('android','web')),
 fingerprint text not null check(length(fingerprint)=64 and translate(fingerprint,'0123456789abcdef','')=''),
 ciphertext text not null check(length(ciphertext) between 24 and 6000),iv text not null check(length(iv)=16),
 registered_at timestamptz not null default clock_timestamp(),revoked_at timestamptz
);
create unique index wm_push_device_active_token on public.wm_push_devices(fingerprint) where revoked_at is null;
create unique index wm_push_device_active_installation on public.wm_push_devices(installation_id) where revoked_at is null;
create table public.wm_push_deliveries(
 id uuid primary key default gen_random_uuid(),account_id uuid not null,workspace_id uuid not null,installation_id uuid not null,
 notice_key text not null check(length(notice_key) between 1 and 180),session_id uuid not null references public.wm_push_devices(session_id),
 status text not null check(status in ('claimed','accepted','rejected','uncertain','cancelled')),
 claim_token uuid not null default gen_random_uuid(),claimed_at timestamptz not null default clock_timestamp(),finished_at timestamptz,
 provider_reference text,error_code text,
 unique(account_id,workspace_id,installation_id,notice_key)
);
alter table public.wm_push_devices enable row level security;
alter table public.wm_push_deliveries enable row level security;
revoke all on public.wm_push_devices,public.wm_push_deliveries from public,anon,authenticated;
grant select,insert,update on public.wm_push_devices,public.wm_push_deliveries to service_role;
create function public.wm_push_device_action(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a record; existing public.wm_push_devices%rowtype;
begin
 perform pg_advisory_xact_lock(hashtextextended('wm-identity-action-v1',0));
 select * into a from public.wm_session_context(p_hash) where not password_change_required;
 if not found then return null;end if;
 if p_action='status' then return jsonb_build_object('enabled',exists(select 1 from public.wm_push_devices d where d.session_id=a.session_id and d.revoked_at is null));end if;
 if p_action='revoke' then update public.wm_push_devices set revoked_at=coalesce(revoked_at,clock_timestamp()) where session_id=a.session_id;return jsonb_build_object('revoked',true);end if;
 if p_action<>'register' or coalesce(p_data->>'platform','') not in ('android','web') then return null;end if;
 select * into existing from public.wm_push_devices where fingerprint=p_data->>'fingerprint' and revoked_at is null;
 if found and existing.installation_id<>a.installation_id then return null;end if;
 update public.wm_push_devices set revoked_at=coalesce(revoked_at,clock_timestamp()) where installation_id=a.installation_id and session_id<>a.session_id and revoked_at is null;
 insert into public.wm_push_devices(session_id,account_id,workspace_id,installation_id,platform,fingerprint,ciphertext,iv)
 values(a.session_id,a.account_id,a.workspace_id,a.installation_id,p_data->>'platform',p_data->>'fingerprint',p_data->>'ciphertext',p_data->>'iv')
 on conflict(session_id) do update set platform=excluded.platform,fingerprint=excluded.fingerprint,ciphertext=excluded.ciphertext,iv=excluded.iv,revoked_at=null,registered_at=clock_timestamp();
 return jsonb_build_object('enabled',true);
exception when unique_violation or check_violation or not_null_violation then return null;
end $wm$;
-- A push belongs to the current authorized session and current unread notice.
-- No implicit access after logout, removal, workspace switch or expiration.
create function public.wm_push_claim(p_limit integer default 25)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare d record;n jsonb;row_id uuid;claim uuid;outcome jsonb:='[]'::jsonb;
begin
 if p_limit is null or p_limit not between 1 and 100 then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('wm-push-claim-v1',0));
 update public.wm_push_deliveries set status='uncertain',finished_at=clock_timestamp(),error_code='CLAIM_EXPIRED' where status='claimed' and claimed_at<clock_timestamp()-interval '5 minutes';
 for d in select t.*,s.token_hash from public.wm_push_devices t join public.wm_device_sessions s on s.id=t.session_id
 where t.revoked_at is null and s.revoked_at is null and s.expires_at>clock_timestamp()
 and exists(select 1 from public.wm_session_context(s.token_hash) a where not a.password_change_required)
 order by t.registered_at,t.session_id limit 100
 loop
  for n in select x from jsonb_array_elements(coalesce(public.wm_notices(d.token_hash)->'items','[]'::jsonb)) x where x->>'read_at' is null
  loop
   row_id:=null;
   insert into public.wm_push_deliveries(account_id,workspace_id,installation_id,notice_key,session_id,status)
   values(d.account_id,d.workspace_id,d.installation_id,n->>'k',d.session_id,'claimed')
   on conflict(account_id,workspace_id,installation_id,notice_key) do nothing returning id,claim_token into row_id,claim;
   if row_id is not null then outcome:=outcome||jsonb_build_array(jsonb_build_object('id',row_id,'claim_token',claim));end if;
   if jsonb_array_length(outcome)>=p_limit then return jsonb_build_object('items',outcome);end if;
  end loop;
 end loop;
 return jsonb_build_object('items',outcome);
end $wm$;
create function public.wm_push_target(p_id uuid,p_claim uuid)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare d record;
begin
 select p.*,t.ciphertext,t.iv,t.fingerprint,s.token_hash into d
 from public.wm_push_deliveries p join public.wm_push_devices t on t.session_id=p.session_id and t.revoked_at is null
 join public.wm_device_sessions s on s.id=t.session_id and s.revoked_at is null and s.expires_at>clock_timestamp()
 where p.id=p_id and p.claim_token=p_claim and p.status='claimed' and p.claimed_at>clock_timestamp()-interval '5 minutes'
 and p.account_id=t.account_id and p.workspace_id=t.workspace_id and p.installation_id=t.installation_id
 and exists(select 1 from public.wm_session_context(s.token_hash) a where not a.password_change_required);
 if not found or not exists(select 1 from jsonb_array_elements(coalesce(public.wm_notices(d.token_hash)->'items','[]'::jsonb)) x where x->>'k'=d.notice_key and x->>'read_at' is null) then return null;end if;
 return jsonb_build_object('ciphertext',d.ciphertext,'iv',d.iv,'fingerprint',d.fingerprint);
end $wm$;
create function public.wm_push_finish(p_id uuid,p_claim uuid,p_status text,p_reference text default null,p_error text default null,p_revoke boolean default false)
returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare sid uuid;
begin
 if p_status not in ('accepted','rejected','uncertain','cancelled') or (p_status='accepted')<>(p_reference is not null) or (p_status='accepted')=(p_error is not null) or length(coalesce(p_reference,''))>512 or length(coalesce(p_error,''))>100 then return false;end if;
 update public.wm_push_deliveries set status=p_status,provider_reference=p_reference,error_code=p_error,finished_at=clock_timestamp()
 where id=p_id and claim_token=p_claim and status='claimed' returning session_id into sid;
 if not found then return false;end if;
 if p_revoke and p_status='rejected' and p_error in ('UNREGISTERED','SENDER_ID_MISMATCH') then update public.wm_push_devices set revoked_at=coalesce(revoked_at,clock_timestamp()) where session_id=sid;end if;
 return true;
end $wm$;
revoke all on function public.wm_push_device_action(text,text,jsonb),public.wm_push_claim(integer),public.wm_push_target(uuid,uuid),public.wm_push_finish(uuid,uuid,text,text,text,boolean) from public,anon,authenticated;
grant execute on function public.wm_push_device_action(text,text,jsonb),public.wm_push_claim(integer),public.wm_push_target(uuid,uuid),public.wm_push_finish(uuid,uuid,text,text,text,boolean) to service_role;

-- Source widemeet_n4_reports.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c
-- Premium organizer export: aggregate meeting data, no raw votes or private messages.

create table public.wm_report_exports(
 request_id uuid primary key,room_id uuid not null references public.wm_rooms(id),
 account_id uuid not null references public.wm_accounts(id),requested_at timestamptz not null default clock_timestamp()
);
alter table public.wm_report_exports enable row level security;
revoke all on public.wm_report_exports from public,anon,authenticated;
grant select,insert on public.wm_report_exports to service_role;
create function public.wm_report_export(p_hash text,p_room uuid,p_request uuid)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record;r public.wm_rooms%rowtype;e public.wm_minutes_eligibility%rowtype;prior public.wm_report_exports%rowtype;presence jsonb;tasks jsonb;polls jsonb;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required or p_request is null then return null;end if;
 perform 1 from public.wm_accounts where id=s.account_id and enabled and not password_change_required for share;if not found then return null;end if;
 perform 1 from public.wm_workspaces where id=s.workspace_id and enabled for share;if not found then return null;end if;
 perform 1 from public.wm_memberships where account_id=s.account_id and workspace_id=s.workspace_id and enabled and role in ('owner','promoteur','manager') for share;if not found then return null;end if;
 perform 1 from public.wm_device_sessions where id=s.session_id and revoked_at is null and expires_at>clock_timestamp() for share;if not found then return null;end if;
 if not exists(select 1 from public.wm_session_context(p_hash)) then return null;end if;
 select * into r from public.wm_rooms where id=p_room and workspace_id=s.workspace_id and host_id=s.account_id and state->>'status'='ended' for share;
 if not found then return null;end if;
 select * into e from public.wm_minutes_eligibility where room_id=p_room and premium and retain_until>clock_timestamp();
 if not found then return null;end if;
 insert into public.wm_report_exports(request_id,room_id,account_id) values(p_request,p_room,s.account_id) on conflict do nothing;
 select * into prior from public.wm_report_exports where request_id=p_request;
 if prior.room_id<>p_room or prior.account_id<>s.account_id then return null;end if;
 presence:=public.wm_presence_report(p_hash,p_room);
 select coalesce(jsonb_agg(jsonb_build_object('title',x.title,'assignee',a.display_name,'due_at',x.due_at,'state',x.state) order by x.due_at,x.id),'[]'::jsonb) into tasks
 from public.wm_tasks x join public.wm_accounts a on a.id=x.assignee_id join public.wm_minutes_versions v on v.id=x.version_id and v.revoked_at is null and v.published_at is not null
 where x.room_id=p_room and exists(select 1 from public.wm_minutes_recipients z where z.version_id=x.version_id and z.account_id=x.assignee_id and z.revoked_at is null);
 select coalesce(jsonb_agg(jsonb_build_object('question',q->>'question','kind',coalesce(q->>'kind','simple'),'options',(select coalesce(jsonb_agg(jsonb_build_object('label',opt,'count',(select count(*) from jsonb_each(coalesce(q->'votes','{}')) b where case when jsonb_typeof(b.value)='array' then b.value @> jsonb_build_array(ord-1) else b.value=to_jsonb(ord-1) end)) order by ord),'[]'::jsonb) from jsonb_array_elements_text(q->'options') with ordinality o(opt,ord)))),'[]'::jsonb) into polls from jsonb_array_elements(coalesce(r.state->'polls','[]')) q;
 return jsonb_build_object('room_id',r.id,'title',e.snapshot->>'title','closed_at',e.closed_at,'recipient',(select display_name from public.wm_accounts where id=s.account_id),'presence',presence,'tasks',tasks,'polls',polls);
end $wm$;
revoke all on function public.wm_report_export(text,uuid,uuid) from public,anon,authenticated;
grant execute on function public.wm_report_export(text,uuid,uuid) to service_role;

-- Source widemeet_support.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c

-- WideMeet-only support intake, adapted from NAXA atomic queue claim.
-- All data and actions are service-role only. No support access to meeting records.
create table public.wm_support_agents(
 account_id uuid primary key references public.wm_accounts(id), enabled boolean not null default false
);
create table public.wm_support_tickets(
 id uuid primary key, workspace_id uuid not null references public.wm_workspaces(id),
 requester_id uuid not null references public.wm_accounts(id),
 agent_id uuid references public.wm_support_agents(account_id),
 subject text not null check(length(subject) between 1 and 120),
 category text not null check(category in ('account','meeting','billing','other')),
 status text not null default 'open' check(status in ('open','assigned','waiting','closed')),
 created_at timestamptz not null default clock_timestamp(),
 updated_at timestamptz not null default clock_timestamp()
);
create index wm_support_requester_idx on public.wm_support_tickets(requester_id,workspace_id,updated_at desc);
create index wm_support_queue_idx on public.wm_support_tickets(status,agent_id,created_at);
create table public.wm_support_messages(
 id uuid primary key, ticket_id uuid not null references public.wm_support_tickets(id),
 actor_id uuid not null references public.wm_accounts(id),
 author_kind text not null check(author_kind in ('requester','agent')),
 body text not null check(length(body) between 1 and 4000),
 created_at timestamptz not null default clock_timestamp()
);
create index wm_support_messages_idx on public.wm_support_messages(ticket_id,created_at,id);
alter table public.wm_support_agents enable row level security;
alter table public.wm_support_tickets enable row level security;
alter table public.wm_support_messages enable row level security;
revoke all on public.wm_support_agents,public.wm_support_tickets,public.wm_support_messages from public,anon,authenticated;
grant select,insert,update,delete on public.wm_support_agents,public.wm_support_tickets,public.wm_support_messages to service_role;
create function public.wm_support_action(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record; t public.wm_support_tickets%rowtype; m public.wm_support_messages%rowtype; aid uuid; tid uuid; mid uuid; b text; subj text; cat text; agent boolean:=false; own boolean:=false; kind text; result jsonb;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required then return null;end if;
 aid:=s.account_id;
 perform pg_advisory_xact_lock(hashtextextended('wm-identity-action-v1',0));
 perform 1 from public.wm_accounts where id=aid and enabled and not password_change_required for share;if not found then return null;end if;
 perform 1 from public.wm_workspaces where id=s.workspace_id and enabled for share;if not found then return null;end if;
 perform 1 from public.wm_memberships where account_id=aid and workspace_id=s.workspace_id and enabled for share;if not found then return null;end if;
 perform 1 from public.wm_device_sessions where id=s.session_id and revoked_at is null and expires_at>clock_timestamp() for share;if not found then return null;end if;
 -- Serialize writes for each requester/agent; row lock below arbitrates competing agents.
 perform pg_advisory_xact_lock(hashtextextended('wm-support:'||aid::text,0));
 if not exists(select 1 from public.wm_session_context(p_hash) c where c.session_id=s.session_id and not c.password_change_required) then return null;end if;
 select enabled into agent from public.wm_support_agents where account_id=aid for share;
 agent:=coalesce(agent,false);
 if p_action='support-capabilities' then return jsonb_build_object('agent',agent);end if;
 if p_action='support-list' then
  select coalesce(jsonb_agg(to_jsonb(q) order by q.updated_at desc),'[]'::jsonb) into result from
   (select id,subject,category,status,created_at,updated_at from public.wm_support_tickets where requester_id=aid and workspace_id=s.workspace_id order by updated_at desc limit 100) q;
  return jsonb_build_object('items',result);
 end if;
 if p_action='support-queue' then
  if not agent then return null;end if;
  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at),'[]'::jsonb) into result from
   (select id,category,status,created_at,updated_at,case when agent_id=aid then subject else null end as subject,coalesce(agent_id=aid,false) as assigned from public.wm_support_tickets where agent_id=aid or (agent_id is null and status='open' and requester_id<>aid) order by created_at limit 100) q;
  return jsonb_build_object('items',result);
 end if;
 tid:=(p_data->>'ticket_id')::uuid;
 if tid is null then return null;end if;
 if p_action='support-create' then
  subj:=btrim(p_data->>'subject');cat:=p_data->>'category';b:=btrim(p_data->>'body');mid:=(p_data->>'message_id')::uuid;
  if subj is null or length(subj) not between 1 and 120 or cat is null or cat not in ('account','meeting','billing','other') or b is null or length(b) not between 1 and 4000 or mid is null then return null;end if;
  select * into t from public.wm_support_tickets where id=tid for update;
  if found then
   if t.requester_id<>aid or t.workspace_id<>s.workspace_id or t.subject<>subj or t.category<>cat or not exists(select 1 from public.wm_support_messages x where x.id=mid and x.ticket_id=tid and x.actor_id=aid and x.body=b and x.author_kind='requester') then return null;end if;
   return jsonb_build_object('id',tid,'created',true);
  end if;
  if (select count(*) from public.wm_support_tickets where requester_id=aid and workspace_id=s.workspace_id and status<>'closed')>=10 then return null;end if;
  if (select count(*) from public.wm_support_tickets where requester_id=aid and created_at>clock_timestamp()-interval '1 hour')>=5 then return null;end if;
  insert into public.wm_support_tickets(id,workspace_id,requester_id,subject,category) values(tid,s.workspace_id,aid,subj,cat);
  insert into public.wm_support_messages(id,ticket_id,actor_id,author_kind,body) values(mid,tid,aid,'requester',b);
  return jsonb_build_object('id',tid,'created',true);
 end if;
 select * into t from public.wm_support_tickets where id=tid for update;
 if not found then return null;end if;
 own:=t.requester_id=aid and t.workspace_id=s.workspace_id;
 if p_action='support-claim' then
  if not agent or t.requester_id=aid then return null;end if;
  if t.agent_id=aid and t.status<>'closed' then return jsonb_build_object('claimed',true);end if;
  if t.agent_id is not null or t.status<>'open' then return null;end if;
  update public.wm_support_tickets set agent_id=aid,status='assigned',updated_at=clock_timestamp() where id=tid;
  return jsonb_build_object('claimed',true);
 end if;
 if not own and not (agent and coalesce(t.agent_id=aid,false)) then return null;end if;
 kind:=case when own then 'requester' else 'agent' end;
 if p_action='support-read' then
  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at,q.id),'[]'::jsonb) into result from
  (select id,author_kind,body,created_at from public.wm_support_messages where ticket_id=tid order by created_at,id limit 500) q;
  return jsonb_build_object('id',tid,'subject',t.subject,'category',t.category,'status',t.status,'messages',result);
 end if;
 if p_action='support-reply' then
  mid:=(p_data->>'message_id')::uuid;b:=btrim(p_data->>'body');
  if mid is null or b is null or length(b) not between 1 and 4000 then return null;end if;
  select * into m from public.wm_support_messages where id=mid;
  if found then
   if m.ticket_id=tid and m.actor_id=aid and m.body=b and m.author_kind=kind then return jsonb_build_object('sent',true);end if;return null;
  end if;
  if t.status='closed' or (select count(*) from public.wm_support_messages where ticket_id=tid)>=500 or (select count(*) from public.wm_support_messages where actor_id=aid and created_at>clock_timestamp()-interval '1 minute')>=20 then return null;end if;
  insert into public.wm_support_messages(id,ticket_id,actor_id,author_kind,body) values(mid,tid,aid,kind,b);
  update public.wm_support_tickets set status=case when kind='agent' then 'waiting' when agent_id is not null then 'assigned' else 'open' end,updated_at=clock_timestamp() where id=tid;
  return jsonb_build_object('sent',true);
 end if;
 if p_action='support-close' then
  update public.wm_support_tickets set status='closed',updated_at=clock_timestamp() where id=tid and status<>'closed';
  return jsonb_build_object('closed',true);
 end if;
 return null;
exception when invalid_text_representation or unique_violation then return null;
end $wm$;
revoke all on function public.wm_support_action(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_support_action(text,text,jsonb) to service_role;

-- Source widemeet_workspace_centers.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c

-- Workspace private conversations. No implicit access for a manager or promoter.
create table public.wm_direct_messages(
 id uuid primary key,
 workspace_id uuid not null references public.wm_workspaces(id),
 sender_id uuid not null references public.wm_accounts(id),
 recipient_id uuid not null references public.wm_accounts(id),
 body text not null check(length(body) between 1 and 2000),
 created_at timestamptz not null default clock_timestamp(),
 read_at timestamptz,
 check(sender_id<>recipient_id)
);
create index wm_direct_thread_out on public.wm_direct_messages(workspace_id,sender_id,recipient_id,created_at desc,id);
create index wm_direct_thread_in on public.wm_direct_messages(workspace_id,recipient_id,sender_id,created_at desc,id);
alter table public.wm_direct_messages enable row level security;
revoke all on public.wm_direct_messages from public,anon,authenticated;
grant select,insert,update,delete on public.wm_direct_messages to service_role;
create function public.wm_workspace_center(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a record; peer uuid; mid uuid; b text; q text; v jsonb; m public.wm_direct_messages%rowtype; days integer; scope_name text; cutoff bigint;
begin
 -- Same lock order as identity membership mutations; then recheck session and entitlement.
 perform pg_advisory_xact_lock(hashtextextended('wm-identity-action-v1',0));
 select * into a from public.wm_lock_room_actor_for(p_hash,null);
 if not found or not exists(select 1 from public.wm_workspaces w where w.id=a.workspace_id and w.enabled and w.kind='enterprise') then return null;end if;
 if p_action='center-statistics' then
  if a.plan<>'premium' or a.role not in ('promoteur','manager') then return null;end if;
  if coalesce(p_data->>'days','') not in ('7','30','90','365') then return null;end if;
  days:=(p_data->>'days')::integer;scope_name:=case when a.role='promoteur' then 'enterprise' else 'organizer' end;
  cutoff:=floor(extract(epoch from clock_timestamp()-make_interval(days=>days))*1000)::bigint;
  select jsonb_build_object('scope',scope_name,'days',days,'total',count(*),
   'scheduled',count(*) filter(where state->>'status'='scheduled' and coalesce(state->>'cancelled','false')='false'),
   'open',count(*) filter(where state->>'status'='open'),
   'paused',count(*) filter(where state->>'status'='paused'),
   'ended',count(*) filter(where state->>'status'='ended' and coalesce(state->>'cancelled','false')='false'),
   'cancelled',count(*) filter(where state->>'cancelled'='true'),
   'duration_minutes',coalesce(sum((state->>'durationMinutes')::bigint) filter(where coalesce(state->>'cancelled','false')='false'),0),
   'polls_closed',coalesce(sum((select count(*) from jsonb_array_elements(coalesce(state->'polls','[]'::jsonb)) p where p->>'open'='false')),0),
   'tasks_done',coalesce(sum((select count(*) from public.wm_tasks t join public.wm_minutes_versions mv on mv.id=t.version_id and mv.revoked_at is null and mv.published_at is not null where t.room_id=wm_rooms.id and t.state='done' and exists(select 1 from public.wm_minutes_recipients mr where mr.version_id=t.version_id and mr.account_id=t.assignee_id and mr.revoked_at is null))),0))
   into v from public.wm_rooms where workspace_id=a.workspace_id and (a.role='promoteur' or host_id=a.account_id)
   and (state->>'scheduledMs')::bigint>=cutoff and (state->>'scheduledMs')::bigint<=floor(extract(epoch from clock_timestamp())*1000)::bigint;
  return v;
 end if;
 if p_action='center-contacts' then
  q:=coalesce(p_data->>'query','');if length(q)>100 then return null;end if;
  select coalesce(jsonb_agg(to_jsonb(c) order by c.display_name,c.member_id),'[]'::jsonb) into v from (
   select ac.id as member_id,ac.display_name,
    (select count(*) from public.wm_direct_messages dm where dm.workspace_id=a.workspace_id and dm.sender_id=ac.id and dm.recipient_id=a.account_id and dm.read_at is null) unread
   from public.wm_memberships mb join public.wm_accounts ac on ac.id=mb.account_id and ac.enabled and not ac.password_change_required
   where mb.workspace_id=a.workspace_id and mb.enabled and ac.id<>a.account_id and (q='' or strpos(lower(ac.display_name),lower(q))>0) order by ac.display_name,ac.id limit 200
  ) c;
  return jsonb_build_object('items',v);
 end if;
 peer:=(p_data->>'peer_id')::uuid;
 if peer is null or peer=a.account_id then return null;end if;
 -- No messages or history after either membership is revoked; do not trust client workspace.
 perform 1 from public.wm_accounts x where x.id=peer and x.enabled and not x.password_change_required for share;
 if not found then return null;end if;
 perform 1 from public.wm_memberships mb where mb.workspace_id=a.workspace_id and mb.account_id=peer and mb.enabled for share;
 if not found then return null;end if;
 if p_action='center-thread' then
  q:=coalesce(p_data->>'query','');if length(q)>100 then return null;end if;
  select coalesce(jsonb_agg(to_jsonb(c) order by c.created_at,c.id),'[]'::jsonb) into v from (
   select id,sender_id,recipient_id,body,created_at,read_at from public.wm_direct_messages
   where workspace_id=a.workspace_id and ((sender_id=a.account_id and recipient_id=peer) or (sender_id=peer and recipient_id=a.account_id))
   and (q='' or strpos(lower(body),lower(q))>0) order by created_at desc,id desc limit 200
  ) c;
  return jsonb_build_object('items',v);
 end if;
 mid:=(p_data->>'message_id')::uuid;
 if mid is null then return null;end if;
 if p_action='center-seen' then
  update public.wm_direct_messages set read_at=coalesce(read_at,clock_timestamp()) where id=mid and workspace_id=a.workspace_id and sender_id=peer and recipient_id=a.account_id;
  if not found then return null;end if;return jsonb_build_object('seen',true);
 end if;
 if p_action='center-send' then
  b:=btrim(p_data->>'body');if b is null or length(b) not between 1 and 2000 then return null;end if;
  select * into m from public.wm_direct_messages where id=mid;
  if found then
   if m.workspace_id=a.workspace_id and m.sender_id=a.account_id and m.recipient_id=peer and m.body=b then return jsonb_build_object('sent',true);end if;
   return null;
  end if;
  if (select count(*) from public.wm_direct_messages where sender_id=a.account_id and created_at>clock_timestamp()-interval '1 minute')>=20 then return null;end if;
  insert into public.wm_direct_messages(id,workspace_id,sender_id,recipient_id,body) values(mid,a.workspace_id,a.account_id,peer,b);
  return jsonb_build_object('sent',true);
 end if;
 return null;
exception when invalid_text_representation or unique_violation then return null;
end $wm$;
revoke all on function public.wm_workspace_center(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_workspace_center(text,text,jsonb) to service_role;

-- B2 shared discussion membership is distinct from a user's contact groups.
create table public.wm_chat_groups(
 id uuid primary key, workspace_id uuid not null references public.wm_workspaces(id),
 creator_id uuid not null references public.wm_accounts(id), name text not null check(length(name) between 1 and 80),
 original_name text not null, initial_members uuid[] not null, created_at timestamptz not null default clock_timestamp()
);
create table public.wm_chat_group_members(
 group_id uuid not null references public.wm_chat_groups(id), account_id uuid not null references public.wm_accounts(id),
 joined_at timestamptz not null default clock_timestamp(), removed_at timestamptz, primary key(group_id,account_id)
);
create table public.wm_chat_group_messages(
 id uuid primary key, group_id uuid not null references public.wm_chat_groups(id), sender_id uuid not null references public.wm_accounts(id),
 body text not null check(length(body) between 1 and 2000), created_at timestamptz not null default clock_timestamp(),
 reply_to uuid references public.wm_chat_group_messages(id), mention_ids uuid[] not null default '{}'
);
create table public.wm_chat_group_reads(
 message_id uuid not null references public.wm_chat_group_messages(id), account_id uuid not null references public.wm_accounts(id),
 read_at timestamptz not null default clock_timestamp(), primary key(message_id,account_id)
);
create table public.wm_chat_group_reports(
 message_id uuid not null references public.wm_chat_group_messages(id),
 reporter_id uuid not null references public.wm_accounts(id),
 reason text not null check(reason in ('abuse','spam','other')),
 created_at timestamptz not null default clock_timestamp(),
 resolved_at timestamptz,
 primary key(message_id,reporter_id)
);
alter table public.wm_chat_group_reports enable row level security;
revoke all on public.wm_chat_group_reports from public,anon,authenticated;
grant select,insert,update on public.wm_chat_group_reports to service_role;
create index wm_chat_group_messages_thread on public.wm_chat_group_messages(group_id,created_at desc,id);
create index wm_chat_group_members_account on public.wm_chat_group_members(account_id,group_id) where removed_at is null;
alter table public.wm_chat_groups enable row level security;
alter table public.wm_chat_group_members enable row level security;
alter table public.wm_chat_group_messages enable row level security;
alter table public.wm_chat_group_reads enable row level security;
revoke all on public.wm_chat_groups,public.wm_chat_group_members,public.wm_chat_group_messages,public.wm_chat_group_reads from public,anon,authenticated;
grant select,insert,update on public.wm_chat_groups,public.wm_chat_group_members,public.wm_chat_group_messages,public.wm_chat_group_reads to service_role;

create function public.wm_group_chat(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a record; gid uuid; mid uuid; target uuid; group_name text; b text; q text; members uuid[]; v jsonb; g public.wm_chat_groups%rowtype; m public.wm_chat_group_messages%rowtype; joined timestamptz; cursor_id uuid; cursor_at timestamptz; page_size integer; reply_id uuid; mentions uuid[]; reason_code text; reporter uuid;
begin
 perform pg_advisory_xact_lock(hashtextextended('wm-identity-action-v1',0));
 select * into a from public.wm_lock_room_actor_for(p_hash,null);
 if not found or not exists(select 1 from public.wm_workspaces w where w.id=a.workspace_id and w.enabled and w.kind='enterprise') then return null;end if;
 if p_action='group-chat-list' then
  select coalesce(jsonb_agg(to_jsonb(c) order by c.name,c.id),'[]'::jsonb) into v from (
   select x.id,x.name,x.creator_id,(select count(*) from public.wm_chat_group_members gm join public.wm_memberships mb on mb.account_id=gm.account_id and mb.workspace_id=a.workspace_id and mb.enabled join public.wm_accounts ac on ac.id=gm.account_id and ac.enabled and not ac.password_change_required where gm.group_id=x.id and gm.removed_at is null) member_count
   from public.wm_chat_groups x join public.wm_chat_group_members gm on gm.group_id=x.id and gm.account_id=a.account_id and gm.removed_at is null where x.workspace_id=a.workspace_id order by x.name,x.id limit 200
  ) c;return jsonb_build_object('items',v);
 end if;
 gid:=(p_data->>'group_id')::uuid;if gid is null then return null;end if;
 if p_action='group-chat-create' then
  group_name:=btrim(p_data->>'name');
  if group_name is null or length(group_name) not between 1 and 80 or jsonb_typeof(p_data->'member_ids') is distinct from 'array' then return null;end if;
  if jsonb_array_length(p_data->'member_ids') not between 2 and 49 then return null;end if;
  select array_agg(distinct x order by x) into members from (select value::uuid x from jsonb_array_elements_text(p_data->'member_ids')) t;
  if cardinality(members)<>jsonb_array_length(p_data->'member_ids') or a.account_id=any(members) or array_position(members,null) is not null then return null;end if;
  select * into g from public.wm_chat_groups where id=gid;
  if found then
   if g.workspace_id=a.workspace_id and g.creator_id=a.account_id and g.initial_members=members and g.original_name=group_name and exists(select 1 from public.wm_chat_group_members gm where gm.group_id=gid and gm.account_id=a.account_id and gm.removed_at is null) then return jsonb_build_object('created',true,'id',gid);end if;return null;
  end if;
  if (select count(*) from public.wm_memberships mb join public.wm_accounts ac on ac.id=mb.account_id and ac.enabled and not ac.password_change_required where mb.workspace_id=a.workspace_id and mb.enabled and mb.account_id=any(members))<>cardinality(members) then return null;end if;
  if (select count(*) from public.wm_chat_groups where creator_id=a.account_id and created_at>clock_timestamp()-interval '1 minute')>=5 then return null;end if;
  insert into public.wm_chat_groups(id,workspace_id,creator_id,name,original_name,initial_members) values(gid,a.workspace_id,a.account_id,group_name,group_name,members);
  insert into public.wm_chat_group_members(group_id,account_id) select gid,unnest(array_append(members,a.account_id));
  return jsonb_build_object('created',true,'id',gid);
 end if;
 select * into g from public.wm_chat_groups where id=gid and workspace_id=a.workspace_id;
 if not found then return null;end if;
 select gm.joined_at into joined from public.wm_chat_group_members gm where gm.group_id=gid and gm.account_id=a.account_id and gm.removed_at is null;
 if not found then return null;end if;
 if p_action='group-chat-rename' then
  group_name:=btrim(p_data->>'name');
  if a.account_id<>g.creator_id or group_name is null or length(group_name) not between 1 and 80 then return null;end if;
  update public.wm_chat_groups set name=group_name where id=gid;
  return jsonb_build_object('renamed',true,'name',group_name);
 end if;
 if p_action='group-chat-add' then
  if a.account_id<>g.creator_id then return null;end if;
  target:=(p_data->>'member_id')::uuid;
  if target is null or not exists(select 1 from public.wm_memberships mb join public.wm_accounts ac on ac.id=mb.account_id and ac.enabled and not ac.password_change_required where mb.workspace_id=a.workspace_id and mb.enabled and mb.account_id=target) then return null;end if;
  if exists(select 1 from public.wm_chat_group_members gm where gm.group_id=gid and gm.account_id=target and gm.removed_at is null) then return jsonb_build_object('added',true);end if;
  if (select count(*) from public.wm_chat_group_members gm where gm.group_id=gid and gm.removed_at is null)>=50 then return null;end if;
  -- Readmission resets the history boundary; old messages and read receipts stay inaccessible.
  insert into public.wm_chat_group_members(group_id,account_id) values(gid,target)
  on conflict(group_id,account_id) do update set joined_at=clock_timestamp(),removed_at=null;
  return jsonb_build_object('added',true);
 end if;
 if p_action='group-chat-members' then
  select coalesce(jsonb_agg(to_jsonb(c) order by c.display_name,c.member_id),'[]'::jsonb) into v from (
   select ac.id member_id,ac.display_name from public.wm_chat_group_members gm join public.wm_memberships mb on mb.account_id=gm.account_id and mb.workspace_id=a.workspace_id and mb.enabled join public.wm_accounts ac on ac.id=gm.account_id and ac.enabled and not ac.password_change_required where gm.group_id=gid and gm.removed_at is null
  ) c;return jsonb_build_object('items',v);
 end if;
 if p_action='group-chat-remove' then
  target:=(p_data->>'member_id')::uuid;if target is null or (target<>a.account_id and g.creator_id<>a.account_id) then return null;end if;
  update public.wm_chat_group_members set removed_at=coalesce(removed_at,clock_timestamp()) where group_id=gid and account_id=target;
  if not found then return null;end if;return jsonb_build_object('removed',true);
 end if;
 if p_action='group-chat-snapshot' then
  v:=public.wm_group_chat(p_hash,'group-chat-thread',p_data);
  if v is null then return null;end if;
  return jsonb_build_object('thread',v,'members',public.wm_group_chat(p_hash,'group-chat-members',p_data)->'items');
 end if;
 if p_action='group-chat-thread' then
  q:=coalesce(p_data->>'query','');if length(q)>100 then return null;end if;
  page_size:=coalesce((p_data->>'limit')::integer,200);if page_size not between 1 and 200 then return null;end if;
  cursor_id:=(p_data->>'before_id')::uuid;
  if cursor_id is not null then
   select x.created_at into cursor_at from public.wm_chat_group_messages x where x.id=cursor_id and x.group_id=gid and x.created_at>=joined and (q='' or strpos(lower(x.body),lower(q))>0);
   if not found then return null;end if;
  end if;
  select coalesce(jsonb_agg(to_jsonb(c) order by c.created_at,c.id),'[]'::jsonb) into v from (
   select x.id,x.sender_id,ac.display_name,x.body,x.created_at,
    (select r.read_at from public.wm_chat_group_reads r where r.message_id=x.id and r.account_id=a.account_id) read_at,
    case when parent.created_at>=joined then parent.id else null end reply_to,
    case when parent.created_at>=joined then left(parent.body,120) else null end reply_preview,
    x.mention_ids
   from public.wm_chat_group_messages x join public.wm_accounts ac on ac.id=x.sender_id
   left join public.wm_chat_group_messages parent on parent.id=x.reply_to and parent.group_id=x.group_id
   where x.group_id=gid and x.created_at>=joined and (q='' or strpos(lower(x.body),lower(q))>0)
   and (cursor_id is null or (x.created_at,x.id)<(cursor_at,cursor_id))
   order by x.created_at desc,x.id desc limit page_size+1
  ) c;
  if jsonb_array_length(v)>page_size then
   v:=v-0;
   return jsonb_build_object('items',v,'next_before_id',v->0->>'id');
  end if;
  return jsonb_build_object('items',v,'next_before_id',null);
 end if;
 if p_action='group-chat-reports' then
  if a.account_id<>g.creator_id then return null;end if;
  select coalesce(jsonb_agg(to_jsonb(c) order by c.created_at,c.message_id),'[]'::jsonb) into v from (
   select r.message_id,r.reporter_id,r.reason,r.created_at,left(x.body,120) preview
   from public.wm_chat_group_reports r join public.wm_chat_group_messages x on x.id=r.message_id
   where x.group_id=gid and x.created_at>=joined and r.resolved_at is null order by r.created_at desc limit 100
  ) c;return jsonb_build_object('items',v);
 end if;
 mid:=(p_data->>'message_id')::uuid;if mid is null then return null;end if;
 if p_action='group-chat-seen' then
  if not exists(select 1 from public.wm_chat_group_messages x where x.id=mid and x.group_id=gid and x.created_at>=joined and x.sender_id<>a.account_id) then return null;end if;
  insert into public.wm_chat_group_reads(message_id,account_id) values(mid,a.account_id) on conflict do nothing;return jsonb_build_object('seen',true);
 end if;
 if p_action='group-chat-report' then
  reason_code:=p_data->>'reason';
  if reason_code is null or reason_code not in ('abuse','spam','other') or not exists(select 1 from public.wm_chat_group_messages x where x.id=mid and x.group_id=gid and x.created_at>=joined and x.sender_id<>a.account_id) then return null;end if;
  if exists(select 1 from public.wm_chat_group_reports r where r.message_id=mid and r.reporter_id=a.account_id and r.reason=reason_code) then return jsonb_build_object('reported',true);end if;
  if (select count(*) from public.wm_chat_group_reports r where r.reporter_id=a.account_id and r.created_at>clock_timestamp()-interval '1 minute')>=5 then return null;end if;
  insert into public.wm_chat_group_reports(message_id,reporter_id,reason) values(mid,a.account_id,reason_code);
  return jsonb_build_object('reported',true);
 end if;
 if p_action='group-chat-resolve-report' then
  reporter:=(p_data->>'reporter_id')::uuid;
  if a.account_id<>g.creator_id or reporter is null or not exists(select 1 from public.wm_chat_group_messages x where x.id=mid and x.group_id=gid and x.created_at>=joined) then return null;end if;
  update public.wm_chat_group_reports set resolved_at=coalesce(resolved_at,clock_timestamp()) where message_id=mid and reporter_id=reporter;
  if not found then return null;end if;return jsonb_build_object('resolved',true);
 end if;
 if p_action='group-chat-send' then
  b:=btrim(p_data->>'body');if b is null or length(b) not between 1 and 2000 then return null;end if;
  reply_id:=(p_data->>'reply_to')::uuid;
  if reply_id is not null and not exists(select 1 from public.wm_chat_group_messages x where x.id=reply_id and x.group_id=gid and x.created_at>=joined) then return null;end if;
  if jsonb_typeof(coalesce(p_data->'mention_ids','[]'::jsonb)) is distinct from 'array' then return null;end if;
  if jsonb_array_length(coalesce(p_data->'mention_ids','[]'::jsonb))>10 then return null;end if;
  select coalesce(array_agg(distinct x order by x),'{}'::uuid[]) into mentions from (select value::uuid x from jsonb_array_elements_text(coalesce(p_data->'mention_ids','[]'::jsonb))) t;
  if array_position(mentions,null) is not null or a.account_id=any(mentions) then return null;end if;
  select * into m from public.wm_chat_group_messages where id=mid;
  if found then if m.group_id=gid and m.sender_id=a.account_id and m.created_at>=joined and m.body=b and m.reply_to is not distinct from reply_id and m.mention_ids=mentions then return jsonb_build_object('sent',true);end if;return null;end if;
  if (select count(*) from public.wm_chat_group_members gm join public.wm_memberships mb on mb.workspace_id=a.workspace_id and mb.account_id=gm.account_id and mb.enabled join public.wm_accounts ac on ac.id=gm.account_id and ac.enabled and not ac.password_change_required where gm.group_id=gid and gm.removed_at is null and gm.account_id=any(mentions))<>cardinality(mentions) then return null;end if;
  if (select count(*) from public.wm_chat_group_messages where sender_id=a.account_id and created_at>clock_timestamp()-interval '1 minute')>=20 then return null;end if;
  insert into public.wm_chat_group_messages(id,group_id,sender_id,body,reply_to,mention_ids) values(mid,gid,a.account_id,b,reply_id,mentions);return jsonb_build_object('sent',true);
 end if;
 return null;
exception when invalid_text_representation or unique_violation then return null;
end $wm$;
revoke all on function public.wm_group_chat(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_group_chat(text,text,jsonb) to service_role;

-- B2 shared chat media ledger. Distinct from meeting recording, archives and support.
-- The object is private; only a trusted gateway accesses Storage. Staging is never readable.
create table public.wm_chat_media(
 id uuid primary key, workspace_id uuid not null references public.wm_workspaces(id),
 sender_id uuid not null references public.wm_accounts(id),
 peer_id uuid references public.wm_accounts(id), group_id uuid references public.wm_chat_groups(id),
 room_id uuid references public.wm_rooms(id), channel text check(channel in ('agenda','room-chat')),
 kind text not null check(kind in ('file','voice')),
 mime text not null check(mime in ('application/pdf','image/jpeg','image/png','audio/ogg','audio/webm','audio/mp4')),
 name text not null check(length(name) between 1 and 120),
 bytes integer not null check(bytes between 1 and 1048576),
 sha256 text not null check(length(sha256)=64 and translate(sha256,'0123456789abcdef','')=''),
 state text not null default 'staged' check(state in ('staged','ready','revoked')),
 created_at timestamptz not null default clock_timestamp(), published_at timestamptz, revoked_at timestamptz, purged_at timestamptz,
 check(num_nonnulls(peer_id,group_id,room_id)=1), check(peer_id is null or peer_id<>sender_id),
 check((room_id is null)=(channel is null)),check(channel is distinct from 'agenda' or kind='file'),
 check((kind='voice')=(mime in ('audio/ogg','audio/webm','audio/mp4')))
);
create index wm_chat_media_direct on public.wm_chat_media(workspace_id,sender_id,peer_id,published_at desc,id);
create index wm_chat_media_group on public.wm_chat_media(group_id,published_at desc,id);
create index wm_chat_media_room on public.wm_chat_media(room_id,channel,published_at desc,id);
alter table public.wm_chat_media enable row level security;
revoke all on public.wm_chat_media from public,anon,authenticated;
grant select,insert,update on public.wm_chat_media to service_role;
create function public.wm_chat_media_action(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare a record; gid uuid; peer uuid; rid uuid; channel_name text; room_row public.wm_rooms%rowtype; participant jsonb; room_status text; mid uuid; m public.wm_chat_media%rowtype; joined timestamptz; v jsonb; k text; mime_type text; filename text; size_bytes integer; sha text;
begin
 perform pg_advisory_xact_lock(hashtextextended('wm-identity-action-v1',0));
 gid:=(p_data->>'group_id')::uuid;peer:=(p_data->>'peer_id')::uuid;rid:=(p_data->>'room_id')::uuid;channel_name:=p_data->>'channel';
 if num_nonnulls(gid,peer,rid)<>1 or (rid is null)<>(channel_name is null) then return null;end if;
 select * into a from public.wm_lock_room_actor_for(p_hash,rid);
 if not found then return null;end if;
 if not exists(select 1 from public.wm_workspaces w where w.id=a.workspace_id and w.enabled and w.kind='enterprise') or peer=a.account_id then return null;end if;
 if rid is not null then
  -- Internal enterprise, standard confidentiality, current attendance rights only.
  if channel_name not in ('agenda','room-chat') or a.workspace_id is distinct from (select x.workspace_id from public.wm_session_context(p_hash) x) then return null;end if;
  select * into room_row from public.wm_rooms where id=rid and workspace_id=a.workspace_id for share;
  if not found or coalesce(room_row.state->>'confidentiality','standard')<>'standard' then return null;end if;
  room_status:=room_row.state->>'status';
  if room_status is null or (channel_name='agenda' and room_status not in ('scheduled','open')) or (channel_name='room-chat' and room_status is distinct from 'open') then return null;end if;
  if room_status='open' and coalesce((room_row.state->>'endMs')::bigint,0)<=floor(extract(epoch from clock_timestamp())*1000)::bigint then return null;end if;
  select p into participant from jsonb_array_elements(room_row.state->'participants') p where p->>'memberId'=a.account_id::text and p->>'response'='accepted' and p->>'excluded'='false';
  if participant is null or (room_status='open' and room_row.state->>'lobbyRequired'='true' and a.account_id<>room_row.host_id and participant->>'lobbyStatus' is distinct from 'admitted') then return null;end if;
  if p_action in ('reserve','publish') and ((channel_name='agenda' and a.account_id<>room_row.host_id) or (channel_name='room-chat' and participant->>'chat' is distinct from 'true' and a.account_id<>room_row.host_id)) then return null;end if;
 elsif gid is not null then
  select gm.joined_at into joined from public.wm_chat_group_members gm join public.wm_chat_groups cg on cg.id=gm.group_id and cg.workspace_id=a.workspace_id where gm.group_id=gid and gm.account_id=a.account_id and gm.removed_at is null;
  if not found then return null;end if;
 else
  perform 1 from public.wm_accounts x join public.wm_memberships mb on mb.account_id=x.id and mb.workspace_id=a.workspace_id and mb.enabled where x.id=peer and x.enabled and not x.password_change_required for share of x,mb;
  if not found then return null;end if;
 end if;
 if p_action='list' then
  select coalesce(jsonb_agg(to_jsonb(c) order by c.published_at,c.id),'[]'::jsonb) into v from (
   select x.id,x.sender_id,x.kind,x.mime,x.name,x.bytes,x.sha256,x.published_at from public.wm_chat_media x
   where x.workspace_id=a.workspace_id and x.state='ready' and
   ((rid is not null and x.room_id=rid and x.channel=channel_name)
    or (gid is not null and x.group_id=gid and x.created_at>=joined and x.published_at>=joined)
    or (peer is not null and x.group_id is null and x.room_id is null and ((x.sender_id=a.account_id and x.peer_id=peer) or (x.sender_id=peer and x.peer_id=a.account_id))))
   order by x.published_at desc,x.id desc limit 100
  ) c;return jsonb_build_object('items',v);
 end if;
 mid:=(p_data->>'id')::uuid;if mid is null then return null;end if;
 select * into m from public.wm_chat_media x where x.id=mid;
 if p_action='reserve' then
  k:=p_data->>'kind';mime_type:=p_data->>'mime';filename:=p_data->>'name';size_bytes:=(p_data->>'bytes')::integer;sha:=p_data->>'sha256';
  if k is null or mime_type is null or filename is null or size_bytes is null or sha is null or (channel_name='agenda' and k<>'file') then return null;end if;
  if k not in ('file','voice') or mime_type not in ('application/pdf','image/jpeg','image/png','audio/ogg','audio/webm','audio/mp4') or (k='voice')<>(mime_type in ('audio/ogg','audio/webm','audio/mp4')) or length(filename) not between 1 and 120 or size_bytes not between 1 and 1048576 or length(sha)<>64 or translate(sha,'0123456789abcdef','')<>'' then return null;end if;
  if found then
   if m.workspace_id<>a.workspace_id or m.sender_id<>a.account_id or m.peer_id is distinct from peer or m.group_id is distinct from gid or m.room_id is distinct from rid or m.channel is distinct from channel_name or m.kind<>k or m.mime<>mime_type or m.name<>filename or m.bytes<>size_bytes or m.sha256<>sha or m.state='revoked' or (gid is not null and m.created_at<joined) then return null;end if;
   if m.state='staged' and m.created_at<=clock_timestamp()-interval '15 minutes' then return null;end if;
  else
   if (select count(*) from public.wm_chat_media x where x.sender_id=a.account_id and x.created_at>clock_timestamp()-interval '1 minute')>=5 then return null;end if;
   insert into public.wm_chat_media(id,workspace_id,sender_id,peer_id,group_id,room_id,channel,kind,mime,name,bytes,sha256) values(mid,a.workspace_id,a.account_id,peer,gid,rid,channel_name,k,mime_type,filename,size_bytes,sha) returning * into m;
  end if;
  return jsonb_build_object('id',m.id,'key',m.workspace_id::text||'/'||m.id::text,'state',m.state,'bytes',m.bytes,'sha256',m.sha256,'mime',m.mime,'name',m.name,'kind',m.kind);
 end if;
 if not found or m.workspace_id<>a.workspace_id then return null;end if;
 if rid is not null then
  if m.room_id is distinct from rid or m.channel is distinct from channel_name then return null;end if;
 elsif gid is not null then
  if m.group_id is distinct from gid or m.created_at<joined then return null;end if;
 else
  if m.group_id is not null or m.room_id is not null or not ((m.sender_id=a.account_id and m.peer_id=peer) or (m.sender_id=peer and m.peer_id=a.account_id)) then return null;end if;
 end if;
 if p_action='publish' then
  if m.sender_id<>a.account_id or m.state='revoked' or (m.state='staged' and m.created_at<=clock_timestamp()-interval '15 minutes') then return null;end if;
  update public.wm_chat_media set state='ready',published_at=coalesce(published_at,clock_timestamp()) where id=mid returning * into m;
 elsif p_action='revoke' then
  if m.sender_id<>a.account_id then return null;end if;
  update public.wm_chat_media set state='revoked',revoked_at=coalesce(revoked_at,clock_timestamp()) where id=mid returning * into m;
 elsif p_action='read' then
  if m.state<>'ready' or (gid is not null and m.published_at<joined) then return null;end if;
 else return null;
 end if;
 return jsonb_build_object('id',m.id,'key',m.workspace_id::text||'/'||m.id::text,'state',m.state,'bytes',m.bytes,'sha256',m.sha256,'mime',m.mime,'name',m.name,'kind',m.kind);
exception when invalid_text_representation or numeric_value_out_of_range or unique_violation or check_violation then return null;
end $wm$;
revoke all on function public.wm_chat_media_action(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_chat_media_action(text,text,jsonb) to service_role;
-- Terminal states cannot be resurrected. Wait beyond the bounded transfer timeout before cleanup.
-- This RPC is worker-only: it never accepts an arbitrary Storage key.
create function public.wm_chat_media_purge_candidates(p_limit integer default 50) returns jsonb
language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare v jsonb;
begin
 if p_limit is null or p_limit not between 1 and 100 then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('wm-identity-action-v1',0));
 update public.wm_chat_media set state='revoked',revoked_at=clock_timestamp() where state='staged' and created_at<clock_timestamp()-interval '15 minutes';
 select coalesce(jsonb_agg(to_jsonb(c)),'[]'::jsonb) into v from (
 select id,workspace_id::text||'/'||id::text as key from public.wm_chat_media where state='revoked' and purged_at is null
 and revoked_at<clock_timestamp()-interval '2 minutes' order by revoked_at,id limit p_limit
 ) c;
 return jsonb_build_object('items',v);
end $wm$;
create function public.wm_chat_media_purge_ack(p_id uuid) returns boolean
language plpgsql security invoker set search_path=pg_catalog,public as $wm$
begin
 update public.wm_chat_media set purged_at=coalesce(purged_at,clock_timestamp()) where id=p_id and state='revoked' and revoked_at<clock_timestamp()-interval '2 minutes';
 return found;
end $wm$;
revoke all on function public.wm_chat_media_purge_candidates(integer),public.wm_chat_media_purge_ack(uuid) from public,anon,authenticated;
grant execute on function public.wm_chat_media_purge_candidates(integer),public.wm_chat_media_purge_ack(uuid) to service_role;

-- Source widemeet_transcription.sql @ 5c23d1f1e5a3ad3b30a6e67334e98afd3270665c

-- Private local ASR queue; no public content, no automatic publication.
create table public.wm_transcription_jobs(
 recording_id uuid primary key references public.wm_recording_runs(id),
 room_id uuid not null references public.wm_rooms(id),
 requester_id uuid not null references public.wm_accounts(id),
 status text not null default 'queued' check(status in ('queued','running','complete','failed')),
 attempts integer not null default 0 check(attempts between 0 and 3),
 lease uuid,
 lease_until timestamptz,
 result jsonb,
 created_at timestamptz not null default clock_timestamp(),
 updated_at timestamptz not null default clock_timestamp(),
 check((status='running')=(lease is not null and lease_until is not null)),
 check((status='complete')=(result is not null))
);
create index wm_asr_queue on public.wm_transcription_jobs(status,created_at);
alter table public.wm_transcription_jobs enable row level security;
revoke all on public.wm_transcription_jobs from public,anon,authenticated;
grant select,insert,update,delete on public.wm_transcription_jobs to service_role;
create function public.wm_transcription_source(p_recording uuid,p_room uuid,p_requester uuid)
returns jsonb language sql security invoker stable set search_path=pg_catalog,public as $wm$
 select jsonb_build_object('recording_id',v.id,'room_id',r.id,'storage_key',v.storage_key,'sha256',v.content_sha256,'bytes',v.bytes)
 from public.wm_recording_runs v join public.wm_rooms r on r.id=v.room_id
 join public.wm_minutes_eligibility e on e.room_id=r.id and e.premium and e.retain_until>now()
 join public.wm_accounts a on a.id=r.host_id and a.enabled and not a.password_change_required
 join public.wm_memberships m on m.account_id=a.id and m.workspace_id=r.workspace_id and m.enabled and m.role in ('owner','promoteur','manager')
 join public.wm_workspaces w on w.id=r.workspace_id and w.enabled
 where v.id=p_recording and r.id=p_room and r.host_id=p_requester and r.state->>'status'='ended' and r.state->>'cancelled' is distinct from 'true'
 and v.phase='complete' and v.disposition='retain' and v.storage_key is not null and v.finished_at>now()-interval '90 days'
 and v.bytes between 1000 and 134217728 and v.content_sha256~'^[a-f0-9]{64}$'
$wm$;
revoke all on function public.wm_transcription_source(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.wm_transcription_source(uuid,uuid,uuid) to service_role;
create function public.wm_transcription_action(p_hash text,p_action text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare s record; rid uuid; recid uuid; j public.wm_transcription_jobs%rowtype; v jsonb; src jsonb;
begin
 select * into s from public.wm_session_context(p_hash);
 if not found or s.password_change_required then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('wm-identity-action-v1',0));
 perform 1 from public.wm_accounts where id=s.account_id and enabled and not password_change_required for share;
 if not found then return null;end if;
 perform 1 from public.wm_workspaces where id=s.workspace_id and enabled for share;
 if not found then return null;end if;
 perform 1 from public.wm_memberships where account_id=s.account_id and workspace_id=s.workspace_id and enabled and role in ('owner','promoteur','manager') for share;
 if not found then return null;end if;
 perform 1 from public.wm_device_sessions where id=s.session_id and revoked_at is null and expires_at>clock_timestamp() for share;
 if not found or not exists(select 1 from public.wm_session_context(p_hash)) then return null;end if;
 rid:=(p_data->>'room_id')::uuid;
 if rid is null or not exists(select 1 from public.wm_rooms r join public.wm_minutes_eligibility e on e.room_id=r.id where r.id=rid and r.workspace_id=s.workspace_id and r.host_id=s.account_id and e.premium and e.retain_until>clock_timestamp()) then return null;end if;
 if p_action='list' then
  select coalesce(jsonb_agg(to_jsonb(q) order by q.finished_at),'[]'::jsonb) into v from (
    select r.id as recording_id,r.finished_at,coalesce(j.status,'not_requested') as status,coalesce(j.attempts,0) as attempts
    from public.wm_recording_runs r left join public.wm_transcription_jobs j on j.recording_id=r.id
    where r.room_id=rid and public.wm_transcription_source(r.id,rid,s.account_id) is not null
    order by r.finished_at limit 100
  ) q;return jsonb_build_object('items',v);
 end if;
 recid:=(p_data->>'recording_id')::uuid;
 src:=public.wm_transcription_source(recid,rid,s.account_id);
 if src is null then return null;end if;
 select * into j from public.wm_transcription_jobs where recording_id=recid for update;
 if p_action='request' then
  if not found then
   if (select count(*) from public.wm_transcription_jobs where requester_id=s.account_id and status in ('queued','running'))>=5 then return null;end if;
   insert into public.wm_transcription_jobs(recording_id,room_id,requester_id) values(recid,rid,s.account_id) returning * into j;
  end if;
 elsif p_action='retry' then
  if not found or j.status<>'failed' or j.attempts>=3 then return null;end if;
  update public.wm_transcription_jobs set status='queued',updated_at=clock_timestamp() where recording_id=recid returning * into j;
 elsif p_action='read' then
  if not found then return jsonb_build_object('status','not_requested','attempts',0);end if;
 else return null;end if;
 return jsonb_build_object('recording_id',recid,'status',j.status,'attempts',j.attempts,'result',j.result);
exception when invalid_text_representation or unique_violation then return null;
end $wm$;
revoke all on function public.wm_transcription_action(text,text,jsonb) from public,anon,authenticated;
grant execute on function public.wm_transcription_action(text,text,jsonb) to service_role;
create function public.wm_transcription_worker(p_action text,p_recording uuid,p_lease uuid,p_result jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $wm$
declare j public.wm_transcription_jobs%rowtype; src jsonb; seg jsonb; prev bigint:=0; startms bigint; endms bigint; duration bigint;
begin
 if p_action='claim' then
  if p_lease is null then return null;end if;
  update public.wm_transcription_jobs set status='failed',lease=null,lease_until=null,updated_at=clock_timestamp()
   where status='running' and lease_until<=clock_timestamp() and attempts>=3;
  select * into j from public.wm_transcription_jobs x where (x.status='queued' or x.status='running' and x.lease_until<=clock_timestamp()) and x.attempts<3
   and public.wm_transcription_source(x.recording_id,x.room_id,x.requester_id) is not null order by x.created_at for update skip locked limit 1;
  if not found then return null;end if;
  src:=public.wm_transcription_source(j.recording_id,j.room_id,j.requester_id);
  if src is null then return null;end if;
  update public.wm_transcription_jobs set status='running',lease=p_lease,lease_until=clock_timestamp()+interval '12 minutes',attempts=attempts+1,updated_at=clock_timestamp() where recording_id=j.recording_id;
  return src||jsonb_build_object('lease',p_lease);
 end if;
 select * into j from public.wm_transcription_jobs where recording_id=p_recording and status='running' and lease=p_lease and lease_until>clock_timestamp() for update;
 if not found then return null;end if;
 if p_action='fail' or public.wm_transcription_source(j.recording_id,j.room_id,j.requester_id) is null then
  update public.wm_transcription_jobs set status='failed',lease=null,lease_until=null,updated_at=clock_timestamp() where recording_id=j.recording_id;
  return jsonb_build_object('status','failed');
 end if;
 if p_action<>'finish' or jsonb_typeof(p_result) is distinct from 'object' or p_result->>'model' is distinct from 'whisper-tiny-local'
 or coalesce(p_result->>'language','')!~'^[a-z]{2,3}$' or jsonb_typeof(p_result->'segments') is distinct from 'array'
 or jsonb_array_length(p_result->'segments')>1000 or octet_length(p_result::text)>500000
 or coalesce(p_result->>'duration_ms','')!~'^[0-9]{1,8}$' then return null;end if;
 duration:=(p_result->>'duration_ms')::bigint;
 if duration not between 1 and 7200000 then return null;end if;
 for seg in select value from jsonb_array_elements(p_result->'segments') loop
  if jsonb_typeof(seg) is distinct from 'object' or coalesce(seg->>'start_ms','')!~'^[0-9]{1,8}$' or coalesce(seg->>'end_ms','')!~'^[0-9]{1,8}$'
   or jsonb_typeof(seg->'text') is distinct from 'string' or length(btrim(seg->>'text')) not between 1 and 2000
   or jsonb_typeof(seg->'uncertain') is distinct from 'boolean' then return null;end if;
  startms:=(seg->>'start_ms')::bigint;endms:=(seg->>'end_ms')::bigint;
  if startms<prev or endms<=startms or endms>duration+1000 then return null;end if;
  prev:=startms;
 end loop;
 update public.wm_transcription_jobs set status='complete',result=p_result,lease=null,lease_until=null,updated_at=clock_timestamp() where recording_id=j.recording_id;
 return jsonb_build_object('status','complete');
exception when invalid_text_representation or numeric_value_out_of_range then return null;
end $wm$;
revoke all on function public.wm_transcription_worker(text,uuid,uuid,jsonb) from public,anon,authenticated;
grant execute on function public.wm_transcription_worker(text,uuid,uuid,jsonb) to service_role;

do $guard$ begin
 if (select count(*) from pg_tables where schemaname='public' and left(tablename,3)='wm_')<>45 then raise exception 'WideMeet table count mismatch'; end if;
 if exists(select 1 from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='r' and left(c.relname,3)='wm_' and not c.relrowsecurity) then raise exception 'WideMeet RLS missing'; end if;
 if exists(select 1 from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='r' and left(c.relname,3)='wm_' and (has_table_privilege('anon',c.oid,'SELECT,INSERT,UPDATE,DELETE') or has_table_privilege('authenticated',c.oid,'SELECT,INSERT,UPDATE,DELETE'))) then raise exception 'WideMeet client table grant'; end if;
 if exists(select 1 from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,3)='wm_' and (has_function_privilege('anon',p.oid,'EXECUTE') or has_function_privilege('authenticated',p.oid,'EXECUTE'))) then raise exception 'WideMeet client function grant'; end if;
end $guard$;
commit;