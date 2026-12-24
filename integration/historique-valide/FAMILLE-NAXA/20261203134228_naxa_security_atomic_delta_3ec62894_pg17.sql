-- Authorized hosted SECURITY delta, source digest 4865c9ade20c96e5bc020bb636ffe9b50169b23eefc86f10590ec7bea2e77e88; Supabase PG17 role-owner adaptation.
BEGIN;
SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '120s';
SELECT pg_advisory_xact_lock(hashtext('naxa-security-delta-rehearsal'));
DO $baseline$
BEGIN
 IF (SELECT array_agg(c.relname::text ORDER BY c.relname) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='public' AND left(c.relname,4)='sec_' AND c.relkind IN ('r','p','v','m')) IS DISTINCT FROM ARRAY['sec_devices', 'sec_incidents', 'sec_memberships', 'sec_organizations', 'sec_site_memberships', 'sec_sites', 'sec_work_orders']::text[]
 OR EXISTS(SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace WHERE n.nspname='public' AND left(p.proname,4)='sec_')
 OR EXISTS(SELECT 1 FROM pg_namespace WHERE nspname='sec_private')
 THEN RAISE EXCEPTION 'SECURITY baseline mismatch; no migration applied'; END IF;
END $baseline$;


DO $live_guard$
BEGIN
 IF current_user<>'postgres' OR EXISTS(SELECT 1 FROM public.sec_organizations) OR EXISTS(SELECT 1 FROM public.sec_sites) OR EXISTS(SELECT 1 FROM public.sec_memberships) OR EXISTS(SELECT 1 FROM pg_roles WHERE left(rolname,4)='sec_') THEN RAISE EXCEPTION 'Live SECURITY baseline changed; abort'; END IF;
 IF (SELECT count(*) FROM pg_policies WHERE schemaname='public' AND left(tablename,4)='sec_')<>9 THEN RAISE EXCEPTION 'Unexpected baseline policies'; END IF;
END $live_guard$;

-- SOURCE docs/naxa-security/contracts/attendance-candidate.sql


