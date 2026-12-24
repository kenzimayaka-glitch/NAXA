do $$ begin if to_regnamespace('bootik') is not null or exists(select 1 from pg_roles where rolname in ('bootik_runtime','bootik_security_runtime','bootik_provision_runtime','bootik_payment_runtime','bootik_refund_runtime')) then raise exception 'BOOTIK_TARGET_NOT_EMPTY';end if;end $$;
-- Source: supabase/drafts/bootik_v1.sql
-- BOOTIK V1.1 — retailer-first domain schema and distributor-link contract.
-- DRAFT ONLY. Not applied to Replay or Production.
-- Prerequisite: Supabase auth.users and standard roles; no famille_core dependency.
--
-- Anti-collision invariants:
--   * BOOTIK-only business data lives in schema bootik, object prefix bk_*.
--   * Every domain object is tied to the BOOTIK application registration code 'bootik'.
--   * No public.* table, ns_* table/function, NAXA Pharmacy table/role, or NAXA
--     independent service is created, altered, or called.
--   * No client grants/policies are defined here. RLS is enabled and forced.
--   * This file is a migration candidate for isolated review only.

create schema if not exists bootik;
comment on schema bootik is
  'BOOTIK application domain only; not exposed to clients before reviewed server APIs and RLS.';
revoke all on schema bootik from public, anon, authenticated;

create table if not exists bootik.bk_app_registration (
  app_code text primary key check (app_code = 'bootik'),
  app_id uuid not null unique default gen_random_uuid(),
  registered_at timestamptz not null default now()
);
insert into bootik.bk_app_registration(app_code) values ('bootik') on conflict (app_code) do nothing;

create table if not exists bootik.bk_organizations (
  organization_id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id),
  display_name text not null,
  unique (organization_id, app_id)
);
create table if not exists bootik.bk_locations (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null,
  app_id uuid not null,
  display_name text not null,
  foreign key (organization_id, app_id) references bootik.bk_organizations(organization_id, app_id),
  unique (id, organization_id),
  unique (id, organization_id, app_id)
);

create table if not exists bootik.bk_activities (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  universe_code text not null check (universe_code in ('retailer','distributor')),
  profile_code text not null,
  display_name text not null,
  status text not null default 'draft'
    check (status in ('draft','active','suspended','closed')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  foreign key (organization_id, app_id)
    references bootik.bk_organizations(organization_id, app_id) on delete restrict,
  unique (id, organization_id, app_id),
  check (
    (universe_code = 'retailer' and profile_code in (
      'boutique','superette','poissonnerie','boulangerie','shopping','alimentation',
      'cave','quincaillerie','parfumerie','boucherie','ferme','depot_gaz',
      'supermarche','brocante'
    ))
    or
    (universe_code = 'distributor' and profile_code in (
      'boissons_brasseries','gaz_energie','alimentaire_fmcg','frais_surgeles',
      'hygiene_entretien','beaute_soins','importateur_marques','agro_intrants'
    ))
  )
);

create table if not exists bootik.bk_activity_locations (
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  activity_id uuid not null,
  location_id uuid not null,
  is_primary boolean not null default false,
  created_at timestamptz not null default now(),
  primary key (activity_id, location_id),
  unique (activity_id, location_id, organization_id, app_id),
  foreign key (activity_id, organization_id, app_id)
    references bootik.bk_activities(id, organization_id, app_id) on delete restrict,
  foreign key (location_id, organization_id, app_id)
    references bootik.bk_locations(id, organization_id, app_id) on delete restrict
);

create table if not exists bootik.bk_profile_compatibility_rules (
  id uuid primary key default gen_random_uuid(),
  retailer_profile_code text not null check (retailer_profile_code in (
    'boutique','superette','poissonnerie','boulangerie','shopping','alimentation',
    'cave','quincaillerie','parfumerie','boucherie','ferme','depot_gaz',
    'supermarche','brocante'
  )),
  distributor_profile_code text not null check (distributor_profile_code in (
    'boissons_brasseries','gaz_energie','alimentaire_fmcg','frais_surgeles',
    'hygiene_entretien','beaute_soins','importateur_marques','agro_intrants'
  )),
  product_family_code text not null,
  requires_manual_qualification boolean not null default false,
  active boolean not null default true,
  created_at timestamptz not null default now(),
  unique (retailer_profile_code, distributor_profile_code, product_family_code)
);

insert into bootik.bk_profile_compatibility_rules
(retailer_profile_code, distributor_profile_code, product_family_code, requires_manual_qualification)
values
 ('cave','boissons_brasseries','beverages',false),
 ('boutique','boissons_brasseries','beverages',false),
 ('superette','boissons_brasseries','beverages',false),
 ('alimentation','boissons_brasseries','beverages',false),
 ('supermarche','boissons_brasseries','beverages',false),
 ('boutique','alimentaire_fmcg','dry_food',false),
 ('superette','alimentaire_fmcg','dry_food',false),
 ('alimentation','alimentaire_fmcg','dry_food',false),
 ('supermarche','alimentaire_fmcg','dry_food',false),
 ('boulangerie','alimentaire_fmcg','bakery_ingredients',true),
 ('depot_gaz','gaz_energie','gas_cylinders',false),
 ('poissonnerie','frais_surgeles','seafood',false),
 ('boucherie','frais_surgeles','meat_and_poultry',false),
 ('boutique','frais_surgeles','fresh_food',false),
 ('superette','frais_surgeles','fresh_food',false),
 ('supermarche','frais_surgeles','fresh_food',false),
 ('boutique','hygiene_entretien','hygiene_cleaning',false),
 ('superette','hygiene_entretien','hygiene_cleaning',false),
 ('alimentation','hygiene_entretien','hygiene_cleaning',false),
 ('supermarche','hygiene_entretien','hygiene_cleaning',false),
 ('shopping','beaute_soins','beauty_personal_care',false),
 ('parfumerie','beaute_soins','beauty_personal_care',false),
 ('boutique','beaute_soins','beauty_personal_care',false),
 ('supermarche','beaute_soins','beauty_personal_care',false),
 ('shopping','importateur_marques','fashion_bags_jewellery',true),
 ('parfumerie','importateur_marques','branded_beauty',true),
 ('quincaillerie','importateur_marques','hardware_goods',true),
 ('ferme','agro_intrants','agricultural_inputs',false)
on conflict (retailer_profile_code, distributor_profile_code, product_family_code) do nothing;

create table if not exists bootik.bk_catalog_items (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  activity_id uuid not null,
  sku text not null,
  barcode text,
  display_name text not null,
  category_code text,
  brand text,
  base_unit_code text not null,
  is_serialized boolean not null default false,
  attributes jsonb not null default '{}'::jsonb,
  status text not null default 'active'
    check (status in ('active','inactive','archived')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  foreign key (activity_id, organization_id, app_id)
    references bootik.bk_activities(id, organization_id, app_id) on delete restrict,
  unique (id, organization_id, activity_id, app_id),
  unique (activity_id, sku)
);
create unique index if not exists bk_catalog_items_barcode_uq
  on bootik.bk_catalog_items(activity_id, barcode)
  where barcode is not null and barcode <> '';

create table if not exists bootik.bk_item_units (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  activity_id uuid not null,
  item_id uuid not null,
  unit_code text not null,
  unit_role text not null check (unit_role in ('base','purchase','storage','sale')),
  to_base_factor numeric(20,6) not null check (to_base_factor > 0),
  is_default boolean not null default false,
  created_at timestamptz not null default now(),
  foreign key (item_id, organization_id, activity_id, app_id)
    references bootik.bk_catalog_items(id, organization_id, activity_id, app_id) on delete restrict,
  unique (item_id, unit_code),
  unique (id, item_id, organization_id, activity_id, app_id)
);

create table if not exists bootik.bk_storage_locations (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  activity_id uuid not null,
  location_id uuid not null,
  parent_id uuid,
  location_code text not null,
  location_type text not null check (location_type in (
    'zone','department','aisle','shelf','rack','level','bin','counter',
    'cold_room','display_case','production_area','gas_cylinder_row','other'
  )),
  label text not null,
  created_at timestamptz not null default now(),
  foreign key (activity_id, location_id, organization_id, app_id)
    references bootik.bk_activity_locations(activity_id, location_id, organization_id, app_id) on delete restrict,
  foreign key (parent_id, organization_id, activity_id, location_id, app_id)
    references bootik.bk_storage_locations(id, organization_id, activity_id, location_id, app_id) on delete restrict,
  unique (id, organization_id, activity_id, location_id, app_id),
  unique (location_id, location_code)
);

create table if not exists bootik.bk_product_lots (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  activity_id uuid not null,
  item_id uuid not null,
  lot_code text not null,
  manufacture_date date,
  expires_at date,
  origin_label text,
  quality_state text not null default 'available'
    check (quality_state in ('available','quarantine','expired','recalled','damaged','destroyed')),
  created_at timestamptz not null default now(),
  foreign key (item_id, organization_id, activity_id, app_id)
    references bootik.bk_catalog_items(id, organization_id, activity_id, app_id) on delete restrict,
  unique (id, item_id, activity_id, organization_id, app_id),
  unique (item_id, lot_code),
  check (expires_at is null or manufacture_date is null or expires_at >= manufacture_date)
);

create table if not exists bootik.bk_inventory_balances (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  activity_id uuid not null,
  location_id uuid not null,
  item_id uuid not null,
  lot_id uuid,
  storage_location_id uuid,
  quantity_on_hand numeric(20,6) not null default 0 check (quantity_on_hand >= 0),
  quantity_reserved numeric(20,6) not null default 0 check (quantity_reserved >= 0),
  quantity_damaged numeric(20,6) not null default 0 check (quantity_damaged >= 0),
  unit_cost_fcfa numeric(20,6) check (unit_cost_fcfa is null or unit_cost_fcfa>=0),
  updated_at timestamptz not null default now(),
  foreign key (activity_id, location_id, organization_id, app_id)
    references bootik.bk_activity_locations(activity_id, location_id, organization_id, app_id) on delete restrict,
  foreign key (item_id, organization_id, activity_id, app_id)
    references bootik.bk_catalog_items(id, organization_id, activity_id, app_id) on delete restrict,
  foreign key (lot_id, item_id, activity_id, organization_id, app_id)
    references bootik.bk_product_lots(id, item_id, activity_id, organization_id, app_id) on delete restrict,
  foreign key (storage_location_id, organization_id, activity_id, location_id, app_id)
    references bootik.bk_storage_locations(id, organization_id, activity_id, location_id, app_id) on delete restrict,
  check (quantity_reserved <= quantity_on_hand)
);
create unique index if not exists bk_inventory_balances_without_lot_uq
  on bootik.bk_inventory_balances(
    organization_id, activity_id, location_id, item_id,
    coalesce(storage_location_id, '00000000-0000-0000-0000-000000000000'::uuid)
  )
  where lot_id is null;
create unique index if not exists bk_inventory_balances_with_lot_uq
  on bootik.bk_inventory_balances(
    organization_id, activity_id, location_id, item_id, lot_id,
    coalesce(storage_location_id, '00000000-0000-0000-0000-000000000000'::uuid)
  )
  where lot_id is not null;

create table if not exists bootik.bk_inventory_movements (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  activity_id uuid not null,
  location_id uuid not null,
  item_id uuid not null,
  lot_id uuid,
  movement_code text not null check (movement_code in (
    'opening','purchase_receipt','sale','sale_return','transfer_out','transfer_in',
    'production_consumption','production_output','loss','damage','write_off',
    'inventory_adjustment','customer_return','supplier_return','reservation','release'
  )),
  quantity_delta numeric(20,6) not null check (quantity_delta <> 0),
  unit_code text not null,
  source_reference text,
  idempotency_key text not null,
  actor_user_id uuid references auth.users(id) on delete restrict,
  reason text,
  occurred_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  foreign key (activity_id, location_id, organization_id, app_id)
    references bootik.bk_activity_locations(activity_id, location_id, organization_id, app_id) on delete restrict,
  foreign key (item_id, organization_id, activity_id, app_id)
    references bootik.bk_catalog_items(id, organization_id, activity_id, app_id) on delete restrict,
  foreign key (lot_id, item_id, activity_id, organization_id, app_id)
    references bootik.bk_product_lots(id, item_id, activity_id, organization_id, app_id) on delete restrict,
  foreign key (item_id, unit_code)
    references bootik.bk_item_units(item_id, unit_code) on delete restrict,
  unique (organization_id, idempotency_key)
);
comment on table bootik.bk_inventory_movements is
  'Append-only movement ledger. Future write APIs must reject rewrite/delete and use compensating movements.';

create table if not exists bootik.bk_customers (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  activity_id uuid not null,
  customer_ref text,
  display_name text not null,
  phone text,
  email text,
  consent_state text not null default 'unknown'
    check (consent_state in ('unknown','granted','withdrawn')),
  attributes jsonb not null default '{}'::jsonb,
  status text not null default 'active'
    check (status in ('active','inactive','blocked')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  foreign key (activity_id, organization_id, app_id)
    references bootik.bk_activities(id, organization_id, app_id) on delete restrict,
  unique (id, organization_id, activity_id, app_id),
  unique (activity_id, customer_ref)
);

create table if not exists bootik.bk_suppliers (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  activity_id uuid not null,
  supplier_ref text,
  display_name text not null,
  contact_name text,
  phone text,
  whatsapp_phone text,
  email text,
  payment_terms jsonb not null default '{}'::jsonb,
  status text not null default 'active'
    check (status in ('active','inactive','blocked')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  foreign key (activity_id, organization_id, app_id)
    references bootik.bk_activities(id, organization_id, app_id) on delete restrict,
  unique (id, organization_id, activity_id, app_id),
  unique (activity_id, supplier_ref)
);

create table if not exists bootik.bk_trade_links (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  buyer_organization_id uuid not null,
  buyer_activity_id uuid not null,
  seller_organization_id uuid not null,
  seller_activity_id uuid not null,
  compatibility_rule_id uuid not null
    references bootik.bk_profile_compatibility_rules(id) on delete restrict,
  status text not null default 'pending'
    check (status in ('pending','active','suspended','refused','closed')),
  created_at timestamptz not null default now(),
  activated_at timestamptz,
  closed_at timestamptz,
  foreign key (buyer_organization_id, app_id)
    references bootik.bk_organizations(organization_id, app_id) on delete restrict,
  foreign key (seller_organization_id, app_id)
    references bootik.bk_organizations(organization_id, app_id) on delete restrict,
  foreign key (buyer_activity_id, buyer_organization_id, app_id)
    references bootik.bk_activities(id, organization_id, app_id) on delete restrict,
  foreign key (seller_activity_id, seller_organization_id, app_id)
    references bootik.bk_activities(id, organization_id, app_id) on delete restrict,
  unique (buyer_activity_id, seller_activity_id),
  unique (id, buyer_organization_id, buyer_activity_id, seller_organization_id, seller_activity_id, app_id),
  check (buyer_organization_id <> seller_organization_id),
  check ((status = 'active' and activated_at is not null) or status <> 'active'),
  check ((status = 'closed' and closed_at is not null) or status <> 'closed')
);

create or replace function bootik.bk_assert_trade_activity_roles()
returns trigger
language plpgsql
security invoker
set search_path = pg_catalog, bootik
as $$
declare
  v_buyer_universe text;
  v_seller_universe text;
  v_buyer_profile text;
  v_seller_profile text;
  v_rule_buyer text;
  v_rule_seller text;
begin
  select universe_code, profile_code
    into v_buyer_universe, v_buyer_profile
  from bootik.bk_activities
  where id = new.buyer_activity_id
    and organization_id = new.buyer_organization_id
    and app_id = new.app_id;

  select universe_code, profile_code
    into v_seller_universe, v_seller_profile
  from bootik.bk_activities
  where id = new.seller_activity_id
    and organization_id = new.seller_organization_id
    and app_id = new.app_id;

  select retailer_profile_code, distributor_profile_code
    into v_rule_buyer, v_rule_seller
  from bootik.bk_profile_compatibility_rules
  where id = new.compatibility_rule_id
    and active;

  if v_buyer_universe is distinct from 'retailer'
     or v_seller_universe is distinct from 'distributor'
     or v_buyer_profile is distinct from v_rule_buyer
     or v_seller_profile is distinct from v_rule_seller then
    raise exception 'bootik_trade_profiles_not_compatible'
      using errcode = '23514';
  end if;
  return new;
end;
$$;

drop trigger if exists bk_trade_links_validate_profiles on bootik.bk_trade_links;
create trigger bk_trade_links_validate_profiles
before insert or update of buyer_activity_id, seller_activity_id,
  buyer_organization_id, seller_organization_id, app_id, compatibility_rule_id
on bootik.bk_trade_links
for each row execute function bootik.bk_assert_trade_activity_roles();

create table if not exists bootik.bk_trade_catalog_exposure (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  trade_link_id uuid not null,
  buyer_organization_id uuid not null,
  buyer_activity_id uuid not null,
  seller_organization_id uuid not null,
  seller_activity_id uuid not null,
  seller_item_id uuid not null,
  buyer_visible_name text,
  agreed_unit_price_fcfa bigint check (agreed_unit_price_fcfa is null or agreed_unit_price_fcfa >= 0),
  currency_code text not null default 'XAF' check (currency_code = 'XAF'),
  status text not null default 'hidden' check (status in ('hidden','visible','suspended')),
  published_at timestamptz,
  updated_at timestamptz not null default now(),
  foreign key (trade_link_id, buyer_organization_id, buyer_activity_id,
    seller_organization_id, seller_activity_id, app_id)
    references bootik.bk_trade_links(id, buyer_organization_id, buyer_activity_id,
      seller_organization_id, seller_activity_id, app_id) on delete restrict,
  foreign key (seller_item_id, seller_organization_id, seller_activity_id, app_id)
    references bootik.bk_catalog_items(id, organization_id, activity_id, app_id) on delete restrict,
  unique (trade_link_id, seller_item_id),
  unique (id, trade_link_id, seller_organization_id, seller_activity_id, app_id)
);

create table if not exists bootik.bk_reorder_policies (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  organization_id uuid not null,
  activity_id uuid not null,
  location_id uuid not null,
  item_id uuid not null,
  preferred_supplier_id uuid,
  preferred_trade_link_id uuid,
  preferred_distributor_organization_id uuid,
  preferred_distributor_activity_id uuid,
  minimum_quantity numeric(20,6) not null default 0 check (minimum_quantity >= 0),
  safety_quantity numeric(20,6) not null default 0 check (safety_quantity >= 0),
  target_quantity numeric(20,6) not null check (target_quantity > 0),
  auto_submit_enabled boolean not null default false,
  max_order_quantity numeric(20,6) check (max_order_quantity is null or max_order_quantity > 0),
  max_order_amount_fcfa bigint check (max_order_amount_fcfa is null or max_order_amount_fcfa > 0),
  updated_at timestamptz not null default now(),
  foreign key (activity_id, location_id, organization_id, app_id)
    references bootik.bk_activity_locations(activity_id, location_id, organization_id, app_id) on delete restrict,
  foreign key (item_id, organization_id, activity_id, app_id)
    references bootik.bk_catalog_items(id, organization_id, activity_id, app_id) on delete restrict,
  foreign key (preferred_supplier_id, organization_id, activity_id, app_id)
    references bootik.bk_suppliers(id, organization_id, activity_id, app_id) on delete restrict,
  foreign key (preferred_trade_link_id, organization_id, activity_id,
    preferred_distributor_organization_id, preferred_distributor_activity_id, app_id)
    references bootik.bk_trade_links(id, buyer_organization_id, buyer_activity_id,
      seller_organization_id, seller_activity_id, app_id) on delete restrict,
  check ((preferred_supplier_id is null) or (preferred_trade_link_id is null)),
  check (
    (preferred_trade_link_id is null and preferred_distributor_organization_id is null
      and preferred_distributor_activity_id is null)
    or
    (preferred_trade_link_id is not null and preferred_distributor_organization_id is not null
      and preferred_distributor_activity_id is not null)
  ),
  unique (id, app_id),
  unique (location_id, item_id)
);

create table if not exists bootik.bk_reorder_events (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  policy_id uuid not null,
  trigger_key text not null,
  trigger_code text not null check (trigger_code in ('low_stock','predicted_stockout','target_replenishment')),
  stock_available numeric(20,6) not null,
  suggested_quantity numeric(20,6) not null check (suggested_quantity > 0),
  state text not null default 'draft'
    check (state in ('draft','queued_offline','submitted','waiting_supplier_approval','ordered','dismissed','failed')),
  created_at timestamptz not null default now(),
  foreign key (policy_id, app_id)
    references bootik.bk_reorder_policies(id, app_id) on delete restrict,
  unique (id, app_id),
  unique (policy_id, trigger_key)
);

create table if not exists bootik.bk_trade_orders (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  trade_link_id uuid not null,
  buyer_organization_id uuid not null,
  buyer_activity_id uuid not null,
  seller_organization_id uuid not null,
  seller_activity_id uuid not null,
  reorder_event_id uuid,
  idempotency_key text not null,
  submit_mode text not null default 'manual'
    check (submit_mode in ('manual','auto_pending_supplier_approval')),
  status text not null default 'draft'
    check (status in (
      'draft','queued_offline','submitted','waiting_supplier_approval',
      'supplier_accepted','supplier_rejected','waiting_buyer_confirmation',
      'confirmed','preparing','partially_shipped','shipped','partially_delivered',
      'delivered','invoiced','partially_paid','paid','disputed',
      'return_requested','returned','cancelled'
    )),
  terms_changed_by_supplier boolean not null default false,
  supplier_approved_by uuid references auth.users(id) on delete restrict,
  supplier_approved_at timestamptz,
  buyer_confirmed_by uuid references auth.users(id) on delete restrict,
  buyer_confirmed_at timestamptz,
  requested_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  foreign key (trade_link_id, buyer_organization_id, buyer_activity_id,
    seller_organization_id, seller_activity_id, app_id)
    references bootik.bk_trade_links(id, buyer_organization_id, buyer_activity_id,
      seller_organization_id, seller_activity_id, app_id) on delete restrict,
  foreign key (reorder_event_id, app_id)
    references bootik.bk_reorder_events(id, app_id) on delete restrict,
  unique (id, app_id, trade_link_id, buyer_organization_id, buyer_activity_id,
    seller_organization_id, seller_activity_id),
  unique (trade_link_id, idempotency_key),
  check (
    status not in ('supplier_accepted','waiting_buyer_confirmation','confirmed',
      'preparing','partially_shipped','shipped','partially_delivered','delivered',
      'invoiced','partially_paid','paid')
    or (supplier_approved_by is not null and supplier_approved_at is not null)
  ),
  check (
    not terms_changed_by_supplier
    or status not in ('confirmed','preparing','partially_shipped','shipped',
      'partially_delivered','delivered','invoiced','partially_paid','paid')
    or (buyer_confirmed_by is not null and buyer_confirmed_at is not null)
  )
);

create table if not exists bootik.bk_trade_order_lines (
  id uuid primary key default gen_random_uuid(),
  app_id uuid not null references bootik.bk_app_registration(app_id) on delete restrict,
  trade_order_id uuid not null,
  trade_link_id uuid not null,
  buyer_organization_id uuid not null,
  buyer_activity_id uuid not null,
  seller_organization_id uuid not null,
  seller_activity_id uuid not null,
  seller_item_id uuid not null,
  requested_quantity numeric(20,6) not null check (requested_quantity > 0),
  accepted_quantity numeric(20,6) check (accepted_quantity is null or accepted_quantity >= 0),
  unit_code text not null,
  proposed_unit_price_fcfa bigint not null check (proposed_unit_price_fcfa >= 0),
  approved_unit_price_fcfa bigint check (approved_unit_price_fcfa is null or approved_unit_price_fcfa >= 0),
  change_note text,
  created_at timestamptz not null default now(),
  foreign key (trade_order_id, app_id, trade_link_id, buyer_organization_id,
    buyer_activity_id, seller_organization_id, seller_activity_id)
    references bootik.bk_trade_orders(id, app_id, trade_link_id, buyer_organization_id,
      buyer_activity_id, seller_organization_id, seller_activity_id) on delete restrict,
  foreign key (seller_item_id, seller_organization_id, seller_activity_id, app_id)
    references bootik.bk_catalog_items(id, organization_id, activity_id, app_id) on delete restrict
);

-- No policies, schema grants, or table grants are provided. A subsequent server
-- contract must implement role-aware RPC/Edge Functions and test isolation.
do $$
declare r record;
begin
  for r in
    select schemaname, tablename
    from pg_tables
    where schemaname = 'bootik'
  loop
    execute format('alter table %I.%I enable row level security', r.schemaname, r.tablename);
    execute format('alter table %I.%I force row level security', r.schemaname, r.tablename);
    execute format('revoke all on table %I.%I from public, anon, authenticated', r.schemaname, r.tablename);
  end loop;
end $$;

revoke all on all sequences in schema bootik from public, anon, authenticated;
revoke all on all functions in schema bootik from public, anon, authenticated;


-- Source: supabase/drafts/bootik_operations.sql
-- Isolated BOOTIK operational candidate; trusted server only, no hosted application.

create table bootik.bk_members (
 organization_id uuid not null, app_id uuid not null, user_id uuid not null references auth.users(id),
 role text not null check(role in ('promoteur','manager','staff')), active boolean not null default true,
 primary key(organization_id,app_id,user_id), foreign key(organization_id,app_id) references bootik.bk_organizations(organization_id,app_id)
);
create table bootik.bk_member_sites (
 organization_id uuid not null,app_id uuid not null,user_id uuid not null,location_id uuid not null,
 primary key(organization_id,app_id,user_id,location_id),
 foreign key(organization_id,app_id,user_id) references bootik.bk_members(organization_id,app_id,user_id),
 foreign key(location_id,organization_id,app_id) references bootik.bk_locations(id,organization_id,app_id)
);
-- Site-wide assignments remain explicit; restricted assignments need a matching activity.
alter table bootik.bk_member_sites add column activity_restricted boolean not null default false;
alter table bootik.bk_member_sites add column valid_from timestamptz,add column valid_until timestamptz,add constraint bk_member_site_period check(valid_from is null or valid_until is null or valid_from<valid_until);
create table bootik.bk_member_activity_scopes (
 organization_id uuid not null, app_id uuid not null, user_id uuid not null, location_id uuid not null, activity_id uuid not null,
 primary key(organization_id,app_id,user_id,location_id,activity_id),
 foreign key(organization_id,app_id,user_id,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
alter table bootik.bk_member_activity_scopes enable row level security;
alter table bootik.bk_member_activity_scopes force row level security;
revoke all on bootik.bk_member_activity_scopes from public,anon,authenticated;
create function bootik.bk_can_access_activity(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns boolean language sql stable security invoker set search_path=pg_catalog,bootik as $$
 select p_activity is not null and exists (
 select 1 from bootik.bk_member_sites s join bootik.bk_members m using(organization_id,app_id,user_id)
 where s.organization_id=p_org and s.app_id=p_app and s.user_id=p_actor and s.location_id=p_site and m.active and (s.valid_from is null or s.valid_from<=now()) and (s.valid_until is null or s.valid_until>now())
 and (not s.activity_restricted or exists (
 select 1 from bootik.bk_member_activity_scopes a where a.organization_id=p_org and a.app_id=p_app and a.user_id=p_actor and a.location_id=p_site and a.activity_id=p_activity)));
$$;
revoke all on function bootik.bk_can_access_activity(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;
create table bootik.bk_trials (
 organization_id uuid not null,app_id uuid not null,universe text not null check(universe in ('retailer','distributor')),
 plan text not null check(plan in ('access','premium')), activated_at timestamptz not null default now(),
 primary key(organization_id,app_id,universe),foreign key(organization_id,app_id) references bootik.bk_organizations(organization_id,app_id)
);
create table bootik.bk_sales (
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,
 actor uuid not null,idempotency_key text not null, balance_id uuid not null references bootik.bk_inventory_balances(id),
 quantity numeric(20,6) not null check(quantity>0),unit_price_fcfa bigint not null check(unit_price_fcfa>=0),
 total_fcfa bigint not null check(total_fcfa>=0), unit_cost_snapshot_fcfa numeric(20,6) check(unit_cost_snapshot_fcfa is null or unit_cost_snapshot_fcfa>=0),
 cost_of_goods_fcfa numeric generated always as (round(quantity*unit_cost_snapshot_fcfa)) stored,
 gross_margin_fcfa numeric generated always as (total_fcfa-round(quantity*unit_cost_snapshot_fcfa)) stored, created_at timestamptz not null default now(),
 unique(organization_id,app_id,idempotency_key),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id)
);
create table bootik.bk_support_requests (
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,app_id uuid not null,location_id uuid not null,actor uuid not null,
 kind text not null check(kind in ('ticket','audio','video','screen','camera','alert')),
 consent_at timestamptz, revoked_at timestamptz, created_at timestamptz not null default clock_timestamp(),
 state text not null default 'requested' check(state in ('requested','cancelled','closed')),
 check(kind not in ('audio','video','screen') or consent_at is not null),
 foreign key(organization_id,app_id,actor,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id)
);
create function bootik.bk_assert_scope(p_org uuid,p_app uuid,p_user uuid,p_site uuid,p_manager boolean default false)
returns void language plpgsql security invoker set search_path=pg_catalog,bootik as $$
begin
 if not exists(select 1 from bootik.bk_member_sites s join bootik.bk_members m using(organization_id,app_id,user_id)
 where s.organization_id=p_org and s.app_id=p_app and s.user_id=p_user and s.location_id=p_site and m.active and (s.valid_from is null or s.valid_from<=now()) and (s.valid_until is null or s.valid_until>now())
 and (not p_manager or m.role in ('promoteur','manager'))) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501'; end if;
end $$;
create function bootik.bk_quote(p_universe text,p_plan text,p_months integer)
returns bigint language plpgsql immutable security invoker set search_path=pg_catalog as $$
declare m bigint;
begin
 if p_months is null or p_months not in (1,12) then raise exception 'BOOTIK_INVALID_DURATION';end if;
 m:=case when p_universe='retailer' and p_plan='access' then 4000 when p_universe='retailer' and p_plan='premium' then 10000 when p_universe='distributor' and p_plan='access' then 10000 when p_universe='distributor' and p_plan='premium' then 25000 else null end;
 if m is null then raise exception 'BOOTIK_INVALID_OFFER';end if;
 return m * case when p_months=12 then 10 else 1 end;
end $$;
-- BOOTIK billing and canonical selling prices: trusted server contracts.
create table bootik.bk_paid_periods (
 id uuid primary key default gen_random_uuid(), organization_id uuid not null, app_id uuid not null,
 universe text not null check(universe in ('retailer','distributor')), plan text not null check(plan in ('access','premium')),
 months integer not null check(months in (1,12)), amount_fcfa bigint not null check(amount_fcfa>0),
 provider_reference text not null unique, starts_at timestamptz not null, ends_at timestamptz not null,
 revoked_at timestamptz, check(ends_at>starts_at),
 foreign key(organization_id,app_id) references bootik.bk_organizations(organization_id,app_id)
);
create function bootik.bk_start_trial(p_org uuid,p_app uuid,p_user uuid,p_site uuid,p_universe text,p_plan text)
returns timestamptz language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare v timestamptz;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_user,p_site,true);
 perform bootik.bk_quote(p_universe,p_plan,1);
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':trial:'||p_app::text,0));
 if exists(select 1 from bootik.bk_trials where organization_id=p_org and app_id=p_app and universe<>p_universe) then raise exception 'BOOTIK_TRIAL_ALREADY_USED';end if;
 insert into bootik.bk_trials(organization_id,app_id,universe,plan) values(p_org,p_app,p_universe,p_plan) on conflict do nothing;
 select activated_at+interval '72 hours' into v from bootik.bk_trials where organization_id=p_org and app_id=p_app and universe=p_universe;
 return v;
end $$;
create function bootik.bk_has_entitlement(p_org uuid,p_app uuid,p_universe text)
returns boolean language sql stable security invoker set search_path=pg_catalog,bootik as $$
 select exists(select 1 from bootik.bk_trials where organization_id=p_org and app_id=p_app and universe=p_universe and activated_at<=now() and now()<activated_at+interval '72 hours')
 or exists(select 1 from bootik.bk_paid_periods where organization_id=p_org and app_id=p_app and universe=p_universe and revoked_at is null and starts_at<=now() and now()<ends_at);
$$;
create function bootik.bk_confirm_paid_period(p_org uuid,p_app uuid,p_universe text,p_plan text,p_months integer,p_amount bigint,p_reference text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare v uuid; old bootik.bk_paid_periods%rowtype; start_time timestamptz;
begin
 if p_amount is distinct from bootik.bk_quote(p_universe,p_plan,p_months) or nullif(btrim(p_reference),'') is null then raise exception 'BOOTIK_PAYMENT_MISMATCH';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_universe,1));
 select * into old from bootik.bk_paid_periods where provider_reference=p_reference;
 if found then
 if (old.organization_id,old.app_id,old.universe,old.plan,old.months,old.amount_fcfa) is distinct from (p_org,p_app,p_universe,p_plan,p_months,p_amount) then raise exception 'BOOTIK_PAYMENT_CONFLICT';end if;
 return old.id;end if;
 select greatest(now(),coalesce(max(ends_at),now())) into start_time from bootik.bk_paid_periods where organization_id=p_org and app_id=p_app and universe=p_universe and revoked_at is null;
 insert into bootik.bk_paid_periods(organization_id,app_id,universe,plan,months,amount_fcfa,provider_reference,starts_at,ends_at)
 values(p_org,p_app,p_universe,p_plan,p_months,p_amount,p_reference,start_time,start_time+make_interval(months=>p_months)) returning id into v;
 return v;
end $$;
create table bootik.bk_sale_prices (
 item_id uuid not null, organization_id uuid not null, activity_id uuid not null, app_id uuid not null,
 unit_price_fcfa bigint not null check(unit_price_fcfa>=0),
 primary key(item_id,organization_id,activity_id,app_id),
 foreign key(item_id,organization_id,activity_id,app_id) references bootik.bk_catalog_items(id,organization_id,activity_id,app_id)
);
create function bootik.bk_cancel_support(p_org uuid,p_app uuid,p_user uuid,p_site uuid,p_request uuid)
returns boolean language plpgsql security invoker set search_path=pg_catalog,bootik as $$
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_user,p_site);
 update bootik.bk_support_requests set state='cancelled',revoked_at=clock_timestamp()
 where id=p_request and organization_id=p_org and app_id=p_app and actor=p_user and location_id=p_site and state='requested';
 return found;
end $$;

create function bootik.bk_record_sale(p_org uuid,p_app uuid,p_user uuid,p_site uuid,p_balance uuid,p_quantity numeric,p_price bigint,p_key text,p_cash_session uuid default null)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare b bootik.bk_inventory_balances%rowtype; old bootik.bk_sales%rowtype; v_id uuid; v_unit text; v_total numeric; v_universe text; v_price bigint;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_user,p_site);
 perform bootik.bk_assert_sale_resource(p_org,p_app,p_user,p_site,p_cash_session,(select activity_id from bootik.bk_inventory_balances where id=p_balance and organization_id=p_org and app_id=p_app and location_id=p_site));
 if p_quantity is null or p_quantity<=0 or p_quantity<>round(p_quantity,6) or p_price is null or p_price<0 or nullif(btrim(p_key),'') is null then raise exception 'BOOTIK_INVALID_SALE';end if;
 if not bootik.bk_can_access_activity(p_org,p_app,p_user,p_site,(select activity_id from bootik.bk_inventory_balances where id=p_balance and organization_id=p_org and app_id=p_app and location_id=p_site)) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_key,0));
 select * into old from bootik.bk_sales where organization_id=p_org and app_id=p_app and idempotency_key=p_key;
 if found then
 if (old.actor,old.location_id,old.balance_id,old.quantity,old.unit_price_fcfa) is distinct from (p_user,p_site,p_balance,p_quantity,p_price) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
 return old.id;end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':sale-item:'||p_site::text||':'||(select item_id::text from bootik.bk_inventory_balances where id=p_balance and organization_id=p_org and app_id=p_app and location_id=p_site),0));
 select * into b from bootik.bk_inventory_balances where id=p_balance and organization_id=p_org and app_id=p_app and location_id=p_site for update;
 if not found then raise exception 'BOOTIK_BALANCE_DENIED';end if;
 if not bootik.bk_resource_catalog(p_org,p_app,p_user,p_site,b.activity_id,b.storage_location_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select universe_code into v_universe from bootik.bk_activities a where a.id=b.activity_id and a.status='active';
 if not found then raise exception 'BOOTIK_ACTIVITY_INACTIVE';end if;
 if not bootik.bk_has_entitlement(p_org,p_app,v_universe) then raise exception 'BOOTIK_ENTITLEMENT_REQUIRED';end if;
 select unit_price_fcfa into v_price from bootik.bk_sale_prices where item_id=b.item_id and organization_id=p_org and activity_id=b.activity_id and app_id=p_app;
 if not found or v_price is distinct from p_price then raise exception 'BOOTIK_PRICE_MISMATCH';end if;
 if b.quantity_on_hand-b.quantity_reserved-b.quantity_damaged<p_quantity then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
 if b.lot_id is not null and not exists(select 1 from bootik.bk_product_lots l where l.id=b.lot_id and l.quality_state='available' and (l.expires_at is null or l.expires_at>=current_date)) then raise exception 'BOOTIK_LOT_UNAVAILABLE';end if;
 if exists(select 1 from bootik.bk_inventory_balances q join bootik.bk_product_lots l on l.id=q.lot_id left join bootik.bk_product_lots cur on cur.id=b.lot_id where q.organization_id=p_org and q.app_id=p_app and q.activity_id=b.activity_id and q.location_id=p_site and q.item_id=b.item_id and q.id<>b.id and bootik.bk_resource_catalog(p_org,p_app,p_user,p_site,q.activity_id,q.storage_location_id) and q.quantity_on_hand-q.quantity_reserved-q.quantity_damaged>0 and l.quality_state='available' and (l.expires_at is null or l.expires_at>=current_date) and (b.lot_id is null or (coalesce(l.expires_at,'infinity'::date),l.created_at,l.id,q.id)<(coalesce(cur.expires_at,'infinity'::date),cur.created_at,cur.id,b.id))) then raise exception 'BOOTIK_FEFO_REQUIRED';end if;
 select base_unit_code into v_unit from bootik.bk_catalog_items where id=b.item_id and status='active' and not is_serialized;
 if not found then raise exception 'BOOTIK_ITEM_UNAVAILABLE';end if;
 if lower(v_unit) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and p_quantity<>trunc(p_quantity) then raise exception 'BOOTIK_INVALID_SALE';end if;
 v_total:=p_quantity*p_price;if v_total<>round(v_total) then raise exception 'BOOTIK_FRACTIONAL_XAF';end if;
 insert into bootik.bk_sales(organization_id,app_id,activity_id,location_id,actor,idempotency_key,balance_id,quantity,unit_price_fcfa,total_fcfa,unit_cost_snapshot_fcfa)
 values(p_org,p_app,b.activity_id,p_site,p_user,p_key,p_balance,p_quantity,p_price,v_total::bigint,b.unit_cost_fcfa) returning id into v_id;
 update bootik.bk_inventory_balances set quantity_on_hand=quantity_on_hand-p_quantity,updated_at=now() where id=p_balance;
 insert into bootik.bk_inventory_movements(app_id,organization_id,activity_id,location_id,item_id,lot_id,movement_code,quantity_delta,unit_code,source_reference,idempotency_key,actor_user_id)
 values(p_app,p_org,b.activity_id,p_site,b.item_id,b.lot_id,'sale',-p_quantity,v_unit,v_id::text,'sale:'||p_key,p_user);
 return v_id;
end $$;
create function bootik.bk_request_support(p_org uuid,p_app uuid,p_user uuid,p_site uuid,p_kind text,p_consent boolean)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare v uuid;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_user,p_site,p_kind='camera');
 if p_kind in ('audio','video','screen') and p_consent is distinct from true then raise exception 'BOOTIK_CONSENT_REQUIRED';end if;
 insert into bootik.bk_support_requests(organization_id,app_id,location_id,actor,kind,consent_at)
 values(p_org,p_app,p_site,p_user,p_kind,case when p_consent is true then clock_timestamp() end) returning id into v;
 return v;
