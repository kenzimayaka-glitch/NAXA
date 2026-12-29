"""Offline policy experiment. No service endpoints, credentials, signing, network or mobile code.
A verifier result is a lab fact. It is never computed from a request parameter.
"""
import hashlib, json, os, secrets, sqlite3, tempfile, threading
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from dataclasses import dataclass,replace
from itertools import product

PUBLIC={"language","theme","accessibility","terms","offline_help"}
LIMITED={"ask_assistance","request_equipment_check"}
PROTECTED={"sale","declarative_payment","refund","stock","customer","ledger","offline_draft",
           "proof_export","staff","attendance","session","refresh","reset","write","read","device_bind"}
SIGNALS=("none","no_gms","outage","sideload_unlicensed","unevaluated","basic","device","strong")
# Independently established facts. All positive values are synthetic fixtures.
@dataclass(frozen=True)
class Facts:
    platform:str="none"
    provider:str="missing"
    credential:str="no_business_session"
    release:str="synthetic-reviewed"
    source_ok:bool=True
    account_ok:bool=True
    rights_ok:bool=True
    operational:bool=True
    known_bad:bool=False
    expired:bool=False
    approved_profile:bool=False
    full_native_verification:bool=False
    user_proof:bool=False
    approved_action:bool=False

def route(action,f):
    if type(action) is not str:return "deny"
    if action in PUBLIC:return "offline_only"
    if (f.source_ok is not True or f.account_ok is not True or f.rights_ok is not True or
        f.operational is not True or f.known_bad is not False or f.expired is not False or
        f.release!="synthetic-reviewed" or f.platform not in SIGNALS):return "deny"
    if action in LIMITED:
        return "require_separate_review" if f.approved_profile is True else "deny"
    if (action in PROTECTED and f.credential=="full" and f.full_native_verification is True and
        f.user_proof is True and f.approved_action is True):
        return "require_existing_protected_handler"
    return "deny"

def matrix():
    count=0
    for verdict,provider,cred in product(SIGNALS,("missing","verified_passkey","TOTP","web_confirmation"),
                                      ("no_business_session","limited","full")):
        state=Facts(platform=verdict,provider=provider,credential=cred,approved_profile=True,
                    user_proof=True,approved_action=True)
        for action in PROTECTED:
            assert route(action,state)=="deny"
            count+=1
        assert all(route(a,state)=="require_separate_review" for a in LIMITED)
    print("MATRIX protected_denials",count,"play_cases",len(SIGNALS),"identity_cases",4,"credential_cases",3)
    high=Facts(credential="full",full_native_verification=True,user_proof=True,approved_action=True)
    for act in PROTECTED:
        assert route(act,high)=="require_existing_protected_handler"
        for missing in ("full_native_verification","user_proof","approved_action","rights_ok"):
            assert route(act,replace(high,**{missing:False}))=="deny"
    assert all(route(a,Facts())=="deny" for a in LIMITED)
    invalid=[replace(high,approved_profile=True,**{k:v}) for k,v in [
        ("source_ok",False),("account_ok",False),("rights_ok",False),("operational",False),
        ("known_bad",True),("known_bad",None),("expired",True),("release","unapproved-19"),("platform","unknown")]]
    for f in invalid:
        assert all(route(a,f)=="offline_only" for a in PUBLIC)
        assert all(route(a,f)=="deny" for a in LIMITED|PROTECTED)
    print("BASELINE full_handler_referrals",len(PROTECTED),"invalid_states",len(invalid),
          "default_optional_disabled",len(LIMITED),"offline_functions",len(PUBLIC))

# No connection to any business database or account service. One lab policy row represents
# one authorized actor, one scope and an independent reviewer context. Nothing is granted.
def H(x):
    return hashlib.sha256(json.dumps(x,sort_keys=True,separators=(',',':')).encode()).hexdigest()

class Lab:
    def __init__(self,d):
        self.path=d/secrets.token_hex(8)
        self.owner,self.site,self.key,self.reviewer,self.approval_session=[secrets.token_hex(16) for _ in range(5)]
        self.clock=1000
        self.fact=Facts(approved_profile=True,platform="no_gms")
        con=self.db()
        con.executescript("""
          create table policy(enabled int,valid int,role_ok int,revoked int,quota int,epoch int);
          insert into policy values(1,1,1,0,3,1);
          create table tickets(id text primary key,binding text unique,until_time int,epoch int,spent int);
          create table requests(binding text primary key,note text check(note in ('ask_assistance','request_equipment_check')));
        """)
        con.close()
    def db(self):
        return sqlite3.connect(self.path,timeout=10,isolation_level=None)
    def sql(self,sql,params=()):
        c=self.db()
        try:return c.execute(sql,params).fetchall()
        finally:c.close()
    def scope(self,ref,reason,epoch,until):
        return dict(domain="request-only/v1",ref=ref,reason=reason,reviewer=self.reviewer,site=self.site,
                    actor=self.owner,key=self.key,session=self.approval_session,deadline=until,epoch=epoch)
    def issue(self,reason):
        if route(reason,self.fact)!="require_separate_review":return None
        enabled,valid,member,dead,quota,epoch=self.sql("select * from policy")[0]
        if (enabled,valid,member,dead)!=(1,1,1,0) or quota<1:return None
        ref=secrets.token_hex(32)
        until=self.clock+90
        envelope=self.scope(ref,reason,epoch,until)
        self.sql("insert into tickets values(?,?,?,?,0)",(H(ref),H(envelope),until,epoch))
        return envelope

    def commit(self,envelope,review_digest,device_proof=True,reviewer_ok=True,distinct=True):
        # Independent results are deliberately modelled, not WebAuthn, Play, or physical proofs.
        c=self.db()
        try:
            c.execute("begin immediate")
            item=c.execute("update tickets set spent=1 where id=? and spent=0 returning binding,until_time,epoch",
                           (H(envelope["ref"]),)).fetchone()
            if not item:return False
            binding,until,epoch=item
            policy=c.execute("select * from policy").fetchone()
            reason=envelope.get("reason")
            if (policy[:4]!=(1,1,1,0) or policy[4]<1 or policy[5]!=epoch or
               self.clock<until-90 or self.clock>=until or device_proof is not True or
               reviewer_ok is not True or distinct is not True or
               route(reason,self.fact)!="require_separate_review" or
               H(envelope)!=binding or review_digest!=binding or
               self.scope(envelope["ref"],reason,epoch,until)!=envelope):return False
            c.execute("update policy set quota=quota-1")
            c.execute("insert into requests values(?,?)",(binding,reason))
            return True
        finally:
            # Failed attempts consume their original challenge. Any SQL error rolls back.
            import sys
            if c.in_transaction:c.execute("rollback" if sys.exc_info()[0] else "commit")
            c.close()

