create table public.collect_book(
 actor uuid not null, site uuid not null, doc uuid not null, seq integer not null check(seq>0),
 kind int not null, body jsonb not null, received_at timestamptz not null default now(),
 primary key(actor,site,doc,seq),unique(actor,site,doc,body)
);
-- Cross-document and cross-agent invariants are enforced by PostgreSQL,
-- independently of what a given caller can see through row policies.
create unique index collect_one_visit_per_site_day
 on public.collect_book(site,lower(btrim(body->>3)),(body->>4)) where kind=0;
alter table public.collect_book enable row level security;
revoke all on public.collect_book from public,anon,authenticated;
grant select on public.collect_book to authenticated;
create policy read_mine on public.collect_book for select to authenticated using(actor=auth.uid() and private.collect_allowed(site));
create function public.collect_record(s uuid,d uuid,n int,b jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=auth.uid(); prior public.collect_book%rowtype; root jsonb; invoice jsonb; qty numeric; seats int[]; op int; widths int[]:=array[5,3,3,2];
begin
 if a is null or not private.collect_allowed(s) then raise insufficient_privilege; end if;
 perform pg_advisory_xact_lock(hashtextextended(a::text||s::text||d::text,0));
 select * into prior from public.collect_book where actor=a and site=s and doc=d and seq=n;
 if found then
  if prior.body is distinct from b then raise exception 'version_conflict'; end if;
  return to_jsonb(prior);
 end if;
 if n is distinct from (select coalesce(max(seq),0)+1 from public.collect_book where actor=a and site=s and doc=d) then raise exception 'sequence_gap'; end if;
 if jsonb_typeof(b) is distinct from 'array' or d is null or (b->>0) !~ '^[0-9]$' then raise exception 'invalid_event'; end if;
 op:=(b->>0)::int;
 if op is null or op not between 0 and cardinality(widths)-1 or (op=0)<>(n=1) or b->>1 is distinct from d::text or jsonb_array_length(b)<>widths[op+1]+3 or exists(select 1 from jsonb_array_elements(b) t(x) where jsonb_typeof(x)<>'string' or length(btrim(x#>>'{}')) not between 1 and 100) then raise exception 'invalid_event'; end if;
 if op=0 and (b->>3) ~ '[[:cntrl:]]' then raise exception 'invalid_reference'; end if;
 select body into root from public.collect_book where actor=a and site=s and doc=d and seq=1;
 if (op=0 and ((b->>4) !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' or (b->>7) !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'))
    or (op=1 and ((b->>3) !~ '^[0-9]{1,12}$' or (b->>4) !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'))
    or (op=3 and (b->>3) !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$') then raise exception 'invalid_visit_fields'; end if;
 if op=0 and ((b->>7)::date<(b->>4)::date or b->>6 not in ('Aucun','Téléphone','SMS')) then raise exception 'invalid_visit'; end if;
if op in (1,2) and exists(select 1 from public.collect_book where actor=a and site=s and doc=d and kind=op) then raise exception 'already_recorded'; end if;
if op=1 and ((b->>3)::numeric<=0 or (b->>4)::date<(root->>4)::date or b->>5 not in ('Oui','Non') or (b->>5='Oui' and root->>6='Aucun')) then raise exception 'promise_denied'; end if;
if op=3 and (b->>3)::date<=coalesce((select max((body->>3)::date) from public.collect_book where actor=a and site=s and doc=d and kind=3),(root->>7)::date) then raise exception 'invalid_date'; end if;
 insert into public.collect_book(actor,site,doc,seq,kind,body) values(a,s,d,n,op,b) returning * into prior;
 return to_jsonb(prior);
exception when unique_violation then
 -- Do not expose the other agent, document or conflicting value.
 raise sqlstate 'PT409' using message='visit_already_recorded';
end $$;
revoke all on function public.collect_record(uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.collect_record(uuid,uuid,integer,jsonb) to authenticated;