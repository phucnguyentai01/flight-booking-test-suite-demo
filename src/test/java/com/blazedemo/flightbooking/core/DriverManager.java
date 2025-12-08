package com.blazedemo.flightbooking.core;

import com.blazedemo.flightbooking.config.ConfigManager;
import com.blazedemo.flightbooking.config.FrameworkConfig;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

/**
 * Centralised WebDriver lifecycle manager with ThreadLocal support for parallel execution.
 */
public final class DriverManager {

  private static final ThreadLocal<WebDriver> DRIVERS = new ThreadLocal<>();

  private DriverManager() {
  }

  public static void start() {
    FrameworkConfig config = ConfigManager.getConfig();
    WebDriver driver;

    if ("remote".equalsIgnoreCase(config.browser())) {
      driver = createRemoteDriver(config);
    } else {
      driver = createLocalChrome(config);
    }

    driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(config.implicitWaitSec()));
    driver.manage().window().maximize();
    DRIVERS.set(driver);
  }

  private static WebDriver createLocalChrome(FrameworkConfig config) {
    WebDriverManager.chromedriver().setup();
    ChromeOptions options = buildChromeOptions(config);
    return new ChromeDriver(options);
  }

  private static WebDriver createRemoteDriver(FrameworkConfig config) {
    try {
      MutableCapabilities options = buildChromeOptions(config);
      return new RemoteWebDriver(new URL(config.gridUrl()), options);
    } catch (MalformedURLException e) {
      throw new IllegalStateException("Invalid grid URL: " + config.gridUrl(), e);
    }
  }

  private static ChromeOptions buildChromeOptions(FrameworkConfig config) {
    ChromeOptions options = new ChromeOptions();
    options.addArguments("--no-sandbox", "--disable-dev-shm-usage");
    if (config.headless()) {
      options.addArguments("--headless=new");
    }
    return options;
  }

  public static WebDriver getDriver() {
    WebDriver driver = DRIVERS.get();
    if (driver == null) {
      throw new IllegalStateException("Driver not initialised for this thread");
    }
    return driver;
  }

  public static void stop() {
    WebDriver driver = DRIVERS.get();
    if (driver != null) {
      driver.quit();
      DRIVERS.remove();
    }
  }
}

