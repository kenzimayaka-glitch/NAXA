"""Read-only Android certificate checks. Never generates or imports a private key."""
import json
import os
from pathlib import Path
import re
import subprocess
import sys

directory = Path(__file__).resolve().parent
origins = json.loads((directory / 'six-origines.json').read_text())
family = 'integration/FAMILLE-NAXA/'
services = 'naxa-services'


def check(value, message):
    if not value:
        raise SystemExit(message)


def git(*args):
    return subprocess.check_output(['git', *args], text=True).strip()


def norm(value):
    value = value.replace(':', '').lower().strip()
    check(re.fullmatch('[a-f0-9]{64}', value), 'Empreinte manquante ou mal formée')
    return value


def accept(app, package, fingerprint):
    spec = origins[app]
    check(package == spec['package'], 'Identifiant Android différent')
    proof = spec['signature']
    if app == services:
        # Internal release and the exposed November certificate cannot be promoted.
        check(norm(fingerprint) not in {proof['interne_sha256'], proof['reference_du_11_decembre_sha256']},
              'Services • certificat interne ou signalé comme exposé')
        # No implicit replacement. A reviewed owner decision must update this registry.
        check('sha256' in proof, 'Services • décision sur le certificat commercial absente')
    expected = proof.get('sha256') or os.environ.get(proof.get('variable', ''), '')
    check(norm(fingerprint) == norm(expected), 'Certificat commercial différent')


def single_signer_sha256(output):
    """Read the signer from a successful verbose apksigner invocation."""
    counts = re.findall(r'^Number of signers:\s*(\d+)\s*$', output, re.M)
    check(counts == ['1'], 'Un seul signataire est attendu')
    lines = [s.strip() for s in output.splitlines() if re.search(
        r'\bSigner\b.*\bcertificate SHA-256 digest:', s, re.I)]
    check(lines, 'Empreinte de signature absente')
    digests = set()
    for line in lines:
        found = re.fullmatch(
            r'(?:Signer #1|V[1234](?:\.\d+)? Signer:) certificate SHA-256 digest:\s*([0-9a-fA-F:]+)', line)
        check(found, 'Description de signataire non reconnue')
        digests.add(norm(found[1]))
    check(len(digests) == 1, 'Empreintes contradictoires')
    return digests.pop()


def inspect_signed(app, apk):
    check(app in origins and Path(apk).is_file(), 'Application ou APK inconnu')
    # Run in an Android build job with the SDK build-tools on PATH.
    path = str(Path(apk).resolve())
    manifest = subprocess.check_output(['aapt', 'dump', 'badging', path], text=True)
    name = re.search("^package: name='([^']+)'", manifest, re.M)
    check(name and not re.search('^application-debuggable', manifest, re.M), 'Manifeste de recette ou invalide')
    out = subprocess.check_output(['apksigner','verify','--verbose','--print-certs',path],text=True)
    if app == 'naxa-plus':
        # Separate release circuit. Preserve the previous SDK contract for that client.
        pins = re.findall(r'^Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F:]+)$', out, re.M)
        check(len(pins) == 1, 'Un seul signataire est attendu')
        accept(app, name.group(1), pins[0])
    else:
        accept(app, name.group(1), single_signer_sha256(out))
    print('APK_SIGNATURE_MATCH', app)


def references(ref):
    def read(path):
        return git('show', ref + ':' + path)

    check(len(origins) == 6 and len({d['package'] for d in origins.values()}) == 6, 'Références des clients')
    for key, data in origins.items():
        build = read('integration/' + data['root'] + '/' + data['android'] + '/build.gradle.kts')
        check(re.search(r'\bapplicationId\s*=\s*"'+re.escape(data['package'])+'"', build), key)
        check(data['package'] == data['signature']['applicationId'], key)
    plus = origins['naxa-plus']['signature']['sha256']
    check(plus in read('integration/NAXA/.codex/naxa-cloud/RELEASE-8.md').lower(), 'NAXA+')
    loyal = origins['loyable']['signature']['sha256']
    owners = json.loads(read(family+'apps/web/loyable/public/.well-known/assetlinks.json'))
    links = [v['target'] for v in owners if v['target'].get('package_name') == origins['loyable']['package']]
    check(any(loyal in [norm(x) for x in target['sha256_cert_fingerprints']] for target in links), 'LOYABLE')
    check(loyal in read(family+'docs/loyable/LOYABLE_SIGNATURE_ANDROID.md').lower().replace(':',''), 'LOYABLE source')
    proof = origins[services]['signature']
    docs = family+'docs/naxa-services/'
    internal = proof['interne_sha256']
    flagged = proof['reference_du_11_decembre_sha256']
    check(internal != flagged and internal in read(docs+'operations/qualification-408a4ac9.md'), 'Services interne')
    for page in ['NAXA_SERVICES_QUALIFICATION_2026-12-11.md','NAXA_SERVICES_CONTINUITY_2026-11-21.md']:
        check(flagged in read(docs+page), page)
    for key in ['bootik', 'grillad', 'zipple']:
        file = key + ('-commercial-release' if key == 'grillad' else '-signing-readiness')
        variable = origins[key]['signature']['variable']
        check('vars.'+variable in read(family+'.github/workflows/'+file+'.yml'), key)
    accept('naxa-plus', 'cm.naxa.app', plus)
    accept('loyable', 'cm.naxa.loyable', loyal)
    denied = [('naxa-plus','cm.naxa.app',loyal), ('loyable','cm.naxa.app',loyal),
              (services,'cm.naxa.naxaservices',internal), (services,'cm.naxa.naxaservices',flagged)]
    for args in denied:
        try:
            accept(*args)
        except SystemExit:
            continue
        raise SystemExit('Identité incorrectement admise')
    print('HISTORICAL_REFERENCES packages=6 pin_matches=2 rejected_cases=4 vault_references=3')
    print('No current APK or private key validated by this reference check.')


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--references':
        references(sys.argv[2])
    elif len(sys.argv) == 3:
        inspect_signed(sys.argv[1], sys.argv[2])
    else:
        raise SystemExit('Usage: verifier-six-identites.py --references REV | APP APK')
