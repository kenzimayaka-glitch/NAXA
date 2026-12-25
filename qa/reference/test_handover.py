"""Acceptance and counterexamples on a generated PostgreSQL fixture only."""
import time
from concurrent.futures import ThreadPoolExecutor

from handover import db, uuid4, bootstrap, send, receive, append, stock, Refused

print("SOURCE",__import__("os").environ["SOURCE"])
a,b,stranger,other = [uuid4() for _ in range(4)]
ta,tb,tx,ty = [uuid4() for _ in range(4)]
site,elsewhere,source,target,wrong = [uuid4() for _ in range(5)]
with db() as c:
    bootstrap(c)
    for user,token in [(a,ta),(b,tb),(stranger,tx),(other,ty)]:
        c.execute("insert into specimen.users values(%s)",(user,))
        c.execute("insert into specimen.test_sessions values(%s,%s,now()+interval '1 hour')",(token,user))
        c.execute("insert into specimen.btp_access values(%s,%s,true,now()+interval '1 hour')",
                  (user,site if user!=other else elsewhere))
    append(c,a,site,source,0,["Nord","Fer","kg","20","BR-A","1"])
    append(c,b,site,target,0,["Sud","Fer","kg","1","BR-B","1"])
    append(c,b,site,wrong,0,["Sud","Fer","sacs","1","BR-C","1"])


def call(fn,*args):
    with db() as c:
        return fn(c,*args)


def refuse(fn,*args):
    try:
        call(fn,*args)
    except Refused:
        return
    raise AssertionError("Request unexpectedly accepted")


def state(expected):
    with db() as c:
        departure = stock(c,ta,site,source)
        arrival = stock(c,tb,site,target)
        moving = c.execute("select coalesce(sum(units),0) from specimen.handoffs where receipt is null").fetchone()[0]
        assert (departure,arrival,moving)==expected,(departure,arrival,moving)
        assert departure+arrival+moving==21
        assert stock(c,tb,site,wrong)==1
        print("PASS stock sender=%s recipient=%s transit=%s conserved=21" % expected)


def revoke_temporarily(user):
    # Synthetic revocation event, no account, role or privilege is changed.
    with db() as c:
        c.execute("insert into specimen.test_revocations values(%s,%s)",(site,user))
    refuse(receive,*accept)
    with db() as c:
        c.execute("delete from specimen.test_revocations where actor=%s",(user,))


issue = (ta,site,source,b,target,20,"BT-09")
accept = (tb,site,target,"BT-09","PV-09")
state((20,1,0))
for args in [(ta,site,source,a,source,20,"BT-09"), (ta,site,source,other,target,20,"BT-09"),
             (ta,site,source,b,wrong,20,"BT-09"), (ta,site,source,b,target,21,"BT-09"),
             (ta,site,source,b,target,20,"BR-C")]:
    refuse(send,*args)
print("PASS self-transfer, site, units, overdraft, reused voucher denied")
assert call(send,*issue)==call(send,*issue)=="BT-09"
refuse(send,ta,site,source,b,target,19," bt-09 ")
refuse(send,ta,site,source,b,target,1,"BT-10")
state((0,1,20))
for args in [(ta,site,target,"BT-09","PV-09"),(tx,site,target,"BT-09","PV-09"),
             (ty,elsewhere,target,"BT-09","PV-09"),(tb,elsewhere,target,"BT-09","PV-09"),
             (tb,site,wrong,"BT-09","PV-09"),(tb,site,target,"BT-08","PV-09"),
             (tb,site,target,"BT-09"," "), (uuid4(),site,target,"BT-09","PV-09")]:
    refuse(receive,*args)
revoke_temporarily(a)
revoke_temporarily(b)
print("PASS sender, third agent, other site, other document, bad voucher, empty proof, unknown session and both revocations denied")

# Terminate a receiver before COMMIT. Neither its proof nor its stock survives.
interrupted=db()
before=receive(interrupted,*accept)
interrupted.close()
state((0,1,20))
with db() as c:
    assert c.execute("select count(*) from specimen.btp_book where kind=4").fetchone()==(0,)
print("PASS interrupted receipt rolled back")

# Observe an actual lock wait between two submissions of the same receipt.
with ThreadPoolExecutor(max_workers=1) as pool, db() as observer:
    left,right=db(),db()
    try:
        original=receive(left,*accept)
        future=pool.submit(receive,right,*accept)
        deadline=time.monotonic()+5
        while time.monotonic()<deadline:
            blockers=observer.execute("select pg_blocking_pids(%s)",(right.info.backend_pid,)).fetchone()[0]
            if left.info.backend_pid in blockers:
                break
            time.sleep(.02)
        else:
            raise AssertionError("No actual concurrency")
        left.commit()
        result=future.result(timeout=8)
        right.commit()
        assert result==original and result!=before
    finally:
        left.close()
        right.close()
state((0,21,0))
print("PASS concurrent receipts share one receipt id")
assert call(receive,tb,site,target," bt-09 ","PV-09")==result
assert call(send,*issue)=="BT-09"
refuse(receive,tb,site,target,"BT-09","PV-OTHER")
revoke_temporarily(a)
revoke_temporarily(b)
assert call(receive,*accept)==result
state((0,21,0))
with db() as c:
    assert c.execute("select kind,actor,count(*) from specimen.btp_book where kind<>0 group by kind,actor order by kind").fetchall()==[(2,a,1),(4,b,1)]
    assert c.execute("select proof,receipt from specimen.handoffs").fetchall()==[("PV-09",result)]
print("PASS lost reply replay, changed proof rejected, revocation at replay, one debit, one receipt, no independent credit")
