begin;
create schema if not exists tv_internal;
revoke all on schema tv_internal from public,anon,authenticated,service_role;
create table tv_internal.regisseur (
 singleton boolean primary key default true check(singleton),
 account uuid unique not null references auth.users(id) on delete cascade
);
create table tv_internal.journal (
 id bigint generated always as identity primary key,
 at_time timestamptz not null default clock_timestamp(),
 actor uuid not null, room uuid not null, guest uuid, command text not null
);
alter table public.tv_stage add column invited boolean not null default false,
 add column confirmed boolean not null default false,
 add column muted boolean not null default true,
 add column video boolean not null default false;
alter table public.tv_catalog add column stage_open boolean not null default false;
revoke all on public.tv_stage from service_role;
revoke update(state,seat) on public.tv_stage from service_role;
revoke insert,update on public.tv_catalog from service_role;
grant insert(id,name,kind,url,valid_from,valid_until,rights_reference,worldwide_family_free,published),update(name,kind,url,valid_from,valid_until,rights_reference,worldwide_family_free,published) on public.tv_catalog to service_role;
grant select(stage_open,valid_from) on public.tv_catalog to authenticated;
drop policy own_request on public.tv_stage;
create policy own_request on public.tv_stage for insert to authenticated
with check(viewer=auth.uid() and exists(select 1 from public.tv_catalog where id=room and kind='tv' and stage_open));
create function tv_internal.check_operator() returns void
language plpgsql set search_path='' as $$
begin
 perform 1 from tv_internal.regisseur where account=auth.uid() for share;
 if not found then raise insufficient_privilege using message='Régisseur requis'; end if;
end $$;
create function public.tv_console() returns jsonb language plpgsql security definer set search_path='' as $$
begin
 perform tv_internal.check_operator();
 return coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'name',c.name,'active',c.stage_open,
 'guests',coalesce((select jsonb_agg(to_jsonb(s) order by s.seat nulls last,s.requested_at) from public.tv_stage s where s.room=c.id and s.state<>'closed'),'[]'::jsonb)) order by c.name)
 from public.tv_catalog c where c.kind='tv' and c.published and c.worldwide_family_free and now()>=c.valid_from and now()<c.valid_until),'[]'::jsonb);
end $$;
create function public.tv_confirm(p_room uuid,p_video boolean) returns void language plpgsql security definer set search_path='' as $$
begin
 perform 1 from public.tv_catalog where id=p_room and stage_open and published and worldwide_family_free and now()>=valid_from and now()<valid_until for share;
 if not found then raise exception 'unavailable'; end if;
 update public.tv_stage set confirmed=true, video=p_video where room=p_room and viewer=auth.uid() and state='waiting' and invited;
 if not found then raise exception 'invitation required'; end if;
 insert into tv_internal.journal(actor,room,guest,command) values(auth.uid(),p_room,auth.uid(),case when p_video then 'confirm_video' else 'confirm_audio' end);
end $$;
create function public.tv_direct(p_room uuid,p_command text,p_guest uuid default null) returns void language plpgsql security definer set search_path='' as $$
declare c public.tv_catalog; free_seat smallint;
begin
 perform tv_internal.check_operator();
 select * into strict c from public.tv_catalog where id=p_room and kind='tv' for update;
 if p_command='stop' then
  update public.tv_catalog set stage_open=false where id=p_room;
  delete from public.tv_stage where room=p_room;
 elsif not(c.published and c.worldwide_family_free and now()>=c.valid_from and now()<c.valid_until) then raise exception 'unavailable';
 elsif p_command='open' then
  update public.tv_catalog set stage_open=true where id=p_room;
 elsif not c.stage_open then raise exception 'closed';
 else
  case p_command
  when 'invite' then
   update public.tv_stage set invited=true where room=p_room and viewer=p_guest and state='waiting' and not invited;
  when 'admit' then
   select min(i) into free_seat from generate_series(1,3) i where not exists(select from public.tv_stage where room=p_room and seat=i);
   if free_seat is null then raise exception 'full'; end if;
   update public.tv_stage set seat=free_seat,state='live',muted=false where room=p_room and viewer=p_guest and state='waiting' and invited and confirmed;
  when 'mute' then
   update public.tv_stage set muted=true where room=p_room and viewer=p_guest and state='live';
  when 'return' then
   update public.tv_stage set state='waiting',seat=null,muted=true,video=false,invited=false,confirmed=false where room=p_room and viewer=p_guest and state='live';
  when 'remove' then
   delete from public.tv_stage where room=p_room and viewer=p_guest;
  else raise exception 'invalid command';
  end case;
  if not found then raise exception 'invalid transition'; end if;
 end if;
 insert into tv_internal.journal(actor,room,guest,command) values(auth.uid(),p_room,p_guest,p_command);
end $$;
revoke all on function public.tv_console(),public.tv_direct(uuid,text,uuid),public.tv_confirm(uuid,boolean) from public,anon,service_role;
grant execute on function public.tv_console(),public.tv_direct(uuid,text,uuid),public.tv_confirm(uuid,boolean) to authenticated;
create function tv_internal.guard_request() returns trigger language plpgsql security definer set search_path='' as $$
begin
 perform 1 from public.tv_catalog where id=new.room and stage_open and kind='tv' and published and worldwide_family_free and now()>=valid_from and now()<valid_until for share;
 if not found then raise exception 'closed'; end if;
 return new;
end $$;
create trigger guard_request before insert on public.tv_stage for each row execute function tv_internal.guard_request();
create table public.tv_schedule(
 id uuid primary key default gen_random_uuid(),
 channel uuid not null references public.tv_catalog(id) on delete cascade,
 title text not null check(length(trim(title))>0),
 starts_at timestamptz not null,
 ends_at timestamptz not null check(ends_at>starts_at),
 published boolean not null default false
);
create index tv_schedule_window on public.tv_schedule(channel,starts_at,ends_at);
alter table public.tv_schedule enable row level security;
revoke all on public.tv_schedule from public,anon,authenticated;
grant select(channel,title,starts_at,ends_at) on public.tv_schedule to authenticated;
create policy tv_schedule_view on public.tv_schedule for select to authenticated using(
 published and ends_at>now() and exists(select from public.tv_catalog c where c.id=channel and c.kind in ('tv','radio') and starts_at>=c.valid_from and ends_at<=c.valid_until)
);
commit;