begin;
create temporary table ly_auth_orgs(id uuid,active boolean);
create temporary table ly_bill_subscription(org_id uuid,administratively_suspended boolean,valid_until timestamptz);
create temporary table ly_auth_accounts(id uuid,org_id uuid,role_code text,active boolean,password_change_required boolean,reset_pending boolean,discovery_completed boolean,tour_completed boolean);
create temporary table ly_auth_landlord_qr(org_id uuid primary key,active boolean default true,code uuid default gen_random_uuid(),changed_at timestamptz);
create temporary table ly_auth_audit(actor_id uuid,target_id uuid,action text);
do $$begin if (select prosrc from pg_proc where proname='ly_bill_active' and pronamespace='public'::regnamespace) is distinct from $src$
select exists(select 1 from public.ly_bill_subscription s join public.ly_auth_orgs o on o.id=s.org_id where s.org_id=p_org and o.active and not s.administratively_suspended and s.valid_until>now())
$src$ then raise exception 'Source changed';end if;end$$;
create function pg_temp.ly_bill_active(p_org uuid) returns boolean language sql as $fn$
select exists(select 1 from pg_temp.ly_bill_subscription s join pg_temp.ly_auth_orgs o on o.id=s.org_id where s.org_id=p_org and o.active and not s.administratively_suspended and s.valid_until>now())
$fn$;
do $$begin if (select prosrc from pg_proc where proname='ly_auth_landlord_qr_change' and pronamespace='public'::regnamespace) is distinct from $src$
declare o uuid;c uuid;
begin
 select a.org_id into o from public.ly_auth_accounts a join public.ly_auth_orgs z on z.id=a.org_id where a.id=p_actor and a.role_code='owner' and a.active and z.active and not a.password_change_required and not a.reset_pending and (a.role_code='owner' or (a.discovery_completed and a.tour_completed));
 if o is null then return null;end if;
 if p_action='revoke' then
  update public.ly_auth_landlord_qr set active=false,changed_at=now() where org_id=o and active returning code into c;
  if c is not null then insert into public.ly_auth_audit(actor_id,target_id,action) values(p_actor,p_actor,'landlord.qr.revoked');end if;
  return c;
 end if;
 if p_action not in ('generate','rotate') or not public.ly_bill_active(o) then return null;end if;
 if p_action='generate' then
  insert into public.ly_auth_landlord_qr(org_id) values(o) on conflict(org_id) do update set code=case when public.ly_auth_landlord_qr.active then public.ly_auth_landlord_qr.code else gen_random_uuid() end,active=true,changed_at=now() returning code into c;
 else
  insert into public.ly_auth_landlord_qr(org_id) values(o) on conflict(org_id) do update set code=gen_random_uuid(),active=true,changed_at=now() returning code into c;
 end if;
 insert into public.ly_auth_audit(actor_id,target_id,action) values(p_actor,p_actor,'landlord.qr.'||p_action);
 return c;
end$src$ then raise exception 'Source changed';end if;end$$;
create function pg_temp.ly_auth_landlord_qr_change(p_actor uuid, p_action text) returns uuid language plpgsql as $fn$
declare o uuid;c uuid;
begin
 select a.org_id into o from pg_temp.ly_auth_accounts a join pg_temp.ly_auth_orgs z on z.id=a.org_id where a.id=p_actor and a.role_code='owner' and a.active and z.active and not a.password_change_required and not a.reset_pending and (a.role_code='owner' or (a.discovery_completed and a.tour_completed));
 if o is null then return null;end if;
 if p_action='revoke' then
  update pg_temp.ly_auth_landlord_qr set active=false,changed_at=now() where org_id=o and active returning code into c;
  if c is not null then insert into pg_temp.ly_auth_audit(actor_id,target_id,action) values(p_actor,p_actor,'landlord.qr.revoked');end if;
  return c;
 end if;
 if p_action not in ('generate','rotate') or not pg_temp.ly_bill_active(o) then return null;end if;
 if p_action='generate' then
  insert into pg_temp.ly_auth_landlord_qr(org_id) values(o) on conflict(org_id) do update set code=case when pg_temp.ly_auth_landlord_qr.active then pg_temp.ly_auth_landlord_qr.code else gen_random_uuid() end,active=true,changed_at=now() returning code into c;
 else
  insert into pg_temp.ly_auth_landlord_qr(org_id) values(o) on conflict(org_id) do update set code=gen_random_uuid(),active=true,changed_at=now() returning code into c;
 end if;
 insert into pg_temp.ly_auth_audit(actor_id,target_id,action) values(p_actor,p_actor,'landlord.qr.'||p_action);
 return c;
end$fn$;
do $$
declare actor uuid:=gen_random_uuid();org uuid:=gen_random_uuid();code1 uuid;code2 uuid;
begin
 insert into pg_temp.ly_auth_orgs values(org,true);
 insert into pg_temp.ly_auth_accounts values(actor,org,'owner',true,false,false,true,true);
 insert into pg_temp.ly_bill_subscription values(org,false,null);
 if pg_temp.ly_auth_landlord_qr_change(actor,'generate') is not null then raise exception 'Free';end if;
 update pg_temp.ly_bill_subscription set valid_until=now()+interval '1 day';
 code1:=pg_temp.ly_auth_landlord_qr_change(actor,'generate');
 if code1 is null or pg_temp.ly_auth_landlord_qr_change(actor,'generate') is distinct from code1 then raise exception 'Idempotence';end if;
 update pg_temp.ly_bill_subscription set valid_until=now();
 if pg_temp.ly_bill_active(org) or pg_temp.ly_auth_landlord_qr_change(actor,'rotate') is not null then raise exception 'Expiry';end if;
 update pg_temp.ly_bill_subscription set valid_until=now()+interval '30 days';
 code2:=pg_temp.ly_auth_landlord_qr_change(actor,'rotate');
 if code2 is null or code2=code1 then raise exception 'Rotation';end if;
 update pg_temp.ly_auth_accounts set role_code='tenant';
 if pg_temp.ly_auth_landlord_qr_change(actor,'revoke') is not null then raise exception 'Role';end if;
 update pg_temp.ly_auth_accounts set role_code='owner';
 if pg_temp.ly_auth_landlord_qr_change(actor,'revoke') is distinct from code2 then raise exception 'Revoke';end if;
end $$;
select active,count(*) from pg_temp.ly_auth_landlord_qr group by active;
rollback;
