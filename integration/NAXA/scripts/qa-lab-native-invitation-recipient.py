"""Disposable loopback fixture. No account, hosted API, delivery or provider."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlsplit
import json

owner = "11111111-1111-4111-8111-111111111111"
foreign = "44444444-4444-4444-8444-444444444444"
site = "22222222-2222-4222-8222-222222222222"
scenario = None
accepted = 0
reads_before = 0
reads_after = 0
last_read_owner = None

class Fixture(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def answer(self, value, status=200):
        data = json.dumps(value).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        global reads_before, reads_after, last_read_owner
        path = urlsplit(self.path).path
        if path == "/lab/ready":
            return self.answer({"fixture": "recipient-loopback"})
        if path.startswith("/lab/check/"):
            stage = path.rsplit("/", 1)[-1]
            if stage == "before":
                ok = accepted == 0 and reads_before >= 1 and reads_after == 0
            else:
                expected_owner = foreign if scenario == "foreign" else owner
                ok = stage == scenario and accepted == 1 and reads_before >= 1 and reads_after >= 1 and last_read_owner == expected_owner
            return self.answer({"ok": ok, "acceptances": accepted, "reads_before": reads_before,
                                "reads_after": reads_after}, 200 if ok else 409)
        if self.headers.get("Authorization") != "Bearer ui-fixture-token":
            return self.answer({}, 403)
        if path == "/api/v1/auth/session":
            returned = foreign if accepted and scenario == "foreign" else owner
            if accepted:
                reads_after += 1
            else:
                reads_before += 1
            last_read_owner = returned
            return self.answer({"ok": True, "user": {"id": returned}, "profile": {
                "role": "client", "activeRole": "client", "activeWorkspace": "client",
                "active": True, "ageVerified": True}})
        return self.answer([])

    def do_POST(self):
        global scenario, accepted, reads_before, reads_after, last_read_owner
        try:
            body = json.loads(self.rfile.read(int(self.headers.get("Content-Length", 0))) or "{}")
        except ValueError:
            return self.answer({}, 400)
        if self.path in ("/lab/reset/same", "/lab/reset/foreign"):
            scenario = self.path.rsplit("/", 1)[-1]
            accepted = reads_before = reads_after = 0
            last_read_owner = None
            return self.answer({"ok": True})
        if self.headers.get("Authorization") != "Bearer ui-fixture-token":
            return self.answer({}, 403)
        if self.path == "/api/invitations/accept" and scenario and body == {"token": "4a" * 32}:
            accepted += 1
            if accepted != 1:
                return self.answer({}, 409)
            return self.answer({"accepted": True, "workspace": "partner", "establishmentId": site})
        return self.answer({}, 404)

ThreadingHTTPServer(("127.0.0.1", 8765), Fixture).serve_forever()
