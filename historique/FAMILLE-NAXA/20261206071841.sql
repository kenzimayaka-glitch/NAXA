set local lock_timeout='3s'; set local statement_timeout='30s';
do $guard$ begin if to_regclass('public.ly_n6_owner_decision_review') is not null or to_regprocedure('public.ly_n6_owner_decision_journal(uuid,uuid,uuid,text,jsonb)') is not null or to_regprocedure('public.ly_n6_account(uuid,uuid,uuid)') is null or to_regprocedure('public.ly_bill_core_active(uuid)') is null then raise exception 'LOYABLE journal migration prerequisite mismatch';end if;end $guard$;
-- Append-only recommendation review journal. Approval is an acknowledgement, NEVER execution.
create table public.ly_n6_owner_decision_review(
 org_id uuid not null references public.ly_auth_orgs(id),
 actor uuid not null references public.ly_auth_accounts(id),
 device_id uuid not null references public.ly_auth_devices(id),
 event_id uuid not null, site_id uuid not null,
 kind text not null check(kind in ('rent','lease','unit')),
 record_id uuid not null, decision text not null check(decision in ('approved','dismissed')),
 unit_label text not null, record_date date, amount bigint,
 created_at timestamptz not null default clock_timestamp(),
 primary key(org_id,actor,event_id),
 foreign key(site_id,org_id) references public.ly_auth_sites(id,org_id),
 check((kind='rent' and amount>0 and record_date is not null) or (kind='lease' and amount is null and record_date is not null) or (kind='unit' and amount is null and record_date is null))
);
create index ly_n6_owner_decision_history on public.ly_n6_owner_decision_review(org_id,created_at desc,event_id desc);
alter table public.ly_n6_owner_decision_review enable row level security;
alter table public.ly_n6_owner_decision_review force row level security;
revoke all on public.ly_n6_owner_decision_review from public,anon,authenticated,service_role;
grant select,insert on public.ly_n6_owner_decision_review to service_role;
create function public.ly_n6_owner_decision_journal(p_actor uuid,p_org uuid,p_device uuid,p_op text,p jsonb)
returns jsonb language plpgsql volatile security invoker set search_path=pg_catalog,public as $f$
declare today date:=(now() at time zone 'Africa/Douala')::date; target uuid; event uuid; site_filter uuid; target_site uuid; label text; target_date date; target_amount bigint; k text; choice text; prior public.ly_n6_owner_decision_review%rowtype; off_n integer;
begin
 if not public.ly_n6_account(p_actor,p_org,p_device) or not public.ly_bill_core_active(p_org) or not exists(select 1 from public.ly_auth_accounts where id=p_actor and org_id=p_org and role_code='owner') or jsonb_typeof(p) is distinct from 'object' then return null;end if;
 if p_op='n6_owner_decision_history' then
  if (p-'site_id'-'offset')<>'{}'::jsonb or coalesce(p->>'offset','0')!~'^[0-9]{1,6}$' then return null;end if;
  site_filter:=nullif(p->>'site_id','')::uuid;off_n:=coalesce((p->>'offset')::integer,0);
  if site_filter is not null and not exists(select 1 from public.ly_auth_sites where id=site_filter and org_id=p_org and active) then return null;end if;
  return jsonb_build_object('rows',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc,x.event_id desc) from (select r.event_id,r.kind,r.record_id,r.decision,r.unit_label,r.record_date,r.amount,r.created_at,a.display_name as actor_label,st.name as site_label from public.ly_n6_owner_decision_review r join public.ly_auth_accounts a on a.id=r.actor and a.org_id=r.org_id join public.ly_auth_sites st on st.id=r.site_id and st.org_id=r.org_id where r.org_id=p_org and (site_filter is null or r.site_id=site_filter) order by r.created_at desc,r.event_id desc limit 20 offset off_n)x),'[]'::jsonb),'has_more',exists(select 1 from public.ly_n6_owner_decision_review where org_id=p_org and (site_filter is null or site_id=site_filter) order by created_at desc,event_id desc limit 1 offset off_n+20));
 end if;
 if p_op<>'n6_owner_decision_record' or (p-'kind'-'record_id'-'event_id'-'decision'-'record_date'-'amount'-'site_id')<>'{}'::jsonb or not (p ?& array['kind','record_id','event_id','decision','record_date','amount','site_id']) then return null;end if;
 k:=p->>'kind';choice:=p->>'decision';target:=(p->>'record_id')::uuid;event:=(p->>'event_id')::uuid;site_filter:=nullif(p->>'site_id','')::uuid;
 if target is null or event is null or k is null or k not in ('rent','lease','unit') or choice is null or choice not in ('approved','dismissed') then return null;end if;
 perform pg_advisory_xact_lock(hashtextextended('loyable:decision:'||p_org::text||':'||p_actor::text||':'||event::text,0));
 select * into prior from public.ly_n6_owner_decision_review where org_id=p_org and actor=p_actor and event_id=event;
 if found then
  if prior.kind<>k or prior.record_id<>target or prior.decision<>choice or prior.record_date is distinct from (p->>'record_date')::date or prior.amount is distinct from (p->>'amount')::bigint or (site_filter is not null and prior.site_id<>site_filter) then return null;end if;
  return jsonb_build_object('saved',true,'event_id',prior.event_id,'created_at',prior.created_at);
 end if;
 if k='rent' then
  select u.site_id,u.label,d.due_on,d.amount-coalesce((select sum(pay.amount) from public.ly_property_payment pay where pay.due_id=d.id and pay.org_id=p_org),0) into target_site,label,target_date,target_amount from public.ly_property_due d join public.ly_property_lease l on l.id=d.lease_id and l.org_id=d.org_id join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where d.id=target and d.org_id=p_org and d.kind='rent' and d.due_on<today;
  if target_amount is null or target_amount<=0 then return null;end if;
 elsif k='lease' then
  select u.site_id,u.label,l.ends_on into target_site,label,target_date from public.ly_property_lease l join public.ly_property_unit u on u.id=l.unit_id and u.org_id=l.org_id where l.id=target and l.org_id=p_org and l.starts_on<=today and l.ends_on between today and today+30 and not exists(select 1 from public.ly_property_lease_close c where c.lease_id=l.id);
 else
  select u.site_id,u.label into target_site,label from public.ly_property_unit u where u.id=target and u.org_id=p_org and not exists(select 1 from public.ly_property_lease l where l.unit_id=u.id and l.org_id=p_org and l.starts_on<=today and l.ends_on>=today and not exists(select 1 from public.ly_property_lease_close c where c.lease_id=l.id));
 end if;
 if target_site is null or (site_filter is not null and target_site<>site_filter) or not exists(select 1 from public.ly_auth_sites where id=target_site and org_id=p_org and active) or target_date is distinct from (p->>'record_date')::date or target_amount is distinct from (p->>'amount')::bigint then return null;end if;
 insert into public.ly_n6_owner_decision_review(org_id,actor,device_id,event_id,site_id,kind,record_id,decision,unit_label,record_date,amount) values(p_org,p_actor,p_device,event,target_site,k,target,choice,label,target_date,target_amount) returning * into prior;
 return jsonb_build_object('saved',true,'event_id',prior.event_id,'created_at',prior.created_at);
