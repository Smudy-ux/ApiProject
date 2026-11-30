package com.sparta.academy.unit.context;

import com.sparta.academy.context.TestContext;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

@DisplayName("TestContext shared scenario state")
class TestContextTest {

    @Test
    @DisplayName("starts empty")
    void startsEmpty() {
        TestContext context = new TestContext();

        assertThat(context.getResponse()).isNull();
        assertThat(context.getAuthHeader()).isNull();
        assertThat(context.getTestData()).isNull();
    }

    @Test
    @DisplayName("returns the response that was stored")
    void storesResponse() {
        TestContext context = new TestContext();
        Response response = mock(Response.class);

        context.setResponse(response);

        assertThat(context.getResponse()).isSameAs(response);
    }

    @Test
    @DisplayName("returns the auth header that was stored")
    void storesAuthHeader() {
        TestContext context = new TestContext();

        context.setAuthHeader("Bearer abc");

        assertThat(context.getAuthHeader()).isEqualTo("Bearer abc");
    }

    @Test
    @DisplayName("a new value replaces the old one")
    void overwritesValues() {
        TestContext context = new TestContext();
        Response first = mock(Response.class);
        Response second = mock(Response.class);

        context.setResponse(first);
        context.setResponse(second);
        context.setAuthHeader("Bearer one");
        context.setAuthHeader("Bearer two");

        assertThat(context.getResponse()).isSameAs(second);
        assertThat(context.getAuthHeader()).isEqualTo("Bearer two");
    }

    @Test
    @DisplayName("returns the test data that was stored")
    void storesTestData() {
        TestContext context = new TestContext();

        context.setTestData(Map.of("id", "abc"));

        assertThat(context.getTestData()).containsEntry("id", "abc");
    }
}
