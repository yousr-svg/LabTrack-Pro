package com.labtrack.controller;

import static java.util.stream.Collectors.*;

import atlantafx.base.theme.*;
import com.labtrack.dto.Row;
import com.labtrack.model.Domain.*;
import com.labtrack.network.client.LabTrackClient;
import java.io.*;
import java.nio.file.Files;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.prefs.Preferences;
import java.util.stream.*;
import javafx.animation.*;
import javafx.application.*;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.*;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

public class Desktop {
  @FXML StackPane root;
  @FXML BorderPane shell;
  @FXML VBox nav, page;
  @FXML HBox bar;
  @FXML ScrollPane scroll;
  Stage stage;
  LabTrackClient client = new LabTrackClient();
  ExecutorService io = Executors.newSingleThreadExecutor(Thread.ofVirtual().factory());
  Preferences prefs = Preferences.userNodeForPackage(Desktop.class);
  Map<String, List<Row>> data = Map.of();
  Map<String, Equipement> index = new LinkedHashMap<>();
  Image sprite = new Image(getClass().getResource("/images/catalogue.png").toString(), true);
  boolean admin, student, small, light, grid = true, busy, online;
  int current, offset;
  long version;
  String query = "", filter = "", category = "", place = "", session = "", period = "Année";
  LocalDate from = LocalDate.now().minusYears(1), to = LocalDate.now();
  String[] pages = {
    "Tableau de bord",
    "Équipements",
    "Prêts et retours",
    "Demandes",
    "Emprunteurs",
    "Maintenance",
    "Inventaire physique",
    "Calendrier",
    "Notifications",
    "Journal d’activité",
    "Administration",
    "Assistant local",
    "À propos"
  };
  String[] icons = {
    "grid",
    "monitor",
    "repeat",
    "inbox",
    "users",
    "tool",
    "clipboard",
    "calendar",
    "bell",
    "activity",
    "settings",
    "message-circle",
    "info"
  };

  List<Row> rows(String k) {
    return data.getOrDefault(k, List.of());
  }

  List<Row> items() {
    return rows("equipements");
  }

  List<Row> loans() {
    return rows("prets");
  }

  List<Row> repairs() {
    return rows("maintenances");
  }

  boolean active(Row p) {
    return p.s("retour").isBlank();
  }

  boolean late(Row p) {
    return new Pret(p).overdue();
  }

  List<String> values(String t, String k) {
    return rows(t).stream().map(x -> x.s(k)).distinct().sorted().toList();
  }

  <T extends Node> T style(T n, String css) {
    if (!css.isBlank()) n.getStyleClass().add(css);
    return n;
  }

  Label label(Object s, String css) {
    return style(new Label(String.valueOf(s)), css);
  }

  Label sub(Object s) {
    return label(s, "muted");
  }

  Label h(Object s) {
    return label(s, "heading");
  }

  FontIcon icon(String name) {
    var i = new FontIcon("fth-" + name);
    i.setIconSize(17);
    return i;
  }

  Button btn(String text, String ic, Runnable action) {
    Button b = new Button(text);
    if (!ic.isBlank()) b.setGraphic(icon(ic));
    b.setOnAction(e -> action.run());
    return b;
  }

  Button primary(String text, Runnable action) {
    return style(btn(text, "plus", action), "primary");
  }

  HBox line(Node... nodes) {
    var box = new HBox(12, nodes);
    box.setAlignment(Pos.CENTER_LEFT);
    return box;
  }

  VBox card(Node... nodes) {
    return style(new VBox(12, nodes), "card");
  }

  <T extends Region> T grow(T n) {
    HBox.setHgrow(n, Priority.ALWAYS);
    n.setMaxWidth(Double.MAX_VALUE);
    return n;
  }

  Region gap() {
    return grow(new Region());
  }

  void fade(Node n) {
    var f = new FadeTransition(Duration.millis(230), n);
    f.setFromValue(.78);
    f.setToValue(1);
    f.play();
  }

  void toast(String s) {
    Label l = style(label(s, "card"), "heading");
    l.setWrapText(true);
    l.setMaxWidth(550);
    StackPane.setAlignment(l, Pos.BOTTOM_CENTER);
    StackPane.setMargin(l, new Insets(30));
    root.getChildren().add(l);
    fade(l);
    var p = new PauseTransition(Duration.seconds(4));
    p.setOnFinished(e -> root.getChildren().remove(l));
    p.play();
  }

  void theme() {
    Application.setUserAgentStylesheet(
        (light ? new PrimerLight() : new PrimerDark()).getUserAgentStylesheet());
    root.getStyleClass().remove("light");
    if (light) style(root, "light");
    fade(root);
  }

  public void start(Stage s) {
    stage = s;
    theme();
    login();
    s.getScene()
        .setOnKeyPressed(
            e -> {
              if (online && e.isControlDown() && e.getCode() == KeyCode.K) palette();
            });
    var timer =
        new Timeline(
            new KeyFrame(
                Duration.seconds(3),
                e -> {
                  if (online && !busy) request("PING", new Row("version", version), null);
                }));
    timer.setCycleCount(Animation.INDEFINITE);
    timer.play();
    s.setOnCloseRequest(
        e -> {
          io.shutdownNow();
          try {
            client.close();
          } catch (Exception ignored) {
          }
        });
  }

  void login() {
    online = false;
    data = Map.of();
    index.clear();
    session = "";
    version = 0;
    current = 0;
    var email = new TextField(prefs.get("email", ""));
    email.setPromptText("nom@lab.test");
    var pass = new PasswordField();
    var visible = new TextField();
    visible.textProperty().bindBidirectional(pass.textProperty());
    var fields = new StackPane(pass);
    var eye =
        btn(
            "",
            "eye",
            () ->
                fields.getChildren().setAll(fields.getChildren().contains(pass) ? visible : pass));
    var remember = new CheckBox("Mémoriser mon identifiant");
    remember.setSelected(!email.getText().isEmpty());
    var submit =
        style(
            btn(
                "Se connecter",
                "arrow-right",
                () -> {
                  prefs.put("email", remember.isSelected() ? email.getText() : "");
                  client = new LabTrackClient();
                  request(
                      "AUTH_LOGIN",
                      new Row("email", email.getText().strip(), "secret", pass.getText()),
                      () -> go(0));
                }),
            "primary");
    submit.setMaxWidth(Double.MAX_VALUE);
    submit.setDefaultButton(true);
    var form =
        new VBox(
            16,
            label("Connexion", "title"),
            sub("Accédez à votre espace de laboratoire"),
            h("Adresse e-mail"),
            email,
            h("Mot de passe"),
            line(grow(fields), eye),
            remember,
            submit,
            sub("EMSI    /    4IIR6     •     Java avancée"));
    form.setPadding(new Insets(40));
    form.setPrefWidth(430);
    form.setAlignment(Pos.CENTER_LEFT);
    var hero =
        style(
            new VBox(
                23,
                line(icon("box"), label("LabTrack Pro", "brand")),
                sub("INTELLIGENT LABORATORY MANAGEMENT SYSTEM"),
                new Region(),
                label("Le laboratoire,\nen un coup d’œil.", "title"),
                line(photo(0, 112), photo(2, 112)),
                line(photo(3, 112), photo(8, 112))),
            "hero");
    hero.setAlignment(Pos.CENTER_LEFT);
    var container = line(hero, form);
    container.setMaxSize(930, 530);
    root.getChildren().setAll(container);
    fade(container);
  }