exception when invalid_text_representation or invalid_datetime_format or datetime_field_overflow or numeric_value_out_of_range then return null;
end $f$;
revoke all on function public.ly_n6_owner_decision_journal(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.ly_n6_owner_decision_journal(uuid,uuid,uuid,text,jsonb) to service_role;

do $check$ begin if not exists(select 1 from pg_class where oid='public.ly_n6_owner_decision_review'::regclass and relrowsecurity and relforcerowsecurity) or has_table_privilege('anon','public.ly_n6_owner_decision_review','SELECT,INSERT,UPDATE,DELETE,TRUNCATE') or has_table_privilege('authenticated','public.ly_n6_owner_decision_review','SELECT,INSERT,UPDATE,DELETE,TRUNCATE') or has_table_privilege('service_role','public.ly_n6_owner_decision_review','UPDATE,DELETE,TRUNCATE') or not has_table_privilege('service_role','public.ly_n6_owner_decision_review','SELECT') or not has_table_privilege('service_role','public.ly_n6_owner_decision_review','INSERT') or has_function_privilege('anon','public.ly_n6_owner_decision_journal(uuid,uuid,uuid,text,jsonb)','EXECUTE') or has_function_privilege('authenticated','public.ly_n6_owner_decision_journal(uuid,uuid,uuid,text,jsonb)','EXECUTE') or not has_function_privilege('service_role','public.ly_n6_owner_decision_journal(uuid,uuid,uuid,text,jsonb)','EXECUTE') then raise exception 'LOYABLE journal ACL mismatch';end if;end $check$;