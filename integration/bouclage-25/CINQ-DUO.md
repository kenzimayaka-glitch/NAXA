# LOYABLE et NAXA Services · preuves et réserves du 25 décembre 2026

[Point de départ SIX](SIX.md) · [Fiche LOYABLE](03-loyable.md) · [Fiche Services](04-services.md) · [Candidat Android 9d6bef0a](https://github.com/kenzimayaka-glitch/NAXA/commit/9d6bef0ae0a7e5d93159ac32aee22ac89787f139)

**Décision de livraison 🔴 pour les deux applications.** Les deux clients de recette ont été installés, ouverts et réinstallés sur Android 15. Le binaire réinstallé est identique et le marqueur local a survécu. Aucune mise à niveau depuis une version publiée, aucune signature officielle ni aucun déploiement ne sont attestés ici.

## Ce que les nouvelles preuves établissent

| Source et tâche GitHub Actions Jobly | Résultat vérifié | Portée |
|---|---|---|
| [LOYABLE · Release][lr] | 🟢 Assemblage, paquet et archive vérifiés. APK de 88 782 960 octets. | Hors ligne, sans signature. |
| [LOYABLE · Android 15][la] | 🟢 3/3. QR visible, retiré puis remplacé par relecture. Sept quittances erronées rejetées, reçu partiel accepté. Pour 50 000 FCFA, une page PDF A4 et un PNG dont le QR renvoie à la bonne archive. | Compose et rendu Android. Transport simulé, aucun appel à un opérateur. |
| [Services · Release][sr] | 🟢 Ressources, compilation Kotlin et Java. | L’assemblage signé reste réservé au canal de production. |
| [Services · Android 15][sa] | 🟢 4/4. Charge de 15 000 FCFA réglée en deux fois sans doublon ni avance involontaire sur le mois suivant. Caisse clôturée une fois à 7 500 FCFA, stock final de 1 kg. Conflit de rendez-vous bloqué. Dossiers et remise sur 13 activités et 3 modes. | Les 39 combinaisons sont incluses dans une des quatre méthodes. Écritures Room sur disque, relecture après réouverture et isolation des événements. Pas de preuve de chiffrement, d’interface exhaustive ou de synchronisation hébergée. |

Ces quatre tâches portent sur la même révision Android `9d6bef0ae0a7e5d93159ac32aee22ac89787f139`. Pour chaque APK de recette, le certificat a été comparé au certificat de débogage Gradle du runner et l’empreinte de la copie installée à celle du binaire compilé.

| Fichier contrôlé | Empreinte SHA-256 de l’APK |
|---|---|
| LOYABLE · debug installé | `89d7812766562b82b672007bb9f01ce3d95301fe7d5f51a79c82a97938806e42` |
| LOYABLE · Release non signé | `bdb3a96a5c70d5a9162243baff1bb4dba99d845664148e3d10ef4560394fe596` |
| NAXA Services · debug installé | `a57db4becee39f81127c40c5c86e4f2aec79257349056a7b059ff6dd5d173e60` |

### Preuves complémentaires sur leurs propres révisions

- [Web et PostgreSQL jetable][web] sur `7bf740cf`. Rappel unique à 72 h, aucun à 72 h et une seconde, isolation du destinataire et accusé de lecture. Retrait du QR, réactivation avec un autre code. Deux versements de 20 000 puis 30 000 FCFA, dernier versement rejoué, une quittance partagée entre bailleur et locataire. Caisse et inventaire Services en IndexedDB avec confirmations simulées.
- [Services Web, étape 7][sw] sur `7bf740cf`. Treize profils, 225 événements locaux. L’étape Services a réussi. La tâche globale a échoué sur l’étape LOYABLE, qui a révélé la réutilisation d’une ancienne candidature après republication.
- [LOYABLE, correction et contrôle du modèle N6][n6] sur `a8d5631a`. Après retrait, détail et photo ne sont plus accessibles. La republication ne rend plus les candidatures périmées exploitables. Une nouvelle candidature peut être traitée une seule fois. Le résultat concerne le schéma de qualification jetable, sans migration Supabase.
- [Services, contrôle des origines][cors] sur `cb25b259`. Les cinq passerelles ont répondu aux dix requêtes OPTIONS avec les en-têtes attendus pour l’origine autorisée et une origine tierce. Le contrôle CORS est distinct de la comparaison de la PWA et de l’authentification métier.

## Lecture des registres

🟢 indique une preuve circonscrite à la condition citée. 🟡 signale une couverture partielle ou un justificatif à rattacher à la version livrable. 🔴 signale une dépendance externe ou une décision impérative encore manquante. Une ligne sans nouveau test conserve son constat antérieur. Aucun total de contrôles n’est additionné entre révisions.

### LOYABLE · 12 rubriques

[Plan de clôture et critères de sortie](../FAMILLE-NAXA/docs/loyable/PLAN_CLOTURE_C01_C12_20261224.md)

| Réf. | État | Preuve et condition restante |
|---|---|---|
| C01 | 🟡 Intégration | Le [candidat](https://github.com/kenzimayaka-glitch/NAXA/commit/9d6bef0ae0a7e5d93159ac32aee22ac89787f139) est identifié. Vérifier la version intégrée à main et le retour arrière après décision de fusion. |
| C02 | 🟡 Paiement | [Deux versements et rejeu][web] sur le registre locatif. Restent les états de l’abonnement, le débit autorisé et le rapprochement opérateur. |
| C03 | 🟡 Abonnement et QR | [Seuil, rappel et remplacement du QR][web]. [Relecture Android][la] sans génération implicite. Vérifier livraison, clic et absence de doublon FCM sur appareil habilité. |
| C04 | 🟡 Bail et quittance | [Quittance unique en base isolée][web] et [rendu Android][la]. Comparer les soldes, l’historique et la pièce sur deux clients connectés au même serveur après reconnexion. |
| C05 | 🟡 Annonces | [Retrait, republication et candidatures][n6]. Reste le circuit de modération complet sous deux profils, confidentialité des brouillons et vérification des clients réels. |
| C06 | 🟡 Interventions | [Preuve partagée N6 antérieure](03-loyable.md). Compléter les pièces, l’escalade et le cycle des deux applications sur deux appareils habilités. |
| C07 | 🟡 Interface | [Un panneau Compose][la]. États et destinations par rôle, références de mouvement et retour prédictif à compléter. |
| C08 | 🟡 Accessibilité | Aucune campagne élargie. Langues, thèmes, agrandissement, focus, TalkBack, animations et mesures sur appareils restent à qualifier. |
| C09 | 🔴 Restauration | Les [acquis isolés](03-loyable.md) restent attachés à leur version. Il manque le compte Google de recette et la restauration sur installation vierge après coupure. |
| C10 | 🟡 Accès | [Refus d’un autre appareil][web]. Éprouver délégation, révocation en session, reconnexion et purge des caches entre deux organisations. |
| C11 | 🟡 Parité | [Web][web] et [Android][la] couvrent des cas voisins sur des révisions distinctes. Vérifier les trois clients sur un jeu commun et la version PWA effectivement servie. |
| C12 | 🔴 Livraison | [Assemblage][lr] et [réinstallation debug][la] réussis. [Coffre Jobly][ls] incomplet. Vérifier signature permanente, Firebase, liens Android et mise à jour physique du binaire officiel. |

### NAXA Services · 37 critères actifs

[Registre antérieur](registre-04.tsv) · [Six retraits exclus du décompte](registre-04-retraits.tsv). Les 39 combinaisons locales du critère B4-01 et les 37 critères actifs sont deux ensembles différents.

| Réf. | État | Preuve et condition restante |
|---|---|---|
| B1-01 | 🟡 Droits | [Isolation du site et de la file par membre et appareil][sa]. Compléter les dix rôles, postes et relations hiérarchiques. |
| B1-02 | 🟡 Planning | [Conflit de réservation][sa]. Le planning du personnel, les congés et les remplacements restent distincts. |
| B1-03 | 🟡 Cache chiffré | [Réouverture Room][sa]. Garder la preuve historique du chiffrement séparée. Vérifier le redémarrage avec le stockage chiffré du candidat. |
| B1-04 | 🟡 Hors ligne | [Événements cloisonnés après réouverture][sa]. Restent la durée prolongée et la révocation effective pendant la coupure. |
| B1-05 | 🟡 Pointage | Conserver les essais antérieurs. Vérifier l’application des règles GPS et selfie par rôle, poste et site. |
| B1-06 | 🔴 Nettoyage | Observer la purge programmée des pièces temporaires sur l’hébergement autorisé. |
| B1-07 | 🔴 Capteurs | Vérifier les autorisations et refus avec caméra et capteurs physiques. |
| B2-01 | 🟡 Agenda | [Réservation concurrente, confirmation et fin][sa]. Récurrences, invitations et rappels à rattacher. |
| B2-02 | 🟡 Échanges | Pas de nouvel essai des messages, réactions et opérations de modération. |
| B2-05 | 🟡 Reprise de l’agenda | [Rendez-vous relu puis terminé une seule fois][sa]. Vérifier la convergence après retour du réseau avec le serveur et le second appareil. |
| B3-01 | 🟡 Fonctions retirées | Les six retraits sont conservés. L’absence de leurs points d’entrée dans tous les clients reste à vérifier sur le candidat de livraison. |
| B3-06 | 🟡 Bilan historique | Justificatif daté et cloisonné à relier à la version livrable. |
| B3-07 | 🟡 Bilan complet | Restent les périodes multiples, l’archivage, la notification et les questions vocales. |
| B3-08 | 🔴 Bilan local | Tester les bilans accessibles au profil habilité avant et après coupure. La relecture de la caisse ne couvre pas les bilans. |
| B4-01 | 🟡 Dossiers et remise | 🟢 [39/39 configurations Room][sa], du dépôt à la remise ou à la clôture, avec relecture des versions. [Treize profils Web][sw] sur un autre banc. Les interactions d’écran et la synchronisation hébergée restent à prouver. |
| B4-02 | 🟡 Moteur financier | [Caisse, dépenses, acompte et charges][sa]. Vérifier séparément la confidentialité des rémunérations et les calculs de paie. |
| B4-03 | 🟡 Commissions | Conserver les acquis de paramétrage. L’activation facultative et le défaut désactivé demandent une preuve sur le candidat. |
| B4-04 | 🟡 Raccordement | [Acompte pressing rattaché à une caisse et vente reliée au stock][sa]. Reste l’affectation automatique prestation, exécutant et paiement. |
| B4-05 | 🟡 Parité | [Web et IndexedDB][web], [Android et Room][sa]. Comparer les rôles et le même dossier sur deux appareils et la PWA. |
| B4-06 | 🔴 Impression | Imprimante et export matériel à qualifier. |
| B4-07 | 🔴 Fiscalité | Contrôler la conformité SYSCOHADA, la paie et les commissions avec le référent habilité. |
| B5-01 | 🟡 Sources Edge | [Les cinq passerelles répondent][cors]. Vérifier séparément la révision effectivement déployée de chacune. |
| B5-02 | 🔴 Authentification cible | Tester le premier promoteur et la session métier sur les comptes habilités. |
| B5-03 | 🔴 Abonnement | Le rapprochement avec Orange Money et MTN MoMo exige une transaction autorisée. |
| B5-04 | 🔴 FCM | Réception et révocation à constater sur un appareil inscrit. |
| B5-05 | 🔴 Services externes | Matériel de sécurité, WhatsApp et assistance avec partage d’écran à exercer en conditions autorisées. |
| B5-06 | 🟡 Sauvegarde | Rattacher au candidat une restauration d’archive chiffrée isolée. La réouverture d’une base existante ne couvre pas ce scénario. |
| B5-07 | 🔴 Restauration hébergée | Serveur et stockage de test requis pour une restauration complète. |
| B5-08 | 🟡 PWA et passerelles | 🟢 [10/10 contrôles CORS][cors]. 🟢 [PWA construite depuis 9d6bef0a][pwa]. 🔴 Sur famille-naxa.pages.dev, le manifeste est identique, mais index.html et sw.js diffèrent. Aucun déploiement effectué. |
| B5-09 | 🔴 Promotions | Vérifier la roue et le parrainage dans le service en exploitation. |
| B6-01 | 🟡 Traductions | La matrice d’interactions FR, EN et fulfulde reste partielle. |
| B6-02 | 🔴 Consentement | Textes juridiques fulfulde et recueil versionné à faire valider. |
| B6-03 | 🟡 Accessibilité | Contrôler sur les trois clients la navigation, la lecture, l’agrandissement et les formats d’écran. |
| B6-04 | 🟡 Audit final | [Cloisonnement et contrôles de concurrence][sa]. Restent les mesures de performance et la confrontation exhaustive au cahier des charges. |
| B6-05 | 🟡 APK de recette | [Installation et scénarios hors ligne][sa]. Vérifier le binaire connecté et la recette propriétaire. |
| B6-06 | 🔴 Certificat | [Référence interne refusée par Jobly][ss]. Une référence de production indépendante et le coffre correspondant restent indispensables. |
| B6-07 | 🔴 Diffusion | [Compilation Release][sr] réussie. Attendre le contrôle du binaire signé, son installation et l’autorisation de distribution. |

### Identités de signature

[Références documentées](six-origines.json). Pour LOYABLE, la référence du propriétaire est connue. Le contrôle de disponibilité des quatre paramètres de signature sur Jobly a échoué. Pour NAXA Services, la référence Jobly correspondait au certificat interne du 20 décembre, exclu. Celle du 11 décembre, signalée exposée, est également exclue. La présence d’un fichier de coffre ne suffit pas à autoriser le certificat qu’il contient. Ces deux constats concernent le contrôle Jobly du [25 décembre](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790005930).

[lr]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790230679/job/160109638700
[sr]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790230679/job/160109638971
[la]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790230795/job/160109638695
[sa]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790230795/job/160109638634
[web]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51788137579/job/160102964925
[sw]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51788741139/job/160104907966#step:7:1
[n6]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51788945053/job/160105550245
[cors]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51791205946/job/160112754004
[pwa]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51791251115/job/160112900421
[ls]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790005930/job/160108922589
[ss]: https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790005930/job/160108922777
