-- Execute immediately after successful original synthetic SMS lab, in the same disposable database.
create table public.profiles(id uuid primary key,actif boolean,role text,age_verified boolean);
insert into public.profiles values('bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',true,'client',true),('cccccccc-cccc-4ccc-8ccc-cccccccccccc',true,'client',true);
create function public.naxa_business_function() returns text language sql stable as $$select role from public.profiles where id=auth.uid()$$;
-- The first lab left an unassigned third draft. Create a fourth one for the second operator.
insert into public.ventes(id,pharmacie_id,statut,created_by,client_id,total_net,caisse_session_id)
values('11111111-1111-4111-8111-111111111114','22222222-2222-4222-8222-222222222222','brouillon','aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',null,5750,'44444444-4444-4444-8444-444444444444');
insert into public.vente_lignes(vente_id,produit_id,quantite,prix_unitaire)
values('11111111-1111-4111-8111-111111111114','eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee',1,5750);
\i /repo/supabase/drafts/20261222_naxa_counter_qr_claim_qa.sql
do $test$
declare q jsonb; c jsonb; i uuid; p uuid; proof jsonb; debit jsonb; credit jsonb; e uuid; sale uuid; token text; channel text; ref text; ledger text; idx integer;
 actor uuid:='aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'; client uuid:='bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'; other_client uuid:='cccccccc-cccc-4ccc-8ccc-cccccccccccc';
