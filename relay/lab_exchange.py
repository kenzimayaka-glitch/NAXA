"""Single-use Jobly fixture. Bind only loopback, with synthetic grants, no provider."""
from socketserver import TCPServer, StreamRequestHandler
from gateway import *
from test_gateway import Directory
from test_broker import Lab,pins,now,ref
from dataclasses import replace
from io import BytesIO

scope=None
fixture=None
broker=None
ingress=None
provider=Lab()

def dispatch(data):
    global scope, fixture, broker, ingress
    if data.get("bench")=="setup" and scope is None:
        scope=Scope("my-naxa","org","nord","staff",data["installation"],1)
        fixture=Directory(scope)
        fixture.code="ticket_attribue"
        broker=Broker(":memory:",Authority(fixture,lambda:now),pins,provider,lambda:now)
        ingress=Ingress(broker,"my-naxa")
        return dict(token=tag(scope.__dict__))
    if data.get("bench")=="event":
        fixture.code=data["code"]
        assert committed(broker,"my-naxa","org","nord",ref)==1
        broker.pump()
        return provider.sent[-1][1]["data"]
    if data.get("bench")=="withdraw":
        fixture.lease=replace(fixture.lease,allowed_categories=frozenset())
        return {"ok":True}
    if data.get("bench")=="finish":
        return {"empty":not broker.devices,"submissions":len(provider.sent)}
    payload=json.dumps(data).encode()
    env={"REQUEST_METHOD":"POST","PATH_INFO":"/functions/v1/naxa-notices-v1","wsgi.url_scheme":"https",
         "CONTENT_TYPE":"application/json","CONTENT_LENGTH":str(len(payload)),
         "wsgi.input":BytesIO(payload),"naxa.verified.scope":scope}
    return json.loads(ingress(env,lambda *_:None)[0])

class Handler(StreamRequestHandler):
    def handle(self):
        data=json.loads(self.rfile.readline(8192))
        self.wfile.write(json.dumps(dispatch(data)).encode()+b"\n")

with TCPServer(("127.0.0.1",18714),Handler) as listener:
    listener.serve_forever()
