import hashlib,subprocess,tempfile
from pathlib import Path
from audit_rights import audit
def sql(s):
    return subprocess.check_output(['psql','-XAtq','-v','ON_ERROR_STOP=1','-c',s],text=True).strip()
with tempfile.TemporaryDirectory() as tmp:
    root=Path(tmp)
    programme=sql("select id from tv_catalog where worldwide_family_free and valid_until>now() and kind='tv' order by valid_until limit 1")
    def finding():
        return next(row['finding'] for row in audit(root) if row['id']==programme)
    assert finding()=='no_registry_entry'
    sample=b'ci only'
    digest=hashlib.sha256(sample).hexdigest()
    sql(f"""insert into tv_internal.licenses(programme,source_url,kind,reference,proof_sha256,reviewed_by,begins,expires,family_worldwide)
    select id,url,kind,rights_reference,'{digest}','00000000-0000-4000-8000-000000000009',valid_from,valid_until,true from tv_catalog where id='{programme}'""")
    try:
        assert finding()=='missing'
        path=root/(programme+'.proof')
        path.write_bytes(sample)
        assert finding()=='matched'
        path.write_bytes(b'changed')
        assert finding()=='digest_mismatch'
        path.unlink()
        target=root/'other'
        target.write_bytes(sample)
        path.symlink_to(target)
        assert finding()=='unreadable'
        assert sql(f"select published from tv_catalog where id='{programme}'")=='f'
    finally:sql(f"delete from tv_internal.licenses where programme='{programme}'")