create table public.sec_attendance_drafts (
 id uuid primary key default gen_random_uuid(),
 organization_id uuid not null, site_id uuid not null,
 reporter_id uuid not null references auth.users(id), request_id uuid not null unique,
 action text not null check(action in ('arrival','departure','pause_start','pause_end')),
 lat double precision not null check(lat between -90 and 90),
 lon double precision not null check(lon between -180 and 180),
 accuracy_m double precision not null check(accuracy_m>0 and accuracy_m<=100),
 observed_at timestamptz not null,
 source text not null default 'android' check(source in ('android','browser')),
 mock_reported boolean,
 constraint sec_attendance_source_check check ((source='android' and mock_reported is false) or (source='browser' and mock_reported is null)),
 created_at timestamptz not null default now(),
 state text not null default 'pending_review' check(state='pending_review'),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_attendance_drafts enable row level security;
revoke all on public.sec_attendance_drafts from public,anon,authenticated;
grant select on public.sec_attendance_drafts to authenticated;
grant insert(organization_id,site_id,reporter_id,request_id,action,lat,lon,accuracy_m,observed_at,mock_reported,source) on public.sec_attendance_drafts to authenticated;
create policy sec_attendance_read on public.sec_attendance_drafts for select to authenticated using (
 reporter_id=(select auth.uid()) and exists(select 1 from public.sec_sites s where s.id=sec_attendance_drafts.site_id and s.organization_id=sec_attendance_drafts.organization_id)
);
create policy sec_attendance_insert on public.sec_attendance_drafts for insert to authenticated with check (
 reporter_id=(select auth.uid()) and state='pending_review' and observed_at between now()-interval '120 seconds' and now()
 and exists(select 1 from public.sec_sites s where s.id=sec_attendance_drafts.site_id and s.organization_id=sec_attendance_drafts.organization_id)
 and exists(select 1 from public.sec_memberships m where m.organization_id=sec_attendance_drafts.organization_id and m.user_id=(select auth.uid()) and m.role in ('owner','manager','operator') and m.active)
);


-- SOURCE docs/naxa-security/contracts/module-requests-candidate.sql


create table public.sec_module_requests (
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,
 reporter_id uuid not null references auth.users(id),request_id uuid not null unique,
 kind text not null check(kind in ('media','access','alarm','visitor','vehicle','sos','compatibility','assignment','payment','support','notification','language','admin','evidence','backup','partner')),
 payload jsonb not null check(jsonb_typeof(payload)='object' and octet_length(payload::text)<=4096),
 state text not null default 'requested' check(state='requested'),created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create function public.sec_valid_module_request(k text,p jsonb) returns boolean language plpgsql immutable set search_path=pg_catalog as $validate$
declare allowed text[]; d numeric;
begin
 if jsonb_typeof(p) is distinct from 'object' then return false;end if;
 allowed:=case k when 'media' then array['reference','purpose','consent','media'] when 'access' then array['reference','purpose','duration_minutes'] when 'visitor' then array['reference','purpose','duration_minutes'] when 'vehicle' then array['reference','purpose','duration_minutes'] when 'assignment' then array['reference','purpose','duration_minutes'] when 'alarm' then array['reference','kind','detail'] when 'sos' then array['reference','detail'] when 'compatibility' then array['reference','firmware','protocol'] when 'payment' then array['reference','amount_fcfa','channel'] when 'support' then array['category','detail'] when 'notification' then array['channel','preference'] when 'language' then array['locale'] when 'admin' then array['reference','purpose'] when 'evidence' then array['reference','digest'] when 'backup' then array['reference','purpose'] when 'partner' then array['reference','purpose'] else null end;
 if allowed is null or not(p ?& allowed) or exists(select 1 from jsonb_object_keys(p) a(key) where not(a.key=any(allowed))) then return false;end if;
 if exists(select 1 from jsonb_each(p) a where a.key not in ('duration_minutes','amount_fcfa') and (jsonb_typeof(a.value)<>'string' or length(trim(a.value#>>'{}')) not between 1 and 500 or (a.value#>>'{}') ~ '[[:cntrl:]]')) then return false;end if;
 if p ? 'reference' and (p->>'reference') !~ '^[A-Za-z0-9._-]{1,80}$' then return false;end if;
 if p ? 'purpose' and length(p->>'purpose')>120 then return false;end if;
 if p ? 'duration_minutes' then if jsonb_typeof(p->'duration_minutes')<>'number' then return false;end if;d:=(p->>'duration_minutes')::numeric;if d<>trunc(d) or d not between 1 and 1440 then return false;end if;end if;
 if k='media' then return p->>'consent'='yes' and p->>'media' in ('video','audio');end if;
 if k='alarm' then return p->>'kind' in ('intrusion','sabotage','fault');end if;
 if k='compatibility' then return length(p->>'firmware')<=80 and p->>'protocol' in ('onvif','rtsp','vendor_api','other');end if;
 if k='payment' then if jsonb_typeof(p->'amount_fcfa')<>'number' then return false;end if;d:=(p->>'amount_fcfa')::numeric;return d=trunc(d) and d between 1 and 100000000 and p->>'channel' in ('mobile_money','bank');end if;
 if k='support' then return p->>'category' in ('account','technical','billing','privacy','other');end if;
 if k='notification' then return p->>'channel' in ('push','sms','email','whatsapp') and p->>'preference' in ('enabled','disabled');end if;
 if k='language' then return p->>'locale' in ('fr','en','ff-CM');end if;
 if k='evidence' then return p->>'digest' ~ '^[a-f0-9]{64}$';end if;
 return true;
end $validate$;
alter table public.sec_module_requests add constraint sec_module_payload_check check(public.sec_valid_module_request(kind,payload) is true);
revoke all on function public.sec_valid_module_request(text,jsonb) from public,anon;
grant execute on function public.sec_valid_module_request(text,jsonb) to authenticated;
alter table public.sec_module_requests enable row level security;
revoke all on public.sec_module_requests from public,anon,authenticated;
grant select on public.sec_module_requests to authenticated;
grant insert(organization_id,site_id,reporter_id,request_id,kind,payload) on public.sec_module_requests to authenticated;
create policy sec_module_read on public.sec_module_requests for select to authenticated using(reporter_id=(select auth.uid()) and exists(select 1 from public.sec_sites s where s.id=sec_module_requests.site_id and s.organization_id=sec_module_requests.organization_id));
create policy sec_module_insert on public.sec_module_requests for insert to authenticated with check(reporter_id=(select auth.uid()) and state='requested' and exists(select 1 from public.sec_sites s where s.id=sec_module_requests.site_id and s.organization_id=sec_module_requests.organization_id) and exists(select 1 from public.sec_memberships m where m.organization_id=sec_module_requests.organization_id and m.user_id=(select auth.uid()) and m.role in ('owner','manager','operator') and m.active) and (kind not in ('admin','backup','payment','partner') or exists(select 1 from public.sec_memberships m where m.organization_id=sec_module_requests.organization_id and m.user_id=(select auth.uid()) and m.role in ('owner','manager') and m.active)));


-- SOURCE docs/naxa-security/contracts/module-review-candidate.sql


alter table public.sec_module_requests drop constraint sec_module_requests_state_check;
alter table public.sec_module_requests add column reviewed_by uuid references auth.users(id), add column reviewed_at timestamptz, add column review_reason text;
alter table public.sec_module_requests add constraint sec_module_review_state check(
 (state='requested' and reviewed_by is null and reviewed_at is null and review_reason is null)
 or (state in ('reviewed','declined') and reviewed_by is not null and reviewed_by<>reporter_id and reviewed_at is not null and review_reason is not null and length(trim(review_reason)) between 1 and 500)
);
create function public.sec_module_review_queue(p_organization_id uuid,p_site_id uuid) returns setof public.sec_module_requests
language sql stable security definer set search_path=pg_catalog as $queue$
 select r.* from public.sec_module_requests r
 where r.organization_id=p_organization_id and r.site_id=p_site_id
 and r.kind in ('media','access','alarm','visitor','vehicle','compatibility','assignment','partner')
 and r.reporter_id<>auth.uid()
 and exists(select 1 from public.sec_memberships m join public.sec_site_memberships sm on sm.organization_id=m.organization_id and sm.user_id=m.user_id join public.sec_sites s on s.id=sm.site_id and s.organization_id=sm.organization_id join public.sec_organizations o on o.id=s.organization_id
 where m.organization_id=r.organization_id and sm.site_id=r.site_id and m.user_id=auth.uid() and m.role in ('owner','manager') and m.active and sm.active and s.active and o.active)
 order by r.created_at desc,r.id limit 100;
$queue$;
create function public.sec_review_module_request(p_request_id uuid,p_organization_id uuid,p_site_id uuid,p_decision text,p_reason text)
returns jsonb language plpgsql security definer set search_path=pg_catalog as $review$
declare r public.sec_module_requests%rowtype;
begin
 if auth.uid() is null or p_decision is null or p_decision not in ('reviewed','declined') or p_reason is null or length(trim(p_reason)) not between 1 and 500 or p_reason ~ '[[:cntrl:]]' then raise exception 'invalid review' using errcode='22023';end if;
 select q.* into r from public.sec_module_requests q where q.request_id=p_request_id and q.organization_id=p_organization_id and q.site_id=p_site_id
 and q.kind in ('media','access','alarm','visitor','vehicle','compatibility','assignment','partner') and q.reporter_id<>auth.uid()
 and exists(select 1 from public.sec_memberships m join public.sec_site_memberships sm on sm.organization_id=m.organization_id and sm.user_id=m.user_id join public.sec_sites s on s.id=sm.site_id and s.organization_id=sm.organization_id join public.sec_organizations o on o.id=s.organization_id
 where m.organization_id=q.organization_id and sm.site_id=q.site_id and m.user_id=auth.uid() and m.role in ('owner','manager') and m.active and sm.active and s.active and o.active)
 for update;
 if not found then raise exception 'review denied' using errcode='42501';end if;
 if r.state='requested' then update public.sec_module_requests set state=p_decision,reviewed_by=auth.uid(),reviewed_at=now(),review_reason=trim(p_reason) where id=r.id returning * into r;
 elsif r.state<>p_decision or r.reviewed_by<>auth.uid() or r.review_reason<>trim(p_reason) then raise exception 'review already recorded' using errcode='23505';end if;
 return to_jsonb(r);
end $review$;
revoke all on function public.sec_module_review_queue(uuid,uuid),public.sec_review_module_request(uuid,uuid,uuid,text,text) from public,anon;
grant execute on function public.sec_module_review_queue(uuid,uuid),public.sec_review_module_request(uuid,uuid,uuid,text,text) to authenticated;


-- SOURCE docs/naxa-security/contracts/service-execution-candidate.sql


create schema if not exists sec_private;
revoke all on schema sec_private from public,anon,authenticated;
create table public.sec_preferences(
 organization_id uuid not null,site_id uuid not null,user_id uuid not null references auth.users(id),
 key text not null check(key in ('locale','push','sms','email','whatsapp')),
 value text not null,updated_at timestamptz not null default now(),
 primary key(organization_id,site_id,user_id,key),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id),
 check((key='locale' and value in ('fr','en','ff-CM')) or (key<>'locale' and value in ('enabled','disabled')))
);
create table public.sec_service_register(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,
 request_id uuid not null unique references public.sec_module_requests(request_id),reporter_id uuid not null references auth.users(id),
 reviewer_id uuid not null references auth.users(id),kind text not null check(kind in ('visitor','vehicle','assignment','partner','compatibility')),
 reference text not null,details jsonb not null,recorded_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id),check(reporter_id<>reviewer_id)
);
create table public.sec_inbox(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,user_id uuid not null references auth.users(id),
 request_id uuid not null references public.sec_module_requests(request_id),event_type text not null check(event_type in ('request_received','review_recorded')),
 created_at timestamptz not null default now(),read_at timestamptz,
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id),
 unique(request_id,event_type)
);
create table public.sec_support_messages(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,
 request_id uuid not null references public.sec_module_requests(request_id),author_id uuid not null references auth.users(id),
 body text not null check(length(trim(body)) between 1 and 500 and body !~ '[[:cntrl:]]'),created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create table public.sec_payment_receipts(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,
 channel text not null check(channel in ('mobile_money','bank')),reference text not null check(reference ~ '^[A-Za-z0-9._-]{1,80}$'),
 amount_fcfa bigint not null check(amount_fcfa>0),provider_confirmed_at timestamptz not null,
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id),unique(channel,reference)
);
create table public.sec_device_observations(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,device_id uuid not null,
 observed_at timestamptz not null,status text not null check(status in ('online','offline','fault')),
 metric text check(metric in ('temperature','humidity','water','co','gas')),value double precision,
 source_event_id uuid not null unique,received_at timestamptz not null default now(),
 foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id),
 check((metric is null and value is null) or (metric is not null and value is not null and value between -1000000 and 1000000)),
 check(metric is distinct from 'humidity' or value between 0 and 100),
 check(observed_at<=received_at)
);
create index sec_device_observations_scope on public.sec_device_observations(organization_id,site_id,device_id,observed_at desc);
create index sec_inbox_scope on public.sec_inbox(organization_id,site_id,user_id,created_at desc);
-- Server-owned effects. Only validated and RLS-authorized requests can reach these triggers.
create function sec_private.apply_request_effects() returns trigger language plpgsql security definer set search_path=pg_catalog as $effect$
begin
 if TG_OP='INSERT' then
  if new.kind='language' or new.kind='notification' then
   insert into public.sec_preferences(organization_id,site_id,user_id,key,value) values(new.organization_id,new.site_id,new.reporter_id,
    case when new.kind='language' then 'locale' else new.payload->>'channel' end,
    case when new.kind='language' then new.payload->>'locale' else new.payload->>'preference' end)
   on conflict(organization_id,site_id,user_id,key) do update set value=excluded.value,updated_at=now();
  end if;
  if new.kind='alarm' then
   insert into public.sec_incidents(organization_id,site_id,subject,priority,state,reporter_id,request_id)
   values(new.organization_id,new.site_id,new.payload->>'detail','P2','new',new.reporter_id,new.request_id);
  end if;
  if new.kind='support' then
   insert into public.sec_support_messages(organization_id,site_id,request_id,author_id,body)
   values(new.organization_id,new.site_id,new.request_id,new.reporter_id,new.payload->>'detail');
  end if;
  insert into public.sec_inbox(organization_id,site_id,user_id,request_id,event_type) values(new.organization_id,new.site_id,new.reporter_id,new.request_id,'request_received');
 elsif old.state='requested' and new.state in ('reviewed','declined') then
  if new.state='reviewed' and new.kind in ('visitor','vehicle','assignment','partner','compatibility') then
   insert into public.sec_service_register(organization_id,site_id,request_id,reporter_id,reviewer_id,kind,reference,details)
   values(new.organization_id,new.site_id,new.request_id,new.reporter_id,new.reviewed_by,new.kind,new.payload->>'reference',new.payload);
  end if;
  insert into public.sec_inbox(organization_id,site_id,user_id,request_id,event_type) values(new.organization_id,new.site_id,new.reporter_id,new.request_id,'review_recorded');
 end if;
 return new;
end $effect$;
revoke all on function sec_private.apply_request_effects() from public,anon,authenticated;
create trigger sec_request_effects after insert or update of state on public.sec_module_requests for each row execute function sec_private.apply_request_effects();
-- RLS and explicit grants. Provider receipts / telemetry are never writable by clients.
alter table public.sec_preferences enable row level security;
revoke all on public.sec_preferences from public,anon,authenticated;
grant select on public.sec_preferences to authenticated;
alter table public.sec_service_register enable row level security;
revoke all on public.sec_service_register from public,anon,authenticated;
grant select on public.sec_service_register to authenticated;
alter table public.sec_inbox enable row level security;
revoke all on public.sec_inbox from public,anon,authenticated;
grant select on public.sec_inbox to authenticated;
alter table public.sec_support_messages enable row level security;
revoke all on public.sec_support_messages from public,anon,authenticated;
grant select on public.sec_support_messages to authenticated;
alter table public.sec_payment_receipts enable row level security;
revoke all on public.sec_payment_receipts from public,anon,authenticated;
grant select on public.sec_payment_receipts to authenticated;
alter table public.sec_device_observations enable row level security;
revoke all on public.sec_device_observations from public,anon,authenticated;
grant select on public.sec_device_observations to authenticated;
create policy sec_preference_read on public.sec_preferences for select to authenticated using(user_id=(select auth.uid()) and exists(select 1 from public.sec_sites s where s.id=sec_preferences.site_id and s.organization_id=sec_preferences.organization_id));
create policy sec_register_read on public.sec_service_register for select to authenticated using(exists(select 1 from public.sec_sites s where s.id=sec_service_register.site_id and s.organization_id=sec_service_register.organization_id) and (reporter_id=(select auth.uid()) or exists(select 1 from public.sec_memberships m where m.organization_id=sec_service_register.organization_id and m.user_id=(select auth.uid()) and m.role in ('owner','manager') and m.active)));
create policy sec_inbox_read on public.sec_inbox for select to authenticated using(user_id=(select auth.uid()) and exists(select 1 from public.sec_sites s where s.id=sec_inbox.site_id and s.organization_id=sec_inbox.organization_id));
-- Client may read its own support thread; no operational manager can read a private ticket.
create policy sec_support_read on public.sec_support_messages for select to authenticated using(exists(select 1 from public.sec_module_requests r where r.request_id=sec_support_messages.request_id and r.organization_id=sec_support_messages.organization_id and r.site_id=sec_support_messages.site_id and r.kind='support' and r.reporter_id=(select auth.uid())));
grant insert(id,organization_id,site_id,request_id,author_id,body) on public.sec_support_messages to authenticated;
create policy sec_support_reply on public.sec_support_messages for insert to authenticated with check(author_id=(select auth.uid()) and exists(select 1 from public.sec_module_requests r where r.request_id=sec_support_messages.request_id and r.organization_id=sec_support_messages.organization_id and r.site_id=sec_support_messages.site_id and r.kind='support' and r.reporter_id=(select auth.uid())));
create policy sec_payment_read on public.sec_payment_receipts for select to authenticated using(exists(select 1 from public.sec_sites s where s.id=sec_payment_receipts.site_id and s.organization_id=sec_payment_receipts.organization_id) and exists(select 1 from public.sec_memberships m where m.organization_id=sec_payment_receipts.organization_id and m.user_id=(select auth.uid()) and m.role in ('owner','manager') and m.active));
create policy sec_observation_read on public.sec_device_observations for select to authenticated using(exists(select 1 from public.sec_sites s where s.id=sec_device_observations.site_id and s.organization_id=sec_device_observations.organization_id));
-- Read acknowledgement uses server time only, not an arbitrary timestamp supplied by a client.
create function sec_private.read_inbox(p_id uuid,p_org uuid,p_site uuid) returns jsonb language plpgsql security definer set search_path=pg_catalog as $ack$
declare row public.sec_inbox%rowtype;
begin
 update public.sec_inbox i set read_at=coalesce(i.read_at,now()) where i.id=p_id and i.organization_id=p_org and i.site_id=p_site and i.user_id=auth.uid()
 and exists(select 1 from public.sec_memberships m join public.sec_site_memberships sm on sm.organization_id=m.organization_id and sm.user_id=m.user_id join public.sec_sites s on s.id=sm.site_id and s.organization_id=sm.organization_id join public.sec_organizations o on o.id=s.organization_id where m.organization_id=i.organization_id and sm.site_id=i.site_id and m.user_id=auth.uid() and m.active and sm.active and s.active and o.active) returning * into row;
 if not found then raise exception 'inbox denied' using errcode='42501';end if;
 return to_jsonb(row);
end $ack$;
revoke all on function sec_private.read_inbox(uuid,uuid,uuid) from public,anon,authenticated;
grant usage on schema sec_private to authenticated;
grant execute on function sec_private.read_inbox(uuid,uuid,uuid) to authenticated;
create function public.sec_read_inbox(p_id uuid,p_org uuid,p_site uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $rpc$select sec_private.read_inbox(p_id,p_org,p_site)$rpc$;
revoke all on function public.sec_read_inbox(uuid,uuid,uuid) from public,anon;
grant execute on function public.sec_read_inbox(uuid,uuid,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/integration-boundary-candidate.sql


create table public.sec_media_grants(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,device_id uuid not null,
 user_id uuid not null references auth.users(id),media text not null check(media in ('video','audio')),
 playback_url text not null check(playback_url like 'https://%' and length(playback_url)<=2048),
 created_at timestamptz not null default now(),expires_at timestamptz not null,revoked_at timestamptz,
 foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id),
 check(expires_at>created_at and expires_at<=created_at+interval '5 minutes')
);
alter table public.sec_media_grants enable row level security;
revoke all on public.sec_media_grants from public,anon,authenticated;
grant select on public.sec_media_grants to authenticated;
create policy sec_media_grant_self on public.sec_media_grants for select to authenticated using(
 user_id=(select auth.uid()) and revoked_at is null and expires_at>now()
 and exists(select 1 from public.sec_sites s where s.id=sec_media_grants.site_id and s.organization_id=sec_media_grants.organization_id)
 and exists(select 1 from public.sec_memberships m where m.organization_id=sec_media_grants.organization_id and m.user_id=(select auth.uid()) and m.role in ('owner','manager','operator') and m.active)
);
-- Read-only reconciliation: exact match of site, channel, reference and amount, never initiates funds movement.
create view public.sec_payment_reconciliation with (security_invoker=true) as
 select q.request_id,q.organization_id,q.site_id,q.reporter_id,
 case when p.id is null then 'unmatched' when p.amount_fcfa=(q.payload->>'amount_fcfa')::bigint then 'matched' else 'amount_mismatch' end as reconciliation_state,
 p.provider_confirmed_at
 from public.sec_module_requests q left join public.sec_payment_receipts p on p.organization_id=q.organization_id and p.site_id=q.site_id and p.channel=q.payload->>'channel' and p.reference=q.payload->>'reference'
 where q.kind='payment';
revoke all on public.sec_payment_reconciliation from public,anon,authenticated;
grant select on public.sec_payment_reconciliation to authenticated;


-- SOURCE docs/naxa-security/contracts/field-operations-candidate.sql


create function sec_private.field_role(p_org uuid,p_site uuid) returns text language sql stable security definer set search_path=pg_catalog as $role$
 select m.role from public.sec_memberships m
 join public.sec_site_memberships sm on sm.organization_id=m.organization_id and sm.user_id=m.user_id
 join public.sec_sites s on s.organization_id=sm.organization_id and s.id=sm.site_id
 join public.sec_organizations o on o.id=s.organization_id
 where m.user_id=auth.uid() and m.organization_id=p_org and sm.site_id=p_site and m.active and sm.active and s.active and o.active
$role$;
revoke all on function sec_private.field_role(uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.field_role(uuid,uuid) to authenticated;
alter table public.sec_attendance_drafts drop constraint sec_attendance_drafts_state_check;
alter table public.sec_attendance_drafts add constraint sec_attendance_review_state check(state in ('pending_review','reviewed','rejected'));
create table public.sec_patrols(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,
 agent_id uuid not null references auth.users(id),created_by uuid not null references auth.users(id),
 label text not null check(length(trim(label)) between 1 and 120),starts_at timestamptz,ends_at timestamptz,check((starts_at is null and ends_at is null) or (starts_at is not null and ends_at is not null and ends_at>starts_at and ends_at-starts_at<=interval '24 hours')),checkpoints text[] not null check(cardinality(checkpoints) between 1 and 30),
 state text not null default 'planned' check(state in ('planned','running','submitted','reviewed','cancelled')),
 created_at timestamptz not null default now(),started_at timestamptz,submitted_at timestamptz,reviewed_at timestamptz,reviewed_by uuid references auth.users(id),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create table public.sec_patrol_checks(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,
 patrol_id uuid not null references public.sec_patrols(id),checkpoint_index integer not null check(checkpoint_index between 1 and 30),
 agent_id uuid not null references auth.users(id),note text not null check(length(trim(note)) between 1 and 500),
 created_at timestamptz not null default now(),unique(patrol_id,checkpoint_index),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_service_register add column cancelled_at timestamptz,add column cancelled_by uuid references auth.users(id),add constraint sec_register_cancel_pair check((cancelled_at is null)=(cancelled_by is null));
create table public.sec_passage_logs(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,
 register_id uuid not null references public.sec_service_register(id),actor_id uuid not null references auth.users(id),
 direction text not null check(direction in ('entry','exit')),sequence bigint generated always as identity,created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create table public.sec_internal_safety(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,
 reporter_id uuid not null references auth.users(id),detail text not null check(length(trim(detail)) between 1 and 500),
 state text not null default 'reported' check(state in ('reported','acknowledged','closed')),
 created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create table public.sec_field_events(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,actor_id uuid not null references auth.users(id),
 operation text not null,target_id uuid,detail jsonb not null,result jsonb not null,created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_patrols enable row level security;
revoke all on public.sec_patrols from public,anon,authenticated;
grant select on public.sec_patrols to authenticated;
alter table public.sec_patrol_checks enable row level security;
revoke all on public.sec_patrol_checks from public,anon,authenticated;
grant select on public.sec_patrol_checks to authenticated;
alter table public.sec_passage_logs enable row level security;
revoke all on public.sec_passage_logs from public,anon,authenticated;
grant select on public.sec_passage_logs to authenticated;
alter table public.sec_internal_safety enable row level security;
revoke all on public.sec_internal_safety from public,anon,authenticated;
grant select on public.sec_internal_safety to authenticated;
alter table public.sec_field_events enable row level security;
revoke all on public.sec_field_events from public,anon,authenticated;
grant select on public.sec_field_events to authenticated;
create policy sec_patrol_read on public.sec_patrols for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (agent_id=auth.uid() and sec_private.field_role(organization_id,site_id)='operator'));
create policy sec_patrol_check_read on public.sec_patrol_checks for select to authenticated using(exists(select 1 from public.sec_patrols p where p.id=patrol_id and p.organization_id=sec_patrol_checks.organization_id and p.site_id=sec_patrol_checks.site_id));
create policy sec_passage_read on public.sec_passage_logs for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager','operator'));
create policy sec_safety_read on public.sec_internal_safety for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (reporter_id=auth.uid() and sec_private.field_role(organization_id,site_id)='operator'));
create policy sec_field_event_read on public.sec_field_events for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (actor_id=auth.uid() and sec_private.field_role(organization_id,site_id)='operator'));
-- Managers can review attendance for their own active site; raw position is never exposed to viewers.
create policy sec_attendance_manager on public.sec_attendance_drafts for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager'));
-- Narrow field commands with server-side state transitions, lock, idempotent receipts and audit.
create function sec_private.field_action(p_org uuid,p_site uuid,p_event uuid,p_operation text,p_target uuid,p_detail jsonb) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $action$
declare role_name text; prior public.sec_field_events%rowtype; receipt jsonb; current_state text; next_state text; reason text; target uuid; agent uuid; points text[]; idx integer; p public.sec_patrols%rowtype; reg public.sec_service_register%rowtype; last_direction text; who uuid; record_id uuid; st timestamptz; en timestamptz;
begin
 role_name:=sec_private.field_role(p_org,p_site);
 if role_name is null or role_name not in ('owner','manager','operator') or auth.uid() is null or p_event is null or jsonb_typeof(p_detail) is distinct from 'object' or octet_length(p_detail::text)>4096 then raise exception 'field denied' using errcode='42501';end if;
 -- Serialize same actor event ID even across concurrent requests.
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,0));
 select * into prior from public.sec_field_events where id=p_event;
 if found then
  if prior.actor_id<>auth.uid() or prior.organization_id<>p_org or prior.site_id<>p_site or prior.operation<>p_operation or prior.target_id is distinct from p_target or prior.detail<>p_detail then raise exception 'event conflict' using errcode='23505';end if;
  return prior.result;
 end if;
 reason:=trim(coalesce(p_detail->>'reason',''));
 if p_operation not in ('patrol_create') and (length(reason) not between 1 and 500 or reason ~ '[[:cntrl:]]') then raise exception 'reason required' using errcode='22023';end if;
 if p_operation in ('incident','work','attendance','patrol_create','patrol_review','patrol_cancel','patrol_replace','safety_ack','safety_close') and role_name not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
 if p_operation in ('incident','work','attendance') then
  if p_detail - 'reason' - 'next' <> '{}'::jsonb then raise exception 'unknown field' using errcode='22023';end if;
  next_state:=p_detail->>'next';
  if p_operation='incident' then
   select state into current_state from public.sec_incidents where id=p_target and organization_id=p_org and site_id=p_site and priority<>'P1' for update;
   if not found then raise exception 'incident unavailable' using errcode='42501';end if;
   if not coalesce((current_state,next_state) in (('new','review'),('review','confirmed'),('confirmed','assigned'),('assigned','in_progress'),('in_progress','resolved'),('resolved','closed'),('closed','reopened'),('reopened','review')),false) then raise exception 'invalid transition' using errcode='22023';end if;
   update public.sec_incidents set state=next_state where id=p_target;
  elsif p_operation='work' then
   select state into current_state from public.sec_work_orders where id=p_target and organization_id=p_org and site_id=p_site for update;
   if not found then raise exception 'work unavailable' using errcode='42501';end if;
   if not coalesce((current_state,next_state) in (('requested','assigned'),('requested','cancelled'),('assigned','in_progress'),('assigned','cancelled'),('in_progress','completed')),false) then raise exception 'invalid transition' using errcode='22023';end if;
   update public.sec_work_orders set state=next_state where id=p_target;
  else
   select state,reporter_id into current_state,who from public.sec_attendance_drafts where id=p_target and organization_id=p_org and site_id=p_site for update;
   if not found or who=auth.uid() then raise exception 'attendance review denied' using errcode='42501';end if;
   if current_state<>'pending_review' or next_state is null or next_state not in ('reviewed','rejected') then raise exception 'invalid review' using errcode='22023';end if;
   update public.sec_attendance_drafts set state=next_state where id=p_target;
  end if;
  receipt:=jsonb_build_object('target_id',p_target,'state',next_state);
 elsif p_operation='patrol_create' then
  if p_target is not null or p_detail-'label'-'agent_id'-'checkpoints'-'starts_at'-'ends_at'<>'{}'::jsonb or jsonb_typeof(p_detail->'checkpoints') is distinct from 'array' then raise exception 'invalid patrol' using errcode='22023';end if;
  agent:=(p_detail->>'agent_id')::uuid;
  if not exists(select 1 from public.sec_site_memberships sm join public.sec_memberships m using(organization_id,user_id) where sm.organization_id=p_org and sm.site_id=p_site and sm.user_id=agent and sm.active and m.active and m.role in ('owner','manager','operator')) then raise exception 'agent unavailable' using errcode='42501';end if;
  select array_agg(trim(value)) into points from jsonb_array_elements_text(p_detail->'checkpoints');
  if coalesce(cardinality(points),0) not between 1 and 30 or exists(select 1 from unnest(points) t(v) where length(v) not between 1 and 120 or v ~ '[[:cntrl:]]') or (select count(distinct v) from unnest(points) t(v))<>cardinality(points) then raise exception 'invalid checkpoints' using errcode='22023';end if;
  st:=(p_detail->>'starts_at')::timestamptz;en:=(p_detail->>'ends_at')::timestamptz;
  if (st is null)<>(en is null) or (st is not null and (st<now()-interval '1 minute' or en<=st or en-st>interval '24 hours')) then raise exception 'invalid patrol window' using errcode='22023';end if;
  insert into public.sec_patrols(organization_id,site_id,agent_id,created_by,label,checkpoints,starts_at,ends_at) values(p_org,p_site,agent,auth.uid(),trim(p_detail->>'label'),points,st,en) returning id into target;
  receipt:=jsonb_build_object('target_id',target,'state','planned');
 elsif p_operation='patrol_replace' then
  if p_detail-'reason'-'agent_id'<>'{}'::jsonb then raise exception 'invalid replacement' using errcode='22023';end if;
  select * into p from public.sec_patrols where id=p_target and organization_id=p_org and site_id=p_site for update;
  if not found then raise exception 'patrol denied' using errcode='42501';end if;
  agent:=(p_detail->>'agent_id')::uuid;
  if p.state<>'planned' or (p.ends_at is not null and p.ends_at<=now()) or agent=p.agent_id or not exists(select 1 from public.sec_site_memberships sm join public.sec_memberships m using(organization_id,user_id) where sm.organization_id=p_org and sm.site_id=p_site and sm.user_id=agent and sm.active and m.active and m.role in ('owner','manager','operator')) then raise exception 'invalid replacement' using errcode='22023';end if;
  update public.sec_patrols set agent_id=agent where id=p.id;
  receipt:=jsonb_build_object('target_id',p.id,'state','planned','previous_agent_id',p.agent_id,'agent_id',agent);
 elsif p_operation='patrol_anomaly' then
  if p_detail-'reason'<>'{}'::jsonb then raise exception 'invalid anomaly' using errcode='22023';end if;
  select * into p from public.sec_patrols where id=p_target and organization_id=p_org and site_id=p_site for update;
  if not found or (role_name='operator' and p.agent_id<>auth.uid()) then raise exception 'patrol denied' using errcode='42501';end if;
  if p.state not in ('planned','running','submitted') then raise exception 'patrol closed' using errcode='22023';end if;
  receipt:=jsonb_build_object('target_id',p.id,'state',p.state,'anomaly_recorded',true);
 elsif p_operation in ('patrol_start','patrol_check','patrol_submit','patrol_review','patrol_cancel') then
  if p_detail-'reason'-(case when p_operation='patrol_check' then 'index' else 'reason' end)<>'{}'::jsonb then raise exception 'unknown field' using errcode='22023';end if;
  select * into p from public.sec_patrols where id=p_target and organization_id=p_org and site_id=p_site for update;
  if not found then raise exception 'patrol denied' using errcode='42501';end if;
  if p_operation in ('patrol_start','patrol_check','patrol_submit') and p.agent_id<>auth.uid() then raise exception 'agent required' using errcode='42501';end if;
  if p_operation='patrol_start' and p.state='planned' and (p.starts_at is null or now()>=p.starts_at and now()<p.ends_at) then next_state:='running';
  elsif p_operation='patrol_check' and p.state='running' then
   idx:=(p_detail->>'index')::integer;
   if idx is null or idx<1 or idx>cardinality(p.checkpoints) or idx<>(select count(*)+1 from public.sec_patrol_checks where patrol_id=p.id) then raise exception 'checkpoint order' using errcode='22023';end if;
   insert into public.sec_patrol_checks(organization_id,site_id,patrol_id,checkpoint_index,agent_id,note) values(p_org,p_site,p.id,idx,auth.uid(),reason);
   next_state:='running';
  elsif p_operation='patrol_submit' and p.state='running' and (select count(*) from public.sec_patrol_checks where patrol_id=p.id)=cardinality(p.checkpoints) then next_state:='submitted';
  elsif p_operation='patrol_review' and p.state='submitted' and p.agent_id<>auth.uid() then next_state:='reviewed';
  elsif p_operation='patrol_cancel' and p.state in ('planned','running','submitted') then next_state:='cancelled';
  else raise exception 'invalid patrol transition' using errcode='22023';end if;
  update public.sec_patrols set state=next_state,started_at=case when p_operation='patrol_start' then now() else started_at end,submitted_at=case when p_operation='patrol_submit' then now() else submitted_at end,reviewed_at=case when p_operation='patrol_review' then now() else reviewed_at end,reviewed_by=case when p_operation='patrol_review' then auth.uid() else reviewed_by end where id=p.id;
  receipt:=jsonb_build_object('target_id',p.id,'state',next_state,'manual_checkpoints_only',true,'late',p.ends_at is not null and now()>p.ends_at);
 elsif p_operation='passage' then
  if p_detail-'reason'-'direction'<>'{}'::jsonb then raise exception 'unknown field' using errcode='22023';end if;
  select * into reg from public.sec_service_register where id=p_target and organization_id=p_org and site_id=p_site and kind in ('visitor','vehicle') for update;
  if not found then raise exception 'register unavailable' using errcode='42501';end if;
  next_state:=p_detail->>'direction';
  select direction into last_direction from public.sec_passage_logs where register_id=reg.id order by sequence desc limit 1;
  if next_state is null or next_state not in ('entry','exit') or (next_state='entry' and last_direction is not distinct from 'entry') or (next_state='exit' and last_direction is distinct from 'entry') then raise exception 'invalid passage sequence' using errcode='22023';end if;
  if next_state='entry' and (reg.cancelled_at is not null or now()>reg.recorded_at+make_interval(mins=>(reg.details->>'duration_minutes')::integer)) then raise exception 'visit period expired' using errcode='22023';end if;
  insert into public.sec_passage_logs(organization_id,site_id,register_id,actor_id,direction) values(p_org,p_site,reg.id,auth.uid(),next_state) returning id into record_id;
  receipt:=jsonb_build_object('target_id',reg.id,'state',next_state,'record_id',record_id,'physical_access',false);
 elsif p_operation='safety_report' then
  if p_target is not null or p_detail-'reason'<>'{}'::jsonb then raise exception 'invalid safety report' using errcode='22023';end if;
  insert into public.sec_internal_safety(organization_id,site_id,reporter_id,detail) values(p_org,p_site,auth.uid(),reason) returning id into target;
  receipt:=jsonb_build_object('target_id',target,'state','reported','external_dispatch',false);
 elsif p_operation in ('safety_ack','safety_close') then
  if p_detail-'reason'<>'{}'::jsonb then raise exception 'unknown field' using errcode='22023';end if;
  select state,reporter_id into current_state,who from public.sec_internal_safety where id=p_target and organization_id=p_org and site_id=p_site for update;
  if not found or who=auth.uid() then raise exception 'review denied' using errcode='42501';end if;
  if p_operation='safety_ack' and current_state='reported' then next_state:='acknowledged';
  elsif p_operation='safety_close' and current_state='acknowledged' then next_state:='closed';
  else raise exception 'invalid safety transition' using errcode='22023';end if;
  update public.sec_internal_safety set state=next_state where id=p_target;
  receipt:=jsonb_build_object('target_id',p_target,'state',next_state,'external_dispatch',false);
 else raise exception 'unsupported operation' using errcode='22023';end if;
 receipt:=receipt||jsonb_build_object('event_id',p_event,'organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_operation);
 insert into public.sec_field_events(id,organization_id,site_id,actor_id,operation,target_id,detail,result) values(p_event,p_org,p_site,auth.uid(),p_operation,p_target,p_detail,receipt);
 return receipt;
end $action$;
revoke all on function sec_private.field_action(uuid,uuid,uuid,text,uuid,jsonb) from public,anon,authenticated;
grant execute on function sec_private.field_action(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;
create function public.sec_field_action(p_org uuid,p_site uuid,p_event uuid,p_operation text,p_target uuid,p_detail jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $rpc$select sec_private.field_action(p_org,p_site,p_event,p_operation,p_target,p_detail)$rpc$;
revoke all on function public.sec_field_action(uuid,uuid,uuid,text,uuid,jsonb) from public,anon;
grant execute on function public.sec_field_action(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;


-- SOURCE docs/naxa-security/contracts/gateway-ingest-candidate.sql


create role sec_gateway_ingest nologin;
grant usage on schema sec_private to sec_gateway_ingest;
create table sec_private.gateway_bindings(
 gateway_id uuid not null,organization_id uuid not null,site_id uuid not null,device_id uuid not null,enabled boolean not null default true,
 primary key(gateway_id,device_id),
 foreign key(organization_id,site_id,gateway_id) references public.sec_devices(organization_id,site_id,id),
 foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id)
);
create table sec_private.telemetry_thresholds(
 organization_id uuid not null,site_id uuid not null,device_id uuid not null,metric text not null check(metric in ('temperature','humidity','water','co','gas')),
 upper_limit double precision not null check(upper_limit between -1000000 and 1000000),
 primary key(organization_id,site_id,device_id,metric),
 foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id),
 check(metric<>'humidity' or upper_limit between 0 and 100),check(metric='temperature' or upper_limit>=0)
);
create table sec_private.gateway_receipts(
 event_id uuid primary key,gateway_id uuid not null,organization_id uuid not null,site_id uuid not null,device_id uuid not null,payload jsonb not null,receipt jsonb not null
);
revoke all on sec_private.gateway_bindings,sec_private.telemetry_thresholds,sec_private.gateway_receipts from public,anon,authenticated,sec_gateway_ingest;
create table public.sec_observation_alerts(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,device_id uuid not null,
 event_id uuid not null references public.sec_device_observations(source_event_id),kind text not null check(kind in ('device_fault','device_offline','threshold_exceeded')),
 observed_at timestamptz not null,created_at timestamptz not null default now(),
 unique(event_id,kind),foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id)
);
alter table public.sec_observation_alerts enable row level security;
revoke all on public.sec_observation_alerts from public,anon,authenticated,sec_gateway_ingest;
grant select on public.sec_observation_alerts to authenticated;
create policy sec_observation_alert_read on public.sec_observation_alerts for select to authenticated using(exists(select 1 from public.sec_sites s where s.id=sec_observation_alerts.site_id and s.organization_id=sec_observation_alerts.organization_id));
create function sec_private.ingest_observation(p_gateway uuid,p_org uuid,p_site uuid,p_device uuid,p_event uuid,p_observed timestamptz,p_status text,p_metric text,p_value double precision) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $ingest$
declare b sec_private.gateway_bindings%rowtype;old sec_private.gateway_receipts%rowtype;payload jsonb;receipt jsonb;lim double precision;warnings integer:=0;obs uuid;
begin
 -- No user JWT, no client writes. Gateway authentication/secret management belongs to the trusted transport.
 if p_event is null or p_observed is null or p_observed>now() or p_observed<now()-interval '24 hours' or p_status is null or p_status not in ('online','offline','fault')
 or (p_metric is null)<>(p_value is null)
 or (p_metric is not null and (p_metric not in ('temperature','humidity','water','co','gas') or p_value not between -1000000 and 1000000 or (p_metric<>'temperature' and p_value<0) or (p_metric='humidity' and p_value>100))) then raise exception 'invalid telemetry' using errcode='22023';end if;
 select x.* into b from sec_private.gateway_bindings x join public.sec_devices g on g.id=x.gateway_id and g.organization_id=x.organization_id and g.site_id=x.site_id join public.sec_sites s on s.id=x.site_id and s.organization_id=x.organization_id join public.sec_organizations o on o.id=s.organization_id
 where x.gateway_id=p_gateway and x.organization_id=p_org and x.site_id=p_site and x.device_id=p_device and x.enabled and g.kind='gateway' and s.active and o.active;
 if not found then raise exception 'gateway/device denied' using errcode='42501';end if;
 payload:=jsonb_build_object('observed_at',p_observed,'status',p_status,'metric',p_metric,'value',p_value);
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,1));
 select * into old from sec_private.gateway_receipts where event_id=p_event;
 if found then
  if old.gateway_id<>p_gateway or old.organization_id<>p_org or old.site_id<>p_site or old.device_id<>p_device or old.payload<>payload then raise exception 'event conflict' using errcode='23505';end if;return old.receipt;
 end if;
 insert into public.sec_device_observations(organization_id,site_id,device_id,observed_at,status,metric,value,source_event_id) values(p_org,p_site,p_device,p_observed,p_status,p_metric,p_value,p_event) returning id into obs;
 update public.sec_devices set observed_at=p_observed where id=p_device and organization_id=p_org and site_id=p_site and (observed_at is null or observed_at<p_observed);
 -- Warning records are not emergency alarms. Old batches remain historical, never fresh alerts.
 if p_observed>=now()-interval '120 seconds' then
  if p_status in ('offline','fault') then
   insert into public.sec_observation_alerts(organization_id,site_id,device_id,event_id,kind,observed_at) values(p_org,p_site,p_device,p_event,case when p_status='fault' then 'device_fault' else 'device_offline' end,p_observed);warnings:=warnings+1;
  end if;
  if p_metric is not null then
   select upper_limit into lim from sec_private.telemetry_thresholds where organization_id=p_org and site_id=p_site and device_id=p_device and metric=p_metric;
   if found and p_value>lim then insert into public.sec_observation_alerts(organization_id,site_id,device_id,event_id,kind,observed_at) values(p_org,p_site,p_device,p_event,'threshold_exceeded',p_observed);warnings:=warnings+1;end if;
  end if;
 end if;
 receipt:=jsonb_build_object('event_id',p_event,'gateway_id',p_gateway,'organization_id',p_org,'site_id',p_site,'device_id',p_device,'observation_id',obs,'state','recorded','warnings',warnings,'physical_action',false);
 insert into sec_private.gateway_receipts values(p_event,p_gateway,p_org,p_site,p_device,payload,receipt);
 return receipt;
end $ingest$;
revoke all on function sec_private.ingest_observation(uuid,uuid,uuid,uuid,uuid,timestamptz,text,text,double precision) from public,anon,authenticated;
grant execute on function sec_private.ingest_observation(uuid,uuid,uuid,uuid,uuid,timestamptz,text,text,double precision) to sec_gateway_ingest;


-- SOURCE docs/naxa-security/contracts/trust-services-candidate.sql


create table public.sec_site_admin_log(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,
 actor_id uuid not null references auth.users(id),target_id uuid not null references auth.users(id),
 enabled boolean not null,reason text not null,created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create table public.sec_subscriptions(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,
 receipt_id uuid not null unique references public.sec_payment_receipts(id),request_id uuid not null unique references public.sec_module_requests(request_id),
 plan text not null check(plan in ('Essentiel','Business','Professional')),period text not null check(period in ('monthly','annual')),
 starts_at timestamptz not null,ends_at timestamptz not null check(ends_at>starts_at),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create table public.sec_evidence_files(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,owner_id uuid not null references auth.users(id),
 reference text not null check(reference ~ '^[A-Za-z0-9._-]{1,80}$'),
 digest text not null check(digest ~ '^[a-f0-9]{64}$'),size_bytes int not null check(size_bytes between 1 and 262144),
 created_at timestamptz not null default now(),foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create table sec_private.evidence_content(id uuid primary key references public.sec_evidence_files(id),content bytea not null check(octet_length(content) between 1 and 262144));
create table public.sec_preference_snapshots(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,user_id uuid not null references auth.users(id),
 digest text not null,preferences jsonb not null check(jsonb_typeof(preferences)='object'),created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create table public.sec_service_action_log(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,actor_id uuid not null references auth.users(id),
 operation text not null,target_id uuid,detail_hash text not null,receipt jsonb not null,created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_site_admin_log enable row level security;
revoke all on public.sec_site_admin_log from public,anon,authenticated;
grant select on public.sec_site_admin_log to authenticated;
alter table public.sec_subscriptions enable row level security;
revoke all on public.sec_subscriptions from public,anon,authenticated;
grant select on public.sec_subscriptions to authenticated;
alter table public.sec_evidence_files enable row level security;
revoke all on public.sec_evidence_files from public,anon,authenticated;
grant select on public.sec_evidence_files to authenticated;
alter table public.sec_preference_snapshots enable row level security;
revoke all on public.sec_preference_snapshots from public,anon,authenticated;
grant select on public.sec_preference_snapshots to authenticated;
alter table public.sec_service_action_log enable row level security;
revoke all on public.sec_service_action_log from public,anon,authenticated;
grant select on public.sec_service_action_log to authenticated;
revoke all on sec_private.evidence_content from public,anon,authenticated;
create policy sec_admin_log_read on public.sec_site_admin_log for select to authenticated using(sec_private.field_role(organization_id,site_id)='owner');
create policy sec_subscription_read on public.sec_subscriptions for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager'));
create policy sec_evidence_self on public.sec_evidence_files for select to authenticated using(owner_id=auth.uid() and sec_private.field_role(organization_id,site_id) in ('owner','manager','operator'));
create policy sec_snapshot_self on public.sec_preference_snapshots for select to authenticated using(user_id=auth.uid() and sec_private.field_role(organization_id,site_id) in ('owner','manager','operator'));
create policy sec_service_log_self on public.sec_service_action_log for select to authenticated using(actor_id=auth.uid() and sec_private.field_role(organization_id,site_id) in ('owner','manager','operator'));
-- No direct exposure of secrets or private content. Existing members only, never change organization roles.
create function sec_private.site_members(p_org uuid,p_site uuid) returns jsonb language sql stable security definer set search_path=pg_catalog as $q$
 select coalesce(jsonb_agg(jsonb_build_object('user_id',m.user_id,'role',m.role,'site_active',coalesce(sm.active,false)) order by m.user_id),'[]'::jsonb)
 from public.sec_memberships m left join public.sec_site_memberships sm on sm.organization_id=m.organization_id and sm.user_id=m.user_id and sm.site_id=p_site
 where m.organization_id=p_org and m.active and sec_private.field_role(p_org,p_site)='owner'
$q$;
create function sec_private.integration_list(p_org uuid,p_site uuid) returns jsonb language sql stable security definer set search_path=pg_catalog as $q$
 select coalesce(jsonb_agg(jsonb_build_object('gateway_id',b.gateway_id,'device_id',b.device_id,'enabled',b.enabled) order by b.gateway_id,b.device_id),'[]'::jsonb)
 from sec_private.gateway_bindings b where b.organization_id=p_org and b.site_id=p_site and sec_private.field_role(p_org,p_site) in ('owner','manager')
$q$;
create function sec_private.service_action(p_org uuid,p_site uuid,p_event uuid,p_operation text,p_target uuid,p_detail jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $action$
declare r text; prev public.sec_service_action_log%rowtype; h text; out jsonb; q public.sec_module_requests%rowtype; p public.sec_payment_receipts%rowtype; plan_name text; period_name text; price bigint; b bytea; digest_value text; snapshot public.sec_preference_snapshots%rowtype; prefs jsonb; starts timestamptz; ends timestamptz; target_role text; device uuid;
begin
 r:=sec_private.field_role(p_org,p_site);
 if r is null or r not in ('owner','manager','operator') or p_event is null or p_operation is null or jsonb_typeof(p_detail) is distinct from 'object' or octet_length(p_detail::text)>360000 then raise exception 'denied' using errcode='42501';end if;
 if p_operation in ('site_member','subscription','integration_revoke') and r<>'owner' then raise exception 'owner required' using errcode='42501';end if;
 h:=encode(sha256(convert_to(p_detail::text,'UTF8')),'hex');
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,2));
 select * into prev from public.sec_service_action_log where id=p_event;
 if found then
  if prev.organization_id<>p_org or prev.site_id<>p_site or prev.actor_id<>auth.uid() or prev.operation<>p_operation or prev.target_id is distinct from p_target or prev.detail_hash<>h then raise exception 'event conflict' using errcode='23505';end if;
  return prev.receipt;
 end if;
 case p_operation
 when 'site_member' then
  if p_detail-'enabled'-'reason'<>'{}'::jsonb or jsonb_typeof(p_detail->'enabled') is distinct from 'boolean' or length(trim(coalesce(p_detail->>'reason',''))) not between 1 and 500 or p_target=auth.uid() then raise exception 'invalid assignment' using errcode='22023';end if;
  select role into target_role from public.sec_memberships where organization_id=p_org and user_id=p_target and active for update;
  if not found or target_role='owner' then raise exception 'target denied' using errcode='42501';end if;
  insert into public.sec_site_memberships(organization_id,site_id,user_id,active) values(p_org,p_site,p_target,(p_detail->>'enabled')::boolean)
  on conflict(organization_id,site_id,user_id) do update set active=excluded.active;
  insert into public.sec_site_admin_log(organization_id,site_id,actor_id,target_id,enabled,reason) values(p_org,p_site,auth.uid(),p_target,(p_detail->>'enabled')::boolean,trim(p_detail->>'reason'));
  out:=jsonb_build_object('target_id',p_target,'state',case when (p_detail->>'enabled')::boolean then 'assigned' else 'revoked' end);
 when 'subscription' then
  if p_detail-'plan'-'period'<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  plan_name:=p_detail->>'plan';period_name:=p_detail->>'period';
  price:=case plan_name when 'Essentiel' then case period_name when 'monthly' then 5000 when 'annual' then 60000 end when 'Business' then case period_name when 'monthly' then 20000 when 'annual' then 200000 end when 'Professional' then case period_name when 'monthly' then 50000 when 'annual' then 500000 end end;
  if price is null then raise exception 'invalid plan' using errcode='22023';end if;
  select * into q from public.sec_module_requests where request_id=p_target and organization_id=p_org and site_id=p_site and reporter_id=auth.uid() and kind='payment' for update;
  if not found then raise exception 'request denied' using errcode='42501';end if;
  select * into p from public.sec_payment_receipts where organization_id=p_org and site_id=p_site and channel=q.payload->>'channel' and reference=q.payload->>'reference' and amount_fcfa=price and amount_fcfa=(q.payload->>'amount_fcfa')::bigint and provider_confirmed_at<=now() for update;
  if not found then raise exception 'unmatched receipt' using errcode='22023';end if;
  -- One paid timeline per organization; never charge each Business/Professional site separately.
  perform pg_advisory_xact_lock(hashtextextended(p_org::text,3));
  select greatest(now(),coalesce(max(ends_at),now())) into starts from public.sec_subscriptions where organization_id=p_org;
  -- Keep previously paid periods immutable; a different plan starts only at the next boundary.
  ends:=starts+case period_name when 'monthly' then interval '1 month' else interval '1 year' end;
  insert into public.sec_subscriptions(id,organization_id,site_id,receipt_id,request_id,plan,period,starts_at,ends_at) values(p_event,p_org,p_site,p.id,q.request_id,plan_name,period_name,starts,ends);
  out:=jsonb_build_object('target_id',p_target,'state','allocated','plan',plan_name,'starts_at',starts,'ends_at',ends);
 when 'evidence_store' then
  if p_target is not null or p_detail-'reference'-'digest'-'base64'<>'{}'::jsonb or coalesce(p_detail->>'reference','') !~ '^[A-Za-z0-9._-]{1,80}$' or coalesce(p_detail->>'digest','') !~ '^[a-f0-9]{64}$' or coalesce(p_detail->>'base64','') !~ '^[A-Za-z0-9+/]+={0,2}$' then raise exception 'invalid evidence' using errcode='22023';end if;
  b:=decode(p_detail->>'base64','base64');digest_value:=encode(sha256(b),'hex');
  if octet_length(b) not between 1 and 262144 or digest_value<>p_detail->>'digest' then raise exception 'digest mismatch' using errcode='22023';end if;
  insert into public.sec_evidence_files(id,organization_id,site_id,owner_id,reference,digest,size_bytes) values(p_event,p_org,p_site,auth.uid(),p_detail->>'reference',digest_value,octet_length(b));
  insert into sec_private.evidence_content values(p_event,b);
  out:=jsonb_build_object('target_id',p_event,'state','stored','digest',digest_value);
 when 'snapshot_create' then
  if p_target is not null or p_detail<>'{}'::jsonb then raise exception 'invalid snapshot' using errcode='22023';end if;
  select coalesce(jsonb_object_agg(key,value),'{}'::jsonb) into prefs from public.sec_preferences where organization_id=p_org and site_id=p_site and user_id=auth.uid();
  digest_value:=encode(sha256(convert_to(prefs::text,'UTF8')),'hex');
  insert into public.sec_preference_snapshots(id,organization_id,site_id,user_id,digest,preferences) values(p_event,p_org,p_site,auth.uid(),digest_value,prefs);
  out:=jsonb_build_object('target_id',p_event,'state','saved','digest',digest_value);
 when 'snapshot_restore' then
  if p_detail<>'{"confirm":true}'::jsonb then raise exception 'confirmation required' using errcode='22023';end if;
  select * into snapshot from public.sec_preference_snapshots where id=p_target and organization_id=p_org and site_id=p_site and user_id=auth.uid();
  if not found then raise exception 'snapshot denied' using errcode='42501';end if;
  if snapshot.digest<>encode(sha256(convert_to(snapshot.preferences::text,'UTF8')),'hex') then raise exception 'digest mismatch' using errcode='22023';end if;
  delete from public.sec_preferences where organization_id=p_org and site_id=p_site and user_id=auth.uid();
  insert into public.sec_preferences(organization_id,site_id,user_id,key,value) select p_org,p_site,auth.uid(),key,value from jsonb_each_text(snapshot.preferences);
  out:=jsonb_build_object('target_id',p_target,'state','preferences_restored','digest',snapshot.digest);
 when 'integration_revoke' then
  if p_detail-'device_id'<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  device:=(p_detail->>'device_id')::uuid;
  update sec_private.gateway_bindings set enabled=false where gateway_id=p_target and device_id=device and organization_id=p_org and site_id=p_site;
  if not found then raise exception 'binding denied' using errcode='42501';end if;
  out:=jsonb_build_object('target_id',p_target,'state','revoked','device_id',device);
 else raise exception 'unknown action' using errcode='22023';
 end case;
 out:=out||jsonb_build_object('event_id',p_event,'organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_operation);
 insert into public.sec_service_action_log(id,organization_id,site_id,actor_id,operation,target_id,detail_hash,receipt) values(p_event,p_org,p_site,auth.uid(),p_operation,p_target,h,out);
 return out;
end $action$;
create function sec_private.evidence_download(p_org uuid,p_site uuid,p_id uuid) returns jsonb language sql stable security definer set search_path=pg_catalog as $q$
 select jsonb_build_object('id',f.id,'digest',f.digest,'base64',replace(encode(c.content,'base64'),E'\n',''))
 from public.sec_evidence_files f join sec_private.evidence_content c using(id)
 where f.id=p_id and f.organization_id=p_org and f.site_id=p_site and f.owner_id=auth.uid() and sec_private.field_role(p_org,p_site) in ('owner','manager','operator')
$q$;
revoke all on function sec_private.site_members(uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.site_members(uuid,uuid) to authenticated;
create function public.sec_site_members(p_org uuid,p_site uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $rpc$select sec_private.site_members(p_org,p_site)$rpc$;
revoke all on function public.sec_site_members(uuid,uuid) from public,anon;
grant execute on function public.sec_site_members(uuid,uuid) to authenticated;
revoke all on function sec_private.integration_list(uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.integration_list(uuid,uuid) to authenticated;
create function public.sec_integration_list(p_org uuid,p_site uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $rpc$select sec_private.integration_list(p_org,p_site)$rpc$;
revoke all on function public.sec_integration_list(uuid,uuid) from public,anon;
grant execute on function public.sec_integration_list(uuid,uuid) to authenticated;
revoke all on function sec_private.service_action(uuid,uuid,uuid,text,uuid,jsonb) from public,anon,authenticated;
grant execute on function sec_private.service_action(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;
create function public.sec_service_action(p_org uuid,p_site uuid,p_event uuid,p_operation text,p_target uuid,p_detail jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $rpc$select sec_private.service_action(p_org,p_site,p_event,p_operation,p_target,p_detail)$rpc$;
revoke all on function public.sec_service_action(uuid,uuid,uuid,text,uuid,jsonb) from public,anon;
grant execute on function public.sec_service_action(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;
revoke all on function sec_private.evidence_download(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.evidence_download(uuid,uuid,uuid) to authenticated;
create function public.sec_evidence_download(p_org uuid,p_site uuid,p_id uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $rpc$select sec_private.evidence_download(p_org,p_site,p_id)$rpc$;
revoke all on function public.sec_evidence_download(uuid,uuid,uuid) from public,anon;
grant execute on function public.sec_evidence_download(uuid,uuid,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/safety-source-candidate.sql


create table public.sec_fire_events(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,device_id uuid not null,gateway_id uuid not null,
 observed_at timestamptz not null,source_state text not null check(source_state in ('fault','prealarm','alarm','evacuation','restored')),
 created_at timestamptz not null default now(),
 foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id),
 foreign key(organization_id,site_id,gateway_id) references public.sec_devices(organization_id,site_id,id)
);
create table public.sec_fire_acknowledgments(
 event_id uuid not null references public.sec_fire_events(id),organization_id uuid not null,site_id uuid not null,
 actor_id uuid not null references auth.users(id),created_at timestamptz not null default now(),
 primary key(event_id,actor_id),foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create table public.sec_geofences(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,label text not null check(length(trim(label)) between 1 and 120),
 latitude double precision not null check(latitude between -90 and 90),longitude double precision not null check(longitude between -180 and 180),
 radius_m double precision not null check(radius_m between 20 and 5000),
 created_by uuid not null references auth.users(id),created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_fire_events enable row level security;
revoke all on public.sec_fire_events from public,anon,authenticated,sec_gateway_ingest;
grant select on public.sec_fire_events to authenticated;
alter table public.sec_fire_acknowledgments enable row level security;
revoke all on public.sec_fire_acknowledgments from public,anon,authenticated,sec_gateway_ingest;
grant select on public.sec_fire_acknowledgments to authenticated;
alter table public.sec_geofences enable row level security;
revoke all on public.sec_geofences from public,anon,authenticated,sec_gateway_ingest;
grant select on public.sec_geofences to authenticated;
create policy fire_read on public.sec_fire_events for select to authenticated using(sec_private.field_role(organization_id,site_id) is not null);
create policy fire_ack_read on public.sec_fire_acknowledgments for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (actor_id=auth.uid() and sec_private.field_role(organization_id,site_id) is not null));
create policy geofence_read on public.sec_geofences for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager','operator'));
create function sec_private.ingest_fire(p_gateway uuid,p_org uuid,p_site uuid,p_device uuid,p_event uuid,p_observed timestamptz,p_state text) returns jsonb language plpgsql security definer set search_path=pg_catalog as $fire$
declare f public.sec_fire_events%rowtype;
begin
 if p_event is null or p_observed is null or p_observed>now() or p_observed<now()-interval '24 hours' or p_state is null or p_state not in ('fault','prealarm','alarm','evacuation','restored') then raise exception 'invalid source event' using errcode='22023';end if;
 if not exists(select 1 from sec_private.gateway_bindings b join public.sec_devices g on g.id=b.gateway_id and g.organization_id=b.organization_id and g.site_id=b.site_id join public.sec_devices d on d.id=b.device_id and d.organization_id=b.organization_id and d.site_id=b.site_id join public.sec_sites s on s.id=b.site_id and s.organization_id=b.organization_id join public.sec_organizations o on o.id=b.organization_id where b.gateway_id=p_gateway and b.organization_id=p_org and b.site_id=p_site and b.device_id=p_device and b.enabled and g.kind='gateway' and d.kind in ('smoke','fire') and s.active and o.active) then raise exception 'source denied' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,4));
 select * into f from public.sec_fire_events where id=p_event;
 if found then
  if f.organization_id<>p_org or f.site_id<>p_site or f.device_id<>p_device or f.gateway_id<>p_gateway or f.source_state<>p_state or f.observed_at<>p_observed then raise exception 'event conflict' using errcode='23505';end if;
 else
  insert into public.sec_fire_events(id,organization_id,site_id,device_id,gateway_id,observed_at,source_state) values(p_event,p_org,p_site,p_device,p_gateway,p_observed,p_state) returning * into f;
 end if;
 return jsonb_build_object('event_id',f.id,'organization_id',f.organization_id,'site_id',f.site_id,'source_state',f.source_state,'physical_action',false);
end $fire$;
revoke all on function sec_private.ingest_fire(uuid,uuid,uuid,uuid,uuid,timestamptz,text) from public,anon,authenticated;
grant execute on function sec_private.ingest_fire(uuid,uuid,uuid,uuid,uuid,timestamptz,text) to sec_gateway_ingest;
create function sec_private.ack_fire(p_org uuid,p_site uuid,p_event uuid) returns jsonb language plpgsql security definer set search_path=pg_catalog as $ack$
declare f public.sec_fire_events%rowtype; t timestamptz;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'ack denied' using errcode='42501';end if;
 select * into f from public.sec_fire_events where id=p_event and organization_id=p_org and site_id=p_site;
 if not found then raise exception 'event denied' using errcode='42501';end if;
 insert into public.sec_fire_acknowledgments(event_id,organization_id,site_id,actor_id) values(p_event,p_org,p_site,auth.uid()) on conflict(event_id,actor_id) do nothing;
 select created_at into t from public.sec_fire_acknowledgments where event_id=p_event and actor_id=auth.uid();
 return jsonb_build_object('event_id',p_event,'organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'acknowledged_at',t,'source_state',f.source_state,'physical_action',false);
end $ack$;
create function sec_private.create_geofence(p_org uuid,p_site uuid,p_id uuid,p_label text,p_lat double precision,p_lon double precision,p_radius double precision) returns jsonb language plpgsql security definer set search_path=pg_catalog as $zone$
declare z public.sec_geofences%rowtype;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager') then raise exception 'zone denied' using errcode='42501';end if;
 if p_id is null or p_label is null or length(trim(p_label)) not between 1 and 120 or p_lat is null or p_lat not between -90 and 90 or p_lon is null or p_lon not between -180 and 180 or p_radius is null or p_radius not between 20 and 5000 then raise exception 'invalid zone' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_id::text,5));
 select * into z from public.sec_geofences where id=p_id;
 if found then
  if z.organization_id<>p_org or z.site_id<>p_site or z.created_by<>auth.uid() or z.label<>trim(p_label) or z.latitude<>p_lat or z.longitude<>p_lon or z.radius_m<>p_radius then raise exception 'zone conflict' using errcode='23505';end if;
 else insert into public.sec_geofences(id,organization_id,site_id,label,latitude,longitude,radius_m,created_by) values(p_id,p_org,p_site,trim(p_label),p_lat,p_lon,p_radius,auth.uid()) returning * into z;end if;
 return to_jsonb(z);
end $zone$;
-- Haversine with accuracy band; never certifies that the declared position is authentic.
create view public.sec_geofence_assessments with(security_invoker=true) as
 select a.id,a.organization_id,a.site_id,a.reporter_id,a.observed_at,z.id as zone_id,z.label,
 round(d.distance_m::numeric,1) as distance_m,
 case when d.distance_m+a.accuracy_m<=z.radius_m then 'declared_inside'
 when d.distance_m-a.accuracy_m>z.radius_m then 'declared_outside' else 'uncertain' end as assessment,
 false as position_authenticated
 from public.sec_attendance_drafts a join public.sec_geofences z on z.organization_id=a.organization_id and z.site_id=a.site_id
 cross join lateral(select 12742000*asin(sqrt(least(1.0,greatest(0.0,power(sin(radians(a.lat-z.latitude)/2),2)+cos(radians(a.lat))*cos(radians(z.latitude))*power(sin(radians(a.lon-z.longitude)/2),2))))) as distance_m)d;
revoke all on public.sec_geofence_assessments from public,anon,authenticated;
grant select on public.sec_geofence_assessments to authenticated;
revoke all on function sec_private.ack_fire(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.ack_fire(uuid,uuid,uuid) to authenticated;
create function public.sec_ack_fire(p_org uuid,p_site uuid,p_event uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $rpc$select sec_private.ack_fire(p_org,p_site,p_event)$rpc$;
revoke all on function public.sec_ack_fire(uuid,uuid,uuid) from public,anon;
grant execute on function public.sec_ack_fire(uuid,uuid,uuid) to authenticated;
revoke all on function sec_private.create_geofence(uuid,uuid,uuid,text,double precision,double precision,double precision) from public,anon,authenticated;
grant execute on function sec_private.create_geofence(uuid,uuid,uuid,text,double precision,double precision,double precision) to authenticated;
create function public.sec_create_geofence(p_org uuid,p_site uuid,p_id uuid,p_label text,p_lat double precision,p_lon double precision,p_radius double precision) returns jsonb language sql security invoker set search_path=pg_catalog as $rpc$select sec_private.create_geofence(p_org,p_site,p_id,p_label,p_lat,p_lon,p_radius)$rpc$;
revoke all on function public.sec_create_geofence(uuid,uuid,uuid,text,double precision,double precision,double precision) from public,anon;
grant execute on function public.sec_create_geofence(uuid,uuid,uuid,text,double precision,double precision,double precision) to authenticated;


-- SOURCE docs/naxa-security/contracts/media-issue-candidate.sql


create role sec_media_issuer nologin;
grant usage on schema sec_private to sec_media_issuer;
create table sec_private.media_origins(organization_id uuid not null,site_id uuid not null,origin text not null check(origin ~ '^https://[A-Za-z0-9.-]+$'),primary key(organization_id,site_id),foreign key(organization_id,site_id) references public.sec_sites(organization_id,id));
revoke all on sec_private.media_origins from public,anon,authenticated,sec_media_issuer;
alter table public.sec_media_grants add column request_id uuid unique references public.sec_module_requests(request_id);
create function sec_private.issue_media(p_org uuid,p_site uuid,p_request uuid,p_grant uuid,p_path text,p_seconds integer) returns jsonb language plpgsql security definer set search_path=pg_catalog as $issue$
declare q public.sec_module_requests%rowtype; g public.sec_media_grants%rowtype; d public.sec_devices%rowtype; base text; actor_role text;
begin
 if p_grant is null or p_seconds is null or p_seconds not between 1 and 300 or p_path is null or p_path !~ '^/security/media/[A-Za-z0-9_-]{16,160}$' then raise exception 'invalid grant' using errcode='22023';end if;
 select * into q from public.sec_module_requests where request_id=p_request and organization_id=p_org and site_id=p_site and kind='media' and state='reviewed' and payload->>'consent'='yes' for update;
 if not found or q.reviewed_by=q.reporter_id then raise exception 'request denied' using errcode='42501';end if;
 select m.role into actor_role from public.sec_memberships m join public.sec_site_memberships sm using(organization_id,user_id) join public.sec_sites s on s.id=sm.site_id and s.organization_id=sm.organization_id join public.sec_organizations o on o.id=s.organization_id where m.organization_id=p_org and sm.site_id=p_site and m.user_id=q.reporter_id and m.active and sm.active and s.active and o.active;
 if actor_role is null or actor_role not in ('owner','manager','operator') then raise exception 'requester inactive' using errcode='42501';end if;
 select * into d from public.sec_devices where organization_id=p_org and site_id=p_site and id::text=q.payload->>'reference' and kind=case q.payload->>'media' when 'video' then 'camera' else 'audio' end;
 if not found then raise exception 'device denied' using errcode='42501';end if;
 select origin into base from sec_private.media_origins where organization_id=p_org and site_id=p_site;
 if not found then raise exception 'transport unconfigured' using errcode='42501';end if;
 select * into g from public.sec_media_grants where request_id=p_request;
 if found then
  if g.id<>p_grant or g.playback_url<>base||p_path or g.revoked_at is not null or g.expires_at<=now() then raise exception 'grant conflict or expired' using errcode='23505';end if;
 else
  insert into public.sec_media_grants(id,organization_id,site_id,device_id,user_id,media,playback_url,expires_at,request_id) values(p_grant,p_org,p_site,d.id,q.reporter_id,q.payload->>'media',base||p_path,now()+make_interval(secs=>p_seconds),p_request) returning * into g;
 end if;
 return jsonb_build_object('id',g.id,'request_id',p_request,'media',g.media,'expires_at',g.expires_at);
end $issue$;
revoke all on function sec_private.issue_media(uuid,uuid,uuid,uuid,text,integer) from public,anon,authenticated;
grant execute on function sec_private.issue_media(uuid,uuid,uuid,uuid,text,integer) to sec_media_issuer;
-- Transport checks this on each new stream request. The database does not serve media bytes.
create function sec_private.media_active(p_id uuid,p_path text) returns boolean language sql stable security definer set search_path=pg_catalog as $active$
 select exists(select 1 from public.sec_media_grants g join sec_private.media_origins o on o.organization_id=g.organization_id and o.site_id=g.site_id join public.sec_memberships m on m.organization_id=g.organization_id and m.user_id=g.user_id join public.sec_site_memberships sm on sm.organization_id=m.organization_id and sm.user_id=m.user_id and sm.site_id=g.site_id join public.sec_sites s on s.id=g.site_id and s.organization_id=g.organization_id join public.sec_organizations org on org.id=g.organization_id
 where g.id=p_id and g.request_id is not null and g.playback_url=o.origin||p_path and g.revoked_at is null and g.expires_at>now() and m.active and sm.active and s.active and org.active and m.role in ('owner','manager','operator'))
$active$;
revoke all on function sec_private.media_active(uuid,text) from public,anon,authenticated;
grant execute on function sec_private.media_active(uuid,text) to sec_media_issuer;


-- SOURCE docs/naxa-security/contracts/diagnostic-correlation-candidate.sql


create table public.sec_diagnostic_requests(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,device_id uuid not null,
 requester_id uuid not null references auth.users(id),reviewer_id uuid references auth.users(id),
 reason text not null check(length(trim(reason)) between 1 and 500),
 state text not null default 'requested' check(state in ('requested','authorized','completed','expired')),
 created_at timestamptz not null default now(),expires_at timestamptz not null,
 authorized_at timestamptz,completed_at timestamptz,observation_id uuid references public.sec_device_observations(id),
 foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id),
 check(reviewer_id is null or reviewer_id<>requester_id),
 check(expires_at>created_at and expires_at<=created_at+interval '5 minutes')
);
alter table public.sec_diagnostic_requests enable row level security;
revoke all on public.sec_diagnostic_requests from public,anon,authenticated,sec_gateway_ingest;
grant select on public.sec_diagnostic_requests to authenticated;
create policy sec_diag_read on public.sec_diagnostic_requests for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (requester_id=auth.uid() and sec_private.field_role(organization_id,site_id)='operator'));
create function sec_private.request_diagnostic(p_org uuid,p_site uuid,p_id uuid,p_device uuid,p_reason text) returns jsonb language plpgsql security definer set search_path=pg_catalog as $fn$
declare d public.sec_diagnostic_requests%rowtype;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 if p_id is null or p_reason is null or length(trim(p_reason)) not between 1 and 500 or p_reason ~ '[[:cntrl:]]' then raise exception 'invalid diagnostic' using errcode='22023';end if;
 if not exists(select 1 from public.sec_devices where organization_id=p_org and site_id=p_site and id=p_device) then raise exception 'device denied' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_id::text,6));
 select * into d from public.sec_diagnostic_requests where id=p_id;
 if found then
  if d.organization_id<>p_org or d.site_id<>p_site or d.device_id<>p_device or d.requester_id<>auth.uid() or d.reason<>trim(p_reason) then raise exception 'id conflict' using errcode='23505';end if;
 else insert into public.sec_diagnostic_requests(id,organization_id,site_id,device_id,requester_id,reason,expires_at) values(p_id,p_org,p_site,p_device,auth.uid(),trim(p_reason),now()+interval '5 minutes') returning * into d;end if;
 return to_jsonb(d)||jsonb_build_object('physical_action',false);
end $fn$;
create function sec_private.authorize_diagnostic(p_org uuid,p_site uuid,p_id uuid) returns jsonb language plpgsql security definer set search_path=pg_catalog as $fn$
declare d public.sec_diagnostic_requests%rowtype;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager') then raise exception 'denied' using errcode='42501';end if;
 select * into d from public.sec_diagnostic_requests where id=p_id and organization_id=p_org and site_id=p_site for update;
 if not found or d.requester_id=auth.uid() then raise exception 'review denied' using errcode='42501';end if;
 if d.expires_at<=now() then raise exception 'expired' using errcode='22023';end if;
 if d.state='requested' then update public.sec_diagnostic_requests set state='authorized',reviewer_id=auth.uid(),authorized_at=now() where id=p_id returning * into d;
 elsif d.state<>'authorized' or d.reviewer_id<>auth.uid() then raise exception 'already decided' using errcode='23505';end if;
 return to_jsonb(d)||jsonb_build_object('physical_action',false);
end $fn$;
-- Trusted transport may only complete using a real observation already ingested for this device.
create function sec_private.complete_diagnostic(p_gateway uuid,p_org uuid,p_site uuid,p_id uuid,p_event uuid) returns jsonb language plpgsql security definer set search_path=pg_catalog as $fn$
declare d public.sec_diagnostic_requests%rowtype; obs public.sec_device_observations%rowtype;
begin
 select * into d from public.sec_diagnostic_requests where id=p_id and organization_id=p_org and site_id=p_site for update;
 if not found or d.state not in ('authorized','completed') or d.expires_at<=now() then raise exception 'diagnostic denied' using errcode='42501';end if;
 if not exists(select 1 from sec_private.gateway_bindings where gateway_id=p_gateway and organization_id=p_org and site_id=p_site and device_id=d.device_id and enabled) then raise exception 'gateway denied' using errcode='42501';end if;
 if not exists(select 1 from public.sec_memberships m join public.sec_site_memberships sm using(organization_id,user_id) join public.sec_sites s on s.id=sm.site_id and s.organization_id=sm.organization_id join public.sec_organizations o on o.id=s.organization_id where m.organization_id=p_org and sm.site_id=p_site and m.user_id=d.requester_id and m.active and sm.active and s.active and o.active and m.role in ('owner','manager','operator')) then raise exception 'requester revoked' using errcode='42501';end if;
 select o.* into obs from public.sec_device_observations o join sec_private.gateway_receipts g on g.event_id=o.source_event_id and g.gateway_id=p_gateway and g.organization_id=o.organization_id and g.site_id=o.site_id and g.device_id=o.device_id where o.source_event_id=p_event and o.organization_id=p_org and o.site_id=p_site and o.device_id=d.device_id and o.observed_at>=d.authorized_at and o.observed_at<=now() and o.observed_at>=now()-interval '120 seconds';
 if not found then raise exception 'observation denied' using errcode='42501';end if;
 if d.state='completed' then if d.observation_id<>obs.id then raise exception 'receipt conflict' using errcode='23505';end if;
 else update public.sec_diagnostic_requests set state='completed',observation_id=obs.id,completed_at=now() where id=p_id returning * into d;end if;
 return to_jsonb(d)||jsonb_build_object('physical_action',false,'observed_status',obs.status);
end $fn$;
revoke all on function sec_private.complete_diagnostic(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.complete_diagnostic(uuid,uuid,uuid,uuid,uuid) to sec_gateway_ingest;
revoke all on function sec_private.request_diagnostic(uuid,uuid,uuid,uuid,text) from public,anon,authenticated;
grant execute on function sec_private.request_diagnostic(uuid,uuid,uuid,uuid,text) to authenticated;
create function public.sec_request_diagnostic(p_org uuid,p_site uuid,p_id uuid,p_device uuid,p_reason text) returns jsonb language sql security invoker set search_path=pg_catalog as $rpc$select sec_private.request_diagnostic(p_org,p_site,p_id,p_device,p_reason)$rpc$;
revoke all on function public.sec_request_diagnostic(uuid,uuid,uuid,uuid,text) from public,anon;
grant execute on function public.sec_request_diagnostic(uuid,uuid,uuid,uuid,text) to authenticated;
revoke all on function sec_private.authorize_diagnostic(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.authorize_diagnostic(uuid,uuid,uuid) to authenticated;
create function public.sec_authorize_diagnostic(p_org uuid,p_site uuid,p_id uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $rpc$select sec_private.authorize_diagnostic(p_org,p_site,p_id)$rpc$;
revoke all on function public.sec_authorize_diagnostic(uuid,uuid,uuid) from public,anon;
grant execute on function public.sec_authorize_diagnostic(uuid,uuid,uuid) to authenticated;
-- Temporal association, not a causal or AI-certified determination. Keep every fire source signal visible.
create view public.sec_signal_correlations with(security_invoker=true) as
 select f.id,f.organization_id,f.site_id,f.device_id,f.observed_at,f.source_state,
 count(a.id)::integer as nearby_warnings,
 count(distinct a.device_id)::integer as nearby_devices,
 case when count(a.id)>0 then 'temporal_association' else 'source_only' end as association,
 true as human_review_required
 from public.sec_fire_events f left join public.sec_observation_alerts a on a.organization_id=f.organization_id and a.site_id=f.site_id and a.observed_at between f.observed_at-interval '2 minutes' and f.observed_at+interval '2 minutes'
 group by f.id,f.organization_id,f.site_id,f.device_id,f.observed_at,f.source_state;
revoke all on public.sec_signal_correlations from public,anon,authenticated;
grant select on public.sec_signal_correlations to authenticated;


-- SOURCE docs/naxa-security/contracts/livecare-candidate.sql


create table sec_private.support_agents(
 organization_id uuid not null,site_id uuid not null,user_id uuid not null references auth.users(id),active boolean not null default true,
 primary key(organization_id,site_id,user_id),foreign key(organization_id,site_id,user_id) references public.sec_site_memberships(organization_id,site_id,user_id)
);
revoke all on sec_private.support_agents from public,anon,authenticated;
create table public.sec_support_cases(
 id uuid primary key references public.sec_module_requests(request_id),organization_id uuid not null,site_id uuid not null,
 requester_id uuid not null references auth.users(id),agent_id uuid references auth.users(id),
 category text not null check(category in ('account','technical','billing','privacy','other')),
 state text not null default 'open' check(state in ('open','assigned','waiting_customer','resolved','closed')),
 priority text not null default 'normal' check(priority in ('normal','high')),
 created_at timestamptz not null default now(),due_at timestamptz not null,first_reply_at timestamptz,resolved_at timestamptz,
 rating int check(rating between 1 and 5),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id),
 check(agent_id is null or agent_id<>requester_id)
);
create table public.sec_support_events(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,case_id uuid not null references public.sec_support_cases(id),
 actor_id uuid not null references auth.users(id),operation text not null,detail_hash text not null,receipt jsonb not null,created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_support_cases enable row level security;
alter table public.sec_support_events enable row level security;
revoke all on public.sec_support_cases,public.sec_support_events from public,anon,authenticated;
grant select on public.sec_support_cases,public.sec_support_events to authenticated;
create function sec_private.is_support_agent(p_org uuid,p_site uuid) returns boolean language sql stable security definer set search_path=pg_catalog as $f$
 select exists(select 1 from sec_private.support_agents a where a.organization_id=p_org and a.site_id=p_site and a.user_id=auth.uid() and a.active and sec_private.field_role(p_org,p_site) in ('owner','manager','operator'))
$f$;
revoke all on function sec_private.is_support_agent(uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.is_support_agent(uuid,uuid) to authenticated;
create policy support_case_read on public.sec_support_cases for select to authenticated using(sec_private.field_role(organization_id,site_id) is not null and (requester_id=auth.uid() or (sec_private.is_support_agent(organization_id,site_id) and (agent_id=auth.uid() or (agent_id is null and state='open')))));
create policy support_event_read on public.sec_support_events for select to authenticated using(exists(select 1 from public.sec_support_cases c where c.id=case_id and c.organization_id=sec_support_events.organization_id and c.site_id=sec_support_events.site_id and (c.requester_id=auth.uid() or c.agent_id=auth.uid())));
create policy support_assigned_agent_read on public.sec_support_messages for select to authenticated using(sec_private.is_support_agent(organization_id,site_id) and exists(select 1 from public.sec_support_cases c where c.id=request_id and c.organization_id=sec_support_messages.organization_id and c.site_id=sec_support_messages.site_id and c.agent_id=auth.uid()));
create function sec_private.create_support_case() returns trigger language plpgsql security definer set search_path=pg_catalog as $f$
begin
 if new.kind='support' then
  insert into public.sec_support_cases(id,organization_id,site_id,requester_id,category,due_at) values(new.request_id,new.organization_id,new.site_id,new.reporter_id,new.payload->>'category',now()+interval '24 hours');
 end if;
 return new;
end $f$;
revoke all on function sec_private.create_support_case() from public,anon,authenticated;
create trigger sec_support_case_create after insert on public.sec_module_requests for each row execute function sec_private.create_support_case();
-- Prior requester message API remains backward compatible but cannot append after closure.
create function sec_private.guard_support_message() returns trigger language plpgsql security definer set search_path=pg_catalog as $f$
declare c public.sec_support_cases%rowtype;
begin
 select * into c from public.sec_support_cases where id=new.request_id for update;
 -- The earlier trigger inserts the initial message before creation of its case.
 if not found then
  if exists(select 1 from public.sec_module_requests r where r.request_id=new.request_id and r.kind='support' and r.reporter_id=new.author_id and r.organization_id=new.organization_id and r.site_id=new.site_id and r.payload->>'detail'=new.body)
  and not exists(select 1 from public.sec_support_messages m where m.request_id=new.request_id) then return new;end if;
  raise exception 'case missing' using errcode='42501';
 end if;
 if c.organization_id<>new.organization_id or c.site_id<>new.site_id or c.state in ('resolved','closed') or new.author_id not in (c.requester_id,coalesce(c.agent_id,c.requester_id)) then raise exception 'message denied' using errcode='42501';end if;
 if new.author_id=c.requester_id and c.state='waiting_customer' then update public.sec_support_cases set state='assigned' where id=c.id;end if;
 return new;
end $f$;
revoke all on function sec_private.guard_support_message() from public,anon,authenticated;
create trigger sec_support_message_guard before insert on public.sec_support_messages for each row execute function sec_private.guard_support_message();
create function sec_private.support_action(p_org uuid,p_site uuid,p_case uuid,p_event uuid,p_op text,p_detail jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare c public.sec_support_cases%rowtype;old public.sec_support_events%rowtype;h text;out jsonb;body text;agent boolean;customer boolean;score integer;target_agent uuid;transfer_reason text;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') or p_event is null or p_op is null or jsonb_typeof(p_detail) is distinct from 'object' or octet_length(p_detail::text)>2048 then raise exception 'denied' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text,392));
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,7));
 select * into c from public.sec_support_cases where id=p_case and organization_id=p_org and site_id=p_site for update;
 if not found then raise exception 'case denied' using errcode='42501';end if;
 agent:=sec_private.is_support_agent(p_org,p_site);customer:=c.requester_id=auth.uid();
 h:=encode(sha256(convert_to(p_detail::text,'UTF8')),'hex');
 select * into old from public.sec_support_events where id=p_event;
 if found then
  if not coalesce(customer or (agent and (c.agent_id=auth.uid() or (p_op='transfer' and old.actor_id=auth.uid() and old.organization_id=p_org and old.site_id=p_site and old.case_id=p_case and old.operation='transfer'))),false) then raise exception 'case denied' using errcode='42501';end if;
  if old.actor_id<>auth.uid() or old.organization_id<>p_org or old.site_id<>p_site or old.case_id<>p_case or old.operation<>p_op or old.detail_hash<>h then raise exception 'event conflict' using errcode='23505';end if;
  return old.receipt;
 end if;
 if not coalesce(customer or (agent and (c.agent_id=auth.uid() or (c.agent_id is null and p_op='claim'))),false) then raise exception 'case denied' using errcode='42501';end if;
 if p_op='claim' and agent and not customer and c.state='open' and c.agent_id is null and p_detail='{}'::jsonb then
  update public.sec_support_cases set agent_id=auth.uid(),state='assigned' where id=c.id returning * into c;
 elsif p_op='reply' and agent and not customer and c.agent_id=auth.uid() and c.state in ('assigned','waiting_customer') and p_detail-'body'='{}'::jsonb then
  body:=trim(coalesce(p_detail->>'body',''));
  if length(body) not between 1 and 500 or body ~ '[[:cntrl:]]' then raise exception 'invalid reply' using errcode='22023';end if;
  insert into public.sec_support_messages(id,organization_id,site_id,request_id,author_id,body) values(p_event,p_org,p_site,c.id,auth.uid(),body);
  update public.sec_support_cases set state='waiting_customer',first_reply_at=coalesce(first_reply_at,now()) where id=c.id returning * into c;
 elsif p_op='customer_reply' and customer and c.state in ('open','assigned','waiting_customer') and p_detail-'body'='{}'::jsonb then
  body:=trim(coalesce(p_detail->>'body',''));
  if length(body) not between 1 and 500 or body ~ '[[:cntrl:]]' then raise exception 'invalid reply' using errcode='22023';end if;
  insert into public.sec_support_messages(id,organization_id,site_id,request_id,author_id,body) values(p_event,p_org,p_site,c.id,auth.uid(),body);
  select * into c from public.sec_support_cases where id=p_case;
 elsif p_op='transfer' and agent and c.agent_id=auth.uid() and c.state in ('assigned','waiting_customer') and p_detail-'agent_id'-'reason'='{}'::jsonb then
  target_agent:=(p_detail->>'agent_id')::uuid;transfer_reason:=trim(coalesce(p_detail->>'reason',''));
  if target_agent is null or target_agent in (c.requester_id,auth.uid()) or length(transfer_reason) not between 1 and 500 or transfer_reason ~ '[[:cntrl:]]' then raise exception 'invalid transfer' using errcode='22023';end if;
  if not exists(select 1 from sec_private.support_agents a join public.sec_site_memberships sm using(organization_id,site_id,user_id) join public.sec_memberships m using(organization_id,user_id) where a.organization_id=p_org and a.site_id=p_site and a.user_id=target_agent and a.active and sm.active and m.active and m.role in ('owner','manager','operator')) then raise exception 'recipient denied' using errcode='42501';end if;
  update public.sec_support_cases set agent_id=target_agent where id=c.id returning * into c;
 elsif p_op='escalate' and agent and c.agent_id=auth.uid() and c.state in ('assigned','waiting_customer') and p_detail='{}'::jsonb then
  update public.sec_support_cases set priority='high',due_at=least(due_at,now()+interval '4 hours') where id=c.id returning * into c;
 elsif p_op='resolve' and agent and c.agent_id=auth.uid() and c.state in ('assigned','waiting_customer') and p_detail='{}'::jsonb then
  update public.sec_support_cases set state='resolved',resolved_at=now() where id=c.id returning * into c;
 elsif p_op='reopen' and customer and c.state='resolved' and p_detail='{}'::jsonb then
  update public.sec_support_cases set state=case when exists(select 1 from sec_private.support_agents a join public.sec_site_memberships sm using(organization_id,site_id,user_id) join public.sec_memberships m using(organization_id,user_id) where a.organization_id=p_org and a.site_id=p_site and a.user_id=c.agent_id and a.active and sm.active and m.active and m.role in ('owner','manager','operator')) then 'assigned' else 'open' end,agent_id=case when exists(select 1 from sec_private.support_agents a join public.sec_site_memberships sm using(organization_id,site_id,user_id) join public.sec_memberships m using(organization_id,user_id) where a.organization_id=p_org and a.site_id=p_site and a.user_id=c.agent_id and a.active and sm.active and m.active and m.role in ('owner','manager','operator')) then c.agent_id else null end,resolved_at=null where id=c.id returning * into c;
 elsif p_op='close' and customer and c.state='resolved' and p_detail-'rating'='{}'::jsonb and jsonb_typeof(p_detail->'rating')='number' then
  score:=(p_detail->>'rating')::integer;
  if score not between 1 and 5 then raise exception 'invalid rating' using errcode='22023';end if;
  update public.sec_support_cases set state='closed',rating=score where id=c.id returning * into c;
 else raise exception 'invalid support action' using errcode='22023';end if;
 out:=jsonb_build_object('event_id',p_event,'organization_id',p_org,'site_id',p_site,'case_id',c.id,'actor_id',auth.uid(),'operation',p_op,'state',c.state,'priority',c.priority);
 if p_op='transfer' then out:=out||jsonb_build_object('agent_id',c.agent_id,'reason',transfer_reason);end if;
 insert into public.sec_support_events values(p_event,p_org,p_site,c.id,auth.uid(),p_op,h,out,now());
 return out;
end $f$;
revoke all on function sec_private.support_action(uuid,uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function sec_private.support_action(uuid,uuid,uuid,uuid,text,jsonb) to authenticated;
create function public.sec_support_action(p_org uuid,p_site uuid,p_case uuid,p_event uuid,p_op text,p_detail jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.support_action(p_org,p_site,p_case,p_event,p_op,p_detail)$r$;
revoke all on function public.sec_support_action(uuid,uuid,uuid,uuid,text,jsonb) from public,anon;
grant execute on function public.sec_support_action(uuid,uuid,uuid,uuid,text,jsonb) to authenticated;


-- SOURCE docs/naxa-security/contracts/case-report-candidate.sql


alter table public.sec_incidents drop constraint sec_incidents_state_check;
alter table public.sec_incidents add constraint sec_incidents_state_check check(state in ('new','review','confirmed','assigned','in_progress','waiting_information','waiting_third_party','resolved','closed','reopened'));
alter table public.sec_incidents add column assignee_id uuid references auth.users(id);
alter table public.sec_incidents add column closure_reason text;
alter table public.sec_incidents add column resolved_at timestamptz;
create table public.sec_incident_notes(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,incident_id uuid not null references public.sec_incidents(id),
 actor_id uuid not null references auth.users(id),kind text not null check(kind in ('transition','assignment','comment','evidence')),
 note text not null check(length(trim(note)) between 1 and 500),evidence_id uuid references public.sec_evidence_files(id),
 old_state text,new_state text,created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_incident_notes enable row level security;
revoke all on public.sec_incident_notes from public,anon,authenticated;
grant select on public.sec_incident_notes to authenticated;
create policy sec_case_note_read on public.sec_incident_notes for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (sec_private.field_role(organization_id,site_id)='operator' and exists(select 1 from public.sec_incidents i where i.id=incident_id and i.organization_id=sec_incident_notes.organization_id and i.site_id=sec_incident_notes.site_id and (i.reporter_id=auth.uid() or i.assignee_id=auth.uid()))));
-- New schema cannot close or assign without the additional facts. Old historical rows are not rewritten.
create function sec_private.guard_case_update() returns trigger language plpgsql set search_path=pg_catalog as $g$
begin
 if new.state is distinct from old.state then
  if new.state in ('assigned','in_progress','waiting_information','waiting_third_party','resolved','closed') and new.assignee_id is null then raise exception 'assignee required' using errcode='22023';end if;
  if new.state='resolved' and new.resolved_at is null then raise exception 'resolution timestamp required' using errcode='22023';end if;
  if new.state='closed' and (new.closure_reason is null or length(trim(new.closure_reason))<1 or new.resolved_at is null) then raise exception 'closure record required' using errcode='22023';end if;
 end if;
 return new;
end $g$;
create trigger guard_case_update before update on public.sec_incidents for each row execute function sec_private.guard_case_update();
create function sec_private.case_action(p_org uuid,p_site uuid,p_case uuid,p_event uuid,p_op text,p_detail jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare r text;i public.sec_incidents%rowtype;n public.sec_incident_notes%rowtype;msg text;dest text;target uuid;evidence uuid;prev public.sec_service_action_log%rowtype;h text;out jsonb;actor_allowed boolean;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager','operator') or p_event is null or jsonb_typeof(p_detail) is distinct from 'object' or octet_length(p_detail::text)>2048 then raise exception 'denied' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,8));
 select * into i from public.sec_incidents where id=p_case and organization_id=p_org and site_id=p_site for update;
 if not found then raise exception 'case denied' using errcode='42501';end if;
 actor_allowed:=r in ('owner','manager') or coalesce(i.reporter_id=auth.uid() or i.assignee_id=auth.uid(),false);
 if not actor_allowed then raise exception 'case denied' using errcode='42501';end if;
 h:=encode(sha256(convert_to(p_detail::text,'UTF8')),'hex');
 select * into prev from public.sec_service_action_log where id=p_event;
 if found then
  if prev.organization_id<>p_org or prev.site_id<>p_site or prev.actor_id<>auth.uid() or prev.operation<>'case_'||p_op or prev.target_id<>p_case or prev.detail_hash<>h then raise exception 'event conflict' using errcode='23505';end if;return prev.receipt;
 end if;
 msg:=trim(coalesce(p_detail->>'note',''));if length(msg) not between 1 and 500 or msg ~ '[[:cntrl:]]' then raise exception 'note required' using errcode='22023';end if;
 dest:=i.state;
 if p_op='assignment' then
  if r not in ('owner','manager') or i.state not in ('confirmed','assigned','in_progress','waiting_information','waiting_third_party') or p_detail-'note'-'assignee_id'<>'{}'::jsonb then raise exception 'assignment denied' using errcode='42501';end if;
  target:=(p_detail->>'assignee_id')::uuid;
  if not exists(select 1 from public.sec_site_memberships sm join public.sec_memberships m using(organization_id,user_id) where sm.organization_id=p_org and sm.site_id=p_site and sm.user_id=target and sm.active and m.active and m.role in ('owner','manager','operator')) then raise exception 'assignee denied' using errcode='42501';end if;
  if i.state='confirmed' then dest:='assigned';end if;
  update public.sec_incidents set assignee_id=target,state=dest where id=i.id;
 elsif p_op='transition' then
  if p_detail-'note'-'next'<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  dest:=p_detail->>'next';
  if not coalesce((i.state,dest) in (('new','review'),('review','confirmed'),('assigned','in_progress'),('in_progress','waiting_information'),('in_progress','waiting_third_party'),('waiting_information','in_progress'),('waiting_third_party','in_progress'),('in_progress','resolved'),('resolved','closed'),('closed','reopened'),('reopened','review')),false) then raise exception 'invalid transition' using errcode='22023';end if;
  if r not in ('owner','manager') and (i.assignee_id is distinct from auth.uid() or dest not in ('in_progress','waiting_information','waiting_third_party','resolved')) then raise exception 'manager required' using errcode='42501';end if;
  -- Critical source remains read-only in this candidate: no action may suppress the alarm.
  if i.priority='P1' then raise exception 'critical case requires separate qualified procedure' using errcode='42501';end if;
  update public.sec_incidents set state=dest,resolved_at=case when dest='resolved' then now() when dest='reopened' then null else resolved_at end,closure_reason=case when dest='closed' then msg when dest='reopened' then null else closure_reason end where id=i.id;
 elsif p_op='evidence' then
  if p_detail-'note'-'evidence_id'<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  evidence:=(p_detail->>'evidence_id')::uuid;
  if not exists(select 1 from public.sec_evidence_files f where f.id=evidence and f.organization_id=p_org and f.site_id=p_site and f.owner_id=auth.uid()) then raise exception 'evidence denied' using errcode='42501';end if;
 elsif p_op='comment' then
  if p_detail-'note'<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
 else raise exception 'unknown operation' using errcode='22023';end if;
 insert into public.sec_incident_notes(id,organization_id,site_id,incident_id,actor_id,kind,note,evidence_id,old_state,new_state) values(p_event,p_org,p_site,p_case,auth.uid(),p_op,msg,evidence,i.state,dest);
 out:=jsonb_build_object('event_id',p_event,'organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'case_id',p_case,'operation',p_op,'state',dest);
 insert into public.sec_service_action_log(id,organization_id,site_id,actor_id,operation,target_id,detail_hash,receipt) values(p_event,p_org,p_site,auth.uid(),'case_'||p_op,p_case,h,out);
 return out;
end $f$;
revoke all on function sec_private.case_action(uuid,uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function sec_private.case_action(uuid,uuid,uuid,uuid,text,jsonb) to authenticated;
create function public.sec_case_action(p_org uuid,p_site uuid,p_case uuid,p_event uuid,p_op text,p_detail jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.case_action(p_org,p_site,p_case,p_event,p_op,p_detail)$r$;
revoke all on function public.sec_case_action(uuid,uuid,uuid,uuid,text,jsonb) from public,anon;
grant execute on function public.sec_case_action(uuid,uuid,uuid,uuid,text,jsonb) to authenticated;
-- Server-side aggregates: no artificial 100-record truncation. Only authorized sites, manager/owner, bounded date range.
create function public.sec_site_report(p_org uuid,p_site uuid,p_start timestamptz,p_end timestamptz) returns jsonb language plpgsql security invoker set search_path=pg_catalog as $r$
declare out jsonb;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager') then raise exception 'report denied' using errcode='42501';end if;
 if p_start is null or p_end is null or p_end<=p_start or p_end-p_start>interval '366 days' or p_end>now()+interval '1 minute' then raise exception 'invalid period' using errcode='22023';end if;
 select jsonb_build_object('organization_id',p_org,'site_id',p_site,'start',p_start,'end',p_end,'generated_at',now(),
 'incidents',(select jsonb_build_object('total',count(*),'open',count(*) filter(where state<>'closed'),'critical',count(*) filter(where priority='P1'),'closed',count(*) filter(where state='closed')) from public.sec_incidents where organization_id=p_org and site_id=p_site and occurred_at>=p_start and occurred_at<p_end),
 'attendance',(select jsonb_build_object('total',count(*),'reviewed',count(*) filter(where state='reviewed'),'rejected',count(*) filter(where state='rejected'),'pending',count(*) filter(where state='pending_review')) from public.sec_attendance_drafts where organization_id=p_org and site_id=p_site and observed_at>=p_start and observed_at<p_end),
 'patrols',(select jsonb_build_object('total',count(*),'reviewed',count(*) filter(where state='reviewed'),'running',count(*) filter(where state='running')) from public.sec_patrols where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'work',(select jsonb_build_object('total',count(*),'completed',count(*) filter(where state='completed'),'open',count(*) filter(where state not in ('completed','cancelled'))) from public.sec_work_orders where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'passages',(select jsonb_build_object('entries',count(*) filter(where direction='entry'),'exits',count(*) filter(where direction='exit')) from public.sec_passage_logs where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'warnings',(select count(*) from public.sec_observation_alerts where organization_id=p_org and site_id=p_site and observed_at>=p_start and observed_at<p_end),
 'fire_source_events',(select count(*) from public.sec_fire_events where organization_id=p_org and site_id=p_site and observed_at>=p_start and observed_at<p_end),
 'devices',(select jsonb_build_object('total',count(*),'recent_contact',count(*) filter(where observed_at between now()-interval '120 seconds' and now()),'unknown_contact',count(*) filter(where observed_at is null or observed_at<now()-interval '120 seconds' or observed_at>now())) from public.sec_devices where organization_id=p_org and site_id=p_site),
 'audit_events',(select count(*) from public.sec_field_events where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end)
 ) into out;
 return out;
end $r$;
revoke all on function public.sec_site_report(uuid,uuid,timestamptz,timestamptz) from public,anon;
grant execute on function public.sec_site_report(uuid,uuid,timestamptz,timestamptz) to authenticated;
-- Multi-site reporting over authorized sites only. No access granted by the aggregate.
create function public.sec_org_report(p_org uuid,p_start timestamptz,p_end timestamptz) returns jsonb language plpgsql security invoker set search_path=pg_catalog as $r$
declare reports jsonb; totals jsonb; sites_count integer;
begin
 if p_start is null or p_end is null or p_end<=p_start or p_end-p_start>interval '366 days' or p_end>now()+interval '1 minute' then raise exception 'invalid period' using errcode='22023';end if;
 select coalesce(jsonb_agg(public.sec_site_report(p_org,s.id,p_start,p_end)||jsonb_build_object('site_name',s.name) order by s.id),'[]'::jsonb) into reports
 from public.sec_sites s where s.organization_id=p_org and sec_private.field_role(p_org,s.id) in ('owner','manager');
 sites_count:=jsonb_array_length(reports);
 if sites_count=0 then raise exception 'report denied' using errcode='42501';end if;
 select jsonb_build_object('incidents_total',sum((x->'incidents'->>'total')::bigint),'incidents_open',sum((x->'incidents'->>'open')::bigint),'incidents_closed',sum((x->'incidents'->>'closed')::bigint),'attendance_total',sum((x->'attendance'->>'total')::bigint),'patrols_total',sum((x->'patrols'->>'total')::bigint),'work_open',sum((x->'work'->>'open')::bigint),'devices_total',sum((x->'devices'->>'total')::bigint),'warnings',sum((x->>'warnings')::bigint),'fire_source_events',sum((x->>'fire_source_events')::bigint)) into totals from jsonb_array_elements(reports) q(x);
 return jsonb_build_object('organization_id',p_org,'start',p_start,'end',p_end,'generated_at',now(),'authorized_site_count',sites_count,'totals',totals,'sites',reports);
end $r$;
revoke all on function public.sec_org_report(uuid,timestamptz,timestamptz) from public,anon;
grant execute on function public.sec_org_report(uuid,timestamptz,timestamptz) to authenticated;


-- SOURCE docs/naxa-security/contracts/erp-execution-candidate.sql


create table public.sec_shifts(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,agent_id uuid not null references auth.users(id),created_by uuid not null references auth.users(id),
 label text not null check(length(trim(label)) between 1 and 120),starts_at timestamptz not null,ends_at timestamptz not null,
 state text not null default 'planned' check(state in ('planned','accepted','completed','cancelled')),created_at timestamptz not null default now(),
 check(ends_at>starts_at and ends_at-starts_at<=interval '24 hours'),foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create index sec_shifts_agent on public.sec_shifts(organization_id,agent_id,starts_at,ends_at);
create table public.sec_maintenance_details(
 order_id uuid primary key references public.sec_work_orders(id),organization_id uuid not null,site_id uuid not null,device_id uuid not null,
 technician_id uuid not null references auth.users(id),scheduled_at timestamptz not null,diagnosis text,completed_at timestamptz,
 cost_fcfa bigint check(cost_fcfa between 0 and 100000000),reviewer_id uuid references auth.users(id),reviewed_at timestamptz,
 foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id)
);
create table public.sec_erp_events(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,actor_id uuid not null references auth.users(id),operation text not null,target_id uuid,detail_hash text not null,receipt jsonb not null,created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_shifts enable row level security;
revoke all on public.sec_shifts from public,anon,authenticated;
grant select on public.sec_shifts to authenticated;
alter table public.sec_maintenance_details enable row level security;
revoke all on public.sec_maintenance_details from public,anon,authenticated;
grant select on public.sec_maintenance_details to authenticated;
alter table public.sec_erp_events enable row level security;
revoke all on public.sec_erp_events from public,anon,authenticated;
grant select on public.sec_erp_events to authenticated;
create policy sec_shift_read on public.sec_shifts for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (agent_id=auth.uid() and sec_private.field_role(organization_id,site_id)='operator'));
create policy sec_maintenance_detail_read on public.sec_maintenance_details for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (technician_id=auth.uid() and sec_private.field_role(organization_id,site_id)='operator'));
create policy sec_erp_event_read on public.sec_erp_events for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (actor_id=auth.uid() and sec_private.field_role(organization_id,site_id)='operator'));
create function sec_private.erp_action(p_org uuid,p_site uuid,p_event uuid,p_op text,p_target uuid,p_detail jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare r text;old public.sec_erp_events%rowtype;h text;out jsonb;sh public.sec_shifts%rowtype;w public.sec_work_orders%rowtype;m public.sec_maintenance_details%rowtype;agent uuid;dev uuid;st timestamptz;en timestamptz;label_value text;diag text;amount bigint;next_state text;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager','operator') or p_event is null or p_op is null or jsonb_typeof(p_detail) is distinct from 'object' or octet_length(p_detail::text)>4096 then raise exception 'denied' using errcode='42501';end if;
 if p_op in ('shift_create','shift_cancel','maintenance_assign','maintenance_review') and r not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
 h:=encode(sha256(convert_to(p_detail::text,'UTF8')),'hex');perform pg_advisory_xact_lock(hashtextextended(p_event::text,9));
 select * into old from public.sec_erp_events where id=p_event;
 if found then
  if old.organization_id<>p_org or old.site_id<>p_site or old.actor_id<>auth.uid() or old.operation<>p_op or old.target_id is distinct from p_target or old.detail_hash<>h then raise exception 'event conflict' using errcode='23505';end if;return old.receipt;
 end if;
 if p_op='shift_create' then
  if p_target is not null or p_detail-'agent_id'-'label'-'starts_at'-'ends_at'<>'{}'::jsonb then raise exception 'invalid shift' using errcode='22023';end if;
  agent:=(p_detail->>'agent_id')::uuid;st:=(p_detail->>'starts_at')::timestamptz;en:=(p_detail->>'ends_at')::timestamptz;label_value:=trim(coalesce(p_detail->>'label',''));
  if st is null or en is null or st<now()-interval '1 minute' or en<=st or en-st>interval '24 hours' or length(label_value) not between 1 and 120 then raise exception 'invalid schedule' using errcode='22023';end if;
  if not exists(select 1 from public.sec_site_memberships sm join public.sec_memberships x using(organization_id,user_id) where sm.organization_id=p_org and sm.site_id=p_site and sm.user_id=agent and sm.active and x.active and x.role in ('owner','manager','operator')) then raise exception 'agent denied' using errcode='42501';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||agent::text,10));
  if exists(select 1 from public.sec_shifts where organization_id=p_org and agent_id=agent and state<>'cancelled' and starts_at<en and ends_at>st) then raise exception 'shift overlap' using errcode='23505';end if;
  insert into public.sec_shifts(id,organization_id,site_id,agent_id,created_by,label,starts_at,ends_at) values(p_event,p_org,p_site,agent,auth.uid(),label_value,st,en);
  out:=jsonb_build_object('target_id',p_event,'state','planned');
 elsif p_op in ('shift_accept','shift_complete','shift_cancel') then
  if p_detail<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  select * into sh from public.sec_shifts where id=p_target and organization_id=p_org and site_id=p_site for update;
  if not found then raise exception 'shift denied' using errcode='42501';end if;
  if p_op='shift_accept' and sh.agent_id=auth.uid() and sh.state='planned' and now()<sh.ends_at then next_state:='accepted';
  elsif p_op='shift_complete' and sh.agent_id=auth.uid() and sh.state='accepted' and now()>=sh.ends_at then next_state:='completed';
  elsif p_op='shift_cancel' and sh.state in ('planned','accepted') then next_state:='cancelled';
  else raise exception 'invalid shift transition' using errcode='22023';end if;
  update public.sec_shifts set state=next_state where id=sh.id;out:=jsonb_build_object('target_id',sh.id,'state',next_state,'attendance_certified',false);
 elsif p_op in ('maintenance_assign','maintenance_start','maintenance_complete','maintenance_review') then
  select * into w from public.sec_work_orders where id=p_target and organization_id=p_org and site_id=p_site for update;
  if not found then raise exception 'order denied' using errcode='42501';end if;
  select * into m from public.sec_maintenance_details where order_id=w.id for update;
  if p_op='maintenance_assign' then
   if w.state<>'requested' or m.order_id is not null or p_detail-'device_id'-'technician_id'-'scheduled_at'<>'{}'::jsonb then raise exception 'invalid assignment' using errcode='22023';end if;
   dev:=(p_detail->>'device_id')::uuid;agent:=(p_detail->>'technician_id')::uuid;st:=(p_detail->>'scheduled_at')::timestamptz;
   if st is null or st<now()-interval '1 minute' or not exists(select 1 from public.sec_devices where id=dev and organization_id=p_org and site_id=p_site) or not exists(select 1 from public.sec_site_memberships sm join public.sec_memberships x using(organization_id,user_id) where sm.organization_id=p_org and sm.site_id=p_site and sm.user_id=agent and sm.active and x.active and x.role in ('owner','manager','operator')) then raise exception 'assignment denied' using errcode='42501';end if;
   insert into public.sec_maintenance_details(order_id,organization_id,site_id,device_id,technician_id,scheduled_at) values(w.id,p_org,p_site,dev,agent,st);
   update public.sec_work_orders set state='assigned' where id=w.id;next_state:='assigned';
  elsif p_op='maintenance_start' and w.state='assigned' and m.technician_id=auth.uid() and p_detail='{}'::jsonb then
   update public.sec_work_orders set state='in_progress' where id=w.id;next_state:='in_progress';
  elsif p_op='maintenance_complete' and w.state='in_progress' and m.technician_id=auth.uid() and m.completed_at is null and p_detail-'diagnosis'-'cost_fcfa'='{}'::jsonb then
   diag:=trim(coalesce(p_detail->>'diagnosis',''));if length(diag) not between 1 and 1000 or jsonb_typeof(p_detail->'cost_fcfa') is distinct from 'number' or (p_detail->>'cost_fcfa') !~ '^[0-9]+$' then raise exception 'invalid completion' using errcode='22023';end if;
   amount:=(p_detail->>'cost_fcfa')::bigint;
   if amount not between 0 and 100000000 then raise exception 'invalid cost' using errcode='22023';end if;
   update public.sec_maintenance_details set diagnosis=diag,cost_fcfa=amount,completed_at=now() where order_id=w.id;next_state:='pending_review';
  elsif p_op='maintenance_review' and w.state='in_progress' and m.completed_at is not null and m.reviewer_id is null and m.technician_id<>auth.uid() and p_detail='{}'::jsonb then
   update public.sec_maintenance_details set reviewer_id=auth.uid(),reviewed_at=now() where order_id=w.id;
   update public.sec_work_orders set state='completed' where id=w.id;next_state:='completed';
  else raise exception 'invalid maintenance transition' using errcode='22023';end if;
  out:=jsonb_build_object('target_id',w.id,'state',next_state,'device_certified',false);
 else raise exception 'unknown operation' using errcode='22023';end if;
 out:=out||jsonb_build_object('event_id',p_event,'organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_op);
 insert into public.sec_erp_events(id,organization_id,site_id,actor_id,operation,target_id,detail_hash,receipt) values(p_event,p_org,p_site,auth.uid(),p_op,p_target,h,out);return out;
end $f$;
revoke all on function sec_private.erp_action(uuid,uuid,uuid,text,uuid,jsonb) from public,anon,authenticated;
grant execute on function sec_private.erp_action(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;
create function public.sec_erp_action(p_org uuid,p_site uuid,p_event uuid,p_op text,p_target uuid,p_detail jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.erp_action(p_org,p_site,p_event,p_op,p_target,p_detail)$r$;
revoke all on function public.sec_erp_action(uuid,uuid,uuid,text,uuid,jsonb) from public,anon;
grant execute on function public.sec_erp_action(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;
-- Prevent the older transition path from bypassing the detailed technician workflow once attached.
create function sec_private.guard_maintenance_review() returns trigger language plpgsql set search_path=pg_catalog as $g$
declare d public.sec_maintenance_details%rowtype;
begin
 if new.state is distinct from old.state and new.state in ('assigned','in_progress','completed') then
  select * into d from public.sec_maintenance_details where order_id=new.id and organization_id=new.organization_id and site_id=new.site_id;
  if not found then raise exception 'detailed assignment required' using errcode='22023';end if;
  if new.state='in_progress' and d.technician_id is distinct from auth.uid() then raise exception 'technician required' using errcode='42501';end if;
  if new.state='completed' and (d.completed_at is null or d.reviewed_at is null or d.reviewer_id is distinct from auth.uid()) then raise exception 'review required' using errcode='22023';end if;
 end if;
 return new;
end $g$;
create trigger sec_maintenance_review_guard before update on public.sec_work_orders for each row execute function sec_private.guard_maintenance_review();


-- SOURCE docs/naxa-security/contracts/visitor-pass-candidate.sql


create table public.sec_visit_passes(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,register_id uuid not null references public.sec_service_register(id),
 created_by uuid not null references auth.users(id),issued_at timestamptz not null default now(),expires_at timestamptz not null,
 used_at timestamptz,revoked_at timestamptz,check(expires_at>issued_at),foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
create table sec_private.visit_pass_hashes(pass_id uuid primary key references public.sec_visit_passes(id),digest text not null unique check(digest ~ '^[a-f0-9]{64}$'));
revoke all on sec_private.visit_pass_hashes from public,anon,authenticated;
alter table public.sec_visit_passes enable row level security;
revoke all on public.sec_visit_passes from public,anon,authenticated;
grant select on public.sec_visit_passes to authenticated;
create policy visit_pass_read on public.sec_visit_passes for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager'));
create function sec_private.visit_pass(p_org uuid,p_site uuid,p_event uuid,p_op text,p_target uuid,p_detail jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare r text;v public.sec_visit_passes%rowtype;reg public.sec_service_register%rowtype;prior public.sec_service_action_log%rowtype;h text;token text;expiry timestamptz;out jsonb;passage_id uuid;last_direction text;reg_id uuid;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager','operator') or p_event is null or p_target is null or p_op is null or jsonb_typeof(p_detail) is distinct from 'object' or octet_length(p_detail::text)>1024 then raise exception 'denied' using errcode='42501';end if;
 if p_op in ('issue','revoke') and r not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
 h:=encode(sha256(convert_to(p_detail::text,'UTF8')),'hex');
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,11));
 select * into prior from public.sec_service_action_log where id=p_event;
 if found then
  if prior.actor_id<>auth.uid() or prior.organization_id<>p_org or prior.site_id<>p_site or prior.operation<>'visit_'||p_op or prior.target_id<>p_target or prior.detail_hash<>h then raise exception 'event conflict' using errcode='23505';end if;return prior.receipt;
 end if;
 if p_op='issue' then
  if p_detail-'token'-'minutes'<>'{}'::jsonb or jsonb_typeof(p_detail->'minutes') is distinct from 'number' or (p_detail->>'minutes') !~ '^[0-9]+$' then raise exception 'invalid pass' using errcode='22023';end if;
  token:=p_detail->>'token';
  if token is null or token !~ '^[a-f0-9]{64}$' or (p_detail->>'minutes')::integer not between 1 and 120 then raise exception 'invalid pass' using errcode='22023';end if;
  select * into reg from public.sec_service_register where id=p_target and organization_id=p_org and site_id=p_site and kind in ('visitor','vehicle') for update;
  if not found or reg.cancelled_at is not null then raise exception 'register denied' using errcode='42501';end if;
  expiry:=least(now()+make_interval(mins=>(p_detail->>'minutes')::integer),reg.recorded_at+make_interval(mins=>(reg.details->>'duration_minutes')::integer));
  if expiry<=now() then raise exception 'expired visit' using errcode='22023';end if;
  if exists(select 1 from public.sec_visit_passes where register_id=reg.id and used_at is null and revoked_at is null and expires_at>now()) then raise exception 'active pass exists' using errcode='23505';end if;
  insert into public.sec_visit_passes(id,organization_id,site_id,register_id,created_by,expires_at) values(p_event,p_org,p_site,reg.id,auth.uid(),expiry) returning * into v;
  insert into sec_private.visit_pass_hashes values(v.id,encode(sha256(convert_to(token,'UTF8')),'hex'));
 elsif p_op in ('consume','consume_entry') then
  if p_detail-'token'<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  token:=p_detail->>'token';
  if token is null or token !~ '^[a-f0-9]{64}$' then raise exception 'invalid pass' using errcode='22023';end if;
  -- Lock the register first, like field passage and issuance; serialize the two workflows.
  select register_id into reg_id from public.sec_visit_passes where id=p_target and organization_id=p_org and site_id=p_site;
  if not found then raise exception 'pass not available' using errcode='42501';end if;
  select * into reg from public.sec_service_register where id=reg_id and organization_id=p_org and site_id=p_site for update;
  if not found or reg.cancelled_at is not null then raise exception 'pass not available' using errcode='42501';end if;
  select * into v from public.sec_visit_passes where id=p_target and organization_id=p_org and site_id=p_site for update;
  if not found or v.revoked_at is not null or v.used_at is not null or v.expires_at<=now() or not exists(select 1 from sec_private.visit_pass_hashes where pass_id=v.id and digest=encode(sha256(convert_to(token,'UTF8')),'hex')) then raise exception 'pass not available' using errcode='42501';end if;
  if p_op='consume_entry' then
   select direction into last_direction from public.sec_passage_logs where register_id=reg.id order by sequence desc limit 1;
   if last_direction='entry' or now()>reg.recorded_at+make_interval(mins=>(reg.details->>'duration_minutes')::integer) then raise exception 'entry unavailable' using errcode='22023';end if;
   insert into public.sec_passage_logs(organization_id,site_id,register_id,actor_id,direction) values(p_org,p_site,reg.id,auth.uid(),'entry') returning id into passage_id;
  end if;
  update public.sec_visit_passes set used_at=now() where id=v.id returning * into v;
 elsif p_op='revoke' then
  if p_detail<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  select * into v from public.sec_visit_passes where id=p_target and organization_id=p_org and site_id=p_site for update;
  if not found or v.used_at is not null then raise exception 'pass not available' using errcode='42501';end if;
  update public.sec_visit_passes set revoked_at=coalesce(revoked_at,now()) where id=v.id returning * into v;
 else raise exception 'unknown action' using errcode='22023';end if;
 out:=jsonb_build_object('event_id',p_event,'organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_op,'pass_id',v.id,'register_id',v.register_id,'expires_at',v.expires_at,'state',case p_op when 'issue' then 'issued' when 'consume' then 'checked' when 'consume_entry' then 'entered' else 'revoked' end,'physical_access',false);
 if p_op='consume_entry' then out:=out||jsonb_build_object('passage_id',passage_id);end if;
 insert into public.sec_service_action_log(id,organization_id,site_id,actor_id,operation,target_id,detail_hash,receipt) values(p_event,p_org,p_site,auth.uid(),'visit_'||p_op,p_target,h,out);
 return out;
end $f$;
revoke all on function sec_private.visit_pass(uuid,uuid,uuid,text,uuid,jsonb) from public,anon,authenticated;
grant execute on function sec_private.visit_pass(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;
create function public.sec_visit_pass(p_org uuid,p_site uuid,p_event uuid,p_op text,p_target uuid,p_detail jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.visit_pass(p_org,p_site,p_event,p_op,p_target,p_detail)$r$;
revoke all on function public.sec_visit_pass(uuid,uuid,uuid,text,uuid,jsonb) from public,anon;
grant execute on function public.sec_visit_pass(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;


-- SOURCE docs/naxa-security/contracts/audit-timeline-candidate.sql


create view public.sec_audit_timeline with(security_invoker=true) as
 select 'field'::text as source,id,organization_id,site_id,actor_id,operation,coalesce(result->>'state','recorded') as state,created_at from public.sec_field_events
 union all select 'service',id,organization_id,site_id,actor_id,operation,coalesce(receipt->>'state','recorded'),created_at from public.sec_service_action_log
 union all select 'erp',id,organization_id,site_id,actor_id,operation,coalesce(receipt->>'state','recorded'),created_at from public.sec_erp_events
 union all select 'support',id,organization_id,site_id,actor_id,operation,coalesce(receipt->>'state','recorded'),created_at from public.sec_support_events
 union all select 'fire_ack',event_id,organization_id,site_id,actor_id,'acknowledge','recorded',created_at from public.sec_fire_acknowledgments
 union all select 'admin',id,organization_id,site_id,actor_id,'site_membership',case when enabled then 'enabled' else 'revoked' end,created_at from public.sec_site_admin_log;
revoke all on public.sec_audit_timeline from public,anon,authenticated;
grant select on public.sec_audit_timeline to authenticated;


-- SOURCE docs/naxa-security/contracts/activity-notifications-candidate.sql


create table public.sec_activity_notifications(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,user_id uuid not null references auth.users(id),
 source text not null check(source in ('support','shift','safety','fire','warning','alarm')),
 source_id uuid not null,event_type text not null,created_at timestamptz not null default now(),read_at timestamptz,
 unique(user_id,source,source_id,event_type),foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_activity_notifications enable row level security;
revoke all on public.sec_activity_notifications from public,anon,authenticated;
grant select on public.sec_activity_notifications to authenticated;
create policy activity_read on public.sec_activity_notifications for select to authenticated using(user_id=auth.uid() and sec_private.field_role(organization_id,site_id) in ('owner','manager','operator'));
create index sec_activity_scope on public.sec_activity_notifications(organization_id,site_id,user_id,created_at desc);
create function sec_private.activity_notify() returns trigger language plpgsql security definer set search_path=pg_catalog as $f$
declare audience uuid;kind text;event_name text;source_id uuid;org uuid;site uuid;
begin
 org:=new.organization_id;site:=new.site_id;source_id:=new.id;
 if TG_TABLE_NAME='sec_support_events' then
  kind:='support';event_name:=new.operation;
  select case when c.requester_id=new.actor_id then c.agent_id else c.requester_id end into audience from public.sec_support_cases c where c.id=new.case_id and c.organization_id=org and c.site_id=site;
 elsif TG_TABLE_NAME='sec_shifts' then
  kind:='shift';event_name:=new.state;audience:=new.agent_id;
  if TG_OP='UPDATE' then if old.state=new.state then return new;end if;end if;
 elsif TG_TABLE_NAME='sec_internal_safety' then
  kind:='safety';event_name:=new.state;
  if TG_OP='UPDATE' then if old.state=new.state then return new;end if;audience:=new.reporter_id;end if;
 elsif TG_TABLE_NAME='sec_fire_events' then
  kind:='fire';event_name:=new.source_state;
 elsif TG_TABLE_NAME='sec_observation_alerts' then
  kind:='warning';event_name:=new.kind;
 else return new;end if;
 insert into public.sec_activity_notifications(organization_id,site_id,user_id,source,source_id,event_type)
 select org,site,m.user_id,kind,source_id,event_name
 from public.sec_memberships m join public.sec_site_memberships sm using(organization_id,user_id)
 join public.sec_sites s on s.id=sm.site_id and s.organization_id=sm.organization_id
 join public.sec_organizations o on o.id=s.organization_id
 where m.organization_id=org and sm.site_id=site and m.active and sm.active and s.active and o.active and m.role in ('owner','manager','operator')
 and ((audience is not null and m.user_id=audience) or (kind='support' and event_name='transfer' and exists(select 1 from public.sec_support_cases c where c.id=(to_jsonb(new)->>'case_id')::uuid and c.organization_id=org and c.site_id=site and c.agent_id=m.user_id)) or (audience is null and kind in ('safety','fire','warning') and m.role in ('owner','manager')))
 on conflict do nothing;
 return new;
end $f$;
revoke all on function sec_private.activity_notify() from public,anon,authenticated;
create trigger activity_support after insert on public.sec_support_events for each row execute function sec_private.activity_notify();
create trigger activity_shift after insert or update of state on public.sec_shifts for each row execute function sec_private.activity_notify();
create trigger activity_safety after insert or update of state on public.sec_internal_safety for each row execute function sec_private.activity_notify();
create trigger activity_fire after insert on public.sec_fire_events for each row execute function sec_private.activity_notify();
create trigger activity_warning after insert on public.sec_observation_alerts for each row execute function sec_private.activity_notify();
create function sec_private.read_activity(p_org uuid,p_site uuid,p_id uuid) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare n public.sec_activity_notifications%rowtype;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 update public.sec_activity_notifications set read_at=coalesce(read_at,now()) where id=p_id and organization_id=p_org and site_id=p_site and user_id=auth.uid() returning * into n;
 if not found then raise exception 'notification denied' using errcode='42501';end if;
 return to_jsonb(n);
end $f$;
revoke all on function sec_private.read_activity(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.read_activity(uuid,uuid,uuid) to authenticated;
create function public.sec_read_activity(p_org uuid,p_site uuid,p_id uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.read_activity(p_org,p_site,p_id)$r$;
revoke all on function public.sec_read_activity(uuid,uuid,uuid) from public,anon;
grant execute on function public.sec_read_activity(uuid,uuid,uuid) to authenticated;

-- External delivery intent only: no provider call, no destination or sensitive payload.
create table sec_private.activity_channel_preferences(
 organization_id uuid not null,site_id uuid not null,user_id uuid not null references auth.users(id),
 channel text not null check(channel in ('fcm','web_push','sms','whatsapp','email')),
 enabled boolean not null default false,updated_at timestamptz not null default now(),
 primary key(organization_id,site_id,user_id,channel),
 foreign key(organization_id,site_id,user_id) references public.sec_site_memberships(organization_id,site_id,user_id)
);
create table sec_private.activity_delivery_intents(
 notification_id uuid not null references public.sec_activity_notifications(id) on delete cascade,
 channel text not null check(channel in ('fcm','web_push','sms','whatsapp','email')),
 state text not null default 'pending' check(state in ('pending','cancelled')),
 created_at timestamptz not null default now(),expires_at timestamptz not null,
 primary key(notification_id,channel),check(expires_at>created_at)
);
revoke all on sec_private.activity_channel_preferences,sec_private.activity_delivery_intents from public,anon,authenticated;
create function sec_private.set_activity_channel(p_org uuid,p_site uuid,p_channel text,p_enabled boolean) returns jsonb
 language plpgsql security definer set search_path=pg_catalog as $f$
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 if p_channel is null or p_channel not in ('fcm','web_push','sms','whatsapp','email') or p_enabled is null then raise exception 'invalid channel' using errcode='22023';end if;
 -- Serialize consent changes and enqueue per recipient/site, including first opt-in.
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text||':'||auth.uid()::text,26));
 insert into sec_private.activity_channel_preferences(organization_id,site_id,user_id,channel,enabled)
 values(p_org,p_site,auth.uid(),p_channel,p_enabled)
 on conflict(organization_id,site_id,user_id,channel) do update set enabled=excluded.enabled,updated_at=now();
 if not p_enabled then
  update sec_private.activity_delivery_intents d set state='cancelled' from public.sec_activity_notifications n
   where d.notification_id=n.id and n.organization_id=p_org and n.site_id=p_site and n.user_id=auth.uid() and d.channel=p_channel and d.state='pending';
 end if;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'user_id',auth.uid(),'channel',p_channel,'enabled',p_enabled);
end $f$;
revoke all on function sec_private.set_activity_channel(uuid,uuid,text,boolean) from public,anon,authenticated;
grant execute on function sec_private.set_activity_channel(uuid,uuid,text,boolean) to authenticated;
create function public.sec_set_activity_channel(p_org uuid,p_site uuid,p_channel text,p_enabled boolean) returns jsonb
 language sql security invoker set search_path=pg_catalog as $f$select sec_private.set_activity_channel(p_org,p_site,p_channel,p_enabled)$f$;
revoke all on function public.sec_set_activity_channel(uuid,uuid,text,boolean) from public,anon;
grant execute on function public.sec_set_activity_channel(uuid,uuid,text,boolean) to authenticated;
create function sec_private.queue_activity_delivery() returns trigger language plpgsql security definer set search_path=pg_catalog as $f$
begin
 perform pg_advisory_xact_lock(hashtextextended(new.organization_id::text||':'||new.site_id::text||':'||new.user_id::text,26));
 insert into sec_private.activity_delivery_intents(notification_id,channel,expires_at)
 select new.id,p.channel,now()+interval '24 hours' from sec_private.activity_channel_preferences p
 where p.organization_id=new.organization_id and p.site_id=new.site_id and p.user_id=new.user_id and p.enabled
 on conflict do nothing;
 return new;
end $f$;
revoke all on function sec_private.queue_activity_delivery() from public,anon,authenticated;
create trigger activity_delivery_queue after insert on public.sec_activity_notifications for each row execute function sec_private.queue_activity_delivery();
-- Private view for future trusted dispatch adapter: expired, revoked or disabled intents are never eligible.
create view sec_private.activity_delivery_eligible with (security_invoker=true) as
 select d.notification_id,d.channel,d.created_at,d.expires_at,n.organization_id,n.site_id,n.user_id,n.source
 from sec_private.activity_delivery_intents d join public.sec_activity_notifications n on n.id=d.notification_id
 join sec_private.activity_channel_preferences p on p.organization_id=n.organization_id and p.site_id=n.site_id and p.user_id=n.user_id and p.channel=d.channel
 join public.sec_memberships m on m.organization_id=n.organization_id and m.user_id=n.user_id
 join public.sec_site_memberships sm on sm.organization_id=n.organization_id and sm.site_id=n.site_id and sm.user_id=n.user_id
 join public.sec_sites s on s.organization_id=n.organization_id and s.id=n.site_id
 join public.sec_organizations o on o.id=n.organization_id
 where d.state='pending' and d.expires_at>now() and p.enabled and m.active and sm.active and s.active and o.active and m.role in ('owner','manager','operator');
revoke all on sec_private.activity_delivery_eligible from public,anon,authenticated;
create function sec_private.activity_channels(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $f$
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'user_id',auth.uid(),'channels',(select jsonb_object_agg(c.channel,coalesce(p.enabled,false)) from unnest(array['fcm','web_push','sms','whatsapp','email']) c(channel) left join sec_private.activity_channel_preferences p on p.organization_id=p_org and p.site_id=p_site and p.user_id=auth.uid() and p.channel=c.channel));
end $f$;
revoke all on function sec_private.activity_channels(uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.activity_channels(uuid,uuid) to authenticated;
create function public.sec_activity_channels(p_org uuid,p_site uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.activity_channels(p_org,p_site)$r$;
revoke all on function public.sec_activity_channels(uuid,uuid) from public,anon;
grant execute on function public.sec_activity_channels(uuid,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/extended-report-candidate.sql


create or replace function public.sec_site_report(p_org uuid,p_site uuid,p_start timestamptz,p_end timestamptz) returns jsonb language plpgsql security invoker set search_path=pg_catalog as $r$
declare out jsonb;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager') then raise exception 'report denied' using errcode='42501';end if;
 if p_start is null or p_end is null or p_end<=p_start or p_end-p_start>interval '366 days' or p_end>now()+interval '1 minute' then raise exception 'invalid period' using errcode='22023';end if;
 select jsonb_build_object('organization_id',p_org,'site_id',p_site,'start',p_start,'end',p_end,'generated_at',now(),
 'incidents',(select jsonb_build_object('total',count(*),'open',count(*) filter(where state<>'closed'),'critical',count(*) filter(where priority='P1'),'closed',count(*) filter(where state='closed')) from public.sec_incidents where organization_id=p_org and site_id=p_site and occurred_at>=p_start and occurred_at<p_end),
 'attendance',(select jsonb_build_object('total',count(*),'reviewed',count(*) filter(where state='reviewed'),'rejected',count(*) filter(where state='rejected'),'pending',count(*) filter(where state='pending_review')) from public.sec_attendance_drafts where organization_id=p_org and site_id=p_site and observed_at>=p_start and observed_at<p_end),
 'patrols',(select jsonb_build_object('total',count(*),'reviewed',count(*) filter(where state='reviewed'),'running',count(*) filter(where state='running'),'overdue',count(*) filter(where state in ('planned','running') and ends_at<now()),'anomalies',(select count(*) from public.sec_field_events e where e.organization_id=p_org and e.site_id=p_site and e.operation='patrol_anomaly' and e.created_at>=p_start and e.created_at<p_end)) from public.sec_patrols where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'work',(select jsonb_build_object('total',count(*),'completed',count(*) filter(where state='completed'),'open',count(*) filter(where state not in ('completed','cancelled'))) from public.sec_work_orders where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'passages',(select jsonb_build_object('entries',count(*) filter(where direction='entry'),'exits',count(*) filter(where direction='exit')) from public.sec_passage_logs where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'warnings',(select count(*) from public.sec_observation_alerts where organization_id=p_org and site_id=p_site and observed_at>=p_start and observed_at<p_end),
 'fire_source_events',(select count(*) from public.sec_fire_events where organization_id=p_org and site_id=p_site and observed_at>=p_start and observed_at<p_end),
 'devices',(select jsonb_build_object('total',count(*),'recent_contact',count(*) filter(where observed_at between now()-interval '120 seconds' and now()),'unknown_contact',count(*) filter(where observed_at is null or observed_at<now()-interval '120 seconds' or observed_at>now())) from public.sec_devices where organization_id=p_org and site_id=p_site),
 'audit_events',(select count(*) from public.sec_audit_timeline where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'shifts',(select jsonb_build_object('total',count(*),'accepted',count(*) filter(where state='accepted'),'completed',count(*) filter(where state='completed'),'cancelled',count(*) filter(where state='cancelled')) from public.sec_shifts where organization_id=p_org and site_id=p_site and starts_at>=p_start and starts_at<p_end),
 'maintenance',(select jsonb_build_object('reviewed',count(*),'reviewed_cost_fcfa',coalesce(sum(cost_fcfa),0)) from public.sec_maintenance_details where organization_id=p_org and site_id=p_site and reviewed_at>=p_start and reviewed_at<p_end),
 'safety',(select jsonb_build_object('total',count(*),'closed',count(*) filter(where state='closed')) from public.sec_internal_safety where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'visitor_passes',(select jsonb_build_object('issued',count(*),'used',count(*) filter(where used_at is not null),'revoked',count(*) filter(where revoked_at is not null)) from public.sec_visit_passes where organization_id=p_org and site_id=p_site and issued_at>=p_start and issued_at<p_end),
 'confirmed_payments',(select jsonb_build_object('count',count(*),'amount_fcfa',coalesce(sum(amount_fcfa),0)) from public.sec_payment_receipts where organization_id=p_org and site_id=p_site and provider_confirmed_at>=p_start and provider_confirmed_at<p_end),
 'subscriptions',(select jsonb_build_object('active_at_end',count(*) filter(where starts_at<=p_end and ends_at>p_end),'started',count(*) filter(where starts_at>=p_start and starts_at<p_end)) from public.sec_subscriptions where organization_id=p_org and site_id=p_site),
 'register',(select jsonb_build_object('visitors',count(*) filter(where kind='visitor'),'vehicles',count(*) filter(where kind='vehicle'),'partners',count(*) filter(where kind='partner'),'compatibility',count(*) filter(where kind='compatibility')) from public.sec_service_register where organization_id=p_org and site_id=p_site and recorded_at>=p_start and recorded_at<p_end),
 'visible_support_cases',(select count(*) from public.sec_support_cases where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'personal_notifications',(select count(*) from public.sec_activity_notifications where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'diagnostics',(select jsonb_build_object('total',count(*),'completed',count(*) filter(where state='completed'),'expired_or_overdue',count(*) filter(where state='expired' or (state in ('requested','authorized') and expires_at<=now()))) from public.sec_diagnostic_requests where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'fire_states',(select jsonb_build_object('alarm',count(*) filter(where source_state='alarm'),'prealarm',count(*) filter(where source_state='prealarm'),'evacuation',count(*) filter(where source_state='evacuation'),'fault',count(*) filter(where source_state='fault'),'restored',count(*) filter(where source_state='restored')) from public.sec_fire_events where organization_id=p_org and site_id=p_site and observed_at>=p_start and observed_at<p_end),
 'telemetry',(select jsonb_build_object('total',count(*),'online',count(*) filter(where status='online'),'offline',count(*) filter(where status='offline'),'fault',count(*) filter(where status='fault')) from public.sec_device_observations where organization_id=p_org and site_id=p_site and observed_at>=p_start and observed_at<p_end),
 'geofences_created',(select count(*) from public.sec_geofences where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'personal_evidence',(select count(*) from public.sec_evidence_files where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end),
 'personal_media_grants',(select count(*) from public.sec_media_grants where organization_id=p_org and site_id=p_site and created_at>=p_start and created_at<p_end)
 ) into out;
 return out;
end $r$;
revoke all on function public.sec_site_report(uuid,uuid,timestamptz,timestamptz) from public,anon;
grant execute on function public.sec_site_report(uuid,uuid,timestamptz,timestamptz) to authenticated;
-- Multi-site reporting over authorized sites only. No access granted by the aggregate.
create or replace function public.sec_org_report(p_org uuid,p_start timestamptz,p_end timestamptz) returns jsonb language plpgsql security invoker set search_path=pg_catalog as $r$
declare reports jsonb; totals jsonb; sites_count integer;
begin
 if p_start is null or p_end is null or p_end<=p_start or p_end-p_start>interval '366 days' or p_end>now()+interval '1 minute' then raise exception 'invalid period' using errcode='22023';end if;
 select coalesce(jsonb_agg(public.sec_site_report(p_org,s.id,p_start,p_end)||jsonb_build_object('site_name',s.name) order by s.id),'[]'::jsonb) into reports
 from public.sec_sites s where s.organization_id=p_org and sec_private.field_role(p_org,s.id) in ('owner','manager');
 sites_count:=jsonb_array_length(reports);
 if sites_count=0 then raise exception 'report denied' using errcode='42501';end if;
 select jsonb_build_object('incidents_total',sum((x->'incidents'->>'total')::bigint),'incidents_open',sum((x->'incidents'->>'open')::bigint),'incidents_closed',sum((x->'incidents'->>'closed')::bigint),'attendance_total',sum((x->'attendance'->>'total')::bigint),'patrols_total',sum((x->'patrols'->>'total')::bigint),'work_open',sum((x->'work'->>'open')::bigint),'devices_total',sum((x->'devices'->>'total')::bigint),'warnings',sum((x->>'warnings')::bigint),'fire_source_events',sum((x->>'fire_source_events')::bigint),
 'shifts_total',sum((x->'shifts'->>'total')::bigint),'maintenance_reviewed',sum((x->'maintenance'->>'reviewed')::bigint),'maintenance_cost_fcfa',sum((x->'maintenance'->>'reviewed_cost_fcfa')::bigint),
 'safety_total',sum((x->'safety'->>'total')::bigint),'visitor_passes_issued',sum((x->'visitor_passes'->>'issued')::bigint),
 'confirmed_payments_count',sum((x->'confirmed_payments'->>'count')::bigint),'confirmed_payments_fcfa',sum((x->'confirmed_payments'->>'amount_fcfa')::bigint),
 'active_subscriptions',sum((x->'subscriptions'->>'active_at_end')::bigint),'audit_events_visible',sum((x->>'audit_events')::bigint),
 'incidents_critical',sum((x->'incidents'->>'critical')::bigint),
 'attendance_reviewed',sum((x->'attendance'->>'reviewed')::bigint),'attendance_rejected',sum((x->'attendance'->>'rejected')::bigint),'attendance_pending',sum((x->'attendance'->>'pending')::bigint),
 'patrols_reviewed',sum((x->'patrols'->>'reviewed')::bigint),'patrols_running',sum((x->'patrols'->>'running')::bigint),'patrols_overdue',sum((x->'patrols'->>'overdue')::bigint),'patrol_anomalies',sum((x->'patrols'->>'anomalies')::bigint),
 'work_total',sum((x->'work'->>'total')::bigint),'work_completed',sum((x->'work'->>'completed')::bigint),
 'passages_entries',sum((x->'passages'->>'entries')::bigint),'passages_exits',sum((x->'passages'->>'exits')::bigint),
 'devices_recent_contact',sum((x->'devices'->>'recent_contact')::bigint),'devices_unknown_contact',sum((x->'devices'->>'unknown_contact')::bigint),
 'shifts_accepted',sum((x->'shifts'->>'accepted')::bigint),'shifts_completed',sum((x->'shifts'->>'completed')::bigint),'shifts_cancelled',sum((x->'shifts'->>'cancelled')::bigint),
 'safety_closed',sum((x->'safety'->>'closed')::bigint),'visitor_passes_used',sum((x->'visitor_passes'->>'used')::bigint),'visitor_passes_revoked',sum((x->'visitor_passes'->>'revoked')::bigint),
 'subscriptions_started',sum((x->'subscriptions'->>'started')::bigint),
 'register_visitors',sum((x->'register'->>'visitors')::bigint),'register_vehicles',sum((x->'register'->>'vehicles')::bigint),'register_partners',sum((x->'register'->>'partners')::bigint),'register_compatibility',sum((x->'register'->>'compatibility')::bigint),
 'visible_support_cases',sum((x->>'visible_support_cases')::bigint),'personal_notifications',sum((x->>'personal_notifications')::bigint)) || jsonb_build_object(
 'diagnostics_total',sum((x->'diagnostics'->>'total')::bigint),'diagnostics_completed',sum((x->'diagnostics'->>'completed')::bigint),'diagnostics_expired_or_overdue',sum((x->'diagnostics'->>'expired_or_overdue')::bigint),
 'fire_alarm',sum((x->'fire_states'->>'alarm')::bigint),'fire_prealarm',sum((x->'fire_states'->>'prealarm')::bigint),'fire_evacuation',sum((x->'fire_states'->>'evacuation')::bigint),'fire_fault',sum((x->'fire_states'->>'fault')::bigint),'fire_restored',sum((x->'fire_states'->>'restored')::bigint),
 'telemetry_total',sum((x->'telemetry'->>'total')::bigint),'telemetry_online',sum((x->'telemetry'->>'online')::bigint),'telemetry_offline',sum((x->'telemetry'->>'offline')::bigint),'telemetry_fault',sum((x->'telemetry'->>'fault')::bigint),
 'geofences_created',sum((x->>'geofences_created')::bigint),'personal_evidence',sum((x->>'personal_evidence')::bigint),'personal_media_grants',sum((x->>'personal_media_grants')::bigint)) into totals from jsonb_array_elements(reports) q(x);
 return jsonb_build_object('organization_id',p_org,'start',p_start,'end',p_end,'generated_at',now(),'authorized_site_count',sites_count,'totals',totals,'sites',reports);
end $r$;
revoke all on function public.sec_org_report(uuid,timestamptz,timestamptz) from public,anon;
grant execute on function public.sec_org_report(uuid,timestamptz,timestamptz) to authenticated;


-- SOURCE docs/naxa-security/contracts/audit-page-candidate.sql


create or replace function public.sec_audit_page(p_org uuid,p_site uuid,p_source text,p_before jsonb default null) returns jsonb language plpgsql security invoker set search_path=pg_catalog as $f$
declare result jsonb;cursor_at timestamptz;cursor_source text;cursor_id uuid;cursor_actor uuid;n int;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'audit denied' using errcode='42501';end if;
 if p_source is null or p_source not in ('all','field','service','erp','support','fire_ack','admin','access','catalog') then raise exception 'invalid source' using errcode='22023';end if;
 if p_before is not null and p_before<>'null'::jsonb then
  if jsonb_typeof(p_before)<>'object' or p_before-'created_at'-'source'-'id'-'actor_id'<>'{}'::jsonb then raise exception 'invalid cursor' using errcode='22023';end if;
  cursor_at:=(p_before->>'created_at')::timestamptz;cursor_source:=p_before->>'source';cursor_id:=(p_before->>'id')::uuid;cursor_actor:=(p_before->>'actor_id')::uuid;
  if cursor_at is null or cursor_source is null or cursor_id is null or cursor_actor is null then raise exception 'invalid cursor' using errcode='22023';end if;
 end if;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc,x.source desc,x.id desc,x.actor_id desc),'[]'::jsonb) into result from
 (select * from public.sec_audit_timeline a where a.organization_id=p_org and a.site_id=p_site and (p_source='all' or a.source=p_source) and (cursor_at is null or (a.created_at,a.source,a.id,a.actor_id)<(cursor_at,cursor_source,cursor_id,cursor_actor)) order by a.created_at desc,a.source desc,a.id desc,a.actor_id desc limit 101)x;
 n:=jsonb_array_length(result);
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'source',p_source,'rows',case when n>100 then result-100 else result end,
 'next',case when n>100 then jsonb_build_object('created_at',result->99->'created_at','source',result->99->'source','id',result->99->'id','actor_id',result->99->'actor_id') else null end);
end $f$;
revoke all on function public.sec_audit_page(uuid,uuid,text,jsonb) from public,anon;
grant execute on function public.sec_audit_page(uuid,uuid,text,jsonb) to authenticated;


-- SOURCE docs/naxa-security/contracts/audit-access-candidate.sql


create table public.sec_access_audit(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,site_id uuid not null,actor_id uuid not null references auth.users(id),
 operation text not null check(operation in ('evidence_download','site_members_read','integration_list_read','audit_export','retention_policy_change','environment_threshold_set','environment_threshold_remove','media_grant_revoke','media_open_authorized','alarm_ack','alarm_escalate','alarm_review','evidence_share_create','evidence_share_revoke','evidence_share_download','tracker_config','device_register','device_bind','device_revoke','support_attachment_add','support_attachment_revoke','support_attachment_download','support_agent_enable','support_agent_disable','evidence_inventory_read','evidence_integrity_check','presence_qr_issue','presence_qr_consume','presence_exception_submit','presence_exception_review','evidence_policy_change')),
 object_id uuid,outcome text not null default 'authorized' check(outcome in ('authorized','denied')),created_at timestamptz not null default clock_timestamp(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_access_audit enable row level security;
revoke all on public.sec_access_audit from public,anon,authenticated;
grant select on public.sec_access_audit to authenticated;
create policy sec_access_audit_self on public.sec_access_audit for select to authenticated using(actor_id=auth.uid() and sec_private.field_role(organization_id,site_id) in ('owner','manager','operator'));
create index sec_access_audit_scope on public.sec_access_audit(organization_id,site_id,actor_id,created_at desc,id);
create or replace function sec_private.site_members(p_org uuid,p_site uuid) returns jsonb language plpgsql volatile security definer set search_path=pg_catalog as $q$
declare v jsonb;
begin
 if sec_private.field_role(p_org,p_site) is distinct from 'owner' then
  if sec_private.field_role(p_org,p_site) in ('manager','operator') then insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id,outcome) values(p_org,p_site,auth.uid(),'site_members_read',null,'denied');end if;
  return '[]'::jsonb;
 end if;
 select coalesce(jsonb_agg(jsonb_build_object('user_id',m.user_id,'role',m.role,'site_active',coalesce(sm.active,false)) order by m.user_id),'[]'::jsonb) into v
 from public.sec_memberships m left join public.sec_site_memberships sm on sm.organization_id=m.organization_id and sm.user_id=m.user_id and sm.site_id=p_site where m.organization_id=p_org and m.active;
 insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'site_members_read',p_site);
 return v;
end $q$;
create or replace function sec_private.integration_list(p_org uuid,p_site uuid) returns jsonb language plpgsql volatile security definer set search_path=pg_catalog as $q$
declare v jsonb;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager') then
  if sec_private.field_role(p_org,p_site)='operator' then insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id,outcome) values(p_org,p_site,auth.uid(),'integration_list_read',null,'denied');end if;
  return '[]'::jsonb;
 end if;
 select coalesce(jsonb_agg(jsonb_build_object('gateway_id',b.gateway_id,'device_id',b.device_id,'enabled',b.enabled) order by b.gateway_id,b.device_id),'[]'::jsonb) into v from sec_private.gateway_bindings b where b.organization_id=p_org and b.site_id=p_site;
 insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'integration_list_read',p_site);
 return v;
end $q$;
create or replace function sec_private.evidence_download(p_org uuid,p_site uuid,p_id uuid) returns jsonb language plpgsql volatile security definer set search_path=pg_catalog as $q$
declare v jsonb;
begin
 select jsonb_build_object('id',f.id,'digest',f.digest,'base64',replace(encode(c.content,'base64'),E'\n','')) into v
 from public.sec_evidence_files f join sec_private.evidence_content c using(id)
 where f.id=p_id and f.organization_id=p_org and f.site_id=p_site and f.owner_id=auth.uid() and sec_private.field_role(p_org,p_site) in ('owner','manager','operator');
 if v is not null then insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'evidence_download',p_id);
 elsif sec_private.field_role(p_org,p_site) in ('owner','manager','operator') then insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id,outcome) values(p_org,p_site,auth.uid(),'evidence_download',null,'denied');end if;
 return v;
end $q$;
-- Extend original projection: the first eight columns are preserved, new columns appended.
create or replace view public.sec_audit_timeline with(security_invoker=true) as
 select 'field'::text as source,id,organization_id,site_id,actor_id,operation,coalesce(result->>'state','recorded') as state,created_at,target_id as object_id,'field_rpc'::text as origin,id as correlation_id from public.sec_field_events
 union all select 'service',id,organization_id,site_id,actor_id,operation,coalesce(receipt->>'state','recorded'),created_at,target_id,'service_rpc',id from public.sec_service_action_log
 union all select 'erp',id,organization_id,site_id,actor_id,operation,coalesce(receipt->>'state','recorded'),created_at,target_id,'erp_rpc',id from public.sec_erp_events
 union all select 'support',id,organization_id,site_id,actor_id,operation,coalesce(receipt->>'state','recorded'),created_at,case_id,'support_rpc',id from public.sec_support_events
 union all select 'fire_ack',event_id,organization_id,site_id,actor_id,'acknowledge','recorded',created_at,event_id,'fire_rpc',event_id from public.sec_fire_acknowledgments
 union all select 'admin',id,organization_id,site_id,actor_id,'site_membership',case when enabled then 'enabled' else 'revoked' end,created_at,target_id,'admin_rpc',id from public.sec_site_admin_log
 union all select 'access',id,organization_id,site_id,actor_id,operation,outcome,created_at,object_id,'access_rpc',id from public.sec_access_audit;
revoke all on public.sec_audit_timeline from public,anon;
grant select on public.sec_audit_timeline to authenticated;


-- SOURCE docs/naxa-security/contracts/audit-export-candidate.sql


create role sec_audit_exporter nologin inherit nosuperuser nocreatedb nocreaterole nobypassrls;
grant authenticated to sec_audit_exporter;
grant usage,create on schema sec_private to sec_audit_exporter;
grant insert on public.sec_access_audit to sec_audit_exporter;
create policy sec_export_trace_insert on public.sec_access_audit for insert to sec_audit_exporter with check(actor_id=auth.uid() and operation='audit_export' and outcome='authorized' and sec_private.field_role(organization_id,site_id) in ('owner','manager','operator'));
create function sec_private.audit_export(p_org uuid,p_site uuid,p_source text,p_start timestamptz,p_end timestamptz) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare data jsonb; n integer; trace uuid:=gen_random_uuid();
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'export denied' using errcode='42501';end if;
 if p_source is null or p_source not in ('all','field','service','erp','support','fire_ack','admin','access','catalog') or p_start is null or p_end is null or p_end<=p_start or p_end-p_start>interval '366 days' or p_end>now()+interval '1 minute' then raise exception 'invalid interval or source' using errcode='22023';end if;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc,x.source desc,x.id desc,x.actor_id desc),'[]'::jsonb) into data from
 (select * from public.sec_audit_timeline a where a.organization_id=p_org and a.site_id=p_site and a.created_at>=p_start and a.created_at<p_end and (p_source='all' or a.source=p_source) order by a.created_at desc,a.source desc,a.id desc,a.actor_id desc limit 10001)x;
 n:=jsonb_array_length(data);
 if n>10000 or octet_length(data::text)>7500000 then raise exception 'export exceeds row or byte limit; split interval' using errcode='22023';end if;
 insert into public.sec_access_audit(id,organization_id,site_id,actor_id,operation,object_id) values(trace,p_org,p_site,auth.uid(),'audit_export',p_site);
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'source',p_source,'start',p_start,'end',p_end,'count',n,'rows',data,'export_id',trace);
end $f$;
grant sec_audit_exporter to postgres with set true, inherit true;
alter function sec_private.audit_export(uuid,uuid,text,timestamptz,timestamptz) owner to sec_audit_exporter;
revoke create on schema sec_private from sec_audit_exporter;
revoke all on function sec_private.audit_export(uuid,uuid,text,timestamptz,timestamptz) from public,anon,authenticated;
grant execute on function sec_private.audit_export(uuid,uuid,text,timestamptz,timestamptz) to authenticated;
grant sec_audit_exporter to postgres with set false, inherit false;
create function public.sec_audit_export(p_org uuid,p_site uuid,p_source text,p_start timestamptz,p_end timestamptz) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.audit_export(p_org,p_site,p_source,p_start,p_end)$r$;
revoke all on function public.sec_audit_export(uuid,uuid,text,timestamptz,timestamptz) from public,anon;
grant execute on function public.sec_audit_export(uuid,uuid,text,timestamptz,timestamptz) to authenticated;


-- SOURCE docs/naxa-security/contracts/audit-retention-candidate.sql


create table sec_private.audit_retention_policy(
 organization_id uuid not null,site_id uuid not null,days integer not null check(days between 1 and 3650),
 legal_hold boolean not null default true,changed_by uuid not null references auth.users(id),changed_at timestamptz not null default clock_timestamp(),
 primary key(organization_id,site_id),foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
revoke all on sec_private.audit_retention_policy from public,anon,authenticated;
create function sec_private.audit_retention(p_org uuid,p_site uuid,p_days integer default null,p_hold boolean default null) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare v sec_private.audit_retention_policy%rowtype; eligible bigint; cutoff timestamptz;total_candidates bigint:=0;source_counts jsonb:='{}'::jsonb;
begin
 if sec_private.field_role(p_org,p_site) is distinct from 'owner' then raise exception 'owner required' using errcode='42501';end if;
 if (p_days is null)<>(p_hold is null) or (p_days is not null and p_days not between 1 and 3650) then raise exception 'invalid policy' using errcode='22023';end if;
 if p_days is not null then
  insert into sec_private.audit_retention_policy(organization_id,site_id,days,legal_hold,changed_by) values(p_org,p_site,p_days,p_hold,auth.uid())
  on conflict(organization_id,site_id) do update set days=excluded.days,legal_hold=excluded.legal_hold,changed_by=excluded.changed_by,changed_at=clock_timestamp() returning * into v;
  insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'retention_policy_change',p_site);
 else select * into v from sec_private.audit_retention_policy where organization_id=p_org and site_id=p_site;end if;
 if v.days is not null then cutoff:=now()-make_interval(days=>v.days);end if;
 if v.days is null or v.legal_hold then eligible:=0;
 else
 select count(*) into eligible from public.sec_access_audit where organization_id=p_org and site_id=p_site and created_at<cutoff;
 -- Owner receives aggregate counts, not another user's sensitive journal payload.
 select coalesce(sum(c.n),0),coalesce(jsonb_object_agg(c.source,c.n),'{}'::jsonb) into total_candidates,source_counts
 from (select source,count(*) as n from public.sec_audit_timeline where organization_id=p_org and site_id=p_site and created_at<cutoff group by source)c;
 end if;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'configured',v.days is not null,'days',v.days,'legal_hold',coalesce(v.legal_hold,true),'cutoff',cutoff,'access_trace_candidates',eligible,'total_candidates',total_candidates,'source_counts',source_counts,'preview_only',true);
end $f$;
revoke all on function sec_private.audit_retention(uuid,uuid,integer,boolean) from public,anon,authenticated;
grant execute on function sec_private.audit_retention(uuid,uuid,integer,boolean) to authenticated;
create function public.sec_audit_retention(p_org uuid,p_site uuid,p_days integer default null,p_hold boolean default null) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.audit_retention(p_org,p_site,p_days,p_hold)$r$;
revoke all on function public.sec_audit_retention(uuid,uuid,integer,boolean) from public,anon;
grant execute on function public.sec_audit_retention(uuid,uuid,integer,boolean) to authenticated;


-- SOURCE docs/naxa-security/contracts/business-catalog-candidate.sql


create table public.sec_business_catalog(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,kind text not null check(kind in ('customer','contract','team','asset','part','partner','access_profile')),
 label text not null check(length(trim(label)) between 1 and 120),reference text not null check(reference ~ '^[A-Za-z0-9._-]{1,80}$'),
 parent_id uuid references public.sec_business_catalog(id),member_id uuid references auth.users(id),device_id uuid,
 valid_from date,valid_until date,amount_fcfa bigint check(amount_fcfa between 0 and 1000000000),
 quantity bigint not null default 0 check(quantity between 0 and 100000000),minimum bigint not null default 0 check(minimum between 0 and 100000000),
 state text not null default 'active' check(state in ('active','archived')),
 created_by uuid not null references auth.users(id),created_at timestamptz not null default now(),
 unique(organization_id,site_id,kind,reference),foreign key(organization_id,site_id) references public.sec_sites(organization_id,id),
 foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id),
 check(valid_until is null or valid_from is not null and valid_until>=valid_from),
 check((kind='contract')=(parent_id is not null)),check((kind='team')=(member_id is not null)),
 check((kind='asset')=(device_id is not null)),check(kind='part' or (quantity=0 and minimum=0)),
 check(kind in ('contract','asset','partner') or (valid_from is null and valid_until is null)),
 check(kind='contract' or amount_fcfa is null)
);
create unique index sec_catalog_device on public.sec_business_catalog(organization_id,site_id,device_id) where kind='asset' and state='active';
create table public.sec_business_catalog_events(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,actor_id uuid not null references auth.users(id),
 operation text not null,target_id uuid not null references public.sec_business_catalog(id),delta bigint,detail_hash text not null,receipt jsonb not null,created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_business_catalog enable row level security;
alter table public.sec_business_catalog_events enable row level security;
revoke all on public.sec_business_catalog,public.sec_business_catalog_events from public,anon,authenticated;
grant select on public.sec_business_catalog,public.sec_business_catalog_events to authenticated;
create policy catalog_read on public.sec_business_catalog for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager'));
create policy catalog_event_read on public.sec_business_catalog_events for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager'));
create function sec_private.catalog_action(p_org uuid,p_site uuid,p_event uuid,p_op text,p_target uuid,p_detail jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare k text;row public.sec_business_catalog%rowtype;old public.sec_business_catalog_events%rowtype;h text;v jsonb;delta bigint;parent uuid;member uuid;device uuid;d1 date;d2 date;money bigint;minimum_value bigint;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
 if p_event is null or p_op is null or jsonb_typeof(p_detail) is distinct from 'object' or octet_length(p_detail::text)>4096 then raise exception 'invalid request' using errcode='22023';end if;
 h:=encode(sha256(convert_to(jsonb_build_array(p_target,p_detail)::text,'UTF8')),'hex');
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,271));
 select * into old from public.sec_business_catalog_events where id=p_event;
 if found then
  if old.organization_id<>p_org or old.site_id<>p_site or old.actor_id<>auth.uid() or old.operation<>p_op or old.detail_hash<>h then raise exception 'event conflict' using errcode='23505';end if;
  return old.receipt;
 end if;
 -- Serialize catalog dependency changes and inventory movements per site.
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text,272));
 if p_op='create' then
  k:=p_detail->>'kind';
  if p_target is not null or k is null or k not in ('customer','contract','team','asset','part','partner','access_profile') or p_detail-'kind'-'label'-'reference'-'parent_id'-'member_id'-'device_id'-'valid_from'-'valid_until'-'amount_fcfa'-'minimum'<>'{}'::jsonb then raise exception 'invalid catalog' using errcode='22023';end if;
  parent:=(p_detail->>'parent_id')::uuid;member:=(p_detail->>'member_id')::uuid;device:=(p_detail->>'device_id')::uuid;d1:=(p_detail->>'valid_from')::date;d2:=(p_detail->>'valid_until')::date;money:=(p_detail->>'amount_fcfa')::bigint;minimum_value:=coalesce((p_detail->>'minimum')::bigint,0);
  if k='contract' and (d1 is null or d2 is null or money is null or not exists(select 1 from public.sec_business_catalog c where c.id=parent and c.organization_id=p_org and c.site_id=p_site and c.kind='customer' and c.state='active')) then raise exception 'contract customer or dates invalid' using errcode='22023';end if;
  if k='team' and not exists(select 1 from public.sec_site_memberships sm join public.sec_memberships m using(organization_id,user_id) where sm.organization_id=p_org and sm.site_id=p_site and sm.user_id=member and sm.active and m.active and m.role in ('owner','manager','operator')) then raise exception 'member denied' using errcode='42501';end if;
  if k='partner' and (d1 is null or d2 is null) then raise exception 'partner authorization dates required' using errcode='22023';end if;
  insert into public.sec_business_catalog(id,organization_id,site_id,kind,label,reference,parent_id,member_id,device_id,valid_from,valid_until,amount_fcfa,minimum,created_by)
  values(p_event,p_org,p_site,k,trim(p_detail->>'label'),p_detail->>'reference',parent,member,device,d1,d2,money,minimum_value,auth.uid()) returning * into row;
 elsif p_op in ('archive','stock_move') then
  select * into row from public.sec_business_catalog where id=p_target and organization_id=p_org and site_id=p_site for update;
  if not found then raise exception 'target denied' using errcode='42501';end if;
  if row.state<>'active' then raise exception 'inactive target' using errcode='22023';end if;
  if p_op='archive' then
   if p_detail<>'{}'::jsonb or (row.kind='part' and row.quantity<>0) or exists(select 1 from public.sec_business_catalog where parent_id=row.id and state='active') then raise exception 'active dependencies or stock' using errcode='22023';end if;
   update public.sec_business_catalog set state='archived' where id=row.id returning * into row;
  else
   if row.kind<>'part' or p_detail-'delta'-'reason'<>'{}'::jsonb or jsonb_typeof(p_detail->'delta') is distinct from 'number' or (p_detail->>'delta') !~ '^-?[0-9]+$' or length(trim(coalesce(p_detail->>'reason',''))) not between 1 and 200 then raise exception 'invalid stock movement' using errcode='22023';end if;
   delta:=(p_detail->>'delta')::bigint;
   if delta=0 or delta not between -100000000 and 100000000 or row.quantity+delta not between 0 and 100000000 then raise exception 'stock unavailable' using errcode='22023';end if;
   update public.sec_business_catalog set quantity=quantity+delta where id=row.id returning * into row;
  end if;
 else raise exception 'unknown operation' using errcode='22023';end if;
 v:=jsonb_build_object('event_id',p_event,'organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_op,'target_id',row.id,'kind',row.kind,'state',row.state,'quantity',row.quantity,'below_minimum',row.kind='part' and row.quantity<=row.minimum,'physical_access',false);
 insert into public.sec_business_catalog_events(id,organization_id,site_id,actor_id,operation,target_id,delta,detail_hash,receipt) values(p_event,p_org,p_site,auth.uid(),p_op,row.id,delta,h,v);return v;
end $f$;
revoke all on function sec_private.catalog_action(uuid,uuid,uuid,text,uuid,jsonb) from public,anon,authenticated;
grant execute on function sec_private.catalog_action(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;
create function public.sec_catalog_action(p_org uuid,p_site uuid,p_event uuid,p_op text,p_target uuid,p_detail jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.catalog_action(p_org,p_site,p_event,p_op,p_target,p_detail)$r$;
revoke all on function public.sec_catalog_action(uuid,uuid,uuid,text,uuid,jsonb) from public,anon;
grant execute on function public.sec_catalog_action(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;
create or replace view public.sec_audit_timeline with(security_invoker=true) as
 select 'field'::text as source,id,organization_id,site_id,actor_id,operation,coalesce(result->>'state','recorded') as state,created_at,target_id as object_id,'field_rpc'::text as origin,id as correlation_id from public.sec_field_events
 union all select 'service',id,organization_id,site_id,actor_id,operation,coalesce(receipt->>'state','recorded'),created_at,target_id,'service_rpc',id from public.sec_service_action_log
 union all select 'erp',id,organization_id,site_id,actor_id,operation,coalesce(receipt->>'state','recorded'),created_at,target_id,'erp_rpc',id from public.sec_erp_events
 union all select 'support',id,organization_id,site_id,actor_id,operation,coalesce(receipt->>'state','recorded'),created_at,case_id,'support_rpc',id from public.sec_support_events
 union all select 'fire_ack',event_id,organization_id,site_id,actor_id,'acknowledge','recorded',created_at,event_id,'fire_rpc',event_id from public.sec_fire_acknowledgments
 union all select 'admin',id,organization_id,site_id,actor_id,'site_membership',case when enabled then 'enabled' else 'revoked' end,created_at,target_id,'admin_rpc',id from public.sec_site_admin_log
 union all select 'access',id,organization_id,site_id,actor_id,operation,outcome,created_at,object_id,'access_rpc',id from public.sec_access_audit
 union all select 'catalog',id,organization_id,site_id,actor_id,operation,receipt->>'state',created_at,target_id,'catalog_rpc',id from public.sec_business_catalog_events;


-- SOURCE docs/naxa-security/contracts/control-environment-candidate.sql


create function sec_private.environment_policy(p_org uuid,p_site uuid,p_device uuid default null,p_metric text default null,p_limit double precision default null,p_remove boolean default false) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $f$
declare v jsonb;op text;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
 if p_remove is null then raise exception 'invalid action' using errcode='22023';end if;
 if p_device is null then
  if p_metric is not null or p_limit is not null or p_remove then raise exception 'invalid list' using errcode='22023';end if;
 else
  if p_metric is null or p_metric not in ('temperature','humidity','water','co','gas') or (p_remove and p_limit is not null) or (not p_remove and (p_limit is null or p_limit not between -1000000 and 1000000 or (p_metric<>'temperature' and p_limit<0) or (p_metric='humidity' and p_limit>100))) then raise exception 'invalid threshold' using errcode='22023';end if;
  if not exists(select 1 from public.sec_devices where id=p_device and organization_id=p_org and site_id=p_site and kind='environment') then raise exception 'sensor denied' using errcode='42501';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_device::text||':'||p_metric,283));
  if p_remove then delete from sec_private.telemetry_thresholds where organization_id=p_org and site_id=p_site and device_id=p_device and metric=p_metric;op:='environment_threshold_remove';
  else insert into sec_private.telemetry_thresholds(organization_id,site_id,device_id,metric,upper_limit) values(p_org,p_site,p_device,p_metric,p_limit) on conflict(organization_id,site_id,device_id,metric) do update set upper_limit=excluded.upper_limit;op:='environment_threshold_set';end if;
  insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),op,p_device);
 end if;
 select coalesce(jsonb_agg(jsonb_build_object('device_id',device_id,'metric',metric,'upper_limit',upper_limit) order by device_id,metric),'[]'::jsonb) into v from sec_private.telemetry_thresholds where organization_id=p_org and site_id=p_site;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'thresholds',v,'physical_action',false);
end $f$;
revoke all on function sec_private.environment_policy(uuid,uuid,uuid,text,double precision,boolean) from public,anon,authenticated;
grant execute on function sec_private.environment_policy(uuid,uuid,uuid,text,double precision,boolean) to authenticated;
create function public.sec_environment_policy(p_org uuid,p_site uuid,p_device uuid default null,p_metric text default null,p_limit double precision default null,p_remove boolean default false) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.environment_policy(p_org,p_site,p_device,p_metric,p_limit,p_remove)$r$;
revoke all on function public.sec_environment_policy(uuid,uuid,uuid,text,double precision,boolean) from public,anon;
grant execute on function public.sec_environment_policy(uuid,uuid,uuid,text,double precision,boolean) to authenticated;
create function public.sec_control_snapshot(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog as $f$
declare v jsonb;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
 select jsonb_build_object('organization_id',p_org,'site_id',p_site,'generated_at',now(),'devices_total',count(*),
 'devices_recent',count(*) filter(where d.observed_at between now()-interval '120 seconds' and now()),
 'devices_stale_or_unknown',count(*) filter(where d.observed_at is null or d.observed_at<now()-interval '120 seconds' or d.observed_at>now()),
 'devices_fault_or_offline',count(*) filter(where x.status in ('fault','offline') and x.observed_at between now()-interval '120 seconds' and now()),
 'incidents_open',(select count(*) from public.sec_incidents where organization_id=p_org and site_id=p_site and state<>'closed'),
 'critical_open',(select count(*) from public.sec_incidents where organization_id=p_org and site_id=p_site and state<>'closed' and priority='P1'),
 'warnings_recent',(select count(*) from public.sec_observation_alerts where organization_id=p_org and site_id=p_site and observed_at between now()-interval '120 seconds' and now()),
 'fire_sources_active',(select count(*) from (select distinct on(device_id) source_state,observed_at from public.sec_fire_events where organization_id=p_org and site_id=p_site order by device_id,observed_at desc,id desc) f where f.source_state in ('alarm','prealarm','evacuation','fault')),
 'patrols_overdue',(select count(*) from public.sec_patrols where organization_id=p_org and site_id=p_site and state in ('planned','running') and ends_at<now()),
 'safety_open',(select count(*) from public.sec_internal_safety where organization_id=p_org and site_id=p_site and state<>'closed'),
 'physical_action',false) into v
 from public.sec_devices d left join lateral(select status,observed_at from public.sec_device_observations x where x.organization_id=p_org and x.site_id=p_site and x.device_id=d.id order by observed_at desc,id desc limit 1)x on true where d.organization_id=p_org and d.site_id=p_site;
 return v;
end $f$;
revoke all on function public.sec_control_snapshot(uuid,uuid) from public,anon;
grant execute on function public.sec_control_snapshot(uuid,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/media-manage-candidate.sql


drop policy sec_media_grant_self on public.sec_media_grants;
create policy sec_media_grant_self on public.sec_media_grants for select to authenticated using(user_id=auth.uid() and revoked_at is null and expires_at>now() and request_id is not null and sec_private.field_role(organization_id,site_id) in ('owner','manager','operator'));
create function sec_private.media_manage(p_org uuid,p_site uuid,p_grant uuid default null,p_revoke boolean default false) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare r text;v public.sec_media_grants%rowtype;rows jsonb;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 if p_revoke is null or (p_revoke and p_grant is null) or (not p_revoke and p_grant is not null) then raise exception 'invalid action' using errcode='22023';end if;
 if p_revoke then
  select * into v from public.sec_media_grants where id=p_grant and organization_id=p_org and site_id=p_site and request_id is not null and (user_id=auth.uid() or r in ('owner','manager')) for update;
  if not found then raise exception 'grant denied' using errcode='42501';end if;
  if v.revoked_at is null then
   update public.sec_media_grants set revoked_at=clock_timestamp() where id=v.id;
   insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'media_grant_revoke',v.id);
  end if;
 end if;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc,x.id),'[]'::jsonb) into rows from
 (select id,device_id,user_id,media,created_at,expires_at,revoked_at from public.sec_media_grants where organization_id=p_org and site_id=p_site and request_id is not null and (user_id=auth.uid() or r in ('owner','manager')) order by created_at desc,id limit 100)x;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'grants',rows,'physical_action',false);
end $f$;
revoke all on function sec_private.media_manage(uuid,uuid,uuid,boolean) from public,anon,authenticated;
grant execute on function sec_private.media_manage(uuid,uuid,uuid,boolean) to authenticated;
create function public.sec_media_manage(p_org uuid,p_site uuid,p_grant uuid default null,p_revoke boolean default false) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.media_manage(p_org,p_site,p_grant,p_revoke)$r$;
revoke all on function public.sec_media_manage(uuid,uuid,uuid,boolean) from public,anon;
grant execute on function public.sec_media_manage(uuid,uuid,uuid,boolean) to authenticated;
-- Return URL only after current membership and configured origin are revalidated.
create function sec_private.media_open(p_org uuid,p_site uuid,p_grant uuid) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare v public.sec_media_grants%rowtype;base text;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 select g.* into v from public.sec_media_grants g where g.id=p_grant and g.organization_id=p_org and g.site_id=p_site and g.user_id=auth.uid() and g.request_id is not null and g.revoked_at is null and g.expires_at>now() for update;
 if not found then raise exception 'grant denied' using errcode='42501';end if;
 select origin into base from sec_private.media_origins where organization_id=p_org and site_id=p_site;
 if base is null or left(v.playback_url,length(base))<>base or substring(v.playback_url from length(base)+1) !~ '^/security/media/[A-Za-z0-9_-]{16,160}$' then raise exception 'origin denied' using errcode='42501';end if;
 insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'media_open_authorized',v.id);
 return to_jsonb(v);
end $f$;
revoke all on function sec_private.media_open(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.media_open(uuid,uuid,uuid) to authenticated;
create function public.sec_media_open(p_org uuid,p_site uuid,p_grant uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.media_open(p_org,p_site,p_grant)$r$;
revoke all on function public.sec_media_open(uuid,uuid,uuid) from public,anon;
grant execute on function public.sec_media_open(uuid,uuid,uuid) to authenticated;
-- Force playback through audited RPC: list can expose metadata but not the URL.
revoke select on public.sec_media_grants from authenticated;
grant select(id,organization_id,site_id,device_id,user_id,media,created_at,expires_at,revoked_at,request_id) on public.sec_media_grants to authenticated;


-- SOURCE docs/naxa-security/contracts/alarm-candidate.sql


create table public.sec_alarm_events(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,device_id uuid not null,gateway_id uuid not null,
 observed_at timestamptz not null,source_state text not null check(source_state in ('intrusion','sabotage','fault','restored')),
 triage_state text not null default 'new' check(triage_state in ('new','acknowledged','escalated','reviewed')),
 created_at timestamptz not null default now(),
 foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id),
 foreign key(organization_id,site_id,gateway_id) references public.sec_devices(organization_id,site_id,id)
);
create table public.sec_alarm_reviews(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,event_id uuid not null references public.sec_alarm_events(id),actor_id uuid not null references auth.users(id),
 operation text not null check(operation in ('ack','escalate','review')),reason text not null check(length(trim(reason)) between 1 and 500),receipt jsonb not null,created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_alarm_events enable row level security;
alter table public.sec_alarm_reviews enable row level security;
revoke all on public.sec_alarm_events,public.sec_alarm_reviews from public,anon,authenticated,sec_gateway_ingest;
grant select on public.sec_alarm_events,public.sec_alarm_reviews to authenticated;
create policy alarm_read on public.sec_alarm_events for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager','operator'));
create policy alarm_review_read on public.sec_alarm_reviews for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (actor_id=auth.uid() and sec_private.field_role(organization_id,site_id)='operator'));
create index alarm_scope on public.sec_alarm_events(organization_id,site_id,observed_at desc);
create function sec_private.notify_alarm(p_org uuid,p_site uuid,p_event uuid,p_type text) returns void language sql security definer set search_path=pg_catalog as $f$
 insert into public.sec_activity_notifications(organization_id,site_id,user_id,source,source_id,event_type)
 select p_org,p_site,m.user_id,'alarm',p_event,p_type from public.sec_memberships m join public.sec_site_memberships sm using(organization_id,user_id)
 join public.sec_sites s on s.id=sm.site_id and s.organization_id=sm.organization_id join public.sec_organizations o on o.id=s.organization_id
 where m.organization_id=p_org and sm.site_id=p_site and m.active and sm.active and s.active and o.active and m.role in ('owner','manager') on conflict do nothing
$f$;
revoke all on function sec_private.notify_alarm(uuid,uuid,uuid,text) from public,anon,authenticated,sec_gateway_ingest;
create function sec_private.ingest_alarm(p_gateway uuid,p_org uuid,p_site uuid,p_device uuid,p_event uuid,p_observed timestamptz,p_state text) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare v public.sec_alarm_events%rowtype;
begin
 if p_event is null or p_observed is null or p_observed>now() or p_observed<now()-interval '24 hours' or p_state is null or p_state not in ('intrusion','sabotage','fault','restored') then raise exception 'invalid event' using errcode='22023';end if;
 if not exists(select 1 from sec_private.gateway_bindings b join public.sec_devices g on g.id=b.gateway_id and g.organization_id=b.organization_id and g.site_id=b.site_id join public.sec_devices d on d.id=b.device_id and d.organization_id=b.organization_id and d.site_id=b.site_id join public.sec_sites s on s.id=b.site_id and s.organization_id=b.organization_id join public.sec_organizations o on o.id=s.organization_id where b.gateway_id=p_gateway and b.organization_id=p_org and b.site_id=p_site and b.device_id=p_device and b.enabled and g.kind='gateway' and d.kind in ('access','camera','gateway') and s.active and o.active) then raise exception 'source denied' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,305));
 select * into v from public.sec_alarm_events where id=p_event;
 if found then
  if v.organization_id<>p_org or v.site_id<>p_site or v.device_id<>p_device or v.gateway_id<>p_gateway or v.source_state<>p_state or v.observed_at<>p_observed then raise exception 'event conflict' using errcode='23505';end if;
 else
  insert into public.sec_alarm_events(id,organization_id,site_id,device_id,gateway_id,observed_at,source_state) values(p_event,p_org,p_site,p_device,p_gateway,p_observed,p_state) returning * into v;
  if p_observed>=now()-interval '120 seconds' then perform sec_private.notify_alarm(p_org,p_site,p_event,p_state);end if;
 end if;
 return jsonb_build_object('event_id',v.id,'gateway_id',v.gateway_id,'device_id',v.device_id,'organization_id',v.organization_id,'site_id',v.site_id,'source_state',v.source_state,'state','recorded','physical_action',false);
end $f$;
revoke all on function sec_private.ingest_alarm(uuid,uuid,uuid,uuid,uuid,timestamptz,text) from public,anon,authenticated;
grant execute on function sec_private.ingest_alarm(uuid,uuid,uuid,uuid,uuid,timestamptz,text) to sec_gateway_ingest;
create function sec_private.alarm_action(p_org uuid,p_site uuid,p_event uuid,p_alarm uuid,p_op text,p_reason text) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare r text;v public.sec_alarm_events%rowtype;old public.sec_alarm_reviews%rowtype;next_state text;out jsonb;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager','operator') or (p_op in ('escalate','review') and r not in ('owner','manager')) then raise exception 'denied' using errcode='42501';end if;
 if p_event is null or p_alarm is null or p_op is null or p_op not in ('ack','escalate','review') or p_reason is null or length(trim(p_reason)) not between 1 and 500 then raise exception 'invalid action' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,306));
 select * into old from public.sec_alarm_reviews where id=p_event;
 if found then
  if old.organization_id<>p_org or old.site_id<>p_site or old.actor_id<>auth.uid() or old.event_id<>p_alarm or old.operation<>p_op or old.reason<>trim(p_reason) then raise exception 'event conflict' using errcode='23505';end if;
  return old.receipt;
 end if;
 select * into v from public.sec_alarm_events where id=p_alarm and organization_id=p_org and site_id=p_site for update;
 if not found then raise exception 'alarm denied' using errcode='42501';end if;
 if p_op='ack' and v.triage_state='new' then next_state:='acknowledged';
 elsif p_op='escalate' and v.triage_state in ('new','acknowledged') then next_state:='escalated';
 elsif p_op='review' and v.triage_state in ('acknowledged','escalated') then next_state:='reviewed';
 else raise exception 'invalid transition' using errcode='22023';end if;
 update public.sec_alarm_events set triage_state=next_state where id=v.id;
 out:=jsonb_build_object('event_id',p_event,'alarm_id',v.id,'organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_op,'triage_state',next_state,'source_state',v.source_state,'physical_action',false);
 insert into public.sec_alarm_reviews values(p_event,p_org,p_site,v.id,auth.uid(),p_op,trim(p_reason),out,now());
 insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'alarm_'||p_op,v.id);
 if p_op='escalate' then perform sec_private.notify_alarm(p_org,p_site,v.id,'escalated');end if;
 return out;
end $f$;
revoke all on function sec_private.alarm_action(uuid,uuid,uuid,uuid,text,text) from public,anon,authenticated;
grant execute on function sec_private.alarm_action(uuid,uuid,uuid,uuid,text,text) to authenticated;
create function public.sec_alarm_action(p_org uuid,p_site uuid,p_event uuid,p_alarm uuid,p_op text,p_reason text) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.alarm_action(p_org,p_site,p_event,p_alarm,p_op,p_reason)$r$;
revoke all on function public.sec_alarm_action(uuid,uuid,uuid,uuid,text,text) from public,anon;
grant execute on function public.sec_alarm_action(uuid,uuid,uuid,uuid,text,text) to authenticated;


-- SOURCE docs/naxa-security/contracts/evidence-share-candidate.sql


create table sec_private.evidence_shares(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,evidence_id uuid not null references public.sec_evidence_files(id),
 owner_id uuid not null references auth.users(id),recipient_id uuid not null references auth.users(id),
 created_at timestamptz not null default now(),expires_at timestamptz not null,revoked_at timestamptz,
 check(owner_id<>recipient_id),check(expires_at>created_at and expires_at<=created_at+interval '24 hours'),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
revoke all on sec_private.evidence_shares from public,anon,authenticated;
create index evidence_share_scope on sec_private.evidence_shares(organization_id,site_id,recipient_id,expires_at);
create function sec_private.evidence_share_active(p_org uuid,p_site uuid,p_user uuid) returns boolean language sql stable security definer set search_path=pg_catalog as $f$
 select exists(select 1 from public.sec_memberships m join public.sec_site_memberships sm using(organization_id,user_id)
 join public.sec_sites s on s.id=sm.site_id and s.organization_id=sm.organization_id join public.sec_organizations o on o.id=s.organization_id
 where m.organization_id=p_org and sm.site_id=p_site and m.user_id=p_user and m.active and sm.active and s.active and o.active and m.role in ('owner','manager','operator'))
$f$;
revoke all on function sec_private.evidence_share_active(uuid,uuid,uuid) from public,anon,authenticated;
create function sec_private.evidence_share(p_org uuid,p_site uuid,p_op text,p_id uuid default null,p_evidence uuid default null,p_recipient uuid default null,p_minutes integer default null) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare f public.sec_evidence_files%rowtype;v sec_private.evidence_shares%rowtype;rows jsonb;result jsonb;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 if p_op='create' then
  if p_id is null or p_evidence is null or p_recipient is null or p_recipient=auth.uid() or p_minutes is null or p_minutes not between 1 and 1440 then raise exception 'invalid share' using errcode='22023';end if;
  select * into f from public.sec_evidence_files where id=p_evidence and organization_id=p_org and site_id=p_site and owner_id=auth.uid();
  if not found or not sec_private.evidence_share_active(p_org,p_site,p_recipient) then raise exception 'share denied' using errcode='42501';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_id::text,319));
  select * into v from sec_private.evidence_shares where id=p_id;
  if found then
   if v.organization_id<>p_org or v.site_id<>p_site or v.owner_id<>auth.uid() or v.evidence_id<>p_evidence or v.recipient_id<>p_recipient or v.expires_at-v.created_at<>make_interval(mins=>p_minutes) then raise exception 'event conflict' using errcode='23505';end if;
  else
   insert into sec_private.evidence_shares(id,organization_id,site_id,evidence_id,owner_id,recipient_id,expires_at) values(p_id,p_org,p_site,p_evidence,auth.uid(),p_recipient,now()+make_interval(mins=>p_minutes)) returning * into v;
   insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'evidence_share_create',v.id);
  end if;
  result:=to_jsonb(v);
 elsif p_op='revoke' then
  if p_id is null or p_evidence is not null or p_recipient is not null or p_minutes is not null then raise exception 'invalid revoke' using errcode='22023';end if;
  select * into v from sec_private.evidence_shares where id=p_id and organization_id=p_org and site_id=p_site and owner_id=auth.uid() for update;
  if not found then raise exception 'share denied' using errcode='42501';end if;
  if v.revoked_at is null then update sec_private.evidence_shares set revoked_at=clock_timestamp() where id=v.id returning * into v;insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'evidence_share_revoke',v.id);end if;
  result:=to_jsonb(v);
 elsif p_op='list' then
  if p_id is not null or p_evidence is not null or p_recipient is not null or p_minutes is not null then raise exception 'invalid list' using errcode='22023';end if;
  select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc,x.id),'[]'::jsonb) into rows from
  (select sh.id,sh.evidence_id,sh.owner_id,sh.recipient_id,sh.created_at,sh.expires_at,sh.revoked_at,ef.reference from sec_private.evidence_shares sh join public.sec_evidence_files ef on ef.id=sh.evidence_id and ef.organization_id=sh.organization_id and ef.site_id=sh.site_id and ef.owner_id=sh.owner_id where sh.organization_id=p_org and sh.site_id=p_site and (sh.owner_id=auth.uid() or (sh.recipient_id=auth.uid() and sh.revoked_at is null and sh.expires_at>now() and sec_private.evidence_share_active(p_org,p_site,sh.owner_id))) order by sh.created_at desc,sh.id limit 100)x;
  result:=jsonb_build_object('shares',rows);
 else raise exception 'invalid operation' using errcode='22023';end if;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_op,'result',result);
end $f$;
revoke all on function sec_private.evidence_share(uuid,uuid,text,uuid,uuid,uuid,integer) from public,anon,authenticated;
grant execute on function sec_private.evidence_share(uuid,uuid,text,uuid,uuid,uuid,integer) to authenticated;
create function public.sec_evidence_share(p_org uuid,p_site uuid,p_op text,p_id uuid default null,p_evidence uuid default null,p_recipient uuid default null,p_minutes integer default null) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.evidence_share(p_org,p_site,p_op,p_id,p_evidence,p_recipient,p_minutes)$r$;
revoke all on function public.sec_evidence_share(uuid,uuid,text,uuid,uuid,uuid,integer) from public,anon;
grant execute on function public.sec_evidence_share(uuid,uuid,text,uuid,uuid,uuid,integer) to authenticated;
create function sec_private.evidence_share_download(p_org uuid,p_site uuid,p_id uuid) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare v sec_private.evidence_shares%rowtype;data jsonb;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 select * into v from sec_private.evidence_shares where id=p_id and organization_id=p_org and site_id=p_site and recipient_id=auth.uid() and revoked_at is null and expires_at>now() for update;
 if not found or not sec_private.evidence_share_active(p_org,p_site,v.owner_id) then raise exception 'share denied' using errcode='42501';end if;
 select jsonb_build_object('share_id',v.id,'id',f.id,'digest',f.digest,'base64',replace(encode(c.content,'base64'),E'\n',''),'organization_id',p_org,'site_id',p_site,'actor_id',auth.uid()) into data
 from public.sec_evidence_files f join sec_private.evidence_content c using(id)
 where f.id=v.evidence_id and f.organization_id=p_org and f.site_id=p_site and f.owner_id=v.owner_id;
 if data is null then raise exception 'share denied' using errcode='42501';end if;
 insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'evidence_share_download',v.id);
 return data;
end $f$;
revoke all on function sec_private.evidence_share_download(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.evidence_share_download(uuid,uuid,uuid) to authenticated;
create function public.sec_evidence_share_download(p_org uuid,p_site uuid,p_id uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.evidence_share_download(p_org,p_site,p_id)$r$;
revoke all on function public.sec_evidence_share_download(uuid,uuid,uuid) from public,anon;
grant execute on function public.sec_evidence_share_download(uuid,uuid,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/billing-status-candidate.sql


create function sec_private.billing_status(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $f$
declare r text;current_plan public.sec_subscriptions%rowtype;next_plan public.sec_subscriptions%rowtype;last_end timestamptz;status text;covered boolean;history jsonb;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 select * into current_plan from public.sec_subscriptions where organization_id=p_org and starts_at<=now() and ends_at>now() order by starts_at desc limit 1;
 select * into next_plan from public.sec_subscriptions where organization_id=p_org and starts_at>now() order by starts_at limit 1;
 select max(ends_at) into last_end from public.sec_subscriptions where organization_id=p_org;
 covered:=current_plan.id is not null and (current_plan.plan<>'Essentiel' or current_plan.site_id=p_site);
 status:=case when current_plan.id is not null then case when covered then 'active' else 'site_not_covered' end when last_end is null then 'not_subscribed' when last_end<=now() then 'expired' else 'scheduled' end;
 if r in ('owner','manager') then
 select coalesce(jsonb_agg(to_jsonb(h) order by h.starts_at desc),'[]'::jsonb) into history from (
  select s.id,s.plan,s.period,s.starts_at,s.ends_at,p.amount_fcfa,p.provider_confirmed_at from public.sec_subscriptions s join public.sec_payment_receipts p on p.id=s.receipt_id and p.organization_id=s.organization_id and p.site_id=s.site_id where s.organization_id=p_org and (r='owner' or s.site_id=p_site) order by s.starts_at desc limit 100) h;
 else history:='[]'::jsonb;end if;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'status',status,'covered',covered,
 'current_plan',current_plan.plan,'current_ends_at',current_plan.ends_at,'next_plan',next_plan.plan,'next_starts_at',next_plan.starts_at,
 'erp_entitled',covered and current_plan.plan='Professional','multisite_entitled',covered and current_plan.plan in ('Business','Professional'),
 'history',history,'can_allocate',r='owner','local_protection_unchanged',true,'quotas_defined',false);
end $f$;
revoke all on function sec_private.billing_status(uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.billing_status(uuid,uuid) to authenticated;
create function public.sec_billing_status(p_org uuid,p_site uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.billing_status(p_org,p_site)$r$;
revoke all on function public.sec_billing_status(uuid,uuid) from public,anon;
grant execute on function public.sec_billing_status(uuid,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/asset-tracker-candidate.sql


create table sec_private.tracker_assets(
 organization_id uuid not null,site_id uuid not null,device_id uuid not null,asset_label text not null check(length(trim(asset_label)) between 1 and 120),
 enabled boolean not null,updated_by uuid not null references auth.users(id),updated_at timestamptz not null default now(),
 primary key(organization_id,site_id,device_id),foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id)
);
revoke all on sec_private.tracker_assets from public,anon,authenticated,sec_gateway_ingest;
create table public.sec_asset_positions(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,device_id uuid not null,gateway_id uuid not null,
 observed_at timestamptz not null,latitude double precision not null check(latitude between -90 and 90),longitude double precision not null check(longitude between -180 and 180),
 accuracy_m double precision not null check(accuracy_m>0 and accuracy_m<=5000),created_at timestamptz not null default now(),
 foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id),
 foreign key(organization_id,site_id,gateway_id) references public.sec_devices(organization_id,site_id,id)
);
alter table public.sec_asset_positions enable row level security;
revoke all on public.sec_asset_positions from public,anon,authenticated,sec_gateway_ingest;
grant select on public.sec_asset_positions to authenticated;
create policy asset_position_read on public.sec_asset_positions for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager'));
create index asset_position_scope on public.sec_asset_positions(organization_id,site_id,device_id,observed_at desc,id);
create function sec_private.tracker_manage(p_org uuid,p_site uuid,p_device uuid default null,p_label text default null,p_enabled boolean default null) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare rows jsonb;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
 if p_device is null then
  if p_label is not null or p_enabled is not null then raise exception 'invalid list' using errcode='22023';end if;
 else
  if p_label is null or length(trim(p_label)) not between 1 and 120 or p_enabled is null then raise exception 'invalid asset' using errcode='22023';end if;
  if not exists(select 1 from public.sec_devices where organization_id=p_org and site_id=p_site and id=p_device and kind='tracker') then raise exception 'tracker denied' using errcode='42501';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_device::text,340));
  insert into sec_private.tracker_assets(organization_id,site_id,device_id,asset_label,enabled,updated_by) values(p_org,p_site,p_device,trim(p_label),p_enabled,auth.uid())
  on conflict(organization_id,site_id,device_id) do update set asset_label=excluded.asset_label,enabled=excluded.enabled,updated_by=excluded.updated_by,updated_at=clock_timestamp();
  insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'tracker_config',p_device);
 end if;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.asset_label,x.device_id),'[]'::jsonb) into rows from
 (select t.device_id,t.asset_label,t.enabled,t.updated_at from sec_private.tracker_assets t where t.organization_id=p_org and t.site_id=p_site order by t.asset_label,t.device_id limit 100)x;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'trackers',rows,'asset_only',true);
end $f$;
revoke all on function sec_private.tracker_manage(uuid,uuid,uuid,text,boolean) from public,anon,authenticated;
grant execute on function sec_private.tracker_manage(uuid,uuid,uuid,text,boolean) to authenticated;
create function public.sec_tracker_manage(p_org uuid,p_site uuid,p_device uuid default null,p_label text default null,p_enabled boolean default null) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.tracker_manage(p_org,p_site,p_device,p_label,p_enabled)$r$;
revoke all on function public.sec_tracker_manage(uuid,uuid,uuid,text,boolean) from public,anon;
grant execute on function public.sec_tracker_manage(uuid,uuid,uuid,text,boolean) to authenticated;
create function sec_private.ingest_asset_position(p_gateway uuid,p_org uuid,p_site uuid,p_device uuid,p_event uuid,p_observed timestamptz,p_lat double precision,p_lon double precision,p_accuracy double precision) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare v public.sec_asset_positions%rowtype;
begin
 if p_event is null or p_observed is null or p_observed>now() or p_observed<now()-interval '24 hours' or p_lat is null or p_lat not between -90 and 90 or p_lon is null or p_lon not between -180 and 180 or p_accuracy is null or p_accuracy<=0 or p_accuracy>5000 then raise exception 'invalid position' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_device::text,340));
 if not exists(select 1 from sec_private.tracker_assets t join sec_private.gateway_bindings b on b.organization_id=t.organization_id and b.site_id=t.site_id and b.device_id=t.device_id
 join public.sec_devices g on g.id=b.gateway_id and g.organization_id=b.organization_id and g.site_id=b.site_id
 join public.sec_devices d on d.id=b.device_id and d.organization_id=b.organization_id and d.site_id=b.site_id
 join public.sec_sites s on s.id=b.site_id and s.organization_id=b.organization_id join public.sec_organizations o on o.id=s.organization_id
 where t.organization_id=p_org and t.site_id=p_site and t.device_id=p_device and t.enabled and b.enabled and b.gateway_id=p_gateway and g.kind='gateway' and d.kind='tracker' and s.active and o.active) then raise exception 'tracker denied' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,341));
 select * into v from public.sec_asset_positions where id=p_event;
 if found then
  if v.organization_id<>p_org or v.site_id<>p_site or v.device_id<>p_device or v.gateway_id<>p_gateway or v.observed_at<>p_observed or v.latitude<>p_lat or v.longitude<>p_lon or v.accuracy_m<>p_accuracy then raise exception 'event conflict' using errcode='23505';end if;
 else
  insert into public.sec_asset_positions(id,organization_id,site_id,device_id,gateway_id,observed_at,latitude,longitude,accuracy_m) values(p_event,p_org,p_site,p_device,p_gateway,p_observed,p_lat,p_lon,p_accuracy) returning * into v;
  update public.sec_devices set observed_at=p_observed where organization_id=p_org and site_id=p_site and id=p_device and (observed_at is null or observed_at<p_observed);
 end if;
 return jsonb_build_object('event_id',v.id,'organization_id',v.organization_id,'site_id',v.site_id,'gateway_id',v.gateway_id,'device_id',v.device_id,'state','recorded','physical_action',false);
end $f$;
revoke all on function sec_private.ingest_asset_position(uuid,uuid,uuid,uuid,uuid,timestamptz,double precision,double precision,double precision) from public,anon,authenticated;
grant execute on function sec_private.ingest_asset_position(uuid,uuid,uuid,uuid,uuid,timestamptz,double precision,double precision,double precision) to sec_gateway_ingest;
create function public.sec_tracker_history(p_org uuid,p_site uuid,p_device uuid,p_before timestamptz default null,p_before_id uuid default null) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog as $f$
declare rows jsonb;next_cursor jsonb;last_id uuid;last_time timestamptz;total integer;zones jsonb;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
 if p_device is null or (p_before is null)<>(p_before_id is null) then raise exception 'invalid cursor' using errcode='22023';end if;
 if not exists(select 1 from public.sec_devices where organization_id=p_org and site_id=p_site and id=p_device and kind='tracker') then raise exception 'tracker denied' using errcode='42501';end if;
 with batch as (select id,observed_at,latitude,longitude,accuracy_m from public.sec_asset_positions where organization_id=p_org and site_id=p_site and device_id=p_device and (p_before is null or (observed_at,id)<(p_before,p_before_id)) order by observed_at desc,id desc limit 101),
 page as (select * from batch order by observed_at desc,id desc limit 100)
 select coalesce((select jsonb_agg(to_jsonb(p) order by p.observed_at desc,p.id desc) from page p),'[]'::jsonb),(select count(*) from batch),(select id from page order by observed_at,id limit 1),(select observed_at from page order by observed_at,id limit 1)
 into rows,total,last_id,last_time;
 if total>100 then next_cursor:=jsonb_build_object('before',last_time,'before_id',last_id);end if;
 -- Geofence comparison uses the freshest known source position, with an accuracy band.
 select coalesce(jsonb_agg(jsonb_build_object('zone_id',z.id,'label',z.label,'distance_m',round(d.distance_m::numeric,1),'assessment',case when p.observed_at<now()-interval '120 seconds' then 'stale' when d.distance_m+p.accuracy_m<=z.radius_m then 'inside' when d.distance_m-p.accuracy_m>z.radius_m then 'outside' else 'uncertain' end) order by z.id),'[]'::jsonb) into zones
 from (select latitude,longitude,accuracy_m,observed_at from public.sec_asset_positions where organization_id=p_org and site_id=p_site and device_id=p_device order by observed_at desc,id desc limit 1)p
 join public.sec_geofences z on z.organization_id=p_org and z.site_id=p_site
 cross join lateral(select 12742000*asin(sqrt(least(1.0,greatest(0.0,power(sin(radians(p.latitude-z.latitude)/2),2)+cos(radians(p.latitude))*cos(radians(z.latitude))*power(sin(radians(p.longitude-z.longitude)/2),2))))) as distance_m)d;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'device_id',p_device,'generated_at',now(),'rows',rows,'next',next_cursor,'zones',zones,'position_authenticated',false);
end $f$;
revoke all on function public.sec_tracker_history(uuid,uuid,uuid,timestamptz,uuid) from public,anon;
grant execute on function public.sec_tracker_history(uuid,uuid,uuid,timestamptz,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/presence-report-candidate.sql


create table public.sec_presence_exceptions(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,shift_id uuid not null references public.sec_shifts(id),
 worker_id uuid not null references auth.users(id),kind text not null check(kind in ('arrival','departure','pause_start','pause_end','absence')),
 observed_at timestamptz,reason text not null check(length(trim(reason)) between 1 and 500 and reason !~ '[[:cntrl:]]'),
 state text not null default 'pending_review' check(state in ('pending_review','approved','rejected')),created_at timestamptz not null default now(),
 reviewer_id uuid references auth.users(id),review_reason text,reviewed_at timestamptz,
 check((kind='absence')=(observed_at is null)),check(reviewer_id is null or reviewer_id<>worker_id),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
alter table public.sec_presence_exceptions enable row level security;
revoke all on public.sec_presence_exceptions from public,anon,authenticated;
grant select on public.sec_presence_exceptions to authenticated;
create policy presence_exception_read on public.sec_presence_exceptions for select to authenticated using(sec_private.field_role(organization_id,site_id) in ('owner','manager') or (worker_id=auth.uid() and sec_private.field_role(organization_id,site_id)='operator'));
create index presence_exception_shift on public.sec_presence_exceptions(organization_id,site_id,shift_id,state);
create function public.sec_presence_report(p_org uuid,p_site uuid,p_shift uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog as $f$
declare r text;sh public.sec_shifts%rowtype;x record;phase text:='waiting';last_at timestamptz;arrived timestamptz;departed timestamptz;work_seconds bigint:=0;pause_seconds bigint:=0;anomalies integer:=0;pending integer:=0;rejected integer:=0;reviewed integer:=0;ok boolean;attendance_status text;absence_approved boolean:=false;manual_count integer:=0;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 select * into sh from public.sec_shifts where id=p_shift and organization_id=p_org and site_id=p_site and (r in ('owner','manager') or agent_id=auth.uid());
 if not found then raise exception 'shift denied' using errcode='42501';end if;
 if sh.state='cancelled' then return jsonb_build_object('organization_id',p_org,'site_id',p_site,'shift_id',p_shift,'state','cancelled','attendance_status','cancelled','complete',false,'physical_presence_certified',false);end if;
 select exists(select 1 from public.sec_presence_exceptions where shift_id=p_shift and organization_id=p_org and site_id=p_site and kind='absence' and state='approved') into absence_approved;
 select count(*) into pending from public.sec_presence_exceptions where shift_id=p_shift and organization_id=p_org and site_id=p_site and kind='absence' and state='pending_review';
 for x in select * from (
 select id,action,state,observed_at,false as manual from public.sec_attendance_drafts where organization_id=p_org and site_id=p_site and reporter_id=sh.agent_id and observed_at between sh.starts_at and sh.ends_at
 union all select id,kind,case state when 'approved' then 'reviewed' else state end,observed_at,true from public.sec_presence_exceptions where organization_id=p_org and site_id=p_site and shift_id=p_shift and kind<>'absence'
 ) q order by observed_at,id loop
  if x.state='pending_review' then pending:=pending+1;continue;elsif x.state='rejected' then rejected:=rejected+1;continue;end if;
  reviewed:=reviewed+1;if x.manual then manual_count:=manual_count+1;end if;
  if last_at is not null and x.observed_at<=last_at then anomalies:=anomalies+1;continue;end if;
  if phase='waiting' and x.action='arrival' then arrived:=x.observed_at;phase:='working';
  elsif phase='working' and x.action='pause_start' then work_seconds:=work_seconds+floor(extract(epoch from x.observed_at-last_at))::bigint;phase:='paused';
  elsif phase='paused' and x.action='pause_end' then pause_seconds:=pause_seconds+floor(extract(epoch from x.observed_at-last_at))::bigint;phase:='working';
  elsif phase='working' and x.action='departure' then work_seconds:=work_seconds+floor(extract(epoch from x.observed_at-last_at))::bigint;departed:=x.observed_at;phase:='finished';
  else anomalies:=anomalies+1;continue;end if;
  last_at:=x.observed_at;
 end loop;
 if absence_approved and reviewed>0 then anomalies:=anomalies+1;end if;
 ok:=not absence_approved and phase='finished' and anomalies=0 and pending=0 and sh.state in ('accepted','completed');
 attendance_status:=case
 when sh.state='planned' then 'not_accepted'
 when ok then 'reviewed_complete'
 when absence_approved and reviewed=0 and pending=0 and anomalies=0 then 'absence_reviewed'
 when pending>0 or anomalies>0 then 'review_required'
 when now()<sh.starts_at then 'scheduled'
 when now()<=sh.ends_at then 'in_progress_unconfirmed'
 when reviewed=0 and rejected=0 then 'missing_evidence'
 else 'incomplete_evidence' end;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'shift_id',p_shift,'state',sh.state,'attendance_status',attendance_status,'complete',ok,'phase',phase,
 'scheduled_start',sh.starts_at,'scheduled_end',sh.ends_at,'arrived_at',arrived,'departed_at',departed,'pending',pending,'rejected',rejected,'reviewed',reviewed,'anomalies',anomalies,'manual_approved_events',manual_count,'absence_approved',absence_approved,
 'worked_seconds',case when ok then work_seconds end,'pause_seconds',case when ok then pause_seconds end,
 'late_seconds',case when arrived is not null then floor(extract(epoch from arrived-sh.starts_at))::bigint end,
 'early_departure_seconds',case when departed is not null then floor(extract(epoch from sh.ends_at-departed))::bigint end,
 'physical_presence_certified',false);
end $f$;
revoke all on function public.sec_presence_report(uuid,uuid,uuid) from public,anon;
grant execute on function public.sec_presence_report(uuid,uuid,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/device-provision-candidate.sql


create table sec_private.device_profiles(
 device_id uuid primary key references public.sec_devices(id),organization_id uuid not null,site_id uuid not null,
 manufacturer text not null check(length(trim(manufacturer)) between 1 and 80),model text not null check(length(trim(model)) between 1 and 120),firmware text not null check(length(trim(firmware)) between 1 and 80),
 reference text not null check(reference ~ '^[A-Za-z0-9._-]{1,80}$'),registered_by uuid not null references auth.users(id),created_at timestamptz not null default now(),
 unique(organization_id,site_id,reference),foreign key(organization_id,site_id,device_id) references public.sec_devices(organization_id,site_id,id)
);
revoke all on sec_private.device_profiles from public,anon,authenticated,sec_gateway_ingest;
create table sec_private.provision_events(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,actor_id uuid not null references auth.users(id),operation text not null,detail_hash text not null,receipt jsonb not null,created_at timestamptz not null default now(),
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
revoke all on sec_private.provision_events from public,anon,authenticated,sec_gateway_ingest;
create function sec_private.device_provision(p_org uuid,p_site uuid,p_event uuid,p_op text,p_detail jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare r text;h text;v sec_private.provision_events%rowtype;d uuid;g uuid;k text;label text;manufacturer text;model text;firmware text;reference text;receipt jsonb;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'')<>'owner' then raise exception 'owner required' using errcode='42501';end if;
 if p_event is null or p_op is null or p_op not in ('register','bind','revoke') or jsonb_typeof(p_detail) is distinct from 'object' or octet_length(p_detail::text)>2048 then raise exception 'invalid request' using errcode='22023';end if;
 h:=encode(sha256(convert_to(p_detail::text,'UTF8')),'hex');
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,361));
 select * into v from sec_private.provision_events where id=p_event;
 if found then
  if v.organization_id<>p_org or v.site_id<>p_site or v.actor_id<>auth.uid() or v.operation<>p_op or v.detail_hash<>h then raise exception 'event conflict' using errcode='23505';end if;
  return v.receipt;
 end if;
 if p_op='register' then
  if p_detail-'label'-'kind'-'manufacturer'-'model'-'firmware'-'reference'<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  k:=p_detail->>'kind';label:=trim(coalesce(p_detail->>'label',''));manufacturer:=trim(coalesce(p_detail->>'manufacturer',''));model:=trim(coalesce(p_detail->>'model',''));firmware:=trim(coalesce(p_detail->>'firmware',''));reference:=coalesce(p_detail->>'reference','');
  if k is null or k not in ('camera','gateway','smoke','fire','audio','tracker','access','environment') or length(label) not between 1 and 120 or length(manufacturer) not between 1 and 80 or length(model) not between 1 and 120 or length(firmware) not between 1 and 80 or reference !~ '^[A-Za-z0-9._-]{1,80}$' then raise exception 'invalid device profile' using errcode='22023';end if;
  d:=p_event;
  insert into public.sec_devices(id,organization_id,site_id,label,kind) values(d,p_org,p_site,label,k);
  insert into sec_private.device_profiles values(d,p_org,p_site,manufacturer,model,firmware,reference,auth.uid(),now());
  receipt:=jsonb_build_object('device_id',d,'state','registered','kind',k,'compatibility_verified',false);
 else
  if p_detail-'gateway_id'-'device_id'<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  d:=(p_detail->>'device_id')::uuid;g:=(p_detail->>'gateway_id')::uuid;
  if d is null or g is null or d=g or not exists(select 1 from public.sec_devices where id=g and organization_id=p_org and site_id=p_site and kind='gateway') or not exists(select 1 from public.sec_devices where id=d and organization_id=p_org and site_id=p_site and kind<>'gateway') then raise exception 'binding denied' using errcode='42501';end if;
  perform pg_advisory_xact_lock(hashtextextended(d::text,362));
  if p_op='bind' then
   -- Prevent an implicit second trusted source; explicit revocation is required before moving a device.
   if exists(select 1 from sec_private.gateway_bindings where organization_id=p_org and site_id=p_site and device_id=d and gateway_id<>g and enabled) then raise exception 'active gateway exists' using errcode='23505';end if;
   insert into sec_private.gateway_bindings(gateway_id,organization_id,site_id,device_id,enabled) values(g,p_org,p_site,d,true) on conflict(gateway_id,device_id) do update set enabled=true;
  else
   update sec_private.gateway_bindings set enabled=false where gateway_id=g and organization_id=p_org and site_id=p_site and device_id=d;
   if not found then raise exception 'binding denied' using errcode='42501';end if;
  end if;
  receipt:=jsonb_build_object('device_id',d,'gateway_id',g,'state',case when p_op='bind' then 'bound' else 'revoked' end);
 end if;
 receipt:=receipt||jsonb_build_object('event_id',p_event,'organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_op,'physical_action',false,'transport_configured',false);
 insert into sec_private.provision_events(id,organization_id,site_id,actor_id,operation,detail_hash,receipt) values(p_event,p_org,p_site,auth.uid(),p_op,h,receipt);
 insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'device_'||p_op,d);
 return receipt;
end $f$;
revoke all on function sec_private.device_provision(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function sec_private.device_provision(uuid,uuid,uuid,text,jsonb) to authenticated;
create function public.sec_device_provision(p_org uuid,p_site uuid,p_event uuid,p_op text,p_detail jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.device_provision(p_org,p_site,p_event,p_op,p_detail)$r$;
revoke all on function public.sec_device_provision(uuid,uuid,uuid,text,jsonb) from public,anon;
grant execute on function public.sec_device_provision(uuid,uuid,uuid,text,jsonb) to authenticated;
create function sec_private.device_inventory(p_org uuid,p_site uuid,p_after uuid default null) returns jsonb language plpgsql stable security definer set search_path=pg_catalog as $f$
declare r text;data jsonb;next_cursor uuid;n integer;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager') then raise exception 'denied' using errcode='42501';end if;
 with batch as (select d.id,d.label,d.kind,d.observed_at,p.manufacturer,p.model,p.firmware,p.reference,false as compatibility_verified,
 (select coalesce(jsonb_agg(jsonb_build_object('gateway_id',b.gateway_id,'enabled',b.enabled) order by b.gateway_id),'[]'::jsonb) from sec_private.gateway_bindings b where b.organization_id=p_org and b.site_id=p_site and b.device_id=d.id) as bindings
 from public.sec_devices d left join sec_private.device_profiles p on p.device_id=d.id and p.organization_id=d.organization_id and p.site_id=d.site_id
 where d.organization_id=p_org and d.site_id=p_site and (p_after is null or d.id>p_after) order by d.id limit 101),
 page as (select * from batch order by id limit 100)
 select coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from page x),'[]'::jsonb),(select count(*) from batch),(select id from page order by id desc limit 1) into data,n,next_cursor;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'can_provision',r='owner','devices',data,'next',case when n>100 then next_cursor end,'physical_action',false);
end $f$;
revoke all on function sec_private.device_inventory(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.device_inventory(uuid,uuid,uuid) to authenticated;
create function public.sec_device_inventory(p_org uuid,p_site uuid,p_after uuid default null) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.device_inventory(p_org,p_site,p_after)$r$;
revoke all on function public.sec_device_inventory(uuid,uuid,uuid) from public,anon;
grant execute on function public.sec_device_inventory(uuid,uuid,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/support-attachment-candidate.sql


create table sec_private.support_attachments(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,case_id uuid not null references public.sec_support_cases(id),
 evidence_id uuid not null references public.sec_evidence_files(id),owner_id uuid not null references auth.users(id),
 created_at timestamptz not null default now(),revoked_at timestamptz,
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
revoke all on sec_private.support_attachments from public,anon,authenticated;
create index support_attachment_case on sec_private.support_attachments(organization_id,site_id,case_id,created_at);
create function sec_private.support_attachment(p_org uuid,p_site uuid,p_case uuid,p_op text,p_id uuid default null,p_evidence uuid default null) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare c public.sec_support_cases%rowtype;v sec_private.support_attachments%rowtype;result jsonb;customer boolean;agent boolean;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 select * into c from public.sec_support_cases where id=p_case and organization_id=p_org and site_id=p_site for update;
 if not found then raise exception 'case denied' using errcode='42501';end if;
 customer:=c.requester_id=auth.uid();agent:=coalesce(c.agent_id=auth.uid(),false) and sec_private.is_support_agent(p_org,p_site) and c.state in ('assigned','waiting_customer');
 if not(customer or agent) then raise exception 'case denied' using errcode='42501';end if;
 if p_op='list' and p_id is null and p_evidence is null then
  select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc,x.id),'[]'::jsonb) into result from
  (select s.id,s.evidence_id,s.owner_id,s.created_at,s.revoked_at,f.reference,f.digest,f.size_bytes from sec_private.support_attachments s join public.sec_evidence_files f on f.id=s.evidence_id and f.owner_id=s.owner_id and f.organization_id=s.organization_id and f.site_id=s.site_id where s.organization_id=p_org and s.site_id=p_site and s.case_id=p_case and (s.owner_id=auth.uid() or s.revoked_at is null) order by s.created_at desc,s.id limit 100)x;
 elsif p_op='add' and p_id is not null and p_evidence is not null and c.state in ('open','assigned','waiting_customer') then
  if not exists(select 1 from public.sec_evidence_files where id=p_evidence and owner_id=auth.uid() and organization_id=p_org and site_id=p_site) then raise exception 'evidence denied' using errcode='42501';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_id::text,381));
  select * into v from sec_private.support_attachments where id=p_id;
  if found then
   if v.organization_id<>p_org or v.site_id<>p_site or v.case_id<>p_case or v.owner_id<>auth.uid() or v.evidence_id<>p_evidence then raise exception 'event conflict' using errcode='23505';end if;
  else
   if (select count(*) from sec_private.support_attachments where case_id=p_case and revoked_at is null)>=100 then raise exception 'attachment limit' using errcode='22023';end if;
   insert into sec_private.support_attachments(id,organization_id,site_id,case_id,evidence_id,owner_id) values(p_id,p_org,p_site,p_case,p_evidence,auth.uid()) returning * into v;
   insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'support_attachment_add',v.id);
  end if;
  result:=to_jsonb(v);
 elsif p_op='revoke' and p_id is not null and p_evidence is null then
  select * into v from sec_private.support_attachments where id=p_id and organization_id=p_org and site_id=p_site and case_id=p_case and owner_id=auth.uid() for update;
  if not found then raise exception 'attachment denied' using errcode='42501';end if;
  if v.revoked_at is null then update sec_private.support_attachments set revoked_at=clock_timestamp() where id=v.id returning * into v;
   insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'support_attachment_revoke',v.id);end if;
  result:=to_jsonb(v);
 elsif p_op='download' and p_id is not null and p_evidence is null then
  select * into v from sec_private.support_attachments where id=p_id and organization_id=p_org and site_id=p_site and case_id=p_case and revoked_at is null for update;
  if not found then raise exception 'attachment denied' using errcode='42501';end if;
  select jsonb_build_object('id',v.id,'evidence_id',f.id,'digest',f.digest,'base64',replace(encode(b.content,'base64'),E'\n','')) into result from public.sec_evidence_files f join sec_private.evidence_content b using(id) where f.id=v.evidence_id and f.organization_id=p_org and f.site_id=p_site and f.owner_id=v.owner_id;
  if result is null then raise exception 'attachment denied' using errcode='42501';end if;
  insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'support_attachment_download',v.id);
 else raise exception 'invalid operation' using errcode='22023';end if;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'case_id',p_case,'operation',p_op,'result',result);
end $f$;
revoke all on function sec_private.support_attachment(uuid,uuid,uuid,text,uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.support_attachment(uuid,uuid,uuid,text,uuid,uuid) to authenticated;
create function public.sec_support_attachment(p_org uuid,p_site uuid,p_case uuid,p_op text,p_id uuid default null,p_evidence uuid default null) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.support_attachment(p_org,p_site,p_case,p_op,p_id,p_evidence)$r$;
revoke all on function public.sec_support_attachment(uuid,uuid,uuid,text,uuid,uuid) from public,anon;
grant execute on function public.sec_support_attachment(uuid,uuid,uuid,text,uuid,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/support-roster-candidate.sql


create function sec_private.support_roster(p_org uuid,p_site uuid,p_user uuid default null,p_active boolean default null) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare r text;data jsonb;released integer:=0;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'')<>'owner' then raise exception 'owner required' using errcode='42501';end if;
 if (p_user is null)<>(p_active is null) then raise exception 'invalid operation' using errcode='22023';end if;
 if p_user is not null then
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text,392));
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text||':'||p_user::text,391));
  if not exists(select 1 from public.sec_site_memberships sm join public.sec_memberships m using(organization_id,user_id) where sm.organization_id=p_org and sm.site_id=p_site and sm.user_id=p_user and sm.active and m.active and m.role in ('owner','manager','operator')) then raise exception 'member denied' using errcode='42501';end if;
  if p_active then
   insert into sec_private.support_agents values(p_org,p_site,p_user,true) on conflict(organization_id,site_id,user_id) do update set active=true;
  else
   update sec_private.support_agents set active=false where organization_id=p_org and site_id=p_site and user_id=p_user;
   if not found then raise exception 'agent denied' using errcode='42501';end if;
   -- Return ongoing work to the authorized queue, preserving message history and SLA.
   update public.sec_support_cases set agent_id=null,state='open' where organization_id=p_org and site_id=p_site and agent_id=p_user and state in ('assigned','waiting_customer');
   get diagnostics released=row_count;
  end if;
  insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),case when p_active then 'support_agent_enable' else 'support_agent_disable' end,p_user);
 end if;
 select coalesce(jsonb_agg(jsonb_build_object('user_id',m.user_id,'role',m.role,'active',coalesce(a.active,false)) order by m.user_id),'[]'::jsonb) into data
 from public.sec_memberships m join public.sec_site_memberships sm using(organization_id,user_id)
 left join sec_private.support_agents a on a.organization_id=sm.organization_id and a.site_id=sm.site_id and a.user_id=sm.user_id
 where m.organization_id=p_org and sm.site_id=p_site and m.active and sm.active and m.role in ('owner','manager','operator');
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'members',data,'released',released);
end $f$;
revoke all on function sec_private.support_roster(uuid,uuid,uuid,boolean) from public,anon,authenticated;
grant execute on function sec_private.support_roster(uuid,uuid,uuid,boolean) to authenticated;
create function public.sec_support_roster(p_org uuid,p_site uuid,p_user uuid default null,p_active boolean default null) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.support_roster(p_org,p_site,p_user,p_active)$r$;
revoke all on function public.sec_support_roster(uuid,uuid,uuid,boolean) from public,anon;
grant execute on function public.sec_support_roster(uuid,uuid,uuid,boolean) to authenticated;


