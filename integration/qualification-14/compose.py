from subprocess import run,check_output
import os
os.environ.update(GIT_AUTHOR_NAME="Jobly CI",GIT_COMMITTER_NAME="Jobly CI",
                  GIT_AUTHOR_EMAIL="ci@localhost",GIT_COMMITTER_EMAIL="ci@localhost")
def git(*args, data=None):
    return check_output(['git',*args],input=data,text=True).strip()
shared='e0379d7012c3a46faceb30aa2e3b8883a11be335'
base='5aeee83a583d036a10bd50731d0eb854e9cd75fb'
modules={"agricolte":"6162956f25f5f8a4c6777619322e7ec899a4a562","cotiz":"8d3ae3bfd0982cb21b40a0ed34f10385b76d4e2d","naxa360":"bd5610ecb8ea4a15a9307df6ff5df8846a807798","naxa-edu":"8553ba691c158d925e752f40b01b34dffdc0920a","naxa-rh":"a17975a4797eb169eac11340adc115f577035f4b","suite-by-naxa":"a65b6d7012a0221542bc0206c779efed9d44d130","vigil-by-naxa":"15a3254c0d337da80ffff5e4d7fb7b279aa679dc","widemeet":"3ffbb5d6b1fea4bf8c1de719c290ee2010118dfa"}
standalone={"naxa-btp":"f66ae88259f72d4f68eb8171e939e7bc950b7259","naxa-collect":"e4c969ee654f5daf6717ff90851148f19b8aef84","naxa-finance":"1661ea728f8119d503f9465ada5804f9f9d25237","naxa-logistics":"08d8c0560019cba376437ecc427204b4c72d1b90","naxa-tv":"decad7eb547dc36d6dee3d254c0383bc6226d645"}
def add_dir(root,name,tree):
    # Keep exact mode and object id, including filenames with non-ASCII bytes.
    assert not git('ls-tree',root,'--',name),name
    contents=check_output(['git','ls-tree','-z',root])
    return check_output(['git','mktree','--missing','-z'],input=contents+f'040000 tree {tree}\t{name}\0'.encode()).decode().strip()
# Les seuls arbitrages autorisés concernent les versions fixes ci-dessus.
# Edu conserve le thème, la file de démonstration isolée et les filtres.
# DUO conserve les tests des deux applications et les attentes de fenêtre.
# Vigil conserve la navigation bilingue, une seule entrée Visiteur et le contrôle du site.
import tempfile
from pathlib import Path
rules={
  "integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/BookExchangeNativeScreen.kt": [
    "e0379d7012c3a46faceb30aa2e3b8883a11be335",
    0
  ],
  "integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/MainActivity.kt": [
    "8553ba691c158d925e752f40b01b34dffdc0920a",
    -1
  ],
  "integration/FAMILLE-NAXA/apps/android/campus237/src/main/res/font/campus_manrope.ttf": [
    "8553ba691c158d925e752f40b01b34dffdc0920a",
    -1
  ],
  "integration/FAMILLE-NAXA/apps/android/campus237/src/main/res/values-fr/duo_validation_strings.xml": [
    "8553ba691c158d925e752f40b01b34dffdc0920a",
    -1
  ],
  "integration/FAMILLE-NAXA/apps/android/campus237/src/main/res/values/duo_validation_strings.xml": [
    "8553ba691c158d925e752f40b01b34dffdc0920a",
    -1
  ],
  "integration/FAMILLE-NAXA/packages/duo-android/src/androidTest/java/cm/naxa/duo/offline/NativeWorkspaceNavigationStateInstrumentedTest.kt": [
    "a65b6d7012a0221542bc0206c779efed9d44d130",
    5
  ],
  "integration/FAMILLE-NAXA/apps/android/naxa-security/build.gradle.kts": [
    "15a3254c0d337da80ffff5e4d7fb7b279aa679dc",
    -1
  ],
  "integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/AndroidManifest.xml": [
    "15a3254c0d337da80ffff5e4d7fb7b279aa679dc",
    -1
  ],
  "integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/MainActivity.kt": [
    "15a3254c0d337da80ffff5e4d7fb7b279aa679dc",
    -1
  ],
  "integration/FAMILLE-NAXA/apps/web/naxa-security/package.json": [
    "e0379d7012c3a46faceb30aa2e3b8883a11be335",
    -1
  ],
  "integration/FAMILLE-NAXA/apps/web/naxa-security/src/main.tsx": [
    "e0379d7012c3a46faceb30aa2e3b8883a11be335",
    10
  ],
  "integration/FAMILLE-NAXA/apps/web/naxa-security/src/security-api.ts": [
    "e0379d7012c3a46faceb30aa2e3b8883a11be335",
    11
  ]
}
patches=Path(__file__).resolve().parent
def reconcile(tree,paths,name):
    if not paths or set(paths)-rules.keys():
        raise RuntimeError('Unknown conflict in '+name+' '+str(paths))
    with tempfile.TemporaryDirectory() as tmp:
        env=dict(os.environ,GIT_INDEX_FILE=tmp+'/index')
        def idx(*args):
            return check_output(['git','-c','core.sparseCheckout=false',*args],env=env,text=True).strip()
        idx('read-tree','--no-sparse-checkout',tree)
        for path in paths:
            source,num=rules[path]
            obj=git('rev-parse',source+':'+path)
            idx('update-index','--add','--cacheinfo','100644,'+obj+','+path)
            if num>=0:
                idx('apply','--cached','--whitespace=nowarn',str(patches/(str(num)+'.patch')))
            print('RESOLVED',name,path)
        return idx('write-tree')