  void request(String op, Row args, Runnable done) {
    if (busy) {
      toast("Traitement en cours, réessayez dans un instant");
      return;
    }
    boolean ping = op.equals("PING");
    busy = true;
    var progress = new ProgressIndicator();
    progress.setMaxSize(44, 44);
    if (!ping) root.getChildren().add(progress);
    var conn = client;
    CompletableFuture.supplyAsync(
            () -> {
              try {
                return conn.call(op, args);
              } catch (Exception e) {
                throw new CompletionException(e);
              }
            },
            io)
        .whenComplete(
            (reply, err) ->
                Platform.runLater(
                    () -> {
                      busy = false;
                      root.getChildren().remove(progress);
                      if (conn != client) return;
                      if (err != null) {
                        login();
                        toast(
                            "Serveur inaccessible. Vérifiez la connexion, puis reconnectez-vous.");
                        return;
                      }
                      if (!reply.ok()) {
                        if (reply.message().contains("expirée")) login();
                        toast(reply.message());
                        return;
                      }
                      version = reply.version();
                      if (reply.data() != null) {
                        var previous = data;
                        data = reply.data();
                        online = true;
                        var role = rows("profil").getFirst().s("role_id");
                        admin = role.equals("RESPONSABLE");
                        student = role.equals("EMPRUNTEUR");
                        index =
                            items().stream()
                                .map(Equipement::new)
                                .collect(toMap(Equipement::code, x -> x));
                        if (!root.getChildren().contains(shell)) root.getChildren().setAll(shell);
                        if (done == null) {
                          if (!ping || !data.equals(previous)) render();
                          if (!ping && !op.equals("READ")) toast("Opération enregistrée");
                        }
                      }
                      if (done != null) done.run();
                    }));
  }

  void send(String op, Row args) {
    request(op, args, null);
  }

  boolean allowed(int i) {
    return admin
        || (student ? Set.of(0, 1, 2, 3, 7, 8, 11, 12) : Set.of(0, 1, 5, 7, 8, 11, 12)).contains(i);
  }

  void go(int i) {
    current = i;
    offset = 0;
    query = category = place = filter = "";
    scroll.setVvalue(0);
    render();
    fade(page);
  }

  void palette() {
    ChoiceDialog<String> d =
        new ChoiceDialog<>(
            pages[current],
            IntStream.range(0, pages.length)
                .filter(this::allowed)
                .mapToObj(i -> pages[i])
                .toList());
    d.initOwner(stage);
    d.setHeaderText("Aller à…");
    d.showAndWait().ifPresent(x -> go(Arrays.asList(pages).indexOf(x)));
  }

  void render() {
    Row profile = rows("profil").getFirst();
    nav.getChildren().clear();
    nav.setPrefWidth(small ? 78 : 230);
    for (int i = 0; i < pages.length; i++)
      if (allowed(i)) {
        int j = i;
        Button b = btn(small ? "" : pages[i], icons[i], () -> go(j));
        b.setTooltip(new Tooltip(pages[i]));
        b.setMaxWidth(Double.MAX_VALUE);
        if (i == current) style(b, "active");
        nav.getChildren().add(b);
      }
    var out =
        btn(
            small ? "" : "Déconnexion",
            "log-out",
            () -> {
              try {
                client.close();
              } catch (Exception ignored) {
              }
              client = new LabTrackClient();
              login();
            });
    nav.getChildren().add(out);
    var search = new TextField();
    search.setPromptText("Rechercher un équipement ou scanner un code…");
    search.setPrefWidth(340);
    search.setOnAction(
        e -> {
          String k = search.getText().strip();
          var found = items().stream().filter(a -> a.s("code").equalsIgnoreCase(k)).findFirst();
          if (found.isPresent()) inspect(found.get());
          else {
            go(1);
            query = k;
            body();
          }
        });
    bar.getChildren()
        .setAll(
            btn(
                "",
                "menu",
                () -> {
                  small = !small;
                  render();
                  var t = new TranslateTransition(Duration.millis(160), nav);
                  t.setFromX(-20);
                  t.setToX(0);
                  t.play();
                }),
            label("LabTrack", "brand"),
            label("PRO", "avatar"),
            gap(),
            search,
            btn("Ctrl K", "command", this::palette),
            btn(
                "",
                light ? "moon" : "sun",
                () -> {
                  light = !light;
                  theme();
                  render();
                }),
            btn(
                "" + rows("notifications").stream().filter(x -> !x.yes("lu")).count(),
                "bell",
                () -> go(8)),
            label(profile.s("nom").substring(0, 1), "avatar"),
            new VBox(label(profile.s("nom"), "heading"), sub(profile.s("role_id"))));
    body();
  }

  void body() {
    page.getChildren()
        .setAll(
            line(
                new VBox(
                    3,
                    sub("Laboratoire    /    " + pages[current]),
                    label(pages[current], "title")),
                gap(),
                btn("Actualiser", "refresh-cw", () -> send("READ", new Row()))));
    switch (current) {
      case 0 -> dashboard();
      case 1 -> catalog();
      case 2 -> loansPage();
      case 3 -> requests();
      case 4 -> people();
      case 5 -> kanban();
      case 6 -> inventory();
      case 7 -> calendar();
      case 8 -> {
        var f = choice(List.of("Toutes", "Non lues", "Lues"), filter.isEmpty() ? "Toutes" : filter);
        f.setOnAction(
            e -> {
              filter = f.getValue();
              body();
            });
        add(line(f, btn("Tout marquer comme lu", "check", () -> send("LU", new Row()))));
        table(
            rows("notifications").stream()
                .filter(
                    n ->
                        switch (filter) {
                          case "Lues" -> n.yes("lu");
                          case "Non lues" -> !n.yes("lu");
                          default -> true;
                        })
                .toList(),
            "moment texte lu",
            null);
      }
      case 9 -> table(rows("journal_audit"), "moment auteur operation cible", null);
      case 10 -> settings();
      case 11 -> assistant();
      case 12 ->
          add(
              card(
                  label("LabTrack Pro   /   1.0", "title"),
                  h("Intelligent Laboratory Management System"),
                  sub(
                      "EMSI   •   Ingénierie Informatique et Réseaux   •   4IIR6   •   Java"
                          + " avancée"),
                  h("Mini-projet 10   ·   Gestion des équipements et prêts d’un laboratoire"),
                  sub("Encadrement   •   Pr. Yassine Rhazali"),
                  h(
                      "Oussama EL ALLIOUI     •     DINA ABOUSSALAH     •     MOHAMED YOUSR"
                          + " AOUANE")));
    }
  }

  void add(Node... nodes) {
    page.getChildren().addAll(nodes);
  }

