-- This fixture is exclusively for a disposable PostgreSQL cluster.
create role authenticated;
create role anon;
create schema private;
alter default privileges in schema public grant execute on functions to anon,authenticated;
create table private.btp_access(actor uuid,site uuid,can_write boolean,valid_until timestamptz);
alter table private.btp_access enable row level security;
create function private.naxa_six_actor() returns uuid language sql stable security definer set search_path='' as $$
 select case when current_setting('lab.valid',true)='yes' then current_setting('lab.actor',true)::uuid end
$$;
create function public.btp_access_check(s uuid) returns boolean language sql stable security definer set search_path='' as $$
 select exists(select 1 from private.btp_access x where x.actor=private.naxa_six_actor()
   and x.site=s and x.can_write and x.valid_until>statement_timestamp())
$$;
create temp table fingerprint as select oid,md5(pg_get_functiondef(oid)) as fp,proacl from pg_proc where oid in ('private.naxa_six_actor()'::regprocedure,'public.btp_access_check(uuid)'::regprocedure);
\i 005_site_notices.sql
do $test$
declare
 a uuid:=gen_random_uuid(); s uuid:=gen_random_uuid(); i uuid:=gen_random_uuid();
begin
 if (select count(*) from fingerprint f join pg_proc p using(oid) where f.fp=md5(pg_get_functiondef(f.oid)) and f.proacl is not distinct from p.proacl)<>2 then raise exception 'shared object changed';end if;
 insert into private.btp_access values(a,s,true,now()+interval '1 day');
 perform set_config('lab.actor',a::text,true);
 perform set_config('lab.valid','no',true);
 begin perform public.btp_notice(s,'register',i,repeat('z',64));raise exception 'invalid session';exception when insufficient_privilege then null; end;
 perform set_config('lab.valid','yes',true);
 perform public.btp_notice(s,'register',i,repeat('z',64));
 perform set_config('lab.valid','no',true);
 begin perform public.btp_notice(s,'revoke',i,'');raise exception 'expired session';exception when insufficient_privilege then null;end;
 if (select count(*) from private.btp_push_device)<>1 then raise exception 'unexpected mutation';end if;
 perform set_config('lab.valid','yes',true);
 update private.btp_access set can_write=false;
 perform public.btp_notice(s,'revoke',i,'');
 if exists(select from private.btp_push_device) then raise exception 'withdrawal'; end if;
end $test$;
