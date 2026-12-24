#!/usr/bin/env bash
# Run on an independent Android runner with an attached test device and a disposable Supabase-compatible PostgreSQL database.
set -euo pipefail
cd "$(dirname "$0")/../../.."
: "${COTIZ_QA_DATABASE:?Provide a PostgreSQL service name for the disposable test database}"
: "${ANDROID_SERIAL:?Select one QA device explicitly}"
for bin in gradle adb psql python3; do command -v "$bin" >/dev/null; done
test "$(adb -s "$ANDROID_SERIAL" get-state)" = device
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
python3 docs/cotiz/qualification-b4-b6/replay.py > "$work/contracts.sql"
PGSERVICE="$COTIZ_QA_DATABASE" psql -X -At -v ON_ERROR_STOP=1 -f "$work/contracts.sql" > "$work/results"
grep -Fx 'COTIZ_B3456_AND_24_PRICES_PASS' "$work/results"
gradle --no-daemon --configure-on-demand --max-workers=2 :cotiz:assembleRelease :cotiz:lintRelease :cotiz:assembleDebugAndroidTest
# Only the new targeted checks. Other historical campaigns are independent.
touch "$work/start"
gradle --no-daemon --configure-on-demand --max-workers=2 :cotiz:connectedDebugAndroidTest --rerun \
 -Pandroid.testInstrumentationRunnerArguments.class=cm.naxa.cotiz.CotizContextTest
python3 - "$work/start" <<'PY'
import sys
from pathlib import Path
from xml.etree import ElementTree as ET
since=Path(sys.argv[1]).stat().st_mtime
reports=Path('apps/android/cotiz/build/outputs/androidTest-results')
matches=[case for xml in reports.rglob('TEST-*.xml') if xml.stat().st_mtime>=since
         for case in ET.parse(xml).iter('testcase') if case.get('classname')=='cm.naxa.cotiz.CotizContextTest']
if not matches or any(c.find(tag) is not None for c in matches for tag in ('error','failure','skipped')):
    raise SystemExit('Missing or unsuccessful CotizContextTest')
print('COTIZ_CONTEXT_PASS',len(matches))
PY
python3 docs/cotiz/ci/check_config.py
python3 docs/cotiz/ci/release_config.py apps/android/cotiz/build/generated/source/buildConfig/release/cm/naxa/cotiz/BuildConfig.java
