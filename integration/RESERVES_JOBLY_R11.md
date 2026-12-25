# Jobly · État des réserves du 25 décembre 2026

La reprise part du commit fce7db0f de la PR 2. Les résultats concernent la branche de qualification, hors branches de développement parallèles. Les déploiements déjà réalisés restent documentés dans [le premier rapport](QUALIFICATION_JOBLY_20261225.md). Le [registre précédent](RESERVES_JOBLY_R01_R10.md) s’arrête à R10. R11 désigne ici le contrôle de la révision de main après fusion.

## État des contrôles

- R01 et R02. Les 590 migrations originales sont inchangées. La configuration de référence produit 92 fonctions pour 130 appels. Le [diagnostic](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727612673) garde migration_072_geolocalisation_osm et écarte uniquement migration_072_fonctions_validation_distance du laboratoire. Il isole les deux fonctions de création et de décision à distance. Les autres signatures et empreintes sont identiques au premier inventaire. Le [rapprochement par schéma](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728007896) confirme le renommage du traitement de livraison. Aucun élément ne justifie son retrait. Le diagnostic compte encore 90 fonctions et 128 appels contre 89 et 127 attendus. Le contrôle préalable de 20261211160533 refuse la réécriture. Pour identifier la différence restante il faut le catalogue des fonctions de référence avant cette version, sans données utilisateurs. Le script auxiliaire reste présent dans le workflow habituel. NAXA+ reste à 550/590 et la famille à 110/110.
- R03 et R04. [Registre des 106 chemins](REVUE_R03_R04.tsv). Les ajustements des tests et les constats de présence d’une déclaration ne garantissent pas l’équivalence des scénarios métier. Examiner les variantes de paiement, d’identité, de stock, de gestion locative et les consommateurs des contrats de synchronisation.
- R05. 254 cas NAXA+ réussis en cumul, sans nouvelle exécution.
- R06. [Consolidation XML](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728626683) sur 14 modules. Chaque couple classe et méthode conserve son verdict le plus récent. [NAXA Edu et ZIPPLE](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727772602) utilisent les ressources du lanceur, la confirmation explicite de la commande fournisseur et le contrôle de connexion hors ligne. [Services et Loyable](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727302704) ont validé l’en-tête et le mouvement de la fiche. Le retour prédictif photo dépasse 1,5 seconde.
- R07. [Test sans réseau du gestionnaire Deno](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727478674) avec doubles des API Auth et REST, cinq opérations, refus en cas de session, appareil ou entrée invalides. Les contrôles SQL et le retour signé sont acquis séparément. Le parcours intégré des deux clients avec sessions et données synthétiques reste à exécuter sur le même runner.
- R08. [Clé de compilation Vigil indisponible](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727175016). La clé attendue est la clé publique Supabase VITE_SECURITY_PUBLISHABLE_KEY. Aucun changement du Worker ou des routes Cloudflare.
- R09. Les builds Web de Campus237, Kiosko, NAXA Hotel, Kultiva et admin-console sont acquis. Confirmer les destinations de production, les paramètres publics de connexion et les parcours réellement raccordés avant publication.
- R10 et R11. La fusion est suspendue. Après résolution, contrôler sur le SHA fusionné la disponibilité des routes publiées et la cohérence des versions avec les preuves de qualification.

## Inventaire des scénarios non validés au bilan 51728626683

