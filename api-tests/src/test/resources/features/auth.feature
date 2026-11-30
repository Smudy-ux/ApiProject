Feature: Authentication

  @Happy
  Scenario: Login with valid credentials
    When I log in with username "sparta" and password "global"
    Then the response status should be 200
    And the response should contain a token

  @Sad
  Scenario Outline: Login with invalid credentials - <case>
    Given I use test case "<case>" from "invalid_logins.csv"
    When I log in with the test case credentials
    Then the response status should be 401

    Examples:
      | case                          |
      | wrong password                |
      | wrong username                |
      | both wrong                    |
      | empty password                |
      | both empty                    |
      | username wrong case           |
      | password wrong case           |
      | username and password swapped |
