"""Per-product ingress and private committed-event integration, for a serialized worker.
No user token crosses the product gateway. No HTTP route for publishing or accepting facts.
"""
import json
from dataclasses import dataclass
from engine import Scope, Fact, Grant, require, Denied, tag, BOOK
from broker import Broker, HANDLE


@dataclass(frozen=True)
class Lease:
    scope: Scope
    until: int
    verified: bool
    active: bool
    terminal_trusted: bool
    allowed_categories: frozenset


@dataclass(frozen=True)
class Decision:
    scope: Scope
    reference: str
    revision: int
    grant: Grant


class Authority:
    """Directory is injected by the authenticated product host, never resolved from the HTTP body."""
    def __init__(self,directory,clock):
        self.directory, self.clock = directory, clock
        self.snapshot = None

    def approved(self,t):
        return self.directory.target(t.app)==t

    def session(self,verified,installation):
        # A trusted middleware creates Scope after local authentication.
        require(isinstance(verified, Scope) and verified.installation == installation)
        return verified

    def lease(self,s):
        entry=self.directory.current(s)
        require(isinstance(entry,Lease) and entry.scope==s and entry.active is True and
                entry.verified is True and entry.terminal_trusted is True and
                type(entry.until) is int and entry.until>self.clock())
        return entry

    def live(self,s):
        try:
            self.lease(s)
            return True
        except Denied:
            return False

    def admit(self,s,t,token,categories):
        lease=self.lease(s)
        require(self.approved(t) and t.app==s.app and categories<=lease.allowed_categories)
        # Proof from the installation registry, never trust the posted registration token by itself.
        require(self.directory.owns(s,t,tag(token)) is True)
        return lease.until

    def fact(self,app,org,site,ref):
        self.snapshot=None
        event=self.directory.committed(app,org,site,ref)
        require(isinstance(event,Fact))
        self.snapshot=(app,org,site,ref,event)
        return event

    def right(self,s,ref,category):
        snapshot,self.snapshot = self.snapshot,None
        require(snapshot and snapshot[:4]==(s.app,s.org,s.site,ref))
        lease=self.lease(s)
        require(category in lease.allowed_categories)
        fact=snapshot[4]
        d=self.directory.decision(s,ref,fact)
        require(isinstance(d,Decision) and d.scope==s and d.reference==ref and
                d.revision==fact.revision and isinstance(d.grant,Grant) and d.grant.until<=lease.until)
        return d.grant


class Ingress:
    """WSGI callable mounted behind the host's trusted session middleware. TLS terminates there."""
    def __init__(self,broker,app):
        require(app in broker.pins)
        self.broker,self.app=broker,app

    def __call__(self,env,respond):
        status,data=403,{"ok":False}
        try:
            require(env.get("REQUEST_METHOD")=="POST" and env.get("wsgi.url_scheme")=="https"
                    and env.get("PATH_INFO")=="/functions/v1/naxa-notices-v1"
                    and not env.get("QUERY_STRING") and not env.get("HTTP_TRANSFER_ENCODING")
                    and env.get("CONTENT_TYPE","").split(";")[0].strip()=="application/json")
            session=env.get("naxa.verified.scope")
            require(isinstance(session,Scope) and session.app==self.app)
            length=int(env.get("CONTENT_LENGTH","0"))
            require(0<length<=8192)
            raw=env["wsgi.input"].read(length)
            require(len(raw)==length)
            status,data=self.broker.product_endpoint(session,raw)
        except (Denied,ValueError,KeyError,TypeError):
            pass
        except Exception:
            status=503
        payload=json.dumps(data,separators=(",",":")).encode()
        respond({403:"403 Forbidden",503:"503 Service Unavailable",200:"200 OK"}[status],
                [("Content-Type","application/json"),("Cache-Control","no-store"),
                 ("Content-Length",str(len(payload)))])
        return [payload]


def committed(broker,app,org,site,reference):
    """Use from the product outbox after commit. Scope and audience are re-read by the broker."""
    require(app in broker.pins and HANDLE.fullmatch(reference))
    count=0
    for item in list(broker.devices.values()):
        s=item.subject
        if (s.app,s.org,s.site)!=(app,org,site):
            continue
        try:
            broker.enqueue(s,reference)
            count+=1
        except Denied:
            continue
    return count
