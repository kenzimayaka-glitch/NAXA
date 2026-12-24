# Agricolte Android — reprise du 21 décembre 2026

Base `6a3e05c7` : [navigation à 200 %, verte](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50765972993). Cette passe localise les libellés d’accessibilité des onglets du bas et du rail, sans modifier les routes ni les données. Rejeu du français et ajout d'un cas anglais sur émulateur. Aucun test physique ni fonction scientifique modifiée.

## Preuve terminale

Candidat d’application `4b5912de68c1d38e450f9973d75401c7ca67a6dd` : [recette Android 50769621060](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50769621060) réussie. 2/2 sur l’émulateur à 200 % : chemin FR inchangé, libellés anglais et navigation testés. Ne constitue pas une qualification physique ou TalkBack vocale.

## Passe reprise locale suivante

Candidat `a1a5cea81c03125433c1af1a11c033495745358f` : [recette 50771641428](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50771641428) terminée et verte, 2 tests JVM et 2 Android instrumentés, aucun ignoré. Cas : lecture du fichier local dont un fournisseur retourne momentanément zéro octet, conservation des octets utiles et rejet intrinsèque au-delà de 8 500 000 octets ; non-régression de la navigation FR/EN à 200 %. Aucun test sur un fournisseur réel du téléphone ; pas de changement d’observations ou de données scientifiques.


### Reprise Android — nouvelle campagne

Candidat `4229e0f799a35dac0db5d21052d263080f5db19b`. [Campagne dédiée](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50777020999) lancée ; verdict en attente au premier relevé.

Sauvegarde locale : un seul sélecteur Android à la fois, état de sélection conservé lors de la recréation de l’activité, résultat ignoré si l’écran est devenu indisponible. Campagne étendue aux trois recettes Room (refus d’écrasement, réouverture, 100 événements synthétiques et conflit de révision), soit cinq tests instrumentés et deux JVM ciblés attendus. Rotation pendant le sélecteur et différents fournisseurs OEM non mesurés par ces recettes.

**Verdict terminal : réussite**, [journal du job 156693602056](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50777020999/job/156693602056). 5/5 tests Android ciblés et 2/2 tests JVM ciblés, aucun saut d’après les contrôles XML obligatoires du workflow. Réserves hors de cette recette maintenues.

## Bulk 1 — Accès Android

Bulk 1 : recette JVM de l’espace organisation local, données et noms génériques ; retrait/restauration des membres bornés au site et à la version actuelle. Aucun changement de contrat IAM ni travail sur domaine biologique. La campagne conserve les recettes Android existantes.

**Verdict terminal sur `ca2dcab0`** : [recette 50784242006 réussie](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784242006). 5/5 JVM (3 organisation, 2 backup) et 5/5 Android (navigation/Room). La nouvelle preuve de gestion des membres est JVM, sans IAM hébergé.