end $$;
-- Master data: adapted from NAXA Services validated inventory and supplier creation patterns.
create table bootik.bk_master_creation_receipts (
 organization_id uuid not null,app_id uuid not null,actor uuid not null,location_id uuid not null,activity_id uuid not null,
 request_id uuid not null,kind text not null check(kind in ('item','customer','supplier')),payload jsonb not null,entity_id uuid not null,created_at timestamptz not null default clock_timestamp(),
 primary key(organization_id,app_id,request_id),
 foreign key(organization_id,app_id,actor,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
create function bootik.bk_create_master(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_request uuid,p_kind text,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare v_universe text; v_id uuid; old bootik.bk_master_creation_receipts%rowtype; nm text; sku text; unit text; price bigint; phone text; wa text; mail text; terms integer; v_lot uuid; v_location uuid; v_lot_code text; v_expiry date; v_location_name text; v_min numeric; v_target numeric;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,p_activity) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select a.universe_code into v_universe from bootik.bk_activities a join bootik.bk_activity_locations al on (al.activity_id,al.organization_id,al.app_id)=(a.id,a.organization_id,a.app_id)
 where a.id=p_activity and a.organization_id=p_org and a.app_id=p_app and al.location_id=p_site and a.status='active';
 if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if not bootik.bk_has_entitlement(p_org,p_app,v_universe) then raise exception 'BOOTIK_ENTITLEMENT_REQUIRED';end if;
 if p_request is null or p_kind is null or p_kind not in ('item','customer','supplier') or jsonb_typeof(p_data) is distinct from 'object' then raise exception 'BOOTIK_MASTER_INVALID';end if;
 nm:=btrim(p_data->>'name');
 if nm is null or length(nm) not between 1 and 160 then raise exception 'BOOTIK_MASTER_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':master:'||p_request::text,0));
 select * into old from bootik.bk_master_creation_receipts where organization_id=p_org and app_id=p_app and request_id=p_request;
 if found then
  if (old.actor,old.location_id,old.activity_id,old.kind,old.payload) is distinct from (p_actor,p_site,p_activity,p_kind,p_data) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
  return old.entity_id;
 end if;
 if p_kind='item' then
  sku:=upper(btrim(p_data->>'sku'));unit:=btrim(p_data->>'unit');price:=(p_data->>'price_fcfa')::bigint;
  if sku is null or length(sku) not between 1 and 80 or unit is null or length(unit) not between 1 and 40 or price is null or price<0 or price>9007199254740991 then raise exception 'BOOTIK_MASTER_INVALID';end if;
  insert into bootik.bk_catalog_items(app_id,organization_id,activity_id,sku,display_name,base_unit_code,barcode,attributes,is_serialized) values(p_app,p_org,p_activity,sku,nm,unit,nullif(btrim(p_data->>'barcode'),''),coalesce(p_data->'attributes','{}'::jsonb),coalesce((p_data->>'is_serialized')::boolean,false)) returning id into v_id;
  insert into bootik.bk_item_units(app_id,organization_id,activity_id,item_id,unit_code,unit_role,to_base_factor,is_default) values(p_app,p_org,p_activity,v_id,unit,'base',1,true);
  v_lot_code:=nullif(btrim(p_data->>'lot_code'),''); v_location_name:=nullif(btrim(p_data->>'location'),'');
  v_expiry:=nullif(p_data->>'expiry','')::date;v_min:=coalesce((p_data->>'minimum_quantity')::numeric,0);v_target:=coalesce((p_data->>'target_quantity')::numeric,0);
  if length(coalesce(v_lot_code,''))>80 or length(coalesce(v_location_name,''))>160 or (v_expiry is not null and (v_lot_code is null or v_expiry<current_date)) or v_min<0 or v_target<v_min or v_min>1000000000 or v_target>1000000000 or v_min<>round(v_min,6) or v_target<>round(v_target,6) then raise exception 'BOOTIK_MASTER_INVALID';end if;
  if v_lot_code is not null then
   insert into bootik.bk_product_lots(app_id,organization_id,activity_id,item_id,lot_code,expires_at) values(p_app,p_org,p_activity,v_id,v_lot_code,v_expiry) returning id into v_lot;
  end if;
  if v_location_name is not null then
   insert into bootik.bk_storage_locations(app_id,organization_id,activity_id,location_id,location_code,location_type,label) values(p_app,p_org,p_activity,p_site,'BK-'||gen_random_uuid()::text,'other',v_location_name) returning id into v_location;
  end if;
  insert into bootik.bk_inventory_balances(app_id,organization_id,activity_id,location_id,item_id,lot_id,storage_location_id) values(p_app,p_org,p_activity,p_site,v_id,v_lot,v_location);
  if v_target>0 then insert into bootik.bk_reorder_policies(app_id,organization_id,activity_id,location_id,item_id,minimum_quantity,target_quantity) values(p_app,p_org,p_activity,p_site,v_id,v_min,v_target);end if;
  insert into bootik.bk_sale_prices(item_id,organization_id,activity_id,app_id,unit_price_fcfa) values(v_id,p_org,p_activity,p_app,price);
 else
  phone:=nullif(btrim(p_data->>'phone'),'');wa:=nullif(btrim(p_data->>'whatsapp'),'');mail:=nullif(btrim(p_data->>'email'),'');
  if length(coalesce(phone,''))>32 or length(coalesce(mail,''))>160 or (wa is not null and wa !~ '^[0-9]{9,15}$') then raise exception 'BOOTIK_MASTER_INVALID';end if;
  if p_kind='customer' then
   insert into bootik.bk_customers(app_id,organization_id,activity_id,display_name,phone,email) values(p_app,p_org,p_activity,nm,phone,mail) returning id into v_id;
  else
   terms:=(p_data->>'terms_days')::integer;
   if terms is null or terms not between 0 and 365 then raise exception 'BOOTIK_MASTER_INVALID';end if;
   insert into bootik.bk_suppliers(app_id,organization_id,activity_id,display_name,phone,whatsapp_phone,email,payment_terms) values(p_app,p_org,p_activity,nm,phone,wa,mail,jsonb_build_object('days',terms)) returning id into v_id;
  end if;
 end if;
 insert into bootik.bk_master_creation_receipts(organization_id,app_id,actor,location_id,activity_id,request_id,kind,payload,entity_id) values(p_org,p_app,p_actor,p_site,p_activity,p_request,p_kind,p_data,v_id);
 return v_id;
end $$;
do $$ declare r record;begin for r in select tablename from pg_tables where schemaname='bootik' loop
 execute format('alter table bootik.%I enable row level security',r.tablename);
 execute format('alter table bootik.%I force row level security',r.tablename);
 execute format('revoke all on table bootik.%I from public,anon,authenticated',r.tablename);
 end loop;end $$;
revoke all on all functions in schema bootik from public,anon,authenticated;
-- Shared billing pattern: capability checks are independent of the UI plan selected.
create function bootik.bk_effective_plan(p_org uuid,p_app uuid,p_universe text)
returns text language sql stable security invoker set search_path=pg_catalog,bootik as $$
 select plan from (
 select plan from bootik.bk_paid_periods where organization_id=p_org and app_id=p_app and universe=p_universe and revoked_at is null and starts_at<=now() and now()<ends_at
 union all
 select plan from bootik.bk_trials where organization_id=p_org and app_id=p_app and universe=p_universe and activated_at<=now() and now()<activated_at+interval '72 hours'
 ) p order by case when plan='premium' then 0 else 1 end limit 1;
$$;
-- Entitlement matrix BOOTIK-V1.1-20261126; change the version on any semantic change.
create function bootik.bk_has_capability(p_org uuid,p_app uuid,p_universe text,p_capability text)
returns boolean language sql stable security invoker set search_path=pg_catalog,bootik as $$
 select coalesce(case when p_capability in ('sales','stock','purchases','crm','finance','delivery','profile','exports','audit','security','ai_basic') then bootik.bk_effective_plan(p_org,p_app,p_universe) in ('access','premium')
 when p_capability in ('consolidation','advanced_delegation','advanced_forecast','automated_reorder','advanced_analytics') then bootik.bk_effective_plan(p_org,p_app,p_universe)='premium' else false end,false);
$$;
revoke all on function bootik.bk_effective_plan(uuid,uuid,text),bootik.bk_has_capability(uuid,uuid,text,text) from public,anon,authenticated;



-- Source: supabase/drafts/bootik_auth.sql
-- Isolated candidate. Runtime role provisioned by infrastructure, never by a client.

create table bootik.bk_credentials (
 organization_id uuid not null,app_id uuid not null,user_id uuid not null,identifier text not null unique,
 salt_hex text not null check(salt_hex ~ '^[0-9a-f]{32}$'),
 verifier_hex text not null check(verifier_hex ~ '^[0-9a-f]{128}$'),
 primary key(organization_id,app_id,user_id),
 foreign key(organization_id,app_id,user_id) references bootik.bk_members(organization_id,app_id,user_id)
);
create table bootik.bk_sessions (
 token_hash text primary key check(token_hash ~ '^[0-9a-f]{64}$'), organization_id uuid not null,app_id uuid not null,user_id uuid not null,
 expires_at timestamptz not null,revoked_at timestamptz,
 refresh_hash text unique check(refresh_hash ~ '^[0-9a-f]{64}$'),refresh_expires_at timestamptz,
 check((refresh_hash is null)=(refresh_expires_at is null)),
 foreign key(organization_id,app_id,user_id) references bootik.bk_members(organization_id,app_id,user_id)
);
create table bootik.bk_recovery_requests (
 id uuid primary key default gen_random_uuid(),identifier text not null,created_at timestamptz not null default now()
);
do $$ declare n text;begin foreach n in array array['bk_credentials','bk_sessions','bk_recovery_requests'] loop
 execute format('alter table bootik.%I enable row level security',n);
 execute format('alter table bootik.%I force row level security',n);
 execute format('revoke all on bootik.%I from public,anon,authenticated',n);
 end loop;end $$;
-- Reuse the NAXA Services active-device-session model with BOOTIK opaque tokens.
alter table bootik.bk_sessions add column device_session_id uuid not null default gen_random_uuid() unique;
alter table bootik.bk_sessions add column created_at timestamptz not null default clock_timestamp();
alter table bootik.bk_sessions add column installation_id uuid,add column platform text check(platform in ('android','web','test'));
create table bootik.bk_security_settings(
 organization_id uuid not null,app_id uuid not null,max_member_sessions integer not null default 2 check(max_member_sessions between 1 and 50),offline_minutes integer not null default 15 check(offline_minutes between 1 and 15),
 primary key(organization_id,app_id),foreign key(organization_id,app_id) references bootik.bk_organizations(organization_id,app_id)
);
create table bootik.bk_security_audit(
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,app_id uuid not null,actor uuid not null,site_id uuid,action text not null,target uuid,details jsonb not null default '{}'::jsonb,created_at timestamptz not null default clock_timestamp()
);
create table bootik.bk_admin_receipts(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,actor uuid not null,site_id uuid not null,payload jsonb not null,result jsonb not null,created_at timestamptz not null default clock_timestamp()
);
do $$ declare n text;begin foreach n in array array['bk_security_settings','bk_security_audit','bk_admin_receipts'] loop execute format('alter table bootik.%I enable row level security',n);execute format('alter table bootik.%I force row level security',n);execute format('revoke all on bootik.%I from public,anon,authenticated',n);end loop;end $$;
-- NAXA SERVICES recovery contract: no OTP, no email, temporary password delivered once.
alter table bootik.bk_recovery_requests add column processed_at timestamptz,add column handled_by uuid;
create table bootik.bk_password_controls(
 organization_id uuid not null,app_id uuid not null,user_id uuid not null,version bigint not null check(version>0),requires_change boolean not null,
 primary key(organization_id,app_id,user_id),foreign key(organization_id,app_id,user_id) references bootik.bk_members(organization_id,app_id,user_id)
);
alter table bootik.bk_password_controls enable row level security;alter table bootik.bk_password_controls force row level security;revoke all on bootik.bk_password_controls from public,anon,authenticated;
create function bootik.bk_issue_session(p_org uuid,p_app uuid,p_user uuid,p_hash text,p_refresh text,p_version bigint,p_install uuid,p_platform text)
returns table(expires_at timestamptz,device_session_id uuid) language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare lim integer;v_id uuid;v_exp timestamptz;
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
end $$;
-- Functional roles restrict existing coarse roles; no permission can enlarge the base SQL scope.
create table bootik.bk_member_functions(
 organization_id uuid not null,app_id uuid not null,user_id uuid not null,function_code text not null check(function_code in ('director','site_manager','stock_manager','buyer','cashier','accountant','auditor','delivery','territory_manager','sales','picker','collection','crm')),
 primary key(organization_id,app_id,user_id),foreign key(organization_id,app_id,user_id) references bootik.bk_members(organization_id,app_id,user_id)
);
alter table bootik.bk_member_functions enable row level security;alter table bootik.bk_member_functions force row level security;revoke all on bootik.bk_member_functions from public,anon,authenticated;
-- Scoped resource assignments do not imply whole-site access (NAXA Services scope contract).
create table bootik.bk_member_resource_rules(
 organization_id uuid not null,app_id uuid not null,user_id uuid not null,location_id uuid not null,
 resource_kind text not null check(resource_kind in ('register','workstation','storage','territory')),resources jsonb not null check(jsonb_typeof(resources)='array' and jsonb_array_length(resources)<=50),
 primary key(organization_id,app_id,user_id,location_id,resource_kind),foreign key(organization_id,app_id,user_id,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id) on delete cascade
);
create table bootik.bk_workstations(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,code text not null,label text not null,
 unique(organization_id,app_id,location_id,activity_id,code),foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
create table bootik.bk_territories(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,code text not null,label text not null,
 unique(organization_id,app_id,location_id,activity_id,code),foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
do $$ declare n text;begin foreach n in array array['bk_member_resource_rules','bk_workstations','bk_territories'] loop execute format('alter table bootik.%I enable row level security',n);execute format('alter table bootik.%I force row level security',n);execute format('revoke all on bootik.%I from public,anon,authenticated',n);end loop;end $$;
-- Cache scope fingerprint; not a secret or authorization token. Any changed assignment yields a different cache partition.
create function bootik.bk_scope_stamp(p_org uuid,p_app uuid,p_user uuid)
returns text language sql stable security invoker set search_path=pg_catalog,bootik as $$
 select md5(jsonb_build_object('role',m.role,'function',f.function_code,'sites',coalesce((select jsonb_agg(jsonb_build_object('id',s.location_id,'restricted',s.activity_restricted,'valid_from',s.valid_from,'valid_until',s.valid_until,'resource_rule',(select jsonb_agg(jsonb_build_object('kind',rr.resource_kind,'ids',rr.resources) order by rr.resource_kind) from bootik.bk_member_resource_rules rr where rr.organization_id=p_org and rr.app_id=p_app and rr.user_id=p_user and rr.location_id=s.location_id),'activities',coalesce((select jsonb_agg(a.activity_id order by a.activity_id) from bootik.bk_member_activity_scopes a where a.organization_id=p_org and a.app_id=p_app and a.user_id=p_user and a.location_id=s.location_id),'[]'::jsonb)) order by s.location_id) from bootik.bk_member_sites s where s.organization_id=p_org and s.app_id=p_app and s.user_id=p_user),'[]'::jsonb))::text)
 from bootik.bk_members m left join bootik.bk_member_functions f using(organization_id,app_id,user_id) where m.organization_id=p_org and m.app_id=p_app and m.user_id=p_user and m.active;
$$;
revoke all on function bootik.bk_scope_stamp(uuid,uuid,uuid) from public,anon,authenticated;
create function bootik.bk_permits_operation(p_org uuid,p_app uuid,p_user uuid,p_action text,p_payload jsonb)
returns boolean language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare f text;
begin
 select function_code into f from bootik.bk_member_functions where organization_id=p_org and app_id=p_app and user_id=p_user;
 if not found then return true;end if;
 if p_action in ('entitlement','security-state','support','support-cancel','approval-own-state','approval-execute','notification-list','notification-read','notification-preference') or (p_action='admin-action' and p_payload->>'kind'='session-revoke') then return true;end if;
 if f in ('director','site_manager') then return p_action in ('activities','catalog','team','dashboard','stock-health','stock-setup','master-create','partners','stock-template','stock-import-preview','stock-import-apply','sync-stock','sale','sync-sale','sync-item-sale','count-batch','transfer-ship','transfer-receive','transfers','purchases','purchase-create','purchase-receive','purchase-pay','cash-state','cash-action');end if;
 if f in ('stock_manager','picker') then return p_action in ('activities','catalog','stock-health','stock-setup','stock-template','stock-import-preview','stock-import-apply','sync-stock','count-batch','transfers','transfer-ship','transfer-receive') or (p_action='master-create' and p_payload->>'kind'='item');end if;
 if f='buyer' then return p_action in ('activities','catalog','partners','purchases','purchase-create','purchase-receive','stock-health') or (p_action='master-create' and p_payload->>'kind'='supplier');end if;
 if f='cashier' then return p_action in ('activities','catalog','cash-state','sale','sync-sale','sync-item-sale') or (p_action='cash-action' and p_payload->>'kind' in ('open','checkout'));end if;
 if f in ('accountant','auditor') then return p_action in ('activities','catalog','partners','dashboard','stock-health','purchases','transfers','cash-state');end if;
 if f in ('territory_manager','sales','delivery','collection','crm') then return p_action in ('activities','catalog');end if;
 return false;
end $$;
revoke all on function bootik.bk_permits_operation(uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
-- Site device limit: installation identifier is not a credential or hardware attestation.
create table bootik.bk_site_device_policy(
 organization_id uuid not null,app_id uuid not null,location_id uuid not null,max_devices integer not null default 2 check(max_devices between 1 and 50),
 primary key(organization_id,app_id,location_id),foreign key(location_id,organization_id,app_id) references bootik.bk_locations(id,organization_id,app_id)
);
create table bootik.bk_device_site_bindings(
 device_session_id uuid not null references bootik.bk_sessions(device_session_id),organization_id uuid not null,app_id uuid not null,location_id uuid not null,
 user_id uuid not null,created_at timestamptz not null default clock_timestamp(),
 primary key(device_session_id,location_id),foreign key(organization_id,app_id,user_id,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id) on delete cascade
);
alter table bootik.bk_site_device_policy enable row level security;alter table bootik.bk_site_device_policy force row level security;
alter table bootik.bk_device_site_bindings enable row level security;alter table bootik.bk_device_site_bindings force row level security;
revoke all on bootik.bk_site_device_policy,bootik.bk_device_site_bindings from public,anon,authenticated;
create function bootik.bk_bind_device_site(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_session uuid)
returns boolean language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare v_install uuid;lim integer;n integer;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site);
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':site-devices:'||p_site::text,0));
 select installation_id into v_install from bootik.bk_sessions where device_session_id=p_session and organization_id=p_org and app_id=p_app and user_id=p_actor and revoked_at is null and expires_at>now();
 if not found or v_install is null then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if exists(select 1 from bootik.bk_device_site_bindings d where d.device_session_id=p_session and d.location_id=p_site and d.organization_id=p_org and d.app_id=p_app and d.user_id=p_actor) then return true;end if;
 select coalesce((select max_devices from bootik.bk_site_device_policy where organization_id=p_org and app_id=p_app and location_id=p_site),2) into lim;
 select count(distinct s.installation_id) into n from bootik.bk_device_site_bindings d join bootik.bk_sessions s using(device_session_id) where d.organization_id=p_org and d.app_id=p_app and d.location_id=p_site and s.revoked_at is null and (s.expires_at>now() or s.refresh_expires_at>now()) and s.installation_id<>v_install;
 if n>=lim then raise exception 'BOOTIK_SITE_DEVICE_LIMIT' using errcode='42501';end if;
 insert into bootik.bk_device_site_bindings(device_session_id,organization_id,app_id,location_id,user_id) values(p_session,p_org,p_app,p_site,p_actor);
 if not exists(select 1 from bootik.bk_device_site_bindings d join bootik.bk_sessions s using(device_session_id) where d.organization_id=p_org and d.app_id=p_app and d.location_id=p_site and s.installation_id=v_install and d.device_session_id<>p_session) then
  insert into bootik.bk_security_audit(organization_id,app_id,actor,site_id,action,target,details) values(p_org,p_app,p_actor,p_site,'new-site-device',v_install,jsonb_build_object('device_session_id',p_session));
 end if;
 return true;
end $$;
revoke all on function bootik.bk_bind_device_site(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;
create function bootik.bk_admin_action(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_req uuid,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_admin_receipts%rowtype;target_user uuid;session_id uuid;k text;why text;role_name text;actor_role text;answer jsonb;activity uuid;restricted boolean;old_state jsonb;profile text;new_role text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site);
 if p_req is null or jsonb_typeof(p_data) is distinct from 'object' then raise exception 'BOOTIK_ADMIN_INVALID';end if;
 k:=p_data->>'kind';why:=btrim(coalesce(p_data->>'reason',''));
 if k not in ('session-revoke','member-scope','member-disable','session-limit','member-role','site-device-limit','offline-policy','member-period') or length(why) not between 3 and 500 then raise exception 'BOOTIK_ADMIN_INVALID';end if;
 select role into actor_role from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and active;
 if k='session-revoke' then
  session_id:=(p_data->>'device_session_id')::uuid;
  select user_id into target_user from bootik.bk_sessions s where s.device_session_id=session_id and s.organization_id=p_org and s.app_id=p_app;
  if not found or (target_user<>p_actor and (actor_role<>'promoteur' or exists(select 1 from bootik.bk_member_sites ms where ms.organization_id=p_org and ms.app_id=p_app and ms.user_id=target_user and not exists(select 1 from bootik.bk_member_sites mine where mine.organization_id=p_org and mine.app_id=p_app and mine.user_id=p_actor and mine.location_id=ms.location_id and not mine.activity_restricted)))) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select jsonb_build_object('revoked_at',revoked_at) into old_state from bootik.bk_sessions where device_session_id=session_id;
 elsif actor_role<>'promoteur' then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';
 elsif k in ('member-scope','member-disable','member-role','member-period') then
  target_user:=(p_data->>'member_id')::uuid;
  select role into role_name from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=target_user;
  if not found or target_user=p_actor or role_name='promoteur' or not exists(select 1 from bootik.bk_member_sites where organization_id=p_org and app_id=p_app and user_id=target_user and location_id=p_site) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if exists(select 1 from bootik.bk_member_sites ms where ms.organization_id=p_org and ms.app_id=p_app and ms.user_id=target_user and not exists(select 1 from bootik.bk_member_sites mine where mine.organization_id=p_org and mine.app_id=p_app and mine.user_id=p_actor and mine.location_id=ms.location_id and not mine.activity_restricted)) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select jsonb_build_object('role',m.role,'active',m.active,'function',f.function_code,'restricted',ms.activity_restricted,'valid_from',ms.valid_from,'valid_until',ms.valid_until,'activities',(select coalesce(jsonb_agg(sc.activity_id order by sc.activity_id),'[]'::jsonb) from bootik.bk_member_activity_scopes sc where sc.organization_id=p_org and sc.app_id=p_app and sc.user_id=target_user and sc.location_id=p_site)) into old_state from bootik.bk_members m join bootik.bk_member_sites ms using(organization_id,app_id,user_id) left join bootik.bk_member_functions f using(organization_id,app_id,user_id) where m.organization_id=p_org and m.app_id=p_app and m.user_id=target_user and ms.location_id=p_site;
 end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':admin:'||p_req::text,0));
 select * into old from bootik.bk_admin_receipts where id=p_req and organization_id=p_org and app_id=p_app;
 if found then
  if (old.actor,old.site_id,old.payload) is distinct from (p_actor,p_site,p_data) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.result;
 end if;
 if k='session-revoke' then
  update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where device_session_id=session_id and organization_id=p_org and app_id=p_app;
  answer:=jsonb_build_object('revoked',true,'device_session_id',session_id);
 elsif k='offline-policy' then
  if exists(select 1 from bootik.bk_locations l where l.organization_id=p_org and l.app_id=p_app and not exists(select 1 from bootik.bk_member_sites ms where ms.organization_id=p_org and ms.app_id=p_app and ms.user_id=p_actor and ms.location_id=l.id and not ms.activity_restricted)) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if (p_data->>'minutes')::integer not between 1 and 15 then raise exception 'BOOTIK_ADMIN_INVALID';end if;
  select jsonb_build_object('minutes',coalesce((select offline_minutes from bootik.bk_security_settings where organization_id=p_org and app_id=p_app),15)) into old_state;
  insert into bootik.bk_security_settings(organization_id,app_id,offline_minutes) values(p_org,p_app,(p_data->>'minutes')::integer) on conflict(organization_id,app_id) do update set offline_minutes=excluded.offline_minutes;
  answer:=jsonb_build_object('minutes',(p_data->>'minutes')::integer);
 elsif k='site-device-limit' then
  if not exists(select 1 from bootik.bk_member_sites where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site and not activity_restricted) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if (p_data->>'limit')::integer not between 1 and 50 then raise exception 'BOOTIK_ADMIN_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':site-devices:'||p_site::text,0));
  select jsonb_build_object('limit',coalesce((select max_devices from bootik.bk_site_device_policy where organization_id=p_org and app_id=p_app and location_id=p_site),2)) into old_state;
  if (select count(distinct s.installation_id) from bootik.bk_device_site_bindings d join bootik.bk_sessions s using(device_session_id) where d.organization_id=p_org and d.app_id=p_app and d.location_id=p_site and s.revoked_at is null and (s.expires_at>now() or s.refresh_expires_at>now()))>(p_data->>'limit')::integer then raise exception 'BOOTIK_REVOKE_DEVICES_FIRST';end if;
  insert into bootik.bk_site_device_policy(organization_id,app_id,location_id,max_devices) values(p_org,p_app,p_site,(p_data->>'limit')::integer) on conflict(organization_id,app_id,location_id) do update set max_devices=excluded.max_devices;
  answer:=jsonb_build_object('limit',(p_data->>'limit')::integer);
 elsif k='session-limit' then
  if exists(select 1 from bootik.bk_locations l where l.organization_id=p_org and l.app_id=p_app and not exists(select 1 from bootik.bk_member_sites ms where ms.organization_id=p_org and ms.app_id=p_app and ms.user_id=p_actor and ms.location_id=l.id and not ms.activity_restricted)) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select jsonb_build_object('limit',coalesce((select max_member_sessions from bootik.bk_security_settings where organization_id=p_org and app_id=p_app),2)) into old_state;
  if (p_data->>'limit')::integer not between 1 and 50 then raise exception 'BOOTIK_ADMIN_INVALID';end if;
  insert into bootik.bk_security_settings(organization_id,app_id,max_member_sessions) values(p_org,p_app,(p_data->>'limit')::integer) on conflict(organization_id,app_id) do update set max_member_sessions=excluded.max_member_sessions;
  answer:=jsonb_build_object('limit',(p_data->>'limit')::integer);
 elsif k='member-period' then
  if not exists(select 1 from bootik.bk_member_sites where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site and not activity_restricted) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  update bootik.bk_member_sites set valid_from=(p_data->>'valid_from')::timestamptz,valid_until=(p_data->>'valid_until')::timestamptz where organization_id=p_org and app_id=p_app and user_id=target_user and location_id=p_site;
  update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=p_org and app_id=p_app and user_id=target_user;
  answer:=jsonb_build_object('member_id',target_user,'valid_from',p_data->'valid_from','valid_until',p_data->'valid_until');
 elsif k='member-disable' then
  update bootik.bk_members set active=false where organization_id=p_org and app_id=p_app and user_id=target_user;
  update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=p_org and app_id=p_app and user_id=target_user;
  answer:=jsonb_build_object('disabled',true,'member_id',target_user);
 elsif k='member-role' then
  profile:=p_data->>'function_code';
  if profile is null or profile not in ('director','site_manager','stock_manager','buyer','cashier','accountant','auditor','delivery','territory_manager','sales','picker','collection','crm') then raise exception 'BOOTIK_ADMIN_INVALID';end if;
  new_role:=case when profile in ('cashier','delivery','sales','collection','crm') then 'staff' else 'manager' end;
  update bootik.bk_members set role=new_role where organization_id=p_org and app_id=p_app and user_id=target_user;
  insert into bootik.bk_member_functions(organization_id,app_id,user_id,function_code) values(p_org,p_app,target_user,profile) on conflict(organization_id,app_id,user_id) do update set function_code=excluded.function_code;
  update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=p_org and app_id=p_app and user_id=target_user;
  answer:=jsonb_build_object('member_id',target_user,'function_code',profile,'role',new_role);
 else
  if jsonb_typeof(p_data->'activities') is distinct from 'array' or jsonb_array_length(p_data->'activities')>22 then raise exception 'BOOTIK_ADMIN_INVALID';end if;
  if not exists(select 1 from bootik.bk_member_sites where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site and not activity_restricted) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  -- An empty restricted list means no activity, never implicit whole-site permission.
  for activity in select value::uuid from jsonb_array_elements_text(p_data->'activities') loop
   if not exists(select 1 from bootik.bk_activity_locations al where al.organization_id=p_org and al.app_id=p_app and al.location_id=p_site and al.activity_id=activity) or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,activity) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  end loop;
  update bootik.bk_member_sites set activity_restricted=true where organization_id=p_org and app_id=p_app and user_id=target_user and location_id=p_site;
  delete from bootik.bk_member_activity_scopes where organization_id=p_org and app_id=p_app and user_id=target_user and location_id=p_site;
  insert into bootik.bk_member_activity_scopes(organization_id,app_id,user_id,location_id,activity_id) select p_org,p_app,target_user,p_site,distinct_ids.id from (select distinct value::uuid as id from jsonb_array_elements_text(p_data->'activities')) distinct_ids;
  update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=p_org and app_id=p_app and user_id=target_user;
  answer:=jsonb_build_object('member_id',target_user,'restricted',true,'activities',p_data->'activities');
 end if;
 insert into bootik.bk_security_audit(organization_id,app_id,actor,site_id,action,target,details) values(p_org,p_app,p_actor,p_site,k,coalesce(session_id,target_user),jsonb_build_object('before',old_state,'after',answer,'reason',why));
 insert into bootik.bk_admin_receipts(id,organization_id,app_id,actor,site_id,payload,result) values(p_req,p_org,p_app,p_actor,p_site,p_data,answer);
 return answer;
end $$;
revoke all on function bootik.bk_issue_session(uuid,uuid,uuid,text,text,bigint,uuid,text),bootik.bk_admin_action(uuid,uuid,uuid,uuid,uuid,jsonb) from public,anon,authenticated;

create function bootik.bk_complete_recovery(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_request uuid,p_method text,p_note text,p_salt text,p_hash text)
returns boolean language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare target_user uuid;identifier_value text;processed timestamptz;target_role text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and role='promoteur' and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_method not in ('in_person','verified_internal') or p_note is null or length(btrim(p_note)) not between 10 and 500 or p_salt !~ '^[0-9a-f]{32}$' or p_hash !~ '^[0-9a-f]{128}$' then raise exception 'BOOTIK_RECOVERY_INVALID';end if;
 select c.user_id,c.identifier,m.role into target_user,identifier_value,target_role from bootik.bk_recovery_requests q join bootik.bk_credentials c on c.identifier=q.identifier join bootik.bk_members m using(organization_id,app_id,user_id) where q.id=p_request and c.organization_id=p_org and c.app_id=p_app and m.active;
 if not found or target_user=p_actor or target_role='promoteur' or not exists(select 1 from bootik.bk_member_sites where organization_id=p_org and app_id=p_app and user_id=target_user and location_id=p_site) or exists(select 1 from bootik.bk_member_sites ms where ms.organization_id=p_org and ms.app_id=p_app and ms.user_id=target_user and not exists(select 1 from bootik.bk_member_sites mine where mine.organization_id=p_org and mine.app_id=p_app and mine.user_id=p_actor and mine.location_id=ms.location_id and not mine.activity_restricted)) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':session:'||target_user::text,0));
 select processed_at into processed from bootik.bk_recovery_requests where id=p_request;
 if processed is not null then return false;end if;
 update bootik.bk_credentials set salt_hex=p_salt,verifier_hex=p_hash where organization_id=p_org and app_id=p_app and user_id=target_user;
 insert into bootik.bk_password_controls(organization_id,app_id,user_id,version,requires_change) values(p_org,p_app,target_user,1,true) on conflict(organization_id,app_id,user_id) do update set version=bootik.bk_password_controls.version+1,requires_change=true;
 update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=p_org and app_id=p_app and user_id=target_user;
 update bootik.bk_recovery_requests set processed_at=clock_timestamp(),handled_by=p_actor where identifier=identifier_value and processed_at is null;
 insert into bootik.bk_security_audit(organization_id,app_id,actor,site_id,action,target,details) values(p_org,p_app,p_actor,p_site,'recovery-complete',target_user,jsonb_build_object('request_id',p_request,'method',p_method,'note',btrim(p_note),'sessions_revoked',true));
 return true;
end $$;
create function bootik.bk_change_password(p_org uuid,p_app uuid,p_actor uuid,p_token_hash text,p_version bigint,p_salt text,p_hash text)
returns boolean language plpgsql security invoker set search_path=pg_catalog,bootik as $$
begin
 if p_salt !~ '^[0-9a-f]{32}$' or p_hash !~ '^[0-9a-f]{128}$' then raise exception 'BOOTIK_PASSWORD_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':session:'||p_actor::text,0));
 if not exists(select 1 from bootik.bk_sessions s join bootik.bk_members m using(organization_id,app_id,user_id) where s.token_hash=p_token_hash and s.organization_id=p_org and s.app_id=p_app and s.user_id=p_actor and s.revoked_at is null and s.expires_at>now() and m.active) or p_version is distinct from coalesce((select version from bootik.bk_password_controls where organization_id=p_org and app_id=p_app and user_id=p_actor),0) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 update bootik.bk_credentials set salt_hex=p_salt,verifier_hex=p_hash where organization_id=p_org and app_id=p_app and user_id=p_actor;
 insert into bootik.bk_password_controls(organization_id,app_id,user_id,version,requires_change) values(p_org,p_app,p_actor,1,false) on conflict(organization_id,app_id,user_id) do update set version=bootik.bk_password_controls.version+1,requires_change=false;
 update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=p_org and app_id=p_app and user_id=p_actor;
 insert into bootik.bk_security_audit(organization_id,app_id,actor,action,target,details) values(p_org,p_app,p_actor,'password-change',p_actor,jsonb_build_object('sessions_revoked',true));
 return true;
end $$;
revoke all on function bootik.bk_complete_recovery(uuid,uuid,uuid,uuid,uuid,text,text,text,text),bootik.bk_change_password(uuid,uuid,uuid,text,bigint,text,text) from public,anon,authenticated;

-- Family provisioning adapter. Only accepts an existing central Auth identity; no local auth.users creation.
create table bootik.bk_member_profiles(
 organization_id uuid not null,app_id uuid not null,user_id uuid not null,display_name text not null,central_event_id uuid not null unique,
 primary key(organization_id,app_id,user_id),foreign key(organization_id,app_id,user_id) references bootik.bk_members(organization_id,app_id,user_id)
);
create table bootik.bk_member_requests(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,location_id uuid not null,requested_by uuid not null,
 display_name text not null,function_code text not null,activities jsonb not null,reason text not null,state text not null default 'pending' check(state in ('pending','provisioned','refused')),created_at timestamptz not null default clock_timestamp(),completed_at timestamptz,member_id uuid,
 foreign key(organization_id,app_id,requested_by,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id)
);
create table bootik.bk_family_provision_events(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,central_actor_id uuid not null,payload jsonb not null,result jsonb not null,created_at timestamptz not null default clock_timestamp()
);
do $$ declare n text;begin foreach n in array array['bk_member_profiles','bk_member_requests','bk_family_provision_events'] loop execute format('alter table bootik.%I enable row level security',n);execute format('alter table bootik.%I force row level security',n);execute format('revoke all on bootik.%I from public,anon,authenticated',n);end loop;end $$;
create function bootik.bk_request_member(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_id uuid,p_name text,p_function text,p_activities jsonb,p_reason text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_member_requests%rowtype;v_act uuid;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if not exists(select 1 from bootik.bk_members m join bootik.bk_member_sites s using(organization_id,app_id,user_id) where m.organization_id=p_org and m.app_id=p_app and m.user_id=p_actor and m.role='promoteur' and s.location_id=p_site and not s.activity_restricted) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_id is null or length(btrim(coalesce(p_name,''))) not between 2 and 160 or length(btrim(coalesce(p_reason,''))) not between 3 and 500 or p_function not in ('director','site_manager','stock_manager','buyer','cashier','accountant','auditor','delivery','territory_manager','sales','picker','collection','crm') or jsonb_typeof(p_activities) is distinct from 'array' or jsonb_array_length(p_activities) not between 1 and 22 then raise exception 'BOOTIK_PROVISION_INVALID';end if;
 for v_act in select value::uuid from jsonb_array_elements_text(p_activities) loop
  if not exists(select 1 from bootik.bk_activity_locations al join bootik.bk_activities a on (a.id,a.organization_id,a.app_id)=(al.activity_id,al.organization_id,al.app_id) where al.organization_id=p_org and al.app_id=p_app and al.location_id=p_site and al.activity_id=v_act and a.status='active') or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,v_act) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 end loop;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':member-request:'||p_id::text,0));
 select * into old from bootik.bk_member_requests where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.requested_by,old.location_id,old.display_name,old.function_code,old.activities,old.reason) is distinct from (p_actor,p_site,btrim(p_name),p_function,p_activities,btrim(p_reason)) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 insert into bootik.bk_member_requests(id,organization_id,app_id,location_id,requested_by,display_name,function_code,activities,reason) values(p_id,p_org,p_app,p_site,p_actor,btrim(p_name),p_function,p_activities,btrim(p_reason));
 insert into bootik.bk_security_audit(organization_id,app_id,actor,site_id,action,target,details) values(p_org,p_app,p_actor,p_site,'member-request',p_id,jsonb_build_object('function',p_function,'activities',p_activities));
 return p_id;
end $$;
create function bootik.bk_family_provision(p_event uuid,p_central_actor uuid,p_payload jsonb,p_salt text,p_hash text)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare a uuid;o uuid;u uuid;s uuid;v uuid;rid uuid;k text;identifier_value text;name_value text;role_value text;f text;req bootik.bk_member_requests%rowtype;old bootik.bk_family_provision_events%rowtype;answer jsonb;v_act uuid;member_role text;activities jsonb;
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
end $$;
revoke all on function bootik.bk_request_member(uuid,uuid,uuid,uuid,uuid,text,text,jsonb,text),bootik.bk_family_provision(uuid,uuid,jsonb,text,text) from public,anon,authenticated;