  Label badge(String s) {
    String color =
        switch (s) {
          case "Disponible", "Présent", "Bon", "Terminée", "Acceptée" -> "#10b981";
          case "Retard", "Panne", "Absent", "Refusée", "Inconnu" -> "#ef4444";
          case "Emprunté", "Actif", "Prêt justifié" -> "#38bdf8";
          default -> "#f59e0b";
        };
    var l = label(s, "pill");
    l.setStyle("-fx-background-color:" + color + "22;-fx-text-fill:" + color + ";");
    return l;
  }

  StackPane photo(int k, double size) {
    var frame = style(new StackPane(), "photo");
    frame.setMinHeight(size);
    if (k >= 0 && k < 12) {
      var image = new ImageView(sprite);
      image.setViewport(new Rectangle2D(k % 4 * 362, k / 4 * 362, 362, 362));
      image.setFitWidth(size);
      image.setFitHeight(size);
      frame.getChildren().add(image);
    } else frame.getChildren().add(sub("◇   LabTrack"));
    return frame;
  }

  VBox metric(String title, long n, String ic, String color) {
    var count = label("0", "metric");
    var value = new SimpleIntegerProperty();
    count.textProperty().bind(value.asString());
    new Timeline(new KeyFrame(Duration.millis(380), new KeyValue(value, (int) n))).play();
    var symbol = icon(ic);
    symbol.setIconColor(Color.web(color));
    var box = grow(card(line(symbol, sub(title)), count));
    box.setPrefWidth(145);
    return box;
  }

  void dashboard() {
    var a = items().stream().collect(groupingBy(x -> x.s("disponibilite"), counting()));
    long used = a.getOrDefault("Emprunté", 0L);
    add(
        line(
            metric("Équipements", items().size(), "box", "#a78bfa"),
            metric("Disponibles", a.getOrDefault("Disponible", 0L), "check-circle", "#10b981"),
            metric("Empruntés", used, "repeat", "#38bdf8"),
            metric("En panne", a.getOrDefault("Panne", 0L), "alert-circle", "#ef4444"),
            metric("Maintenance", a.getOrDefault("Maintenance", 0L), "tool", "#f59e0b")));
    var mode = choice(List.of("Semaine", "Mois", "Trimestre", "Année", "Personnalisée"), period);
    var start = new DatePicker(from);
    var end = new DatePicker(to);
    start.setPrefWidth(150);
    end.setPrefWidth(150);
    mode.setOnAction(
        e -> {
          period = mode.getValue();
          to = LocalDate.now();
          from =
              to.minusDays(
                  switch (period) {
                    case "Semaine" -> 6;
                    case "Mois" -> 29;
                    case "Trimestre" -> 89;
                    default -> 364;
                  });
          body();
        });
    var controls = line(h("Analyse du parc"), gap(), mode);
    if (period.startsWith("Pers"))
      controls
          .getChildren()
          .addAll(
              start,
              end,
              btn(
                  "Filtrer",
                  "filter",
                  () -> {
                    if (start.getValue() != null
                        && end.getValue() != null
                        && !end.getValue().isBefore(start.getValue())) {
                      if (start.getValue().plusYears(10).isBefore(end.getValue())) {
                        toast("Choisissez une période de dix ans maximum");
                        return;
                      }
                      from = start.getValue();
                      to = end.getValue();
                      body();
                    }
                  }));
    add(controls);
    var graph =
        choice(
            student
                ? List.of("Prêts", "Retards")
                : admin
                    ? List.of("Prêts", "Retards", "Interventions", "Coûts (MAD)")
                    : List.of("Interventions", "Coûts (MAD)"),
            student || admin ? "Prêts" : "Interventions");
    var chart = new AreaChart<String, Number>(new CategoryAxis(), new NumberAxis());
    chart.setLegendVisible(false);
    chart.setPrefHeight(245);
    chart.setMinWidth(260);
    Runnable refresh =
        () -> {
          var series = new XYChart.Series<String, Number>();
          String name = graph.getValue();
          boolean maintenance = name.startsWith("Inter") || name.startsWith("Coût");
          boolean monthly = from.plusDays(40).isBefore(to);
          for (LocalDate x = monthly ? from.withDayOfMonth(1) : from;
              !x.isAfter(to);
              x = monthly ? x.plusMonths(1) : x.plusDays(1)) {
            LocalDate k = x;
            double n =
                (maintenance ? repairs() : loans())
                    .stream()
                        .filter(
                            p -> {
                              var date =
                                  p.date(
                                      maintenance
                                          ? "jour"
                                          : name.equals("Retards") ? "echeance" : "debut");
                              return !date.isBefore(from)
                                  && !date.isAfter(to)
                                  && (monthly ? date.withDayOfMonth(1) : date).equals(k)
                                  && (!name.equals("Retards")
                                      || (active(p) ? late(p) : p.date("retour").isAfter(date)));
                            })
                        .mapToDouble(
                            p -> name.startsWith("Coût") ? Double.parseDouble(p.s("cout")) : 1)
                        .sum();
            var point =
                new XYChart.Data<String, Number>(
                    monthly
                        ? k.getMonth()
                                .getDisplayName(java.time.format.TextStyle.SHORT, Locale.FRENCH)
                            + " "
                            + k.getYear() % 100
                        : k.getDayOfMonth() + "/" + k.getMonthValue(),
                    n);
            point
                .nodeProperty()
                .addListener(
                    (o, v, node) -> {
                      if (node != null) Tooltip.install(node, new Tooltip("" + n));
                    });
            series.getData().add(point);
          }
          chart.getData().setAll(List.of(series));
        };
    refresh.run();
    graph.setOnAction(e -> refresh.run());
    var pie = new PieChart();
    pie.setLabelsVisible(false);
    pie.setLegendVisible(false);
    pie.setPrefSize(205, 205);
    pie.setMinSize(150, 150);
    var type = choice(List.of("Disponibilité", "Catégorie", "État"), "Disponibilité");
    var legend = new VBox(6);
    Runnable slices =
        () -> {
          var map =
              items().stream()
                  .collect(
                      groupingBy(
                          x ->
                              x.s(
                                  switch (type.getValue()) {
                                    case "Catégorie" -> "categorie";
                                    case "État" -> "etat";
                                    default -> "disponibilite";
                                  }),
                          counting()));
          pie.getData().clear();
          legend.getChildren().clear();
          String[] colors = {
            "#6366f1", "#06b6d4", "#f59e0b", "#ef4444", "#10b981", "#c084fc", "#ec4899", "#60a5fa",
            "#84cc16", "#f97316", "#14b8a6", "#facc15"
          };
          map.entrySet().stream()
              .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
              .forEach(
                  e -> {
                    var p = new PieChart.Data(e.getKey(), e.getValue());
                    String color = colors[pie.getData().size() % 12];
                    pie.getData().add(p);
                    p.getNode().setStyle("-fx-pie-color:" + color + ";");
                    Tooltip.install(p.getNode(), new Tooltip(e.toString()));
                    var dot = label("●", "");
                    dot.setStyle("-fx-text-fill:" + color + ";");
                    legend.getChildren().add(line(dot, sub(e.getKey() + "   " + e.getValue())));
                  });
        };
    slices.run();
    type.setOnAction(e -> slices.run());
    var center = new javafx.scene.shape.Circle(54);
    center.setStyle("-fx-fill:-panel;");
    var left = grow(card(line(h("Évolution"), gap(), graph), chart));
    left.setPrefWidth(530);
    var right =
        grow(
            card(
                line(h("Répartition"), gap(), type),
                line(
                    new StackPane(
                        pie,
                        center,
                        label((100 * used / Math.max(1, items().size())) + " %", "brand")),
                    legend),
                sub("Taux d’utilisation du parc")));
    right.setPrefWidth(410);
    add(line(left, right));
    if (admin || student) {
      add(
          line(
              metric(
                  "Prêts actifs",
                  loans().stream().filter(this::active).count(),
                  "repeat",
                  "#06b6d4"),
              metric("Retards", loans().stream().filter(this::late).count(), "clock", "#ef4444"),
              metric(
                  "Demandes",
                  rows("demandes_pret").stream()
                      .filter(p -> p.s("statut").equals("En attente"))
                      .count(),
                  "inbox",
                  "#a78bfa"),
              metric(
                  "Emprunteurs actifs",
                  loans().stream()
                      .filter(this::active)
                      .map(x -> x.s("matricule"))
                      .distinct()
                      .count(),
                  "users",
                  "#10b981")));
      add(h("Prochains retours et retards"));
      table(
          loans().stream()
              .filter(this::active)
              .sorted(Comparator.comparing(x -> x.s("echeance")))
              .limit(5)
              .map(this::status)
              .toList(),
          "code matricule echeance statut",
          this::loanDetails);
      add(h("Matériel le plus demandé"));
      table(ranking(), "code designation prêts demandes", null);
    }
    add(h("Contrôles à effectuer"));
    table(
        items().stream()
            .filter(
                x ->
                    x.s("etat").equals("À contrôler")
                        || x.date("controle") != null
                            && !x.date("controle").isAfter(LocalDate.now()))
            .toList(),
        "code designation lieu controle",
        this::inspect);
    if (admin) {
      add(h("Activités récentes"));
      table(
          rows("journal_audit").stream().limit(5).toList(), "moment auteur operation cible", null);
    }
  }

