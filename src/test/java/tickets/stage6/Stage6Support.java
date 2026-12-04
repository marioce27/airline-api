package tickets.stage6;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Assertions;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import tickets.support.HttpTicketTest;
import tickets.support.Response;

/**
 * Shared helpers of the stage 6 tickets. Every test builds its own flights and passengers
 * (written straight into the tables), so the tests of one class never get in each other's way.
 */
abstract class Stage6Support extends HttpTicketTest {

    private static final AtomicInteger NUMBERS = new AtomicInteger(6000);

    static final String INSERT_FLIGHT = "INSERT INTO flights (flight_number, origin, destination, departure_time,"
            + " total_seats, status) VALUES (?, ?, ?, ?, ?, ?)";
    static final String INSERT_PASSENGER = "INSERT INTO passengers (first_name, last_name, email, passport_number)"
            + " VALUES (?, ?, ?, ?)";
    static final String INSERT_BOOKING = "INSERT INTO bookings (flight_id, passenger_id, status, price_eur, booked_at)"
            + " VALUES (?, ?, ?, ?, ?)";
    static final String INSERT_LUGGAGE = "INSERT INTO luggage (booking_id, weight_kg, fee_eur) VALUES (?, ?, ?)";
    static final String INSERT_AIRPORT = "INSERT INTO airports (code, name, city, country) VALUES (?, ?, ?, ?)";

    static Timestamp time(String text) {
        return Timestamp.valueOf(text);
    }

    /** A flight number nobody used yet, such as AL6007. */
    static String newFlightNumber() {
        return "AL" + NUMBERS.incrementAndGet();
    }

    // ------------------------------------------------------------ rows written with SQL

    /** A scheduled flight from TIA to VIE with this many seats. Returns its id. */
    long flight(int seats) {
        return flight(newFlightNumber(), "TIA", "VIE", seats, "SCHEDULED");
    }

    long flight(String number, String origin, String destination, int seats, String status) {
        return database().insert("a flight " + number + " from " + origin + " to " + destination + " with " + seats
                        + " seats", INSERT_FLIGHT, number, origin, destination, time("2027-11-05 09:00:00"), seats,
                status);
    }

    String flightNumberOf(long flightId) {
        return String.valueOf(database().column("SELECT flight_number FROM flights WHERE id = ?", flightId).get(0));
    }

    long passenger(String firstName, String lastName) {
        return passenger(firstName, lastName, "PX" + (100000 + NUMBERS.incrementAndGet()));
    }

    long passenger(String firstName, String lastName, String passportNumber) {
        return database().insert("the passenger " + firstName + " " + lastName, INSERT_PASSENGER, firstName,
                lastName, firstName.toLowerCase() + "@example.com", passportNumber);
    }

    /** A booking written straight into the table, with any status. */
    long bookingRow(long flightId, long passengerId, String status, String price) {
        return database().insert("a booking of passenger " + passengerId + " on flight " + flightId + " with the"
                        + " status " + status, INSERT_BOOKING, flightId, passengerId, status, new BigDecimal(price),
                time("2027-01-10 12:00:00"));
    }

    long luggageRow(long bookingId, int weightKg, String fee) {
        return database().insert("a piece of luggage of " + weightKg + " kg for booking " + bookingId,
                INSERT_LUGGAGE, bookingId, weightKg, new BigDecimal(fee));
    }

    Object statusOfRow(long bookingId) {
        List<Object> found = database().column("SELECT status FROM bookings WHERE id = ?", bookingId);
        return found.isEmpty() ? "(no row)" : found.get(0);
    }

    long confirmedRows(long flightId) {
        return ((Number) database().column("SELECT COUNT(*) FROM bookings WHERE flight_id = ? AND status ="
                + " 'CONFIRMED'", flightId).get(0)).longValue();
    }

    // ------------------------------------------------------------ requests

    static String bookingJson(long passengerId, String price) {
        return "{\"passengerId\":" + passengerId + ",\"priceEur\":" + price + "}";
    }

    static String standbyJson(long passengerId, String price) {
        return "{\"passengerId\":" + passengerId + ",\"priceEur\":" + price + ",\"standby\":true}";
    }

    Response book(long flightId, long passengerId) {
        return post("/api/flights/" + flightId + "/bookings").json(bookingJson(passengerId, "100.00")).send();
    }

    Response bookOrWait(long flightId, long passengerId) {
        return post("/api/flights/" + flightId + "/bookings").json(standbyJson(passengerId, "100.00")).send();
    }

    /** Books and expects a confirmed booking. Returns the booking id. */
    long confirmed(long flightId, long passengerId) {
        return idOf(book(flightId, passengerId)
                .expectStatus(201, "because flight " + flightId + " has a free seat and passenger " + passengerId
                        + " has no booking on it")
                .expectJson("$.status", "CONFIRMED"));
    }

