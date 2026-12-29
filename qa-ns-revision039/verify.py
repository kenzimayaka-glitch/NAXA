import os,sys,re,hashlib,json,zipfile,io
from pathlib import Path
from cryptography.hazmat.primitives.asymmetric.x25519 import X25519PrivateKey,X25519PublicKey
from cryptography.hazmat.primitives import hashes,serialization
from cryptography.hazmat.primitives.kdf.hkdf import HKDF
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
tmp=Path(os.environ['RUNNER_TEMP'])
a=Path(sys.argv[1]);meta=json.loads((tmp/'source.json').read_bytes())
root=Path("apps/android/naxa-services")
text=(tmp/'badging').read_text()
assert "package: name='cm.naxa.naxaservices' versionCode='14' versionName='0.3.9'" in text
assert "sdkVersion:'26'" in text and "targetSdkVersion:'35'" in text
assert "launchable-activity: name='cm.naxa.naxaservices.MainActivity'" in text and "application-debuggable" not in text
bc=list((root/'build/generated/source/buildConfig/release').rglob("BuildConfig.java"))
assert len(bc)==1
b=bc[0].read_text()
for k in ["SUPPLIER_SYNC","ROSTER","COMMISSION_RECONCILIATION","BRIEFING","ATTENDANCE"]:
 assert k+"_ENABLED = true;" in b,k
for k in ["MEETINGS","BILLING_SETTLEMENT","CENTRAL_BRIDGE"]:
 assert k+"_ENABLED = false;" in b,k
for k in ["SUPABASE_ANON_KEY","FIREBASE_API_KEY"]:
 assert k+' = "";' in b
for k in ["auth","accounting","referrals"]:
 assert 'https://idupfjbkwjcavyisxteo.supabase.co/functions/v1/naxa-services-'+k+'";' in b
with zipfile.ZipFile(a) as z:
 assert z.testzip() is None
 assert not any(re.match(r'META-INF/.*\.(RSA|DSA|EC|SF)$',p,re.I) for p in z.namelist())
 assert b'APK Sig Block 42' not in a.read_bytes()
 m=z.read('AndroidManifest.xml')
 assert all(x.encode('utf-16le') not in m for x in ['androidx.activity.ComponentActivity','androidx.test.runner.AndroidJUnitRunner','cm.naxa.naxaservices.test.LabSpeech'])
 meta['packagedImages']={}
 for k in ['family','jour','nuit']:
  source=root/'src/main/res/drawable-nodpi'/('services_start_'+k+'.webp')
  raw=source.read_bytes()
  matches=[f.filename for f in z.infolist() if f.filename.startswith('res/') and f.file_size==len(raw) and z.read(f)==raw]
  assert len(matches)==1,(k,len(matches))
  meta['packagedImages'][str(source)]=matches[0]
  print('RESOURCE',k,matches[0],hashlib.sha256(raw).hexdigest())
 for p in z.namelist():
  if not re.fullmatch(r'classes\d*\.dex',p):continue
  dex=z.read(p)
  for i,x in enumerate([b'http://10.0.2.2',b'http://127.0.0.1',b'http://localhost',b'http://[::1]',b'https://local.invalid',b'Lnaxa/fixture/',b'/ServicesImeTest;',b'/DemoStart;',b'/ActualStart;',b'/ServicesReaderTest;',b'/LabSpeech;',b'/ServicesDepth;']):
   assert x not in dex,(i,p)
meta['apk']={'file':'Services-039-UNSIGNED-OFFLINE.apk','size':a.stat().st_size,'sha256':hashlib.sha256(a.read_bytes()).hexdigest(),'signature':False,'alignment':'-P 16 4'}
meta['toolchain']={'jdk':17,'gradle':'8.13','buildTools':'35.0.0','variant':'release','unsigned':'external init script, no signing config','sourceSets':'main, navigation3','network':'no login; no hosted tests'}
manifest=json.dumps(meta,indent=2,sort_keys=True).encode()+b'\n'
print("UNSIGNED",meta['apk']['size'],meta['apk']['sha256'])
print("MANIFEST",hashlib.sha256(manifest).hexdigest())
buf=io.BytesIO()
with zipfile.ZipFile(buf,'w',zipfile.ZIP_DEFLATED) as z:
 z.writestr('provenance.json',manifest)
 z.write(a,meta['apk']['file'])
 z.write(tmp/'badging','badging.txt')
 z.writestr('NOTE.txt','Unsigned isolated Release. No authentication keys. Do not install, publish or sign this offline check. Protected configuration requires a separate approved build.\n')
pub=X25519PublicKey.from_public_bytes(bytes.fromhex('8a2b24cbee8f722568a5946ce1dabadf8a39f1b9cb32d0723f838edc3befa869'))
ephemeral=X25519PrivateKey.generate()
key=HKDF(algorithm=hashes.SHA256(),length=32,salt=None,info=b'services039-private').derive(ephemeral.exchange(pub))
nonce=os.urandom(12)
blob=ephemeral.public_key().public_bytes(serialization.Encoding.Raw,serialization.PublicFormat.Raw)+nonce+AESGCM(key).encrypt(nonce,buf.getvalue(),None)
(tmp/'services039.bin').write_bytes(blob)
print('SEALED',hashlib.sha256(blob).hexdigest())
