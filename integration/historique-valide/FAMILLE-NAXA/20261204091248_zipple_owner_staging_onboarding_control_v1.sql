do $$ begin if to_regclass('public.zp_owner_staging_requests') is not null or to_regclass('public.zp_owner_legal_documents') is not null then raise exception 'ZIPPLE_ALREADY_INSTALLED';end if;end $$;
-- ZIPPLE owner staging candidate. Apply only in an isolated PostgreSQL recipe.
-- The caller is a trusted back end. It verifies the administrator and separately
-- creates and verifies the dedicated account through the official Auth Admin API.

create table public.zp_owner_staging_requests (
  id uuid primary key,
  operator_id uuid not null references auth.users(id),
  member_id uuid not null unique,
  org_id uuid not null unique,
  site_id uuid not null unique,
  request_digest bytea not null,
  staged_at timestamptz not null default clock_timestamp(),
  foreign key (member_id, org_id) references public.zp_members(id, org_id),
  foreign key (site_id, org_id) references public.zp_sites(id, org_id)
);

alter table public.zp_owner_staging_requests enable row level security;
revoke all on public.zp_owner_staging_requests from public, anon, authenticated, service_role;
grant select, insert on public.zp_owner_staging_requests to service_role;

create function public.zp_stage_owner(
  p_request_id uuid,
  p_operator_id uuid,
  p_auth_user_id uuid,
  p_organization_name text,
  p_site_name text
) returns jsonb
language plpgsql security invoker set search_path = pg_catalog, public
as $$
declare
  v_org_name text := btrim(p_organization_name);
  v_site_name text := btrim(p_site_name);
  v_login text := 'zp-' || replace(p_request_id::text, '-', '');
  v_alias text := v_login || '@example.invalid';
  v_request_digest bytea;
  v_org_id uuid;
  v_member_id uuid;
  v_site_id uuid;
  v_existing record;
begin
  if p_request_id is null or p_operator_id is null or p_auth_user_id is null
    or p_operator_id = p_auth_user_id
    or coalesce(length(v_org_name), 0) not between 2 and 160
    or coalesce(length(v_site_name), 0) not between 2 and 160 then
    raise exception 'ZIPPLE_OWNER_STAGE_INVALID' using errcode = '22023';
  end if;

  v_request_digest := sha256(convert_to(jsonb_build_array(
    p_operator_id, p_auth_user_id, v_org_name, v_site_name
  )::text, 'UTF8'));

  perform pg_advisory_xact_lock(hashtextextended('zipple-owner-stage:' || p_request_id::text, 0));

  select q.org_id, q.member_id, q.site_id, q.request_digest
  into v_existing
  from public.zp_owner_staging_requests q
  where q.id = p_request_id;

  if found then
    if v_existing.request_digest <> v_request_digest then
      raise exception 'ZIPPLE_OWNER_STAGE_CONFLICT' using errcode = '23505';
    end if;
    v_org_id := v_existing.org_id;
    v_member_id := v_existing.member_id;
    v_site_id := v_existing.site_id;
  else
    v_org_id := gen_random_uuid();
    v_member_id := gen_random_uuid();
    v_site_id := gen_random_uuid();
    insert into public.zp_organizations(id, name, active)
      values (v_org_id, v_org_name, false);
    insert into public.zp_members(id, org_id, auth_user_id, login_id, auth_alias, role_code, active)
      values (v_member_id, v_org_id, p_auth_user_id, v_login, v_alias, 'promoteur', false);
    insert into public.zp_sites(id, org_id, name, active)
      values (v_site_id, v_org_id, v_site_name, false);
    insert into public.zp_site_scopes(member_id, org_id, site_id)
      values (v_member_id, v_org_id, v_site_id);
    insert into public.zp_owner_staging_requests(id, operator_id, member_id, org_id, site_id, request_digest)
      values (p_request_id, p_operator_id, v_member_id, v_org_id, v_site_id, v_request_digest);
  end if;

  return jsonb_build_object('state', 'staged', 'request_id', p_request_id,
    'login_id', v_login, 'organization_id', v_org_id, 'member_id', v_member_id, 'site_id', v_site_id);
end;
$$;

revoke all on function public.zp_stage_owner(uuid, uuid, uuid, text, text) from public, anon, authenticated, service_role;
grant execute on function public.zp_stage_owner(uuid, uuid, uuid, text, text) to service_role;

