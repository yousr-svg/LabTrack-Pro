package com.labtrack.service;

import static com.labtrack.exception.ValidationException.check;
import static com.labtrack.model.Domain.STATES;

import com.labtrack.dao.Dao;
import com.labtrack.dto.Row;
import com.labtrack.model.Domain.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.mindrot.jbcrypt.BCrypt;

public record Lab(Dao d, Utilisateur u) {
  static final String EQUIP =
      "SELECT e.*,CASE WHEN p.id IS NOT NULL THEN 'Emprunté' WHEN e.etat='Bon' THEN 'Disponible'"
          + " ELSE e.etat END disponibilite FROM equipements e LEFT JOIN prets p ON"
          + " e.code=p.actif_code ";

  public Map<String, List<Row>> read() throws Exception {
    Map<String, List<Row>> m = new HashMap<>();
    m.put(
        "profil",
        d.list("SELECT nom,email,role_id,matricule FROM utilisateurs WHERE email=?", u.email()));
    m.put("equipements", d.list(EQUIP + "WHERE archive=0 ORDER BY code"));
    for (String t : List.of("categories", "localisations", "regles_pret"))
      m.put(t, d.list("SELECT * FROM " + t + " ORDER BY 1"));
    m.put(
        "notifications",
        d.list(
            "SELECT * FROM notifications WHERE destinataire=? ORDER BY id DESC LIMIT 200",
            u.email()));
    if (!u.borrower()) {
      m.put("maintenances", d.list("SELECT * FROM maintenances ORDER BY jour DESC"));
      m.put(
          "utilisateurs",
          d.list(
              "SELECT email,nom,role_id,actif FROM utilisateurs"
                  + (u.admin() ? "" : " WHERE role_id='TECHNICIEN'")));
    }
    if (u.admin())
      for (String t : List.of("inventaires_physiques", "lignes_inventaire", "journal_audit"))
        m.put(t, d.list("SELECT * FROM " + t + " ORDER BY 1 DESC"));
    if (u.admin() || u.borrower())
      for (String t : List.of("emprunteurs", "prets", "demandes_pret", "listes_attente")) {
        String sql = "SELECT * FROM " + t;
        m.put(
            t,
            u.admin()
                ? d.list(sql + " ORDER BY 1 DESC")
                : d.list(sql + " WHERE matricule=? ORDER BY 1 DESC", u.matricule()));
      }
    return m;
  }

  void lock(String c, boolean loan) throws Exception {
    Row e = d.one("SELECT * FROM equipements WHERE code=? AND archive=0 FOR UPDATE", c);
    check(!e.isEmpty(), "Code inconnu ou archivé");
    check(
        d.one("SELECT id FROM prets WHERE actif_code=?", c).isEmpty(), "Équipement déjà emprunté");
    check(
        d.one("SELECT id FROM maintenances WHERE ouvert=?", c).isEmpty()
            && (!loan || e.s("etat").equals("Bon")),
        "Matériel indisponible");
  }

  void available(String c, String b, LocalDate start, LocalDate end) throws Exception {
    lock(c, true);
    var person = new Emprunteur(d.one("SELECT * FROM emprunteurs WHERE matricule=? FOR UPDATE", b));
    var rule = d.one("SELECT * FROM regles_pret");
    check(person.actif() && !person.suspendu(), "Emprunteur non éligible");
    var active =
        d.list("SELECT * FROM prets WHERE matricule=? AND retour IS NULL", b).stream()
            .map(Pret::new)
            .toList();
    check(active.size() < Math.min(rule.num("plafond"), person.plafond()), "Plafond atteint");
    check(!rule.yes("blocage") || active.stream().noneMatch(Pret::overdue), "Retour en retard");
    check(
        end != null
            && !start.isAfter(LocalDate.now())
            && end.isAfter(start)
            && !end.isAfter(start.plusDays(rule.num("duree"))),
        "Dates incompatibles avec la règle de prêt");
  }

  void note(String mat, String msg) throws Exception {
    if (mat == null)
      d.run(
          "INSERT INTO notifications(destinataire,texte) SELECT email,? FROM utilisateurs WHERE"
              + " role_id='RESPONSABLE'",
          msg);
    else
      d.run(
          "INSERT INTO notifications(destinataire,texte) SELECT email,? FROM utilisateurs WHERE"
              + " matricule=?",
          msg,
          mat);
  }

