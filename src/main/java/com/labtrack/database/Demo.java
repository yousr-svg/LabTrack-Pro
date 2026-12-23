package com.labtrack.database;

import com.labtrack.dao.Dao;
import java.time.LocalDate;
import org.mindrot.jbcrypt.BCrypt;

final class Demo {
  static final String ADMIN = "admin@lab.test";

  static void admin(Dao d, String pass) throws Exception {
    if (pass == null || pass.length() < 10)
      throw new IllegalArgumentException("Définir LAB_ADMIN_PASSWORD (10 caractères minimum)");
    d.run(
        "INSERT INTO utilisateurs(email,nom,secret,role_id) VALUES(?,?,?,'RESPONSABLE')",
        ADMIN,
        "Salma Idrissi",
        BCrypt.hashpw(pass, BCrypt.gensalt(11)));
  }

  static void fill(Dao d) throws Exception {
    admin(d, "LabDemo!26");
    var today = LocalDate.now();
    String[] names = {
      "Salma", "Adam", "Nour", "Amine", "Sara", "Yassine", "Lina", "Omar", "Inès", "Aya"
    };
    String[] family = {
      "Alami",
      "Tazi",
      "Bennani",
      "Idrissi",
      "Mansouri",
      "Ouazzani",
      "Alaoui",
      "Berrada",
      "Naciri",
      "Amrani"
    };
    for (int i = 0; i < 100; i++) {
      String id = "M" + (100 + i),
          name = names[i % 10] + " " + family[i / 10],
          mail = "m" + (100 + i) + "@lab.test";
      d.run(
          "INSERT INTO emprunteurs(matricule,nom,statut,email,filiere,niveau,inscription,plafond)"
              + " VALUES(?,?,?,?,?,?,?,?)",
          id,
          name,
          i < 80 ? "Étudiant" : "Enseignant",
          mail,
          i % 2 == 0 ? "IIR" : "Génie électrique",
          i < 80 ? "4e année" : "",
          today.minusYears(1),
          4);
      if (i == 0 || i == 80)
        d.run(
            "INSERT INTO utilisateurs VALUES(?,?,?,'EMPRUNTEUR',?,1)",
            mail,
            name,
            BCrypt.hashpw("LabDemo!26", BCrypt.gensalt()),
            id);
    }
    for (int i = 1; i <= 5; i++)
      d.run(
          "INSERT INTO utilisateurs VALUES(?,?,?,'TECHNICIEN',NULL,1)",
          "tech" + i + "@lab.test",
          names[i] + " " + family[i],
          BCrypt.hashpw("LabDemo!26", BCrypt.gensalt()));
    String[] cats = {
      "Portables",
      "Nano-ordinateurs",
      "Microcontrôleurs",
      "Oscilloscopes",
      "Multimètres",
      "Commutateurs",
      "Capteurs",
      "Impression 3D",
      "Robotique",
      "Routeurs",
      "Postes fixes",
      "Accessoires"
    };
    String[] products = {
      "Dell Latitude 5420",
      "Raspberry Pi 4B",
      "Arduino Uno R3",
      "Rigol DS1054Z",
      "Fluke 117",
      "Cisco Catalyst 1000",
      "Elec HC-SR04",
      "Creality Ender 3",
      "Elegoo Smart Car",
      "TP-Link Archer C6",
      "HP ProDesk 600",
      "Ugreen RJ45"
    };
    String[] specs = {
      "Core i5 · 16 Go · SSD 512 Go",
      "4 Go · ARM Cortex-A72",
      "ATmega328P · 5 V",
      "50 MHz · 4 voies",
      "600 V · True RMS",
      "8 ports Gigabit",
      "Ultrasons · 2 à 400 cm",
      "PLA · 220 × 220 mm",
      "Châssis 2 roues",
      "Wi-Fi double bande",
      "Core i7 · 32 Go",
      "Cat 6 · 2 m"
    };
    for (String c : cats) d.run("INSERT INTO categories VALUES(?)", c);
    for (int i = 0; i < 8; i++)
      d.run(
          "INSERT INTO localisations VALUES(?,?)",
          "Salle " + (201 + i),
          i < 4 ? "Informatique" : "Électronique");
    for (int i = 0; i < 156; i++) {
      int k = i % 12;
      var p = products[k].split(" ", 2);
      d.run(
          "INSERT INTO equipements VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0)",
          code(i),
          products[k],
          cats[k],
          "Salle " + (201 + i % 8),
          i >= 146 ? "Maintenance" : i >= 140 ? "Panne" : i >= 137 ? "À contrôler" : "Bon",
          p[0],
          p[1],
          "SN-" + (8100 + i),
          specs[k],
          k == 0 ? "Chargeur et housse" : "",
          today.minusDays(500 + i * 3),
          200 + 50 * k,
          k,
          today.minusDays(150 + i % 40),
          today.plusDays(i % 56 - 2));
    }
    for (int i = 0; i < 210; i++) {
      var start = today.minusDays(22 + (i * 71) % 337);
      d.run(
          "INSERT INTO prets(code,matricule,debut,echeance,retour,motif,responsable,apres)"
              + " VALUES(?,?,?,?,?,?,?,'Bon')",
          code((i * 37) % 135),
          "M" + (100 + i % 100),
          start,
          start.plusDays(9),
          start.plusDays(3 + i % 10),
          "Travaux pratiques",
          ADMIN);
    }
    for (int i = 0; i < 32; i++)
      d.run(
          "INSERT INTO prets(code,matricule,debut,echeance,motif,responsable) VALUES(?,?,?,?,?,?)",
          code(80 + i),
          "M" + (100 + i),
          today.minusDays(15),
          today.plusDays(i % 21 - 2),
          "Projet de semestre",
          ADMIN);
    for (int i = 0; i < 9; i++)
      d.run(
          "INSERT INTO demandes_pret VALUES(NULL,?,?,?,?,?,'En attente')",
          code(i + 2),
          "M" + (108 + i),
          today,
          today.plusDays(7),
          "Atelier réseau");
    for (int i = 0; i < 46; i++) {
      boolean done = i < 30;
      var start = today.minusDays(done ? 30 + i * 9 : i % 9);
      d.run(
          "INSERT INTO maintenances VALUES(NULL,?,?,?,?,?,?,?,?,?,?,DEFAULT)",
          code(done ? i : 110 + i),
          "tech" + (1 + i % 5) + "@lab.test",
          start,
          "Vérification des connecteurs",
          done ? "Connecteur usé" : "",
          "Corrective",
          done
              ? "Terminée"
              : i < 36 ? "Panne signalée" : com.labtrack.model.Domain.Etape.labels().get(1 + i % 4),
          done ? 140 + i : 0,
          done ? start.plusDays(2) : null,
          done ? "Test réussi" : "");
    }
    for (int i = 0; i < 2; i++) {
      long id =
          d.run(
              "INSERT INTO inventaires_physiques VALUES(NULL,?,'Informatique',?,'',1)",
              today.minusDays(10 + i * 30),
              "Salle " + (201 + i));
      d.run(
          "INSERT INTO lignes_inventaire SELECT ?,code,1,1,'Présent' FROM equipements WHERE lieu=?",
          id,
          "Salle " + (201 + i));
    }
    d.run(
        "INSERT INTO journal_audit(auteur,operation,cible) VALUES(?,'Initialisation','Parc de"
            + " démonstration')",
        ADMIN);
  }

  static String code(int i) {
    return "LAB-" + (1001 + i);
  }
}
