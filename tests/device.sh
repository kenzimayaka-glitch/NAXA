set -eu
trap 'adb logcat -b crash -d | tee crash.log' EXIT
adb install "$(find build -name '*.apk' | head -1)"
adb shell am start -W -n cm.naxa.tv/.MainActivity
python3 - <<'PY'
import re, time, subprocess, xml.etree.ElementTree as ET
def screen(word):
 for attempt in range(15):
  time.sleep(2)
  subprocess.run(['adb','shell','rm','-f','/sdcard/tv.xml'],check=True)
  subprocess.run(['adb','shell','uiautomator','dump','/sdcard/tv.xml'])
  if subprocess.run(['adb','pull','/sdcard/tv.xml','screen.xml']).returncode:continue
  try: nodes=list(ET.parse('screen.xml').iter('node'))
  except ET.ParseError: continue
  labels=[n.get('text','') for n in nodes]
  if 'NAXA TV' in labels and any(word in value for value in labels):return nodes
 raise RuntimeError('Missing screen: '+word)
nodes=screen('Connexion')
for lang,word in [('EN','Sign in'),('عربي','دخول'),('FR','Connexion')]:
 node=next(n for n in nodes if n.get('text')==lang)
 x,y,a,b=map(int,re.findall(r'\d+',node.get('bounds')))
 subprocess.run(['adb','shell','input','tap',str((x+a)//2),str((y+b)//2)],check=True)
 nodes=screen(word)
 with open(lang+'.png','wb') as f:subprocess.run(['adb','exec-out','screencap','-p'],stdout=f,check=True)
PY