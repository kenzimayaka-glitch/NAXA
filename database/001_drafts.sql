create schema if not exists private;
create table private.finance_access (
 actor uuid not null references auth.users, site uuid not null,
 can_write boolean not null default false, valid_until timestamptz not null,
 primary key(actor,site)
);
create table public.finance_events (
 actor uuid not null, site uuid not null, event_id uuid not null,
 doc uuid not null, revision integer not null check(revision>0),
 body jsonb not null check(jsonb_typeof(body)='array' and jsonb_array_length(body)=8 and pg_column_size(body)<16384),
 received_at timestamptz not null default now(),
 primary key(actor,site,event_id), unique(actor,site,doc,revision)
);
alter table private.finance_access enable row level security;
alter table public.finance_events enable row level security;
revoke all on public.finance_events from anon,authenticated;
grant select on public.finance_events to authenticated;
create function private.finance_allowed(s uuid) returns boolean language sql stable security definer set search_path='' as $$
 select exists(select 1 from private.finance_access where actor=auth.uid() and site=s and can_write and valid_until>now())
$$;
revoke all on function private.finance_allowed(uuid) from public;
grant execute on function private.finance_allowed(uuid) to authenticated;
create policy own_drafts on public.finance_events for select to authenticated using(actor=auth.uid() and private.finance_allowed(site));
create function public.finance_submit(s uuid,e uuid,d uuid,v integer,b jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=auth.uid(); old public.finance_events%rowtype;
begin
 if a is null or not private.finance_allowed(s) then raise insufficient_privilege; end if;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(a::text||s::text||d::text,0));
 select * into old from public.finance_events where actor=a and site=s and event_id=e;
 if found then
  if old.doc is distinct from d or old.revision is distinct from v or old.body is distinct from b then raise exception 'event_conflict'; end if;
 else
  if v is distinct from (select coalesce(max(revision),0)+1 from public.finance_events where actor=a and site=s and doc=d) then raise exception 'version_conflict'; end if;
  if exists(select 1 from jsonb_array_elements(b) t(val) where jsonb_typeof(val)<>'string' or length(btrim(val#>>'{}')) not between 1 and 100) or (b->>1)=(b->>2) or (b->>1) !~ '^[1-9][0-9]{1,11}finance_events(actor,site,event_id,doc,revision,body) values(a,s,e,d,v,b) returning * into old;
 end if;
 return jsonb_build_object('event_id',old.event_id,'doc',old.doc,'revision',old.revision,'site',old.site,'actor',old.actor,'received_at',old.received_at);
end $$;
revoke all on function public.finance_submit(uuid,uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.finance_submit(uuid,uuid,uuid,integer,jsonb) to authenticated;
 or (b->>2) !~ '^[1-9][0-9]{1,11}finance_events(actor,site,event_id,doc,revision,body) values(a,s,e,d,v,b) returning * into old;
 end if;
 return jsonb_build_object('event_id',old.event_id,'doc',old.doc,'revision',old.revision,'site',old.site,'actor',old.actor,'received_at',old.received_at);
end $$;
revoke all on function public.finance_submit(uuid,uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.finance_submit(uuid,uuid,uuid,integer,jsonb) to authenticated;
 or (b->>3) !~ '^[0-9]{1,19}finance_events(actor,site,event_id,doc,revision,body) values(a,s,e,d,v,b) returning * into old;
 end if;
 return jsonb_build_object('event_id',old.event_id,'doc',old.doc,'revision',old.revision,'site',old.site,'actor',old.actor,'received_at',old.received_at);
end $$;
revoke all on function public.finance_submit(uuid,uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.finance_submit(uuid,uuid,uuid,integer,jsonb) to authenticated;
 or (b->>4) !~ '^[0-9]{1,19}finance_events(actor,site,event_id,doc,revision,body) values(a,s,e,d,v,b) returning * into old;
 end if;
 return jsonb_build_object('event_id',old.event_id,'doc',old.doc,'revision',old.revision,'site',old.site,'actor',old.actor,'received_at',old.received_at);
end $$;
revoke all on function public.finance_submit(uuid,uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.finance_submit(uuid,uuid,uuid,integer,jsonb) to authenticated;
 or (b->>3)::numeric<=0 or (b->>3)::numeric<>(b->>4)::numeric then raise exception 'invalid_draft'; end if;
  insert into public.finance_events(actor,site,event_id,doc,revision,body) values(a,s,e,d,v,b) returning * into old;
 end if;
 return jsonb_build_object('event_id',old.event_id,'doc',old.doc,'revision',old.revision,'site',old.site,'actor',old.actor,'received_at',old.received_at);
end $$;
revoke all on function public.finance_submit(uuid,uuid,uuid,integer,jsonb) from public,anon;
grant execute on function public.finance_submit(uuid,uuid,uuid,integer,jsonb) to authenticated;
