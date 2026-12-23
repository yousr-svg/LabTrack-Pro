package com.labtrack.database;

import com.labtrack.dao.Dao;
import java.nio.charset.StandardCharsets;
import java.sql.*;

public record Database(String url, String user, String password) {
  public static Database configured() {
    var env = System.getenv();
    return new Database(
        env.getOrDefault(
            "LAB_URL", "jdbc:mysql://127.0.0.1:3357/labtrack_db?connectionTimeZone=LOCAL"),
        env.getOrDefault("LAB_USER", "labtrack"),
        env.getOrDefault("LAB_PASSWORD", ""));
  }

  public interface Work<T> {
    T apply(Dao d) throws Exception;
  }

  public <T> T tx(Work<T> task) throws Exception {
    try (Connection c = DriverManager.getConnection(url, user, password)) {
      c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
      c.setAutoCommit(false);
      try {
        T result = task.apply(new Dao(c));
        c.commit();
        return result;
      } catch (Exception ex) {
        c.rollback();
        throw ex;
      }
    }
  }

  private void script(Dao d, String name) throws Exception {
    try (var in = getClass().getResourceAsStream("/database/" + name + ".sql")) {
      String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      if (url.startsWith("jdbc:h2")) sql = sql.replace(" ENGINE=InnoDB", "");
      for (String cmd : sql.split(";")) if (!cmd.isBlank()) d.run(cmd);
    }
  }

  public void init(boolean demo) throws Exception {
    tx(
        d -> {
          script(d, "schema");
          return null;
        });
    tx(
        d -> {
          if (d.one("SELECT * FROM roles").isEmpty()) {
            script(d, "seed");
            if (demo) Demo.fill(d);
            else Demo.admin(d, System.getenv("LAB_ADMIN_PASSWORD"));
          }
          return null;
        });
  }
}
