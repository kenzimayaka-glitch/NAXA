"""No Google or Firebase network. Use only synthetic projected identity and HTTP responses."""
import json
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from datetime import datetime, timedelta, timezone
from unittest.mock import patch
from urllib.parse import parse_qs
from types import SimpleNamespace
from broker import Denied,FCM,SENDER
from test_gateway import Directory,Scope,now
from runtime import bind,Permit


class Federation(unittest.TestCase):
    def setUp(self):
        self.s=Scope("my-naxa","org","nord","staff","d"*32,1)
        self.d=Directory(self.s)
        self.d.project_verified=lambda t,a: a==SENDER
        self.d.workload_verified=lambda p,a: p==self.provider and a==SENDER
        self.p=Permit(self.s,True,now+300)
        self.d.pilot_verified=lambda p:p==self.p
        self.provider="//iam.googleapis.com/projects/123456789/locations/global/workloadIdentityPools/pool-lab/providers/id-lab"
        self.tmp=TemporaryDirectory()
        self.file=Path(self.tmp.name)/"subject"
        self.file.write_text("synthetic.projection.only")
        self.clock=now
    def tearDown(self): self.tmp.cleanup()
    def attach(self,p):
        return bind(self.d,":memory:",self.provider,self.file,p,lambda:self.clock)
    def test_gate(self):
        broker,ingress=self.attach(None)
        self.assertEqual(len(ingress),14)
        with self.assertRaises(Denied):broker.transport.credentials()
        broker.db.close()
        for p in [Permit(self.s,False,now+300),Permit(self.s,True,now+401),Permit(self.s,True,now-1)]:
            with self.assertRaises(Denied):self.attach(p)
        self.d.project_verified=lambda t,a:t.app!="edu"
        with self.assertRaises(Denied):self.attach(self.p)
    def test_sts_and_iam(self):
        seen=[]
        def respond(*args,**kw):
            url=kw.get("url") or args[0]
            body=kw["body"]
            seen.append(url)
            if len(seen)==1:
                self.assertEqual(url,"https://sts.googleapis.com/v1/token")
                fields=parse_qs(body.decode())
                self.assertEqual(fields["audience"],[self.provider])
                self.assertEqual(fields["subject_token"],["synthetic.projection.only"])
                self.assertEqual(fields["scope"],["https://www.googleapis.com/auth/iam"])
                data=dict(access_token="fake-sts",expires_in=600,token_type="Bearer")
            else:
                self.assertEqual(url,"https://iamcredentials.googleapis.com/v1/projects/-/serviceAccounts/"+SENDER+":generateAccessToken")
                spec=json.loads(body)
                self.assertEqual(spec["scope"],[FCM])
                self.assertEqual(spec["lifetime"],"600s")
                expiry=datetime.now(timezone.utc)+timedelta(seconds=600)
                data=dict(accessToken="fake-provider",expireTime=expiry.strftime("%Y-%m-%dT%H:%M:%SZ"))
            return SimpleNamespace(status=200,data=json.dumps(data).encode(),headers={})
        with patch("google.auth.transport.requests.Request",return_value=respond):
            b,_=self.attach(self.p)
            self.assertEqual(b.transport.credentials(),"fake-provider")
            self.assertEqual(len(seen),2)
            self.clock=now+300
            with self.assertRaises(Denied): b.transport.credentials()
            b.db.close()
