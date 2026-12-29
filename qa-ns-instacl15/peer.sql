-- Review on a dedicated, isolated recovery project only. No production tables.
begin;
do $$begin
 if to_regclass('public.ns_accounts') is not null or to_regclass('public.ns_organizations') is not null
 then raise exception 'live business tables are forbidden';end if;
end$$;
create schema ns_isolated_restore;
revoke all on schema ns_isolated_restore from public,anon,authenticated;
create table ns_isolated_restore.journal(
 seq bigint generated always as identity primary key, scope text not null, file_id text unique not null,
 digest text not null, created_at timestamptz not null default now());
create table ns_isolated_restore.previews(
 receipt text primary key, backup bigint not null references ns_isolated_restore.journal(seq),
 sid text not null, expires_at timestamptz not null default now()+interval '5 minutes');
create table ns_isolated_restore.sites(
 receipt text primary key references ns_isolated_restore.previews(receipt),
 restored_at timestamptz not null default now(), id uuid not null, org_id uuid not null,
 name text not null, code text not null, unique(receipt,id,org_id));
create table ns_isolated_restore.stations(
 receipt text not null, id uuid not null, org_id uuid not null, site_id uuid not null,
 name text not null, code text not null, kind text not null, status text not null, capacity integer not null check(capacity>0),
 ordinal integer not null, primary key(receipt,id),unique(receipt,code),
 foreign key(receipt,site_id,org_id) references ns_isolated_restore.sites(receipt,id,org_id));
create table ns_isolated_restore.services(
 receipt text not null, id uuid not null, org_id uuid not null, site_id uuid not null,
 name text not null, code text not null, activity text not null, active boolean not null,
 duration_minutes integer check(duration_minutes>0),ordinal integer not null,primary key(receipt,id),
 foreign key(receipt,site_id,org_id) references ns_isolated_restore.sites(receipt,id,org_id));
create view ns_isolated_restore.copies as select s.receipt,
 jsonb_build_object('site',to_jsonb(s)-'receipt'-'restored_at',
 'stations',coalesce((select jsonb_agg(to_jsonb(w)-'receipt'-'ordinal' order by ordinal)
    from ns_isolated_restore.stations w where w.receipt=s.receipt),'[]'::jsonb),
 'services',coalesce((select jsonb_agg(to_jsonb(t)-'receipt'-'ordinal' order by ordinal)
    from ns_isolated_restore.services t where t.receipt=s.receipt),'[]'::jsonb)) contents
 from ns_isolated_restore.sites s;
revoke all on all tables in schema ns_isolated_restore from public,anon,authenticated,service_role;
alter table ns_isolated_restore.journal enable row level security;
alter table ns_isolated_restore.previews enable row level security;
alter table ns_isolated_restore.sites enable row level security;
alter table ns_isolated_restore.stations enable row level security;
alter table ns_isolated_restore.services enable row level security;

-- Restore into a new isolated record. No switch, merge or permission recreation.
create function public.ns_isolated_backup_v1(op text,p jsonb) returns jsonb
 language plpgsql security definer set search_path=pg_catalog as $$
declare entry ns_isolated_restore.journal; ticket ns_isolated_restore.previews;
begin
 if to_regclass('public.ns_accounts') is not null or to_regclass('public.ns_organizations') is not null
 or coalesce(p->>'scope','')!~'^[a-f0-9]{64}$' then raise insufficient_privilege;end if;
 perform pg_advisory_xact_lock(hashtextextended(p->>'scope',0));
 if op='register' then
  if coalesce(p->>'digest','')!~'^[a-f0-9]{64}$' or coalesce(p->>'file','')!~'^[a-zA-Z0-9_-]{1,180}$'
  then raise invalid_parameter_value;end if;
  insert into ns_isolated_restore.journal(scope,file_id,digest) values(p->>'scope',p->>'file',p->>'digest');
  return 'true';
 end if;
 select * into strict entry from ns_isolated_restore.journal where scope=p->>'scope' order by seq desc limit 1;
 if op='latest' then return jsonb_build_object('file',entry.file_id,'digest',entry.digest);end if;
 if (entry.file_id,entry.digest) is distinct from (p->>'file',p->>'digest')
 or coalesce(p->>'receipt','')!~'^[a-f0-9]{64}$' or coalesce(p->>'sid','')!~'^[a-f0-9]{64}$'
 then raise insufficient_privilege;end if;
 if op='preview' then
  insert into ns_isolated_restore.previews(receipt,backup,sid) values(p->>'receipt',entry.seq,p->>'sid');
  return 'true';
 end if;
 if op='restore' then
  select * into strict ticket from ns_isolated_restore.previews
   where receipt=p->>'receipt' and sid=p->>'sid' and backup=entry.seq and expires_at>clock_timestamp() for update;
  if jsonb_typeof(p->'data'->'site') is distinct from 'object' or jsonb_typeof(p->'data'->'services') is distinct from 'array'
    or jsonb_typeof(p->'data'->'stations') is distinct from 'array'
    or (p->'data')-'site'-'services'-'stations'<>'{}'::jsonb then raise invalid_parameter_value;end if;
  insert into ns_isolated_restore.sites(receipt,id,org_id,name,code)
   select ticket.receipt,id,org_id,name,code from jsonb_to_record(p->'data'->'site') as x(id uuid,org_id uuid,name text,code text);
  insert into ns_isolated_restore.stations
   select ticket.receipt,x.*,v.n from jsonb_array_elements(p->'data'->'stations') with ordinality v(item,n)
   cross join lateral jsonb_to_record(item) as x(id uuid,org_id uuid,site_id uuid,name text,code text,kind text,status text,capacity integer);
  insert into ns_isolated_restore.services
   select ticket.receipt,x.*,v.n from jsonb_array_elements(p->'data'->'services') with ordinality v(item,n)
   cross join lateral jsonb_to_record(item) as x(id uuid,org_id uuid,site_id uuid,name text,code text,activity text,active boolean,duration_minutes integer);
  if not exists(select from ns_isolated_restore.copies where receipt=ticket.receipt and contents=p->'data')
   then raise exception 'isolated read-back mismatch';end if;
  return 'true';
 end if;
 raise invalid_parameter_value;
end$$;
revoke all on function public.ns_isolated_backup_v1(text,jsonb) from public,anon,authenticated;
grant execute on function public.ns_isolated_backup_v1(text,jsonb) to service_role;
rollback;
