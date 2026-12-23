# Dictionnaire et schéma relationnel
Oussama EL ALLIOUI • DINA ABOUSSALAH • MOHAMED YOUSR AOUANE

Extrait de MySQL 8.4. PRI indique une clé primaire, UNI un index unique, MUL un index non unique. Les contraintes composées et les expressions calculées sont définies dans [le DDL](../database/schema.sql).

| Table | Attribut | Type | NULL admis | Index | Référence |
|---|---|---|---|---|---|
| categories | categorie | varchar(64) | NO | PRI |  |
| demandes_pret | id | bigint | NO | PRI |  |
| demandes_pret | code | varchar(32) | NO | MUL | equipements.code |
| demandes_pret | matricule | varchar(32) | NO | MUL | emprunteurs.matricule |
| demandes_pret | creation | date | NO |  |  |
| demandes_pret | echeance | date | NO |  |  |
| demandes_pret | motif | varchar(200) | YES |  |  |
| demandes_pret | statut | varchar(16) | NO |  |  |
| emprunteurs | matricule | varchar(32) | NO | PRI |  |
| emprunteurs | nom | varchar(100) | NO |  |  |
| emprunteurs | statut | varchar(16) | NO |  |  |
| emprunteurs | email | varchar(120) | NO | UNI |  |
| emprunteurs | telephone | varchar(32) | YES |  |  |
| emprunteurs | filiere | varchar(50) | YES |  |  |
| emprunteurs | niveau | varchar(20) | YES |  |  |
| emprunteurs | inscription | date | NO |  |  |
| emprunteurs | plafond | int | NO |  |  |
| emprunteurs | actif | int | NO |  |  |
| emprunteurs | suspendu | int | NO |  |  |
| equipements | code | varchar(32) | NO | PRI |  |
| equipements | designation | varchar(100) | NO |  |  |
| equipements | categorie | varchar(64) | NO | MUL | categories.categorie |
| equipements | lieu | varchar(80) | NO | MUL | localisations.lieu |
| equipements | etat | varchar(20) | NO |  |  |
| equipements | marque | varchar(64) | YES |  |  |
| equipements | modele | varchar(64) | YES |  |  |
| equipements | serie | varchar(80) | YES |  |  |
| equipements | details | varchar(600) | YES |  |  |
| equipements | accessoires | varchar(180) | YES |  |  |
| equipements | acquisition | date | YES |  |  |
| equipements | prix | decimal(12,2) | YES |  |  |
| equipements | image | int | YES |  |  |
| equipements | dernier | date | YES |  |  |
| equipements | controle | date | YES |  |  |
| equipements | archive | int | NO |  |  |
| inventaires_physiques | id | bigint | NO | PRI |  |
| inventaires_physiques | jour | date | NO |  |  |
| inventaires_physiques | laboratoire | varchar(64) | YES |  |  |
| inventaires_physiques | lieu | varchar(80) | YES |  |  |
| inventaires_physiques | categorie | varchar(64) | YES |  |  |
| inventaires_physiques | clos | int | YES |  |  |
| journal_audit | id | bigint | NO | PRI |  |
| journal_audit | moment | timestamp | YES |  |  |
| journal_audit | auteur | varchar(120) | NO | MUL | utilisateurs.email |
| journal_audit | operation | varchar(48) | NO |  |  |
| journal_audit | cible | varchar(128) | YES |  |  |
| lignes_inventaire | session_id | bigint | NO | PRI | inventaires_physiques.id |
| lignes_inventaire | code | varchar(32) | NO | PRI |  |
| lignes_inventaire | attendu | int | NO |  |  |
| lignes_inventaire | passages | int | YES |  |  |
| lignes_inventaire | resultat | varchar(48) | NO |  |  |
| listes_attente | id | bigint | NO | PRI |  |
| listes_attente | code | varchar(32) | NO | MUL | equipements.code |
| listes_attente | matricule | varchar(32) | NO | MUL | emprunteurs.matricule |
| localisations | lieu | varchar(80) | NO | PRI |  |
| localisations | laboratoire | varchar(64) | NO |  |  |
| maintenances | id | bigint | NO | PRI |  |
| maintenances | code | varchar(32) | NO | MUL | equipements.code |
| maintenances | technicien | varchar(120) | NO | MUL | utilisateurs.email |
| maintenances | jour | date | NO |  |  |
| maintenances | description | varchar(300) | NO |  |  |
| maintenances | diagnostic | varchar(400) | YES |  |  |
| maintenances | nature | varchar(20) | NO |  |  |
| maintenances | statut | varchar(32) | NO |  |  |
| maintenances | cout | decimal(12,2) | NO |  |  |
| maintenances | fin | date | YES |  |  |
| maintenances | bilan | varchar(500) | YES |  |  |
| maintenances | ouvert | varchar(32) | YES | UNI |  |
| notifications | id | bigint | NO | PRI |  |
| notifications | destinataire | varchar(120) | NO | MUL | utilisateurs.email |
| notifications | moment | timestamp | YES |  |  |
| notifications | texte | varchar(400) | NO |  |  |
| notifications | lu | int | YES |  |  |
| notifications | unique_ref | varchar(190) | YES | UNI |  |
| prets | id | bigint | NO | PRI |  |
| prets | code | varchar(32) | NO | MUL | equipements.code |
| prets | matricule | varchar(32) | NO | MUL | emprunteurs.matricule |
| prets | debut | date | NO |  |  |
| prets | echeance | date | NO |  |  |
| prets | retour | date | YES |  |  |
| prets | motif | varchar(200) | YES |  |  |
| prets | observations | varchar(500) | YES |  |  |
| prets | responsable | varchar(120) | NO | MUL | utilisateurs.email |
| prets | avant | varchar(20) | YES |  |  |
| prets | apres | varchar(20) | YES |  |  |
| prets | demande_retour | int | YES |  |  |
| prets | prolongation | date | YES |  |  |
| prets | actif_code | varchar(32) | YES | UNI |  |
| regles_pret | id | int | NO | PRI |  |
| regles_pret | duree | int | NO |  |  |
| regles_pret | plafond | int | NO |  |  |
| regles_pret | blocage | int | NO |  |  |
| roles | role_id | varchar(16) | NO | PRI |  |
| utilisateurs | email | varchar(120) | NO | PRI |  |
| utilisateurs | nom | varchar(100) | NO |  |  |
| utilisateurs | secret | varchar(80) | NO |  |  |
| utilisateurs | role_id | varchar(16) | NO | MUL | roles.role_id |
| utilisateurs | matricule | varchar(32) | YES | UNI | emprunteurs.matricule |
| utilisateurs | actif | int | NO |  |  |
