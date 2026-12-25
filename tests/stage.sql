create role anon;
create role authenticated;
create role service_role bypassrls;
create schema auth;
grant usage on schema auth to authenticated;
create function auth.uid() returns uuid language sql stable as $$ select current_setting('app.viewer')::uuid $$;
\i supabase/migrations/20261224235000_tv_catalog.sql
\i supabase/migrations/20261224235500_tv_stage.sql
insert into tv_catalog select gen_random_uuid(),'Live','tv','https://example.org',now()-interval '2 days',now()+i*interval '1 day','test',i<>2,i<>3 from generate_series(-1,3)i;
set role authenticated;
set app.viewer='00000000-0000-4000-8000-000000000001';
do $$ begin
assert (select count(id) from tv_catalog)=1;
insert into tv_favorites(programme) select id from tv_catalog;
insert into tv_stage(room) select id from tv_catalog;
begin update tv_stage set state='live',seat=1; raise exception 'self promotion'; exception when insufficient_privilege then null; end;
end $$;
set app.viewer='00000000-0000-4000-8000-000000000002';
do $$ begin assert not exists(select from tv_stage); assert not exists(select from tv_favorites); end $$;
reset role;
do $$ begin
update tv_stage set state='live',seat=1;
insert into tv_stage(room,viewer,state,seat) select room,gen_random_uuid(),'live',i from tv_stage cross join generate_series(2,3)i;
begin insert into tv_stage(room,viewer,state,seat) select room,gen_random_uuid(),'live',4 from tv_stage limit 1; raise exception 'fourth seat'; exception when check_violation then null; end;
assert (select count(*) from tv_stage)=3;
end $$;
truncate tv_stage;
create table auth.users(id uuid primary key);
insert into auth.users values ('00000000-0000-4000-8000-000000000009');
\i supabase/migrations/20261224235900_regisseur.sql
select id as rid from tv_catalog where published and worldwide_family_free and valid_until>now() \gset
set app.room=:'rid';
set role authenticated;
do $$ begin
 begin perform tv_console(); raise exception 'operator missing'; exception when insufficient_privilege then null; end;
end $$;
reset role;
insert into tv_internal.regisseur(account) select id from auth.users;
set role authenticated;
do $$
declare r uuid:=current_setting('app.room')::uuid; op text:='00000000-0000-4000-8000-000000000009'; v uuid; action text;
begin
 foreach action in array array['invite','open','admit','mute','return','remove','stop'] loop
 begin perform tv_direct(r,action); raise exception 'unauthorized'; exception when insufficient_privilege then null; end;
 end loop;
 begin perform tv_console(); raise exception 'queue exposed'; exception when insufficient_privilege then null; end;
 begin insert into tv_internal.regisseur(account) values(auth.uid());raise exception 'promotion';exception when insufficient_privilege then null;end;
 perform set_config('app.viewer',op,true);
 perform tv_direct(r,'open');
 for i in 1..4 loop
 v:=gen_random_uuid();
 perform set_config('app.viewer',v::text,true);
 insert into tv_stage(room) values(r);
 perform set_config('app.viewer',op,true);
 perform tv_direct(r,'invite',v);
 begin perform tv_direct(r,'admit',v); raise exception 'no consent'; exception when raise_exception then assert sqlerrm in ('invalid transition','full'); end;
 perform set_config('app.viewer',v::text,true);
 perform tv_confirm(r,false);
 perform set_config('app.viewer',op,true);
 if i<4 then perform tv_direct(r,'admit',v);
 else begin perform tv_direct(r,'admit',v); raise exception 'overflow'; exception when raise_exception then assert sqlerrm='full';end; end if;
 end loop;
 assert jsonb_array_length(tv_console()->0->'guests')=4;
 v:=(tv_console()->0->'guests'->0->>'viewer')::uuid;
 perform tv_direct(r,'mute',v);
 perform tv_direct(r,'return',v);
 perform tv_direct(r,'remove',v);
 perform tv_direct(r,'stop');
 assert jsonb_array_length(tv_console()->0->'guests')=0;
