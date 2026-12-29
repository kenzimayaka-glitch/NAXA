from pathlib import Path
import json,hashlib
def patch(data,delta):
 for entry in delta['changes']:
  p=entry['p']
  assert p in delta['expect']
  t=data[p].decode()
  i=t.index('fun '+entry['point']+'(')
  j=t.find('\n@Composable',i)
  if j<0:j=len(t)
  before=section=t[i:j]
  assert t.count(before)==1
  for x,y in entry['edits']:
   assert section.count(x)==1
   section=section.replace(x,y)
  data[p]=(t[:i]+section+t[j:]).encode()
  yield [p,before,section,False]
 for p,h in delta['expect'].items():
  b=data[p]
  assert hashlib.sha1(b'blob %d\0'%len(b)+b).hexdigest()==h
if __name__=='__main__':
 d=json.loads(Path(__file__).with_name('delta.json').read_text())
 assert d['base']=='7377e4609b9e7e75efa60d32a085845715db8f68' and d['ref']=='ad12dfe11354eb8e9ad416d4ba63f1b2cbe8e0bc'
 roots={Path('apps/android/naxa-services/src/main/java/cm/naxa/naxaservices')/p for p in ['ErpModules.kt','ManagementModules.kt','MainActivity.kt']}
 assert set(d['expect'])==set(map(str,roots))
 data={str(p):p.read_bytes() for p in roots}
 list(patch(data,d))
 for p,b in data.items():
  Path(p).write_bytes(b)
  print('PROOF',p,len(b),hashlib.sha256(b).hexdigest())
 print('SERVICES FINAL',d['ref'])
