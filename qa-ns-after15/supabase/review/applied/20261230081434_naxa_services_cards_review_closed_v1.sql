-- Services ec1c742d only. New objects, no ACL or trigger on existing objects.
-- Activation requires site FK, three reversal hooks and explicit API approval.
set local lock_timeout='2s';
do $guard$
begin
 if not pg_try_advisory_xact_lock(hashtextextended('naxa-services:review:cards:v1',0))
 or exists(select 1 from pg_catalog.pg_namespace where nspname in ('ns_card_private','ns_review_private'))
 or exists(select 1 from pg_catalog.pg_proc where pronamespace='public'::regnamespace and proname in ('ns_cards_staff_v1','ns_cards_holder_v1','ns_review_gate_v1'))
 then raise exception 'Services collision'; end if;
end$guard$;
create schema ns_card_private;
revoke all on schema ns_card_private from public;
create table ns_card_private.credit (
 org uuid not null, site uuid not null, program uuid not null, holder uuid not null,
 kind text not null check(kind in ('sale','order')), source_id uuid not null,
 amount bigint not null check(amount>0), issued timestamptz not null default now(),
 actor uuid not null, consent_at timestamptz not null,
 primary key(org,site,program,kind,source_id)
);
create table ns_card_private.correction (
 org uuid not null, site uuid not null, program uuid not null, kind text not null, source_id uuid not null,
 reversal uuid not null, reason text not null check(reason in ('refund','return','void')),
 amount bigint not null check(amount>0), actor uuid not null, recorded timestamptz not null default now(),
 primary key(org,site,program,reversal),
 foreign key(org,site,program,kind,source_id) references ns_card_private.credit
);
-- Internal hook only. Inputs must be taken from the authoritative reversal, not a handset.
create function ns_card_private.reverse_credit(o uuid,s uuid,p uuid,k text,src uuid,r uuid,why text,x bigint,a uuid)
returns boolean language plpgsql security invoker set search_path=pg_catalog as $$
declare c ns_card_private.credit; prior ns_card_private.correction; remaining bigint;
begin
 select * into strict c from ns_card_private.credit where (org,site,program,kind,source_id)=(o,s,p,k,src) for update;
 select * into prior from ns_card_private.correction where (org,site,program,reversal)=(o,s,p,r);
 if found then
   if (prior.kind,prior.source_id,prior.actor,prior.amount,prior.reason) is distinct from (k,src,a,x,why)
   then raise exception 'replay mismatch' using errcode='22023'; end if;
   return false;
 end if;
 select c.amount-coalesce(sum(amount),0) into remaining from ns_card_private.correction
 where (org,site,program,kind,source_id)=(o,s,p,k,src);
 if x>remaining or x<=0 or (why='void' and x<>remaining)
 then raise exception 'amount' using errcode='22023'; end if;
 insert into ns_card_private.correction(org,site,program,kind,source_id,reversal,reason,amount,actor)
 values(o,s,p,k,src,r,why,x,a);
 return true;
end$$;
revoke all on function ns_card_private.reverse_credit(uuid,uuid,uuid,text,uuid,uuid,text,bigint,uuid) from public;
-- Resolve the program settings and redeemed count on the server at the same snapshot.
create function ns_card_private.balance(o uuid,s uuid,p uuid,h uuid,metric text,unit_xaf bigint,target bigint,days int,used bigint)
returns table(cumulative bigint, available bigint, review bigint)
language plpgsql stable security invoker set search_path=pg_catalog as $$
declare v bigint;
begin
 if metric not in ('points','spend','visits') or unit_xaf<=0 or target<=0 or days not between 0 and 365 or used<0
 then raise exception 'invalid policy'; end if;
 select case metric when 'points' then floor(coalesce(sum(net),0)/unit_xaf)
 when 'spend' then coalesce(sum(net),0) else count(*) filter(where net>0) end into v
 from (
   select c.amount-coalesce((select sum(t.amount)::bigint from ns_card_private.correction t
    where (t.org,t.site,t.program,t.kind,t.source_id)=(c.org,c.site,c.program,c.kind,c.source_id)),0) net
   from ns_card_private.credit c where (c.org,c.site,c.program,c.holder)=(o,s,p,h)
   and (days=0 or c.issued>=now()-days*interval '24 hours')
 ) ledger;
 return query select v,greatest(0,v/target-used),greatest(0,used-v/target);
