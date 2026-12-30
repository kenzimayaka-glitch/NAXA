\set ON_ERROR_STOP on
CREATE SCHEMA private;
CREATE SCHEMA famille_core;
CREATE SCHEMA famille_private;
CREATE SCHEMA naxa_control_private;
CREATE ROLE anon NOLOGIN;
CREATE ROLE authenticated NOLOGIN;
CREATE ROLE service_role NOLOGIN;
CREATE SCHEMA auth;
CREATE TABLE auth.users(id uuid,deleted_at timestamptz,is_anonymous boolean,email_confirmed_at timestamptz,phone_confirmed_at timestamptz,banned_until timestamptz);
CREATE TABLE auth.sessions(id uuid,user_id uuid,not_after timestamptz);
CREATE FUNCTION auth.jwt() RETURNS jsonb LANGUAGE sql STABLE AS $$ SELECT coalesce(nullif(current_setting('lab.finance_claims',true),''),'{}')::jsonb $$;
CREATE FUNCTION auth.uid() RETURNS uuid LANGUAGE sql STABLE AS $$ SELECT nullif(auth.jwt()->>'sub','')::uuid $$;
CREATE OR REPLACE FUNCTION private.naxa_six_actor()
 RETURNS uuid
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO ''
AS $function$
 select u.id from auth.users u join auth.sessions t on t.user_id=u.id
 where u.id=auth.uid() and t.id=(auth.jwt()->>'session_id')::uuid
 and auth.jwt()->>'role'='authenticated' and not coalesce((auth.jwt()->>'is_anonymous')::boolean,false)
 and coalesce((auth.jwt()->>'exp')::bigint,0)>extract(epoch from statement_timestamp())
 and u.deleted_at is null and u.is_anonymous is not true
 and (u.email_confirmed_at is not null or u.phone_confirmed_at is not null)
 and (u.banned_until is null or u.banned_until<=statement_timestamp())
 and (t.not_after is null or t.not_after>statement_timestamp())
$function$
;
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

CREATE TABLE private.finance_packages(receipt uuid,payload text,original_sha text,revoked timestamptz,grant_until timestamptz);
CREATE TABLE private.finance_extract_receipts(receipt uuid,site uuid,actor uuid,since date,line_items boolean,digest text);
CREATE TABLE private.finance_joined_receipts(receipt uuid,site uuid,actor uuid,count_files int,digest text);
CREATE TABLE private.finance_source_grants(site uuid,actor uuid,file_id uuid,revoked timestamptz,starts timestamptz,ends timestamptz);
CREATE TABLE private.finance_source_files(site uuid,id uuid,valid_until timestamptz,digest text,evidence uuid);
CREATE TABLE private.finance_package_history(receipt uuid,actor uuid,site uuid,sheet_digest text,package_digest text,PRIMARY KEY(receipt,actor,site,sheet_digest,package_digest));
-- Deliberately isolated extraction double. Existing full-source extract is outside this test.
CREATE FUNCTION public.finance_extract(s uuid,first_date date,op text,target text,ref uuid) RETURNS jsonb LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $f$
BEGIN
 IF op IS DISTINCT FROM 'verify' OR target IS DISTINCT FROM 'account-vault' OR NOT EXISTS
 (SELECT 1 FROM private.finance_extract_receipts r WHERE r.receipt=ref AND r.site=s AND r.since=first_date AND r.actor=private.naxa_six_actor())
 THEN RAISE insufficient_privilege; END IF;
 RETURN jsonb_build_object('ref',ref);
END $f$;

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
CREATE FUNCTION private.finance_dossier_v2(s uuid, op text, ref uuid, ledger text, sheet text, stamp text)
 RETURNS jsonb
 LANGUAGE plpgsql
 SECURITY INVOKER
 SET search_path TO ''
 SET lock_timeout TO '4s'
