# NAXA Engineering Cloud

Utiliser /workspace/NAXA et /workspace/FAMILLE-NAXA sur main. GitHub sert au stockage et au versionnement. Ne pas utiliser GitHub Actions ni Jenkins. Lire AGENTS.md et la continuité du produit ciblé. Vérifier la révision avant toute modification. Préserver les autres produits.

Dans chaque dépôt concerné, lancer `python3 .codex/naxa-cloud/run.py list` puis consulter .codex/naxa-cloud/README.md. Utiliser Node 22+ et le cache /workspace/.npm-cloud-cache. Vérifier `bash .codex/naxa-cloud/bootstrap.sh --check` avant Android. Utiliser test, unit, lint, web, apk et device selon le périmètre. Garder les preuves par commit et distinguer tests simulés, recettes sur appareil, vérification de signature et état de production. Ne pas exposer de secrets. Ne jamais générer de clé de remplacement. Exiger un mandat explicite de production.
