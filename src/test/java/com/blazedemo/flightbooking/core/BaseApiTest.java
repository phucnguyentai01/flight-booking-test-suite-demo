package com.blazedemo.flightbooking.core;

import com.blazedemo.flightbooking.config.ConfigManager;
import com.blazedemo.flightbooking.config.FrameworkConfig;
import com.blazedemo.flightbooking.wiremock.WireMockSupport;
import io.qameta.allure.Allure;
import io.qameta.allure.Step;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;

/**
 * Base class that prepares REST Assured configuration and Allure attachments.
 */
public abstract class BaseApiTest {

  protected FrameworkConfig config;
  protected RequestSpecification requestSpec;

  @BeforeClass(alwaysRun = true)
  public void setUpApi() {
    config = ConfigManager.getConfig();
    WireMockSupport.ensureStarted(config);
    RestAssured.baseURI = config.apiBaseUrl();
    requestSpec = new RequestSpecBuilder()
        .setContentType(ContentType.JSON)
        .setAccept(ContentType.JSON)
        .build();

    Allure.addAttachment("API Context",
        "Base URI: " + RestAssured.baseURI + "\n" + "Environment: " + config.env());
  }

  @Step("{method} {endpoint}")
  protected Response execute(String method, String endpoint, Object payload) {
    RequestSpecification spec = RestAssured.given().spec(requestSpec);
    if (payload != null) {
      spec.body(payload);
    }

    Response response = switch (method.toUpperCase()) {
      case "GET" -> spec.get(endpoint);
      case "POST" -> spec.post(endpoint);
      case "PUT" -> spec.put(endpoint);
      case "PATCH" -> spec.patch(endpoint);
      case "DELETE" -> spec.delete(endpoint);
      default -> throw new IllegalArgumentException("Unsupported HTTP method: " + method);
    };

    attachRequestResponse(method, endpoint, payload, response);
    return response;
  }

  private void attachRequestResponse(String method, String endpoint, Object payload,
      Response response) {
    String request = "Method: " + method + "\n"
        + "Endpoint: " + endpoint + "\n"
        + "Body: " + (payload == null ? "<empty>" : payload.toString());
    Allure.addAttachment("Request", request);

    String responseDetails = "Status: " + response.getStatusCode() + "\n"
        + "Body: " + response.getBody().asPrettyString();
    Allure.addAttachment("Response", responseDetails);
  }

  @AfterClass(alwaysRun = true)
  public void tearDownApi() {
    WireMockSupport.stop();
  }
}

