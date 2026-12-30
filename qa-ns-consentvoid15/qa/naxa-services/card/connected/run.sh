#!/usr/bin/env bash
set -euo pipefail
test "$GITHUB_ACTIONS" = true
test "$GITHUB_REPOSITORY" = kenzimayaka-glitch/NAXA
test "$RUNNER_ENVIRONMENT" = github-hosted
export PATH="$(pg_config --bindir):$PATH" PGHOST="$RUNNER_TEMP" PGDATABASE=services_link_lab
initdb -D "$RUNNER_TEMP/pg" --auth-local=trust --auth-host=reject >/dev/null
pg_ctl -D "$RUNNER_TEMP/pg" -l "$RUNNER_TEMP/server.log" -o "-k $PGHOST -c listen_addresses=''" start
trap 'pg_ctl -D "$RUNNER_TEMP/pg" stop -m fast' EXIT
createdb "$PGDATABASE"
q=qa/naxa-services/card/connected
psql -Xqv ON_ERROR_STOP=1 -f "$q/environment.sql"
for f in naxa_services_v1; do
 if test "$f" = naxa_services_cards_v1; then psql -Xqv ON_ERROR_STOP=1 -f "$q/catalog.sql"; fi
 grep -Fxq 'rollback;' "supabase/drafts/$f.sql"
 sed 's/^rollback;$/commit;/' "supabase/drafts/$f.sql" | psql -Xqv ON_ERROR_STOP=1
done
psql -Xqv ON_ERROR_STOP=1 -f "$q/catalog.sql"
psql -Xqv ON_ERROR_STOP=1 -f supabase/review/naxa_services_cards_install.sql
cp supabase/functions/naxa-services-cards/card-handler.mjs "$RUNNER_TEMP/"
cp apps/web/naxa-services/functions/api/services/card.js "$RUNNER_TEMP/card.mjs"
python3 - <<'PY'
import re,pathlib,os
P=pathlib.Path
lab=P(os.environ['RUNNER_TEMP'])
src=P('supabase/functions/naxa-services-auth/index.ts').read_text()
names='anonHeaders sha256 cardPrograms sessionPayload jwtClaim personalAlias personalStep nativeLogin servicesCodeDigest activationStep activatePromoter'.split()
parts=re.split(r'(?m)(?=^(?:async )?function )',src)
picked=[s for s in parts if any(re.match('(?:async )?function '+n+r'\(',s) for n in names)]
assert len(picked)==len(names)
q=P('qa/naxa-services/card/connected')
(lab/'run.mts').write_text((q/'ports.mts').read_text()+'\n'+'\n'.join(picked)+'\n'+(q/'journey.mts').read_text())
my=P('../staff/supabase/functions/naxa-control-client-provision/handler.mjs').read_text()
import hashlib
raw=my.encode()
assert hashlib.sha1(b'blob %d\0'%len(raw)+raw).hexdigest()=='f3544aa1ed57fd22ed62268d507000bbe1f695c1'
print('PASS exact isolated issuer functions f3544aa1ed57fd22ed62268d507000bbe1f695c1')
(lab/'issuer.mjs').write_text(my[my.index('function servicesActivationCode()'):]+'\nexport {servicesActivationCode,servicesCodeDigest}\n')
PY
cd "$RUNNER_TEMP"
node --experimental-strip-types run.mts
