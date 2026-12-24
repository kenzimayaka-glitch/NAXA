"""Mesure HWUI sans vidéo sur un appareil de recette déjà équipé des deux APK.
python mesure-service.py --serial SERIAL --output dossier-neuf
Utiliser une installation de test dédiée, écran déverrouillé. Aucun changement de densité.
"""
import argparse
import csv
from pathlib import Path
import re
import subprocess

PACKAGE = "cm.naxa.zipple"


def metrics(report):
    def read(pattern):
        match = re.search(pattern, report, re.MULTILINE)
        if not match:
            raise ValueError(pattern)
        return int(match.group(1))
    frames = read(r"^Total frames rendered: (\d+)")
    janky = read(r"^Janky frames: (\d+)")
    if not 0 <= janky <= frames or frames == 0:
        raise ValueError("Relevé HWUI incohérent")
    return [frames, janky, round(100*janky/frames, 2),
            *(read(rf"^{p}th percentile: (\d+)ms") for p in [50,90,95,99])]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()

    def adb(*cmd):
        return subprocess.check_output(["adb","-s",args.serial,*cmd],timeout=180,text=True).strip()

    if adb("get-state") != "device":
        raise RuntimeError("Appareil indisponible")
    info = {k:adb("shell","getprop",k) for k in [
        "ro.product.model","ro.build.version.sdk","ro.hardware","ro.kernel.qemu","ro.boot.qemu"]}
    if args.serial.startswith("emulator-") or "1" in [info["ro.kernel.qemu"],info["ro.boot.qemu"]]:
        raise RuntimeError("Émulateur détecté")
    runner = PACKAGE+".test/androidx.test.runner.AndroidJUnitRunner"
    if runner not in adb("shell","pm","list","instrumentation"):
        raise RuntimeError("APK de recette absent")
    args.output.mkdir(parents=True,exist_ok=False)
    for cmd in ["size","density"]:
        info[cmd] = adb("shell","wm",cmd)
    (args.output/"appareil.txt").write_text("\n".join(f"{k}={v}" for k,v in info.items()))

    def capture(stage):
        # Do not retain accessibility service lists, serial numbers or unrelated process dumps.
        def extract(args,pattern):
            raw=adb("shell",*args)
            found=re.search(pattern,raw,re.M)
            return found.group(1) if found else "indisponible"
        enabled=adb("shell","settings","get","secure","enabled_accessibility_services")
        active=adb("shell","settings","get","secure","accessibility_enabled").strip()=="1"
        configured=any("talkback" in service.lower() for service in enabled.split(":"))
        with (args.output/f"etat-{stage}.txt").open("w") as report:
            print("TalkBack configuré et accessibilité activée",active and configured,file=report)
            print("TalkBack entendu et validé", "non vérifié",file=report)
            print("Température batterie en dixièmes de degré Celsius",
                  extract(["dumpsys","battery"],r"^\s*temperature:\s*(-?\d+)"),file=report)
            print("État thermique Android",
                  extract(["dumpsys","thermalservice"],r"Thermal Status:\s*(\d+)"),file=report)
            print("Mémoire PSS du processus en Ko",
                  extract(["dumpsys","meminfo",PACKAGE],r"TOTAL PSS:\s*(\d+)"),file=report)
    capture("avant")
    result = adb("shell","am","instrument","-w","-r","-e","class",PACKAGE+".ServiceTouchTest",runner)
    (args.output/"instrumentation.txt").write_text(result)
    if not re.search(r"OK \(1 tests?\)",result):
        raise RuntimeError("Échec de la recette")
    with (args.output/"service.csv").open("w",newline="") as stream:
        out = csv.writer(stream)
        out.writerow(["Essai","Images","Saccades","%","P50 ms","P90 ms","P95 ms","P99 ms"])
        for n in range(3):
            report = adb("exec-out","run-as",PACKAGE,"cat",f"files/touch-{n}.txt")
            (args.output/f"touch-{n}.txt").write_text(report)
            values = metrics(report)
            if values[0] <= 12:
                raise RuntimeError("Aucune série exploitable de transitions intermédiaires")
            out.writerow([n+1,*values])
            stream.flush()
    capture("apres")


if __name__ == "__main__":
    main()
