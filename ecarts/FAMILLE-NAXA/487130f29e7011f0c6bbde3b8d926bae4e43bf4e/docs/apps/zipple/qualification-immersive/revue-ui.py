"""Revue locale d'artefacts de la branche ZIPPLE. Aucune donnée de production.

Depuis la racine du dépôt, python docs/apps/zipple/qualification-immersive/revue-ui.py DOSSIER
DOSSIER contient android/ et initial/ (rendus appareil), qr/ (caméra), web/ (navigateur).
L’option --avant désigne le répertoire de la revue 6b6aef08.
"""
import argparse
import hashlib
import struct
import csv
from html import escape
import json
from pathlib import Path
import re
import runpy

HERE = Path(__file__).resolve().parent
metrics = runpy.run_path(str(HERE / 'mesure-service.py'))['metrics']


def table(path, titles, rows):
    with path.open('w', newline='') as f:
        out = csv.writer(f,lineterminator='\n')
        out.writerow(titles)
        out.writerows(rows)


def capture_rows(root):
    for x in json.loads((root/'qr/geometrie.json').read_text()):
        yield x['label']+' '+x['pose'],[x['calls'],x['volumes'],x['planes'],x.get('uploads')]
    for p in json.loads((root/'qr/mesures.json').read_text())['proof']:
        yield p['label'],[int(p['data'][k]) for k in ('drawCalls','productVolumes','photoPlanes','gpuUploads')]


def compare_scene(root, old):
    base = dict(capture_rows(old)) if old else {}
    rows = []
    for key,(calls,volumes,planes,uploads) in capture_rows(root):
        before,v,p,_ = base.get(key,[None]*4)
        if before is not None and (v,p)!=(volumes,planes):
            raise ValueError("Composition différente pour "+key)
        if 'rotation' in key or 'zoom' in key:
            if uploads!=0:
                raise ValueError("Géométrie rechargée pour "+key)
        rows.append([key,before,calls,v,volumes,p,planes,uploads])
    table(root/'scene.csv',['Vue','Appels avant','Appels après','Volumes avant','Volumes après',
                           'Plans avant','Plans après','Transferts après'],rows)


def timings(root):
    rows=[]
    for series in ('initial','android'):
        folder=root/series
        if 'OK (1 test)' not in (folder/'touch-result.txt').read_text():
            raise ValueError('Test tactile incomplet')
        for i in range(3):
            report=(folder/f'touch-{i}.txt').read_text()
            values=metrics(report)
            if values[0] <= 12:
                raise ValueError('Transitions non échantillonnées')
            slow=[int(re.search(r'^Number '+label+r': (\d+)',report,re.M).group(1))
                  for label in ('Slow UI thread','Slow issue draw commands','Slow bitmap uploads')]
            rows.append([series,i+1,*values,*slow])
        frames=sum(r[2] for r in rows[-3:])
        janky=sum(r[3] for r in rows[-3:])
        print(series,janky,frames,round(100*janky/frames,2),'%')
    table(root/'fluidite.csv',['Série','Essai','Images','Saccades','%','P50 ms','P90 ms','P95 ms','P99 ms',
                               'Fil UI lent','Commandes de dessin lentes','Transferts bitmap lents'],rows)


