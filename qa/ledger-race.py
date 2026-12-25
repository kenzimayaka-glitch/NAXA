"""Disposable PostgreSQL only. Check rollback handoff, lost reply, scoped reread.
Reuse the same definitions and synthetic auth as each branch's journal_lab.py.
"""
import os
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
from time import monotonic, sleep
from uuid import uuid4

import psycopg
from psycopg.types.json import Jsonb

APP = os.environ["PRODUCT"]
assert __debug__ and os.environ["RUNNER_ENVIRONMENT"] == "github-hosted"
assert APP in ("btp", "collect", "finance", "logistics")
print("SOURCE", APP, os.environ["SOURCE"])


def db():
    return psycopg.connect(host="127.0.0.1", port=int(os.environ["PG_LAB_PORT"]),
                           dbname="postgres", user="postgres", password=os.environ["POSTGRES_PASSWORD"],
                           options="-c statement_timeout=12000")


a, b, site, first, second = [str(uuid4()) for _ in range(5)]
with db() as pg:
    pg.execute("""
        create role anon;
        create role authenticated;
        create schema auth;
        create table auth.users (id uuid primary key);
        create function auth.uid() returns uuid language sql stable as
        $$ select nullif(current_setting('request.actor', true),'')::uuid $$;
        grant usage on schema auth to authenticated;
        grant execute on function auth.uid() to authenticated;
    """)
    for f in ("001_drafts", "003_session", "004_book"):
        pg.execute(Path("source/database", f + ".sql").read_text())
    for actor in (a, b):
        pg.execute("insert into auth.users values(%s)", (actor,))
        pg.execute(f"insert into private.{APP}_access values(%s,%s,true,now()+interval '1 hour')",
                   (actor, site))
    pg.execute("grant usage on schema private to authenticated")


def connect(actor):
    pg = db()
    pg.execute("set local role authenticated")
    pg.execute("select set_config('request.actor',%s,true)", (actor,))
    return pg


def event(doc, seq, kind, *fields):
    return doc, seq, [str(kind), doc, "2026-12-25T09:30:00Z", *fields]


def append(c, entry):
    doc, seq, body = entry
    ack = c.execute(f"select public.{APP}_record(%s,%s,%s,%s)",
                    (site, doc, seq, Jsonb(body))).fetchone()[0]
    assert ack["site"] == site and ack["doc"] == doc and ack["seq"] == seq
    assert ack["body"] == body
    return ack


def save(actor, entry):
    with connect(actor) as c:
        ack = append(c, entry)
        assert ack["actor"] == actor
        return ack


def read(actor):
    with connect(actor) as c:
        return c.execute(f"select body from public.{APP}_book where site=%s order by seq",
                         (site,)).fetchall()


def denied(actor, entry, message=None, code=None):
    try:
        save(actor, entry)
    except psycopg.Error as error:
        if message:
            assert error.diag.message_primary == message, error.diag.message_primary
        if code:
            assert error.sqlstate == code, error.sqlstate
    else:
        raise AssertionError("Unexpected write")


def interrupt(losing, winning):
    # The first connection dies with its record uncommitted. Prove the second
    # really waited for the lock, not merely that calls were made in sequence.
    with ThreadPoolExecutor(max_workers=1) as pool, db() as observer:
        early = connect(a)
        late = connect(b)
        try:
            assert append(early, losing)["actor"] == a
            future = pool.submit(append, late, winning)
            deadline = monotonic() + 6
            while monotonic() < deadline:
                pids = observer.execute("select pg_blocking_pids(%s)", (late.info.backend_pid,)).fetchone()[0]
                if early.info.backend_pid in pids:
                    break
                sleep(0.03)
            else:
                raise AssertionError("No overlap between client transactions")
            early.close()
            original = future.result(timeout=8)
            assert original["actor"] == b
            late.commit()
        finally:
            early.close()
            late.close()
    # A new connection resubmits the exact event after loss of the reply.
    assert save(b, winning) == original
    assert read(b).count((winning[2],)) == 1
    assert (losing[2],) not in read(a)
    assert (winning[2],) not in read(a)
    print("PASS overlapping writers, disconnected first writer, single commit, exact replay, peer isolation")