  List<Row> ranking() {
    return items().stream()
        .map(
            x -> {
              String c = x.s("code");
              return new Row(
                  "code",
                  c,
                  "designation",
                  x.s("designation"),
                  "prêts",
                  history(loans(), "code", c).size(),
                  "demandes",
                  history(rows("demandes_pret"), "code", c).size());
            })
        .sorted(Comparator.comparingInt((Row r) -> r.num("prêts") + r.num("demandes")).reversed())
        .limit(10)
        .toList();
  }

  ComboBox<String> choice(List<String> options, String selected) {
    var box = new ComboBox<>(FXCollections.observableArrayList(options));
    box.setValue(selected);
    box.setVisibleRowCount(10);
    return box;
  }

  List<Row> history(List<Row> rows, String field, String value) {
    return rows.stream().filter(r -> r.s(field).equals(value)).toList();
  }

  void table(List<Row> rows, String columns, Consumer<Row> action) {
    TableView<Row> t = new TableView<>(FXCollections.observableArrayList(rows));
    t.setPlaceholder(sub("Aucun résultat"));
    t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    for (String k : columns.split(" ")) {
      var col = new TableColumn<Row, String>(title(k));
      col.setCellValueFactory(x -> new SimpleStringProperty(x.getValue().s(k)));
      if (Set.of("statut", "disponibilite", "resultat", "etat").contains(k))
        col.setCellFactory(
            x ->
                new TableCell<>() {
                  protected void updateItem(String s, boolean empty) {
                    super.updateItem(s, empty);
                    setGraphic(empty ? null : badge(s));
                  }
                });
      t.getColumns().add(col);
    }
    if (action != null) {
      var open = new TableColumn<Row, String>("Fiche");
      open.setMaxWidth(82);
      open.setMinWidth(70);
      open.setCellFactory(
          x ->
              new TableCell<>() {
                protected void updateItem(String s, boolean empty) {
                  super.updateItem(s, empty);
                  setGraphic(
                      empty
                          ? null
                          : style(
                              btn(
                                  "",
                                  "arrow-up-right",
                                  () -> action.accept(getTableRow().getItem())),
                              "ghost"));
                }
              });
      t.getColumns().add(open);
      t.setRowFactory(
          x -> {
            var row = new TableRow<Row>();
            row.setOnMouseClicked(
                e -> {
                  if (!row.isEmpty() && e.getClickCount() == 2) action.accept(row.getItem());
                });
            return row;
          });
    }
    t.setPrefHeight(56 + 45 * Math.min(11, Math.max(2, rows.size())));
    add(t);
  }

  String title(String k) {
    return switch (k) {
      case "echeance" -> "Échéance";
      case "apres" -> "État au retour";
      case "secret" -> "Mot de passe";
      case "blocage" -> "Bloquer si retard (1/0)";
      case "duree" -> "Durée max. (jours)";
      case "image" -> "Illustration (0 à 11)";
      case "disponibilite" -> "Disponibilité";
      case "etat" -> "État";
      case "controle" -> "Prochain contrôle";
      default -> Character.toUpperCase(k.charAt(0)) + k.substring(1).replace('_', ' ');
    };
  }

  void modal(String name, Node... content) {
    var d = new Dialog<Void>();
    d.initOwner(stage);
    d.setTitle(name);
    d.setHeaderText(name);
    var pane = d.getDialogPane();
    pane.getButtonTypes().add(ButtonType.CLOSE);
    var v = new VBox(12, content);
    v.setPadding(new Insets(12));
    var sc = new ScrollPane(v);
    sc.setFitToWidth(true);
    sc.setMaxHeight(460);
    sc.setPrefViewportWidth(620);
    pane.setContent(sc);
    pane.getStylesheets().addAll(stage.getScene().getStylesheets());
    if (light) style(pane, "light");
    v.addEventHandler(
        javafx.event.ActionEvent.ACTION,
        e -> {
          if (e.getTarget() instanceof Button b && !b.getText().equals("Étiquette")) d.close();
        });
    d.setOnShown(e -> fade(v));
    d.showAndWait();
  }