-- NAXA Services inbox contract, adapted to a pull-based inbox of immutable BOOTIK audit events.
create table bootik.bk_notification_reads(
 organization_id uuid not null,app_id uuid not null,user_id uuid not null,event_id uuid not null references bootik.bk_security_audit(id),
 read_at timestamptz not null default clock_timestamp(),primary key(organization_id,app_id,user_id,event_id),
 foreign key(organization_id,app_id,user_id) references bootik.bk_members(organization_id,app_id,user_id)
);
create table bootik.bk_notification_preferences(
 organization_id uuid not null,app_id uuid not null,user_id uuid not null,approval_enabled boolean not null default true,
 primary key(organization_id,app_id,user_id),foreign key(organization_id,app_id,user_id) references bootik.bk_members(organization_id,app_id,user_id)
);
do $$ declare n text;begin foreach n in array array['bk_notification_reads','bk_notification_preferences'] loop execute format('alter table bootik.%I enable row level security',n);execute format('alter table bootik.%I force row level security',n);execute format('revoke all on bootik.%I from public,anon,authenticated',n);end loop;end $$;
create index bk_security_audit_inbox_idx on bootik.bk_security_audit(organization_id,app_id,site_id,created_at desc);

-- NAXA Services first-use routing, scoped to BOOTIK member; no implicit legal acceptance.
create table bootik.bk_onboarding(
 organization_id uuid not null,app_id uuid not null,user_id uuid not null,
 discovery_at timestamptz,tour_at timestamptz,primary key(organization_id,app_id,user_id),
 foreign key(organization_id,app_id,user_id) references bootik.bk_members(organization_id,app_id,user_id),
 check(tour_at is null or discovery_at is not null)
);
create table bootik.bk_legal_acceptances(
 organization_id uuid not null,app_id uuid not null,user_id uuid not null,document_kind text not null check(document_kind in ('terms','privacy')),
 version text not null,sha256 text not null check(sha256~'^[0-9a-f]{64}$'),locale text not null check(locale in ('fr','en','ff-CM')),accepted_at timestamptz not null default clock_timestamp(),
 primary key(organization_id,app_id,user_id,document_kind,version,sha256),
 foreign key(organization_id,app_id,user_id) references bootik.bk_members(organization_id,app_id,user_id)
);
do $$ declare n text;begin foreach n in array array['bk_onboarding','bk_legal_acceptances'] loop execute format('alter table bootik.%I enable row level security',n);execute format('alter table bootik.%I force row level security',n);execute format('revoke all on bootik.%I from public,anon,authenticated',n);end loop;end $$;
create function bootik.bk_onboarding_step(p_org uuid,p_app uuid,p_user uuid,p_step text)
returns void language plpgsql security invoker set search_path=pg_catalog,bootik as $$
begin
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_user and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_step='discovery' then
  insert into bootik.bk_onboarding(organization_id,app_id,user_id,discovery_at) values(p_org,p_app,p_user,clock_timestamp()) on conflict(organization_id,app_id,user_id) do nothing;
 elsif p_step='tour' then
  update bootik.bk_onboarding set tour_at=coalesce(tour_at,clock_timestamp()) where organization_id=p_org and app_id=p_app and user_id=p_user and discovery_at is not null;
  if not found then raise exception 'BOOTIK_DISCOVERY_REQUIRED';end if;
 else raise exception 'BOOTIK_INVALID_STEP';end if;
end $$;
revoke all on function bootik.bk_onboarding_step(uuid,uuid,uuid,text) from public,anon,authenticated;



-- Source: docs/bootik-n0/runtime-grants.sql
-- Test-only dedicated runtime role, NOT a production migration.
create role bootik_runtime nologin nosuperuser nocreatedb nocreaterole noinherit noreplication nobypassrls;
grant usage on schema bootik to bootik_runtime;
do $$ declare n text;begin foreach n in array array['bk_credentials','bk_sessions','bk_recovery_requests','bk_members','bk_member_sites','bk_locations','bk_activities','bk_trials','bk_paid_periods','bk_sale_prices','bk_sales','bk_catalog_items','bk_inventory_balances','bk_product_lots','bk_inventory_movements','bk_support_requests'] loop
 execute format('create policy bk_runtime_access on bootik.%I to bootik_runtime using (true) with check (true)',n);
 end loop;end $$;
grant select on bootik.bk_credentials,bootik.bk_sessions,bootik.bk_members,bootik.bk_member_sites,bootik.bk_locations,bootik.bk_activities,bootik.bk_trials,bootik.bk_paid_periods,bootik.bk_sale_prices,bootik.bk_sales,bootik.bk_catalog_items,bootik.bk_inventory_balances,bootik.bk_product_lots,bootik.bk_support_requests to bootik_runtime;
grant insert on bootik.bk_sessions,bootik.bk_recovery_requests,bootik.bk_trials,bootik.bk_sales,bootik.bk_inventory_movements,bootik.bk_support_requests to bootik_runtime;
grant update(revoked_at,token_hash,expires_at,refresh_hash,refresh_expires_at) on bootik.bk_sessions to bootik_runtime;
grant update(quantity_on_hand,updated_at) on bootik.bk_inventory_balances to bootik_runtime;
grant update(state,revoked_at) on bootik.bk_support_requests to bootik_runtime;
grant execute on function bootik.bk_assert_scope(uuid,uuid,uuid,uuid,boolean),bootik.bk_quote(text,text,integer),bootik.bk_start_trial(uuid,uuid,uuid,uuid,text,text),bootik.bk_has_entitlement(uuid,uuid,text),bootik.bk_record_sale(uuid,uuid,uuid,uuid,uuid,numeric,bigint,text,uuid),bootik.bk_request_support(uuid,uuid,uuid,uuid,text,boolean),bootik.bk_cancel_support(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;

-- Dedicated runtime can inspect scopes, never change assignments.
create policy bk_runtime_access on bootik.bk_member_activity_scopes for select to bootik_runtime using (true);
grant select on bootik.bk_member_activity_scopes to bootik_runtime;
grant execute on function bootik.bk_can_access_activity(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;

-- Master data: isolated runtime only, append-only creation receipts.
do $$ declare n text;begin foreach n in array array['bk_activity_locations','bk_item_units','bk_customers','bk_suppliers','bk_master_creation_receipts'] loop execute format('create policy bk_runtime_access on bootik.%I to bootik_runtime using (true) with check (true)',n);end loop;end $$;
grant select on bootik.bk_activity_locations,bootik.bk_customers,bootik.bk_suppliers,bootik.bk_master_creation_receipts to bootik_runtime;
grant insert on bootik.bk_catalog_items,bootik.bk_item_units,bootik.bk_inventory_balances,bootik.bk_sale_prices,bootik.bk_customers,bootik.bk_suppliers,bootik.bk_master_creation_receipts to bootik_runtime;
grant execute on function bootik.bk_create_master(uuid,uuid,uuid,uuid,uuid,uuid,text,jsonb) to bootik_runtime;

-- Catalog metadata grants for isolated BOOTIK runtime; no direct client rights.
create policy bk_runtime_access on bootik.bk_storage_locations to bootik_runtime using (true) with check (true);
create policy bk_runtime_access on bootik.bk_reorder_policies to bootik_runtime using (true) with check (true);
grant select,insert on bootik.bk_storage_locations,bootik.bk_reorder_policies to bootik_runtime;
grant insert on bootik.bk_product_lots to bootik_runtime;

grant select on bootik.bk_item_units to bootik_runtime;

grant update(unit_cost_fcfa) on bootik.bk_inventory_balances to bootik_runtime;

-- B01: distinct trusted admin connection. The ordinary ERP runtime never writes assignments.
create role bootik_security_runtime nologin nosuperuser nocreatedb nocreaterole noinherit noreplication nobypassrls;
grant usage on schema bootik to bootik_security_runtime;
do $$ declare n text;begin foreach n in array array['bk_security_settings','bk_security_audit','bk_member_functions'] loop execute format('create policy bk_runtime_access on bootik.%I to bootik_runtime using(true) with check(true)',n);end loop;end $$;
grant select on bootik.bk_security_settings,bootik.bk_security_audit,bootik.bk_member_functions to bootik_runtime;
grant insert on bootik.bk_security_audit to bootik_runtime;
grant execute on function bootik.bk_effective_plan(uuid,uuid,text),bootik.bk_has_capability(uuid,uuid,text,text),bootik.bk_issue_session(uuid,uuid,uuid,text,text,bigint,uuid,text),bootik.bk_permits_operation(uuid,uuid,uuid,text,jsonb) to bootik_runtime;
do $$ declare n text;begin foreach n in array array['bk_security_settings','bk_security_audit','bk_admin_receipts','bk_members','bk_member_sites','bk_member_activity_scopes','bk_member_functions','bk_locations','bk_activity_locations','bk_sessions'] loop execute format('create policy bk_security_access on bootik.%I to bootik_security_runtime using(true) with check(true)',n);end loop;end $$;
grant select on bootik.bk_security_settings,bootik.bk_security_audit,bootik.bk_admin_receipts,bootik.bk_members,bootik.bk_member_sites,bootik.bk_member_activity_scopes,bootik.bk_member_functions,bootik.bk_locations,bootik.bk_activity_locations,bootik.bk_sessions to bootik_security_runtime;
grant insert on bootik.bk_security_settings,bootik.bk_security_audit,bootik.bk_admin_receipts,bootik.bk_member_activity_scopes,bootik.bk_member_functions to bootik_security_runtime;
grant delete on bootik.bk_member_activity_scopes to bootik_security_runtime;
grant update(max_member_sessions) on bootik.bk_security_settings to bootik_security_runtime;
grant update(active,role) on bootik.bk_members to bootik_security_runtime;
grant update(activity_restricted) on bootik.bk_member_sites to bootik_security_runtime;
grant update(function_code) on bootik.bk_member_functions to bootik_security_runtime;
grant update(revoked_at) on bootik.bk_sessions to bootik_security_runtime;
grant execute on function bootik.bk_assert_scope(uuid,uuid,uuid,uuid,boolean),bootik.bk_can_access_activity(uuid,uuid,uuid,uuid,uuid),bootik.bk_admin_action(uuid,uuid,uuid,uuid,uuid,jsonb) to bootik_security_runtime;

-- Credential recovery: administration reads only identity columns, never the stored verifier/salt.
create policy bk_runtime_access on bootik.bk_password_controls for select to bootik_runtime using(true);
grant select on bootik.bk_password_controls to bootik_runtime;
create policy bk_security_access on bootik.bk_password_controls to bootik_security_runtime using(true) with check(true);
grant select,insert on bootik.bk_password_controls to bootik_security_runtime;
grant update(version,requires_change) on bootik.bk_password_controls to bootik_security_runtime;
create policy bk_security_access on bootik.bk_credentials to bootik_security_runtime using(true) with check(true);
grant select(organization_id,app_id,user_id,identifier) on bootik.bk_credentials to bootik_security_runtime;
grant update(salt_hex,verifier_hex) on bootik.bk_credentials to bootik_security_runtime;
create policy bk_security_access on bootik.bk_recovery_requests to bootik_security_runtime using(true) with check(true);
grant select on bootik.bk_recovery_requests to bootik_security_runtime;
grant update(processed_at,handled_by) on bootik.bk_recovery_requests to bootik_security_runtime;
grant execute on function bootik.bk_complete_recovery(uuid,uuid,uuid,uuid,uuid,text,text,text,text),bootik.bk_change_password(uuid,uuid,uuid,text,bigint,text,text) to bootik_security_runtime;

create policy bk_runtime_access on bootik.bk_site_device_policy for select to bootik_runtime using(true);
create policy bk_runtime_access on bootik.bk_device_site_bindings to bootik_runtime using(true) with check(true);
grant select on bootik.bk_site_device_policy,bootik.bk_device_site_bindings to bootik_runtime;
grant insert on bootik.bk_device_site_bindings to bootik_runtime;
grant execute on function bootik.bk_bind_device_site(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;
create policy bk_security_access on bootik.bk_site_device_policy to bootik_security_runtime using(true) with check(true);
create policy bk_security_access on bootik.bk_device_site_bindings for select to bootik_security_runtime using(true);
grant select,insert on bootik.bk_site_device_policy to bootik_security_runtime;
grant update(max_devices) on bootik.bk_site_device_policy to bootik_security_runtime;
grant select on bootik.bk_device_site_bindings to bootik_security_runtime;

-- A separate Family NAXA provisioner may attach pre-existing Auth identities, never create them.
create role bootik_provision_runtime nologin nosuperuser nocreatedb nocreaterole noinherit noreplication nobypassrls;
grant usage on schema bootik to bootik_provision_runtime;
do $$ declare n text;begin foreach n in array array['bk_app_registration','bk_organizations','bk_locations','bk_activities','bk_activity_locations','bk_members','bk_member_sites','bk_member_activity_scopes','bk_member_functions','bk_credentials','bk_password_controls','bk_member_profiles','bk_member_requests','bk_family_provision_events','bk_security_audit'] loop execute format('create policy bk_provision_access on bootik.%I to bootik_provision_runtime using(true) with check(true)',n);end loop;end $$;
grant select on bootik.bk_app_registration,bootik.bk_organizations,bootik.bk_locations,bootik.bk_activities,bootik.bk_activity_locations,bootik.bk_members,bootik.bk_member_sites,bootik.bk_member_requests,bootik.bk_family_provision_events to bootik_provision_runtime;
grant insert on bootik.bk_organizations,bootik.bk_locations,bootik.bk_activities,bootik.bk_activity_locations,bootik.bk_members,bootik.bk_member_sites,bootik.bk_member_activity_scopes,bootik.bk_member_functions,bootik.bk_credentials,bootik.bk_password_controls,bootik.bk_member_profiles,bootik.bk_family_provision_events,bootik.bk_security_audit to bootik_provision_runtime;
grant update(state,completed_at,member_id) on bootik.bk_member_requests to bootik_provision_runtime;
grant execute on function bootik.bk_family_provision(uuid,uuid,jsonb,text,text) to bootik_provision_runtime;
create policy bk_security_access on bootik.bk_member_requests to bootik_security_runtime using(true) with check(true);
create policy bk_security_access on bootik.bk_activities for select to bootik_security_runtime using(true);
grant select on bootik.bk_activities to bootik_security_runtime;
grant select,insert on bootik.bk_member_requests to bootik_security_runtime;
grant execute on function bootik.bk_request_member(uuid,uuid,uuid,uuid,uuid,text,text,jsonb,text) to bootik_security_runtime;
create policy bk_runtime_access on bootik.bk_member_profiles for select to bootik_runtime using(true);
grant select on bootik.bk_member_profiles to bootik_runtime;

grant update(offline_minutes) on bootik.bk_security_settings to bootik_security_runtime;
grant execute on function bootik.bk_scope_stamp(uuid,uuid,uuid) to bootik_runtime;

do $$ declare n text;begin foreach n in array array['bk_member_resource_rules','bk_workstations','bk_territories'] loop execute format('create policy bk_runtime_access on bootik.%I for select to bootik_runtime using(true)',n);execute format('create policy bk_security_access on bootik.%I to bootik_security_runtime using(true) with check(true)',n);end loop;end $$;
grant select on bootik.bk_member_resource_rules,bootik.bk_workstations,bootik.bk_territories to bootik_runtime;
grant select,insert on bootik.bk_member_resource_rules,bootik.bk_workstations,bootik.bk_territories to bootik_security_runtime;
grant update(resource_kind,resources) on bootik.bk_member_resource_rules to bootik_security_runtime;
create policy bk_security_access on bootik.bk_storage_locations for select to bootik_security_runtime using(true);
grant select on bootik.bk_storage_locations to bootik_security_runtime;

-- Central expansion and verified promoteur recovery: no read of password verifier and no auth.users write.
create policy bk_provision_access on bootik.bk_sessions to bootik_provision_runtime using(true) with check(true);
grant select(organization_id,app_id,user_id,revoked_at) on bootik.bk_sessions to bootik_provision_runtime;
grant update(revoked_at) on bootik.bk_sessions to bootik_provision_runtime;
grant select(organization_id,app_id,user_id) on bootik.bk_credentials to bootik_provision_runtime;
grant update(salt_hex,verifier_hex) on bootik.bk_credentials to bootik_provision_runtime;
grant select on bootik.bk_password_controls to bootik_provision_runtime;
grant update(version,requires_change) on bootik.bk_password_controls to bootik_provision_runtime;

create policy bk_runtime_access on bootik.bk_notification_reads to bootik_runtime using(true) with check(true);
create policy bk_runtime_access on bootik.bk_notification_preferences to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_notification_reads,bootik.bk_notification_preferences to bootik_runtime;
grant update(approval_enabled) on bootik.bk_notification_preferences to bootik_runtime;

grant update(valid_from,valid_until) on bootik.bk_member_sites to bootik_security_runtime;

create policy bk_runtime_onboarding on bootik.bk_onboarding to bootik_runtime using(true) with check(true);
create policy bk_runtime_legal on bootik.bk_legal_acceptances to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_onboarding,bootik.bk_legal_acceptances to bootik_runtime;
grant update(tour_at) on bootik.bk_onboarding to bootik_runtime;
grant execute on function bootik.bk_onboarding_step(uuid,uuid,uuid,text) to bootik_runtime;


-- Source: supabase/drafts/bootik_payments.sql
-- Candidate only. Separate payer/merchant proofs; no client can confirm a payment.

create table bootik.bk_payment_destinations (
 channel text primary key check(channel in ('mtn_momo','orange_money')),
 reference text not null check(length(reference) between 1 and 120), beneficiary text not null, instructions text not null default '',active boolean not null default true
);
create table bootik.bk_payment_intents (
 id uuid primary key default gen_random_uuid(), organization_id uuid not null,app_id uuid not null,user_id uuid not null,location_id uuid not null,
 universe text not null check(universe in ('retailer','distributor')),plan text not null check(plan in ('access','premium')),months integer not null check(months in (1,12)),
 amount_fcfa bigint not null check(amount_fcfa>0),channel text not null check(channel in ('mtn_momo','orange_money')),destination text not null,beneficiary text not null,instructions text not null,
 created_at timestamptz not null default now(),expires_at timestamptz not null,state text not null default 'awaiting_payment' check(state in ('awaiting_payment','awaiting_verification','confirmed','expired','refunded')),
 request_key uuid not null, paid_period_id uuid references bootik.bk_paid_periods(id),unique(organization_id,app_id,request_key),
 foreign key(organization_id,app_id,user_id,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id)
);
create table bootik.bk_payer_proofs (
 intent_id uuid primary key references bootik.bk_payment_intents(id),channel text not null,reference text not null check(reference ~ '^[A-Z0-9.-]{5,80}$'),
 amount_fcfa bigint not null,destination text not null,provider_at timestamptz not null,evidence_sha text not null unique check(evidence_sha ~ '^[0-9a-f]{64}$'),
 created_at timestamptz not null default now(),unique(channel,reference)
);
create table bootik.bk_merchant_devices (
 id uuid primary key default gen_random_uuid(),token_hash text not null unique check(token_hash ~ '^[0-9a-f]{64}$'),
 channel text not null references bootik.bk_payment_destinations(channel),destination text not null,active boolean not null default true
);
create table bootik.bk_merchant_proofs (
 id uuid primary key default gen_random_uuid(),device_id uuid not null references bootik.bk_merchant_devices(id),channel text not null,
 reference text not null check(reference ~ '^[A-Z0-9.-]{5,80}$'),amount_fcfa bigint not null check(amount_fcfa>0),destination text not null,
 provider_at timestamptz not null,evidence_sha text not null unique check(evidence_sha ~ '^[0-9a-f]{64}$'),
 created_at timestamptz not null default now(),unique(channel,reference)
);
create function bootik.bk_prepare_subscription(p_org uuid,p_app uuid,p_user uuid,p_site uuid,p_universe text,p_plan text,p_months int,p_channel text,p_key uuid)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare v uuid; d bootik.bk_payment_destinations%rowtype; old bootik.bk_payment_intents%rowtype;amount bigint;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_user,p_site,true);
 amount:=bootik.bk_quote(p_universe,p_plan,p_months);
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_universe,7));
 select * into old from bootik.bk_payment_intents where organization_id=p_org and app_id=p_app and request_key=p_key;
 if found then
  if (old.user_id,old.location_id,old.universe,old.plan,old.months,old.channel) is distinct from (p_user,p_site,p_universe,p_plan,p_months,p_channel) then raise exception 'BOOTIK_PAYMENT_INTENT_CONFLICT';end if;
  return old.id;
 end if;
 update bootik.bk_payment_intents set state='expired' where organization_id=p_org and app_id=p_app and universe=p_universe and ((state='awaiting_payment' and expires_at<=now()) or(state='awaiting_verification' and expires_at+interval '24 hours'<=now()));
 if exists(select 1 from bootik.bk_payment_intents where organization_id=p_org and app_id=p_app and universe=p_universe and state in ('awaiting_payment','awaiting_verification')) then raise exception 'BOOTIK_PAYMENT_PENDING';end if;
 select * into d from bootik.bk_payment_destinations where channel=p_channel and active;
 if not found then raise exception 'BOOTIK_DESTINATION_UNAVAILABLE';end if;
 insert into bootik.bk_payment_intents(organization_id,app_id,user_id,location_id,universe,plan,months,amount_fcfa,channel,destination,beneficiary,instructions,expires_at,request_key)
 values(p_org,p_app,p_user,p_site,p_universe,p_plan,p_months,amount,p_channel,d.reference,d.beneficiary,d.instructions,now()+interval '30 minutes',p_key) returning id into v;
 return v;
end $$;
create function bootik.bk_submit_debit(p_org uuid,p_app uuid,p_user uuid,p_site uuid,p_intent uuid,p_reference text,p_amount bigint,p_destination text,p_at timestamptz,p_sha text)
returns boolean language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare i bootik.bk_payment_intents%rowtype;old bootik.bk_payer_proofs%rowtype;r text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_user,p_site,true);
 select * into i from bootik.bk_payment_intents where id=p_intent and organization_id=p_org and app_id=p_app and user_id=p_user and location_id=p_site for update;
 if not found then raise exception 'BOOTIK_PAYMENT_DENIED';end if;
 r:=upper(btrim(p_reference));
 if r is null or r !~ '^[A-Z0-9.-]{5,80}$' or p_sha is null or p_sha !~ '^[0-9a-f]{64}$' or p_amount is distinct from i.amount_fcfa or p_destination is distinct from i.destination or p_at is null or p_at<i.created_at-interval '5 minutes' or p_at>i.expires_at+interval '5 minutes' or p_at>now()+interval '5 minutes' then raise exception 'BOOTIK_DEBIT_MISMATCH';end if;
 select * into old from bootik.bk_payer_proofs where intent_id=p_intent;
 if found then
  if (old.reference,old.amount_fcfa,old.destination,old.provider_at,old.evidence_sha) is distinct from (r,p_amount,p_destination,p_at,p_sha) then raise exception 'BOOTIK_DEBIT_CONFLICT';end if;
  return true;
 end if;
 if i.state<>'awaiting_payment' or i.expires_at+interval '24 hours'<=now() then raise exception 'BOOTIK_PAYMENT_INTENT_EXPIRED';end if;
 insert into bootik.bk_payer_proofs(intent_id,channel,reference,amount_fcfa,destination,provider_at,evidence_sha) values(p_intent,i.channel,r,p_amount,p_destination,p_at,p_sha);
 update bootik.bk_payment_intents set state='awaiting_verification' where id=p_intent;
 return true;
end $$;
create function bootik.bk_capture_credit(p_token_hash text,p_channel text,p_reference text,p_amount bigint,p_destination text,p_at timestamptz,p_sha text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare d bootik.bk_merchant_devices%rowtype;old bootik.bk_merchant_proofs%rowtype;v uuid;r text;
begin
 select * into d from bootik.bk_merchant_devices where token_hash=p_token_hash and channel=p_channel and destination=p_destination and active;
 if not found then raise exception 'BOOTIK_DEVICE_DENIED' using errcode='42501';end if;
 r:=upper(btrim(p_reference));
 if r is null or r !~ '^[A-Z0-9.-]{5,80}$' or p_sha is null or p_sha !~ '^[0-9a-f]{64}$' or p_amount is null or p_amount<=0 or p_at is null or p_at<now()-interval '24 hours' or p_at>now()+interval '5 minutes' then raise exception 'BOOTIK_CREDIT_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_channel||':'||r,8));
 select * into old from bootik.bk_merchant_proofs where channel=p_channel and reference=r;
 if found then
  if (old.device_id,old.amount_fcfa,old.destination,old.provider_at,old.evidence_sha) is distinct from (d.id,p_amount,p_destination,p_at,p_sha) then raise exception 'BOOTIK_CREDIT_CONFLICT';end if;
  return old.id;
 end if;
 insert into bootik.bk_merchant_proofs(device_id,channel,reference,amount_fcfa,destination,provider_at,evidence_sha) values(d.id,p_channel,r,p_amount,p_destination,p_at,p_sha) returning id into v;
 return v;
end $$;
create function bootik.bk_reconcile_subscription(p_intent uuid)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare i bootik.bk_payment_intents%rowtype;d bootik.bk_payer_proofs%rowtype;c bootik.bk_merchant_proofs%rowtype;v uuid;
begin
 select * into i from bootik.bk_payment_intents where id=p_intent for update;
 if not found then return null;end if;
 if i.state='confirmed' then return i.paid_period_id;end if;
 if i.state<>'awaiting_verification' or i.expires_at+interval '24 hours'<=now() then return null;end if;
 select * into d from bootik.bk_payer_proofs where intent_id=p_intent;
 if not found then return null;end if;
 select * into c from bootik.bk_merchant_proofs where channel=d.channel and reference=d.reference;
 if not found then return null;end if;
 if c.amount_fcfa<>d.amount_fcfa or c.destination<>d.destination or c.evidence_sha=d.evidence_sha or abs(extract(epoch from (c.provider_at-d.provider_at)))>1800 then return null;end if;
 v:=bootik.bk_confirm_paid_period(i.organization_id,i.app_id,i.universe,i.plan,i.months,i.amount_fcfa,i.channel||':'||d.reference);
 update bootik.bk_payment_intents set state='confirmed',paid_period_id=v where id=p_intent;
 return v;
end $$;
-- Full refund confirmation from a separately authorized billing integration.
-- This records an already verified refund; it never initiates a transfer.
create table bootik.bk_refund_receipts(
 intent_id uuid primary key references bootik.bk_payment_intents(id),channel text not null,
 original_reference text not null,refund_reference text not null,
 amount_fcfa bigint not null check(amount_fcfa>0),provider_at timestamptz not null,
 evidence_sha text not null unique check(evidence_sha ~ '^[0-9a-f]{64}$'),
 created_at timestamptz not null default clock_timestamp(),unique(channel,refund_reference)
);
create function bootik.bk_confirm_refund(p_intent uuid,p_channel text,p_original text,p_refund text,p_amount bigint,p_at timestamptz,p_sha text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare i bootik.bk_payment_intents%rowtype;d bootik.bk_payer_proofs%rowtype;old bootik.bk_refund_receipts%rowtype;
begin
 select * into i from bootik.bk_payment_intents where id=p_intent for update;
 if not found then raise exception 'BOOTIK_REFUND_UNKNOWN';end if;
 select * into d from bootik.bk_payer_proofs where intent_id=p_intent;
 if not found or p_channel is distinct from i.channel or p_original is distinct from d.reference or p_amount is distinct from i.amount_fcfa or p_refund is null or p_refund !~ '^[A-Z0-9.-]{5,80}$' or p_refund=p_original or p_sha is null or p_sha !~ '^[0-9a-f]{64}$' or p_sha=d.evidence_sha or p_at is null or p_at<d.provider_at or p_at>now()+interval '5 minutes' then raise exception 'BOOTIK_REFUND_MISMATCH';end if;
 select * into old from bootik.bk_refund_receipts where intent_id=p_intent;
 if found then
  if (old.channel,old.original_reference,old.refund_reference,old.amount_fcfa,old.provider_at,old.evidence_sha) is distinct from (p_channel,p_original,p_refund,p_amount,p_at,p_sha) then raise exception 'BOOTIK_REFUND_CONFLICT';end if;
  return i.paid_period_id;
 end if;
 if i.state<>'confirmed' or i.paid_period_id is null then raise exception 'BOOTIK_REFUND_NOT_CONFIRMED';end if;
 insert into bootik.bk_refund_receipts(intent_id,channel,original_reference,refund_reference,amount_fcfa,provider_at,evidence_sha) values(p_intent,p_channel,p_original,p_refund,p_amount,p_at,p_sha);
 update bootik.bk_paid_periods set revoked_at=clock_timestamp() where id=i.paid_period_id and organization_id=i.organization_id and app_id=i.app_id and revoked_at is null;
 if not found then raise exception 'BOOTIK_REFUND_PERIOD_INVALID';end if;
 update bootik.bk_payment_intents set state='refunded' where id=p_intent;
 return i.paid_period_id;
end $$;
alter table bootik.bk_refund_receipts enable row level security;
alter table bootik.bk_refund_receipts force row level security;
revoke all on bootik.bk_refund_receipts from public,anon,authenticated;
do $$ declare n text;begin foreach n in array array['bk_payment_destinations','bk_payment_intents','bk_payer_proofs','bk_merchant_devices','bk_merchant_proofs'] loop
 execute format('alter table bootik.%I enable row level security',n);
 execute format('alter table bootik.%I force row level security',n);
 execute format('revoke all on bootik.%I from public,anon,authenticated',n);
end loop;end $$;
revoke all on all functions in schema bootik from public,anon,authenticated;


-- Source: docs/bootik-n0/payment-grants.sql
-- Test-only separate merchant reconciliation role.
create role bootik_payment_runtime nologin nosuperuser nocreatedb nocreaterole noinherit noreplication nobypassrls;
grant usage on schema bootik to bootik_payment_runtime;
do $$ declare n text;begin foreach n in array array['bk_payment_destinations','bk_payment_intents','bk_payer_proofs'] loop
 execute format('create policy bk_runtime_access on bootik.%I to bootik_runtime using(true) with check(true)',n);
end loop;
foreach n in array array['bk_payment_intents','bk_payer_proofs','bk_merchant_devices','bk_merchant_proofs','bk_paid_periods'] loop
 execute format('create policy bk_payment_access on bootik.%I to bootik_payment_runtime using(true) with check(true)',n);
end loop;end $$;
grant select on bootik.bk_payment_destinations,bootik.bk_payment_intents,bootik.bk_payer_proofs to bootik_runtime;
grant insert on bootik.bk_payment_intents,bootik.bk_payer_proofs to bootik_runtime;
grant update(state) on bootik.bk_payment_intents to bootik_runtime;
grant execute on function bootik.bk_prepare_subscription(uuid,uuid,uuid,uuid,text,text,int,text,uuid),bootik.bk_submit_debit(uuid,uuid,uuid,uuid,uuid,text,bigint,text,timestamptz,text) to bootik_runtime;
grant select on bootik.bk_payment_intents,bootik.bk_payer_proofs,bootik.bk_merchant_devices,bootik.bk_merchant_proofs,bootik.bk_paid_periods to bootik_payment_runtime;
grant insert on bootik.bk_merchant_proofs,bootik.bk_paid_periods to bootik_payment_runtime;
grant update(state,paid_period_id) on bootik.bk_payment_intents to bootik_payment_runtime;
grant execute on function bootik.bk_capture_credit(text,text,text,bigint,text,timestamptz,text),bootik.bk_reconcile_subscription(uuid),bootik.bk_confirm_paid_period(uuid,uuid,text,text,int,bigint,text),bootik.bk_quote(text,text,int) to bootik_payment_runtime;

-- Refund role is distinct from both ordinary runtime and merchant capture/reconciliation.
create role bootik_refund_runtime nologin nosuperuser nocreatedb nocreaterole noinherit noreplication nobypassrls;
grant usage on schema bootik to bootik_refund_runtime;
do $$ declare n text;begin foreach n in array array['bk_payment_intents','bk_payer_proofs','bk_paid_periods','bk_refund_receipts'] loop execute format('create policy bk_refund_access on bootik.%I to bootik_refund_runtime using(true) with check(true)',n);end loop;end $$;
grant select on bootik.bk_payment_intents,bootik.bk_payer_proofs,bootik.bk_paid_periods,bootik.bk_refund_receipts to bootik_refund_runtime;
grant insert on bootik.bk_refund_receipts to bootik_refund_runtime;
grant update(state) on bootik.bk_payment_intents to bootik_refund_runtime;
grant update(revoked_at) on bootik.bk_paid_periods to bootik_refund_runtime;
grant execute on function bootik.bk_confirm_refund(uuid,text,text,text,bigint,timestamptz,text) to bootik_refund_runtime;


-- Source: supabase/drafts/bootik_stock_events.sql
-- Isolated stock-event candidate, inspired by NAXA transactional receipts and inventory adjustments.

create table bootik.bk_stock_event_receipts (
 id uuid primary key default gen_random_uuid(),organization_id uuid not null,app_id uuid not null,actor uuid not null,location_id uuid not null,
 event_id uuid not null,balance_id uuid not null references bootik.bk_inventory_balances(id),
 kind text not null check(kind in ('receipt','loss','count','opening')),quantity numeric(20,6) not null check(quantity>=0),
 expected_version text not null, reason text not null check(length(reason) between 3 and 500),
 before_qty numeric(20,6) not null,after_qty numeric(20,6) not null,landed_cost_fcfa bigint check(landed_cost_fcfa is null or landed_cost_fcfa>=0),before_unit_cost_fcfa numeric(20,6),after_unit_cost_fcfa numeric(20,6),created_at timestamptz not null default now(),
 unique(organization_id,app_id,event_id),
 foreign key(organization_id,app_id,actor,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id)
);
alter table bootik.bk_stock_event_receipts enable row level security;
alter table bootik.bk_stock_event_receipts force row level security;
revoke all on bootik.bk_stock_event_receipts from public,anon,authenticated;
create function bootik.bk_record_stock_event(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_balance uuid,p_event uuid,p_kind text,p_qty numeric,p_version text,p_reason text,p_landed_cost bigint default null)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare b bootik.bk_inventory_balances%rowtype;old bootik.bk_stock_event_receipts%rowtype;v_id uuid;v_next numeric;v_delta numeric;v_unit text;v_universe text;v_serial boolean;v_next_cost numeric;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if p_event is null or p_kind is null or p_kind not in ('receipt','loss','count','opening') or p_qty is null or p_qty<0 or p_qty>1000000000 or p_qty<>round(p_qty,6) or (p_kind<>'count' and p_qty=0) or p_version is null or length(p_version)>100 or p_reason is null or length(btrim(p_reason)) not between 3 and 500 then raise exception 'BOOTIK_STOCK_EVENT_INVALID';end if;
 if p_landed_cost is not null and (p_kind not in ('receipt','opening') or p_landed_cost<0 or p_landed_cost>9007199254740991) then raise exception 'BOOTIK_STOCK_EVENT_INVALID';end if;
 if not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,(select activity_id from bootik.bk_inventory_balances where id=p_balance and organization_id=p_org and app_id=p_app and location_id=p_site)) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if not bootik.bk_resource_gate(p_org,p_app,p_actor,p_site,'sync-stock','{}'::jsonb) or not bootik.bk_resource_allowed(p_org,p_app,p_actor,p_site,'storage',(select storage_location_id from bootik.bk_inventory_balances where id=p_balance and organization_id=p_org and app_id=p_app and location_id=p_site)) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':stock:'||p_event::text,0));
 select * into old from bootik.bk_stock_event_receipts where organization_id=p_org and app_id=p_app and event_id=p_event;
 if found then
  if (old.actor,old.location_id,old.balance_id,old.kind,old.quantity,old.expected_version,old.reason,old.landed_cost_fcfa) is distinct from (p_actor,p_site,p_balance,p_kind,p_qty,p_version,btrim(p_reason),p_landed_cost) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
  return old.id;
 end if;
 select * into b from bootik.bk_inventory_balances where id=p_balance and organization_id=p_org and app_id=p_app and location_id=p_site for update;
 if not found then raise exception 'BOOTIK_BALANCE_DENIED';end if;
 select universe_code into v_universe from bootik.bk_activities where id=b.activity_id and app_id=p_app and organization_id=p_org and status='active';
 if not found then raise exception 'BOOTIK_ACTIVITY_INACTIVE';end if;
 if not bootik.bk_has_entitlement(p_org,p_app,v_universe) then raise exception 'BOOTIK_ENTITLEMENT_REQUIRED';end if;
 select base_unit_code,is_serialized into v_unit,v_serial from bootik.bk_catalog_items where id=b.item_id and organization_id=p_org and app_id=p_app and activity_id=b.activity_id and status='active';
 if not found or v_serial then raise exception 'BOOTIK_ITEM_UNAVAILABLE';end if;
 if lower(v_unit) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and p_qty<>trunc(p_qty) then raise exception 'BOOTIK_STOCK_EVENT_INVALID';end if;
 if b.updated_at::text is distinct from p_version then raise exception 'BOOTIK_STOCK_VERSION_CONFLICT';end if;
 if p_kind='opening' and (b.quantity_on_hand<>0 or exists(select 1 from bootik.bk_inventory_movements m where m.organization_id=p_org and m.app_id=p_app and m.location_id=p_site and m.item_id=b.item_id)) then raise exception 'BOOTIK_OPENING_NOT_EMPTY';end if;
 if p_kind in ('receipt','opening') and b.lot_id is not null and not exists(select 1 from bootik.bk_product_lots l where l.id=b.lot_id and l.quality_state='available' and (l.expires_at is null or l.expires_at>=current_date)) then raise exception 'BOOTIK_LOT_UNAVAILABLE';end if;
 v_next:=case p_kind when 'opening' then p_qty when 'receipt' then b.quantity_on_hand+p_qty when 'loss' then b.quantity_on_hand-p_qty else p_qty end;
 if v_next<b.quantity_reserved+b.quantity_damaged then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
 v_delta:=v_next-b.quantity_on_hand;
 v_next_cost:=case when v_delta<=0 then b.unit_cost_fcfa when p_landed_cost is null or (b.quantity_on_hand>0 and b.unit_cost_fcfa is null) then null else round((b.quantity_on_hand*coalesce(b.unit_cost_fcfa,0)+p_landed_cost)/v_next,6) end;
 insert into bootik.bk_stock_event_receipts(organization_id,app_id,actor,location_id,event_id,balance_id,kind,quantity,expected_version,reason,before_qty,after_qty,landed_cost_fcfa,before_unit_cost_fcfa,after_unit_cost_fcfa)
 values(p_org,p_app,p_actor,p_site,p_event,p_balance,p_kind,p_qty,p_version,btrim(p_reason),b.quantity_on_hand,v_next,p_landed_cost,b.unit_cost_fcfa,v_next_cost) returning id into v_id;
 if v_delta<>0 then
  update bootik.bk_inventory_balances set quantity_on_hand=v_next,unit_cost_fcfa=v_next_cost,updated_at=clock_timestamp() where id=b.id;
  insert into bootik.bk_inventory_movements(app_id,organization_id,activity_id,location_id,item_id,lot_id,movement_code,quantity_delta,unit_code,source_reference,idempotency_key,actor_user_id,reason)
  values(p_app,p_org,b.activity_id,p_site,b.item_id,b.lot_id,case p_kind when 'opening' then 'opening' when 'receipt' then 'purchase_receipt' when 'loss' then 'loss' else 'inventory_adjustment' end,v_delta,v_unit,v_id::text,'stock:'||p_event::text,p_actor,btrim(p_reason));
 end if;
 return v_id;
