begin;
set local lock_timeout='5s';
set local statement_timeout='60s';
lock table bootik.bk_trade_orders,bootik.bk_trade_links,bootik.bk_trade_catalog_exposure in share row exclusive mode;
set local lock_timeout='5s';
set local statement_timeout='60s';
do $guard$
declare n text;
begin
 foreach n in array array['bk_activities','bk_activity_locations','bk_catalog_items','bk_inventory_balances','bk_inventory_movements','bk_members','bk_profile_compatibility_rules','bk_trade_catalog_exposure','bk_trade_links','bk_trade_order_lines','bk_trade_orders'] loop
  if to_regclass('bootik.'||n) is null then raise exception 'BOOTIK_NETWORK_DEPENDENCY_MISSING: %',n; end if;
 end loop;
 foreach n in array array['bk_assert_business_scope(uuid,uuid,uuid,uuid,uuid,text)','bk_has_capability(uuid,uuid,text,text)','bk_has_entitlement(uuid,uuid,text)','bk_resource_catalog(uuid,uuid,uuid,uuid,uuid,uuid)'] loop
  if to_regprocedure('bootik.'||n) is null then raise exception 'BOOTIK_NETWORK_DEPENDENCY_MISSING: %',n; end if;
 end loop;
 foreach n in array array['bk_network_invitations','bk_trade_publication_balance','bk_trade_fulfillment','bk_trade_action_receipts','bk_trade_batches','bk_trade_returns','bk_trade_settlements','bk_consignment_returns'] loop
  if to_regclass('bootik.'||n) is not null then raise exception 'BOOTIK_NETWORK_ALREADY_OR_PARTIALLY_INSTALLED: %',n; end if;
 end loop;
 if exists(select 1 from pg_proc p join pg_namespace s on s.oid=p.pronamespace where s.nspname='bootik' and p.proname=any(array['bk_network_links','bk_network_invitation','bk_network_trade','bk_empty_container_identity','bk_consignment_return'])) then raise exception 'BOOTIK_NETWORK_FUNCTION_DRIFT';end if;
 if (select count(*) from pg_roles where rolname in ('bootik_runtime','bootik_security_runtime','bootik_provision_runtime','bootik_payment_runtime','bootik_refund_runtime') and not rolsuper and not rolbypassrls and not rolcreaterole and not rolcreatedb and not rolreplication and not rolinherit)<>5 then raise exception 'BOOTIK_NETWORK_RUNTIME_DRIFT';end if;
 if exists(select 1 from bootik.bk_trade_orders) then raise exception 'BOOTIK_NETWORK_LEGACY_ORDERS_REQUIRE_RECONCILIATION';end if;
