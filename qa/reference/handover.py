"""Reference contract only, in a fresh disposable runner database.
No application connection, credentials, privileged routine or live schema.
The service boundary is simulated here. Real clients never supply actor IDs
on their own behalf or receive direct access to a database connection.
"""
import os
from pathlib import Path
from uuid import uuid4
from datetime import datetime, timezone

import psycopg
from psycopg.types.json import Jsonb

if (not __debug__ or os.getenv("RUNNER_ENVIRONMENT") != "github-hosted"
        or os.getenv("PRODUCT") != "btp" or os.getenv("LAB_ONLY") != "1"):
    raise RuntimeError("Disposable BTP runner required")


def db():
    return psycopg.connect(host="127.0.0.1", port=int(os.environ["PG_LAB_PORT"]),
                           dbname="postgres", user="postgres", password=os.environ["POSTGRES_PASSWORD"],
                           options="-c statement_timeout=10000")


def bootstrap(c):
    # Reuse column shapes only. No migration, role, policy or privilege commands.
    c.execute("create schema specimen")
    c.execute("create table specimen.users(id uuid primary key)")
    for name, marker in (("001_drafts", "private.btp_access"), ("004_book", "public.btp_book")):
        text = Path("source/database", name + ".sql").read_text()
        definition = text.split("create table " + marker, 1)[1].split(");", 1)[0]
        if ";" in definition or not definition.strip().startswith("("):
            raise RuntimeError("Unexpected source format")
        c.execute("create table specimen." + marker.split(".")[1] +
                  definition.replace("auth.users", "specimen.users") + ")")
    c.execute("""
      create table specimen.test_revocations(site uuid, actor uuid, primary key(site,actor));
      create table specimen.test_sessions(
        token uuid primary key, actor uuid not null references specimen.users,
        until_at timestamptz not null);
      create table specimen.handoffs(
        site uuid not null, voucher text not null, sender uuid not null,
        source_doc uuid not null, recipient uuid not null, target_doc uuid not null,
        units bigint not null check(units between 1 and 999999999999),
        proof text, receipt uuid unique, primary key(site,voucher),
        check(sender<>recipient), check((proof is null)=(receipt is null)));
    """)


class Refused(ValueError):
    pass


def require(ok):
    if not ok:
        raise Refused("Remise non autorisée ou incohérente")


def reference(value):
    require(isinstance(value, str) and 0 < len(value.strip()) <= 100 and value.isprintable())
    return value.strip().upper()


def actor(c, token):
    row = c.execute("""select actor from specimen.test_sessions
                       where token=%s and until_at>clock_timestamp() for share""", (token,)).fetchone()
    require(row)
    return row[0]


def authorized(c, site, *actors):
    users = sorted(set(actors))
    rows = c.execute("""select actor from specimen.btp_access
       where site=%s and actor=any(%s) and can_write and valid_until>clock_timestamp()
       and not exists(select from specimen.test_revocations r where r.site=btp_access.site and r.actor=btp_access.actor)
       order by actor for share""", (site,users)).fetchall()
    require([a for a, in rows] == users)


def roots(c,site,sender,source,recipient,target):
    rows = c.execute("""select actor,body from specimen.btp_book
      where site=%s and ((actor=%s and doc=%s) or (actor=%s and doc=%s))
      and kind=0 and seq=1 order by actor,doc for update""",
      (site,sender,source,recipient,target)).fetchall()
    require(len(rows)==2 and sender!=recipient)
    original, destination = dict(rows)[sender],dict(rows)[recipient]
    require(original[4:6]==destination[4:6])
    require(original[3].strip().casefold()!=destination[3].strip().casefold())
    return destination[3]


def append(c,user,site,doc,kind,fields):
    seq = c.execute("""select coalesce(max(seq),0)+1 from specimen.btp_book
                     where actor=%s and site=%s and doc=%s""", (user,site,doc)).fetchone()[0]
    body = [str(kind),str(doc),datetime.now(timezone.utc).isoformat(),*fields]
    c.execute("""insert into specimen.btp_book(actor,site,doc,seq,kind,body)
                 values(%s,%s,%s,%s,%s,%s)""", (user,site,doc,seq,kind,Jsonb(body)))


def stock(c, token, site, doc):
    user = actor(c,token)
    authorized(c,site,user)
    # Arrival is a projection of a receipt, never an independent kind-5 credit.
    n = c.execute("""select sum(case when kind=0 then (body->>6)::bigint
      when kind=5 then (body->>3)::bigint
      when kind in (1,2) then -(body->>3)::bigint else 0 end)
      from specimen.btp_book where actor=%s and site=%s and doc=%s""",
      (user,site,doc)).fetchone()[0]
    require(n is not None)
    received = c.execute("""select coalesce(sum(units),0) from specimen.handoffs
                       where site=%s and recipient=%s and target_doc=%s and receipt is not null""",
                       (site,user,doc)).fetchone()[0]
    return n+received


def send(c,token,site,source,recipient,target,units,voucher):
    sender = actor(c,token)
    ref = reference(voucher)
    require(type(units) is int and 0 < units <= 999999999999 and sender!=recipient)
    authorized(c,site,sender,recipient)
    destination = roots(c,site,sender,source,recipient,target)
    prior = c.execute("""select sender,source_doc,recipient,target_doc,units from specimen.handoffs
                      where site=%s and voucher=%s""", (site,ref)).fetchone()
    if prior:
        require(prior==(sender,source,recipient,target,units))
        return ref
    require(stock(c,token,site,source)>=units)
    # Protect voucher reuse across the existing non-arrival event kinds.
    collision = c.execute("""select 1 from specimen.btp_book where site=%s and kind in (0,1,2,3,5)
      and upper(btrim(case when kind=0 then body->>7 when kind=2 then body->>5 else body->>4 end))=%s""",
      (site,ref)).fetchone()
    require(not collision)
    c.execute("""insert into specimen.handoffs(site,voucher,sender,source_doc,recipient,target_doc,units)
                 values(%s,%s,%s,%s,%s,%s,%s)""",(site,ref,sender,source,recipient,target,units))
    append(c,sender,site,source,2,[str(units),destination,ref])
    return ref


def receive(c,token,site,target,voucher,proof):
    user = actor(c,token)
    ref = reference(voucher)
    require(isinstance(proof,str) and 0<len(proof.strip())<=100 and proof.isprintable())
    proof = proof.strip()
    line = c.execute("""select sender,source_doc,recipient,target_doc,units,proof,receipt
       from specimen.handoffs where site=%s and voucher=%s and recipient=%s and target_doc=%s
       for update""",(site,ref,user,target)).fetchone()
    require(line)
    sender,source,recipient,doc,units,prior,key = line
    authorized(c,site,sender,recipient)
    destination = roots(c,site,sender,source,recipient,target)
    source_rows = c.execute("""select body from specimen.btp_book
           where actor=%s and site=%s and doc=%s and kind=2 and body->>5=%s""",
           (sender,site,source,ref)).fetchall()
    require(len(source_rows)==1 and source_rows[0][0][3:]==[str(units),destination,ref])
    if key:
        require(proof==prior)
        return key
    # Check both permissions once more after waiting for any contended locks.
    authorized(c,site,sender,user)
    require(actor(c,token)==user)
    key = uuid4()
    append(c,user,site,target,4,[ref,proof])
    changed = c.execute("""update specimen.handoffs set proof=%s, receipt=%s
                where site=%s and voucher=%s and receipt is null""",
                (proof,key,site,ref)).rowcount
    require(changed==1)
    return key