| Module | Verdict | Scénario |
|---|---|---|
| bootik | Échec | `BootikB2bConnectedScreenTest.retailerReadsNonFiscalDocument` |
| bootik | Échec | `BootikB2bConnectedScreenTest.driverRegistersProofFromTour` |
| bootik | Échec | `BootikB2bConnectedScreenTest.retailerReadsUploadedPaperFromAuthorizedDocument` |
| bootik | Échec | `BootikB2bConnectedScreenTest.retailerRefusesOneUnitAndIssuesTypedReceiptFromAcceptedEvent` |
| bootik | Ignoré | `BootikMyNaxaConnectedLoginTest.provisionalOwnerConfiguresAccessThenSignsIn` |
| bootik | Ignoré | `BootikPredictiveBackInstrumentedTest.heldSystemGestureOnFinanceReturnsToCashExactlyOnce` |
| bootik | Ignoré | `BootikPredictiveBackInstrumentedTest.heldSystemGesturePreviewsCancelsAndPopsExactlyOnce` |
| naxaservices | Ignoré | `B1HostedRebootSessionTest.authenticatedRecoveryAfterBoot` |
| naxaservices | Ignoré | `B1PhysicalSensorSimulationTest.osPermissionsSensorsAndLifecycle` |
| naxaservices | Ignoré | `HostedBusinessNavigationUiTest.loginAndNavigateActualApp` |
| naxaservices | Ignoré | `OutboxMigrationAndOrderingInstrumentedTest.countOnlyChangesStockAfterMatchingServerReceipt` |
| naxaservices | Ignoré | `OutboxMigrationAndOrderingInstrumentedTest.importAdjustmentWaitsForReceiptAndStaffSettlementRequiresApproval` |
| naxaservices | Ignoré | `ProtectedDestinationsVisualTest.captureSeventeenConfiguredDestinationsWithSyntheticSession` |
| naxaservices | Ignoré | `WorkspaceNavigationAccessibilityTest.workspaceTabsAndNamedActionsPreserveStackOnCancelledBack` |
| naxaservices | Ignoré | `WorkspaceSystemGestureTest.osEdgeBackProgressCancelsThenCommits` |
| grillad | Ignoré | `GrilladPredictiveBackInstrumentedTest.heldSystemGesturePreviewsCancelsAndPopsExactlyOnce` |
| grillad | Échec | `NativeConnectedRecipeTest.liquidAccessVisualEvidence` |
| grillad | Échec | `NativeConnectedRecipeTest.liquidAccessPerformanceEvidence` |
| grillad | Échec | `NativeConnectedRecipeTest.realNativeLoginPinRolesAndDurableFifo` |
| loyable | Échec | `LivingPhotoEdgeBackTest.cancelledSystemEdgeGestureKeepsNativeDetailAndCommitReturnsToPhotoContext` |
| loyable | Ignoré | `RealNativeJourneysTest.propertyRealOwnerJourney` |
| loyable | Ignoré | `RealNativeJourneysTest.b5OwnerPagesRealJourneys` |
| loyable | Ignoré | `RealNativeJourneysTest.centralOperatorRealTotpProvisionAndRecovery` |
| loyable | Ignoré | `RealNativeJourneysTest.maintenanceNativeLifecycle` |
| loyable | Ignoré | `RealNativeJourneysTest.tenantUniversalAccountAndMembership` |
| loyable | Ignoré | `RealNativeJourneysTest.architectureManagerAssociateRealJourneys` |
| loyable | Ignoré | `RealNativeJourneysTest.billingRealOwnerInteractions` |
| loyable | Ignoré | `RealNativeJourneysTest.propertyMutationRecovery` |
| loyable | Ignoré | `RealNativeJourneysTest.livingOwnerDashboardCapture` |
| loyable | Ignoré | `RealNativeJourneysTest.livingTenantDashboardCapture` |
| loyable | Ignoré | `RealNativeJourneysTest.supportNativeLifecycle` |
| widemeet | Ignoré | `LiveFcmInstrumentedTest.actualFcmReceivesOnProductionMessagingService` |
| zipple | Ignoré | `Bulk2LiveDeviceTest.nativeSharedBillPersistsEachPayment` |
| zipple | Ignoré | `N1LiveDeviceTest.authenticatedNativeAndPersistedSync` |
| zipple | Échec | `ZipplePilotDeviceRegistrationTest.registerDisposableCiInstallation` |

Le [dernier contrôle GrillaD](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728700359) confirme deux délais dépassés de 60 secondes sur la sélection de langue. L’attente seule ne rétablit pas le parcours. Le total de la famille reste de 247 réussites, 9 échecs et 26 cas ignorés sur 282. Le mode de recette GrillaD est limité au build debug et la nouvelle autorisation est restreinte aux pushes de la branche de qualification Jobly. Aucun test de production n’a été lancé.
