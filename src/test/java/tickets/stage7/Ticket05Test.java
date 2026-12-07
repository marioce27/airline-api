package tickets.stage7;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import tickets.support.HttpTicketTest;
import tickets.support.Response;

/** Ticket 7.5: the project is documented, presented and tested automatically on every push. */
class Ticket05Test extends HttpTicketTest {

    // ------------------------------------------------------------ the API documentation

    @Test
    void theApiDescribesItself() {
        Response docs = get("/v3/api-docs").send()
                .expectStatus(200, "because the OpenAPI description of your API lives at this address")
                .expectContentType("application/json");
        Object title = docs.json("$.info.title");
        Object description = safe(docs, "$.info.description");
        Object version = safe(docs, "$.info.version");
        if (!(title instanceof String text) || !text.toLowerCase().contains("airline")) {
            docs.fail(docs.request() + " should have a title of your own that contains the word \"Airline\" at"
                    + " $.info.title, but the title is " + title + ".");
        }
        if (!(description instanceof String words) || words.isBlank()) {
            docs.fail(docs.request() + " should describe the API in a sentence or two at $.info.description, but"
                    + " the description is " + description + ".");
        }
        if (!(version instanceof String number) || number.isBlank() || number.equals("v0")) {
            docs.fail(docs.request() + " should carry a version of your own at $.info.version (for example 1.0),"
                    + " but it is " + version + ".");
        }
        Map<String, Object> paths = docs.json("$.paths");
        for (String path : List.of("/api/flights", "/api/flights/{id}", "/api/passengers", "/api/airports",
                "/api/timetable")) {
            if (!paths.containsKey(path)) {
                docs.fail(docs.request() + " should list every address of your API, but " + path + " is missing."
                        + " It lists " + new TreeSet<>(paths.keySet()) + ".");
            }
        }
    }

    @Test
    void atLeastTwelveOperationsSayWhatTheyDo() {
        Response docs = get("/v3/api-docs").send().expectStatus(200);
        Map<String, Map<String, Object>> paths = docs.json("$.paths");
        int operations = 0;
        List<String> described = new ArrayList<>();
        List<String> silent = new ArrayList<>();
        for (Map.Entry<String, Map<String, Object>> path : paths.entrySet()) {
            for (Map.Entry<String, Object> operation : path.getValue().entrySet()) {
                if (!(operation.getValue() instanceof Map<?, ?> details)) {
                    continue;
                }
                operations++;
                String name = operation.getKey().toUpperCase() + " " + path.getKey();
                if (details.get("summary") instanceof String summary && !summary.isBlank()) {
                    described.add(name);
                } else {
                    silent.add(name);
                }
            }
        }
        if (described.size() < 12) {
            docs.fail("At least 12 operations of your API should have a one-line summary in the documentation, but "
                    + described.size() + " of " + operations + " have one. Still without a summary, for example: "
                    + silent.stream().sorted().limit(8).toList() + ".");
        }
    }

    @Test
    void theDocumentationPageOpens() {
        get("/swagger-ui/index.html").send()
                .expectStatus(200, "because this is the page that shows your API documentation");
    }

    private static Object safe(Response response, String path) {
        try {
            return com.jayway.jsonpath.JsonPath.read(response.body(), path);
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ------------------------------------------------------------ the README

    @Test
    void theReadmePresentsTheProject() throws IOException {
        Path file = Path.of("README.md");
        if (!Files.exists(file)) {
            Assertions.fail("The project needs a README.md in the airline folder.");
        }
        String readme = Files.readString(file);
        String lower = readme.toLowerCase();
        if (lower.contains("this file is a placeholder")) {
            Assertions.fail("airline/README.md is still the placeholder from stage 1. Rewrite it to present your"
                    + " project.");
        }
        int words = readme.trim().split("\\s+").length;
        if (words < 300) {
            Assertions.fail("airline/README.md should present the project in at least 300 words, but it has "
                    + words + ".");
        }
        List<String> missing = new ArrayList<>();
        if (!lower.contains("spring boot")) {
            missing.add("the technology \"Spring Boot\"");
        }
        if (!lower.contains("jpa") && !lower.contains("hibernate")) {
            missing.add("the technology \"JPA\" or \"Hibernate\"");
        }
        if (!lower.contains("flyway")) {
            missing.add("the technology \"Flyway\"");
        }
        if (!lower.contains("mvnw spring-boot:run")) {
            missing.add("the command that starts the application (./mvnw spring-boot:run)");
        }
        if (!lower.contains("/swagger-ui")) {
            missing.add("the address of the API documentation (/swagger-ui/index.html)");
        }
        if (!lower.contains("mvnw test") && !lower.contains("mvnw verify") && !lower.contains("mvnw -b verify")) {
            missing.add("the command that runs the tests (./mvnw test)");
        }
        Set<String> addresses = new TreeSet<>();
        Matcher matcher = Pattern.compile("/api/[a-z]+").matcher(readme);
        while (matcher.find()) {
            addresses.add(matcher.group());
        }
        if (addresses.size() < 5) {
            missing.add("an overview of the endpoints (at least five different /api/... addresses; found "
                    + addresses + ")");
        }
        if (!missing.isEmpty()) {
            Assertions.fail("airline/README.md should also contain:\n   - " + String.join("\n   - ", missing));
        }
    }

    // ------------------------------------------------------------ continuous integration

    @Test
    void everyPushRunsTheTestsOnGitHub() throws IOException {
        Path folder = Path.of(".github", "workflows");
        if (!Files.isDirectory(folder)) {
            Assertions.fail("The project needs a GitHub Actions workflow in airline/.github/workflows (the airline"
                    + " folder is the root of your GitHub repository).");
        }
        List<Path> files;
        try (Stream<Path> found = Files.list(folder)) {
            files = found.filter(path -> path.toString().endsWith(".yml") || path.toString().endsWith(".yaml"))
                    .toList();
        }
        if (files.isEmpty()) {
            Assertions.fail("airline/.github/workflows has no workflow file. Its name ends in .yml, for example"
                    + " ci.yml.");
        }
        StringBuilder all = new StringBuilder();
        for (Path file : files) {
            all.append(Files.readString(file)).append('\n');
        }
        String workflow = all.toString();
        List<String> missing = new ArrayList<>();
        if (!Pattern.compile("(?m)^\\s*(\"on\"|on)\\s*:").matcher(workflow).find() || !workflow.contains("push")) {
            missing.add("it should run on every push");
        }
        if (!workflow.contains("actions/checkout")) {
            missing.add("it should fetch the code of the repository first");
        }
        if (!workflow.contains("actions/setup-java")
                || !Pattern.compile("java-version\\s*:\\s*['\"]?25").matcher(workflow).find()) {
            missing.add("it should set up Java 25");
        }
        if (!Pattern.compile("mvnw[^\\n]*\\b(verify|test)\\b").matcher(workflow).find()) {
            missing.add("it should run the tests with the Maven wrapper (./mvnw verify or ./mvnw test)");
        }
        if (!missing.isEmpty()) {
            Assertions.fail("The workflow in airline/.github/workflows is not complete yet:\n   - "
                    + String.join("\n   - ", missing));
        }
    }
}
