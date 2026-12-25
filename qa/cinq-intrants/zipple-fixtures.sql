-- Fixture roles and two sites. Unused collections intentionally have only
-- the columns required for the unmodified backup catalog's scope queries.
create table zp_members(id uuid,org_id uuid,role_code text);
insert into zp_members values(gen_random_uuid(),gen_random_uuid(),'promoteur');
create function zp_erp_actor(text,uuid) returns zp_members language sql as $$select m from zp_members m where $1='owner-local'$$;
create table zp_site_modes(org_id uuid,site_id uuid);
create table zp_ingredients(id uuid primary key,org_id uuid,site_id uuid,label text);
create table zp_ingredient_lots(id uuid primary key default gen_random_uuid(),org_id uuid,site_id uuid,ingredient_id uuid,member_id uuid,
 request_id uuid,lot_label text,supplier text,received_milli bigint,remaining_milli bigint,received_cost bigint,remaining_cost bigint,
 expires_on date,usable_until timestamptz,received_at timestamptz default now(),unique(member_id,request_id));
create table zp_inventory_counts(id uuid primary key default gen_random_uuid(),org_id uuid,site_id uuid,lot_id uuid,member_id uuid,
 request_id uuid,before_milli bigint,counted_milli bigint,loss_cost bigint,reason text,unique(member_id,request_id));
create table zp_menu_items(id uuid primary key,org_id uuid,site_id uuid,active boolean,available_qty int,sale_limit int);
create table zp_recipe_components(org_id uuid,site_id uuid,item_id uuid,ingredient_id uuid,qty_milli bigint);
create table zp_recipe_versions(id uuid,org_id uuid,site_id uuid,item_id uuid,version int);
create table zp_weighted_preparation_rules(org_id uuid,site_id uuid,item_id uuid);
create table zp_production_batches(id uuid primary key default gen_random_uuid(),org_id uuid,site_id uuid,item_id uuid,member_id uuid,
 request_id uuid,servings int,recipe_version_id uuid,remaining_servings int,cost_xaf bigint,remaining_cost_xaf bigint,expires_at timestamptz,unique(member_id,request_id));
create table zp_production_consumption(batch_id uuid,lot_id uuid,org_id uuid,site_id uuid,qty_milli bigint,cost_xaf bigint);
create table zp_expired_preparation_losses(id uuid primary key default gen_random_uuid(),org_id uuid,site_id uuid,batch_id uuid,
 member_id uuid,request_id uuid,servings int,loss_cost bigint,reason text,unique(member_id,request_id));
create table zp_orders(id uuid,org_id uuid,site_id uuid,status text);
create table zp_order_lines(org_id uuid,site_id uuid,item_id uuid,order_id uuid);
create table zp_cash_receipts(org_id uuid,site_id uuid,order_id uuid);
create table zp_prepared_transfers(id uuid,org_id uuid,source_site uuid,destination_site uuid);
create table zp_ledger_allocations(entry_id uuid);
create table zp_ledger_corrections(original_id uuid);
create table zp_business_backup_manifests(id uuid primary key default gen_random_uuid(),org_id uuid,site_id uuid,member_id uuid,digest text,unique(org_id,site_id,digest));
create table zp_business_backup_restorations(manifest_id uuid,org_id uuid,site_id uuid,member_id uuid,restored int);
do $fixture$
declare collection record;
begin
 for collection in select * from zipple_backup_private.catalog() loop
  if to_regclass('public.'||collection.t) is null then
   execute format('create table public.%I(id uuid primary key,org_id uuid,site_id uuid)',collection.t);
  end if;
 end loop;
end $fixture$;
