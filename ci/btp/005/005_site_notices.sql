begin;
-- BTP only. The private sender imports the pinned BTP registry and projects
-- committed facts and live object grants. Clients never select those tables.
set local lock_timeout='3s';
do $pre$
begin
 if not pg_try_advisory_xact_lock(hashtextextended('naxa_btp_005_site_notices',0))
   or to_regprocedure('private.naxa_six_actor()') is null
   or to_regprocedure('public.btp_access_check(uuid)') is null
   or exists(select from pg_proc where proname in ('btp_notice','btp_push_dispatch') and pronamespace in ('public'::regnamespace,'private'::regnamespace))
   or exists(select from pg_class where relnamespace='private'::regnamespace and left(relname,9)='btp_push_')
 then raise exception 'BTP migration preconditions'; end if;
end $pre$;
create table private.btp_push_rule (
 code text primary key, category text not null, audience text not null, screen text not null,
 priority text not null check(priority in ('NORMAL','HIGH')), ttl int not null check(ttl between 1 and 43200)
);
create table private.btp_push_device (
 id uuid primary key, actor uuid not null, site uuid not null, registration text not null unique,
 expires timestamptz not null, unique(id,actor,site)
);
create table private.btp_push_fact (
 site uuid not null, ref uuid not null, revision int not null check(revision>0),
 code text not null references private.btp_push_rule, occurred timestamptz not null,
 evidence text not null check(evidence='committed:'||code), primary key(site,ref,revision)
);
create table private.btp_push_grant (
 actor uuid not null, site uuid not null, ref uuid not null, revision int not null,
 audience text not null, site_role text not null check(site_role in ('owner','company','member','personal')),
 category text not null, allowed_until timestamptz not null,
 primary key(actor,site,ref,revision),
 foreign key(site,ref,revision) references private.btp_push_fact on delete cascade
);
create table private.btp_push_delivery (
 handle text primary key check(handle ~ '^[0-9a-f]{32}$'), device uuid not null, actor uuid not null,
 site uuid not null, ref uuid not null, revision int not null,
 claimed timestamptz, opened timestamptz, unique(device,site,ref,revision),
 foreign key(device,actor,site) references private.btp_push_device(id,actor,site) on delete cascade,
 foreign key(actor,site,ref,revision) references private.btp_push_grant on delete cascade
);
alter table private.btp_push_device enable row level security;
alter table private.btp_push_fact enable row level security;
alter table private.btp_push_grant enable row level security;
alter table private.btp_push_delivery enable row level security;
alter table private.btp_push_rule enable row level security;

-- A grant is the live intersection of audience, profile, object right and
-- category consent. Delete it on withdrawal, including the pending deliveries.
create view private.btp_push_live as
 select d.id,d.actor,d.site,d.registration,f.ref,f.revision,r.category,r.screen,g.site_role,r.priority,
 least(d.expires,g.allowed_until,f.occurred+make_interval(secs=>r.ttl)) as deadline
 from private.btp_push_device d
 join private.btp_push_grant g using(actor,site)
 join private.btp_push_fact f using(site,ref,revision)
 join private.btp_push_rule r on r.code=f.code and r.audience=g.audience and r.category=g.category
 where f.occurred<=now() and d.expires>now() and g.allowed_until>now()
 and f.occurred+make_interval(secs=>r.ttl)>now()
 and exists(select 1 from private.btp_access a where a.actor=d.actor and a.site=d.site and a.can_write and a.valid_until>now());
-- The sender supplies its own opaque handle after its authority checks.
create function private.btp_push_dispatch(device_id uuid,object_id uuid,rev int,h text) returns jsonb
language plpgsql security invoker set search_path='' as $$
declare v private.btp_push_live%rowtype;
begin
 select * into strict v from private.btp_push_live where id=device_id and ref=object_id and revision=rev;
 insert into private.btp_push_delivery(handle,device,actor,site,ref,revision)
 values(h,v.id,v.actor,v.site,v.ref,v.revision) on conflict do nothing;
 if not exists(select 1 from private.btp_push_delivery x where x.handle=h and x.device=v.id
   and x.site=v.site and x.actor=v.actor and x.ref=v.ref and x.revision=v.revision and x.claimed is null)
 then raise insufficient_privilege; end if;
 return jsonb_build_object('token',v.registration,'data',jsonb_build_object('v','1','notice',h),
   'android',jsonb_build_object('restricted_package_name','cm.naxa.btp','priority',v.priority,
   'ttl',floor(extract(epoch from v.deadline-now()))::text||'s'));
