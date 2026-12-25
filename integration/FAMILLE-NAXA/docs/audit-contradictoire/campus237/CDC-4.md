# NAXA Edu — CDC · 4

[Source de référence](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md) · [Cas numérotés](Registre.md) · [Preuves](Preuves.md) · [Visuel](Videos.md)

Les liens L renvoient au texte intégral. Un passage long peut porter plusieurs conditions. Les tests nommés, décisions récentes et limites du registre priment sur cet index de lecture. 🟡 Le sujet a un socle ou une référence identifiée, à vérifier. 🔴 La preuve du parcours complet manque dans le périmètre revu. Une piste de code est un rapprochement thématique, jamais une validation. Les propositions et sources historiques restent du contexte.


## 29.7 Portail, sécurité et NAXA SECURITY

Rattacher chaque objet à une autorité et à une école

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1532](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1532) | gate_devices, gate_events, student_arrival_events, student_departure_events, pickup_authorizations, pickup_events, visitor_logs, safeguarding_cases, incidents, incident_actions, camera_devices… | Contrôle de section |

## 29.8 Services

Rattacher chaque objet à une autorité et à une école

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1536](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1536) | canteen_menus, canteen_orders, canteen_meals, canteen_checkins, allergies_minimal, bus_routes, bus_stops, bus_vehicles, bus_staff, bus_assignments, bus_events, vehicle_gps_devices, vehicle_gps… | Contrôle de section |

## 29.9 Communication et COMMUNITY

Rattacher chaque objet à une autorité et à une école

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1540](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1540) | chat_threads, chat_messages, call_logs, notification_batches, notification_recipients, notification_deliveries, community_spaces, community_members, community_channels, community_posts, commun… | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |

## 29.10 KNOWLEDGE et OPPORTUNITIES

Rattacher chaque objet à une autorité et à une école

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1544](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1544) | knowledge_items, knowledge_articles, video_resources, exam_archives, content_sources, content_licenses, content_versions, content_downloads, reading_progress, link_checks, crawl_jobs, moderati… | Contrôle de section |

## 29.11 Conformité et plateforme

Rattacher chaque objet à une autorité et à une école

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1548](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1548) | processing_register, consent_records, privacy_requests, retention_policies, data_incidents, processor_contracts, data_transfer_records, devices, sessions, offline_operations, sync_conflicts, i… | Tester l’autorité de chaque source et le refus de doublon entre établissements. |

## 32.1 Inscription et paiement

Exiger une preuve par scénario

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1671](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1671) | Une inscription existante est retrouvée sans créer un doublon. | Contrôle de section |
| 🔴 | [L1672](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1672) | Un matricule national existant est réutilisé. | Contrôle de section |
| 🔴 | [L1673](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1673) | Un transfert est régularisé dans le circuit officiel avant paiement réglementaire concerné. | Rapprocher droits et tarifs validés, reçu et registre. Exclure les écritures de démonstration. |
| 🔴 | [L1674](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1674) | Un bordereau contient les bonnes rubriques et montants. | Contrôle de section |
| 🔴 | [L1675](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1675) | Le parent peut charger une preuve et suivre son statut. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1676](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1676) | Une capture d'écran seule ne confirme pas automatiquement un encaissement. | Contrôle de section |
| 🔴 | [L1677](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1677) | Un paiement confirmé est imputé une seule fois. | Rapprocher droits et tarifs validés, reçu et registre. Exclure les écritures de démonstration. |
| 🔴 | [L1678](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1678) | Une transaction incertaine est mise en file humaine. | Contrôle de section |
| 🔴 | [L1679](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1679) | Un reçu officiel n'est jamais remplacé par un reçu interne. | Contrôle de section |
| 🔴 | [L1680](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1680) | L'inscription n'est confirmée qu'après satisfaction des conditions ou exonération autorisée. | Contrôle de section |
| 🔴 | [L1681](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1681) | Un parent peut inscrire plusieurs enfants avec des paiements distincts. | Rapprocher droits et tarifs validés, reçu et registre. Exclure les écritures de démonstration. |
| 🔴 | [L1682](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1682) | Les pièces et données sensibles ne sont visibles que par les rôles autorisés. | Contrôle de section |

## 32.2 Professeurs et cours

Exiger une preuve par scénario

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1686](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1686) | Chaque professeur dispose d'un compte personnel. | Contrôle de section |
| 🔴 | [L1687](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1687) | Le chef d'établissement affecte les classes, matières et périodes. | Contrôle de section |
| 🔴 | [L1688](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1688) | Le professeur ne voit que ses affectations. | Contrôle de section |
| 🔴 | [L1689](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1689) | Le programme applicable est visible par niveau et matière. | Contrôle de section |
| 🔴 | [L1690](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1690) | Le professeur prépare le cours dans l'application. | Contrôle de section |
| 🔴 | [L1691](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1691) | Le professeur peut enregistrer une capsule de préparation sans filmer les élèves. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1692](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1692) | Le parent voit le programme prévu du jour. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1693](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1693) | L'enseignant peut déclarer une absence liée au cours concerné. | Contrôle de section |
| 🔴 | [L1694](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1694) | Le censeur peut confirmer et affecter un remplaçant ou une activité de substitution. | Contrôle de section |
| 🔴 | [L1695](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1695) | Le parent voit le cours réellement en cours, le statut de l'enseignant et l'heure de mise à jour. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1696](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1696) | Une absence non confirmée n'est pas présentée comme un fait vérifié. | Contrôle de section |