-- ZIPPLE first-login candidate. Requires owner-staging.sql. Isolated recipe only.

alter table public.zp_owner_staging_requests
  add column rotation_attempt uuid,
  add column completed_at timestamptz,
  add constraint zp_owner_rotation_complete_check
    check (completed_at is null or rotation_attempt is not null);
grant update (rotation_attempt, completed_at) on public.zp_owner_staging_requests to service_role;

create table public.zp_owner_legal_documents (
  kind text not null check (kind in ('privacy', 'terms')),
  locale text not null check (locale in ('fr', 'en')),
  version text not null check (length(btrim(version)) between 1 and 80),
  title text not null check (length(btrim(title)) between 1 and 160),
  content text not null check (length(btrim(content)) between 1 and 150000),
  current_version boolean not null default false,
  primary key (kind, locale, version)
);
create unique index zp_owner_legal_current_idx
  on public.zp_owner_legal_documents(kind, locale) where current_version;

create function public.zp_keep_owner_document_version()
returns trigger language plpgsql set search_path = pg_catalog, public
as $$
begin
  if tg_op = 'DELETE' then
    raise exception 'ZIPPLE_OWNER_DOCUMENT_VERSION_IMMUTABLE' using errcode = '23514';
  end if;
  if row(new.kind,new.locale,new.version,new.title,new.content)
    is distinct from row(old.kind,old.locale,old.version,old.title,old.content) then
    raise exception 'ZIPPLE_OWNER_DOCUMENT_VERSION_IMMUTABLE' using errcode = '23514';
  end if;
  return new;
end;
$$;
revoke all on function public.zp_keep_owner_document_version() from public, anon, authenticated, service_role;
create trigger zp_keep_owner_document_version
  before update or delete on public.zp_owner_legal_documents
  for each row execute function public.zp_keep_owner_document_version();

create table public.zp_owner_legal_acceptances (
  request_id uuid not null references public.zp_owner_staging_requests(id),
  kind text not null,
  locale text not null,
  version text not null,
  accepted_at timestamptz not null default clock_timestamp(),
  primary key (request_id, kind),
  foreign key (kind, locale, version) references public.zp_owner_legal_documents(kind, locale, version)
);
alter table public.zp_owner_legal_documents enable row level security;
alter table public.zp_owner_legal_acceptances enable row level security;
revoke all on public.zp_owner_legal_documents, public.zp_owner_legal_acceptances from public, anon, authenticated, service_role;
grant select on public.zp_owner_legal_documents to service_role;
grant select, insert on public.zp_owner_legal_acceptances to service_role;

create function public.zp_owner_documents(p_locale text)
returns jsonb language sql stable security invoker set search_path = pg_catalog, public
as $$
  select case when count(*) = 2 then
    jsonb_agg(jsonb_build_object('kind', kind, 'version', version, 'title', title, 'content', content) order by kind) end
  from public.zp_owner_legal_documents
  where current_version and locale = p_locale
$$;

create function public.zp_owner_onboarding_identity(p_login_id text)
returns jsonb language sql stable security invoker set search_path = pg_catalog, public
as $$
  select jsonb_build_object(
    'request_id', r.id, 'auth_user_id', m.auth_user_id, 'auth_alias', m.auth_alias,
    'rotation_attempt', r.rotation_attempt,
    'state', case when r.completed_at is not null then 'complete'
      when r.rotation_attempt is not null then 'rotating' else 'staged' end
  )
  from public.zp_owner_staging_requests r
  join public.zp_members m on m.id = r.member_id and m.org_id = r.org_id
  where m.login_id = p_login_id and m.role_code = 'promoteur' and not m.reset_pending
$$;

create function public.zp_begin_owner_rotation(
  p_request_id uuid, p_auth_user_id uuid, p_attempt_id uuid
) returns boolean language plpgsql security invoker set search_path = pg_catalog, public
as $$
begin
  if p_attempt_id is null then
    raise exception 'ZIPPLE_OWNER_ONBOARDING_INVALID' using errcode = '22023';
  end if;
  update public.zp_owner_staging_requests r
  set rotation_attempt = p_attempt_id
  from public.zp_members m
  where r.id = p_request_id and m.id = r.member_id and m.org_id = r.org_id
    and m.auth_user_id = p_auth_user_id and m.role_code = 'promoteur'
    and not m.active and not m.reset_pending and r.rotation_attempt is null and r.completed_at is null;
  return found;
