begin;
alter table tv_internal.licenses add column recording boolean not null default false;
alter table public.tv_schedule add column recordable boolean not null default false;
grant select(id,recordable) on public.tv_schedule to authenticated;
create table public.tv_agenda (
 viewer uuid not null default auth.uid() references auth.users(id) on delete cascade,
 event uuid not null references public.tv_schedule(id) on delete cascade,
 kind text not null check(kind in ('reminder','record')),
 title text not null,
 starts_at timestamptz not null,
 ends_at timestamptz not null,
 status text not null default 'scheduled' check(status in ('scheduled','recording','ready','failed','withdrawn')),
 replay uuid references public.tv_catalog(id) on delete set null,
 primary key(viewer,event,kind)
);
alter table public.tv_agenda enable row level security;
revoke all on public.tv_agenda from public,anon,authenticated,service_role;
grant select,delete,insert(event,kind) on public.tv_agenda to authenticated;
create policy own_agenda on public.tv_agenda for all to authenticated using(viewer=auth.uid()) with check(viewer=auth.uid());
create function tv_internal.plan_item() returns trigger language plpgsql security definer set search_path='' as $$
declare slot public.tv_schedule;
begin
 select s.* into slot from public.tv_schedule s join public.tv_catalog c on s.channel=c.id
 join tv_internal.licenses l on l.programme=c.id
 where s.id=new.event and s.published and c.published and c.worldwide_family_free
 and s.starts_at>now() and c.valid_from<=now() and s.ends_at<=c.valid_until
 and (new.kind='reminder' or (s.recordable and l.recording))
 for share of s,c,l;
 if not found then raise insufficient_privilege using message='programme unavailable';end if;
 new.title=slot.title;new.starts_at=slot.starts_at;new.ends_at=slot.ends_at;
 return new;
end $$;
create trigger plan_item before insert on public.tv_agenda for each row execute function tv_internal.plan_item();
create function tv_internal.update_agenda() returns trigger language plpgsql security definer set search_path='' as $$
begin
 update public.tv_agenda set title=new.title,starts_at=new.starts_at,ends_at=new.ends_at,
 status=case when new.published and new.channel=old.channel and (kind='reminder' or new.recordable) and status='scheduled' and new.starts_at>now() then 'scheduled' else 'withdrawn' end,
 replay=null where event=new.id;
 return new;
end $$;
create trigger update_agenda after update of starts_at,ends_at,title,published,channel,recordable on public.tv_schedule for each row execute function tv_internal.update_agenda();
create function tv_internal.stop_agenda() returns trigger language plpgsql security definer set search_path='' as $$
begin
 update public.tv_agenda set status='withdrawn',replay=null where replay=new.id or event in(select id from public.tv_schedule where channel=new.id);
 return new;
end $$;
create trigger stop_agenda after update on public.tv_catalog for each row when(not new.published) execute function tv_internal.stop_agenda();
create function tv_internal.claim_recording() returns uuid language plpgsql set search_path='' as $$
declare selected uuid;
begin
 select s.id into selected from public.tv_schedule s join public.tv_catalog c on s.channel=c.id
 join tv_internal.licenses l on l.programme=c.id
 where s.recordable and l.recording and c.published and s.published and s.starts_at<=now() and now()<s.ends_at
 and s.starts_at>=c.valid_from and s.ends_at<=c.valid_until
 and exists(select from public.tv_agenda a where a.event=s.id and a.kind='record' and a.status='scheduled')
 order by s.starts_at limit 1 for update of s skip locked;
 if selected is not null then
  update public.tv_agenda set status='recording' where event=selected and kind='record' and status='scheduled';
 end if;
 return selected;
end $$;
create function tv_internal.finish_recording(slot uuid,asset uuid) returns void language plpgsql set search_path='' as $$
begin
 if asset is not null and not exists(select from public.tv_catalog where id=asset and published and kind='replay' and now()>=valid_from and now()<valid_until)
 then raise exception 'invalid replay';end if;
 update public.tv_agenda set status=case when asset is null then 'failed' else 'ready' end,replay=asset
 where event=slot and kind='record' and status='recording' and (asset is null or ends_at<=now());
 if not found then raise exception 'not recording';end if;
end $$;
revoke all on function tv_internal.claim_recording(),tv_internal.finish_recording(uuid,uuid) from public,anon,authenticated;
commit;