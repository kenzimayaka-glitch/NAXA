begin;
create table tv_internal.licenses (
 programme uuid primary key references public.tv_catalog(id) on delete cascade,
 source_url text not null check(source_url like 'https://%'),
 kind text not null check(kind in ('tv','radio','replay')),
 reference text not null check(length(trim(reference))>0),
 proof_sha256 text not null check(proof_sha256 ~ '^[0-9a-f]{64}$'),
 reviewed_by uuid not null references auth.users(id),
 begins timestamptz not null, expires timestamptz not null check(expires>begins),
 family_worldwide boolean not null default false,
 offline_hash text check(offline_hash is null or (offline_hash ~ '^[0-9a-f]{64}
);
revoke all on tv_internal.licenses from public,anon,authenticated,service_role;
create function tv_internal.enforce_license() returns trigger language plpgsql security definer set search_path='' as $$
begin
 if new.published then
  perform 1 from tv_internal.licenses l where l.programme=new.id and l.source_url=new.url
   and l.kind=new.kind and l.reference=new.rights_reference and l.family_worldwide
   and l.begins<=new.valid_from and l.expires>=new.valid_until
   and (new.offline_sha256 is null or new.offline_sha256=l.offline_hash)
   for share;
  if not found or not new.worldwide_family_free then raise exception 'license mismatch';end if;
 end if;
 if not new.published then new.stage_open=false;end if;
 return new;
end $$;
create function tv_internal.withdraw_license() returns trigger language plpgsql security definer set search_path='' as $$
begin
 update public.tv_catalog set published=false where id=old.programme;
 return old;
end $$;
create function tv_internal.close_room() returns trigger language plpgsql security definer set search_path='' as $$
begin
 delete from public.tv_stage where room=new.id;
 return new;
end $$;
create trigger close_room after update on public.tv_catalog for each row when(not new.stage_open) execute function tv_internal.close_room();
create trigger withdraw_license after update or delete on tv_internal.licenses for each row execute function tv_internal.withdraw_license();
create trigger enforce_license before insert or update on public.tv_catalog for each row execute function tv_internal.enforce_license();
-- Unreviewed entries remain as drafts until a matching proof is registered.
update public.tv_catalog set published=false where published;
commit; and kind='replay'))
);
revoke all on tv_internal.licenses from public,anon,authenticated,service_role;
create function tv_internal.enforce_license() returns trigger language plpgsql security definer set search_path='' as $$
begin
 if new.published then
  perform 1 from tv_internal.licenses l where l.programme=new.id and l.source_url=new.url
   and l.kind=new.kind and l.reference=new.rights_reference and l.family_worldwide
   and l.begins<=new.valid_from and l.expires>=new.valid_until
   and (new.offline_sha256 is null or new.offline_sha256=l.offline_hash)
   for share;
  if not found or not new.worldwide_family_free then raise exception 'license mismatch';end if;
 end if;
 if not new.published then new.stage_open=false;end if;
 return new;
end $$;
create function tv_internal.withdraw_license() returns trigger language plpgsql security definer set search_path='' as $$
begin
 update public.tv_catalog set published=false where id=old.programme;
 return old;
end $$;
create function tv_internal.close_room() returns trigger language plpgsql security definer set search_path='' as $$
begin
 delete from public.tv_stage where room=new.id;
 return new;
end $$;
create trigger close_room after update on public.tv_catalog for each row when(not new.stage_open) execute function tv_internal.close_room();
create trigger withdraw_license after update or delete on tv_internal.licenses for each row execute function tv_internal.withdraw_license();
create trigger enforce_license before insert or update on public.tv_catalog for each row execute function tv_internal.enforce_license();
-- Unreviewed entries remain as drafts until a matching proof is registered.
update public.tv_catalog set published=false where published;
commit;