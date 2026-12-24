set local lock_timeout='2s';set local statement_timeout='30s';
do $gate$ begin
if exists(select 1 from naxa_control_private.operators where active and role_code in ('finance','support')) then raise exception 'review existing scopes before promotion';end if;
if to_regclass('naxa_control_private.ba_commission_ledger') is not null or to_regprocedure('naxa_control_private.scoped_active_app(uuid)') is not null then raise exception 'unexpected prior migration';end if;
end $gate$;
-- B1/B5/B6 cross-domain scope correction. Additive helper; replace existing boundary contracts.

create function naxa_control_private.scoped_active_app(p_app uuid) returns boolean
language sql stable security definer set search_path=pg_catalog as $$
 select p_app is not null and naxa_control_private.operator_role() in ('finance','support') and exists(
 select 1 from naxa_control_private.operator_app_scopes s join famille_core.applications a on a.id=s.app_id
 where s.user_id=auth.uid() and s.app_id=p_app and s.revoked_at is null and a.status='active')
$$;
revoke all on function naxa_control_private.scoped_active_app(uuid) from public,anon,authenticated,service_role;
-- Never call the legacy unscoped dashboard for finance/support. Keep other paths unchanged.
create or replace function naxa_control_private.staff_dashboard(p_app uuid default null) returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role(); d jsonb; t naxa_control_private.operator_territories%rowtype;
begin
 if r is null then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if r in ('finance','support') then
  if p_app is not null and not naxa_control_private.scoped_active_app(p_app) then raise exception 'CONTROL_SCOPE_DENIED' using errcode='42501';end if;
  d:=jsonb_build_object('role',r,'applications',coalesce((select jsonb_agg(to_jsonb(x) order by x.display_name) from
  (select a.id,a.code,a.display_name,a.status from famille_core.applications a where naxa_control_private.scoped_active_app(a.id))x),'[]'::jsonb));
  if r='finance' then
   return d||jsonb_build_object(
    'plans',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,app_id,name,amount_fcfa,billing_period,status from famille_core.plans where naxa_control_private.scoped_active_app(app_id) and (p_app is null or app_id=p_app) order by name,id limit 200)x),'[]'::jsonb),
    'subscriptions',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,organization_id,app_id,plan_id,status,starts_at,ends_at from famille_core.subscriptions where naxa_control_private.scoped_active_app(app_id) and (p_app is null or app_id=p_app) order by created_at desc,id limit 200)x),'[]'::jsonb),
    'payments',coalesce((select jsonb_agg(to_jsonb(x)) from (select i.id,s.app_id,i.expected_amount_fcfa,i.channel,i.status,i.created_at from famille_core.payment_intents i join famille_core.subscriptions s on s.id=i.subscription_id where naxa_control_private.scoped_active_app(s.app_id) and (p_app is null or s.app_id=p_app) order by i.created_at desc,i.id limit 200)x),'[]'::jsonb));
  end if;
  return d||jsonb_build_object(
   'tickets',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,app_id,subject,description,status,created_at,updated_at from famille_core.support_tickets where deleted_at is null and naxa_control_private.scoped_active_app(app_id) and (p_app is null or app_id=p_app) order by updated_at desc,id limit 200)x),'[]'::jsonb),
   'recoveries',coalesce((select jsonb_agg(to_jsonb(x)) from (select q.id,q.app_code,q.channel,q.status,q.created_at from famille_private.recovery_requests q join famille_core.applications a on a.code=q.app_code where naxa_control_private.scoped_active_app(a.id) and (p_app is null or a.id=p_app) order by q.created_at desc,q.id limit 200)x),'[]'::jsonb));
 end if;
 d:=naxa_control_private.dashboard(p_app);
 if r in ('commercial','technical','brand_ambassador') then
  select * into t from naxa_control_private.operator_territories where user_id=auth.uid();
  if found then d:=d||jsonb_build_object('region_code',t.region_code,'territory',t.territory);end if;
  if r='technical' and (t.region_code is distinct from 'ALL' or t.territory is not null) then
   d:=d||jsonb_build_object('access_counts','[]'::jsonb,'territorial_metrics_unavailable',true);
  end if;
  -- Reserved products are informational; never returned as active application scopes.
  d:=d||jsonb_build_object('planned_assignments',coalesce((select jsonb_agg(to_jsonb(x) order by x.display_name) from
   (select a.id,a.code,a.display_name,a.status from famille_core.applications a join naxa_control_private.operator_app_scopes s on s.app_id=a.id where s.user_id=auth.uid() and s.revoked_at is null and a.status='planned')x),'[]'::jsonb));
 end if;
 return d;