end $guard$;
create function bootik.bk_network_links(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security definer set search_path=pg_catalog,bootik as $bk_network$
declare u text; answer jsonb;
begin
 u:=bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 with permitted as (
  select l.id,case when u='retailer' then seller.display_name else buyer.display_name end as partner_name,
    case when u='retailer' then seller.profile_code else buyer.profile_code end as partner_profile,
    r.product_family_code,l.activated_at
  from bootik.bk_trade_links l
  join bootik.bk_activities buyer on (buyer.id,buyer.organization_id,buyer.app_id)=(l.buyer_activity_id,l.buyer_organization_id,l.app_id)
  join bootik.bk_activities seller on (seller.id,seller.organization_id,seller.app_id)=(l.seller_activity_id,l.seller_organization_id,l.app_id)
  join bootik.bk_profile_compatibility_rules r on r.id=l.compatibility_rule_id
  where l.app_id=p_app and l.status='active' and r.active and buyer.status='active' and seller.status='active'
    and r.retailer_profile_code=buyer.profile_code and r.distributor_profile_code=seller.profile_code
    and buyer.universe_code='retailer' and seller.universe_code='distributor'
    and ((u='retailer' and l.buyer_organization_id=p_org and l.buyer_activity_id=p_activity)
      or (u='distributor' and l.seller_organization_id=p_org and l.seller_activity_id=p_activity))
  order by l.id limit 201
 ), shown as (select * from permitted order by id limit 200)
 select jsonb_build_object('activity_id',p_activity,'universe',u,'as_of',now(),
  'items',coalesce((select jsonb_agg(to_jsonb(shown) order by id) from shown),'[]'::jsonb),
  'truncated',(select count(*)>200 from permitted)) into answer;
 return answer;
end $bk_network$;
revoke all on function bootik.bk_network_links(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated,service_role;


-- D14: bilateral invitation, no public directory or implicit stock exposure.
create table bootik.bk_network_invitations(
 id uuid primary key, code uuid not null unique default gen_random_uuid(), app_id uuid not null,
 issuer_org uuid not null, issuer_activity uuid not null, issuer_site uuid not null, issuer_actor uuid not null,
 family text not null check(length(family) between 1 and 80),
 created_at timestamptz not null default clock_timestamp(), expires_at timestamptz not null default (clock_timestamp()+interval '72 hours'),
 state text not null default 'issued' check(state in ('issued','claimed','accepted','declined')),
 claimant_org uuid, claimant_activity uuid, claimant_site uuid, claimant_actor uuid, claimed_at timestamptz,
 decision_at timestamptz, decision_actor uuid, link_id uuid references bootik.bk_trade_links(id),
 foreign key(issuer_activity,issuer_site,issuer_org,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(issuer_org,app_id,issuer_actor) references bootik.bk_members(organization_id,app_id,user_id),
 foreign key(claimant_activity,claimant_site,claimant_org,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(claimant_org,app_id,claimant_actor) references bootik.bk_members(organization_id,app_id,user_id),
 check((claimant_org is null and claimant_activity is null and claimant_site is null and claimant_actor is null and claimed_at is null) or
 (claimant_org is not null and claimant_activity is not null and claimant_site is not null and claimant_actor is not null and claimed_at is not null and claimant_org<>issuer_org)),
 check(state not in ('claimed','accepted') or claimed_at is not null),
 check((state='accepted')=(link_id is not null)),
 check((state in ('accepted','declined'))=(decision_at is not null and decision_actor is not null))
);
alter table bootik.bk_network_invitations enable row level security;
alter table bootik.bk_network_invitations force row level security;
revoke all on bootik.bk_network_invitations from public,anon,authenticated,service_role;
create index bk_network_invite_issuer on bootik.bk_network_invitations(app_id,issuer_org,issuer_activity,created_at);
create index bk_network_invite_claimant on bootik.bk_network_invitations(app_id,claimant_org,claimant_activity,created_at);
create function bootik.bk_network_invitation(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_data jsonb)
returns jsonb language plpgsql security definer set search_path=pg_catalog,bootik as $bk_invite$
declare u text; k text:=p_data->>'kind'; profile text; inv bootik.bk_network_invitations%rowtype; other_profile text; other_u text; rule_id uuid; link uuid; own_issuer boolean; own_claimant boolean; answer jsonb;
begin
 u:=bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and role='promoteur' and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select profile_code into profile from bootik.bk_activities where id=p_activity and organization_id=p_org and app_id=p_app and status='active';
 if k='list' then
  with rows as (
   select i.id,case when i.issuer_org=p_org then 'issued_by_me' else 'claimed_by_me' end as direction,
    case when i.state in ('issued','claimed') and i.expires_at<=now() then 'expired' else i.state end as state,
    case when i.issuer_org=p_org and i.state='issued' and i.expires_at>now() then i.code end as code,
    i.family,i.expires_at,i.link_id,
    case when i.issuer_org=p_org then c.display_name else b.display_name end as partner_name
   from bootik.bk_network_invitations i
   join bootik.bk_activities b on (b.id,b.organization_id,b.app_id)=(i.issuer_activity,i.issuer_org,i.app_id)
   left join bootik.bk_activities c on (c.id,c.organization_id,c.app_id)=(i.claimant_activity,i.claimant_org,i.app_id)
   where i.app_id=p_app and ((i.issuer_org=p_org and i.issuer_activity=p_activity) or (i.claimant_org=p_org and i.claimant_activity=p_activity))
   order by i.created_at desc,i.id limit 101
  ), shown as (select * from rows limit 100), families as (
   select distinct product_family_code as family from bootik.bk_profile_compatibility_rules
   where active and not requires_manual_qualification and ((u='retailer' and retailer_profile_code=profile) or (u='distributor' and distributor_profile_code=profile))
  )
  select jsonb_build_object('items',coalesce((select jsonb_agg(to_jsonb(shown)) from shown),'[]'::jsonb),'families',coalesce((select jsonb_agg(family order by family) from families),'[]'::jsonb),'truncated',(select count(*)>100 from rows)) into answer;
  return answer;
 elsif k='issue' then
  if not exists(select 1 from bootik.bk_profile_compatibility_rules r where r.active and not r.requires_manual_qualification and r.product_family_code=p_data->>'family' and ((u='retailer' and r.retailer_profile_code=profile) or (u='distributor' and r.distributor_profile_code=profile))) then raise exception 'BOOTIK_INVITE_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_activity::text||':network-invitation',0));
  select * into inv from bootik.bk_network_invitations where id=(p_data->>'request_id')::uuid;
  if found then
   if (inv.app_id,inv.issuer_org,inv.issuer_activity,inv.issuer_actor,inv.family) is distinct from (p_app,p_org,p_activity,p_actor,p_data->>'family') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  else
   if (select count(*) from bootik.bk_network_invitations where app_id=p_app and issuer_org=p_org and issuer_activity=p_activity and state in ('issued','claimed') and expires_at>now())>=20 then raise exception 'BOOTIK_INVITE_LIMIT';end if;
   insert into bootik.bk_network_invitations(id,app_id,issuer_org,issuer_activity,issuer_site,issuer_actor,family)
    values((p_data->>'request_id')::uuid,p_app,p_org,p_activity,p_site,p_actor,p_data->>'family') returning * into inv;
  end if;
  return jsonb_build_object('id',inv.id,'state',case when inv.expires_at<=now() and inv.state in ('issued','claimed') then 'expired' else inv.state end,'code',case when inv.state='issued' and inv.expires_at>now() then inv.code end,'expires_at',inv.expires_at);
 elsif k='claim' then
  select * into inv from bootik.bk_network_invitations where app_id=p_app and code=(p_data->>'code')::uuid for update;
 else
  select * into inv from bootik.bk_network_invitations where app_id=p_app and id=(p_data->>'invitation_id')::uuid for update;
 end if;
 if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 own_issuer:=inv.issuer_org=p_org and inv.issuer_activity=p_activity;
 own_claimant:=coalesce(inv.claimant_org=p_org and inv.claimant_activity=p_activity,false);
 if k='claim' then
  if own_claimant and inv.state in ('claimed','accepted') then return jsonb_build_object('id',inv.id,'state',inv.state,'link_id',inv.link_id);end if;
  if inv.issuer_org=p_org or inv.state<>'issued' or inv.expires_at<=now() then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  other_u:=bootik.bk_assert_business_scope(inv.issuer_org,p_app,inv.issuer_actor,inv.issuer_site,inv.issuer_activity,'partners');
  if not exists(select 1 from bootik.bk_members where organization_id=inv.issuer_org and app_id=p_app and user_id=inv.issuer_actor and role='promoteur' and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select profile_code into other_profile from bootik.bk_activities where id=inv.issuer_activity and organization_id=inv.issuer_org and app_id=p_app;
  if u=other_u or not exists(select 1 from bootik.bk_profile_compatibility_rules r where r.active and not r.requires_manual_qualification and r.product_family_code=inv.family and r.retailer_profile_code=case when u='retailer' then profile else other_profile end and r.distributor_profile_code=case when u='distributor' then profile else other_profile end) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  update bootik.bk_network_invitations set state='claimed',claimant_org=p_org,claimant_activity=p_activity,claimant_site=p_site,claimant_actor=p_actor,claimed_at=clock_timestamp() where id=inv.id returning * into inv;
 elsif k='approve' then
  if not own_issuer then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if inv.state='accepted' then return jsonb_build_object('id',inv.id,'state',inv.state,'link_id',inv.link_id);end if;
  if inv.state<>'claimed' or inv.expires_at<=now() then raise exception 'BOOTIK_INVITE_INVALID';end if;
  other_u:=bootik.bk_assert_business_scope(inv.claimant_org,p_app,inv.claimant_actor,inv.claimant_site,inv.claimant_activity,'partners');
  if not exists(select 1 from bootik.bk_members where organization_id=inv.claimant_org and app_id=p_app and user_id=inv.claimant_actor and role='promoteur' and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select profile_code into other_profile from bootik.bk_activities where id=inv.claimant_activity and organization_id=inv.claimant_org and app_id=p_app;
  select r.id into rule_id from bootik.bk_profile_compatibility_rules r where r.active and not r.requires_manual_qualification and r.product_family_code=inv.family and r.retailer_profile_code=case when u='retailer' then profile else other_profile end and r.distributor_profile_code=case when u='distributor' then profile else other_profile end;
  if u=other_u or rule_id is null then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  insert into bootik.bk_trade_links(app_id,buyer_organization_id,buyer_activity_id,seller_organization_id,seller_activity_id,compatibility_rule_id,status,activated_at)
   values(p_app,case when u='retailer' then p_org else inv.claimant_org end,case when u='retailer' then p_activity else inv.claimant_activity end,case when u='distributor' then p_org else inv.claimant_org end,case when u='distributor' then p_activity else inv.claimant_activity end,rule_id,'active',clock_timestamp())
   on conflict(buyer_activity_id,seller_activity_id) do nothing returning id into link;
  if link is null then raise exception 'BOOTIK_NETWORK_RELATION_EXISTS';end if;
  update bootik.bk_network_invitations set state='accepted',decision_at=clock_timestamp(),decision_actor=p_actor,link_id=link where id=inv.id returning * into inv;
 elsif k='decline' then
  if not (own_issuer or own_claimant) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if inv.state='declined' then return jsonb_build_object('id',inv.id,'state',inv.state);end if;
  if inv.state not in ('issued','claimed') or inv.expires_at<=now() then raise exception 'BOOTIK_INVITE_INVALID';end if;
  update bootik.bk_network_invitations set state='declined',decision_at=clock_timestamp(),decision_actor=p_actor where id=inv.id returning * into inv;
 else raise exception 'BOOTIK_INVITE_INVALID';
 end if;
 return jsonb_build_object('id',inv.id,'state',inv.state,'link_id',inv.link_id);
end $bk_invite$;
revoke all on function bootik.bk_network_invitation(uuid,uuid,uuid,uuid,uuid,jsonb) from public,anon,authenticated,service_role;


-- D16: first end-to-end B2B transaction for standard non-lot, non-serialized goods.
-- Reuse trade exposure/order/line and inventory ledger. No new general table grants.
create table bootik.bk_trade_publication_balance(
 exposure_id uuid primary key references bootik.bk_trade_catalog_exposure(id),
 seller_balance uuid not null references bootik.bk_inventory_balances(id)
);
create table bootik.bk_trade_fulfillment(
 order_id uuid primary key references bootik.bk_trade_orders(id),
 line_id uuid not null unique references bootik.bk_trade_order_lines(id),
 buyer_site uuid not null,seller_site uuid not null,
 buyer_balance uuid not null references bootik.bk_inventory_balances(id),
 seller_balance uuid not null references bootik.bk_inventory_balances(id),
 item_name text not null, quantity numeric(20,6) not null check(quantity>0),
 unit_price_fcfa bigint not null check(unit_price_fcfa>=0),
 shipped numeric(20,6) not null default 0, received numeric(20,6) not null default 0,
 check(received>=0 and received<=shipped and shipped<=quantity)
);
create table bootik.bk_trade_action_receipts(
 id uuid primary key, organization_id uuid not null, app_id uuid not null, actor uuid not null,
 site uuid not null, activity uuid not null, payload jsonb not null, result jsonb not null,
 created_at timestamptz not null default clock_timestamp()
);
do $bk_trade_rls$ declare t text;begin
 foreach t in array array['bk_trade_publication_balance','bk_trade_fulfillment','bk_trade_action_receipts'] loop
 execute format('alter table bootik.%I enable row level security',t);
 execute format('alter table bootik.%I force row level security',t);
 execute format('revoke all on bootik.%I from public,anon,authenticated,service_role',t);
 end loop;end $bk_trade_rls$;

create table bootik.bk_trade_batches(id uuid primary key,trade_link_id uuid not null references bootik.bk_trade_links(id),order_ids uuid[] not null check(cardinality(order_ids) between 2 and 20),created_at timestamptz not null default now());
alter table bootik.bk_trade_fulfillment add column batch_id uuid references bootik.bk_trade_batches(id),add column cancelled_quantity numeric(20,6) not null default 0 check(cancelled_quantity>=0),add constraint bk_trade_effective_qty check(shipped+cancelled_quantity<=quantity);
create table bootik.bk_trade_returns(
 id uuid primary key,order_id uuid not null references bootik.bk_trade_fulfillment(order_id),quantity numeric(20,6) not null check(quantity>0),reason text not null check(length(reason) between 3 and 300),
 status text not null check(status in ('requested','approved','rejected','shipped','received')),requester uuid not null references auth.users(id),decided_by uuid references auth.users(id),shipped_by uuid references auth.users(id),received_by uuid references auth.users(id),created_at timestamptz not null default now(),received_at timestamptz,check((status='received')=(received_at is not null))
);
create index bk_trade_returns_order on bootik.bk_trade_returns(order_id);
create table bootik.bk_trade_settlements(id uuid primary key,order_id uuid not null references bootik.bk_trade_fulfillment(order_id),amount_fcfa bigint not null check(amount_fcfa>0),method text not null check(method in ('cash','bank','mobile_money')),reference text not null check(length(reference) between 3 and 100),actor uuid not null references auth.users(id),created_at timestamptz not null default now(),unique(order_id,method,reference));
do $bk_d18$ declare t text;begin foreach t in array array['bk_trade_batches','bk_trade_returns','bk_trade_settlements'] loop
 execute format('alter table bootik.%I enable row level security',t);execute format('alter table bootik.%I force row level security',t);execute format('revoke all on bootik.%I from public,anon,authenticated,service_role',t);
end loop;end $bk_d18$;
create function bootik.bk_network_trade(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p jsonb)
returns jsonb language plpgsql security definer set search_path=pg_catalog,bootik as $bk_trade$
declare u text; k text:=p->>'kind'; l bootik.bk_trade_links%rowtype; e bootik.bk_trade_catalog_exposure%rowtype; o bootik.bk_trade_orders%rowtype; f bootik.bk_trade_fulfillment%rowtype; b bootik.bk_inventory_balances%rowtype; sb bootik.bk_inventory_balances%rowtype; item bootik.bk_catalog_items%rowtype; other_item bootik.bk_catalog_items%rowtype; old bootik.bk_trade_action_receipts%rowtype; req uuid; ident uuid; line uuid; q numeric; price bigint; family text; answer jsonb; next_status text; movement text; delta numeric; cart_line jsonb; child jsonb; child_ids uuid[]:=array[]::uuid[]; rt bootik.bk_trade_returns%rowtype; returned_qty numeric; paid numeric; due numeric; why text;
begin
 u:=bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and role='promoteur' and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if not bootik.bk_has_capability(p_org,p_app,u,'stock') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if k='list' then
  with links as (
   select t.id,case when u='retailer' then s.display_name else a.display_name end as partner_name
   from bootik.bk_trade_links t join bootik.bk_activities a on (a.id,a.organization_id,a.app_id)=(t.buyer_activity_id,t.buyer_organization_id,t.app_id)
   join bootik.bk_activities s on (s.id,s.organization_id,s.app_id)=(t.seller_activity_id,t.seller_organization_id,t.app_id)
   join bootik.bk_profile_compatibility_rules r on r.id=t.compatibility_rule_id
   where t.app_id=p_app and t.status='active' and a.status='active' and s.status='active' and r.active and not r.requires_manual_qualification and r.retailer_profile_code=a.profile_code and r.distributor_profile_code=s.profile_code
   and r.product_family_code in ('dry_food','hygiene_cleaning','beauty_personal_care','agricultural_inputs')
   and ((u='retailer' and t.buyer_organization_id=p_org and t.buyer_activity_id=p_activity) or (u='distributor' and t.seller_organization_id=p_org and t.seller_activity_id=p_activity))
   and bootik.bk_has_entitlement(t.buyer_organization_id,p_app,'retailer') and bootik.bk_has_entitlement(t.seller_organization_id,p_app,'distributor')
   order by t.id limit 100
  ), local_stock as (
   select v.id as balance_id,c.display_name,c.barcode,c.base_unit_code from bootik.bk_inventory_balances v join bootik.bk_catalog_items c on (c.id,c.organization_id,c.app_id,c.activity_id)=(v.item_id,v.organization_id,v.app_id,v.activity_id)
   where v.organization_id=p_org and v.app_id=p_app and v.activity_id=p_activity and v.location_id=p_site and v.lot_id is null and c.status='active' and not c.is_serialized and nullif(btrim(c.barcode),'') is not null
   and bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,v.storage_location_id)
   and exists(select 1 from bootik.bk_item_units n where n.item_id=c.id and n.unit_code=c.base_unit_code and n.to_base_factor=1)
   order by c.display_name,v.id limit 200
  ), offers as (
   select x.id,x.trade_link_id,c.display_name,c.barcode,c.base_unit_code,x.agreed_unit_price_fcfa::text as price_fcfa,x.status
   from bootik.bk_trade_catalog_exposure x join links t on t.id=x.trade_link_id join bootik.bk_trade_publication_balance pb on pb.exposure_id=x.id
   join bootik.bk_inventory_balances v on v.id=pb.seller_balance join bootik.bk_catalog_items c on (c.id,c.organization_id,c.app_id,c.activity_id)=(v.item_id,v.organization_id,v.app_id,v.activity_id)
   where x.app_id=p_app and c.id=x.seller_item_id and c.status='active' and not c.is_serialized and v.lot_id is null and x.agreed_unit_price_fcfa is not null and
    ((u='retailer' and x.status='visible') or (u='distributor' and v.location_id=p_site and bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,v.storage_location_id)))
   order by x.id limit 200
  ), orders as (
   select t.id,t.trade_link_id,t.status,z.item_name,z.quantity::text,z.unit_price_fcfa::text as price_fcfa,z.shipped::text,z.received::text,z.cancelled_quantity::text,z.batch_id,(z.received*z.unit_price_fcfa-coalesce((select sum(r.quantity*z.unit_price_fcfa) from bootik.bk_trade_returns r where r.order_id=t.id and r.status='received'),0))::text as net_amount_fcfa,coalesce((select sum(a.amount_fcfa) from bootik.bk_trade_settlements a where a.order_id=t.id),0)::text as declared_paid_fcfa,coalesce((select jsonb_agg(jsonb_build_object('id',r.id,'quantity',r.quantity::text,'status',r.status,'reason',r.reason) order by r.created_at,r.id) from bootik.bk_trade_returns r where r.order_id=t.id),'[]'::jsonb) as returns,t.requested_at,t.terms_changed_by_supplier,n.requested_quantity::text as requested_quantity,n.proposed_unit_price_fcfa::text as proposed_price_fcfa,n.change_note
   from bootik.bk_trade_orders t join bootik.bk_trade_fulfillment z on z.order_id=t.id join bootik.bk_trade_order_lines n on n.id=z.line_id
   where t.app_id=p_app and ((u='retailer' and t.buyer_organization_id=p_org and t.buyer_activity_id=p_activity and z.buyer_site=p_site and exists(select 1 from bootik.bk_inventory_balances v where v.id=z.buyer_balance and bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,v.storage_location_id))) or (u='distributor' and t.seller_organization_id=p_org and t.seller_activity_id=p_activity and z.seller_site=p_site and exists(select 1 from bootik.bk_inventory_balances v where v.id=z.seller_balance and bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,v.storage_location_id))))
   order by t.requested_at desc,t.id limit 200
  )
  select jsonb_build_object('universe',u,'links',coalesce((select jsonb_agg(to_jsonb(links)) from links),'[]'::jsonb),'balances',coalesce((select jsonb_agg(to_jsonb(local_stock)) from local_stock),'[]'::jsonb),'offers',coalesce((select jsonb_agg(to_jsonb(offers)) from offers),'[]'::jsonb),'orders',coalesce((select jsonb_agg(to_jsonb(orders)||jsonb_build_object('outstanding_fcfa',greatest(0,net_amount_fcfa::numeric-declared_paid_fcfa::numeric)::text,'overpayment_fcfa',greatest(0,declared_paid_fcfa::numeric-net_amount_fcfa::numeric)::text)) from orders),'[]'::jsonb),'as_of',now()) into answer;
  return answer;
 end if;
 req:=(p->>'request_id')::uuid;if req is null then raise exception 'BOOTIK_TRADE_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(req::text||':trade-action',0));
 select * into old from bootik.bk_trade_action_receipts where id=req;
 if found then
  if (old.organization_id,old.app_id,old.actor,old.site,old.activity,old.payload) is distinct from (p_org,p_app,p_actor,p_site,p_activity,p) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
  return old.result;
 end if;
 if k='submit-batch' and u='retailer' then
  if jsonb_typeof(p->'lines') is distinct from 'array' or jsonb_array_length(p->'lines') not between 2 and 20 then raise exception 'BOOTIK_TRADE_INVALID';end if;
  if (select count(distinct x->>'exposure_id') from jsonb_array_elements(p->'lines') x)<>jsonb_array_length(p->'lines') then raise exception 'BOOTIK_TRADE_INVALID';end if;
  for cart_line in select value from jsonb_array_elements(p->'lines') loop
   child:=bootik.bk_network_trade(p_org,p_app,p_actor,p_site,p_activity,jsonb_build_object('kind','submit','activity_id',p_activity,'link_id',p->>'link_id','exposure_id',cart_line->>'exposure_id','balance_id',cart_line->>'balance_id','price_fcfa',cart_line->>'price_fcfa','quantity',cart_line->>'quantity','request_id',gen_random_uuid()));
   child_ids:=array_append(child_ids,(child->>'id')::uuid);
  end loop;
  insert into bootik.bk_trade_batches(id,trade_link_id,order_ids) values(req,(p->>'link_id')::uuid,child_ids);
  update bootik.bk_trade_fulfillment set batch_id=req where order_id=any(child_ids);
  answer:=jsonb_build_object('id',req,'state','waiting_supplier_approval','order_ids',to_jsonb(child_ids));
 elsif k in ('publish','hide','submit') then
  select * into l from bootik.bk_trade_links where id=(p->>'link_id')::uuid and app_id=p_app and status='active'
   and ((u='retailer' and buyer_organization_id=p_org and buyer_activity_id=p_activity) or (u='distributor' and seller_organization_id=p_org and seller_activity_id=p_activity)) for update;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select r.product_family_code into family from bootik.bk_profile_compatibility_rules r
   join bootik.bk_activities a on (a.id,a.organization_id,a.app_id)=(l.buyer_activity_id,l.buyer_organization_id,l.app_id)
   join bootik.bk_activities s on (s.id,s.organization_id,s.app_id)=(l.seller_activity_id,l.seller_organization_id,l.app_id)
   where r.id=l.compatibility_rule_id and r.active and not r.requires_manual_qualification and r.retailer_profile_code=a.profile_code and r.distributor_profile_code=s.profile_code and a.status='active' and s.status='active';
  if family is null or family not in ('dry_food','hygiene_cleaning','beauty_personal_care','agricultural_inputs') or not bootik.bk_has_entitlement(l.buyer_organization_id,p_app,'retailer') or not bootik.bk_has_entitlement(l.seller_organization_id,p_app,'distributor') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if k='publish' and u='distributor' then
   select * into b from bootik.bk_inventory_balances where id=(p->>'balance_id')::uuid and organization_id=p_org and app_id=p_app and activity_id=p_activity and location_id=p_site and lot_id is null;
   if not found or not bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,b.storage_location_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   select * into item from bootik.bk_catalog_items where id=b.item_id and status='active' and not is_serialized and nullif(btrim(barcode),'') is not null;
   if not found or not exists(select 1 from bootik.bk_item_units where item_id=item.id and unit_code=item.base_unit_code and to_base_factor=1) or p->>'price_fcfa' is null or p->>'price_fcfa' !~ '^[0-9]{1,12}$' then raise exception 'BOOTIK_TRADE_INVALID';end if;
   price:=(p->>'price_fcfa')::bigint;
   insert into bootik.bk_trade_catalog_exposure(app_id,trade_link_id,buyer_organization_id,buyer_activity_id,seller_organization_id,seller_activity_id,seller_item_id,agreed_unit_price_fcfa,status,published_at)
    values(p_app,l.id,l.buyer_organization_id,l.buyer_activity_id,l.seller_organization_id,l.seller_activity_id,b.item_id,price,'visible',now())
    on conflict(trade_link_id,seller_item_id) do update set agreed_unit_price_fcfa=excluded.agreed_unit_price_fcfa,status='visible',published_at=now(),updated_at=now() returning id into ident;
   insert into bootik.bk_trade_publication_balance values(ident,b.id) on conflict(exposure_id) do update set seller_balance=excluded.seller_balance;
   answer:=jsonb_build_object('id',ident,'state','visible');
  elsif k='hide' and u='distributor' then
   select x.* into e from bootik.bk_trade_catalog_exposure x join bootik.bk_trade_publication_balance pb on pb.exposure_id=x.id join bootik.bk_inventory_balances v on v.id=pb.seller_balance where x.id=(p->>'exposure_id')::uuid and x.trade_link_id=l.id and v.location_id=p_site and bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,v.storage_location_id) for update of x;
   if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   update bootik.bk_trade_catalog_exposure set status='hidden',updated_at=now() where id=e.id;answer:=jsonb_build_object('id',e.id,'state','hidden');
  elsif k='submit' and u='retailer' then
   select * into e from bootik.bk_trade_catalog_exposure where id=(p->>'exposure_id')::uuid and trade_link_id=l.id and status='visible' and agreed_unit_price_fcfa is not null for update;
   if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   if p->>'price_fcfa' is null or p->>'price_fcfa'<>e.agreed_unit_price_fcfa::text then raise exception 'BOOTIK_PRICE_CHANGED';end if;
   select v.* into sb from bootik.bk_trade_publication_balance pb join bootik.bk_inventory_balances v on v.id=pb.seller_balance where pb.exposure_id=e.id and v.organization_id=l.seller_organization_id and v.app_id=p_app and v.activity_id=l.seller_activity_id and v.item_id=e.seller_item_id and v.lot_id is null;
   if not found then raise exception 'BOOTIK_TRADE_INVALID';end if;
   select * into item from bootik.bk_catalog_items where id=sb.item_id and status='active' and not is_serialized and nullif(btrim(barcode),'') is not null;
   if not found then raise exception 'BOOTIK_TRADE_INVALID';end if;
   select * into b from bootik.bk_inventory_balances where id=(p->>'balance_id')::uuid and organization_id=p_org and app_id=p_app and activity_id=p_activity and location_id=p_site and lot_id is null;
   if not found or not bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,b.storage_location_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   select * into other_item from bootik.bk_catalog_items where id=b.item_id and status='active' and not is_serialized and barcode=item.barcode and base_unit_code=item.base_unit_code;
   if not found or not exists(select 1 from bootik.bk_item_units where item_id=b.item_id and unit_code=item.base_unit_code and to_base_factor=1) or not exists(select 1 from bootik.bk_item_units where item_id=sb.item_id and unit_code=item.base_unit_code and to_base_factor=1) then raise exception 'BOOTIK_ITEM_MAPPING_REQUIRED';end if;
   if p->>'quantity' is null or p->>'quantity' !~ '^[0-9]{1,9}([.][0-9]{1,6})?$' then raise exception 'BOOTIK_TRADE_INVALID';end if;
   q:=(p->>'quantity')::numeric;price:=e.agreed_unit_price_fcfa;
   if q<=0 or (lower(item.base_unit_code) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and q<>trunc(q)) or q*price<>round(q*price) or q*price>9007199254740991 then raise exception 'BOOTIK_TRADE_INVALID';end if;
   insert into bootik.bk_trade_orders(id,app_id,trade_link_id,buyer_organization_id,buyer_activity_id,seller_organization_id,seller_activity_id,idempotency_key,status)
    values(req,p_app,l.id,l.buyer_organization_id,l.buyer_activity_id,l.seller_organization_id,l.seller_activity_id,req::text,'waiting_supplier_approval');
   insert into bootik.bk_trade_order_lines(app_id,trade_order_id,trade_link_id,buyer_organization_id,buyer_activity_id,seller_organization_id,seller_activity_id,seller_item_id,requested_quantity,unit_code,proposed_unit_price_fcfa)
    values(p_app,req,l.id,l.buyer_organization_id,l.buyer_activity_id,l.seller_organization_id,l.seller_activity_id,item.id,q,item.base_unit_code,price) returning id into line;
   insert into bootik.bk_trade_fulfillment(order_id,line_id,buyer_site,seller_site,buyer_balance,seller_balance,item_name,quantity,unit_price_fcfa) values(req,line,p_site,sb.location_id,b.id,sb.id,item.display_name,q,price);
   answer:=jsonb_build_object('id',req,'state','waiting_supplier_approval');
  else raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 elsif k in ('approve','reject','ship','receive','counter','accept-counter','cancel','close-remainder','request-return','approve-return','reject-return','ship-return','receive-return','record-settlement') then
  select t.* into o from bootik.bk_trade_orders t join bootik.bk_trade_fulfillment z on z.order_id=t.id where t.id=(p->>'order_id')::uuid and t.app_id=p_app
   and ((u='retailer' and t.buyer_organization_id=p_org and t.buyer_activity_id=p_activity and z.buyer_site=p_site) or (u='distributor' and t.seller_organization_id=p_org and t.seller_activity_id=p_activity and z.seller_site=p_site)) for update of t;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select * into f from bootik.bk_trade_fulfillment where order_id=o.id for update;
  select * into b from bootik.bk_inventory_balances where id=case when u='retailer' then f.buyer_balance else f.seller_balance end and organization_id=p_org and app_id=p_app and activity_id=p_activity and location_id=p_site and lot_id is null for update;
  if not found or not bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,b.storage_location_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select * into item from bootik.bk_catalog_items where id=b.item_id and status='active' and not is_serialized;
  if not found or not exists(select 1 from bootik.bk_item_units where item_id=item.id and unit_code=item.base_unit_code and to_base_factor=1) or not exists(select 1 from bootik.bk_trade_order_lines where id=f.line_id and unit_code=item.base_unit_code) then raise exception 'BOOTIK_TRADE_INVALID';end if;
  if (k in ('approve','reject','ship','counter') and u<>'distributor') or (k in ('receive','accept-counter') and u<>'retailer') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if k='approve' and u='distributor' and o.status='waiting_supplier_approval' then
   if not exists(select 1 from bootik.bk_trade_links where id=o.trade_link_id and status='active') or not bootik.bk_has_entitlement(o.buyer_organization_id,p_app,'retailer') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   if b.quantity_on_hand-b.quantity_reserved-b.quantity_damaged<f.quantity then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
   update bootik.bk_inventory_balances set quantity_reserved=quantity_reserved+f.quantity,updated_at=clock_timestamp() where id=b.id;
   update bootik.bk_trade_order_lines set accepted_quantity=f.quantity,approved_unit_price_fcfa=f.unit_price_fcfa where id=f.line_id;
   update bootik.bk_trade_orders set supplier_approved_by=p_actor,supplier_approved_at=now(),status='confirmed',updated_at=now() where id=o.id;
   next_status:='confirmed';movement:='reservation';delta:=f.quantity;

  elsif k='counter' and u='distributor' and o.status='waiting_supplier_approval' then
   if not exists(select 1 from bootik.bk_trade_links where id=o.trade_link_id and status='active') or not bootik.bk_has_entitlement(o.buyer_organization_id,p_app,'retailer') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   if p->>'quantity' is null or p->>'quantity' !~ '^[0-9]{1,9}([.][0-9]{1,6})?$' or p->>'price_fcfa' is null or p->>'price_fcfa' !~ '^[0-9]{1,12}$' or length(btrim(coalesce(p->>'note',''))) not between 3 and 300 then raise exception 'BOOTIK_TRADE_INVALID';end if;
   q:=(p->>'quantity')::numeric;price:=(p->>'price_fcfa')::bigint;
   if q<=0 or q>f.quantity or (q=f.quantity and price=f.unit_price_fcfa) or (lower(item.base_unit_code) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and q<>trunc(q)) or q*price<>round(q*price) or q*price>9007199254740991 then raise exception 'BOOTIK_TRADE_INVALID';end if;
   update bootik.bk_trade_order_lines set accepted_quantity=q,approved_unit_price_fcfa=price,change_note=btrim(p->>'note') where id=f.line_id;
   update bootik.bk_trade_fulfillment set quantity=q,unit_price_fcfa=price where order_id=o.id returning * into f;
   update bootik.bk_trade_orders set terms_changed_by_supplier=true,supplier_approved_by=p_actor,supplier_approved_at=now(),status='waiting_buyer_confirmation',updated_at=now() where id=o.id;
   next_status:='waiting_buyer_confirmation';
  elsif k='accept-counter' and u='retailer' and o.status='waiting_buyer_confirmation' then
   -- Explicit acceptance of the exact displayed terms; no client-supplied seller identity.
   if p->>'quantity' is null or p->>'quantity' !~ '^[0-9]{1,9}([.][0-9]{1,6})?$' or p->>'price_fcfa' is null or p->>'price_fcfa' !~ '^[0-9]{1,12}$' then raise exception 'BOOTIK_TRADE_INVALID';end if;
   if (p->>'quantity')::numeric<>f.quantity or (p->>'price_fcfa')::bigint<>f.unit_price_fcfa then raise exception 'BOOTIK_PRICE_CHANGED';end if;
   if not exists(select 1 from bootik.bk_trade_links where id=o.trade_link_id and status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   perform bootik.bk_assert_business_scope(o.seller_organization_id,p_app,o.supplier_approved_by,f.seller_site,o.seller_activity_id,'partners');
   if not exists(select 1 from bootik.bk_members where organization_id=o.seller_organization_id and app_id=p_app and user_id=o.supplier_approved_by and role='promoteur' and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   select * into sb from bootik.bk_inventory_balances where id=f.seller_balance and organization_id=o.seller_organization_id and app_id=p_app and activity_id=o.seller_activity_id and location_id=f.seller_site and lot_id is null for update;
   if not found or not bootik.bk_resource_catalog(o.seller_organization_id,p_app,o.supplier_approved_by,f.seller_site,o.seller_activity_id,sb.storage_location_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   if not exists(select 1 from bootik.bk_catalog_items c join bootik.bk_item_units n on n.item_id=c.id and n.unit_code=c.base_unit_code and n.to_base_factor=1 where c.id=sb.item_id and c.status='active' and not c.is_serialized and c.barcode=item.barcode and c.base_unit_code=item.base_unit_code) then raise exception 'BOOTIK_TRADE_INVALID';end if;
   if sb.quantity_on_hand-sb.quantity_reserved-sb.quantity_damaged<f.quantity then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
   update bootik.bk_inventory_balances set quantity_reserved=quantity_reserved+f.quantity,updated_at=clock_timestamp() where id=sb.id;
   insert into bootik.bk_inventory_movements(app_id,organization_id,activity_id,location_id,item_id,movement_code,quantity_delta,unit_code,source_reference,idempotency_key,actor_user_id,reason)
    values(p_app,o.seller_organization_id,o.seller_activity_id,f.seller_site,sb.item_id,'reservation',f.quantity,item.base_unit_code,o.id::text,'b2b:'||req::text,o.supplier_approved_by,'Contre-offre acceptée par acheteur');
   update bootik.bk_trade_orders set buyer_confirmed_by=p_actor,buyer_confirmed_at=now(),status='confirmed',updated_at=now() where id=o.id;
   next_status:='confirmed';
  elsif k='cancel' and (o.status in ('waiting_supplier_approval','waiting_buyer_confirmation') or (u='distributor' and o.status='confirmed' and f.shipped=0)) then
   if length(btrim(coalesce(p->>'note',''))) not between 3 and 300 then raise exception 'BOOTIK_TRADE_INVALID';end if;
   if o.status='confirmed' then
    if b.quantity_reserved<f.quantity then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
    update bootik.bk_inventory_balances set quantity_reserved=quantity_reserved-f.quantity,updated_at=clock_timestamp() where id=b.id;
    movement:='release';delta:=-f.quantity;
   end if;
   update bootik.bk_trade_orders set status='cancelled',updated_at=now() where id=o.id;
   next_status:='cancelled';

  elsif k='close-remainder' and u='distributor' and o.status in ('partially_shipped','partially_delivered') and f.shipped>0 and f.shipped+f.cancelled_quantity<f.quantity then
   why:=btrim(coalesce(p->>'note',''));if length(why) not between 3 and 300 then raise exception 'BOOTIK_TRADE_INVALID';end if;
   q:=f.quantity-f.shipped-f.cancelled_quantity;
   if b.quantity_reserved<q then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
   update bootik.bk_inventory_balances set quantity_reserved=quantity_reserved-q,updated_at=clock_timestamp() where id=b.id;
   update bootik.bk_trade_fulfillment set cancelled_quantity=cancelled_quantity+q where order_id=o.id returning * into f;
   next_status:=case when f.received=f.shipped then 'delivered' when f.received>0 then 'partially_delivered' else 'shipped' end;
   update bootik.bk_trade_orders set status=next_status,updated_at=now() where id=o.id;
   movement:='release';delta:=-q;
  elsif k='request-return' and u='retailer' and o.status='delivered' then
   why:=btrim(coalesce(p->>'note',''));if length(why) not between 3 and 300 or p->>'quantity' is null or p->>'quantity' !~ '^[0-9]{1,9}([.][0-9]{1,6})?$' then raise exception 'BOOTIK_TRADE_INVALID';end if;
   q:=(p->>'quantity')::numeric;select coalesce(sum(quantity),0) into returned_qty from bootik.bk_trade_returns where order_id=o.id and status<>'rejected';
   if q<=0 or returned_qty+q>f.received or q*f.unit_price_fcfa<>round(q*f.unit_price_fcfa) or (lower(item.base_unit_code) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and q<>trunc(q)) then raise exception 'BOOTIK_TRADE_INVALID';end if;
   insert into bootik.bk_trade_returns(id,order_id,quantity,reason,status,requester) values(req,o.id,q,why,'requested',p_actor);next_status:='return_requested';
  elsif k in ('approve-return','reject-return','ship-return','receive-return') then
   select * into rt from bootik.bk_trade_returns where id=(p->>'return_id')::uuid and order_id=o.id for update;
   if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   if u='distributor' and k in ('approve-return','reject-return') and rt.status='requested' then
    update bootik.bk_trade_returns set status=case when k='approve-return' then 'approved' else 'rejected' end,decided_by=p_actor where id=rt.id;next_status:=case when k='approve-return' then 'return_approved' else 'return_rejected' end;
   elsif k='ship-return' and u='retailer' and rt.status='approved' then
    if b.quantity_on_hand-b.quantity_reserved-b.quantity_damaged<rt.quantity then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
    update bootik.bk_inventory_balances set quantity_on_hand=quantity_on_hand-rt.quantity,updated_at=clock_timestamp() where id=b.id;
    update bootik.bk_trade_returns set status='shipped',shipped_by=p_actor where id=rt.id;movement:='supplier_return';delta:=-rt.quantity;next_status:='return_shipped';
   elsif k='receive-return' and u='distributor' and rt.status='shipped' then
    update bootik.bk_inventory_balances set quantity_on_hand=quantity_on_hand+rt.quantity,quantity_damaged=quantity_damaged+rt.quantity,unit_cost_fcfa=null,updated_at=clock_timestamp() where id=b.id;
    update bootik.bk_trade_returns set status='received',received_by=p_actor,received_at=now() where id=rt.id;movement:='customer_return';delta:=rt.quantity;next_status:='return_received';
   else raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  elsif k='record-settlement' and u='distributor' and o.status='delivered' then
   if p->>'amount_fcfa' is null or p->>'amount_fcfa' !~ '^[0-9]{1,15}$' or p->>'method' is null or p->>'method' not in ('cash','bank','mobile_money') or length(btrim(coalesce(p->>'reference',''))) not between 3 and 100 then raise exception 'BOOTIK_TRADE_INVALID';end if;
   select coalesce(sum(quantity),0) into returned_qty from bootik.bk_trade_returns where order_id=o.id and status='received';
   select coalesce(sum(amount_fcfa),0) into paid from bootik.bk_trade_settlements where order_id=o.id;
   due:=(f.received-returned_qty)*f.unit_price_fcfa-paid;price:=(p->>'amount_fcfa')::bigint;
   if price<=0 or price>due then raise exception 'BOOTIK_TRADE_INVALID';end if;
   insert into bootik.bk_trade_settlements(id,order_id,amount_fcfa,method,reference,actor) values(req,o.id,price,p->>'method',btrim(p->>'reference'),p_actor);next_status:='settlement_recorded';
  elsif k='reject' and u='distributor' and o.status='waiting_supplier_approval' then
   next_status:='supplier_rejected';update bootik.bk_trade_orders set status=next_status,updated_at=now() where id=o.id;
  elsif k in ('ship','receive') and o.status in ('confirmed','partially_shipped','shipped','partially_delivered') then
   if p->>'quantity' is null or p->>'quantity' !~ '^[0-9]{1,9}([.][0-9]{1,6})?$' then raise exception 'BOOTIK_TRADE_INVALID';end if;
   q:=(p->>'quantity')::numeric;
   if q<=0 or q*f.unit_price_fcfa<>round(q*f.unit_price_fcfa) or (lower(item.base_unit_code) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and q<>trunc(q)) then raise exception 'BOOTIK_TRADE_INVALID';end if;
   if k='ship' and u='distributor' then
    if f.shipped+q>f.quantity-f.cancelled_quantity or b.quantity_reserved<q or b.quantity_on_hand-b.quantity_damaged<q then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
    update bootik.bk_inventory_balances set quantity_reserved=quantity_reserved-q,quantity_on_hand=quantity_on_hand-q,updated_at=clock_timestamp() where id=b.id;
    update bootik.bk_trade_fulfillment set shipped=shipped+q where order_id=o.id returning * into f;
    movement:='transfer_out';delta:=-q;
   elsif k='receive' and u='retailer' then
    if f.received+q>f.shipped then raise exception 'BOOTIK_TRADE_OVERRECEIPT';end if;
    update bootik.bk_inventory_balances set unit_cost_fcfa=case when quantity_on_hand>0 and unit_cost_fcfa is null then null else round((quantity_on_hand*coalesce(unit_cost_fcfa,0)+q*f.unit_price_fcfa)/(quantity_on_hand+q),6) end,quantity_on_hand=quantity_on_hand+q,updated_at=clock_timestamp() where id=b.id;
    update bootik.bk_trade_fulfillment set received=received+q where order_id=o.id returning * into f;
    movement:='purchase_receipt';delta:=q;
   else raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   next_status:=case when f.received=f.quantity-f.cancelled_quantity then 'delivered' when f.received>0 then 'partially_delivered' when f.shipped=f.quantity-f.cancelled_quantity then 'shipped' else 'partially_shipped' end;
   update bootik.bk_trade_orders set status=next_status,updated_at=now() where id=o.id;
  else raise exception 'BOOTIK_TRADE_INVALID';end if;
  if movement is not null then
   insert into bootik.bk_inventory_movements(app_id,organization_id,activity_id,location_id,item_id,movement_code,quantity_delta,unit_code,source_reference,idempotency_key,actor_user_id,reason)
    values(p_app,p_org,p_activity,p_site,b.item_id,movement,delta,item.base_unit_code,o.id::text,'b2b:'||req::text,p_actor,case when k in ('cancel','close-remainder') then btrim(p->>'note') when k in ('ship-return','receive-return') then rt.reason else 'Commande réseau B2B' end);
  end if;
  answer:=jsonb_build_object('id',o.id,'state',next_status,'shipped',f.shipped::text,'received',f.received::text);
 else raise exception 'BOOTIK_TRADE_INVALID';end if;
 insert into bootik.bk_trade_action_receipts(id,organization_id,app_id,actor,site,activity,payload,result) values(req,p_org,p_app,p_actor,p_site,p_activity,p,answer);
 return answer;
end $bk_trade$;
revoke all on function bootik.bk_network_trade(uuid,uuid,uuid,uuid,uuid,jsonb) from public,anon,authenticated,service_role;


-- F02/P2: physical return of empty containers. No sale, monetary credit, deposit refund
-- or implicit ownership transfer. Explicit bilateral acceptance; stock stays in transit
-- until the receiving promoter acknowledges it. Reuse the existing B2B scope/receipt ledger.
create table bootik.bk_consignment_returns(
 id uuid primary key,link_id uuid not null references bootik.bk_trade_links(id),
 source_site uuid not null,source_balance uuid not null references bootik.bk_inventory_balances(id),
 destination_site uuid,destination_balance uuid references bootik.bk_inventory_balances(id),
 identity jsonb not null,quantity bigint not null check(quantity between 1 and 1000000000),
 shipped bigint not null default 0,received bigint not null default 0,damaged bigint not null default 0,
 state text not null check(state in ('requested','accepted','in_transit','received','cancelled')),
 created_at timestamptz not null default clock_timestamp(),
 check(damaged>=0 and damaged<=received and received>=0 and received<=shipped and shipped<=quantity),
 check((destination_site is null)=(destination_balance is null))
);
alter table bootik.bk_consignment_returns enable row level security;
alter table bootik.bk_consignment_returns force row level security;
revoke all on bootik.bk_consignment_returns from public,anon,authenticated,service_role;
-- Require explicit stable physical identity on both catalogs; never infer from name/barcode.
create function bootik.bk_empty_container_identity(p_item uuid,p_family text)
returns jsonb language sql stable security invoker set search_path=pg_catalog,bootik as $identity$
 select jsonb_build_object('family',p_family,'brand',btrim(attributes->>'marque'),
 'capacity',btrim(case when p_family='gas_cylinders' then attributes->>'capacite' else attributes->>'contenance' end),
 'owner',btrim(attributes->>'proprietaire'),'packaging',btrim(case when p_family='gas_cylinders' then 'bouteille' else attributes->>'type_contenant' end),
 'unit',base_unit_code,'state','empty')
 from bootik.bk_catalog_items
 where id=p_item and status='active' and not is_serialized
 and p_family in ('gas_cylinders','beverages')
 and lower(btrim(case when p_family='gas_cylinders' then attributes->>'etat_bouteille' else attributes->>'etat_contenant' end)) in ('vide','empty')
 and length(btrim(attributes->>'marque')) between 1 and 160
 and length(btrim(attributes->>'proprietaire')) between 1 and 160
 and length(btrim(case when p_family='gas_cylinders' then attributes->>'capacite' else attributes->>'contenance' end)) between 1 and 160
 and (p_family='gas_cylinders' or length(btrim(attributes->>'type_contenant')) between 1 and 160)
 and lower(base_unit_code) in ('unit','unite','unité','piece','pièce','bouteille','casier')
 and exists(select 1 from bootik.bk_item_units n where n.item_id=p_item and n.unit_code=base_unit_code and n.to_base_factor=1)
$identity$;
revoke all on function bootik.bk_empty_container_identity(uuid,text) from public,anon,authenticated,service_role;
create function bootik.bk_consignment_return(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p jsonb)
returns jsonb language plpgsql security definer set search_path=pg_catalog,bootik as $consign$
declare u text;k text:=p->>'kind';req uuid;l bootik.bk_trade_links%rowtype;t bootik.bk_consignment_returns%rowtype;
 old bootik.bk_trade_action_receipts%rowtype;b bootik.bk_inventory_balances%rowtype;
 family text;physical jsonb;q bigint;bad bigint:=0;answer jsonb;movement text;delta numeric;
begin
 u:=bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and role='promoteur' and active)
 or not bootik.bk_has_capability(p_org,p_app,u,'stock') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if k='consign-list' then
  return jsonb_build_object('universe',u,
   'links',coalesce((select jsonb_agg(to_jsonb(x)) from (
    select ln.id,r.product_family_code as family,case when u='retailer' then s.display_name else a.display_name end as partner_name
    from bootik.bk_trade_links ln join bootik.bk_profile_compatibility_rules r on r.id=ln.compatibility_rule_id
    join bootik.bk_activities a on (a.id,a.organization_id,a.app_id)=(ln.buyer_activity_id,ln.buyer_organization_id,ln.app_id)
    join bootik.bk_activities s on (s.id,s.organization_id,s.app_id)=(ln.seller_activity_id,ln.seller_organization_id,ln.app_id)
    where ln.app_id=p_app and ln.status='active' and r.active and not r.requires_manual_qualification
    and r.retailer_profile_code=a.profile_code and r.distributor_profile_code=s.profile_code and a.status='active' and s.status='active'
    and r.product_family_code in ('gas_cylinders','beverages')
    and ((u='retailer' and ln.buyer_organization_id=p_org and ln.buyer_activity_id=p_activity) or (u='distributor' and ln.seller_organization_id=p_org and ln.seller_activity_id=p_activity))
    and bootik.bk_has_entitlement(ln.buyer_organization_id,p_app,'retailer') and bootik.bk_has_entitlement(ln.seller_organization_id,p_app,'distributor')
    order by ln.id limit 100) x),'[]'::jsonb),
   'balances',coalesce((select jsonb_agg(to_jsonb(x)) from (
    select v.id as balance_id,c.display_name,ident.physical as identity,
    greatest(0,v.quantity_on_hand-v.quantity_reserved-v.quantity_damaged)::text as available
    from bootik.bk_inventory_balances v join bootik.bk_catalog_items c on (c.id,c.organization_id,c.app_id,c.activity_id)=(v.item_id,v.organization_id,v.app_id,v.activity_id)
    cross join (values ('gas_cylinders'),('beverages')) as fam(code)
    cross join lateral (select bootik.bk_empty_container_identity(c.id,fam.code) as physical) ident
    where v.organization_id=p_org and v.app_id=p_app and v.activity_id=p_activity and v.location_id=p_site and v.lot_id is null
    and ident.physical is not null and bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,v.storage_location_id)
    order by c.display_name,v.id,fam.code limit 200) x),'[]'::jsonb),
   'returns',coalesce((select jsonb_agg(to_jsonb(x)) from (
   select cr.id,cr.link_id,cr.identity,cr.quantity,cr.shipped,cr.received,cr.damaged,cr.state,cr.created_at
   from bootik.bk_consignment_returns cr join bootik.bk_trade_links ln on ln.id=cr.link_id
   where ln.app_id=p_app and (
    (u='retailer' and ln.buyer_organization_id=p_org and ln.buyer_activity_id=p_activity and cr.source_site=p_site
     and exists(select 1 from bootik.bk_inventory_balances v where v.id=cr.source_balance and bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,v.storage_location_id)))
    or (u='distributor' and ln.seller_organization_id=p_org and ln.seller_activity_id=p_activity
     and ((cr.destination_site is null and cr.state='requested' and ln.status='active')
      or (cr.destination_site=p_site and exists(select 1 from bootik.bk_inventory_balances v where v.id=cr.destination_balance and bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,v.storage_location_id))))))
   order by cr.created_at desc,cr.id limit 200) x),'[]'::jsonb));
 end if;
 req:=(p->>'request_id')::uuid;if req is null then raise exception 'BOOTIK_CONSIGN_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(req::text||':trade-action',0));
 -- Read-only recovery: bind receipt to the authenticated actor and exact site/activity.
 -- Never reveal existence of another tenant's receipt, or a non-consignment action.
 if k='consign-receipt' then
  select * into old from bootik.bk_trade_action_receipts where id=req
   and (organization_id,app_id,actor,site,activity)=(p_org,p_app,p_actor,p_site,p_activity)
   and payload->>'kind' in ('consign-request','consign-accept','consign-ship','consign-receive','consign-cancel');
  if not found then return jsonb_build_object('request_id',req,'confirmed',false);end if;
  return jsonb_build_object('request_id',req,'confirmed',true,'receipt',old.result);
 end if;
 select * into old from bootik.bk_trade_action_receipts where id=req;
 if found then
  if (old.organization_id,old.app_id,old.actor,old.site,old.activity,old.payload) is distinct from (p_org,p_app,p_actor,p_site,p_activity,p) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
  return old.result;
 end if;
 if k='consign-request' and u='retailer' then
  select * into l from bootik.bk_trade_links where id=(p->>'link_id')::uuid and app_id=p_app and buyer_organization_id=p_org and buyer_activity_id=p_activity and status='active' for update;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 else
  select x.* into t from bootik.bk_consignment_returns x join bootik.bk_trade_links v on v.id=x.link_id
   where x.id=(p->>'return_id')::uuid and v.app_id=p_app and ((u='retailer' and v.buyer_organization_id=p_org and v.buyer_activity_id=p_activity and x.source_site=p_site)
   or (u='distributor' and v.seller_organization_id=p_org and v.seller_activity_id=p_activity and (x.destination_site=p_site or (x.destination_site is null and k='consign-accept')))) for update of x;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select * into l from bootik.bk_trade_links where id=t.link_id;
 end if;
 select r.product_family_code into family from bootik.bk_profile_compatibility_rules r join bootik.bk_activities a on a.id=l.buyer_activity_id and a.organization_id=l.buyer_organization_id and a.app_id=p_app
 join bootik.bk_activities s on s.id=l.seller_activity_id and s.organization_id=l.seller_organization_id and s.app_id=p_app
 where r.id=l.compatibility_rule_id and r.active and not r.requires_manual_qualification and r.retailer_profile_code=a.profile_code and r.distributor_profile_code=s.profile_code and a.status='active' and s.status='active';
 if family is null or family not in ('gas_cylinders','beverages') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if k in ('consign-request','consign-accept') and (l.status<>'active' or not bootik.bk_has_entitlement(l.buyer_organization_id,p_app,'retailer') or not bootik.bk_has_entitlement(l.seller_organization_id,p_app,'distributor')) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if k in ('consign-request','consign-ship','consign-receive') then
  if coalesce(p->>'quantity','') !~ '^[0-9]{1,10}$' then raise exception 'BOOTIK_CONSIGN_INVALID';end if;
  q:=(p->>'quantity')::bigint;if q<1 or q>1000000000 then raise exception 'BOOTIK_CONSIGN_INVALID';end if;
 end if;
 if k='consign-receive' then
  if coalesce(p->>'damaged_quantity','0') !~ '^[0-9]{1,10}$' then raise exception 'BOOTIK_CONSIGN_INVALID';end if;
  bad:=coalesce(p->>'damaged_quantity','0')::bigint;if bad>q then raise exception 'BOOTIK_CONSIGN_INVALID';end if;
 end if;
 select * into b from bootik.bk_inventory_balances where id=case when k in ('consign-request','consign-accept') then (p->>'balance_id')::uuid when u='retailer' then t.source_balance else t.destination_balance end
 and organization_id=p_org and app_id=p_app and activity_id=p_activity and location_id=p_site and lot_id is null for update;
 if not found or not bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,b.storage_location_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 physical:=bootik.bk_empty_container_identity(b.item_id,family);
 if physical is null or (k<>'consign-request' and physical is distinct from t.identity) then raise exception 'BOOTIK_CONSIGN_MAPPING_REQUIRED';end if;
 if k='consign-request' and u='retailer' then
  if b.quantity_on_hand-b.quantity_reserved-b.quantity_damaged<q then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
  insert into bootik.bk_consignment_returns(id,link_id,source_site,source_balance,identity,quantity,state) values(req,l.id,p_site,b.id,physical,q,'requested') returning * into t;
 elsif k='consign-accept' and u='distributor' and t.state='requested' then
  update bootik.bk_consignment_returns set destination_site=p_site,destination_balance=b.id,state='accepted' where id=t.id returning * into t;
 elsif k='consign-cancel' and u='retailer' and t.state in ('requested','accepted') and t.shipped=0 then
  update bootik.bk_consignment_returns set state='cancelled' where id=t.id returning * into t;
 elsif k='consign-ship' and u='retailer' and t.state in ('accepted','in_transit') then
  if t.shipped+q>t.quantity or b.quantity_on_hand-b.quantity_reserved-b.quantity_damaged<q then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
  update bootik.bk_inventory_balances set quantity_on_hand=quantity_on_hand-q,updated_at=clock_timestamp() where id=b.id;
  update bootik.bk_consignment_returns set shipped=shipped+q,state='in_transit' where id=t.id returning * into t;movement:='transfer_out';delta:=-q;
 elsif k='consign-receive' and u='distributor' and t.state='in_transit' then
  if t.received+q>t.shipped then raise exception 'BOOTIK_CONSIGN_OVERRECEIPT';end if;
  -- No monetary valuation agreed. Never invalidate a previously known stock value.
  if b.quantity_on_hand>0 and b.unit_cost_fcfa is not null then raise exception 'BOOTIK_CONSIGN_VALUATION_REVIEW_REQUIRED';end if;
  update bootik.bk_inventory_balances set quantity_on_hand=quantity_on_hand+q,quantity_damaged=quantity_damaged+bad,unit_cost_fcfa=null,updated_at=clock_timestamp() where id=b.id;
  update bootik.bk_consignment_returns set received=received+q,damaged=damaged+bad,state=case when received+q=quantity then 'received' else 'in_transit' end where id=t.id returning * into t;movement:='transfer_in';delta:=q;
 else raise exception 'BOOTIK_CONSIGN_INVALID';end if;
 if movement is not null then
  insert into bootik.bk_inventory_movements(app_id,organization_id,activity_id,location_id,item_id,movement_code,quantity_delta,unit_code,source_reference,idempotency_key,actor_user_id,reason)
  values(p_app,p_org,p_activity,p_site,b.item_id,movement,delta,physical->>'unit',t.id::text,'consign:'||req::text,p_actor,'Retour physique de contenants vides');
 end if;
 answer:=jsonb_build_object('id',t.id,'state',t.state,'quantity',t.quantity,'shipped',t.shipped,'received',t.received,'damaged',t.damaged,'in_transit',t.shipped-t.received,'financial_effect',false);
 insert into bootik.bk_trade_action_receipts(id,organization_id,app_id,actor,site,activity,payload,result) values(req,p_org,p_app,p_actor,p_site,p_activity,p,answer);
 return answer;
