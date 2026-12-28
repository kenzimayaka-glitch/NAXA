do $$begin if current_database()<>'services_card_lab' or to_regclass('public.ns_accounts') is not null then raise exception 'lab only'; end if; end$$;
create table public.ns_sales(id uuid primary key,org_id uuid,site_id uuid,customer_id uuid,total_xaf bigint,status text);
create table public.ns_pressing_orders(like public.ns_sales including all);
create table public.ns_customers(id uuid primary key,org_id uuid,site_id uuid);
create table public.ns_loyalty_programs(id uuid primary key,org_id uuid,active boolean);
create table public.ns_payments(id uuid primary key,org_id uuid,site_id uuid,sale_id uuid,pressing_order_id uuid,amount_xaf bigint,status text,confirmed_at timestamptz);
create function public.ns_current_member_id(uuid) returns uuid language sql as $$select current_setting('lab.actor')::uuid$$;
create function public.ns_can_operate_site(uuid,uuid) returns boolean language sql as $$select $2=current_setting('lab.site')::uuid$$;
