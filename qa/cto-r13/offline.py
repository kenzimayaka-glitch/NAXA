"""Test only the unmodified local demos on a fresh Jobly emulator."""
import hashlib, json, os, re, subprocess, time
from pathlib import Path
from xml.etree import ElementTree as ET

app=os.environ["APP"]
package="cm.naxa."+app
apk=Path("original")/("naxa-"+app+".apk")
expected=os.environ["APK_HASH"]
assert os.environ.get("RUNNER_ENVIRONMENT")=="github-hosted"
assert hashlib.sha256(apk.read_bytes()).hexdigest()==expected
proof=Path("proof")
proof.mkdir(exist_ok=True)

def adb(*args):
    return subprocess.check_output(["adb", *map(str,args)], text=True, timeout=45).strip()

def shell(*args):
    return adb("shell",*args)

def screen(label, stage, tap=False, local=False):
    seen=[]
    for _ in range(5):
        try:
            dump=adb("exec-out","uiautomator","dump","/dev/tty")
            xml=dump[dump.index("<?xml"):dump.index("</hierarchy>")+len("</hierarchy>")]
            nodes=[n.attrib for n in ET.fromstring(xml).iter("node") if n.get("package")==package]
        except (ValueError, ET.ParseError, subprocess.SubprocessError):
            time.sleep(.6)
            continue
        seen=[n.get("text","") for n in nodes if n.get("text")]
        assert "Connexion de recette" not in seen
        buttons=[n for n in nodes if n.get("text")==label]
        if buttons and (not local or any(s.startswith("Données locales") for s in seen)):
            (proof/(stage+".json")).write_text(json.dumps(dict(package=package,sha256=expected,stage=stage,visible=seen),ensure_ascii=False,indent=2))
            if tap:
                x1,y1,x2,y2=map(int,re.findall(r"\d+",buttons[0]["bounds"]))
                assert x2>x1 and y2>y1
                shell("input","tap",(x1+x2)//2,(y1+y2)//2)
            print("PASS",stage,label,flush=True)
            return
        time.sleep(.5)
    raise AssertionError((stage,label,seen))

assert shell("getprop","ro.kernel.qemu")=="1"
shell("cmd","connectivity","airplane-mode","enable")
shell("svc","wifi","disable")
shell("svc","data","disable")
assert shell("settings","get","global","airplane_mode_on")=="1"
assert "Success" in adb("install",apk)
print("PASS install",package,expected,flush=True)
for cycle in ("cold","reopen"):
    out=shell("am","start","-W","-n",package+"/.MainActivity")
    assert "Status: ok" in out,out
    screen(os.environ["PRODUCT"],cycle+"-home")
    screen(os.environ["TAB"],cycle+"-service",True)
    screen(os.environ["ACTION_LABEL"],cycle+"-local",True,True)
    screen("Annuler la saisie",cycle+"-form",True)
    screen(os.environ["ACTION_LABEL"],cycle+"-cancel",False,True)
    assert shell("settings","get","global","airplane_mode_on")=="1"
    shell("am","force-stop",package)
print("PASS R13 offline demonstration only. Production signing and upgrade remain open.")
