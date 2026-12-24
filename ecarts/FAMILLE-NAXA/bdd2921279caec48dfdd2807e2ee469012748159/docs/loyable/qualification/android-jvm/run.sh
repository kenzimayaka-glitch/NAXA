#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
jar=${1:?android-all 9-robolectric-4913185-2.jar}
echo "cf4aed5e458deb48ddc0ca92fc25156e6f478d9d5c1d948cdd1817a67ee11b32  $jar" | sha256sum -c -
python3 - "$jar" "$temp" <<'PY'
import pathlib, sys, zipfile
path = 'android/util/Base64.class'
with zipfile.ZipFile(sys.argv[1]) as archive:
    data = archive.read(path)
old = b'\x00\x0a([BI[BII)V'
new = b'(Ljava/lang/Object;ILjava/lang/Object;II)V'
assert data.count(old) == 1
out = pathlib.Path(sys.argv[2]) / path
out.parent.mkdir(parents=True)
out.write_bytes(data.replace(old, len(new).to_bytes(2, 'big') + new))
PY
k=apps/android/loyable/build/tmp/kotlin-classes
deps=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1" -name 'kotlin-stdlib-2.2.21.jar' -o -name 'junit-4.13.2.jar' -o -name 'hamcrest-core-1.3.jar' | paste -sd :)
export CLASSPATH="$temp:$k/release:$k/debugAndroidTest:$jar:$deps"
javac -d "$temp" "$here/TestDrive.java" "$here/OfflineChecks.java"
java -Xmx256m TestDrive
java -Xmx192m org.junit.runner.JUnitCore OfflineChecks
