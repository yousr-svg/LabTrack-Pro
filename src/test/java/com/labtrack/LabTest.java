package com.labtrack;

import static org.junit.jupiter.api.Assertions.*;

import com.labtrack.controller.FilesIO;
import com.labtrack.database.Database;
import com.labtrack.dto.Row;
import com.labtrack.exception.ValidationException;
import com.labtrack.model.Domain.*;
import com.labtrack.network.client.*;
import com.labtrack.network.server.*;
import com.labtrack.service.Lab;
import java.net.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;

class LabTest {
  @Test
  void requestApprovalAndReturn() throws Exception {
    var user = new Utilisateur("m180@lab.test", Role.EMPRUNTEUR, "M180");
    db.tx(d -> {
      var portal = new Lab(d, user);
      var manager = new Lab(d, admin);
      portal.write("DEMANDE", loan("LAB-1007"));
      var request = d.one("SELECT * FROM demandes_pret WHERE code='LAB-1007' AND matricule='M180' AND statut='En attente'");
      manager.write("ACCEPTER", request);
      var p = d.one("SELECT * FROM prets WHERE actif_code='LAB-1007'");
      assertEquals("M180", p.s("matricule"));
      portal.write("PROLONGER", p.with("prolongation", LocalDate.now().plusDays(10)));
      manager.write("VALIDER", p);
      portal.write("SIGNALER_RETOUR", p);
      assertTrue(d.one("SELECT * FROM prets WHERE actif_code='LAB-1007'").yes("demande_retour"));
      manager.write("RETOUR", p.with("apres", "Bon"));
      assertFalse(portal.read().containsKey("journal_audit"));
      d.db().rollback();
      return null;
    });
  }

  @Test
  void workshop() throws Exception {
    db.tx(d -> {
      String tech = "tech1@lab.test";
      var lab = new Lab(d, new Utilisateur(tech, Role.TECHNICIEN, ""));
      lab.write("PANNE", new Row("code","LAB-1010","technicien",tech,"nature","Corrective",
          "jour",LocalDate.now(),"description","Câble endommagé"));
      var task = d.one("SELECT * FROM maintenances WHERE ouvert='LAB-1010'");
      assertThrows(ValidationException.class, () -> lab.write("SUIVI",task.with("statut","Terminée")));
      for(String state:Etape.labels().subList(1,6)){
        lab.write("SUIVI",task.with("statut",state).with("diagnostic","Rupture").with("bilan","Test OK"));
      }
      assertEquals("Bon",d.one("SELECT * FROM equipements WHERE code='LAB-1010'").s("etat"));
      d.db().rollback();
      return null;
    });
  }

  @Test
  void samples() throws Exception {
    db.tx(d -> {
      for(String file:List.of("equipements","emprunteurs","prets","maintenances")){
        String csv=Files.readString(Path.of("data",file+".csv"))
            .replace("2026-12-21",LocalDate.now().toString())
            .replace("2026-12-28",LocalDate.now().plusDays(7).toString());
        Csv.load(new Lab(d,admin),file,csv);
      }
      assertFalse(d.one("SELECT * FROM prets WHERE actif_code='TP-001'").isEmpty());
      assertFalse(d.one("SELECT * FROM maintenances WHERE ouvert='TP-002'").isEmpty());
      d.db().rollback();
      return null;
    });
  }

  @Test
  void uniqueActiveLoan() {
    assertThrows(java.sql.SQLException.class, () -> db.tx(d -> {
      d.run("INSERT INTO prets(code,matricule,debut,echeance,responsable) VALUES(?,?,?,?,?)",
          "LAB-1081","M155",LocalDate.now(),LocalDate.now().plusDays(1),admin.email());
      d.db().rollback();
      return null;
    }));
  }
  static Database db;
  static Utilisateur admin = new Utilisateur("admin@lab.test", Role.RESPONSABLE, "");

