-- Extend the shared disposable ZIPPLE fixture. No deployment schema is loaded.
alter table zp_members add active boolean default true, add reset_pending boolean default false;
alter table zp_sites add org_id uuid;
update zp_sites set org_id=(select id from zp_organizations);
alter table zp_tables add org_id uuid, add site_id uuid, add qr_hash text;
update zp_tables set org_id=(select id from zp_organizations),site_id=(select id from zp_sites),qr_hash=:'qr';
create table zp_rate_windows(bucket text primary key,window_start timestamptz,attempts int);
alter table zp_guest_sessions alter id set default gen_random_uuid();
create table zp_site_scopes(member_id uuid,org_id uuid,site_id uuid);
insert into zp_site_scopes select id,org_id,(select id from zp_sites) from zp_members;
create table zp_operational_grants(org_id uuid,site_id uuid,member_id uuid,role text);
create table zp_station_grants(org_id uuid,site_id uuid,member_id uuid,post text);
create table zp_substation_grants(org_id uuid,site_id uuid,member_id uuid,substation_id uuid);
create table zp_substations(id uuid,org_id uuid,site_id uuid,post text);
alter table zp_orders add served_at timestamptz, add service_number bigserial, add billing_session_id uuid;
alter table zp_order_lines add state text default 'received', add substation_id uuid;
alter table zp_production_batches add site_id uuid,add org_id uuid;
update zp_menu_items set name='Brochette',post='kitchen',kind='dish';
create table zp_cash_sessions(id uuid primary key,org_id uuid,site_id uuid,desk_id uuid,closed_at timestamptz);
insert into zp_cash_sessions select :'cash'::uuid,org_id,id,null,null from zp_sites;
create table zp_cash_desks(id uuid,assigned_member uuid);
alter table zp_cash_receipts add id uuid primary key default gen_random_uuid(),add org_id uuid,add site_id uuid,
 add cash_id uuid,add member_id uuid,add request_id uuid,add method text,add amount_xaf bigint,add reference text,
 add created_at timestamptz default now(),add unique(order_id);
create table zp_credit_sales(id uuid primary key default gen_random_uuid(),org_id uuid,site_id uuid,account_id uuid,
 order_id uuid unique,receipt_id uuid unique,member_id uuid,request_id uuid,due_on date,reason text,amount_xaf bigint,
 split_mode text,paid_xaf bigint default 0,refunded_xaf bigint default 0,credit_note_xaf bigint default 0,
 balance_xaf bigint generated always as (amount_xaf-paid_xaf+refunded_xaf-credit_note_xaf) stored);
create table zp_credit_payments(id uuid primary key default gen_random_uuid(),org_id uuid,site_id uuid,sale_id uuid,
 cash_id uuid,member_id uuid,request_id uuid,amount_xaf bigint,method text,reference text,
 created_at timestamptz default now(),unique(member_id,request_id));
create table zp_split_parts(payment_id uuid primary key,org_id uuid,site_id uuid,sale_id uuid,payer text,allocations jsonb);
create table zp_settlement_references(org_id uuid,method text,reference text,primary key(org_id,method,reference));
