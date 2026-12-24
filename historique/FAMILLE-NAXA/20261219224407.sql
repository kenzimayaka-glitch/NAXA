set local lock_timeout='3s';
create schema ns_briefing_internal;
revoke all on schema ns_briefing_internal from public,anon,authenticated,service_role;
create function ns_briefing_internal.entitlement(p_org uuid) returns text
language plpgsql stable security definer set search_path='' as $f$
declare s public.ns_subscriptions%rowtype; created timestamptz; last_paid timestamptz; first_claim timestamptz; today date:=(now() at time zone 'Africa/Douala')::date;
begin
 select created_at into created from public.ns_organizations where id=p_org and status='active';
 if not found then return 'blocked'; end if;
 select * into s from public.ns_subscriptions where org_id=p_org;
 if s.status='cancelled' then return 'blocked'; end if;
 if s.status='active' and s.period_start<=today and s.period_end_exclusive>today then return 'paid'; end if;
 if s.org_id is null and now()>=created and now()<created+interval '72 hours' then return 'trial'; end if;
 select max(confirmed_at) into last_paid from public.ns_subscription_intents where org_id=p_org and status='confirmed';
 select min(submitted_at) into first_claim from public.ns_subscription_intents where org_id=p_org and status<>'confirmed' and submitted_at is not null and submitted_at>=coalesce(last_paid,created);
 if first_claim is not null and now()>=first_claim and now()<first_claim+interval '24 hours' then return 'provisional'; end if;
 return 'blocked';
end $f$;
revoke all on function ns_briefing_internal.entitlement(uuid) from public,anon,authenticated,service_role;
create function ns_briefing_internal.can_build(p_org uuid,p_site uuid,p_actor uuid) returns boolean language sql stable set search_path='' as $f$
 select ns_briefing_internal.entitlement(p_org)<>'blocked' and exists(
 select 1 from public.ns_members m join public.ns_accounts a on a.id=m.account_id join public.ns_organizations o on o.id=m.org_id join public.ns_sites si on si.org_id=o.id and si.id=p_site
 where m.id=p_actor and m.org_id=p_org and m.status='active' and a.status='active' and not a.password_change_required and o.status='active' and si.status='active'
 and exists(select 1 from public.ns_member_scopes sc where sc.org_id=p_org and sc.member_id=m.id and sc.can_read and (sc.scope_type='organization' or (sc.scope_type='site' and sc.site_id=p_site) or (sc.scope_type='workstation' and sc.site_id=p_site and exists(select 1 from public.ns_workstations w where w.id=sc.workstation_id and w.org_id=p_org and w.site_id=p_site and w.status='active')))));
$f$;
revoke all on function ns_briefing_internal.can_build(uuid,uuid,uuid) from public,anon,authenticated,service_role;
-- Fingerprint exact role and delegated scope, including active sites/posts; revoked snapshots are not readable.
create function ns_briefing_internal.scope_hash(p_org uuid,p_actor uuid) returns text language sql stable set search_path='' as $f$
 select md5(jsonb_build_object('role',m.role_code,'mode',o.business_mode,'scopes',coalesce((select jsonb_agg(jsonb_build_array(sc.scope_type,sc.scope_id,sc.site_id,sc.workstation_id,sc.can_read,sc.can_operate,sc.can_manage) order by sc.id) from public.ns_member_scopes sc where sc.org_id=p_org and sc.member_id=p_actor),'[]'::jsonb),'sites',coalesce((select jsonb_agg(si.id order by si.id) from public.ns_sites si where si.org_id=p_org and si.status='active' and exists(select 1 from public.ns_member_scopes sc where sc.org_id=p_org and sc.member_id=p_actor and sc.can_read and (sc.scope_type='organization' or sc.site_id=si.id))),'[]'::jsonb),'posts',coalesce((select jsonb_agg(w.id order by w.id) from public.ns_workstations w where w.org_id=p_org and w.status='active' and exists(select 1 from public.ns_member_scopes sc where sc.org_id=p_org and sc.member_id=p_actor and sc.can_read and sc.scope_type='workstation' and sc.workstation_id=w.id)),'[]'::jsonb))::text) from public.ns_members m join public.ns_organizations o on o.id=m.org_id where m.id=p_actor and m.org_id=p_org;
