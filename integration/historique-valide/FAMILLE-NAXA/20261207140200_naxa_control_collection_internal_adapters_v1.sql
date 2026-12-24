BEGIN;
SET LOCAL lock_timeout='2s'; SET LOCAL statement_timeout='30s';
DO $guard$ BEGIN IF (SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='naxa_control_private' AND c.relname LIKE 'collection_%' AND c.relkind='r')<>7 THEN RAISE EXCEPTION 'COLLECTION_FOUNDATION_STATE'; END IF; END $guard$;
-- Candidate, no active destination or native projection mutations.

create table naxa_control_private.collection_naxa_binding (
 singleton boolean primary key default true check(singleton),
 receiver_id uuid not null references famille_core.organizations(id) on delete restrict
);
alter table naxa_control_private.collection_naxa_binding enable row level security;
alter table naxa_control_private.collection_naxa_binding force row level security;
revoke all on naxa_control_private.collection_naxa_binding from public,anon,authenticated,service_role;
create table naxa_control_private.collection_proposal_requests (
 actor_id uuid not null, request_id uuid not null,
 version_id uuid not null references naxa_control_private.collection_receiver_versions(id),
 primary key(actor_id,request_id)
);
alter table naxa_control_private.collection_proposal_requests enable row level security;
alter table naxa_control_private.collection_proposal_requests force row level security;
revoke all on naxa_control_private.collection_proposal_requests from public,anon,authenticated,service_role;
create function naxa_control_private.collection_admin_receiver() returns uuid
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r uuid;
begin
 if auth.uid() is null or naxa_control_private.operator_role() is distinct from 'administrator' or auth.jwt()->>'aal' is distinct from 'aal2' then raise exception 'COLLECTION_ACCESS_DENIED' using errcode='42501'; end if;
 select receiver_id into r from naxa_control_private.collection_naxa_binding where singleton;
 if r is null then raise exception 'COLLECTION_NOT_CONFIGURED' using errcode='55000'; end if;
 return r;
end $$;
create function naxa_control_private.collection_admin_list() returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r uuid:=naxa_control_private.collection_admin_receiver();
begin
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.provider,x.version desc) from (
 select v.id,v.provider,v.version,v.mode,v.beneficiary,v.phone,v.merchant_code,v.created_at,
 case when a.version_id=v.id then 'active' when e.action in ('disabled','rejected') then e.action when e.action in ('verified','activated') then 'verified_inactive' else 'pending_verification' end as state
 from naxa_control_private.collection_receiver_versions v
 left join naxa_control_private.collection_receiver_active a on a.version_id=v.id
 left join lateral(select action from naxa_control_private.collection_receiver_events where version_id=v.id order by id desc limit 1)e on true
 where v.purpose='subscription' and v.receiver_id=r order by v.created_at desc limit 100)x),'[]'::jsonb);
