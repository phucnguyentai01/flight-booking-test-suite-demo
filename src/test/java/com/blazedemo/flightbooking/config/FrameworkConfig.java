package com.blazedemo.flightbooking.config;

import org.aeonbits.owner.Config;
import org.aeonbits.owner.Config.Sources;

@Sources({"classpath:config/${env}.properties", "classpath:config/test.properties"})
public interface FrameworkConfig extends Config {

  // Environment
  @Key("env")
  @DefaultValue("local")
  String env();

  // URLs
  @Key("baseUrl")
  @DefaultValue("https://blazedemo.com")
  String baseUrl();

  @Key("apiBaseUrl")
  @DefaultValue("http://localhost:8081")
  String apiBaseUrl();

  // Browser/Grid
  @Key("browser")
  @DefaultValue("chrome")
  String browser();

  @Key("gridUrl")
  @DefaultValue("http://localhost:4444/wd/hub")
  String gridUrl();

  @Key("headless")
  @DefaultValue("true")
  boolean headless();

  @Key("implicitWaitSec")
  @DefaultValue("5")
  int implicitWaitSec();

  @Key("explicitWaitSec")
  @DefaultValue("15")
  int explicitWaitSec();

  @Key("parallel.execution")
  @DefaultValue("true")
  boolean parallelExecution();

  @Key("max.parallel.threads")
  @DefaultValue("4")
  int maxParallelThreads();

  // Reporting
  @Key("allure.results.dir")
  @DefaultValue("target/allure-results")
  String allureResultsDir();
}

