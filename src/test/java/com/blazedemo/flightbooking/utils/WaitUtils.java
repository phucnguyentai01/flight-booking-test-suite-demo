package com.blazedemo.flightbooking.utils;

import com.blazedemo.flightbooking.config.ConfigManager;
import com.blazedemo.flightbooking.config.FrameworkConfig;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Explicit wait helpers with centralised timeout configuration.
 */
public final class WaitUtils {

  private static final FrameworkConfig CONFIG = ConfigManager.getConfig();

  private WaitUtils() {
  }

  public static WebElement waitForVisible(WebDriver driver, By locator) {
    return wait(driver).until(ExpectedConditions.visibilityOfElementLocated(locator));
  }

  public static WebElement waitForClickable(WebDriver driver, By locator) {
    return wait(driver).until(ExpectedConditions.elementToBeClickable(locator));
  }

  public static boolean waitForUrlContains(WebDriver driver, String fragment) {
    return wait(driver).until(ExpectedConditions.urlContains(fragment));
  }

  private static WebDriverWait wait(WebDriver driver) {
    return new WebDriverWait(driver, Duration.ofSeconds(CONFIG.explicitWaitSec()));
  }
}

