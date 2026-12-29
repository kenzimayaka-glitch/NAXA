import hashlib,json,pathlib
root=pathlib.Path(__file__).parent
base=json.loads((root.parent/'qa-ns-ui039'/'changes.json').read_text())
delta=json.loads((root/'patch.json').read_text())
assert base['ref']==delta['base']
for d in delta['files']:
 p=pathlib.Path(d['path'])
 assert p.parent.as_posix()=='apps/android/naxa-services/src/main/java/cm/naxa/naxaservices' and not p.is_symlink()
 if 'added' in d:
  assert not p.exists()
  p.write_text(d['added'])
 else:
  s=p.read_text()
  i=s.index(d['before'])
  j=s.index('\n@Composable',i)
  section=s[i:j]
  for x,y in d['edits']:
   assert section.count(x)==1
   section=section.replace(x,y)
  p.write_text(s[:i]+section+s[j:])
 base['expect'][str(p)]=d['hash']
for path,h in base['expect'].items():
 b=pathlib.Path(path).read_bytes()
 assert hashlib.sha1(b"blob %d\0"%len(b)+b).hexdigest()==h,path
assert len(base['expect'])==77
print("SERVICES SOURCE",delta['source'],len(base['expect']))
