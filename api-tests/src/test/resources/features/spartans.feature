Feature: Spartans

  @Happy
  Scenario: Get all spartans with a valid token
    When I have a valid token
    And I request all spartans
    Then the response status should be 200
    And the response should contain all spartans

  @Sad
  Scenario: Get all spartans with an invalid token
    When I don't have a valid token
    And I request all spartans
    Then the response status should be 401

  @Happy
  Scenario: Create a new spartan with valid details
    When I have a valid token
    And I create a spartan with valid details
    Then the response status should be 200
    And the response should contain the created spartan details

  @Sad
  Scenario: Create a new spartan with an invalid token
    When I don't have a valid token
    And I create a spartan with valid details
    Then the response status should be 401

  @Happy
  Scenario Outline: Create a spartan with valid boundary or optional values - <case>
    Given I use test case "<case>" from "valid_spartans.csv"
    When I have a valid token
    And I create a spartan with the test case details
    Then the response status should be 200
    And the response should contain the created spartan details

    Examples:
      | case                           |
      | firstName minimum length       |
      | lastName minimum length        |
      | firstName maximum length       |
      | lastName maximum length        |
      | university empty               |
      | degree empty and not graduated |

  @Sad
  Scenario Outline: Create a spartan with invalid data - <case>
    Given I use test case "<case>" from "invalid_spartans.csv"
    When I have a valid token
    And I create a spartan with the test case details
    Then the response status should be 400
    And the response should have a validation error for the test case field

    Examples:
      | case                  |
      | firstName empty       |
      | lastName empty        |
      | firstName too short   |
      | lastName too short    |
      | firstName too long    |
      | lastName too long     |
      | course does not exist |

  @Happy
  Scenario: Get one spartan by id
    When I have a valid token
    And I request spartan "1"
    Then the response status should be 200
    And the response should contain spartan 1 "Sparty" "McFly" on course "TECH 300" in stream "C# Dev"

  @Sad
  Scenario: Get one spartan with an invalid token
    When I don't have a valid token
    And I request spartan "1"
    Then the response status should be 401

  @Sad
  Scenario Outline: Get a spartan with an invalid id - <case>
    Given I use test case "<case>" from "invalid_spartan_ids.csv"
    When I have a valid token
    And I request the test case spartan
    Then the response status should be the test case status

    Examples:
      | case           |
      | zero           |
      | negative       |
      | does not exist |
      | letters        |
      | decimal        |
      | symbols        |

  @Happy
  Scenario: Delete a spartan
    When I have a valid token
    And a spartan exists that I can delete
    And I delete that spartan
    Then the response status should be 204
    And that spartan should no longer exist

  @Sad
  Scenario: Delete a spartan that was already deleted
    When I have a valid token
    And a spartan exists that I can delete
    And I delete that spartan
    And I delete that spartan
    Then the response status should be 404

  @Sad
  Scenario: Delete a spartan with an invalid token
    When I have a valid token
    And a spartan exists that I can delete
    And I don't have a valid token
    And I delete that spartan
    Then the response status should be 401
    And that spartan should still exist

  @Sad
  Scenario Outline: Delete a spartan with an invalid id - <case>
    Given I use test case "<case>" from "invalid_spartan_ids.csv"
    When I have a valid token
    And I delete the test case spartan
    Then the response status should be the test case status

    Examples:
      | case           |
      | zero           |
      | negative       |
      | does not exist |
      | letters        |
      | decimal        |
      | symbols        |

  @Happy
  Scenario: Update a spartan
    When I have a valid token
    And a spartan exists that I can update
    And I update that spartan with firstName "Updated"
    Then the response status should be 204
    And that spartan should have firstName "Updated"

  @Sad
  Scenario: Update a spartan with an invalid token
    When I have a valid token
    And a spartan exists that I can update
    And I don't have a valid token
    And I update that spartan with firstName "Updated"
    Then the response status should be 401
    And that spartan should have firstName "Testing"

  @Sad
  Scenario: Update a spartan when the body id does not match the url id
    When I have a valid token
    And a spartan exists that I can update
    And I update that spartan using id 999 in the body
    Then the response status should be 400
    And the response should not have a validation error for "Course"
    And that spartan should have firstName "Testing"

  @Sad
  Scenario: Update a spartan that does not exist
    When I have a valid token
    And I update spartan 999 with firstName "Updated"
    Then the response status should be 404

  @Sad
  Scenario Outline: Update a spartan with an invalid firstName
    When I have a valid token
    And a spartan exists that I can update
    And I update that spartan with firstName "<firstName>"
    Then the response status should be 400
    And the response should have a validation error for "FirstName"
    And that spartan should have firstName "Testing"

    Examples:
      | firstName                                           |
      |                                                     |
      | Short                                               |
      | AbcdefghijAbcdefghijAbcdefghijAbcdefghijAbcdefghijk |

  @Happy
  Scenario: Create a spartan with a full course object
    When I have a valid token
    And I create a spartan with a full course object
    Then that spartan should be saved
    And the response status should be 201

  @Sad
  Scenario: Create the same spartan twice
    When I have a valid token
    And I create a spartan with a full course object
    And I create the same spartan again
    Then there should be only one spartan with that name
    And the response status should be 409
