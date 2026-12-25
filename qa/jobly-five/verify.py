"""Five-client public API contract. No remote configuration or source SQL is executed."""
import concurrent.futures as pool
import http.client
import json
import os
from pathlib import Path
import re
import secrets
import subprocess
import sys
import time
from urllib.parse import urlsplit
import uuid

ROOT = Path(sys.argv[1])
APPS = ('btp', 'collect', 'finance', 'logistics')
ALL = (*APPS, 'tv')
SITE = str(uuid.uuid4())
OTHER = str(uuid.uuid4())
KEY = os.environ['ANON_KEY']
ADMIN = os.environ['SERVICE_ROLE_KEY']
assert os.environ['API_URL'] == 'http://127.0.0.1:54321'
db = urlsplit(os.environ['DB_URL'])
assert (db.hostname, db.port, db.path) == ('127.0.0.1', 54322, '/postgres')


def api(path, payload=None, token=None, admin=False):
    headers = {'Content-Type':'application/json', 'apikey':ADMIN if admin else KEY}
    if token or admin:
        headers['Authorization'] = 'Bearer ' + (ADMIN if admin else token)
    c = http.client.HTTPConnection('127.0.0.1', 54321, timeout=12)
    try:
        c.request('GET' if payload is None else 'POST', path,
                  None if payload is None else json.dumps(payload), headers)
        r = c.getresponse()
        body = r.read()
        return r.status, json.loads(body) if body else None
    finally:
        c.close()


def sql(statement):
    job = subprocess.run(['psql', os.environ['DB_URL'], '-XqAt', '-v','ON_ERROR_STOP=1'],
                         input=statement, text=True, capture_output=True)
    if job.returncode:
        raise RuntimeError('Local SQL fixture failed')
    return job.stdout.strip()


def source(app, name):
    return (ROOT/app/(name+'.txt')).read_text()


def includes(contract, *terms):
    for term in terms:
        if term not in contract:
            raise ValueError('Missing pinned contract: '+term)


def provision():
    # Only minimal fixtures. Compare the authorization predicates to source text, never run a migration.
    sql('create schema if not exists private;')
    for app in APPS:
        includes(source(app,'DraftSession.kt'), 'BuildConfig.DEBUG', 'http://127.0.0.1:54321',
                 '/auth/v1/token?grant_type=password', f'/rest/v1/rpc/{app}_access_check',
                 f'/rest/v1/{app}_book?', 'instanceFollowRedirects=false')
        predicate = f'actor=auth.uid() and site=s and can_write and valid_until>now()'
        allowed = f'auth.uid() is not null and private.{app}_allowed(s)'
        own = f'actor=auth.uid() and private.{app}_allowed(site)'
        includes(source(app,'001_drafts.sql'), predicate)
        includes(source(app,'003_session.sql'), allowed)
        includes(source(app,'004_book.sql'), own)
        sql(f"""
        create table private.{app}_access (actor uuid, site uuid, can_write bool, valid_until timestamptz);
        alter table private.{app}_access enable row level security;
        create table public.{app}_book (actor uuid, site uuid, doc uuid, seq int, body jsonb);
        alter table public.{app}_book enable row level security;
        revoke all on public.{app}_book from public,anon,authenticated;
        grant select on public.{app}_book to authenticated;
        create function private.{app}_allowed(s uuid) returns boolean language sql stable
          security definer set search_path='' as $$
          select exists(select 1 from private.{app}_access where {predicate}) $$;
        revoke all on function private.{app}_allowed(uuid) from public;
        grant execute on function private.{app}_allowed(uuid) to authenticated;
        create policy read_mine on public.{app}_book for select to authenticated using ({own});
        create function public.{app}_access_check(s uuid) returns boolean language sql stable
          security definer set search_path='' as $$ select {allowed} $$;
        revoke all on function public.{app}_access_check(uuid) from public,anon;
        grant execute on function public.{app}_access_check(uuid) to authenticated;
        """)
    tv = source('tv','naxa_tv.sql')
    membership = 'account=auth.uid() and enabled'
    listing = 'published and worldwide_family_free and now() >= valid_from and now()<valid_until'
    includes(tv, membership, listing, 'only_tv_members on naxa_tv.tv_catalog as restrictive',
             'create view public.tv_catalog with (security_invoker=true)')
    includes(source('tv','Api.kt'), '/rest/v1/tv_catalog?select=', 'BuildConfig.TV_PUBLIC_KEY')
    includes(source('tv','app.mjs'), '/rest/v1/tv_catalog?select=', "from './config.mjs'")
    sql(f"""
    create schema naxa_tv;
    create schema tv_internal;
    revoke all on schema naxa_tv,tv_internal from public,anon,authenticated;
    grant usage on schema naxa_tv to authenticated;
    create table tv_internal.memberships (account uuid primary key, enabled bool);
    create function naxa_tv.is_member() returns boolean language sql stable security definer
      set search_path='' as $$ select exists(select 1 from tv_internal.memberships where {membership}) $$;
    revoke all on function naxa_tv.is_member() from public,anon;
    grant execute on function naxa_tv.is_member() to authenticated;
    create table naxa_tv.tv_catalog(id uuid default gen_random_uuid(), name text, kind text default 'tv',
      url text default 'https://example.invalid/fixture', valid_from timestamptz default now()-interval '2 days',
      valid_until timestamptz, stage_open bool default false, offline_bytes int, offline_sha256 text,
      published bool, worldwide_family_free bool);
    alter table naxa_tv.tv_catalog enable row level security;
    grant select(id,name,kind,url,valid_from,valid_until,stage_open,offline_bytes,offline_sha256)
      on naxa_tv.tv_catalog to authenticated;
    create policy visible on naxa_tv.tv_catalog for select to authenticated using ({listing});
    create policy only_tv_members on naxa_tv.tv_catalog as restrictive for all to authenticated
      using ((select naxa_tv.is_member())) with check ((select naxa_tv.is_member()));
    create view public.tv_catalog with (security_invoker=true) as select id,name,kind,url,valid_from,
      valid_until,stage_open,offline_bytes,offline_sha256 from naxa_tv.tv_catalog;
    revoke all on public.tv_catalog from public,anon,authenticated;
    grant select on public.tv_catalog to authenticated;
    insert into naxa_tv.tv_catalog(name,valid_until,published,worldwide_family_free) values
      ('demo', now()+interval '1 day',true,true), ('expired', now()-interval '1 day',true,true),
      ('hidden', now()+interval '1 day',false,true), ('restricted', now()+interval '1 day',true,false);
    notify pgrst,'reload schema';
    """)
    print('PASS source predicates and five route contracts')


