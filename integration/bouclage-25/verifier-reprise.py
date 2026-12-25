import ast,subprocess,pathlib,json,os,time,urllib.request
from concurrent.futures import ThreadPoolExecutor
meta=json.loads(pathlib.Path("integration/bouclage-25/reprise.json").read_text())
start=meta['prior']
sources=meta['sources']
expected=meta['heads']
assert len(expected)==14 and len(meta['products'])==25

def git(*args):
    return subprocess.check_output(['git',*args],text=True).strip()
script=pathlib.Path('integration/qualification-14/compose.py')
refs={}
for n in ast.parse(script.read_text()).body:
    if isinstance(n,ast.Assign) and getattr(n.targets[0],'id',None) in ['modules','standalone']:
        refs[n.targets[0].id]=ast.literal_eval(n.value)
assert len(refs)==2
prior='53256d52d06e454140cbce920000c4e2fafc5b09'
main=git('rev-parse','origin/main')
# Immutable reference base plus exact inspection of any new work on main.
assert git('merge-base',meta['main'],main)==meta['main']
if main!=meta['main']:
    newer=git('diff','--name-only','--no-renames',meta['main'],main).splitlines()
    assert all(p.startswith('.github/workflows/') for p in newer),('new files on main',newer)
    print('MAIN_CI_EVOLUTION',main,*newer)
assert git('merge-base',start,'HEAD')==start
merged=git('merge-tree','--write-tree',main,'HEAD')
print('MAIN',main,'HEAD',git('rev-parse','HEAD'),'ASSEMBLY',merged,flush=True)
fail=[]
prefix='integration/FAMILLE-NAXA/'
paths=[prefix+'apps/',prefix+'packages/']
def delta(a,b,areas):
    return set(git('diff','--name-only','--no-renames',a,b,'--',*areas).splitlines())
def blob(r,p):return git('ls-tree',r,'--',':(literal)'+p)
# Include changes in main since the actual merge base, even if the PR
# still reports its original base revision.
base=git('merge-base',main,'HEAD')
before=delta(base,main,['.'])
proposed=delta(base,'HEAD',['.'])
impact=delta(main,merged,['.'])
print('BASE',base,'MAIN_DELTA',len(before),'PR',len(proposed),'MERGED_DELTA',len(impact))
# Compare metadata by tree. Avoid checking out, applying or making
# assumptions on the numbering of database scripts.
def migrations(files):
    return {p for p in files if {'migrations','hosted-migrations'} & set(p.split('/'))}
print('MIGRATIONS_DELTA',len(migrations(impact)))
fail.extend('migration '+p for p in sorted(migrations(impact)))
print('COMMON',len(before & proposed))
for p in sorted(before & proposed):
    if blob('HEAD',p)!=blob(main,p):fail.append('concurrent '+p)
if impact-proposed:fail.append('changes outside PR')
changed=delta(prior,'HEAD',['integration'])
for name in git('for-each-ref','--format=%(refname:short)','refs/remotes/origin/work/').splitlines():
    if name.removeprefix('origin/work/') in {*refs['modules'],*refs['standalone']}:continue
    branch=delta(git('merge-base',main,name),name,['integration'])
    overlap=sorted(p for p in branch & changed if blob(merged,p)!=blob(name,p))
    print('EXTRA',name,'OVERLAP',len(overlap))
    fail.extend(name+' '+p for p in overlap)
print('MODIFIED',len(changed))
for p in sorted(changed):
    if '/migrations/' in p or '/hosted-migrations/' in p:fail.append('migration '+p)
    if blob('HEAD',p)!=blob(merged,p):fail.append('merge '+p)
