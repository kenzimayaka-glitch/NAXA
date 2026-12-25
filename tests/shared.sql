\set ON_ERROR_STOP on
create schema auth;
create table auth.users(id uuid primary key);
insert into auth.users select ('00000000-0000-4000-8000-00000000000'||i)::uuid from generate_series(1,3)i;
create function auth.uid() returns uuid language sql stable as $$ select current_setting('app.viewer')::uuid $$;
grant usage on schema auth to authenticated;
create table public.unrelated_app(id integer primary key);
insert into public.unrelated_app values(1);
alter default privileges in schema public grant all on tables to anon,authenticated,service_role;
begin;
\i supabase/shared/naxa_tv.sql
commit;
insert into tv_internal.memberships(account) select id from auth.users where id::text not like '%3';
insert into naxa_tv.tv_catalog values('10000000-0000-4000-8000-000000000001','TV','tv','https://example.org',now()-interval '1 day',now()+interval '1 day','ci',true,false);
insert into tv_internal.licenses(programme,source_url,kind,reference,proof_sha256,reviewed_by,begins,expires,family_worldwide)
select id,url,kind,rights_reference,repeat('f',64),'00000000-0000-4000-8000-000000000001',valid_from,valid_until,true from naxa_tv.tv_catalog;
update naxa_tv.tv_catalog set published=true;
set role authenticated;
set app.viewer='00000000-0000-4000-8000-000000000001';
insert into public.tv_favorites(programme) select id from public.tv_catalog;
do $$begin
 assert (select count(*) from public.tv_catalog)=1;
 assert (select count(*) from public.tv_favorites)=1;
 assert not has_table_privilege('anon','public.tv_catalog','select');
 assert not has_column_privilege('authenticated','naxa_tv.tv_catalog','rights_reference','select');
 assert not has_schema_privilege('authenticated','tv_internal','usage');
 perform public.tv_quiz('create',7);
 begin perform public.tv_console();raise exception 'operator access';exception when insufficient_privilege then null;end;
end$$;
set app.viewer='00000000-0000-4000-8000-000000000002';
do $$begin assert (select count(*) from public.tv_favorites)=0;end$$;
set app.viewer='00000000-0000-4000-8000-000000000003';
do $$begin
 assert (select count(*) from public.tv_catalog)=0;
 begin perform public.tv_quiz('create',7);raise exception 'cross app';exception when insufficient_privilege then null;end;
 begin insert into public.tv_favorites(programme) values('10000000-0000-4000-8000-000000000001');raise exception 'write';exception when insufficient_privilege then null;end;
end$$;
reset role;
update tv_internal.memberships set enabled=false;
set role authenticated;
set app.viewer='00000000-0000-4000-8000-000000000001';
do $$begin assert (select count(*) from public.tv_favorites)=0;end$$;
reset role;
do $$begin assert (select count(*) from public.unrelated_app)=1;end$$;
