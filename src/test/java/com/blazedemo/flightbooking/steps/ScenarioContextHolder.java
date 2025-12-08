package com.blazedemo.flightbooking.steps;

/**
 * Thread-local holder for {@link ScenarioContext} instances.
 * <p>
 * This class provides thread-safe access to scenario-specific context data
 * for parallel test execution. Each thread maintains its own isolated context
 * instance, preventing data leakage between concurrent test scenarios.
 * </p>
 * <p>
 * Usage example:
 * <pre>
 * ScenarioContext context = ScenarioContextHolder.get();
 * context.put("key", "value");
 * String value = context.get("key");
 * </pre>
 * </p>
 *
 * @see ScenarioContext
 */
public final class ScenarioContextHolder {

  private static final ThreadLocal<ScenarioContext> CONTEXT =
      ThreadLocal.withInitial(ScenarioContext::new);

  private ScenarioContextHolder() {
  }

  /**
   * Gets the scenario context for the current thread.
   *
   * @return the ScenarioContext instance for the current thread
   */
  public static ScenarioContext get() {
    return CONTEXT.get();
  }

  /**
   * Removes the scenario context for the current thread.
   * <p>
   * This should be called after each scenario completes to prevent
   * memory leaks and ensure clean state for subsequent scenarios.
   * </p>
   */
  public static void remove() {
    CONTEXT.remove();
  }
}