end $consign$;
revoke all on function bootik.bk_consignment_return(uuid,uuid,uuid,uuid,uuid,jsonb) from public,anon,authenticated,service_role;
grant execute on function bootik.bk_network_links(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;
grant execute on function bootik.bk_network_invitation(uuid,uuid,uuid,uuid,uuid,jsonb) to bootik_runtime;
grant execute on function bootik.bk_network_trade(uuid,uuid,uuid,uuid,uuid,jsonb) to bootik_runtime;
grant execute on function bootik.bk_consignment_return(uuid,uuid,uuid,uuid,uuid,jsonb) to bootik_runtime;
do $check$
declare n text; r text; o oid;
begin
 foreach n in array array['bk_network_invitations','bk_trade_publication_balance','bk_trade_fulfillment','bk_trade_action_receipts','bk_trade_batches','bk_trade_returns','bk_trade_settlements','bk_consignment_returns'] loop
  o:=to_regclass('bootik.'||n);
  if not exists(select 1 from pg_class where oid=o and relrowsecurity and relforcerowsecurity) then raise exception 'BOOTIK_NETWORK_RLS_MISSING: %',n;end if;
  foreach r in array array['anon','authenticated','service_role','bootik_runtime'] loop
   if has_table_privilege(r,o,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER') or has_any_column_privilege(r,o,'SELECT,INSERT,UPDATE,REFERENCES') then raise exception 'BOOTIK_NETWORK_TABLE_EXPOSED: %',n;end if;
  end loop;
 end loop;
 foreach n in array array['bk_network_links(uuid,uuid,uuid,uuid,uuid)','bk_network_invitation(uuid,uuid,uuid,uuid,uuid,jsonb)','bk_network_trade(uuid,uuid,uuid,uuid,uuid,jsonb)','bk_consignment_return(uuid,uuid,uuid,uuid,uuid,jsonb)'] loop
  o:=to_regprocedure('bootik.'||n);
  if not exists(select 1 from pg_proc where oid=o and prosecdef and exists(select 1 from unnest(proconfig) v where replace(v,' ','')='search_path=pg_catalog,bootik')) then raise exception 'BOOTIK_NETWORK_FUNCTION_CONFIG: %',n;end if;
  foreach r in array array['anon','authenticated','service_role','bootik_runtime','bootik_security_runtime','bootik_provision_runtime','bootik_payment_runtime','bootik_refund_runtime'] loop
   if has_function_privilege(r,o,'EXECUTE') is distinct from (r='bootik_runtime') then raise exception 'BOOTIK_NETWORK_FUNCTION_EXPOSED: %',n;end if;
  end loop;
 end loop;
end $check$;

-- BOOTIK F01/P2: incremental candidate; not authorized or applied to production.
-- Exact old body verified read-only against hosted schema 08/12/2026.
-- No data rewrite, DROP, new grants or schema recreation.

set local lock_timeout='5s';
set local statement_timeout='30s';
do $guard$
declare p record;
begin
 select f.* into strict p from pg_proc f where f.oid=to_regprocedure('bootik.bk_apply_stock_import(uuid,uuid,uuid,uuid,uuid,uuid,jsonb)');
 if p.prosecdef or p.prorettype<>'jsonb'::regtype or not coalesce('search_path=pg_catalog, bootik'=any(p.proconfig),false)
 or not has_function_privilege('bootik_runtime',p.oid,'EXECUTE')
 or has_function_privilege('anon',p.oid,'EXECUTE')
 or has_function_privilege('authenticated',p.oid,'EXECUTE')
 or has_function_privilege('service_role',p.oid,'EXECUTE')
 then raise exception 'BOOTIK_IMPORT_SECURITY_DRIFT';end if;
 if btrim(p.prosrc,E'\n\r \t') not in (btrim($oldbody$
declare previous bootik.bk_stock_imports%rowtype;j jsonb;item uuid;balance uuid;version text;qty numeric;report jsonb:='[]'::jsonb;u text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,p_activity) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select a.universe_code into u from bootik.bk_activities a join bootik.bk_activity_locations al on (al.activity_id,al.organization_id,al.app_id)=(a.id,a.organization_id,a.app_id) where a.id=p_activity and a.organization_id=p_org and a.app_id=p_app and a.status='active' and al.location_id=p_site;
 if not found or not bootik.bk_has_entitlement(p_org,p_app,u) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_batch is null or jsonb_typeof(p_rows) is distinct from 'array' or jsonb_array_length(p_rows) not between 1 and 30 then raise exception 'BOOTIK_IMPORT_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':import:'||p_batch::text,0));
 select * into previous from bootik.bk_stock_imports where id=p_batch and organization_id=p_org and app_id=p_app;
 if found then
  if (previous.actor,previous.location_id,previous.activity_id,previous.rows) is distinct from (p_actor,p_site,p_activity,p_rows) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
  return previous.result;
 end if;
 for j in select value from jsonb_array_elements(p_rows) loop
  qty:=(j->>'quantity')::numeric;
  if j->>'status' is distinct from 'create' or qty is null or qty<0 or qty>1000000000 or qty<>round(qty,6) then raise exception 'BOOTIK_IMPORT_INVALID';end if;
  item:=bootik.bk_create_master(p_org,p_app,p_actor,p_site,p_activity,gen_random_uuid(),'item',j->'data');
  select id,updated_at::text into balance,version from bootik.bk_inventory_balances where item_id=item and organization_id=p_org and app_id=p_app and location_id=p_site;
  if not found then raise exception 'BOOTIK_IMPORT_INVALID';end if;
  if qty>0 then perform bootik.bk_record_stock_event(p_org,p_app,p_actor,p_site,balance,gen_random_uuid(),'opening',qty,version,'Import initial '||p_batch::text);end if;
  report:=report||jsonb_build_array(jsonb_build_object('row',j->'row','item_id',item,'balance_id',balance,'quantity',qty));
 end loop;
 insert into bootik.bk_stock_imports(id,organization_id,app_id,actor,location_id,activity_id,rows,result) values(p_batch,p_org,p_app,p_actor,p_site,p_activity,p_rows,report);
 return report;
end $oldbody$,E'\n\r \t'),btrim($newbody$
declare previous bootik.bk_stock_imports%rowtype;j jsonb;item uuid;balance uuid;version text;qty numeric;opening_value bigint;report jsonb:='[]'::jsonb;u text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,p_activity) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select a.universe_code into u from bootik.bk_activities a join bootik.bk_activity_locations al on (al.activity_id,al.organization_id,al.app_id)=(a.id,a.organization_id,a.app_id) where a.id=p_activity and a.organization_id=p_org and a.app_id=p_app and a.status='active' and al.location_id=p_site;
 if not found or not bootik.bk_has_entitlement(p_org,p_app,u) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_batch is null or jsonb_typeof(p_rows) is distinct from 'array' or jsonb_array_length(p_rows) not between 1 and 30 then raise exception 'BOOTIK_IMPORT_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':import:'||p_batch::text,0));
 select * into previous from bootik.bk_stock_imports where id=p_batch and organization_id=p_org and app_id=p_app;
 if found then
  if (previous.actor,previous.location_id,previous.activity_id,previous.rows) is distinct from (p_actor,p_site,p_activity,p_rows) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
  return previous.result;
 end if;
 for j in select value from jsonb_array_elements(p_rows) loop
  qty:=(j->>'quantity')::numeric;
  if j->>'status' is distinct from 'create' or qty is null or qty<0 or qty>1000000000 or qty<>round(qty,6) then raise exception 'BOOTIK_IMPORT_INVALID';end if;
  opening_value:=null;
  if j ? 'opening_value_fcfa' then
   if jsonb_typeof(j->'opening_value_fcfa') is distinct from 'number' or coalesce(j->>'opening_value_fcfa','') !~ '^[0-9]{1,16}$' or qty<=0 then raise exception 'BOOTIK_IMPORT_INVALID';end if;
   opening_value:=(j->>'opening_value_fcfa')::bigint;
   if opening_value>9007199254740991 then raise exception 'BOOTIK_IMPORT_INVALID';end if;
  end if;
  item:=bootik.bk_create_master(p_org,p_app,p_actor,p_site,p_activity,gen_random_uuid(),'item',j->'data');
  select id,updated_at::text into balance,version from bootik.bk_inventory_balances where item_id=item and organization_id=p_org and app_id=p_app and location_id=p_site;
  if not found then raise exception 'BOOTIK_IMPORT_INVALID';end if;
  if qty>0 then perform bootik.bk_record_stock_event(p_org,p_app,p_actor,p_site,balance,gen_random_uuid(),'opening',qty,version,'Import initial '||p_batch::text,opening_value);end if;
  report:=report||jsonb_build_array(jsonb_build_object('row',j->'row','item_id',item,'balance_id',balance,'quantity',qty));
 end loop;
 insert into bootik.bk_stock_imports(id,organization_id,app_id,actor,location_id,activity_id,rows,result) values(p_batch,p_org,p_app,p_actor,p_site,p_activity,p_rows,report);
 return report;
end $newbody$,E'\n\r \t'))
 then raise exception 'BOOTIK_IMPORT_SOURCE_DRIFT';end if;
 if to_regprocedure('bootik.bk_record_stock_event(uuid,uuid,uuid,uuid,uuid,uuid,text,numeric,text,text,bigint)') is null then raise exception 'BOOTIK_IMPORT_DEPENDENCY_MISSING';end if;
