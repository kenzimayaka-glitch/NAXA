begin;
alter table public.tv_catalog add column offline_bytes bigint,
 add column offline_sha256 text,
 add constraint replay_offline_license check(
 (offline_bytes is null and offline_sha256 is null) or
 (kind='replay' and offline_bytes is not null and offline_bytes>0 and offline_sha256 is not null and offline_sha256 ~ '^[0-9a-f]{64}$'));
grant select(offline_bytes,offline_sha256) on public.tv_catalog to authenticated;
create table public.tv_releases(
 version_code integer primary key check(version_code>0),
 version_name text not null check(length(trim(version_name))>0),
 apk_bytes bigint not null check(apk_bytes>0),
 sha256 text not null check(sha256 ~ '^[0-9a-f]{64}$'),
 apk_url text not null check(apk_url like 'https://%'),
 notes jsonb not null,
 published_at timestamptz,
 withdrawn_at timestamptz,
 check(jsonb_typeof(notes)='object' and notes ?& array['fr','en','ar'])
);
create function tv_internal.validate_notes() returns trigger language plpgsql set search_path='' as $$
declare lang text; section text;
begin
 foreach lang in array array['fr','en','ar'] loop
 foreach section in array array['new','improved','fixed'] loop
 if jsonb_typeof(new.notes->lang->section) is distinct from 'string' or length(trim(new.notes->lang->>section))=0 then raise exception 'incomplete release';end if;
 end loop;
 end loop;
 return new;
end $$;
create trigger validate_notes before insert or update on public.tv_releases for each row execute function tv_internal.validate_notes();
alter table public.tv_releases enable row level security;
revoke all on public.tv_releases from public,anon,authenticated;
grant select on public.tv_releases to authenticated;
create policy release_read on public.tv_releases for select to authenticated using(published_at<=now() and withdrawn_at is null);
commit;