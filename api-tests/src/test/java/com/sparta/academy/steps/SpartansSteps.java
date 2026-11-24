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
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class SpartansSteps {
    private final TestContext context;
    private SpartansItem newSpartanRequest;
    private Integer createdSpartanId;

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
                "Janette",   // names must be 6-50 chars (Swagger: minLength 6, maxLength 50)
                "Smithson",
                "Oxford University",
                "Computer Science",
                2, // Course ID 2 = TECH 301 (Java Dev)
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
        String lastName = "Delete" + System.currentTimeMillis();
        Map<String, Object> body = Map.of(
                "firstName", "Deletable",
                "lastName", lastName,
                "university", "Oxford University",
                "degree", "Computer Science",
                "graduated", false,
                "course", Map.of(
                        "name", "TECH 301",
                        "stream", Map.of("name", "Java Dev"),
                        "trainer", "Catherine French",
                        "startDate", "2023-04-01T00:00:00",
                        "endDate", "2023-06-01T00:00:00"));

        spartanRequest().body(body).when().post();

        createdSpartanId = Arrays.stream(allSpartans())
                .filter(sp -> lastName.equals(sp.getLastName()))
                .map(SpartansItem::getId)
                .findFirst()
                .orElse(null);

        MatcherAssert.assertThat("setup: spartan to delete should have been created", createdSpartanId, notNullValue());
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
}