-- SOURCE docs/naxa-security/contracts/evidence-inventory-candidate.sql


create index sec_evidence_inventory_scope on public.sec_evidence_files(organization_id,site_id,owner_id,created_at desc,id desc);
create function sec_private.evidence_inventory(p_org uuid,p_site uuid,p_before timestamptz default null,p_before_id uuid default null,p_verify uuid default null) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare v jsonb;total bigint;bytes bigint;next_at timestamptz;next_id uuid;n int;checked jsonb;
begin
 if coalesce(sec_private.field_role(p_org,p_site),'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 if (p_before is null)<>(p_before_id is null) or (p_verify is not null and p_before is not null) then raise exception 'invalid operation' using errcode='22023';end if;
 if p_verify is not null then
  select jsonb_build_object('id',f.id,'size_matches',coalesce(octet_length(c.content)=f.size_bytes,false),'digest_matches',coalesce(encode(sha256(c.content),'hex')=f.digest,false),'checked_at',clock_timestamp()) into checked
  from public.sec_evidence_files f left join sec_private.evidence_content c using(id)
  where f.id=p_verify and f.organization_id=p_org and f.site_id=p_site and f.owner_id=auth.uid();
  if checked is null then
   insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,outcome) values(p_org,p_site,auth.uid(),'evidence_integrity_check','denied');
   return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'verification',null,'denied',true);
  end if;
  insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'evidence_integrity_check',p_verify);
  return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'verification',checked,'denied',false);
 end if;
 select count(*),coalesce(sum(size_bytes),0) into total,bytes from public.sec_evidence_files where organization_id=p_org and site_id=p_site and owner_id=auth.uid();
 with batch as (select id,reference,digest,size_bytes,created_at from public.sec_evidence_files where organization_id=p_org and site_id=p_site and owner_id=auth.uid() and (p_before is null or (created_at,id)<(p_before,p_before_id)) order by created_at desc,id desc limit 101),
 page as(select * from batch order by created_at desc,id desc limit 100)
 select coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc,x.id desc) from page x),'[]'::jsonb),(select count(*) from batch),(select created_at from page order by created_at,id limit 1),(select id from page order by created_at,id limit 1) into v,n,next_at,next_id;
 insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'evidence_inventory_read',p_site);
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'files',v,'total_files',total,'total_bytes',bytes,'max_file_bytes',262144,'quota_configured',false,'next',case when n>100 then jsonb_build_object('before',next_at,'before_id',next_id) end);
end $f$;
revoke all on function sec_private.evidence_inventory(uuid,uuid,timestamptz,uuid,uuid) from public,anon,authenticated;
grant execute on function sec_private.evidence_inventory(uuid,uuid,timestamptz,uuid,uuid) to authenticated;
create function public.sec_evidence_inventory(p_org uuid,p_site uuid,p_before timestamptz default null,p_before_id uuid default null,p_verify uuid default null) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.evidence_inventory(p_org,p_site,p_before,p_before_id,p_verify)$r$;
revoke all on function public.sec_evidence_inventory(uuid,uuid,timestamptz,uuid,uuid) from public,anon;
grant execute on function public.sec_evidence_inventory(uuid,uuid,timestamptz,uuid,uuid) to authenticated;