## 32.3 SMART GRADING

Exiger une preuve par scénario

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1700](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1700) | Une copie scannée est associée au bon élève et à la bonne évaluation. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1701](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1701) | Une page manquante ou un doublon est détecté. | Contrôle de section |
| 🔴 | [L1702](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1702) | Une note illisible ou hors barème est bloquée pour vérification. | Contrôle de section |
| 🔴 | [L1703](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1703) | Le professeur visualise la copie et la note extraite. | Contrôle de section |
| 🔴 | [L1704](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1704) | Aucune note n'est officielle sans le OK du professeur. | Contrôle de section |
| 🔴 | [L1705](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1705) | Le bulletin provisoire se met à jour après validation. | Séparer calcul, validation, publication et consultation familiale. |
| 🔴 | [L1706](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1706) | Le bouton DIFFUSER est bloqué tant que les éléments requis ne sont pas traités. | Contrôle de section |
| 🔴 | [L1707](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1707) | Les notes diffusées sont visibles uniquement aux tuteurs concernés. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1708](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1708) | Les parents reçoivent une notification de publication. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1709](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1709) | Une correction après diffusion conserve l'historique et notifie. | Contrôle de section |
| 🔴 | [L1710](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1710) | Un bulletin officiel peut être clôturé par la direction selon le circuit défini. | Séparer calcul, validation, publication et consultation familiale. |

## 32.4 Badge et sécurité

Exiger une preuve par scénario

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1714](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1714) | Un badge valide produit un événement d'arrivée ou de sortie. | Contrôle de section |
| 🔴 | [L1715](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1715) | Un badge révoqué est refusé. | Contrôle de section |
| 🔴 | [L1716](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1716) | La photo est présentée à l'agent pour contrôle visuel. | Contrôle de section |
| 🔴 | [L1717](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1717) | Le parent reçoit une alerte d'arrivée et de sortie lorsque le réseau permet la livraison. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🟡 | [L1718](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1718) | En mode hors connexion, l'événement est conservé et la notification est marquée retardée après synchronisation. | [OfflineQueue](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/OfflineQueue.kt) |
| 🔴 | [L1719](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1719) | Le QR n'expose pas de données personnelles lisibles. | Contrôle de section |
| 🔴 | [L1720](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1720) | Le double scan ou l'ordre incohérent est signalé. | Contrôle de section |
| 🔴 | [L1721](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1721) | Le retrait sécurisé refuse un code expiré, révoqué ou déjà utilisé. | Contrôle de section |
| 🔴 | [L1722](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1722) | Le parent ne reçoit pas de flux vidéo des caméras. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |

## 32.5 NAXA SECURITY / IA vidéo

Exiger une preuve par scénario

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1726](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1726) | Seules les caméras autorisées et référencées peuvent être connectées. | Tester l’autorité de chaque source et le refus de doublon entre établissements. |
| 🔴 | [L1727](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1727) | Chaque caméra dispose d'une finalité et d'une zone documentées. | Contrôle de section |
| 🔴 | [L1728](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1728) | Les zones interdites ne peuvent pas être activées. | Contrôle de section |
| 🔴 | [L1729](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1729) | L'IA crée un événement potentiel et non une culpabilité. | Contrôle de section |
| 🔴 | [L1730](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1730) | Un humain qualifie l'alerte. | Contrôle de section |
| 🔴 | [L1731](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1731) | Aucun profil individuel ni score comportemental n'est produit. | Contrôle de section |
| 🔴 | [L1732](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1732) | Aucune reconnaissance faciale n'existe. | Contrôle de section |
| 🔴 | [L1733](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1733) | Aucune écoute audio discrète n'existe. | Contrôle de section |
| 🔴 | [L1734](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1734) | Aucune sanction ni action de police n'est déclenchée automatiquement. | Contrôle de section |
| 🔴 | [L1735](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1735) | L'accès aux images et extraits est journalisé. | Contrôle de section |
| 🔴 | [L1736](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1736) | Les règles de conservation sont appliquées et testées. | Contrôle de section |
| 🔴 | [L1737](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1737) | Le parent reçoit seulement une information pertinente autorisée concernant son enfant, jamais une image d'autres enfants. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |

## 32.6 COMMUNITY

