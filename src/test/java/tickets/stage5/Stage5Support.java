package tickets.stage5;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Assertions;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import tickets.support.HttpTicketTest;
import tickets.support.Response;

/** Shared helpers of the tickets 5.4 to 5.7: rows written with SQL, request bodies, a restartable application. */
abstract class Stage5Support extends HttpTicketTest {

    static final String INSERT_FLIGHT = "INSERT INTO flights (flight_number, origin, destination, departure_time,"
            + " total_seats, status) VALUES (?, ?, ?, ?, ?, ?)";
    static final String INSERT_PASSENGER = "INSERT INTO passengers (first_name, last_name, email, passport_number)"
            + " VALUES (?, ?, ?, ?)";
    static final String INSERT_AIRPORT = "INSERT INTO airports (code, name, city, country) VALUES (?, ?, ?, ?)";

    static Timestamp time(String text) {
        return Timestamp.valueOf(text);
    }

    /** Writes a correct flight straight into the table and returns the id the database chose. */
    long insertFlight(String flightNumber, String origin, String destination, String departure, int seats,
                      String status) {
        return database().insert("the flight " + flightNumber + " (" + origin + " to " + destination + ", "
                        + seats + " seats, " + status + ")",
                INSERT_FLIGHT, flightNumber, origin, destination, time(departure), seats, status);
    }

    long insertPassenger(String firstName, String lastName, String email, String passportNumber) {
        return database().insert("the passenger " + firstName + " " + lastName, INSERT_PASSENGER,
                firstName, lastName, email, passportNumber);
    }

    static String flightJson(String flightNumber, String origin, String destination, String departureTime,
                             int totalSeats) {
        return "{\"flightNumber\":\"" + flightNumber + "\",\"origin\":\"" + origin + "\",\"destination\":\""
                + destination + "\",\"departureTime\":\"" + departureTime + "\",\"totalSeats\":" + totalSeats + "}";
    }

    static String passengerJson(String firstName, String lastName, String email, String passportNumber) {
        return "{\"firstName\":\"" + firstName + "\",\"lastName\":\"" + lastName + "\",\"email\":\"" + email
                + "\",\"passportNumber\":\"" + passportNumber + "\"}";
    }

    static long idOf(Response response) {
        Object id = response.json("$.id");
        if (!(id instanceof Number number)) {
            return response.fail(response.request() + " should return JSON where $.id is a number,"
                    + " but it was " + id + ".");
        }
        return number.longValue();
    }

    /** The error format of ticket 4.4. */
    static Response expectProblem(Response response, int status, String because) {
        response.expectStatus(status, because);
        response.expectContentType("application/problem+json");
        Object bodyStatus = response.json("$.status");
        Object detail = response.json("$.detail");
        if (!(bodyStatus instanceof Number number) || number.intValue() != status
                || !(detail instanceof String text) || text.isBlank()) {
            response.fail(response.request() + " should return the error format of ticket 4.4 (\"status\": " + status
                    + " and a \"detail\" text). The body was: " + response.body());
        }
        return response;
    }

    /**
     * Fails when the application turned clearly more rows into objects than the answer needs.
     * Passes without a check when the application does not load rows as JPA entities.
     */
    void expectAtMostRowsLoaded(OptionalLong loaded, long limit, String request, String advice) {
        if (loaded.isPresent() && loaded.getAsLong() > limit) {
            Assertions.fail("To answer " + request + ", your code loaded " + loaded.getAsLong()
                    + " rows from the database into Java objects, where " + limit + " or fewer are enough. " + advice);
        }
    }

    // ------------------------------------------------------------ an application that can be restarted

    /** Starts a second copy of the application on its own port with its own database file. */
    static RunningApp start(Path databaseFile) {
        String url = "jdbc:h2:file:" + databaseFile.toAbsolutePath().toString().replace('\\', '/')
                + ";MODE=PostgreSQL";
        try {
            return new RunningApp(new SpringApplicationBuilder(airline.AirlineApplication.class)
                    .run("--server.port=0", "--spring.main.banner-mode=off", "--logging.level.root=WARN",
                            "--spring.datasource.url=" + url));
        } catch (RuntimeException e) {
            Throwable cause = e;
            while (cause.getCause() != null && cause.getCause() != cause) {
                cause = cause.getCause();
            }
            return Assertions.fail("The application could not start with a database stored in a file ("
                    + "spring.datasource.url=jdbc:h2:file:...). The reason was: " + cause.getMessage());
        }
    }

    static final class RunningApp implements AutoCloseable {

        private final ConfigurableApplicationContext context;
        private final String base;
        private final HttpClient client = HttpClient.newHttpClient();

        RunningApp(ConfigurableApplicationContext context) {
            this.context = context;
            this.base = "http://localhost:" + context.getEnvironment().getProperty("local.server.port");
        }

        HttpResponse<String> send(String method, String path, String json) {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path));
            if (json == null) {
                request.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                request.header("Content-Type", "application/json")
                        .method(method, HttpRequest.BodyPublishers.ofString(json));
            }
            try {
                return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
            } catch (Exception e) {
                return Assertions.fail(method + " " + path + " got no answer: " + e);
            }
        }

        /** Sends a request that must be answered with this status and returns the body. */
        String expect(int status, String method, String path, String json, String when) {
            HttpResponse<String> response = send(method, path, json);
            if (response.statusCode() != status) {
                Assertions.fail(when + ", " + method + " " + path + " should return " + status + ", but returned "
                        + response.statusCode() + ". The body was: " + response.body());
            }
            return response.body();
        }

        @Override
        public void close() {
            context.close();
        }
    }

    static <T> T read(String body, String path) {
        try {
            return JsonPath.read(body, path);
        } catch (RuntimeException e) {
            return Assertions.fail("The answer should be JSON with a value at " + path + ", but it was: " + body);
        }
    }

    static Object value(Map<String, Object> row, String column) {
        if (!row.containsKey(column)) {
            Assertions.fail("The row should have a column " + column + ", but its columns are " + row.keySet() + ".");
        }
        return row.get(column);
    }

    static List<Object> list(Object... values) {
        return List.of(values);
    }
}
