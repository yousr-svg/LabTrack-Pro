package com.labtrack.dao;

import com.labtrack.dto.Row;
import java.sql.*;
import java.util.*;

public record Dao(Connection db) {
  private PreparedStatement prepare(String sql, Object... args) throws SQLException {
    var p = db.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
    for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
    return p;
  }

  public List<Row> list(String sql, Object... args) throws SQLException {
    try (var p = prepare(sql, args);
        var rs = p.executeQuery()) {
      List<Row> rows = new ArrayList<>();
      var m = rs.getMetaData();
      while (rs.next()) {
        Row row = new Row();
        for (int i = 1; i <= m.getColumnCount(); i++)
          row.with(m.getColumnLabel(i).toLowerCase(Locale.ROOT), rs.getString(i));
        rows.add(row);
      }
      return rows;
    }
  }

  public Row one(String sql, Object... args) throws SQLException {
    return list(sql, args).stream().findFirst().orElseGet(Row::new);
  }

  public long run(String sql, Object... args) throws SQLException {
    try (var p = prepare(sql, args)) {
      int n = p.executeUpdate();
      try (var keys = p.getGeneratedKeys()) {
        return keys.next() && keys.getObject(1) instanceof Number key ? key.longValue() : n;
      }
    }
  }
}
