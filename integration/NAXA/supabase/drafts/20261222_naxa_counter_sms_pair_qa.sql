-- QA DRAFT ONLY. Not a migration for automatic deployment. Candidate double-SMS review,
-- using the existing authenticated merchant receiver and parser. Does NOT confirm or
-- finalize a sale, consume shared evidence, issue a receipt, or connect the POS to a new provider.
begin;
create table public.naxa_counter_sms_intents_qa (
  id uuid primary key default gen_random_uuid(),
  sale_id uuid not null unique references public.ventes(id),
  pharmacie_id uuid not null,
  cashier_id uuid not null,
  client_id uuid not null,
  channel text not null check(channel in ('mtn_momo','orange_money')),
  amount integer not null check(amount>0),
  destination_snapshot jsonb not null,
  cart_snapshot jsonb not null,
  created_at timestamptz not null default clock_timestamp(),
  expires_at timestamptz not null,
  review_status text not null default 'prepared' check(review_status in ('prepared','paired_review')),
  operator_reference text unique,
  payer_hash text unique,
  merchant_evidence_id uuid unique
);
alter table public.naxa_counter_sms_intents_qa enable row level security;
revoke all on public.naxa_counter_sms_intents_qa from public,anon,authenticated;
grant select,insert,update on public.naxa_counter_sms_intents_qa to service_role;

create function public.naxa_counter_sms_intent_qa(p_sale uuid,p_channel text)
returns jsonb language plpgsql security definer set search_path='' as $fn$
declare v public.ventes%rowtype; d public.naxa_merchant_payment_destinations%rowtype;
  i public.naxa_counter_sms_intents_qa%rowtype; cart jsonb;
begin
  if auth.uid() is null or p_channel is null or p_channel not in ('mtn_momo','orange_money') then raise exception 'scope'; end if;
  select * into v from public.ventes where id=p_sale for update;
  if not found or v.statut<>'brouillon' or v.created_by is distinct from auth.uid()
    or v.client_id is null or v.total_net<=0 or public.naxa_caisse_actor_for_pharmacy(v.pharmacie_id) is not true
    or not exists(select 1 from public.caisses_sessions cs join public.caisses c on c.id=cs.caisse_id
      where cs.id=v.caisse_session_id and cs.statut='ouverte' and cs.ouvert_par=auth.uid()
      and c.actif and c.pharmacie_id=v.pharmacie_id)
    or exists(select 1 from public.vente_paiements where vente_id=v.id)
  then raise exception 'scope, client or basket not eligible'; end if;
  select jsonb_agg(jsonb_build_array(id,produit_id,quantite,prix_unitaire) order by id) into cart
  from public.vente_lignes where vente_id=v.id;
  if cart is null then raise exception 'empty basket'; end if;
  select * into d from public.naxa_merchant_payment_destinations
    where pharmacie_id=v.pharmacie_id and partner_id is null and canal=p_channel and is_active
      and merchant_code ~ '^[0-9]{6}$';
  if not found then raise exception 'merchant missing'; end if;
  select * into i from public.naxa_counter_sms_intents_qa where sale_id=v.id for update;
  if found then
    if i.channel<>p_channel or i.amount<>v.total_net or i.cart_snapshot<>cart or i.client_id<>v.client_id
      or i.expires_at<=clock_timestamp() then raise exception 'intent requires manual review'; end if;
  else
    insert into public.naxa_counter_sms_intents_qa(sale_id,pharmacie_id,cashier_id,client_id,channel,amount,destination_snapshot,cart_snapshot,expires_at)
      values(v.id,v.pharmacie_id,auth.uid(),v.client_id,p_channel,v.total_net,
        jsonb_build_object('id',d.id,'merchant_phone',d.merchant_phone,'merchant_name',d.merchant_name,'merchant_code',d.merchant_code),
        cart,clock_timestamp()+interval '10 minutes') returning * into i;
  end if;
  return jsonb_build_object('id',i.id,'sale_id',v.id,'amount',i.amount,'currency','XAF','status',i.review_status,'payable',false);
end $fn$;
revoke all on function public.naxa_counter_sms_intent_qa(uuid,text) from public,anon,authenticated;
grant execute on function public.naxa_counter_sms_intent_qa(uuid,text) to authenticated;

-- Caller exclusively service_role. A future protected payer intake must authenticate p_client
-- against sale's client; parse raw voluntary SMS via shared server parser; supply structured proof;
-- no browser/client can call this QA RPC directly. No financial confirmation by this function.
-- A retry must not extend either window. Orange debit messages without
-- an operator timestamp remain bounded by the original QR expiry.
create function private.naxa_counter_windows_qa(created timestamptz,expires timestamptz,
  channel text,debit jsonb,received timestamptz,at_time timestamptz)