end $guard$;
create or replace function bootik.bk_apply_stock_import(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_batch uuid,p_rows jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare previous bootik.bk_stock_imports%rowtype;j jsonb;item uuid;balance uuid;version text;qty numeric;opening_value bigint;report jsonb:='[]'::jsonb;u text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,p_activity) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select a.universe_code into u from bootik.bk_activities a join bootik.bk_activity_locations al on (al.activity_id,al.organization_id,al.app_id)=(a.id,a.organization_id,a.app_id) where a.id=p_activity and a.organization_id=p_org and a.app_id=p_app and a.status='active' and al.location_id=p_site;
 if not found or not bootik.bk_has_entitlement(p_org,p_app,u) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_batch is null or jsonb_typeof(p_rows) is distinct from 'array' or jsonb_array_length(p_rows) not between 1 and 30 then raise exception 'BOOTIK_IMPORT_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':import:'||p_batch::text,0));
 select * into previous from bootik.bk_stock_imports where id=p_batch and organization_id=p_org and app_id=p_app;
 if found then
  if (previous.actor,previous.location_id,previous.activity_id,previous.rows) is distinct from (p_actor,p_site,p_activity,p_rows) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
  return previous.result;
 end if;
 for j in select value from jsonb_array_elements(p_rows) loop
  qty:=(j->>'quantity')::numeric;
  if j->>'status' is distinct from 'create' or qty is null or qty<0 or qty>1000000000 or qty<>round(qty,6) then raise exception 'BOOTIK_IMPORT_INVALID';end if;
  opening_value:=null;
  if j ? 'opening_value_fcfa' then
   if jsonb_typeof(j->'opening_value_fcfa') is distinct from 'number' or coalesce(j->>'opening_value_fcfa','') !~ '^[0-9]{1,16}$' or qty<=0 then raise exception 'BOOTIK_IMPORT_INVALID';end if;
   opening_value:=(j->>'opening_value_fcfa')::bigint;
   if opening_value>9007199254740991 then raise exception 'BOOTIK_IMPORT_INVALID';end if;
  end if;
  item:=bootik.bk_create_master(p_org,p_app,p_actor,p_site,p_activity,gen_random_uuid(),'item',j->'data');
  select id,updated_at::text into balance,version from bootik.bk_inventory_balances where item_id=item and organization_id=p_org and app_id=p_app and location_id=p_site;
  if not found then raise exception 'BOOTIK_IMPORT_INVALID';end if;
  if qty>0 then perform bootik.bk_record_stock_event(p_org,p_app,p_actor,p_site,balance,gen_random_uuid(),'opening',qty,version,'Import initial '||p_batch::text,opening_value);end if;
  report:=report||jsonb_build_array(jsonb_build_object('row',j->'row','item_id',item,'balance_id',balance,'quantity',qty));
 end loop;
 insert into bootik.bk_stock_imports(id,organization_id,app_id,actor,location_id,activity_id,rows,result) values(p_batch,p_org,p_app,p_actor,p_site,p_activity,p_rows,report);
 return report;
