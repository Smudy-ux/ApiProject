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

  @Sad
  Scenario: Creating a spartan does not add a new course
    Given I note how many courses there are
    When I have a valid token
    And I create a spartan with a full course object
    Then the number of courses should not have changed

  @Sad
  Scenario: Create a spartan linked to an existing course id
    When I have a valid token
    And I create a spartan linked to existing course id 2
    Then that spartan should not be saved
    And the response status should be 400
