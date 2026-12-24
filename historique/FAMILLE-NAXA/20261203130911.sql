begin;
set local lock_timeout='5s';
set local statement_timeout='90s';
lock table public.cz_b1_affiliations,public.cz_b1_agents,public.cz_b1_audit,public.cz_b1_devices,public.cz_b1_groups,public.cz_b1_invites,public.cz_b1_join_requests,public.cz_b1_kyc,public.cz_b1_kyc_documents,public.cz_b1_mandates,public.cz_b1_memberships,public.cz_b1_organizer_requests,public.cz_b1_partners,public.cz_b1_profiles,public.cz_b1_rate,public.cz_b1_receipts,public.cz_b1_recovery,public.cz_b1_shares,public.cz_b1_support,public.cz_b1_support_messages in access exclusive mode;
do $empty_guard$
declare names text[]; t text; has_rows boolean;
begin
 select array_agg(c.relname::text order by c.relname) into names from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='r' and left(c.relname,3)='cz_';
 if names is distinct from array['cz_b1_affiliations','cz_b1_agents','cz_b1_audit','cz_b1_devices','cz_b1_groups','cz_b1_invites','cz_b1_join_requests','cz_b1_kyc','cz_b1_kyc_documents','cz_b1_mandates','cz_b1_memberships','cz_b1_organizer_requests','cz_b1_partners','cz_b1_profiles','cz_b1_rate','cz_b1_receipts','cz_b1_recovery','cz_b1_shares','cz_b1_support','cz_b1_support_messages']::text[] then raise exception 'COTIZ scope changed'; end if;
 foreach t in array names loop execute format('select exists(select 1 from public.%I)',t) into has_rows; if has_rows then raise exception 'COTIZ data appeared, stop'; end if; end loop;
 if exists(select 1 from storage.objects where left(bucket_id,6)='cotiz-') then raise exception 'COTIZ storage data appeared'; end if;
end $empty_guard$;
-- COTIZ deployment candidate, NOT applied to the hosted database.
-- Baseline: cotiz_b1_extension 20261129140036, after capacity/history 20261129143320.
-- Replay in the isolated restore lab before any hosted operation. Never run the full baseline again on production.

do $preflight$
declare cols text[]; begin
 select array_agg(column_name::text order by ordinal_position) into cols
 from information_schema.columns where table_schema='public' and table_name='cz_b1_kyc_documents';
 if cols is distinct from array['id','dossier_id','kind','object_key','created_at']::text[]
 or to_regprocedure('public.cz_b1_document_attach(uuid,uuid,uuid,text,text,uuid)') is null
 or to_regprocedure('public.cz_b1_document_attach(uuid,uuid,uuid,text,text,uuid,text,integer,text,uuid)') is not null
 or to_regprocedure('public.cz_b1_document_read(uuid,uuid,text,uuid,text,uuid)') is not null
 or to_regclass('public.cz_b1_invitation_links') is not null
 or not exists(select 1 from pg_constraint where conrelid='public.cz_b1_kyc_documents'::regclass and conname='cz_b1_kyc_documents_dossier_id_kind_key' and contype='u')
 or not exists(select 1 from pg_trigger where tgrelid='public.cz_b1_memberships'::regclass and tgname='cz_b1_capacity_guard' and tgenabled='O')
 then raise exception 'unexpected COTIZ hosted baseline; stop and inspect'; end if;
end $preflight$;
-- Legacy evidence is retained; null integrity metadata deliberately prevents its use until reviewed.
alter table public.cz_b1_kyc_documents
 add column retired_at timestamptz,
 add column replaces_id uuid references public.cz_b1_kyc_documents(id),
 add column upload_request uuid unique;
