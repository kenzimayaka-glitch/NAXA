create table grillad_private.organization_preferences(
 user_id uuid not null references auth.users(id) on delete cascade,
 org uuid not null references famille_core.organizations(id),
 mode text not null check(mode in ('solo','team','multisite')),
 revision integer not null check(revision>0),
 updated_at timestamptz not null default now(),primary key(user_id,org)
);
alter table grillad_private.organization_preferences enable row level security;
revoke all on grillad_private.organization_preferences from public,anon,authenticated;
create function grillad_private.organization_preference(p_org uuid,p_site uuid,p_mode text default null,p_revision integer default null) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $fn$
declare u uuid:=auth.uid();v grillad_private.organization_preferences%rowtype;plan text;
begin
 if u is null or grillad_private.scope(p_org,p_site) is distinct from 'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
 plan:=grillad_private.pilotage_status(p_org,p_site)->>'plan';
 if p_mode is not null then
  if p_mode not in ('solo','team','multisite') or p_revision is null or p_revision<0 then raise exception 'GRILLAD_MODE_INPUT' using errcode='22023';end if;
  if p_mode='multisite' and coalesce(plan,'') not in ('grillad_premium_month','grillad_premium_year') then raise exception 'GRILLAD_PREMIUM_REQUIRED' using errcode='42501';end if;
  perform pg_advisory_xact_lock(hashtextextended('grillad-org-pref:'||u::text||':'||p_org::text,0));
  if grillad_private.scope(p_org,p_site) is distinct from 'owner' then raise exception 'GRILLAD_ROLE' using errcode='42501';end if;
  plan:=grillad_private.pilotage_status(p_org,p_site)->>'plan';
  if p_mode='multisite' and coalesce(plan,'') not in ('grillad_premium_month','grillad_premium_year') then raise exception 'GRILLAD_PREMIUM_REQUIRED' using errcode='42501';end if;
  select * into v from grillad_private.organization_preferences where user_id=u and org=p_org;
  if v.mode is distinct from p_mode then
   if coalesce(v.revision,0)<>p_revision then raise exception 'GRILLAD_MODE_CONFLICT' using errcode='40001';end if;
   insert into grillad_private.organization_preferences(user_id,org,mode,revision) values(u,p_org,p_mode,1)
   on conflict(user_id,org) do update set mode=excluded.mode,revision=organization_preferences.revision+1,updated_at=now()
   returning * into v;
  end if;
 else
  if p_revision is not null then raise exception 'GRILLAD_MODE_INPUT' using errcode='22023';end if;
  select * into v from grillad_private.organization_preferences where user_id=u and org=p_org;
 end if;
 return jsonb_build_object('mode',case when v.mode='multisite' and coalesce(plan,'') not in ('grillad_premium_month','grillad_premium_year') then null else v.mode end,'revision',coalesce(v.revision,0));
end $fn$;
create function public.grillad_organization_preference(p_org uuid,p_site uuid,p_mode text default null,p_revision integer default null) returns jsonb language sql security invoker set search_path=pg_catalog as $fn$select grillad_private.organization_preference(p_org,p_site,p_mode,p_revision)$fn$;
revoke all on function grillad_private.organization_preference(uuid,uuid,text,integer),public.grillad_organization_preference(uuid,uuid,text,integer) from public,anon,authenticated;
grant execute on function grillad_private.organization_preference(uuid,uuid,text,integer),public.grillad_organization_preference(uuid,uuid,text,integer) to authenticated;