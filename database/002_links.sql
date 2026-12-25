create table public.btp_links(
 actor uuid not null, site uuid not null, doc uuid not null, parent_rev int not null,
 kind text not null, seq int not null check(seq>0), payload jsonb not null,
 created_at timestamptz not null default now(),
 primary key(actor,site,doc,parent_rev,kind,seq),
 foreign key(actor,site,doc,parent_rev) references public.btp_events(actor,site,doc,revision)
);
alter table public.btp_links enable row level security;
revoke all on public.btp_links from anon,authenticated;
grant select on public.btp_links to authenticated;
create policy own_links on public.btp_links for select to authenticated using(actor=auth.uid() and private.btp_allowed(site));
create function public.btp_link(s uuid,d uuid,v int,k text,n int,b jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=auth.uid(); prev public.btp_links%rowtype; source jsonb;
begin
 if a is null or not private.btp_allowed(s) then raise insufficient_privilege; end if;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(a::text||s::text||d::text,0));
 select * into prev from public.btp_links where actor=a and site=s and doc=d and parent_rev=v and kind=k and seq=n;
 if found then
  if prev.payload is distinct from b then raise exception 'link_conflict'; end if;
 else
  select body into source from public.btp_events where actor=a and site=s and doc=d and revision=v;
  if not found or exists(select 1 from public.btp_events where actor=a and site=s and doc=d and revision>v) then raise exception 'parent_conflict'; end if;
  if n is distinct from (select coalesce(max(seq),0)+1 from public.btp_links where actor=a and site=s and doc=d and parent_rev=v and kind=k) then raise exception 'link_gap'; end if;
  if b is null or jsonb_typeof(b)<>'array' or not ((k='P033' and jsonb_array_length(b)=4) or (k='P036' and jsonb_array_length(b)=6)) or exists(select 1 from jsonb_array_elements(b) x(val) where jsonb_typeof(val)<>'string' or length(btrim(val#>>'{}')) not between 1 and 100) then raise exception 'invalid_link'; end if;
  if replace(b->>2,',','.')::numeric<=0 or replace(b->>3,',','.')::numeric<0 or (k='P033' and replace(b->>3,',','.')::numeric>replace(b->>2,',','.')::numeric) or (k='P036' and ((b->>4)::numeric<0 or replace(b->>3,',','.')::numeric<=0)) then raise exception 'invalid_measure'; end if;
  insert into public.btp_links(actor,site,doc,parent_rev,kind,seq,payload) values(a,s,d,v,k,n,b) returning * into prev;
 end if;
 return to_jsonb(prev);
end $$;
revoke all on function public.btp_link(uuid,uuid,integer,text,integer,jsonb) from public,anon;
grant execute on function public.btp_link(uuid,uuid,integer,text,integer,jsonb) to authenticated;