end $$;
create function naxa_control_private.collection_admin_propose(p_request uuid,p_provider text,p_mode text,p_beneficiary text,p_phone text,p_merchant_code text) returns uuid
language plpgsql security definer set search_path=pg_catalog as $$
declare r uuid:=naxa_control_private.collection_admin_receiver(); v uuid; n integer; oldrow naxa_control_private.collection_receiver_versions%rowtype;
begin
 if p_request is null or p_provider is null or p_provider not in ('orange_money','mtn_momo') or p_mode is null or p_mode not in ('merchant','wallet') or length(coalesce(btrim(p_beneficiary),'')) not between 1 and 150 or p_phone is null or p_phone !~ '^6[0-9]{8}$' or (p_mode='merchant' and (p_merchant_code is null or p_merchant_code !~ '^[0-9]{6}$')) or (p_mode='wallet' and p_merchant_code is not null) then raise exception 'COLLECTION_INVALID_INPUT' using errcode='22023'; end if;
 -- Serialize all proposals for this protected NAXA identity, including request retries.
 perform pg_advisory_xact_lock(hashtextextended('naxa-collection:'||r::text,0));
 select version_id into v from naxa_control_private.collection_proposal_requests where actor_id=auth.uid() and request_id=p_request;
 if v is not null then
 select * into strict oldrow from naxa_control_private.collection_receiver_versions where id=v;
 if oldrow.purpose is distinct from 'subscription' or oldrow.receiver_id is distinct from r or oldrow.provider is distinct from p_provider or oldrow.mode is distinct from p_mode or oldrow.beneficiary is distinct from btrim(p_beneficiary) or oldrow.phone is distinct from p_phone or oldrow.merchant_code is distinct from p_merchant_code then raise exception 'COLLECTION_REQUEST_CONFLICT' using errcode='22023'; end if;
 return v;
 end if;
 select coalesce(max(version),0)+1 into n from naxa_control_private.collection_receiver_versions where purpose='subscription' and receiver_id=r and provider=p_provider;
 insert into naxa_control_private.collection_receiver_versions(purpose,receiver_id,provider,version,mode,beneficiary,phone,merchant_code,created_by) values('subscription',r,p_provider,n,p_mode,btrim(p_beneficiary),p_phone,p_merchant_code,auth.uid()) returning id into v;
 insert into naxa_control_private.collection_proposal_requests values(auth.uid(),p_request,v);
 return v;
end $$;
create function public.naxa_control_collection_admin_list() returns jsonb language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.collection_admin_list()$$;
-- Named arguments for PostgREST.
create function public.naxa_control_collection_admin_propose(p_request uuid,p_provider text,p_mode text,p_beneficiary text,p_phone text,p_merchant_code text) returns uuid language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.collection_admin_propose(p_request,p_provider,p_mode,p_beneficiary,p_phone,p_merchant_code)$$;
revoke all on function naxa_control_private.collection_admin_receiver(),naxa_control_private.collection_admin_list(),naxa_control_private.collection_admin_propose(uuid,text,text,text,text,text),public.naxa_control_collection_admin_list(),public.naxa_control_collection_admin_propose(uuid,text,text,text,text,text) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.collection_admin_list(),naxa_control_private.collection_admin_propose(uuid,text,text,text,text,text),public.naxa_control_collection_admin_list(),public.naxa_control_collection_admin_propose(uuid,text,text,text,text,text) to authenticated;


-- Candidate: cancel unactivated proposals only; active native accounts require coordinated revocation.

create function naxa_control_private.collection_admin_cancel(p_version uuid,p_reason text) returns uuid
language plpgsql security definer set search_path=pg_catalog as $$
declare r uuid:=naxa_control_private.collection_admin_receiver(); v uuid; last_action text;
begin
 if p_version is null or length(coalesce(btrim(p_reason),'')) not between 5 and 250 then raise exception 'COLLECTION_INVALID_INPUT' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended('naxa-collection:'||r::text,0));
 select id into v from naxa_control_private.collection_receiver_versions where id=p_version and purpose='subscription' and receiver_id=r for update;
 if v is null then raise exception 'COLLECTION_ACCESS_DENIED' using errcode='42501';end if;
 if exists(select 1 from naxa_control_private.collection_receiver_active where version_id=v) then raise exception 'COLLECTION_ACTIVE_REQUIRES_COORDINATED_REVOCATION' using errcode='55000';end if;
 select action into last_action from naxa_control_private.collection_receiver_events where version_id=v order by id desc limit 1;
 if last_action='rejected' then return v;end if;
 if last_action is not null then raise exception 'COLLECTION_ALREADY_REVIEWED' using errcode='55000';end if;
 insert into naxa_control_private.collection_receiver_events(version_id,action,actor_id,evidence_reference) values(v,'rejected',auth.uid(),btrim(p_reason));
 return v;
end $$;
create function public.naxa_control_collection_admin_cancel(p_version uuid,p_reason text) returns uuid
language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.collection_admin_cancel(p_version,p_reason)$$;
revoke all on function naxa_control_private.collection_admin_cancel(uuid,text),public.naxa_control_collection_admin_cancel(uuid,text) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.collection_admin_cancel(uuid,text),public.naxa_control_collection_admin_cancel(uuid,text) to authenticated;


