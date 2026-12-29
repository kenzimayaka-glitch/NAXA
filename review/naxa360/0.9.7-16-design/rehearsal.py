"""Jobly-only transport rehearsal. No application, certificate store or external endpoint."""
from prepare import render
from pathlib import Path
import os, re, ssl, subprocess as sp, tempfile, hashlib, time
from cryptography.hazmat.primitives.asymmetric.x25519 import X25519PrivateKey
from cryptography.hazmat.primitives import serialization as enc, hashes
from cryptography.hazmat.primitives.kdf.hkdf import HKDF
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.exceptions import InvalidTag

def run(*cmd,data=None):
    return sp.run(cmd,input=data,capture_output=True,check=True,timeout=30).stdout

assert os.environ.get('GITHUB_REPOSITORY')=='kenzimayaka-glitch/NAXA'
assert os.environ.get('GITHUB_REF')=='refs/heads/ci/naxa360-field-094'
assert os.environ.get('GITHUB_RUN_ATTEMPT')=='1'
os.umask(0o077)
template=Path("sign-097.yml.in").read_bytes()
with tempfile.TemporaryDirectory(dir=os.environ["RUNNER_TEMP"]) as work:
    root=Path(work)
    def issue(days):
        run('openssl','req','-new','-newkey','rsa:3072','-x509','-nodes','-days',str(days),
            '-subj','/CN=NAXA 360 ephemeral test transport','-keyout',root/'tmp.key','-out',root/'tmp.pem')
        return (root/'tmp.pem').read_bytes()
    receiver=X25519PrivateKey.generate()
    pub=receiver.public_key().public_bytes(enc.Encoding.Raw,enc.PublicFormat.Raw).hex()
    cert=issue(1)
    package=render(template,cert,pub)
    assert b'1798477074' not in package and not re.search(rb'@[A-Z_0-9]+@',package)
    deadline=ssl.cert_time_to_seconds(run('openssl','x509','-enddate','-noout',data=cert).decode().strip().split('=',1)[1])
    assert ('if clock.time() >= '+str(deadline)+':').encode() in package
    assert package.count(b'a7a92a2de57224c395b611e82b073d040cec58d9ff96747e576935ac9697601e')==3
    assert package.count(b'environment: production')==3
    assert b'PRIVATE KEY' not in package
    print("RECIPIENT_OK expires="+str(deadline)+" sha256_pem="+hashlib.sha256(cert).hexdigest())
    test=os.urandom(8192)
    envelope=run('openssl','cms','-encrypt','-binary','-aes-256-gcm','-outform','DER',root/'tmp.pem',data=test)
    plain=run('openssl','cms','-decrypt','-binary','-inform','DER','-inkey',root/'tmp.key','-recip',root/'tmp.pem',data=envelope)
    assert plain==test
    sender=X25519PrivateKey.generate()
    def key(peer,other,aad):
        return HKDF(algorithm=hashes.SHA256(),length=32,salt=None,info=aad).derive(peer.exchange(other.public_key()))
    aad=('naxa360-16/'+os.environ['GITHUB_RUN_ID']+'/79e2f882885eca569da6561eb90368e27f089d96/'+hashlib.sha256(test).hexdigest()).encode()
    nonce=os.urandom(12)
    encrypted=AESGCM(key(sender,receiver,aad)).encrypt(nonce,test,aad)
    decrypt=AESGCM(key(receiver,sender,aad)).decrypt
    assert decrypt(nonce,encrypted,aad)==test
    try:decrypt(nonce,encrypted,aad+b"!")
    except InvalidTag:pass
    else:raise AssertionError()
    for body,leaf,target in [(template,cert,'00'*32),(template,cert,'01'+'00'*31),
                            (template+b' ',cert,pub),(template,issue(5),pub)]:
        try:render(body,leaf,target)
        except ValueError:pass
        else:raise AssertionError()
    print("TRANSPORT_OK cms_gcm=1 x25519_gcm=1 rejected=5")
assert not root.exists()
print("CLEANUP_OK")