for kind,group in refs.items():
    for name,old in group.items():
        new=git('rev-parse','origin/work/'+name)
        if new==old:
            print('UNCHANGED',name);continue
        files=delta(old,new,paths if kind=='modules' else ['.'])
        if kind=='standalone':
            print('INDEPENDENT',name,new,len(files));continue
        diverged=[]
        for p in sorted(files):
            if blob(new,p)==blob(merged,p):continue
            # The donor must exactly match the prior integrated file. Each successor
            # must be traceable to the tested commit and the blob in the merged tree.
            if p in sources and blob(new,p)==blob(start,p) and blob(start,p):
                change=sources[p]
                proof=meta['checks'][str(change['run'])]['sha']
                if git('merge-base',start,proof)==start and blob(merged,p)==blob(proof,p) and git('rev-parse',proof+':'+p)==change['blob']:
                    print('TESTED_SUCCESSOR',name,change['run'],p)
                    continue
            # The Edu branch uses the historical product name. Require
            # the exact rename to the prior version before accepting the
            # tested change that blocks revoked notifications.
            if name=='naxa-edu' and p==prefix+'apps/web/campus237/src/school-notification.mjs' and p in sources:
                donor=git('show',new+':'+p)
                reference=git('show',start+':'+p)
                if donor.count('CAMPUS237')==1 and donor.replace('CAMPUS237','NAXA Edu')==reference and sources[p]['run']==51766940042:
                    print('EDU_BRAND_AND_REVOCATION',p)
                    continue
            # Two reviewed merges instead of wholesale file replacement.
            # Source and integrated versions are both pinned. A later
            # change on either side requires another review.
            if name=='vigil-by-naxa' and p in [prefix+'apps/web/naxa-security/src/'+n for n in ('security-api.ts','main.tsx')]:
                donor='3f0eba889a4a1adfb54d5b5aad093d332dd0daee'
                integrated='192c1fba108063c4710ba901b2e3a0efae0dc883'
                if blob(new,p)==blob(donor,p) and blob(start,p)==blob(integrated,p) and (blob(merged,p)==blob(start,p) or p in sources):
                    print('COMBINED 51754872768',p)
                    continue
            diverged.append(p)
            r=blob(new,p)
            if r and blob(merged,p)==blob(old,p):print('CANDIDATE',name,r.split()[0],r.split()[2],p)
        print('DELTA',name,new,len(files),'OPEN',len(diverged))
        fail.extend(name+' '+p for p in sorted(diverged))
# The original register is indexed after the header. Presence alone
# is not evidence that a user journey works.
import re,collections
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
# Record pushes to main for release review. A matching workflow file
# still needs a matching path filter before it can run.
for path in git('ls-tree','-r','--name-only',merged,'--','.github/workflows').splitlines():
    import re
    body=git('show',merged+':'+path)
    trigger=re.search(r'(?m)^  push:.*(?:\n    .*)*',body)
    if trigger and ('branches' not in trigger[0] or re.search(r'(?<![\w-])main(?![\w-])',trigger[0])):
        print('REVIEW MAIN PUSH',path)
# This PR must preserve the administrative UI and its disabled PWA profile.
control=prefix+'apps/web/naxa-control/'
retained=['AccessPanel.tsx','ClientProvisionPanel.tsx','client.mjs','main.tsx','StaffPanel.tsx',
          'LoyableClientPanel.tsx','ManagedPasswordPanel.tsx','ProfilePanel.tsx',
          'release-profile.mjs','release-profile.test.mjs','BillingPanel.tsx','BaCommissionsPanel.tsx']
for file in retained:
    path=control+'src/'+file
    if not blob(main,path):fail.append('missing control '+file)
    elif blob(merged,path)!=blob(main,path):
        reference='a5062da0e83624e49eb49ecd498eaf0d01407fa3'
        overview='751ef76691e55b7539af26918c27b4f3307ce536'
        # Only the two additions verified by the dashboard checks
        # can differ from the restored authorization implementation.
        if file not in ('main.tsx','client.mjs') or blob(main,path)!=blob(reference,path) or blob(start,path)!=blob(overview,path) or (blob(merged,path)!=blob(start,path) and path not in sources):
            fail.append('review control '+file)
        else:print('DASHBOARD',file,overview)
