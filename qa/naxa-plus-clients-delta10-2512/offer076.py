from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler
from urllib.parse import urlsplit, parse_qs
import json

user = '30000000-0000-4000-8000-000000000001'
site = '40000000-0000-4000-8000-000000000002'
item = '50000000-0000-4000-8000-000000000003'

class Service(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    def log_message(self, *args):
        pass

    def send(self, payload, status=200):
        body = json.dumps(payload).encode()
        self.send_response(status)
        self.send_header('Content-Type','application/json')
        self.send_header('Content-Length',str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def serve(self):
        parsed = urlsplit(self.path)
        path = parsed.path
        query = parse_qs(parsed.query)
        method = self.command
        data = self.rfile.read(int(self.headers.get("Content-Length","0")))
        print(method, path, sorted(query),flush=True)
        if method == "POST" and path == "/api/v1/auth/native-login":
            if json.loads(data) != dict(identity="client@example.invalid",password="fixture"):
                return self.send({},403)
            return self.send(dict(access_token="fixture-client",refresh_token="fixture-refresh"))
        protected = self.headers.get("Authorization") == 'Bearer fixture-client'
        if method == "GET" and path == "/api/v1/auth/session" and protected:
            return self.send(dict(user=dict(id=user),profile=dict(active=True,ageVerified=True,role="client",activeRole="client",activeWorkspace="client")))
        if method == "GET" and protected:
            if path == "/rest/v1/produits" and query.get("id") == ['eq.' + item]:
                return self.send([dict(id=item,nom="Article Delta",forme="Format exemple")])
            if path == "/rest/v1/pharmacies" and query.get("id") == ['eq.' + site]:
                return self.send([dict(id=site,nom="Site Delta")])
        if method == "POST" and protected and path == '/rest/v1/rpc/marketplace_offre_stock_disponible':
            if json.loads(data) == dict(p_produit=item,p_pharmacie=site):
                print('MATCH offer',flush=True)
                return self.send([dict(quantite=5,prix=900)])
            return self.send({},403)
        if method == "GET" and path.startswith('/rest/v1/'):
            return self.send([])
        return self.send({},404)

    do_GET = do_POST = serve

ThreadingHTTPServer(('127.0.0.1',3000),Service).serve_forever()
