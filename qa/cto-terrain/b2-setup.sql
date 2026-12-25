-- This test runs on the recreated, synthetic 50-table backup, not the source.
-- Use three separate test identities. Do not reactivate the historical device.
insert into auth.sessions values
 ('aaaaaaaa-0000-4000-8000-000000000001','11111111-1111-4111-8111-111111111111'),
 ('aaaaaaaa-0000-4000-8000-000000000002','22222222-2222-4222-8222-222222222222'),
 ('aaaaaaaa-0000-4000-8000-000000000003','77777777-7777-4777-8777-777777777777');
insert into public.cz_b1_devices(session_id,member_id,device_id,label)
 select id,user_id,gen_random_uuid(),'after restore' from auth.sessions;
insert into public.cz_b2_cycles(id,group_id,label,mode,state,rules_version,unit_xaf,due)
 values('aa000000-0000-4000-8000-000000000001','88888888-8888-4888-8888-000000000001','After restore','fixed','open',1,500,current_date);
insert into public.cz_b2_parts(cycle_id,member_id,parts)
 values('aa000000-0000-4000-8000-000000000001','22222222-2222-4222-8222-222222222222',2);
insert into public.cz_b2_obligations(id,cycle_id,member_id,part_no,amount_xaf,due)
 select ('ab000000-0000-4000-8000-00000000000'||n)::uuid,'aa000000-0000-4000-8000-000000000001','22222222-2222-4222-8222-222222222222',n,500,current_date from generate_series(1,2) as n;
-- Explicit arguments allow two independent connections to replay the same submission.
create function public.qa_grouped() returns jsonb language sql security invoker as $$
 select public.cz_b2_action('22222222-2222-4222-8222-222222222222','aaaaaaaa-0000-4000-8000-000000000002','b2_declare_grouped',
  jsonb_build_object('group_id','88888888-8888-4888-8888-000000000001','cycle_id','aa000000-0000-4000-8000-000000000001',
   'method','mtn_momo','amount_xaf',300,'reference_hash',repeat('a1',32),'reference_mask','••••DEMO',
   'allocations','[{"obligation_id":"ab000000-0000-4000-8000-000000000001","amount_xaf":100},{"obligation_id":"ab000000-0000-4000-8000-000000000002","amount_xaf":200}]'::jsonb),
  'bb000000-0000-4000-8000-000000000001')
$$;
