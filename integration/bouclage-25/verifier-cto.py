# A portfolio acceptance gate, limited to the delta after the last attested R10.
import collections, json, os, pathlib, re, subprocess, time, urllib.request
from concurrent.futures import ThreadPoolExecutor
directory=pathlib.Path('integration/bouclage-25')
meta=json.loads((directory/'cto.json').read_text())
start=meta['baseline']
assert start=='5ae72af21cc53c600ab4149d0d4a2d3e0c04cc30'
def git(*args):
    return subprocess.check_output(['git',*args],text=True).strip()
def delta(a,b,areas=('.',)):
    return set(git('diff','--name-only','--no-renames',a,b,'--',*areas).splitlines())
def blob(r,p):
    return git('ls-tree',r,'--',':(literal)'+p)
def nested(a,b):
    assert git('merge-base',a,b)==a,('not ancestor',a,b)
def no_database_changes(files):
    assert not any({'migrations','hosted-migrations'}&set(p.split('/')) for p in files)
def tracked(files):
    return {p for p in files if p.startswith(('integration/NAXA/','integration/FAMILLE-NAXA/','qa/'))}
prior=json.loads(git('show',start+':integration/bouclage-25/reprise.json'))
main=git('rev-parse','origin/main')
assert main==meta['main'],('main changed',main)
nested(prior['main'],main)
assert delta(prior['main'],main)=={'.github/workflows/jobly-hosted-delta.yml','.github/workflows/jobly-preflight.yml'}
nested(meta['prior_candidate'],'HEAD')
assert not tracked(delta(meta['prior_candidate'],'HEAD'))
print('MAIN_PREFLIGHT_DELTA_ONLY',main)
nested(start,'HEAD')
merged=git('merge-tree','--write-tree',main,'HEAD')
base=git('merge-base',main,'HEAD')
before=delta(base,main)
proposed=delta(base,'HEAD')
impact=delta(main,merged)
assert not (impact-proposed)
for p in sorted(before&proposed):
    assert blob('HEAD',p)==blob(main,p),('concurrent path',p)
no_database_changes(impact)
print('ASSEMBLY',merged,'MAIN',main,'COMMON',len(before&proposed),'MIGRATIONS_DELTA 0',flush=True)
source_tip=meta['heads']['bulk/qualification-20261225']
nested(source_tip,'HEAD')
assert git('rev-parse','origin/bulk/qualification-20261225') in {start,meta['prior_candidate'],git('rev-parse','HEAD')}
assert all(p.startswith(('integration/bouclage-25/', '.github/workflows/cto-registre.yml')) or p=='integration/CONTINUITE_BULK_25_APPS_20261225.md' for p in delta(source_tip,'HEAD'))
assert len(meta['heads'])==14 and meta['heads'].keys()==prior['heads'].keys()
for name,rev in meta['heads'].items():
    previous=prior['heads'][name]
    nested(previous,rev)
    no_database_changes(delta(previous,rev))
    if name.startswith('work/'):
        assert git('rev-parse','origin/'+name)==rev,('branch advanced',name)
        if name not in meta['independent']:assert rev==previous
    print('PIN',name,rev)
assert len(meta['independent'])==5
assert len(meta['owners'])>=3
seen=set()
for team,rev in meta['owners'].items():
    nested(start,rev)
    nested(rev,source_tip)
    files=delta(start,rev)
    assert not (seen&files),('collision',team,seen&files)
    seen.update(files)
    for path in files:
        assert blob(rev,path) and blob(rev,path)==blob(merged,path),('dropped file',path)
        if path.startswith('.github/workflows/'):
            workflow=git('show',rev+':'+path)
            assert not re.search(r'(?m)^\s*(?:actions|contents|id-token):\s*write|secrets\.',workflow),path
    print('OWNER',team,rev,len(files))
assert seen==delta(start,source_tip),('unowned',seen.symmetric_difference(delta(start,source_tip)))
changes=tracked(seen)
assert changes==set(meta['sources']),('source mismatch',changes.symmetric_difference(meta['sources']))
for p,proof in meta['sources'].items():
    check=meta['checks'][str(proof['run'])]
    assert proof['job'] in check['jobs'] and check['kind']=='product'
    nested(start,check['sha'])
    assert blob(check['sha'],p)==blob(merged,p) and git('rev-parse',merged+':'+p)==proof['blob'],('post-test modification',p)
superseded=[]
for path in prior['sources']:
    if blob(start,path)!=blob(merged,path):
        assert path in changes,path
        superseded.append(path)
print('PRIOR_FILES',len(prior['sources']),'REPLACED_WITH_PROOF',len(superseded),'NEW_SOURCES',len(changes))
for name,proof in meta['independent'].items():
    rev=meta['heads'][name]
    test=meta['checks'][str(proof['run'])]
    assert test['kind']=='product' and proof['job'] in test['jobs']
    nested(prior['heads'][name],test['sha'])
    nested(test['sha'],rev)
    assert all(p.startswith('docs/') and p.endswith('.md') for p in delta(test['sha'],rev)),name
    assert set(proof['paths'])==delta(prior['heads'][name],rev),name
    print('INDEPENDENT',name,len(proof['paths']),'changes',test['sha'])
fail=[]
prefix='integration/FAMILLE-NAXA/'
paths=[prefix+'apps/',prefix+'packages/']
def symbols(r,p,names):
    if not blob(r,p):return set()
    src=git('show',r+':'+p)
    return {name for name in names if re.search(r'(?<![\w$])'+re.escape(name)+r'(?![\w$])',src)}
