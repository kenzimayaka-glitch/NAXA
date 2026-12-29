"""Services transport port for the common queue. Isolated SQLite acceptance only.

No provider SDK, service account, raw tokens, Android credentials or dispatch loop.
The product authority owns the vault. Tickets and principal data stay in memory.
One SQLite file per reviewed partition, one connection per worker.
"""
from contextlib import contextmanager
from dataclasses import asdict, dataclass
from hashlib import sha256
import json
import sqlite3
from uuid import UUID, uuid4

APP = "naxa-services"
KINDS = frozenset(("sale_confirmed", "payment_confirmed", "appointment_reminder",
                   "pressing_ready", "stock_threshold", "subscription_expiry",
                   "device_registered", "security_alert", "information", "ai_coaching"))


class Closed(Exception):
    pass


def require(valid):
    if not valid:
        raise Closed("Unavailable")


def opaque(value):
    try:
        return type(value) is str and str(UUID(value)) == value and UUID(value).version == 4
    except ValueError:
        return False


def pin(*values):
    return sha256(json.dumps(values, sort_keys=True, separators=(",", ":")).encode()).hexdigest()


@dataclass(frozen=True)
class Lease:
    environment: str
    app: str
    organisation: str
    site: str
    member: str
    device: str
    session: str
    profile: str
    generation: int
    expires: int
    consent: bool

    def check(self, now):
        require(self.environment == "lab" and self.app == APP and self.consent is True)
        require(all(opaque(v) for v in (self.organisation, self.site, self.member,
                    self.device, self.session, self.profile)))
        require(type(self.generation) is int and self.generation > 0)
        require(type(self.expires) is int and now < self.expires)
        return self

    @property
    def scope(self):
        fields=asdict(self)
        del fields["consent"]  # authority is re-read on each use, including withdrawals
        return pin(fields)


