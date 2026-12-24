#!/usr/bin/env bash
set -euo pipefail
export npm_config_cache=/workspace/.npm-cloud-cache
if ! node -e 'process.exit(Number(process.versions.node.split(".")[0]) < 22 ? 1 : 0)'; then
  node_bin="$(npm exec --yes --package=node@22.23.5 -- which node)"
  export PATH="$(dirname "$node_bin"):$PATH"
fi
for repo in NAXA FAMILLE-NAXA; do
  cd "/workspace/$repo"
  git rev-parse HEAD
  python3 .codex/naxa-cloud/run.py list
  if [[ -f package-lock.json ]]; then
    python3 .codex/naxa-cloud/run.py setup
  fi
  if [[ -n "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}" ]]; then
    bash .codex/naxa-cloud/bootstrap.sh --check || bash .codex/naxa-cloud/bootstrap.sh
  else
    echo "SDK absent. Qualification Android suspendue pour $repo" >&2
  fi
done
