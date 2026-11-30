package com.sparta.academy.steps;

import com.sparta.academy.client.ApiSpec;
import com.sparta.academy.context.TestContext;
import com.sparta.academy.models.SpartansItem;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class SpartansSteps {
    private final TestContext context;
    private SpartansItem newSpartanRequest;
    private Integer createdSpartanId;
    private String createdLastName;
    private Map<String, Object> lastSpartanBody;

    public SpartansSteps(TestContext context) {
        this.context = context;
    }

    private RequestSpecification spartanRequest() {
        RequestSpecification request = given().spec(ApiSpec.spartans());
        if (context.getAuthHeader() != null) {
            request.header("Authorization", context.getAuthHeader());
        }
        return request;
    }

    @When("I request all spartans")
    public void iRequestAllSpartans() {
        Response response = spartanRequest()
                .when()
                .get();

        context.setResponse(response);
    }

    @When("I create a spartan with valid details")
    public void iCreateASpartanWithValidDetails() {
        createSpartan("Janette", "Smithson", "Oxford University", "Computer Science", 2, "true");
    }

    private void createSpartan(String firstName, String lastName, String university, String degree, int courseId, String graduated) {
        newSpartanRequest = new SpartansItem(
                firstName,
                lastName,
                university,
                degree,
                courseId,
                Boolean.parseBoolean(graduated)
        );

        Response response = spartanRequest()
                .body(newSpartanRequest)
                .when()
                .post();

        context.setResponse(response);
    }

    @When("I create a spartan with the test case details")
    public void iCreateASpartanWithTheTestCaseDetails() {
        Map<String, String> data = context.getTestData();
        createSpartan(data.get("firstName"), data.get("lastName"), data.get("university"),
                data.get("degree"), Integer.parseInt(data.get("courseId")), data.get("graduated"));
    }

    @Then("the response should have a validation error for the test case field")
    public void theResponseShouldHaveAValidationErrorForTheTestCaseField() {
        theResponseShouldHaveAValidationErrorFor(context.getTestData().get("errorField"));
    }

    @When("I request the test case spartan")
    public void iRequestTheTestCaseSpartan() {
        iRequestSpartan(context.getTestData().get("id"));
    }

    @When("I delete the test case spartan")
    public void iDeleteTheTestCaseSpartan() {
        deleteSpartan(context.getTestData().get("id"));
    }

    @Then("the response should contain all spartans")
    public void theResponseShouldContainAllSpartans() {
        SpartansItem[] spartans = context.getResponse().as(SpartansItem[].class);

        assertThat(spartans.length).isGreaterThan(0);
        assertThat(spartans[0].getId()).isNotNull();
        assertThat(spartans[0].getFirstName()).isNotEmpty();
        assertThat(spartans[0].getLastName()).isNotEmpty();
        assertThat(spartans[0].getStream()).isNotEmpty();
        assertThat(spartans[0].getCourse()).isNotEmpty();
    }

    @Then("the response should contain the created spartan details")
    public void theResponseShouldContainTheCreatedSpartanDetails() {
        SpartansItem createdSpartan = context.getResponse().as(SpartansItem.class);

        assertThat(createdSpartan.getId()).isNotNull();
        assertThat(createdSpartan.getFirstName()).isEqualTo(newSpartanRequest.getFirstName());
        assertThat(createdSpartan.getLastName()).isEqualTo(newSpartanRequest.getLastName());
        assertThat(createdSpartan.getUniversity()).isEqualTo(newSpartanRequest.getUniversity());
        assertThat(createdSpartan.getDegree()).isEqualTo(newSpartanRequest.getDegree());
        assertThat(createdSpartan.isGraduated()).isEqualTo(newSpartanRequest.isGraduated());
        assertThat(createdSpartan.getCourse()).isEqualTo("TECH 301");
        assertThat(createdSpartan.getStream()).isEqualTo("Java Dev");
    }

    @Then("the response should have a validation error for {string}")
    public void theResponseShouldHaveAValidationErrorFor(String field) {
        List<String> messages = context.getResponse().jsonPath().getList("errors." + field);

        assertThat(messages)
                .as("expected a validation error for " + field
                        + " but errors were: " + context.getResponse().jsonPath().getMap("errors"))
                .isNotNull()
                .isNotEmpty();
    }

    @When("I request spartan {string}")
    public void iRequestSpartan(String id) {
        Response response = spartanRequest()
                .pathParam("id", id)
                .when()
                .get("/{id}");

        context.setResponse(response);
    }

    @Then("the response should contain spartan {int} {string} {string} on course {string} in stream {string}")
    public void theResponseShouldContainSpartan(int id, String firstName, String lastName, String course, String stream) {
        SpartansItem spartan = context.getResponse().as(SpartansItem.class);

        assertThat(spartan.getId()).isEqualTo(id);
        assertThat(spartan.getFirstName()).isEqualTo(firstName);
        assertThat(spartan.getLastName()).isEqualTo(lastName);
        assertThat(spartan.getCourse()).isEqualTo(course);
        assertThat(spartan.getStream()).isEqualTo(stream);
        assertThat(spartan.getLinks().get(0).getHref()).isEqualTo("/api/Spartans/" + id);
    }

    @Given("a spartan exists that I can delete")
    public void aSpartanExistsThatICanDelete() {
        postSpartanWithCourseObject();
        createdSpartanId = findSpartanIdByLastName(createdLastName);

        assertThat(createdSpartanId).as("setup: spartan to delete should have been created").isNotNull();
    }

    @When("I create a spartan with a full course object")
    public void iCreateASpartanWithAFullCourseObject() {
        context.setResponse(postSpartanWithCourseObject());
    }

    @Then("that spartan should be saved")
    public void thatSpartanShouldBeSaved() {
        createdSpartanId = findSpartanIdByLastName(createdLastName);
        assertThat(createdSpartanId).as("spartan " + createdLastName + " should be in the list").isNotNull();
    }

    @When("I create a spartan linked to existing course id {int}")
    public void iCreateASpartanLinkedToExistingCourseId(int courseId) {
        context.setResponse(postSpartanWithCourseObject(courseId));
    }

    @Then("that spartan should not be saved")
    public void thatSpartanShouldNotBeSaved() {
        assertThat(findSpartanIdByLastName(createdLastName))
                .as("spartan " + createdLastName + " should not be in the list")
                .isNull();
    }

    private Response postSpartanWithCourseObject() {
        return postSpartanWithCourseObject(null);
    }

    private Response postSpartanWithCourseObject(Integer courseId) {
        createdLastName = "Tester" + System.currentTimeMillis();
        Map<String, Object> course = new HashMap<>(Map.of(
                "name", "TECH 301",
                "stream", Map.of("name", "Java Dev"),
                "trainer", "Catherine French",
                "startDate", "2023-04-01T00:00:00",
                "endDate", "2023-06-01T00:00:00"));
        if (courseId != null) {
            course.put("id", courseId);
        }
        Map<String, Object> body = Map.of(
                "firstName", "Testing",
                "lastName", createdLastName,
                "university", "Oxford University",
                "degree", "Computer Science",
                "graduated", false,
                "course", course);

        lastSpartanBody = body;
        return spartanRequest().body(body).when().post();
    }

    // DEF-008: sending the exact same spartan again should be rejected, not saved twice.
    @When("I create the same spartan again")
    public void iCreateTheSameSpartanAgain() {
        context.setResponse(spartanRequest().body(lastSpartanBody).when().post());
    }

    @Then("there should be only one spartan with that name")
    public void thereShouldBeOnlyOneSpartanWithThatName() {
        long count = Arrays.stream(allSpartans())
                .filter(sp -> createdLastName.equals(sp.getLastName()))
                .count();
        assertThat(count).as("spartans with last name " + createdLastName).isEqualTo(1L);
    }

    private Integer findSpartanIdByLastName(String lastName) {
        return Arrays.stream(allSpartans())
                .filter(sp -> lastName.equals(sp.getLastName()))
                .map(SpartansItem::getId)
                .findFirst()
                .orElse(null);
    }

    @When("I delete that spartan")
    public void iDeleteThatSpartan() {
        deleteSpartan(String.valueOf(createdSpartanId));
    }

    private void deleteSpartan(String id) {
        Response response = spartanRequest()
                .pathParam("id", id)
                .when()
                .delete("/{id}");

        context.setResponse(response);
    }

    @Then("that spartan should no longer exist")
    public void thatSpartanShouldNoLongerExist() {
        assertThat(spartanIds()).doesNotContain(createdSpartanId);
    }

    @Then("that spartan should still exist")
    public void thatSpartanShouldStillExist() {
        assertThat(spartanIds()).contains(createdSpartanId);
    }

    private List<Integer> spartanIds() {
        return Arrays.stream(allSpartans()).map(SpartansItem::getId).toList();
    }

    private SpartansItem[] allSpartans() {
        return given().spec(ApiSpec.spartans())
                .header("Authorization", "Bearer " + CommonSteps.validToken())
                .when()
                .get()
                .then()
                .statusCode(200)
                .extract()
                .as(SpartansItem[].class);
    }

    @Given("a spartan exists that I can update")
    public void aSpartanExistsThatICanUpdate() {
        aSpartanExistsThatICanDelete();
    }

    @When("I update that spartan with firstName {string}")
    public void iUpdateThatSpartanWithFirstName(String firstName) {
        putSpartan(String.valueOf(createdSpartanId), createdSpartanId, firstName, createdLastName);
    }

    @When("I update that spartan with the test case firstName")
    public void iUpdateThatSpartanWithTheTestCaseFirstName() {
        iUpdateThatSpartanWithFirstName(context.getTestData().get("firstName"));
    }

    @When("I update that spartan using id {int} in the body")
    public void iUpdateThatSpartanUsingIdInTheBody(int bodyId) {
        putSpartan(String.valueOf(createdSpartanId), bodyId, "Updated", createdLastName);
    }

    @When("I update spartan {int} with firstName {string}")
    public void iUpdateSpartanWithFirstName(int id, String firstName) {
        putSpartan(String.valueOf(id), id, firstName, "Smithson");
    }

    private void putSpartan(String pathId, int bodyId, String firstName, String lastName) {
        Map<String, Object> body = Map.of(
                "id", bodyId,
                "firstName", firstName,
                "lastName", lastName,
                "university", "Cambridge University",
                "degree", "Mathematics",
                "courseId", 2,
                "graduated", true);

        Response response = spartanRequest()
                .body(body)
                .pathParam("id", pathId)
                .when()
                .put("/{id}");

        context.setResponse(response);
    }

    @Then("that spartan should have firstName {string}")
    public void thatSpartanShouldHaveFirstName(String firstName) {
        SpartansItem spartan = Arrays.stream(allSpartans())
                .filter(sp -> createdSpartanId.equals(sp.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(spartan.getFirstName()).isEqualTo(firstName);
    }

    @Then("the response should not have a validation error for {string}")
    public void theResponseShouldNotHaveAValidationErrorFor(String field) {
        assertThat(context.getResponse().jsonPath().getList("errors." + field))
                .as("400 should not be caused by " + field + ", errors were: "
                        + context.getResponse().jsonPath().getMap("errors"))
                .isNull();
    }
}
