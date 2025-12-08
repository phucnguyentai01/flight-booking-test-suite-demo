package com.blazedemo.flightbooking.ui.pages;

import com.blazedemo.flightbooking.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

/**
 * Page Object Model class representing the flight purchase/payment page.
 * <p>
 * This page handles the final step of the booking process, allowing users
 * to enter passenger details and payment information before completing the purchase.
 * </p>
 */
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

  /**
   * Constructs a new PurchasePage instance.
   *
   * @param driver the WebDriver instance to use for interactions
   */
  public PurchasePage(WebDriver driver) {
    this.driver = driver;
  }

  /**
   * Fills in passenger contact information fields.
   *
   * @param name    the passenger's full name
   * @param address the street address
   * @param city    the city name
   * @param state   the state/province
   * @param zip     the zip/postal code
   * @return this PurchasePage instance for method chaining
   */
  public PurchasePage fillPassengerDetails(String name, String address, String city, String state,
      String zip) {
    clearAndType(nameField, name);
    clearAndType(addressField, address);
    clearAndType(cityField, city);
    clearAndType(stateField, state);
    clearAndType(zipCodeField, zip);
    return this;
  }

  /**
   * Fills in payment card information fields.
   *
   * @param cardType   the type of credit card (e.g., "Visa", "MasterCard")
   * @param number     the credit card number
   * @param month      the expiration month
   * @param year       the expiration year
   * @param nameOnCard the name printed on the card
   * @return this PurchasePage instance for method chaining
   */
  public PurchasePage fillPaymentDetails(String cardType, String number, String month, String year,
      String nameOnCard) {
    Select select = new Select(WaitUtils.waitForVisible(driver, cardTypeSelect));
    select.selectByVisibleText(cardType);
    clearAndType(cardNumberField, number);
    clearAndType(cardMonthField, month);
    clearAndType(cardYearField, year);
    clearAndType(nameOnCardField, nameOnCard);
    return this;
  }

  /**
   * Sets the "Remember Me" checkbox state.
   *
   * @param remember true to check the checkbox, false to leave it unchecked
   * @return this PurchasePage instance for method chaining
   */
  public PurchasePage rememberMe(boolean remember) {
    if (remember) {
      WaitUtils.waitForClickable(driver, rememberMeCheckbox);
      if (!driver.findElement(rememberMeCheckbox).isSelected()) {
        driver.findElement(rememberMeCheckbox).click();
      }
    }
    return this;
  }

  /**
   * Clicks the purchase button to complete the flight booking.
   * <p>
   * This action submits the form and navigates to the confirmation page.
   * </p>
   */
  public void purchaseFlight() {
    WaitUtils.waitForClickable(driver, purchaseButton).click();
  }

  private void clearAndType(By locator, String value) {
    WaitUtils.waitForVisible(driver, locator).clear();
    driver.findElement(locator).sendKeys(value);
  }
}

