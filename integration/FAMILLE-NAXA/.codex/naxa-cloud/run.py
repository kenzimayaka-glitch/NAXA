"""NAXA Engineering Cloud — exécution depuis un checkout isolé."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[2]
os.chdir(root)
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("action", choices="list setup test web unit lint apk device worker".split())
parser.add_argument("project", nargs="?", default=".")
parser.add_argument("--offline", action="store_true")
args = parser.parse_args()
targets = {}
skip = {".git", "build", "node_modules", ".gradle", ".next", ".open-next", ".wrangler", "dist", "out", ".venv"}
for folder, dirs, files in os.walk("."):
    dirs[:] = sorted(d for d in dirs if d not in skip)
    p = Path(folder)
    if "package.json" in files:
        scripts = json.loads((p / "package.json").read_text()).get("scripts", {})
        if scripts:
            targets[str(p)] = ("npm", p, scripts)
    if {"build.gradle.kts", "build.gradle"}.intersection(files):
        build = next(p.glob("build.gradle*"))
        if not re.search(r'com\.android\.application|android[.]application\)', build.read_text()):
            continue
        for base in (p, *p.parents):
            if any((base / name).exists() for name in ("settings.gradle.kts","settings.gradle")):
                settings = next(base.glob("settings.gradle*")).read_text()
                rel = p.relative_to(base).as_posix()
                mapping = re.search(r'project\(["\x27](:[\w:-]+)["\x27]\)\.projectDir\s*=\s*file\(["\x27]' + re.escape(rel) + r'["\x27]', settings)
                if p == base and "apply false" in build.read_text():
                    break
                module = mapping[1] if mapping else (":" + rel.replace("/", ":") if p != base else "")
                targets["android:" + str(p)] = ("gradle", base, module)
                break

if args.action == "list":
    for key, (kind, base, info) in sorted(targets.items()):
        print(key, kind, base, info if kind == "gradle" else sorted(info))
    sys.exit(0 if targets else 1)
if args.project not in targets:
    sys.exit("Cible inconnue. Utiliser list.")
kind, base, info = targets[args.project]
env = {k:v for k,v in os.environ.items() if k in {
    "PATH","HOME","LANG","JAVA_HOME","ANDROID_HOME","ANDROID_SDK_ROOT","GRADLE_USER_HOME",
    "GRADLE_RO_DEP_CACHE","TMPDIR","NAXA_ANDROID_VERSION_CODE","NAXA_ANDROID_VERSION_NAME",
    "SUPABASE_URL","SUPABASE_ANON_KEY","NEXT_PUBLIC_SUPABASE_URL","NEXT_PUBLIC_SUPABASE_ANON_KEY","ANDROID_SERIAL"}}
env.update(CI="true", NEXT_TELEMETRY_DISABLED="1", WRANGLER_SEND_METRICS="false")
def run(*cmd):
    print("+", base, *cmd, flush=True)
    subprocess.run(cmd, cwd=base, env=env, check=True)

def execute():
    if kind == "npm":
        if args.action == "setup":
            if not (base / "package-lock.json").exists():
                sys.exit("package-lock.json absent. Utiliser la racine du workspace.")
            run("npm","ci","--no-audit","--no-fund",*(["--offline"] if args.offline else []))
        elif args.action == "test":
            tests = ["test"] if "test" in info else sorted(k for k in info if k in {"test:contracts","test:billing","test:assistant","test:core-web"})
            if not tests:
                sys.exit("Aucun script de test reconnu")
            for test in tests:
                run("npm","run",test)
        elif args.action == "web" and ("build" in info or "build:web" in info):
            run("npm","run","build" if "build" in info else "build:web")
        elif args.action == "worker" and (base / "scripts/cloudflare-qualify.sh").exists() and not args.offline:
            run("bash","scripts/cloudflare-qualify.sh")
        else:
            sys.exit("Action npm incompatible")
        return
    tasks = dict(unit="testReleaseUnitTest", lint="lintRelease", apk="assembleRelease", device="connectedDebugAndroidTest")
    if args.action not in tasks:
        sys.exit("Action Android incompatible")
    module = Path(args.project.split(":",1)[1])
    flags = ["--no-daemon","--max-workers=1","-Pkotlin.compiler.execution.strategy=in-process",
             "-Dorg.gradle.jvmargs=-Xmx2350m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8"]
    if args.offline:
        flags.append("--offline")
    if str(module) == "android/app" and (root / "scripts/e2e/verify-direct-android-apk.sh").is_file():
        cfg = json.loads(Path("wrangler.jsonc").read_text())["vars"]
        for k in ("SUPABASE_URL","SUPABASE_ANON_KEY"):
            env[k] = cfg["NEXT_PUBLIC_"+k]
        env.setdefault("NAXA_ANDROID_VERSION_CODE","8")
        env.setdefault("NAXA_ANDROID_VERSION_NAME","1.0.0")
        flags += ["-PNAXA_COUNTER_DECREMENT=true","-PNAXA_COUNTER_QR_QA=false","-PNAXA_PARALLEL_ALPHA=false"]
    local = Path.home()/".naxa/gradle-8.14.3/bin/gradle"
    gradle = ["bash","gradlew"] if (base/"gradlew").exists() else [str(local) if local.exists() else "gradle"]
    run(*gradle,*flags,info+":"+tasks[args.action])
    if args.action in ("unit","device"):
        folder = "test-results/testReleaseUnitTest" if args.action=="unit" else "outputs/androidTest-results/connected"
        suites = [ET.parse(x).getroot() for x in (module/"build"/folder).rglob("TEST-*.xml")]
        totals = {k:sum(int(s.get(k,0)) for s in suites) for k in ("tests","failures","errors","skipped")}
        print(json.dumps(totals))
        if totals["tests"] <= totals["skipped"] or totals["failures"] or totals["errors"]:
            sys.exit("Recette absente ou en échec")
    if args.action=="apk":
        files = list((module/"build/outputs/apk/release").glob("*.apk"))
        if not files:
            sys.exit("Aucun APK release")
        for f in files:
            with f.open("rb") as src:
                print(f,hashlib.file_digest(src,"sha256").hexdigest())
try:
    execute()
except subprocess.CalledProcessError as exc:
    sys.exit(exc.returncode)