end $$;
revoke all on function bootik.bk_record_stock_event(uuid,uuid,uuid,uuid,uuid,uuid,text,numeric,text,text,bigint) from public,anon,authenticated;
-- NAXA 194: all-or-nothing inventory count, using BOOTIK's existing per-balance event.
create table bootik.bk_count_batches(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,actor uuid not null,location_id uuid not null,activity_id uuid not null,
 reason text not null,lines jsonb not null,created_at timestamptz not null default clock_timestamp(),
 foreign key(organization_id,app_id,actor,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
alter table bootik.bk_count_batches enable row level security;
alter table bootik.bk_count_batches force row level security;
revoke all on bootik.bk_count_batches from public,anon,authenticated;
create function bootik.bk_count_batch(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_batch uuid,p_activity uuid,p_reason text,p_lines jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_count_batches%rowtype; x jsonb; n integer;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,p_activity) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_batch is null or jsonb_typeof(p_lines) is distinct from 'array' or p_reason is null or length(btrim(p_reason)) not between 3 and 500 then raise exception 'BOOTIK_BATCH_INVALID';end if;
 n:=jsonb_array_length(p_lines);if n not between 1 and 30 then raise exception 'BOOTIK_BATCH_INVALID';end if;
 if (select count(distinct j.value->>'balance_id') from jsonb_array_elements(p_lines) as j(value))<>n or (select count(distinct j.value->>'event_id') from jsonb_array_elements(p_lines) as j(value))<>n then raise exception 'BOOTIK_BATCH_DUPLICATE';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':count-batch:'||p_batch::text,0));
 select * into old from bootik.bk_count_batches where id=p_batch and organization_id=p_org and app_id=p_app;
 if found then
  if (old.actor,old.location_id,old.activity_id,old.reason,old.lines) is distinct from (p_actor,p_site,p_activity,btrim(p_reason),p_lines) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
  return old.id;
 end if;
 for x in select j from jsonb_array_elements(p_lines) j order by (j->>'balance_id')::uuid loop
  if not exists(select 1 from bootik.bk_inventory_balances b where b.id=(x->>'balance_id')::uuid and b.organization_id=p_org and b.app_id=p_app and b.location_id=p_site and b.activity_id=p_activity) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if exists(select 1 from bootik.bk_stock_event_receipts e where e.organization_id=p_org and e.app_id=p_app and e.event_id=(x->>'event_id')::uuid) then raise exception 'BOOTIK_BATCH_EVENT_REUSED';end if;
  perform bootik.bk_record_stock_event(p_org,p_app,p_actor,p_site,(x->>'balance_id')::uuid,(x->>'event_id')::uuid,'count',(x->>'quantity')::numeric,x->>'expected_version',btrim(p_reason));
 end loop;
 insert into bootik.bk_count_batches values(p_batch,p_org,p_app,p_actor,p_site,p_activity,btrim(p_reason),p_lines);
 return p_batch;
end $$;
revoke all on function bootik.bk_count_batch(uuid,uuid,uuid,uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;
-- NAXA 207 pattern adapted: shipment and receipt are separate events, no destination increment before receipt.
create table bootik.bk_stock_transfers(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,item_id uuid not null,lot_id uuid,source_site uuid not null,destination_site uuid not null,source_balance uuid not null,
 shipped_by uuid not null,unit_cost_snapshot_fcfa numeric(20,6) check(unit_cost_snapshot_fcfa is null or unit_cost_snapshot_fcfa>=0),quantity numeric(20,6) not null check(quantity>0),received numeric(20,6) not null default 0 check(received>=0 and received<=quantity),reason text not null,expected_version text not null,
 shipped_at timestamptz not null default clock_timestamp(),check(source_site<>destination_site),
 foreign key(activity_id,source_site,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(activity_id,destination_site,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
create table bootik.bk_transfer_receipts(
 id uuid primary key,transfer_id uuid not null references bootik.bk_stock_transfers(id),actor uuid not null,quantity numeric(20,6) not null check(quantity>0),reason text not null,created_at timestamptz not null default clock_timestamp()
);
alter table bootik.bk_stock_transfers enable row level security;alter table bootik.bk_stock_transfers force row level security;
alter table bootik.bk_transfer_receipts enable row level security;alter table bootik.bk_transfer_receipts force row level security;
revoke all on bootik.bk_stock_transfers,bootik.bk_transfer_receipts from public,anon,authenticated;
create function bootik.bk_ship_transfer(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_dest uuid,p_balance uuid,p_id uuid,p_qty numeric,p_version text,p_reason text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare b bootik.bk_inventory_balances%rowtype;old bootik.bk_stock_transfers%rowtype;u text; universe text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if p_id is null or p_dest is null or p_dest=p_site or p_qty is null or p_qty<=0 or p_qty>1000000000 or p_qty<>round(p_qty,6) or p_version is null or length(p_version)>100 or p_reason is null or length(btrim(p_reason)) not between 3 and 500 then raise exception 'BOOTIK_TRANSFER_INVALID';end if;
 select * into b from bootik.bk_inventory_balances where id=p_balance and organization_id=p_org and app_id=p_app and location_id=p_site;
 if not found or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,b.activity_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if not exists(select 1 from bootik.bk_activity_locations where activity_id=b.activity_id and location_id=p_dest and organization_id=p_org and app_id=p_app) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':transfer:'||p_id::text,0));
 select * into old from bootik.bk_stock_transfers where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.shipped_by,old.source_site,old.destination_site,old.source_balance,old.quantity,old.expected_version,old.reason) is distinct from (p_actor,p_site,p_dest,p_balance,p_qty,p_version,btrim(p_reason)) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 select * into b from bootik.bk_inventory_balances where id=p_balance and organization_id=p_org and app_id=p_app and location_id=p_site for update;
 if not found or b.updated_at::text is distinct from p_version then raise exception 'BOOTIK_STOCK_VERSION_CONFLICT';end if;
 select universe_code into universe from bootik.bk_activities where id=b.activity_id and organization_id=p_org and app_id=p_app and status='active';
 if not found or not bootik.bk_has_entitlement(p_org,p_app,universe) then raise exception 'BOOTIK_ENTITLEMENT_REQUIRED';end if;
 select base_unit_code into u from bootik.bk_catalog_items where id=b.item_id and organization_id=p_org and app_id=p_app and activity_id=b.activity_id and status='active' and not is_serialized;
 if not found then raise exception 'BOOTIK_ITEM_UNAVAILABLE';end if;
 if lower(u) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and p_qty<>trunc(p_qty) then raise exception 'BOOTIK_TRANSFER_INVALID';end if;
 if b.quantity_on_hand-b.quantity_reserved-b.quantity_damaged<p_qty then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
 if b.lot_id is not null and not exists(select 1 from bootik.bk_product_lots where id=b.lot_id and quality_state='available' and (expires_at is null or expires_at>=current_date)) then raise exception 'BOOTIK_LOT_UNAVAILABLE';end if;
 insert into bootik.bk_stock_transfers(id,organization_id,app_id,activity_id,item_id,lot_id,source_site,destination_site,source_balance,shipped_by,unit_cost_snapshot_fcfa,quantity,reason,expected_version) values(p_id,p_org,p_app,b.activity_id,b.item_id,b.lot_id,p_site,p_dest,b.id,p_actor,b.unit_cost_fcfa,p_qty,btrim(p_reason),p_version);
 update bootik.bk_inventory_balances set quantity_on_hand=quantity_on_hand-p_qty,updated_at=clock_timestamp() where id=b.id;
 insert into bootik.bk_inventory_movements(app_id,organization_id,activity_id,location_id,item_id,lot_id,movement_code,quantity_delta,unit_code,source_reference,idempotency_key,actor_user_id,reason) values(p_app,p_org,b.activity_id,p_site,b.item_id,b.lot_id,'transfer_out',-p_qty,u,p_id::text,'transfer-out:'||p_id::text,p_actor,btrim(p_reason));
 return p_id;
end $$;
create function bootik.bk_receive_transfer(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_transfer uuid,p_id uuid,p_qty numeric,p_reason text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare t bootik.bk_stock_transfers%rowtype;old bootik.bk_transfer_receipts%rowtype;u text;universe text;v_balance uuid;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if p_id is null or p_qty is null or p_qty<=0 or p_qty<>round(p_qty,6) or p_reason is null or length(btrim(p_reason)) not between 3 and 500 then raise exception 'BOOTIK_TRANSFER_INVALID';end if;
 select * into t from bootik.bk_stock_transfers where id=p_transfer and organization_id=p_org and app_id=p_app and destination_site=p_site for update;
 if not found or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,t.activity_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select * into old from bootik.bk_transfer_receipts where id=p_id and transfer_id=p_transfer;
 if found then
  if (old.actor,old.quantity,old.reason) is distinct from (p_actor,p_qty,btrim(p_reason)) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 if t.received+p_qty>t.quantity then raise exception 'BOOTIK_TRANSFER_OVERRECEIPT';end if;
 select universe_code into universe from bootik.bk_activities where id=t.activity_id and organization_id=p_org and app_id=p_app and status='active';
 if not found or not bootik.bk_has_entitlement(p_org,p_app,universe) then raise exception 'BOOTIK_ENTITLEMENT_REQUIRED';end if;
 select base_unit_code into u from bootik.bk_catalog_items where id=t.item_id and organization_id=p_org and app_id=p_app and activity_id=t.activity_id and not is_serialized;
 if not found then raise exception 'BOOTIK_ITEM_UNAVAILABLE';end if;
 if lower(u) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and p_qty<>trunc(p_qty) then raise exception 'BOOTIK_TRANSFER_INVALID';end if;
 -- Destination staging balance: no silent merge with a different lot or physical location.
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':incoming:'||p_site::text||':'||t.item_id::text||':'||coalesce(t.lot_id::text,''),0));
 select id into v_balance from bootik.bk_inventory_balances where organization_id=p_org and app_id=p_app and activity_id=t.activity_id and location_id=p_site and item_id=t.item_id and lot_id is not distinct from t.lot_id and storage_location_id is null for update;
 if not found then insert into bootik.bk_inventory_balances(app_id,organization_id,activity_id,location_id,item_id,lot_id) values(p_app,p_org,t.activity_id,p_site,t.item_id,t.lot_id) returning id into v_balance;end if;
 insert into bootik.bk_transfer_receipts(id,transfer_id,actor,quantity,reason) values(p_id,p_transfer,p_actor,p_qty,btrim(p_reason));
 update bootik.bk_stock_transfers set received=received+p_qty where id=t.id;
 update bootik.bk_inventory_balances set unit_cost_fcfa=case when t.unit_cost_snapshot_fcfa is null or (quantity_on_hand>0 and unit_cost_fcfa is null) then null else round((quantity_on_hand*coalesce(unit_cost_fcfa,0)+p_qty*t.unit_cost_snapshot_fcfa)/(quantity_on_hand+p_qty),6) end,quantity_on_hand=quantity_on_hand+p_qty,updated_at=clock_timestamp() where id=v_balance;
 insert into bootik.bk_inventory_movements(app_id,organization_id,activity_id,location_id,item_id,lot_id,movement_code,quantity_delta,unit_code,source_reference,idempotency_key,actor_user_id,reason) values(p_app,p_org,t.activity_id,p_site,t.item_id,t.lot_id,'transfer_in',p_qty,u,t.id::text,'transfer-in:'||p_id::text,p_actor,btrim(p_reason));
 return p_id;
end $$;
revoke all on function bootik.bk_ship_transfer(uuid,uuid,uuid,uuid,uuid,uuid,uuid,numeric,text,text),bootik.bk_receive_transfer(uuid,uuid,uuid,uuid,uuid,uuid,numeric,text) from public,anon,authenticated;

-- Atomic create-only import; an existing quantity is never overwritten.
create table bootik.bk_stock_imports(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,actor uuid not null,location_id uuid not null,activity_id uuid not null,
 rows jsonb not null,result jsonb not null,created_at timestamptz not null default clock_timestamp(),
 foreign key(organization_id,app_id,actor,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
alter table bootik.bk_stock_imports enable row level security;alter table bootik.bk_stock_imports force row level security;
revoke all on bootik.bk_stock_imports from public,anon,authenticated;
create function bootik.bk_apply_stock_import(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_batch uuid,p_rows jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,bootik as $$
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
end $$;
revoke all on function bootik.bk_apply_stock_import(uuid,uuid,uuid,uuid,uuid,uuid,jsonb) from public,anon,authenticated;

-- NAXA FEFO allocation with BOOTIK scope, base-unit conversions and immutable grouped receipt.
create table bootik.bk_item_sale_groups(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,actor uuid not null,location_id uuid not null,activity_id uuid not null,item_id uuid not null,
 unit_code text not null,quantity numeric(20,6) not null,base_factor numeric(20,6) not null,base_price bigint not null,allocations jsonb not null,created_at timestamptz not null default clock_timestamp(),
 foreign key(organization_id,app_id,actor,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
create table bootik.bk_stock_setup_receipts(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,actor uuid not null,location_id uuid not null,item_id uuid not null,kind text not null,payload jsonb not null,result_id uuid not null,created_at timestamptz not null default clock_timestamp(),
 foreign key(organization_id,app_id,actor,location_id) references bootik.bk_member_sites(organization_id,app_id,user_id,location_id)
);
alter table bootik.bk_item_sale_groups enable row level security;alter table bootik.bk_item_sale_groups force row level security;
alter table bootik.bk_stock_setup_receipts enable row level security;alter table bootik.bk_stock_setup_receipts force row level security;
revoke all on bootik.bk_item_sale_groups,bootik.bk_stock_setup_receipts from public,anon,authenticated;
create function bootik.bk_sell_item(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_item uuid,p_id uuid,p_unit text,p_qty numeric,p_price bigint,p_cash_session uuid default null)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare a uuid;u text;factor numeric;left_qty numeric;taken numeric;old bootik.bk_item_sale_groups%rowtype;row_data record;line_id uuid;alloc jsonb:='[]'::jsonb;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site);
 if p_id is null or p_unit is null or length(p_unit)>40 or p_qty is null or p_qty<=0 or p_qty>1000000000 or p_qty<>round(p_qty,6) or p_price is null or p_price<0 then raise exception 'BOOTIK_INVALID_SALE';end if;
 select activity_id,base_unit_code into a,u from bootik.bk_catalog_items where id=p_item and organization_id=p_org and app_id=p_app and status='active' and not is_serialized;
 if not found or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,a) or not exists(select 1 from bootik.bk_activity_locations where activity_id=a and location_id=p_site and organization_id=p_org and app_id=p_app) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 perform bootik.bk_assert_sale_resource(p_org,p_app,p_actor,p_site,p_cash_session,a);
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':item-sale:'||p_id::text,0));
 select * into old from bootik.bk_item_sale_groups where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.actor,old.location_id,old.item_id,old.unit_code,old.quantity,old.base_price) is distinct from (p_actor,p_site,p_item,p_unit,p_qty,p_price) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 select to_base_factor into factor from bootik.bk_item_units where item_id=p_item and organization_id=p_org and app_id=p_app and activity_id=a and unit_code=p_unit and unit_role in ('base','sale');
 if not found then raise exception 'BOOTIK_INVALID_UNIT';end if;
 if lower(p_unit) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and p_qty<>trunc(p_qty) then raise exception 'BOOTIK_INVALID_SALE';end if;
 left_qty:=p_qty*factor;if left_qty>1000000000 or left_qty<>round(left_qty,6) then raise exception 'BOOTIK_INVALID_SALE';end if;
 if lower(u) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and left_qty<>trunc(left_qty) then raise exception 'BOOTIK_INVALID_UNIT';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':sale-item:'||p_site::text||':'||p_item::text,0));
 -- Stable locking order across all candidate balances before allocation.
 perform 1 from bootik.bk_inventory_balances b where b.organization_id=p_org and b.app_id=p_app and b.activity_id=a and b.location_id=p_site and b.item_id=p_item order by b.id for update;
 for row_data in select b.id,b.quantity_on_hand-b.quantity_reserved-b.quantity_damaged as available from bootik.bk_inventory_balances b left join bootik.bk_product_lots l on l.id=b.lot_id where b.organization_id=p_org and b.app_id=p_app and b.activity_id=a and b.location_id=p_site and b.item_id=p_item and bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,b.activity_id,b.storage_location_id) and b.quantity_on_hand-b.quantity_reserved-b.quantity_damaged>0 and (b.lot_id is null or (l.quality_state='available' and (l.expires_at is null or l.expires_at>=current_date))) order by (b.lot_id is null),l.expires_at asc nulls last,l.created_at asc nulls last,l.id asc nulls last,b.id loop
  exit when left_qty=0;taken:=least(left_qty,row_data.available);
  line_id:=bootik.bk_record_sale(p_org,p_app,p_actor,p_site,row_data.id,taken,p_price,'item-sale:'||p_id::text||':'||row_data.id::text,p_cash_session);
  alloc:=alloc||jsonb_build_array(jsonb_build_object('balance_id',row_data.id,'sale_id',line_id,'base_quantity',taken));left_qty:=left_qty-taken;
 end loop;
 if left_qty<>0 then raise exception 'BOOTIK_STOCK_INSUFFICIENT';end if;
 insert into bootik.bk_item_sale_groups(id,organization_id,app_id,actor,location_id,activity_id,item_id,unit_code,quantity,base_factor,base_price,allocations) values(p_id,p_org,p_app,p_actor,p_site,a,p_item,p_unit,p_qty,factor,p_price,alloc);
 return p_id;
end $$;
create function bootik.bk_setup_stock(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_item uuid,p_id uuid,p_kind text,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare a uuid;u text;universe text;old bootik.bk_stock_setup_receipts%rowtype;v uuid;v_lot_id uuid;v_lot_code text;expiry date;origin text;v_unit_code text;factor numeric;prior bootik.bk_product_lots%rowtype;prior_unit bootik.bk_item_units%rowtype;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if p_id is null or p_kind is null or p_kind not in ('lot','unit') or jsonb_typeof(p_data) is distinct from 'object' then raise exception 'BOOTIK_SETUP_INVALID';end if;
 select activity_id,base_unit_code into a,u from bootik.bk_catalog_items where id=p_item and organization_id=p_org and app_id=p_app and status='active' and not is_serialized;
 if not found or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,a) or not exists(select 1 from bootik.bk_activity_locations where activity_id=a and location_id=p_site and organization_id=p_org and app_id=p_app) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select universe_code into universe from bootik.bk_activities where id=a and organization_id=p_org and app_id=p_app and status='active';
 if not found or not bootik.bk_has_entitlement(p_org,p_app,universe) then raise exception 'BOOTIK_ENTITLEMENT_REQUIRED';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':setup:'||p_id::text,0));
 select * into old from bootik.bk_stock_setup_receipts where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.actor,old.location_id,old.item_id,old.kind,old.payload) is distinct from (p_actor,p_site,p_item,p_kind,p_data) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.result_id;
 end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':setup-item:'||p_item::text,0));
 if p_kind='lot' then
  v_lot_code:=btrim(p_data->>'lot_code');expiry:=nullif(p_data->>'expiry','')::date;origin:=nullif(btrim(p_data->>'origin'),'');
  if v_lot_code is null or length(v_lot_code) not between 1 and 80 or length(coalesce(origin,''))>160 or (expiry is not null and expiry<current_date) then raise exception 'BOOTIK_SETUP_INVALID';end if;
  select * into prior from bootik.bk_product_lots l where l.item_id=p_item and l.organization_id=p_org and l.app_id=p_app and l.activity_id=a and l.lot_code=v_lot_code;
  if found then
   if (prior.expires_at,prior.origin_label) is distinct from (expiry,origin) or prior.quality_state<>'available' then raise exception 'BOOTIK_LOT_UNAVAILABLE';end if;v_lot_id:=prior.id;
  else
   insert into bootik.bk_product_lots(app_id,organization_id,activity_id,item_id,lot_code,expires_at,origin_label) values(p_app,p_org,a,p_item,v_lot_code,expiry,origin) returning id into v_lot_id;
  end if;
  select id into v from bootik.bk_inventory_balances b where b.organization_id=p_org and b.app_id=p_app and b.activity_id=a and b.location_id=p_site and b.item_id=p_item and b.lot_id=v_lot_id and b.storage_location_id is null;
  if not found then insert into bootik.bk_inventory_balances(app_id,organization_id,activity_id,location_id,item_id,lot_id) values(p_app,p_org,a,p_site,p_item,v_lot_id) returning id into v;end if;
 else
  -- Units belong to the item across sites: do not widen an assignment at one site.
  if exists(select 1 from bootik.bk_activity_locations al where al.activity_id=a and al.organization_id=p_org and al.app_id=p_app and not bootik.bk_can_access_activity(p_org,p_app,p_actor,al.location_id,a)) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  v_unit_code:=btrim(p_data->>'unit_code');factor:=(p_data->>'factor')::numeric;
  if v_unit_code is null or length(v_unit_code) not between 1 and 40 or v_unit_code=u or factor is null or factor<=0 or factor>1000000 or factor<>round(factor,6) then raise exception 'BOOTIK_SETUP_INVALID';end if;
  if lower(u) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and factor<>trunc(factor) then raise exception 'BOOTIK_INVALID_UNIT';end if;
  select * into prior_unit from bootik.bk_item_units i where i.item_id=p_item and i.organization_id=p_org and i.app_id=p_app and i.activity_id=a and i.unit_code=v_unit_code;
  if found then
   if prior_unit.to_base_factor<>factor or prior_unit.unit_role<>'sale' then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;v:=prior_unit.id;
  else insert into bootik.bk_item_units(app_id,organization_id,activity_id,item_id,unit_code,unit_role,to_base_factor) values(p_app,p_org,a,p_item,v_unit_code,'sale',factor) returning id into v;end if;
 end if;
 insert into bootik.bk_stock_setup_receipts(id,organization_id,app_id,actor,location_id,item_id,kind,payload,result_id) values(p_id,p_org,p_app,p_actor,p_site,p_item,p_kind,p_data,v);
 return v;