$f$;
revoke all on function ns_briefing_internal.scope_hash(uuid,uuid) from public,anon,authenticated,service_role;
create function ns_briefing_internal.build(p_org uuid,p_site uuid,p_day date,p_actor uuid) returns jsonb language plpgsql stable set search_path='' as $f$
declare actor uuid:=p_actor; manager boolean; start_at timestamptz; stop_at timestamptz; fin jsonb; appointments jsonb; clocks jsonb; details jsonb:='{}'::jsonb; today date:=(now() at time zone 'Africa/Douala')::date; network_ids uuid[]; post_ids uuid[]; network_count integer; network_revenue numeric; network_sales numeric; current_day boolean; role_name text;
begin
 if actor is null or p_day is null or p_day>today or p_day<today-366 or not ns_briefing_internal.can_build(p_org,p_site,actor) then raise exception 'NS_BRIEFING_FORBIDDEN';end if;
 select role_code into role_name from public.ns_members where id=actor and org_id=p_org;
 -- A workstation-only manager is never treated as a whole-site manager.
 manager:=role_name in ('promoter','network_manager','site_manager') and exists(select 1 from public.ns_member_scopes sc where sc.org_id=p_org and sc.member_id=actor and sc.can_read and sc.can_manage and (sc.scope_type='organization' or (sc.scope_type='site' and sc.site_id=p_site)));
 select array_agg(distinct sc.workstation_id) into post_ids from public.ns_member_scopes sc join public.ns_workstations w on w.id=sc.workstation_id and w.org_id=p_org and w.site_id=p_site where sc.org_id=p_org and sc.member_id=actor and sc.site_id=p_site and sc.scope_type='workstation' and sc.can_read and sc.can_manage and w.status='active' and role_name in ('promoter','network_manager','site_manager','workstation_manager');
 current_day:=p_day=today;
 start_at:=p_day::timestamp at time zone 'Africa/Douala';stop_at:=(p_day+1)::timestamp at time zone 'Africa/Douala';
 if manager then select jsonb_build_object('revenue_xaf',v.revenue_xaf,'confirmed_sales_count',v.confirmed_sales_count,'uncosted_sales_count',v.uncosted_sales_count) into fin from public.ns_performance_daily v where v.org_id=p_org and v.site_id=p_site and v.performance_day=p_day; end if;
 select jsonb_build_object('scheduled_count',count(*),'completed_count',count(*) filter(where a.status='completed')) into appointments from public.ns_appointments a where a.org_id=p_org and a.site_id=p_site and a.starts_at>=start_at and a.starts_at<stop_at and (manager or a.assigned_member_id=actor);
 if exists(select 1 from public.ns_organizations o where o.id=p_org and o.status='active' and o.business_mode in ('single_site_multi_workstation','multi_site_network')) then
  select jsonb_build_object('first_clock_in',min(e.occurred_at) filter(where e.event_type='staff_clock_in'),'last_clock_out',max(e.occurred_at) filter(where e.event_type='staff_clock_out'),'event_count',count(*)) into clocks from public.ns_staff_time_events e where e.org_id=p_org and e.site_id=p_site and e.staff_member_id=actor and e.occurred_at>=start_at and e.occurred_at<stop_at and e.actor_member_id=actor;
 end if;
 -- Personal data only, even if an employee has a broad read grant.
 details:=jsonb_build_object(
 'own_commissions_xaf',(select coalesce(sum(c.commission_xaf),0) from public.ns_commission_entries c where c.org_id=p_org and c.site_id=p_site and c.member_id=actor and c.created_at>=start_at and c.created_at<stop_at and c.status in ('approved','paid')),
 'tomorrow_appointments',case when current_day then (select count(*) from public.ns_appointments a where a.org_id=p_org and a.site_id=p_site and a.starts_at>=stop_at and a.starts_at<stop_at+interval '1 day' and a.status in ('requested','booked','confirmed','arrived') and (manager or a.assigned_member_id=actor)) else null end,
 'tomorrow_shifts',case when current_day and exists(select 1 from public.ns_organizations o where o.id=p_org and o.status='active' and o.business_mode in ('single_site_multi_workstation','multi_site_network')) then (select count(*) from public.ns_roster_shifts r where r.org_id=p_org and r.site_id=p_site and r.member_id=actor and r.status='published' and r.starts_at>=stop_at and r.starts_at<stop_at+interval '1 day') else null end,
 'post_appointments',case when post_ids is not null and not manager then (select count(*) from public.ns_appointments a where a.org_id=p_org and a.site_id=p_site and a.workstation_id=any(post_ids) and a.starts_at>=start_at and a.starts_at<stop_at) else null end,
 'post_completed',case when post_ids is not null and not manager then (select count(*) from public.ns_appointments a where a.org_id=p_org and a.site_id=p_site and a.workstation_id=any(post_ids) and a.starts_at>=start_at and a.starts_at<stop_at and a.status='completed') else null end);
 if manager then
  details:=details||jsonb_build_object(
   'receipts_xaf',(select coalesce(sum(p.amount_xaf),0) from public.ns_payments p where p.org_id=p_org and p.site_id=p_site and p.status='confirmed' and p.confirmed_at>=start_at and p.confirmed_at<stop_at),
   'pending_payments_xaf',case when current_day then (select coalesce(sum(p.amount_xaf),0) from public.ns_payments p where p.org_id=p_org and p.site_id=p_site and p.status='pending' and p.created_at>=start_at and p.created_at<stop_at) else null end,
   'expenses_xaf',(select coalesce(sum(e.amount_xaf),0) from public.ns_expenses e where e.org_id=p_org and e.site_id=p_site and e.created_at>=start_at and e.created_at<stop_at),
   'gross_profit_xaf',(select v.gross_profit_xaf from public.ns_performance_daily v where v.org_id=p_org and v.site_id=p_site and v.performance_day=p_day and v.gross_profit_xaf>=0),
   'objective_xaf',(select v.target_revenue_xaf from public.ns_performance_objectives v where v.org_id=p_org and v.site_id=p_site and v.period_type='daily' and v.period_start=p_day order by v.version desc limit 1),
   'cash_closed',(select count(*) from public.ns_cash_sessions c where c.org_id=p_org and c.site_id=p_site and c.closed_at>=start_at and c.closed_at<stop_at and c.status in ('closed','reviewed')),
   'cash_variances',(select count(*) from public.ns_cash_sessions c where c.org_id=p_org and c.site_id=p_site and c.closed_at>=start_at and c.closed_at<stop_at and c.variance_xaf<>0),
   'new_customers',(select count(*) from public.ns_customers c where c.org_id=p_org and c.site_id=p_site and c.created_at>=start_at and c.created_at<stop_at),
   'loyalty_rewards',(select count(*) from public.ns_loyalty_events e where e.org_id=p_org and e.site_id=p_site and e.created_at>=start_at and e.created_at<stop_at and e.event_type='reward_earned'),
   'support_requests',(select count(*) from public.ns_support_requests r where r.org_id=p_org and r.site_id=p_site and r.created_at>=start_at and r.created_at<stop_at),
   'completed_work',(select count(distinct e.record_id) from public.ns_management_record_events e join public.ns_management_records r on r.id=e.record_id and r.org_id=e.org_id and r.site_id=e.site_id where e.org_id=p_org and e.site_id=p_site and r.record_type in ('work_order','repair_order','service_order') and e.to_status in ('delivered','closed') and e.occurred_at>=start_at and e.occurred_at<stop_at),
   'supplier_payments_xaf',(select coalesce(sum(p.amount_xaf),0) from public.ns_supplier_payments p where p.org_id=p_org and p.site_id=p_site and p.paid_at>=start_at and p.paid_at<stop_at),
   'receivables_xaf',case when current_day then (select coalesce(sum(r.amount_xaf-r.paid_xaf),0) from public.ns_management_records r where r.org_id=p_org and r.site_id=p_site and r.record_type='customer_receivable' and r.status in ('open','partial')) else null end,
   'followups_due',case when current_day then (select count(*) from public.ns_customer_followups r where r.org_id=p_org and r.site_id=p_site and r.status='active' and r.next_due_at<stop_at) else null end,
   'stock_low',case when current_day then (select count(*) from public.ns_inventory_items i where i.org_id=p_org and i.site_id=p_site and i.active and i.quantity<=i.reorder_level) else null end,
   'purchase_open',case when current_day then (select count(*) from public.ns_purchase_documents r where r.org_id=p_org and r.site_id=p_site and r.status in ('ordered','partially_received')) else null end,
   'supplier_debt_xaf',case when current_day then (select coalesce(sum(r.received_total_xaf-r.paid_total_xaf),0) from public.ns_purchase_documents r where r.org_id=p_org and r.site_id=p_site and r.status<>'cancelled') else null end,
   'supplier_overdue_xaf',case when current_day then (select coalesce(sum(r.received_total_xaf-r.paid_total_xaf),0) from public.ns_purchase_documents r where r.org_id=p_org and r.site_id=p_site and r.status<>'cancelled' and r.due_at<now()) else null end,
   'work_open',case when current_day then (select count(*) from public.ns_management_records r where r.org_id=p_org and r.site_id=p_site and r.record_type in ('work_order','repair_order','service_order') and r.status not in ('closed','delivered','cancelled','rejected','paid')) else null end,
   'work_overdue',case when current_day then (select count(*) from public.ns_management_records r where r.org_id=p_org and r.site_id=p_site and r.record_type in ('work_order','repair_order','service_order') and r.status not in ('closed','delivered','cancelled','rejected','paid') and r.due_at<now()) else null end,
   'pressing_open',case when current_day then (select count(*) from public.ns_pressing_orders r where r.org_id=p_org and r.site_id=p_site and r.status in ('received','in_progress','ready')) else null end,
   'pressing_overdue',case when current_day then (select count(*) from public.ns_pressing_orders r where r.org_id=p_org and r.site_id=p_site and r.status in ('received','in_progress','ready') and r.promised_at<now()) else null end);
  if role_name in ('promoter','network_manager') then
   select array_agg(si.id order by si.id) into network_ids from public.ns_sites si where si.org_id=p_org and si.status='active' and exists(select 1 from public.ns_member_scopes sc where sc.org_id=p_org and sc.member_id=actor and sc.can_read and sc.can_manage and (sc.scope_type='organization' or (sc.scope_type='site' and sc.site_id=si.id)));
   select count(*),sum(v.revenue_xaf),sum(v.confirmed_sales_count) into network_count,network_revenue,network_sales from public.ns_performance_daily v where v.org_id=p_org and v.site_id=any(network_ids) and v.performance_day=p_day;
   details:=details||jsonb_build_object('network_sites',cardinality(network_ids),'network_revenue_xaf',case when network_count=cardinality(network_ids) then network_revenue else null end,'network_sales',case when network_count=cardinality(network_ids) then network_sales else null end);
  end if;
 end if;
 return jsonb_build_object('day',p_day,'generated_at',now(),'scope',case when manager then 'site' else 'personal' end,'finance',fin,'appointments',appointments,'personal_clock_events',clocks,'details',details,'coverage','partial_confirmed_server_facts');
