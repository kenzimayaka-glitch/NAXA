#!/usr/bin/env bash
# Source only from isolated-centers.sh inside a disposable GitHub Actions runner.
[[ "$GITHUB_REPOSITORY" == kenzimayaka-glitch/NAXA && "$RUNNER_ENVIRONMENT" == github-hosted ]]
[[ "$SUPABASE_URL" == http://127.0.0.1:54321 && "$job" == "$RUNNER_TEMP"/wm-centers.* ]]
mkdir "$job/npm"
(
 cd "$job/npm"
 printf '{"private":true}\n' > package.json
 npm install --no-save --no-package-lock --no-audit --no-fund --ignore-scripts livekit-client@2.25.0 livekit-server-sdk@2.20.1 ws@8.18.3 @playwright/test@1.56.1
 ./node_modules/.bin/playwright install chromium
)
ln -sT "$job/npm/node_modules" "$root/node_modules"
export WM_DIRECT_CALL_MEDIA_QUALIFIED=true WM_DIRECT_LIVEKIT_URL=wss://direct.local.invalid
export WM_DIRECT_LIVEKIT_API_KEY=wmdirecttest
WM_DIRECT_LIVEKIT_API_SECRET=$(openssl rand -hex 32)
echo "::add-mask::$WM_DIRECT_LIVEKIT_API_SECRET"
export WM_DIRECT_LIVEKIT_API_SECRET
cat > "$job/lk.yaml" <<EOF
port: 7880
bind_addresses: ["127.0.0.1"]
rtc:
  node_ip: 127.0.0.1
  use_external_ip: false
  tcp_port: 7882
  udp_port: 7883
room:
  auto_create: false
  enable_remote_unmute: false
keys:
  $WM_DIRECT_LIVEKIT_API_KEY: $WM_DIRECT_LIVEKIT_API_SECRET
EOF
docker run -d --name "$direct_container" --network host -v "$job/lk.yaml:/etc/livekit.yaml:ro" livekit/livekit-server:v1.13.8 --config /etc/livekit.yaml
curl -fsS --retry 30 --retry-delay 1 --retry-connrefused http://127.0.0.1:7880/ > /dev/null
