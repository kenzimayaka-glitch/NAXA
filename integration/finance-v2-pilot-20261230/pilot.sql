\set ON_ERROR_STOP on
CREATE SCHEMA private;
CREATE SCHEMA famille_core;
CREATE SCHEMA famille_private;
CREATE SCHEMA naxa_control_private;
CREATE ROLE anon NOLOGIN;
CREATE ROLE authenticated NOLOGIN;
CREATE ROLE service_role NOLOGIN;
CREATE FUNCTION private.naxa_six_actor() RETURNS uuid LANGUAGE sql STABLE AS $$ SELECT NULLIF(current_setting('lab.finance_actor',true),'')::uuid $$;
CREATE TABLE famille_core.applications(id uuid,code text,status text);
CREATE TABLE famille_core.organizations(id uuid,status text,deleted_at timestamptz);
CREATE TABLE famille_core.organization_apps(app_id uuid,organization_id uuid,status text);
CREATE TABLE famille_core.locations(id uuid,organization_id uuid,status text,deleted_at timestamptz);
CREATE TABLE famille_core.client_app_access(app_id uuid,user_id uuid,status text,revoked_at timestamptz,granted_by uuid);
CREATE TABLE naxa_control_private.account_decisions(user_id uuid,app_id uuid,actor uuid,decision text,decided_at timestamptz);
CREATE TABLE famille_core.memberships(id uuid,user_id uuid,app_id uuid,organization_id uuid,status text);
CREATE TABLE famille_core.role_assignments(membership_id uuid,app_id uuid,organization_id uuid,location_id uuid,role_code text,status text,revoked_at timestamptz,starts_at timestamptz,expires_at timestamptz);
CREATE TABLE famille_private.account_app_access(user_id uuid,organization_id uuid,app_code text,role_code text,location_id uuid,status text,starts_at timestamptz,ends_at timestamptz);
CREATE TABLE famille_core.subscriptions(id uuid,app_id uuid,organization_id uuid,plan_id uuid,status text,starts_at timestamptz,ends_at timestamptz);
CREATE TABLE famille_core.plans(id uuid,app_id uuid,status text,billing_period text,name text,amount_fcfa bigint);
CREATE TABLE private.finance_access(site uuid,actor uuid,can_write boolean,valid_until timestamptz);
CREATE TABLE private.finance_terms(site uuid,actor uuid,edition text);
CREATE TABLE private.finance_institution_bindings(site uuid,actor uuid,org uuid,app uuid,subscription uuid,decision_at timestamptz,approved_by uuid,revision integer,valid_until timestamptz,revoked timestamptz);
CREATE TABLE private.finance_status_reading(site uuid,revision int,state text,valid_from timestamptz,valid_until timestamptz,plan text,base int,allowance int,candidate int,incidents int,failures int,capacity int,consumed int,queued int);
CREATE TABLE private.finance_status_rights(site uuid,actor uuid,purpose text,start_at timestamptz,ends_at timestamptz,revoked timestamptz);
CREATE TABLE private.finance_navigation_policy(site uuid,actor uuid,period date,revision int,reader boolean,routes int[],starts timestamptz,ends timestamptz,revoked timestamptz);
CREATE TABLE private.finance_posting_mandates(site uuid,actor uuid,can_prepare boolean,can_approve boolean,starts timestamptz,ends timestamptz);
CREATE TABLE private.finance_close_mandates(site uuid,actor uuid,may_seal boolean,may_reopen boolean,may_carry boolean,starts timestamptz,ends timestamptz);
CREATE TABLE private.finance_review_assignments(site uuid,owner_id uuid,reviewer uuid,begins timestamptz,ends timestamptz,revoked timestamptz);
CREATE TABLE private.finance_extract_mandates(site uuid,actor uuid,issued timestamptz,expires timestamptz,revoked timestamptz);
CREATE TABLE private.finance_till_mandates(site uuid,cashier uuid,reviewer uuid,begins timestamptz,ends timestamptz,revoked timestamptz);
CREATE TABLE private.finance_audit_mandates(site uuid,client uuid,reviewer uuid,starts timestamptz,ends timestamptz,revoked timestamptz);
CREATE TABLE private.finance_exercises(site uuid,evidence uuid,since date,last_day date);
CREATE TABLE private.finance_entities(site uuid,company uuid,niu text,country text);
CREATE TABLE private.finance_entity_proofs(site uuid,evidence uuid,company uuid,niu text,country text,legal_name text,regime text,framework text,currency text,cancelled timestamptz,valid_from date,valid_until date,checked_on date);
CREATE TABLE private.finance_frameworks(country text,regime text,framework text,valid_from date,valid_until date);

