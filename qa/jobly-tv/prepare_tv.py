"""Stage the same TV origin for Android and Web in a disposable checkout only."""
import argparse
import base64
import json
import os
from pathlib import Path
import re
import time

HISTORICAL = {'eouwtuusnsuxaejsxknf', 'idupfjbkwjcavyisxteo'}


def prepare(ref, origin, key, config, envfile):
    if not re.fullmatch('[a-z]{20}',ref) or ref in HISTORICAL or origin != 'https://'+ref+'.supabase.co':
        raise ValueError('TV target mismatch or reserved origin')
    if not re.fullmatch(r'sb_publishable_[A-Za-z0-9_-]{16,}',key):
        if not re.fullmatch(r'[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+',key):
            raise ValueError('Only a public client key is allowed')
        # These are consistency checks, not verification of JWT signatures.
        claims=json.loads(base64.urlsafe_b64decode(key.split('.')[1]+'==='))
        if not isinstance(claims,dict) or claims.get('role')!='anon' or claims.get('ref')!=ref:
            raise ValueError('Unexpected TV scope')
        if type(claims.get('exp')) is not int or claims['exp'] <= time.time():
            raise ValueError('Invalid TV client expiration')
    if config.is_symlink() or envfile.is_symlink() or not envfile.is_file():
        raise ValueError('Unexpected output type')
    current=config.read_text().strip()
    known=re.fullmatch(r'export const endpoint="([a-zA-Z0-9.:/_-]*)",key="([\w.-]*)",vapidPublicKey="([\w=-]*)";?',current)
    if not known or (known[1],known[2]) not in (('',''),(origin,key)):
        raise ValueError('Existing TV config conflicts with selected profile')
    if not known[1]:
        config.write_text(f'export const endpoint="{origin}",key="{key}",vapidPublicKey="{known[3]}"\n')
    with envfile.open('a') as out:
        print('TV_URL='+origin,file=out)
        print('TV_PUBLIC_KEY='+key,file=out)


if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('project_ref')
    parser.add_argument('web_config',type=Path)
    args=parser.parse_args()
    try:
        prepare(args.project_ref,os.environ['TV_URL'],os.environ['TV_PUBLIC_KEY'],
                args.web_config,Path(os.environ['GITHUB_ENV']))
    except (KeyError,ValueError,OSError):
        raise SystemExit('TV profile absent, reserved or inconsistent')
    print('TV public client configuration staged. Live access is not verified.')
