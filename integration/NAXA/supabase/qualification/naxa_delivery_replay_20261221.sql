-- Recette isolée uniquement. Les séquences de reçus avancent même après rollback.
-- Exécuter avec psql sur naxa-ci-replay-2 exclusivement.
\set ON_ERROR_STOP on
\if :{?qa_replay_only}
\else
\echo 'Utiliser -v qa_replay_only=true sur la base de recette dédiée.'
\quit
\endif
\if :qa_replay_only
begin;set local statement_timeout='8s';set local request.jwt.claim.role='service_role';
do $$ declare ph uuid; cl uuid; actor uuid; dest uuid; dev uuid; res uuid; intent uuid; ref text:='TEST'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,12)); first_result jsonb; second_result jsonb; begin
select id into strict ph from public.pharmacies limit 1;
select id into strict cl from public.profiles where role='client' limit 1;
select id into strict actor from public.profiles where role='promoteur' limit 1;
insert into public.naxa_merchant_payment_destinations(pharmacie_id,canal,merchant_name,merchant_phone,merchant_code) values(ph,'orange_money','QA TEST','600000000','123456') returning id into dest;
insert into public.naxa_payment_notification_devices(user_id,workspace_type,workspace_id,installation_id,device_name,device_token_hash) values(actor,'pharmacie',ph,gen_random_uuid(),'QA Android',repeat('a',64)) returning id into dev;
insert into public.reservations(client_id,pharmacie_id,expires_at,mode) values(cl,ph,now()+interval '1 hour','commande') returning id into res;
insert into public.naxa_delivery_payment_intents(reservation_id,pharmacie_id,client_id,canal,expected_amount,destination_id,destination_snapshot,expires_at) values(res,ph,cl,'orange_money',1000,dest,'{"merchant_code":"123456","merchant_phone":"600000000"}',now()+interval '10 min') returning id into intent;
insert into public.naxa_delivery_payment_records(reservation_id,pharmacie_id,client_id,mode,expected_amount,declared_amount,reference,status,proof_source,sms_payload_sha256,payment_intent_id,payment_occurred_at,declared_at) values(res,ph,cl,'orange_money',1000,1000,ref,'declared','shared_sms',repeat('b',64),intent,now(),now());
if (public.naxa_match_delivery_payment_sms(ph,ref)->>'status') is distinct from 'waiting_for_merchant_sms' then raise exception 'unexpected payer state';end if;
insert into public.naxa_payment_evidence_intake(device_id,actor_id,workspace_type,workspace_id,canal,source_type,direction,source_payload_sha256,success,transaction_reference,amount,match_status,merchant_number_tail,provider_occurred_at) values(dev,actor,'pharmacie',ph,'orange_money','sms_receiver','merchant_credit',repeat('c',64),true,ref,900,'manual_review','600000000',now());
if (public.naxa_match_delivery_payment_sms(ph,ref)->>'status') is distinct from 'merchant_sms_details_mismatch' or exists(select from public.naxa_delivery_payment_confirmations where reservation_id=res) then raise exception 'amount not refused';end if;
update public.naxa_payment_evidence_intake set amount=1000 where transaction_reference=ref and device_id=dev;
first_result:=public.naxa_match_delivery_payment_sms(ph,ref);second_result:=public.naxa_match_delivery_payment_sms(ph,ref);
if first_result->>'status' is distinct from 'financially_confirmed_waiting_pos' or first_result->>'receipt_number' is null or second_result->>'receipt_number' is distinct from first_result->>'receipt_number' or (select count(*) from public.naxa_delivery_payment_confirmations where reservation_id=res and payment_intent_id=intent and amount_fcfa=1000)<>1 then raise exception 'state %',first_result->>'status';end if;
end $$;select 'mismatch refused, confirmed and replayed' as passed;rollback;

begin;set local statement_timeout='8s';set local request.jwt.claim.role='service_role';
do $$ declare ph uuid; cl uuid; actor uuid; dest uuid; dev uuid; res uuid; intent uuid; ref text:='TEST'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,12)); first_result jsonb; second_result jsonb; begin
select id into strict ph from public.pharmacies limit 1;
select id into strict cl from public.profiles where role='client' limit 1;
select id into strict actor from public.profiles where role='promoteur' limit 1;
insert into public.naxa_merchant_payment_destinations(pharmacie_id,canal,merchant_name,merchant_phone,merchant_code) values(ph,'mtn_momo','QA TEST','600000000','123456') returning id into dest;
insert into public.naxa_payment_notification_devices(user_id,workspace_type,workspace_id,installation_id,device_name,device_token_hash) values(actor,'pharmacie',ph,gen_random_uuid(),'QA Android',repeat('a',64)) returning id into dev;
insert into public.reservations(client_id,pharmacie_id,expires_at,mode) values(cl,ph,now()+interval '1 hour','commande') returning id into res;
insert into public.naxa_delivery_payment_intents(reservation_id,pharmacie_id,client_id,canal,expected_amount,destination_id,destination_snapshot,expires_at) values(res,ph,cl,'mtn_momo',1000,dest,'{"merchant_code":"123456","merchant_phone":"600000000"}',now()+interval '10 min') returning id into intent;
insert into public.naxa_delivery_payment_records(reservation_id,pharmacie_id,client_id,mode,expected_amount,declared_amount,reference,status,proof_source,sms_payload_sha256,payment_intent_id,payment_occurred_at,declared_at) values(res,ph,cl,'mtn_marchand',1000,1000,ref,'declared','shared_sms',repeat('b',64),intent,now(),now());
if (public.naxa_match_delivery_payment_sms(ph,ref)->>'status') is distinct from 'waiting_for_merchant_sms' then raise exception 'unexpected payer state';end if;
insert into public.naxa_payment_evidence_intake(device_id,actor_id,workspace_type,workspace_id,canal,source_type,direction,source_payload_sha256,success,transaction_reference,amount,match_status,merchant_number_tail,provider_occurred_at) values(dev,actor,'pharmacie',ph,'mtn_momo','sms_receiver','merchant_credit',repeat('c',64),true,ref,900,'manual_review','600000000',now());
if (public.naxa_match_delivery_payment_sms(ph,ref)->>'status') is distinct from 'merchant_sms_details_mismatch' or exists(select from public.naxa_delivery_payment_confirmations where reservation_id=res) then raise exception 'amount not refused';end if;
update public.naxa_payment_evidence_intake set amount=1000 where transaction_reference=ref and device_id=dev;
first_result:=public.naxa_match_delivery_payment_sms(ph,ref);second_result:=public.naxa_match_delivery_payment_sms(ph,ref);
if first_result->>'status' is distinct from 'financially_confirmed_waiting_pos' or first_result->>'receipt_number' is null or second_result->>'receipt_number' is distinct from first_result->>'receipt_number' or (select count(*) from public.naxa_delivery_payment_confirmations where reservation_id=res and payment_intent_id=intent and amount_fcfa=1000)<>1 then raise exception 'state %',first_result->>'status';end if;
end $$;select 'mismatch refused, confirmed and replayed' as passed;rollback;
\else
\quit
\endif
