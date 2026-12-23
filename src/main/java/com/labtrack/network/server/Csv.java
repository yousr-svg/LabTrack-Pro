package com.labtrack.network.server;

import com.labtrack.dto.Row;
import com.labtrack.exception.ValidationException;
import com.labtrack.service.Lab;
import java.util.*;
import org.apache.commons.csv.*;

public class Csv {
  public static void load(Lab lab, String table, String content) throws Exception {
    var op =
        Map.of(
                "equipements",
                "AJOUT",
                "emprunteurs",
                "PERSONNE",
                "prets",
                "PRET",
                "maintenances",
                "PANNE")
            .get(table);
    var keys =
        Map.of(
                "equipements",
                "code designation categorie lieu etat",
                "emprunteurs",
                "matricule nom email statut plafond",
                "prets",
                "code matricule debut echeance",
                "maintenances",
                "code technicien jour description nature")
            .get(table);
    var seen = new HashSet<String>();
    try (var parser =
        CSVParser.parse(
            content.replaceFirst("^\uFEFF", ""),
            CSVFormat.DEFAULT
                .builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW)
                .get())) {
      ValidationException.check(
          keys != null && parser.getHeaderNames().containsAll(List.of(keys.split(" "))),
          "En-têtes manquants");
      for (var line : parser) {
        try {
          Row r = new Row();
          r.putAll(line.toMap());
          ValidationException.check(
              line.isConsistent() && seen.add(line.toMap().toString()),
              "Doublon ou ligne mal formée");
          for (String k : keys.split(" "))
            ValidationException.check(!r.s(k).isBlank(), "Champ vide : " + k);
          if (op.equals("PRET"))
            ValidationException.check(
                r.s("retour").isBlank() && Set.of("", "Actif").contains(r.s("statut")),
                "Seuls les prêts actifs sont importables");
          if (op.equals("PANNE"))
            ValidationException.check(
                r.s("fin").isBlank() && Set.of("", "Panne signalée").contains(r.s("statut")),
                "Intervention déjà avancée");
          lab.write(op, r);
        } catch (Exception e) {
          throw new ValidationException(
              "Ligne "
                  + (line.getRecordNumber() + 1)
                  + " · "
                  + (e instanceof ValidationException
                      ? e.getMessage()
                      : "Valeur, doublon ou référence invalide"));
        }
      }
      ValidationException.check(!seen.isEmpty(), "Fichier vide");
    }
  }
}
