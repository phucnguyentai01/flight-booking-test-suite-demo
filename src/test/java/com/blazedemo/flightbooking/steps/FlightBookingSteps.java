package com.blazedemo.flightbooking.steps;

import com.blazedemo.flightbooking.ui.pages.ConfirmationPage;
import com.blazedemo.flightbooking.ui.pages.HomePage;
import com.blazedemo.flightbooking.ui.pages.PurchasePage;
import com.blazedemo.flightbooking.ui.pages.ReserveFlightsPage;
import com.blazedemo.flightbooking.utils.CsvDataLoader;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.openqa.selenium.WebDriver;

public class FlightBookingSteps {

  private static final String PASSENGER_DATA_KEY = "passengerData";
  private static final String SELECTED_FLIGHT_PRICE = "selectedFlightPrice";
  private static final String SELECTED_FLIGHT_AIRLINE = "selectedFlightAirline";

  private final ScenarioContext context = ScenarioContextHolder.get();

  @Given("passenger {string} data is prepared")
  public void passengerDataIsPrepared(String passengerId) {
    List<Map<String, String>> rows = CsvDataLoader.load("data/passengers.csv");
    Map<String, String> match = rows.stream()
        .filter(row -> passengerId.equalsIgnoreCase(row.get("id")))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Passenger id not found: " + passengerId));
    context.put(PASSENGER_DATA_KEY, match);
  }

  @When("the traveler searches flights from {string} to {string}")
  public void travelerSearchesFlights(String fromCity, String toCity) {
    WebDriver driver = context.getDriver();
    new HomePage(driver)
        .chooseDeparture(fromCity)
        .chooseDestination(toCity)
        .searchFlights();
    Assertions.assertThat(new ReserveFlightsPage(driver).isLoaded())
        .as("Reserve flights page is displayed")
        .isTrue();
  }

  @When("they select the first available flight")
  public void selectFirstAvailableFlight() {
    WebDriver driver = context.getDriver();
    new ReserveFlightsPage(driver).chooseFirstFlight();
  }

  @When("they select the lowest priced flight")
  public void selectLowestPricedFlight() {
    WebDriver driver = context.getDriver();
    ReserveFlightsPage.FlightOption option = new ReserveFlightsPage(driver).chooseCheapestFlight();
    context.put(SELECTED_FLIGHT_PRICE, option.price());
    context.put(SELECTED_FLIGHT_AIRLINE, option.airline());
  }

  @When("they complete the purchase")
  public void completePurchase() {
    WebDriver driver = context.getDriver();
    Map<String, String> passenger = context.get(PASSENGER_DATA_KEY);
    if (passenger == null) {
      throw new IllegalStateException("Passenger data not initialised. Call step 'passenger data is prepared' first.");
    }

    new PurchasePage(driver)
        .fillPassengerDetails(passenger.get("fullName"), passenger.get("address"),
            passenger.get("city"), passenger.get("state"), passenger.get("zip"))
        .fillPaymentDetails(passenger.get("cardType"), passenger.get("cardNumber"),
            passenger.get("cardMonth"), passenger.get("cardYear"), passenger.get("fullName"))
        .rememberMe(true)
        .purchaseFlight();
  }

  @Then("a booking confirmation is displayed")
  public void bookingConfirmationDisplayed() {
    WebDriver driver = context.getDriver();
    ConfirmationPage confirmationPage = new ConfirmationPage(driver);
    Assertions.assertThat(confirmationPage.isLoaded())
        .isTrue();
    Assertions.assertThat(confirmationPage.getConfirmationId())
        .isNotBlank();
    context.put("confirmationId", confirmationPage.getConfirmationId());
  }

  @Then("the confirmation amount is recorded for the selected flight")
  public void confirmationAmountRecordedForSelectedFlight() {
    WebDriver driver = context.getDriver();
    ConfirmationPage confirmationPage = new ConfirmationPage(driver);
    Double selectedPrice = context.get(SELECTED_FLIGHT_PRICE);
    Assertions.assertThat(selectedPrice)
        .as("Selected flight price captured during reservation")
        .isNotNull();
    double confirmationAmount = confirmationPage.getAmountValue();
    context.put("confirmationAmount", confirmationAmount);
    Assertions.assertThat(confirmationAmount)
        .as("Confirmation amount should be greater or equal to the selected price")
        .isGreaterThanOrEqualTo(selectedPrice);
  }

  @Then("the confirmation amount is below {double}")
  public void confirmationAmountBelow(double threshold) {
    Double amount = context.get("confirmationAmount");
    if (amount == null) {
      ConfirmationPage confirmationPage = new ConfirmationPage(context.getDriver());
      amount = confirmationPage.getAmountValue();
      context.put("confirmationAmount", amount);
    }
    Assertions.assertThat(amount)
        .as("Confirmation amount should be below threshold")
        .isLessThan(threshold);
  }

  @Then("the traveler sees an airline assigned")
  public void travelerSeesAirlineAssigned() {
    String airline = context.get(SELECTED_FLIGHT_AIRLINE);
    Assertions.assertThat(airline)
        .as("Selected flight should capture airline")
        .isNotBlank();
  }
}