Exiger une preuve par scénario

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1741](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1741) | Un parent accède seulement à la communauté d'une école où son lien est vérifié. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1742](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1742) | Les communautés d'établissements distincts sont cloisonnées. | Contrôle de section |
| 🔴 | [L1743](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1743) | Les annonces officielles sont distinctes des publications parentales. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1744](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1744) | Les signalements déclenchent un suivi traçable. | Contrôle de section |
| 🔴 | [L1745](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1745) | Les parents peuvent contester une décision de modération. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1746](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1746) | Les critiques légitimes ne sont pas supprimées uniquement pour protéger l'image de l'école. | Contrôle de section |
| 🔴 | [L1747](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1747) | Les photos et identifiants sensibles d'enfants sont interdits dans les espaces communautaires. | Contrôle de section |

## 32.7 KNOWLEDGE et OPPORTUNITIES

Exiger une preuve par scénario

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1751](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1751) | Une ressource sans droit de téléchargement n'est pas téléchargée. | Contrôle de section |
| 🔴 | [L1752](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1752) | Une ressource affiche source et licence. | Contrôle de section |
| 🔴 | [L1753](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1753) | Les liens morts sont détectés. | Contrôle de section |
| 🔴 | [L1754](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1754) | Une ressource proposée par IA passe en modération. | Contrôle de section |
| 🔴 | [L1755](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1755) | Un partenaire non vérifié ne peut pas publier. | Contrôle de section |
| 🔴 | [L1756](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1756) | Une publication payée expire selon la durée. | Contrôle de section |
| 🔴 | [L1757](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1757) | Une annonce destinée à un mineur exige la validation du tuteur pour candidature. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1758](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1758) | Le contenu sponsorisé est clairement identifié. | Contrôle de section |

## 32.8 Sécurité des données et exploitation

Exiger une preuve par scénario

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1762](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1762) | Un parent ne peut jamais accéder aux données d'un autre enfant. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1763](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1763) | Un professeur ne peut pas consulter finance ou santé sans habilitation spécifique. | Contrôle de section |
| 🔴 | [L1764](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1764) | Un directeur ne voit que son école. | Contrôle de section |
| 🔴 | [L1765](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1765) | Un promoteur ne voit que ses établissements et droits autorisés. | Contrôle de section |
| 🟡 | [L1766](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1766) | Les opérations hors connexion se synchronisent sans doublon. | [OfflineQueue](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/OfflineQueue.kt) |
| 🔴 | [L1767](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1767) | Les conflits sont visibles et résolus selon règles explicites. | Contrôle de section |
| 🔴 | [L1768](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1768) | Les sauvegardes peuvent être restaurées. | Contrôle de section |
| 🔴 | [L1769](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1769) | Les permissions sont testées positivement et négativement. | Contrôle de section |
| 🔴 | [L1770](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1770) | Les journaux et les exports respectent les règles de conservation. | Contrôle de section |
| 🔴 | [L1771](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1771) | Les coûts et limites d'hébergement sont mesurés avant montée en charge. | Contrôle de section |

## 32.9 CAMPUS237 CONNECT et prestataires tiers

Exiger une preuve par scénario

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1775](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1775) | Un prestataire ne peut pas activer une connexion sans vérification, contrat et autorisation explicite de l'établissement concerné. | Contrôle de section |
| 🔴 | [L1776](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1776) | Chaque identifiant API est dédié à un prestataire et à un périmètre d'établissement ; les scopes sont testés en autorisation et en refus. | Contrôle de section |
| 🔴 | [L1777](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1777) | Aucun secret API n'est embarqué dans l'application mobile parent ou transmis au terminal de l'élève. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🟡 | [L1778](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1778) | Un événement de synchronisation invalide, non authentifié, dupliqué ou rejoué est rejeté ou traité de façon idempotente. | [OfflineQueue](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/OfflineQueue.kt) |
| 🔴 | [L1779](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1779) | Une mise à jour reçue conserve la source, l'identifiant externe, la date d'émission, la date de réception et l'historique de version. | Contrôle de section |
| 🔴 | [L1780](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1780) | Le rapprochement élève ne peut pas s'appuyer uniquement sur le nom, la date de naissance ou un matricule non vérifié. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1781](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1781) | Un parent ne voit les données du système tiers qu'après authentification, association vérifiée et contrôle des droits de garde. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1782](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1782) | Un parent ne peut consulter que les catégories partagées par l'établissement et autorisées pour son lien avec l'enfant. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1783](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1783) | Les données d'un autre élève, d'une autre famille ou d'un autre établissement ne sont jamais accessibles par changement d'identifiant ou manipulation d'API. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🟡 | [L1784](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1784) | Les données tierces affichent leur établissement source, leur prestataire et leur dernière date de synchronisation. | [OfflineQueue](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/OfflineQueue.kt) |
| 🟡 | [L1785](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1785) | Une défaillance ou un retard de synchronisation est visible et n'est pas présenté comme une information en temps réel. | [OfflineQueue](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/OfflineQueue.kt) |
| 🔴 | [L1786](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1786) | La révocation d'un connecteur coupe les nouveaux accès et flux ; le traitement des données déjà reçues suit la politique de conservation et les obligations applicables. | Tester l’autorité de chaque source et le refus de doublon entre établissements. |
| 🔴 | [L1787](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1787) | La fin d'un contrat, un incident sécurité ou une demande de retrait est traçable et déclenche les procédures prévues. | Contrôle de section |

