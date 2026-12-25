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
 ('P204','S051'):(51694995028,'a2ed755f','device','Persistance de la tâche de notification et de sa langue après redémarrage API 35.'),
 ('P183','S103'):(51695578313,'17b36871','quiz','Résultat privé après ajustement de la date de début en recette.'),
 ('P195','S050'):(51694995028,'a2ed755f','device','Action Plus tard sur notification injectée.'),

 ('P001','S004'):(51695578313,'17b36871','accessibility','Affichage de la connexion Web initiale.'),
 ('P002','S005'):(51695578313,'17b36871','accessibility','Formulaire Web en trois langues et deux formats.'),
 ('P003','S004'):(51695578313,'17b36871','accessibility','Connexion avec identité simulée.'),
 ('P003','S018'):(51695578313,'17b36871','accessibility','Arrivée sur le catalogue de test.'),
 ('P004','S002'):(51695578313,'17b36871','accessibility','Vue de récupération sans envoi de code.'),
 ('P151','S115'):(51695578313,'17b36871','cup','Création du tournoi privé de morpion.'),
 ('P154','S126'):(51695578313,'17b36871','cup','Inscription de deux joueurs avec code.'),
 ('P156','S114'):(51695578313,'17b36871','cup','Confirmation de présence des joueurs.'),
 ('P159','S072'):(51695578313,'17b36871','cup','Partie entre deux clients distincts.'),
 ('P160','S123'):(51695578313,'17b36871','cup','Confirmation des deux joueurs.'),
 ('P164','S119'):(51695578313,'17b36871','cup','Publication du classement par l’organisateur.'),
 ('P183','S072'):(51695578313,'17b36871','quiz','Deux clients, même question et verrouillage après réponse.'),

 ('P203','S018'):(51695578313,'17b36871','accessibility','Accueil Web FR, EN, AR aux deux formats.'),
 ('P194','S051'):(51695578313,'17b36871','browser','Notification Web Push injectée, contenu relu dans Chromium.'),
 ('P027','S024'):(51695092179,'27cb140e','database','Mires, reprise du service et purge contrôlée. Lecture utilisateur à vérifier.'),
 ('P128','S221'):(51695578313,'17b36871','relay','Trois flux vidéo synthétiques relayés. Admission simulée.'),
 ('P129','S224'):(51695578313,'17b36871','browser','Mixage, changement de source, retrait caméra et exclusion malgré une piste encore connectée.'),
 ('P130','S220'):(51695578313,'17b36871','live-chat','Modération PostgreSQL via adaptateur et arrêt du chat.'),
 ('P166','S080'):(51694995028,'a2ed755f','device','Duel local, lancer et nouvelle manche.'),
 ('P177','S090'):(51694995028,'a2ed755f','device','Pioche et annulation.'),
 ('P182','S085'):(51694995028,'a2ed755f','android','Contrôle de structure des questions dans les trois langues.'),
 ('P183','S084'):(51694995028,'a2ed755f','device','Réponses, correction finale et nouvelle manche en français.'),
 ('P204','S245'):(51694995028,'a2ed755f','device','Notification native sur version injectée et planification persistante.'),
 ('P206','S248'):(51694995028,'a2ed755f','device','Remplacement debug via adb uniquement.')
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
