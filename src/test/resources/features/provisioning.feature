@e2e
Feature: Account provisioning
  Scenario: A newly provisioned user can sign in
    Given I create a unique user through the API
    When I sign in through the login page
    Then my dashboard displays my email
    And the dashboard shows the provisioned name and ID
    When I delete the new user through the API
    Then the user can no longer be fetched
