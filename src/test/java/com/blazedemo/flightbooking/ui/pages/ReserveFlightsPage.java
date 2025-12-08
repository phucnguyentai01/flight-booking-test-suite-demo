package com.blazedemo.flightbooking.ui.pages;

import com.blazedemo.flightbooking.utils.WaitUtils;
import java.util.Comparator;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Page Object Model class representing the flight reservation selection page.
 * <p>
 * This page allows users to view available flights and select either the first
 * available flight or the cheapest option based on price comparison.
 * </p>
 */
public class ReserveFlightsPage {

  private final WebDriver driver;

  private final By flightsTable = By.cssSelector("table.table");
  private final By flightRows = By.cssSelector("table.table tbody tr");
  private final By chooseFlightButtons = By.cssSelector("table.table tbody tr input[type='submit']");

  /**
   * Constructs a new ReserveFlightsPage instance.
   *
   * @param driver the WebDriver instance to use for interactions
   */
  public ReserveFlightsPage(WebDriver driver) {
    this.driver = driver;
  }

  /**
   * Verifies that the flights table is visible, indicating the page has loaded.
   *
   * @return true if the flights table is visible, false otherwise
   */
  public boolean isLoaded() {
    return WaitUtils.waitForVisible(driver, flightsTable) != null;
  }

  /**
   * Selects the first available flight from the list.
   *
   * @throws IllegalStateException if no flights are available
   */
  public void chooseFirstFlight() {
    WebElement button = driver.findElements(chooseFlightButtons).stream()
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("No flights available"));
    button.click();
  }

  /**
   * Selects the cheapest flight option based on price comparison.
   * <p>
   * This method compares all available flights and selects the one with
   * the lowest price, returning flight details for verification.
   * </p>
   *
   * @return a FlightOption record containing the airline name and price
   * @throws IllegalStateException if no flights are available
   */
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

  /**
   * Record representing flight option details.
   *
   * @param airline the airline name
   * @param price   the flight price
   */
  public record FlightOption(String airline, double price) {
  }
}

