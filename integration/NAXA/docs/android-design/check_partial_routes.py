"""Contrôle de correspondance du candidat 6b61efc6, sans certification fonctionnelle."""
import csv
from pathlib import Path
import subprocess
import sys
import tempfile

root = Path(__file__).resolve().parents[2]
with tempfile.TemporaryDirectory() as folder:
    subprocess.run([sys.executable, "docs/android-design/catalogue.py", folder,
                    "--registry-only"], cwd=root, check=True, stdout=subprocess.PIPE)
    with (Path(folder) / "registre.csv").open(encoding="utf-8-sig", newline="") as f:
        rows = list(csv.DictReader(f))
lines = (root / "docs/ANDROID_PARITE_20261212.md").read_text().splitlines()
partial = [line.split("`")[1] for line in lines if line.startswith("| [`") and "Partiel" in line]
if len(partial) != 112 or len(set(partial)) != 112:
    raise ValueError("Périmètre des routes partielles modifié")
keys = set()
for row in rows:
    for field in ("profil", "reference", "intention", "geste", "entree", "sortie",
                  "chargement", "erreur", "restriction", "etat_vide", "source"):
        if not row[field].strip():
            raise ValueError((row["id"], field))
    key = (row["profil"], row["intention"])
    if key in keys:
        raise ValueError(key)
    keys.add(key)
if len(keys) != 194 or set(partial) - {r["reference"] for r in rows}:
    raise ValueError("Correspondance incomplète")
print(f"{len(keys)} couples profil/intention, {len(set(k[1] for k in keys))} libellés", file=sys.stderr)
print(f"{len(partial)} routes partielles, {sum(r['reference'] in partial for r in rows)} vues associées", file=sys.stderr)
if "--csv" in sys.argv:
    writer = csv.writer(sys.stdout)
    writer.writerow(["id", "profil", "reference", "intention", "source"])
    for r in rows:
        if r["reference"] in partial:
            writer.writerow([r[k] for k in ("id", "profil", "reference", "intention", "source")])
