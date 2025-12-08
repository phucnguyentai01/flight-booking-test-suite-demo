package com.blazedemo.flightbooking.wiremock;

import com.blazedemo.flightbooking.config.FrameworkConfig;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;

public final class WireMockSupport {

  private static WireMockServer server;

  private WireMockSupport() {
  }

  public static synchronized void ensureStarted(FrameworkConfig config) {
    if (server != null && server.isRunning()) {
      return;
    }

    // Check if embedded WireMock is disabled via system property
    String embeddedWireMock = System.getProperty("wiremock.embedded", "true");
    if ("false".equalsIgnoreCase(embeddedWireMock)) {
      return; // Use external WireMock service (e.g. Docker container)
    }

    // Check if apiBaseUrl points to external service (not localhost)
    String apiBaseUrl = System.getProperty("apiBaseUrl", config.apiBaseUrl());
    if (!apiBaseUrl.contains("localhost") && !apiBaseUrl.contains("127.0.0.1")) {
      return; // assume remote WireMock already running (e.g. via docker compose)
    }

    // Extract port from apiBaseUrl (default to 8080 if not specified)
    int port = 8080;
    try {
      java.net.URL url = new java.net.URL(apiBaseUrl);
      int urlPort = url.getPort();
      if (urlPort != -1) {
        port = urlPort;
      }
    } catch (Exception e) {
      // Use default port 8080 if URL parsing fails
    }

    // Check if the port from apiBaseUrl is already in use (external WireMock service running)
    try {
      java.net.Socket socket = new java.net.Socket();
      socket.connect(new java.net.InetSocketAddress("localhost", port), 1000);
      socket.close();
      // Port is open, assume external WireMock service is running
      return;
    } catch (Exception e) {
      // Port is not open, start embedded WireMock
    }

    WireMockConfiguration configuration = WireMockConfiguration.wireMockConfig()
        .port(port)
        .usingFilesUnderClasspath("wiremock");
    server = new WireMockServer(configuration);
    server.start();
  }

  public static synchronized void stop() {
    if (server != null) {
      server.stop();
      server = null;
    }
  }
}

