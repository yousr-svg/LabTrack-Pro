# Plan de tests et résultats

Oussama EL ALLIOUI • DINA ABOUSSALAH • MOHAMED YOUSR AOUANE
Tests JUnit 5 exécutés sur H2 2.3.232 en mémoire et MySQL 8.4.11 dans labtrack_tests. Les 16 méthodes ont réussi sur les deux moteurs. Les durées dépendent du poste. Relancer avec mvnw.cmd test puis scripts/test-mysql.ps1.

| Test | Entrée et résultat contrôlé | H2 / MySQL |
|---|---|---|
| maintenance | LAB-1147 en atelier, refus | OK / OK |
| panne | LAB-1141 en panne, refus | OK / OK |
| date | Échéance égale au début, refus | OK / OK |
| suspension | M165 suspendu, refus puis réactivation | OK / OK |
| retour | Deux retours successifs Bon puis Panne sur deux prêts, double clôture refusée | OK / OK |
| concurrent | Barrière à deux threads, un succès et un refus pour LAB-1002, une ligne active en base | OK / OK |
| uniqueActiveLoan | Insertion JDBC directe sur LAB-1081 déjà prêté, erreur SQL | OK / OK |
| inventory | XYZ deux fois, LAB-1001 absent, LAB-1081 justifié | OK / OK |
| duplicateAndRollback | Modification puis doublon, état initial restauré | OK / OK |
| csv | Ligne correcte puis état invalide, aucune insertion ZZ | OK / OK |
| samples | Quatre exemples importés dans l’ordre, prêt et maintenance retrouvés | OK / OK |
| stats | 156 fiches et au moins un retard | OK / OK |
| network | Mauvais mot de passe, authentification correcte, prêt interdit, fermeture du client, nouvelle connexion | OK / OK |
| reports | CSV, XLSX, PDF non vides | OK / OK |
| requestApprovalAndReturn | Matricule imposé par la session, approbation, prolongation, retour et confidentialité | OK / OK |
| workshop | Saut interdit, cycle complet puis retour en service | OK / OK |

Les tests réseau utilisent une socket locale sur un port éphémère. Le test de concurrence appelle le service dans deux transactions JDBC indépendantes. Les tests d’export vérifient la création, sans contrôler chaque cellule. Le test réseau ferme le client, sans simuler une coupure brutale du serveur.

## Vérification visuelle

Connexion et 13 pages responsable rendues dans une scène de 1330 × 704. Captures de contrôle de la connexion, du tableau de bord, du catalogue, des prêts, du Kanban et de l’inventaire. L’image Windows autonome a ouvert la fenêtre JavaFX. Restent à vérifier sur site les lecteurs physiques, l’impression, le réseau TLS multi-postes, Eclipse et les autres facteurs DPI.
