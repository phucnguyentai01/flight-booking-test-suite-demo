package com.blazedemo.flightbooking.ui.pages;

import com.blazedemo.flightbooking.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object Model class representing the booking confirmation page.
 * <p>
 * This page displays the final booking confirmation details including
 * confirmation ID, status, and total amount after a successful purchase.
 * </p>
 */
public class ConfirmationPage {

  private final WebDriver driver;

  private final By confirmationTable = By.cssSelector("table.table");
  private final By confirmationId = By.cssSelector("table.table tbody tr:nth-child(1) td:nth-child(2)");
  private final By statusCell = By.cssSelector("table.table tbody tr:nth-child(2) td:nth-child(2)");
  private final By amountCell = By.xpath("//table[@class='table']//td[text()='Amount']/following-sibling::td");

  /**
   * Constructs a new ConfirmationPage instance.
   *
   * @param driver the WebDriver instance to use for interactions
   */
  public ConfirmationPage(WebDriver driver) {
    this.driver = driver;
  }

  /**
   * Verifies that the confirmation table is visible, indicating the page has loaded.
   *
   * @return true if the confirmation table is visible, false otherwise
   */
  public boolean isLoaded() {
    return WaitUtils.waitForVisible(driver, confirmationTable) != null;
  }

  /**
   * Retrieves the booking confirmation ID from the confirmation page.
   *
   * @return the confirmation ID as a string
   */
  public String getConfirmationId() {
    return driver.findElement(confirmationId).getText();
  }

  /**
   * Retrieves the booking status from the confirmation page.
   *
   * @return the booking status as a string
   */
  public String getStatus() {
    return driver.findElement(statusCell).getText();
  }

  /**
   * Extracts and returns the total booking amount as a numeric value.
   * <p>
   * This method parses the amount text, removing currency symbols and formatting,
   * then converts it to a double value.
   * </p>
   *
   * @return the booking amount as a double value
   * @throws NumberFormatException if the amount text cannot be parsed
   */
  public double getAmountValue() {
    String amountText = WaitUtils.waitForVisible(driver, amountCell)
        .getText()
        .replaceAll("[^0-9.]", "")
        .trim();
    return Double.parseDouble(amountText);
  }
}

