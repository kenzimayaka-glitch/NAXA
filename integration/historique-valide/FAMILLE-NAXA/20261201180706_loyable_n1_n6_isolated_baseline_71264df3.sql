do $ly_install_guard$ begin if exists(select 1 from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and left(c.relname,3)='ly_') or exists(select 1 from pg_proc f join pg_namespace n on n.oid=f.pronamespace where n.nspname='public' and left(f.proname,3)='ly_') then raise exception 'LOYABLE objects already exist; abort baseline'; end if; end $ly_install_guard$;
-- Source 71264df36d23806cc55e46e47427264d3a2126b3: n1-auth/schema.sql
-- LOYABLE N1 candidate, ONLY local qualification. No shared schema changes.

create table public.ly_auth_orgs(id uuid primary key, name text not null, active boolean not null default true);
create table public.ly_auth_accounts(id uuid primary key, auth_user_id uuid not null unique references auth.users(id), login_id text not null unique check(login_id ~ '^LY-[A-Z0-9]{4,12}$'), auth_alias text not null unique, org_id uuid not null references public.ly_auth_orgs(id), display_name text not null, role_code text not null check(role_code in ('owner','manager','concierge','associate','tenant','publisher','support')), active boolean not null default true, password_change_required boolean not null default true, locale text not null default 'fr' check(locale in ('fr','en','ff-CM','ar')), accepted_legal_documents text[] not null default '{}', unique(id,org_id));
create table public.ly_auth_sites(id uuid primary key, org_id uuid not null references public.ly_auth_orgs(id), name text not null, active boolean not null default true, unique(id,org_id));
create table public.ly_auth_scopes(account_id uuid not null, org_id uuid not null,site_id uuid not null, primary key(account_id,site_id), foreign key(account_id,org_id) references public.ly_auth_accounts(id,org_id), foreign key(site_id,org_id) references public.ly_auth_sites(id,org_id));
create table public.ly_auth_devices(id uuid primary key default gen_random_uuid(),account_id uuid not null references public.ly_auth_accounts(id),installation_id uuid not null,session_id uuid not null,refresh_hash text not null unique,remember_device boolean not null default false,revoked boolean not null default false,unique(account_id,installation_id));
create table public.ly_auth_rate(bucket text primary key,window_start timestamptz not null,attempts integer not null);
create table public.ly_auth_recovery(id uuid primary key default gen_random_uuid(),account_id uuid not null references public.ly_auth_accounts(id),note text not null,created_at timestamptz not null default now(),status text not null default 'pending' check(status in ('pending','resolved','rejected')));
do $$declare t text;begin foreach t in array array['ly_auth_orgs','ly_auth_accounts','ly_auth_sites','ly_auth_scopes','ly_auth_devices','ly_auth_rate','ly_auth_recovery'] loop
 execute format('alter table public.%I enable row level security',t);
 execute format('revoke all on public.%I from public,anon,authenticated',t);
 execute format('grant select,insert,update,delete on public.%I to service_role',t);
end loop;end$$;
create function public.ly_auth_rate_limit(p_bucket text) returns boolean language sql security invoker set search_path=pg_catalog,public as $$
insert into public.ly_auth_rate as w values(p_bucket,now(),1) on conflict(bucket) do update set window_start=case when w.window_start<=now()-interval '15 minutes' then now() else w.window_start end,attempts=case when w.window_start<=now()-interval '15 minutes' then 1 else least(w.attempts+1,1000000) end returning attempts<=5
$$;
-- Compare-and-swap before calling GoTrue refresh. Failed/interrupted rotations require fresh login.
create function public.ly_auth_claim_refresh(p_hash text,p_installation uuid,p_claim text) returns uuid language sql security invoker set search_path=pg_catalog,public as $$
update public.ly_auth_devices d set refresh_hash=p_claim where d.refresh_hash=p_hash and d.installation_id=p_installation and not d.revoked and d.remember_device and exists(select 1 from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id where a.id=d.account_id and a.active and o.active) returning d.id
$$;
revoke all on function public.ly_auth_rate_limit(text),public.ly_auth_claim_refresh(text,uuid,text) from public,anon,authenticated;
grant execute on function public.ly_auth_rate_limit(text),public.ly_auth_claim_refresh(text,uuid,text) to service_role;

alter table public.ly_auth_accounts add column reset_pending boolean not null default false,add column discovery_completed boolean not null default false,add column tour_completed boolean not null default false;
create table public.ly_auth_operators(account_id uuid primary key references public.ly_auth_accounts(id),active boolean not null default true);
create table public.ly_auth_legal_documents(kind text not null check(kind in ('terms','privacy')),version text not null,locale text not null check(locale in ('fr','en','ff-CM','ar')),body text not null check(length(body)>0),approved boolean not null default false,primary key(kind,version,locale));
create table public.ly_auth_legal_acceptances(account_id uuid not null references public.ly_auth_accounts(id),kind text not null,version text not null,locale text not null,accepted_at timestamptz not null default now(),primary key(account_id,kind,version,locale),foreign key(kind,version,locale) references public.ly_auth_legal_documents(kind,version,locale));
alter table public.ly_auth_recovery drop constraint ly_auth_recovery_status_check;
alter table public.ly_auth_recovery add constraint ly_auth_recovery_status_check check(status in ('pending','processing','resolved','rejected','failed'));
alter table public.ly_auth_recovery add column operator_id uuid references public.ly_auth_accounts(id),add column identity_check_note text,add column attempt_id uuid;
create table public.ly_auth_audit(id uuid primary key default gen_random_uuid(),actor_id uuid not null references public.ly_auth_accounts(id),target_id uuid not null references public.ly_auth_accounts(id),action text not null,created_at timestamptz not null default now());
do $$declare t text;begin foreach t in array array['ly_auth_operators','ly_auth_legal_documents','ly_auth_legal_acceptances','ly_auth_audit'] loop
 execute format('alter table public.%I enable row level security',t);
 execute format('revoke all on public.%I from public,anon,authenticated',t);
 execute format('grant select,insert,update,delete on public.%I to service_role',t);
end loop;end$$;
create function public.ly_auth_accept(p_account uuid,p_kind text,p_version text,p_locale text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
begin
 if not exists(select 1 from public.ly_auth_accounts where id=p_account and active and not reset_pending and not password_change_required) or not exists(select 1 from public.ly_auth_legal_documents where kind=p_kind and version=p_version and locale=p_locale and approved) then return false; end if;
 insert into public.ly_auth_legal_acceptances(account_id,kind,version,locale) values(p_account,p_kind,p_version,p_locale) on conflict do nothing;
 update public.ly_auth_accounts set accepted_legal_documents=array(select distinct unnest(accepted_legal_documents||array[p_kind||':'||p_version])) where id=p_account;
 return true;
end$$;
create function public.ly_auth_recovery_begin(p_actor uuid,p_request uuid,p_attempt uuid,p_note text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare target uuid; authid uuid;
begin
 select r.account_id,a.auth_user_id into target,authid from public.ly_auth_recovery r join public.ly_auth_accounts a on a.id=r.account_id join public.ly_auth_accounts op on op.id=p_actor where r.id=p_request and r.status='pending' and a.active and op.active and not op.password_change_required and not op.reset_pending and op.id<>a.id and ((op.role_code='support' and exists(select 1 from public.ly_auth_operators x where x.account_id=op.id and x.active)) or (op.role_code='owner' and op.org_id=a.org_id and a.role_code in ('manager','concierge','associate'))) for update of r,a;
 if target is null or length(trim(p_note))<10 or length(p_note)>500 then return null;end if;
 update public.ly_auth_recovery set status='processing',operator_id=p_actor,attempt_id=p_attempt,identity_check_note=p_note where id=p_request;
 update public.ly_auth_accounts set reset_pending=true,password_change_required=true where id=target;
 update public.ly_auth_devices set revoked=true,remember_device=false where account_id=target;
 insert into public.ly_auth_audit(actor_id,target_id,action) values(p_actor,target,'recovery.begin');
 return authid;
end$$;
create function public.ly_auth_recovery_finish(p_actor uuid,p_request uuid,p_attempt uuid,p_success boolean) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare target uuid;
begin
 update public.ly_auth_recovery set status=case when p_success then 'resolved' else 'failed' end where id=p_request and operator_id=p_actor and attempt_id=p_attempt and status='processing' returning account_id into target;
 if target is null then return false;end if;
 if p_success then update public.ly_auth_accounts set reset_pending=false where id=target;end if;
 insert into public.ly_auth_audit(actor_id,target_id,action) values(p_actor,target,case when p_success then 'recovery.resolved' else 'recovery.failed' end);
 return true;
end$$;
revoke all on function public.ly_auth_accept(uuid,text,text,text),public.ly_auth_recovery_begin(uuid,uuid,uuid,text),public.ly_auth_recovery_finish(uuid,uuid,uuid,boolean) from public,anon,authenticated;
grant execute on function public.ly_auth_accept(uuid,text,text,text),public.ly_auth_recovery_begin(uuid,uuid,uuid,text),public.ly_auth_recovery_finish(uuid,uuid,uuid,boolean) to service_role;

-- Bootstrap is restricted to the server, after verified AAL2 and operator allowlist.
alter table public.ly_auth_audit add column verification_note text;
create function public.ly_auth_bootstrap_owner(p_actor uuid,p_org uuid,p_org_name text,p_id uuid,p_auth_id uuid,p_login text,p_alias text,p_name text,p_note text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
begin
 if not exists(select 1 from public.ly_auth_accounts a join public.ly_auth_operators op on op.account_id=a.id join public.ly_auth_orgs o on o.id=a.org_id where a.id=p_actor and a.role_code='support' and a.active and o.active and op.active and not a.password_change_required and not a.reset_pending and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1']) or length(trim(p_org_name)) not between 1 and 160 or length(trim(p_name)) not between 1 and 120 or length(trim(p_note)) not between 10 and 500 then return false;end if;
 insert into public.ly_auth_orgs(id,name) values(p_org,p_org_name);
 insert into public.ly_auth_accounts(id,auth_user_id,login_id,auth_alias,org_id,display_name,role_code) values(p_id,p_auth_id,p_login,p_alias,p_org,p_name,'owner');
 insert into public.ly_auth_audit(actor_id,target_id,action,verification_note) values(p_actor,p_id,'provision.owner',p_note);
 return true;
end$$;
revoke all on function public.ly_auth_bootstrap_owner(uuid,uuid,text,uuid,uuid,text,text,text,text) from public,anon,authenticated;
grant execute on function public.ly_auth_bootstrap_owner(uuid,uuid,text,uuid,uuid,text,text,text,text) to service_role;

-- N1 universal tenant identity. The personal auth namespace is never a landlord organization.
create table public.ly_auth_personal_tenants(account_id uuid primary key,personal_org_id uuid not null unique,foreign key(account_id,personal_org_id) references public.ly_auth_accounts(id,org_id));
create table public.ly_auth_tenant_memberships(id uuid primary key default gen_random_uuid(),tenant_id uuid not null references public.ly_auth_personal_tenants(account_id),landlord_org_id uuid not null references public.ly_auth_orgs(id),site_id uuid not null,created_by uuid not null references public.ly_auth_accounts(id),state text not null default 'pending' check(state in ('pending','active','declined','ended')),created_at timestamptz not null default now(),changed_at timestamptz not null default now(),foreign key(site_id,landlord_org_id) references public.ly_auth_sites(id,org_id));
create unique index ly_auth_tenant_membership_open on public.ly_auth_tenant_memberships(tenant_id,landlord_org_id,site_id) where state in ('pending','active');
create index ly_auth_tenant_membership_owner on public.ly_auth_tenant_memberships(landlord_org_id,state);
do $$declare t text;begin foreach t in array array['ly_auth_personal_tenants','ly_auth_tenant_memberships'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update on public.%I to service_role',t);end loop;end$$;
create function public.ly_auth_tenant_invite(p_actor uuid,p_site uuid,p_login text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare o uuid;t uuid;mid uuid;
begin
 select org_id into o from public.ly_auth_accounts where id=p_actor and role_code='owner' and active and not password_change_required and not reset_pending and discovery_completed and tour_completed and accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'];
 if o is null or not public.ly_bill_active(o) or not exists(select 1 from public.ly_auth_sites where id=p_site and org_id=o and active) then return null;end if;
 select a.id into t from public.ly_auth_accounts a join public.ly_auth_personal_tenants p on p.account_id=a.id and p.personal_org_id=a.org_id join public.ly_auth_orgs z on z.id=a.org_id where a.login_id=p_login and a.role_code='tenant' and a.active and z.active;
 if t is null then return null;end if;
 insert into public.ly_auth_tenant_memberships(tenant_id,landlord_org_id,site_id,created_by) values(t,o,p_site,p_actor) on conflict(tenant_id,landlord_org_id,site_id) where state in ('pending','active') do nothing returning id into mid;
 if mid is null then select id into mid from public.ly_auth_tenant_memberships where tenant_id=t and landlord_org_id=o and site_id=p_site and state in ('pending','active');else insert into public.ly_auth_audit(actor_id,target_id,action) values(p_actor,t,'tenant.membership.invited');end if;
 return mid;
end$$;
create function public.ly_auth_tenant_bootstrap(p_actor uuid,p_site uuid,p_org uuid,p_id uuid,p_auth uuid,p_login text,p_alias text,p_name text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m uuid;
begin
 if length(trim(p_name)) not between 1 and 120 then return null;end if;
 insert into public.ly_auth_orgs(id,name) values(p_org,'Espace personnel locataire');
 insert into public.ly_auth_accounts(id,auth_user_id,login_id,auth_alias,org_id,display_name,role_code) values(p_id,p_auth,p_login,p_alias,p_org,trim(p_name),'tenant');
 insert into public.ly_auth_personal_tenants(account_id,personal_org_id) values(p_id,p_org);
 m=public.ly_auth_tenant_invite(p_actor,p_site,p_login);
 if m is null then raise exception 'TENANT_PROVISION_DENIED';end if;
 return m;
end$$;
create function public.ly_auth_tenant_transition(p_actor uuid,p_membership uuid,p_action text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare a public.ly_auth_accounts%rowtype;m public.ly_auth_tenant_memberships%rowtype;next_state text;
begin
 select * into a from public.ly_auth_accounts where id=p_actor and active and not password_change_required and not reset_pending and discovery_completed and tour_completed and accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'];
 if not found then return false;end if;
 select * into m from public.ly_auth_tenant_memberships where id=p_membership for update;
 if not found then return false;end if;
 if a.role_code='tenant' and m.tenant_id=a.id and exists(select 1 from public.ly_auth_personal_tenants where account_id=a.id and personal_org_id=a.org_id) then
  if p_action='accept' and m.state='pending' and public.ly_bill_active(m.landlord_org_id) and exists(select 1 from public.ly_auth_sites where id=m.site_id and org_id=m.landlord_org_id and active) then next_state='active';
  elsif p_action='decline' and m.state='pending' then next_state='declined';
  elsif p_action='end' and m.state='active' then next_state='ended';else return false;end if;
 elsif a.role_code='owner' and m.landlord_org_id=a.org_id and public.ly_bill_active(a.org_id) and p_action='end' and m.state in ('pending','active') then next_state='ended';else return false;end if;
 update public.ly_auth_tenant_memberships set state=next_state,changed_at=now() where id=m.id;
 insert into public.ly_auth_audit(actor_id,target_id,action) values(a.id,m.tenant_id,'tenant.membership.'||next_state);
 return true;
end$$;
revoke all on function public.ly_auth_tenant_invite(uuid,uuid,text),public.ly_auth_tenant_bootstrap(uuid,uuid,uuid,uuid,uuid,text,text,text),public.ly_auth_tenant_transition(uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.ly_auth_tenant_invite(uuid,uuid,text),public.ly_auth_tenant_bootstrap(uuid,uuid,uuid,uuid,uuid,text,text,text),public.ly_auth_tenant_transition(uuid,uuid,text) to service_role;
-- Public orientation QR, not a credential or invitation. One active code per landlord.
create table public.ly_auth_landlord_qr(org_id uuid primary key references public.ly_auth_orgs(id),code uuid not null unique default gen_random_uuid(),active boolean not null default true,changed_at timestamptz not null default now());
alter table public.ly_auth_landlord_qr enable row level security;
revoke all on public.ly_auth_landlord_qr from public,anon,authenticated;
grant select,insert,update on public.ly_auth_landlord_qr to service_role;
create function public.ly_auth_landlord_qr_change(p_actor uuid,p_action text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare o uuid;c uuid;
begin
 select a.org_id into o from public.ly_auth_accounts a join public.ly_auth_orgs z on z.id=a.org_id where a.id=p_actor and a.role_code='owner' and a.active and z.active and not a.password_change_required and not a.reset_pending and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'];
 if o is null then return null;end if;
 if p_action='revoke' then
  update public.ly_auth_landlord_qr set active=false,changed_at=now() where org_id=o and active returning code into c;
  if c is not null then insert into public.ly_auth_audit(actor_id,target_id,action) values(p_actor,p_actor,'landlord.qr.revoked');end if;
  return c;
 end if;
 if p_action not in ('generate','rotate') or not public.ly_bill_active(o) then return null;end if;
 if p_action='generate' then
  insert into public.ly_auth_landlord_qr(org_id) values(o) on conflict(org_id) do update set code=case when public.ly_auth_landlord_qr.active then public.ly_auth_landlord_qr.code else gen_random_uuid() end,active=true,changed_at=now() returning code into c;
 else
  insert into public.ly_auth_landlord_qr(org_id) values(o) on conflict(org_id) do update set code=gen_random_uuid(),active=true,changed_at=now() returning code into c;
 end if;
 insert into public.ly_auth_audit(actor_id,target_id,action) values(p_actor,p_actor,'landlord.qr.'||p_action);
 return c;
end$$;
revoke all on function public.ly_auth_landlord_qr_change(uuid,text) from public,anon,authenticated;
grant execute on function public.ly_auth_landlord_qr_change(uuid,text) to service_role;
-- Sticker funding is a verified administrative attestation, not a payment transaction.
create table public.ly_auth_sticker_funding(org_id uuid primary key references public.ly_auth_orgs(id),mode text not null check(mode in ('owner','naxa')),verified_by uuid not null references public.ly_auth_accounts(id),verified_at timestamptz not null default now());
alter table public.ly_auth_sticker_funding enable row level security;
revoke all on public.ly_auth_sticker_funding from public,anon,authenticated;
grant select,insert,update on public.ly_auth_sticker_funding to service_role;
create function public.ly_auth_sticker_funding_set(p_actor uuid,p_login text,p_mode text,p_note text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare t public.ly_auth_accounts%rowtype;
begin
 if p_mode not in ('owner','naxa') or length(trim(p_note)) not between 10 and 500 or not exists(select 1 from public.ly_auth_accounts a join public.ly_auth_operators o on o.account_id=a.id join public.ly_auth_orgs z on z.id=a.org_id where a.id=p_actor and a.role_code='support' and a.active and o.active and z.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1']) then return false;end if;
 select a.* into t from public.ly_auth_accounts a join public.ly_auth_orgs z on z.id=a.org_id where a.login_id=p_login and a.role_code='owner' and a.active and z.active;
 if not found then return false;end if;
 insert into public.ly_auth_sticker_funding(org_id,mode,verified_by) values(t.org_id,p_mode,p_actor) on conflict(org_id) do update set mode=excluded.mode,verified_by=excluded.verified_by,verified_at=now();
 insert into public.ly_auth_audit(actor_id,target_id,action,verification_note) values(p_actor,t.id,'sticker.funding.'||p_mode,trim(p_note));
 return true;
end$$;
revoke all on function public.ly_auth_sticker_funding_set(uuid,text,text,text) from public,anon,authenticated;
grant execute on function public.ly_auth_sticker_funding_set(uuid,text,text,text) to service_role;


-- Source 71264df36d23806cc55e46e47427264d3a2126b3: n2/schema.sql
-- Candidate N2, isolated test stack only. Never applied to hosted project.

create table public.ly_bill_subscription(org_id uuid primary key references public.ly_auth_orgs(id),valid_until timestamptz,administratively_suspended boolean not null default false,annual_eligible boolean not null default false,quantity_revision bigint not null default 0,room_count integer not null default 0 check(room_count>=0),cadence text not null default 'monthly' check(cadence in ('monthly','annual')),paid_rooms integer not null default 0 check(paid_rooms>=0));
create table public.ly_bill_quantity_history(id uuid primary key default gen_random_uuid(),org_id uuid not null references public.ly_bill_subscription(org_id),old_count integer not null,new_count integer not null,actor uuid not null references public.ly_auth_accounts(id),observed_at timestamptz not null default now(),effective_at timestamptz,revision bigint not null,unique(org_id,revision));
create table public.ly_bill_intent(id uuid primary key default gen_random_uuid(),org_id uuid not null references public.ly_bill_subscription(org_id),actor uuid not null references public.ly_auth_accounts(id),request_id uuid not null,rooms integer not null check(rooms>0),unit_price integer not null check(unit_price=1000),cadence text not null check(cadence in ('monthly','annual')),amount bigint not null check(amount>0),quantity_revision bigint not null,channel text not null check(channel in ('mtn_momo','orange_money')),created_at timestamptz not null default now(),status text not null default 'pending' check(status in ('pending','confirmed','cancelled','refunded')),unique(org_id,request_id));
create table public.ly_bill_payment(event_id text primary key,intent_id uuid not null unique references public.ly_bill_intent(id),channel text not null,provider_ref text not null,amount bigint not null,confirmed_at timestamptz not null default now(),unique(channel,provider_ref));
create table public.ly_bill_period(intent_id uuid primary key references public.ly_bill_intent(id),org_id uuid not null references public.ly_bill_subscription(org_id),starts_at timestamptz not null,ends_at timestamptz not null,rooms integer not null,amount bigint not null,check(ends_at>starts_at));
create table public.ly_bill_reminder(org_id uuid not null references public.ly_bill_subscription(org_id),deadline timestamptz not null,rooms integer not null,amount bigint not null,created_at timestamptz not null default now(),state text not null default 'prepared' check(state in ('prepared','sent','read','cancelled')),primary key(org_id,deadline));
create table public.ly_bill_referral_code(org_id uuid primary key references public.ly_bill_subscription(org_id),code text not null unique check(code ~ '^LYR-[A-F0-9]{24}$'),revoked boolean not null default false);
create table public.ly_bill_referral(child_org uuid primary key references public.ly_bill_subscription(org_id),parent_org uuid not null references public.ly_bill_referral_code(org_id),attached_at timestamptz not null default now(),qualified_at timestamptz,review_reason text check(review_reason in ('duplicate_name','duplicate_payer')),invalidated_at timestamptz,first_intent uuid unique references public.ly_bill_intent(id),check(child_org<>parent_org));
create table public.ly_bill_reward(parent_org uuid not null references public.ly_bill_referral_code(org_id),wave integer not null check(wave>0),child_orgs uuid[] not null,earned_at timestamptz not null default now(),applied_at timestamptz,state text not null default 'earned' check(state in ('earned','applied','review')),primary key(parent_org,wave),check(cardinality(child_orgs)=3));
create table public.ly_bill_listing(id uuid primary key,org_id uuid not null references public.ly_bill_subscription(org_id),partner boolean not null default true,publication_state text not null check(publication_state in ('draft','published','withdrawn','occupied','rejected')),expires_at timestamptz);
do $$declare t text;begin foreach t in array array['ly_bill_subscription','ly_bill_quantity_history','ly_bill_intent','ly_bill_payment','ly_bill_period','ly_bill_reminder','ly_bill_referral_code','ly_bill_referral','ly_bill_reward','ly_bill_listing'] loop
 execute format('alter table public.%I enable row level security',t);
 execute format('revoke all on public.%I from public,anon,authenticated',t);
 execute format('grant select,insert,update on public.%I to service_role',t);
end loop;end$$;
create function public.ly_bill_active(p_org uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $$
select exists(select 1 from public.ly_bill_subscription s join public.ly_auth_orgs o on o.id=s.org_id where s.org_id=p_org and o.active and not s.administratively_suspended and s.valid_until>now())
$$;
create function public.ly_bill_owner(p_actor uuid,p_org uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $$
select exists(select 1 from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id where a.id=p_actor and a.org_id=p_org and a.role_code='owner' and a.active and o.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'])
$$;
-- Only the trusted inventory projection calls this; no client quantity setter.
create function public.ly_bill_observe_quantity(p_org uuid,p_actor uuid,p_count integer,p_expected bigint) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare s public.ly_bill_subscription%rowtype;
begin
 if p_count is null or p_count<0 or not public.ly_bill_owner(p_actor,p_org) then return false;end if;
 select * into s from public.ly_bill_subscription where org_id=p_org for update;
 if not found or s.quantity_revision<>p_expected then return false;end if;
 if s.room_count=p_count then return true;end if;
 update public.ly_bill_subscription set room_count=p_count,quantity_revision=quantity_revision+1 where org_id=p_org;
 insert into public.ly_bill_quantity_history(org_id,old_count,new_count,actor,revision) values(p_org,s.room_count,p_count,p_actor,s.quantity_revision+1);
 return true;
end$$;
create function public.ly_bill_quote(p_actor uuid,p_org uuid,p_cadence text,p_channel text,p_request uuid) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare s public.ly_bill_subscription%rowtype; existing public.ly_bill_intent%rowtype; out_id uuid;
begin
 if not public.ly_bill_owner(p_actor,p_org) or p_cadence not in ('monthly','annual') or p_channel not in ('mtn_momo','orange_money') or p_request is null then return null;end if;
 select * into s from public.ly_bill_subscription where org_id=p_org for update;
 if not found or s.room_count<1 or s.administratively_suspended or p_cadence='annual' and not s.annual_eligible then return null;end if;
 select * into existing from public.ly_bill_intent where org_id=p_org and request_id=p_request;
 if found then if existing.cadence=p_cadence and existing.channel=p_channel then return existing.id;else return null;end if;end if;
 -- An unresolved mid-period change cannot silently become an automatic charge.
 if s.valid_until>now() and s.paid_rooms<>s.room_count then return null;end if;
 insert into public.ly_bill_intent(org_id,actor,request_id,rooms,unit_price,cadence,amount,quantity_revision,channel) values(p_org,p_actor,p_request,s.room_count,1000,p_cadence,s.room_count::bigint*1000*case when p_cadence='annual' then 10 else 1 end,s.quantity_revision,p_channel) returning id into out_id;
 return out_id;
end$$;
create function public.ly_bill_attach(p_actor uuid,p_org uuid,p_code text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare parent uuid;
begin
 if not public.ly_bill_owner(p_actor,p_org) then return false;end if;
 perform pg_advisory_xact_lock(237,2202);
 select org_id into parent from public.ly_bill_referral_code where code=upper(trim(p_code)) and not revoked;
 if parent is null or parent=p_org or not public.ly_bill_active(parent) or exists(select 1 from public.ly_bill_payment p join public.ly_bill_intent i on i.id=p.intent_id where i.org_id=p_org) or exists(select 1 from public.ly_bill_referral where child_org=p_org) then return false;end if;
 insert into public.ly_bill_referral(child_org,parent_org) values(p_org,parent);return true;
end$$;
create function public.ly_bill_referral_get(p_actor uuid,p_org uuid) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare c text;
begin
 if not public.ly_bill_owner(p_actor,p_org) or not public.ly_bill_active(p_org) then return null;end if;
 insert into public.ly_bill_referral_code(org_id,code) values(p_org,'LYR-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,24))) on conflict(org_id) do nothing;
 select code into c from public.ly_bill_referral_code where org_id=p_org and not revoked;return c;
end$$;
-- Only called after independent authenticated credit proof and reconciliation; never a browser action.
create function public.ly_bill_confirm(p_intent uuid,p_event text,p_channel text,p_ref text,p_amount bigint) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare i public.ly_bill_intent%rowtype;s public.ly_bill_subscription%rowtype;prior public.ly_bill_payment%rowtype;start_at timestamptz;finish_at timestamptz;parent uuid;children uuid[];w integer;review text;child_name text;payer_phone text;
begin
 if p_event is null or length(p_event) not between 6 and 160 or p_ref is null or p_ref !~ '^[A-Z0-9]{6,100}$' or p_amount is null or p_amount<=0 then return false;end if;
 perform pg_advisory_xact_lock(237,2202);
 select * into prior from public.ly_bill_payment where event_id=p_event;
 if found then return prior.intent_id=p_intent and prior.channel=p_channel and prior.provider_ref=p_ref and prior.amount=p_amount and exists(select 1 from public.ly_bill_intent x where x.id=prior.intent_id and x.status='confirmed');end if;
 select * into i from public.ly_bill_intent where id=p_intent for update;
 if not found or i.status<>'pending' or i.amount<>p_amount or i.channel<>p_channel or exists(select 1 from public.ly_bill_payment where channel=p_channel and provider_ref=p_ref) then return false;end if;
 select * into s from public.ly_bill_subscription where org_id=i.org_id for update;
 if not found or s.quantity_revision<>i.quantity_revision or s.administratively_suspended then return false;end if;
 start_at=greatest(now(),coalesce(s.valid_until,now()));finish_at=((start_at at time zone 'Africa/Douala')+case when i.cadence='annual' then interval '1 year' else interval '1 month' end) at time zone 'Africa/Douala';
 insert into public.ly_bill_payment(event_id,intent_id,channel,provider_ref,amount) values(p_event,i.id,p_channel,p_ref,p_amount);
 update public.ly_bill_intent set status='confirmed' where id=i.id;
 insert into public.ly_bill_period values(i.id,i.org_id,start_at,finish_at,i.rooms,i.amount);
 update public.ly_bill_subscription set valid_until=finish_at,paid_rooms=i.rooms,cadence=i.cadence where org_id=i.org_id;
 update public.ly_bill_reminder set state='cancelled' where org_id=i.org_id and deadline<>finish_at and state in ('prepared','sent');
 update public.ly_bill_quantity_history set effective_at=start_at where org_id=i.org_id and revision=i.quantity_revision and effective_at is null;
 if (select count(*) from public.ly_bill_period where org_id=i.org_id)=1 then
  select r.parent_org into parent from public.ly_bill_referral r where r.child_org=i.org_id and r.first_intent is null;
  if parent is not null then
   select lower(regexp_replace(trim(o.name),'[^[:alnum:]]','','g')) into child_name from public.ly_auth_orgs o where o.id=i.org_id;
   if child_name<>'' and exists(select 1 from public.ly_auth_orgs o where o.id<>i.org_id and (o.id=parent or exists(select 1 from public.ly_bill_referral r where r.child_org=o.id and r.first_intent is not null)) and lower(regexp_replace(trim(o.name),'[^[:alnum:]]','','g'))=child_name) then review='duplicate_name';end if;
   select d.payer into payer_phone from public.ly_bill_declaration d where d.intent_id=i.id;
   if payer_phone is not null and exists(select 1 from public.ly_bill_declaration d join public.ly_bill_intent x on x.id=d.intent_id where d.payer=payer_phone and x.org_id<>i.org_id and x.status='confirmed' and (x.org_id=parent or exists(select 1 from public.ly_bill_referral r where r.child_org=x.org_id and r.first_intent=x.id))) then review='duplicate_payer';end if;
   update public.ly_bill_referral set qualified_at=case when review is null then now() else null end,first_intent=i.id,review_reason=review where child_org=i.org_id;
   if review is null then
    select array_agg(child_org order by qualified_at,child_org) into children from (select r.child_org,r.qualified_at from public.ly_bill_referral r where r.parent_org=parent and r.qualified_at is not null and r.invalidated_at is null and not exists(select 1 from public.ly_bill_reward rw where rw.parent_org=parent and r.child_org=any(rw.child_orgs)) order by r.qualified_at,r.child_org limit 3) eligible;
    if cardinality(children)=3 then
     select coalesce(max(wave),0)+1 into w from public.ly_bill_reward where parent_org=parent;
     insert into public.ly_bill_reward(parent_org,wave,child_orgs) values(parent,w,children);
    end if;
   end if;
  end if;
 end if;
 return true;
end$$;
create function public.ly_bill_apply_rewards(p_org uuid) returns integer language plpgsql security invoker set search_path=pg_catalog,public as $$
declare r record; until_at timestamptz; n integer:=0;
begin
 perform pg_advisory_xact_lock(237,2202);
 if not public.ly_bill_active(p_org) then return 0;end if;
 select valid_until into until_at from public.ly_bill_subscription where org_id=p_org for update;
 for r in select wave from public.ly_bill_reward where parent_org=p_org and state='earned' order by wave for update loop
  until_at=((until_at at time zone 'Africa/Douala')+interval '1 month') at time zone 'Africa/Douala';
  update public.ly_bill_reward set state='applied',applied_at=now() where parent_org=p_org and wave=r.wave;n=n+1;
 end loop;
 if n>0 then update public.ly_bill_subscription set valid_until=until_at where org_id=p_org;update public.ly_bill_reminder set state='cancelled' where org_id=p_org and deadline<>until_at and state in ('prepared','sent');end if;return n;
end$$;
create function public.ly_bill_prepare_reminders() returns integer language plpgsql security invoker set search_path=pg_catalog,public as $$
declare n integer;
begin
 update public.ly_bill_reminder r set state='cancelled' where r.state in ('prepared','sent') and not exists(select 1 from public.ly_bill_subscription s join public.ly_auth_orgs o on o.id=s.org_id where s.org_id=r.org_id and o.active and not s.administratively_suspended and s.valid_until=r.deadline and s.valid_until>now());
 insert into public.ly_bill_reminder(org_id,deadline,rooms,amount) select s.org_id,s.valid_until,s.room_count,s.room_count::bigint*1000*case when s.cadence='annual' and s.annual_eligible then 10 else 1 end from public.ly_bill_subscription s join public.ly_auth_orgs o on o.id=s.org_id where o.active and s.valid_until>now() and s.valid_until<=now()+interval '72 hours' and not s.administratively_suspended on conflict(org_id,deadline) do update set state='prepared',rooms=excluded.rooms,amount=excluded.amount where ly_bill_reminder.state='cancelled';
 get diagnostics n=row_count;return n;
end$$;
create function public.ly_bill_listing_visible(p_id uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $$
select exists(select 1 from public.ly_bill_listing l where l.id=p_id and l.publication_state='published' and (l.expires_at is null or l.expires_at>now()) and (not l.partner or public.ly_bill_active(l.org_id)))
$$;
create function public.ly_bill_access(p_actor uuid,p_org uuid,p_action text,p_own_dossier boolean default false) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $$
select exists(select 1 from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id where a.id=p_actor and a.org_id=p_org and a.active and o.active and not a.reset_pending and not a.password_change_required and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'] and a.discovery_completed and a.tour_completed and ((a.role_code='owner' and p_action='renew') or (a.role_code in ('owner','manager','concierge') and p_action='manage' and public.ly_bill_active(p_org)) or (a.role_code='tenant' and p_own_dossier and p_action in ('read-own','report-incident'))))
$$;
do $$declare f record;begin for f in select p.oid::regprocedure as signature from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname like 'ly_bill_%' loop
 execute format('revoke all on function %s from public,anon,authenticated',f.signature);
 execute format('grant execute on function %s to service_role',f.signature);
end loop;end$$;

-- Donor NS pattern: separate declaration and independently enrolled beneficiary receiver.
create table public.ly_bill_beneficiary_device(device_id uuid not null references public.ly_auth_devices(id),channel text not null check(channel in ('mtn_momo','orange_money')),session_id uuid not null,destination text not null check(destination ~ '^6[0-9]{8}$'),active boolean not null default true,primary key(device_id,channel));
create table public.ly_bill_declaration(intent_id uuid primary key references public.ly_bill_intent(id),channel text not null,reference text not null check(reference ~ '^[A-Z0-9]{6,100}$'),payer text not null check(payer ~ '^6[0-9]{8}$'),occurred_at timestamptz not null,declared_at timestamptz not null default now(),unique(channel,reference));
create table public.ly_bill_credit(channel text not null,reference text not null,device_id uuid not null,session_id uuid not null,destination text not null,payer text not null check(payer ~ '^6[0-9]{8}$'),amount bigint not null check(amount>0),occurred_at timestamptz not null,captured_at timestamptz not null,sha256 text not null check(sha256 ~ '^[a-f0-9]{64}$'),matched_intent uuid unique references public.ly_bill_intent(id),primary key(channel,reference),foreign key(device_id,channel) references public.ly_bill_beneficiary_device(device_id,channel));
do $$declare t text;begin foreach t in array array['ly_bill_beneficiary_device','ly_bill_declaration','ly_bill_credit'] loop
 execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update on public.%I to service_role',t);
end loop;end$$;
create function public.ly_bill_try_match(p_channel text,p_ref text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare c public.ly_bill_credit%rowtype; d public.ly_bill_declaration%rowtype; i public.ly_bill_intent%rowtype;
begin
 perform pg_advisory_xact_lock(237,2202);
 select * into c from public.ly_bill_credit where channel=p_channel and reference=p_ref for update;
 if not found then return false;end if;
 select * into d from public.ly_bill_declaration where channel=p_channel and reference=p_ref;
 if not found then return false;end if;
 if c.matched_intent is not null then return c.matched_intent=d.intent_id and exists(select 1 from public.ly_bill_intent x where x.id=d.intent_id and x.status='confirmed');end if;
 select * into i from public.ly_bill_intent where id=d.intent_id;
 if not found or i.status<>'pending' or i.amount<>c.amount or i.channel<>c.channel or d.payer<>c.payer or c.occurred_at not between d.occurred_at-interval '15 minutes' and d.occurred_at+interval '30 minutes' or c.captured_at not between i.created_at-interval '5 minutes' and d.declared_at+interval '24 hours' then return false;end if;
 if not exists(select 1 from public.ly_bill_beneficiary_device bd join public.ly_auth_devices ad on ad.id=bd.device_id join public.ly_auth_accounts a on a.id=ad.account_id join public.ly_auth_operators op on op.account_id=a.id where bd.device_id=c.device_id and bd.channel=c.channel and bd.destination=c.destination and bd.session_id=c.session_id and bd.active and ad.session_id=c.session_id and not ad.revoked and a.active and a.role_code='support' and op.active and a.id<>i.actor) then return false;end if;
 if not public.ly_bill_confirm(i.id,'sms:'||c.channel||':'||c.reference,c.channel,c.reference,c.amount) then return false;end if;
 update public.ly_bill_credit set matched_intent=i.id where channel=p_channel and reference=p_ref;
 perform public.ly_bill_apply_rewards(i.org_id);
 perform public.ly_bill_apply_rewards(r.parent_org) from public.ly_bill_referral r where r.child_org=i.org_id and r.qualified_at is not null and r.invalidated_at is null;
 return true;
end$$;
create function public.ly_bill_declare(p_actor uuid,p_org uuid,p_intent uuid,p_ref text,p_payer text,p_occurred timestamptz) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare i public.ly_bill_intent%rowtype;d public.ly_bill_declaration%rowtype;
begin
 if not public.ly_bill_owner(p_actor,p_org) or p_ref !~ '^[A-Z0-9]{6,100}$' or p_payer !~ '^6[0-9]{8}$' or p_occurred is null or p_occurred>now()+interval '5 minutes' or p_occurred<now()-interval '24 hours' then return 'denied';end if;
 perform pg_advisory_xact_lock(237,2202);
 select * into i from public.ly_bill_intent where id=p_intent and org_id=p_org for update;
 if not found or i.status not in ('pending','confirmed') or p_occurred<i.created_at-interval '5 minutes' then return 'denied';end if;
 select * into d from public.ly_bill_declaration where intent_id=i.id;
 if found then if d.reference<>p_ref or d.payer<>p_payer or d.occurred_at<>p_occurred then return 'denied';end if;else
 if i.status<>'pending' or exists(select 1 from public.ly_bill_declaration where channel=i.channel and reference=p_ref) then return 'denied';end if;
 insert into public.ly_bill_declaration(intent_id,channel,reference,payer,occurred_at) values(i.id,i.channel,p_ref,p_payer,p_occurred);end if;
 return case when public.ly_bill_try_match(i.channel,p_ref) then 'confirmed' else 'pending' end;
end$$;
create function public.ly_bill_ingest_credit(p_device uuid,p_actor uuid,p_session uuid,p_channel text,p_ref text,p_destination text,p_amount bigint,p_payer text,p_occurred timestamptz,p_captured timestamptz,p_sha text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare c public.ly_bill_credit%rowtype;
begin
 if p_ref !~ '^[A-Z0-9]{6,100}$' or p_payer !~ '^6[0-9]{8}$' or p_sha !~ '^[a-f0-9]{64}$' or p_amount is null or p_amount<=0 or p_occurred is null or p_captured is null or p_captured>now()+interval '5 minutes' or p_captured<now()-interval '24 hours' or p_occurred>p_captured+interval '5 minutes' or p_occurred<p_captured-interval '24 hours' then return 'denied';end if;
 if not exists(select 1 from public.ly_bill_beneficiary_device bd join public.ly_auth_devices ad on ad.id=bd.device_id join public.ly_auth_accounts a on a.id=ad.account_id join public.ly_auth_operators op on op.account_id=a.id where bd.device_id=p_device and bd.channel=p_channel and bd.destination=p_destination and bd.session_id=p_session and bd.active and ad.account_id=p_actor and ad.session_id=p_session and not ad.revoked and a.active and a.role_code='support' and op.active) then return 'denied';end if;
 perform pg_advisory_xact_lock(237,2202);
 insert into public.ly_bill_credit(channel,reference,device_id,session_id,destination,payer,amount,occurred_at,captured_at,sha256) values(p_channel,p_ref,p_device,p_session,p_destination,p_payer,p_amount,p_occurred,p_captured,p_sha) on conflict do nothing;
 select * into c from public.ly_bill_credit where channel=p_channel and reference=p_ref;
 if c.device_id<>p_device or c.session_id<>p_session or c.destination<>p_destination or c.payer<>p_payer or c.amount<>p_amount or c.occurred_at<>p_occurred or c.sha256<>p_sha then return 'denied';end if;
 return case when public.ly_bill_try_match(p_channel,p_ref) then 'confirmed' else 'pending' end;
end$$;
revoke all on function public.ly_bill_try_match(text,text),public.ly_bill_declare(uuid,uuid,uuid,text,text,timestamptz),public.ly_bill_ingest_credit(uuid,uuid,uuid,text,text,text,bigint,text,timestamptz,timestamptz,text) from public,anon,authenticated;
grant execute on function public.ly_bill_try_match(text,text),public.ly_bill_declare(uuid,uuid,uuid,text,text,timestamptz),public.ly_bill_ingest_credit(uuid,uuid,uuid,text,text,text,bigint,text,timestamptz,timestamptz,text) to service_role;
-- Durable in-app reminder inbox: sent means exposed to the authorized owner, read is explicit.
create function public.ly_bill_reminder_inbox(p_actor uuid,p_org uuid) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare result jsonb;
begin
 if not public.ly_bill_owner(p_actor,p_org) then return '[]'::jsonb;end if;
 update public.ly_bill_reminder r set state='cancelled' where r.org_id=p_org and r.state in ('prepared','sent') and not exists(select 1 from public.ly_bill_subscription s where s.org_id=p_org and not s.administratively_suspended and s.valid_until=r.deadline and s.valid_until>now());
 insert into public.ly_bill_reminder(org_id,deadline,rooms,amount) select org_id,valid_until,room_count,room_count::bigint*1000*case when cadence='annual' and annual_eligible then 10 else 1 end from public.ly_bill_subscription where org_id=p_org and valid_until>now() and valid_until<=now()+interval '72 hours' and not administratively_suspended on conflict(org_id,deadline) do update set state='prepared',rooms=excluded.rooms,amount=excluded.amount where ly_bill_reminder.state='cancelled';
 update public.ly_bill_reminder set state='sent' where org_id=p_org and state='prepared' and deadline>now() and exists(select 1 from public.ly_bill_subscription s where s.org_id=p_org and s.valid_until=deadline and not s.administratively_suspended);
 select coalesce(jsonb_agg(to_jsonb(x) order by x.deadline desc),'[]'::jsonb) into result from (select deadline,rooms,amount,state from public.ly_bill_reminder where org_id=p_org and state in ('sent','read') order by deadline desc limit 24)x;
 return result;
end$$;
create function public.ly_bill_reminder_read(p_actor uuid,p_org uuid,p_deadline timestamptz) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
begin
 if not public.ly_bill_owner(p_actor,p_org) then return false;end if;
 update public.ly_bill_reminder r set state='read' where r.org_id=p_org and r.deadline=p_deadline and r.state in ('sent','read') and exists(select 1 from public.ly_bill_subscription s where s.org_id=p_org and not s.administratively_suspended and s.valid_until=r.deadline and s.valid_until>now());
 return found;
end$$;
-- Record a verified full refund; not a provider refund command. Preserve every prior event.
create table public.ly_bill_refund_event(event_id text primary key,intent_id uuid not null unique references public.ly_bill_intent(id),provider_ref text not null,recorded_at timestamptz not null default now());
create table public.ly_bill_reward_adjustment(refund_event text not null references public.ly_bill_refund_event(event_id),parent_org uuid not null,wave integer not null,prior_state text not null check(prior_state in ('earned','applied','review')),created_at timestamptz not null default now(),primary key(refund_event,parent_org,wave),foreign key(parent_org,wave) references public.ly_bill_reward(parent_org,wave));
alter table public.ly_bill_refund_event enable row level security;
alter table public.ly_bill_reward_adjustment enable row level security;
revoke all on public.ly_bill_refund_event,public.ly_bill_reward_adjustment from public,anon,authenticated;
grant select,insert on public.ly_bill_refund_event,public.ly_bill_reward_adjustment to service_role;
create function public.ly_bill_record_refund(p_intent uuid,p_event text,p_ref text,p_amount bigint) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare i public.ly_bill_intent%rowtype;payment public.ly_bill_payment%rowtype;prior public.ly_bill_refund_event%rowtype;r record;
begin
 if p_event is null or length(p_event) not between 6 and 160 or p_ref is null or p_ref !~ '^[A-Z0-9]{6,100}$' or p_amount is null or p_amount<=0 then return false;end if;
 perform pg_advisory_xact_lock(237,2202);
 select * into payment from public.ly_bill_payment where intent_id=p_intent;
 if not found or payment.amount<>p_amount then return false;end if;
 select * into prior from public.ly_bill_refund_event where event_id=p_event;
 if found then return prior.intent_id=p_intent and prior.provider_ref=p_ref;end if;
 select * into i from public.ly_bill_intent where id=p_intent for update;
 if not found or i.status<>'confirmed' or exists(select 1 from public.ly_bill_refund_event where intent_id=p_intent) then return false;end if;
 insert into public.ly_bill_refund_event(event_id,intent_id,provider_ref) values(p_event,p_intent,p_ref);
 update public.ly_bill_intent set status='refunded' where id=p_intent;
 update public.ly_bill_referral set invalidated_at=now() where first_intent=p_intent and invalidated_at is null;
 for r in select rw.parent_org,rw.wave,rw.state from public.ly_bill_reward rw where i.org_id=any(rw.child_orgs) and exists(select 1 from public.ly_bill_referral f where f.child_org=i.org_id and f.first_intent=p_intent) for update loop
  insert into public.ly_bill_reward_adjustment(refund_event,parent_org,wave,prior_state) values(p_event,r.parent_org,r.wave,r.state);
  update public.ly_bill_reward set state='review' where parent_org=r.parent_org and wave=r.wave;
 end loop;
 -- No automatic retrospective deduction of service already used: explicit administrative reconciliation required.
 return true;
end$$;
revoke all on function public.ly_bill_reminder_inbox(uuid,uuid),public.ly_bill_reminder_read(uuid,uuid,timestamptz),public.ly_bill_record_refund(uuid,text,text,bigint) from public,anon,authenticated;
grant execute on function public.ly_bill_reminder_inbox(uuid,uuid),public.ly_bill_reminder_read(uuid,uuid,timestamptz),public.ly_bill_record_refund(uuid,text,text,bigint) to service_role;


-- Source 71264df36d23806cc55e46e47427264d3a2126b3: n3/schema.sql

create table public.ly_sync_receipt (
 org_id uuid not null references public.ly_auth_orgs(id),
 member_id uuid not null references public.ly_auth_accounts(id),
 device_id uuid not null references public.ly_auth_devices(id),
 event_id uuid not null,
 deadline timestamptz not null,
 state text not null check(state in ('acknowledged','rejected')),
 created_at timestamptz not null default now(),
 primary key(org_id,member_id,device_id,event_id)
);
alter table public.ly_sync_receipt enable row level security;
revoke all on public.ly_sync_receipt from public,anon,authenticated;
grant select,insert on public.ly_sync_receipt to service_role;
create function public.ly_sync_reminder_read(p_actor uuid,p_org uuid,p_device uuid,p_event uuid,p_deadline timestamptz) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $ly$
declare previous public.ly_sync_receipt%rowtype; outcome text;
begin
 if p_event is null or p_deadline is null or not public.ly_bill_owner(p_actor,p_org) or not exists(select 1 from public.ly_auth_devices where id=p_device and account_id=p_actor and not revoked) then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended(p_device::text||':'||p_event::text,0));
 select * into previous from public.ly_sync_receipt where org_id=p_org and member_id=p_actor and device_id=p_device and event_id=p_event;
 if found then outcome=case when previous.deadline=p_deadline then previous.state else 'conflict' end;
 else
  outcome=case when public.ly_bill_reminder_read(p_actor,p_org,p_deadline) then 'acknowledged' else 'rejected' end;
  insert into public.ly_sync_receipt(org_id,member_id,device_id,event_id,deadline,state) values(p_org,p_actor,p_device,p_event,p_deadline,outcome);
 end if;
 return jsonb_build_object('app_id','LOYABLE','event_id',p_event,'organization_id',p_org,'member_id',p_actor,'device_id',p_device,'state',outcome);
end
$ly$;
revoke all on function public.ly_sync_reminder_read(uuid,uuid,uuid,uuid,timestamptz) from public,anon,authenticated;
grant execute on function public.ly_sync_reminder_read(uuid,uuid,uuid,uuid,timestamptz) to service_role;


-- Source 71264df36d23806cc55e46e47427264d3a2126b3: n4/schema.sql

-- N4 uses existing LOYABLE sites as property locations and existing personal tenant memberships.
create table public.ly_property_unit(id uuid primary key,org_id uuid not null,site_id uuid not null,label text not null check(length(trim(label)) between 1 and 120),created_at timestamptz not null default now(),unique(id,org_id),unique(org_id,site_id,label),foreign key(site_id,org_id) references public.ly_auth_sites(id,org_id));
create table public.ly_property_unit_photo(id uuid primary key,org_id uuid not null,unit_id uuid not null,uploaded_by uuid not null references public.ly_auth_accounts(id),mime text not null check(mime in ('image/jpeg','image/png')),byte_count integer not null check(byte_count between 1 and 2097152),sha256 text not null check(length(sha256)=64 and sha256 !~ '[^0-9a-f]'),created_at timestamptz not null default now(),foreign key(unit_id,org_id) references public.ly_property_unit(id,org_id));
create table public.ly_property_month_target(id uuid primary key,org_id uuid not null references public.ly_auth_orgs(id),month date not null check(extract(day from month)=1),rent_target bigint not null check(rent_target between 0 and 1000000000000),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now());
create index ly_property_month_target_latest on public.ly_property_month_target(org_id,month,created_at desc,id desc);
create table public.ly_property_building(id uuid primary key,org_id uuid not null,site_id uuid not null,name text not null check(length(trim(name)) between 2 and 120),address text not null default '' check(length(address)<=250),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),unique(id,org_id),foreign key(site_id,org_id) references public.ly_auth_sites(id,org_id),unique(org_id,site_id,name));
create table public.ly_property_unit_profile(id uuid primary key,org_id uuid not null,unit_id uuid not null,building_id uuid,address text not null check(length(address)<=250),property_type text not null check(length(property_type)<=80),room_count integer check(room_count between 0 and 1000),equipment text not null check(length(equipment)<=1000),neighborhood text not null default '' check(length(neighborhood)<=120),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(unit_id,org_id) references public.ly_property_unit(id,org_id),foreign key(building_id,org_id) references public.ly_property_building(id,org_id));
create index ly_property_unit_profile_latest on public.ly_property_unit_profile(unit_id,created_at desc,id desc);
create table public.ly_property_principal(id uuid primary key,org_id uuid not null references public.ly_auth_orgs(id),name text not null check(length(trim(name)) between 2 and 120),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),unique(id,org_id));
create unique index ly_property_principal_name on public.ly_property_principal(org_id,lower(trim(name)));
create table public.ly_property_commission_agreement(id uuid primary key,org_id uuid not null,principal_id uuid not null,month date not null check(extract(day from month)=1),basis text not null check(basis in ('fixed','cash_rent')),value bigint not null check((basis='fixed' and value between 0 and 1000000000) or (basis='cash_rent' and value between 0 and 10000)),contract_reference text not null check(length(trim(contract_reference)) between 5 and 160),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(principal_id,org_id) references public.ly_property_principal(id,org_id),unique(principal_id,month));
create table public.ly_property_principal_assignment(id uuid primary key,org_id uuid not null,unit_id uuid not null,principal_id uuid not null,effective_month date not null check(extract(day from effective_month)=1),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(unit_id,org_id) references public.ly_property_unit(id,org_id),foreign key(principal_id,org_id) references public.ly_property_principal(id,org_id),unique(unit_id,effective_month));
create table public.ly_property_lease(id uuid primary key,org_id uuid not null,unit_id uuid not null,membership_id uuid not null references public.ly_auth_tenant_memberships(id),starts_on date not null,ends_on date not null,monthly_rent bigint not null check(monthly_rent between 1 and 1000000000),created_at timestamptz not null default now(),unique(id,org_id),foreign key(unit_id,org_id) references public.ly_property_unit(id,org_id),check(ends_on>=starts_on));
create table public.ly_property_due(id uuid primary key,org_id uuid not null,lease_id uuid not null,due_on date not null,amount bigint not null check(amount between 1 and 1000000000),unique(lease_id,due_on),unique(id,org_id),foreign key(lease_id,org_id) references public.ly_property_lease(id,org_id));
alter table public.ly_property_due add column kind text not null default 'rent' check(kind in ('rent','opening_arrears')),add column evidence_note text check((kind='rent' and evidence_note is null) or (kind='opening_arrears' and length(trim(evidence_note)) between 10 and 500));
create table public.ly_property_payment(id uuid primary key,org_id uuid not null,due_id uuid not null,amount bigint not null check(amount between 1 and 1000000000),channel text not null check(channel in ('cash','mtn_momo','orange_money')),reference text not null check(length(trim(reference)) between 1 and 120),confirmed_by uuid not null references public.ly_auth_accounts(id),confirmed_at timestamptz not null default now(),unique(org_id,channel,reference),foreign key(due_id,org_id) references public.ly_property_due(id,org_id));
create table public.ly_property_receipt(id uuid primary key references public.ly_property_payment(id),org_id uuid not null,tenant_id uuid not null references public.ly_auth_accounts(id),lookup_id uuid not null unique default gen_random_uuid(),snapshot jsonb not null,issued_at timestamptz not null default now());
create table public.ly_property_quittance(id uuid primary key references public.ly_property_due(id),org_id uuid not null,tenant_id uuid not null references public.ly_auth_accounts(id),lookup_id uuid not null unique default gen_random_uuid(),snapshot jsonb not null,issued_at timestamptz not null default now());
create table public.ly_property_charge(id uuid primary key,org_id uuid not null,unit_id uuid not null,kind text not null check(kind in ('quote','expense')),description text not null check(length(trim(description)) between 3 and 160),occurred_on date not null,amount bigint not null check(amount between 1 and 1000000000),quote_id uuid references public.ly_property_charge(id),reference text not null check(length(trim(reference)) between 3 and 120),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(unit_id,org_id) references public.ly_property_unit(id,org_id),unique(org_id,kind,reference),check(kind='expense' or quote_id is null));
alter table public.ly_property_charge add column category text not null default '' check(length(category)<=80),add column provider_name text not null default '' check(length(provider_name)<=120);
create table public.ly_property_deposit(id uuid primary key,org_id uuid not null,lease_id uuid not null,kind text not null check(kind in ('received','returned','retained')),amount bigint not null check(amount between 1 and 1000000000),occurred_on date not null,reference text not null check(length(trim(reference)) between 3 and 120),justification text not null check(length(trim(justification)) between 10 and 500),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(lease_id,org_id) references public.ly_property_lease(id,org_id),unique(org_id,reference));
create table public.ly_property_deposit_receipt(id uuid primary key references public.ly_property_deposit(id),org_id uuid not null,tenant_id uuid not null references public.ly_auth_accounts(id),lookup_id uuid not null unique default gen_random_uuid(),snapshot jsonb not null,issued_at timestamptz not null default now());
create table public.ly_property_finance_receipt(source_id uuid not null,kind text not null check(kind in ('advance','advance_refund','rebill')),org_id uuid not null,tenant_id uuid not null references public.ly_auth_accounts(id),lookup_id uuid not null unique default gen_random_uuid(),snapshot jsonb not null,issued_at timestamptz not null default now(),primary key(kind,source_id));
create table public.ly_property_tenant_contact(
 membership_id uuid primary key references public.ly_auth_tenant_memberships(id),org_id uuid not null references public.ly_auth_orgs(id),
 phone text not null default '' check(phone='' or phone ~ '^[+]?[0-9]{7,15}$'),
 email text not null default '' check(length(email)<=254 and (email='' or email ~ '^[^[:space:]@]+@[^[:space:]@]+[.][^[:space:]@]+$')),civilite text not null default '' check(civilite in ('','m','mme','mlle')),
 contact_name text not null default '' check(length(contact_name)<=120),
 contact_phone text not null default '' check(contact_phone='' or contact_phone ~ '^[+]?[0-9]{7,15}$'),
 updated_by uuid not null references public.ly_auth_accounts(id),updated_at timestamptz not null default now(),
 check((contact_name='')=(contact_phone='')));
create table public.ly_property_event(org_id uuid not null,actor uuid not null,device uuid not null,event_id uuid not null,operation text not null,input jsonb not null,result jsonb not null,created_at timestamptz not null default now(),primary key(org_id,actor,device,event_id));
do $ly$declare t text;begin foreach t in array array['ly_property_unit','ly_property_unit_photo','ly_property_month_target','ly_property_building','ly_property_unit_profile','ly_property_principal','ly_property_commission_agreement','ly_property_principal_assignment','ly_property_lease','ly_property_due','ly_property_payment','ly_property_receipt','ly_property_quittance','ly_property_charge','ly_property_deposit','ly_property_deposit_receipt','ly_property_finance_receipt','ly_property_tenant_contact','ly_property_event'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert on public.%I to service_role',t);end loop;end$ly$;
grant update(label) on public.ly_property_unit to service_role;
grant update(phone,email,civilite,contact_name,contact_phone,updated_by,updated_at) on public.ly_property_tenant_contact to service_role;
create function public.ly_property_workspace(p_actor uuid,p_org uuid,p_device uuid,p_operation text,p_input jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $ly$
declare eid uuid; old public.ly_property_event%rowtype; u public.ly_property_unit%rowtype; l public.ly_property_lease%rowtype; d public.ly_property_due%rowtype; m public.ly_auth_tenant_memberships%rowtype; revision bigint; prior_count integer; total bigint; rent bigint; vdate date; enddate date; site uuid; label text; result jsonb; amt bigint; channel text; ref text; receipt jsonb; previous_balance bigint; due_balance bigint; daynum integer; month_start date; month_end date; generated integer:=0; candidate date; vkind text; vnote text; vquote uuid; event_input jsonb; phone_value text; contact_value text; contact_phone_value text;
begin
 if not (public.ly_bill_owner(p_actor,p_org) or public.ly_arch_manager_operation(p_actor,p_org,p_operation,p_input)) or not public.ly_bill_active(p_org) or not exists(select 1 from public.ly_auth_devices where id=p_device and account_id=p_actor and not revoked) or jsonb_typeof(p_input)<>'object' then return null;end if;
 if p_operation='list' then
 return jsonb_build_object('ok',true,'data',jsonb_build_object(
 'architecture',(select jsonb_build_object('multi_owner',ac.multi_owner,'multi_associate',ac.multi_associate,'multisite',ac.multisite) from public.ly_architecture ac where ac.org_id=p_org),
 'sites',coalesce((select jsonb_agg(jsonb_build_object('id',id,'name',name) order by name) from public.ly_auth_sites where org_id=p_org and active),'[]'::jsonb),
 'buildings',coalesce((select jsonb_agg(jsonb_build_object('id',b.id,'site_id',b.site_id,'name',b.name,'address',b.address) order by b.name,b.id) from public.ly_property_building b where b.org_id=p_org),'[]'::jsonb),
 'unit_photos',coalesce((select jsonb_agg(jsonb_build_object('id',p.id,'unit_id',p.unit_id,'mime',p.mime,'byte_count',p.byte_count,'created_at',p.created_at) order by p.created_at,p.id) from public.ly_property_unit_photo p where p.org_id=p_org),'[]'::jsonb),
 'unit_profile_history',coalesce((select jsonb_agg(jsonb_build_object('id',p.id,'unit_id',p.unit_id,'building_id',p.building_id,'address',p.address,'property_type',p.property_type,'room_count',p.room_count,'equipment',p.equipment,'neighborhood',p.neighborhood,'created_at',p.created_at) order by p.created_at desc,p.id desc) from public.ly_property_unit_profile p where p.org_id=p_org),'[]'::jsonb),
 'month_targets',coalesce((select jsonb_agg(to_jsonb(p) order by p.month) from (select distinct on (x.month) x.month,x.rent_target from public.ly_property_month_target x where x.org_id=p_org order by x.month,x.created_at desc,x.id desc)p),'[]'::jsonb),
 'unit_profiles',coalesce((select jsonb_agg(to_jsonb(p) order by p.unit_id) from (select distinct on (x.unit_id) x.unit_id,x.building_id,x.address,x.property_type,x.room_count,x.equipment,x.neighborhood from public.ly_property_unit_profile x where x.org_id=p_org order by x.unit_id,x.created_at desc,x.id desc)p),'[]'::jsonb),
 'principals',coalesce((select jsonb_agg(jsonb_build_object('id',p.id,'name',p.name) order by p.name,p.id) from public.ly_property_principal p where p.org_id=p_org),'[]'::jsonb),
 'commission_agreements',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'principal_id',c.principal_id,'month',c.month,'basis',c.basis,'value',c.value,'contract_reference',c.contract_reference) order by c.month,c.id) from public.ly_property_commission_agreement c where c.org_id=p_org),'[]'::jsonb),
 'principal_assignments',coalesce((select jsonb_agg(jsonb_build_object('id',p.id,'unit_id',p.unit_id,'principal_id',p.principal_id,'effective_month',p.effective_month) order by p.effective_month,p.id) from public.ly_property_principal_assignment p where p.org_id=p_org),'[]'::jsonb),
 'memberships',coalesce((select jsonb_agg(jsonb_build_object('id',tm.id,'site_id',tm.site_id,'name',a.display_name) order by a.display_name) from public.ly_auth_tenant_memberships tm join public.ly_auth_accounts a on a.id=tm.tenant_id where tm.landlord_org_id=p_org and tm.state='active' and a.active),'[]'::jsonb),
 'tenant_directory',coalesce((select jsonb_agg(jsonb_build_object('id',tm.id,'site_id',tm.site_id,'name',a.display_name,'state',tm.state,
 'phone',case when tm.state='active' and a.active then coalesce(tc.phone,'') else '' end,
 'email',case when tm.state='active' and a.active then coalesce(tc.email,'') else '' end,
 'civilite',case when tm.state='active' and a.active then coalesce(tc.civilite,'') else '' end,
 'contact_name',case when tm.state='active' and a.active then coalesce(tc.contact_name,'') else '' end,
 'contact_phone',case when tm.state='active' and a.active then coalesce(tc.contact_phone,'') else '' end,
 'editable',tm.state='active' and a.active) order by a.display_name,tm.id)
 from public.ly_auth_tenant_memberships tm join public.ly_auth_accounts a on a.id=tm.tenant_id
 left join public.ly_property_tenant_contact tc on tc.membership_id=tm.id and tc.org_id=tm.landlord_org_id
 where tm.landlord_org_id=p_org and ((tm.state='active' and a.active) or exists(select 1 from public.ly_property_lease pl where pl.org_id=p_org and pl.membership_id=tm.id))),'[]'::jsonb),
 'units',coalesce((select jsonb_agg(to_jsonb(x) order by x.label) from (select pu.id,pu.site_id,pu.label from public.ly_property_unit pu where pu.org_id=p_org)x),'[]'::jsonb),
 'leases',coalesce((select jsonb_agg(to_jsonb(x) order by x.starts_on) from (select id,unit_id,membership_id,starts_on,ends_on,monthly_rent from public.ly_property_lease where org_id=p_org)x),'[]'::jsonb),
 'dues',coalesce((select jsonb_agg(to_jsonb(x) order by x.due_on) from (select z.id,z.lease_id,z.due_on,z.amount,z.kind,z.amount-coalesce(sum(p.amount),0) as balance from public.ly_property_due z left join public.ly_property_payment p on p.due_id=z.id and p.org_id=z.org_id where z.org_id=p_org group by z.id)x),'[]'::jsonb),
 'payments',coalesce((select jsonb_agg(to_jsonb(x) order by x.confirmed_at) from (select pp.id,pp.due_id,pp.amount,pp.channel,pp.reference,pp.confirmed_at,pr.lookup_id,exists(select 1 from public.ly_property_advance_allocation aa where aa.payment_id=pp.id) as from_advance from public.ly_property_payment pp left join public.ly_property_receipt pr on pr.id=pp.id where pp.org_id=p_org)x),'[]'::jsonb),
 'advances',coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'lease_id',x.lease_id,'amount',x.amount,'confirmed_at',x.confirmed_at) order by x.confirmed_at,x.id) from public.ly_property_advance x where x.org_id=p_org),'[]'::jsonb),
 'advance_refunds',coalesce((select jsonb_agg(jsonb_build_object('id',r.id,'lease_id',a.lease_id,'amount',r.amount,'confirmed_at',r.confirmed_at) order by r.confirmed_at,r.id) from public.ly_property_advance_refund r join public.ly_property_advance a on a.id=r.advance_id where r.org_id=p_org),'[]'::jsonb),
 'rebill_collections',coalesce((select jsonb_agg(jsonb_build_object('id',r.id,'lease_id',b.lease_id,'amount',r.amount,'confirmed_at',r.confirmed_at) order by r.confirmed_at,r.id) from public.ly_property_rebill_payment r join public.ly_property_rebill b on b.id=r.rebill_id where r.org_id=p_org),'[]'::jsonb),
 'quittances',coalesce((select jsonb_agg(jsonb_build_object('id',q.id,'lookup_id',q.lookup_id,'period',q.snapshot->>'period','unit',q.snapshot->>'unit') order by q.issued_at) from public.ly_property_quittance q where q.org_id=p_org),'[]'::jsonb),
 'charges',coalesce((select jsonb_agg(to_jsonb(ch) order by ch.occurred_on,ch.id) from (select c.id,c.unit_id,c.kind,c.description,c.occurred_on,c.amount,c.reference,c.quote_id,c.category,c.provider_name from public.ly_property_charge c where c.org_id=p_org)ch),'[]'::jsonb),
 'deposits',coalesce((select jsonb_agg(to_jsonb(de) order by de.occurred_on,de.id) from (select t.id,t.lease_id,t.kind,t.amount,t.occurred_on,t.reference,t.justification,dr.lookup_id from public.ly_property_deposit t left join public.ly_property_deposit_receipt dr on dr.id=t.id where t.org_id=p_org)de),'[]'::jsonb),
 'arrears',coalesce((select jsonb_agg(to_jsonb(x) order by x.lease_id) from (select z.lease_id, sum(z.amount-coalesce((select sum(p.amount) from public.ly_property_payment p where p.due_id=z.id and p.org_id=z.org_id),0)) as outstanding from public.ly_property_due z where z.org_id=p_org and z.due_on<(now() at time zone 'Africa/Douala')::date group by z.lease_id)x where x.outstanding>0),'[]'::jsonb)));
 end if;
 eid:=(p_input->>'event_id')::uuid;if eid is null then return null;end if;
 event_input:=case when p_operation='save_tenant_contact' then jsonb_build_object('digest',encode(sha256(convert_to(p_input::text,'UTF8')),'hex')) else p_input end;
 -- One organization transaction lock serializes inventory projection, lease and balance changes.
 perform pg_advisory_xact_lock(hashtextextended('loyable-property:'||p_org::text,0));
 if not (public.ly_bill_owner(p_actor,p_org) or public.ly_arch_manager_operation(p_actor,p_org,p_operation,p_input)) then return null;end if;
 select * into old from public.ly_property_event where org_id=p_org and actor=p_actor and device=p_device and event_id=eid;
 if found then if old.operation=p_operation and old.input=event_input then return old.result;else return jsonb_build_object('ok',false,'error','event_conflict');end if;end if;
 if p_operation='save_month_target' then
  vdate:=(p_input->>'month')::date;amt:=(p_input->>'rent_target')::bigint;
  if vdate is null or extract(day from vdate)<>1 or amt is null or amt not between 0 and 1000000000000 then return null;end if;
  insert into public.ly_property_month_target(id,org_id,month,rent_target,actor) values(eid,p_org,vdate,amt,p_actor);
 elsif p_operation='create_building' then
  site:=(p_input->>'site_id')::uuid;label:=trim(p_input->>'name');vnote:=trim(coalesce(p_input->>'address',''));
  if label is null or length(label) not between 2 and 120 or length(vnote)>250 or not exists(select 1 from public.ly_auth_sites s where s.id=site and s.org_id=p_org and s.active) then return null;end if;
  insert into public.ly_property_building(id,org_id,site_id,name,address,actor) values(eid,p_org,site,label,vnote,p_actor);
 elsif p_operation='save_unit_profile' then
  select * into u from public.ly_property_unit where id=(p_input->>'unit_id')::uuid and org_id=p_org;
  if not found then return null;end if;
  vquote:=nullif(p_input->>'building_id','')::uuid;
  if vquote is not null and not exists(select 1 from public.ly_property_building b where b.id=vquote and b.org_id=p_org and b.site_id=u.site_id) then return null;end if;
  if length(coalesce(p_input->>'address',''))>250 or length(coalesce(p_input->>'property_type',''))>80 or length(coalesce(p_input->>'equipment',''))>1000 or length(coalesce(p_input->>'neighborhood',''))>120 then return null;end if;
  daynum:=nullif(p_input->>'room_count','')::integer;
  if daynum is not null and daynum not between 0 and 1000 then return null;end if;
  insert into public.ly_property_unit_profile(id,org_id,unit_id,building_id,address,property_type,room_count,equipment,neighborhood,actor) values(eid,p_org,u.id,vquote,trim(coalesce(p_input->>'address','')),trim(coalesce(p_input->>'property_type','')),daynum,trim(coalesce(p_input->>'equipment','')),coalesce(trim(p_input->>'neighborhood'),(select p.neighborhood from public.ly_property_unit_profile p where p.unit_id=u.id and p.org_id=p_org order by p.created_at desc,p.id desc limit 1),''),p_actor);
 elsif p_operation='create_principal' then
  if exists(select 1 from public.ly_architecture ac where ac.org_id=p_org and not ac.multi_owner) then return null;end if;
  label:=trim(p_input->>'name');
  if label is null or length(label) not between 2 and 120 then return null;end if;
  insert into public.ly_property_principal(id,org_id,name,actor) values(eid,p_org,label,p_actor);
 elsif p_operation='record_commission_agreement' then
  if exists(select 1 from public.ly_architecture ac where ac.org_id=p_org and not ac.multi_owner) then return null;end if;
  vquote:=(p_input->>'principal_id')::uuid;vdate:=(p_input->>'month')::date;vkind:=p_input->>'basis';amt:=(p_input->>'value')::bigint;vnote:=trim(p_input->>'contract_reference');
  if p_input->>'confirmed' is distinct from 'true' or not exists(select 1 from public.ly_property_principal p where p.id=vquote and p.org_id=p_org) or vdate is null or extract(day from vdate)<>1 or vkind is null or vkind not in ('fixed','cash_rent') or amt is null or (vkind='fixed' and amt not between 0 and 1000000000) or (vkind='cash_rent' and amt not between 0 and 10000) or vnote is null or length(vnote) not between 5 and 160 then return null;end if;
  insert into public.ly_property_commission_agreement(id,org_id,principal_id,month,basis,value,contract_reference,actor) values(eid,p_org,vquote,vdate,vkind,amt,vnote,p_actor);
 elsif p_operation='assign_principal' then
  if exists(select 1 from public.ly_architecture ac where ac.org_id=p_org and not ac.multi_owner) then return null;end if;
  select * into u from public.ly_property_unit where id=(p_input->>'unit_id')::uuid and org_id=p_org;
  if not found then return null;end if;
  vdate:=(p_input->>'effective_month')::date;
  if vdate is null or extract(day from vdate)<>1 or not exists(select 1 from public.ly_property_principal p where p.id=(p_input->>'principal_id')::uuid and p.org_id=p_org) then return null;end if;
  -- Do not rewrite previously attributed reporting periods. Initial attribution can cover historical periods.
  if exists(select 1 from public.ly_property_principal_assignment p where p.unit_id=u.id and (p.effective_month>=vdate or vdate<date_trunc('month',now() at time zone 'Africa/Douala')::date)) then return null;end if;
  insert into public.ly_property_principal_assignment(id,org_id,unit_id,principal_id,effective_month,actor) values(eid,p_org,u.id,(p_input->>'principal_id')::uuid,vdate,p_actor);
 elsif p_operation='create_unit' then
  site:=(p_input->>'site_id')::uuid;label:=trim(p_input->>'label');
  if label is null or length(label) not between 1 and 120 or not exists(select 1 from public.ly_auth_sites where id=site and org_id=p_org and active) then return null;end if;
  select quantity_revision,room_count into revision,prior_count from public.ly_bill_subscription where org_id=p_org for update;
  if not found then return null;end if;
  select count(*) into total from public.ly_property_unit where org_id=p_org;
  if total<>prior_count then return jsonb_build_object('ok',false,'error','inventory_reconciliation_required');end if;
  insert into public.ly_property_unit values(eid,p_org,site,label);
  select count(*) into total from public.ly_property_unit where org_id=p_org;
  if public.ly_bill_owner(p_actor,p_org) then
   if not public.ly_bill_observe_quantity(p_org,p_actor,total::integer,revision) then raise exception 'quantity projection failed';end if;
  else
   -- A delegated inventory write changes the observed quantity, never subscription terms or payments.
   if not public.ly_arch_manager_access(p_actor,p_org,site,'property',true,null) then raise check_violation using message='inventory delegation refused';end if;
   update public.ly_bill_subscription set room_count=total::integer,quantity_revision=revision+1 where org_id=p_org and quantity_revision=revision and room_count=prior_count;
   if not found then raise check_violation using message='quantity projection failed';end if;
   insert into public.ly_bill_quantity_history(org_id,old_count,new_count,actor,revision) values(p_org,prior_count,total::integer,p_actor,revision+1);
  end if;
 elsif p_operation='save_tenant_contact' then
  select * into m from public.ly_auth_tenant_memberships where id=(p_input->>'membership_id')::uuid and landlord_org_id=p_org and state='active' and exists(select 1 from public.ly_auth_accounts where id=tenant_id and active);
  if not found then return null;end if;
  if jsonb_typeof(p_input->'phone') is distinct from 'string' or jsonb_typeof(p_input->'contact_name') is distinct from 'string' or jsonb_typeof(p_input->'contact_phone') is distinct from 'string' then return null;end if;
  phone_value:=trim(p_input->>'phone');contact_value:=trim(p_input->>'contact_name');contact_phone_value:=trim(p_input->>'contact_phone');
  if (phone_value<>'' and phone_value !~ '^[+]?[0-9]{7,15}$') or length(contact_value)>120 or (contact_phone_value<>'' and contact_phone_value !~ '^[+]?[0-9]{7,15}$') or (contact_value='')<>(contact_phone_value='') then return null;end if;
  if (p_input ? 'email' and (jsonb_typeof(p_input->'email') is distinct from 'string' or length(trim(p_input->>'email'))>254 or (trim(p_input->>'email')<>'' and trim(p_input->>'email') !~ '^[^[:space:]@]+@[^[:space:]@]+[.][^[:space:]@]+$'))) or (p_input ? 'civilite' and (jsonb_typeof(p_input->'civilite') is distinct from 'string' or p_input->>'civilite' not in ('','m','mme','mlle'))) then return null;end if;
  insert into public.ly_property_tenant_contact(membership_id,org_id,phone,email,civilite,contact_name,contact_phone,updated_by)
   values(m.id,p_org,phone_value,trim(coalesce(p_input->>'email','')),coalesce(p_input->>'civilite',''),contact_value,contact_phone_value,p_actor)
   on conflict(membership_id) do update set phone=excluded.phone,email=case when p_input ? 'email' then excluded.email else ly_property_tenant_contact.email end,civilite=case when p_input ? 'civilite' then excluded.civilite else ly_property_tenant_contact.civilite end,contact_name=excluded.contact_name,contact_phone=excluded.contact_phone,updated_by=excluded.updated_by,updated_at=now()
   where ly_property_tenant_contact.org_id=p_org;
  if not found then return null;end if;
 elsif p_operation='rename_unit' then
  select * into u from public.ly_property_unit where id=(p_input->>'unit_id')::uuid and org_id=p_org;
  if not found then return null;end if;
  label:=trim(p_input->>'label');
  if label is null or length(label) not between 1 and 120 then return null;end if;
  if exists(select 1 from public.ly_property_unit pu where pu.org_id=p_org and pu.site_id=u.site_id and pu.label=trim(p_input->>'label') and pu.id<>u.id) then return jsonb_build_object('ok',false,'error','duplicate_unit_label');end if;
  update public.ly_property_unit set label=trim(p_input->>'label') where id=u.id and org_id=p_org;
 elsif p_operation='create_lease' then
  select * into u from public.ly_property_unit where id=(p_input->>'unit_id')::uuid and org_id=p_org;
  if not found then return null;end if;
  select * into m from public.ly_auth_tenant_memberships where id=(p_input->>'membership_id')::uuid and landlord_org_id=p_org and site_id=u.site_id and state='active' and exists(select 1 from public.ly_auth_accounts where id=tenant_id and active);
  if not found then return null;end if;
  vdate:=(p_input->>'starts_on')::date;enddate:=(p_input->>'ends_on')::date;rent:=(p_input->>'monthly_rent')::bigint;
  if vdate is null or enddate is null or enddate<vdate or rent is null or rent not between 1 and 1000000000 then return null;end if;
  if exists(select 1 from public.ly_property_lease where org_id=p_org and (unit_id=u.id or membership_id=m.id) and starts_on<=enddate and ends_on>=vdate) then return jsonb_build_object('ok',false,'error','lease_overlap');end if;
  insert into public.ly_property_lease values(eid,p_org,u.id,m.id,vdate,enddate,rent);
 elsif p_operation='create_due' then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  if not found or exists(select 1 from public.ly_property_lease_close where lease_id=l.id) then return null;end if;
  vdate:=(p_input->>'due_on')::date;
  if vdate is null or vdate<l.starts_on or vdate>l.ends_on then return null;end if;
  -- Rent amount comes only from signed lease record; no free client amount.
  if exists(select 1 from public.ly_property_due where lease_id=l.id and date_trunc('month',due_on::timestamp)=date_trunc('month',vdate::timestamp)) then return jsonb_build_object('ok',false,'error','monthly_due_exists');end if;
  insert into public.ly_property_due values(eid,p_org,l.id,vdate,l.monthly_rent);
 elsif p_operation='generate_schedule' then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  if not found or exists(select 1 from public.ly_property_lease_close where lease_id=l.id) then return null;end if;
  vdate:=(p_input->>'from')::date;enddate:=(p_input->>'through')::date;daynum:=(p_input->>'day')::integer;
  if vdate is null or enddate is null or vdate>enddate or vdate<l.starts_on or enddate>l.ends_on or enddate>vdate+interval '5 years' or daynum is null or daynum not between 1 and 31 then return null;end if;
  month_start:=date_trunc('month',vdate::timestamp)::date;
  while month_start<=enddate loop
   month_end:=(month_start+interval '1 month - 1 day')::date;
   candidate:=least(month_start+(daynum-1),month_end);
   if candidate between vdate and enddate and not exists(select 1 from public.ly_property_due z where z.lease_id=l.id and z.due_on between month_start and month_end) then
    insert into public.ly_property_due(id,org_id,lease_id,due_on,amount) values(gen_random_uuid(),p_org,l.id,candidate,l.monthly_rent);generated:=generated+1;
   end if;
   month_start:=(month_start+interval '1 month')::date;
  end loop;
 elsif p_operation='record_charge' then
  select * into u from public.ly_property_unit where id=(p_input->>'unit_id')::uuid and org_id=p_org;
  if not found then return null;end if;
  vkind:=p_input->>'kind';vnote:=trim(p_input->>'description');vdate:=(p_input->>'occurred_on')::date;amt:=(p_input->>'amount')::bigint;ref:=trim(p_input->>'reference');vquote:=nullif(p_input->>'quote_id','')::uuid;
  if vkind is null or vkind not in ('quote','expense') or vnote is null or length(vnote) not between 3 and 160 or vdate is null or amt is null or amt not between 1 and 1000000000 or ref is null or length(ref) not between 3 and 120 or (vkind='expense' and vdate>(now() at time zone 'Africa/Douala')::date) then return null;end if;
  if vquote is not null and (vkind<>'expense' or not exists(select 1 from public.ly_property_charge c where c.id=vquote and c.org_id=p_org and c.unit_id=u.id and c.kind='quote' and c.occurred_on<=vdate)) then return null;end if;
  label:=trim(coalesce(p_input->>'category',''));if length(label)>80 or length(coalesce(p_input->>'provider_name',''))>120 then return null;end if;
  insert into public.ly_property_charge(id,org_id,unit_id,kind,description,occurred_on,amount,quote_id,reference,actor,category,provider_name) values(eid,p_org,u.id,vkind,vnote,vdate,amt,vquote,ref,p_actor,label,trim(coalesce(p_input->>'provider_name','')));
 elsif p_operation='record_deposit' then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  if not found then return null;end if;
  vkind:=p_input->>'kind';vnote:=trim(p_input->>'justification');vdate:=(p_input->>'occurred_on')::date;amt:=(p_input->>'amount')::bigint;ref:=trim(p_input->>'reference');
  if vkind is null or vkind not in ('received','returned','retained') or vnote is null or length(vnote) not between 10 and 500 or vdate is null or vdate>(now() at time zone 'Africa/Douala')::date or amt is null or amt not between 1 and 1000000000 or ref is null or length(ref) not between 3 and 120 then return null;end if;
  select coalesce(sum(case when t.kind='received' then t.amount else -t.amount end),0) into total from public.ly_property_deposit t where t.org_id=p_org and t.lease_id=l.id;
  if exists(select 1 from public.ly_property_deposit t where t.org_id=p_org and t.lease_id=l.id and t.occurred_on>vdate) or (vkind<>'received' and amt>total) then return jsonb_build_object('ok',false,'error','deposit_balance_or_date');end if;
  insert into public.ly_property_deposit(id,org_id,lease_id,kind,amount,occurred_on,reference,justification,actor) values(eid,p_org,l.id,vkind,amt,vdate,ref,vnote,p_actor);
  if vkind='received' then
   insert into public.ly_property_deposit_receipt(id,org_id,tenant_id,snapshot)
   select eid,p_org,tm.tenant_id,jsonb_build_object('document_kind','deposit','number','LY-CAU-'||replace(eid::text,'-',''),'landlord',o.name,'tenant',ta.display_name,'site',ss.name,'unit',uu.label,'due_on',vdate,'period',to_char(vdate,'YYYY-MM'),'arrears',0,'rent',0,'due_balance_before',0,'total_before',amt,'paid',amt,'remaining',0,'deposit_before',total,'deposit_after',total+amt,'channel','unspecified','reference',ref,'justification',vnote,'confirmed_by',actor.display_name,'confirmed_at',dp.created_at,'template_version',1)
   from public.ly_property_deposit dp join public.ly_auth_orgs o on o.id=dp.org_id join public.ly_property_unit uu on uu.id=l.unit_id join public.ly_auth_sites ss on ss.id=uu.site_id join public.ly_auth_tenant_memberships tm on tm.id=l.membership_id join public.ly_auth_accounts ta on ta.id=tm.tenant_id join public.ly_auth_accounts actor on actor.id=p_actor where dp.id=eid;
  end if;
 elsif p_operation='import_arrears' then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  if not found then return null;end if;
  vdate:=(p_input->>'due_on')::date;amt:=(p_input->>'amount')::bigint;ref:=trim(p_input->>'evidence_note');
  if vdate is null or vdate>=l.starts_on or vdate>=(now() at time zone 'Africa/Douala')::date or amt is null or amt not between 1 and 1000000000 or ref is null or length(ref) not between 10 and 500 then return null;end if;
  if exists(select 1 from public.ly_property_due z where z.lease_id=l.id and date_trunc('month',z.due_on::timestamp)=date_trunc('month',vdate::timestamp)) then return jsonb_build_object('ok',false,'error','monthly_due_exists');end if;
  insert into public.ly_property_due(id,org_id,lease_id,due_on,amount,kind,evidence_note) values(eid,p_org,l.id,vdate,amt,'opening_arrears',ref);
 elsif p_operation='confirm_payment' then
  select * into d from public.ly_property_due where id=(p_input->>'due_id')::uuid and org_id=p_org for update;
  if not found then return null;end if;
  amt:=(p_input->>'amount')::bigint;channel:=p_input->>'channel';ref:=trim(p_input->>'reference');
  if amt is null or amt<=0 or channel is null or channel not in ('cash','mtn_momo','orange_money') or ref is null or length(ref) not between 1 and 120 then return null;end if;
  select coalesce(sum(amount),0) into total from public.ly_property_payment where due_id=d.id and org_id=p_org;
  if amt>d.amount-total then return jsonb_build_object('ok',false,'error','overpayment');end if;
  if exists(select 1 from public.ly_property_batch b where b.org_id=p_org and b.channel=p_input->>'channel' and b.reference=ref) or exists(select 1 from public.ly_property_rebill_payment p where p.org_id=p_org and p.channel=p_input->>'channel' and p.reference=ref) or exists(select 1 from public.ly_property_advance a2 where a2.org_id=p_org and a2.channel=p_input->>'channel' and a2.reference=ref) or exists(select 1 from public.ly_property_advance_refund r where r.org_id=p_org and r.channel=p_input->>'channel' and r.reference=ref) then return jsonb_build_object('ok',false,'error','duplicate_reference');end if;
  if ref like 'ADV-ALLOC-%' and not exists(select 1 from public.ly_property_advance_allocation aa join public.ly_property_advance a2 on a2.id=aa.advance_id where aa.payment_id=eid and aa.due_id=d.id and aa.amount=amt and a2.org_id=p_org and a2.lease_id=d.lease_id and a2.channel=p_input->>'channel') then return null;end if;
  due_balance:=d.amount-total;
  select * into l from public.ly_property_lease where id=d.lease_id and org_id=p_org;
  select coalesce(sum(z.amount-coalesce((select sum(p.amount) from public.ly_property_payment p where p.due_id=z.id and p.org_id=z.org_id),0)),0) into previous_balance from public.ly_property_due z where z.lease_id=l.id and z.org_id=p_org and z.due_on<d.due_on;
  insert into public.ly_property_payment(id,org_id,due_id,amount,channel,reference,confirmed_by) values(eid,p_org,d.id,amt,channel,ref,p_actor);
  select jsonb_build_object('number','LY-RCP-'||replace(eid::text,'-',''),'landlord',o.name,'tenant',a.display_name,'site',ss.name,'unit',uu.label,'due_on',d.due_on,'period',to_char(d.due_on,'YYYY-MM'),'arrears',previous_balance,'rent',case when d.kind='rent' then d.amount else 0 end,'due_kind',d.kind,'due_balance_before',due_balance,'total_before',previous_balance+due_balance,'paid',amt,'remaining',previous_balance+due_balance-amt,'channel',pp.channel,'reference',pp.reference,'confirmed_by',actor.display_name,'confirmed_at',pp.confirmed_at,'period_settled',due_balance=amt,'template_version',1) into receipt
  from public.ly_property_payment pp join public.ly_auth_orgs o on o.id=pp.org_id join public.ly_property_lease ll on ll.id=d.lease_id join public.ly_property_unit uu on uu.id=ll.unit_id join public.ly_auth_sites ss on ss.id=uu.site_id join public.ly_auth_tenant_memberships tm on tm.id=ll.membership_id join public.ly_auth_accounts a on a.id=tm.tenant_id join public.ly_auth_accounts actor on actor.id=pp.confirmed_by where pp.id=eid;
  if exists(select 1 from public.ly_property_advance_allocation aa where aa.payment_id=eid) then
   receipt:=receipt||jsonb_build_object('payment_source','advance_allocation','advance_reference',(select a2.reference from public.ly_property_advance_allocation aa join public.ly_property_advance a2 on a2.id=aa.advance_id where aa.payment_id=eid));
  end if;
  insert into public.ly_property_receipt(id,org_id,tenant_id,snapshot) select eid,p_org,tm.tenant_id,receipt from public.ly_auth_tenant_memberships tm where tm.id=l.membership_id;
  if d.kind='rent' and due_balance=amt then
   insert into public.ly_property_quittance(id,org_id,tenant_id,snapshot) select d.id,p_org,tm.tenant_id,
    receipt||jsonb_build_object('document_kind','quittance','number','LY-QT-'||replace(d.id::text,'-',''),'arrears',0,'due_balance_before',d.amount,'total_before',d.amount,'paid',d.amount,'remaining',0,'period_settled',true)
   from public.ly_auth_tenant_memberships tm where tm.id=l.membership_id;
  end if;
 else return null;end if;
 result:=jsonb_build_object('ok',true,'data',jsonb_build_object('id',eid,'generated',generated));
 insert into public.ly_property_event values(p_org,p_actor,p_device,eid,p_operation,event_input,result);
 return result;
exception when invalid_text_representation or datetime_field_overflow or invalid_datetime_format or numeric_value_out_of_range or not_null_violation or check_violation or unique_violation or foreign_key_violation then return jsonb_build_object('ok',false,'error','invalid_or_duplicate');
end$ly$;
revoke all on function public.ly_property_workspace(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_property_workspace(uuid,uuid,uuid,text,jsonb) to service_role;
-- Archive read deliberately independent of subscription validity and ended membership.
-- Access requires the original tenant account or owner of the original organization.
create function public.ly_property_receipt_read(p_actor uuid,p_org uuid,p_device uuid,p_lookup uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $ly$
 select r.snapshot||jsonb_build_object('lookup_id',r.lookup_id,'issued_at',r.issued_at) from (select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_receipt union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_quittance union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_deposit_receipt union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_finance_receipt) r
 join public.ly_auth_accounts a on a.id=p_actor and a.org_id=p_org
 join public.ly_auth_orgs o on o.id=a.org_id and o.active
 join public.ly_auth_devices d on d.id=p_device and d.account_id=a.id and not d.revoked
 where r.lookup_id=p_lookup and a.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'] and ((a.role_code='owner' and r.org_id=p_org) or (a.role_code='tenant' and r.tenant_id=p_actor));
$ly$;
revoke all on function public.ly_property_receipt_read(uuid,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.ly_property_receipt_read(uuid,uuid,uuid,uuid) to service_role;
create function public.ly_property_receipt_list(p_actor uuid,p_org uuid,p_device uuid,p_offset integer) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $ly$
 select jsonb_build_object('documents',coalesce((select jsonb_agg(to_jsonb(x) order by x.issued_at desc,x.lookup_id) from
 (select r.lookup_id,r.snapshot->>'number' as number,coalesce(r.snapshot->>'document_kind','receipt') as kind,r.snapshot->>'period' as period,r.snapshot->>'unit' as unit,r.snapshot->>'tenant' as tenant,r.issued_at from
 (select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_receipt union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_quittance union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_deposit_receipt union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_finance_receipt) r
 where (a.role_code='owner' and r.org_id=p_org) or (a.role_code='tenant' and r.tenant_id=p_actor) order by r.issued_at desc,r.lookup_id limit 50 offset p_offset)x),'[]'::jsonb))
 from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id and o.active join public.ly_auth_devices d on d.id=p_device and d.account_id=a.id and not d.revoked
 where a.id=p_actor and a.org_id=p_org and a.role_code in ('owner','tenant') and a.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'] and p_offset between 0 and 1000000;
$ly$;
revoke all on function public.ly_property_receipt_list(uuid,uuid,uuid,integer) from public,anon,authenticated;
grant execute on function public.ly_property_receipt_list(uuid,uuid,uuid,integer) to service_role;

-- N4 advanced slices: independent private metadata, declarative receipts, allocations, reminder journal, expense claims and cash export.
create table public.ly_property_expense_proof(id uuid primary key,org_id uuid not null,expense_id uuid not null references public.ly_property_charge(id),uploaded_by uuid not null references public.ly_auth_accounts(id),mime text not null check(mime in ('application/pdf','image/jpeg','image/png')),byte_count integer not null check(byte_count between 1 and 2097152),sha256 text not null check(length(sha256)=64 and sha256 !~ '[^0-9a-f]'),created_at timestamptz not null default now());
create table public.ly_property_contract(id uuid primary key,org_id uuid not null,lease_id uuid not null,uploaded_by uuid not null references public.ly_auth_accounts(id),mime text not null check(mime in ('application/pdf','image/jpeg','image/png')),byte_count integer not null check(byte_count between 1 and 2097152),sha256 text not null check(length(sha256)=64),created_at timestamptz not null default now(),foreign key(lease_id,org_id) references public.ly_property_lease(id,org_id));
create table public.ly_property_contract_revocation(contract_id uuid primary key references public.ly_property_contract(id),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now());
create table public.ly_property_declaration(id uuid primary key,org_id uuid not null,due_id uuid not null,tenant_id uuid not null references public.ly_auth_accounts(id),amount bigint not null check(amount between 1 and 1000000000),channel text not null check(channel in ('cash','mtn_momo','orange_money')),reference text not null check(length(trim(reference)) between 1 and 120),created_at timestamptz not null default now(),foreign key(due_id,org_id) references public.ly_property_due(id,org_id),unique(org_id,channel,reference));
create table public.ly_property_declaration_decision(declaration_id uuid primary key references public.ly_property_declaration(id),actor uuid not null references public.ly_auth_accounts(id),decision text not null check(decision in ('confirmed','rejected')),payment_id uuid references public.ly_property_payment(id),note text not null check(length(trim(note)) between 10 and 500),created_at timestamptz not null default now(),check((decision='confirmed')=(payment_id is not null)));
create table public.ly_property_declaration_proof(id uuid primary key,declaration_id uuid not null unique references public.ly_property_declaration(id),mime text not null check(mime in ('application/pdf','image/jpeg','image/png')),byte_count integer not null check(byte_count between 1 and 2097152),sha256 text not null check(sha256 ~ '^[0-9a-f]{64}$'),created_at timestamptz not null default now());
create table public.ly_property_batch(id uuid primary key,org_id uuid not null,lease_id uuid not null,amount bigint not null check(amount between 1 and 1000000000),channel text not null check(channel in ('cash','mtn_momo','orange_money')),reference text not null check(length(trim(reference)) between 1 and 120),allocations jsonb not null,actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(lease_id,org_id) references public.ly_property_lease(id,org_id),unique(org_id,channel,reference));
create table public.ly_property_reminder(id uuid primary key,org_id uuid not null,due_id uuid not null,level integer not null check(level between 1 and 3),balance bigint not null check(balance>0),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(due_id,org_id) references public.ly_property_due(id,org_id),unique(due_id,level));
alter table public.ly_property_reminder add column tone text not null default 'courteous' check(tone in ('courteous','neutral','firm')),add column message_locale text not null default 'fr' check(message_locale in ('fr','en','ff-CM'));
create table public.ly_property_reminder_decision(reminder_id uuid primary key references public.ly_property_reminder(id),actor uuid not null references public.ly_auth_accounts(id),decision text not null check(decision in ('approved','dismissed')),created_at timestamptz not null default now());
create table public.ly_property_rebill(id uuid primary key,org_id uuid not null,expense_id uuid not null unique references public.ly_property_charge(id),lease_id uuid not null,amount bigint not null check(amount between 1 and 1000000000),note text not null check(length(trim(note)) between 10 and 500),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(lease_id,org_id) references public.ly_property_lease(id,org_id));
create table public.ly_property_reminder_delivery(reminder_id uuid primary key references public.ly_property_reminder(id),actor uuid not null references public.ly_auth_accounts(id),published_at timestamptz not null default now());
create table public.ly_property_reminder_read(reminder_id uuid primary key references public.ly_property_reminder_delivery(reminder_id),tenant_id uuid not null references public.ly_auth_accounts(id),read_at timestamptz not null default now());
create table public.ly_property_rebill_payment(id uuid primary key,org_id uuid not null,rebill_id uuid not null references public.ly_property_rebill(id),amount bigint not null check(amount between 1 and 1000000000),channel text not null check(channel in ('cash','mtn_momo','orange_money')),reference text not null check(length(trim(reference)) between 1 and 120),actor uuid not null references public.ly_auth_accounts(id),confirmed_at timestamptz not null default now(),unique(org_id,channel,reference));
create table public.ly_property_advance(id uuid primary key,org_id uuid not null,lease_id uuid not null,amount bigint not null check(amount between 1 and 1000000000),channel text not null check(channel in ('cash','mtn_momo','orange_money')),reference text not null check(length(trim(reference)) between 1 and 120),actor uuid not null references public.ly_auth_accounts(id),confirmed_at timestamptz not null default now(),foreign key(lease_id,org_id) references public.ly_property_lease(id,org_id),unique(org_id,channel,reference));
create table public.ly_property_advance_refund(id uuid primary key,org_id uuid not null,advance_id uuid not null references public.ly_property_advance(id),amount bigint not null check(amount between 1 and 1000000000),channel text not null check(channel in ('cash','mtn_momo','orange_money')),reference text not null check(length(trim(reference)) between 1 and 120),note text not null check(length(trim(note)) between 10 and 500),actor uuid not null references public.ly_auth_accounts(id),confirmed_at timestamptz not null default now(),unique(org_id,channel,reference));
create table public.ly_property_advance_allocation(payment_id uuid primary key references public.ly_property_payment(id) deferrable initially deferred,advance_id uuid not null references public.ly_property_advance(id),due_id uuid not null references public.ly_property_due(id),amount bigint not null check(amount between 1 and 1000000000));
create table public.ly_property_lease_request(id uuid primary key,org_id uuid not null,lease_id uuid not null,tenant_id uuid not null references public.ly_auth_accounts(id),kind text not null check(kind in ('renewal','notice','termination')),proposed_on date not null,note text not null check(length(trim(note)) between 10 and 500),created_at timestamptz not null default now(),foreign key(lease_id,org_id) references public.ly_property_lease(id,org_id));
create table public.ly_property_lease_request_decision(request_id uuid primary key references public.ly_property_lease_request(id),actor uuid not null references public.ly_auth_accounts(id),decision text not null check(decision in ('approved','rejected')),note text not null check(length(trim(note)) between 10 and 500),created_at timestamptz not null default now());
create table public.ly_property_renewal_reminder(id uuid primary key,org_id uuid not null,lease_id uuid not null,remind_on date not null,actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(lease_id,org_id) references public.ly_property_lease(id,org_id));
create index ly_property_renewal_reminder_latest on public.ly_property_renewal_reminder(lease_id,created_at desc,id desc);
create table public.ly_property_lease_notice(id uuid primary key,org_id uuid not null,lease_id uuid not null,notice_on date not null,proposed_end date not null,note text not null check(length(trim(note)) between 10 and 500),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(lease_id,org_id) references public.ly_property_lease(id,org_id),unique(lease_id,notice_on),check(proposed_end>=notice_on));
create table public.ly_property_lease_close(lease_id uuid primary key references public.ly_property_lease(id),actor uuid not null references public.ly_auth_accounts(id),note text not null check(length(trim(note)) between 10 and 500),closed_at timestamptz not null default now());
create table public.ly_property_lease_renewal(previous_id uuid primary key references public.ly_property_lease(id),next_id uuid not null unique references public.ly_property_lease(id),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now());
create table public.ly_property_journal_share(id uuid primary key,org_id uuid not null references public.ly_auth_orgs(id),actor uuid not null references public.ly_auth_accounts(id),device_id uuid not null references public.ly_auth_devices(id),token_hash text not null unique check(token_hash ~ '^[a-f0-9]{64}$'),month text not null check(month ~ '^[0-9]{4}-(0[1-9]|1[0-2])$'),snapshot jsonb not null check(jsonb_typeof(snapshot)='object'),created_at timestamptz not null default now(),expires_at timestamptz not null check(expires_at>created_at and expires_at<=created_at+interval '72 hours'));
create table public.ly_property_journal_share_revocation(share_id uuid primary key references public.ly_property_journal_share(id),actor uuid not null references public.ly_auth_accounts(id),revoked_at timestamptz not null default now());
create table public.ly_property_reminder_external_attestation(id uuid primary key,org_id uuid not null references public.ly_auth_orgs(id),reminder_id uuid not null references public.ly_property_reminder(id),actor uuid not null references public.ly_auth_accounts(id),status text not null check(status in ('sent_reported','received_reported')),reference text not null check(length(trim(reference)) between 5 and 240),created_at timestamptz not null default now());
create table public.ly_property_mail_job(id uuid primary key default gen_random_uuid(),org_id uuid not null references public.ly_auth_orgs(id),membership_id uuid not null references public.ly_auth_tenant_memberships(id),due_id uuid not null references public.ly_property_due(id),receipt_lookup uuid references public.ly_property_receipt(lookup_id),kind text not null check(kind in ('due','receipt')),stage text not null check(stage in ('before3','due0','late3','late7','late15','manual','receipt')),source text not null check(source in ('automatic','manual')),request_id uuid not null default gen_random_uuid(),created_at timestamptz not null default now(),check((kind='receipt')=(receipt_lookup is not null)),unique(org_id,request_id));
create unique index ly_property_mail_due_auto on public.ly_property_mail_job(due_id,stage) where source='automatic' and kind='due';
create unique index ly_property_mail_receipt_auto on public.ly_property_mail_job(receipt_lookup) where source='automatic' and kind='receipt';
create table public.ly_property_mail_sent(job_id uuid primary key references public.ly_property_mail_job(id),provider_message_id text not null check(length(provider_message_id) between 1 and 250),accepted_at timestamptz not null default now());
create table public.ly_property_mail_cancelled(job_id uuid primary key references public.ly_property_mail_job(id),reason text not null check(reason in ('membership_ended','lease_closed')),cancelled_at timestamptz not null default now());
-- A relation is scoped by the exact due, lease, membership and landlord organization.
create function public.ly_property_mail_relation_active(p_due uuid,p_membership uuid,p_org uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $active$
 select exists(select 1 from public.ly_property_due d join public.ly_property_lease l on l.id=d.lease_id and l.org_id=d.org_id join public.ly_auth_tenant_memberships m on m.id=l.membership_id and m.landlord_org_id=d.org_id join public.ly_auth_accounts a on a.id=m.tenant_id and a.active where d.id=p_due and d.org_id=p_org and m.id=p_membership and m.state='active' and l.ends_on>=(now() at time zone 'Africa/Douala')::date and not exists(select 1 from public.ly_property_lease_close c where c.lease_id=l.id))
$active$;
revoke all on function public.ly_property_mail_relation_active(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.ly_property_mail_relation_active(uuid,uuid,uuid) to service_role;
create function public.ly_property_mail_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $guard$
begin
 -- Serialize enqueue with the existing membership transition row lock.
 perform 1 from public.ly_auth_tenant_memberships where id=new.membership_id and landlord_org_id=new.org_id for share;
 if not found or not public.ly_property_mail_relation_active(new.due_id,new.membership_id,new.org_id) then return null;end if;
 return new;
end$guard$;
revoke all on function public.ly_property_mail_guard() from public,anon,authenticated;
grant execute on function public.ly_property_mail_guard() to service_role;
create trigger ly_property_mail_guard_before_insert before insert on public.ly_property_mail_job for each row execute function public.ly_property_mail_guard();
create function public.ly_property_mail_cancel_on_end() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $cancel$
begin
 if TG_TABLE_NAME='ly_auth_tenant_memberships' then
  insert into public.ly_property_mail_cancelled(job_id,reason) select j.id,'membership_ended' from public.ly_property_mail_job j where j.membership_id=new.id and j.org_id=new.landlord_org_id and not exists(select 1 from public.ly_property_mail_sent s where s.job_id=j.id) on conflict do nothing;
 else
  insert into public.ly_property_mail_cancelled(job_id,reason) select j.id,'lease_closed' from public.ly_property_mail_job j join public.ly_property_due d on d.id=j.due_id and d.org_id=j.org_id where d.lease_id=new.lease_id and not exists(select 1 from public.ly_property_mail_sent s where s.job_id=j.id) on conflict do nothing;
 end if;
 return new;
end$cancel$;
revoke all on function public.ly_property_mail_cancel_on_end() from public,anon,authenticated;
grant execute on function public.ly_property_mail_cancel_on_end() to service_role;
create trigger ly_property_mail_cancel_membership after update of state on public.ly_auth_tenant_memberships for each row when (old.state is distinct from new.state and new.state='ended') execute function public.ly_property_mail_cancel_on_end();
create trigger ly_property_mail_cancel_lease after insert on public.ly_property_lease_close for each row execute function public.ly_property_mail_cancel_on_end();
create table public.ly_property_bulk_event(actor uuid not null,org_id uuid not null,device uuid not null,event_id uuid not null,operation text not null,input jsonb not null,result jsonb not null,primary key(actor,org_id,device,event_id));
do $bulk$declare t text;begin foreach t in array array['ly_property_expense_proof','ly_property_contract','ly_property_contract_revocation','ly_property_declaration','ly_property_declaration_decision','ly_property_declaration_proof','ly_property_batch','ly_property_reminder','ly_property_reminder_decision','ly_property_rebill','ly_property_reminder_delivery','ly_property_reminder_read','ly_property_rebill_payment','ly_property_advance','ly_property_advance_refund','ly_property_advance_allocation','ly_property_lease_request','ly_property_lease_request_decision','ly_property_renewal_reminder','ly_property_lease_notice','ly_property_lease_close','ly_property_lease_renewal','ly_property_journal_share','ly_property_journal_share_revocation','ly_property_reminder_external_attestation','ly_property_mail_job','ly_property_mail_sent','ly_property_mail_cancelled','ly_property_bulk_event'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert on public.%I to service_role',t);end loop;end$bulk$;
create function public.ly_property_bulk(p_actor uuid,p_org uuid,p_device uuid,p_operation text,p_input jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $bulk$
declare is_owner boolean;is_tenant boolean;eid uuid;old public.ly_property_bulk_event%rowtype;l public.ly_property_lease%rowtype;d public.ly_property_due%rowtype;ct public.ly_property_contract%rowtype;decl public.ly_property_declaration%rowtype;rem public.ly_property_reminder%rowtype;ex public.ly_property_charge%rowtype;rb public.ly_property_rebill%rowtype;av public.ly_property_advance%rowtype;target_org uuid;amt bigint;bal bigint;total bigint:=0;ch text;ref text;note text;choice text;lev integer;part jsonb;alloc jsonb:='[]';pid uuid;ids uuid[]:='{}';res jsonb;result jsonb;month text;site uuid;notice_date date;end_date date;
begin
 if jsonb_typeof(p_input) is distinct from 'object' or not exists(select 1 from public.ly_auth_devices where id=p_device and account_id=p_actor and not revoked) then return null;end if;
 is_owner:=(public.ly_bill_owner(p_actor,p_org) or public.ly_arch_manager_operation(p_actor,p_org,p_operation,p_input)) and public.ly_bill_active(p_org);
 is_tenant:=exists(select 1 from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id and o.active join public.ly_auth_personal_tenants pt on pt.account_id=a.id and pt.personal_org_id=a.org_id where a.id=p_actor and a.org_id=p_org and a.role_code='tenant' and a.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1']);
 if not is_owner and not is_tenant then return null;end if;
 if p_operation='bulk_list' then
  return jsonb_build_object('ok',true,'data',jsonb_build_object(
  'leases',coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'unit',u.label,'starts_on',x.starts_on,'ends_on',x.ends_on,'monthly_rent',x.monthly_rent,'closed_at',(select cl.closed_at from public.ly_property_lease_close cl where cl.lease_id=x.id),'renewed_to',(select rn.next_id from public.ly_property_lease_renewal rn where rn.previous_id=x.id)) order by x.starts_on,x.id) from public.ly_property_lease x join public.ly_property_unit u on u.id=x.unit_id join public.ly_auth_tenant_memberships m on m.id=x.membership_id where (is_owner and x.org_id=p_org) or (is_tenant and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(x.org_id))),'[]'::jsonb),
  'lease_requests',coalesce((select jsonb_agg(jsonb_build_object('id',q.id,'lease_id',q.lease_id,'kind',q.kind,'proposed_on',q.proposed_on,'note',q.note,'state',coalesce(v.decision,'pending'),'decision_note',v.note,'created_at',q.created_at) order by q.created_at,q.id) from public.ly_property_lease_request q left join public.ly_property_lease_request_decision v on v.request_id=q.id join public.ly_property_lease x on x.id=q.lease_id join public.ly_auth_tenant_memberships m on m.id=x.membership_id where (is_owner and q.org_id=p_org) or (is_tenant and q.tenant_id=p_actor and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(q.org_id))),'[]'::jsonb),
  'mail_notifications',case when is_owner then coalesce((select jsonb_agg(jsonb_build_object('id',j.id,'kind',j.kind,'stage',j.stage,'source',j.source,'due_on',md.due_on,'tenant',a.display_name,'created_at',j.created_at,'sent_at',s.accepted_at,'has_email',coalesce(c.email,'')<>'') order by j.created_at desc,j.id) from (select * from public.ly_property_mail_job where org_id=p_org order by created_at desc limit 100)j join public.ly_property_due md on md.id=j.due_id and md.org_id=j.org_id join public.ly_auth_tenant_memberships m on m.id=j.membership_id and m.landlord_org_id=j.org_id join public.ly_auth_accounts a on a.id=m.tenant_id left join public.ly_property_tenant_contact c on c.membership_id=m.id and c.org_id=j.org_id left join public.ly_property_mail_sent s on s.job_id=j.id where s.job_id is not null or (public.ly_property_mail_relation_active(j.due_id,j.membership_id,j.org_id) and not exists(select 1 from public.ly_property_mail_cancelled c2 where c2.job_id=j.id))),'[]'::jsonb) else '[]'::jsonb end,
  'journal_shares',case when is_owner then coalesce((select jsonb_agg(jsonb_build_object('id',s.id,'month',s.month,'expires_at',s.expires_at,'revoked',exists(select 1 from public.ly_property_journal_share_revocation r where r.share_id=s.id)) order by s.created_at desc) from (select * from public.ly_property_journal_share where org_id=p_org order by created_at desc limit 50)s),'[]'::jsonb) else '[]'::jsonb end,
  'external_reminder_attestations',case when is_owner then coalesce((select jsonb_agg(jsonb_build_object('id',e.id,'reminder_id',e.reminder_id,'status',e.status,'reference',e.reference,'created_at',e.created_at) order by e.created_at,e.id) from public.ly_property_reminder_external_attestation e where e.org_id=p_org),'[]'::jsonb) else '[]'::jsonb end,
  'renewal_reminders',case when is_owner then coalesce((select jsonb_agg(to_jsonb(r) order by r.remind_on,r.id) from (select distinct on (p.lease_id) p.id,p.lease_id,p.remind_on from public.ly_property_renewal_reminder p join public.ly_property_lease l2 on l2.id=p.lease_id where p.org_id=p_org and not exists(select 1 from public.ly_property_lease_close c where c.lease_id=p.lease_id) and not exists(select 1 from public.ly_property_lease_renewal n where n.previous_id=p.lease_id) order by p.lease_id,p.created_at desc,p.id desc)r),'[]'::jsonb) else '[]'::jsonb end,
  'lease_notices',coalesce((select jsonb_agg(jsonb_build_object('id',n.id,'lease_id',n.lease_id,'notice_on',n.notice_on,'proposed_end',n.proposed_end,'note',n.note) order by n.notice_on,n.id) from public.ly_property_lease_notice n join public.ly_property_lease x on x.id=n.lease_id join public.ly_auth_tenant_memberships m on m.id=x.membership_id where (is_owner and n.org_id=p_org) or (is_tenant and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(n.org_id))),'[]'::jsonb),
  'dues',coalesce((select jsonb_agg(jsonb_build_object('id',z.id,'lease_id',z.lease_id,'due_on',z.due_on,'balance',z.amount-coalesce((select sum(pp.amount) from public.ly_property_payment pp where pp.due_id=z.id),0)) order by z.due_on,z.id) from public.ly_property_due z join public.ly_property_lease x on x.id=z.lease_id join public.ly_auth_tenant_memberships m on m.id=x.membership_id where (is_owner and z.org_id=p_org) or (is_tenant and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(z.org_id))),'[]'::jsonb),
  'contracts',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'lease_id',c.lease_id,'mime',c.mime,'byte_count',c.byte_count,'created_at',c.created_at,'revoked',v.contract_id is not null) order by c.created_at,c.id) from public.ly_property_contract c join public.ly_property_lease x on x.id=c.lease_id join public.ly_auth_tenant_memberships m on m.id=x.membership_id left join public.ly_property_contract_revocation v on v.contract_id=c.id where (is_owner and c.org_id=p_org) or (is_tenant and m.tenant_id=p_actor and m.state='active' and v.contract_id is null)),'[]'::jsonb),
  'declarations',coalesce((select jsonb_agg(jsonb_build_object('id',q.id,'due_id',q.due_id,'amount',q.amount,'channel',q.channel,'reference',q.reference,'state',coalesce(v.decision,'pending'),'decision_note',v.note,'proof_id',case when is_owner or exists(select 1 from public.ly_property_due z join public.ly_property_lease l2 on l2.id=z.lease_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id where z.id=q.due_id and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(q.org_id)) then pf.id else null end) order by q.created_at,q.id) from public.ly_property_declaration q left join public.ly_property_declaration_decision v on v.declaration_id=q.id left join public.ly_property_declaration_proof pf on pf.declaration_id=q.id where (is_owner and q.org_id=p_org) or (is_tenant and q.tenant_id=p_actor)),'[]'::jsonb),
  'expense_proofs',case when is_owner then coalesce((select jsonb_agg(jsonb_build_object('id',p.id,'expense_id',p.expense_id,'mime',p.mime,'byte_count',p.byte_count,'created_at',p.created_at) order by p.created_at,p.id) from public.ly_property_expense_proof p where p.org_id=p_org),'[]'::jsonb) else '[]'::jsonb end,
  'expenses',case when is_owner then coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'reference',x.reference,'amount',x.amount,'description',x.description) order by x.occurred_on,x.id) from public.ly_property_charge x where x.org_id=p_org and x.kind='expense'),'[]'::jsonb) else '[]'::jsonb end,
  'reminders',coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'due_id',x.due_id,'level',x.level,'balance',x.balance,'tone',x.tone,'message_locale',x.message_locale,'state',coalesce(v.decision,'draft'),'published_at',pub.published_at,'read_at',rd.read_at,'due_on',z.due_on,'unit',u.label) order by x.created_at,x.id) from public.ly_property_reminder x join public.ly_property_due z on z.id=x.due_id join public.ly_property_lease l2 on l2.id=z.lease_id join public.ly_property_unit u on u.id=l2.unit_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id left join public.ly_property_reminder_decision v on v.reminder_id=x.id left join public.ly_property_reminder_delivery pub on pub.reminder_id=x.id left join public.ly_property_reminder_read rd on rd.reminder_id=x.id where (is_owner and x.org_id=p_org) or (is_tenant and pub.reminder_id is not null and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(x.org_id))),'[]'::jsonb),
  'rebills',coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'expense_id',x.expense_id,'lease_id',x.lease_id,'amount',x.amount,'note',x.note,'balance',x.amount-coalesce((select sum(p.amount) from public.ly_property_rebill_payment p where p.rebill_id=x.id),0)) order by x.created_at,x.id) from public.ly_property_rebill x join public.ly_property_lease l2 on l2.id=x.lease_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id where (is_owner and x.org_id=p_org) or (is_tenant and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(x.org_id))),'[]'::jsonb),
  'rebill_payments',case when is_owner then coalesce((select jsonb_agg(to_jsonb(p) order by p.confirmed_at,p.id) from public.ly_property_rebill_payment p where p.org_id=p_org),'[]'::jsonb) else '[]'::jsonb end,
  'advances',coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'lease_id',x.lease_id,'amount',x.amount,'reference',x.reference,'channel',x.channel,'refunded',coalesce((select sum(r.amount) from public.ly_property_advance_refund r where r.advance_id=x.id),0),'balance',x.amount-coalesce((select sum(aa.amount) from public.ly_property_advance_allocation aa where aa.advance_id=x.id),0)-coalesce((select sum(r.amount) from public.ly_property_advance_refund r where r.advance_id=x.id),0)) order by x.confirmed_at,x.id) from public.ly_property_advance x join public.ly_property_lease l2 on l2.id=x.lease_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id where (is_owner and x.org_id=p_org) or (is_tenant and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(x.org_id))),'[]'::jsonb),
  'batches',case when is_owner then coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'lease_id',x.lease_id,'amount',x.amount,'reference',x.reference,'allocations',x.allocations) order by x.created_at,x.id) from public.ly_property_batch x where x.org_id=p_org),'[]'::jsonb) else '[]'::jsonb end));
 end if;
 if p_operation='prepare_reminder_share' and is_owner then
  select * into rem from public.ly_property_reminder where id=(p_input->>'reminder_id')::uuid and org_id=p_org;
  if not found or not exists(select 1 from public.ly_property_reminder_decision where reminder_id=rem.id and decision='approved') then return null;end if;
  select z.amount-coalesce((select sum(pp.amount) from public.ly_property_payment pp where pp.due_id=z.id),0),z.due_on,tc.phone,a.display_name into bal,notice_date,ref,note
  from public.ly_property_due z join public.ly_property_lease l2 on l2.id=z.lease_id and l2.org_id=z.org_id
  join public.ly_auth_tenant_memberships m on m.id=l2.membership_id and m.landlord_org_id=z.org_id
  join public.ly_auth_accounts a on a.id=m.tenant_id and a.active
  left join public.ly_property_tenant_contact tc on tc.membership_id=m.id and tc.org_id=z.org_id
  where z.id=rem.due_id and z.org_id=p_org and public.ly_property_mail_relation_active(z.id,m.id,z.org_id);
  if bal is null or bal<=0 or bal<>rem.balance then return null;end if;
  -- A bare local Cameroonian number is normalized; other countries require an explicit international prefix.
  -- Never substitute the emergency/contact-person phone for the actual tenant.
  ref:=case when ref ~ '^\+[1-9][0-9]{6,14}$' then substring(ref from 2)
            when ref ~ '^00[1-9][0-9]{6,13}$' then substring(ref from 3)
            when ref ~ '^237[26][0-9]{8}$' then ref
            when ref ~ '^[26][0-9]{8}$' then '237'||ref
            else null end;
  return jsonb_build_object('ok',true,'data',jsonb_build_object('id',rem.id,'balance',bal,'due_on',notice_date,'tone',rem.tone,'level',rem.level,'message_locale',rem.message_locale,'recipient_name',note,'whatsapp_phone',ref));
 end if;
 if p_operation='accounting_journal' and is_owner then
  month:=p_input->>'month';site:=nullif(p_input->>'site_id','')::uuid;
  if month is null or month !~ '^[0-9]{4}-(0[1-9]|1[0-2])$' or (site is not null and not exists(select 1 from public.ly_auth_sites where id=site and org_id=p_org)) then return null;end if;
  return jsonb_build_object('ok',true,'data',jsonb_build_object('month',month,'rows',coalesce((select jsonb_agg(to_jsonb(j)||jsonb_build_object('mapping_version',1,'debit_account',case j.category when 'rent_collection' then 'CASH' when 'expense' then 'PROPERTY_EXPENSE' when 'deposit_received' then 'CASH' when 'deposit_returned' then 'DEPOSIT_LIABILITY' when 'deposit_retained' then 'DEPOSIT_LIABILITY' when 'rebill_collection' then 'CASH' when 'advance_received' then 'CASH' when 'advance_allocated' then 'ADVANCE_LIABILITY' when 'advance_refunded' then 'ADVANCE_LIABILITY' end,'credit_account',case j.category when 'rent_collection' then 'RENT_COLLECTION' when 'expense' then 'CASH' when 'deposit_received' then 'DEPOSIT_LIABILITY' when 'deposit_returned' then 'CASH' when 'deposit_retained' then 'DEPOSIT_RETAINED_CLEARING' when 'rebill_collection' then 'CHARGE_RECOVERY' when 'advance_received' then 'ADVANCE_LIABILITY' when 'advance_allocated' then 'RENT_COLLECTION' when 'advance_refunded' then 'CASH' end,'entry_amount',j.entry_base) order by j.journal_date,j.source_id) from (
   select p.id source_id,u.site_id,(p.confirmed_at at time zone 'Africa/Douala')::date as journal_date,case when aa.payment_id is null then 'rent_collection' else 'advance_allocated' end category,p.reference,case when aa.payment_id is null then p.amount else 0 end cash_delta,0::bigint deposit_delta,p.amount entry_base from public.ly_property_payment p left join public.ly_property_advance_allocation aa on aa.payment_id=p.id join public.ly_property_due z on z.id=p.due_id join public.ly_property_lease x on x.id=z.lease_id join public.ly_property_unit u on u.id=x.unit_id where p.org_id=p_org
   union all select x.id,u.site_id,x.occurred_on,'expense',x.reference,-x.amount,0::bigint,x.amount from public.ly_property_charge x join public.ly_property_unit u on u.id=x.unit_id where x.org_id=p_org and x.kind='expense'
   union all select x.id,u.site_id,x.occurred_on,'deposit_'||x.kind,x.reference,case x.kind when 'received' then x.amount when 'returned' then -x.amount else 0 end,case when x.kind='received' then x.amount else -x.amount end,x.amount from public.ly_property_deposit x join public.ly_property_lease l2 on l2.id=x.lease_id join public.ly_property_unit u on u.id=l2.unit_id where x.org_id=p_org
   union all select p.id,u.site_id,(p.confirmed_at at time zone 'Africa/Douala')::date,'rebill_collection',p.reference,p.amount,0::bigint,p.amount from public.ly_property_rebill_payment p join public.ly_property_rebill x on x.id=p.rebill_id join public.ly_property_lease l2 on l2.id=x.lease_id join public.ly_property_unit u on u.id=l2.unit_id where p.org_id=p_org
   union all select x.id,u.site_id,(x.confirmed_at at time zone 'Africa/Douala')::date,'advance_received',x.reference,x.amount,0::bigint,x.amount from public.ly_property_advance x join public.ly_property_lease l2 on l2.id=x.lease_id join public.ly_property_unit u on u.id=l2.unit_id where x.org_id=p_org
   union all select r.id,u.site_id,(r.confirmed_at at time zone 'Africa/Douala')::date,'advance_refunded',r.reference,-r.amount,0::bigint,r.amount from public.ly_property_advance_refund r join public.ly_property_advance x on x.id=r.advance_id join public.ly_property_lease l2 on l2.id=x.lease_id join public.ly_property_unit u on u.id=l2.unit_id where r.org_id=p_org
  )j where to_char(j.journal_date,'YYYY-MM')=month and (site is null or j.site_id=site)),'[]'::jsonb)));
 end if;
 if p_operation in ('unit_photo_prepare','unit_photo_get') then
  if not is_owner or not exists(select 1 from public.ly_property_unit u where u.id=(p_input->>'unit_id')::uuid and u.org_id=p_org) then return null;end if;
  pid:=(p_input->>'photo_id')::uuid;if pid is null then return null;end if;
  if p_operation='unit_photo_prepare' then
   if exists(select 1 from public.ly_property_unit_photo p where p.id=pid and (p.org_id<>p_org or p.unit_id<>(p_input->>'unit_id')::uuid or p.uploaded_by<>p_actor)) then return null;end if;
   return jsonb_build_object('ok',true,'data',jsonb_build_object('id',pid,'unit_id',(p_input->>'unit_id')::uuid,'org_id',p_org,'uploaded_by',p_actor));
  end if;
  select to_jsonb(p) into res from public.ly_property_unit_photo p where p.id=pid and p.unit_id=(p_input->>'unit_id')::uuid and p.org_id=p_org;
  if res is null then return null;end if;return jsonb_build_object('ok',true,'data',res);
 end if;
 if p_operation in ('expense_proof_prepare','expense_proof_get') then
  if not is_owner then return null;end if;
  select * into ex from public.ly_property_charge where id=(p_input->>'expense_id')::uuid and org_id=p_org and kind='expense';
  if not found then return null;end if;
  pid:=(p_input->>'proof_id')::uuid;
  if pid is null then return null;end if;
  if p_operation='expense_proof_prepare' then
   if exists(select 1 from public.ly_property_expense_proof p where p.id=pid and (p.org_id<>p_org or p.expense_id<>ex.id or p.uploaded_by<>p_actor)) then return null;end if;
   return jsonb_build_object('ok',true,'data',jsonb_build_object('id',pid,'expense_id',ex.id,'org_id',p_org,'uploaded_by',p_actor));
  end if;
  select to_jsonb(p) into res from public.ly_property_expense_proof p where p.id=pid and p.expense_id=ex.id and p.org_id=p_org;
  if res is null then return null;end if;return jsonb_build_object('ok',true,'data',res);
 end if;
 if p_operation in ('proof_prepare','proof_get') then
  select q.* into decl from public.ly_property_declaration q join public.ly_property_due z on z.id=q.due_id join public.ly_property_lease l2 on l2.id=z.lease_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id where q.id=(p_input->>'declaration_id')::uuid and ((is_owner and q.org_id=p_org and p_operation='proof_get') or (is_tenant and q.tenant_id=p_actor and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(q.org_id)));
  if not found then return null;end if;
  if p_operation='proof_prepare' then
   if (p_input->>'proof_id')::uuid is null or exists(select 1 from public.ly_property_declaration_decision where declaration_id=decl.id) or exists(select 1 from public.ly_property_declaration_proof pf where pf.declaration_id=decl.id and pf.id<>(p_input->>'proof_id')::uuid) then return null;end if;
   return jsonb_build_object('ok',true,'data',jsonb_build_object('id',(p_input->>'proof_id')::uuid,'declaration_id',decl.id,'org_id',decl.org_id,'uploaded_by',decl.tenant_id));
  end if;
  select jsonb_build_object('id',pf.id,'declaration_id',decl.id,'org_id',decl.org_id,'uploaded_by',decl.tenant_id,'mime',pf.mime,'byte_count',pf.byte_count,'sha256',pf.sha256) into res from public.ly_property_declaration_proof pf where pf.declaration_id=decl.id and pf.id=(p_input->>'proof_id')::uuid;
  if res is null then return null;end if;return jsonb_build_object('ok',true,'data',res);
 end if;
 if p_operation in ('contract_get','contract_prepare') then
  if p_operation='contract_prepare' and is_owner then
   select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
   if not found or (p_input->>'contract_id')::uuid is null then return null;end if;
   if exists(select 1 from public.ly_property_contract c where c.id=(p_input->>'contract_id')::uuid and (c.org_id<>p_org or c.lease_id<>l.id or c.uploaded_by<>p_actor or exists(select 1 from public.ly_property_contract_revocation v where v.contract_id=c.id))) then return null;end if;
   return jsonb_build_object('ok',true,'data',jsonb_build_object('org_id',p_org,'lease_id',l.id,'uploaded_by',p_actor,'id',(p_input->>'contract_id')::uuid));
  elsif p_operation='contract_get' then
   select c.* into ct from public.ly_property_contract c join public.ly_property_lease x on x.id=c.lease_id join public.ly_auth_tenant_memberships m on m.id=x.membership_id where c.id=(p_input->>'contract_id')::uuid and not exists(select 1 from public.ly_property_contract_revocation v where v.contract_id=c.id) and ((is_owner and c.org_id=p_org) or (is_tenant and m.tenant_id=p_actor and m.state='active'));
   if not found then return null;end if;return jsonb_build_object('ok',true,'data',to_jsonb(ct));
  end if;return null;
 end if;
 eid:=(p_input->>'event_id')::uuid;if eid is null then return null;end if;
 target_org:=p_org;
 if is_tenant then
  if p_operation='proof_register' then
   select q.* into decl from public.ly_property_declaration q join public.ly_property_due z on z.id=q.due_id join public.ly_property_lease l2 on l2.id=z.lease_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id where q.id=(p_input->>'declaration_id')::uuid and q.tenant_id=p_actor and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(q.org_id);
   if not found then return null;end if;target_org:=decl.org_id;
  elsif p_operation='read_rent_reminder' then
   select x.* into rem from public.ly_property_reminder x join public.ly_property_reminder_delivery pub on pub.reminder_id=x.id join public.ly_property_due z on z.id=x.due_id join public.ly_property_lease l2 on l2.id=z.lease_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id where x.id=(p_input->>'reminder_id')::uuid and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(x.org_id);
   if not found then return null;end if;target_org:=rem.org_id;
  elsif p_operation='submit_lease_request' then
   select x.* into l from public.ly_property_lease x join public.ly_auth_tenant_memberships m on m.id=x.membership_id where x.id=(p_input->>'lease_id')::uuid and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(x.org_id);
   if not found then return null;end if;target_org:=l.org_id;
  elsif p_operation='declare_rent' then
  select z.* into d from public.ly_property_due z join public.ly_property_lease x on x.id=z.lease_id join public.ly_auth_tenant_memberships m on m.id=x.membership_id where z.id=(p_input->>'due_id')::uuid and m.tenant_id=p_actor and m.state='active' and public.ly_bill_active(z.org_id);
  if not found then return null;end if;target_org:=d.org_id;
  else return null;end if;
 end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable-property:'||target_org::text,0));
 if is_owner and not (public.ly_bill_owner(p_actor,p_org) or public.ly_arch_manager_operation(p_actor,p_org,p_operation,p_input)) then return null;end if;
 select * into old from public.ly_property_bulk_event where actor=p_actor and org_id=p_org and device=p_device and event_id=eid;
 if found then if old.operation=p_operation and old.input=p_input then return old.result;else return jsonb_build_object('ok',false,'error','event_conflict');end if;end if;
 if p_operation='queue_manual_reminder_email' and is_owner then
  select * into rem from public.ly_property_reminder where id=(p_input->>'reminder_id')::uuid and org_id=p_org;
  if not found or p_input->>'confirmed' is distinct from 'true' then return null;end if;
  res:=public.ly_property_bulk(p_actor,p_org,p_device,'prepare_reminder_share',jsonb_build_object('reminder_id',rem.id));
  if res->>'ok' is distinct from 'true' then return null;end if;
  insert into public.ly_property_mail_job(org_id,membership_id,due_id,kind,stage,source,request_id)
   select p_org,m.id,md.id,'due','manual','manual',eid from public.ly_property_due md join public.ly_property_lease l2 on l2.id=md.lease_id and l2.org_id=md.org_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id and m.landlord_org_id=md.org_id and m.state='active' join public.ly_property_tenant_contact c on c.membership_id=m.id and c.org_id=md.org_id and c.email<>'' where md.id=rem.due_id and md.org_id=p_org;
  if not found then return null;end if;
 elsif p_operation='queue_manual_receipt_email' and is_owner then
  if p_input->>'confirmed' is distinct from 'true' then return null;end if;
  insert into public.ly_property_mail_job(org_id,membership_id,due_id,receipt_lookup,kind,stage,source,request_id)
   select p_org,m.id,md.id,r.lookup_id,'receipt','receipt','manual',eid from public.ly_property_receipt r join public.ly_property_payment p on p.id=r.id and p.org_id=r.org_id join public.ly_property_due md on md.id=p.due_id and md.org_id=p.org_id join public.ly_property_lease l2 on l2.id=md.lease_id and l2.org_id=md.org_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id and m.landlord_org_id=r.org_id and m.tenant_id=r.tenant_id and m.state='active' join public.ly_property_tenant_contact c on c.membership_id=m.id and c.org_id=r.org_id and c.email<>'' where r.lookup_id=(p_input->>'lookup_id')::uuid and r.org_id=p_org;
  if not found then return null;end if;
 elsif p_operation='create_journal_share' and is_owner then
  month:=p_input->>'month';lev:=(p_input->>'hours')::integer;ref:=p_input->>'token_hash';
  if p_input->>'confirmed' is distinct from 'true' or month is null or month !~ '^[0-9]{4}-(0[1-9]|1[0-2])$' or lev is null or lev not in (1,24,72) or ref is null or ref !~ '^[a-f0-9]{64}$' then return null;end if;
  res:=public.ly_property_bulk(p_actor,p_org,p_device,'accounting_journal',jsonb_build_object('month',month));
  if res->>'ok' is distinct from 'true' or jsonb_typeof(res#>'{data,rows}') is distinct from 'array' or jsonb_array_length(res#>'{data,rows}')>10000 then return null;end if;
  insert into public.ly_property_journal_share(id,org_id,actor,device_id,token_hash,month,snapshot,expires_at) values(eid,p_org,p_actor,p_device,ref,month,res->'data',now()+make_interval(hours=>lev));
 elsif p_operation='revoke_journal_share' and is_owner then
  pid:=(p_input->>'share_id')::uuid;
  if not exists(select 1 from public.ly_property_journal_share s where s.id=pid and s.org_id=p_org) then return null;end if;
  insert into public.ly_property_journal_share_revocation(share_id,actor) values(pid,p_actor) on conflict(share_id) do nothing;
 elsif p_operation='attest_external_reminder' and is_owner then
  select * into rem from public.ly_property_reminder where id=(p_input->>'reminder_id')::uuid and org_id=p_org;
  if not found or p_input->>'confirmed' is distinct from 'true' or not exists(select 1 from public.ly_property_reminder_decision where reminder_id=rem.id and decision='approved') then return null;end if;
  choice:=p_input->>'status';ref:=trim(p_input->>'reference');
  if choice is null or choice not in ('sent_reported','received_reported') or ref is null or length(ref) not between 5 and 240 or (choice='received_reported' and not exists(select 1 from public.ly_property_reminder_external_attestation e where e.reminder_id=rem.id and e.org_id=p_org and e.status='sent_reported')) then return null;end if;
  insert into public.ly_property_reminder_external_attestation(id,org_id,reminder_id,actor,status,reference) values(eid,p_org,rem.id,p_actor,choice,ref);
 elsif p_operation='unit_photo_register' and is_owner then
  if not exists(select 1 from public.ly_property_unit u where u.id=(p_input->>'unit_id')::uuid and u.org_id=p_org) then return null;end if;
  insert into public.ly_property_unit_photo(id,org_id,unit_id,uploaded_by,mime,byte_count,sha256) values(eid,p_org,(p_input->>'unit_id')::uuid,p_actor,p_input->>'mime',(p_input->>'byte_count')::integer,p_input->>'sha256');
 elsif p_operation='expense_proof_register' and is_owner then
  select * into ex from public.ly_property_charge where id=(p_input->>'expense_id')::uuid and org_id=p_org and kind='expense';
  if not found then return null;end if;
  insert into public.ly_property_expense_proof(id,org_id,expense_id,uploaded_by,mime,byte_count,sha256) values(eid,p_org,ex.id,p_actor,p_input->>'mime',(p_input->>'byte_count')::integer,p_input->>'sha256');
 elsif p_operation='proof_register' and is_tenant then
  if exists(select 1 from public.ly_property_declaration_decision where declaration_id=decl.id) or not exists(select 1 from public.ly_property_due z join public.ly_property_lease l2 on l2.id=z.lease_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id where z.id=decl.due_id and m.tenant_id=p_actor and m.state='active') then return null;end if;
  insert into public.ly_property_declaration_proof(id,declaration_id,mime,byte_count,sha256) values(eid,decl.id,p_input->>'mime',(p_input->>'byte_count')::integer,p_input->>'sha256');
 elsif p_operation='declare_rent' and is_tenant then
  amt:=(p_input->>'amount')::bigint;ch:=p_input->>'channel';ref:=trim(p_input->>'reference');
  select d.amount-coalesce(sum(pp.amount),0) into bal from public.ly_property_payment pp where pp.due_id=d.id;
  if amt is null or amt not between 1 and bal or ch is null or ch not in ('cash','mtn_momo','orange_money') or ref is null or length(ref) not between 1 and 120 then return null;end if;
  if exists(select 1 from public.ly_property_payment pp where pp.org_id=target_org and pp.channel=ch and pp.reference=ref) or exists(select 1 from public.ly_property_batch b where b.org_id=target_org and b.channel=ch and b.reference=ref) or exists(select 1 from public.ly_property_rebill_payment p where p.org_id=target_org and p.channel=ch and p.reference=ref) or exists(select 1 from public.ly_property_advance a2 where a2.org_id=target_org and a2.channel=ch and a2.reference=ref) or exists(select 1 from public.ly_property_advance_refund r where r.org_id=target_org and r.channel=ch and r.reference=ref) then return jsonb_build_object('ok',false,'error','duplicate_reference');end if;
  insert into public.ly_property_declaration values(eid,target_org,d.id,p_actor,amt,ch,ref);
 elsif p_operation='decide_declaration' and is_owner then
  select * into decl from public.ly_property_declaration where id=(p_input->>'declaration_id')::uuid and org_id=p_org;
  choice:=p_input->>'decision';note:=trim(p_input->>'note');
  if not found or choice is null or choice not in ('confirmed','rejected') or note is null or length(note) not between 10 and 500 or exists(select 1 from public.ly_property_declaration_decision where declaration_id=decl.id) then return null;end if;
  if choice='confirmed' then
   if p_input->>'confirmed' is distinct from 'true' then return null;end if;
   pid:=gen_random_uuid();res:=public.ly_property_workspace(p_actor,p_org,p_device,'confirm_payment',jsonb_build_object('event_id',pid,'due_id',decl.due_id,'amount',decl.amount,'channel',decl.channel,'reference',decl.reference));
   if res->>'ok' is distinct from 'true' then raise check_violation using message='declaration settlement refused';end if;
  end if;
  insert into public.ly_property_declaration_decision(declaration_id,actor,decision,payment_id,note) values(decl.id,p_actor,choice,pid,note);
 elsif p_operation='submit_lease_request' and is_tenant then
  choice:=p_input->>'kind';end_date:=(p_input->>'proposed_on')::date;note:=trim(p_input->>'note');
  if choice is null or choice not in ('renewal','notice','termination') or end_date is null or note is null or length(note) not between 10 and 500 or exists(select 1 from public.ly_property_lease_close where lease_id=l.id) or not exists(select 1 from public.ly_auth_tenant_memberships where id=l.membership_id and tenant_id=p_actor and state='active') then return null;end if;
  if (choice='renewal' and (end_date<=l.ends_on or exists(select 1 from public.ly_property_lease_renewal where previous_id=l.id))) or (choice<>'renewal' and end_date not between l.starts_on and l.ends_on) then return null;end if;
  if exists(select 1 from public.ly_property_lease_request q where q.lease_id=l.id and q.kind=choice and not exists(select 1 from public.ly_property_lease_request_decision v where v.request_id=q.id)) then return null;end if;
  insert into public.ly_property_lease_request(id,org_id,lease_id,tenant_id,kind,proposed_on,note) values(eid,target_org,l.id,p_actor,choice,end_date,note);
 elsif p_operation='decide_lease_request' and is_owner then
  pid:=(p_input->>'request_id')::uuid;choice:=p_input->>'decision';note:=trim(p_input->>'note');
  if pid is null or choice is null or choice not in ('approved','rejected') or note is null or length(note) not between 10 and 500 or not exists(select 1 from public.ly_property_lease_request q where q.id=pid and q.org_id=p_org) or exists(select 1 from public.ly_property_lease_request_decision where request_id=pid) then return null;end if;
  -- Approval is a recorded answer, not execution of a contractual change.
  insert into public.ly_property_lease_request_decision(request_id,actor,decision,note) values(pid,p_actor,choice,note);
 elsif p_operation='record_lease_notice' and is_owner then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  if not found or exists(select 1 from public.ly_property_lease_close where lease_id=l.id) then return null;end if;
  notice_date:=(p_input->>'notice_on')::date;end_date:=(p_input->>'proposed_end')::date;note:=trim(p_input->>'note');
  if notice_date is null or end_date is null or notice_date<l.starts_on or notice_date>l.ends_on or notice_date>(now() at time zone 'Africa/Douala')::date or end_date not between notice_date and l.ends_on or note is null or length(note) not between 10 and 500 then return null;end if;
  insert into public.ly_property_lease_notice(id,org_id,lease_id,notice_on,proposed_end,note,actor) values(eid,p_org,l.id,notice_date,end_date,note,p_actor);
 elsif p_operation='close_lease' and is_owner then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  note:=trim(p_input->>'note');
  if not found or l.ends_on>=(now() at time zone 'Africa/Douala')::date or p_input->>'confirmed' is distinct from 'true' or note is null or length(note) not between 10 and 500 then return null;end if;
  insert into public.ly_property_lease_close(lease_id,actor,note) values(l.id,p_actor,note);
 elsif p_operation='renew_lease' and is_owner then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  end_date:=(p_input->>'ends_on')::date;
  if not found or p_input->>'confirmed' is distinct from 'true' or end_date is null or end_date<l.ends_on+1 or exists(select 1 from public.ly_property_lease_renewal where previous_id=l.id) then return null;end if;
  -- Renew at existing signed rent; do not invent a rent increase or auto-extension.
  res:=public.ly_property_workspace(p_actor,p_org,p_device,'create_lease',jsonb_build_object('event_id',eid,'unit_id',l.unit_id,'membership_id',l.membership_id,'starts_on',l.ends_on+1,'ends_on',end_date,'monthly_rent',l.monthly_rent));
  if res->>'ok' is distinct from 'true' then raise check_violation using message='renewal refused';end if;
  insert into public.ly_property_lease_renewal(previous_id,next_id,actor) values(l.id,eid,p_actor);
 elsif p_operation='receive_advance' and is_owner then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  if not found or p_input->>'confirmed' is distinct from 'true' then return null;end if;
  amt:=(p_input->>'amount')::bigint;ch:=p_input->>'channel';ref:=trim(p_input->>'reference');
  if amt is null or amt not between 1 and 1000000000 or ch is null or ch not in ('cash','mtn_momo','orange_money') or ref is null or length(ref) not between 1 and 120 or ref like 'ADV-ALLOC-%' then return null;end if;
  if exists(select 1 from public.ly_property_payment pp where pp.org_id=p_org and pp.channel=ch and pp.reference=ref) or exists(select 1 from public.ly_property_batch b where b.org_id=p_org and b.channel=ch and b.reference=ref) or exists(select 1 from public.ly_property_declaration q where q.org_id=p_org and q.channel=ch and q.reference=ref) or exists(select 1 from public.ly_property_rebill_payment p where p.org_id=p_org and p.channel=ch and p.reference=ref) or exists(select 1 from public.ly_property_advance_refund r where r.org_id=p_org and r.channel=ch and r.reference=ref) then return jsonb_build_object('ok',false,'error','duplicate_reference');end if;
  insert into public.ly_property_advance(id,org_id,lease_id,amount,channel,reference,actor) values(eid,p_org,l.id,amt,ch,ref,p_actor);
 elsif p_operation='refund_advance' and is_owner then
  select * into av from public.ly_property_advance where id=(p_input->>'advance_id')::uuid and org_id=p_org;
  if not found or p_input->>'confirmed' is distinct from 'true' then return null;end if;
  amt:=(p_input->>'amount')::bigint;ch:=p_input->>'channel';ref:=trim(p_input->>'reference');note:=trim(p_input->>'note');
  select av.amount-coalesce(sum(aa.amount),0)-coalesce((select sum(r.amount) from public.ly_property_advance_refund r where r.advance_id=av.id),0) into bal from public.ly_property_advance_allocation aa where aa.advance_id=av.id;
  if amt is null or amt not between 1 and bal or ch is null or ch not in ('cash','mtn_momo','orange_money') or ref is null or length(ref) not between 1 and 120 or ref like 'ADV-ALLOC-%' or note is null or length(note) not between 10 and 500 then return null;end if;
  if exists(select 1 from public.ly_property_payment pp where pp.org_id=p_org and pp.channel=ch and pp.reference=ref) or exists(select 1 from public.ly_property_batch b where b.org_id=p_org and b.channel=ch and b.reference=ref) or exists(select 1 from public.ly_property_declaration q where q.org_id=p_org and q.channel=ch and q.reference=ref) or exists(select 1 from public.ly_property_rebill_payment p where p.org_id=p_org and p.channel=ch and p.reference=ref) or exists(select 1 from public.ly_property_advance a2 where a2.org_id=p_org and a2.channel=ch and a2.reference=ref) or exists(select 1 from public.ly_property_advance_refund r where r.org_id=p_org and r.channel=ch and r.reference=ref) then return jsonb_build_object('ok',false,'error','duplicate_reference');end if;
  insert into public.ly_property_advance_refund(id,org_id,advance_id,amount,channel,reference,note,actor) values(eid,p_org,av.id,amt,ch,ref,note,p_actor);
 elsif p_operation='allocate_advance' and is_owner then
  select * into av from public.ly_property_advance where id=(p_input->>'advance_id')::uuid and org_id=p_org;
  if not found then return null;end if;
  select * into d from public.ly_property_due where id=(p_input->>'due_id')::uuid and org_id=p_org and lease_id=av.lease_id;
  if not found then return null;end if;
  amt:=(p_input->>'amount')::bigint;
  select av.amount-coalesce(sum(aa.amount),0)-coalesce((select sum(r.amount) from public.ly_property_advance_refund r where r.advance_id=av.id),0) into bal from public.ly_property_advance_allocation aa where aa.advance_id=av.id;
  if amt is null or amt not between 1 and bal then return null;end if;
  pid:=gen_random_uuid();
  insert into public.ly_property_advance_allocation(payment_id,advance_id,due_id,amount) values(pid,av.id,d.id,amt);
  res:=public.ly_property_workspace(p_actor,p_org,p_device,'confirm_payment',jsonb_build_object('event_id',pid,'due_id',d.id,'amount',amt,'channel',av.channel,'reference','ADV-ALLOC-'||replace(eid::text,'-','')));
  if res->>'ok' is distinct from 'true' then raise check_violation using message='advance allocation refused';end if;
 elsif p_operation='confirm_batch' and is_owner then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  if not found or p_input->>'confirmed' is distinct from 'true' or jsonb_typeof(p_input->'allocations') is distinct from 'array' then return null;end if;
  amt:=(p_input->>'amount')::bigint;ch:=p_input->>'channel';ref:=trim(p_input->>'reference');
  if amt is null or amt not between 1 and 1000000000 or ch is null or ch not in ('cash','mtn_momo','orange_money') or ref is null or length(ref) not between 1 and 120 or jsonb_array_length(p_input->'allocations') not between 2 and 24 then return null;end if;
  if exists(select 1 from public.ly_property_payment pp where pp.org_id=p_org and pp.channel=ch and pp.reference=ref) or exists(select 1 from public.ly_property_batch b where b.org_id=p_org and b.channel=ch and b.reference=ref) or exists(select 1 from public.ly_property_declaration q where q.org_id=p_org and q.channel=ch and q.reference=ref) or exists(select 1 from public.ly_property_rebill_payment p where p.org_id=p_org and p.channel=ch and p.reference=ref) or exists(select 1 from public.ly_property_advance a2 where a2.org_id=p_org and a2.channel=ch and a2.reference=ref) or exists(select 1 from public.ly_property_advance_refund r where r.org_id=p_org and r.channel=ch and r.reference=ref) then return jsonb_build_object('ok',false,'error','duplicate_reference');end if;
  for part in select value from jsonb_array_elements(p_input->'allocations') loop
   select * into d from public.ly_property_due where id=(part->>'due_id')::uuid and org_id=p_org and lease_id=l.id;
   if not found or d.id=any(ids) or (part->>'amount')::bigint is null or (part->>'amount')::bigint not between 1 and 1000000000 then return null;end if;
   ids:=array_append(ids,d.id);total:=total+(part->>'amount')::bigint;
  end loop;
  if total<>amt then return null;end if;
  for part in select value from jsonb_array_elements(p_input->'allocations') loop
   pid:=gen_random_uuid();res:=public.ly_property_workspace(p_actor,p_org,p_device,'confirm_payment',jsonb_build_object('event_id',pid,'due_id',part->>'due_id','amount',part->>'amount','channel',ch,'reference','ALLOC-'||replace(eid::text,'-','')||'-'||replace((part->>'due_id'),'-','')));
   if res->>'ok' is distinct from 'true' then raise check_violation using message='batch allocation refused';end if;
   alloc:=alloc||jsonb_build_array(part||jsonb_build_object('payment_id',pid));
  end loop;
  insert into public.ly_property_batch(id,org_id,lease_id,amount,channel,reference,allocations,actor) values(eid,p_org,l.id,amt,ch,ref,alloc,p_actor);
 elsif p_operation='save_renewal_reminder' and is_owner then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  if not found or exists(select 1 from public.ly_property_lease_close c where c.lease_id=l.id) or exists(select 1 from public.ly_property_lease_renewal n where n.previous_id=l.id) then return null;end if;
  notice_date:=(p_input->>'remind_on')::date;
  if notice_date is null or notice_date<l.starts_on or notice_date>=l.ends_on then return null;end if;
  insert into public.ly_property_renewal_reminder(id,org_id,lease_id,remind_on,actor) values(eid,p_org,l.id,notice_date,p_actor);
 elsif p_operation='draft_reminder' and is_owner then
  select * into d from public.ly_property_due where id=(p_input->>'due_id')::uuid and org_id=p_org;
  if not found or d.due_on>=(now() at time zone 'Africa/Douala')::date then return null;end if;
  lev:=(p_input->>'level')::integer;
  select d.amount-coalesce(sum(pp.amount),0) into bal from public.ly_property_payment pp where pp.due_id=d.id;
  if bal<=0 or lev is null or lev not between 1 and 3 or (lev>1 and not exists(select 1 from public.ly_property_reminder x join public.ly_property_reminder_decision v on v.reminder_id=x.id and v.decision='approved' where x.due_id=d.id and x.level=lev-1)) then return null;end if;
  choice:=coalesce(p_input->>'tone','courteous');note:=coalesce(p_input->>'message_locale','fr');
  if choice not in ('courteous','neutral','firm') or note not in ('fr','en','ff-CM') then return null;end if;
  insert into public.ly_property_reminder(id,org_id,due_id,level,balance,actor,tone,message_locale) values(eid,p_org,d.id,lev,bal,p_actor,choice,note);
 elsif p_operation='decide_reminder' and is_owner then
  select * into rem from public.ly_property_reminder where id=(p_input->>'reminder_id')::uuid and org_id=p_org;
  if not found then return null;end if;choice:=p_input->>'decision';
  select z.amount-coalesce((select sum(pp.amount) from public.ly_property_payment pp where pp.due_id=z.id),0) into bal from public.ly_property_due z where z.id=rem.due_id;
  if choice is null or choice not in ('approved','dismissed') or (choice='approved' and (bal<=0 or bal<>rem.balance)) then return null;end if;
  insert into public.ly_property_reminder_decision(reminder_id,actor,decision) values(rem.id,p_actor,choice);
 elsif p_operation='publish_rent_reminder' and is_owner then
  select * into rem from public.ly_property_reminder where id=(p_input->>'reminder_id')::uuid and org_id=p_org;
  if not found or not exists(select 1 from public.ly_property_reminder_decision where reminder_id=rem.id and decision='approved') then return null;end if;
  select z.amount-coalesce((select sum(pp.amount) from public.ly_property_payment pp where pp.due_id=z.id),0) into bal from public.ly_property_due z join public.ly_property_lease l2 on l2.id=z.lease_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id where z.id=rem.due_id and public.ly_property_mail_relation_active(z.id,m.id,z.org_id);
  if bal is null or bal<=0 or bal<>rem.balance then return null;end if;
  insert into public.ly_property_reminder_delivery(reminder_id,actor) values(rem.id,p_actor);
 elsif p_operation='read_rent_reminder' and is_tenant then
  if not exists(select 1 from public.ly_property_due z join public.ly_property_lease l2 on l2.id=z.lease_id join public.ly_auth_tenant_memberships m on m.id=l2.membership_id where z.id=rem.due_id and m.tenant_id=p_actor and m.state='active') then return null;end if;
  insert into public.ly_property_reminder_read(reminder_id,tenant_id) values(rem.id,p_actor) on conflict(reminder_id) do nothing;
 elsif p_operation='settle_rebill' and is_owner then
  select * into rb from public.ly_property_rebill where id=(p_input->>'rebill_id')::uuid and org_id=p_org;
  if not found or p_input->>'confirmed' is distinct from 'true' then return null;end if;
  amt:=(p_input->>'amount')::bigint;ch:=p_input->>'channel';ref:=trim(p_input->>'reference');
  select rb.amount-coalesce(sum(p.amount),0) into bal from public.ly_property_rebill_payment p where p.rebill_id=rb.id;
  if amt is null or amt not between 1 and bal or ch is null or ch not in ('cash','mtn_momo','orange_money') or ref is null or length(ref) not between 1 and 120 then return null;end if;
  if exists(select 1 from public.ly_property_payment p where p.org_id=p_org and p.channel=ch and p.reference=ref) or exists(select 1 from public.ly_property_batch b where b.org_id=p_org and b.channel=ch and b.reference=ref) or exists(select 1 from public.ly_property_declaration q where q.org_id=p_org and q.channel=ch and q.reference=ref) or exists(select 1 from public.ly_property_advance a2 where a2.org_id=p_org and a2.channel=ch and a2.reference=ref) or exists(select 1 from public.ly_property_advance_refund r where r.org_id=p_org and r.channel=ch and r.reference=ref) then return jsonb_build_object('ok',false,'error','duplicate_reference');end if;
  insert into public.ly_property_rebill_payment(id,org_id,rebill_id,amount,channel,reference,actor) values(eid,p_org,rb.id,amt,ch,ref,p_actor);
 elsif p_operation='record_rebill' and is_owner then
  select * into ex from public.ly_property_charge where id=(p_input->>'expense_id')::uuid and org_id=p_org and kind='expense';
  if not found then return null;end if;
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org and unit_id=ex.unit_id and ex.occurred_on between starts_on and ends_on;
  if not found then return null;end if;
  amt:=(p_input->>'amount')::bigint;note:=trim(p_input->>'note');
  if amt is null or amt not between 1 and ex.amount or note is null or length(note) not between 10 and 500 or p_input->>'authorized' is distinct from 'true' then return null;end if;
  insert into public.ly_property_rebill(id,org_id,expense_id,lease_id,amount,note,actor) values(eid,p_org,ex.id,l.id,amt,note,p_actor);
 elsif p_operation='contract_register' and is_owner then
  select * into l from public.ly_property_lease where id=(p_input->>'lease_id')::uuid and org_id=p_org;
  if not found then return null;end if;
  insert into public.ly_property_contract(id,org_id,lease_id,uploaded_by,mime,byte_count,sha256) values(eid,p_org,l.id,p_actor,p_input->>'mime',(p_input->>'byte_count')::integer,p_input->>'sha256');
 elsif p_operation='contract_revoke' and is_owner then
  select * into ct from public.ly_property_contract where id=(p_input->>'contract_id')::uuid and org_id=p_org;
  if not found then return null;end if;
  insert into public.ly_property_contract_revocation(contract_id,actor) values(ct.id,p_actor);
 else return null;end if;
 if p_operation in ('receive_advance','refund_advance','settle_rebill') then
  -- Snapshot created atomically with the confirmed movement, never with a draft.
  choice:=case p_operation when 'receive_advance' then 'advance' when 'refund_advance' then 'advance_refund' else 'rebill' end;
  if p_operation='receive_advance' then bal:=0; note:=null;
  elsif p_operation='refund_advance' then select * into l from public.ly_property_lease where id=av.lease_id and org_id=p_org;
  else select * into l from public.ly_property_lease where id=rb.lease_id and org_id=p_org;note:=rb.note;end if;
  insert into public.ly_property_finance_receipt(source_id,kind,org_id,tenant_id,snapshot)
  select eid,choice,p_org,tm.tenant_id,jsonb_build_object(
   'document_kind',choice,'number','LY-'||case choice when 'advance' then 'AVC' when 'advance_refund' then 'RAV' else 'CHG' end||'-'||replace(eid::text,'-',''),
   'landlord',o.name,'tenant',ta.display_name,'site',ss.name,'unit',uu.label,
   'due_on',(now() at time zone 'Africa/Douala')::date,'period',to_char(now() at time zone 'Africa/Douala','YYYY-MM'),
   'arrears',0,'rent',0,'due_balance_before',case when choice='advance' then amt else bal end,'total_before',case when choice='advance' then amt else bal end,
   'paid',amt,'remaining',case when choice='advance' then 0 else bal-amt end,'balance_before',bal,'balance_after',case when choice='advance' then amt else bal-amt end,
   'channel',ch,'reference',ref,'justification',note,'confirmed_by',actor.display_name,'confirmed_at',now(),'template_version',1)
  from public.ly_property_unit uu join public.ly_auth_sites ss on ss.id=uu.site_id join public.ly_auth_orgs o on o.id=uu.org_id
  join public.ly_auth_tenant_memberships tm on tm.id=l.membership_id join public.ly_auth_accounts ta on ta.id=tm.tenant_id
  join public.ly_auth_accounts actor on actor.id=p_actor where uu.id=l.unit_id and uu.org_id=p_org;
  if not found then raise check_violation using message='finance receipt missing identity';end if;
 end if;
 result:=jsonb_build_object('ok',true,'data',jsonb_build_object('id',eid,'allocations',alloc));
 insert into public.ly_property_bulk_event values(p_actor,p_org,p_device,eid,p_operation,p_input,result);
 return result;
exception when invalid_text_representation or datetime_field_overflow or invalid_datetime_format or numeric_value_out_of_range or not_null_violation or check_violation or unique_violation or foreign_key_violation then return jsonb_build_object('ok',false,'error','invalid_or_duplicate');
end$bulk$;
revoke all on function public.ly_property_bulk(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_property_bulk(uuid,uuid,uuid,text,jsonb) to service_role;

-- The capability grants a frozen journal only, never an authenticated account or contract.
create function public.ly_property_journal_share_read(p_hash text) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $journal_share$
 select jsonb_build_object('month',s.month,'rows',s.snapshot->'rows','expires_at',s.expires_at)
 from public.ly_property_journal_share s join public.ly_auth_devices d on d.id=s.device_id and d.account_id=s.actor and not d.revoked
 where p_hash ~ '^[a-f0-9]{64}$' and s.token_hash=p_hash and s.expires_at>now() and public.ly_bill_owner(s.actor,s.org_id) and public.ly_bill_active(s.org_id)
 and not exists(select 1 from public.ly_property_journal_share_revocation r where r.share_id=s.id)
$journal_share$;
revoke all on function public.ly_property_journal_share_read(text) from public,anon,authenticated;
grant execute on function public.ly_property_journal_share_read(text) to service_role;
create function public.ly_property_mail_on_receipt() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $mail_receipt$
begin
 if current_setting('loyable.business_restore',true)='on' then return new;end if;
 insert into public.ly_property_mail_job(org_id,membership_id,due_id,receipt_lookup,kind,stage,source)
 select new.org_id,m.id,d.id,new.lookup_id,'receipt','receipt','automatic'
 from public.ly_property_payment p join public.ly_property_due d on d.id=p.due_id and d.org_id=p.org_id join public.ly_property_lease l on l.id=d.lease_id and l.org_id=d.org_id join public.ly_auth_tenant_memberships m on m.id=l.membership_id and m.landlord_org_id=new.org_id and m.tenant_id=new.tenant_id
 where p.id=new.id and p.org_id=new.org_id and public.ly_property_mail_relation_active(d.id,m.id,d.org_id) on conflict do nothing;
 return new;
end$mail_receipt$;
revoke all on function public.ly_property_mail_on_receipt() from public,anon,authenticated;
grant execute on function public.ly_property_mail_on_receipt() to service_role;
create trigger ly_property_mail_receipt_after_insert after insert on public.ly_property_receipt for each row execute function public.ly_property_mail_on_receipt();

create function public.ly_property_mail_schedule() returns integer language plpgsql security invoker set search_path=pg_catalog,public as $mail_schedule$
declare n integer;today date:=(now() at time zone 'Africa/Douala')::date;
begin
 insert into public.ly_property_mail_job(org_id,membership_id,due_id,kind,stage,source)
 select d.org_id,m.id,d.id,'due',case today-d.due_on when -3 then 'before3' when 0 then 'due0' when 3 then 'late3' when 7 then 'late7' when 15 then 'late15' end,'automatic'
 from public.ly_property_due d join public.ly_property_lease l on l.id=d.lease_id and l.org_id=d.org_id join public.ly_auth_tenant_memberships m on m.id=l.membership_id and m.landlord_org_id=d.org_id and m.state='active' join public.ly_auth_accounts a on a.id=m.tenant_id and a.active
 where d.kind='rent' and today-d.due_on in (-3,0,3,7,15) and public.ly_bill_active(d.org_id)
 and public.ly_property_mail_relation_active(d.id,m.id,d.org_id)
 and d.amount>coalesce((select sum(p.amount) from public.ly_property_payment p where p.due_id=d.id and p.org_id=d.org_id),0)
 on conflict do nothing;
 get diagnostics n=row_count;return n;
end$mail_schedule$;
revoke all on function public.ly_property_mail_schedule() from public,anon,authenticated;
grant execute on function public.ly_property_mail_schedule() to service_role;

-- Revalidate live recipient and balance before a future transport reads a job. Never expose to app roles.
create function public.ly_property_mail_prepare(p_job uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $mail_prepare$
 select jsonb_build_object('id',j.id,'kind',j.kind,'stage',j.stage,'email',c.email,'civilite',c.civilite,'name',a.display_name,'locale',a.locale,'due_on',d.due_on,'due_id',d.id,'balance',d.amount-coalesce((select sum(p.amount) from public.ly_property_payment p where p.due_id=d.id and p.org_id=d.org_id),0),'receipt',case when j.kind='receipt' then r.snapshot||jsonb_build_object('lookup_id',r.lookup_id,'issued_at',r.issued_at) else null end)
 from public.ly_property_mail_job j join public.ly_property_due d on d.id=j.due_id and d.org_id=j.org_id join public.ly_property_lease l on l.id=d.lease_id and l.org_id=d.org_id join public.ly_auth_tenant_memberships m on m.id=j.membership_id and m.id=l.membership_id and m.landlord_org_id=j.org_id and m.state='active' join public.ly_auth_accounts a on a.id=m.tenant_id and a.active join public.ly_property_tenant_contact c on c.membership_id=m.id and c.org_id=j.org_id and c.email<>'' left join public.ly_property_receipt r on r.lookup_id=j.receipt_lookup and r.org_id=j.org_id and r.tenant_id=m.tenant_id
 where j.id=p_job and public.ly_bill_active(j.org_id) and public.ly_property_mail_relation_active(j.due_id,j.membership_id,j.org_id) and not exists(select 1 from public.ly_property_mail_cancelled c2 where c2.job_id=j.id) and not exists(select 1 from public.ly_property_mail_sent s where s.job_id=j.id) and ((j.kind='receipt' and r.lookup_id is not null) or (j.kind='due' and d.amount>coalesce((select sum(p.amount) from public.ly_property_payment p where p.due_id=d.id and p.org_id=d.org_id),0) and (j.source='manual' or (now() at time zone 'Africa/Douala')::date-j.created_at::date<=1)))
$mail_prepare$;
revoke all on function public.ly_property_mail_prepare(uuid) from public,anon,authenticated;
grant execute on function public.ly_property_mail_prepare(uuid) to service_role;

-- Internal delivery state: provider acceptance is not inferred from a reservation.
create table public.ly_property_mail_attempt(job_id uuid primary key references public.ly_property_mail_job(id),token uuid not null,phase text not null check(phase in ('reserved','dispatching','retry','unknown','accepted')),attempts integer not null check(attempts>0),lease_until timestamptz not null,next_try timestamptz not null default now());
alter table public.ly_property_mail_attempt enable row level security;
revoke all on public.ly_property_mail_attempt from public,anon,authenticated;
grant select,insert,update on public.ly_property_mail_attempt to service_role;

create function public.ly_property_mail_claim(p_job uuid,p_token uuid) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $claim$
declare result jsonb;
begin
 if p_job is null or p_token is null then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable-mail:'||p_job::text,0));
 result:=public.ly_property_mail_prepare(p_job);
 if result is null then return null;end if;
 insert into public.ly_property_mail_attempt(job_id,token,phase,attempts,lease_until)
 values(p_job,p_token,'reserved',1,clock_timestamp()+interval '5 minutes')
 on conflict(job_id) do update set token=excluded.token,phase='reserved',attempts=ly_property_mail_attempt.attempts+1,lease_until=excluded.lease_until
 where ly_property_mail_attempt.attempts<5 and ((ly_property_mail_attempt.phase='reserved' and ly_property_mail_attempt.lease_until<clock_timestamp()) or (ly_property_mail_attempt.phase='retry' and ly_property_mail_attempt.next_try<=clock_timestamp()));
 if not found then return null;end if;
 return result;
end$claim$;
create function public.ly_property_mail_dispatch(p_job uuid,p_token uuid) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $dispatch$
declare result jsonb;
begin
 perform pg_advisory_xact_lock(hashtextextended('loyable-mail:'||p_job::text,0));
 result:=public.ly_property_mail_prepare(p_job);
 if result is null then return null;end if;
 update public.ly_property_mail_attempt set phase='dispatching' where job_id=p_job and token=p_token and phase='reserved' and lease_until>clock_timestamp();
 if not found then return null;end if;
 return result;
end$dispatch$;
create function public.ly_property_mail_finish(p_job uuid,p_token uuid,p_outcome text,p_provider_id text default null) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $finish$
begin
 if p_outcome is null or p_outcome not in ('accepted','retry','unknown') or (p_outcome='accepted' and (p_provider_id is null or length(p_provider_id) not between 1 and 250)) or (p_outcome<>'accepted' and p_provider_id is not null) then return false;end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable-mail:'||p_job::text,0));
 update public.ly_property_mail_attempt set phase=p_outcome,next_try=clock_timestamp()+interval '15 minutes'
 where job_id=p_job and token=p_token and (phase='dispatching' or (phase='reserved' and p_outcome='retry'));
 if not found then return false;end if;
 if p_outcome='accepted' then insert into public.ly_property_mail_sent(job_id,provider_message_id) values(p_job,p_provider_id) on conflict(job_id) do nothing;end if;
 return true;
end$finish$;
revoke all on function public.ly_property_mail_claim(uuid,uuid),public.ly_property_mail_dispatch(uuid,uuid),public.ly_property_mail_finish(uuid,uuid,text,text) from public,anon,authenticated;
grant execute on function public.ly_property_mail_claim(uuid,uuid),public.ly_property_mail_dispatch(uuid,uuid),public.ly_property_mail_finish(uuid,uuid,text,text) to service_role;

-- CAP-16/22: service-only notification candidates. One event per device and
-- source version; accepted email is a distinct event from the pending due.
-- No tenant names, amounts, addresses or contact details are sent to push transport.
create function public.ly_property_owner_notification_candidates(p_limit integer default 100) returns table(event_key text,device_id uuid,account_id uuid,org_id uuid,kind text,locale text) language sql stable security invoker set search_path=pg_catalog,public as $notify$
 with events as (
  select j.org_id,'due:'||j.id::text||case when ms.job_id is not null then ':email_accepted' else ':pending' end as event_key,
    case when ms.job_id is not null then 'due_email_accepted' else 'due_pending' end as kind
  from public.ly_property_mail_job j
  join public.ly_property_due z on z.id=j.due_id and z.org_id=j.org_id
  left join public.ly_property_mail_sent ms on ms.job_id=j.id
  where j.kind='due' and public.ly_property_mail_relation_active(j.due_id,j.membership_id,j.org_id)
   and not exists(select 1 from public.ly_property_mail_cancelled c where c.job_id=j.id)
   and (now() at time zone 'Africa/Douala')::date-(j.created_at at time zone 'Africa/Douala')::date between 0 and 1
   and z.amount>coalesce((select sum(p.amount) from public.ly_property_payment p where p.due_id=z.id and p.org_id=z.org_id),0)
  union all
  select p.org_id,'renewal:'||p.id::text,'renewal'
  from (select distinct on (r.lease_id) r.* from public.ly_property_renewal_reminder r order by r.lease_id,r.created_at desc,r.id desc) p
  join public.ly_property_lease l on l.id=p.lease_id and l.org_id=p.org_id
  join public.ly_auth_tenant_memberships m on m.id=l.membership_id and m.landlord_org_id=l.org_id and m.state='active'
  join public.ly_auth_accounts t on t.id=m.tenant_id and t.active
  where p.remind_on<=(now() at time zone 'Africa/Douala')::date and l.ends_on>=(now() at time zone 'Africa/Douala')::date
   and not exists(select 1 from public.ly_property_lease_close c where c.lease_id=l.id)
   and not exists(select 1 from public.ly_property_lease_renewal n where n.previous_id=l.id)
 )
 select e.event_key,dv.id,a.id,e.org_id,e.kind,a.locale from events e
 join public.ly_auth_accounts a on a.org_id=e.org_id and public.ly_bill_owner(a.id,e.org_id)
 join public.ly_auth_devices dv on dv.account_id=a.id and not dv.revoked
 where public.ly_bill_active(e.org_id)
 order by e.event_key,dv.id limit greatest(0,least(coalesce(p_limit,100),1000))
$notify$;
revoke all on function public.ly_property_owner_notification_candidates(integer) from public,anon,authenticated;
grant execute on function public.ly_property_owner_notification_candidates(integer) to service_role;

-- ARC/RES/ASC: distinct entitlement, operational delegations and financial participation.
create table public.ly_architecture(org_id uuid primary key references public.ly_auth_orgs(id),premium_entitled boolean not null default false,multisite boolean not null default false,multi_owner boolean not null default false,multi_associate boolean not null default false,revision bigint not null default 0,check(premium_entitled or not(multisite or multi_owner or multi_associate)));
create table public.ly_manager_grant(org_id uuid not null,account_id uuid not null,site_id uuid not null,capability text not null check(capability in ('property','tenant','lease','payment','expense','deposit','reminder','report','supervision')),can_read boolean not null,can_write boolean not null,amount_limit bigint check(amount_limit between 0 and 1000000000),primary key(account_id,site_id,capability),foreign key(account_id,org_id) references public.ly_auth_accounts(id,org_id),foreign key(site_id,org_id) references public.ly_auth_sites(id,org_id),check(not can_write or can_read));
create table public.ly_manager_caretaker(org_id uuid not null,manager_id uuid not null,caretaker_id uuid not null,site_id uuid not null,primary key(caretaker_id,site_id),foreign key(manager_id,org_id) references public.ly_auth_accounts(id,org_id),foreign key(caretaker_id,org_id) references public.ly_auth_accounts(id,org_id),foreign key(site_id,org_id) references public.ly_auth_sites(id,org_id));
create table public.ly_associate_share(org_id uuid not null,account_id uuid not null,unit_id uuid not null,effective_month date not null check(extract(day from effective_month)=1),bps integer not null check(bps between 0 and 10000),basis text not null default 'unconfirmed' check(basis in ('unconfirmed','net_collected_rent')),convention text not null check(length(trim(convention)) between 5 and 160),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),primary key(account_id,unit_id,effective_month),foreign key(account_id,org_id) references public.ly_auth_accounts(id,org_id),foreign key(unit_id,org_id) references public.ly_property_unit(id,org_id));
create table public.ly_associate_payment(id uuid primary key,org_id uuid not null,account_id uuid not null,month date not null check(extract(day from month)=1),amount bigint not null check(amount between 1 and 1000000000),channel text not null check(channel in ('cash','mtn_momo','orange_money')),reference text not null check(length(trim(reference)) between 3 and 120),occurred_on date not null,actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),unique(org_id,channel,reference),foreign key(account_id,org_id) references public.ly_auth_accounts(id,org_id));
create table public.ly_associate_payment_reversal(payment_id uuid primary key references public.ly_associate_payment(id),actor uuid not null references public.ly_auth_accounts(id),reason text not null check(length(trim(reason)) between 10 and 500),created_at timestamptz not null default now());

create table public.ly_manager_task(id uuid primary key,org_id uuid not null,site_id uuid not null,caretaker_id uuid not null,title text not null check(length(trim(title)) between 3 and 160),note text not null check(length(note)<=500),due_on date,actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),foreign key(site_id,org_id) references public.ly_auth_sites(id,org_id),foreign key(caretaker_id,org_id) references public.ly_auth_accounts(id,org_id));
create table public.ly_manager_task_event(id uuid primary key,task_id uuid not null references public.ly_manager_task(id),actor uuid not null references public.ly_auth_accounts(id),state text not null check(state in ('in_progress','completed','cancelled')),note text not null check(length(note)<=500),created_at timestamptz not null default now());
create table public.ly_associate_scope(org_id uuid not null,account_id uuid not null,unit_id uuid not null,active boolean not null default true,primary key(account_id,unit_id),foreign key(account_id,org_id) references public.ly_auth_accounts(id,org_id),foreign key(unit_id,org_id) references public.ly_property_unit(id,org_id));
create table public.ly_associate_closed_month(org_id uuid not null,account_id uuid not null,month date not null,units jsonb not null,actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now(),primary key(account_id,month),foreign key(account_id,org_id) references public.ly_auth_accounts(id,org_id));
create table public.ly_associate_notice(id uuid primary key default gen_random_uuid(),org_id uuid not null,account_id uuid not null,kind text not null check(kind in ('share_changed','scope_changed','payment_recorded','payment_reversed','month_closed')),created_at timestamptz not null default now(),read_at timestamptz,foreign key(account_id,org_id) references public.ly_auth_accounts(id,org_id));
create table public.ly_associate_proof_access(org_id uuid not null,account_id uuid not null,proof_id uuid not null references public.ly_property_expense_proof(id),active boolean not null,actor uuid not null references public.ly_auth_accounts(id),primary key(account_id,proof_id),foreign key(account_id,org_id) references public.ly_auth_accounts(id,org_id));
create table public.ly_arch_event(org_id uuid not null,actor uuid not null,event_id uuid not null,operation text not null,input jsonb not null,result jsonb not null,created_at timestamptz not null default now(),primary key(org_id,actor,event_id));
do $arc$ declare t text;begin foreach t in array array['ly_architecture','ly_manager_grant','ly_manager_caretaker','ly_manager_task','ly_manager_task_event','ly_associate_share','ly_associate_payment','ly_associate_payment_reversal','ly_associate_scope','ly_associate_closed_month','ly_associate_notice','ly_associate_proof_access','ly_arch_event'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;end $arc$;
create function public.ly_arch_associate_enabled(p_org uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $arc$
 select public.ly_bill_active(p_org) and exists(select 1 from public.ly_architecture where org_id=p_org and premium_entitled and multi_associate)
$arc$;
create function public.ly_arch_manager_access(p_actor uuid,p_org uuid,p_site uuid,p_cap text,p_write boolean,p_amount bigint default null) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $arc$
 select public.ly_bill_active(p_org) and exists(select 1 from public.ly_auth_accounts a join public.ly_auth_scopes sc on sc.account_id=a.id and sc.org_id=a.org_id join public.ly_auth_sites st on st.id=sc.site_id and st.org_id=sc.org_id and st.active join public.ly_manager_grant g on g.account_id=a.id and g.site_id=sc.site_id and g.org_id=a.org_id where a.id=p_actor and a.org_id=p_org and a.role_code='manager' and a.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'] and sc.site_id=p_site and g.capability=p_cap and g.can_read and (not p_write or g.can_write and (p_amount is null or g.amount_limit is not null and p_amount between 1 and g.amount_limit)))
$arc$;
create function public.ly_arch_manager_operation(p_actor uuid,p_org uuid,p_op text,p jsonb) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $arc$
declare st uuid; cap text; amount_limit bigint; uid uuid; lid uuid; did uuid; financial boolean:=false;
begin
 -- Deliberately exclude inventory quantity changes, organization-wide reports, account/ownership writes and unsafe multi-target operations.
 case
 when p_op in ('create_building','create_unit') then st:=(p->>'site_id')::uuid;cap:='property';
 when p_op in ('rename_unit','save_unit_profile','unit_photo_prepare','unit_photo_register','unit_photo_get') then uid:=(p->>'unit_id')::uuid;cap:='property';
 when p_op='accounting_journal' then st:=nullif(p->>'site_id','')::uuid;cap:='report';if st is null then return false;end if;
 when p_op='save_tenant_contact' then select site_id into st from public.ly_auth_tenant_memberships where id=(p->>'membership_id')::uuid and landlord_org_id=p_org and state='active';cap:='tenant';
 when p_op='create_lease' then uid:=(p->>'unit_id')::uuid;cap:='lease';
 when p_op in ('create_due','generate_schedule','record_lease_notice','close_lease','renew_lease','save_renewal_reminder','contract_prepare','contract_register') then lid:=(p->>'lease_id')::uuid;cap:='lease';
 when p_op in ('contract_get','contract_revoke') then select lease_id into lid from public.ly_property_contract where id=(p->>'contract_id')::uuid and org_id=p_org;cap:='lease';
 when p_op='record_charge' then uid:=(p->>'unit_id')::uuid;cap:='expense';financial:=true;
 when p_op in ('expense_proof_prepare','expense_proof_register','expense_proof_get') then select unit_id into uid from public.ly_property_charge where id=(p->>'expense_id')::uuid and org_id=p_org;cap:='expense';
 when p_op in ('confirm_payment','import_arrears') then if p_op='confirm_payment' then did:=(p->>'due_id')::uuid;else lid:=(p->>'lease_id')::uuid;end if;cap:='payment';financial:=true;
 when p_op='decide_declaration' then select due_id,amount into did,amount_limit from public.ly_property_declaration where id=(p->>'declaration_id')::uuid and org_id=p_org;cap:='payment';
 when p_op='decide_lease_request' then select lease_id into lid from public.ly_property_lease_request where id=(p->>'request_id')::uuid and org_id=p_org;cap:='lease';
 when p_op in ('receive_advance','confirm_batch') then lid:=(p->>'lease_id')::uuid;cap:='payment';financial:=true;
 when p_op='record_rebill' then select unit_id into uid from public.ly_property_charge where id=(p->>'expense_id')::uuid and org_id=p_org;cap:='expense';financial:=true;
 when p_op='queue_manual_receipt_email' then select pp.due_id into did from public.ly_property_receipt r join public.ly_property_payment pp on pp.id=r.id where r.lookup_id=(p->>'lookup_id')::uuid and r.org_id=p_org;cap:='payment';
 when p_op='proof_get' then select due_id into did from public.ly_property_declaration where id=(p->>'declaration_id')::uuid and org_id=p_org;cap:='payment';
 when p_op in ('refund_advance','allocate_advance') then select lease_id into lid from public.ly_property_advance where id=(p->>'advance_id')::uuid and org_id=p_org;cap:='payment';financial:=true;
 when p_op='settle_rebill' then select lease_id into lid from public.ly_property_rebill where id=(p->>'rebill_id')::uuid and org_id=p_org;cap:='payment';financial:=true;
 when p_op='record_deposit' then lid:=(p->>'lease_id')::uuid;cap:='deposit';financial:=true;
 when p_op='draft_reminder' then did:=(p->>'due_id')::uuid;cap:='reminder';
 when p_op in ('decide_reminder','publish_rent_reminder','prepare_reminder_share','queue_manual_reminder_email','attest_external_reminder') then select due_id into did from public.ly_property_reminder where id=(p->>'reminder_id')::uuid and org_id=p_org;cap:='reminder';
 else return false;end case;
 if did is not null then select lease_id into lid from public.ly_property_due where id=did and org_id=p_org;end if;
 if lid is not null then select unit_id into uid from public.ly_property_lease where id=lid and org_id=p_org;end if;
 if uid is not null then select site_id into st from public.ly_property_unit where id=uid and org_id=p_org;end if;
 if financial then amount_limit:=(p->>'amount')::bigint;if amount_limit is null then return false;end if;end if;
 return coalesce(public.ly_arch_manager_access(p_actor,p_org,st,cap,p_op not in ('unit_photo_get','expense_proof_get','contract_get','proof_get','accounting_journal'),amount_limit),false);
exception when invalid_text_representation or numeric_value_out_of_range then return false;
end $arc$;
create function public.ly_arch_workspace(p_actor uuid,p_org uuid,p_device uuid,p_operation text,p jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $arc$
declare a public.ly_auth_accounts%rowtype; cfg public.ly_architecture%rowtype; owner boolean; eid uuid; target uuid; st uuid; uid uuid; effective date; bp integer; cap text; kind text; lim bigint; rowdata jsonb; old public.ly_arch_event%rowtype; result jsonb; selected uuid[]; m date; total bigint; revenue bigint; expenses bigint; share_value bigint; sent bigint; snapshot jsonb; proof_meta jsonb; task public.ly_manager_task%rowtype; task_state text; task_actor boolean;
begin
 select * into a from public.ly_auth_accounts where id=p_actor and org_id=p_org and active and not reset_pending and not password_change_required and discovery_completed and tour_completed and accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'];
 if not found or not public.ly_bill_active(p_org) or not exists(select 1 from public.ly_auth_devices where id=p_device and account_id=p_actor and not revoked) or jsonb_typeof(p) is distinct from 'object' then return null;end if;
 owner:=a.role_code='owner';
 select * into cfg from public.ly_architecture where org_id=p_org;
 if p_operation='architecture_status' and owner then
  return jsonb_build_object('ok',true,'data',jsonb_build_object('premium_entitled',coalesce(cfg.premium_entitled,false),'multisite',coalesce(cfg.multisite,(select count(*)>1 from public.ly_auth_sites where org_id=p_org and active)),'multi_owner',coalesce(cfg.multi_owner,exists(select 1 from public.ly_property_principal where org_id=p_org)),'multi_associate',coalesce(cfg.multi_associate,false),'revision',coalesce(cfg.revision,0)));
 elsif p_operation='architecture_members' and owner then
  return jsonb_build_object('ok',true,'data',jsonb_build_object('members',coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'name',x.display_name,'role',x.role_code,'active',x.active,'sites',(select coalesce(jsonb_agg(site_id),'[]') from public.ly_auth_scopes where account_id=x.id)) order by x.display_name) from public.ly_auth_accounts x where x.org_id=p_org and x.role_code in ('manager','concierge','associate')),'[]'),'sites',coalesce((select jsonb_agg(jsonb_build_object('id',id,'name',name)) from public.ly_auth_sites where org_id=p_org and active),'[]'),'units',coalesce((select jsonb_agg(jsonb_build_object('id',u.id,'label',u.label,'site_id',u.site_id,'building_id',(select pr.building_id from public.ly_property_unit_profile pr where pr.unit_id=u.id order by pr.created_at desc,pr.id desc limit 1))) from public.ly_property_unit u where u.org_id=p_org),'[]'),'buildings',coalesce((select jsonb_agg(jsonb_build_object('id',id,'name',name,'site_id',site_id)) from public.ly_property_building where org_id=p_org),'[]'),'grants',coalesce((select jsonb_agg(to_jsonb(g)) from public.ly_manager_grant g where g.org_id=p_org),'[]'),'associate_scopes',coalesce((select jsonb_agg(to_jsonb(sc)) from public.ly_associate_scope sc where sc.org_id=p_org),'[]'),'proofs',coalesce((select jsonb_agg(jsonb_build_object('id',pf.id,'unit_id',ch.unit_id,'description',ch.description,'date',ch.occurred_on,'mime',pf.mime)) from public.ly_property_expense_proof pf join public.ly_property_charge ch on ch.id=pf.expense_id where pf.org_id=p_org),'[]'),'proof_access',coalesce((select jsonb_agg(to_jsonb(pa)) from public.ly_associate_proof_access pa where pa.org_id=p_org),'[]'),'hierarchy',coalesce((select jsonb_agg(to_jsonb(h)) from public.ly_manager_caretaker h where h.org_id=p_org),'[]'),'shares',coalesce((select jsonb_agg(to_jsonb(sh)) from public.ly_associate_share sh where sh.org_id=p_org),'[]'),'payments',coalesce((select jsonb_agg(to_jsonb(vp)||jsonb_build_object('reversed',r.payment_id is not null)) from public.ly_associate_payment vp left join public.ly_associate_payment_reversal r on r.payment_id=vp.id where vp.org_id=p_org),'[]')));
 elsif p_operation='associate_notification_read' and a.role_code='associate' then
  if not public.ly_arch_associate_enabled(p_org) then return null;end if;
  update public.ly_associate_notice set read_at=coalesce(read_at,now()) where id=(p->>'id')::uuid and org_id=p_org and account_id=p_actor;
  if not found then return null;end if;return jsonb_build_object('ok',true,'data',jsonb_build_object('read',true));
 elsif p_operation='associate_proof_get' and a.role_code='associate' then
  if not public.ly_arch_associate_enabled(p_org) then return null;end if;
  select jsonb_build_object('id',pf.id,'expense_id',pf.expense_id,'org_id',pf.org_id,'uploaded_by',pf.uploaded_by,'mime',pf.mime,'byte_count',pf.byte_count,'sha256',pf.sha256) into proof_meta
  from public.ly_property_expense_proof pf join public.ly_associate_proof_access pa on pa.proof_id=pf.id and pa.org_id=pf.org_id and pa.account_id=p_actor and pa.active join public.ly_property_charge ch on ch.id=pf.expense_id and ch.org_id=pf.org_id join public.ly_property_unit u on u.id=ch.unit_id and u.org_id=pf.org_id join public.ly_associate_scope sc on sc.account_id=p_actor and sc.unit_id=u.id and sc.active join public.ly_auth_scopes ats on ats.account_id=p_actor and ats.site_id=u.site_id and ats.org_id=p_org join public.ly_auth_sites st on st.id=u.site_id and st.active
  where pf.id=(p->>'proof_id')::uuid and pf.org_id=p_org and exists(select 1 from public.ly_associate_share sh where sh.account_id=p_actor and sh.unit_id=u.id and sh.effective_month<=date_trunc('month',ch.occurred_on)::date);
  if proof_meta is null then return null;end if;return jsonb_build_object('ok',true,'data',proof_meta);
 elsif p_operation='manager_view' and a.role_code='manager' then
  return jsonb_build_object('ok',true,'data',jsonb_build_object(
   'units',coalesce((select jsonb_agg(jsonb_build_object('id',u.id,'label',u.label,'site_id',u.site_id,'site',st.name)) from public.ly_property_unit u join public.ly_auth_sites st on st.id=u.site_id where u.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'property',false)),'[]'),
   'buildings',coalesce((select jsonb_agg(jsonb_build_object('id',b.id,'name',b.name,'site_id',b.site_id)) from public.ly_property_building b where b.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,b.site_id,'property',false)),'[]'),
   'payment_leases',coalesce((select jsonb_agg(jsonb_build_object('id',l.id,'unit',u.label,'site_id',u.site_id)) from public.ly_property_lease l join public.ly_property_unit u on u.id=l.unit_id where l.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'payment',false)),'[]'),
   'advances',coalesce((select jsonb_agg(jsonb_build_object('id',ad.id,'lease_id',ad.lease_id,'unit',u.label,'site_id',u.site_id,'reference',ad.reference,'balance',ad.amount-coalesce((select sum(aa.amount) from public.ly_property_advance_allocation aa where aa.advance_id=ad.id),0)-coalesce((select sum(r.amount) from public.ly_property_advance_refund r where r.advance_id=ad.id),0))) from public.ly_property_advance ad join public.ly_property_lease l on l.id=ad.lease_id join public.ly_property_unit u on u.id=l.unit_id where ad.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'payment',false)),'[]'),
   'rebills',coalesce((select jsonb_agg(jsonb_build_object('id',rb.id,'lease_id',rb.lease_id,'unit',u.label,'site_id',u.site_id,'amount',rb.amount,'balance',rb.amount-coalesce((select sum(pmt.amount) from public.ly_property_rebill_payment pmt where pmt.rebill_id=rb.id),0))) from public.ly_property_rebill rb join public.ly_property_lease l on l.id=rb.lease_id join public.ly_property_unit u on u.id=l.unit_id where rb.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'payment',false)),'[]'),
   'declarations',coalesce((select jsonb_agg(jsonb_build_object('id',de.id,'due_id',de.due_id,'unit',u.label,'site_id',u.site_id,'amount',de.amount,'reference',de.reference,'state',coalesce(dd.decision,'pending'),'proof_id',pf.id)) from public.ly_property_declaration de join public.ly_property_due du on du.id=de.due_id join public.ly_property_lease l on l.id=du.lease_id join public.ly_property_unit u on u.id=l.unit_id left join public.ly_property_declaration_decision dd on dd.declaration_id=de.id left join public.ly_property_declaration_proof pf on pf.declaration_id=de.id where de.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'payment',false)),'[]'),
   'lease_requests',coalesce((select jsonb_agg(jsonb_build_object('id',lr.id,'unit',u.label,'site_id',u.site_id,'kind',lr.kind,'proposed_on',lr.proposed_on,'note',lr.note,'state',coalesce(ld.decision,'pending'))) from public.ly_property_lease_request lr join public.ly_property_lease l on l.id=lr.lease_id join public.ly_property_unit u on u.id=l.unit_id left join public.ly_property_lease_request_decision ld on ld.request_id=lr.id where lr.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'lease',false)),'[]'),
   'contracts',coalesce((select jsonb_agg(jsonb_build_object('id',ct.id,'lease_id',ct.lease_id,'unit',u.label,'site_id',u.site_id,'mime',ct.mime,'revoked',v.contract_id is not null)) from public.ly_property_contract ct join public.ly_property_lease l on l.id=ct.lease_id join public.ly_property_unit u on u.id=l.unit_id left join public.ly_property_contract_revocation v on v.contract_id=ct.id where ct.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'lease',false)),'[]'),
   'expense_proofs',coalesce((select jsonb_agg(jsonb_build_object('id',pf.id,'expense_id',pf.expense_id,'description',ch.description,'site_id',u.site_id,'mime',pf.mime)) from public.ly_property_expense_proof pf join public.ly_property_charge ch on ch.id=pf.expense_id join public.ly_property_unit u on u.id=ch.unit_id where pf.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'expense',false)),'[]'),
   'expense_units',coalesce((select jsonb_agg(jsonb_build_object('id',u.id,'label',u.label,'site_id',u.site_id)) from public.ly_property_unit u where u.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'expense',false)),'[]'),
   'lease_units',coalesce((select jsonb_agg(jsonb_build_object('id',u.id,'label',u.label,'site_id',u.site_id)) from public.ly_property_unit u where u.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'lease',false)),'[]'),
   'sites',coalesce((select jsonb_agg(jsonb_build_object('id',st.id,'name',st.name)) from public.ly_auth_sites st join public.ly_auth_scopes sc on sc.site_id=st.id and sc.org_id=st.org_id where st.org_id=p_org and st.active and sc.account_id=p_actor),'[]'),
   'lease_memberships',coalesce((select jsonb_agg(jsonb_build_object('id',tm.id,'name',ta.display_name,'site_id',tm.site_id)) from public.ly_auth_tenant_memberships tm join public.ly_auth_accounts ta on ta.id=tm.tenant_id and ta.active where tm.landlord_org_id=p_org and tm.state='active' and public.ly_arch_manager_access(p_actor,p_org,tm.site_id,'lease',false)),'[]'),
   'deposit_leases',coalesce((select jsonb_agg(jsonb_build_object('id',l.id,'unit',u.label,'site_id',u.site_id,'held',coalesce((select sum(case when dp.kind='received' then dp.amount else -dp.amount end) from public.ly_property_deposit dp where dp.lease_id=l.id),0))) from public.ly_property_lease l join public.ly_property_unit u on u.id=l.unit_id where l.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'deposit',false)),'[]'),
   'reminder_dues',coalesce((select jsonb_agg(jsonb_build_object('id',d.id,'unit',u.label,'site_id',u.site_id,'due_on',d.due_on,'balance',d.amount-coalesce((select sum(amount) from public.ly_property_payment where due_id=d.id),0))) from public.ly_property_due d join public.ly_property_lease l on l.id=d.lease_id join public.ly_property_unit u on u.id=l.unit_id where d.org_id=p_org and d.due_on<(now() at time zone 'Africa/Douala')::date and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'reminder',false)),'[]'),
   'reminders',coalesce((select jsonb_agg(jsonb_build_object('id',r.id,'unit',u.label,'site_id',u.site_id,'due_id',d.id,'level',r.level,'balance',r.balance,'state',coalesce(v.decision,'draft'),'published',pub.reminder_id is not null)) from public.ly_property_reminder r join public.ly_property_due d on d.id=r.due_id join public.ly_property_lease l on l.id=d.lease_id join public.ly_property_unit u on u.id=l.unit_id left join public.ly_property_reminder_decision v on v.reminder_id=r.id left join public.ly_property_reminder_delivery pub on pub.reminder_id=r.id where r.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'reminder',false)),'[]'),
   'reports',coalesce((select jsonb_agg(jsonb_build_object('site_id',st.id,'site',st.name,'units',(select count(*) from public.ly_property_unit u where u.org_id=p_org and u.site_id=st.id),'expected',(select coalesce(sum(d.amount),0) from public.ly_property_due d join public.ly_property_lease l on l.id=d.lease_id join public.ly_property_unit u on u.id=l.unit_id where u.org_id=p_org and u.site_id=st.id and d.due_on>=date_trunc('month',now() at time zone 'Africa/Douala')::date and d.due_on<(date_trunc('month',now() at time zone 'Africa/Douala')+interval '1 month')::date),'collected',(select coalesce(sum(pp.amount),0) from public.ly_property_payment pp join public.ly_property_due d on d.id=pp.due_id join public.ly_property_lease l on l.id=d.lease_id join public.ly_property_unit u on u.id=l.unit_id where u.org_id=p_org and u.site_id=st.id and (pp.confirmed_at at time zone 'Africa/Douala')::date>=date_trunc('month',now() at time zone 'Africa/Douala')::date and (pp.confirmed_at at time zone 'Africa/Douala')::date<(date_trunc('month',now() at time zone 'Africa/Douala')+interval '1 month')::date),'expense',(select coalesce(sum(ch.amount),0) from public.ly_property_charge ch join public.ly_property_unit u on u.id=ch.unit_id where u.org_id=p_org and u.site_id=st.id and ch.kind='expense' and ch.occurred_on>=date_trunc('month',now() at time zone 'Africa/Douala')::date and ch.occurred_on<(date_trunc('month',now() at time zone 'Africa/Douala')+interval '1 month')::date))) from public.ly_auth_sites st where st.org_id=p_org and st.active and public.ly_arch_manager_access(p_actor,p_org,st.id,'report',false)),'[]'),
   'leases',coalesce((select jsonb_agg(jsonb_build_object('id',l.id,'unit_id',l.unit_id,'site_id',u.site_id,'unit',u.label,'starts_on',l.starts_on,'ends_on',l.ends_on,'monthly_rent',l.monthly_rent)) from public.ly_property_lease l join public.ly_property_unit u on u.id=l.unit_id where l.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'lease',false)),'[]'),
   'dues',coalesce((select jsonb_agg(jsonb_build_object('id',d.id,'unit',u.label,'site_id',u.site_id,'lease_id',l.id,'due_on',d.due_on,'amount',d.amount,'balance',d.amount-coalesce((select sum(amount) from public.ly_property_payment where due_id=d.id),0))) from public.ly_property_due d join public.ly_property_lease l on l.id=d.lease_id join public.ly_property_unit u on u.id=l.unit_id where d.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'payment',false)),'[]'),
   'charges',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'unit_id',u.id,'kind',c.kind,'unit',u.label,'site_id',u.site_id,'description',c.description,'amount',c.amount,'occurred_on',c.occurred_on)) from public.ly_property_charge c join public.ly_property_unit u on u.id=c.unit_id where c.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'expense',false)),'[]'),
   'tenants',coalesce((select jsonb_agg(jsonb_build_object('id',tm.id,'name',ta.display_name,'site_id',tm.site_id,'phone',coalesce(tc.phone,''),'email',coalesce(tc.email,''),'civilite',coalesce(tc.civilite,''),'contact_name',coalesce(tc.contact_name,''),'contact_phone',coalesce(tc.contact_phone,''))) from public.ly_auth_tenant_memberships tm join public.ly_auth_accounts ta on ta.id=tm.tenant_id and ta.active left join public.ly_property_tenant_contact tc on tc.membership_id=tm.id and tc.org_id=tm.landlord_org_id where tm.landlord_org_id=p_org and tm.state='active' and public.ly_arch_manager_access(p_actor,p_org,tm.site_id,'tenant',false)),'[]'),
   'caretakers',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'name',c.display_name,'site_id',h.site_id)) from public.ly_manager_caretaker h join public.ly_auth_accounts c on c.id=h.caretaker_id and c.active where h.org_id=p_org and h.manager_id=p_actor and public.ly_arch_manager_access(p_actor,p_org,h.site_id,'supervision',false)),'[]'),
   'grants',coalesce((select jsonb_agg(to_jsonb(g)) from public.ly_manager_grant g join public.ly_auth_scopes sc on sc.account_id=g.account_id and sc.site_id=g.site_id and sc.org_id=g.org_id where g.account_id=p_actor and g.org_id=p_org),'[]')));
 elsif p_operation='associate_view' and (a.role_code='associate' or owner) then
  if not public.ly_arch_associate_enabled(p_org) then return null;end if;
  target:=case when owner then (p->>'account_id')::uuid else p_actor end;
  if not exists(select 1 from public.ly_auth_accounts where id=target and org_id=p_org and role_code='associate' and active) then return null;end if;
  m:=(p->>'month')::date;if m is null or extract(day from m)<>1 then return null;end if;
  -- Only own positive versioned shares and currently authorized sites; no tenant identity or raw journal.
  with scoped as (select distinct on (sh.unit_id) sh.unit_id,sh.bps,sh.basis,sh.convention from public.ly_associate_share sh join public.ly_property_unit u on u.id=sh.unit_id and u.org_id=sh.org_id join public.ly_associate_scope aps on aps.account_id=target and aps.unit_id=u.id and aps.active join public.ly_auth_scopes sc on sc.account_id=target and sc.org_id=p_org and sc.site_id=u.site_id join public.ly_auth_sites si on si.id=u.site_id and si.active where sh.org_id=p_org and sh.account_id=target and sh.effective_month<=m order by sh.unit_id,sh.effective_month desc),
  calc as (select u.id,u.label,sh.bps,sh.basis,sh.convention,
   coalesce((select sum(d.amount) from public.ly_property_due d join public.ly_property_lease l on l.id=d.lease_id where l.unit_id=u.id and d.due_on>=m and d.due_on<m+interval '1 month'),0) expected,
   coalesce((select sum(d.amount-coalesce((select sum(pp.amount) from public.ly_property_payment pp where pp.due_id=d.id),0)) from public.ly_property_due d join public.ly_property_lease l on l.id=d.lease_id where l.unit_id=u.id and d.due_on<=least((now() at time zone 'Africa/Douala')::date,(m+interval '1 month - 1 day')::date)),0) arrears,
   coalesce((select sum(pp.amount) from public.ly_property_payment pp join public.ly_property_due d on d.id=pp.due_id join public.ly_property_lease l on l.id=d.lease_id where l.unit_id=u.id and (pp.confirmed_at at time zone 'Africa/Douala')::date>=m and (pp.confirmed_at at time zone 'Africa/Douala')::date<m+interval '1 month'),0) collected,
   coalesce((select sum(c.amount) from public.ly_property_charge c where c.unit_id=u.id and c.kind='expense' and c.occurred_on>=m and c.occurred_on<m+interval '1 month'),0) expense,
   exists(select 1 from public.ly_property_principal_assignment pa where pa.unit_id=u.id and pa.effective_month<=m) third_party
   from scoped sh join public.ly_property_unit u on u.id=sh.unit_id)
  select coalesce(jsonb_agg(jsonb_build_object('id',id,'label',label,'bps',bps,'expected',expected,'arrears',arrears,'collected',collected,'expense',expense,'net',collected-expense,'share',case when third_party or basis<>'net_collected_rent' then null else round(greatest(0,collected-expense)*bps/10000.0) end,'third_party',third_party,'basis',basis) order by label),'[]'),case when bool_and(not third_party and basis='net_collected_rent') then sum(round(greatest(0,collected-expense)*bps/10000.0)) else null end into rowdata,share_value from calc;
  select units into snapshot from public.ly_associate_closed_month where org_id=p_org and account_id=target and month=m;
  if found then
   select coalesce(jsonb_agg(j),'[]'),case when bool_and(j->>'share' is not null) then sum((j->>'share')::bigint) else null end into rowdata,share_value from jsonb_array_elements(snapshot) j join public.ly_associate_scope sc on sc.account_id=target and sc.unit_id=(j->>'id')::uuid and sc.active join public.ly_property_unit u on u.id=sc.unit_id and u.org_id=p_org join public.ly_auth_scopes ats on ats.account_id=target and ats.site_id=u.site_id and ats.org_id=p_org join public.ly_auth_sites st on st.id=u.site_id and st.active;
  end if;
  select coalesce(sum(vp.amount),0) into sent from public.ly_associate_payment vp where vp.org_id=p_org and vp.account_id=target and vp.month=m and not exists(select 1 from public.ly_associate_payment_reversal r where r.payment_id=vp.id);
  return jsonb_build_object('ok',true,'data',jsonb_build_object('month',m,'units',rowdata,'closed',snapshot is not null,'notices',coalesce((select jsonb_agg(jsonb_build_object('id',n.id,'kind',n.kind,'created_at',n.created_at,'read_at',n.read_at) order by n.created_at desc) from (select * from public.ly_associate_notice where org_id=p_org and account_id=target order by created_at desc limit 50)n),'[]'),'proofs',coalesce((select jsonb_agg(jsonb_build_object('id',pf.id,'unit',u.label,'description',ch.description,'mime',pf.mime)) from public.ly_associate_proof_access pa join public.ly_property_expense_proof pf on pf.id=pa.proof_id join public.ly_property_charge ch on ch.id=pf.expense_id join public.ly_property_unit u on u.id=ch.unit_id where pa.org_id=p_org and pa.account_id=target and pa.active and ch.occurred_on>=m and ch.occurred_on<m+interval '1 month' and exists(select 1 from jsonb_array_elements(rowdata) j where j->>'id'=u.id::text)),'[]'),'indicative_share',share_value,'paid',sent,'balance',case when share_value is null then null else share_value-sent end,'payments',coalesce((select jsonb_agg(jsonb_build_object('id',vp.id,'amount',vp.amount,'occurred_on',vp.occurred_on,'reference',vp.reference,'channel',vp.channel,'reversed',r.payment_id is not null)) from public.ly_associate_payment vp left join public.ly_associate_payment_reversal r on r.payment_id=vp.id where vp.org_id=p_org and vp.account_id=target and vp.month=m),'[]')));
 end if;

 if p_operation='supervision_tasks' and (owner or a.role_code in ('manager','concierge')) then
  return jsonb_build_object('ok',true,'data',jsonb_build_object('tasks',coalesce((select jsonb_agg(jsonb_build_object('id',t.id,'site_id',t.site_id,'caretaker_id',t.caretaker_id,'caretaker',ca.display_name,'title',t.title,'note',t.note,'due_on',t.due_on,'state',coalesce((select e.state from public.ly_manager_task_event e where e.task_id=t.id order by e.created_at desc,e.id desc limit 1),'assigned')) order by t.created_at desc) from public.ly_manager_task t join public.ly_auth_accounts ca on ca.id=t.caretaker_id where t.org_id=p_org and (owner or a.role_code='manager' and public.ly_arch_manager_access(p_actor,p_org,t.site_id,'supervision',false) and exists(select 1 from public.ly_manager_caretaker h where h.manager_id=p_actor and h.caretaker_id=t.caretaker_id and h.site_id=t.site_id and h.org_id=p_org) or a.role_code='concierge' and t.caretaker_id=p_actor and exists(select 1 from public.ly_auth_scopes sc where sc.account_id=p_actor and sc.site_id=t.site_id and sc.org_id=p_org))),'[]')));
 end if;
 if p_operation in ('supervision_task_create','supervision_task_state') then
  eid:=(p->>'event_id')::uuid;if eid is null then return null;end if;
  perform pg_advisory_xact_lock(hashtextextended('loyable-property:'||p_org::text,0));
  select * into old from public.ly_arch_event where org_id=p_org and actor=p_actor and event_id=eid;
  if p_operation='supervision_task_create' then
   st:=(p->>'site_id')::uuid;target:=(p->>'caretaker_id')::uuid;
   if not (owner or a.role_code='manager' and public.ly_arch_manager_access(p_actor,p_org,st,'supervision',true) and exists(select 1 from public.ly_manager_caretaker h where h.manager_id=p_actor and h.caretaker_id=target and h.site_id=st and h.org_id=p_org)) or not exists(select 1 from public.ly_auth_accounts ca join public.ly_auth_scopes sc on sc.account_id=ca.id and sc.org_id=ca.org_id where ca.id=target and ca.org_id=p_org and ca.role_code='concierge' and ca.active and sc.site_id=st) then return null;end if;
   if old.event_id is not null then if old.operation=p_operation and old.input=p then return old.result;else return jsonb_build_object('ok',false,'error','event_conflict');end if;end if;
   insert into public.ly_manager_task(id,org_id,site_id,caretaker_id,title,note,due_on,actor) values(eid,p_org,st,target,trim(p->>'title'),trim(coalesce(p->>'note','')),nullif(p->>'due_on','')::date,p_actor);
  else
   select * into task from public.ly_manager_task where id=(p->>'task_id')::uuid and org_id=p_org;
   if not found then return null;end if;
   task_actor:=a.role_code='concierge' and task.caretaker_id=p_actor and exists(select 1 from public.ly_auth_scopes sc where sc.account_id=p_actor and sc.org_id=p_org and sc.site_id=task.site_id);
   if not (owner or task_actor or a.role_code='manager' and public.ly_arch_manager_access(p_actor,p_org,task.site_id,'supervision',true) and exists(select 1 from public.ly_manager_caretaker h where h.manager_id=p_actor and h.caretaker_id=task.caretaker_id and h.site_id=task.site_id and h.org_id=p_org)) then return null;end if;
   if old.event_id is not null then if old.operation=p_operation and old.input=p then return old.result;else return jsonb_build_object('ok',false,'error','event_conflict');end if;end if;
   kind:=p->>'state';select coalesce((select e.state from public.ly_manager_task_event e where e.task_id=task.id order by e.created_at desc,e.id desc limit 1),'assigned') into task_state;
   if task_state in ('completed','cancelled') or kind not in ('in_progress','completed','cancelled') or kind='cancelled' and task_actor or kind=task_state then return null;end if;
   insert into public.ly_manager_task_event(id,task_id,actor,state,note) values(eid,task.id,p_actor,kind,trim(coalesce(p->>'note','')));
  end if;
  result:=jsonb_build_object('ok',true,'data',jsonb_build_object('id',eid));
  insert into public.ly_arch_event(org_id,actor,event_id,operation,input,result) values(p_org,p_actor,eid,p_operation,p,result);return result;
 end if;
 if not owner then return null;end if;
 eid:=(p->>'event_id')::uuid;if eid is null then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable-property:'||p_org::text,0));
 select * into cfg from public.ly_architecture where org_id=p_org;
 select * into old from public.ly_arch_event where org_id=p_org and actor=p_actor and event_id=eid;
 if found then if old.operation=p_operation and old.input=p then return old.result;else return jsonb_build_object('ok',false,'error','event_conflict');end if;end if;
 target:=nullif(p->>'account_id','')::uuid;
 if p_operation='architecture_save' then
  if jsonb_typeof(p->'multisite') is distinct from 'boolean' or jsonb_typeof(p->'multi_owner') is distinct from 'boolean' or jsonb_typeof(p->'multi_associate') is distinct from 'boolean' then return null;end if;
  if ((p->>'multisite')::boolean or (p->>'multi_owner')::boolean or (p->>'multi_associate')::boolean) and not coalesce(cfg.premium_entitled,false) then return null;end if;
  if not (p->>'multisite')::boolean and (select count(*) from public.ly_auth_sites where org_id=p_org and active)>1 then return null;end if;
  insert into public.ly_architecture(org_id,premium_entitled,multisite,multi_owner,multi_associate,revision) values(p_org,coalesce(cfg.premium_entitled,false),(p->>'multisite')::boolean,(p->>'multi_owner')::boolean,(p->>'multi_associate')::boolean,1) on conflict(org_id) do update set multisite=excluded.multisite,multi_owner=excluded.multi_owner,multi_associate=excluded.multi_associate,revision=ly_architecture.revision+1;
 elsif p_operation='architecture_site_create' then
  if length(trim(coalesce(p->>'name',''))) not between 1 and 120 or exists(select 1 from public.ly_auth_sites where org_id=p_org and active and lower(trim(name))=lower(trim(p->>'name'))) then return null;end if;
  if exists(select 1 from public.ly_auth_sites where org_id=p_org and active) and not(coalesce(cfg.premium_entitled,false) and coalesce(cfg.multisite,false)) then return null;end if;
  insert into public.ly_auth_sites(id,org_id,name) values(eid,p_org,trim(p->>'name'));
 elsif p_operation='member_active' then
  if jsonb_typeof(p->'active') is distinct from 'boolean' or not exists(select 1 from public.ly_auth_accounts where id=target and org_id=p_org and role_code in ('manager','concierge','associate')) then return null;end if;
  if (p->>'active')::boolean and exists(select 1 from public.ly_auth_accounts where id=target and role_code='associate') and not public.ly_arch_associate_enabled(p_org) then return null;end if;
  update public.ly_auth_accounts set active=(p->>'active')::boolean where id=target and org_id=p_org;
  update public.ly_auth_devices set revoked=true where account_id=target;
 elsif p_operation='member_sites' then
  if not exists(select 1 from public.ly_auth_accounts where id=target and org_id=p_org and role_code in ('manager','concierge','associate')) or jsonb_typeof(p->'site_ids') is distinct from 'array' or jsonb_array_length(p->'site_ids') not between 1 and 50 then return null;end if;
  select array_agg(distinct val::uuid) into selected from jsonb_array_elements_text(p->'site_ids') as e(val);
  if cardinality(selected)<>jsonb_array_length(p->'site_ids') or exists(select 1 from unnest(selected) as un(id) where not exists(select 1 from public.ly_auth_sites where id=un.id and org_id=p_org and active)) then return null;end if;
  delete from public.ly_manager_grant where account_id=target and org_id=p_org and not(site_id=any(selected));
  delete from public.ly_manager_caretaker where org_id=p_org and (manager_id=target or caretaker_id=target) and not(site_id=any(selected));
  delete from public.ly_auth_scopes where account_id=target and org_id=p_org and not(site_id=any(selected));
  insert into public.ly_auth_scopes(account_id,org_id,site_id) select target,p_org,un.id from unnest(selected) as un(id) on conflict do nothing;
  update public.ly_auth_devices set revoked=true where account_id=target;
 elsif p_operation='manager_grant' then
  st:=(p->>'site_id')::uuid;cap:=p->>'capability';lim:=nullif(p->>'amount_limit','')::bigint;
  if jsonb_typeof(p->'read') is distinct from 'boolean' or jsonb_typeof(p->'write') is distinct from 'boolean' or not exists(select 1 from public.ly_auth_accounts x join public.ly_auth_scopes sc on sc.account_id=x.id and sc.org_id=x.org_id where x.id=target and x.org_id=p_org and x.role_code='manager' and sc.site_id=st) then return null;end if;
  insert into public.ly_manager_grant values(p_org,target,st,cap,(p->>'read')::boolean,(p->>'write')::boolean,lim) on conflict(account_id,site_id,capability) do update set can_read=excluded.can_read,can_write=excluded.can_write,amount_limit=excluded.amount_limit;
 elsif p_operation='manager_assign_caretaker' then
  if jsonb_typeof(p->'assigned') is distinct from 'boolean' then return null;end if;
  st:=(p->>'site_id')::uuid;
  if not exists(select 1 from public.ly_auth_accounts x join public.ly_auth_scopes sc on sc.account_id=x.id and sc.org_id=x.org_id where x.id=target and x.org_id=p_org and x.role_code='manager' and sc.site_id=st) or not exists(select 1 from public.ly_auth_accounts x join public.ly_auth_scopes sc on sc.account_id=x.id and sc.org_id=x.org_id where x.id=(p->>'caretaker_id')::uuid and x.org_id=p_org and x.role_code='concierge' and sc.site_id=st) then return null;end if;
  if p->>'assigned'='false' then delete from public.ly_manager_caretaker where org_id=p_org and caretaker_id=(p->>'caretaker_id')::uuid and site_id=st and manager_id=target;
  else insert into public.ly_manager_caretaker values(p_org,target,(p->>'caretaker_id')::uuid,st) on conflict(caretaker_id,site_id) do update set manager_id=excluded.manager_id;end if;
 elsif p_operation='associate_share' then
  if not public.ly_arch_associate_enabled(p_org) or not exists(select 1 from public.ly_auth_accounts where id=target and org_id=p_org and role_code='associate' and active) or p->>'confirmed' is distinct from 'true' then return null;end if;
  effective:=(p->>'month')::date;bp:=(p->>'bps')::integer;kind:=p->>'scope_kind';
  if coalesce(p->>'basis','unconfirmed') not in ('unconfirmed','net_collected_rent') or effective is null or effective<date_trunc('month',now() at time zone 'Africa/Douala')::date or extract(day from effective)<>1 or bp is null or bp not between 0 and 10000 or length(trim(coalesce(p->>'convention',''))) not between 5 and 160 then return null;end if;
  select array_agg(u.id) into selected from public.ly_property_unit u where u.org_id=p_org and (kind='organization' or kind='site' and u.site_id=(p->>'scope_id')::uuid or kind='building' and (select pr.building_id from public.ly_property_unit_profile pr where pr.unit_id=u.id order by pr.created_at desc,pr.id desc limit 1)=(p->>'scope_id')::uuid or kind='unit' and u.id=(p->>'scope_id')::uuid or kind='units' and p->'unit_ids' ? u.id::text);
  if kind='units' and (jsonb_typeof(p->'unit_ids') is distinct from 'array' or cardinality(selected) is distinct from jsonb_array_length(p->'unit_ids')) then return null;end if;
  if coalesce(cardinality(selected),0)=0 or exists(select 1 from public.ly_property_unit u where u.id=any(selected) and not exists(select 1 from public.ly_auth_scopes sc where sc.account_id=target and sc.org_id=p_org and sc.site_id=u.site_id)) then return null;end if;
  if exists(select 1 from public.ly_associate_share sh where sh.account_id=target and sh.unit_id=any(selected) and sh.effective_month>=effective) then return null;end if;
  -- Test all future boundaries, including already scheduled changes by other associates.
  if exists(select 1 from unnest(selected) as un(id) cross join lateral (select effective as boundary union select sh.effective_month from public.ly_associate_share sh where sh.unit_id=un.id and sh.effective_month>=effective) b where bp+coalesce((select sum(x.bps) from (select distinct on (sh.account_id) sh.bps from public.ly_associate_share sh where sh.unit_id=un.id and sh.account_id<>target and sh.effective_month<=b.boundary order by sh.account_id,sh.effective_month desc)x),0)>10000) then return jsonb_build_object('ok',false,'error','share_over_100');end if;
  insert into public.ly_associate_share(org_id,account_id,unit_id,effective_month,bps,basis,convention,actor) select p_org,target,un.id,effective,bp,coalesce(p->>'basis','unconfirmed'),trim(p->>'convention'),p_actor from unnest(selected) as un(id);
  insert into public.ly_associate_scope(org_id,account_id,unit_id,active) select p_org,target,un.id,true from unnest(selected) as un(id) on conflict(account_id,unit_id) do update set active=true;
  insert into public.ly_associate_notice(org_id,account_id,kind) values(p_org,target,'share_changed');
 elsif p_operation='associate_scope_revoke' then
  if not public.ly_arch_associate_enabled(p_org) then return null;end if;
  update public.ly_associate_scope set active=false where org_id=p_org and account_id=target and unit_id=(p->>'unit_id')::uuid;
  if not found then return null;end if;
  insert into public.ly_associate_notice(org_id,account_id,kind) values(p_org,target,'scope_changed');
 elsif p_operation='associate_proof_access' then
  if not public.ly_arch_associate_enabled(p_org) or jsonb_typeof(p->'active') is distinct from 'boolean' or ((p->>'active')::boolean and (not exists(select 1 from public.ly_property_expense_proof pf join public.ly_property_charge ch on ch.id=pf.expense_id join public.ly_associate_scope sc on sc.unit_id=ch.unit_id and sc.account_id=target and sc.org_id=p_org and sc.active where pf.id=(p->>'proof_id')::uuid and pf.org_id=p_org) or p->>'privacy_confirmed' is distinct from 'true')) or (not (p->>'active')::boolean and not exists(select 1 from public.ly_associate_proof_access where org_id=p_org and account_id=target and proof_id=(p->>'proof_id')::uuid)) then return null;end if;
  insert into public.ly_associate_proof_access values(p_org,target,(p->>'proof_id')::uuid,(p->>'active')::boolean,p_actor) on conflict(account_id,proof_id) do update set active=excluded.active,actor=excluded.actor;
 elsif p_operation='associate_close_month' then
  m:=(p->>'month')::date;
  if not public.ly_arch_associate_enabled(p_org) or p->>'confirmed' is distinct from 'true' or m>=date_trunc('month',now() at time zone 'Africa/Douala')::date then return null;end if;
  result:=public.ly_arch_workspace(p_actor,p_org,p_device,'associate_view',jsonb_build_object('account_id',target,'month',m));
  if result->>'ok' is distinct from 'true' or result#>>'{data,indicative_share}' is null or result#>>'{data,closed}'='true' then return null;end if;
  insert into public.ly_associate_closed_month(org_id,account_id,month,units,actor) values(p_org,target,m,result#>'{data,units}',p_actor);
  insert into public.ly_associate_notice(org_id,account_id,kind) values(p_org,target,'month_closed');
 elsif p_operation='associate_payment' then
  if not public.ly_arch_associate_enabled(p_org) or p->>'confirmed' is distinct from 'true' or not exists(select 1 from public.ly_auth_accounts where id=target and org_id=p_org and role_code='associate' and active) then return null;end if;
  m:=(p->>'month')::date;
  if not exists(select 1 from public.ly_associate_share where org_id=p_org and account_id=target and effective_month<=m and bps>0) or (p->>'occurred_on')::date>(now() at time zone 'Africa/Douala')::date then return null;end if;
  insert into public.ly_associate_payment(id,org_id,account_id,month,amount,channel,reference,occurred_on,actor) values(eid,p_org,target,m,(p->>'amount')::bigint,p->>'channel',trim(p->>'reference'),(p->>'occurred_on')::date,p_actor);
  insert into public.ly_associate_notice(org_id,account_id,kind) values(p_org,target,'payment_recorded');
 elsif p_operation='associate_payment_reverse' then
  if not public.ly_arch_associate_enabled(p_org) or not exists(select 1 from public.ly_associate_payment where id=(p->>'payment_id')::uuid and org_id=p_org) then return null;end if;
  insert into public.ly_associate_payment_reversal values((p->>'payment_id')::uuid,p_actor,trim(p->>'reason'),now());
  insert into public.ly_associate_notice(org_id,account_id,kind) select p_org,account_id,'payment_reversed' from public.ly_associate_payment where id=(p->>'payment_id')::uuid and org_id=p_org;
 else return null;end if;
 result:=jsonb_build_object('ok',true,'data',jsonb_build_object('id',eid));
 insert into public.ly_arch_event(org_id,actor,event_id,operation,input,result) values(p_org,p_actor,eid,p_operation,p,result);
 return result;
exception when invalid_text_representation or datetime_field_overflow or invalid_datetime_format or numeric_value_out_of_range or not_null_violation or check_violation or unique_violation or foreign_key_violation then return jsonb_build_object('ok',false,'error','invalid_or_duplicate');
end $arc$;
revoke all on function public.ly_arch_associate_enabled(uuid),public.ly_arch_manager_access(uuid,uuid,uuid,text,boolean,bigint),public.ly_arch_manager_operation(uuid,uuid,text,jsonb),public.ly_arch_workspace(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_arch_associate_enabled(uuid),public.ly_arch_manager_access(uuid,uuid,uuid,text,boolean,bigint),public.ly_arch_manager_operation(uuid,uuid,text,jsonb),public.ly_arch_workspace(uuid,uuid,uuid,text,jsonb) to service_role;

create table public.ly_arch_entitlement_audit(id uuid primary key default gen_random_uuid(),org_id uuid not null references public.ly_auth_orgs(id),actor uuid not null references public.ly_auth_accounts(id),enabled boolean not null,note text not null check(length(trim(note)) between 10 and 500),created_at timestamptz not null default now());
alter table public.ly_arch_entitlement_audit enable row level security;
revoke all on public.ly_arch_entitlement_audit from public,anon,authenticated;
grant select,insert on public.ly_arch_entitlement_audit to service_role;
create function public.ly_arch_entitlement_set(p_actor uuid,p_login text,p_enabled boolean,p_note text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $arc$
declare target_org uuid;
begin
 if p_enabled is null or length(trim(coalesce(p_note,''))) not between 10 and 500 or not exists(select 1 from public.ly_auth_accounts a join public.ly_auth_operators x on x.account_id=a.id and x.active join public.ly_auth_orgs o on o.id=a.org_id and o.active where a.id=p_actor and a.role_code='support' and a.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1']) then return false;end if;
 select org_id into target_org from public.ly_auth_accounts where login_id=p_login and role_code='owner' and active;
 if not found then return false;end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable-property:'||target_org::text,0));
 -- Preserve grandfathered portfolios; removing Premium never deletes data. Explicit migration policy before production.
 insert into public.ly_architecture(org_id,premium_entitled,multisite,multi_owner,multi_associate) values(target_org,p_enabled,p_enabled and (select count(*)>1 from public.ly_auth_sites where org_id=target_org and active),p_enabled and exists(select 1 from public.ly_property_principal where org_id=target_org),false)
 on conflict(org_id) do update set premium_entitled=excluded.premium_entitled,multisite=excluded.premium_entitled and ly_architecture.multisite,multi_owner=excluded.premium_entitled and ly_architecture.multi_owner,multi_associate=excluded.premium_entitled and ly_architecture.multi_associate,revision=ly_architecture.revision+1;
 insert into public.ly_arch_entitlement_audit(org_id,actor,enabled,note) values(target_org,p_actor,p_enabled,trim(p_note));
 return true;
end $arc$;
revoke all on function public.ly_arch_entitlement_set(uuid,text,boolean,text) from public,anon,authenticated;
grant execute on function public.ly_arch_entitlement_set(uuid,text,boolean,text) to service_role;


-- Receipt scope resolves immutable source IDs, never labels from the receipt snapshot.
create function public.ly_arch_receipt_site(p_org uuid,p_lookup uuid) returns uuid language sql stable security invoker set search_path=pg_catalog,public as $arc$
 select u.site_id from (
 select d.lease_id from public.ly_property_receipt r join public.ly_property_payment p on p.id=r.id join public.ly_property_due d on d.id=p.due_id where r.org_id=p_org and r.lookup_id=p_lookup
 union all select d.lease_id from public.ly_property_quittance r join public.ly_property_due d on d.id=r.id where r.org_id=p_org and r.lookup_id=p_lookup
 union all select dp.lease_id from public.ly_property_deposit_receipt r join public.ly_property_deposit dp on dp.id=r.id where r.org_id=p_org and r.lookup_id=p_lookup
 union all select ad.lease_id from public.ly_property_finance_receipt r join public.ly_property_advance ad on r.kind='advance' and ad.id=r.source_id where r.org_id=p_org and r.lookup_id=p_lookup
 union all select ad.lease_id from public.ly_property_finance_receipt r join public.ly_property_advance_refund ar on r.kind='advance_refund' and ar.id=r.source_id join public.ly_property_advance ad on ad.id=ar.advance_id where r.org_id=p_org and r.lookup_id=p_lookup
 union all select rb.lease_id from public.ly_property_finance_receipt r join public.ly_property_rebill_payment rp on r.kind='rebill' and rp.id=r.source_id join public.ly_property_rebill rb on rb.id=rp.rebill_id where r.org_id=p_org and r.lookup_id=p_lookup
 ) refs join public.ly_property_lease l on l.id=refs.lease_id and l.org_id=p_org join public.ly_property_unit u on u.id=l.unit_id and u.org_id=p_org
$arc$;
revoke all on function public.ly_arch_receipt_site(uuid,uuid) from public,anon,authenticated;
grant execute on function public.ly_arch_receipt_site(uuid,uuid) to service_role;

create or replace function public.ly_property_receipt_read(p_actor uuid,p_org uuid,p_device uuid,p_lookup uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $ly$
 select r.snapshot||jsonb_build_object('lookup_id',r.lookup_id,'issued_at',r.issued_at) from (select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_receipt union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_quittance union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_deposit_receipt union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_finance_receipt) r
 join public.ly_auth_accounts a on a.id=p_actor and a.org_id=p_org
 join public.ly_auth_orgs o on o.id=a.org_id and o.active
 join public.ly_auth_devices d on d.id=p_device and d.account_id=a.id and not d.revoked
 where r.lookup_id=p_lookup and a.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'] and ((a.role_code='owner' and r.org_id=p_org) or (a.role_code='tenant' and r.tenant_id=p_actor) or (a.role_code='manager' and r.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,public.ly_arch_receipt_site(p_org,r.lookup_id),case when r.snapshot->>'document_kind'='deposit' then 'deposit' else 'payment' end,false)));
$ly$;
revoke all on function public.ly_property_receipt_read(uuid,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.ly_property_receipt_read(uuid,uuid,uuid,uuid) to service_role;
create or replace function public.ly_property_receipt_list(p_actor uuid,p_org uuid,p_device uuid,p_offset integer) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $ly$
 select jsonb_build_object('documents',coalesce((select jsonb_agg(to_jsonb(x) order by x.issued_at desc,x.lookup_id) from
 (select r.lookup_id,r.snapshot->>'number' as number,coalesce(r.snapshot->>'document_kind','receipt') as kind,r.snapshot->>'period' as period,r.snapshot->>'unit' as unit,r.snapshot->>'tenant' as tenant,r.issued_at from
 (select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_receipt union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_quittance union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_deposit_receipt union all select org_id,tenant_id,lookup_id,snapshot,issued_at from public.ly_property_finance_receipt) r
 where (a.role_code='owner' and r.org_id=p_org) or (a.role_code='tenant' and r.tenant_id=p_actor) or (a.role_code='manager' and r.org_id=p_org and public.ly_arch_manager_access(p_actor,p_org,public.ly_arch_receipt_site(p_org,r.lookup_id),case when r.snapshot->>'document_kind'='deposit' then 'deposit' else 'payment' end,false)) order by r.issued_at desc,r.lookup_id limit 50 offset p_offset)x),'[]'::jsonb))
 from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id and o.active join public.ly_auth_devices d on d.id=p_device and d.account_id=a.id and not d.revoked
 where a.id=p_actor and a.org_id=p_org and a.role_code in ('owner','tenant','manager') and a.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'] and p_offset between 0 and 1000000;
$ly$;
revoke all on function public.ly_property_receipt_list(uuid,uuid,uuid,integer) from public,anon,authenticated;
grant execute on function public.ly_property_receipt_list(uuid,uuid,uuid,integer) to service_role;


-- Source 71264df36d23806cc55e46e47427264d3a2126b3: n5/schema.sql
-- B5 CAP-23/27: isolated candidate, existing tenant identity and lease remain authoritative.

create table public.ly_n5_maintenance_request(
 id uuid primary key, org_id uuid not null, lease_id uuid not null,
 tenant_id uuid not null references public.ly_auth_accounts(id),
 title text not null check(length(trim(title)) between 1 and 120),
 description text not null check(length(trim(description)) between 10 and 2000),
 state text not null check(state in ('received','awaiting_landlord_reactivation')),
 category text check(length(trim(category)) between 1 and 120), perceived_urgency text check(perceived_urgency in ('low','normal','urgent','critical')), observed_at timestamptz, access_availability text check(length(trim(access_availability)) between 1 and 500),
 created_at timestamptz not null default now(),
 foreign key(lease_id,org_id) references public.ly_property_lease(id,org_id)
);
alter table public.ly_n5_maintenance_request enable row level security;
revoke all on public.ly_n5_maintenance_request from public,anon,authenticated;
grant select,insert on public.ly_n5_maintenance_request to service_role;
create function public.ly_n5_tenant_workspace(p_actor uuid,p_org uuid,p_device uuid,p_operation text,p_input jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $n5$
declare l record; existing public.ly_n5_maintenance_request%rowtype; eid uuid; ttl text; descr text; next_state text; cat text; urgency text; observed timestamptz; availability text; similar boolean;
begin
 if not exists(select 1 from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id and o.active join public.ly_auth_personal_tenants t on t.account_id=a.id and t.personal_org_id=a.org_id join public.ly_auth_devices d on d.account_id=a.id and d.id=p_device and not d.revoked where a.id=p_actor and a.org_id=p_org and a.role_code='tenant' and a.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1']) then return null; end if;
 if p_operation='dossiers' then
  return jsonb_build_object('ok',true,'data',coalesce((select jsonb_agg(jsonb_build_object('lease_id',x.id,'membership_id',m.id,'unit',u.label,'landlord',o.name,'site',s.name,'starts_on',x.starts_on,'ends_on',x.ends_on,'monthly_rent',x.monthly_rent,'subscription_active',public.ly_bill_active(x.org_id),'closed',exists(select 1 from public.ly_property_lease_close c where c.lease_id=x.id)) order by x.id) from public.ly_property_lease x join public.ly_auth_tenant_memberships m on m.id=x.membership_id and m.landlord_org_id=x.org_id join public.ly_property_unit u on u.id=x.unit_id and u.org_id=x.org_id and u.site_id=m.site_id join public.ly_auth_sites s on s.id=m.site_id and s.org_id=x.org_id and s.active join public.ly_auth_orgs o on o.id=x.org_id and o.active where m.tenant_id=p_actor and m.state='active'),'[]'::jsonb));
 end if;
 if p_operation not in ('maintenance_create','maintenance_list','maintenance_similar') or jsonb_typeof(p_input) is distinct from 'object' then return null; end if;
 if coalesce(p_input->>'lease_id','') !~ '^[0-9a-fA-F-]{36}$' then return null; end if;
 select x.id,x.org_id,x.ends_on,x.starts_on into l from public.ly_property_lease x join public.ly_auth_tenant_memberships m on m.id=x.membership_id and m.landlord_org_id=x.org_id join public.ly_property_unit u on u.id=x.unit_id and u.org_id=x.org_id and u.site_id=m.site_id join public.ly_auth_sites s on s.id=m.site_id and s.org_id=x.org_id and s.active join public.ly_auth_orgs o on o.id=x.org_id and o.active where x.id=(p_input->>'lease_id')::uuid and m.tenant_id=p_actor and m.state='active';
 if not found then return null; end if;
 if p_operation='maintenance_similar' then
  return jsonb_build_object('ok',true,'data',coalesce((select jsonb_agg(jsonb_build_object('id',r.id,'title',r.title,'state',r.state) order by r.created_at desc) from public.ly_n5_maintenance_request r where r.lease_id=l.id and r.tenant_id=p_actor and r.state<>'closed' and (lower(r.title)=lower(trim(p_input->>'title')) or (nullif(trim(p_input->>'category'),'') is not null and lower(r.category)=lower(trim(p_input->>'category'))))),'[]'::jsonb));
 end if;
 if p_operation='maintenance_list' then return jsonb_build_object('ok',true,'data',coalesce((select jsonb_agg(jsonb_build_object('id',r.id,'title',r.title,'description',r.description,'state',r.state,'created_at',r.created_at,'category',r.category,'perceived_urgency',r.perceived_urgency,'observed_at',r.observed_at,'access_availability',r.access_availability) order by r.created_at,r.id) from public.ly_n5_maintenance_request r where r.lease_id=l.id and r.org_id=l.org_id and r.tenant_id=p_actor),'[]'::jsonb)); end if;
 if l.starts_on>(now() at time zone 'Africa/Douala')::date or l.ends_on<(now() at time zone 'Africa/Douala')::date or exists(select 1 from public.ly_property_lease_close c where c.lease_id=l.id) then return null; end if;
 if coalesce(p_input->>'event_id','') !~ '^[0-9a-fA-F-]{36}$' then return null; end if;
 eid:=(p_input->>'event_id')::uuid; ttl:=trim(p_input->>'title'); descr:=trim(p_input->>'description');
 if ttl is null or descr is null or length(ttl) not between 1 and 120 or length(descr) not between 10 and 2000 then return null; end if;
 cat:=nullif(trim(p_input->>'category'),'');urgency:=nullif(p_input->>'perceived_urgency','');observed:=nullif(p_input->>'observed_at','')::timestamptz;availability:=nullif(trim(p_input->>'access_availability'),'');
 if length(cat)>120 or urgency not in ('low','normal','urgent','critical') or observed>now() or length(availability)>500 then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable-n5:'||eid::text,0));
 select * into existing from public.ly_n5_maintenance_request where id=eid;
 if found then
  if existing.tenant_id<>p_actor or existing.lease_id<>l.id or existing.title<>ttl or existing.description<>descr or existing.category is distinct from cat or existing.perceived_urgency is distinct from urgency or existing.observed_at is distinct from observed or existing.access_availability is distinct from availability then return null; end if;
  return jsonb_build_object('ok',true,'id',existing.id,'state',existing.state);
 end if;
 next_state:=case when public.ly_bill_active(l.org_id) then 'received' else 'awaiting_landlord_reactivation' end;
 insert into public.ly_n5_maintenance_request(id,org_id,lease_id,tenant_id,title,description,state,category,perceived_urgency,observed_at,access_availability) values(eid,l.org_id,l.id,p_actor,ttl,descr,next_state,cat,urgency,observed,availability);
 return jsonb_build_object('ok',true,'id',eid,'state',next_state);
exception when data_exception or check_violation then return null;
end $n5$;
revoke all on function public.ly_n5_tenant_workspace(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_n5_tenant_workspace(uuid,uuid,uuid,text,jsonb) to service_role;

-- B5 application persistence and server-authoritative operations.

alter table public.ly_n5_maintenance_request drop constraint ly_n5_maintenance_request_state_check;
alter table public.ly_n5_maintenance_request add constraint ly_n5_maintenance_request_state_check check(state in ('received','awaiting_landlord_reactivation','qualified','clarification_requested','assigned','in_progress','work_completed','rework_requested','closed'));
alter table public.ly_n5_maintenance_request add column priority text check(priority in ('low','normal','urgent','critical')), add column assignee_id uuid references public.ly_auth_accounts(id);
grant update on public.ly_n5_maintenance_request to service_role;
create table public.ly_n5_listing(
 id uuid primary key,org_id uuid not null references public.ly_auth_orgs(id),unit_id uuid,actor uuid not null references public.ly_auth_accounts(id),
 title text not null check(length(trim(title)) between 1 and 120),description text not null check(length(trim(description)) between 10 and 2000),
 city text not null check(length(trim(city)) between 1 and 120),neighborhood text not null check(length(neighborhood)<=120),property_type text not null default '' check(length(property_type)<=80),
 rent bigint check(rent between 1 and 1000000000),partner boolean not null,state text not null check(state in ('draft','published','withdrawn','under_review')),
 external_landlord_ref text check(length(external_landlord_ref) between 3 and 120),duration_days integer check(duration_days between 1 and 365),expires_at timestamptz,created_at timestamptz not null default now(),
 caution bigint check(caution between 0 and 1000000000),advance_months integer check(advance_months between 1 and 120),
 gps_lat numeric(9,6) check(gps_lat between -90 and 90),gps_lon numeric(9,6) check(gps_lon between -180 and 180),gps_mode text check(gps_mode in ('exact','approx')),gps_accuracy numeric check(gps_accuracy>=0),gps_confirmed_at timestamptz,
 public_phone text check(public_phone ~ '^\+[1-9][0-9]{7,14}$'),public_whatsapp text check(public_whatsapp ~ '^\+[1-9][0-9]{7,14}$'),
 revision integer not null default 1 check(revision>0),updated_at timestamptz not null default now(),withdrawal_reason text check(withdrawal_reason in ('voluntary','occupied')),
 foreign key(unit_id,org_id) references public.ly_property_unit(id,org_id),
 check((partner and unit_id is not null and rent is not null and duration_days is null) or (not partner and unit_id is null and duration_days is not null))
);
-- A partner can maintain drafts, but there cannot be two public ads for the same unit.
create unique index ly_n5_listing_one_public_unit on public.ly_n5_listing(org_id,unit_id) where partner and state='published';
create index ly_n5_listing_public_order on public.ly_n5_listing(created_at desc,id) where state='published';
create index ly_n5_listing_unit on public.ly_n5_listing(org_id,unit_id) where partner;
-- Explicit detail views, not unique persons, no IP/device/contact/identity retained.
create table public.ly_n5_listing_view(event_id uuid primary key,listing_id uuid not null references public.ly_n5_listing(id),viewed_at timestamptz not null default clock_timestamp());
create index ly_n5_listing_view_period on public.ly_n5_listing_view(listing_id,viewed_at);
alter table public.ly_n5_listing_view enable row level security;
alter table public.ly_n5_listing_view force row level security;
revoke all on public.ly_n5_listing_view from public,anon,authenticated;
grant select,insert on public.ly_n5_listing_view to service_role;
-- These directories and acknowledgements are populated only by a trusted integration, never by a browser.
-- Manual external settlement evidence; never a bank confirmation or automatic billing.
create table public.ly_n5_assisted_settlement(
 id uuid primary key,org_id uuid not null references public.ly_auth_orgs(id),
 external_landlord_ref text not null check(length(trim(external_landlord_ref)) between 3 and 120),
 payment_reference text not null check(length(trim(payment_reference)) between 3 and 160),
 amount bigint not null check(amount>=500 and amount<=1000000000 and amount%500=0),
 approved_publications integer not null check(approved_publications between 1 and 1000), declared_on date not null,channel text not null check(channel in ('cash','mtn_momo','orange_money','bank','other')),
 declared_by uuid not null references public.ly_auth_accounts(id),
 validation_note text not null check(length(trim(validation_note)) between 10 and 500),
 created_at timestamptz not null default now(),unique(org_id,payment_reference)
);
create table public.ly_n5_assisted_activation(
 id uuid primary key,listing_id uuid not null references public.ly_n5_listing(id),settlement_id uuid not null references public.ly_n5_assisted_settlement(id),
 actor uuid not null references public.ly_auth_accounts(id),started_at timestamptz not null,expires_at timestamptz not null,
 note text not null check(length(trim(note)) between 10 and 500),unique(listing_id,settlement_id)
);
alter table public.ly_n5_assisted_settlement enable row level security;
alter table public.ly_n5_assisted_activation enable row level security;
revoke all on public.ly_n5_assisted_settlement,public.ly_n5_assisted_activation from public,anon,authenticated;
grant select,insert on public.ly_n5_assisted_settlement,public.ly_n5_assisted_activation to service_role;
create table public.ly_n5_provider(
 id uuid primary key,name text not null,category text not null check(category in ('repair','carpentry')),city text not null,neighborhood text not null default '',specialty text not null default '',active boolean not null default false,available boolean not null default false,verified_at timestamptz not null
);
create table public.ly_n5_mission(
 id uuid primary key,org_id uuid not null references public.ly_auth_orgs(id),request_id uuid not null references public.ly_n5_maintenance_request(id),provider_id uuid references public.ly_n5_provider(id),
 category text not null check(category in ('repair','carpentry')),city text not null,neighborhood text not null default '',description text not null check(length(trim(description)) between 10 and 2000),
 state text not null check(state in ('draft','pending_transmission','acknowledged','accepted','refused','withdrawn','completed')),mode text check(mode in ('direct','network')),acknowledged_at timestamptz,created_at timestamptz not null default now()
);
create table public.ly_n5_quote(
 id uuid primary key,mission_id uuid not null references public.ly_n5_mission(id),amount bigint not null check(amount between 1 and 1000000000),state text not null check(state in ('submitted','approved','revision_requested','declined','superseded')),valid_until timestamptz not null,received_at timestamptz not null,
 version integer check(version>0),parent_id uuid references public.ly_n5_quote(id),detail jsonb,check((version is null and parent_id is null and detail is null) or (version is not null and detail is not null and ((version=1 and parent_id is null) or (version>1 and parent_id is not null)))),unique(mission_id,version)
);
create table public.ly_n5_conversation(
 id uuid primary key,mission_id uuid not null references public.ly_n5_mission(id),provider_id uuid not null references public.ly_n5_provider(id),active boolean not null default false,authorized_at timestamptz not null
);
create table public.ly_n5_message(
 id uuid primary key,conversation_id uuid not null references public.ly_n5_conversation(id),actor uuid references public.ly_auth_accounts(id),body text not null check(length(trim(body)) between 1 and 2000),state text not null check(state in ('pending_transmission','server_received','delivered','read')),created_at timestamptz not null default now()
);
create table public.ly_n5_message_read(
 conversation_id uuid not null references public.ly_n5_conversation(id),actor uuid not null references public.ly_auth_accounts(id),read_at timestamptz not null,primary key(conversation_id,actor)
);
create table public.ly_n5_camera_link(
 id uuid primary key,org_id uuid not null,site_id uuid not null,camera_id uuid not null,actor uuid not null references public.ly_auth_accounts(id),
 state text not null check(state in ('pending_verification','verified','revoked')),last_seen_at timestamptz,created_at timestamptz not null default now(),foreign key(site_id,org_id) references public.ly_auth_sites(id,org_id)
);
-- Separate camera permission; ordinary property management rights never authorize camera access.
create table public.ly_n5_camera_grant(
 link_id uuid not null references public.ly_n5_camera_link(id),account_id uuid not null references public.ly_auth_accounts(id),
 granted_by uuid not null references public.ly_auth_accounts(id),granted_at timestamptz not null default now(),active boolean not null default true,
 primary key(link_id,account_id)
);
alter table public.ly_n5_camera_grant enable row level security;
revoke all on public.ly_n5_camera_grant from public,anon,authenticated;
grant select,insert,update on public.ly_n5_camera_grant to service_role;
create table public.ly_n5_app_event(
 id uuid primary key,org_id uuid not null references public.ly_auth_orgs(id),actor uuid not null references public.ly_auth_accounts(id),operation text not null,input jsonb not null,result jsonb not null,created_at timestamptz not null default now()
);
do $acl$ declare t text;begin foreach t in array array['ly_n5_listing','ly_n5_provider','ly_n5_mission','ly_n5_quote','ly_n5_conversation','ly_n5_message','ly_n5_message_read','ly_n5_camera_link','ly_n5_app_event'] loop
 execute format('alter table public.%I enable row level security',t);
 execute format('revoke all on public.%I from public,anon,authenticated',t);
 execute format('grant select,insert,update on public.%I to service_role',t);
end loop;end $acl$;
create function public.ly_n5_unit_available(p_unit uuid,p_org uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $fn$
 select exists(select 1 from public.ly_property_unit u join public.ly_auth_sites s on s.id=u.site_id and s.org_id=u.org_id and s.active where u.id=p_unit and u.org_id=p_org)
 and not exists(select 1 from public.ly_property_lease l where l.unit_id=p_unit and l.org_id=p_org and l.ends_on>=(now() at time zone 'Africa/Douala')::date and not exists(select 1 from public.ly_property_lease_close c where c.lease_id=l.id))
$fn$;
-- Single visibility rule reused for all public read paths, including images.
create function public.ly_n5_listing_visible(p_listing uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $fn$
 select exists(select 1 from public.ly_n5_listing l join public.ly_auth_orgs o on o.id=l.org_id and o.active where l.id=p_listing and l.state='published' and (l.expires_at is null or l.expires_at>now()) and ((l.partner and public.ly_bill_active(l.org_id) and public.ly_n5_unit_available(l.unit_id,l.org_id)) or (not l.partner and l.expires_at>now())))
$fn$;
-- A new unclosed lease retires an ad. Closure does not silently republish it.
create function public.ly_n5_occupancy_withdraw() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $fn$
begin
 if new.ends_on>=(now() at time zone 'Africa/Douala')::date and not exists(select 1 from public.ly_property_lease_close c where c.lease_id=new.id) then
  update public.ly_n5_listing set state='withdrawn',withdrawal_reason='occupied',revision=revision+1,updated_at=clock_timestamp() where org_id=new.org_id and unit_id=new.unit_id and partner and state='published';
 end if;return new;
end $fn$;
create trigger ly_n5_listing_occupancy_withdraw after insert or update of unit_id,ends_on on public.ly_property_lease for each row execute function public.ly_n5_occupancy_withdraw();
revoke all on function public.ly_n5_listing_visible(uuid),public.ly_n5_occupancy_withdraw() from public,anon,authenticated;
grant execute on function public.ly_n5_listing_visible(uuid),public.ly_n5_occupancy_withdraw() to service_role;
-- Approximate locality centroids; search point is not persisted.
create table public.ly_n5_locality(
 city text not null,neighborhood text not null,latitude numeric(5,2) not null check(latitude between -90 and 90),
 longitude numeric(5,2) not null check(longitude between -180 and 180),primary key(city,neighborhood)
);
alter table public.ly_n5_locality enable row level security;
revoke all on public.ly_n5_locality from public,anon,authenticated;
grant select,insert,update on public.ly_n5_locality to service_role;
create function public.ly_n5_approx_distance(p jsonb,lat numeric,lon numeric) returns numeric language plpgsql immutable security invoker set search_path=pg_catalog,public as $distance$
declare a double precision; b double precision; q double precision;
begin
 if lat is null or lon is null or coalesce(p->>'latitude','') !~ '^-?[0-9]{1,3}(\.[0-9]{1,6})?$' or coalesce(p->>'longitude','') !~ '^-?[0-9]{1,3}(\.[0-9]{1,6})?$' then return null;end if;
 a:=round((p->>'latitude')::numeric,2)::double precision;b:=round((p->>'longitude')::numeric,2)::double precision;
 if abs(a)>90 or abs(b)>180 then return null;end if;
 q:=power(sin(radians((lat::double precision-a)/2)),2)+cos(radians(a))*cos(radians(lat::double precision))*power(sin(radians((lon::double precision-b)/2)),2);
 return round((6371*2*asin(sqrt(greatest(0.0,least(1.0,q)))))::numeric,0);
end $distance$;
revoke all on function public.ly_n5_approx_distance(jsonb,numeric,numeric) from public,anon,authenticated;
grant execute on function public.ly_n5_approx_distance(jsonb,numeric,numeric) to service_role;
create function public.ly_n5_market_search(p jsonb) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $fn$
 with params as (
 select case when not(p ? 'offset') then 0 when p->>'offset' ~ '^[0-9]{1,6}$' then (p->>'offset')::integer end as skip,
 case when not(p ? 'limit') then 100 when p->>'limit' ~ '^[0-9]{1,3}$' then case when (p->>'limit')::integer between 1 and 100 then (p->>'limit')::integer end end as take
 ), matched as (
 select l.id,l.title,l.description,l.city,l.neighborhood,l.property_type,l.rent,l.caution,l.advance_months,l.revision,l.partner,
 case when l.gps_mode='exact' then l.gps_lat when l.gps_mode='approx' then round(l.gps_lat,2) end as latitude,
 case when l.gps_mode='exact' then l.gps_lon when l.gps_mode='approx' then round(l.gps_lon,2) end as longitude,l.gps_mode,l.public_phone,l.public_whatsapp,'available'::text as availability,dist.km as distance_km,l.created_at
 from public.ly_n5_listing l join public.ly_auth_orgs o on o.id=l.org_id and o.active left join public.ly_n5_locality loc on loc.city=l.city and loc.neighborhood=l.neighborhood cross join lateral (select public.ly_n5_approx_distance(p,coalesce(round(l.gps_lat,2),loc.latitude),coalesce(round(l.gps_lon,2),loc.longitude)) as km) dist cross join params x
 where jsonb_typeof(p)='object' and x.skip is not null and x.take is not null
 and public.ly_n5_listing_visible(l.id)
 and (not(p ? 'listing_id') or l.id::text=p->>'listing_id')
 and (nullif(p->>'city','') is null or translate(lower(l.city),'àâäáãåçéèêëíìîïóòôöõúùûüýÿñ','aaaaaaceeeeiiiiooooouuuuyyn')=translate(lower(p->>'city'),'àâäáãåçéèêëíìîïóòôöõúùûüýÿñ','aaaaaaceeeeiiiiooooouuuuyyn'))
 and (nullif(p->>'neighborhood','') is null or translate(lower(l.neighborhood),'àâäáãåçéèêëíìîïóòôöõúùûüýÿñ','aaaaaaceeeeiiiiooooouuuuyyn')=translate(lower(p->>'neighborhood'),'àâäáãåçéèêëíìîïóòôöõúùûüýÿñ','aaaaaaceeeeiiiiooooouuuuyyn'))
 and (nullif(p->>'property_type','') is null or lower(l.property_type)=lower(p->>'property_type'))
 and (nullif(p->>'query','') is null or length(trim(p->>'query'))<=120 and (strpos(lower(l.title),lower(trim(p->>'query')))>0 or strpos(lower(l.description),lower(trim(p->>'query')))>0))
 and (nullif(p->>'min_rent','') is null or l.rent>=case when p->>'min_rent' ~ '^[0-9]{1,10}$' then (p->>'min_rent')::bigint else 1000000001 end)
 and (nullif(p->>'max_caution','') is null or l.caution<=case when p->>'max_caution' ~ '^[0-9]{1,10}$' then (p->>'max_caution')::bigint else -1 end)
 and (nullif(p->>'max_rent','') is null or l.rent<=case when p->>'max_rent' ~ '^[0-9]{1,10}$' then (p->>'max_rent')::bigint else 0 end)
 and (nullif(p->>'radius_km','') is null or dist.km<=case when p->>'radius_km' ~ '^[0-9]{1,3}$' then (p->>'radius_km')::numeric else -1 end)
 ), windowed as (
 select * from matched order by distance_km nulls last,created_at desc,id limit (select coalesce(take,0)+1 from params) offset (select coalesce(skip,0) from params)
 ), page as (
 select * from windowed order by distance_km nulls last,created_at desc,id limit (select coalesce(take,0) from params)
 )
 select jsonb_build_object('rows',coalesce((select jsonb_agg(to_jsonb(v)-'created_at' order by v.distance_km nulls last,v.created_at desc,v.id) from page v),'[]'::jsonb),'has_more',(select count(*) from windowed)>coalesce(x.take,0),'next_offset',case when (select count(*) from windowed)>x.take and x.skip+x.take<=999999 then x.skip+x.take end) from params x
$fn$;
-- Separate intentional detail view: idempotent analytics, not a count of unique visitors.
create function public.ly_n5_market_detail(p_listing uuid,p_event uuid) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $fn$
declare result jsonb;
begin
 if p_listing is null or p_event is null then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable-listing-view:'||p_event::text,0));
 if exists(select 1 from public.ly_n5_listing_view where event_id=p_event and listing_id<>p_listing) then return null;end if;
 result:=public.ly_n5_market_search(jsonb_build_object('listing_id',p_listing,'limit',1))->'rows'->0;
 if result is null then return null;end if;
 insert into public.ly_n5_listing_view(event_id,listing_id) values(p_event,p_listing) on conflict do nothing;
 return result;
end $fn$;
revoke all on function public.ly_n5_market_detail(uuid,uuid) from public,anon,authenticated;
grant execute on function public.ly_n5_market_detail(uuid,uuid) to service_role;
create function public.ly_n5_application(p_actor uuid,p_org uuid,p_device uuid,p_operation text,p jsonb) returns jsonb
language plpgsql security invoker set search_path=pg_catalog,public as $fn$
declare role text; eid uuid; rid uuid; site uuid; r record; old public.ly_n5_app_event%rowtype; result jsonb; rows jsonb; nxt text; amount bigint; since date; until_date date;
begin
 if jsonb_typeof(p) is distinct from 'object' then return null;end if;
 select a.role_code into role from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id and o.active join public.ly_auth_devices d on d.account_id=a.id and d.id=p_device and not d.revoked
 where a.id=p_actor and a.org_id=p_org and a.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'];
 if not found then return null;end if;
 if p_operation='n5_marketplace_search' and role in ('owner','manager','tenant','publisher','support') then return public.ly_n5_market_search(p);end if;
 if p_operation='n5_listing_list' and role='owner' then
 select coalesce(jsonb_agg(jsonb_build_object('id',l.id,'title',l.title,'description',l.description,'city',l.city,'neighborhood',l.neighborhood,'property_type',l.property_type,'rent',l.rent,'unit_id',l.unit_id,'state',l.state,'revision',l.revision,'updated_at',l.updated_at,'withdrawal_reason',l.withdrawal_reason,'caution',l.caution,'advance_months',l.advance_months,'gps_lat',l.gps_lat,'gps_lon',l.gps_lon,'gps_mode',l.gps_mode,'gps_accuracy',l.gps_accuracy,'gps_confirmed_at',l.gps_confirmed_at,'public_phone',l.public_phone,'public_whatsapp',l.public_whatsapp,'available',public.ly_n5_unit_available(l.unit_id,p_org),'visibility',case when public.ly_n5_listing_visible(l.id) then 'visible' else 'hidden' end) order by l.created_at desc,l.id),'[]'::jsonb) into rows from public.ly_n5_listing l where l.org_id=p_org and l.partner;return jsonb_build_object('rows',rows);
 end if;
 if p_operation='n5_assisted_listing_list' and role in ('publisher','support') then
 select coalesce(jsonb_agg(jsonb_build_object('id',l.id,'title',l.title,'city',l.city,'state',l.state,'expires_at',l.expires_at) order by l.created_at desc),'[]'::jsonb) into rows from public.ly_n5_listing l where l.org_id=p_org and not l.partner and (l.actor=p_actor or role='support' and exists(select 1 from public.ly_auth_operators o where o.account_id=p_actor and o.active));return jsonb_build_object('rows',rows);
 end if;
 if role in ('owner','manager','concierge') and not public.ly_bill_active(p_org) then return null;end if;
 if p_operation='n5_listing_stats' and role='owner' then
  rid:=(p->>'record_id')::uuid;since:=coalesce((p->>'from')::date,(now() at time zone 'Africa/Douala')::date-29);until_date:=coalesce((p->>'to')::date,(now() at time zone 'Africa/Douala')::date);
  if since>until_date or until_date-since>366 or not exists(select 1 from public.ly_n5_listing where id=rid and org_id=p_org and partner) then return null;end if;
  with days as (select since+i as day from generate_series(0,until_date-since)i),counts as (select (v.viewed_at at time zone 'Africa/Douala')::date as day,count(*) as views from public.ly_n5_listing_view v where v.listing_id=rid and v.viewed_at>=since::timestamp at time zone 'Africa/Douala' and v.viewed_at<(until_date+1)::timestamp at time zone 'Africa/Douala' group by 1)
  select jsonb_build_object('from',since,'to',until_date,'views',coalesce(sum(c.views),0),'daily',jsonb_agg(jsonb_build_object('day',d.day,'views',coalesce(c.views,0)) order by d.day),'metric','detail_views_not_unique_visitors') into result from days d left join counts c on c.day=d.day;
  return result;
 end if;
 if p_operation='n5_assisted_listing_settlements' and role='support' and exists(select 1 from public.ly_auth_operators where account_id=p_actor and active) then
 select coalesce(jsonb_agg(jsonb_build_object('id',z.id,'external_landlord_ref',z.external_landlord_ref,'payment_reference',z.payment_reference,'amount',z.amount,'approved_publications',z.approved_publications,'declared_on',z.declared_on,'channel',z.channel) order by z.created_at desc),'[]'::jsonb) into rows from public.ly_n5_assisted_settlement z where z.org_id=p_org;
 return jsonb_build_object('rows',rows);
 end if;
 if p_operation='n5_provider_search' and role in ('owner','manager') then
 select coalesce(jsonb_agg(to_jsonb(v)),'[]'::jsonb) into rows from (select pr.id,pr.name,pr.category,pr.city,pr.neighborhood,pr.specialty,case when pr.available then 'declared_available' else 'unknown' end as availability,dist.km as distance_km from public.ly_n5_provider pr left join public.ly_n5_locality loc on loc.city=pr.city and loc.neighborhood=pr.neighborhood cross join lateral (select public.ly_n5_approx_distance(p,loc.latitude,loc.longitude) as km) dist where pr.active and pr.available and (nullif(p->>'category','') is null or pr.category=p->>'category') and (nullif(p->>'city','') is null or lower(pr.city)=lower(p->>'city')) and (nullif(p->>'neighborhood','') is null or lower(pr.neighborhood)=lower(p->>'neighborhood')) and (nullif(p->>'specialty','') is null or lower(pr.specialty)=lower(p->>'specialty')) and nullif(p->>'available_on','') is null and (nullif(p->>'radius_km','') is null or dist.km<=case when p->>'radius_km' ~ '^[0-9]{1,3}$' then (p->>'radius_km')::numeric else -1 end) order by dist.km nulls last,pr.name,pr.id limit 100) v;
 return jsonb_build_object('rows',rows);
 end if;
 if p_operation='n5_maintenance_inbox' and role in ('owner','manager','concierge') then
 select coalesce(jsonb_agg(jsonb_build_object('id',m.id,'title',m.title,'unit',u.label,'description',m.description,'state',m.state,'priority',m.priority,'category',m.category,'perceived_urgency',m.perceived_urgency,'observed_at',m.observed_at,'access_availability',m.access_availability,'quote_amount',(select q.amount from public.ly_n5_quote q join public.ly_n5_mission mi on mi.id=q.mission_id where mi.request_id=m.id and q.state='submitted' order by q.received_at desc limit 1),'quote_id',(select q.id from public.ly_n5_quote q join public.ly_n5_mission mi on mi.id=q.mission_id where mi.request_id=m.id and q.state='submitted' order by q.received_at desc limit 1)) order by m.created_at desc),'[]'::jsonb) into rows
 from public.ly_n5_maintenance_request m join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id join public.ly_auth_sites st on st.id=u.site_id and st.org_id=u.org_id and st.active
 where m.org_id=p_org and (role='owner' or role='manager' and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'supervision',false) or role='concierge' and m.assignee_id=p_actor and exists(select 1 from public.ly_auth_scopes sc where sc.account_id=p_actor and sc.org_id=p_org and sc.site_id=u.site_id));
 return jsonb_build_object('rows',rows);
 end if;
 if p_operation='n5_mission_list' and role in ('owner','manager') then
 select coalesce(jsonb_agg(jsonb_build_object('id',mi.id,'title',m.title,'category',mi.category,'city',mi.city,'state',mi.state,'acknowledged_at',mi.acknowledged_at) order by mi.created_at desc),'[]'::jsonb) into rows
 from public.ly_n5_mission mi join public.ly_n5_maintenance_request m on m.id=mi.request_id and m.org_id=mi.org_id join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where mi.org_id=p_org and (role='owner' or public.ly_arch_manager_access(p_actor,p_org,u.site_id,'supervision',false));
 return jsonb_build_object('rows',rows);
 end if;
 if p_operation='n5_conversation_list' and role in ('owner','manager') then
 select coalesce(jsonb_agg(jsonb_build_object('id',c.id,'title',m.title,'state',mi.state,'last_message',(select msg.body from public.ly_n5_message msg where msg.conversation_id=c.id order by msg.created_at desc limit 1),'last_message_state',(select msg.state from public.ly_n5_message msg where msg.conversation_id=c.id order by msg.created_at desc limit 1),'messages',coalesce((select jsonb_agg(to_jsonb(z) order by z.created_at,z.id) from (select msg.id,msg.body,msg.state,msg.created_at,case when msg.actor is null then 'provider' else 'landlord' end as author_role from public.ly_n5_message msg where msg.conversation_id=c.id order by msg.created_at desc,msg.id desc limit 100) z),'[]'::jsonb),'unread_count',(select count(*) from public.ly_n5_message msg where msg.conversation_id=c.id and msg.actor is null and msg.created_at>coalesce((select mr.read_at from public.ly_n5_message_read mr where mr.conversation_id=c.id and mr.actor=p_actor),'-infinity'::timestamptz))) order by c.authorized_at desc),'[]'::jsonb) into rows
 from public.ly_n5_conversation c join public.ly_n5_mission mi on mi.id=c.mission_id and mi.provider_id=c.provider_id join public.ly_n5_maintenance_request m on m.id=mi.request_id and m.org_id=mi.org_id join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where mi.org_id=p_org and c.active and mi.state='accepted' and (role='owner' or public.ly_arch_manager_access(p_actor,p_org,u.site_id,'supervision',false));
 return jsonb_build_object('rows',rows);
 end if;
 if p_operation='n5_camera_list' and role in ('owner','manager') then
 select coalesce(jsonb_agg(jsonb_build_object('id',c.id,'name',c.camera_id,'site',st.name,'state',c.state,'last_seen_at',c.last_seen_at) order by c.created_at desc),'[]'::jsonb) into rows from public.ly_n5_camera_link c join public.ly_auth_sites st on st.id=c.site_id and st.org_id=c.org_id and st.active where c.org_id=p_org and (role='owner' or (c.state<>'revoked' and exists(select 1 from public.ly_n5_camera_grant g join public.ly_auth_scopes sc on sc.account_id=g.account_id and sc.org_id=c.org_id and sc.site_id=c.site_id where g.link_id=c.id and g.account_id=p_actor and g.active)));
 return jsonb_build_object('rows',rows);
 end if;
 if p->'confirmed' is distinct from 'true'::jsonb then return null;end if;
 eid:=(p->>'event_id')::uuid;rid:=nullif(p->>'record_id','')::uuid;if eid is null then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable-n5-app:'||p_org::text,0));
 select * into old from public.ly_n5_app_event where id=eid;
 if found then
  if old.org_id<>p_org or old.actor<>p_actor or old.operation<>p_operation or old.input<>p then return null;end if;
  -- Replay is not an authorization grant: check current relationship and scope before returning the historical receipt.
  if p_operation in ('n5_message_send','n5_message_read') then
   select u.site_id into site from public.ly_n5_conversation c join public.ly_n5_mission mi on mi.id=c.mission_id and mi.provider_id=c.provider_id join public.ly_n5_maintenance_request m on m.id=mi.request_id and m.org_id=mi.org_id join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id join public.ly_auth_sites st on st.id=u.site_id and st.org_id=u.org_id and st.active where c.id=rid and c.active and mi.state='accepted' and mi.org_id=p_org;
   if not found or role not in ('owner','manager') or role='manager' and not public.ly_arch_manager_access(p_actor,p_org,site,'supervision',true) then return null;end if;
  elsif p_operation like 'n5_maintenance_%' or p_operation='n5_mission_draft' then
   select m.assignee_id,u.site_id into r from public.ly_n5_maintenance_request m join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id join public.ly_auth_sites st on st.id=u.site_id and st.org_id=u.org_id and st.active where m.id=case when p_operation='n5_mission_draft' then (p->>'request_id')::uuid else rid end and m.org_id=p_org;
   if not found or role not in ('owner','manager','concierge') or role='manager' and not public.ly_arch_manager_access(p_actor,p_org,r.site_id,'supervision',true) then return null;end if;
   if role='concierge' and (r.assignee_id is distinct from p_actor or p_operation not in ('n5_maintenance_start','n5_maintenance_complete','n5_maintenance_clarify') or not exists(select 1 from public.ly_auth_scopes sc where sc.account_id=p_actor and sc.org_id=p_org and sc.site_id=r.site_id)) then return null;end if;
   if p_operation in ('n5_maintenance_close','n5_maintenance_rework','n5_maintenance_quote_approve','n5_maintenance_quote_revise') and role<>'owner' then return null;end if;
  elsif p_operation like 'n5_assisted_listing_%' then
   if role not in ('publisher','support') or p_operation in ('n5_assisted_listing_declare_payment','n5_assisted_listing_activate') and (role<>'support' or not exists(select 1 from public.ly_auth_operators where account_id=p_actor and active)) then return null;end if;
  elsif role<>'owner' then return null;
  end if;
  return old.result;
 end if;
 if p_operation='n5_listing_create' and role='owner' then
 if not exists(select 1 from public.ly_property_unit u join public.ly_auth_sites st on st.id=u.site_id and st.org_id=u.org_id and st.active where u.id=(p->>'unit_id')::uuid and u.org_id=p_org) then return null;end if;
 insert into public.ly_n5_listing(id,org_id,unit_id,actor,title,description,city,neighborhood,property_type,rent,partner,state) values(eid,p_org,(p->>'unit_id')::uuid,p_actor,trim(p->>'title'),trim(p->>'description'),trim(p->>'city'),coalesce(trim(p->>'neighborhood'),''),coalesce(trim(p->>'property_type'),''),(p->>'rent')::bigint,true,'draft');nxt:='draft';
 elsif p_operation='n5_listing_configure' and role='owner' then
 select * into r from public.ly_n5_listing where id=rid and org_id=p_org and partner for update;if not found then return null;end if;
 if coalesce(p->>'expected_revision','') !~ '^[0-9]{1,9}$' or (p->>'expected_revision')::integer<>r.revision or p->'location_confirmed' is distinct from 'true'::jsonb or p->>'gps_mode' is null or p->>'gps_mode' not in ('exact','approx') or p->>'gps_lat' is null or p->>'gps_lon' is null or p->>'caution' is null or p->>'advance_months' is null then return null;end if;
 if nullif(p->>'phone','') is not null and p->'phone_consent' is distinct from 'true'::jsonb or nullif(p->>'whatsapp','') is not null and p->'whatsapp_consent' is distinct from 'true'::jsonb then return null;end if;
 update public.ly_n5_listing set caution=(p->>'caution')::bigint,advance_months=(p->>'advance_months')::integer,gps_lat=(p->>'gps_lat')::numeric,gps_lon=(p->>'gps_lon')::numeric,gps_mode=p->>'gps_mode',gps_accuracy=(p->>'gps_accuracy')::numeric,gps_confirmed_at=now(),public_phone=nullif(p->>'phone',''),public_whatsapp=nullif(p->>'whatsapp',''),revision=revision+1,updated_at=clock_timestamp() where id=rid;
 nxt:=r.state;
 elsif p_operation='n5_listing_edit' and role='owner' then
 select * into r from public.ly_n5_listing where id=rid and org_id=p_org and partner for update;if not found then return null;end if;
 if coalesce(p->>'expected_revision','') !~ '^[0-9]{1,9}$' or (p->>'expected_revision')::integer<>r.revision or not (p ?| array['title','description','city','neighborhood','property_type','rent']) or p ?| array['unit_id','org_id','actor','partner','state','expires_at','duration_days','external_landlord_ref'] then return null;end if;
 update public.ly_n5_listing set title=case when p ? 'title' then trim(p->>'title') else title end,description=case when p ? 'description' then trim(p->>'description') else description end,city=case when p ? 'city' then trim(p->>'city') else city end,neighborhood=case when p ? 'neighborhood' then trim(p->>'neighborhood') else neighborhood end,property_type=case when p ? 'property_type' then trim(p->>'property_type') else property_type end,rent=case when p ? 'rent' then (p->>'rent')::bigint else rent end,revision=revision+1,updated_at=clock_timestamp() where id=rid;
 nxt:=r.state;
 elsif p_operation in ('n5_listing_publish','n5_listing_withdraw') and role='owner' then
 select * into r from public.ly_n5_listing where id=rid and org_id=p_org and partner for update;if not found then return null;end if;
 if p_operation='n5_listing_publish' and (not public.ly_n5_unit_available(r.unit_id,p_org) or (r.expires_at is not null and r.expires_at<=now()) or exists(select 1 from public.ly_n5_listing l where l.org_id=p_org and l.unit_id=r.unit_id and l.partner and l.state='published' and l.id<>rid)) then return null;end if;
 nxt:=case when p_operation='n5_listing_publish' then 'published' else 'withdrawn' end;update public.ly_n5_listing set state=nxt,withdrawal_reason=case when nxt='withdrawn' then 'voluntary' end,revision=revision+1,updated_at=clock_timestamp() where id=rid and state<>nxt;
 elsif p_operation='n5_assisted_listing_create' and role in ('publisher','support') then
 insert into public.ly_n5_listing(id,org_id,actor,title,description,city,neighborhood,property_type,rent,partner,state,duration_days) values(eid,p_org,p_actor,trim(p->>'title'),trim(p->>'description'),trim(p->>'city'),coalesce(trim(p->>'neighborhood'),''),coalesce(trim(p->>'property_type'),''),(p->>'rent')::bigint,false,'draft',(p->>'duration_days')::integer);nxt:='draft';
 elsif p_operation='n5_assisted_listing_declare_payment' and role='support' and exists(select 1 from public.ly_auth_operators where account_id=p_actor and active) then
 if (p->>'declared_on')::date>(now() at time zone 'Africa/Douala')::date then return null;end if;
 insert into public.ly_n5_assisted_settlement(id,org_id,external_landlord_ref,payment_reference,amount,approved_publications,declared_on,channel,declared_by,validation_note) values(eid,p_org,trim(p->>'external_landlord_ref'),trim(p->>'payment_reference'),(p->>'amount')::bigint,(p->>'approved_publications')::integer,(p->>'declared_on')::date,p->>'channel',p_actor,trim(p->>'note'));nxt:='external_payment_declared';
 elsif p_operation='n5_assisted_listing_activate' and role='support' and exists(select 1 from public.ly_auth_operators where account_id=p_actor and active) then
 select * into r from public.ly_n5_listing where id=rid and org_id=p_org and not partner for update;
 if not found or not (r.state='under_review' or r.state='published' and r.expires_at<=now()) or r.rent is null then return null;end if;
 if r.external_landlord_ref is not null and r.external_landlord_ref is distinct from trim(p->>'external_landlord_ref') then return null;end if;
 if not exists(select 1 from public.ly_n5_assisted_settlement z where z.id=(p->>'settlement_id')::uuid and z.org_id=p_org and z.external_landlord_ref=trim(p->>'external_landlord_ref') and z.approved_publications>(select count(*) from public.ly_n5_assisted_activation a where a.settlement_id=z.id)) then return null;end if;
 -- Explicit human attestation is required. This does not implement the undecided six-listing counting or renewal tariff.
 if p->'manual_tariff_review' is distinct from 'true'::jsonb then return null;end if;
 insert into public.ly_n5_assisted_activation(id,listing_id,settlement_id,actor,started_at,expires_at,note) values(eid,rid,(p->>'settlement_id')::uuid,p_actor,now(),now()+interval '2 months',trim(p->>'note'));
 update public.ly_n5_listing set state='published',external_landlord_ref=trim(p->>'external_landlord_ref'),expires_at=now()+interval '2 months' where id=rid;nxt:='published';
 elsif p_operation in ('n5_assisted_listing_submit','n5_assisted_listing_withdraw') and role in ('publisher','support') then
 select * into r from public.ly_n5_listing where id=rid and org_id=p_org and not partner and (actor=p_actor or role='support' and exists(select 1 from public.ly_auth_operators where account_id=p_actor and active)) for update;if not found then return null;end if;
 if p_operation='n5_assisted_listing_submit' and r.state not in ('draft','withdrawn') then return null;end if;
 nxt:=case when p_operation='n5_assisted_listing_submit' then 'under_review' else 'withdrawn' end;update public.ly_n5_listing set state=nxt where id=rid;
 elsif p_operation in ('n5_maintenance_triage','n5_maintenance_clarify','n5_maintenance_assign','n5_maintenance_start','n5_maintenance_complete','n5_maintenance_quote_approve','n5_maintenance_quote_revise','n5_maintenance_rework','n5_maintenance_close') and role in ('owner','manager','concierge') then
 select m.*,u.site_id into r from public.ly_n5_maintenance_request m join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id join public.ly_auth_sites st on st.id=u.site_id and st.org_id=u.org_id and st.active where m.id=rid and m.org_id=p_org for update of m;
 if not found then return null;end if;
 if role='manager' and not public.ly_arch_manager_access(p_actor,p_org,r.site_id,'supervision',true) then return null;end if;
 if role='concierge' and (r.assignee_id is distinct from p_actor or not exists(select 1 from public.ly_auth_scopes where account_id=p_actor and org_id=p_org and site_id=r.site_id) or p_operation not in ('n5_maintenance_start','n5_maintenance_complete','n5_maintenance_clarify')) then return null;end if;
 if length(trim(coalesce(p->>'note',''))) not between 3 and 500 then return null;end if;
 if p_operation='n5_maintenance_triage' and r.state in ('received','awaiting_landlord_reactivation','clarification_requested') and p->>'priority' in ('low','normal','urgent','critical') then nxt:='qualified';update public.ly_n5_maintenance_request set priority=p->>'priority' where id=rid;
 elsif p_operation='n5_maintenance_clarify' and r.state in ('received','qualified','assigned') then nxt:='clarification_requested';
 elsif p_operation='n5_maintenance_assign' and r.state in ('qualified','assigned','rework_requested') and exists(select 1 from public.ly_auth_accounts a join public.ly_auth_scopes sc on sc.account_id=a.id and sc.org_id=a.org_id where a.id=(p->>'assignee_id')::uuid and a.org_id=p_org and a.active and a.role_code in ('manager','concierge') and sc.site_id=r.site_id) then nxt:='assigned';update public.ly_n5_maintenance_request set assignee_id=(p->>'assignee_id')::uuid where id=rid;
 elsif p_operation='n5_maintenance_start' and r.state in ('assigned','rework_requested') and r.assignee_id is not null and not exists(select 1 from public.ly_n5_mission mi where mi.request_id=rid and mi.state not in ('draft','withdrawn','refused')) then nxt:='in_progress';
 elsif p_operation='n5_maintenance_complete' and r.state='in_progress' then nxt:='work_completed';
 elsif p_operation='n5_maintenance_rework' and r.state='work_completed' and role='owner' then nxt:='rework_requested';
 elsif p_operation='n5_maintenance_close' and r.state='work_completed' and role='owner' and not exists(select 1 from public.ly_n5_mission mi where mi.request_id=rid and mi.state not in ('draft','withdrawn','refused','completed')) then nxt:='closed';
 elsif p_operation in ('n5_maintenance_quote_approve','n5_maintenance_quote_revise') and role='owner' and r.state not in ('closed','received','awaiting_landlord_reactivation') then
 select q.amount into amount from public.ly_n5_quote q join public.ly_n5_mission mi on mi.id=q.mission_id where q.id=(p->>'quote_id')::uuid and mi.request_id=rid and mi.org_id=p_org and mi.state='accepted' and q.state='submitted' and q.version is null and q.valid_until>now() for update of q;if not found then return null;end if;
 update public.ly_n5_quote set state=case when p_operation='n5_maintenance_quote_approve' then 'approved' else 'revision_requested' end where id=(p->>'quote_id')::uuid;nxt:=r.state;
 else return null;end if;
 update public.ly_n5_maintenance_request set state=nxt where id=rid;
 elsif p_operation='n5_mission_draft' and role in ('owner','manager') then
 select m.*,u.site_id into r from public.ly_n5_maintenance_request m join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where m.id=(p->>'request_id')::uuid and m.org_id=p_org and m.state='qualified';if not found or role='manager' and not public.ly_arch_manager_access(p_actor,p_org,r.site_id,'supervision',true) then return null;end if;
 insert into public.ly_n5_mission(id,org_id,request_id,category,city,neighborhood,description,state) values(eid,p_org,r.id,p->>'category',trim(p->>'city'),coalesce(trim(p->>'neighborhood'),''),trim(p->>'description'),'draft');nxt:='draft';
 elsif p_operation in ('n5_mission_invite','n5_mission_publish','n5_mission_withdraw') and role='owner' then
 select * into r from public.ly_n5_mission where id=rid and org_id=p_org for update;if not found or r.state not in ('draft','pending_transmission') then return null;end if;
 if p_operation='n5_mission_invite' then if r.state<>'draft' or not exists(select 1 from public.ly_n5_provider v where v.id=(p->>'provider_id')::uuid and v.active and v.available and v.category=r.category and lower(v.city)=lower(r.city)) then return null;end if;update public.ly_n5_mission set provider_id=(p->>'provider_id')::uuid,mode='direct' where id=rid;
 elsif p_operation='n5_mission_publish' then if r.state<>'draft' then return null;end if;update public.ly_n5_mission set mode='network' where id=rid;end if;
 nxt:=case when p_operation='n5_mission_withdraw' then 'withdrawn' else 'pending_transmission' end;update public.ly_n5_mission set state=nxt where id=rid;
 elsif p_operation in ('n5_message_send','n5_message_read') and role in ('owner','manager') then
 select c.id,u.site_id into r from public.ly_n5_conversation c join public.ly_n5_mission mi on mi.id=c.mission_id and mi.provider_id=c.provider_id join public.ly_n5_maintenance_request m on m.id=mi.request_id and m.org_id=mi.org_id join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where c.id=rid and c.active and mi.state='accepted' and mi.org_id=p_org;
 if not found or role='manager' and not public.ly_arch_manager_access(p_actor,p_org,r.site_id,'supervision',true) then return null;end if;
 if p_operation='n5_message_send' then insert into public.ly_n5_message(id,conversation_id,actor,body,state) values(eid,rid,p_actor,trim(p->>'message'),'pending_transmission');nxt:='pending_transmission';else insert into public.ly_n5_message_read values(rid,p_actor,now()) on conflict(conversation_id,actor) do update set read_at=excluded.read_at;nxt:='read_locally';end if;
 elsif p_operation='n5_camera_link' and role='owner' then
 site:=(p->>'site_id')::uuid;if not exists(select 1 from public.ly_auth_sites where id=site and org_id=p_org and active) then return null;end if;
 if exists(select 1 from public.ly_n5_camera_link where org_id=p_org and site_id=site and camera_id=(p->>'camera_id')::uuid and state<>'revoked') then return null;end if;
 insert into public.ly_n5_camera_link(id,org_id,site_id,camera_id,actor,state) values(eid,p_org,site,(p->>'camera_id')::uuid,p_actor,'pending_verification');nxt:='pending_verification';
 elsif p_operation in ('n5_camera_grant','n5_camera_revoke_grant') and role='owner' then
 select * into r from public.ly_n5_camera_link where id=rid and org_id=p_org and state<>'revoked' for update;
 if not found or not exists(select 1 from public.ly_auth_accounts a join public.ly_auth_scopes sc on sc.account_id=a.id and sc.org_id=a.org_id where a.id=(p->>'account_id')::uuid and a.org_id=p_org and a.role_code='manager' and a.active and sc.site_id=r.site_id) then return null;end if;
 if p_operation='n5_camera_grant' then
  insert into public.ly_n5_camera_grant(link_id,account_id,granted_by,active) values(rid,(p->>'account_id')::uuid,p_actor,true) on conflict(link_id,account_id) do update set active=true,granted_by=excluded.granted_by,granted_at=now();nxt:='access_granted';
 else
  update public.ly_n5_camera_grant set active=false where link_id=rid and account_id=(p->>'account_id')::uuid and active;if not found then return null;end if;nxt:='access_revoked';
 end if;
 elsif p_operation='n5_camera_unlink' and role='owner' then
 update public.ly_n5_camera_link set state='revoked' where id=rid and org_id=p_org and state<>'revoked';if not found then return null;end if;update public.ly_n5_camera_grant set active=false where link_id=rid;nxt:='revoked';
 else return null;end if;
 result:=jsonb_build_object('id',coalesce(rid,eid),'state',nxt);
 if p_operation in ('n5_listing_create','n5_listing_edit','n5_listing_configure','n5_listing_publish','n5_listing_withdraw') then result:=result||jsonb_build_object('revision',(select revision from public.ly_n5_listing where id=coalesce(rid,eid)));end if;
 insert into public.ly_n5_app_event values(eid,p_org,p_actor,p_operation,p,result,now());return result;
exception when invalid_text_representation or numeric_value_out_of_range or check_violation or not_null_violation or foreign_key_violation or unique_violation then return null;
end $fn$;
revoke all on function public.ly_n5_unit_available(uuid,uuid),public.ly_n5_market_search(jsonb),public.ly_n5_application(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_n5_unit_available(uuid,uuid),public.ly_n5_market_search(jsonb),public.ly_n5_application(uuid,uuid,uuid,text,jsonb) to service_role;


-- Source 71264df36d23806cc55e46e47427264d3a2126b3: n6/schema.sql
-- LOYABLE isolated candidate. Apply after N1/N2/N3/N4/N5, never directly to shared production.

create table public.ly_n6_event(
 id uuid primary key,org_id uuid not null references public.ly_auth_orgs(id),kind text not null,object_id uuid not null,
 site_id uuid,subject_id uuid references public.ly_auth_accounts(id),membership_id uuid references public.ly_auth_tenant_memberships(id),
 capability text,created_at timestamptz not null default now(),foreign key(site_id,org_id) references public.ly_auth_sites(id,org_id)
);
create table public.ly_n6_notification(
 event_id uuid not null references public.ly_n6_event(id),account_id uuid not null references public.ly_auth_accounts(id),
 scope text not null,read_at timestamptz,archived_at timestamptz,primary key(event_id,account_id)
);
create table public.ly_n6_notification_preference(
 account_id uuid primary key references public.ly_auth_accounts(id),push_enabled boolean not null default true,
 quiet_start time,quiet_end time,check((quiet_start is null)=(quiet_end is null))
);
create table public.ly_n6_delivery(
 event_id uuid not null,account_id uuid not null,channel text not null check(channel in ('push','mail')),
 state text not null default 'queued' check(state in ('queued','dispatching','accepted','failed','unknown','cancelled')),
 attempt_id uuid,provider_ref text,changed_at timestamptz not null default now(),
 primary key(event_id,account_id,channel),foreign key(event_id,account_id) references public.ly_n6_notification(event_id,account_id)
);
create table public.ly_n6_ticket(
 central_ref text unique,central_state text,
 id uuid primary key, requester uuid not null references public.ly_auth_accounts(id),org_id uuid not null references public.ly_auth_orgs(id),
 category text not null check(category in ('account','rent','subscription','documents','maintenance','camera','technical')),
 subject text not null check(length(trim(subject)) between 3 and 160),state text not null default 'open' check(state in ('open','assigned','waiting_customer','resolved','closed')),
 assigned_to uuid references public.ly_auth_accounts(id),created_at timestamptz not null default now(),updated_at timestamptz not null default now(),
 foreign key(requester,org_id) references public.ly_auth_accounts(id,org_id)
);
create table public.ly_n6_central_message(id uuid primary key,ticket_id uuid not null references public.ly_n6_ticket(id),body text not null check(length(trim(body)) between 1 and 2000),created_at timestamptz not null default now());
create table public.ly_n6_ticket_message(
 id uuid primary key,ticket_id uuid not null references public.ly_n6_ticket(id),actor uuid not null references public.ly_auth_accounts(id),
 body text not null check(length(trim(body)) between 1 and 4000),internal boolean not null default false,created_at timestamptz not null default now()
);
create table public.ly_n6_gateway(
 id uuid primary key,org_id uuid not null,site_id uuid not null,label text not null check(length(trim(label)) between 1 and 100),
 secret_hash bytea not null,active boolean not null default true,last_seen_at timestamptz,created_at timestamptz not null default now(),
 foreign key(site_id,org_id) references public.ly_auth_sites(id,org_id)
);
create table public.ly_n6_camera(
 link_id uuid primary key references public.ly_n5_camera_link(id),gateway_id uuid not null references public.ly_n6_gateway(id),
 label text not null check(length(trim(label)) between 1 and 120),zone text not null check(zone in ('entrance','parking','corridor','common_area','perimeter')),
 protocol text not null check(protocol in ('onvif','rtsp','rtsps','nvr_channel','analog_encoder','https_api','vendor_sdk','cloud_api')),
 model text not null default '',firmware text not null default '',capabilities text[] not null default '{}'
 check(capabilities <@ array['live','replay','ptz','audio','events','recording','io']),
 state text not null default 'testing' check(state in ('testing','connected','limited','unsupported','failed','disabled')),
 last_seen_at timestamptz,privacy_approved boolean not null default false
);
create table public.ly_n6_camera_session(
 id uuid primary key default gen_random_uuid(),link_id uuid not null references public.ly_n6_camera(link_id),
 account_id uuid not null references public.ly_auth_accounts(id),device_id uuid not null references public.ly_auth_devices(id),
 token_hash bytea not null unique,kind text not null check(kind in ('live','replay')),expires_at timestamptz not null,revoked boolean not null default false
);
create table public.ly_n6_camera_event(
 id uuid primary key,link_id uuid not null references public.ly_n6_camera(link_id),kind text not null check(kind in ('motion','tamper','offline','online','alarm','smoke','fire','other')),
 occurred_at timestamptz not null,received_at timestamptz not null default now()
);
create table public.ly_n6_recording(
 id uuid primary key,link_id uuid not null references public.ly_n6_camera(link_id),starts_at timestamptz not null,ends_at timestamptz not null,
 sha256 text not null check(sha256 ~ '^[0-9a-f]{64}$'),stored_at timestamptz,check(ends_at>starts_at),unique(link_id,starts_at,ends_at)
);
create table public.ly_n6_media(
 id uuid primary key,org_id uuid not null references public.ly_auth_orgs(id),object_id uuid not null,kind text not null check(kind in ('listing_photo','maintenance_proof','message_attachment','support_attachment')),
 actor uuid not null references public.ly_auth_accounts(id),mime text not null check(mime in ('image/jpeg','image/png','application/pdf')),
 bytes bytea not null check(octet_length(bytes) between 1 and 2097152),created_at timestamptz not null default now(),withdrawn boolean not null default false
);
create index ly_n6_notification_account_idx on public.ly_n6_notification(account_id,event_id);
create index ly_n6_ticket_requester_idx on public.ly_n6_ticket(requester,updated_at);
create index ly_n6_recording_camera_idx on public.ly_n6_recording(link_id,starts_at);
create index ly_n6_media_object_idx on public.ly_n6_media(kind,object_id);
create function public.ly_n6_account(p_actor uuid,p_org uuid,p_device uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select exists(select 1 from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id and o.active join public.ly_auth_devices d on d.account_id=a.id and d.id=p_device and not d.revoked
 where a.id=p_actor and a.org_id=p_org and a.active and not a.reset_pending and not a.password_change_required and a.discovery_completed and a.tour_completed and a.accepted_legal_documents @> array['terms:2026-11-v1','privacy:2026-11-v1'])
$f$;
create function public.ly_n6_operator(p_actor uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select exists(select 1 from public.ly_auth_operators x join public.ly_auth_accounts a on a.id=x.account_id where x.account_id=p_actor and x.active and a.active and a.role_code='support')
$f$;
create function public.ly_n6_video_access(p_actor uuid,p_link uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select exists(select 1 from public.ly_n5_camera_link l join public.ly_auth_sites s on s.id=l.site_id and s.org_id=l.org_id and s.active
 join public.ly_auth_accounts a on a.id=p_actor and a.org_id=l.org_id and a.active
 join public.ly_auth_orgs o on o.id=a.org_id and o.active
 where l.id=p_link and l.state<>'revoked' and public.ly_bill_active(l.org_id)
 and (a.role_code='owner' or (a.role_code in ('manager','concierge') and exists(select 1 from public.ly_n5_camera_grant g join public.ly_auth_scopes sc on sc.account_id=g.account_id and sc.org_id=l.org_id and sc.site_id=l.site_id where g.link_id=l.id and g.account_id=a.id and g.active))))
$f$;
create function public.ly_n6_recipient(p_actor uuid,e public.ly_n6_event,p_scope text) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select exists(select 1 from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id and o.active where a.id=p_actor and a.active and not a.reset_pending
 and case p_scope
 when 'owner' then a.org_id=e.org_id and a.role_code='owner'
 when 'manager' then a.org_id=e.org_id and a.role_code='manager' and public.ly_arch_manager_access(a.id,e.org_id,e.site_id,e.capability,false)
 when 'tenant' then a.role_code='tenant' and exists(select 1 from public.ly_auth_tenant_memberships m where m.id=e.membership_id and m.tenant_id=a.id and m.landlord_org_id=e.org_id and m.state='active' and m.site_id=e.site_id)
 when 'self' then a.id=e.subject_id
 when 'assigned' then a.id=e.subject_id and a.role_code='concierge' and a.org_id=e.org_id and exists(select 1 from public.ly_auth_scopes s where s.account_id=a.id and s.org_id=e.org_id and s.site_id=e.site_id) and (e.kind='supervision.assigned' and exists(select 1 from public.ly_manager_task t where t.id=e.object_id and t.caretaker_id=a.id) or e.kind<>'supervision.assigned' and exists(select 1 from public.ly_n5_maintenance_request t where t.id=e.object_id and t.assignee_id=a.id))
 when 'video' then public.ly_n6_video_access(a.id,e.object_id)
 when 'ticket_owner' then exists(select 1 from public.ly_n6_ticket t where t.id=e.object_id and t.requester=a.id)
 when 'ticket_agent' then public.ly_n6_operator(a.id) and exists(select 1 from public.ly_n6_ticket t where t.id=e.object_id and t.assigned_to=a.id)
 else false end)
$f$;
create function public.ly_n6_emit(p_id uuid,p_org uuid,p_kind text,p_object uuid,p_site uuid,p_subject uuid,p_membership uuid,p_cap text,p_scopes text[]) returns void language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare e public.ly_n6_event; s text;
begin
 insert into public.ly_n6_event(id,org_id,kind,object_id,site_id,subject_id,membership_id,capability) values(p_id,p_org,p_kind,p_object,p_site,p_subject,p_membership,p_cap) on conflict(id) do nothing returning * into e;
 if not found then return;end if;
 foreach s in array p_scopes loop
  insert into public.ly_n6_notification(event_id,account_id,scope) select e.id,a.id,s from public.ly_auth_accounts a where public.ly_n6_recipient(a.id,e,s) on conflict do nothing;
 end loop;
 insert into public.ly_n6_delivery(event_id,account_id,channel) select n.event_id,n.account_id,'push' from public.ly_n6_notification n left join public.ly_n6_notification_preference p on p.account_id=n.account_id where n.event_id=e.id and coalesce(p.push_enabled,true) on conflict do nothing;
end $f$;
-- Actual committed domain rows drive notifications; not arbitrary client-supplied event names.
create function public.ly_n6_business_event() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare j jsonb:=to_jsonb(new); oldj jsonb; org uuid; obj uuid; ev uuid; l uuid; d uuid; s uuid; m uuid; subject uuid; k text; cap text; scopes text[]; q record;
begin
 if current_setting('loyable.business_restore',true)='on' then return new;end if;
 if TG_OP='UPDATE' then oldj:=to_jsonb(old);if oldj=j then return new;end if;end if;
 org:=nullif(j->>'org_id','')::uuid;obj:=nullif(j->>'id','')::uuid;
 case TG_TABLE_NAME
 when 'ly_property_declaration' then k:='rent.declared';d:=(j->>'due_id')::uuid;cap:='payment';scopes:=array['owner','manager'];
 when 'ly_property_payment' then k:='rent.confirmed';d:=(j->>'due_id')::uuid;cap:='payment';scopes:=array['owner','manager','tenant'];
 when 'ly_property_receipt' then k:='rent.receipt_available';select due_id into d from public.ly_property_payment where id=obj;scopes:=array['tenant'];
 when 'ly_property_quittance' then k:='rent.discharge_available';d:=obj;scopes:=array['tenant'];
 when 'ly_property_declaration_decision' then if j->>'decision'<>'rejected' then return new;end if;obj:=(j->>'declaration_id')::uuid;select org_id,due_id into org,d from public.ly_property_declaration where id=obj;k:='rent.rejected';scopes:=array['tenant'];
 when 'ly_property_contract' then k:='lease.contract_available';l:=(j->>'lease_id')::uuid;scopes:=array['tenant'];
 when 'ly_property_deposit' then k:='deposit.changed';l:=(j->>'lease_id')::uuid;cap:='deposit';scopes:=array['owner','manager','tenant'];
 when 'ly_property_advance' then k:='advance.changed';l:=(j->>'lease_id')::uuid;cap:='payment';scopes:=array['owner','manager','tenant'];
 when 'ly_property_rebill' then k:='charge.rebilled';l:=(j->>'lease_id')::uuid;cap:='expense';scopes:=array['owner','manager','tenant'];
 when 'ly_property_lease_request' then k:='lease.requested';l:=(j->>'lease_id')::uuid;cap:='lease';scopes:=array['owner','manager'];
 when 'ly_property_lease_request_decision' then obj:=(j->>'request_id')::uuid;select org_id,lease_id into org,l from public.ly_property_lease_request where id=obj;k:='lease.decided';scopes:=array['tenant'];
 when 'ly_property_reminder_delivery' then obj:=(j->>'reminder_id')::uuid;select org_id,due_id into org,d from public.ly_property_reminder where id=obj;k:='rent.reminder_published';scopes:=array['tenant'];
 when 'ly_property_mail_sent' then obj:=(j->>'job_id')::uuid;select org_id,due_id into org,d from public.ly_property_mail_job where id=obj;k:='mail.accepted';cap:='reminder';scopes:=array['owner','manager'];
 when 'ly_bill_reminder' then obj:=org;k:='subscription.expiring';scopes:=array['owner'];
 when 'ly_bill_subscription' then if TG_OP='UPDATE' and oldj->'valid_until'=j->'valid_until' and oldj->'administratively_suspended'=j->'administratively_suspended' then return new;end if;obj:=org;k:='subscription.changed';scopes:=array['owner'];
 when 'ly_bill_reward' then org:=(j->>'parent_org')::uuid;obj:=org;k:='referral.changed';scopes:=array['owner'];
 when 'ly_n5_maintenance_request' then l:=(j->>'lease_id')::uuid;subject:=nullif(j->>'assignee_id','')::uuid;cap:='supervision';if TG_OP='INSERT' then k:='maintenance.created';scopes:=array['owner','manager'];elsif oldj->'assignee_id' is distinct from j->'assignee_id' and subject is not null then k:='maintenance.assigned';scopes:=array['assigned','manager','tenant','owner'];elsif oldj->'state' is distinct from j->'state' then k:='maintenance.updated';scopes:=array['owner','manager','tenant','assigned'];else return new;end if;
 when 'ly_n5_listing' then if TG_OP='UPDATE' and oldj->'state'=j->'state' then return new;end if;if j->>'partner'='true' then k:='listing.changed';scopes:=array['owner'];else return new;end if;
 when 'ly_associate_notice' then subject:=(j->>'account_id')::uuid;k:='associate.changed';scopes:=array['self','owner'];
 when 'ly_manager_task' then subject:=(j->>'caretaker_id')::uuid;s:=(j->>'site_id')::uuid;k:='supervision.assigned';scopes:=array['assigned'];
 when 'ly_auth_tenant_memberships' then org:=(j->>'landlord_org_id')::uuid;subject:=(j->>'tenant_id')::uuid;s:=(j->>'site_id')::uuid;k:='tenant.membership';scopes:=array['self','owner'];if TG_OP='UPDATE' and oldj->'state'=j->'state' then return new;end if;
 else return new;end case;
 if d is not null then select lease_id into l from public.ly_property_due where id=d and org_id=org;end if;
 if l is not null then select x.membership_id,u.site_id into m,s from public.ly_property_lease x join public.ly_property_unit u on u.id=x.unit_id and u.org_id=x.org_id where x.id=l and x.org_id=org;end if;
 if org is null or obj is null then return new;end if;
 ev:=gen_random_uuid();
 perform public.ly_n6_emit(ev,org,k,obj,s,subject,m,cap,scopes);return new;
end $f$;
do $f$ declare t text;begin
 foreach t in array array['ly_property_declaration','ly_property_payment','ly_property_receipt','ly_property_quittance','ly_property_declaration_decision','ly_property_contract','ly_property_deposit','ly_property_advance','ly_property_rebill','ly_property_lease_request','ly_property_lease_request_decision','ly_property_reminder_delivery','ly_property_mail_sent','ly_bill_reminder','ly_associate_notice','ly_manager_task'] loop
 execute format('create trigger ly_n6_notify after insert on public.%I for each row execute function public.ly_n6_business_event()',t);end loop;
 foreach t in array array['ly_bill_subscription','ly_bill_reward','ly_n5_maintenance_request','ly_n5_listing','ly_auth_tenant_memberships'] loop
 execute format('create trigger ly_n6_notify after insert or update on public.%I for each row execute function public.ly_n6_business_event()',t);end loop;
end $f$;
-- Scheduler is service-only; durable dedup by due/stage, independent of Gmail availability.
create function public.ly_n6_schedule_due() returns integer language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare q record;n integer:=0;stage integer;key uuid;
begin
 for q in select d.id,d.org_id,d.due_on,l.membership_id,u.site_id from public.ly_property_due d join public.ly_property_lease l on l.id=d.lease_id and l.org_id=d.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id join public.ly_auth_tenant_memberships m on m.id=l.membership_id and m.state='active' where not exists(select 1 from public.ly_property_lease_close c where c.lease_id=l.id) and d.amount>coalesce((select sum(p.amount) from public.ly_property_payment p where p.due_id=d.id),0)
 loop
 stage:=(now() at time zone 'Africa/Douala')::date-q.due_on;
 if stage in (-3,0,3,7,15) then key:=md5('ly-due:'||q.id::text||':'||stage::text)::uuid;
 if not exists(select 1 from public.ly_n6_event where id=key) then perform public.ly_n6_emit(key,q.org_id,case when stage>0 then 'rent.overdue' else 'rent.due' end,q.id,q.site_id,null,q.membership_id,'reminder',array['owner','manager','tenant']);n:=n+1;end if;end if;
 end loop;return n;
end $f$;
-- Authenticated application actions. Actor and organization are derived by the existing GoTrue adapter.
create function public.ly_n6_workspace(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare role text; rid uuid; eid uuid; t public.ly_n6_ticket; g public.ly_n6_gateway; c public.ly_n6_camera; l public.ly_n5_camera_link; tok text; rows jsonb; flag boolean; nxt text; chosen_locale text;
begin
 if jsonb_typeof(p) is distinct from 'object' or not public.ly_n6_account(p_actor,p_org,p_device) then return null;end if;
 select role_code into role from public.ly_auth_accounts where id=p_actor;
 if p_op='n6_notification_list' then
 select coalesce(jsonb_agg(to_jsonb(x)),'[]'::jsonb) into rows from (select e.id,e.kind,e.object_id,e.created_at,n.read_at,n.archived_at from public.ly_n6_notification n join public.ly_n6_event e on e.id=n.event_id where n.account_id=p_actor and public.ly_n6_recipient(p_actor,e,n.scope) and (coalesce((p->>'archived')::boolean,false) or n.archived_at is null) order by e.created_at desc,e.id limit 100 offset greatest(0,least(coalesce((p->>'offset')::integer,0),10000))) x;
 return jsonb_build_object('rows',rows,'unread',(select count(*) from public.ly_n6_notification n join public.ly_n6_event e on e.id=n.event_id where n.account_id=p_actor and n.read_at is null and n.archived_at is null and public.ly_n6_recipient(p_actor,e,n.scope)));
 elsif p_op in ('n6_notification_read','n6_notification_archive') then
 update public.ly_n6_notification n set read_at=case when p_op='n6_notification_read' then coalesce(n.read_at,now()) else n.read_at end,archived_at=case when p_op='n6_notification_archive' then coalesce(n.archived_at,now()) else n.archived_at end from public.ly_n6_event e where n.event_id=e.id and n.account_id=p_actor and e.id=(p->>'event_id')::uuid and public.ly_n6_recipient(p_actor,e,n.scope);if not found then return null;end if;return jsonb_build_object('saved',true);
 elsif p_op='n6_notification_preferences' then
 if p ? 'push_enabled' then if jsonb_typeof(p->'push_enabled')<>'boolean' then return null;end if;insert into public.ly_n6_notification_preference(account_id,push_enabled,quiet_start,quiet_end) values(p_actor,(p->>'push_enabled')::boolean,(p->>'quiet_start')::time,(p->>'quiet_end')::time) on conflict(account_id) do update set push_enabled=excluded.push_enabled,quiet_start=excluded.quiet_start,quiet_end=excluded.quiet_end;end if;
 return coalesce((select to_jsonb(x)-'account_id' from public.ly_n6_notification_preference x where account_id=p_actor),jsonb_build_object('push_enabled',true));
 elsif p_op='n6_locale_set' then chosen_locale:=p->>'locale';if chosen_locale not in ('fr','en','ff-CM','ar') or chosen_locale is null then return null;end if;update public.ly_auth_accounts set locale=chosen_locale where id=p_actor;return jsonb_build_object('locale',chosen_locale);
 elsif p_op='n6_support_create' then
 if role='support' then return null;end if;eid:=(p->>'event_id')::uuid;
 insert into public.ly_n6_ticket(id,requester,org_id,category,subject) values(eid,p_actor,p_org,p->>'category',trim(p->>'subject')) on conflict do nothing;
 select * into t from public.ly_n6_ticket where id=eid and requester=p_actor and org_id=p_org and category=p->>'category' and subject=trim(p->>'subject');if not found then return null;end if;
 insert into public.ly_n6_ticket_message(id,ticket_id,actor,body) values(eid,eid,p_actor,trim(p->>'message')) on conflict do nothing;
 if not exists(select 1 from public.ly_n6_ticket_message where id=eid and ticket_id=eid and actor=p_actor and body=trim(p->>'message')) then return null;end if;
 return jsonb_build_object('id',eid,'state',t.state);
 elsif p_op='n6_support_list' then
 select coalesce(jsonb_agg(to_jsonb(x)),'[]'::jsonb) into rows from (select id,category,subject,coalesce(central_state,state) as state,central_ref,created_at,updated_at from public.ly_n6_ticket where requester=p_actor or (public.ly_n6_operator(p_actor) and central_ref is null and (assigned_to=p_actor or assigned_to is null and state='open')) order by updated_at desc limit 100) x;return jsonb_build_object('rows',rows);
 elsif p_op in ('n6_support_claim','n6_support_messages','n6_support_reply','n6_support_status') then
 rid:=(p->>'ticket_id')::uuid;select * into t from public.ly_n6_ticket where id=rid for update;if not found then return null;end if;
 if p_op='n6_support_claim' then if t.central_ref is not null or not public.ly_n6_operator(p_actor) or t.assigned_to is not null or t.state<>'open' then return null;end if;update public.ly_n6_ticket set assigned_to=p_actor,state='assigned',updated_at=now() where id=rid;perform public.ly_n6_emit(gen_random_uuid(),t.org_id,'support.created',rid,null,null,null,null,array['ticket_agent']);return jsonb_build_object('id',rid,'state','assigned');end if;
 if t.requester<>p_actor and not (t.assigned_to=p_actor and public.ly_n6_operator(p_actor)) then return null;end if;
 if p_op='n6_support_messages' then select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at,x.id),'[]'::jsonb) into rows from (select * from (select id,actor,body,internal,created_at from public.ly_n6_ticket_message where ticket_id=rid and (not internal or t.assigned_to=p_actor and public.ly_n6_operator(p_actor)) union all select id,null::uuid as actor,body,false as internal,created_at from public.ly_n6_central_message where ticket_id=rid) combined order by created_at desc,id desc limit 100 offset greatest(0,least(coalesce((p->>'offset')::integer,0),10000))) x;return jsonb_build_object('rows',rows);end if;
 if t.state='closed' or t.central_state='closed' or t.central_ref is not null and t.requester<>p_actor then return null;end if;
 if p_op='n6_support_reply' then
 flag:=coalesce((p->>'internal')::boolean,false);if flag and t.requester=p_actor then return null;end if;eid:=(p->>'event_id')::uuid;
 insert into public.ly_n6_ticket_message(id,ticket_id,actor,body,internal) values(eid,rid,p_actor,trim(p->>'message'),flag) on conflict do nothing;
 if not found then if not exists(select 1 from public.ly_n6_ticket_message where id=eid and ticket_id=rid and actor=p_actor and body=trim(p->>'message') and internal=flag) then return null;end if;return jsonb_build_object('id',eid);end if;
 if not flag then update public.ly_n6_ticket set updated_at=now(),state=case when t.requester=p_actor then case when assigned_to is null then 'open' else 'assigned' end else 'waiting_customer' end where id=rid;perform public.ly_n6_emit(eid,t.org_id,'support.reply',rid,null,null,null,null,case when t.requester=p_actor then array['ticket_agent'] else array['ticket_owner'] end);end if;return jsonb_build_object('id',eid);
 end if;
 nxt:=p->>'state';if t.central_ref is not null and not (t.requester=p_actor and t.central_state='resolved' and nxt='closed') then return null;end if;
 if not ((t.assigned_to=p_actor and public.ly_n6_operator(p_actor) and nxt in ('assigned','waiting_customer','resolved')) or (t.requester=p_actor and coalesce(t.central_state,t.state)='resolved' and nxt='closed')) then return null;end if;
 if t.state<>nxt then update public.ly_n6_ticket set state=nxt,updated_at=now() where id=rid;perform public.ly_n6_emit(gen_random_uuid(),t.org_id,'support.status',rid,null,null,null,null,array['ticket_owner','ticket_agent']);end if;return jsonb_build_object('state',nxt);
 elsif p_op='n6_gateway_enroll' then
 if role<>'owner' or not public.ly_bill_active(p_org) or p->>'privacy_approved' is distinct from 'true' then return null;end if;rid:=(p->>'site_id')::uuid;
 if not exists(select 1 from public.ly_auth_sites where id=rid and org_id=p_org and active) then return null;end if;
 tok:=replace(gen_random_uuid()::text,'-','')||replace(gen_random_uuid()::text,'-','');eid:=(p->>'event_id')::uuid;
 insert into public.ly_n6_gateway(id,org_id,site_id,label,secret_hash) values(eid,p_org,rid,trim(p->>'label'),sha256(convert_to(tok,'UTF8'))) on conflict do nothing;if not found then return null;end if;return jsonb_build_object('id',eid,'enrollment_secret',tok);
 elsif p_op='n6_gateway_revoke' then
 if role<>'owner' then return null;end if;update public.ly_n6_gateway set active=false where id=(p->>'gateway_id')::uuid and org_id=p_org and active;if not found then return null;end if;return jsonb_build_object('revoked',true);
 elsif p_op='n6_camera_register' then
 if role<>'owner' or not public.ly_bill_active(p_org) or p->>'privacy_approved' is distinct from 'true' then return null;end if;
 select * into l from public.ly_n5_camera_link where id=(p->>'link_id')::uuid and org_id=p_org and state<>'revoked';if not found then return null;end if;
 select * into g from public.ly_n6_gateway where id=(p->>'gateway_id')::uuid and org_id=p_org and site_id=l.site_id and active;if not found then return null;end if;
 insert into public.ly_n6_camera(link_id,gateway_id,label,zone,protocol,model,firmware,privacy_approved) values(l.id,g.id,trim(p->>'label'),p->>'zone',p->>'protocol',left(coalesce(p->>'model',''),120),left(coalesce(p->>'firmware',''),120),true) on conflict do nothing;if not found then return null;end if;return jsonb_build_object('id',l.id,'state','testing');
 elsif p_op='n6_camera_inventory' then
 select coalesce(jsonb_agg(jsonb_build_object('id',x.link_id,'label',x.label,'zone',x.zone,'protocol',x.protocol,'model',x.model,'firmware',x.firmware,'capabilities',x.capabilities,'state',case when not g.active or g.last_seen_at is null or g.last_seen_at<now()-interval '2 minutes' or x.last_seen_at is null or x.last_seen_at<now()-interval '15 minutes' then 'offline' else x.state end,'site_id',g.site_id)),'[]'::jsonb) into rows from public.ly_n6_camera x join public.ly_n6_gateway g on g.id=x.gateway_id where public.ly_n6_video_access(p_actor,x.link_id);return jsonb_build_object('rows',rows);
 elsif p_op in ('n6_camera_session','n6_camera_history') then
 rid:=(p->>'link_id')::uuid;if not public.ly_n6_video_access(p_actor,rid) then return null;end if;
 select * into c from public.ly_n6_camera where link_id=rid and privacy_approved;if not found then return null;end if;
 if p_op='n6_camera_history' then select coalesce(jsonb_agg(to_jsonb(x)),'[]'::jsonb) into rows from (select id,starts_at,ends_at,stored_at from public.ly_n6_recording where link_id=rid order by starts_at desc limit 100 offset greatest(0,least(coalesce((p->>'offset')::integer,0),10000))) x;return jsonb_build_object('rows',rows);end if;
 nxt:=p->>'kind';if nxt not in ('live','replay') or nxt is null or not nxt=any(c.capabilities) or c.state not in ('connected','limited') or c.last_seen_at is null or c.last_seen_at<now()-interval '15 minutes' or not exists(select 1 from public.ly_n6_gateway where id=c.gateway_id and active and last_seen_at>=now()-interval '2 minutes') then return null;end if;
 tok:=replace(gen_random_uuid()::text,'-','')||replace(gen_random_uuid()::text,'-','');
 insert into public.ly_n6_camera_session(link_id,account_id,device_id,token_hash,kind,expires_at) values(rid,p_actor,p_device,sha256(convert_to(tok,'UTF8')),nxt,now()+interval '5 minutes') returning id into eid;return jsonb_build_object('session_id',eid,'token',tok,'expires_in',300,'kind',nxt);
 elsif p_op='n6_camera_session_revoke' then update public.ly_n6_camera_session set revoked=true where id=(p->>'session_id')::uuid and account_id=p_actor and device_id=p_device;return jsonb_build_object('revoked',found);
 end if;return null;
exception when invalid_text_representation or check_violation or not_null_violation or foreign_key_violation or numeric_value_out_of_range or invalid_datetime_format then return null;
end $f$;
-- A trusted media proxy must call this for every authorization, never accept client assertions.
create function public.ly_n6_media_authorize(p_token text,p_link uuid,p_kind text) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select exists(select 1 from public.ly_n6_camera_session s join public.ly_n6_camera c on c.link_id=s.link_id join public.ly_n6_gateway g on g.id=c.gateway_id join public.ly_auth_accounts a on a.id=s.account_id where s.link_id=p_link and s.kind=p_kind and s.token_hash=sha256(convert_to(p_token,'UTF8')) and not s.revoked and s.expires_at>now() and public.ly_n6_account(s.account_id,a.org_id,s.device_id) and public.ly_n6_video_access(s.account_id,s.link_id) and c.privacy_approved and c.state in ('connected','limited') and s.kind=any(c.capabilities) and g.active and g.last_seen_at>=now()-interval '2 minutes' and c.last_seen_at>=now()-interval '15 minutes')
$f$;
-- Gateway reports are authenticated with the enrolled site secret; no credentials or stream URLs stored.
create function public.ly_n6_gateway_report(p_gateway uuid,p_secret text,p jsonb) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare g public.ly_n6_gateway;c public.ly_n6_camera;caps text[];event_kind text;eid uuid;at_time timestamptz;nxt text;
begin
 if jsonb_typeof(p) is distinct from 'object' then return false;end if;
 select * into g from public.ly_n6_gateway where id=p_gateway and active and secret_hash=sha256(convert_to(p_secret,'UTF8')) for update;if not found then return false;end if;
 if not public.ly_bill_active(g.org_id) or not exists(select 1 from public.ly_auth_sites where id=g.site_id and org_id=g.org_id and active) then return false;end if;
 if p->>'type'='heartbeat' then update public.ly_n6_gateway set last_seen_at=now() where id=g.id;return true;end if;
 select x.* into c from public.ly_n6_camera x join public.ly_n5_camera_link l on l.id=x.link_id and l.org_id=g.org_id and l.site_id=g.site_id and l.state<>'revoked' where x.link_id=(p->>'link_id')::uuid and x.gateway_id=g.id and x.privacy_approved for update of x;if not found then return false;end if;
 if p->>'type'='camera_health' then
 select coalesce(array_agg(distinct v),'{}') into caps from jsonb_array_elements_text(p->'capabilities') v;
 nxt:=p->>'state';if nxt not in ('connected','limited','unsupported','failed') or nxt is null or not caps<@array['live','replay','ptz','audio','events','recording','io'] or (nxt in ('connected','limited') and cardinality(caps)=0) then return false;end if;
 update public.ly_n6_camera set state=nxt,capabilities=caps,last_seen_at=now() where link_id=c.link_id;
 update public.ly_n5_camera_link set state=case when nxt in ('connected','limited') then 'verified' else 'pending_verification' end,last_seen_at=now() where id=c.link_id;
 if c.state<>nxt then perform public.ly_n6_emit(gen_random_uuid(),g.org_id,'camera.health',c.link_id,g.site_id,null,null,null,array['video']);end if;return true;
 elsif p->>'type'='event' then
 eid:=(p->>'event_id')::uuid;event_kind:=p->>'kind';at_time:=(p->>'occurred_at')::timestamptz;if at_time>now()+interval '30 seconds' then return false;end if;
 insert into public.ly_n6_camera_event(id,link_id,kind,occurred_at) values(eid,c.link_id,event_kind,at_time) on conflict do nothing;
 if found then perform public.ly_n6_emit(eid,g.org_id,'camera.alert',c.link_id,g.site_id,null,null,null,array['video']);end if;
 return exists(select 1 from public.ly_n6_camera_event where id=eid and link_id=c.link_id and ly_n6_camera_event.kind=event_kind and occurred_at=at_time);
 elsif p->>'type'='recording' then
 if not 'recording'=any(c.capabilities) then return false;end if;
 eid:=(p->>'event_id')::uuid;insert into public.ly_n6_recording(id,link_id,starts_at,ends_at,sha256) values(eid,c.link_id,(p->>'starts_at')::timestamptz,(p->>'ends_at')::timestamptz,p->>'sha256') on conflict do nothing;
 return exists(select 1 from public.ly_n6_recording x where x.id=eid and x.link_id=c.link_id and x.sha256=p->>'sha256');
 end if;return false;
exception when invalid_text_representation or check_violation or not_null_violation or invalid_datetime_format then return false;
end $f$;
do $f$ declare t text;f record;begin
 foreach t in array array['ly_n6_event','ly_n6_notification','ly_n6_notification_preference','ly_n6_delivery','ly_n6_ticket','ly_n6_ticket_message','ly_n6_gateway','ly_n6_camera','ly_n6_camera_session','ly_n6_camera_event','ly_n6_recording','ly_n6_media'] loop
 execute format('alter table public.%I enable row level security',t);execute format('alter table public.%I force row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure as sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,6)='ly_n6_' loop
 execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $f$;

-- Explicit current object permissions for B5 and support attachments.
create function public.ly_n6_attachment_access(p_actor uuid,p_org uuid,p_kind text,p_object uuid,p_write boolean) returns boolean language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare a public.ly_auth_accounts; q record;
begin
 select * into a from public.ly_auth_accounts where id=p_actor and org_id=p_org and active;if not found then return false;end if;
 if p_kind='listing_photo' then
 return exists(select 1 from public.ly_n5_listing l where l.id=p_object and l.org_id=p_org and ((l.partner and a.role_code='owner' and public.ly_bill_active(p_org)) or (not l.partner and (a.role_code='publisher' and l.actor=p_actor or public.ly_n6_operator(p_actor)))));
 elsif p_kind='maintenance_proof' then
 select m.tenant_id,m.assignee_id,m.org_id,m.state,l.membership_id,u.site_id into q from public.ly_n5_maintenance_request m join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where m.id=p_object;if not found then return false;end if;
 return (not p_write or q.state<>'closed') and ((a.role_code='tenant' and q.tenant_id=p_actor and exists(select 1 from public.ly_auth_tenant_memberships t where t.id=q.membership_id and t.tenant_id=p_actor and t.state='active')) or (q.org_id=p_org and public.ly_bill_active(p_org) and (a.role_code='owner' or a.role_code='manager' and public.ly_arch_manager_access(p_actor,p_org,q.site_id,'supervision',p_write) or a.role_code='concierge' and q.assignee_id=p_actor and exists(select 1 from public.ly_auth_scopes s where s.account_id=p_actor and s.org_id=p_org and s.site_id=q.site_id))));
 elsif p_kind='message_attachment' then
 return exists(select 1 from public.ly_n5_conversation c join public.ly_n5_mission mi on mi.id=c.mission_id and mi.provider_id=c.provider_id join public.ly_n5_maintenance_request m on m.id=mi.request_id and m.org_id=mi.org_id join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where c.id=p_object and c.active and mi.state='accepted' and mi.org_id=p_org and public.ly_bill_active(p_org) and (a.role_code='owner' or a.role_code='manager' and public.ly_arch_manager_access(p_actor,p_org,u.site_id,'supervision',p_write)));
 elsif p_kind='support_attachment' then
 return exists(select 1 from public.ly_n6_ticket t where t.id=p_object and (not p_write or t.state<>'closed') and (t.requester=p_actor or t.assigned_to=p_actor and public.ly_n6_operator(p_actor)));
 end if;return false;
end $f$;
create function public.ly_n6_attachment(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare k text; obj uuid; eid uuid; content bytea; mt text; row_data public.ly_n6_media; target_org uuid; result jsonb; attachment_limit integer;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or jsonb_typeof(p) is distinct from 'object' then return null;end if;
 k:=p->>'kind';obj:=(p->>'object_id')::uuid;
 if not public.ly_n6_attachment_access(p_actor,p_org,k,obj,p_op in ('n6_attachment_put','n6_attachment_withdraw')) then return null;end if;
 if p_op='n6_attachment_list' then
 select coalesce(jsonb_agg(jsonb_build_object('id',id,'mime',mime,'size',octet_length(bytes),'created_at',created_at,'published',case when k='listing_photo' then published else null end) order by created_at,id),'[]'::jsonb) into result from public.ly_n6_media where kind=k and object_id=obj and not withdrawn;
 return jsonb_build_object('rows',result);
 end if;
 eid:=(p->>'attachment_id')::uuid;
 if p_op='n6_attachment_put' then
 mt:=p->>'mime';if mt not in ('image/jpeg','image/png','application/pdf') or mt is null or k='listing_photo' and mt='application/pdf' or length(p->>'content')>2796204 then return null;end if;
 content:=decode(p->>'content','base64');if content is null or octet_length(content) not between 1 and 2097152 then return null;end if;
 if (mt='image/png' and substring(content from 1 for 8)<>decode('89504e470d0a1a0a','hex')) or (mt='image/jpeg' and substring(content from 1 for 3)<>decode('ffd8ff','hex')) or (mt='application/pdf' and substring(content from 1 for 5)<>convert_to('%PDF-','UTF8')) then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended(k||obj::text,0));
 select * into row_data from public.ly_n6_media where id=eid;
 if found then if row_data.actor<>p_actor or row_data.object_id<>obj or row_data.kind<>k or row_data.mime<>mt or row_data.bytes<>content or row_data.withdrawn then return null;end if;return jsonb_build_object('id',eid);end if;
 attachment_limit:=case when k='listing_photo' then 6 else 20 end;
 if (select count(*) from public.ly_n6_media where object_id=obj and kind=k and not withdrawn)>=attachment_limit then return null;end if;
 target_org:=p_org;
 if k='maintenance_proof' then select org_id into target_org from public.ly_n5_maintenance_request where id=obj;elsif k='support_attachment' then select org_id into target_org from public.ly_n6_ticket where id=obj;end if;
 insert into public.ly_n6_media(id,org_id,object_id,kind,actor,mime,bytes) values(eid,target_org,obj,k,p_actor,mt,content);
 return jsonb_build_object('id',eid,'sha256',encode(sha256(content),'hex'));
 elsif p_op='n6_attachment_get' then
 select * into row_data from public.ly_n6_media where id=eid and object_id=obj and kind=k and not withdrawn;if not found then return null;end if;
 return jsonb_build_object('id',eid,'mime',row_data.mime,'content',encode(row_data.bytes,'base64'));
 elsif p_op='n6_attachment_withdraw' then
 update public.ly_n6_media set withdrawn=true where id=eid and object_id=obj and kind=k and actor=p_actor and not withdrawn;if not found then return null;end if;return jsonb_build_object('withdrawn',true);
 end if;return null;
exception when data_exception or check_violation or not_null_violation or foreign_key_violation then return null;
end $f$;
-- Public listing photos only if the listing is currently visible under its actual commercial rules.
create function public.ly_n6_public_photo(p_listing uuid,p_photo uuid default null) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $f$
 select case when p_photo is null then jsonb_build_object('rows',coalesce(jsonb_agg(jsonb_build_object('id',m.id,'mime',m.mime) order by m.created_at,m.id),'[]'::jsonb)) else (jsonb_agg(jsonb_build_object('id',m.id,'mime',m.mime,'content',encode(m.bytes,'base64')))->0) end
 from public.ly_n6_media m join public.ly_n5_listing l on l.id=m.object_id join public.ly_auth_orgs o on o.id=l.org_id and o.active
 where l.id=p_listing and m.kind='listing_photo' and not m.withdrawn and l.state='published' and (l.expires_at is null or l.expires_at>now()) and ((l.partner and public.ly_bill_active(l.org_id) and public.ly_n5_unit_available(l.unit_id,l.org_id)) or (not l.partner and l.expires_at>now())) and (p_photo is null or m.id=p_photo)
$f$;
-- Outbox delivery: claim with a lease, revalidate rights and quiet hours; ambiguous outcomes are not blindly replayed.
create function public.ly_n6_delivery_claim(p_attempt uuid) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare x record; wall time:=(now() at time zone 'Africa/Douala')::time;
begin
 update public.ly_n6_delivery set state='unknown',changed_at=now() where state='dispatching' and changed_at<now()-interval '10 minutes';
 select d.event_id,d.account_id,d.channel,e.kind,a.locale into x from public.ly_n6_delivery d join public.ly_n6_event e on e.id=d.event_id join public.ly_n6_notification n on n.event_id=d.event_id and n.account_id=d.account_id join public.ly_auth_accounts a on a.id=n.account_id left join public.ly_n6_notification_preference p on p.account_id=a.id
 where d.state='queued' and d.channel='push' and n.archived_at is null and n.read_at is null and public.ly_n6_recipient(a.id,e,n.scope) and coalesce(p.push_enabled,true)
 and (e.kind in ('camera.alert','account.security','camera.access') or p.quiet_start is null or p.quiet_start=p.quiet_end or not (case when p.quiet_start<p.quiet_end then wall>=p.quiet_start and wall<p.quiet_end else wall>=p.quiet_start or wall<p.quiet_end end))
 order by e.created_at,d.event_id,d.account_id limit 1 for update of d skip locked;
 if not found then return null;end if;
 update public.ly_n6_delivery set state='dispatching',attempt_id=p_attempt,changed_at=now() where event_id=x.event_id and account_id=x.account_id and channel=x.channel;
 return jsonb_build_object('event_id',x.event_id,'account_id',x.account_id,'channel',x.channel,'kind',x.kind,'locale',x.locale);
end $f$;
create function public.ly_n6_delivery_finish(p_attempt uuid,p_state text,p_provider text default null) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 if p_state not in ('accepted','failed','unknown','cancelled') or p_state is null or (p_state='accepted' and (p_provider is null or length(p_provider) not between 1 and 250)) then return false;end if;
 update public.ly_n6_delivery set state=p_state,provider_ref=case when p_state='accepted' then p_provider else null end,changed_at=now() where attempt_id=p_attempt and state='dispatching';return found;
end $f$;
create function public.ly_n6_delivery_authorize(p_attempt uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select exists(select 1 from public.ly_n6_delivery d join public.ly_n6_notification n on n.event_id=d.event_id and n.account_id=d.account_id join public.ly_n6_event e on e.id=d.event_id left join public.ly_n6_notification_preference p on p.account_id=d.account_id where d.attempt_id=p_attempt and d.state='dispatching' and n.archived_at is null and n.read_at is null and coalesce(p.push_enabled,true) and public.ly_n6_recipient(d.account_id,e,n.scope))
$f$;
-- Maintenance expenses use the existing authoritative financial ledger rather than a second accounting system.
create table public.ly_n6_maintenance_expense(request_id uuid not null references public.ly_n5_maintenance_request(id),expense_id uuid primary key references public.ly_property_charge(id),actor uuid not null references public.ly_auth_accounts(id),created_at timestamptz not null default now());
create function public.ly_n6_maintenance_expense_link(p_actor uuid,p_org uuid,p_device uuid,p_request uuid,p_expense uuid) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare q record;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_bill_active(p_org) then return false;end if;
 select m.id,u.site_id,c.amount into q from public.ly_n5_maintenance_request m join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id join public.ly_property_charge c on c.unit_id=u.id and c.org_id=u.org_id and c.kind='expense' where m.id=p_request and m.org_id=p_org and c.id=p_expense;
 if not found or not exists(select 1 from public.ly_auth_accounts a where a.id=p_actor and (a.role_code='owner' or a.role_code='manager' and public.ly_arch_manager_access(p_actor,p_org,q.site_id,'expense',true,q.amount))) then return false;end if;
 insert into public.ly_n6_maintenance_expense values(p_request,p_expense,p_actor,now()) on conflict do nothing;
 return exists(select 1 from public.ly_n6_maintenance_expense where request_id=p_request and expense_id=p_expense);
end $f$;
-- Real integration boundary, transport not fabricated. Only voluntary mission state changes create outbox rows.
create table public.ly_n6_mission_outbox(id uuid primary key default gen_random_uuid(),mission_id uuid not null references public.ly_n5_mission(id),kind text not null check(kind in ('invite','publish','withdraw')),state text not null default 'queued' check(state in ('queued','dispatching','acknowledged','failed','unknown')),remote_ref text,created_at timestamptz not null default now());
create function public.ly_n6_mission_event() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 if current_setting('loyable.business_restore',true)='on' then return new;end if;
 if old.state=new.state then return new;end if;
 if new.state='pending_transmission' and old.state='draft' then insert into public.ly_n6_mission_outbox(mission_id,kind) values(new.id,case when new.mode='direct' then 'invite' else 'publish' end);
 elsif new.state='withdrawn' and old.state in ('pending_transmission','acknowledged','accepted') then insert into public.ly_n6_mission_outbox(mission_id,kind) values(new.id,'withdraw');end if;return new;
end $f$;
create trigger ly_n6_mission_outbox_trigger after update on public.ly_n5_mission for each row execute function public.ly_n6_mission_event();
create function public.ly_n6_mission_claim() returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare x record;
begin
 select o.id,o.kind,m.id as mission_id,m.org_id,m.category,m.city,m.neighborhood,m.description,m.provider_id into x from public.ly_n6_mission_outbox o join public.ly_n5_mission m on m.id=o.mission_id where o.state='queued' and ((o.kind='withdraw' and m.state='withdrawn') or (o.kind<>'withdraw' and m.state='pending_transmission' and public.ly_bill_active(m.org_id))) order by o.created_at,o.id limit 1 for update of o skip locked;
 if not found then return null;end if;update public.ly_n6_mission_outbox set state='dispatching' where id=x.id;
 return to_jsonb(x)-'org_id'||jsonb_build_object('app','loyable');
end $f$;
create function public.ly_n6_mission_ack(p_id uuid,p_outcome text,p_remote_ref text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare x public.ly_n6_mission_outbox;m public.ly_n5_mission;
begin
 if p_outcome not in ('acknowledged','failed','unknown') or p_outcome is null or (p_outcome='acknowledged' and (p_remote_ref is null or length(p_remote_ref) not between 1 and 250)) then return false;end if;
 select * into x from public.ly_n6_mission_outbox where id=p_id and state='dispatching' for update;if not found then return false;end if;
 update public.ly_n6_mission_outbox set state=p_outcome,remote_ref=case when p_outcome='acknowledged' then p_remote_ref end where id=p_id;
 if p_outcome='acknowledged' and x.kind<>'withdraw' then update public.ly_n5_mission set state='acknowledged',acknowledged_at=now() where id=x.mission_id and state='pending_transmission' returning * into m;
 if found then perform public.ly_n6_emit(p_id,m.org_id,'mission.remote_status',m.id,null,null,null,null,array['owner']);end if;end if;return true;
end $f$;
do $f$ declare t text;f record;begin
 foreach t in array array['ly_n6_maintenance_expense','ly_n6_mission_outbox'] loop
 execute format('alter table public.%I enable row level security',t);execute format('alter table public.%I force row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure as sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,6)='ly_n6_' loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $f$;

-- Support calls: consent and state are authoritative; no media connection is claimed before transport confirmation.
create table public.ly_n6_support_call(
 id uuid primary key,ticket_id uuid not null references public.ly_n6_ticket(id),requester uuid not null references public.ly_auth_accounts(id),
 agent uuid not null references public.ly_auth_accounts(id),state text not null default 'requested' check(state in ('requested','accepted','connected','declined','cancelled','ended','expired')),
 requested_at timestamptz not null default now(),accepted_at timestamptz,connected_at timestamptz,ended_at timestamptz
);
create unique index ly_n6_one_open_call on public.ly_n6_support_call(ticket_id) where state in ('requested','accepted','connected');
create table public.ly_n6_support_share(
 id uuid primary key,call_id uuid not null references public.ly_n6_support_call(id),requester uuid not null references public.ly_auth_accounts(id),
 started_at timestamptz not null default now(),stopped_at timestamptz
);
create unique index ly_n6_one_open_share on public.ly_n6_support_share(call_id) where stopped_at is null;
create function public.ly_n6_support_call_action(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare t public.ly_n6_ticket;c public.ly_n6_support_call;eid uuid;action text;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or jsonb_typeof(p) is distinct from 'object' then return null;end if;
 if p_op='n6_call_request' then
 select * into t from public.ly_n6_ticket where id=(p->>'ticket_id')::uuid and requester=p_actor and state not in ('resolved','closed') and assigned_to is not null for update;
 if not found or not public.ly_n6_operator(t.assigned_to) then return null;end if;
 update public.ly_n6_support_call set state='expired',ended_at=now() where ticket_id=t.id and state in ('requested','accepted') and requested_at<now()-interval '10 minutes';
 eid:=(p->>'event_id')::uuid;
 select * into c from public.ly_n6_support_call where id=eid and ticket_id=t.id and requester=p_actor;
 if found then return jsonb_build_object('id',c.id,'state',c.state);end if;
 insert into public.ly_n6_support_call(id,ticket_id,requester,agent) values(eid,t.id,p_actor,t.assigned_to);return jsonb_build_object('id',eid,'state','requested');
 end if;
 select * into c from public.ly_n6_support_call where id=(p->>'call_id')::uuid for update;if not found then return null;end if;
 select * into t from public.ly_n6_ticket where id=c.ticket_id;if not found then return null;end if;
 if p_actor<>c.requester and not (p_actor=c.agent and t.assigned_to=p_actor and public.ly_n6_operator(p_actor)) then return null;end if;
 if c.state in ('requested','accepted') and c.requested_at<now()-interval '10 minutes' then update public.ly_n6_support_call set state='expired',ended_at=now() where id=c.id;c.state:='expired';end if;
 if p_op='n6_call_get' then return jsonb_build_object('id',c.id,'state',c.state,'screen_share',exists(select 1 from public.ly_n6_support_share where call_id=c.id and stopped_at is null));end if;
 if p_op='n6_call_transition' then
 action:=p->>'action';
 if p_actor=c.agent and t.assigned_to=p_actor and public.ly_n6_operator(p_actor) and c.state='requested' and action in ('accept','decline') then
 update public.ly_n6_support_call set state=case action when 'accept' then 'accepted' else 'declined' end,accepted_at=case when action='accept' then now() end,ended_at=case when action='decline' then now() end where id=c.id returning * into c;
 elsif p_actor=c.requester and c.state in ('requested','accepted') and action='cancel' then update public.ly_n6_support_call set state='cancelled',ended_at=now() where id=c.id returning * into c;
 elsif c.state in ('accepted','connected') and action='end' then update public.ly_n6_support_call set state='ended',ended_at=now() where id=c.id returning * into c;update public.ly_n6_support_share set stopped_at=now() where call_id=c.id and stopped_at is null;
 else return null;end if;
 return jsonb_build_object('id',c.id,'state',c.state);
 elsif p_op='n6_share_start' then
 if p_actor<>c.requester or c.state<>'connected' or p->>'consent' is distinct from 'true' or t.state='closed' or t.assigned_to is distinct from c.agent or not public.ly_n6_operator(c.agent) then return null;end if;
 eid:=(p->>'event_id')::uuid;insert into public.ly_n6_support_share(id,call_id,requester) values(eid,c.id,p_actor) on conflict do nothing;
 if not exists(select 1 from public.ly_n6_support_share where id=eid and call_id=c.id and requester=p_actor and stopped_at is null) then return null;end if;return jsonb_build_object('id',eid,'active',true);
 elsif p_op='n6_share_stop' then update public.ly_n6_support_share set stopped_at=now() where call_id=c.id and stopped_at is null;return jsonb_build_object('active',false);
 end if;return null;
exception when data_exception or unique_violation or not_null_violation or foreign_key_violation then return null;
end $f$;
-- Service-only confirmation from the actual RTC transport, not from a client button.
create function public.ly_n6_call_connected(p_call uuid) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 update public.ly_n6_support_call c set state='connected',connected_at=now() from public.ly_n6_ticket t where c.id=p_call and c.state='accepted' and c.requested_at>=now()-interval '10 minutes' and t.id=c.ticket_id and t.assigned_to=c.agent and t.state not in ('closed','resolved') and public.ly_n6_operator(c.agent) and exists(select 1 from public.ly_auth_accounts where id=c.requester and active and not reset_pending);return found;
end $f$;
-- Explicit publication of listing photos: private uploads do not automatically become public.
alter table public.ly_n6_media add column published boolean not null default false;
create function public.ly_n6_photo_publish(p_actor uuid,p_org uuid,p_device uuid,p_photo uuid,p_listing uuid,p_publish boolean) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 if p_publish is null or not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_n6_attachment_access(p_actor,p_org,'listing_photo',p_listing,true) then return false;end if;
 update public.ly_n6_media set published=p_publish where id=p_photo and object_id=p_listing and kind='listing_photo' and org_id=p_org and not withdrawn;return found;
end $f$;
create or replace function public.ly_n6_public_photo(p_listing uuid,p_photo uuid default null) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $f$
 select case when p_photo is null then jsonb_build_object('rows',coalesce(jsonb_agg(jsonb_build_object('id',m.id,'mime',m.mime) order by m.created_at,m.id),'[]'::jsonb)) else (jsonb_agg(jsonb_build_object('id',m.id,'mime',m.mime,'content',encode(m.bytes,'base64')))->0) end
 from public.ly_n6_media m join public.ly_n5_listing l on l.id=m.object_id and l.org_id=m.org_id join public.ly_auth_orgs o on o.id=l.org_id and o.active
 where l.id=p_listing and m.kind='listing_photo' and m.published and not m.withdrawn and public.ly_n5_listing_visible(l.id) and (p_photo is null or m.id=p_photo)
$f$;
-- Historical tenant dossier: metadata only for own archived receipts, independent of active relationship.
create function public.ly_n6_tenant_archive(p_actor uuid,p_org uuid,p_device uuid,p_offset integer) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $f$
 select case when public.ly_n6_account(p_actor,p_org,p_device) and exists(select 1 from public.ly_auth_personal_tenants where account_id=p_actor and personal_org_id=p_org) then
 jsonb_build_object('rows',coalesce((select jsonb_agg(to_jsonb(q)) from (select x.lookup_id,x.issued_at,x.kind from (select lookup_id,issued_at,'receipt'::text kind from public.ly_property_receipt where tenant_id=p_actor union all select lookup_id,issued_at,'discharge' from public.ly_property_quittance where tenant_id=p_actor union all select lookup_id,issued_at,'deposit' from public.ly_property_deposit_receipt where tenant_id=p_actor) x order by x.issued_at desc,x.lookup_id limit 100 offset greatest(0,least(coalesce(p_offset,0),10000))) q),'[]'::jsonb)) else null end
$f$;
-- Support-reviewed export of external settlement records, not a proof of actual bank settlement.
create function public.ly_n6_publication_export(p_actor uuid,p_org uuid,p_device uuid,p_offset integer) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $f$
 select case when public.ly_n6_account(p_actor,p_org,p_device) and public.ly_n6_operator(p_actor) then jsonb_build_object('rows',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,external_landlord_ref,payment_reference,amount,approved_publications,declared_on,channel,created_at from public.ly_n5_assisted_settlement where org_id=p_org order by created_at desc,id limit 100 offset greatest(0,least(coalesce(p_offset,0),10000))) x),'[]'::jsonb)) else null end
$f$;
do $f$ declare t text;f record;begin
 foreach t in array array['ly_n6_support_call','ly_n6_support_share'] loop execute format('alter table public.%I enable row level security',t);execute format('alter table public.%I force row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure as sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,6)='ly_n6_' loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $f$;

create table public.ly_n6_push_device(device_id uuid primary key references public.ly_auth_devices(id),account_id uuid not null references public.ly_auth_accounts(id),token text not null unique check(length(token) between 20 and 4096),active boolean not null default true,updated_at timestamptz not null default now());
alter table public.ly_n6_push_device enable row level security;alter table public.ly_n6_push_device force row level security;revoke all on public.ly_n6_push_device from public,anon,authenticated;grant select,insert,update on public.ly_n6_push_device to service_role;
create function public.ly_n6_push_registration(p_actor uuid,p_org uuid,p_device uuid,p_token text,p_enable boolean) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or p_enable is null then return false;end if;
 if not p_enable then update public.ly_n6_push_device set active=false,updated_at=now() where device_id=p_device and account_id=p_actor;return true;end if;
 if p_token is null or length(p_token) not between 20 and 4096 or p_token ~ '[[:space:]]' then return false;end if;
 perform pg_advisory_xact_lock(hashtextextended(p_token,0));
 if exists(select 1 from public.ly_n6_push_device where token=p_token and device_id<>p_device and account_id<>p_actor and active) then return false;end if;
 update public.ly_n6_push_device set active=false,token='revoked-'||device_id::text,updated_at=now() where token=p_token and device_id<>p_device;
 insert into public.ly_n6_push_device(device_id,account_id,token) values(p_device,p_actor,p_token) on conflict(device_id) do update set token=excluded.token,active=true,updated_at=now() where ly_n6_push_device.account_id=p_actor;return found;
end $f$;
create function public.ly_n6_push_targets(p_attempt uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $f$
 select coalesce(jsonb_agg(jsonb_build_object('device_id',x.device_id,'token',x.token)),'[]'::jsonb) from public.ly_n6_delivery d join public.ly_n6_push_device x on x.account_id=d.account_id and x.active join public.ly_auth_devices a on a.id=x.device_id and a.account_id=x.account_id and not a.revoked where d.attempt_id=p_attempt and d.state='dispatching' and public.ly_n6_delivery_authorize(p_attempt)
$f$;
create function public.ly_n6_push_invalid(p_device uuid,p_token text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin update public.ly_n6_push_device set active=false,updated_at=now() where device_id=p_device and token=p_token;return found;end $f$;
revoke all on function public.ly_n6_push_registration(uuid,uuid,uuid,text,boolean),public.ly_n6_push_targets(uuid),public.ly_n6_push_invalid(uuid,text) from public,anon,authenticated;
grant execute on function public.ly_n6_push_registration(uuid,uuid,uuid,text,boolean),public.ly_n6_push_targets(uuid),public.ly_n6_push_invalid(uuid,text) to service_role;

-- Inventory of the owner's own gateways and support calls, without exposing stored credentials.
create function public.ly_n6_lists(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare result jsonb;role text;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or jsonb_typeof(p) is distinct from 'object' then return null;end if;
 select role_code into role from public.ly_auth_accounts where id=p_actor;
 if p_op='n6_gateway_list' and role='owner' then
 select coalesce(jsonb_agg(jsonb_build_object('id',id,'site_id',site_id,'label',label,'active',active,'last_seen_at',last_seen_at) order by created_at),'[]'::jsonb) into result from public.ly_n6_gateway where org_id=p_org;
 elsif p_op='n6_camera_pending' and role='owner' then
 select coalesce(jsonb_agg(jsonb_build_object('id',l.id,'site_id',l.site_id,'camera_id',l.camera_id,'state',l.state) order by l.created_at),'[]'::jsonb) into result from public.ly_n5_camera_link l where l.org_id=p_org and l.state<>'revoked' and not exists(select 1 from public.ly_n6_camera c where c.link_id=l.id);
 elsif p_op='n6_call_list' then
 select coalesce(jsonb_agg(to_jsonb(x)),'[]'::jsonb) into result from (select c.id,c.state,c.requested_at,c.ticket_id from public.ly_n6_support_call c join public.ly_n6_ticket t on t.id=c.ticket_id where c.ticket_id=(p->>'ticket_id')::uuid and (c.requester=p_actor or c.agent=p_actor and t.assigned_to=p_actor and public.ly_n6_operator(p_actor)) and (c.state='connected' or c.state in ('requested','accepted') and c.requested_at>=now()-interval '10 minutes') order by c.requested_at desc limit 1)x;
 elsif p_op='n6_camera_events' then
 if not public.ly_n6_video_access(p_actor,(p->>'link_id')::uuid) then return null;end if;
 select coalesce(jsonb_agg(to_jsonb(x)),'[]'::jsonb) into result from (select id,kind,occurred_at from public.ly_n6_camera_event where link_id=(p->>'link_id')::uuid order by occurred_at desc limit 100)x;
 else return null;end if;return jsonb_build_object('rows',result);
exception when data_exception then return null;
end $f$;
revoke all on function public.ly_n6_lists(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;grant execute on function public.ly_n6_lists(uuid,uuid,uuid,text,jsonb) to service_role;

-- Scoped relay credentials, recordings and WebRTC signalling. No donor tables or public buckets.
create function public.ly_n6_publish_authorize(p_gateway uuid,p_secret text,p_link uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select exists(select 1 from public.ly_n6_gateway g join public.ly_n6_camera c on c.gateway_id=g.id join public.ly_n5_camera_link l on l.id=c.link_id and l.org_id=g.org_id and l.site_id=g.site_id join public.ly_auth_sites s on s.id=g.site_id and s.org_id=g.org_id and s.active where g.id=p_gateway and g.active and g.secret_hash=sha256(convert_to(p_secret,'UTF8')) and c.link_id=p_link and c.privacy_approved and l.state<>'revoked' and public.ly_bill_active(g.org_id) and g.last_seen_at>=now()-interval '2 minutes')
$f$;

create function public.ly_n6_recording_upload_authorize(p_gateway uuid,p_secret text,p_recording uuid,p_sha text) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select exists(select 1 from public.ly_n6_recording r where r.id=p_recording and r.sha256=p_sha and public.ly_n6_publish_authorize(p_gateway,p_secret,r.link_id))
$f$;
create function public.ly_n6_recording_stored(p_gateway uuid,p_secret text,p_recording uuid,p_sha text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 if not public.ly_n6_recording_upload_authorize(p_gateway,p_secret,p_recording,p_sha) then return false;end if;
 update public.ly_n6_recording set stored_at=coalesce(stored_at,now()) where id=p_recording and sha256=p_sha;return found;
end $f$;
create function public.ly_n6_replay_authorize(p_token text,p_recording uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select exists(select 1 from public.ly_n6_recording r where r.id=p_recording and r.stored_at is not null and public.ly_n6_media_authorize(p_token,r.link_id,'replay'))
$f$;
create function public.ly_n6_replay_available(p_actor uuid,p_org uuid,p_device uuid,p_link uuid,p_recording uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select public.ly_n6_account(p_actor,p_org,p_device) and public.ly_n6_video_access(p_actor,p_link) and exists(select 1 from public.ly_n6_recording r where r.id=p_recording and r.link_id=p_link and r.stored_at is not null)
$f$;
-- Signalling messages are private to the two participants and expire with the call.
create table public.ly_n6_rtc_signal(id bigint generated always as identity primary key,call_id uuid not null references public.ly_n6_support_call(id),sender uuid not null references public.ly_auth_accounts(id),kind text not null check(kind in ('ready','offer','answer','candidate','share_started','share_stopped')),payload jsonb not null,created_at timestamptz not null default now());
create index ly_n6_rtc_signal_call_idx on public.ly_n6_rtc_signal(call_id,id);
create table public.ly_n6_rtc_presence(call_id uuid not null references public.ly_n6_support_call(id),account_id uuid not null references public.ly_auth_accounts(id),last_seen timestamptz not null default now(),connected boolean not null default false,primary key(call_id,account_id));
create function public.ly_n6_rtc(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare c public.ly_n6_support_call;t public.ly_n6_ticket;k text;other uuid;result jsonb;cursor_id bigint;connected_now boolean;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or jsonb_typeof(p) is distinct from 'object' then return null;end if;
 select * into c from public.ly_n6_support_call where id=(p->>'call_id')::uuid for update;if not found or c.state not in ('accepted','connected') then return null;end if;
 select * into t from public.ly_n6_ticket where id=c.ticket_id and assigned_to=c.agent and state not in ('closed','resolved');if not found or not public.ly_n6_operator(c.agent) or not exists(select 1 from public.ly_auth_accounts where id=c.requester and active and not reset_pending) or p_actor not in (c.requester,c.agent) then return null;end if;
 if c.state='accepted' and c.requested_at<now()-interval '10 minutes' then return null;end if;
 other:=case when p_actor=c.agent then c.requester else c.agent end;
 if p_op='n6_rtc_signal' then
 k:=p->>'kind';if k is null or k not in ('ready','offer','answer','candidate','share_started','share_stopped') or length(coalesce(p->'payload','{}'::jsonb)::text)>60000 then return null;end if;
 if (k='offer' and p_actor<>c.agent) or (k='answer' and p_actor<>c.requester) or (k in ('share_started','share_stopped') and p_actor<>c.requester) then return null;end if;
 if k in ('offer','answer') and (jsonb_typeof(p->'payload'->'sdp') is distinct from 'string' or length(p->'payload'->>'sdp') not between 1 and 55000) then return null;end if;
 if k='candidate' and (jsonb_typeof(p->'payload'->'candidate') is distinct from 'object' or length((p->'payload'->'candidate')::text)>10000) then return null;end if;
 if k='share_started' and not exists(select 1 from public.ly_n6_support_share where call_id=c.id and requester=p_actor and stopped_at is null) then return null;end if;
 if (select count(*) from public.ly_n6_rtc_signal where call_id=c.id and sender=p_actor and created_at>=now()-interval '1 minute')>=300 then return null;end if;
 insert into public.ly_n6_rtc_signal(call_id,sender,kind,payload) values(c.id,p_actor,k,coalesce(p->'payload','{}'::jsonb));return jsonb_build_object('accepted',true);
 elsif p_op='n6_rtc_poll' then
 cursor_id:=greatest(0,coalesce((p->>'after')::bigint,0));
 select coalesce(jsonb_agg(to_jsonb(x) order by x.id),'[]'::jsonb) into result from (select id,kind,payload from public.ly_n6_rtc_signal where call_id=c.id and sender=other and id>cursor_id and created_at>=now()-interval '15 minutes' order by id limit 100)x;
 return jsonb_build_object('rows',result,'state',c.state,'screen_share',exists(select 1 from public.ly_n6_support_share where call_id=c.id and stopped_at is null));
 elsif p_op='n6_rtc_presence' then
 connected_now:=coalesce((p->>'connected')::boolean,false);
 insert into public.ly_n6_rtc_presence(call_id,account_id,connected) values(c.id,p_actor,connected_now) on conflict(call_id,account_id) do update set last_seen=now(),connected=excluded.connected;
 -- Both authenticated endpoints must report their own RTC connection. This is peer confirmation, not independent network attestation.
 if c.state='accepted' and (select count(*) from public.ly_n6_rtc_presence where call_id=c.id and connected and last_seen>=now()-interval '45 seconds')=2 then update public.ly_n6_support_call set state='connected',connected_at=now() where id=c.id;c.state:='connected';end if;
 return jsonb_build_object('state',c.state);
 elsif p_op='n6_rtc_ice' then return jsonb_build_object('allowed',true);
 end if;return null;
exception when data_exception or check_violation or not_null_violation then return null;
end $f$;
create function public.ly_n6_rtc_cleanup() returns integer language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare n integer;
begin
 update public.ly_n6_support_call c set state='expired',ended_at=now() where c.state in ('accepted','connected') and (c.state='accepted' and c.requested_at<now()-interval '10 minutes' or c.state='connected' and (select count(*) from public.ly_n6_rtc_presence p where p.call_id=c.id and p.last_seen>=now()-interval '90 seconds')<2);
 get diagnostics n=row_count;
 update public.ly_n6_support_share s set stopped_at=now() from public.ly_n6_support_call c where c.id=s.call_id and c.state not in ('accepted','connected') and s.stopped_at is null;
 delete from public.ly_n6_rtc_signal where created_at<now()-interval '15 minutes';
 return n;
end $f$;
do $f$ declare t text;f record;begin
 foreach t in array array['ly_n6_rtc_signal','ly_n6_rtc_presence'] loop execute format('alter table public.%I enable row level security',t);execute format('alter table public.%I force row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure as sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,6)='ly_n6_' loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $f$;
grant usage,select on sequence public.ly_n6_rtc_signal_id_seq to service_role;

-- Additional authoritative domain events, covering the remaining local sources.
create function public.ly_n6_additional_event() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare j jsonb:=to_jsonb(new);oldj jsonb;org uuid;obj uuid;lease uuid;site uuid;membership uuid;subject uuid;kind text;cap text;scopes text[];mission uuid;
begin
 if current_setting('loyable.business_restore',true)='on' then return new;end if;
 if TG_OP='UPDATE' then oldj:=to_jsonb(old);if oldj=j then return new;end if;end if;
 org:=nullif(j->>'org_id','')::uuid;obj:=nullif(j->>'id','')::uuid;
 case TG_TABLE_NAME
 when 'ly_property_mail_attempt' then
 if j->>'phase' not in ('retry','unknown') or TG_OP='UPDATE' and j->>'phase'=oldj->>'phase' and j->>'attempts'=oldj->>'attempts' then return new;end if;
 obj:=(j->>'job_id')::uuid;select m.org_id,d.lease_id into org,lease from public.ly_property_mail_job m join public.ly_property_due d on d.id=m.due_id where m.id=obj;
 kind:='mail.failed';cap:='reminder';scopes:=array['owner','manager'];
 when 'ly_property_lease_renewal' then obj:=(j->>'next_id')::uuid;lease:=obj;select org_id into org from public.ly_property_lease where id=lease;kind:='lease.changed';cap:='lease';scopes:=array['owner','manager','tenant'];
 when 'ly_property_lease_close' then lease:=(j->>'lease_id')::uuid;obj:=lease;select org_id into org from public.ly_property_lease where id=lease;kind:='lease.changed';cap:='lease';scopes:=array['owner','manager','tenant'];
 when 'ly_property_lease_notice' then lease:=(j->>'lease_id')::uuid;kind:='lease.changed';cap:='lease';scopes:=array['owner','manager','tenant'];
 when 'ly_property_advance_refund' then select a.lease_id into lease from public.ly_property_advance a where a.id=(j->>'advance_id')::uuid and a.org_id=org;kind:='advance.changed';cap:='payment';scopes:=array['owner','manager','tenant'];
 when 'ly_property_advance_allocation' then obj:=(j->>'payment_id')::uuid;select a.org_id,a.lease_id into org,lease from public.ly_property_advance a where a.id=(j->>'advance_id')::uuid;kind:='advance.changed';cap:='payment';scopes:=array['owner','manager','tenant'];
 when 'ly_n5_quote' then if TG_OP='UPDATE' and oldj->>'state'=j->>'state' then return new;end if;mission:=(j->>'mission_id')::uuid;kind:='maintenance.quote_review';cap:='supervision';scopes:=array['owner','manager'];
 when 'ly_n5_mission' then if TG_OP='UPDATE' and oldj->>'state'=j->>'state' or j->>'state' not in ('accepted','refused','completed') then return new;end if;mission:=obj;kind:='mission.remote_status';cap:='supervision';scopes:=array['owner','manager'];
 when 'ly_n5_message' then
 if nullif(j->>'actor','') is not null or j->>'state' not in ('server_received','delivered','read') then return new;end if;
 select c.mission_id into mission from public.ly_n5_conversation c where c.id=(j->>'conversation_id')::uuid and c.active;kind:='message.received';cap:='supervision';scopes:=array['owner','manager'];
 when 'ly_auth_audit' then subject:=(j->>'target_id')::uuid;select org_id into org from public.ly_auth_accounts where id=subject;kind:='account.security';scopes:=array['owner','self'];
 when 'ly_manager_grant' then subject:=(j->>'account_id')::uuid;obj:=subject;kind:='account.security';scopes:=array['owner','self'];site:=(j->>'site_id')::uuid;
 when 'ly_n5_camera_grant' then
 if TG_OP='UPDATE' and oldj->>'active'=j->>'active' then return new;end if;obj:=(j->>'link_id')::uuid;subject:=(j->>'account_id')::uuid;select org_id,site_id into org,site from public.ly_n5_camera_link where id=obj;kind:='camera.access';scopes:=array['owner','self'];
 when 'ly_n5_listing' then
 if j->>'partner'='true' or (TG_OP='UPDATE' and oldj->>'state'=j->>'state') then return new;end if;subject:=(j->>'actor')::uuid;kind:='publication.review';scopes:=array['self'];
 else return new;end case;
 if mission is not null then select m.org_id,r.lease_id into org,lease from public.ly_n5_mission m join public.ly_n5_maintenance_request r on r.id=m.request_id and r.org_id=m.org_id where m.id=mission;end if;
 if lease is not null then select l.membership_id,u.site_id into membership,site from public.ly_property_lease l join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where l.id=lease and l.org_id=org;end if;
 if obj is not null and org is not null and kind is not null then perform public.ly_n6_emit(gen_random_uuid(),org,kind,obj,site,subject,membership,cap,scopes);end if;return new;
end $f$;
do $f$ declare t text;begin
 foreach t in array array['ly_property_lease_renewal','ly_property_lease_close','ly_property_lease_notice','ly_property_advance_refund','ly_property_advance_allocation','ly_auth_audit','ly_n5_message'] loop execute format('create trigger ly_n6_additional_notify after insert on public.%I for each row execute function public.ly_n6_additional_event()',t);end loop;
 foreach t in array array['ly_property_mail_attempt','ly_n5_quote','ly_n5_mission','ly_manager_grant','ly_n5_camera_grant','ly_n5_listing'] loop execute format('create trigger ly_n6_additional_notify after insert or update on public.%I for each row execute function public.ly_n6_additional_event()',t);end loop;
end $f$;
create function public.ly_n6_schedule_lease() returns integer language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare x record;event_id uuid;n integer:=0;
begin
 for x in select r.id,r.org_id,r.lease_id,r.remind_on,l.membership_id,u.site_id from public.ly_property_renewal_reminder r join public.ly_property_lease l on l.id=r.lease_id and l.org_id=r.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where r.remind_on<=(now() at time zone 'Africa/Douala')::date and l.ends_on>=(now() at time zone 'Africa/Douala')::date and not exists(select 1 from public.ly_property_lease_close z where z.lease_id=l.id) and not exists(select 1 from public.ly_property_lease_renewal z where z.previous_id=l.id)
 loop event_id:=md5('ly-lease:'||x.id::text)::uuid;if not exists(select 1 from public.ly_n6_event where id=event_id) then perform public.ly_n6_emit(event_id,x.org_id,'lease.expiring',x.lease_id,x.site_id,null,x.membership_id,'lease',array['owner','manager','tenant']);n:=n+1;end if;end loop;return n;
end $f$;
-- Signed external integration queue. A local ticket/mission is never marked remotely accepted without an acknowledged transport.
create table public.ly_n6_external_outbox(
 id uuid primary key default gen_random_uuid(),destination text not null check(destination in ('naxa_support','naxa_services')),kind text not null check(kind in ('ticket','ticket_reply','ticket_state','provider_message','quote_decision','provider_message_read')),object_id uuid not null,event_id uuid not null,payload jsonb not null,
 state text not null default 'queued' check(state in ('queued','dispatching','acknowledged','failed','unknown')),remote_ref text,created_at timestamptz not null default clock_timestamp(),changed_at timestamptz not null default now(),unique(destination,kind,event_id)
);
create function public.ly_n6_external_event() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 if current_setting('loyable.business_restore',true)='on' then return new;end if;
 if TG_TABLE_NAME='ly_n6_ticket' then
 if TG_OP='INSERT' then insert into public.ly_n6_external_outbox(destination,kind,object_id,event_id,payload) values('naxa_support','ticket',new.id,new.id,jsonb_build_object('app','loyable','ticket_id',new.id,'requester_id',new.requester,'org_id',new.org_id,'category',new.category,'subject',new.subject)) on conflict do nothing;
 elsif old.state<>new.state and new.state='closed' then insert into public.ly_n6_external_outbox(destination,kind,object_id,event_id,payload) values('naxa_support','ticket_state',new.id,gen_random_uuid(),jsonb_build_object('app','loyable','ticket_id',new.id,'state',new.state));end if;
 elsif TG_TABLE_NAME='ly_n6_ticket_message' then
 if not new.internal and exists(select 1 from public.ly_n6_ticket where id=new.ticket_id and requester=new.actor) then insert into public.ly_n6_external_outbox(destination,kind,object_id,event_id,payload) values('naxa_support','ticket_reply',new.ticket_id,new.id,jsonb_build_object('app','loyable','ticket_id',new.ticket_id,'message_id',new.id,'body',new.body)) on conflict do nothing;end if;
 elsif TG_TABLE_NAME='ly_n5_message_read' then
 insert into public.ly_n6_external_outbox(destination,kind,object_id,event_id,payload)
 select 'naxa_services','provider_message_read',c.id,msg.id,jsonb_build_object('app','loyable','conversation_id',c.id,'mission_id',m.id,'provider_id',m.provider_id,'message_id',msg.id)
 from public.ly_n5_conversation c join public.ly_n5_mission m on m.id=c.mission_id and m.provider_id=c.provider_id join public.ly_n5_message msg on msg.conversation_id=c.id and msg.actor is null
 where c.id=new.conversation_id and c.active and m.state='accepted' and msg.created_at<=new.read_at on conflict do nothing;
 elsif TG_TABLE_NAME='ly_n5_message' then
 if new.actor is not null and new.state='pending_transmission' then insert into public.ly_n6_external_outbox(destination,kind,object_id,event_id,payload) values('naxa_services','provider_message',new.conversation_id,new.id,jsonb_build_object('app','loyable','conversation_id',new.conversation_id,'mission_id',(select mission_id from public.ly_n5_conversation where id=new.conversation_id),'provider_id',(select provider_id from public.ly_n5_conversation where id=new.conversation_id),'message_id',new.id,'body',new.body)) on conflict do nothing;end if;
 end if;return new;
end $f$;
create trigger ly_n6_ticket_sync after insert or update on public.ly_n6_ticket for each row execute function public.ly_n6_external_event();
create trigger ly_n6_ticket_message_sync after insert on public.ly_n6_ticket_message for each row execute function public.ly_n6_external_event();
create trigger ly_n6_provider_message_sync after insert on public.ly_n5_message for each row execute function public.ly_n6_external_event();
create trigger ly_n6_provider_read_sync after insert or update on public.ly_n5_message_read for each row execute function public.ly_n6_external_event();
create function public.ly_n6_external_claim(p_destination text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare x public.ly_n6_external_outbox;
begin
 update public.ly_n6_external_outbox set state='unknown',changed_at=now() where destination=p_destination and state='dispatching' and changed_at<now()-interval '10 minutes';
 select * into x from public.ly_n6_external_outbox o where o.destination=p_destination and o.state='queued' and (o.kind not in ('provider_message','provider_message_read') or exists(select 1 from public.ly_n5_conversation c join public.ly_n5_mission m on m.id=c.mission_id and m.provider_id=c.provider_id where c.id=o.object_id and c.active and m.state='accepted' and public.ly_bill_active(m.org_id))) and (o.kind<>'quote_decision' or exists(select 1 from public.ly_n5_mission m where m.id=o.object_id and m.state='accepted' and public.ly_bill_active(m.org_id))) and not exists(select 1 from public.ly_n6_external_outbox q where q.destination=o.destination and q.object_id=o.object_id and (q.created_at,q.id)<(o.created_at,o.id) and q.state in ('queued','dispatching','unknown')) order by o.created_at,o.id limit 1 for update skip locked;
 if not found then return null;end if;update public.ly_n6_external_outbox set state='dispatching',changed_at=now() where id=x.id;return jsonb_build_object('id',x.id,'kind',x.kind,'payload',x.payload);
end $f$;
create function public.ly_n6_external_finish(p_id uuid,p_state text,p_ref text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare x public.ly_n6_external_outbox;
begin
 if p_state not in ('acknowledged','failed','unknown') or p_state is null or p_state='acknowledged' and (p_ref is null or length(p_ref) not between 1 and 250) then return false;end if;
 update public.ly_n6_external_outbox set state=p_state,remote_ref=case when p_state='acknowledged' then p_ref end,changed_at=now() where id=p_id and state='dispatching' returning * into x;if not found then return false;end if;
 if p_state='acknowledged' and x.kind='ticket' then update public.ly_n6_ticket set central_ref=p_ref,central_state='open' where id=x.object_id and central_ref is null;end if;
 if p_state='acknowledged' and x.kind='provider_message' then update public.ly_n5_message set state='server_received' where id=x.event_id and conversation_id=x.object_id and state='pending_transmission';end if;return true;
end $f$;
alter table public.ly_n6_external_outbox enable row level security;alter table public.ly_n6_external_outbox force row level security;revoke all on public.ly_n6_external_outbox from public,anon,authenticated;grant select,insert,update on public.ly_n6_external_outbox to service_role;
do $f$ declare f record;begin for f in select p.oid::regprocedure as sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,6)='ly_n6_' loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $f$;

-- Explicit remote receipts, never a client assertion. Existing local data stays private.
create table public.ly_n6_remote_event(id uuid primary key,source text not null check(source in ('naxa_support','naxa_services')),payload jsonb not null,received_at timestamptz not null default now());
create function public.ly_n6_quote_total(p jsonb) returns bigint language plpgsql immutable security invoker set search_path=pg_catalog,public as $f$
declare x jsonb; qty bigint; price bigint; total numeric:=0;
begin
 if jsonb_typeof(p->'lines') is distinct from 'array' or jsonb_array_length(p->'lines') not between 1 and 100 or coalesce(length(trim(p->>'diagnosis')),0) not between 3 and 2000 or coalesce(length(trim(p->>'scope')),0) not between 3 and 2000 or coalesce(length(trim(p->>'duration')),0) not between 1 and 160 or coalesce(length(p->>'warranty'),0)>500 then return null;end if;
 for x in select value from jsonb_array_elements(p->'lines') loop
  if jsonb_typeof(x) is distinct from 'object' or coalesce(x->>'category','') not in ('labor','parts','consumables','travel') or coalesce(length(trim(x->>'label')),0) not between 1 and 160 or jsonb_typeof(x->'quantity') is distinct from 'number' or jsonb_typeof(x->'unit_price') is distinct from 'number' or coalesce(x->>'quantity','') !~ '^[0-9]{1,6}$' or coalesce(x->>'unit_price','') !~ '^[0-9]{1,10}$' then return null;end if;
  qty:=(x->>'quantity')::bigint;price:=(x->>'unit_price')::bigint;
  if qty<1 or price<0 or price>1000000000 then return null;end if;
  total:=total+qty::numeric*price;if total>1000000000 then return null;end if;
 end loop;
 if total<1 then return null;end if;return total::bigint;
exception when data_exception then return null;
end $f$;
create function public.ly_n6_remote_receive(p_source text,p_event uuid,p jsonb) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare t public.ly_n6_ticket;m public.ly_n5_mission;c public.ly_n5_conversation;k text;remote text;provider uuid;next_state text;v integer;parent uuid;last_quote public.ly_n5_quote;total bigint;
begin
 if p_source not in ('naxa_support','naxa_services') or jsonb_typeof(p) is distinct from 'object' or p->>'app' is distinct from 'loyable' then return false;end if;
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,0));
 if exists(select 1 from public.ly_n6_remote_event where id=p_event) then return exists(select 1 from public.ly_n6_remote_event where id=p_event and source=p_source and payload=p);end if;
 k:=p->>'kind';remote:=p->>'remote_ref';if remote is null or length(remote) not between 1 and 250 then return false;end if;
 if p_source='naxa_support' then
 select * into t from public.ly_n6_ticket where id=(p->>'ticket_id')::uuid and central_ref=remote for update;if not found then return false;end if;
 if k='support_reply' then
 if p->>'internal' is distinct from 'false' or t.state='closed' or p->>'body' is null or length(trim(p->>'body')) not between 1 and 2000 then return false;end if;
 insert into public.ly_n6_central_message(id,ticket_id,body) values(p_event,t.id,trim(p->>'body'));
 update public.ly_n6_ticket set central_state='waiting_customer',updated_at=now() where id=t.id;
 perform public.ly_n6_emit(p_event,t.org_id,'support.reply',t.id,null,null,null,null,array['ticket_owner']);
 elsif k='support_state' then
 next_state:=p->>'state';if next_state not in ('open','assigned','waiting_customer','resolved','closed') or next_state is null then return false;end if;
 if t.central_state='closed' and next_state<>'closed' then return false;end if;
 update public.ly_n6_ticket set central_state=next_state,updated_at=now() where id=t.id;
 perform public.ly_n6_emit(p_event,t.org_id,'support.status',t.id,null,null,null,null,array['ticket_owner']);
 else return false;end if;
 else
 select x.* into m from public.ly_n5_mission x where x.id=(p->>'mission_id')::uuid and exists(select 1 from public.ly_n6_mission_outbox o where o.mission_id=x.id and o.state='acknowledged' and o.remote_ref=remote and o.kind in ('invite','publish')) for update;
 if not found or m.state in ('withdrawn','refused','completed') or not public.ly_bill_active(m.org_id) then return false;end if;
 provider:=nullif(p->>'provider_id','')::uuid;
 if provider is null or not exists(select 1 from public.ly_n5_provider v where v.id=provider and v.active and v.category=m.category and lower(v.city)=lower(m.city)) or m.provider_id is not null and m.provider_id<>provider then return false;end if;
 if k='mission_state' then
 next_state:=p->>'state';
 if not ((m.state='acknowledged' and next_state in ('accepted','refused')) or (m.state='accepted' and next_state='completed')) then return false;end if;
 if next_state='completed' and not exists(select 1 from public.ly_n5_quote q join public.ly_n6_external_outbox o on o.object_id=m.id and o.kind='quote_decision' and o.state='acknowledged' and o.payload->>'quote_id'=q.id::text and o.payload->>'decision'='approved' where q.mission_id=m.id and q.version=(select max(version) from public.ly_n5_quote where mission_id=m.id) and q.state='approved') then return false;end if;
 update public.ly_n5_mission set state=next_state,provider_id=provider where id=m.id;
 if next_state='accepted' then insert into public.ly_n5_conversation(id,mission_id,provider_id,active,authorized_at) select md5('loyable:conversation:'||m.id::text||':'||provider::text)::uuid,m.id,provider,true,now() where not exists(select 1 from public.ly_n5_conversation where mission_id=m.id and provider_id=provider);end if;
 if next_state='completed' then update public.ly_n5_conversation set active=false where mission_id=m.id;update public.ly_n5_maintenance_request set state='work_completed' where id=m.request_id and org_id=m.org_id and state not in ('closed','awaiting_landlord_reactivation') and not exists(select 1 from public.ly_n5_mission other where other.request_id=m.request_id and other.id<>m.id and other.state not in ('draft','withdrawn','refused','completed'));end if;
 elsif k='provider_quote' then
 -- New external quotes must be itemized. Legacy local fixtures remain readable, never upgraded by inference.
 if m.state<>'accepted' or coalesce(p->>'version','') !~ '^[0-9]{1,6}$' or (p->>'valid_until')::timestamptz<=now() then return false;end if;
 v:=(p->>'version')::integer;parent:=nullif(p->>'parent_id','')::uuid;total:=public.ly_n6_quote_total(p->'detail');
 if total is null or total is distinct from (p->>'amount')::bigint then return false;end if;
 select * into last_quote from public.ly_n5_quote where mission_id=m.id and version is not null order by version desc limit 1 for update;
 if not found then if v<>1 or parent is not null then return false;end if;
 else
  if v<>last_quote.version+1 or parent is distinct from last_quote.id or last_quote.state not in ('approved','revision_requested','declined') then return false;end if;
 end if;
 insert into public.ly_n5_quote(id,mission_id,amount,state,valid_until,received_at,version,parent_id,detail) values(p_event,m.id,total,'submitted',(p->>'valid_until')::timestamptz,now(),v,parent,p->'detail');
 elsif k='provider_message' then
 if m.state<>'accepted' or length(trim(p->>'body')) not between 1 and 2000 then return false;end if;
 select * into c from public.ly_n5_conversation where mission_id=m.id and provider_id=provider and active and id=(p->>'conversation_id')::uuid;if not found then return false;end if;
 insert into public.ly_n5_message(id,conversation_id,actor,body,state) values(p_event,c.id,null,trim(p->>'body'),'server_received');
 elsif k='message_delivery' then
 if m.state<>'accepted' or p->>'state' not in ('delivered','read') then return false;end if;
 update public.ly_n5_message msg set state=p->>'state' from public.ly_n5_conversation conv where msg.id=(p->>'message_id')::uuid and msg.actor is not null and msg.conversation_id=conv.id and conv.mission_id=m.id and conv.provider_id=provider and conv.active and (msg.state='server_received' or msg.state='delivered' and p->>'state'='read');if not found then return false;end if;
 else return false;end if;
 end if;
 insert into public.ly_n6_remote_event(id,source,payload) values(p_event,p_source,p);return true;
exception when data_exception or check_violation or not_null_violation or unique_violation or foreign_key_violation then return false;
end $f$;
alter table public.ly_n6_remote_event enable row level security;alter table public.ly_n6_remote_event force row level security;revoke all on public.ly_n6_remote_event from public,anon,authenticated;grant select,insert on public.ly_n6_remote_event to service_role;
alter table public.ly_n6_central_message enable row level security;alter table public.ly_n6_central_message force row level security;revoke all on public.ly_n6_central_message from public,anon,authenticated;grant select,insert on public.ly_n6_central_message to service_role;
revoke all on function public.ly_n6_remote_receive(text,uuid,jsonb),public.ly_n6_quote_total(jsonb) from public,anon,authenticated;grant execute on function public.ly_n6_remote_receive(text,uuid,jsonb),public.ly_n6_quote_total(jsonb) to service_role;

-- CAP-27: immutable local maintenance follow-up, not a remote provider acknowledgement.

create table public.ly_n6_maintenance_followup(
 id uuid primary key,request_id uuid not null references public.ly_n5_maintenance_request(id),actor uuid not null references public.ly_auth_accounts(id),
 kind text not null check(kind in ('clarification_request','clarification_reply','internal_note','visit','visit_cancel','tenant_report','work_step','proof_before','proof_during','proof_after')),
 body text not null check(length(trim(body)) between 3 and 2000),starts_at timestamptz,ends_at timestamptz,
 input jsonb not null,created_at timestamptz not null default clock_timestamp(),
 check((kind='visit' and starts_at is not null and ends_at is not null and ends_at>starts_at) or (kind<>'visit' and starts_at is null and ends_at is null))
);
create index ly_n6_maintenance_followup_request_idx on public.ly_n6_maintenance_followup(request_id,created_at,id);
alter table public.ly_n6_maintenance_followup enable row level security;
alter table public.ly_n6_maintenance_followup force row level security;
revoke all on public.ly_n6_maintenance_followup from public,anon,authenticated;
grant select,insert on public.ly_n6_maintenance_followup to service_role;
create function public.ly_n6_maintenance_followup(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb) returns jsonb
language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare q record; role text; req uuid; eid uuid; k text; note text; start_time timestamptz; end_time timestamptz; old public.ly_n6_maintenance_followup; latest public.ly_n6_maintenance_followup; rows jsonb; offst integer; today date:=(now() at time zone 'Africa/Douala')::date;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or jsonb_typeof(p) is distinct from 'object' then return null;end if;
 select role_code into role from public.ly_auth_accounts where id=p_actor;
 req:=(p->>'request_id')::uuid;
 select m.id,m.org_id,m.tenant_id,m.state,m.assignee_id,l.membership_id,l.starts_on,l.ends_on,u.site_id into q
 from public.ly_n5_maintenance_request m join public.ly_property_lease l on l.id=m.lease_id and l.org_id=m.org_id
 join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id join public.ly_auth_sites st on st.id=u.site_id and st.org_id=u.org_id and st.active
 join public.ly_auth_orgs o on o.id=m.org_id and o.active where m.id=req for update of m;
 if not found then return null;end if;
 if role='tenant' then
  if q.tenant_id<>p_actor or not exists(select 1 from public.ly_auth_personal_tenants t where t.account_id=p_actor and t.personal_org_id=p_org)
  or not exists(select 1 from public.ly_auth_tenant_memberships m where m.id=q.membership_id and m.tenant_id=p_actor and m.landlord_org_id=q.org_id and m.site_id=q.site_id and m.state='active') then return null;end if;
 elsif role in ('owner','manager','concierge') then
  if q.org_id<>p_org or not public.ly_bill_active(p_org) or role='manager' and not public.ly_arch_manager_access(p_actor,p_org,q.site_id,'supervision',p_op<>'n6_maintenance_history')
   or role='concierge' and (q.assignee_id is distinct from p_actor or not exists(select 1 from public.ly_auth_scopes sc where sc.account_id=p_actor and sc.org_id=p_org and sc.site_id=q.site_id)) then return null;end if;
 else return null;end if;
 if p_op='n6_maintenance_history' then
  offst:=coalesce((p->>'offset')::integer,0);if offst not between 0 and 10000 then return null;end if;
  select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc,x.id),'[]'::jsonb) into rows from
   (select id,kind,body,starts_at,ends_at,created_at,case when role<>'tenant' then input->>'attachment_id' end as attachment_id from public.ly_n6_maintenance_followup f where f.request_id=req and (role<>'tenant' or f.kind not in ('internal_note','work_step','proof_before','proof_during','proof_after')) order by created_at desc,id limit 100 offset offst) x;
  return jsonb_build_object('rows',rows,'state',q.state);
 end if;
 if p_op<>'n6_maintenance_followup_add' or p->'confirmed' is distinct from 'true'::jsonb then return null;end if;
 k:=p->>'kind';eid:=(p->>'event_id')::uuid;note:=trim(p->>'body');
 if eid is null or k is null or note is null or length(note) not between 3 and 2000 then return null;end if;
 if role='tenant' then
  if k<>'clarification_reply' or today not between q.starts_on and q.ends_on or exists(select 1 from public.ly_property_lease_close c join public.ly_n5_maintenance_request m on m.lease_id=c.lease_id where m.id=req) then return null;end if;
 elsif role='concierge' and k not in ('clarification_request','internal_note','work_step','proof_before','proof_during','proof_after') then return null;
 elsif role='manager' and k='tenant_report' then return null;end if;
 if role<>'tenant' and k not in ('clarification_request','internal_note','visit','visit_cancel','tenant_report','work_step','proof_before','proof_during','proof_after') then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable-maintenance-followup:'||eid::text,0));
 select * into old from public.ly_n6_maintenance_followup where id=eid;
 if found then
  if old.actor<>p_actor or old.request_id<>req or old.input<>p then return null;end if;
  return jsonb_build_object('id',eid,'kind',old.kind);
 end if;
 if k='tenant_report' then
  if role<>'owner' or q.state<>'closed' then return null;end if;
 elsif q.state='closed' then return null;
 elsif k='clarification_request' then
  if q.state<>'clarification_requested' then return null;end if;
 elsif k='clarification_reply' then
  if q.state<>'clarification_requested' then return null;end if;
 elsif k='work_step' then
  if q.state not in ('in_progress','rework_requested') then return null;end if;
 elsif k in ('proof_before','proof_during','proof_after') then
  if (k='proof_before' and q.state not in ('qualified','assigned','rework_requested')) or (k='proof_during' and q.state<>'in_progress') or (k='proof_after' and q.state not in ('in_progress','work_completed')) then return null;end if;
  if not exists(select 1 from public.ly_n6_media m where m.id=(p->>'attachment_id')::uuid and m.object_id=req and m.org_id=q.org_id and m.kind='maintenance_proof' and not m.withdrawn) then return null;end if;
 elsif k in ('visit','visit_cancel') then
  if q.state not in ('qualified','assigned','in_progress','rework_requested') then return null;end if;
  select * into latest from public.ly_n6_maintenance_followup where request_id=req and kind in ('visit','visit_cancel') order by created_at desc,id limit 1;
  if k='visit_cancel' then
   if not found or latest.kind<>'visit' then return null;end if;
  else
   start_time:=(p->>'starts_at')::timestamptz;end_time:=(p->>'ends_at')::timestamptz;
   if start_time is null or end_time is null or start_time<now() or end_time<=start_time then return null;end if;
   if found and latest.kind='visit' and latest.ends_at>now() then return null;end if;
  end if;
 end if;
 insert into public.ly_n6_maintenance_followup(id,request_id,actor,kind,body,starts_at,ends_at,input) values(eid,req,p_actor,k,note,start_time,end_time,p);
 if k in ('clarification_request','visit','visit_cancel','tenant_report') then
  perform public.ly_n6_emit(eid,q.org_id,'maintenance.updated',req,q.site_id,q.assignee_id,q.membership_id,'supervision',array['tenant']);
 elsif k='clarification_reply' then
  perform public.ly_n6_emit(eid,q.org_id,'maintenance.updated',req,q.site_id,q.assignee_id,q.membership_id,'supervision',array['owner','manager','assigned']);
 end if;
 return jsonb_build_object('id',eid,'kind',k);
exception when data_exception or check_violation or not_null_violation or foreign_key_violation or unique_violation then return null;
end $f$;
revoke all on function public.ly_n6_maintenance_followup(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_n6_maintenance_followup(uuid,uuid,uuid,text,jsonb) to service_role;

-- CAP-27 quote review and quality: local decision distinct from remote delivery.

create function public.ly_n6_maintenance_review(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb) returns jsonb
language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare role text; req uuid; site uuid; q public.ly_n5_quote; m public.ly_n5_mission; st text; decision text; reason text; eid uuid; old public.ly_n5_app_event; rows jsonb; result jsonb; since date; until_date date;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_bill_active(p_org) or jsonb_typeof(p) is distinct from 'object' then return null;end if;
 select role_code into role from public.ly_auth_accounts where id=p_actor;
 if role not in ('owner','manager') then return null;end if;
 req:=(p->>'request_id')::uuid;
 select u.site_id,r.state into site,st from public.ly_n5_maintenance_request r join public.ly_property_lease l on l.id=r.lease_id and l.org_id=r.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=r.org_id join public.ly_auth_sites x on x.id=u.site_id and x.org_id=u.org_id and x.active where r.id=req and r.org_id=p_org;
 if not found or role='manager' and not public.ly_arch_manager_access(p_actor,p_org,site,'supervision',false) then return null;end if;
 if p_op='n6_maintenance_quote_list' then
  select coalesce(jsonb_agg(to_jsonb(x) order by x.received_at desc,x.id),'[]'::jsonb) into rows from (select q1.id,q1.mission_id,q1.version,q1.parent_id,q1.detail,q1.amount,q1.state,q1.valid_until,q1.received_at,(select o.state from public.ly_n6_external_outbox o where o.kind='quote_decision' and o.payload->>'quote_id'=q1.id::text order by o.created_at desc limit 1) as transmission from public.ly_n5_quote q1 join public.ly_n5_mission m1 on m1.id=q1.mission_id where m1.request_id=req and m1.org_id=p_org order by q1.received_at desc limit 100) x;
  return jsonb_build_object('rows',rows);
 elsif p_op='n6_maintenance_quality' then
  since:=coalesce((p->>'from')::date,(now() at time zone 'Africa/Douala')::date-30);until_date:=coalesce((p->>'to')::date,(now() at time zone 'Africa/Douala')::date);
  if since>until_date or until_date-since>366 then return null;end if;
  with scoped as (select r.id,r.state,r.created_at from public.ly_n5_maintenance_request r join public.ly_property_lease l on l.id=r.lease_id and l.org_id=r.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=r.org_id where r.org_id=p_org and u.site_id=site and (r.created_at at time zone 'Africa/Douala')::date between since and until_date),
  measures as (select x.*, (select min(e.created_at) from public.ly_n5_app_event e where e.org_id=p_org and e.operation='n5_maintenance_triage' and e.input->>'record_id'=x.id::text) as triaged,(select min(e.created_at) from public.ly_n5_app_event e where e.org_id=p_org and e.operation='n5_maintenance_close' and e.input->>'record_id'=x.id::text) as closed_at,exists(select 1 from public.ly_n5_app_event e where e.org_id=p_org and e.operation='n5_maintenance_rework' and e.input->>'record_id'=x.id::text) as reworked from scoped x)
  select jsonb_build_object('from',since,'to',until_date,'site_id',site,'requests',count(*),'closed',count(*) filter(where state='closed'),'open',count(*) filter(where state<>'closed'),'reworked',count(*) filter(where reworked),'triage_samples',count(triaged),'closure_samples',count(closed_at),'avg_triage_hours',round(avg(extract(epoch from (triaged-created_at))/3600),2),'avg_closure_hours',round(avg(extract(epoch from (closed_at-created_at))/3600),2)) into result from measures;
  return result;
 end if;
 if p_op<>'n6_maintenance_quote_decide' or role<>'owner' or p->'confirmed' is distinct from 'true'::jsonb then return null;end if;
 decision:=p->>'decision';reason:=trim(p->>'reason');eid:=(p->>'event_id')::uuid;
 if decision is null or decision not in ('approved','revision_requested','declined') or reason is null or length(reason) not between 3 and 500 or eid is null then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable-quote-decision:'||eid::text,0));
 select * into old from public.ly_n5_app_event where id=eid;
 if found then if old.actor=p_actor and old.org_id=p_org and old.operation=p_op and old.input=p then return old.result;end if;return null;end if;
 select m1.* into m from public.ly_n5_mission m1 join public.ly_n5_quote q1 on q1.mission_id=m1.id where q1.id=(p->>'quote_id')::uuid and m1.request_id=req and m1.org_id=p_org and m1.state='accepted' for update of m1;
 if not found or st in ('received','awaiting_landlord_reactivation','closed') then return null;end if;
 select * into q from public.ly_n5_quote where id=(p->>'quote_id')::uuid and mission_id=m.id for update;
 if not found or q.version is null or q.version is distinct from (select max(version) from public.ly_n5_quote where mission_id=m.id) or q.state<>'submitted' or q.valid_until<=now() then return null;end if;
 update public.ly_n5_quote set state=decision where id=q.id;
 insert into public.ly_n6_external_outbox(destination,kind,object_id,event_id,payload) values('naxa_services','quote_decision',m.id,eid,jsonb_build_object('app','loyable','mission_id',m.id,'provider_id',m.provider_id,'quote_id',q.id,'version',q.version,'decision',decision,'reason',reason));
 result:=jsonb_build_object('id',q.id,'state',decision,'transmission','queued');
 insert into public.ly_n5_app_event values(eid,p_org,p_actor,p_op,p,result,now());return result;
exception when data_exception or check_violation or unique_violation or foreign_key_violation then return null;
end $f$;
revoke all on function public.ly_n6_maintenance_review(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_n6_maintenance_review(uuid,uuid,uuid,text,jsonb) to service_role;

-- CAP-24 proposal, private to the owning organization. The public endpoint returns only a receipt.

create table public.ly_n6_market_proposal(
 id uuid primary key,listing_id uuid not null references public.ly_n5_listing(id),org_id uuid not null references public.ly_auth_orgs(id),
 listing_revision integer not null,listing_title text not null,city text not null,neighborhood text not null,initial_rent bigint not null,caution bigint not null,initial_advance integer not null,
 full_name text not null check(length(trim(full_name)) between 2 and 120),age integer not null check(age between 18 and 120),profession text not null check(length(trim(profession)) between 1 and 120),occupants integer not null check(occupants between 1 and 100),rent bigint not null check(rent between 1 and 1000000000),advance_months integer not null check(advance_months between 1 and 120),
 whatsapp text not null check(whatsapp ~ '^\+[1-9][0-9]{7,14}$'),wait_hours integer not null check(wait_hours in (24,48,72)),created_at timestamptz not null default now(),expires_at timestamptz not null,
 state text not null default 'pending' check(state in ('pending','interested','declined','expired','unavailable')),decision_at timestamptz,decision_actor uuid references public.ly_auth_accounts(id)
);
create index ly_n6_market_proposal_org on public.ly_n6_market_proposal(org_id,created_at desc,id);
alter table public.ly_n6_market_proposal enable row level security;
alter table public.ly_n6_market_proposal force row level security;
revoke all on public.ly_n6_market_proposal from public,anon,authenticated;
grant select,insert,update on public.ly_n6_market_proposal to service_role;
create function public.ly_n6_market_submit(p jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare l public.ly_n5_listing; v public.ly_n6_market_proposal; eid uuid; hours integer; phone text; st uuid;
begin
 if jsonb_typeof(p) is distinct from 'object' or p->'consent' is distinct from 'true'::jsonb then return null;end if;
 eid:=(p->>'event_id')::uuid;hours:=(p->>'wait_hours')::integer;phone:=p->>'whatsapp';
 if eid is null or hours is null or hours not in (24,48,72) or phone is null or phone !~ '^\+[1-9][0-9]{7,14}$' then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('ly-proposal:'||eid::text,0));
 select * into l from public.ly_n5_listing where id=(p->>'listing_id')::uuid and partner for update;
 if not found or not public.ly_n5_listing_visible(l.id) or l.caution is null or l.advance_months is null or l.revision is distinct from (p->>'listing_revision')::integer then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('ly-proposal-phone:'||l.id::text||phone,0));
 select * into v from public.ly_n6_market_proposal where id=eid;
 if found then
  if v.listing_id<>l.id or v.listing_revision<>l.revision or v.full_name is distinct from trim(p->>'full_name') or v.age is distinct from (p->>'age')::integer or v.profession is distinct from trim(p->>'profession') or v.occupants is distinct from (p->>'occupants')::integer or v.rent is distinct from (p->>'rent')::bigint or v.advance_months is distinct from (p->>'advance_months')::integer or v.whatsapp<>phone or v.wait_hours<>hours then return null;end if;
  return jsonb_build_object('id',eid,'received',true,'expires_at',v.expires_at);
 end if;
 if exists(select 1 from public.ly_n6_market_proposal where listing_id=l.id and whatsapp=phone and state='pending' and expires_at>now()) then return null;end if;
 if (select count(*) from public.ly_n6_market_proposal where listing_id=l.id and created_at>now()-interval '1 hour')>=100 then return null;end if;
 insert into public.ly_n6_market_proposal(id,listing_id,org_id,listing_revision,listing_title,city,neighborhood,initial_rent,caution,initial_advance,full_name,age,profession,occupants,rent,advance_months,whatsapp,wait_hours,expires_at) values(eid,l.id,l.org_id,l.revision,l.title,l.city,l.neighborhood,l.rent,l.caution,l.advance_months,trim(p->>'full_name'),(p->>'age')::integer,trim(p->>'profession'),(p->>'occupants')::integer,(p->>'rent')::bigint,(p->>'advance_months')::integer,phone,hours,now()+make_interval(hours=>hours)) returning * into v;
 select site_id into st from public.ly_property_unit where id=l.unit_id and org_id=l.org_id;
 perform public.ly_n6_emit(eid,l.org_id,'market.proposal',eid,st,null,null,null,array['owner']);
 return jsonb_build_object('id',eid,'received',true,'expires_at',v.expires_at);
exception when data_exception or check_violation or not_null_violation or unique_violation or foreign_key_violation then return null;
end $f$;
create function public.ly_n6_market_owner(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare v public.ly_n6_market_proposal; l public.ly_n5_listing; r jsonb; decision text;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_bill_active(p_org) or not exists(select 1 from public.ly_auth_accounts where id=p_actor and org_id=p_org and role_code='owner') then return null;end if;
 if p_op='n6_market_proposals' then
  update public.ly_n6_market_proposal x set state=case when x.expires_at<=now() then 'expired' else 'unavailable' end where x.org_id=p_org and x.state='pending' and (x.expires_at<=now() or exists(select 1 from public.ly_n5_listing listing_row where listing_row.id=x.listing_id and (listing_row.state='withdrawn' or not public.ly_n5_unit_available(listing_row.unit_id,listing_row.org_id))));
  select jsonb_build_object('rows',coalesce(jsonb_agg(to_jsonb(z)),'[]'::jsonb)) into r from (select id,listing_id,listing_title,city,neighborhood,initial_rent,caution,initial_advance,full_name,age,profession,occupants,rent,advance_months,whatsapp,expires_at,state from public.ly_n6_market_proposal where org_id=p_org order by created_at desc,id limit 100)z;return r;
 end if;
 if p_op<>'n6_market_decide' or p->'confirmed' is distinct from 'true'::jsonb then return null;end if;
 decision:=p->>'decision';if decision is null or decision not in ('interested','declined') then return null;end if;
 select * into v from public.ly_n6_market_proposal where id=(p->>'id')::uuid and org_id=p_org;if not found then return null;end if;
 select * into l from public.ly_n5_listing where id=v.listing_id and org_id=p_org for update;if not found then return null;end if;
 select * into v from public.ly_n6_market_proposal where id=v.id and org_id=p_org for update;if not found then return null;end if;
 if v.state=decision and v.decision_actor=p_actor then return jsonb_build_object('id',v.id,'state',v.state);end if;
 if v.state<>'pending' or v.expires_at<=now() or not public.ly_n5_listing_visible(l.id) then return null;end if;
 update public.ly_n6_market_proposal set state=decision,decision_at=now(),decision_actor=p_actor where id=v.id;
 return jsonb_build_object('id',v.id,'state',decision);
exception when data_exception or check_violation then return null;
end $f$;
revoke all on function public.ly_n6_market_submit(jsonb),public.ly_n6_market_owner(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_n6_market_submit(jsonb),public.ly_n6_market_owner(uuid,uuid,uuid,text,jsonb) to service_role;

-- CAP35/CAP36: owner-only read model. No session, camera credentials, bearer token or restoration write.

create table public.ly_n6_backup_business_manifest(
 id uuid primary key default gen_random_uuid(),org_id uuid not null references public.ly_auth_orgs(id),digest text not null check(digest~'^[a-f0-9]{64}$'),created_at timestamptz not null default now(),restore_count integer not null default 0,last_restore_at timestamptz,last_restore_actor uuid references public.ly_auth_accounts(id),unique(org_id,digest)
);
alter table public.ly_n6_backup_business_manifest enable row level security;
alter table public.ly_n6_backup_business_manifest force row level security;
revoke all on public.ly_n6_backup_business_manifest from public,anon,authenticated;
grant select,insert on public.ly_n6_backup_business_manifest to service_role;
grant update(restore_count,last_restore_at,last_restore_actor) on public.ly_n6_backup_business_manifest to service_role;
-- Explicit versioned allowlist: no credentials, grants, tokens, publication or external outbox.
create function public.ly_n6_backup_catalog() returns table(ord integer,k text,t text,scope_sql text,legacy boolean)
language sql immutable security invoker set search_path=pg_catalog,public as $catalog$
 values
 (1,'buildings','ly_property_building','x.org_id=$1',true),
 (2,'units','ly_property_unit','x.org_id=$1',true),
 (3,'leases','ly_property_lease','x.org_id=$1',true),
 (4,'dues','ly_property_due','x.org_id=$1',true),
 (5,'advances','ly_property_advance','x.org_id=$1',true),
 (6,'payments','ly_property_payment','x.org_id=$1',true),
 (7,'advance_allocations','ly_property_advance_allocation','exists(select 1 from public.ly_property_payment p where p.id=x.payment_id and p.org_id=$1)',true),
 (8,'charges','ly_property_charge','x.org_id=$1',true),
 (9,'deposits','ly_property_deposit','x.org_id=$1',true),
 (10,'receipts','ly_property_receipt','x.org_id=$1',true),
 (11,'discharges','ly_property_quittance','x.org_id=$1',true),
 (12,'month_targets','ly_property_month_target','x.org_id=$1',false),
 (13,'unit_profiles','ly_property_unit_profile','x.org_id=$1',false),
 (14,'principals','ly_property_principal','x.org_id=$1',false),
 (15,'commission_agreements','ly_property_commission_agreement','x.org_id=$1',false),
 (16,'principal_assignments','ly_property_principal_assignment','x.org_id=$1',false),
 (17,'tenant_contacts','ly_property_tenant_contact','x.org_id=$1 and exists(select 1 from public.ly_auth_tenant_memberships p where p.id=x.membership_id and p.landlord_org_id=$1)',false),
 (18,'deposit_receipts','ly_property_deposit_receipt','x.org_id=$1',false),
 (19,'declarations','ly_property_declaration','x.org_id=$1',false),
 (20,'declaration_decisions','ly_property_declaration_decision','exists(select 1 from public.ly_property_declaration p where p.id=x.declaration_id and p.org_id=$1)',false),
 (21,'batches','ly_property_batch','x.org_id=$1',false),
 (22,'reminders','ly_property_reminder','x.org_id=$1',false),
 (23,'reminder_decisions','ly_property_reminder_decision','exists(select 1 from public.ly_property_reminder p where p.id=x.reminder_id and p.org_id=$1)',false),
 (24,'reminder_deliveries','ly_property_reminder_delivery','exists(select 1 from public.ly_property_reminder p where p.id=x.reminder_id and p.org_id=$1)',false),
 (25,'reminder_reads','ly_property_reminder_read','exists(select 1 from public.ly_property_reminder p where p.id=x.reminder_id and p.org_id=$1)',false),
 (26,'reminder_attestations','ly_property_reminder_external_attestation','x.org_id=$1',false),
 (27,'rebills','ly_property_rebill','x.org_id=$1',false),
 (28,'rebill_payments','ly_property_rebill_payment','x.org_id=$1',false),
 (29,'advance_refunds','ly_property_advance_refund','x.org_id=$1',false),
 (30,'finance_receipts','ly_property_finance_receipt','x.org_id=$1',false),
 (31,'lease_requests','ly_property_lease_request','x.org_id=$1',false),
 (32,'lease_request_decisions','ly_property_lease_request_decision','exists(select 1 from public.ly_property_lease_request p where p.id=x.request_id and p.org_id=$1)',false),
 (33,'renewal_reminders','ly_property_renewal_reminder','x.org_id=$1',false),
 (34,'lease_notices','ly_property_lease_notice','x.org_id=$1',false),
 (35,'lease_closures','ly_property_lease_close','exists(select 1 from public.ly_property_lease p where p.id=x.lease_id and p.org_id=$1)',false),
 (36,'lease_renewals','ly_property_lease_renewal','exists(select 1 from public.ly_property_lease p where p.id=x.previous_id and p.org_id=$1)',false),
 (37,'associate_shares','ly_associate_share','x.org_id=$1',false),
 (38,'associate_payments','ly_associate_payment','x.org_id=$1',false),
 (39,'associate_reversals','ly_associate_payment_reversal','exists(select 1 from public.ly_associate_payment p where p.id=x.payment_id and p.org_id=$1)',false),
 (40,'associate_closed_months','ly_associate_closed_month','x.org_id=$1',false),
 (41,'manager_tasks','ly_manager_task','x.org_id=$1',false),
 (42,'manager_task_events','ly_manager_task_event','exists(select 1 from public.ly_manager_task p where p.id=x.task_id and p.org_id=$1)',false),
 (43,'maintenance_requests','ly_n5_maintenance_request','x.org_id=$1',false),
 (44,'maintenance_followups','ly_n6_maintenance_followup','exists(select 1 from public.ly_n5_maintenance_request p where p.id=x.request_id and p.org_id=$1)',false),
 (45,'maintenance_expenses','ly_n6_maintenance_expense','exists(select 1 from public.ly_n5_maintenance_request p where p.id=x.request_id and p.org_id=$1)',false),
 (46,'listings','ly_n5_listing','x.org_id=$1',false),
 (47,'listing_views','ly_n5_listing_view','exists(select 1 from public.ly_n5_listing p where p.id=x.listing_id and p.org_id=$1)',false),
 (48,'market_proposals','ly_n6_market_proposal','x.org_id=$1 and exists(select 1 from public.ly_n5_listing p where p.id=x.listing_id and p.org_id=$1)',false),
 (49,'missions','ly_n5_mission','x.org_id=$1',false),
 (50,'mission_quotes','ly_n5_quote','exists(select 1 from public.ly_n5_mission p where p.id=x.mission_id and p.org_id=$1)',false),
 (51,'mission_conversations','ly_n5_conversation','exists(select 1 from public.ly_n5_mission p where p.id=x.mission_id and p.org_id=$1)',false),
 (52,'mission_messages','ly_n5_message','exists(select 1 from public.ly_n5_conversation c join public.ly_n5_mission p on p.id=c.mission_id where c.id=x.conversation_id and p.org_id=$1)',false),
 (53,'mission_message_reads','ly_n5_message_read','exists(select 1 from public.ly_n5_conversation c join public.ly_n5_mission p on p.id=c.mission_id where c.id=x.conversation_id and p.org_id=$1)',false),
 (54,'unit_photos','ly_property_unit_photo','x.org_id=$1',false),
 (55,'expense_proofs','ly_property_expense_proof','x.org_id=$1',false),
 (56,'declaration_proofs','ly_property_declaration_proof','exists(select 1 from public.ly_property_declaration p where p.id=x.declaration_id and p.org_id=$1)',false),
 (57,'contracts','ly_property_contract','x.org_id=$1',false),
 (58,'contract_revocations','ly_property_contract_revocation','exists(select 1 from public.ly_property_contract p where p.id=x.contract_id and p.org_id=$1)',false)
$catalog$;
revoke all on function public.ly_n6_backup_catalog() from public,anon,authenticated;
grant execute on function public.ly_n6_backup_catalog() to service_role;
create function public.ly_n6_owner_tools(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb)
returns jsonb language plpgsql volatile security invoker set search_path=pg_catalog,public as $f$
declare snap jsonb; digest text; manifest_id uuid; spec record; extra_rows jsonb; legacy_digest text; v2_digest text; v3_digest text; start_on date; end_on date; as_of date:=(now() at time zone 'Africa/Douala')::date; expected numeric; allocated numeric; overdue numeric; charges numeric; units integer; occupied integer; site_filter uuid; horizon integer;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_bill_active(p_org) or not exists(select 1 from public.ly_auth_accounts where id=p_actor and org_id=p_org and role_code='owner') or jsonb_typeof(p) is distinct from 'object' then return null;end if;
 if p_op in ('n6_backup_snapshot','n6_backup_compare') then
  perform public.ly_property_backup_lock();
  -- Explicit business tables only. No auth, support, sessions, tokens, video, or secret tables.
  snap:=jsonb_build_object(
   'units',coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from public.ly_property_unit x where x.org_id=p_org),'[]'::jsonb),
   'buildings',coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from public.ly_property_building x where x.org_id=p_org),'[]'::jsonb),
   'leases',coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from public.ly_property_lease x where x.org_id=p_org),'[]'::jsonb),
   'dues',coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from public.ly_property_due x where x.org_id=p_org),'[]'::jsonb),
   'payments',coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from public.ly_property_payment x where x.org_id=p_org),'[]'::jsonb),
   'charges',coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from public.ly_property_charge x where x.org_id=p_org),'[]'::jsonb),
   'deposits',coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from public.ly_property_deposit x where x.org_id=p_org),'[]'::jsonb),
   'receipts',coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from public.ly_property_receipt x where x.org_id=p_org),'[]'::jsonb),
   'discharges',coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from public.ly_property_quittance x where x.org_id=p_org),'[]'::jsonb),
   'advance_allocations',coalesce((select jsonb_agg(to_jsonb(x) order by x.payment_id) from public.ly_property_advance_allocation x join public.ly_property_payment pay on pay.id=x.payment_id and pay.org_id=p_org),'[]'::jsonb),
   'advances',coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from public.ly_property_advance x where x.org_id=p_org),'[]'::jsonb));
  legacy_digest:=encode(sha256(convert_to(snap::text,'UTF8')),'hex');
  for spec in select * from public.ly_n6_backup_catalog() where not legacy and ord<=45 order by ord loop
   execute format('select coalesce(jsonb_agg(to_jsonb(x) order by to_jsonb(x)::text),''[]''::jsonb) from public.%I x where %s',spec.t,spec.scope_sql) into extra_rows using p_org;
   snap:=snap||jsonb_build_object(spec.k,extra_rows);
  end loop;
  v2_digest:=encode(sha256(convert_to(snap::text,'UTF8')),'hex');
  for spec in select * from public.ly_n6_backup_catalog() where ord>45 and ord<=53 order by ord loop
   execute format('select coalesce(jsonb_agg(to_jsonb(x) order by to_jsonb(x)::text),''[]''::jsonb) from public.%I x where %s',spec.t,spec.scope_sql) into extra_rows using p_org;
   snap:=snap||jsonb_build_object(spec.k,extra_rows);
  end loop;
  v3_digest:=encode(sha256(convert_to(snap::text,'UTF8')),'hex');
  for spec in select * from public.ly_n6_backup_catalog() where ord>53 order by ord loop
   execute format('select coalesce(jsonb_agg(to_jsonb(x) order by to_jsonb(x)::text),''[]''::jsonb) from public.%I x where %s',spec.t,spec.scope_sql) into extra_rows using p_org;
   snap:=snap||jsonb_build_object(spec.k,extra_rows);
  end loop;
  digest:=encode(sha256(convert_to(snap::text,'UTF8')),'hex');
  if p_op='n6_backup_compare' then
   if p->>'organization' is distinct from p_org::text or coalesce(p->>'digest','')!~'^[a-f0-9]{64}$' then return null;end if;
   return jsonb_build_object('same',(digest=p->>'digest' or legacy_digest=p->>'digest' or v2_digest=p->>'digest' or v3_digest=p->>'digest'),'restore_allowed',false,'reason',case when digest=p->>'digest' or legacy_digest=p->>'digest' or v2_digest=p->>'digest' or v3_digest=p->>'digest' then 'identical_snapshot_no_write' else 'different_server_state_no_write' end);
  end if;
  if octet_length(convert_to(snap::text,'UTF8'))>6000000 then return null;end if;
  insert into public.ly_n6_backup_business_manifest(org_id,digest) values(p_org,digest) on conflict on constraint ly_n6_backup_business_manifest_org_id_digest_key do nothing;
  select m.id into manifest_id from public.ly_n6_backup_business_manifest m where m.org_id=p_org and m.digest=encode(sha256(convert_to(snap::text,'UTF8')),'hex');
  return jsonb_build_object('format',1,'organization',p_org,'created_at',now(),'digest',digest,'manifest_id',manifest_id,'coverage','business_ledger_v4','records',snap);
 end if;
 if p_op='n6_owner_insights' and p->>'mode'='sites' then return jsonb_build_object('sites',coalesce((select jsonb_agg(jsonb_build_object('id',s.id,'name',s.name) order by s.name,s.id) from public.ly_auth_sites s where s.org_id=p_org and s.active),'[]'::jsonb));end if;
 if p_op<>'n6_owner_insights' or coalesce(p->>'month','')!~'^[0-9]{4}-(0[1-9]|1[0-2])$' then return null;end if;
 start_on:=(p->>'month'||'-01')::date;end_on:=(start_on+interval '1 month')::date;
 if start_on<date '2000-01-01' or start_on>date '2100-01-01' then return null;end if;
 site_filter:=nullif(p->>'site_id','')::uuid;
 if site_filter is not null and not exists(select 1 from public.ly_auth_sites where id=site_filter and org_id=p_org and active) then return null;end if;
 with due_rows as (
 select d.id,d.due_on,d.amount,coalesce((select sum(pay.amount) from public.ly_property_payment pay where pay.due_id=d.id and pay.org_id=p_org),0) paid
 from public.ly_property_due d join public.ly_property_lease l on l.id=d.lease_id and l.org_id=d.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id
 where d.org_id=p_org and d.due_on>=start_on and d.due_on<end_on and (site_filter is null or u.site_id=site_filter)
 ) select coalesce(sum(amount),0),coalesce(sum(paid),0),coalesce(sum(greatest(amount-paid,0)) filter(where due_on<as_of),0) into expected,allocated,overdue from due_rows;
 select coalesce(sum(c.amount),0) into charges from public.ly_property_charge c join public.ly_property_unit u on u.id=c.unit_id and u.org_id=c.org_id where c.org_id=p_org and c.kind='expense' and c.occurred_on>=start_on and c.occurred_on<end_on and (site_filter is null or u.site_id=site_filter);
 select count(*),count(*) filter(where exists(select 1 from public.ly_property_lease l where l.unit_id=u.id and l.org_id=u.org_id and l.starts_on<=as_of and l.ends_on>=as_of and not exists(select 1 from public.ly_property_lease_close cl where cl.lease_id=l.id) and not exists(select 1 from public.ly_property_lease_renewal rn join public.ly_property_lease nx on nx.id=rn.next_id where rn.previous_id=l.id and nx.starts_on<=as_of))) into units,occupied from public.ly_property_unit u where u.org_id=p_org and (site_filter is null or u.site_id=site_filter);
 select count(*) into horizon from public.ly_property_lease l join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where l.org_id=p_org and l.ends_on between as_of and as_of+30 and not exists(select 1 from public.ly_property_lease_close cl where cl.lease_id=l.id) and not exists(select 1 from public.ly_property_lease_renewal rn where rn.previous_id=l.id) and (site_filter is null or u.site_id=site_filter);
 return jsonb_build_object('month',p->>'month','as_of',as_of,'expected',expected,'allocated',allocated,'overdue',overdue,'expenses',charges,'indicative_margin',allocated-charges,'units',units,'occupied',occupied,'vacant',units-occupied,'expiring_30d',horizon,'no_dues',expected=0,'next_month_contractual',coalesce((select sum(l.monthly_rent) from public.ly_property_lease l join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where l.org_id=p_org and l.starts_on<=end_on and l.ends_on>=end_on and not exists(select 1 from public.ly_property_lease_close cl where cl.lease_id=l.id) and not exists(select 1 from public.ly_property_lease_renewal rn join public.ly_property_lease nx on nx.id=rn.next_id where rn.previous_id=l.id and nx.starts_on<=end_on) and (site_filter is null or u.site_id=site_filter)),0),'method','due_cohort_not_cashflow','advice',jsonb_build_object('review_arrears',overdue>0,'review_vacancy',units>occupied,'review_expiring_leases',horizon>0,'review_expenses',charges>allocated and charges>0));
exception when data_exception or lock_not_available then return null;
end $f$;
revoke all on function public.ly_n6_owner_tools(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_n6_owner_tools(uuid,uuid,uuid,text,jsonb) to service_role;

create table public.ly_n6_backup_media_manifest(
 id uuid primary key default gen_random_uuid(),org_id uuid not null references public.ly_auth_orgs(id),
 digest text not null check(digest~'^[a-f0-9]{64}$'),created_at timestamptz not null default now(),unique(org_id,digest)
);
alter table public.ly_n6_backup_media_manifest enable row level security;
alter table public.ly_n6_backup_media_manifest force row level security;
revoke all on public.ly_n6_backup_media_manifest from public,anon,authenticated;
grant select,insert on public.ly_n6_backup_media_manifest to service_role;
create function public.ly_n6_backup_media(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare items jsonb; archive_digest text; x jsonb; row_id uuid; target_object uuid; k text; mt text; raw bytea; inserted integer:=0; skipped integer:=0; manifest_id uuid;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_bill_active(p_org) or not exists(select 1 from public.ly_auth_accounts where id=p_actor and org_id=p_org and role_code='owner') or jsonb_typeof(p) is distinct from 'object' then return null;end if;
 if p_op='n6_backup_media_export' then
  -- Only currently authorized, non-withdrawn N6 attachments. Support and surveillance excluded.
  if (select coalesce(sum(octet_length(m.bytes)),0) from public.ly_n6_media m where m.org_id=p_org and not m.withdrawn and m.kind in ('listing_photo','maintenance_proof','message_attachment') and public.ly_n6_attachment_access(p_actor,p_org,m.kind,m.object_id,false))>4194304 then return null;end if;
  select coalesce(jsonb_agg(jsonb_build_object('id',m.id,'object_id',m.object_id,'kind',m.kind,'mime',m.mime,'content',encode(m.bytes,'base64'),'sha256',encode(sha256(m.bytes),'hex')) order by m.id),'[]'::jsonb) into items
  from public.ly_n6_media m where m.org_id=p_org and not m.withdrawn and m.kind in ('listing_photo','maintenance_proof','message_attachment') and public.ly_n6_attachment_access(p_actor,p_org,m.kind,m.object_id,false);
  archive_digest:=encode(sha256(convert_to(items::text,'UTF8')),'hex');
  insert into public.ly_n6_backup_media_manifest(org_id,digest) values(p_org,archive_digest) on conflict(org_id,digest) do nothing;
  select id into manifest_id from public.ly_n6_backup_media_manifest where org_id=p_org and ly_n6_backup_media_manifest.digest=encode(sha256(convert_to(items::text,'UTF8')),'hex');
  return jsonb_build_object('organization',p_org,'manifest_id',manifest_id,'digest',archive_digest,'items',items);
 end if;
 if p_op<>'n6_backup_media_restore' or p->'confirmed' is distinct from 'true'::jsonb or p->>'organization' is distinct from p_org::text or jsonb_typeof(p->'items') is distinct from 'array' then return null;end if;
 items:=p->'items';if jsonb_array_length(items)>200 or octet_length(convert_to(items::text,'UTF8'))>6000000 then return null;end if;
 archive_digest:=encode(sha256(convert_to(items::text,'UTF8')),'hex');
 if archive_digest is distinct from p->>'digest' or not exists(select 1 from public.ly_n6_backup_media_manifest m where m.id=(p->>'manifest_id')::uuid and m.org_id=p_org and m.digest=encode(sha256(convert_to(items::text,'UTF8')),'hex')) then return null;end if;
 -- No replacement, no resurrection of existing withdrawn rows, no automatic publication.
 perform pg_advisory_xact_lock(hashtextextended('loyable-backup-media:'||p_org::text,0));
 for x in select value from jsonb_array_elements(items) loop
  row_id:=(x->>'id')::uuid;target_object:=(x->>'object_id')::uuid;k:=x->>'kind';mt:=x->>'mime';
  if exists(select 1 from public.ly_n6_media m where m.id=row_id) then skipped:=skipped+1;continue;end if;
  if k not in ('listing_photo','maintenance_proof','message_attachment') or not public.ly_n6_attachment_access(p_actor,p_org,k,target_object,true) then skipped:=skipped+1;continue;end if;
  raw:=decode(x->>'content','base64');
  if octet_length(raw) not between 1 and 2097152 or encode(sha256(raw),'hex') is distinct from x->>'sha256' or mt not in ('image/jpeg','image/png','application/pdf') then raise exception 'invalid media';end if;
  perform pg_advisory_xact_lock(hashtextextended(k||target_object::text,0));
  if (select count(*) from public.ly_n6_media m where m.object_id=target_object and m.kind=k and not m.withdrawn)>=(case when k='listing_photo' then 6 else 20 end) then skipped:=skipped+1;continue;end if;
  insert into public.ly_n6_media(id,org_id,object_id,kind,actor,mime,bytes,published) values(row_id,p_org,target_object,k,p_actor,mt,raw,false) on conflict(id) do nothing;
  if found then inserted:=inserted+1;else skipped:=skipped+1;end if;
 end loop;
 return jsonb_build_object('restored',inserted,'skipped',skipped,'financial_writes',false);
exception when data_exception or check_violation or foreign_key_violation then return null;
end $f$;
revoke all on function public.ly_n6_backup_media(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_n6_backup_media(uuid,uuid,uuid,text,jsonb) to service_role;

-- CAP-35: server-attested recovery of the eleven core business collections. No replacement or external dispatch.

-- Narrow privilege bridge: static table locks only; no data access, dynamic SQL or mutation.
create function public.ly_property_backup_lock() returns void language plpgsql security definer set search_path=pg_catalog,public as $lock$
begin
 lock table public.ly_property_building,public.ly_property_unit,public.ly_property_lease,public.ly_property_due,public.ly_property_advance,public.ly_property_payment,public.ly_property_advance_allocation,public.ly_property_charge,public.ly_property_deposit,public.ly_property_receipt,public.ly_property_quittance,public.ly_property_month_target,public.ly_property_unit_profile,public.ly_property_principal,public.ly_property_commission_agreement,public.ly_property_principal_assignment,public.ly_property_tenant_contact,public.ly_property_deposit_receipt,public.ly_property_declaration,public.ly_property_declaration_decision,public.ly_property_batch,public.ly_property_reminder,public.ly_property_reminder_decision,public.ly_property_reminder_delivery,public.ly_property_reminder_read,public.ly_property_reminder_external_attestation,public.ly_property_rebill,public.ly_property_rebill_payment,public.ly_property_advance_refund,public.ly_property_finance_receipt,public.ly_property_lease_request,public.ly_property_lease_request_decision,public.ly_property_renewal_reminder,public.ly_property_lease_notice,public.ly_property_lease_close,public.ly_property_lease_renewal,public.ly_associate_share,public.ly_associate_payment,public.ly_associate_payment_reversal,public.ly_associate_closed_month,public.ly_manager_task,public.ly_manager_task_event,public.ly_n5_maintenance_request,public.ly_n6_maintenance_followup,public.ly_n6_maintenance_expense,public.ly_n5_listing,public.ly_n5_listing_view,public.ly_n6_market_proposal,public.ly_n5_mission,public.ly_n5_quote,public.ly_n5_conversation,public.ly_n5_message,public.ly_n5_message_read,public.ly_property_unit_photo,public.ly_property_expense_proof,public.ly_property_declaration_proof,public.ly_property_contract,public.ly_property_contract_revocation in share row exclusive mode nowait;
end $lock$;
revoke all on function public.ly_property_backup_lock() from public,anon,authenticated;
grant execute on function public.ly_property_backup_lock() to service_role;
create function public.ly_n6_backup_business_restore(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb)
returns jsonb language plpgsql volatile security invoker set search_path=pg_catalog,public as $f$
declare snap jsonb; h text; mid uuid; spec record; row_data jsonb; live jsonb; scope_sql text; missing integer:=0; existing_count integer:=0; inserted integer:=0; per_table jsonb:='{}'; count_missing integer; previous_setting text;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_bill_active(p_org) or not exists(select 1 from public.ly_auth_accounts where id=p_actor and org_id=p_org and role_code='owner') or jsonb_typeof(p) is distinct from 'object' or p_op not in ('n6_backup_business_preview','n6_backup_business_restore') then return null;end if;
 if p_op='n6_backup_business_restore' and p->'confirmed' is distinct from 'true'::jsonb then return null;end if;
 if p->>'organization' is distinct from p_org::text or coalesce(p->>'coverage','') not in ('core_ledger_only','business_ledger_v2','business_ledger_v3','business_ledger_v4') or p->'format' is distinct from '1'::jsonb or jsonb_typeof(p->'records') is distinct from 'object' then return null;end if;
 snap:=p->'records';h:=encode(sha256(convert_to(snap::text,'UTF8')),'hex');mid:=(p->>'manifest_id')::uuid;
 if octet_length(convert_to(snap::text,'UTF8'))>6000000 or h is distinct from p->>'digest' or not exists(select 1 from public.ly_n6_backup_business_manifest m where m.id=mid and m.org_id=p_org and m.digest=h) then return null;end if;
 if (select count(*) from jsonb_object_keys(snap))<>(case p->>'coverage' when 'core_ledger_only' then 11 when 'business_ledger_v2' then 45 when 'business_ledger_v3' then 53 else 58 end) then return null;end if;
 -- All core mutations serialized against normal INSERT/UPDATE/DELETE; no destructive rollback to an older snapshot.
 perform public.ly_property_backup_lock();
 for spec in select * from public.ly_n6_backup_catalog() where legacy or (ord<=45 and p->>'coverage'='business_ledger_v2') or (ord<=53 and p->>'coverage'='business_ledger_v3') or p->>'coverage'='business_ledger_v4' order by ord loop
  if jsonb_typeof(snap->spec.k) is distinct from 'array' then return null;end if;
  scope_sql:=spec.scope_sql;
  execute format('select coalesce(jsonb_agg(to_jsonb(x)),''[]''::jsonb) from public.%I x where %s',spec.t,scope_sql) into live using p_org;
  -- Existing rows must be a subset of the attested snapshot, byte-for-byte in canonical JSONB.
  -- A newer row, changed row, or conflict blocks all writes, not just that row.
  if exists(select 1 from jsonb_array_elements(live) l where not exists(select 1 from jsonb_array_elements(snap->spec.k) a where a.value=l.value)) then
    return jsonb_build_object('restore_allowed',false,'reason','newer_or_changed_data','collection',spec.k,'restored',0);
  end if;
  -- Historical recovery must not reopen a public listing, reauthorize a provider or replay an external send.
  for row_data in select a.value from jsonb_array_elements(snap->spec.k) a where not exists(select 1 from jsonb_array_elements(live) l where l.value=a.value) loop
   if (spec.k='listings' and (row_data->>'state' not in ('draft','withdrawn') or row_data->>'partner' is distinct from 'true'))
    or (spec.k='market_proposals' and row_data->>'state' not in ('declined','expired','unavailable'))
    or (spec.k='missions' and row_data->>'state' not in ('draft','completed','refused','withdrawn'))
    or (spec.k='mission_conversations' and row_data->>'active' is distinct from 'false')
    or (spec.k='mission_messages' and row_data->>'state'='pending_transmission')
    or (spec.k='leases' and exists(select 1 from public.ly_n5_listing l where l.org_id=p_org and l.unit_id=(row_data->>'unit_id')::uuid and l.partner and l.state='published'))
   then return jsonb_build_object('restore_allowed',false,'reason','active_relationship_reconciliation_required','collection',spec.k,'restored',0);end if;
  end loop;
  -- Prerequisite checks: no fabricated identity, site or provider. Internal ledger parents may themselves be restored.
  for row_data in select a.value from jsonb_array_elements(snap->spec.k) a where not exists(select 1 from jsonb_array_elements(live) l where l.value=a.value) loop
   if (row_data ? 'site_id' and row_data->>'site_id' is not null and not exists(select 1 from public.ly_auth_sites s where s.id=(row_data->>'site_id')::uuid and s.org_id=p_org))
    or (spec.k='leases' and not exists(select 1 from public.ly_auth_tenant_memberships m where m.id=(row_data->>'membership_id')::uuid and m.landlord_org_id=p_org))
    or (spec.k='missions' and row_data->>'provider_id' is not null and not exists(select 1 from public.ly_n5_provider v where v.id=(row_data->>'provider_id')::uuid))
    or (row_data ? 'actor' and row_data->>'actor' is not null and not exists(select 1 from public.ly_auth_accounts a where a.id=(row_data->>'actor')::uuid))
   then return jsonb_build_object('restore_allowed',false,'reason','missing_identity_or_site_dependency','collection',spec.k,'restored',0);end if;
  end loop;
  count_missing:=jsonb_array_length(snap->spec.k)-jsonb_array_length(live);
  if count_missing<0 then return null;end if;
  missing:=missing+count_missing;existing_count:=existing_count+jsonb_array_length(live);per_table:=per_table||jsonb_build_object(spec.k,count_missing);
 end loop;
 if p_op='n6_backup_business_preview' then return jsonb_build_object('restore_allowed',true,'missing',missing,'existing',existing_count,'collections',per_table,'restored',0);end if;
 -- Keep DB constraints enabled. Suppress historical notification/receipt mail only within this transaction.
 previous_setting:=current_setting('loyable.business_restore',true);
 perform set_config('loyable.business_restore','on',true);
 for spec in select * from public.ly_n6_backup_catalog() where legacy or (ord<=45 and p->>'coverage'='business_ledger_v2') or (ord<=53 and p->>'coverage'='business_ledger_v3') or p->>'coverage'='business_ledger_v4' order by ord loop
  execute format('select coalesce(jsonb_agg(to_jsonb(x)),''[]''::jsonb) from public.%I x where %s',spec.t,spec.scope_sql) into live using p_org;
  for row_data in select a.value from jsonb_array_elements(snap->spec.k) a where not exists(select 1 from jsonb_array_elements(live) l where l.value=a.value) order by case when spec.k='charges' and a.value->>'kind'='quote' then 0 when spec.k='mission_quotes' then coalesce((a.value->>'version')::integer,0) else 1 end,a.value::text loop
   if row_data ? 'org_id' and row_data->>'org_id' is distinct from p_org::text then raise exception 'scope';end if;
   execute format('insert into public.%I select * from jsonb_populate_record(null::public.%I,$1)',spec.t,spec.t) using row_data;
   inserted:=inserted+1;
  end loop;
  -- Recheck exact row set in organization scope, including indirect dependencies and composite keys.
  execute format('select coalesce(jsonb_agg(to_jsonb(x)),''[]''::jsonb) from public.%I x where %s',spec.t,spec.scope_sql) into live using p_org;
  if jsonb_array_length(live)<>jsonb_array_length(snap->spec.k) or exists(select 1 from jsonb_array_elements(snap->spec.k) a where not exists(select 1 from jsonb_array_elements(live) l where l.value=a.value)) then raise exception 'scope or restore mismatch';end if;
 end loop;
 perform set_config('loyable.business_restore',coalesce(previous_setting,''),true);
 if inserted<>missing then raise exception 'restore count';end if;
 if inserted>0 then update public.ly_n6_backup_business_manifest set restore_count=restore_count+1,last_restore_at=now(),last_restore_actor=p_actor where id=mid and org_id=p_org;end if;
 return jsonb_build_object('restore_allowed',true,'restored',inserted,'existing',existing_count,'collections',per_table,'notifications_replayed',false);
exception when others then
 -- PL/pgSQL exception block rolls back every write and local setting of the failed attempt.
 return null;
end $f$;
revoke all on function public.ly_n6_backup_business_restore(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_n6_backup_business_restore(uuid,uuid,uuid,text,jsonb) to service_role;

-- CAP35 N4 private storage recovery: metadata must still authorize the document.

create function public.ly_n6_backup_n4_documents(p_actor uuid,p_org uuid,p_device uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare items jsonb;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_bill_active(p_org) or not exists(select 1 from public.ly_auth_accounts where id=p_actor and org_id=p_org and role_code='owner') then return null;end if;
 select coalesce(jsonb_agg(to_jsonb(m) order by m.kind,m.id),'[]'::jsonb) into items from (
 select 'unit_photo'::text kind,p.id,p.org_id,p.uploaded_by,'unit-photo-'||p.unit_id::text as storage_scope,p.mime,p.byte_count,p.sha256 from public.ly_property_unit_photo p join public.ly_property_unit u on u.id=p.unit_id and u.org_id=p.org_id where p.org_id=p_org
 union all
 select 'expense_proof',p.id,p.org_id,p.uploaded_by,'expense-proof-'||p.expense_id::text,p.mime,p.byte_count,p.sha256 from public.ly_property_expense_proof p join public.ly_property_charge c on c.id=p.expense_id and c.org_id=p.org_id where p.org_id=p_org
 union all
 select 'declaration_proof',p.id,d.org_id,d.tenant_id,'proof-'||p.declaration_id::text,p.mime,p.byte_count,p.sha256 from public.ly_property_declaration_proof p join public.ly_property_declaration d on d.id=p.declaration_id where d.org_id=p_org
 union all
 select 'contract',p.id,p.org_id,p.uploaded_by,'contract-'||p.lease_id::text,p.mime,p.byte_count,p.sha256 from public.ly_property_contract p join public.ly_property_lease l on l.id=p.lease_id and l.org_id=p.org_id where p.org_id=p_org and not exists(select 1 from public.ly_property_contract_revocation r where r.contract_id=p.id)
 ) m;
 if jsonb_array_length(items)>200 then return null;end if;
 return jsonb_build_object('organization',p_org,'items',items);
end $f$;
revoke all on function public.ly_n6_backup_n4_documents(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.ly_n6_backup_n4_documents(uuid,uuid,uuid) to service_role;

-- CAP36 technical quota: singleton, never part of customer archives. Atomic cross-instance global cap.
create table public.ly_n6_ai_budget(
 id boolean primary key default true check(id),
 day_utc date not null, attempts integer not null check(attempts between 0 and 20),
 last_attempt timestamptz not null
);
alter table public.ly_n6_ai_budget enable row level security;
alter table public.ly_n6_ai_budget force row level security;
revoke all on public.ly_n6_ai_budget from public,anon,authenticated;
grant select,insert,update on public.ly_n6_ai_budget to service_role;
create function public.ly_n6_ai_reserve(p_actor uuid,p_org uuid,p_device uuid)
returns boolean language plpgsql volatile security invoker set search_path=pg_catalog,public as $f$
declare t timestamptz:=clock_timestamp(); d date:=(t at time zone 'UTC')::date; accepted boolean;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_bill_active(p_org) or not exists(select 1 from public.ly_auth_accounts where id=p_actor and org_id=p_org and role_code='owner') then return false;end if;
 insert into public.ly_n6_ai_budget(id,day_utc,attempts,last_attempt) values(true,d,1,t)
 on conflict(id) do update set day_utc=d,attempts=case when ly_n6_ai_budget.day_utc=d then ly_n6_ai_budget.attempts+1 else 1 end,last_attempt=t
 where ly_n6_ai_budget.last_attempt<=t-interval '60 seconds' and (ly_n6_ai_budget.day_utc<d or (ly_n6_ai_budget.day_utc=d and ly_n6_ai_budget.attempts<20))
 returning true into accepted;
 return coalesce(accepted,false);
end $f$;
revoke all on function public.ly_n6_ai_reserve(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.ly_n6_ai_reserve(uuid,uuid,uuid) to service_role;

-- Only scoped counts; no identities, free text, documents or external communications.
create function public.ly_n6_ai_context(p_actor uuid,p_org uuid,p_device uuid,p jsonb)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare start_on date; end_on date; site_filter uuid; n integer; urgent integer; listings integer; quotes integer;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_bill_active(p_org) or not exists(select 1 from public.ly_auth_accounts where id=p_actor and org_id=p_org and role_code='owner') or jsonb_typeof(p) is distinct from 'object' or coalesce(p->>'month','')!~'^[0-9]{4}-(0[1-9]|1[0-2])$' then return null;end if;
 start_on:=(p->>'month'||'-01')::date; end_on:=(start_on+interval '1 month')::date;
 if start_on<date '2000-01-01' or start_on>date '2100-01-01' then return null;end if;
 site_filter:=nullif(p->>'site_id','')::uuid;
 if site_filter is not null and not exists(select 1 from public.ly_auth_sites where id=site_filter and org_id=p_org and active) then return null;end if;
 select count(*),count(*) filter(where r.perceived_urgency in ('urgent','critical')) into n,urgent
 from public.ly_n5_maintenance_request r join public.ly_property_lease l on l.id=r.lease_id and l.org_id=r.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id
 where r.org_id=p_org and (r.created_at at time zone 'Africa/Douala')::date>=start_on and (r.created_at at time zone 'Africa/Douala')::date<end_on and (site_filter is null or u.site_id=site_filter);
 select count(*) into listings from public.ly_n5_listing x join public.ly_property_unit u on u.id=x.unit_id and u.org_id=x.org_id where x.org_id=p_org and x.partner and x.state='draft' and (site_filter is null or u.site_id=site_filter);
 select count(*) into quotes from public.ly_n5_quote q join public.ly_n5_mission m on m.id=q.mission_id join public.ly_n5_maintenance_request r on r.id=m.request_id and r.org_id=m.org_id join public.ly_property_lease l on l.id=r.lease_id and l.org_id=r.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where m.org_id=p_org and q.state='submitted' and q.valid_until>now() and m.state not in ('completed','withdrawn','refused') and (site_filter is null or u.site_id=site_filter);
 return jsonb_build_object('month',p->>'month','maintenance_requests',n,'urgent_requests',urgent,'draft_listings',listings,'submitted_quotes',quotes);
exception when data_exception then return null;
end $f$;
revoke all on function public.ly_n6_ai_context(uuid,uuid,uuid,jsonb) from public,anon,authenticated;
grant execute on function public.ly_n6_ai_context(uuid,uuid,uuid,jsonb) to service_role;

-- Public conversation quota; no raw IP or message persistence.
create table public.ly_n6_market_ai_quota(
 day date not null, ip_key text not null check(ip_key~'^[a-f0-9]{64}$'),
 nonces uuid[] not null check(cardinality(nonces) between 1 and 20),
 provider_nonces uuid[] not null default '{}' check(cardinality(provider_nonces)<=20 and provider_nonces <@ nonces),
 last_message_at timestamptz not null default clock_timestamp(),
 primary key(day,ip_key)
);
alter table public.ly_n6_market_ai_quota enable row level security;
alter table public.ly_n6_market_ai_quota force row level security;
revoke all on public.ly_n6_market_ai_quota from public,anon,authenticated;
grant select,insert,update,delete on public.ly_n6_market_ai_quota to service_role;
create function public.ly_n6_market_ai_take(p_key text,p_nonce uuid)
returns integer language plpgsql volatile security invoker set search_path=pg_catalog,public as $f$
declare t timestamptz:=clock_timestamp(); d date:=(t at time zone 'Africa/Douala')::date; n integer; prior public.ly_n6_market_ai_quota%rowtype;
begin
 if p_key is null or p_key!~'^[a-f0-9]{64}$' or p_nonce is null then return -1;end if;
 delete from public.ly_n6_market_ai_quota where day<d-1;
 -- Serialize a given day's IP quota, including the first concurrent insert.
 perform pg_advisory_xact_lock(hashtextextended('loyable-market-ai:'||d::text||':'||p_key,0));
 select * into prior from public.ly_n6_market_ai_quota where day=d and ip_key=p_key;
 if found then
  if cardinality(prior.nonces)>=20 or p_nonce=any(prior.nonces) then return -1;end if;
  if prior.last_message_at>t-interval '2 seconds' then return -2;end if;
 end if;
 insert into public.ly_n6_market_ai_quota(day,ip_key,nonces,last_message_at) values(d,p_key,array[p_nonce],t)
 on conflict(day,ip_key) do update set nonces=ly_n6_market_ai_quota.nonces||p_nonce,last_message_at=t
 returning cardinality(nonces) into n;
 return 20-n;
end $f$;
revoke all on function public.ly_n6_market_ai_take(text,uuid) from public,anon,authenticated;
grant execute on function public.ly_n6_market_ai_take(text,uuid) to service_role;

-- Same singleton global provider ceiling as authenticated owner assistant.
create function public.ly_n6_market_ai_provider_reserve(p_key text,p_nonce uuid)
returns boolean language plpgsql volatile security invoker set search_path=pg_catalog,public as $f$
declare t timestamptz:=clock_timestamp(); d date:=(t at time zone 'UTC')::date; accepted boolean;
begin
 update public.ly_n6_market_ai_quota set provider_nonces=provider_nonces||p_nonce where day=(t at time zone 'Africa/Douala')::date and ip_key=p_key and p_nonce=any(nonces) and not(p_nonce=any(provider_nonces));
 if not found then return false;end if;
 insert into public.ly_n6_ai_budget(id,day_utc,attempts,last_attempt) values(true,d,1,t)
 on conflict(id) do update set day_utc=d,attempts=case when ly_n6_ai_budget.day_utc=d then ly_n6_ai_budget.attempts+1 else 1 end,last_attempt=t
 where ly_n6_ai_budget.last_attempt<=t-interval '60 seconds' and (ly_n6_ai_budget.day_utc<d or (ly_n6_ai_budget.day_utc=d and ly_n6_ai_budget.attempts<20))
 returning true into accepted;
 return coalesce(accepted,false);
end $f$;
revoke all on function public.ly_n6_market_ai_provider_reserve(text,uuid) from public,anon,authenticated;
grant execute on function public.ly_n6_market_ai_provider_reserve(text,uuid) to service_role;


-- Source 71264df36d23806cc55e46e47427264d3a2126b3: n4/all-acl.sql
-- All LOYABLE private tables and RPCs in the isolated B1-B4 candidate.
-- Tests effective PostgreSQL grants (including inherited PUBLIC privileges), not source strings.
do $matrix$
declare t record; f record; r text; p text; checks integer:=0; failures text[]:='{}';
begin
 for t in select c.oid,c.relname,c.relrowsecurity from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and left(c.relname,3)='ly_' and c.relkind in ('r','p') loop
  checks:=checks+1; if not t.relrowsecurity then failures:=array_append(failures,t.relname||': RLS disabled');end if;
  foreach r in array array['anon','authenticated'] loop
   foreach p in array array['SELECT','INSERT','UPDATE','DELETE','TRUNCATE','REFERENCES','TRIGGER'] loop
    checks:=checks+1; if has_table_privilege(r,t.oid,p) then failures:=array_append(failures,t.relname||':'||r||':'||p);end if;
   end loop;
  end loop;
 end loop;
 for f in select p.oid,p.proname from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,3)='ly_' loop
  foreach r in array array['anon','authenticated'] loop
   checks:=checks+1;if has_function_privilege(r,f.oid,'EXECUTE') then failures:=array_append(failures,f.proname||':'||r||':EXECUTE');end if;
  end loop;
 end loop;
 if checks<100 then raise exception 'B1-B4 ACL inventory unexpectedly small: %',checks;end if;
 raise notice 'LOYABLE_B1_B4_ACL_MATRIX checks=% failures=%',checks,cardinality(failures);
 if cardinality(failures)>0 then raise exception 'ACL violations: %',array_to_string(failures,', ');end if;
end $matrix$;


-- Source 71264df36d23806cc55e46e47427264d3a2126b3: n6/schema-preflight.sql
-- Fail closed before domain tests; no hosted database, no provider traffic.
do $preflight$
declare t record; f record; table_count integer; function_count integer; trigger_count integer; trigger_diff text;
begin
 select count(*) into table_count from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='r' and left(c.relname,6)='ly_n6_';
 select count(*) into function_count from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,6)='ly_n6_';
 select count(*) into trigger_count from pg_trigger trg join pg_proc p on p.oid=trg.tgfoid join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,6)='ly_n6_' and not trg.tgisinternal;
 if table_count<>28 or function_count<>56 or trigger_count<>39 then raise exception 'N6 inventory mismatch tables %, functions %, triggers %',table_count,function_count,trigger_count;end if;
 -- Explicit reviewed inventory; event bitmask 5=AFTER ROW INSERT, 17=UPDATE, 21=INSERT OR UPDATE.
 with expected(rel,trg,fn,event_mask,enabled) as (values
  ('ly_property_declaration','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_payment','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_receipt','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_quittance','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_declaration_decision','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_contract','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_deposit','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_advance','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_rebill','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_lease_request','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_lease_request_decision','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_reminder_delivery','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_property_mail_sent','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_bill_reminder','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_associate_notice','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_manager_task','ly_n6_notify','ly_n6_business_event',5,'O'),
  ('ly_bill_subscription','ly_n6_notify','ly_n6_business_event',21,'O'),
  ('ly_bill_reward','ly_n6_notify','ly_n6_business_event',21,'O'),
  ('ly_n5_maintenance_request','ly_n6_notify','ly_n6_business_event',21,'O'),
  ('ly_n5_listing','ly_n6_notify','ly_n6_business_event',21,'O'),
  ('ly_auth_tenant_memberships','ly_n6_notify','ly_n6_business_event',21,'O'),
  ('ly_property_lease_renewal','ly_n6_additional_notify','ly_n6_additional_event',5,'O'),
  ('ly_property_lease_close','ly_n6_additional_notify','ly_n6_additional_event',5,'O'),
  ('ly_property_lease_notice','ly_n6_additional_notify','ly_n6_additional_event',5,'O'),
  ('ly_property_advance_refund','ly_n6_additional_notify','ly_n6_additional_event',5,'O'),
  ('ly_property_advance_allocation','ly_n6_additional_notify','ly_n6_additional_event',5,'O'),
  ('ly_auth_audit','ly_n6_additional_notify','ly_n6_additional_event',5,'O'),
  ('ly_n5_message','ly_n6_additional_notify','ly_n6_additional_event',5,'O'),
  ('ly_property_mail_attempt','ly_n6_additional_notify','ly_n6_additional_event',21,'O'),
  ('ly_n5_quote','ly_n6_additional_notify','ly_n6_additional_event',21,'O'),
  ('ly_n5_mission','ly_n6_additional_notify','ly_n6_additional_event',21,'O'),
  ('ly_manager_grant','ly_n6_additional_notify','ly_n6_additional_event',21,'O'),
  ('ly_n5_camera_grant','ly_n6_additional_notify','ly_n6_additional_event',21,'O'),
  ('ly_n5_listing','ly_n6_additional_notify','ly_n6_additional_event',21,'O'),
  ('ly_n5_mission','ly_n6_mission_outbox_trigger','ly_n6_mission_event',17,'O'),
  ('ly_n6_ticket','ly_n6_ticket_sync','ly_n6_external_event',21,'O'),
  ('ly_n6_ticket_message','ly_n6_ticket_message_sync','ly_n6_external_event',5,'O'),
  ('ly_n5_message','ly_n6_provider_message_sync','ly_n6_external_event',5,'O'),
  ('ly_n5_message_read','ly_n6_provider_read_sync','ly_n6_external_event',21,'O')
 ), actual as (
  select c.relname::text,trg.tgname::text,p.proname::text,trg.tgtype::integer,trg.tgenabled::text
  from pg_trigger trg join pg_proc p on p.oid=trg.tgfoid join pg_namespace n on n.oid=p.pronamespace join pg_class c on c.oid=trg.tgrelid join pg_namespace rel_ns on rel_ns.oid=c.relnamespace
  where n.nspname='public' and rel_ns.nspname='public' and left(p.proname,6)='ly_n6_' and not trg.tgisinternal
 ), differences as (
  select 'missing' as direction,d.* from (select * from expected except select * from actual) d
  union all
  select 'unexpected' as direction,d.* from (select * from actual except select * from expected) d
 )
 select string_agg(concat_ws('/',direction,rel,trg,fn,event_mask,enabled),'; ' order by direction,rel,trg) into trigger_diff from differences;
 if trigger_diff is not null then raise exception 'N6 trigger identity mismatch %',trigger_diff;end if;
 for t in select c.oid,c.relname,c.relrowsecurity,c.relforcerowsecurity from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='r' and left(c.relname,6)='ly_n6_' loop
  if not t.relrowsecurity or not t.relforcerowsecurity or has_table_privilege('anon',t.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER') or has_table_privilege('authenticated',t.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER') or not has_table_privilege('service_role',t.oid,'SELECT') then raise exception 'N6 table boundary %',t.relname;end if;
 end loop;
 for f in select p.oid,p.proname,p.prosecdef from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,6)='ly_n6_' loop
  if f.prosecdef or has_function_privilege('anon',f.oid,'EXECUTE') or has_function_privilege('authenticated',f.oid,'EXECUTE') or not has_function_privilege('service_role',f.oid,'EXECUTE') then raise exception 'N6 RPC boundary %',f.proname;end if;
 end loop;
 raise notice 'LOYABLE_N6_SCHEMA_PREFLIGHT_PASS tables=% functions=% triggers=%',table_count,function_count,trigger_count;
end $preflight$;