AS $function$
declare a uuid:=private.naxa_six_actor(); data private.finance_packages%rowtype; bytes_digest text;
 info jsonb; item record; filecount integer; day0 date; proof jsonb; source_map jsonb:='{}'; actual text;
begin
 if a is null or s is null or ref is null or op is null or op not in ('read','verify')
    or sheet is null or sheet !~ '^[a-f0-9]{64}$' or stamp is null then raise insufficient_privilege;end if;
 perform private.finance_institution_until_v2(s,a,'dossier');
 select r.since,j.count_files,j.digest into day0,filecount,actual
 from private.finance_extract_receipts r join private.finance_joined_receipts j using(receipt,site,actor)
 where r.receipt=ref and r.site=s and r.actor=a and r.line_items and r.digest=ledger for share of r,j;
 if not found then raise insufficient_privilege;end if;
 proof:=public.finance_extract(s,day0,'verify','account-vault',ref);
 select * into data from private.finance_packages where receipt=ref and revoked is null and grant_until>clock_timestamp() for share;
 if not found then raise insufficient_privilege;end if;
 bytes_digest:=encode(sha256(convert_to(data.payload,'UTF8')),'hex');
 if stamp is distinct from (case when op='read' then '' else bytes_digest end) then raise insufficient_privilege;end if;
 info:=data.payload::jsonb;
 if info->>'digest' is distinct from data.original_sha or encode(sha256(decode(info->>'original','base64')),'hex') is distinct from data.original_sha
    or jsonb_typeof(info->'sources') is distinct from 'object' or jsonb_typeof(info->'mapping') is distinct from 'object'
    or not coalesce((info->'annexes') ?& array['R1','R2','R3'],false)
    or info-array['template','reference','original','digest','mapping','annexes','sources']<>'{}'::jsonb
    then raise insufficient_privilege;end if;
 for item in select key,value from jsonb_each_text(info->'sources') loop
    perform 1 from private.finance_source_grants g join private.finance_source_files f on f.id=g.file_id and f.site=g.site
    where g.site=s and g.actor=a and g.file_id=item.key::uuid and g.revoked is null and g.starts<=clock_timestamp()
    and least(g.ends,f.valid_until)>clock_timestamp() and f.digest=encode(sha256(decode(item.value,'base64')),'hex')
    for share of g,f;
    if not found then raise insufficient_privilege;end if;
    select source_map||jsonb_build_object(item.key,jsonb_build_array(f.digest,octet_length(decode(item.value,'base64')),f.evidence::text))
       into source_map from private.finance_source_files f where f.id=item.key::uuid and f.site=s;
 end loop;
 if (select count(*) from jsonb_object_keys(source_map))<>filecount or actual is distinct from
   encode(sha256(convert_to(jsonb_build_array('SOURCE-V1',s,a,day0,ref,ledger,source_map,
   (select coalesce(sum((value->>1)::int),0) from jsonb_each(source_map)))::text,'UTF8')),'hex') then raise insufficient_privilege;end if;
 if op='verify' then
    insert into private.finance_package_history(receipt,actor,site,sheet_digest,package_digest) values(ref,a,s,sheet,bytes_digest) on conflict do nothing;
    if not exists(select from private.finance_package_history where receipt=ref and actor=a and site=s and sheet_digest=sheet and package_digest=bytes_digest) then raise insufficient_privilege;end if;
 end if;
 perform public.finance_extract(s,day0,'verify','account-vault',ref);
 if data.grant_until<=clock_timestamp() or exists(select from private.finance_source_grants g join private.finance_source_files f on f.site=g.site and f.id=g.file_id
 where g.site=s and g.actor=a and source_map ? g.file_id::text and least(g.ends,f.valid_until)<=clock_timestamp()) then raise insufficient_privilege;end if;
 perform private.finance_institution_until_v2(s,a,'dossier');
 return jsonb_build_object('actor',a,'site',s,'ref',ref,'op',op,'sheet',sheet,'ledger',ledger,'stamp',bytes_digest,
    'payload',case when op='read' then data.payload end);
