package com.sparta.academy.unit.steps;

import com.sparta.academy.context.TestContext;
import com.sparta.academy.steps.CommonSteps;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CommonSteps")
class CommonStepsTest {

    @Mock
    private TestContext context;

    @Mock
    private Response response;

    private CommonSteps steps;

    @BeforeEach
    void setUp() {
        steps = new CommonSteps(context);
    }

    @Test
    @DisplayName("status check passes when the status matches")
    void statusMatches() {
        when(context.getResponse()).thenReturn(response);
        when(response.statusCode()).thenReturn(200);

        assertThatCode(() -> steps.theResponseStatusShouldBe(200)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("status check fails when the status is different")
    void statusDiffers() {
        when(context.getResponse()).thenReturn(response);
        when(response.statusCode()).thenReturn(401);

        assertThatThrownBy(() -> steps.theResponseStatusShouldBe(200))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("401")
                .hasMessageContaining("200");
    }

    @Test
    @DisplayName("\"I don't have a valid token\" stores an invalid bearer token")
    void invalidTokenIsStored() {
        steps.iDontHaveAValidToken();

        verify(context).setAuthHeader("Bearer invalid-token");
    }
}
