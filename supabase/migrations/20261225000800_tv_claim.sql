begin;
create or replace function tv_internal.claim_recording() returns uuid language plpgsql set search_path='' as $$
declare selected uuid;
begin
 select s.id into selected from public.tv_schedule s
 join public.tv_catalog c on s.channel=c.id join tv_internal.licenses l on l.programme=c.id
 where s.recordable and l.recording and c.published and s.published and s.starts_at<=now() and now()<s.ends_at
 and s.starts_at>=c.valid_from and s.ends_at<=c.valid_until
 and exists(select from public.tv_agenda a where a.event=s.id and a.kind='record' and a.status='scheduled')
 and not exists(select from public.tv_agenda a join public.tv_schedule other on a.event=other.id where other.channel=s.channel and a.status='recording')
 order by s.starts_at,s.id limit 1 for update of s,c skip locked;
 if selected is not null then
  update public.tv_agenda set status='recording' where event=selected and kind='record' and status='scheduled';
  if not found then return null;end if;
 end if;
 return selected;
end $$;
commit;