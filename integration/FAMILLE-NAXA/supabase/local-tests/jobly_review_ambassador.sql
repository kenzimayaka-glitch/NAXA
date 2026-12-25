begin;
select set_config('request.jwt.claim.sub','19000000-0000-4000-8000-000000000002',true);
select set_config('request.jwt.claims','{"aal":"aal2","session_id":"29000000-0000-4000-8000-000000000002"}',true);
do $$begin
 if naxa_control_private.operator_role() is distinct from 'brand_ambassador' then raise exception 'ACTIVE_AMBASSADOR_REQUIRED';end if;
end $$;
set local role authenticated;
do $$begin
 begin perform public.naxa_control_collection_pending_declarations();raise exception 'AMBASSADOR_READ_ALLOWED';
 exception when insufficient_privilege then if sqlerrm<>'COLLECTION_ACCESS_DENIED' then raise;end if;end;
 begin perform public.naxa_control_collection_review_declared_credit('naxa-services','49000000-0000-4000-8000-000000000001','FIXTURE0001','699000003',5000,current_setting('fixture.occurred')::timestamptz,'operator_statement','synthetic-review',true);raise exception 'AMBASSADOR_REVIEW_ALLOWED';
 exception when insufficient_privilege then if sqlerrm<>'COLLECTION_ACCESS_DENIED' then raise;end if;end;
end $$;
reset role;
do $$begin
 if exists(select from naxa_control_private.collection_credit_evidence) or exists(select from naxa_control_private.collection_native_intent)
 or exists(select from naxa_control_private.collection_credit_claim) or exists(select from naxa_control_private.collection_application_queue)
 or exists(select from public.ns_subscription_intents where status<>'submitted') then raise exception 'DENIAL_WROTE_STATE';end if;
 raise notice 'AMBASSADOR_DENIED_PASS: active AAL2, read denied, approval denied, no evidence, no claim, no activation';
end $$;
commit;
