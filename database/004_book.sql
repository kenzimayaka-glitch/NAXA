create table public.logistics_book(
 actor uuid not null, site uuid not null, doc uuid not null, seq integer not null check(seq>0),
 kind int not null, body jsonb not null, received_at timestamptz not null default now(),
 primary key(actor,site,doc,seq),unique(actor,site,doc,body)
);
alter table public.logistics_book enable row level security;
revoke all on public.logistics_book from public,anon,authenticated;
grant select on public.logistics_book to authenticated;
create policy read_mine on public.logistics_book for select to authenticated using(actor=auth.uid() and private.logistics_allowed(site));
-- A trip may have one journal per counter. The unique seat belongs to
-- the fleet slot, independently of the local UUID or the counter.
create table private.logistics_hold(
  site uuid not null, vehicle text not null, departure timestamp not null,
  seat int not null check(seat between 1 and 80),
  actor uuid not null, doc uuid not null, group_code text not null,
  expires_at timestamptz not null,
  primary key(site,vehicle,departure,seat)
);
alter table private.logistics_hold enable row level security;
revoke all on private.logistics_hold from public, anon, authenticated;
create index logistics_trip_slot on public.logistics_book
 (site,lower(btrim(body->>7)),(body->>5),(body->>6)) where kind=0;

