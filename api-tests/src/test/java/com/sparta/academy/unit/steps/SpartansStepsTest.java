package com.sparta.academy.unit.steps;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sparta.academy.context.TestContext;
import com.sparta.academy.models.SpartansItem;
import com.sparta.academy.steps.SpartansSteps;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SpartansSteps")
class SpartansStepsTest {

    private static final String SPARTY = """
            {
              "id": 1,
              "firstName": "Sparty",
              "lastName": "McFly",
              "course": "TECH 300",
              "stream": "C# Dev",
              "links": [{"href": "/api/Spartans/1", "rel": "self", "method": "GET"}]
            }
            """;

    private final ObjectMapper mapper = new ObjectMapper();

    @Mock
    private TestContext context;

    @Mock
    private Response response;

    @Mock
    private JsonPath jsonPath;

    private SpartansSteps steps;

    @BeforeEach
    void setUp() {
        steps = new SpartansSteps(context);
        when(context.getResponse()).thenReturn(response);
    }

    @Nested
    @DisplayName("validation error checks")
    class ValidationErrors {

        @BeforeEach
        void setUp() {
            when(response.jsonPath()).thenReturn(jsonPath);
            when(jsonPath.getMap("errors")).thenReturn(Map.of());
        }

        @Test
        @DisplayName("passes when the field has error messages")
        void errorPresent() {
            when(jsonPath.<String>getList("errors.FirstName")).thenReturn(List.of("FirstName is too short"));

            assertThatCode(() -> steps.theResponseShouldHaveAValidationErrorFor("FirstName"))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("fails when the field has no error messages")
        void errorListEmpty() {
            when(jsonPath.<String>getList("errors.FirstName")).thenReturn(List.of());

            assertThatThrownBy(() -> steps.theResponseShouldHaveAValidationErrorFor("FirstName"))
                    .isInstanceOf(AssertionError.class)
                    .hasMessageContaining("expected a validation error for FirstName");
        }

        @Test
        @DisplayName("fails when the field is not in the errors at all")
        void errorMissing() {
            when(jsonPath.<String>getList("errors.FirstName")).thenReturn(null);

            assertThatThrownBy(() -> steps.theResponseShouldHaveAValidationErrorFor("FirstName"))
                    .isInstanceOf(AssertionError.class);
        }

        @Test
        @DisplayName("\"no validation error\" passes when the field is not in the errors")
        void noErrorExpectedAndNoneFound() {
            when(jsonPath.<String>getList("errors.LastName")).thenReturn(null);

            assertThatCode(() -> steps.theResponseShouldNotHaveAValidationErrorFor("LastName"))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("\"no validation error\" fails when the field has an error")
        void noErrorExpectedButFound() {
            when(jsonPath.<String>getList("errors.LastName")).thenReturn(List.of("LastName is required"));

            assertThatThrownBy(() -> steps.theResponseShouldNotHaveAValidationErrorFor("LastName"))
                    .isInstanceOf(AssertionError.class)
                    .hasMessageContaining("400 should not be caused by LastName");
        }
    }

    @Nested
    @DisplayName("single spartan check")
    class SingleSpartan {

        @BeforeEach
        void setUp() throws Exception {
            when(response.as(SpartansItem.class)).thenReturn(mapper.readValue(SPARTY, SpartansItem.class));
        }

        @Test
        @DisplayName("passes when every field matches")
        void matches() {
            assertThatCode(() -> steps.theResponseShouldContainSpartan(1, "Sparty", "McFly", "TECH 300", "C# Dev"))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("fails when the id is different")
        void wrongId() {
            assertThatThrownBy(() -> steps.theResponseShouldContainSpartan(2, "Sparty", "McFly", "TECH 300", "C# Dev"))
                    .isInstanceOf(AssertionError.class);
        }

        @Test
        @DisplayName("fails when the stream is different")
        void wrongStream() {
            assertThatThrownBy(() -> steps.theResponseShouldContainSpartan(1, "Sparty", "McFly", "TECH 300", "Java Dev"))
                    .isInstanceOf(AssertionError.class)
                    .hasMessageContaining("Java Dev");
        }
    }

    @Nested
    @DisplayName("all spartans check")
    class AllSpartans {

        @Test
        @DisplayName("passes when there is at least one complete spartan")
        void nonEmpty() throws Exception {
            SpartansItem[] spartans = {mapper.readValue(SPARTY, SpartansItem.class)};
            when(response.as(SpartansItem[].class)).thenReturn(spartans);

            assertThatCode(() -> steps.theResponseShouldContainAllSpartans()).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("fails when the list is empty")
        void empty() {
            when(response.as(SpartansItem[].class)).thenReturn(new SpartansItem[0]);

            assertThatThrownBy(() -> steps.theResponseShouldContainAllSpartans()).isInstanceOf(AssertionError.class);
        }

        @Test
        @DisplayName("fails when the first spartan has no course")
        void missingCourse() throws Exception {
            SpartansItem[] spartans = {mapper.readValue(SPARTY.replace("\"TECH 300\"", "\"\""), SpartansItem.class)};
            when(response.as(SpartansItem[].class)).thenReturn(spartans);

            assertThatThrownBy(() -> steps.theResponseShouldContainAllSpartans()).isInstanceOf(AssertionError.class);
        }
    }
}
