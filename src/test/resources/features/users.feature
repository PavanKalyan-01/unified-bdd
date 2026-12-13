@api
Feature: User profiles
  Scenario: Create and retrieve a user
    Given I create a unique user through the API
    When I fetch the new user by ID
    Then the response matches the user schema and the original profile