-- SOURCE docs/naxa-security/contracts/presence-qr-candidate.sql


create table sec_private.presence_challenges(
 id uuid primary key,organization_id uuid not null,site_id uuid not null,shift_id uuid not null references public.sec_shifts(id),worker_id uuid not null references auth.users(id),issuer_id uuid not null references auth.users(id),
 action text not null check(action in ('arrival','departure','pause_start','pause_end')),digest text not null unique check(digest ~ '^[a-f0-9]{64}$'),
 issued_at timestamptz not null default now(),expires_at timestamptz not null,used_event uuid unique,used_hash text,used_receipt jsonb,
 foreign key(organization_id,site_id) references public.sec_sites(organization_id,id),check(worker_id<>issuer_id),check(expires_at>issued_at and expires_at<=issued_at+interval '120 seconds'),
 check((used_event is null and used_hash is null and used_receipt is null) or (used_event is not null and used_hash is not null and used_receipt is not null))
);
revoke all on sec_private.presence_challenges from public,anon,authenticated;
alter table public.sec_attendance_drafts add column qr_challenge_id uuid references sec_private.presence_challenges(id);
create unique index sec_attendance_qr_once on public.sec_attendance_drafts(qr_challenge_id) where qr_challenge_id is not null;
create function sec_private.presence_qr(p_org uuid,p_site uuid,p_event uuid,p_op text,p_target uuid,p_detail jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare r text;sh public.sec_shifts%rowtype;v sec_private.presence_challenges%rowtype;token text;h text;op_action text;lat double precision;lon double precision;accuracy double precision;obs timestamptz;src text;mock boolean;draft uuid;result jsonb;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager','operator') or p_event is null or p_target is null or p_op is null or jsonb_typeof(p_detail) is distinct from 'object' or octet_length(p_detail::text)>2048 then raise exception 'denied' using errcode='42501';end if;
 token:=p_detail->>'token';
 if token is null or token !~ '^[a-f0-9]{64}$' then raise exception 'invalid token' using errcode='22023';end if;
 h:=encode(sha256(convert_to(p_detail::text,'UTF8')),'hex');
 perform pg_advisory_xact_lock(hashtextextended(p_event::text,411));
 if p_op='issue' then
  if r not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
  if p_detail-'token'-'action'<>'{}'::jsonb then raise exception 'unknown fields' using errcode='22023';end if;
  op_action:=p_detail->>'action';
  if op_action is null or op_action not in ('arrival','departure','pause_start','pause_end') then raise exception 'invalid action' using errcode='22023';end if;
  select * into sh from public.sec_shifts where id=p_target and organization_id=p_org and site_id=p_site for update;
  if not found or sh.agent_id=auth.uid() then raise exception 'shift denied' using errcode='42501';end if;
  select * into v from sec_private.presence_challenges where id=p_event;
  if found then
   if v.organization_id<>p_org or v.site_id<>p_site or v.shift_id<>p_target or v.issuer_id<>auth.uid() or v.action<>op_action or v.digest<>encode(sha256(convert_to(token,'UTF8')),'hex') then raise exception 'event conflict' using errcode='23505';end if;
  else
   if sh.state<>'accepted' or (now()<sh.starts_at or now()>=sh.ends_at) or not exists(select 1 from public.sec_site_memberships sm join public.sec_memberships m using(organization_id,user_id) where sm.organization_id=p_org and sm.site_id=p_site and sm.user_id=sh.agent_id and sm.active and m.active and m.role in ('owner','manager','operator')) then raise exception 'shift unavailable' using errcode='42501';end if;
   if exists(select 1 from sec_private.presence_challenges where shift_id=sh.id and action=op_action and used_event is null and expires_at>now()) then raise exception 'active challenge exists' using errcode='23505';end if;
   insert into sec_private.presence_challenges(id,organization_id,site_id,shift_id,worker_id,issuer_id,action,digest,expires_at) values(p_event,p_org,p_site,sh.id,sh.agent_id,auth.uid(),op_action,encode(sha256(convert_to(token,'UTF8')),'hex'),least(now()+interval '120 seconds',sh.ends_at)) returning * into v;
   insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'presence_qr_issue',v.id);
  end if;
  result:=jsonb_build_object('challenge_id',v.id,'shift_id',v.shift_id,'action',v.action,'expires_at',v.expires_at,'state','issued');
 elsif p_op='consume' then
  if p_detail-'token'-'lat'-'lon'-'accuracy_m'-'observed_at'-'source'-'mock_reported'<>'{}'::jsonb then raise exception 'unknown fields' using errcode='22023';end if;
  select * into v from sec_private.presence_challenges where id=p_target and organization_id=p_org and site_id=p_site and worker_id=auth.uid() for update;
  if not found or v.digest<>encode(sha256(convert_to(token,'UTF8')),'hex') then raise exception 'challenge denied' using errcode='42501';end if;
  if v.used_event is not null then
   if v.used_event=p_event and v.used_hash=h then return v.used_receipt;end if;
   raise exception 'challenge consumed' using errcode='42501';
  end if;
  if v.expires_at<=now() then raise exception 'challenge expired' using errcode='42501';end if;
  select * into sh from public.sec_shifts where id=v.shift_id and organization_id=p_org and site_id=p_site for update;
  if not found or sh.agent_id<>auth.uid() or sh.state<>'accepted' or now() not between sh.starts_at and sh.ends_at then raise exception 'shift unavailable' using errcode='42501';end if;
  if jsonb_typeof(p_detail->'lat') is distinct from 'number' or jsonb_typeof(p_detail->'lon') is distinct from 'number' or jsonb_typeof(p_detail->'accuracy_m') is distinct from 'number' or jsonb_typeof(p_detail->'observed_at') is distinct from 'string' then raise exception 'invalid GPS' using errcode='22023';end if;
  lat:=(p_detail->>'lat')::double precision;lon:=(p_detail->>'lon')::double precision;accuracy:=(p_detail->>'accuracy_m')::double precision;obs:=(p_detail->>'observed_at')::timestamptz;src:=p_detail->>'source';mock:=(p_detail->>'mock_reported')::boolean;
  if obs is null or lat is null or lon is null or accuracy is null or lat not between -90 and 90 or lon not between -180 and 180 or accuracy<=0 or accuracy>100 or obs not between greatest(now()-interval '120 seconds',sh.starts_at) and now() or not coalesce((src='browser' and mock is null) or (src='android' and mock is false),false) then raise exception 'invalid GPS declaration' using errcode='22023';end if;
  insert into public.sec_attendance_drafts(organization_id,site_id,reporter_id,request_id,action,lat,lon,accuracy_m,observed_at,source,mock_reported,qr_challenge_id)
  values(p_org,p_site,auth.uid(),p_event,v.action,lat,lon,accuracy,obs,src,mock,v.id) returning id into draft;
  result:=jsonb_build_object('challenge_id',v.id,'shift_id',v.shift_id,'action',v.action,'draft_id',draft,'state','pending_review','organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'event_id',p_event,'operation',p_op,'physical_presence_certified',false);
  update sec_private.presence_challenges set used_event=p_event,used_hash=h,used_receipt=result where id=v.id;
  insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'presence_qr_consume',v.id);
  return result;
 else raise exception 'invalid operation' using errcode='22023';end if;
 return result||jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'event_id',p_event,'operation',p_op,'physical_presence_certified',false);