returns boolean language plpgsql set search_path='' as $window$
declare paid timestamptz;
begin
 if created is null or expires is null or at_time is null or received is null
    or channel is null or debit is null or channel not in ('mtn_momo','orange_money')
    or at_time>=expires or at_time<created or at_time>=created+interval '10 minutes'
    or received<created or received<at_time-interval '5 minutes'
    or received>at_time+interval '1 minute'
 then return false; end if;
 if channel='orange_money' and debit->>'occurredAt' is null then return true; end if;
 if not coalesce(pg_input_is_valid(debit->>'occurredAt','timestamp with time zone'),false) then return false; end if;
 paid:=(debit->>'occurredAt')::timestamptz;
 return paid>=greatest(created-interval '1 minute',at_time-interval '10 minutes')
    and paid<=at_time+interval '1 minute';
end $window$;
revoke all on function private.naxa_counter_windows_qa(timestamptz,timestamptz,text,jsonb,timestamptz,timestamptz) from public,anon,authenticated,service_role;

create function public.naxa_counter_sms_pair_review_qa(p_intent uuid,p_client uuid,p_debit jsonb)
returns text language plpgsql security definer set search_path='' as $fn$
declare
 i public.naxa_counter_sms_intents_qa%rowtype;
 v public.ventes%rowtype;
 e public.naxa_payment_evidence_intake%rowtype;
 cart jsonb;
 ref text:=upper(regexp_replace(coalesce(p_debit->>'reference',''),'[^A-Za-z0-9]','','g'));
 hash text:=p_debit->>'sha256';
 payer_phone text:=regexp_replace(coalesce(p_debit->>'payerNumber',''),'[^0-9]','','g');
 merchant_phone text;
 event_count integer;
