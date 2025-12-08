package com.blazedemo.flightbooking.ui.pages;

import com.blazedemo.flightbooking.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class PurchasePage {

  private final WebDriver driver;

  private final By nameField = By.id("inputName");
  private final By addressField = By.id("address");
  private final By cityField = By.id("city");
  private final By stateField = By.id("state");
  private final By zipCodeField = By.id("zipCode");
  private final By cardTypeSelect = By.id("cardType");
  private final By cardNumberField = By.id("creditCardNumber");
  private final By cardMonthField = By.id("creditCardMonth");
  private final By cardYearField = By.id("creditCardYear");
  private final By nameOnCardField = By.id("nameOnCard");
  private final By rememberMeCheckbox = By.id("rememberMe");
  private final By purchaseButton = By.cssSelector("input[type='submit']");

  public PurchasePage(WebDriver driver) {
    this.driver = driver;
  }

  public PurchasePage fillPassengerDetails(String name, String address, String city, String state,
      String zip) {
    clearAndType(nameField, name);
    clearAndType(addressField, address);
    clearAndType(cityField, city);
    clearAndType(stateField, state);
    clearAndType(zipCodeField, zip);
    return this;
  }

  public PurchasePage fillPaymentDetails(String cardType, String number, String month, String year,
      String nameOnCard) {
    WaitUtils.waitForVisible(driver, cardTypeSelect).sendKeys(cardType);
    clearAndType(cardNumberField, number);
    clearAndType(cardMonthField, month);
    clearAndType(cardYearField, year);
    clearAndType(nameOnCardField, nameOnCard);
    return this;
  }

  public PurchasePage rememberMe(boolean remember) {
    if (remember && !driver.findElement(rememberMeCheckbox).isSelected()) {
      driver.findElement(rememberMeCheckbox).click();
    }
    return this;
  }

  public void purchaseFlight() {
    driver.findElement(purchaseButton).click();
  }

  private void clearAndType(By locator, String value) {
    WaitUtils.waitForVisible(driver, locator).clear();
    driver.findElement(locator).sendKeys(value);
  }
}

