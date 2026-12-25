# A portfolio acceptance gate, limited to the delta after the last attested R10.
import collections, json, os, pathlib, re, subprocess, time, urllib.request
from concurrent.futures import ThreadPoolExecutor
directory=pathlib.Path('integration/bouclage-25')
previous=json.loads((directory/'cto.json').read_text())
meta=json.loads((directory/'six-preuves.json').read_text())
start=meta['baseline']
assert start=='d5b9c8d3d80bebb21ea1376919dff50139a10d95'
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
main=git('rev-parse','origin/main')
assert main==meta['main']
nested(previous['main'],main)
assert delta(previous['main'],main)=={'.github/workflows/jobly-plus-replay-access.yml'}
nested(start,'HEAD')
base=git('merge-base',main,'HEAD')
merged=git('merge-tree','--write-tree',main,'HEAD')
impact=delta(main,merged)
proposed=delta(base,'HEAD')
before=delta(base,main)
assert not (impact-proposed)
for path in before & proposed:
    assert blob('HEAD',path)==blob(main,path),('collision main',path)
no_database_changes(impact)
no_database_changes(delta(start,'HEAD'))
print('SIMULATION',main,merged,'COLLISIONS 0 MIGRATIONS 0',flush=True)
assert len(previous['heads'])==14 and len(previous['independent'])==5
for name,rev in previous['heads'].items():
    if name.startswith('work/'):
        assert git('rev-parse','origin/'+name)==rev, ('branch moved',name)
    else:
        nested(rev,start)
        assert git('rev-parse','origin/'+name) in {start,'f943f18187c79567b1dd25241b470df69aebd42a',git('rev-parse','HEAD')}
        rev=git('rev-parse','HEAD')
    print('PIN',name,rev)

nested('3e4c84007964ba4f034236f06aa3e3f904e696a6','HEAD')
assert not delta('f943f18187c79567b1dd25241b470df69aebd42a',merged,['integration/NAXA','integration/FAMILLE-NAXA'])
for file in ('six-ecarts.tsv','six-correspondances.tsv','six-taches.json','verifier-traces.py','six-traces.md'):
    name='integration/bouclage-25/'+file
    assert blob('3e4c84007964ba4f034236f06aa3e3f904e696a6',name)==blob(merged,name),name
changed=delta(start,'HEAD')
seen=set()
for name,team in meta['teams'].items():
    parent=team['base']
    tip=team['tip']
    nested(start,parent)
    nested(parent,tip)
    nested(tip,'HEAD')
    assert git('rev-parse','origin/'+name)==tip, ('team advanced',name)
    files=delta(parent,tip)
    assert files and not seen&files,('team collision',name,seen&files)
    for path in files:
        assert blob(merged,path) and blob(merged,path)==blob(tip,path),('source lost',path)
        if path.startswith(('integration/','qa/')):
            ids=team['jobs']
            matches=[entry for entry in meta['checks'].values() if set(ids)&set(entry['jobs']) and blob(entry['sha'],path)==blob(merged,path)]
            assert matches,('no successful check on this file',path)
    seen.update(files)
    print('TEAM',name,tip,len(files))
for p in changed-seen:
    assert p.startswith(('integration/bouclage-25/', '.github/workflows/six-')) or p in meta['documents'],('unowned',p)
for p in changed:
    if p.startswith('.github/workflows/'):
        assert not re.search(r'(?m)^\s*(?:actions|contents|id-token):\s*write|secrets\.',git('show',merged+':'+p)),p
for proof in meta['android']:
    wf=git('show',meta['checks'][str(proof['run'])]['sha']+':.github/workflows/six-android.yml')
    assert 'app: '+proof['app']+", source: '"+proof['source']+"'" in wf
    assert proof['job'] in meta['checks'][str(proof['run'])]['jobs']
    scope=['integration/FAMILLE-NAXA/apps/android/'+proof['app']+'/src/main','integration/FAMILLE-NAXA/apps/android/'+proof['app']+'/build.gradle.kts','integration/FAMILLE-NAXA/packages/core-android']
    assert not delta(proof['source'],merged,scope),('release evidence outdated',proof['app'])
assert len({record['app'] for record in meta['android']})==4

