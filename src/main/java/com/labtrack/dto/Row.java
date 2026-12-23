package com.labtrack.dto;

import java.time.LocalDate;
import java.util.*;

public class Row extends LinkedHashMap<String, String> {
  public Row() {}

  public Row(Object... pairs) {
    for (int i = 0; i < pairs.length; i += 2)
      put(pairs[i].toString(), Objects.toString(pairs[i + 1], ""));
  }

  public String s(String k) {
    return getOrDefault(k, "");
  }

  public boolean yes(String k) {
    return "1".equals(s(k));
  }

  public int num(String k) {
    return s(k).isBlank() ? 0 : Integer.parseInt(s(k));
  }

  public LocalDate date(String k) {
    return s(k).isBlank() ? null : LocalDate.parse(s(k));
  }

  public Row with(String k, Object v) {
    put(k, Objects.toString(v, ""));
    return this;
  }
}
