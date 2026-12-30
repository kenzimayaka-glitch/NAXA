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

ALTER TABLE private.finance_source_files ADD COLUMN family text,ADD COLUMN external_ref text,ADD COLUMN provider text,ADD COLUMN as_of date,ADD COLUMN checked_at timestamptz,ADD COLUMN checked_by uuid,ADD COLUMN amount bigint,ADD COLUMN currency text,ADD COLUMN details jsonb;
ALTER TABLE private.finance_source_grants ADD COLUMN may_confirm boolean;
CREATE TABLE private.finance_source_reviews(receipt uuid,site uuid,file_id uuid,reviewer uuid,reviewed_at timestamptz,memo text,result jsonb,proof uuid);
CREATE TABLE private.finance_postings(id uuid,site uuid,number bigint,reversal_of uuid,entry_date date,lines jsonb);
CREATE TABLE private.finance_source_claims(site uuid,file_id uuid,token text);
CREATE OR REPLACE FUNCTION private.finance_source_number(value text)
 RETURNS bigint
 LANGUAGE plpgsql
 IMMUTABLE
 SET search_path TO ''
AS $function$
begin
 if value is null or value !~ '^(0|[1-9][0-9]{0,14})$' then raise exception 'source_number'; end if;
 return value::bigint;
end $function$
;
CREATE FUNCTION private.finance_reader_context_v2(s uuid) RETURNS jsonb
LANGUAGE plpgsql SECURITY INVOKER SET search_path='' SET statement_timeout='4s' SET lock_timeout='4s' AS $f$
DECLARE a uuid:=private.naxa_six_actor(); p private.finance_navigation_policy%rowtype;
 d date:=(statement_timestamp() at time zone 'Africa/Douala')::date; y date; last_day date;
 cutoff timestamptz; deadline timestamptz; remaining int; routes int[];
BEGIN
 IF a IS NULL OR s IS NULL THEN RAISE insufficient_privilege; END IF;
 PERFORM 1 FROM private.finance_access x JOIN private.finance_terms t USING(actor,site)
 WHERE x.actor=a AND x.site=s AND NOT x.can_write AND x.valid_until>clock_timestamp()
 AND t.edition='finance-org-20261225.1' FOR SHARE OF x,t;
 IF NOT FOUND THEN RAISE insufficient_privilege; END IF;
 cutoff:=private.finance_institution_until_v2(s,a,'plan');
 SELECT e.since,e.last_day INTO y,last_day
 FROM private.finance_exercises e JOIN private.finance_entities org ON org.site=e.site
 JOIN private.finance_entity_proofs q ON q.site=e.site AND q.evidence=e.evidence AND org.company=q.company AND org.niu=q.niu AND org.country=q.country
 WHERE e.site=s AND d BETWEEN e.since AND e.last_day AND q.cancelled IS NULL
 AND q.valid_from<=e.since AND q.valid_until>=e.last_day AND q.checked_on<=d
 AND EXISTS(SELECT 1 FROM private.finance_frameworks f WHERE f.country=q.country AND f.regime=q.regime AND f.framework=q.framework
 AND f.valid_from<=e.since AND f.valid_until>=e.last_day) ORDER BY e.since DESC LIMIT 1 FOR SHARE OF e,org,q;
 IF NOT FOUND OR y IS NULL THEN RAISE insufficient_privilege; END IF;
 SELECT * INTO STRICT p FROM private.finance_navigation_policy x WHERE x.site=s AND x.actor=a AND x.period=y AND x.starts<=clock_timestamp()
 ORDER BY x.revision DESC LIMIT 1 FOR SHARE;
 IF p.revoked IS NOT NULL OR p.ends<=clock_timestamp() OR p.reader IS DISTINCT FROM true OR NOT(2=ANY(p.routes)) THEN RAISE insufficient_privilege; END IF;
 routes:=ARRAY[0,2];
 cutoff:=least(cutoff,p.ends,((last_day+1)::timestamp at time zone 'Africa/Douala'));
 IF 42=ANY(p.routes) THEN
  SELECT max(m.ends_at) INTO deadline FROM private.finance_status_rights m WHERE m.site=s AND m.actor=a AND m.purpose='plan' AND m.revoked IS NULL AND m.start_at<=clock_timestamp() AND m.ends_at>clock_timestamp();
  IF deadline IS NOT NULL THEN routes:=array_append(routes,42); cutoff:=least(cutoff,deadline); END IF;
 END IF;
 remaining:=least(60000,floor(extract(epoch FROM cutoff-clock_timestamp())*1000))::integer;
 IF remaining IS NULL OR remaining<=0 THEN RAISE insufficient_privilege; END IF;
 RETURN jsonb_build_object('actor',a,'site',s,'period',y,'period_until',last_day,'revision',p.revision,'routes',routes,'reader',true,'ttl_ms',remaining);