create unique index cz_b1_kyc_current_kind on public.cz_b1_kyc_documents(dossier_id,kind) where retired_at is null;
alter table public.cz_b1_kyc_documents drop constraint cz_b1_kyc_documents_dossier_id_kind_key;
alter table public.cz_b1_kyc_documents add column mime text check(mime in ('image/jpeg','image/png','application/pdf')), add column bytes int check(bytes between 1 and 5242880), add column sha256 text check(sha256 ~ '^[0-9a-f]{64}$'), add constraint cz_b1_kyc_integrity_metadata check((mime is null and bytes is null and sha256 is null) or (mime is not null and bytes is not null and sha256 is not null));
-- Preserve the existing capacity and suspended-history patch. Require the old body fragments exactly once.
do $patch$
declare f text; old text; replacement text; begin
 f:=pg_get_functiondef('public.cz_b1_extended(uuid,text,uuid,text,jsonb,uuid)'::regprocedure);
 old:=$old$ return jsonb_build_object('id',k.id,'state',k.state,'details',k.details,'reason',k.decision_reason,'documents',coalesce((select jsonb_agg(jsonb_build_object('id',d.id,'kind',d.kind)) from public.cz_b1_kyc_documents d where d.dossier_id=k.id),'[]'));$old$;
 replacement:=$new$ return jsonb_build_object('id',k.id,'state',k.state,'details',k.details,'reason',k.decision_reason,'documents',coalesce((select jsonb_agg(jsonb_build_object('id',d.id,'kind',d.kind)) from public.cz_b1_kyc_documents d where d.dossier_id=k.id and d.retired_at is null),'[]'));$new$;
 if (length(f)-length(replace(f,old,'')))/length(old)<>1 then raise exception 'unexpected KYC list body'; end if;
 f:=replace(f,old,replacement);
 old:=$old$ elsif p_action='kyc_submit' then if k.state not in ('draft','complement') or k.details->>'consent' is distinct from 'true' or (select count(*) from public.cz_b1_kyc_documents where dossier_id=k.id)<>4 or not u.phone_verified then raise exception 'incomplete'; end if;update public.cz_b1_kyc set state='submitted' where id=k.id;$old$;
 replacement:=$new$ elsif p_action='kyc_submit' then if k.state not in ('draft','complement') or k.details->>'consent' is distinct from 'true' or (select count(*) from public.cz_b1_kyc_documents where dossier_id=k.id and retired_at is null and sha256 is not null)<>4 or not u.phone_verified then raise exception 'incomplete'; end if;update public.cz_b1_kyc set state='submitted' where id=k.id;$new$;
 if (length(f)-length(replace(f,old,'')))/length(old)<>1 then raise exception 'unexpected KYC submit body'; end if;
 f:=replace(f,old,replacement);
 execute f;
end $patch$;
-- Retire the obsolete overload (RESTRICT; never CASCADE), avoiding an unverified old upload path.
drop function public.cz_b1_document_attach(uuid,uuid,uuid,text,text,uuid) restrict;
create function public.cz_b1_document_attach(p_actor uuid,p_session uuid,p_dossier uuid,p_kind text,p_key text,p_request uuid,p_mime text,p_bytes int,p_sha text,p_replaces uuid default null) returns void language plpgsql security invoker set search_path=pg_catalog,public as $$
declare k public.cz_b1_kyc%rowtype; previous public.cz_b1_kyc_documents%rowtype; new_id uuid;
begin
 if not public.cz_b1_session_valid(p_actor,p_session) then raise exception 'unauthorized'; end if;
 select * into k from public.cz_b1_kyc where id=p_dossier for update;
 if not found or k.member_id<>p_actor or k.state not in ('draft','complement') or p_key not like p_actor::text||'/'||p_dossier::text||'/%' then raise exception 'forbidden'; end if;
 if p_mime is null or p_bytes is null or p_sha is null then raise exception 'invalid metadata';end if;
 if p_replaces is not null then
  select * into previous from public.cz_b1_kyc_documents where id=p_replaces and dossier_id=k.id and kind=p_kind and retired_at is null for update;
  if not found then raise exception 'conflict';end if;
  update public.cz_b1_kyc_documents set retired_at=now() where id=previous.id;
 elsif exists(select 1 from public.cz_b1_kyc_documents where dossier_id=k.id and kind=p_kind and retired_at is null) then raise exception 'conflict';end if;
 insert into public.cz_b1_kyc_documents(dossier_id,kind,object_key,mime,bytes,sha256,replaces_id,upload_request) values(p_dossier,p_kind,p_key,p_mime,p_bytes,p_sha,p_replaces,p_request) returning id into new_id;
 insert into public.cz_b1_audit(actor,action,target,correlation) values(p_actor,case when p_replaces is null then 'kyc_document_attach' else 'kyc_document_replace' end,new_id,p_request);