profile=git('show',merged+':'+control+'build-release.mjs')
if not all(token in profile for token in ['pwa-preview','authentication:false','payments:false','scoped_staff_preview_origin']):
    fail.append('review inactive PWA')
print('CONTROL compared',len(retained),'files with main')
register=git('show',merged+':integration/REPRISE_35_JOBLY.md')
cases=[row.split('|') for row in register.splitlines() if row.startswith('| ') and chr(96) in row]
unique={(row[1].strip(),row[2].strip()) for row in cases}
assert len(unique)==len(cases)==35
def credited_case(row):
    if row[3].strip() in ('Réussi','Enrôlement pilote réussi'):return True
    # Job 159961480787 completed the reboot case and subsequently
    # failed in navigation. Only credit this exact case and evidence.
    return (row[1].strip()=='naxaservices' and
            row[2].strip(chr(96)+' ')=='B1HostedRebootSessionTest.authenticatedRecoveryAfterBoot' and
            row[3].strip()=='Réussi dans une campagne partielle' and
            '/runs/51744064125/job/159961480787)' in row[4])
credited=[row for row in cases if credited_case(row)]
assert all('github.com/kenzimayaka-glitch/NAXA/actions/runs/' in row[4] for row in credited)
print('ANDROID REGISTER',len(credited),'of',len(cases),'documented across multiple revisions')
for row in cases:
    if row not in credited:print('PENDING',row[1].strip(),row[2].strip())
print('Structural check only. No release or merge authorization.')
for p in fail[:50]: print('OPEN',p)
assert not fail, len(fail)
print('PASS no new module divergence or migration edits')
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
# Verify the previous record without attributing superseded code to the current release.
previous=json.loads(git('show',start+':integration/bouclage-25/revisions.json'))
replaced=[]
for path,rev in previous['source_proofs'].items():
    assert blob(rev,path),path
    if blob(rev,path)!=blob(merged,path):
        assert path in sources,('unreviewed evolution',path)
        replaced.append(path)
print('HISTORICAL_FILES',len(previous['source_proofs']),'SUPERSEDED',len(replaced))
for name,pin in expected.items():
    old=previous['heads'][name]
    assert git('merge-base',pin,old)==old
    if name.startswith('work/'):
        assert git('rev-parse','origin/'+name)==pin, ('moved branch',name)
    else:
        assert git('merge-base',pin,'HEAD')==pin
    assert not migrations(delta(old,pin,['.']))
    print('PIN',name,pin)
# Compare the application, integration and scenario deltas. Do not count workflow or report text as product tests.
def product_path(p):
    return (p.startswith('integration/NAXA/') or p.startswith('integration/FAMILLE-NAXA/') or p.startswith('qa/'))
actual={p for p in delta(start,merged,['integration','qa']) if product_path(p)}
assert set(sources)==actual,sorted(actual.symmetric_difference(sources))
for path,record in sources.items():
    linked=meta['checks'][str(record['run'])]
    proof=linked['sha']
    assert blob(merged,path) and blob(merged,path)==blob(proof,path),('changed after test',path)
    assert git('rev-parse',merged+':'+path)==record['blob']
print('SOURCE_FILES_MATCH',len(sources))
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
    if record['branch']=='qa/metiers-deux-clients-2512':
        assert sha=='68f08201f1e9b03cbc5cdc0eb75751b08bf96864'
        flow=git('show',sha+':.github/workflows/ledger-race.yml')
        for app in ['btp','collect','finance','logistics']:
            assert ('product: '+app+'\n            source: '+expected['work/naxa-'+app]) in flow
        return rid,len(match),record['scope']
    target=expected[record['branch']]
    assert git('merge-base',sha,target)==sha,(rid,'unexpected revision')
    if record['branch'].startswith('work/') and rid in meta['checks']:
        changes=delta(sha,target,['.'])
        assert all(p.startswith('docs/') or p.endswith('.md') for p in changes),(rid,'standalone source drift',changes)
    return rid,len(match),record['scope']