## 32.10 Expérience parentale multi-prestataires

Exiger une preuve par scénario

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1791](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1791) | Un parent disposant d'un seul compte peut réunir plusieurs enfants provenant de plusieurs établissements, même si ceux-ci utilisent des logiciels scolaires différents. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1792](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1792) | L'accueil parent affiche clairement l'établissement et la source logicielle de chaque dossier. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1793](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1793) | Les vues et notifications rassemblent les informations autorisées sans mélanger les identités, les classes ou les établissements. | Contrôle de section |
| 🔴 | [L1794](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1794) | Les données externes peuvent être filtrées par enfant, établissement, période et catégorie. | Contrôle de section |
| 🔴 | [L1795](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1795) | Les informations absentes, non transmises, non autorisées ou indisponibles sont distinguées ; l'interface n'invente jamais une valeur. | Contrôle de section |
| 🔴 | [L1796](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1796) | Le statut de synchronisation est visible à l'endroit où une donnée périmée pourrait induire le parent en erreur. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1797](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1797) | Un parent peut signaler une erreur et suivre son traitement ; la correction métier est faite par le système source ou l'établissement habilité. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1798](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1798) | Le lien profond depuis une application partenaire n'ouvre aucune donnée avant authentification et contrôle d'accès CAMPUS237. | Contrôle de section |
| 🔴 | [L1799](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1799) | Les fonctions ACCESS/PREMIUM existantes ne sont pas altérées par l'ajout d'une source externe ; aucun supplément API côté parent n'est créé sans décision tarifaire explicite. | Rapprocher droits et tarifs validés, reçu et registre. Exclure les écritures de démonstration. |

## 37. CONDITION FINALE DE VALIDATION V3.0

Conserver la sortie commerciale ouverte

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1952](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1952) | La V3.0 est la référence de spécification. Elle sera considérée prête pour le développement détaillé lorsque : | Contrôle de section |
| 🔴 | [L1953](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1953) | les arbitrages bloquants du chapitre 34 auront reçu une réponse ; | Contrôle de section |
| 🔴 | [L1954](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1954) | les règles d'identité et d'intégration CarteScolaire seront définies ; | Contrôle de section |
| 🔴 | [L1955](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1955) | l'architecture aura été validée au regard du dépôt NAXA et du socle de la famille ; | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1956](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1956) | les traitements de données et de vidéosurveillance auront reçu leur revue de conformité ; | Contrôle de section |
| 🔴 | [L1957](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1957) | la tarification ne contiendra plus de chevauchements ; | Rapprocher droits et tarifs validés, reçu et registre. Exclure les écritures de démonstration. |
| 🔴 | [L1958](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1958) | chaque module aura une matrice de droits, des parcours, des règles et des critères de recette ; | Contrôle de section |
| 🔴 | [L1959](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1959) | la recette complète aura été préparée et les responsabilités de mise en service attribuées. | Contrôle de section |
| 🔴 | [L1961](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1961) | Fin du cahier des charges maître CAMPUS237 V3.0.1. | Contrôle de section |

## 38. ADDENDUM V3.0.1 — APE, RÉUNIONS, VISIOCONFÉRENCES ET CONVOCATIONS

Vérifier mandat et accès des associations de parents

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1968](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1968) | Cet addendum complète les chapitres 2, 10, 14, 15, 19, 25, 27, 29, 31, 32, 34 et 35. En cas de contradiction, les exigences spécifiques du présent addendum prévalent pour les fonctionnalités q… | Contrôle de section |

## 38.1 Compte institutionnel APE / APEE

Vérifier mandat et accès des associations de parents

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1972](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1972) | 🔒 Chaque établissement peut disposer d'un compte institutionnel propre à son association de parents d'élèves, désignée APE ou APEE selon le nom officiel retenu par l'établissement. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1974](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1974) | Ce compte n'est pas un compte parent ordinaire et n'est pas automatiquement attribué à tous les parents. Il est associé à une association identifiée, à un établissement, à un mandat et à des m… | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1976](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1976) | Le compte APE/APE doit permettre : | Contrôle de section |
| 🔴 | [L1977](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1977) | de disposer d'une page institutionnelle propre à l'association dans l'application ; | Contrôle de section |
| 🔴 | [L1978](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1978) | d'identifier les membres du bureau et leurs fonctions ; | Contrôle de section |
| 🔴 | [L1979](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1979) | de gérer les mandats, dates de début et de fin, renouvellements et remplacements ; | Contrôle de section |
| 🔴 | [L1980](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1980) | de publier les communications officielles de l'association ; | Contrôle de section |
| 🔴 | [L1981](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1981) | de convoquer les parents à des réunions ; | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L1982](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1982) | d'organiser des réunions physiques, des visioconférences et des réunions hybrides ; | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |
| 🔴 | [L1983](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1983) | de partager les ordres du jour et documents préparatoires ; | Contrôle de section |
| 🔴 | [L1984](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1984) | de gérer les confirmations de présence ; | Contrôle de section |
| 🔴 | [L1985](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1985) | de faire l'appel et d'établir la liste des participants ; | Contrôle de section |
| 🔴 | [L1986](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1986) | de rédiger et publier les procès-verbaux selon les droits ; | Contrôle de section |
| 🔴 | [L1987](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1987) | d'enregistrer les résolutions et les actions à réaliser ; | Contrôle de section |
| 🔴 | [L1988](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1988) | de suivre les échéances et responsables ; | Contrôle de section |
| 🔴 | [L1989](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1989) | de consulter les rapports associatifs autorisés ; | Contrôle de section |
| 🔴 | [L1990](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1990) | de gérer, si l'école l'autorise et si les règles applicables le permettent, les appels de cotisations, reçus et états du fonds APE. | Contrôle de section |

