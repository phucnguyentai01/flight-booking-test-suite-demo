package com.blazedemo.flightbooking.core;

import com.blazedemo.flightbooking.config.ConfigManager;
import com.blazedemo.flightbooking.config.FrameworkConfig;
import io.qameta.allure.Allure;
import io.qameta.allure.Attachment;
import io.qameta.allure.Step;
import java.io.ByteArrayInputStream;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;

/**
 * Base class providing WebDriver lifecycle hooks and Allure reporting helpers.
 */
public abstract class BaseUiTest {

  protected FrameworkConfig config;
  protected WebDriver driver;

  @BeforeSuite(alwaysRun = true)
  public void beforeSuite() {
    config = ConfigManager.getConfig();
    Allure.addAttachment("Test Configuration",
        "Environment: " + config.env() + "\n"
            + "Base URL: " + config.baseUrl() + "\n"
            + "Browser: " + config.browser());
  }

  @BeforeMethod(alwaysRun = true)
  public void startDriver() {
    DriverManager.start();
    driver = DriverManager.getDriver();
    driver.get(config.baseUrl());
  }

  @AfterMethod(alwaysRun = true)
  public void stopDriver(ITestResult result) {
    if (!result.isSuccess()) {
      captureScreenshot(result.getName());
      capturePageSource(result.getName());
    }
    DriverManager.stop();
  }

  @Step("Capture screenshot: {testName}")
  protected void captureScreenshot(String testName) {
    if (driver instanceof TakesScreenshot screenshot) {
      byte[] data = screenshot.getScreenshotAs(OutputType.BYTES);
      Allure.addAttachment(testName + " - screenshot", new ByteArrayInputStream(data));
    }
  }

  @Attachment(value = "{testName} - page source", type = "text/html")
  protected String capturePageSource(String testName) {
    return driver != null ? driver.getPageSource() : "";
  }
}

