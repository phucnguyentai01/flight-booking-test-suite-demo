package com.blazedemo.flightbooking.steps;

import java.util.HashMap;
import java.util.Map;
import org.openqa.selenium.WebDriver;

public class ScenarioContext {

  private final Map<String, Object> data = new HashMap<>();
  private WebDriver driver;

  public WebDriver getDriver() {
    return driver;
  }

  public void setDriver(WebDriver driver) {
    this.driver = driver;
  }

  public void put(String key, Object value) {
    data.put(key, value);
  }

  @SuppressWarnings("unchecked")
  public <T> T get(String key) {
    return (T) data.get(key);
  }
}