end$$;
revoke all on function ns_card_private.balance(uuid,uuid,uuid,uuid,text,bigint,bigint,int,bigint) from public;

create table ns_card_private.invite(
 token uuid primary key default gen_random_uuid(),org uuid not null,site uuid not null,
 program uuid not null,brand text not null,location text not null,label text not null,
 metric text not null check(metric in ('points','spend','visits')),
 unit_xaf bigint not null check(unit_xaf>0),target bigint not null check(target>0),days int not null check(days between 0 and 365),
 revision bigint not null,benefit text not null,active boolean not null default true,
 unique(org,site,program)
);
create table ns_card_private.pass(
 id uuid primary key default gen_random_uuid(), invite uuid not null references ns_card_private.invite,
 owner_hash text not null, revision bigint not null,joined timestamptz not null default now(),
 revoked timestamptz,unique(invite,owner_hash)
);
create table ns_card_private.choice(
 seq bigint generated always as identity primary key, holder uuid not null references ns_card_private.pass,
 revision bigint not null,channel text not null check(channel in ('member','card')),
 granted boolean not null,recorded timestamptz not null default now());
create table ns_card_private.use_log(
 id uuid primary key,holder uuid not null references ns_card_private.pass,actor uuid not null,
 cycle bigint not null check(cycle>0),used timestamptz not null default now(),unique(holder,cycle)
);
alter table ns_card_private.invite enable row level security;
alter table ns_card_private.pass enable row level security;
alter table ns_card_private.choice enable row level security;
alter table ns_card_private.use_log enable row level security;
revoke all on all tables in schema ns_card_private from public;

-- No default entitlement. Registry and explicit customer links are server-owned.
alter table ns_card_private.invite add column code text not null check(code in ('points','spend','visits','frequency')),
 add column enabled_until timestamptz not null,
 add unique(org,site,code);
-- One explicit authorization per operation. No standing customer link.
create table ns_card_private.authorization (
 id uuid primary key default gen_random_uuid(), holder uuid not null references ns_card_private.pass(id),
 actor uuid not null, customer uuid not null, kind text not null, source_id uuid not null,
 amount bigint not null, receipt text not null, expires timestamptz not null,
 accepted timestamptz, declined timestamptz, consumed timestamptz,
 unique(holder,kind,source_id)
);
alter table ns_card_private.authorization enable row level security;
revoke all on ns_card_private.authorization from public,anon,authenticated;
create function ns_card_private.bind_credit(o uuid,s uuid,p uuid,h uuid,k text,src uuid,agree boolean)
returns boolean language plpgsql set search_path=pg_catalog as $$
declare gross bigint; paid bigint; cust uuid; a uuid; prior ns_card_private.credit; ref text; link ns_card_private.authorization;
begin
 a:=public.ns_current_member_id(o);
 if a is null or public.ns_can_operate_site(o,s) is not true or agree is not true
 or not exists(select from ns_card_private.pass where id=h and revoked is null)
 or not exists(select from public.ns_loyalty_programs where org_id=o and id=p and active)
 then raise insufficient_privilege; end if;
 if k='sale' then
   select total_xaf,customer_id,sale_number into strict gross,cust,ref from public.ns_sales where org_id=o and site_id=s and id=src and status='posted' for update;
 elsif k='order' then
   select total_xaf,customer_id,ticket_number into strict gross,cust,ref from public.ns_pressing_orders where org_id=o and site_id=s and id=src and status='picked_up' for update;
 else raise invalid_parameter_value; end if;
 select sum(amount_xaf) into paid from public.ns_payments where org_id=o and site_id=s and status='confirmed' and confirmed_at is not null
 and ((k='sale' and sale_id=src and pressing_order_id is null) or (k='order' and pressing_order_id=src and sale_id is null));
 if gross<=0 or paid is distinct from gross then raise invalid_parameter_value; end if;
 select * into prior from ns_card_private.credit where (org,site,program,kind,source_id)=(o,s,p,k,src);
 if found then
   if prior.holder<>h or prior.amount<>gross or prior.actor<>a then raise insufficient_privilege; end if;
   return true;
 end if;
 if cust is not null then
   if nullif(trim(ref),'') is null then raise insufficient_privilege;end if;
   select * into link from ns_card_private.authorization where holder=h and kind=k and source_id=src for update;
   if not found or link.expires<=clock_timestamp() then
     insert into ns_card_private.authorization as existing(holder,actor,customer,kind,source_id,amount,receipt,expires)
     values(h,a,cust,k,src,gross,ref,clock_timestamp()+interval '5 minutes')
     on conflict(holder,kind,source_id) do update set id=gen_random_uuid(),actor=excluded.actor,
       customer=excluded.customer,amount=excluded.amount,receipt=excluded.receipt,expires=excluded.expires,
       accepted=null,declined=null,consumed=null where existing.consumed is null;
     return false;
   end if;
   if (link.actor,link.customer,link.amount,link.receipt) is distinct from (a,cust,gross,ref)
    or link.declined is not null or link.consumed is not null then raise insufficient_privilege;end if;
   if link.accepted is null then return false;end if;
   update ns_card_private.authorization set consumed=clock_timestamp() where id=link.id;
 end if;
 insert into ns_card_private.credit values(o,s,p,h,k,src,gross,now(),a,now());
 return true;
