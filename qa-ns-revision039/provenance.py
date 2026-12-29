from pathlib import Path
import json,os,hashlib,re
p=Path("apps/android/naxa-services")
q=Path(os.environ['GITHUB_WORKSPACE'])/'qa-ns-ui039'
base=json.loads(Path('entrees.json').read_bytes())
delta=json.loads((q/'changes.json').read_bytes())
assert delta['ref']=='5c2d20f9aa44e5f7541dbf86138c6df619cf8e67' and len(delta['expect'])==76
update=json.loads((q.parent/'qa-ns-flow039'/'patch.json').read_bytes())
assert update['source']=='7377e4609b9e7e75efa60d32a085845715db8f68' and update['base']==delta['ref']
delta['ref']=update['source']
for d in update['files']: delta['expect'][d['path']]=d['hash']
assert len(delta['expect'])==77 and len(base['manifest'])==176
fix=json.loads((q.parent/'qa-ns-states039'/'delta.json').read_bytes())
assert fix['base']==delta['ref'] and fix['ref']=='ad12dfe11354eb8e9ad416d4ba63f1b2cbe8e0bc'
assert len(fix['expect'])==3 and fix['expect'].keys() <= delta['expect'].keys()
delta['ref']=fix['ref']
delta['expect'].update(fix['expect'])
delta['ref']='ebc956e909f7f9594f55cab98c9df0ed8f4bcfa9'
delta['expect']['apps/android/naxa-services/src/main/java/cm/naxa/naxaservices/MainActivity.kt']='7d389a98268f729625e551a6360a06195561c2c8'
record={}
for root in [p,Path("packages/core-android"),Path("assets/naxa-services"),Path('qa/naxa-services'),Path('scripts/naxa-services')]:
 for f in sorted(root.rglob('*')):
  if not f.is_file() or set(f.parts)&{'build','.gradle','.git'}: continue
  assert not f.is_symlink()
  b=f.read_bytes()
  record[str(f)]={'bytes':len(b),'git':hashlib.sha1(b'blob %d\0'%len(b)+b).hexdigest(),'sha256':hashlib.sha256(b).hexdigest()}
  if '/src/main/' in str(f) or '/src/navigation3/' in str(f):
   if f.suffix in ['.kt','.java','.xml']:
    assert not re.search(rb'http://(?:localhost|127\.0\.0\.1|10\.0\.2\.2)|https?://[^/"]*\.invalid[/:"]|src/nativeProbe/',b),str(f)
for path,h in delta['expect'].items():
 assert record[path]['git']==h,path
assert not (p/'src/nativeProbe').exists()
out={'source':delta['ref'],'runner':os.environ['GITHUB_SHA'],'run':os.environ['GITHUB_RUN_ID'],'product':'cm.naxa.naxaservices','version':'0.3.9','code':14,'minSdk':26,'targetSdk':35,'variant':'release-unsigned-offline','base':base['ref'],'files':record,'applied':delta['expect'],'protectedInputsAbsent':['NS_SUPABASE_ANON_KEY','NS_FIREBASE_API_KEY'],'predecessor':{'code':13,'apkSha256':'b2587de51e3cd94f3c40cb0d0678ec6f302cd46be0d07c1cca3b4892ef039545','expectedSignerSha256':'AD8CDF74F2ADB15C0EB6D9384247A8B02F867CCA3FDA4627AFE5B73A2EF4E16D'}}
print('input files',len(record))
Path(os.environ['RUNNER_TEMP'],'source.json').write_text(json.dumps(out,sort_keys=True))
