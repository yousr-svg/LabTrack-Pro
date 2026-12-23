CREATE TABLE IF NOT EXISTS roles (role_id VARCHAR(16) PRIMARY KEY) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS categories (categorie VARCHAR(64) PRIMARY KEY) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS localisations (lieu VARCHAR(80) PRIMARY KEY, laboratoire VARCHAR(64) NOT NULL) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS emprunteurs (
 matricule VARCHAR(32) PRIMARY KEY, nom VARCHAR(100) NOT NULL, statut VARCHAR(16) NOT NULL CHECK(statut IN ('Étudiant','Enseignant')),
 email VARCHAR(120) NOT NULL UNIQUE, telephone VARCHAR(32), filiere VARCHAR(50), niveau VARCHAR(20),
 inscription DATE NOT NULL, plafond INT NOT NULL CHECK(plafond>0), actif INT DEFAULT 1 NOT NULL, suspendu INT DEFAULT 0 NOT NULL) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS utilisateurs (
 email VARCHAR(120) PRIMARY KEY, nom VARCHAR(100) NOT NULL, secret VARCHAR(80) NOT NULL,
 role_id VARCHAR(16) NOT NULL, matricule VARCHAR(32) UNIQUE, actif INT DEFAULT 1 NOT NULL,
 FOREIGN KEY(role_id) REFERENCES roles(role_id), FOREIGN KEY(matricule) REFERENCES emprunteurs(matricule)) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS equipements (
 code VARCHAR(32) PRIMARY KEY, designation VARCHAR(100) NOT NULL, categorie VARCHAR(64) NOT NULL,
 lieu VARCHAR(80) NOT NULL, etat VARCHAR(20) NOT NULL CHECK(etat IN ('Bon','Panne','Maintenance','À contrôler')),
 marque VARCHAR(64), modele VARCHAR(64), serie VARCHAR(80), details VARCHAR(600), accessoires VARCHAR(180),
 acquisition DATE, prix DECIMAL(12,2) CHECK(prix>=0), image INT, dernier DATE, controle DATE, archive INT NOT NULL DEFAULT 0,
 FOREIGN KEY(categorie) REFERENCES categories(categorie) ON UPDATE CASCADE,
 FOREIGN KEY(lieu) REFERENCES localisations(lieu) ON UPDATE CASCADE) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS regles_pret (
 id INT PRIMARY KEY, duree INT NOT NULL CHECK(duree>0), plafond INT NOT NULL CHECK(plafond>0), blocage INT NOT NULL) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS prets (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(32) NOT NULL, matricule VARCHAR(32) NOT NULL,
 debut DATE NOT NULL, echeance DATE NOT NULL, retour DATE, motif VARCHAR(200), observations VARCHAR(500),
 responsable VARCHAR(120) NOT NULL, avant VARCHAR(20) DEFAULT 'Bon', apres VARCHAR(20), demande_retour INT DEFAULT 0,
 prolongation DATE, actif_code VARCHAR(32) GENERATED ALWAYS AS (CASE WHEN retour IS NULL THEN code ELSE NULL END) UNIQUE,
 FOREIGN KEY(code) REFERENCES equipements(code), FOREIGN KEY(matricule) REFERENCES emprunteurs(matricule),
 FOREIGN KEY(responsable) REFERENCES utilisateurs(email), CHECK(echeance>debut), CHECK(retour IS NULL OR retour>=debut)) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS demandes_pret (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(32) NOT NULL, matricule VARCHAR(32) NOT NULL,
 creation DATE NOT NULL, echeance DATE NOT NULL, motif VARCHAR(200), statut VARCHAR(16) NOT NULL,
 FOREIGN KEY(code) REFERENCES equipements(code), FOREIGN KEY(matricule) REFERENCES emprunteurs(matricule)) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS listes_attente (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(32) NOT NULL, matricule VARCHAR(32) NOT NULL, UNIQUE(code,matricule),
 FOREIGN KEY(code) REFERENCES equipements(code), FOREIGN KEY(matricule) REFERENCES emprunteurs(matricule)) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS maintenances (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(32) NOT NULL, technicien VARCHAR(120) NOT NULL, jour DATE NOT NULL,
 description VARCHAR(300) NOT NULL, diagnostic VARCHAR(400), nature VARCHAR(20) NOT NULL, statut VARCHAR(32) NOT NULL,
 cout DECIMAL(12,2) NOT NULL CHECK(cout>=0), fin DATE, bilan VARCHAR(500),
 ouvert VARCHAR(32) GENERATED ALWAYS AS (CASE WHEN fin IS NULL THEN code ELSE NULL END) UNIQUE,
 FOREIGN KEY(code) REFERENCES equipements(code), FOREIGN KEY(technicien) REFERENCES utilisateurs(email), CHECK(fin IS NULL OR fin>=jour)) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS inventaires_physiques (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, jour DATE NOT NULL, laboratoire VARCHAR(64), lieu VARCHAR(80), categorie VARCHAR(64), clos INT DEFAULT 0) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS lignes_inventaire (
 session_id BIGINT NOT NULL, code VARCHAR(32) NOT NULL, attendu INT NOT NULL, passages INT DEFAULT 0,
 resultat VARCHAR(48) NOT NULL, PRIMARY KEY(session_id,code), FOREIGN KEY(session_id) REFERENCES inventaires_physiques(id)) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS notifications (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, destinataire VARCHAR(120) NOT NULL, moment TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 texte VARCHAR(400) NOT NULL, lu INT DEFAULT 0, unique_ref VARCHAR(190) UNIQUE, FOREIGN KEY(destinataire) REFERENCES utilisateurs(email)) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS journal_audit (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, moment TIMESTAMP DEFAULT CURRENT_TIMESTAMP, auteur VARCHAR(120) NOT NULL,
 operation VARCHAR(48) NOT NULL, cible VARCHAR(128), FOREIGN KEY(auteur) REFERENCES utilisateurs(email)) ENGINE=InnoDB;