CREATE OR REPLACE FUNCTION private.finance_institution_until(s uuid, who uuid, purpose text)
 RETURNS timestamp with time zone
 LANGUAGE plpgsql
 SET search_path TO ''
AS $function$
declare cutoff timestamptz;
begin
 if who is null or who is distinct from private.naxa_six_actor() or purpose is null or purpose not in ('health','plan','dossier') then raise insufficient_privilege;end if;
 select least(o.valid_until,b.ends_at,ra.expires_at,ac.ends_at,x.valid_until,h.valid_until)
 into cutoff from private.finance_institution_bindings o
 join famille_core.applications a on a.id=o.app and a.code='naxa_finance' and a.status='active'
 join famille_core.organizations g on g.id=o.org and g.status='active' and g.deleted_at is null
 join famille_core.organization_apps oa on oa.app_id=a.id and oa.organization_id=o.org and oa.status='active'
 join famille_core.locations loc on loc.id=o.site and loc.organization_id=o.org and loc.status='active' and loc.deleted_at is null
 join famille_core.client_app_access c on c.app_id=a.id and c.user_id=o.actor and c.status='granted' and c.revoked_at is null
 join naxa_control_private.account_decisions d on d.user_id=o.actor and d.app_id=a.id and d.actor=c.granted_by and d.decision='granted' and d.decided_at=o.decision_at
 join famille_core.memberships m on m.user_id=o.actor and m.app_id=a.id and m.organization_id=o.org and m.status='active'
 join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=a.id and ra.organization_id=o.org and ra.location_id=o.site
 join famille_private.account_app_access ac on ac.user_id=o.actor and ac.organization_id=o.org and ac.app_code=a.code and ac.role_code=ra.role_code and ac.location_id=o.site
 join famille_core.subscriptions b on b.id=o.subscription and b.app_id=a.id and b.organization_id=o.org
 join famille_core.plans p on p.app_id=a.id and p.id=b.plan_id
 join private.finance_access x on x.actor=o.actor and x.site=o.site
 join private.finance_terms t on t.actor=o.actor and t.site=o.site and t.edition='finance-org-20261225.1'
 join private.finance_status_reading h on h.site=o.site and h.revision=o.revision
 where o.site=s and o.actor=who and o.revoked is null and o.approved_by<>d.actor and d.actor<>who
 and not exists(select from naxa_control_private.account_decisions newer where newer.app_id=o.app and newer.user_id=o.actor and newer.decided_at>=d.decided_at and (newer.decision is distinct from 'granted' or newer.decided_at>d.decided_at))
 and ra.status='active' and ra.revoked_at is null and ra.starts_at<=clock_timestamp()
 and ac.status='active' and ac.starts_at<=clock_timestamp()
 and b.status='active' and b.starts_at<=clock_timestamp() and b.ends_at is not null
 and p.status='active' and p.billing_period='monthly' and p.name=h.plan and p.amount_fcfa=h.base
 and (h.plan,h.base,h.allowance) in (('ACCESS',7500,2),('PREMIUM',15000,5),('CABINET',35000,5))
 and h.state='ACTIVE' and h.valid_from<=clock_timestamp()
 and not exists(select from private.finance_status_reading n where n.site=s and n.revision>h.revision and n.valid_from<=clock_timestamp())
 and (purpose<>'dossier' or (x.can_write and h.plan in ('PREMIUM','CABINET')))
 for share of o,a,g,oa,loc,c,d,m,ra,ac,b,p,x,t,h;
 if cutoff is null or cutoff<=clock_timestamp() then raise insufficient_privilege;end if;
 return cutoff;
