import unittest, json
from dataclasses import replace
from unittest.mock import Mock
from io import BytesIO
from engine import Fact, Grant
from broker import *

pins = [Target(a,"lab-fcm-"+a, BOOK[a]["package"],str(i+100001)) for i,a in enumerate(sorted(PRODUCTS))]
now = 1800000000
ref = "f"*32
class Lab:
    def __init__(self):
        self.t = now
        self.connected = self.granted = self.certified = True
        self.sent = []
        self.outcome = ("accepted",0)
    def approved(self,t): return self.certified and t in pins
    def live(self,s): return self.connected and s.org=="org" and s.site=="nord" and s.epoch==1
    def session(self,session,installation):
        require(session and self.live(session))
        return session
    def admit(self,s,t,token,categories):
        require(token==tag(s.__dict__) and t.app==s.app)
        return now+3600
    def fact(self,app,org,site,r):
        require(site=="nord" and org=="org" and r==ref)
        event = next(iter(BOOK[app]["rules"]))
        return Fact(event,1,now,"committed",True,BOOK[app]["rules"][event]["evidence"],True,True,True)
    def right(self,s,r,category):
        rule = next(iter(BOOK[s.app]["rules"].values()))
        return Grant(True,True,True,True,True,True,rule["audience"],self.granted,now+1800)
    def post(self,t,s,token,m,refresh):
        require(refresh()>0 and self.approved(t) and t.app==s.app and token==tag(s.__dict__))
        self.sent.append((t,m))
        return self.outcome


