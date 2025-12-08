package com.blazedemo.flightbooking.config;

import org.aeonbits.owner.ConfigFactory;

/**
 * Provides singleton access to the framework configuration using Owner.
 */
public final class ConfigManager {

  private static final FrameworkConfig CONFIG =
      ConfigFactory.create(FrameworkConfig.class, System.getProperties());

  private ConfigManager() {
  }

  public static FrameworkConfig getConfig() {
    return CONFIG;
  }
}