end $function$
;
CREATE OR REPLACE FUNCTION public.finance_scope(s uuid, kind text)
 RETURNS jsonb
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
 SET lock_timeout TO '4s'
AS $function$
declare a uuid:=private.naxa_six_actor(); r private.finance_status_reading%rowtype; cutoff timestamptz; fields jsonb; remaining int;
begin
 select least(g.ends_at,x.valid_until,private.finance_institution_until(s,a,kind)) into cutoff from private.finance_status_rights g join private.finance_access x using(site,actor)
 join private.finance_terms t using(site,actor) where g.site=s and g.actor=a and g.purpose=kind and g.revoked is null
 and g.start_at<=clock_timestamp() and t.edition='finance-org-20261225.1' for share of x,t,g;
 if not found or cutoff<=clock_timestamp() then raise insufficient_privilege;end if;
 select * into r from private.finance_status_reading where site=s and valid_from<=clock_timestamp() order by revision desc limit 1 for share;
 if not found then raise insufficient_privilege;end if;
 cutoff:=least(cutoff,private.finance_institution_until(s,a,kind));
 remaining:=least(60000,floor(extract(epoch from least(r.valid_until,cutoff)-clock_timestamp())*1000));
 if remaining<1 then raise insufficient_privilege;end if;
 if kind='plan' then
   if not coalesce((r.plan,r.base,r.allowance) in (('ACCESS',7500,2),('PREMIUM',15000,5),('CABINET',35000,5)),false) then raise insufficient_privilege;end if;
   fields:=jsonb_build_object('plan',r.plan,'monthly_base_xaf',r.base,'allowance',r.allowance,
    'unit',case when r.plan='CABINET' then 'independent_files' else 'users_per_file' end,'starting_price',r.plan='CABINET');
 elsif kind='health' then
   if not coalesce(r.candidate>0 and r.capacity>0 and r.consumed between 0 and r.capacity and r.queued>=0 and r.incidents>=0 and r.failures>=0,false) then raise insufficient_privilege;end if;
   fields:=jsonb_build_object('candidate',r.candidate,'incidents',r.incidents,'failures',r.failures,'capacity',r.capacity,
      'free',r.capacity-r.consumed,'queued',r.queued,'excess',greatest(0,r.queued-(r.capacity-r.consumed)));
 else raise insufficient_privilege; end if;
 return fields||jsonb_build_object('actor',a,'site',s,'kind',kind,'revision',r.revision,'state',r.state,'ttl_ms',remaining);
end $function$
;
CREATE OR REPLACE FUNCTION public.finance_access_check(s uuid)
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO ''
AS $function$
 select exists(select 1 from private.finance_access x where x.actor=private.naxa_six_actor()
   and x.site=s and x.can_write and x.valid_until>statement_timestamp())
$function$
;
CREATE OR REPLACE FUNCTION public.finance_site_context(s uuid)
 RETURNS jsonb
 LANGUAGE plpgsql
 STABLE SECURITY DEFINER
 SET search_path TO ''
 SET statement_timeout TO '4s'
AS $function$
declare
 a uuid:=private.naxa_six_actor();
 d date:=(statement_timestamp() at time zone 'Africa/Douala')::date;
 yr jsonb;
begin
 if a is null or s is null or not exists(
    select 1 from private.finance_access w join private.finance_terms t using(actor,site)
    where w.site=s and w.actor=a and w.can_write and w.valid_until>statement_timestamp()
    and t.edition='finance-org-20261225.1') then raise insufficient_privilege;end if;
 select jsonb_build_object('name',p.legal_name,'since',e.since,'until',e.last_day,
   'regime',p.regime,'framework',p.framework,'currency',p.currency)
 into yr
 from private.finance_exercises e
 join private.finance_entities org on org.site=e.site
 join private.finance_entity_proofs p on p.site=e.site and p.evidence=e.evidence and org.company=p.company
   and org.niu=p.niu and org.country=p.country
 where e.site=s and d between e.since and e.last_day and p.cancelled is null
   and p.valid_from<=e.since and p.valid_until>=e.last_day and p.checked_on<=d
   and exists(select 1 from private.finance_frameworks f where f.country=p.country
     and f.regime=p.regime and f.framework=p.framework and f.valid_from<=e.since and f.valid_until>=e.last_day)
 order by e.since desc limit 1;
 return jsonb_build_object('actor',a,'site',s,'day',d,'period',yr);
