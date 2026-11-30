package com.sparta.academy.unit.models;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sparta.academy.models.CourseItem;
import com.sparta.academy.models.Courses;
import com.sparta.academy.models.LoginRequest;
import com.sparta.academy.models.Spartans;
import com.sparta.academy.models.SpartansItem;
import com.sparta.academy.models.TokenResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Model JSON mapping")
class ModelMappingTest {

    private final ObjectMapper mapper = new ObjectMapper();

    private static final String COURSE_JSON = """
            {
              "id": 1,
              "name": "TECH 300",
              "stream": "C# Dev",
              "trainer": "Phil Windridge",
              "startDate": "2023-03-01T00:00:00",
              "endDate": "2023-05-01T00:00:00",
              "spartans": ["Sparty McFly", "Ada Lovelace"],
              "links": [{"href": "/api/Courses/1", "rel": "self", "method": "GET"}]
            }
            """;

    private static final String SPARTAN_JSON = """
            {
              "id": 1,
              "firstName": "Sparty",
              "lastName": "McFly",
              "university": "Oxford University",
              "degree": "Computer Science",
              "course": "TECH 300",
              "stream": "C# Dev",
              "graduated": true,
              "links": [{"href": "/api/Spartans/1", "rel": "self", "method": "GET"}]
            }
            """;

    @Test
    @DisplayName("CourseItem maps every field from JSON")
    void courseItemDeserialises() throws Exception {
        CourseItem course = mapper.readValue(COURSE_JSON, CourseItem.class);

        assertThat(course.getId()).isEqualTo(1);
        assertThat(course.getName()).isEqualTo("TECH 300");
        assertThat(course.getStream()).isEqualTo("C# Dev");
        assertThat(course.getTrainer()).isEqualTo("Phil Windridge");
        assertThat(course.getStartDate()).isEqualTo("2023-03-01T00:00:00");
        assertThat(course.getEndDate()).isEqualTo("2023-05-01T00:00:00");
        assertThat(course.getSpartans()).containsExactly("Sparty McFly", "Ada Lovelace");
        assertThat(course.getLinks()).hasSize(1);
        assertThat(course.getLinks().get(0).getHref()).isEqualTo("/api/Courses/1");
        assertThat(course.getLinks().get(0).getRel()).isEqualTo("self");
        assertThat(course.getLinks().get(0).getMethod()).isEqualTo("GET");
    }

    @Test
    @DisplayName("Courses wrapper reads the capitalised \"Course\" key")
    void coursesWrapperDeserialises() throws Exception {
        Courses courses = mapper.readValue("{\"Course\": [" + COURSE_JSON + "]}", Courses.class);

        assertThat(courses.getCourse()).hasSize(1);
        assertThat(courses.getCourse().get(0).getName()).isEqualTo("TECH 300");
    }

    @Test
    @DisplayName("SpartansItem maps every field from JSON")
    void spartansItemDeserialises() throws Exception {
        SpartansItem spartan = mapper.readValue(SPARTAN_JSON, SpartansItem.class);

        assertThat(spartan.getId()).isEqualTo(1);
        assertThat(spartan.getFirstName()).isEqualTo("Sparty");
        assertThat(spartan.getLastName()).isEqualTo("McFly");
        assertThat(spartan.getUniversity()).isEqualTo("Oxford University");
        assertThat(spartan.getDegree()).isEqualTo("Computer Science");
        assertThat(spartan.getCourse()).isEqualTo("TECH 300");
        assertThat(spartan.getStream()).isEqualTo("C# Dev");
        assertThat(spartan.isGraduated()).isTrue();
        assertThat(spartan.getLinks().get(0).getHref()).isEqualTo("/api/Spartans/1");
    }

    @Test
    @DisplayName("SpartansItem ignores fields it does not know about")
    void spartansItemIgnoresUnknownFields() throws Exception {
        SpartansItem spartan = mapper.readValue(
                "{\"id\": 7, \"firstName\": \"Sparty\", \"somethingNew\": \"ignored\"}", SpartansItem.class);

        assertThat(spartan.getId()).isEqualTo(7);
        assertThat(spartan.getFirstName()).isEqualTo("Sparty");
    }

    @Test
    @DisplayName("Spartans wrapper reads the capitalised \"Spartans\" key")
    void spartansWrapperDeserialises() throws Exception {
        Spartans spartans = mapper.readValue("{\"Spartans\": [" + SPARTAN_JSON + "]}", Spartans.class);

        assertThat(spartans.getSpartans()).hasSize(1);
        assertThat(spartans.getSpartans().get(0).getLastName()).isEqualTo("McFly");
    }

    @Test
    @DisplayName("SpartansItem request body leaves out null fields (id, links, stream, course)")
    void spartansItemSerialisesWithoutNulls() throws Exception {
        SpartansItem request = new SpartansItem(
                "Janette", "Smithson", "Oxford University", "Computer Science", 2, true);

        JsonNode json = mapper.valueToTree(request);

        assertThat(json.get("firstName").asText()).isEqualTo("Janette");
        assertThat(json.get("lastName").asText()).isEqualTo("Smithson");
        assertThat(json.get("university").asText()).isEqualTo("Oxford University");
        assertThat(json.get("degree").asText()).isEqualTo("Computer Science");
        assertThat(json.get("courseId").asInt()).isEqualTo(2);
        assertThat(json.get("graduated").asBoolean()).isTrue();
        assertThat(json.has("id")).isFalse();
        assertThat(json.has("links")).isFalse();
        assertThat(json.has("stream")).isFalse();
        assertThat(json.has("course")).isFalse();
    }

    @Test
    @DisplayName("LoginRequest serialises to username and password only")
    void loginRequestSerialises() {
        JsonNode json = mapper.valueToTree(new LoginRequest("sparta", "global"));

        assertThat(json.size()).isEqualTo(2);
        assertThat(json.get("username").asText()).isEqualTo("sparta");
        assertThat(json.get("password").asText()).isEqualTo("global");
    }

    @Test
    @DisplayName("TokenResponse reads the token field")
    void tokenResponseDeserialises() throws Exception {
        TokenResponse token = mapper.readValue("{\"token\": \"abc.def.ghi\"}", TokenResponse.class);

        assertThat(token.getToken()).isEqualTo("abc.def.ghi");
    }
}
