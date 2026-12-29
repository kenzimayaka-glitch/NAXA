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
    assert not p.exists() and path in delta['expect'] and not p.is_absolute() and '..' not in p.parts
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_text(content)
import base64
for path,data in delta['binary'].items():
    p=pathlib.Path(path)
    assert not p.exists() and path in delta['expect'] and path in ["apps/android/naxa-services/src/main/res/drawable/naxa_master.png","apps/android/naxa-services/src/main/res/drawable/services_brand.png","apps/android/naxa-services/src/main/res/drawable/services_launcher.png","apps/android/naxa-services/src/main/res/mipmap-mdpi/ic_services.png","apps/android/naxa-services/src/main/res/mipmap-hdpi/ic_services.png","apps/android/naxa-services/src/main/res/mipmap-xhdpi/ic_services.png","apps/android/naxa-services/src/main/res/mipmap-xxhdpi/ic_services.png","apps/android/naxa-services/src/main/res/mipmap-xxxhdpi/ic_services.png"]
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_bytes(base64.b64decode(data,validate=True))
atlas=json.loads((root/'atlas.json').read_text())
assert set(atlas)==set(["apps/android/naxa-services/src/main/res/drawable-nodpi/services_start_family.webp","apps/android/naxa-services/src/main/res/drawable-nodpi/services_start_jour.webp","apps/android/naxa-services/src/main/res/drawable-nodpi/services_start_nuit.webp"])
for path,data in atlas.items():
    p=pathlib.Path(path)
    assert not p.exists() and path in delta['expect']
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_bytes(base64.b64decode(data,validate=True))
for path,h in delta['expect'].items():
    b=pathlib.Path(path).read_bytes()
    assert hashlib.sha1(b"blob %d\0"%len(b)+b).hexdigest()==h,path
print('PASS consent source',delta['ref'],len(delta['expect']))
