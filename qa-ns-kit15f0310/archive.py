from pathlib import Path
import io,os,json,zipfile,hashlib,zlib
from cryptography.hazmat.primitives.asymmetric.x25519 import X25519PrivateKey,X25519PublicKey
from cryptography.hazmat.primitives import hashes,serialization as s
from cryptography.hazmat.primitives.kdf.hkdf import HKDF
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
def sha(x):return hashlib.sha256(x).hexdigest()
def git(x):return hashlib.sha1(b"blob %d\0"%len(x)+x).hexdigest()
def derive(k,pub,context):
 return HKDF(algorithm=hashes.SHA256(),length=32,salt=None,info=context).derive(k.exchange(X25519PublicKey.from_public_bytes(pub)))
def unpack(blob,context):
 k=X25519PrivateKey.from_private_bytes(Path('receive.local').read_bytes())
 key=derive(k,blob[:32],context)
 return AESGCM(key).decrypt(blob[32:44],blob[44:],None)

root=Path(os.environ["GITHUB_WORKSPACE"])/"qa-ns-kit15f0310"
changed=json.loads((root/'edits.json').read_text())
initial=json.loads(Path('entrees.json').read_text())['manifest']
delta=json.loads((root.parent/'qa-ns-freeze039/deltas.json').read_text())
paths=sorted(set(initial)|set(delta)|set(changed))
assert len(paths)==214
content={}
for name in paths:
 f=Path(name)
 assert f.is_file() and not f.is_symlink() and not f.is_absolute() and '..' not in f.parts
 v=f.read_bytes()
 assert git(v)==(changed[name]['sha'] if name in changed else delta[name]['git'] if name in delta else initial[name][1]),name
 assert f.suffix not in ('.apk','.jks','.p12','.keystore','.key','.env')
 content[name]=v
manifest=''.join(sha(v)+'  '+n+'\n' for n,v in content.items()).encode()
print('INPUTS',len(content),sha(manifest))
content['INPUTS.sha256']=manifest
content['BUILD-UNSIGNED.sh']=(root/'build.sh').read_bytes()
content['SOURCE.txt']=b'2e1a8d15fbc47ff3f592521e669c2b1f0bee9cd9\nNAXA Services 0.3.10 / 15 Services candidate. Unsigned lab only. JDK17 Gradle 8.13 Android SDK 36. No APK, credentials or active target.\n'
z=io.BytesIO()
with zipfile.ZipFile(z,'w') as out:
 for n,v in content.items():
  info=zipfile.ZipInfo(n)
  info.external_attr=(0o100755 if n.endswith('.sh') else 0o100644)<<16
  out.writestr(info,v,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
data=z.getvalue()
print('KIT_SOURCE',len(data),sha(data))
k=X25519PrivateKey.generate()
nonce=os.urandom(12)
key=derive(k,bytes.fromhex('356e59ce1553214ae6c16448dfce5e112083f9627ca8c84cb88d01bb887f9709'),b'services-candidate-2e1a8d15')
sealed=k.public_key().public_bytes(s.Encoding.Raw,s.PublicFormat.Raw)+nonce+AESGCM(key).encrypt(nonce,data,None)
print('SEALED',len(sealed),sha(sealed))
out=Path(os.environ["RUNNER_TEMP"])
(out/"NSKIT.bin").write_bytes(sealed)
with zipfile.ZipFile(io.BytesIO(data)) as src:src.extractall(out/'pristine')