end $function$
;
REVOKE ALL ON FUNCTION private.finance_dossier_v2(uuid,text,uuid,text,text,text) FROM PUBLIC,anon,authenticated,service_role;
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

-- CANDIDATE ONLY. Do not apply to production until session/site/central authority is admitted.
-- Mirrors the private v2 contract. No catalogue activation, role, grant or data migration.
CREATE FUNCTION public.finance_scope_v2(s uuid,kind text) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' SET statement_timeout='4s' SET lock_timeout='4s' AS $f$
DECLARE a uuid:=private.naxa_six_actor(); r jsonb;
BEGIN
 IF a IS NULL OR a IS DISTINCT FROM auth.uid() OR s IS NULL OR kind IS NULL OR kind NOT IN ('plan','health') THEN RAISE insufficient_privilege; END IF;
 r:=private.finance_scope_v2(s,kind);
 IF r->>'actor' IS DISTINCT FROM a::text OR r->>'site' IS DISTINCT FROM s::text OR r->>'kind' IS DISTINCT FROM kind THEN RAISE insufficient_privilege; END IF;
 RETURN r;
END $f$;
REVOKE ALL ON FUNCTION public.finance_scope_v2(uuid,text) FROM PUBLIC,anon,authenticated,service_role;
GRANT EXECUTE ON FUNCTION public.finance_scope_v2(uuid,text) TO authenticated;

CREATE FUNCTION public.finance_navigation_v2(s uuid) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' SET statement_timeout='4s' SET lock_timeout='4s' AS $f$
DECLARE a uuid:=private.naxa_six_actor(); r jsonb;
BEGIN
 IF a IS NULL OR a IS DISTINCT FROM auth.uid() OR s IS NULL THEN RAISE insufficient_privilege; END IF;
 r:=private.finance_navigation_v2(s);
 IF r->>'actor' IS DISTINCT FROM a::text OR r->>'site' IS DISTINCT FROM s::text THEN RAISE insufficient_privilege; END IF;
 RETURN r;
END $f$;
REVOKE ALL ON FUNCTION public.finance_navigation_v2(uuid) FROM PUBLIC,anon,authenticated,service_role;
GRANT EXECUTE ON FUNCTION public.finance_navigation_v2(uuid) TO authenticated;

CREATE FUNCTION public.finance_dossier_v2(s uuid,op text,ref uuid,ledger text,sheet text,stamp text) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' SET statement_timeout='4s' SET lock_timeout='4s' AS $f$
DECLARE a uuid:=private.naxa_six_actor(); r jsonb;
BEGIN
 IF a IS NULL OR a IS DISTINCT FROM auth.uid() OR s IS NULL OR ref IS NULL OR op IS NULL OR op NOT IN ('read','verify') THEN RAISE insufficient_privilege; END IF;
 r:=private.finance_dossier_v2(s,op,ref,ledger,sheet,stamp);
 IF r->>'actor' IS DISTINCT FROM a::text OR r->>'site' IS DISTINCT FROM s::text OR r->>'ref' IS DISTINCT FROM ref::text OR r->>'op' IS DISTINCT FROM op OR r->>'ledger' IS DISTINCT FROM ledger OR r->>'sheet' IS DISTINCT FROM sheet THEN RAISE insufficient_privilege; END IF;
 RETURN r;
END $f$;
REVOKE ALL ON FUNCTION public.finance_dossier_v2(uuid,text,uuid,text,text,text) FROM PUBLIC,anon,authenticated,service_role;
GRANT EXECUTE ON FUNCTION public.finance_dossier_v2(uuid,text,uuid,text,text,text) TO authenticated;

