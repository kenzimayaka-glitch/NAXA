# NAXA+ · Recettes métier du 24 décembre 2026

Référence GitHub `cf645f563c073fe3556854ae9e7a3ec55d84e657`. Node 24.24.0, scripts exécutés sur les sources du candidat avec les modèles DSF embarqués. Le total de 110 contrôles réussis comprend des scripts de vérification statique que Node compte chacun comme un test. Ces résultats ne s’ajoutent pas aux campagnes précédentes dont la couverture peut se recouper.

| Groupe | Réussis | Échecs | Ignorés |
| --- | ---: | ---: | ---: |
| Invitations, Drive, paiement et DSF | 103 | 0 | 0 |
| J’IA et planificateur | 7 | 0 | 0 |

## Commandes de reproduction sous Bash

```bash
node --test --test-reporter=tap scripts/test-{access-invitation-delivery-http,access-invitation-delivery,access-invitations-web,credit-pos-payment-guard,drive-android-identity,dsf-connector,dsf-workbooks,institutional-drive,merchant-payment-ussd,payment-sms-proof-gating,promoter-payment-period-start,promoteur-payment-admin-capture,promoteur-payment-cleanup,promoteur-payment-device-flow,promoteur-payment-three-stage}.cjs
node --test scripts/test-{ai-service-analysis,service-ai-scheduler}.cjs
```

## Portée

- Invitations et paiements contrôlés en environnement local. Aucun message externe, débit ou encaissement réel.
- Contrôles de la configuration Drive et des contrats de sauvegarde. Aucune restauration dans un compte Google.
- Connecteur DSF vérifié avec réponses simulées. Contrôles sur modèles et calculs, sans transmission officielle. Aucun justificatif dans `naxa_dsf_portal_evidence` lors du contrôle agrégé de production.
- J’IA testée avec fournisseurs simulés et repli local. Le contrôle agrégé en lecture seule a constaté un pilote actif et deux travaux à l’état `done` avec résultat, sans preuve de la provenance de ces résultats.