end $$;
revoke all on function ns_card_private.bind_credit(uuid,uuid,uuid,uuid,text,uuid,boolean) from public;

create function ns_card_private.on_reversal() returns trigger language plpgsql security definer set search_path=pg_catalog as $$
declare k text; src uuid; c ns_card_private.credit; left_xaf bigint; a uuid; portion bigint;
begin
 if new.status=old.status then return new; end if;
 if tg_table_name='ns_payments' then
    if old.status<>'confirmed' or new.status not in ('refunded','reversed','cancelled') then return new; end if;
    k:=case when old.sale_id is not null then 'sale' else 'order' end;
    src:=coalesce(old.sale_id,old.pressing_order_id);
    portion:=old.amount_xaf;
 else
    if new.status not in ('voided','refunded','cancelled') then return new; end if;
    k:=case when tg_table_name='ns_sales' then 'sale' else 'order' end;
    src:=old.id;
 end if;
 if k='sale' then perform 1 from public.ns_sales where id=src for update;
 else perform 1 from public.ns_pressing_orders where id=src for update;end if;
 for c in select * from ns_card_private.credit where (org,site,kind,source_id)=(old.org_id,old.site_id,k,src) order by program for update loop
    a:=public.ns_current_member_id(c.org);
    if a is null or public.ns_can_operate_site(c.org,c.site) is not true then raise insufficient_privilege; end if;
    select c.amount-coalesce(sum(amount),0) into left_xaf from ns_card_private.correction
     where (org,site,program,kind,source_id)=(c.org,c.site,c.program,k,src);
    if left_xaf>0 then
       perform ns_card_private.reverse_credit(c.org,c.site,c.program,k,src,old.id,
         case when portion is null then 'void' else 'refund' end,least(left_xaf,portion),a);
    end if;
 end loop;
 return new;
end$$;
revoke all on function ns_card_private.on_reversal() from public;




create function ns_card_private.view_card(p ns_card_private.invite,m ns_card_private.pass) returns jsonb
 language plpgsql set search_path=pg_catalog as $$
declare used_count bigint; outbox jsonb; recent jsonb; reminder boolean;
begin
 perform 1 from ns_card_private.credit where holder=m.id order by source_id for update;
 select count(*) into used_count from ns_card_private.use_log where holder=m.id;
 select jsonb_build_object('card',m.id,'cumulative',b.cumulative::text,'available',b.available::text,
  'review',b.review::text,'used',used_count::text) into outbox
 from ns_card_private.balance(p.org,p.site,p.program,m.id,p.metric,p.unit_xaf,p.target,p.days,used_count) b;
 select granted into reminder from ns_card_private.choice where holder=m.id and channel='card' order by seq desc limit 1;
 select jsonb_agg(to_jsonb(x) order by x.stamp desc,x.kind) into recent from (
  select 'earn' kind,issued stamp,amount::text amount from ns_card_private.credit where holder=m.id
  union all select 'reverse',t.recorded,t.amount::text from ns_card_private.correction t join ns_card_private.credit c
    using(org,site,program,kind,source_id) where c.holder=m.id
  union all select 'used',used,'0' from ns_card_private.use_log where holder=m.id
  order by stamp desc,kind limit 20) x;
 return outbox||jsonb_build_object('history',coalesce(recent,'[]'::jsonb),'reminders',coalesce(reminder,false));