for label,rows in [('HISTORY',previous['checks']),('CURRENT',meta['checks'])]:
    coverage=set()
    with ThreadPoolExecutor(max_workers=4) as pool:
        for rid,count,scope in pool.map(verify_run,rows.items()):
            assert all(1<=n<=25 for n in scope)
            coverage.update(scope)
            print('JOB',label,rid,count,scope,flush=True)
    assert coverage==set(range(1,26)),sorted(coverage)
    print(label,'SCOPES',len(coverage),'RUNS',len(rows),'JOBS',sum(len(r['jobs']) for r in rows.values()))
for num,product in enumerate(meta['products'],1):
    assert product['id']==num
    page=pathlib.Path('integration/bouclage-25',product['page']).read_text()
    assert product['technical'] in page and product['commercial'] in page
    assert product['evidence'] and product['open']
    for link in product['evidence']:
        run=meta['checks'][str(link['run'])]
        url='/actions/runs/'+str(link['run'])+'/job/'+str(link['job'])
        assert link['job'] in run['jobs'] and num in run['scope'] and url in page and run['sha'] in page
assert len(list(pathlib.Path('integration/bouclage-25').glob('[0-9][0-9]-*.md')))==25
release=meta['release']
variants=release['jobs']
assert len(set(x['app'] for x in variants))==len(variants)==15
assert git('merge-base',release['sha'],'HEAD')==release['sha']
android_changes=delta(release['sha'],merged,['integration/FAMILLE-NAXA/apps/android','integration/FAMILLE-NAXA/packages','integration/NAXA/android'])
# The 15 original build jobs must still cover the exact same application code.
# NAXA+ instrumentation and WideMeet are checked separately below.
assert not any(v['app']=='widemeet' for v in variants)
test_prefix='integration/NAXA/android/app/src/androidTest/java/cm/naxa/app/'
for path in sorted(android_changes):
    assert path in sources,('missing proof',path)
    rid=str(sources[path]['run'])
    rec=meta['checks'][rid]
    if path.startswith(test_prefix) and path.endswith('.kt'):
        assert rec['scope']==[1] and rec['sha']!=release['sha']
        print('INSTRUMENTATION',rid,path)
        continue
    assert path=='integration/NAXA/android/app/src/main/java/cm/naxa/app/ExpressScanScreen.kt',('release source changed',path)
    comp=meta['plusRelease']
    assert rec['scope']==[1] and rec['sha']==comp['source']
    assert comp['run']==51769949197 and comp['jobs']==[160044646570]
    assert git('merge-base',comp['sha'],'HEAD')==comp['sha']
    assert comp['source'] in git('show',comp['sha']+':.github/workflows/jobly-panier-release-2512.yml')
    diff=delta(comp['source'],merged,['integration/NAXA/android'])
    assert all(v.startswith(test_prefix) and v in sources for v in diff),diff
    verify_run((str(comp['run']),comp))
    for match in git('grep','-l','-F','ExpressLiveCamera(',merged,'--','integration/NAXA/android/app/src/main').splitlines():
        print('CAMERA_CALL_SITE',match)
    print('NAXA_PLUS_COMPACT_RELEASE',comp['run'],rid,path)
for variant in variants:
    target=expected['work/'+variant['app']] if variant['id']>=20 else release['sha']
    assert variant['sha']==target
    if variant['apk']: assert variant['bytes']>0 and re.fullmatch('[a-f0-9]{64}',variant['sha256'])