current=base
errors=[]
observed=set()
for name,ref in {'qualification':shared,**modules}.items():
    head=git('rev-parse','origin/'+('bulk/qualification-20261225' if name=='qualification' else 'work/'+name))
    print('PIN',name,ref,'HEAD' if ref==head else 'SNAPSHOT')
    p=run(['git','merge-tree','--write-tree','--name-only','--no-messages',current,ref],text=True,capture_output=True)
    lines=p.stdout.splitlines()
    if p.returncode not in (0,1): raise RuntimeError(p.stderr[:160])
    result=reconcile(lines[0],lines[1:],name) if p.returncode else lines[0]
    current=git('commit-tree',result,'-p',current,'-p',ref,'-m','local composition '+name)
    print('COMPOSED',name,result)
    observed.add(name)
root=git('rev-parse',current+'^{tree}')
child=git('rev-parse',current+':integration')
detached=git('mktree',data='')
for name,ref in standalone.items():
    tree=git('rev-parse',ref+'^{tree}')
    git('cat-file','-e',ref+':app/src/main/AndroidManifest.xml')
    git('cat-file','-e',ref+':settings.gradle.kts')
    detached=add_dir(detached,name,tree)
    print('ISOLATED',name,ref,tree)
    observed.add(name)
child_new=add_dir(child,'autonomes',detached)
new=check_output(['git','ls-tree','-z',root]).replace((child+'\tintegration\0').encode(),(child_new+'\tintegration\0').encode())
whole=check_output(['git','mktree','--missing','-z'],input=new).decode().strip()
for name,ref in standalone.items():
    assert git('rev-parse',whole+':integration/autonomes/'+name)==git('rev-parse',ref+'^{tree}')
for name,ref in modules.items():
    if name in errors: continue
    files=git('diff','--no-renames','--name-only','--diff-filter=AM',git('merge-base',base,ref),ref,'--','integration').splitlines()
    for path in files:
        if not path.endswith(('.kt','.java','.kts','.xml','.tsx','.ts','.mjs','.py','.sql')): continue
        orig=git('rev-parse',ref+':'+path)
        dest=git('rev-parse',whole+':'+path)
        if orig!=dest: print('REVIEW',name,path)
print('TOTAL',len(observed),'OF 14','CONFLICTING_MODULES',len(errors))
if errors: raise SystemExit('Unresolved source conflicts: '+', '.join(errors))
assert len(observed)==14
print('LOCAL_TREE',whole)
# Empêcher une intégration silencieuse d’un fichier de conflit ou d’un second formulaire Visiteur.
for path in rules:
    if path.endswith('.ttf'):
        assert int(git('cat-file','-s',whole+':'+path))>10000
        continue
    body=git('show',whole+':'+path)
    assert '<<<<<<<' not in body and '>>>>>>>' not in body, path
app='integration/FAMILLE-NAXA/'
def source(path): return git('show',whole+':'+app+path)
assert source('apps/web/naxa-security/src/BusinessPanel.tsx').count('<VisitorPassWorkspace') == 1
assert '<VisitorPassWorkspace' not in source('apps/web/naxa-security/src/main.tsx')
assert 'VISIT_SCOPE_REQUIRED' in source('apps/web/naxa-security/src/security-api.ts')
assert 'book-clear-filters' in source('apps/android/campus237/src/main/java/cm/naxa/campus237/BookExchangeNativeScreen.kt')
for path in git('diff','--no-renames','--name-only',shared,whole,'--',app+'apps',app+'packages').splitlines():
    print("SOURCE",git('rev-parse',whole+':'+path),path)
Path(os.environ['RUNNER_TEMP']+'/joint-tree').write_text(whole+'\n')