## 38.2 Rôles APE

Vérifier mandat et accès des associations de parents

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1996](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1996) | Président(e) APE  ·  Gestion du compte institutionnel, convocations, réunions et validations selon mandat | Contrôle de section |
| 🔴 | [L1997](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1997) | Secrétaire APE  ·  Ordres du jour, invitations, présences, procès-verbaux et résolutions | Contrôle de section |
| 🔴 | [L1998](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1998) | Trésorier(ère) APE  ·  États financiers associatifs, cotisations et reçus selon mandat | Contrôle de section |
| 🔴 | [L1999](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L1999) | Membre du bureau  ·  Accès limité aux fonctions explicitement déléguées | Contrôle de section |
| 🔴 | [L2000](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2000) | Parent membre  ·  Consultation des informations diffusées à l'ensemble ou à son groupe | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2001](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2001) | Direction de l'école  ·  Coordination institutionnelle et consultation des éléments relevant de sa responsabilité, sans prise de contrôle arbitraire de l'association | Contrôle de section |
| 🔴 | [L2002](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2002) | Administration plateforme  ·  Support technique et sécurité ; aucune gestion de fond ou décision associative à la place de l'APE | Contrôle de section |
| 🔴 | [L2004](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2004) | Le chef d'établissement vérifie le rattachement de l'association et les personnes habilitées au moyen des pièces ou décisions appropriées. Le remplacement d'un membre du bureau entraîne la mis… | Contrôle de section |
| 🔴 | [L2006](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2006) | Le compte APE ne donne pas automatiquement accès aux notes, à la santé, aux paiements individuels, aux dossiers disciplinaires ou aux messages privés d'un élève. | Rapprocher droits et tarifs validés, reçu et registre. Exclure les écritures de démonstration. |

## 38.3 Gestion de bout en bout des réunions

Vérifier mandat et accès des associations de parents

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2010](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2010) | CAMPUS237 doit permettre à l'APE comme à l'école d'organiser une réunion sans sortir du parcours de gestion. | Contrôle de section |
| 🔴 | [L2012](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2012) | Types de réunion : | Contrôle de section |
| 🔴 | [L2013](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2013) | assemblée générale de l'APE ; | Contrôle de section |
| 🔴 | [L2014](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2014) | réunion ordinaire ou extraordinaire de parents ; | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2015](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2015) | réunion de parents d'une classe ; | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2016](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2016) | réunion d'information de l'établissement ; | Contrôle de section |
| 🔴 | [L2017](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2017) | réunion parents-professeurs ; | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2018](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2018) | réunion de conseil ou commission lorsque les personnes ont qualité pour y participer ; | Contrôle de section |
| 🔴 | [L2019](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2019) | réunion d'organisation d'un événement scolaire ; | Contrôle de section |
| 🔴 | [L2020](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2020) | réunion de suivi d'une situation individuelle, avec accès restreint. | Contrôle de section |
| 🔴 | [L2022](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2022) | Chaque réunion possède : | Contrôle de section |
| 🔴 | [L2023](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2023) | un organisateur et un responsable ; | Contrôle de section |
| 🔴 | [L2024](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2024) | un établissement et éventuellement une classe ; | Contrôle de section |
| 🔴 | [L2025](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2025) | un type et un niveau de confidentialité ; | Contrôle de section |
| 🔴 | [L2026](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2026) | un objet et un ordre du jour ; | Contrôle de section |
| 🔴 | [L2027](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2027) | une date, une heure de début et de fin ; | Contrôle de section |
| 🔴 | [L2028](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2028) | un mode : présentiel, visioconférence ou hybride ; | Contrôle de section |
| 🔴 | [L2029](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2029) | une salle physique ou un lien sécurisé ; | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |
| 🔴 | [L2030](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2030) | une liste de personnes invitées ou groupes ciblés ; | Contrôle de section |
| 🔴 | [L2031](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2031) | des documents préparatoires ; | Contrôle de section |
| 🔴 | [L2032](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2032) | un délai de réponse ; | Contrôle de section |
| 🔴 | [L2033](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2033) | des rappels ; | Contrôle de section |
| 🔴 | [L2034](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2034) | un statut : brouillon, programmée, invitations envoyées, confirmée, en cours, terminée, annulée ou reportée. | Contrôle de section |
| 🔴 | [L2036](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2036) | Le système envoie les notifications aux bons destinataires et suit les accusés de réception lorsque le canal le permet. L'organisateur peut relancer les personnes qui n'ont pas répondu. | Contrôle de section |

