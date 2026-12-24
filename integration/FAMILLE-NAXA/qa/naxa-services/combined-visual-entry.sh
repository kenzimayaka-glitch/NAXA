#!/usr/bin/env bash
set -euo pipefail
test "$#" = 1
case "$1" in
  system-gesture) exec bash qa/naxa-services/system-gesture.sh ;;
  public|onboarding|charges|protected|header|interaction) exec bash qa/naxa-services/visual-gate.sh "$1" ;;
  *) printf 'Unknown NAXA Services Android lane: %s\n' "$1" >&2; exit 2 ;;
esac
