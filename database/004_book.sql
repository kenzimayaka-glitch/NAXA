create table public.btp_book(
 actor uuid not null, site uuid not null, doc uuid not null, seq integer not null check(seq>0),
 kind int not null, body jsonb not null, received_at timestamptz not null default now(),
 primary key(actor,site,doc,seq),unique(actor,site,doc,body)
);
alter table public.btp_book enable row level security;
revoke all on public.btp_book from public,anon,authenticated;
grant select on public.btp_book to authenticated;
create policy read_mine on public.btp_book for select to authenticated using(actor=auth.uid() and private.btp_allowed(site));
create function public.btp_record(s uuid,d uuid,n int,b jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=auth.uid(); prior public.btp_book%rowtype; root jsonb; invoice jsonb; qty numeric; seats int[]; op int; widths int[]:=array[6,3,3,2,2,2];
begin
 if a is null or not private.btp_allowed(s) then raise insufficient_privilege; end if;
 perform pg_advisory_xact_lock(hashtextextended(a::text||s::text||d::text,0));
 select * into prior from public.btp_book where actor=a and site=s and doc=d and seq=n;
 if found then
  if prior.body is distinct from b then raise exception 'version_conflict'; end if;
  return to_jsonb(prior);
 end if;
 if n is distinct from (select coalesce(max(seq),0)+1 from public.btp_book where actor=a and site=s and doc=d) then raise exception 'sequence_gap'; end if;
 op:=(b->>0)::int;
 if op is null or op not between 0 and cardinality(widths)-1 or (op=0)<>(n=1) or b->>1 is distinct from d::text or jsonb_array_length(b)<>widths[op+1]+3 or exists(select 1 from jsonb_array_elements(b) t(x) where jsonb_typeof(x)<>'string' or length(btrim(x#>>'{}')) not between 1 and 100) then raise exception 'invalid_event'; end if;
 select body into root from public.btp_book where actor=a and site=s and doc=d and seq=1;
 if op in (0,5) then
 qty:=case when op=0 then (b->>6)::numeric else (b->>3)::numeric end;
 if qty<=0 or (op=0 and (b->>8)::numeric<0) then raise exception 'invalid_stock'; end if;
elsif op in (1,2) then
 select sum(case when kind=0 then (body->>6)::numeric when kind=5 then (body->>3)::numeric when kind in (1,2) then -(body->>3)::numeric else 0 end) into qty from public.btp_book where actor=a and site=s and doc=d;
 if (b->>3)::numeric not between 1 and qty or (op=2 and lower(b->>4)=lower(root->>3)) then raise exception 'stock_shortage'; end if;
elsif op=3 and (b->>3)::numeric<0 then raise exception 'negative_count';
elsif op=4 then
 if not exists(select 1 from public.btp_book where actor=a and site=s and doc=d and kind=2 and body->>5=b->>3) or exists(select 1 from public.btp_book where actor=a and site=s and doc=d and kind=4 and body->>3=b->>3) then raise exception 'not_in_transit'; end if;
end if;
 insert into public.btp_book(actor,site,doc,seq,kind,body) values(a,s,d,n,op,b) returning * into prior;
 return to_jsonb(prior);
end $$;
revoke all on function public.btp_record(uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.btp_record(uuid,uuid,integer,jsonb) to authenticated;