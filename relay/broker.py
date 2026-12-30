"""Notification broker v1. One serialized worker per authority; no public send route."""
import json
import re
import time
from dataclasses import dataclass
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, build_opener, HTTPRedirectHandler
from engine import Engine, Scope, PRODUCTS, BOOK, require, tag, Denied

HANDLE = re.compile("[a-f0-9]{32}")
PROJECT = re.compile("[a-z][a-z0-9-]{4,28}[a-z0-9]")
SENDER = "naxa-notifications@naxa-fcm-sender.iam.gserviceaccount.com"
FCM = "https://www.googleapis.com/auth/firebase.messaging"


@dataclass(frozen=True)
class Target:
    app: str
    project: str
    package: str
    sender: str  # verified project number, not a device token


def routes(rows):
    require(len(rows) == len(PRODUCTS))
    for key in ("app", "project", "package", "sender"):
        require(len({getattr(t, key) for t in rows}) == len(rows))
    for t in rows:
        require(t.app in PRODUCTS and t.package == BOOK[t.app]["package"]
                and PROJECT.fullmatch(t.project) and re.fullmatch("[1-9][0-9]{4,19}", t.sender))
    return {t.app: t for t in rows}


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def workload(provider, projected_file):
    """Trusted deployment inputs only. No JSON service key or default identity fallback."""
    from google.auth import identity_pool
    from google.auth.transport.requests import Request as Refresh
    require(re.fullmatch(r"//iam\.googleapis\.com/projects/\d+/locations/global/"
                         r"workloadIdentityPools/[a-z0-9-]+/providers/[a-z0-9-]+", provider))
    require(Path(projected_file).is_absolute())
    account = "https://iamcredentials.googleapis.com/v1/projects/-/serviceAccounts/"
    credentials = identity_pool.Credentials(
        audience=provider, subject_token_type="urn:ietf:params:oauth:token-type:jwt",
        token_url="https://sts.googleapis.com/v1/token",
        service_account_impersonation_url=account + SENDER + ":generateAccessToken",
        credential_source={"file": str(projected_file), "format": {"type": "text"}},
        scopes=[FCM], service_account_impersonation_options={"token_lifetime_seconds": 600})
    def obtain():
        if not credentials.valid:
            credentials.refresh(Refresh())
        require(credentials.valid)
        return credentials.token
    return obtain


class HttpV1:
    """Production transport closed except for a single server-pinned synthetic installation."""
    def __init__(self, pins, credentials, pilot=None):
        self.pins = routes(pins)
        self.credentials = credentials
        self.pilot = pilot
        self.http = build_opener(NoRedirect)

    def post(self, target, scope, token, message, still_valid):
        require(self.pins.get(scope.app) == target and scope.app == "my-naxa"
                and self.pilot == tag(scope.__dict__) and target.package == message["android"]["restricted_package_name"]
                and set(message) == {"data","android"} and set(message["data"]) == {"v","notice"}
                and set(message["android"]) == {"priority","ttl","restricted_package_name"}
                and message["data"]["v"] == "1" and HANDLE.fullmatch(message["data"]["notice"]))
        prefix = "projects/" + target.project + "/messages/"
        url = "https://fcm.googleapis.com/v1/" + prefix[:-1] + ":send"
        try:
            bearer = self.credentials()
            # Refresh can block. Re-read scope and remaining lifetime after obtaining the short-lived token.
            ttl = still_valid()
            require(ttl > 0)
            message["android"]["ttl"] = str(ttl) + "s"
            req = Request(url, data=json.dumps({"message": dict(message,token=token)}).encode(),
                          headers={"Authorization":"Bearer " + bearer, "Content-Type":"application/json"})
            with self.http.open(req, timeout=7) as response:
                name = json.loads(response.read(4096)).get("name","")
                if response.status == 200 and name.startswith(prefix) and len(name) > len(prefix):
                    return "accepted", 0
                return "unknown", 60
        except HTTPError as e:
            if e.code == 429 or 500 <= e.code < 600:
                delay = e.headers.get("Retry-After","")
                return "retry", max(60,int(delay) if delay.isdigit() and len(delay)<10 else 60)
            if e.code == 404:
                try:
                    errors = json.loads(e.read(8192))["error"]["details"]
                    if any(row.get("errorCode") == "UNREGISTERED" for row in errors):
                        return "retire", 0
                except Exception:
                    pass
            return "rejected", 0
        except (TimeoutError, URLError, ValueError):
            return "unknown", 60


@dataclass(repr=False)
class Binding:
    subject: Scope
    token: str
    categories: frozenset
    until: int


