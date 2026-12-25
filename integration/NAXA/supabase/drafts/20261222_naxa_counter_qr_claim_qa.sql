-- QA only; apply after 20261222_naxa_counter_sms_pair_qa.sql. Not a production migration.
begin;
alter table public.naxa_counter_sms_intents_qa alter column client_id drop not null;
alter table public.naxa_counter_sms_intents_qa add column qr_hash text unique, add column claimed_at timestamptz, add column payer_started_at timestamptz, add column debit_proof jsonb, add column cancelled_at timestamptz, add column settled_at timestamptz;
create function public.naxa_counter_qr_prepare_qa(p_sale uuid,p_channel text,p_token text) returns jsonb language plpgsql security definer set search_path='' as $fn$
declare v public.ventes%rowtype; d public.naxa_merchant_payment_destinations%rowtype; i public.naxa_counter_sms_intents_qa%rowtype; cart jsonb;
begin
 if auth.uid() is null or p_channel is null or p_channel not in ('mtn_momo','orange_money') or p_token is null or p_token !~ '^[a-f0-9]{64}$' then raise exception 'scope'; end if;
 select * into v from public.ventes where id=p_sale for update;
 if not found or v.reservation_id is not null or v.statut<>'brouillon' or v.created_by is distinct from auth.uid()
  or public.naxa_caisse_actor_for_pharmacy(v.pharmacie_id) is not true or v.total_net<=0
  or exists(select 1 from public.vente_paiements where vente_id=v.id)
  or not exists(select 1 from public.caisses_sessions cs join public.caisses c on c.id=cs.caisse_id where cs.id=v.caisse_session_id and cs.statut='ouverte' and cs.ouvert_par=auth.uid() and c.actif and c.pharmacie_id=v.pharmacie_id)
 then raise exception 'scope'; end if;
 select jsonb_agg(jsonb_build_array(id,produit_id,quantite,prix_unitaire) order by id) into cart from public.vente_lignes where vente_id=v.id;
 if cart is null then raise exception 'empty'; end if;
 select * into strict d from public.naxa_merchant_payment_destinations where pharmacie_id=v.pharmacie_id and partner_id is null and canal=p_channel and is_active and merchant_code ~ '^[0-9]{6}$' and merchant_phone is not null;
 select * into i from public.naxa_counter_sms_intents_qa where sale_id=v.id for update;
 if found then
  if i.claimed_at is not null or i.operator_reference is not null or i.cancelled_at is not null or i.channel<>p_channel or i.cart_snapshot<>cart or i.amount is distinct from v.total_net or i.expires_at<=clock_timestamp() then raise exception 'intent requires review'; end if;
  update public.naxa_counter_sms_intents_qa set qr_hash=encode(sha256(convert_to(p_token,'UTF8')),'hex') where id=i.id;
 else
  insert into public.naxa_counter_sms_intents_qa(sale_id,pharmacie_id,cashier_id,client_id,channel,amount,destination_snapshot,cart_snapshot,expires_at,qr_hash)
  values(v.id,v.pharmacie_id,auth.uid(),v.client_id,p_channel,v.total_net,jsonb_build_object('id',d.id,'merchant_phone',d.merchant_phone,'merchant_name',d.merchant_name,'merchant_code',d.merchant_code),cart,clock_timestamp()+interval '10 minutes',encode(sha256(convert_to(p_token,'UTF8')),'hex')) returning * into i;
 end if;
 return jsonb_build_object('id',i.id,'sale_id',i.sale_id,'amount',i.amount,'currency','XAF','expires_at',i.expires_at,'merchant_name',i.destination_snapshot->>'merchant_name','channel',i.channel);