def account(app):
    params = {'email':str(uuid.uuid4())+'@example.com','password':secrets.token_urlsafe(32)+'a9#A'}
    status, user = api('/auth/v1/admin/users', dict(params,email_confirm=True),admin=True)
    assert status in (200,201), (app,'creation',status)
    uid = str(uuid.UUID(user['id']))
    status, result = api('/auth/v1/token?grant_type=password',params)
    assert status==200 and result['user']['id']==uid, (app,'login',status)
    return uid, result['access_token']


def check(actor, dest, token, allowed):
    if dest=='tv':
        for client in ('Api.kt','app.mjs'):
            path = re.search(r'/rest/v1/tv_catalog\?select=[\w,=&]+',source('tv',client))[0]
            status, rows = api(path,token=token)
            assert status==200 and [row['name'] for row in rows]==(['demo'] if allowed else []), (actor,dest,client,status)
    else:
        for site in (SITE,OTHER):
            status, answer = api(f'/rest/v1/rpc/{dest}_access_check',{'s':site},token)
            assert status==200 and answer is (allowed and site==SITE), (actor,dest,'membership',status)
        status, rows = api(f'/rest/v1/{dest}_book?site=eq.{SITE}&select=body&order=seq.asc',token=token)
        assert status==200 and rows==([{'body':[dest]}] if allowed else []), (actor,dest,'book',status)


def run():
    provision()
    users = {app:account(app) for app in ALL}
    for app,(uid,_) in users.items():
        if app=='tv':
            sql(f"insert into tv_internal.memberships values ('{uid}',true)")
            continue
        # Every account has a synthetic row in every book. The common site and owner alone must not authorize it.
        rows = ','.join(f"('{actor}', '{SITE}',gen_random_uuid(),1,jsonb_build_array('{app}'::text))"
                        for actor,_ in users.values())
        sql(f"""insert into private.{app}_access values ('{uid}','{SITE}',true,now()+interval '1 hour'),
                ('{uid}','{OTHER}',true,now()-interval '1 hour');
                insert into public.{app}_book values {rows};""")
    time.sleep(1)
    print('PASS five independent GoTrue password sessions')
    with pool.ThreadPoolExecutor(max_workers=5) as executor:
        futures = [executor.submit(check,a,d,users[a][1],a==d) for a in ALL for d in ALL]
        for future in futures:
            future.result()
    print('PASS 5 allowed pairs, 20 denied cross-app pairs and expired-site rejection')
    for app,(_,token) in users.items():
        path = '/rest/v1/tv_catalog?select=id' if app=='tv' else f'/rest/v1/{app}_book?select=body'
        assert api(path)[0] in (401,403), (app,'anonymous')
        sql('update tv_internal.memberships set enabled=false' if app=='tv' else f'update private.{app}_access set can_write=false')
        check(app,app,token,False)
        assert api('/auth/v1/logout?scope=local',{},token)[0] in (200,204), (app,'logout')
    print('PASS 5 anonymous refusals, 5 live revocations, 5 logouts')


if __name__=='__main__':
    run()