end $$;
reset role;
delete from auth.users;
set role authenticated;
set app.viewer='00000000-0000-4000-8000-000000000009';
do $$ begin begin perform tv_console(); raise exception 'deleted operator'; exception when insufficient_privilege then null;end;end $$;
reset role;
insert into tv_schedule(channel,title,starts_at,ends_at,published)
select id,'Émission',now(),now()+interval '1 hour',p from tv_catalog cross join (values(true),(false)) t(p);
set role authenticated;
do $$ begin assert (select count(title) from tv_schedule)=1;end $$;
reset role;
do $$ begin
 assert not has_function_privilege('anon','public.tv_console()','EXECUTE');
 assert not has_function_privilege('service_role','public.tv_direct(uuid,text,uuid)','EXECUTE');
 assert not has_column_privilege('service_role','public.tv_catalog','stage_open','UPDATE');
 assert not has_column_privilege('service_role','public.tv_stage','seat','UPDATE');
 assert not has_column_privilege('authenticated','public.tv_stage','confirmed','UPDATE');
 assert not has_column_privilege('authenticated','public.tv_catalog','rights_reference','SELECT');
 assert (select count(*) from tv_internal.journal where command='admit')=3;
 assert (select count(*) from tv_internal.journal where command='stop')=1;
end $$;
reset role;
\i supabase/migrations/20261225000100_tv_replay.sql
do $$ declare n jsonb:='{"new":"A","improved":"B","fixed":"C"}';begin
 begin update tv_catalog set offline_bytes=10,offline_sha256=repeat('a',64) where kind='tv';raise exception 'live download';exception when check_violation then null;end;
 begin insert into tv_releases values(9,'9',5,repeat('a',64),'https://example.org',jsonb_build_object('fr',n,'en',n,'ar',''),now(),null); raise exception 'bad publication';exception when raise_exception then assert sqlerrm='incomplete release';end;
 insert into tv_releases select i,i::text,5,repeat('a',64),'https://example.org',jsonb_build_object('fr',n,'en',n,'ar',n),case when i=3 then null else now() end,case when i=2 then now() end from generate_series(1,3)i;
end $$;
set role authenticated;
do $$ begin assert (select array_agg(version_code) from tv_releases)=array[1];
begin delete from tv_releases; raise exception 'reader can remove';exception when insufficient_privilege then null;end;
end $$;
reset role;
\i supabase/migrations/20261225000200_tv_signal.sql
insert into auth.users values ('00000000-0000-4000-8000-000000000009');
insert into tv_internal.regisseur(account) select id from auth.users;
set role authenticated;
do $$ declare
 op text:='00000000-0000-4000-8000-000000000009';
 v uuid:=gen_random_uuid(); r uuid:=current_setting('app.room')::uuid; k uuid;
begin
 perform set_config('app.viewer',op,true);
 perform tv_direct(r,'open');
 perform set_config('app.viewer',v::text,true);
 insert into tv_stage(room) values(r);
 begin perform tv_signal(r,v,'offer','x');raise exception 'waiting';exception when insufficient_privilege then null;end;
 perform set_config('app.viewer',op,true);
 perform tv_direct(r,'invite',v);
 perform set_config('app.viewer',v::text,true);
 perform tv_confirm(r,true);
 perform set_config('app.viewer',op,true);
 perform tv_direct(r,'admit',v);
 perform set_config('app.viewer',v::text,true);
 k:=(tv_signal(r,v,'offer','sdp1')->>'ticket')::uuid;
 begin perform tv_signal(r,v,'answer','x',k);raise exception 'wrong operator';exception when insufficient_privilege then null;end;
 perform set_config('app.viewer',gen_random_uuid()::text,true);
 begin perform tv_signal(r,v,'response');raise exception 'other viewer';exception when insufficient_privilege then null;end;
 perform set_config('app.viewer',op,true);
 assert tv_signal(r,v,'read')->>'sdp'='sdp1';
 perform tv_signal(r,v,'answer','sdp2',k);
 perform set_config('app.viewer',v::text,true);
 assert tv_signal(r,v,'response')->>'sdp'='sdp2';
 perform set_config('app.viewer',op,true);
 perform tv_direct(r,'return',v);
