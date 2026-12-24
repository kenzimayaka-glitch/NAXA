-- Disposable local PostgreSQL only. Requires n1-auth through n6.
begin;
do $test$
declare
  a uuid := gen_random_uuid();
  b uuid := gen_random_uuid();
  d uuid := gen_random_uuid();
  bd uuid := gen_random_uuid();
  o uuid := gen_random_uuid();
  other_org uuid := gen_random_uuid();
  old_token text := repeat('A', 48);
  new_token text := repeat('B', 48);
  u uuid;
  z record;
begin
  insert into public.ly_auth_orgs(id,name) values(o,'Test A'),(other_org,'Test B');
  for z in select * from (values(a,o,d,'owner','T6OWN'),(b,other_org,bd,'owner','T6OTHER')) v(id,org,device,role,code) loop
   u:=gen_random_uuid();insert into auth.users(id) values(u);
   insert into public.ly_auth_accounts(id,auth_user_id,login_id,auth_alias,org_id,display_name,role_code,password_change_required,discovery_completed,tour_completed,accepted_legal_documents) values(z.id,u,'LY-'||z.code,z.code||'@example.invalid',z.org,z.code,z.role,false,true,true,array['terms:2026-11-v1','privacy:2026-11-v1']);
   insert into public.ly_auth_devices(id,account_id,installation_id,session_id,refresh_hash) values(z.device,z.id,gen_random_uuid(),gen_random_uuid(),z.device::text);
  end loop;
  if public.ly_n6_push_registration(a,o,d,old_token,true) is not true then raise exception 'initial'; end if;
  if public.ly_n6_push_registration(b,other_org,bd,old_token,true) is not false then raise exception 'foreign reuse'; end if;
  if public.ly_n6_push_registration(a,o,d,new_token,true) is not true then raise exception 'rotation'; end if;
  if public.ly_n6_push_invalid(d,old_token) is not false then raise exception 'late failure'; end if;
  if not exists (select 1 from public.ly_n6_push_device where device_id=d and token=new_token and active) then
    raise exception 'replacement lost';
  end if;
  if public.ly_n6_push_registration(a,o,d,null,false) is not true then raise exception 'opt out'; end if;
  if exists (select 1 from public.ly_n6_push_device where device_id=d and active) then raise exception 'still active'; end if;
  update public.ly_auth_devices set revoked=true where id=d;
  if public.ly_n6_push_registration(a,o,d,old_token,true) is not false then raise exception 'revoked'; end if;
  raise notice 'LOYABLE_PUSH_ROTATION_PASS';
end $test$;
rollback;
