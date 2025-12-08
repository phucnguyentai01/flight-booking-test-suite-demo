package com.blazedemo.flightbooking.steps;

public final class ScenarioContextHolder {

  private static final ThreadLocal<ScenarioContext> CONTEXT =
      ThreadLocal.withInitial(ScenarioContext::new);

  private ScenarioContextHolder() {
  }

  public static ScenarioContext get() {
    return CONTEXT.get();
  }

  public static void remove() {
    CONTEXT.remove();
  }
}

