package com.labtrack.network.client;

import static com.labtrack.network.protocol.Wire.*;

import com.labtrack.dto.Row;
import java.io.*;
import java.net.*;
import java.util.UUID;

public class LabTrackClient implements AutoCloseable {
  private final int serverPort;

  public LabTrackClient() {
    this(port());
  }

  public LabTrackClient(int port) {
    serverPort = port;
  }

  private volatile Socket socket;

  public synchronized Reply call(String op, Row args) throws IOException {
    if (op.equals("AUTH_LOGIN")) {
      close();
      String host = System.getenv().getOrDefault("LAB_HOST", "127.0.0.1");
      if (InetAddress.getByName(host).isLoopbackAddress()
          && !Boolean.parseBoolean(System.getenv("LAB_TLS"))) socket = new Socket();
      else {
        var ssl =
            (javax.net.ssl.SSLSocket) javax.net.ssl.SSLSocketFactory.getDefault().createSocket();
        var params = ssl.getSSLParameters();
        params.setEndpointIdentificationAlgorithm("HTTPS");
        ssl.setSSLParameters(params);
        socket = ssl;
      }
      socket.connect(new InetSocketAddress(host, serverPort), 4000);
      socket.setSoTimeout(30000);
    }
    if (socket == null) throw new IOException();
    var q = new Request(UUID.randomUUID().toString(), op, args);
    send(socket, q);
    var a = receive(socket, Reply.class);
    if (!q.id().equals(a.id())) throw new IOException();
    return a;
  }

  public void close() throws IOException {
    if (socket != null) socket.close();
  }
}
