#!/usr/bin/env bash
# Run separately from signing. Only the proxy placeholder is required.
set +x
set -euo pipefail
umask 077
unset NAXA_P12_BASE64 NAXA_P12_PASSWORD NAXA_STORE_PASS NAXA_KEY_PASS
: "${CLOUDFLARE_API_TOKEN:?Missing Cloudflare network secret}"
token="$CLOUDFLARE_API_TOKEN"
unset CLOUDFLARE_API_TOKEN
zip=$(realpath "${1:?Worker.zip required}")
[[ $(sha256sum "$zip" | cut -d' ' -f1) == 0032c0c8bae0e49a138e04657e94a3e41d231512370adffa005305e9656bef64 ]] || { echo 'Unexpected Worker archive'; exit 1; }
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
cd "$tmp"
unzip -q "$zip"
npm ci --ignore-scripts --no-audit --no-fund
case "${2:-check}" in
  check) node release.cjs ;;
  deploy) CLOUDFLARE_API_TOKEN="$token" node release.cjs deploy ;;
  *) exit 2 ;;
esac
