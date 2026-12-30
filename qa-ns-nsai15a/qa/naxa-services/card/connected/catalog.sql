-- Contract projections for the two external catalogues only
create table public.ns_loyalty_programs(id uuid primary key,org_id uuid not null,active boolean not null);
create table paid(org uuid primary key,enabled boolean);
create function public.ns_subscription_access_state(p_org uuid) returns jsonb language sql as $$
 select jsonb_build_object('state',case when enabled then 'active' else 'expired' end,'paid_access',enabled)
 from public.paid where org=p_org
$$;