end $function$
;
CREATE FUNCTION private.finance_tariff_v2(plan text, base integer, allowance integer)
RETURNS boolean LANGUAGE sql IMMUTABLE SECURITY INVOKER SET search_path TO ''
AS $f$ SELECT coalesce((plan,base,allowance) IN (('ACCESS',5000,2),('PREMIUM',10000,5),('PRO',25000,5)),false) $f$;
REVOKE ALL ON FUNCTION private.finance_tariff_v2(text,integer,integer) FROM PUBLIC,anon,authenticated,service_role;
CREATE FUNCTION private.finance_institution_until_v2(s uuid, who uuid, purpose text)
 RETURNS timestamp with time zone
 LANGUAGE plpgsql
 SET search_path TO ''
AS $function$
declare cutoff timestamptz;
begin
 if who is null or who is distinct from private.naxa_six_actor() or purpose is null or purpose not in ('health','plan','dossier') then raise insufficient_privilege;end if;
 select least(o.valid_until,b.ends_at,ra.expires_at,ac.ends_at,x.valid_until,h.valid_until)
 into cutoff from private.finance_institution_bindings o
 join famille_core.applications a on a.id=o.app and a.code='naxa_finance' and a.status='active'
 join famille_core.organizations g on g.id=o.org and g.status='active' and g.deleted_at is null
 join famille_core.organization_apps oa on oa.app_id=a.id and oa.organization_id=o.org and oa.status='active'
 join famille_core.locations loc on loc.id=o.site and loc.organization_id=o.org and loc.status='active' and loc.deleted_at is null
 join famille_core.client_app_access c on c.app_id=a.id and c.user_id=o.actor and c.status='granted' and c.revoked_at is null
 join naxa_control_private.account_decisions d on d.user_id=o.actor and d.app_id=a.id and d.actor=c.granted_by and d.decision='granted' and d.decided_at=o.decision_at
 join famille_core.memberships m on m.user_id=o.actor and m.app_id=a.id and m.organization_id=o.org and m.status='active'
 join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=a.id and ra.organization_id=o.org and ra.location_id=o.site
 join famille_private.account_app_access ac on ac.user_id=o.actor and ac.organization_id=o.org and ac.app_code=a.code and ac.role_code=ra.role_code and ac.location_id=o.site
 join famille_core.subscriptions b on b.id=o.subscription and b.app_id=a.id and b.organization_id=o.org
 join famille_core.plans p on p.app_id=a.id and p.id=b.plan_id
 join private.finance_access x on x.actor=o.actor and x.site=o.site
 join private.finance_terms t on t.actor=o.actor and t.site=o.site and t.edition='finance-org-20261225.1'
 join private.finance_status_reading h on h.site=o.site and h.revision=o.revision
 where o.site=s and o.actor=who and o.revoked is null and o.approved_by<>d.actor and d.actor<>who
 and not exists(select from naxa_control_private.account_decisions newer where newer.app_id=o.app and newer.user_id=o.actor and newer.decided_at>=d.decided_at and (newer.decision is distinct from 'granted' or newer.decided_at>d.decided_at))
 and ra.status='active' and ra.revoked_at is null and ra.starts_at<=clock_timestamp()
 and ac.status='active' and ac.starts_at<=clock_timestamp()
 and b.status='active' and b.starts_at<=clock_timestamp() and b.ends_at is not null
 and p.status='active' and p.billing_period='monthly' and p.name=h.plan and p.amount_fcfa=h.base
 and private.finance_tariff_v2(h.plan,h.base,h.allowance)
 and h.state='ACTIVE' and h.valid_from<=clock_timestamp()
 and not exists(select from private.finance_status_reading n where n.site=s and n.revision>h.revision and n.valid_from<=clock_timestamp())
 and (purpose<>'dossier' or (x.can_write and h.plan in ('PREMIUM','PRO')))
 for share of o,a,g,oa,loc,c,d,m,ra,ac,b,p,x,t,h;
 if cutoff is null or cutoff<=clock_timestamp() then raise insufficient_privilege;end if;
 return cutoff;
