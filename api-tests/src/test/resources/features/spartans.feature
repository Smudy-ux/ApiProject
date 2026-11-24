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
  Scenario Outline: Create a spartan with valid boundary or optional values
    When I have a valid token
    And I create a spartan with firstName "<firstName>", lastName "<lastName>", university "<university>", degree "<degree>", courseId <courseId>, and graduated "<graduated>"
    Then the response status should be 200
    And the response should contain the created spartan details

    Examples:
      | firstName                                          | lastName                                           | university        | degree           | courseId | graduated |
      | Janett                                             | Smithson                                           | Oxford University | Computer Science | 2        | true      |
      | Janette                                            | Smiths                                             | Oxford University | Computer Science | 2        | true      |
      | AbcdefghijAbcdefghijAbcdefghijAbcdefghijAbcdefghij | Smithson                                           | Oxford University | Computer Science | 2        | true      |
      | Janette                                            | AbcdefghijAbcdefghijAbcdefghijAbcdefghijAbcdefghij | Oxford University | Computer Science | 2        | true      |
      | Janette                                            | Smithson                                           |                   | Computer Science | 2        | true      |
      | Janette                                            | Smithson                                           | Oxford University |                  | 2        | false     |

  @Sad
  Scenario Outline: Create a spartan with invalid data
    When I have a valid token
    And I create a spartan with firstName "<firstName>", lastName "<lastName>", university "<university>", degree "<degree>", courseId <courseId>, and graduated "<graduated>"
    Then the response status should be 400
    And the response should have a validation error for "<errorField>"

    Examples:
      | firstName                                           | lastName                                            | university        | degree           | courseId | graduated | errorField |
      |                                                     | Smithson                                            | Oxford University | Computer Science | 2        | true      | FirstName  |
      | Janette                                             |                                                     | Oxford University | Computer Science | 2        | true      | LastName   |
      | Janet                                               | Smithson                                            | Oxford University | Computer Science | 2        | true      | FirstName  |
      | Janette                                             | Smith                                               | Oxford University | Computer Science | 2        | true      | LastName   |
      | AbcdefghijAbcdefghijAbcdefghijAbcdefghijAbcdefghijk | Smithson                                            | Oxford University | Computer Science | 2        | true      | FirstName  |
      | Janette                                             | AbcdefghijAbcdefghijAbcdefghijAbcdefghijAbcdefghijk | Oxford University | Computer Science | 2        | true      | LastName   |
      | Janette                                             | Smithson                                            | Oxford University | Computer Science | 999      | true      | CourseId   |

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
  Scenario Outline: Get a spartan with an invalid id
    When I have a valid token
    And I request spartan "<id>"
    Then the response status should be <status>

    Examples:
      | id  | status |
      | 0   | 404    |
      | -1  | 404    |
      | 999 | 404    |
      | abc | 400    |
      | 1.5 | 400    |
      | !@# | 400    |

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
  Scenario Outline: Delete a spartan with an invalid id
    When I have a valid token
    And I delete spartan "<id>"
    Then the response status should be <status>

    Examples:
      | id  | status |
      | 0   | 404    |
      | -1  | 404    |
      | 999 | 404    |
      | abc | 400    |
      | 1.5 | 400    |
      | !@# | 400    |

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
