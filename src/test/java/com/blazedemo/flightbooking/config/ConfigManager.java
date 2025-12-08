package com.blazedemo.flightbooking.config;

import org.aeonbits.owner.ConfigFactory;

/**
 * Provides singleton access to the framework configuration using Owner.
 * <p>
 * This class ensures a single, consistent configuration instance throughout the test execution.
 * Configuration values are loaded from environment-specific property files and can be overridden
 * via system properties.
 * </p>
 * <p>
 * Configuration loading order:
 * <ol>
 *   <li>Environment-specific properties file (e.g., {@code config/qe.properties})</li>
 *   <li>Default properties file ({@code config/qe.properties} as fallback)</li>
 *   <li>System properties (highest priority, overrides file values)</li>
 * </ol>
 * </p>
 *
 * @see FrameworkConfig
 */
public final class ConfigManager {

  private static final FrameworkConfig CONFIG =
      ConfigFactory.create(FrameworkConfig.class, System.getProperties());

  private ConfigManager() {
    // Prevent instantiation
  }

  /**
   * Gets the framework configuration instance.
   * <p>
   * This method returns a singleton configuration instance that is initialized once
   * and reused throughout the test execution. The configuration is validated to ensure
   * critical settings are properly set.
   * </p>
   *
   * @return the FrameworkConfig instance
   * @throws IllegalStateException if critical configuration values are missing or invalid
   */
  public static FrameworkConfig getConfig() {
    validateConfig(CONFIG);
    return CONFIG;
  }

  /**
   * Validates critical configuration values to ensure they are properly set.
   * <p>
   * This method checks that essential configuration properties are not null or empty.
   * If validation fails, an IllegalStateException is thrown with a descriptive message.
   * </p>
   *
   * @param config the configuration instance to validate
   * @throws IllegalStateException if critical configuration values are missing or invalid
   */
  private static void validateConfig(FrameworkConfig config) {
    if (config.baseUrl() == null || config.baseUrl().isBlank()) {
      throw new IllegalStateException(
          "Base URL is not configured. Check config files for env: " + config.env());
    }
    if (config.apiBaseUrl() == null || config.apiBaseUrl().isBlank()) {
      throw new IllegalStateException(
          "API Base URL is not configured. Check config files for env: " + config.env());
    }
    if (config.explicitWaitSec() <= 0) {
      throw new IllegalStateException(
          "Explicit wait timeout must be greater than 0. Current value: " + config.explicitWaitSec());
    }
    if (config.implicitWaitSec() < 0) {
      throw new IllegalStateException(
          "Implicit wait timeout cannot be negative. Current value: " + config.implicitWaitSec());
    }
  }
}

