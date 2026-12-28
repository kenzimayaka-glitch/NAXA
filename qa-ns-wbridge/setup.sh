set -euo pipefail
export PATH="$(pg_config --bindir):$PATH"
export PGHOST="$RUNNER_TEMP" PGDATA="$RUNNER_TEMP/pgservices"
initdb -D "$PGDATA" --auth-local=trust --auth-host=reject >/dev/null
pg_ctl start -l "$RUNNER_TEMP/pg.log" -o "-k $PGHOST -c listen_addresses='' -c plpgsql.check_asserts=on"
trap 'pg_ctl stop -m fast' EXIT
createdb services_card_lab
psql -X -v ON_ERROR_STOP=1 services_card_lab -f core.sql -f fixture.sql -f binding.sql -f web.sql
npm install --ignore-scripts --no-fund --no-audit pg@8.13.1 qrcode@1.5.4 playwright-core@1.56.1
node bench.mjs &
NS_PID=$!
trap 'kill "$NS_PID" || true; pg_ctl stop -m fast' EXIT
for i in {1..30}; do test ! -s "$RUNNER_TEMP/bridge.json" || break; sleep 1; done
test -s "$RUNNER_TEMP/bridge.json"