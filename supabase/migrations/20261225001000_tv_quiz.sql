begin;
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
commit;