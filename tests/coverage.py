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
 ('P027','S024'):(51693713377,'8a592add','database','Mires, reprise du service et purge contrôlée. Lecture utilisateur à vérifier.'),
 ('P128','S221'):(51693659996,'cd3b1d7d','relay','Trois flux vidéo synthétiques relayés. Admission simulée.'),
 ('P129','S224'):(51693659996,'cd3b1d7d','browser','Mixage canvas, changement de source et arrêt local.'),
 ('P130','S220'):(51693659996,'cd3b1d7d','live-chat','Modération PostgreSQL via adaptateur et arrêt du chat.'),
 ('P166','S080'):(51693580642,'6c0c6349','device','Duel local, lancer et nouvelle manche.'),
 ('P177','S090'):(51693580642,'6c0c6349','device','Pioche et annulation.'),
 ('P182','S085'):(51693580642,'6c0c6349','android','Contrôle de structure des questions dans les trois langues.'),
 ('P183','S084'):(51693580642,'6c0c6349','device','Réponses, correction finale et nouvelle manche en français.'),
 ('P204','S245'):(51693580642,'6c0c6349','device','Notification native sur version injectée et planification persistante.'),
 ('P206','S248'):(51693580642,'6c0c6349','device','Remplacement debug via adb uniquement.')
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