## 38.4 Visioconférence intégrée

Vérifier mandat et accès des associations de parents

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2040](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2040) | 🔒 Les réunions et convocations peuvent se dérouler par visioconférence. | Contrôle de section |
| 🔴 | [L2042](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2042) | 🔵 La visioconférence doit être accessible depuis CAMPUS237 FAMILY et les espaces autorisés de CAMPUS237 SCHOOL/DIRECTION, par un lien sécurisé ou une intégration de service compatible. | Contrôle de section |
| 🔴 | [L2044](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2044) | Fonctions attendues : | Contrôle de section |
| 🔴 | [L2045](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2045) | création d'une salle pour une réunion donnée ; | Contrôle de section |
| 🔴 | [L2046](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2046) | lien d'accès unique ou contrôlé ; | Contrôle de section |
| 🔴 | [L2047](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2047) | salle d'attente ; | Contrôle de section |
| 🔴 | [L2048](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2048) | authentification ou vérification des invités ; | Contrôle de section |
| 🔴 | [L2049](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2049) | contrôle de l'organisateur ; | Contrôle de section |
| 🔴 | [L2050](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2050) | admission et exclusion d'un participant par l'hôte ; | Prouver dépôt, correction, publication puis consultation sans fuite entre candidats. |
| 🔴 | [L2051](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2051) | désactivation du micro ou de la caméra par l'utilisateur ; | Contrôle de section |
| 🔴 | [L2052](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2052) | partage d'écran et présentation des documents lorsque nécessaire ; | Contrôle de section |
| 🔴 | [L2053](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2053) | modération et prise de parole ; | Contrôle de section |
| 🔴 | [L2054](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2054) | indication de connexion faible ; | Contrôle de section |
| 🔴 | [L2055](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2055) | reconnexion après coupure ; | Contrôle de section |
| 🔴 | [L2056](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2056) | feuille de présence issue des connexions et validée par l'organisateur ; | Contrôle de section |
| 🔴 | [L2057](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2057) | fermeture de la salle et archivage des éléments autorisés. | Contrôle de section |
| 🔴 | [L2059](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2059) | Aucun participant ne doit rejoindre une réunion confidentielle simplement parce qu'il a reçu un lien transféré. Les droits d'accès sont contrôlés côté serveur. Les liens expirent après la réun… | Contrôle de section |
| 🔴 | [L2061](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2061) | L'enregistrement audio/vidéo est désactivé par défaut. Il ne peut être activé qu'après information préalable des participants, base juridique et autorisations requises, avec indication claire … | Contrôle de section |
| 🔴 | [L2063](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2063) | Pour les réunions concernant un enfant ou une situation familiale, le système n'invite que les responsables concernés et les personnels habilités. Aucun contenu confidentiel n'est partagé dans… | Contrôle de section |

## 38.5 Procès-verbaux, résolutions et suivi

Vérifier mandat et accès des associations de parents

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2067](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2067) | À la fin de la réunion, le secrétaire ou l'organisateur peut : | Contrôle de section |
| 🔴 | [L2068](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2068) | établir le procès-verbal ; | Contrôle de section |
| 🔴 | [L2069](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2069) | joindre les documents approuvés ; | Contrôle de section |
| 🔴 | [L2070](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2070) | enregistrer les décisions prises ; | Contrôle de section |
| 🔴 | [L2071](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2071) | identifier les responsables ; | Contrôle de section |
| 🔴 | [L2072](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2072) | attribuer des échéances ; | Contrôle de section |
| 🔴 | [L2073](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2073) | demander validation ou signature selon les règles de l'association/école ; | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |
| 🔴 | [L2074](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2074) | diffuser le compte rendu aux seuls participants ou groupes autorisés ; | Contrôle de section |
| 🔴 | [L2075](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2075) | suivre l'état des actions jusqu'à clôture. | Contrôle de section |
| 🔴 | [L2077](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2077) | Les versions successives d'un procès-verbal sont conservées. Une modification après validation crée une nouvelle version avec motif et auteur ; elle ne remplace pas silencieusement la version … | Contrôle de section |
| 🔴 | [L2079](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2079) | Pour l'APE, le système conserve les règles de quorum, de vote, de procuration et de majorité uniquement lorsqu'elles sont définies dans les statuts ou règlements applicables. CAMPUS237 ne doit… | Contrôle de section |

## 38.6 Cotisations et fonds associatif