EXCEPTION WHEN no_data_found THEN RAISE insufficient_privilege;
END $f$;
REVOKE ALL ON FUNCTION private.finance_reader_context_v2(uuid) FROM PUBLIC,anon,authenticated,service_role;

CREATE FUNCTION private.finance_sources_read_v2(s uuid, op text, ref uuid DEFAULT NULL::uuid)
 RETURNS jsonb
 LANGUAGE plpgsql
 SECURITY INVOKER
 SET search_path TO ''
 SET lock_timeout TO '4s'
AS $function$
declare
 a uuid:=private.naxa_six_actor(); base jsonb; f private.finance_source_files%rowtype; g private.finance_source_grants%rowtype;
 receipt_row private.finance_source_reviews%rowtype; p private.finance_postings%rowtype;
 detail jsonb; item jsonb; labels jsonb:='[]'::jsonb; summary jsonb; tokens text[]:='{}';
 typ text; k text; d date; last_day_seen date; due_date date; quantity bigint:=0; units bigint;
 starting numeric; remaining numeric; scheduled numeric:=0; settled numeric:=0; withheld numeric:=0; credit numeric:=0;
 fees numeric:=0; movement numeric; source_amount bigint; local_amount bigint; delta numeric:=0;
 rate_n bigint; rate_d bigint; last_revision bigint:=0; last_statement text; statement_value bigint;
 statement_date date; matched boolean:=false; has_rule boolean:=false; split numeric; paid numeric:=0;
 source_key text; gl text; entry_id uuid; claim text; slot text; refs text[]:='{}'; n integer:=0;
