-- First install only. Includes the first fourteen standalone migrations.
create schema naxa_tv;
create schema tv_internal;
revoke all on schema naxa_tv,tv_internal from public,anon,authenticated,service_role;
grant usage on schema naxa_tv to authenticated;
create table tv_internal.memberships(
 account uuid primary key references auth.users(id) on delete cascade,
 enabled boolean not null default true,
 granted_at timestamptz not null default now()
);
create function naxa_tv.is_member() returns boolean language sql stable security definer set search_path='' as $$
 select exists(select 1 from tv_internal.memberships where account=auth.uid() and enabled)
$$;
revoke all on function naxa_tv.is_member() from public,anon,service_role;
grant execute on function naxa_tv.is_member() to authenticated;
create table naxa_tv.tv_catalog (
 id uuid primary key default gen_random_uuid(),
 name text not null check (length(trim(name))>0),
 kind text not null check(kind in ('tv','radio','replay')),
 url text not null check(url like 'https://%'),
 valid_from timestamptz not null,
 valid_until timestamptz not null check(valid_until>valid_from),
 rights_reference text not null check(length(trim(rights_reference))>0),
 worldwide_family_free boolean not null default false,
 published boolean not null default false
);
alter table naxa_tv.tv_catalog enable row level security;
revoke all on naxa_tv.tv_catalog from public, anon, authenticated;
grant select(name,kind,url,valid_until) on naxa_tv.tv_catalog to authenticated;
create policy tv_public_family on naxa_tv.tv_catalog for select to authenticated
using (published and worldwide_family_free and now() >= valid_from and now()<valid_until);
create table naxa_tv.tv_stage (
 room uuid not null references naxa_tv.tv_catalog(id) on delete cascade,
 viewer uuid not null default auth.uid(),
 state text not null default 'waiting' check(state in ('waiting','live','closed')),
 seat smallint check(seat between 1 and 3),
 requested_at timestamptz not null default now(),
 primary key(room,viewer),
 unique(room,seat),
 check((state='live')=(seat is not null))
);
alter table naxa_tv.tv_stage enable row level security;
revoke all on naxa_tv.tv_stage from public,anon,authenticated;
grant select,delete,insert(room) on naxa_tv.tv_stage to authenticated;
grant select(id) on naxa_tv.tv_catalog to authenticated;
create policy own_request on naxa_tv.tv_stage for insert to authenticated
with check(viewer=auth.uid() and exists(select 1 from naxa_tv.tv_catalog where id=room and kind='tv'));
create policy withdraw on naxa_tv.tv_stage for delete to authenticated using(viewer=auth.uid());
create policy personal_queue on naxa_tv.tv_stage for select to authenticated using(viewer=auth.uid());
-- My NAXA authorizes the operator server-side. Never expose service_role to clients.
grant select,update(state,seat) on naxa_tv.tv_stage to service_role;
create table naxa_tv.tv_favorites(
 viewer uuid default auth.uid(),
 programme uuid references naxa_tv.tv_catalog(id) on delete cascade,
 primary key(viewer,programme)
);
alter table naxa_tv.tv_favorites enable row level security;
revoke all on naxa_tv.tv_favorites from public,anon,authenticated;
grant select,delete,insert(programme) on naxa_tv.tv_favorites to authenticated;
create policy personal on naxa_tv.tv_favorites for all to authenticated
using(viewer=auth.uid()) with check(viewer=auth.uid() and exists(select 1 from naxa_tv.tv_catalog where id=programme));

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
alter table naxa_tv.tv_stage add column invited boolean not null default false,
 add column confirmed boolean not null default false,
 add column muted boolean not null default true,
 add column video boolean not null default false;
alter table naxa_tv.tv_catalog add column stage_open boolean not null default false;
revoke all on naxa_tv.tv_stage from service_role;
revoke update(state,seat) on naxa_tv.tv_stage from service_role;
revoke insert,update on naxa_tv.tv_catalog from service_role;
grant insert(id,name,kind,url,valid_from,valid_until,rights_reference,worldwide_family_free,published),update(name,kind,url,valid_from,valid_until,rights_reference,worldwide_family_free,published) on naxa_tv.tv_catalog to service_role;
grant select(stage_open,valid_from) on naxa_tv.tv_catalog to authenticated;
drop policy own_request on naxa_tv.tv_stage;
create policy own_request on naxa_tv.tv_stage for insert to authenticated
with check(viewer=auth.uid() and exists(select 1 from naxa_tv.tv_catalog where id=room and kind='tv' and stage_open));
create function tv_internal.check_operator() returns void
language plpgsql set search_path='' as $$
begin
 perform 1 from tv_internal.regisseur where account=auth.uid() for share;
 if not found then raise insufficient_privilege using message='Régisseur requis'; end if;
end $$;
create function public.tv_console() returns jsonb language plpgsql security definer set search_path='' as $$
begin
 if not naxa_tv.is_member() then raise insufficient_privilege using message='NAXA TV membership required';end if;
 perform tv_internal.check_operator();
 return coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'name',c.name,'active',c.stage_open,
 'guests',coalesce((select jsonb_agg(to_jsonb(s) order by s.seat nulls last,s.requested_at) from naxa_tv.tv_stage s where s.room=c.id and s.state<>'closed'),'[]'::jsonb)) order by c.name)
 from naxa_tv.tv_catalog c where c.kind='tv' and c.published and c.worldwide_family_free and now()>=c.valid_from and now()<c.valid_until),'[]'::jsonb);
end $$;
create function public.tv_confirm(p_room uuid,p_video boolean) returns void language plpgsql security definer set search_path='' as $$
begin
 if not naxa_tv.is_member() then raise insufficient_privilege using message='NAXA TV membership required';end if;
 perform 1 from naxa_tv.tv_catalog where id=p_room and stage_open and published and worldwide_family_free and now()>=valid_from and now()<valid_until for share;
 if not found then raise exception 'unavailable'; end if;
 update naxa_tv.tv_stage set confirmed=true, video=p_video where room=p_room and viewer=auth.uid() and state='waiting' and invited;
 if not found then raise exception 'invitation required'; end if;
 insert into tv_internal.journal(actor,room,guest,command) values(auth.uid(),p_room,auth.uid(),case when p_video then 'confirm_video' else 'confirm_audio' end);