class ServicesPort:
    def __init__(self, file, authority, now):
        self.authority, self.now = authority, now
        self.provider = p = authority.provider
        # Deliberately no production profile and no alias for an admitted product.
        require(p.environment == "lab" and p.app == APP and p.package == "invalid.lab.services")
        require(p.drive_scope == p.drive_approval == "")
        self.db = sqlite3.connect(file, timeout=8, isolation_level=None)
        self.db.executescript("""
            PRAGMA foreign_keys=ON;
            PRAGMA synchronous=FULL;
            CREATE TABLE IF NOT EXISTS ns_partition(singleton INTEGER PRIMARY KEY CHECK(singleton=1), pin TEXT NOT NULL);
            CREATE TABLE IF NOT EXISTS ns_binding(
                device TEXT PRIMARY KEY, generation INTEGER NOT NULL, scope TEXT NOT NULL,
                binding TEXT NOT NULL UNIQUE, enabled INTEGER NOT NULL CHECK(enabled IN (0,1)));
            CREATE TABLE IF NOT EXISTS ns_receipt(
                delivery TEXT PRIMARY KEY, scope TEXT NOT NULL, binding TEXT NOT NULL,
                kind TEXT NOT NULL, expires INTEGER NOT NULL, phase TEXT NOT NULL
                CHECK(phase IN ('accepted_lab','opened','revoked')));
        """)
        try:
            with self.transaction():
                fingerprint = pin(asdict(p))
                self.db.execute("INSERT OR IGNORE INTO ns_partition VALUES(1,?)", (fingerprint,))
                require(self.db.execute("SELECT pin FROM ns_partition").fetchone() == (fingerprint,))
        except BaseException:
            self.close()
            raise

    def close(self):
        self.db.close()

    @contextmanager
    def transaction(self):
        self.db.execute("BEGIN IMMEDIATE")
        try:
            yield
            self.db.commit()
        except BaseException:
            self.db.rollback()
            raise

    def _binding(self, lease):
        row = self.db.execute("SELECT binding FROM ns_binding WHERE device=? AND generation=? AND scope=? AND enabled=1",
                              (pin(lease.device), lease.generation, lease.scope)).fetchone()
        require(row is not None)
        return row[0]

    def _retire(self, binding):
        self.db.execute("UPDATE ns_receipt SET phase='revoked' WHERE binding=? AND phase='accepted_lab'", (binding,))
        self.db.execute("UPDATE ns_binding SET enabled=0 WHERE binding=?", (binding,))

    def register_push_token_v2(self, ticket):
        # Product port calls this AFTER checking its own vault registration.
        with self.transaction():
            lease = self.authority.registration(ticket).check(self.now())
            device = pin(lease.device)
            old = self.db.execute("SELECT generation,scope,binding,enabled FROM ns_binding WHERE device=?", (device,)).fetchone()
            if old and old[0] == lease.generation:
                require(old[1] == lease.scope and old[3] == 1)
                binding = old[2]
            else:
                if old:
                    require(lease.generation > old[0])
                    self._retire(old[2])
                binding = str(uuid4())
                self.db.execute("INSERT OR REPLACE INTO ns_binding VALUES(?,?,?,?,1)",
                                (device,lease.generation,lease.scope,binding))
        return {"ok":True,"result":{"registered":True,"binding_id":binding}}

    def revoke(self, ticket):
        with self.transaction():
            # Withdrawal still works when the consent bit has already been removed.
            current = self.authority.revocation(ticket)
            require(current.environment == "lab" and current.app == APP and self.now() < current.expires)
            self._retire(self._binding(current))

    def accept(self, ticket, eid, e, data, ttl):
        # Common transport signature. No title, address or routing instructions accepted.
        require(opaque(eid) and data == {"app_id":APP,"notification_id":eid})
        require(type(ttl) is int and 0 < ttl <= 120 and e.kind in KINDS)
        with self.transaction():
            lease = self.authority.delivery(ticket,eid,e).check(self.now())
            subject = e.subject
            tenant = subject.tenant
            require((lease.environment,lease.app,lease.organisation,lease.site,lease.member,
                     lease.device,lease.generation) == (tenant.environment,tenant.app,
                     tenant.organisation,tenant.site,subject.user,e.installation,e.generation))
            binding = self._binding(lease)
            end = min(lease.expires,e.expires,self.now()+ttl)
            require(self.now() < end)
            cur = self.db.execute("INSERT OR IGNORE INTO ns_receipt VALUES(?,?,?,?,?,'accepted_lab')",
                                  (eid,lease.scope,binding,e.kind,end))
            if not cur.rowcount:
                row = self.db.execute("SELECT scope,binding,kind,expires,phase FROM ns_receipt WHERE delivery=?", (eid,)).fetchone()
                require(row[:3] == (lease.scope,binding,e.kind) and self.now()<row[3] and row[4]=="accepted_lab")
        return eid

    def _current(self, ticket, eid, opening):
        require(opaque(eid))
        row = self.db.execute("SELECT scope,binding,kind,expires,phase FROM ns_receipt WHERE delivery=?", (eid,)).fetchone()
        require(row is not None and row[4]=="accepted_lab")
        lease = self.authority.current(ticket,eid,row[2],opening).check(self.now())
        require(lease.scope == row[0] and self._binding(lease) == row[1] and self.now()<row[3])
        return row

    def preview(self, ticket, eid):
        # Local assertion of the data-only envelope. No provider call.
        with self.transaction():
            row = self._current(ticket,eid,False)
            ttl = row[3]-self.now()
            require(0 < ttl <= 120)
            return {"android":{"ttl":str(ttl)+"s"},"data":{"app_code":APP,"binding_id":row[1],
                     "notification_id":eid,"event_code":row[2]}}

    def resolve_push_v2(self, ticket, request):
        require(set(request)=={"action","app_code","binding_id","notification_id"})
        require(request["app_code"]==APP and request["action"]=="resolve_push_v2")
        eid = request["notification_id"]
        with self.transaction():
            row = self._current(ticket,eid,True)
            require(row[1]==request["binding_id"])
            require(self.db.execute("UPDATE ns_receipt SET phase='opened' WHERE delivery=? AND phase='accepted_lab' AND expires>?",
                                    (eid,self.now())).rowcount==1)
        return {"ok":True,"result":{"allowed":True,"notification_id":eid,"binding_id":row[1]}}