end $$;
revoke all on function bootik.bk_sell_item(uuid,uuid,uuid,uuid,uuid,uuid,text,numeric,bigint,uuid),bootik.bk_setup_stock(uuid,uuid,uuid,uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;

-- NAXA Services purchasing workflow adapted to BOOTIK's versioned stock receipt.
-- One order line per reference in this first connected flow; no financial transfer is executed.
create table bootik.bk_purchase_orders (
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,actor uuid not null,
 supplier_id uuid not null,balance_id uuid not null references bootik.bk_inventory_balances(id),reference text not null,quantity numeric(20,6) not null check(quantity>0),unit_cost_fcfa bigint not null check(unit_cost_fcfa>=0),
 received_quantity numeric(20,6) not null default 0,received_amount_fcfa bigint not null default 0,paid_amount_fcfa bigint not null default 0,created_at timestamptz not null default clock_timestamp(),
 check(received_quantity between 0 and quantity),check(paid_amount_fcfa between 0 and received_amount_fcfa),
 unique(organization_id,app_id,activity_id,location_id,reference),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(supplier_id,organization_id,activity_id,app_id) references bootik.bk_suppliers(id,organization_id,activity_id,app_id)
);
create table bootik.bk_purchase_receipts (
 id uuid primary key,order_id uuid not null references bootik.bk_purchase_orders(id),actor uuid not null,quantity numeric(20,6) not null check(quantity>0),amount_fcfa bigint not null check(amount_fcfa>=0),freight_fcfa bigint not null check(freight_fcfa>=0),stock_receipt_id uuid not null references bootik.bk_stock_event_receipts(id),created_at timestamptz not null default clock_timestamp()
);
create table bootik.bk_supplier_payments (
 id uuid primary key,order_id uuid not null references bootik.bk_purchase_orders(id),actor uuid not null,amount_fcfa bigint not null check(amount_fcfa>0),method text not null check(method in ('cash','bank','mobile_money')),reference text not null,created_at timestamptz not null default clock_timestamp(),
 unique(order_id,method,reference)
);
do $$ declare t text;begin foreach t in array array['bk_purchase_orders','bk_purchase_receipts','bk_supplier_payments'] loop execute format('alter table bootik.%I enable row level security',t);execute format('alter table bootik.%I force row level security',t);execute format('revoke all on bootik.%I from public,anon,authenticated',t);end loop;end $$;
create function bootik.bk_purchase_create(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_id uuid,p_supplier uuid,p_balance uuid,p_ref text,p_qty numeric,p_cost bigint)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare b bootik.bk_inventory_balances%rowtype;old bootik.bk_purchase_orders%rowtype;u text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if p_id is null or p_ref is null or length(btrim(p_ref)) not between 3 and 80 or p_qty is null or p_qty<=0 or p_qty>1000000000 or p_qty<>round(p_qty,6) or p_cost is null or p_cost<0 or p_qty*p_cost<>round(p_qty*p_cost) or p_qty*p_cost>9007199254740991 then raise exception 'BOOTIK_PURCHASE_INVALID';end if;
 select * into b from bootik.bk_inventory_balances where id=p_balance and organization_id=p_org and app_id=p_app and location_id=p_site;
 if not found or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,b.activity_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if not exists(select 1 from bootik.bk_suppliers where id=p_supplier and organization_id=p_org and app_id=p_app and activity_id=b.activity_id and status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select universe_code into u from bootik.bk_activities where id=b.activity_id and organization_id=p_org and app_id=p_app and status='active';
 if not found or not bootik.bk_has_entitlement(p_org,p_app,u) then raise exception 'BOOTIK_ENTITLEMENT_REQUIRED';end if;
 select base_unit_code into u from bootik.bk_catalog_items where id=b.item_id and organization_id=p_org and app_id=p_app and activity_id=b.activity_id and status='active' and not is_serialized;
 if not found or (lower(u) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and p_qty<>trunc(p_qty)) then raise exception 'BOOTIK_PURCHASE_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':purchase:'||p_id::text,0));
 select * into old from bootik.bk_purchase_orders where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.actor,old.location_id,old.supplier_id,old.balance_id,old.reference,old.quantity,old.unit_cost_fcfa) is distinct from (p_actor,p_site,p_supplier,p_balance,btrim(p_ref),p_qty,p_cost) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 insert into bootik.bk_purchase_orders(id,organization_id,app_id,activity_id,location_id,actor,supplier_id,balance_id,reference,quantity,unit_cost_fcfa) values(p_id,p_org,p_app,b.activity_id,p_site,p_actor,p_supplier,p_balance,btrim(p_ref),p_qty,p_cost);
 return p_id;
end $$;
create function bootik.bk_purchase_receive(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_order uuid,p_id uuid,p_qty numeric,p_freight bigint)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare o bootik.bk_purchase_orders%rowtype;old bootik.bk_purchase_receipts%rowtype;v_version text;v_stock uuid;v_amount numeric;u text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if p_id is null or p_qty is null or p_qty<=0 or p_qty<>round(p_qty,6) or p_freight is null or p_freight<0 or p_freight>9007199254740991 then raise exception 'BOOTIK_PURCHASE_INVALID';end if;
 select * into o from bootik.bk_purchase_orders where id=p_order and organization_id=p_org and app_id=p_app and location_id=p_site for update;
 if not found or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,o.activity_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select * into old from bootik.bk_purchase_receipts where id=p_id and order_id=p_order;
 if found then
  if (old.actor,old.quantity,old.freight_fcfa) is distinct from (p_actor,p_qty,p_freight) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 if o.received_quantity+p_qty>o.quantity then raise exception 'BOOTIK_PURCHASE_OVERRECEIPT';end if;
 v_amount:=p_qty*o.unit_cost_fcfa;if v_amount<>round(v_amount) or v_amount+p_freight>9007199254740991 or o.received_amount_fcfa+v_amount>9007199254740991 then raise exception 'BOOTIK_PURCHASE_INVALID';end if;
 select updated_at::text into v_version from bootik.bk_inventory_balances where id=o.balance_id and organization_id=p_org and app_id=p_app and location_id=p_site and activity_id=o.activity_id for update;
 if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 v_stock:=bootik.bk_record_stock_event(p_org,p_app,p_actor,p_site,o.balance_id,gen_random_uuid(),'receipt',p_qty,v_version,'Commande '||o.reference,(v_amount+p_freight)::bigint);
 insert into bootik.bk_purchase_receipts(id,order_id,actor,quantity,amount_fcfa,freight_fcfa,stock_receipt_id) values(p_id,p_order,p_actor,p_qty,v_amount::bigint,p_freight,v_stock);
 update bootik.bk_purchase_orders set received_quantity=received_quantity+p_qty,received_amount_fcfa=received_amount_fcfa+v_amount::bigint where id=o.id;
 return p_id;
end $$;
create function bootik.bk_purchase_pay(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_order uuid,p_id uuid,p_amount bigint,p_method text,p_ref text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare o bootik.bk_purchase_orders%rowtype;old bootik.bk_supplier_payments%rowtype;u text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if p_id is null or p_amount is null or p_amount<=0 or p_amount>9007199254740991 or p_method is null or p_method not in ('cash','bank','mobile_money') or p_ref is null or length(btrim(p_ref)) not between 3 and 120 then raise exception 'BOOTIK_PURCHASE_INVALID';end if;
 select * into o from bootik.bk_purchase_orders where id=p_order and organization_id=p_org and app_id=p_app and location_id=p_site for update;
 if not found or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,o.activity_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select universe_code into u from bootik.bk_activities where id=o.activity_id and organization_id=p_org and app_id=p_app and status='active';
 if not found or not bootik.bk_has_entitlement(p_org,p_app,u) then raise exception 'BOOTIK_ENTITLEMENT_REQUIRED';end if;
 select * into old from bootik.bk_supplier_payments where id=p_id and order_id=p_order;
 if found then
  if (old.actor,old.amount_fcfa,old.method,old.reference) is distinct from (p_actor,p_amount,p_method,btrim(p_ref)) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 if p_amount>o.received_amount_fcfa-o.paid_amount_fcfa then raise exception 'BOOTIK_PURCHASE_OVERPAYMENT';end if;
 perform bootik.bk_approval_check(p_org,p_app,p_actor,p_site,o.activity_id,'purchase-pay',p_id,p_amount,jsonb_build_object('order_id',p_order,'method',p_method,'reference',btrim(p_ref)),false);
 insert into bootik.bk_supplier_payments(id,order_id,actor,amount_fcfa,method,reference) values(p_id,p_order,p_actor,p_amount,p_method,btrim(p_ref));
 update bootik.bk_purchase_orders set paid_amount_fcfa=paid_amount_fcfa+p_amount where id=o.id;
 return p_id;
end $$;
revoke all on function bootik.bk_purchase_create(uuid,uuid,uuid,uuid,uuid,uuid,uuid,text,numeric,bigint),bootik.bk_purchase_receive(uuid,uuid,uuid,uuid,uuid,uuid,numeric,bigint),bootik.bk_purchase_pay(uuid,uuid,uuid,uuid,uuid,uuid,bigint,text,text) from public,anon,authenticated;

-- NAXA SERVICES cash register/session lifecycle, BOOTIK's existing FEFO sales are the sole stock mutation.
create table bootik.bk_registers(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,code text not null,name text not null,actor uuid not null,created_at timestamptz not null default clock_timestamp(),
 unique(organization_id,app_id,activity_id,location_id,code),foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
create table bootik.bk_cash_sessions(
 id uuid primary key,register_id uuid not null references bootik.bk_registers(id),opened_by uuid not null,opening_float_fcfa bigint not null check(opening_float_fcfa>=0),
 opened_at timestamptz not null default clock_timestamp(),closed_at timestamptz,closed_by uuid,expected_close_fcfa bigint,counted_close_fcfa bigint,variance_reason text,
 check(counted_close_fcfa is null or counted_close_fcfa>=0)
);
create unique index bk_register_single_open on bootik.bk_cash_sessions(register_id) where closed_at is null;
create table bootik.bk_cash_checkouts(
 id uuid primary key,session_id uuid not null references bootik.bk_cash_sessions(id),actor uuid not null,total_fcfa bigint not null check(total_fcfa>=0),tender_fcfa bigint not null check(tender_fcfa>=0),sale_groups jsonb not null,created_at timestamptz not null default clock_timestamp()
);
-- Checkout allocation: manual declarations are not external provider confirmation.
alter table bootik.bk_cash_checkouts add column cash_fcfa bigint not null default 0 check(cash_fcfa>=0),
 add column noncash_fcfa bigint not null default 0 check(noncash_fcfa>=0),
 add column credit_fcfa bigint not null default 0 check(credit_fcfa>=0),
 add column customer_id uuid references bootik.bk_customers(id),
 add column payment_parts jsonb not null default '[]'::jsonb,
 add column receipt_snapshot jsonb not null default '{}'::jsonb,
 add constraint bk_checkout_allocation check(cash_fcfa+noncash_fcfa+credit_fcfa=total_fcfa),
 add constraint bk_checkout_tender_cash check(tender_fcfa>=cash_fcfa);
-- Existing historical contract records were all cash; this is a draft, not a deployed migration.
create table bootik.bk_cash_payment_references(
 organization_id uuid not null,app_id uuid not null,method text not null check(method in ('orange_money','mtn_money','card','bank')),
 reference text not null,checkout_id uuid not null references bootik.bk_cash_checkouts(id),amount_fcfa bigint not null check(amount_fcfa>0),
 primary key(organization_id,app_id,method,reference)
);
alter table bootik.bk_cash_payment_references enable row level security;alter table bootik.bk_cash_payment_references force row level security;revoke all on bootik.bk_cash_payment_references from public,anon,authenticated;
create table bootik.bk_cash_movements(
 id uuid primary key,session_id uuid not null references bootik.bk_cash_sessions(id),actor uuid not null,kind text not null check(kind in ('in','out','expense')),amount_fcfa bigint not null check(amount_fcfa>0),reason text not null,created_at timestamptz not null default clock_timestamp()
);
create table bootik.bk_cash_operation_receipts(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,actor uuid not null,kind text not null,payload jsonb not null,result jsonb not null,created_at timestamptz not null default clock_timestamp()
);
do $$ declare t text;begin foreach t in array array['bk_registers','bk_cash_sessions','bk_cash_checkouts','bk_cash_movements','bk_cash_operation_receipts'] loop execute format('alter table bootik.%I enable row level security',t);execute format('alter table bootik.%I force row level security',t);execute format('revoke all on bootik.%I from public,anon,authenticated',t);end loop;end $$;
create function bootik.bk_cash_action(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_kind text,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare a uuid;rid uuid;sid uuid;req uuid;u text;reg bootik.bk_registers%rowtype;ses bootik.bk_cash_sessions%rowtype;old bootik.bk_cash_operation_receipts%rowtype;answer jsonb;line jsonb;groups jsonb:='[]'::jsonb;gid uuid;total numeric:=0;amt bigint;expected numeric;why text;category text;cid uuid;cname text;parts jsonb:='[]'::jsonb;part jsonb;method text;ref text;part_amt bigint;seen_methods text[]:=array[]::text[];cash_amt bigint:=0;noncash_amt numeric:=0;credit_amt bigint:=0;credit_due date;receipt_lines jsonb:='[]'::jsonb;receipt jsonb;line_total numeric;item_name text;site_name text;receipt_at timestamptz;
begin
 if p_kind not in ('register','open','checkout','movement','close') or jsonb_typeof(p_data) is distinct from 'object' then raise exception 'BOOTIK_CASH_INVALID';end if;
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,p_kind in ('register','movement','close'));
 a:=(p_data->>'activity_id')::uuid;req:=(p_data->>'request_id')::uuid;
 if req is null or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,a) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select x.universe_code into u from bootik.bk_activities x join bootik.bk_activity_locations l on (l.activity_id,l.organization_id,l.app_id)=(x.id,x.organization_id,x.app_id) where x.id=a and x.organization_id=p_org and x.app_id=p_app and l.location_id=p_site and x.status='active';
 if not found or not bootik.bk_has_entitlement(p_org,p_app,u) then raise exception 'BOOTIK_ENTITLEMENT_REQUIRED';end if;
 if not bootik.bk_resource_gate(p_org,p_app,p_actor,p_site,'cash-action',p_data||jsonb_build_object('kind',p_kind)) or not bootik.bk_resource_activity_access(p_org,p_app,p_actor,p_site,a) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_kind='register' then
  if exists(select 1 from bootik.bk_member_resource_rules where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 else
  if p_kind='open' then rid:=(p_data->>'register_id')::uuid;else select s.register_id into rid from bootik.bk_cash_sessions s join bootik.bk_registers r on r.id=s.register_id where s.id=(p_data->>'session_id')::uuid and r.organization_id=p_org and r.app_id=p_app and r.location_id=p_site and r.activity_id=a;end if;
  if not bootik.bk_resource_allowed(p_org,p_app,p_actor,p_site,'register',rid) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':cash:'||req::text,0));
 select * into old from bootik.bk_cash_operation_receipts where id=req and organization_id=p_org and app_id=p_app;
 if found then
  if (old.activity_id,old.location_id,old.actor,old.kind,old.payload) is distinct from (a,p_site,p_actor,p_kind,p_data) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.result;
 end if;
 if p_kind='register' then
  if length(btrim(coalesce(p_data->>'code',''))) not between 1 and 40 or length(btrim(coalesce(p_data->>'name',''))) not between 1 and 120 then raise exception 'BOOTIK_CASH_INVALID';end if;
  insert into bootik.bk_registers(id,organization_id,app_id,activity_id,location_id,code,name,actor) values(req,p_org,p_app,a,p_site,upper(btrim(p_data->>'code')),btrim(p_data->>'name'),p_actor);
  answer:=jsonb_build_object('register_id',req);
 elsif p_kind='open' then
  rid:=(p_data->>'register_id')::uuid;amt:=(p_data->>'opening_float_fcfa')::bigint;
  if rid is null or amt is null or amt<0 or amt>9007199254740991 then raise exception 'BOOTIK_CASH_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':register-open:'||rid::text,0));
  select * into reg from bootik.bk_registers where id=rid and organization_id=p_org and app_id=p_app and activity_id=a and location_id=p_site;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if exists(select 1 from bootik.bk_cash_sessions where register_id=rid and closed_at is null) then raise exception 'BOOTIK_REGISTER_ALREADY_OPEN';end if;
  insert into bootik.bk_cash_sessions(id,register_id,opened_by,opening_float_fcfa) values(req,rid,p_actor,amt);
  answer:=jsonb_build_object('session_id',req);
 else
  sid:=(p_data->>'session_id')::uuid;
  select s.* into ses from bootik.bk_cash_sessions s join bootik.bk_registers r on r.id=s.register_id where s.id=sid and r.organization_id=p_org and r.app_id=p_app and r.activity_id=a and r.location_id=p_site for update of s;
  if not found or (p_kind='checkout' and ses.opened_by<>p_actor) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if ses.closed_at is not null then raise exception 'BOOTIK_CASH_SESSION_CLOSED';end if;
  if p_kind='checkout' then
   if jsonb_typeof(p_data->'lines') is distinct from 'array' or jsonb_array_length(p_data->'lines') not between 1 and 20 then raise exception 'BOOTIK_CASH_INVALID';end if;
   if (select count(distinct x.value->>'item_id') from jsonb_array_elements(p_data->'lines') x)<>jsonb_array_length(p_data->'lines') then raise exception 'BOOTIK_CASH_DUPLICATE_ITEM';end if;
   amt:=(p_data->>'tender_fcfa')::bigint;
   if amt is null or amt<0 or amt>9007199254740991 then raise exception 'BOOTIK_CASH_INVALID';end if;
   if p_data->>'customer_id' is not null then
    cid:=(p_data->>'customer_id')::uuid;
    select display_name into cname from bootik.bk_customers where id=cid and organization_id=p_org and app_id=p_app and activity_id=a and status='active';
    if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
   end if;
   if p_data ? 'payments' then
    if jsonb_typeof(p_data->'payments') is distinct from 'array' or jsonb_array_length(p_data->'payments') not between 1 and 6 then raise exception 'BOOTIK_PAYMENT_INVALID';end if;
    for part in select value from jsonb_array_elements(p_data->'payments') loop
     method:=part->>'method';ref:=upper(btrim(coalesce(part->>'reference','')));
     if method is null or method not in ('cash','orange_money','mtn_money','card','bank','credit') or method=any(seen_methods) or coalesce(part->>'amount_fcfa','') !~ '^[0-9]{1,16}$' then raise exception 'BOOTIK_PAYMENT_INVALID';end if;
     part_amt:=(part->>'amount_fcfa')::bigint;
     if part_amt not between 1 and 9007199254740991 then raise exception 'BOOTIK_PAYMENT_INVALID';end if;
     seen_methods:=array_append(seen_methods,method);
     if method='cash' then
      if ref<>'' then raise exception 'BOOTIK_PAYMENT_INVALID';end if;cash_amt:=part_amt;
     elsif method='credit' then
      if ref<>'' or cid is null or coalesce(p_data->>'credit_due_date','') !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' then raise exception 'BOOTIK_CREDIT_INVALID';end if;
      credit_due:=(p_data->>'credit_due_date')::date;credit_amt:=part_amt;
     else
      if ref !~ '^[A-Z0-9][A-Z0-9._/-]{2,79}$' then raise exception 'BOOTIK_PAYMENT_REFERENCE_REQUIRED';end if;noncash_amt:=noncash_amt+part_amt;
     end if;
     parts:=parts||jsonb_build_array(jsonb_build_object('method',method,'amount_fcfa',part_amt,'reference',nullif(ref,''),'state',case when method='cash' then 'cash_recorded' when method='credit' then 'credit_outstanding' else 'declared_unverified' end));
    end loop;
    if amt<cash_amt or (cash_amt=0 and amt<>0) then raise exception 'BOOTIK_CASH_TENDER_INSUFFICIENT';end if;
   end if;
   for line in select x.value from jsonb_array_elements(p_data->'lines') x order by (x.value->>'item_id')::uuid loop
    if not exists(select 1 from bootik.bk_catalog_items i where i.id=(line->>'item_id')::uuid and i.organization_id=p_org and i.app_id=p_app and i.activity_id=a) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
    gid:=bootik.bk_sell_item(p_org,p_app,p_actor,p_site,(line->>'item_id')::uuid,gen_random_uuid(),line->>'unit_code',(line->>'quantity')::numeric,(line->>'unit_price_fcfa')::bigint,sid);
    select g.quantity*g.base_factor*g.base_price,c.display_name into line_total,item_name from bootik.bk_item_sale_groups g join bootik.bk_catalog_items c on c.id=g.item_id where g.id=gid;
    total:=total+line_total;
    receipt_lines:=receipt_lines||jsonb_build_array(jsonb_build_object('item',item_name,'quantity',line->>'quantity','unit',line->>'unit_code','amount_fcfa',line_total::text));
    groups:=groups||jsonb_build_array(gid);
   end loop;
   if total is null or total<>round(total) or total<0 or total>9007199254740991 then raise exception 'BOOTIK_CASH_INVALID';end if;
   if not(p_data ? 'payments') then
    if total>amt then raise exception 'BOOTIK_CASH_TENDER_INSUFFICIENT';end if;
    cash_amt:=total::bigint;parts:=jsonb_build_array(jsonb_build_object('method','cash','amount_fcfa',cash_amt,'reference',null,'state','cash_recorded'));
   elsif cash_amt+noncash_amt+credit_amt<>total then raise exception 'BOOTIK_PAYMENT_TOTAL_MISMATCH';end if;
   select display_name into site_name from bootik.bk_locations where id=p_site and organization_id=p_org and app_id=p_app;
   receipt_at:=clock_timestamp();
   receipt:=jsonb_build_object('number','BK-'||upper(req::text),'issued_at',receipt_at,'site',site_name,'customer',coalesce(cname,'Comptoir'),'lines',receipt_lines,'payments',parts,'total_fcfa',total::bigint,'tender_fcfa',amt,'change_fcfa',amt-cash_amt,'credit_due_date',credit_due);
   insert into bootik.bk_cash_checkouts(id,session_id,actor,total_fcfa,tender_fcfa,sale_groups,cash_fcfa,noncash_fcfa,credit_fcfa,customer_id,payment_parts,receipt_snapshot) values(req,sid,p_actor,total::bigint,amt,groups,cash_amt,noncash_amt::bigint,credit_amt,cid,parts,receipt);
   if credit_amt>0 then perform bootik.bk_credit_create(p_org,p_app,p_actor,p_site,a,req,cid,credit_due,credit_amt);end if;
   for part in select value from jsonb_array_elements(parts) loop
    if part->>'method' not in ('cash','credit') then insert into bootik.bk_cash_payment_references(organization_id,app_id,method,reference,checkout_id,amount_fcfa) values(p_org,p_app,part->>'method',part->>'reference',req,(part->>'amount_fcfa')::bigint);end if;
   end loop;
   answer:=jsonb_build_object('checkout_id',req,'total_fcfa',total::bigint,'change_fcfa',amt-cash_amt,'receipt',receipt);
  else
   expected:=ses.opening_float_fcfa+(select coalesce(sum(cash_fcfa),0) from bootik.bk_cash_checkouts where session_id=sid)+(select coalesce(sum(case when kind='in' then amount_fcfa else -amount_fcfa end),0) from bootik.bk_cash_movements where session_id=sid);
   if expected<0 or expected>9007199254740991 then raise exception 'BOOTIK_CASH_INVALID_BALANCE';end if;
   why:=btrim(coalesce(p_data->>'reason',''));
   if p_kind='movement' then
    category:=p_data->>'movement_kind';amt:=(p_data->>'amount_fcfa')::bigint;
    if category is null or category not in ('in','out','expense') or amt is null or amt<=0 or amt>9007199254740991 or length(why) not between 3 and 500 or (category<>'in' and amt>expected) or (category='in' and expected+amt>9007199254740991) then raise exception 'BOOTIK_CASH_INVALID';end if;
    if category in ('out','expense') then perform bootik.bk_approval_check(p_org,p_app,p_actor,p_site,a,'cash-movement',req,amt,jsonb_build_object('session_id',sid,'movement_kind',category,'reason',why),false);end if;
    insert into bootik.bk_cash_movements(id,session_id,actor,kind,amount_fcfa,reason) values(req,sid,p_actor,category,amt,why);
    answer:=jsonb_build_object('movement_id',req);
   else
    amt:=(p_data->>'counted_close_fcfa')::bigint;
    if amt is null or amt<0 or amt>9007199254740991 or length(why)>500 or (amt<>expected and length(why)<3) then raise exception 'BOOTIK_CASH_VARIANCE_REASON_REQUIRED';end if;
    if amt<>expected or exists(select 1 from bootik.bk_approval_requests where id=req) then perform bootik.bk_approval_check(p_org,p_app,p_actor,p_site,a,'cash-close',req,abs(amt-expected)::bigint,jsonb_build_object('session_id',sid,'counted_close_fcfa',amt,'expected_close_fcfa',expected::bigint,'reason',why),false);end if;
    update bootik.bk_cash_sessions set closed_at=clock_timestamp(),closed_by=p_actor,expected_close_fcfa=expected::bigint,counted_close_fcfa=amt,variance_reason=nullif(why,'') where id=sid;
    answer:=jsonb_build_object('session_id',sid,'expected_close_fcfa',expected::bigint,'counted_close_fcfa',amt,'variance_fcfa',amt-expected::bigint);
   end if;
  end if;
 end if;
 insert into bootik.bk_cash_operation_receipts(id,organization_id,app_id,activity_id,location_id,actor,kind,payload,result) values(req,p_org,p_app,a,p_site,p_actor,p_kind,p_data,answer);
 return answer;
end $$;
revoke all on function bootik.bk_cash_action(uuid,uuid,uuid,uuid,text,jsonb) from public,anon,authenticated;

-- Register/workstation/stock scopes are explicit intersections; a territory-only scope is closed until B05.
create table bootik.bk_register_workstations(
 register_id uuid primary key references bootik.bk_registers(id),workstation_id uuid not null references bootik.bk_workstations(id)
);
alter table bootik.bk_register_workstations enable row level security;alter table bootik.bk_register_workstations force row level security;revoke all on bootik.bk_register_workstations from public,anon,authenticated;
create function bootik.bk_resource_allowed(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_kind text,p_id uuid)
returns boolean language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare rr bootik.bk_member_resource_rules%rowtype;matched boolean:=false;
begin
 for rr in select * from bootik.bk_member_resource_rules where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site loop
  if rr.resource_kind=p_kind then
   matched:=true;if p_id is null or not(rr.resources ? p_id::text) then return false;end if;
  elsif rr.resource_kind='workstation' and p_kind='register' then
   matched:=true;if p_id is null or not exists(select 1 from bootik.bk_register_workstations rw where rw.register_id=p_id and rr.resources ? rw.workstation_id::text) then return false;end if;
  end if;
 end loop;
 return matched or not exists(select 1 from bootik.bk_member_resource_rules where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site);
end $$;
create function bootik.bk_resource_activity_access(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns boolean language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare rr bootik.bk_member_resource_rules%rowtype;ok boolean;
begin
 for rr in select * from bootik.bk_member_resource_rules where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site loop
  if rr.resource_kind='storage' then select exists(select 1 from bootik.bk_storage_locations l where l.organization_id=p_org and l.app_id=p_app and l.location_id=p_site and l.activity_id=p_activity and rr.resources ? l.id::text) into ok;
  elsif rr.resource_kind='register' then select exists(select 1 from bootik.bk_registers r where r.organization_id=p_org and r.app_id=p_app and r.location_id=p_site and r.activity_id=p_activity and rr.resources ? r.id::text) into ok;
  elsif rr.resource_kind='workstation' then select exists(select 1 from bootik.bk_workstations w where w.organization_id=p_org and w.app_id=p_app and w.location_id=p_site and w.activity_id=p_activity and rr.resources ? w.id::text) into ok;
  elsif rr.resource_kind='territory' then select exists(select 1 from bootik.bk_territories t where t.organization_id=p_org and t.app_id=p_app and t.location_id=p_site and t.activity_id=p_activity and rr.resources ? t.id::text) into ok;
  else return false;end if;
  if not ok then return false;end if;
 end loop;
 return true;
end $$;
create function bootik.bk_resource_catalog(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_storage uuid)
returns boolean language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare rr bootik.bk_member_resource_rules%rowtype;
begin
 if not bootik.bk_resource_activity_access(p_org,p_app,p_actor,p_site,p_activity) then return false;end if;
 for rr in select * from bootik.bk_member_resource_rules where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site loop
  if rr.resource_kind='territory' then return false;end if;
  if rr.resource_kind='storage' and (p_storage is null or not(rr.resources ? p_storage::text)) then return false;end if;
 end loop;
 return true;
end $$;
create function bootik.bk_resource_gate(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_action text,p_data jsonb)
returns boolean language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare kinds text[];
begin
 select array_agg(resource_kind) into kinds from bootik.bk_member_resource_rules where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site;
 if kinds is null then return true;end if;
 if p_action in ('entitlement','security-state','support','support-cancel','activities','approval-own-state','approval-execute','notification-list','notification-read','notification-preference') or (p_action='admin-action' and p_data->>'kind'='session-revoke') then return true;end if;
 if 'territory'=any(kinds) then return false;end if;
 if p_action='catalog' then return true;end if;
 -- Stock mutations and checkout preserve the intersection of the delegated resource sets.
 if p_action in ('stock-health','sync-stock','count-batch') then return 'storage'=any(kinds) and cardinality(kinds)=1;end if;
 if p_action='cash-state' or (p_action='cash-action' and p_data->>'kind' in ('open','checkout','movement','close')) then
  return 'register'=any(kinds) or 'workstation'=any(kinds);
 end if;
 return false;
end $$;
create function bootik.bk_resource_admin(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_req uuid,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare k text;target_user uuid;rid uuid;a uuid;w uuid;kind text;ids jsonb;why text;old bootik.bk_admin_receipts%rowtype;previous jsonb;answer jsonb;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if not exists(select 1 from bootik.bk_members m join bootik.bk_member_sites ms using(organization_id,app_id,user_id) where m.organization_id=p_org and m.app_id=p_app and m.user_id=p_actor and m.role='promoteur' and ms.location_id=p_site and not ms.activity_restricted) or exists(select 1 from bootik.bk_member_resource_rules where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 k:=p_data->>'kind';why:=btrim(coalesce(p_data->>'reason',''));
 if p_req is null or k not in ('workstation','territory','link-register','assign') or length(why) not between 3 and 500 then raise exception 'BOOTIK_RESOURCE_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':resource:'||p_req::text,0));
 select * into old from bootik.bk_admin_receipts where id=p_req and organization_id=p_org and app_id=p_app;
 if found then
  if (old.actor,old.site_id,old.payload) is distinct from (p_actor,p_site,p_data) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.result;
 end if;
 if k in ('workstation','territory') then
  a:=(p_data->>'activity_id')::uuid;
  if not exists(select 1 from bootik.bk_activity_locations where organization_id=p_org and app_id=p_app and location_id=p_site and activity_id=a) or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,a) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if coalesce(p_data->>'code','') !~ '^[A-Z0-9][A-Z0-9_-]{1,19}$' or length(btrim(coalesce(p_data->>'label',''))) not between 2 and 120 then raise exception 'BOOTIK_RESOURCE_INVALID';end if;
  if k='workstation' then insert into bootik.bk_workstations values(p_req,p_org,p_app,a,p_site,p_data->>'code',btrim(p_data->>'label'));else insert into bootik.bk_territories values(p_req,p_org,p_app,a,p_site,p_data->>'code',btrim(p_data->>'label'));end if;
  answer:=jsonb_build_object('resource_id',p_req);
 elsif k='link-register' then
  rid:=(p_data->>'register_id')::uuid;w:=(p_data->>'workstation_id')::uuid;
  if not exists(select 1 from bootik.bk_registers r join bootik.bk_workstations ws on (ws.organization_id,ws.app_id,ws.activity_id,ws.location_id)=(r.organization_id,r.app_id,r.activity_id,r.location_id) where r.id=rid and ws.id=w and r.organization_id=p_org and r.app_id=p_app and r.location_id=p_site) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if exists(select 1 from bootik.bk_register_workstations where register_id=rid) then raise exception 'BOOTIK_REGISTER_ALREADY_LINKED';end if;
  insert into bootik.bk_register_workstations values(rid,w);
  answer:=jsonb_build_object('register_id',rid,'workstation_id',w);
 else
  target_user:=(p_data->>'member_id')::uuid;kind:=p_data->>'resource_kind';ids:=p_data->'resources';
  if kind not in ('register','workstation','storage','territory') or jsonb_typeof(ids) is distinct from 'array' or jsonb_array_length(ids)>50 then raise exception 'BOOTIK_RESOURCE_INVALID';end if;
  if not exists(select 1 from bootik.bk_members m join bootik.bk_member_sites ms using(organization_id,app_id,user_id) where m.organization_id=p_org and m.app_id=p_app and m.user_id=target_user and m.active and m.role<>'promoteur' and ms.location_id=p_site) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  for rid in select value::uuid from jsonb_array_elements_text(ids) loop
   a:=null;
   if kind='register' then select activity_id into a from bootik.bk_registers where id=rid and organization_id=p_org and app_id=p_app and location_id=p_site;
   elsif kind='storage' then select activity_id into a from bootik.bk_storage_locations where id=rid and organization_id=p_org and app_id=p_app and location_id=p_site;
   elsif kind='workstation' then select activity_id into a from bootik.bk_workstations where id=rid and organization_id=p_org and app_id=p_app and location_id=p_site;
   else select activity_id into a from bootik.bk_territories where id=rid and organization_id=p_org and app_id=p_app and location_id=p_site;end if;
   if a is null or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,a) or not bootik.bk_can_access_activity(p_org,p_app,target_user,p_site,a) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  end loop;
  select jsonb_build_object('kind',resource_kind,'resources',resources) into previous from bootik.bk_member_resource_rules where organization_id=p_org and app_id=p_app and user_id=target_user and location_id=p_site and resource_kind=kind;
  insert into bootik.bk_member_resource_rules(organization_id,app_id,user_id,location_id,resource_kind,resources) values(p_org,p_app,target_user,p_site,kind,ids) on conflict(organization_id,app_id,user_id,location_id,resource_kind) do update set resources=excluded.resources;
  update bootik.bk_sessions set revoked_at=coalesce(revoked_at,clock_timestamp()) where organization_id=p_org and app_id=p_app and user_id=target_user;
  answer:=jsonb_build_object('member_id',target_user,'kind',kind,'resources',ids);
 end if;
 insert into bootik.bk_admin_receipts(id,organization_id,app_id,actor,site_id,payload,result) values(p_req,p_org,p_app,p_actor,p_site,p_data,answer);
 insert into bootik.bk_security_audit(organization_id,app_id,actor,site_id,action,target,details) values(p_org,p_app,p_actor,p_site,'resource-'||k,coalesce(target_user,rid,p_req),jsonb_build_object('before',previous,'after',answer,'reason',why));
 return answer;
end $$;
revoke all on function bootik.bk_resource_allowed(uuid,uuid,uuid,uuid,text,uuid),bootik.bk_resource_activity_access(uuid,uuid,uuid,uuid,uuid),bootik.bk_resource_catalog(uuid,uuid,uuid,uuid,uuid,uuid),bootik.bk_resource_gate(uuid,uuid,uuid,uuid,text,jsonb),bootik.bk_resource_admin(uuid,uuid,uuid,uuid,uuid,jsonb) from public,anon,authenticated;

-- Monetary delegation: configurable per site/activity, immutable request payload and distinct approver.
create table bootik.bk_approval_policies(
 organization_id uuid not null,app_id uuid not null,location_id uuid not null,activity_id uuid not null,kind text not null check(kind in ('purchase-pay','cash-movement','cash-close')),
 threshold_fcfa bigint not null check(threshold_fcfa between 0 and 9007199254740991),primary key(organization_id,app_id,location_id,activity_id,kind),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
create table bootik.bk_approval_requests(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,location_id uuid not null,activity_id uuid not null,actor uuid not null,
 kind text not null check(kind in ('purchase-pay','cash-movement','cash-close')),amount_fcfa bigint not null check(amount_fcfa>0),payload jsonb not null,
 state text not null default 'pending' check(state in ('pending','approved','refused')),approver uuid,decided_at timestamptz,reason text,created_at timestamptz not null default clock_timestamp(),
 check((state='pending' and approver is null and decided_at is null) or (state<>'pending' and approver is not null and approver<>actor and decided_at is not null))
);
do $$ declare n text;begin foreach n in array array['bk_approval_policies','bk_approval_requests'] loop execute format('alter table bootik.%I enable row level security',n);execute format('alter table bootik.%I force row level security',n);execute format('revoke all on bootik.%I from public,anon,authenticated',n);end loop;end $$;
create function bootik.bk_approval_check(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_kind text,p_id uuid,p_amount bigint,p_payload jsonb,p_queue boolean)
returns text language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare lim bigint;old bootik.bk_approval_requests%rowtype;v_role text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,p_activity) or p_id is null or p_amount is null or p_amount<=0 or p_amount>9007199254740991 or p_kind not in ('purchase-pay','cash-movement','cash-close') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_app::text||':'||p_site::text||':'||p_activity::text||':'||p_kind,91));
 select * into old from bootik.bk_approval_requests where id=p_id;
 if found then
  if (old.organization_id,old.app_id,old.location_id,old.activity_id,old.actor,old.kind,old.amount_fcfa,old.payload) is distinct from (p_org,p_app,p_site,p_activity,p_actor,p_kind,p_amount,p_payload) then raise exception 'BOOTIK_APPROVAL_CONFLICT';end if;
  if old.state='approved' and exists(select 1 from bootik.bk_members m join bootik.bk_member_sites ms using(organization_id,app_id,user_id) where m.organization_id=p_org and m.app_id=p_app and m.user_id=old.approver and m.active and m.role='promoteur' and ms.location_id=p_site and not ms.activity_restricted) then return null;end if;
  if p_queue then return case when old.state='refused' then 'refused' else 'pending' end;end if;
  raise exception 'BOOTIK_APPROVAL_REQUIRED' using errcode='42501';
 end if;
 select role into v_role from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and active;
 select threshold_fcfa into lim from bootik.bk_approval_policies where organization_id=p_org and app_id=p_app and location_id=p_site and activity_id=p_activity and kind=p_kind;
 if v_role='promoteur' or lim is null or p_amount<=lim then return null;end if;
 if not p_queue then raise exception 'BOOTIK_APPROVAL_REQUIRED' using errcode='42501';end if;
 insert into bootik.bk_approval_requests(id,organization_id,app_id,location_id,activity_id,actor,kind,amount_fcfa,payload) values(p_id,p_org,p_app,p_site,p_activity,p_actor,p_kind,p_amount,p_payload);
 return 'pending';
end $$;
create function bootik.bk_approval_preflight(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_kind text,p_data jsonb)
returns text language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare a uuid;rid uuid;sid uuid;req uuid;amt bigint;u text;canonical jsonb;remaining bigint;counted bigint;expected numeric;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if p_kind='purchase-pay' then
  select activity_id,received_amount_fcfa-paid_amount_fcfa into a,remaining from bootik.bk_purchase_orders where id=(p_data->>'order_id')::uuid and organization_id=p_org and app_id=p_app and location_id=p_site;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  req:=(p_data->>'payment_id')::uuid;amt:=(p_data->>'amount_fcfa')::bigint;
  if exists(select 1 from bootik.bk_supplier_payments where id=req and order_id=(p_data->>'order_id')::uuid) then return null;end if;
  if amt>remaining or coalesce(p_data->>'method','') not in ('cash','bank','mobile_money') or length(btrim(coalesce(p_data->>'reference',''))) not between 3 and 120 then raise exception 'BOOTIK_PURCHASE_INVALID';end if;
  canonical:=jsonb_build_object('order_id',(p_data->>'order_id')::uuid,'method',p_data->>'method','reference',btrim(p_data->>'reference'));
 elsif p_kind in ('cash-movement','cash-close') then
  a:=(p_data->>'activity_id')::uuid;sid:=(p_data->>'session_id')::uuid;req:=(p_data->>'request_id')::uuid;amt:=(p_data->>'amount_fcfa')::bigint;
  select r.id into rid from bootik.bk_cash_sessions s join bootik.bk_registers r on r.id=s.register_id where s.id=sid and r.organization_id=p_org and r.app_id=p_app and r.location_id=p_site and r.activity_id=a;
  if not found or not bootik.bk_resource_allowed(p_org,p_app,p_actor,p_site,'register',rid) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if exists(select 1 from bootik.bk_cash_operation_receipts where id=req and organization_id=p_org and app_id=p_app) then return null;end if;
  if p_kind='cash-close' then
   counted:=(p_data->>'counted_close_fcfa')::bigint;
   select s.opening_float_fcfa+(select coalesce(sum(cash_fcfa),0) from bootik.bk_cash_checkouts where session_id=sid)+(select coalesce(sum(case when kind='in' then amount_fcfa else -amount_fcfa end),0) from bootik.bk_cash_movements where session_id=sid) into expected from bootik.bk_cash_sessions s where s.id=sid and s.closed_at is null;
   if not found or counted is null or counted<0 or counted>9007199254740991 or expected<0 or expected>9007199254740991 or (counted<>expected and length(btrim(coalesce(p_data->>'reason',''))) not between 3 and 500) then raise exception 'BOOTIK_CASH_INVALID';end if;
   amt:=abs(counted-expected)::bigint;
   if amt=0 and not exists(select 1 from bootik.bk_approval_requests where id=req) then return null;end if;
   canonical:=jsonb_build_object('session_id',sid,'counted_close_fcfa',counted,'expected_close_fcfa',expected::bigint,'reason',btrim(coalesce(p_data->>'reason','')));
  else
   if coalesce(p_data->>'movement_kind','') not in ('out','expense') or length(btrim(coalesce(p_data->>'reason',''))) not between 3 and 500 then raise exception 'BOOTIK_CASH_INVALID';end if;
   canonical:=jsonb_build_object('session_id',sid,'movement_kind',p_data->>'movement_kind','reason',btrim(p_data->>'reason'));
  end if;
 else raise exception 'BOOTIK_APPROVAL_INVALID';end if;
 select universe_code into u from bootik.bk_activities where id=a and organization_id=p_org and app_id=p_app and status='active';
 if not found or not bootik.bk_has_entitlement(p_org,p_app,u) then raise exception 'BOOTIK_ENTITLEMENT_REQUIRED';end if;
 return bootik.bk_approval_check(p_org,p_app,p_actor,p_site,a,p_kind,req,amt,canonical,true);
end $$;
create function bootik.bk_approval_admin(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_request uuid,p_data jsonb)
returns jsonb language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare a uuid;k text;t bigint;why text;rid uuid;d text;old bootik.bk_admin_receipts%rowtype;req bootik.bk_approval_requests%rowtype;prev jsonb;answer jsonb;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if not exists(select 1 from bootik.bk_members m join bootik.bk_member_sites ms using(organization_id,app_id,user_id) where m.organization_id=p_org and m.app_id=p_app and m.user_id=p_actor and m.active and m.role='promoteur' and ms.location_id=p_site and not ms.activity_restricted) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 why:=btrim(coalesce(p_data->>'reason',''));if p_request is null or length(why) not between 3 and 500 then raise exception 'BOOTIK_APPROVAL_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':approval-admin:'||p_request::text,0));
 select * into old from bootik.bk_admin_receipts where id=p_request and organization_id=p_org and app_id=p_app;
 if found then if (old.actor,old.site_id,old.payload) is distinct from (p_actor,p_site,p_data) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.result;end if;
 if p_data->>'kind'='policy' then
  a:=(p_data->>'activity_id')::uuid;k:=p_data->>'operation_kind';t:=(p_data->>'threshold_fcfa')::bigint;
  if k is null or k not in ('purchase-pay','cash-movement','cash-close') or t is null or t<0 or t>9007199254740991 or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,a) then raise exception 'BOOTIK_APPROVAL_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_app::text||':'||p_site::text||':'||a::text||':'||k,91));
  select to_jsonb(x) into prev from bootik.bk_approval_policies x where organization_id=p_org and app_id=p_app and location_id=p_site and activity_id=a and kind=k;
  insert into bootik.bk_approval_policies values(p_org,p_app,p_site,a,k,t) on conflict(organization_id,app_id,location_id,activity_id,kind) do update set threshold_fcfa=excluded.threshold_fcfa;
  answer:=jsonb_build_object('activity_id',a,'operation_kind',k,'threshold_fcfa',t);
 elsif p_data->>'kind'='decide' then
  rid:=(p_data->>'approval_id')::uuid;d:=p_data->>'decision';
  if d is null or d not in ('approved','refused') then raise exception 'BOOTIK_APPROVAL_INVALID';end if;
  select * into req from bootik.bk_approval_requests where id=rid and organization_id=p_org and app_id=p_app and location_id=p_site for update;
  if not found or req.actor=p_actor or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,req.activity_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if req.state<>'pending' then raise exception 'BOOTIK_APPROVAL_ALREADY_DECIDED';end if;
  prev:=jsonb_build_object('state',req.state);
  update bootik.bk_approval_requests set state=d,approver=p_actor,decided_at=clock_timestamp(),reason=why where id=rid;
  answer:=jsonb_build_object('approval_id',rid,'state',d);
 else raise exception 'BOOTIK_APPROVAL_INVALID';end if;
 insert into bootik.bk_admin_receipts(id,organization_id,app_id,actor,site_id,payload,result) values(p_request,p_org,p_app,p_actor,p_site,p_data,answer);
 insert into bootik.bk_security_audit(organization_id,app_id,actor,site_id,action,target,details) values(p_org,p_app,p_actor,p_site,'approval-'||(p_data->>'kind'),coalesce(rid,p_request),jsonb_build_object('before',prev,'after',answer,'reason',why));
 return answer;
end $$;
revoke all on function bootik.bk_approval_check(uuid,uuid,uuid,uuid,uuid,text,uuid,bigint,jsonb,boolean),bootik.bk_approval_preflight(uuid,uuid,uuid,uuid,text,jsonb),bootik.bk_approval_admin(uuid,uuid,uuid,uuid,uuid,jsonb) from public,anon,authenticated;

-- No secrets, notes, or raw audit payload in notification responses.
create function bootik.bk_notification_inbox(p_org uuid,p_app uuid,p_actor uuid,p_site uuid)
returns table(id uuid,event_code text,created_at timestamptz,read_at timestamptz) language sql stable security invoker set search_path=pg_catalog,bootik as $$
 select e.id,e.action,e.created_at,r.read_at
 from bootik.bk_security_audit e
 join bootik.bk_members m on m.organization_id=p_org and m.app_id=p_app and m.user_id=p_actor and m.active
 join bootik.bk_member_sites ms on ms.organization_id=p_org and ms.app_id=p_app and ms.user_id=p_actor and ms.location_id=p_site
 left join bootik.bk_notification_reads r on r.organization_id=p_org and r.app_id=p_app and r.user_id=p_actor and r.event_id=e.id
 left join bootik.bk_notification_preferences pref on pref.organization_id=p_org and pref.app_id=p_app and pref.user_id=p_actor
 left join bootik.bk_approval_requests q on q.id=e.target and q.organization_id=p_org and q.app_id=p_app and q.location_id=p_site
 where e.organization_id=p_org and e.app_id=p_app and (e.site_id=p_site or e.site_id is null and e.actor=p_actor)
 and (
 (e.action='new-site-device' and (e.actor=p_actor or m.role='promoteur' and not ms.activity_restricted))
 or (e.action in ('password-change','recovery-complete','family-provision-promoter-recovery','member-role','member-scope','member-period','member-disable','resource-assign') and (e.target=p_actor or m.role='promoteur' and not ms.activity_restricted))
 or (e.action='approval-decide' and coalesce(pref.approval_enabled,true) and (q.actor=p_actor or m.role='promoteur' and not ms.activity_restricted))
 )
 order by e.created_at desc,e.id;
$$;
create function bootik.bk_notification_read(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_event uuid)
returns boolean language plpgsql security invoker set search_path=pg_catalog,bootik as $$
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site);
 if not exists(select 1 from bootik.bk_notification_inbox(p_org,p_app,p_actor,p_site) i where i.id=p_event) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 insert into bootik.bk_notification_reads(organization_id,app_id,user_id,event_id) values(p_org,p_app,p_actor,p_event) on conflict do nothing;return true;
end $$;
revoke all on function bootik.bk_notification_inbox(uuid,uuid,uuid,uuid),bootik.bk_notification_read(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;

-- A scoped sale may only run inside its own open, authorized register session.
create function bootik.bk_assert_sale_resource(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_session uuid,p_activity uuid)
returns void language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare rid uuid;a uuid;scoped boolean;
begin
 select exists(select 1 from bootik.bk_member_resource_rules where organization_id=p_org and app_id=p_app and user_id=p_actor and location_id=p_site) into scoped;
 if p_session is null then
  if scoped then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;return;
 end if;
 select r.id,r.activity_id into rid,a from bootik.bk_cash_sessions s join bootik.bk_registers r on r.id=s.register_id where s.id=p_session and s.opened_by=p_actor and s.closed_at is null and r.organization_id=p_org and r.app_id=p_app and r.location_id=p_site;
 if not found or a is distinct from p_activity or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,a) or not bootik.bk_resource_activity_access(p_org,p_app,p_actor,p_site,a) or not bootik.bk_resource_allowed(p_org,p_app,p_actor,p_site,'register',rid) or not bootik.bk_resource_gate(p_org,p_app,p_actor,p_site,'cash-action','{"kind":"checkout"}'::jsonb) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
end $$;
revoke all on function bootik.bk_assert_sale_resource(uuid,uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;


-- Transverse business operations: exact activity and site; no cross-universe totals.
create function bootik.bk_assert_business_scope(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_operation text)
returns text language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare u text; f text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if p_operation not in ('dashboard','partners') or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,p_activity)
 or not bootik.bk_resource_activity_access(p_org,p_app,p_actor,p_site,p_activity)
 or not bootik.bk_resource_gate(p_org,p_app,p_actor,p_site,p_operation,'{}'::jsonb)
 or not bootik.bk_permits_operation(p_org,p_app,p_actor,p_operation,'{}'::jsonb) then
  raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';
 end if;
 select a.universe_code into u from bootik.bk_activities a join bootik.bk_activity_locations al
 on (al.activity_id,al.organization_id,al.app_id)=(a.id,a.organization_id,a.app_id)
 where a.id=p_activity and a.organization_id=p_org and a.app_id=p_app and a.status='active' and al.location_id=p_site;
 if not found or not bootik.bk_has_capability(p_org,p_app,u,case when p_operation='dashboard' then 'finance' else 'crm' end)
 then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 if p_operation='partners' then
  select function_code into f from bootik.bk_member_functions where organization_id=p_org and app_id=p_app and user_id=p_actor;
  if found and f not in ('director','site_manager') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 end if;
 return u;
end $$;

create function bootik.bk_business_overview(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_days integer)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare u text; answer jsonb; local_day date; start_at timestamptz;
begin
 u:=bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'dashboard');
 if p_days is null or p_days not in (1,7,30) then raise exception 'BOOTIK_INVALID_PERIOD';end if;
 local_day:=(now() at time zone 'Africa/Douala')::date;
 start_at:=(local_day-(p_days-1))::timestamp at time zone 'Africa/Douala';
 with sold as (
  select count(*) as lines,coalesce(sum(total_fcfa),0) as revenue,
   count(*) filter(where cost_of_goods_fcfa is null) as missing_cost,
   case when count(*) filter(where cost_of_goods_fcfa is null)=0 then coalesce(sum(cost_of_goods_fcfa),0) end as cost,
   case when count(*) filter(where gross_margin_fcfa is null)=0 then coalesce(sum(gross_margin_fcfa),0) end as margin
  from bootik.bk_sales where organization_id=p_org and app_id=p_app and location_id=p_site and activity_id=p_activity
   and created_at>=start_at and created_at<=now()
 ), orders as (
  select count(*) filter(where received_quantity<quantity) as open_orders,
   coalesce(sum(received_amount_fcfa-paid_amount_fcfa),0) as payable
  from bootik.bk_purchase_orders where organization_id=p_org and app_id=p_app and location_id=p_site and activity_id=p_activity
 ), incoming as (
  select b.item_id,sum(o.quantity-o.received_quantity) as remaining
  from bootik.bk_purchase_orders o join bootik.bk_inventory_balances b on b.id=o.balance_id
   and (b.organization_id,b.app_id,b.location_id,b.activity_id)=(o.organization_id,o.app_id,o.location_id,o.activity_id)
  where o.organization_id=p_org and o.app_id=p_app and o.location_id=p_site and o.activity_id=p_activity and o.received_quantity<o.quantity
  group by b.item_id
 ), onhand as (
  select c.id,c.sku,c.display_name,c.base_unit_code,r.minimum_quantity,r.target_quantity,r.safety_quantity,
   coalesce(sum(case when b.id is null or c.is_serialized or (b.lot_id is not null and
   (l.quality_state is distinct from 'available' or l.expires_at<local_day)) then 0
   else greatest(0,b.quantity_on_hand-b.quantity_reserved-b.quantity_damaged) end),0) as available,
   c.is_serialized
  from bootik.bk_catalog_items c
  join bootik.bk_reorder_policies r on (r.item_id,r.organization_id,r.app_id,r.activity_id)=(c.id,c.organization_id,c.app_id,c.activity_id) and r.location_id=p_site
  left join bootik.bk_inventory_balances b on (b.item_id,b.organization_id,b.app_id,b.activity_id)=(c.id,c.organization_id,c.app_id,c.activity_id) and b.location_id=p_site
  left join bootik.bk_product_lots l on (l.id,l.item_id,l.organization_id,l.app_id,l.activity_id)=(b.lot_id,b.item_id,b.organization_id,b.app_id,b.activity_id)
  where c.organization_id=p_org and c.app_id=p_app and c.activity_id=p_activity and c.status='active'
  group by c.id,c.sku,c.display_name,c.base_unit_code,r.minimum_quantity,r.target_quantity,r.safety_quantity,c.is_serialized
 ), shortages as (
  select s.id,s.sku,s.display_name,s.base_unit_code,s.available,
   coalesce(i.remaining,0) as open_purchase_quantity,s.minimum_quantity,s.target_quantity,
   greatest(0,s.target_quantity-s.available-coalesce(i.remaining,0)) as suggested_quantity
  from onhand s left join incoming i on i.item_id=s.id
  where not s.is_serialized and s.available<=greatest(s.minimum_quantity,s.safety_quantity)
 ), first_rows as (select * from shortages order by suggested_quantity desc,sku,id limit 200)
 select jsonb_build_object('activity_id',p_activity,'universe',u,'days',p_days,'as_of',now(),
  'sales_lines',sold.lines,'revenue_fcfa',sold.revenue::text,'missing_cost_lines',sold.missing_cost,
  'cost_fcfa',sold.cost::text,'gross_margin_fcfa',sold.margin::text,
  'open_purchase_orders',orders.open_orders,'supplier_payable_fcfa',orders.payable::text,
  'low_stock_count',(select count(*) from shortages),
  'replenishment',(select coalesce(jsonb_agg(jsonb_build_object('item_id',id,'sku',sku,'name',display_name,
    'unit',base_unit_code,'available',available::text,'open_purchase_quantity',open_purchase_quantity::text,
    'minimum',minimum_quantity::text,'target',target_quantity::text,'suggested_quantity',suggested_quantity::text)
    order by suggested_quantity desc,sku,id),'[]'::jsonb) from first_rows))
 into answer from sold cross join orders;
 return answer;
end $$;

-- Append-only CRM follow-up register (no message delivery, payment or external side effect).
create table bootik.bk_followup_events(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,
 actor uuid not null,task_id uuid not null references bootik.bk_followup_events(id),
 kind text not null check(kind in ('create','complete')),
 partner_kind text not null check(partner_kind in ('customer','supplier')),partner_id uuid not null,
 due_date date not null, note text not null check(length(note) between 3 and 500),
 created_at timestamptz not null default clock_timestamp(),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id),
 check((kind='create' and id=task_id) or (kind='complete' and id<>task_id))
);
create unique index bk_followup_one_completion on bootik.bk_followup_events(task_id) where kind='complete';
create index bk_followup_scope on bootik.bk_followup_events(organization_id,app_id,activity_id,location_id,due_date);
alter table bootik.bk_followup_events enable row level security;
alter table bootik.bk_followup_events force row level security;
revoke all on bootik.bk_followup_events from public,anon,authenticated;