end $$;
create function public.tv_direct(p_room uuid,p_command text,p_guest uuid default null) returns void language plpgsql security definer set search_path='' as $$
declare c naxa_tv.tv_catalog; free_seat smallint;
begin
 if not naxa_tv.is_member() then raise insufficient_privilege using message='NAXA TV membership required';end if;
 perform tv_internal.check_operator();
 select * into strict c from naxa_tv.tv_catalog where id=p_room and kind='tv' for update;
 if p_command='stop' then
  update naxa_tv.tv_catalog set stage_open=false where id=p_room;
  delete from naxa_tv.tv_stage where room=p_room;
 elsif not(c.published and c.worldwide_family_free and now()>=c.valid_from and now()<c.valid_until) then raise exception 'unavailable';
 elsif p_command='open' then
  update naxa_tv.tv_catalog set stage_open=true where id=p_room;
 elsif not c.stage_open then raise exception 'closed';
 else
  case p_command
  when 'invite' then
   update naxa_tv.tv_stage set invited=true where room=p_room and viewer=p_guest and state='waiting' and not invited;
  when 'admit' then
   select min(i) into free_seat from generate_series(1,3) i where not exists(select from naxa_tv.tv_stage where room=p_room and seat=i);
   if free_seat is null then raise exception 'full'; end if;
   update naxa_tv.tv_stage set seat=free_seat,state='live',muted=false where room=p_room and viewer=p_guest and state='waiting' and invited and confirmed;
  when 'mute' then
   update naxa_tv.tv_stage set muted=true where room=p_room and viewer=p_guest and state='live';
  when 'return' then
   update naxa_tv.tv_stage set state='waiting',seat=null,muted=true,video=false,invited=false,confirmed=false where room=p_room and viewer=p_guest and state='live';
  when 'remove' then
   delete from naxa_tv.tv_stage where room=p_room and viewer=p_guest;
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
 perform 1 from naxa_tv.tv_catalog where id=new.room and stage_open and kind='tv' and published and worldwide_family_free and now()>=valid_from and now()<valid_until for share;
 if not found then raise exception 'closed'; end if;
 return new;
end $$;
create trigger guard_request before insert on naxa_tv.tv_stage for each row execute function tv_internal.guard_request();
create table naxa_tv.tv_schedule(
 id uuid primary key default gen_random_uuid(),
 channel uuid not null references naxa_tv.tv_catalog(id) on delete cascade,
 title text not null check(length(trim(title))>0),
 starts_at timestamptz not null,
 ends_at timestamptz not null check(ends_at>starts_at),
 published boolean not null default false
);
create index tv_schedule_window on naxa_tv.tv_schedule(channel,starts_at,ends_at);
alter table naxa_tv.tv_schedule enable row level security;
revoke all on naxa_tv.tv_schedule from public,anon,authenticated;
grant select(channel,title,starts_at,ends_at) on naxa_tv.tv_schedule to authenticated;
create policy tv_schedule_view on naxa_tv.tv_schedule for select to authenticated using(
 published and ends_at>now() and exists(select from naxa_tv.tv_catalog c where c.id=channel and c.kind in ('tv','radio') and starts_at>=c.valid_from and ends_at<=c.valid_until)
);
alter table naxa_tv.tv_catalog add column offline_bytes bigint,
 add column offline_sha256 text,
 add constraint replay_offline_license check(
 (offline_bytes is null and offline_sha256 is null) or
 (kind='replay' and offline_bytes is not null and offline_bytes>0 and offline_sha256 is not null and offline_sha256 ~ '^[0-9a-f]{64}$'));
