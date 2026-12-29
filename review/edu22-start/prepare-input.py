"""Read only. Reproduce the input of Jobly Edu 22, never an APK or signing key."""
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import zlib

SOURCE = "41b473de42014a6bd272a4e1d9fab4222bead153"
MANIFEST = "7e1d10f8c6bbc7a3131a452786ac48f0325c70ce"
EXPECTED = "a967fff3d30e6988acc18d560284566150bfe9d166fa4ccfa89b5d3531f7dadf"


def blob(data):
    return hashlib.sha1(b"blob " + str(len(data)).encode() + b"\0" + data).hexdigest()


def checked_inputs(manifest, read):
    if blob(manifest) != MANIFEST:
        raise ValueError("Unexpected manifest")
    refs = json.loads(manifest)
    if len(refs) != 388:
        raise ValueError("Unexpected file count")
    rows = {}
    for name, expected in refs.items():
        binary = name.endswith((".ttf", ".webp"))
        data = read(name, binary)
        if blob(data) != expected:
            raise ValueError("Audrey blob mismatch " + name)
        # The immutable binary objects are fetched and checked by Jobly.
        inline=name.startswith("apps/android/campus237/src/main/res/drawable-nodpi/edu_start_") and binary
        rows[name] = [expected, name if binary else "", base64.b64encode(data).decode() if inline else ("" if binary else data.decode("utf8"))]
    raw = json.dumps({"source": SOURCE, "entries": rows}, ensure_ascii=False,
                     sort_keys=True, separators=(",", ":")).encode()
    packed = zlib.compress(raw, 9)
    if hashlib.sha256(packed).hexdigest() != EXPECTED:
        raise ValueError("Different pack bytes. Stop before any transfer.")
    return packed


def read_from_git(repo):
    def read(name, _binary):
        return subprocess.check_output(
            ["git", "--no-replace-objects", "-C", str(repo), "cat-file", "blob", SOURCE + ":" + name])
    return read


def read_from_stream(values):
    def read(name, binary):
        value = values[name]
        return base64.b64decode(value, validate=True) if binary else value.encode("utf8")
    return read


def encrypted_lines(packed, run, delivery):
    # The public receiver has to come from this exact approved Jobly run.
    # Never reuse an earlier delivery or the APK recipient for this input.
    from cryptography.hazmat.primitives.asymmetric.x25519 import X25519PrivateKey, X25519PublicKey
    from cryptography.hazmat.primitives import hashes
    from cryptography.hazmat.primitives.kdf.hkdf import HKDF
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM

    if not re.fullmatch(r"[1-9][0-9]{6,19}", run) or not re.fullmatch(r"delivery-ea-[0-9a-f]{64}", delivery):
        raise ValueError("Invalid run or delivery name")
    target = X25519PublicKey.from_public_bytes(bytes.fromhex(delivery[12:]))
    temp = X25519PrivateKey.generate()
    info = ":".join([run, "ea", SOURCE, EXPECTED]).encode()
    key = HKDF(algorithm=hashes.SHA256(), length=32, salt=None, info=info).derive(temp.exchange(target))
    nonce = os.urandom(12)
    ciphertext = temp.public_key().public_bytes_raw() + nonce + AESGCM(key).encrypt(nonce, packed, info)
    encoded = base64.b64encode(ciphertext).decode()
    return "".join(f"# receipt {run} ea {encoded[i:i+1000]}\n" for i in range(0, len(encoded), 1000))


def main():
    parser = argparse.ArgumentParser()
    src = parser.add_mutually_exclusive_group(required=True)
    src.add_argument("--audrey", type=Path, help="Local repository containing the pinned revision")
    src.add_argument("--stdin-json", action="store_true", help="Path to UTF-8 content mapping, base64 for binary files")
    parser.add_argument("--run")
    parser.add_argument("--delivery")
    opts = parser.parse_args()
    if bool(opts.run) != bool(opts.delivery):
        parser.error("Specify run and delivery together")
    manifest = Path(__file__).with_name("source-blobs.json").read_bytes()
    read = read_from_git(opts.audrey) if opts.audrey else read_from_stream(json.load(sys.stdin))
    packed = checked_inputs(manifest, read)
    if opts.run:
        if sys.stdout.isatty():
            parser.error("Use an in-memory pipe for the envelope")
        sys.stdout.write(encrypted_lines(packed, opts.run, opts.delivery))
    else:
        print(SOURCE, len(packed), EXPECTED)


if __name__ == "__main__":
    main()
