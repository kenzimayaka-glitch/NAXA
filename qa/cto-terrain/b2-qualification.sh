#!/usr/bin/env bash
set -euo pipefail
test "$GITHUB_ACTIONS" = true
test "$GITHUB_REPOSITORY" = kenzimayaka-glitch/NAXA
test "$GITHUB_REF_NAME" = bulk/cto-terrain-2512
qa=$PWD/qa/cto-terrain
app=$PWD/integration/FAMILLE-NAXA
drafts=$app/supabase/drafts/cotiz
protocol=$app/docs/cotiz/b2
python3 "$protocol/candidat-2026-11-29/qualification/check-sql.py" "$drafts/07-finance.sql"
# Use the existing restore scenario unchanged, backed exclusively by the candidate drafts.
export RUNNER_TEMP=$(mktemp -d "$RUNNER_TEMP/cto-b2.XXXXXXXX")
cd "$RUNNER_TEMP"
base=docs/cotiz/b1/candidat-2026-11-29/docs/cotiz/b1
finance=docs/cotiz/b2/candidat-2026-11-29
mkdir -p "$base" "$finance" bin tmp
for path in "$drafts"/0[1-6]-*.sql; do
 name=$(basename "$path")
 cp "$path" "$base/${name:3}"
done
cp "$drafts/07-finance.sql" "$finance/finance.sql"
sha256sum "$base"/*.sql "$finance/finance.sql"
cp "$protocol/qualification-restore/"restore.sh* .
export BOX="cotiz-b2-$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT"
# No TCP, exposed ports, remote secrets, cloud API, repository mounts or persistent volumes.
docker run -d --name "$BOX" --network none -e POSTGRES_PASSWORD="$(openssl rand -hex 20)" \
  -v "$PWD:$PWD:ro" -v "$PWD/tmp:$PWD/tmp" postgres:17 -c listen_addresses='' >/dev/null
trap 'docker rm -fv "$BOX" >/dev/null' EXIT
for i in {1..40}; do
 if docker exec "$BOX" sh -c 'test "$(head -n 1 "$PGDATA/postmaster.pid")" = 1 && pg_isready -U postgres' >/dev/null 2>&1; then break; fi
 sleep 1
done
cat > bin/psql <<'CLIENT'
#!/usr/bin/env bash
set -euo pipefail
exec docker exec -i -u "$(id -u):$(id -g)" -e PGHOST=/var/run/postgresql -e PGUSER=postgres -w "$PWD" "$BOX" "$(basename "$0")" "$@"
CLIENT
chmod +x bin/psql
cp bin/psql bin/pg_dump
cp bin/psql bin/pg_restore
export PATH=$PWD/bin:$PATH RUNNER_TEMP=$PWD/tmp
bash restore.sh
sql(){ psql -XqAt -v ON_ERROR_STOP=1 -d cotiz_backup_target "$@"; }
sql < "$qa/b2-setup.sql"
# The first transaction holds the actor lock until a second session demonstrably waits.
sql > first.log <<'SQL' &
begin;
set local role service_role;
select public.qa_grouped();
reset role;
do $$
begin
 for counter in 1..200 loop
  perform pg_stat_clear_snapshot();
  if exists(select from pg_stat_activity where application_name='cotiz_retry' and wait_event_type='Lock' and pg_backend_pid()=any(pg_blocking_pids(pid))) then
   return;
  end if;
  perform pg_sleep(0.05);
 end loop;
 raise exception 'no blocked retry observed';
end $$;
commit;
SQL
first=$!
for i in {1..50}; do
 if [[ "$(sql -c "select count(*) from pg_locks where locktype='advisory' and granted")" -gt 0 ]]; then break; fi
 sleep 0.1
done
sql -c "set statement_timeout='16s'; set application_name='cotiz_retry'; set role service_role; select public.qa_grouped();" > second.log
wait "$first"
cmp first.log second.log
test -s first.log
sql < "$qa/b2-check.sql"
echo 'PASS COTIZ B2 / PostgreSQL 17 / 50 tables / two simultaneous sessions / one acknowledgement'