end $$;
reset role;
do $$ begin assert not exists(select from tv_internal.signal);end $$;
\i supabase/migrations/20261225000300_tv_licenses.sql
do $$ declare r uuid:=current_setting('app.room')::uuid;
begin
 assert not exists(select from tv_catalog where published);
 begin update tv_catalog set published=true where id=r;raise exception 'unverified';exception when raise_exception then assert sqlerrm='license mismatch';end;
 insert into tv_internal.licenses(programme,source_url,kind,reference,proof_sha256,reviewed_by,begins,expires,family_worldwide)
 select id,url,kind,rights_reference,repeat('f',64),'00000000-0000-4000-8000-000000000009',valid_from,valid_until,true from tv_catalog where id=r;
 begin update tv_internal.licenses set offline_hash=repeat('b',64) where programme=r;raise exception 'live copy';exception when check_violation then null;end;
 update tv_catalog set published=true where id=r;
 assert exists(select from tv_catalog where id=r and published);
 begin update tv_catalog set url='https://example.org/other' where id=r;raise exception 'url changed';exception when raise_exception then assert sqlerrm='license mismatch';end;
 begin update tv_catalog set valid_until=valid_until+interval '1 day' where id=r;raise exception 'extended';exception when raise_exception then assert sqlerrm='license mismatch';end;
 delete from tv_internal.licenses where programme=r;
 assert not exists(select from tv_catalog where id=r and published);
 assert not has_table_privilege('authenticated','tv_internal.licenses','INSERT');
end $$;
\i supabase/migrations/20261225000400_tv_agenda.sql
insert into tv_internal.licenses(programme,source_url,kind,reference,proof_sha256,reviewed_by,begins,expires,family_worldwide,recording)
select id,url,kind,rights_reference,repeat('a',64),'00000000-0000-4000-8000-000000000009',valid_from,valid_until,true,true from tv_catalog where id=:'rid';
update tv_catalog set published=true where id=:'rid';
insert into tv_schedule(channel,title,starts_at,ends_at,published,recordable) values(:'rid','Test',now()+interval '1 hour',now()+interval '2 hours',true,false) returning id as eid \gset
set app.slot=:'eid';
set role authenticated;
set app.viewer='00000000-0000-4000-8000-000000000009';
insert into tv_agenda(event,kind) values(:'eid','reminder');
do $$ begin
 begin insert into tv_agenda(event,kind) values(current_setting('app.slot')::uuid,'record');raise exception 'missing grant';exception when insufficient_privilege then null;end;
 begin update tv_agenda set status='ready';raise exception 'self certification';exception when insufficient_privilege then null;end;
end $$;
reset role;
update tv_schedule set title='Reprogrammé',recordable=true where id=:'eid';
set role authenticated;
insert into tv_agenda(event,kind) values(:'eid','record');
do $$ begin assert (select count(*) from tv_agenda where title='Reprogrammé')=2;end $$;
set app.viewer='00000000-0000-4000-8000-000000000002';
do $$ begin assert not exists(select from tv_agenda);end $$;
reset role;
do $$ begin assert tv_internal.claim_recording() is null;end $$;
delete from tv_internal.licenses where programme=:'rid';
do $$ begin assert (select count(*) from tv_agenda where status='withdrawn')=2;end $$;
\i supabase/migrations/20261225000500_tv_capture.sql

\i supabase/migrations/20261225000600_tv_chat.sql
insert into auth.users values('00000000-0000-4000-8000-000000000001'),('00000000-0000-4000-8000-000000000002');
insert into tv_internal.chat_access select id,now()+interval '1 hour' from auth.users;
insert into tv_internal.licenses(programme,source_url,kind,reference,proof_sha256,reviewed_by,begins,expires,family_worldwide)
 select id,url,kind,rights_reference,repeat('f',64),'00000000-0000-4000-8000-000000000009',valid_from,valid_until,true from tv_catalog where id=:'rid';
