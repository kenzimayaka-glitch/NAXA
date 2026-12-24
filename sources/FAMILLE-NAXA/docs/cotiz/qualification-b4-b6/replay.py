"""Generate an isolated PostgreSQL test. Pipe stdout to psql -v ON_ERROR_STOP=1."""
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
def source(path):
    return (root / path).read_text(encoding="utf-8")

prefix = """begin;
create temp table users(id uuid primary key);
create temp table sessions(id uuid primary key,user_id uuid);
create temp table cz_b1_profiles(id uuid primary key,phone text,name text,consent_version text,verified boolean,organizer boolean,phone_verified boolean);
create temp table cz_b1_devices(session_id uuid,member_id uuid,device_id uuid,label text);
create temp table cz_b1_groups(id uuid primary key,creator uuid,dossier jsonb,state text);
create temp table cz_b1_memberships(group_id uuid,member_id uuid,active boolean);
create temp table cz_b1_mandates(group_id uuid,member_id uuid,role text,state text,expires_at timestamptz);
create function pg_temp.cz_b1_session_valid(uuid,uuid) returns boolean language sql as $$ select exists(select from pg_temp.sessions where id=$2 and user_id=$1) $$;
"""
modules = [
    "b4/candidat-metier/discover.sql",
    "b5/candidat-metier/inbox.sql",
    "b6/candidat-metier/commercial.sql",
    "qualification-b4-b6/contract.sql",
]
contract = "\n".join(map(source, modules))
contract = re.sub(r"^(begin;|commit;|rollback;)$", "", contract, flags=re.M)
contract = (contract.replace("public.cz_", "pg_temp.cz_")
            .replace("auth.", "pg_temp.")
            .replace("y.nspname='public'", "y.oid=pg_my_temp_schema()")
            .replace("pg_catalog,public", "pg_catalog,pg_temp"))
governance = source("b3/candidat-metier/governance.sql")
functions = []
for name in ("member_ok", "has_role", "require_member"):
    start = governance.index("create function cotiz_b3_private." + name + "(")
    end = governance.index("$$;", start) + 3
    functions.append(governance[start:end].replace("cotiz_b3_private.", "pg_temp.")
                     .replace("public.cz_", "pg_temp.cz_")
                     .replace("pg_catalog,public", "pg_catalog,pg_temp"))
roles = """insert into pg_temp.cz_b1_mandates values(g,a,'president','accepted',now()+interval '1 hour');
 perform pg_temp.require_member(g,a,sa);
 if pg_temp.has_role(g,a,array['president']) is not true then raise exception 'role missing';end if;
 if pg_temp.has_role(g,b,array['president']) is not false then raise exception 'role leaked';end if;
 update pg_temp.cz_b1_mandates set expires_at=now() where group_id=g;
 if pg_temp.has_role(g,a,array['president']) is not false then raise exception 'expired role';end if;
 begin perform pg_temp.require_member(g,a,sb);raise exception 'session mix';exception when others then if sqlerrm<>'forbidden' then raise;end if;end;
 begin perform pg_temp.require_member(hidden,a,sa);raise exception 'group mix';exception when others then if sqlerrm<>'forbidden' then raise;end if;end;
"""
marker = " j:=pg_temp.cz_b4_discover"
if contract.count(marker) != 1 or contract.count("do $proof$") != 1:
    raise ValueError("Unexpected proof structure")
contract = contract.replace("do $proof$", "\n".join(functions)+"\ndo $proof$").replace(marker,roles+marker)
extension = source("b456/candidate/controls.sql")
extension = re.sub(r"^(begin;|commit;)$", "", extension, flags=re.M)
extension = extension.replace("public.cz_", "pg_temp.cz_").replace("cotiz_network_private.", "pg_temp.")
fixtures = """create temp table meetings(id uuid primary key,group_id uuid,host uuid);
create temp table notices(meeting_id uuid,recipient uuid);"""
contract = contract.replace("do $proof$", fixtures+"\n"+extension+"\ndo $proof$")
contract = contract.replace(marker, source("qualification-b4-b6/controls.fixture.sql")+marker)
prices = """do $prices$
declare r record; j jsonb; g uuid:='dddddddd-dddd-4ddd-8ddd-dddddddddddd';a uuid:='11111111-1111-4111-8111-111111111111';s uuid:='aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';
begin
 for r in select * from (values (5,0),(6,1000),(10,1000),(11,2000),(25,2000),(26,3500),(50,3500),(51,6000),(100,6000),(101,10000),(250,10000),(251,null)) t(n,xaf) loop
 delete from pg_temp.cz_b1_memberships where group_id=g and member_id<>a;
 insert into pg_temp.cz_b1_memberships select g,gen_random_uuid(),true from generate_series(2,r.n);
 j:=pg_temp.cz_b6_quote(a,s,g,1);
 if (j->>'active_members')::int is distinct from r.n or (j->>'amount_xaf')::int is distinct from r.xaf then raise exception 'monthly %',r.n; end if;
 j:=pg_temp.cz_b6_quote(a,s,g,12);
 if (j->>'amount_xaf')::int is distinct from (r.xaf*12*85/100) or (r.n=251 and j->>'state' is distinct from 'quote_required') then raise exception 'annual %',r.n; end if;
 end loop;
end $prices$;
select 'COTIZ_B3456_AND_24_PRICES_PASS' as checks; rollback;"""
sql = prefix + contract + "\n" + prices
if re.search(r"(?i)\b(public|auth|cotiz_b3_private|cotiz_network_private)\.|\bcommit\s*;", sql):
    raise ValueError("Non-local object or transaction boundary")
print(sql)
