do $zipple_preflight$
begin
 if to_regclass('public.zp_sessions') is null or to_regclass('public.zp_members') is null
  or to_regclass('public.zp_orders') is not null or to_regnamespace('zipple_backup_private') is not null
 then raise exception 'ZIPPLE_INCOMPATIBLE_TARGET_SCHEMA'; end if;
end $zipple_preflight$;

-- Source docs/apps/zipple/n2-n5/schema.sql
-- Candidate ZIPPLE only. Requires N1 schema. No deployment implied.

create table public.zp_plan_catalog(plan text not null check(plan in ('ACCESS','PREMIUM')),cadence text not null check(cadence in ('monthly','annual')),amount_xaf int not null check(amount_xaf>0),months int not null check(months in (1,12)),primary key(plan,cadence));
insert into public.zp_plan_catalog values ('ACCESS','monthly',5000,1),('ACCESS','annual',50000,12),('PREMIUM','monthly',18000,1),('PREMIUM','annual',180000,12);
create table public.zp_subscription_periods(id uuid primary key default gen_random_uuid(),org_id uuid not null references public.zp_organizations(id),plan text not null,cadence text not null,starts_at timestamptz not null,ends_at timestamptz not null,source_ref text not null unique,check(ends_at>starts_at),foreign key(plan,cadence) references public.zp_plan_catalog(plan,cadence));
create table public.zp_subscription_intents(id uuid primary key default gen_random_uuid(),org_id uuid not null references public.zp_organizations(id),member_id uuid not null,request_id uuid not null,plan text not null,cadence text not null,amount_xaf int not null check(amount_xaf>0),provider text not null check(provider in ('mtn_momo','orange_money')),status text not null default 'pending' check(status in ('pending','confirmed')),provider_reference text,period_id uuid references public.zp_subscription_periods(id),created_at timestamptz not null default now(),unique(member_id,request_id),unique(provider,provider_reference),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(plan,cadence) references public.zp_plan_catalog(plan,cadence));
create table public.zp_referral_links(referred_org uuid primary key references public.zp_organizations(id),referrer_org uuid not null references public.zp_organizations(id),qualified_intent uuid unique references public.zp_subscription_intents(id),check(referred_org<>referrer_org));
-- LOYABLE: opaque professional referral code.
create table public.zp_professional_referral_codes(org_id uuid primary key references public.zp_organizations(id),code text not null unique check(code~'^ZPR-[A-F0-9]{32}$'),issued_by uuid not null,created_at timestamptz not null default now(),foreign key(issued_by,org_id) references public.zp_members(id,org_id));
create table public.zp_referral_rewards(org_id uuid not null references public.zp_organizations(id),wave int not null check(wave>0),period_id uuid not null unique references public.zp_subscription_periods(id),primary key(org_id,wave));
create table public.zp_site_modes(site_id uuid primary key,org_id uuid not null,space text not null check(space in ('restaurant','snack_bar')),bar_enabled boolean not null default false,delivery_enabled boolean not null default false,check(space='restaurant' or (not bar_enabled and not delivery_enabled)),unique(site_id,org_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id));
create table public.zp_menu_items(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,name text not null check(length(trim(name)) between 1 and 160),post text not null check(post in ('kitchen','bar','snack')),category text not null default 'Carte' check(length(trim(category)) between 1 and 80),subcategory text not null default '' check(length(subcategory)<=80),description text not null default '' check(length(description)<=500),variant text not null default '' check(length(variant)<=80),kind text not null default 'standard' check(kind in ('standard','variant','supplement','formula')),prep_minutes int not null default 15 check(prep_minutes between 1 and 240),low_threshold int not null default 1 check(low_threshold>=0),available_from time,available_until time,price_xaf int not null check(price_xaf>0),available_qty int not null check(available_qty>=0),active boolean not null default true,unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id));
create table public.zp_tables(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,label text not null check(length(trim(label)) between 1 and 80),qr_hash text not null unique check(qr_hash~'^[0-9a-f]{64}$'),unique(id,org_id,site_id),unique(site_id,label),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id));
create table public.zp_table_sessions(id uuid primary key default gen_random_uuid(),table_id uuid not null,org_id uuid not null,site_id uuid not null,opened_at timestamptz not null default now(),closed_at timestamptz,unique(id,org_id,site_id),foreign key(table_id,org_id,site_id) references public.zp_tables(id,org_id,site_id));
create unique index zp_one_open_table on public.zp_table_sessions(table_id) where closed_at is null;
create table public.zp_guest_sessions(id uuid primary key default gen_random_uuid(),table_session_id uuid not null,org_id uuid not null,site_id uuid not null,token_hash text not null unique check(token_hash~'^[0-9a-f]{64}$'),expires_at timestamptz not null,unique(id,org_id,site_id),foreign key(table_session_id,org_id,site_id) references public.zp_table_sessions(id,org_id,site_id));
create table public.zp_orders(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid,guest_id uuid,table_session_id uuid,request_id uuid not null,request_body jsonb not null,channel text not null check(channel in ('table','counter','takeaway','delivery')),status text not null default 'received' check(status in ('received','preparing','ready','served','cancelled')),total_xaf bigint not null default 0 check(total_xaf>=0),created_at timestamptz not null default now(),check((member_id is null)<>(guest_id is null)),unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(guest_id,org_id,site_id) references public.zp_guest_sessions(id,org_id,site_id),foreign key(table_session_id,org_id,site_id) references public.zp_table_sessions(id,org_id,site_id));
create unique index zp_order_staff_idem on public.zp_orders(member_id,request_id) where member_id is not null;
create unique index zp_order_guest_idem on public.zp_orders(guest_id,request_id) where guest_id is not null;
create table public.zp_order_lines(order_id uuid not null,org_id uuid not null,site_id uuid not null,item_id uuid not null,qty int not null check(qty>0),unit_xaf int not null check(unit_xaf>0),post text not null,primary key(order_id,item_id),foreign key(order_id,org_id,site_id) references public.zp_orders(id,org_id,site_id),foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id));
-- NAXA Services pattern: server authority, member/site scope, no direct browser writes.
create function public.zp_actor(p_access text,p_site uuid) returns public.zp_members language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members; begin
 select x.* into m from public.zp_sessions a join public.zp_members x on x.id=a.member_id join public.zp_organizations o on o.id=x.org_id join public.zp_site_scopes sc on sc.member_id=x.id and sc.org_id=x.org_id join public.zp_sites s on s.id=sc.site_id and s.org_id=sc.org_id
 where a.access_hash=p_access and not a.revoked and a.access_until>now() and x.active and not x.reset_pending and o.active and s.active and s.id=p_site;
 if m.id is null then raise exception 'DENIED'; end if;return m;end $$;
create function public.zp_paid_plan(p_org uuid) returns text language sql stable security invoker set search_path=pg_catalog,public as $$
 select plan from public.zp_subscription_periods where org_id=p_org and starts_at<=now() and ends_at>now() order by starts_at desc limit 1
$$;
-- Paid plan and operational entitlement are distinct. Never silently choose one of several owners.
create function public.zp_operational_plan(p_org uuid) returns text language sql stable security invoker set search_path=pg_catalog,public as $$
 select case when p='ACCESS' and (select count(*) from public.zp_members where org_id=p_org and active and role_code='promoteur')<>1 then null else p end from (select public.zp_paid_plan(p_org) p)x
$$;
create function public.zp_business_actor(p_access text,p_site uuid) returns public.zp_members language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;p text;begin m:=public.zp_actor(p_access,p_site);p:=public.zp_operational_plan(m.org_id);if p is null or (p='ACCESS' and m.role_code<>'promoteur') then raise exception 'SUBSCRIPTION_OR_ROLE_REQUIRED';end if;return m;end $$;
create function public.zp_quote_intent(p_access text,p_site uuid,p_plan text,p_cadence text,p_provider text,p_request uuid) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members; c public.zp_plan_catalog; i public.zp_subscription_intents;begin
 m:=public.zp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 select * into c from public.zp_plan_catalog where plan=p_plan and cadence=p_cadence;if c.amount_xaf is null then raise exception 'OFFER_DENIED';end if;
 insert into public.zp_subscription_intents(org_id,member_id,request_id,plan,cadence,amount_xaf,provider) values(m.org_id,m.id,p_request,p_plan,p_cadence,c.amount_xaf,p_provider) on conflict(member_id,request_id) do nothing;
 select * into i from public.zp_subscription_intents where member_id=m.id and request_id=p_request;
 if (i.plan,i.cadence,i.provider) is distinct from (p_plan,p_cadence,p_provider) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 return jsonb_build_object('id',i.id,'plan',i.plan,'cadence',i.cadence,'amount_xaf',i.amount_xaf,'status',i.status,'currency','XAF');end $$;
-- Internal service only: caller MUST have independently authenticated operator confirmation.
-- Never expose this RPC or a caller-supplied verified flag through a client endpoint.
create function public.zp_confirm_subscription(p_intent uuid,p_provider text,p_reference text,p_amount int,p_currency text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare i public.zp_subscription_intents;c public.zp_plan_catalog;st timestamptz;pid uuid;first_paid boolean;begin
 select * into i from public.zp_subscription_intents where id=p_intent for update;
 if i.id is null or i.provider is distinct from p_provider or i.amount_xaf is distinct from p_amount or p_currency is distinct from 'XAF' or length(trim(coalesce(p_reference,'')))<4 then raise exception 'PAYMENT_MISMATCH';end if;
 p_reference:=trim(p_reference);
 if i.status='confirmed' then if i.provider_reference<>p_reference then raise exception 'PAYMENT_MISMATCH';end if;return i.period_id;end if;
 perform 1 from public.zp_organizations where id=i.org_id and active for update;if not found then raise exception 'DENIED';end if;
 select not exists(select 1 from public.zp_subscription_intents where org_id=i.org_id and status='confirmed') into first_paid;
 select * into c from public.zp_plan_catalog where plan=i.plan and cadence=i.cadence;
 select greatest(now(),coalesce(max(ends_at),now())) into st from public.zp_subscription_periods where org_id=i.org_id;
 insert into public.zp_subscription_periods(org_id,plan,cadence,starts_at,ends_at,source_ref) values(i.org_id,i.plan,i.cadence,st,((st at time zone 'Africa/Douala')+make_interval(months=>c.months)) at time zone 'Africa/Douala','payment:'||i.id) returning id into pid;
 update public.zp_subscription_intents set status='confirmed',provider_reference=p_reference,period_id=pid where id=i.id;
 if first_paid then update public.zp_referral_links set qualified_intent=i.id where referred_org=i.org_id and qualified_intent is null;end if;
 return pid;end $$;
create function public.zp_claim_referral(p_access text,p_site uuid) returns int language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members; n int;w int;granted int:=0;last_period public.zp_subscription_periods;pid uuid;st timestamptz;begin
 m:=public.zp_actor(p_access,p_site);if m.role_code<>'promoteur' or public.zp_paid_plan(m.org_id) is null then raise exception 'DENIED';end if;
 perform 1 from public.zp_organizations where id=m.org_id for update;
 select count(*)/5 into n from public.zp_referral_links where referrer_org=m.org_id and qualified_intent is not null;
 for w in 1..n loop
 if exists(select 1 from public.zp_referral_rewards where org_id=m.org_id and wave=w) then continue;end if;
 select * into last_period from public.zp_subscription_periods where org_id=m.org_id order by ends_at desc limit 1;
 st:=last_period.ends_at;
 insert into public.zp_subscription_periods(org_id,plan,cadence,starts_at,ends_at,source_ref) values(m.org_id,last_period.plan,last_period.cadence,st,((st at time zone 'Africa/Douala')+interval '1 month') at time zone 'Africa/Douala','referral:'||m.org_id||':'||w) returning id into pid;
 insert into public.zp_referral_rewards values(m.org_id,w,pid);granted:=granted+1;
 end loop;return granted;end $$;
create function public.zp_site_mode(p_access text,p_site uuid,p_space text,p_bar boolean,p_delivery boolean) returns void language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 -- No mode switch with existing catalog; migrations of operational data need a separate workflow.
 insert into public.zp_site_modes values(p_site,m.org_id,p_space,p_bar,p_delivery) on conflict(site_id) do nothing;
 if not exists(select 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id and space=p_space and bar_enabled=p_bar and delivery_enabled=p_delivery) then raise exception 'MODE_CHANGE_REQUIRES_MIGRATION';end if;end $$;
create function public.zp_add_menu_item(p_access text,p_site uuid,p_name text,p_post text,p_price int,p_qty int) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;s public.zp_site_modes;i uuid;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 select * into s from public.zp_site_modes where site_id=p_site and org_id=m.org_id;
 if s.site_id is null or not ((s.space='restaurant' and (p_post='kitchen' or (p_post='bar' and s.bar_enabled))) or (s.space='snack_bar' and p_post='snack')) then raise exception 'POST_DENIED';end if;
 insert into public.zp_menu_items(org_id,site_id,name,post,price_xaf,available_qty) values(m.org_id,p_site,trim(p_name),p_post,p_price,p_qty) returning id into i;return i;end $$;
create function public.zp_open_guest(p_qr_hash text,p_guest_hash text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare s public.zp_table_sessions;g uuid;begin
 select x.* into s from public.zp_table_sessions x join public.zp_tables t on t.id=x.table_id join public.zp_sites site on site.id=x.site_id join public.zp_organizations o on o.id=x.org_id where t.qr_hash=p_qr_hash and x.closed_at is null and site.active and o.active for update of x;
 if s.id is null or public.zp_operational_plan(s.org_id) is null then raise exception 'DENIED';end if;
 insert into public.zp_guest_sessions(table_session_id,org_id,site_id,token_hash,expires_at) values(s.id,s.org_id,s.site_id,p_guest_hash,now()+interval '4 hours') returning id into g;return g;end $$;
create function public.zp_item_in_window(p_from time,p_until time,p_at timestamptz) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $$
 select case when p_from is null and p_until is null then true when p_from is null or p_until is null then false when p_from<p_until then (p_at at time zone 'Africa/Douala')::time>=p_from and (p_at at time zone 'Africa/Douala')::time<p_until when p_from>p_until then (p_at at time zone 'Africa/Douala')::time>=p_from or (p_at at time zone 'Africa/Douala')::time<p_until else false end
$$;
create function public.zp_create_order(p_access text,p_guest_hash text,p_site uuid,p_channel text,p_table_session uuid,p_request uuid,p_lines jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;g public.zp_guest_sessions;s public.zp_site_modes;org uuid;oid uuid;old public.zp_orders;line record;item public.zp_menu_items;total bigint:=0;body jsonb;begin
 if (p_access is null)=(p_guest_hash is null) then raise exception 'DENIED';end if;
 if p_guest_hash is not null then
 select x.* into g from public.zp_guest_sessions x join public.zp_table_sessions ts on ts.id=x.table_session_id join public.zp_sites si on si.id=x.site_id join public.zp_organizations o on o.id=x.org_id where x.token_hash=p_guest_hash and x.expires_at>now() and ts.closed_at is null and si.active and o.active for update of ts;
 if g.id is null or g.site_id<>p_site or p_channel<>'table' or p_table_session is distinct from g.table_session_id then raise exception 'DENIED';end if;org:=g.org_id;
 else m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;org:=m.org_id;end if;
 if public.zp_operational_plan(org) is null then raise exception 'SUBSCRIPTION_REQUIRED';end if;
 select * into s from public.zp_site_modes where site_id=p_site and org_id=org;
 if s.site_id is null or p_channel is null or p_channel not in ('table','counter','takeaway','delivery') or p_channel='delivery' then raise exception 'CHANNEL_DENIED';end if;
 if p_channel='table' then perform 1 from public.zp_table_sessions where id=p_table_session and org_id=org and site_id=p_site and closed_at is null for update;if not found then raise exception 'TABLE_CLOSED';end if;elsif p_table_session is not null then raise exception 'INVALID_TABLE';end if;
 if jsonb_typeof(p_lines) is distinct from 'array' or jsonb_array_length(p_lines) not between 1 and 50 then raise exception 'INVALID_LINES';end if;
 if exists(select 1 from jsonb_to_recordset(p_lines) as x(item_id uuid,qty int) where x.item_id is null or x.qty is null or x.qty not between 1 and 1000) then raise exception 'INVALID_QUANTITY';end if;
 -- Serializes duplicate submissions before stock changes, even for different requests.
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 body:=jsonb_build_object('site',p_site,'channel',p_channel,'table_session',p_table_session,'lines',p_lines);
 select * into old from public.zp_orders where request_id=p_request and ((m.id is not null and member_id=m.id) or (g.id is not null and guest_id=g.id));
 if old.id is not null then if old.request_body<>body then raise exception 'IDEMPOTENCY_CONFLICT';end if;return jsonb_build_object('id',old.id,'total_xaf',old.total_xaf,'status',old.status);end if;
 insert into public.zp_orders(org_id,site_id,member_id,guest_id,table_session_id,request_id,request_body,channel) values(org,p_site,m.id,g.id,p_table_session,p_request,body,p_channel) returning id into oid;
 for line in select x.item_id,sum(x.qty)::bigint qty from jsonb_to_recordset(p_lines) as x(item_id uuid,qty int) group by x.item_id order by x.item_id loop
 if line.item_id is null or line.qty is null or line.qty not between 1 and 1000 then raise exception 'INVALID_QUANTITY';end if;
 update public.zp_menu_items set available_qty=available_qty-line.qty::int where id=line.item_id and org_id=org and site_id=p_site and active and public.zp_item_in_window(available_from,available_until,now()) and available_qty>=line.qty returning * into item;
 if not found then raise exception 'ITEM_UNAVAILABLE';end if;
 insert into public.zp_order_lines values(oid,org,p_site,item.id,line.qty::int,item.price_xaf,item.post);
 total:=total+line.qty*item.price_xaf;
 end loop;
 update public.zp_orders set total_xaf=total where id=oid;
 return jsonb_build_object('id',oid,'total_xaf',total,'status','received');end $$;
-- Guest can read only own order and no operational data.
create function public.zp_guest_order(p_guest_hash text,p_order uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select jsonb_build_object('id',o.id,'status',o.status,'total_xaf',o.total_xaf,'created_at',o.created_at) from public.zp_orders o join public.zp_guest_sessions g on g.id=o.guest_id join public.zp_table_sessions ts on ts.id=g.table_session_id join public.zp_sites si on si.id=o.site_id join public.zp_organizations org on org.id=o.org_id where o.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and ts.closed_at is null and si.active and org.active
$$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_plan_catalog','zp_subscription_periods','zp_subscription_intents','zp_referral_links','zp_professional_referral_codes','zp_referral_rewards','zp_site_modes','zp_menu_items','zp_tables','zp_table_sessions','zp_guest_sessions','zp_orders','zp_order_lines'] loop
 execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);
 end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_actor','zp_paid_plan','zp_operational_plan','zp_business_actor','zp_item_in_window','zp_quote_intent','zp_confirm_subscription','zp_claim_referral','zp_site_mode','zp_add_menu_item','zp_open_guest','zp_create_order','zp_guest_order') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/operations.sql
-- Candidate operational extension. Uses N1 session scopes + paid business access.

alter table public.zp_orders add column promised_at timestamptz,add column served_at timestamptz,add column initial_promised_at timestamptz,add column service_number bigint generated always as identity;
alter table public.zp_order_lines add column state text not null default 'received' check(state in ('received','preparing','ready','served'));
create table public.zp_order_events(id uuid primary key default gen_random_uuid(),order_id uuid not null,org_id uuid not null,site_id uuid not null,member_id uuid not null,event_type text not null,payload jsonb not null default '{}',at timestamptz not null default now(),foreign key(order_id,org_id,site_id) references public.zp_orders(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_feedback(order_id uuid primary key,guest_id uuid not null,org_id uuid not null,site_id uuid not null,rating int not null check(rating between 1 and 5),comment text not null check(length(comment)<=1000),created_at timestamptz not null default now(),foreign key(order_id,org_id,site_id) references public.zp_orders(id,org_id,site_id),foreign key(guest_id,org_id,site_id) references public.zp_guest_sessions(id,org_id,site_id));
create table public.zp_cash_sessions(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,opened_by uuid not null,opening_xaf bigint not null check(opening_xaf>=0),opened_at timestamptz not null default now(),closed_at timestamptz,counted_xaf bigint,expected_xaf bigint,closed_by uuid,check(counted_xaf is null or counted_xaf>=0),unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(opened_by,org_id) references public.zp_members(id,org_id),foreign key(closed_by,org_id) references public.zp_members(id,org_id));
create unique index zp_one_open_cash on public.zp_cash_sessions(site_id) where closed_at is null;
create table public.zp_cash_receipts(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,cash_id uuid not null,order_id uuid not null,member_id uuid not null,request_id uuid not null,method text not null check(method in ('cash','mtn_momo','orange_money','bank','card')),amount_xaf bigint not null check(amount_xaf>0),reference text,created_at timestamptz not null default now(),unique(order_id),unique(member_id,request_id),foreign key(cash_id,org_id,site_id) references public.zp_cash_sessions(id,org_id,site_id),foreign key(order_id,org_id,site_id) references public.zp_orders(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create unique index zp_cash_reference_unique on public.zp_cash_receipts(org_id,method,reference) where reference is not null and method<>'cash';
create function public.zp_manage_table(p_access text,p_site uuid,p_label text,p_qr_hash text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;t uuid;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;insert into public.zp_tables(org_id,site_id,label,qr_hash) values(m.org_id,p_site,trim(p_label),p_qr_hash) returning id into t;return t;end $$;
create function public.zp_open_table(p_access text,p_site uuid,p_table uuid) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;s uuid;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 perform 1 from public.zp_tables where id=p_table and org_id=m.org_id and site_id=p_site for update;if not found then raise exception 'DENIED';end if;
 select id into s from public.zp_table_sessions where table_id=p_table and closed_at is null;if s is not null then return s;end if;
 insert into public.zp_table_sessions(table_id,org_id,site_id) values(p_table,m.org_id,p_site) returning id into s;return s;end $$;
create function public.zp_close_table(p_access text,p_site uuid,p_table_session uuid) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 perform 1 from public.zp_table_sessions where id=p_table_session and org_id=m.org_id and site_id=p_site and closed_at is null for update;if not found then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_orders o where o.table_session_id=p_table_session and o.status<>'cancelled' and (o.status<>'served' or not exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id))) then raise exception 'TABLE_HAS_OPEN_ORDERS';end if;
 update public.zp_table_sessions set closed_at=now() where id=p_table_session;return true;end $$;
create function public.zp_guest_menu(p_guest_hash text) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select jsonb_build_object('site_id',g.site_id,'table_session_id',g.table_session_id,'site_name',s.name,'table_label',(select label from public.zp_tables where id=t.table_id),'menu',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'price_xaf',i.price_xaf,'available',i.available_qty>0 and public.zp_item_in_window(i.available_from,i.available_until,now()),'low',i.available_qty>0 and i.available_qty<=i.low_threshold,'category',i.category,'subcategory',i.subcategory,'description',i.description,'variant',i.variant,'kind',i.kind,'prep_minutes',i.prep_minutes,'post',i.post) order by i.name) from public.zp_menu_items i where i.site_id=g.site_id and i.org_id=g.org_id and i.active),'[]'::jsonb))
 from public.zp_guest_sessions g join public.zp_table_sessions t on t.id=g.table_session_id join public.zp_sites s on s.id=g.site_id join public.zp_organizations o on o.id=g.org_id where g.token_hash=p_guest_hash and g.expires_at>now() and t.closed_at is null and s.active and o.active and public.zp_operational_plan(g.org_id) is not null
$$;
create function public.zp_set_service_delay(p_access text,p_site uuid,p_order uuid,p_minutes int) returns timestamptz language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;d timestamptz;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') or p_minutes is null or p_minutes not between 1 and 240 then raise exception 'DENIED';end if;
 update public.zp_orders set promised_at=clock_timestamp()+make_interval(mins=>p_minutes),initial_promised_at=coalesce(initial_promised_at,clock_timestamp()+make_interval(mins=>p_minutes)) where id=p_order and org_id=m.org_id and site_id=p_site and status in ('received','preparing','ready') returning promised_at into d;
 if d is null then raise exception 'DENIED';end if;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(p_order,m.org_id,p_site,m.id,'delay',jsonb_build_object('minutes',p_minutes,'promised_at',d));return d;end $$;
create function public.zp_advance_line(p_access text,p_site uuid,p_order uuid,p_item uuid,p_next text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;current_state text;overall text;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;if o.id is null or o.status='cancelled' then raise exception 'DENIED';end if;
 select state into current_state from public.zp_order_lines where order_id=p_order and item_id=p_item;if current_state is null then raise exception 'DENIED';end if;
 if current_state=p_next then return o.status;end if;
 if not ((current_state='received' and p_next='preparing') or (current_state='preparing' and p_next='ready') or (current_state='ready' and p_next='served')) then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_order_lines set state=p_next where order_id=p_order and item_id=p_item;
 select case when bool_and(state='served') then 'served' when bool_and(state in ('ready','served')) then 'ready' when bool_and(state='received') then 'received' else 'preparing' end into overall from public.zp_order_lines where order_id=p_order;
 update public.zp_orders set status=overall,served_at=case when overall='served' then clock_timestamp() else served_at end where id=p_order;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(p_order,m.org_id,p_site,m.id,'line_state',jsonb_build_object('item_id',p_item,'state',p_next));return overall;end $$;
create function public.zp_cancel_unprepared_order(p_access text,p_site uuid,p_order uuid,p_reason text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') or length(trim(coalesce(p_reason,''))) not between 5 and 500 then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;if o.id is null then raise exception 'DENIED';end if;
 if o.status='cancelled' then return false;end if;
 if o.status<>'received' or exists(select 1 from public.zp_cash_receipts where order_id=p_order) then raise exception 'CANCELLATION_REQUIRES_REVIEW';end if;
 update public.zp_menu_items i set available_qty=i.available_qty+l.qty from public.zp_order_lines l where l.order_id=p_order and l.item_id=i.id and i.org_id=m.org_id and i.site_id=p_site;
 update public.zp_orders set status='cancelled' where id=p_order;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(p_order,m.org_id,p_site,m.id,'cancel',jsonb_build_object('reason',trim(p_reason)));return true;end $$;
create or replace function public.zp_guest_order(p_guest_hash text,p_order uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select jsonb_build_object('id',o.id,'status',o.status,'total_xaf',o.total_xaf,'created_at',o.created_at,'promised_at',o.promised_at,'served_at',o.served_at,'server_now',now()) from public.zp_orders o join public.zp_guest_sessions g on g.id=o.guest_id join public.zp_table_sessions ts on ts.id=g.table_session_id join public.zp_sites si on si.id=o.site_id join public.zp_organizations org on org.id=o.org_id where o.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and ts.closed_at is null and si.active and org.active
$$;
create function public.zp_submit_feedback(p_guest_hash text,p_order uuid,p_rating int,p_comment text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare o public.zp_orders;begin
 select x.* into o from public.zp_orders x join public.zp_guest_sessions g on g.id=x.guest_id join public.zp_table_sessions t on t.id=g.table_session_id join public.zp_sites s on s.id=x.site_id join public.zp_organizations org on org.id=x.org_id where x.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and t.closed_at is null and s.active and org.active and x.status='served' for update of x;
 if o.id is null then raise exception 'DENIED';end if;
 insert into public.zp_feedback(order_id,guest_id,org_id,site_id,rating,comment) values(o.id,o.guest_id,o.org_id,o.site_id,p_rating,coalesce(p_comment,'')) on conflict(order_id) do nothing;return found;end $$;
create function public.zp_open_cash(p_access text,p_site uuid,p_opening bigint) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c uuid;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 insert into public.zp_cash_sessions(org_id,site_id,opened_by,opening_xaf) values(m.org_id,p_site,m.id,p_opening) returning id into c;return c;end $$;
-- Records money already received outside ZIPPLE, not an operator API payment confirmation.
create function public.zp_record_sale(p_access text,p_site uuid,p_cash uuid,p_order uuid,p_request uuid,p_method text,p_amount bigint,p_ref text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;o public.zp_orders;r public.zp_cash_receipts;rid uuid;begin
 m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into c from public.zp_cash_sessions where id=p_cash and site_id=p_site and org_id=m.org_id for update;if c.id is null then raise exception 'DENIED';end if;
 select * into r from public.zp_cash_receipts where member_id=m.id and request_id=p_request;
 if r.id is not null then if (r.cash_id,r.order_id,r.method,r.amount_xaf,r.reference) is distinct from (p_cash,p_order,p_method,p_amount,p_ref) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return r.id;end if;
 if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;
 if o.id is null or o.status<>'served' or p_amount is distinct from o.total_xaf or p_amount<=0 or (p_method<>'cash' and length(trim(coalesce(p_ref,'')))<4) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 insert into public.zp_cash_receipts(org_id,site_id,cash_id,order_id,member_id,request_id,method,amount_xaf,reference) values(m.org_id,p_site,c.id,o.id,m.id,p_request,p_method,p_amount,p_ref) returning id into rid;return rid;end $$;
create function public.zp_close_cash(p_access text,p_site uuid,p_cash uuid,p_counted bigint) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;expected bigint;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') or p_counted<0 or p_counted is null then raise exception 'DENIED';end if;
 select * into c from public.zp_cash_sessions where id=p_cash and site_id=p_site and org_id=m.org_id for update;if c.id is null then raise exception 'DENIED';end if;
 if c.closed_at is not null then if c.counted_xaf<>p_counted then raise exception 'CASH_CLOSED';end if;expected:=c.expected_xaf;
 else select c.opening_xaf+coalesce(sum(amount_xaf),0) into expected from public.zp_cash_receipts where cash_id=p_cash and method='cash';
 update public.zp_cash_sessions set closed_at=clock_timestamp(),closed_by=m.id,counted_xaf=p_counted,expected_xaf=expected where id=p_cash;end if;
 return jsonb_build_object('expected_xaf',expected,'counted_xaf',p_counted,'variance_xaf',p_counted-expected);end $$;
create function public.zp_business_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;mode jsonb;items jsonb;orders jsonb;tables jsonb;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 select to_jsonb(s) into mode from public.zp_site_modes s where s.site_id=p_site and s.org_id=m.org_id;
 select coalesce(jsonb_agg(to_jsonb(i) order by i.name),'[]'::jsonb) into items from public.zp_menu_items i where i.site_id=p_site and i.org_id=m.org_id;
 select coalesce(jsonb_agg(x.data),'[]'::jsonb) into orders from (select jsonb_build_object('id',o.id,'number',o.service_number,'table_session_id',o.table_session_id,'initial_promised_at',o.initial_promised_at,'channel',o.channel,'status',o.status,'total_xaf',o.total_xaf,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id),'promised_at',o.promised_at,'served_at',o.served_at,'created_at',o.created_at,'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'post',l.post,'state',l.state)) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id)) data from public.zp_orders o where o.site_id=p_site and o.org_id=m.org_id order by o.created_at desc limit 100) x;
 select coalesce(jsonb_agg(jsonb_build_object('id',t.id,'label',t.label,'session_id',(select id from public.zp_table_sessions s where s.table_id=t.id and s.closed_at is null))),'[]'::jsonb) into tables from public.zp_tables t where t.site_id=p_site and t.org_id=m.org_id;
 return jsonb_build_object('mode',mode,'items',items,'orders',orders,'tables',tables,'cash_session',(select jsonb_build_object('id',c.id,'opening_xaf',c.opening_xaf,'opened_at',c.opened_at) from public.zp_cash_sessions c where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null),'plan',public.zp_paid_plan(m.org_id),'server_now',now());end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_order_events','zp_feedback','zp_cash_sessions','zp_cash_receipts'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_manage_table','zp_open_table','zp_close_table','zp_guest_menu','zp_set_service_delay','zp_advance_line','zp_cancel_unprepared_order','zp_guest_order','zp_submit_feedback','zp_open_cash','zp_record_sale','zp_close_cash','zp_business_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/inventory-finance.sql
-- Isolated candidate: ingredients, lots, production and expense register.
-- Quantity is integer thousandths of the declared base unit; cost is integer XAF.

create table public.zp_ingredients(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,name text not null check(length(trim(name)) between 1 and 160),sku text not null check(length(sku)<=80),unit text not null check(length(trim(unit)) between 1 and 40),reorder_milli bigint not null check(reorder_milli between 0 and 99999999999),supplier_whatsapp text not null default '' check(supplier_whatsapp='' or supplier_whatsapp~'^[0-9]{9,15}$'),unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id));
create unique index zp_ingredient_sku on public.zp_ingredients(site_id,sku) where sku<>'';
create table public.zp_ingredient_lots(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,ingredient_id uuid not null,member_id uuid not null,request_id uuid not null,lot_label text not null check(length(trim(lot_label)) between 1 and 100),supplier text not null check(length(trim(supplier)) between 1 and 160),received_milli bigint not null check(received_milli between 1 and 1000000000),remaining_milli bigint not null check(remaining_milli>=0 and remaining_milli<=received_milli),received_cost bigint not null check(received_cost>=0 and received_cost<=2147483647),remaining_cost bigint not null check(remaining_cost>=0 and remaining_cost<=received_cost),expires_on date,usable_until timestamptz,received_at timestamptz not null default now(),unique(member_id,request_id),unique(id,org_id,site_id),foreign key(ingredient_id,org_id,site_id) references public.zp_ingredients(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_recipe_components(org_id uuid not null,site_id uuid not null,item_id uuid not null,ingredient_id uuid not null,qty_milli bigint not null check(qty_milli between 1 and 1000000000),primary key(item_id,ingredient_id),foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),foreign key(ingredient_id,org_id,site_id) references public.zp_ingredients(id,org_id,site_id));
create table public.zp_production_batches(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,item_id uuid not null,member_id uuid not null,request_id uuid not null,servings int not null check(servings between 1 and 10000),cost_xaf bigint not null default 0 check(cost_xaf>=0),remaining_servings int not null default 0 check(remaining_servings between 0 and servings),remaining_cost_xaf bigint not null default 0 check(remaining_cost_xaf between 0 and cost_xaf),created_at timestamptz not null default now(),unique(member_id,request_id),unique(id,org_id,site_id),foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_production_consumption(batch_id uuid not null,lot_id uuid not null,org_id uuid not null,site_id uuid not null,qty_milli bigint not null check(qty_milli>0),cost_xaf bigint not null check(cost_xaf>=0),primary key(batch_id,lot_id),foreign key(batch_id,org_id,site_id) references public.zp_production_batches(id,org_id,site_id),foreign key(lot_id,org_id,site_id) references public.zp_ingredient_lots(id,org_id,site_id));
-- A recorded sale retains its production cost allocation. Uncosted manual items remain explicitly unknown.
alter table public.zp_cash_receipts add constraint zp_receipt_scope_unique unique(id,org_id,site_id);
create table public.zp_sale_costs(receipt_id uuid not null,org_id uuid not null,site_id uuid not null,item_id uuid not null,qty int not null check(qty>0),cost_xaf bigint check(cost_xaf>=0),primary key(receipt_id,item_id),foreign key(receipt_id,org_id,site_id) references public.zp_cash_receipts(id,org_id,site_id),foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id));
create table public.zp_sale_cost_allocations(receipt_id uuid not null,item_id uuid not null,batch_id uuid not null,org_id uuid not null,site_id uuid not null,qty int not null check(qty>0),cost_xaf bigint not null check(cost_xaf>=0),primary key(receipt_id,item_id,batch_id),foreign key(receipt_id,item_id) references public.zp_sale_costs(receipt_id,item_id),foreign key(batch_id,org_id,site_id) references public.zp_production_batches(id,org_id,site_id),foreign key(receipt_id,org_id,site_id) references public.zp_cash_receipts(id,org_id,site_id));
create table public.zp_expenses(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,request_id uuid not null,category text not null check(category in ('rent','utilities','transport','staff','maintenance','other')),label text not null check(length(trim(label)) between 1 and 160),amount_xaf bigint not null check(amount_xaf between 1 and 2147483647),method text not null check(method in ('cash','mtn_momo','orange_money','bank','card')),reference text not null check(length(trim(reference)) between 4 and 160),expense_date date not null,created_at timestamptz not null default now(),unique(member_id,request_id),unique(org_id,site_id,method,reference),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
-- Existing N1/N2 identity and entitlement boundary; no raw client access.
create function public.zp_erp_actor(p_access text,p_site uuid) returns public.zp_members language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;return m;end $$;
create function public.zp_add_ingredient(p_access text,p_site uuid,p_name text,p_sku text,p_unit text,p_reorder bigint,p_whatsapp text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 insert into public.zp_ingredients(org_id,site_id,name,sku,unit,reorder_milli,supplier_whatsapp) values(m.org_id,p_site,trim(p_name),upper(trim(p_sku)),trim(p_unit),p_reorder,p_whatsapp) returning id into i;return i;end $$;
create function public.zp_receive_lot(p_access text,p_site uuid,p_ingredient uuid,p_request uuid,p_label text,p_supplier text,p_qty bigint,p_cost bigint,p_expires date) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;l public.zp_ingredient_lots;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into l from public.zp_ingredient_lots where member_id=m.id and request_id=p_request;
 if l.id is not null then if (l.site_id,l.ingredient_id,l.lot_label,l.supplier,l.received_milli,l.received_cost,l.expires_on) is distinct from (p_site,p_ingredient,trim(p_label),trim(p_supplier),p_qty,p_cost,p_expires) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return l.id;end if;
 if p_expires is not null and p_expires<(now() at time zone 'Africa/Douala')::date then raise exception 'EXPIRED_LOT';end if;
 if not exists(select 1 from public.zp_ingredients where id=p_ingredient and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 insert into public.zp_ingredient_lots(org_id,site_id,ingredient_id,member_id,request_id,lot_label,supplier,received_milli,remaining_milli,received_cost,remaining_cost,expires_on) values(m.org_id,p_site,p_ingredient,m.id,p_request,trim(p_label),trim(p_supplier),p_qty,p_qty,p_cost,p_cost,p_expires) returning id into i;return i;end $$;
-- Recipe immutable in this initial version. Never silently replace a recipe or mix historical cost.
create table public.zp_unit_conversions(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,ingredient_id uuid not null,
 label text not null check(length(label) between 1 and 40),base_milli_per_unit bigint not null check(base_milli_per_unit between 1 and 1000000000),
 member_id uuid not null,request_id uuid not null,created_at timestamptz not null default now(),
 unique(ingredient_id,label),unique(member_id,request_id),unique(id,org_id,site_id),
 foreign key(ingredient_id,org_id,site_id) references public.zp_ingredients(id,org_id,site_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_converted_receipts(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,conversion_id uuid not null,lot_id uuid not null unique,
 member_id uuid not null,request_id uuid not null,input_milli bigint not null check(input_milli>0),base_milli bigint not null check(base_milli>0),
 unique(member_id,request_id),foreign key(conversion_id,org_id,site_id) references public.zp_unit_conversions(id,org_id,site_id),
 foreign key(lot_id,org_id,site_id) references public.zp_ingredient_lots(id,org_id,site_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_unit_conversion_add(p_access text,p_site uuid,p_ingredient uuid,p_request uuid,p_label text,p_ratio bigint) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;old public.zp_unit_conversions;i uuid;lbl text:=lower(trim(coalesce(p_label,'')));begin
 m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into old from public.zp_unit_conversions where member_id=m.id and request_id=p_request;
 if old.id is not null then
  if (old.site_id,old.ingredient_id,old.label,old.base_milli_per_unit) is distinct from (p_site,p_ingredient,lbl,p_ratio) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 if not exists(select 1 from public.zp_ingredients where id=p_ingredient and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 if p_request is null or length(lbl) not between 1 and 40 or p_ratio is null or p_ratio not between 1 and 1000000000 or exists(select 1 from public.zp_ingredients where id=p_ingredient and lower(trim(unit))=lbl) then raise exception 'INVALID_UNIT_CONVERSION';end if;
 if exists(select 1 from public.zp_unit_conversions where ingredient_id=p_ingredient and label=lbl) then raise exception 'CONVERSION_ALREADY_DEFINED';end if;
 insert into public.zp_unit_conversions(org_id,site_id,ingredient_id,label,base_milli_per_unit,member_id,request_id) values(m.org_id,p_site,p_ingredient,lbl,p_ratio,m.id,p_request) returning id into i;return i;
end $$;
create function public.zp_receive_converted_lot(p_access text,p_site uuid,p_ingredient uuid,p_conversion uuid,p_request uuid,p_label text,p_supplier text,p_qty bigint,p_cost bigint,p_expires date) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_unit_conversions;old public.zp_converted_receipts;l uuid;q bigint;product numeric;begin
 m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into c from public.zp_unit_conversions where id=p_conversion and ingredient_id=p_ingredient and org_id=m.org_id and site_id=p_site;
 if c.id is null then raise exception 'DENIED';end if;
 if p_request is null or p_qty is null or p_qty not between 1 and 1000000000 then raise exception 'INVALID_UNIT_CONVERSION';end if;
 product:=p_qty::numeric*c.base_milli_per_unit;
 if mod(product,1000)<>0 or product/1000 not between 1 and 1000000000 then raise exception 'CONVERSION_PRECISION_OR_RANGE';end if;
 q:=(product/1000)::bigint;
 select * into old from public.zp_converted_receipts where member_id=m.id and request_id=p_request;
 if old.id is not null then
  if (old.site_id,old.conversion_id,old.input_milli) is distinct from (p_site,p_conversion,p_qty) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 elsif exists(select 1 from public.zp_ingredient_lots where member_id=m.id and request_id=p_request) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 l:=public.zp_receive_lot(p_access,p_site,p_ingredient,p_request,p_label,p_supplier,q,p_cost,p_expires);
 if old.id is not null then return l;end if;
 insert into public.zp_converted_receipts(org_id,site_id,conversion_id,lot_id,member_id,request_id,input_milli,base_milli) values(m.org_id,p_site,c.id,l,m.id,p_request,p_qty,q);
 return l;
end $$;
create table public.zp_recipe_versions(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,item_id uuid not null,
 version int not null check(version>0),components jsonb not null,reason text not null check(length(trim(reason)) between 5 and 500),
 member_id uuid not null,request_id uuid,created_at timestamptz not null default now(),
 unique(item_id,version),unique(member_id,request_id),unique(id,org_id,site_id),
 foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id));
alter table public.zp_production_batches add column recipe_version_id uuid;
alter table public.zp_production_batches add foreign key(recipe_version_id,org_id,site_id) references public.zp_recipe_versions(id,org_id,site_id);
create function public.zp_define_recipe(p_access text,p_site uuid,p_item uuid,p_components jsonb) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c record;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 if not exists(select 1 from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site and available_qty=0 and active) then raise exception 'RECIPE_REQUIRES_EMPTY_ITEM';end if;
 if exists(select 1 from public.zp_recipe_components where item_id=p_item) then raise exception 'RECIPE_VERSION_REQUIRED';end if;
 if exists(select 1 from public.zp_order_lines l join public.zp_orders o on o.id=l.order_id where l.item_id=p_item and o.status<>'cancelled' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id)) then raise exception 'RECIPE_REQUIRES_NO_OPEN_ORDERS';end if;
 if jsonb_typeof(p_components) is distinct from 'array' or jsonb_array_length(p_components) not between 1 and 30 then raise exception 'INVALID_COMPONENTS';end if;
 for c in select * from jsonb_to_recordset(p_components) as x(ingredient_id uuid,qty_milli bigint) loop
 if c.ingredient_id is null or c.qty_milli is null or c.qty_milli not between 1 and 1000000000 or not exists(select 1 from public.zp_ingredients where id=c.ingredient_id and org_id=m.org_id and site_id=p_site) then raise exception 'INVALID_COMPONENTS';end if;
 insert into public.zp_recipe_components values(m.org_id,p_site,p_item,c.ingredient_id,c.qty_milli);
 end loop;
 insert into public.zp_recipe_versions(org_id,site_id,item_id,version,components,reason,member_id)
 values(m.org_id,p_site,p_item,1,p_components,'Initial recipe',m.id);
 return true;end $$;
create function public.zp_revise_recipe(p_access text,p_site uuid,p_item uuid,p_request uuid,p_expected int,p_components jsonb,p_reason text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;v public.zp_recipe_versions;cur int;c record;new_id uuid;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into v from public.zp_recipe_versions where member_id=m.id and request_id=p_request;
 if v.id is not null then
  if (v.site_id,v.item_id,v.version,v.components,v.reason) is distinct from (p_site,p_item,p_expected+1,p_components,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
  return jsonb_build_object('id',v.id,'version',v.version);
 end if;
 if not exists(select 1 from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site and active) then raise exception 'DENIED';end if;
 select max(version) into cur from public.zp_recipe_versions where item_id=p_item and org_id=m.org_id and site_id=p_site;
 if cur is null or p_expected is distinct from cur then raise exception 'STALE_RECIPE_VERSION';end if;
 if p_request is null or length(why) not between 5 and 500 or jsonb_typeof(p_components) is distinct from 'array' then raise exception 'INVALID_COMPONENTS';end if;
 if jsonb_array_length(p_components) not between 1 and 30 then raise exception 'INVALID_COMPONENTS';end if;
 if exists(select 1 from public.zp_order_lines l join public.zp_orders o on o.id=l.order_id where l.item_id=p_item and o.status<>'cancelled' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id)) then raise exception 'RECIPE_REQUIRES_NO_OPEN_ORDERS';end if;
 if exists(select 1 from public.zp_menu_items where id=p_item and available_qty<>0) or exists(select 1 from public.zp_production_batches where item_id=p_item and remaining_servings>0) then raise exception 'RECIPE_REQUIRES_EMPTY_ITEM';end if;
 if (select count(distinct x.ingredient_id) from jsonb_to_recordset(p_components) as x(ingredient_id uuid,qty_milli bigint))<>jsonb_array_length(p_components) then raise exception 'INVALID_COMPONENTS';end if;
 delete from public.zp_recipe_components where item_id=p_item and org_id=m.org_id and site_id=p_site;
 for c in select * from jsonb_to_recordset(p_components) as x(ingredient_id uuid,qty_milli bigint) loop
  if c.ingredient_id is null or c.qty_milli is null or c.qty_milli not between 1 and 1000000000 or not exists(select 1 from public.zp_ingredients where id=c.ingredient_id and org_id=m.org_id and site_id=p_site) then raise exception 'INVALID_COMPONENTS';end if;
  insert into public.zp_recipe_components values(m.org_id,p_site,p_item,c.ingredient_id,c.qty_milli);
 end loop;
 insert into public.zp_recipe_versions(org_id,site_id,item_id,version,components,reason,member_id,request_id)
 values(m.org_id,p_site,p_item,cur+1,p_components,why,m.id,p_request) returning id into new_id;
 return jsonb_build_object('id',new_id,'version',cur+1);
end $$;
create function public.zp_produce(p_access text,p_site uuid,p_item uuid,p_request uuid,p_servings int) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;b public.zp_production_batches;c record;l record;need bigint;take bigint;cost bigint;total bigint:=0;bid uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into b from public.zp_production_batches where member_id=m.id and request_id=p_request;
 if b.id is not null then if (b.site_id,b.item_id,b.servings) is distinct from (p_site,p_item,p_servings) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return jsonb_build_object('id',b.id,'servings',b.servings,'cost_xaf',b.cost_xaf);end if;
 if p_servings is null or p_servings not between 1 and 10000 or not exists(select 1 from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site and active) or not exists(select 1 from public.zp_recipe_components where item_id=p_item and org_id=m.org_id and site_id=p_site) then raise exception 'INVALID_PRODUCTION';end if;
 insert into public.zp_production_batches(org_id,site_id,item_id,member_id,request_id,servings,recipe_version_id) values(m.org_id,p_site,p_item,m.id,p_request,p_servings,(select id from public.zp_recipe_versions where item_id=p_item and org_id=m.org_id and site_id=p_site order by version desc limit 1)) returning id into bid;
 for c in select * from public.zp_recipe_components where item_id=p_item and org_id=m.org_id and site_id=p_site order by ingredient_id loop
 need:=c.qty_milli*p_servings;
 for l in select * from public.zp_ingredient_lots where ingredient_id=c.ingredient_id and org_id=m.org_id and site_id=p_site and remaining_milli>0 and (expires_on is null or expires_on>=(now() at time zone 'Africa/Douala')::date) and (usable_until is null or usable_until>now()) order by least(usable_until,(expires_on+1)::timestamp at time zone 'Africa/Douala') nulls last,received_at,id for update loop
 exit when need=0;take:=least(need,l.remaining_milli);
 cost:=case when take=l.remaining_milli then l.remaining_cost else floor(l.remaining_cost::numeric*take/l.remaining_milli)::bigint end;
 update public.zp_ingredient_lots set remaining_milli=remaining_milli-take,remaining_cost=remaining_cost-cost where id=l.id;
 insert into public.zp_production_consumption values(bid,l.id,m.org_id,p_site,take,cost);
 total:=total+cost;need:=need-take;
 end loop;
 if need>0 then raise exception 'INGREDIENT_SHORTAGE';end if;
 end loop;
 update public.zp_menu_items set available_qty=available_qty+p_servings where id=p_item;
 update public.zp_production_batches set cost_xaf=total,remaining_servings=p_servings,remaining_cost_xaf=total where id=bid;
 return jsonb_build_object('id',bid,'servings',p_servings,'cost_xaf',total);end $$;
-- The existing cash RPC acquires the site lock before recording the receipt.
-- This trigger runs atomically with receipt insertion. It never estimates untracked costs.
create function public.zp_allocate_sale_cost() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
declare l record;b record;need int;take int;cost bigint;total bigint;begin
 for l in select * from public.zp_order_lines where order_id=new.order_id and org_id=new.org_id and site_id=new.site_id order by item_id loop
 insert into public.zp_sale_costs(receipt_id,org_id,site_id,item_id,qty,cost_xaf) values(new.id,new.org_id,new.site_id,l.item_id,l.qty,null);
 if not exists(select 1 from public.zp_recipe_components where item_id=l.item_id and org_id=new.org_id and site_id=new.site_id) then continue;end if;
 need:=l.qty;total:=0;
 for b in select * from public.zp_production_batches where item_id=l.item_id and org_id=new.org_id and site_id=new.site_id and remaining_servings>0 order by created_at,id for update loop
 exit when need=0;take:=least(need,b.remaining_servings);
 cost:=case when take=b.remaining_servings then b.remaining_cost_xaf else floor(b.remaining_cost_xaf::numeric*take/b.remaining_servings)::bigint end;
 update public.zp_production_batches set remaining_servings=remaining_servings-take,remaining_cost_xaf=remaining_cost_xaf-cost where id=b.id;
 insert into public.zp_sale_cost_allocations values(new.id,l.item_id,b.id,new.org_id,new.site_id,take,cost);
 total:=total+cost;need:=need-take;
 end loop;
 if need>0 then raise exception 'PRODUCTION_COST_SHORTAGE';end if;
 update public.zp_sale_costs set cost_xaf=total where receipt_id=new.id and item_id=l.item_id;
 end loop;return new;end $$;
create trigger zp_cash_receipt_allocate_cost after insert on public.zp_cash_receipts for each row execute function public.zp_allocate_sale_cost();
-- Expense register is distinct from subscription, stock acquisitions, and drawer cash.
-- No automatic SYSCOHADA account mapping or cash drawer debit without a validated policy.
create function public.zp_record_expense(p_access text,p_site uuid,p_request uuid,p_category text,p_label text,p_amount bigint,p_method text,p_reference text,p_date date) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;e public.zp_expenses;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into e from public.zp_expenses where member_id=m.id and request_id=p_request;
 if e.id is not null then if (e.site_id,e.category,e.label,e.amount_xaf,e.method,e.reference,e.expense_date) is distinct from (p_site,p_category,trim(p_label),p_amount,p_method,trim(p_reference),p_date) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return e.id;end if;
 if p_date is null or p_date>(now() at time zone 'Africa/Douala')::date then raise exception 'INVALID_EXPENSE_DATE';end if;
 insert into public.zp_expenses(org_id,site_id,member_id,request_id,category,label,amount_xaf,method,reference,expense_date) values(m.org_id,p_site,m.id,p_request,p_category,trim(p_label),p_amount,p_method,trim(p_reference),p_date) returning id into i;return i;end $$;
create function public.zp_erp_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;ingredients jsonb;lots jsonb;batches jsonb;expenses jsonb;recipes jsonb;begin m:=public.zp_erp_actor(p_access,p_site);
 select coalesce(jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'sku',i.sku,'unit',i.unit,'reorder_milli',i.reorder_milli,'supplier_whatsapp',i.supplier_whatsapp,'available_milli',coalesce((select sum(l.remaining_milli) from public.zp_ingredient_lots l where l.ingredient_id=i.id and (l.expires_on is null or l.expires_on>=(now() at time zone 'Africa/Douala')::date) and (l.usable_until is null or l.usable_until>now())),0)) order by i.name),'[]'::jsonb) into ingredients from public.zp_ingredients i where i.org_id=m.org_id and i.site_id=p_site;
 select coalesce(jsonb_agg(to_jsonb(l) order by l.received_at desc),'[]'::jsonb) into lots from (select id,ingredient_id,lot_label,supplier,remaining_milli,remaining_cost,expires_on,usable_until,received_at from public.zp_ingredient_lots where org_id=m.org_id and site_id=p_site order by received_at desc limit 200) l;
 select coalesce(jsonb_agg(to_jsonb(b) order by b.created_at desc),'[]'::jsonb) into batches from (select id,item_id,servings,cost_xaf,recipe_version_id,created_at from public.zp_production_batches where org_id=m.org_id and site_id=p_site order by created_at desc limit 100) b;
 select coalesce(jsonb_agg(to_jsonb(e) order by e.created_at desc),'[]'::jsonb) into expenses from (select id,category,label,amount_xaf,method,reference,expense_date,created_at from public.zp_expenses where org_id=m.org_id and site_id=p_site order by created_at desc limit 100) e;
 select coalesce(jsonb_agg(to_jsonb(c)),'[]'::jsonb) into recipes from (select item_id,ingredient_id,qty_milli from public.zp_recipe_components where org_id=m.org_id and site_id=p_site) c;
 return jsonb_build_object('ingredients',ingredients,'lots',lots,'batches',batches,'expenses',expenses,'recipes',recipes,'conversions',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'ingredient_id',c.ingredient_id,'label',c.label,'base_milli_per_unit',c.base_milli_per_unit) order by c.label) from public.zp_unit_conversions c where c.org_id=m.org_id and c.site_id=p_site),'[]'::jsonb),'recipe_versions',coalesce((select jsonb_agg(jsonb_build_object('id',v.id,'item_id',v.item_id,'version',v.version,'components',v.components,'reason',v.reason,'created_at',v.created_at) order by v.version desc) from public.zp_recipe_versions v where v.org_id=m.org_id and v.site_id=p_site),'[]'::jsonb),'recorded_expenses_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_expenses where org_id=m.org_id and site_id=p_site),'recorded_sales_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site),'recorded_cost_xaf',case when exists(select 1 from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site)
 and not exists(select 1 from public.zp_cash_receipts r join public.zp_order_lines l on l.order_id=r.order_id left join public.zp_sale_costs c on c.receipt_id=r.id and c.item_id=l.item_id where r.org_id=m.org_id and r.site_id=p_site and c.cost_xaf is null)
 then (select sum(cost_xaf) from public.zp_sale_costs where org_id=m.org_id and site_id=p_site) else null end,'accounting_status','mapping_required');end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_ingredients','zp_ingredient_lots','zp_recipe_components','zp_recipe_versions','zp_unit_conversions','zp_converted_receipts','zp_production_batches','zp_production_consumption','zp_sale_costs','zp_sale_cost_allocations','zp_expenses'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_erp_actor','zp_add_ingredient','zp_receive_lot','zp_define_recipe','zp_revise_recipe','zp_unit_conversion_add','zp_receive_converted_lot','zp_produce','zp_allocate_sale_cost','zp_record_expense','zp_erp_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/procurement.sql
-- Adapted NAXA Services supplier / purchase / receipt / supplier payment workflow.
-- Candidate only; all operations scoped, append-only events, no automatic external payment.

create table public.zp_suppliers(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,name text not null check(length(trim(name)) between 2 and 160),phone text not null check(length(phone)<=32),whatsapp text not null check(whatsapp='' or whatsapp~'^[0-9]{9,15}$'),terms_days int not null check(terms_days between 0 and 365),unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id));
create table public.zp_purchases(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,supplier_id uuid not null,ingredient_id uuid not null,member_id uuid not null,request_id uuid not null,reference text not null check(length(trim(reference)) between 1 and 100),qty_milli bigint not null check(qty_milli between 1 and 1000000000),total_xaf bigint not null check(total_xaf between 1 and 2147483647),received_milli bigint not null default 0 check(received_milli between 0 and qty_milli),received_cost bigint not null default 0 check(received_cost between 0 and total_xaf),paid_xaf bigint not null default 0 check(paid_xaf between 0 and received_cost),created_at timestamptz not null default now(),unique(id,org_id,site_id),unique(site_id,reference),unique(member_id,request_id),foreign key(supplier_id,org_id,site_id) references public.zp_suppliers(id,org_id,site_id),foreign key(ingredient_id,org_id,site_id) references public.zp_ingredients(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_purchase_receipts(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,purchase_id uuid not null,lot_id uuid not null unique,member_id uuid not null,request_id uuid not null,qty_milli bigint not null check(qty_milli>0),cost_xaf bigint not null check(cost_xaf>=0),lot_label text not null,expires_on date,created_at timestamptz not null default now(),unique(member_id,request_id),foreign key(purchase_id,org_id,site_id) references public.zp_purchases(id,org_id,site_id),foreign key(lot_id,org_id,site_id) references public.zp_ingredient_lots(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_supplier_payments(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,purchase_id uuid not null,member_id uuid not null,request_id uuid not null,amount_xaf bigint not null check(amount_xaf between 1 and 2147483647),method text not null check(method in ('cash','bank','mtn_momo','orange_money','card')),reference text not null check(length(trim(reference)) between 4 and 160),created_at timestamptz not null default now(),unique(member_id,request_id),unique(org_id,method,reference),foreign key(purchase_id,org_id,site_id) references public.zp_purchases(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_inventory_counts(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,lot_id uuid not null,member_id uuid not null,request_id uuid not null,before_milli bigint not null check(before_milli>=0),counted_milli bigint not null check(counted_milli between 0 and before_milli),loss_cost bigint not null check(loss_cost>=0),reason text not null check(length(trim(reason)) between 5 and 500),created_at timestamptz not null default now(),unique(member_id,request_id),foreign key(lot_id,org_id,site_id) references public.zp_ingredient_lots(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_supplier_add(p_access text,p_site uuid,p_name text,p_phone text,p_whatsapp text,p_terms int) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 insert into public.zp_suppliers(org_id,site_id,name,phone,whatsapp,terms_days) values(m.org_id,p_site,trim(p_name),trim(p_phone),p_whatsapp,p_terms) returning id into i;return i;end $$;
create function public.zp_purchase_create(p_access text,p_site uuid,p_supplier uuid,p_ingredient uuid,p_request uuid,p_reference text,p_qty bigint,p_total bigint) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_purchases;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_purchases where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.supplier_id,x.ingredient_id,x.reference,x.qty_milli,x.total_xaf) is distinct from (p_site,p_supplier,p_ingredient,trim(p_reference),p_qty,p_total) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 if not exists(select 1 from public.zp_suppliers where id=p_supplier and org_id=m.org_id and site_id=p_site) or not exists(select 1 from public.zp_ingredients where id=p_ingredient and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_purchase_batches where site_id=p_site and reference=trim(p_reference)) then raise exception 'INVALID_PURCHASE_LINES';end if;
 insert into public.zp_purchases(org_id,site_id,supplier_id,ingredient_id,member_id,request_id,reference,qty_milli,total_xaf) values(m.org_id,p_site,p_supplier,p_ingredient,m.id,p_request,trim(p_reference),p_qty,p_total) returning id into i;return i;end $$;
create function public.zp_purchase_receive(p_access text,p_site uuid,p_purchase uuid,p_request uuid,p_qty bigint,p_label text,p_expires date) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_purchases;y public.zp_purchase_receipts;cost bigint;lot uuid;i uuid;sup text;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into y from public.zp_purchase_receipts where member_id=m.id and request_id=p_request;
 if y.id is not null then if (y.site_id,y.purchase_id,y.qty_milli,y.lot_label,y.expires_on) is distinct from (p_site,p_purchase,p_qty,trim(p_label),p_expires) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return y.id;end if;
 select * into x from public.zp_purchases where id=p_purchase and org_id=m.org_id and site_id=p_site for update;
 if x.id is null then raise exception 'DENIED';end if;
 if p_qty is null or p_qty<=0 or p_qty>x.qty_milli-x.received_milli then raise exception 'RECEIPT_EXCEEDS_PURCHASE';end if;
 if exists(select 1 from public.zp_ingredient_lots where member_id=m.id and request_id=p_request) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 cost:=floor(x.total_xaf::numeric*(x.received_milli+p_qty)/x.qty_milli)::bigint-x.received_cost;
 select name into sup from public.zp_suppliers where id=x.supplier_id and org_id=m.org_id and site_id=p_site;
 lot:=public.zp_receive_lot(p_access,p_site,x.ingredient_id,p_request,p_label,sup,p_qty,cost,p_expires);
 insert into public.zp_purchase_receipts(org_id,site_id,purchase_id,lot_id,member_id,request_id,qty_milli,cost_xaf,lot_label,expires_on) values(m.org_id,p_site,x.id,lot,m.id,p_request,p_qty,cost,trim(p_label),p_expires) returning id into i;
 update public.zp_purchases set received_milli=received_milli+p_qty,received_cost=received_cost+cost where id=x.id;return i;end $$;
create function public.zp_supplier_pay(p_access text,p_site uuid,p_purchase uuid,p_request uuid,p_amount bigint,p_method text,p_reference text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_purchases;y public.zp_supplier_payments;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into y from public.zp_supplier_payments where member_id=m.id and request_id=p_request;
 if y.id is not null then if (y.site_id,y.purchase_id,y.amount_xaf,y.method,y.reference) is distinct from (p_site,p_purchase,p_amount,p_method,trim(p_reference)) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return y.id;end if;
 select * into x from public.zp_purchases where id=p_purchase and org_id=m.org_id and site_id=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if p_amount is null or p_amount<=0 or p_amount>x.received_cost-x.paid_xaf then raise exception 'PAYMENT_EXCEEDS_DEBT';end if;
 insert into public.zp_supplier_payments(org_id,site_id,purchase_id,member_id,request_id,amount_xaf,method,reference) values(m.org_id,p_site,x.id,m.id,p_request,p_amount,p_method,trim(p_reference)) returning id into i;
 update public.zp_purchases set paid_xaf=paid_xaf+p_amount where id=x.id;return i;end $$;
-- Physical count / loss: optimistic expected quantity prevents stale counts. Positive discrepancies require reviewed acquisition with cost.
create function public.zp_count_lot(p_access text,p_site uuid,p_lot uuid,p_request uuid,p_expected bigint,p_counted bigint,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;l public.zp_ingredient_lots;y public.zp_inventory_counts;c bigint;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into y from public.zp_inventory_counts where member_id=m.id and request_id=p_request;
 if y.id is not null then if (y.site_id,y.lot_id,y.before_milli,y.counted_milli,y.reason) is distinct from (p_site,p_lot,p_expected,p_counted,trim(p_reason)) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return y.id;end if;
 select * into l from public.zp_ingredient_lots where id=p_lot and org_id=m.org_id and site_id=p_site for update;if l.id is null then raise exception 'DENIED';end if;
 if p_expected is distinct from l.remaining_milli then raise exception 'STALE_INVENTORY_COUNT';end if;
 if p_counted is null or p_counted<0 or p_counted>l.remaining_milli then raise exception 'COUNT_REQUIRES_REVIEW';end if;
 c:=case when p_counted=l.remaining_milli then 0 when p_counted=0 then l.remaining_cost else floor(l.remaining_cost::numeric*(l.remaining_milli-p_counted)/l.remaining_milli)::bigint end;
 insert into public.zp_inventory_counts(org_id,site_id,lot_id,member_id,request_id,before_milli,counted_milli,loss_cost,reason) values(m.org_id,p_site,l.id,m.id,p_request,l.remaining_milli,p_counted,c,trim(p_reason)) returning id into i;
 update public.zp_ingredient_lots set remaining_milli=p_counted,remaining_cost=remaining_cost-c where id=l.id;return i;end $$;
create function public.zp_procurement_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('suppliers',coalesce((select jsonb_agg(to_jsonb(s) order by s.name) from public.zp_suppliers s where s.org_id=m.org_id and s.site_id=p_site),'[]'::jsonb),'purchases',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select id,supplier_id,ingredient_id,reference,qty_milli,total_xaf,received_milli,received_cost,paid_xaf,created_at from public.zp_purchases where org_id=m.org_id and site_id=p_site order by created_at desc limit 200) x),'[]'::jsonb),'batches',coalesce((select jsonb_agg(jsonb_build_object('id',b.id,'reference',b.reference,'purchase_ids',b.purchase_ids,'supplier_id',b.supplier_id,'total_xaf',(select coalesce(sum(p.total_xaf),0) from public.zp_purchases p where p.id=any(b.purchase_ids) and p.site_id=b.site_id and p.org_id=b.org_id),'received_cost',(select coalesce(sum(p.received_cost),0) from public.zp_purchases p where p.id=any(b.purchase_ids) and p.site_id=b.site_id and p.org_id=b.org_id),'paid_xaf',(select coalesce(sum(p.paid_xaf),0) from public.zp_purchases p where p.id=any(b.purchase_ids) and p.site_id=b.site_id and p.org_id=b.org_id)) order by b.created_at desc) from (select * from public.zp_purchase_batches where org_id=m.org_id and site_id=p_site order by created_at desc limit 200)b),'[]'::jsonb),'debt_xaf',(select coalesce(sum(received_cost-paid_xaf),0) from public.zp_purchases where org_id=m.org_id and site_id=p_site),'loss_cost_xaf',(select coalesce(sum(loss_cost),0) from public.zp_inventory_counts where org_id=m.org_id and site_id=p_site));end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_suppliers','zp_purchases','zp_purchase_receipts','zp_supplier_payments','zp_inventory_counts'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_supplier_add','zp_purchase_create','zp_purchase_receive','zp_supplier_pay','zp_count_lot','zp_procurement_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Bulk 3: a multi-line purchase reuses the existing atomic per-line receipt, lot,
-- supplier debt and payment primitives. No duplicate stock or financial engine.
create table public.zp_purchase_batches(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,
 supplier_id uuid not null,member_id uuid not null,request_id uuid not null,
 reference text not null check(length(trim(reference)) between 1 and 100),
 lines jsonb not null,purchase_ids uuid[] not null default '{}',created_at timestamptz not null default now(),
 unique(member_id,request_id),unique(site_id,reference),
 foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),
 foreign key(supplier_id,org_id,site_id) references public.zp_suppliers(id,org_id,site_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_purchase_batch_create(p_access text,p_site uuid,p_supplier uuid,p_request uuid,p_reference text,p_lines jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_purchase_batches;line jsonb;ids uuid[]:='{}';n int:=0;batch_id uuid;
begin
 m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_purchase_batches where member_id=m.id and request_id=p_request;
 if x.id is not null then
  if (x.site_id,x.supplier_id,x.reference,x.lines) is distinct from (p_site,p_supplier,trim(p_reference),p_lines) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
  return jsonb_build_object('id',x.id,'purchase_ids',x.purchase_ids);
 end if;
 if p_lines is null or jsonb_typeof(p_lines)<>'array' then raise exception 'INVALID_PURCHASE_LINES';end if;
 if jsonb_array_length(p_lines) not between 2 and 50 then raise exception 'INVALID_PURCHASE_LINES';end if;
 if not exists(select 1 from public.zp_suppliers where id=p_supplier and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_purchases where site_id=p_site and reference=trim(p_reference)) then raise exception 'INVALID_PURCHASE_LINES';end if;
 insert into public.zp_purchase_batches(org_id,site_id,supplier_id,member_id,request_id,reference,lines)
 values(m.org_id,p_site,p_supplier,m.id,p_request,trim(p_reference),p_lines) returning id into batch_id;
 for line in select value from jsonb_array_elements(p_lines) loop
  if jsonb_typeof(line)<>'object' or not (line ?& array['ingredient_id','qty_milli','total_xaf']) then raise exception 'INVALID_PURCHASE_LINES';end if;
  if coalesce(line->>'qty_milli','') !~ '^[1-9][0-9]{0,9}$' or coalesce(line->>'total_xaf','') !~ '^[1-9][0-9]{0,9}$' then raise exception 'INVALID_PURCHASE_LINES';end if;
  if (line->>'qty_milli')::bigint>1000000000 or (line->>'total_xaf')::bigint>2147483647 then raise exception 'INVALID_PURCHASE_LINES';end if;
  n:=n+1;
  ids:=array_append(ids,public.zp_purchase_create(p_access,p_site,p_supplier,(line->>'ingredient_id')::uuid,gen_random_uuid(),'ML-'||batch_id::text||'-'||n::text,(line->>'qty_milli')::bigint,(line->>'total_xaf')::bigint));
 end loop;
 update public.zp_purchase_batches set purchase_ids=ids where id=batch_id;
 return jsonb_build_object('id',batch_id,'purchase_ids',ids);
end $$;
alter table public.zp_purchase_batches enable row level security;
revoke all on public.zp_purchase_batches from public,anon,authenticated;
grant select,insert,update,delete on public.zp_purchase_batches to service_role;
revoke all on function public.zp_purchase_batch_create(text,uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.zp_purchase_batch_create(text,uuid,uuid,uuid,text,jsonb) to service_role;

-- Source docs/apps/zipple/n2-n5/customer-service.sql
-- Optional professional customer records, no customer login. Adapted NS CRM model.

create table public.zp_customers(id uuid primary key default gen_random_uuid(),org_id uuid not null references public.zp_organizations(id),display_name text not null check(length(trim(display_name)) between 1 and 160),phone text check(phone is null or phone~'^[0-9]{9,15}$'),created_by uuid not null,created_at timestamptz not null default now(),unique(id,org_id),foreign key(created_by,org_id) references public.zp_members(id,org_id));
create unique index zp_customer_org_phone on public.zp_customers(org_id,phone) where phone is not null;
create table public.zp_customer_order_links(order_id uuid primary key,org_id uuid not null,site_id uuid not null,customer_id uuid not null,member_id uuid not null,created_at timestamptz not null default now(),foreign key(order_id,org_id,site_id) references public.zp_orders(id,org_id,site_id),foreign key(customer_id,org_id) references public.zp_customers(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_customer_followups(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,customer_id uuid not null,member_id uuid not null,request_id uuid not null,title text not null check(length(trim(title)) between 1 and 160),channel text not null check(channel in ('telephone','whatsapp','in_person')),due_on date not null,completed_at timestamptz,completed_by uuid,unique(member_id,request_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(customer_id,org_id) references public.zp_customers(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(completed_by,org_id) references public.zp_members(id,org_id));
create function public.zp_customer_add(p_access text,p_site uuid,p_name text,p_phone text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 insert into public.zp_customers(org_id,display_name,phone,created_by) values(m.org_id,trim(p_name),nullif(p_phone,''),m.id) returning id into i;return i;
 exception when unique_violation then raise exception 'CUSTOMER_REVIEW_REQUIRED';end $$;
create function public.zp_customer_attach(p_access text,p_site uuid,p_customer uuid,p_order uuid) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site and status<>'cancelled' for update;if not found then raise exception 'DENIED';end if;
 if not exists(select 1 from public.zp_customers where id=p_customer and org_id=m.org_id) then raise exception 'DENIED';end if;
 select customer_id into x from public.zp_customer_order_links where order_id=p_order;
 if x is not null then if x<>p_customer then raise exception 'CUSTOMER_LINK_LOCKED';end if;return true;end if;
 if exists(select 1 from public.zp_cash_receipts where order_id=p_order) then raise exception 'CUSTOMER_LINK_LOCKED';end if;
 insert into public.zp_customer_order_links(order_id,org_id,site_id,customer_id,member_id) values(p_order,m.org_id,p_site,p_customer,m.id);return true;end $$;
create function public.zp_followup_create(p_access text,p_site uuid,p_customer uuid,p_request uuid,p_title text,p_channel text,p_due date) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_customer_followups;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_customer_followups where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.customer_id,x.title,x.channel,x.due_on) is distinct from (p_site,p_customer,trim(p_title),p_channel,p_due) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 if not exists(select 1 from public.zp_customers where id=p_customer and org_id=m.org_id) then raise exception 'DENIED';end if;
 insert into public.zp_customer_followups(org_id,site_id,customer_id,member_id,request_id,title,channel,due_on) values(m.org_id,p_site,p_customer,m.id,p_request,trim(p_title),p_channel,p_due) returning id into i;return i;end $$;
create function public.zp_followup_complete(p_access text,p_site uuid,p_followup uuid) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 update public.zp_customer_followups set completed_at=coalesce(completed_at,now()),completed_by=coalesce(completed_by,m.id) where id=p_followup and org_id=m.org_id and site_id=p_site;if not found then raise exception 'DENIED';end if;return true;end $$;
create function public.zp_crm_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('customers',coalesce((select jsonb_agg(to_jsonb(c) order by c.display_name) from (select id,display_name,phone from public.zp_customers where org_id=m.org_id order by display_name limit 200)c),'[]'::jsonb),'followups',coalesce((select jsonb_agg(to_jsonb(f) order by f.due_on) from (select id,customer_id,title,channel,due_on,completed_at from public.zp_customer_followups where org_id=m.org_id and site_id=p_site order by completed_at nulls first,due_on limit 200)f),'[]'::jsonb),'history',coalesce((select jsonb_agg(to_jsonb(h)) from (select l.customer_id,l.order_id,o.total_xaf,o.status,o.created_at,(r.id is not null) paid from public.zp_customer_order_links l join public.zp_orders o on o.id=l.order_id left join public.zp_cash_receipts r on r.order_id=o.id where l.org_id=m.org_id and l.site_id=p_site order by o.created_at desc limit 200)h),'[]'::jsonb),'rewards_status','policy_required');end $$;
-- Guest confirmation is a separate event, not a cash settlement or an employee state transition.
alter table public.zp_orders add column guest_served_at timestamptz;
create function public.zp_guest_served(p_guest_hash text,p_order uuid) returns timestamptz language plpgsql security invoker set search_path=pg_catalog,public as $$
declare o public.zp_orders;ts timestamptz;begin
 select x.* into o from public.zp_orders x join public.zp_guest_sessions g on g.id=x.guest_id join public.zp_table_sessions t on t.id=g.table_session_id join public.zp_sites s on s.id=x.site_id join public.zp_organizations org on org.id=x.org_id where x.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and t.closed_at is null and s.active and org.active and x.status<>'cancelled' and public.zp_operational_plan(x.org_id) is not null for update of x;
 if o.id is null then raise exception 'DENIED';end if;
 if o.guest_served_at is not null then return o.guest_served_at;end if;
 if o.channel='table' and o.status<>'served' and exists(select 1 from public.zp_site_modes sm where sm.site_id=o.site_id and sm.org_id=o.org_id and sm.space='snack_bar') then raise exception 'NOT_SERVED';end if;
 update public.zp_orders set guest_served_at=clock_timestamp() where id=o.id returning guest_served_at into ts;return ts;end $$;
create or replace function public.zp_guest_order(p_guest_hash text,p_order uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select jsonb_build_object('id',o.id,'number',o.service_number,'initial_promised_at',o.initial_promised_at,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id),'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'unit_xaf',l.unit_xaf,'post',l.post)) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id),'status',o.status,'total_xaf',o.total_xaf,'created_at',o.created_at,'promised_at',o.promised_at,'served_at',o.served_at,'guest_served_at',o.guest_served_at,'server_now',now(),'service_delta_seconds',case when o.guest_served_at is not null and o.promised_at is not null then extract(epoch from o.guest_served_at-o.promised_at)::bigint else null end) from public.zp_orders o join public.zp_guest_sessions g on g.id=o.guest_id join public.zp_table_sessions ts on ts.id=g.table_session_id join public.zp_sites si on si.id=o.site_id join public.zp_organizations org on org.id=o.org_id where o.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and ts.closed_at is null and si.active and org.active and public.zp_operational_plan(o.org_id) is not null
$$;
create or replace function public.zp_submit_feedback(p_guest_hash text,p_order uuid,p_rating int,p_comment text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare o public.zp_orders;begin
 select x.* into o from public.zp_orders x join public.zp_guest_sessions g on g.id=x.guest_id join public.zp_table_sessions t on t.id=g.table_session_id join public.zp_sites s on s.id=x.site_id join public.zp_organizations org on org.id=x.org_id where x.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and t.closed_at is null and s.active and org.active and public.zp_operational_plan(x.org_id) is not null and x.status<>'cancelled' and (x.status='served' or x.guest_served_at is not null) for update of x;
 if o.id is null then raise exception 'DENIED';end if;
 insert into public.zp_feedback(order_id,guest_id,org_id,site_id,rating,comment) values(o.id,o.guest_id,o.org_id,o.site_id,p_rating,coalesce(p_comment,'')) on conflict(order_id) do nothing;return found;end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_customers','zp_customer_order_links','zp_customer_followups'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_customer_add','zp_customer_attach','zp_followup_create','zp_followup_complete','zp_crm_snapshot','zp_guest_served','zp_guest_order','zp_submit_feedback') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Bulk 4: bounded customer assistance, linked to one guest order, no guest account.
create table public.zp_order_support(
 order_id uuid primary key,org_id uuid not null,site_id uuid not null,guest_id uuid not null,
 message text not null check(length(trim(message)) between 3 and 500),created_at timestamptz not null default clock_timestamp(),
 reply text check(reply is null or length(trim(reply)) between 3 and 500),replied_by uuid,replied_at timestamptz,
 foreign key(order_id,org_id,site_id) references public.zp_orders(id,org_id,site_id),
 foreign key(guest_id,org_id,site_id) references public.zp_guest_sessions(id,org_id,site_id),
 foreign key(replied_by,org_id) references public.zp_members(id,org_id),
 check((reply is null and replied_by is null and replied_at is null) or (reply is not null and replied_by is not null and replied_at is not null))
);
alter table public.zp_order_support enable row level security;
revoke all on public.zp_order_support from public,anon,authenticated;
grant select,insert,update on public.zp_order_support to service_role;
create function public.zp_guest_support_read(p_guest_hash text,p_order uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $zp_support$
declare v jsonb;begin
 if public.zp_guest_order(p_guest_hash,p_order) is null then raise exception 'DENIED';end if;
 select jsonb_build_object('message',message,'reply',reply,'created_at',created_at,'replied_at',replied_at) into v from public.zp_order_support where order_id=p_order;
 return coalesce(v,'{}'::jsonb);end $zp_support$;
create function public.zp_guest_support_create(p_guest_hash text,p_order uuid,p_message text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $zp_support$
declare o public.zp_orders;v public.zp_order_support;begin
 if p_message is null or length(trim(p_message)) not between 3 and 500 then raise exception 'INVALID_INPUT';end if;
 if public.zp_guest_order(p_guest_hash,p_order) is null then raise exception 'DENIED';end if;
 select * into o from public.zp_orders where id=p_order for update;
 if o.id is null or o.status='cancelled' or public.zp_guest_order(p_guest_hash,p_order) is null then raise exception 'DENIED';end if;
 insert into public.zp_order_support(order_id,org_id,site_id,guest_id,message) values(o.id,o.org_id,o.site_id,o.guest_id,trim(p_message)) on conflict(order_id) do nothing;
 select * into v from public.zp_order_support where order_id=p_order;
 if v.message is distinct from trim(p_message) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 return public.zp_guest_support_read(p_guest_hash,p_order);end $zp_support$;
create function public.zp_order_support_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $zp_support$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);
 if not public.zp_can_operate(m.id,p_site,'serve') then raise exception 'DENIED';end if;
 return coalesce((select jsonb_agg(to_jsonb(x)) from (select q.order_id,o.service_number as number,q.message,q.created_at,q.reply,q.replied_at from public.zp_order_support q join public.zp_orders o on o.id=q.order_id and o.org_id=q.org_id and o.site_id=q.site_id where q.org_id=m.org_id and q.site_id=p_site order by (q.replied_at is not null),q.created_at desc limit 100)x),'[]'::jsonb);end $zp_support$;
create function public.zp_order_support_reply(p_access text,p_site uuid,p_order uuid,p_reply text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $zp_support$
declare m public.zp_members;v public.zp_order_support;begin m:=public.zp_business_actor(p_access,p_site);
 if not public.zp_can_operate(m.id,p_site,'serve') then raise exception 'DENIED';end if;
 if p_reply is null or length(trim(p_reply)) not between 3 and 500 then raise exception 'INVALID_INPUT';end if;
 select * into v from public.zp_order_support where order_id=p_order and org_id=m.org_id and site_id=p_site for update;
 if v.order_id is null then raise exception 'DENIED';end if;
 if v.reply is not null then if v.reply is distinct from trim(p_reply) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return true;end if;
 update public.zp_order_support set reply=trim(p_reply),replied_by=m.id,replied_at=clock_timestamp() where order_id=p_order;return true;end $zp_support$;
do $zp_support$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_guest_support_read','zp_guest_support_create','zp_order_support_snapshot','zp_order_support_reply') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $zp_support$;

-- Source docs/apps/zipple/n2-n5/transfers.sql
-- Adaptation of NAXA Services stock movement pattern to inter-site lot transfer.
-- No revenue, purchase debt or cash entry is generated by this workflow.

create table public.zp_transfers(
 id uuid primary key default gen_random_uuid(),org_id uuid not null references public.zp_organizations(id),
 source_site uuid not null,destination_site uuid not null,source_lot uuid not null,destination_ingredient uuid not null,
 requested_by uuid not null,request_id uuid not null,qty_milli bigint not null check(qty_milli between 1 and 1000000000),
 state text not null default 'requested' check(state in ('requested','approved','in_transit','received','cancelled')),
 approved_by uuid,approved_at timestamptz,dispatched_by uuid,dispatched_at timestamptz,received_by uuid,received_at timestamptz,
 transferred_cost bigint check(transferred_cost>=0),expires_on date,usable_until timestamptz,source_label text,
 received_milli bigint check(received_milli between 0 and qty_milli),received_cost bigint check(received_cost between 0 and transferred_cost),
 destination_lot uuid unique,discrepancy_reason text,cancelled_by uuid,cancelled_at timestamptz,
 created_at timestamptz not null default now(),check(source_site<>destination_site),unique(requested_by,request_id),
 foreign key(source_site,org_id) references public.zp_site_modes(site_id,org_id),
 foreign key(destination_site,org_id) references public.zp_site_modes(site_id,org_id),
 foreign key(source_lot,org_id,source_site) references public.zp_ingredient_lots(id,org_id,site_id),
 foreign key(destination_ingredient,org_id,destination_site) references public.zp_ingredients(id,org_id,site_id),
 foreign key(destination_lot,org_id,destination_site) references public.zp_ingredient_lots(id,org_id,site_id),
 foreign key(requested_by,org_id) references public.zp_members(id,org_id),
 foreign key(approved_by,org_id) references public.zp_members(id,org_id),
 foreign key(dispatched_by,org_id) references public.zp_members(id,org_id),
 foreign key(received_by,org_id) references public.zp_members(id,org_id),
 foreign key(cancelled_by,org_id) references public.zp_members(id,org_id));
create function public.zp_transfer_actor(p_access text,p_site uuid) returns public.zp_members language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 if public.zp_paid_plan(m.org_id) is distinct from 'PREMIUM' then raise exception 'PREMIUM_REQUIRED';end if;return m;end $$;
create function public.zp_transfer_request(p_access text,p_site uuid,p_destination uuid,p_lot uuid,p_ingredient uuid,p_request uuid,p_qty bigint) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;d public.zp_members;x public.zp_transfers;i uuid;begin
 m:=public.zp_transfer_actor(p_access,p_site);d:=public.zp_transfer_actor(p_access,p_destination);
 if d.id<>m.id or p_destination=p_site then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 select * into x from public.zp_transfers where requested_by=m.id and request_id=p_request;
 if x.id is not null then if (x.source_site,x.destination_site,x.source_lot,x.destination_ingredient,x.qty_milli) is distinct from (p_site,p_destination,p_lot,p_ingredient,p_qty) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 if p_qty is null or p_qty not between 1 and 1000000000 or not exists(select 1 from public.zp_ingredient_lots l join public.zp_ingredients src on src.id=l.ingredient_id join public.zp_ingredients dst on dst.id=p_ingredient and dst.org_id=m.org_id and dst.site_id=p_destination where l.id=p_lot and l.org_id=m.org_id and l.site_id=p_site and src.unit=dst.unit and src.sku<>'' and src.sku=dst.sku) then raise exception 'TRANSFER_ITEM_MISMATCH';end if;
 insert into public.zp_transfers(org_id,source_site,destination_site,source_lot,destination_ingredient,requested_by,request_id,qty_milli) values(m.org_id,p_site,p_destination,p_lot,p_ingredient,m.id,p_request,p_qty) returning id into i;return i;end $$;
create function public.zp_transfer_decide(p_access text,p_site uuid,p_transfer uuid,p_decision text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_transfers;begin m:=public.zp_transfer_actor(p_access,p_site);
 if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 select * into x from public.zp_transfers where id=p_transfer and org_id=m.org_id and source_site=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if p_decision='approved' then
 if x.state='approved' then return x.state;end if;
 if x.state<>'requested' then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_transfers set state='approved',approved_at=now(),approved_by=m.id where id=x.id;
 elsif p_decision='cancelled' then
 if x.state='cancelled' then return x.state;end if;
 if x.state not in ('requested','approved') then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_transfers set state='cancelled',cancelled_at=now(),cancelled_by=m.id where id=x.id;
 else raise exception 'INVALID_TRANSITION';end if;return p_decision;end $$;
create function public.zp_transfer_dispatch(p_access text,p_site uuid,p_transfer uuid) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_transfers;l public.zp_ingredient_lots;c bigint;begin m:=public.zp_transfer_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_transfers where id=p_transfer and org_id=m.org_id and source_site=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if x.state='in_transit' then return x.state;end if;if x.state<>'approved' then raise exception 'INVALID_TRANSITION';end if;
 if not exists(select 1 from public.zp_sites where id=x.destination_site and org_id=m.org_id and active) then raise exception 'DENIED';end if;
 select * into l from public.zp_ingredient_lots where id=x.source_lot and org_id=m.org_id and site_id=p_site for update;
 if l.id is null or l.remaining_milli<x.qty_milli or ((l.expires_on is not null and l.expires_on<(now() at time zone 'Africa/Douala')::date) or l.usable_until<=now()) then raise exception 'INGREDIENT_SHORTAGE';end if;
 c:=case when l.remaining_milli=x.qty_milli then l.remaining_cost else floor(l.remaining_cost::numeric*x.qty_milli/l.remaining_milli)::bigint end;
 update public.zp_ingredient_lots set remaining_milli=remaining_milli-x.qty_milli,remaining_cost=remaining_cost-c where id=l.id;
 update public.zp_transfers set state='in_transit',transferred_cost=c,expires_on=l.expires_on,usable_until=l.usable_until,source_label=l.lot_label,dispatched_at=now(),dispatched_by=m.id where id=x.id;return 'in_transit';end $$;
create function public.zp_transfer_receive(p_access text,p_site uuid,p_transfer uuid,p_qty bigint,p_reason text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_transfers;c bigint;l uuid;why text:=trim(coalesce(p_reason,''));begin m:=public.zp_transfer_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_transfers where id=p_transfer and org_id=m.org_id and destination_site=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if x.state='received' then if (x.received_milli,x.discrepancy_reason) is distinct from (p_qty,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return jsonb_build_object('id',x.id,'received_milli',x.received_milli,'received_cost',x.received_cost,'loss_cost',x.transferred_cost-x.received_cost);end if;
 if x.state<>'in_transit' then raise exception 'INVALID_TRANSITION';end if;
 if p_qty is null or p_qty not between 0 and x.qty_milli or length(why)>500 or (p_qty<>x.qty_milli and length(why)<5) then raise exception 'TRANSFER_COUNT_REVIEW';end if;
 if p_qty>0 and ((x.expires_on is not null and x.expires_on<(now() at time zone 'Africa/Douala')::date) or x.usable_until<=now()) then raise exception 'EXPIRED_LOT';end if;
 c:=case when p_qty=x.qty_milli then x.transferred_cost else floor(x.transferred_cost::numeric*p_qty/x.qty_milli)::bigint end;
 if p_qty>0 then
 insert into public.zp_ingredient_lots(org_id,site_id,ingredient_id,member_id,request_id,lot_label,supplier,received_milli,remaining_milli,received_cost,remaining_cost,expires_on,usable_until)
 values(m.org_id,p_site,x.destination_ingredient,m.id,gen_random_uuid(),left('TR-'||x.id::text||'-'||x.source_label,100),'Transfert interne',p_qty,p_qty,c,c,x.expires_on,x.usable_until) returning id into l;
 end if;
 update public.zp_transfers set state='received',received_milli=p_qty,received_cost=c,destination_lot=l,discrepancy_reason=why,received_at=now(),received_by=m.id where id=x.id;
 return jsonb_build_object('id',x.id,'received_milli',p_qty,'received_cost',c,'loss_cost',x.transferred_cost-c);end $$;
create function public.zp_transfer_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_transfer_actor(p_access,p_site);
 return jsonb_build_object('sites',coalesce((select jsonb_agg(jsonb_build_object('id',s.id,'name',s.name,'ingredients',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'sku',i.sku,'name',i.name,'unit',i.unit)) from public.zp_ingredients i where i.org_id=m.org_id and i.site_id=s.id),'[]'::jsonb))) from public.zp_sites s join public.zp_site_scopes sc on sc.site_id=s.id and sc.org_id=s.org_id and sc.member_id=m.id join public.zp_site_modes sm on sm.site_id=s.id and sm.org_id=s.org_id where s.org_id=m.org_id and s.active and s.id<>p_site),'[]'::jsonb),'transfers',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select id,source_site,destination_site,source_lot,destination_ingredient,qty_milli,state,transferred_cost,received_milli,received_cost,discrepancy_reason,created_at from public.zp_transfers where org_id=m.org_id and (source_site=p_site or destination_site=p_site) order by created_at desc limit 200)x),'[]'::jsonb),'site_id',p_site);end $$;
alter table public.zp_transfers enable row level security;
revoke all on public.zp_transfers from public,anon,authenticated;
grant select,insert,update,delete on public.zp_transfers to service_role;
do $$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_transfer_actor','zp_transfer_request','zp_transfer_decide','zp_transfer_dispatch','zp_transfer_receive','zp_transfer_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/containers.sql
-- Reuse stock-movement, supplier, CRM and scoped ERP contracts; count returnable packaging.
-- Amounts are reference exposure, not cash, supplier debt, revenue or a refund.

create table public.zp_container_accounts(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,supplier_id uuid,customer_id uuid,label text not null check(length(trim(label)) between 1 and 100),unit_deposit_xaf int not null check(unit_deposit_xaf between 0 and 10000000),outstanding int not null default 0 check(outstanding>=0),created_by uuid not null,created_at timestamptz not null default now(),unique(id,org_id,site_id),check((supplier_id is null)<>(customer_id is null)),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(supplier_id,org_id,site_id) references public.zp_suppliers(id,org_id,site_id),foreign key(customer_id,org_id) references public.zp_customers(id,org_id),foreign key(created_by,org_id) references public.zp_members(id,org_id));
create unique index zp_container_supplier_unique on public.zp_container_accounts(site_id,supplier_id,label) where supplier_id is not null;
create unique index zp_container_customer_unique on public.zp_container_accounts(site_id,customer_id,label) where customer_id is not null;
create table public.zp_container_events(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,account_id uuid not null,member_id uuid not null,request_id uuid not null,kind text not null check(kind in ('issued','returned','lost')),qty int not null check(qty between 1 and 1000000),reason text not null check(length(reason)<=500),unit_deposit_xaf int not null check(unit_deposit_xaf>=0),created_at timestamptz not null default now(),unique(member_id,request_id),foreign key(account_id,org_id,site_id) references public.zp_container_accounts(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_container_account(p_access text,p_site uuid,p_supplier uuid,p_customer uuid,p_label text,p_unit int) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 if (p_supplier is null)=(p_customer is null) then raise exception 'INVALID_COUNTERPARTY';end if;
 if p_supplier is not null and not exists(select 1 from public.zp_suppliers where id=p_supplier and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 if p_customer is not null and not exists(select 1 from public.zp_customers where id=p_customer and org_id=m.org_id) then raise exception 'DENIED';end if;
 insert into public.zp_container_accounts(org_id,site_id,supplier_id,customer_id,label,unit_deposit_xaf,created_by) values(m.org_id,p_site,p_supplier,p_customer,trim(p_label),p_unit,m.id) returning id into i;return i;end $$;
create function public.zp_container_move(p_access text,p_site uuid,p_account uuid,p_request uuid,p_kind text,p_qty int,p_reason text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_container_accounts;y public.zp_container_events;i uuid;balance int;why text:=trim(coalesce(p_reason,''));begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into y from public.zp_container_events where member_id=m.id and request_id=p_request;
 if y.id is not null then if (y.site_id,y.account_id,y.kind,y.qty,y.reason) is distinct from (p_site,p_account,p_kind,p_qty,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return jsonb_build_object('id',y.id);end if;
 select * into x from public.zp_container_accounts where id=p_account and org_id=m.org_id and site_id=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if p_qty is null or p_qty not between 1 and 1000000 or p_kind is null or p_kind not in ('issued','returned','lost') or (p_kind='lost' and length(why)<5) or length(why)>500 then raise exception 'INVALID_CONTAINER_MOVEMENT';end if;
 if p_kind<>'issued' and p_qty>x.outstanding then raise exception 'CONTAINER_BALANCE_EXCEEDED';end if;
 balance:=x.outstanding+case when p_kind='issued' then p_qty else -p_qty end;
 insert into public.zp_container_events(org_id,site_id,account_id,member_id,request_id,kind,qty,reason,unit_deposit_xaf) values(m.org_id,p_site,x.id,m.id,p_request,p_kind,p_qty,why,x.unit_deposit_xaf) returning id into i;
 update public.zp_container_accounts set outstanding=balance where id=x.id;return jsonb_build_object('id',i);end $$;
-- Distinct confirmed deposit cash flows. Physical movements are never money by themselves.
create table public.zp_container_finance(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,
 account_id uuid not null,event_id uuid not null unique,member_id uuid not null,request_id uuid not null,
 kind text not null check(kind in ('deposit','refund')),direction text not null check(direction in ('in','out')),
 amount_xaf bigint not null check(amount_xaf>0 and amount_xaf<=2147483647),
 method text not null check(method in ('cash','bank','mtn_momo','orange_money','card')),
 reference text not null check(length(reference) between 4 and 160),created_at timestamptz not null default now(),
 unique(member_id,request_id),unique(org_id,method,reference),
 foreign key(account_id,org_id,site_id) references public.zp_container_accounts(id,org_id,site_id),
 foreign key(event_id) references public.zp_container_events(id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_container_finance_record(p_access text,p_site uuid,p_event uuid,p_request uuid,p_amount bigint,p_method text,p_reference text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;e public.zp_container_events;a public.zp_container_accounts;old public.zp_container_finance;k text;d text;r text:=lower(trim(coalesce(p_reference,'')));balance bigint;i uuid;begin
 m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into old from public.zp_container_finance where member_id=m.id and request_id=p_request;
 if old.id is not null then
  if (old.site_id,old.event_id,old.amount_xaf,old.method,old.reference) is distinct from (p_site,p_event,p_amount,p_method,r) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
  return old.id;
 end if;
 select * into e from public.zp_container_events where id=p_event and org_id=m.org_id and site_id=p_site;
 if e.id is null then raise exception 'DENIED';end if;
 select * into a from public.zp_container_accounts where id=e.account_id and org_id=m.org_id and site_id=p_site for update;
 if e.kind not in ('issued','returned') or p_amount is null or p_amount<>e.qty::bigint*e.unit_deposit_xaf or p_amount not between 1 and 2147483647 or p_request is null or p_method is null or p_method not in ('cash','bank','mtn_momo','orange_money','card') or length(r) not between 4 and 160 then raise exception 'INVALID_DEPOSIT_PAYMENT';end if;
 if exists(select 1 from public.zp_container_finance where event_id=e.id) then raise exception 'DEPOSIT_EVENT_ALREADY_RECORDED';end if;
 k:=case when e.kind='issued' then 'deposit' else 'refund' end;
 d:=case when (a.supplier_id is null and k='deposit') or (a.supplier_id is not null and k='refund') then 'in' else 'out' end;
 select coalesce(sum(case when kind='deposit' then amount_xaf else -amount_xaf end),0) into balance from public.zp_container_finance where account_id=a.id and org_id=m.org_id and site_id=p_site;
 if k='refund' and p_amount>balance then raise exception 'DEPOSIT_REFUND_EXCEEDS_BALANCE';end if;
 if exists(select 1 from public.zp_container_finance where org_id=m.org_id and method=p_method and reference=r) then raise exception 'DEPOSIT_REFERENCE_USED';end if;
 insert into public.zp_container_finance(org_id,site_id,account_id,event_id,member_id,request_id,kind,direction,amount_xaf,method,reference)
 values(m.org_id,p_site,a.id,e.id,m.id,p_request,k,d,p_amount,p_method,r) returning id into i;return i;
end $$;
create function public.zp_container_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('accounts',coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'label',x.label,'counterparty',coalesce(s.name,c.display_name),'side',case when x.supplier_id is null then 'customer' else 'supplier' end,'outstanding',x.outstanding,'unit_deposit_xaf',x.unit_deposit_xaf,'reference_exposure_xaf',x.outstanding::bigint*x.unit_deposit_xaf,'deposit_balance_xaf',(select coalesce(sum(case when f.kind='deposit' then f.amount_xaf else -f.amount_xaf end),0) from public.zp_container_finance f where f.account_id=x.id and f.org_id=m.org_id and f.site_id=p_site))) from public.zp_container_accounts x left join public.zp_suppliers s on s.id=x.supplier_id left join public.zp_customers c on c.id=x.customer_id where x.org_id=m.org_id and x.site_id=p_site),'[]'::jsonb),'events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at desc) from (select id,account_id,kind,qty,reason,unit_deposit_xaf,created_at from public.zp_container_events where org_id=m.org_id and site_id=p_site order by created_at desc limit 200)e),'[]'::jsonb),'finance',coalesce((select jsonb_agg(to_jsonb(f) order by f.created_at desc) from (select id,account_id,event_id,kind,direction,amount_xaf,method,reference,created_at from public.zp_container_finance where org_id=m.org_id and site_id=p_site order by created_at desc limit 200)f),'[]'::jsonb),'suppliers',coalesce((select jsonb_agg(jsonb_build_object('id',id,'name',name)) from public.zp_suppliers where org_id=m.org_id and site_id=p_site),'[]'::jsonb),'customers',coalesce((select jsonb_agg(jsonb_build_object('id',id,'name',display_name)) from public.zp_customers where org_id=m.org_id),'[]'::jsonb));end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_container_accounts','zp_container_events','zp_container_finance'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_container_account','zp_container_move','zp_container_snapshot','zp_container_finance_record') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/pilotage.sql
-- Read-only scoped recorded metrics. No external AI calls, no autonomous mutations.

create function public.zp_pilotage(p_access text,p_site uuid,p_start date,p_end date) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;today date:=(now() at time zone 'Africa/Douala')::date;lo timestamptz;hi timestamptz;revenue bigint;cost bigint;unknown_count bigint;receipt_count bigint;history jsonb;first_day date;expense bigint;low_count bigint;late_count bigint;feedback_count bigint;feedback_avg numeric;variance bigint;post_metrics jsonb;begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_start is null or p_end is null or p_start>p_end or p_end>today or p_end-p_start>365 then raise exception 'INVALID_PERIOD';end if;
 lo:=p_start::timestamp at time zone 'Africa/Douala';hi:=(p_end+1)::timestamp at time zone 'Africa/Douala';
 select coalesce(sum(r.amount_xaf),0),count(*) into revenue,receipt_count from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;
 select count(*) into unknown_count from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi and exists(select 1 from public.zp_order_lines l left join public.zp_sale_costs c on c.receipt_id=r.id and c.item_id=l.item_id where l.order_id=r.order_id and c.cost_xaf is null);
 if receipt_count>0 and unknown_count=0 then select coalesce(sum(c.cost_xaf),0) into cost from public.zp_sale_costs c join public.zp_cash_receipts r on r.id=c.receipt_id where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;end if;
 select coalesce(sum(amount_xaf),0) into expense from public.zp_expenses where org_id=m.org_id and site_id=p_site and expense_date between p_start and p_end;
 select count(*) into low_count from public.zp_ingredients i where i.org_id=m.org_id and i.site_id=p_site and i.reorder_milli>=coalesce((select sum(l.remaining_milli) from public.zp_ingredient_lots l where l.ingredient_id=i.id and (l.expires_on is null or l.expires_on>=today)),0);
 select count(*) into late_count from public.zp_orders o where o.org_id=m.org_id and o.site_id=p_site and o.status not in ('served','cancelled') and o.guest_served_at is null and o.promised_at<now();
 select count(*),round(avg(rating),2) into feedback_count,feedback_avg from public.zp_feedback where org_id=m.org_id and site_id=p_site and created_at>=lo and created_at<hi;
 select coalesce(sum(abs(counted_xaf-expected_xaf)),0) into variance from public.zp_cash_sessions where org_id=m.org_id and site_id=p_site and closed_at>=lo and closed_at<hi;
 select min((created_at at time zone 'Africa/Douala')::date) into first_day from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site;
 select coalesce(jsonb_agg(jsonb_build_object('day',x.receipt_day,'recorded_xaf',x.amount) order by x.receipt_day),'[]'::jsonb) into history from (select (created_at at time zone 'Africa/Douala')::date as receipt_day,sum(amount_xaf) as amount from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and created_at>=((today-28)::timestamp at time zone 'Africa/Douala') and created_at<(today::timestamp at time zone 'Africa/Douala') group by 1)x;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.post),'[]'::jsonb) into post_metrics from (select l.post,sum(l.qty) portions,sum(l.qty::bigint*l.unit_xaf) recorded_xaf from public.zp_cash_receipts r join public.zp_order_lines l on l.order_id=r.order_id where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi group by l.post)x;
 return jsonb_build_object('start',p_start,'end',p_end,'as_of',now(),'today',today,'first_recorded_sale_day',first_day,'recorded_xaf',revenue,'receipts',receipt_count,'uncosted_receipts',unknown_count,'known_cost_xaf',cost,'gross_margin_xaf',case when cost is not null then revenue-cost else null end,'expenses_xaf',expense,'current_low_stock',low_count,'current_late_orders',late_count,'feedback_count',feedback_count,'feedback_average',feedback_avg,'absolute_cash_variance_xaf',variance,'history_28',history,'posts',post_metrics);
end $$;
revoke all on function public.zp_pilotage(text,uuid,date,date) from public,anon,authenticated;
grant execute on function public.zp_pilotage(text,uuid,date,date) to service_role;

-- Source docs/apps/zipple/n2-n5/bulk1-boundary.sql
-- Bulk 1: harden existing boundaries, reuse N1 rate-window table and service-only RPC convention.
-- Public opening limit is technical abuse protection, not a commercial quota.

create function public.zp_guest_open_guard(p_qr_hash text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare sid uuid;allowed boolean;begin
 select x.id into sid from public.zp_table_sessions x join public.zp_tables t on t.id=x.table_id and t.org_id=x.org_id and t.site_id=x.site_id join public.zp_sites s on s.id=x.site_id and s.org_id=x.org_id join public.zp_organizations o on o.id=x.org_id where t.qr_hash=p_qr_hash and x.closed_at is null and s.active and o.active and public.zp_operational_plan(x.org_id) is not null;
 if sid is null then return false;end if;
 insert into public.zp_rate_windows as w(bucket,window_start,attempts) values('ZIPPLE:guest-open:'||sid::text,now(),1)
 on conflict(bucket) do update set window_start=case when w.window_start<=now()-interval '5 minutes' then now() else w.window_start end,
 attempts=case when w.window_start<=now()-interval '5 minutes' then 1 else least(w.attempts+1,1000000) end returning attempts<=60 into allowed;
 return allowed;end $$;
revoke all on function public.zp_guest_open_guard(text) from public,anon,authenticated;
grant execute on function public.zp_guest_open_guard(text) to service_role;
-- Existing cancellation must not restore availability after a guest has attested service.
create or replace function public.zp_cancel_unprepared_order(p_access text,p_site uuid,p_order uuid,p_reason text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') or length(trim(coalesce(p_reason,''))) not between 5 and 500 then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;if o.id is null then raise exception 'DENIED';end if;
 if o.status='cancelled' then return false;end if;
 if o.status<>'received' or o.guest_served_at is not null or exists(select 1 from public.zp_cash_receipts where order_id=p_order) then raise exception 'CANCELLATION_REQUIRES_REVIEW';end if;
 update public.zp_menu_items i set available_qty=i.available_qty+l.qty from public.zp_order_lines l where l.order_id=p_order and l.item_id=i.id and i.org_id=m.org_id and i.site_id=p_site;
 update public.zp_orders set status='cancelled' where id=p_order;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(p_order,m.org_id,p_site,m.id,'cancel',jsonb_build_object('reason',trim(p_reason)));return true;end $$;
revoke all on function public.zp_cancel_unprepared_order(text,uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.zp_cancel_unprepared_order(text,uuid,uuid,text) to service_role;

-- Source docs/apps/zipple/n2-n5/bulk2-core.sql
-- Candidate: adapted NAXA reservation-slot lock and strict state transitions; N1 scope and NS stock guard.

create table public.zp_zones(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,name text not null check(length(trim(name)) between 1 and 80),unique(site_id,name),unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id));
alter table public.zp_tables add column kind text not null default 'table' check(kind in ('table','pickup')),add column zone_id uuid,add column seats int not null default 4 check(seats between 1 and 100),add foreign key(zone_id,org_id,site_id) references public.zp_zones(id,org_id,site_id);
create table public.zp_reservations(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,table_id uuid not null,member_id uuid not null,request_id uuid not null,guest_name text not null check(length(trim(guest_name)) between 1 and 160),party_size int not null check(party_size between 1 and 100),starts_at timestamptz not null,ends_at timestamptz not null,check(ends_at>starts_at),state text not null default 'booked' check(state in ('booked','seated','completed','cancelled','expired')),session_id uuid,unique(member_id,request_id),foreign key(table_id,org_id,site_id) references public.zp_tables(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(session_id,org_id,site_id) references public.zp_table_sessions(id,org_id,site_id));
create table public.zp_waitlist(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,request_id uuid not null,guest_name text not null check(length(trim(guest_name)) between 1 and 160),party_size int not null check(party_size between 1 and 100),state text not null default 'waiting' check(state in ('waiting','seated','completed','cancelled')),session_id uuid,created_at timestamptz not null default now(),unique(member_id,request_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(session_id,org_id,site_id) references public.zp_table_sessions(id,org_id,site_id));
create table public.zp_station_grants(org_id uuid not null,site_id uuid not null,member_id uuid not null,post text not null check(post in ('kitchen','bar','snack')),granted_by uuid not null,granted_at timestamptz not null default now(),primary key(site_id,member_id,post),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(granted_by,org_id) references public.zp_members(id,org_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id));
create table public.zp_station_grant_events(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,post text not null,enabled boolean not null,actor_id uuid not null,created_at timestamptz not null default now(),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(actor_id,org_id) references public.zp_members(id,org_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id));
create table public.zp_feedback_posts(order_id uuid not null,org_id uuid not null,site_id uuid not null,post text not null check(post in ('kitchen','bar','snack','service','counter','cash') or post ~ '^sub:[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'),rating int not null check(rating between 1 and 5),created_at timestamptz not null default now(),primary key(order_id,post),foreign key(order_id,org_id,site_id) references public.zp_orders(id,org_id,site_id));
create table public.zp_catalog_events(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,item_id uuid not null,member_id uuid not null,before_value jsonb not null,after_value jsonb not null,created_at timestamptz not null default now(),foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));

-- Configurable preparation subdivisions. Canonical post remains the parent for ERP, formulas and reporting.
create table public.zp_substations(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,
 post text not null check(post in ('kitchen','bar','snack')),label text not null check(length(trim(label)) between 2 and 80),
 parallel_slots int not null check(parallel_slots between 1 and 100),
 unique(site_id,post,label),unique(id,org_id,site_id),unique(id,org_id,site_id,post),
 foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id));
create table public.zp_substation_grants(
 org_id uuid not null,site_id uuid not null,substation_id uuid not null,member_id uuid not null,granted_by uuid not null,
 primary key(substation_id,member_id),
 foreign key(substation_id,org_id,site_id) references public.zp_substations(id,org_id,site_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(granted_by,org_id) references public.zp_members(id,org_id));
create table public.zp_substation_events(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,actor_id uuid not null,
 action text not null check(action in ('configure','assign','grant')),payload jsonb not null,created_at timestamptz not null default now(),
 foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(actor_id,org_id) references public.zp_members(id,org_id));
alter table public.zp_menu_items add column substation_id uuid,add foreign key(substation_id,org_id,site_id,post) references public.zp_substations(id,org_id,site_id,post);
alter table public.zp_order_lines add column substation_id uuid,add foreign key(substation_id,org_id,site_id,post) references public.zp_substations(id,org_id,site_id,post);
create function public.zp_can_prepare(p_member uuid,p_site uuid,p_post text,p_substation uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $zp_sub$
 select exists(select 1 from public.zp_members m join public.zp_site_scopes sc on sc.member_id=m.id and sc.org_id=m.org_id
 where m.id=p_member and sc.site_id=p_site and m.active and not m.reset_pending and
 (m.role_code in ('promoteur','manager') or (m.role_code='staff' and
 (exists(select 1 from public.zp_station_grants g where g.org_id=m.org_id and g.site_id=p_site and g.member_id=m.id and g.post=p_post)
 or exists(select 1 from public.zp_substation_grants g join public.zp_substations s on s.id=g.substation_id and s.org_id=g.org_id and s.site_id=g.site_id
 where g.org_id=m.org_id and g.site_id=p_site and g.member_id=m.id and s.id=p_substation and s.post=p_post)))));
$zp_sub$;
create function public.zp_substation_configure(p_access text,p_site uuid,p_post text,p_label text,p_slots int) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $zp_sub$
declare m public.zp_members;i uuid;begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_label is null or length(trim(p_label)) not between 2 and 80 or p_slots is null or p_slots not between 1 and 100 then raise exception 'INVALID_SUBSTATION';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 if not exists(select 1 from public.zp_site_modes s where s.site_id=p_site and s.org_id=m.org_id and ((s.space='restaurant' and (p_post='kitchen' or (p_post='bar' and s.bar_enabled))) or (s.space='snack_bar' and p_post='snack'))) then raise exception 'POST_DENIED';end if;
 insert into public.zp_substations(org_id,site_id,post,label,parallel_slots) values(m.org_id,p_site,p_post,trim(p_label),p_slots)
 on conflict(site_id,post,label) do update set parallel_slots=excluded.parallel_slots returning id into i;
 insert into public.zp_substation_events(org_id,site_id,actor_id,action,payload) values(m.org_id,p_site,m.id,'configure',jsonb_build_object('id',i,'post',p_post,'label',trim(p_label),'slots',p_slots));
 return i;end $zp_sub$;
create function public.zp_substation_assign(p_access text,p_site uuid,p_item uuid,p_substation uuid) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $zp_sub$
declare m public.zp_members;x public.zp_menu_items;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 select * into x from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site for update;
 if x.id is null or (p_substation is not null and not exists(select 1 from public.zp_substations where id=p_substation and org_id=m.org_id and site_id=p_site and post=x.post)) then raise exception 'DENIED';end if;
 if x.substation_id is not distinct from p_substation then return true;end if;
 update public.zp_menu_items set substation_id=p_substation where id=p_item;
 insert into public.zp_substation_events(org_id,site_id,actor_id,action,payload) values(m.org_id,p_site,m.id,'assign',jsonb_build_object('item_id',p_item,'before',x.substation_id,'after',p_substation));return true;end $zp_sub$;
create function public.zp_substation_grant(p_access text,p_site uuid,p_member uuid,p_substation uuid,p_enabled boolean) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $zp_sub$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);
 if m.role_code<>'promoteur' or public.zp_paid_plan(m.org_id)<>'PREMIUM' or p_enabled is null or not exists(select 1 from public.zp_substations where id=p_substation and org_id=m.org_id and site_id=p_site) or not exists(select 1 from public.zp_members x join public.zp_site_scopes sc on sc.member_id=x.id and sc.org_id=x.org_id where x.id=p_member and x.org_id=m.org_id and x.active and x.role_code='staff' and sc.site_id=p_site) then raise exception 'DENIED';end if;
 if p_enabled then insert into public.zp_substation_grants values(m.org_id,p_site,p_substation,p_member,m.id) on conflict do nothing;
 else delete from public.zp_substation_grants where substation_id=p_substation and member_id=p_member and org_id=m.org_id and site_id=p_site;end if;
 insert into public.zp_substation_events(org_id,site_id,actor_id,action,payload) values(m.org_id,p_site,m.id,'grant',jsonb_build_object('substation_id',p_substation,'member_id',p_member,'enabled',p_enabled));return true;end $zp_sub$;
create function public.zp_substation_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $zp_sub$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('stations',coalesce((select jsonb_agg(jsonb_build_object('id',id,'post',post,'label',label,'parallel_slots',parallel_slots) order by post,label) from public.zp_substations where org_id=m.org_id and site_id=p_site),'[]'::jsonb),
 'items',coalesce((select jsonb_agg(jsonb_build_object('id',id,'name',name,'post',post,'substation_id',substation_id) order by name) from public.zp_menu_items where org_id=m.org_id and site_id=p_site),'[]'::jsonb),
 'staff',case when m.role_code='promoteur' then coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'login',x.login_id,'stations',coalesce((select jsonb_agg(g.substation_id) from public.zp_substation_grants g where g.org_id=m.org_id and g.site_id=p_site and g.member_id=x.id),'[]'::jsonb))) from public.zp_members x join public.zp_site_scopes sc on sc.member_id=x.id and sc.org_id=x.org_id where x.org_id=m.org_id and sc.site_id=p_site and x.role_code='staff' and x.active),'[]'::jsonb) else '[]'::jsonb end);end $zp_sub$;
create function public.zp_capture_substation() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $zp_sub$
begin select i.substation_id into new.substation_id from public.zp_menu_items i where i.id=new.item_id and i.org_id=new.org_id and i.site_id=new.site_id and i.post=new.post;return new;end $zp_sub$;
create trigger zp_capture_substation_trigger before insert on public.zp_order_lines for each row execute function public.zp_capture_substation();
do $zp_sub$ declare t text;f record;begin
 foreach t in array array['zp_substations','zp_substation_grants','zp_substation_events'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_can_prepare','zp_substation_configure','zp_substation_assign','zp_substation_grant','zp_substation_snapshot','zp_capture_substation') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $zp_sub$;

create function public.zp_zone_add(p_access text,p_site uuid,p_name text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);insert into public.zp_zones(org_id,site_id,name) values(m.org_id,p_site,trim(p_name)) returning id into i;return i;end $$;
create function public.zp_table_config(p_access text,p_site uuid,p_table uuid,p_zone uuid,p_seats int) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_tables where id=p_table and org_id=m.org_id and site_id=p_site for update;if not found then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_reservations where table_id=p_table and state='booked' and ends_at>now() and party_size>p_seats) then raise exception 'RESERVATION_CAPACITY';end if;
 if p_zone is not null and not exists(select 1 from public.zp_zones where id=p_zone and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 update public.zp_tables set zone_id=p_zone,seats=p_seats where id=p_table;return true;end $$;
create function public.zp_reserve_table(p_access text,p_site uuid,p_table uuid,p_request uuid,p_name text,p_party int,p_start timestamptz,p_end timestamptz) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;t public.zp_tables;x public.zp_reservations;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 if not exists(select 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id and space='restaurant') then raise exception 'CHANNEL_DENIED';end if;
 select * into t from public.zp_tables where id=p_table and org_id=m.org_id and site_id=p_site for update;if t.id is null then raise exception 'DENIED';end if;
 select * into x from public.zp_reservations where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.table_id,x.guest_name,x.party_size,x.starts_at,x.ends_at) is distinct from (p_site,p_table,trim(p_name),p_party,p_start,p_end) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 if p_party is null or p_party not between 1 and t.seats or p_start is null or p_end is null or p_start<now() or p_end<=p_start or p_end-p_start>interval '12 hours' then raise exception 'RESERVATION_CAPACITY';end if;
 if exists(select 1 from public.zp_reservations where table_id=t.id and state in ('booked','seated') and starts_at<p_end and ends_at>p_start) then raise exception 'RESERVATION_OVERLAP';end if;
 insert into public.zp_reservations(org_id,site_id,table_id,member_id,request_id,guest_name,party_size,starts_at,ends_at) values(m.org_id,p_site,t.id,m.id,p_request,trim(p_name),p_party,p_start,p_end) returning id into i;return i;end $$;
create function public.zp_reservation_transition(p_access text,p_site uuid,p_reservation uuid,p_next text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_reservations;t uuid;s uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 select table_id into t from public.zp_reservations where id=p_reservation and org_id=m.org_id and site_id=p_site;if t is null then raise exception 'DENIED';end if;
 perform 1 from public.zp_tables where id=t for update;
 select * into x from public.zp_reservations where id=p_reservation for update;
 if x.state=p_next then return x.state;end if;if x.state<>'booked' then raise exception 'INVALID_TRANSITION';end if;
 if p_next='seated' then
 if now()<x.starts_at-interval '30 minutes' or now()>=x.ends_at or exists(select 1 from public.zp_table_sessions where table_id=t and closed_at is null) or exists(select 1 from public.zp_reservations where table_id=t and id<>x.id and state='booked' and starts_at<=now() and ends_at>now()) then raise exception 'RESERVATION_UNAVAILABLE';end if;
 update public.zp_reservations set state='seated' where id=x.id;
 s:=public.zp_open_table(p_access,p_site,t);
 elsif p_next='expired' then if now()<x.ends_at then raise exception 'INVALID_TRANSITION';end if;
 elsif p_next<>'cancelled' or p_next is null then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_reservations set state=p_next,session_id=s where id=x.id;return p_next;end $$;
create function public.zp_catalog_update(p_access text,p_site uuid,p_item uuid,p_category text,p_subcategory text,p_description text,p_variant text,p_kind text,p_minutes int,p_low int,p_active boolean,p_from time,p_until time) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_menu_items;y public.zp_menu_items;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if (p_from is null)<>(p_until is null) or (p_from is not null and p_from=p_until) then raise exception 'INVALID_WINDOW';end if;
 update public.zp_menu_items set category=trim(p_category),subcategory=trim(p_subcategory),description=trim(p_description),variant=trim(p_variant),kind=p_kind,prep_minutes=p_minutes,low_threshold=p_low,active=p_active,available_from=p_from,available_until=p_until where id=x.id returning * into y;
 insert into public.zp_catalog_events(org_id,site_id,item_id,member_id,before_value,after_value) values(m.org_id,p_site,x.id,m.id,to_jsonb(x),to_jsonb(y));return true;end $$;
create function public.zp_station_grant(p_access text,p_site uuid,p_member uuid,p_post text,p_enabled boolean) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);
 if m.role_code<>'promoteur' or public.zp_paid_plan(m.org_id)<>'PREMIUM' or p_enabled is null then raise exception 'DENIED';end if;
 if not exists(select 1 from public.zp_members x join public.zp_site_scopes sc on sc.member_id=x.id and sc.org_id=x.org_id where x.id=p_member and x.org_id=m.org_id and x.active and x.role_code='staff' and sc.site_id=p_site) then raise exception 'DENIED';end if;
 if not exists(select 1 from public.zp_site_modes s where s.site_id=p_site and ((s.space='restaurant' and (p_post='kitchen' or (p_post='bar' and s.bar_enabled))) or (s.space='snack_bar' and p_post='snack'))) then raise exception 'POST_DENIED';end if;
 if p_enabled then insert into public.zp_station_grants(org_id,site_id,member_id,post,granted_by) values(m.org_id,p_site,p_member,p_post,m.id) on conflict do nothing;else delete from public.zp_station_grants where site_id=p_site and member_id=p_member and post=p_post;end if;
 insert into public.zp_station_grant_events(org_id,site_id,member_id,post,enabled,actor_id) values(m.org_id,p_site,p_member,p_post,p_enabled,m.id);return true;end $$;
create function public.zp_station_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);
 return jsonb_build_object('posts',coalesce((select jsonb_agg(post) from public.zp_station_grants where member_id=m.id and site_id=p_site),'[]'::jsonb),'lines',coalesce((select jsonb_agg(jsonb_build_object('order_id',o.id,'number',o.service_number,'item_id',l.item_id,'name',i.name,'qty',l.qty,'post',l.post,'state',l.state,'promised_at',o.promised_at)) from public.zp_order_lines l join public.zp_orders o on o.id=l.order_id join public.zp_menu_items i on i.id=l.item_id where l.org_id=m.org_id and l.site_id=p_site and o.status not in ('served','cancelled') and (m.role_code in ('promoteur','manager') or exists(select 1 from public.zp_station_grants g where g.member_id=m.id and g.site_id=p_site and g.post=l.post))),'[]'::jsonb),'items',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'post',i.post,'active',i.active,'available_qty',i.available_qty)) from public.zp_menu_items i where i.org_id=m.org_id and i.site_id=p_site and (m.role_code in ('promoteur','manager') or exists(select 1 from public.zp_station_grants g where g.member_id=m.id and g.site_id=p_site and g.post=i.post))),'[]'::jsonb));end $$;
create function public.zp_station_availability(p_access text,p_site uuid,p_item uuid,p_active boolean) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_menu_items;y public.zp_menu_items;begin m:=public.zp_business_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site for update;if x.id is null or p_active is null or (m.role_code not in ('promoteur','manager') and not public.zp_can_prepare(m.id,p_site,x.post,x.substation_id)) then raise exception 'DENIED';end if;
 update public.zp_menu_items set active=p_active where id=x.id returning * into y;
 insert into public.zp_catalog_events(org_id,site_id,item_id,member_id,before_value,after_value) values(m.org_id,p_site,x.id,m.id,to_jsonb(x),to_jsonb(y));return true;end $$;
create function public.zp_guest_post_feedback(p_guest_hash text,p_order uuid,p_ratings jsonb) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare o public.zp_orders;r record;begin
 select x.* into o from public.zp_orders x join public.zp_guest_sessions g on g.id=x.guest_id join public.zp_table_sessions t on t.id=g.table_session_id join public.zp_sites s on s.id=x.site_id join public.zp_organizations org on org.id=x.org_id where x.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and t.closed_at is null and s.active and org.active and public.zp_operational_plan(x.org_id) is not null and x.status<>'cancelled' and (x.status='served' or x.guest_served_at is not null) for update of x;
 if o.id is null then raise exception 'DENIED';end if;
 if jsonb_typeof(p_ratings) is distinct from 'array' or jsonb_array_length(p_ratings) not between 1 and 100 then raise exception 'INVALID_RATINGS';end if;
 for r in select * from jsonb_to_recordset(p_ratings) as x(post text,rating int) loop
 if r.rating is null or r.rating not between 1 and 5 or r.post is null or not (exists(select 1 from public.zp_order_lines where order_id=o.id and (post=r.post or 'sub:'||substation_id::text=r.post)) or (r.post='service' and o.channel='table') or (r.post='counter' and o.channel in ('counter','takeaway')) or (r.post='cash' and (exists(select 1 from public.zp_cash_receipts cr where cr.order_id=o.id and cr.org_id=o.org_id and cr.site_id=o.site_id and cr.method<>'credit') or exists(select 1 from public.zp_credit_payments cp join public.zp_credit_sales cs on cs.id=cp.sale_id and cs.org_id=cp.org_id and cs.site_id=cp.site_id where cs.order_id=o.id and cs.org_id=o.org_id and cs.site_id=o.site_id)))) then raise exception 'POST_DENIED';end if;
 insert into public.zp_feedback_posts(order_id,org_id,site_id,post,rating) values(o.id,o.org_id,o.site_id,r.post,r.rating) on conflict do nothing;
 end loop;return true;end $$;
create function public.zp_table_bill(p_access text,p_site uuid,p_session uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 if not exists(select 1 from public.zp_table_sessions where id=p_session and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 return jsonb_build_object('total_xaf',(select coalesce(sum(total_xaf),0) from public.zp_orders where table_session_id=p_session and status<>'cancelled'),'unpaid_xaf',(select coalesce(sum(o.total_xaf),0) from public.zp_orders o where o.table_session_id=p_session and o.status<>'cancelled' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id)),'orders',coalesce((select jsonb_agg(jsonb_build_object('id',o.id,'number',o.service_number,'total_xaf',o.total_xaf,'status',o.status,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id)) order by o.service_number) from public.zp_orders o where o.table_session_id=p_session and o.status<>'cancelled'),'[]'::jsonb));end $$;
create function public.zp_pickup_create(p_access text,p_site uuid,p_label text,p_hash text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 if not exists(select 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id and space='snack_bar') then raise exception 'CHANNEL_DENIED';end if;
 insert into public.zp_tables(org_id,site_id,label,qr_hash,kind,seats) values(m.org_id,p_site,trim(p_label),p_hash,'pickup',1) returning id into i;return i;end $$;
create function public.zp_waitlist_add(p_access text,p_site uuid,p_request uuid,p_guest text,p_party int) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_waitlist;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 if not exists(select 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id and space='restaurant') then raise exception 'CHANNEL_DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_waitlist where member_id=m.id and request_id=p_request;if x.id is not null then if (x.site_id,x.guest_name,x.party_size) is distinct from (p_site,trim(p_guest),p_party) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 insert into public.zp_waitlist(org_id,site_id,member_id,request_id,guest_name,party_size) values(m.org_id,p_site,m.id,p_request,trim(p_guest),p_party) returning id into i;return i;end $$;
create function public.zp_waitlist_transition(p_access text,p_site uuid,p_wait uuid,p_next text,p_table uuid) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_waitlist;t public.zp_tables;s uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 if p_next='seated' then select * into t from public.zp_tables where id=p_table and org_id=m.org_id and site_id=p_site and kind='table' for update;if t.id is null then raise exception 'DENIED';end if;end if;
 select * into x from public.zp_waitlist where id=p_wait and org_id=m.org_id and site_id=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if x.state=p_next then return x.state;end if;if x.state<>'waiting' then raise exception 'INVALID_TRANSITION';end if;
 if p_next='seated' then
 if t.seats<x.party_size or exists(select 1 from public.zp_table_sessions where table_id=t.id and closed_at is null) then raise exception 'RESERVATION_UNAVAILABLE';end if;
 s:=public.zp_open_table(p_access,p_site,t.id);
 elsif p_next<>'cancelled' or p_next is null then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_waitlist set state=p_next,session_id=s where id=x.id;return p_next;end $$;
create function public.zp_complete_floor_session() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
begin if old.closed_at is null and new.closed_at is not null then update public.zp_reservations set state='completed' where session_id=new.id and state='seated';update public.zp_waitlist set state='completed' where session_id=new.id and state='seated';end if;return new;end $$;
create trigger zp_complete_floor_session after update of closed_at on public.zp_table_sessions for each row execute function public.zp_complete_floor_session();
create function public.zp_table_rotate_qr(p_access text,p_site uuid,p_table uuid,p_hash text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_tables where id=p_table and org_id=m.org_id and site_id=p_site for update;if not found then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_table_sessions where table_id=p_table and closed_at is null) then raise exception 'TABLE_MUST_BE_CLOSED';end if;
 update public.zp_tables set qr_hash=p_hash where id=p_table;return true;end $$;
create function public.zp_floor_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);return jsonb_build_object('staff',case when m.role_code='promoteur' then coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'login',x.login_id,'posts',coalesce((select jsonb_agg(g.post) from public.zp_station_grants g where g.site_id=p_site and g.member_id=x.id),'[]'::jsonb))) from public.zp_members x join public.zp_site_scopes sc on sc.member_id=x.id and sc.org_id=x.org_id where x.org_id=m.org_id and x.active and x.role_code='staff' and sc.site_id=p_site),'[]'::jsonb) else '[]'::jsonb end,'zones',coalesce((select jsonb_agg(jsonb_build_object('id',id,'name',name) order by name) from public.zp_zones where org_id=m.org_id and site_id=p_site),'[]'::jsonb),'tables',coalesce((select jsonb_agg(jsonb_build_object('id',id,'label',label,'zone_id',zone_id,'seats',seats,'kind',kind)) from public.zp_tables where org_id=m.org_id and site_id=p_site),'[]'::jsonb),'waitlist',coalesce((select jsonb_agg(to_jsonb(w) order by w.created_at) from (select id,guest_name,party_size,state,created_at from public.zp_waitlist where org_id=m.org_id and site_id=p_site and state='waiting' order by created_at limit 200)w),'[]'::jsonb),'reservations',coalesce((select jsonb_agg(to_jsonb(x) order by x.starts_at) from (select id,table_id,guest_name,party_size,starts_at,ends_at,state from public.zp_reservations where org_id=m.org_id and site_id=p_site and ends_at>now()-interval '7 days' order by starts_at limit 200)x),'[]'::jsonb));end $$;
-- Initial ETA is computed from the slowest parallel station (sum per station), bounded to 240 min.
create function public.zp_order_initial_eta() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
declare mins int;begin
 if new.initial_promised_at is null and new.total_xaf>0 then
 select least(240,greatest(1,coalesce(max(x.minutes),15)))::int into mins from (select sum(i.prep_minutes::bigint*l.qty) minutes from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=new.id group by l.post)x;
 new.initial_promised_at:=clock_timestamp()+make_interval(mins=>mins);new.promised_at:=new.initial_promised_at;
 end if;return new;end $$;
create trigger zp_initial_eta before update of total_xaf on public.zp_orders for each row execute function public.zp_order_initial_eta();
create or replace function public.zp_advance_line(p_access text,p_site uuid,p_order uuid,p_item uuid,p_next text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;current_state text;overall text;begin m:=public.zp_business_actor(p_access,p_site);
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;if o.id is null or o.status='cancelled' then raise exception 'DENIED';end if;
 select state into current_state from public.zp_order_lines where order_id=p_order and item_id=p_item;if current_state is null or (m.role_code not in ('promoteur','manager') and not exists(select 1 from public.zp_station_grants g join public.zp_order_lines l on l.post=g.post where g.site_id=p_site and g.member_id=m.id and l.order_id=p_order and l.item_id=p_item)) then raise exception 'DENIED';end if;
 if current_state=p_next then return o.status;end if;
 if not ((current_state='received' and p_next='preparing') or (current_state='preparing' and p_next='ready') or (current_state='ready' and p_next='served')) then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_order_lines set state=p_next where order_id=p_order and item_id=p_item;
 select case when bool_and(state='served') then 'served' when bool_and(state in ('ready','served')) then 'ready' when bool_and(state='received') then 'received' else 'preparing' end into overall from public.zp_order_lines where order_id=p_order;
 update public.zp_orders set status=overall,served_at=case when overall='served' then clock_timestamp() else served_at end where id=p_order;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(p_order,m.org_id,p_site,m.id,'line_state',jsonb_build_object('item_id',p_item,'state',p_next));return overall;end $$;

create or replace function public.zp_open_table(p_access text,p_site uuid,p_table uuid) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;s uuid;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 perform 1 from public.zp_tables where id=p_table and org_id=m.org_id and site_id=p_site for update;if not found then raise exception 'DENIED';end if;
 select id into s from public.zp_table_sessions where table_id=p_table and closed_at is null;if s is not null then return s;end if;
 if exists(select 1 from public.zp_reservations where table_id=p_table and state='booked' and starts_at<=now()+interval '30 minutes' and ends_at>now()) then raise exception 'RESERVATION_UNAVAILABLE';end if;
 insert into public.zp_table_sessions(table_id,org_id,site_id) values(p_table,m.org_id,p_site) returning id into s;return s;end $$;

do $$ declare t text;f record;begin
 foreach t in array array['zp_zones','zp_reservations','zp_catalog_events','zp_station_grants','zp_station_grant_events','zp_feedback_posts','zp_waitlist'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_zone_add','zp_table_config','zp_reserve_table','zp_reservation_transition','zp_catalog_update','zp_floor_snapshot','zp_order_initial_eta','zp_station_grant','zp_station_snapshot','zp_station_availability','zp_guest_post_feedback','zp_table_bill','zp_advance_line','zp_open_table','zp_table_rotate_qr','zp_pickup_create','zp_waitlist_add','zp_waitlist_transition','zp_complete_floor_session') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk2-formulas.sql
-- Bulk 2 composite formulas: priced commercial selections and actual station components.
-- Existing stock/cash/CMV contracts stay authoritative. No phantom formula stock.

alter table public.zp_order_lines add column line_total_xaf bigint not null default 0 check(line_total_xaf>=0),add column instructions jsonb not null default '[]'::jsonb;
alter table public.zp_orders add column commercial_lines jsonb not null default '[]'::jsonb;
create table public.zp_formula_components(org_id uuid not null,site_id uuid not null,formula_id uuid not null,component_id uuid not null,qty int not null check(qty between 1 and 100),primary key(formula_id,component_id),check(formula_id<>component_id),foreign key(formula_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),foreign key(component_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id));
create function public.zp_formula_define(p_access text,p_site uuid,p_formula uuid,p_components jsonb) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;v public.zp_menu_items;c record;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into v from public.zp_menu_items where id=p_formula and org_id=m.org_id and site_id=p_site for update;
 if v.id is null or v.kind<>'formula' or v.available_qty<>0 or exists(select 1 from public.zp_order_lines where item_id=v.id) or exists(select 1 from public.zp_recipe_components where item_id=v.id) or exists(select 1 from public.zp_formula_components where component_id=v.id) then raise exception 'FORMULA_REQUIRES_EMPTY_ITEM';end if;
 if exists(select 1 from public.zp_formula_components where formula_id=v.id) then raise exception 'FORMULA_VERSION_REQUIRED';end if;
 if jsonb_typeof(p_components) is distinct from 'array' or jsonb_array_length(p_components) not between 1 and 20 then raise exception 'INVALID_COMPONENTS';end if;
 for c in select * from jsonb_to_recordset(p_components) as x(component_id uuid,qty int) loop
 if c.component_id is null or c.qty is null or c.qty not between 1 and 100 or not exists(select 1 from public.zp_menu_items where id=c.component_id and org_id=m.org_id and site_id=p_site and kind<>'formula') then raise exception 'INVALID_COMPONENTS';end if;
 insert into public.zp_formula_components values(m.org_id,p_site,v.id,c.component_id,c.qty);
 end loop;return true;end $$;
create function public.zp_formula_stock_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
begin
 if exists(select 1 from public.zp_formula_components where formula_id=old.id) and (new.kind<>'formula' or new.available_qty<>0) then raise exception 'FORMULA_STOCK_MANAGED_BY_COMPONENTS';end if;
 if new.kind='formula' and exists(select 1 from public.zp_formula_components where component_id=old.id) then raise exception 'INVALID_COMPONENTS';end if;
 return new;end $$;
create trigger zp_formula_stock_guard before update on public.zp_menu_items for each row execute function public.zp_formula_stock_guard();
create function public.zp_sellable_qty(p_item uuid) returns int language sql stable security invoker set search_path=pg_catalog,public as $$
 select case when not i.active or not public.zp_item_in_window(i.available_from,i.available_until,now()) then 0
 when i.kind='formula' then coalesce((select min(case when c.active and public.zp_item_in_window(c.available_from,c.available_until,now()) then c.available_qty/f.qty else 0 end) from public.zp_formula_components f join public.zp_menu_items c on c.id=f.component_id where f.formula_id=i.id),0)
 else i.available_qty end from public.zp_menu_items i where i.id=p_item
$$;
create function public.zp_formula_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return coalesce((select jsonb_agg(jsonb_build_object('formula_id',formula_id,'component_id',component_id,'qty',qty)) from public.zp_formula_components where org_id=m.org_id and site_id=p_site),'[]'::jsonb);end $$;
create or replace function public.zp_create_order(p_access text,p_guest_hash text,p_site uuid,p_channel text,p_table_session uuid,p_request uuid,p_lines jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;g public.zp_guest_sessions;s public.zp_site_modes;org uuid;oid uuid;old public.zp_orders;line record;item public.zp_menu_items;total bigint:=0;body jsonb;commercial jsonb;guest_channel text;begin
 if (p_access is null)=(p_guest_hash is null) then raise exception 'DENIED';end if;
 if p_guest_hash is not null then
 select x.* into g from public.zp_guest_sessions x join public.zp_table_sessions ts on ts.id=x.table_session_id join public.zp_sites si on si.id=x.site_id join public.zp_organizations o on o.id=x.org_id where x.token_hash=p_guest_hash and x.expires_at>now() and ts.closed_at is null and si.active and o.active for update of ts;
 select case when t.kind='pickup' then 'counter' else 'table' end into guest_channel from public.zp_table_sessions ts join public.zp_tables t on t.id=ts.table_id where ts.id=g.table_session_id;
 if g.id is null or g.site_id<>p_site or p_channel is distinct from guest_channel or p_table_session is distinct from g.table_session_id then raise exception 'DENIED';end if;org:=g.org_id;
 else m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;org:=m.org_id;end if;
 if public.zp_operational_plan(org) is null then raise exception 'SUBSCRIPTION_REQUIRED';end if;
 select * into s from public.zp_site_modes where site_id=p_site and org_id=org;
 if s.site_id is null or p_channel is null or p_channel not in ('table','counter','takeaway','delivery') or p_channel='delivery' then raise exception 'CHANNEL_DENIED';end if;
 if p_channel='table' or g.id is not null then perform 1 from public.zp_table_sessions where id=p_table_session and org_id=org and site_id=p_site and closed_at is null for update;if not found then raise exception 'TABLE_CLOSED';end if;elsif p_table_session is not null then raise exception 'INVALID_TABLE';end if;
 if jsonb_typeof(p_lines) is distinct from 'array' or jsonb_array_length(p_lines) not between 1 and 50 then raise exception 'INVALID_LINES';end if;
 if exists(select 1 from jsonb_to_recordset(p_lines) as x(item_id uuid,qty int,note text) where x.item_id is null or x.qty is null or x.qty not between 1 and 1000 or length(coalesce(x.note,''))>500) then raise exception 'INVALID_QUANTITY';end if;
 -- Serializes duplicate submissions before stock changes, even for different requests.
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 body:=jsonb_build_object('site',p_site,'channel',p_channel,'table_session',p_table_session,'lines',p_lines);
 select * into old from public.zp_orders where request_id=p_request and ((m.id is not null and member_id=m.id) or (g.id is not null and guest_id=g.id));
 if old.id is not null then if old.request_body<>body then raise exception 'IDEMPOTENCY_CONFLICT';end if;return jsonb_build_object('id',old.id,'total_xaf',old.total_xaf,'status',old.status);end if;
 insert into public.zp_orders(org_id,site_id,member_id,guest_id,table_session_id,request_id,request_body,channel) values(org,p_site,m.id,g.id,p_table_session,p_request,body,p_channel) returning id into oid;
 -- Check commercial selections under the same site lock; each physical component is then deducted once.
 if exists(select 1 from jsonb_to_recordset(p_lines) as x(item_id uuid,qty int) left join public.zp_menu_items i on i.id=x.item_id and i.org_id=org and i.site_id=p_site where i.id is null or public.zp_sellable_qty(i.id)<x.qty) then raise exception 'ITEM_UNAVAILABLE';end if;
 select jsonb_agg(jsonb_build_object('item_id',i.id,'name',i.name,'qty',x.qty,'price_xaf',i.price_xaf,'note',coalesce(x.note,'')) order by q.ordinality),sum(x.qty::bigint*i.price_xaf) into commercial,total
 from jsonb_array_elements(p_lines) with ordinality as q(value,ordinality) cross join lateral jsonb_to_record(q.value) as x(item_id uuid,qty int,note text) join public.zp_menu_items i on i.id=x.item_id and i.org_id=org and i.site_id=p_site;
 for line in
 with requests as (select x.item_id,x.qty,x.note,q.ordinality,i.kind,i.price_xaf from jsonb_array_elements(p_lines) with ordinality as q(value,ordinality) cross join lateral jsonb_to_record(q.value) as x(item_id uuid,qty int,note text) join public.zp_menu_items i on i.id=x.item_id),
 expanded as (
 select r.ordinality,r.item_id,r.qty::bigint qty,r.qty::bigint*r.price_xaf allocation,coalesce(r.note,'') note from requests r where r.kind<>'formula'
 union all
 select z.ordinality,z.component_id,z.qty,z.allocation,z.note from (
 select r.ordinality,f.component_id,r.qty::bigint*f.qty qty,coalesce(r.note,'') note,
 (floor(r.qty::numeric*r.price_xaf*sum(f.qty::numeric*c.price_xaf) over(partition by r.ordinality order by f.component_id)/sum(f.qty::numeric*c.price_xaf) over(partition by r.ordinality))-
 floor(r.qty::numeric*r.price_xaf*(sum(f.qty::numeric*c.price_xaf) over(partition by r.ordinality order by f.component_id)-f.qty::numeric*c.price_xaf)/sum(f.qty::numeric*c.price_xaf) over(partition by r.ordinality)))::bigint allocation
 from requests r join public.zp_formula_components f on f.formula_id=r.item_id join public.zp_menu_items c on c.id=f.component_id where r.kind='formula')z
 )
 select item_id,sum(qty)::bigint qty,sum(allocation)::bigint allocation,coalesce(jsonb_agg(jsonb_build_object('qty',qty,'note',note)) filter(where note<>''),'[]'::jsonb) instructions from expanded group by item_id order by item_id
 loop
 if line.qty not between 1 and 100000 then raise exception 'INVALID_QUANTITY';end if;
 update public.zp_menu_items set available_qty=available_qty-line.qty::int where id=line.item_id and org_id=org and site_id=p_site and kind<>'formula' and active and public.zp_item_in_window(available_from,available_until,now()) and available_qty>=line.qty returning * into item;
 if not found then raise exception 'ITEM_UNAVAILABLE';end if;
 insert into public.zp_order_lines(order_id,org_id,site_id,item_id,qty,unit_xaf,post,line_total_xaf,instructions) values(oid,org,p_site,item.id,line.qty::int,item.price_xaf,item.post,line.allocation,line.instructions);
 end loop;
 if (select coalesce(sum(line_total_xaf),0) from public.zp_order_lines where order_id=oid)<>total then raise exception 'FORMULA_ALLOCATION_MISMATCH';end if;
 update public.zp_orders set total_xaf=total,commercial_lines=commercial where id=oid;
 return jsonb_build_object('id',oid,'total_xaf',total,'status','received');end $$;
create or replace function public.zp_guest_menu(p_guest_hash text) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select jsonb_build_object('site_id',g.site_id,'table_session_id',g.table_session_id,'site_name',s.name,'table_label',(select label from public.zp_tables where id=t.table_id),'channel',(select case when kind='pickup' then 'counter' else 'table' end from public.zp_tables where id=t.table_id),'menu',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'price_xaf',i.price_xaf,'available',public.zp_sellable_qty(i.id)>0,'low',public.zp_sellable_qty(i.id)>0 and public.zp_sellable_qty(i.id)<=i.low_threshold,'category',i.category,'subcategory',i.subcategory,'description',i.description,'variant',i.variant,'kind',i.kind,'components',coalesce((select jsonb_agg(jsonb_build_object('name',c.name,'qty',f.qty,'variant',c.variant)) from public.zp_formula_components f join public.zp_menu_items c on c.id=f.component_id where f.formula_id=i.id),'[]'::jsonb),'prep_minutes',i.prep_minutes,'post',i.post) order by i.name) from public.zp_menu_items i where i.site_id=g.site_id and i.org_id=g.org_id and i.active),'[]'::jsonb))
 from public.zp_guest_sessions g join public.zp_table_sessions t on t.id=g.table_session_id join public.zp_sites s on s.id=g.site_id join public.zp_organizations o on o.id=g.org_id where g.token_hash=p_guest_hash and g.expires_at>now() and t.closed_at is null and s.active and o.active and public.zp_operational_plan(g.org_id) is not null
$$;
create or replace function public.zp_business_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;mode jsonb;items jsonb;orders jsonb;tables jsonb;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 select to_jsonb(s) into mode from public.zp_site_modes s where s.site_id=p_site and s.org_id=m.org_id;
 select coalesce(jsonb_agg(to_jsonb(i)||jsonb_build_object('sellable_qty',public.zp_sellable_qty(i.id)) order by i.name),'[]'::jsonb) into items from public.zp_menu_items i where i.site_id=p_site and i.org_id=m.org_id;
 select coalesce(jsonb_agg(x.data),'[]'::jsonb) into orders from (select jsonb_build_object('id',o.id,'number',o.service_number,'table_session_id',o.table_session_id,'initial_promised_at',o.initial_promised_at,'channel',o.channel,'status',o.status,'total_xaf',o.total_xaf,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id),'promised_at',o.promised_at,'served_at',o.served_at,'created_at',o.created_at,'commercial_lines',o.commercial_lines,'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'post',l.post,'state',l.state,'line_total_xaf',l.line_total_xaf,'instructions',l.instructions)) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id)) data from public.zp_orders o where o.site_id=p_site and o.org_id=m.org_id order by o.created_at desc limit 100) x;
 select coalesce(jsonb_agg(jsonb_build_object('id',t.id,'label',t.label,'kind',t.kind,'session_id',(select id from public.zp_table_sessions s where s.table_id=t.id and s.closed_at is null))),'[]'::jsonb) into tables from public.zp_tables t where t.site_id=p_site and t.org_id=m.org_id;
 return jsonb_build_object('mode',mode,'items',items,'orders',orders,'tables',tables,'cash_session',(select jsonb_build_object('id',c.id,'opening_xaf',c.opening_xaf,'opened_at',c.opened_at) from public.zp_cash_sessions c where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null),'plan',public.zp_paid_plan(m.org_id),'server_now',now());end $$;
create or replace function public.zp_guest_order(p_guest_hash text,p_order uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select jsonb_build_object('id',o.id,'number',o.service_number,'channel',o.channel,'initial_promised_at',o.initial_promised_at,'commercial_lines',o.commercial_lines,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id),'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'unit_xaf',l.unit_xaf,'line_total_xaf',l.line_total_xaf,'post',l.post)) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id),'status',o.status,'total_xaf',o.total_xaf,'created_at',o.created_at,'promised_at',o.promised_at,'served_at',o.served_at,'guest_served_at',o.guest_served_at,'server_now',now(),'service_delta_seconds',case when o.guest_served_at is not null and o.promised_at is not null then extract(epoch from o.guest_served_at-o.promised_at)::bigint else null end) from public.zp_orders o join public.zp_guest_sessions g on g.id=o.guest_id join public.zp_table_sessions ts on ts.id=g.table_session_id join public.zp_sites si on si.id=o.site_id join public.zp_organizations org on org.id=o.org_id where o.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and ts.closed_at is null and si.active and org.active and public.zp_operational_plan(o.org_id) is not null
$$;
create or replace function public.zp_pilotage(p_access text,p_site uuid,p_start date,p_end date) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;today date:=(now() at time zone 'Africa/Douala')::date;lo timestamptz;hi timestamptz;revenue bigint;cost bigint;unknown_count bigint;receipt_count bigint;history jsonb;first_day date;expense bigint;low_count bigint;late_count bigint;feedback_count bigint;feedback_avg numeric;variance bigint;post_metrics jsonb;begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_start is null or p_end is null or p_start>p_end or p_end>today or p_end-p_start>365 then raise exception 'INVALID_PERIOD';end if;
 lo:=p_start::timestamp at time zone 'Africa/Douala';hi:=(p_end+1)::timestamp at time zone 'Africa/Douala';
 select coalesce(sum(r.amount_xaf),0),count(*) into revenue,receipt_count from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;
 select count(*) into unknown_count from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi and exists(select 1 from public.zp_order_lines l left join public.zp_sale_costs c on c.receipt_id=r.id and c.item_id=l.item_id where l.order_id=r.order_id and c.cost_xaf is null);
 if receipt_count>0 and unknown_count=0 then select coalesce(sum(c.cost_xaf),0) into cost from public.zp_sale_costs c join public.zp_cash_receipts r on r.id=c.receipt_id where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;end if;
 select coalesce(sum(amount_xaf),0) into expense from public.zp_expenses where org_id=m.org_id and site_id=p_site and expense_date between p_start and p_end;
 select count(*) into low_count from public.zp_ingredients i where i.org_id=m.org_id and i.site_id=p_site and i.reorder_milli>=coalesce((select sum(l.remaining_milli) from public.zp_ingredient_lots l where l.ingredient_id=i.id and (l.expires_on is null or l.expires_on>=today)),0);
 select count(*) into late_count from public.zp_orders o where o.org_id=m.org_id and o.site_id=p_site and o.status not in ('served','cancelled') and o.guest_served_at is null and o.promised_at<now();
 select count(*),round(avg(rating),2) into feedback_count,feedback_avg from public.zp_feedback where org_id=m.org_id and site_id=p_site and created_at>=lo and created_at<hi;
 select coalesce(sum(abs(counted_xaf-expected_xaf)),0) into variance from public.zp_cash_sessions where org_id=m.org_id and site_id=p_site and closed_at>=lo and closed_at<hi;
 select min((created_at at time zone 'Africa/Douala')::date) into first_day from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site;
 select coalesce(jsonb_agg(jsonb_build_object('day',x.receipt_day,'recorded_xaf',x.amount) order by x.receipt_day),'[]'::jsonb) into history from (select (created_at at time zone 'Africa/Douala')::date as receipt_day,sum(amount_xaf) as amount from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and created_at>=((today-28)::timestamp at time zone 'Africa/Douala') and created_at<(today::timestamp at time zone 'Africa/Douala') group by 1)x;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.post),'[]'::jsonb) into post_metrics from (select l.post,sum(l.qty) portions,sum(l.line_total_xaf) recorded_xaf from public.zp_cash_receipts r join public.zp_order_lines l on l.order_id=r.order_id where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi group by l.post)x;
 return jsonb_build_object('start',p_start,'end',p_end,'as_of',now(),'today',today,'first_recorded_sale_day',first_day,'recorded_xaf',revenue,'receipts',receipt_count,'uncosted_receipts',unknown_count,'known_cost_xaf',cost,'gross_margin_xaf',case when cost is not null then revenue-cost else null end,'expenses_xaf',expense,'current_low_stock',low_count,'current_late_orders',late_count,'feedback_count',feedback_count,'feedback_average',feedback_avg,'absolute_cash_variance_xaf',variance,'history_28',history,'posts',post_metrics);
end $$;

alter table public.zp_formula_components enable row level security;
revoke all on public.zp_formula_components from public,anon,authenticated;
grant select,insert,update,delete on public.zp_formula_components to service_role;
do $$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_formula_define','zp_formula_stock_guard','zp_sellable_qty','zp_formula_snapshot','zp_create_order','zp_guest_menu','zp_business_snapshot','zp_guest_order','zp_pilotage') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk2-group-pay.sql
-- Adapt NAXA caisse reservation atomic settlement to a group of whole served orders.
-- Each order keeps exactly one receipt and the existing actual sale-cost trigger.

create table public.zp_payment_groups(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,cash_id uuid not null,table_session_id uuid not null,member_id uuid not null,request_id uuid not null,order_ids uuid[] not null,method text not null check(method in ('cash','mtn_momo','orange_money','bank','card')),reference text,amount_xaf bigint not null check(amount_xaf>0),created_at timestamptz not null default now(),unique(member_id,request_id),unique(id,org_id,site_id),foreign key(cash_id,org_id,site_id) references public.zp_cash_sessions(id,org_id,site_id),foreign key(table_session_id,org_id,site_id) references public.zp_table_sessions(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_settlement_references(org_id uuid not null references public.zp_organizations(id),method text not null check(method in ('mtn_momo','orange_money','bank','card')),reference text not null check(length(trim(reference)) between 4 and 160),primary key(org_id,method,reference));
alter table public.zp_cash_receipts add column payment_group_id uuid,add foreign key(payment_group_id,org_id,site_id) references public.zp_payment_groups(id,org_id,site_id);
insert into public.zp_settlement_references select org_id,method,trim(reference) from public.zp_cash_receipts where method<>'cash' and reference is not null;
drop index public.zp_cash_reference_unique;
create unique index zp_cash_reference_unique on public.zp_cash_receipts(org_id,method,reference) where reference is not null and method<>'cash' and payment_group_id is null;
create function public.zp_record_group_sale(p_access text,p_site uuid,p_cash uuid,p_session uuid,p_orders uuid[],p_request uuid,p_method text,p_amount bigint,p_ref text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;g public.zp_payment_groups;c public.zp_cash_sessions;o record;ids uuid[];total bigint;gid uuid;begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_orders is null or cardinality(p_orders) not between 1 and 50 or p_method is null or p_method not in ('cash','mtn_momo','orange_money','bank','card') or p_amount is null or p_amount<=0 then raise exception 'INVALID_GROUP';end if;
 select array_agg(distinct x order by x) into ids from unnest(p_orders) x;
 if cardinality(ids)<>cardinality(p_orders) or array_position(ids,null) is not null then raise exception 'INVALID_GROUP';end if;
 p_ref:=case when p_method='cash' then null else trim(p_ref) end;
 if p_method<>'cash' and (p_ref is null or length(p_ref) not between 4 and 160) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into g from public.zp_payment_groups where member_id=m.id and request_id=p_request;
 if g.id is not null then if (g.site_id,g.cash_id,g.table_session_id,g.order_ids,g.method,g.amount_xaf,g.reference) is distinct from (p_site,p_cash,p_session,ids,p_method,p_amount,p_ref) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return g.id;end if;
 select * into c from public.zp_cash_sessions where id=p_cash and org_id=m.org_id and site_id=p_site for update;
 if c.id is null then raise exception 'DENIED';end if;if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 if not exists(select 1 from public.zp_table_sessions where id=p_session and org_id=m.org_id and site_id=p_site and closed_at is null) then raise exception 'DENIED';end if;
 perform 1 from public.zp_orders where id=any(ids) and org_id=m.org_id and site_id=p_site order by id for update;
 if (select count(*) from public.zp_orders where id=any(ids) and org_id=m.org_id and site_id=p_site and table_session_id=p_session and status='served' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=zp_orders.id))<>cardinality(ids) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 select sum(total_xaf) into total from public.zp_orders where id=any(ids);
 if p_amount is distinct from total then raise exception 'SALE_NOT_SETTLEABLE';end if;
 if p_method<>'cash' then insert into public.zp_settlement_references values(m.org_id,p_method,p_ref);end if;
 insert into public.zp_payment_groups(org_id,site_id,cash_id,table_session_id,member_id,request_id,order_ids,method,reference,amount_xaf) values(m.org_id,p_site,p_cash,p_session,m.id,p_request,ids,p_method,p_ref,p_amount) returning id into gid;
 for o in select id,total_xaf from public.zp_orders where id=any(ids) order by id loop
 insert into public.zp_cash_receipts(org_id,site_id,cash_id,order_id,member_id,request_id,method,amount_xaf,reference,payment_group_id) values(m.org_id,p_site,p_cash,o.id,m.id,gen_random_uuid(),p_method,o.total_xaf,p_ref,gid);
 end loop;return gid;end $$;
create or replace function public.zp_record_sale(p_access text,p_site uuid,p_cash uuid,p_order uuid,p_request uuid,p_method text,p_amount bigint,p_ref text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;o public.zp_orders;r public.zp_cash_receipts;rid uuid;begin
 m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 p_ref:=case when p_method='cash' then null else trim(p_ref) end;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into c from public.zp_cash_sessions where id=p_cash and site_id=p_site and org_id=m.org_id for update;if c.id is null then raise exception 'DENIED';end if;
 select * into r from public.zp_cash_receipts where member_id=m.id and request_id=p_request;
 if r.id is not null then if (r.cash_id,r.order_id,r.method,r.amount_xaf,r.reference) is distinct from (p_cash,p_order,p_method,p_amount,p_ref) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return r.id;end if;
 if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;
 if o.id is null or o.status<>'served' or p_amount is distinct from o.total_xaf or p_amount<=0 or (p_method<>'cash' and length(trim(coalesce(p_ref,'')))<4) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 if p_method<>'cash' then insert into public.zp_settlement_references values(m.org_id,p_method,p_ref);end if;
 insert into public.zp_cash_receipts(org_id,site_id,cash_id,order_id,member_id,request_id,method,amount_xaf,reference) values(m.org_id,p_site,c.id,o.id,m.id,p_request,p_method,p_amount,p_ref) returning id into rid;return rid;end $$;

do $$ declare t text;f record;begin
 foreach t in array array['zp_payment_groups','zp_settlement_references'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_record_group_sale','zp_record_sale') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/bulk2-choices-pricing.sql
-- Configurable formula substitutions and catalogue restrictions; all price decisions at server time.

alter table public.zp_menu_items add column sale_limit int check(sale_limit is null or sale_limit>=0),add column sale_limit_epoch uuid not null default gen_random_uuid(),add column sku text not null default '' check(length(sku)<=80),add column sale_unit text not null default 'portion' check(length(trim(sale_unit)) between 1 and 80);
alter table public.zp_order_lines add column sale_limit_epoch uuid;
create unique index zp_menu_sku_site_unique on public.zp_menu_items(site_id,lower(sku)) where sku<>'';
alter table public.zp_menu_items add column available_channels text[] not null default array['table','counter','takeaway']::text[] check(cardinality(available_channels) between 1 and 3 and available_channels <@ array['table','counter','takeaway']::text[]);
create table public.zp_category_controls(org_id uuid not null,site_id uuid not null,category text not null,active boolean not null,member_id uuid not null,updated_at timestamptz not null default now(),primary key(site_id,category),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_category_events(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,category text not null,active boolean not null,member_id uuid not null,created_at timestamptz not null default now(),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_price_rules(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,item_id uuid not null,member_id uuid not null,channel text not null check(channel in ('all','table','counter','takeaway')),price_xaf int not null check(price_xaf>0),starts_at timestamptz not null,ends_at timestamptz not null,reason text not null check(length(trim(reason)) between 5 and 500),check(ends_at>starts_at),foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_formula_groups(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,formula_id uuid not null,name text not null check(length(trim(name)) between 1 and 80),required boolean not null,qty int not null check(qty between 1 and 100),unique(id,org_id,site_id),unique(formula_id,name),foreign key(formula_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id));
create table public.zp_formula_options(group_id uuid not null,org_id uuid not null,site_id uuid not null,component_id uuid not null,delta_xaf int not null check(delta_xaf between -1000000 and 1000000),primary key(group_id,component_id),foreign key(group_id,org_id,site_id) references public.zp_formula_groups(id,org_id,site_id),foreign key(component_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id));
create function public.zp_current_price(p_item uuid,p_channel text) returns int language sql stable security invoker set search_path=pg_catalog,public as $$
 select coalesce((select r.price_xaf from public.zp_price_rules r where r.item_id=i.id and r.channel in ('all',p_channel) and r.starts_at<=now() and r.ends_at>now() order by (r.channel=p_channel) desc,r.starts_at desc limit 1),i.price_xaf) from public.zp_menu_items i where i.id=p_item
$$;
create function public.zp_item_open(p_item uuid,p_channel text) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $$
 select i.active and p_channel=any(i.available_channels) and public.zp_item_in_window(i.available_from,i.available_until,now()) and coalesce((select c.active from public.zp_category_controls c where c.site_id=i.site_id and c.category=i.category),true) from public.zp_menu_items i where i.id=p_item
$$;
create function public.zp_component_capacity(p_item uuid,p_channel text,p_qty int) returns int language sql stable security invoker set search_path=pg_catalog,public as $$
 select case when i.kind<>'formula' and public.zp_item_open(i.id,p_channel) then least(i.available_qty,coalesce(i.sale_limit,i.available_qty))/p_qty else 0 end from public.zp_menu_items i where i.id=p_item
$$;
create function public.zp_sellable_channel_qty(p_item uuid,p_channel text) returns int language sql stable security invoker set search_path=pg_catalog,public as $$
 select case when not public.zp_item_open(i.id,p_channel) then 0 when i.kind<>'formula' then least(i.available_qty,coalesce(i.sale_limit,i.available_qty)) else
 least(coalesce((select min(public.zp_component_capacity(f.component_id,p_channel,f.qty)) from public.zp_formula_components f where f.formula_id=i.id),0),
 coalesce((select min(coalesce((select max(public.zp_component_capacity(o.component_id,p_channel,g.qty)) from public.zp_formula_options o where o.group_id=g.id),0)) from public.zp_formula_groups g where g.formula_id=i.id and g.required),2147483647)) end
 from public.zp_menu_items i where i.id=p_item
$$;
create or replace function public.zp_sellable_qty(p_item uuid) returns int language sql stable security invoker set search_path=pg_catalog,public as $$
 select greatest(public.zp_sellable_channel_qty(p_item,'table'),public.zp_sellable_channel_qty(p_item,'counter'),public.zp_sellable_channel_qty(p_item,'takeaway'))
$$;
create function public.zp_category_set(p_access text,p_site uuid,p_category text,p_active boolean) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 if m.role_code not in ('promoteur','manager') and exists(select 1 from public.zp_menu_items i where i.site_id=p_site and i.org_id=m.org_id and i.category=p_category and not public.zp_can_prepare(m.id,p_site,i.post,i.substation_id)) then raise exception 'DENIED';end if;
 if p_active is null or not exists(select 1 from public.zp_menu_items where site_id=p_site and org_id=m.org_id and category=p_category) then raise exception 'DENIED';end if;
 insert into public.zp_category_controls values(m.org_id,p_site,p_category,p_active,m.id,now()) on conflict(site_id,category) do update set active=excluded.active,member_id=excluded.member_id,updated_at=excluded.updated_at;
 insert into public.zp_category_events(org_id,site_id,category,active,member_id) values(m.org_id,p_site,p_category,p_active,m.id);return true;end $$;
create function public.zp_catalog_channels(p_access text,p_site uuid,p_item uuid,p_channels text[]) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_menu_items;y public.zp_menu_items;begin m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if p_channels is null or cardinality(p_channels) not between 1 and 3 or not p_channels <@ array['table','counter','takeaway']::text[] or array_position(p_channels,null) is not null then raise exception 'CHANNEL_DENIED';end if;
 update public.zp_menu_items set available_channels=p_channels where id=x.id returning * into y;
 insert into public.zp_catalog_events(org_id,site_id,item_id,member_id,before_value,after_value) values(m.org_id,p_site,x.id,m.id,to_jsonb(x),to_jsonb(y));return true;end $$;
create function public.zp_price_schedule(p_access text,p_site uuid,p_item uuid,p_channel text,p_price int,p_start timestamptz,p_end timestamptz,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;st timestamptz:=coalesce(p_start,now());begin m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 if not exists(select 1 from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 if st<now()-interval '1 second' or p_end is null or p_end<=st or p_price is null or p_price<=0 or p_channel is null or p_channel not in ('all','table','counter','takeaway') then raise exception 'INVALID_PRICE_RULE';end if;
 if exists(select 1 from public.zp_price_rules where item_id=p_item and channel=p_channel and starts_at<p_end and ends_at>st) then raise exception 'PRICE_RULE_OVERLAP';end if;
 insert into public.zp_price_rules(org_id,site_id,item_id,member_id,channel,price_xaf,starts_at,ends_at,reason) values(m.org_id,p_site,p_item,m.id,p_channel,p_price,st,p_end,trim(p_reason)) returning id into i;return i;end $$;
create function public.zp_catalog_rules(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('categories',coalesce((select jsonb_agg(jsonb_build_object('category',x.category,'active',coalesce(c.active,true))) from (select distinct category from public.zp_menu_items where org_id=m.org_id and site_id=p_site)x left join public.zp_category_controls c on c.site_id=p_site and c.category=x.category),'[]'::jsonb),'prices',coalesce((select jsonb_agg(to_jsonb(r) order by r.starts_at desc) from (select id,item_id,channel,price_xaf,starts_at,ends_at,reason from public.zp_price_rules where org_id=m.org_id and site_id=p_site order by starts_at desc limit 200)r),'[]'::jsonb));end $$;
create function public.zp_formula_groups_define(p_access text,p_site uuid,p_formula uuid,p_groups jsonb) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;g record;o record;gid uuid;begin m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 if not exists(select 1 from public.zp_menu_items where id=p_formula and org_id=m.org_id and site_id=p_site and kind='formula' and not active) or not exists(select 1 from public.zp_formula_components where formula_id=p_formula) or exists(select 1 from public.zp_orders where org_id=m.org_id and site_id=p_site and commercial_lines @> jsonb_build_array(jsonb_build_object('item_id',p_formula))) or exists(select 1 from public.zp_formula_groups where formula_id=p_formula) then raise exception 'FORMULA_VERSION_REQUIRED';end if;
 if jsonb_typeof(p_groups) is distinct from 'array' or jsonb_array_length(p_groups) not between 1 and 10 then raise exception 'INVALID_COMPONENTS';end if;
 for g in select * from jsonb_to_recordset(p_groups) as x(name text,required boolean,qty int,options jsonb) loop
 if g.name is null or g.required is null or g.qty is null or g.qty not between 1 and 100 or jsonb_typeof(g.options) is distinct from 'array' or jsonb_array_length(g.options) not between 1 and 20 then raise exception 'INVALID_COMPONENTS';end if;
 insert into public.zp_formula_groups(org_id,site_id,formula_id,name,required,qty) values(m.org_id,p_site,p_formula,trim(g.name),g.required,g.qty) returning id into gid;
 for o in select * from jsonb_to_recordset(g.options) as y(component_id uuid,delta_xaf int) loop
 if o.component_id is null or o.delta_xaf is null or not exists(select 1 from public.zp_menu_items where id=o.component_id and org_id=m.org_id and site_id=p_site and kind<>'formula') or exists(select 1 from public.zp_formula_components where formula_id=p_formula and component_id=o.component_id) or exists(select 1 from public.zp_formula_options opt join public.zp_formula_groups grp on grp.id=opt.group_id where grp.formula_id=p_formula and opt.component_id=o.component_id) then raise exception 'INVALID_COMPONENTS';end if;
 insert into public.zp_formula_options values(gid,m.org_id,p_site,o.component_id,o.delta_xaf);
 end loop;end loop;return true;end $$;
create function public.zp_formula_groups_view(p_item uuid,p_channel text) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select coalesce(jsonb_agg(jsonb_build_object('id',g.id,'name',g.name,'required',g.required,'qty',g.qty,'options',coalesce((select jsonb_agg(jsonb_build_object('component_id',o.component_id,'name',i.name,'delta_xaf',o.delta_xaf,'available',public.zp_component_capacity(i.id,p_channel,g.qty)>0) order by i.name) from public.zp_formula_options o join public.zp_menu_items i on i.id=o.component_id where o.group_id=g.id),'[]'::jsonb)) order by g.name),'[]'::jsonb) from public.zp_formula_groups g where g.formula_id=p_item
$$;
create function public.zp_resolve_selection(p_item uuid,p_channel text,p_choices jsonb) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare i public.zp_menu_items;g public.zp_formula_groups;o record;choice_count int;chosen uuid;resolved jsonb:='[]';names jsonb:='[]';price bigint;begin
 select * into i from public.zp_menu_items where id=p_item;price:=public.zp_current_price(p_item,p_channel);p_choices:=coalesce(p_choices,'[]'::jsonb);
 if jsonb_typeof(p_choices) is distinct from 'array' or jsonb_array_length(p_choices)>10 then raise exception 'INVALID_FORMULA_CHOICES';end if;
 if i.kind<>'formula' then if jsonb_array_length(p_choices)<>0 then raise exception 'INVALID_FORMULA_CHOICES';end if;return jsonb_build_object('price_xaf',price,'components',jsonb_build_array(jsonb_build_object('item_id',p_item,'qty',1)),'choices',names);end if;
 if exists(select 1 from jsonb_to_recordset(p_choices) as x(group_id uuid,component_id uuid) where not exists(select 1 from public.zp_formula_groups fg where fg.id=x.group_id and fg.formula_id=p_item)) then raise exception 'INVALID_FORMULA_CHOICES';end if;
 select coalesce(jsonb_agg(jsonb_build_object('item_id',component_id,'qty',qty)),'[]'::jsonb) into resolved from public.zp_formula_components where formula_id=p_item;
 for g in select * from public.zp_formula_groups where formula_id=p_item order by id loop
 select count(*),min(x.component_id::text)::uuid into choice_count,chosen from jsonb_to_recordset(p_choices) as x(group_id uuid,component_id uuid) where x.group_id=g.id;
 if choice_count=0 and not g.required then continue;end if;
 if choice_count<>1 or chosen is null then raise exception 'INVALID_FORMULA_CHOICES';end if;
 select opt.*,c.name into o from public.zp_formula_options opt join public.zp_menu_items c on c.id=opt.component_id where opt.group_id=g.id and opt.component_id=chosen;
 if o.component_id is null or public.zp_component_capacity(chosen,p_channel,g.qty)<=0 then raise exception 'ITEM_UNAVAILABLE';end if;
 resolved:=resolved||jsonb_build_array(jsonb_build_object('item_id',chosen,'qty',g.qty));names:=names||jsonb_build_array(jsonb_build_object('group',g.name,'name',o.name,'delta_xaf',o.delta_xaf));price:=price+o.delta_xaf;
 end loop;
 if price not between 1 and 2147483647 then raise exception 'INVALID_PRICE_RULE';end if;
 return jsonb_build_object('price_xaf',price,'components',resolved,'choices',names);end $$;
create or replace function public.zp_formula_stock_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
begin
 if exists(select 1 from public.zp_formula_components where formula_id=old.id) and (new.kind<>'formula' or new.available_qty<>0) then raise exception 'FORMULA_STOCK_MANAGED_BY_COMPONENTS';end if;
 if new.kind='formula' and (exists(select 1 from public.zp_formula_components where component_id=old.id) or exists(select 1 from public.zp_formula_options where component_id=old.id)) then raise exception 'INVALID_COMPONENTS';end if;
 return new;end $$;
create or replace function public.zp_create_order(p_access text,p_guest_hash text,p_site uuid,p_channel text,p_table_session uuid,p_request uuid,p_lines jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;g public.zp_guest_sessions;s public.zp_site_modes;org uuid;oid uuid;old public.zp_orders;line record;item public.zp_menu_items;total bigint:=0;body jsonb;commercial jsonb:='[]';guest_channel text;selection jsonb;req record;begin
 if (p_access is null)=(p_guest_hash is null) then raise exception 'DENIED';end if;
 if p_guest_hash is not null then
 select x.* into g from public.zp_guest_sessions x join public.zp_table_sessions ts on ts.id=x.table_session_id join public.zp_sites si on si.id=x.site_id join public.zp_organizations o on o.id=x.org_id where x.token_hash=p_guest_hash and x.expires_at>now() and ts.closed_at is null and si.active and o.active for update of ts;
 select case when t.kind='pickup' then 'counter' else 'table' end into guest_channel from public.zp_table_sessions ts join public.zp_tables t on t.id=ts.table_id where ts.id=g.table_session_id;
 if g.id is null or g.site_id<>p_site or p_channel is distinct from guest_channel or p_table_session is distinct from g.table_session_id then raise exception 'DENIED';end if;org:=g.org_id;
 else m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;org:=m.org_id;end if;
 if public.zp_operational_plan(org) is null then raise exception 'SUBSCRIPTION_REQUIRED';end if;
 select * into s from public.zp_site_modes where site_id=p_site and org_id=org;
 if s.site_id is null or p_channel is null or p_channel not in ('table','counter','takeaway','delivery') or p_channel='delivery' then raise exception 'CHANNEL_DENIED';end if;
 if p_channel='table' or g.id is not null then perform 1 from public.zp_table_sessions where id=p_table_session and org_id=org and site_id=p_site and closed_at is null for update;if not found then raise exception 'TABLE_CLOSED';end if;elsif p_table_session is not null then raise exception 'INVALID_TABLE';end if;
 if jsonb_typeof(p_lines) is distinct from 'array' or jsonb_array_length(p_lines) not between 1 and 50 then raise exception 'INVALID_LINES';end if;
 if exists(select 1 from jsonb_to_recordset(p_lines) as x(item_id uuid,qty int,note text) where x.item_id is null or x.qty is null or x.qty not between 1 and 1000 or length(coalesce(x.note,''))>500) then raise exception 'INVALID_QUANTITY';end if;
 -- Serializes duplicate submissions before stock changes, even for different requests.
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 body:=jsonb_build_object('site',p_site,'channel',p_channel,'table_session',p_table_session,'lines',p_lines);
 select * into old from public.zp_orders where request_id=p_request and ((m.id is not null and member_id=m.id) or (g.id is not null and guest_id=g.id));
 if old.id is not null then if old.request_body<>body then raise exception 'IDEMPOTENCY_CONFLICT';end if;return jsonb_build_object('id',old.id,'total_xaf',old.total_xaf,'status',old.status);end if;
 insert into public.zp_orders(org_id,site_id,member_id,guest_id,table_session_id,request_id,request_body,channel) values(org,p_site,m.id,g.id,p_table_session,p_request,body,p_channel) returning id into oid;
 for req in select * from jsonb_to_recordset(p_lines) as x(item_id uuid,qty int,note text,choices jsonb) loop
 select * into item from public.zp_menu_items where id=req.item_id and org_id=org and site_id=p_site;
 if item.id is null or public.zp_sellable_channel_qty(item.id,p_channel)<req.qty then raise exception 'ITEM_UNAVAILABLE';end if;
 selection:=public.zp_resolve_selection(item.id,p_channel,req.choices);
 commercial:=commercial||jsonb_build_array(jsonb_build_object('item_id',item.id,'name',item.name,'qty',req.qty,'price_xaf',(selection->>'price_xaf')::bigint,'note',coalesce(req.note,''),'choices',selection->'choices','components',selection->'components'));
 total:=total+req.qty*(selection->>'price_xaf')::bigint;
 end loop;
 for line in
 with requests as (select x.*,q.ordinality from jsonb_array_elements(commercial) with ordinality as q(value,ordinality) cross join lateral jsonb_to_record(q.value) as x(item_id uuid,qty int,price_xaf bigint,note text,components jsonb)),
 weights as (select r.ordinality,c.item_id,r.qty::bigint*c.qty qty,r.qty::numeric*r.price_xaf price,coalesce(r.note,'') note,c.qty::numeric*public.zp_current_price(c.item_id,p_channel) weight from requests r cross join lateral jsonb_to_recordset(r.components) as c(item_id uuid,qty int)),
 expanded as (select w.*, (floor(price*sum(weight) over(partition by ordinality order by item_id)/sum(weight) over(partition by ordinality))-floor(price*(sum(weight) over(partition by ordinality order by item_id)-weight)/sum(weight) over(partition by ordinality)))::bigint allocation from weights w)
 select item_id,sum(qty)::bigint qty,sum(allocation)::bigint allocation,coalesce(jsonb_agg(jsonb_build_object('qty',qty,'note',note)) filter(where note<>''),'[]'::jsonb) instructions from expanded group by item_id order by item_id
 loop
 if line.qty not between 1 and 100000 then raise exception 'INVALID_QUANTITY';end if;
 update public.zp_menu_items set available_qty=available_qty-line.qty::int where id=line.item_id and org_id=org and site_id=p_site and kind<>'formula' and public.zp_item_open(id,p_channel) and available_qty>=line.qty returning * into item;
 if not found then raise exception 'ITEM_UNAVAILABLE';end if;
 insert into public.zp_order_lines(order_id,org_id,site_id,item_id,qty,unit_xaf,post,line_total_xaf,instructions) values(oid,org,p_site,item.id,line.qty::int,public.zp_current_price(item.id,p_channel),item.post,line.allocation,line.instructions);
 end loop;
 if (select coalesce(sum(line_total_xaf),0) from public.zp_order_lines where order_id=oid)<>total then raise exception 'FORMULA_ALLOCATION_MISMATCH';end if;
 update public.zp_orders set total_xaf=total,commercial_lines=commercial where id=oid;
 return jsonb_build_object('id',oid,'total_xaf',total,'status','received');end $$;
create or replace function public.zp_guest_menu(p_guest_hash text) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select jsonb_build_object('site_id',g.site_id,'table_session_id',g.table_session_id,'site_name',s.name,'space',(select space from public.zp_site_modes where site_id=g.site_id and org_id=g.org_id),'table_label',(select label from public.zp_tables where id=t.table_id),'channel',(select case when kind='pickup' then 'counter' else 'table' end from public.zp_tables where id=t.table_id),'menu',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'price_xaf',public.zp_current_price(i.id,(select case when kind='pickup' then 'counter' else 'table' end from public.zp_tables where id=t.table_id)),'groups',public.zp_formula_groups_view(i.id,(select case when kind='pickup' then 'counter' else 'table' end from public.zp_tables where id=t.table_id)),'available',public.zp_sellable_channel_qty(i.id,(select case when kind='pickup' then 'counter' else 'table' end from public.zp_tables where id=t.table_id))>0,'low',public.zp_sellable_channel_qty(i.id,(select case when kind='pickup' then 'counter' else 'table' end from public.zp_tables where id=t.table_id))>0 and public.zp_sellable_channel_qty(i.id,(select case when kind='pickup' then 'counter' else 'table' end from public.zp_tables where id=t.table_id))<=i.low_threshold,'category',i.category,'subcategory',i.subcategory,'description',i.description,'variant',i.variant,'sale_unit',i.sale_unit,'kind',i.kind,'components',coalesce((select jsonb_agg(jsonb_build_object('name',c.name,'qty',f.qty,'variant',c.variant)) from public.zp_formula_components f join public.zp_menu_items c on c.id=f.component_id where f.formula_id=i.id),'[]'::jsonb),'prep_minutes',i.prep_minutes,'post',i.post) order by i.name) from public.zp_menu_items i where i.site_id=g.site_id and i.org_id=g.org_id),'[]'::jsonb))
 from public.zp_guest_sessions g join public.zp_table_sessions t on t.id=g.table_session_id join public.zp_sites s on s.id=g.site_id join public.zp_organizations o on o.id=g.org_id where g.token_hash=p_guest_hash and g.expires_at>now() and t.closed_at is null and s.active and o.active and public.zp_operational_plan(g.org_id) is not null
$$;
create or replace function public.zp_business_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;mode jsonb;items jsonb;orders jsonb;tables jsonb;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 select to_jsonb(s) into mode from public.zp_site_modes s where s.site_id=p_site and s.org_id=m.org_id;
 select coalesce(jsonb_agg(to_jsonb(i)||jsonb_build_object('sellable_qty',public.zp_sellable_qty(i.id),'channels',jsonb_build_object('table',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'table'),'qty',public.zp_sellable_channel_qty(i.id,'table'),'groups',public.zp_formula_groups_view(i.id,'table')),'counter',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'counter'),'qty',public.zp_sellable_channel_qty(i.id,'counter'),'groups',public.zp_formula_groups_view(i.id,'counter')),'takeaway',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'takeaway'),'qty',public.zp_sellable_channel_qty(i.id,'takeaway'),'groups',public.zp_formula_groups_view(i.id,'takeaway')))) order by i.name),'[]'::jsonb) into items from public.zp_menu_items i where i.site_id=p_site and i.org_id=m.org_id;
 select coalesce(jsonb_agg(x.data),'[]'::jsonb) into orders from (select jsonb_build_object('id',o.id,'number',o.service_number,'table_session_id',o.table_session_id,'initial_promised_at',o.initial_promised_at,'channel',o.channel,'status',o.status,'total_xaf',o.total_xaf,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id),'promised_at',o.promised_at,'served_at',o.served_at,'created_at',o.created_at,'commercial_lines',o.commercial_lines,'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'post',l.post,'state',l.state,'line_total_xaf',l.line_total_xaf,'instructions',l.instructions)) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id)) data from public.zp_orders o where o.site_id=p_site and o.org_id=m.org_id order by o.created_at desc limit 100) x;
 select coalesce(jsonb_agg(jsonb_build_object('id',t.id,'label',t.label,'kind',t.kind,'session_id',(select id from public.zp_table_sessions s where s.table_id=t.id and s.closed_at is null))),'[]'::jsonb) into tables from public.zp_tables t where t.site_id=p_site and t.org_id=m.org_id;
 return jsonb_build_object('mode',mode,'items',items,'orders',orders,'tables',tables,'cash_session',(select jsonb_build_object('id',c.id,'opening_xaf',c.opening_xaf,'opened_at',c.opened_at) from public.zp_cash_sessions c where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null),'plan',public.zp_paid_plan(m.org_id),'server_now',now());end $$;

do $$ declare t text;f record;begin
 foreach t in array array['zp_category_controls','zp_category_events','zp_price_rules','zp_formula_groups','zp_formula_options'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_current_price','zp_item_open','zp_component_capacity','zp_sellable_channel_qty','zp_sellable_qty','zp_category_set','zp_catalog_channels','zp_price_schedule','zp_catalog_rules','zp_formula_groups_define','zp_formula_groups_view','zp_resolve_selection','zp_formula_stock_guard','zp_create_order','zp_guest_menu','zp_business_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/bulk2-queue.sql
-- Queue and delay: parallel stations, configurable capacity, existing NAXA-family operational audit.

alter table public.zp_orders add column priority int not null default 0 check(priority between 0 and 2),add column called_at timestamptz,add column eta_saturated boolean not null default false;
create table public.zp_station_capacity(org_id uuid not null,site_id uuid not null,post text not null check(post in ('kitchen','bar','snack')),parallel_slots int not null check(parallel_slots between 1 and 100),member_id uuid not null,updated_at timestamptz not null default now(),primary key(site_id,post),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_station_capacity_events(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,post text not null,parallel_slots int not null,member_id uuid not null,created_at timestamptz not null default now(),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_capacity_set(p_access text,p_site uuid,p_post text,p_slots int) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 if not exists(select 1 from public.zp_site_modes s where s.site_id=p_site and ((s.space='restaurant' and (p_post='kitchen' or (p_post='bar' and s.bar_enabled))) or (s.space='snack_bar' and p_post='snack'))) then raise exception 'POST_DENIED';end if;
 insert into public.zp_station_capacity values(m.org_id,p_site,p_post,p_slots,m.id,now()) on conflict(site_id,post) do update set parallel_slots=excluded.parallel_slots,member_id=excluded.member_id,updated_at=excluded.updated_at;
 insert into public.zp_station_capacity_events(org_id,site_id,post,parallel_slots,member_id) values(m.org_id,p_site,p_post,p_slots,m.id);return true;end $$;
create function public.zp_capacity_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);return coalesce((select jsonb_agg(jsonb_build_object('post',post,'parallel_slots',parallel_slots)) from public.zp_station_capacity where org_id=m.org_id and site_id=p_site),'[]'::jsonb);end $$;
create or replace function public.zp_order_initial_eta() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
declare mins numeric;begin
 if new.initial_promised_at is null and new.total_xaf>0 then
 select greatest(1,coalesce(max(ceil((w.minutes+coalesce((select sum(i.prep_minutes::numeric*l.qty) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id join public.zp_orders o on o.id=l.order_id where l.org_id=new.org_id and l.site_id=new.site_id and l.order_id<>new.id and l.post=w.post and l.substation_id is not distinct from w.substation_id and l.state in ('received','preparing') and o.status not in ('served','cancelled')),0))/coalesce((select parallel_slots from public.zp_substations where id=w.substation_id and site_id=new.site_id),(select parallel_slots from public.zp_station_capacity where site_id=new.site_id and post=w.post),1))),15)) into mins
 from (select l.post,l.substation_id,sum(i.prep_minutes::numeric*l.qty) minutes from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=new.id group by l.post,l.substation_id) w;
 new.eta_saturated:=mins>1440;new.initial_promised_at:=clock_timestamp()+make_interval(mins=>least(1440,mins)::int);new.promised_at:=new.initial_promised_at;
 end if;return new;end $$;
create function public.zp_delay_explain(p_access text,p_site uuid,p_order uuid,p_minutes int,p_reason text) returns timestamptz language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;d timestamptz;begin m:=public.zp_erp_actor(p_access,p_site);
 if p_minutes is null or p_minutes not between 1 and 240 or length(trim(coalesce(p_reason,''))) not between 5 and 500 then raise exception 'INVALID_DELAY';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site and status in ('received','preparing','ready') and guest_served_at is null for update;
 if o.id is null then raise exception 'DENIED';end if;
 d:=clock_timestamp()+make_interval(mins=>p_minutes);
 update public.zp_orders set promised_at=d,initial_promised_at=coalesce(initial_promised_at,d),eta_saturated=false where id=o.id;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(o.id,m.org_id,p_site,m.id,'delay_explained',jsonb_build_object('previous',o.promised_at,'initial',o.initial_promised_at,'promised_at',d,'minutes',p_minutes,'reason',trim(p_reason)));return d;end $$;
create function public.zp_order_priority(p_access text,p_site uuid,p_order uuid,p_priority int,p_reason text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;begin m:=public.zp_erp_actor(p_access,p_site);
 if p_priority is null or p_priority not between 0 and 2 or length(trim(coalesce(p_reason,''))) not between 5 and 500 then raise exception 'INVALID_PRIORITY';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site and status in ('received','preparing','ready') for update;if o.id is null then raise exception 'DENIED';end if;
 update public.zp_orders set priority=p_priority where id=o.id;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(o.id,m.org_id,p_site,m.id,'priority',jsonb_build_object('before',o.priority,'after',p_priority,'reason',trim(p_reason)));return true;end $$;
create function public.zp_call_number(p_access text,p_site uuid,p_order uuid) returns timestamptz language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;ts timestamptz;begin m:=public.zp_erp_actor(p_access,p_site);
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site and channel in ('counter','takeaway') and status='ready' for update;if o.id is null then raise exception 'DENIED';end if;
 if o.called_at is not null then return o.called_at;end if;
 update public.zp_orders set called_at=clock_timestamp() where id=o.id returning called_at into ts;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(o.id,m.org_id,p_site,m.id,'number_called',jsonb_build_object('number',o.service_number));return ts;end $$;
create or replace function public.zp_business_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;mode jsonb;items jsonb;orders jsonb;tables jsonb;begin m:=public.zp_business_actor(p_access,p_site);if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 select to_jsonb(s) into mode from public.zp_site_modes s where s.site_id=p_site and s.org_id=m.org_id;
 select coalesce(jsonb_agg(to_jsonb(i)||jsonb_build_object('sellable_qty',public.zp_sellable_qty(i.id),'channels',jsonb_build_object('table',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'table'),'qty',public.zp_sellable_channel_qty(i.id,'table'),'groups',public.zp_formula_groups_view(i.id,'table')),'counter',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'counter'),'qty',public.zp_sellable_channel_qty(i.id,'counter'),'groups',public.zp_formula_groups_view(i.id,'counter')),'takeaway',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'takeaway'),'qty',public.zp_sellable_channel_qty(i.id,'takeaway'),'groups',public.zp_formula_groups_view(i.id,'takeaway')))) order by i.name),'[]'::jsonb) into items from public.zp_menu_items i where i.site_id=p_site and i.org_id=m.org_id;
 select coalesce(jsonb_agg(x.data),'[]'::jsonb) into orders from (select jsonb_build_object('id',o.id,'number',o.service_number,'table_session_id',o.table_session_id,'initial_promised_at',o.initial_promised_at,'guest_served_at',o.guest_served_at,'priority',o.priority,'called_at',o.called_at,'eta_saturated',o.eta_saturated,'channel',o.channel,'status',o.status,'total_xaf',o.total_xaf,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id),'promised_at',o.promised_at,'served_at',o.served_at,'created_at',o.created_at,'commercial_lines',o.commercial_lines,'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'post',l.post,'state',l.state,'line_total_xaf',l.line_total_xaf,'instructions',l.instructions)) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id)) data from public.zp_orders o where o.site_id=p_site and o.org_id=m.org_id order by case when o.status in ('received','preparing','ready') then 0 else 1 end,o.priority desc,case when o.status in ('received','preparing','ready') then o.created_at end, o.created_at desc limit 100) x;
 select coalesce(jsonb_agg(jsonb_build_object('id',t.id,'label',t.label,'kind',t.kind,'session_id',(select id from public.zp_table_sessions s where s.table_id=t.id and s.closed_at is null))),'[]'::jsonb) into tables from public.zp_tables t where t.site_id=p_site and t.org_id=m.org_id;
 return jsonb_build_object('mode',mode,'items',items,'orders',orders,'tables',tables,'cash_session',(select jsonb_build_object('id',c.id,'opening_xaf',c.opening_xaf,'opened_at',c.opened_at) from public.zp_cash_sessions c where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null),'plan',public.zp_paid_plan(m.org_id),'server_now',now());end $$;

create or replace function public.zp_guest_order(p_guest_hash text,p_order uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select jsonb_build_object('id',o.id,'number',o.service_number,'channel',o.channel,'called_at',o.called_at,'eta_saturated',o.eta_saturated,'initial_promised_at',o.initial_promised_at,'commercial_lines',o.commercial_lines,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id),'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'unit_xaf',l.unit_xaf,'line_total_xaf',l.line_total_xaf,'state',l.state,'post',l.post)) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id),'status',o.status,'total_xaf',o.total_xaf,'created_at',o.created_at,'promised_at',o.promised_at,'served_at',o.served_at,'guest_served_at',o.guest_served_at,'server_now',now(),'service_delta_seconds',case when o.guest_served_at is not null and o.promised_at is not null then extract(epoch from o.guest_served_at-o.promised_at)::bigint else null end) from public.zp_orders o join public.zp_guest_sessions g on g.id=o.guest_id join public.zp_table_sessions ts on ts.id=g.table_session_id join public.zp_sites si on si.id=o.site_id join public.zp_organizations org on org.id=o.org_id where o.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and ts.closed_at is null and si.active and org.active and public.zp_operational_plan(o.org_id) is not null
$$;
create or replace function public.zp_station_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);
 return jsonb_build_object('server_now',now(),'posts',coalesce((select jsonb_agg(post) from public.zp_station_grants where member_id=m.id and site_id=p_site),'[]'::jsonb),'lines',coalesce((select jsonb_agg(jsonb_build_object('order_id',o.id,'number',o.service_number,'item_id',l.item_id,'name',i.name,'qty',l.qty,'post',l.post,'state',l.state,'priority',o.priority,'instructions',l.instructions,'guest_served_at',o.guest_served_at,'promised_at',o.promised_at) order by o.priority desc,o.created_at) from public.zp_order_lines l join public.zp_orders o on o.id=l.order_id join public.zp_menu_items i on i.id=l.item_id where l.org_id=m.org_id and l.site_id=p_site and o.status not in ('served','cancelled') and (m.role_code in ('promoteur','manager') or exists(select 1 from public.zp_station_grants g where g.member_id=m.id and g.site_id=p_site and g.post=l.post))),'[]'::jsonb),'categories',coalesce((select jsonb_agg(jsonb_build_object('category',c.category,'active',coalesce(k.active,true))) from (select distinct i.category from public.zp_menu_items i where i.site_id=p_site and i.org_id=m.org_id and (m.role_code in ('promoteur','manager') or not exists(select 1 from public.zp_menu_items j where j.site_id=p_site and j.org_id=m.org_id and j.category=i.category and not exists(select 1 from public.zp_station_grants g where g.site_id=p_site and g.member_id=m.id and g.post=j.post)))) c left join public.zp_category_controls k on k.site_id=p_site and k.category=c.category),'[]'::jsonb),'items',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'post',i.post,'active',i.active,'available_qty',i.available_qty,'sale_limit',i.sale_limit,'kind',i.kind,'available_from',i.available_from,'available_until',i.available_until)) from public.zp_menu_items i where i.org_id=m.org_id and i.site_id=p_site and (m.role_code in ('promoteur','manager') or exists(select 1 from public.zp_station_grants g where g.member_id=m.id and g.site_id=p_site and g.post=i.post))),'[]'::jsonb));end $$;

do $$ declare t text;f record;begin
 foreach t in array array['zp_station_capacity','zp_station_capacity_events'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_capacity_set','zp_capacity_snapshot','zp_order_initial_eta','zp_delay_explain','zp_order_priority','zp_call_number','zp_business_snapshot','zp_guest_order','zp_station_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/bulk2-operational-roles.sql
-- Explicit staff operational capabilities. Never imply ERP, administration or cross-site rights.

alter table public.zp_orders add column no_show_at timestamptz;
alter table public.zp_orders add column billing_session_id uuid references public.zp_table_sessions(id);
alter table public.zp_orders add foreign key(billing_session_id,org_id,site_id) references public.zp_table_sessions(id,org_id,site_id);
alter table public.zp_feedback add column reason text check(reason in ('wait','accuracy','quality','temperature','presentation','welcome','other'));
create table public.zp_bill_transfers(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,order_id uuid not null,source_session_id uuid not null,target_session_id uuid not null,member_id uuid not null,request_id uuid not null,reason text not null check(length(trim(reason)) between 5 and 500),created_at timestamptz not null default now(),unique(member_id,request_id),foreign key(order_id,org_id,site_id) references public.zp_orders(id,org_id,site_id),foreign key(source_session_id,org_id,site_id) references public.zp_table_sessions(id,org_id,site_id),foreign key(target_session_id,org_id,site_id) references public.zp_table_sessions(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_operational_grants(org_id uuid not null,site_id uuid not null,member_id uuid not null,role text not null check(role in ('server','floor','cashier')),granted_by uuid not null,granted_at timestamptz not null default now(),primary key(site_id,member_id,role),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(granted_by,org_id) references public.zp_members(id,org_id));
create table public.zp_operational_grant_events(id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,role text not null,enabled boolean not null,actor_id uuid not null,created_at timestamptz not null default now(),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(actor_id,org_id) references public.zp_members(id,org_id));
create function public.zp_operational_grant(p_access text,p_site uuid,p_member uuid,p_role text,p_enabled boolean) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);
 if m.role_code<>'promoteur' or public.zp_paid_plan(m.org_id)<>'PREMIUM' or p_role not in ('server','floor','cashier') or p_enabled is null then raise exception 'DENIED';end if;
 if not exists(select 1 from public.zp_members x join public.zp_site_scopes sc on sc.member_id=x.id and sc.org_id=x.org_id where x.id=p_member and x.org_id=m.org_id and x.active and x.role_code='staff' and sc.site_id=p_site) then raise exception 'DENIED';end if;
 if p_enabled then insert into public.zp_operational_grants(org_id,site_id,member_id,role,granted_by) values(m.org_id,p_site,p_member,p_role,m.id) on conflict do nothing;else delete from public.zp_operational_grants where site_id=p_site and member_id=p_member and role=p_role;end if;
 insert into public.zp_operational_grant_events(org_id,site_id,member_id,role,enabled,actor_id) values(m.org_id,p_site,p_member,p_role,p_enabled,m.id);return true;end $$;
create function public.zp_can_operate(p_member uuid,p_site uuid,p_cap text) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $$
 select exists(select 1 from public.zp_members m join public.zp_site_scopes sc on sc.member_id=m.id and sc.org_id=m.org_id where m.id=p_member and sc.site_id=p_site and m.active and not m.reset_pending and (m.role_code in ('promoteur','manager') or (m.role_code='staff' and exists(select 1 from public.zp_operational_grants g where g.org_id=m.org_id and g.site_id=p_site and g.member_id=m.id and case p_cap when 'order' then g.role in ('server','floor','cashier') when 'serve' then g.role in ('server','floor') when 'cash' then g.role='cashier' when 'floor' then g.role='floor' when 'table' then g.role in ('server','floor') when 'bill' then g.role in ('server','floor','cashier') when 'call' then g.role in ('server','floor','cashier') else false end))))
$$;
create or replace function public.zp_open_table(p_access text,p_site uuid,p_table uuid) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;s uuid;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'table') then raise exception 'DENIED';end if;
 perform 1 from public.zp_tables where id=p_table and org_id=m.org_id and site_id=p_site for update;if not found then raise exception 'DENIED';end if;
 select id into s from public.zp_table_sessions where table_id=p_table and closed_at is null;if s is not null then return s;end if;
 if exists(select 1 from public.zp_reservations where table_id=p_table and state='booked' and starts_at<=now()+interval '30 minutes' and ends_at>now()) then raise exception 'RESERVATION_UNAVAILABLE';end if;
 insert into public.zp_table_sessions(table_id,org_id,site_id) values(p_table,m.org_id,p_site) returning id into s;return s;end $$;
create function public.zp_bill_transfer(p_access text,p_site uuid,p_order uuid,p_source uuid,p_target uuid,p_request uuid,p_reason text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;x public.zp_bill_transfers;begin
 m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'floor') and not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 if p_source=p_target or p_source is null or p_target is null or length(trim(coalesce(p_reason,''))) not between 5 and 500 then raise exception 'INVALID_BILL_TRANSFER';end if;
 perform 1 from public.zp_table_sessions where id in (p_source,p_target) and org_id=m.org_id and site_id=p_site order by id for update;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_bill_transfers where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.order_id,x.source_session_id,x.target_session_id,x.reason) is distinct from (p_order,p_source,p_target,trim(p_reason)) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return true;end if;
 if (select count(*) from public.zp_table_sessions z join public.zp_tables t on t.id=z.table_id where z.id in (p_source,p_target) and z.org_id=m.org_id and z.site_id=p_site and z.closed_at is null and t.kind='table')<>2 then raise exception 'INVALID_BILL_TRANSFER';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site and channel='table' and status<>'cancelled' and coalesce(billing_session_id,table_session_id)=p_source for update;
 if o.id is null or exists(select 1 from public.zp_cash_receipts where order_id=p_order) then raise exception 'INVALID_BILL_TRANSFER';end if;
 update public.zp_orders set billing_session_id=p_target where id=p_order;
 insert into public.zp_bill_transfers(org_id,site_id,order_id,source_session_id,target_session_id,member_id,request_id,reason) values(m.org_id,p_site,p_order,p_source,p_target,m.id,p_request,trim(p_reason));return true;
end $$;
create function public.zp_feedback_complete(p_guest_hash text,p_order uuid,p_rating int,p_comment text,p_reason text,p_ratings jsonb) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare inserted boolean;begin
 if p_reason is not null and p_reason not in ('wait','accuracy','quality','temperature','presentation','welcome','other') then raise exception 'INVALID_RATINGS';end if;
 if jsonb_typeof(p_ratings) is distinct from 'array' or jsonb_array_length(p_ratings)>100 then raise exception 'INVALID_RATINGS';end if;
 inserted:=public.zp_submit_feedback(p_guest_hash,p_order,p_rating,p_comment);
 if inserted then update public.zp_feedback set reason=p_reason where order_id=p_order;if jsonb_array_length(p_ratings)>0 then perform public.zp_guest_post_feedback(p_guest_hash,p_order,p_ratings);end if;end if;
 return inserted;
end $$;
create function public.zp_no_show(p_access text,p_site uuid,p_order uuid,p_reason text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;begin
 m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'call') then raise exception 'DENIED';end if;
 if length(trim(coalesce(p_reason,''))) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site and channel in ('counter','takeaway') and status='ready' and called_at is not null and guest_served_at is null for update;
 if o.id is null then raise exception 'DENIED';end if;if o.no_show_at is not null then return true;end if;
 update public.zp_orders set no_show_at=clock_timestamp() where id=o.id;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(o.id,m.org_id,p_site,m.id,'no_show',jsonb_build_object('reason',trim(p_reason)));return true;
end $$;
create function public.zp_station_window(p_access text,p_site uuid,p_item uuid,p_from time,p_until time) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_menu_items;y public.zp_menu_items;begin
 m:=public.zp_business_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site for update;
 if x.id is null or (p_from is null)<>(p_until is null) or (p_from is not null and p_from=p_until) or (m.role_code not in ('promoteur','manager') and not public.zp_can_prepare(m.id,p_site,x.post,x.substation_id)) then raise exception 'DENIED';end if;
 update public.zp_menu_items set available_from=p_from,available_until=p_until where id=x.id returning * into y;
 insert into public.zp_catalog_events(org_id,site_id,item_id,member_id,before_value,after_value) values(m.org_id,p_site,x.id,m.id,to_jsonb(x),to_jsonb(y));return true;
end $$;
create function public.zp_station_limit(p_access text,p_site uuid,p_item uuid,p_limit int) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_menu_items;y public.zp_menu_items;begin
 m:=public.zp_business_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site for update;
 if x.id is null or x.kind='formula' or (p_limit is not null and p_limit not between 0 and x.available_qty) or (m.role_code not in ('promoteur','manager') and not public.zp_can_prepare(m.id,p_site,x.post,x.substation_id)) then raise exception 'DENIED';end if;
 update public.zp_menu_items set sale_limit=p_limit,sale_limit_epoch=gen_random_uuid() where id=x.id returning * into y;
 insert into public.zp_catalog_events(org_id,site_id,item_id,member_id,before_value,after_value) values(m.org_id,p_site,x.id,m.id,to_jsonb(x),to_jsonb(y));return true;
end $$;
create function public.zp_release_sale_limit() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
begin if old.status<>'cancelled' and new.status='cancelled' then update public.zp_menu_items i set sale_limit=i.sale_limit+l.qty from public.zp_order_lines l where l.order_id=new.id and l.item_id=i.id and i.sale_limit is not null and i.sale_limit_epoch=l.sale_limit_epoch;end if;return new;end $$;
create trigger zp_release_sale_limit_trigger after update of status on public.zp_orders for each row execute function public.zp_release_sale_limit();
create function public.zp_catalog_base_set(p_access text,p_site uuid,p_item uuid,p_name text,p_sku text,p_unit text,p_price int,p_reason text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_menu_items;y public.zp_menu_items;begin
 m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 if length(trim(coalesce(p_name,''))) not between 1 and 160 or length(coalesce(p_sku,''))>80 or length(trim(coalesce(p_unit,''))) not between 1 and 80 or p_price is null or p_price<1 or length(trim(coalesce(p_reason,''))) not between 5 and 500 then raise exception 'INVALID_PRICE_RULE';end if;
 select * into x from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 update public.zp_menu_items set name=trim(p_name),sku=trim(coalesce(p_sku,'')),sale_unit=trim(p_unit),price_xaf=p_price where id=x.id returning * into y;
 insert into public.zp_catalog_events(org_id,site_id,item_id,member_id,before_value,after_value) values(m.org_id,p_site,x.id,m.id,to_jsonb(x),to_jsonb(y)||jsonb_build_object('reason',trim(p_reason)));return true;
end $$;
create or replace function public.zp_close_table(p_access text,p_site uuid,p_table_session uuid) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'table') then raise exception 'DENIED';end if;
 perform 1 from public.zp_table_sessions where id=p_table_session and org_id=m.org_id and site_id=p_site and closed_at is null for update;if not found then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 if exists(select 1 from public.zp_orders o where (o.table_session_id=p_table_session or o.billing_session_id=p_table_session) and o.status<>'cancelled' and (o.status<>'served' or not exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id) or exists(select 1 from public.zp_credit_sales s where s.order_id=o.id and s.split_mode is not null and s.balance_xaf>0))) then raise exception 'TABLE_HAS_OPEN_ORDERS';end if;
 update public.zp_table_sessions set closed_at=now() where id=p_table_session;return true;end $$;
create or replace function public.zp_open_cash(p_access text,p_site uuid,p_opening bigint) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c uuid;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 insert into public.zp_cash_sessions(org_id,site_id,opened_by,opening_xaf) values(m.org_id,p_site,m.id,p_opening) returning id into c;return c;end $$;
create or replace function public.zp_close_cash(p_access text,p_site uuid,p_cash uuid,p_counted bigint) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;expected bigint;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') or p_counted<0 or p_counted is null then raise exception 'DENIED';end if;
 select * into c from public.zp_cash_sessions where id=p_cash and site_id=p_site and org_id=m.org_id for update;if c.id is null then raise exception 'DENIED';end if;
 if c.closed_at is not null then if c.counted_xaf<>p_counted then raise exception 'CASH_CLOSED';end if;expected:=c.expected_xaf;
 else select c.opening_xaf+coalesce(sum(amount_xaf),0) into expected from public.zp_cash_receipts where cash_id=p_cash and method='cash';
 update public.zp_cash_sessions set closed_at=clock_timestamp(),closed_by=m.id,counted_xaf=p_counted,expected_xaf=expected where id=p_cash;end if;
 return jsonb_build_object('expected_xaf',expected,'counted_xaf',p_counted,'variance_xaf',p_counted-expected);end $$;
create or replace function public.zp_record_sale(p_access text,p_site uuid,p_cash uuid,p_order uuid,p_request uuid,p_method text,p_amount bigint,p_ref text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;o public.zp_orders;r public.zp_cash_receipts;rid uuid;begin
 m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 p_ref:=case when p_method='cash' then null else trim(p_ref) end;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into c from public.zp_cash_sessions where id=p_cash and site_id=p_site and org_id=m.org_id for update;if c.id is null then raise exception 'DENIED';end if;
 select * into r from public.zp_cash_receipts where member_id=m.id and request_id=p_request;
 if r.id is not null then if (r.cash_id,r.order_id,r.method,r.amount_xaf,r.reference) is distinct from (p_cash,p_order,p_method,p_amount,p_ref) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return r.id;end if;
 if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;
 if o.id is null or o.status<>'served' or p_amount is distinct from o.total_xaf or p_amount<=0 or (p_method<>'cash' and length(trim(coalesce(p_ref,'')))<4) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 if p_method<>'cash' then insert into public.zp_settlement_references values(m.org_id,p_method,p_ref);end if;
 insert into public.zp_cash_receipts(org_id,site_id,cash_id,order_id,member_id,request_id,method,amount_xaf,reference) values(m.org_id,p_site,c.id,o.id,m.id,p_request,p_method,p_amount,p_ref) returning id into rid;return rid;end $$;
create or replace function public.zp_record_group_sale(p_access text,p_site uuid,p_cash uuid,p_session uuid,p_orders uuid[],p_request uuid,p_method text,p_amount bigint,p_ref text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;g public.zp_payment_groups;c public.zp_cash_sessions;o record;ids uuid[];total bigint;gid uuid;begin
 m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 if p_orders is null or cardinality(p_orders) not between 1 and 50 or p_method is null or p_method not in ('cash','mtn_momo','orange_money','bank','card') or p_amount is null or p_amount<=0 then raise exception 'INVALID_GROUP';end if;
 select array_agg(distinct x order by x) into ids from unnest(p_orders) x;
 if cardinality(ids)<>cardinality(p_orders) or array_position(ids,null) is not null then raise exception 'INVALID_GROUP';end if;
 p_ref:=case when p_method='cash' then null else trim(p_ref) end;
 if p_method<>'cash' and (p_ref is null or length(p_ref) not between 4 and 160) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into g from public.zp_payment_groups where member_id=m.id and request_id=p_request;
 if g.id is not null then if (g.site_id,g.cash_id,g.table_session_id,g.order_ids,g.method,g.amount_xaf,g.reference) is distinct from (p_site,p_cash,p_session,ids,p_method,p_amount,p_ref) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return g.id;end if;
 select * into c from public.zp_cash_sessions where id=p_cash and org_id=m.org_id and site_id=p_site for update;
 if c.id is null then raise exception 'DENIED';end if;if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 if not exists(select 1 from public.zp_table_sessions where id=p_session and org_id=m.org_id and site_id=p_site and closed_at is null) then raise exception 'DENIED';end if;
 perform 1 from public.zp_orders where id=any(ids) and org_id=m.org_id and site_id=p_site order by id for update;
 if (select count(*) from public.zp_orders where id=any(ids) and org_id=m.org_id and site_id=p_site and coalesce(billing_session_id,table_session_id)=p_session and status='served' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=zp_orders.id))<>cardinality(ids) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 select sum(total_xaf) into total from public.zp_orders where id=any(ids);
 if p_amount is distinct from total then raise exception 'SALE_NOT_SETTLEABLE';end if;
 if p_method<>'cash' then insert into public.zp_settlement_references values(m.org_id,p_method,p_ref);end if;
 insert into public.zp_payment_groups(org_id,site_id,cash_id,table_session_id,member_id,request_id,order_ids,method,reference,amount_xaf) values(m.org_id,p_site,p_cash,p_session,m.id,p_request,ids,p_method,p_ref,p_amount) returning id into gid;
 for o in select id,total_xaf from public.zp_orders where id=any(ids) order by id loop
 insert into public.zp_cash_receipts(org_id,site_id,cash_id,order_id,member_id,request_id,method,amount_xaf,reference,payment_group_id) values(m.org_id,p_site,p_cash,o.id,m.id,gen_random_uuid(),p_method,o.total_xaf,p_ref,gid);
 end loop;return gid;end $$;
create or replace function public.zp_reserve_table(p_access text,p_site uuid,p_table uuid,p_request uuid,p_name text,p_party int,p_start timestamptz,p_end timestamptz) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;t public.zp_tables;x public.zp_reservations;i uuid;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'floor') then raise exception 'DENIED';end if;
 if not exists(select 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id and space='restaurant') then raise exception 'CHANNEL_DENIED';end if;
 select * into t from public.zp_tables where id=p_table and org_id=m.org_id and site_id=p_site for update;if t.id is null then raise exception 'DENIED';end if;
 select * into x from public.zp_reservations where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.table_id,x.guest_name,x.party_size,x.starts_at,x.ends_at) is distinct from (p_site,p_table,trim(p_name),p_party,p_start,p_end) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 if p_party is null or p_party not between 1 and t.seats or p_start is null or p_end is null or p_start<now() or p_end<=p_start or p_end-p_start>interval '12 hours' then raise exception 'RESERVATION_CAPACITY';end if;
 if exists(select 1 from public.zp_reservations where table_id=t.id and state in ('booked','seated') and starts_at<p_end and ends_at>p_start) then raise exception 'RESERVATION_OVERLAP';end if;
 insert into public.zp_reservations(org_id,site_id,table_id,member_id,request_id,guest_name,party_size,starts_at,ends_at) values(m.org_id,p_site,t.id,m.id,p_request,trim(p_name),p_party,p_start,p_end) returning id into i;return i;end $$;
create or replace function public.zp_reservation_transition(p_access text,p_site uuid,p_reservation uuid,p_next text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_reservations;t uuid;s uuid;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'floor') then raise exception 'DENIED';end if;
 select table_id into t from public.zp_reservations where id=p_reservation and org_id=m.org_id and site_id=p_site;if t is null then raise exception 'DENIED';end if;
 perform 1 from public.zp_tables where id=t for update;
 select * into x from public.zp_reservations where id=p_reservation for update;
 if x.state=p_next then return x.state;end if;if x.state<>'booked' then raise exception 'INVALID_TRANSITION';end if;
 if p_next='seated' then
 if now()<x.starts_at-interval '30 minutes' or now()>=x.ends_at or exists(select 1 from public.zp_table_sessions where table_id=t and closed_at is null) or exists(select 1 from public.zp_reservations where table_id=t and id<>x.id and state='booked' and starts_at<=now() and ends_at>now()) then raise exception 'RESERVATION_UNAVAILABLE';end if;
 update public.zp_reservations set state='seated' where id=x.id;
 s:=public.zp_open_table(p_access,p_site,t);
 elsif p_next='expired' then if now()<x.ends_at then raise exception 'INVALID_TRANSITION';end if;
 elsif p_next<>'cancelled' or p_next is null then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_reservations set state=p_next,session_id=s where id=x.id;return p_next;end $$;
create or replace function public.zp_waitlist_add(p_access text,p_site uuid,p_request uuid,p_guest text,p_party int) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_waitlist;i uuid;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'floor') then raise exception 'DENIED';end if;
 if not exists(select 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id and space='restaurant') then raise exception 'CHANNEL_DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_waitlist where member_id=m.id and request_id=p_request;if x.id is not null then if (x.site_id,x.guest_name,x.party_size) is distinct from (p_site,trim(p_guest),p_party) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 insert into public.zp_waitlist(org_id,site_id,member_id,request_id,guest_name,party_size) values(m.org_id,p_site,m.id,p_request,trim(p_guest),p_party) returning id into i;return i;end $$;
create or replace function public.zp_waitlist_transition(p_access text,p_site uuid,p_wait uuid,p_next text,p_table uuid) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_waitlist;t public.zp_tables;s uuid;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'floor') then raise exception 'DENIED';end if;
 if p_next='seated' then select * into t from public.zp_tables where id=p_table and org_id=m.org_id and site_id=p_site and kind='table' for update;if t.id is null then raise exception 'DENIED';end if;end if;
 select * into x from public.zp_waitlist where id=p_wait and org_id=m.org_id and site_id=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if x.state=p_next then return x.state;end if;if x.state<>'waiting' then raise exception 'INVALID_TRANSITION';end if;
 if p_next='seated' then
 if t.seats<x.party_size or exists(select 1 from public.zp_table_sessions where table_id=t.id and closed_at is null) then raise exception 'RESERVATION_UNAVAILABLE';end if;
 s:=public.zp_open_table(p_access,p_site,t.id);
 elsif p_next<>'cancelled' or p_next is null then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_waitlist set state=p_next,session_id=s where id=x.id;return p_next;end $$;
create or replace function public.zp_table_bill(p_access text,p_site uuid,p_session uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'bill') then raise exception 'DENIED';end if;
 if not exists(select 1 from public.zp_table_sessions where id=p_session and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 return jsonb_build_object('total_xaf',(select coalesce(sum(total_xaf),0) from public.zp_orders where coalesce(billing_session_id,table_session_id)=p_session and status<>'cancelled'),'unpaid_xaf',(select coalesce(sum(o.total_xaf),0) from public.zp_orders o where coalesce(o.billing_session_id,o.table_session_id)=p_session and o.status<>'cancelled' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id)),'orders',coalesce((select jsonb_agg(jsonb_build_object('id',o.id,'number',o.service_number,'total_xaf',o.total_xaf,'status',o.status,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id)) order by o.service_number) from public.zp_orders o where coalesce(o.billing_session_id,o.table_session_id)=p_session and o.status<>'cancelled'),'[]'::jsonb));end $$;
create or replace function public.zp_call_number(p_access text,p_site uuid,p_order uuid) returns timestamptz language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;ts timestamptz;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'call') then raise exception 'DENIED';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site and channel in ('counter','takeaway') and status='ready' for update;if o.id is null then raise exception 'DENIED';end if;
 if o.called_at is not null then return o.called_at;end if;
 update public.zp_orders set called_at=clock_timestamp() where id=o.id returning called_at into ts;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(o.id,m.org_id,p_site,m.id,'number_called',jsonb_build_object('number',o.service_number));return ts;end $$;
create or replace function public.zp_create_order(p_access text,p_guest_hash text,p_site uuid,p_channel text,p_table_session uuid,p_request uuid,p_lines jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;g public.zp_guest_sessions;s public.zp_site_modes;org uuid;oid uuid;old public.zp_orders;line record;item public.zp_menu_items;total bigint:=0;body jsonb;commercial jsonb:='[]';guest_channel text;selection jsonb;req record;begin
 if (p_access is null)=(p_guest_hash is null) then raise exception 'DENIED';end if;
 if p_guest_hash is not null then
 select x.* into g from public.zp_guest_sessions x join public.zp_table_sessions ts on ts.id=x.table_session_id join public.zp_sites si on si.id=x.site_id join public.zp_organizations o on o.id=x.org_id where x.token_hash=p_guest_hash and x.expires_at>now() and ts.closed_at is null and si.active and o.active for update of ts;
 select case when t.kind='pickup' then 'counter' else 'table' end into guest_channel from public.zp_table_sessions ts join public.zp_tables t on t.id=ts.table_id where ts.id=g.table_session_id;
 if g.id is null or g.site_id<>p_site or p_channel is distinct from guest_channel or p_table_session is distinct from g.table_session_id then raise exception 'DENIED';end if;org:=g.org_id;
 else m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'order') then raise exception 'DENIED';end if;org:=m.org_id;end if;
 if public.zp_operational_plan(org) is null then raise exception 'SUBSCRIPTION_REQUIRED';end if;
 select * into s from public.zp_site_modes where site_id=p_site and org_id=org;
 if s.site_id is null or p_channel is null or p_channel not in ('table','counter','takeaway','delivery') or p_channel='delivery' then raise exception 'CHANNEL_DENIED';end if;
 if p_channel='table' or g.id is not null then perform 1 from public.zp_table_sessions where id=p_table_session and org_id=org and site_id=p_site and closed_at is null for update;if not found then raise exception 'TABLE_CLOSED';end if;
 if p_channel='table' and not exists(select 1 from public.zp_table_sessions ts join public.zp_tables t on t.id=ts.table_id where ts.id=p_table_session and t.kind='table') then raise exception 'CHANNEL_DENIED';end if;elsif p_table_session is not null then raise exception 'INVALID_TABLE';end if;
 if jsonb_typeof(p_lines) is distinct from 'array' or jsonb_array_length(p_lines) not between 1 and 50 then raise exception 'INVALID_LINES';end if;
 if exists(select 1 from jsonb_to_recordset(p_lines) as x(item_id uuid,qty int,note text) where x.item_id is null or x.qty is null or x.qty not between 1 and 1000 or length(coalesce(x.note,''))>500) then raise exception 'INVALID_QUANTITY';end if;
 -- Serializes duplicate submissions before stock changes, even for different requests.
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 body:=jsonb_build_object('site',p_site,'channel',p_channel,'table_session',p_table_session,'lines',p_lines);
 select * into old from public.zp_orders where request_id=p_request and ((m.id is not null and member_id=m.id) or (g.id is not null and guest_id=g.id));
 if old.id is not null then if old.request_body<>body then raise exception 'IDEMPOTENCY_CONFLICT';end if;return jsonb_build_object('id',old.id,'total_xaf',old.total_xaf,'status',old.status);end if;
 insert into public.zp_orders(org_id,site_id,member_id,guest_id,table_session_id,request_id,request_body,channel) values(org,p_site,m.id,g.id,p_table_session,p_request,body,p_channel) returning id into oid;
 for req in select * from jsonb_to_recordset(p_lines) as x(item_id uuid,qty int,note text,choices jsonb) loop
 select * into item from public.zp_menu_items where id=req.item_id and org_id=org and site_id=p_site;
 if item.id is null or public.zp_sellable_channel_qty(item.id,p_channel)<req.qty then raise exception 'ITEM_UNAVAILABLE';end if;
 selection:=public.zp_resolve_selection(item.id,p_channel,req.choices);
 commercial:=commercial||jsonb_build_array(jsonb_build_object('item_id',item.id,'name',item.name,'qty',req.qty,'price_xaf',(selection->>'price_xaf')::bigint,'note',coalesce(req.note,''),'choices',selection->'choices','components',selection->'components'));
 total:=total+req.qty*(selection->>'price_xaf')::bigint;
 end loop;
 for line in
 with requests as (select x.*,q.ordinality from jsonb_array_elements(commercial) with ordinality as q(value,ordinality) cross join lateral jsonb_to_record(q.value) as x(item_id uuid,qty int,price_xaf bigint,note text,components jsonb)),
 weights as (select r.ordinality,c.item_id,r.qty::bigint*c.qty qty,r.qty::numeric*r.price_xaf price,coalesce(r.note,'') note,c.qty::numeric*public.zp_current_price(c.item_id,p_channel) weight from requests r cross join lateral jsonb_to_recordset(r.components) as c(item_id uuid,qty int)),
 expanded as (select w.*, (floor(price*sum(weight) over(partition by ordinality order by item_id)/sum(weight) over(partition by ordinality))-floor(price*(sum(weight) over(partition by ordinality order by item_id)-weight)/sum(weight) over(partition by ordinality)))::bigint allocation from weights w)
 select item_id,sum(qty)::bigint qty,sum(allocation)::bigint allocation,coalesce(jsonb_agg(jsonb_build_object('qty',qty,'note',note)) filter(where note<>''),'[]'::jsonb) instructions from expanded group by item_id order by item_id
 loop
 if line.qty not between 1 and 100000 then raise exception 'INVALID_QUANTITY';end if;
 update public.zp_menu_items set available_qty=available_qty-line.qty::int,sale_limit=case when sale_limit is null then null else sale_limit-line.qty::int end where id=line.item_id and org_id=org and site_id=p_site and kind<>'formula' and public.zp_item_open(id,p_channel) and available_qty>=line.qty and (sale_limit is null or sale_limit>=line.qty) returning * into item;
 if not found then raise exception 'ITEM_UNAVAILABLE';end if;
 insert into public.zp_order_lines(order_id,org_id,site_id,item_id,qty,unit_xaf,post,line_total_xaf,instructions,sale_limit_epoch) values(oid,org,p_site,item.id,line.qty::int,public.zp_current_price(item.id,p_channel),item.post,line.allocation,line.instructions,case when item.sale_limit is null then null else item.sale_limit_epoch end);
 end loop;
 if (select coalesce(sum(line_total_xaf),0) from public.zp_order_lines where order_id=oid)<>total then raise exception 'FORMULA_ALLOCATION_MISMATCH';end if;
 update public.zp_orders set total_xaf=total,commercial_lines=commercial where id=oid;
 return jsonb_build_object('id',oid,'total_xaf',total,'status','received');end $$;
create or replace function public.zp_advance_line(p_access text,p_site uuid,p_order uuid,p_item uuid,p_next text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;current_state text;overall text;begin m:=public.zp_business_actor(p_access,p_site);
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;if o.id is null or o.status='cancelled' then raise exception 'DENIED';end if;
 select state into current_state from public.zp_order_lines where order_id=p_order and item_id=p_item;if current_state is null or (m.role_code not in ('promoteur','manager') and not (p_next='served' and public.zp_can_operate(m.id,p_site,'serve')) and not exists(select 1 from public.zp_order_lines l where l.order_id=p_order and l.item_id=p_item and public.zp_can_prepare(m.id,p_site,l.post,l.substation_id))) then raise exception 'DENIED';end if;
 if p_next='served' and o.channel='table' and exists(select 1 from public.zp_site_modes sm where sm.site_id=p_site and sm.org_id=m.org_id and sm.space='snack_bar') and not public.zp_can_operate(m.id,p_site,'serve') then raise exception 'DENIED';end if;
 if current_state=p_next then return o.status;end if;
 if not ((current_state='received' and p_next='preparing') or (current_state='preparing' and p_next='ready') or (current_state='ready' and p_next='served')) then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_order_lines set state=p_next where order_id=p_order and item_id=p_item;
 select case when bool_and(state='served') then 'served' when bool_and(state in ('ready','served')) then 'ready' when bool_and(state='received') then 'received' else 'preparing' end into overall from public.zp_order_lines where order_id=p_order;
 update public.zp_orders set status=overall,served_at=case when overall='served' then clock_timestamp() else served_at end where id=p_order;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(p_order,m.org_id,p_site,m.id,'line_state',jsonb_build_object('item_id',p_item,'state',p_next));return overall;end $$;
create or replace function public.zp_business_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;mode jsonb;items jsonb;orders jsonb;tables jsonb;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'order') then raise exception 'DENIED';end if;
 select to_jsonb(s) into mode from public.zp_site_modes s where s.site_id=p_site and s.org_id=m.org_id;
 select coalesce(jsonb_agg(to_jsonb(i)||jsonb_build_object('sellable_qty',public.zp_sellable_qty(i.id),'channels',jsonb_build_object('table',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'table'),'qty',public.zp_sellable_channel_qty(i.id,'table'),'groups',public.zp_formula_groups_view(i.id,'table')),'counter',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'counter'),'qty',public.zp_sellable_channel_qty(i.id,'counter'),'groups',public.zp_formula_groups_view(i.id,'counter')),'takeaway',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'takeaway'),'qty',public.zp_sellable_channel_qty(i.id,'takeaway'),'groups',public.zp_formula_groups_view(i.id,'takeaway')))) order by i.name),'[]'::jsonb) into items from public.zp_menu_items i where i.site_id=p_site and i.org_id=m.org_id;
 select coalesce(jsonb_agg(x.data),'[]'::jsonb) into orders from (select jsonb_build_object('id',o.id,'number',o.service_number,'table_session_id',o.table_session_id,'initial_promised_at',o.initial_promised_at,'guest_served_at',o.guest_served_at,'priority',o.priority,'called_at',o.called_at,'no_show_at',o.no_show_at,'eta_saturated',o.eta_saturated,'channel',o.channel,'status',o.status,'total_xaf',o.total_xaf,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id),'promised_at',o.promised_at,'served_at',o.served_at,'created_at',o.created_at,'commercial_lines',o.commercial_lines,'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'post',l.post,'state',l.state,'line_total_xaf',l.line_total_xaf,'instructions',l.instructions)) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id)) data from public.zp_orders o where o.site_id=p_site and o.org_id=m.org_id order by case when o.status in ('received','preparing','ready') then 0 else 1 end,o.priority desc,case when o.status in ('received','preparing','ready') then o.created_at end, o.created_at desc limit 100) x;
 select coalesce(jsonb_agg(jsonb_build_object('id',t.id,'label',t.label,'kind',t.kind,'session_id',(select id from public.zp_table_sessions s where s.table_id=t.id and s.closed_at is null))),'[]'::jsonb) into tables from public.zp_tables t where t.site_id=p_site and t.org_id=m.org_id;
 return jsonb_build_object('mode',mode,'operation_roles',coalesce((select jsonb_agg(role) from public.zp_operational_grants where site_id=p_site and member_id=m.id),'[]'::jsonb),'items',items,'orders',orders,'tables',tables,'cash_session',case when public.zp_can_operate(m.id,p_site,'cash') then (select jsonb_build_object('id',c.id,'opening_xaf',c.opening_xaf,'opened_at',c.opened_at) from public.zp_cash_sessions c where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null) else null end,'plan',public.zp_paid_plan(m.org_id),'server_now',now());end $$;
create or replace function public.zp_floor_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'bill') then raise exception 'DENIED';end if;return jsonb_build_object('staff',case when m.role_code='promoteur' then coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'login',x.login_id,'operations',coalesce((select jsonb_agg(g.role) from public.zp_operational_grants g where g.site_id=p_site and g.member_id=x.id),'[]'::jsonb),'posts',coalesce((select jsonb_agg(g.post) from public.zp_station_grants g where g.site_id=p_site and g.member_id=x.id),'[]'::jsonb))) from public.zp_members x join public.zp_site_scopes sc on sc.member_id=x.id and sc.org_id=x.org_id where x.org_id=m.org_id and x.active and x.role_code='staff' and sc.site_id=p_site),'[]'::jsonb) else '[]'::jsonb end,'zones',coalesce((select jsonb_agg(jsonb_build_object('id',id,'name',name) order by name) from public.zp_zones where org_id=m.org_id and site_id=p_site),'[]'::jsonb),'tables',coalesce((select jsonb_agg(jsonb_build_object('id',id,'label',label,'zone_id',zone_id,'seats',seats,'kind',kind)) from public.zp_tables where org_id=m.org_id and site_id=p_site),'[]'::jsonb),'waitlist',case when public.zp_can_operate(m.id,p_site,'floor') then coalesce((select jsonb_agg(to_jsonb(w) order by w.created_at) from (select id,guest_name,party_size,state,created_at from public.zp_waitlist where org_id=m.org_id and site_id=p_site and state='waiting' order by created_at limit 200)w),'[]'::jsonb) else '[]'::jsonb end,'reservations',case when public.zp_can_operate(m.id,p_site,'floor') then coalesce((select jsonb_agg(to_jsonb(x) order by x.starts_at) from (select id,table_id,guest_name,party_size,starts_at,ends_at,state from public.zp_reservations where org_id=m.org_id and site_id=p_site and ends_at>now()-interval '7 days' order by starts_at limit 200)x),'[]'::jsonb) else '[]'::jsonb end);end $$;

-- Final station snapshot exposes the same table handoff capability as zp_advance_line.
create or replace function public.zp_station_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);
 return jsonb_build_object('server_now',now(),'posts',coalesce((select jsonb_agg(post) from public.zp_station_grants where member_id=m.id and site_id=p_site),'[]'::jsonb),'lines',coalesce((select jsonb_agg(jsonb_build_object('order_id',o.id,'number',o.service_number,'item_id',l.item_id,'name',i.name,'qty',l.qty,'post',l.post,'substation_id',l.substation_id,'substation_label',(select label from public.zp_substations where id=l.substation_id),'state',l.state,'handoff_allowed',(o.channel<>'table' or not exists(select 1 from public.zp_site_modes sm where sm.site_id=p_site and sm.space='snack_bar') or public.zp_can_operate(m.id,p_site,'serve')),'priority',o.priority,'instructions',l.instructions,'guest_served_at',o.guest_served_at,'promised_at',o.promised_at,'initial_promised_at',o.initial_promised_at,'served_at',o.served_at,'status',o.status,'eta_saturated',o.eta_saturated) order by o.priority desc,o.created_at) from public.zp_order_lines l join public.zp_orders o on o.id=l.order_id join public.zp_menu_items i on i.id=l.item_id where l.org_id=m.org_id and l.site_id=p_site and o.status not in ('served','cancelled') and (m.role_code in ('promoteur','manager') or public.zp_can_prepare(m.id,p_site,l.post,l.substation_id))),'[]'::jsonb),'categories',coalesce((select jsonb_agg(jsonb_build_object('category',c.category,'active',coalesce(k.active,true))) from (select distinct i.category from public.zp_menu_items i where i.site_id=p_site and i.org_id=m.org_id and (m.role_code in ('promoteur','manager') or not exists(select 1 from public.zp_menu_items j where j.site_id=p_site and j.org_id=m.org_id and j.category=i.category and not public.zp_can_prepare(m.id,p_site,j.post,j.substation_id)))) c left join public.zp_category_controls k on k.site_id=p_site and k.category=c.category),'[]'::jsonb),'items',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'post',i.post,'substation_id',i.substation_id,'substation_label',(select label from public.zp_substations where id=i.substation_id),'active',i.active,'available_qty',i.available_qty,'sale_limit',i.sale_limit,'kind',i.kind,'available_from',i.available_from,'available_until',i.available_until)) from public.zp_menu_items i where i.org_id=m.org_id and i.site_id=p_site and (m.role_code in ('promoteur','manager') or public.zp_can_prepare(m.id,p_site,i.post,i.substation_id))),'[]'::jsonb));end $$;

do $$ declare t text;f record;begin
 foreach t in array array['zp_operational_grants','zp_operational_grant_events','zp_bill_transfers'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_no_show','zp_station_window','zp_station_limit','zp_release_sale_limit','zp_catalog_base_set','zp_bill_transfer','zp_feedback_complete','zp_operational_grant','zp_can_operate','zp_open_table','zp_close_table','zp_open_cash','zp_close_cash','zp_record_sale','zp_record_group_sale','zp_reserve_table','zp_reservation_transition','zp_waitlist_add','zp_waitlist_transition','zp_table_bill','zp_call_number','zp_create_order','zp_advance_line','zp_business_snapshot','zp_floor_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-cash.sql
-- Multi-drawer and mixed receipt extension; preserves one sale receipt and cost allocation per order.

create table public.zp_cash_desks(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,label text not null check(length(label) between 2 and 100),
 assigned_member uuid not null,created_by uuid not null,created_at timestamptz not null default now(),
 unique(site_id,label),unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),
 foreign key(assigned_member,org_id) references public.zp_members(id,org_id),foreign key(created_by,org_id) references public.zp_members(id,org_id));
alter table public.zp_cash_sessions add column desk_id uuid,add foreign key(desk_id,org_id,site_id) references public.zp_cash_desks(id,org_id,site_id);
drop index public.zp_one_open_cash;
create unique index zp_one_open_cash on public.zp_cash_sessions(site_id) where closed_at is null and desk_id is null;
create unique index zp_one_open_cash_desk on public.zp_cash_sessions(desk_id) where closed_at is null and desk_id is not null;
alter table public.zp_cash_receipts drop constraint zp_cash_receipts_method_check;
alter table public.zp_cash_receipts add constraint zp_cash_receipts_method_check check(method in ('cash','mtn_momo','orange_money','bank','card','mixed'));
create table public.zp_cash_tenders(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,receipt_id uuid not null,
 method text not null check(method in ('cash','mtn_momo','orange_money','bank','card')),amount_xaf bigint not null check(amount_xaf>0),
 reference text,position int not null check(position between 1 and 5),unique(receipt_id,position),
 foreign key(receipt_id,org_id,site_id) references public.zp_cash_receipts(id,org_id,site_id),
 check((method='cash' and reference is null) or (method<>'cash' and reference is not null and length(reference) between 4 and 160)));
create function public.zp_cash_desk_access(p_member uuid,p_cash uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $$
 select exists(select 1 from public.zp_cash_sessions c join public.zp_members m on m.id=p_member and m.org_id=c.org_id left join public.zp_cash_desks d on d.id=c.desk_id where c.id=p_cash and (c.desk_id is null or d.assigned_member=m.id or m.role_code='promoteur'));
$$;
create function public.zp_cash_desk_add(p_access text,p_site uuid,p_label text,p_member uuid) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' or not public.zp_can_operate(p_member,p_site,'cash') or not exists(select 1 from public.zp_members x join public.zp_site_scopes sc on sc.member_id=x.id and sc.org_id=x.org_id where x.id=p_member and x.org_id=m.org_id and x.active and sc.site_id=p_site) then raise exception 'DENIED';end if;
 insert into public.zp_cash_desks(org_id,site_id,label,assigned_member,created_by) values(m.org_id,p_site,trim(p_label),p_member,m.id) returning id into i;return i;end $$;
create function public.zp_cash_desk_open(p_access text,p_site uuid,p_desk uuid,p_opening bigint) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;d public.zp_cash_desks;i uuid;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') or p_opening is null or p_opening not between 0 and 2147483647 then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into d from public.zp_cash_desks where id=p_desk and org_id=m.org_id and site_id=p_site;
 if d.id is null or (d.assigned_member<>m.id and m.role_code<>'promoteur') then raise exception 'DENIED';end if;
 insert into public.zp_cash_sessions(org_id,site_id,desk_id,opened_by,opening_xaf) values(m.org_id,p_site,d.id,m.id,p_opening) returning id into i;return i;end $$;
create function public.zp_cash_desks_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 return jsonb_build_object('desks',coalesce((select jsonb_agg(jsonb_build_object('id',d.id,'label',d.label,'assigned_member',d.assigned_member,'cash_id',c.id,'opening_xaf',c.opening_xaf) order by d.label) from public.zp_cash_desks d left join public.zp_cash_sessions c on c.desk_id=d.id and c.closed_at is null where d.org_id=m.org_id and d.site_id=p_site and (d.assigned_member=m.id or m.role_code='promoteur')),'[]'::jsonb),
 'members',case when m.role_code='promoteur' then coalesce((select jsonb_agg(jsonb_build_object('id',x.id,'login',x.login_id) order by x.login_id) from public.zp_members x join public.zp_site_scopes sc on sc.member_id=x.id and sc.org_id=x.org_id where x.org_id=m.org_id and x.active and sc.site_id=p_site and public.zp_can_operate(x.id,p_site,'cash')),'[]'::jsonb) else '[]'::jsonb end);end $$;
create function public.zp_record_mixed_sale(p_access text,p_site uuid,p_cash uuid,p_order uuid,p_request uuid,p_tenders jsonb) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;o public.zp_orders;old public.zp_cash_receipts;line jsonb;normalized jsonb:='[]';old_tenders jsonb;method text;ref text;amt bigint;total bigint:=0;rid uuid;pos int:=0;begin
 m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 if p_request is null or jsonb_typeof(p_tenders) is distinct from 'array' then raise exception 'INVALID_TENDERS';end if;
 if jsonb_array_length(p_tenders) not between 2 and 5 then raise exception 'INVALID_TENDERS';end if;
 for line in select value from jsonb_array_elements(p_tenders) loop
  if jsonb_typeof(line)<>'object' or coalesce(line->>'amount_xaf','') !~ '^[1-9][0-9]{0,9}$' then raise exception 'INVALID_TENDERS';end if;
  method:=line->>'method';amt:=(line->>'amount_xaf')::bigint;ref:=case when method='cash' then null else trim(line->>'reference') end;
  if method is null or method not in ('cash','mtn_momo','orange_money','bank','card') or amt>2147483647 or (method<>'cash' and (ref is null or length(ref) not between 4 and 160)) then raise exception 'INVALID_TENDERS';end if;
  normalized:=normalized||jsonb_build_array(jsonb_build_object('method',method,'amount_xaf',amt,'reference',ref));total:=total+amt;
 end loop;
 -- Multiple payers may use the same method. The total must still match the order; noncash references remain unique and a single receipt posts the sale and COGS.
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into c from public.zp_cash_sessions where id=p_cash and org_id=m.org_id and site_id=p_site for update;if c.id is null or not public.zp_cash_desk_access(m.id,c.id) then raise exception 'DENIED';end if;
 select * into old from public.zp_cash_receipts where member_id=m.id and request_id=p_request;
 if old.id is not null then
  select jsonb_agg(jsonb_build_object('method',t.method,'amount_xaf',t.amount_xaf,'reference',t.reference) order by t.position) into old_tenders from public.zp_cash_tenders t where t.receipt_id=old.id;
  if (old.site_id,old.cash_id,old.order_id,old.method,old_tenders) is distinct from (p_site,p_cash,p_order,'mixed',normalized) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;
 if o.id is null or o.status<>'served' or o.total_xaf<>total or exists(select 1 from public.zp_cash_receipts where order_id=p_order) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 insert into public.zp_cash_receipts(org_id,site_id,cash_id,order_id,member_id,request_id,method,amount_xaf,reference) values(m.org_id,p_site,c.id,o.id,m.id,p_request,'mixed',total,null) returning id into rid;
 for line in select value from jsonb_array_elements(normalized) loop
  method:=line->>'method';amt:=(line->>'amount_xaf')::bigint;ref:=line->>'reference';pos:=pos+1;
  if method<>'cash' then insert into public.zp_settlement_references values(m.org_id,method,ref);end if;
  insert into public.zp_cash_tenders(org_id,site_id,receipt_id,method,amount_xaf,reference,position) values(m.org_id,p_site,rid,method,amt,ref,pos);
 end loop;return rid;end $$;
create or replace function public.zp_close_cash(p_access text,p_site uuid,p_cash uuid,p_counted bigint) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;expected bigint;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') or p_counted<0 or p_counted is null then raise exception 'DENIED';end if;
 select * into c from public.zp_cash_sessions where id=p_cash and site_id=p_site and org_id=m.org_id for update;if c.id is null or not public.zp_cash_desk_access(m.id,c.id) then raise exception 'DENIED';end if;
 if c.closed_at is not null then if c.counted_xaf<>p_counted then raise exception 'CASH_CLOSED';end if;expected:=c.expected_xaf;
 else select c.opening_xaf+coalesce((select sum(amount_xaf) from public.zp_cash_receipts where cash_id=p_cash and method='cash'),0)+coalesce((select sum(t.amount_xaf) from public.zp_cash_tenders t join public.zp_cash_receipts r on r.id=t.receipt_id where r.cash_id=p_cash and t.method='cash'),0) into expected;
 update public.zp_cash_sessions set closed_at=clock_timestamp(),closed_by=m.id,counted_xaf=p_counted,expected_xaf=expected where id=p_cash;end if;
 return jsonb_build_object('expected_xaf',expected,'counted_xaf',p_counted,'variance_xaf',p_counted-expected);end $$;
create or replace function public.zp_record_sale(p_access text,p_site uuid,p_cash uuid,p_order uuid,p_request uuid,p_method text,p_amount bigint,p_ref text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;o public.zp_orders;r public.zp_cash_receipts;rid uuid;begin
 m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 p_ref:=case when p_method='cash' then null else trim(p_ref) end;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into c from public.zp_cash_sessions where id=p_cash and site_id=p_site and org_id=m.org_id for update;if c.id is null or not public.zp_cash_desk_access(m.id,c.id) then raise exception 'DENIED';end if;
 select * into r from public.zp_cash_receipts where member_id=m.id and request_id=p_request;
 if r.id is not null then if (r.cash_id,r.order_id,r.method,r.amount_xaf,r.reference) is distinct from (p_cash,p_order,p_method,p_amount,p_ref) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return r.id;end if;
 if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;
 if o.id is null or o.status<>'served' or exists(select 1 from public.zp_cash_receipts where order_id=p_order) or p_amount is distinct from o.total_xaf or p_amount<=0 or (p_method<>'cash' and length(trim(coalesce(p_ref,'')))<4) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 if p_method<>'cash' then insert into public.zp_settlement_references values(m.org_id,p_method,p_ref);end if;
 insert into public.zp_cash_receipts(org_id,site_id,cash_id,order_id,member_id,request_id,method,amount_xaf,reference) values(m.org_id,p_site,c.id,o.id,m.id,p_request,p_method,p_amount,p_ref) returning id into rid;return rid;end $$;
create or replace function public.zp_record_group_sale(p_access text,p_site uuid,p_cash uuid,p_session uuid,p_orders uuid[],p_request uuid,p_method text,p_amount bigint,p_ref text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;g public.zp_payment_groups;c public.zp_cash_sessions;o record;ids uuid[];total bigint;gid uuid;begin
 m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 if p_orders is null or cardinality(p_orders) not between 1 and 50 or p_method is null or p_method not in ('cash','mtn_momo','orange_money','bank','card') or p_amount is null or p_amount<=0 then raise exception 'INVALID_GROUP';end if;
 select array_agg(distinct x order by x) into ids from unnest(p_orders) x;
 if cardinality(ids)<>cardinality(p_orders) or array_position(ids,null) is not null then raise exception 'INVALID_GROUP';end if;
 p_ref:=case when p_method='cash' then null else trim(p_ref) end;
 if p_method<>'cash' and (p_ref is null or length(p_ref) not between 4 and 160) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into g from public.zp_payment_groups where member_id=m.id and request_id=p_request;
 if g.id is not null then if (g.site_id,g.cash_id,g.table_session_id,g.order_ids,g.method,g.amount_xaf,g.reference) is distinct from (p_site,p_cash,p_session,ids,p_method,p_amount,p_ref) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return g.id;end if;
 select * into c from public.zp_cash_sessions where id=p_cash and org_id=m.org_id and site_id=p_site for update;
 if c.id is null or not public.zp_cash_desk_access(m.id,c.id) then raise exception 'DENIED';end if;if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 if not exists(select 1 from public.zp_table_sessions where id=p_session and org_id=m.org_id and site_id=p_site and closed_at is null) then raise exception 'DENIED';end if;
 perform 1 from public.zp_orders where id=any(ids) and org_id=m.org_id and site_id=p_site order by id for update;
 if (select count(*) from public.zp_orders where id=any(ids) and org_id=m.org_id and site_id=p_site and coalesce(billing_session_id,table_session_id)=p_session and status='served' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=zp_orders.id))<>cardinality(ids) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 select sum(total_xaf) into total from public.zp_orders where id=any(ids);
 if p_amount is distinct from total then raise exception 'SALE_NOT_SETTLEABLE';end if;
 if p_method<>'cash' then insert into public.zp_settlement_references values(m.org_id,p_method,p_ref);end if;
 insert into public.zp_payment_groups(org_id,site_id,cash_id,table_session_id,member_id,request_id,order_ids,method,reference,amount_xaf) values(m.org_id,p_site,p_cash,p_session,m.id,p_request,ids,p_method,p_ref,p_amount) returning id into gid;
 for o in select id,total_xaf from public.zp_orders where id=any(ids) order by id loop
 insert into public.zp_cash_receipts(org_id,site_id,cash_id,order_id,member_id,request_id,method,amount_xaf,reference,payment_group_id) values(m.org_id,p_site,p_cash,o.id,m.id,gen_random_uuid(),p_method,o.total_xaf,p_ref,gid);
 end loop;return gid;end $$;
create or replace function public.zp_business_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;mode jsonb;items jsonb;orders jsonb;tables jsonb;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'order') then raise exception 'DENIED';end if;
 select to_jsonb(s) into mode from public.zp_site_modes s where s.site_id=p_site and s.org_id=m.org_id;
 select coalesce(jsonb_agg(to_jsonb(i)||jsonb_build_object('sellable_qty',public.zp_sellable_qty(i.id),'channels',jsonb_build_object('table',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'table'),'qty',public.zp_sellable_channel_qty(i.id,'table'),'groups',public.zp_formula_groups_view(i.id,'table')),'counter',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'counter'),'qty',public.zp_sellable_channel_qty(i.id,'counter'),'groups',public.zp_formula_groups_view(i.id,'counter')),'takeaway',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'takeaway'),'qty',public.zp_sellable_channel_qty(i.id,'takeaway'),'groups',public.zp_formula_groups_view(i.id,'takeaway')))) order by i.name),'[]'::jsonb) into items from public.zp_menu_items i where i.site_id=p_site and i.org_id=m.org_id;
 select coalesce(jsonb_agg(x.data),'[]'::jsonb) into orders from (select jsonb_build_object('id',o.id,'number',o.service_number,'table_session_id',o.table_session_id,'initial_promised_at',o.initial_promised_at,'guest_served_at',o.guest_served_at,'priority',o.priority,'called_at',o.called_at,'no_show_at',o.no_show_at,'eta_saturated',o.eta_saturated,'channel',o.channel,'status',o.status,'total_xaf',o.total_xaf,'paid',exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id),'promised_at',o.promised_at,'served_at',o.served_at,'created_at',o.created_at,'commercial_lines',o.commercial_lines,'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'post',l.post,'state',l.state,'line_total_xaf',l.line_total_xaf,'instructions',l.instructions)) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id)) data from public.zp_orders o where o.site_id=p_site and o.org_id=m.org_id order by case when o.status in ('received','preparing','ready') then 0 else 1 end,o.priority desc,case when o.status in ('received','preparing','ready') then o.created_at end, o.created_at desc limit 100) x;
 select coalesce(jsonb_agg(jsonb_build_object('id',t.id,'label',t.label,'kind',t.kind,'session_id',(select id from public.zp_table_sessions s where s.table_id=t.id and s.closed_at is null))),'[]'::jsonb) into tables from public.zp_tables t where t.site_id=p_site and t.org_id=m.org_id;
 return jsonb_build_object('mode',mode,'operation_roles',coalesce((select jsonb_agg(role) from public.zp_operational_grants where site_id=p_site and member_id=m.id),'[]'::jsonb),'items',items,'orders',orders,'tables',tables,'cash_session',case when public.zp_can_operate(m.id,p_site,'cash') then (select jsonb_build_object('id',c.id,'opening_xaf',c.opening_xaf,'opened_at',c.opened_at) from public.zp_cash_sessions c where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null and c.desk_id is null) else null end,'plan',public.zp_paid_plan(m.org_id),'server_now',now());end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_cash_desks','zp_cash_tenders'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_cash_desk_access','zp_cash_desk_add','zp_cash_desk_open','zp_cash_desks_snapshot','zp_record_mixed_sale') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-prepared-transfer.sql
-- Same family transfer scope/approval pattern, with exact cost of prepared portions.

create table public.zp_prepared_transfers(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,source_site uuid not null,destination_site uuid not null,
 source_batch uuid not null,destination_item uuid not null,requested_by uuid not null,request_id uuid not null,
 servings int not null check(servings between 1 and 10000),state text not null default 'requested' check(state in ('requested','approved','in_transit','received','cancelled')),
 transferred_cost bigint check(transferred_cost>=0),received_servings int check(received_servings between 0 and servings),received_cost bigint check(received_cost between 0 and transferred_cost),
 destination_batch uuid unique,reason text,approved_by uuid,dispatched_by uuid,received_by uuid,cancelled_by uuid,
 approved_at timestamptz,dispatched_at timestamptz,received_at timestamptz,cancelled_at timestamptz,created_at timestamptz not null default now(),
 check(source_site<>destination_site),unique(requested_by,request_id),
 foreign key(source_site,org_id) references public.zp_site_modes(site_id,org_id),foreign key(destination_site,org_id) references public.zp_site_modes(site_id,org_id),
 foreign key(source_batch,org_id,source_site) references public.zp_production_batches(id,org_id,site_id),
 foreign key(destination_item,org_id,destination_site) references public.zp_menu_items(id,org_id,site_id),
 foreign key(destination_batch,org_id,destination_site) references public.zp_production_batches(id,org_id,site_id),
 foreign key(requested_by,org_id) references public.zp_members(id,org_id),foreign key(approved_by,org_id) references public.zp_members(id,org_id),
 foreign key(dispatched_by,org_id) references public.zp_members(id,org_id),foreign key(received_by,org_id) references public.zp_members(id,org_id),foreign key(cancelled_by,org_id) references public.zp_members(id,org_id));
create function public.zp_prepared_match(p_source uuid,p_destination uuid,p_org uuid,p_src_site uuid,p_dst_site uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $$
 select exists(select 1 from public.zp_production_batches b join public.zp_menu_items s on s.id=b.item_id join public.zp_menu_items d on d.id=p_destination where b.id=p_source and b.org_id=p_org and b.site_id=p_src_site and d.org_id=p_org and d.site_id=p_dst_site and s.sku<>'' and s.sku=d.sku and s.sale_unit=d.sale_unit and s.kind<>'formula' and d.kind<>'formula' and d.active and exists(select 1 from public.zp_recipe_components c where c.item_id=d.id and c.org_id=p_org and c.site_id=p_dst_site));
$$;
create function public.zp_prepared_transfer_request(p_access text,p_site uuid,p_destination uuid,p_batch uuid,p_item uuid,p_request uuid,p_servings int) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;d public.zp_members;x public.zp_prepared_transfers;i uuid;begin
 m:=public.zp_transfer_actor(p_access,p_site);d:=public.zp_transfer_actor(p_access,p_destination);
 if m.id<>d.id or p_site=p_destination then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_prepared_transfers where requested_by=m.id and request_id=p_request;
 if x.id is not null then
  if (x.source_site,x.destination_site,x.source_batch,x.destination_item,x.servings) is distinct from (p_site,p_destination,p_batch,p_item,p_servings) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;
 end if;
 if p_request is null or p_servings is null or p_servings not between 1 and 10000 or not public.zp_prepared_match(p_batch,p_item,m.org_id,p_site,p_destination) then raise exception 'TRANSFER_ITEM_MISMATCH';end if;
 insert into public.zp_prepared_transfers(org_id,source_site,destination_site,source_batch,destination_item,requested_by,request_id,servings) values(m.org_id,p_site,p_destination,p_batch,p_item,m.id,p_request,p_servings) returning id into i;return i;end $$;
create function public.zp_prepared_transfer_decide(p_access text,p_site uuid,p_id uuid,p_decision text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_prepared_transfers;begin m:=public.zp_transfer_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 select * into x from public.zp_prepared_transfers where id=p_id and org_id=m.org_id and source_site=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if p_decision='approved' then if x.state='approved' then return x.state;end if;if x.state<>'requested' then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_prepared_transfers set state='approved',approved_by=m.id,approved_at=now() where id=x.id;
 elsif p_decision='cancelled' then if x.state='cancelled' then return x.state;end if;if x.state not in ('requested','approved') then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_prepared_transfers set state='cancelled',cancelled_by=m.id,cancelled_at=now() where id=x.id;
 else raise exception 'INVALID_TRANSITION';end if;return p_decision;end $$;
create function public.zp_prepared_transfer_dispatch(p_access text,p_site uuid,p_id uuid) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_prepared_transfers;b public.zp_production_batches;item public.zp_menu_items;c bigint;begin m:=public.zp_transfer_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_prepared_transfers where id=p_id and org_id=m.org_id and source_site=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if x.state='in_transit' then return x.state;end if;if x.state<>'approved' then raise exception 'INVALID_TRANSITION';end if;
 if not public.zp_prepared_match(x.source_batch,x.destination_item,m.org_id,p_site,x.destination_site) then raise exception 'TRANSFER_ITEM_MISMATCH';end if;
 select * into b from public.zp_production_batches where id=x.source_batch and org_id=m.org_id and site_id=p_site for update;
 select * into item from public.zp_menu_items where id=b.item_id and org_id=m.org_id and site_id=p_site for update;
 if b.remaining_servings<x.servings or item.available_qty<x.servings or item.sale_limit is not null or exists(select 1 from public.zp_order_lines l join public.zp_orders o on o.id=l.order_id where l.item_id=item.id and o.status<>'cancelled' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id)) then raise exception 'PREPARED_TRANSFER_STOCK_RESERVED';end if;
 c:=case when b.remaining_servings=x.servings then b.remaining_cost_xaf else floor(b.remaining_cost_xaf::numeric*x.servings/b.remaining_servings)::bigint end;
 update public.zp_production_batches set remaining_servings=remaining_servings-x.servings,remaining_cost_xaf=remaining_cost_xaf-c where id=b.id;
 update public.zp_menu_items set available_qty=available_qty-x.servings where id=item.id;
 update public.zp_prepared_transfers set state='in_transit',transferred_cost=c,dispatched_at=now(),dispatched_by=m.id where id=x.id;return 'in_transit';end $$;
create function public.zp_prepared_transfer_receive(p_access text,p_site uuid,p_id uuid,p_servings int,p_reason text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_prepared_transfers;b uuid;c bigint;why text:=trim(coalesce(p_reason,''));begin m:=public.zp_transfer_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_prepared_transfers where id=p_id and org_id=m.org_id and destination_site=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if x.state='received' then if (x.received_servings,x.reason) is distinct from (p_servings,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return jsonb_build_object('id',x.id,'received_cost',x.received_cost,'loss_cost',x.transferred_cost-x.received_cost);end if;
 if x.state<>'in_transit' then raise exception 'INVALID_TRANSITION';end if;
 if p_servings is null or p_servings not between 0 and x.servings or length(why)>500 or (p_servings<>x.servings and length(why)<5) then raise exception 'TRANSFER_COUNT_REVIEW';end if;
 if not public.zp_prepared_match(x.source_batch,x.destination_item,m.org_id,x.source_site,p_site) then raise exception 'TRANSFER_ITEM_MISMATCH';end if;
 c:=case when p_servings=x.servings then x.transferred_cost else floor(x.transferred_cost::numeric*p_servings/x.servings)::bigint end;
 if p_servings>0 then
  insert into public.zp_production_batches(org_id,site_id,item_id,member_id,request_id,servings,cost_xaf,remaining_servings,remaining_cost_xaf) values(m.org_id,p_site,x.destination_item,m.id,gen_random_uuid(),p_servings,c,p_servings,c) returning id into b;
  update public.zp_menu_items set available_qty=available_qty+p_servings where id=x.destination_item and org_id=m.org_id and site_id=p_site;
 end if;
 update public.zp_prepared_transfers set state='received',received_servings=p_servings,received_cost=c,destination_batch=b,reason=why,received_at=now(),received_by=m.id where id=x.id;
 return jsonb_build_object('id',x.id,'received_cost',c,'loss_cost',x.transferred_cost-c);end $$;
create function public.zp_prepared_transfer_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_transfer_actor(p_access,p_site);
 return jsonb_build_object('site_id',p_site,'batches',coalesce((select jsonb_agg(jsonb_build_object('id',b.id,'item_id',i.id,'name',i.name,'sku',i.sku,'unit',i.sale_unit,'remaining_servings',b.remaining_servings,'remaining_cost_xaf',b.remaining_cost_xaf)) from public.zp_production_batches b join public.zp_menu_items i on i.id=b.item_id where b.org_id=m.org_id and b.site_id=p_site and b.remaining_servings>0 and i.sku<>''),'[]'::jsonb),
 'sites',coalesce((select jsonb_agg(jsonb_build_object('id',s.id,'name',s.name,'items',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'sku',i.sku,'unit',i.sale_unit)) from public.zp_menu_items i where i.org_id=m.org_id and i.site_id=s.id and i.sku<>'' and i.active and i.kind<>'formula' and exists(select 1 from public.zp_recipe_components c where c.item_id=i.id)),'[]'::jsonb))) from public.zp_sites s join public.zp_site_scopes sc on sc.site_id=s.id and sc.org_id=s.org_id and sc.member_id=m.id join public.zp_site_modes sm on sm.site_id=s.id and sm.org_id=s.org_id where s.org_id=m.org_id and s.active and s.id<>p_site),'[]'::jsonb),
 'transfers',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select t.id,t.source_site,t.destination_site,t.source_batch,t.destination_item,t.servings,t.state,t.transferred_cost,t.received_servings,t.received_cost,t.reason,t.created_at,b.recipe_version_id as source_recipe_version_id from public.zp_prepared_transfers t join public.zp_production_batches b on b.id=t.source_batch where t.org_id=m.org_id and (t.source_site=p_site or t.destination_site=p_site) order by t.created_at desc limit 200)x),'[]'::jsonb));end $$;
alter table public.zp_prepared_transfers enable row level security;
revoke all on public.zp_prepared_transfers from public,anon,authenticated;
grant select,insert,update,delete on public.zp_prepared_transfers to service_role;
do $$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_prepared_match','zp_prepared_transfer_request','zp_prepared_transfer_decide','zp_prepared_transfer_dispatch','zp_prepared_transfer_receive','zp_prepared_transfer_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-ledger.sql
-- ZIPPLE accounting: reuse NAXA exact double-entry model, no default tax/account mapping.
-- Only confirmed source events, human posting, immutable entries, site-scoped closing.

create table public.zp_ledger_accounts(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,code text not null check(length(code) between 1 and 30),
 label text not null check(length(label) between 2 and 160),section text not null check(length(section) between 2 and 80),
 member_id uuid not null,created_at timestamptz not null default now(),unique(site_id,code),unique(id,org_id,site_id),
 foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_ledger_entries(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,source_kind text not null,source_id uuid not null,
 entry_date date not null,journal_code text not null check(length(journal_code) between 1 and 30),label text not null check(length(label) between 5 and 250),
 debit_account uuid not null,credit_account uuid not null,amount_xaf bigint not null check(amount_xaf>0),member_id uuid not null,request_id uuid not null,
 created_at timestamptz not null default now(),check(debit_account<>credit_account),unique(site_id,source_kind,source_id),unique(member_id,request_id),
 foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),
 foreign key(debit_account,org_id,site_id) references public.zp_ledger_accounts(id,org_id,site_id),
 foreign key(credit_account,org_id,site_id) references public.zp_ledger_accounts(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_ledger_closures(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,through_date date not null,
 member_id uuid not null,reason text not null check(length(reason) between 5 and 250),created_at timestamptz not null default now(),
 unique(site_id,through_date),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id));
create view public.zp_ledger_sources with (security_invoker=true) as
 select org_id,site_id,'sale'::text as kind,id as source_id,(created_at at time zone 'Africa/Douala')::date as entry_date,amount_xaf,'Sale receipt'::text as label from public.zp_cash_receipts
 union all select r.org_id,r.site_id,'sale_cost',r.id,(r.created_at at time zone 'Africa/Douala')::date,sum(c.cost_xaf)::bigint,'Cost of sale' from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id group by r.id,r.org_id,r.site_id,r.created_at having count(*)=count(c.cost_xaf) and sum(c.cost_xaf)>0
 union all select org_id,site_id,'purchase_receipt',id,(created_at at time zone 'Africa/Douala')::date,cost_xaf,'Purchase receipt' from public.zp_purchase_receipts where cost_xaf>0
 union all select org_id,site_id,'supplier_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Supplier payment' from public.zp_supplier_payments
 union all select org_id,site_id,'expense',id,expense_date,amount_xaf,label from public.zp_expenses
 union all select org_id,site_id,'inventory_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_inventory_counts where loss_cost>0
 union all select org_id,site_id,'deposit_'||direction,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Packaging deposit/refund' from public.zp_container_finance;
revoke all on public.zp_ledger_sources from public,anon,authenticated;
grant select on public.zp_ledger_sources to service_role;
create function public.zp_ledger_owner(p_access text,p_site uuid) returns public.zp_members language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;return m;end $$;
create function public.zp_ledger_account_add(p_access text,p_site uuid,p_code text,p_label text,p_section text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;begin m:=public.zp_ledger_owner(p_access,p_site);
 insert into public.zp_ledger_accounts(org_id,site_id,code,label,section,member_id) values(m.org_id,p_site,upper(trim(p_code)),trim(p_label),trim(p_section),m.id) returning id into i;return i;end $$;
create function public.zp_ledger_post(p_access text,p_site uuid,p_kind text,p_source uuid,p_request uuid,p_journal text,p_debit uuid,p_credit uuid,p_label text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_ledger_sources;old public.zp_ledger_entries;i uuid;j text:=upper(trim(coalesce(p_journal,'')));lbl text:=trim(coalesce(p_label,''));begin m:=public.zp_ledger_owner(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into old from public.zp_ledger_entries where member_id=m.id and request_id=p_request;
 if old.id is not null then
  if (old.site_id,old.source_kind,old.source_id,old.journal_code,old.debit_account,old.credit_account,old.label) is distinct from (p_site,p_kind,p_source,j,p_debit,p_credit,lbl) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 select * into x from public.zp_ledger_sources where org_id=m.org_id and site_id=p_site and kind=p_kind and source_id=p_source;
 if x.source_id is null then raise exception 'LEDGER_SOURCE_UNAVAILABLE';end if;
 if p_request is null or p_debit is null or p_credit is null or p_debit=p_credit or length(j) not between 1 and 30 or length(lbl) not between 5 and 250 then raise exception 'INVALID_LEDGER_ENTRY';end if;
 if (select count(*) from public.zp_ledger_accounts where org_id=m.org_id and site_id=p_site and id in (p_debit,p_credit))<>2 then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_ledger_entries where site_id=p_site and source_kind=p_kind and source_id=p_source) then raise exception 'LEDGER_SOURCE_ALREADY_POSTED';end if;
 if exists(select 1 from public.zp_ledger_closures where org_id=m.org_id and site_id=p_site and through_date>=x.entry_date) then raise exception 'LEDGER_PERIOD_CLOSED';end if;
 insert into public.zp_ledger_entries(org_id,site_id,source_kind,source_id,entry_date,journal_code,label,debit_account,credit_account,amount_xaf,member_id,request_id)
 values(m.org_id,p_site,p_kind,p_source,x.entry_date,j,lbl,p_debit,p_credit,x.amount_xaf,m.id,p_request) returning id into i;return i;end $$;
create function public.zp_ledger_close(p_access text,p_site uuid,p_through date,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;begin m:=public.zp_ledger_owner(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 if p_through is null or p_through>=(now() at time zone 'Africa/Douala')::date or length(trim(coalesce(p_reason,''))) not between 5 and 250 then raise exception 'INVALID_LEDGER_CLOSE';end if;
 if exists(select 1 from public.zp_ledger_closures where org_id=m.org_id and site_id=p_site and through_date>=p_through) then raise exception 'LEDGER_PERIOD_CLOSED';end if;
 if exists(select 1 from public.zp_ledger_sources s where s.org_id=m.org_id and s.site_id=p_site and s.entry_date<=p_through and not exists(select 1 from public.zp_ledger_entries e where e.site_id=s.site_id and e.source_kind=s.kind and e.source_id=s.source_id)) then raise exception 'LEDGER_UNPOSTED_SOURCES';end if;
 if exists(select 1 from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id where r.org_id=m.org_id and r.site_id=p_site and (r.created_at at time zone 'Africa/Douala')::date<=p_through and c.cost_xaf is null) then raise exception 'LEDGER_UNKNOWN_COST';end if;
 insert into public.zp_ledger_closures(org_id,site_id,through_date,member_id,reason) values(m.org_id,p_site,p_through,m.id,trim(p_reason)) returning id into i;return i;end $$;
create function public.zp_ledger_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_ledger_owner(p_access,p_site);
 return jsonb_build_object('accounts',coalesce((select jsonb_agg(jsonb_build_object('id',id,'code',code,'label',label,'section',section) order by code) from public.zp_ledger_accounts where org_id=m.org_id and site_id=p_site),'[]'::jsonb),
 'entries',coalesce((select jsonb_agg(to_jsonb(e) order by e.entry_date,e.created_at) from (select id,source_kind,source_id,entry_date,journal_code,label,debit_account,credit_account,amount_xaf::text as amount_xaf,created_at from public.zp_ledger_entries where org_id=m.org_id and site_id=p_site)e),'[]'::jsonb),
 'pending',coalesce((select jsonb_agg(to_jsonb(s) order by s.entry_date,s.source_id) from (select kind,source_id,entry_date,amount_xaf::text as amount_xaf,label from public.zp_ledger_sources x where x.org_id=m.org_id and x.site_id=p_site and not exists(select 1 from public.zp_ledger_entries e where e.site_id=x.site_id and e.source_kind=x.kind and e.source_id=x.source_id))s),'[]'::jsonb),
 'closed_through',(select max(through_date) from public.zp_ledger_closures where org_id=m.org_id and site_id=p_site),
 'unknown_cost_receipts',(select count(distinct r.id) from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id where r.org_id=m.org_id and r.site_id=p_site and c.cost_xaf is null));end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_ledger_accounts','zp_ledger_entries','zp_ledger_closures'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_ledger_owner','zp_ledger_account_add','zp_ledger_post','zp_ledger_close','zp_ledger_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;
-- Expense dates are user supplied: prevent retroactive changes to a closed accounting period.
create function public.zp_guard_closed_expense() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
begin
 perform 1 from public.zp_site_modes where site_id=new.site_id for update;
 if exists(select 1 from public.zp_ledger_closures where org_id=new.org_id and site_id=new.site_id and through_date>=new.expense_date) then raise exception 'LEDGER_PERIOD_CLOSED';end if;
 return new;
end $$;
create trigger zp_guard_closed_expense before insert on public.zp_expenses for each row execute function public.zp_guard_closed_expense();
revoke all on function public.zp_guard_closed_expense() from public,anon,authenticated;
grant execute on function public.zp_guard_closed_expense() to service_role;

-- Source docs/apps/zipple/n2-n5/bulk3-credit.sql
-- Reuse confirmed sale/COGS identity; a credit sale is not a treasury receipt.

alter table public.zp_cash_receipts drop constraint zp_cash_receipts_method_check;
alter table public.zp_cash_receipts add constraint zp_cash_receipts_method_check check(method in ('cash','mtn_momo','orange_money','bank','card','mixed','credit'));
create table public.zp_credit_accounts(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,customer_id uuid not null,
 limit_xaf bigint not null check(limit_xaf between 1 and 2147483647),created_by uuid not null,created_at timestamptz not null default now(),
 unique(site_id,customer_id),unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),
 foreign key(customer_id,org_id) references public.zp_customers(id,org_id),foreign key(created_by,org_id) references public.zp_members(id,org_id));
create table public.zp_credit_sales(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,account_id uuid not null,order_id uuid not null unique,
 receipt_id uuid not null unique,member_id uuid not null,request_id uuid not null,due_on date not null,reason text not null check(length(reason) between 5 and 500),
 amount_xaf bigint not null check(amount_xaf>0),paid_xaf bigint not null default 0 check(paid_xaf>=0 and paid_xaf<=amount_xaf),refunded_xaf bigint not null default 0 check(refunded_xaf>=0 and refunded_xaf<=paid_xaf),credit_note_xaf bigint not null default 0 check(credit_note_xaf>=0 and credit_note_xaf<=amount_xaf),balance_xaf bigint generated always as (amount_xaf-paid_xaf+refunded_xaf-credit_note_xaf) stored check(balance_xaf>=0),
 created_at timestamptz not null default now(),unique(member_id,request_id),unique(id,org_id,site_id),
 foreign key(account_id,org_id,site_id) references public.zp_credit_accounts(id,org_id,site_id),foreign key(order_id,org_id,site_id) references public.zp_orders(id,org_id,site_id),
 foreign key(receipt_id,org_id,site_id) references public.zp_cash_receipts(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_credit_payments(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,sale_id uuid not null,cash_id uuid not null,member_id uuid not null,request_id uuid not null,
 amount_xaf bigint not null check(amount_xaf between 1 and 2147483647),method text not null check(method in ('cash','mtn_momo','orange_money','bank','card')),
 reference text,created_at timestamptz not null default now(),unique(member_id,request_id),
 foreign key(sale_id,org_id,site_id) references public.zp_credit_sales(id,org_id,site_id),foreign key(cash_id,org_id,site_id) references public.zp_cash_sessions(id,org_id,site_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id),
 check((method='cash' and reference is null) or (method<>'cash' and reference is not null and length(reference) between 4 and 160)));

-- Shared bills reuse the existing receivable/collection and sale-cost machinery.
-- A null account is a temporary bill, not an authorized customer credit account.
alter table public.zp_credit_sales alter column account_id drop not null,add column split_mode text,
 add constraint zp_credit_sale_kind check ((account_id is not null and split_mode is null) or (account_id is null and split_mode in ('amount','items') and split_mode is not null));
create table public.zp_split_parts(
 payment_id uuid primary key references public.zp_credit_payments(id),org_id uuid not null,site_id uuid not null,
 sale_id uuid not null,payer text not null check(length(payer) between 1 and 80),
 allocations jsonb not null check(jsonb_typeof(allocations)='array'),
 foreign key(sale_id,org_id,site_id) references public.zp_credit_sales(id,org_id,site_id));
alter table public.zp_split_parts enable row level security;
revoke all on public.zp_split_parts from public,anon,authenticated;
grant select,insert on public.zp_split_parts to service_role;
create function public.zp_split_lines(p_order uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $split$
 select coalesce(jsonb_agg(jsonb_build_object('line_no',x.n,'name',x.line->>'name','qty',(x.line->>'qty')::int,'price_xaf',(x.line->>'price_xaf')::bigint,'choices',x.line->'choices','remaining_qty',(x.line->>'qty')::int-coalesce((select sum(a.qty) from public.zp_split_parts p join public.zp_credit_sales s on s.id=p.sale_id cross join lateral jsonb_to_recordset(p.allocations) as a(line_no int,qty int) where s.order_id=o.id and a.line_no=x.n),0)) order by x.n),'[]'::jsonb)
 from public.zp_orders o cross join lateral jsonb_array_elements(o.commercial_lines) with ordinality as x(line,n) where o.id=p_order;
$split$;
create function public.zp_split_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $split$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);
 if not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 return jsonb_build_object('cash_sessions',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'label',coalesce(d.label,'Caisse principale')) order by d.label nulls first) from public.zp_cash_sessions c left join public.zp_cash_desks d on d.id=c.desk_id where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null and public.zp_cash_desk_access(m.id,c.id)),'[]'::jsonb),
 'orders',coalesce((select jsonb_agg(to_jsonb(v) order by v.number) from (select o.id,o.service_number number,o.total_xaf,coalesce(s.balance_xaf,o.total_xaf) balance_xaf,s.split_mode,public.zp_split_lines(o.id) lines,coalesce((select jsonb_agg(jsonb_build_object('id',p.id,'payer',k.payer,'amount_xaf',p.amount_xaf,'method',p.method,'reference',p.reference,'allocations',k.allocations,'created_at',p.created_at) order by p.created_at,p.id) from public.zp_split_parts k join public.zp_credit_payments p on p.id=k.payment_id where k.sale_id=s.id),'[]'::jsonb) parts from public.zp_orders o left join public.zp_cash_receipts cr on cr.order_id=o.id left join public.zp_credit_sales s on s.receipt_id=cr.id where o.org_id=m.org_id and o.site_id=p_site and o.status='served' and (cr.id is null or s.split_mode is not null) order by o.created_at desc limit 200)v),'[]'::jsonb));end $split$;
create function public.zp_split_collect(p_access text,p_site uuid,p_cash uuid,p_order uuid,p_request uuid,p_payer text,p_amount bigint,p_method text,p_reference text,p_allocations jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $split$
declare m public.zp_members;c public.zp_cash_sessions;o public.zp_orders;s public.zp_credit_sales;x public.zp_credit_payments;k public.zp_split_parts;receipt uuid;sid uuid;pid uuid;mode_code text;alloc jsonb;row_value record;line_value jsonb;expected bigint:=0;ref text;who text:=trim(coalesce(p_payer,''));begin
 m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 if p_request is null or length(who) not between 1 and 80 or p_amount is null or p_amount not between 1 and 2147483647 or p_method is null or p_method not in ('cash','mtn_momo','orange_money','bank','card') then raise exception 'INVALID_SPLIT';end if;
 ref:=case when p_method='cash' then null else trim(p_reference) end;
 if p_method<>'cash' and (ref is null or length(ref) not between 4 and 160) then raise exception 'INVALID_SPLIT';end if;
 if jsonb_typeof(p_allocations) is distinct from 'array' or jsonb_array_length(p_allocations)>100 then raise exception 'INVALID_SPLIT';end if;
 if exists(select 1 from jsonb_array_elements(p_allocations) a where jsonb_typeof(a)<>'object' or coalesce(a->>'line_no','') !~ '^[1-9][0-9]{0,3}$' or coalesce(a->>'qty','') !~ '^[1-9][0-9]{0,3}$') then raise exception 'INVALID_SPLIT';end if;
 select coalesce(jsonb_agg(jsonb_build_object('line_no',a.line_no,'qty',a.qty) order by a.line_no),'[]'::jsonb) into alloc from jsonb_to_recordset(p_allocations) as a(line_no int,qty int);
 if (select count(distinct a.line_no) from jsonb_to_recordset(alloc) as a(line_no int,qty int))<>jsonb_array_length(alloc) then raise exception 'INVALID_SPLIT';end if;
 mode_code:=case when jsonb_array_length(alloc)=0 then 'amount' else 'items' end;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 select * into c from public.zp_cash_sessions where id=p_cash and org_id=m.org_id and site_id=p_site for update;
 if c.id is null or not public.zp_cash_desk_access(m.id,c.id) then raise exception 'DENIED';end if;
 select * into x from public.zp_credit_payments where member_id=m.id and request_id=p_request;
 if x.id is not null then
  select * into k from public.zp_split_parts where payment_id=x.id;
  select * into s from public.zp_credit_sales where id=x.sale_id;
  if k.payment_id is null or (x.site_id,x.cash_id,s.order_id,x.amount_xaf,x.method,x.reference,k.payer,k.allocations) is distinct from (p_site,p_cash,p_order,p_amount,p_method,ref,who,alloc) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
  return jsonb_build_object('payment_id',x.id,'receipt_id',s.receipt_id,'balance_xaf',s.balance_xaf,'paid_xaf',s.paid_xaf);
 end if;
 if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;
 if o.id is null or o.status<>'served' or o.total_xaf<=0 then raise exception 'SALE_NOT_SETTLEABLE';end if;
 if o.table_session_id is not null and not exists(select 1 from public.zp_table_sessions where id=coalesce(o.billing_session_id,o.table_session_id) and org_id=m.org_id and site_id=p_site and closed_at is null) then raise exception 'TABLE_CLOSED';end if;
 select * into s from public.zp_credit_sales where order_id=o.id for update;
 if s.id is not null and (s.split_mode is distinct from mode_code or s.account_id is not null) then raise exception 'INVALID_SPLIT';end if;
 if s.id is null and exists(select 1 from public.zp_cash_receipts where order_id=o.id) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 if p_amount>coalesce(s.balance_xaf,o.total_xaf) then raise exception 'SPLIT_EXCEEDS_BALANCE';end if;
 if mode_code='items' then
  for row_value in select * from jsonb_to_recordset(alloc) as a(line_no int,qty int) loop
   select v into line_value from jsonb_array_elements(public.zp_split_lines(o.id)) v where (v->>'line_no')::int=row_value.line_no;
   if line_value is null or row_value.qty>(line_value->>'remaining_qty')::int then raise exception 'SPLIT_EXCEEDS_QUANTITY';end if;
   expected:=expected+row_value.qty*(line_value->>'price_xaf')::bigint;
  end loop;
  if expected<>p_amount then raise exception 'INVALID_SPLIT';end if;
 end if;
 if s.id is null then
  insert into public.zp_cash_receipts(org_id,site_id,cash_id,order_id,member_id,request_id,method,amount_xaf,reference) values(m.org_id,p_site,c.id,o.id,m.id,gen_random_uuid(),'credit',o.total_xaf,null) returning id into receipt;
  insert into public.zp_credit_sales(org_id,site_id,account_id,order_id,receipt_id,member_id,request_id,due_on,reason,amount_xaf,split_mode) values(m.org_id,p_site,null,o.id,receipt,m.id,gen_random_uuid(),(now() at time zone 'Africa/Douala')::date,'Addition fractionnée',o.total_xaf,mode_code) returning id into sid;
 else sid:=s.id;end if;
 if p_method<>'cash' then insert into public.zp_settlement_references values(m.org_id,p_method,ref) on conflict do nothing;if not found then raise exception 'SPLIT_REFERENCE_USED';end if;end if;
 insert into public.zp_credit_payments(org_id,site_id,sale_id,cash_id,member_id,request_id,amount_xaf,method,reference) values(m.org_id,p_site,sid,c.id,m.id,p_request,p_amount,p_method,ref) returning id into pid;
 insert into public.zp_split_parts(payment_id,org_id,site_id,sale_id,payer,allocations) values(pid,m.org_id,p_site,sid,who,alloc);
 update public.zp_credit_sales set paid_xaf=paid_xaf+p_amount where id=sid returning * into s;
 return jsonb_build_object('payment_id',pid,'receipt_id',s.receipt_id,'balance_xaf',s.balance_xaf,'paid_xaf',s.paid_xaf);end $split$;
revoke all on function public.zp_split_lines(uuid),public.zp_split_snapshot(text,uuid),public.zp_split_collect(text,uuid,uuid,uuid,uuid,text,bigint,text,text,jsonb) from public,anon,authenticated;
grant execute on function public.zp_split_lines(uuid),public.zp_split_snapshot(text,uuid),public.zp_split_collect(text,uuid,uuid,uuid,uuid,text,bigint,text,text,jsonb) to service_role;

create function public.zp_credit_status(p_order uuid) returns text language sql stable security invoker set search_path=pg_catalog,public as $$
 select coalesce((select case when r.method='credit' and (s.id is null or s.balance_xaf>0) then case when s.split_mode is not null then 'partial_due' else 'credit_due' end else 'paid' end from public.zp_cash_receipts r left join public.zp_credit_sales s on s.receipt_id=r.id where r.order_id=p_order),'unpaid');
$$;
create function public.zp_credit_account_add(p_access text,p_site uuid,p_customer uuid,p_limit bigint) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i uuid;begin m:=public.zp_erp_actor(p_access,p_site);
 if m.role_code<>'promoteur' or not exists(select 1 from public.zp_customers where id=p_customer and org_id=m.org_id) then raise exception 'DENIED';end if;
 if p_limit is null or p_limit not between 1 and 2147483647 then raise exception 'INVALID_CREDIT_LIMIT';end if;
 insert into public.zp_credit_accounts(org_id,site_id,customer_id,limit_xaf,created_by) values(m.org_id,p_site,p_customer,p_limit,m.id) returning id into i;return i;end $$;
create function public.zp_credit_authorize(p_access text,p_site uuid,p_account uuid,p_cash uuid,p_order uuid,p_request uuid,p_due date,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;a public.zp_credit_accounts;c public.zp_cash_sessions;o public.zp_orders;x public.zp_credit_sales;debt bigint;rid uuid;i uuid;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_credit_sales where member_id=m.id and request_id=p_request;
 if x.id is not null then
  if (x.site_id,x.account_id,x.order_id,x.due_on,x.reason) is distinct from (p_site,p_account,p_order,p_due,why) or not exists(select 1 from public.zp_cash_receipts where id=x.receipt_id and cash_id=p_cash) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;
 end if;
 select * into a from public.zp_credit_accounts where id=p_account and org_id=m.org_id and site_id=p_site for update;if a.id is null then raise exception 'DENIED';end if;
 select * into c from public.zp_cash_sessions where id=p_cash and org_id=m.org_id and site_id=p_site for update;if c.id is null or not public.zp_cash_desk_access(m.id,c.id) then raise exception 'DENIED';end if;if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 if p_request is null or p_due is null or p_due<(now() at time zone 'Africa/Douala')::date or length(why) not between 5 and 500 then raise exception 'INVALID_CREDIT_SALE';end if;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;
 if o.id is null or o.status<>'served' or o.total_xaf<=0 or exists(select 1 from public.zp_cash_receipts where order_id=p_order) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 select coalesce(sum(balance_xaf),0) into debt from public.zp_credit_sales where account_id=a.id;
 if debt+o.total_xaf>a.limit_xaf then raise exception 'CREDIT_LIMIT_EXCEEDED';end if;
 perform public.zp_customer_attach(p_access,p_site,a.customer_id,o.id);
 insert into public.zp_cash_receipts(org_id,site_id,cash_id,order_id,member_id,request_id,method,amount_xaf,reference) values(m.org_id,p_site,c.id,o.id,m.id,gen_random_uuid(),'credit',o.total_xaf,null) returning id into rid;
 insert into public.zp_credit_sales(org_id,site_id,account_id,order_id,receipt_id,member_id,request_id,due_on,reason,amount_xaf) values(m.org_id,p_site,a.id,o.id,rid,m.id,p_request,p_due,why,o.total_xaf) returning id into i;return i;end $$;
create function public.zp_credit_collect(p_access text,p_site uuid,p_sale uuid,p_cash uuid,p_request uuid,p_amount bigint,p_method text,p_reference text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;s public.zp_credit_sales;c public.zp_cash_sessions;x public.zp_credit_payments;i uuid;ref text;begin
 m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') then raise exception 'DENIED';end if;
 ref:=case when p_method='cash' then null else trim(p_reference) end;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into c from public.zp_cash_sessions where id=p_cash and org_id=m.org_id and site_id=p_site for update;if c.id is null or not public.zp_cash_desk_access(m.id,c.id) then raise exception 'DENIED';end if;
 select * into x from public.zp_credit_payments where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.sale_id,x.cash_id,x.amount_xaf,x.method,x.reference) is distinct from (p_site,p_sale,p_cash,p_amount,p_method,ref) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 select * into s from public.zp_credit_sales where id=p_sale and org_id=m.org_id and site_id=p_site for update;if s.id is null or s.split_mode is not null then raise exception 'DENIED';end if;
 if p_request is null or p_amount is null or p_amount not between 1 and s.balance_xaf or p_method is null or p_method not in ('cash','mtn_momo','orange_money','bank','card') or (p_method<>'cash' and (ref is null or length(ref) not between 4 and 160)) then raise exception 'CREDIT_PAYMENT_EXCEEDS_BALANCE';end if;
 if p_method<>'cash' then insert into public.zp_settlement_references values(m.org_id,p_method,ref);end if;
 insert into public.zp_credit_payments(org_id,site_id,sale_id,cash_id,member_id,request_id,amount_xaf,method,reference) values(m.org_id,p_site,s.id,c.id,m.id,p_request,p_amount,p_method,ref) returning id into i;
 update public.zp_credit_sales set paid_xaf=paid_xaf+p_amount where id=s.id;return i;end $$;
create function public.zp_credit_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('customers',coalesce((select jsonb_agg(jsonb_build_object('id',id,'name',display_name) order by display_name) from public.zp_customers where org_id=m.org_id),'[]'::jsonb),
 'accounts',coalesce((select jsonb_agg(jsonb_build_object('id',a.id,'customer_id',a.customer_id,'name',c.display_name,'limit_xaf',a.limit_xaf,'balance_xaf',(select coalesce(sum(balance_xaf),0) from public.zp_credit_sales where account_id=a.id)) order by c.display_name) from public.zp_credit_accounts a join public.zp_customers c on c.id=a.customer_id where a.org_id=m.org_id and a.site_id=p_site),'[]'::jsonb),
 'sales',coalesce((select jsonb_agg(to_jsonb(s) order by s.due_on) from (select id,account_id,order_id,due_on,reason,amount_xaf,paid_xaf,refunded_xaf,credit_note_xaf,balance_xaf,created_at from public.zp_credit_sales where org_id=m.org_id and site_id=p_site and account_id is not null)s),'[]'::jsonb),
 'payments',coalesce((select jsonb_agg(to_jsonb(p) order by p.created_at desc) from (select id,sale_id,amount_xaf,method,reference,created_at from public.zp_credit_payments where org_id=m.org_id and site_id=p_site and sale_id in (select id from public.zp_credit_sales where account_id is not null))p),'[]'::jsonb));end $$;
create or replace function public.zp_business_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;mode jsonb;items jsonb;orders jsonb;tables jsonb;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'order') then raise exception 'DENIED';end if;
 select to_jsonb(s) into mode from public.zp_site_modes s where s.site_id=p_site and s.org_id=m.org_id;
 select coalesce(jsonb_agg(to_jsonb(i)||jsonb_build_object('sellable_qty',public.zp_sellable_qty(i.id),'channels',jsonb_build_object('table',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'table'),'qty',public.zp_sellable_channel_qty(i.id,'table'),'groups',public.zp_formula_groups_view(i.id,'table')),'counter',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'counter'),'qty',public.zp_sellable_channel_qty(i.id,'counter'),'groups',public.zp_formula_groups_view(i.id,'counter')),'takeaway',jsonb_build_object('price_xaf',public.zp_current_price(i.id,'takeaway'),'qty',public.zp_sellable_channel_qty(i.id,'takeaway'),'groups',public.zp_formula_groups_view(i.id,'takeaway')))) order by i.name),'[]'::jsonb) into items from public.zp_menu_items i where i.site_id=p_site and i.org_id=m.org_id;
 select coalesce(jsonb_agg(x.data),'[]'::jsonb) into orders from (select jsonb_build_object('id',o.id,'number',o.service_number,'table_session_id',o.table_session_id,'initial_promised_at',o.initial_promised_at,'guest_served_at',o.guest_served_at,'priority',o.priority,'called_at',o.called_at,'no_show_at',o.no_show_at,'eta_saturated',o.eta_saturated,'channel',o.channel,'status',o.status,'total_xaf',o.total_xaf,'paid',public.zp_credit_status(o.id)='paid','settled',public.zp_credit_status(o.id)<>'unpaid','payment_status',public.zp_credit_status(o.id),'balance_xaf',case when public.zp_credit_status(o.id)='partial_due' then (select balance_xaf from public.zp_credit_sales where order_id=o.id) when public.zp_credit_status(o.id)='unpaid' then o.total_xaf else 0 end,'promised_at',o.promised_at,'served_at',o.served_at,'created_at',o.created_at,'commercial_lines',o.commercial_lines,'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'post',l.post,'substation_id',l.substation_id,'substation_label',(select label from public.zp_substations where id=l.substation_id),'state',l.state,'line_total_xaf',l.line_total_xaf,'instructions',l.instructions)) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id)) data from public.zp_orders o where o.site_id=p_site and o.org_id=m.org_id order by case when o.status in ('received','preparing','ready') then 0 else 1 end,o.priority desc,case when o.status in ('received','preparing','ready') then o.created_at end, o.created_at desc limit 100) x;
 select coalesce(jsonb_agg(jsonb_build_object('id',t.id,'label',t.label,'kind',t.kind,'session_id',(select id from public.zp_table_sessions s where s.table_id=t.id and s.closed_at is null))),'[]'::jsonb) into tables from public.zp_tables t where t.site_id=p_site and t.org_id=m.org_id;
 return jsonb_build_object('mode',mode,'operation_roles',coalesce((select jsonb_agg(role) from public.zp_operational_grants where site_id=p_site and member_id=m.id),'[]'::jsonb),'items',items,'orders',orders,'tables',tables,'cash_session',case when public.zp_can_operate(m.id,p_site,'cash') then (select jsonb_build_object('id',c.id,'opening_xaf',c.opening_xaf,'opened_at',c.opened_at) from public.zp_cash_sessions c where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null and c.desk_id is null) else null end,'plan',public.zp_paid_plan(m.org_id),'server_now',now());end $$;
create or replace function public.zp_guest_order(p_guest_hash text,p_order uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select jsonb_build_object('id',o.id,'number',o.service_number,'channel',o.channel,'called_at',o.called_at,'eta_saturated',o.eta_saturated,'initial_promised_at',o.initial_promised_at,'commercial_lines',o.commercial_lines,'paid',public.zp_credit_status(o.id)='paid','settled',public.zp_credit_status(o.id)<>'unpaid','payment_status',public.zp_credit_status(o.id),'balance_xaf',case when public.zp_credit_status(o.id)='partial_due' then (select balance_xaf from public.zp_credit_sales where order_id=o.id) when public.zp_credit_status(o.id)='unpaid' then o.total_xaf else 0 end,'cash_feedback_eligible',(exists(select 1 from public.zp_cash_receipts cr where cr.order_id=o.id and cr.org_id=o.org_id and cr.site_id=o.site_id and cr.method<>'credit') or exists(select 1 from public.zp_credit_payments cp join public.zp_credit_sales cs on cs.id=cp.sale_id and cs.org_id=cp.org_id and cs.site_id=cp.site_id where cs.order_id=o.id and cs.org_id=o.org_id and cs.site_id=o.site_id)),'cash_feedback_rating',(select fp.rating from public.zp_feedback_posts fp where fp.order_id=o.id and fp.post='cash'),'lines',(select jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'unit_xaf',l.unit_xaf,'line_total_xaf',l.line_total_xaf,'state',l.state,'post',l.post,'substation_id',l.substation_id,'substation_label',(select label from public.zp_substations where id=l.substation_id))) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=o.id),'status',o.status,'total_xaf',o.total_xaf,'created_at',o.created_at,'promised_at',o.promised_at,'served_at',o.served_at,'guest_served_at',o.guest_served_at,'server_now',now(),'service_delta_seconds',case when o.guest_served_at is not null and o.promised_at is not null then extract(epoch from o.guest_served_at-o.promised_at)::bigint else null end) from public.zp_orders o join public.zp_guest_sessions g on g.id=o.guest_id join public.zp_table_sessions ts on ts.id=g.table_session_id join public.zp_sites si on si.id=o.site_id join public.zp_organizations org on org.id=o.org_id where o.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and ts.closed_at is null and si.active and org.active and public.zp_operational_plan(o.org_id) is not null
$$;
create or replace function public.zp_table_bill(p_access text,p_site uuid,p_session uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'bill') then raise exception 'DENIED';end if;
 if not exists(select 1 from public.zp_table_sessions where id=p_session and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 return jsonb_build_object('total_xaf',(select coalesce(sum(total_xaf),0) from public.zp_orders where coalesce(billing_session_id,table_session_id)=p_session and status<>'cancelled'),'unpaid_xaf',(select coalesce(sum(case when public.zp_credit_status(o.id)='partial_due' then (select balance_xaf from public.zp_credit_sales where order_id=o.id) when public.zp_credit_status(o.id)='unpaid' then o.total_xaf else 0 end),0) from public.zp_orders o where coalesce(o.billing_session_id,o.table_session_id)=p_session and o.status<>'cancelled'),'orders',coalesce((select jsonb_agg(jsonb_build_object('id',o.id,'number',o.service_number,'total_xaf',o.total_xaf,'status',o.status,'paid',public.zp_credit_status(o.id)='paid','settled',public.zp_credit_status(o.id)<>'unpaid','payment_status',public.zp_credit_status(o.id),'balance_xaf',case when public.zp_credit_status(o.id)='partial_due' then (select balance_xaf from public.zp_credit_sales where order_id=o.id) when public.zp_credit_status(o.id)='unpaid' then o.total_xaf else 0 end) order by o.service_number) from public.zp_orders o where coalesce(o.billing_session_id,o.table_session_id)=p_session and o.status<>'cancelled'),'[]'::jsonb));end $$;
create or replace function public.zp_crm_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('customers',coalesce((select jsonb_agg(to_jsonb(c) order by c.display_name) from (select id,display_name,phone from public.zp_customers where org_id=m.org_id order by display_name limit 200)c),'[]'::jsonb),'followups',coalesce((select jsonb_agg(to_jsonb(f) order by f.due_on) from (select id,customer_id,title,channel,due_on,completed_at from public.zp_customer_followups where org_id=m.org_id and site_id=p_site order by completed_at nulls first,due_on limit 200)f),'[]'::jsonb),'history',coalesce((select jsonb_agg(to_jsonb(h)) from (select l.customer_id,l.order_id,o.total_xaf,o.status,o.created_at,(public.zp_credit_status(o.id)='paid') paid,public.zp_credit_status(o.id) payment_status from public.zp_customer_order_links l join public.zp_orders o on o.id=l.order_id left join public.zp_cash_receipts r on r.order_id=o.id where l.org_id=m.org_id and l.site_id=p_site order by o.created_at desc limit 200)h),'[]'::jsonb),'rewards_status','policy_required');end $$;
create or replace function public.zp_close_cash(p_access text,p_site uuid,p_cash uuid,p_counted bigint) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;expected bigint;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') or p_counted<0 or p_counted is null then raise exception 'DENIED';end if;
 select * into c from public.zp_cash_sessions where id=p_cash and site_id=p_site and org_id=m.org_id for update;if c.id is null or not public.zp_cash_desk_access(m.id,c.id) then raise exception 'DENIED';end if;
 if c.closed_at is not null then if c.counted_xaf<>p_counted then raise exception 'CASH_CLOSED';end if;expected:=c.expected_xaf;
 else select c.opening_xaf+coalesce((select sum(amount_xaf) from public.zp_cash_receipts where cash_id=p_cash and method='cash'),0)+coalesce((select sum(t.amount_xaf) from public.zp_cash_tenders t join public.zp_cash_receipts r on r.id=t.receipt_id where r.cash_id=p_cash and t.method='cash'),0)+coalesce((select sum(p.amount_xaf) from public.zp_credit_payments p where p.cash_id=p_cash and p.method='cash'),0) into expected;
 update public.zp_cash_sessions set closed_at=clock_timestamp(),closed_by=m.id,counted_xaf=p_counted,expected_xaf=expected where id=p_cash;end if;
 return jsonb_build_object('expected_xaf',expected,'counted_xaf',p_counted,'variance_xaf',p_counted-expected);end $$;
create or replace function public.zp_erp_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;ingredients jsonb;lots jsonb;batches jsonb;expenses jsonb;recipes jsonb;begin m:=public.zp_erp_actor(p_access,p_site);
 select coalesce(jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'sku',i.sku,'unit',i.unit,'reorder_milli',i.reorder_milli,'supplier_whatsapp',i.supplier_whatsapp,'available_milli',coalesce((select sum(l.remaining_milli) from public.zp_ingredient_lots l where l.ingredient_id=i.id and (l.expires_on is null or l.expires_on>=(now() at time zone 'Africa/Douala')::date)),0)) order by i.name),'[]'::jsonb) into ingredients from public.zp_ingredients i where i.org_id=m.org_id and i.site_id=p_site;
 select coalesce(jsonb_agg(to_jsonb(l) order by l.received_at desc),'[]'::jsonb) into lots from (select id,ingredient_id,lot_label,supplier,remaining_milli,remaining_cost,expires_on,received_at from public.zp_ingredient_lots where org_id=m.org_id and site_id=p_site order by received_at desc limit 200) l;
 select coalesce(jsonb_agg(to_jsonb(b) order by b.created_at desc),'[]'::jsonb) into batches from (select id,item_id,servings,cost_xaf,recipe_version_id,created_at from public.zp_production_batches where org_id=m.org_id and site_id=p_site order by created_at desc limit 100) b;
 select coalesce(jsonb_agg(to_jsonb(e) order by e.created_at desc),'[]'::jsonb) into expenses from (select id,category,label,amount_xaf,method,reference,expense_date,created_at from public.zp_expenses where org_id=m.org_id and site_id=p_site order by created_at desc limit 100) e;
 select coalesce(jsonb_agg(to_jsonb(c)),'[]'::jsonb) into recipes from (select item_id,ingredient_id,qty_milli from public.zp_recipe_components where org_id=m.org_id and site_id=p_site) c;
 return jsonb_build_object('ingredients',ingredients,'lots',lots,'batches',batches,'expenses',expenses,'recipes',recipes,'conversions',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'ingredient_id',c.ingredient_id,'label',c.label,'base_milli_per_unit',c.base_milli_per_unit) order by c.label) from public.zp_unit_conversions c where c.org_id=m.org_id and c.site_id=p_site),'[]'::jsonb),'recipe_versions',coalesce((select jsonb_agg(jsonb_build_object('id',v.id,'item_id',v.item_id,'version',v.version,'components',v.components,'reason',v.reason,'created_at',v.created_at) order by v.version desc) from public.zp_recipe_versions v where v.org_id=m.org_id and v.site_id=p_site),'[]'::jsonb),'recorded_expenses_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_expenses where org_id=m.org_id and site_id=p_site),'recorded_receipts_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and method<>'credit')+(select coalesce(sum(amount_xaf),0) from public.zp_credit_payments where org_id=m.org_id and site_id=p_site),'recorded_sales_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site),'recorded_cost_xaf',case when exists(select 1 from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site)
 and not exists(select 1 from public.zp_cash_receipts r join public.zp_order_lines l on l.order_id=r.order_id left join public.zp_sale_costs c on c.receipt_id=r.id and c.item_id=l.item_id where r.org_id=m.org_id and r.site_id=p_site and c.cost_xaf is null)
 then (select sum(cost_xaf) from public.zp_sale_costs where org_id=m.org_id and site_id=p_site) else null end,'accounting_status','mapping_required');end $$;
create or replace function public.zp_pilotage(p_access text,p_site uuid,p_start date,p_end date) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;today date:=(now() at time zone 'Africa/Douala')::date;lo timestamptz;hi timestamptz;revenue bigint;cost bigint;unknown_count bigint;receipt_count bigint;history jsonb;first_day date;expense bigint;low_count bigint;late_count bigint;feedback_count bigint;feedback_avg numeric;variance bigint;post_metrics jsonb;begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_start is null or p_end is null or p_start>p_end or p_end>today or p_end-p_start>365 then raise exception 'INVALID_PERIOD';end if;
 lo:=p_start::timestamp at time zone 'Africa/Douala';hi:=(p_end+1)::timestamp at time zone 'Africa/Douala';
 select coalesce(sum(r.amount_xaf),0),count(*) into revenue,receipt_count from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;
 select count(*) into unknown_count from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi and exists(select 1 from public.zp_order_lines l left join public.zp_sale_costs c on c.receipt_id=r.id and c.item_id=l.item_id where l.order_id=r.order_id and c.cost_xaf is null);
 if receipt_count>0 and unknown_count=0 then select coalesce(sum(c.cost_xaf),0) into cost from public.zp_sale_costs c join public.zp_cash_receipts r on r.id=c.receipt_id where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;end if;
 select coalesce(sum(amount_xaf),0) into expense from public.zp_expenses where org_id=m.org_id and site_id=p_site and expense_date between p_start and p_end;
 select count(*) into low_count from public.zp_ingredients i where i.org_id=m.org_id and i.site_id=p_site and i.reorder_milli>=coalesce((select sum(l.remaining_milli) from public.zp_ingredient_lots l where l.ingredient_id=i.id and (l.expires_on is null or l.expires_on>=today)),0);
 select count(*) into late_count from public.zp_orders o where o.org_id=m.org_id and o.site_id=p_site and o.status not in ('served','cancelled') and o.guest_served_at is null and o.promised_at<now();
 select count(*),round(avg(rating),2) into feedback_count,feedback_avg from public.zp_feedback where org_id=m.org_id and site_id=p_site and created_at>=lo and created_at<hi;
 select coalesce(sum(abs(counted_xaf-expected_xaf)),0) into variance from public.zp_cash_sessions where org_id=m.org_id and site_id=p_site and closed_at>=lo and closed_at<hi;
 select min((created_at at time zone 'Africa/Douala')::date) into first_day from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site;
 select coalesce(jsonb_agg(jsonb_build_object('day',x.receipt_day,'recorded_xaf',x.amount) order by x.receipt_day),'[]'::jsonb) into history from (select (created_at at time zone 'Africa/Douala')::date as receipt_day,sum(amount_xaf) as amount from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and created_at>=((today-28)::timestamp at time zone 'Africa/Douala') and created_at<(today::timestamp at time zone 'Africa/Douala') group by 1)x;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.post),'[]'::jsonb) into post_metrics from (select l.post,sum(l.qty) portions,sum(l.line_total_xaf) recorded_xaf from public.zp_cash_receipts r join public.zp_order_lines l on l.order_id=r.order_id where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi group by l.post)x;
 return jsonb_build_object('start',p_start,'end',p_end,'as_of',now(),'today',today,'first_recorded_sale_day',first_day,'recorded_xaf',revenue,'collected_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and method<>'credit' and created_at>=lo and created_at<hi)+(select coalesce(sum(amount_xaf),0) from public.zp_credit_payments where org_id=m.org_id and site_id=p_site and created_at>=lo and created_at<hi),'receipts',receipt_count,'uncosted_receipts',unknown_count,'known_cost_xaf',cost,'gross_margin_xaf',case when cost is not null then revenue-cost else null end,'expenses_xaf',expense,'current_low_stock',low_count,'current_late_orders',late_count,'feedback_count',feedback_count,'feedback_average',feedback_avg,'absolute_cash_variance_xaf',variance,'history_28',history,'posts',post_metrics);
end $$;
create or replace view public.zp_ledger_sources with (security_invoker=true) as
 select org_id,site_id,(case when method='credit' then 'credit_sale' else 'sale' end)::text as kind,id as source_id,(created_at at time zone 'Africa/Douala')::date as entry_date,amount_xaf,'Sale receipt'::text as label from public.zp_cash_receipts
 union all select r.org_id,r.site_id,'sale_cost',r.id,(r.created_at at time zone 'Africa/Douala')::date,sum(c.cost_xaf)::bigint,'Cost of sale' from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id group by r.id,r.org_id,r.site_id,r.created_at having count(*)=count(c.cost_xaf) and sum(c.cost_xaf)>0
 union all select org_id,site_id,'purchase_receipt',id,(created_at at time zone 'Africa/Douala')::date,cost_xaf,'Purchase receipt' from public.zp_purchase_receipts where cost_xaf>0
 union all select org_id,site_id,'supplier_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Supplier payment' from public.zp_supplier_payments
 union all select org_id,site_id,'expense',id,expense_date,amount_xaf,label from public.zp_expenses
 union all select org_id,site_id,'inventory_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_inventory_counts where loss_cost>0
 union all select org_id,site_id,'deposit_'||direction,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Packaging deposit/refund' from public.zp_container_finance
 union all select org_id,site_id,'credit_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Customer credit payment' from public.zp_credit_payments;
do $$ declare t text;f record;begin
 foreach t in array array['zp_credit_accounts','zp_credit_sales','zp_credit_payments'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert,update,delete on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_credit_status','zp_credit_account_add','zp_credit_authorize','zp_credit_collect','zp_credit_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-braise.sql
-- Measure braising yield on the existing production and cost allocations; no duplicate consumption.

create table public.zp_braise_yields(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,batch_id uuid not null unique,ingredient_id uuid not null,
 member_id uuid not null,request_id uuid not null,raw_g bigint not null check(raw_g between 1 and 1000000000),
 cooked_g bigint not null check(cooked_g between 1 and raw_g),sellable_g bigint not null check(sellable_g between 1 and cooked_g),
 primary_qty_milli bigint not null check(primary_qty_milli>0),primary_unit text not null,weight_verified boolean not null,
 note text not null check(length(note)<=500),created_at timestamptz not null default now(),unique(member_id,request_id),unique(id,org_id,site_id),
 foreign key(batch_id,org_id,site_id) references public.zp_production_batches(id,org_id,site_id),
 foreign key(ingredient_id,org_id,site_id) references public.zp_ingredients(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_braise_losses(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,yield_id uuid not null,
 member_id uuid not null,request_id uuid not null,servings int not null check(servings between 1 and 10000),
 reason text not null check(length(reason) between 5 and 500),loss_cost bigint not null check(loss_cost>=0),
 created_at timestamptz not null default now(),unique(member_id,request_id),
 foreign key(yield_id,org_id,site_id) references public.zp_braise_yields(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_braise_measure(p_access text,p_site uuid,p_batch uuid,p_ingredient uuid,p_request uuid,p_raw bigint,p_cooked bigint,p_sellable bigint,p_note text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_braise_yields;b public.zp_production_batches;qty bigint;u text;verified boolean;i uuid;note_text text:=trim(coalesce(p_note,''));begin
 m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_braise_yields where member_id=m.id and request_id=p_request;
 if x.id is not null then
  if (x.site_id,x.batch_id,x.ingredient_id,x.raw_g,x.cooked_g,x.sellable_g,x.note) is distinct from (p_site,p_batch,p_ingredient,p_raw,p_cooked,p_sellable,note_text) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;
 end if;
 select * into b from public.zp_production_batches where id=p_batch and org_id=m.org_id and site_id=p_site;
 if b.id is null then raise exception 'DENIED';end if;
 select sum(c.qty_milli),lower(trim(g.unit)) into qty,u from public.zp_production_consumption c join public.zp_ingredient_lots l on l.id=c.lot_id join public.zp_ingredients g on g.id=l.ingredient_id where c.batch_id=b.id and c.org_id=m.org_id and c.site_id=p_site and g.id=p_ingredient group by g.unit;
 if qty is null or qty<=0 or p_request is null or p_raw is null or p_cooked is null or p_sellable is null or p_raw not between 1 and 1000000000 or p_cooked not between 1 and p_raw or p_sellable not between 1 and p_cooked or length(note_text)>500 then raise exception 'INVALID_BRAISE_YIELD';end if;
 verified:=u in ('kg','g');
 if (u='kg' and p_raw<>qty) or (u='g' and p_raw::numeric*1000<>qty) then raise exception 'BRAISE_INPUT_MISMATCH';end if;
 if not verified and length(note_text)<5 then raise exception 'BRAISE_WEIGHT_EVIDENCE_REQUIRED';end if;
 if exists(select 1 from public.zp_braise_yields where batch_id=b.id) then raise exception 'BRAISE_ALREADY_MEASURED';end if;
 insert into public.zp_braise_yields(org_id,site_id,batch_id,ingredient_id,member_id,request_id,raw_g,cooked_g,sellable_g,primary_qty_milli,primary_unit,weight_verified,note)
 values(m.org_id,p_site,b.id,p_ingredient,m.id,p_request,p_raw,p_cooked,p_sellable,qty,u,verified,note_text) returning id into i;return i;end $$;
create function public.zp_braise_discard(p_access text,p_site uuid,p_yield uuid,p_request uuid,p_servings int,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_braise_losses;y public.zp_braise_yields;b public.zp_production_batches;item public.zp_menu_items;c bigint;i uuid;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_braise_losses where member_id=m.id and request_id=p_request;
 if x.id is not null then
  if (x.site_id,x.yield_id,x.servings,x.reason) is distinct from (p_site,p_yield,p_servings,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;
 end if;
 select * into y from public.zp_braise_yields where id=p_yield and org_id=m.org_id and site_id=p_site;if y.id is null then raise exception 'DENIED';end if;
 select * into b from public.zp_production_batches where id=y.batch_id and org_id=m.org_id and site_id=p_site for update;
 select * into item from public.zp_menu_items where id=b.item_id and org_id=m.org_id and site_id=p_site for update;
 if p_request is null or p_servings is null or p_servings not between 1 and least(b.remaining_servings,item.available_qty) or item.sale_limit is not null or length(why) not between 5 and 500 or exists(select 1 from public.zp_order_lines l join public.zp_orders o on o.id=l.order_id where l.item_id=item.id and o.status<>'cancelled' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id)) then raise exception 'BRAISE_LOSS_REVIEW';end if;
 c:=case when p_servings=b.remaining_servings then b.remaining_cost_xaf else floor(b.remaining_cost_xaf::numeric*p_servings/b.remaining_servings)::bigint end;
 update public.zp_production_batches set remaining_servings=remaining_servings-p_servings,remaining_cost_xaf=remaining_cost_xaf-c where id=b.id;
 update public.zp_menu_items set available_qty=available_qty-p_servings where id=item.id;
 insert into public.zp_braise_losses(org_id,site_id,yield_id,member_id,request_id,servings,reason,loss_cost) values(m.org_id,p_site,y.id,m.id,p_request,p_servings,why,c) returning id into i;return i;end $$;
create function public.zp_braise_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('batches',coalesce((select jsonb_agg(jsonb_build_object('id',b.id,'name',i.name,'servings',b.servings,'remaining_servings',b.remaining_servings,'ingredients',(select coalesce(jsonb_agg(to_jsonb(g)),'[]'::jsonb) from (select x.id,x.name,x.unit,sum(c.qty_milli) qty_milli from public.zp_production_consumption c join public.zp_ingredient_lots l on l.id=c.lot_id join public.zp_ingredients x on x.id=l.ingredient_id where c.batch_id=b.id group by x.id,x.name,x.unit)g)) order by b.created_at desc) from public.zp_production_batches b join public.zp_menu_items i on i.id=b.item_id where b.org_id=m.org_id and b.site_id=p_site and exists(select 1 from public.zp_production_consumption c where c.batch_id=b.id) and not exists(select 1 from public.zp_braise_yields y where y.batch_id=b.id)),'[]'::jsonb),
 'yields',coalesce((select jsonb_agg(jsonb_build_object('id',y.id,'name',i.name,'raw_g',y.raw_g,'cooked_g',y.cooked_g,'sellable_g',y.sellable_g,'weight_verified',y.weight_verified,'servings',b.servings,'remaining_servings',b.remaining_servings,'sold_servings',(select coalesce(sum(qty),0) from public.zp_sale_cost_allocations where batch_id=b.id),'discarded_servings',(select coalesce(sum(servings),0) from public.zp_braise_losses where yield_id=y.id),'loss_cost',(select coalesce(sum(loss_cost),0) from public.zp_braise_losses where yield_id=y.id),'created_at',y.created_at) order by y.created_at desc) from public.zp_braise_yields y join public.zp_production_batches b on b.id=y.batch_id join public.zp_menu_items i on i.id=b.item_id where y.org_id=m.org_id and y.site_id=p_site),'[]'::jsonb));end $$;
create or replace view public.zp_ledger_sources with (security_invoker=true) as
 select org_id,site_id,(case when method='credit' then 'credit_sale' else 'sale' end)::text as kind,id as source_id,(created_at at time zone 'Africa/Douala')::date as entry_date,amount_xaf,'Sale receipt'::text as label from public.zp_cash_receipts
 union all select r.org_id,r.site_id,'sale_cost',r.id,(r.created_at at time zone 'Africa/Douala')::date,sum(c.cost_xaf)::bigint,'Cost of sale' from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id group by r.id,r.org_id,r.site_id,r.created_at having count(*)=count(c.cost_xaf) and sum(c.cost_xaf)>0
 union all select org_id,site_id,'purchase_receipt',id,(created_at at time zone 'Africa/Douala')::date,cost_xaf,'Purchase receipt' from public.zp_purchase_receipts where cost_xaf>0
 union all select org_id,site_id,'supplier_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Supplier payment' from public.zp_supplier_payments
 union all select org_id,site_id,'expense',id,expense_date,amount_xaf,label from public.zp_expenses
 union all select org_id,site_id,'inventory_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_inventory_counts where loss_cost>0
 union all select org_id,site_id,'deposit_'||direction,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Packaging deposit/refund' from public.zp_container_finance
 union all select org_id,site_id,'credit_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Customer credit payment' from public.zp_credit_payments
 union all select org_id,site_id,'braise_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,'Prepared stock loss' from public.zp_braise_losses where loss_cost>0
 union all select org_id,destination_site,'transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Material transfer loss' from public.zp_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,destination_site,'prepared_transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Preparation transfer loss' from public.zp_prepared_transfers where state='received' and transferred_cost>received_cost;
do $$ declare t text;f record;begin
 foreach t in array array['zp_braise_yields','zp_braise_losses'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_braise_measure','zp_braise_discard','zp_braise_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-offline.sql

create table public.zp_erp_sync_receipts(
 event_id uuid primary key,org_id uuid not null,site_id uuid not null,member_id uuid not null,
 action text not null,payload jsonb not null,state text not null check(state in ('acknowledged','conflict','rejected')),
 outcome jsonb,created_at timestamptz not null default now(),
 foreign key(site_id,org_id) references public.zp_sites(id,org_id)
);
alter table public.zp_erp_sync_receipts enable row level security;
revoke all on public.zp_erp_sync_receipts from public,anon,authenticated;
grant select,insert on public.zp_erp_sync_receipts to service_role;
create function public.zp_offline_erp_apply(p_access text,p_site uuid,p_org uuid,p_member uuid,p_event uuid,p_action text,p_payload jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;old public.zp_erp_sync_receipts;st text:='acknowledged';outcome jsonb;v int;item uuid;servings int;begin
 m:=public.zp_erp_actor(p_access,p_site);
 if m.org_id is distinct from p_org or m.id is distinct from p_member then raise exception 'DENIED';end if;
 if p_event is null or (p_action is null or p_action not in ('produce','lot_receive','expense_record','expense_submit','count_lot')) or p_payload is null or jsonb_typeof(p_payload)<>'object' or length(p_payload::text)>2000 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into old from public.zp_erp_sync_receipts where event_id=p_event;
 if old.event_id is not null then
  if (old.org_id,old.site_id,old.member_id) is distinct from (p_org,p_site,p_member) then raise exception 'DENIED';end if;
  if (old.action,old.payload) is distinct from (p_action,p_payload) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
  return jsonb_build_object('app_id','ZIPPLE','event_id',p_event,'organization_id',p_org,'site_id',p_site,'state',old.state,'outcome',old.outcome);
 end if;
 begin
  if p_action='produce' then
  item:=(p_payload->>'item_id')::uuid;servings:=(p_payload->>'servings')::int;v:=(p_payload->>'expected_version')::int;
  if item is null or servings is null or servings not between 1 and 10000 or v is null or v<1 or p_payload<>jsonb_build_object('item_id',item,'servings',servings,'expected_version',v) then raise exception 'INVALID_INPUT';end if;
  if not exists(select 1 from public.zp_menu_items where id=item and org_id=p_org and site_id=p_site) then raise exception 'DENIED';end if;
  if v is distinct from (select max(version) from public.zp_recipe_versions where item_id=item and org_id=p_org and site_id=p_site) then raise exception 'STALE_RECIPE_VERSION';end if;
  outcome:=public.zp_produce(p_access,p_site,item,p_event,servings);
  elsif p_action='lot_receive' then
   outcome:=jsonb_build_object('id',public.zp_receive_lot(p_access,p_site,(p_payload->>'ingredient_id')::uuid,p_event,p_payload->>'label',p_payload->>'supplier',(p_payload->>'qty_milli')::bigint,(p_payload->>'cost_xaf')::bigint,(p_payload->>'expires_on')::date));
  elsif p_action='expense_submit' then
   outcome:=jsonb_build_object('id',public.zp_expense_submit(p_access,p_site,p_event,p_payload->>'category',p_payload->>'label',(p_payload->>'amount_xaf')::bigint,p_payload->>'method',p_payload->>'reference',(p_payload->>'expense_date')::date));
  elsif p_action='expense_record' then
   outcome:=jsonb_build_object('id',public.zp_record_expense(p_access,p_site,p_event,p_payload->>'category',p_payload->>'label',(p_payload->>'amount_xaf')::bigint,p_payload->>'method',p_payload->>'reference',(p_payload->>'expense_date')::date));
  elsif p_action='count_lot' then
   outcome:=jsonb_build_object('id',public.zp_count_lot(p_access,p_site,(p_payload->>'lot_id')::uuid,p_event,(p_payload->>'expected_milli')::bigint,(p_payload->>'counted_milli')::bigint,p_payload->>'reason'));
  end if;
 exception when invalid_text_representation or numeric_value_out_of_range or invalid_datetime_format or datetime_field_overflow or check_violation or not_null_violation then st:='rejected';outcome:=jsonb_build_object('code','INVALID_INPUT');
 when unique_violation then st:='conflict';outcome:=jsonb_build_object('code','DUPLICATE_RECORD');
 when raise_exception then
  if sqlerrm in ('EXPENSE_APPROVAL_REQUIRED','STALE_RECIPE_VERSION','INGREDIENT_SHORTAGE','IDEMPOTENCY_CONFLICT','STALE_INVENTORY_COUNT','DIRECT_STOCK_RESERVED','LEDGER_PERIOD_CLOSED','COUNT_REQUIRES_REVIEW','EXPIRED_LOT','WEIGHED_PRODUCTION_REQUIRED') then st:='conflict';outcome:=jsonb_build_object('code',sqlerrm);
  elsif sqlerrm in ('INVALID_INPUT','INVALID_PRODUCTION','DENIED','INVALID_EXPENSE_DATE') then st:='rejected';outcome:=jsonb_build_object('code',sqlerrm);else raise;end if;
 end;
 insert into public.zp_erp_sync_receipts(event_id,org_id,site_id,member_id,action,payload,state,outcome) values(p_event,p_org,p_site,p_member,p_action,p_payload,st,outcome);
 return jsonb_build_object('app_id','ZIPPLE','event_id',p_event,'organization_id',p_org,'site_id',p_site,'state',st,'outcome',outcome);
end $$;
revoke all on function public.zp_offline_erp_apply(text,uuid,uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.zp_offline_erp_apply(text,uuid,uuid,uuid,uuid,text,jsonb) to service_role;

-- NAXA family APPEND_ONLY_REVIEW: preserve the original conflict, never acknowledge a failed mutation.
create table public.zp_erp_sync_reviews(
 event_id uuid primary key references public.zp_erp_sync_receipts(event_id),
 org_id uuid not null,site_id uuid not null,member_id uuid not null,
 reason text not null check(length(reason) between 5 and 500),
 created_at timestamptz not null default now(),
 foreign key(site_id,org_id) references public.zp_sites(id,org_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id));
alter table public.zp_erp_sync_reviews enable row level security;
revoke all on public.zp_erp_sync_reviews from public,anon,authenticated;
grant select,insert on public.zp_erp_sync_reviews to service_role;
create function public.zp_erp_review_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $review$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at,e.event_id) from (select r.event_id,r.action,r.payload,r.state,r.outcome,r.created_at,v.reason review_reason,v.created_at reviewed_at from public.zp_erp_sync_receipts r left join public.zp_erp_sync_reviews v on v.event_id=r.event_id where r.org_id=m.org_id and r.site_id=p_site and r.member_id=m.id and r.state in ('conflict','rejected') order by (v.event_id is not null),r.created_at desc limit 300)e),'[]'::jsonb));end $review$;
create function public.zp_erp_review_discard(p_access text,p_site uuid,p_event uuid,p_reason text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $review$
declare m public.zp_members;r public.zp_erp_sync_receipts;v public.zp_erp_sync_reviews;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);
 if length(why) not between 5 and 500 then raise exception 'INVALID_REVIEW_REASON';end if;
 select * into r from public.zp_erp_sync_receipts where event_id=p_event and org_id=m.org_id and site_id=p_site and member_id=m.id;
 if r.event_id is null or r.state not in ('conflict','rejected') then raise exception 'DENIED';end if;
 insert into public.zp_erp_sync_reviews(event_id,org_id,site_id,member_id,reason) values(p_event,m.org_id,p_site,m.id,why) on conflict(event_id) do nothing;
 select * into v from public.zp_erp_sync_reviews where event_id=p_event;
 if v.reason<>why then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 return jsonb_build_object('app_id','ZIPPLE','event_id',p_event,'organization_id',m.org_id,'site_id',p_site,'member_id',m.id,'state','reviewed','original_state',r.state,'reason',v.reason);end $review$;
revoke all on function public.zp_erp_review_snapshot(text,uuid),public.zp_erp_review_discard(text,uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.zp_erp_review_snapshot(text,uuid),public.zp_erp_review_discard(text,uuid,uuid,text) to service_role;

-- Source docs/apps/zipple/n2-n5/bulk3-documents.sql
-- Private, immutable source-linked evidence. No public bucket, no client-side service role.

create table public.zp_finance_documents(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,request_id uuid not null,
 source_kind text not null check(source_kind in ('expense','purchase_receipt','supplier_payment','credit_payment','sale','credit_sale','deposit_in','deposit_out','supplier_return','supplier_refund')),
 source_id uuid not null,label text not null check(length(label) between 1 and 160),mime text not null check(mime in ('application/pdf','image/jpeg','image/png')),
 content bytea not null check(octet_length(content) between 8 and 2097152),sha256_hex text not null check(length(sha256_hex)=64),
 created_at timestamptz not null default now(),unique(member_id,request_id),unique(site_id,source_kind,source_id,sha256_hex),
 foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
alter table public.zp_finance_documents enable row level security;
revoke all on public.zp_finance_documents from public,anon,authenticated;
grant select,insert on public.zp_finance_documents to service_role;
create function public.zp_finance_document_add(p_access text,p_site uuid,p_request uuid,p_kind text,p_source uuid,p_label text,p_mime text,p_base64 text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_finance_documents;b bytea;d text;i uuid;lbl text:=trim(coalesce(p_label,''));begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_request is null or p_source is null or p_base64 is null or length(p_base64)>2796204 or length(lbl) not between 1 and 160 or p_mime is null or p_mime not in ('application/pdf','image/jpeg','image/png') or p_kind is null or p_kind not in ('expense','purchase_receipt','supplier_payment','credit_payment','sale','credit_sale','deposit_in','deposit_out','supplier_return','supplier_refund') then raise exception 'INVALID_DOCUMENT';end if;
 begin b:=decode(p_base64,'base64');exception when invalid_parameter_value or data_exception then raise exception 'INVALID_DOCUMENT';end;
 if octet_length(b) not between 8 and 2097152 or not (case p_mime when 'application/pdf' then substring(b from 1 for 5)=decode('255044462d','hex') when 'image/jpeg' then substring(b from 1 for 3)=decode('ffd8ff','hex') when 'image/png' then substring(b from 1 for 8)=decode('89504e470d0a1a0a','hex') else false end) then raise exception 'INVALID_DOCUMENT';end if;
 d:=encode(sha256(b),'hex');
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_finance_documents where member_id=m.id and request_id=p_request;
 if x.id is not null then
  if (x.site_id,x.source_kind,x.source_id,x.label,x.mime,x.sha256_hex) is distinct from (p_site,p_kind,p_source,lbl,p_mime,d) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;
 end if;
 if not exists(select 1 from public.zp_ledger_sources where org_id=m.org_id and site_id=p_site and kind=p_kind and source_id=p_source) then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_finance_documents where site_id=p_site and source_kind=p_kind and source_id=p_source and sha256_hex=d) then raise exception 'DOCUMENT_ALREADY_ATTACHED';end if;
 insert into public.zp_finance_documents(org_id,site_id,member_id,request_id,source_kind,source_id,label,mime,content,sha256_hex) values(m.org_id,p_site,m.id,p_request,p_kind,p_source,lbl,p_mime,b,d) returning id into i;return i;end $$;
create function public.zp_finance_documents_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('sources',coalesce((select jsonb_agg(to_jsonb(s) order by s.entry_date desc) from (select kind,source_id,entry_date,label,amount_xaf::text as amount_xaf from public.zp_ledger_sources where org_id=m.org_id and site_id=p_site and kind in ('expense','purchase_receipt','supplier_payment','credit_payment','sale','credit_sale','deposit_in','deposit_out','supplier_return','supplier_refund') order by entry_date desc,source_id limit 300)s),'[]'::jsonb),
 'can_review',m.role_code='promoteur','documents',coalesce((select jsonb_agg(to_jsonb(d) order by d.created_at desc) from (select f.id,f.source_kind,f.source_id,f.label,f.mime,f.sha256_hex,octet_length(f.content) size_bytes,f.created_at,f.member_id,coalesce((select e.action from public.zp_finance_document_events e where e.document_id=f.id and e.action in ('reviewed','blocked') order by e.created_at desc,e.id desc limit 1),'unreviewed') review_state,(select count(*) from public.zp_finance_document_events e where e.document_id=f.id and e.action='download') download_count from public.zp_finance_documents f where f.org_id=m.org_id and f.site_id=p_site order by f.created_at desc limit 300)d),'[]'::jsonb));end $$;
-- Append-only evidence review and download audit; review is not an antivirus scan.
create table public.zp_finance_document_events(
 id uuid primary key default gen_random_uuid(),document_id uuid not null references public.zp_finance_documents(id),
 org_id uuid not null,site_id uuid not null,member_id uuid not null,request_id uuid,
 action text not null check(action in ('download','reviewed','blocked','backup','restore')),
 reason text,created_at timestamptz not null default clock_timestamp(),
 unique(member_id,request_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id));
alter table public.zp_finance_document_events enable row level security;
revoke all on public.zp_finance_document_events from public,anon,authenticated;
grant select,insert on public.zp_finance_document_events to service_role;
create function public.zp_finance_document_review(p_access text,p_site uuid,p_id uuid,p_request uuid,p_action text,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $review$
declare m public.zp_members;x public.zp_finance_documents;e public.zp_finance_document_events;i uuid;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);
 if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 if p_request is null or p_action is null or p_action not in ('reviewed','blocked') or length(why) not between 5 and 500 then raise exception 'INVALID_DOCUMENT';end if;
 select * into x from public.zp_finance_documents where id=p_id and org_id=m.org_id and site_id=p_site;if x.id is null then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into e from public.zp_finance_document_events where member_id=m.id and request_id=p_request;
 if e.id is not null then
 if (e.site_id,e.document_id,e.action,e.reason) is distinct from (p_site,p_id,p_action,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return e.id;end if;
 insert into public.zp_finance_document_events(document_id,org_id,site_id,member_id,request_id,action,reason) values(p_id,m.org_id,p_site,m.id,p_request,p_action,why) returning id into i;return i;end $review$;
create function public.zp_finance_document_read(p_access text,p_site uuid,p_id uuid) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_finance_documents;decision text;begin m:=public.zp_erp_actor(p_access,p_site);
 select * into x from public.zp_finance_documents where id=p_id and org_id=m.org_id and site_id=p_site;if x.id is null then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select action into decision from public.zp_finance_document_events where document_id=x.id and org_id=m.org_id and site_id=p_site and action in ('reviewed','blocked') order by created_at desc,id desc limit 1;
 if decision='blocked' then raise exception 'DOCUMENT_BLOCKED';end if;
 if encode(sha256(x.content),'hex')<>x.sha256_hex then raise exception 'DOCUMENT_INTEGRITY';end if;
 insert into public.zp_finance_document_events(document_id,org_id,site_id,member_id,action) values(x.id,m.org_id,p_site,m.id,'download');
 return jsonb_build_object('id',x.id,'mime',x.mime,'label',x.label,'sha256_hex',x.sha256_hex,'base64',replace(encode(x.content,'base64'),chr(10),''));end $$;
-- LOYABLE backup storage pattern: authoritative metadata, exact hash, no replacement of valid content.
grant update(content) on public.zp_finance_documents to service_role;
create function public.zp_finance_backup_snapshot(p_access text,p_site uuid,p_include_bytes boolean) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $backup$
declare m public.zp_members;d record;rows jsonb:='[]';n int;total bigint;blocked int:=0;begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 select count(*),coalesce(sum(octet_length(content)),0) into n,total from public.zp_finance_documents where org_id=m.org_id and site_id=p_site;
 if n>200 or total>4194304 then raise exception 'BACKUP_CAPACITY';end if;
 for d in select f.*,coalesce((select e.action from public.zp_finance_document_events e where e.document_id=f.id and e.org_id=m.org_id and e.site_id=p_site and e.action in ('reviewed','blocked') order by e.created_at desc,e.id desc limit 1),'unreviewed') decision from public.zp_finance_documents f where f.org_id=m.org_id and f.site_id=p_site order by f.id loop
 if d.decision='blocked' then blocked:=blocked+1;continue;end if;
 if p_include_bytes and encode(sha256(d.content),'hex')<>d.sha256_hex then raise exception 'DOCUMENT_INTEGRITY';end if;
 rows:=rows||jsonb_build_array(jsonb_build_object('id',d.id,'source_kind',d.source_kind,'source_id',d.source_id,'label',d.label,'mime',d.mime,'sha256_hex',d.sha256_hex,'size_bytes',octet_length(d.content),'integrity',encode(sha256(d.content),'hex')=d.sha256_hex)||case when p_include_bytes then jsonb_build_object('base64',replace(encode(d.content,'base64'),chr(10),'')) else '{}'::jsonb end);
 if p_include_bytes then insert into public.zp_finance_document_events(document_id,org_id,site_id,member_id,action) values(d.id,m.org_id,p_site,m.id,'backup');end if;
 end loop;
 return jsonb_build_object('format',1,'coverage','finance_documents_only','organization',m.org_id,'site',p_site,'created_at',now(),'blocked_excluded',blocked,'documents',rows);
end $backup$;
create function public.zp_finance_backup_restore(p_access text,p_site uuid,p_id uuid,p_base64 text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $restore$
declare m public.zp_members;d public.zp_finance_documents;b bytea;decision text;begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 select * into d from public.zp_finance_documents where id=p_id and org_id=m.org_id and site_id=p_site for update;
 if d.id is null or not exists(select 1 from public.zp_ledger_sources where org_id=m.org_id and site_id=p_site and kind=d.source_kind and source_id=d.source_id) then raise exception 'DENIED';end if;
 select action into decision from public.zp_finance_document_events where document_id=d.id and org_id=m.org_id and site_id=p_site and action in ('reviewed','blocked') order by created_at desc,id desc limit 1;
 if decision='blocked' then raise exception 'DOCUMENT_BLOCKED';end if;
 if p_base64 is null or length(p_base64)>2796204 then raise exception 'INVALID_DOCUMENT';end if;
 begin b:=decode(p_base64,'base64');exception when data_exception then raise exception 'INVALID_DOCUMENT';end;
 if octet_length(b) not between 8 and 2097152 or encode(sha256(b),'hex')<>d.sha256_hex or not (case d.mime when 'application/pdf' then substring(b from 1 for 5)=decode('255044462d','hex') when 'image/jpeg' then substring(b from 1 for 3)=decode('ffd8ff','hex') when 'image/png' then substring(b from 1 for 8)=decode('89504e470d0a1a0a','hex') else false end) then raise exception 'DOCUMENT_INTEGRITY';end if;
 if encode(sha256(d.content),'hex')=d.sha256_hex then return 'existing';end if;
 update public.zp_finance_documents set content=b where id=d.id;
 insert into public.zp_finance_document_events(document_id,org_id,site_id,member_id,action) values(d.id,m.org_id,p_site,m.id,'restore');return 'restored';
end $restore$;
do $$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_finance_document_add','zp_finance_documents_snapshot','zp_finance_document_read','zp_finance_document_review','zp_finance_backup_snapshot','zp_finance_backup_restore') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-ledger-split.sql
-- Immutable accounting allocations and correction by reversal/reposting. Never edit a validated entry.

create table public.zp_ledger_allocations(
 entry_id uuid primary key references public.zp_ledger_entries(id),lines jsonb not null check(jsonb_typeof(lines)='array' and jsonb_array_length(lines) between 2 and 20));
create table public.zp_ledger_corrections(
 original_id uuid primary key references public.zp_ledger_entries(id),reversal_id uuid not null unique references public.zp_ledger_entries(id),
 replacement_id uuid not null unique references public.zp_ledger_entries(id),member_id uuid not null,request_id uuid not null,
 reason text not null check(length(reason) between 5 and 250),unique(member_id,request_id));
create function public.zp_ledger_validate_lines(p_org uuid,p_site uuid,p_total bigint,p_lines jsonb) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare l jsonb;a uuid;s text;amt bigint;d numeric:=0;c numeric:=0;out_lines jsonb:='[]';seen uuid[]:='{}';begin
 if jsonb_typeof(p_lines) is distinct from 'array' then raise exception 'INVALID_LEDGER_LINES';end if;
 if jsonb_array_length(p_lines) not between 2 and 20 then raise exception 'INVALID_LEDGER_LINES';end if;
 for l in select value from jsonb_array_elements(p_lines) loop
  if jsonb_typeof(l)<>'object' or coalesce(l->>'amount_xaf','') !~ '^[1-9][0-9]{0,17}$' then raise exception 'INVALID_LEDGER_LINES';end if;
  begin a:=(l->>'account_id')::uuid;amt:=(l->>'amount_xaf')::bigint;exception when invalid_text_representation or numeric_value_out_of_range then raise exception 'INVALID_LEDGER_LINES';end;
  s:=l->>'side';if a is null or s is null or s not in ('debit','credit') or a=any(seen) or amt is null or amt<=0 or amt>p_total then raise exception 'INVALID_LEDGER_LINES';end if;
  if not exists(select 1 from public.zp_ledger_accounts where id=a and org_id=p_org and site_id=p_site) then raise exception 'DENIED';end if;
  seen:=array_append(seen,a);if s='debit' then d:=d+amt;else c:=c+amt;end if;
  out_lines:=out_lines||jsonb_build_array(jsonb_build_object('account_id',a,'side',s,'amount_xaf',amt::text));
 end loop;
 if d<>p_total or c<>p_total then raise exception 'INVALID_LEDGER_LINES';end if;return out_lines;end $$;
create function public.zp_ledger_lines_for(p_entry uuid) returns jsonb language sql stable security invoker set search_path=pg_catalog,public as $$
 select coalesce(a.lines,jsonb_build_array(jsonb_build_object('account_id',e.debit_account,'side','debit','amount_xaf',e.amount_xaf::text),jsonb_build_object('account_id',e.credit_account,'side','credit','amount_xaf',e.amount_xaf::text))) from public.zp_ledger_entries e left join public.zp_ledger_allocations a on a.entry_id=e.id where e.id=p_entry;
$$;
create function public.zp_ledger_post_split(p_access text,p_site uuid,p_kind text,p_source uuid,p_request uuid,p_journal text,p_label text,p_lines jsonb) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_ledger_sources;e public.zp_ledger_entries;v_lines jsonb;i uuid;d uuid;c uuid;begin
 m:=public.zp_ledger_owner(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_ledger_sources where org_id=m.org_id and site_id=p_site and kind=p_kind and source_id=p_source;
 if x.source_id is null then raise exception 'LEDGER_SOURCE_UNAVAILABLE';end if;
 v_lines:=public.zp_ledger_validate_lines(m.org_id,p_site,x.amount_xaf,p_lines);
 select (l->>'account_id')::uuid into d from jsonb_array_elements(v_lines) l where l->>'side'='debit' limit 1;
 select (l->>'account_id')::uuid into c from jsonb_array_elements(v_lines) l where l->>'side'='credit' limit 1;
 select * into e from public.zp_ledger_entries where member_id=m.id and request_id=p_request;
 if e.id is not null then
  if (e.site_id,e.source_kind,e.source_id,e.journal_code,e.label) is distinct from (p_site,p_kind,p_source,upper(trim(p_journal)),trim(p_label)) or not exists(select 1 from public.zp_ledger_allocations a where a.entry_id=e.id and a.lines=v_lines) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return e.id;
 end if;
 i:=public.zp_ledger_post(p_access,p_site,p_kind,p_source,p_request,p_journal,d,c,p_label);
 insert into public.zp_ledger_allocations values(i,v_lines);return i;end $$;
create function public.zp_ledger_correct(p_access text,p_site uuid,p_entry uuid,p_request uuid,p_reason text,p_lines jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;e public.zp_ledger_entries;x public.zp_ledger_corrections;v_lines jsonb;rev_lines jsonb;rev uuid;repost uuid;d uuid;c uuid;why text:=trim(coalesce(p_reason,''));today date:=(now() at time zone 'Africa/Douala')::date;begin
 m:=public.zp_ledger_owner(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into e from public.zp_ledger_entries where id=p_entry and org_id=m.org_id and site_id=p_site;
 if e.id is null then raise exception 'DENIED';end if;
 if p_request is null or length(why) not between 5 and 250 or e.source_kind='correction_reverse' then raise exception 'INVALID_LEDGER_CORRECTION';end if;
 v_lines:=public.zp_ledger_validate_lines(m.org_id,p_site,e.amount_xaf,p_lines);
 select * into x from public.zp_ledger_corrections where member_id=m.id and request_id=p_request;
 if x.original_id is not null then
  if (x.original_id,x.reason) is distinct from (p_entry,why) or public.zp_ledger_lines_for(x.replacement_id)<>v_lines then raise exception 'IDEMPOTENCY_CONFLICT';end if;
  return jsonb_build_object('reversal_id',x.reversal_id,'replacement_id',x.replacement_id);
 end if;
 if exists(select 1 from public.zp_ledger_corrections where original_id=e.id) then raise exception 'LEDGER_ALREADY_CORRECTED';end if;
 if v_lines=public.zp_ledger_lines_for(e.id) then raise exception 'INVALID_LEDGER_CORRECTION';end if;
 if exists(select 1 from public.zp_ledger_closures where org_id=m.org_id and site_id=p_site and through_date>=today) then raise exception 'LEDGER_PERIOD_CLOSED';end if;
 select jsonb_agg(jsonb_set(l,'{side}',to_jsonb(case l->>'side' when 'debit' then 'credit' else 'debit' end)) order by n) into rev_lines from jsonb_array_elements(public.zp_ledger_lines_for(e.id)) with ordinality as z(l,n);
 insert into public.zp_ledger_entries(org_id,site_id,source_kind,source_id,entry_date,journal_code,label,debit_account,credit_account,amount_xaf,member_id,request_id)
 values(m.org_id,p_site,'correction_reverse',e.id,today,e.journal_code,why,e.credit_account,e.debit_account,e.amount_xaf,m.id,gen_random_uuid()) returning id into rev;
 insert into public.zp_ledger_allocations values(rev,rev_lines);
 select (l->>'account_id')::uuid into d from jsonb_array_elements(v_lines) l where l->>'side'='debit' limit 1;
 select (l->>'account_id')::uuid into c from jsonb_array_elements(v_lines) l where l->>'side'='credit' limit 1;
 insert into public.zp_ledger_entries(org_id,site_id,source_kind,source_id,entry_date,journal_code,label,debit_account,credit_account,amount_xaf,member_id,request_id)
 values(m.org_id,p_site,'correction_repost',e.id,today,e.journal_code,why,d,c,e.amount_xaf,m.id,gen_random_uuid()) returning id into repost;
 insert into public.zp_ledger_allocations values(repost,v_lines);
 insert into public.zp_ledger_corrections values(e.id,rev,repost,m.id,p_request,why);
 return jsonb_build_object('reversal_id',rev,'replacement_id',repost);end $$;
create or replace function public.zp_ledger_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_ledger_owner(p_access,p_site);
 return jsonb_build_object('accounts',coalesce((select jsonb_agg(jsonb_build_object('id',id,'code',code,'label',label,'section',section) order by code) from public.zp_ledger_accounts where org_id=m.org_id and site_id=p_site),'[]'::jsonb),
 'entries',coalesce((select jsonb_agg(to_jsonb(e) order by e.entry_date,e.created_at) from (select id,source_kind,source_id,entry_date,journal_code,label,debit_account,credit_account,amount_xaf::text as amount_xaf,created_at,public.zp_ledger_lines_for(id) as lines,exists(select 1 from public.zp_ledger_corrections c where c.original_id=zp_ledger_entries.id) as corrected from public.zp_ledger_entries where org_id=m.org_id and site_id=p_site)e),'[]'::jsonb),
 'pending',coalesce((select jsonb_agg(to_jsonb(s) order by s.entry_date,s.source_id) from (select kind,source_id,entry_date,amount_xaf::text as amount_xaf,label from public.zp_ledger_sources x where x.org_id=m.org_id and x.site_id=p_site and not exists(select 1 from public.zp_ledger_entries e where e.site_id=x.site_id and e.source_kind=x.kind and e.source_id=x.source_id))s),'[]'::jsonb),
 'closed_through',(select max(through_date) from public.zp_ledger_closures where org_id=m.org_id and site_id=p_site),
 'unknown_cost_receipts',(select count(distinct r.id) from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id where r.org_id=m.org_id and r.site_id=p_site and c.cost_xaf is null));end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_ledger_allocations','zp_ledger_corrections'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_ledger_validate_lines','zp_ledger_lines_for','zp_ledger_post_split','zp_ledger_correct') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-outflows.sql
-- Recorded outflows only: no API money transfer and no automatic stock return.

create table public.zp_cash_outflows(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,cash_id uuid not null,member_id uuid not null,request_id uuid not null,
 kind text not null check(kind in ('expense','withdrawal','refund')),source_id uuid,method text not null check(method in ('cash','bank','mtn_momo','orange_money','card')),
 amount_xaf bigint not null check(amount_xaf between 1 and 2147483647),reference text not null check(length(reference) between 4 and 160),
 reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),
 unique(member_id,request_id),unique(org_id,method,reference),
 foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),
 foreign key(cash_id,org_id,site_id) references public.zp_cash_sessions(id,org_id,site_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id),
 check((kind='withdrawal' and source_id is null and method='cash') or (kind='expense' and source_id is not null and method='cash') or (kind='refund' and source_id is not null)));
create unique index zp_cash_expense_once on public.zp_cash_outflows(source_id) where kind='expense';
create function public.zp_cash_expected(p_cash uuid) returns bigint language sql stable security invoker set search_path=pg_catalog,public as $$
 select c.opening_xaf+coalesce((select sum(amount_xaf) from public.zp_cash_receipts where cash_id=c.id and method='cash'),0)+coalesce((select sum(t.amount_xaf) from public.zp_cash_tenders t join public.zp_cash_receipts r on r.id=t.receipt_id where r.cash_id=c.id and t.method='cash'),0)+coalesce((select sum(p.amount_xaf) from public.zp_credit_payments p where p.cash_id=c.id and p.method='cash'),0)-coalesce((select sum(amount_xaf) from public.zp_cash_outflows where cash_id=c.id and method='cash'),0) from public.zp_cash_sessions c where c.id=p_cash;
$$;
create function public.zp_cash_outflow_record(p_access text,p_site uuid,p_cash uuid,p_request uuid,p_kind text,p_source uuid,p_method text,p_amount bigint,p_reference text,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;x public.zp_cash_outflows;r public.zp_cash_receipts;e public.zp_expenses;cap bigint;used bigint;i uuid;ref text:=trim(coalesce(p_reference,''));why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_cash_outflows where member_id=m.id and request_id=p_request;
 if x.id is not null then
  if (x.site_id,x.cash_id,x.kind,x.source_id,x.method,x.amount_xaf,x.reference,x.reason) is distinct from (p_site,p_cash,p_kind,p_source,p_method,p_amount,ref,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;
 end if;
 select * into c from public.zp_cash_sessions where id=p_cash and site_id=p_site and org_id=m.org_id for update;
 if c.id is null then raise exception 'DENIED';end if;if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 if p_request is null or p_amount is null or p_amount not between 1 and 2147483647 or length(ref) not between 4 and 160 or length(why) not between 5 and 500 or p_kind is null or p_kind not in ('expense','withdrawal','refund') or p_method is null or p_method not in ('cash','bank','mtn_momo','orange_money','card') then raise exception 'INVALID_CASH_OUTFLOW';end if;
 if p_kind='withdrawal' then
  if p_source is not null or p_method<>'cash' then raise exception 'INVALID_CASH_OUTFLOW';end if;
 elsif p_kind='expense' then
  select * into e from public.zp_expenses where id=p_source and org_id=m.org_id and site_id=p_site;
  if e.id is null then raise exception 'DENIED';end if;
  if e.method<>'cash' or p_method<>'cash' or p_amount<>e.amount_xaf or exists(select 1 from public.zp_cash_outflows where kind='expense' and source_id=e.id) then raise exception 'EXPENSE_CASH_LINK_INVALID';end if;
 else
  select * into r from public.zp_cash_receipts where id=p_source and org_id=m.org_id and site_id=p_site;
  if r.id is null then raise exception 'DENIED';end if;
  if r.method='credit' then raise exception 'REFUND_REQUIRES_CREDIT_REVIEW';end if;
  if r.method='mixed' then select coalesce(sum(amount_xaf),0) into cap from public.zp_cash_tenders where receipt_id=r.id and method=p_method;
  else cap:=case when r.method=p_method then r.amount_xaf else 0 end;end if;
  select coalesce(sum(amount_xaf),0) into used from public.zp_cash_outflows where kind='refund' and source_id=r.id and method=p_method;
  if p_amount>cap-used then raise exception 'REFUND_EXCEEDS_ORIGINAL_METHOD';end if;
  if p_method<>'cash' then insert into public.zp_settlement_references values(m.org_id,p_method,ref);end if;
 end if;
 if p_method='cash' and p_amount>public.zp_cash_expected(c.id) then raise exception 'INSUFFICIENT_CASH_BALANCE';end if;
 insert into public.zp_cash_outflows(org_id,site_id,cash_id,member_id,request_id,kind,source_id,method,amount_xaf,reference,reason) values(m.org_id,p_site,c.id,m.id,p_request,p_kind,p_source,p_method,p_amount,ref,why) returning id into i;return i;end $$;
create function public.zp_cash_outflows_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 return jsonb_build_object('sessions',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'label',coalesce(d.label,'Caisse principale'),'expected_xaf',public.zp_cash_expected(c.id))) from public.zp_cash_sessions c left join public.zp_cash_desks d on d.id=c.desk_id where c.site_id=p_site and c.org_id=m.org_id and c.closed_at is null),'[]'::jsonb),
 'expenses',coalesce((select jsonb_agg(jsonb_build_object('id',e.id,'label',e.label,'amount_xaf',e.amount_xaf)) from public.zp_expenses e where e.org_id=m.org_id and e.site_id=p_site and e.method='cash' and not exists(select 1 from public.zp_cash_outflows x where x.kind='expense' and x.source_id=e.id)),'[]'::jsonb),
 'refundable',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select r.id,r.order_id,r.amount_xaf,r.method,r.created_at,coalesce((select sum(x.amount_xaf) from public.zp_cash_outflows x where x.kind='refund' and x.source_id=r.id),0) refunded_xaf from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.method<>'credit' order by r.created_at desc limit 200)q),'[]'::jsonb),
 'outflows',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select id,cash_id,kind,source_id,method,amount_xaf,reference,reason,created_at from public.zp_cash_outflows where org_id=m.org_id and site_id=p_site order by created_at desc limit 200)q),'[]'::jsonb));end $$;
create or replace function public.zp_close_cash(p_access text,p_site uuid,p_cash uuid,p_counted bigint) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;c public.zp_cash_sessions;expected bigint;begin m:=public.zp_business_actor(p_access,p_site);if not public.zp_can_operate(m.id,p_site,'cash') or p_counted<0 or p_counted is null then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into c from public.zp_cash_sessions where id=p_cash and site_id=p_site and org_id=m.org_id for update;if c.id is null or not public.zp_cash_desk_access(m.id,c.id) then raise exception 'DENIED';end if;
 if c.closed_at is not null then if c.counted_xaf<>p_counted then raise exception 'CASH_CLOSED';end if;expected:=c.expected_xaf;
 else expected:=public.zp_cash_expected(c.id);
 update public.zp_cash_sessions set closed_at=clock_timestamp(),closed_by=m.id,counted_xaf=p_counted,expected_xaf=expected where id=p_cash;end if;
 return jsonb_build_object('expected_xaf',expected,'counted_xaf',p_counted,'variance_xaf',p_counted-expected);end $$;
create or replace function public.zp_erp_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;ingredients jsonb;lots jsonb;batches jsonb;expenses jsonb;recipes jsonb;begin m:=public.zp_erp_actor(p_access,p_site);
 select coalesce(jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'sku',i.sku,'unit',i.unit,'reorder_milli',i.reorder_milli,'supplier_whatsapp',i.supplier_whatsapp,'available_milli',coalesce((select sum(l.remaining_milli) from public.zp_ingredient_lots l where l.ingredient_id=i.id and (l.expires_on is null or l.expires_on>=(now() at time zone 'Africa/Douala')::date) and (l.usable_until is null or l.usable_until>now())),0)) order by i.name),'[]'::jsonb) into ingredients from public.zp_ingredients i where i.org_id=m.org_id and i.site_id=p_site;
 select coalesce(jsonb_agg(to_jsonb(l) order by l.received_at desc),'[]'::jsonb) into lots from (select id,ingredient_id,lot_label,supplier,remaining_milli,remaining_cost,expires_on,usable_until,received_at from public.zp_ingredient_lots where org_id=m.org_id and site_id=p_site order by received_at desc limit 200) l;
 select coalesce(jsonb_agg(to_jsonb(b) order by b.created_at desc),'[]'::jsonb) into batches from (select id,item_id,servings,cost_xaf,recipe_version_id,created_at from public.zp_production_batches where org_id=m.org_id and site_id=p_site order by created_at desc limit 100) b;
 select coalesce(jsonb_agg(to_jsonb(e) order by e.created_at desc),'[]'::jsonb) into expenses from (select id,category,label,amount_xaf,method,reference,expense_date,created_at from public.zp_expenses where org_id=m.org_id and site_id=p_site order by created_at desc limit 100) e;
 select coalesce(jsonb_agg(to_jsonb(c)),'[]'::jsonb) into recipes from (select item_id,ingredient_id,qty_milli from public.zp_recipe_components where org_id=m.org_id and site_id=p_site) c;
 return jsonb_build_object('ingredients',ingredients,'lots',lots,'batches',batches,'expenses',expenses,'recipes',recipes,'conversions',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'ingredient_id',c.ingredient_id,'label',c.label,'base_milli_per_unit',c.base_milli_per_unit) order by c.label) from public.zp_unit_conversions c where c.org_id=m.org_id and c.site_id=p_site),'[]'::jsonb),'recipe_versions',coalesce((select jsonb_agg(jsonb_build_object('id',v.id,'item_id',v.item_id,'version',v.version,'components',v.components,'reason',v.reason,'created_at',v.created_at) order by v.version desc) from public.zp_recipe_versions v where v.org_id=m.org_id and v.site_id=p_site),'[]'::jsonb),'recorded_expenses_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_expenses where org_id=m.org_id and site_id=p_site),'recorded_receipts_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and method<>'credit')+(select coalesce(sum(amount_xaf),0) from public.zp_credit_payments where org_id=m.org_id and site_id=p_site),'refunds_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_outflows where org_id=m.org_id and site_id=p_site and kind='refund'),'recorded_sales_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site),'recorded_cost_xaf',case when exists(select 1 from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site)
 and not exists(select 1 from public.zp_cash_receipts r join public.zp_order_lines l on l.order_id=r.order_id left join public.zp_sale_costs c on c.receipt_id=r.id and c.item_id=l.item_id where r.org_id=m.org_id and r.site_id=p_site and c.cost_xaf is null)
 then (select sum(cost_xaf) from public.zp_sale_costs where org_id=m.org_id and site_id=p_site) else null end,'accounting_status','mapping_required');end $$;
create or replace function public.zp_pilotage(p_access text,p_site uuid,p_start date,p_end date) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;today date:=(now() at time zone 'Africa/Douala')::date;lo timestamptz;hi timestamptz;revenue bigint;cost bigint;unknown_count bigint;receipt_count bigint;history jsonb;first_day date;expense bigint;low_count bigint;late_count bigint;feedback_count bigint;feedback_avg numeric;variance bigint;post_metrics jsonb;begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_start is null or p_end is null or p_start>p_end or p_end>today or p_end-p_start>365 then raise exception 'INVALID_PERIOD';end if;
 lo:=p_start::timestamp at time zone 'Africa/Douala';hi:=(p_end+1)::timestamp at time zone 'Africa/Douala';
 select coalesce(sum(r.amount_xaf),0),count(*) into revenue,receipt_count from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;
 select count(*) into unknown_count from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi and exists(select 1 from public.zp_order_lines l left join public.zp_sale_costs c on c.receipt_id=r.id and c.item_id=l.item_id where l.order_id=r.order_id and c.cost_xaf is null);
 if receipt_count>0 and unknown_count=0 then select coalesce(sum(c.cost_xaf),0) into cost from public.zp_sale_costs c join public.zp_cash_receipts r on r.id=c.receipt_id where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;end if;
 select coalesce(sum(amount_xaf),0) into expense from public.zp_expenses where org_id=m.org_id and site_id=p_site and expense_date between p_start and p_end;
 select count(*) into low_count from public.zp_ingredients i where i.org_id=m.org_id and i.site_id=p_site and i.reorder_milli>=coalesce((select sum(l.remaining_milli) from public.zp_ingredient_lots l where l.ingredient_id=i.id and (l.expires_on is null or l.expires_on>=today) and (l.usable_until is null or l.usable_until>now())),0);
 select count(*) into late_count from public.zp_orders o where o.org_id=m.org_id and o.site_id=p_site and o.status not in ('served','cancelled') and o.guest_served_at is null and o.promised_at<now();
 select count(*),round(avg(rating),2) into feedback_count,feedback_avg from public.zp_feedback where org_id=m.org_id and site_id=p_site and created_at>=lo and created_at<hi;
 select coalesce(sum(abs(counted_xaf-expected_xaf)),0) into variance from public.zp_cash_sessions where org_id=m.org_id and site_id=p_site and closed_at>=lo and closed_at<hi;
 select min((created_at at time zone 'Africa/Douala')::date) into first_day from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site;
 select coalesce(jsonb_agg(jsonb_build_object('day',x.receipt_day,'recorded_xaf',x.amount) order by x.receipt_day),'[]'::jsonb) into history from (select (created_at at time zone 'Africa/Douala')::date as receipt_day,sum(amount_xaf) as amount from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and created_at>=((today-28)::timestamp at time zone 'Africa/Douala') and created_at<(today::timestamp at time zone 'Africa/Douala') group by 1)x;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.post),'[]'::jsonb) into post_metrics from (select l.post,sum(l.qty) portions,sum(l.line_total_xaf) recorded_xaf from public.zp_cash_receipts r join public.zp_order_lines l on l.order_id=r.order_id where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi group by l.post)x;
 return jsonb_build_object('start',p_start,'end',p_end,'as_of',now(),'today',today,'first_recorded_sale_day',first_day,'refunds_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_outflows where org_id=m.org_id and site_id=p_site and kind='refund' and created_at>=lo and created_at<hi),'recorded_xaf',revenue,'collected_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and method<>'credit' and created_at>=lo and created_at<hi)+(select coalesce(sum(amount_xaf),0) from public.zp_credit_payments where org_id=m.org_id and site_id=p_site and created_at>=lo and created_at<hi),'receipts',receipt_count,'uncosted_receipts',unknown_count,'known_cost_xaf',cost,'gross_margin_xaf',case when cost is not null then revenue-cost else null end,'expenses_xaf',expense,'current_low_stock',low_count,'current_late_orders',late_count,'feedback_count',feedback_count,'feedback_average',feedback_avg,'absolute_cash_variance_xaf',variance,'history_28',history,'posts',post_metrics);
end $$;
create or replace view public.zp_ledger_sources with (security_invoker=true) as
 select org_id,site_id,(case when method='credit' then 'credit_sale' else 'sale' end)::text as kind,id as source_id,(created_at at time zone 'Africa/Douala')::date as entry_date,amount_xaf,'Sale receipt'::text as label from public.zp_cash_receipts
 union all select r.org_id,r.site_id,'sale_cost',r.id,(r.created_at at time zone 'Africa/Douala')::date,sum(c.cost_xaf)::bigint,'Cost of sale' from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id group by r.id,r.org_id,r.site_id,r.created_at having count(*)=count(c.cost_xaf) and sum(c.cost_xaf)>0
 union all select org_id,site_id,'purchase_receipt',id,(created_at at time zone 'Africa/Douala')::date,cost_xaf,'Purchase receipt' from public.zp_purchase_receipts where cost_xaf>0
 union all select org_id,site_id,'supplier_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Supplier payment' from public.zp_supplier_payments
 union all select org_id,site_id,'expense',id,expense_date,amount_xaf,label from public.zp_expenses
 union all select org_id,site_id,'inventory_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_inventory_counts where loss_cost>0
 union all select org_id,site_id,'deposit_'||direction,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Packaging deposit/refund' from public.zp_container_finance
 union all select org_id,site_id,'credit_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Customer credit payment' from public.zp_credit_payments
 union all select org_id,site_id,'braise_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,'Prepared stock loss' from public.zp_braise_losses where loss_cost>0
 union all select org_id,destination_site,'transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Material transfer loss' from public.zp_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,destination_site,'prepared_transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Preparation transfer loss' from public.zp_prepared_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,site_id,kind,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,reason from public.zp_cash_outflows where kind in ('refund','withdrawal');
alter table public.zp_cash_outflows enable row level security;
revoke all on public.zp_cash_outflows from public,anon,authenticated;
grant select,insert on public.zp_cash_outflows to service_role;
do $$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_cash_expected','zp_cash_outflow_record','zp_cash_outflows_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-expiry.sql
-- Configured shelf life, never an assumed food-safety duration. Prevent sale/service of expired preparations.

alter table public.zp_production_batches add column expires_at timestamptz;
create table public.zp_preparation_expiry_policies(
 item_id uuid primary key,org_id uuid not null,site_id uuid not null,hours int not null check(hours between 1 and 720),
 member_id uuid not null,reason text not null check(length(reason) between 5 and 500),updated_at timestamptz not null default now(),
 foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_expired_preparation_losses(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,batch_id uuid not null unique,
 member_id uuid not null,request_id uuid not null,servings int not null check(servings>0),loss_cost bigint not null check(loss_cost>=0),
 reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),unique(member_id,request_id),
 foreign key(batch_id,org_id,site_id) references public.zp_production_batches(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_preparation_expiry_set(p_access text,p_site uuid,p_item uuid,p_hours int,p_reason text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 if p_hours is null or p_hours not between 1 and 720 or length(trim(coalesce(p_reason,''))) not between 5 and 500 or not exists(select 1 from public.zp_recipe_components where item_id=p_item and org_id=m.org_id and site_id=p_site) then raise exception 'INVALID_EXPIRY_POLICY';end if;
 insert into public.zp_preparation_expiry_policies(item_id,org_id,site_id,hours,member_id,reason) values(p_item,m.org_id,p_site,p_hours,m.id,trim(p_reason))
 on conflict(item_id) do update set hours=excluded.hours,member_id=excluded.member_id,reason=excluded.reason,updated_at=now();return true;end $$;
create function public.zp_preparation_expiry_apply() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
declare h int;begin
 if new.recipe_version_id is not null and new.expires_at is null then
 select hours into h from public.zp_preparation_expiry_policies where item_id=new.item_id and org_id=new.org_id and site_id=new.site_id;
 if h is not null then new.expires_at:=new.created_at+make_interval(hours=>h);end if;
 end if;return new;end $$;
create trigger zp_preparation_expiry_apply before insert on public.zp_production_batches for each row execute function public.zp_preparation_expiry_apply();
create or replace function public.zp_item_open(p_item uuid,p_channel text) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $$
 select i.active and p_channel=any(i.available_channels) and public.zp_item_in_window(i.available_from,i.available_until,now()) and coalesce((select c.active from public.zp_category_controls c where c.site_id=i.site_id and c.category=i.category),true) and not exists(select 1 from public.zp_production_batches b where b.item_id=i.id and b.remaining_servings>0 and b.expires_at<=now()) from public.zp_menu_items i where i.id=p_item
$$;
create or replace function public.zp_advance_line(p_access text,p_site uuid,p_order uuid,p_item uuid,p_next text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;o public.zp_orders;current_state text;overall text;begin m:=public.zp_business_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into o from public.zp_orders where id=p_order and org_id=m.org_id and site_id=p_site for update;if o.id is null or o.status='cancelled' then raise exception 'DENIED';end if;
 select state into current_state from public.zp_order_lines where order_id=p_order and item_id=p_item;if current_state is null or (m.role_code not in ('promoteur','manager') and not (p_next='served' and public.zp_can_operate(m.id,p_site,'serve')) and not exists(select 1 from public.zp_order_lines l where l.order_id=p_order and l.item_id=p_item and public.zp_can_prepare(m.id,p_site,l.post,l.substation_id))) then raise exception 'DENIED';end if;
 if p_next='served' and o.channel='table' and exists(select 1 from public.zp_site_modes sm where sm.site_id=p_site and sm.org_id=m.org_id and sm.space='snack_bar') and not public.zp_can_operate(m.id,p_site,'serve') then raise exception 'DENIED';end if;
 if current_state=p_next then return o.status;end if;
 if exists(select 1 from public.zp_production_batches b where b.item_id=p_item and b.site_id=p_site and b.org_id=m.org_id and b.remaining_servings>0 and b.expires_at<=now()) then raise exception 'EXPIRED_PREPARATION_REVIEW';end if;
 if not ((current_state='received' and p_next='preparing') or (current_state='preparing' and p_next='ready') or (current_state='ready' and p_next='served')) then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_order_lines set state=p_next where order_id=p_order and item_id=p_item;
 select case when bool_and(state='served') then 'served' when bool_and(state in ('ready','served')) then 'ready' when bool_and(state='received') then 'received' else 'preparing' end into overall from public.zp_order_lines where order_id=p_order;
 update public.zp_orders set status=overall,served_at=case when overall='served' then clock_timestamp() else served_at end where id=p_order;
 insert into public.zp_order_events(order_id,org_id,site_id,member_id,event_type,payload) values(p_order,m.org_id,p_site,m.id,'line_state',jsonb_build_object('item_id',p_item,'state',p_next));return overall;end $$;
create or replace function public.zp_prepared_transfer_dispatch(p_access text,p_site uuid,p_id uuid) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_prepared_transfers;b public.zp_production_batches;item public.zp_menu_items;c bigint;begin m:=public.zp_transfer_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_prepared_transfers where id=p_id and org_id=m.org_id and source_site=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if x.state='in_transit' then return x.state;end if;if x.state<>'approved' then raise exception 'INVALID_TRANSITION';end if;
 if not public.zp_prepared_match(x.source_batch,x.destination_item,m.org_id,p_site,x.destination_site) then raise exception 'TRANSFER_ITEM_MISMATCH';end if;
 select * into b from public.zp_production_batches where id=x.source_batch and org_id=m.org_id and site_id=p_site for update;
 select * into item from public.zp_menu_items where id=b.item_id and org_id=m.org_id and site_id=p_site for update;
 if b.expires_at<=now() then raise exception 'EXPIRED_PREPARATION_REVIEW';end if;
 if b.remaining_servings<x.servings or item.available_qty<x.servings or item.sale_limit is not null or exists(select 1 from public.zp_order_lines l join public.zp_orders o on o.id=l.order_id where l.item_id=item.id and o.status<>'cancelled' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id)) then raise exception 'PREPARED_TRANSFER_STOCK_RESERVED';end if;
 c:=case when b.remaining_servings=x.servings then b.remaining_cost_xaf else floor(b.remaining_cost_xaf::numeric*x.servings/b.remaining_servings)::bigint end;
 update public.zp_production_batches set remaining_servings=remaining_servings-x.servings,remaining_cost_xaf=remaining_cost_xaf-c where id=b.id;
 update public.zp_menu_items set available_qty=available_qty-x.servings where id=item.id;
 update public.zp_prepared_transfers set state='in_transit',transferred_cost=c,dispatched_at=now(),dispatched_by=m.id where id=x.id;return 'in_transit';end $$;
create or replace function public.zp_prepared_transfer_receive(p_access text,p_site uuid,p_id uuid,p_servings int,p_reason text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_prepared_transfers;b uuid;c bigint;why text:=trim(coalesce(p_reason,''));begin m:=public.zp_transfer_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_prepared_transfers where id=p_id and org_id=m.org_id and destination_site=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if x.state='received' then if (x.received_servings,x.reason) is distinct from (p_servings,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return jsonb_build_object('id',x.id,'received_cost',x.received_cost,'loss_cost',x.transferred_cost-x.received_cost);end if;
 if x.state<>'in_transit' then raise exception 'INVALID_TRANSITION';end if;
 if p_servings is null or p_servings not between 0 and x.servings or length(why)>500 or (p_servings<>x.servings and length(why)<5) then raise exception 'TRANSFER_COUNT_REVIEW';end if;
 if not public.zp_prepared_match(x.source_batch,x.destination_item,m.org_id,x.source_site,p_site) then raise exception 'TRANSFER_ITEM_MISMATCH';end if;
 c:=case when p_servings=x.servings then x.transferred_cost else floor(x.transferred_cost::numeric*p_servings/x.servings)::bigint end;
 if p_servings>0 and exists(select 1 from public.zp_production_batches where id=x.source_batch and expires_at<=now()) then raise exception 'EXPIRED_PREPARATION_REVIEW';end if;
 if p_servings>0 then
  insert into public.zp_production_batches(org_id,site_id,item_id,member_id,request_id,servings,cost_xaf,remaining_servings,remaining_cost_xaf,expires_at) values(m.org_id,p_site,x.destination_item,m.id,gen_random_uuid(),p_servings,c,p_servings,c,(select expires_at from public.zp_production_batches where id=x.source_batch)) returning id into b;
  update public.zp_menu_items set available_qty=available_qty+p_servings where id=x.destination_item and org_id=m.org_id and site_id=p_site;
 end if;
 update public.zp_prepared_transfers set state='received',received_servings=p_servings,received_cost=c,destination_batch=b,reason=why,received_at=now(),received_by=m.id where id=x.id;
 return jsonb_build_object('id',x.id,'received_cost',c,'loss_cost',x.transferred_cost-c);end $$;
create function public.zp_expired_preparation_discard(p_access text,p_site uuid,p_batch uuid,p_request uuid,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;b public.zp_production_batches;x public.zp_expired_preparation_losses;i public.zp_menu_items;out_id uuid;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_expired_preparation_losses where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.batch_id,x.reason) is distinct from (p_site,p_batch,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 select * into b from public.zp_production_batches where id=p_batch and org_id=m.org_id and site_id=p_site for update;
 if b.id is null then raise exception 'DENIED';end if;
 select * into i from public.zp_menu_items where id=b.item_id for update;
 if p_request is null or length(why) not between 5 and 500 or b.expires_at is null or b.expires_at>now() or b.remaining_servings<=0 or i.available_qty<b.remaining_servings or i.sale_limit is not null or exists(select 1 from public.zp_order_lines l join public.zp_orders o on o.id=l.order_id where l.item_id=i.id and o.status<>'cancelled' and not exists(select 1 from public.zp_cash_receipts r where r.order_id=o.id)) then raise exception 'EXPIRED_PREPARATION_REVIEW';end if;
 insert into public.zp_expired_preparation_losses(org_id,site_id,batch_id,member_id,request_id,servings,loss_cost,reason) values(m.org_id,p_site,b.id,m.id,p_request,b.remaining_servings,b.remaining_cost_xaf,why) returning id into out_id;
 update public.zp_production_batches set remaining_servings=0,remaining_cost_xaf=0 where id=b.id;
 update public.zp_menu_items set available_qty=available_qty-b.remaining_servings where id=i.id;
 return out_id;end $$;
create function public.zp_preparation_expiry_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('items',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'hours',p.hours,'reason',p.reason) order by i.name) from public.zp_menu_items i left join public.zp_preparation_expiry_policies p on p.item_id=i.id where i.org_id=m.org_id and i.site_id=p_site and exists(select 1 from public.zp_recipe_components c where c.item_id=i.id)),'[]'::jsonb),
 'batches',coalesce((select jsonb_agg(jsonb_build_object('id',b.id,'name',i.name,'remaining_servings',b.remaining_servings,'remaining_cost_xaf',b.remaining_cost_xaf,'expires_at',b.expires_at,'expired',b.expires_at<=now()) order by b.expires_at nulls last) from public.zp_production_batches b join public.zp_menu_items i on i.id=b.item_id where b.org_id=m.org_id and b.site_id=p_site and b.remaining_servings>0),'[]'::jsonb),
 'losses',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select id,batch_id,servings,loss_cost,reason,created_at from public.zp_expired_preparation_losses where org_id=m.org_id and site_id=p_site order by created_at desc limit 200)q),'[]'::jsonb));end $$;
create or replace view public.zp_ledger_sources with (security_invoker=true) as
 select org_id,site_id,(case when method='credit' then 'credit_sale' else 'sale' end)::text as kind,id as source_id,(created_at at time zone 'Africa/Douala')::date as entry_date,amount_xaf,'Sale receipt'::text as label from public.zp_cash_receipts
 union all select r.org_id,r.site_id,'sale_cost',r.id,(r.created_at at time zone 'Africa/Douala')::date,sum(c.cost_xaf)::bigint,'Cost of sale' from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id group by r.id,r.org_id,r.site_id,r.created_at having count(*)=count(c.cost_xaf) and sum(c.cost_xaf)>0
 union all select org_id,site_id,'purchase_receipt',id,(created_at at time zone 'Africa/Douala')::date,cost_xaf,'Purchase receipt' from public.zp_purchase_receipts where cost_xaf>0
 union all select org_id,site_id,'supplier_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Supplier payment' from public.zp_supplier_payments
 union all select org_id,site_id,'expense',id,expense_date,amount_xaf,label from public.zp_expenses
 union all select org_id,site_id,'inventory_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_inventory_counts where loss_cost>0
 union all select org_id,site_id,'deposit_'||direction,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Packaging deposit/refund' from public.zp_container_finance
 union all select org_id,site_id,'credit_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Customer credit payment' from public.zp_credit_payments
 union all select org_id,site_id,'braise_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,'Prepared stock loss' from public.zp_braise_losses where loss_cost>0
 union all select org_id,destination_site,'transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Material transfer loss' from public.zp_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,destination_site,'prepared_transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Preparation transfer loss' from public.zp_prepared_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,site_id,kind,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,reason from public.zp_cash_outflows where kind in ('refund','withdrawal')
 union all select org_id,site_id,'prepared_expiry_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_expired_preparation_losses where loss_cost>0;
do $$ declare t text;f record;begin
 foreach t in array array['zp_preparation_expiry_policies','zp_expired_preparation_losses'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert on public.%I to service_role',t);end loop;
 grant update on public.zp_preparation_expiry_policies to service_role;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_preparation_expiry_set','zp_preparation_expiry_apply','zp_expired_preparation_discard','zp_preparation_expiry_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-inventory-gains.sql
-- Positive physical count: separate documented review, never an automatic zero-cost stock increase.

-- Original receipt quantity and cost remain immutable; independently approved gains extend their bounds.
alter table public.zp_ingredient_lots add column gain_milli bigint not null default 0 check(gain_milli>=0),add column gain_cost bigint not null default 0 check(gain_cost>=0);
do $$ declare x record;begin
 for x in select conname,pg_get_constraintdef(oid) as def from pg_constraint where conrelid='public.zp_ingredient_lots'::regclass and contype='c' loop
  if x.def like '%remaining_milli%received_milli%' or x.def like '%remaining_cost%received_cost%' then execute format('alter table public.zp_ingredient_lots drop constraint %I',x.conname);end if;
 end loop;
end $$;
alter table public.zp_ingredient_lots add constraint zp_lot_remaining_with_gains check(remaining_milli>=0 and remaining_milli<=received_milli+gain_milli),add constraint zp_lot_cost_with_gains check(remaining_cost>=0 and remaining_cost<=received_cost+gain_cost);
create table public.zp_inventory_gains(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,lot_id uuid not null,member_id uuid not null,request_id uuid not null,
 before_milli bigint not null check(before_milli>=0),before_cost bigint not null check(before_cost>=0),counted_milli bigint not null check(counted_milli>before_milli),
 reason text not null check(length(reason) between 5 and 500),state text not null default 'pending' check(state in ('pending','approved','rejected')),
 approved_value bigint check(approved_value>=0),evidence text,decided_by uuid,decided_at timestamptz,created_at timestamptz not null default now(),
 unique(member_id,request_id),foreign key(lot_id,org_id,site_id) references public.zp_ingredient_lots(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(decided_by,org_id) references public.zp_members(id,org_id));
create function public.zp_inventory_gain_request(p_access text,p_site uuid,p_lot uuid,p_request uuid,p_expected bigint,p_counted bigint,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;l public.zp_ingredient_lots;x public.zp_inventory_gains;i uuid;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_inventory_gains where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.lot_id,x.before_milli,x.counted_milli,x.reason) is distinct from (p_site,p_lot,p_expected,p_counted,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 select * into l from public.zp_ingredient_lots where id=p_lot and org_id=m.org_id and site_id=p_site for update;if l.id is null then raise exception 'DENIED';end if;
 if p_expected is distinct from l.remaining_milli then raise exception 'STALE_INVENTORY_COUNT';end if;
 if p_request is null or p_counted is null or p_counted<=p_expected or p_counted>1000000000 or length(why) not between 5 and 500 then raise exception 'INVALID_INVENTORY_GAIN';end if;
 if l.expires_on<(now() at time zone 'Africa/Douala')::date or l.usable_until<=now() then raise exception 'INVALID_INVENTORY_GAIN';end if;
 insert into public.zp_inventory_gains(org_id,site_id,lot_id,member_id,request_id,before_milli,before_cost,counted_milli,reason) values(m.org_id,p_site,l.id,m.id,p_request,l.remaining_milli,l.remaining_cost,p_counted,why) returning id into i;return i;end $$;
create function public.zp_inventory_gain_decide(p_access text,p_site uuid,p_id uuid,p_decision text,p_value bigint,p_evidence text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_inventory_gains;l public.zp_ingredient_lots;proof text:=trim(coalesce(p_evidence,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_inventory_gains where id=p_id and org_id=m.org_id and site_id=p_site for update;if x.id is null then raise exception 'DENIED';end if;
 if p_decision is null or p_decision not in ('approved','rejected') or length(proof) not between 5 and 500 or (p_decision='approved' and (p_value is null or p_value not between 0 and 2147483647)) or (p_decision='rejected' and p_value is not null) then raise exception 'INVALID_INVENTORY_GAIN';end if;
 if x.state<>'pending' then if (x.state,x.approved_value,x.evidence) is distinct from (p_decision,p_value,proof) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.state;end if;
 if p_decision='approved' then
  select * into l from public.zp_ingredient_lots where id=x.lot_id and org_id=m.org_id and site_id=p_site for update;
  if (l.remaining_milli,l.remaining_cost) is distinct from (x.before_milli,x.before_cost) then raise exception 'STALE_INVENTORY_COUNT';end if;
  if l.expires_on<(now() at time zone 'Africa/Douala')::date or l.usable_until<=now() then raise exception 'INVALID_INVENTORY_GAIN';end if;
  update public.zp_ingredient_lots set remaining_milli=x.counted_milli,remaining_cost=remaining_cost+p_value,gain_milli=gain_milli+(x.counted_milli-x.before_milli),gain_cost=gain_cost+p_value where id=l.id;
 end if;
 update public.zp_inventory_gains set state=p_decision,approved_value=p_value,evidence=proof,decided_by=m.id,decided_at=clock_timestamp() where id=x.id;return p_decision;end $$;
create function public.zp_inventory_gain_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('can_decide',m.role_code='promoteur','requests',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select g.id,g.lot_id,l.lot_label,g.before_milli,g.counted_milli,g.before_cost,g.reason,g.state,g.approved_value,g.evidence,g.member_id,g.decided_by,g.created_at,g.decided_at from public.zp_inventory_gains g join public.zp_ingredient_lots l on l.id=g.lot_id where g.org_id=m.org_id and g.site_id=p_site order by g.created_at desc limit 200)x),'[]'::jsonb));end $$;
create or replace view public.zp_ledger_sources with (security_invoker=true) as
 select org_id,site_id,(case when method='credit' then 'credit_sale' else 'sale' end)::text as kind,id as source_id,(created_at at time zone 'Africa/Douala')::date as entry_date,amount_xaf,'Sale receipt'::text as label from public.zp_cash_receipts
 union all select r.org_id,r.site_id,'sale_cost',r.id,(r.created_at at time zone 'Africa/Douala')::date,sum(c.cost_xaf)::bigint,'Cost of sale' from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id group by r.id,r.org_id,r.site_id,r.created_at having count(*)=count(c.cost_xaf) and sum(c.cost_xaf)>0
 union all select org_id,site_id,'purchase_receipt',id,(created_at at time zone 'Africa/Douala')::date,cost_xaf,'Purchase receipt' from public.zp_purchase_receipts where cost_xaf>0
 union all select org_id,site_id,'supplier_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Supplier payment' from public.zp_supplier_payments
 union all select org_id,site_id,'expense',id,expense_date,amount_xaf,label from public.zp_expenses
 union all select org_id,site_id,'inventory_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_inventory_counts where loss_cost>0
 union all select org_id,site_id,'deposit_'||direction,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Packaging deposit/refund' from public.zp_container_finance
 union all select org_id,site_id,'credit_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Customer credit payment' from public.zp_credit_payments
 union all select org_id,site_id,'braise_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,'Prepared stock loss' from public.zp_braise_losses where loss_cost>0
 union all select org_id,destination_site,'transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Material transfer loss' from public.zp_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,destination_site,'prepared_transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Preparation transfer loss' from public.zp_prepared_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,site_id,kind,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,reason from public.zp_cash_outflows where kind in ('refund','withdrawal')
 union all select org_id,site_id,'prepared_expiry_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_expired_preparation_losses where loss_cost>0
 union all select org_id,site_id,'inventory_gain',id,(decided_at at time zone 'Africa/Douala')::date,approved_value,reason from public.zp_inventory_gains where state='approved' and approved_value>0;
alter table public.zp_inventory_gains enable row level security;
revoke all on public.zp_inventory_gains from public,anon,authenticated;
grant select,insert,update on public.zp_inventory_gains to service_role;
do $$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_inventory_gain_request','zp_inventory_gain_decide','zp_inventory_gain_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-direct-sale.sql
-- A direct-sale item uses a configured exact stock quantum. Raw stock is reserved by order, consumed only when sale is confirmed.

create table public.zp_direct_sale_rules(
 item_id uuid primary key,org_id uuid not null,site_id uuid not null,ingredient_id uuid not null,qty_milli bigint not null check(qty_milli between 1 and 1000000000),
 member_id uuid not null,reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),
 foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),foreign key(ingredient_id,org_id,site_id) references public.zp_ingredients(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_direct_sale_allocations(
 receipt_id uuid not null,item_id uuid not null,lot_id uuid not null,org_id uuid not null,site_id uuid not null,qty_milli bigint not null check(qty_milli>0),cost_xaf bigint not null check(cost_xaf>=0),
 primary key(receipt_id,item_id,lot_id),foreign key(receipt_id,item_id) references public.zp_sale_costs(receipt_id,item_id),foreign key(lot_id,org_id,site_id) references public.zp_ingredient_lots(id,org_id,site_id),foreign key(receipt_id,org_id,site_id) references public.zp_cash_receipts(id,org_id,site_id));
create function public.zp_direct_free(p_ingredient uuid) returns numeric language sql stable security invoker set search_path=pg_catalog,public as $$
 select coalesce((select sum(remaining_milli) from public.zp_ingredient_lots where ingredient_id=p_ingredient and (expires_on is null or expires_on>=(now() at time zone 'Africa/Douala')::date) and (usable_until is null or usable_until>now())),0)-coalesce((select sum(l.qty::numeric*r.qty_milli) from public.zp_direct_sale_rules r join public.zp_order_lines l on l.item_id=r.item_id join public.zp_orders o on o.id=l.order_id where r.ingredient_id=p_ingredient and o.status<>'cancelled' and not exists(select 1 from public.zp_cash_receipts x where x.order_id=o.id)),0);
$$;
create function public.zp_direct_capacity(p_item uuid) returns int language sql stable security invoker set search_path=pg_catalog,public as $$
 select coalesce((select least(2147483647,greatest(0,floor(public.zp_direct_free(r.ingredient_id)/r.qty_milli)))::int from public.zp_direct_sale_rules r where r.item_id=p_item),2147483647);
$$;
create function public.zp_direct_sale_set(p_access text,p_site uuid,p_item uuid,p_ingredient uuid,p_qty bigint,p_reason text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i public.zp_menu_items;g public.zp_ingredients;u text;begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into i from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site for update;
 select * into g from public.zp_ingredients where id=p_ingredient and org_id=m.org_id and site_id=p_site;
 if i.id is null or g.id is null then raise exception 'DENIED';end if;
 if p_qty is null or p_qty not between 1 and 1000000000 or length(trim(coalesce(p_reason,''))) not between 5 and 500 or i.kind='formula' or exists(select 1 from public.zp_recipe_components where item_id=i.id) or exists(select 1 from public.zp_production_batches where item_id=i.id) or exists(select 1 from public.zp_order_lines where item_id=i.id) then raise exception 'DIRECT_RULE_REQUIRES_UNUSED_ITEM';end if;
 if lower(trim(g.unit))='kg' then u:=p_qty::text||' g';elsif lower(trim(g.unit))='g' and p_qty%1000=0 then u:=(p_qty/1000)::text||' g';else u:=trim(to_char(p_qty::numeric/1000,'FM9999999990.999'))||' '||g.unit;end if;
 update public.zp_menu_items set sale_unit=u where id=i.id;
 insert into public.zp_direct_sale_rules(item_id,org_id,site_id,ingredient_id,qty_milli,member_id,reason) values(i.id,m.org_id,p_site,g.id,p_qty,m.id,trim(p_reason));
 return true;end $$;
create function public.zp_direct_recipe_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
begin if exists(select 1 from public.zp_direct_sale_rules where item_id=new.item_id) then raise exception 'DIRECT_ITEM_NO_PRODUCTION';end if;return new;end $$;
create trigger zp_direct_recipe_guard before insert or update on public.zp_recipe_components for each row execute function public.zp_direct_recipe_guard();
create function public.zp_direct_reservation_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
declare g uuid;begin
 select ingredient_id into g from public.zp_direct_sale_rules where item_id=new.item_id;
 if g is not null and public.zp_direct_free(g)<0 then raise exception 'DIRECT_STOCK_SHORTAGE';end if;return new;end $$;
create trigger zp_direct_reservation_guard after insert on public.zp_order_lines for each row execute function public.zp_direct_reservation_guard();
create function public.zp_direct_lot_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
begin if (new.remaining_milli<old.remaining_milli or new.expires_on is distinct from old.expires_on or new.usable_until is distinct from old.usable_until) and exists(select 1 from public.zp_direct_sale_rules where ingredient_id=new.ingredient_id) and public.zp_direct_free(new.ingredient_id)<0 then raise exception 'DIRECT_STOCK_RESERVED';end if;return new;end $$;
create trigger zp_direct_lot_guard after update of remaining_milli,expires_on,usable_until on public.zp_ingredient_lots for each row execute function public.zp_direct_lot_guard();
create or replace function public.zp_component_capacity(p_item uuid,p_channel text,p_qty int) returns int language sql stable security invoker set search_path=pg_catalog,public as $$
 select case when i.kind<>'formula' and public.zp_item_open(i.id,p_channel) then least(i.available_qty,coalesce(i.sale_limit,i.available_qty),public.zp_direct_capacity(i.id))/p_qty else 0 end from public.zp_menu_items i where i.id=p_item
$$;
create or replace function public.zp_sellable_channel_qty(p_item uuid,p_channel text) returns int language sql stable security invoker set search_path=pg_catalog,public as $$
 select case when not public.zp_item_open(i.id,p_channel) then 0 when i.kind<>'formula' then least(i.available_qty,coalesce(i.sale_limit,i.available_qty),public.zp_direct_capacity(i.id)) else
 least(coalesce((select min(public.zp_component_capacity(f.component_id,p_channel,f.qty)) from public.zp_formula_components f where f.formula_id=i.id),0),
 coalesce((select min(coalesce((select max(public.zp_component_capacity(o.component_id,p_channel,g.qty)) from public.zp_formula_options o where o.group_id=g.id),0)) from public.zp_formula_groups g where g.formula_id=i.id and g.required),2147483647)) end
 from public.zp_menu_items i where i.id=p_item
$$;
create or replace function public.zp_allocate_sale_cost() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
declare l record;b record;raw record;lot record;raw_need bigint;raw_take bigint;need int;take int;cost bigint;total bigint;begin
 for l in select * from public.zp_order_lines where order_id=new.order_id and org_id=new.org_id and site_id=new.site_id order by item_id loop
 insert into public.zp_sale_costs(receipt_id,org_id,site_id,item_id,qty,cost_xaf) values(new.id,new.org_id,new.site_id,l.item_id,l.qty,null);
 select * into raw from public.zp_direct_sale_rules where item_id=l.item_id and org_id=new.org_id and site_id=new.site_id;
 if found then
  raw_need:=raw.qty_milli*l.qty;total:=0;
  for lot in select * from public.zp_ingredient_lots where ingredient_id=raw.ingredient_id and org_id=new.org_id and site_id=new.site_id and remaining_milli>0 and (expires_on is null or expires_on>=(now() at time zone 'Africa/Douala')::date) and (usable_until is null or usable_until>now()) order by least(usable_until,(expires_on+1)::timestamp at time zone 'Africa/Douala') nulls last,received_at,id for update loop
   exit when raw_need=0;raw_take:=least(raw_need,lot.remaining_milli);
   cost:=case when raw_take=lot.remaining_milli then lot.remaining_cost else floor(lot.remaining_cost::numeric*raw_take/lot.remaining_milli)::bigint end;
   update public.zp_ingredient_lots set remaining_milli=remaining_milli-raw_take,remaining_cost=remaining_cost-cost where id=lot.id;
   insert into public.zp_direct_sale_allocations values(new.id,l.item_id,lot.id,new.org_id,new.site_id,raw_take,cost);
   total:=total+cost;raw_need:=raw_need-raw_take;
  end loop;
  if raw_need>0 then raise exception 'DIRECT_STOCK_SHORTAGE';end if;
  update public.zp_sale_costs set cost_xaf=total where receipt_id=new.id and item_id=l.item_id;continue;
 end if;
 if not exists(select 1 from public.zp_recipe_components where item_id=l.item_id and org_id=new.org_id and site_id=new.site_id) then continue;end if;
 need:=l.qty;total:=0;
 for b in select * from public.zp_production_batches where item_id=l.item_id and org_id=new.org_id and site_id=new.site_id and remaining_servings>0 order by created_at,id for update loop
 exit when need=0;take:=least(need,b.remaining_servings);
 cost:=case when take=b.remaining_servings then b.remaining_cost_xaf else floor(b.remaining_cost_xaf::numeric*take/b.remaining_servings)::bigint end;
 update public.zp_production_batches set remaining_servings=remaining_servings-take,remaining_cost_xaf=remaining_cost_xaf-cost where id=b.id;
 insert into public.zp_sale_cost_allocations values(new.id,l.item_id,b.id,new.org_id,new.site_id,take,cost);
 total:=total+cost;need:=need-take;
 end loop;
 if need>0 then raise exception 'PRODUCTION_COST_SHORTAGE';end if;
 update public.zp_sale_costs set cost_xaf=total where receipt_id=new.id and item_id=l.item_id;
 end loop;return new;end $$;
create function public.zp_direct_sale_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);return jsonb_build_object('rules',coalesce((select jsonb_agg(jsonb_build_object('item_id',r.item_id,'name',i.name,'unit',i.sale_unit,'price_xaf',i.price_xaf,'ingredient',g.name,'qty_milli',r.qty_milli,'available',public.zp_direct_capacity(i.id)) order by i.name) from public.zp_direct_sale_rules r join public.zp_menu_items i on i.id=r.item_id join public.zp_ingredients g on g.id=r.ingredient_id where r.org_id=m.org_id and r.site_id=p_site),'[]'::jsonb),'can_configure',m.role_code='promoteur');end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_direct_sale_rules','zp_direct_sale_allocations'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_direct_free','zp_direct_capacity','zp_direct_sale_set','zp_direct_recipe_guard','zp_direct_reservation_guard','zp_direct_lot_guard','zp_direct_sale_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;
end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-financial-statements.sql
-- Management statements, based only on validated journal entries and explicit account classification.

create table public.zp_ledger_classifications(
 account_id uuid primary key,org_id uuid not null,site_id uuid not null,kind text not null check(kind in ('asset','liability','equity','revenue','expense')),
 member_id uuid not null,reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),
 foreign key(account_id,org_id,site_id) references public.zp_ledger_accounts(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_ledger_classify(p_access text,p_site uuid,p_account uuid,p_kind text,p_reason text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_ledger_classifications;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_ledger_owner(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 if not exists(select 1 from public.zp_ledger_accounts where id=p_account and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 if p_kind is null or p_kind not in ('asset','liability','equity','revenue','expense') or length(why) not between 5 and 500 then raise exception 'INVALID_LEDGER_CLASSIFICATION';end if;
 select * into x from public.zp_ledger_classifications where account_id=p_account;
 if x.account_id is not null then if (x.kind,x.reason) is distinct from (p_kind,why) then raise exception 'LEDGER_CLASSIFICATION_IMMUTABLE';end if;return true;end if;
 insert into public.zp_ledger_classifications(account_id,org_id,site_id,kind,member_id,reason) values(p_account,m.org_id,p_site,p_kind,m.id,why);return true;end $$;
create function public.zp_ledger_statement(p_access text,p_site uuid,p_from date,p_to date) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;r jsonb;begin m:=public.zp_ledger_owner(p_access,p_site);
 if p_from is null or p_to is null or p_from>p_to or p_to>(now() at time zone 'Africa/Douala')::date then raise exception 'INVALID_STATEMENT_PERIOD';end if;
 with postings as (select e.entry_date,(l->>'account_id')::uuid account_id,(l->>'amount_xaf')::numeric*case l->>'side' when 'debit' then 1 else -1 end signed from public.zp_ledger_entries e cross join lateral jsonb_array_elements(public.zp_ledger_lines_for(e.id)) l where e.org_id=m.org_id and e.site_id=p_site and e.entry_date<=p_to),
 amounts as (select a.id,a.code,a.label,c.kind,c.reason,coalesce(sum(p.signed),0) balance,coalesce(sum(p.signed) filter(where p.entry_date>=p_from),0) period,count(p.account_id) entries from public.zp_ledger_accounts a left join public.zp_ledger_classifications c on c.account_id=a.id left join postings p on p.account_id=a.id where a.org_id=m.org_id and a.site_id=p_site group by a.id,a.code,a.label,c.kind,c.reason),
 summary as (select coalesce(sum(balance) filter(where kind='asset'),0) assets,-coalesce(sum(balance) filter(where kind='liability'),0) liabilities,-coalesce(sum(balance) filter(where kind='equity'),0) equity,-coalesce(sum(balance) filter(where kind in ('revenue','expense')),0) cumulative_result,-coalesce(sum(period) filter(where kind='revenue'),0) revenue,coalesce(sum(period) filter(where kind='expense'),0) expenses,count(*) filter(where kind is null and entries>0) unclassified,coalesce(sum(balance),0) net from amounts)
 select jsonb_build_object('from',p_from,'to',p_to,'accounts',coalesce((select jsonb_agg(jsonb_build_object('id',id,'code',code,'label',label,'kind',kind,'reason',reason,'balance_xaf',balance::text,'period_xaf',period::text,'entries',entries) order by code) from amounts),'[]'::jsonb),'assets_xaf',assets::text,'liabilities_xaf',liabilities::text,'equity_xaf',equity::text,'cumulative_result_xaf',cumulative_result::text,'revenue_xaf',revenue::text,'expenses_xaf',expenses::text,'result_xaf',(revenue-expenses)::text,'balance_gap_xaf',(assets-liabilities-equity-cumulative_result)::text,'unclassified',unclassified,'journal_gap_xaf',net::text,
 'pending_sources',(select count(*) from public.zp_ledger_sources s where s.org_id=m.org_id and s.site_id=p_site and s.entry_date<=p_to and not exists(select 1 from public.zp_ledger_entries e where e.site_id=s.site_id and e.source_kind=s.kind and e.source_id=s.source_id)),
 'unknown_cost_receipts',(select count(distinct r.id) from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id where r.org_id=m.org_id and r.site_id=p_site and (r.created_at at time zone 'Africa/Douala')::date<=p_to and c.cost_xaf is null),
 'closed_through',(select max(through_date) from public.zp_ledger_closures where org_id=m.org_id and site_id=p_site)) into r from summary;return r;end $$;
create table public.zp_credit_limit_history(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,account_id uuid not null,member_id uuid not null,request_id uuid not null,
 old_limit bigint not null,new_limit bigint not null check(new_limit between 1 and 2147483647),reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),
 unique(member_id,request_id),foreign key(account_id,org_id,site_id) references public.zp_credit_accounts(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_credit_limit_revise(p_access text,p_site uuid,p_account uuid,p_request uuid,p_expected bigint,p_limit bigint,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;a public.zp_credit_accounts;x public.zp_credit_limit_history;i uuid;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_credit_limit_history where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.account_id,x.old_limit,x.new_limit,x.reason) is distinct from (p_site,p_account,p_expected,p_limit,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 select * into a from public.zp_credit_accounts where id=p_account and org_id=m.org_id and site_id=p_site for update;if a.id is null then raise exception 'DENIED';end if;
 if a.limit_xaf is distinct from p_expected then raise exception 'STALE_CREDIT_LIMIT';end if;
 if p_request is null or p_limit is null or p_limit not between 1 and 2147483647 or p_limit=p_expected or length(why) not between 5 and 500 then raise exception 'INVALID_CREDIT_LIMIT';end if;
 insert into public.zp_credit_limit_history(org_id,site_id,account_id,member_id,request_id,old_limit,new_limit,reason) values(m.org_id,p_site,a.id,m.id,p_request,a.limit_xaf,p_limit,why) returning id into i;
 update public.zp_credit_accounts set limit_xaf=p_limit where id=a.id;return i;end $$;
create table public.zp_credit_followups(
 sale_id uuid not null,followup_id uuid not null unique,org_id uuid not null,site_id uuid not null,member_id uuid not null,request_id uuid not null,primary key(member_id,request_id),
 foreign key(sale_id,org_id,site_id) references public.zp_credit_sales(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_credit_followup(p_access text,p_site uuid,p_sale uuid,p_request uuid,p_channel text,p_due date) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;s public.zp_credit_sales;x public.zp_credit_followups;customer uuid;i uuid;begin
 m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into s from public.zp_credit_sales where id=p_sale and org_id=m.org_id and site_id=p_site;if s.id is null or s.split_mode is not null then raise exception 'DENIED';end if;
 select * into x from public.zp_credit_followups where member_id=m.id and request_id=p_request;
 if x.followup_id is not null then
 if (x.site_id,x.sale_id) is distinct from (p_site,p_sale) or not exists(select 1 from public.zp_customer_followups where id=x.followup_id and channel=p_channel and due_on=p_due) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.followup_id;end if;
 if s.balance_xaf=0 or p_request is null or p_due is null or p_due<(now() at time zone 'Africa/Douala')::date or p_channel is null or p_channel not in ('telephone','whatsapp','in_person') then raise exception 'INVALID_CREDIT_FOLLOWUP';end if;
 select customer_id into customer from public.zp_credit_accounts where id=s.account_id;
 i:=public.zp_followup_create(p_access,p_site,customer,p_request,'Relance créance / Credit follow-up #'||left(s.id::text,8),p_channel,p_due);
 insert into public.zp_credit_followups values(s.id,i,m.org_id,p_site,m.id,p_request);return i;end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_ledger_classifications','zp_credit_limit_history','zp_credit_followups'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_ledger_classify','zp_ledger_statement','zp_credit_limit_revise','zp_credit_followup') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Explicitly authorized accounting rules; no preset tax regime or automatic financial posting.
create table public.zp_ledger_mapping_versions(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,request_id uuid not null,
 kind text not null,version int not null check(version>0),debit_account uuid not null,credit_account uuid not null,
 journal_code text not null check(length(journal_code) between 1 and 30),reason text not null check(length(reason) between 5 and 500),
 created_at timestamptz not null default now(),unique(site_id,kind,version),unique(member_id,request_id),
 check(debit_account<>credit_account),foreign key(debit_account,org_id,site_id) references public.zp_ledger_accounts(id,org_id,site_id),
 foreign key(credit_account,org_id,site_id) references public.zp_ledger_accounts(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_ledger_mapping_posts(entry_id uuid primary key references public.zp_ledger_entries(id),mapping_id uuid not null references public.zp_ledger_mapping_versions(id));
create function public.zp_ledger_mapping_set(p_access text,p_site uuid,p_request uuid,p_kind text,p_expected int,p_debit uuid,p_credit uuid,p_journal text,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $map$
declare m public.zp_members;x public.zp_ledger_mapping_versions;v int;i uuid;j text:=upper(trim(coalesce(p_journal,'')));why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_ledger_owner(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 if p_request is null or p_kind is null or p_kind not in ('sale','credit_sale','credit_payment','sale_cost','purchase_receipt','supplier_payment','expense','inventory_loss','deposit_in','deposit_out','braise_loss','transfer_loss','prepared_transfer_loss','refund','withdrawal','prepared_expiry_loss','inventory_gain','credit_note','credit_refund','stock_return','supplier_return','supplier_refund') or p_expected is null or p_expected<0 or p_debit is null or p_credit is null or p_debit=p_credit or length(j) not between 1 and 30 or length(why) not between 5 and 500 then raise exception 'INVALID_LEDGER_MAPPING';end if;
 select * into x from public.zp_ledger_mapping_versions where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.kind,x.version,x.debit_account,x.credit_account,x.journal_code,x.reason) is distinct from (p_site,p_kind,p_expected+1,p_debit,p_credit,j,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 if (select count(*) from public.zp_ledger_accounts a join public.zp_ledger_classifications c on c.account_id=a.id where a.org_id=m.org_id and a.site_id=p_site and a.id in (p_debit,p_credit))<>2 then raise exception 'LEDGER_MAPPING_REQUIRES_CLASSIFIED_ACCOUNTS';end if;
 select coalesce(max(version),0) into v from public.zp_ledger_mapping_versions where site_id=p_site and kind=p_kind;
 if v<>p_expected then raise exception 'STALE_LEDGER_MAPPING';end if;
 insert into public.zp_ledger_mapping_versions(org_id,site_id,member_id,request_id,kind,version,debit_account,credit_account,journal_code,reason) values(m.org_id,p_site,m.id,p_request,p_kind,v+1,p_debit,p_credit,j,why) returning id into i;return i;end $map$;
create function public.zp_ledger_mapping_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $map$
declare m public.zp_members;begin m:=public.zp_ledger_owner(p_access,p_site);
 return jsonb_build_object('rules',coalesce((select jsonb_agg(to_jsonb(v) order by v.kind,v.version desc) from (select x.id,x.kind,x.version,x.debit_account,x.credit_account,x.journal_code,x.reason,x.created_at,d.code debit_code,c.code credit_code,(x.version=max(x.version) over(partition by x.kind)) active from public.zp_ledger_mapping_versions x join public.zp_ledger_accounts d on d.id=x.debit_account join public.zp_ledger_accounts c on c.id=x.credit_account where x.org_id=m.org_id and x.site_id=p_site)v),'[]'::jsonb),'accounts',coalesce((select jsonb_agg(jsonb_build_object('id',a.id,'code',a.code,'label',a.label,'kind',c.kind) order by a.code) from public.zp_ledger_accounts a join public.zp_ledger_classifications c on c.account_id=a.id where a.org_id=m.org_id and a.site_id=p_site),'[]'::jsonb));end $map$;
create function public.zp_ledger_post_mapped(p_access text,p_site uuid,p_mapping uuid,p_source uuid,p_request uuid,p_label text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $map$
declare m public.zp_members;x public.zp_ledger_mapping_versions;e public.zp_ledger_entries;i uuid;begin
 m:=public.zp_ledger_owner(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_ledger_mapping_versions where id=p_mapping and org_id=m.org_id and site_id=p_site;if x.id is null then raise exception 'DENIED';end if;
 select * into e from public.zp_ledger_entries where member_id=m.id and request_id=p_request;
 if e.id is not null then if not exists(select 1 from public.zp_ledger_mapping_posts where entry_id=e.id and mapping_id=x.id) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return public.zp_ledger_post(p_access,p_site,x.kind,p_source,p_request,x.journal_code,x.debit_account,x.credit_account,p_label);end if;
 if exists(select 1 from public.zp_ledger_mapping_versions where site_id=p_site and kind=x.kind and version>x.version) then raise exception 'STALE_LEDGER_MAPPING';end if;
 i:=public.zp_ledger_post(p_access,p_site,x.kind,p_source,p_request,x.journal_code,x.debit_account,x.credit_account,p_label);
 insert into public.zp_ledger_mapping_posts values(i,x.id);return i;end $map$;
alter table public.zp_ledger_mapping_versions enable row level security;
alter table public.zp_ledger_mapping_posts enable row level security;
revoke all on public.zp_ledger_mapping_versions,public.zp_ledger_mapping_posts from public,anon,authenticated;
grant select,insert on public.zp_ledger_mapping_versions,public.zp_ledger_mapping_posts to service_role;
revoke all on function public.zp_ledger_mapping_set(text,uuid,uuid,text,int,uuid,uuid,text,text),public.zp_ledger_mapping_snapshot(text,uuid),public.zp_ledger_post_mapped(text,uuid,uuid,uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.zp_ledger_mapping_set(text,uuid,uuid,text,int,uuid,uuid,text,text),public.zp_ledger_mapping_snapshot(text,uuid),public.zp_ledger_post_mapped(text,uuid,uuid,uuid,uuid,text) to service_role;

-- Source docs/apps/zipple/n2-n5/bulk3-weighted-preparation.sql
-- Exact sale quantum in grams; actual weighed yield determines sellable stock, not planned yield.

create table public.zp_weighted_preparation_rules(
 item_id uuid primary key,org_id uuid not null,site_id uuid not null,quantum_g int not null check(quantum_g between 1 and 10000),
 member_id uuid not null,reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),
 foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_weighted_preparations(
 batch_id uuid primary key,org_id uuid not null,site_id uuid not null,item_id uuid not null,member_id uuid not null,request_id uuid not null,
 input_units int not null check(input_units between 1 and 10000),output_units int not null check(output_units between 1 and 10000),
 quantum_g int not null check(quantum_g between 1 and 10000),yield_id uuid not null unique,ingredient_id uuid not null,
 raw_g bigint not null,cooked_g bigint not null,sellable_g bigint not null,note text not null,
 unique(member_id,request_id),check(sellable_g=output_units::bigint*quantum_g),foreign key(batch_id,org_id,site_id) references public.zp_production_batches(id,org_id,site_id),
 foreign key(yield_id,org_id,site_id) references public.zp_braise_yields(id,org_id,site_id),
 foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),foreign key(ingredient_id,org_id,site_id) references public.zp_ingredients(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_weighted_rule_set(p_access text,p_site uuid,p_item uuid,p_quantum int,p_reason text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;i public.zp_menu_items;begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into i from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site for update;if i.id is null then raise exception 'DENIED';end if;
 if p_quantum is null or p_quantum not between 1 and 10000 or length(trim(coalesce(p_reason,''))) not between 5 and 500 or i.kind='formula' or i.available_qty<>0 or exists(select 1 from public.zp_direct_sale_rules where item_id=i.id) or not exists(select 1 from public.zp_recipe_components where item_id=i.id) or exists(select 1 from public.zp_production_batches where item_id=i.id) or exists(select 1 from public.zp_order_lines where item_id=i.id) then raise exception 'INVALID_WEIGHTED_RULE';end if;
 update public.zp_menu_items set sale_unit=p_quantum::text||' g' where id=i.id;
 insert into public.zp_weighted_preparation_rules(item_id,org_id,site_id,quantum_g,member_id,reason) values(i.id,m.org_id,p_site,p_quantum,m.id,trim(p_reason));return true;end $$;
alter function public.zp_produce(text,uuid,uuid,uuid,int) rename to zp_produce_input_units;
create function public.zp_produce(p_access text,p_site uuid,p_item uuid,p_request uuid,p_servings int) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 if exists(select 1 from public.zp_weighted_preparation_rules where item_id=p_item and org_id=m.org_id and site_id=p_site) then raise exception 'WEIGHED_PRODUCTION_REQUIRED';end if;
 return public.zp_produce_input_units(p_access,p_site,p_item,p_request,p_servings);end $$;
create function public.zp_weighted_produce(p_access text,p_site uuid,p_item uuid,p_ingredient uuid,p_request uuid,p_input int,p_raw bigint,p_cooked bigint,p_sellable bigint,p_note text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;r public.zp_weighted_preparation_rules;x public.zp_weighted_preparations;result jsonb;b uuid;y uuid;out_units int;why text:=trim(coalesce(p_note,''));begin
 m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_weighted_preparations where member_id=m.id and request_id=p_request;
 if x.batch_id is not null then
  if (x.site_id,x.item_id,x.ingredient_id,x.input_units,x.raw_g,x.cooked_g,x.sellable_g,x.note) is distinct from (p_site,p_item,p_ingredient,p_input,p_raw,p_cooked,p_sellable,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
  return jsonb_build_object('id',x.batch_id,'yield_id',x.yield_id,'servings',x.output_units,'cost_xaf',(select cost_xaf from public.zp_production_batches where id=x.batch_id));end if;
 select * into r from public.zp_weighted_preparation_rules where item_id=p_item and org_id=m.org_id and site_id=p_site;if r.item_id is null then raise exception 'DENIED';end if;
 if p_request is null or p_input is null or p_input not between 1 and 10000 or p_raw is null or p_cooked is null or p_sellable is null or p_raw not between 1 and 1000000000 or p_cooked not between 1 and p_raw or p_sellable not between 1 and p_cooked or p_sellable%r.quantum_g<>0 or p_sellable/r.quantum_g not between 1 and 10000 or length(why)>500 then raise exception 'INVALID_WEIGHTED_YIELD';end if;
 if exists(select 1 from public.zp_production_batches where member_id=m.id and request_id=p_request) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 out_units:=(p_sellable/r.quantum_g)::int;
 result:=public.zp_produce_input_units(p_access,p_site,p_item,p_request,p_input);b:=(result->>'id')::uuid;
 y:=public.zp_braise_measure(p_access,p_site,b,p_ingredient,p_request,p_raw,p_cooked,p_sellable,why);
 update public.zp_production_batches set servings=out_units,remaining_servings=out_units where id=b;
 update public.zp_menu_items set available_qty=available_qty-p_input+out_units where id=p_item;
 insert into public.zp_weighted_preparations values(b,m.org_id,p_site,p_item,m.id,p_request,p_input,out_units,r.quantum_g,y,p_ingredient,p_raw,p_cooked,p_sellable,why);
 return jsonb_build_object('id',b,'yield_id',y,'servings',out_units,'cost_xaf',result->'cost_xaf');end $$;
create function public.zp_weighted_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('can_configure',m.role_code='promoteur','rules',coalesce((select jsonb_agg(jsonb_build_object('item_id',r.item_id,'name',i.name,'quantum_g',r.quantum_g,'price_xaf',i.price_xaf,'ingredients',(select jsonb_agg(jsonb_build_object('id',g.id,'name',g.name,'unit',g.unit,'qty_milli',c.qty_milli)) from public.zp_recipe_components c join public.zp_ingredients g on g.id=c.ingredient_id where c.item_id=r.item_id)) order by i.name) from public.zp_weighted_preparation_rules r join public.zp_menu_items i on i.id=r.item_id where r.org_id=m.org_id and r.site_id=p_site),'[]'::jsonb),
 'batches',coalesce((select jsonb_agg(to_jsonb(q) order by q.batch_id) from (select x.batch_id,x.item_id,i.name,x.input_units,x.output_units,x.quantum_g,x.raw_g,x.cooked_g,x.sellable_g,b.remaining_servings*x.quantum_g remaining_g,b.cost_xaf,b.remaining_cost_xaf,(select coalesce(sum(a.qty),0)*x.quantum_g from public.zp_sale_cost_allocations a where a.batch_id=b.id) sold_g from public.zp_weighted_preparations x join public.zp_production_batches b on b.id=x.batch_id join public.zp_menu_items i on i.id=x.item_id where x.org_id=m.org_id and x.site_id=p_site)q),'[]'::jsonb));end $$;
-- Preserve the exact configured sales unit (but allow price changes).
create function public.zp_weighted_unit_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $$
begin
 if new.sale_unit is distinct from old.sale_unit and (exists(select 1 from public.zp_weighted_preparation_rules where item_id=old.id) or exists(select 1 from public.zp_direct_sale_rules where item_id=old.id)) then raise exception 'SALE_UNIT_IMMUTABLE';end if;
 return new;end $$;
create trigger zp_weighted_unit_guard before update of sale_unit on public.zp_menu_items for each row execute function public.zp_weighted_unit_guard();
do $$ declare t text;f record;begin
 foreach t in array array['zp_weighted_preparation_rules','zp_weighted_preparations'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_weighted_rule_set','zp_produce','zp_produce_input_units','zp_weighted_produce','zp_weighted_snapshot','zp_weighted_unit_guard') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-treasury-reconciliation.sql
-- Reconcile recorded supplier/deposit settlements without creating a second financial event.

create table public.zp_treasury_reconciliation(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,request_id uuid not null,
 source_kind text not null check(source_kind in ('supplier_payment','container_finance')),source_id uuid not null,
 cash_id uuid,direction text not null check(direction in ('in','out')),method text not null check(method in ('cash','bank','mtn_momo','orange_money','card')),
 amount_xaf bigint not null check(amount_xaf>0),proof text not null check(length(proof) between 5 and 500),created_at timestamptz not null default now(),
 unique(site_id,source_kind,source_id),unique(member_id,request_id),check((method='cash')=(cash_id is not null)),
 foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(cash_id,org_id,site_id) references public.zp_cash_sessions(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create view public.zp_treasury_source with (security_invoker=true) as
 select org_id,site_id,'supplier_payment'::text as kind,id as source_id,'out'::text as direction,method,amount_xaf,reference,created_at from public.zp_supplier_payments
 union all select org_id,site_id,'container_finance',id,direction,method,amount_xaf,reference,created_at from public.zp_container_finance;
revoke all on public.zp_treasury_source from public,anon,authenticated;
grant select on public.zp_treasury_source to service_role;
create or replace function public.zp_cash_expected(p_cash uuid) returns bigint language sql stable security invoker set search_path=pg_catalog,public as $$
 select c.opening_xaf+coalesce((select sum(amount_xaf) from public.zp_cash_receipts where cash_id=c.id and method='cash'),0)+coalesce((select sum(t.amount_xaf) from public.zp_cash_tenders t join public.zp_cash_receipts r on r.id=t.receipt_id where r.cash_id=c.id and t.method='cash'),0)+coalesce((select sum(p.amount_xaf) from public.zp_credit_payments p where p.cash_id=c.id and p.method='cash'),0)-coalesce((select sum(amount_xaf) from public.zp_cash_outflows where cash_id=c.id and method='cash'),0)+coalesce((select sum(case when direction='in' then amount_xaf else -amount_xaf end) from public.zp_treasury_reconciliation where cash_id=c.id),0) from public.zp_cash_sessions c where c.id=p_cash;
$$;
create function public.zp_treasury_reconcile(p_access text,p_site uuid,p_request uuid,p_kind text,p_source uuid,p_cash uuid,p_proof text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;s public.zp_treasury_source;x public.zp_treasury_reconciliation;c public.zp_cash_sessions;i uuid;why text:=trim(coalesce(p_proof,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_treasury_reconciliation where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.source_kind,x.source_id,x.cash_id,x.proof) is distinct from (p_site,p_kind,p_source,p_cash,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 select * into s from public.zp_treasury_source where org_id=m.org_id and site_id=p_site and kind=p_kind and source_id=p_source;if s.source_id is null then raise exception 'DENIED';end if;
 if p_request is null or length(why) not between 5 and 500 or (s.method='cash')<>(p_cash is not null) then raise exception 'INVALID_TREASURY_LINK';end if;
 if exists(select 1 from public.zp_treasury_reconciliation where site_id=p_site and source_kind=p_kind and source_id=p_source) then raise exception 'TREASURY_ALREADY_RECONCILED';end if;
 if p_cash is not null then
 select * into c from public.zp_cash_sessions where id=p_cash and org_id=m.org_id and site_id=p_site for update;if c.id is null then raise exception 'DENIED';end if;
 if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
 if s.direction='out' and s.amount_xaf>public.zp_cash_expected(c.id) then raise exception 'INSUFFICIENT_CASH_BALANCE';end if;
 end if;
 insert into public.zp_treasury_reconciliation(org_id,site_id,member_id,request_id,source_kind,source_id,cash_id,direction,method,amount_xaf,proof) values(m.org_id,p_site,m.id,p_request,p_kind,p_source,p_cash,s.direction,s.method,s.amount_xaf,why) returning id into i;return i;end $$;
create function public.zp_treasury_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 return jsonb_build_object('sessions',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'label',coalesce(d.label,'Caisse principale'),'expected_xaf',public.zp_cash_expected(c.id))) from public.zp_cash_sessions c left join public.zp_cash_desks d on d.id=c.desk_id where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null),'[]'::jsonb),
 'pending',coalesce((select jsonb_agg(to_jsonb(s) order by s.created_at) from (select kind,source_id,direction,method,amount_xaf,reference,created_at from public.zp_treasury_source s where s.org_id=m.org_id and s.site_id=p_site and not exists(select 1 from public.zp_treasury_reconciliation x where x.site_id=s.site_id and x.source_kind=s.kind and x.source_id=s.source_id) order by created_at limit 300)s),'[]'::jsonb),
 'links',coalesce((select jsonb_agg(to_jsonb(s) order by s.created_at desc) from (select x.id,x.source_kind,x.source_id,x.cash_id,x.direction,x.method,x.amount_xaf,x.proof,x.created_at,t.reference from public.zp_treasury_reconciliation x join public.zp_treasury_source t on t.kind=x.source_kind and t.source_id=x.source_id where x.org_id=m.org_id and x.site_id=p_site order by x.created_at desc limit 300)s),'[]'::jsonb));end $$;
alter table public.zp_treasury_reconciliation enable row level security;
revoke all on public.zp_treasury_reconciliation from public,anon,authenticated;
grant select,insert on public.zp_treasury_reconciliation to service_role;
do $$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_treasury_reconcile','zp_treasury_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-commercial-notes.sql
-- Commercial notes and physical returns are separate from accounting corrections and settlement execution.

create table public.zp_credit_notes(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,sale_id uuid not null,member_id uuid not null,request_id uuid not null,
 payment_id uuid references public.zp_credit_payments(id),cash_id uuid,method text,amount_xaf bigint not null check(amount_xaf between 1 and 2147483647),
 reference text,reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),
 unique(member_id,request_id),check((payment_id is null and cash_id is null and method is null and reference is null) or (payment_id is not null and cash_id is not null and method in ('cash','bank','mtn_momo','orange_money','card') and reference is not null and length(reference) between 4 and 160)),
 foreign key(sale_id,org_id,site_id) references public.zp_credit_sales(id,org_id,site_id),foreign key(cash_id,org_id,site_id) references public.zp_cash_sessions(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create unique index zp_credit_refund_reference on public.zp_credit_notes(org_id,method,reference) where payment_id is not null;
create table public.zp_sale_returns(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,receipt_id uuid not null,item_id uuid not null,member_id uuid not null,request_id uuid not null,
 qty int not null check(qty>0),disposition text not null check(disposition in ('destroyed','quarantine','restock')),lot_id uuid,restock_milli bigint not null default 0 check(restock_milli>=0),restock_cost bigint not null default 0 check(restock_cost>=0),
 reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),unique(member_id,request_id),
 check((disposition='restock' and lot_id is not null and restock_milli>0) or (disposition<>'restock' and lot_id is null and restock_milli=0 and restock_cost=0)),
 foreign key(receipt_id,org_id,site_id) references public.zp_cash_receipts(id,org_id,site_id),foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),
 foreign key(lot_id,org_id,site_id) references public.zp_ingredient_lots(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create or replace function public.zp_cash_expected(p_cash uuid) returns bigint language sql stable security invoker set search_path=pg_catalog,public as $$
 select c.opening_xaf+coalesce((select sum(amount_xaf) from public.zp_cash_receipts where cash_id=c.id and method='cash'),0)+coalesce((select sum(t.amount_xaf) from public.zp_cash_tenders t join public.zp_cash_receipts r on r.id=t.receipt_id where r.cash_id=c.id and t.method='cash'),0)+coalesce((select sum(p.amount_xaf) from public.zp_credit_payments p where p.cash_id=c.id and p.method='cash'),0)-coalesce((select sum(amount_xaf) from public.zp_cash_outflows where cash_id=c.id and method='cash'),0)+coalesce((select sum(case when direction='in' then amount_xaf else -amount_xaf end) from public.zp_treasury_reconciliation where cash_id=c.id),0)-coalesce((select sum(amount_xaf) from public.zp_credit_notes where cash_id=c.id and method='cash'),0) from public.zp_cash_sessions c where c.id=p_cash;
$$;
create function public.zp_credit_note_record(p_access text,p_site uuid,p_sale uuid,p_request uuid,p_payment uuid,p_cash uuid,p_amount bigint,p_reference text,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;s public.zp_credit_sales;x public.zp_credit_notes;pay public.zp_credit_payments;c public.zp_cash_sessions;i uuid;method_code text;ref text:=case when p_payment is null then null else trim(coalesce(p_reference,'')) end;why text:=trim(coalesce(p_reason,''));used bigint;begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_credit_notes where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.sale_id,x.payment_id,x.cash_id,x.amount_xaf,x.reference,x.reason) is distinct from (p_site,p_sale,p_payment,p_cash,p_amount,ref,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 select * into s from public.zp_credit_sales where id=p_sale and org_id=m.org_id and site_id=p_site for update;if s.id is null then raise exception 'DENIED';end if;
 if s.split_mode is not null and s.balance_xaf>0 then raise exception 'SPLIT_OPEN_REVIEW';end if;
 if p_request is null or p_amount is null or p_amount not between 1 and 2147483647 or length(why) not between 5 and 500 or s.credit_note_xaf+p_amount>s.amount_xaf then raise exception 'INVALID_CREDIT_NOTE';end if;
 if p_payment is null then
  if p_cash is not null or p_reference is not null or p_amount>s.balance_xaf then raise exception 'CREDIT_NOTE_EXCEEDS_BALANCE';end if;
 else
  select * into pay from public.zp_credit_payments where id=p_payment and sale_id=s.id and org_id=m.org_id and site_id=p_site;if pay.id is null then raise exception 'DENIED';end if;
  select * into c from public.zp_cash_sessions where id=p_cash and org_id=m.org_id and site_id=p_site for update;if c.id is null then raise exception 'DENIED';end if;if c.closed_at is not null then raise exception 'CASH_CLOSED';end if;
  method_code:=pay.method;
  select coalesce(sum(amount_xaf),0) into used from public.zp_credit_notes where payment_id=pay.id;
  if p_amount>pay.amount_xaf-used or length(ref) not between 4 and 160 then raise exception 'REFUND_EXCEEDS_ORIGINAL_METHOD';end if;
  if method_code='cash' and p_amount>public.zp_cash_expected(c.id) then raise exception 'INSUFFICIENT_CASH_BALANCE';end if;
  if method_code<>'cash' then insert into public.zp_settlement_references values(m.org_id,method_code,ref);end if;
 end if;
 insert into public.zp_credit_notes(org_id,site_id,sale_id,member_id,request_id,payment_id,cash_id,method,amount_xaf,reference,reason) values(m.org_id,p_site,s.id,m.id,p_request,p_payment,p_cash,method_code,p_amount,ref,why) returning id into i;
 update public.zp_credit_sales set credit_note_xaf=credit_note_xaf+p_amount,refunded_xaf=refunded_xaf+case when p_payment is null then 0 else p_amount end where id=s.id;
 return i;end $$;
create function public.zp_sale_return_record(p_access text,p_site uuid,p_receipt uuid,p_item uuid,p_request uuid,p_qty int,p_disposition text,p_lot uuid,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;r public.zp_cash_receipts;x public.zp_sale_returns;line public.zp_order_lines;alloc public.zp_direct_sale_allocations;lot public.zp_ingredient_lots;rule public.zp_direct_sale_rules;used_qty bigint;used_milli bigint;used_cost bigint;q bigint:=0;cost bigint:=0;i uuid;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_sale_returns where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.receipt_id,x.item_id,x.qty,x.disposition,x.lot_id,x.reason) is distinct from (p_site,p_receipt,p_item,p_qty,p_disposition,p_lot,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 select * into r from public.zp_cash_receipts where id=p_receipt and org_id=m.org_id and site_id=p_site;if r.id is null then raise exception 'DENIED';end if;
 select * into line from public.zp_order_lines where order_id=r.order_id and item_id=p_item;
 select coalesce(sum(qty),0) into used_qty from public.zp_sale_returns where receipt_id=r.id and item_id=p_item;
 if p_request is null or line.item_id is null or p_qty is null or p_qty not between 1 and line.qty-used_qty or p_disposition is null or p_disposition not in ('destroyed','quarantine','restock') or length(why) not between 5 and 500 then raise exception 'INVALID_SALE_RETURN';end if;
 if p_disposition='restock' then
  select * into rule from public.zp_direct_sale_rules where item_id=p_item and org_id=m.org_id and site_id=p_site;
  select * into alloc from public.zp_direct_sale_allocations where receipt_id=r.id and item_id=p_item and lot_id=p_lot;
  select * into lot from public.zp_ingredient_lots where id=p_lot and org_id=m.org_id and site_id=p_site for update;
  if rule.item_id is null or alloc.lot_id is null or lot.id is null or lot.ingredient_id<>rule.ingredient_id or lot.expires_on<(now() at time zone 'Africa/Douala')::date or lot.usable_until<=now() then raise exception 'RETURN_RESTOCK_REQUIRES_TRACE';end if;
  q:=p_qty::bigint*rule.qty_milli;
  select coalesce(sum(restock_milli),0),coalesce(sum(restock_cost),0) into used_milli,used_cost from public.zp_sale_returns where receipt_id=r.id and item_id=p_item and lot_id=p_lot and disposition='restock';
  if q>alloc.qty_milli-used_milli then raise exception 'RETURN_RESTOCK_REQUIRES_TRACE';end if;
  cost:=floor(alloc.cost_xaf::numeric*(used_milli+q)/alloc.qty_milli)::bigint-used_cost;
  update public.zp_ingredient_lots set remaining_milli=remaining_milli+q,remaining_cost=remaining_cost+cost where id=lot.id;
  update public.zp_menu_items set available_qty=available_qty+p_qty where id=p_item;
 elsif p_lot is not null then raise exception 'INVALID_SALE_RETURN';end if;
 insert into public.zp_sale_returns(org_id,site_id,receipt_id,item_id,member_id,request_id,qty,disposition,lot_id,restock_milli,restock_cost,reason) values(m.org_id,p_site,r.id,p_item,m.id,p_request,p_qty,p_disposition,p_lot,q,cost,why) returning id into i;return i;end $$;
create view public.zp_commercial_note_view with (security_invoker=true) as
 select o.org_id,o.site_id,o.id,r.order_id,r.id receipt_id,'refund'::text as kind,o.amount_xaf,o.method,o.reference,o.reason,o.created_at from public.zp_cash_outflows o join public.zp_cash_receipts r on r.id=o.source_id where o.kind='refund'
 union all select n.org_id,n.site_id,n.id,s.order_id,s.receipt_id,case when n.payment_id is null then 'credit_note' else 'credit_refund' end,n.amount_xaf,n.method,n.reference,n.reason,n.created_at from public.zp_credit_notes n join public.zp_credit_sales s on s.id=n.sale_id;
revoke all on public.zp_commercial_note_view from public,anon,authenticated;grant select on public.zp_commercial_note_view to service_role;
create function public.zp_commercial_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 return jsonb_build_object('organization',(select name from public.zp_organizations where id=m.org_id),'site',(select name from public.zp_sites where id=p_site),
 'notes',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select n.id,n.order_id,n.receipt_id,n.kind,n.amount_xaf,n.method,n.reference,n.reason,n.created_at,o.service_number from public.zp_commercial_note_view n join public.zp_orders o on o.id=n.order_id where n.org_id=m.org_id and n.site_id=p_site order by n.created_at desc limit 300)q),'[]'::jsonb),
 'receipts',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select r.id,r.order_id,r.amount_xaf,r.method,r.created_at,o.service_number,(select coalesce(jsonb_agg(jsonb_build_object('item_id',l.item_id,'name',i.name,'qty',l.qty,'returned',coalesce((select sum(x.qty) from public.zp_sale_returns x where x.receipt_id=r.id and x.item_id=l.item_id),0),'lots',coalesce((select jsonb_agg(jsonb_build_object('id',a.lot_id,'label',g.lot_label,'qty_milli',a.qty_milli)) from public.zp_direct_sale_allocations a join public.zp_ingredient_lots g on g.id=a.lot_id where a.receipt_id=r.id and a.item_id=l.item_id),'[]'::jsonb))) ,'[]'::jsonb) from public.zp_order_lines l join public.zp_menu_items i on i.id=l.item_id where l.order_id=r.order_id) lines from public.zp_cash_receipts r join public.zp_orders o on o.id=r.order_id where r.org_id=m.org_id and r.site_id=p_site order by r.created_at desc limit 300)q),'[]'::jsonb),
 'returns',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select x.id,x.receipt_id,x.item_id,i.name,x.qty,x.disposition,x.lot_id,x.restock_cost,x.reason,x.created_at from public.zp_sale_returns x join public.zp_menu_items i on i.id=x.item_id where x.org_id=m.org_id and x.site_id=p_site order by x.created_at desc limit 300)q),'[]'::jsonb),
 'credit_sales',coalesce((select jsonb_agg(jsonb_build_object('id',s.id,'order_id',s.order_id,'split_mode',s.split_mode,'amount_xaf',s.amount_xaf,'balance_xaf',s.balance_xaf,'credit_note_xaf',s.credit_note_xaf,'paid_xaf',s.paid_xaf,'refunded_xaf',s.refunded_xaf,'payments',(select coalesce(jsonb_agg(jsonb_build_object('id',p.id,'method',p.method,'amount_xaf',p.amount_xaf,'refundable_xaf',p.amount_xaf-coalesce((select sum(n.amount_xaf) from public.zp_credit_notes n where n.payment_id=p.id),0))),'[]'::jsonb) from public.zp_credit_payments p where p.sale_id=s.id)) ) from public.zp_credit_sales s where s.org_id=m.org_id and s.site_id=p_site and (s.split_mode is null or s.balance_xaf=0)),'[]'::jsonb),
 'sessions',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'label',coalesce(d.label,'Caisse principale'),'expected_xaf',public.zp_cash_expected(c.id))) from public.zp_cash_sessions c left join public.zp_cash_desks d on d.id=c.desk_id where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null),'[]'::jsonb));end $$;
create or replace view public.zp_ledger_sources with (security_invoker=true) as
 select org_id,site_id,(case when method='credit' then 'credit_sale' else 'sale' end)::text as kind,id as source_id,(created_at at time zone 'Africa/Douala')::date as entry_date,amount_xaf,'Sale receipt'::text as label from public.zp_cash_receipts
 union all select r.org_id,r.site_id,'sale_cost',r.id,(r.created_at at time zone 'Africa/Douala')::date,sum(c.cost_xaf)::bigint,'Cost of sale' from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id group by r.id,r.org_id,r.site_id,r.created_at having count(*)=count(c.cost_xaf) and sum(c.cost_xaf)>0
 union all select org_id,site_id,'purchase_receipt',id,(created_at at time zone 'Africa/Douala')::date,cost_xaf,'Purchase receipt' from public.zp_purchase_receipts where cost_xaf>0
 union all select org_id,site_id,'supplier_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Supplier payment' from public.zp_supplier_payments
 union all select org_id,site_id,'expense',id,expense_date,amount_xaf,label from public.zp_expenses
 union all select org_id,site_id,'inventory_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_inventory_counts where loss_cost>0
 union all select org_id,site_id,'deposit_'||direction,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Packaging deposit/refund' from public.zp_container_finance
 union all select org_id,site_id,'credit_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Customer credit payment' from public.zp_credit_payments
 union all select org_id,site_id,'braise_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,'Prepared stock loss' from public.zp_braise_losses where loss_cost>0
 union all select org_id,destination_site,'transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Material transfer loss' from public.zp_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,destination_site,'prepared_transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Preparation transfer loss' from public.zp_prepared_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,site_id,kind,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,reason from public.zp_cash_outflows where kind in ('refund','withdrawal')
 union all select org_id,site_id,'prepared_expiry_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_expired_preparation_losses where loss_cost>0
 union all select org_id,site_id,'inventory_gain',id,(decided_at at time zone 'Africa/Douala')::date,approved_value,reason from public.zp_inventory_gains where state='approved' and approved_value>0
 union all select org_id,site_id,case when payment_id is null then 'credit_note' else 'credit_refund' end,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,reason from public.zp_credit_notes
 union all select org_id,site_id,'stock_return',id,(created_at at time zone 'Africa/Douala')::date,restock_cost,reason from public.zp_sale_returns where restock_cost>0;
create or replace function public.zp_erp_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;ingredients jsonb;lots jsonb;batches jsonb;expenses jsonb;recipes jsonb;begin m:=public.zp_erp_actor(p_access,p_site);
 select coalesce(jsonb_agg(jsonb_build_object('id',i.id,'name',i.name,'sku',i.sku,'unit',i.unit,'reorder_milli',i.reorder_milli,'supplier_whatsapp',i.supplier_whatsapp,'available_milli',coalesce((select sum(l.remaining_milli) from public.zp_ingredient_lots l where l.ingredient_id=i.id and (l.expires_on is null or l.expires_on>=(now() at time zone 'Africa/Douala')::date) and (l.usable_until is null or l.usable_until>now())),0)) order by i.name),'[]'::jsonb) into ingredients from public.zp_ingredients i where i.org_id=m.org_id and i.site_id=p_site;
 select coalesce(jsonb_agg(to_jsonb(l) order by l.received_at desc),'[]'::jsonb) into lots from (select id,ingredient_id,lot_label,supplier,remaining_milli,remaining_cost,expires_on,usable_until,received_at from public.zp_ingredient_lots where org_id=m.org_id and site_id=p_site order by received_at desc limit 200) l;
 select coalesce(jsonb_agg(to_jsonb(b) order by b.created_at desc),'[]'::jsonb) into batches from (select id,item_id,servings,cost_xaf,recipe_version_id,created_at from public.zp_production_batches where org_id=m.org_id and site_id=p_site order by created_at desc limit 100) b;
 select coalesce(jsonb_agg(to_jsonb(e) order by e.created_at desc),'[]'::jsonb) into expenses from (select id,category,label,amount_xaf,method,reference,expense_date,created_at from public.zp_expenses where org_id=m.org_id and site_id=p_site order by created_at desc limit 100) e;
 select coalesce(jsonb_agg(to_jsonb(c)),'[]'::jsonb) into recipes from (select item_id,ingredient_id,qty_milli from public.zp_recipe_components where org_id=m.org_id and site_id=p_site) c;
 return jsonb_build_object('ingredients',ingredients,'lots',lots,'batches',batches,'expenses',expenses,'recipes',recipes,'conversions',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'ingredient_id',c.ingredient_id,'label',c.label,'base_milli_per_unit',c.base_milli_per_unit) order by c.label) from public.zp_unit_conversions c where c.org_id=m.org_id and c.site_id=p_site),'[]'::jsonb),'recipe_versions',coalesce((select jsonb_agg(jsonb_build_object('id',v.id,'item_id',v.item_id,'version',v.version,'components',v.components,'reason',v.reason,'created_at',v.created_at) order by v.version desc) from public.zp_recipe_versions v where v.org_id=m.org_id and v.site_id=p_site),'[]'::jsonb),'recorded_expenses_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_expenses where org_id=m.org_id and site_id=p_site),'recorded_receipts_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and method<>'credit')+(select coalesce(sum(amount_xaf),0) from public.zp_credit_payments where org_id=m.org_id and site_id=p_site),'credit_notes_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_credit_notes where org_id=m.org_id and site_id=p_site and payment_id is null),'refunds_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_outflows where org_id=m.org_id and site_id=p_site and kind='refund')+(select coalesce(sum(amount_xaf),0) from public.zp_credit_notes where org_id=m.org_id and site_id=p_site and payment_id is not null),'recorded_sales_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site),'recorded_cost_xaf',case when exists(select 1 from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site)
 and not exists(select 1 from public.zp_cash_receipts r join public.zp_order_lines l on l.order_id=r.order_id left join public.zp_sale_costs c on c.receipt_id=r.id and c.item_id=l.item_id where r.org_id=m.org_id and r.site_id=p_site and c.cost_xaf is null)
 then (select sum(cost_xaf) from public.zp_sale_costs where org_id=m.org_id and site_id=p_site) else null end,'accounting_status','mapping_required');end $$;
create or replace function public.zp_pilotage(p_access text,p_site uuid,p_start date,p_end date) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;today date:=(now() at time zone 'Africa/Douala')::date;lo timestamptz;hi timestamptz;revenue bigint;cost bigint;unknown_count bigint;receipt_count bigint;history jsonb;first_day date;expense bigint;low_count bigint;late_count bigint;feedback_count bigint;feedback_avg numeric;variance bigint;post_metrics jsonb;begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_start is null or p_end is null or p_start>p_end or p_end>today or p_end-p_start>365 then raise exception 'INVALID_PERIOD';end if;
 lo:=p_start::timestamp at time zone 'Africa/Douala';hi:=(p_end+1)::timestamp at time zone 'Africa/Douala';
 select coalesce(sum(r.amount_xaf),0),count(*) into revenue,receipt_count from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;
 select count(*) into unknown_count from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi and exists(select 1 from public.zp_order_lines l left join public.zp_sale_costs c on c.receipt_id=r.id and c.item_id=l.item_id where l.order_id=r.order_id and c.cost_xaf is null);
 if receipt_count>0 and unknown_count=0 then select coalesce(sum(c.cost_xaf),0) into cost from public.zp_sale_costs c join public.zp_cash_receipts r on r.id=c.receipt_id where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;end if;
 select coalesce(sum(amount_xaf),0) into expense from public.zp_expenses where org_id=m.org_id and site_id=p_site and expense_date between p_start and p_end;
 select count(*) into low_count from public.zp_ingredients i where i.org_id=m.org_id and i.site_id=p_site and i.reorder_milli>=coalesce((select sum(l.remaining_milli) from public.zp_ingredient_lots l where l.ingredient_id=i.id and (l.expires_on is null or l.expires_on>=today) and (l.usable_until is null or l.usable_until>now())),0);
 select count(*) into late_count from public.zp_orders o where o.org_id=m.org_id and o.site_id=p_site and o.status not in ('served','cancelled') and o.guest_served_at is null and o.promised_at<now();
 select count(*),round(avg(rating),2) into feedback_count,feedback_avg from public.zp_feedback where org_id=m.org_id and site_id=p_site and created_at>=lo and created_at<hi;
 select coalesce(sum(abs(counted_xaf-expected_xaf)),0) into variance from public.zp_cash_sessions where org_id=m.org_id and site_id=p_site and closed_at>=lo and closed_at<hi;
 select min((created_at at time zone 'Africa/Douala')::date) into first_day from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site;
 select coalesce(jsonb_agg(jsonb_build_object('day',x.receipt_day,'recorded_xaf',x.amount) order by x.receipt_day),'[]'::jsonb) into history from (select (created_at at time zone 'Africa/Douala')::date as receipt_day,sum(amount_xaf) as amount from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and created_at>=((today-28)::timestamp at time zone 'Africa/Douala') and created_at<(today::timestamp at time zone 'Africa/Douala') group by 1)x;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.post),'[]'::jsonb) into post_metrics from (select l.post,sum(l.qty) portions,sum(l.line_total_xaf) recorded_xaf from public.zp_cash_receipts r join public.zp_order_lines l on l.order_id=r.order_id where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi group by l.post)x;
 return jsonb_build_object('start',p_start,'end',p_end,'as_of',now(),'today',today,'first_recorded_sale_day',first_day,'credit_notes_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_credit_notes where org_id=m.org_id and site_id=p_site and payment_id is null and created_at>=lo and created_at<hi),'refunds_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_outflows where org_id=m.org_id and site_id=p_site and kind='refund' and created_at>=lo and created_at<hi)+(select coalesce(sum(amount_xaf),0) from public.zp_credit_notes where org_id=m.org_id and site_id=p_site and payment_id is not null and created_at>=lo and created_at<hi),'recorded_xaf',revenue,'collected_xaf',(select coalesce(sum(amount_xaf),0) from public.zp_cash_receipts where org_id=m.org_id and site_id=p_site and method<>'credit' and created_at>=lo and created_at<hi)+(select coalesce(sum(amount_xaf),0) from public.zp_credit_payments where org_id=m.org_id and site_id=p_site and created_at>=lo and created_at<hi),'receipts',receipt_count,'uncosted_receipts',unknown_count,'known_cost_xaf',cost,'gross_margin_xaf',case when cost is not null then revenue-cost else null end,'expenses_xaf',expense,'current_low_stock',low_count,'current_late_orders',late_count,'feedback_count',feedback_count,'feedback_average',feedback_avg,'feedback_reasons',coalesce((select jsonb_agg(jsonb_build_object('reason',v.reason,'count',v.n) order by v.n desc,v.reason) from (select f.reason,count(*) n from public.zp_feedback f where f.org_id=m.org_id and f.site_id=p_site and f.created_at>=lo and f.created_at<hi and f.reason is not null group by f.reason)v),'[]'::jsonb),'absolute_cash_variance_xaf',variance,'history_28',history,'posts',post_metrics,'post_feedback',coalesce((select jsonb_agg(to_jsonb(v) order by v.post) from (select f.post,coalesce((select label from public.zp_substations z where z.org_id=f.org_id and z.site_id=f.site_id and 'sub:'||z.id::text=f.post),f.post) as post_label,count(*) as review_count,round(avg(f.rating),2) as average_rating,count(*) filter(where f.rating>=4) as positive_count,round(100.0*count(*) filter(where f.rating>=4)/count(*),2) as satisfaction_pct,count(*)>=10 as sufficient_sample from public.zp_feedback_posts f where f.org_id=m.org_id and f.site_id=p_site and f.created_at>=lo and f.created_at<hi group by f.post,f.org_id,f.site_id)v),'[]'::jsonb),'service_team',coalesce((select jsonb_agg(to_jsonb(v) order by v.member_id) from (select e.member_id,mem.login_id,count(distinct e.order_id) completed_orders,count(*) handed_lines from public.zp_order_events e join public.zp_orders o on o.id=e.order_id and o.org_id=e.org_id and o.site_id=e.site_id join public.zp_members mem on mem.id=e.member_id and mem.org_id=e.org_id where e.org_id=m.org_id and e.site_id=p_site and e.event_type='line_state' and e.payload->>'state'='served' and e.at>=lo and e.at<hi and o.status='served' group by e.member_id,mem.login_id)v),'[]'::jsonb));
end $$;
do $$ declare t text;f record;begin
 foreach t in array array['zp_credit_notes','zp_sale_returns'] loop execute format('alter table public.%I enable row level security',t);execute format('revoke all on public.%I from public,anon,authenticated',t);execute format('grant select,insert on public.%I to service_role',t);end loop;
 for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_credit_note_record','zp_sale_return_record','zp_commercial_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-intermediates.sql
-- Value-preserving intermediate preparation conversion; no sale, no second raw consumption.

create table public.zp_intermediate_conversions(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,batch_id uuid not null,lot_id uuid not null unique,ingredient_id uuid not null,member_id uuid not null,request_id uuid not null,
 servings int not null check(servings>0),qty_milli bigint not null check(qty_milli>0),cost_xaf bigint not null check(cost_xaf>=0),expires_on date not null,reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),unique(member_id,request_id),
 foreign key(batch_id,org_id,site_id) references public.zp_production_batches(id,org_id,site_id),foreign key(lot_id,org_id,site_id) references public.zp_ingredient_lots(id,org_id,site_id),foreign key(ingredient_id,org_id,site_id) references public.zp_ingredients(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_intermediate_convert(p_access text,p_site uuid,p_batch uuid,p_ingredient uuid,p_request uuid,p_servings int,p_qty bigint,p_expiry date,p_reason text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;b public.zp_production_batches;i public.zp_menu_items;x public.zp_intermediate_conversions;lot uuid;cost bigint;out_id uuid;deadline timestamptz;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into x from public.zp_intermediate_conversions where member_id=m.id and request_id=p_request;
 if x.id is not null then
  if (x.site_id,x.batch_id,x.ingredient_id,x.servings,x.qty_milli,x.expires_on,x.reason) is distinct from (p_site,p_batch,p_ingredient,p_servings,p_qty,p_expiry,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
  return jsonb_build_object('id',x.id,'lot_id',x.lot_id,'cost_xaf',x.cost_xaf);
 end if;
 select * into b from public.zp_production_batches where id=p_batch and org_id=m.org_id and site_id=p_site for update;
 if b.id is null or not exists(select 1 from public.zp_ingredients where id=p_ingredient and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 select * into i from public.zp_menu_items where id=b.item_id for update;
 deadline:=least(b.expires_at,(p_expiry+1)::timestamp at time zone 'Africa/Douala');
 if p_request is null or p_servings is null or p_servings not between 1 and b.remaining_servings or p_qty is null or p_qty not between 1 and 1000000000 or p_expiry is null or deadline<=now() or length(why) not between 5 and 500 or i.available_qty<p_servings or i.sale_limit is not null or exists(select 1 from public.zp_order_lines l join public.zp_orders o on o.id=l.order_id where l.item_id=i.id and o.status<>'cancelled' and not exists(select 1 from public.zp_cash_receipts rr where rr.order_id=o.id)) then raise exception 'INTERMEDIATE_REQUIRES_AVAILABLE_BATCH';end if;
 cost:=case when p_servings=b.remaining_servings then b.remaining_cost_xaf else floor(b.remaining_cost_xaf::numeric*p_servings/b.remaining_servings)::bigint end;
 if cost>2147483647 or exists(select 1 from public.zp_ingredient_lots where member_id=m.id and request_id=p_request) then raise exception 'INVALID_INTERMEDIATE_VALUE';end if;
 insert into public.zp_ingredient_lots(org_id,site_id,ingredient_id,member_id,request_id,lot_label,supplier,received_milli,remaining_milli,received_cost,remaining_cost,expires_on,usable_until) values(m.org_id,p_site,p_ingredient,m.id,p_request,'PREP-'||p_request::text,'Production interne',p_qty,p_qty,cost,cost,p_expiry,deadline) returning id into lot;
 update public.zp_production_batches set remaining_servings=remaining_servings-p_servings,remaining_cost_xaf=remaining_cost_xaf-cost where id=b.id;
 update public.zp_menu_items set available_qty=available_qty-p_servings where id=i.id;
 insert into public.zp_intermediate_conversions(org_id,site_id,batch_id,lot_id,ingredient_id,member_id,request_id,servings,qty_milli,cost_xaf,expires_on,reason) values(m.org_id,p_site,b.id,lot,p_ingredient,m.id,p_request,p_servings,p_qty,cost,p_expiry,why) returning id into out_id;
 return jsonb_build_object('id',out_id,'lot_id',lot,'cost_xaf',cost);end $$;
create function public.zp_intermediate_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);return jsonb_build_object('batches',coalesce((select jsonb_agg(jsonb_build_object('id',b.id,'name',i.name,'remaining_servings',b.remaining_servings,'remaining_cost_xaf',b.remaining_cost_xaf,'expires_at',b.expires_at) order by b.created_at) from public.zp_production_batches b join public.zp_menu_items i on i.id=b.item_id where b.org_id=m.org_id and b.site_id=p_site and b.remaining_servings>0 and (b.expires_at is null or b.expires_at>now())),'[]'::jsonb),'conversions',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select x.id,x.batch_id,x.lot_id,g.name,x.servings,x.qty_milli,g.unit,x.cost_xaf,x.expires_on,l.usable_until,x.reason,x.created_at from public.zp_intermediate_conversions x join public.zp_ingredients g on g.id=x.ingredient_id join public.zp_ingredient_lots l on l.id=x.lot_id where x.org_id=m.org_id and x.site_id=p_site order by x.created_at desc limit 200)q),'[]'::jsonb));end $$;
alter table public.zp_intermediate_conversions enable row level security;
revoke all on public.zp_intermediate_conversions from public,anon,authenticated;grant select,insert on public.zp_intermediate_conversions to service_role;
do $$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_intermediate_convert','zp_intermediate_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Source docs/apps/zipple/n2-n5/bulk3-purchase-consolidation.sql
-- Reuse unit conversions, purchase transactions and existing per-site validated journal.

create table public.zp_purchase_conversion_log(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,request_id uuid not null,
 kind text not null check(kind in ('order','receipt')),source_id uuid not null,conversion_id uuid not null,
 input_milli bigint not null check(input_milli>0),base_milli bigint not null check(base_milli>0),created_at timestamptz not null default now(),
 unique(member_id,kind,request_id),unique(kind,source_id),foreign key(conversion_id,org_id,site_id) references public.zp_unit_conversions(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create function public.zp_purchase_conversion_quantity(p_org uuid,p_site uuid,p_ingredient uuid,p_conversion uuid,p_qty bigint) returns bigint language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare c public.zp_unit_conversions;product numeric;begin
 select * into c from public.zp_unit_conversions where id=p_conversion and org_id=p_org and site_id=p_site and ingredient_id=p_ingredient;
 if c.id is null then raise exception 'DENIED';end if;
 if p_qty is null or p_qty not between 1 and 1000000000 then raise exception 'INVALID_UNIT_CONVERSION';end if;
 product:=p_qty::numeric*c.base_milli_per_unit;
 if mod(product,1000)<>0 or product/1000 not between 1 and 1000000000 then raise exception 'CONVERSION_PRECISION_OR_RANGE';end if;
 return (product/1000)::bigint;end $$;
create function public.zp_purchase_create_converted(p_access text,p_site uuid,p_supplier uuid,p_ingredient uuid,p_conversion uuid,p_request uuid,p_ref text,p_qty bigint,p_total bigint) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;x public.zp_purchase_conversion_log;q bigint;i uuid;begin
 m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 q:=public.zp_purchase_conversion_quantity(m.org_id,p_site,p_ingredient,p_conversion,p_qty);
 select * into x from public.zp_purchase_conversion_log where member_id=m.id and request_id=p_request and kind='order';
 if x.id is not null then
 if (x.site_id,x.conversion_id,x.input_milli) is distinct from (p_site,p_conversion,p_qty) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 elsif exists(select 1 from public.zp_purchases where member_id=m.id and request_id=p_request) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 i:=public.zp_purchase_create(p_access,p_site,p_supplier,p_ingredient,p_request,p_ref,q,p_total);
 if x.id is null then insert into public.zp_purchase_conversion_log(org_id,site_id,member_id,request_id,kind,source_id,conversion_id,input_milli,base_milli) values(m.org_id,p_site,m.id,p_request,'order',i,p_conversion,p_qty,q);end if;
 return i;end $$;
create function public.zp_purchase_receive_converted(p_access text,p_site uuid,p_purchase uuid,p_conversion uuid,p_request uuid,p_qty bigint,p_label text,p_expiry date) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;p public.zp_purchases;x public.zp_purchase_conversion_log;q bigint;i uuid;begin
 m:=public.zp_erp_actor(p_access,p_site);perform 1 from public.zp_site_modes where site_id=p_site for update;
 select * into p from public.zp_purchases where id=p_purchase and org_id=m.org_id and site_id=p_site;if p.id is null then raise exception 'DENIED';end if;
 q:=public.zp_purchase_conversion_quantity(m.org_id,p_site,p.ingredient_id,p_conversion,p_qty);
 select * into x from public.zp_purchase_conversion_log where member_id=m.id and request_id=p_request and kind='receipt';
 if x.id is not null then
 if (x.site_id,x.conversion_id,x.input_milli) is distinct from (p_site,p_conversion,p_qty) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 elsif exists(select 1 from public.zp_purchase_receipts where member_id=m.id and request_id=p_request) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 i:=public.zp_purchase_receive(p_access,p_site,p_purchase,p_request,q,p_label,p_expiry);
 if x.id is null then insert into public.zp_purchase_conversion_log(org_id,site_id,member_id,request_id,kind,source_id,conversion_id,input_milli,base_milli) values(m.org_id,p_site,m.id,p_request,'receipt',i,p_conversion,p_qty,q);end if;
 return i;end $$;
create function public.zp_purchase_conversion_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);return jsonb_build_object('events',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select x.id,x.kind,x.source_id,x.input_milli,x.base_milli,c.label,c.ingredient_id,g.unit,x.created_at from public.zp_purchase_conversion_log x join public.zp_unit_conversions c on c.id=x.conversion_id join public.zp_ingredients g on g.id=c.ingredient_id where x.org_id=m.org_id and x.site_id=p_site order by x.created_at desc limit 300)q),'[]'::jsonb));end $$;
create function public.zp_ledger_group_statement(p_access text,p_site uuid,p_from date,p_to date) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;s record;v jsonb;rows jsonb:='[]';a numeric:=0;l numeric:=0;e numeric:=0;cum numeric:=0;rev numeric:=0;exp numeric:=0;pending bigint:=0;unknowns bigint:=0;unclassified bigint:=0;all_closed boolean:=true;total_sites int;n int:=0;internal_transfer numeric:=0;begin
 m:=public.zp_ledger_owner(p_access,p_site);
 if p_from is null or p_to is null or p_from>p_to or p_to>(now() at time zone 'Africa/Douala')::date then raise exception 'INVALID_STATEMENT_PERIOD';end if;
 select count(*) into total_sites from public.zp_sites where org_id=m.org_id and active;
 for s in select z.id,z.name from public.zp_sites z join public.zp_site_scopes sc on sc.site_id=z.id and sc.org_id=z.org_id and sc.member_id=m.id join public.zp_site_modes sm on sm.site_id=z.id and sm.org_id=z.org_id where z.org_id=m.org_id and z.active order by z.name,z.id loop
  v:=public.zp_ledger_statement(p_access,s.id,p_from,p_to);n:=n+1;
  a:=a+(v->>'assets_xaf')::numeric;l:=l+(v->>'liabilities_xaf')::numeric;e:=e+(v->>'equity_xaf')::numeric;cum:=cum+(v->>'cumulative_result_xaf')::numeric;rev:=rev+(v->>'revenue_xaf')::numeric;exp:=exp+(v->>'expenses_xaf')::numeric;
  pending:=pending+(v->>'pending_sources')::bigint;unknowns:=unknowns+(v->>'unknown_cost_receipts')::bigint;unclassified:=unclassified+(v->>'unclassified')::bigint;all_closed:=all_closed and coalesce((v->>'closed_through')::date>=p_to,false);
  rows:=rows||jsonb_build_array(v||jsonb_build_object('site_id',s.id,'site_name',s.name));
 end loop;
 select coalesce(sum(cost),0) into internal_transfer from (select t.transferred_cost cost from public.zp_transfers t where t.org_id=m.org_id and t.state='received' and (t.received_at at time zone 'Africa/Douala')::date between p_from and p_to and exists(select 1 from public.zp_site_scopes x where x.member_id=m.id and x.site_id=t.source_site) and exists(select 1 from public.zp_site_scopes x where x.member_id=m.id and x.site_id=t.destination_site) union all select t.transferred_cost from public.zp_prepared_transfers t where t.org_id=m.org_id and t.state='received' and (t.received_at at time zone 'Africa/Douala')::date between p_from and p_to and exists(select 1 from public.zp_site_scopes x where x.member_id=m.id and x.site_id=t.source_site) and exists(select 1 from public.zp_site_scopes x where x.member_id=m.id and x.site_id=t.destination_site))q;
 return jsonb_build_object('from',p_from,'to',p_to,'sites',rows,'sites_included',n,'sites_total',total_sites,'complete_scope',n=total_sites,'assets_xaf',a::text,'liabilities_xaf',l::text,'equity_xaf',e::text,'cumulative_result_xaf',cum::text,'revenue_xaf',rev::text,'expenses_xaf',exp::text,'result_xaf',(rev-exp)::text,'balance_gap_xaf',(a-l-e-cum)::text,'unclassified',unclassified,'pending_sources',pending,'unknown_cost_receipts',unknowns,'all_closed',all_closed,'internal_transfer_cost_xaf',internal_transfer::text);
end $$;
alter table public.zp_purchase_conversion_log enable row level security;
revoke all on public.zp_purchase_conversion_log from public,anon,authenticated;grant select,insert on public.zp_purchase_conversion_log to service_role;
do $$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_purchase_conversion_quantity','zp_purchase_create_converted','zp_purchase_receive_converted','zp_purchase_conversion_snapshot','zp_ledger_group_statement') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $$;

-- Bulk 5: adaptation of NS v21 mandatory GPS, opaque ZIPPLE session and own-account-only.
create table public.zp_attendance_events(
 id uuid primary key,org_id uuid not null,site_id uuid not null,member_id uuid not null,
 event_type text not null check(event_type in ('clock_in','clock_out','break_start','break_end')),
 latitude double precision not null check(latitude between -90 and 90),
 longitude double precision not null check(longitude between -180 and 180),
 accuracy_m double precision not null check(accuracy_m>0 and accuracy_m<=500),
 gps_at timestamptz not null,recorded_at timestamptz not null default clock_timestamp(),
 foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id));
create index zp_attendance_member_time on public.zp_attendance_events(member_id,recorded_at desc);
create index zp_attendance_site_time on public.zp_attendance_events(site_id,recorded_at desc);
alter table public.zp_attendance_events enable row level security;
revoke all on public.zp_attendance_events from public,anon,authenticated;
grant select,insert on public.zp_attendance_events to service_role;
create function public.zp_attendance_record(p_access text,p_site uuid,p_request uuid,p_event text,p_lat double precision,p_lon double precision,p_accuracy double precision,p_gps_at timestamptz) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $att$
declare m public.zp_members;old public.zp_attendance_events;last_event public.zp_attendance_events;v public.zp_attendance_events;begin
 m:=public.zp_business_actor(p_access,p_site);
 if not exists(select 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id) then raise exception 'DENIED';end if;
 perform 1 from public.zp_members where id=m.id for update;
 select * into old from public.zp_attendance_events where id=p_request;
 if old.id is not null then
  if (old.org_id,old.site_id,old.member_id,old.event_type,old.latitude,old.longitude,old.accuracy_m,old.gps_at) is distinct from (m.org_id,p_site,m.id,p_event,p_lat,p_lon,p_accuracy,p_gps_at) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
  return jsonb_build_object('id',old.id,'recorded_at',old.recorded_at,'event_type',old.event_type);
 end if;
 if p_request is null or p_event is null or p_event not in ('clock_in','clock_out','break_start','break_end') or p_lat is null or p_lon is null or p_accuracy is null or p_gps_at is null or not (p_lat between -90 and 90 and p_lon between -180 and 180 and p_accuracy>0 and p_accuracy<=500) then raise exception 'ATTENDANCE_GPS_REQUIRED';end if;
 if p_gps_at<clock_timestamp()-interval '120 seconds' or p_gps_at>clock_timestamp()+interval '15 seconds' then raise exception 'ATTENDANCE_GPS_STALE';end if;
 select * into last_event from public.zp_attendance_events where member_id=m.id and org_id=m.org_id order by recorded_at desc,id desc limit 1;
 if not (case when p_event='clock_in' then last_event.id is null or last_event.event_type='clock_out' when p_event='break_start' then last_event.event_type in ('clock_in','break_end') and last_event.site_id=p_site when p_event='break_end' then last_event.event_type='break_start' and last_event.site_id=p_site when p_event='clock_out' then last_event.event_type in ('clock_in','break_end') and last_event.site_id=p_site else false end is true) then raise exception 'ATTENDANCE_TRANSITION';end if;
 insert into public.zp_attendance_events(id,org_id,site_id,member_id,event_type,latitude,longitude,accuracy_m,gps_at) values(p_request,m.org_id,p_site,m.id,p_event,p_lat,p_lon,p_accuracy,p_gps_at) returning * into v;
 return jsonb_build_object('id',v.id,'recorded_at',v.recorded_at,'event_type',v.event_type);
end $att$;
create function public.zp_attendance_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $att$
declare m public.zp_members;last_event public.zp_attendance_events;begin
 m:=public.zp_business_actor(p_access,p_site);
 select * into last_event from public.zp_attendance_events where org_id=m.org_id and member_id=m.id order by recorded_at desc,id desc limit 1;
 return jsonb_build_object('on_shift',coalesce(last_event.event_type<>'clock_out',false),'on_this_site',coalesce(last_event.event_type<>'clock_out' and last_event.site_id=p_site,false),'on_break',coalesce(last_event.event_type='break_start' and last_event.site_id=p_site,false),'can_manage',m.role_code in ('promoteur','manager'),
 'mine',coalesce((select jsonb_agg(to_jsonb(x) order by x.recorded_at desc) from (select id,event_type,recorded_at,gps_at,latitude,longitude,accuracy_m from public.zp_attendance_events where org_id=m.org_id and site_id=p_site and member_id=m.id order by recorded_at desc limit 30)x),'[]'::jsonb),
 'team',case when m.role_code in ('promoteur','manager') then coalesce((select jsonb_agg(to_jsonb(x) order by x.recorded_at desc) from (select e.id,e.member_id,n.login_id,e.event_type,e.recorded_at,e.gps_at,e.latitude,e.longitude,e.accuracy_m from public.zp_attendance_events e join public.zp_members n on n.id=e.member_id and n.org_id=e.org_id where e.org_id=m.org_id and e.site_id=p_site order by e.recorded_at desc limit 100)x),'[]'::jsonb) else '[]'::jsonb end);
end $att$;
revoke all on function public.zp_attendance_record(text,uuid,uuid,text,double precision,double precision,double precision,timestamptz),public.zp_attendance_snapshot(text,uuid) from public,anon,authenticated;
grant execute on function public.zp_attendance_record(text,uuid,uuid,text,double precision,double precision,double precision,timestamptz),public.zp_attendance_snapshot(text,uuid) to service_role;

-- Source docs/apps/zipple/n2-n5/bulk3-controls.sql
-- ERP governance: port NAXA Services append-only decisions and NAXA atomic receipt.
-- Optional owner-configured thresholds; no invented commercial defaults.

create table public.zp_erp_control_policies(
 org_id uuid not null,site_id uuid not null,version integer not null check(version>0),
 purchase_threshold bigint check(purchase_threshold between 0 and 2147483647),
 expense_threshold bigint check(expense_threshold between 0 and 2147483647),
 quality_required boolean not null,separate_approver boolean not null,
 member_id uuid not null,reason text not null check(length(reason) between 5 and 500),
 created_at timestamptz not null default now(),primary key(site_id,version),
 foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_purchase_decisions(
 purchase_id uuid primary key,org_id uuid not null,site_id uuid not null,member_id uuid not null,
 decision text not null check(decision in ('approved','rejected')),reason text not null check(length(reason) between 5 and 500),
 created_at timestamptz not null default now(),
 foreign key(purchase_id,org_id,site_id) references public.zp_purchases(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_purchase_quality(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,purchase_id uuid not null,member_id uuid not null,request_id uuid not null,
 qty_milli bigint not null check(qty_milli between 1 and 1000000000),lot_label text not null check(length(lot_label) between 1 and 100),expires_on date,conversion_id uuid,input_milli bigint not null,
 decision text not null check(decision in ('accepted','rejected')),reason text not null check(length(reason) between 5 and 500),
 created_at timestamptz not null default now(),unique(member_id,request_id),
 foreign key(purchase_id,org_id,site_id) references public.zp_purchases(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_expense_requests(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,request_id uuid not null,
 category text not null check(category in ('rent','utilities','transport','staff','maintenance','other')),label text not null check(length(label) between 1 and 160),
 amount_xaf bigint not null check(amount_xaf between 1 and 2147483647),method text not null check(method in ('cash','mtn_momo','orange_money','bank','card')),
 reference text not null check(length(reference) between 4 and 160),expense_date date not null,created_at timestamptz not null default now(),
 unique(member_id,request_id),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_expense_decisions(
 expense_request_id uuid primary key references public.zp_expense_requests(id),org_id uuid not null,site_id uuid not null,member_id uuid not null,
 decision text not null check(decision in ('approved','rejected')),reason text not null check(length(reason) between 5 and 500),
 created_at timestamptz not null default now(),foreign key(site_id,org_id) references public.zp_site_modes(site_id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
do $grants$ declare n text;begin
 foreach n in array array['zp_erp_control_policies','zp_purchase_decisions','zp_purchase_quality','zp_expense_requests','zp_expense_decisions'] loop
 execute format('alter table public.%I enable row level security',n);
 execute format('revoke all on public.%I from public,anon,authenticated',n);
 execute format('grant select,insert on public.%I to service_role',n);
 end loop;
end $grants$;
create function public.zp_erp_control_set(p_access text,p_site uuid,p_expected integer,p_purchase bigint,p_expense bigint,p_quality boolean,p_separate boolean,p_reason text) returns integer language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;v integer;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 if p_expected is null or p_expected<0 or p_purchase<0 or p_purchase>2147483647 or p_expense<0 or p_expense>2147483647 or p_quality is null or p_separate is null or length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 select coalesce(max(version),0) into v from public.zp_erp_control_policies where site_id=p_site and org_id=m.org_id;
 if p_expected<>v then raise exception 'STALE_CONTROL_POLICY';end if;
 insert into public.zp_erp_control_policies(org_id,site_id,version,purchase_threshold,expense_threshold,quality_required,separate_approver,member_id,reason) values(m.org_id,p_site,v+1,p_purchase,p_expense,p_quality,p_separate,m.id,why);return v+1;
end $f$;
create function public.zp_purchase_decide(p_access text,p_site uuid,p_purchase uuid,p_decision text,p_reason text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;p public.zp_purchases;d public.zp_purchase_decisions;c public.zp_erp_control_policies;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 if p_decision is null or p_decision not in ('approved','rejected') or length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 select * into p from public.zp_purchases where id=p_purchase and site_id=p_site and org_id=m.org_id for update;if p.id is null then raise exception 'DENIED';end if;
 select * into d from public.zp_purchase_decisions where purchase_id=p.id;
 if d.purchase_id is not null then if (d.member_id,d.decision,d.reason) is distinct from (m.id,p_decision,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return d.decision;end if;
 select * into c from public.zp_erp_control_policies where site_id=p_site and org_id=m.org_id order by version desc limit 1;
 if c.separate_approver and p.member_id=m.id then raise exception 'DENIED';end if;
 -- An existing partial receipt remains historical; a new policy can govern the outstanding quantity.
 if p.received_milli>=p.qty_milli then raise exception 'INVALID_TRANSITION';end if;
 insert into public.zp_purchase_decisions values(p.id,m.org_id,p_site,m.id,p_decision,why,now());return p_decision;
end $f$;
create function public.zp_purchase_receipt_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare p public.zp_purchases;d public.zp_purchase_decisions;c public.zp_erp_control_policies;total bigint;begin
 select * into p from public.zp_purchases where id=new.purchase_id and site_id=new.site_id and org_id=new.org_id;
 select * into c from public.zp_erp_control_policies where site_id=new.site_id and org_id=new.org_id order by version desc limit 1;
 select * into d from public.zp_purchase_decisions where purchase_id=p.id;
 -- A rejected order cannot later be received even if the threshold changes.
 if d.decision='rejected' then raise exception 'PURCHASE_APPROVAL_REQUIRED';end if;
 total:=p.total_xaf;
 select greatest(total,coalesce(max((select sum(q.total_xaf) from public.zp_purchases q where q.id=any(b.purchase_ids) and q.site_id=new.site_id and q.org_id=new.org_id)),0)) into total from public.zp_purchase_batches b where p.id=any(b.purchase_ids) and b.site_id=new.site_id and b.org_id=new.org_id;
 if c.purchase_threshold is not null and total>=c.purchase_threshold and (d.decision is distinct from 'approved' or (c.separate_approver and d.member_id=p.member_id)) then raise exception 'PURCHASE_APPROVAL_REQUIRED';end if;
 if c.quality_required and not exists(select 1 from public.zp_purchase_quality q where q.org_id=new.org_id and q.site_id=new.site_id and q.member_id=new.member_id and q.request_id=new.request_id and q.purchase_id=new.purchase_id and q.qty_milli=new.qty_milli and q.lot_label=new.lot_label and q.expires_on is not distinct from new.expires_on and q.decision='accepted') then raise exception 'PURCHASE_QUALITY_REQUIRED';end if;
 return new;
end $f$;
create trigger zp_purchase_receipt_control before insert on public.zp_purchase_receipts for each row execute function public.zp_purchase_receipt_guard();
create function public.zp_purchase_receive_checked(p_access text,p_site uuid,p_purchase uuid,p_request uuid,p_qty bigint,p_label text,p_expires date,p_conversion uuid,p_decision text,p_reason text) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;p public.zp_purchases;q public.zp_purchase_quality;qty bigint;i uuid;receipt uuid;why text:=trim(coalesce(p_reason,''));lbl text:=trim(coalesce(p_label,''));begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_request is null or p_qty is null or p_qty not between 1 and 1000000000 or length(lbl) not between 1 and 100 or p_decision is null or p_decision not in ('accepted','rejected') or length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 select * into p from public.zp_purchases where id=p_purchase and org_id=m.org_id and site_id=p_site for update;if p.id is null then raise exception 'DENIED';end if;
 qty:=case when p_conversion is null then p_qty else public.zp_purchase_conversion_quantity(m.org_id,p_site,p.ingredient_id,p_conversion,p_qty) end;
 select * into q from public.zp_purchase_quality where member_id=m.id and request_id=p_request;
 if q.id is not null then
  if (q.org_id,q.site_id,q.purchase_id,q.qty_milli,q.lot_label,q.expires_on,q.conversion_id,q.input_milli,q.decision,q.reason) is distinct from (m.org_id,p_site,p_purchase,qty,lbl,p_expires,p_conversion,p_qty,p_decision,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;i:=q.id;
 else
  if exists(select 1 from public.zp_purchase_receipts where member_id=m.id and request_id=p_request) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
  if qty>p.qty_milli-p.received_milli then raise exception 'RECEIPT_EXCEEDS_PURCHASE';end if;
  insert into public.zp_purchase_quality(org_id,site_id,purchase_id,member_id,request_id,qty_milli,lot_label,expires_on,conversion_id,input_milli,decision,reason) values(m.org_id,p_site,p_purchase,m.id,p_request,qty,lbl,p_expires,p_conversion,p_qty,p_decision,why) returning id into i;
 end if;
 if p_decision='accepted' then
  if p_conversion is null then receipt:=public.zp_purchase_receive(p_access,p_site,p_purchase,p_request,p_qty,lbl,p_expires);
  else receipt:=public.zp_purchase_receive_converted(p_access,p_site,p_purchase,p_conversion,p_request,p_qty,lbl,p_expires);end if;
 end if;
 return jsonb_build_object('quality_id',i,'decision',p_decision,'receipt_id',receipt);
end $f$;
-- A rejected quality inspection must never be replayed via the old direct API.
create function public.zp_purchase_reject_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 if exists(select 1 from public.zp_purchase_quality q where q.member_id=new.member_id and q.request_id=new.request_id and q.decision='rejected') then raise exception 'PURCHASE_QUALITY_REQUIRED';end if;return new;
end $f$;
create trigger zp_purchase_rejected_quality before insert on public.zp_purchase_receipts for each row execute function public.zp_purchase_reject_guard();
create function public.zp_expense_submit(p_access text,p_site uuid,p_request uuid,p_category text,p_label text,p_amount bigint,p_method text,p_reference text,p_date date) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;x public.zp_expense_requests;i uuid;lbl text:=trim(coalesce(p_label,''));ref text:=trim(coalesce(p_reference,''));begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_request is null or p_date is null or p_date>(now() at time zone 'Africa/Douala')::date or p_amount is null or p_amount not between 1 and 2147483647 or length(lbl) not between 1 and 160 or length(ref) not between 4 and 160 or p_category is null or p_category not in ('rent','utilities','transport','staff','maintenance','other') or p_method is null or p_method not in ('cash','mtn_momo','orange_money','bank','card') then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 select * into x from public.zp_expense_requests where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.org_id,x.site_id,x.category,x.label,x.amount_xaf,x.method,x.reference,x.expense_date) is distinct from (m.org_id,p_site,p_category,lbl,p_amount,p_method,ref,p_date) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 if exists(select 1 from public.zp_expenses where org_id=m.org_id and site_id=p_site and method=p_method and reference=ref) or exists(select 1 from public.zp_expense_requests q left join public.zp_expense_decisions d on d.expense_request_id=q.id where q.org_id=m.org_id and q.site_id=p_site and q.method=p_method and q.reference=ref and d.decision is distinct from 'rejected') then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 insert into public.zp_expense_requests(org_id,site_id,member_id,request_id,category,label,amount_xaf,method,reference,expense_date) values(m.org_id,p_site,m.id,p_request,p_category,lbl,p_amount,p_method,ref,p_date) returning id into i;return i;
end $f$;
create function public.zp_expense_decide(p_access text,p_site uuid,p_id uuid,p_decision text,p_reason text) returns text language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;x public.zp_expense_requests;d public.zp_expense_decisions;c public.zp_erp_control_policies;why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 if p_decision is null or p_decision not in ('approved','rejected') or length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 select * into x from public.zp_expense_requests where id=p_id and site_id=p_site and org_id=m.org_id;if x.id is null then raise exception 'DENIED';end if;
 select * into d from public.zp_expense_decisions where expense_request_id=x.id;
 if d.expense_request_id is not null then if (d.member_id,d.decision,d.reason) is distinct from (m.id,p_decision,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return d.decision;end if;
 select * into c from public.zp_erp_control_policies where site_id=p_site and org_id=m.org_id order by version desc limit 1;
 if c.separate_approver and x.member_id=m.id then raise exception 'DENIED';end if;
 insert into public.zp_expense_decisions values(x.id,m.org_id,p_site,m.id,p_decision,why,now());return p_decision;
end $f$;
create function public.zp_expense_insert_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare c public.zp_erp_control_policies;x public.zp_expense_requests;d public.zp_expense_decisions;begin
 select * into c from public.zp_erp_control_policies where site_id=new.site_id and org_id=new.org_id order by version desc limit 1;
 select * into x from public.zp_expense_requests where member_id=new.member_id and request_id=new.request_id;
 if x.id is not null or (c.expense_threshold is not null and new.amount_xaf>=c.expense_threshold) then
  select * into d from public.zp_expense_decisions where expense_request_id=x.id;
  if x.id is null or (x.org_id,x.site_id,x.category,x.label,x.amount_xaf,x.method,x.reference,x.expense_date) is distinct from (new.org_id,new.site_id,new.category,new.label,new.amount_xaf,new.method,new.reference,new.expense_date) or d.decision is distinct from 'approved' or (c.separate_approver and d.member_id=new.member_id) then raise exception 'EXPENSE_APPROVAL_REQUIRED';end if;
 end if;
 if exists(select 1 from public.zp_expense_requests q left join public.zp_expense_decisions d2 on d2.expense_request_id=q.id where q.org_id=new.org_id and q.site_id=new.site_id and q.method=new.method and q.reference=new.reference and q.id is distinct from x.id and d2.decision is distinct from 'rejected') then raise exception 'EXPENSE_APPROVAL_REQUIRED';end if;
 return new;
end $f$;
create trigger zp_expense_control before insert on public.zp_expenses for each row execute function public.zp_expense_insert_guard();
create function public.zp_expense_apply(p_access text,p_site uuid,p_id uuid) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;x public.zp_expense_requests;begin
 m:=public.zp_erp_actor(p_access,p_site);
 select * into x from public.zp_expense_requests where id=p_id and org_id=m.org_id and site_id=p_site and member_id=m.id;
 if x.id is null then raise exception 'DENIED';end if;
 return public.zp_record_expense(p_access,p_site,x.request_id,x.category,x.label,x.amount_xaf,x.method,x.reference,x.expense_date);
end $f$;
create function public.zp_erp_control_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('member_id',m.id,'can_decide',m.role_code='promoteur',
 'policy',coalesce((select to_jsonb(c) from public.zp_erp_control_policies c where c.org_id=m.org_id and c.site_id=p_site order by version desc limit 1),jsonb_build_object('version',0,'purchase_threshold',null,'expense_threshold',null,'quality_required',false,'separate_approver',false)),
 'purchases',coalesce((select jsonb_agg(to_jsonb(z)) from (select p.id,p.reference,p.total_xaf,p.received_milli,p.member_id,coalesce(d.decision,'pending') state from public.zp_purchases p left join public.zp_purchase_decisions d on d.purchase_id=p.id where p.org_id=m.org_id and p.site_id=p_site order by p.created_at desc limit 200)z),'[]'::jsonb),
 'quality',coalesce((select jsonb_agg(to_jsonb(q)) from (select id,purchase_id,qty_milli,lot_label,decision,reason,created_at from public.zp_purchase_quality where org_id=m.org_id and site_id=p_site order by created_at desc limit 200)q),'[]'::jsonb),
 'expenses',coalesce((select jsonb_agg(to_jsonb(z)) from (select x.id,x.member_id,x.label,x.amount_xaf,x.reference,x.expense_date,case when e.id is not null then 'recorded' else coalesce(d.decision,'pending') end state from public.zp_expense_requests x left join public.zp_expense_decisions d on d.expense_request_id=x.id left join public.zp_expenses e on e.member_id=x.member_id and e.request_id=x.request_id where x.org_id=m.org_id and x.site_id=p_site order by x.created_at desc limit 200)z),'[]'::jsonb));
end $f$;
do $grants$ declare n record;begin for n in select p.oid::regprocedure as sig from pg_proc p join pg_namespace s on s.oid=p.pronamespace where s.nspname='public' and p.proname in ('zp_erp_control_set','zp_purchase_decide','zp_purchase_receipt_guard','zp_purchase_receive_checked','zp_purchase_reject_guard','zp_expense_submit','zp_expense_decide','zp_expense_insert_guard','zp_expense_apply','zp_erp_control_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',n.sig);execute format('grant execute on function %s to service_role',n.sig);end loop;end $grants$;

-- Source docs/apps/zipple/n2-n5/bulk3-supplier-returns.sql
-- Supplier credit and actual refunds: original receipt and purchase payment remain immutable.

create table public.zp_supplier_returns(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,purchase_id uuid not null,receipt_id uuid not null references public.zp_purchase_receipts(id),
 lot_id uuid not null,member_id uuid not null,request_id uuid not null,
 expected_milli bigint not null,qty_milli bigint not null check(qty_milli>0),cost_xaf bigint not null check(cost_xaf>=0),
 reference text not null check(length(reference) between 4 and 160),reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),
 unique(member_id,request_id),unique(site_id,receipt_id,reference),foreign key(purchase_id,org_id,site_id) references public.zp_purchases(id,org_id,site_id),
 foreign key(lot_id,org_id,site_id) references public.zp_ingredient_lots(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_supplier_refunds(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,purchase_id uuid not null,member_id uuid not null,request_id uuid not null,
 method text not null check(method in ('cash','bank','mtn_momo','orange_money','card')),amount_xaf bigint not null check(amount_xaf between 1 and 2147483647),
 reference text not null check(length(reference) between 4 and 160),reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default now(),
 unique(member_id,request_id),unique(org_id,method,reference),foreign key(purchase_id,org_id,site_id) references public.zp_purchases(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
alter table public.zp_supplier_returns enable row level security;
alter table public.zp_supplier_refunds enable row level security;
revoke all on public.zp_supplier_returns,public.zp_supplier_refunds from public,anon,authenticated;
grant select,insert on public.zp_supplier_returns,public.zp_supplier_refunds to service_role;
create function public.zp_supplier_balance(p_purchase uuid) returns bigint language sql stable security invoker set search_path=pg_catalog,public as $f$
 select (p.received_cost-p.paid_xaf-coalesce((select sum(r.cost_xaf) from public.zp_supplier_returns r where r.purchase_id=p.id),0)+coalesce((select sum(r.amount_xaf) from public.zp_supplier_refunds r where r.purchase_id=p.id),0))::bigint from public.zp_purchases p where p.id=p_purchase;
$f$;
create function public.zp_supplier_payment_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin if new.amount_xaf>greatest(public.zp_supplier_balance(new.purchase_id),0) then raise exception 'PAYMENT_EXCEEDS_DEBT';end if;return new;end $f$;
create trigger zp_supplier_payment_net_debt before insert on public.zp_supplier_payments for each row execute function public.zp_supplier_payment_guard();
create function public.zp_supplier_return(p_access text,p_site uuid,p_receipt uuid,p_request uuid,p_expected bigint,p_qty bigint,p_reference text,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;r public.zp_purchase_receipts;l public.zp_ingredient_lots;x public.zp_supplier_returns;i uuid;cost bigint;ref text:=trim(coalesce(p_reference,''));why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 if p_request is null or p_expected is null or p_qty is null or p_qty not between 1 and 1000000000 or length(ref) not between 4 and 160 or length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where org_id=m.org_id and site_id=p_site for update;
 select * into x from public.zp_supplier_returns where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.receipt_id,x.expected_milli,x.qty_milli,x.reference,x.reason) is distinct from (p_site,p_receipt,p_expected,p_qty,ref,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 select * into r from public.zp_purchase_receipts where id=p_receipt and org_id=m.org_id and site_id=p_site;if r.id is null then raise exception 'DENIED';end if;
 select * into l from public.zp_ingredient_lots where id=r.lot_id and org_id=m.org_id and site_id=p_site for update;
 if l.remaining_milli is distinct from p_expected then raise exception 'STALE_INVENTORY_COUNT';end if;
 if l.gain_milli<>0 or l.gain_cost<>0 or p_qty>l.remaining_milli or p_qty+coalesce((select sum(qty_milli) from public.zp_supplier_returns where receipt_id=r.id),0)>r.qty_milli then raise exception 'SUPPLIER_RETURN_REQUIRES_TRACE';end if;
 cost:=case when p_qty=l.remaining_milli then l.remaining_cost else floor(l.remaining_cost::numeric*p_qty/l.remaining_milli)::bigint end;
 if cost+coalesce((select sum(cost_xaf) from public.zp_supplier_returns where receipt_id=r.id),0)>r.cost_xaf then raise exception 'SUPPLIER_RETURN_REQUIRES_TRACE';end if;
 insert into public.zp_supplier_returns(org_id,site_id,purchase_id,receipt_id,lot_id,member_id,request_id,expected_milli,qty_milli,cost_xaf,reference,reason) values(m.org_id,p_site,r.purchase_id,r.id,l.id,m.id,p_request,p_expected,p_qty,cost,ref,why) returning id into i;
 update public.zp_ingredient_lots set remaining_milli=remaining_milli-p_qty,remaining_cost=remaining_cost-cost where id=l.id;
 return i;end $f$;
create function public.zp_supplier_refund(p_access text,p_site uuid,p_purchase uuid,p_request uuid,p_amount bigint,p_method text,p_reference text,p_reason text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;p public.zp_purchases;x public.zp_supplier_refunds;i uuid;ref text:=trim(coalesce(p_reference,''));why text:=trim(coalesce(p_reason,''));begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 if p_request is null or p_amount is null or p_amount not between 1 and 2147483647 or p_method is null or p_method not in ('cash','bank','mtn_momo','orange_money','card') or length(ref) not between 4 and 160 or length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where org_id=m.org_id and site_id=p_site for update;
 select * into x from public.zp_supplier_refunds where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.purchase_id,x.amount_xaf,x.method,x.reference,x.reason) is distinct from (p_site,p_purchase,p_amount,p_method,ref,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 select * into p from public.zp_purchases where id=p_purchase and org_id=m.org_id and site_id=p_site for update;if p.id is null then raise exception 'DENIED';end if;
 if p_amount>greatest(-public.zp_supplier_balance(p.id),0) then raise exception 'SUPPLIER_REFUND_EXCEEDS_CREDIT';end if;
 insert into public.zp_supplier_refunds(org_id,site_id,purchase_id,member_id,request_id,method,amount_xaf,reference,reason) values(m.org_id,p_site,p.id,m.id,p_request,p_method,p_amount,ref,why) returning id into i;return i;
end $f$;
create function public.zp_supplier_return_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('can_write',m.role_code='promoteur',
 'receipts',coalesce((select jsonb_agg(to_jsonb(x)) from (select r.id,r.purchase_id,l.lot_label,l.remaining_milli,l.remaining_cost,l.gain_milli,p.reference from public.zp_purchase_receipts r join public.zp_ingredient_lots l on l.id=r.lot_id join public.zp_purchases p on p.id=r.purchase_id where r.org_id=m.org_id and r.site_id=p_site and l.remaining_milli>0 and l.gain_milli=0 and l.gain_cost=0 order by r.created_at desc limit 200)x),'[]'::jsonb),
 'credits',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,reference,-public.zp_supplier_balance(id) credit_xaf from public.zp_purchases where org_id=m.org_id and site_id=p_site and public.zp_supplier_balance(id)<0 order by created_at desc limit 200)x),'[]'::jsonb),
 'returns',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,receipt_id,purchase_id,qty_milli,cost_xaf,reference,reason,created_at from public.zp_supplier_returns where org_id=m.org_id and site_id=p_site order by created_at desc limit 200)x),'[]'::jsonb),
 'refunds',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,purchase_id,method,amount_xaf,reference,reason,created_at from public.zp_supplier_refunds where org_id=m.org_id and site_id=p_site order by created_at desc limit 200)x),'[]'::jsonb));
end $f$;
create or replace function public.zp_procurement_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('suppliers',coalesce((select jsonb_agg(to_jsonb(s) order by s.name) from public.zp_suppliers s where s.org_id=m.org_id and s.site_id=p_site),'[]'::jsonb),'purchases',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select id,supplier_id,ingredient_id,reference,qty_milli,total_xaf,received_milli,received_cost,paid_xaf,created_at,public.zp_supplier_balance(id) as net_balance_xaf from public.zp_purchases where org_id=m.org_id and site_id=p_site order by created_at desc limit 200) x),'[]'::jsonb),'batches',coalesce((select jsonb_agg(jsonb_build_object('id',b.id,'reference',b.reference,'purchase_ids',b.purchase_ids,'supplier_id',b.supplier_id,'total_xaf',(select coalesce(sum(p.total_xaf),0) from public.zp_purchases p where p.id=any(b.purchase_ids) and p.site_id=b.site_id and p.org_id=b.org_id),'received_cost',(select coalesce(sum(p.received_cost),0) from public.zp_purchases p where p.id=any(b.purchase_ids) and p.site_id=b.site_id and p.org_id=b.org_id),'paid_xaf',(select coalesce(sum(p.paid_xaf),0) from public.zp_purchases p where p.id=any(b.purchase_ids) and p.site_id=b.site_id and p.org_id=b.org_id),'debt_xaf',(select coalesce(sum(greatest(public.zp_supplier_balance(p.id),0)),0) from public.zp_purchases p where p.id=any(b.purchase_ids) and p.site_id=b.site_id and p.org_id=b.org_id)) order by b.created_at desc) from (select * from public.zp_purchase_batches where org_id=m.org_id and site_id=p_site order by created_at desc limit 200)b),'[]'::jsonb),'debt_xaf',(select coalesce(sum(greatest(public.zp_supplier_balance(id),0)),0) from public.zp_purchases where org_id=m.org_id and site_id=p_site),'supplier_receivable_xaf',(select coalesce(sum(greatest(-public.zp_supplier_balance(id),0)),0) from public.zp_purchases where org_id=m.org_id and site_id=p_site),'loss_cost_xaf',(select coalesce(sum(loss_cost),0) from public.zp_inventory_counts where org_id=m.org_id and site_id=p_site));end $$;

create or replace view public.zp_ledger_sources with (security_invoker=true) as
 select org_id,site_id,(case when method='credit' then 'credit_sale' else 'sale' end)::text as kind,id as source_id,(created_at at time zone 'Africa/Douala')::date as entry_date,amount_xaf,'Sale receipt'::text as label from public.zp_cash_receipts
 union all select r.org_id,r.site_id,'sale_cost',r.id,(r.created_at at time zone 'Africa/Douala')::date,sum(c.cost_xaf)::bigint,'Cost of sale' from public.zp_cash_receipts r join public.zp_sale_costs c on c.receipt_id=r.id group by r.id,r.org_id,r.site_id,r.created_at having count(*)=count(c.cost_xaf) and sum(c.cost_xaf)>0
 union all select org_id,site_id,'purchase_receipt',id,(created_at at time zone 'Africa/Douala')::date,cost_xaf,'Purchase receipt' from public.zp_purchase_receipts where cost_xaf>0
 union all select org_id,site_id,'supplier_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Supplier payment' from public.zp_supplier_payments
 union all select org_id,site_id,'expense',id,expense_date,amount_xaf,label from public.zp_expenses
 union all select org_id,site_id,'inventory_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_inventory_counts where loss_cost>0
 union all select org_id,site_id,'deposit_'||direction,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Packaging deposit/refund' from public.zp_container_finance
 union all select org_id,site_id,'credit_payment',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,'Customer credit payment' from public.zp_credit_payments
 union all select org_id,site_id,'braise_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,'Prepared stock loss' from public.zp_braise_losses where loss_cost>0
 union all select org_id,destination_site,'transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Material transfer loss' from public.zp_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,destination_site,'prepared_transfer_loss',id,(received_at at time zone 'Africa/Douala')::date,transferred_cost-received_cost,'Preparation transfer loss' from public.zp_prepared_transfers where state='received' and transferred_cost>received_cost
 union all select org_id,site_id,kind,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,reason from public.zp_cash_outflows where kind in ('refund','withdrawal')
 union all select org_id,site_id,'prepared_expiry_loss',id,(created_at at time zone 'Africa/Douala')::date,loss_cost,reason from public.zp_expired_preparation_losses where loss_cost>0
 union all select org_id,site_id,'inventory_gain',id,(decided_at at time zone 'Africa/Douala')::date,approved_value,reason from public.zp_inventory_gains where state='approved' and approved_value>0
 union all select org_id,site_id,case when payment_id is null then 'credit_note' else 'credit_refund' end,id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,reason from public.zp_credit_notes
 union all select org_id,site_id,'stock_return',id,(created_at at time zone 'Africa/Douala')::date,restock_cost,reason from public.zp_sale_returns where restock_cost>0
 union all select org_id,site_id,'supplier_return',id,(created_at at time zone 'Africa/Douala')::date,cost_xaf,reason from public.zp_supplier_returns where cost_xaf>0
 union all select org_id,site_id,'supplier_refund',id,(created_at at time zone 'Africa/Douala')::date,amount_xaf,reason from public.zp_supplier_refunds;
alter table public.zp_treasury_reconciliation drop constraint zp_treasury_reconciliation_source_kind_check;
alter table public.zp_treasury_reconciliation add constraint zp_treasury_reconciliation_source_kind_check check(source_kind in ('supplier_payment','container_finance','supplier_refund'));
create or replace view public.zp_treasury_source with (security_invoker=true) as
 select org_id,site_id,'supplier_payment'::text as kind,id as source_id,'out'::text as direction,method,amount_xaf,reference,created_at from public.zp_supplier_payments
 union all select org_id,site_id,'container_finance',id,direction,method,amount_xaf,reference,created_at from public.zp_container_finance
 union all select org_id,site_id,'supplier_refund',id,'in',method,amount_xaf,reference,created_at from public.zp_supplier_refunds;
do $g$ declare n record;begin for n in select p.oid::regprocedure as sig from pg_proc p join pg_namespace s on s.oid=p.pronamespace where s.nspname='public' and p.proname in ('zp_supplier_balance','zp_supplier_payment_guard','zp_supplier_return','zp_supplier_refund','zp_supplier_return_snapshot') loop execute format('revoke all on function %s from public,anon,authenticated',n.sig);execute format('grant execute on function %s to service_role',n.sig);end loop;end $g$;

-- Source docs/apps/zipple/n2-n5/bulk3-tax.sql
-- NAXA accounting parameter model: dated, versioned, never default to a tax rate.
-- Gross-inclusive management reporting only. No statutory return generated.

create table public.zp_tax_rules(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,item_id uuid not null,member_id uuid not null,request_id uuid not null,
 version integer not null check(version>0),category text not null check(length(category) between 1 and 80),rate_bps integer not null check(rate_bps between 0 and 10000),
 valid_from date not null,validation_reference text not null check(length(validation_reference) between 5 and 500),created_at timestamptz not null default now(),
 unique(item_id,version),unique(member_id,request_id),foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_sale_tax_lines(
 receipt_id uuid not null references public.zp_cash_receipts(id),org_id uuid not null,site_id uuid not null,item_id uuid not null,rule_id uuid references public.zp_tax_rules(id),
 category text,rate_bps int,gross_xaf bigint not null check(gross_xaf>=0),tax_xaf bigint check(tax_xaf>=0 and tax_xaf<=gross_xaf),
 primary key(receipt_id,item_id),check((rule_id is null)=(tax_xaf is null)),foreign key(item_id,org_id,site_id) references public.zp_menu_items(id,org_id,site_id));
alter table public.zp_tax_rules enable row level security;
alter table public.zp_sale_tax_lines enable row level security;
revoke all on public.zp_tax_rules,public.zp_sale_tax_lines from public,anon,authenticated;
grant select,insert on public.zp_tax_rules,public.zp_sale_tax_lines to service_role;
create function public.zp_tax_rule_set(p_access text,p_site uuid,p_item uuid,p_request uuid,p_expected int,p_category text,p_rate int,p_from date,p_evidence text) returns uuid language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;x public.zp_tax_rules;v int;i uuid;cat text:=trim(coalesce(p_category,''));why text:=trim(coalesce(p_evidence,''));begin
 m:=public.zp_ledger_owner(p_access,p_site);
 if p_request is null or p_expected is null or p_expected<0 or p_rate is null or p_rate not between 0 and 10000 or p_from is null or length(cat) not between 1 and 80 or length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where org_id=m.org_id and site_id=p_site for update;
 select * into x from public.zp_tax_rules where member_id=m.id and request_id=p_request;
 if x.id is not null then if (x.site_id,x.item_id,x.version,x.category,x.rate_bps,x.valid_from,x.validation_reference) is distinct from (p_site,p_item,p_expected+1,cat,p_rate,p_from,why) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return x.id;end if;
 if not exists(select 1 from public.zp_menu_items where id=p_item and org_id=m.org_id and site_id=p_site) then raise exception 'DENIED';end if;
 if p_from<(now() at time zone 'Africa/Douala')::date then raise exception 'INVALID_TAX_EFFECTIVE_DATE';end if;
 select coalesce(max(version),0) into v from public.zp_tax_rules where item_id=p_item;
 if v<>p_expected then raise exception 'STALE_TAX_RULE';end if;
 insert into public.zp_tax_rules(org_id,site_id,item_id,member_id,request_id,version,category,rate_bps,valid_from,validation_reference) values(m.org_id,p_site,p_item,m.id,p_request,v+1,cat,p_rate,p_from,why) returning id into i;return i;
end $f$;
create function public.zp_sale_tax_capture() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 insert into public.zp_sale_tax_lines(receipt_id,org_id,site_id,item_id,rule_id,category,rate_bps,gross_xaf,tax_xaf)
 select new.id,new.org_id,new.site_id,l.item_id,r.id,r.category,r.rate_bps,l.line_total_xaf,
 case when r.id is null then null else round(l.line_total_xaf::numeric*r.rate_bps/(10000+r.rate_bps))::bigint end
 from public.zp_order_lines l left join lateral(select * from public.zp_tax_rules q where q.item_id=l.item_id and q.org_id=new.org_id and q.site_id=new.site_id and q.valid_from<=(new.created_at at time zone 'Africa/Douala')::date order by valid_from desc,version desc limit 1) r on true
 where l.order_id=new.order_id and l.site_id=new.site_id and l.org_id=new.org_id;
 return new;end $f$;
create trigger zp_sale_tax_capture_after after insert on public.zp_cash_receipts for each row execute function public.zp_sale_tax_capture();
create function public.zp_tax_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;begin m:=public.zp_ledger_owner(p_access,p_site);
 return jsonb_build_object('items',coalesce((select jsonb_agg(to_jsonb(x)) from (select i.id,i.name,coalesce((select max(version) from public.zp_tax_rules r where r.item_id=i.id),0) version from public.zp_menu_items i where i.org_id=m.org_id and i.site_id=p_site order by i.name)x),'[]'::jsonb),
 'rules',coalesce((select jsonb_agg(to_jsonb(x)) from (select r.id,r.item_id,i.name,r.category,r.rate_bps,r.valid_from,r.version,r.validation_reference,r.created_at from public.zp_tax_rules r join public.zp_menu_items i on i.id=r.item_id where r.org_id=m.org_id and r.site_id=p_site order by r.created_at desc limit 300)x),'[]'::jsonb));
end $f$;
create function public.zp_tax_report(p_access text,p_site uuid,p_from date,p_to date) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;lo timestamptz;hi timestamptz;gross numeric;missing int;unknown int;refunds numeric;credits numeric;begin
 m:=public.zp_ledger_owner(p_access,p_site);
 if p_from is null or p_to is null or p_from>p_to or p_to>(now() at time zone 'Africa/Douala')::date then raise exception 'INVALID_STATEMENT_PERIOD';end if;
 lo:=p_from::timestamp at time zone 'Africa/Douala';hi:=(p_to+1)::timestamp at time zone 'Africa/Douala';
 select coalesce(sum(r.amount_xaf),0),count(*) filter(where r.amount_xaf is distinct from (select sum(l.gross_xaf) from public.zp_sale_tax_lines l where l.receipt_id=r.id)) into gross,missing from public.zp_cash_receipts r where r.org_id=m.org_id and r.site_id=p_site and r.created_at>=lo and r.created_at<hi;
 select count(*) into unknown from public.zp_sale_tax_lines l join public.zp_cash_receipts r on r.id=l.receipt_id where l.org_id=m.org_id and l.site_id=p_site and r.created_at>=lo and r.created_at<hi and l.rule_id is null;
 select coalesce(sum(amount_xaf),0) into refunds from public.zp_cash_outflows where org_id=m.org_id and site_id=p_site and kind='refund' and created_at>=lo and created_at<hi;
 select coalesce(sum(amount_xaf),0) into credits from public.zp_credit_notes where org_id=m.org_id and site_id=p_site and created_at>=lo and created_at<hi;
 return jsonb_build_object('from',p_from,'to',p_to,'gross_xaf',gross::text,'missing_receipts',missing,'unclassified_lines',unknown,'unallocated_adjustments_xaf',(refunds+credits)::text,'statutory_ready',false,'basis','gross_inclusive_management_only',
 'categories',coalesce((select jsonb_agg(to_jsonb(x) order by x.category,x.rate_bps) from (select l.category,l.rate_bps,sum(l.gross_xaf)::text gross_xaf,case when l.rate_bps is null then null else sum(l.gross_xaf-l.tax_xaf)::text end net_xaf,sum(l.tax_xaf)::text tax_xaf from public.zp_sale_tax_lines l join public.zp_cash_receipts r on r.id=l.receipt_id where l.org_id=m.org_id and l.site_id=p_site and r.created_at>=lo and r.created_at<hi group by l.category,l.rate_bps)x),'[]'::jsonb));
end $f$;
do $g$ declare n record;begin for n in select p.oid::regprocedure as sig from pg_proc p join pg_namespace s on s.oid=p.pronamespace where s.nspname='public' and p.proname in ('zp_tax_rule_set','zp_sale_tax_capture','zp_tax_snapshot','zp_tax_report') loop execute format('revoke all on function %s from public,anon,authenticated',n.sig);execute format('grant execute on function %s to service_role',n.sig);end loop;end $g$;

-- Source docs/apps/zipple/n2-n5/bulk4-5-workspaces.sql
-- ZIPPLE professional workspace. Adapt NAXA Services management records, inbox
-- and explainable performance model; keep ZIPPLE's actor, subscription and site scopes.

create table public.zp_profile_details(
 org_id uuid not null,member_id uuid not null,display_name text not null check(length(display_name) between 1 and 120),
 phone text not null check(phone='' or phone~'^[0-9]{9,15}$'),language text not null check(language in ('fr','en')),
 updated_at timestamptz not null default now(),primary key(member_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_team_details(
 org_id uuid not null,site_id uuid not null,member_id uuid not null,job_title text not null check(length(job_title) between 1 and 120),
 skills text not null check(length(skills)<=500),updated_at timestamptz not null default now(),primary key(site_id,member_id),
 foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_work_items(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,author_id uuid not null,assignee_id uuid,
 kind text not null check(kind in ('ticket','shift','objective','training','incident')),
 title text not null check(length(title) between 1 and 160),detail text not null check(length(detail) between 1 and 1000),
 category text not null check(length(category) between 1 and 80),priority text not null check(priority in ('normal','urgent')),
 starts_at timestamptz,due_at timestamptz,state text not null default 'open' check(state in ('open','in_progress','done','cancelled')),
 created_at timestamptz not null default now(),updated_at timestamptz not null default now(),
 check(kind<>'shift' or (starts_at is not null and due_at>starts_at)),check(kind='ticket' or assignee_id is not null),
 unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id),
 foreign key(author_id,org_id) references public.zp_members(id,org_id),foreign key(assignee_id,org_id) references public.zp_members(id,org_id));
-- LOYABLE committed-event notification history: never trust recipient identities from clients.
create table public.zp_ticket_events(
 event_key text primary key,work_id uuid not null,org_id uuid not null,site_id uuid not null,
 state text not null check(state in ('open','in_progress','done','cancelled')),created_at timestamptz not null,
 foreign key(work_id,org_id,site_id) references public.zp_work_items(id,org_id,site_id));
alter table public.zp_ticket_events enable row level security;
revoke all on public.zp_ticket_events from public,anon,authenticated;
grant select,insert on public.zp_ticket_events to service_role;
create function public.zp_record_ticket_event() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $ticket$
begin
 if new.kind<>'ticket' then return new;end if;
 if tg_op='UPDATE' then if (old.state,old.assignee_id) is not distinct from (new.state,new.assignee_id) then return new;end if;end if;
 insert into public.zp_ticket_events(event_key,work_id,org_id,site_id,state,created_at)
 values('work:'||new.id||':'||new.state||':'||extract(epoch from new.updated_at)::text,new.id,new.org_id,new.site_id,new.state,new.updated_at) on conflict do nothing;
 return new;
end $ticket$;
revoke all on function public.zp_record_ticket_event() from public,anon,authenticated;
grant execute on function public.zp_record_ticket_event() to service_role;
create trigger zp_ticket_event_capture after insert or update of state,assignee_id on public.zp_work_items for each row execute function public.zp_record_ticket_event();
create table public.zp_work_messages(
 id uuid primary key default gen_random_uuid(),work_id uuid not null,org_id uuid not null,site_id uuid not null,member_id uuid not null,
 body text not null check(length(body) between 1 and 1000),created_at timestamptz not null default now(),
 foreign key(work_id,org_id,site_id) references public.zp_work_items(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_workspace_requests(
 member_id uuid not null,org_id uuid not null,site_id uuid not null,request_id uuid not null,action text not null,payload jsonb not null,outcome jsonb not null,
 created_at timestamptz not null default now(),primary key(member_id,request_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id));
create table public.zp_inbox_reads(
 org_id uuid not null,site_id uuid not null,member_id uuid not null,event_key text not null,read_at timestamptz not null default now(),
 primary key(member_id,site_id,event_key),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id));
-- LOYABLE inbox preferences and reversible private archive; current authorization still governs visibility.
-- LOYABLE external support outbox adapted to explicit requester consent.
-- Existing internal tickets and notes are never automatically transmitted.
create table public.zp_central_support_outbox(
 id uuid primary key default gen_random_uuid(),work_id uuid not null,org_id uuid not null,site_id uuid not null,member_id uuid not null,
 request_id uuid not null,payload jsonb not null,state text not null default 'queued' check(state in ('queued','dispatching','acknowledged','failed','unknown','cancelled')),
 remote_ref text,created_at timestamptz not null default now(),changed_at timestamptz not null default now(),
 unique(work_id),unique(member_id,request_id),foreign key(work_id,org_id,site_id) references public.zp_work_items(id,org_id,site_id),
 foreign key(member_id,org_id) references public.zp_members(id,org_id));
alter table public.zp_central_support_outbox enable row level security;
revoke all on public.zp_central_support_outbox from public,anon,authenticated;
grant select,insert,update on public.zp_central_support_outbox to service_role;
create function public.zp_central_support_claim() returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $central$
declare o public.zp_central_support_outbox;begin
 update public.zp_central_support_outbox set state='unknown',changed_at=now() where state='dispatching' and changed_at<now()-interval '10 minutes';
 update public.zp_central_support_outbox x set state='cancelled',changed_at=now() where x.state='queued' and not exists(
 select 1 from public.zp_members m join public.zp_organizations g on g.id=m.org_id join public.zp_site_scopes sc on sc.member_id=m.id and sc.org_id=m.org_id join public.zp_sites s on s.id=sc.site_id and s.org_id=m.org_id join public.zp_work_items w on w.id=x.work_id and w.org_id=m.org_id and w.site_id=s.id
 where m.id=x.member_id and m.active and not m.reset_pending and g.active and s.active and s.id=x.site_id and w.author_id=m.id and w.state in ('open','in_progress'));
 select * into o from public.zp_central_support_outbox x where x.state='queued' and exists(
 select 1 from public.zp_members m join public.zp_organizations g on g.id=m.org_id join public.zp_site_scopes sc on sc.member_id=m.id and sc.org_id=m.org_id join public.zp_sites s on s.id=sc.site_id and s.org_id=m.org_id join public.zp_work_items w on w.id=x.work_id and w.org_id=m.org_id and w.site_id=s.id
 where m.id=x.member_id and m.active and not m.reset_pending and g.active and s.active and s.id=x.site_id and w.author_id=m.id and w.state in ('open','in_progress')) order by x.created_at,x.id limit 1 for update of x skip locked;
 if not found then return null;end if;
 update public.zp_central_support_outbox set state='dispatching',changed_at=now() where id=o.id;
 return jsonb_build_object('id',o.id,'payload',o.payload);
end $central$;
create function public.zp_central_support_finish(p_id uuid,p_state text,p_ref text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $central$
begin
 if p_state not in ('acknowledged','failed','unknown') or (p_state='acknowledged' and length(trim(coalesce(p_ref,''))) not between 1 and 250) or (p_state<>'acknowledged' and p_ref is not null) then raise exception 'INVALID_INPUT';end if;
 update public.zp_central_support_outbox set state=p_state,remote_ref=p_ref,changed_at=now() where id=p_id and state='dispatching';return found;
end $central$;
revoke all on function public.zp_central_support_claim(),public.zp_central_support_finish(uuid,text,text) from public,anon,authenticated;
grant execute on function public.zp_central_support_claim(),public.zp_central_support_finish(uuid,text,text) to service_role;
create table public.zp_inbox_preferences(
 org_id uuid not null,site_id uuid not null,member_id uuid not null,push_enabled boolean not null default true,quiet_start time,quiet_end time,
 updated_at timestamptz not null default now(),primary key(member_id,site_id),
 check((quiet_start is null and quiet_end is null) or (quiet_start is not null and quiet_end is not null and quiet_start<>quiet_end)),
 foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id));
create table public.zp_inbox_archives(
 org_id uuid not null,site_id uuid not null,member_id uuid not null,event_key text not null,archived boolean not null,
 updated_at timestamptz not null default now(),primary key(member_id,site_id,event_key),
 foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id));
do $g$ declare n text;begin
 foreach n in array array['zp_profile_details','zp_team_details','zp_work_items','zp_work_messages','zp_workspace_requests','zp_inbox_reads','zp_inbox_preferences','zp_inbox_archives'] loop
 execute format('alter table public.%I enable row level security',n);
 execute format('revoke all on public.%I from public,anon,authenticated',n);
 execute format('grant select,insert on public.%I to service_role',n);
 end loop;
end $g$;
grant update on public.zp_profile_details,public.zp_team_details,public.zp_work_items,public.zp_inbox_preferences,public.zp_inbox_archives to service_role;
-- Inbox is generated from real scoped business events, not a fabricated push receipt.
create function public.zp_workspace_inbox(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;manage boolean;begin
 m:=public.zp_business_actor(p_access,p_site);manage:=m.role_code in ('promoteur','manager');
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc,x.event_key) from (
 select q.*,exists(select 1 from public.zp_inbox_reads r where r.member_id=m.id and r.site_id=p_site and r.event_key=q.event_key) as is_read,
 coalesce((select a.archived from public.zp_inbox_archives a where a.org_id=m.org_id and a.member_id=m.id and a.site_id=p_site and a.event_key=q.event_key),false) as is_archived from (
 select 'work:'||w.id||':'||w.state||':'||extract(epoch from w.updated_at)::text event_key,w.kind code,w.title label,w.updated_at created_at
 from public.zp_work_items w where w.org_id=m.org_id and w.site_id=p_site and (manage or w.author_id=m.id or w.assignee_id=m.id) and w.kind<>'ticket'
 union all select e.event_key,'ticket_'||e.state,w.title,e.created_at from public.zp_ticket_events e join public.zp_work_items w on (w.id,w.org_id,w.site_id)=(e.work_id,e.org_id,e.site_id) where e.org_id=m.org_id and e.site_id=p_site and (manage or w.author_id=m.id or w.assignee_id=m.id)
 union all select 'message:'||v.id,'message',w.title,v.created_at from public.zp_work_messages v join public.zp_work_items w on w.id=v.work_id where v.org_id=m.org_id and v.site_id=p_site and v.member_id<>m.id and (manage or w.author_id=m.id or w.assignee_id=m.id)
 union all select 'expense:'||e.id,'expense',e.label,e.created_at from public.zp_expense_requests e where manage and e.org_id=m.org_id and e.site_id=p_site and not exists(select 1 from public.zp_expense_decisions d where d.expense_request_id=e.id)
 union all select 'order:'||o.id||':late','late_order',left(o.id::text,8),o.promised_at from public.zp_orders o where manage and o.org_id=m.org_id and o.site_id=p_site and o.status not in ('served','cancelled') and o.promised_at<now()
 ) q order by q.created_at desc,q.event_key limit 200)x),'[]'::jsonb);
end $f$;
create function public.zp_workspace_snapshot(p_access text,p_site uuid,p_page text) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;manage boolean;kind_filter text;rows jsonb:='[]';members jsonb:='[]';profile jsonb;metrics jsonb;preferences jsonb;today date:=(now() at time zone 'Africa/Douala')::date;begin
 if p_page='profile' then m:=public.zp_actor(p_access,p_site);else m:=public.zp_business_actor(p_access,p_site);end if;
 manage:=m.role_code in ('promoteur','manager');
 if p_page not in ('profile','team','planning','objectives','training','incidents','tickets','notifications','intelligence') or p_page is null then raise exception 'INVALID_INPUT';end if;
 if p_page in ('team','intelligence') and not manage then raise exception 'DENIED';end if;
 if p_page='profile' then
 select jsonb_build_object('display_name',coalesce(d.display_name,m.login_id),'phone',coalesce(d.phone,''),'language',coalesce(d.language,'fr'),'has_preference',d.member_id is not null,'login',m.login_id,'role',m.role_code,'organization',(select name from public.zp_organizations where id=m.org_id),'site',(select name from public.zp_sites where id=p_site),'professional_referral',case when m.role_code='promoteur' then jsonb_build_object('code',(select code from public.zp_professional_referral_codes where org_id=m.org_id),'attached',exists(select 1 from public.zp_referral_links where referred_org=m.org_id),'can_attach',not exists(select 1 from public.zp_referral_links where referred_org=m.org_id) and not exists(select 1 from public.zp_subscription_intents where org_id=m.org_id and status='confirmed'),'invited',(select count(*) from public.zp_referral_links where referrer_org=m.org_id),'qualified',(select count(*) from public.zp_referral_links where referrer_org=m.org_id and qualified_intent is not null),'rewarded_waves',(select count(*) from public.zp_referral_rewards where org_id=m.org_id)) else null end) into profile from (select 1) z left join public.zp_profile_details d on d.member_id=m.id;
 elsif p_page='notifications' then rows:=public.zp_workspace_inbox(p_access,p_site);
 select jsonb_build_object('push_enabled',coalesce(p.push_enabled,true),'quiet_start',to_char(p.quiet_start,'HH24:MI'),'quiet_end',to_char(p.quiet_end,'HH24:MI')) into preferences from (select 1) z left join public.zp_inbox_preferences p on p.member_id=m.id and p.org_id=m.org_id and p.site_id=p_site;
 elsif p_page='intelligence' then metrics:=public.zp_pilotage(p_access,p_site,today-27,today);
 else
 if manage then
 select coalesce(jsonb_agg(to_jsonb(x) order by x.label),'[]') into members from (select u.id,coalesce(d.display_name,u.login_id) label,u.role_code,coalesce(t.job_title,'') job_title,coalesce(t.skills,'') skills from public.zp_site_scopes s join public.zp_members u on u.id=s.member_id and u.org_id=s.org_id left join public.zp_profile_details d on d.member_id=u.id left join public.zp_team_details t on t.member_id=u.id and t.site_id=s.site_id where s.org_id=m.org_id and s.site_id=p_site and u.active and not u.reset_pending order by u.id limit 200)x;
 end if;
 if p_page='team' then rows:=members;
 else
 kind_filter:=case p_page when 'planning' then 'shift' when 'objectives' then 'objective' when 'training' then 'training' when 'incidents' then 'incident' else 'ticket' end;
 select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc),'[]') into rows from (
 select w.id,w.title,w.detail,w.category,w.priority,w.state,w.starts_at,w.due_at,w.created_at,w.author_id,w.assignee_id,
 case when w.kind='ticket' and w.author_id=m.id then (select jsonb_build_object('state',o.state,'remote_ref',o.remote_ref,'changed_at',o.changed_at) from public.zp_central_support_outbox o where o.work_id=w.id and o.org_id=m.org_id and o.site_id=p_site and o.member_id=m.id) else null end central_support,
 coalesce(p.display_name,u.login_id) assignee,coalesce((select jsonb_agg(jsonb_build_object('id',v.id,'body',v.body,'author',coalesce(dp.display_name,mu.login_id),'created_at',v.created_at) order by v.created_at,v.id) from (select * from public.zp_work_messages msg where msg.work_id=w.id order by msg.created_at desc limit 100)v join public.zp_members mu on mu.id=v.member_id left join public.zp_profile_details dp on dp.member_id=mu.id),'[]') messages
 from public.zp_work_items w left join public.zp_members u on u.id=w.assignee_id left join public.zp_profile_details p on p.member_id=w.assignee_id
 where w.org_id=m.org_id and w.site_id=p_site and w.kind=kind_filter and (manage or w.author_id=m.id or w.assignee_id=m.id) order by w.created_at desc limit 200)x;
 end if;end if;
 return jsonb_build_object('page',p_page,'member_id',m.id,'can_manage',manage,'rows',rows,'members',members,'profile',profile,'metrics',metrics,'notification_preferences',preferences);
end $f$;
create function public.zp_workspace_write(p_access text,p_site uuid,p_action text,p_request uuid,p_payload jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;manage boolean;old public.zp_workspace_requests;w public.zp_work_items;rid uuid;target uuid;k text;title text;detail text;category text;priority text;st timestamptz;due timestamptz;next_state text;key_text text;outcome jsonb;begin
 if p_action in ('profile_save','professional_referral_issue','professional_referral_attach') then m:=public.zp_actor(p_access,p_site);else m:=public.zp_business_actor(p_access,p_site);end if;
 manage:=m.role_code in ('promoteur','manager');
 if p_request is null or p_payload is null or jsonb_typeof(p_payload)<>'object' or length(p_payload::text)>4000 then raise exception 'INVALID_INPUT';end if;
 -- Lock per site before replay check; profile is additionally serialized per member.
 perform 1 from public.zp_sites where id=p_site and org_id=m.org_id for update;
 if p_action in ('profile_save','professional_referral_issue','professional_referral_attach') then perform 1 from public.zp_members where id=m.id for update;end if;
 select * into old from public.zp_workspace_requests where member_id=m.id and request_id=p_request;
 if old.request_id is not null then if (old.site_id,old.action,old.payload) is distinct from (p_site,p_action,p_payload) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return old.outcome;end if;
 if p_action in ('professional_referral_issue','professional_referral_attach') then
 if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 perform pg_advisory_xact_lock(932571,1);
 perform 1 from public.zp_organizations where id=m.org_id and active for update;if not found then raise exception 'DENIED';end if;
 if p_action='professional_referral_issue' then
 if p_payload<>'{}'::jsonb then raise exception 'INVALID_INPUT';end if;
 insert into public.zp_professional_referral_codes(org_id,code,issued_by) values(m.org_id,'ZPR-'||upper(replace(gen_random_uuid()::text,'-','')),m.id) on conflict(org_id) do nothing;rid:=m.org_id;
 else
 key_text:=p_payload->>'code';if key_text is null or key_text!~'^ZPR-[A-F0-9]{32}$' or p_payload<>jsonb_build_object('code',key_text) then raise exception 'INVALID_INPUT';end if;
 select c.org_id into target from public.zp_professional_referral_codes c join public.zp_organizations o on o.id=c.org_id and o.active where c.code=key_text;
 if target is null or target=m.org_id then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_referral_links where referred_org=m.org_id and referrer_org=target) then rid:=m.org_id;
 else
 if exists(select 1 from public.zp_referral_links where referred_org=m.org_id) or exists(select 1 from public.zp_subscription_intents where org_id=m.org_id and status='confirmed') then raise exception 'DENIED';end if;
 if exists(with recursive ancestors(org_id) as (select target union select r.referrer_org from public.zp_referral_links r join ancestors a on r.referred_org=a.org_id) select 1 from ancestors where org_id=m.org_id) then raise exception 'DENIED';end if;
 insert into public.zp_referral_links(referred_org,referrer_org) values(m.org_id,target);rid:=m.org_id;
 end if;end if;
 elsif p_action='profile_save' then
 title:=trim(coalesce(p_payload->>'display_name',''));detail:=trim(coalesce(p_payload->>'phone',''));k:=p_payload->>'language';
 if length(title) not between 1 and 120 or (detail<>'' and detail!~'^[0-9]{9,15}$') or k is null or k not in ('fr','en') then raise exception 'INVALID_INPUT';end if;
 insert into public.zp_profile_details(org_id,member_id,display_name,phone,language) values(m.org_id,m.id,title,detail,k) on conflict(member_id) do update set display_name=excluded.display_name,phone=excluded.phone,language=excluded.language,updated_at=now();rid:=m.id;
 elsif p_action='team_save' then
 if not manage then raise exception 'DENIED';end if;
 target:=(p_payload->>'member_id')::uuid;title:=trim(coalesce(p_payload->>'job_title',''));detail:=trim(coalesce(p_payload->>'skills',''));
 if not exists(select 1 from public.zp_site_scopes s join public.zp_members u on u.id=s.member_id and u.org_id=s.org_id where s.site_id=p_site and s.org_id=m.org_id and s.member_id=target and u.active and not u.reset_pending) then raise exception 'DENIED';end if;
 if length(title) not between 1 and 120 or length(detail)>500 then raise exception 'INVALID_INPUT';end if;
 insert into public.zp_team_details(org_id,site_id,member_id,job_title,skills) values(m.org_id,p_site,target,title,detail) on conflict(site_id,member_id) do update set job_title=excluded.job_title,skills=excluded.skills,updated_at=now();rid:=target;
 elsif p_action='work_create' then
 k:=p_payload->>'kind';title:=trim(coalesce(p_payload->>'title',''));detail:=trim(coalesce(p_payload->>'detail',''));category:=trim(coalesce(p_payload->>'category',''));priority:=p_payload->>'priority';
 if k is null or k not in ('ticket','shift','objective','training','incident') or length(title) not between 1 and 160 or length(detail) not between 1 and 1000 or length(category) not between 1 and 80 or priority is null or priority not in ('normal','urgent') then raise exception 'INVALID_INPUT';end if;
 if k<>'ticket' and not manage then raise exception 'DENIED';end if;
 target:=nullif(p_payload->>'assignee_id','')::uuid;st:=nullif(p_payload->>'starts_at','')::timestamptz;due:=nullif(p_payload->>'due_at','')::timestamptz;
 if target is not null and (not manage or not exists(select 1 from public.zp_site_scopes s join public.zp_members u on u.id=s.member_id and u.org_id=s.org_id where s.site_id=p_site and s.org_id=m.org_id and s.member_id=target and u.active and not u.reset_pending)) then raise exception 'DENIED';end if;
 if k<>'ticket' and target is null then raise exception 'INVALID_INPUT';end if;
 if k='shift' then
 perform 1 from public.zp_members where id=target and org_id=m.org_id for update;
 if st is null or due is null or due-st<interval '1 minute' or due-st>interval '24 hours' then raise exception 'INVALID_INPUT';end if;
 if exists(select 1 from public.zp_work_items x where x.org_id=m.org_id and x.assignee_id=target and x.kind='shift' and x.state<>'cancelled' and x.starts_at<due and x.due_at>st) then raise exception 'SHIFT_OVERLAP';end if;
 elsif st is not null or (k<>'ticket' and due is null) then raise exception 'INVALID_INPUT';end if;
 insert into public.zp_work_items(org_id,site_id,author_id,assignee_id,kind,title,detail,category,priority,starts_at,due_at) values(m.org_id,p_site,m.id,target,k,title,detail,category,priority,st,due) returning id into rid;
 elsif p_action='work_claim' then
 if not manage then raise exception 'DENIED';end if;
 target:=(p_payload->>'work_id')::uuid;select * into w from public.zp_work_items wi where wi.id=target and wi.org_id=m.org_id and wi.site_id=p_site and wi.kind='ticket' for update;
 if w.id is null then raise exception 'DENIED';end if;
 if w.state not in ('open','in_progress') or w.assignee_id is not null then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_work_items set assignee_id=m.id,state='in_progress',updated_at=clock_timestamp() where id=w.id;rid:=w.id;
 elsif p_action in ('work_reply','work_state') then
 target:=(p_payload->>'work_id')::uuid;select * into w from public.zp_work_items where id=target and org_id=m.org_id and site_id=p_site for update;
 if w.id is null or (not manage and m.id<>w.author_id and m.id is distinct from w.assignee_id) then raise exception 'DENIED';end if;
 if p_action='work_reply' then
 detail:=trim(coalesce(p_payload->>'body',''));if length(detail) not between 1 and 1000 or w.state in ('done','cancelled') then raise exception 'INVALID_TRANSITION';end if;
 insert into public.zp_work_messages(work_id,org_id,site_id,member_id,body) values(w.id,m.org_id,p_site,m.id,detail) returning id into rid;
 else
 if not manage then raise exception 'DENIED';end if;
 next_state:=p_payload->>'state';
 if (p_payload->>'expected_state') is distinct from w.state or next_state is null or not ((w.state='open' and next_state in ('in_progress','cancelled')) or (w.state='in_progress' and next_state in ('done','cancelled'))) then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_work_items set state=next_state,updated_at=clock_timestamp() where id=w.id;rid:=w.id;
 end if;
 elsif p_action='support_forward' then
 if p_payload->'consent' is distinct from 'true'::jsonb or (p_payload - array['work_id','consent'])<>'{}'::jsonb then raise exception 'INVALID_INPUT';end if;
 target:=(p_payload->>'work_id')::uuid;
 select * into w from public.zp_work_items where id=target and org_id=m.org_id and site_id=p_site and kind='ticket' and author_id=m.id for update;
 if w.id is null or w.state not in ('open','in_progress') then raise exception 'DENIED';end if;
 insert into public.zp_central_support_outbox(work_id,org_id,site_id,member_id,request_id,payload)
 values(w.id,m.org_id,p_site,m.id,p_request,jsonb_build_object('app','zipple','kind','ticket','ticket_id',w.id,'requester_id',m.id,'org_id',m.org_id,'site_id',p_site,'category',w.category,'subject',w.title,'description',w.detail)) on conflict(work_id) do nothing;
 select id into rid from public.zp_central_support_outbox where work_id=w.id and org_id=m.org_id and site_id=p_site and member_id=m.id;
 elsif p_action='inbox_preferences' then
 if jsonb_typeof(p_payload->'push_enabled') is distinct from 'boolean' or not (p_payload ? 'quiet_start' and p_payload ? 'quiet_end') or (p_payload - array['push_enabled','quiet_start','quiet_end'])<>'{}'::jsonb then raise exception 'INVALID_INPUT';end if;
 title:=p_payload->>'quiet_start';detail:=p_payload->>'quiet_end';
 if (title is null)<>(detail is null) or (title is not null and (title!~'^([01][0-9]|2[0-3]):[0-5][0-9]$' or detail!~'^([01][0-9]|2[0-3]):[0-5][0-9]$' or title=detail)) then raise exception 'INVALID_INPUT';end if;
 insert into public.zp_inbox_preferences(org_id,site_id,member_id,push_enabled,quiet_start,quiet_end) values(m.org_id,p_site,m.id,(p_payload->>'push_enabled')::boolean,title::time,detail::time)
 on conflict(member_id,site_id) do update set push_enabled=excluded.push_enabled,quiet_start=excluded.quiet_start,quiet_end=excluded.quiet_end,updated_at=clock_timestamp();rid:=m.id;
 elsif p_action='inbox_archive' then
 key_text:=p_payload->>'event_key';
 if jsonb_typeof(p_payload->'archived') is distinct from 'boolean' or (p_payload - array['event_key','archived'])<>'{}'::jsonb or key_text is null then raise exception 'INVALID_INPUT';end if;
 if not exists(select 1 from jsonb_array_elements(public.zp_workspace_inbox(p_access,p_site)) q where q->>'event_key'=key_text) then raise exception 'DENIED';end if;
 insert into public.zp_inbox_archives(org_id,site_id,member_id,event_key,archived) values(m.org_id,p_site,m.id,key_text,(p_payload->>'archived')::boolean)
 on conflict(member_id,site_id,event_key) do update set archived=excluded.archived,updated_at=clock_timestamp();rid:=m.id;
 elsif p_action='inbox_read' then
 key_text:=p_payload->>'event_key';if not exists(select 1 from jsonb_array_elements(public.zp_workspace_inbox(p_access,p_site)) q where q->>'event_key'=key_text) then raise exception 'DENIED';end if;
 insert into public.zp_inbox_reads(org_id,site_id,member_id,event_key) values(m.org_id,p_site,m.id,key_text) on conflict do nothing;
 else raise exception 'INVALID_INPUT';end if;
 outcome:=jsonb_build_object('id',rid,'confirmed',true);
 insert into public.zp_workspace_requests(member_id,org_id,site_id,request_id,action,payload,outcome) values(m.id,m.org_id,p_site,p_request,p_action,p_payload,outcome);return outcome;
end $f$;
do $g$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_workspace_inbox','zp_workspace_snapshot','zp_workspace_write') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $g$;

-- Source docs/apps/zipple/n2-n5/bulk4-commerce.sql
-- Explicit commercial policy, opaque referral identifiers, verified sales and append-only reward reversal.
-- NAXA Services v5 referral principles adapted to ZIPPLE's confirmed receipts and optional CRM links.

create table public.zp_loyalty_policies(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,version integer not null check(version>0),
 step_xaf int not null check(step_xaf>0),points_per_step int not null check(points_per_step between 0 and 10000),
 referrer_points int not null check(referrer_points between 0 and 1000000),new_customer_points int not null check(new_customer_points between 0 and 1000000),
 enabled boolean not null,reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default clock_timestamp(),
 unique(site_id,version),foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_loyalty_codes(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,customer_id uuid not null,created_at timestamptz not null default now(),revoked_at timestamptz,
 foreign key(customer_id,org_id) references public.zp_customers(id,org_id));
create unique index zp_loyalty_one_active_code on public.zp_loyalty_codes(customer_id) where revoked_at is null;
create table public.zp_loyalty_referrals(
 org_id uuid not null,site_id uuid not null,referred_id uuid primary key,referrer_id uuid not null,code_id uuid not null references public.zp_loyalty_codes(id),member_id uuid not null,created_at timestamptz not null default clock_timestamp(),
 check(referred_id<>referrer_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(referred_id,org_id) references public.zp_customers(id,org_id),foreign key(referrer_id,org_id) references public.zp_customers(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_loyalty_awards(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,receipt_id uuid not null,beneficiary_id uuid not null,policy_id uuid not null references public.zp_loyalty_policies(id),
 kind text not null check(kind in ('purchase','referrer','referred')),points bigint not null check(points>0),created_at timestamptz not null default now(),
 unique(receipt_id,kind),foreign key(receipt_id,org_id,site_id) references public.zp_cash_receipts(id,org_id,site_id),foreign key(beneficiary_id,org_id) references public.zp_customers(id,org_id));
create table public.zp_loyalty_reversals(
 award_id uuid primary key references public.zp_loyalty_awards(id),reason text not null check(reason in ('refund','credit_note','return')),created_at timestamptz not null default now());
-- The customer card is a distinct, opaque identifier. It is never a login or a referral code.
alter table public.zp_customer_order_links alter column member_id drop not null;
alter table public.zp_customer_order_links add column guest_id uuid;
alter table public.zp_customer_order_links add foreign key(guest_id,org_id,site_id) references public.zp_guest_sessions(id,org_id,site_id);
alter table public.zp_customer_order_links add check((member_id is null)<>(guest_id is null));
alter table public.zp_loyalty_referrals alter column member_id drop not null;
alter table public.zp_loyalty_referrals add column guest_id uuid;
alter table public.zp_loyalty_referrals add foreign key(guest_id,org_id,site_id) references public.zp_guest_sessions(id,org_id,site_id);
alter table public.zp_loyalty_referrals add check((member_id is null)<>(guest_id is null));
create table public.zp_loyalty_cards(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,customer_id uuid not null,member_id uuid not null,created_at timestamptz not null default clock_timestamp(),revoked_at timestamptz,
 foreign key(customer_id,org_id) references public.zp_customers(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create unique index zp_loyalty_one_active_card on public.zp_loyalty_cards(customer_id) where revoked_at is null;
create table public.zp_loyalty_benefits(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,label text not null check(length(label) between 1 and 120),
 points int not null check(points between 1 and 1000000),enabled boolean not null,reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default clock_timestamp(),
 foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_loyalty_redemptions(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,customer_id uuid not null,receipt_id uuid not null unique,benefit_id uuid not null references public.zp_loyalty_benefits(id),
 member_id uuid not null,points int not null check(points>0),proof text not null check(length(proof) between 5 and 500),created_at timestamptz not null default clock_timestamp(),
 foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(customer_id,org_id) references public.zp_customers(id,org_id),foreign key(receipt_id,org_id,site_id) references public.zp_cash_receipts(id,org_id,site_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_loyalty_redemption_reviews(
 redemption_id uuid primary key references public.zp_loyalty_redemptions(id),reason text not null,created_at timestamptz not null default clock_timestamp());
create table public.zp_loyalty_redemption_restores(
 redemption_id uuid primary key references public.zp_loyalty_redemptions(id),member_id uuid not null references public.zp_members(id),reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default clock_timestamp());
do $g$ declare n text;begin foreach n in array array['zp_loyalty_cards','zp_loyalty_benefits','zp_loyalty_redemptions','zp_loyalty_redemption_reviews','zp_loyalty_redemption_restores','zp_loyalty_policies','zp_loyalty_codes','zp_loyalty_referrals','zp_loyalty_awards','zp_loyalty_reversals'] loop
 execute format('alter table public.%I enable row level security',n);execute format('revoke all on public.%I from public,anon,authenticated',n);execute format('grant select,insert on public.%I to service_role',n);end loop;end $g$;
grant update(revoked_at) on public.zp_loyalty_codes,public.zp_loyalty_cards to service_role;
create function public.zp_loyalty_eligible(p_receipt uuid) returns boolean language sql stable security invoker set search_path=pg_catalog,public as $f$
 select exists(select 1 from public.zp_cash_receipts r join public.zp_orders o on o.id=r.order_id where r.id=p_receipt and o.status='served' and r.amount_xaf>0
 and (r.method<>'credit' or exists(select 1 from public.zp_credit_sales s where s.receipt_id=r.id and s.balance_xaf=0 and s.paid_xaf=s.amount_xaf and s.credit_note_xaf=0 and s.refunded_xaf=0))
 and not exists(select 1 from public.zp_cash_outflows x where x.kind='refund' and x.source_id=r.id)
 and not exists(select 1 from public.zp_sale_returns x where x.receipt_id=r.id)
 and not exists(select 1 from public.zp_credit_notes n join public.zp_credit_sales s on s.id=n.sale_id where s.receipt_id=r.id));
$f$;
create function public.zp_loyalty_reverse() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare receipt uuid;why text;begin
 if tg_table_name='zp_cash_outflows' then if new.kind<>'refund' then return new;end if;receipt:=new.source_id;why:='refund';
 elsif tg_table_name='zp_credit_notes' then select receipt_id into receipt from public.zp_credit_sales where id=new.sale_id;why:='credit_note';
 else receipt:=new.receipt_id;why:='return';end if;
 perform 1 from public.zp_organizations where id=new.org_id for update;
 insert into public.zp_loyalty_redemption_reviews(redemption_id,reason) select id,why from public.zp_loyalty_redemptions where receipt_id=receipt on conflict do nothing;
 insert into public.zp_loyalty_reversals(award_id,reason) select id,why from public.zp_loyalty_awards where receipt_id=receipt on conflict do nothing;return new;
end $f$;
create trigger zp_loyalty_refund_reverse after insert on public.zp_cash_outflows for each row execute function public.zp_loyalty_reverse();
create trigger zp_loyalty_credit_reverse after insert on public.zp_credit_notes for each row execute function public.zp_loyalty_reverse();
create trigger zp_loyalty_return_reverse after insert on public.zp_sale_returns for each row execute function public.zp_loyalty_reverse();
create function public.zp_loyalty_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;begin m:=public.zp_erp_actor(p_access,p_site);
 return jsonb_build_object('can_configure',m.role_code='promoteur',
 'policy',(select to_jsonb(p) from public.zp_loyalty_policies p where p.org_id=m.org_id and p.site_id=p_site order by p.version desc limit 1),
 'customers',coalesce((select jsonb_agg(to_jsonb(x) order by x.label) from (select c.id,c.display_name label,(select id from public.zp_loyalty_cards k where k.customer_id=c.id and k.revoked_at is null) card,(select id from public.zp_loyalty_codes k where k.customer_id=c.id and k.revoked_at is null) code,coalesce((select sum(a.points) from public.zp_loyalty_awards a where a.beneficiary_id=c.id and a.org_id=m.org_id and not exists(select 1 from public.zp_loyalty_reversals z where z.award_id=a.id)),0)::text earned_points,(coalesce((select sum(a.points) from public.zp_loyalty_awards a where a.beneficiary_id=c.id and a.org_id=m.org_id and not exists(select 1 from public.zp_loyalty_reversals z where z.award_id=a.id)),0)-coalesce((select sum(r.points) from public.zp_loyalty_redemptions r where r.customer_id=c.id and r.org_id=m.org_id and not exists(select 1 from public.zp_loyalty_redemption_restores z where z.redemption_id=r.id)),0))::text points from public.zp_customers c where c.org_id=m.org_id order by c.display_name limit 300)x),'[]'),
 'receipts',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select r.id,r.amount_xaf,r.created_at,c.display_name label from public.zp_cash_receipts r join public.zp_customer_order_links l on l.order_id=r.order_id join public.zp_customers c on c.id=l.customer_id where r.org_id=m.org_id and r.site_id=p_site and public.zp_loyalty_eligible(r.id) and not exists(select 1 from public.zp_loyalty_awards a where a.receipt_id=r.id) order by r.created_at desc limit 200)x),'[]'),
 'referrals',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select q.referred_id id,q.created_at,c.display_name label,p.display_name referrer,exists(select 1 from public.zp_loyalty_awards a join public.zp_customer_order_links l on l.order_id=(select order_id from public.zp_cash_receipts where id=a.receipt_id) where a.org_id=m.org_id and l.customer_id=q.referred_id and a.kind in ('referrer','referred') and not exists(select 1 from public.zp_loyalty_reversals z where z.award_id=a.id)) qualified from public.zp_loyalty_referrals q join public.zp_customers c on c.id=q.referred_id join public.zp_customers p on p.id=q.referrer_id where q.org_id=m.org_id order by q.created_at desc limit 200)x),'[]'),
 'benefits',coalesce((select jsonb_agg(to_jsonb(q) order by q.label) from (select distinct on (label) id,label,points,enabled from public.zp_loyalty_benefits where org_id=m.org_id and site_id=p_site order by label,created_at desc,id desc limit 200)q),'[]'),
 'redeemable_receipts',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select r.id,r.amount_xaf,r.created_at,l.customer_id,c.display_name label from public.zp_cash_receipts r join public.zp_customer_order_links l on l.order_id=r.order_id join public.zp_customers c on c.id=l.customer_id where r.org_id=m.org_id and r.site_id=p_site and public.zp_loyalty_eligible(r.id) and not exists(select 1 from public.zp_loyalty_redemptions z where z.receipt_id=r.id) order by r.created_at desc limit 200)q),'[]'),
 'redemptions',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select z.id,z.points,z.created_at,c.display_name label,b.label benefit,z.proof,v.reason review_reason,y.reason restore_reason from public.zp_loyalty_redemptions z join public.zp_customers c on c.id=z.customer_id join public.zp_loyalty_benefits b on b.id=z.benefit_id left join public.zp_loyalty_redemption_reviews v on v.redemption_id=z.id left join public.zp_loyalty_redemption_restores y on y.redemption_id=z.id where z.org_id=m.org_id and z.site_id=p_site order by z.created_at desc limit 200)q),'[]'),
 'awards',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select a.id,a.kind,a.points::text points,a.created_at,c.display_name label,z.reason reversal from public.zp_loyalty_awards a join public.zp_customers c on c.id=a.beneficiary_id left join public.zp_loyalty_reversals z on z.award_id=a.id where a.org_id=m.org_id and a.site_id=p_site order by a.created_at desc limit 200)x),'[]'));
end $f$;
create function public.zp_loyalty_write(p_access text,p_site uuid,p_action text,p_request uuid,p_payload jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;old public.zp_workspace_requests;pol public.zp_loyalty_policies;code public.zp_loyalty_codes;ref public.zp_loyalty_referrals;r public.zp_cash_receipts;cid uuid;rid uuid;first_receipt uuid;v int;step int;pts int;bonus int;newpts int;why text;enabled boolean;outcome jsonb;earned bigint;benefit public.zp_loyalty_benefits;redemption public.zp_loyalty_redemptions;label_text text;available bigint;historical bigint;spent bigint;begin
 m:=public.zp_erp_actor(p_access,p_site);
 if p_request is null or p_payload is null or jsonb_typeof(p_payload)<>'object' or length(p_payload::text)>4000 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 perform 1 from public.zp_organizations where id=m.org_id for update;
 select * into old from public.zp_workspace_requests where member_id=m.id and request_id=p_request;
 if old.request_id is not null then if (old.site_id,old.action,old.payload) is distinct from (p_site,'loyalty:'||p_action,p_payload) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return old.outcome;end if;
 select * into pol from public.zp_loyalty_policies where org_id=m.org_id and site_id=p_site order by version desc limit 1;
 if p_action='configure' then
 if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 v:=(p_payload->>'expected_version')::int;step:=(p_payload->>'step_xaf')::int;pts:=(p_payload->>'points_per_step')::int;bonus:=(p_payload->>'referrer_points')::int;newpts:=(p_payload->>'new_customer_points')::int;why:=trim(coalesce(p_payload->>'reason',''));enabled:=(p_payload->>'enabled')::boolean;
 if v is distinct from coalesce(pol.version,0) then raise exception 'STALE_LOYALTY_POLICY';end if;
 if step is null or step<1 or pts is null or pts not between 0 and 10000 or bonus is null or bonus not between 0 and 1000000 or newpts is null or newpts not between 0 and 1000000 or enabled is null or length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 insert into public.zp_loyalty_policies(org_id,site_id,member_id,version,step_xaf,points_per_step,referrer_points,new_customer_points,enabled,reason) values(m.org_id,p_site,m.id,v+1,step,pts,bonus,newpts,enabled,why) returning id into rid;
 elsif p_action='benefit_configure' then
 if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 label_text:=trim(coalesce(p_payload->>'label',''));pts:=(p_payload->>'points')::int;enabled:=(p_payload->>'enabled')::boolean;why:=trim(coalesce(p_payload->>'reason',''));
 if length(label_text) not between 1 and 120 or pts is null or pts not between 1 and 1000000 or enabled is null or length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 insert into public.zp_loyalty_benefits(org_id,site_id,member_id,label,points,enabled,reason) values(m.org_id,p_site,m.id,label_text,pts,enabled,why) returning id into rid;
 elsif p_action='redeem' then
 if pol.enabled is distinct from true then raise exception 'LOYALTY_DISABLED';end if;
 select * into benefit from public.zp_loyalty_benefits where id=(p_payload->>'benefit_id')::uuid and org_id=m.org_id and site_id=p_site;
 if benefit.id is null or not benefit.enabled or benefit.id is distinct from (select id from public.zp_loyalty_benefits z where z.org_id=m.org_id and z.site_id=p_site and z.label=benefit.label order by z.created_at desc,z.id desc limit 1) then raise exception 'STALE_LOYALTY_BENEFIT';end if;
 select * into r from public.zp_cash_receipts where id=(p_payload->>'receipt_id')::uuid and org_id=m.org_id and site_id=p_site;
 if r.id is null or not public.zp_loyalty_eligible(r.id) then raise exception 'DENIED';end if;
 select customer_id into cid from public.zp_customer_order_links where order_id=r.order_id and org_id=m.org_id and site_id=p_site;
 if cid is null then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_loyalty_redemptions z where z.receipt_id=r.id) then raise exception 'REWARD_ALREADY_USED';end if;
 why:=trim(coalesce(p_payload->>'proof',''));if length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 select coalesce(sum(a.points),0),coalesce(sum(a.points) filter(where a.created_at<r.created_at),0) into available,historical from public.zp_loyalty_awards a where a.org_id=m.org_id and a.beneficiary_id=cid and not exists(select 1 from public.zp_loyalty_reversals z where z.award_id=a.id);
 select coalesce(sum(z.points),0) into spent from public.zp_loyalty_redemptions z where z.org_id=m.org_id and z.customer_id=cid and not exists(select 1 from public.zp_loyalty_redemption_restores v where v.redemption_id=z.id);
 if least(available,historical)-spent<benefit.points then raise exception 'INSUFFICIENT_LOYALTY_POINTS';end if;
 insert into public.zp_loyalty_redemptions(org_id,site_id,customer_id,receipt_id,benefit_id,member_id,points,proof) values(m.org_id,p_site,cid,r.id,benefit.id,m.id,benefit.points,why) returning id into rid;
 elsif p_action='restore' then
 if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 select * into redemption from public.zp_loyalty_redemptions where id=(p_payload->>'redemption_id')::uuid and org_id=m.org_id and site_id=p_site;
 why:=trim(coalesce(p_payload->>'reason',''));
 if redemption.id is null or length(why) not between 5 and 500 or not exists(select 1 from public.zp_loyalty_redemption_reviews v where v.redemption_id=redemption.id) then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_loyalty_redemption_restores v where v.redemption_id=redemption.id) then raise exception 'INVALID_TRANSITION';end if;
 insert into public.zp_loyalty_redemption_restores(redemption_id,member_id,reason) values(redemption.id,m.id,why);rid:=redemption.id;
 elsif p_action in ('issue_card','revoke_card') then
 cid:=(p_payload->>'customer_id')::uuid;
 if not exists(select 1 from public.zp_customers where id=cid and org_id=m.org_id) then raise exception 'DENIED';end if;
 if p_action='issue_card' then
 select id into rid from public.zp_loyalty_cards where customer_id=cid and revoked_at is null;
 if rid is null then insert into public.zp_loyalty_cards(org_id,customer_id,member_id) values(m.org_id,cid,m.id) returning id into rid;end if;
 else
 if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 update public.zp_loyalty_cards set revoked_at=clock_timestamp() where customer_id=cid and revoked_at is null returning id into rid;
 end if;
 elsif p_action in ('issue_code','revoke_code','apply_code') then
 cid:=(p_payload->>'customer_id')::uuid;if not exists(select 1 from public.zp_customers where id=cid and org_id=m.org_id) then raise exception 'DENIED';end if;
 if p_action='issue_code' then
 select id into rid from public.zp_loyalty_codes where customer_id=cid and revoked_at is null;
 if rid is null then insert into public.zp_loyalty_codes(org_id,customer_id) values(m.org_id,cid) returning id into rid;end if;
 elsif p_action='revoke_code' then
 if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 update public.zp_loyalty_codes set revoked_at=now() where customer_id=cid and revoked_at is null returning id into rid;
 else
 if pol.enabled is distinct from true then raise exception 'LOYALTY_DISABLED';end if;
 select * into code from public.zp_loyalty_codes where id=(p_payload->>'code')::uuid and org_id=m.org_id and revoked_at is null;
 if code.id is null or code.customer_id=cid then raise exception 'INVALID_REFERRAL';end if;
 if exists(select 1 from public.zp_loyalty_referrals where referred_id=cid) or exists(select 1 from public.zp_customer_order_links l join public.zp_cash_receipts r0 on r0.order_id=l.order_id where l.customer_id=cid and public.zp_loyalty_eligible(r0.id)) then raise exception 'INVALID_REFERRAL';end if;
 if exists(with recursive ancestors(id) as (select code.customer_id union select x.referrer_id from public.zp_loyalty_referrals x join ancestors a on a.id=x.referred_id where x.org_id=m.org_id) select 1 from ancestors where id=cid) then raise exception 'INVALID_REFERRAL';end if;
 insert into public.zp_loyalty_referrals(org_id,site_id,referred_id,referrer_id,code_id,member_id) values(m.org_id,p_site,cid,code.customer_id,code.id,m.id);rid:=cid;
 end if;
 elsif p_action='claim_receipt' then
 select * into r from public.zp_cash_receipts where id=(p_payload->>'receipt_id')::uuid and org_id=m.org_id and site_id=p_site;if r.id is null then raise exception 'DENIED';end if;
 select customer_id into cid from public.zp_customer_order_links where order_id=r.order_id and org_id=m.org_id and site_id=p_site;
 if cid is null or not public.zp_loyalty_eligible(r.id) then raise exception 'INVALID_REFERRAL';end if;
 select * into pol from public.zp_loyalty_policies where org_id=m.org_id and site_id=p_site and created_at<=r.created_at order by version desc limit 1;
 if pol.enabled is distinct from true then raise exception 'LOYALTY_DISABLED';end if;
 earned:=(r.amount_xaf::bigint/pol.step_xaf::bigint)*pol.points_per_step::bigint;
 if earned>0 then insert into public.zp_loyalty_awards(org_id,site_id,receipt_id,beneficiary_id,policy_id,kind,points) values(m.org_id,p_site,r.id,cid,pol.id,'purchase',earned) on conflict(receipt_id,kind) do nothing;end if;
 select r0.id into first_receipt from public.zp_cash_receipts r0 join public.zp_customer_order_links l on l.order_id=r0.order_id where l.org_id=m.org_id and l.customer_id=cid and public.zp_loyalty_eligible(r0.id) order by r0.created_at,r0.id limit 1;
 select * into ref from public.zp_loyalty_referrals where referred_id=cid and org_id=m.org_id and created_at<=r.created_at;
 if ref.referred_id is not null and first_receipt=r.id and not exists(select 1 from public.zp_loyalty_awards a join public.zp_customer_order_links l on l.order_id=(select order_id from public.zp_cash_receipts where id=a.receipt_id) where l.customer_id=cid and a.org_id=m.org_id and a.kind in ('referrer','referred') and a.receipt_id<>r.id) then
 if pol.referrer_points>0 then insert into public.zp_loyalty_awards(org_id,site_id,receipt_id,beneficiary_id,policy_id,kind,points) values(m.org_id,p_site,r.id,ref.referrer_id,pol.id,'referrer',pol.referrer_points) on conflict(receipt_id,kind) do nothing;end if;
 if pol.new_customer_points>0 then insert into public.zp_loyalty_awards(org_id,site_id,receipt_id,beneficiary_id,policy_id,kind,points) values(m.org_id,p_site,r.id,cid,pol.id,'referred',pol.new_customer_points) on conflict(receipt_id,kind) do nothing;end if;
 end if;rid:=r.id;
 else raise exception 'INVALID_INPUT';end if;
 outcome:=jsonb_build_object('id',rid,'confirmed',true);
 insert into public.zp_workspace_requests(member_id,org_id,site_id,request_id,action,payload,outcome) values(m.id,m.org_id,p_site,p_request,'loyalty:'||p_action,p_payload,outcome);return outcome;
end $f$;
create function public.zp_guest_loyalty_guard(p_guest_hash text) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare g public.zp_guest_sessions;begin
 select x.* into g from public.zp_guest_sessions x join public.zp_table_sessions t on t.id=x.table_session_id join public.zp_sites s on s.id=x.site_id join public.zp_organizations o on o.id=x.org_id where x.token_hash=p_guest_hash and x.expires_at>now() and t.closed_at is null and s.active and o.active;
 if g.id is null or public.zp_operational_plan(g.org_id) is null then return false;end if;
 return public.zp_rate_limit('zipple:guest-loyalty:'||g.id::text);
end $f$;
create function public.zp_guest_loyalty_attach(p_guest_hash text,p_order uuid,p_card uuid,p_referral uuid) returns boolean language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare g public.zp_guest_sessions;o public.zp_orders;card public.zp_loyalty_cards;code public.zp_loyalty_codes;old uuid;existing public.zp_loyalty_referrals;begin
 select x.* into g from public.zp_guest_sessions x join public.zp_table_sessions t on t.id=x.table_session_id join public.zp_sites s on s.id=x.site_id join public.zp_organizations z on z.id=x.org_id where x.token_hash=p_guest_hash and x.expires_at>now() and t.closed_at is null and s.active and z.active;
 if g.id is null or public.zp_operational_plan(g.org_id) is null then raise exception 'DENIED';end if;
 perform 1 from public.zp_site_modes where site_id=g.site_id and org_id=g.org_id for update;
 perform 1 from public.zp_organizations where id=g.org_id for update;
 select * into o from public.zp_orders where id=p_order and guest_id=g.id and org_id=g.org_id and site_id=g.site_id and table_session_id=g.table_session_id and status<>'cancelled' for update;
 if o.id is null or not exists(select 1 from public.zp_table_sessions where id=g.table_session_id and closed_at is null) then raise exception 'DENIED';end if;
 select * into card from public.zp_loyalty_cards where id=p_card and org_id=g.org_id and revoked_at is null;
 if card.id is null or not coalesce((select enabled from public.zp_loyalty_policies where org_id=g.org_id and site_id=g.site_id order by version desc limit 1),false) then raise exception 'DENIED';end if;
 select customer_id into old from public.zp_customer_order_links where order_id=o.id;
 if old is not null and old<>card.customer_id then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_cash_receipts where order_id=o.id) then
 if old=card.customer_id and p_referral is null then return true;end if;raise exception 'DENIED';end if;
 if p_referral is not null then
 select * into code from public.zp_loyalty_codes where id=p_referral and org_id=g.org_id and revoked_at is null;
 if code.id is null or code.customer_id=card.customer_id then raise exception 'DENIED';end if;
 select * into existing from public.zp_loyalty_referrals where referred_id=card.customer_id and org_id=g.org_id;
 if existing.referred_id is not null and existing.code_id<>code.id then raise exception 'DENIED';end if;
 if existing.referred_id is null then
 if exists(select 1 from public.zp_customer_order_links l join public.zp_cash_receipts r on r.order_id=l.order_id where l.customer_id=card.customer_id and public.zp_loyalty_eligible(r.id)) then raise exception 'DENIED';end if;
 if exists(with recursive ancestors(id) as (select code.customer_id union select x.referrer_id from public.zp_loyalty_referrals x join ancestors a on a.id=x.referred_id where x.org_id=g.org_id) select 1 from ancestors where id=card.customer_id) then raise exception 'DENIED';end if;
 insert into public.zp_loyalty_referrals(org_id,site_id,referred_id,referrer_id,code_id,guest_id) values(g.org_id,g.site_id,card.customer_id,code.customer_id,code.id,g.id);
 end if;end if;
 if old is null then insert into public.zp_customer_order_links(order_id,org_id,site_id,customer_id,guest_id) values(o.id,g.org_id,g.site_id,card.customer_id,g.id);end if;
 return true;
end $f$;
revoke all on function public.zp_guest_loyalty_guard(text),public.zp_guest_loyalty_attach(text,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.zp_guest_loyalty_guard(text),public.zp_guest_loyalty_attach(text,uuid,uuid,uuid) to service_role;
-- Operational delivery preparation. No channel activation before a verified payment and fee contract.
create table public.zp_delivery_zones(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,label text not null check(length(label) between 1 and 120),
 instructions text not null check(length(instructions) between 1 and 500),fee_xaf int not null check(fee_xaf>=0),active boolean not null default true,created_at timestamptz not null default now(),
 unique(site_id,label),foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_delivery_couriers(
 org_id uuid not null,site_id uuid not null,member_id uuid not null,configured_by uuid not null,active boolean not null default true,updated_at timestamptz not null default now(),
 primary key(site_id,member_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(configured_by,org_id) references public.zp_members(id,org_id));
create table public.zp_partner_link_requests(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,
 partner text not null check(partner in ('naxa_security','naxa_hotel','grillad')),external_reference text not null check(length(external_reference) between 4 and 160),reason text not null check(length(reason) between 5 and 500),
 state text not null default 'requested' check(state in ('requested','cancelled')),created_at timestamptz not null default now(),
 foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create unique index zp_partner_one_pending on public.zp_partner_link_requests(site_id,partner) where state='requested';
do $g$ declare n text;begin foreach n in array array['zp_delivery_zones','zp_delivery_couriers','zp_partner_link_requests'] loop execute format('alter table public.%I enable row level security',n);execute format('revoke all on public.%I from public,anon,authenticated',n);execute format('grant select,insert,update on public.%I to service_role',n);end loop;end $g$;
-- Internal delivery rehearsal only: no public ordering, customer location, actual dispatch or payment.
create table public.zp_delivery_missions(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,zone_id uuid not null references public.zp_delivery_zones(id),created_by uuid not null,courier_id uuid,
 location_lat numeric(6,3),location_lng numeric(6,3),location_at timestamptz,check((location_lat is null)=(location_lng is null) and (location_lat is null)=(location_at is null)),check(location_lat between -90 and 90),check(location_lng between -180 and 180),
 incident_code text check(incident_code in ('client_absent','client_injoignable','adresse_introuvable','incident_route','commande_endommagee','autre')),incident_at timestamptz,incident_resolved_at timestamptz,
 check((incident_code is null)=(incident_at is null)),check(incident_resolved_at is null or incident_at is not null),
 order_id uuid unique,foreign key(order_id,org_id,site_id) references public.zp_orders(id,org_id,site_id),cash_declared_at timestamptz,cash_declared_xaf bigint,check((cash_declared_at is null)=(cash_declared_xaf is null)),check(cash_declared_xaf is null or (order_id is not null and cash_declared_xaf=subtotal_xaf)),check(order_id is null or fee_xaf=0),
 reference text not null check(reference~'^[A-Za-z0-9_-]{4,80}$'),zone_label text not null,subtotal_xaf bigint not null check(subtotal_xaf between 1 and 2147483647),fee_xaf int not null check(fee_xaf>=0),total_xaf bigint generated always as (subtotal_xaf+fee_xaf) stored check(total_xaf<=2147483647),
 state text not null default 'draft' check(state in ('draft','preparing','ready','assigned','accepted','picked_up','en_route','handed_over','closed','cancelled')),created_at timestamptz not null default clock_timestamp(),updated_at timestamptz not null default clock_timestamp(),
 unique(site_id,reference),unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(created_by,org_id) references public.zp_members(id,org_id),foreign key(courier_id,org_id) references public.zp_members(id,org_id));
create table public.zp_delivery_mission_events(
 id uuid primary key default gen_random_uuid(),mission_id uuid not null,org_id uuid not null,site_id uuid not null,actor_id uuid not null,
 event text not null,from_state text,to_state text not null,courier_id uuid,reason text not null default '',created_at timestamptz not null default clock_timestamp(),
 foreign key(mission_id,org_id,site_id) references public.zp_delivery_missions(id,org_id,site_id),foreign key(actor_id,org_id) references public.zp_members(id,org_id));
-- NAXA 20261106170000_livreur_stock_preparation_gate: publish offers only when ready.
-- ZIPPLE rehearsal boundary remains explicit until actual order/stock preparation is wired.
create table public.zp_delivery_mission_offers(
 mission_id uuid not null,org_id uuid not null,site_id uuid not null,courier_id uuid not null,
 state text not null default 'offered' check(state in ('offered','accepted','withdrawn')),
 created_at timestamptz not null default clock_timestamp(),decided_at timestamptz,
 primary key(mission_id,courier_id),
 foreign key(mission_id,org_id,site_id) references public.zp_delivery_missions(id,org_id,site_id),
 foreign key(courier_id,org_id) references public.zp_members(id,org_id),
 check((state='offered')=(decided_at is null)));
create unique index zp_delivery_mission_offer_winner on public.zp_delivery_mission_offers(mission_id) where state='accepted';
alter table public.zp_delivery_mission_offers enable row level security;
revoke all on public.zp_delivery_mission_offers from public,anon,authenticated;
grant select,insert,update on public.zp_delivery_mission_offers to service_role;
alter table public.zp_delivery_missions enable row level security;alter table public.zp_delivery_mission_events enable row level security;
revoke all on public.zp_delivery_missions,public.zp_delivery_mission_events from public,anon,authenticated;
grant select,insert,update on public.zp_delivery_missions to service_role;
grant select,insert on public.zp_delivery_mission_events to service_role;
-- Isolated public delivery request pilot. No confirmed commercial order, stock reservation or payment.
alter table public.zp_delivery_zones add column centre_lat double precision check(centre_lat between -90 and 90),add column centre_lng double precision check(centre_lng between -180 and 180),add column radius_m int check(radius_m between 100 and 20000),add column public_qr_hash text unique check(public_qr_hash~'^[0-9a-f]{64}$'),add check(public_qr_hash is null or (centre_lat is not null and centre_lng is not null and radius_m is not null));
create table public.zp_delivery_public_sessions(
 id uuid primary key default gen_random_uuid(),zone_id uuid not null references public.zp_delivery_zones(id),org_id uuid not null,site_id uuid not null,token_hash text not null unique check(token_hash~'^[0-9a-f]{64}$'),qr_hash text not null,created_at timestamptz not null default clock_timestamp(),expires_at timestamptz not null,foreign key(site_id,org_id) references public.zp_sites(id,org_id));
create index zp_delivery_public_sessions_zone_time on public.zp_delivery_public_sessions(zone_id,created_at);
create table public.zp_delivery_public_requests(
 id uuid primary key default gen_random_uuid(),session_id uuid not null references public.zp_delivery_public_sessions(id),org_id uuid not null,site_id uuid not null,zone_id uuid not null references public.zp_delivery_zones(id),request_id uuid not null,body jsonb not null,requested_lines jsonb not null check(jsonb_typeof(requested_lines)='array'),commercial_lines jsonb not null,subtotal_xaf bigint not null check(subtotal_xaf>0),fee_xaf int not null check(fee_xaf>=0),total_xaf bigint generated always as (subtotal_xaf+fee_xaf) stored check(total_xaf<=2147483647),location_method text not null check(location_method in ('gps','manual')),created_at timestamptz not null default clock_timestamp(),expires_at timestamptz not null,mission_id uuid unique,received_at timestamptz,signature_sha256 text check(signature_sha256~'^[0-9a-f]{64}$'),signature_strokes jsonb,check((signature_sha256 is null)=(signature_strokes is null)),check(signature_sha256 is null or received_at is not null),declined_at timestamptz,declined_by uuid,decline_reason text check(decline_reason in ('unavailable','capacity','other')),check((declined_at is null)=(declined_by is null) and (declined_at is null)=(decline_reason is null)),check(declined_at is null or mission_id is null),foreign key(declined_by,org_id) references public.zp_members(id,org_id),
 unique(session_id,request_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(mission_id,org_id,site_id) references public.zp_delivery_missions(id,org_id,site_id));
alter table public.zp_delivery_public_sessions enable row level security;
alter table public.zp_delivery_public_requests enable row level security;
revoke all on public.zp_delivery_public_sessions,public.zp_delivery_public_requests from public,anon,authenticated;
grant select,insert,update on public.zp_delivery_public_sessions,public.zp_delivery_public_requests to service_role;
-- Delivery service fiscal policy, independent of article stock and article VAT.
create table public.zp_delivery_fee_tax_rules(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,
 version int not null check(version>0),category text not null check(length(category) between 1 and 80),
 rate_bps int not null check(rate_bps between 0 and 10000),valid_from date not null,
 validation_reference text not null check(length(validation_reference) between 5 and 200),
 created_at timestamptz not null default clock_timestamp(),unique(site_id,version),
 foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
alter table public.zp_delivery_fee_tax_rules enable row level security;
revoke all on public.zp_delivery_fee_tax_rules from public,anon,authenticated;
grant select,insert on public.zp_delivery_fee_tax_rules to service_role;
create function public.zp_delivery_fee_preview(p_org uuid,p_site uuid,p_subtotal bigint,p_fee bigint) returns jsonb
 language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare rule public.zp_delivery_fee_tax_rules;fee_tax bigint;begin
 if p_subtotal is null or p_subtotal<=0 or p_fee is null or p_fee<0 or p_fee>2147483647 or p_subtotal>2147483647-p_fee then raise exception 'INVALID_INPUT';end if;
 select * into rule from public.zp_delivery_fee_tax_rules where org_id=p_org and site_id=p_site and valid_from<=(now() at time zone 'Africa/Douala')::date order by valid_from desc,version desc limit 1;
 if p_fee=0 then fee_tax:=0;elsif rule.id is not null then fee_tax:=round(p_fee::numeric*rule.rate_bps/(10000+rule.rate_bps))::bigint;end if;
 return jsonb_build_object('articles_xaf',p_subtotal,'fee_gross_xaf',p_fee,'total_xaf',p_subtotal+p_fee,'fee_tax_xaf',fee_tax,'fee_net_xaf',p_fee-fee_tax,'rule_id',rule.id,'rule_version',rule.version,'category',rule.category,'rate_bps',rule.rate_bps,'classified',p_fee=0 or rule.id is not null,'commercial_enabled',p_fee=0);
end $f$;
revoke all on function public.zp_delivery_fee_preview(uuid,uuid,bigint,bigint) from public,anon,authenticated;
grant execute on function public.zp_delivery_fee_preview(uuid,uuid,bigint,bigint) to service_role;
-- NAXA 20261113190429 / 20261113191614: immutable payment intent, dual SMS, global anti-replay.
-- Candidate internal contract ONLY: no gateway action, no untrusted payer/merchant ingestion, no cash receipt.
create table public.zp_delivery_payment_intents(
 id uuid primary key default gen_random_uuid(),mission_id uuid not null unique,org_id uuid not null,site_id uuid not null,
 channel text not null check(channel in ('mtn_momo','orange_money')),expected_xaf bigint not null check(expected_xaf between 1 and 2147483647),
 merchant_phone text not null check(merchant_phone~'^[0-9]{8,15}$'),merchant_code text not null check(merchant_code~'^[0-9]{6}$'),
 created_at timestamptz not null default clock_timestamp(),expires_at timestamptz not null,
 check(expires_at>created_at),foreign key(mission_id,org_id,site_id) references public.zp_delivery_missions(id,org_id,site_id));
create table public.zp_delivery_payment_evidence(
 id uuid primary key default gen_random_uuid(),intent_id uuid not null references public.zp_delivery_payment_intents(id),
 source text not null check(source in ('shared_sms','sms_receiver')),channel text not null check(channel in ('mtn_momo','orange_money')),
 reference text not null check(reference~'^[A-Z0-9]{5,120}$'),amount_xaf bigint not null check(amount_xaf between 1 and 2147483647),
 sms_sha256 text not null unique check(sms_sha256~'^[0-9a-f]{64}$'),payer_tail text check(payer_tail~'^[0-9]{9}$'),
 merchant_tail text check(merchant_tail~'^[0-9]{9}$'),check((source='shared_sms' and (payer_tail is not null or merchant_tail is not null)) or (source='sms_receiver' and payer_tail is not null and merchant_tail is not null)),occurred_at timestamptz not null,received_at timestamptz not null default clock_timestamp(),
 unique(intent_id,source));
create table public.zp_delivery_payment_confirmations(
 id uuid primary key default gen_random_uuid(),intent_id uuid not null unique references public.zp_delivery_payment_intents(id),
 channel text not null,reference text not null,amount_xaf bigint not null,payer_evidence uuid not null unique references public.zp_delivery_payment_evidence(id),
 merchant_evidence uuid not null unique references public.zp_delivery_payment_evidence(id),confirmed_at timestamptz not null default clock_timestamp(),
 unique(channel,reference),check(payer_evidence<>merchant_evidence));
alter table public.zp_delivery_payment_intents enable row level security;
alter table public.zp_delivery_payment_evidence enable row level security;
alter table public.zp_delivery_payment_confirmations enable row level security;
revoke all on public.zp_delivery_payment_intents,public.zp_delivery_payment_evidence,public.zp_delivery_payment_confirmations from public,anon,authenticated;
grant select,insert on public.zp_delivery_payment_intents,public.zp_delivery_payment_evidence,public.zp_delivery_payment_confirmations to service_role;
create function public.zp_delivery_match_sms_candidate(p_intent uuid) returns jsonb
 language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare i public.zp_delivery_payment_intents;q public.zp_delivery_missions;p public.zp_delivery_payment_evidence;v public.zp_delivery_payment_evidence;c public.zp_delivery_payment_confirmations;begin
 perform pg_advisory_xact_lock(hashtextextended(p_intent::text,0));
 select * into i from public.zp_delivery_payment_intents where id=p_intent;if i.id is null then raise exception 'DENIED';end if;
 select * into c from public.zp_delivery_payment_confirmations where intent_id=i.id;
 if c.id is not null then return jsonb_build_object('status','financially_confirmed_waiting_pos','confirmation_id',c.id,'amount_xaf',c.amount_xaf);end if;
 select * into q from public.zp_delivery_missions where id=i.mission_id and org_id=i.org_id and site_id=i.site_id for update;
 if q.id is null or q.order_id is null or q.state not in ('draft','preparing','ready','assigned','accepted','picked_up','en_route','handed_over') or q.cash_declared_at is not null or q.total_xaf<>i.expected_xaf or i.expires_at<=clock_timestamp() or exists(select 1 from public.zp_cash_receipts where order_id=q.order_id) then return jsonb_build_object('status','manual_review','reason','intent_not_eligible');end if;
 select * into p from public.zp_delivery_payment_evidence where intent_id=i.id and source='shared_sms';
 select * into v from public.zp_delivery_payment_evidence where intent_id=i.id and source='sms_receiver';
 if p.id is null then return jsonb_build_object('status','waiting_for_payer_declaration');end if;
 if v.id is null then return jsonb_build_object('status','waiting_for_merchant_sms');end if;
 if p.channel<>i.channel or v.channel<>i.channel or p.reference<>v.reference or p.amount_xaf<>i.expected_xaf or v.amount_xaf<>i.expected_xaf or p.sms_sha256=v.sms_sha256 or (p.payer_tail is not null and p.payer_tail is distinct from v.payer_tail) or (p.merchant_tail is not null and p.merchant_tail is distinct from right(i.merchant_phone,9)) or v.merchant_tail is distinct from right(i.merchant_phone,9) or length(i.merchant_phone)<9 or abs(extract(epoch from (p.occurred_at-v.occurred_at)))>86400 or p.occurred_at<i.created_at-interval '5 minutes' or v.occurred_at<i.created_at-interval '5 minutes' or p.occurred_at>i.expires_at or v.occurred_at>i.expires_at or p.occurred_at>clock_timestamp()+interval '5 minutes' or v.occurred_at>clock_timestamp()+interval '5 minutes' then return jsonb_build_object('status','manual_review','reason','proof_mismatch');end if;
 -- Unique global operator/reference and evidence constraints also resolve concurrent duplicate attempts.
 insert into public.zp_delivery_payment_confirmations(intent_id,channel,reference,amount_xaf,payer_evidence,merchant_evidence) values(i.id,i.channel,p.reference,i.expected_xaf,p.id,v.id) on conflict(channel,reference) do nothing returning * into c;
 if c.id is null then return jsonb_build_object('status','manual_review','reason','reference_already_confirmed');end if;
 return jsonb_build_object('status','financially_confirmed_waiting_pos','confirmation_id',c.id,'amount_xaf',c.amount_xaf);
end $f$;
revoke all on function public.zp_delivery_match_sms_candidate(uuid) from public,anon,authenticated;
grant execute on function public.zp_delivery_match_sms_candidate(uuid) to service_role;
-- NAXA receiver transport: device registration is internal, never granted to a cashier/client.
create table public.zp_delivery_sms_devices(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,
 channel text not null check(channel in ('mtn_momo','orange_money')),merchant_phone text not null check(merchant_phone~'^[0-9]{9,15}$'),
 merchant_code text not null check(merchant_code~'^[0-9]{6}$'),token_hash text not null unique check(token_hash~'^[0-9a-f]{64}$'),
 created_at timestamptz not null default clock_timestamp(),expires_at timestamptz not null,revoked_at timestamptz,
 check(expires_at>created_at),foreign key(site_id,org_id) references public.zp_sites(id,org_id));
create table public.zp_delivery_sms_inbox(
 id uuid primary key default gen_random_uuid(),device_id uuid not null references public.zp_delivery_sms_devices(id),
 org_id uuid not null,site_id uuid not null,channel text not null check(channel in ('mtn_momo','orange_money')),
 reference text not null check(reference~'^[A-Z0-9]{5,120}$'),amount_xaf bigint not null check(amount_xaf between 1 and 2147483647),
 sms_sha256 text not null unique check(sms_sha256~'^[0-9a-f]{64}$'),payer_tail text not null check(payer_tail~'^[0-9]{9}$'),
 merchant_tail text not null check(merchant_tail~'^[0-9]{9}$'),provider_occurred_at timestamptz,received_at timestamptz not null default clock_timestamp(),
 foreign key(site_id,org_id) references public.zp_sites(id,org_id));
create index zp_delivery_sms_inbox_match on public.zp_delivery_sms_inbox(org_id,site_id,channel,reference);
alter table public.zp_delivery_sms_devices enable row level security;
alter table public.zp_delivery_sms_inbox enable row level security;
revoke all on public.zp_delivery_sms_devices,public.zp_delivery_sms_inbox from public,anon,authenticated;
grant select,insert,update on public.zp_delivery_sms_devices to service_role;
grant select,insert on public.zp_delivery_sms_inbox to service_role;
alter table public.zp_delivery_payment_evidence add column inbox_id uuid unique references public.zp_delivery_sms_inbox(id),add column guest_declared boolean not null default false,add check(inbox_id is null or source='sms_receiver'),add check(not guest_declared or source='shared_sms');
-- One eligible payer declaration and one eligible credit event; ambiguous matches never auto-confirm.
create function public.zp_delivery_attach_received_sms(p_intent uuid) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare i public.zp_delivery_payment_intents;p public.zp_delivery_payment_evidence;v public.zp_delivery_sms_inbox;existing public.zp_delivery_payment_evidence;n int;begin
 perform pg_advisory_xact_lock(hashtextextended(p_intent::text,0));
 select * into i from public.zp_delivery_payment_intents where id=p_intent;if i.id is null then raise exception 'DENIED';end if;
 select * into p from public.zp_delivery_payment_evidence where intent_id=i.id and source='shared_sms';
 if p.id is null then return jsonb_build_object('status','waiting_for_payer_declaration');end if;
 if exists(select 1 from public.zp_delivery_payment_intents j join public.zp_delivery_payment_evidence ep on ep.intent_id=j.id and ep.source='shared_sms' where j.id<>i.id and j.org_id=i.org_id and j.site_id=i.site_id and j.channel=i.channel and j.merchant_phone=i.merchant_phone and j.merchant_code=i.merchant_code and j.expires_at>clock_timestamp() and ep.reference=p.reference) then return jsonb_build_object('status','manual_review','reason','ambiguous_payer_declaration');end if;
 select * into existing from public.zp_delivery_payment_evidence where intent_id=i.id and source='sms_receiver';
 if existing.id is not null then return public.zp_delivery_match_sms_candidate(i.id);end if;
 select count(*) into n from public.zp_delivery_sms_inbox x where x.org_id=i.org_id and x.site_id=i.site_id and x.channel=i.channel and x.reference=p.reference and x.merchant_tail=right(i.merchant_phone,9) and x.received_at between i.created_at-interval '5 minutes' and i.expires_at and exists(select 1 from public.zp_delivery_sms_devices d where d.id=x.device_id and d.org_id=i.org_id and d.site_id=i.site_id and d.channel=i.channel and d.merchant_phone=i.merchant_phone and d.merchant_code=i.merchant_code);
 if n=0 then return jsonb_build_object('status','waiting_for_merchant_sms');elsif n<>1 then return jsonb_build_object('status','manual_review','reason','ambiguous_merchant_sms');end if;
 select * into v from public.zp_delivery_sms_inbox x where x.org_id=i.org_id and x.site_id=i.site_id and x.channel=i.channel and x.reference=p.reference and x.merchant_tail=right(i.merchant_phone,9) and x.received_at between i.created_at-interval '5 minutes' and i.expires_at and exists(select 1 from public.zp_delivery_sms_devices d where d.id=x.device_id and d.org_id=i.org_id and d.site_id=i.site_id and d.channel=i.channel and d.merchant_phone=i.merchant_phone and d.merchant_code=i.merchant_code);
 if v.amount_xaf<>i.expected_xaf or (p.payer_tail is not null and v.payer_tail is distinct from p.payer_tail) or v.sms_sha256=p.sms_sha256 then return jsonb_build_object('status','manual_review','reason','proof_mismatch');end if;
 insert into public.zp_delivery_payment_evidence(intent_id,source,channel,reference,amount_xaf,sms_sha256,payer_tail,merchant_tail,occurred_at,inbox_id) values(i.id,'sms_receiver',v.channel,v.reference,v.amount_xaf,v.sms_sha256,v.payer_tail,v.merchant_tail,coalesce(v.provider_occurred_at,v.received_at),v.id) on conflict do nothing;
 if not found then return jsonb_build_object('status','manual_review','reason','evidence_already_used');end if;
 return public.zp_delivery_match_sms_candidate(i.id);
end $f$;
create function public.zp_delivery_receive_sms(p_device_hash text,p_channel text,p_reference text,p_amount bigint,p_sms_hash text,p_payer_tail text,p_merchant_tail text,p_provider_at timestamptz) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare d public.zp_delivery_sms_devices;v public.zp_delivery_sms_inbox;candidate uuid;n int;begin
 select * into d from public.zp_delivery_sms_devices where token_hash=p_device_hash and channel=p_channel and revoked_at is null and expires_at>clock_timestamp() for update;
 if d.id is null or not exists(select 1 from public.zp_sites s join public.zp_organizations o on o.id=s.org_id where s.id=d.site_id and s.org_id=d.org_id and s.active and o.active) then raise exception 'DENIED';end if;
 if p_reference is null or p_reference!~'^[A-Z0-9]{5,120}$' or p_amount is null or p_amount not between 1 and 2147483647 or p_sms_hash is null or p_sms_hash!~'^[0-9a-f]{64}$' or p_payer_tail is null or p_payer_tail!~'^[0-9]{9}$' or (p_merchant_tail is not null and p_merchant_tail is distinct from right(d.merchant_phone,9)) or p_provider_at>clock_timestamp()+interval '5 minutes' or p_provider_at<clock_timestamp()-interval '48 hours' then raise exception 'INVALID_INPUT';end if;
 select * into v from public.zp_delivery_sms_inbox where sms_sha256=p_sms_hash;
 if v.id is not null then if (v.device_id,v.channel,v.reference,v.amount_xaf,v.payer_tail,v.provider_occurred_at) is distinct from (d.id,p_channel,p_reference,p_amount,p_payer_tail,p_provider_at) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 else
 if (select count(*) from public.zp_delivery_sms_inbox x where x.device_id=d.id and x.received_at>clock_timestamp()-interval '1 minute')>=60 then raise exception 'DENIED';end if;
 insert into public.zp_delivery_sms_inbox(device_id,org_id,site_id,channel,reference,amount_xaf,sms_sha256,payer_tail,merchant_tail,provider_occurred_at) values(d.id,d.org_id,d.site_id,d.channel,p_reference,p_amount,p_sms_hash,p_payer_tail,right(d.merchant_phone,9),p_provider_at) returning * into v;
 end if;
 -- Merchant can arrive before the payer: keep the normalized proof for the internal attach operation.
 select count(*),(array_agg(i.id))[1] into n,candidate from public.zp_delivery_payment_intents i join public.zp_delivery_payment_evidence p on p.intent_id=i.id and p.source='shared_sms' where i.org_id=d.org_id and i.site_id=d.site_id and i.channel=d.channel and i.merchant_phone=d.merchant_phone and i.merchant_code=d.merchant_code and i.expires_at>clock_timestamp() and p.reference=p_reference;
 if n=1 then perform public.zp_delivery_attach_received_sms(candidate);end if;
 -- Never return the customer, order, transaction details or matching status to the receiving device.
 return jsonb_build_object('status','received','evidence_id',v.id);
end $f$;
revoke all on function public.zp_delivery_attach_received_sms(uuid),public.zp_delivery_receive_sms(text,text,text,bigint,text,text,text,timestamptz) from public,anon,authenticated;
grant execute on function public.zp_delivery_attach_received_sms(uuid),public.zp_delivery_receive_sms(text,text,text,bigint,text,text,text,timestamptz) to service_role;
-- Guest payment intent and payer declaration: scope from opaque QR session, destination from enrolled device.
create function public.zp_delivery_guest_payment(p_guest_hash text,p_public_request uuid,p_action text,p_payload jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare g public.zp_delivery_public_sessions;r public.zp_delivery_public_requests;q public.zp_delivery_missions;d public.zp_delivery_sms_devices;i public.zp_delivery_payment_intents;p public.zp_delivery_payment_evidence;channel_code text;provider_at timestamptz;ref text;amt bigint;payer text;merchant text;proof_hash text;outcome jsonb;n int;begin
 select s.* into g from public.zp_delivery_public_sessions s join public.zp_sites si on si.id=s.site_id and si.org_id=s.org_id join public.zp_organizations o on o.id=s.org_id where s.token_hash=p_guest_hash and s.expires_at>clock_timestamp() and si.active and o.active;
 if g.id is null then raise exception 'DENIED';end if;
 select * into r from public.zp_delivery_public_requests where id=p_public_request and session_id=g.id and org_id=g.org_id and site_id=g.site_id;
 if r.id is null or r.mission_id is null then raise exception 'DENIED';end if;
 -- Serialize all settlement changes for this site before looking at the mission.
 perform 1 from public.zp_site_modes where org_id=g.org_id and site_id=g.site_id and space='restaurant' for update;if not found then raise exception 'DENIED';end if;
 select * into q from public.zp_delivery_missions where id=r.mission_id and org_id=g.org_id and site_id=g.site_id for update;
 if q.id is null or q.order_id is null or q.state in ('cancelled','closed') or q.cash_declared_at is not null or public.zp_operational_plan(g.org_id) is null or exists(select 1 from public.zp_cash_receipts where order_id=q.order_id) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 select * into i from public.zp_delivery_payment_intents where mission_id=q.id;
 if p_action='options' then
 return jsonb_build_object('channels',coalesce((select jsonb_agg(x.channel) from (select channel from public.zp_delivery_sms_devices where org_id=g.org_id and site_id=g.site_id and revoked_at is null and expires_at>clock_timestamp() group by channel having count(distinct (merchant_phone,merchant_code))=1)x),'[]'::jsonb),'intent',case when i.id is null then null else jsonb_build_object('id',i.id,'channel',i.channel,'amount_xaf',i.expected_xaf,'merchant_code',i.merchant_code,'expires_at',i.expires_at) end);
 elsif p_action='intent' then
 channel_code:=p_payload->>'channel';if channel_code is null or channel_code not in ('mtn_momo','orange_money') then raise exception 'INVALID_INPUT';end if;
 if i.id is null then
 select count(distinct (merchant_phone,merchant_code)) into n from public.zp_delivery_sms_devices where org_id=g.org_id and site_id=g.site_id and channel=channel_code and revoked_at is null and expires_at>clock_timestamp();
 if n<>1 then raise exception 'DENIED';end if;
 select * into d from public.zp_delivery_sms_devices where org_id=g.org_id and site_id=g.site_id and channel=channel_code and revoked_at is null and expires_at>clock_timestamp() order by expires_at desc limit 1;
 insert into public.zp_delivery_payment_intents(mission_id,org_id,site_id,channel,expected_xaf,merchant_phone,merchant_code,expires_at) values(q.id,g.org_id,g.site_id,channel_code,q.total_xaf,d.merchant_phone,d.merchant_code,least(g.expires_at,d.expires_at,clock_timestamp()+interval '24 hours')) returning * into i;
 elsif i.channel<>channel_code or i.expires_at<=clock_timestamp() then raise exception 'INVALID_TRANSITION';end if;
 return jsonb_build_object('id',i.id,'channel',i.channel,'amount_xaf',i.expected_xaf,'merchant_code',i.merchant_code,'expires_at',i.expires_at);
 elsif p_action='declare' then
 if i.id is null or i.id is distinct from (p_payload->>'intent_id')::uuid or i.expires_at<=clock_timestamp() or i.channel is distinct from p_payload->>'channel' then raise exception 'DENIED';end if;
 if not exists(select 1 from public.zp_delivery_sms_devices d0 where d0.org_id=i.org_id and d0.site_id=i.site_id and d0.channel=i.channel and d0.merchant_phone=i.merchant_phone and d0.merchant_code=i.merchant_code and d0.revoked_at is null and d0.expires_at>clock_timestamp()) then raise exception 'DENIED';end if;
 ref:=p_payload->>'reference';amt:=(p_payload->>'amount')::bigint;payer:=p_payload->>'payer_tail';merchant:=p_payload->>'merchant_tail';proof_hash:=p_payload->>'sms_hash';provider_at:=(p_payload->>'occurred_at')::timestamptz;
 if ref is null or ref!~'^[A-Z0-9]{5,120}$' or amt is distinct from i.expected_xaf or proof_hash is null or proof_hash!~'^[0-9a-f]{64}$' or (i.channel='orange_money' and (payer is null or payer!~'^[0-9]{9}$')) or (i.channel='mtn_momo' and (merchant is distinct from right(i.merchant_phone,9) or provider_at is null)) or (merchant is not null and merchant is distinct from right(i.merchant_phone,9)) or provider_at>clock_timestamp()+interval '5 minutes' or provider_at<i.created_at-interval '5 minutes' then raise exception 'INVALID_INPUT';end if;
 select * into p from public.zp_delivery_payment_evidence where intent_id=i.id and source='shared_sms';
 if p.id is not null then if (p.reference,p.amount_xaf,p.sms_sha256,p.payer_tail,p.merchant_tail) is distinct from (ref,amt,proof_hash,payer,merchant) then raise exception 'IDEMPOTENCY_CONFLICT';end if;
 else insert into public.zp_delivery_payment_evidence(intent_id,source,channel,reference,amount_xaf,sms_sha256,payer_tail,merchant_tail,occurred_at,guest_declared) values(i.id,'shared_sms',i.channel,ref,amt,proof_hash,payer,merchant,coalesce(provider_at,clock_timestamp()),true) on conflict do nothing;if not found then raise exception 'IDEMPOTENCY_CONFLICT';end if;end if;
 -- Do not wait for another SMS: caller can poll read/status, receiver can also attach.
 return jsonb_build_object('status','declaration_received','intent_id',i.id);
 elsif p_action='status' then
 if i.id is null then return jsonb_build_object('status','not_paid');end if;
 return jsonb_build_object('status',case when exists(select 1 from public.zp_delivery_payment_confirmations c where c.intent_id=i.id) then 'financially_confirmed_waiting_pos' when exists(select 1 from public.zp_delivery_payment_evidence p0 where p0.intent_id=i.id and p0.source='shared_sms') then 'waiting_for_merchant_sms' else 'waiting_for_payer_declaration' end);
 end if;
 raise exception 'INVALID_INPUT';
end $f$;
revoke all on function public.zp_delivery_guest_payment(text,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.zp_delivery_guest_payment(text,uuid,text,jsonb) to service_role;
-- Guest declaration is committed before calling the matcher (avoids site/mission vs intent lock inversion).
create function public.zp_delivery_guest_reconcile(p_guest_hash text,p_request uuid) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare i uuid;begin
 select pi.id into i from public.zp_delivery_public_sessions g join public.zp_delivery_public_requests r on r.session_id=g.id and r.org_id=g.org_id and r.site_id=g.site_id join public.zp_delivery_payment_intents pi on pi.mission_id=r.mission_id and pi.org_id=g.org_id and pi.site_id=g.site_id join public.zp_sites s on s.id=g.site_id and s.org_id=g.org_id join public.zp_organizations o on o.id=g.org_id where g.token_hash=p_guest_hash and g.expires_at>clock_timestamp() and r.id=p_request and s.active and o.active;
 if i is null then raise exception 'DENIED';end if;
 return public.zp_delivery_attach_received_sms(i);
end $f$;
revoke all on function public.zp_delivery_guest_reconcile(text,uuid) from public,anon,authenticated;
grant execute on function public.zp_delivery_guest_reconcile(text,uuid) to service_role;
-- Candidate commercial bridge: reuse existing sale/stock engine. No new settlement rail.
create function public.zp_delivery_order_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 if new.status='served' and old.status is distinct from new.status and exists(select 1 from public.zp_delivery_missions q where q.order_id=new.id and q.org_id=new.org_id and q.site_id=new.site_id and (q.state<>'handed_over' or (q.incident_at is not null and q.incident_resolved_at is null) or not exists(select 1 from public.zp_delivery_public_requests r where r.mission_id=q.id and r.org_id=q.org_id and r.site_id=q.site_id and r.received_at is not null))) then raise exception 'INVALID_TRANSITION';end if;
 return new;
end $f$;
create trigger zp_delivery_order_guard before update of status on public.zp_orders for each row execute function public.zp_delivery_order_guard();
create function public.zp_delivery_line_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
begin
 if new.state='served' and old.state is distinct from new.state and exists(select 1 from public.zp_delivery_missions q where q.order_id=new.order_id and q.org_id=new.org_id and q.site_id=new.site_id and (q.state<>'handed_over' or (q.incident_at is not null and q.incident_resolved_at is null) or not exists(select 1 from public.zp_delivery_public_requests r where r.mission_id=q.id and r.org_id=q.org_id and r.site_id=q.site_id and r.received_at is not null))) then raise exception 'INVALID_TRANSITION';end if;
 return new;
end $f$;
create trigger zp_delivery_line_guard before update of state on public.zp_order_lines for each row execute function public.zp_delivery_line_guard();
revoke all on function public.zp_delivery_line_guard() from public,anon,authenticated;
grant execute on function public.zp_delivery_line_guard() to service_role;
create function public.zp_delivery_cash_guard() returns trigger language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare q public.zp_delivery_missions;c public.zp_delivery_payment_confirmations;trusted boolean;begin
 select * into q from public.zp_delivery_missions where order_id=new.order_id and org_id=new.org_id and site_id=new.site_id;
 if q.id is null then return new;end if;
 if q.state<>'handed_over' or (q.incident_at is not null and q.incident_resolved_at is null) or not exists(select 1 from public.zp_delivery_public_requests r where r.mission_id=q.id and r.org_id=q.org_id and r.site_id=q.site_id and r.received_at is not null) or new.amount_xaf is distinct from q.total_xaf then raise exception 'SALE_NOT_SETTLEABLE';end if;
 select pc.* into c from public.zp_delivery_payment_intents i join public.zp_delivery_payment_confirmations pc on pc.intent_id=i.id where i.mission_id=q.id and i.org_id=q.org_id and i.site_id=q.site_id;
 if c.id is not null then
 select exists(select 1 from public.zp_delivery_payment_evidence e join public.zp_delivery_sms_inbox x on x.id=e.inbox_id where e.id=c.merchant_evidence and e.source='sms_receiver' and x.org_id=q.org_id and x.site_id=q.site_id) into trusted;
 if not trusted or q.cash_declared_at is not null or new.method is distinct from c.channel or new.reference is distinct from c.reference or new.amount_xaf is distinct from c.amount_xaf then raise exception 'SALE_NOT_SETTLEABLE';end if;
 elsif exists(select 1 from public.zp_delivery_payment_intents pi join public.zp_delivery_payment_evidence pe on pe.intent_id=pi.id where pi.mission_id=q.id and pe.guest_declared) or q.cash_declared_at is null or new.method is distinct from 'cash' or new.amount_xaf is distinct from q.cash_declared_xaf then raise exception 'SALE_NOT_SETTLEABLE';end if;
 return new;
end $f$;
create trigger zp_delivery_cash_guard before insert on public.zp_cash_receipts for each row execute function public.zp_delivery_cash_guard();
revoke all on function public.zp_delivery_order_guard(),public.zp_delivery_cash_guard() from public,anon,authenticated;
grant execute on function public.zp_delivery_order_guard(),public.zp_delivery_cash_guard() to service_role;

-- Haversine geofence from NAXA, conservative GPS uncertainty. Manual position is declared, not verified GPS.
create function public.zp_delivery_distance_m(a double precision,b double precision,c double precision,d double precision) returns double precision language sql immutable set search_path=pg_catalog as $f$
 select 12742000*asin(sqrt(least(1.0,greatest(0.0,power(sin(radians(c-a)/2),2)+cos(radians(a))*cos(radians(c))*power(sin(radians(d-b)/2),2)))));
$f$;
create function public.zp_delivery_public(p_action text,p_qr_hash text,p_guest_hash text,p_payload jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare z public.zp_delivery_zones;g public.zp_delivery_public_sessions;r public.zp_delivery_public_requests;req record;i public.zp_menu_items;sel jsonb;ln jsonb:='[]';components jsonb:='[]';total bigint:=0;latitude double precision;longitude double precision;accuracy double precision;method text;v_request_id uuid;body jsonb;outcome jsonb;ms text;linked_id uuid;payment_state text;last_position jsonb;begin
 if p_guest_hash is null or p_guest_hash!~'^[0-9a-f]{64}$' or jsonb_typeof(p_payload) is distinct from 'object' then raise exception 'INVALID_INPUT';end if;
 if p_action='open' then
 select dz.* into z from public.zp_delivery_zones dz join public.zp_site_modes sm on sm.site_id=dz.site_id and sm.org_id=dz.org_id join public.zp_sites si on si.id=dz.site_id and si.org_id=dz.org_id join public.zp_organizations o on o.id=dz.org_id where dz.public_qr_hash=p_qr_hash and dz.active and sm.space='restaurant' and si.active and o.active and public.zp_operational_plan(dz.org_id) is not null for update of dz;
 if z.id is null then raise exception 'DENIED';end if;
 if (select count(*) from public.zp_delivery_public_sessions ds where ds.zone_id=z.id and ds.created_at>now()-interval '1 minute')>=60 then raise exception 'DENIED';end if;
 insert into public.zp_delivery_public_sessions(zone_id,org_id,site_id,token_hash,qr_hash,expires_at) values(z.id,z.org_id,z.site_id,p_guest_hash,p_qr_hash,now()+interval '24 hours');
 return jsonb_build_object('zone_id',z.id,'zone_label',z.label,'site_name',(select name from public.zp_sites where id=z.site_id),'fee_xaf',z.fee_xaf,'menu',coalesce((select jsonb_agg(jsonb_build_object('id',mi.id,'name',mi.name,'price_xaf',public.zp_current_price(mi.id,'takeaway'),'groups',public.zp_formula_groups_view(mi.id,'takeaway'),'available',public.zp_sellable_channel_qty(mi.id,'takeaway')>0) order by mi.name) from public.zp_menu_items mi where mi.org_id=z.org_id and mi.site_id=z.site_id and public.zp_item_open(mi.id,'takeaway')),'[]'::jsonb));
 end if;
 select ds.* into g from public.zp_delivery_public_sessions ds join public.zp_sites si on si.id=ds.site_id and si.org_id=ds.org_id join public.zp_organizations o on o.id=ds.org_id where ds.token_hash=p_guest_hash and ds.expires_at>now() and si.active and o.active for update of ds;
 if g.id is null then raise exception 'DENIED';end if;
 select dz.* into z from public.zp_delivery_zones dz where dz.id=g.zone_id and dz.org_id=g.org_id and dz.site_id=g.site_id for share;
 if p_action='create' then
 if not z.active or z.public_qr_hash is distinct from g.qr_hash or not exists(select 1 from public.zp_site_modes sm where sm.site_id=g.site_id and sm.org_id=g.org_id and sm.space='restaurant') or public.zp_operational_plan(g.org_id) is null then raise exception 'DENIED';end if;
 v_request_id:=(p_payload->>'request_id')::uuid;method:=p_payload->>'location_method';latitude:=(p_payload->>'lat')::double precision;longitude:=(p_payload->>'lng')::double precision;accuracy:=(p_payload->>'accuracy_m')::double precision;
 if v_request_id is null or method is null or method not in ('gps','manual') or latitude is null or longitude is null or latitude not between -90 and 90 or longitude not between -180 and 180 or (method='gps' and (accuracy is null or accuracy not between 0 and 100)) or (method='manual' and accuracy is not null) then raise exception 'INVALID_INPUT';end if;
 -- Do not persist precise coordinates or raw contact information. Replay binds a digest of the exact submitted payload.
 body:=jsonb_build_object('digest',encode(sha256(convert_to(p_payload::text,'UTF8')),'hex'));
 select dr.* into r from public.zp_delivery_public_requests dr where dr.session_id=g.id and dr.request_id=v_request_id;
 if r.id is not null then if r.body<>body then raise exception 'IDEMPOTENCY_CONFLICT';end if;select case when dm.incident_at is not null and dm.incident_resolved_at is null then 'incident_review' else dm.state end,dm.order_id into ms,linked_id from public.zp_delivery_missions dm where dm.id=r.mission_id and dm.org_id=g.org_id and dm.site_id=g.site_id;select jsonb_build_object('lat',dm.location_lat,'lng',dm.location_lng,'at',dm.location_at) into last_position from public.zp_delivery_missions dm where dm.id=r.mission_id and dm.org_id=g.org_id and dm.site_id=g.site_id and dm.state in ('picked_up','en_route') and dm.location_at>clock_timestamp()-interval '15 minutes' and (dm.incident_at is null or dm.incident_resolved_at is not null);payment_state:=case when linked_id is not null and exists(select 1 from public.zp_cash_receipts cr where cr.order_id=linked_id and cr.org_id=g.org_id and cr.site_id=g.site_id and cr.method='cash' and cr.amount_xaf=r.total_xaf) then 'cash_confirmed' when linked_id is not null and exists(select 1 from public.zp_cash_receipts cr where cr.order_id=linked_id and cr.org_id=g.org_id and cr.site_id=g.site_id and cr.method in ('mtn_momo','orange_money') and cr.amount_xaf=r.total_xaf) then 'mobile_money_confirmed' when exists(select 1 from public.zp_delivery_payment_intents pi join public.zp_delivery_payment_confirmations pc on pc.intent_id=pi.id where pi.mission_id=r.mission_id and pi.org_id=g.org_id and pi.site_id=g.site_id) then 'financially_confirmed_waiting_pos' else 'not_paid' end;return jsonb_build_object('id',r.id,'subtotal_xaf',r.subtotal_xaf,'fee_xaf',r.fee_xaf,'total_xaf',r.total_xaf,'status',coalesce(ms,case when r.declined_at is not null then 'declined' when r.expires_at<now() then 'expired' else 'request_received' end),'received_at',r.received_at,'payment_status',payment_state,'commercial_order',linked_id is not null);end if;
 if public.zp_delivery_distance_m(latitude,longitude,z.centre_lat,z.centre_lng)+coalesce(accuracy,0)>z.radius_m then raise exception 'DELIVERY_OUTSIDE_ZONE';end if;
 if jsonb_typeof(p_payload->'lines') is distinct from 'array' or jsonb_array_length(p_payload->'lines') not between 1 and 50 then raise exception 'INVALID_LINES';end if;
 if (select count(*) from public.zp_delivery_public_requests dr where dr.session_id=g.id)>=10 then raise exception 'DENIED';end if;
 for req in select * from jsonb_to_recordset(p_payload->'lines') as x(item_id uuid,qty int,choices jsonb) loop
 select mi.* into i from public.zp_menu_items mi where mi.id=req.item_id and mi.org_id=g.org_id and mi.site_id=g.site_id;
 if i.id is null or req.qty is null or req.qty not between 1 and 1000 or public.zp_sellable_channel_qty(i.id,'takeaway')<req.qty then raise exception 'ITEM_UNAVAILABLE';end if;
 sel:=public.zp_resolve_selection(i.id,'takeaway',req.choices);total:=total+req.qty*(sel->>'price_xaf')::bigint;
 ln:=ln||jsonb_build_array(jsonb_build_object('item_id',i.id,'name',i.name,'qty',req.qty,'price_xaf',(sel->>'price_xaf')::bigint,'choices',sel->'choices'));
 components:=components||(select jsonb_agg(jsonb_build_object('item_id',c.item_id,'qty',c.qty::bigint*req.qty)) from jsonb_to_recordset(sel->'components') as c(item_id uuid,qty int));
 end loop;
 if exists(select 1 from (select c.item_id,sum(c.qty) qty from jsonb_to_recordset(components) as c(item_id uuid,qty bigint) group by c.item_id) x where public.zp_sellable_channel_qty(x.item_id,'takeaway')<x.qty) then raise exception 'ITEM_UNAVAILABLE';end if;
 if total<=0 or total+z.fee_xaf>2147483647 or total is distinct from (p_payload->>'expected_subtotal_xaf')::bigint or z.fee_xaf is distinct from (p_payload->>'expected_fee_xaf')::int then raise exception 'INVALID_PRICE_RULE';end if;
 insert into public.zp_delivery_public_requests(session_id,org_id,site_id,zone_id,request_id,body,requested_lines,commercial_lines,subtotal_xaf,fee_xaf,location_method,expires_at) values(g.id,g.org_id,g.site_id,z.id,v_request_id,body,p_payload->'lines',ln,total,z.fee_xaf,method,now()+interval '30 minutes') returning * into r;
 return jsonb_build_object('id',r.id,'subtotal_xaf',r.subtotal_xaf,'fee_xaf',r.fee_xaf,'total_xaf',r.total_xaf,'status','request_received','payment_status','not_paid');
 elsif p_action in ('read','confirm') then
 select dr.* into r from public.zp_delivery_public_requests dr where dr.id=(p_payload->>'order_id')::uuid and dr.session_id=g.id and dr.org_id=g.org_id and dr.site_id=g.site_id for update;
 if r.id is null then raise exception 'DENIED';end if;
 select case when dm.incident_at is not null and dm.incident_resolved_at is null then 'incident_review' else dm.state end,dm.order_id into ms,linked_id from public.zp_delivery_missions dm where dm.id=r.mission_id and dm.org_id=g.org_id and dm.site_id=g.site_id;select jsonb_build_object('lat',dm.location_lat,'lng',dm.location_lng,'at',dm.location_at) into last_position from public.zp_delivery_missions dm where dm.id=r.mission_id and dm.org_id=g.org_id and dm.site_id=g.site_id and dm.state in ('picked_up','en_route') and dm.location_at>clock_timestamp()-interval '15 minutes' and (dm.incident_at is null or dm.incident_resolved_at is not null);payment_state:=case when linked_id is not null and exists(select 1 from public.zp_cash_receipts cr where cr.order_id=linked_id and cr.org_id=g.org_id and cr.site_id=g.site_id and cr.method='cash' and cr.amount_xaf=r.total_xaf) then 'cash_confirmed' when linked_id is not null and exists(select 1 from public.zp_cash_receipts cr where cr.order_id=linked_id and cr.org_id=g.org_id and cr.site_id=g.site_id and cr.method in ('mtn_momo','orange_money') and cr.amount_xaf=r.total_xaf) then 'mobile_money_confirmed' when exists(select 1 from public.zp_delivery_payment_intents pi join public.zp_delivery_payment_confirmations pc on pc.intent_id=pi.id where pi.mission_id=r.mission_id and pi.org_id=g.org_id and pi.site_id=g.site_id) then 'financially_confirmed_waiting_pos' else 'not_paid' end;
 if p_action='confirm' then
 if r.received_at is null and ms is distinct from 'handed_over' then raise exception 'INVALID_TRANSITION';end if;
 if linked_id is not null and r.received_at is null then
 -- NAXA normalized stroke evidence, limited to the authenticated guest session.
 if p_payload->>'signature_consent' is distinct from 'true' or jsonb_typeof(p_payload->'signature') is distinct from 'array' then raise exception 'INVALID_INPUT';end if;
 if jsonb_array_length(p_payload->'signature') not between 1 and 12 or length((p_payload->'signature')::text)>12000 then raise exception 'INVALID_INPUT';end if;
 if exists(select 1 from jsonb_array_elements(p_payload->'signature') a(s) where jsonb_typeof(a.s) is distinct from 'array') then raise exception 'INVALID_INPUT';end if;
 if exists(select 1 from jsonb_array_elements(p_payload->'signature') a(s) where jsonb_array_length(a.s) not between 2 and 120) then raise exception 'INVALID_INPUT';end if;
 if exists(select 1 from jsonb_array_elements(p_payload->'signature') a(s) cross join lateral jsonb_array_elements(a.s) p(v) where jsonb_typeof(p.v) is distinct from 'object' or jsonb_typeof(p.v->'x') is distinct from 'number' or jsonb_typeof(p.v->'y') is distinct from 'number' or (p.v->>'x')::numeric not between 0 and 1 or (p.v->>'y')::numeric not between 0 and 1 or (p.v-'x'-'y')<>'{}'::jsonb) then raise exception 'INVALID_INPUT';end if;
 if not exists(select 1 from jsonb_array_elements(p_payload->'signature') a(s) cross join lateral jsonb_array_elements(a.s) p(v) where p.v is distinct from a.s->0) then raise exception 'INVALID_INPUT';end if;
 update public.zp_delivery_public_requests dr set received_at=clock_timestamp(),signature_strokes=p_payload->'signature',signature_sha256=encode(sha256(convert_to((p_payload->'signature')::text,'UTF8')),'hex') where dr.id=r.id returning * into r;
 elsif linked_id is not null and p_payload ? 'signature' and r.signature_sha256 is distinct from encode(sha256(convert_to((p_payload->'signature')::text,'UTF8')),'hex') then raise exception 'IDEMPOTENCY_CONFLICT';
 else update public.zp_delivery_public_requests dr set received_at=coalesce(dr.received_at,clock_timestamp()) where dr.id=r.id returning * into r;
 end if;
 end if;
 return jsonb_build_object('id',r.id,'commercial_lines',r.commercial_lines,'subtotal_xaf',r.subtotal_xaf,'fee_xaf',r.fee_xaf,'total_xaf',r.total_xaf,'status',coalesce(ms,case when r.declined_at is not null then 'declined' when r.expires_at<now() then 'expired' else 'request_received' end),'received_at',r.received_at,'payment_status',payment_state,'commercial_order',linked_id is not null,'signature_confirmed',r.signature_sha256 is not null,'last_position',last_position,'simulation',true);
 end if;raise exception 'INVALID_INPUT';
end $f$;
revoke all on function public.zp_delivery_public(text,text,text,jsonb),public.zp_delivery_distance_m(double precision,double precision,double precision,double precision) from public,anon,authenticated;
grant execute on function public.zp_delivery_public(text,text,text,jsonb),public.zp_delivery_distance_m(double precision,double precision,double precision,double precision) to service_role;
create function public.zp_connection_snapshot(p_access text,p_site uuid,p_page text) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;restaurant boolean;begin m:=public.zp_business_actor(p_access,p_site);
 if p_page='missions' then
 select space='restaurant' into restaurant from public.zp_site_modes where site_id=p_site and org_id=m.org_id;
 return jsonb_build_object('restaurant',coalesce(restaurant,false),'service_active',false,'can_configure',m.role_code='promoteur','can_courier',exists(select 1 from public.zp_delivery_couriers c where c.org_id=m.org_id and c.site_id=p_site and c.member_id=m.id and c.active),
 'zones',case when m.role_code='promoteur' and restaurant then coalesce((select jsonb_agg(jsonb_build_object('id',z.id,'label',z.label,'fee_xaf',z.fee_xaf) order by z.label) from public.zp_delivery_zones z where z.org_id=m.org_id and z.site_id=p_site and z.active),'[]') else '[]'::jsonb end,
 'couriers',case when m.role_code='promoteur' and restaurant then coalesce((select jsonb_agg(jsonb_build_object('id',u.id,'label',coalesce(p.display_name,u.login_id)) order by u.login_id) from public.zp_delivery_couriers c join public.zp_members u on u.id=c.member_id and u.org_id=c.org_id join public.zp_site_scopes sc on sc.member_id=u.id and sc.org_id=c.org_id and sc.site_id=c.site_id left join public.zp_profile_details p on p.member_id=u.id where c.org_id=m.org_id and c.site_id=p_site and c.active and u.active and not u.reset_pending),'[]') else '[]'::jsonb end,
 'offers',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (
 select q.id,q.reference,q.zone_label,q.total_xaf,q.created_at from public.zp_delivery_mission_offers o
 join public.zp_delivery_missions q on q.id=o.mission_id and q.org_id=o.org_id and q.site_id=o.site_id
 join public.zp_delivery_couriers c on c.member_id=o.courier_id and c.org_id=o.org_id and c.site_id=o.site_id and c.active
 where o.org_id=m.org_id and o.site_id=p_site and o.courier_id=m.id and o.state='offered' and q.state='ready' and q.courier_id is null and restaurant
 order by q.created_at desc limit 200)x),'[]'),
 'missions',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select q.id,q.reference,q.zone_label,q.subtotal_xaf,q.fee_xaf,q.total_xaf,q.state,q.incident_code,q.incident_at,q.incident_resolved_at,q.order_id,(select o.status from public.zp_orders o where o.id=q.order_id and o.org_id=q.org_id and o.site_id=q.site_id) order_status,q.cash_declared_at,q.cash_declared_xaf,(select jsonb_build_object('channel',pc.channel,'reference',case when m.role_code in ('promoteur','manager') then pc.reference else null end,'amount_xaf',pc.amount_xaf,'pos_confirmed',exists(select 1 from public.zp_cash_receipts cr where cr.order_id=q.order_id and cr.method=pc.channel and cr.reference=pc.reference and cr.amount_xaf=pc.amount_xaf)) from public.zp_delivery_payment_intents pi join public.zp_delivery_payment_confirmations pc on pc.intent_id=pi.id join public.zp_delivery_payment_evidence pe on pe.id=pc.merchant_evidence and pe.inbox_id is not null where pi.mission_id=q.id and pi.org_id=q.org_id and pi.site_id=q.site_id) mobile_payment,(select exists(select 1 from public.zp_cash_receipts cr where cr.order_id=q.order_id and cr.org_id=q.org_id and cr.site_id=q.site_id and cr.method='cash')) cash_confirmed,q.courier_id,(q.courier_id=m.id) mine,q.created_at,q.updated_at,coalesce((select jsonb_agg(jsonb_build_object('event',e.event,'from_state',e.from_state,'to_state',e.to_state,'reason',e.reason,'created_at',e.created_at) order by e.created_at,e.id) from public.zp_delivery_mission_events e where e.mission_id=q.id and e.org_id=m.org_id and e.site_id=p_site),'[]') events from public.zp_delivery_missions q where q.org_id=m.org_id and q.site_id=p_site and restaurant and (m.role_code in ('promoteur','manager') or (q.courier_id=m.id and exists(select 1 from public.zp_delivery_couriers c where c.org_id=m.org_id and c.site_id=p_site and c.member_id=m.id and c.active))) order by q.created_at desc limit 200)x),'[]'));
 end if;
 if m.role_code not in ('promoteur','manager') then raise exception 'DENIED';end if;
 if p_page='delivery' then
 select space='restaurant' into restaurant from public.zp_site_modes where site_id=p_site and org_id=m.org_id;
 return jsonb_build_object('can_configure',m.role_code='promoteur','restaurant',coalesce(restaurant,false),'service_active',false,'fee_tax_rules',coalesce((select jsonb_agg(to_jsonb(fr) order by fr.version desc) from (select version,category,rate_bps,valid_from,validation_reference from public.zp_delivery_fee_tax_rules where org_id=m.org_id and site_id=p_site order by version desc limit 50)fr),'[]'),'fee_tax_version',(select coalesce(max(version),0) from public.zp_delivery_fee_tax_rules where org_id=m.org_id and site_id=p_site),'public_requests',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select dr.id,dr.commercial_lines,dr.subtotal_xaf,dr.fee_xaf,dr.total_xaf,dr.created_at,dr.expires_at,dr.mission_id,dr.received_at,dr.declined_at,dr.decline_reason,dm.order_id,public.zp_delivery_fee_preview(dr.org_id,dr.site_id,dr.subtotal_xaf,dr.fee_xaf) fee_breakdown,coalesce(dm.state,case when dr.declined_at is not null then 'declined' when dr.expires_at<now() then 'expired' else 'request_received' end) status from public.zp_delivery_public_requests dr left join public.zp_delivery_missions dm on dm.id=dr.mission_id and dm.org_id=dr.org_id and dm.site_id=dr.site_id where dr.org_id=m.org_id and dr.site_id=p_site order by dr.created_at desc limit 100)x),'[]'),
 'zones',coalesce((select jsonb_agg(to_jsonb(x) order by x.label) from (select id,label,instructions,fee_xaf,active,centre_lat,centre_lng,radius_m,(public_qr_hash is not null) public_enabled from public.zp_delivery_zones where org_id=m.org_id and site_id=p_site limit 200)x),'[]'),
 'members',coalesce((select jsonb_agg(to_jsonb(x) order by x.label) from (select u.id,coalesce(d.display_name,u.login_id) label,coalesce(c.active,false) enabled from public.zp_site_scopes s join public.zp_members u on u.id=s.member_id and u.org_id=s.org_id left join public.zp_profile_details d on d.member_id=u.id left join public.zp_delivery_couriers c on c.member_id=u.id and c.site_id=p_site where s.org_id=m.org_id and s.site_id=p_site and u.active and not u.reset_pending limit 200)x),'[]'));
 elsif p_page='connections' then return jsonb_build_object('can_configure',m.role_code='promoteur','rows',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (select id,partner,external_reference,reason,state,created_at from public.zp_partner_link_requests where org_id=m.org_id and site_id=p_site order by created_at desc limit 200)x),'[]'));
 else raise exception 'INVALID_INPUT';end if;
end $f$;
create function public.zp_connection_write(p_access text,p_site uuid,p_action text,p_request uuid,p_payload jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;old public.zp_workspace_requests;rid uuid;target uuid;name text;why text;partner_code text;fee int;enabled boolean;outcome jsonb;z public.zp_delivery_zones;q public.zp_delivery_missions;subtotal bigint;next_state text;public_request public.zp_delivery_public_requests;req record;item public.zp_menu_items;selection jsonb;current_lines jsonb:='[]';components jsonb:='[]';current_total bigint:=0;commercial_order jsonb;linked_order public.zp_orders;request_audit jsonb;lat numeric;lng numeric;tax_version int;tax_rate int;tax_date date;tax_category text;begin
 m:=public.zp_business_actor(p_access,p_site);if p_action in ('mission_step','mission_claim','mission_cash_declare','mission_report_issue','mission_location') then if not exists(select 1 from public.zp_delivery_couriers c where c.org_id=m.org_id and c.site_id=p_site and c.member_id=m.id and c.active) then raise exception 'DENIED';end if;elsif m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 if p_request is null or p_payload is null or jsonb_typeof(p_payload)<>'object' or length(p_payload::text)>4000 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id for update;
 request_audit:=case when p_action='mission_location' then jsonb_build_object('digest',encode(sha256(convert_to(p_payload::text,'UTF8')),'hex')) else p_payload end;
 select * into old from public.zp_workspace_requests where member_id=m.id and request_id=p_request;
 if old.request_id is not null then if (old.site_id,old.action,old.payload) is distinct from (p_site,'connection:'||p_action,request_audit) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return old.outcome;end if;
 if p_action='fee_tax_rule_set' then
 if not exists(select 1 from public.zp_site_modes sm where sm.site_id=p_site and sm.org_id=m.org_id and sm.space='restaurant') then raise exception 'CHANNEL_DENIED';end if;
 tax_version:=(p_payload->>'expected_version')::int;tax_rate:=(p_payload->>'rate_bps')::int;tax_date:=(p_payload->>'valid_from')::date;tax_category:=trim(coalesce(p_payload->>'category',''));why:=trim(coalesce(p_payload->>'validation_reference',''));
 if tax_version is null or tax_version<0 or tax_rate is null or tax_rate not between 0 and 10000 or tax_date is null or tax_date<(now() at time zone 'Africa/Douala')::date or length(tax_category) not between 1 and 80 or length(why) not between 5 and 200 then raise exception 'INVALID_INPUT';end if;
 if tax_version is distinct from (select coalesce(max(version),0) from public.zp_delivery_fee_tax_rules where org_id=m.org_id and site_id=p_site) then raise exception 'STALE_TAX_RULE';end if;
 insert into public.zp_delivery_fee_tax_rules(org_id,site_id,member_id,version,category,rate_bps,valid_from,validation_reference) values(m.org_id,p_site,m.id,tax_version+1,tax_category,tax_rate,tax_date,why) returning id into rid;
 elsif p_action in ('zone_public','zone_public_off','mission_from_request','request_decline','mission_accept_order') then
 if not exists(select 1 from public.zp_site_modes sm where sm.site_id=p_site and sm.org_id=m.org_id and sm.space='restaurant') then raise exception 'CHANNEL_DENIED';end if;
 if p_action in ('mission_from_request','request_decline','mission_accept_order') then
 select dr.* into public_request from public.zp_delivery_public_requests dr where dr.id=(p_payload->>'public_request_id')::uuid and dr.site_id=p_site and dr.org_id=m.org_id for update;if public_request.id is null then raise exception 'DENIED';end if;if public_request.expires_at<now() or public_request.mission_id is not null or public_request.declined_at is not null then raise exception 'INVALID_INPUT';end if;
 if p_action='request_decline' then
 why:=p_payload->>'reason';if why is null or why not in ('unavailable','capacity','other') then raise exception 'INVALID_INPUT';end if;
 update public.zp_delivery_public_requests set declined_at=clock_timestamp(),declined_by=m.id,decline_reason=why where id=public_request.id returning id into rid;
 else
 select dz.* into z from public.zp_delivery_zones dz where dz.id=public_request.zone_id and dz.org_id=m.org_id and dz.site_id=p_site and dz.active;if z.id is null or z.fee_xaf<>public_request.fee_xaf then raise exception 'INVALID_PRICE_RULE';end if;
 -- Never prepare a stale or revoked quote; this is still an unpaid rehearsal, not a stock reservation.
 if not exists(select 1 from public.zp_delivery_public_sessions ds where ds.id=public_request.session_id and ds.org_id=m.org_id and ds.site_id=p_site and ds.zone_id=z.id and ds.qr_hash=z.public_qr_hash and ds.expires_at>now()) then raise exception 'DENIED';end if;
 for req in select * from jsonb_to_recordset(public_request.requested_lines) as x(item_id uuid,qty int,choices jsonb) loop
 select mi.* into item from public.zp_menu_items mi where mi.id=req.item_id and mi.org_id=m.org_id and mi.site_id=p_site;
 if item.id is null or req.qty is null or req.qty not between 1 and 1000 or public.zp_sellable_channel_qty(item.id,'takeaway')<req.qty then raise exception 'ITEM_UNAVAILABLE';end if;
 selection:=public.zp_resolve_selection(item.id,'takeaway',req.choices);
 current_total:=current_total+req.qty*(selection->>'price_xaf')::bigint;
 current_lines:=current_lines||jsonb_build_array(jsonb_build_object('item_id',item.id,'name',item.name,'qty',req.qty,'price_xaf',(selection->>'price_xaf')::bigint,'choices',selection->'choices'));
 components:=components||(select jsonb_agg(jsonb_build_object('item_id',c.item_id,'qty',c.qty::bigint*req.qty)) from jsonb_to_recordset(selection->'components') as c(item_id uuid,qty int));
 end loop;
 if exists(select 1 from (select c.item_id,sum(c.qty) qty from jsonb_to_recordset(components) as c(item_id uuid,qty bigint) group by c.item_id) x where public.zp_sellable_channel_qty(x.item_id,'takeaway')<x.qty) then raise exception 'ITEM_UNAVAILABLE';end if;
 if current_total is distinct from public_request.subtotal_xaf or current_lines is distinct from public_request.commercial_lines then raise exception 'INVALID_PRICE_RULE';end if;
 if p_action='mission_accept_order' then
 -- Only zero-fee candidate: fee revenue and real Mobile Money remain fenced.
 if public_request.fee_xaf<>0 then raise exception 'INVALID_PRICE_RULE';end if;
 commercial_order:=public.zp_create_order(p_access,null,p_site,'takeaway',null,gen_random_uuid(),public_request.requested_lines);
 if (commercial_order->>'total_xaf')::bigint is distinct from public_request.subtotal_xaf then raise exception 'INVALID_PRICE_RULE';end if;
 end if;
 insert into public.zp_delivery_missions(org_id,site_id,zone_id,created_by,reference,zone_label,subtotal_xaf,fee_xaf,order_id) values(m.org_id,p_site,z.id,m.id,'REQ-'||public_request.id::text,z.label,public_request.subtotal_xaf,public_request.fee_xaf,(commercial_order->>'id')::uuid) returning id into rid;
 update public.zp_delivery_public_requests dr set mission_id=rid where dr.id=public_request.id;
 insert into public.zp_delivery_mission_events(mission_id,org_id,site_id,actor_id,event,to_state) values(rid,m.org_id,p_site,m.id,p_action,'draft');
 end if;
 else
 select dz.* into z from public.zp_delivery_zones dz where dz.id=(p_payload->>'zone_id')::uuid and dz.org_id=m.org_id and dz.site_id=p_site for update;if z.id is null then raise exception 'DENIED';end if;rid:=z.id;
 if p_action='zone_public_off' then update public.zp_delivery_zones set public_qr_hash=null where id=z.id;
 else if not z.active or (p_payload->>'qr_hash') is null or (p_payload->>'qr_hash')!~'^[0-9a-f]{64}$' or (p_payload->>'centre_lat')::double precision not between -90 and 90 or (p_payload->>'centre_lng')::double precision not between -180 and 180 or (p_payload->>'radius_m')::int not between 100 and 20000 or p_payload->>'centre_lat' is null or p_payload->>'centre_lng' is null or p_payload->>'radius_m' is null then raise exception 'INVALID_INPUT';end if;
 update public.zp_delivery_zones set centre_lat=(p_payload->>'centre_lat')::double precision,centre_lng=(p_payload->>'centre_lng')::double precision,radius_m=(p_payload->>'radius_m')::int,public_qr_hash=p_payload->>'qr_hash' where id=z.id;end if;
 end if;
 elsif p_action in ('mission_create','mission_prepare','mission_assign','mission_step','mission_cancel','mission_close','mission_claim','mission_cash_declare','mission_report_issue','mission_resolve_issue','mission_location') then
 if not exists(select 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id and space='restaurant') then raise exception 'CHANNEL_DENIED';end if;
 if p_action='mission_create' then
 name:=trim(coalesce(p_payload->>'reference',''));subtotal:=(p_payload->>'subtotal_xaf')::bigint;
 select * into z from public.zp_delivery_zones where id=(p_payload->>'zone_id')::uuid and org_id=m.org_id and site_id=p_site and active;
 if z.id is null then raise exception 'DENIED';end if;
 if name!~'^[A-Za-z0-9_-]{4,80}$' or subtotal is null or subtotal not between 1 and 2147483647 or subtotal+z.fee_xaf>2147483647 then raise exception 'INVALID_INPUT';end if;
 if (p_payload->>'fee_xaf')::bigint is distinct from z.fee_xaf::bigint then raise exception 'INVALID_INPUT';end if;
 if exists(select 1 from public.zp_delivery_missions where org_id=m.org_id and site_id=p_site and reference=name) then raise exception 'INVALID_INPUT';end if;
 insert into public.zp_delivery_missions(org_id,site_id,zone_id,created_by,reference,zone_label,subtotal_xaf,fee_xaf) values(m.org_id,p_site,z.id,m.id,name,z.label,subtotal,z.fee_xaf) returning id into rid;
 insert into public.zp_delivery_mission_events(mission_id,org_id,site_id,actor_id,event,to_state) values(rid,m.org_id,p_site,m.id,p_action,'draft');
 else
 select * into q from public.zp_delivery_missions where id=(p_payload->>'mission_id')::uuid and org_id=m.org_id and site_id=p_site for update;if q.id is null then raise exception 'DENIED';end if;
 target:=q.courier_id;why:='';
 if q.order_id is not null then select * into linked_order from public.zp_orders where id=q.order_id and org_id=m.org_id and site_id=p_site for update;if linked_order.id is null or (linked_order.status='cancelled' and p_action<>'mission_cancel') then raise exception 'INVALID_TRANSITION';end if;end if;
 if q.incident_at is not null and q.incident_resolved_at is null and p_action not in ('mission_resolve_issue') then raise exception 'INVALID_TRANSITION';end if;
 if p_action='mission_location' then
 if q.courier_id is distinct from m.id or q.order_id is null or q.state not in ('picked_up','en_route') or p_payload->>'consent' is distinct from 'true' or jsonb_typeof(p_payload->'lat') is distinct from 'number' or jsonb_typeof(p_payload->'lng') is distinct from 'number' or jsonb_typeof(p_payload->'accuracy_m') is distinct from 'number' then raise exception 'DENIED';end if;
 lat:=(p_payload->>'lat')::numeric;lng:=(p_payload->>'lng')::numeric;
 if lat not between -90 and 90 or lng not between -180 and 180 or (p_payload->>'accuracy_m')::numeric not between 0 and 100 then raise exception 'INVALID_INPUT';end if;
 if q.location_at>clock_timestamp()-interval '10 seconds' then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_delivery_missions set location_lat=round(lat,3),location_lng=round(lng,3),location_at=clock_timestamp() where id=q.id;next_state:=q.state;
 elsif p_action='mission_report_issue' then
 if q.courier_id is distinct from m.id or q.state not in ('accepted','picked_up','en_route','handed_over') then raise exception 'DENIED';end if;
 why:=p_payload->>'code';if why is null or why not in ('client_absent','client_injoignable','adresse_introuvable','incident_route','commande_endommagee','autre') then raise exception 'INVALID_INPUT';end if;
 update public.zp_delivery_missions set incident_code=why,incident_at=clock_timestamp(),incident_resolved_at=null where id=q.id;next_state:=q.state;
 elsif p_action='mission_resolve_issue' then
 if q.incident_at is null or q.incident_resolved_at is not null or q.courier_id=m.id then raise exception 'INVALID_TRANSITION';end if;
 why:=trim(coalesce(p_payload->>'reason',''));if length(why) not between 5 and 200 then raise exception 'INVALID_INPUT';end if;
 update public.zp_delivery_missions set incident_resolved_at=clock_timestamp() where id=q.id;next_state:=q.state;
 elsif p_action='mission_cash_declare' then
 if exists(select 1 from public.zp_delivery_payment_intents i join public.zp_delivery_payment_confirmations c on c.intent_id=i.id where i.mission_id=q.id) or exists(select 1 from public.zp_delivery_payment_intents i join public.zp_delivery_payment_evidence e on e.intent_id=i.id where i.mission_id=q.id and e.guest_declared) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 if q.order_id is null or q.courier_id is distinct from m.id or q.state<>'handed_over' or (p_payload->>'amount_xaf')::bigint is distinct from q.total_xaf or q.cash_declared_at is not null then raise exception 'INVALID_TRANSITION';end if;
 update public.zp_delivery_missions set cash_declared_at=clock_timestamp(),cash_declared_xaf=q.total_xaf where id=q.id;
 next_state:=q.state;
 elsif p_action='mission_prepare' then
 if q.order_id is not null and ((q.state='draft' and linked_order.status not in ('preparing','ready')) or (q.state='preparing' and linked_order.status<>'ready')) then raise exception 'INVALID_TRANSITION';end if;
 next_state:=case q.state when 'draft' then 'preparing' when 'preparing' then 'ready' else null end;
 if next_state is null or next_state is distinct from (p_payload->>'next') then raise exception 'INVALID_INPUT';end if;
 elsif p_action='mission_claim' then
 if q.state<>'ready' or q.courier_id is not null or not exists(select 1 from public.zp_delivery_mission_offers o where o.mission_id=q.id and o.org_id=m.org_id and o.site_id=p_site and o.courier_id=m.id and o.state='offered') then raise exception 'INVALID_TRANSITION';end if;
 target:=m.id;next_state:='accepted';
 update public.zp_delivery_mission_offers set state=case when courier_id=m.id then 'accepted' else 'withdrawn' end,decided_at=clock_timestamp() where mission_id=q.id and org_id=m.org_id and site_id=p_site and state='offered';
 elsif p_action='mission_assign' then
 if q.state not in ('ready','assigned','accepted') then raise exception 'INVALID_INPUT';end if;
 target:=(p_payload->>'courier_id')::uuid;
 if not exists(select 1 from public.zp_delivery_couriers c join public.zp_members u on u.id=c.member_id and u.org_id=c.org_id join public.zp_site_scopes sc on sc.member_id=u.id and sc.org_id=c.org_id and sc.site_id=c.site_id where c.org_id=m.org_id and c.site_id=p_site and c.member_id=target and c.active and u.active and not u.reset_pending) then raise exception 'DENIED';end if;
 if q.state='accepted' and target=q.courier_id then raise exception 'INVALID_INPUT';end if;
 if q.state in ('assigned','accepted') then why:=trim(coalesce(p_payload->>'reason',''));if length(why) not between 5 and 200 then raise exception 'INVALID_INPUT';end if;end if;
 next_state:='assigned';
 elsif p_action='mission_step' then
 if q.courier_id is distinct from m.id then raise exception 'DENIED';end if;
 if q.order_id is not null and linked_order.status<>'ready' then raise exception 'INVALID_TRANSITION';end if;
 next_state:=case q.state when 'assigned' then 'accepted' when 'accepted' then 'picked_up' when 'picked_up' then 'en_route' when 'en_route' then 'handed_over' else null end;
 if next_state is null or next_state is distinct from p_payload->>'next' then raise exception 'INVALID_INPUT';end if;
 elsif p_action='mission_cancel' then
 if q.state not in ('draft','preparing','ready','assigned','accepted') then raise exception 'INVALID_INPUT';end if;
 why:=trim(coalesce(p_payload->>'reason',''));if length(why) not between 5 and 200 then raise exception 'INVALID_INPUT';end if;if q.order_id is not null and exists(select 1 from public.zp_delivery_payment_intents i join public.zp_delivery_payment_evidence e on e.intent_id=i.id where i.mission_id=q.id) then raise exception 'CANCELLATION_REQUIRES_REVIEW';end if;if q.order_id is not null and linked_order.status<>'cancelled' then perform public.zp_cancel_unprepared_order(p_access,p_site,q.order_id,why);end if;next_state:='cancelled';
 elsif p_action='mission_close' then
 if q.state<>'handed_over' then raise exception 'INVALID_INPUT';end if;
 if q.courier_id=m.id then raise exception 'DENIED';end if;
 if q.order_id is not null and not exists(select 1 from public.zp_cash_receipts cr where cr.order_id=q.order_id and cr.org_id=q.org_id and cr.site_id=q.site_id and cr.method in ('cash','mtn_momo','orange_money') and cr.amount_xaf=q.total_xaf) then raise exception 'SALE_NOT_SETTLEABLE';end if;
 if exists(select 1 from public.zp_delivery_public_requests dr where dr.mission_id=q.id and dr.received_at is null) then raise exception 'INVALID_TRANSITION';end if;
 why:=trim(coalesce(p_payload->>'reason',''));if length(why) not between 5 and 200 then raise exception 'INVALID_INPUT';end if;next_state:='closed';
 end if;
 update public.zp_delivery_missions set courier_id=target,state=next_state,updated_at=clock_timestamp(),location_lat=case when next_state in ('picked_up','en_route') and p_action<>'mission_report_issue' then location_lat else null end,location_lng=case when next_state in ('picked_up','en_route') and p_action<>'mission_report_issue' then location_lng else null end,location_at=case when next_state in ('picked_up','en_route') and p_action<>'mission_report_issue' then location_at else null end where id=q.id returning id into rid;
 if p_action='mission_prepare' and next_state='ready' then
 insert into public.zp_delivery_mission_offers(mission_id,org_id,site_id,courier_id)
 select q.id,m.org_id,p_site,c.member_id from public.zp_delivery_couriers c
 join public.zp_members u on u.id=c.member_id and u.org_id=c.org_id and u.active and not u.reset_pending
 join public.zp_site_scopes sc on sc.member_id=c.member_id and sc.org_id=c.org_id and sc.site_id=c.site_id
 where c.org_id=m.org_id and c.site_id=p_site and c.active
 on conflict(mission_id,courier_id) do nothing;
 elsif p_action in ('mission_assign','mission_cancel') then
 update public.zp_delivery_mission_offers set state='withdrawn',decided_at=clock_timestamp() where mission_id=q.id and org_id=m.org_id and site_id=p_site and state in ('offered','accepted');
 end if;
 insert into public.zp_delivery_mission_events(mission_id,org_id,site_id,actor_id,event,from_state,to_state,courier_id,reason) values(rid,m.org_id,p_site,m.id,p_action,q.state,next_state,target,why);
 end if;
 elsif p_action in ('zone_save','courier_set') then
 if not exists(select 1 from public.zp_site_modes where site_id=p_site and org_id=m.org_id and space='restaurant') then raise exception 'CHANNEL_DENIED';end if;
 enabled:=(p_payload->>'enabled')::boolean;if enabled is null then raise exception 'INVALID_INPUT';end if;
 if p_action='zone_save' then
 name:=trim(coalesce(p_payload->>'label',''));why:=trim(coalesce(p_payload->>'instructions',''));fee:=(p_payload->>'fee_xaf')::int;
 if length(name) not between 1 and 120 or length(why) not between 1 and 500 or fee is null or fee<0 then raise exception 'INVALID_INPUT';end if;
 insert into public.zp_delivery_zones(org_id,site_id,member_id,label,instructions,fee_xaf,active) values(m.org_id,p_site,m.id,name,why,fee,enabled) on conflict(site_id,label) do update set instructions=excluded.instructions,fee_xaf=excluded.fee_xaf,active=excluded.active returning id into rid;
 else target:=(p_payload->>'member_id')::uuid;
 if not exists(select 1 from public.zp_site_scopes s join public.zp_members u on u.id=s.member_id and u.org_id=s.org_id where s.org_id=m.org_id and s.site_id=p_site and s.member_id=target and u.active and not u.reset_pending) then raise exception 'DENIED';end if;
 if not enabled and exists(select 1 from public.zp_delivery_missions open_mission where open_mission.org_id=m.org_id and open_mission.site_id=p_site and open_mission.courier_id=target and open_mission.state in ('assigned','accepted','picked_up','en_route','handed_over')) then raise exception 'INVALID_INPUT';end if;
 insert into public.zp_delivery_couriers(org_id,site_id,member_id,configured_by,active) values(m.org_id,p_site,target,m.id,enabled) on conflict(site_id,member_id) do update set active=excluded.active,configured_by=excluded.configured_by,updated_at=now();rid:=target;
 if not enabled then update public.zp_delivery_mission_offers set state='withdrawn',decided_at=clock_timestamp() where org_id=m.org_id and site_id=p_site and courier_id=target and state='offered';end if;
 end if;
 elsif p_action='request_link' then
 partner_code:=p_payload->>'partner';name:=trim(coalesce(p_payload->>'external_reference',''));why:=trim(coalesce(p_payload->>'reason',''));
 if partner_code is null or partner_code not in ('naxa_security','naxa_hotel','grillad') or length(name) not between 4 and 160 or length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 if exists(select 1 from public.zp_partner_link_requests x where x.site_id=p_site and x.org_id=m.org_id and x.partner=partner_code and x.state='requested') then raise exception 'LINK_ALREADY_REQUESTED';end if;
 insert into public.zp_partner_link_requests(org_id,site_id,member_id,partner,external_reference,reason) values(m.org_id,p_site,m.id,partner_code,name,why) returning id into rid;
 elsif p_action='cancel_link' then
 update public.zp_partner_link_requests set state='cancelled' where id=(p_payload->>'link_id')::uuid and org_id=m.org_id and site_id=p_site and state='requested' returning id into rid;if rid is null then raise exception 'DENIED';end if;
 else raise exception 'INVALID_INPUT';end if;
 outcome:=jsonb_build_object('id',rid,'confirmed',true);
 insert into public.zp_workspace_requests(member_id,org_id,site_id,request_id,action,payload,outcome) values(m.id,m.org_id,p_site,p_request,'connection:'||p_action,request_audit,outcome);return outcome;
end $f$;
do $g$ declare f record;begin for f in select p.oid::regprocedure sig from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_loyalty_eligible','zp_loyalty_reverse','zp_loyalty_snapshot','zp_loyalty_write','zp_connection_snapshot','zp_connection_write') loop execute format('revoke all on function %s from public,anon,authenticated',f.sig);execute format('grant execute on function %s to service_role',f.sig);end loop;end $g$;

-- Source docs/apps/zipple/n2-n5/bulk5-hr.sql
-- Adapted from NAXA Services staff break and variable pay approval; ZIPPLE actor and site scope.

create table public.zp_hr_requests(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,author_id uuid not null,
 kind text not null check(kind in ('absence','bonus','commission','advance')),from_day date not null,to_day date not null,
 amount_xaf int,reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default clock_timestamp(),
 check(to_day>=from_day and to_day-from_day<=365),check((kind='absence' and amount_xaf is null) or (kind<>'absence' and amount_xaf is not null and amount_xaf>0)),
 unique(id,org_id,site_id),foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id),foreign key(author_id,org_id) references public.zp_members(id,org_id));
create table public.zp_hr_decisions(
 request_id uuid primary key,org_id uuid not null,site_id uuid not null,actor_id uuid not null,decision text not null check(decision in ('approved','rejected','cancelled')),
 reason text not null check(length(reason) between 5 and 500),created_at timestamptz not null default clock_timestamp(),
 foreign key(request_id,org_id,site_id) references public.zp_hr_requests(id,org_id,site_id),foreign key(actor_id,org_id) references public.zp_members(id,org_id));
alter table public.zp_hr_requests enable row level security;
alter table public.zp_hr_decisions enable row level security;
revoke all on public.zp_hr_requests,public.zp_hr_decisions from public,anon,authenticated;
grant select,insert on public.zp_hr_requests,public.zp_hr_decisions to service_role;
create function public.zp_hr_snapshot(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;manage boolean;owner boolean;begin
 m:=public.zp_business_actor(p_access,p_site);manage:=m.role_code in ('promoteur','manager');owner:=m.role_code='promoteur';
 return jsonb_build_object('member_id',m.id,'can_manage',manage,'can_approve_pay',owner,
 'members',case when manage then coalesce((select jsonb_agg(to_jsonb(q) order by q.label) from (select u.id,coalesce(p.display_name,u.login_id) label from public.zp_site_scopes s join public.zp_members u on u.id=s.member_id and u.org_id=s.org_id left join public.zp_profile_details p on p.member_id=u.id where s.org_id=m.org_id and s.site_id=p_site and u.active and not u.reset_pending order by u.id limit 200)q),'[]') else '[]'::jsonb end,
 'rows',coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc) from (select x.id,x.kind,x.member_id,coalesce(p.display_name,u.login_id) label,x.author_id,x.from_day,x.to_day,x.amount_xaf,x.reason,x.created_at,coalesce(d.decision,'pending') state,d.reason decision_reason,d.actor_id,d.created_at decided_at from public.zp_hr_requests x join public.zp_members u on u.id=x.member_id left join public.zp_profile_details p on p.member_id=u.id left join public.zp_hr_decisions d on d.request_id=x.id where x.org_id=m.org_id and x.site_id=p_site and (x.member_id=m.id or x.author_id=m.id or owner or (manage and x.kind='absence')) order by x.created_at desc limit 200)q),'[]'));
end $f$;
create function public.zp_hr_write(p_access text,p_site uuid,p_action text,p_request uuid,p_payload jsonb) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;old public.zp_workspace_requests;x public.zp_hr_requests;target uuid;k text;why text;lo date;hi date;amount int;decision_code text;rid uuid;outcome jsonb;manage boolean;begin
 m:=public.zp_business_actor(p_access,p_site);manage:=m.role_code in ('promoteur','manager');
 if p_request is null or p_payload is null or jsonb_typeof(p_payload)<>'object' or length(p_payload::text)>4000 then raise exception 'INVALID_INPUT';end if;
 perform 1 from public.zp_sites where id=p_site and org_id=m.org_id for update;
 select * into old from public.zp_workspace_requests where member_id=m.id and request_id=p_request;
 if old.request_id is not null then if (old.site_id,old.action,old.payload) is distinct from (p_site,'hr:'||p_action,p_payload) then raise exception 'IDEMPOTENCY_CONFLICT';end if;return old.outcome;end if;
 why:=trim(coalesce(p_payload->>'reason',''));if length(why) not between 5 and 500 then raise exception 'INVALID_INPUT';end if;
 if p_action='submit' then
 k:=p_payload->>'kind';target:=coalesce(nullif(p_payload->>'member_id','')::uuid,m.id);lo:=(p_payload->>'from_day')::date;hi:=(p_payload->>'to_day')::date;amount:=nullif(p_payload->>'amount_xaf','')::int;
 if k is null or k not in ('absence','bonus','commission','advance') or lo is null or hi is null or hi<lo or hi-lo>365 or (k='absence' and amount is not null) or (k<>'absence' and (amount is null or amount<=0)) then raise exception 'INVALID_INPUT';end if;
 if (not manage and (target<>m.id or k<>'absence')) or not exists(select 1 from public.zp_site_scopes s join public.zp_members u on u.id=s.member_id and u.org_id=s.org_id where s.site_id=p_site and s.org_id=m.org_id and s.member_id=target and u.active and not u.reset_pending) then raise exception 'DENIED';end if;
 perform 1 from public.zp_members where id=target and org_id=m.org_id for update;
 if k='absence' and exists(select 1 from public.zp_hr_requests q left join public.zp_hr_decisions d on d.request_id=q.id where q.org_id=m.org_id and q.member_id=target and q.kind='absence' and coalesce(d.decision,'pending') in ('pending','approved') and q.from_day<=hi and q.to_day>=lo) then raise exception 'ABSENCE_OVERLAP';end if;
 insert into public.zp_hr_requests(org_id,site_id,member_id,author_id,kind,from_day,to_day,amount_xaf,reason) values(m.org_id,p_site,target,m.id,k,lo,hi,amount,why) returning id into rid;
 elsif p_action='decide' then
 select * into x from public.zp_hr_requests where id=(p_payload->>'id')::uuid and org_id=m.org_id and site_id=p_site for update;
 decision_code:=p_payload->>'decision';if x.id is null or decision_code is null or decision_code not in ('approved','rejected','cancelled') then raise exception 'DENIED';end if;
 if decision_code='cancelled' then if x.author_id<>m.id and not (m.role_code='promoteur' or (manage and x.kind='absence')) then raise exception 'DENIED';end if;
 elsif not (m.role_code='promoteur' or (manage and x.kind='absence')) then raise exception 'DENIED';end if;
 if exists(select 1 from public.zp_hr_decisions d where d.request_id=x.id) then raise exception 'INVALID_TRANSITION';end if;
 insert into public.zp_hr_decisions(request_id,org_id,site_id,actor_id,decision,reason) values(x.id,m.org_id,p_site,m.id,decision_code,why);rid:=x.id;
 else raise exception 'INVALID_INPUT';end if;
 outcome:=jsonb_build_object('id',rid,'confirmed',true);
 insert into public.zp_workspace_requests(member_id,org_id,site_id,request_id,action,payload,outcome) values(m.id,m.org_id,p_site,p_request,'hr:'||p_action,p_payload,outcome);return outcome;
end $f$;
revoke all on function public.zp_hr_snapshot(text,uuid),public.zp_hr_write(text,uuid,text,uuid,jsonb) from public,anon,authenticated;
grant execute on function public.zp_hr_snapshot(text,uuid),public.zp_hr_write(text,uuid,text,uuid,jsonb) to service_role;
create or replace function public.zp_workspace_inbox(p_access text,p_site uuid) returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,public as $f$
declare m public.zp_members;manage boolean;begin
 m:=public.zp_business_actor(p_access,p_site);manage:=m.role_code in ('promoteur','manager');
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc,x.event_key) from (
 select q.*,exists(select 1 from public.zp_inbox_reads r where r.member_id=m.id and r.site_id=p_site and r.event_key=q.event_key) as is_read,
 coalesce((select a.archived from public.zp_inbox_archives a where a.org_id=m.org_id and a.member_id=m.id and a.site_id=p_site and a.event_key=q.event_key),false) as is_archived from (
 select 'work:'||w.id||':'||w.state||':'||extract(epoch from w.updated_at)::text event_key,w.kind code,w.title label,w.updated_at created_at,case w.kind when 'shift' then 'planning' when 'objective' then 'objectives' when 'training' then 'training' when 'incident' then 'incidents' else 'tickets' end target
 from public.zp_work_items w where w.org_id=m.org_id and w.site_id=p_site and (manage or w.author_id=m.id or w.assignee_id=m.id) and w.kind<>'ticket'
 union all select e.event_key,'ticket_'||e.state,w.title,e.created_at,'tickets' from public.zp_ticket_events e join public.zp_work_items w on (w.id,w.org_id,w.site_id)=(e.work_id,e.org_id,e.site_id) where e.org_id=m.org_id and e.site_id=p_site and (manage or w.author_id=m.id or w.assignee_id=m.id)
 union all select 'message:'||v.id,'message',w.title,v.created_at,case w.kind when 'shift' then 'planning' when 'objective' then 'objectives' when 'training' then 'training' when 'incident' then 'incidents' else 'tickets' end from public.zp_work_messages v join public.zp_work_items w on w.id=v.work_id where v.org_id=m.org_id and v.site_id=p_site and v.member_id<>m.id and (manage or w.author_id=m.id or w.assignee_id=m.id)
 union all select 'expense:'||e.id,'expense',e.label,e.created_at,'erp' from public.zp_expense_requests e where manage and e.org_id=m.org_id and e.site_id=p_site and not exists(select 1 from public.zp_expense_decisions d where d.expense_request_id=e.id)
 union all select 'order:'||o.id||':late','late_order',left(o.id::text,8),o.promised_at,'station' from public.zp_orders o where manage and o.org_id=m.org_id and o.site_id=p_site and o.status not in ('served','cancelled') and o.promised_at<now()
 union all select 'order:'||o.id||':ready','ready_order','#'||o.service_number,coalesce(o.promised_at,o.created_at),'station' from public.zp_orders o where o.org_id=m.org_id and o.site_id=p_site and o.status='ready' and (manage or public.zp_can_operate(m.id,p_site,'serve'))
 union all select 'stock:'||i.id||':'||(now() at time zone 'Africa/Douala')::date,'low_stock',i.name,date_trunc('day',now() at time zone 'Africa/Douala') at time zone 'Africa/Douala','erp' from public.zp_ingredients i where manage and i.org_id=m.org_id and i.site_id=p_site and i.reorder_milli>=coalesce((select sum(l.remaining_milli) from public.zp_ingredient_lots l where l.ingredient_id=i.id and l.org_id=m.org_id and l.site_id=p_site and (l.expires_on is null or l.expires_on>=(now() at time zone 'Africa/Douala')::date) and (l.usable_until is null or l.usable_until>now())),0)
 union all select 'cash:'||c.id||':close','cash_close',left(c.id::text,8),c.opened_at,'cash' from public.zp_cash_sessions c where c.org_id=m.org_id and c.site_id=p_site and c.closed_at is null and (c.opened_at at time zone 'Africa/Douala')::date<(now() at time zone 'Africa/Douala')::date and (manage or (public.zp_can_operate(m.id,p_site,'cash') and public.zp_cash_desk_access(m.id,c.id)))
 union all select 'followup:'||f.id,'followup',f.title,f.due_on::timestamp at time zone 'Africa/Douala','crm' from public.zp_customer_followups f where manage and f.org_id=m.org_id and f.site_id=p_site and f.completed_at is null and f.due_on<=(now() at time zone 'Africa/Douala')::date
 union all select 'hr:'||x.id||':'||coalesce(d.decision,'pending'),'hr',case x.kind when 'absence' then 'Absence' when 'bonus' then 'Prime' when 'commission' then 'Commission' else 'Avance' end,coalesce(d.created_at,x.created_at),'hr' from public.zp_hr_requests x left join public.zp_hr_decisions d on d.request_id=x.id where x.org_id=m.org_id and x.site_id=p_site and (x.member_id=m.id or x.author_id=m.id or m.role_code='promoteur' or (manage and x.kind='absence'))
 union all select 'subscription:'||p.id||':expiry','subscription',p.plan,p.ends_at,'billing' from public.zp_subscription_periods p where m.role_code='promoteur' and p.org_id=m.org_id and p.starts_at<=now() and p.ends_at>now() and p.ends_at<=now()+interval '72 hours'
 ) q order by q.created_at desc,q.event_key limit 200)x),'[]'::jsonb);
end $f$;

-- LOYABLE attested backup catalog adapted to ZIPPLE operational/financial site data.
-- Explicit allowlist: never include authentication, credentials, QR secrets, provider tokens,
-- personal notification settings, security grants or subscription/payment-provider entitlements.
create table public.zp_business_backup_manifests(
 id uuid primary key default gen_random_uuid(),org_id uuid not null,site_id uuid not null,member_id uuid not null,
 digest text not null check(digest~'^[a-f0-9]{64}$'),created_at timestamptz not null default now(),
 unique(org_id,site_id,digest),foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
create table public.zp_business_backup_restorations(
 id uuid primary key default gen_random_uuid(),manifest_id uuid not null references public.zp_business_backup_manifests(id),
 org_id uuid not null,site_id uuid not null,member_id uuid not null,restored int not null check(restored>0),created_at timestamptz not null default now(),
 foreign key(site_id,org_id) references public.zp_sites(id,org_id),foreign key(member_id,org_id) references public.zp_members(id,org_id));
alter table public.zp_business_backup_manifests enable row level security;
alter table public.zp_business_backup_restorations enable row level security;
revoke all on public.zp_business_backup_manifests,public.zp_business_backup_restorations from public,anon,authenticated;
grant select,insert on public.zp_business_backup_manifests,public.zp_business_backup_restorations to service_role;
create schema if not exists zipple_backup_private;
revoke all on schema zipple_backup_private from public,anon,authenticated;
grant usage on schema zipple_backup_private to service_role;
create function zipple_backup_private.catalog() returns table(ord int,t text,scope_sql text,restorable boolean)
language sql immutable security invoker set search_path=pg_catalog,public as $cat$
values
 (1,'zp_site_modes','x.org_id=$1 and x.site_id=$2',false),
 (2,'zp_suppliers','x.org_id=$1 and x.site_id=$2',true),
 (3,'zp_ingredients','x.org_id=$1 and x.site_id=$2',true),
 (4,'zp_unit_conversions','x.org_id=$1 and x.site_id=$2',true),
 (5,'zp_ledger_accounts','x.org_id=$1 and x.site_id=$2',true),
 (6,'zp_menu_items','x.org_id=$1 and x.site_id=$2',false),
 (7,'zp_zones','x.org_id=$1 and x.site_id=$2',false),
 (8,'zp_reservations','x.org_id=$1 and x.site_id=$2',false),
 (9,'zp_waitlist','x.org_id=$1 and x.site_id=$2',false),
 (10,'zp_category_controls','x.org_id=$1 and x.site_id=$2',false),
 (11,'zp_category_events','x.org_id=$1 and x.site_id=$2',false),
 (12,'zp_price_rules','x.org_id=$1 and x.site_id=$2',false),
 (13,'zp_formula_groups','x.org_id=$1 and x.site_id=$2',false),
 (14,'zp_formula_options','x.org_id=$1 and x.site_id=$2',false),
 (15,'zp_formula_components','x.org_id=$1 and x.site_id=$2',false),
 (16,'zp_catalog_events','x.org_id=$1 and x.site_id=$2',false),
 (17,'zp_substations','x.org_id=$1 and x.site_id=$2',false),
 (18,'zp_station_capacity','x.org_id=$1 and x.site_id=$2',false),
 (19,'zp_station_capacity_events','x.org_id=$1 and x.site_id=$2',false),
 (20,'zp_table_sessions','x.org_id=$1 and x.site_id=$2',false),
 (21,'zp_orders','x.org_id=$1 and x.site_id=$2',false),
 (22,'zp_order_lines','x.org_id=$1 and x.site_id=$2',false),
 (23,'zp_order_events','x.org_id=$1 and x.site_id=$2',false),
 (24,'zp_feedback','x.org_id=$1 and x.site_id=$2',false),
 (25,'zp_feedback_posts','x.org_id=$1 and x.site_id=$2',false),
 (26,'zp_cash_desks','x.org_id=$1 and x.site_id=$2',false),
 (27,'zp_cash_sessions','x.org_id=$1 and x.site_id=$2',false),
 (28,'zp_cash_receipts','x.org_id=$1 and x.site_id=$2',false),
 (29,'zp_cash_tenders','x.org_id=$1 and x.site_id=$2',false),
 (30,'zp_cash_outflows','x.org_id=$1 and x.site_id=$2',false),
 (31,'zp_payment_groups','x.org_id=$1 and x.site_id=$2',false),
 (32,'zp_ingredient_lots','x.org_id=$1 and x.site_id=$2',false),
 (33,'zp_recipe_components','x.org_id=$1 and x.site_id=$2',false),
 (34,'zp_recipe_versions','x.org_id=$1 and x.site_id=$2',false),
 (35,'zp_production_batches','x.org_id=$1 and x.site_id=$2',false),
 (36,'zp_production_consumption','x.org_id=$1 and x.site_id=$2',false),
 (37,'zp_sale_costs','x.org_id=$1 and x.site_id=$2',false),
 (38,'zp_sale_cost_allocations','x.org_id=$1 and x.site_id=$2',false),
 (39,'zp_expenses','x.org_id=$1 and x.site_id=$2',false),
 (40,'zp_converted_receipts','x.org_id=$1 and x.site_id=$2',false),
 (41,'zp_purchases','x.org_id=$1 and x.site_id=$2',false),
 (42,'zp_purchase_receipts','x.org_id=$1 and x.site_id=$2',false),
 (43,'zp_supplier_payments','x.org_id=$1 and x.site_id=$2',false),
 (44,'zp_inventory_counts','x.org_id=$1 and x.site_id=$2',false),
 (45,'zp_purchase_batches','x.org_id=$1 and x.site_id=$2',false),
 (46,'zp_supplier_returns','x.org_id=$1 and x.site_id=$2',false),
 (47,'zp_supplier_refunds','x.org_id=$1 and x.site_id=$2',false),
 (48,'zp_inventory_gains','x.org_id=$1 and x.site_id=$2',false),
 (49,'zp_purchase_conversion_log','x.org_id=$1 and x.site_id=$2',false),
 (50,'zp_intermediate_conversions','x.org_id=$1 and x.site_id=$2',false),
 (51,'zp_braise_yields','x.org_id=$1 and x.site_id=$2',false),
 (52,'zp_braise_losses','x.org_id=$1 and x.site_id=$2',false),
 (53,'zp_preparation_expiry_policies','x.org_id=$1 and x.site_id=$2',false),
 (54,'zp_expired_preparation_losses','x.org_id=$1 and x.site_id=$2',false),
 (55,'zp_prepared_transfers','x.org_id=$1 and (x.source_site=$2 or x.destination_site=$2)',false),
 (56,'zp_direct_sale_rules','x.org_id=$1 and x.site_id=$2',false),
 (57,'zp_direct_sale_allocations','x.org_id=$1 and x.site_id=$2',false),
 (58,'zp_credit_accounts','x.org_id=$1 and x.site_id=$2',false),
 (59,'zp_credit_sales','x.org_id=$1 and x.site_id=$2',false),
 (60,'zp_credit_payments','x.org_id=$1 and x.site_id=$2',false),
 (61,'zp_split_parts','x.org_id=$1 and x.site_id=$2',false),
 (62,'zp_credit_notes','x.org_id=$1 and x.site_id=$2',false),
 (63,'zp_sale_returns','x.org_id=$1 and x.site_id=$2',false),
 (64,'zp_credit_limit_history','x.org_id=$1 and x.site_id=$2',false),
 (65,'zp_credit_followups','x.org_id=$1 and x.site_id=$2',false),
 (66,'zp_ledger_entries','x.org_id=$1 and x.site_id=$2',false),
 (67,'zp_ledger_closures','x.org_id=$1 and x.site_id=$2',false),
 (68,'zp_ledger_classifications','x.org_id=$1 and x.site_id=$2',false),
 (69,'zp_ledger_mapping_versions','x.org_id=$1 and x.site_id=$2',false),
 (70,'zp_treasury_reconciliation','x.org_id=$1 and x.site_id=$2',false),
 (71,'zp_tax_rules','x.org_id=$1 and x.site_id=$2',false),
 (72,'zp_sale_tax_lines','x.org_id=$1 and x.site_id=$2',false),
 (73,'zp_erp_control_policies','x.org_id=$1 and x.site_id=$2',false),
 (74,'zp_purchase_decisions','x.org_id=$1 and x.site_id=$2',false),
 (75,'zp_purchase_quality','x.org_id=$1 and x.site_id=$2',false),
 (76,'zp_expense_requests','x.org_id=$1 and x.site_id=$2',false),
 (77,'zp_expense_decisions','x.org_id=$1 and x.site_id=$2',false),
 (78,'zp_container_accounts','x.org_id=$1 and x.site_id=$2',false),
 (79,'zp_container_events','x.org_id=$1 and x.site_id=$2',false),
 (80,'zp_container_finance','x.org_id=$1 and x.site_id=$2',false),
 (81,'zp_customer_order_links','x.org_id=$1 and x.site_id=$2',false),
 (82,'zp_customer_followups','x.org_id=$1 and x.site_id=$2',false),
 (83,'zp_order_support','x.org_id=$1 and x.site_id=$2',false),
 (84,'zp_loyalty_policies','x.org_id=$1 and x.site_id=$2',false),
 (85,'zp_loyalty_referrals','x.org_id=$1 and x.site_id=$2',false),
 (86,'zp_loyalty_awards','x.org_id=$1 and x.site_id=$2',false),
 (87,'zp_loyalty_benefits','x.org_id=$1 and x.site_id=$2',false),
 (88,'zp_loyalty_redemptions','x.org_id=$1 and x.site_id=$2',false),
 (89,'zp_delivery_zones','x.org_id=$1 and x.site_id=$2',false),
 (90,'zp_delivery_couriers','x.org_id=$1 and x.site_id=$2',false),
 (91,'zp_delivery_missions','x.org_id=$1 and x.site_id=$2',false),
 (92,'zp_delivery_mission_events','x.org_id=$1 and x.site_id=$2',false),
 (93,'zp_delivery_public_requests','x.org_id=$1 and x.site_id=$2',false),
 (94,'zp_work_items','x.org_id=$1 and x.site_id=$2',false),
 (95,'zp_ticket_events','x.org_id=$1 and x.site_id=$2',false),
 (96,'zp_work_messages','x.org_id=$1 and x.site_id=$2',false),
 (97,'zp_hr_requests','x.org_id=$1 and x.site_id=$2',false),
 (98,'zp_hr_decisions','x.org_id=$1 and x.site_id=$2',false),
 (99,'zp_attendance_events','x.org_id=$1 and x.site_id=$2',false),
 (100,'zp_ledger_allocations','exists(select 1 from public.zp_ledger_entries e where e.id=x.entry_id and e.org_id=$1 and e.site_id=$2)',false),
 (101,'zp_ledger_corrections','exists(select 1 from public.zp_ledger_entries e where e.id=x.original_id and e.org_id=$1 and e.site_id=$2)',false)
$cat$;
revoke all on function zipple_backup_private.catalog() from public,anon,authenticated;
grant execute on function zipple_backup_private.catalog() to service_role;
-- The donor's lock is isolated in a non-exposed schema. It accepts no table names from callers.
-- Its only elevated operation is locking this fixed catalog, after rechecking a live owner.
create function zipple_backup_private.lock_catalog(p_access text,p_site uuid) returns void
language plpgsql security definer set search_path=pg_catalog,public as $lock$
declare m public.zp_members;s record;begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 for s in select * from zipple_backup_private.catalog() order by ord loop
 execute format('lock table public.%I in share row exclusive mode nowait',s.t);
 end loop;
end $lock$;
revoke all on function zipple_backup_private.lock_catalog(text,uuid) from public,anon,authenticated;
grant execute on function zipple_backup_private.lock_catalog(text,uuid) to service_role;
-- STABLE keeps all catalog reads on the snapshot of the calling SQL statement.
-- Taking a backup or previewing it must not lock out other sites' writes.
create function zipple_backup_private.read_site(p_org uuid,p_site uuid) returns jsonb
language plpgsql stable security invoker set search_path=pg_catalog,public as $read$
declare entry record;snapshot jsonb:='{}';rows jsonb;
begin
 for entry in select * from zipple_backup_private.catalog() order by ord loop
  execute format('select coalesce(jsonb_agg(to_jsonb(x) order by to_jsonb(x)::text),''[]''::jsonb) from public.%I x where %s',entry.t,entry.scope_sql)
  into rows using p_org,p_site;
  snapshot:=snapshot||jsonb_build_object(entry.t,rows);
  if octet_length(snapshot::text)>5000000 then raise exception 'BACKUP_CAPACITY';end if;
 end loop;
 return snapshot;
end $read$;
revoke all on function zipple_backup_private.read_site(uuid,uuid) from public,anon,authenticated;
grant execute on function zipple_backup_private.read_site(uuid,uuid) to service_role;

create function public.zp_business_backup(p_access text,p_site uuid,p_op text,p_payload jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $bk$
declare m public.zp_members;s record;snap jsonb;live_site jsonb;live jsonb;h text;mid uuid;row_data jsonb;missing int:=0;existing int:=0;n int;inserted int:=0;counts jsonb:='{}';blocked jsonb:='[]';raw text;
begin
 m:=public.zp_erp_actor(p_access,p_site);if m.role_code<>'promoteur' then raise exception 'DENIED';end if;
 if p_op is null or p_op not in ('snapshot','preview','restore') or jsonb_typeof(p_payload) is distinct from 'object' then raise exception 'INVALID_INPUT';end if;
 if p_op='snapshot' then
 snap:=zipple_backup_private.read_site(m.org_id,p_site);
 raw:=snap::text;h:=encode(sha256(convert_to(raw,'UTF8')),'hex');
 insert into public.zp_business_backup_manifests(org_id,site_id,member_id,digest) values(m.org_id,p_site,m.id,h) on conflict(org_id,site_id,digest) do nothing;
 select id into mid from public.zp_business_backup_manifests where org_id=m.org_id and site_id=p_site and digest=h;
 return jsonb_build_object('format',1,'coverage','zipple_site_business_v1','organization',m.org_id,'site',p_site,'manifest_id',mid,'digest',h,'records_text',raw,'created_at',now());
 end if;
 if p_payload->>'organization' is distinct from m.org_id::text or p_payload->>'site' is distinct from p_site::text or p_payload->>'coverage' is distinct from 'zipple_site_business_v1' or p_payload->'format' is distinct from '1'::jsonb or jsonb_typeof(p_payload->'records_text') is distinct from 'string' then raise exception 'DENIED';end if;
 raw:=p_payload->>'records_text';if octet_length(raw)>5000000 then raise exception 'BACKUP_CAPACITY';end if;
 h:=encode(sha256(convert_to(raw,'UTF8')),'hex');mid:=(p_payload->>'manifest_id')::uuid;
 if h is distinct from p_payload->>'digest' or not exists(select 1 from public.zp_business_backup_manifests where id=mid and org_id=m.org_id and site_id=p_site and digest=h) then raise exception 'DOCUMENT_INTEGRITY';end if;
 snap:=raw::jsonb;if jsonb_typeof(snap) is distinct from 'object' or (select count(*) from jsonb_object_keys(snap))<>(select count(*) from zipple_backup_private.catalog()) then raise exception 'INVALID_INPUT';end if;
 if p_op='restore' then
  if p_payload->'confirmed' is distinct from 'true'::jsonb then raise exception 'INVALID_INPUT';end if;
  perform zipple_backup_private.lock_catalog(p_access,p_site);
 end if;
 live_site:=zipple_backup_private.read_site(m.org_id,p_site);
 for s in select * from zipple_backup_private.catalog() order by ord loop
 if jsonb_typeof(snap->s.t) is distinct from 'array' then raise exception 'INVALID_INPUT';end if;
 live:=live_site->s.t;
 if exists(select 1 from jsonb_array_elements(live) l where not exists(select 1 from jsonb_array_elements(snap->s.t) a where a.value=l.value)) then
 return jsonb_build_object('restore_allowed',false,'reason','newer_or_changed_data','collection',s.t,'restored',0);end if;
 n:=jsonb_array_length(snap->s.t)-jsonb_array_length(live);if n<0 then raise exception 'DOCUMENT_INTEGRITY';end if;
 if n>0 and (not s.restorable or exists(select 1 from pg_trigger where tgrelid=to_regclass('public.'||s.t) and not tgisinternal and tgenabled<>'D')) then blocked:=blocked||jsonb_build_array(s.t);end if;
 missing:=missing+n;existing:=existing+jsonb_array_length(live);counts:=counts||jsonb_build_object(s.t,n);
 end loop;
 if jsonb_array_length(blocked)>0 then return jsonb_build_object('restore_allowed',false,'reason','operational_reconciliation_required','blocked',blocked,'collections',counts,'missing',missing,'existing',existing,'restored',0);end if;
 if p_op='preview' then return jsonb_build_object('restore_allowed',true,'missing',missing,'existing',existing,'collections',counts,'restored',0);end if;
 for s in select * from zipple_backup_private.catalog() where restorable order by ord loop
 live:=live_site->s.t;
 for row_data in select a.value from jsonb_array_elements(snap->s.t) a where not exists(select 1 from jsonb_array_elements(live) l where l.value=a.value) loop
 if row_data->>'org_id' is distinct from m.org_id::text or row_data->>'site_id' is distinct from p_site::text then raise exception 'DENIED';end if;
 execute format('insert into public.%I select * from jsonb_populate_record(null::public.%I,$1)',s.t,s.t) using row_data;inserted:=inserted+1;
 end loop;
 end loop;
 -- Validate all collections again, not just the ones written. Constraints stay enabled.
 live_site:=zipple_backup_private.read_site(m.org_id,p_site);
 for s in select * from zipple_backup_private.catalog() order by ord loop
 live:=live_site->s.t;
 if jsonb_array_length(live)<>jsonb_array_length(snap->s.t) or exists(select 1 from jsonb_array_elements(snap->s.t) a where not exists(select 1 from jsonb_array_elements(live) l where l.value=a.value)) then raise exception 'DOCUMENT_INTEGRITY';end if;
 end loop;
 if inserted<>missing then raise exception 'DOCUMENT_INTEGRITY';end if;
 if inserted>0 then insert into public.zp_business_backup_restorations(manifest_id,org_id,site_id,member_id,restored) values(mid,m.org_id,p_site,m.id,inserted);end if;
 return jsonb_build_object('restore_allowed',true,'restored',inserted,'existing',existing,'collections',counts,'notifications_replayed',false);
end $bk$;
revoke all on function public.zp_business_backup(text,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.zp_business_backup(text,uuid,text,jsonb) to service_role;

-- Source docs/apps/zipple/n2-n5/guest-receipt.sql

-- Only the original unexpired guest token may read its own fully settled receipt.
-- The read-only receipt remains available after table closure, not the menu or order mutations.
create function public.zp_guest_receipt(p_guest_hash text,p_order uuid) returns jsonb
language plpgsql stable security invoker set search_path=pg_catalog,public as $$
declare o public.zp_orders;r public.zp_cash_receipts;s public.zp_credit_sales;site_name text;
 paid bigint;refund bigint:=0;credit_note bigint:=0;methods jsonb;settled_at timestamptz;
begin
 select x.* into o from public.zp_orders x join public.zp_guest_sessions g on g.id=x.guest_id and g.org_id=x.org_id and g.site_id=x.site_id
 join public.zp_sites si on si.id=x.site_id and si.org_id=x.org_id
 join public.zp_organizations org on org.id=x.org_id
 where x.id=p_order and g.token_hash=p_guest_hash and g.expires_at>now() and si.active and org.active and public.zp_operational_plan(x.org_id) is not null;
 if o.id is null then raise exception 'DENIED';end if;
 select * into r from public.zp_cash_receipts where order_id=o.id and org_id=o.org_id and site_id=o.site_id;
 if o.status='cancelled' or r.id is null or public.zp_credit_status(o.id)<>'paid' then return jsonb_build_object('available',false);end if;
 select name into site_name from public.zp_sites where id=o.site_id and org_id=o.org_id;
 if r.method='credit' then
   select * into s from public.zp_credit_sales where receipt_id=r.id and org_id=o.org_id and site_id=o.site_id;
   select coalesce(sum(amount_xaf),0),max(created_at) into paid,settled_at from public.zp_credit_payments where sale_id=s.id and org_id=o.org_id and site_id=o.site_id;
   if paid<=0 or paid is distinct from s.paid_xaf then return jsonb_build_object('available',false);end if;
   refund:=s.refunded_xaf;credit_note:=s.credit_note_xaf;
   select coalesce(jsonb_agg(to_jsonb(m) order by m.method),'[]') into methods from (select method,sum(amount_xaf) amount_xaf from public.zp_credit_payments where sale_id=s.id and org_id=o.org_id and site_id=o.site_id group by method)m;
 else
   paid:=r.amount_xaf;settled_at:=r.created_at;
   select coalesce(sum(amount_xaf),0) into refund from public.zp_cash_outflows where kind='refund' and source_id=r.id and org_id=o.org_id and site_id=o.site_id;
   if r.method='mixed' then
      select coalesce(jsonb_agg(to_jsonb(m) order by m.method),'[]') into methods from (select method,sum(amount_xaf) amount_xaf from public.zp_cash_tenders where receipt_id=r.id and org_id=o.org_id and site_id=o.site_id group by method)m;
   else methods:=jsonb_build_array(jsonb_build_object('method',r.method,'amount_xaf',paid));end if;
 end if;
 return jsonb_build_object('available',true,'receipt_id',r.id,'order_number',o.service_number,'site_name',site_name,'settled_at',settled_at,
 'total_xaf',o.total_xaf,'paid_xaf',paid,'refunded_xaf',refund,'credit_note_xaf',credit_note,'methods',methods,'lines',
 coalesce((select jsonb_agg(jsonb_build_object('name',l->>'name','qty',l->'qty','price_xaf',l->'price_xaf') order by ord) from jsonb_array_elements(o.commercial_lines) with ordinality a(l,ord)),'[]'::jsonb));
end $$;
revoke all on function public.zp_guest_receipt(text,uuid) from public,anon,authenticated;
grant execute on function public.zp_guest_receipt(text,uuid) to service_role;

do $zipple_verify$
begin
 if to_regclass('public.zp_orders') is null
 or to_regprocedure('public.zp_business_backup(text,uuid,text,jsonb)') is null
 or not has_function_privilege('service_role','public.zp_business_backup(text,uuid,text,jsonb)','EXECUTE')
 or has_function_privilege('anon','public.zp_business_backup(text,uuid,text,jsonb)','EXECUTE')
 or has_function_privilege('authenticated','public.zp_business_backup(text,uuid,text,jsonb)','EXECUTE')
 then raise exception 'ZIPPLE_HOSTED_SCHEMA_INVARIANT'; end if;
end $zipple_verify$;
notify pgrst, 'reload schema';