  public void write(String op, Row r) throws Exception {
    String c = r.s("code").strip().toUpperCase(Locale.ROOT),
        b = u.borrower() ? u.matricule() : r.s("matricule"),
        id = r.s("id");
    LocalDate now = LocalDate.now(), end = r.date("echeance");
    check(
        u.admin()
            || op.equals("LU")
            || (u.borrower()
                ? Set.of("DEMANDE", "ATTENTE", "SIGNALER_RETOUR", "PROLONGER").contains(op)
                : Set.of("PANNE", "SUIVI").contains(op)),
        "Accès refusé");
    switch (op) {
      case "LU" -> {
        d.run("UPDATE notifications SET lu=1 WHERE destinataire=?", u.email());
        return;
      }
      case "CATEGORIE" -> d.run("INSERT INTO categories VALUES(?)", required(r, "categorie"));
      case "LIEU" ->
          d.run(
              "INSERT INTO localisations VALUES(?,?)",
              required(r, "lieu"),
              required(r, "laboratoire"));
      case "REGLES" ->
          d.run(
              "UPDATE regles_pret SET duree=?,plafond=?,blocage=? WHERE id=1",
              r.num("duree"),
              r.num("plafond"),
              r.yes("blocage") ? 1 : 0);
      case "COMPTE" -> {
        String pass = required(r, "secret");
        check(pass.length() >= 10 && pass.length() <= 60, "Mot de passe de 10 à 60 caractères");
        Role role = Role.valueOf(required(r, "role_id"));
        d.run(
            "INSERT INTO utilisateurs VALUES(?,?,?,?,?,1)",
            email(r),
            required(r, "nom"),
            BCrypt.hashpw(pass, BCrypt.gensalt(11)),
            role.name(),
            role == Role.EMPRUNTEUR ? required(r, "matricule") : null);
      }
      case "ACCES" -> {
        check(!u.email().equalsIgnoreCase(email(r)), "Compte connecté");
        d.run("UPDATE utilisateurs SET actif=1-actif WHERE email=?", email(r));
      }
      case "PERSONNE", "MODIFIER_PERSONNE" -> {
        check(b.matches("[A-Za-z0-9_-]{1,32}"), "Matricule invalide");
        if (op.equals("PERSONNE"))
          d.run(
              "INSERT INTO emprunteurs(matricule,nom,email,statut,inscription,plafond)"
                  + " VALUES(?,?,?,?,?,?)",
              b,
              required(r, "nom"),
              email(r),
              r.s("statut"),
              now,
              r.num("plafond"));
        d.run(
            "UPDATE emprunteurs SET nom=?,email=?,statut=?,telephone=?,filiere=?,niveau=?,plafond=?"
                + " WHERE matricule=?",
            required(r, "nom"),
            email(r),
            r.s("statut"),
            r.s("telephone"),
            r.s("filiere"),
            r.s("niveau"),
            r.num("plafond"),
            b);
      }
      case "SUSPENDRE" -> d.run("UPDATE emprunteurs SET suspendu=1-suspendu WHERE matricule=?", b);
      case "AJOUT", "MODIFIER" -> {
        check(
            c.matches("[A-Z0-9_-]{1,32}") && STATES.contains(r.s("etat")), "Code ou état invalide");
        if (op.equals("AJOUT"))
          d.run(
              "INSERT INTO equipements(code,designation,categorie,lieu,etat) VALUES(?,?,?,?,?)",
              c,
              required(r, "designation"),
              r.s("categorie"),
              r.s("lieu"),
              r.s("etat"));
        else lock(c, false);
        d.run(
            "UPDATE equipements SET"
                + " designation=?,categorie=?,lieu=?,etat=?,marque=?,modele=?,serie=?,details=?,accessoires=?,acquisition=?,prix=?,image=?,controle=?"
                + " WHERE code=?",
            required(r, "designation"),
            r.s("categorie"),
            r.s("lieu"),
            r.s("etat"),
            r.s("marque"),
            r.s("modele"),
            r.s("serie"),
            r.s("details"),
            r.s("accessoires"),
            r.date("acquisition"),
            r.s("prix").isBlank() ? null : new BigDecimal(r.s("prix")),
            r.s("image").isEmpty() ? null : r.num("image"),
            r.date("controle"),
            c);
      }
      case "ARCHIVER" -> {
        lock(c, false);
        d.run("UPDATE equipements SET archive=1 WHERE code=?", c);
      }
      case "ATTENTE" -> d.run("INSERT INTO listes_attente(code,matricule) VALUES(?,?)", c, b);
      case "DEMANDE", "PRET", "VERIFIER", "ACCEPTER", "REFUSER" -> {
        if (op.equals("ACCEPTER") || op.equals("REFUSER")) {
          r =
              d.one(
                  "SELECT * FROM demandes_pret WHERE id=? AND statut='En attente' FOR UPDATE", id);
          check(!r.isEmpty(), "Demande déjà traitée");
          c = r.s("code");
          b = r.s("matricule");
          end = r.date("echeance");
          d.run(
              "UPDATE demandes_pret SET statut=? WHERE id=?",
              op.equals("ACCEPTER") ? "Acceptée" : "Refusée",
              id);
          note(b, c + " · " + op);
          if (op.equals("REFUSER")) break;
        }
        LocalDate start = op.equals("PRET") && r.date("debut") != null ? r.date("debut") : now;
        available(c, b, start, end);
        if (op.equals("VERIFIER")) return;
        if (op.equals("DEMANDE")) {
          check(
              d.one(
                      "SELECT id FROM demandes_pret WHERE code=? AND matricule=? AND statut='En"
                          + " attente'",
                      c,
                      b)
                  .isEmpty(),
              "Demande déjà envoyée");
          d.run(
              "INSERT INTO demandes_pret VALUES(NULL,?,?,?,?,?,'En attente')",
              c,
              b,
              now,
              end,
              r.s("motif"));
          note(null, "Demande · " + c);
        } else {
          d.run(
              "INSERT INTO prets(code,matricule,debut,echeance,motif,responsable)"
                  + " VALUES(?,?,?,?,?,?)",
              c,
              b,
              start,
              end,
              r.s("motif"),
              u.email());
          d.run("DELETE FROM listes_attente WHERE code=? AND matricule=?", c, b);
          note(b, "Prêt · " + c + " jusqu’au " + end);
        }
      }
      case "SIGNALER_RETOUR", "PROLONGER", "RETOUR", "VALIDER", "REJETER" -> {
        Row p = d.one("SELECT * FROM prets WHERE id=? AND retour IS NULL FOR UPDATE", id);
        check(
            !p.isEmpty() && (u.admin() || p.s("matricule").equals(b)), "Prêt clos ou inaccessible");
        c = p.s("code");
        b = p.s("matricule");
        if (op.equals("RETOUR")) {
          String state = required(r, "apres");
          check(STATES.contains(state), "État invalide");
          d.run(
              "UPDATE prets SET retour=?,apres=?,observations=?,prolongation=NULL,demande_retour=0"
                  + " WHERE id=?",
              now,
              state,
              r.s("observations"),
              id);
          d.run("UPDATE equipements SET etat=? WHERE code=?", state, c);
          note(b, "Retour enregistré · " + c);
          if (state.equals("Bon"))
            for (Row w : d.list("SELECT matricule FROM listes_attente WHERE code=? ORDER BY id", c))
              note(w.s("matricule"), c + " disponible");
          else note(null, c + " · " + state);
        } else if (op.equals("SIGNALER_RETOUR")) {
          d.run("UPDATE prets SET demande_retour=1 WHERE id=?", id);
          note(null, "Retour à valider · " + c);
        } else if (op.equals("REJETER")) {
          d.run("UPDATE prets SET prolongation=NULL WHERE id=?", id);
          note(b, "Prolongation refusée · " + c);
        } else {
          LocalDate date = op.equals("VALIDER") ? p.date("prolongation") : r.date("prolongation");
          check(
              date != null
                  && date.isAfter(p.date("echeance"))
                  && !date.isAfter(
                      p.date("debut")
                          .plusDays(d.one("SELECT duree FROM regles_pret").num("duree"))),
              "Prolongation invalide");
          d.run(
              u.admin()
                  ? "UPDATE prets SET echeance=?,prolongation=NULL WHERE id=?"
                  : "UPDATE prets SET prolongation=? WHERE id=?",
              date,
              id);
          note(u.admin() ? b : null, "Prolongation · " + c + " · " + date);
        }
      }
      case "PANNE", "SUIVI" -> {
        var stages = Etape.labels();
        String state = r.s("statut"), tech = required(r, "technicien");
        check(
            !d.one(
                    "SELECT email FROM utilisateurs WHERE email=? AND role_id='TECHNICIEN' AND"
                        + " actif=1",
                    tech)
                .isEmpty(),
            "Technicien inconnu");
        if (op.equals("PANNE")) {
          lock(c, false);
          state = stages.getFirst();
          check(
              List.of("Préventive", "Corrective").contains(r.s("nature")) && r.date("jour") != null,
              "Type ou date invalide");
          d.run(
              "INSERT INTO maintenances(code,technicien,jour,description,nature,statut,cout)"
                  + " VALUES(?,?,?,?,?,?,0)",
              c,
              tech,
              r.date("jour"),
              required(r, "description"),
              r.s("nature"),
              state);
          note(null, c + " · " + r.s("description"));
        } else {
          Row old = d.one("SELECT * FROM maintenances WHERE id=? AND fin IS NULL FOR UPDATE", id);
          check(!old.isEmpty(), "Intervention clôturée");
          c = old.s("code");
          int diff = stages.indexOf(state) - stages.indexOf(old.s("statut"));
          check(diff == 0 || diff == 1, "Passer à la prochaine étape");
          boolean done = state.equals("Terminée");
          if (done) {
            required(r, "bilan");
            required(r, "diagnostic");
            note(null, "Maintenance terminée · " + c);
          }
          d.run(
              "UPDATE maintenances SET statut=?,technicien=?,diagnostic=?,cout=?,bilan=?,fin=?"
                  + " WHERE id=?",
              state,
              tech,
              r.s("diagnostic"),
              new BigDecimal(r.s("cout")),
              r.s("bilan"),
              done ? now : null,
              id);
        }
        if (state.equals("Terminée"))
          d.run(
              "UPDATE equipements SET etat='Bon',dernier=?,controle=? WHERE code=?",
              now,
              now.plusMonths(6),
              c);
        else
          d.run(
              "UPDATE equipements SET etat=? WHERE code=?",
              state.equals(stages.getFirst()) && r.s("nature").equals("Corrective")
                  ? "Panne"
                  : "Maintenance",
              c);
      }
      case "INVENTAIRE" -> {
        long key =
            d.run(
                "INSERT INTO inventaires_physiques VALUES(NULL,?,?,?,?,0)",
                r.date("jour"),
                r.s("laboratoire"),
                r.s("lieu"),
                r.s("categorie"));
        var rows =
            d.list(
                EQUIP
                    + "JOIN localisations l ON e.lieu=l.lieu WHERE archive=0 AND (?='' OR e.lieu=?)"
                    + " AND (?='' OR e.categorie=?) AND (?='' OR l.laboratoire=?)",
                r.s("lieu"),
                r.s("lieu"),
                r.s("categorie"),
                r.s("categorie"),
                r.s("laboratoire"),
                r.s("laboratoire"));
        check(!rows.isEmpty(), "Périmètre vide");
        for (Row e : rows)
          d.run(
              "INSERT INTO lignes_inventaire VALUES(?,?,1,0,?)",
              key,
              e.s("code"),
              e.s("disponibilite").equals("Emprunté") ? "Prêt justifié" : "Absent");
        id = "" + key;
      }
      case "SCAN", "CLOTURE" -> {
        var session =
            d.one("SELECT * FROM inventaires_physiques WHERE id=? AND clos=0 FOR UPDATE", id);
        check(!session.isEmpty(), "Inventaire clos");
        if (op.equals("CLOTURE")) {
          if (!d.one(
                  "SELECT code FROM lignes_inventaire WHERE session_id=? AND resultat='Absent'", id)
              .isEmpty()) note(null, "Inventaire incomplet · " + id);
          d.run("UPDATE inventaires_physiques SET clos=1 WHERE id=?", id);
          break;
        }
        check(c.matches("[A-Z0-9_-]{1,32}"), "Code invalide");
        Row line = d.one("SELECT * FROM lignes_inventaire WHERE session_id=? AND code=?", id, c);
        Row item = d.one(EQUIP + "WHERE e.code=?", c);
        if (line.isEmpty())
          d.run(
              "INSERT INTO lignes_inventaire VALUES(?,?,0,1,?)",
              id,
              c,
              item.isEmpty()
                  ? "Inconnu"
                  : !session.s("lieu").isBlank() && !item.s("lieu").equals(session.s("lieu"))
                      ? "Mal localisé"
                      : "Hors périmètre");
        else
          d.run(
              "UPDATE lignes_inventaire SET passages=passages+1,resultat=? WHERE session_id=? AND"
                  + " code=?",
              line.yes("attendu")
                  ? (item.s("disponibilite").equals("Disponible") ? "Présent" : "À contrôler")
                  : line.s("resultat"),
              id,
              c);
      }
      default -> throw new IllegalArgumentException();
    }
    d.run(
        "INSERT INTO journal_audit(auteur,operation,cible) VALUES(?,?,?)",
        u.email(),
        op,
        !c.isBlank() ? c : !id.isBlank() ? id : !b.isBlank() ? b : r.s("email"));
  }

  static String required(Row r, String key) {
    String v = r.s(key).strip();
    check(!v.isEmpty(), "Champ obligatoire : " + key);
    return v;
  }

  static String email(Row r) {
    String v = required(r, "email");
    check(v.matches("[^ @]+@[^ @]+[.][^ @]+"), "Adresse invalide");
    return v;
  }
}
