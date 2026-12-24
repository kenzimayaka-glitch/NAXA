-- Run on a qualified NAXA Services database. Synthetic fixtures only. Transaction always rolled back.
begin;
do $test$
declare u uuid:=gen_random_uuid(); v uuid:=gen_random_uuid(); o uuid:=gen_random_uuid(); a uuid:=gen_random_uuid(); b uuid:=gen_random_uuid(); m uuid:=gen_random_uuid(); t uuid:=gen_random_uuid(); s uuid:=gen_random_uuid(); f uuid:=gen_random_uuid(); ar uuid:=gen_random_uuid(); d date:=(now() at time zone 'Africa/Douala')::date; n int; rows jsonb;
begin
insert into auth.users(id) values(u),(v);
insert into public.ns_organizations(id,display_name,business_mode,status) values(o,'Test bilan','multi_site_network','active');
insert into ns_sites(id,org_id,code,name,status) values(s,o,'TEST','A','active'),(f,o,'OTHER','B','active');
insert into public.ns_accounts(id,auth_user_id,login_id,auth_alias,status,password_change_required) values(a,u,u::text,u||'@example.invalid','active',false),(b,v,v::text,v||'@example.invalid','active',false);
insert into public.ns_members(id,org_id,account_id,display_name,role_code,status) values(m,o,a,'Test A','promoter','active'),(t,o,b,'Test B','cashier','active');
insert into public.ns_member_scopes(org_id,member_id,scope_type,scope_id,site_id,can_manage) values(o,m,'organization',o,null,true),(o,t,'site',s,s,false);
insert into public.ns_devices(account_id,installation_id,platform,session_id,remember_device) values(a,u::text,'web',u::text,true),(b,v::text,'android',v::text,true);
perform set_config('request.jwt.claims',jsonb_build_object('sub',u,'role','authenticated','session_id',u)::text,true);
set local role authenticated;
foreach n in array array[1,2,7,30,366] loop
 rows:=public.ns_briefing_period(o,s,d-n,d-1);
 if jsonb_array_length(rows)<>n or rows->0->>'day'<>(d-n)::text or rows->-1->>'day'<>(d-1)::text then raise exception 'range';end if;
end loop;
perform ns_archive_briefing(o,s,ar,d-7,d-1);
perform ns_archive_briefing(o,s,ar,d-7,d-1);
if jsonb_array_length(ns_read_briefing_archive(o,s,ar)->'snapshot') is distinct from 7 then raise exception 'archive';end if;
perform set_config('request.jwt.claims',jsonb_build_object('sub',v,'role','authenticated','session_id',v)::text,true);
rows:=public.ns_briefing_period(o,s,d-7,d-1);
if jsonb_array_length(rows)<>7 or exists(select 1 from jsonb_array_elements(rows) e where e->>'scope'<>'personal' or e->>'finance' is not null) then raise exception 'scope';end if;
begin perform ns_read_briefing_archive(o,s,ar);raise exception 'archive leaked';exception when others then if sqlerrm<>'NS_ARCHIVE_FORBIDDEN' then raise;end if;end;
begin perform ns_briefing_period(o,f,d-7,d-1);raise exception 'site leaked';exception when others then if sqlerrm not like 'NS_BRIEFING%FORBIDDEN' then raise;end if;end;
reset role;
end $test$;select true ok;rollback;