end $$;
-- Write and read share the same scope predicate. No changes to the general portal livechat.
create or replace function naxa_control_private.ticket_transition(p_ticket uuid,p_expected text,p_next text,p_reason text) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
begin
 if naxa_control_private.operator_role() is distinct from 'support' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if length(coalesce(btrim(p_reason),'')) not between 10 and 300 or not coalesce((p_expected='open' and p_next='in_progress') or (p_expected='in_progress' and p_next in ('waiting_user','resolved')) or (p_expected='waiting_user' and p_next='in_progress') or (p_expected='resolved' and p_next='closed'),false) then raise exception 'CONTROL_INVALID_TRANSITION' using errcode='22023';end if;
 perform pg_advisory_xact_lock(21439,4201);
 if naxa_control_private.operator_role() is distinct from 'support' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if not exists(select 1 from famille_core.support_tickets t where t.id=p_ticket and t.deleted_at is null and naxa_control_private.scoped_active_app(t.app_id)) then raise exception 'CONTROL_SCOPE_DENIED' using errcode='42501';end if;
 update famille_core.support_tickets set status=p_next,updated_at=now() where id=p_ticket and status=p_expected and deleted_at is null and naxa_control_private.scoped_active_app(app_id);
 if not found then raise exception 'CONTROL_STALE_TICKET' using errcode='40001';end if;
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(auth.uid(),'ticket.'||p_next,p_ticket,btrim(p_reason));
 return true;
end $$;
-- Existing invoker wrappers retain their ACLs; private legacy dashboard remains inaccessible.
-- Stable product identifier for cross-module CRM/KYC selection, existing scope unchanged.
create or replace function naxa_control_private.kyc_list() returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role();
begin
 if r is null or r not in ('administrator','commercial','support') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.updated_at desc) from (
 select c.id,c.app_id,c.customer_name,c.contact_phone,c.origin,c.region_code,c.territory,c.status,c.revision,c.updated_at,p.label,p.version,a.display_name as product,
 p.required_docs,
 array(select d from unnest(p.required_docs)d where not exists(select 1 from naxa_control_private.kyc_evidence e where e.case_id=c.id and e.doc_code=d and e.revision=c.revision)) as missing_docs,
 array(select d from unnest(p.required_docs)d where not exists(select 1 from naxa_control_private.kyc_evidence e where e.case_id=c.id and e.doc_code=d and e.revision=c.revision and e.checked_at is not null)) as unchecked_docs
 from naxa_control_private.kyc_cases c join naxa_control_private.kyc_policies p on p.id=c.policy_id join famille_core.applications a on a.id=c.app_id
 where (r='administrator' or c.owner_id=auth.uid()) and naxa_control_private.kyc_scope(c.app_id,c.region_code,c.territory)
 order by c.updated_at desc,c.id limit 200)x),'[]'::jsonb);
end $$;


-- B4/B6 diagnostic only, against shared proposed schema. No payment or subscription mutations.

create function naxa_control_private.billing_reconciliation(p_app uuid default null) returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role();
begin
 if r is null or r not in ('administrator','finance') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_app is not null and not exists(select 1 from famille_core.applications a where a.id=p_app and a.status='active' and (r='administrator' or exists(select 1 from naxa_control_private.operator_app_scopes g where g.user_id=auth.uid() and g.app_id=a.id and g.revoked_at is null))) then raise exception 'CONTROL_SCOPE_DENIED' using errcode='42501';end if;
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc,x.intent_id) from (
 select i.id as intent_id,s.id as subscription_id,a.id as app_id,a.display_name as product,i.expected_amount_fcfa,i.status as intent_status,s.status as subscription_status,s.ends_at,i.created_at,m.confirmed_count,
 case when i.status in ('cancelled','rejected') then 'closed_intent'
 when m.confirmed_count>1 then 'ambiguous_payment'
 when m.confirmed_count=0 then 'payment_unconfirmed'
 when m.valid_count<>1 then 'payment_mismatch'
 when i.status<>'matched' then 'reconciliation_pending'
 else 'canonical_activation_unverified' end as reconciliation_status
 from famille_core.payment_intents i join famille_core.subscriptions s on s.id=i.subscription_id
 join famille_core.applications a on a.id=s.app_id and a.status='active'
 join lateral (
 select count(*) filter(where p.status='confirmed') as confirmed_count,
 count(*) filter(where p.status='confirmed' and p.amount_fcfa=i.expected_amount_fcfa and p.verified_at is not null and p.verified_by is not null and p.occurred_at is not null and p.occurred_at<=p.verified_at and p.verified_at<=now()) as valid_count
 from famille_core.payment_matches p where p.payment_intent_id=i.id
 )m on true
 where (p_app is null or a.id=p_app) and (r='administrator' or exists(select 1 from naxa_control_private.operator_app_scopes g where g.user_id=auth.uid() and g.app_id=a.id and g.revoked_at is null))
 order by i.created_at desc,i.id limit 200)x),'[]'::jsonb);
