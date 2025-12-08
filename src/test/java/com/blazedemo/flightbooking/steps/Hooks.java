package com.blazedemo.flightbooking.steps;

import com.blazedemo.flightbooking.config.ConfigManager;
import com.blazedemo.flightbooking.config.FrameworkConfig;
import com.blazedemo.flightbooking.core.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.qameta.allure.Allure;
import java.io.ByteArrayInputStream;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

public class Hooks {

  private ScenarioContext context;
  private final FrameworkConfig config;

  public Hooks() {
    this.context = ScenarioContextHolder.get();
    this.config = ConfigManager.getConfig();
  }

  @Before
  public void beforeScenario(Scenario scenario) {
    context = ScenarioContextHolder.get();
    DriverManager.start();
    WebDriver driver = DriverManager.getDriver();
    context.setDriver(driver);

    String baseUrl = config.baseUrl();
    if (baseUrl == null || baseUrl.isBlank()) {
      throw new IllegalStateException("Base URL is not configured. Check config files for env: " + config.env());
    }

    driver.get(baseUrl);

    Allure.addAttachment("Scenario", scenario.getName());
  }

  @After
  public void afterScenario(Scenario scenario) {
    WebDriver driver = context.getDriver();
    if (driver != null && scenario.isFailed() && driver instanceof TakesScreenshot screenshot) {
      byte[] data = screenshot.getScreenshotAs(OutputType.BYTES);
      Allure.addAttachment("Failure screenshot", new ByteArrayInputStream(data));
    }
    DriverManager.stop();
    ScenarioContextHolder.remove();
  }
}

