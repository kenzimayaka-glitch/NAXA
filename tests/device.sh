set -eu
trap 'adb logcat -b crash -d > crash.log' EXIT
adb install "$(find build -name '*.apk' | head -1)"
adb shell am start -W -n cm.naxa.tv/.MainActivity
for i in {1..8}; do
 sleep 2
 adb shell uiautomator dump /sdcard/tv.xml
 adb pull /sdcard/tv.xml screen.xml
 if grep -q 'Connexion' screen.xml; then break; fi
done
adb exec-out screencap -p > start.png
grep -q 'Connexion' screen.xml
grep -q 'NAXA TV' screen.xml
python3 - <<'PY'
import re, subprocess, xml.etree.ElementTree as ET
for lang,word in [('EN','Sign in'),('عربي','دخول'),('FR','Connexion')]:
 node=next(n for n in ET.parse('screen.xml').iter('node') if n.get('text')==lang)
 x,y,a,b=map(int,re.findall(r'\d+',node.get('bounds')))
 subprocess.run(['adb','shell','input','tap',str((x+a)//2),str((y+b)//2)],check=True)
 subprocess.run('sleep 2 && adb shell uiautomator dump /sdcard/tv.xml && adb pull /sdcard/tv.xml screen.xml',shell=True,check=True)
 assert word in open('screen.xml').read()
 with open(lang+'.png','wb') as f: subprocess.run(['adb','exec-out','screencap','-p'],stdout=f,check=True)
PY