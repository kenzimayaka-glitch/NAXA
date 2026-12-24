"""Audit hors navigateur. Arguments : preuves QR extraites, CSV de sortie."""
from pathlib import Path
import csv,json,sys
from PIL import Image,ImageChops
folder=Path(sys.argv[1])
records=json.loads((folder/'recovery.json').read_text())
assert len(records)==6 and {x['label'] for x in records}=={'chef','table','grillades','salade','snack','boissons'}
def picture(label,pose):
    return Image.open(folder/f'{label}-{pose}.png').convert('RGB')
with Path(sys.argv[2]).open('w',newline='') as stream:
    out=csv.writer(stream)
    out.writerow(['Univers','Pose','Pixels différents','Retour exact','Largeur minimale CSS','Hauteur minimale CSS','Commandes'])
    for record in records:
        name=record['label']
        controls=record['controls']
        assert len(controls)>=4 and len(set(x['name'] for x in controls))==len(controls)
        assert (folder/f'{name}-accessibility.txt').stat().st_size>0
        base=picture(name,'recovered')
        for key in record['poses'] or ['']:
            changed=''
            if key:
                target=picture(name,key)
                back=picture(name,key+'-back')
                assert target.size==base.size==back.size
                assert ImageChops.difference(base,back).getbbox() is None
                changed=sum(a!=b for a,b in zip(base.getdata(),target.getdata()))
                assert changed>100,name
            out.writerow([name,key,changed,'oui' if key else '',min(x['width'] for x in controls),min(x['height'] for x in controls),' | '.join(x['name'] for x in controls)])