begin
 if auth.role() is distinct from 'service_role' then raise exception 'service only'; end if;
 if length(ref) not between 5 and 120 or hash is null or hash !~ '^[a-f0-9]{64}$'
   or p_debit->>'source' is distinct from 'authenticated_voluntary_sms_share'
   or p_debit->>'direction' is distinct from 'payer_debit' or p_debit->>'success' is distinct from 'true'
   or p_debit->>'quality' is distinct from 'complete' or p_debit->>'parser' is distinct from 'rules'
 then return 'manual_review'; end if;
 -- Same reference lock as existing delivery/universe reducers; do not create a new independent lock key.
 perform pg_advisory_xact_lock(hashtextextended(ref,0));
 select * into i from public.naxa_counter_sms_intents_qa where id=p_intent for update;
 if not found or i.client_id is distinct from p_client then return 'manual_review'; end if;
 if i.review_status='paired_review' and (i.operator_reference is distinct from ref or i.payer_hash is distinct from hash)
 then return 'manual_review'; end if;
 if i.expires_at<=clock_timestamp() or p_debit->>'channel' is distinct from i.channel
   or p_debit->>'amount' is distinct from i.amount::text then return 'manual_review'; end if;
 select * into v from public.ventes where id=i.sale_id for update;
 if not found or v.statut<>'brouillon' or v.pharmacie_id is distinct from i.pharmacie_id or
   v.created_by is distinct from i.cashier_id or v.client_id is distinct from i.client_id or
   v.total_net is distinct from i.amount or exists(select 1 from public.vente_paiements where vente_id=v.id)
   or not exists(select 1 from public.caisses_sessions cs join public.caisses c on c.id=cs.caisse_id
       where cs.id=v.caisse_session_id and cs.statut='ouverte' and cs.ouvert_par=i.cashier_id
       and c.actif and c.pharmacie_id=i.pharmacie_id)
 then return 'manual_review'; end if;
 select jsonb_agg(jsonb_build_array(id,produit_id,quantite,prix_unitaire) order by id) into cart
 from public.vente_lignes where vente_id=v.id;
 if cart is distinct from i.cart_snapshot then return 'manual_review'; end if;

 if i.channel='mtn_momo' then
   if not coalesce(pg_input_is_valid(p_debit->>'occurredAt','timestamp with time zone'),false) then return 'manual_review'; end if;
   if (p_debit->>'occurredAt')::timestamptz < i.created_at-interval '1 minute'
      or (p_debit->>'occurredAt')::timestamptz > clock_timestamp()+interval '1 minute'
   then return 'manual_review'; end if;
 end if;
 merchant_phone:=regexp_replace(i.destination_snapshot->>'merchant_phone','[^0-9]','','g');
 if length(merchant_phone) not between 8 and 15 then return 'manual_review'; end if;
 -- MTN debit normally names receiver phone; Orange debit names receiver merchant and credit names phone.
 if i.channel='mtn_momo' and
      (length(regexp_replace(coalesce(p_debit->>'merchantNumber',''),'[^0-9]','','g')) not between 8 and 15
       or right(regexp_replace(coalesce(p_debit->>'merchantNumber',''),'[^0-9]','','g'),9)<>right(merchant_phone,9))
   then return 'manual_review'; end if;
 if i.channel='orange_money' and (
   coalesce(trim(p_debit->>'merchantLabel'),'')='' or lower(trim(p_debit->>'merchantLabel')) is distinct from lower(trim(i.destination_snapshot->>'merchant_name')))
 then return 'manual_review'; end if;

 -- Cross-flow replay strictly refused for already claimed evidence. QA does not modify other matchers.
 if exists(select 1 from public.naxa_delivery_payment_confirmations where reference_normalisee=ref)
 or exists(select 1 from public.naxa_universe_payment_confirmations where reference_normalisee=ref)
 or exists(select 1 from public.naxa_promoteur_payment_reference_claims where reference_normalisee=ref)
 or exists(select 1 from public.partner_subscription_payments where reference_normalisee=ref)
 or exists(select 1 from public.vente_paiements where upper(regexp_replace(coalesce(reference,''),'[^A-Za-z0-9]','','g'))=ref)
 or exists(select 1 from public.naxa_counter_sms_intents_qa where id<>i.id and (operator_reference=ref or payer_hash=hash))
 then return 'manual_review'; end if;

 -- The only merchant-side evidence channel allowed is existing consented enrolled SMS receiver.
 select count(*) into event_count from public.naxa_payment_evidence_intake pe
 join public.naxa_payment_notification_devices dev on dev.id=pe.device_id
 where pe.workspace_type='pharmacie' and pe.workspace_id=i.pharmacie_id and pe.canal=i.channel
   and pe.source_type='sms_receiver' and pe.direction='merchant_credit' and pe.success
   and dev.workspace_type='pharmacie' and dev.workspace_id=i.pharmacie_id and dev.user_id=pe.actor_id
   and dev.is_active and dev.sms_consent_at is not null
   and upper(regexp_replace(coalesce(pe.transaction_reference,''),'[^A-Za-z0-9]','','g'))=ref;
 if event_count=0 and i.review_status='prepared' then return 'waiting_merchant'; end if;
 if event_count<>1 then return 'manual_review'; end if;
 select pe.* into e from public.naxa_payment_evidence_intake pe
 join public.naxa_payment_notification_devices dev on dev.id=pe.device_id
 where pe.workspace_type='pharmacie' and pe.workspace_id=i.pharmacie_id and pe.canal=i.channel
   and pe.source_type='sms_receiver' and pe.direction='merchant_credit' and pe.success
   and dev.workspace_type='pharmacie' and dev.workspace_id=i.pharmacie_id and dev.user_id=pe.actor_id
   and dev.is_active and dev.sms_consent_at is not null
   and upper(regexp_replace(coalesce(pe.transaction_reference,''),'[^A-Za-z0-9]','','g'))=ref
 for update of pe;
 if not found or e.amount is distinct from i.amount or e.source_payload_sha256=hash or
    e.match_status not in ('manual_review','coherent_unconfirmed') or
    private.naxa_counter_windows_qa(i.created_at,i.expires_at,i.channel,p_debit,e.received_at,clock_timestamp()) is not true
    or (length(payer_phone)>=8 and e.payer_number_tail is not null and e.payer_number_tail<>right(payer_phone,9))
    or (i.channel='orange_money' and e.merchant_number_tail is distinct from right(merchant_phone,9))
    or (e.merchant_number_tail is not null and e.merchant_number_tail<>right(merchant_phone,9))
    or exists(select 1 from public.naxa_counter_sms_intents_qa where id<>i.id and merchant_evidence_id=e.id)
 then return 'manual_review'; end if;
 if i.review_status='paired_review' then
   if i.merchant_evidence_id is distinct from e.id then return 'manual_review'; end if;
   return 'already_paired_review';
 end if;
 -- Explicitly still a candidate review: no sale, ledger, stock or receipt mutation.
 update public.naxa_counter_sms_intents_qa set review_status='paired_review',operator_reference=ref,
   payer_hash=hash,merchant_evidence_id=e.id where id=i.id;
 return 'paired_review_not_paid';
end $fn$;
revoke all on function public.naxa_counter_sms_pair_review_qa(uuid,uuid,jsonb) from public,anon,authenticated;
grant execute on function public.naxa_counter_sms_pair_review_qa(uuid,uuid,jsonb) to service_role;
commit;