"""Local preparation only. No network, repository writes, signing or publication."""
import base64, hashlib, io, json, os, pathlib, subprocess, sys, zipfile, zlib
from cryptography.hazmat.primitives.asymmetric.x25519 import X25519PrivateKey, X25519PublicKey
from cryptography.hazmat.primitives.kdf.hkdf import HKDF
from cryptography.hazmat.primitives.hashes import SHA256
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.hazmat.primitives.serialization import Encoding, PublicFormat, PrivateFormat, NoEncryption

candidate="fc5076114964f7dd6cb75ad816ec12598f4218b5"
base="apps/android/naxa-btp/"
root=pathlib.Path(__file__).parent
inputs=json.loads((root/"release-files.json").read_text())
def check(ok):
    if not ok: raise ValueError("BTP release precondition failed")
def write(name,data):
    with open(name,'xb') as f: f.write(data)
def read(name):
    return pathlib.Path(name).read_bytes()
def derive(private,public,aad,label):
    shared=private.exchange(X25519PublicKey.from_public_bytes(public))
    return HKDF(algorithm=SHA256(),length=32,salt=hashlib.sha256(aad).digest(),info=label).derive(shared)
def pub(key):
    return key.public_key().public_bytes(Encoding.Raw,PublicFormat.Raw)
def stage():
    import re
    parts={}
    for name,expected in inputs.items():
        raw=subprocess.run(['git','-C',sys.argv[2],'show',candidate+':'+base+name],check=True,capture_output=True).stdout
        check(hashlib.sha1(b'blob %d\0'%len(raw)+raw).hexdigest()==expected)
        parts[name]=[expected,base64.b64encode(raw).decode() if name.endswith(('.webp','.png','.ttf')) else raw.decode()]
    ref=os.environ['NAXA_BTP_ORG_PROJECT']
    publishable=os.environ['NAXA_BTP_ORG_PUBLISHABLE_KEY']
    check(re.fullmatch('[a-z0-9]{20}',ref) and hashlib.sha256(ref.encode()).hexdigest()=='4efc9e7fe6fbf425932756337a4b98f589e435b5f83938122885541f5682d118')
    check(re.fullmatch('sb_publishable_[A-Za-z0-9_-]{16,160}',publishable))
    profile='NAXA_BTP_ORG_PROJECT='+ref+'\nNAXA_BTP_ORG_PUBLISHABLE_KEY='+publishable+'\nNAXA_BTP_ORG_SITE=account\n'
    parts['qualification/server/mobile-profile']=['profile',profile]
    check(len(inputs)==106 and len(parts)==107)
    packed=zlib.compress(json.dumps(parts,separators=(',',':'),sort_keys=True,ensure_ascii=False).encode(),9)
    recipient=X25519PrivateKey.generate()
    template=(root/'distribution-029.yml.in').read_text()
    workflow=template.replace('@CAPSULE_SHA256@',hashlib.sha256(packed).hexdigest()).replace('@RECIPIENT_X25519@',pub(recipient).hex())
    check(workflow!=template and pub(recipient).hex() in workflow and hashlib.sha256(packed).hexdigest() in workflow)
    write('recipient.key',recipient.private_bytes(Encoding.Raw,PrivateFormat.Raw,NoEncryption()))
    write('source.pack',packed)
    write('naxa-btp-distribution-029.yml',workflow.encode())
def transfer(aad):
    packed=read('source.pack')
    remote=bytes.fromhex(sys.argv[3])
    check(hashlib.sha256(packed).hexdigest() in read('naxa-btp-distribution-029.yml').decode())
    key=X25519PrivateKey.generate()
    nonce=os.urandom(12)
    encrypted=AESGCM(derive(key,remote,aad,b'BTP/v1')).encrypt(nonce,packed,aad)
    body=base64.b64encode(pub(key)+nonce+encrypted)
    check(820000<len(body)<=1640000)
    write('envelope.b64',body[:820000])
    write('envelope-2.b64',body[820000:])
def prior(aad):
    remote=bytes.fromhex(sys.argv[3])
    apk=read('NAXA-BTP-0.28.apk')
    check(len(apk)==10874680 and hashlib.sha256(apk).hexdigest()=='9a847812d87b486ae8ffb1e478b633a65a4f4872adb844b6dd8381f93d20eac9')
    seal_prior(apk,aad,remote)

def seal_prior(apk,aad,remote):
    key=X25519PrivateKey.generate()
    nonce=os.urandom(12)
    encrypted=AESGCM(derive(key,remote,aad,b'BTP/prior/028')).encrypt(nonce,apk,aad)
    packet=pub(key)+nonce+encrypted
    blocks=[packet[i:i+700000] for i in range(0,len(packet),700000)]
    check(len(blocks)==16)
    for i,b in enumerate(blocks):write(str(i).zfill(2)+'.b64',base64.b64encode(b))

def receive(aad):
    import re
    sealed=read('NAXA-BTP-0.29.sealed')
    receiver=X25519PrivateKey.from_private_bytes(read('recipient.key'))
    secret=derive(receiver,sealed[:32],aad,b'BTP/private/v1')
    plain=AESGCM(secret).decrypt(sealed[32:44],sealed[44:],aad)
    with zipfile.ZipFile(io.BytesIO(plain)) as z:
        check(z.namelist()==['NAXA-BTP-0.29.apk','NAXA-BTP-0.29.offer.txt'])
        apk,offer=map(z.read,z.namelist())
    check(hashlib.sha256(apk).hexdigest()==sys.argv[3])
    check(offer.split(b'|')[:5]==[b'NAXA-BTP-UPDATE-1',b'cm.naxa.btp',b'29',b'0.29',sys.argv[3].encode()])
    write("NAXA-BTP-0.29.apk",apk)
    write("NAXA-BTP-0.29.offer.txt",offer)
if __name__=='__main__':
    os.umask(0o077)
    check(not pathlib.Path(".git").exists())
    if sys.argv[1]=='stage': stage()
    else:
        check(sys.argv[2].isdecimal())
        aad=(sys.argv[2]+'-'+candidate).encode()
        {'prior':prior,'transfer':transfer,'receive':receive}[sys.argv[1]](aad)
