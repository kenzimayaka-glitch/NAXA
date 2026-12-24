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
with open('couverture.tsv','w',encoding='utf-8') as f:
    w=csv.writer(f,delimiter='\t')
    w.writerow(['Parcours','Objectif','Interface','Écran','Preuve UI attendue','Qualification'])
    for p,s in sorted(edges):
        w.writerow([p,paths[p]['parcours'],s,screens[s]['libelle'],screens[s]['preuve_action'],'À qualifier sur le candidat'])
print(len(paths),'parcours,',len(screens),'interfaces,',len(edges),'liaisons. Contrôle structurel uniquement.')
