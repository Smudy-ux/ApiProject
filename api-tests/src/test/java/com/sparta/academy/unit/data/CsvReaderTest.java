package com.sparta.academy.unit.data;

import com.sparta.academy.data.CsvReader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("CsvReader")
class CsvReaderTest {

    @Test
    @DisplayName("returns the row for a case, keyed by header")
    void returnsRowByCase() {
        Map<String, String> row = CsvReader.getRow("invalid_course_ids.csv", "letters");

        assertThat(row)
                .containsEntry("case", "letters")
                .containsEntry("id", "abc")
                .containsEntry("status", "400");
    }

    @Test
    @DisplayName("an empty value in the middle of a row is an empty string")
    void emptyValueInMiddle() {
        Map<String, String> row = CsvReader.getRow("valid_spartans.csv", "university empty");

        assertThat(row.get("university")).isEmpty();
        assertThat(row.get("degree")).isEqualTo("Computer Science");
    }

    @Test
    @DisplayName("empty values at the end of a row are empty strings")
    void emptyValuesAtEnd() {
        Map<String, String> row = CsvReader.getRow("invalid_logins.csv", "both empty");

        assertThat(row.get("username")).isEmpty();
        assertThat(row.get("password")).isEmpty();
    }

    @Test
    @DisplayName("fails with a clear message when the case is not in the file")
    void unknownCase() {
        assertThatThrownBy(() -> CsvReader.getRow("invalid_logins.csv", "no such case"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no such case")
                .hasMessageContaining("invalid_logins.csv");
    }

    @Test
    @DisplayName("fails with a clear message when the file does not exist")
    void missingFile() {
        assertThatThrownBy(() -> CsvReader.getRow("missing.csv", "anything"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("missing.csv");
    }
}
