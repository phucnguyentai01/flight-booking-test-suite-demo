package com.blazedemo.flightbooking.ui.pages;

import com.blazedemo.flightbooking.utils.WaitUtils;
import java.util.Comparator;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class ReserveFlightsPage {

  private final WebDriver driver;

  private final By flightsTable = By.cssSelector("table.table");
  private final By flightRows = By.cssSelector("table.table tbody tr");
  private final By chooseFlightButtons = By.cssSelector("table.table tbody tr input[type='submit']");

  public ReserveFlightsPage(WebDriver driver) {
    this.driver = driver;
  }

  public boolean isLoaded() {
    return WaitUtils.waitForVisible(driver, flightsTable) != null;
  }

  public void chooseFirstFlight() {
    WebElement button = driver.findElements(chooseFlightButtons).stream()
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("No flights available"));
    button.click();
  }

  public FlightOption chooseCheapestFlight() {
    WaitUtils.waitForVisible(driver, flightsTable);
    List<WebElement> rows = driver.findElements(flightRows);
    WebElement cheapest = rows.stream()
        .min(Comparator.comparingDouble(this::extractPrice))
        .orElseThrow(() -> new IllegalStateException("No flights available"));

    String airline = cheapest.findElement(By.cssSelector("td:nth-child(3)")).getText();
    double price = extractPrice(cheapest);
    cheapest.findElement(By.cssSelector("input[type='submit']")).click();
    return new FlightOption(airline, price);
  }

  private double extractPrice(WebElement row) {
    List<WebElement> cells = row.findElements(By.tagName("td"));
    if (cells.isEmpty()) {
      throw new IllegalStateException("Unable to locate price cell in row");
    }
    String priceText = cells.get(cells.size() - 1)
        .getText()
        .replaceAll("[^0-9.]", "")
        .trim();
    return Double.parseDouble(priceText);
  }

  public record FlightOption(String airline, double price) {
  }
}