end $f$;
revoke all on function sec_private.presence_qr(uuid,uuid,uuid,text,uuid,jsonb) from public,anon,authenticated;
grant execute on function sec_private.presence_qr(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;
create function public.sec_presence_qr(p_org uuid,p_site uuid,p_event uuid,p_op text,p_target uuid,p_detail jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.presence_qr(p_org,p_site,p_event,p_op,p_target,p_detail)$r$;
revoke all on function public.sec_presence_qr(uuid,uuid,uuid,text,uuid,jsonb) from public,anon;
grant execute on function public.sec_presence_qr(uuid,uuid,uuid,text,uuid,jsonb) to authenticated;


-- SOURCE docs/naxa-security/contracts/presence-exception-candidate.sql


create function sec_private.presence_exception(p_org uuid,p_site uuid,p_op text,p_id uuid default null,p_shift uuid default null,p_detail jsonb default '{}'::jsonb) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare r text;sh public.sec_shifts%rowtype;v public.sec_presence_exceptions%rowtype;k text;why text;obs timestamptz;decision text;result jsonb;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager','operator') or p_op is null or jsonb_typeof(p_detail) is distinct from 'object' or octet_length(p_detail::text)>2048 then raise exception 'denied' using errcode='42501';end if;
 if p_op='list' and p_id is null and p_shift is not null and p_detail='{}'::jsonb then
  select * into sh from public.sec_shifts where id=p_shift and organization_id=p_org and site_id=p_site and (r in ('owner','manager') or agent_id=auth.uid());
  if not found then raise exception 'shift denied' using errcode='42501';end if;
  select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc,x.id),'[]'::jsonb) into result from (select * from public.sec_presence_exceptions where organization_id=p_org and site_id=p_site and shift_id=p_shift order by created_at desc,id limit 100)x;
 elsif p_op='submit' and p_id is not null and p_shift is not null then
  if p_detail-'kind'-'observed_at'-'reason'<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  k:=p_detail->>'kind';why:=trim(coalesce(p_detail->>'reason',''));obs:=(p_detail->>'observed_at')::timestamptz;
  if k is null or k not in ('arrival','departure','pause_start','pause_end','absence') or length(why) not between 1 and 500 or why ~ '[[:cntrl:]]' or (k='absence')<>(obs is null) then raise exception 'invalid exception' using errcode='22023';end if;
  select * into sh from public.sec_shifts where id=p_shift and organization_id=p_org and site_id=p_site and agent_id=auth.uid() for update;
  if not found then raise exception 'shift denied' using errcode='42501';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_id::text,421));
  select * into v from public.sec_presence_exceptions where id=p_id;
  if found then
   if v.organization_id<>p_org or v.site_id<>p_site or v.shift_id<>p_shift or v.worker_id<>auth.uid() or v.kind<>k or v.reason<>why or v.observed_at is distinct from obs then raise exception 'event conflict' using errcode='23505';end if;
  else
   if sh.state not in ('accepted','completed') or (k='absence' and now()<sh.ends_at) or (obs is not null and (obs not between sh.starts_at and sh.ends_at or obs>now())) then raise exception 'invalid shift window' using errcode='22023';end if;
   if exists(select 1 from public.sec_presence_exceptions where shift_id=p_shift and kind=k and observed_at is not distinct from obs and state in ('pending_review','approved')) then raise exception 'duplicate exception' using errcode='23505';end if;
   insert into public.sec_presence_exceptions(id,organization_id,site_id,shift_id,worker_id,kind,observed_at,reason) values(p_id,p_org,p_site,p_shift,auth.uid(),k,obs,why) returning * into v;
   insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'presence_exception_submit',v.id);
  end if;
  result:=to_jsonb(v);
 elsif p_op='review' and p_id is not null and p_shift is not null then
  if r not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
  if p_detail-'decision'-'reason'<>'{}'::jsonb then raise exception 'invalid fields' using errcode='22023';end if;
  decision:=p_detail->>'decision';why:=trim(coalesce(p_detail->>'reason',''));
  if decision is null or decision not in ('approved','rejected') or length(why) not between 1 and 500 or why ~ '[[:cntrl:]]' then raise exception 'invalid review' using errcode='22023';end if;
  select * into sh from public.sec_shifts where id=p_shift and organization_id=p_org and site_id=p_site for update;
  if not found then raise exception 'shift denied' using errcode='42501';end if;
  select * into v from public.sec_presence_exceptions where id=p_id and organization_id=p_org and site_id=p_site and shift_id=p_shift for update;
  if not found or v.worker_id=auth.uid() then raise exception 'independent review required' using errcode='42501';end if;
  if v.state<>'pending_review' then
   if v.state<>decision or v.reviewer_id<>auth.uid() or v.review_reason<>why then raise exception 'already reviewed' using errcode='23505';end if;
  else
   if decision='approved' and sh.state not in ('accepted','completed') then raise exception 'invalid shift state' using errcode='22023';end if;
   if decision='approved' and v.kind='absence' and (exists(select 1 from public.sec_attendance_drafts d where d.organization_id=p_org and d.site_id=p_site and d.reporter_id=sh.agent_id and d.observed_at between sh.starts_at and sh.ends_at and d.state<>'rejected') or exists(select 1 from public.sec_presence_exceptions e where e.shift_id=p_shift and e.kind<>'absence' and e.state<>'rejected')) then raise exception 'conflicting evidence' using errcode='22023';end if;
   if decision='approved' and v.kind<>'absence' and exists(select 1 from public.sec_presence_exceptions e where e.shift_id=p_shift and e.kind='absence' and e.state='approved') then raise exception 'conflicting absence' using errcode='22023';end if;
   update public.sec_presence_exceptions set state=decision,reviewer_id=auth.uid(),review_reason=why,reviewed_at=clock_timestamp() where id=v.id returning * into v;
   insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'presence_exception_review',v.id);
  end if;
  result:=to_jsonb(v);
 else raise exception 'invalid operation' using errcode='22023';end if;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_op,'shift_id',p_shift,'result',result,'physical_presence_certified',false);
