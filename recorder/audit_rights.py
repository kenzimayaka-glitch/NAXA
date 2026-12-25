"""Read-only comparison of catalogue, licence registry and private evidence.
Usage: python3 recorder/audit_rights.py /private/proofs
Each file is named <programme uuid>.proof. Only IDs and findings reach stdout.
"""
import argparse, hashlib, json, os, stat, subprocess, sys, uuid
from pathlib import Path

SQL="""select json_build_object('id',c.id,'published',c.published,'digest',l.proof_sha256,
 'scope',coalesce(l.source_url=c.url and l.kind=c.kind and l.reference=c.rights_reference
 and l.family_worldwide and c.worldwide_family_free and l.begins<=c.valid_from
 and l.expires>=c.valid_until and (c.offline_sha256 is null or c.offline_sha256=l.offline_hash),false),
 'active',c.valid_from<=now() and c.valid_until>now())
 from public.tv_catalog c left join tv_internal.licenses l on l.programme=c.id order by c.id"""

def inspect(folder,row):
    if not row['digest']:return 'no_registry_entry'
    if not row['scope']:return 'scope_mismatch'
    if not row['active']:return 'outside_window'
    path=folder/(str(uuid.UUID(row['id']))+'.proof')
    try:
        with os.fdopen(os.open(path,os.O_RDONLY|os.O_NOFOLLOW|os.O_NONBLOCK),'rb') as stream:
            meta=os.fstat(stream.fileno())
            if not stat.S_ISREG(meta.st_mode) or not meta.st_size or meta.st_nlink!=1:return 'invalid_file'
            actual=hashlib.file_digest(stream,'sha256').hexdigest()
            after=path.lstat()
            if (meta.st_dev,meta.st_ino,meta.st_ctime_ns)!=(after.st_dev,after.st_ino,after.st_ctime_ns):return 'changed'
    except FileNotFoundError:return 'missing'
    except OSError:return 'unreadable'
    return 'matched' if actual==row['digest'] else 'digest_mismatch'

def audit(folder):
    if folder.is_symlink() or not folder.is_dir():raise ValueError('private evidence directory required')
    output=subprocess.check_output(['psql','-XAtq','-v','ON_ERROR_STOP=1','-c',SQL],text=True)
    result=[]
    for line in output.splitlines():
        row=json.loads(line)
        result.append(dict(id=row['id'],published=row['published'],finding=inspect(folder,row)))
    return result

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('directory',type=Path)
    rows=audit(parser.parse_args().directory)
    print(json.dumps(rows))
    published=[r for r in rows if r['published']]
    sys.exit(2 if not published else int(any(r['finding']!='matched' for r in published)))
