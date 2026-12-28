import hashlib,json,pathlib
root=pathlib.Path(__file__).parent
delta=json.loads((root/'changes.json').read_text())
for path,old,new,many in delta['edits']:
    p=pathlib.Path(path)
    assert path in delta['expect'] and not p.is_symlink()
    s=p.read_text()
    assert old in s and (many or s.count(old)==1),path
    p.write_text(s.replace(old,new))
for path,content in delta['added'].items():
    p=pathlib.Path(path)
    assert not p.exists()
    p.write_text(content)
import base64
for path,data in delta['binary'].items():
    p=pathlib.Path(path)
    assert not p.exists() and path in delta['expect'] and p.parent==pathlib.Path("apps/android/naxa-services/src/main/res/drawable")
    p.write_bytes(base64.b64decode(data,validate=True))
for path,h in delta['expect'].items():
    b=pathlib.Path(path).read_bytes()
    assert hashlib.sha1(b"blob %d\0"%len(b)+b).hexdigest()==h,path
print('PASS consent source',delta['ref'],len(delta['expect']))
