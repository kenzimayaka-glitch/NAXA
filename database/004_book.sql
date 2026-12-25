create table public.btp_book(
 actor uuid not null, site uuid not null, doc uuid not null, seq integer not null check(seq>0),
 kind int not null, body jsonb not null, received_at timestamptz not null default now(),
 primary key(actor,site,doc,seq),unique(actor,site,doc,body)
);
alter table public.btp_book enable row level security;
revoke all on public.btp_book from public,anon,authenticated;
grant select on public.btp_book to authenticated;
create policy read_mine on public.btp_book for select to authenticated using(actor=auth.uid() and private.btp_allowed(site));
-- The destination inventory is a projection of the recorded arrival.
-- No independent credit can be replayed or forged by a client.
create unique index btp_one_stock on public.btp_book(actor,site,lower(btrim(body->>3)),lower(btrim(body->>4))) where kind=0;
create unique index btp_one_voucher on public.btp_book(site,lower(btrim(
 (case when kind=0 then body->>7 when kind=2 then body->>5 else body->>4 end)
))) where kind in (0,1,2,3,5);
create unique index btp_one_arrival on public.btp_book(actor,site,doc,lower(btrim(body->>3))) where kind=4;
create view public.btp_incoming with (security_invoker=true) as
 select t.actor,t.site,t.doc,t.body->>5 as voucher,t.body->>4 as destination,
        r.body->>4 as item,r.body->>5 as unit,(t.body->>3)::numeric as quantity,
        p.body->>4 as proof
 from public.btp_book t
 join public.btp_book r using(actor,site,doc)
 join public.btp_book p using(actor,site,doc)
 where t.kind=2 and r.kind=0 and p.kind=4 and p.body->>3=t.body->>5;
revoke all on public.btp_incoming from public,anon,authenticated;
grant select on public.btp_incoming to authenticated;

create function public.btp_record(s uuid,d uuid,n int,b jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=auth.uid(); prior public.btp_book%rowtype; root jsonb; transfer jsonb; qty numeric; seats int[]; op int; widths int[]:=array[6,3,3,2,2,2];
begin
 if a is null or not private.btp_allowed(s) then raise insufficient_privilege; end if;
 perform pg_advisory_xact_lock(hashtextextended('btp-inventory:'||a::text||s::text,0));
 select * into prior from public.btp_book where actor=a and site=s and doc=d and seq=n;
 if found then
  if prior.body is distinct from b then raise exception 'version_conflict'; end if;
  return to_jsonb(prior);
 end if;
 if n is distinct from (select coalesce(max(seq),0)+1 from public.btp_book where actor=a and site=s and doc=d) then raise exception 'sequence_gap'; end if;
 if jsonb_typeof(b) is distinct from 'array' or d is null or (b->>0) !~ '^[0-9]$' then raise exception 'invalid_event'; end if;
 op:=(b->>0)::int;
 if op is null or op not between 0 and cardinality(widths)-1 or (op=0)<>(n=1) or b->>1 is distinct from d::text or jsonb_array_length(b)<>widths[op+1]+3 or exists(select 1 from jsonb_array_elements(b) t(x) where jsonb_typeof(x)<>'string' or length(btrim(x#>>'{}')) not between 1 and 100) then raise exception 'invalid_event'; end if;
 select body into root from public.btp_book where actor=a and site=s and doc=d and seq=1;
 if op in (1,2,3,5) and (b->>3) !~ '^[0-9]{1,12}$' then raise exception 'invalid_quantity'; end if;
 if op=0 then
  if (b->>6) !~ '^[0-9]{1,12}$' or (b->>8) !~ '^[0-9]{1,12}$' then raise exception 'invalid_stock'; end if;
  if exists(select from public.btp_incoming where actor=a and site=s and lower(btrim(destination))=lower(btrim(b->>3))
      and lower(btrim(item))=lower(btrim(b->>4)) and lower(btrim(unit))<>lower(btrim(b->>5)))
  then raise exception 'incompatible_unit'; end if;
  if (b->>6)::numeric=0 and not exists(select from public.btp_incoming where actor=a and site=s and lower(btrim(destination))=lower(btrim(b->>3))
      and lower(btrim(item))=lower(btrim(b->>4))) then raise exception 'invalid_stock'; end if;
elsif op=5 and (b->>3)::numeric=0 then raise exception 'invalid_stock';
elsif op in (1,2) then
 select sum(case when kind=0 then (body->>6)::numeric when kind=5 then (body->>3)::numeric when kind in (1,2) then -(body->>3)::numeric else 0 end) into qty from public.btp_book where actor=a and site=s and doc=d;
 qty:=qty+coalesce((select sum(quantity) from public.btp_incoming where actor=a and site=s
   and lower(btrim(destination))=lower(btrim(root->>3)) and lower(btrim(item))=lower(btrim(root->>4))
   and lower(btrim(unit))=lower(btrim(root->>5))),0);
 if (b->>3)::numeric not between 1 and qty or (op=2 and lower(btrim(b->>4))=lower(btrim(root->>3))) then raise exception 'stock_shortage'; end if;
elsif op=3 and (b->>3)::numeric<0 then raise exception 'negative_count';
elsif op=4 then
 if not exists(select 1 from public.btp_book where actor=a and site=s and doc=d and kind=2 and body->>5=b->>3) or exists(select 1 from public.btp_book where actor=a and site=s and doc=d and kind=4 and body->>3=b->>3) then raise exception 'not_in_transit'; end if;
 select body into transfer from public.btp_book where actor=a and site=s and doc=d and kind=2 and body->>5=b->>3;
 if exists(
   select from public.btp_book where actor=a and site=s and kind=0 and lower(btrim(body->>3))=lower(btrim(transfer->>4))
    and lower(btrim(body->>4))=lower(btrim(root->>4)) and lower(btrim(body->>5))<>lower(btrim(root->>5))
 ) or exists(
   select from public.btp_incoming where actor=a and site=s and lower(btrim(destination))=lower(btrim(transfer->>4))
    and lower(btrim(item))=lower(btrim(root->>4)) and lower(btrim(unit))<>lower(btrim(root->>5))
 ) then raise exception 'incompatible_unit'; end if;
end if;
 insert into public.btp_book(actor,site,doc,seq,kind,body) values(a,s,d,n,op,b) returning * into prior;
 return to_jsonb(prior);
exception when unique_violation then
 raise sqlstate 'PT409' using message='duplicate_stock_or_voucher';
end $$;
revoke all on function public.btp_record(uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.btp_record(uuid,uuid,integer,jsonb) to authenticated;