end $f$;
revoke all on function ns_briefing_internal.build(uuid,uuid,date,uuid) from public,anon,authenticated,service_role;
create or replace function public.ns_daily_briefing(p_org uuid,p_site uuid,p_day date) returns jsonb language plpgsql stable security definer set search_path='' as $f$
declare actor uuid:=public.ns_current_member_id(p_org);
begin
 if auth.uid() is null or actor is null or public.ns_erp_access_reason(p_org)='blocked' then raise exception 'NS_BRIEFING_FORBIDDEN';end if;
 return ns_briefing_internal.build(p_org,p_site,p_day,actor);
end $f$;
revoke all on function public.ns_daily_briefing(uuid,uuid,date) from public,anon,authenticated;
grant execute on function public.ns_daily_briefing(uuid,uuid,date) to authenticated;

-- DRAFT ONLY; requires v11. Server-generated snapshots, private per member.

create table public.ns_briefing_archives(
 id uuid primary key,org_id uuid not null,site_id uuid not null,member_id uuid not null,
 period_start date not null,period_end date not null,scope text not null check(scope in ('site','personal')),
 scope_hash text not null,snapshot jsonb not null check(jsonb_typeof(snapshot)='array'),created_at timestamptz not null default now(),
 foreign key(site_id,org_id) references public.ns_sites(id,org_id),
 foreign key(member_id,org_id) references public.ns_members(id,org_id),
 check(period_end-period_start between 0 and 365),check(jsonb_array_length(snapshot)=period_end-period_start+1)
);
create index ns_briefing_archives_owner_idx on public.ns_briefing_archives(org_id,site_id,member_id,created_at desc);
alter table public.ns_briefing_archives enable row level security;
revoke all on public.ns_briefing_archives from public,anon,authenticated;
grant select,insert,delete on public.ns_briefing_archives to service_role;
-- Bounded range, same per-day authorization and no alternate data source.
create function public.ns_briefing_period(p_org uuid,p_site uuid,p_start date,p_end date) returns jsonb language plpgsql stable security definer set search_path='' as $fn$
declare today date:=(now() at time zone 'Africa/Douala')::date;d date;fact jsonb;facts jsonb:='[]'::jsonb;v_scope text;
begin
 if auth.uid() is null or public.ns_current_member_id(p_org) is null or p_start is null or p_end is null or p_end-p_start not between 0 and 365 or p_start<today-366 or p_end>today then raise exception 'NS_BRIEFING_PERIOD_FORBIDDEN';end if;
 d:=p_start;
 while d<=p_end loop
  fact:=public.ns_daily_briefing(p_org,p_site,d);
  if v_scope is null then v_scope:=fact->>'scope';elsif v_scope is distinct from fact->>'scope' then raise exception 'NS_BRIEFING_PERIOD_SCOPE';end if;
  facts:=facts||jsonb_build_array(fact);d:=d+1;
 end loop;
 return facts;
