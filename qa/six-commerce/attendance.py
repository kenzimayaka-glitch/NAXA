"""Run only the original private photo function with synthetic membership and photo bytes."""
from pathlib import Path
path = Path("integration/FAMILLE-NAXA/supabase/drafts/grillad_attendance_v1.sql")
source = path.read_text()
start = source.index("create function grillad_private.attendance_photo(")
end = source.index("create function grillad_private.purge_attendance_photos()",start)
print("""
create schema auth;
create schema grillad_private;
create function auth.uid() returns uuid language sql as $$select current_setting('fixture.actor')::uuid$$;
create function grillad_private.scope(uuid,uuid) returns text language sql as $$select current_setting('fixture.role')$$;
create table grillad_private.attendance(id uuid primary key, org uuid,site uuid, actor uuid, photo_until timestamptz, photo bytea);
create table grillad_private.attendance_photo_access(org uuid,site uuid,proof_id uuid,viewer uuid);
""")
print(source[start:end])
print("""
do $$
declare o uuid:=gen_random_uuid();s uuid:=gen_random_uuid();viewer uuid:=gen_random_uuid();a uuid:=gen_random_uuid();b uuid:=gen_random_uuid();
 fake bytea:=decode('ffd8ff'||repeat('00',250)||'ffd9','hex');response jsonb;
begin
 perform set_config('fixture.actor',viewer::text,true);
 perform set_config('fixture.role','seller',true);
 insert into grillad_private.attendance values(a,o,s,viewer,now()+interval '1 hour',fake),(b,o,s,gen_random_uuid(),now()+interval '1 hour',fake);
 response:=grillad_private.attendance_photo(o,s,a);
 if (response->>'id')::uuid is distinct from a or decode(response->>'jpeg','base64') is distinct from fake then raise exception 'Wrong record';end if;
 begin perform grillad_private.attendance_photo(o,s,b);raise exception 'Wrong actor';exception when insufficient_privilege then null;end;
 begin perform grillad_private.attendance_photo(o,gen_random_uuid(),a);raise exception 'Wrong site';exception when insufficient_privilege then null;end;
 perform set_config('fixture.role','manager',true);
 response:=grillad_private.attendance_photo(o,s,b);
 if (response->>'id')::uuid is distinct from b then raise exception 'Wrong record for manager';end if;
 perform set_config('fixture.role','seller',true);
 begin perform grillad_private.attendance_photo(o,s,b);raise exception 'Role not revoked';exception when insufficient_privilege then null;end;
 update grillad_private.attendance set photo_until=now()-interval '1 second' where id=a;
 begin perform grillad_private.attendance_photo(o,s,a);raise exception 'Expired';exception when insufficient_privilege then null;end;
 if (select count(*) from grillad_private.attendance_photo_access as audit where audit.viewer=auth.uid())<>2 then raise exception 'Read log';end if;
 raise notice 'GRILLAD_PRIVATE_PHOTO bound=2 actor=denied site=denied expired=denied demoted=denied audited=2';
end $$;
""")
