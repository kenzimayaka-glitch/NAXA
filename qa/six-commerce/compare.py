"""Check file lineage from pinned source trees, without access to the old private repository."""
import json
from pathlib import Path
import subprocess

records = json.loads(Path(__file__).with_name("variant-map.json").read_text())
assert len(records) == 8 and len({row["revision"] for row in records}) == 8
for record in records:
    product = record["product"]
    assert product in ("bootik", "grillad", "zipple")
    root = "integration/FAMILLE-NAXA/apps/android/" + product + "/"
    tree = subprocess.check_output(["git", "ls-tree", "-rz", "HEAD", "--", root]).decode()
    current = {}
    for item in tree.split("\0"):
        if not item:
            continue
        meta, path = item.split("\t", 1)
        current[path.removeprefix(root)] = meta.split()[2]
    before = record["source"]
    assert "build.gradle.kts" in before and len(before)>50
    missing = sorted(before.keys() - current.keys())
    assert not missing, (record["branch"], missing)
    changed = {p: current[p] for p,value in before.items() if value!=current[p]}
    assert changed == record["changes"], (record["branch"], changed)
    assert not any(path.endswith(".xlsx") for path in changed)
    print("VARIANT_OK", record["branch"], record["revision"], len(before), "preserved", len(before)-len(changed), "changed", len(changed), "missing",len(missing))
print("PATHS_ONLY_NO_RELEASE_OR_BEHAVIOR_CLAIM")