begin
 if a is null or s is null or op is null or op not in ('list','read') or (op='read')<>(ref is not null) then raise insufficient_privilege; end if;
 perform private.finance_reader_context_v2(s);
 base:=jsonb_build_object('actor',a,'site',s);
 if op='list' then
  base:=base||jsonb_build_object('files',coalesce((select jsonb_agg(q.row_value order by q.key)
    from (select x.external_ref as key,jsonb_build_object('id',x.id,'family',x.family,'reference',x.external_ref,
      'provider',x.provider,'day',x.as_of,'reviewed',r.receipt is not null) as row_value
      from private.finance_source_files x join private.finance_source_grants m on m.site=x.site and m.file_id=x.id
      left join private.finance_source_reviews r on r.site=x.site and r.file_id=x.id
      where x.site=s and m.actor=a and m.revoked is null and m.starts<=clock_timestamp() and m.ends>clock_timestamp()
      and x.checked_at<=clock_timestamp() and x.valid_until>clock_timestamp()
      order by x.external_ref,x.id limit 100) q),'[]'::jsonb));
  perform private.finance_reader_context_v2(s);
  return base;
 end if;
 select z.* into g from private.finance_source_grants z where z.site=s and z.file_id=ref and z.actor=a
   and z.revoked is null and z.starts<=clock_timestamp() and z.ends>clock_timestamp() for share;
 if not found then raise insufficient_privilege; end if;
 select x.* into f from private.finance_source_files x where x.site=s and x.id=ref for share;
 if not found or f.checked_at>clock_timestamp() or f.valid_until<=clock_timestamp()
    or f.as_of>current_date or f.as_of>(f.checked_at at time zone 'UTC')::date then raise insufficient_privilege; end if;
 detail:=f.details;
 if jsonb_typeof(detail->'lines') is distinct from 'array' or jsonb_array_length(detail->'lines') not between 1 and 240
    then raise exception 'source_lines';end if;
 starting:=f.amount;remaining:=starting;
 if f.family='account' then
    if coalesce(detail->>'channel','') not in ('BANK','MOBILE','CASH') or coalesce(detail->>'account','') !~ '^[A-Z0-9][A-Z0-9._-]{1,47}$'
       or coalesce(detail->>'gl','') !~ '^[1-9][0-9]{1,11}$' then raise exception 'source_account'; end if;
    gl:=detail->>'gl';
 elsif f.family='stock' then
    quantity:=private.finance_source_number(detail->>'quantity');
    if quantity=0 or f.currency<>'XAF' or starting<=0 then raise exception 'source_stock';end if;
 elsif starting<=0 then raise exception 'source_principal';
 end if;
 for item in select value from jsonb_array_elements(detail->'lines') loop
    n:=n+1;typ:=item->>'kind';k:=item->>'ref';entry_id:=null;movement:=0;slot:=null;
    if typ is null or coalesce(k,'') !~ '^[A-Z0-9][A-Z0-9_./-]{0,63}$' or k=any(refs)
      or coalesce(item->>'proof','') !~ '^[a-f0-9]{64}$' or coalesce(item->>'day','') !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'
      then raise exception 'source_line'; end if;
    refs:=array_append(refs,k);d:=(item->>'day')::date;
    if d>f.as_of and typ<>'due' then raise exception 'future_source';end if;
    source_amount:=private.finance_source_number(item->>'amount');
    if source_amount=0 and typ not in ('opinion','position') then raise exception 'source_zero';end if;
    source_key:=f.provider||':'||f.family||':'||k;
    tokens:=array_append(tokens,'record:'||source_key);
    if f.family in ('supplier','loan') then
       if typ='due' then
          if due_date is not null and d<=due_date then raise exception 'source_schedule';end if;
          due_date:=d;scheduled:=scheduled+source_amount;
       elsif typ='withhold' and f.family='supplier' then
          if coalesce(item->>'certificate','') !~ '^[A-Z0-9][A-Z0-9._/-]{1,63}$' then raise exception 'source_withholding';end if;
          tokens:=array_append(tokens,'certificate:'||(item->>'certificate'));
          withheld:=withheld+source_amount;remaining:=remaining-source_amount;
       elsif typ='credit' and f.family='supplier' then
          if coalesce(item->>'return','') !~ '^[A-Z0-9][A-Z0-9._/-]{1,63}$' then raise exception 'source_return';end if;
          tokens:=array_append(tokens,'return:'||(item->>'return'));
          credit:=credit+source_amount;remaining:=remaining-source_amount;
       elsif typ='paid' then
          if f.family='loan' then
             fees:=fees+private.finance_source_number(item->>'fee');
             if private.finance_source_number(item->>'gross')<>source_amount+private.finance_source_number(item->>'fee')
                 then raise exception 'source_split';end if;
          end if;
          tokens:=array_append(tokens,'payment:'||(item->>'proof'));
          settled:=settled+source_amount;remaining:=remaining-source_amount;
       else raise exception 'source_operation'; end if;
       if remaining<0 then raise exception 'source_excess';end if;
    elsif f.family='stock' then
       if last_day_seen is not null and d<last_day_seen then raise exception 'source_order';end if;
       if quantity<=0 then raise exception 'source_exhausted';end if;
       if typ='issue' then
          units:=private.finance_source_number(item->>'units');
          if units not between 1 and quantity or source_amount<>floor(remaining*units/quantity)
              then raise exception 'source_valuation';end if;
          quantity:=quantity-units;remaining:=remaining-source_amount;movement:=-source_amount;
       elsif typ='adjust' then
          if length(btrim(coalesce(item->>'reason','')))<5 or private.finance_source_number(item->>'prior')<>remaining
             or source_amount=remaining then raise exception 'source_adjustment';end if;
          movement:=source_amount-remaining;remaining:=source_amount;
       else raise exception 'source_operation';end if;
       entry_id:=(item->>'posting')::uuid;slot:='stock';
       gl:=detail->>'gl';
       if coalesce(gl,'') !~ '^[1-9][0-9]{1,11}$' then raise exception 'source_account';end if;
    elsif f.family='lease' then
       if typ='opinion' and n=1 and source_amount=0 then
          if coalesce(item->>'class','') not in ('OPERATING','FINANCE') or coalesce(item->>'expert','') !~ '^[A-Z0-9_.-]{2,48}$'
           or coalesce(item->>'rule','') !~ '^[A-Z0-9_.-]{2,48}$' or coalesce(item->>'rounding','') not in ('UP','DOWN')
           then raise exception 'source_opinion';end if;
          rate_n:=private.finance_source_number(item->>'numerator');rate_d:=private.finance_source_number(item->>'denominator');
          if rate_d=0 or rate_n>rate_d then raise exception 'source_rule';end if;
          has_rule:=true;due_date:=d;
       elsif typ='due' and has_rule then
          if d<=due_date or (item->>'rule') is distinct from (detail->'lines'->0->>'rule') then raise exception 'source_schedule';end if;
          due_date:=d;
          split:=source_amount::numeric*rate_n/rate_d;
          split:=case when detail->'lines'->0->>'rounding'='UP' then ceil(split) else floor(split) end;
          if private.finance_source_number(item->>'principal')<>split or private.finance_source_number(item->>'cost')<>source_amount-split
             then raise exception 'source_split';end if;
          scheduled:=scheduled+source_amount;remaining:=remaining-split;fees:=fees+source_amount-split;
          if remaining<0 then raise exception 'source_excess';end if;
       else raise exception 'source_operation';end if;
    elsif f.family='account' then
       if typ='position' and n=1 then
          if d<>f.as_of or source_amount<>starting or private.finance_source_number(item->>'blocked')>starting
             then raise exception 'source_position';end if;
          remaining:=starting-private.finance_source_number(item->>'blocked');
       elsif typ in ('statement','correction') and n>1 then
          if matched or (typ='statement' and last_revision<>0) or (typ='correction' and
             (last_revision=0 or (item->>'prior') is distinct from last_statement or d<statement_date)) or
             private.finance_source_number(item->>'revision')<>last_revision+1 then raise exception 'source_revision';end if;
          rate_n:=private.finance_source_number(item->>'rateN');rate_d:=private.finance_source_number(item->>'rateD');
          if rate_n=0 or rate_d=0 or (f.currency='XAF' and rate_n<>rate_d) then raise exception 'source_fx';end if;
          statement_value:=round(source_amount::numeric*rate_n/rate_d);
          if statement_value<=0 then raise exception 'source_fx';end if;
          last_statement:=k;last_revision:=last_revision+1;statement_date:=d;
          tokens:=array_append(tokens,'statement:'||f.provider||':'||(detail->>'account')||':'||(item->>'proof'));
       elsif typ='match' and last_revision>0 and not matched then
          if d<statement_date or (item->>'statement') is distinct from last_statement then raise exception 'source_revision';end if;
          entry_id:=(item->>'posting')::uuid;slot:='bank';matched:=true;
          delta:=statement_value-source_amount;
          if delta<>0 and (f.currency='XAF' or length(trim(coalesce(item->>'fxReason','')))<5)
              then raise exception 'source_fx';end if;
       else raise exception 'source_operation'; end if;
    else raise exception 'source_family';end if;

    if slot is not null then
       if entry_id is null then raise exception 'missing_posting'; end if;
       select z.* into p from private.finance_postings z where z.id=entry_id and z.site=s and z.number is not null
           and z.reversal_of is null and z.entry_date=d for share;
       if not found or exists(select 1 from private.finance_postings z where z.reversal_of=entry_id and z.number is not null)
           then raise exception 'source_posting';end if;
       local_amount:=(p.lines->>3)::bigint;
       if (p.lines->>0) is distinct from (item->>'piece') or
           (slot='bank' and (local_amount<>source_amount or gl not in (p.lines->>1,p.lines->>2))) or
           (slot='stock' and (local_amount<>abs(movement) or gl is distinct from (case when movement>0 then p.lines->>1 else p.lines->>2 end)))
           then raise exception 'source_posting';end if;
       tokens:=array_append(tokens,slot||':'||entry_id::text);
    end if;
    last_day_seen:=d;
    labels:=labels||jsonb_build_array(jsonb_strip_nulls(jsonb_build_object(
       'kind',typ,'ref',k,'day',d,'amount',source_amount::text,'proof',item->>'proof',
       'piece',item->>'piece','posting',entry_id,'certificate',item->>'certificate','return',item->>'return',
       'rule',item->>'rule','expert',item->>'expert','class',item->>'class','principal',item->>'principal',
       'cost',item->>'cost','rateN',item->>'rateN','rateD',item->>'rateD','fxReason',item->>'fxReason',
       'fee',item->>'fee','gross',item->>'gross','units',item->>'units','reason',item->>'reason',
       'prior',item->>'prior','statement',item->>'statement','revision',item->>'revision',
       'blocked',item->>'blocked','rounding',item->>'rounding','numerator',item->>'numerator','denominator',item->>'denominator')));
 end loop;
 if f.family in ('supplier','loan') and (scheduled<=0 or scheduled<>starting-withheld) then raise exception 'source_schedule';end if;
 if f.family='lease' and (not has_rule or n<2 or remaining<>0) then raise exception 'source_lease';end if;
 if cardinality(tokens)<>(select count(distinct t) from unnest(tokens) t) then raise exception 'source_duplicate';end if;
 if exists(select 1 from private.finance_source_claims c where c.site=s and c.file_id<>ref and c.token=any(tokens))
     then raise exception 'source_used';end if;
 if f.family in ('supplier','loan') then
    paid:=settled+credit;
    n:=0;
    for item in select value from jsonb_array_elements(labels) loop
       if item->>'kind'='due' then
          source_amount:=(item->>'amount')::bigint;
          labels:=jsonb_set(labels,array[n::text],item||jsonb_build_object('residual',greatest(source_amount-paid,0)::text));
          paid:=greatest(0,paid-source_amount);
       end if;
       n:=n+1;
    end loop;
 end if;
 summary:=jsonb_build_object('start',starting::text,'remaining',remaining::text,'scheduled',scheduled::text,
    'settled',settled::text,'withheld',withheld::text,'credit',credit::text,'fees',fees::text,
    'quantity',quantity::text,'revision',last_revision,'matched',matched,'fxDifference',delta::text,
    'statementXaf',statement_value::text,'lines',labels,'channel',detail->>'channel',
    'account',detail->>'account','gl',detail->>'gl');
 select r.* into receipt_row from private.finance_source_reviews r where r.site=s and r.file_id=ref;
 if g.ends<=clock_timestamp() or f.valid_until<=clock_timestamp() then raise insufficient_privilege; end if;
 perform private.finance_reader_context_v2(s);
 return base||jsonb_build_object('id',f.id,'family',f.family,'reference',f.external_ref,'provider',f.provider,
    'day',f.as_of,'currency',f.currency,'seen',f.evidence,'digest',f.digest,'checkedAt',f.checked_at,
    'canConfirm',false,
    'receipt',receipt_row.receipt,'reviewer',receipt_row.reviewer,'reviewedAt',receipt_row.reviewed_at,
    'memo',receipt_row.memo,'summary',summary);
