package com.labtrack.model;

import com.labtrack.dto.Row;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public final class Domain {
  public enum Role {
    RESPONSABLE,
    TECHNICIEN,
    EMPRUNTEUR
  }

  public enum Etat {
    BON,
    PANNE,
    MAINTENANCE,
    CONTROLE
  }

  public enum Etape {
    PANNE("Panne signalée"),
    DIAGNOSTIC("Diagnostic"),
    ATTENTE("En attente"),
    REPARATION("Réparation"),
    CONTROLE("Contrôle"),
    TERMINEE("Terminée");
    public final String label;

    Etape(String s) {
      label = s;
    }

    public static List<String> labels() {
      return Arrays.stream(values()).map(e -> e.label).toList();
    }
  }

  public record Utilisateur(String email, Role role, String matricule) {
    public boolean admin() {
      return role == Role.RESPONSABLE;
    }

    public boolean borrower() {
      return role == Role.EMPRUNTEUR;
    }
  }

  public record Equipement(
      String code,
      String designation,
      String categorie,
      String lieu,
      String etat,
      String disponibilite) {
    public Equipement(Row r) {
      this(
          r.s("code"),
          r.s("designation"),
          r.s("categorie"),
          r.s("lieu"),
          r.s("etat"),
          r.s("disponibilite"));
    }
  }

  public record Pret(
      String code, String matricule, LocalDate debut, LocalDate echeance, LocalDate retour) {
    public Pret(Row r) {
      this(r.s("code"), r.s("matricule"), r.date("debut"), r.date("echeance"), r.date("retour"));
    }

    public boolean overdue() {
      return retour == null && echeance.isBefore(LocalDate.now());
    }
  }

  public record Emprunteur(String matricule, boolean actif, boolean suspendu, int plafond) {
    public Emprunteur(Row r) {
      this(r.s("matricule"), r.yes("actif"), r.yes("suspendu"), r.num("plafond"));
    }
  }

  public record Maintenance(String code, LocalDate jour, BigDecimal cout, String statut) {
    public Maintenance(Row r) {
      this(r.s("code"), r.date("jour"), new BigDecimal(r.s("cout")), r.s("statut"));
    }
  }

  public static final List<String> STATES = List.of("Bon", "Panne", "Maintenance", "À contrôler");
}
