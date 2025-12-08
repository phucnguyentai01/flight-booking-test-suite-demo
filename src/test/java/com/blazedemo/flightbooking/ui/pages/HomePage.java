package com.blazedemo.flightbooking.ui.pages;

import com.blazedemo.flightbooking.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

public class HomePage {

  private final WebDriver driver;

  private final By departureSelect = By.name("fromPort");
  private final By destinationSelect = By.name("toPort");
  private final By findFlightsButton = By.cssSelector("input[type='submit']");

  public HomePage(WebDriver driver) {
    this.driver = driver;
  }

  public HomePage chooseDeparture(String city) {
    Select select = new Select(WaitUtils.waitForVisible(driver, departureSelect));
    select.selectByVisibleText(city);
    return this;
  }

  public HomePage chooseDestination(String city) {
    Select select = new Select(WaitUtils.waitForVisible(driver, destinationSelect));
    select.selectByVisibleText(city);
    return this;
  }

  public void searchFlights() {
    WaitUtils.waitForClickable(driver, findFlightsButton).click();
  }
}