end $$;
create function public.naxa_control_billing_reconciliation(p_app uuid default null) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select naxa_control_private.billing_reconciliation(p_app)$$;
revoke all on function naxa_control_private.billing_reconciliation(uuid),public.naxa_control_billing_reconciliation(uuid) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.billing_reconciliation(uuid),public.naxa_control_billing_reconciliation(uuid) to authenticated;


-- B4/B6 candidate only. Owner-only staging; no Data API writer or production migration.

create table naxa_control_private.ba_plan_tiers(
 plan_id uuid primary key references famille_core.plans(id),
 tier text not null check(tier in ('access','premium')),
 mapping_reference text not null check(length(btrim(mapping_reference)) between 1 and 160)
);
create table naxa_control_private.ba_renewal_quotes(
 intent_id uuid primary key references famille_core.payment_intents(id),
 subscription_id uuid not null references famille_core.subscriptions(id),
 app_id uuid not null references famille_core.applications(id),
 plan_id uuid not null references famille_core.plans(id),
 ambassador_id uuid not null references naxa_control_private.operators(user_id),
 policy_version text not null check(policy_version='ba-renewal-caps-20261203-v2'),
 tier text not null check(tier in ('access','premium')),
 base_fcfa bigint not null check(base_fcfa>0),
 discount_fcfa bigint not null check(discount_fcfa>0 and discount_fcfa<=case tier when 'access' then 500 else 1000 end),
 payable_fcfa bigint not null check(payable_fcfa>0 and payable_fcfa=base_fcfa-discount_fcfa),
 commission_fcfa bigint not null check(commission_fcfa>=0 and commission_fcfa<=case tier when 'access' then 300 else 600 end),
 created_at timestamptz not null default clock_timestamp(),
 expires_at timestamptz not null check(expires_at>created_at)
);
-- Only an explicitly qualified canonical adapter may eventually insert this evidence.
-- Empty by default; no grant to clients or service_role in this candidate.
create table naxa_control_private.ba_renewal_evidence(
 intent_id uuid primary key references naxa_control_private.ba_renewal_quotes(intent_id),
 match_id uuid not null unique references famille_core.payment_matches(id),
 app_id uuid not null references famille_core.applications(id),
 subscription_id uuid not null references famille_core.subscriptions(id),
 plan_id uuid not null references famille_core.plans(id),
 ambassador_id uuid not null references naxa_control_private.operators(user_id),
 event_reference text not null check(length(btrim(event_reference)) between 1 and 160),
 prior_paid_at timestamptz not null,
 applied_at timestamptz not null check(applied_at>prior_paid_at),
 paid_until timestamptz not null check(paid_until>applied_at),
 eligibility_reference text not null check(length(btrim(eligibility_reference)) between 1 and 160),
 eligible_at_payment boolean not null,
 unique(app_id,event_reference)
);
create table naxa_control_private.ba_commission_ledger(
 intent_id uuid primary key references naxa_control_private.ba_renewal_quotes(intent_id),
 match_id uuid not null unique references famille_core.payment_matches(id),
 app_id uuid not null references famille_core.applications(id),
 event_reference text not null,
 ambassador_id uuid not null references naxa_control_private.operators(user_id),
 received_fcfa bigint not null check(received_fcfa>0),
 commission_fcfa bigint not null check(commission_fcfa>=0 and commission_fcfa<=received_fcfa),
 recorded_at timestamptz not null default clock_timestamp(),
 unique(app_id,event_reference)
);
alter table naxa_control_private.ba_plan_tiers enable row level security;
alter table naxa_control_private.ba_renewal_quotes enable row level security;
alter table naxa_control_private.ba_renewal_evidence enable row level security;
alter table naxa_control_private.ba_commission_ledger enable row level security;
revoke all on naxa_control_private.ba_plan_tiers,naxa_control_private.ba_renewal_quotes,naxa_control_private.ba_renewal_evidence,naxa_control_private.ba_commission_ledger from public,anon,authenticated,service_role;
create function naxa_control_private.ba_freeze_quote(p_intent uuid,p_ba uuid) returns uuid
language plpgsql set search_path=pg_catalog as $$
declare i famille_core.payment_intents%rowtype; s famille_core.subscriptions%rowtype;
 p famille_core.plans%rowtype; q naxa_control_private.ba_renewal_quotes%rowtype;
 t text; d numeric; c numeric; e bigint;