create function bootik.bk_followup_action(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_followup_events%rowtype; src bootik.bk_followup_events%rowtype;
 k text; pk text; pid uuid; tid uuid; due date; msg text; d date;
begin
 perform bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 if p_id is null or jsonb_typeof(p_data) is distinct from 'object' then raise exception 'BOOTIK_FOLLOWUP_INVALID';end if;
 k:=p_data->>'kind';msg:=btrim(coalesce(p_data->>'note',''));
 if k is null or k not in ('create','complete') or length(msg) not between 3 and 500 then raise exception 'BOOTIK_FOLLOWUP_INVALID';end if;
 tid:=case when k='create' then p_id else (p_data->>'task_id')::uuid end;
 if tid is null then raise exception 'BOOTIK_FOLLOWUP_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':followup:'||tid::text,0));
 if k='create' then
  pk:=p_data->>'partner_kind';pid:=(p_data->>'partner_id')::uuid;
  if coalesce(p_data->>'due_date','') !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' then raise exception 'BOOTIK_FOLLOWUP_INVALID';end if;
  due:=(p_data->>'due_date')::date;
  if pk is null or pk not in ('customer','supplier') or pid is null or due is null then raise exception 'BOOTIK_FOLLOWUP_INVALID';end if;
 else
  select * into src from bootik.bk_followup_events where id=tid and kind='create' and organization_id=p_org and app_id=p_app and activity_id=p_activity and location_id=p_site;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  pk:=src.partner_kind;pid:=src.partner_id;due:=src.due_date;
 end if;
 select * into old from bootik.bk_followup_events where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.actor,old.activity_id,old.location_id,old.task_id,old.kind,old.partner_kind,old.partner_id,old.due_date,old.note)
   is distinct from (p_actor,p_activity,p_site,tid,k,pk,pid,due,msg) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
  return old.id;
 end if;
 if k='create' then
  d:=(now() at time zone 'Africa/Douala')::date;
  if due<d or due>d+365 then raise exception 'BOOTIK_FOLLOWUP_INVALID';end if;
  if not ((pk='customer' and exists(select 1 from bootik.bk_customers where id=pid and organization_id=p_org and app_id=p_app and activity_id=p_activity and status='active'))
  or (pk='supplier' and exists(select 1 from bootik.bk_suppliers where id=pid and organization_id=p_org and app_id=p_app and activity_id=p_activity and status='active')))
  then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 elsif exists(select 1 from bootik.bk_followup_events where task_id=tid and kind='complete') then
  raise exception 'BOOTIK_FOLLOWUP_CLOSED';
 end if;
 insert into bootik.bk_followup_events(id,organization_id,app_id,activity_id,location_id,actor,task_id,kind,partner_kind,partner_id,due_date,note)
 values(p_id,p_org,p_app,p_activity,p_site,p_actor,tid,k,pk,pid,due,msg);
 return p_id;
end $$;

create function bootik.bk_followup_list(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare u text; answer jsonb;
begin
 u:=bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 with tasks as (
 select t.id,t.partner_kind,t.partner_id,
 case when t.partner_kind='customer' then c.display_name else s.display_name end as partner_name,
 t.due_date,t.note,t.created_at,e.created_at as completed_at,e.note as outcome,
 case when e.id is not null then 'completed' when t.due_date<(now() at time zone 'Africa/Douala')::date then 'overdue' else 'open' end as state
 from bootik.bk_followup_events t left join bootik.bk_followup_events e on e.task_id=t.id and e.kind='complete'
 and (e.organization_id,e.app_id,e.activity_id,e.location_id)=(t.organization_id,t.app_id,t.activity_id,t.location_id)
 left join bootik.bk_customers c on t.partner_kind='customer' and (c.id,c.organization_id,c.app_id,c.activity_id)=(t.partner_id,t.organization_id,t.app_id,t.activity_id)
 left join bootik.bk_suppliers s on t.partner_kind='supplier' and (s.id,s.organization_id,s.app_id,s.activity_id)=(t.partner_id,t.organization_id,t.app_id,t.activity_id)
 where t.organization_id=p_org and t.app_id=p_app and t.activity_id=p_activity and t.location_id=p_site and t.kind='create'
 ), shown as (select * from tasks order by (completed_at is not null),due_date,id limit 200)
 select jsonb_build_object('activity_id',p_activity,'universe',u,'total',(select count(*) from tasks),
 'items',(select coalesce(jsonb_agg(to_jsonb(shown) order by (completed_at is not null),due_date,id),'[]'::jsonb) from shown)) into answer;
 return answer;
end $$;
revoke all on function bootik.bk_assert_business_scope(uuid,uuid,uuid,uuid,uuid,text),
 bootik.bk_business_overview(uuid,uuid,uuid,uuid,uuid,integer),
 bootik.bk_followup_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),
 bootik.bk_followup_list(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;


-- Multi-line purchasing: one immutable header, atomic creation of existing canonical purchase lines.
create table bootik.bk_purchase_groups(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,
 actor uuid not null,supplier_id uuid not null,reference text not null,payload jsonb not null,line_ids uuid[] not null,
 created_at timestamptz not null default clock_timestamp(),
 unique(organization_id,app_id,activity_id,location_id,reference),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(supplier_id,organization_id,activity_id,app_id) references bootik.bk_suppliers(id,organization_id,activity_id,app_id),
 check(cardinality(line_ids) between 2 and 20)
);
alter table bootik.bk_purchase_groups enable row level security;
alter table bootik.bk_purchase_groups force row level security;
revoke all on bootik.bk_purchase_groups from public,anon,authenticated;
create function bootik.bk_purchase_group_scope(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_op text)
returns void language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare u text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
 if p_op not in ('purchase-create','purchases') or not bootik.bk_permits_operation(p_org,p_app,p_actor,p_op,'{}'::jsonb)
 or not bootik.bk_resource_gate(p_org,p_app,p_actor,p_site,p_op,'{}'::jsonb)
 or not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,p_activity)
 or not bootik.bk_resource_activity_access(p_org,p_app,p_actor,p_site,p_activity) then
 raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select a.universe_code into u from bootik.bk_activities a join bootik.bk_activity_locations l
 on (l.activity_id,l.organization_id,l.app_id)=(a.id,a.organization_id,a.app_id)
 where a.id=p_activity and a.organization_id=p_org and a.app_id=p_app and a.status='active' and l.location_id=p_site;
 if not found or not bootik.bk_has_capability(p_org,p_app,u,'purchases') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
end $$;
create function bootik.bk_purchase_group_create(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_supplier uuid,p_reference text,p_lines jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_purchase_groups%rowtype; line jsonb; idx integer:=0; bid uuid; lid uuid; ids uuid[]:=array[]::uuid[]; balances uuid[]:=array[]::uuid[]; q numeric; cost bigint; total numeric:=0; ref text;
begin
 perform bootik.bk_purchase_group_scope(p_org,p_app,p_actor,p_site,p_activity,'purchase-create');
 ref:=btrim(coalesce(p_reference,''));
 if p_id is null or p_supplier is null or length(ref) not between 3 and 60 or jsonb_typeof(p_lines) is distinct from 'array' then raise exception 'BOOTIK_GROUP_INVALID';end if;
 if jsonb_array_length(p_lines) not between 2 and 20 then raise exception 'BOOTIK_GROUP_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':purchase-group:'||p_id::text,0));
 select * into old from bootik.bk_purchase_groups where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.actor,old.activity_id,old.location_id,old.supplier_id,old.reference,old.payload) is distinct from (p_actor,p_activity,p_site,p_supplier,ref,p_lines) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;
  return old.id;
 end if;
 if not exists(select 1 from bootik.bk_suppliers where id=p_supplier and organization_id=p_org and app_id=p_app and activity_id=p_activity and status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 for line in select value from jsonb_array_elements(p_lines) loop
  idx:=idx+1;bid:=(line->>'balance_id')::uuid;q:=(line->>'quantity')::numeric;cost:=(line->>'unit_cost_fcfa')::bigint;
  if bid is null or bid=any(balances) or q is null or cost is null or q<=0 or cost<0 then raise exception 'BOOTIK_GROUP_INVALID';end if;
  if not exists(select 1 from bootik.bk_inventory_balances b where b.id=bid and b.organization_id=p_org and b.app_id=p_app and b.location_id=p_site and b.activity_id=p_activity) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  balances:=array_append(balances,bid);total:=total+q*cost;
  if total>9007199254740991 then raise exception 'BOOTIK_GROUP_INVALID';end if;
  -- Deterministic child identifier is only an idempotency key, not a secret.
  lid:=md5(p_id::text||':line:'||idx::text)::uuid;
  perform bootik.bk_purchase_create(p_org,p_app,p_actor,p_site,lid,p_supplier,bid,ref||'/'||lpad(idx::text,2,'0'),q,cost);
  ids:=array_append(ids,lid);
 end loop;
 insert into bootik.bk_purchase_groups(id,organization_id,app_id,activity_id,location_id,actor,supplier_id,reference,payload,line_ids)
 values(p_id,p_org,p_app,p_activity,p_site,p_actor,p_supplier,ref,p_lines,ids);
 return p_id;
end $$;
create function bootik.bk_purchase_group_list(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare answer jsonb;
begin
 perform bootik.bk_purchase_group_scope(p_org,p_app,p_actor,p_site,p_activity,'purchases');
 with groups as (
 select g.id,g.reference,g.supplier_id,s.display_name as supplier_name,g.created_at,
  cardinality(g.line_ids) as line_count,
  count(o.id) filter(where o.received_quantity=o.quantity) as received_lines,
  coalesce(sum(o.quantity*o.unit_cost_fcfa),0)::text as ordered_fcfa,
  coalesce(sum(o.received_amount_fcfa),0)::text as received_fcfa,
  coalesce(sum(o.received_amount_fcfa-o.paid_amount_fcfa),0)::text as payable_fcfa,
  g.line_ids
 from bootik.bk_purchase_groups g join bootik.bk_suppliers s on (s.id,s.organization_id,s.app_id,s.activity_id)=(g.supplier_id,g.organization_id,g.app_id,g.activity_id)
 join bootik.bk_purchase_orders o on o.id=any(g.line_ids) and (o.organization_id,o.app_id,o.activity_id,o.location_id)=(g.organization_id,g.app_id,g.activity_id,g.location_id)
 where g.organization_id=p_org and g.app_id=p_app and g.location_id=p_site and g.activity_id=p_activity
 group by g.id,s.display_name order by g.created_at desc,g.id limit 201
 ), shown as (select * from groups limit 200)
 select jsonb_build_object('items',coalesce((select jsonb_agg(to_jsonb(shown) order by created_at desc,id) from shown),'[]'::jsonb),'truncated',(select count(*)>200 from groups)) into answer;
 return answer;
end $$;
revoke all on function bootik.bk_purchase_group_scope(uuid,uuid,uuid,uuid,uuid,text),bootik.bk_purchase_group_create(uuid,uuid,uuid,uuid,uuid,uuid,uuid,text,jsonb),bootik.bk_purchase_group_list(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;



-- Source: docs/bootik-n0/stock-event-grants.sql
-- Test-only grants for the existing isolated BOOTIK runtime role.
create policy bk_runtime_access on bootik.bk_stock_event_receipts to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_stock_event_receipts to bootik_runtime;
grant execute on function bootik.bk_record_stock_event(uuid,uuid,uuid,uuid,uuid,uuid,text,numeric,text,text,bigint) to bootik_runtime;

-- Isolated runtime for count batches and transfer receipts; no client grants.
create policy bk_runtime_access on bootik.bk_count_batches to bootik_runtime using(true) with check(true);
create policy bk_runtime_access on bootik.bk_stock_transfers to bootik_runtime using(true) with check(true);
create policy bk_runtime_access on bootik.bk_transfer_receipts to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_count_batches,bootik.bk_stock_transfers,bootik.bk_transfer_receipts to bootik_runtime;
grant update(received) on bootik.bk_stock_transfers to bootik_runtime;
grant execute on function bootik.bk_count_batch(uuid,uuid,uuid,uuid,uuid,uuid,text,jsonb),bootik.bk_ship_transfer(uuid,uuid,uuid,uuid,uuid,uuid,uuid,numeric,text,text),bootik.bk_receive_transfer(uuid,uuid,uuid,uuid,uuid,uuid,numeric,text) to bootik_runtime;

create policy bk_runtime_access on bootik.bk_stock_imports to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_stock_imports to bootik_runtime;
grant execute on function bootik.bk_apply_stock_import(uuid,uuid,uuid,uuid,uuid,uuid,jsonb) to bootik_runtime;
grant select on bootik.bk_inventory_movements to bootik_runtime;

create policy bk_runtime_access on bootik.bk_item_sale_groups to bootik_runtime using(true) with check(true);
create policy bk_runtime_access on bootik.bk_stock_setup_receipts to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_item_sale_groups,bootik.bk_stock_setup_receipts to bootik_runtime;
grant execute on function bootik.bk_sell_item(uuid,uuid,uuid,uuid,uuid,uuid,text,numeric,bigint,uuid),bootik.bk_setup_stock(uuid,uuid,uuid,uuid,uuid,uuid,text,jsonb) to bootik_runtime;

-- Isolated runtime only: supplier purchases.
do $$ declare t text;begin foreach t in array array['bk_purchase_orders','bk_purchase_receipts','bk_supplier_payments'] loop execute format('create policy bk_runtime_access on bootik.%I to bootik_runtime using(true) with check(true)',t);end loop;end $$;
grant select,insert on bootik.bk_purchase_orders,bootik.bk_purchase_receipts,bootik.bk_supplier_payments to bootik_runtime;
grant update(received_quantity,received_amount_fcfa,paid_amount_fcfa) on bootik.bk_purchase_orders to bootik_runtime;
grant execute on function bootik.bk_purchase_create(uuid,uuid,uuid,uuid,uuid,uuid,uuid,text,numeric,bigint),bootik.bk_purchase_receive(uuid,uuid,uuid,uuid,uuid,uuid,numeric,bigint),bootik.bk_purchase_pay(uuid,uuid,uuid,uuid,uuid,uuid,bigint,text,text) to bootik_runtime;

-- Cash test runtime: all public client access remains revoked.
do $$ declare t text;begin foreach t in array array['bk_registers','bk_cash_sessions','bk_cash_checkouts','bk_cash_movements','bk_cash_operation_receipts'] loop execute format('create policy bk_runtime_access on bootik.%I to bootik_runtime using(true) with check(true)',t);end loop;end $$;
grant select,insert on bootik.bk_registers,bootik.bk_cash_sessions,bootik.bk_cash_checkouts,bootik.bk_cash_movements,bootik.bk_cash_operation_receipts to bootik_runtime;
grant update(closed_at,closed_by,expected_close_fcfa,counted_close_fcfa,variance_reason) on bootik.bk_cash_sessions to bootik_runtime;
grant execute on function bootik.bk_cash_action(uuid,uuid,uuid,uuid,text,jsonb) to bootik_runtime;

create policy bk_runtime_access on bootik.bk_register_workstations for select to bootik_runtime using(true);
create policy bk_security_access on bootik.bk_register_workstations to bootik_security_runtime using(true) with check(true);
create policy bk_security_access on bootik.bk_registers for select to bootik_security_runtime using(true);
grant select on bootik.bk_register_workstations to bootik_runtime;
grant select,insert on bootik.bk_register_workstations to bootik_security_runtime;
grant select on bootik.bk_registers to bootik_security_runtime;
grant execute on function bootik.bk_resource_allowed(uuid,uuid,uuid,uuid,text,uuid),bootik.bk_resource_activity_access(uuid,uuid,uuid,uuid,uuid),bootik.bk_resource_catalog(uuid,uuid,uuid,uuid,uuid,uuid),bootik.bk_resource_gate(uuid,uuid,uuid,uuid,text,jsonb) to bootik_runtime;
grant execute on function bootik.bk_resource_admin(uuid,uuid,uuid,uuid,uuid,jsonb) to bootik_security_runtime;

create policy bk_runtime_approval_policy on bootik.bk_approval_policies for select to bootik_runtime using(true);
create policy bk_runtime_approval_request on bootik.bk_approval_requests to bootik_runtime using(true) with check(state='pending' and approver is null and decided_at is null);
grant select on bootik.bk_approval_policies,bootik.bk_approval_requests to bootik_runtime;
grant insert(id,organization_id,app_id,location_id,activity_id,actor,kind,amount_fcfa,payload) on bootik.bk_approval_requests to bootik_runtime;
grant execute on function bootik.bk_approval_check(uuid,uuid,uuid,uuid,uuid,text,uuid,bigint,jsonb,boolean),bootik.bk_approval_preflight(uuid,uuid,uuid,uuid,text,jsonb) to bootik_runtime;
create policy bk_security_approval_policy on bootik.bk_approval_policies to bootik_security_runtime using(true) with check(true);
create policy bk_security_approval_request on bootik.bk_approval_requests to bootik_security_runtime using(true) with check(true);
grant select,insert on bootik.bk_approval_policies to bootik_security_runtime;grant update(threshold_fcfa) on bootik.bk_approval_policies to bootik_security_runtime;
grant select on bootik.bk_approval_requests to bootik_security_runtime;grant update(state,approver,decided_at,reason) on bootik.bk_approval_requests to bootik_security_runtime;
grant execute on function bootik.bk_approval_admin(uuid,uuid,uuid,uuid,uuid,jsonb) to bootik_security_runtime;

grant execute on function bootik.bk_notification_inbox(uuid,uuid,uuid,uuid),bootik.bk_notification_read(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;

grant execute on function bootik.bk_assert_sale_resource(uuid,uuid,uuid,uuid,uuid,uuid) to bootik_runtime;

-- Transverse CRM ledger: immutable event rows, no UPDATE or DELETE.
create policy bk_runtime_followups on bootik.bk_followup_events to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_followup_events to bootik_runtime;
grant execute on function bootik.bk_assert_business_scope(uuid,uuid,uuid,uuid,uuid,text),bootik.bk_business_overview(uuid,uuid,uuid,uuid,uuid,integer),bootik.bk_followup_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_followup_list(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;

create policy bk_runtime_purchase_groups on bootik.bk_purchase_groups to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_purchase_groups to bootik_runtime;
grant execute on function bootik.bk_purchase_group_scope(uuid,uuid,uuid,uuid,uuid,text),bootik.bk_purchase_group_create(uuid,uuid,uuid,uuid,uuid,uuid,uuid,text,jsonb),bootik.bk_purchase_group_list(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;

create policy bk_runtime_payment_refs on bootik.bk_cash_payment_references to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_cash_payment_references to bootik_runtime;


-- Source: supabase/drafts/bootik_finance.sql

-- Adaptation of NAXA/ZIPPLE balanced journal and scoped account plan.
-- No fiscal default, no automatic posting or implicit cash recognition.
create table bootik.bk_finance_accounts(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,
 code text not null check(code ~ '^[A-Z0-9][A-Z0-9._-]{1,19}$'),label text not null check(length(label) between 2 and 120),
 category text not null check(category in ('cash','bank','mobile_money','receivable','payable','inventory','revenue','expense','equity','other')),
 actor uuid not null,created_at timestamptz not null default clock_timestamp(),
 unique(organization_id,app_id,activity_id,code),unique(id,organization_id,app_id,activity_id),
 foreign key(activity_id,organization_id,app_id) references bootik.bk_activities(id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id)
);
create table bootik.bk_finance_entries(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,actor uuid not null,
 journal text not null check(journal in ('sales','purchases','cash','bank','general')),
 entry_date date not null,label text not null check(length(label) between 3 and 200),
 source_kind text not null check(source_kind in ('manual','sale','cost','purchase_receipt','supplier_payment','cash_expense','cash_in','cash_out','sale_return')),
 source_id uuid,lines jsonb not null,amount_fcfa numeric not null check(amount_fcfa>0),
 created_at timestamptz not null default clock_timestamp(),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id),
 check((source_kind='manual')=(source_id is null)),check(jsonb_typeof(lines)='array' and jsonb_array_length(lines) between 2 and 20)
);
create unique index bk_finance_unique_source on bootik.bk_finance_entries(organization_id,app_id,activity_id,location_id,source_kind,source_id) where source_id is not null;
create index bk_finance_period on bootik.bk_finance_entries(organization_id,app_id,activity_id,location_id,entry_date);
alter table bootik.bk_finance_accounts enable row level security;
alter table bootik.bk_finance_accounts force row level security;
alter table bootik.bk_finance_entries enable row level security;
alter table bootik.bk_finance_entries force row level security;
revoke all on bootik.bk_finance_accounts,bootik.bk_finance_entries from public,anon,authenticated;
create policy bk_runtime_finance_accounts on bootik.bk_finance_accounts to bootik_runtime using(true) with check(true);
create policy bk_runtime_finance_entries on bootik.bk_finance_entries to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_finance_accounts,bootik.bk_finance_entries to bootik_runtime;

create function bootik.bk_finance_scope(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_write boolean default false)
returns text language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare u text; f text;
begin
 u:=bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'dashboard');
 if p_write then
  select function_code into f from bootik.bk_member_functions where organization_id=p_org and app_id=p_app and user_id=p_actor;
  if found and f not in ('director','site_manager','accountant') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 end if;
 return u;
end $$;
create function bootik.bk_finance_account_create(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_code text,p_label text,p_category text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_finance_accounts%rowtype; c text; l text;
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity,true);
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and role='promoteur') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 c:=upper(btrim(coalesce(p_code,'')));l:=btrim(coalesce(p_label,''));
 if p_id is null or c !~ '^[A-Z0-9][A-Z0-9._-]{1,19}$' or length(l) not between 2 and 120 or p_category is null or p_category not in ('cash','bank','mobile_money','receivable','payable','inventory','revenue','expense','equity','other') then raise exception 'BOOTIK_ACCOUNT_INVALID';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':finance-account:'||p_id::text,0));
 select * into old from bootik.bk_finance_accounts where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.activity_id,old.actor,old.code,old.label,old.category) is distinct from (p_activity,p_actor,c,l,p_category) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 insert into bootik.bk_finance_accounts(id,organization_id,app_id,activity_id,code,label,category,actor) values(p_id,p_org,p_app,p_activity,c,l,p_category,p_actor);
 return p_id;
end $$;
-- Internal source catalog: amounts from immutable operational records, no duplicate checkout revenue.
create function bootik.bk_finance_sources(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_start date,p_end date)
returns table(kind text,source_id uuid,event_date date,amount numeric,label text)
language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity);
 return query
 select q.kind,q.id,q.d,q.amt,q.lbl from (
 select 'sale'::text as kind,s.id,(s.created_at at time zone 'Africa/Douala')::date as d,s.total_fcfa::numeric as amt,'Vente enregistrée'::text as lbl
 from bootik.bk_sales s where (s.organization_id,s.app_id,s.activity_id,s.location_id)=(p_org,p_app,p_activity,p_site)
 union all
 select 'cost',s.id,(s.created_at at time zone 'Africa/Douala')::date,s.cost_of_goods_fcfa,'Coût des marchandises vendues'
 from bootik.bk_sales s where (s.organization_id,s.app_id,s.activity_id,s.location_id)=(p_org,p_app,p_activity,p_site) and s.cost_of_goods_fcfa is not null
 union all
 select 'purchase_receipt',p.id,(p.created_at at time zone 'Africa/Douala')::date,p.amount_fcfa::numeric,'Réception fournisseur (hors fret)'
 from bootik.bk_purchase_receipts p join bootik.bk_purchase_orders o on o.id=p.order_id where (o.organization_id,o.app_id,o.activity_id,o.location_id)=(p_org,p_app,p_activity,p_site)
 union all
 select 'sale_return',r.id,(r.created_at at time zone 'Africa/Douala')::date,r.amount_fcfa::numeric,'Avoir de gestion sur retour espèces'
 from bootik.bk_customer_returns r where (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site)
 union all
 select 'supplier_payment',p.id,(p.created_at at time zone 'Africa/Douala')::date,p.amount_fcfa::numeric,'Règlement fournisseur déclaré'
 from bootik.bk_supplier_payments p join bootik.bk_purchase_orders o on o.id=p.order_id where (o.organization_id,o.app_id,o.activity_id,o.location_id)=(p_org,p_app,p_activity,p_site)
 union all
 select case m.kind when 'expense' then 'cash_expense' when 'in' then 'cash_in' else 'cash_out' end,m.id,(m.created_at at time zone 'Africa/Douala')::date,m.amount_fcfa::numeric,m.reason
 from bootik.bk_cash_movements m join bootik.bk_cash_sessions s on s.id=m.session_id join bootik.bk_registers r on r.id=s.register_id
 where (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site)
 ) q where q.amt>0 and q.d between p_start and p_end;
end $$;
create function bootik.bk_finance_post(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_finance_entries%rowtype; j text; lbl text; k text; sid uuid; day date; today date;
 raw jsonb; line jsonb; norm jsonb:='[]'::jsonb; aid uuid; dr numeric; cr numeric; td numeric:=0; tc numeric:=0; seen uuid[]:=array[]::uuid[]; src record;
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity,true);
 if p_id is null or jsonb_typeof(p_data) is distinct from 'object' then raise exception 'BOOTIK_JOURNAL_INVALID';end if;
 j:=p_data->>'journal';lbl:=btrim(coalesce(p_data->>'label',''));k:=p_data->>'source_kind';raw:=p_data->'lines';
 today:=(now() at time zone 'Africa/Douala')::date;
 if j is null or j not in ('sales','purchases','cash','bank','general') or length(lbl) not between 3 and 200 or k is null or k not in ('manual','sale','cost','purchase_receipt','supplier_payment','cash_expense','cash_in','cash_out','sale_return') or jsonb_typeof(raw) is distinct from 'array' then raise exception 'BOOTIK_JOURNAL_INVALID';end if;
 if jsonb_array_length(raw) not between 2 and 20 then raise exception 'BOOTIK_JOURNAL_INVALID';end if;
 if k='manual' then
  if p_data->>'source_id' is not null or coalesce(p_data->>'entry_date','') !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' then raise exception 'BOOTIK_JOURNAL_INVALID';end if;
  day:=(p_data->>'entry_date')::date;
  if day>today or day<today-1826 then raise exception 'BOOTIK_JOURNAL_INVALID';end if;
 else
  sid:=(p_data->>'source_id')::uuid;
  if sid is null then raise exception 'BOOTIK_JOURNAL_INVALID';end if;
  select * into src from bootik.bk_finance_sources(p_org,p_app,p_actor,p_site,p_activity,today-1826,today) s where s.kind=k and s.source_id=sid;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;day:=src.event_date;
 end if;
 for line in select value from jsonb_array_elements(raw) loop
  aid:=(line->>'account_id')::uuid;
  if aid is null or aid=any(seen) or coalesce(line->>'debit_fcfa','') !~ '^[0-9]{1,16}$' or coalesce(line->>'credit_fcfa','') !~ '^[0-9]{1,16}$' then raise exception 'BOOTIK_JOURNAL_INVALID';end if;
  dr:=(line->>'debit_fcfa')::numeric;cr:=(line->>'credit_fcfa')::numeric;
  if (dr>0)=(cr>0) or dr>9007199254740991 or cr>9007199254740991 then raise exception 'BOOTIK_JOURNAL_INVALID';end if;
  if not exists(select 1 from bootik.bk_finance_accounts where id=aid and organization_id=p_org and app_id=p_app and activity_id=p_activity) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  seen:=array_append(seen,aid);td:=td+dr;tc:=tc+cr;
  norm:=norm||jsonb_build_array(jsonb_build_object('account_id',aid,'debit_fcfa',dr::text,'credit_fcfa',cr::text));
 end loop;
 if td<>tc or td<=0 or td>9007199254740991 then raise exception 'BOOTIK_UNBALANCED_ENTRY';end if;
 if k<>'manual' then if td<>src.amount then raise exception 'BOOTIK_SOURCE_AMOUNT_MISMATCH';end if;end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':finance-entry:'||p_id::text,0));
 select * into old from bootik.bk_finance_entries where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.activity_id,old.location_id,old.actor,old.journal,old.entry_date,old.label,old.source_kind,old.source_id,old.lines) is distinct from (p_activity,p_site,p_actor,j,day,lbl,k,sid,norm) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 insert into bootik.bk_finance_entries(id,organization_id,app_id,activity_id,location_id,actor,journal,entry_date,label,source_kind,source_id,lines,amount_fcfa)
 values(p_id,p_org,p_app,p_activity,p_site,p_actor,j,day,lbl,k,sid,norm,td);
 return p_id;
end $$;
create function bootik.bk_finance_state(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_sites uuid[],p_days integer)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare u text; s uuid; today date; start_day date; answer jsonb;
begin
 u:=bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity);
 if p_days is null or p_days not in (30,90,365) or p_sites is null or cardinality(p_sites) not between 1 and 50 or not(p_site=any(p_sites)) or array_position(p_sites,null) is not null or cardinality(p_sites)<>(select count(distinct x) from unnest(p_sites) x) then raise exception 'BOOTIK_FINANCE_INVALID_SCOPE';end if;
 if cardinality(p_sites)>1 and not bootik.bk_has_capability(p_org,p_app,u,'consolidation') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 foreach s in array p_sites loop perform bootik.bk_finance_scope(p_org,p_app,p_actor,s,p_activity);end loop;
 today:=(now() at time zone 'Africa/Douala')::date;start_day:=today-(p_days-1);
 with entries as (
 select e.*,l.display_name as site_name from bootik.bk_finance_entries e join bootik.bk_locations l on (l.id,l.organization_id,l.app_id)=(e.location_id,e.organization_id,e.app_id)
 where (e.organization_id,e.app_id,e.activity_id)=(p_org,p_app,p_activity) and e.location_id=any(p_sites) and e.entry_date between start_day and today
 ), expanded as (
 select e.location_id,e.site_name,(line->>'account_id')::uuid as aid,(line->>'debit_fcfa')::numeric as dr,(line->>'credit_fcfa')::numeric as cr from entries e cross join lateral jsonb_array_elements(e.lines) line
 ), bal as (
 select a.id,a.code,a.label,a.category,coalesce(sum(x.dr),0)::text as debit_fcfa,coalesce(sum(x.cr),0)::text as credit_fcfa,(coalesce(sum(x.dr),0)-coalesce(sum(x.cr),0))::text as net_fcfa
 from bootik.bk_finance_accounts a left join expanded x on x.aid=a.id where (a.organization_id,a.app_id,a.activity_id)=(p_org,p_app,p_activity) group by a.id
 ), per_site as (
 select l.id,l.display_name,coalesce(sum(e.amount_fcfa),0)::text as debit_fcfa,coalesce(sum(e.amount_fcfa),0)::text as credit_fcfa,count(e.id) as entry_count
 from bootik.bk_locations l left join entries e on e.location_id=l.id where l.organization_id=p_org and l.app_id=p_app and l.id=any(p_sites) group by l.id,l.display_name
 ), visible as (select id,location_id,site_name,journal,entry_date,label,source_kind,source_id,lines,amount_fcfa::text as amount_fcfa from entries order by entry_date desc,created_at desc,id limit 200),
 pending as (
 select q.kind,q.source_id,q.event_date,q.amount::text as amount_fcfa,q.label from bootik.bk_finance_sources(p_org,p_app,p_actor,p_site,p_activity,start_day,today) q
 where not exists(select 1 from bootik.bk_finance_entries e where (e.organization_id,e.app_id,e.activity_id,e.location_id,e.source_kind,e.source_id)=(p_org,p_app,p_activity,p_site,q.kind,q.source_id))
 order by q.event_date desc,q.kind,q.source_id limit 101
 ), pending_shown as (select * from pending limit 100)
 select jsonb_build_object('activity_id',p_activity,'universe',u,'start_date',start_day,'end_date',today,'sites',p_sites,
 'accounts',coalesce((select jsonb_agg(to_jsonb(bal) order by code) from bal),'[]'::jsonb),
 'site_totals',coalesce((select jsonb_agg(to_jsonb(per_site) order by display_name,id) from per_site),'[]'::jsonb),
 'entries',coalesce((select jsonb_agg(to_jsonb(visible) order by entry_date desc,id) from visible),'[]'::jsonb),
 'entry_count',(select count(*) from entries),'total_debit_fcfa',coalesce((select sum(dr) from expanded),0)::text,'total_credit_fcfa',coalesce((select sum(cr) from expanded),0)::text,
 'pending',coalesce((select jsonb_agg(to_jsonb(pending_shown) order by event_date desc,kind,source_id) from pending_shown),'[]'::jsonb),
 'pending_truncated',(select count(*)>100 from pending),'consolidation_allowed',bootik.bk_has_capability(p_org,p_app,u,'consolidation')) into answer;
 return answer;
end $$;
revoke all on function bootik.bk_finance_scope(uuid,uuid,uuid,uuid,uuid,boolean),bootik.bk_finance_account_create(uuid,uuid,uuid,uuid,uuid,uuid,text,text,text),bootik.bk_finance_sources(uuid,uuid,uuid,uuid,uuid,date,date),bootik.bk_finance_post(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_finance_state(uuid,uuid,uuid,uuid,uuid,uuid[],integer) from public,anon,authenticated;
grant execute on function bootik.bk_finance_scope(uuid,uuid,uuid,uuid,uuid,boolean),bootik.bk_finance_account_create(uuid,uuid,uuid,uuid,uuid,uuid,text,text,text),bootik.bk_finance_sources(uuid,uuid,uuid,uuid,uuid,date,date),bootik.bk_finance_post(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_finance_state(uuid,uuid,uuid,uuid,uuid,uuid[],integer) to bootik_runtime;


-- Source: supabase/drafts/bootik_management.sql

-- NAXA SERVICES v4 performance objectives and management-record event pattern.
create table bootik.bk_objectives(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,actor uuid not null,
 period_type text not null check(period_type in ('daily','monthly','annual')),period_start date not null,period_end date not null,
 version integer not null check(version>0),target_fcfa bigint not null check(target_fcfa between 1 and 9007199254740991),
 reason text not null check(length(reason) between 3 and 500),created_at timestamptz not null default clock_timestamp(),
 unique(organization_id,app_id,activity_id,location_id,period_type,period_start,version),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id),check(period_end>=period_start)
);
create table bootik.bk_charge_plans(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,actor uuid not null,
 label text not null check(length(label) between 3 and 160),category text not null check(category in ('rent','utilities','internet','tax','transport','fuel','maintenance','payroll','bank_fees','cleaning','administration','other')),
 cadence text not null check(cadence in ('once','monthly','annual')),first_due date not null,ends_on date not null,expected_fcfa bigint not null check(expected_fcfa between 1 and 9007199254740991),
 cost_center text not null check(length(cost_center)<=100),created_at timestamptz not null default clock_timestamp(),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id),
 check(ends_on>=first_due and ends_on<=first_due+1826),check(cadence<>'once' or ends_on=first_due)
);
create table bootik.bk_charge_occurrences(
 id uuid primary key,plan_id uuid not null references bootik.bk_charge_plans(id),due_date date not null,actual_fcfa bigint not null check(actual_fcfa between 1 and 9007199254740991),
 actor uuid not null,reference text not null check(length(reference) between 1 and 160),created_at timestamptz not null default clock_timestamp(),unique(plan_id,due_date)
);
create table bootik.bk_charge_settlements(
 id uuid primary key,occurrence_id uuid not null references bootik.bk_charge_occurrences(id),
 -- A verified scoped accounting entry is linked, never reposted. Link is not bank verification.
 entry_id uuid not null unique references bootik.bk_finance_entries(id),
 actor uuid not null,amount_fcfa numeric not null check(amount_fcfa>0),created_at timestamptz not null default clock_timestamp()
);
do $$ declare t text;begin foreach t in array array['bk_objectives','bk_charge_plans','bk_charge_occurrences','bk_charge_settlements'] loop
 execute format('alter table bootik.%I enable row level security',t);
 execute format('alter table bootik.%I force row level security',t);
 execute format('revoke all on bootik.%I from public,anon,authenticated',t);
 execute format('create policy bk_management_runtime on bootik.%I to bootik_runtime using(true) with check(true)',t);
 execute format('grant select,insert on bootik.%I to bootik_runtime',t);
end loop;end $$;

create function bootik.bk_objective_create(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_objectives%rowtype; k text; d date; last_day date; t bigint; why text; rev integer; today date;
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity,true);
 k:=p_data->>'period_type';why:=btrim(coalesce(p_data->>'reason',''));
 if p_id is null or k is null or k not in ('daily','monthly','annual') or coalesce(p_data->>'period_start','') !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' or coalesce(p_data->>'target_fcfa','') !~ '^[0-9]{1,16}$' or length(why) not between 3 and 500 then raise exception 'BOOTIK_OBJECTIVE_INVALID';end if;
 d:=(p_data->>'period_start')::date;t:=(p_data->>'target_fcfa')::bigint;today:=(now() at time zone 'Africa/Douala')::date;
 if t not between 1 and 9007199254740991 or d<today-366 or d>today+366 or (k='monthly' and d<>date_trunc('month',d::timestamp)::date) or (k='annual' and d<>date_trunc('year',d::timestamp)::date) then raise exception 'BOOTIK_OBJECTIVE_INVALID';end if;
 last_day:=case k when 'daily' then d when 'monthly' then (d+interval '1 month'-interval '1 day')::date else (d+interval '1 year'-interval '1 day')::date end;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':goal:'||p_activity::text||p_site::text||k||d::text,0));
 select * into old from bootik.bk_objectives where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.activity_id,old.location_id,old.actor,old.period_type,old.period_start,old.target_fcfa,old.reason) is distinct from (p_activity,p_site,p_actor,k,d,t,why) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 select coalesce(max(version),0)+1 into rev from bootik.bk_objectives where (organization_id,app_id,activity_id,location_id,period_type,period_start)=(p_org,p_app,p_activity,p_site,k,d);
 insert into bootik.bk_objectives(id,organization_id,app_id,activity_id,location_id,actor,period_type,period_start,period_end,version,target_fcfa,reason) values(p_id,p_org,p_app,p_activity,p_site,p_actor,k,d,last_day,rev,t,why);return p_id;
end $$;

create function bootik.bk_objective_state(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare u text; today date; advanced boolean; answer jsonb;
begin
 u:=bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity);today:=(now() at time zone 'Africa/Douala')::date;advanced:=bootik.bk_has_capability(p_org,p_app,u,'advanced_forecast');
 with latest as (
 select distinct on(period_type,period_start) * from bootik.bk_objectives where (organization_id,app_id,activity_id,location_id)=(p_org,p_app,p_activity,p_site) order by period_type,period_start,version desc
 ), recent as (select * from latest order by period_start desc,period_type limit 100),
 actual as (
 select o.*,coalesce(s.revenue,0) as achieved,greatest(0,least(today-1,o.period_end)-o.period_start+1) as elapsed,
 greatest(0,o.period_end-greatest(today-1,o.period_start-1)) as remaining,coalesce(s.complete_revenue,0) as complete_revenue
 from recent o left join lateral(
 select sum(total_fcfa) as revenue,sum(total_fcfa) filter(where created_at<today::timestamp at time zone 'Africa/Douala') as complete_revenue
 from bootik.bk_sales where (organization_id,app_id,activity_id,location_id)=(p_org,p_app,p_activity,p_site)
 and created_at>=o.period_start::timestamp at time zone 'Africa/Douala' and created_at<(o.period_end+1)::timestamp at time zone 'Africa/Douala' and created_at<=now()
 ) s on true
 ), calculated as (
 select a.*,case when advanced and elapsed>0 and remaining>0 then greatest(achieved,round(complete_revenue+complete_revenue/elapsed*remaining)) when advanced and remaining=0 then achieved end as projection
 from actual a
 )
 select jsonb_build_object('advanced_forecast',advanced,'as_of',today,'items',coalesce(jsonb_agg(jsonb_build_object(
 'id',id,'period_type',period_type,'period_start',period_start,'period_end',period_end,'version',version,'reason',reason,'target_fcfa',target_fcfa::text,
 'actual_fcfa',achieved::text,'progress_pct',round(achieved*100/target_fcfa,1),'remaining_days',remaining,
 'projection_fcfa',projection::text,'daily_recovery_fcfa',case when projection is not null and remaining>0 then ceil(greatest(0,target_fcfa-projection)/remaining)::text end
 ) order by period_start desc,period_type),'[]'::jsonb)) into answer from calculated;
 return answer;
end $$;