end $$;
-- CREATE OR REPLACE retains object identity, owner and ACL; no grants are modified.

set local lock_timeout='5s';
set local statement_timeout='60s';
lock table bootik.bk_credentials,bootik.bk_password_controls in share row exclusive mode;
do $guard$
begin
 if to_regclass('bootik.bk_retired_identifiers') is not null or to_regclass('bootik.bk_credentials_identifier_ci') is not null or exists(select 1 from information_schema.columns where table_schema='bootik' and table_name='bk_password_controls' and column_name in ('activation_expires_at','activation_attempts','activation_used_at')) or exists(select 1 from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='bootik' and p.proname in ('bk_clear_activation_on_rotation','bk_reserve_activation_attempt','bk_guard_identifier','bk_complete_setup','bk_complete_recovery_v2')) then raise exception 'BOOTIK_IDENTITY_ALREADY_OR_PARTIALLY_INSTALLED'; end if;
 if exists(select 1 from bootik.bk_credentials group by lower(identifier) having count(*)>1) then raise exception 'BOOTIK_IDENTITY_DUPLICATES_REQUIRE_RECONCILIATION'; end if;
 if exists(select 1 from bootik.bk_password_controls where requires_change) then raise exception 'BOOTIK_IDENTITY_PENDING_ACTIVATION_REQUIRES_RECONCILIATION'; end if;
