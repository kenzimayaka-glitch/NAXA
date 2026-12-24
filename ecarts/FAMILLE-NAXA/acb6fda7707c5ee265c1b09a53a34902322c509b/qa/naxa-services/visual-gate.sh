#!/usr/bin/env bash
set -euo pipefail

lane="${1:?Missing lane}"
out=emulator-evidence
mkdir -p "$out"
# Device-local time matches logcat's timestamp, and includes events already present
# in this second. Do not clear buffers, disable crash/ANR dialogs, or dismiss overlays.
since=$(adb shell "date '+%m-%d %H:%M:%S.000'" | tr -d '\r')
[[ "$since" =~ ^[0-9]{2}-[0-9]{2}\ [0-9]{2}:[0-9]{2}:[0-9]{2}\.000$ ]]
status=0
case "$lane" in
    header) bash qa/naxa-services/native-header.sh || status=$? ;;
    interaction) bash qa/naxa-services/interaction.sh || status=$? ;;
    public|onboarding|charges|protected) bash qa/naxa-services/visual-bulk.sh "$lane" || status=$? ;;
    *) exit 2 ;;
esac

# Android records process identity in the third field of am_anr/am_crash.
# An instrumentation OK is not a proof if an Android crash occurred alongside it.
reason=none
if ! adb shell "logcat -b events -T '$since' -d -v brief am_anr:I am_crash:I '*:S'" > "$out/application-events.log"; then
    reason=event-log-unavailable
elif grep -Eq '\[[0-9]+,[0-9]+,cm[.]naxa[.]naxaservices([.:][^,]+)?,' "$out/application-events.log"; then
    reason=product-or-instrumentation-crash-or-anr
elif grep -Eq '\[[0-9]+,[0-9]+,(com[.]android[.]launcher3|com[.]google[.]android[.]apps[.]nexuslauncher)(:[^,]+)?,' "$out/application-events.log"; then
    reason=emulator-launcher-crash-or-anr
fi

if [[ "$reason" != none ]]; then
    # Preserve originals as diagnostics but never publish them alongside valid visual proofs.
    for evidence in visual-evidence header-evidence; do
        [[ -d "$evidence" ]] || continue
        while IFS= read -r -d '' png; do
            dest="$out/quarantined/$png"
            mkdir -p "$(dirname "$dest")"
            mv -- "$png" "$dest"
        done < <(find "$evidence" -type f -iname '*.png' -print0)
    done
    [[ "$status" != 0 ]] || status=1
fi
if [[ "$status" != 0 ]]; then
    adb shell dumpsys window > "$out/windows-after-failure.txt" || true
    adb logcat -b crash -d > "$out/crash-buffer.txt" || true
fi
printf 'lane=%s\nexit=%s\nemulator_gate=%s\n' "$lane" "$status" "$reason" | tee "$out/result.txt"
exit "$status"
