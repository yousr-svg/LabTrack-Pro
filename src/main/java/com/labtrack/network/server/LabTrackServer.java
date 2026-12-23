package com.labtrack.network.server;

import static com.labtrack.exception.ValidationException.check;
import static com.labtrack.network.protocol.Wire.*;

import com.labtrack.database.Database;
import com.labtrack.dto.Row;
import com.labtrack.exception.ValidationException;
import com.labtrack.model.Domain.*;
import com.labtrack.service.Lab;
import java.io.*;
import java.net.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import org.mindrot.jbcrypt.BCrypt;

public class LabTrackServer {
  final Database db;
  final AtomicLong version = new AtomicLong(1);
  final Map<String, Integer> attempts = new ConcurrentHashMap<>();
  final ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();
  static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(LabTrackServer.class);

  public LabTrackServer(Database db) {
    this.db = db;
  }

  public static void main(String[] args) throws Exception {
    Database db = Database.configured();
    db.init(Boolean.parseBoolean(System.getenv("LAB_DEMO")));
    new LabTrackServer(db).run();
  }

  public void run() throws Exception {
    InetAddress bind = InetAddress.getByName(System.getenv().getOrDefault("LAB_BIND", "127.0.0.1"));
    boolean tls = !bind.isLoopbackAddress() || Boolean.parseBoolean(System.getenv("LAB_TLS"));
    var factory =
        tls
            ? javax.net.ssl.SSLServerSocketFactory.getDefault()
            : javax.net.ServerSocketFactory.getDefault();
    try (var server = factory.createServerSocket(port(), 64, bind)) {
      log.info("LabTrack prêt sur {}", server.getLocalSocketAddress());
      Executors.newSingleThreadScheduledExecutor()
          .scheduleAtFixedRate(this::alerts, 0, 60, TimeUnit.SECONDS);
      while (true) {
        var s = server.accept();
        pool.submit(() -> serve(s));
      }
    }
  }

  void alerts() {
    attempts.clear();
    try {
      long n =
          db.tx(
              d -> {
                long count = 0;
                for (Row p :
                    d.list(
                        "SELECT * FROM prets WHERE retour IS NULL AND echeance<=?",
                        LocalDate.now().plusDays(2))) {
                  String msg =
                      (new Pret(p).overdue() ? "Retard" : "Retour proche")
                          + " · "
                          + p.s("code")
                          + " · "
                          + p.s("echeance");
                  for (Row a :
                      d.list(
                          "SELECT email FROM utilisateurs WHERE role_id='RESPONSABLE' OR"
                              + " matricule=?",
                          p.s("matricule"))) {
                    String ref = msg + a.s("email") + p.s("id");
                    if (d.one("SELECT id FROM notifications WHERE unique_ref=?", ref).isEmpty())
                      count +=
                          d.run(
                              "INSERT INTO notifications(destinataire,texte,unique_ref)"
                                  + " VALUES(?,?,?)",
                              a.s("email"),
                              msg,
                              ref);
                  }
                }
                return count;
              });
      if (n > 0) version.incrementAndGet();
    } catch (Exception e) {
      log.warn("Alertes indisponibles {}", e.getClass());
    }
  }

  public void serve(Socket socket) {
    try (socket) {
      socket.setSoTimeout(120000);
      Utilisateur session = null;
      long last = 0;
      while (true) {
        Request q = receive(socket, Request.class);
        try {
          String op = q.op();
          Row r = q.args();
          if (op.equals("AUTH_LOGIN")) {
            session = null;
            String key = socket.getInetAddress().getHostAddress();
            check(
                attempts.merge(key, 1, Integer::sum) <= 10,
                "Trop de tentatives, réessayez dans une minute");
            Row a =
                db.tx(
                    d ->
                        d.one(
                            "SELECT * FROM utilisateurs WHERE email=? AND actif=1", r.s("email")));
            check(
                !a.isEmpty() && BCrypt.checkpw(r.s("secret"), a.s("secret")),
                "Identifiants incorrects");
            attempts.remove(key);
            session = new Utilisateur(a.s("email"), Role.valueOf(a.s("role_id")), a.s("matricule"));
            last = System.nanoTime();
          }
          check(session != null && System.nanoTime() - last < 1800000000000L, "Session expirée");
          final var user = session;
          boolean ping = op.equals("PING");
          if (!ping) last = System.nanoTime();
          boolean write = !ping && !Set.of("AUTH_LOGIN", "READ").contains(op);
          long v = version.get();
          Map<String, List<Row>> data =
              ping && r.s("version").equals("" + v)
                  ? null
                  : db.tx(
                      d -> {
                        check(
                            !d.one(
                                    "SELECT email FROM utilisateurs WHERE email=? AND actif=1",
                                    user.email())
                                .isEmpty(),
                            "Session expirée");
                        Lab lab = new Lab(d, user);
                        if (op.equals("IMPORT") || op.equals("APERCU")) {
                          check(user.admin(), "Accès refusé");
                          Csv.load(lab, r.s("table"), r.s("csv"));
                          if (op.equals("APERCU")) {
                            d.db().rollback();
                            return null;
                          }
                        } else if (write) lab.write(op, r);
                        return lab.read();
                      });
          if (write && !op.equals("APERCU") && !op.equals("VERIFIER")) version.incrementAndGet();
          send(socket, new Reply(q.id(), true, "OK", v, data));
        } catch (Exception ex) {
          String msg =
              ex instanceof ValidationException
                  ? ex.getMessage()
                  : ex instanceof java.sql.SQLException
                      ? "Doublon, référence ou valeur SQL invalide"
                      : "Vérifiez les champs, les dates et les nombres";
          if (ex instanceof java.sql.SQLException sql)
            log.warn("SQL {} / {}", sql.getSQLState(), sql.getErrorCode());
          send(socket, new Reply(q.id(), false, msg, version.get(), null));
        }
      }
    } catch (IOException ignored) {
      log.debug("Client déconnecté");
    }
  }
}