end$$;
create function ns_card_private.profile(p ns_card_private.invite) returns jsonb language sql set search_path=pg_catalog as $$
 select jsonb_build_object('brand',p.brand,'site',p.location,'program',p.label,'revision',p.revision::text,
 'target',p.target::text,'unit',p.unit_xaf::text,'metric',p.metric,'days',p.days,'benefit',p.benefit)
$$;
create function public.ns_cards_staff_v1(p_org uuid, payload jsonb) returns jsonb
 language plpgsql security definer set search_path=pg_catalog as $$
declare a uuid; p ns_card_private.invite; m ns_card_private.pass; view_data jsonb; receipt ns_card_private.use_log;
 op text:=payload->>'action'; programs jsonb; access_state jsonb;
begin
 if payload->>'app' is distinct from 'naxa-services' or (payload->>'org')::uuid is distinct from p_org
 or op is null or op not in ('grants','poster','read','earn','redeem') then raise insufficient_privilege;end if;
 a:=public.ns_current_member_id(p_org);
 perform 1 from public.ns_accounts u join public.ns_members t on t.account_id=u.id
 join public.ns_devices d on d.account_id=u.id join public.ns_organizations o on o.id=t.org_id
 where u.auth_user_id=auth.uid() and u.status='active' and not u.password_change_required
 and d.session_id=auth.jwt()->>'session_id' and d.revoked_at is null and t.id=a and t.role_code='promoter'
 and t.org_id=p_org and t.status='active' and o.status='active' for share of u,t,d,o;
 if not found then raise insufficient_privilege;end if;
 access_state:=public.ns_subscription_access_state(p_org);
 if (access_state @> '{"state":"active","paid_access":true}'::jsonb) is not true then raise insufficient_privilege;end if;
 if op='grants' then
   select jsonb_agg(jsonb_build_object('site',i.site,'program',i.program,'code',i.code) order by i.site,i.code) into programs
   from ns_card_private.invite i join public.ns_sites s on s.org_id=i.org and s.id=i.site
   join public.ns_loyalty_programs g on g.id=i.program and g.org_id=i.org
   where i.org=p_org and i.active and g.active and i.enabled_until>now() and s.status='active'
    and public.ns_can_manage_site(i.org,i.site) and public.ns_can_access_site(i.org,i.site);
   return jsonb_build_object('connected_card_programs',coalesce(programs,'[]'::jsonb));
 end if;
 select i.* into strict p from ns_card_private.invite i join public.ns_sites s on s.org_id=i.org and s.id=i.site
   join public.ns_loyalty_programs g on g.id=i.program and g.org_id=i.org
   where i.org=p_org and i.site=(payload->>'site')::uuid and i.program=(payload->>'program')::uuid
    and i.active and g.active and i.enabled_until>now() and s.status='active'
    and public.ns_can_manage_site(i.org,i.site) and public.ns_can_access_site(i.org,i.site)
    for share of i,s,g;
 if op='poster' then return jsonb_build_object('url','https://services.naxa.cm/card/#'||p.token);end if;
 select * into strict m from ns_card_private.pass where id=(payload->>'card')::uuid and invite=p.token
 and revoked is null and revision=p.revision for update;
 if op in ('earn','redeem') and payload->'confirm' is distinct from 'true'::jsonb then raise insufficient_privilege;end if;
 if op='earn' then
   if not ns_card_private.bind_credit(p.org,p.site,p.program,m.id,payload->>'kind',(payload->>'source')::uuid,true) then
     return ns_card_private.profile(p)||ns_card_private.view_card(p,m)||'{"pendingApproval":true}'::jsonb;
   end if;
 end if;
 view_data:=ns_card_private.view_card(p,m);
 if op='redeem' then
   select * into receipt from ns_card_private.use_log where id=(payload->>'request')::uuid;
   if found then
    if (receipt.holder,receipt.actor,receipt.cycle::text) is distinct from (m.id,a,payload->>'cycle') then raise insufficient_privilege;end if;
   else
    if (view_data->>'available')::bigint<1 or payload->>'cycle' is distinct from ((view_data->>'used')::bigint+1)::text
    then raise invalid_parameter_value;end if;
    insert into ns_card_private.use_log(id,holder,actor,cycle) values((payload->>'request')::uuid,m.id,a,(payload->>'cycle')::bigint);
    view_data:=ns_card_private.view_card(p,m);
   end if;
 end if;
 return ns_card_private.profile(p)||view_data;
end$$;
revoke all on function public.ns_cards_staff_v1(uuid,jsonb) from public,anon,service_role,authenticated;

-- Anonymous membership is available only through the trusted cookie adapter.
create function public.ns_cards_holder_v1(p_invite uuid,p_owner text,payload jsonb) returns jsonb
 language plpgsql security definer set search_path=pg_catalog as $$
declare p ns_card_private.invite; m ns_card_private.pass; op text:=payload->>'action';
 eligible boolean; ch text; reminder boolean;
begin
 if p_owner is null or p_owner!~'^[a-f0-9]{64}$' or op is null or op not in ('preview','refresh','join','stop','leave','approve','decline')
 or payload->>'app' is distinct from 'naxa-services' then raise insufficient_privilege;end if;
 select * into strict p from ns_card_private.invite where token=p_invite for share;
 perform pg_advisory_xact_lock(hashtextextended(p_owner||p_invite,0));
 select * into m from ns_card_private.pass where invite=p_invite and owner_hash=p_owner for update;
 if m.id is not null and m.revoked is null and op in ('stop','leave') then
   foreach ch in array (case when op='leave' then array['card','member'] else array['card'] end) loop
     insert into ns_card_private.choice(holder,revision,channel,granted) select m.id,m.revision,ch,false
     where (select granted from ns_card_private.choice where holder=m.id and channel=ch order by seq desc limit 1) is true;
   end loop;
   if op='leave' then update ns_card_private.pass set revoked=now() where id=m.id returning * into m; end if;
 end if;
 if m.revoked is not null then return ns_card_private.profile(p)||'{"closed":true}'::jsonb;end if;
 perform 1 from public.ns_loyalty_programs g join public.ns_sites s on s.org_id=g.org_id
 join public.ns_organizations o on o.id=s.org_id
 where g.org_id=p.org and g.id=p.program and g.active and p.active and p.enabled_until>now()
 and o.status='active' and s.id=p.site and s.status='active' for share of g,s,o;
 eligible:=found;
 if op in ('approve','decline') and m.id is null then raise insufficient_privilege;end if;
 if m.id is null then
   if not eligible then raise insufficient_privilege;end if;
   if op='preview' then return ns_card_private.profile(p);end if;
   if op is distinct from 'join' or payload->'accept' is distinct from 'true'::jsonb
    or payload->>'revision' is distinct from p.revision::text or jsonb_typeof(payload->'reminders') is distinct from 'boolean'
   then raise insufficient_privilege;end if;
   insert into ns_card_private.pass(invite,owner_hash,revision) values(p.token,p_owner,p.revision) returning * into m;
   insert into ns_card_private.choice(holder,revision,channel,granted)
   values(m.id,p.revision,'member',true),(m.id,p.revision,'card',(payload->>'reminders')::boolean);
 end if;
 if not eligible or p.revision<>m.revision then
   select granted into reminder from ns_card_private.choice where holder=m.id and channel='card' order by seq desc limit 1;
   return ns_card_private.profile(p)||jsonb_build_object('withdrawalOnly',true,'reminders',coalesce(reminder,false));
 end if;
 if op in ('approve','decline') then
   update ns_card_private.authorization set
      accepted=case when op='approve' then clock_timestamp() end,
      declined=case when op='decline' then clock_timestamp() end
   where id=(payload->>'request')::uuid and holder=m.id and expires>clock_timestamp()
     and accepted is null and declined is null and consumed is null
     and (op='decline' or (payload->'confirm'='true'::jsonb and receipt=payload->>'receipt'
       and amount::text=payload->>'amount' and public.ns_subscription_access_state(p.org) @> '{"state":"active","paid_access":true}'::jsonb));
   if not found then raise insufficient_privilege;end if;
 end if;
 return ns_card_private.profile(p)||ns_card_private.view_card(p,m)||jsonb_build_object('pending',
   (select id from ns_card_private.authorization where holder=m.id and accepted is null and declined is null
    and consumed is null and expires>clock_timestamp() order by expires,id limit 1));
