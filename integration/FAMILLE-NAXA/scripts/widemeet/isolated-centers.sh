#!/usr/bin/env bash
# Only an isolated GitHub Actions hosted runner. No linked project or migration input.
set -euo pipefail
[[ "${GITHUB_ACTIONS:-}" == true && "${GITHUB_REPOSITORY:-}" == kenzimayaka-glitch/NAXA ]]
[[ "${RUNNER_ENVIRONMENT:-}" == github-hosted && -n "${RUNNER_TEMP:-}" ]]
cd "$(dirname "$0")/../.."
root="$PWD"
umask 077
job=$(mktemp -d "$RUNNER_TEMP/wm-centers.XXXXXXXX")
direct_container="widemeet-direct-${GITHUB_RUN_ID}-${GITHUB_RUN_ATTEMPT}"
mkdir "$job/fixtures" "$job/stack"
cleanup() {
  if [[ "${WM_REPLAY_SUITE:-}" == media ]]; then
    docker rm -f "$direct_container" > /dev/null 2>&1 || true
    if [[ -L "$root/node_modules" && "$(readlink "$root/node_modules")" == "$job/npm/node_modules" ]]; then
      unlink "$root/node_modules"
    fi
  fi
  if [[ -e "$job/stack/supabase/config.toml" ]]; then
    (cd "$job/stack" && supabase stop --no-backup) || true
  fi
  rm -rf -- "$job"
}
trap cleanup EXIT
unset SUPABASE_ACCESS_TOKEN SUPABASE_PROJECT_ID SUPABASE_DB_PASSWORD PGSERVICE PGSERVICEFILE PGHOST PGUSER PGPASSWORD PGDATABASE
# Reproduce the two historical test fixtures exactly. All other drafts are unchanged.
# Neither the checkout nor an existing schema is patched.
for name in widemeet_n1_identity widemeet_workspace_centers; do
  sourcefile="$root/supabase/drafts/$name.sql"
  fixture="$job/fixtures/$name.sql"
  case "$name" in
    widemeet_n1_identity)
      current=bb1442a31d75afc61ecdf5f78d9ef15808facdde
      historic=594e2037ecccabbf736cba48c338d00b734815d2 ;;
    widemeet_workspace_centers)
      current=38afd9407352aab62c871d44574ba91175c9dbf1
      historic=85431074615961c0e927b672ba59e6f8ead9b553 ;;
  esac
  [[ "$(git hash-object "$sourcefile")" == "$current" ]]
  cp "$sourcefile" "$fixture"
  patch --batch --forward --fuzz=0 "$fixture" < "$root/scripts/widemeet/fixtures/$name.sql.fixture.patch"
  [[ "$(git hash-object "$fixture")" == "$historic" ]]
done
(
  cd "$job/stack"
  supabase init
  supabase start > "$job/start.log"
  supabase status -o env > "$job/runtime.env"
)
# Credentials from the ephemeral stack only. Never print keys or environment.
source "$job/runtime.env"
[[ "$API_URL" == http://127.0.0.1:54321 ]]
[[ "$DB_URL" == postgresql://postgres:*@127.0.0.1:54322/postgres ]]
for name in n1_identity n2_n3_rooms n1_billing n2_external n4_minutes n4_tasks n2_series n4_presence n2_expiry n4_notifications n4_reports support workspace_centers; do
  fixture="supabase/drafts/widemeet_$name.sql"
  if [[ "$name" == n1_identity || "$name" == workspace_centers ]]; then
    fixture="$job/fixtures/widemeet_$name.sql"
  fi
  psql "$DB_URL" -X -q -v ON_ERROR_STOP=1 -f "$fixture"
done
psql "$DB_URL" -X -q -v ON_ERROR_STOP=1 -c "notify pgrst, 'reload schema'"
export SUPABASE_URL="$API_URL" SUPABASE_ANON_KEY="$ANON_KEY" SUPABASE_SERVICE_ROLE_KEY="$SERVICE_ROLE_KEY"
export WM_WORKSPACE_CENTERS_QUALIFIED=true WM_AUTH_QUALIFIED=true WM_ROOM_QUALIFIED=true
export WM_MEDIA_QUALIFIED=false WM_PUSH_QUALIFIED=false WM_AUTH_ALIAS_DOMAIN=example.test
if [[ "${WM_REPLAY_SUITE:-}" == media ]]; then
  source "$root/scripts/widemeet/isolated-direct-sfu.sh"
fi
sleep 2
node scripts/widemeet/centers-replay.mjs
