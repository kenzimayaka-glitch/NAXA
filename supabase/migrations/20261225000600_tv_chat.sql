begin;
create table tv_internal.chat_access(
 account uuid primary key references auth.users(id) on delete cascade,
 expires timestamptz not null
);
create table tv_internal.messages(
 id uuid primary key default gen_random_uuid(),
 room uuid not null references public.tv_catalog(id) on delete cascade,
 author uuid not null references auth.users(id) on delete cascade,
 sent timestamptz not null default clock_timestamp(),
 body text not null check(length(trim(body)) between 1 and 280),
 state text not null check(state in ('pending','visible','hidden')),
 flagged boolean not null default false
);
create index messages_room on tv_internal.messages(room,sent desc);
create table tv_internal.chat_blocks(
 room uuid not null references public.tv_catalog(id) on delete cascade,
 owner_id uuid not null references auth.users(id) on delete cascade,
 blocked uuid not null references auth.users(id) on delete cascade,
 primary key(room,owner_id,blocked)
);
revoke all on tv_internal.messages,tv_internal.chat_blocks,tv_internal.chat_access from public,authenticated,anon,service_role;
create function public.tv_chat(p_room uuid,p_command text,p_message uuid default null,p_body text default null)
returns jsonb language plpgsql security definer set search_path='' as $$
declare actor uuid:=auth.uid(); operator boolean:=p_command in ('queue','approve','hide','ban'); target tv_internal.messages; reaction boolean;
begin
 if operator then perform tv_internal.check_operator();
 elsif not exists(select from tv_internal.chat_access where account=actor and expires>now()) then raise insufficient_privilege;end if;
 perform 1 from public.tv_catalog where id=p_room and published and stage_open and kind='tv' and valid_from<=now() and valid_until>now() for share;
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
create trigger purge_chat after update on public.tv_catalog for each row when(old.stage_open and not new.stage_open) execute function tv_internal.purge_chat();
commit;