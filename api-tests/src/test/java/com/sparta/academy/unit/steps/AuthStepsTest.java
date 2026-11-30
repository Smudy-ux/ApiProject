package com.sparta.academy.unit.steps;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sparta.academy.context.TestContext;
import com.sparta.academy.models.TokenResponse;
import com.sparta.academy.steps.AuthSteps;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthSteps")
class AuthStepsTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Mock
    private TestContext context;

    @Mock
    private Response response;

    private AuthSteps steps;

    @BeforeEach
    void setUp() {
        steps = new AuthSteps(context);
        when(context.getResponse()).thenReturn(response);
    }

    private void responseBodyIs(String json) throws Exception {
        when(response.as(TokenResponse.class)).thenReturn(mapper.readValue(json, TokenResponse.class));
    }

    @Test
    @DisplayName("token check passes when the response has a token")
    void tokenPresent() throws Exception {
        responseBodyIs("{\"token\": \"abc.def.ghi\"}");

        assertThatCode(() -> steps.theResponseShouldContainAToken()).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("token check fails when the token is blank")
    void tokenBlank() throws Exception {
        responseBodyIs("{\"token\": \"   \"}");

        assertThatThrownBy(() -> steps.theResponseShouldContainAToken()).isInstanceOf(AssertionError.class);
    }

    @Test
    @DisplayName("token check fails when there is no token")
    void tokenMissing() throws Exception {
        responseBodyIs("{}");

        assertThatThrownBy(() -> steps.theResponseShouldContainAToken()).isInstanceOf(AssertionError.class);
    }
}
