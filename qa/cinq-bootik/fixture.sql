-- Local schema for the two production return functions. No historical tables,
-- grants, migrations or hosted session are imported. Rights are synthetic.
create schema bootik;
set search_path=bootik,pg_catalog;
create table bk_members(organization_id uuid,app_id uuid,user_id uuid,role text);
create table bk_registers(id uuid primary key,organization_id uuid,app_id uuid,activity_id uuid,location_id uuid);
create table bk_cash_sessions(id uuid primary key,register_id uuid);
create table bk_cash_checkouts(id uuid primary key,session_id uuid,noncash_fcfa bigint,credit_fcfa bigint,cash_fcfa bigint,total_fcfa bigint,
 sale_groups jsonb,receipt_snapshot jsonb,created_at timestamptz default clock_timestamp());
create table bk_item_sale_groups(id uuid primary key,item_id uuid,allocations jsonb);
create table bk_catalog_items(id uuid primary key,organization_id uuid,app_id uuid,activity_id uuid,base_unit_code text,status text,display_name text);
create table bk_sales(id uuid primary key,organization_id uuid,app_id uuid,activity_id uuid,location_id uuid,
 balance_id uuid,quantity numeric,unit_price_fcfa bigint,unit_cost_snapshot_fcfa numeric);
create table bk_inventory_balances(id uuid primary key,organization_id uuid,app_id uuid,activity_id uuid,location_id uuid,item_id uuid,
 storage_location_id uuid,lot_id uuid,quantity_on_hand numeric,quantity_damaged numeric,unit_cost_fcfa numeric,updated_at timestamptz);
create table bk_product_lots(id uuid,quality_state text,expires_at date);
create table bk_inventory_movements(app_id uuid,organization_id uuid,activity_id uuid,location_id uuid,item_id uuid,lot_id uuid,
 movement_code text,quantity_delta numeric,unit_code text,source_reference text,idempotency_key text unique,actor_user_id uuid,reason text);
create table bk_cash_movements(id uuid primary key,session_id uuid,kind text,amount_fcfa bigint,reason text,created_at timestamptz default clock_timestamp());
create table bk_customer_returns(id uuid primary key,organization_id uuid,app_id uuid,activity_id uuid,location_id uuid,actor uuid,
 checkout_id uuid,sale_id uuid,balance_id uuid,quantity numeric,amount_fcfa bigint,disposition text,reason text,created_at timestamptz default clock_timestamp());
create table bk_return_refunds(id uuid primary key,return_id uuid,movement_id uuid unique,actor uuid,amount_fcfa bigint,created_at timestamptz default clock_timestamp());
create function bk_finance_scope(uuid,uuid,uuid,uuid,uuid,boolean default false) returns void language plpgsql as $$
begin
 if not exists(select 1 from bootik.bk_members m join bootik.bk_registers r using(organization_id,app_id)
   where (m.organization_id,m.app_id,m.user_id,r.location_id,r.activity_id)=($1,$2,$3,$4,$5)) then raise exception 'BOOTIK_SCOPE_DENIED';end if;
end $$;
create function bk_resource_allowed(uuid,uuid,uuid,uuid,text,uuid) returns boolean language sql as $$
 select exists(select 1 from bootik.bk_registers where (organization_id,app_id,location_id,id)=($1,$2,$4,$6) and $5='register')
$$;
create function bk_resource_catalog(uuid,uuid,uuid,uuid,uuid,uuid) returns boolean language sql as $$
 select exists(select 1 from bootik.bk_inventory_balances where (organization_id,app_id,location_id,activity_id,storage_location_id)=($1,$2,$4,$5,$6))
$$;