end $function$
;
REVOKE ALL ON FUNCTION private.finance_sources_read_v2(uuid,text,uuid) FROM PUBLIC,anon,authenticated,service_role;

-- Finance v2 public authenticated launch; protect existing rights, zero activation.
-- Mirrors the private v2 contract. No catalogue activation, role, grant or data migration.
CREATE FUNCTION public.finance_scope_v2(s uuid,kind text) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' SET statement_timeout='4s' SET lock_timeout='4s' AS $f$
DECLARE a uuid:=private.naxa_six_actor(); r jsonb; reader_grant jsonb;
BEGIN
 IF a IS NULL OR a IS DISTINCT FROM auth.uid() OR s IS NULL OR kind IS NULL OR kind NOT IN ('plan','health') THEN RAISE insufficient_privilege; END IF;
 IF NOT EXISTS(SELECT 1 FROM private.finance_access x WHERE x.actor=a AND x.site=s AND x.can_write AND x.valid_until>clock_timestamp()) THEN
  reader_grant:=private.finance_reader_context_v2(s);
  IF kind<>'plan' OR NOT (reader_grant->'routes' @> '[42]'::jsonb) THEN RAISE insufficient_privilege; END IF;
 END IF;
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
 IF EXISTS(SELECT 1 FROM private.finance_access x WHERE x.actor=a AND x.site=s AND x.can_write AND x.valid_until>clock_timestamp()) THEN
  r:=private.finance_navigation_v2(s);
 ELSE
  r:=private.finance_reader_context_v2(s)-'period_until';
 END IF;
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