end $fn$;
create function public.naxa_counter_qr_claim_qa(p_token text,p_consent boolean) returns jsonb language plpgsql security definer set search_path='' as $fn$
declare i public.naxa_counter_sms_intents_qa%rowtype; v public.ventes%rowtype; cart jsonb; first_claim boolean;
begin
 if auth.uid() is null or p_consent is distinct from true or p_token is null or p_token !~ '^[a-f0-9]{64}$'
 or not exists(select 1 from public.profiles where id=auth.uid() and actif and role::text='client' and age_verified)
 or public.naxa_business_function()::text is distinct from 'client' then raise exception 'scope'; end if;
 select * into i from public.naxa_counter_sms_intents_qa where qr_hash=encode(sha256(convert_to(p_token,'UTF8')),'hex');
 if not found then raise exception 'invalid intent'; end if;
 select * into v from public.ventes where id=i.sale_id for update;
 select * into i from public.naxa_counter_sms_intents_qa where id=i.id for update;
 if i.qr_hash is distinct from encode(sha256(convert_to(p_token,'UTF8')),'hex') or i.expires_at<=clock_timestamp() or i.cancelled_at is not null or i.cashier_id=auth.uid()
 or (i.client_id is not null and i.client_id<>auth.uid()) or (v.client_id is not null and v.client_id<>auth.uid())
 or v.statut<>'brouillon' or v.total_net<>i.amount or exists(select 1 from public.vente_paiements where vente_id=v.id)
 then raise exception 'intent unavailable'; end if;
 select jsonb_agg(jsonb_build_array(id,produit_id,quantite,prix_unitaire) order by id) into cart from public.vente_lignes where vente_id=v.id;
 if cart is distinct from i.cart_snapshot then raise exception 'basket changed'; end if;
 if not exists(select 1 from public.naxa_merchant_payment_destinations d where d.id::text=i.destination_snapshot->>'id' and d.pharmacie_id=i.pharmacie_id and d.partner_id is null and d.canal=i.channel and d.is_active and d.merchant_phone is not distinct from i.destination_snapshot->>'merchant_phone' and d.merchant_code is not distinct from i.destination_snapshot->>'merchant_code' and d.merchant_name is not distinct from i.destination_snapshot->>'merchant_name') then raise exception 'merchant changed'; end if;
 first_claim:=i.payer_started_at is null and i.debit_proof is null;
 update public.ventes set client_id=auth.uid() where id=v.id;
 update public.naxa_counter_sms_intents_qa set client_id=auth.uid(),claimed_at=coalesce(claimed_at,clock_timestamp()) where id=i.id;
 return jsonb_build_object('id',i.id,'amount',i.amount,'currency','XAF','channel',i.channel,'merchant_name',i.destination_snapshot->>'merchant_name','merchant_code',i.destination_snapshot->>'merchant_code','expires_at',i.expires_at,'may_initiate_payment',first_claim);
end $fn$;
-- Durable at-most-once permission to open the operator dialler. It neither debits nor confirms payment.
create function public.naxa_counter_qr_start_qa(p_intent uuid) returns boolean language plpgsql security definer set search_path='' as $fn$
declare i public.naxa_counter_sms_intents_qa%rowtype; v public.ventes%rowtype;
begin
 if auth.uid() is null or public.naxa_business_function()::text is distinct from 'client' or not exists(select 1 from public.profiles where id=auth.uid() and actif and role::text='client' and age_verified) then raise exception 'scope'; end if;
 select * into i from public.naxa_counter_sms_intents_qa where id=p_intent;
 if not found then raise exception 'scope'; end if;
 select * into v from public.ventes where id=i.sale_id for update;
 if not found then raise exception 'sale missing'; end if;
 select * into i from public.naxa_counter_sms_intents_qa where id=p_intent for update;
 if i.client_id is distinct from auth.uid() or i.claimed_at is null or i.cancelled_at is not null or i.settled_at is not null or i.expires_at<=clock_timestamp() or v.statut<>'brouillon' or v.client_id is distinct from auth.uid() or v.total_net is distinct from i.amount then raise exception 'intent unavailable'; end if;
 if i.payer_started_at is not null or i.debit_proof is not null or i.operator_reference is not null then return false; end if;
 if not exists(select 1 from public.naxa_merchant_payment_destinations d where d.id::text=i.destination_snapshot->>'id' and d.pharmacie_id=i.pharmacie_id and d.partner_id is null and d.canal=i.channel and d.is_active and d.merchant_phone is not distinct from i.destination_snapshot->>'merchant_phone' and d.merchant_code is not distinct from i.destination_snapshot->>'merchant_code' and d.merchant_name is not distinct from i.destination_snapshot->>'merchant_name') then raise exception 'merchant changed'; end if;
 update public.naxa_counter_sms_intents_qa set payer_started_at=clock_timestamp() where id=i.id;
 return true;