def review(root):
    android=root/'android'
    web=root/'web'
    shots=android/'review'
    forms=sorted(shots.glob('form-*.png'))
    drawer=sorted(shots.glob('drawer-*.png'))
    if len(forms)!=69 or len(drawer)!=33:
        raise ValueError(f"Couverture incomplète ({len(forms)} formulaires, {len(drawer)} destinations)")
    if 'OK (6 tests)' not in (android/'directory-result.txt').read_text():
        raise ValueError('Recette incomplète')
    for sequence in [forms,drawer]:
        fingerprints=set()
        for img in sequence:
            data=img.read_bytes()
            if data[:8]!=b'\x89PNG\r\n\x1a\n' or struct.unpack('>II',data[16:24])!=(720,1440):
                raise ValueError('Format de capture inattendu '+img.name)
            fingerprints.add(hashlib.sha256(data).digest())
        if len(fingerprints)!=len(sequence):
            raise ValueError('Captures identiques à examiner dans '+sequence[0].name)
    if {int(img.stem.split('-')[1]) for img in forms}!=set(range(69)):
        raise ValueError('Indices de formulaires incomplets')
    titles={row['id']:row['titre'] for row in csv.DictReader((HERE.parent/'immersion/parcours.csv').open())}
    ops=Path('apps/android/zipple/src/main/java/cm/naxa/zipple/ZippleNativeBulk3.kt').read_text()
    ordered=re.findall(r'NA\("([^"]+)","([^"]+)"',ops)
    if len(ordered)!=len(forms):
        raise ValueError('Réexaminer le rattachement des formulaires')
    mapping={
        'navigation':['android/navigation'],'navigation-nuit':['android/navigation-nuit'],
        'tables':['android/points'],
        'login':['android/connexion','android/review/login-en'],
        'chef':['qr/perspective','qr/detail-plantains','qr/ensemble'],
        'salad':['qr/salade-photo','qr/salade-perspective','qr/salade-separation'],
        'grill':['qr/grillades-photo','qr/grillades-perspective','qr/grillades-separation'],
        'snack':['qr/snack-photo','qr/snack-perspective','qr/snack-zoom'],
        'bar':['qr/boissons-photo','qr/boissons-perspective','qr/boissons-zoom'],
        'immersion':['web/studio-webgl-412','web/studio-photo-fallback-412'],
        'recherche':['android/recherche'],'operations':['android/operations'],
        'suivi':['web/confirmation-320','web/snack-qr-320','web/confirmation-412','web/snack-qr-412'],
        'aide':['web/confirmation-412','web/snack-qr-412'],
        'qr':['web/menu-320','web/menu-412'],
        'classique':['web/Carte-classique-320','web/Carte-classique-412'],
        'express':['web/Carte-express-320','web/Carte-express-412'],
        'illustree':['web/Carte-visuelle-320','web/Carte-visuelle-412'],
        'plateau':['android/plateau','android/eclate','android/recompose'],
        'panier':['qr/panier'],
    }
    for item in ['postes-bar','postes-snack','postes-restaurant','postes-attente','operations-vide','recherche-vide']:
        mapping[item]=['android/review/'+item]
    for item in ['commun','individuel','groupe','mixte','envoi','participants','site','splash','recu']:
        if (web/(item+'.png')).is_file():
            mapping[item]=['web/'+item]
    if (web/'incertain.png').is_file():
        mapping['mixte'].append('web/incertain')
    if (web/'mixte-nuit.png').is_file():
        mapping['mixte'].append('web/mixte-nuit')
    for path in sorted((root/'pro').glob('*.png')):
        key=path.stem.split('-',1)[-1]
        if key=='support':key='tickets'
        if key in titles and not key.startswith('guest-'):
            mapping.setdefault(key,[]).append('pro/'+path.stem)
    for path in sorted((root/'operations').glob('*.png')):
        key={'balance':'split','retry':'split','mixed':'mixte'}.get(path.stem,path.stem)
        if key in titles:
            mapping.setdefault(key,[]).append('operations/'+path.stem)
    if (root/'operations/mixed.png').exists():
        mapping['split'].append('operations/mixed')
    if (root/'pro/16-receipt-mixed.png').is_file():
        mapping['recu'].extend(['pro/15-receipt','pro/16-receipt-mixed','pro/17-receipt-split'])
    scenes=[
        ('Atelier du chef','qr/perspective qr/detail-plantains qr/ensemble'),
        ('Snack','qr/snack-photo qr/snack-perspective qr/snack-zoom'),
        ('Grillades','qr/grillades-photo qr/grillades-perspective qr/grillades-separation'),
        ('Salade','qr/salade-photo qr/salade-perspective qr/salade-separation'),
        ('Boissons','qr/boissons-photo qr/boissons-perspective qr/boissons-zoom'),
        ('Table','qr/table qr/table-dessus qr/panier'),
        ('Carte','android/service android/compact-carte'),
        ('Panier du service','android/panier android/commande'),
        ('Tickets','android/tickets android/compact-tickets android/compact-nuit')]
    for i,(title,paths) in enumerate(scenes):
        mapping[f'service-{i}']=paths.split()
        titles[f'service-{i}']=title
    for img in forms:
        _,index,action=img.stem.split('-',2)
        code,name=ordered[int(index)]
        if code!=action:
            raise ValueError(f'{code} ≠ {action}')
        key='credit_note_refund' if name=='Rembourser un règlement de créance' else action
        if key in mapping:
            raise ValueError(key)
        titles[key]=name
        mapping[key]=[str(img.relative_to(root).with_suffix(''))]
    nav={img.stem[7:]:img for img in drawer}
    if not set(nav).issubset(titles):
        raise ValueError('Destination absente du registre '+str(set(nav)-titles.keys()))
    studies={p.stem:p for p in (web/'design').glob('*.png')}
    rows=[]
    for key,img in sorted(studies.items()):
        paths=[p+'.png' for p in mapping.get(key,[])]
        if any(not (root/p).is_file() for p in paths):
            raise ValueError(key)
        rows.append([img.name,titles.get(key,key),' | '.join(paths),
                     str(nav[key].relative_to(root)) if key in nav else '',
                     'Entrée du formulaire, sans soumission' if paths and paths[0].startswith('android/review/form')
                     else 'Navigateur sur base jetable · scénario partiel' if any(p.startswith(('pro/','operations/')) for p in paths) else 'Scénario partiel' if paths else 'Lien du tiroir uniquement' if key in nav else 'Sans rapprochement'])
    table(root/'couverture.csv',['Étude','Intention','Rendu','Lien sélectionné','Portée'],rows)
    print('Études',len(rows),'rapprochées',sum(bool(r[2]) for r in rows),'tiroir seul',sum(bool(r[3]) and not r[2] for r in rows))
    return titles,mapping,studies,nav