-- Closed integration candidate, invoked only inside a trusted transaction after
-- independent credit verification, native account eligibility and current KYC/hold checks.
-- No grant to browser, service_role or unauthenticated clients.

create function naxa_control_private.collection_apply_native_subscription(p_evidence uuid) returns text
language plpgsql set search_path=pg_catalog as $$
declare i naxa_control_private.collection_native_intent%rowtype;
 e naxa_control_private.collection_credit_evidence%rowtype;
 q naxa_control_private.collection_application_queue%rowtype;
 z public.zp_subscription_intents%rowtype;
 l public.ly_bill_intent%rowtype;
  bootik_intent bootik.bk_payment_intents%rowtype;
 receiver_version naxa_control_private.collection_receiver_versions%rowtype;
 pid uuid; event_key text; native_event text;
begin
 select * into q from naxa_control_private.collection_application_queue where evidence_id=p_evidence for update;
 if not found then raise exception 'NO_VERIFIED_CLAIM' using errcode='22023';end if;
 select n.* into strict i from naxa_control_private.collection_credit_claim c join naxa_control_private.collection_native_intent n on n.id=c.intent_id where c.evidence_id=p_evidence;
 select * into strict e from naxa_control_private.collection_credit_evidence where id=p_evidence;
 if q.state='applied' then return q.native_event_id;end if;
 if i.purpose<>'subscription' or i.product not in ('zipple','loyable','bootik') then raise exception 'NATIVE_ADAPTER_UNAVAILABLE' using errcode='55000';end if;
 if i.product='zipple' then
  select * into z from public.zp_subscription_intents where id=i.native_id for update;
  if not found or z.provider<>e.provider or z.amount_xaf<>e.amount_fcfa or z.created_at<>i.created_at or z.status not in ('pending','confirmed') then raise exception 'NATIVE_INTENT_MISMATCH' using errcode='22023';end if;
  if exists(select 1 from public.zp_subscription_intents x where x.id<>z.id and x.provider=e.provider and x.provider_reference=e.reference and x.status='confirmed') then raise exception 'NATIVE_REFERENCE_ALREADY_USED' using errcode='23505';end if;
  if e.amount_fcfa>2147483647 then raise exception 'NATIVE_AMOUNT_INVALID' using errcode='22023';end if;
  pid:=public.zp_confirm_subscription(z.id,e.provider,e.reference,e.amount_fcfa::integer,'XAF');
  if pid is null or not exists(select 1 from public.zp_subscription_intents x join public.zp_subscription_periods p on p.id=x.period_id and p.org_id=x.org_id where x.id=z.id and x.status='confirmed' and x.provider_reference=e.reference and p.id=pid and p.plan=x.plan and p.cadence=x.cadence and p.ends_at>p.starts_at) then raise exception 'NATIVE_CONFIRMATION_MISSING';end if;
  native_event:='zipple:'||pid::text;
 elsif i.product='bootik' then
  select * into bootik_intent from bootik.bk_payment_intents where id=i.native_id for update;
  select * into strict receiver_version from naxa_control_private.collection_receiver_versions where id=i.destination_version;
  if bootik_intent.id is null or bootik_intent.channel<>e.provider or bootik_intent.amount_fcfa<>e.amount_fcfa or bootik_intent.created_at<>i.created_at or bootik_intent.state not in ('awaiting_verification','confirmed') or bootik_intent.destination<>receiver_version.phone then raise exception 'NATIVE_INTENT_MISMATCH' using errcode='22023';end if;
  if not exists(select 1 from bootik.bk_payer_proofs p join bootik.bk_merchant_proofs m on m.channel=p.channel and m.reference=p.reference where p.intent_id=bootik_intent.id and p.channel=e.provider and p.reference=e.reference and p.amount_fcfa=e.amount_fcfa and p.destination=bootik_intent.destination and m.amount_fcfa=e.amount_fcfa and m.destination=bootik_intent.destination and m.evidence_sha<>p.evidence_sha and abs(extract(epoch from (m.provider_at-e.occurred_at)))<=1800) then raise exception 'NATIVE_PROOF_MISMATCH' using errcode='22023';end if;
  pid:=bootik.bk_reconcile_subscription(bootik_intent.id);
  if pid is null or not exists(select 1 from bootik.bk_payment_intents x join bootik.bk_paid_periods p on p.id=x.paid_period_id and p.organization_id=x.organization_id and p.app_id=x.app_id where x.id=bootik_intent.id and x.state='confirmed' and p.id=pid and p.provider_reference=e.provider||':'||e.reference and p.amount_fcfa=e.amount_fcfa and p.plan=x.plan and p.revoked_at is null and p.ends_at>p.starts_at) then raise exception 'NATIVE_CONFIRMATION_MISSING';end if;
  native_event:='bootik:'||pid::text;
 else
  select * into l from public.ly_bill_intent where id=i.native_id for update;
  if not found or l.channel<>e.provider or l.amount<>e.amount_fcfa or l.created_at<>i.created_at or l.status not in ('pending','confirmed') then raise exception 'NATIVE_INTENT_MISMATCH' using errcode='22023';end if;
  if not exists(select 1 from public.ly_bill_declaration d where d.intent_id=l.id and d.channel=e.provider and d.reference=e.reference and d.payer=e.payer_phone and abs(extract(epoch from (d.occurred_at-e.occurred_at)))<=1800) then raise exception 'NATIVE_DECLARATION_MISMATCH' using errcode='22023';end if;
  event_key:='my-naxa:'||p_evidence::text;
  if not public.ly_bill_confirm(l.id,event_key,e.provider,e.reference,e.amount_fcfa) then raise exception 'NATIVE_CONFIRMATION_REFUSED';end if;
  if not exists(select 1 from public.ly_bill_intent x join public.ly_bill_payment p on p.intent_id=x.id join public.ly_bill_period b on b.intent_id=x.id and b.org_id=x.org_id where x.id=l.id and x.status='confirmed' and p.event_id=event_key and p.channel=e.provider and p.provider_ref=e.reference and p.amount=e.amount_fcfa and b.amount=e.amount_fcfa and b.plan=x.plan and b.ends_at>b.starts_at) then raise exception 'NATIVE_CONFIRMATION_MISSING';end if;
  native_event:='loyable:'||event_key;
 end if;
 update naxa_control_private.collection_application_queue set state='applied',native_event_id=native_event,applied_at=clock_timestamp() where evidence_id=p_evidence;
 return native_event;