    /** Joins the standby list of a full flight and expects a standby booking. Returns the booking id. */
    long waiting(long flightId, long passengerId) {
        return idOf(bookOrWait(flightId, passengerId)
                .expectStatus(201, "because flight " + flightId + " is full and the request says \"standby\": true")
                .expectJson("$.status", "STANDBY"));
    }

    Response cancel(long bookingId) {
        return post("/api/bookings/" + bookingId + "/cancel").send();
    }

    Response addLuggage(long bookingId, int weightKg) {
        return post("/api/bookings/" + bookingId + "/luggage").json("{\"weightKg\":" + weightKg + "}").send();
    }

    static String flightJson(String flightNumber, int totalSeats) {
        return "{\"flightNumber\":\"" + flightNumber + "\",\"origin\":\"TIA\",\"destination\":\"VIE\","
                + "\"departureTime\":\"2027-11-05T09:00:00\",\"totalSeats\":" + totalSeats + "}";
    }

    static long idOf(Response response) {
        Object id = response.json("$.id");
        if (!(id instanceof Number number)) {
            return response.fail(response.request() + " should return JSON where $.id is a number,"
                    + " but it was " + id + ".");
        }
        return number.longValue();
    }

    static List<Long> ids(Response response, String path) {
        List<Object> found = response.json(path);
        return found.stream().map(value -> ((Number) value).longValue()).toList();
    }

    void expectStatusOf(long bookingId, String status, String because) {
        get("/api/bookings/" + bookingId).send()
                .expectStatus(200)
                .expectJson("$.status", status);
        Object row = statusOfRow(bookingId);
        if (!status.equals(row)) {
            Assertions.fail("The row of booking " + bookingId + " in the table bookings should have the status "
                    + status + " " + because + ", but it has " + row + ".");
        }
    }

    // ------------------------------------------------------------ the error format of ticket 4.4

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

    static void expectFieldErrors(Response response, String... expectedFields) {
        Object errors = response.json("$.errors");
        Set<String> named = new TreeSet<>();
        if (errors instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof Map<?, ?> error && error.get("field") instanceof String field) {
                    named.add(field);
                }
            }
        }
        Set<String> expected = new TreeSet<>(List.of(expectedFields));
        if (!named.equals(expected)) {
            response.fail(response.request() + " should name exactly the broken fields " + expected
                    + " in \"errors\" (the format of ticket 4.4), but it named " + named + ". The body was: "
                    + response.body());
        }
    }

    void expectAtMostStatements(OptionalLong statements, long limit, String request, String advice) {
        if (statements.isPresent() && statements.getAsLong() > limit) {
            Assertions.fail("To answer " + request + ", your code sent " + statements.getAsLong()
                    + " SQL statements to the database, where " + limit + " or fewer are enough. " + advice);
        }
    }

    // ------------------------------------------------------------ a second application with other settings

    static RunningApp start(String databaseName, String... settings) {
        String[] args = new String[settings.length + 4];
        args[0] = "--server.port=0";
        args[1] = "--spring.main.banner-mode=off";
        args[2] = "--logging.level.root=WARN";
        args[3] = "--spring.datasource.url=jdbc:h2:mem:" + databaseName + ";MODE=PostgreSQL";
        System.arraycopy(settings, 0, args, 4, settings.length);
        try {
            return new RunningApp(new SpringApplicationBuilder(airline.AirlineApplication.class).run(args));
        } catch (RuntimeException e) {
            Throwable cause = e;
            while (cause.getCause() != null && cause.getCause() != cause) {
                cause = cause.getCause();
            }
            return Assertions.fail("The application could not start with the settings " + List.of(settings)
                    + ". The reason was: " + cause.getMessage());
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

        /** Sends a request that must be answered with this status and returns the body. */
        String expect(int status, String method, String path, String json, String when) {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path));
            if (json == null) {
                request.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                request.header("Content-Type", "application/json")
                        .method(method, HttpRequest.BodyPublishers.ofString(json));
            }
            HttpResponse<String> response;
            try {
                response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
            } catch (Exception e) {
                return Assertions.fail(method + " " + path + " got no answer: " + e);
            }
            if (response.statusCode() != status) {
                Assertions.fail(when + ", " + method + " " + path + (json == null ? "" : " with body " + json)
                        + " should return " + status + ", but returned " + response.statusCode()
                        + ". The body was: " + response.body());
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

    static boolean sameNumber(Object actual, String expected) {
        return actual instanceof Number number
                && new BigDecimal(number.toString()).compareTo(new BigDecimal(expected)) == 0;
    }
}