end $fn$;
revoke all on function public.naxa_counter_qr_start_qa(uuid) from public,anon,authenticated;
grant execute on function public.naxa_counter_qr_start_qa(uuid) to authenticated;
create function public.naxa_counter_qr_status_qa(p_intent uuid) returns jsonb language plpgsql security definer set search_path='' as $fn$
declare i public.naxa_counter_sms_intents_qa%rowtype;
begin
 select * into i from public.naxa_counter_sms_intents_qa where id=p_intent;
 if not found or auth.uid() is null or not ((i.cashier_id=auth.uid() and public.naxa_caisse_actor_for_pharmacy(i.pharmacie_id)) or (i.client_id=auth.uid() and public.naxa_business_function()::text='client' and exists(select 1 from public.profiles where id=auth.uid() and actif and role::text='client' and age_verified))) then raise exception 'scope'; end if;
 return jsonb_build_object('id',i.id,'status',case when i.settled_at is not null then 'settled' when i.cancelled_at is not null then 'cancelled' when i.expires_at<=clock_timestamp() then 'expired' when i.review_status='paired_review' then 'paired_review' when i.debit_proof is not null then 'waiting_merchant' when i.payer_started_at is not null then 'payment_started' when i.claimed_at is not null then 'claimed' else 'prepared' end,'amount',i.amount,'sale_id',i.sale_id);
end $fn$;
create function public.naxa_counter_qr_share_qa(p_intent uuid,p_client uuid,p_debit jsonb) returns text language plpgsql security definer set search_path='' as $fn$
declare i public.naxa_counter_sms_intents_qa%rowtype; status text;
begin
 if auth.role() is distinct from 'service_role' then raise exception 'service only'; end if;
 select * into i from public.naxa_counter_sms_intents_qa where id=p_intent;
 if not found or i.claimed_at is null or i.client_id is distinct from p_client or i.cancelled_at is not null or i.expires_at<=clock_timestamp()
 or not exists(select 1 from public.profiles where id=p_client and actif and role::text='client' and age_verified) then raise exception 'scope'; end if;
 -- Existing matcher performs the structured proof validation. Persist only complete, accepted or waiting evidence.
 status:=public.naxa_counter_sms_pair_review_qa(p_intent,p_client,p_debit);
 if status in ('waiting_merchant','paired_review_not_paid','already_paired_review') then
  update public.naxa_counter_sms_intents_qa set debit_proof=p_debit where id=i.id and (debit_proof is null or debit_proof=p_debit);
  if not found then raise exception 'debit changed'; end if;
 end if;
 return status;
end $fn$;
create function public.naxa_counter_qr_refresh_qa(p_intent uuid,p_actor uuid) returns text language plpgsql security definer set search_path='' as $fn$
declare i public.naxa_counter_sms_intents_qa%rowtype;
begin
 if auth.role() is distinct from 'service_role' then raise exception 'service only'; end if;
 select * into i from public.naxa_counter_sms_intents_qa where id=p_intent;
 if not found or (p_actor is distinct from i.cashier_id and p_actor is distinct from i.client_id) or i.cancelled_at is not null then raise exception 'scope'; end if;
 if i.settled_at is not null then return 'settled'; end if;
 if i.expires_at<=clock_timestamp() or not exists(select 1 from public.profiles
    where id=i.client_id and actif and role::text='client' and age_verified)
 then return 'manual_review'; end if;
 if i.debit_proof is null then return 'waiting_debit'; end if;
 return public.naxa_counter_sms_pair_review_qa(i.id,i.client_id,i.debit_proof);
end $fn$;
revoke all on function public.naxa_counter_qr_prepare_qa(uuid,text,text),public.naxa_counter_qr_claim_qa(text,boolean),public.naxa_counter_qr_status_qa(uuid),public.naxa_counter_qr_share_qa(uuid,uuid,jsonb),public.naxa_counter_qr_refresh_qa(uuid,uuid) from public,anon,authenticated;
grant execute on function public.naxa_counter_qr_prepare_qa(uuid,text,text),public.naxa_counter_qr_claim_qa(text,boolean),public.naxa_counter_qr_status_qa(uuid) to authenticated;
grant execute on function public.naxa_counter_qr_share_qa(uuid,uuid,jsonb),public.naxa_counter_qr_refresh_qa(uuid,uuid) to service_role;
-- All ledger reservations use the same normalized transaction advisory lock.
create function private.naxa_counter_qr_ledger_guard_qa() returns trigger language plpgsql security definer set search_path='' as $fn$
declare ref text; i public.naxa_counter_sms_intents_qa%rowtype; sale uuid;
begin
 if tg_table_name='vente_paiements' then
  ref:=upper(regexp_replace(coalesce(to_jsonb(new)->>'reference',''),'[^A-Za-z0-9]','','g'));
  sale:=(to_jsonb(new)->>'vente_id')::uuid;
  select * into i from public.naxa_counter_sms_intents_qa where sale_id=sale and claimed_at is not null and cancelled_at is null;
  if found and (current_setting('naxa.counter_qr_settle_qa',true) is distinct from i.id::text or i.review_status<>'paired_review' or i.operator_reference is distinct from ref or i.channel is distinct from to_jsonb(new)->>'mode' or i.amount::text is distinct from to_jsonb(new)->>'montant') then raise exception 'counter intent still unresolved'; end if;
 else
  ref:=coalesce(to_jsonb(new)->>'reference_normalisee','');
 end if;
 if ref='' then return new; end if;
 perform pg_advisory_xact_lock(hashtextextended(ref,0));
 select * into i from public.naxa_counter_sms_intents_qa where operator_reference=ref and claimed_at is not null;
 if found and (sale is null or sale<>i.sale_id) then raise exception 'transaction already reserved for counter intent'; end if;
 return new;
