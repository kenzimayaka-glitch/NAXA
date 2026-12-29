#!/usr/bin/env bash
set -euo pipefail
test "$GITHUB_ACTIONS" = true
test "$GITHUB_REPOSITORY" = kenzimayaka-glitch/NAXA
test "$RUNNER_ENVIRONMENT" = github-hosted
export PATH="$(pg_config --bindir):$PATH" PGHOST="$RUNNER_TEMP" PGDATABASE=ns_recovery_lab
umask 077
initdb -D "$RUNNER_TEMP/pg" --auth-local=trust --auth-host=reject >/dev/null
pg_ctl -D "$RUNNER_TEMP/pg" -l "$RUNNER_TEMP/db.log" -o "-k $PGHOST -c listen_addresses=''" start
trap 'pg_ctl -D "$RUNNER_TEMP/pg" stop -m fast' EXIT
createdb "$PGDATABASE"
psql -Xqv ON_ERROR_STOP=1 -c 'create role anon;create role authenticated;create role service_role;'
grep -Fxq 'rollback;' peer.sql
sed 's/^rollback;$/commit;/' peer.sql | psql -Xqv ON_ERROR_STOP=1
node --experimental-strip-types spec.mjs
