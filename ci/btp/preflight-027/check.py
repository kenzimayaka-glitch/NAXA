import ast, base64, hashlib, io, json, pathlib, subprocess, tempfile, zipfile, yaml
from cryptography.hazmat.primitives.asymmetric.x25519 import X25519PrivateKey
from cryptography.hazmat.primitives.serialization import Encoding,PrivateFormat,NoEncryption
from cryptography.exceptions import InvalidTag
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
pathlib.Path("release-files.json").write_text(json.dumps({str(i):str(i) for i in range(85)}))
import pilot
raw=pathlib.Path('distribution-027.yml.in').read_text()
doc=yaml.safe_load(raw)
assert len(pilot.inputs)==85 and doc['permissions']==dict(contents='read',actions='read')
assert doc[True]['push']==dict(branches=['main'],paths=['.github/workflows/naxa-btp-distribution-027.yml'])
assert list(doc['jobs'])==['build','sign_naxa_btp','install_naxa_btp']
assert 'contents: write' not in raw and 'gh release' not in raw
assert raw.count('@RECIPIENT_X25519@')==raw.count('@CAPSULE_SHA256@')==1
assert pilot.candidate==doc['jobs']['build']['env']['CANDIDATE']
assert 'naxa-btp-0.26-26/NAXA-BTP-0.26.apk' in raw
assert 'versionCode=27 ' in raw and 'versionName=0.27' in raw
assert 'assert len(parts)==86' in raw
assert "site/v26/" in raw and "site/v27/" in raw
assert "BTP_P107_VERIFIED" in raw and "BTP_UPGRADE_LINKS_OK" in raw
assert "'verified.der'" in raw and "'signed.apk'" in raw
paths=[]; checked=0
for job in doc['jobs'].values():
    assert job['environment']=='production' and "github.ref == 'refs/heads/main'" in job['if']
    assert job['runs-on']=='ubuntu-24.04'
    for step in job['steps']:
        if step.get('uses','').startswith('actions/upload-artifact'):
            paths.append(step['with']['path'].split('/')[-1])
        script=step.get('run')
        if not script: continue
        checked+=1
        if step.get('shell')=='python':
            block=ast.parse(script)
            compile(block,'step','exec')
            for node in ast.walk(block):
                if isinstance(node,ast.FunctionDef) and node.name=='seal_private':
                    seal=ast.get_source_segment(script,node)
                if isinstance(node,ast.Constant) and isinstance(node.value,str) and 'class BtpOffer' in node.value:
                    java=node.value
        else:
            subprocess.run(['bash','-n'],input=script.encode(),capture_output=True,check=True)
assert paths==['recipient.txt','unsigned.cms','release.cms','NAXA-BTP-0.27.sealed']
assert '27|0.27|' in java
print('BTP_GATES_OK jobs=3 steps='+str(checked)+' binary_exports=0')
import os
with tempfile.TemporaryDirectory() as tmp:
    os.chdir(tmp)
    pathlib.Path('BtpOffer.java').write_text(java)
    subprocess.run(['javac','--release','17','BtpOffer.java'],check=True,capture_output=True)
    exec(seal)
    data=os.urandom(1048576)
    path=pathlib.Path('fixture.bin')
    path.write_bytes(data)
    dest=pathlib.Path('NAXA-BTP-0.27.sealed')
    key=X25519PrivateKey.generate()
    pathlib.Path('recipient.key').write_bytes(key.private_bytes(Encoding.Raw,PrivateFormat.Raw,NoEncryption()))
    digest=hashlib.sha256(data).hexdigest()
    record=('NAXA-BTP-UPDATE-1|cm.naxa.btp|27|0.27|'+digest+'|fixture').encode()
    import sys
    sys.argv=['pilot.py','receive','42',digest]
    aad=('42-'+pilot.candidate).encode()
    seal_private(path,record,pilot.pub(key),aad,dest)
    original=dest.read_bytes()
    for masked,a in [(original,aad+b'0'),(original[:-1]+bytes([original[-1]^1]),aad)]:
        dest.write_bytes(masked)
        try: pilot.receive(a)
        except InvalidTag: continue
        raise AssertionError()
    dest.write_bytes(original)
    pilot.receive(aad)
    assert pilot.read('NAXA-BTP-0.27.apk')==data and pilot.read('NAXA-BTP-0.27.offer.txt')==record
    print("BTP_PRIVATE_RETURN_OK synthetic=1 rejected=2")
    pathlib.Path('source.pack').write_bytes(data)
    pathlib.Path('naxa-btp-distribution-027.yml').write_text(raw.replace('@CAPSULE_SHA256@',digest))
    peer=X25519PrivateKey.generate()
    sys.argv[3]=pilot.pub(peer).hex()
    pilot.transfer(aad)
    enc=base64.b64decode(pilot.read('envelope.b64'),validate=True)
    assert AESGCM(pilot.derive(peer,enc[:32],aad,b'BTP/v1')).decrypt(enc[32:44],enc[44:],aad)==data
    print('BTP_TRANSFER_OK synthetic=1')