create function public.logistics_record(s uuid,d uuid,n int,b jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=auth.uid(); prior public.logistics_book%rowtype; root jsonb; invoice jsonb; qty numeric; seats int[]; op int; widths int[]:=array[7,3,2,1];
 vehicle_id text; slot timestamp; deadline timestamptz;
begin
 if a is null or not private.logistics_allowed(s) then raise insufficient_privilege; end if;
 perform pg_advisory_xact_lock(hashtextextended(a::text||s::text||d::text,0));
 select * into prior from public.logistics_book where actor=a and site=s and doc=d and seq=n;
 if found then
  if prior.body is distinct from b then raise exception 'version_conflict'; end if;
  return to_jsonb(prior);
 end if;
 if n is distinct from (select coalesce(max(seq),0)+1 from public.logistics_book where actor=a and site=s and doc=d) then raise exception 'sequence_gap'; end if;
 if jsonb_typeof(b) is distinct from 'array' or d is null or (b->>0) !~ '^[0-9]$' then raise exception 'invalid_event'; end if;
 op:=(b->>0)::int;
 if op is null or op not between 0 and cardinality(widths)-1 or (op=0)<>(n=1) or b->>1 is distinct from d::text or jsonb_array_length(b)<>widths[op+1]+3 or exists(select 1 from jsonb_array_elements(b) t(x) where jsonb_typeof(x)<>'string' or length(btrim(x#>>'{}')) not between 1 and 100) then raise exception 'invalid_event'; end if;
 select body into root from public.logistics_book where actor=a and site=s and doc=d and seq=1;
 if exists(select 1 from public.logistics_book where actor=a and site=s and doc=d and kind=3) then raise exception 'cancelled'; end if;
if op=0 and ((b->>8)::int not between 1 and 80 or (b->>9)::numeric<=0 or lower(b->>3)=lower(b->>4)) then raise exception 'invalid_trip'; end if;
if op=0 then
 if (b->>5) !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' or (b->>6) !~ '^([01][0-9]|2[0-3]):[0-5][0-9]$'
    or (b->>9) !~ '^[0-9]{1,12}$' or (b->>8) !~ '^[0-9]{1,12}$'
    or lower(btrim(b->>3))=lower(btrim(b->>4)) or (b->>7) ~ '[[:cntrl:]]'
 then raise exception 'invalid_trip'; end if;
 root:=b;
end if;
vehicle_id:=lower(btrim(root->>7));
slot:=(root->>5)::date+(root->>6)::time;
perform pg_advisory_xact_lock(hashtextextended('vehicle:'||s::text||vehicle_id||(root->>5)||(root->>6),0));
if op in (0,1) and slot at time zone 'Africa/Douala' <= clock_timestamp() then raise exception 'departure_closed'; end if;
if op=0 and exists(
 select from public.logistics_book j where j.kind=0 and j.site=s and lower(btrim(j.body->>7))=vehicle_id
  and j.body->>5=root->>5 and j.body->>6=root->>6
  and (j.actor=a or lower(btrim(j.body->>3))<>lower(btrim(root->>3))
       or lower(btrim(j.body->>4))<>lower(btrim(root->>4))
       or (j.body->>8)::int<>(root->>8)::int or (j.body->>9)::numeric<>(root->>9)::numeric)
  and not exists(select from public.logistics_book c where c.actor=j.actor and c.site=s and c.doc=j.doc and c.kind=3)
) then raise sqlstate 'PT409' using message='incompatible_trip'; end if;
if op=1 then
 if (b->>3) !~ '^[0-9]+(,[0-9]+)*$' or (b->>5) !~ '^[0-9]{1,2}$' then raise exception 'invalid_seats'; end if;
 seats:=string_to_array(b->>3,',')::int[];
 if cardinality(seats)<>(b->>5)::int or cardinality(seats)<>(select count(distinct x) from unnest(seats) x) or exists(select 1 from unnest(seats) x where x not between 1 and (root->>8)::int) then raise exception 'invalid_seats'; end if;
 if exists(select from public.logistics_book t where t.actor=a and t.site=s and t.doc=d and t.kind=1 and t.body->>4=b->>4)
 then raise exception 'duplicate_group'; end if;
 delete from private.logistics_hold where site=s and vehicle=vehicle_id and departure=slot and expires_at<=clock_timestamp();
 deadline:=least(clock_timestamp()+interval '10 minutes',slot at time zone 'Africa/Douala');
 begin
  insert into private.logistics_hold(site,vehicle,departure,seat,actor,doc,group_code,expires_at)
  select s,vehicle_id,slot,x,a,d,b->>4,deadline from unnest(seats) x;
 exception when unique_violation then
  raise sqlstate 'PT409' using message='seat_taken';
 end;
end if;
if op=2 and (not exists(select 1 from public.logistics_book where actor=a and site=s and doc=d and kind=1 and body->>4=b->>3) or exists(select 1 from public.logistics_book where actor=a and site=s and doc=d and kind=2 and body->>3=b->>3)) then raise exception 'group_missing'; end if;
 if op in (2,3) then
  delete from private.logistics_hold where site=s and vehicle=vehicle_id and departure=slot
    and actor=a and doc=d and (op=3 or group_code=b->>3);
 end if;
 insert into public.logistics_book(actor,site,doc,seq,kind,body) values(a,s,d,n,op,b) returning * into prior;
 return to_jsonb(prior);
end $$;
revoke all on function public.logistics_record(uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.logistics_record(uuid,uuid,integer,jsonb) to authenticated;

-- An enrolled counter sees occupied seats, never the other counter's details.
create function public.logistics_seats(s uuid,d uuid) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=auth.uid(); root jsonb; snapshot timestamptz:=clock_timestamp();
begin
 if a is null or not private.logistics_allowed(s) then raise insufficient_privilege; end if;
 select body into root from public.logistics_book where site=s and actor=a and doc=d and kind=0;
 if not found then raise insufficient_privilege; end if;
 if exists(select from public.logistics_book where site=s and actor=a and doc=d and kind=3) then raise exception 'cancelled'; end if;
 return jsonb_build_object('as_of',snapshot,'busy',coalesce((
   select jsonb_agg(jsonb_build_object('seat',seat,'own',actor=a and doc=d,
      'expires',case when actor=a and doc=d then expires_at end) order by seat)
   from private.logistics_hold where site=s and vehicle=lower(btrim(root->>7))
    and departure=(root->>5)::date+(root->>6)::time and expires_at>snapshot
  ),'[]'::jsonb));
end $$;
revoke all on function public.logistics_seats(uuid,uuid) from public,anon;
grant execute on function public.logistics_seats(uuid,uuid) to authenticated;
