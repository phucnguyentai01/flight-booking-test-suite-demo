package com.blazedemo.flightbooking.ui.pages;

import com.blazedemo.flightbooking.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class ConfirmationPage {

  private final WebDriver driver;

  private final By confirmationTable = By.cssSelector("table.table");
  private final By confirmationId = By.cssSelector("table.table tbody tr:nth-child(1) td:nth-child(2)");
  private final By statusCell = By.cssSelector("table.table tbody tr:nth-child(2) td:nth-child(2)");
  private final By amountCell = By.xpath("//table[@class='table']//td[text()='Amount']/following-sibling::td");

  public ConfirmationPage(WebDriver driver) {
    this.driver = driver;
  }

  public boolean isLoaded() {
    return WaitUtils.waitForVisible(driver, confirmationTable) != null;
  }

  public String getConfirmationId() {
    return driver.findElement(confirmationId).getText();
  }

  public String getStatus() {
    return driver.findElement(statusCell).getText();
  }

  public double getAmountValue() {
    String amountText = WaitUtils.waitForVisible(driver, amountCell)
        .getText()
        .replaceAll("[^0-9.]", "")
        .trim();
    return Double.parseDouble(amountText);
  }
}