if not exists(select 1 from pg_proc p where p.oid=to_regprocedure('bootik.bk_family_provision(uuid,uuid,jsonb,text,text)') and not p.prosecdef and 'search_path=pg_catalog, bootik'=any(p.proconfig) and btrim(p.prosrc,E'\n\r \t') = $expected$declare a uuid;o uuid;u uuid;s uuid;v uuid;rid uuid;k text;identifier_value text;name_value text;role_value text;f text;req bootik.bk_member_requests%rowtype;old bootik.bk_family_provision_events%rowtype;answer jsonb;v_act uuid;member_role text;activities jsonb;
begin
 if p_event is null or p_central_actor is null or jsonb_typeof(p_payload) is distinct from 'object' then raise exception 'BOOTIK_PROVISION_INVALID';end if;
 select app_id into a from bootik.bk_app_registration where app_code='bootik';
 o:=(p_payload->>'organization_id')::uuid;k:=p_payload->>'kind';
 if o is null or k not in ('organization','employee','refuse','site','activity','member-site','promoter-recovery') then raise exception 'BOOTIK_PROVISION_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(o::text||':family-provision:'||p_event::text,0));
 select * into old from bootik.bk_family_provision_events where id=p_event;
 if found then
  if (old.organization_id,old.app_id,old.central_actor_id,old.payload) is distinct from (o,a,p_central_actor,p_payload) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.result||jsonb_build_object('fresh',false);
 end if;
 if k in ('site','activity','member-site','promoter-recovery') then
  s:=(p_payload->>'site_id')::uuid;u:=(p_payload->>'central_user_id')::uuid;
  if s is null or u is null or not exists(select 1 from bootik.bk_organizations where organization_id=o and app_id=a) then raise exception 'BOOTIK_PROVISION_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(o::text||':organization-structure:'||a::text,0));
  select role into member_role from bootik.bk_members where organization_id=o and app_id=a and user_id=u and active;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if k='site' then
   v:=(p_payload->>'activity_id')::uuid;
   if member_role<>'promoteur' or v is null or length(btrim(coalesce(p_payload->>'site_name',''))) not between 2 and 160 or not exists(select 1 from bootik.bk_activities where id=v and organization_id=o and app_id=a and status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   insert into bootik.bk_locations(id,organization_id,app_id,display_name) values(s,o,a,btrim(p_payload->>'site_name'));
   insert into bootik.bk_activity_locations(app_id,organization_id,activity_id,location_id) values(a,o,v,s);
   insert into bootik.bk_member_sites(organization_id,app_id,user_id,location_id,activity_restricted) values(o,a,u,s,false);
   answer:=jsonb_build_object('state','provisioned','site_id',s,'activity_id',v,'member_id',u);
  elsif k='activity' then
   v:=(p_payload->>'activity_id')::uuid;
   if member_role<>'promoteur' or v is null or length(btrim(coalesce(p_payload->>'activity_name',''))) not between 2 and 160 or not exists(select 1 from bootik.bk_member_sites where organization_id=o and app_id=a and user_id=u and location_id=s and not activity_restricted) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   insert into bootik.bk_activities(id,app_id,organization_id,universe_code,profile_code,display_name,status) values(v,a,o,p_payload->>'universe',p_payload->>'profile',btrim(p_payload->>'activity_name'),'active');
   insert into bootik.bk_activity_locations(app_id,organization_id,activity_id,location_id,is_primary) values(a,o,v,s,true);
   answer:=jsonb_build_object('state','provisioned','site_id',s,'activity_id',v,'member_id',u);
  elsif k='member-site' then
   activities:=p_payload->'activities';
   if member_role='promoteur' or jsonb_typeof(activities) is distinct from 'array' or jsonb_array_length(activities) not between 1 and 22 or not exists(select 1 from bootik.bk_locations where id=s and organization_id=o and app_id=a) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   for v_act in select value::uuid from jsonb_array_elements_text(activities) loop
    if not exists(select 1 from bootik.bk_activity_locations al join bootik.bk_activities ac on (ac.id,ac.organization_id,ac.app_id)=(al.activity_id,al.organization_id,al.app_id) where al.organization_id=o and al.app_id=a and al.location_id=s and al.activity_id=v_act and ac.status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   end loop;
   -- New membership only; existing site restrictions remain under the promoteur's scoped admin contract.
   insert into bootik.bk_member_sites(organization_id,app_id,user_id,location_id,activity_restricted) values(o,a,u,s,true);
   insert into bootik.bk_member_activity_scopes(organization_id,app_id,user_id,location_id,activity_id) select o,a,u,s,id from (select distinct value::uuid as id from jsonb_array_elements_text(activities)) ids;
   answer:=jsonb_build_object('state','provisioned','site_id',s,'member_id',u,'activities',activities);
  else
   if member_role<>'promoteur' or not exists(select 1 from bootik.bk_member_sites where organization_id=o and app_id=a and user_id=u and location_id=s and not activity_restricted) or length(btrim(coalesce(p_payload->>'note',''))) not between 10 and 500 or p_salt !~ '^[0-9a-f]{32}$' or p_hash !~ '^[0-9a-f]{128}$' then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   perform pg_advisory_xact_lock(hashtextextended(o::text||':session:'||u::text,0));
   update bootik.bk_credentials set salt_hex=p_salt,verifier_hex=p_hash where organization_id=o and app_id=a and user_id=u;
   if not found then raise exception 'BOOTIK_PROVISION_INVALID';end if;
   insert into bootik.bk_password_controls(organization_id,app_id,user_id,version,requires_change) values(o,a,u,1,true) on conflict(organization_id,app_id,user_id) do update set version=bootik.bk_password_controls.version+1,requires_change=true;
   answer:=jsonb_build_object('state','recovered','site_id',s,'member_id',u);
  end if;
  if k in ('member-site','promoter-recovery') then update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=o and app_id=a and user_id=u;end if;
  insert into bootik.bk_family_provision_events(id,organization_id,app_id,central_actor_id,payload,result) values(p_event,o,a,p_central_actor,p_payload,answer);
  insert into bootik.bk_security_audit(organization_id,app_id,actor,site_id,action,target,details) values(o,a,p_central_actor,s,'family-provision-'||k,u,jsonb_build_object('event_id',p_event,'result',answer));
  return answer||jsonb_build_object('fresh',true);
 end if;
 if k in ('employee','refuse') then
  rid:=(p_payload->>'request_id')::uuid;
  -- A central event may complete only the exact pending request from this tenant.
  perform pg_advisory_xact_lock(hashtextextended(o::text||':member-request:'||rid::text,0));
  select * into req from bootik.bk_member_requests where id=rid and organization_id=o and app_id=a for update;
  if not found or req.state<>'pending' then raise exception 'BOOTIK_PROVISION_REQUEST_NOT_PENDING';end if;
  s:=req.location_id;
  if k='refuse' then
   if length(btrim(coalesce(p_payload->>'reason',''))) not between 3 and 500 then raise exception 'BOOTIK_PROVISION_INVALID';end if;
   update bootik.bk_member_requests set state='refused',completed_at=clock_timestamp() where id=rid;
   answer:=jsonb_build_object('request_id',rid,'state','refused');
  else
   if not exists(select 1 from bootik.bk_members m join bootik.bk_member_sites ms using(organization_id,app_id,user_id) where m.organization_id=o and m.app_id=a and m.user_id=req.requested_by and m.active and m.role='promoteur' and ms.location_id=s and not ms.activity_restricted) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   name_value:=req.display_name;f:=req.function_code;role_value:=case when f in ('cashier','delivery','sales','collection','crm') then 'staff' else 'manager' end;
  end if;
 else
  s:=(p_payload->>'site_id')::uuid;v:=(p_payload->>'activity_id')::uuid;name_value:=btrim(p_payload->>'display_name');role_value:='promoteur';
  if s is null or v is null or length(btrim(coalesce(p_payload->>'organization_name',''))) not between 2 and 160 or length(btrim(coalesce(p_payload->>'site_name',''))) not between 2 and 160 or length(btrim(coalesce(p_payload->>'activity_name',''))) not between 2 and 160 then raise exception 'BOOTIK_PROVISION_INVALID';end if;
  insert into bootik.bk_organizations(organization_id,app_id,display_name) values(o,a,btrim(p_payload->>'organization_name'));
  insert into bootik.bk_locations(id,organization_id,app_id,display_name) values(s,o,a,btrim(p_payload->>'site_name'));
  insert into bootik.bk_activities(id,app_id,organization_id,universe_code,profile_code,display_name,status) values(v,a,o,p_payload->>'universe',p_payload->>'profile',btrim(p_payload->>'activity_name'),'active');
  insert into bootik.bk_activity_locations(app_id,organization_id,activity_id,location_id,is_primary) values(a,o,v,s,true);
 end if;
 if k<>'refuse' then
  u:=(p_payload->>'central_user_id')::uuid;identifier_value:=lower(btrim(p_payload->>'identifier'));
  if u is null or length(coalesce(name_value,'')) not between 2 and 160 or identifier_value is null or identifier_value !~ '^[a-z0-9][a-z0-9._-]{2,159}$' or p_salt !~ '^[0-9a-f]{32}$' or p_hash !~ '^[0-9a-f]{128}$' then raise exception 'BOOTIK_PROVISION_INVALID';end if;
  -- FK to auth.users requires a central-provisioned identity. No write to auth schema.
  insert into bootik.bk_members(organization_id,app_id,user_id,role,active) values(o,a,u,role_value,true);
  insert into bootik.bk_member_sites(organization_id,app_id,user_id,location_id,activity_restricted) values(o,a,u,s,k='employee');
  if k='employee' then
   for v_act in select value::uuid from jsonb_array_elements_text(req.activities) loop
    if not exists(select 1 from bootik.bk_activity_locations al join bootik.bk_activities a1 on (a1.id,a1.organization_id,a1.app_id)=(al.activity_id,al.organization_id,al.app_id) where al.organization_id=o and al.app_id=a and al.location_id=s and al.activity_id=v_act and a1.status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   end loop;
   insert into bootik.bk_member_activity_scopes(organization_id,app_id,user_id,location_id,activity_id) select o,a,u,s,id from (select distinct value::uuid as id from jsonb_array_elements_text(req.activities)) ids;
   insert into bootik.bk_member_functions(organization_id,app_id,user_id,function_code) values(o,a,u,f);
   update bootik.bk_member_requests set state='provisioned',completed_at=clock_timestamp(),member_id=u where id=rid;
  end if;
  insert into bootik.bk_credentials(organization_id,app_id,user_id,identifier,salt_hex,verifier_hex) values(o,a,u,identifier_value,p_salt,p_hash);
  insert into bootik.bk_password_controls(organization_id,app_id,user_id,version,requires_change) values(o,a,u,1,true);
  insert into bootik.bk_member_profiles(organization_id,app_id,user_id,display_name,central_event_id) values(o,a,u,name_value,p_event);
  answer:=jsonb_build_object('member_id',u,'organization_id',o,'site_id',s,'request_id',rid,'identifier',identifier_value,'state','provisioned');
 end if;
 insert into bootik.bk_family_provision_events(id,organization_id,app_id,central_actor_id,payload,result) values(p_event,o,a,p_central_actor,p_payload,answer);
 insert into bootik.bk_security_audit(organization_id,app_id,actor,site_id,action,target,details) values(o,a,p_central_actor,s,'family-provision-'||k,coalesce(u,rid),jsonb_build_object('event_id',p_event,'result',answer));
 return answer||jsonb_build_object('fresh',true);
end$expected$ and has_function_privilege('bootik_provision_runtime',p.oid,'EXECUTE') and not has_function_privilege('anon',p.oid,'EXECUTE') and not has_function_privilege('authenticated',p.oid,'EXECUTE') and not has_function_privilege('service_role',p.oid,'EXECUTE')) then raise exception 'BOOTIK_IDENTITY_FUNCTION_DRIFT: bk_family_provision'; end if;
if not exists(select 1 from pg_proc p where p.oid=to_regprocedure('bootik.bk_issue_session(uuid,uuid,uuid,text,text,bigint,uuid,text)') and not p.prosecdef and 'search_path=pg_catalog, bootik'=any(p.proconfig) and btrim(p.prosrc,E'\n\r \t') = $expected$declare lim integer;v_id uuid;v_exp timestamptz;
begin
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':session:'||p_user::text,0));
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_user and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_version is distinct from coalesce((select version from bootik.bk_password_controls where organization_id=p_org and app_id=p_app and user_id=p_user),0) then raise exception 'BOOTIK_CREDENTIAL_CHANGED';end if;
 if p_install is null or p_platform is null or p_platform not in ('android','web','test') then raise exception 'BOOTIK_DEVICE_INVALID';end if;
 update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=p_org and app_id=p_app and user_id=p_user and installation_id=p_install and revoked_at is null;
 select coalesce((select max_member_sessions from bootik.bk_security_settings where organization_id=p_org and app_id=p_app),2) into lim;
 if (select count(*) from bootik.bk_sessions s where s.organization_id=p_org and s.app_id=p_app and s.user_id=p_user and s.revoked_at is null and (s.expires_at>now() or s.refresh_expires_at>now()))>=lim then raise exception 'BOOTIK_DEVICE_LIMIT';end if;
 insert into bootik.bk_sessions as s(token_hash,organization_id,app_id,user_id,expires_at,refresh_hash,refresh_expires_at,installation_id,platform) values(p_hash,p_org,p_app,p_user,now()+interval '15 minutes',p_refresh,case when p_refresh is null then null else now()+interval '30 days' end,p_install,p_platform) returning s.expires_at,s.device_session_id into v_exp,v_id;
 insert into bootik.bk_security_audit(organization_id,app_id,actor,action,target) values(p_org,p_app,p_user,'session-open',v_id);
 return query select v_exp,v_id;
end$expected$ and has_function_privilege('bootik_runtime',p.oid,'EXECUTE') and not has_function_privilege('anon',p.oid,'EXECUTE') and not has_function_privilege('authenticated',p.oid,'EXECUTE') and not has_function_privilege('service_role',p.oid,'EXECUTE')) then raise exception 'BOOTIK_IDENTITY_FUNCTION_DRIFT: bk_issue_session'; end if;
end $guard$;
alter table bootik.bk_password_controls add column activation_expires_at timestamptz,
 add column activation_attempts integer not null default 0 check(activation_attempts between 0 and 5),
 add column activation_used_at timestamptz;
create function bootik.bk_clear_activation_on_rotation() returns trigger language plpgsql security invoker set search_path=pg_catalog,bootik as $$
begin
 if new.version is distinct from old.version then
  new.activation_expires_at:=null;new.activation_attempts:=0;new.activation_used_at:=null;
 end if;
 return new;
end $$;
revoke all on function bootik.bk_clear_activation_on_rotation() from public,anon,authenticated;
create trigger bk_clear_activation_on_rotation before update of version on bootik.bk_password_controls for each row execute function bootik.bk_clear_activation_on_rotation();
create function bootik.bk_reserve_activation_attempt(p_org uuid,p_app uuid,p_user uuid,p_version bigint)
returns boolean language plpgsql security invoker set search_path=pg_catalog,bootik as $$
begin
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':session:'||p_user::text,0));
 update bootik.bk_password_controls set activation_attempts=activation_attempts+1
 where organization_id=p_org and app_id=p_app and user_id=p_user and version=p_version and requires_change
 and activation_expires_at>clock_timestamp() and activation_used_at is null and activation_attempts<5;
 return found;