BEGIN;
DO $setup$
DECLARE actor uuid:=gen_random_uuid(); central uuid:=gen_random_uuid(); reviewer uuid:=gen_random_uuid(); sess uuid:=gen_random_uuid();
 org uuid:=gen_random_uuid(); app uuid:=gen_random_uuid(); site uuid:=gen_random_uuid(); membership uuid:=gen_random_uuid();
 subscription uuid:=gen_random_uuid(); plan_id uuid:=gen_random_uuid(); proof_id uuid:=gen_random_uuid(); company uuid:=gen_random_uuid(); ref uuid:=gen_random_uuid();
 t timestamptz:=clock_timestamp(); end_at timestamptz:=t+interval '30 min'; day0 date:=current_date-1; day1 date:=current_date+30;
 ledger text:=repeat('b',64); sheet text:=repeat('a',64); original text:=encode(convert_to('synthetic document only','UTF8'),'base64');
 digest text:=encode(sha256(convert_to('synthetic document only','UTF8')),'hex'); package text; joined text; claims jsonb; sig text;
BEGIN
 INSERT INTO auth.users VALUES(actor,NULL,false,t,NULL,NULL);
 INSERT INTO auth.sessions VALUES(sess,actor,end_at);
 claims:=jsonb_build_object('sub',actor,'session_id',sess,'role','authenticated','is_anonymous',false,'exp',floor(extract(epoch from end_at))::bigint);
 PERFORM set_config('lab.finance_claims',claims::text,true),set_config('lab.good_claims',claims::text,true),
 set_config('lab.site',site::text,true),set_config('lab.wrong_site',gen_random_uuid()::text,true),set_config('lab.ref',ref::text,true);
 INSERT INTO famille_core.applications VALUES(app,'naxa_finance','active');
 INSERT INTO famille_core.organizations VALUES(org,'active',NULL);
 INSERT INTO famille_core.organization_apps VALUES(app,org,'active');
 INSERT INTO famille_core.locations VALUES(site,org,'active',NULL);
 INSERT INTO famille_core.client_app_access VALUES(app,actor,'granted',NULL,central);
 INSERT INTO naxa_control_private.account_decisions VALUES(actor,app,central,'granted',t);
 INSERT INTO famille_core.memberships VALUES(membership,actor,app,org,'active');
 INSERT INTO famille_core.role_assignments VALUES(membership,app,org,site,'accountant','active',NULL,t-interval '1 min',end_at);
 INSERT INTO famille_private.account_app_access VALUES(actor,org,'naxa_finance','accountant',site,'active',t-interval '1 min',end_at);
 INSERT INTO famille_core.plans VALUES(plan_id,app,'active','monthly','PREMIUM',10000);
 INSERT INTO famille_core.subscriptions VALUES(subscription,app,org,plan_id,'active',t-interval '1 min',end_at);
 INSERT INTO private.finance_access VALUES(site,actor,true,end_at);
 INSERT INTO private.finance_terms VALUES(site,actor,'finance-org-20261225.1');
 INSERT INTO private.finance_institution_bindings VALUES(site,actor,org,app,subscription,t,reviewer,1,end_at,NULL);
 INSERT INTO private.finance_status_reading VALUES(site,1,'ACTIVE',t-interval '1 min',end_at,'PREMIUM',10000,5,43,0,0,10,0,0);
 INSERT INTO private.finance_status_rights VALUES(site,actor,'plan',t-interval '1 min',end_at,NULL),(site,actor,'health',t-interval '1 min',end_at,NULL);
 INSERT INTO private.finance_exercises VALUES(site,proof_id,day0,day1);
 INSERT INTO private.finance_entities VALUES(site,company,'LAB-ONLY','CM');
 INSERT INTO private.finance_entity_proofs VALUES(site,proof_id,company,'LAB-ONLY','CM','Fictional wrapper pilot','NORMAL','LAB','XAF',NULL,day0,day1,day0);
 INSERT INTO private.finance_frameworks VALUES('CM','NORMAL','LAB',day0,day1);
 INSERT INTO private.finance_navigation_policy VALUES(site,actor,day0,1,false,ARRAY[0,41,42],t-interval '1 min',end_at,NULL);
 INSERT INTO private.finance_extract_mandates VALUES(site,actor,t-interval '1 min',end_at,NULL);
 INSERT INTO private.finance_extract_receipts VALUES(ref,site,actor,day0,true,ledger);
 package:=jsonb_build_object('template','LAB','reference','LAB-01','original',original,'digest',digest,'mapping','{}'::jsonb,'annexes',jsonb_build_object('R1','LAB','R2','LAB','R3','LAB'),'sources','{}'::jsonb)::text;
 joined:=encode(sha256(convert_to(jsonb_build_array('SOURCE-V1',site,actor,day0,ref,ledger,'{}'::jsonb,0)::text,'UTF8')),'hex');
 INSERT INTO private.finance_joined_receipts VALUES(ref,site,actor,0,joined);
 INSERT INTO private.finance_packages VALUES(ref,package,digest,NULL,end_at);
 FOREACH sig IN ARRAY ARRAY['finance_scope_v2(uuid,text)','finance_navigation_v2(uuid)','finance_dossier_v2(uuid,text,uuid,text,text,text)'] LOOP
  IF NOT has_function_privilege('authenticated','public.'||sig,'EXECUTE') OR has_function_privilege('anon','public.'||sig,'EXECUTE') OR has_function_privilege('service_role','public.'||sig,'EXECUTE') OR has_function_privilege('authenticated','private.'||sig,'EXECUTE') THEN RAISE EXCEPTION 'wrapper ACL'; END IF;
 END LOOP;
