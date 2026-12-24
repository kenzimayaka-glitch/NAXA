begin;
create table tv_internal.signal (
 room uuid not null, viewer uuid not null,
 offer text not null check(octet_length(offer) between 1 and 65536),
 answer text check(octet_length(answer) between 1 and 65536),
 ticket uuid not null default gen_random_uuid(),
 primary key(room,viewer),
 foreign key(room,viewer) references public.tv_stage(room,viewer) on delete cascade
);
create function tv_internal.clear_connection() returns trigger language plpgsql security definer set search_path='' as $$
begin
 delete from tv_internal.signal where room=old.room and viewer=old.viewer;
 return new;
end $$;
create trigger clear_rtc after update on public.tv_stage for each row when(new.state<>'live')
 execute function tv_internal.clear_connection();
create function public.tv_signal(p_room uuid,p_guest uuid,p_action text,p_data text default null,p_ticket uuid default null)
returns jsonb language plpgsql security definer set search_path='' as $$
declare result jsonb;
begin
 if p_action in ('offer','response','leave') then
  if auth.uid() is null or auth.uid()<>p_guest then raise insufficient_privilege;end if;
 elsif p_action in ('read','answer') then perform tv_internal.check_operator();
 else raise exception 'unknown';end if;
 perform 1 from public.tv_catalog where id=p_room and stage_open and published and worldwide_family_free and now()>=valid_from and now()<valid_until for share;
 if not found then raise insufficient_privilege;end if;
 perform 1 from public.tv_stage where room=p_room and viewer=p_guest and state='live' and confirmed for share;
 if not found then raise insufficient_privilege;end if;
 case p_action
 when 'offer' then
  insert into tv_internal.signal(room,viewer,offer) values(p_room,p_guest,p_data)
  on conflict(room,viewer) do update set offer=excluded.offer,answer=null,ticket=excluded.ticket;
 when 'answer' then
  update tv_internal.signal set answer=p_data where room=p_room and viewer=p_guest and ticket=p_ticket and answer is null;
  if not found then raise exception 'stale';end if;
 when 'leave' then
  delete from tv_internal.signal where room=p_room and viewer=p_guest and ticket=p_ticket;
 else null;
 end case;
 select jsonb_build_object('ticket',ticket,'sdp',case when p_action='read' then offer else answer end) into result
 from tv_internal.signal where room=p_room and viewer=p_guest;
 return result;
end $$;
revoke all on function public.tv_signal(uuid,uuid,text,text,uuid) from public,anon,service_role;
grant execute on function public.tv_signal(uuid,uuid,text,text,uuid) to authenticated;
commit;