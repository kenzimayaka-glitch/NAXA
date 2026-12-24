# Livraison NAXA+ : contrat de confirmation manuelle à distance

## Constat vérifié sur Supabase Replay-2

Le 20 décembre 2026, exécution transactionnelle avec rollback du candidat canonique
[`cc982587`](https://github.com/audreymendomo23-netizen/NAXA/commit/cc98258764ec2d68bab4807994cff90e15aa5af9)
et des quatre couches SQL de qualification, sur les identités synthétiques existantes.
Une déclaration fictive a été créée après approbation. Le gestionnaire destinataire
était bien reconnu ; `confirm_manual` a renvoyé SQLSTATE `22023` (Action indisponible).
La relecture de l'état était identique, sans reçu ni changement financier. La même
transaction a vérifié le refus d'une preuve payeur de montant différent, la mise en
file des deux preuves fictives et le refus du rapprochement avant commit.
Résultat : `NEW_CANONICAL_AND_MANUAL_REFUSAL_PASS`, SQLSTATE `00000`.
Aucun appel à un opérateur, SMS réel, débit ou changement de production.

La table canonique `naxa_delivery_payment_confirmations` requiert aujourd'hui
`merchant_evidence_id` lié à l'intake, `payer_sms_sha256` et `merchant_sms_sha256`.
Les empreintes doivent être distinctes ; le reçu, le dossier, l'intention, le record
et la preuve commerçant restent uniques. Un clic Receveur, un reçu présenté par le
payeur ou des empreintes artificielles ne doivent pas satisfaire ces contraintes.

## Décision d'architecture à implémenter avant activation

- Un seul reçu et une seule décision financière par commande. Étendre la ligne
  canonique à deux provenances mutuellement exclusives : `dual_operator_proof`
  (garde actuelle intacte) et `receiver_verified_credit` (clé étrangère vers
  une preuve manuelle conservée à part). Ne pas créer un autre registre de reçus.
- Le serveur identifie le receveur et vérifie le périmètre actif du site ainsi
  qu'une autorisation explicite de confirmer un encaissement à distance.
  Le rôle Stock qui accepte la commande ne reçoit pas implicitement ce droit.
  Ne pas accepter d'identité, de droit ni d'état final transmis par le client.
- La preuve manuelle décrit un crédit réellement constaté côté marchand
  (méthode, référence opérateur, montant/date, compte destinataire, attribution au
  receveur, provenance et trace privée). Un justificatif fourni par le payeur est
  informatif, jamais suffisant. Si aucune preuve indépendante n'est disponible,
  l'écran indique « Paiement à vérifier » ; ne pas demander un deuxième paiement.
- La commande, l'intention, le ticket, le canal et le compte bénéficiaire figé
  doivent concorder. Valider sous verrou canonique référence puis commande,
  contre le rapprochement automatique concurrent. Rejouer sans nouvel écrit si
  c'est la même décision ; refuser une référence réutilisée ou contradictoire.
- Le reçu signifie « règlement constaté ». Seule l'opération de caisse existante
  peut déclarer la vente intégrée à la caisse ou le stock décrémenté. Le chemin
  espèces existant reste inchangé pour les commandes où il est autorisé. Le
  pilote numérique ne doit ni convertir un paiement espèces, ni le désactiver
  hors de son périmètre.

## Critères de recette

Receveur habilité + preuve créditeur vérifiée → reçu canonique unique, lisible
par le bon client sur Web et Android. Receveur d'un autre site, payeur, rôle
Stock seul, justificatif payeur seul, dépôt incomplet, mauvais ticket, compte
modifié, somme ou référence différente, réclamation active → refus sans effet.
Vérifier le conflit manuel/automatique dans de vraies transactions distinctes,
l'idempotence et le maintien de l'encaissement espèces et de la caisse physique.
La qualification de refus ci-dessus n'est pas une activation ni une preuve du
parcours manuel positif.
