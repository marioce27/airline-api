package tickets.stage4;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import tickets.support.HttpTicketTest;
import tickets.support.Response;

/**
 * Shared helpers of the stage 4 ticket tests: request bodies where one field can be changed,
 * left out or set to null, and checks for the error format of ticket 4.4.
 */
abstract class Stage4Support extends HttpTicketTest {

    /** Put this as a value to leave the field out of the JSON completely. */
    static final Object MISSING = new Object();

    /** A flight body that follows every rule. Change single fields with {@link #with}. */
    static Map<String, Object> flight(String flightNumber) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("flightNumber", flightNumber);
        body.put("origin", "TIA");
        body.put("destination", "VIE");
        body.put("departureTime", "2027-09-01T08:00:00");
        body.put("totalSeats", 150);
        return body;
    }

    /** A passenger body that follows every rule. Change single fields with {@link #with}. */
    static Map<String, Object> passenger(String passportNumber) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("firstName", "Arta");
        body.put("lastName", "Hoxha");
        body.put("email", "arta.hoxha@example.com");
        body.put("passportNumber", passportNumber);
        return body;
    }

    /** A copy of the body with one field changed. The value may be null (JSON null) or {@link #MISSING}. */
    static Map<String, Object> with(Map<String, Object> body, String field, Object value) {
        Map<String, Object> copy = new LinkedHashMap<>(body);
        if (value == MISSING) {
            copy.remove(field);
        } else {
            copy.put(field, value);
        }
        return copy;
    }

    static String json(Map<String, Object> body) {
        StringBuilder sb = new StringBuilder("{");
        for (Map.Entry<String, Object> entry : body.entrySet()) {
            if (sb.length() > 1) {
                sb.append(',');
            }
            sb.append('"').append(entry.getKey()).append("\":");
            Object value = entry.getValue();
            if (value == null || value instanceof Number) {
                sb.append(value);
            } else {
                sb.append('"').append(value.toString().replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
            }
        }
        return sb.append('}').toString();
    }

    /** How a value is shown in a failure message. */
    static String show(Object value) {
        if (value == MISSING) {
            return "left out";
        }
        if (value == null) {
            return "null";
        }
        return value instanceof String ? "\"" + value + "\"" : value.toString();
    }

    static long idOf(Response response) {
        Object id = response.json("$.id");
        if (!(id instanceof Number number)) {
            return response.fail(response.request() + " should return JSON where $.id is a number,"
                    + " but it was " + id + ".");
        }
        return number.longValue();
    }

    /** Adds a valid flight and returns its id. */
    long createFlight(Map<String, Object> body) {
        return idOf(post("/api/flights").json(json(body)).send()
                .expectStatus(201, "because this flight follows every rule"));
    }

    /** Registers a valid passenger and returns the id. */
    long createPassenger(Map<String, Object> body) {
        return idOf(post("/api/passengers").json(json(body)).send()
                .expectStatus(201, "because this passenger follows every rule"));
    }

    List<Object> flightNumbers() {
        return get("/api/flights").send().expectStatus(200).json("$[*].flightNumber");
    }

    int passengerCount() {
        List<Object> ids = get("/api/passengers").send().expectStatus(200).json("$[*].id");
        return ids.size();
    }

    /** Fails if a flight with this number is in the timetable. */
    void expectNoFlightWithNumber(Object flightNumber, Response refused) {
        List<Object> numbers = flightNumbers();
        if (numbers.contains(flightNumber)) {
            refused.fail(refused.request() + " was refused, so nothing should be stored. But GET /api/flights now"
                    + " contains a flight with the number " + show(flightNumber) + ".");
        }
    }

    // ------------------------------------------------------------ the error format of ticket 4.4

    /**
     * Checks the error format: the status code, Content-Type application/problem+json, and a JSON
     * body with the number "status" and the non-empty texts "title" and "detail".
     */
    static Response expectProblem(Response response, int status, String because) {
        response.expectStatus(status, because);
        response.expectContentType("application/problem+json");
        Object bodyStatus = response.json("$.status");
        if (!(bodyStatus instanceof Number number) || number.intValue() != status) {
            response.fail(response.request() + " should return an error body where \"status\" is the number "
                    + status + " (the same as the status code), but it was " + show(bodyStatus)
                    + ". The body was: " + response.body());
        }
        expectText(response, "title");
        expectText(response, "detail");
        return response;
    }

    private static void expectText(Response response, String field) {
        Object value = response.json("$." + field);
        if (!(value instanceof String text) || text.isBlank()) {
            response.fail(response.request() + " should return an error body where \"" + field
                    + "\" is a text that is not empty, but it was " + show(value)
                    + ". The body was: " + response.body());
        }
    }

    /**
     * Checks the list "errors" of a validation error: objects with a "field" and a non-empty
     * "message", naming exactly the given fields. A field may be listed more than once.
     */
    static void expectFieldErrors(Response response, String... expectedFields) {
        Object errors = response.json("$.errors");
        if (!(errors instanceof List<?> list) || list.isEmpty()) {
            response.fail(response.request() + " should return an error body with a list \"errors\" that has one"
                    + " entry per broken field, but \"errors\" was " + errors + ". The body was: " + response.body());
            return;
        }
        Set<String> named = new TreeSet<>();
        for (Object entry : list) {
            if (!(entry instanceof Map<?, ?> error) || !(error.get("field") instanceof String field)
                    || !(error.get("message") instanceof String message) || message.isBlank()) {
                response.fail(response.request() + " should return \"errors\" as a list of objects that each have"
                        + " a text \"field\" and a non-empty text \"message\", but one entry was " + entry
                        + ". The body was: " + response.body());
                return;
            }
            named.add(field);
        }
        Set<String> expected = new TreeSet<>(List.of(expectedFields));
        if (!named.equals(expected)) {
            response.fail(response.request() + " should name exactly the broken fields " + expected
                    + " in \"errors\", but it named " + named + ". The body was: " + response.body());
        }
    }
}
