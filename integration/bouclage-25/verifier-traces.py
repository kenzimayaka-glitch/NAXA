"""Read only the attested delta. No rebuild or business operation."""
import json, os, pathlib, subprocess, time, urllib.request
from concurrent.futures import ThreadPoolExecutor
directory=pathlib.Path("integration/bouclage-25")
def git(*args):
    return subprocess.check_output(['git',*args],text=True).strip()
candidate='f943f18187c79567b1dd25241b470df69aebd42a'
checks=json.loads((directory/'six-taches.json').read_text())
assert git('merge-base',candidate,'HEAD')==candidate
assert git('rev-parse','origin/main')=='7438bc48e5a38f2d515ad84deb3b45c5d613b78d'
assert git('rev-parse','origin/bulk/qualification-20261225') in (candidate,git('rev-parse','HEAD'))
changed=set(git('diff','--no-renames','--name-only',candidate,'HEAD').splitlines())
assert all(p.startswith(('integration/bouclage-25/six-', 'integration/bouclage-25/verifier-traces.py',
                         '.github/workflows/six-traces.yml')) for p in changed),changed
merged=git('merge-tree','--write-tree','origin/main','HEAD')
assert git('diff','--name-only',candidate,merged,'--','integration/NAXA','integration/FAMILLE-NAXA','qa')==''
origins=json.loads((directory/'six-origines.json').read_text())
items={}
for line in (directory/'six-ecarts.tsv').read_text().splitlines()[1:]:
    key,_,path,_,_,sha=line.split('\t')
    items['integration/'+origins[key]['root']+'/'+path]=sha
assert len(items)==50
lines=(directory/'six-correspondances.tsv').read_text().splitlines()[1:]
assert len(lines)==50
for line in lines:
    p,sha,edit,test,run,job=line.split('\t')
    assert items.pop(p)==sha
    assert checks[run]['sha']==test and int(job) in checks[run]['jobs']
    for ref in [edit,test,merged]:
        assert git('rev-parse',ref+':'+p)==sha,('different file',p,ref)
    assert git('merge-base',candidate,edit)==edit,('outside history',p)
    print('MATCH',p.split('/')[-1],sha[:9],test[:9],run,job)
assert not items
def verify_run(pair):
    rid,record=pair
    ids=record['jobs']
    assert ids and len(ids)==len(set(ids))
    sha=record['sha']
    url=os.environ['GITHUB_API_URL']+'/repos/'+os.environ['GITHUB_REPOSITORY']+'/actions/runs/'+rid+'/jobs?per_page=100'
    req=urllib.request.Request(url,headers={"Authorization":"Bearer "+os.environ['GH_TOKEN'],"Accept":"application/vnd.github+json"})
    for attempt in range(4):
        try:
            with urllib.request.urlopen(req,timeout=20) as fh: jobs=json.load(fh)['jobs']
            break
        except Exception:
            if attempt==3: raise
            time.sleep(2**attempt)
    match=[j for j in jobs if j['id'] in ids and j['conclusion']=='success' and j['head_sha']==sha]
    assert len(match)==len(ids),(rid,'job not verified',ids)

    print('PROOF',rid,record['kind'],sha,len(match),flush=True)

checks['51780890288']=dict(sha=candidate,jobs=[160079843924],kind='R10')
with ThreadPoolExecutor(max_workers=4) as pool:
    list(pool.map(verify_run,checks.items()))
print('SOURCE_MATCH_OK 50/50',len(checks)-1,'source runs, plus R10',merged)
print('File equality only. No inference of dedicated test coverage.')
