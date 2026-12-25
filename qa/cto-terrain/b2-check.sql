set role service_role;
do $$
declare
 m uuid:='22222222-2222-4222-8222-222222222222'; owner_id uuid:='11111111-1111-4111-8111-111111111111'; peer uuid:='77777777-7777-4777-8777-777777777777';
 sm uuid:='aaaaaaaa-0000-4000-8000-000000000002'; so uuid:='aaaaaaaa-0000-4000-8000-000000000001'; sp uuid:='aaaaaaaa-0000-4000-8000-000000000003';
 req uuid:='bb000000-0000-4000-8000-000000000001'; cid uuid:='aa000000-0000-4000-8000-000000000001';
 ack jsonb; p jsonb; line_id uuid; batch uuid; result jsonb; change jsonb; receipt jsonb; minimum bigint;
begin
 select payload, r.result into strict p,ack from public.cz_b1_receipts r where actor=m and request_id=req;
 batch=(ack->>'id')::uuid;
 if batch is null or ack->>'state' is distinct from 'acknowledged' or public.qa_grouped() is distinct from ack then raise exception 'incorrect receipt'; end if;
 if (select count(*) from public.cz_b2_payment_batches where cycle_id=cid)<>1 or (select count(*) from public.cz_b1_audit where correlation=req and target=batch)<>1 then raise exception 'duplicate batch';end if;
 if (select count(*) from public.cz_b2_declarations where batch_id=batch and state='declared')<>2 or (select sum(amount_xaf) from public.cz_b2_declarations where batch_id=batch)<>300 then raise exception 'unexpected split';end if;
 if exists(select 1 from public.cz_b2_ledger where cycle_id=cid) then raise exception 'unconfirmed ledger';end if;
 begin perform public.cz_b2_action(m,sm,'b2_declare_grouped',p||'{"amount_xaf":301}',req);raise exception 'changed replay accepted';
 exception when raise_exception then if sqlerrm<>'conflict' then raise;end if;end;
 begin perform public.cz_b2_action(m,sm,'b2_declare_grouped',p,gen_random_uuid());raise exception 'reused reference';
 exception when raise_exception then if sqlerrm<>'conflict' then raise;end if;end;
 p=p||jsonb_build_object('reference_hash',repeat('b2',32));
 -- Force a valid first line and an invalid second, then a distinct total mismatch.
 foreach change in array array[
  jsonb_set(p,'{allocations,1,amount_xaf}','301')||'{"amount_xaf":401}',
  p||'{"amount_xaf":301}'
 ] loop
  begin perform public.cz_b2_action(m,sm,'b2_declare_grouped',change,gen_random_uuid());raise exception 'incorrect amount accepted';
  exception when raise_exception then if sqlerrm<>'invalid amount' then raise;end if;end;
 end loop;
 begin perform public.cz_b2_action(peer,sp,'b2_declare_grouped',p,gen_random_uuid());raise exception 'foreign obligations accepted';
 exception when raise_exception then if sqlerrm<>'forbidden' then raise;end if;end;
 if (select count(*) from public.cz_b2_payment_batches where cycle_id=cid)<>1 or (select count(*) from public.cz_b2_declarations where batch_id=batch)<>2 then raise exception 'partial writes';end if;
 raise notice 'B2-10.02 B2-10.07 B2-12.01 duplicate, partial remainder, reference, atomic allocation checked';
 select id into strict line_id from public.cz_b2_declarations where batch_id=batch and amount_xaf=100;
 p=jsonb_build_object('group_id',p->>'group_id','cycle_id',cid,'id',line_id,'reason','Synthetic review');
 begin perform public.cz_b2_action(peer,sp,'b2_receipt',p,gen_random_uuid());raise exception 'receipt leaked';
 exception when raise_exception then if sqlerrm<>'forbidden' then raise;end if;end;
 begin perform public.cz_b2_action(owner_id,so,'b2_confirm',p,gen_random_uuid());raise exception 'missing proof accepted';
 exception when raise_exception then if sqlerrm<>'forbidden' then raise;end if;end;
 perform public.cz_b2_action(m,sm,'b2_proof',p,gen_random_uuid());
 begin perform public.cz_b2_action(m,sm,'b2_confirm',p,gen_random_uuid());raise exception 'self-review accepted';
 exception when raise_exception then if sqlerrm<>'forbidden' then raise;end if;end;
 req=gen_random_uuid();
 result=public.cz_b2_action(owner_id,so,'b2_confirm',p,req);
 if public.cz_b2_action(owner_id,so,'b2_confirm',p,req) is distinct from result then raise exception 'verification replay';end if;
 receipt=public.cz_b2_action(m,sm,'b2_receipt',p,gen_random_uuid());
 if not (receipt @> '{"state":"confirmed","amount_xaf":100,"custody":false,"reference_mask":"••••DEMO"}') or receipt?'reference_hash' or (receipt->>'batch_id')::uuid is distinct from batch then raise exception 'receipt state';end if;
 if (select count(*) from public.cz_b2_ledger where cycle_id=cid)<>1 or not exists(select 1 from public.cz_b2_ledger where cycle_id=cid and source_id=line_id and kind='confirmation' and amount_xaf=100 and actor=owner_id) then raise exception 'ledger mismatch';end if;
 if (select count(*) from public.cz_b2_declarations where batch_id=batch and state='declared' and amount_xaf=200)<>1 then raise exception 'second declaration altered';end if;
 raise notice 'B2-11.02 B2-13.01 B2-20.04 proof, independent confirmation, private receipt, single posting checked';
end $$;
reset role;
