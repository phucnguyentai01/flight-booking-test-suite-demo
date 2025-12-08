package com.blazedemo.flightbooking.runners;

import com.blazedemo.flightbooking.config.ConfigManager;
import com.blazedemo.flightbooking.config.FrameworkConfig;
import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.DataProvider;

@CucumberOptions(
    features = "classpath:features",
    glue = "com.blazedemo.flightbooking",
    plugin = {
        "pretty",
        "summary",
        "timeline:target/cucumber-timeline"
    },
    monochrome = true
)
public class CucumberUiTestRunner extends AbstractTestNGCucumberTests {

  static {
    System.setProperty("cucumber.filter.tags",
        System.getProperty("cucumber.filter.tags", "@ui"));
  }

  private final FrameworkConfig config = ConfigManager.getConfig();

  @Override
  @DataProvider(parallel = true)
  public Object[][] scenarios() {
    return config.parallelExecution() ? super.scenarios() : sequentialScenarios();
  }

  private Object[][] sequentialScenarios() {
    System.setProperty("cucumber.execution.parallel.enabled", "false");
    return super.scenarios();
  }
}

