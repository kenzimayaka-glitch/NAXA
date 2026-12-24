set -euo pipefail
bash tests/device.sh
adb install "$(find instrumentation -name '*.apk' | head -1)"
adb shell am instrument -w cm.naxa.tv.test/androidx.test.runner.AndroidJUnitRunner | tee instrument.log
grep -F 'OK (1 test)' instrument.log
