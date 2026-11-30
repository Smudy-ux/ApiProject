package com.sparta.academy.steps;

import com.sparta.academy.client.ApiSpec;
import com.sparta.academy.context.TestContext;
import com.sparta.academy.models.SpartansItem;
import io.cucumber.java.en.And;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import io.cucumber.java.en.Then;
import org.hamcrest.MatcherAssert;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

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

    @And("I request all spartans")
    public void iRequestAllSpartans() {
        Response response = spartanRequest()
                .when()
                .get();

        context.setResponse(response);
    }

    @And("I create a spartan with valid details")
    public void iCreateASpartanWithValidDetails() {
        newSpartanRequest = new SpartansItem(
                "Janette",
                "Smithson",
                "Oxford University",
                "Computer Science",
                2,
                true
        );

        Response response = spartanRequest()
                .body(newSpartanRequest)
                .when()
                .post();

        context.setResponse(response);
    }

    @And("I create a spartan with firstName {string}, lastName {string}, university {string}, degree {string}, courseId {int}, and graduated {string}")
    public void iCreateASpartanWith(String firstName, String lastName, String university, String degree, int courseId, String graduated) {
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

    @And("I create a spartan with the test case details")
    public void iCreateASpartanWithTheTestCaseDetails() {
        Map<String, String> data = context.getTestData();
        iCreateASpartanWith(data.get("firstName"), data.get("lastName"), data.get("university"),
                data.get("degree"), Integer.parseInt(data.get("courseId")), data.get("graduated"));
    }

    @Then("the response should have a validation error for the test case field")
    public void theResponseShouldHaveAValidationErrorForTheTestCaseField() {
        theResponseShouldHaveAValidationErrorFor(context.getTestData().get("errorField"));
    }

    @And("I request the test case spartan")
    public void iRequestTheTestCaseSpartan() {
        iRequestSpartan(context.getTestData().get("id"));
    }

    @And("I delete the test case spartan")
    public void iDeleteTheTestCaseSpartan() {
        iDeleteSpartan(context.getTestData().get("id"));
    }

    @And("the response should contain all spartans")
    public void theResponseShouldContainAllSpartans() {
        SpartansItem[] spartans = context.getResponse().as(SpartansItem[].class);

        MatcherAssert.assertThat(spartans.length, greaterThan(0));
        MatcherAssert.assertThat(spartans[0].getId(), notNullValue());
        MatcherAssert.assertThat(spartans[0].getFirstName(), not(emptyOrNullString()));
        MatcherAssert.assertThat(spartans[0].getLastName(), not(emptyOrNullString()));
        MatcherAssert.assertThat(spartans[0].getStream(), not(emptyOrNullString()));
        MatcherAssert.assertThat(spartans[0].getCourse(), not(emptyOrNullString()));
    }

    @And("the response should contain the created spartan details")
    public void theResponseShouldContainTheCreatedSpartanDetails() {
        SpartansItem createdSpartan = context.getResponse().as(SpartansItem.class);

        MatcherAssert.assertThat(createdSpartan.getId(), notNullValue());
        MatcherAssert.assertThat(createdSpartan.getFirstName(), equalTo(newSpartanRequest.getFirstName()));
        MatcherAssert.assertThat(createdSpartan.getLastName(), equalTo(newSpartanRequest.getLastName()));
        MatcherAssert.assertThat(createdSpartan.getUniversity(), equalTo(newSpartanRequest.getUniversity()));
        MatcherAssert.assertThat(createdSpartan.getDegree(), equalTo(newSpartanRequest.getDegree()));
        MatcherAssert.assertThat(createdSpartan.isGraduated(), is(newSpartanRequest.isGraduated()));
        MatcherAssert.assertThat(createdSpartan.getCourse(), equalTo("TECH 301"));
        MatcherAssert.assertThat(createdSpartan.getStream(), equalTo("Java Dev"));
    }

    @Then("the response should have a validation error for {string}")
    public void theResponseShouldHaveAValidationErrorFor(String field) {
        List<String> messages = context.getResponse().jsonPath().getList("errors." + field);

        MatcherAssert.assertThat("expected a validation error for " + field
                        + " but errors were: " + context.getResponse().jsonPath().getMap("errors"),
                messages, allOf(notNullValue(), not(empty())));
    }

    @And("I request spartan {string}")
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

        MatcherAssert.assertThat(spartan.getId(), equalTo(id));
        MatcherAssert.assertThat(spartan.getFirstName(), equalTo(firstName));
        MatcherAssert.assertThat(spartan.getLastName(), equalTo(lastName));
        MatcherAssert.assertThat(spartan.getCourse(), equalTo(course));
        MatcherAssert.assertThat(spartan.getStream(), equalTo(stream));
        MatcherAssert.assertThat(spartan.getLinks().get(0).getHref(), equalTo("/api/Spartans/" + id));
    }

    // Setup for DELETE tests.
    @And("a spartan exists that I can delete")
    public void aSpartanExistsThatICanDelete() {
        postSpartanWithCourseObject();
        createdSpartanId = findSpartanIdByLastName(createdLastName);

        MatcherAssert.assertThat("setup: spartan to delete should have been created", createdSpartanId, notNullValue());
    }

    @And("I create a spartan with a full course object")
    public void iCreateASpartanWithAFullCourseObject() {
        context.setResponse(postSpartanWithCourseObject());
    }

    @Then("that spartan should be saved")
    public void thatSpartanShouldBeSaved() {
        createdSpartanId = findSpartanIdByLastName(createdLastName);
        MatcherAssert.assertThat("spartan " + createdLastName + " should be in the list", createdSpartanId, notNullValue());
    }

    @And("I create a spartan linked to existing course id {int}")
    public void iCreateASpartanLinkedToExistingCourseId(int courseId) {
        context.setResponse(postSpartanWithCourseObject(courseId));
    }

    @Then("that spartan should not be saved")
    public void thatSpartanShouldNotBeSaved() {
        MatcherAssert.assertThat("spartan " + createdLastName + " should not be in the list",
                findSpartanIdByLastName(createdLastName), nullValue());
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
    @And("I create the same spartan again")
    public void iCreateTheSameSpartanAgain() {
        context.setResponse(spartanRequest().body(lastSpartanBody).when().post());
    }

    @Then("there should be only one spartan with that name")
    public void thereShouldBeOnlyOneSpartanWithThatName() {
        long count = Arrays.stream(allSpartans())
                .filter(sp -> createdLastName.equals(sp.getLastName()))
                .count();
        MatcherAssert.assertThat("spartans with last name " + createdLastName, count, is(1L));
    }

    private Integer findSpartanIdByLastName(String lastName) {
        return Arrays.stream(allSpartans())
                .filter(sp -> lastName.equals(sp.getLastName()))
                .map(SpartansItem::getId)
                .findFirst()
                .orElse(null);
    }

    @And("I delete that spartan")
    public void iDeleteThatSpartan() {
        iDeleteSpartan(String.valueOf(createdSpartanId));
    }

    @And("I delete spartan {string}")
    public void iDeleteSpartan(String id) {
        Response response = spartanRequest()
                .pathParam("id", id)
                .when()
                .delete("/{id}");

        context.setResponse(response);
    }

    @Then("that spartan should no longer exist")
    public void thatSpartanShouldNoLongerExist() {
        MatcherAssert.assertThat(spartanIds(), not(hasItem(createdSpartanId)));
    }

    @Then("that spartan should still exist")
    public void thatSpartanShouldStillExist() {
        MatcherAssert.assertThat(spartanIds(), hasItem(createdSpartanId));
    }

    private List<Integer> spartanIds() {
        return Arrays.stream(allSpartans()).map(SpartansItem::getId).toList();
    }

    private SpartansItem[] allSpartans() {
        String token = given().spec(ApiSpec.base())
                .body(Map.of("username", "sparta", "password", "global"))
                .post("/auth/login")
                .jsonPath().getString("token");

        return given().spec(ApiSpec.spartans())
                .header("Authorization", "Bearer " + token)
                .when()
                .get()
                .then()
                .statusCode(200)
                .extract()
                .as(SpartansItem[].class);
    }

    @And("a spartan exists that I can update")
    public void aSpartanExistsThatICanUpdate() {
        aSpartanExistsThatICanDelete();
    }

    @And("I update that spartan with firstName {string}")
    public void iUpdateThatSpartanWithFirstName(String firstName) {
        putSpartan(String.valueOf(createdSpartanId), createdSpartanId, firstName, createdLastName);
    }

    @And("I update that spartan with the test case firstName")
    public void iUpdateThatSpartanWithTheTestCaseFirstName() {
        iUpdateThatSpartanWithFirstName(context.getTestData().get("firstName"));
    }

    @And("I update that spartan using id {int} in the body")
    public void iUpdateThatSpartanUsingIdInTheBody(int bodyId) {
        putSpartan(String.valueOf(createdSpartanId), bodyId, "Updated", createdLastName);
    }

    @And("I update spartan {int} with firstName {string}")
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

        MatcherAssert.assertThat(spartan.getFirstName(), equalTo(firstName));
    }

    @And("the response should not have a validation error for {string}")
    public void theResponseShouldNotHaveAValidationErrorFor(String field) {
        MatcherAssert.assertThat("400 should not be caused by " + field + ", errors were: "
                        + context.getResponse().jsonPath().getMap("errors"),
                context.getResponse().jsonPath().getList("errors." + field), nullValue());
    }
}