CREATE FUNCTION public.finance_reader_context_v2(s uuid) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' SET statement_timeout='4s' SET lock_timeout='4s' AS $f$
DECLARE a uuid:=private.naxa_six_actor(); r jsonb;
BEGIN
 IF a IS NULL OR a IS DISTINCT FROM auth.uid() OR s IS NULL THEN RAISE insufficient_privilege; END IF;
 r:=private.finance_reader_context_v2(s);
 IF r->>'actor' IS DISTINCT FROM a::text OR r->>'site' IS DISTINCT FROM s::text OR r->'reader' IS DISTINCT FROM 'true'::jsonb THEN RAISE insufficient_privilege; END IF;
 RETURN r;
END $f$;
REVOKE ALL ON FUNCTION public.finance_reader_context_v2(uuid) FROM PUBLIC,anon,authenticated,service_role;
GRANT EXECUTE ON FUNCTION public.finance_reader_context_v2(uuid) TO authenticated;

CREATE FUNCTION public.finance_reader_sites_v2() RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' SET statement_timeout='4s' SET lock_timeout='4s' AS $f$
DECLARE a uuid:=private.naxa_six_actor(); candidate uuid; result jsonb:='[]'::jsonb;
BEGIN
 IF a IS NULL OR a IS DISTINCT FROM auth.uid() THEN RAISE insufficient_privilege; END IF;
 FOR candidate IN SELECT x.site FROM private.finance_access x WHERE x.actor=a AND NOT x.can_write AND x.valid_until>clock_timestamp() ORDER BY x.site LIMIT 100 LOOP
  BEGIN PERFORM private.finance_reader_context_v2(candidate); result:=result||jsonb_build_array(candidate);
  EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 END LOOP;
 RETURN result;