def exercise(d):
    a="ask_assistance"
    for reason in LIMITED:
        l=Lab(d)
        t=l.issue(reason)
        assert l.commit(t,H(t)) and not l.commit(t,H(t))
        assert l.sql("select note from requests")==[(reason,)]
        assert not l.issue("sale")
    print("CLOSED_ENUM accepted",len(LIMITED),"replay_denied",len(LIMITED),"business_handlers",0)
    alterations=dict(site="other",actor="other",key="other",session="other",domain="business",
        reviewer="other",deadline=2000,epoch=2,reason="request_equipment_check",amount=50,customer="x",
        role="admin",payload={},text="extra",quantity=1)
    for k,v in alterations.items():
        l=Lab(d);t=l.issue(a)
        assert not l.commit(dict(t,**{k:v}),H(t)) and not l.commit(t,H(t))
        assert l.sql("select count(*) from requests")==[(0,)]
    print("BINDING altered",len(alterations),"reuse_after_denial",len(alterations))
    denies=0
    for flags in [dict(device_proof=False),dict(device_proof=None),dict(distinct=False),
                  dict(reviewer_ok=False),dict(reviewer_ok=None)]:
        l=Lab(d);t=l.issue(a)
        assert not l.commit(t,H(t),**flags)
        denies+=1
    l=Lab(d);t=l.issue(a)
    assert not l.commit(t,H(l.issue(a)))
    for now in [999,1090,1091]:
        l=Lab(d);t=l.issue(a);l.clock=now
        assert not l.commit(t,H(t))
    l=Lab(d);t=l.issue(a);l.clock=1089
    assert l.commit(t,H(t))
    print("REVIEW missing_or_same_origin",denies,"other_challenge",1,"expired_or_rollback",3,"last_second",1)
    for update in ("enabled=0","valid=0","role_ok=0","revoked=1","quota=0","epoch=epoch+1"):
        l=Lab(d);t=l.issue(a);l.sql("update policy set "+update)
        assert not l.commit(t,H(t))
        assert l.sql("select count(*) from requests")==[(0,)]
    for change in [dict(operational=False),dict(release="unapproved-19"),dict(known_bad=True),dict(approved_profile=False)]:
        l=Lab(d);t=l.issue(a);l.fact=replace(l.fact,**change)
        assert not l.commit(t,H(t))
    print("RECHECK policy_or_revocation",6,"outage_release_risk_off",4)
    l=Lab(d);t=l.issue(a)
    barrier=threading.Barrier(8)
    def submit(pair):
        barrier.wait(timeout=10)
        return l.commit(*pair)
    with ThreadPoolExecutor(max_workers=8) as pool:
        assert sum(pool.map(submit,[(t,H(t))]*8))==1
        batch=[l.issue(a) for _ in range(8)]
        assert sum(pool.map(submit,[(u,H(u)) for u in batch]))==2
    assert not l.issue(a)
    assert l.sql("select count(*) from requests")==[(3,)]
    assert l.sql("select quota from policy")==[(0,)]
    print("ATOMIC same_challenge=8 accepted=1 more=8 additional_accepted=2 limit=3")
    # Rotation cannot revive a grant issued before withdrawal.
    l=Lab(d);t=l.issue(a)
    l.sql("update policy set revoked=1,epoch=epoch+1")
    assert not l.issue(a)
    l.sql("update policy set revoked=0")
    assert not l.commit(t,H(t))
    assert not l.sql("select * from requests")
    print("WITHDRAW blocked_issued_and_new=2 no_revival=true")

if __name__=="__main__":
    assert os.environ.get("GITHUB_ACTIONS")=="true" and __debug__
    matrix()
    with tempfile.TemporaryDirectory() as tmp:
        base=Path(tmp)
        exercise(base)
    assert not base.exists()
    print("DONE ephemeral_removed=true no_real_grants=true no_external_actions=true")