end $function$
;
REVOKE ALL ON FUNCTION private.finance_institution_until_v2(uuid,uuid,text) FROM PUBLIC,anon,authenticated,service_role;
CREATE FUNCTION private.finance_scope_v2(s uuid, kind text)
 RETURNS jsonb
 LANGUAGE plpgsql
 SECURITY INVOKER
 SET search_path TO ''
 SET lock_timeout TO '4s'
AS $function$
declare a uuid:=private.naxa_six_actor(); r private.finance_status_reading%rowtype; cutoff timestamptz; fields jsonb; remaining int;
begin
 select least(g.ends_at,x.valid_until,private.finance_institution_until_v2(s,a,kind)) into cutoff from private.finance_status_rights g join private.finance_access x using(site,actor)
 join private.finance_terms t using(site,actor) where g.site=s and g.actor=a and g.purpose=kind and g.revoked is null
 and g.start_at<=clock_timestamp() and t.edition='finance-org-20261225.1' for share of x,t,g;
 if not found or cutoff<=clock_timestamp() then raise insufficient_privilege;end if;
 select * into r from private.finance_status_reading where site=s and valid_from<=clock_timestamp() order by revision desc limit 1 for share;
 if not found then raise insufficient_privilege;end if;
 cutoff:=least(cutoff,private.finance_institution_until_v2(s,a,kind));
 remaining:=least(60000,floor(extract(epoch from least(r.valid_until,cutoff)-clock_timestamp())*1000));
 if remaining<1 then raise insufficient_privilege;end if;
 if kind='plan' then
   if not private.finance_tariff_v2(r.plan,r.base,r.allowance) then raise insufficient_privilege;end if;
   fields:=jsonb_build_object('plan',r.plan,'monthly_base_xaf',r.base,'allowance',r.allowance,
    'unit',case when r.plan='PRO' then 'independent_files' else 'users_per_file' end,'starting_price',false,'pricing_revision',2);
 elsif kind='health' then
   if not coalesce(r.candidate>0 and r.capacity>0 and r.consumed between 0 and r.capacity and r.queued>=0 and r.incidents>=0 and r.failures>=0,false) then raise insufficient_privilege;end if;
   fields:=jsonb_build_object('candidate',r.candidate,'incidents',r.incidents,'failures',r.failures,'capacity',r.capacity,
      'free',r.capacity-r.consumed,'queued',r.queued,'excess',greatest(0,r.queued-(r.capacity-r.consumed)));
 else raise insufficient_privilege; end if;
 return fields||jsonb_build_object('actor',a,'site',s,'kind',kind,'revision',r.revision,'state',r.state,'ttl_ms',remaining);
end $function$
;
REVOKE ALL ON FUNCTION private.finance_scope_v2(uuid,text) FROM PUBLIC,anon,authenticated,service_role;
CREATE FUNCTION private.finance_navigation_v2(s uuid)
 RETURNS jsonb
 LANGUAGE plpgsql
 SECURITY INVOKER
 SET search_path TO ''
 SET statement_timeout TO '4s'
AS $function$
declare a uuid:=private.naxa_six_actor(); p private.finance_navigation_policy%rowtype;
 cutoff timestamptz; remaining integer; r integer[]; y date; yr jsonb; deadline timestamptz;