END $setup$;
SET LOCAL ROLE authenticated;
DO $read$
DECLARE s uuid:=current_setting('lab.site')::uuid; ref uuid:=current_setting('lab.ref')::uuid; j jsonb; good jsonb:=current_setting('lab.good_claims')::jsonb; bad jsonb; n int:=0;
BEGIN
 j:=public.finance_scope_v2(s,'plan');
 IF j->>'monthly_base_xaf'<>'10000' THEN RAISE EXCEPTION 'scope wrapper'; END IF; n:=n+1;
 j:=public.finance_navigation_v2(s);
 IF j->'routes'<>'[0, 41, 42]'::jsonb THEN RAISE EXCEPTION 'navigation wrapper'; END IF;n:=n+1;
 j:=public.finance_dossier_v2(s,'read',ref,repeat('b',64),repeat('a',64),'');
 IF j->>'payload' IS NULL OR j->>'stamp' IS NULL THEN RAISE EXCEPTION 'dossier read wrapper';END IF;
 PERFORM set_config('lab.stamp',j->>'stamp',true);n:=n+1;
 BEGIN PERFORM public.finance_scope_v2(s,'write');RAISE EXCEPTION 'bad purpose admitted';EXCEPTION WHEN insufficient_privilege THEN n:=n+1;END;
 BEGIN PERFORM public.finance_dossier_v2(s,'write',ref,repeat('b',64),repeat('a',64),'');RAISE EXCEPTION 'bad op admitted';EXCEPTION WHEN insufficient_privilege THEN n:=n+1;END;
 FOREACH bad IN ARRAY ARRAY['{}'::jsonb,good||jsonb_build_object('session_id',gen_random_uuid()),good||jsonb_build_object('is_anonymous',true),good||jsonb_build_object('exp',0),good||jsonb_build_object('role','service_role')] LOOP
  PERFORM set_config('lab.finance_claims',bad::text,true);
  BEGIN PERFORM public.finance_scope_v2(s,'plan');RAISE EXCEPTION 'invalid session admitted';EXCEPTION WHEN insufficient_privilege THEN n:=n+1;END;
 END LOOP;
 PERFORM set_config('lab.finance_claims',good::text,true);
 IF n<>10 THEN RAISE EXCEPTION 'wrapper assertion count';END IF;
 RAISE NOTICE 'FINANCE_V2_WRAPPER_AUTH_OK: % checks',n;