END $f$;
REVOKE ALL ON FUNCTION public.finance_reader_sites_v2() FROM PUBLIC,anon,authenticated,service_role;
GRANT EXECUTE ON FUNCTION public.finance_reader_sites_v2() TO authenticated;

CREATE FUNCTION public.finance_sources_read_v2(s uuid,op text,ref uuid DEFAULT NULL::uuid) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' SET statement_timeout='4s' SET lock_timeout='4s' AS $f$
DECLARE a uuid:=private.naxa_six_actor(); r jsonb;
BEGIN
 IF a IS NULL OR a IS DISTINCT FROM auth.uid() OR s IS NULL OR op IS NULL OR op NOT IN ('list','read') OR (op='read')<>(ref IS NOT NULL) THEN RAISE insufficient_privilege; END IF;
 r:=private.finance_sources_read_v2(s,op,ref);
 IF r->>'actor' IS DISTINCT FROM a::text OR r->>'site' IS DISTINCT FROM s::text THEN RAISE insufficient_privilege; END IF;
 IF op='read' AND (r->>'id' IS DISTINCT FROM ref::text OR r->'canConfirm' IS DISTINCT FROM 'false'::jsonb) THEN RAISE insufficient_privilege; END IF;
 RETURN r;
END $f$;
REVOKE ALL ON FUNCTION public.finance_sources_read_v2(uuid,text,uuid) FROM PUBLIC,anon,authenticated,service_role;
GRANT EXECUTE ON FUNCTION public.finance_sources_read_v2(uuid,text,uuid) TO authenticated;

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
 INSERT INTO private.finance_access VALUES(site,actor,false,end_at);
 INSERT INTO private.finance_terms VALUES(site,actor,'finance-org-20261225.1');
 INSERT INTO private.finance_institution_bindings VALUES(site,actor,org,app,subscription,t,reviewer,1,end_at,NULL);
 INSERT INTO private.finance_status_reading VALUES(site,1,'ACTIVE',t-interval '1 min',end_at,'PREMIUM',10000,5,43,0,0,10,0,0);
 INSERT INTO private.finance_status_rights VALUES(site,actor,'plan',t-interval '1 min',end_at,NULL),(site,actor,'health',t-interval '1 min',end_at,NULL);
 INSERT INTO private.finance_exercises VALUES(site,proof_id,day0,day1);
 INSERT INTO private.finance_entities VALUES(site,company,'LAB-ONLY','CM');
 INSERT INTO private.finance_entity_proofs VALUES(site,proof_id,company,'LAB-ONLY','CM','Fictional wrapper pilot','NORMAL','LAB','XAF',NULL,day0,day1,day0);
 INSERT INTO private.finance_frameworks VALUES('CM','NORMAL','LAB',day0,day1);
 INSERT INTO private.finance_navigation_policy VALUES(site,actor,day0,1,true,ARRAY[0,2,42],t-interval '1 min',end_at,NULL);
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
DO $source_fixture$
DECLARE s uuid:=current_setting('lab.site')::uuid;a uuid:=(current_setting('lab.good_claims')::jsonb->>'sub')::uuid;
 f uuid:=gen_random_uuid(); invisible uuid:=gen_random_uuid(); t timestamptz:=clock_timestamp(); day0 date:=current_date-1;
 detail jsonb:=jsonb_build_object('lines',jsonb_build_array(jsonb_build_object('kind','due','ref','DUE-1','day',current_date,'amount','1000','proof',repeat('a',64))));
 sig text;
