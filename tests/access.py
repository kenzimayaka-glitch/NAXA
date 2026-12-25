import os, requests, uuid, subprocess, secrets, concurrent.futures
url=os.environ['API_URL']
key=os.environ['ANON_KEY']
def uid():return str(uuid.uuid4())
def login():
    credentials={'email':uid()+'@example.com','password':secrets.token_urlsafe(28)}
    h={'apikey':key}
    requests.post(url+'/auth/v1/signup',headers=h,json=credentials,timeout=20).raise_for_status()
    r=requests.post(url+'/auth/v1/token?grant_type=password',headers=h,json=credentials,timeout=20)
    r.raise_for_status()
    return str(uuid.UUID(r.json()['user']['id'])),dict(h,Authorization='Bearer '+r.json()['access_token'])
def sql(q):
    subprocess.run(['psql',os.environ['DB_URL'],'-v','ON_ERROR_STOP=1','-c',q],check=True)
actor,h=login()
other,h2=login()
site=uid()
for who in [actor,other]:
    sql(f"insert into private.collect_access values('{who}','{site}',true,now()+interval '1 hour')")
base=url+'/rest/v1/'
payload=dict(s=site,e=uid(),d=uid(),v=1,b=["Nord","C1","A1","V1","500","Présent","Passage prévu"])
def send(data,headers=h):
    return requests.post(base+'rpc/collect_submit',json=data,headers=headers,timeout=15)
def read(headers):
    r=requests.get(base+'collect_events',headers=headers,timeout=15)
    r.raise_for_status()
    return r.json()
assert send(payload,{'apikey':key}).status_code in (401,403)
assert send(dict(payload,s=uid())).status_code==403
bad=payload['b'].copy()
bad[4]='0'
assert 'invalid_draft' in send(dict(payload,b=bad)).text
assert read(h)==[]
with concurrent.futures.ThreadPoolExecutor(4) as pool:
    replies=list(pool.map(send,[payload]*4))
for r in replies:r.raise_for_status()
ack=replies[0].json()
assert all(r.json()==ack for r in replies)
assert ack['event_id']==payload['e'] and ack['actor']==actor and ack['site']==site and ack['revision']==1 and ack['doc']==payload['d']
assert len(read(h))==1 and read(h)[0]['body']==payload['b'] and read(h2)==[]
assert 'event_conflict' in send(dict(payload,b=[])).text
assert 'version_conflict' in send(dict(payload,e=uid(),v=3)).text
assert 'version_conflict' in send(dict(payload,e=uid())).text
assert send(dict(payload,e=uid(),v=2)).ok and len(read(h))==2
assert requests.delete(base+'collect_events?site=eq.'+site,headers=h,timeout=15).status_code==403
parent=dict(payload,e=uid(),d=uid(),b=["Nord","C1","A1","V1","0","Absent","Passage prévu"])
assert send(parent).ok
link=dict(s=site,d=parent['d'],v=1,k='P043',n=1,b=["2099-01-02","08:30","Agent A","Fermeture"])
def push_link(data,headers=h):
    return requests.post(base+'rpc/collect_link',headers=headers,json=data,timeout=15)
assert 'parent_conflict' in push_link(link,h2).text
assert 'link_gap' in push_link(dict(link,n=2)).text
assert 'invalid_link' in push_link(dict(link,k='unknown')).text
first=push_link(link)
first.raise_for_status()
assert first.json()==push_link(link).json()
assert requests.get(base+'collect_links',headers=h2,timeout=15).json()==[]
assert len(requests.get(base+'collect_links',headers=h,timeout=15).json())==1
assert send(dict(parent,e=uid(),v=2)).ok
assert 'parent_conflict' in push_link(dict(link,n=2)).text
assert requests.post(base+'rpc/collect_access_check',headers=h,json={'s':site},timeout=15).json() is True
book=uid()
events=[[str(i),book,"2026-12-25T00:00:00Z"]+fields for i,fields in enumerate([["C1","2026-12-20","À rappeler","Téléphone","2026-12-28"],["5000","2026-12-29","Oui"],["Disponibilité","Reporter","Superviseur"],["2026-12-30","Indisponible"]])]
def record(n,line,headers=h):
    return requests.post(base+'rpc/collect_record',json=dict(s=site,d=book,n=n,b=line),headers=headers,timeout=15)
def ledger(headers):
    r=requests.get(base+'collect_book?order=seq.asc',headers=headers,timeout=15)
    r.raise_for_status()
    return [item['body'] for item in r.json()]
assert 'sequence_gap' in record(2,events[1]).text
with concurrent.futures.ThreadPoolExecutor(3) as pool:
    answers=list(pool.map(lambda _:record(1,events[0]),range(3)))
for answer in answers:answer.raise_for_status()
assert ledger(h)==events[:1] and ledger(h2)==[]
assert 'version_conflict' in record(1,events[0][:-1]+["changed"]).text
assert not record(2,events[1][:3]+["0","2026-12-31","Non"]).ok
for n,line in enumerate(events[1:],2):
    record(n,line).raise_for_status()
    assert record(n,line).json()['body']==line
assert ledger(h)==events and ledger(h2)==[]
assert requests.delete(base+'collect_book?site=eq.'+site,headers=h,timeout=15).status_code==403


def post_book(headers,doc,seq,op,fields,scope=site):
    row=[str(op),doc,"2026-12-25T11:00:00Z"]+fields
    return requests.post(base+'rpc/collect_record',json=dict(s=scope,d=doc,n=seq,b=row),headers=headers,timeout=15)
def compete(attempts):
    with concurrent.futures.ThreadPoolExecutor(2) as pool:
        results=list(pool.map(lambda args:post_book(*args),attempts))
    assert sorted(r.status_code for r in results)==[200,409], [r.status_code for r in results]
    winner=0 if results[0].ok else 1
    assert post_book(*attempts[winner]).json()==results[winner].json()
    return winner
another_site=uid()
sql(f"insert into private.collect_access values('{actor}','{another_site}',true,now()+interval '1 hour')")

def visit(client,day="2026-12-20"):
    return [client,day,"À rappeler","SMS","2027-01-01"]
assert post_book(h2,uid(),1,0,visit(' c1 ')).status_code==409
assert not post_book(h2,uid(),1,0,visit('C1','12/20/2026')).ok
assert not post_book(h2,uid(),1,0,visit('C1','2026-02-30')).ok
assert post_book(h2,uid(),1,0,visit('C1','2026-12-21')).ok
assert post_book(h,uid(),1,0,visit('C1'),another_site).ok
race=[(h,uid(),1,0,visit('C2')),(h2,uid(),1,0,visit(' c2 '))]
winner=compete(race)
assert post_book(*race[1-winner]).json()['message']=='visit_already_recorded'
assert post_book(race[1-winner][0],race[1-winner][1],1,0,visit('C3')).ok
assert post_book(h,book,5,1,["9","2027-01-01","Non"]).status_code>=400
print('Collect: two agents, one visit per site and date, replay and independent scopes passed')

sql(f"update private.collect_access set can_write=false where actor='{actor}'")
assert send(payload).status_code==403 and read(h)==[]
print('collect: Auth, RLS, exact replay, concurrency, conflicts and revocation passed')

assert push_link(link).status_code==403

assert requests.post(base+'rpc/collect_access_check',headers=h,json={'s':site},timeout=15).json() is False

assert record(1,events[0]).status_code==403 and ledger(h)==[]
