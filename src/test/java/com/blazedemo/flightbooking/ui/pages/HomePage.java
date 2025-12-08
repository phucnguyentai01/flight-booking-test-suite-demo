package com.blazedemo.flightbooking.ui.pages;

import com.blazedemo.flightbooking.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

/**
 * Page Object Model class representing the BlazeDemo home page.
 * <p>
 * This page allows users to select departure and destination cities and search for available flights.
 * It implements the Page Object Model pattern to encapsulate page-specific logic and locators.
 * </p>
 * <p>
 * The class provides a fluent interface through method chaining, allowing for readable test code:
 * </p>
 * <pre>
 * new HomePage(driver)
 *     .chooseDeparture("Paris")
 *     .chooseDestination("Rome")
 *     .searchFlights();
 * </pre>
 *
 * @see ReserveFlightsPage
 */
public class HomePage {

  private final WebDriver driver;

  private final By departureSelect = By.name("fromPort");
  private final By destinationSelect = By.name("toPort");
  private final By findFlightsButton = By.cssSelector("input[type='submit']");

  /**
   * Constructs a new HomePage instance.
   *
   * @param driver the WebDriver instance to use for interactions
   */
  public HomePage(WebDriver driver) {
    this.driver = driver;
  }

  /**
   * Selects the departure city from the dropdown.
   * <p>
   * This method waits for the departure dropdown to be visible before selecting the city.
   * </p>
   *
   * @param city the departure city name (e.g., "Paris", "Boston")
   * @return this HomePage instance for method chaining
   */
  public HomePage chooseDeparture(String city) {
    Select select = new Select(WaitUtils.waitForVisible(driver, departureSelect));
    select.selectByVisibleText(city);
    return this;
  }

  /**
   * Selects the destination city from the dropdown.
   * <p>
   * This method waits for the destination dropdown to be visible before selecting the city.
   * </p>
   *
   * @param city the destination city name (e.g., "Rome", "London")
   * @return this HomePage instance for method chaining
   */
  public HomePage chooseDestination(String city) {
    Select select = new Select(WaitUtils.waitForVisible(driver, destinationSelect));
    select.selectByVisibleText(city);
    return this;
  }

  /**
   * Clicks the "Find Flights" button to search for available flights.
   * <p>
   * This action navigates to the flight reservation page after clicking the search button.
   * The method waits for the button to be clickable before performing the click action.
   * </p>
   */
  public void searchFlights() {
    WaitUtils.waitForClickable(driver, findFlightsButton).click();
  }
}