if APP == "btp":
    save(a, event(first, 1, 0, "Est", "Ciment", "kg", "50", "BR-A", "4"))
    save(b, event(second, 1, 0, "Nord", "Ciment", "kg", "40", "BR-B", "3"))
    losing = event(first, 2, 2, "30", "Sud", " bt-8 ")
    winning = event(second, 2, 2, "20", "Sud", "BT-8")
    interrupt(losing, winning)
    denied(a, losing, "duplicate_stock_or_voucher", "PT409")
    save(a, event(first, 2, 1, "50", "OUT-A", "Dalle"))
    denied(a, event(first, 3, 1, "1", "OUT-A2", "Dalle"), "stock_shortage")
    # The peer cannot receive another writer's transfer with its voucher alone.
    denied(a, event(first, 3, 4, "BT-8", "PROOF-A"), "not_in_transit")
    arrival = event(second, 3, 4, "BT-8", "PROOF-B")
    assert save(b, arrival) == save(b, arrival)
    for actor, balance in [(a, 0), (b, 20)]:
        with connect(actor) as c:
            total = c.execute("select coalesce(sum(quantity),0) from public.btp_incoming").fetchone()[0]
            assert total == balance
    print("PASS BTP full origin preserved after rollback, one arrival, 20 kg for writer, 0 kg visible to peer")
elif APP == "collect":
    losing = event(first, 1, 0, " c-8 ", "2026-12-24", "Vu", "SMS", "2026-12-29")
    winning = event(second, 1, 0, "C-8", "2026-12-24", "Vu", "Aucun", "2026-12-29")
    interrupt(losing, winning)
    denied(a, losing, "visit_already_recorded", "PT409")
    denied(b, event(second, 2, 1, "1500", "2026-12-30", "Oui"), "promise_denied")
    promise = event(second, 2, 1, "1500", "2026-12-30", "Non")
    assert save(b, promise) == save(b, promise)
    denied(b, event(second, 3, 1, "1500", "2026-12-31", "Non"), "already_recorded")
    assert read(b) == [(winning[2],), (promise[2],)]
    assert read(a) == []
    print("PASS Collect no inherited SMS after switch, one promise without reminder, no additional journal entry")
elif APP == "finance":
    for actor, doc, suffix in ((a, first, "A"), (b, second, "B")):
        save(actor, event(doc, 1, 0, "Q-"+suffix, "Client", "9000", "1000", "V1", "2027-02-01"))
        save(actor, event(doc, 2, 1, "F-"+suffix, "2026-12-21", "2027-01-31"))
    losing = event(first, 3, 2, " ref-8 ", "6000", "Retour")
    winning = event(second, 3, 3, "REF-8", "7000", "2026-12-24")
    interrupt(losing, winning)
    denied(a, losing, "reference_already_used", "PT409")
    save(a, event(first, 3, 2, "CR-A", "10000", "Retour complet"))
    denied(b, event(second, 4, 2, "CR-B", "3001", "Retour"), "invalid_amount")
    save(b, event(second, 4, 2, "CR-B", "3000", "Retour"))
    for actor, doc, seq in [(a, first, 4), (b, second, 5)]:
        denied(actor, event(doc, seq, 3, "P-EXTRA", "1", "2026-12-25"), "invalid_amount")
        assert sum(int(body[4]) for body, in read(actor) if body[0] in ("2","3")) == 10000
    print("PASS Finance credit vs payment across accounts, two balances at zero, 1 XAF over refused")
elif APP == "logistics":
    for actor, doc in ((a, first), (b, second)):
        save(actor, event(doc, 1, 0, "Douala", "Yaoundé", "2099-01-05", "08:00", "CAR", "3", "1500"))
    losing = event(first, 2, 1, "1,02", "GA", "2")
    winning = event(second, 2, 1, "2,3", "GB", "2")
    interrupt(losing, winning)
    denied(a, losing, "seat_taken", "PT409")
    single = event(first, 2, 1, "1", "GA", "1")
    save(a, single)
    def held(actor, doc):
        with connect(actor) as c:
            return c.execute("select public.logistics_seats(%s,%s)", (site, doc)).fetchone()[0]["busy"]
    snapshot = held(b, second)
    assert [(r["seat"], r["own"], bool(r["expires"])) for r in snapshot] == [(1,False,False),(2,True,True),(3,True,True)]
    release = event(second, 3, 2, "GB", "Changement")
    assert save(b, release) == save(b, release)
    save(b, winning)
    assert held(b, second) == [dict(seat=1, own=False, expires=None)]
    assert held(a, first)[0]["own"]
    print("PASS Logistics overlapping groups, partial rollback, no seat resurrection on delayed replay")

# Revoke only the synthetic writer. Even an old accepted event needs access.
with db() as pg:
    pg.execute(f"update private.{APP}_access set can_write=false where actor=%s", (b,))
denied(b, winning, code="42501")
assert read(b) == []
with db() as pg:
    pg.execute(f"update private.{APP}_access set can_write=true where actor=%s", (b,))
assert read(b).count((winning[2],)) == 1
print("PASS lost reply after synthetic revocation, new session denied, restored writer still sees one event")
