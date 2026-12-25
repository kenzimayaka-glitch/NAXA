# Jobly · Qualification Android et réserves

Reprise de la [PR 2](https://github.com/kenzimayaka-glitch/NAXA/pull/2) après [2087c0cb](RESERVES_JOBLY_R11.md). Les 35 scénarios correspondent aux 9 échecs et 26 cas ignorés de la campagne précédente. Les résultats cumulés proviennent de plusieurs révisions de la branche de qualification.

**30/35 validations supplémentaires, soit 277/282 pour la famille.** Les 254 réussites NAXA+ restent acquises. Les tests Supabase utilisent exclusivement des instances temporaires sur GitHub Actions.

| Application | Scénario Android | Verdict | Exécution |
|---|---|---|---|
| bootik | `BootikB2bConnectedScreenTest.retailerReadsNonFiscalDocument` | Réussi | [51735334437](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51735334437) |
| bootik | `BootikB2bConnectedScreenTest.driverRegistersProofFromTour` | Réussi | [51735334437](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51735334437) |
| bootik | `BootikB2bConnectedScreenTest.retailerReadsUploadedPaperFromAuthorizedDocument` | Réussi | [51735334437](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51735334437) |
| bootik | `BootikB2bConnectedScreenTest.retailerRefusesOneUnitAndIssuesTypedReceiptFromAcceptedEvent` | Réussi | [51735334437](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51735334437) |
| bootik | `BootikMyNaxaConnectedLoginTest.provisionalOwnerConfiguresAccessThenSignsIn` | Réussi | [51735334437](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51735334437) |
| bootik | `BootikPredictiveBackInstrumentedTest.heldSystemGestureOnFinanceReturnsToCashExactlyOnce` | Réussi | [51732223850](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51732223850) |
| bootik | `BootikPredictiveBackInstrumentedTest.heldSystemGesturePreviewsCancelsAndPopsExactlyOnce` | Réussi | [51732223850](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51732223850) |
| naxaservices | `B1HostedRebootSessionTest.authenticatedRecoveryAfterBoot` | À qualifier | — |
| naxaservices | `B1PhysicalSensorSimulationTest.osPermissionsSensorsAndLifecycle` | Réussi | [51731961312](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51731961312) |
| naxaservices | `HostedBusinessNavigationUiTest.loginAndNavigateActualApp` | À qualifier | — |
| naxaservices | `OutboxMigrationAndOrderingInstrumentedTest.countOnlyChangesStockAfterMatchingServerReceipt` | Réussi | [51730561652](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730561652) |
| naxaservices | `OutboxMigrationAndOrderingInstrumentedTest.importAdjustmentWaitsForReceiptAndStaffSettlementRequiresApproval` | Réussi | [51730561652](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730561652) |
| naxaservices | `ProtectedDestinationsVisualTest.captureSeventeenConfiguredDestinationsWithSyntheticSession` | Réussi | [51731415633](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51731415633) |
| naxaservices | `WorkspaceNavigationAccessibilityTest.workspaceTabsAndNamedActionsPreserveStackOnCancelledBack` | Réussi | [51731415633](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51731415633) |
| naxaservices | `WorkspaceSystemGestureTest.osEdgeBackProgressCancelsThenCommits` | Réussi | [51732667660](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51732667660) |
| grillad | `GrilladPredictiveBackInstrumentedTest.heldSystemGesturePreviewsCancelsAndPopsExactlyOnce` | Réussi | [51732223850](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51732223850) |
| grillad | `NativeConnectedRecipeTest.liquidAccessVisualEvidence` | Réussi | [51730561652](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730561652) |
| grillad | `NativeConnectedRecipeTest.liquidAccessPerformanceEvidence` | Réussi | [51730561652](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730561652) |
| grillad | `NativeConnectedRecipeTest.realNativeLoginPinRolesAndDurableFifo` | À qualifier | — |
| loyable | `LivingPhotoEdgeBackTest.cancelledSystemEdgeGestureKeepsNativeDetailAndCommitReturnsToPhotoContext` | Réussi | [51732667660](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51732667660) |
| loyable | `RealNativeJourneysTest.propertyRealOwnerJourney` | Réussi | [51734663601](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51734663601) |
| loyable | `RealNativeJourneysTest.b5OwnerPagesRealJourneys` | Réussi | [51730886870](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730886870) |
| loyable | `RealNativeJourneysTest.centralOperatorRealTotpProvisionAndRecovery` | Réussi | [51730886870](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730886870) |
| loyable | `RealNativeJourneysTest.maintenanceNativeLifecycle` | Réussi | [51732667660](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51732667660) |
| loyable | `RealNativeJourneysTest.tenantUniversalAccountAndMembership` | Réussi | [51734663601](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51734663601) |
| loyable | `RealNativeJourneysTest.architectureManagerAssociateRealJourneys` | Réussi | [51730886870](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730886870) |
| loyable | `RealNativeJourneysTest.billingRealOwnerInteractions` | Réussi | [51730886870](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730886870) |
| loyable | `RealNativeJourneysTest.propertyMutationRecovery` | Réussi | [51730886870](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730886870) |
| loyable | `RealNativeJourneysTest.livingOwnerDashboardCapture` | Réussi | [51734663601](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51734663601) |
| loyable | `RealNativeJourneysTest.livingTenantDashboardCapture` | Réussi | [51730886870](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730886870) |
| loyable | `RealNativeJourneysTest.supportNativeLifecycle` | Réussi | [51730886870](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730886870) |
| widemeet | `LiveFcmInstrumentedTest.actualFcmReceivesOnProductionMessagingService` | À qualifier | — |
| zipple | `Bulk2LiveDeviceTest.nativeSharedBillPersistsEachPayment` | Réussi | [51732789970](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51732789970) |
| zipple | `N1LiveDeviceTest.authenticatedNativeAndPersistedSync` | Réussi | [51732789970](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51732789970) |
| zipple | `ZipplePilotDeviceRegistrationTest.registerDisposableCiInstallation` | À qualifier | — |

## Portée des preuves

- La [consolidation XML](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51733953499) concerne le job bilan. Le verdict individuel prévaut sur le statut global du workflow. Les gestes de retour testent le mouvement inverse du doigt avant relâchement et la validation du retour. Les mesures GrillaD hors connexion utilisent une configuration locale de test.
- Services a couvert le refus de permission dans [51730886870](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730886870) et son octroi avec caméra dans [51731961312](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51731961312). Les tests de reprise après redémarrage et de connexion hébergée ciblent une URL distante. Les adapter à une instance locale avant exécution.
- Loyable a rejoué photoDetailNativeWindow par sélection de classe. Ce scénario était acquis et ne donne aucun crédit supplémentaire. Les deux logos ont été réintégrés dans 970c0bb2 après [inventaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51734470355).
- ZIPPLE a validé deux parcours natifs sur runner isolé. La recette navigateur distincte reste ouverte après [51731961312](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51731961312). ZIPPLE et WideMeet attendent la configuration pilote Firebase pour les tests appareil. GrillaD attend la passerelle locale et l’adaptation du script au compte Jobly pour le parcours PIN, rôles et file persistante.

## Réserves transversales

- R01 et R02 restent bloquées à 550/590 pour NAXA+. La famille conserve 110/110. Fournir le catalogue de référence avant 20261211160533 sans données utilisateurs. Le diagnostic isolé compte 90 fonctions et 128 appels pour 89 et 127 attendus. Les seuils restent intacts.
- R03 et R04 restent partielles. NAXA 360 conserve désormais la durée et les mois calendaires dans 01ab8204. Les 32 contrôles du domaine et les 8 assertions calendaires ont réussi dans [51732130875](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51732130875). Le [registre de 106 chemins](REVUE_R03_R04.tsv) nécessite encore une revue fonctionnelle des variantes.
- R05 est acquise. R06 reste ouverte pour 5 cas.
- R07 a progressé dans [51730688275](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730688275). Le gestionnaire Deno et la RPC PostgreSQL 17 vérifient la lecture des missions et le refus des appareils discordants ou révoqués. Auth est simulé. Il reste à connecter les deux clients sur le même runner.
- R08 attend VITE_SECURITY_PUBLISHABLE_KEY pour Vigil selon [51730435541](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730435541). R09 attend les cibles Cloudflare de production de Campus237, Kiosko, Hotel, Kultiva et admin-console. Les routes de prévisualisation ne suffisent pas.
- R10 reste en attente de qualification avant fusion. R11 désigne le contrôle de main après fusion. Aucun changement de production dans cette passe.
