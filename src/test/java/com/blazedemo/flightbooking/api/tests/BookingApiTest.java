package com.blazedemo.flightbooking.api.tests;

import com.blazedemo.flightbooking.core.BaseApiTest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import java.util.Map;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

@Epic("Flight Booking API")
@Feature("Availability and booking flows")
public class BookingApiTest extends BaseApiTest {

  @Test(groups = "api")
  @Story("Availability lookup")
  @Description("Should return available flights for given route")
  @Severity(SeverityLevel.CRITICAL)
  public void shouldReturnFlightOptions() {
    Response response = execute("GET", "/availability?from=Paris&to=Rome&date=2025-12-01", null);

    response.then()
        .statusCode(200)
        .body("origin", equalTo("Paris"))
        .body("destination", equalTo("Rome"))
        .body("flights", hasSize(greaterThan(0)));
  }

  @Test(groups = "api")
  @Story("Payment fallback")
  @Description("Should surface fallback path when payment provider is down")
  @Severity(SeverityLevel.NORMAL)
  public void shouldReturnFallbackWhenPaymentDown() {
    Response response = execute("POST", "/payments/charge", "{\"amount\": 350.0}");

    response.then()
        .statusCode(503)
        .body("status", equalTo("FALLBACK"))
        .body("retryAfterMinutes", equalTo(15));
  }

  @Test(groups = "api")
  @Story("Booking lifecycle")
  @Description("Should create a booking successfully")
  @Severity(SeverityLevel.CRITICAL)
  public void shouldCreateBooking() {
    Map<String, Object> payload = Map.of(
        "passengerId", "blazedemo-gold",
        "origin", "Paris",
        "destination", "Rome",
        "amount", 499.99,
        "currency", "USD"
    );

    Response response = execute("POST", "/bookings", payload);

    response.then()
        .statusCode(201)
        .body("status", equalTo("CONFIRMED"))
        .body("passengerId", equalTo("blazedemo-gold"))
        .body("bookingId", startsWith("BK-"));
  }

  @Test(groups = "api")
  @Story("Booking lifecycle")
  @Description("Should fetch an existing booking")
  @Severity(SeverityLevel.NORMAL)
  public void shouldRetrieveExistingBooking() {
    Response response = execute("GET", "/bookings/BK-2025-DEMO", null);

    response.then()
        .statusCode(200)
        .body("bookingId", equalTo("BK-2025-DEMO"))
        .body("segments", hasSize(1))
        .body("status", equalTo("CONFIRMED"));
  }

  @Test(groups = "api")
  @Story("Booking lifecycle")
  @Description("Should return 404 for a missing booking")
  @Severity(SeverityLevel.NORMAL)
  public void shouldReturnNotFoundForMissingBooking() {
    Response response = execute("GET", "/bookings/BK-UNKNOWN", null);

    response.then()
        .statusCode(404)
        .body("error", equalTo("BOOKING_NOT_FOUND"))
        .body("message", containsString("No booking"));
  }

  @Test(groups = "api")
  @Story("Booking lifecycle")
  @Description("Should cancel an existing booking")
  @Severity(SeverityLevel.CRITICAL)
  public void shouldCancelBooking() {
    Response response = execute("DELETE", "/bookings/BK-2025-DEMO", null);

    response.then()
        .statusCode(204);
  }
}

