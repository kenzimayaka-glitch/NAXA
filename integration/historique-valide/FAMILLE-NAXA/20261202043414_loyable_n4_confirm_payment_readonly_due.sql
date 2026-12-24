do $patch$
declare f oid:='public.ly_property_workspace(uuid,uuid,uuid,text,jsonb)'::regprocedure; d text; old_line text:=$old$  select * into d from public.ly_property_due where id=(p_input->>'due_id')::uuid and org_id=p_org for update;$old$; new_line text:=$new$  -- The organization lock above serializes payment writes. The due remains read-only here.
  select * into d from public.ly_property_due where id=(p_input->>'due_id')::uuid and org_id=p_org;$new$;
begin
 if not exists(select 1 from pg_proc where oid=f and md5(prosrc)='0d03b30dae3c6bc31f5a8adafba6e684' and not prosecdef and position('pg_advisory_xact_lock' in prosrc)>0) then raise exception 'LOYABLE function drift: stop'; end if;
 if has_function_privilege('anon',f,'EXECUTE') or has_function_privilege('authenticated',f,'EXECUTE') or not has_function_privilege('service_role',f,'EXECUTE') then raise exception 'LOYABLE unexpected ACL'; end if;
 d:=pg_get_functiondef(f);
 if (length(d)-length(replace(d,old_line,'')))<>length(old_line) then raise exception 'LOYABLE patch must match exactly once';end if;
 execute replace(d,old_line,new_line);
 if exists(select 1 from pg_proc where oid=f and (position(old_line in prosrc)>0 or prosecdef)) then raise exception 'LOYABLE postcondition failed'; end if;
end $patch$;
revoke update on table public.ly_property_due from service_role;
do $verify$ begin
 if has_any_column_privilege('service_role','public.ly_property_due','UPDATE') or not has_table_privilege('service_role','public.ly_property_due','SELECT') or not has_table_privilege('service_role','public.ly_property_due','INSERT') then raise exception 'LOYABLE due privilege mismatch';end if;
end $verify$;