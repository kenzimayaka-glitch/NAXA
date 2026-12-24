begin;
alter table public.tv_agenda drop constraint tv_agenda_status_check;
alter table public.tv_agenda add constraint tv_agenda_status_check check(status in ('scheduled','recording','review','ready','failed','withdrawn'));
create table tv_internal.captures(
 event uuid primary key references public.tv_schedule(id) on delete cascade,
 checksum text not null check(checksum ~ '^[a-f0-9]{64}$'),
 bytes bigint not null check(bytes>0),
 captured_at timestamptz not null default now()
);
revoke all on tv_internal.captures from public,anon,authenticated,service_role;
create function tv_internal.seal_capture(slot uuid,digest text,weight bigint) returns void language plpgsql set search_path='' as $$
begin
 perform 1 from public.tv_schedule s join public.tv_catalog c on c.id=s.channel join tv_internal.licenses l on l.programme=c.id
 where s.id=slot and s.ends_at<=clock_timestamp() and s.published and s.recordable and c.published and l.recording and s.ends_at<=c.valid_until for share of s,c,l;
 if not found then raise exception 'not authorized';end if;
 update public.tv_agenda set status='review' where event=slot and kind='record' and status='recording';
 if not found then raise exception 'no request';end if;
 insert into tv_internal.captures(event,checksum,bytes) values(slot,digest,weight);
end $$;
create or replace function tv_internal.finish_recording(slot uuid,asset uuid) returns void language plpgsql set search_path='' as $$
begin
 if asset is not null and not exists(select from public.tv_catalog c join tv_internal.captures f on f.event=slot and f.checksum=c.offline_sha256 and f.bytes=c.offline_bytes where c.id=asset and c.published and c.kind='replay' and now()>=c.valid_from and now()<c.valid_until)
 then raise exception 'replay proof missing';end if;
 update public.tv_agenda set status=case when asset is null then 'failed' else 'ready' end,replay=asset
 where event=slot and kind='record' and (status='review' or (status='recording' and asset is null));
 if not found then raise exception 'invalid transition';end if;
end $$;
revoke all on function tv_internal.seal_capture(uuid,text,bigint) from public,anon,authenticated,service_role;
commit;