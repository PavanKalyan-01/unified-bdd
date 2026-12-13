@ui
Feature: Account access
  Scenario: Sign in as an existing user
    Given I have an existing account
    When I sign in through the login page
    Then my dashboard displays my email