end $fn$;
revoke all on function public.ns_briefing_period(uuid,uuid,date,date) from public,anon,authenticated;
grant execute on function public.ns_briefing_period(uuid,uuid,date,date) to authenticated;
create function public.ns_archive_briefing(p_org uuid,p_site uuid,p_id uuid,p_start date,p_end date) returns jsonb language plpgsql security definer set search_path='' as $fn$
declare actor uuid; fact jsonb; snapshots jsonb:='[]'::jsonb; d date; v_scope text; old public.ns_briefing_archives%rowtype; today date:=(now() at time zone 'Africa/Douala')::date;
begin
 actor:=public.ns_current_member_id(p_org);
 if auth.uid() is null or actor is null or p_id is null or p_start is null or p_end is null or p_end-p_start not between 0 and 365 or p_start<today-366 or p_end>=today then raise exception 'NS_ARCHIVE_INVALID_OR_FORBIDDEN';end if;
 v_scope:=public.ns_daily_briefing(p_org,p_site,p_end)->>'scope';
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(p_org::text||':'||p_site::text||':'||actor::text||':briefing-archive',0));
 select * into old from public.ns_briefing_archives where id=p_id;
 if found then
  if old.org_id<>p_org or old.site_id<>p_site or old.member_id<>actor or old.scope<>v_scope or old.scope_hash<>ns_briefing_internal.scope_hash(p_org,actor) or old.period_start<>p_start or old.period_end<>p_end then raise exception 'NS_ARCHIVE_CONFLICT';end if;
  return jsonb_build_object('id',p_id,'scope',old.scope,'period_start',old.period_start,'period_end',old.period_end,'created_at',old.created_at);
 end if;
 if (select count(*) from public.ns_briefing_archives where org_id=p_org and site_id=p_site and member_id=actor)>=100 then raise exception 'NS_ARCHIVE_LIMIT';end if;
 d:=p_start;while d<=p_end loop
  fact:=public.ns_daily_briefing(p_org,p_site,d);if fact->>'scope'<>v_scope then raise exception 'NS_ARCHIVE_SCOPE_CHANGED';end if;
  snapshots:=snapshots||jsonb_build_array(fact);d:=d+1;
 end loop;
 insert into public.ns_briefing_archives(id,org_id,site_id,member_id,period_start,period_end,scope,scope_hash,snapshot) values(p_id,p_org,p_site,actor,p_start,p_end,v_scope,ns_briefing_internal.scope_hash(p_org,actor),snapshots) returning * into old;
 return jsonb_build_object('id',old.id,'scope',old.scope,'period_start',old.period_start,'period_end',old.period_end,'created_at',old.created_at);
