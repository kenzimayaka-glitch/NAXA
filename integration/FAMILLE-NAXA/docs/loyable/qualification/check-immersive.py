"""Offline source and design checks. No device or hosted claim."""
from pathlib import Path
from xml.etree import ElementTree
import re, subprocess
root = Path(__file__).resolve().parents[3]
src = root/'apps/android/loyable/src/main'
kt = src/'java/cm/naxa/loyable'
theme = (kt/'LoyableTheme.kt').read_text()
def luminance(s):
    def channel(i):
        v=int(s[i:i+2],16)/255
        return v/12.92 if v<=.04045 else ((v+.055)/1.055)**2.4
    return sum(a*channel(i) for a,i in zip([.2126,.7152,.0722],[0,2,4]))
def contrast(f,b):
    a,z=sorted(map(luminance,[f,b]))
    return (z+.05)/(a+.05)
for scheme,base,tones in [('light','FFFFFF','14283F A64834 23724F 995800 B4233C 6248A5 526171'),('dark','17283D','B8D8FF FFB49F 80D8BE FFC779 FFB4AB CBB9FF B7C4D9')]:
    for tone in tones.split():
        ratio=contrast(tone,base)
        assert tone in theme and ratio>=4.5,(tone,ratio)
        print(scheme,tone,round(ratio,2))
assert (src/'res/font/loyable_manrope.ttf').stat().st_size>10000
for lang in ('fr','en'):
    doc=src/f'assets/loyable-terms/2026-11-v1.{lang}.txt'
    assert doc.read_bytes()==(root/f'docs/loyable/legal/2026-11-v1/terms.{lang}.txt').read_bytes()
path=ElementTree.parse(src/'res/drawable/ly_symbol_menu.xml').find('path')
assert path.get('{http://schemas.android.com/apk/res/android}pathData')=='M3,8 L21,8 M3,16 L15,16'
main=(kt/'MainActivity.kt').read_text()
assert 'labels.forEachIndexed' in main and 'coerceIn(0,4)' in main
assert 'entryScroll.scrollTo(0)' not in main
assert 'labels.take(4)' not in main
html=Path(__file__).with_name('maquettes-android.html').read_text()
js=html.split('<script>')[1].split('</script>')[0]
# Validate the generated DOM strings independently from Android rendering.
stub="""const elements={},document={querySelector(k){return elements[k]??={value:0,add(){},style:{},classList:{toggle(){}}}}}; function Option(){};"""
check="""
let cases=0
for(let i=0;i<pages.length;i++)for(let j=0;j<states.length;j++){
 screenSelect.value=i;stateSelect.value=j;render()
 const content=$('section').innerHTML
 if(!content.includes(pages[i][1])||content.includes('undefined'))throw Error(i+' '+j)
 if([3,4,5].includes(j)&&/FCFA|Q01|Logement A/.test(content))throw Error('private content')
 if(pages[i][2]>=0&&$('nav').innerHTML.split('<span').length!==6)throw Error('tabs')
 cases++
}
console.log(pages.length,states.length,cases)
"""
subprocess.run(['node','-'],input=stub+js+check,text=True,check=True)