END $read$;
RESET ROLE;
DO $counts$
BEGIN
 IF (SELECT count(*) FROM private.finance_package_history)<>0 OR (SELECT count(*) FROM private.finance_extract_receipts)<>1
 OR (SELECT count(*) FROM private.finance_institution_bindings)<>1 OR (SELECT count(*) FROM famille_core.subscriptions)<>1
 THEN RAISE EXCEPTION 'read mutated fixture';END IF;
 RAISE NOTICE 'FINANCE_V2_WRAPPER_READ_NO_MUTATION_OK';
 UPDATE private.finance_access SET can_write=false;
END $counts$;
SET LOCAL ROLE authenticated;
DO $reader$
DECLARE s uuid:=current_setting('lab.site')::uuid; ref uuid:=current_setting('lab.ref')::uuid; j jsonb;
BEGIN
 j:=public.finance_scope_v2(s,'plan');
 IF j->>'monthly_base_xaf'<>'10000' THEN RAISE EXCEPTION 'reader scope';END IF;
 BEGIN PERFORM public.finance_navigation_v2(s);RAISE EXCEPTION 'reader writer navigation';EXCEPTION WHEN insufficient_privilege THEN NULL;END;
 BEGIN PERFORM public.finance_dossier_v2(s,'read',ref,repeat('b',64),repeat('a',64),'');RAISE EXCEPTION 'reader dossier without writing mandate';EXCEPTION WHEN insufficient_privilege THEN NULL;END;
 BEGIN PERFORM public.finance_dossier_v2(s,'verify',ref,repeat('b',64),repeat('a',64),current_setting('lab.stamp'));RAISE EXCEPTION 'reader mutation admitted';EXCEPTION WHEN insufficient_privilege THEN NULL;END;
 RAISE NOTICE 'FINANCE_V2_READER_NO_WRITE_OK: 4 checks';
END $reader$;
RESET ROLE;
DO $reader_count$
BEGIN
 IF (SELECT count(*) FROM private.finance_package_history)<>0 OR EXISTS(SELECT 1 FROM private.finance_access WHERE can_write) THEN RAISE EXCEPTION 'reader mutation';END IF;
 UPDATE private.finance_access SET can_write=true;
END $reader_count$;
SET LOCAL ROLE authenticated;
DO $writer$
DECLARE s uuid:=current_setting('lab.site')::uuid; ref uuid:=current_setting('lab.ref')::uuid; j jsonb;
BEGIN
 j:=public.finance_dossier_v2(s,'verify',ref,repeat('b',64),repeat('a',64),current_setting('lab.stamp'));
 IF jsonb_typeof(j->'payload')<>'null' THEN RAISE EXCEPTION 'verify returned content';END IF;
 PERFORM public.finance_dossier_v2(s,'verify',ref,repeat('b',64),repeat('a',64),current_setting('lab.stamp'));
END $writer$;
RESET ROLE;
DO $writer_count$
BEGIN
 IF (SELECT count(*) FROM private.finance_package_history)<>1 THEN RAISE EXCEPTION 'verify did not produce one history';END IF;
 RAISE NOTICE 'FINANCE_V2_WRITER_VERIFY_IDEMPOTENT_OK';
 UPDATE auth.sessions SET not_after=clock_timestamp()-interval '1 minute';
END $writer_count$;
SET LOCAL ROLE authenticated;
DO $revoked$
DECLARE s uuid:=current_setting('lab.site')::uuid;
BEGIN
 BEGIN PERFORM public.finance_scope_v2(s,'plan');RAISE EXCEPTION 'expired session admitted';EXCEPTION WHEN insufficient_privilege THEN NULL;END;
 RAISE NOTICE 'FINANCE_V2_EXPIRED_REAL_SESSION_GUARD_OK';
END $revoked$;
RESET ROLE;
ROLLBACK;