end $fn$;
create function public.ns_list_briefing_archives(p_org uuid,p_site uuid) returns jsonb language plpgsql stable security definer set search_path='' as $fn$
declare actor uuid; v_scope text; today date:=(now() at time zone 'Africa/Douala')::date;
begin
 actor:=public.ns_current_member_id(p_org);if auth.uid() is null or actor is null then raise exception 'NS_ARCHIVE_FORBIDDEN';end if;
 v_scope:=public.ns_daily_briefing(p_org,p_site,today)->>'scope';
 return coalesce((select jsonb_agg(to_jsonb(q) order by q.created_at desc,q.id) from(select id,scope,period_start,period_end,created_at from public.ns_briefing_archives where org_id=p_org and site_id=p_site and member_id=actor and scope=v_scope and scope_hash=ns_briefing_internal.scope_hash(p_org,actor) order by created_at desc,id limit 100) q),'[]'::jsonb);
end $fn$;
create function public.ns_read_briefing_archive(p_org uuid,p_site uuid,p_id uuid) returns jsonb language plpgsql stable security definer set search_path='' as $fn$
declare actor uuid; v_scope text; today date:=(now() at time zone 'Africa/Douala')::date; a public.ns_briefing_archives%rowtype;
begin
 actor:=public.ns_current_member_id(p_org);if auth.uid() is null or actor is null then raise exception 'NS_ARCHIVE_FORBIDDEN';end if;
 v_scope:=public.ns_daily_briefing(p_org,p_site,today)->>'scope';
 select * into a from public.ns_briefing_archives where id=p_id and org_id=p_org and site_id=p_site and member_id=actor and scope=v_scope and scope_hash=ns_briefing_internal.scope_hash(p_org,actor);
 if not found then raise exception 'NS_ARCHIVE_FORBIDDEN';end if;
 return jsonb_build_object('id',a.id,'scope',a.scope,'period_start',a.period_start,'period_end',a.period_end,'created_at',a.created_at,'snapshot',a.snapshot);
