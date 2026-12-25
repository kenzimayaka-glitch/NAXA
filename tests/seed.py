import json, os, uuid, secrets, requests, subprocess, pathlib
key=os.environ['ANON_KEY']
site=str(uuid.uuid4())

def fixture_actor():
    email=str(uuid.uuid4())+'@example.com'
    password=secrets.token_urlsafe(24)
    r=requests.post(os.environ['API_URL']+'/auth/v1/signup',headers={'apikey':key},json=dict(email=email,password=password),timeout=15)
    r.raise_for_status()
    actor=str(uuid.UUID(r.json()['user']['id']))
    q=f"insert into private.logistics_access values('{actor}','{site}',true,now()+interval '1 hour')"
    subprocess.run(['psql',os.environ['DB_URL'],'-v','ON_ERROR_STOP=1','-c',q],check=True)
    return dict(email=email,password=password,actor=actor)

# Two synthetic operators on the same disposable site. Only the instrumentation
# APK receives the accounts. The demonstration APK is built on another runner.
path=pathlib.Path('app/src/androidTest/assets/fixture.json')
path.parent.mkdir(parents=True,exist_ok=True)
path.write_text(json.dumps(dict(**fixture_actor(),key=key,site=site,peer=fixture_actor())))

runner=pathlib.Path('app/src/debug/assets/runner.json')
runner.parent.mkdir(parents=True,exist_ok=True)
runner.write_text(json.dumps(dict(key=key,site=site)))