create function bootik.bk_charge_action(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare k text; pl bootik.bk_charge_plans%rowtype; oc bootik.bk_charge_occurrences%rowtype; st bootik.bk_charge_settlements%rowtype; e bootik.bk_finance_entries%rowtype;
 pid uuid; oid uuid; eid uuid; d date; end_d date; today date; a bigint; lbl text; cat text; cadence text; ctr text; ref text; paid numeric; expense_debit numeric; funding_credit numeric;
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity,true);
 k:=p_data->>'kind';today:=(now() at time zone 'Africa/Douala')::date;
 if p_id is null or k is null or k not in ('plan','occurrence','settle') then raise exception 'BOOTIK_CHARGE_INVALID';end if;
 if k='plan' then
  lbl:=btrim(coalesce(p_data->>'label',''));cat:=p_data->>'category';cadence:=p_data->>'cadence';ctr:=btrim(coalesce(p_data->>'cost_center',''));
  if length(lbl) not between 3 and 160 or cat is null or cadence is null or length(ctr)>100 or coalesce(p_data->>'first_due','') !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' or coalesce(p_data->>'ends_on','') !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' or coalesce(p_data->>'expected_fcfa','') !~ '^[0-9]{1,16}$' then raise exception 'BOOTIK_CHARGE_INVALID';end if;
  d:=(p_data->>'first_due')::date;end_d:=(p_data->>'ends_on')::date;a:=(p_data->>'expected_fcfa')::bigint;
  if d<today-366 or d>today+366 then raise exception 'BOOTIK_CHARGE_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':charge:'||p_id::text,0));
  select * into pl from bootik.bk_charge_plans where id=p_id and organization_id=p_org and app_id=p_app;
  if found then if (pl.activity_id,pl.location_id,pl.actor,pl.label,pl.category,pl.cadence,pl.first_due,pl.ends_on,pl.expected_fcfa,pl.cost_center) is distinct from (p_activity,p_site,p_actor,lbl,cat,cadence,d,end_d,a,ctr) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return pl.id;end if;
  insert into bootik.bk_charge_plans(id,organization_id,app_id,activity_id,location_id,actor,label,category,cadence,first_due,ends_on,expected_fcfa,cost_center) values(p_id,p_org,p_app,p_activity,p_site,p_actor,lbl,cat,cadence,d,end_d,a,ctr);return p_id;
 elsif k='occurrence' then
  pid:=(p_data->>'plan_id')::uuid;
  select * into pl from bootik.bk_charge_plans where id=pid and (organization_id,app_id,activity_id,location_id)=(p_org,p_app,p_activity,p_site);
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if coalesce(p_data->>'due_date','') !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' or coalesce(p_data->>'actual_fcfa','') !~ '^[0-9]{1,16}$' then raise exception 'BOOTIK_CHARGE_INVALID';end if;
  d:=(p_data->>'due_date')::date;a:=(p_data->>'actual_fcfa')::bigint;ref:=btrim(coalesce(p_data->>'reference',''));
  if length(ref) not between 1 and 160 or not exists(select 1 from generate_series(0,case pl.cadence when 'once' then 0 when 'monthly' then 60 else 5 end) n where (pl.first_due+case pl.cadence when 'monthly' then n*interval '1 month' when 'annual' then n*interval '1 year' else interval '0 day' end)::date=d and d<=pl.ends_on) then raise exception 'BOOTIK_CHARGE_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':charge-plan:'||pid::text,0));
  select * into oc from bootik.bk_charge_occurrences where id=p_id and plan_id=pid;
  if found then if (oc.actor,oc.due_date,oc.actual_fcfa,oc.reference) is distinct from (p_actor,d,a,ref) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return oc.id;end if;
  insert into bootik.bk_charge_occurrences(id,plan_id,due_date,actual_fcfa,actor,reference) values(p_id,pid,d,a,p_actor,ref);return p_id;
 else
  oid:=(p_data->>'occurrence_id')::uuid;eid:=(p_data->>'entry_id')::uuid;
  select c.* into oc from bootik.bk_charge_occurrences c join bootik.bk_charge_plans p on p.id=c.plan_id where c.id=oid and (p.organization_id,p.app_id,p.activity_id,p.location_id)=(p_org,p_app,p_activity,p_site);
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select * into e from bootik.bk_finance_entries where id=eid and (organization_id,app_id,activity_id,location_id)=(p_org,p_app,p_activity,p_site);
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  -- Only payment-like journal entries, not revenues or supplier stock purchases. Explicit allocation.
  select coalesce(sum((l->>'debit_fcfa')::numeric) filter(where ac.category in ('expense','payable')),0),coalesce(sum((l->>'credit_fcfa')::numeric) filter(where ac.category in ('cash','bank','mobile_money')),0)
   into expense_debit,funding_credit from jsonb_array_elements(e.lines) l join bootik.bk_finance_accounts ac on ac.id=(l->>'account_id')::uuid and (ac.organization_id,ac.app_id,ac.activity_id)=(p_org,p_app,p_activity);
  if e.source_kind not in ('manual','cash_expense') or expense_debit<>e.amount_fcfa or funding_credit<>e.amount_fcfa then raise exception 'BOOTIK_CHARGE_ENTRY_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':charge-occurrence:'||oid::text,0));
  select * into st from bootik.bk_charge_settlements where id=p_id and occurrence_id=oid;
  if found then if (st.actor,st.entry_id) is distinct from (p_actor,eid) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return st.id;end if;
  select coalesce(sum(amount_fcfa),0) into paid from bootik.bk_charge_settlements where occurrence_id=oid;
  if paid+e.amount_fcfa>oc.actual_fcfa then raise exception 'BOOTIK_CHARGE_OVERPAYMENT';end if;
  insert into bootik.bk_charge_settlements(id,occurrence_id,entry_id,actor,amount_fcfa) values(p_id,oid,eid,p_actor,e.amount_fcfa);return p_id;
 end if;
end $$;

create function bootik.bk_charge_state(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare today date; answer jsonb;
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity);today:=(now() at time zone 'Africa/Douala')::date;
 with plans as (select * from bootik.bk_charge_plans where (organization_id,app_id,activity_id,location_id)=(p_org,p_app,p_activity,p_site)),
 slots as (
 select p.id as plan_id,p.label,p.category,p.cost_center,p.expected_fcfa,ds.due_date from plans p cross join lateral
 (select (p.first_due+case p.cadence when 'monthly' then n*interval '1 month' when 'annual' then n*interval '1 year' else interval '0 day' end)::date as due_date from generate_series(0,case p.cadence when 'once' then 0 when 'monthly' then 60 else 5 end) n) ds
 where ds.due_date<=p.ends_on and ds.due_date<=today+90
 ), slots_state as (
 select s.*,o.id as occurrence_id,o.actual_fcfa,o.reference,coalesce(paid.amount,0) as paid_fcfa,
 case when o.id is null then case when s.due_date<today then 'overdue_unconfirmed' else 'planned' end
 when coalesce(paid.amount,0)=o.actual_fcfa then 'settled_recorded'
 when s.due_date<today then 'overdue' when coalesce(paid.amount,0)>0 then 'partial' else 'open' end as state
 from slots s left join bootik.bk_charge_occurrences o on o.plan_id=s.plan_id and o.due_date=s.due_date
 left join lateral(select sum(amount_fcfa) as amount from bootik.bk_charge_settlements where occurrence_id=o.id) paid on true
 ), visible as (select * from slots_state order by due_date desc,plan_id limit 200),
 eligible as (
 select e.id,e.entry_date,e.label,e.amount_fcfa::text as amount_fcfa from bootik.bk_finance_entries e
 where (e.organization_id,e.app_id,e.activity_id,e.location_id)=(p_org,p_app,p_activity,p_site) and e.source_kind in ('manual','cash_expense')
 and not exists(select 1 from bootik.bk_charge_settlements where entry_id=e.id)
 and (select coalesce(sum((l->>'debit_fcfa')::numeric) filter(where ac.category in ('expense','payable')),0)=e.amount_fcfa and coalesce(sum((l->>'credit_fcfa')::numeric) filter(where ac.category in ('cash','bank','mobile_money')),0)=e.amount_fcfa from jsonb_array_elements(e.lines) l join bootik.bk_finance_accounts ac on ac.id=(l->>'account_id')::uuid and (ac.organization_id,ac.app_id,ac.activity_id)=(p_org,p_app,p_activity))
 order by e.entry_date desc,e.id limit 100
 )
 select jsonb_build_object('as_of',today,'plans_count',(select count(*) from plans),'slot_count',(select count(*) from slots_state),
 'items',coalesce((select jsonb_agg(jsonb_build_object('plan_id',plan_id,'label',label,'category',category,'cost_center',cost_center,'due_date',due_date,'expected_fcfa',expected_fcfa::text,'occurrence_id',occurrence_id,'actual_fcfa',actual_fcfa::text,'reference',reference,'paid_fcfa',paid_fcfa::text,'state',state) order by due_date desc,plan_id) from visible),'[]'::jsonb),
 'eligible_entries',coalesce((select jsonb_agg(to_jsonb(eligible) order by entry_date desc,id) from eligible),'[]'::jsonb),
 'confirmed_outstanding_fcfa',coalesce((select sum(actual_fcfa-paid_fcfa) from slots_state where occurrence_id is not null),0)::text,
 'planned_unconfirmed_fcfa',coalesce((select sum(expected_fcfa) from slots_state where occurrence_id is null),0)::text) into answer;
 return answer;
end $$;
revoke all on function bootik.bk_objective_create(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_objective_state(uuid,uuid,uuid,uuid,uuid),bootik.bk_charge_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_charge_state(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function bootik.bk_objective_create(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_objective_state(uuid,uuid,uuid,uuid,uuid),bootik.bk_charge_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_charge_state(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;


-- Source: supabase/drafts/bootik_people.sql

-- NAXA SERVICES attendance event / GPS proof pattern, BOOTIK site and activity scopes.
create table bootik.bk_attendance_events(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,actor uuid not null,
 kind text not null check(kind in ('clock_in','break_start','break_end','clock_out')),
 occurred_at timestamptz not null default clock_timestamp(),
 latitude numeric,longitude numeric,accuracy_m numeric,gps_at timestamptz,
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id),
 check((latitude is null and longitude is null and accuracy_m is null and gps_at is null and kind in ('break_start','break_end')) or
 (latitude is not null and longitude is not null and accuracy_m is not null and gps_at is not null and latitude between -90 and 90 and longitude between -180 and 180 and accuracy_m>0 and accuracy_m<=500))
);
create index bk_attendance_latest on bootik.bk_attendance_events(organization_id,app_id,actor,occurred_at desc,id);
create table bootik.bk_customer_profile_events(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,actor uuid not null,customer_id uuid not null,
 segment text not null check(segment in ('new','active','loyal','inactive','at_risk','professional')),
 consent text not null check(consent in ('unknown','granted','withdrawn')),
 channel text not null check(channel in ('none','whatsapp','phone','email')),
 note text not null check(length(note)<=500),reason text not null check(length(reason) between 3 and 500),created_at timestamptz not null default clock_timestamp(),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id),
 foreign key(customer_id,organization_id,activity_id,app_id) references bootik.bk_customers(id,organization_id,activity_id,app_id),
 check(consent='granted' or channel='none')
);
create index bk_crm_latest on bootik.bk_customer_profile_events(organization_id,app_id,activity_id,customer_id,created_at desc,id);
do $$ declare t text;begin foreach t in array array['bk_attendance_events','bk_customer_profile_events'] loop
 execute format('alter table bootik.%I enable row level security',t);execute format('alter table bootik.%I force row level security',t);
 execute format('revoke all on bootik.%I from public,anon,authenticated',t);
 execute format('create policy bk_people_runtime on bootik.%I to bootik_runtime using(true) with check(true)',t);
 execute format('grant select,insert on bootik.%I to bootik_runtime',t);
end loop;end $$;

create function bootik.bk_attendance_scope(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns void language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare u text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,false);
 if not bootik.bk_can_access_activity(p_org,p_app,p_actor,p_site,p_activity) or not bootik.bk_resource_activity_access(p_org,p_app,p_actor,p_site,p_activity) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 select a.universe_code into u from bootik.bk_activities a join bootik.bk_activity_locations al on (al.activity_id,al.organization_id,al.app_id)=(a.id,a.organization_id,a.app_id)
 where a.id=p_activity and a.organization_id=p_org and a.app_id=p_app and a.status='active' and al.location_id=p_site;
 if not found or not bootik.bk_has_capability(p_org,p_app,u,'profile') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
end $$;
create function bootik.bk_attendance_record(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare k text; lat numeric;lon numeric;acc numeric;at_gps timestamptz;old bootik.bk_attendance_events%rowtype;last_event bootik.bk_attendance_events%rowtype;
begin
 perform bootik.bk_attendance_scope(p_org,p_app,p_actor,p_site,p_activity);
 k:=p_data->>'kind';lat:=(p_data->>'latitude')::numeric;lon:=(p_data->>'longitude')::numeric;acc:=(p_data->>'accuracy_m')::numeric;at_gps:=(p_data->>'gps_at')::timestamptz;
 if p_id is null or k is null or k not in ('clock_in','break_start','break_end','clock_out') then raise exception 'BOOTIK_ATTENDANCE_INVALID';end if;
 -- Serialize per employee across all sites and activities; retries preserve the original proof.
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':attendance:'||p_actor::text,0));
 select * into old from bootik.bk_attendance_events where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.activity_id,old.location_id,old.actor,old.kind,old.latitude,old.longitude,old.accuracy_m,old.gps_at) is distinct from (p_activity,p_site,p_actor,k,lat,lon,acc,at_gps) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 if k in ('clock_in','clock_out') and (lat is null or lon is null or acc is null or at_gps is null) then raise exception 'BOOTIK_ATTENDANCE_GPS_REQUIRED';end if;
 if (lat is not null or lon is not null or acc is not null or at_gps is not null) and
 (lat is null or lon is null or acc is null or at_gps is null or lat not between -90 and 90 or lon not between -180 and 180 or acc not between 0.01 and 500 or abs(extract(epoch from clock_timestamp()-at_gps))>120) then raise exception 'BOOTIK_ATTENDANCE_GPS_INVALID';end if;
 select * into last_event from bootik.bk_attendance_events where organization_id=p_org and app_id=p_app and actor=p_actor order by occurred_at desc,id desc limit 1;
 if k='clock_in' then
  if last_event.id is not null and last_event.kind<>'clock_out' then raise exception 'BOOTIK_ATTENDANCE_SEQUENCE';end if;
 else
  if last_event.id is null or last_event.location_id<>p_site or last_event.activity_id<>p_activity or
  (k='break_start' and last_event.kind not in ('clock_in','break_end')) or
  (k='break_end' and last_event.kind<>'break_start') or
  (k='clock_out' and last_event.kind not in ('clock_in','break_end')) then raise exception 'BOOTIK_ATTENDANCE_SEQUENCE';end if;
 end if;
 insert into bootik.bk_attendance_events(id,organization_id,app_id,activity_id,location_id,actor,kind,latitude,longitude,accuracy_m,gps_at) values(p_id,p_org,p_app,p_activity,p_site,p_actor,k,lat,lon,acc,at_gps);
 return p_id;
end $$;
create function bootik.bk_attendance_state(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_team boolean)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare answer jsonb;last_event bootik.bk_attendance_events%rowtype;
begin
 perform bootik.bk_attendance_scope(p_org,p_app,p_actor,p_site,p_activity);
 if p_team then
  perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site,true);
  if not bootik.bk_permits_operation(p_org,p_app,p_actor,'team','{}'::jsonb) or not bootik.bk_resource_gate(p_org,p_app,p_actor,p_site,'team','{}'::jsonb) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 end if;
 select * into last_event from bootik.bk_attendance_events where organization_id=p_org and app_id=p_app and actor=p_actor order by occurred_at desc,id desc limit 1;
 with recent as (select id,actor,kind,occurred_at,(gps_at is not null) as gps_provided,accuracy_m from bootik.bk_attendance_events
 where (organization_id,app_id,activity_id,location_id)=(p_org,p_app,p_activity,p_site) and (p_team or actor=p_actor)
 and occurred_at>=now()-interval '30 days' order by occurred_at desc,id limit 200)
 select jsonb_build_object('current_state',case when last_event.id is null or last_event.kind='clock_out' then 'off' when last_event.location_id<>p_site or last_event.activity_id<>p_activity then 'other_scope' when last_event.kind='break_start' then 'paused' else 'working' end,
 'items',coalesce(jsonb_agg(to_jsonb(recent) order by occurred_at desc,id),'[]'::jsonb),'team',p_team) into answer from recent;
 return answer;
end $$;

-- Customer consent is activity-wide, with origin site and author recorded. No external contact is sent.
create function bootik.bk_crm_profile_save(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_customer_profile_events%rowtype;cid uuid;seg text;cons text;ch text;nt text;why text;
begin
 perform bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 cid:=(p_data->>'customer_id')::uuid;seg:=p_data->>'segment';cons:=p_data->>'consent';ch:=p_data->>'channel';nt:=btrim(coalesce(p_data->>'note',''));why:=btrim(coalesce(p_data->>'reason',''));
 if p_id is null or cid is null or seg is null or cons is null or ch is null or length(nt)>500 or length(why) not between 3 and 500 then raise exception 'BOOTIK_CRM_INVALID';end if;
 if not exists(select 1 from bootik.bk_customers where id=cid and organization_id=p_org and app_id=p_app and activity_id=p_activity and status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':crm-profile:'||cid::text,0));
 select * into old from bootik.bk_customer_profile_events where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.activity_id,old.location_id,old.actor,old.customer_id,old.segment,old.consent,old.channel,old.note,old.reason) is distinct from (p_activity,p_site,p_actor,cid,seg,cons,ch,nt,why) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 insert into bootik.bk_customer_profile_events(id,organization_id,app_id,activity_id,location_id,actor,customer_id,segment,consent,channel,note,reason) values(p_id,p_org,p_app,p_activity,p_site,p_actor,cid,seg,cons,ch,nt,why);return p_id;
end $$;
create function bootik.bk_crm_profiles(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare answer jsonb;
begin
 perform bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 with clients as (select c.id,c.display_name,coalesce(e.segment,'new') as segment,coalesce(e.consent,'unknown') as consent,coalesce(e.channel,'none') as channel,coalesce(e.note,'') as note,
 e.created_at as changed_at,e.reason
 from bootik.bk_customers c left join lateral(select * from bootik.bk_customer_profile_events e where (e.organization_id,e.app_id,e.activity_id,e.customer_id)=(p_org,p_app,p_activity,c.id) order by created_at desc,id desc limit 1) e on true
 where (c.organization_id,c.app_id,c.activity_id)=(p_org,p_app,p_activity) and c.status='active' order by c.display_name,c.id limit 500)
 select jsonb_build_object('items',coalesce(jsonb_agg(to_jsonb(clients) order by display_name,id),'[]'::jsonb),'limit',500) into answer from clients;
 return answer;
end $$;
revoke all on function bootik.bk_attendance_scope(uuid,uuid,uuid,uuid,uuid),bootik.bk_attendance_record(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_attendance_state(uuid,uuid,uuid,uuid,uuid,boolean),bootik.bk_crm_profile_save(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_crm_profiles(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function bootik.bk_attendance_scope(uuid,uuid,uuid,uuid,uuid),bootik.bk_attendance_record(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_attendance_state(uuid,uuid,uuid,uuid,uuid,boolean),bootik.bk_crm_profile_save(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_crm_profiles(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;


-- Source: supabase/drafts/bootik_credit.sql

-- NAXA SERVICES management records + ZIPPLE accounting aging, specialized BOOTIK sale-linked debts.
create table bootik.bk_credit_limits(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,customer_id uuid not null,actor uuid not null,
 limit_fcfa bigint not null check(limit_fcfa between 0 and 9007199254740991),reason text not null check(length(reason) between 3 and 500),
 created_at timestamptz not null default clock_timestamp(),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(customer_id,organization_id,activity_id,app_id) references bootik.bk_customers(id,organization_id,activity_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id)
);
create index bk_credit_limit_latest on bootik.bk_credit_limits(organization_id,app_id,activity_id,location_id,customer_id,created_at desc,id);
create table bootik.bk_customer_receivables(
 checkout_id uuid primary key references bootik.bk_cash_checkouts(id),organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,customer_id uuid not null,
 due_date date not null,amount_fcfa bigint not null check(amount_fcfa>0),created_at timestamptz not null default clock_timestamp(),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(customer_id,organization_id,activity_id,app_id) references bootik.bk_customers(id,organization_id,activity_id,app_id)
);
create table bootik.bk_credit_settlements(
 id uuid primary key,checkout_id uuid not null references bootik.bk_customer_receivables(checkout_id),
 entry_id uuid not null unique references bootik.bk_finance_entries(id),actor uuid not null,amount_fcfa numeric not null check(amount_fcfa>0),
 created_at timestamptz not null default clock_timestamp()
);
do $$ declare t text;begin foreach t in array array['bk_credit_limits','bk_customer_receivables','bk_credit_settlements'] loop
 execute format('alter table bootik.%I enable row level security',t);execute format('alter table bootik.%I force row level security',t);
 execute format('revoke all on bootik.%I from public,anon,authenticated',t);execute format('create policy bk_credit_runtime on bootik.%I to bootik_runtime using(true) with check(true)',t);
 execute format('grant select,insert on bootik.%I to bootik_runtime',t);
end loop;end $$;
create function bootik.bk_credit_outstanding(p_org uuid,p_app uuid,p_site uuid,p_activity uuid,p_customer uuid)
returns numeric language sql stable security invoker set search_path=pg_catalog,bootik as $$
 select coalesce(sum(r.amount_fcfa-coalesce(paid.total,0)),0) from bootik.bk_customer_receivables r
 left join lateral(select sum(amount_fcfa) as total from bootik.bk_credit_settlements where checkout_id=r.checkout_id) paid on true
 where (r.organization_id,r.app_id,r.location_id,r.activity_id,r.customer_id)=(p_org,p_app,p_site,p_activity,p_customer);
$$;
create function bootik.bk_credit_create(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_checkout uuid,p_customer uuid,p_due date,p_amount bigint)
returns void language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare lim bigint;today date;
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity,true);
 today:=(now() at time zone 'Africa/Douala')::date;
 if p_customer is null or p_due is null or p_due<today or p_due>today+365 or p_amount is null or p_amount<=0 then raise exception 'BOOTIK_CREDIT_INVALID';end if;
 if not exists(select 1 from bootik.bk_cash_checkouts c join bootik.bk_cash_sessions s on s.id=c.session_id join bootik.bk_registers r on r.id=s.register_id where c.id=p_checkout and c.actor=p_actor and c.customer_id=p_customer and c.credit_fcfa=p_amount and (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site)) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':credit:'||p_activity::text||p_site::text||p_customer::text,0));
 select limit_fcfa into lim from bootik.bk_credit_limits where (organization_id,app_id,activity_id,location_id,customer_id)=(p_org,p_app,p_activity,p_site,p_customer) order by created_at desc,id desc limit 1;
 if lim is null or bootik.bk_credit_outstanding(p_org,p_app,p_site,p_activity,p_customer)+p_amount>lim then raise exception 'BOOTIK_CREDIT_LIMIT';end if;
 insert into bootik.bk_customer_receivables(checkout_id,organization_id,app_id,activity_id,location_id,customer_id,due_date,amount_fcfa) values(p_checkout,p_org,p_app,p_activity,p_site,p_customer,p_due,p_amount);
end $$;
create function bootik.bk_credit_action(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare k text;cid uuid;chk uuid;eid uuid;lim bigint;why text;old_limit bootik.bk_credit_limits%rowtype;old_settle bootik.bk_credit_settlements%rowtype;r bootik.bk_customer_receivables%rowtype;e bootik.bk_finance_entries%rowtype;paid numeric;funds numeric;receivable numeric;
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity,true);
 k:=p_data->>'kind';
 if p_id is null or k is null or k not in ('limit','settle') then raise exception 'BOOTIK_CREDIT_INVALID';end if;
 if k='limit' then
  if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and role='promoteur') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  cid:=(p_data->>'customer_id')::uuid;why:=btrim(coalesce(p_data->>'reason',''));
  if cid is null or coalesce(p_data->>'limit_fcfa','') !~ '^[0-9]{1,16}$' or length(why) not between 3 and 500 then raise exception 'BOOTIK_CREDIT_INVALID';end if;
  lim:=(p_data->>'limit_fcfa')::bigint;
  if not exists(select 1 from bootik.bk_customers where id=cid and organization_id=p_org and app_id=p_app and activity_id=p_activity and status='active') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':credit:'||p_activity::text||p_site::text||cid::text,0));
  select * into old_limit from bootik.bk_credit_limits where id=p_id and organization_id=p_org and app_id=p_app;
  if found then
   if (old_limit.activity_id,old_limit.location_id,old_limit.actor,old_limit.customer_id,old_limit.limit_fcfa,old_limit.reason) is distinct from (p_activity,p_site,p_actor,cid,lim,why) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old_limit.id;
  end if;
  if lim<bootik.bk_credit_outstanding(p_org,p_app,p_site,p_activity,cid) then raise exception 'BOOTIK_CREDIT_LIMIT';end if;
  insert into bootik.bk_credit_limits(id,organization_id,app_id,activity_id,location_id,customer_id,actor,limit_fcfa,reason) values(p_id,p_org,p_app,p_activity,p_site,cid,p_actor,lim,why);return p_id;
 else
  chk:=(p_data->>'checkout_id')::uuid;eid:=(p_data->>'entry_id')::uuid;
  select * into r from bootik.bk_customer_receivables where checkout_id=chk and (organization_id,app_id,activity_id,location_id)=(p_org,p_app,p_activity,p_site);
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select * into e from bootik.bk_finance_entries where id=eid and (organization_id,app_id,activity_id,location_id)=(p_org,p_app,p_activity,p_site);
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select coalesce(sum((l->>'debit_fcfa')::numeric) filter(where ac.category in ('cash','bank','mobile_money')),0),coalesce(sum((l->>'credit_fcfa')::numeric) filter(where ac.category='receivable'),0)
  into funds,receivable from jsonb_array_elements(e.lines) l join bootik.bk_finance_accounts ac on ac.id=(l->>'account_id')::uuid and (ac.organization_id,ac.app_id,ac.activity_id)=(p_org,p_app,p_activity);
  if e.source_kind not in ('manual','cash_in') or funds<>e.amount_fcfa or receivable<>e.amount_fcfa or e.entry_date<(r.created_at at time zone 'Africa/Douala')::date then raise exception 'BOOTIK_CREDIT_ENTRY_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':credit:'||p_activity::text||p_site::text||r.customer_id::text,0));
  select * into old_settle from bootik.bk_credit_settlements where id=p_id and checkout_id=chk;
  if found then
   if (old_settle.actor,old_settle.entry_id) is distinct from (p_actor,eid) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old_settle.id;
  end if;
  select coalesce(sum(amount_fcfa),0) into paid from bootik.bk_credit_settlements where checkout_id=chk;
  if paid+e.amount_fcfa>r.amount_fcfa then raise exception 'BOOTIK_CREDIT_OVERPAYMENT';end if;
  insert into bootik.bk_credit_settlements(id,checkout_id,entry_id,actor,amount_fcfa) values(p_id,chk,eid,p_actor,e.amount_fcfa);return p_id;
 end if;
end $$;
create function bootik.bk_credit_state(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare answer jsonb;today date;
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity);today:=(now() at time zone 'Africa/Douala')::date;
 with debts as (
 select r.checkout_id,r.customer_id,c.display_name,r.due_date,r.amount_fcfa,coalesce(p.amount,0) as settled,r.amount_fcfa-coalesce(p.amount,0) as outstanding
 from bootik.bk_customer_receivables r join bootik.bk_customers c on c.id=r.customer_id
 left join lateral(select sum(amount_fcfa) as amount from bootik.bk_credit_settlements where checkout_id=r.checkout_id) p on true
 where (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site)
 ), visible as (select * from debts order by (outstanding>0) desc,due_date,checkout_id limit 200),
 clients as (
 select c.id,c.display_name,coalesce(l.limit_fcfa,0)::text as limit_fcfa,coalesce(d.amount,0)::text as outstanding_fcfa
 from bootik.bk_customers c left join lateral(select limit_fcfa from bootik.bk_credit_limits l where (l.organization_id,l.app_id,l.activity_id,l.location_id,l.customer_id)=(p_org,p_app,p_activity,p_site,c.id) order by created_at desc,id desc limit 1) l on true
 left join lateral(select sum(outstanding) as amount from debts where customer_id=c.id) d on true
 where (c.organization_id,c.app_id,c.activity_id)=(p_org,p_app,p_activity) and c.status='active' order by c.display_name,c.id limit 500
 ), eligible as (
 select e.id,e.entry_date,e.label,e.amount_fcfa::text as amount_fcfa from bootik.bk_finance_entries e
 where (e.organization_id,e.app_id,e.activity_id,e.location_id)=(p_org,p_app,p_activity,p_site) and e.source_kind in ('manual','cash_in')
 and not exists(select 1 from bootik.bk_credit_settlements where entry_id=e.id)
 and (select coalesce(sum((l->>'debit_fcfa')::numeric) filter(where ac.category in ('cash','bank','mobile_money')),0)=e.amount_fcfa and coalesce(sum((l->>'credit_fcfa')::numeric) filter(where ac.category='receivable'),0)=e.amount_fcfa from jsonb_array_elements(e.lines) l join bootik.bk_finance_accounts ac on ac.id=(l->>'account_id')::uuid and (ac.organization_id,ac.app_id,ac.activity_id)=(p_org,p_app,p_activity))
 order by e.entry_date desc,e.id limit 100
 )
 select jsonb_build_object('as_of',today,'customers',coalesce((select jsonb_agg(to_jsonb(clients) order by display_name,id) from clients),'[]'::jsonb),
 'items',coalesce((select jsonb_agg(jsonb_build_object('checkout_id',checkout_id,'customer_id',customer_id,'display_name',display_name,'due_date',due_date,'amount_fcfa',amount_fcfa::text,'settled_fcfa',settled::text,'outstanding_fcfa',outstanding::text,'state',case when outstanding=0 then 'settled_recorded' when due_date<today then 'overdue' when settled>0 then 'partial' else 'open' end) order by due_date,checkout_id) from visible),'[]'::jsonb),
 'eligible_entries',coalesce((select jsonb_agg(to_jsonb(eligible) order by entry_date desc,id) from eligible),'[]'::jsonb),
 'total_outstanding_fcfa',coalesce((select sum(outstanding) from debts),0)::text,'overdue_fcfa',coalesce((select sum(outstanding) from debts where due_date<today),0)::text,
 'aging',jsonb_build_object('not_due',coalesce((select sum(outstanding) from debts where due_date>=today),0)::text,'1_30',coalesce((select sum(outstanding) from debts where today-due_date between 1 and 30),0)::text,'31_60',coalesce((select sum(outstanding) from debts where today-due_date between 31 and 60),0)::text,'61_90',coalesce((select sum(outstanding) from debts where today-due_date between 61 and 90),0)::text,'over_90',coalesce((select sum(outstanding) from debts where today-due_date>90),0)::text)) into answer;
 return answer;
end $$;
revoke all on function bootik.bk_credit_outstanding(uuid,uuid,uuid,uuid,uuid),bootik.bk_credit_create(uuid,uuid,uuid,uuid,uuid,uuid,uuid,date,bigint),bootik.bk_credit_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_credit_state(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function bootik.bk_credit_outstanding(uuid,uuid,uuid,uuid,uuid),bootik.bk_credit_create(uuid,uuid,uuid,uuid,uuid,uuid,uuid,date,bigint),bootik.bk_credit_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_credit_state(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;


-- Source: supabase/drafts/bootik_returns.sql

-- ZIPPLE supplier-return event pattern, adapted to customer returns from BOOTIK paid cash sales.
-- Mixed/credit returns are blocked pending a dedicated reversal/settlement contract.
create table bootik.bk_customer_returns(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,actor uuid not null,
 checkout_id uuid not null references bootik.bk_cash_checkouts(id),sale_id uuid not null references bootik.bk_sales(id),balance_id uuid not null references bootik.bk_inventory_balances(id),
 quantity numeric(20,6) not null check(quantity>0),amount_fcfa bigint not null check(amount_fcfa>=0),disposition text not null check(disposition in ('sellable','blocked')),
 reason text not null check(length(reason) between 3 and 500),created_at timestamptz not null default clock_timestamp(),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id)
);
create index bk_return_sale on bootik.bk_customer_returns(sale_id);
create table bootik.bk_return_refunds(
 id uuid primary key,return_id uuid not null references bootik.bk_customer_returns(id),movement_id uuid not null unique references bootik.bk_cash_movements(id),
 actor uuid not null,amount_fcfa bigint not null check(amount_fcfa>0),created_at timestamptz not null default clock_timestamp()
);
do $$ declare t text;begin foreach t in array array['bk_customer_returns','bk_return_refunds'] loop
 execute format('alter table bootik.%I enable row level security',t);execute format('alter table bootik.%I force row level security',t);execute format('revoke all on bootik.%I from public,anon,authenticated',t);
 execute format('create policy bk_return_runtime on bootik.%I to bootik_runtime using(true) with check(true)',t);execute format('grant select,insert on bootik.%I to bootik_runtime',t);
end loop;end $$;
grant update(quantity_damaged) on bootik.bk_inventory_balances to bootik_runtime;

create function bootik.bk_return_action(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare k text;chk uuid;sl uuid;rid uuid;mid uuid;q numeric;amt numeric;why text;disp text;prior bootik.bk_customer_returns%rowtype;prior_refund bootik.bk_return_refunds%rowtype;
 sold bootik.bk_sales%rowtype;bal bootik.bk_inventory_balances%rowtype;ret bootik.bk_customer_returns%rowtype;mov bootik.bk_cash_movements%rowtype;
 returned numeric;paid numeric;unit_code text;newcost numeric;newqty numeric;
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity,true);
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and role='promoteur') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 k:=p_data->>'kind';if p_id is null or k is null or k not in ('receive','refund') then raise exception 'BOOTIK_RETURN_INVALID';end if;
 if k='receive' then
  chk:=(p_data->>'checkout_id')::uuid;sl:=(p_data->>'sale_id')::uuid;q:=(p_data->>'quantity')::numeric;disp:=p_data->>'disposition';why:=btrim(coalesce(p_data->>'reason',''));
  if chk is null or sl is null or q is null or q<=0 or q>1000000000 or q<>round(q,6) or disp is null or disp not in ('sellable','blocked') or length(why) not between 3 and 500 then raise exception 'BOOTIK_RETURN_INVALID';end if;
  -- Only a line actually allocated to the exact original cash checkout can be returned.
  select x.* into sold from bootik.bk_cash_checkouts c join bootik.bk_cash_sessions cs on cs.id=c.session_id join bootik.bk_registers r on r.id=cs.register_id
  cross join lateral jsonb_array_elements_text(c.sale_groups) gid join bootik.bk_item_sale_groups g on g.id=gid::uuid
  cross join lateral jsonb_array_elements(g.allocations) al join bootik.bk_sales x on x.id=(al->>'sale_id')::uuid
  where c.id=chk and c.noncash_fcfa=0 and c.credit_fcfa=0 and c.cash_fcfa=c.total_fcfa and (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site) and (x.organization_id,x.app_id,x.activity_id,x.location_id)=(p_org,p_app,p_activity,p_site) and x.id=sl
  and bootik.bk_resource_allowed(p_org,p_app,p_actor,p_site,'register',r.id);
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  -- Serialize returns with loyalty award/redemption calculations.
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':loyalty:'||p_site::text||p_activity::text,0));
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':return-sale:'||sl::text,0));
  select * into prior from bootik.bk_customer_returns where id=p_id and organization_id=p_org and app_id=p_app;
  if found then
   if (prior.activity_id,prior.location_id,prior.actor,prior.checkout_id,prior.sale_id,prior.quantity,prior.disposition,prior.reason) is distinct from (p_activity,p_site,p_actor,chk,sl,q,disp,why) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return prior.id;
  end if;
  select coalesce(sum(quantity),0) into returned from bootik.bk_customer_returns where sale_id=sl;
  if returned+q>sold.quantity then raise exception 'BOOTIK_RETURN_QUANTITY';end if;
  amt:=q*sold.unit_price_fcfa;
  if amt<>round(amt) or amt>9007199254740991 then raise exception 'BOOTIK_FRACTIONAL_XAF';end if;
  select * into bal from bootik.bk_inventory_balances where id=sold.balance_id and (organization_id,app_id,activity_id,location_id)=(p_org,p_app,p_activity,p_site) for update;
  if not found or not bootik.bk_resource_catalog(p_org,p_app,p_actor,p_site,p_activity,bal.storage_location_id) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select base_unit_code into unit_code from bootik.bk_catalog_items where id=bal.item_id and organization_id=p_org and app_id=p_app and activity_id=p_activity and (status='active' or disp='blocked');
  if not found then raise exception 'BOOTIK_ITEM_UNAVAILABLE';end if;
  if lower(unit_code) in ('unit','unite','unité','piece','pièce','bouteille','carton','pack','sac','casier','palette') and q<>trunc(q) then raise exception 'BOOTIK_RETURN_INVALID';end if;
  if disp='sellable' and bal.lot_id is not null and not exists(select 1 from bootik.bk_product_lots where id=bal.lot_id and quality_state='available' and (expires_at is null or expires_at>=(now() at time zone 'Africa/Douala')::date)) then raise exception 'BOOTIK_LOT_UNAVAILABLE';end if;
  newqty:=bal.quantity_on_hand+q;
  newcost:=case when sold.unit_cost_snapshot_fcfa is null or (bal.quantity_on_hand>0 and bal.unit_cost_fcfa is null) then null else round((bal.quantity_on_hand*coalesce(bal.unit_cost_fcfa,0)+q*sold.unit_cost_snapshot_fcfa)/newqty,6) end;
  insert into bootik.bk_customer_returns(id,organization_id,app_id,activity_id,location_id,actor,checkout_id,sale_id,balance_id,quantity,amount_fcfa,disposition,reason)
  values(p_id,p_org,p_app,p_activity,p_site,p_actor,chk,sl,bal.id,q,amt::bigint,disp,why);
  update bootik.bk_inventory_balances set quantity_on_hand=newqty,quantity_damaged=quantity_damaged+case when disp='blocked' then q else 0 end,unit_cost_fcfa=newcost,updated_at=clock_timestamp() where id=bal.id;
  insert into bootik.bk_inventory_movements(app_id,organization_id,activity_id,location_id,item_id,lot_id,movement_code,quantity_delta,unit_code,source_reference,idempotency_key,actor_user_id,reason)
  values(p_app,p_org,p_activity,p_site,bal.item_id,bal.lot_id,'sale_return',q,unit_code,p_id::text,'return:'||p_id::text,p_actor,why);
  return p_id;
 else
  rid:=(p_data->>'return_id')::uuid;mid:=(p_data->>'movement_id')::uuid;
  select * into ret from bootik.bk_customer_returns where id=rid and (organization_id,app_id,activity_id,location_id)=(p_org,p_app,p_activity,p_site);
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select m.* into mov from bootik.bk_cash_movements m join bootik.bk_cash_sessions cs on cs.id=m.session_id join bootik.bk_registers r on r.id=cs.register_id
  where m.id=mid and (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site)
  and m.kind='out' and m.created_at>=ret.created_at and m.reason='Remboursement BK-AV-'||upper(ret.id::text) and bootik.bk_resource_allowed(p_org,p_app,p_actor,p_site,'register',r.id);
  if not found then raise exception 'BOOTIK_REFUND_MOVEMENT_INVALID';end if;
  perform pg_advisory_xact_lock(hashtextextended(p_org::text||':return-refund:'||rid::text,0));
  select * into prior_refund from bootik.bk_return_refunds where id=p_id and return_id=rid;
  if found then
   if (prior_refund.actor,prior_refund.movement_id) is distinct from (p_actor,mid) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return prior_refund.id;
  end if;
  select coalesce(sum(amount_fcfa),0) into paid from bootik.bk_return_refunds where return_id=rid;
  if paid+mov.amount_fcfa>ret.amount_fcfa then raise exception 'BOOTIK_REFUND_OVERPAYMENT';end if;
  insert into bootik.bk_return_refunds(id,return_id,movement_id,actor,amount_fcfa) values(p_id,rid,mid,p_actor,mov.amount_fcfa);return p_id;
 end if;
