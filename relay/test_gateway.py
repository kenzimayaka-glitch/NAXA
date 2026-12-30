import unittest
from io import BytesIO
from dataclasses import replace
from gateway import *
from broker import Target,PRODUCTS
from test_broker import pins,Lab,now,ref


class Directory:
    def __init__(self,s):
        self.lease=Lease(s,now+400,True,True,True,
            frozenset(r["category"] for r in BOOK[s.app]["rules"].values()))
        self.code="mandat_attribue"
        self.changed=False
    def current(self,s):return self.lease
    def target(self,app):return next(t for t in pins if t.app==app)
    def owns(self,s,t,fingerprint):return fingerprint==tag(tag(s.__dict__))
    def committed(self,app,org,site,reference):
        if (app,org,site,reference)==("my-naxa","org","nord",ref):
            return Fact(self.code,1,now,"committed",True,"committed:"+self.code)
    def decision(self,s,reference,event):
        r=BOOK[s.app]["rules"][event.code]
        g=Grant(True,True,True,True,True,True,r["audience"],True,now+300)
        return Decision(s,reference,2 if self.changed else 1,g)


class Host(unittest.TestCase):
    def setUp(self):
        self.s=Scope("my-naxa","org","nord","subject","4"*32,1)
        self.d=Directory(self.s)
        self.wire=Lab()
        self.b=Broker(":memory:",Authority(self.d,lambda:now),pins,self.wire,lambda:now)
        self.http=Ingress(self.b,"my-naxa")
    def tearDown(self):self.b.db.close()
    def request(self,action,status=200,env=None,**fields):
        data=json.dumps(dict(action=action,installation=self.s.installation,**fields)).encode()
        e={"wsgi.url_scheme":"https","REQUEST_METHOD":"POST","PATH_INFO":"/functions/v1/naxa-notices-v1",
           "CONTENT_TYPE":"application/json","CONTENT_LENGTH":str(len(data)),"wsgi.input":BytesIO(data),
           "naxa.verified.scope":self.s}
        e.update(env or {})
        received=[]
        out=self.http(e,lambda code,headers:received.append((int(code[:3]),dict(headers)["Cache-Control"])))
        self.assertEqual(received,[(status,"no-store")])
        return json.loads(out[0])
    def register(self):
        self.request("register",token=tag(self.s.__dict__),categories=list(self.d.lease.allowed_categories))
    def test_all_staff_events(self):
        self.register()
        self.assertEqual(len(BOOK[self.s.app]["rules"]),22)
        for code,r in BOOK[self.s.app]["rules"].items():
            self.d.code=code
            self.assertEqual(committed(self.b,self.s.app,"org","nord",ref),1)
            self.b.pump()
            _,m=self.wire.sent[-1]
            h=m["data"]["notice"]
            self.assertEqual(m["android"]["priority"],r["priority"])
            self.assertEqual(self.request("display",notice=h)["category"],r["category"])
            self.assertEqual(self.request("open",notice=h)["screen"],r["screen"])
        self.assertEqual(len(self.wire.sent),22)
        self.request("revoke")
        self.assertEqual(committed(self.b,self.s.app,"org","nord",ref),0)
    def test_boundaries(self):
        for env in [{"wsgi.url_scheme":"http"},{"HTTP_X_ROLE":"staff","naxa.verified.scope":None},
                    {"naxa.verified.scope":replace(self.s,app="finance")},{"QUERY_STRING":"extra=1"},
                    {"REQUEST_METHOD":"GET"},{"CONTENT_LENGTH":"8200"}]:
            self.request("revoke",403,env)
        self.register()
        for org,site in [("org","sud"),("different","nord")]:
            self.assertEqual(committed(self.b,self.s.app,org,site,ref),0)
        self.d.changed=True
        self.assertEqual(committed(self.b,self.s.app,"org","nord",ref),0)
        self.d.changed=False
        self.assertEqual(committed(self.b,self.s.app,"org","nord",ref),1)
        self.d.lease=replace(self.d.lease,terminal_trusted=False)
        self.b.pump()
        self.assertFalse(self.wire.sent)
        self.assertFalse(self.b.devices)
    def test_mandate_removed(self):
        self.register()
        committed(self.b,self.s.app,"org","nord",ref)
        self.b.pump()
        h=self.wire.sent[0][1]["data"]["notice"]
        self.request("display",notice=h)
        self.d.lease=replace(self.d.lease,allowed_categories=frozenset())
        self.request("open",403,notice=h)
        self.request("register",403,token=tag(self.s.__dict__),categories=["mandats"])
