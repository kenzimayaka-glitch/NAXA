# NAXA+ · Catalogue visuel et gardes

## Mise à jour du 24 décembre · Photos, langues et parité

Les règles de cette section précisent les contrôles de la première passe. L’accueil, les suggestions, la recherche et les résultats Web/PWA, le carrousel et le détail Android peuvent montrer une photo d’exemple en l’absence de photo locale vérifiée. Une photo de référence n’est pas une preuve du dosage, du conditionnement, du prix ou du stock local. Une autre forme ou un autre dosage ne doivent jamais hériter de la photo par rapprochement approximatif. La fiche présente le crédit et le lien de licence. Les titres de produits et contenus saisis par les professionnels sont conservés.

### Registre des photographies

Les fichiers example_N.jpg sont des vignettes de 500 pixels récupérées par l’API MediaWiki le 24 décembre. Aucun recadrage ni ajout graphique. La fiche d’origine est accessible depuis chaque titre. Les deux applications utilisent les mêmes octets. Les empreintes SHA-256 des vignettes sont dans [le registre web](../../src/lib/catalogue/medicineExamples.ts). Les licences des fichiers restent distinctes du code de l’application. Les marques figurant sur les photos n’impliquent aucune affiliation. Le statut de domaine public concerne le cliché.

| Nom du catalogue | Fichier et fiche d’origine | Crédit | Licence ou statut |
| --- | --- | --- | --- |
| Paracétamol | [example_0.jpg](https://commons.wikimedia.org/wiki/File:Panadol_500_mg.jpg) | JIP | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0) |
| Coartem | [example_1.jpg](https://commons.wikimedia.org/wiki/File:M%C3%A9dicament%CC%A0_coartem_contre_paludisme_%28Malaria%29_01.jpg) | Adoscam | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0) |
| Ibuprofène | [example_2.jpg](https://commons.wikimedia.org/wiki/File:Amneal_Pharmaceuticals_ibuprofen_tablets.jpg) | Mx. Granger | [CC0](https://creativecommons.org/publicdomain/zero/1.0/deed.en) |
| Métronidazole | [example_3.jpg](https://commons.wikimedia.org/wiki/File:Metronidazole_500mg_Antibiotic_Pills_%28K_11%29_%2855006373575%29.jpg) | Tony Webster | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0) |
| Cétirizine | [example_4.jpg](https://commons.wikimedia.org/wiki/File:Cetirizin.jpg) | Telaneo | [CC0](https://creativecommons.org/publicdomain/zero/1.0/deed.en) |
| Oméprazole | [example_5.jpg](https://commons.wikimedia.org/wiki/File:Omeprazol.jpg) | Usoracional | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0) |
| Ciprofloxacine | [example_6.jpg](https://commons.wikimedia.org/wiki/File:Ciprofloxacin.jpg) | Shorelander~commonswiki | [CC BY 2.5](https://creativecommons.org/licenses/by/2.5) |
| Diclofénac | [example_7.jpg](https://commons.wikimedia.org/wiki/File:Voltaren_tablets.jpg) | Editor182 | [Public domain](https://creativecommons.org/publicdomain/mark/1.0/) |
| Azithromycine | [example_8.jpg](https://commons.wikimedia.org/wiki/File:Zithromax_%28Azithromycin%29_tablets.jpg) | Anonymous1941 | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0) |
| Amoxicilline + acide clavulanique | [example_9.jpg](https://commons.wikimedia.org/wiki/File:Augmentin_Amoxicilline-acide_clavulanique_875mg-125mg.JPG) | Bree | [CC0](https://creativecommons.org/publicdomain/zero/1.0/deed.en) |

Les dix produits locaux contrôlés ont un dosage et une forme à confirmer et aucun code-barres. Le script de publication des photos d'emballage reste strictement séparé des exemples. Aucun enregistrement du catalogue partenaire n'a été modifié.

### Gardes et fonctionnement hors ligne

Les écrans publics consomment la même route /api/pharmacies/gardes. Les crédits des annuaires ne figurent plus sur les cartes. La réponse conserve la provenance et les dates. Il n'y a pas de badge officiel. Le [ministère](https://minsante.cm/site/index.php?q=fr) oriente vers l’Annuaire médical. Son site n’a pas répondu pendant ce contrôle. Le flux MboaPHARMA est distinct. La présence dans le planning n’est pas une confirmation d'ouverture. Pour ce flux, le cache en mémoire d'une instance dure cinq minutes. En cas d'erreur réseau il reste utilisable pendant quinze minutes au maximum depuis la lecture, tant que la date et les horaires restent valides. Une nouvelle réponse vide remplace l'ancienne. Les horaires précis non fournis ne sont pas déduits.

Le schéma distant consulté ne contient pas encore les quatre champs de période et de vérification. Le flux daté fonctionne indépendamment de la migration en recette. Vérifier les droits de réutilisation et l'accès depuis le serveur avant publication. Le test de secours hors ligne vérifie le retour à la page demandée en trois langues sans suppression des caches.

### Contrôles de parité

Exécuter `node scripts/test-naxa-surface-parity.cjs` à la racine. Le contrôle recense les 172 pages, leur inclusion dans la portée de la PWA et l’existence des sources Android associées. Il compare les 455 libellés communs, les images, les crédits et le comportement du secours hors ligne. Les tests de structure ne certifient pas le résultat transactionnel, la parité des rôles ou l’exhaustivité linguistique. Le [registre historique](../ANDROID_PARITE_20261212.md) identifie les sources par parcours. Les textes dynamiques, messages métier et modules non migrés doivent être revus en contexte, sans traduction automatique des données de santé.

## Dépendances de livraison

- Livrer les routes Web avec le client Android. Le client de recette n'est pas un déploiement du Worker.
- Le planning partenaire attend les périodes définies dans la migration 20261224090000. En cas d’absence du schéma, le planning daté de MboaPHARMA peut s'afficher séparément. En l'absence des deux sources, signaler l'indisponibilité et réessayer.
- Le lecteur du planning accepte le jour courant à Douala, rejette les dates invalides et les créneaux terminés. Une période sans horaire est interprétée en jours locaux, fin exclue. Elle ne prouve pas une ouverture à toute heure. Indiquer la source et demander de téléphoner avant déplacement. Le format HTML et les villes disponibles dépendent de l'éditeur. Confirmer les conditions de redistribution avant commercialisation.
- Le 24 décembre, lecture de la page publique du jour avec 16 fiches de Douala et 16 de Yaoundé, avec numéro pour chacune. Ce résultat ponctuel ne constitue pas une couverture nationale. Aucune copie permanente du planning ou des numéros dans Git.
- Les langues de l'interface client sont le français, l'anglais et l'arabe. Le sélecteur commande le sens de lecture. Les textes saisis par les professionnels, noms de médicaments et notices restent dans leur langue source. La traduction des modules métier historiques n'est pas exhaustive.
- Les vignettes de découverte sont des illustrations de catégorie. Ne pas les utiliser comme preuve du produit, du prestataire, du prix ou de la disponibilité. Les boutons ouvrent les données du catalogue consulté. En l'absence d'offre, aucun prix ni réservation n'est créé.

## Images d'un médicament

Les dix fiches du catalogue local n'avaient aucune photo vérifiée au diagnostic. Des noms proches dans des catalogues étrangers peuvent correspondre à un autre fabricant. La référence exacte doit être photographiée sans donnée personnelle, sur l'emballage réel, puis vérifiée par l'équipe habilitée avec les droits de publication.

Utiliser un manifeste local privé. Chaque ligne contient les valeurs inchangées de la référence locale, le nom du fichier dans le même répertoire, l'empreinte SHA-256 du fichier examiné, la source HTTPS, le justificatif de licence ou d'autorisation et le responsable de la vérification. Les confirmations ne doivent passer à vrai qu'après contrôle effectif.

```json
{
  "project": "projet-de-recette.supabase.co",
  "items": [{
    "id": "UUID", "nom": "Nom exact", "dosage": "Dosage exact", "forme": "Forme exacte",
    "code_barre": null, "file": "boite.jpg", "sha256": "empreinte",
    "source": "https://example.org/justificatif", "licence": "Autorisation documentée",
    "reviewer": "Responsable", "rightsConfirmed": false, "presentationConfirmed": false
  }]
}
```

Exécuter `node scripts/catalogue-photos.cjs manifeste.json` avec NEXT_PUBLIC_SUPABASE_URL et NEXT_PUBLIC_SUPABASE_ANON_KEY pour contrôler sans écrire. Le traitement requiert sharp et le client Supabase. Seul un opérateur habilité peut lancer la même commande avec --publish et SUPABASE_SECRET_KEY sur le serveur. Ne jamais stocker de secret dans le manifeste. Le script refuse les doublons, les fichiers modifiés, les présentations imprécises et les remplacements. En cas d'erreur de mise à jour, contrôler le fichier déposé dans le stockage avant toute reprise. Aucune autorisation d'écriture client supplémentaire.

## Contrôles reproductibles

- `node scripts/test-published-duty.cjs` vérifie les limites temporelles et le mode dégradé de la route. Le chemin facultatif vers une capture HTML du jour permet de vérifier le format actuel du flux.
- `node scripts/test-catalogue-photos.cjs` contrôle les refus et le décodage d'une image d'essai sans publication.
- `node scripts/test-catalogue-medicaments.cjs` et `node scripts/test-marketplace-naxa.cjs` vérifient notamment la provenance, les variantes et le stock.
- Sur appareils physiques, contrôler le défilement de gauche à droite, l'arrêt par interaction, les langues, la navigation vers les offres, l'appel sans émission automatique et les transitions de garde. Aucun débit ni appel automatique.

## Sources des photographies d'illustration

Les fichiers photo_N.jpg des deux clients utilisent les mêmes sources Unsplash. Les appareils utilisent les photographies du répertoire public/images/suivi-dispositifs existant.

- [photo_1.jpg](https://images.unsplash.com/photo-1579165466741-7f35e4755660?w=480&h=340&fit=crop&q=80)

- [photo_2.jpg](https://images.unsplash.com/photo-1579154204601-01588f351e67?w=480&h=340&fit=crop&q=80)

- [photo_3.jpg](https://images.unsplash.com/photo-1576091160399-112ba8d25d1d?w=480&h=340&fit=crop&q=80)

- [photo_5.jpg](https://images.unsplash.com/photo-1556228720-195a672e8a03?w=480&h=340&fit=crop&q=80)

- [photo_6.jpg](https://images.unsplash.com/photo-1608248543803-ba4f8c70ae0b?w=480&h=340&fit=crop&q=80)

- [photo_7.jpg](https://images.unsplash.com/photo-1555252333-9f8e92e65df9?w=480&h=340&fit=crop&q=80)

- [photo_8.jpg](https://images.unsplash.com/photo-1519689680058-324335c77eba?w=480&h=340&fit=crop&q=80)

- [photo_9.jpg](https://images.unsplash.com/photo-1584515933487-779824d29309?w=480&h=340&fit=crop&q=80)

- [photo_13.jpg](https://images.unsplash.com/photo-1584308666744-24d5c474f2ae?w=480&h=340&fit=crop&q=80)

- [photo_16.jpg](https://images.unsplash.com/photo-1587854692152-cbe660dbde88?w=480&h=340&fit=crop&q=80)
