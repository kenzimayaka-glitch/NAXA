import csv,json,pathlib,sys
out=pathlib.Path(sys.argv[1] if len(sys.argv)>1 else '.')
def load(name):
 return {r["key"]:r for r in json.loads((out/name).read_text())}
cases=load('cases.json')
live=load('qr-live.json')
keys=dict(zip(['Atelier du chef','Snack Builder','Grill Builder','Salad Builder','Comptoir','Table virtuelle'],['chef','snack','grill','salad','bar','table']))
evidence={
'Catalogue vers fiche':('options','Ouverture du studio intégré depuis la ligne article'),
'Variante':('options','Standard puis Grande, 1 000 puis 1 200 FCFA'),
'Choix interdit':('options','Validation bloquée sans variante obligatoire'),
'Indisponibilité':('unavailable options','Article indisponible à zéro et option épuisée désactivés'),
'Ajout ingrédient':('options','Supplément sélectionné, passage à 1 300 FCFA'),
'Retrait facultatif':('M1','Retour à 1 200 FCFA et supplément absent des choix envoyés'),
'Validation des choix':('M1','Une ligne, une unité, seule la variante Grande transmise'),
'Vue de dessus':('scene','Vue du dessus différente puis perspective restaurée'),
'Vue éclatée':('scene','Rendu WebGL différent après éclatement'),
'Réassemblage':('scene','Retour au rendu initial à pixels identiques'),
'Retour vers la scène':('scene','Volume WebGL après modification ou ouverture de la table depuis le panier'),
'Commande collaborative':('M1 M2 M3','Envoi dans chacun des trois modes'),
'Addition commune':('M1','Addition commune affichée après envoi'),
'Addition individuelle':('M2','Addition individuelle affichée après envoi'),
'Organisateur':('M3','Commande pour tous et règlement par l’organisateur affiché'),
'Partenaire GrillaD':('partner','Accès absent dans le restaurant testé'),
'Quantité':('quantity-price','Passage de 1 à 2 portions'),
'Actualisation du prix':('quantity-price','Total de 1 000 à 2 000 FCFA'),
'Panier':('basket','Article retrouvé dans le détail du panier'),
'Édition du panier':('edit','Modification à une unité, total de 1 000 FCFA'),
'Passage en classique':('classic','Quantité et montant conservés en classique'),
'Envoi idempotent':('replay','Même identifiant après rejeu et stock de 4 à 3'),
'Poste de préparation':('routing','Poste relu sur la commande'),
'Paiement mixte':('mixed','Espèces 400 et MoMo 600, somme enregistrée 1 000 FCFA'),
'Confirmation serveur':('confirmed','Reçu accessible et paiement de 1 000 FCFA confirmé par la base isolée')}
from PIL import Image,ImageChops
bills=list(csv.reader(open(out/'qr-bills.csv')))
assert len(bills)==6 and {r[0] for r in bills}==set(keys.values())
for k in keys.values():
 assert next(r[2:] for r in bills if r[0]==k)==[live[k]['post'],'M1 M2 M3']
 a,b,c=[Image.open(out/(k+'-'+p+'.png')).convert('RGB') for p in ['built','changed','returned']]
 assert ImageChops.difference(a,b).getbbox() and not ImageChops.difference(a,c).getbbox()
 for mode in ('M1','M2','M3'): Image.open(out/(k+'-'+mode+'.png')).verify()
rows=[]
for u,ctx,action,_,old,*rest in list(csv.reader(open(out/'recettes-ui.csv')))[1:]:
 if old:continue
 k=keys[u]
 tag,note=evidence[action]
 edge=tag in 'quantity-price basket edit classic replay routing mixed confirmed'.split()
 if tag=='partner' and k=='snack':note='Lien temporaire après consentement explicite, sans ouverture externe'
 if tag=='routing':note+=' · '+live[k]['post']
 passed=set(tag.split())<=set(live[k]['checks'] if edge else cases[k]['steps'])
 more={'Catalogue vers fiche':'studio','Variante':'variant','Retrait facultatif':'selection','Indisponibilité':'blocked','Choix interdit':'blocked','Validation des choix':'selection','Ajout ingrédient':'extra'}.get(action)
 if more:
  passed=passed and more in live[k]['checks']
  tag+=' + '+more
  note+=' · formule serveur 500 FCFA, variante +200, option +100 retirée, total 700'
 bill=action in ['Addition commune','Addition individuelle','Organisateur','Commande collaborative']
 rows.append([u,ctx,action,note,'Edge et PostgreSQL isolés' if edge else 'Interface et formule Edge isolée' if more else 'Interface simulée et RPC SQL séparées' if bill else 'Interface avec réponses simulées','qr-live.json' if edge else 'cases.json + qr-live.json' if more else 'cases.json + qr-bills.csv' if bill else 'cases.json',k,tag,'Réussi dans ce périmètre' if passed else 'Ouvert'])
assert len(rows)==len(set((r[0],r[2]) for r in rows))==125
assert all(r[-1]!='Ouvert' for r in rows)
with open(out/'fermeture-125.csv','w') as f:
 w=csv.writer(f);w.writerow(['Univers','Contexte','Critère','Contrôle','Environnement','Trace','Scène','Étape','Résultat']);w.writerows(rows)
from collections import Counter
print(Counter((r[4],r[-1]) for r in rows))