end $$;
revoke all on function private.btp_push_dispatch(uuid,uuid,int,text) from public,anon,authenticated;
revoke all on private.btp_push_device,private.btp_push_rule,private.btp_push_fact,
 private.btp_push_grant,private.btp_push_delivery,private.btp_push_live from public,anon,authenticated;

create function public.btp_notice(s uuid,operation text,installation uuid,payload text) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=private.naxa_six_actor(); v private.btp_push_live%rowtype; x private.btp_push_delivery%rowtype;
begin
 if a is null or s is null or installation is null then raise insufficient_privilege; end if;
 if operation='revoke' then
   delete from private.btp_push_device where id=installation and actor=a and site=s;
   return '{"ok":true}';
 end if;
 if public.btp_access_check(s) is not true then raise insufficient_privilege; end if;
 if operation='register' then
   if payload is null or length(payload) not between 32 and 4096 or payload !~ '^[A-Za-z0-9_:-]+$' then raise insufficient_privilege; end if;
   insert into private.btp_push_device as d(id,actor,site,registration,expires)
   values(installation,a,s,payload,now()+interval '30 days')
   on conflict(id) do update set registration=excluded.registration,expires=excluded.expires
   where d.actor=a and d.site=s;
   if not found then raise insufficient_privilege; end if;
   return '{"ok":true}';
 end if;
 select * into x from private.btp_push_delivery where handle=payload and device=installation
  and actor=a and site=s and opened is null for update;
 if not found then raise insufficient_privilege; end if;
 select * into v from private.btp_push_live where id=installation and ref=x.ref and revision=x.revision and actor=a and site=s;
 if not found then raise insufficient_privilege; end if;
 if operation='claim' and x.claimed is null then
  update private.btp_push_delivery set claimed=now() where handle=payload;
  return jsonb_build_object('category',v.category,'remaining_ms',floor(1000*extract(epoch from v.deadline-now())));
 elsif operation='open' and x.claimed is not null then
  update private.btp_push_delivery set opened=now() where handle=payload;
  return jsonb_build_object('category',v.category,'screen',v.screen,'role',v.site_role,'ref',v.ref);
 end if;
 raise insufficient_privilege;
exception when unique_violation then raise insufficient_privilege;
end $$;
revoke all on function public.btp_notice(uuid,text,uuid,text) from public,anon;
-- No new grants. Check the project's existing defaults and fail closed.
do $post$
declare r regclass;
begin
 if has_function_privilege('anon','public.btp_notice(uuid,text,uuid,text)','execute')
   or not has_function_privilege('authenticated','public.btp_notice(uuid,text,uuid,text)','execute')
   or has_function_privilege('authenticated','private.btp_push_dispatch(uuid,uuid,int,text)','execute')
   or has_function_privilege('anon','private.btp_push_dispatch(uuid,uuid,int,text)','execute')
 then raise exception 'BTP unexpected function access'; end if;
 foreach r in array array['private.btp_push_device'::regclass,'private.btp_push_rule'::regclass,
   'private.btp_push_fact'::regclass,'private.btp_push_grant'::regclass,
   'private.btp_push_delivery'::regclass,'private.btp_push_live'::regclass] loop
  if has_table_privilege('anon',r,'select,insert,update,delete')
    or has_table_privilege('authenticated',r,'select,insert,update,delete')
    or exists(select from pg_class where oid=r and relkind='r' and not relrowsecurity)
  then raise exception 'BTP unexpected object access'; end if;
 end loop;
end $post$;
commit;
