from pathlib import Path
import json,zlib,hashlib,os,sys,base64
sys.path.insert(0,'qa-ns-freeze039')
from assemble import prepare,verify,encode,sha,blob,snapshot,edit
old=prepare()
verify(old)
assert sha(zlib.decompress(old))=='dca10fafc65005a3ba3a46c5cf43dc35ef1eb0c70a08ecd8bdfacbde9320f507'
pkg=json.loads(zlib.decompress(old))
pkg.update(ref='8721b84715acaff46222aca1e91872d2b1f247b5',note='NAXA Services 0.3.10 code 15 / 8721b847 / Android')
def rebuild(pkg):
 entries=snapshot(pkg['manifest'])
 for item in pkg['edits']:edit(entries,*item)
 for p,t in pkg['added'].items():entries[p]=t.encode()
 for p,t in pkg['binary'].items():entries[p]=base64.b64decode(t,validate=True)
 assert len(entries)==214 and len(pkg['expect'])==77 and len(pkg['binary'])==11 and not pkg['files']
 for p,h in pkg['expect'].items(): assert blob(entries[p])==h
 return entries
before=rebuild(pkg)
delta=json.loads(Path('qa-ns-stages15/edits.json').read_bytes())
assert len(delta)==4
for p,x in delta.items():
 assert p in pkg['expect'] and (p in pkg['manifest'] or p in pkg['added'])
 lines=before[p].decode().split('\n')
 for a,b,part in reversed(x['ed']):
  # Preserve context around replacements so each guarded edit matches only once.
  start=max(0,a-2); end=min(len(lines),b+2)
  while '\n'.join(lines).count('\n'.join(lines[start:end]))!=1:
   assert start or end<len(lines)
   start=max(0,start-2);end=min(len(lines),end+2)
  oldblock='\n'.join(lines[start:end])
  newblock='\n'.join(lines[start:a]+part+lines[b:end])
  if p not in pkg['added']:pkg['edits'].append([p,oldblock,newblock,False])
  lines[a:b]=part
 if p in pkg['added']:pkg['added'][p]='\n'.join(lines)
 pkg['expect'][p]=x['sha']
raw=encode(pkg)
payload=zlib.compress(raw,9)
after=rebuild(json.loads(zlib.decompress(payload)))
assert sha(encode({p:sha(v) for p,v in after.items()}))=='79d519cf1f6c3a72decc52cb3d9cf634e097e83b05322fda29995c4b83ac7e9b'
assert sorted(p for p in before if before[p]!=after[p])==sorted(delta)
print("PASS FORMAT 15",len(payload),sha(payload),sha(raw),zlib.ZLIB_RUNTIME_VERSION)