update tv_catalog set published=true where id=:'rid';
set role authenticated;
do $$ declare r uuid:=current_setting('app.room')::uuid;op text:='00000000-0000-4000-8000-000000000009';v text:='00000000-0000-4000-8000-000000000001';other text:='00000000-0000-4000-8000-000000000002';msg uuid;
begin
 perform set_config('app.viewer',op,true);perform tv_direct(r,'open');
 perform set_config('app.viewer',gen_random_uuid()::text,true);
 begin perform tv_chat(r,'list');raise exception 'unknown';exception when insufficient_privilege then null;end;
 perform set_config('app.viewer',v,true);perform tv_chat(r,'post',null,'Bonjour');
 msg:=(tv_chat(r,'list')->0->>'id')::uuid;
 begin perform tv_chat(r,'approve',msg);raise exception 'self approve';exception when insufficient_privilege then null;end;
 perform set_config('app.viewer',other,true);assert tv_chat(r,'list')='[]'::jsonb;
 perform set_config('app.viewer',op,true);perform tv_chat(r,'approve',msg);
 perform set_config('app.viewer',other,true);assert tv_chat(r,'list')->0->>'body'='Bonjour';
 perform tv_chat(r,'report',msg);perform tv_chat(r,'block',msg);assert tv_chat(r,'list')='[]'::jsonb;
 perform set_config('app.viewer',op,true);assert tv_chat(r,'queue')->0->>'flagged'='true';
 perform tv_chat(r,'ban',msg);
 perform set_config('app.viewer',v,true);
 begin perform tv_chat(r,'post',null,'test');raise exception 'banned';exception when insufficient_privilege then null;end;
 perform set_config('app.viewer',op,true);perform tv_direct(r,'stop');
end $$;
reset role;
delete from tv_internal.licenses where programme=:'rid';
do $$ begin assert not exists(select from tv_internal.messages);end $$;
\i supabase/migrations/20261225000700_tv_play.sql
set role authenticated;
do $$
declare host text:='00000000-0000-4000-8000-000000000009';a text:='00000000-0000-4000-8000-000000000001';b text:='00000000-0000-4000-8000-000000000002'; cup uuid; duel uuid; snapshot jsonb; pos int;
begin
 perform set_config('app.viewer',host,true);
 cup:=(tv_play('create',null,null,'{"title":"Morpion","capacity":2}')->>'id')::uuid;
 begin perform tv_play('join',cup,null,'{"nick":"Ref"}');raise exception 'ref joined';exception when raise_exception then assert sqlerrm='closed';end;
 perform set_config('app.viewer',a,true);
 begin perform tv_play('read',cup);raise exception 'private';exception when insufficient_privilege then null;end;
 perform tv_play('join',cup,null,'{"nick":"A"}');
 perform tv_play('ready',cup);
 perform set_config('app.viewer',b,true);
 perform tv_play('join',cup,null,'{"nick":"B"}');
 perform set_config('app.viewer',host,true);
 begin perform tv_play('start',cup);raise exception 'unchecked';exception when raise_exception then assert sqlerrm='check-in';end;
 perform set_config('app.viewer',b,true);
 perform tv_play('ready',cup);
 perform set_config('app.viewer',host,true);
 snapshot:=tv_play('start',cup);
 assert jsonb_array_length(snapshot->'matches')=1;
 duel:=(snapshot->'matches'->0->>'id')::uuid;
 perform set_config('app.viewer',b,true);
 begin perform tv_play('move',cup,duel,'{"cell":5}');raise exception 'out of turn';exception when raise_exception then assert sqlerrm='illegal move';end;
 foreach pos in array array[1,4,2,5,3] loop
  perform set_config('app.viewer',case when pos<4 then a else b end,true);
  snapshot:=tv_play('move',cup,duel,jsonb_build_object('cell',pos));
 end loop;
 assert snapshot->'matches'->0->>'result'='X';
 perform tv_play('accept',cup,duel);
 perform set_config('app.viewer',b,true);
 perform tv_play('challenge',cup,duel,'{"reason":"Revoir le coup"}');
 begin perform tv_play('resolve',cup,duel,'{"result":"O","reason":"Oui"}');raise exception 'self';exception when insufficient_privilege then null;end;
 perform set_config('app.viewer',host,true);
 begin perform tv_play('publish',cup);raise exception 'early';exception when raise_exception then assert sqlerrm='pending';end;
 perform tv_play('resolve',cup,duel,'{"result":"=","reason":"Décision de test"}');
 snapshot:=tv_play('publish',cup);
 assert snapshot->>'phase'='published';
 assert snapshot->'players'->0->>'points'='1' and snapshot->'players'->1->>'points'='1';
 assert position(host in snapshot::text)=0;
