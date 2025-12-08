package com.blazedemo.flightbooking.wiremock;

import com.blazedemo.flightbooking.config.FrameworkConfig;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;

/**
 * Utility class for managing WireMock server lifecycle.
 * <p>
 * This class provides support for both embedded and external WireMock instances.
 * It automatically detects whether an external WireMock service is running
 * (e.g., via Docker) and only starts an embedded instance if needed.
 * </p>
 * <p>
 * Configuration:
 * <ul>
 *   <li>Set system property {@code wiremock.embedded=false} to disable embedded mode</li>
 *   <li>Set system property {@code apiBaseUrl} to point to external WireMock service</li>
 * </ul>
 * </p>
 *
 * @see FrameworkConfig#apiBaseUrl()
 */
public final class WireMockSupport {

  private static WireMockServer server;

  private WireMockSupport() {
  }

  /**
   * Ensures a WireMock server is available for testing.
   * <p>
   * This method checks if an external WireMock service is already running
   * (via Docker or other means). If not, it starts an embedded WireMock instance.
   * The decision is based on:
   * <ul>
   *   <li>The {@code wiremock.embedded} system property</li>
   *   <li>Whether the configured API base URL points to localhost</li>
   *   <li>Whether a WireMock service is already listening on the configured port</li>
   * </ul>
   * </p>
   *
   * @param config the framework configuration containing API base URL and other settings
   */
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

  /**
   * Stops the embedded WireMock server if it was started.
   * <p>
   * This method should be called during test teardown to clean up resources.
   * It is safe to call even if no server was started.
   * </p>
   */
  public static synchronized void stop() {
    if (server != null) {
      server.stop();
      server = null;
    }
  }
}

