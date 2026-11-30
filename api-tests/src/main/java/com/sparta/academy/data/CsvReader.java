package com.sparta.academy.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CsvReader {
    private static final String FOLDER = "testdata/";

    private CsvReader() {
    }

    public static Map<String, String> getRow(String fileName, String caseName) {
        List<String> lines = readLines(fileName);
        String[] headers = lines.get(0).split(",", -1);

        for (String line : lines.subList(1, lines.size())) {
            String[] values = line.split(",", -1);
            if (values[0].equals(caseName)) {
                Map<String, String> row = new HashMap<>();
                for (int i = 0; i < headers.length; i++) {
                    row.put(headers[i], i < values.length ? values[i] : "");
                }
                return row;
            }
        }
        throw new IllegalArgumentException("No case \"" + caseName + "\" in " + fileName);
    }

    private static List<String> readLines(String fileName) {
        InputStream stream = CsvReader.class.getClassLoader().getResourceAsStream(FOLDER + fileName);
        if (stream == null) {
            throw new IllegalArgumentException("Test data file not found: " + FOLDER + fileName);
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            return reader.lines().filter(line -> !line.isBlank()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
