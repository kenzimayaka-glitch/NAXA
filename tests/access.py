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
    sql(f"insert into private.finance_access values('{who}','{site}',true,now()+interval '1 hour')")
base=url+'/rest/v1/'
payload=dict(s=site,e=uid(),d=uid(),v=1,b=["FAC1","601","401","500","500","2026-12-24","Siège","Fournitures"])
def send(data,headers=h):
    return requests.post(base+'rpc/finance_submit',json=data,headers=headers,timeout=15)
def read(headers):
    r=requests.get(base+'finance_events',headers=headers,timeout=15)
    r.raise_for_status()
    return r.json()
assert send(payload,{'apikey':key}).status_code in (401,403)
assert send(dict(payload,s=uid())).status_code==403
bad=payload['b'].copy()
bad[4]='501'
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
assert requests.delete(base+'finance_events?site=eq.'+site,headers=h,timeout=15).status_code==403
parent=dict(payload,e=uid(),d=uid(),b=["FAC1","601","401","500","500","2026-12-24","Siège","Fournitures"])
assert send(parent).ok
link=dict(s=site,d=parent['d'],v=1,k='P023',n=1,b=["Imputation erronée","2026-12-25"])
def push_link(data,headers=h):
    return requests.post(base+'rpc/finance_link',headers=headers,json=data,timeout=15)
assert 'parent_conflict' in push_link(link,h2).text
assert 'link_gap' in push_link(dict(link,n=2)).text
assert 'invalid_link' in push_link(dict(link,k='unknown')).text
first=push_link(link)
first.raise_for_status()
assert first.json()==push_link(link).json()
assert requests.get(base+'finance_links',headers=h2,timeout=15).json()==[]
assert len(requests.get(base+'finance_links',headers=h,timeout=15).json())==1
assert send(dict(parent,e=uid(),v=2)).ok
assert 'parent_conflict' in push_link(dict(link,n=2)).text
assert requests.post(base+'rpc/finance_access_check',headers=h,json={'s':site},timeout=15).json() is True
book=uid()
events=[[str(i),book,"2026-12-25T00:00:00Z"]+fields for i,fields in enumerate([["DEV1","Alpha","10000","1925","V1","2099-12-31"],["FAC1","2026-12-25","2027-01-31"],["AV1","1000","Retour"],["REG1","2000","2026-12-26"],["Quantité","Alice"]])]
def record(n,line,headers=h):
    return requests.post(base+'rpc/finance_record',json=dict(s=site,d=book,n=n,b=line),headers=headers,timeout=15)
def ledger(headers):
    r=requests.get(base+'finance_book?order=seq.asc',headers=headers,timeout=15)
    r.raise_for_status()
    return [item['body'] for item in r.json()]
assert 'sequence_gap' in record(2,events[1]).text
with concurrent.futures.ThreadPoolExecutor(3) as pool:
    answers=list(pool.map(lambda _:record(1,events[0]),range(3)))
for answer in answers:answer.raise_for_status()
assert ledger(h)==events[:1] and ledger(h2)==[]
assert 'version_conflict' in record(1,events[0][:-1]+["changed"]).text
assert not record(2,events[1][:3]+["F2","2026-12-31","2026-01-01"]).ok
for n,line in enumerate(events[1:],2):
    record(n,line).raise_for_status()
    assert record(n,line).json()['body']==line
assert ledger(h)==events and ledger(h2)==[]
assert requests.delete(base+'finance_book?site=eq.'+site,headers=h,timeout=15).status_code==403


def post_book(headers,doc,seq,op,fields,scope=site):
    row=[str(op),doc,"2026-12-25T11:00:00Z"]+fields
    return requests.post(base+'rpc/finance_record',json=dict(s=scope,d=doc,n=seq,b=row),headers=headers,timeout=15)
def compete(attempts):
    with concurrent.futures.ThreadPoolExecutor(2) as pool:
        results=list(pool.map(lambda args:post_book(*args),attempts))
    assert sorted(r.status_code for r in results)==[200,409], [r.status_code for r in results]
    winner=0 if results[0].ok else 1
    assert post_book(*attempts[winner]).json()==results[winner].json()
    return winner
another_site=uid()
sql(f"insert into private.finance_access values('{actor}','{another_site}',true,now()+interval '1 hour')")

def quote(ref):
    return [ref,'Test','100000','0','V1','2099-12-31']
assert post_book(h2,uid(),1,0,quote(' fac1 ')).status_code==409
assert post_book(h,uid(),1,0,quote('FAC1'),another_site).ok
assert not post_book(h,uid(),1,0,quote('Q1')[:2]+['NaN']+quote('Q1')[3:]).ok
docs=[uid(),uid()]
agents=[h,h2]
for k in range(2):post_book(agents[k],docs[k],1,0,quote('D'+str(k))).raise_for_status()
race=[(headers,doc,2,1,[ref,'2026-12-25','2027-01-31']) for headers,doc,ref in zip(agents,docs,['F-A',' f-a '])]
winner=compete(race)
assert post_book(*race[1-winner]).json()['message']=='reference_already_used'
assert post_book(agents[1-winner],docs[1-winner],2,1,['F-B','2026-12-25','2027-01-31']).ok
assert post_book(h,docs[0],3,3,['P1','60000','2026-12-26']).ok
assert post_book(h2,docs[1],3,3,['p1','100','2026-12-26']).status_code==409
assert post_book(h,docs[0],4,2,['CR1','10000','Retour']).ok
assert not post_book(h,docs[0],5,3,['P2','30001','2026-12-26']).ok
assert post_book(h,docs[0],5,3,['P2','30000','2026-12-26']).ok
assert not post_book(h,book,6,4,['Autre','Agent']).ok
print('Finance: two agents, invoice race, external payment reference and remaining balance passed')

sql(f"update private.finance_access set can_write=false where actor='{actor}'")
assert send(payload).status_code==403 and read(h)==[]
print('finance: Auth, RLS, exact replay, concurrency, conflicts and revocation passed')

assert push_link(link).status_code==403

assert requests.post(base+'rpc/finance_access_check',headers=h,json={'s':site},timeout=15).json() is False

assert record(1,events[0]).status_code==403 and ledger(h)==[]