  boolean confirm(String msg) {
    var d = new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.OK, ButtonType.CANCEL);
    d.initOwner(stage);
    d.setHeaderText("Confirmer l’opération");
    return d.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
  }

  void form(String name, String fields, Row r, String op) {
    edit(name, fields, r, x -> send(op, x));
  }

  void edit(String name, String fields, Row initial, Consumer<Row> accept) {
    var dialog = new Dialog<ButtonType>();
    dialog.initOwner(stage);
    dialog.setHeaderText(name);
    var pane = dialog.getDialogPane();
    pane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
    var grid = new GridPane();
    grid.setHgap(16);
    grid.setVgap(9);
    grid.setPadding(new Insets(14));
    var getters = new LinkedHashMap<String, Supplier<String>>();
    int i = 0;
    for (String k : fields.split(" ")) {
      String value = initial.s(k);
      List<String> options =
          switch (k) {
            case "etat", "apres" -> com.labtrack.model.Domain.STATES;
            case "role_id" -> List.of("EMPRUNTEUR", "TECHNICIEN", "RESPONSABLE");
            case "categorie" -> values("categories", k);
            case "lieu", "laboratoire" -> values("localisations", k);
            case "nature" -> List.of("Corrective", "Préventive");
            case "technicien" ->
                history(rows("utilisateurs"), "role_id", "TECHNICIEN").stream()
                    .filter(x -> x.yes("actif"))
                    .map(x -> x.s("email"))
                    .toList();
            case "statut" ->
                fields.contains("diagnostic") ? Etape.labels() : List.of("Étudiant", "Enseignant");
            case "matricule" ->
                fields.contains("nom") && !fields.contains("role_id")
                    ? null
                    : values("emprunteurs", k);
            case "code" -> fields.contains("designation") ? null : values("equipements", k);
            default -> null;
          };
      Control input;
      if (options != null) {
        var list = new ArrayList<>(options);
        if (name.contains("inventaire") || k.equals("matricule") && fields.contains("role_id"))
          list.addFirst("");
        var box = choice(list, value.isBlank() && !list.isEmpty() ? list.getFirst() : value);
        if (k.equals("matricule") || k.equals("code")) {
          box.setEditable(true);
        }
        input = box;
        getters.put(k, () -> box.isEditable() ? box.getEditor().getText().strip() : box.getValue());
      } else if (Set.of("debut", "echeance", "jour", "acquisition", "controle", "prolongation")
          .contains(k)) {
        var date = new DatePicker(initial.date(k));
        input = date;
        getters.put(
            k,
            () -> {
              date.commitValue();
              return Objects.toString(date.getValue(), "");
            });
      } else {
        TextField text = k.equals("secret") ? new PasswordField() : new TextField();
        text.setText(value);
        input = text;
        getters.put(k, () -> text.getText().strip());
      }
      input.setPrefWidth(255);
      grid.add(new VBox(4, new Label(title(k)), input), i % 2, i / 2);
      i++;
    }
    var error = new Label();
    error.setStyle("-fx-text-fill:#ef4444");
    pane.setContent(new VBox(grid, error));
    var result = new Row();
    result.putAll(initial);
    pane.lookupButton(ButtonType.OK)
        .addEventFilter(
            javafx.event.ActionEvent.ACTION,
            e -> {
              try {
                getters.forEach(
                    (k, get) -> {
                      String v = get.get();
                      if (v.isBlank()
                          && Set.of(
                                  "nom",
                                  "code",
                                  "designation",
                                  "email",
                                  "secret",
                                  "description",
                                  "plafond",
                                  "duree",
                                  "jour",
                                  "echeance",
                                  "apres",
                                  "technicien",
                                  "cout")
                              .contains(k))
                        throw new IllegalArgumentException(title(k) + " obligatoire");
                      result.put(k, v);
                    });
              } catch (Exception ex) {
                e.consume();
                error.setText(ex.getMessage());
              }
            });
    if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) accept.accept(result);
  }

  void async(Callable<String> job, Consumer<String> success) {
    io.submit(
        () -> {
          try {
            String value = job.call();
            Platform.runLater(() -> success.accept(value));
          } catch (Exception e) {
            Platform.runLater(() -> toast("Échec · " + e.getMessage()));
          }
        });
  }

  void export(String title, List<Row> list, String ext) {
    if (list.isEmpty()) {
      toast("Aucune donnée");
      return;
    }
    var fc = new FileChooser();
    fc.setInitialFileName(title + "-" + LocalDate.now() + "." + ext);
    fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(ext, "*." + ext));
    var file = fc.showSaveDialog(stage);
    if (file != null)
      async(
          () -> {
            FilesIO.export(file, title, list);
            return "Fichier créé · " + file.getName();
          },
          this::toast);
  }

  MenuButton files(String name, List<Row> list) {
    var menu = new MenuButton("Fichiers", icon("download"));
    for (String ext : List.of("csv", "xlsx", "pdf")) {
      var item = new MenuItem("Exporter en " + ext.toUpperCase());
      item.setOnAction(e -> export(name, list, ext));
      menu.getItems().add(item);
    }
    if (admin && Set.of("equipements", "prets", "maintenances", "emprunteurs").contains(name)) {
      var imp = new MenuItem("Importer un CSV…");
      menu.getItems().add(imp);
      imp.setOnAction(
          e -> {
            var f = new FileChooser().showOpenDialog(stage);
            if (f == null) return;
            async(
                () -> {
                  if (f.length() > 2000000) throw new IOException("Maximum 2 Mo");
                  return Files.readString(f.toPath());
                },
                s -> {
                  Row arg = new Row("table", name, "csv", s);
                  request(
                      "APERCU",
                      arg,
                      () -> {
                        if (confirm(
                            "Données validées · importer ?\n"
                                + s.lines()
                                    .limit(4)
                                    .map(x -> x.substring(0, Math.min(x.length(), 85)))
                                    .collect(joining("\n")))) send("IMPORT", arg);
                      });
                });
          });
    }
    return menu;
  }

  void scan(Consumer<String> result) {
    var f = new FileChooser().showOpenDialog(stage);
    if (f != null) async(() -> FilesIO.decode(f), result);
  }

  String equipmentFields =
      "designation categorie lieu etat marque modele serie details accessoires acquisition prix"
          + " image controle";

  void catalog() {
    var search = new TextField(query);
    search.setPromptText("Code, marque, désignation…");
    var cat =
        filterBox(values("categories", "categorie"), category, "Catégorie", s -> category = s);
    var loc = filterBox(values("localisations", "lieu"), place, "Salle", s -> place = s);
    var st = filterBox(values("equipements", "disponibilite"), filter, "État", s -> filter = s);
    var controls =
        line(
            grow(search),
            cat,
            loc,
            st,
            btn(
                "",
                "grid",
                () -> {
                  grid = !grid;
                  body();
                }),
            btn(
                "QR",
                "camera",
                () ->
                    scan(
                        s -> {
                          query = s;
                          body();
                        })));
    if (admin)
      controls
          .getChildren()
          .add(
              primary(
                  "Ajouter",
                  () -> form("Nouvel équipement", "code " + equipmentFields, new Row(), "AJOUT")));
    add(controls);
    search
        .textProperty()
        .addListener(
            (o, a, b) -> {
              query = b;
              offset = 0;
              showCatalog();
            });
    showCatalog();
  }

  ComboBox<String> filterBox(
      List<String> vals, String selected, String name, Consumer<String> update) {
    var list = new ArrayList<>(vals);
    list.addFirst(name);
    var box = choice(list, selected.isBlank() ? name : selected);
    box.setOnAction(
        e -> {
          update.accept(box.getValue().equals(name) ? "" : box.getValue());
          offset = 0;
          showCatalog();
        });
    return box;
  }

  void showCatalog() {
    page.getChildren().remove(2, page.getChildren().size());
    var list =
        items().stream()
            .filter(
                x ->
                    x.values().toString().toLowerCase().contains(query.toLowerCase())
                        && (filter.isEmpty() || x.s("disponibilite").equals(filter))
                        && (category.isEmpty() || x.s("categorie").equals(category))
                        && (place.isEmpty() || x.s("lieu").equals(place)))
            .toList();
    var tools = line(h(list.size() + " équipements"), gap(), files("equipements", list));
    add(tools);
    if (!grid) {
      table(list, "code designation categorie lieu etat disponibilite", this::inspect);
      return;
    }
    if (offset >= list.size()) offset = 0;
    if (offset > 0)
      tools
          .getChildren()
          .add(
              btn(
                  "",
                  "chevron-left",
                  () -> {
                    offset -= 9;
                    showCatalog();
                  }));
    tools.getChildren().add(sub((1 + offset / 9) + " / " + Math.max(1, (list.size() + 8) / 9)));
    if (offset + 9 < list.size())
      tools
          .getChildren()
          .add(
              btn(
                  "",
                  "chevron-right",
                  () -> {
                    offset += 9;
                    showCatalog();
                  }));
    var cards = new GridPane();
    cards.setHgap(15);
    cards.setVgap(15);
    for (int i = 0; i < 3; i++) {
      var col = new ColumnConstraints();
      col.setPercentWidth(100.0 / 3);
      cards.getColumnConstraints().add(col);
    }
    int i = 0;
    for (Row x : list.stream().skip(offset).limit(9).toList()) {
      var buttons = line(btn("Inspecter", "eye", () -> inspect(x)), gap());
      if (admin || student) buttons.getChildren().add(borrow(x));
      var box =
          style(
              card(
                  line(sub(x.s("code")), gap(), badge(x.s("disponibilite"))),
                  photo(x.s("image").isBlank() ? -1 : x.num("image"), 130),
                  h(x.s("designation")),
                  sub(x.s("categorie") + "   ·   " + x.s("lieu") + "   ·   " + x.s("etat")),
                  buttons),
              "tile");
      box.setOnMouseEntered(e -> zoom(box, 1.012));
      box.setOnMouseExited(e -> zoom(box, 1));
      cards.add(box, i % 3, i / 3);
      i++;
    }
    add(cards);
    if (list.isEmpty()) add(sub("Aucun équipement pour ces filtres."));
  }

  void zoom(Node n, double f) {
    var a = new ScaleTransition(Duration.millis(130), n);
    a.setToX(f);
    a.setToY(f);
    a.play();
  }

  Button borrow(Row x) {
    if (x.s("disponibilite").equals("Disponible"))
      return style(btn(student ? "Demander" : "Prêter", "", () -> loan(x.s("code"))), "primary");
    if (student) return btn("Attente", "clock", () -> send("ATTENTE", x));
    return btn(
        "Prêts",
        "repeat",
        () -> {
          go(2);
          query = x.s("code");
          body();
        });
  }

  void inspect(Row x) {
    String c = x.s("code");
    int k = x.s("image").isBlank() ? -1 : x.num("image");
    var picture = photo(k, 190);
    picture.setOnMouseClicked(e -> modal(x.s("designation"), photo(k, 410)));
    var qr = new ImageView();
    qr.setFitWidth(145);
    qr.setFitHeight(145);
    try {
      qr.setImage(new Image(new ByteArrayInputStream(FilesIO.qr(c))));
    } catch (Exception e) {
      toast("QR indisponible");
    }
    var save =
        btn(
            "Étiquette",
            "download",
            () -> {
              var fc = new FileChooser();
              fc.setInitialFileName(c + ".png");
              var f = fc.showSaveDialog(stage);
              if (f != null)
                async(
                    () -> {
                      Files.write(f.toPath(), FilesIO.qr(c));
                      return "Étiquette enregistrée";
                    },
                    this::toast);
            });
    var past = history(loans(), "code", c);
    var ops = history(repairs(), "code", c);
    int score =
        Math.max(
            0,
            100
                - ops.size() * 6
                - past.size()
                - (x.date("acquisition") == null
                    ? 0
                    : Math.max(0, Period.between(x.date("acquisition"), LocalDate.now()).getYears())
                        * 3)
                - (x.date("controle") != null && x.date("controle").isBefore(LocalDate.now())
                    ? 15
                    : 0)
                - (x.s("etat").equals("Bon") ? 0 : 25));
    var v =
        new VBox(
            10,
            line(
                grow(picture),
                new VBox(
                    8,
                    qr,
                    save,
                    btn(
                        "Imprimer",
                        "printer",
                        () -> {
                          var job = javafx.print.PrinterJob.createPrinterJob();
                          if (job == null) {
                            toast("Aucune imprimante disponible");
                            return;
                          }
                          if (job.showPrintDialog(stage)
                              && job.printPage(new VBox(new ImageView(qr.getImage()), h(c))))
                            job.endJob();
                        }))),
            line(h(x.s("designation")), badge(x.s("disponibilite"))),
            sub(
                x.s("marque")
                    + " "
                    + x.s("modele")
                    + "   ·   "
                    + x.s("lieu")
                    + "   ·   "
                    + x.s("serie")),
            h(x.s("details")),
            sub("Accessoires   " + x.s("accessoires") + "     •    Contrôle   " + x.s("controle")));
    var actions = line(files("Fiche " + c, List.of(x)));
    if (student || admin) actions.getChildren().add(borrow(x));
    if (admin)
      actions
          .getChildren()
          .addAll(
              btn("Modifier", "edit", () -> form(c, equipmentFields, x, "MODIFIER")),
              btn(
                  "Archiver",
                  "archive",
                  () -> {
                    if (confirm("Archiver " + c + " ?")) send("ARCHIVER", x);
                  }));
    v.getChildren().add(actions);
    if (admin)
      v.getChildren()
          .add(
              h(
                  "Santé estimée   "
                      + score
                      + "/100     •     "
                      + past.size()
                      + " prêts     •     "
                      + ops.size()
                      + " interventions"));
    past.forEach(
        p ->
            v.getChildren()
                .add(
                    sub(
                        p.s("debut")
                            + "    •    Prêt "
                            + p.s("matricule")
                            + "    →    "
                            + p.s("echeance")
                            + "    "
                            + status(p).s("statut"))));
    ops.forEach(
        p ->
            v.getChildren()
                .add(sub(p.s("jour") + "    •    " + p.s("description") + "    " + p.s("statut"))));
    modal(c, v);
  }

  Row status(Row x) {
    var copy = new Row();
    copy.putAll(x);
    copy.with("statut", !active(x) ? "Clôturé" : late(x) ? "Retard" : "Actif");
    return copy;
  }

  void loan(String code) {
    Row initial =
        new Row("code", code, "debut", LocalDate.now(), "echeance", LocalDate.now().plusDays(7));
    Consumer<Row> dates =
        a ->
            edit(
                "Dates et motif",
                student ? "echeance motif" : "debut echeance motif",
                a,
                b -> {
                  Runnable finish =
                      () -> {
                        if (confirm(
                            b.s("code")
                                + "   "
                                + b.s("matricule")
                                + "\nDu "
                                + b.s("debut")
                                + " au "
                                + b.s("echeance"))) send(student ? "DEMANDE" : "PRET", b);
                      };
                  if (student) finish.run();
                  else request("VERIFIER", b, finish);
                });
    Consumer<Row> who =
        x -> {
          if (student) dates.accept(x);
          else edit("Emprunteur", "matricule", x, dates);
        };
    if (code.isEmpty()) edit("Choisir le matériel", "code", initial, who);
    else who.accept(initial);
  }

  void loansPage() {
    var mode =
        choice(
            List.of("Actifs", "Retards", "Historique", "À valider", "Tous"),
            filter.isEmpty() ? "Actifs" : filter);
    mode.setOnAction(
        e -> {
          filter = mode.getValue();
          body();
        });
    var list =
        loans().stream()
            .filter(p -> p.toString().toLowerCase().contains(query.toLowerCase()))
            .filter(
                p ->
                    switch (mode.getValue()) {
                      case "Retards" -> late(p);
                      case "Historique" -> !active(p);
                      case "Actifs" -> active(p);
                      case "À valider" -> p.yes("demande_retour") || !p.s("prolongation").isEmpty();
                      default -> true;
                    })
            .map(this::status)
            .toList();
    var search = new TextField(query);
    search.setPromptText("Code ou matricule + Entrée");
    search.setOnAction(
        e -> {
          query = search.getText();
          body();
        });
    add(
        line(
            mode,
            search,
            sub(list.size() + " prêts"),
            gap(),
            files("prets", list),
            primary(student ? "Demander" : "Nouveau prêt", () -> loan(""))));
    table(list, "code matricule debut echeance retour statut", this::loanDetails);
  }

  void loanDetails(Row p) {
    var v =
        new VBox(
            12,
            h(p.s("matricule") + "    ·    " + p.s("motif")),
            sub(p.s("debut") + "   →   " + p.s("echeance") + "     " + p.s("observations")),
            files(active(p) ? "Bon de prêt" : "Bon de retour", List.of(p)));
    if (active(p)) {
      v.getChildren()
          .add(
              line(
                  btn(
                      "Prolonger",
                      "calendar",
                      () -> form("Nouvelle échéance", "prolongation", p, "PROLONGER")),
                  btn(
                      admin ? "Enregistrer le retour" : "Déclarer le retour",
                      "repeat",
                      () -> {
                        if (admin)
                          form(
                              "Retour · si accessoire manquant, choisir À contrôler",
                              "apres observations",
                              p,
                              "RETOUR");
                        else send("SIGNALER_RETOUR", p);
                      })));
      if (p.yes("demande_retour")) v.getChildren().add(h("Retour déclaré"));
      if (admin && !p.s("prolongation").isBlank())
        v.getChildren()
            .add(
                line(
                    h(p.s("prolongation")),
                    btn("Accepter", "check", () -> send("VALIDER", p)),
                    btn("Refuser", "x", () -> send("REJETER", p))));
    }
    modal("Prêt " + p.s("id") + "   /   " + p.s("code"), v);
  }

  void requests() {
    table(
        rows("demandes_pret"),
        "code matricule creation echeance motif statut",
        admin
            ? p -> {
              if (p.s("statut").equals("En attente"))
                modal(
                    "Demande " + p.s("code"),
                    line(
                        btn("Accepter", "check", () -> send("ACCEPTER", p)),
                        btn("Refuser", "x", () -> send("REFUSER", p))));
              else toast(p.s("statut"));
            }
            : null);
    add(h("Liste d’attente"));
    table(rows("listes_attente"), "id code matricule", null);
  }

  void people() {
    String fields = "nom statut email telephone filiere niveau plafond";
    var search = new TextField(query);
    search.setPromptText("Nom ou matricule + Entrée");
    search.setOnAction(
        e -> {
          query = search.getText();
          body();
        });
    var persons =
        rows("emprunteurs").stream()
            .filter(x -> x.toString().toLowerCase().contains(query.toLowerCase()))
            .toList();
    add(
        line(
            search,
            gap(),
            files("emprunteurs", persons),
            primary(
                "Ajouter",
                () ->
                    form("Emprunteur", "matricule " + fields, new Row("plafond", 4), "PERSONNE"))));
    table(
        persons,
        "matricule nom email statut filiere suspendu",
        p -> {
          var past = history(loans(), "matricule", p.s("matricule"));
          var v =
              new VBox(
                  10,
                  h(p.s("email")),
                  sub(p.s("filiere") + " · " + p.s("niveau") + " · " + p.s("telephone")),
                  h(
                      past.stream().filter(this::active).count()
                          + " prêts actifs    ·    "
                          + past.stream().filter(this::late).count()
                          + " en retard"),
                  line(
                      btn(
                          "Modifier",
                          "edit",
                          () -> form("Emprunteur", fields, p, "MODIFIER_PERSONNE")),
                      btn(
                          p.yes("suspendu") ? "Réactiver" : "Suspendre",
                          "user",
                          () -> send("SUSPENDRE", p))));
          past.forEach(
              x ->
                  v.getChildren()
                      .add(
                          sub(
                              x.s("code")
                                  + "    ·    "
                                  + x.s("debut")
                                  + "    →    "
                                  + x.s("echeance")
                                  + "    "
                                  + status(x).s("statut"))));
          modal(p.s("nom"), v);
        });
  }

  void kanban() {
    var active = repairs().stream().filter(x -> x.s("fin").isBlank()).toList();
    add(
        line(
            metric("Ouvertes", active.size(), "tool", "#818cf8"),
            metric("En contrôle", history(active, "statut", "Contrôle").size(), "check", "#06b6d4"),
            metric(
                "Coût total (MAD)",
                (long)
                    repairs().stream()
                        .map(Maintenance::new)
                        .mapToDouble(m -> m.cout().doubleValue())
                        .sum(),
                "activity",
                "#10b981"),
            files("maintenances", repairs()),
            primary(
                "Intervention",
                () ->
                    form(
                        "Nouvelle intervention",
                        "code nature jour technicien description",
                        new Row("jour", LocalDate.now()),
                        "PANNE"))));
    var board = new HBox(12);
    for (String stage : Etape.labels()) {
      var tasks = history(repairs(), "statut", stage);
      var col = new VBox(10, h(stage + "  ·  " + tasks.size()));
      col.setPrefWidth(210);
      for (Row task : tasks) {
        var desc = sub(task.s("description"));
        desc.setWrapText(true);
        var box =
            card(
                badge(task.s("code")),
                desc,
                sub(task.s("jour")),
                btn("Suivi", "arrow-right", () -> follow(task, stage)));
        box.setOnDragDetected(
            e -> {
              var drag = box.startDragAndDrop(TransferMode.MOVE);
              var clip = new ClipboardContent();
              clip.putString(task.s("id"));
              drag.setContent(clip);
            });
        col.getChildren().add(box);
      }
      col.setOnDragOver(
          e -> {
            if (e.getDragboard().hasString()) e.acceptTransferModes(TransferMode.MOVE);
          });
      col.setOnDragDropped(
          e -> {
            var task = history(active, "id", e.getDragboard().getString());
            e.setDropCompleted(!task.isEmpty());
            if (!task.isEmpty()) Platform.runLater(() -> follow(task.getFirst(), stage));
          });
      board.getChildren().add(col);
    }
    var sc = new ScrollPane(board);
    sc.setPrefHeight(490);
    sc.setPannable(true);
    add(sc);
  }

  void follow(Row task, String stage) {
    if (!task.s("fin").isEmpty()) {
      modal(
          task.s("code"),
          h(task.s("diagnostic")),
          sub(task.s("bilan")),
          files("Maintenance", List.of(task)));
      return;
    }
    var copy = new Row();
    copy.putAll(task);
    copy.with("statut", stage);
    form(
        task.s("code") + " · " + task.s("description"),
        "statut technicien diagnostic cout bilan",
        copy,
        "SUIVI");
  }

  void inventory() {
    var sessions = rows("inventaires_physiques");
    if (session.isEmpty() && !sessions.isEmpty()) session = sessions.getFirst().s("id");
    var selector = choice(sessions.stream().map(x -> x.s("id")).toList(), session);
    selector.setOnAction(
        e -> {
          session = selector.getValue();
          body();
        });
    var lines = history(rows("lignes_inventaire"), "session_id", session);
    add(
        line(
            h("Session"),
            selector,
            gap(),
            files("Inventaire", lines),
            primary(
                "Nouvel inventaire",
                () ->
                    edit(
                        "Session d’inventaire",
                        "laboratoire lieu categorie jour",
                        new Row("jour", LocalDate.now()),
                        r -> {
                          session = "";
                          send("INVENTAIRE", r);
                        }))));
    if (sessions.isEmpty()) return;
    var s = history(sessions, "id", session).getFirst();
    var progress =
        new ProgressBar(
            1
                - lines.stream().filter(x -> x.s("resultat").equals("Absent")).count()
                    / (double) Math.max(1, lines.stream().filter(x -> x.yes("attendu")).count()));
    add(
        line(
            h(s.s("jour") + "   " + s.s("lieu") + "   " + s.s("categorie")),
            grow(progress),
            badge(s.yes("clos") ? "Clôturé" : "Actif")));
    if (!s.yes("clos")) {
      var input = new TextField();
      input.setPromptText("Scanner ou saisir un code puis Entrée");
      Consumer<String> scan = v -> send("SCAN", new Row("id", session, "code", v));
      input.setOnAction(e -> scan.accept(input.getText()));
      add(
          line(
              grow(input),
              btn("Image QR", "camera", () -> scan(scan)),
              btn(
                  "Clôturer",
                  "lock",
                  () -> {
                    if (confirm("Clôturer cette session ?")) send("CLOTURE", s);
                  })));
      Platform.runLater(input::requestFocus);
    }
    lines =
        lines.stream()
            .map(
                x -> {
                  var copy = new Row();
                  copy.putAll(x);
                  return copy.with("doublon", x.num("passages") > 1 ? "Oui" : "");
                })
            .toList();
    add(
        h(
            history(lines, "resultat", "Absent").size()
                + " absents   ·   "
                + history(lines, "resultat", "Inconnu").size()
                + " inconnus   ·   "
                + history(lines, "doublon", "Oui").size()
                + " doublons"));
    table(lines, "code attendu passages doublon resultat", null);
  }

  LocalDate day = LocalDate.now();

  void calendar() {
    var date = new DatePicker(day);
    date.setOnAction(
        e -> {
          if (date.getValue() != null) {
            day = date.getValue();
            body();
          }
        });
    var mode = choice(List.of("Jour", "Semaine", "Mois"), filter.isBlank() ? "Mois" : filter);
    mode.setOnAction(
        e -> {
          filter = mode.getValue();
          body();
        });
    add(line(date, mode));
    var events = new ArrayList<Row>();
    for (var entry :
        Map.of(
                "echeance",
                loans().stream().filter(this::active).toList(),
                "controle",
                items(),
                "jour",
                repairs())
            .entrySet())
      for (Row x : entry.getValue()) {
        var dateVal = x.date(entry.getKey());
        if (dateVal == null) continue;
        if (switch (mode.getValue()) {
          case "Jour" -> dateVal.equals(day);
          case "Semaine" -> !dateVal.isBefore(day) && dateVal.isBefore(day.plusWeeks(1));
          default -> YearMonth.from(day).equals(YearMonth.from(dateVal));
        })
          events.add(
              new Row(
                  "date",
                  dateVal,
                  "code",
                  x.s("code"),
                  "type",
                  entry.getKey().equals("jour") ? "Maintenance" : title(entry.getKey())));
      }
    events.sort(Comparator.comparing(x -> x.s("date")));
    table(events, "date code type", null);
  }

  void settings() {
    add(
        line(
            btn(
                "Règles",
                "settings",
                () ->
                    form(
                        "Prêts",
                        "duree plafond blocage",
                        rows("regles_pret").getFirst(),
                        "REGLES")),
            primary("Catégorie", () -> form("Catégorie", "categorie", new Row(), "CATEGORIE")),
            primary("Salle", () -> form("Salle", "lieu laboratoire", new Row(), "LIEU")),
            primary(
                "Compte",
                () -> form("Compte", "nom email secret role_id matricule", new Row(), "COMPTE"))));
    table(
        rows("utilisateurs"),
        "nom email role_id actif",
        x -> {
          if (confirm("Inverser l’accès de " + x.s("email") + " ?")) send("ACCES", x);
        });
  }

  void assistant() {
    var q = new TextField();
    q.setPromptText("Quels ordinateurs sont disponibles ?");
    var answer = new Label();
    answer.setWrapText(true);
    Runnable search =
        () -> {
          String s = q.getText().toLowerCase();
          answer.setText(
              s.contains("retard")
                  ? loans().stream().filter(this::late).map(x -> x.s("code")).collect(joining(", "))
                  : s.contains("actif")
                      ? loans().stream().filter(this::active).count() + " prêts actifs"
                      : s.contains("demand")
                          ? ranking().stream().map(x -> x.s("code")).collect(joining(", "))
                          : index.values().stream()
                              .filter(
                                  x ->
                                      s.contains("maintenance")
                                          ? !x.etat().equals("Bon")
                                          : x.disponibilite().equals("Disponible")
                                              && (!s.contains("ordinateur")
                                                  || List.of("Portables", "Postes fixes")
                                                      .contains(x.categorie())))
                              .map(x -> x.code() + " · " + x.designation())
                              .collect(joining("\n")));
          if (answer.getText().isBlank()) answer.setText("Aucun résultat dans votre espace.");
        };
    q.setOnAction(e -> search.run());
    add(
        card(
            h("Recherche par mots-clés"),
            sub("Disponibles · ordinateurs · maintenance · retards · plus demandés · prêts actifs"),
            line(grow(q), btn("Chercher", "search", search)),
            answer));
  }
}
