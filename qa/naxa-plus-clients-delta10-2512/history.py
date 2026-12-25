from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler
from urllib.parse import urlsplit, parse_qs
import json

user = '30000000-0000-4000-8000-000000000001'
site = '40000000-0000-4000-8000-000000000002'
item = '50000000-0000-4000-8000-000000000003'

class Service(BaseHTTPRequestHandler):
    protocol_version="HTTP/1.1"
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
        roles={'client':('1','Delta patient'),'livreur':('2','Secteur Delta'),'comptable':('3','Delta comptabilite'),'pharmacien':('4','Delta pharmacie')}
        if method=='POST' and path=='/api/v1/auth/native-login':
            payload=json.loads(data)
            role=payload.get('identity','').split('@')[0]
            if role in roles and payload==dict(identity=role+'@example.invalid',password='fixture'):
                return self.send(dict(access_token='fixture-'+role,refresh_token='fixture-refresh'))
            return self.send({},403)
        role=self.headers.get('Authorization','').removeprefix('Bearer fixture-')
        if role not in roles:
            return self.send({},403)
        digit,label=roles[role]
        uid=user[:-1]+digit
        print(role,method,path,flush=True)
        if method=='GET' and path=='/api/v1/auth/session':
            p=dict(active=True,ageVerified=True,role=role,activeRole=role,activeWorkspace='client' if role=='client' else 'pharmacy')
            if role!='client':
                p['activePharmacyId']=site
            return self.send(dict(user=dict(id=uid),profile=p))
        if method=='GET' and role=='comptable' and path=='/rest/v1/notifications':
            return self.send([dict(id=item,user_id=uid,type='naxa_service_closing',titre='Cloture Delta',corps='Service de démonstration',related_entity_id=site,created_at='2026-12-24T16:00:00Z')])
        if method=='POST' and role=='comptable' and path=='/rest/v1/rpc/naxa_service_report_read' and json.loads(data)=={'p_report':site}:
            return self.send(dict(pharmacie='Site de formation Delta',personnel='Comptabilite',phase='closing',occurred_at='2026-12-24T16:00:00Z',metrics=dict(duree_minutes=180,pauses_count=1)))
        if method=='POST' and role=='livreur' and path=='/rest/v1/rpc/naxa_delivery_my_missions' and not json.loads(data)['p_include_history']:
            return self.send([dict(id=item,reservation_id=site,statut='accepted',created_at='2026-12-24T16:00:00Z',adresse='Secteur Delta',quartier='Quartier de formation',frais_livraison=600)])
        if method=='GET' and path.startswith('/rest/v1/'):
            return self.send([])
        return self.send({},404)
    do_GET=do_POST=serve

ThreadingHTTPServer(('127.0.0.1',3000),Service).serve_forever()