verify_run((str(release['run']),dict(branch='bulk/qualification-20261225',sha=release['sha'],jobs=[x['job'] for x in variants],scope=[])))
print('ANDROID_DELTA',len(variants),'UNSIGNED',sum(x['apk'] for x in variants))
print('R10_RECONCILED_25_DIFFERENTIAL_ONLY')
# Verify all case IDs without granting commercial approval to partial evidence.
for path,num in [('01',194),('04',37),('04-retraits',6),('18',61),('20',113),('21',99),('22',128),('23',142),('24',207)]:
    rows=pathlib.Path('integration/bouclage-25/registre-'+path+'.tsv').read_text().splitlines()
    assert len(rows)==num+1,(path,len(rows))
    print('INVENTORY_LINES',path,num)

review=pathlib.Path('integration/bouclage-25/DECISIONS.md').read_text()
for row in meta['decisions']:
    tab=pathlib.Path('integration/bouclage-25/registre-%02d.tsv'%row['id']).read_text().splitlines()[1:]
    assert set(row['refs']) <= {line.split('\t')[0] for line in tab}
    assert str(row['job']) in review and row['sha'] in review
    if str(row['run']) in meta['checks']:
        known=meta['checks'][str(row['run'])]
        assert known['sha']==row['sha'] and row['job'] in known['jobs'] and row['id'] in known['scope']
    else:
        assert str(row['run']) in meta['external']
        known=meta['external'][str(row['run'])]
        assert known['sha']==row['sha'] and row['job'] in known['jobs']
for rid,case in meta['external'].items():
    assert rid in {'51766107239','51766863854','51766745386','51768025161','51766700073'}
    # Independent test branches, each fixed to its own commit. Never count
    # either the observed BTP defect or the prototype as a shipped fix.
    req=urllib.request.Request(os.environ['GITHUB_API_URL']+'/repos/'+os.environ['GITHUB_REPOSITORY']+'/actions/runs/'+rid+'/jobs?per_page=100',headers={"Authorization":"Bearer "+os.environ['GH_TOKEN']})
    with urllib.request.urlopen(req,timeout=30) as fh:jobs=json.load(fh)['jobs']
    assert set(case['jobs'])<={j['id'] for j in jobs if j['conclusion']=='success' and j['head_sha']==case['sha']}
    if rid=='51768025161':
        wm=git('show',case['sha']+':.github/workflows/suite-wm-lint.yml')
        target='e937e585f5f29706dda96652fb766137af34c816'
        assert 'ref: '+target in wm and ':widemeet:lintVitalRelease' in wm and ':widemeet:assembleRelease' in wm
        assert not delta(target,merged,['integration/FAMILLE-NAXA/apps/android/widemeet','integration/FAMILLE-NAXA/packages'])
    print('ADDITIONAL_PROOF',rid,case['sha'])
print('REGISTER_CROSSCHECK_OK',len(meta['decisions']))

import csv
with open('integration/bouclage-25/visuel-01.csv',encoding='utf-8-sig',newline='') as handle:
    views=list(csv.DictReader(handle))
ids=pathlib.Path('integration/bouclage-25/registre-01.tsv').read_text().splitlines()[1:]
expected_ids={v.split('\t')[0] for v in ids}
assert len(views)==len(expected_ids)==194 and {v['ID'] for v in views}==expected_ids
assert all(v['parite']=='Ouverte' for v in views)
history=json.loads(pathlib.Path('integration/bouclage-25/visuel-01.json').read_text())
for r in history['info']:
    url=os.environ['GITHUB_API_URL']+'/repos/'+os.environ['GITHUB_REPOSITORY']+'/actions/jobs/'+str(r['job'])
    req=urllib.request.Request(url,headers={"Authorization":"Bearer "+os.environ['GH_TOKEN']})
    with urllib.request.urlopen(req,timeout=30) as fh: job=json.load(fh)
    assert job['head_sha']==r['sha'] and job['run_id']==r['run'] and job['conclusion']==r['conclusion']
    print('VISUAL_SOURCE',r['run'],r['conclusion'])
print('REVIEWED_VIEWS',len(views),'VISUAL_PARITY_APPROVED',0)