end $$;
revoke all on function public.cz_b1_document_attach(uuid,uuid,uuid,text,text,uuid,text,int,text,uuid) from public,anon,authenticated;
grant execute on function public.cz_b1_document_attach(uuid,uuid,uuid,text,text,uuid,text,int,text,uuid) to service_role;
create function public.cz_b1_document_read(p_actor uuid,p_session uuid,p_aal text,p_document uuid,p_reason text,p_request uuid) returns jsonb language plpgsql security invoker set search_path=pg_catalog,public as $kyc_read$
declare k public.cz_b1_kyc%rowtype; d public.cz_b1_kyc_documents%rowtype; is_agent boolean;
begin
 if p_request is null or public.cz_b1_session_valid(p_actor,p_session) is not true then raise exception 'unauthorized';end if;
 select * into d from public.cz_b1_kyc_documents where id=p_document;
 if not found or d.retired_at is not null or d.sha256 is null or d.mime is null or d.bytes is null then raise exception 'forbidden';end if;
 select * into k from public.cz_b1_kyc where id=d.dossier_id;
 if not found then raise exception 'forbidden';end if;
 is_agent=p_aal='aal2' and exists(select 1 from public.cz_b1_agents where id=p_actor and role='kyc' and active);
 if k.member_id is distinct from p_actor and (is_agent is not true or k.state='draft' or length(trim(coalesce(p_reason,''))) not between 3 and 250) then raise exception 'forbidden';end if;
 insert into public.cz_b1_audit(actor,action,target,reason,correlation) values(p_actor,'kyc_document_read',d.id,case when k.member_id<>p_actor then trim(p_reason) else null end,p_request);
 return jsonb_build_object('key',d.object_key,'mime',d.mime,'bytes',d.bytes,'sha256',d.sha256);
end $kyc_read$;
revoke all on function public.cz_b1_document_read(uuid,uuid,text,uuid,text,uuid) from public,anon,authenticated;
grant execute on function public.cz_b1_document_read(uuid,uuid,text,uuid,text,uuid) to service_role;


-- Candidate migration only. Apply to isolated laboratory; hosted application needs separate authorization.

create table public.cz_b1_invitation_links(
 id uuid primary key default gen_random_uuid(), group_id uuid not null references public.cz_b1_groups(id),
 issuer uuid not null references public.cz_b1_profiles(id), token_hash text not null unique check(token_hash ~ '^[0-9a-f]{64}$'),
 version int not null, expires_at timestamptz not null, created_at timestamptz not null default now(),
 revoked_at timestamptz, accepted_by uuid references public.cz_b1_profiles(id), accepted_at timestamptz,
 check ((accepted_by is null)=(accepted_at is null)));