BEGIN
 INSERT INTO private.finance_source_files(site,id,valid_until,digest,evidence,family,external_ref,provider,as_of,checked_at,checked_by,amount,currency,details)
 VALUES (s,f,t+interval '20 min',repeat('b',64),gen_random_uuid(),'supplier','LAB-1','LAB',day0,t,gen_random_uuid(),1000,'XAF',detail),
        (s,invisible,t+interval '20 min',repeat('c',64),gen_random_uuid(),'supplier','LAB-2','LAB',day0,t,gen_random_uuid(),1000,'XAF',detail);
 INSERT INTO private.finance_source_grants(site,actor,file_id,revoked,starts,ends,may_confirm) VALUES(s,a,f,NULL,t-interval '1 min',t+interval '20 min',true);
 PERFORM set_config('lab.reader_file',f::text,true),set_config('lab.invisible_file',invisible::text,true);
 FOREACH sig IN ARRAY ARRAY['finance_reader_context_v2(uuid)','finance_reader_sites_v2()','finance_sources_read_v2(uuid,text,uuid)','finance_scope_v2(uuid,text)','finance_navigation_v2(uuid)','finance_dossier_v2(uuid,text,uuid,text,text,text)'] LOOP
  IF NOT has_function_privilege('authenticated','public.'||sig,'EXECUTE') OR has_function_privilege('anon','public.'||sig,'EXECUTE') OR has_function_privilege('service_role','public.'||sig,'EXECUTE') THEN RAISE EXCEPTION 'reader launch ACL'; END IF;
 END LOOP;
 IF has_function_privilege('authenticated','private.finance_reader_context_v2(uuid)','EXECUTE') OR has_function_privilege('authenticated','private.finance_sources_read_v2(uuid,text,uuid)','EXECUTE') THEN RAISE EXCEPTION 'private reader access';END IF;