end $$;
reset role;
\i supabase/migrations/20261225000800_tv_claim.sql

\i supabase/migrations/20261225000900_tv_push.sql
do $$ declare req jsonb:=jsonb_build_object('endpoint','https://fcm.googleapis.com/fcm/send/test','keys',jsonb_build_object('auth',repeat('x',22),'p256dh',repeat('y',87)));task jsonb;
begin
 perform set_config('app.viewer','00000000-0000-4000-8000-000000000001',true);
 perform public.tv_subscribe(req,'fr',true);
 perform public.tv_subscribe(req,'en',true);
 assert (select count(*) from tv_internal.web_devices)=1;
 assert tv_internal.next_release() is null;
 perform set_config('app.viewer','00000000-0000-4000-8000-000000000002',true);
 begin perform public.tv_subscribe(req,'ar',true);raise exception 'stolen';exception when insufficient_privilege then null;end;
 perform public.tv_subscribe(req,'en',false);
 assert exists(select from tv_internal.web_devices);
 update tv_releases set published_at=now() where version_code=3;
 task:=tv_internal.next_release();
 assert task->>'code'='3' and task->'notice'->>'locale'='en';
 assert tv_internal.next_release() is null;
 update tv_internal.release_delivery set retry_after=now();
 update tv_releases set withdrawn_at=now() where version_code=3;
 assert tv_internal.next_release() is null;
 perform set_config('app.viewer','00000000-0000-4000-8000-000000000001',true);
 perform public.tv_subscribe(req,'en',false);
 assert not exists(select from tv_internal.release_delivery);
 assert not has_table_privilege('authenticated','tv_internal.web_devices','SELECT');
end $$;
\i supabase/migrations/20261225001000_tv_quiz.sql
\i supabase/migrations/20261225001100_tv_review.sql
do $$ declare a text:='00000000-0000-4000-8000-000000000001';b text:='00000000-0000-4000-8000-000000000002';idq uuid; s jsonb; win int;
begin
 assert not has_table_privilege('authenticated','tv_internal.bank_v1','select');
 perform set_config('app.viewer',a,true);
 idq:=(tv_quiz('create',7)->>'id')::uuid;
 perform set_config('app.viewer',b,true);
 s:=tv_quiz('join',6,idq);
 assert s->>'round'='1' and not s?'review' and not s?'mine' and jsonb_array_length(s->'options')=3;
 select i into strict win from tv_internal.quiz_rooms cross join generate_series(0,2)i where id=idq and permutations->0->>i='0';
 perform tv_quiz('answer',6,idq,1,win);
 perform tv_quiz('answer',6,idq,1,win);
 begin perform tv_quiz('answer',6,idq,1,(win+1)%3);raise exception 'rewritten';exception when raise_exception then assert sqlerrm='locked';end;
 perform set_config('app.viewer','00000000-0000-4000-8000-000000000009',true);
 begin perform tv_quiz('join',6,idq);raise exception 'intrusion';exception when insufficient_privilege then null;end;
 perform set_config('app.viewer',a,true);
 update tv_internal.quiz_rooms set started=clock_timestamp()-interval '21 seconds' where id=idq;
 begin perform tv_quiz('answer',7,idq,1,0);raise exception 'late';exception when raise_exception then assert sqlerrm='invalid';end;
 update tv_internal.quiz_rooms set started=clock_timestamp()-interval '101 seconds' where id=idq;
 s:=tv_quiz('read',7,idq);
 assert s->>'mine'='0' and s->>'other'='1' and s->>'done'='true';
 assert jsonb_array_length(s->'review')=5 and s#>'{review,0,picked}'='null'::jsonb;
 perform set_config('app.viewer',b,true);
 s:=tv_quiz('read',7,idq);
 assert s#>'{review,0,picked}'=s#>'{review,0,answer}' and s#>>'{review,0,correct}'='true';
 perform set_config('app.viewer','00000000-0000-4000-8000-000000000009',true);
 begin perform tv_quiz('read',7,idq);raise exception 'leak';exception when insufficient_privilege then null;end;
end $$;
