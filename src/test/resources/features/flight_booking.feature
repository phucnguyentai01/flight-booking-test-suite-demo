@ui
Feature: Flight booking confirmation
  As a traveler
  I want to complete a flight booking on BlazeDemo
  So that I can validate production-grade automation flows

  @critical
  Scenario Outline: Successful booking for preferred route
    Given passenger "<passengerId>" data is prepared
    When the traveler searches flights from "<origin>" to "<destination>"
    And they select the first available flight
    And they complete the purchase
    Then a booking confirmation is displayed

    Examples:
      | passengerId     | origin | destination |
      | blazedemo-gold  | Paris  | Rome        |
      | global-explorer | Boston | Rome        |

  Scenario: Booking the lowest priced flight stays under budget
    Given passenger "blazedemo-gold" data is prepared
    When the traveler searches flights from "Boston" to "Rome"
    And they select the lowest priced flight
    And they complete the purchase
    Then a booking confirmation is displayed
    And the confirmation amount is recorded for the selected flight
    And the confirmation amount is below 1000
    And the traveler sees an airline assigned

