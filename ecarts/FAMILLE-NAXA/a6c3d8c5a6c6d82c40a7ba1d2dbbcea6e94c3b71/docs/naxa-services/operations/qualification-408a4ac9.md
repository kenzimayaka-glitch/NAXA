# NAXA Services — continuité du 20 décembre 2026

La livraison commerciale reste en attente. Les résultats concernent deux révisions et ne peuvent pas être additionnés pour valider la matrice.

## Android et livraison

- 39ed11477b2fcc6d26f492efccae8743de87f71f ajoute la lecture visuelle des archives et l’export CSV Android par le sélecteur système. Les options de recette relatives aux commissions et aux réunions sont alignées sur la version commerciale.
- [Redémarrage hors ligne](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50581951317/job/156076855255) réussi sur émulateur. Le même travail est retrouvé après redémarrage, la notification est présente et le prochain rappel est programmé. Le journal chiffré est préservé et le rejeu ancien refusé.
- [Signature interne](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50581951342) réussie. Empreinte du certificat bf191f3afa01f42c1872ce14c8444424d59b0addecf3eac7877a002d4f16b82d. Ne pas distribuer cet APK. Le contrôle du déclenchement explicite a échoué sur ce commit. Le déclencheur ponctuel a été retiré.
- 408a4ac9b5011f321f2df3ffdb28ce19c94e0c23 modifie uniquement le workflow de signature. [13 contrôles réussis sur 13](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50582085771). Le test de déclenchement est inchangé. La signature par tag ou lancement explicite reste à effectuer sur la révision qualifiée.

## Recettes hébergées

- 106 tables publiques ns_ et 114 lignes comparées après chiffrement AES-256, déchiffrement et reconstitution dans des tables temporaires sur la source. Les 106 tables sources ont RLS et refusent SELECT anonyme. Transaction annulée. La restauration complète des politiques et contraintes sur projet indépendant reste ouverte.
- Transfert chiffré d’un jeu synthétique vers naxa-ci-replay-2. Relations organisation, membre, site, compte et périmètre contrôlées. Octets du PNG synthétique restaurés depuis la cible puis réécrits dans le bucket privé source après retrait. Lecture authentifiée identique, refus sans session et suppression du fichier vérifiés. Aucun fichier client transféré. La cible temporaire stockait les octets en base, pas dans un bucket indépendant.
- Promoteur synthétique. Rotation du mot de passe réussie, ancien mot de passe refusé, nouveau accepté. La rotation seule a laissé la session courante active. Après révocation explicite, accès et renouvellement refusés. Déconnexion vérifiée. Compte NS Recette restauration suspendu, zéro appareil actif au dernier contrôle, suppression non confirmée.

## Reprise

Conserver les réserves de la [matrice](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50581951331). Vérifier notamment les restrictions locales par poste, les conflits entre appareils, les exports en situation réelle, les parcours accessibles au-delà de la connexion, les traductions indirectes et la restauration intégrale dans un environnement indépendant. Aucune validation physique ou professionnelle déduite des résultats automatisés.
