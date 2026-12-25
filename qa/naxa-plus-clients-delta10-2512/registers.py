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
        roles={'admin':('1','22'),'promoteur':('2','24'),'comptable':('3','Delta comptabilite'),'pharmacien':('4','Delta pharmacie')}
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
            p=dict(active=True,ageVerified=True,role=role,activeRole=role,activeWorkspace='admin' if role=='admin' else 'pharmacy')
            if role!='admin':
                p['activePharmacyId']=site
            return self.send(dict(user=dict(id=uid),profile=p))
        if method=='POST' and role=='comptable' and path=='/rest/v1/rpc/compta_scope_autorise' and json.loads(data)=={'p_pharmacie':site}:
            return self.send(True)
        if method=='GET' and role in ('comptable','pharmacien') and path=='/rest/v1/'+role+'_service_sessions':
            if query.get(role+'_id')==['eq.'+uid] and query.get('pharmacie_id')==['eq.'+site]:
                print('MATCH',role,uid,site,path,flush=True)
                return self.send([dict(id=item,started_at='2026-12-24T07:30:00Z',ended_at=None,start_note=label,end_note=None)])
            return self.send({},403)
        if role=='promoteur':
            if method=='POST' and path=='/rest/v1/rpc/my_pharmacies':
                return self.send([site])
            if method=='GET' and path=='/rest/v1/pharmacies':
                if query.get('id')==['in.('+site+')']:
                    print('FILTER OK',flush=True)
                    return self.send([dict(id=site,nom='Officine Delta',actif=True,ville='Test')])
                print('FILTER INVALID',query.get('id'),flush=True)
                return self.send({},400)
        if method=='GET' and role in ('admin','promoteur') and path=='/rest/v1/naxa_delivery_missions':
            if query.get('pharmacie_id')==(['eq.'+site] if role=='promoteur' else None):
                print('MATCH',role,uid,path,flush=True)
                return self.send([dict(id=item,statut='accepted',ready_at='2026-12-'+label+'T11:00:00Z',accepted_at='2026-12-'+label+'T11:55:00Z')])
            return self.send({},403)
        if method=='GET' and path.startswith('/rest/v1/'):
            return self.send([])
        return self.send({},404)
    do_GET=do_POST=serve

ThreadingHTTPServer(('127.0.0.1',3000),Service).serve_forever()
