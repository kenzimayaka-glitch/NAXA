"""Inert recipe, no credentials, no binary distribution. Sorted JSON and zlib level 9."""
from pathlib import Path
import json,base64,hashlib,zlib
def encode(x):
 return json.dumps(x,ensure_ascii=False,sort_keys=True,separators=(',',':')).encode()
def blob(x):
 return hashlib.sha1(b'blob %d\0'%len(x)+x).hexdigest()
def sha(x):
 return hashlib.sha256(x).hexdigest()
def read(path):
 return json.loads(Path(path).read_bytes())
def safe(p):
 assert '..' not in Path(p).parts and not Path(p).is_absolute()
def snapshot(index):
 assert len(index)==176
 files={}
 for p,(mode,h,n) in index.items():
  safe(p)
  f=next(f for sub in ('qa-phase/coherent/snapshot','qa-races','integration/FAMILLE-NAXA') if (f:=Path('inventory')/sub/p).is_file())
  assert not f.is_symlink() and mode in ('100644','100755') and str(oct(f.stat().st_mode))[2:]==mode
  b=f.read_bytes()
  assert len(b)==n and blob(b)==h,p
  files[p]=b
 return files
def edit(data,p,old,new,many):
 text=data[p].decode()
 assert old in text and (many or text.count(old)==1),p
 data[p]=text.replace(old,new).encode()
def prepare():
 index=read('inventory/qa-phase/coherent/manifests/qa-races.json')
 assert index['ref']=='f2c9c097180904ccd0f15b4187015f3f298fabc4'
 pkg=read('qa-ns-ui039/changes.json')
 delta=read('qa-ns-flow039/patch.json')
 assert pkg['ref']==delta['base']=='5c2d20f9aa44e5f7541dbf86138c6df619cf8e67' and delta['source']=='7377e4609b9e7e75efa60d32a085845715db8f68'
 pkg.update(manifest=index['manifest'],files={},ref=delta['source'],note='NAXA Services 0.3.9 code 14 / 7377e460 / Android')
 pkg['binary'].update(read('qa-ns-ui039/atlas.json'))
 first=snapshot(pkg['manifest'])
 for item in pkg['edits']:edit(first,*item)
 for d in delta['files']:
  p=d['path']
  if 'added' in d:
   assert p not in pkg['added']
   pkg['added'][p]=d['added']
  else:
   t=first[p].decode()
   i=t.index(d['before'])
   j=t.index('\n@Composable',i)
   old=new=t[i:j]
   for x,y in d['edits']:
    assert new.count(x)==1
    new=new.replace(x,y)
   pkg['edits'].append([p,old,new,False])
  pkg['expect'][p]=d['hash']
 import runpy
 for item in pkg['edits'][len(read('qa-ns-ui039/changes.json')['edits']):]:edit(first,*item)
 fix=read('qa-ns-states039/delta.json')
 assert fix['base']==pkg['ref'] and fix['ref']=='ad12dfe11354eb8e9ad416d4ba63f1b2cbe8e0bc'
 pkg['edits'].extend(runpy.run_path('qa-ns-states039/apply.py')['patch'](first,fix))
 pkg['ref']=fix['ref']
 pkg['note']='NAXA Services 0.3.9 code 14 / ad12dfe1 / Android'
 pkg['expect'].update(fix['expect'])
 pkg['edits'].append(["apps/android/naxa-services/src/main/java/cm/naxa/naxaservices/MainActivity.kt","matchesModule(query, context.getString(spec.title), context.getString(spec.description))","// Search only permitted modules, including the destination's own title.\n        val description = context.getString(spec.description)\n        val index = if (spec.route == AppRoute.STOCK) {\n            when (context.resources.configuration.locales[0].language) {\n                \"ar\" -> \"$description المخزون\"\n                \"en\" -> \"$description Inventory stock\"\n                else -> \"$description Stocks et consommables\"\n            }\n        } else description\n        matchesModule(query, context.getString(spec.title), index)",False])
 pkg['expect']['apps/android/naxa-services/src/main/java/cm/naxa/naxaservices/MainActivity.kt']='7d389a98268f729625e551a6360a06195561c2c8'
 pkg['note']='NAXA Services 0.3.9 code 14 / ebc956e9 / Android'
 pkg['ref']='ebc956e909f7f9594f55cab98c9df0ed8f4bcfa9'
 return zlib.compress(encode(pkg),9)
def verify(data):
 pkg=json.loads(zlib.decompress(data))
 assert pkg['ref']=='ebc956e909f7f9594f55cab98c9df0ed8f4bcfa9' and not pkg['files']
 reference=read('qa-ns-freeze039/deltas.json')
 assert len(reference)==len(pkg['expect'])==77
 assert set(pkg['binary'])==set(["apps/android/naxa-services/src/main/res/drawable/services_brand.png","apps/android/naxa-services/src/main/res/drawable/services_launcher.png","apps/android/naxa-services/src/main/res/mipmap-mdpi/ic_services.png","apps/android/naxa-services/src/main/res/mipmap-hdpi/ic_services.png","apps/android/naxa-services/src/main/res/mipmap-xhdpi/ic_services.png","apps/android/naxa-services/src/main/res/mipmap-xxhdpi/ic_services.png","apps/android/naxa-services/src/main/res/mipmap-xxxhdpi/ic_services.png","apps/android/naxa-services/src/main/res/drawable/naxa_master.png","apps/android/naxa-services/src/main/res/drawable-nodpi/services_start_family.webp","apps/android/naxa-services/src/main/res/drawable-nodpi/services_start_jour.webp","apps/android/naxa-services/src/main/res/drawable-nodpi/services_start_nuit.webp"])
 out=snapshot(pkg['manifest'])
 for p,old,new,many in pkg['edits']:
  assert p in pkg['expect']
  edit(out,p,old,new,many)
 for group in ('added','binary'):
  for p,v in pkg[group].items():
   safe(p)
   assert p not in out and p in pkg['expect']
   out[p]=v.encode() if group=='added' else base64.b64decode(v,validate=True)
 for p,h in pkg['expect'].items():
  b=out[p]
  assert blob(b)==h and reference[p]==dict(bytes=len(b),git=h,sha256=sha(b)),p
 print('PASS source',pkg['ref'],'manifest',len(pkg['manifest']),'deltas',len(reference),'binary',len(pkg['binary']),'total',len(out))
 print('KIT',len(data),sha(data),'json',sha(zlib.decompress(data)), 'zlib',zlib.ZLIB_RUNTIME_VERSION)
 print('MAP',sha(encode({p:sha(b) for p,b in out.items()})))
if __name__=='__main__':
 verify(prepare())