end $$;
create function bootik.bk_return_state(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare answer jsonb;
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity);
 with source as (
 select c.id as checkout_id,c.receipt_snapshot->>'number' as receipt_number,x.id as sale_id,i.display_name,x.quantity as sold_quantity,x.unit_price_fcfa,
 coalesce(rt.qty,0) as returned_quantity,x.quantity-coalesce(rt.qty,0) as remaining_quantity
 from bootik.bk_cash_checkouts c join bootik.bk_cash_sessions cs on cs.id=c.session_id join bootik.bk_registers r on r.id=cs.register_id
 cross join lateral jsonb_array_elements_text(c.sale_groups) gid join bootik.bk_item_sale_groups g on g.id=gid::uuid
 cross join lateral jsonb_array_elements(g.allocations) al join bootik.bk_sales x on x.id=(al->>'sale_id')::uuid join bootik.bk_catalog_items i on i.id=g.item_id
 left join lateral(select sum(quantity) as qty from bootik.bk_customer_returns where sale_id=x.id) rt on true
 where (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site) and (x.organization_id,x.app_id,x.activity_id,x.location_id)=(p_org,p_app,p_activity,p_site)
 and c.noncash_fcfa=0 and c.credit_fcfa=0 and c.cash_fcfa=c.total_fcfa and x.quantity>coalesce(rt.qty,0) and bootik.bk_resource_allowed(p_org,p_app,p_actor,p_site,'register',r.id)
 order by c.created_at desc,x.id limit 200
 ), returns as (
 select t.id,'BK-AV-'||upper(t.id::text) as number,t.quantity::text as quantity,t.amount_fcfa::text as amount_fcfa,t.disposition,t.reason,t.created_at,
 coalesce(paid.amount,0)::text as refunded_fcfa,(t.amount_fcfa-coalesce(paid.amount,0))::text as due_fcfa
 from bootik.bk_customer_returns t left join lateral(select sum(amount_fcfa) as amount from bootik.bk_return_refunds where return_id=t.id) paid on true
 where (t.organization_id,t.app_id,t.activity_id,t.location_id)=(p_org,p_app,p_activity,p_site) order by t.created_at desc,t.id limit 200
 ), movements as (
 select m.id,m.amount_fcfa::text as amount_fcfa,m.reason,m.created_at from bootik.bk_cash_movements m join bootik.bk_cash_sessions cs on cs.id=m.session_id join bootik.bk_registers r on r.id=cs.register_id
 where (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site) and m.kind='out' and m.reason like 'Remboursement BK-AV-%' and not exists(select 1 from bootik.bk_return_refunds where movement_id=m.id) and bootik.bk_resource_allowed(p_org,p_app,p_actor,p_site,'register',r.id)
 order by m.created_at desc,m.id limit 100
 )
 select jsonb_build_object('lines',coalesce((select jsonb_agg(to_jsonb(source) order by receipt_number,sale_id) from source),'[]'::jsonb),'items',coalesce((select jsonb_agg(to_jsonb(returns) order by created_at desc,id) from returns),'[]'::jsonb),'movements',coalesce((select jsonb_agg(to_jsonb(movements) order by created_at desc,id) from movements),'[]'::jsonb)) into answer;
 return answer;
end $$;
revoke all on function bootik.bk_return_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_return_state(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function bootik.bk_return_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_return_state(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;


-- Source: supabase/drafts/bootik_loyalty.sql

-- NAXA SERVICES v5 customer referral pattern. Points only; no financial value or automatic payment.
create table bootik.bk_loyalty_rules(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,actor uuid not null,
 enabled boolean not null,threshold_fcfa bigint not null check(threshold_fcfa between 1 and 1000000000),points_per_threshold integer not null check(points_per_threshold between 1 and 1000),
 referral_points integer not null check(referral_points between 0 and 100000),expiry_days integer not null check(expiry_days between 1 and 3650),
 terms_version text not null check(length(terms_version) between 1 and 80),terms_text text not null check(length(terms_text) between 30 and 2000),created_at timestamptz not null default clock_timestamp(),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id)
);
create table bootik.bk_loyalty_memberships(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,activity_id uuid not null,location_id uuid not null,customer_id uuid not null,actor uuid not null,
 rule_id uuid not null references bootik.bk_loyalty_rules(id),terms_version text not null,consent_reference text not null check(length(consent_reference) between 3 and 500),referrer_customer_id uuid,created_at timestamptz not null default clock_timestamp(),
 unique(organization_id,app_id,activity_id,location_id,customer_id,terms_version),check(customer_id<>referrer_customer_id),
 foreign key(customer_id,organization_id,activity_id,app_id) references bootik.bk_customers(id,organization_id,activity_id,app_id),
 foreign key(referrer_customer_id,organization_id,activity_id,app_id) references bootik.bk_customers(id,organization_id,activity_id,app_id),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id)
);
create table bootik.bk_loyalty_awards(
 id uuid primary key,checkout_id uuid not null references bootik.bk_cash_checkouts(id),rule_id uuid not null references bootik.bk_loyalty_rules(id),
 membership_id uuid not null references bootik.bk_loyalty_memberships(id),beneficiary_id uuid not null,actor uuid not null,kind text not null check(kind in ('purchase','referral')),
 original_points numeric not null check(original_points>0 and original_points=trunc(original_points)),expires_at timestamptz not null,created_at timestamptz not null default clock_timestamp(),
 unique(checkout_id,kind),unique(membership_id,kind,checkout_id)
);
create table bootik.bk_loyalty_redemptions(
 id uuid primary key,award_id uuid not null references bootik.bk_loyalty_awards(id),actor uuid not null,points bigint not null check(points>0),
 reference text not null check(length(reference) between 3 and 500),created_at timestamptz not null default clock_timestamp()
);
do $$ declare t text;begin foreach t in array array['bk_loyalty_rules','bk_loyalty_memberships','bk_loyalty_awards','bk_loyalty_redemptions'] loop
 execute format('alter table bootik.%I enable row level security',t);execute format('alter table bootik.%I force row level security',t);
 execute format('revoke all on bootik.%I from public,anon,authenticated',t);execute format('create policy bk_loyalty_runtime on bootik.%I to bootik_runtime using(true) with check(true)',t);
 execute format('grant select,insert on bootik.%I to bootik_runtime',t);
end loop;end $$;

create function bootik.bk_loyalty_amounts(p_org uuid,p_app uuid,p_site uuid,p_activity uuid)
returns table(award_id uuid,beneficiary_id uuid,checkout_id uuid,kind text,original_points numeric,adjusted_points numeric,redeemed_points numeric,available_points numeric,overused_points numeric,expires_at timestamptz)
language sql stable security invoker set search_path=pg_catalog,bootik as $$
 with calc as (
 select a.id,a.beneficiary_id,a.checkout_id,a.kind,a.original_points,a.expires_at,
 least(a.original_points,case when a.kind='purchase' then floor(greatest(0,c.total_fcfa-coalesce(ret.amount,0))/r.threshold_fcfa)*r.points_per_threshold
 when c.total_fcfa-coalesce(ret.amount,0)>=r.threshold_fcfa then r.referral_points else 0 end) as adjusted,
 coalesce(red.points,0) as redeemed
 from bootik.bk_loyalty_awards a join bootik.bk_loyalty_rules r on r.id=a.rule_id join bootik.bk_cash_checkouts c on c.id=a.checkout_id
 left join lateral(select sum(amount_fcfa) as amount from bootik.bk_customer_returns where checkout_id=c.id) ret on true
 left join lateral(select sum(points) as points from bootik.bk_loyalty_redemptions where award_id=a.id) red on true
 where (r.organization_id,r.app_id,r.location_id,r.activity_id)=(p_org,p_app,p_site,p_activity)
 )
 select id,beneficiary_id,checkout_id,kind,original_points,adjusted,redeemed,case when expires_at>now() then greatest(0,adjusted-redeemed) else 0 end,greatest(0,redeemed-adjusted),expires_at from calc;
$$;
create function bootik.bk_loyalty_action(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare k text;rule bootik.bk_loyalty_rules%rowtype;prior_rule bootik.bk_loyalty_rules%rowtype;m bootik.bk_loyalty_memberships%rowtype;ref_m bootik.bk_loyalty_memberships%rowtype;prior_m bootik.bk_loyalty_memberships%rowtype;
 c bootik.bk_cash_checkouts%rowtype;aw bootik.bk_loyalty_awards%rowtype;red bootik.bk_loyalty_redemptions%rowtype;
 cid uuid;refid uuid;chk uuid;aid uuid;why text;tv text;tt text;threshold bigint;pts integer;rp integer;expiry integer;enabled boolean;net numeric;original numeric;available numeric;aggregate_available numeric;amount bigint;kind_award text;beneficiary uuid;expires timestamptz;phone1 text;phone2 text;
begin
 perform bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and role='promoteur') then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 k:=p_data->>'kind';if p_id is null or k is null or k not in ('rule','enroll','award','redeem') then raise exception 'BOOTIK_LOYALTY_INVALID';end if;
 -- Serialize site program operations; returns remain linked dynamically to the original checkout.
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':loyalty:'||p_site::text||p_activity::text,0));
 select * into rule from bootik.bk_loyalty_rules where (organization_id,app_id,location_id,activity_id)=(p_org,p_app,p_site,p_activity) order by created_at desc,id desc limit 1;
 if k='rule' then
  threshold:=(p_data->>'threshold_fcfa')::bigint;pts:=(p_data->>'points_per_threshold')::integer;rp:=(p_data->>'referral_points')::integer;expiry:=(p_data->>'expiry_days')::integer;enabled:=(p_data->>'enabled')::boolean;tv:=btrim(p_data->>'terms_version');tt:=btrim(p_data->>'terms_text');
  if tv is null or tt is null or length(tv) not between 1 and 80 or length(tt) not between 30 and 2000 then raise exception 'BOOTIK_LOYALTY_TERMS';end if;
  select * into prior_rule from bootik.bk_loyalty_rules where id=p_id and (organization_id,app_id)=(p_org,p_app);
  if found then if (prior_rule.actor,prior_rule.activity_id,prior_rule.location_id,prior_rule.enabled,prior_rule.threshold_fcfa,prior_rule.points_per_threshold,prior_rule.referral_points,prior_rule.expiry_days,prior_rule.terms_version,prior_rule.terms_text) is distinct from (p_actor,p_activity,p_site,enabled,threshold,pts,rp,expiry,tv,tt) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return prior_rule.id;end if;
  if exists(select 1 from bootik.bk_loyalty_rules where (organization_id,app_id,location_id,activity_id,terms_version)=(p_org,p_app,p_site,p_activity,tv) and terms_text<>tt) then raise exception 'BOOTIK_LOYALTY_TERMS_CONFLICT';end if;
  insert into bootik.bk_loyalty_rules(id,organization_id,app_id,activity_id,location_id,actor,enabled,threshold_fcfa,points_per_threshold,referral_points,expiry_days,terms_version,terms_text)
  values(p_id,p_org,p_app,p_activity,p_site,p_actor,enabled,threshold,pts,rp,expiry,tv,tt);return p_id;
 elsif k='enroll' then
  cid:=(p_data->>'customer_id')::uuid;why:=btrim(coalesce(p_data->>'consent_reference',''));refid:=nullif(p_data->>'referral_code','')::uuid;
  if cid is null or length(why) not between 3 and 500 then raise exception 'BOOTIK_LOYALTY_INVALID';end if;
  select * into prior_m from bootik.bk_loyalty_memberships where id=p_id and (organization_id,app_id)=(p_org,p_app);
  if found then
   if refid is not null then select customer_id into beneficiary from bootik.bk_loyalty_memberships where id=refid and (organization_id,app_id,location_id,activity_id)=(p_org,p_app,p_site,p_activity);if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;end if;
   if (prior_m.actor,prior_m.activity_id,prior_m.location_id,prior_m.customer_id,prior_m.consent_reference,prior_m.referrer_customer_id,prior_m.terms_version) is distinct from (p_actor,p_activity,p_site,cid,why,beneficiary,p_data->>'terms_version') then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return prior_m.id;
  end if;
  if rule.id is null or not rule.enabled or rule.terms_version is distinct from p_data->>'terms_version' then raise exception 'BOOTIK_LOYALTY_TERMS';end if;
  select regexp_replace(coalesce(phone,''),'[^0-9]','','g') into phone1 from bootik.bk_customers where id=cid and (organization_id,app_id,activity_id)=(p_org,p_app,p_activity) and status='active';
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  if refid is not null then
   select * into ref_m from bootik.bk_loyalty_memberships where id=refid and (organization_id,app_id,location_id,activity_id,terms_version)=(p_org,p_app,p_site,p_activity,rule.terms_version);
   if not found or ref_m.customer_id=cid or rule.referral_points=0 then raise exception 'BOOTIK_LOYALTY_REFERRAL_INVALID';end if;
   select regexp_replace(coalesce(phone,''),'[^0-9]','','g') into phone2 from bootik.bk_customers where id=ref_m.customer_id and (organization_id,app_id,activity_id)=(p_org,p_app,p_activity) and status='active';
   if not found or length(phone1)<9 or length(phone2)<9 or right(phone1,9)=right(phone2,9) or exists(select 1 from bootik.bk_loyalty_memberships where (organization_id,app_id,location_id,activity_id,customer_id)=(p_org,p_app,p_site,p_activity,cid)) or exists(select 1 from bootik.bk_cash_checkouts prior_checkout join bootik.bk_cash_sessions cs on cs.id=prior_checkout.session_id join bootik.bk_registers r on r.id=cs.register_id where prior_checkout.customer_id=cid and (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site)) then raise exception 'BOOTIK_LOYALTY_REFERRAL_INVALID';end if;
   beneficiary:=ref_m.customer_id;
  end if;
  insert into bootik.bk_loyalty_memberships(id,organization_id,app_id,activity_id,location_id,customer_id,actor,rule_id,terms_version,consent_reference,referrer_customer_id)
  values(p_id,p_org,p_app,p_activity,p_site,cid,p_actor,rule.id,rule.terms_version,why,beneficiary);return p_id;
 elsif k='award' then
  chk:=(p_data->>'checkout_id')::uuid;kind_award:=p_data->>'award_kind';
  if kind_award is null or kind_award not in ('purchase','referral') or chk is null then raise exception 'BOOTIK_LOYALTY_INVALID';end if;
  select c0.* into c from bootik.bk_cash_checkouts c0 join bootik.bk_cash_sessions cs on cs.id=c0.session_id join bootik.bk_registers r on r.id=cs.register_id where c0.id=chk and (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site) and c0.noncash_fcfa=0 and c0.credit_fcfa=0 and c0.cash_fcfa=c0.total_fcfa and c0.customer_id is not null;
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select a.* into aw from bootik.bk_loyalty_awards a join bootik.bk_loyalty_rules rr on rr.id=a.rule_id where a.id=p_id and (rr.organization_id,rr.app_id,rr.location_id,rr.activity_id)=(p_org,p_app,p_site,p_activity);
  if found then if (aw.actor,aw.checkout_id,aw.kind) is distinct from (p_actor,chk,kind_award) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return aw.id;end if;
  if rule.id is null or not rule.enabled then raise exception 'BOOTIK_LOYALTY_DISABLED';end if;
  select * into rule from bootik.bk_loyalty_rules where (organization_id,app_id,location_id,activity_id)=(p_org,p_app,p_site,p_activity) and created_at<=c.created_at order by created_at desc,id desc limit 1;
  if not found or not rule.enabled then raise exception 'BOOTIK_LOYALTY_DISABLED';end if;
  select * into m from bootik.bk_loyalty_memberships where (organization_id,app_id,location_id,activity_id,customer_id,terms_version)=(p_org,p_app,p_site,p_activity,c.customer_id,rule.terms_version) and created_at<=c.created_at;
  if not found then raise exception 'BOOTIK_LOYALTY_NOT_ENROLLED';end if;
  select c.total_fcfa-coalesce(sum(amount_fcfa),0) into net from bootik.bk_customer_returns where checkout_id=chk;
  if net<rule.threshold_fcfa then raise exception 'BOOTIK_LOYALTY_INELIGIBLE';end if;
  expires:=c.created_at+make_interval(days=>rule.expiry_days);
  if expires<=now() then raise exception 'BOOTIK_LOYALTY_EXPIRED';end if;
  if kind_award='purchase' then beneficiary:=c.customer_id;original:=floor(c.total_fcfa::numeric/rule.threshold_fcfa)*rule.points_per_threshold;
  else
   beneficiary:=m.referrer_customer_id;original:=rule.referral_points;
   if beneficiary is null or original<=0 or exists(select 1 from bootik.bk_cash_checkouts c0 join bootik.bk_cash_sessions cs on cs.id=c0.session_id join bootik.bk_registers r on r.id=cs.register_id where c0.customer_id=c.customer_id and (r.organization_id,r.app_id,r.activity_id,r.location_id)=(p_org,p_app,p_activity,p_site) and (c0.created_at,c0.id)<(c.created_at,c.id)) then raise exception 'BOOTIK_LOYALTY_REFERRAL_INVALID';end if;
  end if;
  insert into bootik.bk_loyalty_awards(id,checkout_id,rule_id,membership_id,beneficiary_id,actor,kind,original_points,expires_at)
  values(p_id,chk,rule.id,m.id,beneficiary,p_actor,kind_award,original,expires);return p_id;
 else
  aid:=(p_data->>'award_id')::uuid;amount:=(p_data->>'points')::bigint;why:=btrim(coalesce(p_data->>'reference',''));
  if aid is null or amount is null or amount<=0 or length(why) not between 3 and 500 then raise exception 'BOOTIK_LOYALTY_INVALID';end if;
  select a.* into aw from bootik.bk_loyalty_awards a join bootik.bk_loyalty_rules rr on rr.id=a.rule_id where a.id=aid and (rr.organization_id,rr.app_id,rr.location_id,rr.activity_id)=(p_org,p_app,p_site,p_activity);
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select * into red from bootik.bk_loyalty_redemptions where id=p_id and award_id=aid;
  if found then if (red.actor,red.points,red.reference) is distinct from (p_actor,amount,why) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return red.id;end if;
  select available_points into available from bootik.bk_loyalty_amounts(p_org,p_app,p_site,p_activity) where award_id=aid;
  select coalesce(sum(available_points-overused_points),0) into aggregate_available from bootik.bk_loyalty_amounts(p_org,p_app,p_site,p_activity) where beneficiary_id=aw.beneficiary_id;
  if amount>available or amount>aggregate_available then raise exception 'BOOTIK_LOYALTY_BALANCE';end if;
  insert into bootik.bk_loyalty_redemptions(id,award_id,actor,points,reference) values(p_id,aid,p_actor,amount,why);return p_id;
 end if;
end $$;
create function bootik.bk_loyalty_state(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare answer jsonb;
begin
 perform bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 with current_rule as (select * from bootik.bk_loyalty_rules where (organization_id,app_id,location_id,activity_id)=(p_org,p_app,p_site,p_activity) order by created_at desc,id desc limit 1),
 amounts as (select * from bootik.bk_loyalty_amounts(p_org,p_app,p_site,p_activity)),
 customers as (
 select c.id,c.display_name,m.id as referral_code,m.terms_version,m.referrer_customer_id,coalesce(t.balance,0)::text as points_balance
 from bootik.bk_customers c left join lateral(select id,terms_version,referrer_customer_id from bootik.bk_loyalty_memberships where (organization_id,app_id,location_id,activity_id,customer_id)=(p_org,p_app,p_site,p_activity,c.id) order by created_at desc,id desc limit 1) m on true
 left join lateral(select sum(available_points-overused_points) as balance from amounts where beneficiary_id=c.id) t on true
 where (c.organization_id,c.app_id,c.activity_id)=(p_org,p_app,p_activity) and c.status='active' order by c.display_name,c.id limit 500
 ), awards as (
 select a.award_id,a.beneficiary_id,c.display_name,a.checkout_id,a.kind,a.original_points::text,a.adjusted_points::text,a.redeemed_points::text,a.available_points::text,a.overused_points::text,a.expires_at
 from amounts a join bootik.bk_customers c on c.id=a.beneficiary_id order by a.expires_at desc,a.award_id limit 200
 ), purchases as (
 select c.id,c.receipt_snapshot->>'number' as number,cu.display_name,c.total_fcfa::text as total_fcfa,c.created_at,
 exists(select 1 from bootik.bk_loyalty_awards where checkout_id=c.id and kind='purchase') as purchase_awarded,
 exists(select 1 from bootik.bk_loyalty_awards where checkout_id=c.id and kind='referral') as referral_awarded
 from bootik.bk_cash_checkouts c join bootik.bk_cash_sessions cs on cs.id=c.session_id join bootik.bk_registers r on r.id=cs.register_id join bootik.bk_customers cu on cu.id=c.customer_id
 where (r.organization_id,r.app_id,r.location_id,r.activity_id)=(p_org,p_app,p_site,p_activity) and c.noncash_fcfa=0 and c.credit_fcfa=0 and c.cash_fcfa=c.total_fcfa and c.total_fcfa>0
 order by c.created_at desc,c.id limit 100
 )
 select jsonb_build_object('rule',(select to_jsonb(current_rule)-'actor'-'organization_id'-'app_id' from current_rule),
 'customers',coalesce((select jsonb_agg(to_jsonb(customers) order by display_name,id) from customers),'[]'::jsonb),
 'awards',coalesce((select jsonb_agg(to_jsonb(awards) order by expires_at desc,award_id) from awards),'[]'::jsonb),
 'purchases',coalesce((select jsonb_agg(to_jsonb(purchases) order by created_at desc,id) from purchases),'[]'::jsonb)) into answer;
 return answer;
end $$;
revoke all on function bootik.bk_loyalty_amounts(uuid,uuid,uuid,uuid),bootik.bk_loyalty_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_loyalty_state(uuid,uuid,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function bootik.bk_loyalty_amounts(uuid,uuid,uuid,uuid),bootik.bk_loyalty_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_loyalty_state(uuid,uuid,uuid,uuid,uuid) to bootik_runtime;


-- Source: supabase/drafts/bootik_staff.sql

-- NAXA SERVICES v24/v25: opt-in, versioned commission terms and human reconciliation.
create table bootik.bk_staff_events(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,location_id uuid not null,activity_id uuid not null,actor uuid not null,member_id uuid not null,
 kind text not null check(kind in ('shift','rule','commission','bonus','advance')),
 payload jsonb not null,rule_id uuid references bootik.bk_staff_events(id),checkout_id uuid references bootik.bk_cash_checkouts(id),
 created_at timestamptz not null default clock_timestamp(),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id),
 foreign key(organization_id,app_id,member_id) references bootik.bk_members(organization_id,app_id,user_id),
 check((kind='commission')=(rule_id is not null and checkout_id is not null))
);
create unique index bk_staff_commission_once on bootik.bk_staff_events(checkout_id) where kind='commission';
create index bk_staff_scope on bootik.bk_staff_events(organization_id,app_id,location_id,activity_id,member_id,created_at desc);
alter table bootik.bk_staff_events enable row level security;
alter table bootik.bk_staff_events force row level security;
revoke all on bootik.bk_staff_events from public,anon,authenticated;
create policy bk_staff_runtime on bootik.bk_staff_events to bootik_runtime using(true) with check(true);
grant select,insert on bootik.bk_staff_events to bootik_runtime;
create function bootik.bk_staff_scope(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns void language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
begin
 perform bootik.bk_finance_scope(p_org,p_app,p_actor,p_site,p_activity,true);
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and role='promoteur' and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
end $$;
create function bootik.bk_staff_action(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare k text;mid uuid;old bootik.bk_staff_events%rowtype;rule bootik.bk_staff_events%rowtype;sale bootik.bk_cash_checkouts%rowtype;chk uuid;day0 date;t1 time;t2 time;rate integer;amount bigint;why text;
begin
 perform bootik.bk_staff_scope(p_org,p_app,p_actor,p_site,p_activity);
 k:=p_data->>'kind';mid:=(p_data->>'member_id')::uuid;why:=btrim(coalesce(p_data->>'reason',''));
 if p_id is null or mid is null or k is null or k not in ('shift','rule','commission','bonus','advance') or length(why) not between 3 and 500 then raise exception 'BOOTIK_STAFF_INVALID';end if;
 perform bootik.bk_attendance_scope(p_org,p_app,mid,p_site,p_activity);
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':loyalty:'||p_site::text||p_activity::text,0));
 select * into old from bootik.bk_staff_events where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.actor,old.location_id,old.activity_id,old.member_id,old.kind,old.payload) is distinct from (p_actor,p_site,p_activity,mid,k,p_data) then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 if k='shift' then
  day0:=(p_data->>'day')::date;t1:=(p_data->>'start')::time;t2:=(p_data->>'end')::time;
  if day0 is null or t1 is null or t2 is null or t1>=t2 then raise exception 'BOOTIK_SHIFT_INVALID';end if;
 elsif k='rule' then
  rate:=(p_data->>'rate_bps')::integer;
  if rate is null or rate not between 0 and 10000 or jsonb_typeof(p_data->'enabled') is distinct from 'boolean' then raise exception 'BOOTIK_COMMISSION_RULE_INVALID';end if;
 elsif k='commission' then
  chk:=(p_data->>'checkout_id')::uuid;
  select c.* into sale from bootik.bk_cash_checkouts c join bootik.bk_cash_sessions cs on cs.id=c.session_id join bootik.bk_registers r on r.id=cs.register_id
  where c.id=chk and c.actor=mid and c.cash_fcfa=c.total_fcfa and c.total_fcfa>0 and c.credit_fcfa=0 and c.noncash_fcfa=0 and (r.organization_id,r.app_id,r.location_id,r.activity_id)=(p_org,p_app,p_site,p_activity);
  if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
  select * into rule from bootik.bk_staff_events where (organization_id,app_id,location_id,activity_id,member_id,kind)=(p_org,p_app,p_site,p_activity,mid,'rule') and created_at<=sale.created_at order by created_at desc,id desc limit 1;
  if not found or not (rule.payload->>'enabled')::boolean then raise exception 'BOOTIK_COMMISSION_DISABLED';end if;
 else
  amount:=(p_data->>'amount_fcfa')::bigint;
  if amount is null or amount not between 1 and 1000000000 then raise exception 'BOOTIK_STAFF_AMOUNT';end if;
 end if;
 insert into bootik.bk_staff_events(id,organization_id,app_id,location_id,activity_id,actor,member_id,kind,payload,rule_id,checkout_id)
 values(p_id,p_org,p_app,p_site,p_activity,p_actor,mid,k,p_data,case when k='commission' then rule.id end,chk);return p_id;
end $$;
create function bootik.bk_staff_state(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
declare answer jsonb;
begin
 perform bootik.bk_staff_scope(p_org,p_app,p_actor,p_site,p_activity);
 with members as (
 select m.user_id as id,coalesce(p.display_name,m.user_id::text) as name,m.role from bootik.bk_members m join bootik.bk_member_sites ms using(organization_id,app_id,user_id) left join bootik.bk_member_profiles p using(organization_id,app_id,user_id)
 where (m.organization_id,m.app_id,ms.location_id)=(p_org,p_app,p_site) and m.active and bootik.bk_can_access_activity(p_org,p_app,m.user_id,p_site,p_activity) and bootik.bk_resource_activity_access(p_org,p_app,m.user_id,p_site,p_activity)
 ), events as (
 select e.id,e.member_id,e.kind,e.payload,e.checkout_id,e.created_at,
 case when e.kind='commission' then round(greatest(0,c.total_fcfa-coalesce(ret.amount,0))*(rule.payload->>'rate_bps')::numeric/10000)::text end as adjusted_fcfa
 from bootik.bk_staff_events e left join bootik.bk_staff_events rule on rule.id=e.rule_id left join bootik.bk_cash_checkouts c on c.id=e.checkout_id
 left join lateral(select sum(amount_fcfa) as amount from bootik.bk_customer_returns where checkout_id=c.id) ret on true
 where (e.organization_id,e.app_id,e.location_id,e.activity_id)=(p_org,p_app,p_site,p_activity) order by e.created_at desc,e.id desc limit 300
 ), purchases as (
 select c.id,c.actor as member_id,c.total_fcfa::text,c.receipt_snapshot->>'number' as number,c.created_at from bootik.bk_cash_checkouts c join bootik.bk_cash_sessions cs on cs.id=c.session_id join bootik.bk_registers r on r.id=cs.register_id
 where (r.organization_id,r.app_id,r.location_id,r.activity_id)=(p_org,p_app,p_site,p_activity) and c.total_fcfa>0 and c.cash_fcfa=c.total_fcfa and c.credit_fcfa=0 and c.noncash_fcfa=0 and not exists(select 1 from bootik.bk_staff_events where checkout_id=c.id) order by c.created_at desc,c.id limit 100
 )
 select jsonb_build_object('members',coalesce((select jsonb_agg(to_jsonb(members) order by name) from members),'[]'::jsonb),'events',coalesce((select jsonb_agg(to_jsonb(events) order by created_at desc,id) from events),'[]'::jsonb),'purchases',coalesce((select jsonb_agg(to_jsonb(purchases) order by created_at desc,id) from purchases),'[]'::jsonb)) into answer;
 return answer;
end $$;
revoke all on function bootik.bk_staff_scope(uuid,uuid,uuid,uuid,uuid),bootik.bk_staff_state(uuid,uuid,uuid,uuid,uuid),bootik.bk_staff_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb) from public,anon,authenticated;
grant execute on function bootik.bk_staff_scope(uuid,uuid,uuid,uuid,uuid),bootik.bk_staff_state(uuid,uuid,uuid,uuid,uuid),bootik.bk_staff_action(uuid,uuid,uuid,uuid,uuid,uuid,jsonb) to bootik_runtime;


-- Source: supabase/drafts/bootik_engagement.sql

-- NAXA SERVICES wheel draft and support bridge patterns: no legal approval or central delivery fabricated.
create table bootik.bk_wheel_drafts(
 id uuid primary key,organization_id uuid not null,app_id uuid not null,location_id uuid not null,activity_id uuid not null,actor uuid not null,
 name text not null check(length(name) between 2 and 100),terms text not null check(length(terms) between 30 and 2000),prizes jsonb not null,created_at timestamptz not null default clock_timestamp(),
 foreign key(activity_id,location_id,organization_id,app_id) references bootik.bk_activity_locations(activity_id,location_id,organization_id,app_id),
 foreign key(organization_id,app_id,actor) references bootik.bk_members(organization_id,app_id,user_id)
);
create table bootik.bk_support_messages(
 id uuid primary key,request_id uuid not null references bootik.bk_support_requests(id),actor uuid not null,message text not null check(length(message) between 3 and 2000),
 created_at timestamptz not null default clock_timestamp()
);
do $$ declare t text;begin foreach t in array array['bk_wheel_drafts','bk_support_messages'] loop
 execute format('alter table bootik.%I enable row level security',t);execute format('alter table bootik.%I force row level security',t);
 execute format('revoke all on bootik.%I from public,anon,authenticated',t);execute format('create policy bk_engagement_runtime on bootik.%I to bootik_runtime using(true) with check(true)',t);execute format('grant select,insert on bootik.%I to bootik_runtime',t);
end loop;end $$;
create function bootik.bk_wheel_draft(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid,p_id uuid,p_data jsonb)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_wheel_drafts%rowtype;pr jsonb;nm text;terms0 text;label0 text;weight0 integer;
begin
 perform bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 if not exists(select 1 from bootik.bk_members where organization_id=p_org and app_id=p_app and user_id=p_actor and role='promoteur' and active) then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 nm:=btrim(p_data->>'name');terms0:=btrim(p_data->>'terms');
 if p_id is null or nm is null or length(nm) not between 2 and 100 or terms0 is null or length(terms0) not between 30 and 2000 or jsonb_typeof(p_data->'prizes') is distinct from 'array' then raise exception 'BOOTIK_WHEEL_INVALID';end if;
 if jsonb_array_length(p_data->'prizes') not between 2 and 12 then raise exception 'BOOTIK_WHEEL_INVALID';end if;
 for pr in select value from jsonb_array_elements(p_data->'prizes') loop
  label0:=btrim(pr->>'label');weight0:=(pr->>'weight')::integer;
  if label0 is null or length(label0) not between 2 and 100 or weight0 is null or weight0 not between 1 and 10000 then raise exception 'BOOTIK_WHEEL_INVALID';end if;
 end loop;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':wheel:'||p_id::text,0));
 select * into old from bootik.bk_wheel_drafts where id=p_id and organization_id=p_org and app_id=p_app;
 if found then
  if (old.actor,old.location_id,old.activity_id,old.name,old.terms,old.prizes) is distinct from (p_actor,p_site,p_activity,nm,terms0,p_data->'prizes') then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;
 end if;
 insert into bootik.bk_wheel_drafts(id,organization_id,app_id,location_id,activity_id,actor,name,terms,prizes) values(p_id,p_org,p_app,p_site,p_activity,p_actor,nm,terms0,p_data->'prizes');return p_id;
end $$;
create function bootik.bk_wheel_state(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_activity uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
begin
 perform bootik.bk_assert_business_scope(p_org,p_app,p_actor,p_site,p_activity,'partners');
 return jsonb_build_object('activation_allowed',false,'drafts',coalesce((select jsonb_agg(to_jsonb(d) order by created_at desc,id) from (select id,name,terms,prizes,created_at from bootik.bk_wheel_drafts where (organization_id,app_id,location_id,activity_id)=(p_org,p_app,p_site,p_activity) order by created_at desc,id limit 100)d),'[]'::jsonb));
end $$;
create function bootik.bk_support_message(p_org uuid,p_app uuid,p_actor uuid,p_site uuid,p_id uuid,p_request uuid,p_message text)
returns uuid language plpgsql security invoker set search_path=pg_catalog,bootik as $$
declare old bootik.bk_support_messages%rowtype;st text;msg text;
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site);
 msg:=btrim(p_message);
 if p_id is null or msg is null or length(msg) not between 3 and 2000 then raise exception 'BOOTIK_SUPPORT_MESSAGE_INVALID';end if;
 select state into st from bootik.bk_support_requests where id=p_request and (organization_id,app_id,actor,location_id)=(p_org,p_app,p_actor,p_site) and kind='ticket';
 if not found then raise exception 'BOOTIK_SCOPE_DENIED' using errcode='42501';end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':support-message:'||p_id::text,0));
 select * into old from bootik.bk_support_messages where id=p_id and request_id=p_request and actor=p_actor;
 if found then if old.message is distinct from msg then raise exception 'BOOTIK_IDEMPOTENCY_CONFLICT';end if;return old.id;end if;
 if st<>'requested' then raise exception 'BOOTIK_SUPPORT_NOT_OPEN';end if;
 insert into bootik.bk_support_messages(id,request_id,actor,message) values(p_id,p_request,p_actor,msg);return p_id;
end $$;
create function bootik.bk_support_state(p_org uuid,p_app uuid,p_actor uuid,p_site uuid)
returns jsonb language plpgsql stable security invoker set search_path=pg_catalog,bootik as $$
begin
 perform bootik.bk_assert_scope(p_org,p_app,p_actor,p_site);
 return jsonb_build_object('central_connected',false,'tickets',coalesce((select jsonb_agg(to_jsonb(q) order by created_at desc,id) from (
 select t.id,t.state,t.created_at,coalesce((select jsonb_agg(to_jsonb(m) order by created_at,id) from (select id,message,created_at from bootik.bk_support_messages where request_id=t.id and actor=p_actor order by created_at desc,id limit 100)m),'[]'::jsonb) as messages
 from bootik.bk_support_requests t where (t.organization_id,t.app_id,t.actor,t.location_id)=(p_org,p_app,p_actor,p_site) and kind='ticket' order by created_at desc,id limit 50)q),'[]'::jsonb));
end $$;
revoke all on function bootik.bk_wheel_draft(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_wheel_state(uuid,uuid,uuid,uuid,uuid),bootik.bk_support_message(uuid,uuid,uuid,uuid,uuid,uuid,text),bootik.bk_support_state(uuid,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function bootik.bk_wheel_draft(uuid,uuid,uuid,uuid,uuid,uuid,jsonb),bootik.bk_wheel_state(uuid,uuid,uuid,uuid,uuid),bootik.bk_support_message(uuid,uuid,uuid,uuid,uuid,uuid,text),bootik.bk_support_state(uuid,uuid,uuid,uuid) to bootik_runtime;

-- Run inside the candidate transaction. Role login provisioning is a separate approved step.
revoke all on schema bootik from public, anon, authenticated, service_role;
revoke all on all tables in schema bootik from public, anon, authenticated, service_role;
revoke all on all sequences in schema bootik from public, anon, authenticated, service_role;
revoke all on all functions in schema bootik from public, anon, authenticated, service_role;
do $check$
declare r record; client_role text;
begin
 if (select count(*) from pg_roles where rolname in ('bootik_runtime','bootik_security_runtime','bootik_provision_runtime','bootik_payment_runtime','bootik_refund_runtime') and not rolcanlogin and not rolsuper and not rolcreatedb and not rolcreaterole and not rolbypassrls and not rolreplication and not rolinherit)<>5 then raise exception 'BOOTIK_RUNTIME_ROLES_NOT_CLOSED'; end if;
 if (select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='bootik' and c.relkind='r')<20 then raise exception 'BOOTIK_SCHEMA_INCOMPLETE'; end if;
 foreach client_role in array array['anon','authenticated','service_role'] loop
  if has_schema_privilege(client_role,'bootik','USAGE') then raise exception 'BOOTIK_SCHEMA_PUBLIC'; end if;
  for r in select c.oid,c.relrowsecurity,c.relforcerowsecurity from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='bootik' and c.relkind='r' loop
   if not r.relrowsecurity or not r.relforcerowsecurity or has_table_privilege(client_role,r.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER') or has_any_column_privilege(client_role,r.oid,'SELECT,INSERT,UPDATE,REFERENCES') then raise exception 'BOOTIK_TABLE_EXPOSED'; end if;
  end loop;
  if exists(select 1 from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='bootik' and has_function_privilege(client_role,p.oid,'EXECUTE')) then raise exception 'BOOTIK_FUNCTION_EXPOSED'; end if;
 end loop;
 if not has_function_privilege('bootik_provision_runtime','bootik.bk_family_provision(uuid,uuid,jsonb,text,text)','EXECUTE') or has_function_privilege('bootik_runtime','bootik.bk_family_provision(uuid,uuid,jsonb,text,text)','EXECUTE') or has_function_privilege('bootik_security_runtime','bootik.bk_family_provision(uuid,uuid,jsonb,text,text)','EXECUTE') then raise exception 'BOOTIK_PROVISION_ROLE_SCOPE';end if;
 if has_table_privilege('bootik_provision_runtime','bootik.bk_credentials','SELECT') or has_column_privilege('bootik_provision_runtime','bootik.bk_credentials','verifier_hex','SELECT') then raise exception 'BOOTIK_CREDENTIAL_READ';end if;
 if exists(select 1 from bootik.bk_members) or exists(select 1 from bootik.bk_credentials) or exists(select 1 from bootik.bk_family_provision_events) then raise exception 'BOOTIK_UNEXPECTED_CUSTOMERS';end if;
end $check$;
select 'BOOTIK_PRODUCTION_CANDIDATE_ISOLATION_PASS' as proof;
