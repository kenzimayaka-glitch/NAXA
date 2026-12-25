#!/usr/bin/env bash
set -euo pipefail
cd "$GITHUB_WORKSPACE/integration/FAMILLE-NAXA"
source "$RUNNER_TEMP/qa-accounts"
export API_URL=http://127.0.0.1:54321
export NS_E2E_PROMOTER_LOGIN=NS-TEST1 NS_E2E_OTHER_TENANT_LOGIN=NS-TEST2
export NS_E2E_PROMOTER_PASSWORD="$NS_PASSWORD_1" NS_E2E_OTHER_TENANT_PASSWORD="$NS_PASSWORD_2"
node scripts/naxa-services/jobly-auth-lab.mjs relay &
relay=$!
trap 'kill "$relay" || true' EXIT
adb reverse tcp:18443 tcp:18443
# Reuse both native recipes and every assertion, including the actual OS reboot.
for name in b1-hosted-reboot-recipe hosted-native-business-ui; do
  sed -e '/^gradle /d' -e 's/am instrument -w -r/am instrument -w -r -e nsIsolated true/' \
      -e '/^adb shell svc .* enable/d' -e '/^adb shell input keyevent 82/a adb reverse tcp:18443 tcp:18443' \
       "scripts/naxa-services/$name.sh" > "$RUNNER_TEMP/$name"
done
adb shell settings put secure show_ime_with_hard_keyboard 0
status=0
if [[ "${NS_UI_ONLY:-false}" != true ]]; then
bash "$RUNNER_TEMP/b1-hosted-reboot-recipe" || {
  grep -hE 'at cm\.naxa\.naxaservices\.|^INSTRUMENTATION_STATUS: stack=' "$RUNNER_TEMP"/ns-b1-native-*.log | sed -E 's/(stack=[^:]+):.*$/\1/' | head -10 || :
  status=1
}
fi
adb wait-for-device
adb reverse tcp:18443 tcp:18443
bash "$RUNNER_TEMP/hosted-native-business-ui" || status=1
exit "$status"
