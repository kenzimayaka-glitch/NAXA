"""Personalize a review copy in memory. No network, Git, dispatch or signing."""
import base64
import ssl
import time
from cryptography.hazmat.primitives.asymmetric.x25519 import X25519PrivateKey, X25519PublicKey
import hashlib
from pathlib import Path
import re
import subprocess
import sys

def render(template:bytes, delivery_cert:bytes, recipient_hex:str)->bytes:
    if hashlib.sha256(template).hexdigest() != "c8d336a4fdff107bbee251108ca00d3c2a5e5a5cfb031f92326e0ae71b7fc67e":
        raise ValueError("Unknown template")
    qualified=re.findall(rb'QUALIFIED_SHA256: "([a-f0-9]{64})"',template)
    verifier=re.findall(rb"hashlib.sha256\(pathlib.Path\('in.apk'\).read_bytes\(\)\).hexdigest\(\)!='([a-f0-9]{64})'",template)
    if qualified!=[b"2165617a36bc9b3dd55050d8478102123754c25294cd69571187650860f4f456"] or verifier!=qualified:
        raise ValueError("Build and signing digest must both match qualified release")
    if re.fullmatch(rb"-----BEGIN CERTIFICATE-----\r?\n[A-Za-z0-9+/=\r\n]+\r?\n-----END CERTIFICATE-----\r?\n?",delivery_cert) is None:
        raise ValueError("Only the public delivery certificate is accepted")
    subprocess.run(["openssl","x509","-checkend","5400","-noout"],input=delivery_cert,
                   check=True,stdout=subprocess.DEVNULL)
    if not re.fullmatch(r"[0-9a-f]{64}",recipient_hex) or int(recipient_hex,16)==0:
        raise ValueError("Invalid receiver")
    # Reject low-order recipients with the library's all-zero exchange check.
    X25519PrivateKey.generate().exchange(X25519PublicKey.from_public_bytes(bytes.fromhex(recipient_hex)))
    dates=subprocess.check_output(["openssl","x509","-dates","-noout"],input=delivery_cert)
    values=dict(line.split("=",1) for line in dates.decode("ascii").splitlines())
    start=ssl.cert_time_to_seconds(values["notBefore"])
    stop=ssl.cert_time_to_seconds(values["notAfter"])
    if not (start<=time.time()<stop-5400) or stop-start>72*3600:
        raise ValueError("Use a fresh short-lived recipient")
    result=template
    for token,value,count in [
        (b"@TRANSPORT_PEM_B64@",base64.b64encode(delivery_cert),1),
        (b"@TRANSPORT_PEM_DIGEST@",hashlib.sha256(delivery_cert).hexdigest().encode(),3),
        (b"@RECIPIENT_NOT_AFTER@",str(stop).encode("ascii"),1),
        (b"@RECIPIENT_X25519@",recipient_hex.encode(),1)
    ]:
        if result.count(token)!=count:
            raise ValueError("Unexpected parameter")
        result=result.replace(token,value)
    if result.count(b"environment: production")!=3 or result.count(b"refs/heads/main")<3:
        raise ValueError("Protected context required")
    return result

if __name__ == "__main__":
    if len(sys.argv)!=4:
        raise SystemExit("prepare.py template public-delivery.pem recipient-public-hex")
    result=render(Path(sys.argv[1]).read_bytes(),Path(sys.argv[2]).read_bytes(),sys.argv[3])
    sys.stdout.buffer.write(result)