begin
 select * into i from famille_core.payment_intents where id=p_intent for update;
 if not found then raise exception 'BA_UNKNOWN_INTENT';end if;
 select * into q from naxa_control_private.ba_renewal_quotes where intent_id=p_intent;
 if found then
  if q.ambassador_id is distinct from p_ba then raise exception 'BA_QUOTE_CONFLICT';end if;
  return q.intent_id;
 end if;
 if i.status<>'pending' or i.expires_at is null or i.expires_at<=clock_timestamp() or exists(select 1 from famille_core.payment_matches where payment_intent_id=i.id) then raise exception 'BA_QUOTE_NOT_OPEN';end if;
 select * into strict s from famille_core.subscriptions where id=i.subscription_id;
 select * into strict p from famille_core.plans where id=s.plan_id and app_id=s.app_id and status='active';
 select tier into t from naxa_control_private.ba_plan_tiers where plan_id=p.id;
 if t is null then raise exception 'BA_TIER_UNAPPROVED';end if;
 if not exists(select 1 from famille_core.applications where id=s.app_id and status='active') or not exists(select 1 from naxa_control_private.operators o join naxa_control_private.operator_app_scopes g on g.user_id=o.user_id where o.user_id=p_ba and o.role_code='brand_ambassador' and o.active and g.app_id=s.app_id and g.revoked_at is null) then raise exception 'BA_SCOPE_DENIED';end if;
 d:=least(p.amount_fcfa::numeric*0.15,case t when 'access' then 500 else 1000 end);
 if d<>trunc(d) then raise exception 'ROUNDING_REQUIRED';end if;
 e:=p.amount_fcfa-d::bigint;
 c:=least(e::numeric*0.10,case t when 'access' then 300 else 600 end);
 if c<>trunc(c) then raise exception 'ROUNDING_REQUIRED';end if;
 if d<=0 or e<=0 or e<>i.expected_amount_fcfa then raise exception 'BA_PRICE_MISMATCH';end if;
 insert into naxa_control_private.ba_renewal_quotes(intent_id,subscription_id,app_id,plan_id,ambassador_id,policy_version,tier,base_fcfa,discount_fcfa,payable_fcfa,commission_fcfa,expires_at)
 values(i.id,s.id,s.app_id,p.id,p_ba,'ba-renewal-caps-20261203-v2',t,p.amount_fcfa,d::bigint,e,c::bigint,i.expires_at);
 return i.id;
end $$;
create function naxa_control_private.ba_record_commission(p_intent uuid) returns uuid
language plpgsql set search_path=pg_catalog as $$
declare i famille_core.payment_intents%rowtype; q naxa_control_private.ba_renewal_quotes%rowtype;
 e naxa_control_private.ba_renewal_evidence%rowtype; m famille_core.payment_matches%rowtype;
 l naxa_control_private.ba_commission_ledger%rowtype;
begin
 select * into i from famille_core.payment_intents where id=p_intent for update;
 if not found then raise exception 'BA_UNKNOWN_INTENT';end if;
 select * into q from naxa_control_private.ba_renewal_quotes where intent_id=p_intent;
 if not found then raise exception 'BA_MISSING_QUOTE';end if;
 select * into e from naxa_control_private.ba_renewal_evidence where intent_id=p_intent;
 if not found then raise exception 'BA_CANONICAL_EVIDENCE_REQUIRED';end if;
 select * into l from naxa_control_private.ba_commission_ledger where intent_id=p_intent;
 if found then
  if l.match_id<>e.match_id or l.event_reference<>e.event_reference then raise exception 'BA_LEDGER_CONFLICT';end if;
  return l.intent_id;
 end if;
 select * into m from famille_core.payment_matches where id=e.match_id for update;
 if not found or i.status<>'matched' or i.subscription_id<>q.subscription_id or i.expected_amount_fcfa<>q.payable_fcfa or m.payment_intent_id<>i.id or m.status<>'confirmed' or m.amount_fcfa<>q.payable_fcfa or m.verified_by is null or m.verified_at is null or m.occurred_at is null or m.occurred_at<q.created_at or m.occurred_at>q.expires_at or m.occurred_at>m.verified_at or m.verified_at>e.applied_at or e.applied_at>clock_timestamp() or (select count(*) from famille_core.payment_matches where payment_intent_id=i.id and status='confirmed')<>1 then raise exception 'BA_PAYMENT_UNVERIFIED';end if;
 if e.app_id<>q.app_id or e.subscription_id<>q.subscription_id or e.plan_id<>q.plan_id or e.ambassador_id<>q.ambassador_id or e.eligible_at_payment is not true or e.prior_paid_at>=m.occurred_at then raise exception 'BA_RENEWAL_UNVERIFIED';end if;
 insert into naxa_control_private.ba_commission_ledger(intent_id,match_id,app_id,event_reference,ambassador_id,received_fcfa,commission_fcfa)
 values(i.id,m.id,q.app_id,e.event_reference,q.ambassador_id,m.amount_fcfa,q.commission_fcfa);
 return i.id;
