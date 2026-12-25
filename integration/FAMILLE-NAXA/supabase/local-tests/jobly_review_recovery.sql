-- Inject failure late in the transaction. The RPC must roll back all four records.
create function famille_test.stop_queue() returns trigger language plpgsql as $$
begin raise exception 'SIMULATED_QUEUE_INTERRUPTION';end $$;
create trigger stop_queue before insert on naxa_control_private.collection_application_queue
 for each row execute function famille_test.stop_queue();
set role authenticated;
do $$begin
 begin perform public.naxa_control_collection_review_declared_credit('naxa-services','49000000-0000-4000-8000-000000000001','FIXTURE0001','699000003',5001,current_setting('fixture.occurred')::timestamptz,'operator_statement','synthetic-review',true);raise exception 'AMOUNT_MISMATCH_ALLOWED';
 exception when invalid_parameter_value then if sqlerrm<>'NATIVE_DECLARATION_MISMATCH' then raise;end if;end;
 begin perform public.naxa_control_collection_review_declared_credit('naxa-services','49000000-0000-4000-8000-000000000001','FIXTURE0001','699000003',5000,current_setting('fixture.occurred')::timestamptz,'operator_statement','synthetic-review',true);raise exception 'INTERRUPTION_NOT_REACHED';
 exception when raise_exception then if sqlerrm<>'SIMULATED_QUEUE_INTERRUPTION' then raise;end if;end;
end $$;
reset role;
do $$begin
 if exists(select from naxa_control_private.collection_credit_evidence) or exists(select from naxa_control_private.collection_native_intent)
 or exists(select from naxa_control_private.collection_credit_claim) or exists(select from naxa_control_private.collection_application_queue)
 then raise exception 'INTERRUPTION_WROTE_STATE';end if;
 raise notice 'CREDIT_ROLLBACK_PASS: wrong amount and interrupted confirmation persisted nothing';
end $$;
drop trigger stop_queue on naxa_control_private.collection_application_queue;
set role authenticated;
select set_config('fixture.result',(public.naxa_control_collection_review_declared_credit('naxa-services','49000000-0000-4000-8000-000000000001','FIXTURE0001','699000003',5000,current_setting('fixture.occurred')::timestamptz,'operator_statement','synthetic-review',true))::text,false);
do $$declare r jsonb;begin
 r:=public.naxa_control_collection_review_declared_credit('naxa-services','49000000-0000-4000-8000-000000000001','FIXTURE0001','699000003',5000,current_setting('fixture.occurred')::timestamptz,'operator_statement','synthetic-review',true);
 if r is distinct from current_setting('fixture.result')::jsonb or r->>'status' is distinct from 'matched_pending_native'
 or r->>'subscription_activated' is distinct from 'false' or r->>'credit_id' is null then raise exception 'REPLAY_RESULT_INVALID';end if;
end $$;
reset role;
update naxa_control_private.operators set active=false where role_code='administrator';
set role authenticated;
do $$begin
 begin perform public.naxa_control_collection_review_declared_credit('naxa-services','49000000-0000-4000-8000-000000000001','FIXTURE0001','699000003',5000,current_setting('fixture.occurred')::timestamptz,'operator_statement','synthetic-review',true);raise exception 'REVOKED_REPLAY_ALLOWED';
 exception when insufficient_privilege then if sqlerrm<>'COLLECTION_ACCESS_DENIED' then raise;end if;end;
end $$;
reset role;
do $$begin
 if (select count(*) from naxa_control_private.collection_credit_evidence)<>1
 or (select count(*) from naxa_control_private.collection_native_intent)<>1
 or (select count(*) from naxa_control_private.collection_credit_claim)<>1
 or (select count(*) from naxa_control_private.collection_application_queue)<>1
 or not exists(select from naxa_control_private.collection_application_queue where state='pending' and evidence_id=(current_setting('fixture.result')::jsonb->>'credit_id')::uuid)
 or not exists(select from naxa_control_private.collection_credit_evidence where verified_by='19000000-0000-4000-8000-000000000001' and verified_at between occurred_at and clock_timestamp())
 or exists(select from public.ns_subscription_intents where status<>'submitted') then raise exception 'REPLAY_STATE_INVALID';end if;
 raise notice 'CREDIT_REPLAY_PASS: one timestamped evidence, one claim, one pending queue entry, no activation, revoked replay denied';
end $$;
