import subprocess as sp, json, pathlib, sys, os, hashlib, re
from collections import defaultdict
P = pathlib.Path
repo = sys.argv[1]
src = P("snapshot")
out = P("report")
out.mkdir(exist_ok=True)
def git(*args):
    return sp.check_output(["git","-C",str(src),*args])
commit = git("rev-parse","HEAD").decode().strip()
expected = {p:(h,m) for file in P("audit").glob(repo+".*.json") for p,h,m in json.loads(file.read_text())}
variants=repo=="variantes"
if variants:
    expected={p:(h,m) for p,h,m,refs in json.loads(P("audit/variantes.json").read_text())["files"]}
assert expected
actual={}
for row in git("ls-tree","-rz","HEAD" if variants else "HEAD:sources/"+repo).split(b"\0"):
    if row:
        meta,path=row.split(b"\t",1)
        mode,kind,sha=meta.decode().split()
        if variants and not path.startswith(b"variantes/"): continue\n        actual[path.decode()]=(sha,mode)
missing=sorted(expected.keys()-actual.keys())
changed=sorted(p for p in expected.keys() & actual.keys() if expected[p]!=actual[p])
extra=sorted(actual.keys()-expected.keys())
db=json.loads(P("audit/supabase.json").read_text())["FAMILLE-NAXA" if variants else repo]
if variants: db["commit"]="variantes conservées séparément"
index=defaultdict(list)
for p,(sha,mode) in actual.items():
    if p.lower().endswith(".sql") and mode.startswith("100"):
        raw=git("cat-file","blob",sha).replace(b"\r\n",b"\n").strip(b" \t\n;")
        index[hashlib.md5(raw,usedforsecurity=False).hexdigest()].append(p)
matched={m["version"]:index[m["digest"]] for m in db["migrations"] if m["digest"] in index}
review=[m["version"] for m in db["migrations"] if m["version"] not in matched]
report=dict(repo=repo,source=db["commit"],snapshot=commit,expected=len(expected),identical=len(expected)-len(missing)-len(changed),missing=missing,modified=changed,unexpected=extra,sql_matched=matched,sql_review=review)
(out/(repo+".json")).write_text(json.dumps(report,indent=2))
line=f"{repo} • {report['identical']}/{len(expected)} fichiers identiques, {len(changed)} modifiés, {len(extra)} supplémentaires, {len(matched)}/{len(db['migrations'])} migrations identiques après normalisation."
print(line)
with open(os.environ["GITHUB_STEP_SUMMARY"],"a") as f: print(line,file=f)
if missing or changed or extra or review: sys.exit(1)
