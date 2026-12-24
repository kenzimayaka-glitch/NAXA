#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C
out=emulator-evidence/promotions-ocr
mkdir -p "$out"
for scale in 1.0 1.5; do
 for lang in fr en; do
  for theme in light dark; do
   stem="protected-CUSTOMER_PROMOTIONS-$lang-$theme-$scale"
   tesseract "visual-evidence/$scale/$stem.png" stdout --psm 11 > "$out/$stem.txt"
   rendered=$(tr '\n' ' ' < "$out/$stem.txt" | tr -s ' ')
   case "$lang" in
    fr) grep -Eiq 'Parrainage[[:space:]]+client' <<< "$rendered" ;;
    en) grep -Eiq 'Customer[[:space:]]+referrals' <<< "$rendered" ;;
   esac
   if grep -Eiq 'Bienvenue|Mot de passe oubli|Forgot password|Welcome' <<< "$rendered"; then
    echo "Invalid login frame: $stem" >&2
    exit 1
   fi
   echo "PROTECTED_PROMOTIONS_RENDER_PASS $lang $theme $scale"
  done
 done
done