begin
 if a is null or s is null or public.finance_access_check(s) is not true then raise insufficient_privilege;end if;
 cutoff:=private.finance_institution_until_v2(s,a,'plan');
 if cutoff is null or cutoff<=clock_timestamp() then raise insufficient_privilege;end if;
 yr:=public.finance_site_context(s)->'period';
 y:=(yr->>'since')::date;
 if y is null or (yr->>'until') is null then raise insufficient_privilege;end if;
 select * into strict p from private.finance_navigation_policy n
  where n.actor=a and n.site=s and n.period=y and n.starts<=clock_timestamp()
  order by n.revision desc limit 1 for share;
 -- Do not fall back to a superseded revision after a withdrawal.
 if p.revoked is not null or p.ends<=clock_timestamp() then raise insufficient_privilege;end if;
 cutoff:=least(cutoff,p.ends,((yr->>'until')::date+1)::timestamp at time zone 'Africa/Douala');
 r:=p.routes;
 if 15=any(r) then
  select max(m.ends) into deadline from private.finance_posting_mandates m
  where m.site=s and m.actor=a and (m.can_prepare or m.can_approve)
   and m.starts<=clock_timestamp() and m.ends>clock_timestamp();
  if deadline is null then r:=array_remove(r,15);else cutoff:=least(cutoff,deadline);end if;
 end if;
 if 16=any(r) then
  select max(m.ends) into deadline from private.finance_close_mandates m
  where m.site=s and m.actor=a and (m.may_seal or m.may_reopen or m.may_carry)
   and m.starts<=clock_timestamp() and m.ends>clock_timestamp();
  if deadline is null then r:=array_remove(r,16);else cutoff:=least(cutoff,deadline);end if;
 end if;
 if 25=any(r) then
  select max(m.ends) into deadline from private.finance_review_assignments m
  where m.site=s and a in (m.owner_id,m.reviewer) and m.revoked is null
   and m.begins<=clock_timestamp() and m.ends>clock_timestamp();
  if deadline is null then r:=array_remove(r,25);else cutoff:=least(cutoff,deadline);end if;
 end if;
 if 42=any(r) then
  select max(m.ends_at) into deadline from private.finance_status_rights m
  where m.site=s and m.actor=a and m.purpose='plan' and m.revoked is null
   and m.start_at<=clock_timestamp() and m.ends_at>clock_timestamp();
  if deadline is null then r:=array_remove(r,42);else cutoff:=least(cutoff,deadline);end if;
 end if;
 if 41=any(r) then
  select max(m.expires) into deadline from private.finance_extract_mandates m
  where m.site=s and m.actor=a and m.revoked is null
   and m.issued<=clock_timestamp() and m.expires>clock_timestamp();
  if deadline is null then r:=array_remove(r,41);else cutoff:=least(cutoff,deadline);end if;
 end if;
 if 35=any(r) then
  select max(m.ends) into deadline from private.finance_till_mandates m
  where m.site=s and a in(m.cashier,m.reviewer) and m.revoked is null and m.begins<=clock_timestamp() and m.ends>clock_timestamp();
  if deadline is null then r:=array_remove(r,35);else cutoff:=least(cutoff,deadline);end if;
 end if;
 if 20=any(r) then
  select max(m.ends) into deadline from private.finance_audit_mandates m
  where m.site=s and a in(m.client,m.reviewer) and m.revoked is null and m.starts<=clock_timestamp() and m.ends>clock_timestamp();
  if deadline is null then r:=array_remove(r,20);else cutoff:=least(cutoff,deadline);end if;
 end if;
 if 41=any(r) then
  begin
   deadline:=private.finance_institution_until_v2(s,a,'dossier');
   if deadline is null or deadline<=clock_timestamp() then raise insufficient_privilege;end if;
   cutoff:=least(cutoff,deadline);
  exception when insufficient_privilege then r:=array_remove(r,41);
  end;
 end if;
 remaining:=least(60000,floor(extract(epoch from cutoff-clock_timestamp())*1000))::integer;
 if remaining<=0 or cardinality(r)<>(select count(distinct v) from unnest(r) v) then raise insufficient_privilege;end if;
 return jsonb_build_object('actor',a,'site',s,'period',y,'revision',p.revision,'routes',r,'reader',p.reader,'ttl_ms',remaining);
