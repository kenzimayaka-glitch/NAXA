"""Only temporary databases, fictitious principals and in-process authority."""
import concurrent.futures
import tempfile
import threading
import unittest
from dataclasses import dataclass, replace
from uuid import uuid4

from services_port import APP, Closed, Lease, ServicesPort, require


def new():
    return str(uuid4())


@dataclass(frozen=True)
class Provider:
    environment: str = "lab"
    app: str = APP
    package: str = "invalid.lab.services"
    project: str = "synthetic-A"
    drive_scope: str = ""
    drive_approval: str = ""


@dataclass(frozen=True)
class Tenant:
    environment: str
    app: str
    organisation: str
    site: str


@dataclass(frozen=True)
class Subject:
    tenant: Tenant
    user: str


@dataclass(frozen=True)
class Event:
    subject: Subject
    kind: str
    installation: str
    generation: int
    expires: int


class Authority:
    provider = Provider()

    def __init__(self):
        self.lease = Lease("lab", APP, new(), new(), new(), new(), new(), new(), 1, 1000, True)
        t = Tenant("lab", APP, self.lease.organisation, self.lease.site)
        self.e = Event(Subject(t,self.lease.member),"appointment_reminder",self.lease.device,1,120)
        self.eid = new()
        self.active = True

    def registration(self,ticket):
        require(ticket=="client" and self.active)
        return self.lease

    def revocation(self,ticket):
        return self.registration(ticket)

    def delivery(self,ticket,eid,e):
        require(self.active and ticket=="worker" and eid==self.eid and self.e==e)
        return self.lease

    def current(self,ticket,eid,kind,opening):
        require(self.active and ticket==("client" if opening else "worker"))
        require(eid==self.eid and self.e.kind==kind)
        return self.lease


class DurablePortTest(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.file=self.tmp.name+"/lab.sqlite"
        self.clock=10
        self.a=Authority()
        self.p=self.port()
        self.binding=self.p.register_push_token_v2("client")["result"]["binding_id"]
        self.request=dict(action="resolve_push_v2",app_code=APP,binding_id=self.binding,notification_id=self.a.eid)
        self.msg=dict(app_id=APP,notification_id=self.a.eid)

    def port(self):
        p=ServicesPort(self.file,self.a,lambda:self.clock)
        self.addCleanup(p.close)
        return p

    def deliver(self,p):
        return p.accept("worker",self.a.eid,self.a.e,self.msg,110)

    def test_resume(self):
        self.deliver(self.p)
        self.p.close()
        p=self.port()
        self.clock=60
        self.assertEqual(self.binding,p.register_push_token_v2("client")["result"]["binding_id"])
        self.assertEqual(self.deliver(p),self.a.eid)
        e=p.preview("worker",self.a.eid)
        self.assertEqual(e["android"],{"ttl":"60s"})
        self.assertEqual(set(e["data"]),{"app_code","notification_id","binding_id","event_code"})
        self.assertEqual(e["data"]["binding_id"],self.binding)
        self.assertTrue(p.resolve_push_v2("client",self.request)["result"]["allowed"])
        p.close()
        with self.assertRaises(Closed):self.port().resolve_push_v2("client",self.request)
        with self.assertRaises(Closed):self.deliver(self.port())

    def test_concurrent(self):
        gate=threading.Barrier(2)
        def worker():
            p=ServicesPort(self.file,self.a,lambda:self.clock)
            try:
                gate.wait(5)
                self.deliver(p)
                gate.wait(5)
                try:return p.resolve_push_v2("client",self.request)["ok"]
                except Closed:return False
            finally:p.close()
        with concurrent.futures.ThreadPoolExecutor(2) as pool:
            verdict=list(pool.map(lambda _:worker(),range(2)))
        self.assertEqual(sum(verdict),1)
        self.assertEqual(self.p.db.execute("select count(*) from ns_receipt").fetchone()[0],1)

    def test_rotation_and_rollback(self):
        self.deliver(self.p)
        old=self.a.lease
        self.a.lease=replace(old,session=new(),profile=new(),generation=2)
        self.assertNotEqual(self.binding,self.p.register_push_token_v2("client")["result"]["binding_id"])
        with self.assertRaises(Closed): self.p.resolve_push_v2("client",self.request)
        self.a.lease=old
        with self.assertRaises(Closed):self.port().register_push_token_v2("client")

    def test_revocation_survives_restart(self):
        self.deliver(self.p)
        self.a.lease=replace(self.a.lease,consent=False)
        self.p.revoke("client")
        self.a.lease=replace(self.a.lease,consent=True)
        p=self.port()
        with self.assertRaises(Closed):p.resolve_push_v2("client",self.request)
        with self.assertRaises(Closed):p.register_push_token_v2("client")

    def test_recheck_each_field(self):
        self.deliver(self.p)
        initial=self.a.lease
        for field in ["organisation","member","device","session","profile","site"]:
            self.a.lease=replace(initial,**{field:new()})
            with self.assertRaises(Closed):self.p.resolve_push_v2("client",self.request)
        self.a.lease=initial
        with self.assertRaises(Closed):self.p.resolve_push_v2("worker",self.request)
        self.a.active=False
        with self.assertRaises(Closed):self.p.resolve_push_v2("client",self.request)
        self.a.active=True
        self.clock=120
        with self.assertRaises(Closed):self.p.resolve_push_v2("client",self.request)

    def test_partition(self):
        for change in [dict(app="other"),dict(drive_scope="forbidden"),dict(environment="production"),
                       dict(package="cm.naxa.naxaservices"),dict(project="other-lab")]:
            self.a.provider=replace(Provider(),**change)
            with self.assertRaises(Closed): self.port()

    def test_wrong_data(self):
        for extra in ["route","recipient","title","body","token"]:
            with self.assertRaises(Closed):
                self.p.accept("worker",self.a.eid,self.a.e,{**self.msg,extra:"fake"},10)
        self.deliver(self.p)
        with self.assertRaises(Closed):self.p.resolve_push_v2("client",{**self.request,"route":"other"})
        with self.assertRaises(Closed):self.p.resolve_push_v2("client",{**self.request,"notification_id":new()})
        with self.assertRaises(Closed):self.p.resolve_push_v2("client",{**self.request,"binding_id":new()})

    def test_crash_before_commit(self):
        self.p.db.execute("""CREATE TRIGGER interrupted BEFORE INSERT ON ns_receipt
                            BEGIN SELECT RAISE(ABORT,'simulated'); END""")
        import sqlite3
        with self.assertRaises(sqlite3.IntegrityError):self.deliver(self.p)
        self.p.db.execute("DROP TRIGGER interrupted")
        self.assertEqual(self.p.db.execute("select count(*) from ns_receipt").fetchone()[0],0)
        self.assertEqual(self.deliver(self.port()),self.a.eid)
