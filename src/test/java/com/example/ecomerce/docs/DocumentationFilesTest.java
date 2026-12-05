package com.example.ecomerce.docs;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentationFilesTest {

    private static final int MINIMUM_COMPLETENESS_PERCENT = 40;
    private static final Pattern LEGEND_PATTERN =
            Pattern.compile("(?im)^\\s*legend\\s*=\\s*(\\d{1,3})\\s*%\\s*$");

    private static final Path DOCS_DIRECTORY = Path.of(
            "src", "main", "java", "com", "example", "ecomerce", "docs");

    @Test
    void requiredMarkdownFilesExistAndAreNotEmpty() {
        List<Path> requiredFiles = List.of(
                DOCS_DIRECTORY.resolve("README.md"),
                DOCS_DIRECTORY.resolve("endpoints").resolve("API.md"),
                DOCS_DIRECTORY.resolve("sec").resolve("SECURITY.md"));

        assertAll(requiredFiles.stream()
                .map(path -> () -> {
                    assertTrue(Files.isRegularFile(path), "Missing documentation file: " + path);
                    assertTrue(Files.size(path) > 0, "Documentation file is empty: " + path);
                }));
    }

    @Test
    void documentationContentAndDeclaredLegendExceedFortyPercent() throws IOException {
        String readme = read("README.md");
        String api = read("endpoints/API.md");
        String security = read("sec/SECURITY.md");

        assertAll(
                () -> assertCoverageAboveThreshold("README.md", readme, List.of(
                        "## Documentation",
                        "## Local development",
                        "## Current implementation snapshot",
                        "endpoints/API.md",
                        "sec/SECURITY.md")),
                () -> assertCoverageAboveThreshold("API.md", api, List.of(
                        "## Status and security stages",
                        "## Endpoint inventory",
                        "## Request and response shapes",
                        "`GET /category`",
                        "`GET /api/auth/me`")),
                () -> assertCoverageAboveThreshold("SECURITY.md", security, List.of(
                        "## SQL injection",
                        "## Cross-site scripting (XSS)",
                        "## Brute force and authentication",
                        "## Sessions and session hijacking",
                        "## Rate-limit scope")),
                () -> assertLegendAboveThreshold(readme));
    }

    private String read(String relativePath) throws IOException {
        return Files.readString(DOCS_DIRECTORY.resolve(relativePath), StandardCharsets.UTF_8);
    }

    private void assertCoverageAboveThreshold(String fileName, String content, List<String> checklist) {
        long completedItems = checklist.stream().filter(content::contains).count();
        int completenessPercent = (int) (completedItems * 100 / checklist.size());

        assertTrue(completenessPercent > MINIMUM_COMPLETENESS_PERCENT,
                fileName + " documentation completeness was " + completenessPercent
                        + "%; expected more than " + MINIMUM_COMPLETENESS_PERCENT + "%");
    }

    private void assertLegendAboveThreshold(String readme) {
        Matcher matcher = LEGEND_PATTERN.matcher(readme);
        assertTrue(matcher.find(), "README.md must declare a legend percentage");

        int declaredPercent = Integer.parseInt(matcher.group(1));
        assertTrue(declaredPercent <= 100, "README.md legend percentage cannot exceed 100%");
        assertTrue(declaredPercent > MINIMUM_COMPLETENESS_PERCENT,
                "README.md legend must be greater than " + MINIMUM_COMPLETENESS_PERCENT + "%");
    }
}
