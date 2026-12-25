#!/bin/bash
set -euo pipefail
umask 077
src=$PWD/integration/FAMILLE-NAXA
tests=$PWD/qa/bootik-session
base=$(mktemp -d)
cd "$base"
export PATH="$(pg_config --bindir):$PATH"
export PGHOST="$base" PGDATABASE=postgres PGUSER="$(id -un)"
unset PGHOSTADDR PGSERVICE PGPASSWORD PGPORT
initdb -D data --no-locale --encoding=UTF8 --auth-local=trust --auth-host=reject >/dev/null
trap 'pg_ctl -D data -m immediate stop >/dev/null 2>&1 || true; rm -f local.key local.crt' EXIT
pg_ctl -D data -w -o "-k $base -c listen_addresses=''" -l pg.log start
# Extract the actual invoker functions, never execute a whole migration.
python3 - "$src/supabase/drafts" <<'PY'
import pathlib as p, re, sys
out=[]
for source, names in [('bootik_auth.sql',['bk_issue_session','bk_scope_stamp','bk_permits_operation']),('bootik_operations.sql',['bk_assert_scope']),('bootik_stock_events.sql',['bk_resource_gate'])]:
    sql=(p.Path(sys.argv[1])/source).read_text()
    for name in names:
        body=re.findall(r'create function bootik\.'+name+r'\([^;]*?as \$\$.*?\$\$;',sql,re.S|re.I)
        assert len(body)==1 and 'security invoker' in body[0].lower()
        out.extend(body)
p.Path('scope.sql').write_text('\n'.join(out))
PY
psql -Xq -v ON_ERROR_STOP=1 -f "$tests/schema.sql" -f scope.sql
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj '/CN=127.0.0.1' -addext 'subjectAltName=IP:127.0.0.1' -keyout local.key -out local.crt >/dev/null 2>&1
npm install --ignore-scripts --no-fund --no-audit pg@8.16.3 >/dev/null
cp "$tests/test.mjs" .
cp "$src"/apps/server/bootik/{service,stock-import}.mjs .
cp "$src"/supabase/functions/bootik-gateway/edge-handler.mjs .
cp -R "$src"/apps/web/bootik/src client
NODE_EXTRA_CA_CERTS=$base/local.crt node test.mjs
