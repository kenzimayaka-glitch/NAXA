"""Selected stock functions only. No migration file is executed."""
from pathlib import Path
import os
import re
import subprocess

assert os.environ["RUNNER_ENVIRONMENT"] == "github-hosted"
assert os.environ["PGHOST"] == os.environ["RUNNER_TEMP"] + "/cinq-intrants"
root = Path(__file__).resolve().parent
z = Path("integration/historique-valide/FAMILLE-NAXA/20261203085412_zipple_business_filiere_initiale.sql").read_text()
g = Path("integration/FAMILLE-NAXA/supabase/drafts/grillad_business_v1.sql").read_text()

def function(source, name, index=-1):
    marker = r"^create (?:or replace )?function " + re.escape(name) + r"\("
    start = list(re.finditer(marker, source, flags=re.M))[index].start()
    op = re.search(r"\bas\s+(\$\w*\$)", source[start:start+600], re.I)
    assert op, name
    close = op[1] + ";"
    end = source.index(close, start+op.end()) + len(close)
    sql = source[start:end]
    assert sql.count(op[1]) == 2
    return sql

def gtable(name):
    start = g.index("create table grillad_private."+name+"(")
    return g[start:g.index(";",start)+1]

failures = []

def lab(name, fragments):
    script = "\n".join(["begin;",*fragments, (root/(name+".sql")).read_text(),"rollback;"])
    print("Scenario",name,flush=True)
    result = subprocess.run(["psql","-Xq","-v","ON_ERROR_STOP=1"],input=script,text=True)
    if result.returncode:
        failures.append(name)

grillad = [
    """create schema auth;
    create schema famille_core;
    create schema grillad_private;
    create table famille_core.locations(id uuid,organization_id uuid,primary key(id,organization_id));
    create function auth.uid() returns uuid language sql as $$select '00000000-0000-4000-8000-000000000011'::uuid$$;
    create function grillad_private.scope(uuid,uuid) returns text language sql as $$select current_setting('fixture.staff')$$;""",
    *[gtable(n) for n in ("items","cash","preparations","stock_adjustments","sales","expenses","purchases","events")],
    function(g,"grillad_private.run"), function(g,"public.grillad_action")
]
lab("grillad",grillad)

# Product contains the original input calculation, an explicit rename, and a
# subsequent weighted-production dispatcher. Preserve the three definitions.
rename = "alter function public.zp_produce(text,uuid,uuid,uuid,int) rename to zp_produce_input_units;"
assert rename in z
common = [
    "create schema zipple_backup_private;",
    function(z,"zipple_backup_private.catalog"),
    (root/"zipple-fixtures.sql").read_text()
]
lab("zipple",common+[
    function(z,"public.zp_receive_lot"), function(z,"public.zp_count_lot"),
    function(z,"public.zp_produce",0),rename,function(z,"public.zp_produce"),
    function(z,"public.zp_expired_preparation_discard")
])
lab("restore",common+[
    function(z,"zipple_backup_private.lock_catalog"),function(z,"zipple_backup_private.read_site"),
    function(z,"public.zp_business_backup")
])

if failures:
    raise SystemExit("Failed scenarios: " + ", ".join(failures))