grant select(offline_bytes,offline_sha256) on naxa_tv.tv_catalog to authenticated;
create table naxa_tv.tv_releases(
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
create trigger validate_notes before insert or update on naxa_tv.tv_releases for each row execute function tv_internal.validate_notes();
alter table naxa_tv.tv_releases enable row level security;
revoke all on naxa_tv.tv_releases from public,anon,authenticated;
grant select on naxa_tv.tv_releases to authenticated;
create policy release_read on naxa_tv.tv_releases for select to authenticated using(published_at<=now() and withdrawn_at is null);
create table tv_internal.signal (
 room uuid not null, viewer uuid not null,
 offer text not null check(octet_length(offer) between 1 and 65536),
 answer text check(octet_length(answer) between 1 and 65536),
 ticket uuid not null default gen_random_uuid(),
 primary key(room,viewer),
 foreign key(room,viewer) references naxa_tv.tv_stage(room,viewer) on delete cascade
);
create function tv_internal.clear_connection() returns trigger language plpgsql security definer set search_path='' as $$
begin
 delete from tv_internal.signal where room=old.room and viewer=old.viewer;
 return new;
end $$;
create trigger clear_rtc after update on naxa_tv.tv_stage for each row when(new.state<>'live')
 execute function tv_internal.clear_connection();
create function public.tv_signal(p_room uuid,p_guest uuid,p_action text,p_data text default null,p_ticket uuid default null)
returns jsonb language plpgsql security definer set search_path='' as $$
declare result jsonb;
begin
 if not naxa_tv.is_member() then raise insufficient_privilege using message='NAXA TV membership required';end if;
 if p_action in ('offer','response','leave') then
  if auth.uid() is null or auth.uid()<>p_guest then raise insufficient_privilege;end if;
 elsif p_action in ('read','answer') then perform tv_internal.check_operator();
 else raise exception 'unknown';end if;
 perform 1 from naxa_tv.tv_catalog where id=p_room and stage_open and published and worldwide_family_free and now()>=valid_from and now()<valid_until for share;
 if not found then raise insufficient_privilege;end if;
 perform 1 from naxa_tv.tv_stage where room=p_room and viewer=p_guest and state='live' and confirmed for share;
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
create table tv_internal.licenses (
 programme uuid primary key references naxa_tv.tv_catalog(id) on delete cascade,
 source_url text not null check(source_url like 'https://%'),
 kind text not null check(kind in ('tv','radio','replay')),
 reference text not null check(length(trim(reference))>0),
 proof_sha256 text not null check(proof_sha256 ~ '^[0-9a-f]{64}$'),
 reviewed_by uuid not null references auth.users(id),
 begins timestamptz not null, expires timestamptz not null check(expires>begins),
 family_worldwide boolean not null default false,
 offline_hash text check(offline_hash is null or (offline_hash ~ '^[0-9a-f]{64}$' and kind='replay'))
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
 update naxa_tv.tv_catalog set published=false where id=old.programme;
 return old;
end $$;
create function tv_internal.close_room() returns trigger language plpgsql security definer set search_path='' as $$
begin
 delete from naxa_tv.tv_stage where room=new.id;
 return new;
end $$;
create trigger close_room after update on naxa_tv.tv_catalog for each row when(not new.stage_open) execute function tv_internal.close_room();
create trigger withdraw_license after update or delete on tv_internal.licenses for each row execute function tv_internal.withdraw_license();
create trigger enforce_license before insert or update on naxa_tv.tv_catalog for each row execute function tv_internal.enforce_license();
-- Unreviewed entries remain as drafts until a matching proof is registered.
update naxa_tv.tv_catalog set published=false where published;
alter table tv_internal.licenses add column recording boolean not null default false;
alter table naxa_tv.tv_schedule add column recordable boolean not null default false;
grant select(id,recordable) on naxa_tv.tv_schedule to authenticated;
create table naxa_tv.tv_agenda (
 viewer uuid not null default auth.uid() references auth.users(id) on delete cascade,
 event uuid not null references naxa_tv.tv_schedule(id) on delete cascade,
 kind text not null check(kind in ('reminder','record')),
 title text not null,
 starts_at timestamptz not null,
 ends_at timestamptz not null,
 status text not null default 'scheduled' check(status in ('scheduled','recording','ready','failed','withdrawn')),
 replay uuid references naxa_tv.tv_catalog(id) on delete set null,
 primary key(viewer,event,kind)
);
alter table naxa_tv.tv_agenda enable row level security;
revoke all on naxa_tv.tv_agenda from public,anon,authenticated,service_role;
grant select,delete,insert(event,kind) on naxa_tv.tv_agenda to authenticated;
create policy own_agenda on naxa_tv.tv_agenda for all to authenticated using(viewer=auth.uid()) with check(viewer=auth.uid());
create function tv_internal.plan_item() returns trigger language plpgsql security definer set search_path='' as $$
declare slot naxa_tv.tv_schedule;
begin
 select s.* into slot from naxa_tv.tv_schedule s join naxa_tv.tv_catalog c on s.channel=c.id
 join tv_internal.licenses l on l.programme=c.id
 where s.id=new.event and s.published and c.published and c.worldwide_family_free
 and s.starts_at>now() and c.valid_from<=now() and s.ends_at<=c.valid_until
 and (new.kind='reminder' or (s.recordable and l.recording))
 for share of s,c,l;
 if not found then raise insufficient_privilege using message='programme unavailable';end if;
 new.title=slot.title;new.starts_at=slot.starts_at;new.ends_at=slot.ends_at;
 return new;
end $$;
create trigger plan_item before insert on naxa_tv.tv_agenda for each row execute function tv_internal.plan_item();
create function tv_internal.update_agenda() returns trigger language plpgsql security definer set search_path='' as $$
begin
 update naxa_tv.tv_agenda set title=new.title,starts_at=new.starts_at,ends_at=new.ends_at,
 status=case when new.published and new.channel=old.channel and (kind='reminder' or new.recordable) and status='scheduled' and new.starts_at>now() then 'scheduled' else 'withdrawn' end,
 replay=null where event=new.id;
 return new;
end $$;
create trigger update_agenda after update of starts_at,ends_at,title,published,channel,recordable on naxa_tv.tv_schedule for each row execute function tv_internal.update_agenda();
create function tv_internal.stop_agenda() returns trigger language plpgsql security definer set search_path='' as $$
begin
 update naxa_tv.tv_agenda set status='withdrawn',replay=null where replay=new.id or event in(select id from naxa_tv.tv_schedule where channel=new.id);
 return new;
end $$;
create trigger stop_agenda after update on naxa_tv.tv_catalog for each row when(not new.published) execute function tv_internal.stop_agenda();
create function tv_internal.claim_recording() returns uuid language plpgsql set search_path='' as $$
declare selected uuid;
begin
 select s.id into selected from naxa_tv.tv_schedule s join naxa_tv.tv_catalog c on s.channel=c.id
 join tv_internal.licenses l on l.programme=c.id
 where s.recordable and l.recording and c.published and s.published and s.starts_at<=now() and now()<s.ends_at
 and s.starts_at>=c.valid_from and s.ends_at<=c.valid_until
 and exists(select from naxa_tv.tv_agenda a where a.event=s.id and a.kind='record' and a.status='scheduled')
 order by s.starts_at limit 1 for update of s skip locked;
 if selected is not null then
  update naxa_tv.tv_agenda set status='recording' where event=selected and kind='record' and status='scheduled';
 end if;
 return selected;
end $$;
create function tv_internal.finish_recording(slot uuid,asset uuid) returns void language plpgsql set search_path='' as $$
begin
 if asset is not null and not exists(select from naxa_tv.tv_catalog where id=asset and published and kind='replay' and now()>=valid_from and now()<valid_until)
 then raise exception 'invalid replay';end if;
 update naxa_tv.tv_agenda set status=case when asset is null then 'failed' else 'ready' end,replay=asset
 where event=slot and kind='record' and status='recording' and (asset is null or ends_at<=now());
 if not found then raise exception 'not recording';end if;
end $$;
revoke all on function tv_internal.claim_recording(),tv_internal.finish_recording(uuid,uuid) from public,anon,authenticated;
alter table naxa_tv.tv_agenda drop constraint tv_agenda_status_check;
alter table naxa_tv.tv_agenda add constraint tv_agenda_status_check check(status in ('scheduled','recording','review','ready','failed','withdrawn'));
create table tv_internal.captures(
 event uuid primary key references naxa_tv.tv_schedule(id) on delete cascade,
 checksum text not null check(checksum ~ '^[a-f0-9]{64}$'),
 bytes bigint not null check(bytes>0),
 captured_at timestamptz not null default now()
);
revoke all on tv_internal.captures from public,anon,authenticated,service_role;
create function tv_internal.seal_capture(slot uuid,digest text,weight bigint) returns void language plpgsql set search_path='' as $$
begin
 perform 1 from naxa_tv.tv_schedule s join naxa_tv.tv_catalog c on c.id=s.channel join tv_internal.licenses l on l.programme=c.id
 where s.id=slot and s.ends_at<=clock_timestamp() and s.published and s.recordable and c.published and l.recording and s.ends_at<=c.valid_until for share of s,c,l;
 if not found then raise exception 'not authorized';end if;
 update naxa_tv.tv_agenda set status='review' where event=slot and kind='record' and status='recording';
 if not found then raise exception 'no request';end if;
 insert into tv_internal.captures(event,checksum,bytes) values(slot,digest,weight);
end $$;
create or replace function tv_internal.finish_recording(slot uuid,asset uuid) returns void language plpgsql set search_path='' as $$
begin
 if asset is not null and not exists(select from naxa_tv.tv_catalog c join tv_internal.captures f on f.event=slot and f.checksum=c.offline_sha256 and f.bytes=c.offline_bytes where c.id=asset and c.published and c.kind='replay' and now()>=c.valid_from and now()<c.valid_until)
 then raise exception 'replay proof missing';end if;
 update naxa_tv.tv_agenda set status=case when asset is null then 'failed' else 'ready' end,replay=asset
 where event=slot and kind='record' and (status='review' or (status='recording' and asset is null));
 if not found then raise exception 'invalid transition';end if;
end $$;
revoke all on function tv_internal.seal_capture(uuid,text,bigint) from public,anon,authenticated,service_role;
create table tv_internal.chat_access(
 account uuid primary key references auth.users(id) on delete cascade,
 expires timestamptz not null
);
create table tv_internal.messages(
 id uuid primary key default gen_random_uuid(),
 room uuid not null references naxa_tv.tv_catalog(id) on delete cascade,
 author uuid not null references auth.users(id) on delete cascade,
 sent timestamptz not null default clock_timestamp(),
 body text not null check(length(trim(body)) between 1 and 280),
 state text not null check(state in ('pending','visible','hidden')),
 flagged boolean not null default false
);
create index messages_room on tv_internal.messages(room,sent desc);
create table tv_internal.chat_blocks(
 room uuid not null references naxa_tv.tv_catalog(id) on delete cascade,
 owner_id uuid not null references auth.users(id) on delete cascade,
 blocked uuid not null references auth.users(id) on delete cascade,
 primary key(room,owner_id,blocked)
);
revoke all on tv_internal.messages,tv_internal.chat_blocks,tv_internal.chat_access from public,authenticated,anon,service_role;
create function public.tv_chat(p_room uuid,p_command text,p_message uuid default null,p_body text default null)
returns jsonb language plpgsql security definer set search_path='' as $$
declare actor uuid:=auth.uid(); operator boolean:=p_command in ('queue','approve','hide','ban'); target tv_internal.messages; reaction boolean;
begin
 if not naxa_tv.is_member() then raise insufficient_privilege using message='NAXA TV membership required';end if;
 if operator then perform tv_internal.check_operator();
 elsif not exists(select from tv_internal.chat_access where account=actor and expires>now()) then raise insufficient_privilege;end if;
 perform 1 from naxa_tv.tv_catalog where id=p_room and published and stage_open and kind='tv' and valid_from<=now() and valid_until>now() for share;
 if not found then raise insufficient_privilege;end if;
 if p_command in ('list','queue') then
  return coalesce((select jsonb_agg(jsonb_build_object('id',q.id,'body',q.body,'mine',q.author=actor,'state',q.state,'flagged',operator and q.flagged) order by q.sent)
  from (select m.* from tv_internal.messages m where m.room=p_room and m.state<>'hidden'
  and (operator or ((m.state='visible' or m.author=actor) and not exists(select from tv_internal.chat_blocks b where b.room=p_room and b.owner_id=actor and b.blocked=m.author)))
  order by m.flagged and operator desc,m.sent desc limit 50) q),'[]'::jsonb);
 elsif p_command='post' then
  perform 1 from tv_internal.chat_access where account=actor and expires>now() for update;
  if not found or exists(select from tv_internal.chat_blocks b where b.room=p_room and b.owner_id=b.blocked and b.blocked=actor) then raise insufficient_privilege;end if;
  if exists(select from tv_internal.messages where room=p_room and author=actor and sent>clock_timestamp()-interval '2 seconds') then raise exception 'slow down';end if;
  reaction=p_body in ('👏','❤️','😂','🔥');
  if p_body is null or length(trim(p_body)) not between 1 and 280 then raise exception 'invalid';end if;
  insert into tv_internal.messages(room,author,body,state) values(p_room,actor,trim(p_body),case when reaction then 'visible' else 'pending' end);
  return 'true';
 end if;
 select * into strict target from tv_internal.messages where room=p_room and id=p_message and state<>'hidden' for update;
 if not operator and target.state<>'visible' then raise insufficient_privilege;end if;
 case p_command
 when 'report' then update tv_internal.messages set flagged=true where id=p_message;
 when 'block' then
  if actor=target.author then raise exception 'self';end if;
  insert into tv_internal.chat_blocks values(p_room,actor,target.author) on conflict do nothing;
 when 'approve' then update tv_internal.messages set state='visible',flagged=false where id=p_message;
 when 'hide' then update tv_internal.messages set state='hidden' where id=p_message;
 when 'ban' then
  insert into tv_internal.chat_blocks values(p_room,target.author,target.author) on conflict do nothing;
  update tv_internal.messages set state='hidden' where author=target.author and room=p_room;
 else raise exception 'invalid';
 end case;
 if operator then insert into tv_internal.journal(actor,room,guest,command) values(actor,p_room,target.author,'chat_'||p_command);end if;
 return 'true';
end $$;
revoke all on function public.tv_chat(uuid,text,uuid,text) from public,anon,service_role;
grant execute on function public.tv_chat(uuid,text,uuid,text) to authenticated;
create function tv_internal.purge_chat() returns trigger language plpgsql security definer set search_path='' as $$
begin
 delete from tv_internal.messages where room=new.id;
 delete from tv_internal.chat_blocks where room=new.id;
 return new;
end $$;
create trigger purge_chat after update on naxa_tv.tv_catalog for each row when(old.stage_open and not new.stage_open) execute function tv_internal.purge_chat();
create table tv_internal.cups (
 id uuid primary key default gen_random_uuid(), owner_id uuid not null references auth.users(id),
 title text not null check(length(trim(title)) between 1 and 80),
 capacity int not null check(capacity between 2 and 16),
 phase text not null default 'open' check(phase in ('open','playing','published','cancelled')),
 created_at timestamptz not null default clock_timestamp()
);
create table tv_internal.players(
 cup uuid references tv_internal.cups(id) on delete cascade,
 person uuid references auth.users(id), nick text not null check(length(trim(nick)) between 1 and 24),
 ready boolean not null default false,primary key(cup,person),unique(cup,nick)
);
create table tv_internal.duels(
 id uuid primary key default gen_random_uuid(), cup uuid not null references tv_internal.cups(id) on delete cascade,
 x uuid not null,o uuid not null, board text not null default '.........',
 turn_x boolean not null default true, result text check(result in ('X','O','=')),
 accepted_x boolean not null default false,accepted_o boolean not null default false,
 dispute text,decision text, check(x<>o),unique(cup,x,o),
 foreign key(cup,x) references tv_internal.players(cup,person),
 foreign key(cup,o) references tv_internal.players(cup,person)
);
create table tv_internal.play_log(
 id bigint generated always as identity primary key, cup uuid not null, actor uuid not null,
 stamp timestamptz not null default clock_timestamp(), command text not null, duel uuid, detail jsonb
);
revoke all on tv_internal.cups,tv_internal.players,tv_internal.duels,tv_internal.play_log from public,authenticated,anon,service_role;
create function public.tv_play(p_action text,p_cup uuid default null,p_game uuid default null,p_data jsonb default '{}'::jsonb)
returns jsonb language plpgsql security definer set search_path='' as $$
declare u uuid:=auth.uid(); c tv_internal.cups; g tv_internal.duels; spot int; mark text; triple int[]; outcome text; reason text:=trim(p_data->>'reason'); host boolean;
begin
 if not naxa_tv.is_member() then raise insufficient_privilege using message='NAXA TV membership required';end if;
 if u is null or not exists(select from auth.users where id=u) then raise insufficient_privilege;end if;
 if p_action='create' then
  insert into tv_internal.cups(owner_id,title,capacity) values(u,trim(p_data->>'title'),(p_data->>'capacity')::int) returning id into p_cup;
 end if;
 select * into strict c from tv_internal.cups where id=p_cup for update;
 host:=c.owner_id=u;
 if p_action='join' then
  if host or c.phase<>'open' or (select count(*) from tv_internal.players where cup=c.id)>=c.capacity then raise exception 'closed';end if;
  insert into tv_internal.players(cup,person,nick) values(c.id,u,trim(p_data->>'nick'));
 end if;
 if not host and not exists(select from tv_internal.players where cup=c.id and person=u) then raise insufficient_privilege;end if;
 if p_action in ('start','publish','cancel','resolve') and not host then raise insufficient_privilege;end if;
 if p_action in ('read','create','join') then null;
 elsif p_action='ready' and c.phase='open' and not host then
  update tv_internal.players set ready=true where cup=c.id and person=u;
 elsif p_action='start' and c.phase='open' then
  if (select count(*) from tv_internal.players where cup=c.id)<2 or exists(select from tv_internal.players where cup=c.id and not ready) then raise exception 'check-in';end if;
  with entrants as (select person,row_number() over(order by person) as n from tv_internal.players where cup=c.id)
  insert into tv_internal.duels(cup,x,o)
   select c.id,case when (a.n+b.n)%2=1 then a.person else b.person end,case when (a.n+b.n)%2=1 then b.person else a.person end
   from entrants a join entrants b on a.n<b.n;
  update tv_internal.cups set phase='playing' where id=c.id;
 elsif p_action in ('move','accept','challenge','resolve') and c.phase='playing' then
  select * into strict g from tv_internal.duels where id=p_game and cup=c.id for update;
  if p_action<>'resolve' and u not in (g.x,g.o) then raise insufficient_privilege;end if;
  if p_action='move' then
   spot:=(p_data->>'cell')::int;
   if g.result is not null or spot is null or spot not between 1 and 9 or substr(g.board,spot,1)<>'.' or (u=g.x)<>g.turn_x then raise exception 'illegal move';end if;
   mark:=case when g.turn_x then 'X' else 'O' end;
   g.board:=overlay(g.board placing mark from spot for 1);
   foreach triple slice 1 in array array[[1,2,3],[4,5,6],[7,8,9],[1,4,7],[2,5,8],[3,6,9],[1,5,9],[3,5,7]] loop
    if substr(g.board,triple[1],1)=mark and substr(g.board,triple[2],1)=mark and substr(g.board,triple[3],1)=mark then outcome:=mark;exit;end if;
   end loop;
   if outcome is null and position('.' in g.board)=0 then outcome:='=';end if;
   update tv_internal.duels set board=g.board,turn_x=not g.turn_x,result=outcome where id=g.id;
  elsif g.result is null or (g.accepted_x and g.accepted_o) then raise exception 'no pending score';
  elsif p_action='accept' and g.dispute is null then
   update tv_internal.duels set accepted_x=g.accepted_x or u=g.x,accepted_o=g.accepted_o or u=g.o where id=g.id;
  elsif p_action='challenge' and g.dispute is null and length(reason) between 3 and 280 then
   update tv_internal.duels set dispute=reason where id=g.id;
  elsif p_action='resolve' and g.dispute is not null and length(reason) between 3 and 280 and p_data->>'result' in ('X','O','=') then
   update tv_internal.duels set decision=reason,result=p_data->>'result',accepted_x=true,accepted_o=true where id=g.id;
  else raise exception 'invalid decision';end if;
 elsif p_action='publish' and c.phase='playing' then
  if exists(select from tv_internal.duels where cup=c.id and not (accepted_x and accepted_o)) then raise exception 'pending';end if;
  update tv_internal.cups set phase='published' where id=c.id;
 elsif p_action='cancel' and c.phase in ('open','playing') and length(reason) between 3 and 280 then
  update tv_internal.cups set phase='cancelled' where id=c.id;
 else raise exception 'invalid action';end if;
 if p_action<>'read' then
  insert into tv_internal.play_log(cup,actor,command,duel,detail) values(c.id,u,p_action,p_game,jsonb_build_object('reason',left(reason,280),'cell',left(p_data->>'cell',2),'result',left(p_data->>'result',1)));
 end if;
 return jsonb_build_object('id',c.id,'title',c.title,'capacity',c.capacity,'host',host,'phase',(select phase from tv_internal.cups where id=c.id),
 'players',coalesce((select jsonb_agg(to_jsonb(r) order by r.points desc,r.nick) from (
 select p.nick,p.ready,p.person=u as mine,coalesce(sum(case when d.accepted_x and d.accepted_o then case when d.result='=' then 1 when (d.x=p.person and d.result='X') or (d.o=p.person and d.result='O') then 3 else 0 end else 0 end),0) as points
 from tv_internal.players p left join tv_internal.duels d on d.cup=p.cup and p.person in (d.x,d.o) where p.cup=c.id group by p.nick,p.person,p.ready) r),'[]'::jsonb),
 'matches',coalesce((select jsonb_agg(jsonb_build_object('id',d.id,'x',px.nick,'o',po.nick,'board',d.board,'result',d.result,
 'side',case when d.x=u then 'X' when d.o=u then 'O' end,'turn',case when d.turn_x then 'X' else 'O' end,
 'closed',d.accepted_x and d.accepted_o,'disputed',d.dispute is not null,
 'reason',case when host or u in (d.x,d.o) then d.dispute end,'decision',case when host or u in (d.x,d.o) then d.decision end) order by d.id)
 from tv_internal.duels d join tv_internal.players px on px.cup=d.cup and px.person=d.x join tv_internal.players po on po.cup=d.cup and po.person=d.o where d.cup=c.id),'[]'::jsonb));
end $$;
revoke all on function public.tv_play(text,uuid,uuid,jsonb) from public,anon,service_role;
grant execute on function public.tv_play(text,uuid,uuid,jsonb) to authenticated;
create or replace function tv_internal.claim_recording() returns uuid language plpgsql set search_path='' as $$
declare selected uuid;
begin
 select s.id into selected from naxa_tv.tv_schedule s
 join naxa_tv.tv_catalog c on s.channel=c.id join tv_internal.licenses l on l.programme=c.id
 where s.recordable and l.recording and c.published and s.published and s.starts_at<=now() and now()<s.ends_at
 and s.starts_at>=c.valid_from and s.ends_at<=c.valid_until
 and exists(select from naxa_tv.tv_agenda a where a.event=s.id and a.kind='record' and a.status='scheduled')
 and not exists(select from naxa_tv.tv_agenda a join naxa_tv.tv_schedule other on a.event=other.id where other.channel=s.channel and a.status='recording')
 order by s.starts_at,s.id limit 1 for update of s,c skip locked;
 if selected is not null then
  update naxa_tv.tv_agenda set status='recording' where event=selected and kind='record' and status='scheduled';
  if not found then return null;end if;
 end if;
 return selected;
end $$;
create table tv_internal.web_devices(
 id uuid primary key default gen_random_uuid(),
 viewer uuid not null references auth.users(id) on delete cascade,
 endpoint text not null unique check(length(endpoint)<=1800 and endpoint ~ '^https://(fcm[.]googleapis[.]com|updates[.]push[.]services[.]mozilla[.]com|web[.]push[.]apple[.]com)/[A-Za-z0-9_:/=-]+$'),
 keys jsonb not null,
 locale text not null check(locale in ('fr','en','ar')),
 since timestamptz not null default now()
);
create table tv_internal.release_delivery(
 device uuid references tv_internal.web_devices(id) on delete cascade,
 version_code integer references naxa_tv.tv_releases(version_code) on delete cascade,
 attempts integer not null default 0,
 retry_after timestamptz not null default now(),
 sent_at timestamptz, lease uuid,
 primary key(device,version_code)
);
revoke all on tv_internal.web_devices,tv_internal.release_delivery from public,anon,authenticated,service_role;
create function public.tv_subscribe(p_subscription jsonb,p_locale text,p_enable boolean)
returns boolean language plpgsql security definer set search_path='' as $$
declare u uuid:=auth.uid(); target text:=p_subscription->>'endpoint';
begin
 if not naxa_tv.is_member() then raise insufficient_privilege using message='NAXA TV membership required';end if;
 if u is null or target is null then raise insufficient_privilege;end if;
 if not p_enable then
  delete from tv_internal.web_devices where viewer=u and endpoint=target;
  return true;
 end if;
 if p_enable is null or coalesce(p_subscription#>>'{keys,p256dh}','') !~ '^[a-zA-Z0-9_-]{87}$'
 or coalesce(p_subscription#>>'{keys,auth}','') !~ '^[a-zA-Z0-9_-]{22}$' then raise exception 'invalid subscription';end if;
 perform 1 from auth.users where id=u for update;
 if not exists(select from tv_internal.web_devices where viewer=u and endpoint=target)
 and (select count(*) from tv_internal.web_devices where viewer=u)>=12 then raise exception 'limit';end if;
 insert into tv_internal.web_devices(viewer,endpoint,keys,locale)
 values(u,target,jsonb_build_object('p256dh',p_subscription#>>'{keys,p256dh}','auth',p_subscription#>>'{keys,auth}'),p_locale)
 on conflict(endpoint) do update set keys=excluded.keys,locale=excluded.locale
 where tv_internal.web_devices.viewer=u;
 if not found then raise insufficient_privilege;end if;
 return true;
end $$;
revoke all on function public.tv_subscribe(jsonb,text,boolean) from public,anon,service_role;
grant execute on function public.tv_subscribe(jsonb,text,boolean) to authenticated;
create function tv_internal.next_release() returns jsonb language plpgsql set search_path='' as $$
declare payload jsonb;
begin
 insert into tv_internal.release_delivery(device,version_code)
 select d.id,r.version_code from tv_internal.web_devices d cross join lateral
 (select version_code from naxa_tv.tv_releases where published_at<=now() and withdrawn_at is null and published_at>=d.since order by version_code desc limit 1) r
 on conflict do nothing;
 with picked as (
 select q.device,q.version_code from tv_internal.release_delivery q join naxa_tv.tv_releases r using(version_code)
 where q.sent_at is null and q.retry_after<=now() and q.attempts<5 and r.withdrawn_at is null and r.published_at<=now()
 and not exists(select from naxa_tv.tv_releases v where v.version_code>r.version_code and v.published_at<=now() and v.withdrawn_at is null)
 order by q.retry_after limit 1 for update of q skip locked
 ), claimed as (
 update tv_internal.release_delivery q set attempts=attempts+1,lease=gen_random_uuid(),retry_after=now()+interval '2 minutes'*(1+attempts)
 from picked p where q.device=p.device and q.version_code=p.version_code returning q.*
 )
 select jsonb_build_object('device',q.device,'lease',q.lease,'code',r.version_code,'subscription',jsonb_build_object('endpoint',d.endpoint,'keys',d.keys),
 'notice',jsonb_build_object('version',r.version_name,'size',r.apk_bytes,'locale',d.locale,'notes',r.notes->d.locale))
 into payload from claimed q join tv_internal.web_devices d on d.id=q.device join naxa_tv.tv_releases r using(version_code);
 return payload;
end $$;
revoke all on function tv_internal.next_release() from public,anon,authenticated,service_role;
create table tv_internal.bank_v1(game integer, num int, prompt jsonb not null, choices jsonb not null, primary key(game,num));
insert into tv_internal.bank_v1 values
(7,0,'["Capitale du Cameroun ?","Capital of Cameroon?","ما عاصمة الكاميرون؟"]','[["Yaoundé","Yaoundé","ياوندي"],["Douala","Douala","دوالا"],["Garoua","Garoua","غاروا"]]'),
(7,1,'["Code monétaire du Cameroun ?","Currency code for Cameroon?","ما رمز عملة الكاميرون؟"]','[["XAF","XAF","XAF"],["XOF","XOF","XOF"],["GHS","GHS","GHS"]]'),
(7,2,'["Année d’admission du Cameroun à l’ONU ?","When did Cameroon join the UN?","في أي عام انضمت الكاميرون للأمم المتحدة؟"]','[["1960","1960","1960"],["1963","1963","1963"],["1972","1972","1972"]]'),
(7,3,'["Dans quelle région se situe le Cameroun ?","Which region includes Cameroon?","في أي منطقة تقع الكاميرون؟"]','[["Afrique centrale","Middle Africa","وسط أفريقيا"],["Afrique du Nord","North Africa","شمال أفريقيا"],["Afrique de l’Est","East Africa","شرق أفريقيا"]]'),
(7,4,'["Siège de l’Union africaine ?","African Union headquarters?","أين يقع مقر الاتحاد الأفريقي؟"]','[["Addis-Abeba","Addis Ababa","أديس أبابا"],["Dakar","Dakar","داكار"],["Le Caire","Cairo","القاهرة"]]'),
(6,0,'["Combien de langues officielles à l’ONU ?","How many official UN languages?","كم لغة رسمية للأمم المتحدة؟"]','[["6","6","6"],["4","4","4"],["8","8","8"]]'),
(6,1,'["Quelle langue est officielle à l’ONU ?","Which language is official at the UN?","أي لغة رسمية في الأمم المتحدة؟"]','[["Arabe","Arabic","العربية"],["Italien","Italian","الإيطالية"],["Portugais","Portuguese","البرتغالية"]]'),
(6,2,'["Combien d’objectifs de développement durable ?","How many Sustainable Development Goals?","كم عدد أهداف التنمية المستدامة؟"]','[["17","17","17"],["12","12","12"],["21","21","21"]]'),
(6,3,'["Année d’adoption des ODD ?","When were the SDGs adopted?","متى اعتُمدت أهداف التنمية المستدامة؟"]','[["2015","2015","2015"],["2000","2000","2000"],["2020","2020","2020"]]'),
(6,4,'["Année cible du programme de développement durable adopté en 2015 ?","Target year of the sustainable development agenda adopted in 2015?","ما السنة المستهدفة لخطة التنمية المستدامة المعتمدة عام 2015؟"]','[["2030","2030","2030"],["2040","2040","2040"],["2050","2050","2050"]]');
create table tv_internal.quiz_rooms(
 id uuid primary key default gen_random_uuid(),
 creator uuid not null references auth.users on delete cascade,
 guest uuid references auth.users on delete cascade,
 game int not null check(game in (6,7)),
 created timestamptz not null default clock_timestamp(),
 started timestamptz, deck int[] not null, permutations jsonb not null,
 check(creator<>guest));
create table tv_internal.quiz_answers(
 room uuid references tv_internal.quiz_rooms on delete cascade,
 player uuid references auth.users on delete cascade,
 turn int check(turn between 1 and 5), pick int not null check(pick between 0 and 2),
 correct boolean not null, primary key(room,player,turn));
revoke all on tv_internal.bank_v1,tv_internal.quiz_rooms,tv_internal.quiz_answers from public,anon,authenticated,service_role;
create function public.tv_quiz(p_action text,p_game int default 6,p_room uuid default null,p_round int default null,p_pick int default null)
returns jsonb language plpgsql security definer set search_path='' as $$
declare u uuid:=auth.uid(); r tv_internal.quiz_rooms; n int; elapsed numeric; pos jsonb; res jsonb; q tv_internal.bank_v1; previous int;
begin
 if not naxa_tv.is_member() then raise insufficient_privilege using message='NAXA TV membership required';end if;
 if u is null or not exists(select from auth.users where id=u) then raise insufficient_privilege;end if;
 if p_action='create' then
  perform 1 from auth.users where id=u for update;
  if (select count(*) from tv_internal.quiz_rooms where creator=u and created>clock_timestamp()-interval '10 minutes')>=10 then raise exception 'limit';end if;
  insert into tv_internal.quiz_rooms(creator,game,deck,permutations)
  select u,p_game,array(select i from generate_series(0,4) i order by random()),
  jsonb_agg((jsonb_build_array(jsonb_build_array(0,1,2),jsonb_build_array(0,2,1),jsonb_build_array(1,0,2),jsonb_build_array(1,2,0),jsonb_build_array(2,0,1),jsonb_build_array(2,1,0)) -> floor(random()*6)::int) order by i)
  from generate_series(0,4)i returning id into p_room;
 end if;
 select * into r from tv_internal.quiz_rooms where id=p_room for update;
 if not found then raise insufficient_privilege;end if;
 if p_action='join' and r.guest is null and u<>r.creator and r.created>clock_timestamp()-interval '10 minutes' then
  update tv_internal.quiz_rooms set guest=u,started=clock_timestamp() where id=p_room returning * into r;
 end if;
 if u<>r.creator and u is distinct from r.guest then raise insufficient_privilege;end if;
 if p_action is null or p_action not in ('create','join','answer','read') then raise exception 'action';end if;
 res=jsonb_build_object('id',r.id,'game',r.game,'waiting',r.started is null,'done',false);
 if r.started is null then
  if p_action='answer' or r.created<=clock_timestamp()-interval '10 minutes' then raise exception 'not active';end if;
  return res;
 end if;
 elapsed:=extract(epoch from clock_timestamp()-r.started);
 n:=floor(elapsed/20)::int+1;
 if n>5 then
  if p_action='answer' then raise exception 'expired';end if;
  return res||(select jsonb_build_object('done',true,'mine',count(*) filter(where player=u and correct),'other',count(*) filter(where player<>u and correct)) from tv_internal.quiz_answers where room=p_room);
 end if;
 pos:=r.permutations->(n-1);
 select * into strict q from tv_internal.bank_v1 where game=r.game and num=r.deck[n];
 select pick into previous from tv_internal.quiz_answers where room=p_room and player=u and turn=n;
 if p_action='answer' then
  if p_round is distinct from n or p_pick is null or p_pick not between 0 and 2 then raise exception 'invalid';end if;
  if previous is not null and previous<>p_pick then raise exception 'locked';end if;
  insert into tv_internal.quiz_answers values(p_room,u,n,p_pick,(pos->>p_pick)::int=0) on conflict do nothing;
  previous:=p_pick;
 end if;
 return res||jsonb_build_object('round',n,'seconds',ceil(n*20-elapsed)::int,'prompt',q.prompt,'answered',previous is not null,
 'options',(select jsonb_agg(q.choices->((pos->>i)::int) order by i) from generate_series(0,2)i));
end $$;
revoke all on function public.tv_quiz(text,int,uuid,int,int) from public,anon,service_role;
grant execute on function public.tv_quiz(text,int,uuid,int,int) to authenticated;
create or replace function public.tv_quiz(p_action text,p_game int default 6,p_room uuid default null,p_round int default null,p_pick int default null)
returns jsonb language plpgsql security definer set search_path='' as $$
declare u uuid:=auth.uid(); r tv_internal.quiz_rooms; n int; elapsed numeric; pos jsonb; res jsonb; q tv_internal.bank_v1; previous int;
begin
 if not naxa_tv.is_member() then raise insufficient_privilege using message='NAXA TV membership required';end if;
 if u is null or not exists(select from auth.users where id=u) then raise insufficient_privilege;end if;
 if p_action='create' then
  perform 1 from auth.users where id=u for update;
  if (select count(*) from tv_internal.quiz_rooms where creator=u and created>clock_timestamp()-interval '10 minutes')>=10 then raise exception 'limit';end if;
  insert into tv_internal.quiz_rooms(creator,game,deck,permutations)
  select u,p_game,array(select i from generate_series(0,4) i order by random()),
  jsonb_agg((jsonb_build_array(jsonb_build_array(0,1,2),jsonb_build_array(0,2,1),jsonb_build_array(1,0,2),jsonb_build_array(1,2,0),jsonb_build_array(2,0,1),jsonb_build_array(2,1,0)) -> floor(random()*6)::int) order by i)
  from generate_series(0,4)i returning id into p_room;
 end if;
 select * into r from tv_internal.quiz_rooms where id=p_room for update;
 if not found then raise insufficient_privilege;end if;
 if p_action='join' and r.guest is null and u<>r.creator and r.created>clock_timestamp()-interval '10 minutes' then
  update tv_internal.quiz_rooms set guest=u,started=clock_timestamp() where id=p_room returning * into r;
 end if;
 if u<>r.creator and u is distinct from r.guest then raise insufficient_privilege;end if;
 if p_action is null or p_action not in ('create','join','answer','read') then raise exception 'action';end if;
 res=jsonb_build_object('id',r.id,'game',r.game,'waiting',r.started is null,'done',false);
 if r.started is null then
  if p_action='answer' or r.created<=clock_timestamp()-interval '10 minutes' then raise exception 'not active';end if;
  return res;
 end if;
 elapsed:=extract(epoch from clock_timestamp()-r.started);
 n:=floor(elapsed/20)::int+1;
 if n>5 then
  if p_action='answer' then raise exception 'expired';end if;
  res:=res||jsonb_build_object('review',(
   select jsonb_agg(jsonb_build_object(
    'prompt',b.prompt,'answer',b.choices->0,
    'picked',case when a.pick is not null then b.choices->((r.permutations->(i-1)->>a.pick)::int) end,
    'correct',coalesce(a.correct,false)) order by i)
   from generate_series(1,5)i
   join tv_internal.bank_v1 b on b.game=r.game and b.num=r.deck[i]
   left join tv_internal.quiz_answers a on a.room=r.id and a.player=u and a.turn=i
  ));
  return res||(select jsonb_build_object('done',true,'mine',count(*) filter(where player=u and correct),'other',count(*) filter(where player<>u and correct)) from tv_internal.quiz_answers where room=p_room);
 end if;
 pos:=r.permutations->(n-1);
 select * into strict q from tv_internal.bank_v1 where game=r.game and num=r.deck[n];
 select pick into previous from tv_internal.quiz_answers where room=p_room and player=u and turn=n;
 if p_action='answer' then
  if p_round is distinct from n or p_pick is null or p_pick not between 0 and 2 then raise exception 'invalid';end if;
  if previous is not null and previous<>p_pick then raise exception 'locked';end if;
  insert into tv_internal.quiz_answers values(p_room,u,n,p_pick,(pos->>p_pick)::int=0) on conflict do nothing;
  previous:=p_pick;
 end if;
 return res||jsonb_build_object('round',n,'seconds',ceil(n*20-elapsed)::int,'prompt',q.prompt,'answered',previous is not null,
 'options',(select jsonb_agg(q.choices->((pos->>i)::int) order by i) from generate_series(0,2)i));
end $$;
revoke all on function public.tv_quiz(text,int,uuid,int,int) from public,anon,service_role;
grant execute on function public.tv_quiz(text,int,uuid,int,int) to authenticated;
revoke all on all tables in schema tv_internal from public,anon,authenticated,service_role;
revoke all on all functions in schema tv_internal from public,anon,authenticated,service_role;
revoke all on all sequences in schema tv_internal from public,anon,authenticated,service_role;
revoke all on all tables in schema naxa_tv from public,anon,service_role;
create policy only_tv_members on naxa_tv.tv_catalog as restrictive for all to authenticated using ((select naxa_tv.is_member())) with check ((select naxa_tv.is_member()));
create view public.tv_catalog with (security_invoker=true) as select id,name,kind,url,valid_from,valid_until,stage_open,offline_bytes,offline_sha256 from naxa_tv.tv_catalog;
revoke all on public.tv_catalog from public,anon,authenticated,service_role;
grant select on public.tv_catalog to authenticated;
create policy only_tv_members on naxa_tv.tv_schedule as restrictive for all to authenticated using ((select naxa_tv.is_member())) with check ((select naxa_tv.is_member()));
create view public.tv_schedule with (security_invoker=true) as select id,channel,title,starts_at,ends_at,recordable from naxa_tv.tv_schedule;
revoke all on public.tv_schedule from public,anon,authenticated,service_role;
grant select on public.tv_schedule to authenticated;
create policy only_tv_members on naxa_tv.tv_releases as restrictive for all to authenticated using ((select naxa_tv.is_member())) with check ((select naxa_tv.is_member()));
create view public.tv_releases with (security_invoker=true) as select * from naxa_tv.tv_releases;
revoke all on public.tv_releases from public,anon,authenticated,service_role;
grant select on public.tv_releases to authenticated;
create policy only_tv_members on naxa_tv.tv_stage as restrictive for all to authenticated using ((select naxa_tv.is_member())) with check ((select naxa_tv.is_member()));
create view public.tv_stage with (security_invoker=true) as select * from naxa_tv.tv_stage;
revoke all on public.tv_stage from public,anon,authenticated,service_role;
grant select,delete,insert(room) on public.tv_stage to authenticated;
create policy only_tv_members on naxa_tv.tv_agenda as restrictive for all to authenticated using ((select naxa_tv.is_member())) with check ((select naxa_tv.is_member()));
create view public.tv_agenda with (security_invoker=true) as select * from naxa_tv.tv_agenda;
revoke all on public.tv_agenda from public,anon,authenticated,service_role;
grant select,delete,insert(event,kind) on public.tv_agenda to authenticated;
create policy only_tv_members on naxa_tv.tv_favorites as restrictive for all to authenticated using ((select naxa_tv.is_member())) with check ((select naxa_tv.is_member()));
create view public.tv_favorites with (security_invoker=true) as select * from naxa_tv.tv_favorites;
revoke all on public.tv_favorites from public,anon,authenticated,service_role;
grant select,delete,insert(programme) on public.tv_favorites to authenticated;
notify pgrst,'reload schema';
