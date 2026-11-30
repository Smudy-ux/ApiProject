package com.sparta.academy.steps;

import com.sparta.academy.client.ApiSpec;
import com.sparta.academy.context.TestContext;
import com.sparta.academy.models.CourseItem;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Arrays;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class CoursesSteps {
    private final TestContext context;
    private int requestedCourseId;
    private int courseCountBefore;

    public CoursesSteps(TestContext context) {
        this.context = context;
    }

    private RequestSpecification courseRequest() {
        RequestSpecification request = given().spec(ApiSpec.courses());
        if (context.getAuthHeader() != null) {
            request.header("Authorization", context.getAuthHeader());
        }
        return request;
    }

    @When("I request all courses")
    public void iRequestAllCourses() {
        Response response = courseRequest()
                .when()
                .get();

        context.setResponse(response);
    }

    @When("I request course {int}")
    public void iRequestCourse(int id) {
        this.requestedCourseId = id;
        requestCourse(String.valueOf(id));
    }

    private void requestCourse(String id) {
        Response response = courseRequest()
                .pathParam("id", id)
                .when()
                .get("/{id}");

        context.setResponse(response);
    }

    @When("I request the test case course")
    public void iRequestTheTestCaseCourse() {
        requestCourse(context.getTestData().get("id"));
    }

    @Given("I note how many courses there are")
    public void iNoteHowManyCoursesThereAre() {
        courseCountBefore = countCourses();
    }

    @Then("the number of courses should not have changed")
    public void theNumberOfCoursesShouldNotHaveChanged() {
        assertThat(countCourses()).as("number of courses").isEqualTo(courseCountBefore);
    }

    private int countCourses() {
        return given().spec(ApiSpec.courses())
                .when()
                .get()
                .then()
                .statusCode(200)
                .extract()
                .as(CourseItem[].class)
                .length;
    }

    @Then("the response should contain all courses")
    public void theResponseShouldContainAllCourses() {
        CourseItem[] courses = context.getResponse().as(CourseItem[].class);

        assertThat(courses.length).isEqualTo(5);
        assertThat(courses[0].getId()).isEqualTo(1);
        assertThat(courses[0].getName()).isEqualTo("TECH 300");
        assertThat(courses[0].getStream()).isEqualTo("C# Dev");
        assertThat(courses[0].getTrainer()).isEqualTo("Phil Windridge");
        assertThat(courses[0].getSpartans()).contains("Sparty McFly", "Ada Lovelace");
        assertThat(courses[0].getLinks().get(0).getHref()).isEqualTo("/api/Courses/1");
    }

    @Then("every course should have a stream name between {int} and {int} characters")
    public void everyCourseShouldHaveAStreamNameBetween(int min, int max) {
        CourseItem[] courses = context.getResponse().as(CourseItem[].class);

        List<String> invalid = Arrays.stream(courses)
                .filter(c -> c.getStream() == null || c.getStream().length() < min || c.getStream().length() > max)
                .map(c -> c.getName() + " -> \"" + c.getStream() + "\"")
                .toList();

        assertThat(invalid).as("courses with an invalid stream name").isEmpty();
    }

    @Then("the response should contain course details")
    public void theResponseShouldContainCourseDetails() {
        CourseItem course = context.getResponse().as(CourseItem.class);

        assertThat(course.getId()).isEqualTo(requestedCourseId);
        assertThat(course.getName()).isEqualTo("TECH 300");
        assertThat(course.getStream()).isEqualTo("C# Dev");
        assertThat(course.getTrainer()).isEqualTo("Phil Windridge");
        assertThat(course.getStartDate()).isEqualTo("2023-03-01T00:00:00");
        assertThat(course.getEndDate()).isEqualTo("2023-05-01T00:00:00");
        assertThat(course.getSpartans()).contains("Sparty McFly", "Ada Lovelace");
        assertThat(course.getLinks().get(0).getHref()).isEqualTo("/api/Courses/" + requestedCourseId);
    }
}