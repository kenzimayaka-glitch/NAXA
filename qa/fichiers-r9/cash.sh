#!/usr/bin/env bash
set -euo pipefail
mkdir -p proof
python3 -u - <<'PY' > proof/http.log 2>&1 &
import http.server as h, json
from urllib.parse import urlsplit,parse_qs
import uuid
def uid(n):return "30000000-0000-4000-8000-"+str(n).zfill(12)
owner,other,ph,client,credit,sale,request,op=map(uid,range(1,9))
balance=1000
requested=False
class Handler(h.BaseHTTPRequestHandler):
  protocol_version="HTTP/1.1"
  def send(self,code,data):
    buf=json.dumps(data).encode()
    print(self.command, urlsplit(self.path).path,code)
    self.send_response(code)
    self.send_header("Connection","keep-alive")
    self.send_header("Content-Type","application/json")
    self.send_header("Content-Length",str(len(buf)))
    self.end_headers()
    self.wfile.write(buf)
  def log_message(self,*args): pass
  def handle_test(self):
    global balance,requested
    raw=self.rfile.read(int(self.headers.get("Content-Length","0")))
    u=urlsplit(self.path)
    q=parse_qs(u.query)
    x=u.path.split("/")[-1]
    actor=self.headers.get("Authorization","").removeprefix("Bearer ")
    if actor not in ["cash-test","cancel-test","changed-test","other-user"]:return self.send(401,{})
    if u.path=="/api/v1/auth/session":
      if actor=="other-user":print("PROFILE_CHANGED")
      return self.send(200,dict(user=dict(id=other if actor=="other-user" else owner),profile=dict(ageVerified=True,active=True,role="caisse",activePharmacyId=ph)))
    if actor=="other-user":
      print("INVALID_ACTOR_REQUEST")
      return self.send(403,{})
    if self.command=="POST":
      args=json.loads(raw)
      if x=="naxa_active_role_pharmacy":return self.send(200,ph)
      if x=="naxa_business_function":return self.send(200,"caisse")
      if x=="client_credit_rembourser" and actor=="cash-test":
        assert args['p_credit']==credit and args['p_montant']==200 and args["p_mode"]=="especes"
        assert uuid.UUID(args["p_idempotency_key"]).version==3
        assert not any(args[k] for k in ("p_verification_beneficiaire","p_verification_montant","p_confirmation_client_vue"))
        assert balance==1000
        balance=800
        print("CREDIT_SIMULATED")
        return self.send(200,op)
      if x=="vente_annulation_demander" and actor=="cancel-test":
        assert args["p_vente"]==sale and len(args["p_motif"])>=3 and not requested
        self.server.reason=args["p_motif"]
        requested=True
        print("CANCEL_SIMULATED")
        return self.send(200,request)
      print("INVALID_SUBMISSION")
      return self.send(403,{})
    if x=="pharmacies" and q.get("id")==["eq."+ph]:
      return self.send(200,[dict(id=ph,nom="Officine locale",actif=True,visible_recherche=True)])
    if x=="profiles" and q.get("id")==["in.("+client+")"]:
      return self.send(200,[dict(id=client,first_name="Client fictif")])
    if q.get("pharmacie_id")!=["eq."+ph]:return self.send(403,{})
    if x=="client_fiches":return self.send(200,[])
    if x=="client_credits":
      return self.send(200,[dict(id=credit,client_id=client,pharmacie_id=ph,solde=balance,plafond=2000,actif=True,updated_at="r"+str(balance))])
    if x=="ventes" and q.get("created_by")==["eq."+owner]:
      return self.send(200,[dict(id=sale,created_by=owner,pharmacie_id=ph,total_net=200,numero_vente="TEST-093",created_at="2026-12-25T07:15:00Z",statut="payee")])
    if x=="vente_annulation_demandes" and q.get("demandee_par")==["eq."+owner]:
      return self.send(200,[dict(id=request,vente_id=sale,demandee_par=owner,pharmacie_id=ph,motif=self.server.reason,statut="en_attente")] if requested and actor=="cancel-test" else [])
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
    dsf) method=dsfTypesAndCancellation; files='172-normal 172-smt 172-handoff';;
    drive) method=backupWaitsForConsent; files=drive-consent;;
    credit) method=cashOnTestServer; files=093-receipt;;
    cancel) method=cancelOnTestServer; files=093-cancel;;
    reject) method=changedProfileStopsBeforeSubmission; files=093-refusal;;
    *) exit 1 ;;
  esac
  adb shell pm clear "$pkg" | grep Success
  adb shell am instrument -w -e class "cm.naxa.app.QaCashFileR9Test#$method" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "proof/$id.log" || fail=1
  if ! grep -E '^OK \(1 tests?\)' "proof/$id.log"; then fail=1; adb exec-out screencap -p > "proof/$id-failure.png"; fi
  for f in $files; do
    adb exec-out run-as "$pkg" cat "files/$f.png" > "proof/$f.png" || fail=1
    if ! file "proof/$f.png" | grep 'PNG image data'; then rm -f "proof/$f.png"; fail=1; fi
  done
  if [[ "$id" == credit ]]; then [[ "$(grep -c '^CREDIT_SIMULATED' proof/http.log)" == 1 ]] || fail=1; fi
  if [[ "$id" == cancel ]]; then [[ "$(grep -c '^CANCEL_SIMULATED' proof/http.log)" == 1 ]] || fail=1; fi
  if [[ "$id" == reject ]]; then grep -q '^PROFILE_CHANGED' proof/http.log || fail=1; fi
done
cat proof/http.log
if grep -Eq 'INVALID|AssertionError' proof/http.log; then fail=1; fi
sha256sum proof/*.png | tee proof/SHA256SUMS
exit "$fail"
