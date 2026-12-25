"""Characterisation only. This does not certify cross-agent handoff.
Reuse the same definitions and synthetic auth as each branch's journal_lab.py.
"""
import os
from pathlib import Path
from uuid import uuid4

import psycopg
from psycopg.types.json import Jsonb

APP = os.environ["PRODUCT"]
assert __debug__ and os.environ["RUNNER_ENVIRONMENT"] == "github-hosted"
assert APP == "btp"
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
    for f in ("001_drafts", "002_links", "003_session", "004_book"):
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


# The actors and sites are synthetic and share one UUID to rule out an
# accidental difference in document identifiers as a reason for refusal.
for actor in (a,b):
    with connect(actor) as pg:
        assert pg.execute("select public.btp_access_check(%s)", (site,)).fetchone()[0]
        assert str(pg.execute("select auth.uid()").fetchone()[0]) == actor
assert a != b
print("PASS both actors identified and authorised on the same site")

send = event(first, 2, 2, "20", "Sud", "BT-09")
receive = event(first, 2, 4, "BT-09", "PV-09")
save(a, event(first, 1, 0, "Nord", "Fer", "kg", "50", "BON-A", "1"))
save(b, event(first, 1, 0, "Sud", "Fer", "kg", "1", "BON-B", "1"))
assert save(a, send) == save(a, send)
assert read(a)[1][0] == send[2]
assert len(read(b)) == 1
denied(b, receive, "not_in_transit")
denied(b, receive, "not_in_transit")
denied(b, event(first, 2, 5, "20", "BT-09"), "duplicate_stock_or_voucher", "PT409")
assert len(read(b)) == 1
print("CONFIRMED BLOCKER same document and voucher: recipient arrival twice rejected with not_in_transit")
print("PASS independent receipt rejected with PT409, no additional row")

# Confirm the only accepted path, then inspect each user's own stock.
sender_confirmation = event(first, 3, 4, "BT-09", "PV-09")
assert save(a, sender_confirmation) == save(a, sender_confirmation)
denied(b, receive, "not_in_transit")
for actor, expected in [(a, [("BT-09", "Sud", 20)]), (b, [])]:
    with connect(actor) as pg:
        visible = pg.execute("select voucher, destination, quantity from public.btp_incoming").fetchall()
        assert visible == expected
denied(b, event(first, 2, 1, "2", "BS-B", "Fondations"), "stock_shortage")
save(b, event(first, 2, 1, "1", "BS-B", "Fondations"))
assert len(read(b)) == 2 and len(read(a)) == 3
print("CONFIRMED BLOCKER only the sender can acknowledge arrival and see the 20 kg projection")
print("PASS recipient cannot consume 2 kg but can still consume their original 1 kg")

# No enabled public handoff command in the frozen BTP contract.
with connect(b) as pg:
    methods = [r[0] for r in pg.execute("""
        select p.proname from pg_proc p join pg_namespace n on n.oid=p.pronamespace
        where n.nspname='public' and p.proname like 'btp_%'
        and has_function_privilege(current_user, p.oid, 'execute')
        order by p.proname
    """).fetchall()]
    assert methods == ["btp_access_check","btp_link","btp_record","btp_submit"]
    print("EXPOSED", methods)
print("NO GO cross-agent handoff: a server-side contract is required")