class Broker(Engine):
    """The host verifies bearer, audience, session, terminal, installation possession and current site.
    authority.admit returns a hard deadline in epoch seconds. The host owns facts and object rights.
    Worker-local tokens disappear on restart. Rebinding requires fresh proof and consent.
    """
    def __init__(self, path, authority, pins, transport, clock=time.time, limit=30, project_limit=300):
        super().__init__(path, authority, clock, limit)
        self.pins = routes(pins)
        require(all(authority.approved(t) is True for t in self.pins.values()))
        self.transport = transport
        self.devices = {}
        self.project_limit = project_limit
        self.db.execute("create table if not exists ownership(device text primary key, scope text)")
        self.db.execute("create table if not exists owners(tokenhash text primary key, device text)")

    def retire(self, s):
        self.revoke(s)
        self.devices.pop(tag(s.__dict__), None)
        with self.lock():
            self.db.execute("delete from owners where device=? and device in (select device from ownership where scope=?)", (tag(s.app,s.installation),tag(s.__dict__)))

    def sweep(self):
        for b in list(self.devices.values()):
            if self.clock() >= b.until or not self.authority.live(b.subject):
                self.retire(b.subject)
        self.purge()

    def register(self,s,token,categories):
        target = self.pins[s.app]
        require(self.authority.approved(target) is True)
        require(isinstance(token,str) and re.fullmatch("[A-Za-z0-9_:.\\-]{20,4096}",token))
        valid = {r["category"] for r in BOOK[s.app]["rules"].values()}
        require(isinstance(categories,list) and 0 < len(categories) == len(set(categories))
                and set(categories) <= valid)
        expiry = self.authority.admit(s,target,token,frozenset(categories))
        require(type(expiry) is int and self.clock() < expiry and self.authority.live(s))
        device, key = tag(s.app,s.installation), tag(s.__dict__)
        with self.lock():
            require(not self.db.execute("select 1 from retired where scope=?", (key,)).fetchone())
            self.db.execute("insert or ignore into ownership values(?,?)",(device,key))
            require(self.db.execute("select scope from ownership where device=?",(device,)).fetchone()[0]==key)
            self.db.execute("delete from owners where device=?", (device,))
            self.db.execute("insert or ignore into owners values(?,?)",(tag(token),device))
            require(self.db.execute("select device from owners where tokenhash=?",(tag(token),)).fetchone()[0]==device)
        self.devices[key] = Binding(s,token,frozenset(categories),expiry)

    def check(self,s,ref):
        b = self.devices.get(tag(s.__dict__))
        require(self.authority.approved(self.pins[s.app]) is True and b and b.until > self.clock() and self.authority.live(s))
        rule,key,deadline = super().check(s,ref)
        require(rule["category"] in b.categories)
        return rule,key,min(deadline,b.until)

    def handle(self,session,body):
        require(isinstance(body,dict))
        op = body["action"]
        install = body["installation"]
        require(HANDLE.fullmatch(install))
        s = self.authority.session(session,install)
        require(isinstance(s,Scope) and s.installation == install and s.app in self.pins
                and type(s.epoch)==int and s.epoch>0)
        base = {"installation","action"}
        if op=="register":
            require(set(body)==base|{"token","categories"})
            self.register(s,body["token"],body["categories"])
        elif op=="revoke":
            require(set(body)==base)
            self.retire(s)
        else:
            require(op in ("display","open") and set(body)==base|{"notice"} and HANDLE.fullmatch(body["notice"]))
            h = body["notice"]
            _,rule,deadline = self._read(s,h,("pending","lease","sent"))
            remaining = int(deadline-self.clock())
            require(remaining > 0)
            self.resolve(s,h,tap=op=="open")
            extra = {"screen":rule["screen"]} if op=="open" else {"remaining":remaining}
            return dict(ok=True,category=rule["category"],**extra)
        return {"ok":True}

    def product_endpoint(self,session,raw):
        # Called only in the local authenticated product gateway. Never serialize exceptions.
        try:
            def strict(pairs):
                require(len(dict(pairs))==len(pairs))
                return dict(pairs)
            require(len(raw)<=8192)
            return 200,self.handle(session,json.loads(raw,object_pairs_hook=strict))
        except (Denied,ValueError,KeyError,TypeError):
            return 403,{"ok":False}
        except Exception:
            return 503,{"ok":False}

    def deliver(self,s,h):
        now = int(self.clock())
        target = self.pins[s.app]
        binding = self.devices.get(tag(s.__dict__))
        with self.lock():
            row,rule,deadline = self._read(s,h,("pending","lease"))
            require(row["next"]<=now and row["attempts"]<5)
            self.db.execute("delete from budget where slot<?",(now//60-1,))
            for ident,limit in [(row["device"],self.limit),(tag(target.project),self.project_limit)]:
                self.db.execute("insert into budget values(?,?,1) on conflict(device,slot) do update set n=n+1",
                                (ident,now//60))
                require(self.db.execute("select n from budget where device=? and slot=?",(ident,now//60)).fetchone()[0]<=limit)
            attempt = row["attempts"]+1
            self.db.execute("update queue set state='lease',attempts=?,next=? where handle=?",(attempt,now+60,h))
        def refresh():
            require(self.devices.get(tag(s.__dict__)) is binding)
            _,current,end = self._read(s,h,("lease",))
            require(current==rule)
            return int(min(end,deadline)-self.clock())
        msg = {"data":{"v":"1","notice":h},
               "android":{"priority":rule["priority"],"restricted_package_name":target.package,"ttl":str(deadline-now)+"s"}}
        try:
            require(refresh()>0)
            result,delay = self.transport.post(target,s,binding.token,msg,refresh)
        except Denied:
            result,delay = "refused",0
        except Exception:
            result,delay = "unknown",60
        if result=="retire":
            self.retire(s)
            return "revoked"
        state = "sent" if result=="accepted" else "pending" if result in ("retry","unknown") and attempt<5 else "dead"
        with self.lock():
            self.db.execute("update queue set state=?,next=? where handle=? and state='lease' and attempts=?",
                            (state,int(self.clock())+max(delay,5*2**attempt),h,attempt))
            return self.db.execute("select state from queue where handle=?",(h,)).fetchone()[0]

    def pump(self):
        self.sweep()
        for binding in list(self.devices.values()):
            for h in self.resume(binding.subject):
                try:
                    self.deliver(binding.subject,h)
                except Denied:
                    continue