lines=git('show','HEAD:integration/REVUE_R03_R04.tsv').splitlines()[1:]
assert len(lines)==106
groups=collections.defaultdict(list)
for i,line in enumerate(lines,1):
    project,f,old_symbols,_=line.split('\t')
    path='integration/'+project+'/'+f
    if path not in impact:
        groups['MAIN_RETAINED'].append(i)
        continue
    names=set(old_symbols.split(','))-{''}
    lost=symbols(main,path,names)-symbols(merged,path,names)
    if lost:
        print('REVIEW',i,','.join(sorted(lost)))
        fail.append('symbol removal '+str(i))
        groups['MAIN_SYMBOLS_REMOVED'].append(i)
    elif not blob(merged,path):
        groups['REDIRECTION_OR_DELETION'].append(i)
    else:groups['CHANGED'].append(i)
for key,values in groups.items():print('REGISTER',key,len(values),','.join(map(str,values)))

assert not fail,fail
# Individually compare the 101 files from the original reconciliation.
first="a791f5b9cf9546ec92efbcd9786d4f9810615805"
initial=delta(first+"^",first,paths)
assert len(initial)==101, len(initial)
same=0
for path in sorted(initial):
    entry=blob(merged,path)
    assert entry,('removed',path)
    if blob(first,path)==entry:same+=1
    else:
        print("EVOLVED",path)
        if path.endswith(('.ts','.mjs','.tsx','.kt','.kts','.xml','.java')):
            contents=git("show",merged+":"+path)
            assert not re.search(r'^(<<<<<<<|>>>>>>>) ',contents,re.M),path
print('R10_INITIAL',len(initial),'IDENTICAL',same,'EVOLVED',len(initial)-same)

for entry in meta['distribution']:
    test=meta['checks'][str(entry['run'])]
    assert test['kind']=='build' and entry['job'] in test['jobs']
    workflow=git('show',test['sha']+':.github/workflows/'+entry['workflow']+'.yml')
    assert entry['sha'] in workflow or (entry['app']=='kiosko' and entry['sha']==test['sha'] and 'matrix.sha || github.sha' in workflow),entry['app']
    target=meta['heads'][entry['branch']]
    assert not delta(entry['sha'],target,entry['scope']),('changed release code',entry['app'])
    if entry.get('digest'):
        assert re.fullmatch('[a-f0-9]{64}',entry['digest']) and entry['bytes']>0
print('DISTRIBUTION',len(meta['distribution']))
for r in meta.get('devices',[]):
    proof=meta['checks'][str(r['run'])]
    assert proof['sha']==meta['owners']['bulk/cto-r13-2512']
    assert r['job'] in proof['jobs'] and r['digest'] and r['artifact']
    workflow=git('show',proof['sha']+':.github/workflows/cto-r13.yml')
    match=meta['independent']['work/naxa-'+r['app']]
    assert str(match['run'])==r['source_run']
    source=meta['checks'][r['source_run']]['sha']
    assert all(token in workflow for token in (r['artifact'],r['digest'],source,r['source_run']))
print('DEMO_APK',len(meta.get('devices',[])))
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
assert meta['checks']['51770888067']=={'sha':start,'jobs':[160047723226],'kind':'baseline'}
with ThreadPoolExecutor(max_workers=4) as pool:
    list(pool.map(verify_run,meta['checks'].items()))
for r in meta['additional']:
    assert r['sha']==meta['prior_candidate']
    verify_run((str(r['run']),dict(jobs=[r['job']],sha=r['sha'],kind='supplement')))
assert len(set(meta['parameters_missing']))==15
for r in meta['deployment_checks']:
    nested(r['sha'],main)
    url=os.environ['GITHUB_API_URL']+'/repos/'+os.environ['GITHUB_REPOSITORY']+'/actions/runs/'+str(r['run'])+'/jobs?per_page=100'
    request=urllib.request.Request(url,headers={'Authorization':'Bearer '+os.environ['GH_TOKEN']})
    with urllib.request.urlopen(request,timeout=30) as fh:
        reported=json.load(fh)['jobs']
    assert {j['id']:j['conclusion'] for j in r['jobs']}=={j['id']:j['conclusion'] for j in reported if j['head_sha']==r['sha']}
    print('EXTERNAL_BLOCKERS_CONFIRMED',r['run'],sum(1 for j in reported if j['conclusion']=='failure'))
rows=meta['products']
assert [row['id'] for row in rows]==list(range(1,26))
assert len({row['page'] for row in rows})==25
for row in rows:
    page=(directory/row['page']).read_text()
    assert row['technical']=='🟡' and row['commercial']=='🔴'
    assert row['proofs'] and row['limits'] and row['next'] and row['owner']
    assert row['target_proven'] is False
    for proof in row['proofs']:
        check=meta['checks'][str(proof['run'])]
        assert check['kind']=='product' and proof['job'] in check['jobs']
        assert '/actions/runs/{run}/job/{job}'.format(**proof) in page and check['sha'] in page
    if row.get('units'):
        assert row['threshold']==(row['units']*9+9)//10
for i,n in [('01',194),('04',37),('04-retraits',6),('18',61),('20',113),('21',99),('22',128),('23',142),('24',207)]:
    p=directory/('registre-'+i+'.tsv')
    assert len(p.read_text().splitlines())==n+1
summary=collections.Counter()
for check in meta['checks'].values():summary[check['kind']]+=len(check['jobs'])
print('R10_OK',len(rows),'SCOPES',dict(summary),'OWNED_PATHS',len(seen),'COLLISIONS 0')
print('No commercial sign-off, deployment or live migration.')