END $source_fixture$;
SET LOCAL ROLE authenticated;
DO $reader$
DECLARE s uuid:=current_setting('lab.site')::uuid;f uuid:=current_setting('lab.reader_file')::uuid; j jsonb;n integer:=0;
BEGIN
 j:=public.finance_reader_sites_v2();IF j<>jsonb_build_array(s) THEN RAISE EXCEPTION 'explicit reader site list';END IF;n:=n+1;
 j:=public.finance_reader_context_v2(s);IF j->'reader'<>'true'::jsonb OR j->'routes'<>'[0, 2, 42]'::jsonb OR (j->>'ttl_ms')::int NOT BETWEEN 1 AND 60000 THEN RAISE EXCEPTION 'reader context';END IF;n:=n+1;
 j:=public.finance_navigation_v2(s);IF j->'reader'<>'true'::jsonb OR j->'routes'<>'[0, 2, 42]'::jsonb OR j?'period_until' THEN RAISE EXCEPTION 'navigation reader';END IF;n:=n+1;
 j:=public.finance_scope_v2(s,'plan');IF j->>'monthly_base_xaf'<>'10000' THEN RAISE EXCEPTION 'reader plan';END IF;n:=n+1;
 j:=public.finance_sources_read_v2(s,'list');IF jsonb_array_length(j->'files')<>1 OR j->'files'->0->>'id'<>f::text THEN RAISE EXCEPTION 'source list leaked';END IF;n:=n+1;
 j:=public.finance_sources_read_v2(s,'read',f);IF j->'canConfirm'<>'false'::jsonb OR j->'summary'->>'remaining'<>'1000' OR j->'summary'->'lines'->0->>'residual'<>'1000' THEN RAISE EXCEPTION 'source detail';END IF;n:=n+1;
 BEGIN PERFORM public.finance_sources_read_v2(s,'confirm',f);RAISE EXCEPTION 'reader confirm admitted';EXCEPTION WHEN insufficient_privilege THEN n:=n+1;END;
 BEGIN PERFORM public.finance_sources_read_v2(s,'read',current_setting('lab.invisible_file')::uuid);RAISE EXCEPTION 'unassigned source admitted';EXCEPTION WHEN insufficient_privilege THEN n:=n+1;END;
 BEGIN PERFORM public.finance_reader_context_v2(current_setting('lab.wrong_site')::uuid);RAISE EXCEPTION 'wrong site admitted';EXCEPTION WHEN insufficient_privilege THEN n:=n+1;END;
 BEGIN PERFORM public.finance_scope_v2(s,'health');RAISE EXCEPTION 'unapproved reader purpose admitted';EXCEPTION WHEN insufficient_privilege THEN n:=n+1;END;
 BEGIN PERFORM public.finance_dossier_v2(s,'verify',current_setting('lab.ref')::uuid,repeat('b',64),repeat('a',64),'');RAISE EXCEPTION 'writer dossier action admitted';EXCEPTION WHEN insufficient_privilege THEN n:=n+1;END;
 IF n<>11 THEN RAISE EXCEPTION 'reader assertion count';END IF;
 RAISE NOTICE 'FINANCE_V2_CENTRAL_READER_OK: % checks',n;
END $reader$;
RESET ROLE;
DO $counts$
BEGIN
 IF EXISTS(SELECT 1 FROM private.finance_access WHERE can_write) OR EXISTS(SELECT 1 FROM private.finance_package_history) OR EXISTS(SELECT 1 FROM private.finance_source_reviews) OR EXISTS(SELECT 1 FROM private.finance_source_claims) OR EXISTS(SELECT 1 FROM private.finance_postings) THEN RAISE EXCEPTION 'reader mutation';END IF;
 IF (SELECT count(*) FROM private.finance_source_files)<>2 OR (SELECT count(*) FROM private.finance_source_grants)<>1 THEN RAISE EXCEPTION 'source mutation';END IF;
 RAISE NOTICE 'FINANCE_V2_CENTRAL_READ_NO_MUTATION_OK';
 UPDATE private.finance_source_grants SET revoked=clock_timestamp();
END $counts$;
SET LOCAL ROLE authenticated;
DO $revoked_source$
DECLARE s uuid:=current_setting('lab.site')::uuid; f uuid:=current_setting('lab.reader_file')::uuid;
BEGIN
 IF public.finance_sources_read_v2(s,'list')->'files'<>'[]'::jsonb THEN RAISE EXCEPTION 'revoked source still listed';END IF;
 BEGIN PERFORM public.finance_sources_read_v2(s,'read',f);RAISE EXCEPTION 'revoked source admitted';EXCEPTION WHEN insufficient_privilege THEN NULL;END;
 RAISE NOTICE 'FINANCE_V2_READER_SOURCE_REVOCATION_OK';
END $revoked_source$;
RESET ROLE;
UPDATE private.finance_navigation_policy SET revoked=clock_timestamp();
SET LOCAL ROLE authenticated;
DO $revoked_policy$
DECLARE s uuid:=current_setting('lab.site')::uuid;
BEGIN
 IF public.finance_reader_sites_v2()<>'[]'::jsonb THEN RAISE EXCEPTION 'revoked site still listed';END IF;
 BEGIN PERFORM public.finance_sources_read_v2(s,'list');RAISE EXCEPTION 'revoked policy admitted';EXCEPTION WHEN insufficient_privilege THEN NULL;END;
 RAISE NOTICE 'FINANCE_V2_READER_POLICY_REVOCATION_OK';
END $revoked_policy$;
RESET ROLE;
ROLLBACK;
