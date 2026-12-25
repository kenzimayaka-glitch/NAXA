"""Two synthetic agents, HTTP on runner loopback, existing PostgreSQL book.
No hosted target and no Supabase CLI, migration or real account involved.
"""
import json, os, pathlib, secrets, uuid, sys, threading
from urllib.parse import urlsplit,parse_qs
from http.server import BaseHTTPRequestHandler,ThreadingHTTPServer
import psycopg
from psycopg.types.json import Jsonb

APP='logistics'
assert os.environ['RUNNER_ENVIRONMENT']=='github-hosted'
os.umask(0o077)
def connect():
    return psycopg.connect(host="127.0.0.1",port=int(os.environ["PG_LAB_PORT"]),
        dbname="postgres",user="postgres",password=os.environ["POSTGRES_PASSWORD"])
def new_id():
    return str(uuid.uuid4())
def account():
    return dict(actor=new_id(),email=new_id()+"@example.invalid",password=secrets.token_urlsafe(27))
app_key=secrets.token_urlsafe(27)
site=new_id()
first,peer=account(),account()
with connect() as pg:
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
    for f in ["001_drafts","003_session","004_book"]:
        pg.execute(pathlib.Path("database/"+f+".sql").read_text())
    for account in (first,peer):
        pg.execute("insert into auth.users values(%s)",(account["actor"],))
        pg.execute(f"insert into private.{APP}_access values(%s,%s,true,now()+interval '1 hour')",(account["actor"],site))
    pg.execute("grant usage on schema private to authenticated")
def write(path,obj):
    p=pathlib.Path(path)
    p.parent.mkdir(exist_ok=True,parents=True)
    p.write_text(json.dumps(obj))
write('app/src/androidTest/assets/fixture.json',dict(**first,peer=peer,key=app_key,site=site))
write('app/src/debug/assets/runner.json',dict(key=app_key,site=site))
sessions={}
fail_once=threading.Event()
class Handler(BaseHTTPRequestHandler):
    def log_message(self,*args): pass
    def answer(self,status,obj):
        data=json.dumps(obj).encode()
        self.send_response(status)
        self.send_header("Content-Type","application/json")
        self.send_header("Content-Length",str(len(data)))
        self.end_headers()
        self.wfile.write(data)
    def do_GET(self):
        if self.path=='/ready': return self.answer(200,True)
        self.route()
    def do_POST(self):
        self.route()
    def route(self):
        parsed=urlsplit(self.path)
        path=parsed.path
        if self.headers.get('apikey')!=app_key:return self.answer(401,None)
        data=json.loads(self.rfile.read(int(self.headers.get('Content-Length','0'))) or '{}')
        if path=='/fixture/interrupt' and self.command=='POST':
            fail_once.set()
            return self.answer(200,True)
        if path=='/auth/v1/token' and self.command=='POST':
            for a in (first,peer):
                if a['email']==data['email'] and a['password']==data['password']:
                    token=secrets.token_urlsafe(30)
                    sessions[token]=a['actor']
                    return self.answer(200,dict(access_token=token,user=dict(id=a['actor'])))
            return self.answer(401,None)
        token=self.headers.get('Authorization','').removeprefix('Bearer ')
        actor=sessions.get(token)
        if not actor:return self.answer(401,None)
        if path=='/auth/v1/logout':
            sessions.pop(token,None)
            return self.answer(200,True)
        if path==f'/rest/v1/rpc/{APP}_access_check' and actor==first['actor'] and fail_once.is_set():
            fail_once.clear()
            print("LAB access interrupted once",flush=True)
            return self.answer(503,None)
        try:
            with connect() as pg:
                pg.execute("set local role authenticated")
                pg.execute("select set_config('request.actor',%s,true)",(actor,))
                if path==f'/rest/v1/rpc/{APP}_access_check':
                    res=pg.execute(f"select public.{APP}_access_check(%s)",(data['s'],)).fetchone()[0]
                elif path==f'/rest/v1/rpc/{APP}_record' and self.command=='POST':
                    res=pg.execute(f"select public.{APP}_record(%s,%s,%s,%s)",(data['s'],data['d'],int(data['n']),Jsonb(data['b']))).fetchone()[0]
                elif APP=='logistics' and path=='/rest/v1/rpc/logistics_seats':
                    res=pg.execute("select public.logistics_seats(%s,%s)",(data['s'],data['d'])).fetchone()[0]
                elif path==f'/rest/v1/{APP}_book' and self.command=='GET':
                    q=parse_qs(parsed.query)
                    assert q['order']==['seq.asc']
                    rows=pg.execute(f"select seq,body from public.{APP}_book where site=%s and doc=%s order by seq",
                        (q['site'][0].removeprefix('eq.'),q['doc'][0].removeprefix('eq.'))).fetchall()
                    res=[{'seq':seq,'body':body} for seq,body in rows]
                else:return self.answer(404,None)
            self.answer(200,res)
        except psycopg.Error as error:
            print("LAB SQLSTATE",error.sqlstate,flush=True)
            self.answer({'PT409':409,'42501':403}.get(error.sqlstate,400),None)
ThreadingHTTPServer(('127.0.0.1',54321),Handler).serve_forever()
