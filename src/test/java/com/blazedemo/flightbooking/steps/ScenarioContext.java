package com.blazedemo.flightbooking.steps;

import java.util.HashMap;
import java.util.Map;
import org.openqa.selenium.WebDriver;

/**
 * Thread-safe context storage for sharing data between Cucumber step definitions.
 * <p>
 * This class provides a simple key-value store for passing test data between steps
 * within the same scenario execution. It also maintains a reference to the WebDriver
 * instance for the current scenario.
 * </p>
 *
 * @see ScenarioContextHolder
 */
public class ScenarioContext {

  private final Map<String, Object> data = new HashMap<>();
  private WebDriver driver;

  /**
   * Gets the WebDriver instance associated with this scenario context.
   *
   * @return the WebDriver instance, or null if not set
   */
  public WebDriver getDriver() {
    return driver;
  }

  /**
   * Sets the WebDriver instance for this scenario context.
   *
   * @param driver the WebDriver instance to associate with this context
   */
  public void setDriver(WebDriver driver) {
    this.driver = driver;
  }

  /**
   * Stores a value in the context with the specified key.
   *
   * @param key   the key to store the value under
   * @param value the value to store
   */
  public void put(String key, Object value) {
    data.put(key, value);
  }

  /**
   * Retrieves a value from the context by key.
   *
   * @param <T> the expected type of the value
   * @param key the key to retrieve the value for
   * @return the value associated with the key, or null if not found
   * @throws ClassCastException if the stored value cannot be cast to the expected type
   */
  @SuppressWarnings("unchecked")
  public <T> T get(String key) {
    return (T) data.get(key);
  }
}