origins=json.loads((directory/'six-origines.json').read_text())
choices='integration/FAMILLE-NAXA-choix.json'
def picks(rev):
    return {row['path']:row for row in json.loads(git('show',rev+':'+choices))}
old,new=picks(start),picks(merged)
assert old.keys()==new.keys()
switches={p for p in old if old[p]!=new[p]}
assert len(switches)==3
for app,o in origins.items():
    p=o['path']
    rev=git('rev-parse',merged+':integration/'+o['root']+'/'+p)
    assert rev==o['blob'],('source continuity',app)
    if p in switches:
        assert new[p]['selected'] in old[p]['alternatives']
        assert new[p]['branch']==o['branch']
        assert git('rev-parse',merged+':'+new[p]['selected'])==rev
        assert git('rev-parse',merged+':'+old[p]['selected'])==git('rev-parse',start+':integration/'+o['root']+'/'+p)
    print('DOCUMENT',app,rev)
assert switches=={origins[k]['path'] for k in ['loyable','grillad','zipple']}
assert len(origins)==6
assert len(meta["continuations"])==6
for path,sha in meta["continuations"].items():
    assert git('rev-parse',merged+':integration/'+path)==sha,path
print('COMPLEMENTS',len(meta["continuations"]))
source=(directory/'six-historique.tsv').read_text().splitlines()[1:]
assert len(source)==644
def manifest(rev):
    rows=git('ls-tree','-r',rev,'--','integration/FAMILLE-NAXA/apps/android','integration/NAXA/android/app').splitlines()
    return {row.split('\t',1)[1]:row.split('\t',1)[0].split()[2] for row in rows if '\t' in row}
initial_table,table=manifest(start),manifest(merged)
historical=set()
missing=[]
for app,o in origins.items():
    nb=kt=equal=equal_kt=0
    for row in source:
        key,digest,path=row.split('\t')
        if app!=key:continue
        assert re.fullmatch('[0-9a-f]{40}',digest) and path.startswith(o['android']+'/src/main/')
        p='integration/'+o['root']+'/'+path
        assert p in table and p not in historical,('missing or duplicate',p)
        historical.add(p)
        if p not in initial_table:
            assert table[p]==digest,p
            missing.append(p)
        nb+=1
        kt+=int(p.endswith('.kt'))
        equal+=int(table[p]==digest)
        equal_kt+=int(p.endswith('.kt') and table[p]==digest)
    assert (nb,kt)==(o['count'],o['kt'])
    assert equal==meta['identical'][app],(app,equal)
    print('ANDROID_MAIN',app,'paths',nb,'identical',equal,'changed',nb-equal,'kotlin',kt,'kt_identical',equal_kt)
assert len(historical)==644 and len(missing)==3
print('RESTORED',*missing)
indexed={}
for row in (directory/'six-ecarts.tsv').read_text().splitlines()[1:]:
    app,status,path,source_id,previous_id,now=row.split('\t')
    p='integration/'+origins[app]['root']+'/'+path
    assert p not in indexed and initial_table.get(p,'-')==previous_id and table.get(p)==now,p
    indexed[p]=source_id
prefixes=tuple('integration/'+o['root']+'/'+o['android']+'/src/main/' for o in origins.values())
added={p for p in table if p.startswith(prefixes) and p not in historical}
assert len(added)==10 and added=={p for p,h in indexed.items() if h=='-'},('additional files',len(added))
assert len(indexed)==50
for row in source:
    app,digest,path=row.split('\t')
    p='integration/'+origins[app]['root']+'/'+path
    if digest!=table[p] or p in missing:
        assert indexed.get(p)==digest,p
print('ADDITIONS 10 MODIFIED 37 RESTORED 3')
subprocess.run(['python3',str(directory/'verifier-six-identites.py'),'--references',merged],check=True)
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
assert meta['checks']['51774726931']==dict(sha=start,jobs=[160060138705],kind='baseline')
with ThreadPoolExecutor(max_workers=4) as pool:
    list(pool.map(verify_run,meta['checks'].items()))
print('R10_SIX_OK',len(historical),'files, 6 documents, 14 references,',len(seen),'team changes, 0 collisions')
print('No production access, issuance, deployment, financial action or merger.')
