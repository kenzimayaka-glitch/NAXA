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
    sql(f"insert into private.logistics_access values('{who}','{site}',true,now()+interval '1 hour')")
base=url+'/rest/v1/'
payload=dict(s=site,e=uid(),d=uid(),v=1,b=["Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile"])
def send(data,headers=h):
    return requests.post(base+'rpc/logistics_submit',json=data,headers=headers,timeout=15)
def read(headers):
    r=requests.get(base+'logistics_events',headers=headers,timeout=15)
    r.raise_for_status()
    return r.json()
assert send(payload,{'apikey':key}).status_code in (401,403)
assert send(dict(payload,s=uid())).status_code==403
bad=payload['b'].copy()
bad[4]='-1'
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
assert requests.delete(base+'logistics_events?site=eq.'+site,headers=h,timeout=15).status_code==403
parent=dict(payload,e=uid(),d=uid(),b=["Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile"])
assert send(parent).ok
link=dict(s=site,d=parent['d'],v=1,k='P007',n=1,b=["Centre","Grille V2","1000","50","200","0","2099-01-02"])
def push_link(data,headers=h):
    return requests.post(base+'rpc/logistics_link',headers=headers,json=data,timeout=15)
assert 'parent_conflict' in push_link(link,h2).text
assert 'link_gap' in push_link(dict(link,n=2)).text
assert 'invalid_link' in push_link(dict(link,k='unknown')).text
first=push_link(link)
first.raise_for_status()
assert first.json()==push_link(link).json()
assert requests.get(base+'logistics_links',headers=h2,timeout=15).json()==[]
assert len(requests.get(base+'logistics_links',headers=h,timeout=15).json())==1
assert send(dict(parent,e=uid(),v=2)).ok
assert 'parent_conflict' in push_link(dict(link,n=2)).text
assert requests.post(base+'rpc/logistics_access_check',headers=h,json={'s':site},timeout=15).json() is True
book=uid()
events=[[str(i),book,"2026-12-25T00:00:00Z"]+fields for i,fields in enumerate([["Douala","Yaoundé","2099-05-01","08:30","BUS1","24","5000"],["1,2","GR1","2"],["GR1","Report"],["Indisponible"]])]
def record(n,line,headers=h):
    return requests.post(base+'rpc/logistics_record',json=dict(s=site,d=book,n=n,b=line),headers=headers,timeout=15)
def ledger(headers):
    r=requests.get(base+'logistics_book?order=seq.asc',headers=headers,timeout=15)
    r.raise_for_status()
    return [item['body'] for item in r.json()]
assert 'sequence_gap' in record(2,events[1]).text
with concurrent.futures.ThreadPoolExecutor(3) as pool:
    answers=list(pool.map(lambda _:record(1,events[0]),range(3)))
for answer in answers:answer.raise_for_status()
assert ledger(h)==events[:1] and ledger(h2)==[]
assert 'version_conflict' in record(1,events[0][:-1]+["changed"]).text
assert not record(2,events[1][:3]+["1,1","G","2"]).ok
for n,line in enumerate(events[1:],2):
    record(n,line).raise_for_status()
    assert record(n,line).json()['body']==line
assert ledger(h)==events and ledger(h2)==[]
assert requests.delete(base+'logistics_book?site=eq.'+site,headers=h,timeout=15).status_code==403


def post_book(headers,doc,seq,op,fields,scope=site):
    row=[str(op),doc,"2026-12-25T11:00:00Z"]+fields
    return requests.post(base+'rpc/logistics_record',json=dict(s=scope,d=doc,n=seq,b=row),headers=headers,timeout=15)
def compete(attempts):
    with concurrent.futures.ThreadPoolExecutor(2) as pool:
        results=list(pool.map(lambda args:post_book(*args),attempts))
    assert sorted(r.status_code for r in results)==[200,409], [r.status_code for r in results]
    winner=0 if results[0].ok else 1
    assert post_book(*attempts[winner]).json()==results[winner].json()
    return winner
another_site=uid()
sql(f"insert into private.logistics_access values('{actor}','{another_site}',true,now()+interval '1 hour')")

def seats(headers,doc):
    return requests.post(base+'rpc/logistics_seats',json={'s':site,'d':doc},headers=headers,timeout=15)
crew=[h,h2]
docs=[uid(),uid()]
route=['Douala','Yaoundé','2099-05-02','08:30','CAR2','2','5000']
for user,doc in zip(crew,docs):post_book(user,doc,1,0,route).raise_for_status()
assert seats(h,docs[1]).status_code==403
race=[(user,doc,2,1,['01','G1','1']) for user,doc in zip(crew,docs)]
winner=compete(race)
assert post_book(*race[1-winner]).json()['message']=='seat_taken'
assert seats(crew[1-winner],docs[1-winner]).json()['busy']==[dict(seat=1,own=False,expires=None)]
held=seats(crew[winner],docs[winner]).json()['busy'][0]
assert held['own'] and held['expires']
assert post_book(crew[1-winner],docs[1-winner],2,1,['2,1','G2','2']).status_code==409
assert len(seats(crew[winner],docs[winner]).json()['busy'])==1
assert not post_book(crew[1-winner],docs[1-winner],2,2,['G1','Non autorisé']).ok
# Advance the lab fixture, never the server clock. Replay cannot renew an expired hold.
sql(f"update private.logistics_hold set expires_at=now()-interval '1 second' where site='{site}'")
assert post_book(*race[winner]).ok
assert seats(crew[winner],docs[winner]).json()['busy']==[]
assert post_book(*race[1-winner]).ok
assert post_book(crew[winner],docs[winner],3,2,['G1','Expiré']).ok
assert len(seats(crew[1-winner],docs[1-winner]).json()['busy'])==1
assert post_book(crew[1-winner],docs[1-winner],3,3,['Retrait']).ok
assert seats(crew[winner],docs[winner]).json()['busy']==[]
assert post_book(crew[winner],docs[winner],4,1,['1,2','G2','2']).ok
assert post_book(crew[1-winner],uid(),1,0,route[:4]+[' car2 ','3','5000']).status_code==409
assert post_book(h,uid(),1,0,route,another_site).ok
print('Logistics: competing counters, group atomicity, expiry, replay, release and isolation passed')
sql(f"update private.logistics_access set can_write=false where actor='{actor}'")
assert send(payload).status_code==403 and read(h)==[]
print('logistics: Auth, RLS, exact replay, concurrency, conflicts and revocation passed')

assert push_link(link).status_code==403

assert requests.post(base+'rpc/logistics_access_check',headers=h,json={'s':site},timeout=15).json() is False

assert record(1,events[0]).status_code==403 and ledger(h)==[]

assert seats(h,docs[0]).status_code==403
