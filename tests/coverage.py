import csv, re
from pathlib import Path
root=Path('docs/apps/naxa-tv/recensement')
def table(name,key,prefix,total):
    with (root/name).open(encoding='utf-8-sig') as f:
        rows=list(csv.DictReader(f,delimiter='\t'))
    index={row[key]:row for row in rows}
    assert len(rows)==total and set(index)=={f'{prefix}{n:03}' for n in range(1,total+1)},name
    return index
paths=table('MATRICE_UI_UX_ANDROID_NAXA_TV.tsv','id','P',207)
screens=table('REGISTRE_INTERFACES_UI_UX_NAXA_TV_360.tsv','surface_id','S',252)
edges={(k,s) for k,v in paths.items() for s in re.findall('S[0-9]{3}',v['surface_ids'])}
assert {k for k,_ in edges}==set(paths)
assert {s for _,s in edges}==set(screens)
import json,subprocess
proofs={
 ('P203','S150'):(51697033939,'32ac0932','device','Sélection EN, arabe puis FR au démarrage en release à texte agrandi.'),
 ('P183','S072'):(51698184818,'823785b1','device','Écran Compose et second client de test via PostgREST, cinq manches réelles de vingt secondes.'),
 ('P125','S029'):(51698259057,'1492bf71','relay','Réception TURN sur trois sièges avec signalisation simulée. Retrait du siège et de la caméra.'),
 ('P002','S006'):(51698259057,'1492bf71','browser','Message de vérification affiché après inscription simulée sans réception de courriel.'),
 ('P205','S247'):(51698259057,'1492bf71','browser','Refus du fichier Web avec empreinte incorrecte.'),

 ('P004','S006'):(51698259057,'1492bf71','browser','Code simulé de récupération et vérification de la requête de changement de mot de passe.'),
 ('P005','S004'):(51698259057,'1492bf71','browser','Retour à la connexion, suppression du détail de version après déconnexion.'),
 ('P024','S243'):(51698259057,'1492bf71','browser','Ouverture du guide avec programme futur simulé.'),
 ('P025','S001'):(51698259057,'1492bf71','browser','Création et retrait du rappel via adaptateur de test.'),
 ('P027','S169'):(51698259057,'1492bf71','browser','Planification d’un enregistrement et accès à son retrait sur un programme simulé.'),
 ('P063','S097'):(51698259057,'1492bf71','quiz','Partage du code privé et entrée du deuxième compte via PostgREST.'),
 ('P063','S072'):(51698259057,'1492bf71','quiz','Dix réponses et cinq manches sans modification de date.'),
 ('P095','S225'):(51698259057,'1492bf71','browser','Prévisualisation privée et coupure de la sortie de test sur changement de compte.'),
 ('P096','S223'):(51698259057,'1492bf71','browser','Trois places occupées et commande de coupure micro interceptée.'),
 ('P205','S245'):(51698259057,'1492bf71','browser','Refus de téléchargement du candidat de test et report.'),
 ('P204','S051'):(51698184818,'823785b1','device','Persistance de la tâche de notification et de sa langue après redémarrage API 35.'),
 ('P183','S103'):(51698259057,'1492bf71','quiz','Deux scores croisés et cinq corrections privées après 100 secondes réelles.'),
 ('P195','S050'):(51698184818,'823785b1','device','Action Plus tard sur notification injectée.'),

 ('P001','S004'):(51697033939,'32ac0932','device','Installation release à signature éphémère et écran de connexion à 130 %.'),
 ('P002','S005'):(51698259057,'1492bf71','accessibility','Formulaire Web en trois langues et deux formats.'),
 ('P003','S004'):(51698259057,'1492bf71','accessibility','Connexion avec identité simulée.'),
 ('P003','S018'):(51698259057,'1492bf71','accessibility','Arrivée sur le catalogue de test.'),
 ('P004','S002'):(51698259057,'1492bf71','accessibility','Vue de récupération sans envoi de code.'),
 ('P151','S115'):(51698259057,'1492bf71','cup','Création du tournoi privé de morpion.'),
 ('P154','S126'):(51698259057,'1492bf71','cup','Inscription de deux joueurs avec code.'),
 ('P156','S114'):(51698259057,'1492bf71','cup','Confirmation de présence des joueurs.'),
 ('P159','S072'):(51698259057,'1492bf71','cup','Partie entre deux clients distincts.'),
 ('P160','S123'):(51698259057,'1492bf71','cup','Confirmation des deux joueurs.'),
 ('P164','S119'):(51698259057,'1492bf71','cup','Publication du classement par l’organisateur.'),


 ('P203','S018'):(51698259057,'1492bf71','accessibility','Accueil Web FR, EN, AR aux deux formats.'),
 ('P194','S051'):(51698259057,'1492bf71','browser','Notification Web Push injectée, contenu relu dans Chromium.'),
 ('P027','S024'):(51697475114,'e9de2735','database','Mires, reprise du service et purge contrôlée. Lecture utilisateur à vérifier.'),
 ('P128','S221'):(51698259057,'1492bf71','relay','Trois flux vidéo et trois pistes audio négociées via TURN isolé. Coupure, reprise et retrait sans contrôle de la qualité sonore.'),
 ('P129','S224'):(51698259057,'1492bf71','browser','Mixage, changement de source, retrait caméra et exclusion malgré une piste encore connectée.'),
 ('P130','S220'):(51698259057,'1492bf71','live-chat','Modération PostgreSQL via adaptateur et arrêt du chat.'),
 ('P166','S080'):(51698184818,'823785b1','device','Duel local, lancer et nouvelle manche.'),
 ('P177','S090'):(51698184818,'823785b1','device','Pioche et annulation.'),
 ('P182','S085'):(51698184818,'823785b1','android','Contrôle de structure des questions dans les trois langues.'),
 ('P183','S084'):(51698184818,'823785b1','device','Réponses, correction finale et nouvelle manche en français.'),
 ('P204','S245'):(51698184818,'823785b1','device','Notification native sur version injectée et planification persistante.'),
 ('P206','S248'):(51698184818,'823785b1','device','Remplacement debug via adb uniquement.')
}
assert proofs.keys()<=edges
runs={}
def api(path):
    return json.loads(subprocess.check_output(['gh','api','repos/{owner}/{repo}/actions/runs/'+path]))
for number,sha,name,_ in proofs.values():
    if number not in runs:
        run=api(str(number))
        assert run['head_branch']=='work/naxa-tv' and run['head_sha'].startswith(sha)
        runs[number]={job['name']:job for job in api(str(number)+'/jobs')['jobs']}
    job=runs[number][name]
    assert job['conclusion']=='success',job['html_url']
with open('couverture.tsv','w',encoding='utf-8') as f:
    w=csv.writer(f,delimiter='\t')
    w.writerow(['Parcours','Objectif','Interface','Écran','Preuve UI attendue','Qualification','Périmètre vérifié','Révision','Job GitHub Actions'])
    for p,s in sorted(edges):
        evidence=['À qualifier','','','']
        if (p,s) in proofs:
            number,sha,name,scope=proofs[p,s]
            evidence=['Partielle',scope,sha,runs[number][name]['html_url']]
        w.writerow([p,paths[p]['parcours'],s,screens[s]['libelle'],screens[s]['preuve_action'],*evidence])
print(len(paths),'parcours,',len(screens),'interfaces,',len(edges),'liaisons,',len(proofs),'preuves partielles indexées.')