alter table public.cz_b1_invitation_links enable row level security;
revoke all on public.cz_b1_invitation_links from public,anon,authenticated;
grant select,insert,update on public.cz_b1_invitation_links to service_role;
create index cz_b1_invitation_links_group_idx on public.cz_b1_invitation_links(group_id,expires_at);
create function public.cz_b1_invitation_link(p_actor uuid,p_session uuid,p_action text,p_payload jsonb,p_request uuid) returns jsonb
language plpgsql security invoker set search_path=pg_catalog,public as $$
declare u public.cz_b1_profiles%rowtype; g public.cz_b1_groups%rowtype; l public.cz_b1_invitation_links%rowtype; old public.cz_b1_receipts%rowtype; outj jsonb; gid uuid; tid uuid; digest text; expiry timestamptz;
begin
 if p_actor is null or p_request is null or not public.cz_b1_session_valid(p_actor,p_session) then raise exception 'unauthorized'; end if;
 select * into u from public.cz_b1_profiles where id=p_actor;
 if not found then raise exception 'forbidden'; end if;
 if p_action='invite_link_list' then
  gid=(p_payload->>'group_id')::uuid;
  if not u.verified or not u.organizer or not exists(select 1 from public.cz_b1_groups where id=gid and creator=p_actor) then raise exception 'forbidden'; end if;
  return coalesce((select jsonb_agg(jsonb_build_object('id',id,'version',version,'expires_at',expires_at,'revoked_at',revoked_at,'accepted_at',accepted_at) order by created_at desc) from public.cz_b1_invitation_links where group_id=gid),'[]'::jsonb);
 end if;
 if p_action='invite_link_resolve' then
  digest=p_payload->>'hash';
  if digest is null or digest !~ '^[0-9a-f]{64}$' then raise exception 'unavailable'; end if;
  select * into l from public.cz_b1_invitation_links where token_hash=digest and revoked_at is null and accepted_at is null and expires_at>now();
  if not found then raise exception 'unavailable'; end if;
  select * into g from public.cz_b1_groups where id=l.group_id and state='active' and creator=l.issuer and version=l.version;
  if not found or not exists(select 1 from public.cz_b1_profiles where id=l.issuer and verified and organizer) then raise exception 'unavailable'; end if;
  if not u.verified then return jsonb_build_object('state','verification_required'); end if;
  return jsonb_build_object('state','available','group_name',g.dossier->>'name','rules',g.dossier->>'rules','version',g.version,'expires_at',l.expires_at);
 end if;
 perform pg_advisory_xact_lock(hashtextextended(p_actor::text,0));
 select * into old from public.cz_b1_receipts where actor=p_actor and request_id=p_request;
 if found then if old.action<>p_action or old.payload<>p_payload then raise exception 'conflict'; end if; return old.result; end if;
 if not u.verified then raise exception 'forbidden'; end if;
 case p_action
 when 'invite_link_create' then
  if not u.organizer then raise exception 'forbidden'; end if;
  gid=(p_payload->>'group_id')::uuid;digest=p_payload->>'hash';expiry=(p_payload->>'expires_at')::timestamptz;
  if digest is null or digest !~ '^[0-9a-f]{64}$' or expiry is null or expiry<=now() or expiry>now()+interval '24 hours' then raise exception 'invalid'; end if;
  select * into g from public.cz_b1_groups where id=gid and creator=p_actor and state='active' for update;
  if not found then raise exception 'forbidden'; end if;
  insert into public.cz_b1_invitation_links(group_id,issuer,token_hash,version,expires_at) values(gid,p_actor,digest,g.version,expiry) returning id into tid;
 when 'invite_link_accept' then
  digest=p_payload->>'hash';if digest is null or digest !~ '^[0-9a-f]{64}$' then raise exception 'unavailable'; end if;
  select * into l from public.cz_b1_invitation_links where token_hash=digest for update;
  if not found or l.revoked_at is not null or l.accepted_at is not null or l.expires_at<=now() then raise exception 'unavailable'; end if;
  select * into g from public.cz_b1_groups where id=l.group_id and state='active' and creator=l.issuer and version=l.version for update;
  if not found or not exists(select 1 from public.cz_b1_profiles where id=l.issuer and verified and organizer) or p_payload->>'accept_rules' is distinct from 'true' or (p_payload->>'version')::int is distinct from l.version then raise exception 'forbidden'; end if;
  if exists(select 1 from public.cz_b1_memberships where group_id=g.id and member_id=p_actor and active) then raise exception 'already member'; end if;
  insert into public.cz_b1_memberships values(g.id,p_actor,true) on conflict(group_id,member_id) do update set active=true;
  update public.cz_b1_invitation_links set accepted_by=p_actor,accepted_at=now() where id=l.id returning id into tid;
 when 'invite_link_revoke' then
  if not u.organizer then raise exception 'forbidden'; end if;
  update public.cz_b1_invitation_links set revoked_at=now() where id=(p_payload->>'id')::uuid and issuer=p_actor and revoked_at is null and accepted_at is null returning id into tid;
 else raise exception 'forbidden'; end case;
 if tid is null then raise exception 'forbidden'; end if;
 outj=jsonb_build_object('id',tid,'state','acknowledged');
 insert into public.cz_b1_audit(actor,action,target,correlation) values(p_actor,p_action,tid,p_request);
 insert into public.cz_b1_receipts values(p_actor,p_request,p_action,p_payload,outj);
 return outj;
end $$;
revoke all on function public.cz_b1_invitation_link(uuid,uuid,text,jsonb,uuid) from public,anon,authenticated;
grant execute on function public.cz_b1_invitation_link(uuid,uuid,text,jsonb,uuid) to service_role;


-- Candidate only; no hosted migration without separate authorization.

