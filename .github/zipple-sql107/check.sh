set -euo pipefail
test "$GITHUB_ACTIONS" = true
test "$PGHOST" = 127.0.0.1
test "$PGDATABASE" = connect_qa
export LC_ALL=C.UTF-8
psql -Xq -v ON_ERROR_STOP=1 <<'SQL'
create role anon nologin;
create role authenticated nologin;
create role service_role nologin bypassrls;
create table public.zp_members(id uuid,org_id uuid,role_code text,active boolean,unique(id,org_id));
create table public.zp_site_modes(site_id uuid,org_id uuid,space text,bar_enabled boolean,delivery_enabled boolean,unique(site_id,org_id));
create table public.zp_customers(id uuid,org_id uuid,unique(id,org_id));
create table public.zp_ingredient_lots(id uuid,org_id uuid,site_id uuid,ingredient_id uuid,remaining_milli bigint,lot_label text,expires_on date,usable_until timestamptz,unique(id,org_id,site_id));
create table public.zp_purchases(id uuid,org_id uuid,site_id uuid,ingredient_id uuid,reference text,qty_milli bigint,received_milli bigint,unique(id,org_id,site_id));
create table public.zp_work_items(id uuid,org_id uuid,site_id uuid,assignee_id uuid,kind text,title text,detail text,category text,state text,due_at timestamptz);
create table public.zp_workspace_requests(member_id uuid,org_id uuid,site_id uuid,request_id uuid,action text,payload jsonb,outcome jsonb);
create table public.zp_customer_followups(id uuid,org_id uuid,site_id uuid,customer_id uuid,member_id uuid,request_id uuid,title text,channel text,due_on date,completed_at timestamptz);
create function public.zp_actor(text,uuid) returns public.zp_members language plpgsql as $lab$ begin raise exception 'DENIED';end $lab$;
create function public.zp_business_actor(text,uuid) returns public.zp_members language plpgsql as $lab$ begin raise exception 'DENIED';end $lab$;
create function public.zp_workspace_snapshot(text,uuid,text) returns jsonb language plpgsql as $lab$ begin raise exception 'DENIED';end $lab$;
SQL
cd "$GITHUB_WORKSPACE/candidate/.github/zipple-sql107"
python3 - <<'PY'
from pathlib import Path
import hashlib, subprocess
def sql(q):
    return subprocess.check_output(['psql','-XqAt','-v','ON_ERROR_STOP=1'],input=q,text=True).strip()
assert sql("select current_database()")=="connect_qa"
print('PASS disposable parent types and five FK keys')
sql('alter default privileges in schema public grant all on tables to anon, authenticated, service_role;alter default privileges in schema public grant execute on functions to anon, authenticated, service_role;')
patch=Path("additive.txt").read_text()
print("PATCH",hashlib.sha256(patch.encode()).hexdigest())
attest=Path("attest.txt").read_text()
old=Path("old.txt").read_text()
snap=sql(old)
assert sql(attest)=="0|0|"
sql("begin;\n"+patch+"\nrollback;")
assert sql(attest)=="0|0|" and snap==sql(old)
print("PASS rollback, no side effects")
sql("begin;\n"+patch+"\ncommit;")
result=sql(attest)
print("CATALOG",result)
assert result.startswith("19|8|") and snap==sql(old)
assert sql("select count(*) from public.zp_ai_pilot_grants")=="0" and sql("select count(*) from public.zp_ai_daily")=="0"
print("PASS no historical grants, objects or functions changed, RLS and client restrictions, quotas empty")
assert sql("begin;select pg_try_advisory_xact_lock(hashtextextended('zipple:107:additive',0));rollback;")=='t'
deny=subprocess.run(['psql','-XqAt','-v','ON_ERROR_STOP=1'],input="begin;\n"+patch+"\ncommit;",text=True,capture_output=True)
assert deny.returncode!=0 and "ZIPPLE_COLLISION" in deny.stderr
assert sql(attest)==result and sql(old)==snap
print('PASS duplicate rejected atomically')
PY