class Delivery(unittest.TestCase):
    def setUp(self):
        self.a = Lab()
        self.b = Broker(":memory:",self.a,pins,self.a,lambda:self.a.t,project_limit=2)
        self.s = Scope("my-naxa","org","nord","subject","0"*32,1)
    def tearDown(self): self.b.db.close()
    def call(self,s,op,expected=200,**kw):
        status,result = self.b.product_endpoint(s,json.dumps(dict(action=op,installation=s.installation,**kw)).encode())
        self.assertEqual(status,expected)
        return result
    def link(self,s):
        rule = next(iter(BOOK[s.app]["rules"].values()))
        self.call(s,"register",categories=[rule["category"]],token=tag(s.__dict__))
        return self.b.enqueue(s,ref)
    def test_all_routes(self):
        for i,p in enumerate(pins):
            s=replace(self.s,app=p.app,installation=f"{i:032x}")
            h=self.link(s)
            self.assertEqual(self.b.enqueue(s,ref),h)
            self.assertEqual(self.b.deliver(s,h),"sent")
            t,m=self.a.sent[-1]
            self.assertEqual((t,m["android"]["restricted_package_name"]),(p,p.package))
            self.assertEqual(m["data"],dict(v="1",notice=h))
            self.assertNotIn("notification",m)
            self.call(s,"display",notice=h)
            self.call(s,"display",403,notice=h)
            self.call(replace(s,site="sud"),"open",403,notice=h)
            self.call(replace(s,principal="stranger"),"open",403,notice=h)
            opened=self.call(s,"open",notice=h)
            self.assertEqual(opened["screen"],next(iter(BOOK[s.app]["rules"].values()))["screen"])
            self.call(s,"open",403,notice=h)
            self.call(s,"revoke")
            self.assertNotIn(tag(s.__dict__),self.b.devices)
        self.assertEqual(len(self.a.sent),14)
        self.assertEqual(len(self.b.devices),0)
    def test_denials(self):
        s=self.s
        self.call(s,"register",403,categories=[],token=tag(s.__dict__))
        self.call(s,"register",403,categories=["mandats"],token="arbitrary"*4)
        self.call(s,"register",403,categories=["mandats"],token=tag(s.__dict__),site="sud")
        self.call(s,"enqueue",403)
        self.assertEqual(self.b.product_endpoint(s,b'{"action":"revoke","action":"display"}')[0],403)
        h=self.link(s)
        self.call(s,"display",403,notice=h)
        self.a.granted=False
        with self.assertRaises(Denied):self.b.deliver(s,h)
        self.a.granted=True
        self.a.certified=False
        with self.assertRaises(Denied):self.b.deliver(s,h)
        self.assertEqual(self.a.sent,[])
        self.a.connected=False
        self.b.sweep()
        self.assertFalse(self.b.devices)
    def test_retire(self):
        h=self.link(self.s)
        self.a.outcome=("retire",0)
        self.assertEqual(self.b.deliver(self.s,h),"revoked")
        self.call(self.s,"register",403,categories=["mandats"],token=tag(self.s.__dict__))
    def test_expiry(self):
        h=self.link(self.s)
        self.b.deliver(self.s,h)
        self.call(self.s,"display",notice=h)
        self.a.granted=False
        self.call(self.s,"open",403,notice=h)
        self.a.granted=True
        self.a.t+=1801
        self.call(self.s,"open",403,notice=h)
        self.a.t+=1800
        self.b.sweep()
        self.assertFalse(self.b.devices)
    def test_retry_budget(self):
        h=self.link(self.s)
        self.a.outcome=("retry",120)
        self.b.pump()
        self.a.t+=119
        self.b.pump()
        self.assertEqual(len(self.a.sent),1)
        self.a.outcome=("accepted",0)
        self.a.t+=1
        self.b.pump()
        self.assertEqual(len(self.a.sent),2)
        self.assertEqual(self.a.sent[1][1]["data"]["notice"],h)
        self.link(replace(self.s,installation="a"*32))
        self.link(replace(self.s,installation="b"*32))
        self.b.pump()
        self.assertEqual(len(self.a.sent),3)
        self.a.t+=60
        self.b.pump()
        self.assertEqual(len(self.a.sent),4)
    def test_registry(self):
        for invalid in [pins[:-1],pins+[pins[0]],[replace(pins[0],app="jobly")]+pins[1:],
                        [replace(pins[0],project=pins[1].project)]+pins[1:]]:
            with self.assertRaises(Denied):routes(invalid)
        with self.assertRaises(Denied):
            Broker(":memory:",self.a,[replace(pins[0],project="different-project")]+pins[1:],self.a)
    def test_http(self):
        h=self.link(self.s)
        c=HttpV1(pins,lambda:"synthetic",tag(self.s.__dict__))
        self.b.transport=c
        t=c.pins["my-naxa"]
        class Response(BytesIO): status=200
        def service(req,timeout):
            self.assertEqual(req.full_url,"https://fcm.googleapis.com/v1/projects/"+t.project+"/messages:send")
            self.assertEqual(req.get_header("Authorization"),"Bearer synthetic")
            msg=json.loads(req.data)["message"]
            self.assertEqual(msg["token"],tag(self.s.__dict__))
            self.assertEqual(msg["data"],{"v":"1","notice":h})
            self.assertEqual(msg["android"]["restricted_package_name"],t.package)
            return Response(json.dumps(dict(name="projects/"+t.project+"/messages/fake")).encode())
        c.http=Mock()
        c.http.open.side_effect=service
        self.assertEqual(self.b.deliver(self.s,h),"sent")
        self.assertEqual(c.http.open.call_count,1)
        other=replace(self.s,installation="d"*32)
        self.assertEqual(self.b.deliver(other,self.link(other)),"dead")
        self.assertEqual(c.http.open.call_count,1)
    def test_refresh_revoked(self):
        def refresh():
            self.a.granted=False
            return "synthetic"
        c=HttpV1(pins,refresh,tag(self.s.__dict__))
        c.http=Mock()
        self.b.transport=c
        self.assertEqual(self.b.deliver(self.s,self.link(self.s)),"dead")
        c.http.open.assert_not_called()
    def test_keyless(self):
        f=workload("//iam.googleapis.com/projects/123456789/locations/global/workloadIdentityPools/test-pool/providers/test-provider","/run/fixture.jwt")
        self.assertTrue(callable(f))
        with self.assertRaises(Denied):workload("invalid","/tmp/file")
if __name__=="__main__": unittest.main()