end;
$$;

create function public.zp_complete_owner_onboarding(
  p_request_id uuid, p_auth_user_id uuid, p_attempt_id uuid, p_locale text, p_acceptances jsonb
) returns boolean language plpgsql security invoker set search_path = pg_catalog, public
as $$
declare
  v_request public.zp_owner_staging_requests%rowtype;
  v_inserted integer;
begin
  -- The trusted adapter independently verifies a fresh password grant and the
  -- Auth app_metadata rotation marker before calling this service-only RPC.
  select r.* into v_request
  from public.zp_owner_staging_requests r
  join public.zp_members m on m.id = r.member_id and m.org_id = r.org_id
  where r.id = p_request_id and r.rotation_attempt = p_attempt_id
    and m.auth_user_id = p_auth_user_id and m.role_code = 'promoteur' and not m.reset_pending
  for update of r;
  if not found then
    raise exception 'ZIPPLE_OWNER_ONBOARDING_DENIED' using errcode = '42501';
  end if;

  if v_request.completed_at is not null then
    return true;
  end if;

  -- Capture the exact approved versions in the same statement as the insert.
  -- The foreign keys preserve the accepted version even when it stops being current.
  insert into public.zp_owner_legal_acceptances(request_id, kind, locale, version)
  select v_request.id, d.kind, d.locale, d.version
  from public.zp_owner_legal_documents d
  where d.current_version and d.locale = p_locale and d.version = p_acceptances->>d.kind
    and jsonb_typeof(p_acceptances) = 'object' and (p_acceptances - 'privacy' - 'terms') = '{}'::jsonb;
  get diagnostics v_inserted = row_count;
  if v_inserted <> 2 then
    raise exception 'ZIPPLE_OWNER_DOCUMENTS_NOT_CONFIRMED' using errcode = '22023';
  end if;

  update public.zp_organizations set active = true where id = v_request.org_id and not active;
  if not found then raise exception 'ZIPPLE_OWNER_ORG_STATE_CONFLICT'; end if;
  update public.zp_sites set active = true where id = v_request.site_id and org_id = v_request.org_id and not active;
  if not found then raise exception 'ZIPPLE_OWNER_SITE_STATE_CONFLICT'; end if;
  update public.zp_members
  set active = true, credential_epoch = credential_epoch + 1
  where id = v_request.member_id and org_id = v_request.org_id and not active and not reset_pending;
  if not found then raise exception 'ZIPPLE_OWNER_MEMBER_STATE_CONFLICT'; end if;
  update public.zp_sessions
  set revoked = true, refresh_hash = null
  where member_id = v_request.member_id and not revoked;
  update public.zp_owner_staging_requests set completed_at = clock_timestamp() where id = v_request.id;
  return true;
end;
$$;

revoke all on function public.zp_owner_documents(text),
  public.zp_owner_onboarding_identity(text),
  public.zp_begin_owner_rotation(uuid, uuid, uuid),
  public.zp_complete_owner_onboarding(uuid, uuid, uuid, text, jsonb) from public, anon, authenticated, service_role;
grant execute on function public.zp_owner_documents(text),
  public.zp_owner_onboarding_identity(text),
  public.zp_begin_owner_rotation(uuid, uuid, uuid),
  public.zp_complete_owner_onboarding(uuid, uuid, uuid, text, jsonb) to service_role;

do $$ begin
if (select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relname in ('zp_owner_staging_requests','zp_owner_legal_documents','zp_owner_legal_acceptances') and c.relrowsecurity)<>3 then raise exception 'ZIPPLE_RLS';end if;
if (select count(*) from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('zp_stage_owner','zp_owner_documents','zp_owner_onboarding_identity','zp_begin_owner_rotation','zp_complete_owner_onboarding') and not p.prosecdef and has_function_privilege('service_role',p.oid,'EXECUTE') and not has_function_privilege('authenticated',p.oid,'EXECUTE') and not has_function_privilege('anon',p.oid,'EXECUTE'))<>5 then raise exception 'ZIPPLE_RPC_ACL';end if;
if public.zp_owner_documents('fr') is not null or public.zp_owner_documents('en') is not null then raise exception 'ZIPPLE_UNEXPECTED_DOCUMENTS';end if;
end $$;