end $f$;
revoke all on function sec_private.presence_exception(uuid,uuid,text,uuid,uuid,jsonb) from public,anon,authenticated;
grant execute on function sec_private.presence_exception(uuid,uuid,text,uuid,uuid,jsonb) to authenticated;
create function public.sec_presence_exception(p_org uuid,p_site uuid,p_op text,p_id uuid default null,p_shift uuid default null,p_detail jsonb default '{}'::jsonb) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.presence_exception(p_org,p_site,p_op,p_id,p_shift,p_detail)$r$;
revoke all on function public.sec_presence_exception(uuid,uuid,text,uuid,uuid,jsonb) from public,anon;
grant execute on function public.sec_presence_exception(uuid,uuid,text,uuid,uuid,jsonb) to authenticated;


-- SOURCE docs/naxa-security/contracts/evidence-policy-candidate.sql


create table sec_private.evidence_site_policy(
 organization_id uuid not null,site_id uuid not null,max_bytes bigint not null check(max_bytes between 1 and 9007199254740991),
 retention_days integer not null check(retention_days between 1 and 3650),legal_hold boolean not null default true,
 changed_by uuid not null references auth.users(id),changed_at timestamptz not null default clock_timestamp(),
 primary key(organization_id,site_id),foreign key(organization_id,site_id) references public.sec_sites(organization_id,id)
);
revoke all on sec_private.evidence_site_policy from public,anon,authenticated;
create index evidence_site_volume on public.sec_evidence_files(organization_id,site_id,created_at);
create function sec_private.evidence_limit_guard() returns trigger language plpgsql security definer set search_path=pg_catalog as $f$
declare cap bigint;used numeric;
begin
 perform pg_advisory_xact_lock(hashtextextended(new.organization_id::text||':'||new.site_id::text,431));
 select max_bytes into cap from sec_private.evidence_site_policy where organization_id=new.organization_id and site_id=new.site_id;
 if cap is not null then
  select coalesce(sum(size_bytes),0) into used from public.sec_evidence_files where organization_id=new.organization_id and site_id=new.site_id;
  if used+new.size_bytes>cap then raise exception 'site storage limit exceeded' using errcode='22023';end if;
 end if;
 return new;
