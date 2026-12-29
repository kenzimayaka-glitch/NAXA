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
create table ns_isolated_restore.copies(
 receipt text primary key references ns_isolated_restore.previews(receipt),
 restored_at timestamptz not null default now(), contents jsonb not null);
revoke all on all tables in schema ns_isolated_restore from public,anon,authenticated,service_role;
alter table ns_isolated_restore.journal enable row level security;
alter table ns_isolated_restore.previews enable row level security;
alter table ns_isolated_restore.copies enable row level security;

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
  insert into ns_isolated_restore.copies(receipt,contents) values(ticket.receipt,p->'data');
  return to_jsonb(exists(select from ns_isolated_restore.copies where receipt=ticket.receipt and contents=p->'data'));
 end if;
 raise invalid_parameter_value;
end$$;
revoke all on function public.ns_isolated_backup_v1(text,jsonb) from public,anon,authenticated;
grant execute on function public.ns_isolated_backup_v1(text,jsonb) to service_role;
rollback;
