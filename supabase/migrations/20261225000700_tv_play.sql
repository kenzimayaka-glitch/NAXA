begin;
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
commit;