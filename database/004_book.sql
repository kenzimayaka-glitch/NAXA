create table public.finance_book(
 actor uuid not null, site uuid not null, doc uuid not null, seq integer not null check(seq>0),
 kind int not null, body jsonb not null, received_at timestamptz not null default now(),
 primary key(actor,site,doc,seq),unique(actor,site,doc,body)
);
alter table public.finance_book enable row level security;
revoke all on public.finance_book from public,anon,authenticated;
grant select on public.finance_book to authenticated;
create policy read_mine on public.finance_book for select to authenticated using(actor=auth.uid() and private.finance_allowed(site));
create function public.finance_record(s uuid,d uuid,n int,b jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=auth.uid(); prior public.finance_book%rowtype; root jsonb; invoice jsonb; qty numeric; seats int[]; op int; widths int[]:=array[6,3,3,3,2];
begin
 if a is null or not private.finance_allowed(s) then raise insufficient_privilege; end if;
 perform pg_advisory_xact_lock(hashtextextended(a::text||s::text||d::text,0));
 select * into prior from public.finance_book where actor=a and site=s and doc=d and seq=n;
 if found then
  if prior.body is distinct from b then raise exception 'version_conflict'; end if;
  return to_jsonb(prior);
 end if;
 if n is distinct from (select coalesce(max(seq),0)+1 from public.finance_book where actor=a and site=s and doc=d) then raise exception 'sequence_gap'; end if;
 op:=(b->>0)::int;
 if op is null or op not between 0 and cardinality(widths)-1 or (op=0)<>(n=1) or b->>1 is distinct from d::text or jsonb_array_length(b)<>widths[op+1]+3 or exists(select 1 from jsonb_array_elements(b) t(x) where jsonb_typeof(x)<>'string' or length(btrim(x#>>'{}')) not between 1 and 100) then raise exception 'invalid_event'; end if;
 select body into root from public.finance_book where actor=a and site=s and doc=d and seq=1;
 select body into invoice from public.finance_book where actor=a and site=s and doc=d and kind=1;
if op=0 and ((b->>5)::numeric<=0 or (b->>6)::numeric<0) then raise exception 'invalid_quote'; end if;
if op=1 and (invoice is not null or (b->>4)::date>(root->>8)::date or (b->>5)::date<(b->>4)::date) then raise exception 'invalid_invoice'; end if;
if op>1 and invoice is null then raise exception 'missing_invoice'; end if;
if op in (2,3) then
 select (root->>5)::numeric+(root->>6)::numeric-coalesce(sum((body->>4)::numeric),0) into qty from public.finance_book where actor=a and site=s and doc=d and kind in (2,3);
 if (b->>4)::numeric not between 1 and qty or (op=3 and (b->>5)::date<(invoice->>4)::date) then raise exception 'invalid_amount'; end if;
end if;
 insert into public.finance_book(actor,site,doc,seq,kind,body) values(a,s,d,n,op,b) returning * into prior;
 return to_jsonb(prior);
end $$;
revoke all on function public.finance_record(uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.finance_record(uuid,uuid,integer,jsonb) to authenticated;