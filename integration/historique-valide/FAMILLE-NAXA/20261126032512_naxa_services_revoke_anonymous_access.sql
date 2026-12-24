begin;
do $guard$ declare r record; begin
 for r in select c.relname from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind in ('r','p','v','m','S') and c.relname like 'ns\_%' loop
   execute format('revoke all privileges on %s public.%I from public, anon',case when exists(select 1 from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relname=r.relname and c.relkind='S') then 'sequence' else 'table' end,r.relname);
 end loop;
 for r in select p.proname,pg_get_function_identity_arguments(p.oid) as args from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname like 'ns\_%' and p.prokind='f' loop
   execute format('revoke execute on function public.%I(%s) from public, anon',r.proname,r.args);
 end loop;
end $guard$;
commit;