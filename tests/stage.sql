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