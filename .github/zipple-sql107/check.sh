set -euo pipefail
test "$GITHUB_ACTIONS" = true
test "$PGHOST" = 127.0.0.1
test "$PGDATABASE" = connect_qa
export LC_ALL=C.UTF-8
cd baseline/docs/apps/zipple
bash qualification-immersive/lot-107-suite/socle-103.sh.fixture > "$RUNNER_TEMP/zipple-only.log"
psql -Xq -v ON_ERROR_STOP=1 -f n2-n5/credit-note-replay-v3.sql
psql -Xq -1 -v ON_ERROR_STOP=1 -f n2-n5/edge-profile-103/profile.sql
cd "$GITHUB_WORKSPACE/candidate/.github/zipple-sql107"
python3 - <<'PY'
from pathlib import Path
import hashlib, subprocess
def sql(q):
    return subprocess.check_output(['psql','-XqAt','-v','ON_ERROR_STOP=1'],input=q,text=True).strip()
assert sql("select current_database()")=="connect_qa"
def profile():
    return sql(Path('before.txt').read_text())
assert profile()=="193|42a8d27e3f3eded1992a2de3676cdda8e9366769e864fcc0a2879f05c9af4691",profile()
print('PASS exact profile 193')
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