end $fn$;
revoke all on function private.naxa_counter_qr_ledger_guard_qa() from public,anon,authenticated;
create trigger trg_counter_qr_delivery_qa before insert or update of reference_normalisee on public.naxa_delivery_payment_confirmations for each row execute function private.naxa_counter_qr_ledger_guard_qa();
create trigger trg_counter_qr_universe_qa before insert or update of reference_normalisee on public.naxa_universe_payment_confirmations for each row execute function private.naxa_counter_qr_ledger_guard_qa();
create trigger trg_counter_qr_promoter_qa before insert or update of reference_normalisee on public.naxa_promoteur_payment_reference_claims for each row execute function private.naxa_counter_qr_ledger_guard_qa();
create trigger trg_counter_qr_partner_qa before insert or update of reference_normalisee on public.partner_subscription_payments for each row execute function private.naxa_counter_qr_ledger_guard_qa();
create trigger trg_counter_qr_pos_qa before insert or update on public.vente_paiements for each row execute function private.naxa_counter_qr_ledger_guard_qa();
-- Prevent cancellation or mutation of a basket after voluntary claim, while preserving actual settlement.
create function private.naxa_counter_qr_basket_guard_qa() returns trigger language plpgsql security definer set search_path='' as $fn$
declare sale uuid; i public.naxa_counter_sms_intents_qa%rowtype; settled_in_this_tx boolean;
begin
 if tg_table_name='ventes' then
   sale:=new.id;
 else
   sale:=case when tg_op='DELETE' then old.vente_id else new.vente_id end;
 end if;
 select * into i from public.naxa_counter_sms_intents_qa where sale_id=sale and claimed_at is not null and settled_at is null and cancelled_at is null;
 if not found then
   if tg_op='DELETE' then return old; end if;
   return new;
 end if;
 -- Existing FEFO trigger deletes the unallocated lines and inserts allocated lines during finalization.
 -- Only the dedicated finalizer may open the guard, after inserting the exact reviewed ledger row
 -- in the same transaction; an unrelated or stale ledger and a standalone GUC cannot bypass it.
 settled_in_this_tx:=current_setting('naxa.counter_qr_settle_qa',true) is not distinct from i.id::text
   and i.review_status='paired_review' and exists(select 1 from public.vente_paiements p where p.vente_id=i.sale_id
      and p.reference=i.operator_reference and p.mode::text=i.channel and p.montant=i.amount);
 if tg_table_name='ventes' then
   if new.client_id is distinct from old.client_id or new.total_net is distinct from old.total_net or new.total_brut is distinct from old.total_brut or new.remise is distinct from old.remise
      then raise exception 'claimed basket identity or amount frozen'; end if;
   if new.statut is distinct from old.statut and not (new.statut='payee' and settled_in_this_tx) then raise exception 'claimed intent requires review'; end if;
   return new;
 end if;
 if not settled_in_this_tx then raise exception 'claimed basket frozen'; end if;
 if tg_op='DELETE' then return old; end if;
 return new;
end $fn$;
revoke all on function private.naxa_counter_qr_basket_guard_qa() from public,anon,authenticated;
create trigger trg_counter_qr_line_qa before insert or delete or update of vente_id,produit_id,quantite,prix_unitaire on public.vente_lignes for each row execute function private.naxa_counter_qr_basket_guard_qa();
create trigger trg_counter_qr_cancel_qa before update of statut,client_id,total_net,total_brut,remise on public.ventes for each row execute function private.naxa_counter_qr_basket_guard_qa();
create function public.naxa_counter_qr_finalize_qa(p_intent uuid) returns uuid language plpgsql security definer set search_path='' as $lab$
declare i public.naxa_counter_sms_intents_qa%rowtype; v public.ventes%rowtype; e public.naxa_payment_evidence_intake%rowtype; cart jsonb; payment uuid;
begin
 select * into i from public.naxa_counter_sms_intents_qa where id=p_intent;
 if not found or i.operator_reference is null then raise exception 'proof required'; end if;
 perform pg_advisory_xact_lock(hashtextextended(i.operator_reference,0));
 select * into i from public.naxa_counter_sms_intents_qa where id=p_intent for update;
 if not found or i.claimed_at is null or i.cancelled_at is not null or i.review_status<>'paired_review' or i.cashier_id is distinct from auth.uid()
  or public.naxa_caisse_actor_for_pharmacy(i.pharmacie_id) is not true then raise exception 'candidate not eligible for settlement'; end if;
 perform pg_advisory_xact_lock(hashtextextended(i.operator_reference,0));
 select * into v from public.ventes where id=i.sale_id for update;
 if not found or v.client_id is distinct from i.client_id or v.created_by is distinct from i.cashier_id
  or v.pharmacie_id is distinct from i.pharmacie_id or v.total_net is distinct from i.amount
  then raise exception 'sale changed'; end if;
 if v.statut='payee' then
   select id into payment from public.vente_paiements where vente_id=v.id and reference=i.operator_reference and montant=i.amount and mode::text=i.channel;
   if payment is null then raise exception 'different ledger'; end if;
   return payment;
 end if;
 if v.statut<>'brouillon' or i.expires_at<=clock_timestamp() or exists(select 1 from public.vente_paiements where vente_id=v.id)
   or not exists(select 1 from public.caisses_sessions cs join public.caisses c on c.id=cs.caisse_id
      where cs.id=v.caisse_session_id and cs.ouvert_par=auth.uid() and cs.statut='ouverte' and c.actif and c.pharmacie_id=i.pharmacie_id)
 then raise exception 'cash desk ended or changed'; end if;
 select jsonb_agg(jsonb_build_array(id,produit_id,quantite,prix_unitaire) order by id) into cart from public.vente_lignes where vente_id=v.id;
 if cart is distinct from i.cart_snapshot then raise exception 'basket changed'; end if;
 select pe.* into e from public.naxa_payment_evidence_intake pe join public.naxa_payment_notification_devices dev on dev.id=pe.device_id
 where pe.id=i.merchant_evidence_id and pe.workspace_id=i.pharmacie_id and pe.canal=i.channel
   and pe.match_status in ('manual_review','coherent_unconfirmed') and pe.source_type='sms_receiver'
   and pe.direction='merchant_credit' and pe.success and pe.amount=i.amount and
   pe.source_payload_sha256 is distinct from i.payer_hash and pe.workspace_type='pharmacie' and dev.workspace_type='pharmacie' and dev.workspace_id=i.pharmacie_id and dev.user_id=pe.actor_id and dev.is_active and dev.sms_consent_at is not null
   and upper(regexp_replace(pe.transaction_reference,'[^A-Za-z0-9]','','g'))=i.operator_reference
 for update of pe,dev;
 if not found or exists (select 1 from public.naxa_delivery_payment_confirmations where reference_normalisee=i.operator_reference)
  or exists (select 1 from public.naxa_universe_payment_confirmations where reference_normalisee=i.operator_reference)
  or exists (select 1 from public.naxa_promoteur_payment_reference_claims where reference_normalisee=i.operator_reference)
  or exists (select 1 from public.partner_subscription_payments where reference_normalisee=i.operator_reference)
 then raise exception 'evidence unavailable or already consumed'; end if;
 -- The association may be older than the merchant window even if the sale
 -- is not expired. The paid replay above returns the original ledger id.
 if i.debit_proof->>'sha256' is distinct from i.payer_hash
  or i.debit_proof->>'amount' is distinct from i.amount::text
  or i.debit_proof->>'channel' is distinct from i.channel
  or upper(regexp_replace(i.debit_proof->>'reference','[^A-Za-z0-9]','','g')) is distinct from i.operator_reference
  or private.naxa_counter_windows_qa(i.created_at,i.expires_at,i.channel,i.debit_proof,e.received_at,clock_timestamp()) is not true
  or not exists(select 1 from public.profiles where id=i.client_id and actif and role::text='client' and age_verified)
  or not exists(select 1 from public.naxa_merchant_payment_destinations d
     where d.id::text=i.destination_snapshot->>'id' and d.pharmacie_id=i.pharmacie_id and d.partner_id is null
       and d.canal=i.channel and d.is_active and d.merchant_phone is not distinct from i.destination_snapshot->>'merchant_phone'
       and d.merchant_code is not distinct from i.destination_snapshot->>'merchant_code'
       and d.merchant_name is not distinct from i.destination_snapshot->>'merchant_name')
  or exists(select 1 from public.naxa_payment_evidence_intake pe
     join public.naxa_payment_notification_devices dev on dev.id=pe.device_id
     where pe.id<>e.id and pe.workspace_type='pharmacie' and pe.workspace_id=i.pharmacie_id
       and pe.canal=i.channel and pe.source_type='sms_receiver' and pe.direction='merchant_credit' and pe.success
       and dev.workspace_type='pharmacie' and dev.workspace_id=i.pharmacie_id and dev.user_id=pe.actor_id
       and dev.is_active and dev.sms_consent_at is not null
       and upper(regexp_replace(pe.transaction_reference,'[^A-Za-z0-9]','','g'))=i.operator_reference)
 then raise exception 'renewed review required'; end if;
 perform set_config('naxa.counter_qr_settle_qa',i.id::text,true);
 insert into public.vente_paiements(vente_id,reference,mode,montant,created_by,montant_percu,monnaie_rendue)
 values(v.id,i.operator_reference,i.channel::public.mode_paiement_caisse,i.amount,auth.uid(),i.amount,0) returning id into payment;
 -- Actual POS stock trigger debits FEFO in this same transaction.
 update public.ventes set statut='payee',paid_at=now(),mode_paiement=i.channel::public.mode_paiement_caisse,paiement_ref=i.operator_reference where id=v.id;
 update public.naxa_payment_evidence_intake set match_status='coherent_confirmed' where id=e.id;
 update public.naxa_counter_sms_intents_qa set settled_at=clock_timestamp() where id=i.id;
 perform set_config('naxa.counter_qr_settle_qa','',true);
 return payment;
end $lab$;
revoke all on function public.naxa_counter_qr_finalize_qa(uuid) from public,anon,authenticated,service_role;
grant execute on function public.naxa_counter_qr_finalize_qa(uuid) to authenticated;


create function public.naxa_counter_qr_recover_qa(p_sale uuid default null) returns jsonb language plpgsql security definer set search_path='' as $fn$
declare i public.naxa_counter_sms_intents_qa%rowtype;
begin
 if auth.uid() is null then raise exception 'scope'; end if;
 if p_sale is not null then
  select * into i from public.naxa_counter_sms_intents_qa where sale_id=p_sale and cashier_id=auth.uid() and cancelled_at is null;
  if not found then return null; end if;
  if public.naxa_caisse_actor_for_pharmacy(i.pharmacie_id) is not true then raise exception 'scope'; end if;
 else
  if not exists(select 1 from public.profiles where id=auth.uid() and actif and role::text='client' and age_verified) or public.naxa_business_function()::text is distinct from 'client' then raise exception 'scope'; end if;
  select * into i from public.naxa_counter_sms_intents_qa where client_id=auth.uid() and claimed_at is not null and settled_at is null and cancelled_at is null order by claimed_at desc limit 1;
  if not found then return null; end if;
 end if;
 return jsonb_build_object('id',i.id,'sale_id',i.sale_id,'amount',i.amount,'currency','XAF','channel',i.channel,'merchant_name',i.destination_snapshot->>'merchant_name','merchant_code',case when p_sale is null then i.destination_snapshot->>'merchant_code' else null end,'status',case when i.settled_at is not null then 'settled' when i.expires_at<=clock_timestamp() then 'expired' when i.review_status='paired_review' then 'paired_review' when i.debit_proof is not null then 'waiting_merchant' when i.payer_started_at is not null then 'payment_started' when i.claimed_at is not null then 'claimed' else 'prepared' end,'expires_at',i.expires_at,'may_initiate_payment',p_sale is null and i.claimed_at is not null and i.payer_started_at is null and i.debit_proof is null and i.operator_reference is null and i.expires_at>clock_timestamp());
end $fn$;
revoke all on function public.naxa_counter_qr_recover_qa(uuid) from public,anon,authenticated;
grant execute on function public.naxa_counter_qr_recover_qa(uuid) to authenticated;
commit;