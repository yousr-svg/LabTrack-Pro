package com.labtrack.network.protocol;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.labtrack.dto.Row;
import java.io.*;
import java.net.*;
import java.util.*;

public class Wire {
  public record Request(String id, String op, Row args) {}

  public record Reply(
      String id, boolean ok, String message, long version, Map<String, List<Row>> data) {}

  static final ObjectMapper JSON = new ObjectMapper();

  public static int port() {
    return Integer.parseInt(System.getenv().getOrDefault("LAB_PORT", "5050"));
  }

  public static void send(Socket s, Object o) throws IOException {
    byte[] b = JSON.writeValueAsBytes(o);
    if (b.length > 8000000) throw new IOException("Volume trop important");
    var out = new DataOutputStream(s.getOutputStream());
    out.writeInt(b.length);
    out.write(b);
    out.flush();
  }

  public static <T> T receive(Socket s, Class<T> type) throws IOException {
    var in = new DataInputStream(s.getInputStream());
    int n = in.readInt();
    if (n <= 0 || n > 8000000) throw new IOException("Taille incorrecte");
    byte[] b = new byte[n];
    in.readFully(b);
    return JSON.readValue(b, type);
  }
}