def gallery(root, titles, mapping, studies, nav):
    def tile(image, caption):
        src=escape(str(image.relative_to(root)))
        return (f'<figure><a href="{src}"><img loading="lazy" src="{src}" alt="{escape(caption)}"></a>'
                f'<figcaption>{escape(caption)}</figcaption></figure>')

    def group(title, figures, expanded=False):
        section=' open' if expanded else ''
        return f'<details{section}><summary>{escape(title)}</summary><div>{"".join(figures)}</div></details>'

    html = """<!doctype html><html lang="fr"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>ZIPPLE · Revue visuelle</title>
<style>
@font-face{font-family:M;src:url(audit/manrope_regular.ttf)}
@font-face{font-family:M;font-weight:bold;src:url(audit/manrope_bold.ttf)}
body{font:16px/1.5 M,system-ui,sans-serif;color:#0e224d;margin:auto;padding:22px;max-width:1100px}
h1{font-size:clamp(32px,6vw,62px);letter-spacing:-.05em;margin:8px 0}
h2{margin-top:38px}b{border-bottom:4px solid #f56202}a{color:inherit;padding:10px;display:inline-block}
div{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(230px,100%),1fr));gap:14px}
button{border:0;padding:12px 18px;border-radius:24px;color:white;background:#0e224d;font:inherit;cursor:pointer}
.large div{display:flex;overflow-x:auto;scroll-snap-type:x proximity}
.large figure{flex:none;scroll-snap-align:start}
.large img{height:auto;width:min(78vw,420px)}
figure{margin:0;background:#e8effa;padding:10px;border-radius:18px;text-align:center}
img{display:block;max-width:100%;height:410px;object-fit:contain}
figure a{max-width:100%;box-sizing:border-box;vertical-align:top}
figure a:is([href^="pro/"],[href^="operations/"],[href="initial/home-nav.png"]){max-height:480px;overflow-y:auto}
figure a:is([href^="pro/"],[href^="operations/"],[href="initial/home-nav.png"]) img{height:auto;width:min(76vw,390px)}
figcaption{overflow-wrap:anywhere;font-size:14px}
summary{cursor:pointer;padding:16px 0;font-weight:bold;border-top:1px solid #d1dfef}
p{max-width:78ch}input{padding:12px;border-radius:14px;border:1px solid #64748b;font:inherit;width:min(450px,90%)}
video{max-width:100%;height:480px;background:#0e224d;border-radius:20px}
:focus-visible{outline:3px solid #3478d4}nav{display:flex;flex-wrap:wrap}
</style>
<b>ZIPPLE • 19 DÉCEMBRE 2026</b>
<h1>Du comptoir à la table</h1>
<p>Études et captures de scénarios isolés. Les visuels produits sont illustratifs. Les films montrent des tests sur émulateur Android 35 et navigateur Chromium. Aucun compte client réel n’a été utilisé.</p>
<nav><a href="bilan.md">Bilan</a><a href="fluidite.csv">Fluidité</a><a href="scene.csv">Rendu 3D</a>
<a href="recettes-ui.csv">Recettes par univers</a><a href="visuels.csv">Provenance</a><a href="couverture.csv">Couverture</a><a href="mesures.txt">Mesures</a></nav>
<div><video preload="metadata" controls playsinline src="android/studio.mp4" aria-label="Android"></video>
<video preload="metadata" controls playsinline src="android/directory.mp4" aria-label="Tiroir et formulaires"></video>
<video preload="metadata" controls playsinline src="android/directory-2.mp4" aria-label="Fin du répertoire"></video>
<video preload="metadata" controls playsinline src="qr/camera.mp4" aria-label="QR"></video></div>
<p>Films dans l’ordre de lecture — service Android, contrôle des formulaires et du tiroir en deux séquences, puis caméra QR.</p><h2>Comparer les écrans</h2><p>Les vues professionnelles web et les opérations proviennent de comptes de recette sur une base jetable. Les captures de composants isolés utilisent des exemples contrôlés. Le rendu d’une page web ne valide pas son équivalent Android.</p><p>Ouvrez une image pour examiner ses détails. Chaque rapprochement concerne la composition ou l’étape montrée. Une sélection dans le tiroir ne qualifie pas la page suivante.</p>
<input type="search" placeholder="Filtrer par nom ou par fonction" aria-label="Filtre" oninput="for(let d of document.querySelectorAll('details'))d.hidden=!d.textContent.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g,'').includes(this.value.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g,''))">
"""
    if (root/'initial/home-nav.png').exists() and (root/'pro/home.png').exists():
        html+=group("Menu professionnel · contraste des rubriques",[
            tile(root/'initial/home-nav.png','Avant · rubriques illisibles'),
            tile(root/'pro/home.png','Après · groupes et nombre de destinations')],True)
    if (root/'initial/mixte.png').exists():
        html+=group("Paiement mixte · relecture et reprise",[
            tile(root/'initial/mixte.png','Avant · texte sur la photo'),
            tile(root/'web/mixte.png','Mode clair'),
            tile(root/'web/mixte-nuit.png','Mode sombre'),
            tile(root/'web/incertain.png','Réponse incertaine · même demande')],True)
        html+=group("Établissement · choix des visuels",[
            tile(root/'initial/site.png','Avant'),
            tile(root/'web/site.png','Après')])
    html+=group("Suivi · cuisine et comptoir",[
        tile(root/'initial/confirmation-320.png','Restaurant · avant'),
        tile(root/'web/confirmation-320.png','Restaurant · montant et préparation'),
        tile(root/'initial/snack-qr-320.png','Snack-Bar · avant'),
        tile(root/'web/snack-qr-320.png','Snack-Bar · montant et préparation')],True)
    html+=group("Connexion · accès direct",[
        tile(studies['login'],'Étude'),
        tile(root/'initial/connexion.png','Avant · bouton hors cadre'),
        tile(root/'android/connexion.png','Connexion · 360 dp'),
        tile(root/'android/review/login-en.png','Anglais · choix de session')],True)
    html+=group("Gestion · contrôle avant envoi",[
        tile(studies['supplier_add'],'Étude · fournisseur'),
        tile(root/'android/review/restricted.png','Accès refusé avant lecture'),
        tile(root/'android/review/unavailable.png','Lecture impossible et reprise'),
        tile(root/'android/review/check-supplier.png','Relecture avant confirmation')],True)
    html+=group("Repli après perte de la scène 3D",[
        tile(root/'qr/repli.png','Retour aux photos avec le panier conservé'),
        tile(root/'qr/panier.png','Quantités et total du scénario de démonstration')])
    html+=group("Caméra · première image et retour",[
        tile(root/'initial/perspective.png','Avant correction · image blanche'),
        tile(root/'android/perspective.png','Ouverture du modèle'),
        tile(root/'android/rotation.png','Rotation'),
        tile(root/'android/dessus.png','Vue du dessus'),
        tile(root/'android/zoom.png','Zoom'),
        tile(root/'android/retour.png','Recentrage')])
    for k,paths in mapping.items():
        if k not in studies:
            raise ValueError('Étude absente '+k)
        title=titles.get(k,k.capitalize())
        figs=[tile(studies[k],'Étude · '+title)]
        for path in paths:
            caption=('Formulaire Android' if path.startswith('android/review/form') else path.replace('android/','Android · ').replace('qr/','QR · ').replace('web/','Navigateur · ').replace('pro/','Espace professionnel web · ').replace('operations/','Opération web · '))
            figs.append(tile(root/(path+'.png'),caption))
        html+=group(title,figs,k=='navigation')
    html+='<h2>Accès par le tiroir</h2><p>Liens sélectionnés sur un jeu de test regroupant les destinations. Les habilitations de production dépendent du compte actif.</p>'
    for k,img in sorted(nav.items()):
        html+=group(titles.get(k,k),([tile(studies[k],'Étude de la destination')] if k in studies else [])+[tile(img,'Lien sélectionné')])
    html+='<h2>Planches complètes</h2>'
    for folder,name in [('android','Android 35'),('qr','Caméra QR'),('web','Navigateur'),('web/design','Études'),('pro','Espaces sur base jetable'),('operations','Opérations sur base jetable')]:
        pics=sorted((root/folder).glob('*.png'))
        html+=group(name+' · '+str(len(pics)),[tile(p,p.stem) for p in pics])
    html+='''<script>
for (const group of document.querySelectorAll('details')) {
  const images = group.querySelectorAll('img')
  if (images.length < 2 || images.length > 8) continue
  const control = document.createElement('button')
  control.textContent='Agrandir les vues'
  control.onclick=()=>{
    const large = group.classList.toggle('large')
    control.textContent=large?'Réduire les vues':'Agrandir les vues'
  }
  group.querySelector('summary').after(control)
}
</script></html>'''
    (root/'index.html').write_text(html)


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('root',type=Path)
    parser.add_argument('--avant',type=Path)
    args=parser.parse_args()
    root=args.root
    compare_scene(root,args.avant)
    timings(root)
    gallery(root,*review(root))
