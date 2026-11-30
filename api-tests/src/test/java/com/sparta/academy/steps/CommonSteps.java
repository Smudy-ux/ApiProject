package com.sparta.academy.steps;

import com.sparta.academy.client.ApiSpec;
import com.sparta.academy.context.TestContext;
import com.sparta.academy.data.CsvReader;
import com.sparta.academy.models.LoginRequest;
import com.sparta.academy.models.TokenResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class CommonSteps {
    private final TestContext context;

    public CommonSteps(TestContext context) {
        this.context = context;
    }

    static String validToken() {
        Response loginResponse = given()
                .spec(ApiSpec.base())
                .body(new LoginRequest("sparta", "global"))
                .when()
                .post("/auth/login");

        assertThat(loginResponse.statusCode()).isEqualTo(200);
        return loginResponse.as(TokenResponse.class).getToken();
    }

    @Given("I have a valid token")
    public void iHaveAValidToken() {
        context.setAuthHeader("Bearer " + validToken());
    }

    @Then("the response status should be {int}")
    public void theResponseStatusShouldBe(int status) {
        assertThat(context.getResponse().statusCode()).isEqualTo(status);
    }

    @Given("I use test case {string} from {string}")
    public void iUseTestCaseFrom(String caseName, String fileName) {
        context.setTestData(CsvReader.getRow(fileName, caseName));
    }

    @Then("the response status should be the test case status")
    public void theResponseStatusShouldBeTheTestCaseStatus() {
        theResponseStatusShouldBe(Integer.parseInt(context.getTestData().get("status")));
    }

    @Given("I don't have a valid token")
    public void iDontHaveAValidToken() {
        context.setAuthHeader("Bearer invalid-token");
    }

    @Given("I don't have a token")
    public void iDontHaveAToken() {
        context.setAuthHeader(null);
    }
}