exception when no_data_found then raise insufficient_privilege;
end $function$
;
REVOKE ALL ON FUNCTION private.finance_navigation_v2(uuid) FROM PUBLIC,anon,authenticated,service_role;

BEGIN;
DO $pilot$
DECLARE actor uuid:=gen_random_uuid(); central uuid:=gen_random_uuid(); reviewer uuid:=gen_random_uuid();
  org uuid:=gen_random_uuid(); app uuid:=gen_random_uuid(); site uuid:=gen_random_uuid(); other_site uuid:=gen_random_uuid(); membership uuid:=gen_random_uuid();
  subscription uuid:=gen_random_uuid(); plan_id uuid:=gen_random_uuid(); proof_id uuid:=gen_random_uuid(); company uuid:=gen_random_uuid();
  t timestamptz:=clock_timestamp(); stop_at timestamptz:=t+interval '30 min'; day0 date:=current_date-1; day1 date:=current_date+30; j jsonb; count_ok integer:=0;
BEGIN
  PERFORM set_config('lab.finance_actor',actor::text,true);
  INSERT INTO famille_core.applications VALUES(app,'naxa_finance','active');
  INSERT INTO famille_core.organizations VALUES(org,'active',NULL);
  INSERT INTO famille_core.organization_apps VALUES(app,org,'active');
  INSERT INTO famille_core.locations VALUES(site,org,'active',NULL);
  INSERT INTO famille_core.client_app_access VALUES(app,actor,'granted',NULL,central);
  INSERT INTO famille_core.memberships VALUES(membership,actor,app,org,'active');
  INSERT INTO famille_core.role_assignments VALUES(membership,app,org,site,'accountant','active',NULL,t-interval '1 min',stop_at);
  INSERT INTO famille_private.account_app_access VALUES(actor,org,'naxa_finance','accountant',site,'active',t-interval '1 min',stop_at);
  INSERT INTO famille_core.plans VALUES(plan_id,app,'active','monthly','PREMIUM',10000);
  INSERT INTO famille_core.subscriptions VALUES(subscription,app,org,plan_id,'active',t-interval '1 min',stop_at);
  INSERT INTO private.finance_access VALUES(site,actor,true,stop_at);
  INSERT INTO private.finance_terms VALUES(site,actor,'finance-org-20261225.1');
  INSERT INTO private.finance_status_reading VALUES(site,1,'ACTIVE',t-interval '1 min',stop_at,'PREMIUM',10000,5,43,0,0,10,0,0);
  INSERT INTO private.finance_status_rights VALUES(site,actor,'plan',t-interval '1 min',stop_at,NULL),(site,actor,'health',t-interval '1 min',stop_at,NULL);
  INSERT INTO private.finance_exercises VALUES(site,proof_id,day0,day1);
  INSERT INTO private.finance_entities VALUES(site,company,'LAB-ONLY','CM');
  INSERT INTO private.finance_entity_proofs VALUES(site,proof_id,company,'LAB-ONLY','CM','Fictional pilot','NORMAL','LAB','XAF',NULL,day0,day1,day0);
  INSERT INTO private.finance_frameworks VALUES('CM','NORMAL','LAB',day0,day1);
  INSERT INTO private.finance_navigation_policy VALUES(site,actor,day0,1,false,ARRAY[0,41,42],t-interval '1 min',stop_at,NULL);
  INSERT INTO private.finance_extract_mandates VALUES(site,actor,t-interval '1 min',stop_at,NULL);

  -- Entirely fictional database. No central decision or independent visa at first.
  BEGIN PERFORM private.finance_scope_v2(site,'plan'); RAISE EXCEPTION 'missing central/visa was admitted'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  INSERT INTO naxa_control_private.account_decisions VALUES(actor,app,central,'granted',t);
  BEGIN PERFORM private.finance_scope_v2(site,'plan'); RAISE EXCEPTION 'missing visa admitted'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  INSERT INTO private.finance_institution_bindings VALUES(site,actor,org,app,subscription,t,central,1,stop_at,NULL);
  BEGIN PERFORM private.finance_scope_v2(site,'plan'); RAISE EXCEPTION 'same decision and visa actor admitted'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  UPDATE private.finance_institution_bindings SET approved_by=reviewer WHERE true;
  j:=private.finance_scope_v2(site,'plan');
  IF j->>'actor'<>actor::text OR j->>'plan'<>'PREMIUM' OR (j->>'monthly_base_xaf')::integer<>10000 OR (j->>'pricing_revision')::integer<>2 OR (j->>'ttl_ms')::integer NOT BETWEEN 1 AND 60000 THEN RAISE EXCEPTION 'new plan response'; END IF; count_ok:=count_ok+1;
  j:=private.finance_scope_v2(site,'health');
  IF (j->>'candidate')::integer<>43 OR (j->>'free')::integer<>10 THEN RAISE EXCEPTION 'health failure'; END IF;count_ok:=count_ok+1;
  IF private.finance_institution_until_v2(site,actor,'dossier')<=clock_timestamp() THEN RAISE EXCEPTION 'synthetic dossier gate not admitted'; END IF;count_ok:=count_ok+1;
  j:=private.finance_navigation_v2(site);
  IF j->'routes'<>'[0, 41, 42]'::jsonb THEN RAISE EXCEPTION 'v2 route projection'; END IF;count_ok:=count_ok+1;
  BEGIN PERFORM private.finance_scope_v2(other_site,'plan'); RAISE EXCEPTION 'wrong site admitted'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  PERFORM set_config('lab.finance_actor',reviewer::text,true);
  BEGIN PERFORM private.finance_scope_v2(site,'plan'); RAISE EXCEPTION 'wrong actor admitted'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  PERFORM set_config('lab.finance_actor',actor::text,true);
  UPDATE famille_core.plans SET amount_fcfa=15000;
  UPDATE private.finance_status_reading SET base=15000;
  j:=public.finance_scope(site,'plan');
  IF (j->>'monthly_base_xaf')::integer<>15000 THEN RAISE EXCEPTION 'legacy price'; END IF;count_ok:=count_ok+1;
  BEGIN PERFORM private.finance_scope_v2(site,'plan'); RAISE EXCEPTION 'legacy price admitted by v2'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  UPDATE famille_core.plans SET amount_fcfa=10000;
  UPDATE private.finance_status_reading SET base=10000;
  BEGIN PERFORM public.finance_scope(site,'plan'); RAISE EXCEPTION 'v2 price admitted by v1'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  UPDATE private.finance_access SET can_write=false;
  j:=private.finance_scope_v2(site,'plan');
  IF j->>'plan'<>'PREMIUM' THEN RAISE EXCEPTION 'scope read without write denied'; END IF;count_ok:=count_ok+1;
  BEGIN PERFORM private.finance_institution_until_v2(site,actor,'dossier'); RAISE EXCEPTION 'reader dossier write gate admitted'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  BEGIN PERFORM private.finance_navigation_v2(site); RAISE EXCEPTION 'unexpected writer navigation'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  UPDATE private.finance_access SET can_write=true;
  UPDATE private.finance_institution_bindings SET revoked=clock_timestamp();
  BEGIN PERFORM private.finance_scope_v2(site,'plan'); RAISE EXCEPTION 'revoked binding admitted'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  UPDATE private.finance_institution_bindings SET revoked=NULL;
  INSERT INTO naxa_control_private.account_decisions VALUES(actor,app,central,'revoked',clock_timestamp());
  BEGIN PERFORM private.finance_scope_v2(site,'plan'); RAISE EXCEPTION 'revoked central decision admitted'; EXCEPTION WHEN insufficient_privilege THEN count_ok:=count_ok+1; END;
  IF count_ok<>17 THEN RAISE EXCEPTION 'incomplete pilot assertions: %',count_ok; END IF;
  RAISE NOTICE 'FINANCE_V2_PILOT_OK: % separate-authority and legacy assertions',count_ok;
END $pilot$;
ROLLBACK;
