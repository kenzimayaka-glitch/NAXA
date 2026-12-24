begin;
create table public.tv_catalog (
 id uuid primary key default gen_random_uuid(),
 name text not null check (length(trim(name))>0),
 kind text not null check(kind in ('tv','radio','replay')),
 url text not null check(url like 'https://%'),
 valid_from timestamptz not null,
 valid_until timestamptz not null check(valid_until>valid_from),
 rights_reference text not null check(length(trim(rights_reference))>0),
 worldwide_family_free boolean not null default false,
 published boolean not null default false
);
alter table public.tv_catalog enable row level security;
revoke all on public.tv_catalog from public, anon, authenticated;
grant select(name,kind,url,valid_until) on public.tv_catalog to authenticated;
create policy tv_public_family on public.tv_catalog for select to authenticated
using (published and worldwide_family_free and now() >= valid_from and now()<valid_until);
commit;