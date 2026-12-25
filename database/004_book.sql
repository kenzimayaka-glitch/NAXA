create table public.logistics_book(
 actor uuid not null, site uuid not null, doc uuid not null, seq integer not null check(seq>0),
 kind int not null, body jsonb not null, received_at timestamptz not null default now(),
 primary key(actor,site,doc,seq),unique(actor,site,doc,body)
);
alter table public.logistics_book enable row level security;
revoke all on public.logistics_book from public,anon,authenticated;
grant select on public.logistics_book to authenticated;
create policy read_mine on public.logistics_book for select to authenticated using(actor=auth.uid() and private.logistics_allowed(site));
create function public.logistics_record(s uuid,d uuid,n int,b jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=auth.uid(); prior public.logistics_book%rowtype; root jsonb; invoice jsonb; qty numeric; seats int[]; op int; widths int[]:=array[7,3,2,1];
begin
 if a is null or not private.logistics_allowed(s) then raise insufficient_privilege; end if;
 perform pg_advisory_xact_lock(hashtextextended(a::text||s::text||d::text,0));
 select * into prior from public.logistics_book where actor=a and site=s and doc=d and seq=n;
 if found then
  if prior.body is distinct from b then raise exception 'version_conflict'; end if;
  return to_jsonb(prior);
 end if;
 if n is distinct from (select coalesce(max(seq),0)+1 from public.logistics_book where actor=a and site=s and doc=d) then raise exception 'sequence_gap'; end if;
 op:=(b->>0)::int;
 if op is null or op not between 0 and cardinality(widths)-1 or (op=0)<>(n=1) or b->>1 is distinct from d::text or jsonb_array_length(b)<>widths[op+1]+3 or exists(select 1 from jsonb_array_elements(b) t(x) where jsonb_typeof(x)<>'string' or length(btrim(x#>>'{}')) not between 1 and 100) then raise exception 'invalid_event'; end if;
 select body into root from public.logistics_book where actor=a and site=s and doc=d and seq=1;
 if exists(select 1 from public.logistics_book where actor=a and site=s and doc=d and kind=3) then raise exception 'cancelled'; end if;
if op=0 and ((b->>8)::int not between 1 and 80 or (b->>9)::numeric<=0 or lower(b->>3)=lower(b->>4)) then raise exception 'invalid_trip'; end if;
if op=1 then
 seats:=string_to_array(b->>3,',')::int[];
 if cardinality(seats)<>(b->>5)::int or cardinality(seats)<>(select count(distinct x) from unnest(seats) x) or exists(select 1 from unnest(seats) x where x not between 1 and (root->>8)::int) then raise exception 'invalid_seats'; end if;
 if exists(select 1 from public.logistics_book t where t.actor=a and t.site=s and t.doc=d and t.kind=1 and (t.body->>4=b->>4 or (seats && string_to_array(t.body->>3,',')::int[] and not exists(select 1 from public.logistics_book r where r.actor=a and r.site=s and r.doc=d and r.kind=2 and r.body->>3=t.body->>4)))) then raise exception 'seat_taken'; end if;
end if;
if op=2 and (not exists(select 1 from public.logistics_book where actor=a and site=s and doc=d and kind=1 and body->>4=b->>3) or exists(select 1 from public.logistics_book where actor=a and site=s and doc=d and kind=2 and body->>3=b->>3)) then raise exception 'group_missing'; end if;
 insert into public.logistics_book(actor,site,doc,seq,kind,body) values(a,s,d,n,op,b) returning * into prior;
 return to_jsonb(prior);
end $$;
revoke all on function public.logistics_record(uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.logistics_record(uuid,uuid,integer,jsonb) to authenticated;