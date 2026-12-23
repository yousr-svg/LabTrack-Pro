# Modèle logique de données

Oussama EL ALLIOUI • DINA ABOUSSALAH • MOHAMED YOUSR AOUANE
Les clés primaires sont en gras. Les flèches indiquent les clés étrangères. Voir le [MCD](uml/MCD.puml), le [dictionnaire MySQL](dictionnaire.md) et le [schéma exécutable](../database/schema.sql).

| Relation | Clé et dépendances |
|---|---|
| roles | **role_id** |
| utilisateurs | **email**, role_id → roles, matricule unique facultatif → emprunteurs |
| emprunteurs | **matricule**, email unique |
| categories | **categorie** |
| localisations | **lieu**, laboratoire |
| equipements | **code**, categorie → categories, lieu → localisations |
| prets | **id**, code → equipements, matricule → emprunteurs, responsable → utilisateurs, actif_code unique calculé |
| demandes_pret | **id**, code → equipements, matricule → emprunteurs |
| listes_attente | **id**, paire unique code → equipements et matricule → emprunteurs |
| maintenances | **id**, code → equipements, technicien → utilisateurs, ouvert unique calculé |
| inventaires_physiques | **id**, jour et périmètre |
| lignes_inventaire | **session_id → inventaires_physiques, code**, attendu, passages, resultat |
| notifications | **id**, destinataire → utilisateurs, unique_ref unique |
| regles_pret | **id**, durée, plafond, blocage |
| journal_audit | **id**, auteur → utilisateurs, opération, cible |

Une ligne d’inventaire accepte un code absent du catalogue afin de conserver la preuve d’un scan inconnu. Un même appareil peut figurer dans plusieurs sessions. Les deux clés calculées des prêts et maintenances repassent à NULL après clôture. La date de retour peut être égale au début, contrairement à la date d’échéance. Un changement de libellé des référentiels se propage par cascade. L’archivage laisse les clés historiques intactes.
