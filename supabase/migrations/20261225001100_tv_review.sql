begin;
create or replace function public.tv_quiz(p_action text,p_game int default 6,p_room uuid default null,p_round int default null,p_pick int default null)
returns jsonb language plpgsql security definer set search_path='' as $$
declare u uuid:=auth.uid(); r tv_internal.quiz_rooms; n int; elapsed numeric; pos jsonb; res jsonb; q tv_internal.bank_v1; previous int;
begin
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
commit;