end $f$;
revoke all on function sec_private.evidence_limit_guard() from public,anon,authenticated;
create trigger evidence_limit_before_insert before insert on public.sec_evidence_files for each row execute function sec_private.evidence_limit_guard();
create function sec_private.evidence_site_policy_rpc(p_org uuid,p_site uuid,p_max_bytes bigint default null,p_retention_days integer default null,p_hold boolean default null) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare v sec_private.evidence_site_policy%rowtype;used numeric;n bigint;old_n bigint:=0;old_bytes numeric:=0;cutoff timestamptz;
begin
 if sec_private.field_role(p_org,p_site) is distinct from 'owner' then raise exception 'owner required' using errcode='42501';end if;
 if not ((p_max_bytes is null and p_retention_days is null and p_hold is null) or (p_max_bytes is not null and p_retention_days is not null and p_hold is not null)) or (p_max_bytes is not null and (p_max_bytes not between 1 and 9007199254740991 or p_retention_days not between 1 and 3650)) then raise exception 'invalid policy' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_site::text,431));
 select count(*),coalesce(sum(size_bytes),0) into n,used from public.sec_evidence_files where organization_id=p_org and site_id=p_site;
 if p_max_bytes is not null then
  if p_max_bytes<used then raise exception 'limit below existing volume' using errcode='22023';end if;
  insert into sec_private.evidence_site_policy(organization_id,site_id,max_bytes,retention_days,legal_hold,changed_by) values(p_org,p_site,p_max_bytes,p_retention_days,p_hold,auth.uid())
  on conflict(organization_id,site_id) do update set max_bytes=excluded.max_bytes,retention_days=excluded.retention_days,legal_hold=excluded.legal_hold,changed_by=excluded.changed_by,changed_at=clock_timestamp() returning * into v;
  insert into public.sec_access_audit(organization_id,site_id,actor_id,operation,object_id) values(p_org,p_site,auth.uid(),'evidence_policy_change',p_site);
 else
  select * into v from sec_private.evidence_site_policy where organization_id=p_org and site_id=p_site;
 end if;
 if v.retention_days is not null and not v.legal_hold then
  cutoff:=now()-make_interval(days=>v.retention_days);
  -- Preview excludes every file with a historical case, share or support reference, not just active grants.
  select count(*),coalesce(sum(f.size_bytes),0) into old_n,old_bytes from public.sec_evidence_files f
  where f.organization_id=p_org and f.site_id=p_site and f.created_at<cutoff
  and not exists(select 1 from public.sec_incident_notes n where n.evidence_id=f.id)
  and not exists(select 1 from sec_private.evidence_shares s where s.evidence_id=f.id)
  and not exists(select 1 from sec_private.support_attachments a where a.evidence_id=f.id);
 end if;
 return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'configured',v.max_bytes is not null,'technical_max_bytes',v.max_bytes,'total_bytes',used,'total_files',n,'retention_days',v.retention_days,'legal_hold',coalesce(v.legal_hold,true),'unreferenced_old_files',old_n,'unreferenced_old_bytes',old_bytes,'preview_only',true,'commercial_quota',false);
