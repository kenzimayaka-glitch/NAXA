set -euo pipefail
export PGHOST=localhost PGUSER=postgres PGPASSWORD=ci_local
psql -X -v ON_ERROR_STOP=1 <<'SQL'
create role anon;
create role authenticated;
create role service_role;
create role gateway login password 'runner_only' noinherit;
grant anon,authenticated to gateway;
create schema tv_internal;
create schema auth;
create function auth.uid() returns uuid language sql stable as $$select (current_setting('request.jwt.claims',true)::jsonb->>'sub')::uuid$$;
create table auth.users(id uuid primary key);
insert into auth.users select ('00000000-0000-4000-8000-00000000000'||i)::uuid from generate_series(1,2)i;
\i supabase/migrations/20261225001000_tv_quiz.sql
\i supabase/migrations/20261225001100_tv_review.sql
SQL
export PGRST_JWT_SECRET=$(openssl rand -hex 32)
python3 -m venv /tmp/quiz-ci
/tmp/quiz-ci/bin/pip install -q PyJWT==2.10.1
/tmp/quiz-ci/bin/python - <<'PY'
import os,jwt,time
for i in (1,2):
 token=jwt.encode(dict(role="authenticated",sub=f"00000000-0000-4000-8000-00000000000{i}",exp=int(time.time())+1500),os.environ["PGRST_JWT_SECRET"],algorithm="HS256")
 open(f"/tmp/player{i}","w").write(token)
PY
docker run -d --name quiz-api --network host -e PGRST_JWT_SECRET -e PGRST_DB_URI=postgres://gateway:runner_only@127.0.0.1:5432/postgres -e PGRST_DB_ANON_ROLE=anon -e PGRST_SERVER_HOST=127.0.0.1 -e PGRST_SERVER_PORT=8931 postgrest/postgrest:v12.2.3
curl --retry 12 --retry-connrefused --retry-delay 2 -fsS http://127.0.0.1:8931/ >/dev/null || { docker logs quiz-api; exit 1; }