Vérifier mandat et accès des associations de parents

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2083](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2083) | L'APE peut publier un appel de cotisation ou de contribution, si ses statuts et l'accord de l'école l'autorisent. Les flux associatifs doivent être séparés des frais réglementaires de scolarit… | Rapprocher droits et tarifs validés, reçu et registre. Exclure les écritures de démonstration. |
| 🔴 | [L2085](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2085) | Chaque contribution possède un appel, un bénéficiaire associatif, un motif, un montant, un paiement, un justificatif et une trace de rapprochement. Le trésorier et les personnes autorisées con… | Rapprocher droits et tarifs validés, reçu et registre. Exclure les écritures de démonstration. |
| 🔴 | [L2087](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2087) | Les flux APE ne sont pas automatiquement fusionnés avec le partage 80/20 des abonnements parentaux : ils relèvent de conventions et de comptes distincts. | Rapprocher droits et tarifs validés, reçu et registre. Exclure les écritures de démonstration. |

## 39.1 Convocation par l'établissement

Tracer convocation, réception et réponse

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2095](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2095) | 🔒 L'école doit pouvoir convoquer un parent ou tuteur via CAMPUS237. Une convocation peut être organisée en présentiel, par visioconférence ou en format hybride. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2097](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2097) | La convocation peut concerner : | Contrôle de section |
| 🔴 | [L2098](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2098) | entretien pédagogique ; | Contrôle de section |
| 🔴 | [L2099](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2099) | suivi d'absences ou de retards ; | Contrôle de section |
| 🔴 | [L2100](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2100) | rencontre avec le professeur principal ; | Contrôle de section |
| 🔴 | [L2101](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2101) | échange avec un enseignant ; | Contrôle de section |
| 🔴 | [L2102](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2102) | réunion avec la direction ; | Contrôle de section |
| 🔴 | [L2103](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2103) | situation de discipline ou conseil, selon les droits et règles applicables ; | Contrôle de section |
| 🔴 | [L2104](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2104) | accompagnement ou orientation ; | Contrôle de section |
| 🔴 | [L2105](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2105) | demande de pièces ou régularisation administrative ; | Contrôle de section |
| 🔴 | [L2106](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2106) | urgence ou situation de protection de l'élève. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |

## 39.2 Contenu de la convocation

Tracer convocation, réception et réponse

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2110](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2110) | Chaque convocation contient : | Contrôle de section |
| 🔴 | [L2112](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2112) | établissement ; | Contrôle de section |
| 🔴 | [L2113](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2113) | parent/tuteur destinataire ; | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2114](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2114) | enfant concerné lorsque nécessaire ; | Contrôle de section |
| 🔴 | [L2115](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2115) | service ou personne convoquante ; | Contrôle de section |
| 🔴 | [L2116](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2116) | objet et motif communiqué ; | Contrôle de section |
| 🔴 | [L2117](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2117) | niveau de confidentialité ; | Contrôle de section |
| 🔴 | [L2118](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2118) | date et plage horaire ; | Contrôle de section |
| 🔴 | [L2119](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2119) | mode présentiel, visioconférence ou hybride ; | Contrôle de section |
| 🔴 | [L2120](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2120) | adresse ou lien d'accès ; | Contrôle de section |
| 🔴 | [L2121](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2121) | liste des participants habilités ; | Contrôle de section |
| 🔴 | [L2122](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2122) | documents à apporter ou préparer ; | Contrôle de section |
| 🔴 | [L2123](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2123) | délai de réponse ; | Contrôle de section |
| 🔴 | [L2124](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2124) | possibilité de confirmer, demander un autre créneau ou signaler une impossibilité. | Contrôle de section |
| 🔴 | [L2126](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2126) | Le motif doit être rédigé avec mesure et ne doit pas exposer dans une notification verrouillée des détails sensibles de discipline, santé ou situation familiale. | Contrôle de section |

## 39.3 Cycle de vie

Tracer convocation, réception et réponse

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2130](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2130) | 1. L'acteur habilité crée et signe/valide la convocation selon la délégation. | Contrôle de section |
| 🔴 | [L2131](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2131) | 2. Le parent reçoit la notification dans CAMPUS237 FAMILY. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2132](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2132) | 3. Le parent accuse réception, confirme, demande un autre créneau ou sollicite un autre mode autorisé. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2133](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2133) | 4. L'école confirme le rendez-vous et génère l'accès sécurisé s'il s'agit d'une visioconférence. | Contrôle de section |
| 🔴 | [L2134](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2134) | 5. Les rappels sont envoyés selon une fréquence paramétrée. | Contrôle de section |
| 🔴 | [L2135](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2135) | 6. À la réunion, la présence est enregistrée. | Contrôle de section |
| 🔴 | [L2136](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2136) | 7. Le compte rendu, les décisions, engagements et dates de suivi sont rattachés à la convocation. | Contrôle de section |
| 🔴 | [L2137](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2137) | 8. La convocation est clôturée ou maintenue ouverte avec action de suivi. | Contrôle de section |
| 🔴 | [L2139](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2139) | L'école voit les convocations en attente, confirmées, reportées, non honorées et clôturées. Le parent voit son propre historique et les actions qui le concernent. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |

## 39.4 Confidentialité et droits