end $$;
revoke all on function naxa_control_private.collection_apply_native_subscription(uuid) from public,anon,authenticated,service_role;


-- Reconcile already-confirmed native payments, without generating credit proof,
-- creating a period or calling an endpoint with synthetic device credentials.

create function naxa_control_private.collection_recover_native_subscription(p_evidence uuid) returns text
language plpgsql set search_path=pg_catalog as $$
declare v_intent naxa_control_private.collection_native_intent%rowtype;
 v_credit naxa_control_private.collection_credit_evidence%rowtype;
 v_queue naxa_control_private.collection_application_queue%rowtype;
 v_destination naxa_control_private.collection_receiver_versions%rowtype;
 v_event text; v_count bigint;
begin
 select * into v_queue from naxa_control_private.collection_application_queue where evidence_id=p_evidence for update;
 if not found then raise exception 'NO_VERIFIED_CLAIM' using errcode='22023';end if;
 select n.* into strict v_intent from naxa_control_private.collection_credit_claim c join naxa_control_private.collection_native_intent n on n.id=c.intent_id where c.evidence_id=p_evidence;
 select * into strict v_credit from naxa_control_private.collection_credit_evidence where id=p_evidence;
 select * into strict v_destination from naxa_control_private.collection_receiver_versions where id=v_intent.destination_version;
 if v_intent.purpose<>'subscription' or v_intent.product not in ('grillad','naxa-services') then raise exception 'NATIVE_ADAPTER_UNAVAILABLE' using errcode='55000';end if;
 if v_queue.state='applied' then return v_queue.native_event_id;end if;
 if v_intent.product='naxa-services' then
  select min('naxa-services:'||p.id::text),count(*) into v_event,v_count
  from public.ns_subscription_intents n
  join public.ns_subscription_credit_proofs p on p.intent_id=n.id
  join public.ns_subscriptions s on s.org_id=n.org_id
  where n.id=v_intent.native_id and n.status='confirmed' and n.created_at=v_intent.created_at
    and n.channel=v_credit.provider and n.amount_xaf=v_credit.amount_fcfa
    and n.transaction_reference=v_credit.reference and n.payer_number=v_credit.payer_phone
    and n.destination_reference=v_destination.phone and n.merchant_code=v_destination.merchant_code
    and p.channel=n.channel and p.transaction_reference=n.transaction_reference and p.amount_xaf=n.amount_xaf
    and p.payer_number=n.payer_number and p.destination_reference=n.destination_reference
    and p.payload_sha256~'^[0-9a-f]{64}$' and p.payload_sha256<>n.payer_sha256
    and abs(extract(epoch from(p.occurred_at-v_credit.occurred_at)))<=300
    and n.confirmed_at is not null and n.receipt_number is not null
    and n.period_end_exclusive>n.period_start and s.period_end_exclusive>=n.period_end_exclusive;
 else
  select min('grillad:'||m.id::text),count(*) into v_event,v_count
  from famille_core.payment_intents i
  join grillad_private.renewal_payment_links link on link.intent_id=i.id
  join grillad_private.central_requests q on q.id=link.request_id
  join grillad_private.subscription_intent_destinations d on d.intent=i.id
  join grillad_private.subscription_proofs debit on debit.intent=i.id and debit.level=1
  join grillad_private.subscription_proofs credit on credit.intent=i.id and credit.level=2
  join famille_core.payment_matches m on m.payment_intent_id=i.id and m.id::text=q.resolution
  join famille_core.subscriptions s on s.id=i.subscription_id and s.organization_id=q.org
  join famille_core.applications a on a.id=s.app_id and a.code='grillad'
  where i.id=v_intent.native_id and i.status='matched' and q.status='processed' and q.kind='renewal'
    and i.created_at=v_intent.created_at and i.channel=v_credit.provider and i.expected_amount_fcfa=v_credit.amount_fcfa and i.currency='FCFA'
    and d.channel=i.channel and d.reference=v_destination.phone
    and debit.actor=q.actor and credit.actor<>debit.actor
    and debit.channel=i.channel and credit.channel=i.channel and debit.destination=d.reference and credit.destination=d.reference
    and debit.normalized_reference=v_credit.reference and credit.normalized_reference=v_credit.reference
    and debit.amount=v_credit.amount_fcfa and credit.amount=v_credit.amount_fcfa
    and debit.payer_tail=v_credit.payer_phone and credit.payer_tail=v_credit.payer_phone
    and debit.evidence_hash<>credit.evidence_hash and link.evidence_hash=credit.evidence_hash
    and abs(extract(epoch from(debit.occurred_at-credit.occurred_at)))<=300
    and abs(extract(epoch from(credit.occurred_at-v_credit.occurred_at)))<=300
    and m.status='confirmed' and m.provider=i.channel and m.transaction_reference=credit.reference
    and m.amount_fcfa=credit.amount and m.verified_by=credit.actor and m.occurred_at=credit.occurred_at
    and s.ends_at>s.starts_at;
 end if;
 if v_event is null or v_count<>1 then raise exception 'NATIVE_CONFIRMATION_PENDING' using errcode='55000';end if;
 update naxa_control_private.collection_application_queue set state='applied',native_event_id=v_event,applied_at=clock_timestamp() where evidence_id=p_evidence;
 return v_event;
end $$;
revoke all on function naxa_control_private.collection_recover_native_subscription(uuid) from public,anon,authenticated,service_role;


-- Integration candidate, to be invoked only by the authenticated native LOYABLE gateway.
-- No public RPC, no new accounting entries, no payment or personal wallet launch.

create function naxa_control_private.collection_loyable_rent_options(p_actor uuid,p_org uuid,p_device uuid,p_due uuid) returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare native jsonb; d jsonb; landlord uuid; methods jsonb;
begin
 if p_actor is null or p_org is null or p_device is null or p_due is null then raise exception 'RENT_ACCESS_DENIED' using errcode='42501';end if;
 if not exists(select 1 from public.ly_auth_accounts a join public.ly_auth_personal_tenants pt on pt.account_id=a.id and pt.personal_org_id=a.org_id where a.id=p_actor and a.org_id=p_org and a.role_code='tenant' and a.active and not a.reset_pending and not a.password_change_required) then raise exception 'RENT_ACCESS_DENIED' using errcode='42501';end if;
 -- Delegate device, session-related business eligibility and due visibility to the native read.
 native:=public.ly_property_bulk(p_actor,p_org,p_device,'bulk_list','{}'::jsonb);
 if native is null or native->>'ok' is distinct from 'true' then raise exception 'RENT_ACCESS_DENIED' using errcode='42501';end if;
 select x into d from jsonb_array_elements(coalesce(native->'data'->'dues','[]'::jsonb)) x where x->>'id'=p_due::text;
 if d is null then raise exception 'RENT_ACCESS_DENIED' using errcode='42501';end if;
 select z.org_id into landlord from public.ly_property_due z join public.ly_property_lease l on l.id=z.lease_id and l.org_id=z.org_id join public.ly_auth_tenant_memberships m on m.id=l.membership_id and m.landlord_org_id=z.org_id where z.id=p_due and m.tenant_id=p_actor and m.state='active';
 if landlord is null then raise exception 'RENT_ACCESS_DENIED' using errcode='42501';end if;
 if (d->>'balance')::bigint<=0 then return jsonb_build_object('due_id',p_due,'balance',0,'methods','[]'::jsonb);end if;
 select coalesce(jsonb_agg(jsonb_build_object('provider',v.provider,'mode',v.mode,'beneficiary',v.beneficiary) order by v.provider),'[]'::jsonb) into methods from naxa_control_private.collection_receiver_active a join naxa_control_private.collection_receiver_versions v on v.id=a.version_id where a.purpose='rent' and a.receiver_id=landlord;
 return jsonb_build_object('due_id',p_due,'balance',(d->>'balance')::bigint,'methods',methods);
end $$;
-- Deliberately closed until native gateway authentication and integration tests are wired.
revoke all on function naxa_control_private.collection_loyable_rent_options(uuid,uuid,uuid,uuid) from public,anon,authenticated,service_role;


DO $verify$ BEGIN
IF (SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='naxa_control_private' AND c.relkind='r' AND c.relname LIKE 'collection_%')<>9 THEN RAISE EXCEPTION 'COLLECTION_TABLE_COUNT';END IF;
IF EXISTS(SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace CROSS JOIN (VALUES('anon'),('authenticated'),('service_role')) v(role_name) WHERE n.nspname='naxa_control_private' AND c.relkind='r' AND c.relname LIKE 'collection_%' AND (NOT c.relrowsecurity OR NOT c.relforcerowsecurity OR has_table_privilege(v.role_name,c.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER'))) THEN RAISE EXCEPTION 'COLLECTION_UNSAFE_GRANTS';END IF;
IF EXISTS(SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace CROSS JOIN (VALUES('anon'),('authenticated'),('service_role')) v(role_name) WHERE n.nspname='naxa_control_private' AND p.proname IN ('collection_apply_native_subscription','collection_recover_native_subscription','collection_loyable_rent_options','collection_claim_credit') AND has_function_privilege(v.role_name,p.oid,'EXECUTE')) THEN RAISE EXCEPTION 'COLLECTION_UNSAFE_FUNCTION';END IF;
END $verify$;
COMMIT;