-- Verification must not survive the loss of proof of phone ownership.
alter table public.cz_b1_profiles add constraint cz_b1_verified_requires_phone check (not verified or phone_verified);
alter table public.cz_b1_profiles add constraint cz_b1_organizer_requires_verified check (not organizer or verified);
create function cotiz_b1_private.guard_mandate() returns trigger language plpgsql security invoker set search_path=pg_catalog as $$
declare current_state text;
begin
 if new.state not in ('pending','accepted') then return new; end if;
 if tg_op='UPDATE' then
  if new.group_id<>old.group_id or new.member_id<>old.member_id or new.role<>old.role or new.expires_at is distinct from old.expires_at then raise exception 'forbidden'; end if;
  if old.state=new.state then return new; end if;
  if old.state<>'pending' or new.state<>'accepted' then raise exception 'forbidden';end if;
 end if;
 -- Serialize offers/acceptances, without altering dossier version. Expired mandates remain historical.
 update public.cz_b1_groups set version=version where id=new.group_id returning state into current_state;
 if not found or current_state<>'active' or not exists(select 1 from public.cz_b1_memberships m join public.cz_b1_profiles p on p.id=m.member_id where m.group_id=new.group_id and m.member_id=new.member_id and m.active and p.verified and p.phone_verified) then raise exception 'forbidden'; end if;
 if new.expires_at is not null and new.expires_at<=now() then raise exception 'forbidden';end if;
 if exists(select 1 from public.cz_b1_mandates m where m.group_id=new.group_id and m.member_id=new.member_id and m.role=new.role and m.id<>new.id and (m.expires_at is null or m.expires_at>now()) and (m.state='accepted' or (new.state='pending' and m.state='pending'))) then raise exception 'conflict';end if;
 return new;
end $$;
revoke all on function cotiz_b1_private.guard_mandate() from public,anon,authenticated;
grant execute on function cotiz_b1_private.guard_mandate() to service_role;
create trigger cz_b1_mandate_guard before insert or update on public.cz_b1_mandates for each row execute function cotiz_b1_private.guard_mandate();
-- Scope the management register to the organizer and the current group.
do $patch$ declare f text; n text; begin
 f:=pg_get_functiondef('public.cz_b1_action(uuid,text,text,jsonb,uuid)'::regprocedure);
 n:=$s$'mandates',coalesce($s$;
 if strpos(f,n)=0 then raise exception 'unexpected mandate response';end if;
 f:=replace(f,n,$s$'managed_mandates',coalesce((select jsonb_agg(jsonb_build_object('id',mm.id,'group_id',mm.group_id,'member_id',mm.member_id,'role',mm.role,'state',mm.state,'expires_at',mm.expires_at,'effective',mm.state='accepted' and (mm.expires_at is null or mm.expires_at>now()) and exists(select 1 from public.cz_b1_memberships m2 where m2.group_id=mm.group_id and m2.member_id=mm.member_id and m2.active)) order by mm.id) from public.cz_b1_mandates mm join public.cz_b1_groups gg on gg.id=mm.group_id where gg.creator=p_actor and gg.state='active' and u.verified and u.organizer),'[]'::jsonb),
 'mandates',coalesce($s$);
 execute f;
end $patch$;


do $postcheck$
begin
 if (select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='r' and left(c.relname,6)='cz_b1_' and c.relrowsecurity)=21
 and (select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='r' and left(c.relname,6)='cz_b1_')=21
 and not exists(select 1 from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='r' and left(c.relname,6)='cz_b1_' and (has_table_privilege('anon',c.oid,'SELECT,INSERT,UPDATE,DELETE') or has_table_privilege('authenticated',c.oid,'SELECT,INSERT,UPDATE,DELETE')))
 and not exists(select 1 from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and left(p.proname,6)='cz_b1_' and (has_function_privilege('anon',p.oid,'EXECUTE') or has_function_privilege('authenticated',p.oid,'EXECUTE')))
 and to_regprocedure('public.cz_b1_document_attach(uuid,uuid,uuid,text,text,uuid)') is null
 and to_regprocedure('public.cz_b1_document_attach(uuid,uuid,uuid,text,text,uuid,text,integer,text,uuid)') is not null
 and to_regprocedure('public.cz_b1_document_read(uuid,uuid,text,uuid,text,uuid)') is not null
 and to_regprocedure('public.cz_b1_invitation_link(uuid,uuid,text,jsonb,uuid)') is not null
 then null; else raise exception 'COTIZ B1 postcheck failed'; end if;
end $postcheck$;
notify pgrst,'reload schema';
commit;