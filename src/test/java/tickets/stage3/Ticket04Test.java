package tickets.stage3;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import tickets.support.HttpTicketTest;

/** Ticket 3.4: the airline's settings come from configuration, not from the code. */
class Ticket04Test extends HttpTicketTest {

    @Test
    void infoShowsTheSettingsOfTheAirline() {
        get("/api/info").send()
                .expectStatus(200)
                .expectContentType("application/json")
                .expectJson("$.name", "Albatross Air")
                .expectJson("$.hub", "TIA")
                .expectJson("$.freeBaggageKg", 23);
    }

    @Test
    void theSettingsCanBeChangedWithoutChangingTheCode() throws Exception {
        get("/api/info").send().expectStatus(200);
        String started = "When the application is started with the settings airline.name=Test Wings, airline.hub=HEL"
                + " and airline.free-baggage-kg=30, GET /api/info";
        try (ConfigurableApplicationContext second = new SpringApplicationBuilder(airline.AirlineApplication.class)
                .run("--server.port=0", "--spring.main.banner-mode=off", "--logging.level.root=WARN",
                        "--airline.name=Test Wings", "--airline.hub=HEL", "--airline.free-baggage-kg=30",
                        // its own database in memory, so it never touches the files of your running application
                        "--spring.datasource.url=jdbc:h2:mem:settings;MODE=PostgreSQL"))  {
            String port = second.getEnvironment().getProperty("local.server.port");
            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/info")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                Assertions.fail(started + " should return 200 (OK), but returned " + response.statusCode() + ".");
            }
            Object name = read(response.body(), "$.name", started);
            Object hub = read(response.body(), "$.hub", started);
            Object baggage = read(response.body(), "$.freeBaggageKg", started);
            if (!"Test Wings".equals(name) || !"HEL".equals(hub) || !(baggage instanceof Number n && n.intValue() == 30)) {
                Assertions.fail(started + " should return name \"Test Wings\", hub \"HEL\" and freeBaggageKg 30,"
                        + " but returned " + response.body() + ". The values must be read from the settings,"
                        + " not written in the code.");
            }
        }
    }

    private static Object read(String body, String path, String started) {
        try {
            return JsonPath.read(body, path);
        } catch (RuntimeException e) {
            return Assertions.fail(started + " should return JSON with a value at " + path + ", but returned: " + body);
        }
    }
}