begin
 if has_function_privilege('anon','public.naxa_counter_qr_claim_qa(text,boolean)','execute')
    or has_function_privilege('authenticated','public.naxa_counter_qr_share_qa(uuid,uuid,jsonb)','execute')
    or has_function_privilege('authenticated','public.naxa_counter_qr_refresh_qa(uuid,uuid)','execute')
 then raise exception 'unsafe ACL'; end if;
 for idx in 2..3 loop
  select payload->idx into proof from public.qa_fixtures;
  debit:=proof->'debit'; credit:=proof->'credit'; channel:=proof->>'channel';
  ref:=upper(regexp_replace(debit->>'reference','[^A-Za-z0-9]','','g'));
  sale:=case when idx=2 then '11111111-1111-4111-8111-111111111114'::uuid else '11111111-1111-4111-8111-111111111113'::uuid end;
  token:=repeat(case when idx=2 then 'e' else 'f' end,64);
  perform set_config('request.jwt.claim.sub',actor::text,true);
  perform set_config('request.jwt.claim.role','authenticated',true);
  q:=public.naxa_counter_qr_prepare_qa(sale,channel,token);
  i:=(q->>'id')::uuid;
  if (select client_id from public.ventes where id=sale) is not null or q->>'merchant_code' is not null or q->>'amount'<>'5750' then raise exception 'prepare binds/discloses too early'; end if;
  perform set_config('request.jwt.claim.sub',client::text,true);
  begin
    perform public.naxa_counter_qr_claim_qa(token,false);
    raise exception using errcode='XX001',message='claim without consent';
  exception when sqlstate 'P0001' then null; end;
  c:=public.naxa_counter_qr_claim_qa(token,true);
  if c->>'id'<>i::text or c->>'amount'<>'5750' or c->>'may_initiate_payment'<>'true' or (select client_id from public.ventes where id=sale)<>client then raise exception 'claim mismatch'; end if;
  perform set_config('request.jwt.claim.sub',other_client::text,true);
  begin
    perform public.naxa_counter_qr_claim_qa(token,true);
    raise exception using errcode='XX001',message='second account claimed';
  exception when sqlstate 'P0001' then null; end;
  begin
    perform public.naxa_counter_qr_start_qa(i);
    raise exception using errcode='XX001',message='other client started';
  exception when sqlstate 'P0001' then null; end;
  perform set_config('request.jwt.claim.sub',client::text,true);
  if public.naxa_counter_qr_start_qa(i) is distinct from true then raise exception 'dialler first start denied'; end if;
  if public.naxa_counter_qr_start_qa(i) is distinct from false then raise exception 'dialler start not one-shot'; end if;
  if public.naxa_counter_qr_recover_qa(null)->>'may_initiate_payment'<>'false' or public.naxa_counter_qr_status_qa(i)->>'status'<>'payment_started' then raise exception 'recovery would re-open payment'; end if;
  perform set_config('request.jwt.claim.sub',actor::text,true);
  begin
    update public.vente_lignes set quantite=quantite+1 where vente_id=sale;
    raise exception using errcode='XX001',message='claimed basket changed';
  exception when sqlstate 'P0001' then null; end;
  begin
    update public.ventes set total_net=5700 where id=sale;
    raise exception using errcode='XX001',message='claimed amount changed';
  exception when sqlstate 'P0001' then null; end;
  begin
    insert into public.vente_paiements(vente_id,reference,mode,montant,created_by,montant_percu,monnaie_rendue)
      values(sale,'fake-cash','especes',5750,actor,5750,0);
    raise exception using errcode='XX001',message='cash bypass accepted';
  exception when sqlstate 'P0001' then null; end;
  begin
    perform public.naxa_counter_qr_finalize_qa(i);
    raise exception using errcode='XX001',message='unpaired finalization accepted';
  exception when sqlstate 'P0001' then null; end;

  -- Real shared parser emitted these independent pairs; do not edit structured fields.
  perform set_config('request.jwt.claim.sub',client::text,true);
  perform set_config('request.jwt.claim.role','service_role',true);
  if public.naxa_counter_qr_share_qa(i,client,debit)<>'waiting_merchant' then raise exception 'missing credit accepted'; end if;
  if public.naxa_counter_qr_share_qa(i,client,debit)<>'waiting_merchant' then raise exception 'waiting evidence retry unstable'; end if;
  insert into public.naxa_payment_evidence_intake(device_id,actor_id,workspace_type,workspace_id,canal,source_type,direction,success,amount,transaction_reference,source_payload_sha256,match_status,payer_number_tail,merchant_number_tail,received_at)
  values('ffffffff-ffff-4fff-8fff-ffffffffffff',actor,'pharmacie','22222222-2222-4222-8222-222222222222',channel,'sms_receiver','merchant_credit',true,5750,credit->>'reference',credit->>'sha256','manual_review',right(credit->>'payerNumber',9),right(credit->>'merchantNumber',9),clock_timestamp()) returning id into e;
  if public.naxa_counter_qr_refresh_qa(i,actor)<>'paired_review_not_paid' then raise exception 'pair mismatch'; end if;
  if public.naxa_counter_qr_refresh_qa(i,actor)<>'already_paired_review' then raise exception 'pair replay mismatch'; end if;
  if exists(select 1 from public.vente_paiements where vente_id=sale) then raise exception 'pair unexpectedly paid sale'; end if;
  foreach ledger in array array['naxa_delivery_payment_confirmations','naxa_universe_payment_confirmations','naxa_promoteur_payment_reference_claims','partner_subscription_payments'] loop
    begin
      execute format('insert into public.%I values($1)',ledger) using ref;
      raise exception using errcode='XX001',message='cross ledger replay accepted: '||ledger;
    exception when sqlstate 'P0001' then null; end;
  end loop;
  perform set_config('request.jwt.claim.role','authenticated',true);
  perform set_config('request.jwt.claim.sub',actor::text,true);
  update public.caisses_sessions set statut='cloturee';
  begin
    perform public.naxa_counter_qr_finalize_qa(i);
    raise exception using errcode='XX001',message='closed cash desk accepted';
  exception when sqlstate 'P0001' then null; end;
  update public.caisses_sessions set statut='ouverte';
  update public.stocks set quantite=0;
  begin
    perform public.naxa_counter_qr_finalize_qa(i);
    raise exception using errcode='XX001',message='insufficient stock accepted';
  exception when sqlstate 'P0001' then null; end;
  if exists(select 1 from public.vente_paiements where vente_id=sale) then raise exception 'stock failure not atomic'; end if;
  update public.stocks set quantite=case when idx=2 then 8 else 7 end;
  p:=public.naxa_counter_qr_finalize_qa(i);
  if public.naxa_counter_qr_finalize_qa(i) is distinct from p then raise exception 'finalize not idempotent'; end if;
  if (select quantite from public.stocks)<>(case when idx=2 then 7 else 6 end) or not exists(select 1 from public.vente_ticket(sale) where statut='payee' and total_net=5750 and paiement_ref=ref and mode_paiement::text=channel) then raise exception 'stock or receipt mismatch'; end if;
  if public.naxa_counter_qr_status_qa(i)->>'status'<>'settled' then raise exception 'status not reread'; end if;
 end loop;
 if (select count(*) from public.vente_paiements where mode in ('mtn_momo','orange_money') and montant=5750 and monnaie_rendue=0)<>4 or (select quantite from public.stocks_lots where id='12121212-1212-4212-8212-121212121212')<>1 then raise exception 'combined stock/ledger changed more than once'; end if;
end $test$;
select 'COUNTER_QR_CLAIM_CONSENT_DOUBLE_PROOF_ATOMIC_LEDGER_PASS_SYNTHETIC_ONLY';