end $$;
revoke all on function naxa_control_private.ba_freeze_quote(uuid,uuid),naxa_control_private.ba_record_commission(uuid) from public,anon,authenticated,service_role;


-- Candidate read model only. No financial mutation or payout endpoint.

create function naxa_control_private.ba_commissions(p_app uuid default null) returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role(); u uuid:=auth.uid();
begin
 if u is null or r is null or r not in ('administrator','finance','brand_ambassador') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_app is not null and not exists(select 1 from famille_core.applications a where a.id=p_app and a.status='active' and (r='administrator' or exists(select 1 from naxa_control_private.operator_app_scopes g where g.user_id=u and g.app_id=a.id and g.revoked_at is null))) then raise exception 'CONTROL_SCOPE_DENIED' using errcode='42501';end if;
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.recorded_at desc,x.intent_id) from (
 select l.intent_id,a.display_name as product,q.tier,q.base_fcfa::text as base_fcfa,q.discount_fcfa::text as discount_fcfa,l.received_fcfa::text as received_fcfa,l.commission_fcfa::text as commission_fcfa,l.recorded_at,
 case when r in ('administrator','finance') then l.ambassador_id else null end as ambassador_id,
 'recorded_not_payout_verified'::text as status
 from naxa_control_private.ba_commission_ledger l
 join naxa_control_private.ba_renewal_quotes q on q.intent_id=l.intent_id and q.app_id=l.app_id and q.ambassador_id=l.ambassador_id
 join famille_core.applications a on a.id=l.app_id and a.status='active'
 where (p_app is null or a.id=p_app)
 and (r='administrator' or exists(select 1 from naxa_control_private.operator_app_scopes g where g.user_id=u and g.app_id=a.id and g.revoked_at is null))
 and (r<>'brand_ambassador' or l.ambassador_id=u)
 order by l.recorded_at desc,l.intent_id limit 200)x),'[]'::jsonb);
end $$;
create function public.naxa_control_ba_commissions(p_app uuid default null) returns jsonb
language sql stable security invoker set search_path=pg_catalog as $$select naxa_control_private.ba_commissions(p_app)$$;
revoke all on function naxa_control_private.ba_commissions(uuid),public.naxa_control_ba_commissions(uuid) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.ba_commissions(uuid),public.naxa_control_ba_commissions(uuid) to authenticated;


do $gate$ begin
if (select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='naxa_control_private' and c.relname in ('ba_plan_tiers','ba_renewal_quotes','ba_renewal_evidence','ba_commission_ledger') and c.relrowsecurity and not has_table_privilege('anon',c.oid,'SELECT,INSERT,UPDATE,DELETE') and not has_table_privilege('authenticated',c.oid,'SELECT,INSERT,UPDATE,DELETE') and not has_table_privilege('service_role',c.oid,'SELECT,INSERT,UPDATE,DELETE'))<>4 then raise exception 'BA ACL';end if;
if (select count(*) from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('naxa_control_billing_reconciliation','naxa_control_ba_commissions') and not p.prosecdef and not has_function_privilege('anon',p.oid,'execute') and has_function_privilege('authenticated',p.oid,'execute'))<>2 then raise exception 'RPC ACL';end if;
if has_function_privilege('authenticated','naxa_control_private.ba_freeze_quote(uuid,uuid)','execute') or has_function_privilege('service_role','naxa_control_private.ba_record_commission(uuid)','execute') or has_function_privilege('authenticated','naxa_control_private.dashboard(uuid)','execute') then raise exception 'writer or legacy access';end if;
if exists(select 1 from naxa_control_private.ba_commission_ledger) then raise exception 'unexpected commission';end if;
end $gate$;