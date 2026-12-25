do $$
declare tab regclass; fn regprocedure;
begin
 for tab in select oid::regclass from pg_class where relnamespace='public'::regnamespace and relkind='r' and relname like 'cz_b1_%' loop
  execute format('alter table %s enable row level security',tab);
  execute format('revoke all on %s from public,anon,authenticated',tab);
  execute format('grant select,insert,update on %s to service_role',tab);
 end loop;
 for fn in select oid::regprocedure from pg_proc where pronamespace='public'::regnamespace and proname like 'cz_b1_%' loop
  execute format('revoke all on function %s from public,anon,authenticated',fn);
  execute format('grant execute on function %s to service_role',fn);
 end loop;
end $$;
notify pgrst,'reload schema';
