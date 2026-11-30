Feature: Courses

  @Happy
  Scenario: Get all courses
    When I request all courses
    Then the response status should be 200
    And the response should contain all courses

  @Happy
  Scenario: Request one course
    When I request course 1
    Then the response status should be 200
    And the response should contain course details

  @Sad
  Scenario Outline: Request course with invalid id - <case>
    Given I use test case "<case>" from "invalid_course_ids.csv"
    When I request the test case course
    Then the response status should be the test case status

    Examples:
      | case                   |
      | zero                   |
      | negative               |
      | just above last course |
      | does not exist         |
      | letters                |
      | decimal                |
      | symbols                |
