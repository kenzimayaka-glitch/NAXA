"""Contrôler l’artefact zipple-dining-photo-pack et ses liens avec les modèles.
Depuis la racine du dépôt, fournir le répertoire extrait et le CSV de sortie.
L’association est une comparaison de libellés, jamais une validation de produit.
"""
from pathlib import Path
import csv
import hashlib
import json
import struct
import sys
import unicodedata


def normalise(name):
    return ''.join(c for c in unicodedata.normalize('NFD', name.casefold())
                   if unicodedata.category(c) != 'Mn').strip()


def dimensions(data):
    if data[:4] != b'RIFF' or data[8:12] != b'WEBP':
        raise ValueError("Format différent de WebP")
    if data[12:16] == b'VP8 ' and data[23:26] == b'\x9d\x01\x2a':
        return tuple(i & 16383 for i in struct.unpack_from('<HH', data, 26))
    if data[12:16] == b'VP8X':
        return tuple(1+int.from_bytes(data[i:i+3],'little') for i in (24,27))
    if data[12:16] == b'VP8L' and data[20] == 47:
        bits, = struct.unpack_from('<I',data,21)
        return 1+(bits&16383), 1+((bits>>14)&16383)
    raise ValueError("Dimensions non reconnues")


def check(folder):
    with Path('docs/apps/zipple/immersion/ressources.csv').open() as file:
        approved = {r['id']:r for r in csv.DictReader(file)}
    models = json.loads(Path('apps/android/zipple/src/main/assets/dining/models.json').read_text())
    aliases = models['catalog']
    keys = {r['key']:r['sha256'] for r in models['assets']}
    rows = json.loads((folder/'index.json').read_text())['references']
    if len(rows) != len(approved) or {r['id'] for r in rows} != set(approved):
        raise ValueError("Références manquantes, ajoutées ou dupliquées")
    photos = {}
    for r in rows:
        ref = approved[r['id']]
        data = (folder/Path(r['path']).name).read_bytes()
        if (hashlib.sha256(data).hexdigest() != r['sha256'] or len(data)!=r['bytes']
                or [r['author'],r['license'],r['source'],r['sha256']] !=
                [ref['auteur'],ref['licence'],ref['origine'],ref['empreinte déclarée']]):
            raise ValueError(r['id'])
        w,h = dimensions(data)
        if min(w,h) <= 0:
            raise ValueError(r['id'])
        for alias in r['aliases']:
            name = normalise(alias)
            if not name or name in photos:
                raise ValueError(f"Libellé ambigu {alias}")
            photos[name] = [alias,r['id'],w,h,r['source'],r['author'],r['license'],r['sha256']]
    for name in sorted(set(aliases)|set(photos)):
        k = aliases.get(name,'')
        yield [*photos.get(name,[name]+['']*7),k,keys.get(k,''),'Non établie']


if __name__=='__main__':
    rows = list(check(Path(sys.argv[1])))
    with Path(sys.argv[2]).open('w',newline='') as target:
        writer = csv.writer(target)
        writer.writerow(['Libellé','Photo illustrative','Largeur','Hauteur','Source','Auteur',
                         'Licence','Empreinte photo','Illustration 3D Android','Empreinte 3D',
                         'Fidélité à la portion commercialisée'])
        writer.writerows(rows)
    print(len(rows),'libellés,',len({x[1] for x in rows if x[1]}),'photos,',
          len({x[8] for x in rows if x[8]}),'modèles')
