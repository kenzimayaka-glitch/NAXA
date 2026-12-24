import json, sys, hashlib, subprocess as sp, os
from pathlib import Path
from collections import defaultdict
repo=sys.argv[1]
db=json.loads(Path("audit/supabase.json").read_text())[repo]
def git(folder,*args):
    return sp.check_output(["git","-C",folder,*args])
checks={}
index=defaultdict(list)
folder="candidat"
for section in ["snapshot","variants","deltas"]:
    if section=="snapshot":
        expected={"sources/"+repo+"/"+p:(h,m) for f in Path("audit").glob(repo+".*.json") for p,h,m in json.loads(f.read_text())}
        prefix="sources/"+repo+"/"
    elif section=="variants":
        if repo!="FAMILLE-NAXA":continue
        prefix="variantes/"+repo+"/"
        expected={p:(h,m) for p,h,m,refs in json.loads(Path("audit/variantes.json").read_text())["files"]}
    else:
        prefix="ecarts/"+repo+"/"
        expected={prefix+h+"/"+p:(h,m) for p,h,m,refs in json.loads(Path("audit/ecarts-"+repo+".json").read_text())["files"]}
    assert expected
    actual={}
    for row in git(folder,"ls-tree","-rz","HEAD").split(b"\0"):
        if not row:continue
        meta,path=row.split(b"\t",1)
        path=path.decode()
        if not path.startswith(prefix):continue
        mode,kind,h=meta.decode().split()
        actual[path]=(h,mode)
        if path.lower().endswith(".sql") and mode.startswith("100"):
            raw=git(folder,"cat-file","blob",h).replace(b"\r\n",b"\n").strip(b" \t\n;")
            index[hashlib.md5(raw,usedforsecurity=False).hexdigest()].append(path)
    missing=sorted(expected.keys()-actual.keys())
    changed=sorted(p for p in expected.keys() & actual.keys() if expected[p]!=actual[p])
    extra=sorted(actual.keys()-expected.keys())
    checks[section]=dict(commit=git(folder,"rev-parse","HEAD").decode().strip(),expected=len(expected),identical=len(expected)-len(missing)-len(changed),missing=missing,changed=changed,extra=extra)
    print(section,len(expected),len(missing),"missing",len(changed),"changed",len(extra),"unexpected")
history={}
for m in db["migrations"]:
    path="historique/"+repo+"/"+m["version"]+".sql"
    raw=git(folder,"show","HEAD:"+path).replace(b"\r\n",b"\n").strip(b" \t\n;")
    assert hashlib.md5(raw,usedforsecurity=False).hexdigest()==m["digest"],path
    history[m["version"]]=path
print(repo,len(history),"migrations Supabase vérifiées")
matched={m["version"]:index[m["digest"]] for m in db["migrations"] if m["digest"] in index}
review=[m["version"] for m in db["migrations"] if m["version"] not in matched]
report=dict(repo=repo,source=db["commit"],checks=checks,historique=history,sql_matched=matched,sql_review=review)
Path("report").mkdir(exist_ok=True)
Path("report",repo+".json").write_text(json.dumps(report,indent=2))
summary=f"{repo} | {sum(x['identical'] for x in checks.values())}/{sum(x['expected'] for x in checks.values())} fichiers identiques | {len(matched)}/{len(db['migrations'])} scripts de migration concordants après normalisation"
print(summary)
with open(os.environ["GITHUB_STEP_SUMMARY"],"a") as f:print(summary,file=f)
if review: print("Versions sans correspondance directe dans les sources, conservées séparément",len(review))
if any(x[k] for x in checks.values() for k in ("missing","extra","changed")):sys.exit(1)