end $fn$;
create function public.ns_delete_briefing_archive(p_org uuid,p_site uuid,p_id uuid) returns boolean language plpgsql security definer set search_path='' as $fn$
declare actor uuid;
begin
 actor:=public.ns_current_member_id(p_org);if auth.uid() is null or actor is null then raise exception 'NS_ARCHIVE_FORBIDDEN';end if;
 perform public.ns_daily_briefing(p_org,p_site,(now() at time zone 'Africa/Douala')::date);
 delete from public.ns_briefing_archives where id=p_id and org_id=p_org and site_id=p_site and member_id=actor;
 return true;
end $fn$;
revoke all on function public.ns_archive_briefing(uuid,uuid,uuid,date,date),public.ns_list_briefing_archives(uuid,uuid),public.ns_read_briefing_archive(uuid,uuid,uuid),public.ns_delete_briefing_archive(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.ns_archive_briefing(uuid,uuid,uuid,date,date),public.ns_list_briefing_archives(uuid,uuid),public.ns_read_briefing_archive(uuid,uuid,uuid),public.ns_delete_briefing_archive(uuid,uuid,uuid) to authenticated;

-- DRAFT ONLY: archive completion emits a real private in-app notification, not a push delivery claim.

create function public.ns_briefing_archive_notice() returns trigger language plpgsql security definer set search_path='' as $fn$
declare notice uuid;
begin
 insert into public.ns_notification_outbox(org_id,site_id,recipient_member_id,channel,event_code,idempotency_key,payload_redacted,status,sent_at)
 values(new.org_id,new.site_id,new.member_id,'in_app','briefing_archive_ready','briefing-archive:'||new.id::text,'{}'::jsonb,'sent',now())
 on conflict(org_id,channel,idempotency_key) do nothing returning id into notice;
 if notice is not null then
  insert into public.ns_notification_inbox(org_id,site_id,member_id,notification_id,event_code,payload_redacted,status,sent_at)
  values(new.org_id,new.site_id,new.member_id,notice,'briefing_archive_ready','{}'::jsonb,'sent',now())
  on conflict(notification_id,member_id) do nothing;
 end if;
 return new;
end $fn$;
revoke all on function public.ns_briefing_archive_notice() from public,anon,authenticated,service_role;
create trigger ns_briefing_archive_ready after insert on public.ns_briefing_archives for each row execute function public.ns_briefing_archive_notice();

-- DRAFT ONLY. Opt-in recurring private in-app reminders. No financial payload, no push-delivery claim.

create table public.ns_briefing_reminders(
 org_id uuid not null,site_id uuid not null,member_id uuid not null,mode text not null check(mode in ('off','daily','weekly')),
 updated_at timestamptz not null default now(),primary key(org_id,site_id,member_id),
 foreign key(site_id,org_id) references public.ns_sites(id,org_id),foreign key(member_id,org_id) references public.ns_members(id,org_id)
);
alter table public.ns_briefing_reminders enable row level security;
revoke all on public.ns_briefing_reminders from public,anon,authenticated;
grant select,insert,update on public.ns_briefing_reminders to service_role;
create function public.ns_set_briefing_reminder(p_org uuid,p_site uuid,p_mode text) returns jsonb language plpgsql security definer set search_path='' as $fn$
declare actor uuid:=public.ns_current_member_id(p_org);
begin
 if auth.uid() is null or actor is null or p_mode is null or p_mode not in ('off','daily','weekly') then raise exception 'NS_BRIEFING_REMINDER_FORBIDDEN';end if;
 perform public.ns_daily_briefing(p_org,p_site,(now() at time zone 'Africa/Douala')::date);
 insert into public.ns_briefing_reminders(org_id,site_id,member_id,mode) values(p_org,p_site,actor,p_mode)
 on conflict(org_id,site_id,member_id) do update set mode=excluded.mode,updated_at=now();
 return jsonb_build_object('mode',p_mode);
end $fn$;
revoke all on function public.ns_set_briefing_reminder(uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.ns_set_briefing_reminder(uuid,uuid,text) to authenticated;

create function ns_briefing_internal.phase_at(p_at timestamptz) returns text language sql stable set search_path='' as $fn$
 select case when extract(hour from p_at at time zone 'Africa/Douala')<12 then 'morning' when extract(hour from p_at at time zone 'Africa/Douala')<18 then 'intermediate' else 'evening' end
$fn$;
revoke all on function ns_briefing_internal.phase_at(timestamptz) from public,anon,authenticated,service_role;
create table ns_briefing_internal.moments(
 org_id uuid not null,site_id uuid not null,member_id uuid not null,day date not null,phase text not null check(phase in ('morning','intermediate','evening')),
 scope_hash text not null,snapshot jsonb not null,created_at timestamptz not null default now(),
 primary key(org_id,site_id,member_id,day,phase,scope_hash),
 foreign key(site_id,org_id) references public.ns_sites(id,org_id),foreign key(member_id,org_id) references public.ns_members(id,org_id)
);
alter table ns_briefing_internal.moments enable row level security;
revoke all on ns_briefing_internal.moments from public,anon,authenticated,service_role;
create function ns_briefing_internal.capture(p_org uuid,p_site uuid,p_actor uuid,p_day date,p_phase text) returns jsonb language plpgsql set search_path='' as $fn$
declare today date:=(now() at time zone 'Africa/Douala')::date; h text; report jsonb;
begin
 if p_day is null or p_day>today or p_day<today-366 or p_phase is null or p_phase not in ('morning','intermediate','evening') or not ns_briefing_internal.can_build(p_org,p_site,p_actor) then raise exception 'NS_BRIEFING_MOMENT_FORBIDDEN';end if;
 h:=ns_briefing_internal.scope_hash(p_org,p_actor);
 select snapshot into report from ns_briefing_internal.moments where org_id=p_org and site_id=p_site and member_id=p_actor and day=p_day and phase=p_phase and scope_hash=h;
 if found then return report;end if;
 if p_day<>today or p_phase<>ns_briefing_internal.phase_at(now()) then raise exception 'NS_BRIEFING_MOMENT_UNAVAILABLE';end if;
 report:=ns_briefing_internal.build(p_org,p_site,p_day,p_actor)||jsonb_build_object('phase',p_phase,'snapshot_version',1);
 insert into ns_briefing_internal.moments(org_id,site_id,member_id,day,phase,scope_hash,snapshot) values(p_org,p_site,p_actor,p_day,p_phase,h,report) on conflict do nothing;
 select snapshot into report from ns_briefing_internal.moments where org_id=p_org and site_id=p_site and member_id=p_actor and day=p_day and phase=p_phase and scope_hash=h;
 if not found then raise exception 'NS_BRIEFING_MOMENT_UNAVAILABLE';end if;
 return report;
end $fn$;
revoke all on function ns_briefing_internal.capture(uuid,uuid,uuid,date,text) from public,anon,authenticated,service_role;
create function public.ns_read_briefing_moment(p_org uuid,p_site uuid,p_day date,p_phase text) returns jsonb language plpgsql security definer set search_path='' as $fn$
declare actor uuid:=public.ns_current_member_id(p_org);
begin
 if auth.uid() is null or actor is null or public.ns_erp_access_reason(p_org)='blocked' then raise exception 'NS_BRIEFING_MOMENT_FORBIDDEN';end if;
 return ns_briefing_internal.capture(p_org,p_site,actor,p_day,p_phase);
end $fn$;
revoke all on function public.ns_read_briefing_moment(uuid,uuid,date,text) from public,anon,authenticated;
grant execute on function public.ns_read_briefing_moment(uuid,uuid,date,text) to authenticated;

create function public.ns_emit_due_briefing_reminders() returns integer language plpgsql security definer set search_path='' as $fn$
declare today date:=(now() at time zone 'Africa/Douala')::date; current_phase text:=ns_briefing_internal.phase_at(now());n integer:=0;r record;notice uuid;k text;
begin
 -- Three distinct current moments; no fabricated catch-up snapshots. Preference and entitlement are rechecked.
 if extract(hour from now() at time zone 'Africa/Douala')<7 then return 0;end if;
 for r in select x.* from public.ns_briefing_reminders x
 where (x.mode='daily' or (x.mode='weekly' and extract(isodow from today)=1))
 and ns_briefing_internal.can_build(x.org_id,x.site_id,x.member_id)
 and not exists(select 1 from public.ns_notification_outbox o where o.org_id=x.org_id and o.channel='in_app' and o.idempotency_key='briefing-moment:'||x.site_id::text||':'||x.member_id::text||':'||today::text||':'||current_phase)
 order by x.org_id,x.site_id,x.member_id limit 100 for share of x loop
  perform ns_briefing_internal.capture(r.org_id,r.site_id,r.member_id,today,current_phase);
  k:='briefing-moment:'||r.site_id::text||':'||r.member_id::text||':'||today::text||':'||current_phase;
  notice:=null;
  insert into public.ns_notification_outbox(org_id,site_id,recipient_member_id,channel,event_code,idempotency_key,payload_redacted,status,sent_at)
  values(r.org_id,r.site_id,r.member_id,'in_app','briefing_reminder',k,'{}'::jsonb,'sent',now())
  on conflict(org_id,channel,idempotency_key) do nothing returning id into notice;
  if notice is not null then
   insert into public.ns_notification_inbox(org_id,site_id,member_id,notification_id,event_code,payload_redacted,status,sent_at)
   values(r.org_id,r.site_id,r.member_id,notice,'briefing_reminder','{}'::jsonb,'sent',now()) on conflict(notification_id,member_id) do nothing;
   n:=n+1;
  end if;
 end loop;
 return n;
end $fn$;
revoke all on function public.ns_emit_due_briefing_reminders() from public,anon,authenticated;
grant execute on function public.ns_emit_due_briefing_reminders() to service_role;

select cron.schedule('ns-operational-briefing-reminders','*/15 * * * *','select public.ns_emit_due_briefing_reminders();');