"""Rattachement des preuves du 19 décembre. Utiliser uniquement avec les exécutions indiquées."""
import csv
import json
from pathlib import Path
import sys

root=Path(sys.argv[1])
qr=root/'qr'
android=root/'android'
report=json.loads((qr/'mesures.json').read_text())
assert report['mode']=='demo' and report['errors']==[]
assert (qr/'camera.mp4').stat().st_size>0
assert 'OK (15 tests)' in (android/'result.txt').read_text()
assert 'OK (6 tests)' in (android/'directory-result.txt').read_text()
assert 'OK (1 test)' in (android/'touch-result.txt').read_text()
names=['Atelier du chef','Snack Builder','Grill Builder','Salad Builder','Comptoir','Table virtuelle']
links={name:{} for name in names}
def record(i,items,why,files):
    for file in files.split():
        assert (root/file).is_file() and (root/file).stat().st_size>0,file
    for key in items.split('|'):
        assert key not in links[names[i]],key
        links[names[i]][key]=[why,files]

for i,folder in enumerate(['','snack','grillades','salade','boissons']):
    prefix='qr/'+(folder+'-' if folder else '')
    record(i,'Scène volumétrique','Illustration avec volume, aucune certification de portion',prefix+'perspective.png')
    record(i,'Rotation','Changement de point de vue',prefix+'perspective.png '+prefix+'rotation.png')
    record(i,'Zoom','Agrandissement après manipulation',prefix+('rotation.png' if i else 'assemblage.png')+' '+prefix+'zoom.png')
    if i!=1:
        record(i,'Vue éclatée','Séparation des volumes',prefix+'separation.png')
    if i:
        record(i,'Libération GPU','Retrait du canevas au retour en photo. Mémoire GPU non mesurée',prefix+'photo.png qr/camera.mp4')
record(0,'Réassemblage|Vue de dessus','Retour exact à la vue supérieure','qr/dessus.png qr/assemblage.png')
record(0,'Quantité|Ajout ingrédient|Panier|Actualisation du prix','Deux assiettes avec plantains et sauce. Total indicatif identique dans le panier','qr/panier.png qr/mesures.json')
record(0,'Édition du panier|Retour vers la scène','Retour par Modifier puis ouverture de la scène. Contrôle du total','qr/camera.mp4 qr/perspective.png')
record(0,'Perte de contexte|Repli|Conservation du panier','Perte forcée de WebGL. Quantité et montant préservés','qr/repli.png qr/mesures.json')
record(3,'Ajout ingrédient|Retrait facultatif|Actualisation du prix','La tomate change le total. Son retrait rétablit le total précédent','qr/salade-photo.png qr/camera.mp4')
record(3,'Indisponibilité','Avocat désactivé dans la démo','qr/camera.mp4')
record(5,'Scène volumétrique|Vue de dessus','Deux volumes au minimum et changement de vue','qr/table.png qr/table-dessus.png')
record(5,'Conservation du panier','Somme inchangée après séparation et réassemblage','qr/panier.png qr/camera.mp4')
recovery=json.loads((qr/'recovery.json').read_text())
labels=['chef','snack','grillades','salade','boissons','table']
assert len(recovery)==6 and {v['label'] for v in recovery}==set(labels)
for data in recovery:
    folder=data['label']
    i=labels.index(folder)
    assert data['restored'] and data['resetIdentical'] and data['offlineBlocked'] and int(data['volumes'])>0
    assert len(data['controls'])>=4 and all(c['width']>=48 and c['height']>=48 and c['name'].strip() and c['tabIndex']>=0 for c in data['controls'])
    for pose in data['poses']:
        assert pose in ('top','layers')
        keys=['Vue de dessus'] if pose=='top' else ['Vue éclatée','Réassemblage']
        for task in keys:
            links[names[i]].pop(task,None)
            record(i,task,'Changement au clavier, retour exact et panier inchangé',f'qr/{folder}-recovered.png qr/{folder}-{pose}.png qr/{folder}-{pose}-back.png')
    for kind in ['Buffer','Texture','Shader','Program']:
        assert data['resources']['create'+kind]==data['resources']['delete'+kind]>0
    for tasks,reason in [
        ('Repli|Perte de contexte|Conservation du panier','Perte WebGL forcée, retour photo, quantités et total conservés'),
        ('Coupure réseau|Reprise','Envoi bloqué hors ligne puis réactivé. Aucun envoi réel'),
        ('Mouvement réduit|Accessibilité','Préférence de mouvement réduit activée, touches Entrée et Espace. Lecteur d’écran non testé'),
        ('Libération GPU','Appels de création et suppression équilibrés à la perte du contexte, mémoire non mesurée'),
        ('Retour en immersif|Rotation|Zoom','Réouverture, rotation clavier, zoom puis recentrage exact après repli')]:
        for task in tasks.split('|'):
            if task in links[names[i]]:del links[names[i]][task]
            record(i,task,reason,f'qr/{folder}-fallback.png qr/{folder}-recovered.png qr/recovery.json qr/camera.mp4'+(f' qr/{folder}-accessibility.txt' if task=='Accessibilité' else ''))
native={
 'Rotation':'android/mesh-rotation.png',
 'Zoom':'android/mesh-zoom.png',
 'Vue de dessus':'android/mesh-dessus.png',
 'Scène volumétrique':'android/perspective.png',
 'Quantité':'android/commande.png',
}
with Path(__file__).with_name('recettes.csv').open() as source:
    rows=list(csv.reader(source))[1:]
assert len(rows)==222 and len({(r[0],r[2]) for r in rows})==222
seen=set()
with (root/'recettes-ui.csv').open('w',newline='') as target:
    out=csv.writer(target)
    out.writerow(['Univers','Contexte','Recette','QR 50544899624 · démo','Fichiers QR','Android 50511194884 · composant isolé','Preuve antérieure','Physique','Verdict global'])
    for name,context,task,previous,physical,status in rows:
        reason,files=links[name].get(task,('Non démontré dans cette campagne',''))
        if files:seen.add((name,task))
        device=''
        if name==names[0]:device=native.get(task,'')
        if name==names[5]:device={'Vue éclatée':'android/eclate.png','Réassemblage':'android/recompose.png','Scène volumétrique':'android/plateau.png'}.get(task,'')
        if device:assert (root/device).stat().st_size>0
        out.writerow([name,context,task,reason,files,device,previous,physical,status])
assert len(seen)==sum(map(len,links.values()))
print(len(rows),'critères,',len(seen),'rapprochements QR partiels')