end $f$;
revoke all on function sec_private.evidence_site_policy_rpc(uuid,uuid,bigint,integer,boolean) from public,anon,authenticated;
grant execute on function sec_private.evidence_site_policy_rpc(uuid,uuid,bigint,integer,boolean) to authenticated;
create function public.sec_evidence_site_policy(p_org uuid,p_site uuid,p_max_bytes bigint default null,p_retention_days integer default null,p_hold boolean default null) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.evidence_site_policy_rpc(p_org,p_site,p_max_bytes,p_retention_days,p_hold)$r$;
revoke all on function public.sec_evidence_site_policy(uuid,uuid,bigint,integer,boolean) from public,anon;
grant execute on function public.sec_evidence_site_policy(uuid,uuid,bigint,integer,boolean) to authenticated;


-- SOURCE docs/naxa-security/contracts/visitor-lifecycle-candidate.sql


create function sec_private.visitor_lifecycle(p_org uuid,p_site uuid,p_op text,p_register uuid default null,p_event uuid default null,p_reason text default null,p_after uuid default null) returns jsonb language plpgsql security definer set search_path=pg_catalog as $f$
declare r text;reg public.sec_service_register%rowtype;prior public.sec_service_action_log%rowtype;why text;h text;v jsonb;next_id uuid;n int;revoked int:=0;
begin
 r:=sec_private.field_role(p_org,p_site);
 if coalesce(r,'') not in ('owner','manager','operator') then raise exception 'denied' using errcode='42501';end if;
 if p_op='list' and p_register is null and p_event is null and p_reason is null then
  with batch as(select s.id,s.reference,s.recorded_at,s.recorded_at+make_interval(mins=>(s.details->>'duration_minutes')::integer) as expires_at,s.cancelled_at,
   (select l.direction from public.sec_passage_logs l where l.organization_id=p_org and l.site_id=p_site and l.register_id=s.id order by l.sequence desc limit 1) as last_direction
   from public.sec_service_register s where s.organization_id=p_org and s.site_id=p_site and s.kind='visitor' and (r in ('owner','manager') or s.reporter_id=auth.uid()) and (p_after is null or s.id>p_after) order by s.id limit 101),
  page as(select b.*,case when b.last_direction='entry' then 'inside' when b.cancelled_at is not null then 'cancelled' when b.last_direction='exit' then 'exited' when b.expires_at<=now() then 'expired' else 'expected' end as state from batch b order by b.id limit 100)
  select coalesce((select jsonb_agg(to_jsonb(x) order by x.id) from page x),'[]'::jsonb),(select count(*) from batch),(select id from page order by id desc limit 1) into v,n,next_id;
  return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_op,'rows',v,'next',case when n>100 then next_id end,'can_cancel',r in ('owner','manager'),'physical_access',false);
 elsif p_op='history' and p_register is not null and p_event is null and p_reason is null and p_after is null then
  if not exists(select 1 from public.sec_service_register where id=p_register and organization_id=p_org and site_id=p_site and kind='visitor' and (r in ('owner','manager') or reporter_id=auth.uid())) then raise exception 'register denied' using errcode='42501';end if;
  select coalesce(jsonb_agg(to_jsonb(x) order by x.sequence desc),'[]'::jsonb) into v from (select id,actor_id,direction,sequence,created_at from public.sec_passage_logs where register_id=p_register and organization_id=p_org and site_id=p_site order by sequence desc limit 100)x;
  return jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_op,'register_id',p_register,'rows',v,'physical_access',false);
 elsif p_op='cancel' and p_register is not null and p_event is not null and p_after is null then
  if r not in ('owner','manager') then raise exception 'manager required' using errcode='42501';end if;
  why:=trim(coalesce(p_reason,''));if length(why) not between 1 and 500 or why ~ '[[:cntrl:]]' then raise exception 'reason required' using errcode='22023';end if;
  h:=encode(sha256(convert_to(why,'UTF8')),'hex');
  perform pg_advisory_xact_lock(hashtextextended(p_event::text,11));
  select * into prior from public.sec_service_action_log where id=p_event;
  if found then
   if prior.organization_id<>p_org or prior.site_id<>p_site or prior.actor_id<>auth.uid() or prior.operation<>'visitor_cancel' or prior.target_id<>p_register or prior.detail_hash<>h then raise exception 'event conflict' using errcode='23505';end if;
   return prior.receipt;
  end if;
  select * into reg from public.sec_service_register where id=p_register and organization_id=p_org and site_id=p_site and kind='visitor' for update;
  if not found then raise exception 'register denied' using errcode='42501';end if;
  if reg.cancelled_at is not null then raise exception 'already cancelled' using errcode='23505';end if;
  update public.sec_service_register set cancelled_at=clock_timestamp(),cancelled_by=auth.uid() where id=reg.id returning * into reg;
  update public.sec_visit_passes set revoked_at=clock_timestamp() where organization_id=p_org and site_id=p_site and register_id=reg.id and used_at is null and revoked_at is null;
  get diagnostics revoked=row_count;
  v:=jsonb_build_object('organization_id',p_org,'site_id',p_site,'actor_id',auth.uid(),'operation',p_op,'event_id',p_event,'register_id',reg.id,'state','cancelled','revoked_passes',revoked,'cancelled_at',reg.cancelled_at,'physical_access',false);
  insert into public.sec_service_action_log(id,organization_id,site_id,actor_id,operation,target_id,detail_hash,receipt) values(p_event,p_org,p_site,auth.uid(),'visitor_cancel',reg.id,h,v);
  return v;
 else raise exception 'invalid operation' using errcode='22023';end if;
end $f$;
revoke all on function sec_private.visitor_lifecycle(uuid,uuid,text,uuid,uuid,text,uuid) from public,anon,authenticated;
grant execute on function sec_private.visitor_lifecycle(uuid,uuid,text,uuid,uuid,text,uuid) to authenticated;
create function public.sec_visitor_lifecycle(p_org uuid,p_site uuid,p_op text,p_register uuid default null,p_event uuid default null,p_reason text default null,p_after uuid default null) returns jsonb language sql security invoker set search_path=pg_catalog as $r$select sec_private.visitor_lifecycle(p_org,p_site,p_op,p_register,p_event,p_reason,p_after)$r$;
revoke all on function public.sec_visitor_lifecycle(uuid,uuid,text,uuid,uuid,text,uuid) from public,anon;
grant execute on function public.sec_visitor_lifecycle(uuid,uuid,text,uuid,uuid,text,uuid) to authenticated;


DO $release_gate$
BEGIN
 IF (SELECT count(DISTINCT c.relname) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='public' AND c.relname IN ('sec_organizations','sec_sites','sec_devices','sec_incidents','sec_work_orders','sec_attendance_drafts','sec_module_requests','sec_preferences','sec_service_register','sec_inbox','sec_support_messages','sec_payment_receipts','sec_device_observations','sec_media_grants','sec_payment_reconciliation','sec_patrols','sec_patrol_checks','sec_passage_logs','sec_internal_safety','sec_field_events','sec_observation_alerts','sec_site_admin_log','sec_subscriptions','sec_evidence_files','sec_preference_snapshots','sec_service_action_log','sec_fire_events','sec_fire_acknowledgments','sec_geofences','sec_geofence_assessments','sec_diagnostic_requests','sec_signal_correlations','sec_support_cases','sec_support_events','sec_incident_notes','sec_shifts','sec_maintenance_details','sec_erp_events','sec_visit_passes','sec_audit_timeline','sec_activity_notifications','sec_business_catalog','sec_alarm_events') AND c.relkind IN ('r','p','v','m')) <> 43 THEN RAISE EXCEPTION 'Missing SECURITY relations'; END IF;
 IF (SELECT count(DISTINCT p.proname) FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace WHERE n.nspname='public' AND p.proname IN ('sec_module_review_queue','sec_review_module_request','sec_read_inbox','sec_field_action','sec_site_members','sec_integration_list','sec_service_action','sec_evidence_download','sec_ack_fire','sec_create_geofence','sec_request_diagnostic','sec_authorize_diagnostic','sec_support_action','sec_case_action','sec_site_report','sec_org_report','sec_erp_action','sec_visit_pass','sec_read_activity','sec_set_activity_channel','sec_audit_page','sec_audit_export','sec_audit_retention','sec_catalog_action','sec_activity_channels','sec_environment_policy','sec_control_snapshot','sec_media_manage','sec_media_open','sec_alarm_action','sec_evidence_share','sec_evidence_share_download','sec_billing_status','sec_tracker_manage','sec_tracker_history','sec_presence_report','sec_device_provision','sec_device_inventory','sec_support_attachment','sec_support_roster','sec_evidence_inventory','sec_presence_qr','sec_presence_exception','sec_evidence_site_policy','sec_visitor_lifecycle')) <> 45 THEN RAISE EXCEPTION 'Missing SECURITY RPCs'; END IF;
 IF EXISTS(SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='public' AND left(c.relname,4)='sec_' AND c.relkind IN ('r','p','v','m') AND (has_table_privilege('anon',c.oid,'SELECT') OR has_any_column_privilege('anon',c.oid,'SELECT') OR (c.relkind IN ('r','p') AND NOT c.relrowsecurity) OR (c.relkind='v' AND has_any_column_privilege('authenticated',c.oid,'SELECT') AND NOT coalesce(c.reloptions @> array['security_invoker=true'],false)) OR (c.relkind='m' AND has_any_column_privilege('authenticated',c.oid,'SELECT')))) THEN RAISE EXCEPTION 'SECURITY RLS or anonymous read violation'; END IF;
 IF EXISTS(SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace WHERE n.nspname='public' AND left(p.proname,4)='sec_' AND has_function_privilege('anon',p.oid,'EXECUTE')) THEN RAISE EXCEPTION 'Anonymous SECURITY RPC exposure'; END IF;
 IF has_column_privilege('authenticated','public.sec_media_grants','playback_url','SELECT') THEN RAISE EXCEPTION 'Direct media URL exposure'; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace JOIN pg_roles r ON r.oid=p.proowner WHERE n.nspname='sec_private' AND p.proname='audit_export' AND r.rolname='sec_audit_exporter' AND NOT r.rolbypassrls AND NOT r.rolcanlogin AND NOT r.rolsuper) THEN RAISE EXCEPTION 'Audit exporter ownership mismatch'; END IF;
 IF pg_has_role('postgres','sec_audit_exporter','SET') OR pg_has_role('postgres','sec_audit_exporter','USAGE') OR has_schema_privilege('sec_audit_exporter','sec_private','CREATE') THEN RAISE EXCEPTION 'Unexpected temporary role privilege remains'; END IF;
END $release_gate$;

COMMIT;