Tracer convocation, réception et réponse

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2143](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2143) | Une convocation individuelle ne doit jamais être visible par les autres parents. Une convocation disciplinaire n'est accessible qu'aux personnes qui ont qualité pour la traiter. L'APE n'accède… | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2145](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2145) | Une convocation concernant un mineur est adressée au(x) tuteur(s) qui disposent des droits appropriés. Les différends de garde suivent les règles documentées par l'école et les décisions légal… | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |

## 40.1 Principe obligatoire

Vérifier versions et portabilité du livret

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2153](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2153) | 🔒 CAMPUS237 doit gérer un livret scolaire unique qui accompagne l'élève tout au long de son cursus et qui peut être transféré d'une école partenaire à une autre via l'application. | Séparer calcul, validation, publication et consultation familiale. |
| 🔴 | [L2155](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2155) | Le livret est rattaché à un identifiant élève transversal CAMPUS237 distinct : | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2156](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2156) | du matricule national officiel ; | Contrôle de section |
| 🔴 | [L2157](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2157) | du matricule local de chaque établissement ; | Contrôle de section |
| 🔴 | [L2158](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2158) | du compte parent ; | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2159](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2159) | du compte de l'école. | Contrôle de section |
| 🔴 | [L2161](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2161) | Il accompagne l'élève de la maternelle, du primaire, du secondaire et, lorsque le cadre le permet, de la formation professionnelle. | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2163](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2163) | Le livret conserve l'historique de chaque établissement et chaque année. Une école d'accueil ne peut pas réécrire les données émises par une école d'origine. | Contrôle de section |

## 40.2 Sens de « non modifiable »

Vérifier versions et portabilité du livret

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2167](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2167) | Le livret est non modifiable en place par un établissement, un parent ou un utilisateur. Les informations déjà émises sont conservées avec leur provenance, leur auteur institutionnel, leur dat… | Vérifier l’enfant et l’établissement actifs puis le refus après révocation. |
| 🔴 | [L2169](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2169) | Une erreur ne peut pas être corrigée par écrasement silencieux. Elle fait l'objet d'une procédure de rectification : | Contrôle de section |
| 🔴 | [L2170](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2170) | demande motivée ; | Contrôle de section |
| 🔴 | [L2171](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2171) | vérification de l'émetteur ou de l'autorité compétente ; | Contrôle de section |
| 🔴 | [L2172](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2172) | pièce justificative si nécessaire ; | Contrôle de section |
| 🔴 | [L2173](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2173) | ajout d'un acte rectificatif signé ; | Contrôle de section |
| 🔴 | [L2174](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2174) | lien entre la valeur initiale et la correction ; | Contrôle de section |
| 🔴 | [L2175](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2175) | horodatage, auteur et motif ; | Contrôle de section |
| 🔴 | [L2176](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2176) | journal d'audit. | Contrôle de section |
| 🔴 | [L2178](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2178) | Ce mécanisme d'historique append-only ne supprime pas les droits légaux de rectification, d'opposition, de limitation ou d'effacement applicables aux données personnelles. Lorsqu'une obligatio… | Contrôle de section |
| 🔴 | [L2180](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2180) | Le terme « immuable » décrit l'intégrité de l'historique et l'impossibilité d'une réécriture unilatérale, pas une conservation illimitée contraire à la loi. | Contrôle de section |

## 40.3 Contenu du livret

Vérifier versions et portabilité du livret

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2184](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2184) | Contenu principal proposé : | Contrôle de section |
| 🔴 | [L2185](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2185) | identifiant transversal CAMPUS237 ; | Contrôle de section |
| 🔴 | [L2186](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2186) | identité et identifiants officiels applicables ; | Contrôle de section |
| 🔴 | [L2187](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2187) | chronologie des inscriptions et établissements ; | Contrôle de section |
| 🔴 | [L2188](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2188) | sections, cycles, classes et filières ; | Contrôle de section |
| 🔴 | [L2189](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2189) | programmes/référentiels suivis ; | Contrôle de section |
| 🔴 | [L2190](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2190) | résultats, notes, moyennes et bulletins officiels émis ; | Séparer calcul, validation, publication et consultation familiale. |
| 🔴 | [L2191](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2191) | compétences et évaluations par compétences ; | Contrôle de section |
| 🔴 | [L2192](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2192) | examens, attestations et certifications ; | Prouver dépôt, correction, publication puis consultation sans fuite entre candidats. |
| 🔴 | [L2193](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2193) | décisions de passage, redoublement ou orientation ; | Contrôle de section |
| 🔴 | [L2194](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2194) | assiduité sous forme et niveau de détail autorisés ; | Contrôle de section |
| 🔴 | [L2195](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2195) | activités scolaires ou réalisations validées lorsque pertinentes ; | Contrôle de section |
| 🔴 | [L2196](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2196) | documents officiels numérisés et références de vérification ; | Contrôle de section |
| 🔴 | [L2197](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L2197) | provenance, émetteur, signatures, dates et versions. | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |
