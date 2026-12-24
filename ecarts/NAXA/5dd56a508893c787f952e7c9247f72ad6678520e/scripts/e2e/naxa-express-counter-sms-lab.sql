-- Synthetic fixture baseline only. Actual shared parser supplies debit and credit fields.
create role anon;
create role authenticated;
create role service_role;
create schema auth;
create function auth.uid() returns uuid language sql stable as $$ select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid $$;
create function auth.role() returns text language sql stable as $$ select nullif(current_setting('request.jwt.claim.role',true),'') $$;
create table public.caisses(id uuid primary key, pharmacie_id uuid not null, actif boolean not null);
create table public.caisses_sessions(id uuid primary key, caisse_id uuid, statut text, ouvert_par uuid);
create type public.vente_statut as enum ('brouillon','payee','annulee');
create type public.mode_paiement_caisse as enum ('especes','mtn_momo','orange_money');
create table public.ventes(id uuid primary key, pharmacie_id uuid, statut public.vente_statut, created_by uuid, client_id uuid,total_net int, caisse_session_id uuid,
  stock_decremented_at_draft boolean not null default false,reservation_id uuid,created_at timestamptz not null default now(),paid_at timestamptz,total_brut int not null default 5750,remise int not null default 0,mode_paiement public.mode_paiement_caisse,paiement_ref text);
create schema private;
create table public.produits(id uuid primary key,nom text,dosage text);
create table public.stocks(pharmacie_id uuid,produit_id uuid,quantite int,prix int,date_peremption date,updated_at timestamptz);
create table public.stocks_lots(id uuid primary key,pharmacie_id uuid,produit_id uuid,quantite int,bloque boolean,date_peremption date,created_at timestamptz default now());
create table public.pharmacies(id uuid primary key,actif boolean,visible_recherche boolean);
create table public.reservation_items(reservation_id uuid,produit_id uuid,quantite int);
create table public.reservations(id uuid,pharmacie_id uuid,statut text,expires_at timestamptz,consumed_at timestamptz,stock_restored boolean,stock_decremented boolean);
create function public.is_admin() returns boolean language sql as $fixture$ select false $fixture$;
create function public.can_access_pharmacy(uuid) returns boolean language sql as $fixture$ select $1='22222222-2222-4222-8222-222222222222' and auth.uid()='aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa' $fixture$;
create table public.vente_lignes(id uuid primary key default gen_random_uuid(), vente_id uuid,produit_id uuid,quantite integer,prix_unitaire integer,lot_id uuid,cout_unitaire_fige integer default 1000,total_ligne integer generated always as (quantite*prix_unitaire) stored);
create table public.vente_paiements(id uuid primary key default gen_random_uuid(),vente_id uuid unique, reference text unique,mode public.mode_paiement_caisse,montant int,created_by uuid,montant_percu int,monnaie_rendue int,created_at timestamptz default now());
create table public.naxa_merchant_payment_destinations(id uuid primary key default gen_random_uuid(),pharmacie_id uuid, partner_id uuid, canal text,is_active boolean, merchant_code text,merchant_name text,merchant_phone text);
create table public.naxa_payment_notification_devices(id uuid primary key,workspace_type text,workspace_id uuid,user_id uuid,is_active boolean,sms_consent_at timestamptz);
create table public.naxa_payment_evidence_intake(id uuid primary key default gen_random_uuid(),device_id uuid,actor_id uuid,workspace_type text,workspace_id uuid,canal text,source_type text,direction text,success boolean,amount integer,transaction_reference text,source_payload_sha256 text,match_status text,payer_number_tail text,merchant_number_tail text,received_at timestamptz);
create table public.naxa_delivery_payment_confirmations(reference_normalisee text);
create table public.naxa_universe_payment_confirmations(reference_normalisee text);
create table public.naxa_promoteur_payment_reference_claims(reference_normalisee text);
create table public.partner_subscription_payments(reference_normalisee text);
create function public.naxa_caisse_actor_for_pharmacy(uuid) returns boolean language sql as $$ select $1='22222222-2222-4222-8222-222222222222' and auth.uid()='aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa' $$;
insert into public.caisses values ('33333333-3333-4333-8333-333333333333','22222222-2222-4222-8222-222222222222',true);
insert into public.caisses_sessions values ('44444444-4444-4444-8444-444444444444','33333333-3333-4333-8333-333333333333','ouverte','aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa');
insert into public.ventes(id,pharmacie_id,statut,created_by,client_id,total_net,caisse_session_id) values
('11111111-1111-4111-8111-111111111111','22222222-2222-4222-8222-222222222222','brouillon','aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa','bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',5750,'44444444-4444-4444-8444-444444444444'),
('11111111-1111-4111-8111-111111111112','22222222-2222-4222-8222-222222222222','brouillon','aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa','bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',5750,'44444444-4444-4444-8444-444444444444'),
('11111111-1111-4111-8111-111111111113','22222222-2222-4222-8222-222222222222','brouillon','aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',null,5750,'44444444-4444-4444-8444-444444444444');
insert into public.vente_lignes(id,vente_id,produit_id,quantite,prix_unitaire) values
('dddddddd-dddd-4ddd-8ddd-ddddddddddd1','11111111-1111-4111-8111-111111111111','eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee',1,5750),
('dddddddd-dddd-4ddd-8ddd-ddddddddddd2','11111111-1111-4111-8111-111111111112','eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee',1,5750),
('dddddddd-dddd-4ddd-8ddd-ddddddddddd3','11111111-1111-4111-8111-111111111113','eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee',1,5750);
insert into public.naxa_merchant_payment_destinations(pharmacie_id,canal,is_active,merchant_code,merchant_name,merchant_phone)
values ('22222222-2222-4222-8222-222222222222','mtn_momo',true,'123456','Pharmacie fictive','237600000002'),
('22222222-2222-4222-8222-222222222222','orange_money',true,'123456','Pharmacie fictive','237600000002');
insert into public.naxa_payment_notification_devices values
('ffffffff-ffff-4fff-8fff-ffffffffffff','pharmacie','22222222-2222-4222-8222-222222222222','aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',true,now());
insert into public.pharmacies values('22222222-2222-4222-8222-222222222222',true,true);
insert into public.produits values('eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee','Produit fictif','');
insert into public.stocks values('22222222-2222-4222-8222-222222222222','eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee',10,5750,current_date+60,now());
insert into public.stocks_lots(id,pharmacie_id,produit_id,quantite,bloque,date_peremption) values
('12121212-1212-4212-8212-121212121212','22222222-2222-4222-8222-222222222222','eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee',5,false,current_date+30),
('13131313-1313-4313-8313-131313131313','22222222-2222-4222-8222-222222222222','eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee',5,false,current_date+60);
-- Real existing stock calculation/trigger extracted without editing its definition and real FEFO primitive.
\i /tmp/naxa-stock-original.sql
\i /repo/supabase/migration_219_pos_preserve_frozen_cost_fix.sql
\i /repo/supabase/migration_059_pos_ticket.sql
create table public.qa_fixtures(payload jsonb);
insert into public.qa_fixtures values (:'proof'::jsonb);
\i /repo/supabase/drafts/20261222_naxa_counter_sms_pair_qa.sql

-- LAB SIMULATION ONLY: private function in a disposable database, NOT a deployable RPC.
-- Existing real public electronic POS guard is not replaced or invoked as if cash were received.
-- Exercises atomic future settlement after qualified evidence and actual existing stock/ticket primitives.
create function private.naxa_counter_lab_finalize(p_intent uuid) returns uuid language plpgsql security definer set search_path='' as $lab$
declare i public.naxa_counter_sms_intents_qa%rowtype; v public.ventes%rowtype; e public.naxa_payment_evidence_intake%rowtype; cart jsonb; payment uuid;
begin
 select * into i from public.naxa_counter_sms_intents_qa where id=p_intent for update;
 if not found or i.review_status<>'paired_review' or i.cashier_id is distinct from auth.uid()
  or public.naxa_caisse_actor_for_pharmacy(i.pharmacie_id) is not true then raise exception 'candidate not eligible for lab finalization'; end if;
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
   pe.source_payload_sha256 is distinct from i.payer_hash and dev.is_active and dev.sms_consent_at is not null
   and upper(regexp_replace(pe.transaction_reference,'[^A-Za-z0-9]','','g'))=i.operator_reference
 for update of pe;
 if not found or exists (select 1 from public.naxa_delivery_payment_confirmations where reference_normalisee=i.operator_reference)
  or exists (select 1 from public.naxa_universe_payment_confirmations where reference_normalisee=i.operator_reference)
  or exists (select 1 from public.naxa_promoteur_payment_reference_claims where reference_normalisee=i.operator_reference)
  or exists (select 1 from public.partner_subscription_payments where reference_normalisee=i.operator_reference)
 then raise exception 'evidence unavailable or already consumed'; end if;
 insert into public.vente_paiements(vente_id,reference,mode,montant,created_by,montant_percu,monnaie_rendue)
 values(v.id,i.operator_reference,i.channel::public.mode_paiement_caisse,i.amount,auth.uid(),i.amount,0) returning id into payment;
 -- Actual POS stock trigger debits FEFO in this same transaction.
 update public.ventes set statut='payee',paid_at=now(),mode_paiement=i.channel::public.mode_paiement_caisse,paiement_ref=i.operator_reference where id=v.id;
 update public.naxa_payment_evidence_intake set match_status='coherent_confirmed' where id=e.id;
 return payment;
end $lab$;
revoke all on function private.naxa_counter_lab_finalize(uuid) from public,anon,authenticated,service_role;

do $test$
declare
  m jsonb; o jsonb; q jsonb; intent uuid; q2 jsonb; intent2 uuid; e uuid; ee uuid;
  actor uuid:='aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';
  client uuid:='bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb';
  pharmacy uuid:='22222222-2222-4222-8222-222222222222';
  device uuid:='ffffffff-ffff-4fff-8fff-ffffffffffff';
  sale uuid:='11111111-1111-4111-8111-111111111111';
  sale2 uuid:='11111111-1111-4111-8111-111111111112'; payment uuid; payment2 uuid;
begin
  if has_function_privilege('authenticated','public.naxa_counter_sms_pair_review_qa(uuid,uuid,jsonb)','execute')
    or has_function_privilege('anon','public.naxa_counter_sms_intent_qa(uuid,text)','execute')
  then raise exception 'ACL unsafe'; end if;
  select payload->0,payload->1 into m,o from public.qa_fixtures;
  perform set_config('request.jwt.claim.sub',actor::text,true);
  perform set_config('request.jwt.claim.role','authenticated',true);
  q:=public.naxa_counter_sms_intent_qa(sale,'mtn_momo');
  intent:=(q->>'id')::uuid;
  if q->>'amount'<>'5750' or q->>'payable'<>'false' or q->>'currency'<>'XAF' then raise exception 'invalid quote'; end if;
  if public.naxa_counter_sms_intent_qa(sale,'mtn_momo')->>'id'<>intent::text then raise exception 'intent replay not stable'; end if;
  q2:=public.naxa_counter_sms_intent_qa(sale2,'orange_money');
  intent2:=(q2->>'id')::uuid;
  begin
    perform public.naxa_counter_sms_intent_qa('11111111-1111-4111-8111-111111111113','mtn_momo');
    raise exception using errcode='XX001',message='anonymous sale incorrectly linked to payer';
  exception when sqlstate 'P0001' then null; end;
  perform set_config('request.jwt.claim.role','service_role',true);
  if public.naxa_counter_sms_pair_review_qa(intent,client,m->'debit')<>'waiting_merchant' then raise exception 'missing credit accepted'; end if;
  begin
    perform private.naxa_counter_lab_finalize(intent);
    raise exception using errcode='XX001',message='Finalize accepted without pair';
  exception when sqlstate 'P0001' then null; end;
  insert into public.naxa_payment_evidence_intake(device_id,actor_id,workspace_type,workspace_id,canal,source_type,direction,success,amount,transaction_reference,source_payload_sha256,match_status,payer_number_tail,merchant_number_tail,received_at)
  values(device,actor,'pharmacie',pharmacy,'mtn_momo','sms_receiver','merchant_credit',true,5750,m->'credit'->>'reference',m->'credit'->>'sha256','manual_review',right(m->'credit'->>'payerNumber',9),right(m->'credit'->>'merchantNumber',9),clock_timestamp()) returning id into e;
  if public.naxa_counter_sms_pair_review_qa(intent,actor,m->'debit')<>'manual_review' then raise exception 'wrong client accepted'; end if;
  if public.naxa_counter_sms_pair_review_qa(intent,client,jsonb_set(m->'debit','{amount}','5700'))<>'manual_review' then raise exception 'wrong amount accepted'; end if;
  if public.naxa_counter_sms_pair_review_qa(intent,client,jsonb_set(m->'debit','{sha256}',to_jsonb(m->'credit'->>'sha256')))<>'manual_review' then raise exception 'same SMS proof accepted'; end if;
  update public.naxa_payment_notification_devices set sms_consent_at=null where id=device;
  if public.naxa_counter_sms_pair_review_qa(intent,client,m->'debit')<>'waiting_merchant' then raise exception 'revoked consent accepted'; end if;
  update public.naxa_payment_notification_devices set sms_consent_at=now() where id=device;
  insert into public.naxa_delivery_payment_confirmations values ('QAMTN7781');
  if public.naxa_counter_sms_pair_review_qa(intent,client,m->'debit')<>'manual_review' then raise exception 'delivery reused'; end if;
  delete from public.naxa_delivery_payment_confirmations;
  update public.vente_lignes set quantite=2 where vente_id=sale;
  if public.naxa_counter_sms_pair_review_qa(intent,client,m->'debit')<>'manual_review' then raise exception 'changed basket accepted'; end if;
  update public.vente_lignes set quantite=1 where vente_id=sale;
  if public.naxa_counter_sms_pair_review_qa(intent,client,m->'debit')<>'paired_review_not_paid' then raise exception 'MTN genuine fixture pair not matched'; end if;
  if public.naxa_counter_sms_pair_review_qa(intent,client,m->'debit')<>'already_paired_review' then raise exception 'MTN replay not stable'; end if;
  insert into public.naxa_payment_evidence_intake(device_id,actor_id,workspace_type,workspace_id,canal,source_type,direction,success,amount,transaction_reference,source_payload_sha256,match_status,payer_number_tail,merchant_number_tail,received_at)
  values(device,actor,'pharmacie',pharmacy,'orange_money','sms_receiver','merchant_credit',true,5750,o->'credit'->>'reference',o->'credit'->>'sha256','manual_review',right(o->'credit'->>'payerNumber',9),right(o->'credit'->>'merchantNumber',9),clock_timestamp()) returning id into ee;
  update public.naxa_payment_evidence_intake set merchant_number_tail='600999999' where id=ee;
  if public.naxa_counter_sms_pair_review_qa(intent2,client,o->'debit')<>'manual_review' then raise exception 'wrong Orange merchant accepted'; end if;
  update public.naxa_payment_evidence_intake set merchant_number_tail=right(o->'credit'->>'merchantNumber',9) where id=ee;
  if public.naxa_counter_sms_pair_review_qa(intent2,client,o->'debit')<>'paired_review_not_paid' then raise exception 'Orange pair not matched'; end if;
  if exists(select 1 from public.ventes where statut<>'brouillon') or exists(select 1 from public.vente_paiements)
    or exists(select 1 from public.naxa_payment_evidence_intake where match_status<>'manual_review') then raise exception 'unexpected financial mutation'; end if;
  perform set_config('request.jwt.claim.role','authenticated',true);
  -- Stock insufficient must roll back the provisional payment as well as sale.
  update public.stocks set quantite=0;
  begin
    perform private.naxa_counter_lab_finalize(intent);
    raise exception using errcode='XX001',message='Insufficient stock accepted';
  exception when sqlstate 'P0001' then null; end;
  if exists(select 1 from public.vente_paiements) or exists(select 1 from public.ventes where statut<>'brouillon')
    then raise exception 'stock failure not atomic'; end if;
  update public.stocks set quantite=10;
  update public.caisses_sessions set statut='cloturee';
  begin
    perform private.naxa_counter_lab_finalize(intent);
    raise exception using errcode='XX001',message='closed desk accepted';
  exception when sqlstate 'P0001' then null; end;
  update public.caisses_sessions set statut='ouverte';
  payment:=private.naxa_counter_lab_finalize(intent);
  if private.naxa_counter_lab_finalize(intent) is distinct from payment then raise exception 'finalize replay'; end if;
  payment2:=private.naxa_counter_lab_finalize(intent2);
  if private.naxa_counter_lab_finalize(intent2) is distinct from payment2 then raise exception 'finalize replay Orange'; end if;
  if (select count(*) from public.vente_paiements where mode in ('mtn_momo','orange_money') and montant=5750 and monnaie_rendue=0)<>2
    or (select count(*) from public.vente_paiements where mode='especes')<>0
    or (select quantite from public.stocks)<>8
    or (select quantite from public.stocks_lots where id='12121212-1212-4212-8212-121212121212')<>3
    or (select count(*) from public.ventes where statut='payee')<>2 then raise exception 'ledger stock mismatch'; end if;
  if not exists(select 1 from public.vente_ticket(sale) where statut='payee' and total_net=5750 and paiement_ref='QAMTN7781')
    or not exists(select 1 from public.vente_ticket(sale2) where statut='payee' and total_net=5750 and paiement_ref='QAOM7782')
    then raise exception 'existing POS receipt mismatch'; end if;
end $test$;
select 'NAXA_COUNTER_SMS_PAIR_AND_LAB_ATOMIC_POS_RECEIPT_SYNTHETIC_PASS';