  @BeforeAll
  static void init() throws Exception {
    db =
        Boolean.getBoolean("mysqlTest")
            ? new Database(
                "jdbc:mysql://127.0.0.1:3357/labtrack_tests",
                "labtrack",
                System.getenv("LAB_PASSWORD"))
            : new Database(
                "jdbc:h2:mem:lab;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
    db.init(true);
  }

  Row loan(String code) {
    return new Row("code", code, "matricule", "M155", "echeance", LocalDate.now().plusDays(4));
  }

  void act(String op, Row r) throws Exception {
    db.tx(
        d -> {
          new Lab(d, admin).write(op, r);
          return null;
        });
  }

  Row get(String sql, Object... args) throws Exception {
    return db.tx(d -> d.one(sql, args));
  }

  @Test
  void maintenance() {
    assertThrows(ValidationException.class, () -> act("PRET", loan("LAB-1147")));
  }

  @Test
  void panne() {
    assertThrows(ValidationException.class, () -> act("PRET", loan("LAB-1141")));
  }

  @Test
  void date() {
    assertThrows(
        ValidationException.class,
        () -> act("PRET", loan("LAB-1001").with("echeance", LocalDate.now())));
  }

  @Test
  void suspension() throws Exception {
    var x = loan("LAB-1001").with("matricule", "M165");
    act("SUSPENDRE", x);
    try {
      assertThrows(ValidationException.class, () -> act("PRET", x));
    } finally {
      act("SUSPENDRE", x);
    }
  }

  @Test
  void retour() throws Exception {
    for (String state : List.of("Bon", "Panne")) {
      var x = loan("LAB-1006");
      act("PRET", x);
      var p = get("SELECT id FROM prets WHERE actif_code=?", "LAB-1006").with("apres", state);
      act("RETOUR", p);
      assertThrows(ValidationException.class, () -> act("RETOUR", p));
      assertTrue(get("SELECT id FROM prets WHERE actif_code='LAB-1006'").isEmpty());
      assertEquals(state, get("SELECT etat FROM equipements WHERE code='LAB-1006'").s("etat"));
    }
    act("MODIFIER", get("SELECT * FROM equipements WHERE code='LAB-1006'").with("etat", "Bon"));
  }

  @Test
  void concurrent() throws Exception {
    var gate = new CyclicBarrier(2);
    try (var pool = Executors.newFixedThreadPool(2)) {
      Callable<Boolean> job =
          () -> {
            gate.await();
            try {
              act("PRET", loan("LAB-1002"));
              return true;
            } catch (ValidationException ex) {
              return false;
            }
          };
      var a = pool.submit(job);
      var b = pool.submit(job);
      assertNotEquals(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS));
      assertEquals(1, get("SELECT COUNT(*) n FROM prets WHERE actif_code='LAB-1002'").num("n"));
      act("RETOUR", get("SELECT id FROM prets WHERE actif_code='LAB-1002'").with("apres", "Bon"));
    }
  }

  @Test
  void inventory() throws Exception {
    act("INVENTAIRE", new Row("jour", LocalDate.now()));
    Row r = get("SELECT MAX(id) id FROM inventaires_physiques");
    act("SCAN", r.with("code", "XYZ"));
    act("SCAN", r);
    assertEquals(
        "Inconnu",
        get("SELECT * FROM lignes_inventaire WHERE session_id=? AND passages=2", r.s("id"))
            .s("resultat"));
    assertEquals(
        "Absent",
        get("SELECT * FROM lignes_inventaire WHERE session_id=? AND code='LAB-1001'", r.s("id"))
            .s("resultat"));
    assertEquals(
        "Prêt justifié",
        get("SELECT * FROM lignes_inventaire WHERE session_id=? AND code='LAB-1081'", r.s("id"))
            .s("resultat"));
  }

  @Test
  void duplicateAndRollback() throws Exception {
    assertThrows(
        java.sql.SQLException.class,
        () ->
            db.tx(
                d -> {
                  d.run("UPDATE equipements SET etat='Panne' WHERE code='LAB-1001'");
                  new Lab(d, admin)
                      .write("AJOUT", d.one("SELECT * FROM equipements WHERE code='LAB-1001'"));
                  return null;
                }));
    assertEquals("Bon", get("SELECT etat FROM equipements WHERE code='LAB-1001'").s("etat"));
  }

  @Test
  void csv() throws Exception {
    assertThrows(
        ValidationException.class,
        () ->
            db.tx(
                d -> {
                  Csv.load(
                      new Lab(d, admin),
                      "equipements",
                      "code,designation,categorie,lieu,etat\n"
                          + "ZZ,Écran,Accessoires,Salle 201,Bon\n"
                          + "QQ,Autre,Accessoires,Salle 201,Erreur");
                  return null;
                }));
    assertTrue(get("SELECT * FROM equipements WHERE code='ZZ'").isEmpty());
  }

  @Test
  void stats() throws Exception {
    var snapshot = db.tx(d -> new Lab(d, admin).read());
    assertEquals(156, snapshot.get("equipements").size());
    assertTrue(snapshot.get("prets").stream().map(Pret::new).anyMatch(Pret::overdue));
  }

  @Test
  void network() throws Exception {
    var server = new LabTrackServer(db);
    try (var socket = new ServerSocket(0, 4, InetAddress.getLoopbackAddress());
        var client = new LabTrackClient(socket.getLocalPort())) {
      Thread.startVirtualThread(
          () -> {
            try {
              while (!socket.isClosed()) {
                var s = socket.accept();
                Thread.startVirtualThread(() -> server.serve(s));
              }
            } catch (Exception ignored) {
            }
          });
      var login = new Row("email", "m100@lab.test", "secret", "incorrect");
      assertFalse(client.call("AUTH_LOGIN", login).ok());
      assertTrue(client.call("AUTH_LOGIN", login.with("secret", "LabDemo!26")).ok());
      assertFalse(client.call("PRET", loan("LAB-1001")).ok());
      client.close();
      assertThrows(java.io.IOException.class, () -> client.call("READ", new Row()));
      assertTrue(client.call("AUTH_LOGIN", login).ok());
    }
  }

  @Test
  void reports(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
    for (String ext : List.of("csv", "pdf", "xlsx")) {
      var f = dir.resolve("rapport." + ext).toFile();
      FilesIO.export(f, "Inventaire", List.of(new Row("code", "Écran")));
      assertTrue(f.length() > 10);
    }
  }
}