end $$;
revoke all on function bootik.bk_reserve_activation_attempt(uuid,uuid,uuid,bigint) from public,anon,authenticated;
create unique index bk_credentials_identifier_ci on bootik.bk_credentials(lower(identifier));
create table bootik.bk_retired_identifiers(
 identifier text primary key check(identifier=lower(identifier)),retired_at timestamptz not null default clock_timestamp()
);
alter table bootik.bk_retired_identifiers enable row level security;
alter table bootik.bk_retired_identifiers force row level security;
revoke all on bootik.bk_retired_identifiers from public,anon,authenticated;
create function bootik.bk_guard_identifier() returns trigger language plpgsql security invoker set search_path=pg_catalog,bootik as $$
begin
 if TG_OP='UPDATE' then
  if lower(new.identifier)=lower(old.identifier) then return new;end if;
 end if;
 perform pg_advisory_xact_lock(hashtextextended('bootik:identifier-registry:v2',0));
 if exists(select 1 from bootik.bk_retired_identifiers where identifier=lower(new.identifier)) then raise exception 'BOOTIK_IDENTIFIER_RESERVED' using errcode='23505';end if;
 if TG_OP='UPDATE' then
  insert into bootik.bk_retired_identifiers(identifier) values(lower(old.identifier)) on conflict do nothing;
 end if;
 return new;
end $$;
revoke all on function bootik.bk_guard_identifier() from public,anon,authenticated;
create trigger bk_guard_identifier before insert or update of identifier on bootik.bk_credentials for each row execute function bootik.bk_guard_identifier();
create function bootik.bk_complete_setup(p_org uuid,p_app uuid,p_actor uuid,p_token_hash text,p_version bigint,p_identifier text,p_salt text,p_hash text)
returns boolean language plpgsql security invoker set search_path=pg_catalog,bootik as $$
begin
 if p_identifier is null or p_identifier<>lower(p_identifier) or p_identifier !~ '^bk-[a-z0-9]+(-[a-z0-9]+)*$' or length(p_identifier) not between 5 and 49 then raise exception 'BOOTIK_IDENTIFIER_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':session:'||p_actor::text,0));
 if not exists(select 1 from bootik.bk_password_controls where organization_id=p_org and app_id=p_app and user_id=p_actor and version=p_version and requires_change) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 -- The authenticated restricted session, password version and revocation are checked by the native rotation.
 if not bootik.bk_change_password(p_org,p_app,p_actor,p_token_hash,p_version,p_salt,p_hash) then return false;end if;
 update bootik.bk_credentials set identifier=p_identifier where organization_id=p_org and app_id=p_app and user_id=p_actor;
 if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 insert into bootik.bk_security_audit(organization_id,app_id,actor,action,target,details) values(p_org,p_app,p_actor,'identity-setup-v2',p_actor,jsonb_build_object('sessions_revoked',true));
 return true;
end $$;
revoke all on function bootik.bk_complete_setup(uuid,uuid,uuid,text,bigint,text,text,text) from public,anon,authenticated;

-- Versioned verified recovery, with the existing human verification and audit in the same transaction.
create function bootik.bk_complete_recovery_v2(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_request uuid,p_method text,p_note text,p_salt text,p_hash text)
returns boolean language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare target_user uuid;
begin
 if not bootik.bk_complete_recovery(p_org,p_app,p_actor,p_site,p_request,p_method,p_note,p_salt,p_hash) then return false;end if;
 select c.user_id into target_user from bootik.bk_recovery_requests q join bootik.bk_credentials c on c.identifier=q.identifier where q.id=p_request and c.organization_id=p_org and c.app_id=p_app;
 update bootik.bk_password_controls set activation_expires_at=clock_timestamp()+interval '10 minutes' where organization_id=p_org and app_id=p_app and user_id=target_user and requires_change;
 if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 return true;
