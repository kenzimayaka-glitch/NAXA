set -euo pipefail
cd "$GITHUB_WORKSPACE/integration/FAMILLE-NAXA/apps/android/naxa-services/build/outputs/apk"
adb install -t "$(find debug -name '*.apk' -print -quit)"
adb install -t "$(find androidTest/debug -name '*.apk' -print -quit)"
pkg=cm.naxa.naxaservices
adb shell am instrument -w -r -e class "$pkg.PushTokenRegistryInstrumentedTest,$pkg.LegalEditionUiTest,$pkg.OnboardingVisualQualificationTest#legalAcceptancePendingAndDocumentsAvailable" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/consent.txt"
grep -F 'OK (7 tests)' "$RUNNER_TEMP/consent.txt"
