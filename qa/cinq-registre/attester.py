"""Verify only the new five-client jobs. Never sign, install or rerun a client."""
from functools import cache
from pathlib import Path
import json, os, re, subprocess, runpy

repo = 'kenzimayaka-glitch/NAXA'
def need(test, reason):
    if not test:
        raise RuntimeError(reason)

need(os.environ.get('RUNNER_ENVIRONMENT') == 'github-hosted' and os.environ.get('GITHUB_REPOSITORY') == repo, 'Jobly required')
root = Path('integration/bouclage-25')
parse_signer = runpy.run_path(str(root/'verifier-six-identites.py'))['single_signer_sha256']
def reject(raw):
    try:
        parse_signer(raw)
    except SystemExit:
        return
    raise RuntimeError('Accepted ambiguous certificate')
ledger = json.loads((root/'cinq-preuves.json').read_text())
clients = {'bootik','loyable','naxa-services','zipple','grillad'}
need(set(ledger['clients']) == clients, 'Scope')

@cache
def read(path):
    args=['gh','api','repos/'+repo+'/'+path]
    # Binary log data is captured in memory and is never printed to a terminal.
    if path.endswith('/logs'):
        args.append('--allow-escape-sequences')
    return subprocess.check_output(args, timeout=60)
@cache
def module_trees(sha):
    need(re.fullmatch('[a-f0-9]{40}',sha), 'Expected immutable commit')
    entries = json.loads(read('contents/integration/FAMILLE-NAXA/apps/android?ref='+sha))
    return {e['name']:e['sha'] for e in entries if e['type']=='dir' and e['name'] in clients}

def proof(row, conclusion='success'):
    job = int(row['job'])
    path = 'actions/jobs/'+str(job)
    data = json.loads(read(path))
    need(data['run_id']==row['run'] and data['head_sha']==row['workflow_sha'], 'Wrong run for '+str(job))
    need(data['conclusion']==conclusion, 'Conclusion changed for '+str(job))
    # Only compare expected result lines, never execute code from a log or expose the raw text.
    raw = read(path+'/logs').decode('utf-8-sig',errors='replace')
    return [re.sub(r'^\d{4}-\S+Z\s+','',x) for x in raw.splitlines()]

def hit(lines, token):
    need(any(x.startswith(token) for x in lines), 'No result line for '+token)

for app, row in ledger['clients'].items():
    src = row['source']
    need(module_trees(src)[app]==module_trees(os.environ['GITHUB_SHA'])[app], app+' module drift')
    pkg = 'cm.naxa.'+app.replace('-','')
    release = proof(row['release'])
    hit(release,'RELEASE_COMPILE_OK '+app+' '+src)
    if row['release'].get('unsigned_sha256'):
        need(any(x.startswith('UNSIGNED_OFFLINE_APK '+pkg+' ') and x.endswith(' '+row['release']['unsigned_sha256']) for x in release),app+' offline build')
    qa = row['android15']
    log = proof(qa)
    apk = qa['debug_apk_sha256']
    cert = qa['debug_cert_sha256']
    need(all(re.fullmatch('[0-9a-f]{64}',x) for x in [apk,cert]),'SHA-256 required')
    hit(log,'SOURCE_REVISION='+src)
    hit(log,'QA_CERT_MATCH androiddebugkey')
    part=log[:log.index('QA_CERT_MATCH androiddebugkey')]
    signer_lines=[x for x in part if x.startswith('Number of signers:') or 'certificate SHA-256 digest:' in x]
    raw='\n'.join(signer_lines)
    need(parse_signer(raw)==cert,app+' SDK digest')
    legacy='Number of signers: 1\nSigner #1 certificate SHA-256 digest: '+cert
    need(parse_signer(legacy)==cert,app+' legacy digest')
    reject(legacy.replace('signers: 1','signers: 2'))
    reject(legacy.replace('Signer #1','Signer #2'))
    reject(legacy+'\nV2 Signer: certificate SHA-256 digest: '+('f'*64))
    reject(legacy[:-1])
    hit(log,f'DEBUG_ONLY_NOT_RELEASE app={app} package={pkg} apk={apk} debug_cert={cert}')
    for phase in ('fresh','reinstall'):
        hit(log,f'APK_ON_DEVICE app={app} phase={phase} sha256={apk}')
        hit(log,f'STARTED app={app} phase={phase} screen_sha256=')
    hit(log,f'QA_REINSTALL_OK package={pkg} source={src} api=35 marker=retained same_binary=yes release=no')
    hit(log,qa['business_marker'])
    if app=='naxa-services':
        need(sum('ROOM_PASS ' in x for x in log)==39,'39 local combinations expected')
    if 'documents' in row:
        for receipt in row['documents']:
            docs=proof(receipt, receipt.get('conclusion','success'))
            hit(docs,'SOURCE_REVISION='+src)
            for count in receipt['counts']:
                hit(docs,'OK ('+str(count)+' test'+('s' if count>1 else '')+')')
    need(row['official_signed_apk'] is None, 'Never mark a debug APK as commercial')
    print('CONFIRMED_ANDROID_QA', app, 'source='+src, 'module='+module_trees(src)[app], 'apk='+apk)
print('Five local client records checked. No proof of official signature, public distribution or hosted acceptance.')