end $$;
revoke all on function bootik.bk_complete_recovery_v2(uuid,uuid,uuid,uuid,uuid,text,text,text,text) from public,anon,authenticated;
create or replace function bootik.bk_family_provision(p_event uuid,p_central_actor uuid,p_payload jsonb,p_salt text,p_hash text)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare a uuid;o uuid;u uuid;s uuid;v uuid;rid uuid;k text;identifier_base text;seq integer;identifier_value text;name_value text;role_value text;f text;req bootik.bk_member_requests%rowtype;old bootik.bk_family_provision_events%rowtype;answer jsonb;v_act uuid;member_role text;activities jsonb;
begin
 if p_event is null or p_central_actor is null or jsonb_typeof(p_payload) is distinct from 'object' then raise exception 'BOOTIK_PROVISION_INVALID';end if;
 select app_id into a from bootik.bk_app_registration where app_code='bootik';
 o:=(p_payload->>'organization_id')::uuid;k:=p_payload->>'kind';
 if o is null or k not in ('organization','employee','refuse','site','activity','member-site','promoter-recovery') then raise exception 'BOOTIK_PROVISION_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(o::text||':family-provision:'||p_event::text,0));
 select * into old from bootik.bk_family_provision_events where id=p_event;
 if found then
  if (old.organization_id,old.app_id,old.central_actor_id,old.payload) is distinct from (o,a,p_central_actor,p_payload) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.result||jsonb_build_object('fresh',false);
 end if;
 if k in ('site','activity','member-site','promoter-recovery') then
  s:=(p_payload->>'site_id')::uuid;u:=(p_payload->>'central_user_id')::uuid;
  if s is null or u is null or not exists(select 1 from bootik.bk_organizations where organization_id=o and app_id=a) then raise exception 'BOOTIK_PROVISION_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(o::text||':organization-structure:'||a::text,0));
  select role into member_role from bootik.bk_members where organization_id=o and app_id=a and user_id=u and active;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if k='site' then
   v:=(p_payload->>'activity_id')::uuid;
   if member_role<>'promoteur' or v is null or length(btrim(coalesce(p_payload->>'site_name',''))) not between 2 and 160 or not exists(select 1 from bootik.bk_activities where id=v and organization_id=o and app_id=a and status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   insert into bootik.bk_locations(id,organization_id,app_id,display_name) values(s,o,a,btrim(p_payload->>'site_name'));
   insert into bootik.bk_activity_locations(app_id,organization_id,activity_id,location_id) values(a,o,v,s);
   insert into bootik.bk_member_sites(organization_id,app_id,user_id,location_id,activity_restricted) values(o,a,u,s,false);
   answer:=jsonb_build_object('state','provisioned','site_id',s,'activity_id',v,'member_id',u);
  elsif k='activity' then
   v:=(p_payload->>'activity_id')::uuid;
   if member_role<>'promoteur' or v is null or length(btrim(coalesce(p_payload->>'activity_name',''))) not between 2 and 160 or not exists(select 1 from bootik.bk_member_sites where organization_id=o and app_id=a and user_id=u and location_id=s and not activity_restricted) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   insert into bootik.bk_activities(id,app_id,organization_id,universe_code,profile_code,display_name,status) values(v,a,o,p_payload->>'universe',p_payload->>'profile',btrim(p_payload->>'activity_name'),'active');
   insert into bootik.bk_activity_locations(app_id,organization_id,activity_id,location_id,is_primary) values(a,o,v,s,true);
   answer:=jsonb_build_object('state','provisioned','site_id',s,'activity_id',v,'member_id',u);
  elsif k='member-site' then
   activities:=p_payload->'activities';
   if member_role='promoteur' or jsonb_typeof(activities) is distinct from 'array' or jsonb_array_length(activities) not between 1 and 22 or not exists(select 1 from bootik.bk_locations where id=s and organization_id=o and app_id=a) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   for v_act in select value::uuid from jsonb_array_elements_text(activities) loop
    if not exists(select 1 from bootik.bk_activity_locations al join bootik.bk_activities ac on (ac.id,ac.organization_id,ac.app_id)=(al.activity_id,al.organization_id,al.app_id) where al.organization_id=o and al.app_id=a and al.location_id=s and al.activity_id=v_act and ac.status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   end loop;
   -- New membership only; existing site restrictions remain under the promoteur's scoped admin contract.
   insert into bootik.bk_member_sites(organization_id,app_id,user_id,location_id,activity_restricted) values(o,a,u,s,true);
   insert into bootik.bk_member_activity_scopes(organization_id,app_id,user_id,location_id,activity_id) select o,a,u,s,id from (select distinct value::uuid as id from jsonb_array_elements_text(activities)) ids;
   answer:=jsonb_build_object('state','provisioned','site_id',s,'member_id',u,'activities',activities);
  else
   if member_role<>'promoteur' or not exists(select 1 from bootik.bk_member_sites where organization_id=o and app_id=a and user_id=u and location_id=s and not activity_restricted) or length(btrim(coalesce(p_payload->>'note',''))) not between 10 and 500 or p_salt !~ '^[0-9a-f]{32}$' or p_hash !~ '^[0-9a-f]{128}$' then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   perform pg_advisory_xact_lock(hashtextextended(o::text||':session:'||u::text,0));
   update bootik.bk_credentials set salt_hex=p_salt,verifier_hex=p_hash where organization_id=o and app_id=a and user_id=u;
   if not found then raise exception 'BOOTIK_PROVISION_INVALID';end if;
   insert into bootik.bk_password_controls(organization_id,app_id,user_id,version,requires_change) values(o,a,u,1,true) on conflict(organization_id,app_id,user_id) do update set version=bootik.bk_password_controls.version+1,requires_change=true;
   if p_payload->>'identity_version'='2' then
    update bootik.bk_password_controls set activation_expires_at=clock_timestamp()+interval '10 minutes' where organization_id=o and app_id=a and user_id=u;
   end if;
   answer:=jsonb_build_object('state','recovered','site_id',s,'member_id',u);
  end if;
  if k in ('member-site','promoter-recovery') then update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=o and app_id=a and user_id=u;end if;
  insert into bootik.bk_family_provision_events(id,organization_id,app_id,central_actor_id,payload,result) values(p_event,o,a,p_central_actor,p_payload,answer);
  insert into bootik.bk_security_audit(organization_id,app_id,actor,site_id,action,target,details) values(o,a,p_central_actor,s,'family-provision-'||k,u,jsonb_build_object('event_id',p_event,'result',answer));
  return answer||jsonb_build_object('fresh',true);
 end if;
 if k in ('employee','refuse') then
  rid:=(p_payload->>'request_id')::uuid;
  -- A central event may complete only the exact pending request from this tenant.
  perform pg_advisory_xact_lock(hashtextextended(o::text||':member-request:'||rid::text,0));
  select * into req from bootik.bk_member_requests where id=rid and organization_id=o and app_id=a for update;
  if not found or req.state<>'pending' then raise exception 'BOOTIK_PROVISION_REQUEST_NOT_PENDING';end if;
  s:=req.location_id;
  if k='refuse' then
   if length(btrim(coalesce(p_payload->>'reason',''))) not between 3 and 500 then raise exception 'BOOTIK_PROVISION_INVALID';end if;
   update bootik.bk_member_requests set state='refused',completed_at=clock_timestamp() where id=rid;
   answer:=jsonb_build_object('request_id',rid,'state','refused');
  else
   if not exists(select 1 from bootik.bk_members m join bootik.bk_member_sites ms using(organization_id,app_id,user_id) where m.organization_id=o and m.app_id=a and m.user_id=req.requested_by and m.active and m.role='promoteur' and ms.location_id=s and not ms.activity_restricted) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   name_value:=req.display_name;f:=req.function_code;role_value:=case when f in ('cashier','delivery','sales','collection','crm') then 'staff' else 'manager' end;
  end if;
 else
  s:=(p_payload->>'site_id')::uuid;v:=(p_payload->>'activity_id')::uuid;name_value:=btrim(p_payload->>'display_name');role_value:='promoteur';
  if s is null or v is null or length(btrim(coalesce(p_payload->>'organization_name',''))) not between 2 and 160 or length(btrim(coalesce(p_payload->>'site_name',''))) not between 2 and 160 or length(btrim(coalesce(p_payload->>'activity_name',''))) not between 2 and 160 then raise exception 'BOOTIK_PROVISION_INVALID';end if;
  insert into bootik.bk_organizations(organization_id,app_id,display_name) values(o,a,btrim(p_payload->>'organization_name'));
  insert into bootik.bk_locations(id,organization_id,app_id,display_name) values(s,o,a,btrim(p_payload->>'site_name'));
  insert into bootik.bk_activities(id,app_id,organization_id,universe_code,profile_code,display_name,status) values(v,a,o,p_payload->>'universe',p_payload->>'profile',btrim(p_payload->>'activity_name'),'active');
  insert into bootik.bk_activity_locations(app_id,organization_id,activity_id,location_id,is_primary) values(a,o,v,s,true);
 end if;
 if k<>'refuse' then
  u:=(p_payload->>'central_user_id')::uuid;identifier_value:=lower(btrim(p_payload->>'identifier'));
  if u is null or length(coalesce(name_value,'')) not between 2 and 160 or identifier_value is null or identifier_value !~ '^[a-z0-9][a-z0-9._-]{2,159}$' or p_salt !~ '^[0-9a-f]{32}$' or p_hash !~ '^[0-9a-f]{128}$' then raise exception 'BOOTIK_PROVISION_INVALID';end if;
  if p_payload->>'identity_version'='2' then
   if identifier_value !~ '^bk-[a-z]+(-[a-z]+)*$'
 or length(identifier_value) not between 5 and 43 then raise exception 'BOOTIK_IDENTIFIER_INVALID';end if;
   perform pg_advisory_xact_lock(hashtextextended('bootik:identifier-registry:v2',0));
   identifier_base:=identifier_value;
   for seq in 1..999999 loop
    identifier_value:=identifier_base||case when seq=1 then '' else seq::text end;
    exit when not exists(select 1 from bootik.bk_credentials where lower(identifier)=identifier_value)
      and not exists(select 1 from bootik.bk_retired_identifiers where identifier=identifier_value);
    if seq=999999 then raise exception 'BOOTIK_IDENTIFIER_RESERVED';end if;
   end loop;
  end if;
  -- FK to auth.users requires a central-provisioned identity. No write to auth schema.
  insert into bootik.bk_members(organization_id,app_id,user_id,role,active) values(o,a,u,role_value,true);
  insert into bootik.bk_member_sites(organization_id,app_id,user_id,location_id,activity_restricted) values(o,a,u,s,k='employee');
  if k='employee' then
   for v_act in select value::uuid from jsonb_array_elements_text(req.activities) loop
    if not exists(select 1 from bootik.bk_activity_locations al join bootik.bk_activities a1 on (a1.id,a1.organization_id,a1.app_id)=(al.activity_id,al.organization_id,al.app_id) where al.organization_id=o and al.app_id=a and al.location_id=s and al.activity_id=v_act and a1.status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   end loop;
   insert into bootik.bk_member_activity_scopes(organization_id,app_id,user_id,location_id,activity_id) select o,a,u,s,id from (select distinct value::uuid as id from jsonb_array_elements_text(req.activities)) ids;
   insert into bootik.bk_member_functions(organization_id,app_id,user_id,function_code) values(o,a,u,f);
   update bootik.bk_member_requests set state='provisioned',completed_at=clock_timestamp(),member_id=u where id=rid;
  end if;
  insert into bootik.bk_credentials(organization_id,app_id,user_id,identifier,salt_hex,verifier_hex) values(o,a,u,identifier_value,p_salt,p_hash);
  insert into bootik.bk_password_controls(organization_id,app_id,user_id,version,requires_change,activation_expires_at) values(o,a,u,1,true,case when p_payload->>'identity_version'='2' then clock_timestamp()+interval '10 minutes' else null end);
  insert into bootik.bk_member_profiles(organization_id,app_id,user_id,display_name,central_event_id) values(o,a,u,name_value,p_event);
  answer:=jsonb_build_object('member_id',u,'organization_id',o,'site_id',s,'request_id',rid,'identifier',identifier_value,'state','provisioned');
 end if;
 insert into bootik.bk_family_provision_events(id,organization_id,app_id,central_actor_id,payload,result) values(p_event,o,a,p_central_actor,p_payload,answer);
 insert into bootik.bk_security_audit(organization_id,app_id,actor,site_id,action,target,details) values(o,a,p_central_actor,s,'family-provision-'||k,coalesce(u,rid),jsonb_build_object('event_id',p_event,'result',answer));
 return answer||jsonb_build_object('fresh',true);
end $$;
create or replace function bootik.bk_issue_session(p_org uuid,p_app uuid,p_user uuid,p_hash text,p_refresh text,p_version bigint,p_install uuid,p_platform text)
returns table(expires_at timestamptz,device_session_id uuid) language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare lim integer;v_id uuid;v_exp timestamptz;
begin
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':session:'||p_user::text,0));
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_user and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_version is distinct from coalesce((select version from bootik.bk_password_controls where organization_id=p_org and app_id=p_app and user_id=p_user),0) then raise exception 'BOOTIK_CREDENTIAL_CHANGED';end if;
 if exists(select 1 from bootik.bk_password_controls where organization_id=p_org and app_id=p_app and user_id=p_user and activation_expires_at is not null) then
  if p_refresh is not null then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  update bootik.bk_password_controls set activation_used_at=clock_timestamp() where organization_id=p_org and app_id=p_app and user_id=p_user and version=p_version and requires_change and activation_expires_at>clock_timestamp() and activation_used_at is null and activation_attempts between 1 and 5;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 end if;
 if p_install is null or p_platform is null or p_platform not in ('android','web','test') then raise exception 'BOOTIK_DEVICE_INVALID';end if;
 update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=p_org and app_id=p_app and user_id=p_user and installation_id=p_install and revoked_at is null;
 select coalesce((select max_member_sessions from bootik.bk_security_settings where organization_id=p_org and app_id=p_app),2) into lim;
 if (select count(*) from bootik.bk_sessions s where s.organization_id=p_org and s.app_id=p_app and s.user_id=p_user and s.revoked_at is null and (s.expires_at>now() or s.refresh_expires_at>now()))>=lim then raise exception 'BOOTIK_DEVICE_LIMIT';end if;
 insert into bootik.bk_sessions as s(token_hash,organization_id,app_id,user_id,expires_at,refresh_hash,refresh_expires_at,installation_id,platform) values(p_hash,p_org,p_app,p_user,now()+case when exists(select 1 from bootik.bk_password_controls where organization_id=p_org and app_id=p_app and user_id=p_user and requires_change) then interval '5 minutes' else interval '15 minutes' end,p_refresh,case when p_refresh is null then null else now()+interval '30 days' end,p_install,p_platform) returning s.expires_at,s.device_session_id into v_exp,v_id;
 insert into bootik.bk_security_audit(organization_id,app_id,actor,action,target) values(p_org,p_app,p_user,'session-open',v_id);
 return query select v_exp,v_id;
end $$;
create policy bk_security_retired on bootik.bk_retired_identifiers to bootik_security_runtime using(true) with check(true);
create policy bk_provision_retired on bootik.bk_retired_identifiers for select to bootik_provision_runtime using(true);
grant select,insert on bootik.bk_retired_identifiers to bootik_security_runtime;
grant select on bootik.bk_retired_identifiers to bootik_provision_runtime;
grant execute on function bootik.bk_guard_identifier() to bootik_security_runtime,bootik_provision_runtime;
grant update(identifier) on bootik.bk_credentials to bootik_security_runtime;
grant execute on function bootik.bk_complete_setup(uuid,uuid,uuid,text,bigint,text,text,text) to bootik_security_runtime;
create policy bk_runtime_activation_update on bootik.bk_password_controls for update to bootik_runtime using(true) with check(true);
grant update(activation_attempts,activation_used_at) on bootik.bk_password_controls to bootik_runtime;
grant execute on function bootik.bk_reserve_activation_attempt(uuid,uuid,uuid,bigint) to bootik_runtime;
grant update(activation_expires_at) on bootik.bk_password_controls to bootik_security_runtime,bootik_provision_runtime;
grant execute on function bootik.bk_clear_activation_on_rotation() to bootik_security_runtime,bootik_provision_runtime;
grant execute on function bootik.bk_complete_recovery_v2(uuid,uuid,uuid,uuid,uuid,text,text,text,text) to bootik_security_runtime;
grant select(identifier) on bootik.bk_credentials to bootik_provision_runtime;
revoke all on bootik.bk_retired_identifiers from service_role;
revoke all on function bootik.bk_clear_activation_on_rotation(),bootik.bk_reserve_activation_attempt(uuid,uuid,uuid,bigint),bootik.bk_guard_identifier(),bootik.bk_complete_setup(uuid,uuid,uuid,text,bigint,text,text,text),bootik.bk_complete_recovery_v2(uuid,uuid,uuid,uuid,uuid,text,text,text,text) from service_role;
do $verify$ declare r text; f text; begin
if not exists(select 1 from pg_class where oid=to_regclass('bootik.bk_retired_identifiers') and relrowsecurity and relforcerowsecurity) then raise exception 'BOOTIK_IDENTITY_RLS_MISSING'; end if;
foreach r in array array['anon','authenticated','service_role'] loop
if has_table_privilege(r,'bootik.bk_retired_identifiers','SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER') or has_any_column_privilege(r,'bootik.bk_retired_identifiers','SELECT,INSERT,UPDATE,REFERENCES') then raise exception 'BOOTIK_IDENTITY_TABLE_EXPOSED';end if;
foreach f in array array['bk_clear_activation_on_rotation()','bk_reserve_activation_attempt(uuid,uuid,uuid,bigint)','bk_guard_identifier()','bk_complete_setup(uuid,uuid,uuid,text,bigint,text,text,text)','bk_complete_recovery_v2(uuid,uuid,uuid,uuid,uuid,text,text,text,text)'] loop
if has_function_privilege(r,to_regprocedure('bootik.'||f),'EXECUTE') then raise exception 'BOOTIK_IDENTITY_FUNCTION_EXPOSED';end if;end loop;end loop;end $verify$;
do $bootik_release_gate$ declare failures text[]; n integer; distinct_n integer; begin select array_agg(control order by control) filter(where passed is distinct from true),count(*),count(distinct control) into failures,n,distinct_n from (-- BOOTIK F01/F03: read-only hosted preflight, not a migration or a GO decision.
-- Run as an authorized database auditor. No credentials or individual data returned.

with tables as (
 select c.oid,c.relname,c.relrowsecurity,c.relforcerowsecurity
 from pg_class c join pg_namespace n on n.oid=c.relnamespace
 where n.nspname='bootik' and c.relkind='r'
), funcs as (
 select p.oid,p.proname,p.proconfig,p.prosecdef,oidvectortypes(p.proargtypes) as args,pg_get_functiondef(p.oid) as definition
 from pg_proc p join pg_namespace n on n.oid=p.pronamespace
 where n.nspname='bootik' and p.prokind='f'
 and p.proname in ('bk_apply_stock_import','bk_network_trade','bk_network_invitation','bk_complete_setup','bk_reserve_activation_attempt','bk_consignment_return','bk_complete_recovery_v2')
), network_functions as (
 select * from funcs where proname in ('bk_network_invitation','bk_network_trade','bk_consignment_return')
), network_tables as (
 select * from tables where relname in ('bk_network_invitations','bk_trade_settlements','bk_consignment_returns')
), checks as (
 select 'schema_present' as control,exists(select 1 from tables) as passed
 union all select 'all_tables_force_rls',exists(select 1 from tables) and not exists(select 1 from tables where not relrowsecurity or not relforcerowsecurity)
 union all select 'identity_v2_activation',
  (select count(*)=3 and count(distinct proname)=3 and coalesce(bool_and(not prosecdef and exists(select 1 from unnest(proconfig) v where replace(v,' ','')='search_path=pg_catalog,bootik') and args=case proname
   when 'bk_reserve_activation_attempt' then 'uuid, uuid, uuid, bigint'
   when 'bk_complete_setup' then 'uuid, uuid, uuid, text, bigint, text, text, text'
   when 'bk_complete_recovery_v2' then 'uuid, uuid, uuid, uuid, uuid, text, text, text, text' end),false)
   from funcs where proname in ('bk_reserve_activation_attempt','bk_complete_setup','bk_complete_recovery_v2'))
  and (select count(*)=3 from information_schema.columns where table_schema='bootik' and table_name='bk_password_controls' and ((column_name in ('activation_expires_at','activation_used_at') and data_type='timestamp with time zone') or (column_name='activation_attempts' and data_type='integer' and is_nullable='NO')))
  and exists(select 1 from pg_trigger where tgrelid=to_regclass('bootik.bk_password_controls') and tgname='bk_clear_activation_on_rotation' and not tgisinternal and tgenabled in ('O','A'))
  and (select count(*)=8 from pg_roles where rolname in ('bootik_runtime','bootik_security_runtime','bootik_provision_runtime','bootik_payment_runtime','bootik_refund_runtime','anon','authenticated','service_role'))
  and not exists(select 1 from funcs f cross join pg_roles r where f.proname in ('bk_reserve_activation_attempt','bk_complete_setup','bk_complete_recovery_v2') and r.rolname in ('bootik_runtime','bootik_security_runtime','bootik_provision_runtime','bootik_payment_runtime','bootik_refund_runtime','anon','authenticated','service_role') and has_function_privilege(r.oid,f.oid,'EXECUTE') is distinct from (case when f.proname='bk_reserve_activation_attempt' then r.rolname='bootik_runtime' else r.rolname='bootik_security_runtime' end))
 union all select 'identity_v2_retired_identifiers',exists(select 1 from tables where relname='bk_retired_identifiers' and relrowsecurity and relforcerowsecurity)
  and exists(select 1 from pg_trigger where tgrelid=to_regclass('bootik.bk_credentials') and tgname='bk_guard_identifier' and not tgisinternal and tgenabled in ('O','A'))
  and not exists(select 1 from tables t cross join pg_roles r where t.relname='bk_retired_identifiers' and r.rolname in ('anon','authenticated','service_role','bootik_runtime','bootik_payment_runtime','bootik_refund_runtime') and (has_table_privilege(r.oid,t.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER') or has_any_column_privilege(r.oid,t.oid,'SELECT,INSERT,UPDATE,REFERENCES')))
 union all select 'stock_import_opening_value',exists(select 1 from funcs where proname='bk_apply_stock_import' and definition like '%opening_value_fcfa%')
 union all select 'network_invitation',exists(select 1 from funcs where proname='bk_network_invitation')
 union all select 'network_trade',exists(select 1 from funcs where proname='bk_network_trade')
 union all select 'network_settlements',exists(select 1 from tables where relname='bk_trade_settlements')
 union all select 'consignment_table_and_function',exists(select 1 from network_tables where relname='bk_consignment_returns') and exists(select 1 from network_functions where proname='bk_consignment_return')
 union all select 'network_function_contract',(select count(*)=3 and count(distinct proname)=3 and coalesce(bool_and(args='uuid, uuid, uuid, uuid, uuid, jsonb' and prosecdef and exists(select 1 from unnest(proconfig) v where replace(v,' ','')='search_path=pg_catalog,bootik')),false) from network_functions)
 union all select 'network_execute_scope',(select count(*)=3 from network_functions) and (select count(*)=8 from pg_roles where rolname in ('bootik_runtime','bootik_security_runtime','bootik_provision_runtime','bootik_payment_runtime','bootik_refund_runtime','anon','authenticated','service_role')) and not exists(
  select 1 from network_functions f cross join pg_roles r
  where r.rolname in ('bootik_runtime','bootik_security_runtime','bootik_provision_runtime','bootik_payment_runtime','bootik_refund_runtime','anon','authenticated','service_role')
  and has_function_privilege(r.oid,f.oid,'EXECUTE') is distinct from (r.rolname='bootik_runtime')
 )
 union all select 'network_table_client_isolation',(select count(*)=3 from network_tables) and (select count(*)=3 from pg_roles where rolname in ('anon','authenticated','service_role')) and not exists(
  select 1 from network_tables t cross join pg_roles r
  where r.rolname in ('anon','authenticated','service_role') and
  (not t.relrowsecurity or not t.relforcerowsecurity or has_table_privilege(r.oid,t.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER') or has_any_column_privilege(r.oid,t.oid,'SELECT,INSERT,UPDATE,REFERENCES'))
 )
 union all select 'runtime_roles_no_elevated_privileges',(select count(*)=5 from pg_roles where rolname in ('bootik_runtime','bootik_security_runtime','bootik_provision_runtime','bootik_payment_runtime','bootik_refund_runtime') and not rolsuper and not rolcreatedb and not rolcreaterole and not rolreplication and not rolbypassrls and not rolinherit)
)
select control,passed from checks order by control) result; if n<>13 or distinct_n<>13 or failures is not null then raise exception 'BOOTIK_HOSTED_GATE_FAILED: % (% controls)',failures,n;end if; raise notice 'BOOTIK_HOSTED_GATE_13_OF_13';end $bootik_release_gate$;
commit;