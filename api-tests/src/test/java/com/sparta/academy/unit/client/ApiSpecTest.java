package com.sparta.academy.unit.client;

import com.sparta.academy.client.ApiSpec;
import io.restassured.specification.QueryableRequestSpecification;
import io.restassured.specification.SpecificationQuerier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ApiSpec request specifications")
class ApiSpecTest {

    private static final String EXPECTED_BASE_URL = System.getProperty("baseUrl", "http://localhost:8080");
    private static final String EXPECTED_COURSES_PATH = System.getProperty("coursesPath", "/api/Courses");
    private static final String EXPECTED_SPARTANS_PATH = System.getProperty("spartansPath", "/api/spartans");

    @Test
    @DisplayName("base() points at the API and sends JSON")
    void baseSpec() {
        QueryableRequestSpecification spec = SpecificationQuerier.query(ApiSpec.base());

        assertThat(spec.getBaseUri()).isEqualTo(EXPECTED_BASE_URL);
        assertThat(spec.getContentType()).startsWith("application/json");
    }

    @Test
    @DisplayName("courses() adds the courses path on top of base()")
    void coursesSpec() {
        QueryableRequestSpecification spec = SpecificationQuerier.query(ApiSpec.courses());

        assertThat(spec.getBaseUri()).isEqualTo(EXPECTED_BASE_URL);
        assertThat(spec.getBasePath()).isEqualTo(EXPECTED_COURSES_PATH);
        assertThat(spec.getContentType()).startsWith("application/json");
    }

    @Test
    @DisplayName("spartans() adds the spartans path on top of base()")
    void spartansSpec() {
        QueryableRequestSpecification spec = SpecificationQuerier.query(ApiSpec.spartans());

        assertThat(spec.getBaseUri()).isEqualTo(EXPECTED_BASE_URL);
        assertThat(spec.getBasePath()).isEqualTo(EXPECTED_SPARTANS_PATH);
        assertThat(spec.getContentType()).startsWith("application/json");
    }

    @Test
    @DisplayName("each call returns a fresh spec, so tests can't leak settings into each other")
    void specsAreIndependent() {
        assertThat(ApiSpec.base()).isNotSameAs(ApiSpec.base());
        assertThat(ApiSpec.spartans()).isNotSameAs(ApiSpec.spartans());
    }
}
