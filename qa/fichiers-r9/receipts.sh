#!/usr/bin/env bash
set -euo pipefail
mkdir -p proof
python3 -u - <<'PY' > proof/http.log 2>&1 &
import http.server as h, json
owner="30000000-0000-4000-8000-000000000001"
sale="30000000-0000-4000-8000-000000000021"
reservation="30000000-0000-4000-8000-000000000123"
seen={}
class Handler(h.BaseHTTPRequestHandler):
  def send(self,code,data):
    buf=json.dumps(data).encode()
    self.send_response(code)
    self.close_connection=True
    self.send_header("Connection","close")
    self.send_header("Content-Type","application/json")
    self.send_header("Content-Length",str(len(buf)))
    self.end_headers()
    self.wfile.write(buf)
  def log_message(self,*args):pass
  def handle_test(self):
    path=self.path
    auth=self.headers.get("Authorization")
    seen[path]=seen.get(path,0)+1
    n=seen[path]
    if path in ["/api/v1/auth/session","/api/promoteur/paiements/recus"]:print("SESSION" if path.endswith("/session") else "PROMOTER",n,"EXPECTED_LOCAL" if auth=="Bearer promoter-local" else "UNAVAILABLE")
    if auth=="Bearer promoter-local" and self.command=="GET":
      if path=="/api/v1/auth/session":
        return self.send(200,dict(user=dict(id=owner),profile=dict(active=True,ageVerified=True,role="promoteur")))
      if path=="/api/promoteur/paiements/recus":
        print("156",n,"expected-owner" if n==1 else "other-owner")
        row=dict(promoteur_id=owner if n==1 else sale,statut="confirme",id=sale,numero_recu="TEST-156",montant=5000,
                 periode_du="2026-12-01",periode_au="2027-01-01",canal="orange_money",identifiant_paiement="Paiement test 156",
                 reference="QA",paye_le="2026-12-01T07:15:00Z",confirme_le="2026-12-01T07:25:00Z")
        return self.send(200,dict(promoteur_id=owner,nom="Promoteur fictif",pharmacies=["Officine témoin"],recus=[row]))
    if auth=="Bearer patient-local" and self.command=="POST" and path=="/rest/v1/rpc/get_client_reservation_ticket":
      if json.loads(self.rfile.read(int(self.headers["Content-Length"]))).get("p_reservation_id")==reservation:
        print("160",n,"balanced" if n==1 else "inconsistent")
        return self.send(200,dict(receipt_type="cashier_ticket",reservation=dict(reservation_id=reservation),
          sale=dict(statut="payee",vente_id=sale,total_brut=750,total_net=750,numero_vente="TEST-160",caisse_nom="Caisse témoin",
                    created_at="2026-12-25T07:15:00Z",paid_at="2026-12-25T07:16:00Z"),
          items=[dict(produit_nom="Produit test",quantite=1,total_ligne=750)],payments=[dict(mode="especes",montant=750 if n==1 else 700)]))
    return self.send(404,{})
  do_GET=do_POST=handle_test
h.ThreadingHTTPServer(("127.0.0.1",3000),Handler).serve_forever()
PY
server=$!
trap 'kill "$server" || true' EXIT
pkg=cm.naxa.app.alpha4
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
adb shell svc wifi disable
adb shell svc data disable
adb reverse tcp:3000 tcp:3000
adb install -t integration/NAXA/android/app/build/outputs/apk/debug/app-debug.apk
adb install -t integration/NAXA/android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell input keyevent KEYCODE_WAKEUP
adb shell settings put system screen_off_timeout 1800000
adb shell wm dismiss-keyguard
adb shell wm size 720x1500
adb shell wm density 280
fail=0
for id in $TARGETS; do
  case "$id" in
    156) method=promoterReceiptConfirmedThenInvalidated; files='history detail export owner-refusal';;
    160) method=reservationReceiptAndOutOfBalanceRefusal; files='sale code incoherent';;
    *) exit 1 ;;
  esac
  adb shell pm clear "$pkg" | grep Success
  adb shell am instrument -w -e class "cm.naxa.app.QaReceiptR9Test#$method" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "proof/$id.log" || fail=1
  if ! grep -E '^OK \(1 tests?\)' "proof/$id.log"; then fail=1; fi
  for f in $files; do
    adb exec-out run-as "$pkg" cat "files/$id-$f.png" > "proof/$id-$f.png" || fail=1
    if ! file "proof/$id-$f.png" | grep 'PNG image data'; then rm -f "proof/$id-$f.png"; fail=1; fi
  done
  [[ "$(grep -c "^$id " proof/http.log)" == 2 ]] || fail=1
done
cat proof/http.log
sha256sum proof/*.png | tee proof/SHA256SUMS
exit "$fail"
