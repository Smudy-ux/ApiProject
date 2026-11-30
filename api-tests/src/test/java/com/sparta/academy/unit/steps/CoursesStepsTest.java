package com.sparta.academy.unit.steps;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sparta.academy.context.TestContext;
import com.sparta.academy.models.CourseItem;
import com.sparta.academy.steps.CoursesSteps;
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
@DisplayName("CoursesSteps")
class CoursesStepsTest {

    private static final String TECH_300 = """
            {
              "id": 1,
              "name": "TECH 300",
              "stream": "C# Dev",
              "trainer": "Phil Windridge",
              "spartans": ["Sparty McFly", "Ada Lovelace"],
              "links": [{"href": "/api/Courses/1", "rel": "self", "method": "GET"}]
            }
            """;

    private final ObjectMapper mapper = new ObjectMapper();

    @Mock
    private TestContext context;

    @Mock
    private Response response;

    private CoursesSteps steps;

    @BeforeEach
    void setUp() {
        steps = new CoursesSteps(context);
        when(context.getResponse()).thenReturn(response);
    }

    private CourseItem[] courses(String firstCourseJson, int total) throws Exception {
        CourseItem[] courses = new CourseItem[total];
        courses[0] = mapper.readValue(firstCourseJson, CourseItem.class);
        for (int i = 1; i < total; i++) {
            courses[i] = new CourseItem();
        }
        return courses;
    }

    @Test
    @DisplayName("all-courses check passes for 5 courses starting with TECH 300")
    void allCoursesMatch() throws Exception {
        when(response.as(CourseItem[].class)).thenReturn(courses(TECH_300, 5));

        assertThatCode(() -> steps.theResponseShouldContainAllCourses()).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("all-courses check fails when a course is missing")
    void tooFewCourses() throws Exception {
        when(response.as(CourseItem[].class)).thenReturn(courses(TECH_300, 4));

        assertThatThrownBy(() -> steps.theResponseShouldContainAllCourses()).isInstanceOf(AssertionError.class);
    }

    @Test
    @DisplayName("all-courses check fails when the first course has the wrong trainer")
    void wrongFirstCourse() throws Exception {
        String wrongTrainer = TECH_300.replace("Phil Windridge", "Someone Else");
        when(response.as(CourseItem[].class)).thenReturn(courses(wrongTrainer, 5));

        assertThatThrownBy(() -> steps.theResponseShouldContainAllCourses())
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("Phil Windridge");
    }
}