end$$;
revoke all on function public.ns_cards_holder_v1(uuid,text,jsonb) from public,anon,authenticated,service_role;

revoke all on all tables in schema ns_card_private from public,anon,authenticated,service_role;
revoke all on all functions in schema ns_card_private from public,anon,authenticated,service_role;
revoke all on schema ns_card_private from public,anon,authenticated,service_role;
alter table ns_card_private.credit enable row level security;
alter table ns_card_private.correction enable row level security;
revoke all on all sequences in schema ns_card_private from public,anon,authenticated,service_role;
create schema ns_review_private;
revoke all on schema ns_review_private from public,anon,authenticated;
create table ns_review_private.eligibility(
 org uuid not null, member uuid not null, synthetic boolean not null default false,
 professional_adult boolean not null default false, region_eligible boolean not null default false,
 valid_until timestamptz not null, primary key(org,member)
);
create table ns_review_private.daily_budget(
 org uuid not null, day_utc date not null, remaining integer not null check(remaining>=0),
 primary key(org,day_utc)
);
alter table ns_review_private.eligibility enable row level security;
alter table ns_review_private.daily_budget enable row level security;
revoke all on all tables in schema ns_review_private from public,anon,authenticated;
create function public.ns_review_gate_v1(p_org uuid,p_reserve boolean)
returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare actor_id uuid; accepted boolean:=false;
begin
 select t.id into strict actor_id from public.ns_members t
 join public.ns_accounts u on t.account_id=u.id
 join public.ns_devices d on d.account_id=u.id
 join public.ns_organizations o on o.id=t.org_id
 join ns_review_private.eligibility e on e.org=t.org_id and e.member=t.id
 where t.org_id=p_org and t.id=public.ns_current_member_id(p_org)
 and u.auth_user_id=auth.uid() and u.status='active' and not u.password_change_required
 and d.session_id=auth.jwt()->>'session_id' and d.revoked_at is null
 and t.status='active' and t.role_code='promoter' and o.status='active'
 and e.synthetic and e.professional_adult and e.region_eligible and e.valid_until>clock_timestamp()
 and exists(select 1 from public.ns_sites s where s.org_id=p_org and s.status='active'
   and public.ns_can_access_site(p_org,s.id) and public.ns_can_manage_site(p_org,s.id))
 for share of t,u,d,o,e;
 if (public.ns_subscription_access_state(p_org) @> '{"state":"active","paid_access":true}'::jsonb) is not true then raise insufficient_privilege;end if;
 if p_reserve then
   update ns_review_private.daily_budget set remaining=remaining-1
   where org=p_org and day_utc=(clock_timestamp() at time zone 'UTC')::date and remaining>0;
   accepted:=found;
 end if;
 return jsonb_build_object('app','naxa-services','tenant',p_org,'actor',actor_id,'role','promoter',
   'stage','synthetic','audience','adult_professional','active',true,'entitled',true,'regionEligible',true,'reserved',accepted);
end$$;
revoke all on function public.ns_review_gate_v1(uuid,boolean) from public,anon,service_role,authenticated;

revoke all on schema ns_review_private from service_role;
revoke all on all tables in schema ns_review_private from service_role;
do $verify$
declare n int;
begin
 select count(*) into n from pg_catalog.pg_class c join pg_catalog.pg_namespace s on s.oid=c.relnamespace
 where s.nspname in ('ns_card_private','ns_review_private') and c.relkind='r' and c.relrowsecurity;
 if n<>9 then raise exception 'Services RLS mismatch';end if;
 if exists(select 1 from pg_catalog.pg_proc p join pg_catalog.pg_namespace s on s.oid=p.pronamespace
 cross join (values('anon'),('authenticated'),('service_role')) as r(role_name)
 where (s.nspname in ('ns_card_private','ns_review_private') or (s.nspname='public' and p.proname in ('ns_cards_staff_v1','ns_cards_holder_v1','ns_review_gate_v1')))
 and has_function_privilege(r.role_name,p.oid,'EXECUTE')) then raise exception 'Services unexpected API grant';end if;
 if exists(select 1 from pg_catalog.pg_trigger t where t.tgfoid='ns_card_private.on_reversal()'::regprocedure)
 then raise exception 'Services triggers must remain disconnected';end if;
end$verify$;
