#!/usr/bin/env bash
set +x
set -euo pipefail
test "$GITHUB_REPOSITORY" = kenzimayaka-glitch/NAXA
test "$GITHUB_REF" = refs/heads/test/tv-email-otp-27-20270101
test "$RUNNER_ENVIRONMENT" = github-hosted
test "$PWD" = "$RUNNER_TEMP/candidate/apps/naxa-tv"
test "$LAB" = "$RUNNER_TEMP/lab"
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
cd tests
cp ../supabase/functions/tv-signup-v25/{index.ts,protocol.mjs} "$LAB/"
cp "$GITHUB_WORKSPACE/qa/tv-mail27/mail.mjs" "$LAB/"
# Use the candidate's pinned Docker images, ephemeral schema bootstrap and database health checks.
# Do not execute the historic identity scenarios or contact an external service.
python3 - <<'PY'
from pathlib import Path
import os
source=Path('identity26/joined.sh').read_text().splitlines()
assert source[8].startswith('db_image=postgres@sha256:') and source[95]=='done'
lines=source[8:31]+['export GOTRUE_JWT_SECRET=$(cat "$LAB/secret")']+source[32:52]+[
 'docker run -d --name "$inbox" --network "$net" --network-alias inbox --read-only -v "$LAB:/lab" --workdir /lab -e NODE_EXTRA_CA_CERTS=/lab/tls.crt "$lab_image" sleep 900 >/dev/null'
]+source[57:96]
Path(os.environ['LAB'],'bootstrap.sh').write_text('\n'.join(lines)+'\n')
PY
source "$LAB/bootstrap.sh"
trap 'cleanup' EXIT
docker exec "$inbox" node --disable-warning=ExperimentalWarning mail.mjs >"$LAB/status" 2>&1 &
mailpid=$!
markers() { grep -E '^TV27_[A-Z0-9_]+( [a-zA-Z0-9/_-]+)*$' "$LAB/status" || true; }
waitfile() {
 for n in {1..100}; do
   test ! -f "$LAB/$1" || return 0
   kill -0 "$mailpid" || break
   sleep 1
 done
 markers
 echo "TV27_STOP $1"
 exit 1
}
waitfile aging
test "$(echo 'select count(*) from auth.users' | sql)" = 0
echo "update tv_registration25.challenges set issued=clock_timestamp()-interval '601 seconds'" | sql
touch "$LAB/aged"
waitfile ready
markers
test "$(echo 'select count(*) from auth.users' | sql)" = 0
ip=$(docker inspect -f '{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}' "$inbox")
python3 - "$ip" <<'PY' &
import socketserver,socket,sys,select
class Pipe(socketserver.BaseRequestHandler):
 def handle(self):
  with socket.create_connection((sys.argv[1],9443),timeout=12) as r:
   pair={r:self.request,self.request:r}
   while True:
    ready=select.select(list(pair),[],[],25)[0]
    if not ready:return
    for sock in ready:
     data=sock.recv(32768)
     if not data:return
     pair[sock].sendall(data)
socketserver.ThreadingTCPServer(('127.0.0.1',9443),Pipe).serve_forever()
PY
bridge=$!
if [[ "${BASH_SOURCE[0]}" != "$0" ]]; then return 0; fi
sleep 1
test "$(curl -sS --cacert "$LAB/tls.crt" -o /dev/null -w '%{http_code}' https://127.0.0.1:9443/check)" = 401
python3 "$GITHUB_WORKSPACE/qa/tv-mail27/device.py" || { markers; exit 1; }
markers
test -f "$LAB/accepted"
test "$(echo 'select count(*) from auth.users' | sql)" = 1
test "$(echo "select count(*) from auth.users u join tv_registration25.profiles p on p.account=u.id join tv_registration25.acceptances a on a.account=u.id where email_confirmed_at is not null and a.accepted_at is not null and a.terms='2026-12-25.1' and p.declared_role='guardian'" | sql)" = 1
test "$(echo 'select count(*) from tv_internal.memberships' | sql)" = 0
echo TV27_MAIN_ACTIVITY_ONE_CONFIRMED_PROFILE_ONE_ACCEPTANCE_NO_MEMBERSHIP
kill "$bridge"
