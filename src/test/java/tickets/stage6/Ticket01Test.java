package tickets.stage6;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import tickets.support.Database;
import tickets.support.Response;

/** Ticket 6.1: a passenger books a flight. */
class Ticket01Test extends Stage6Support {

    @Test
    void bookingAFlightReturns201LocationAndTheBooking() {
        long flight = flight(10);
        long passenger = passenger("Arta", "Hoxha");
        Response created = post("/api/flights/" + flight + "/bookings").json(bookingJson(passenger, "129.50")).send()
                .expectStatus(201, "because flight " + flight + " and passenger " + passenger + " exist")
                .expectContentType("application/json")
                .expectJson("$.flightId", flight)
                .expectJson("$.passengerId", passenger)
                .expectJson("$.status", "CONFIRMED")
                .expectJson("$.priceEur", 129.5);
        long id = idOf(created);
        Object bookedAt = created.json("$.bookedAt");
        if (!(bookedAt instanceof String text) || text.length() < 16) {
            created.fail(created.request() + " should return \"bookedAt\" with the date and time the server stored"
                    + " the booking, for example \"2027-01-15T10:22:31\", but it was " + bookedAt + ".");
        }
        String location = created.header("Location");
        if (location == null || !location.endsWith("/api/bookings/" + id)) {
            created.fail(created.request() + " should return the header Location: /api/bookings/" + id
                    + " (the address of the new booking), but returned Location: " + location + ".");
        }
    }

    @Test
    void aBookingCanBeFetchedByItsIdAndThroughItsFlightAndItsPassenger() {
        long flight = flight(10);
        long other = flight(10);
        long arta = passenger("Arta", "Hoxha");
        long luca = passenger("Luca", "Rossi");
        long first = idOf(post("/api/flights/" + flight + "/bookings").json(bookingJson(arta, "80")).send()
                .expectStatus(201));
        long second = idOf(post("/api/flights/" + flight + "/bookings").json(bookingJson(luca, "95.25")).send()
                .expectStatus(201));
        long third = idOf(post("/api/flights/" + other + "/bookings").json(bookingJson(arta, "0")).send()
                .expectStatus(201, "because a price of 0 is allowed"));
        get("/api/bookings/" + second).send()
                .expectStatus(200)
                .expectJson("$.id", second)
                .expectJson("$.flightId", flight)
                .expectJson("$.passengerId", luca)
                .expectJson("$.status", "CONFIRMED")
                .expectJson("$.priceEur", 95.25);
        get("/api/flights/" + flight + "/bookings").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(first, second))
                .expectJsonList("$[*].passengerId", List.of(arta, luca));
        get("/api/passengers/" + arta + "/bookings").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(first, third))
                .expectJsonList("$[*].flightId", List.of(flight, other));
        get("/api/flights/" + flight(5) + "/bookings").send()
                .expectStatus(200, "because the flight exists, it only has no bookings yet")
                .expectJsonArraySize("$", 0);
    }

    @Test
    void aBookingIsARowInTheTable() {
        long flight = flight(10);
        long passenger = passenger("Sara", "Berisha");
        Response created = post("/api/flights/" + flight + "/bookings").json(bookingJson(passenger, "210.40")).send()
                .expectStatus(201);
        long id = idOf(created);
        List<Map<String, Object>> rows = database().rows("SELECT flight_id, passenger_id, status, price_eur, booked_at"
                + " FROM bookings WHERE id = ?", id);
        if (rows.size() != 1) {
            created.fail("After " + created.request() + " the table bookings should have a row with id " + id
                    + ", but it has " + rows.size() + ".");
        }
        Map<String, Object> row = rows.get(0);
        if (((Number) row.get("flight_id")).longValue() != flight
                || ((Number) row.get("passenger_id")).longValue() != passenger
                || !"CONFIRMED".equals(row.get("status")) || row.get("booked_at") == null
                || new BigDecimal(String.valueOf(row.get("price_eur"))).compareTo(new BigDecimal("210.40")) != 0) {
            created.fail("After " + created.request() + " the row should hold flight_id " + flight + ", passenger_id "
                    + passenger + ", the status CONFIRMED, the price 210.40 and a booked_at time, but it is " + row
                    + ".");
        }
    }

    @Test
    void aRowWrittenWithSqlShowsUpInTheApi() {
        long flight = flight(10);
        long passenger = passenger("Elif", "Kaya");
        long id = bookingRow(flight, passenger, "CANCELLED", "77.25");
        get("/api/bookings/" + id).send()
                .expectStatus(200, "because a booking with id " + id + " was inserted into the table with SQL")
                .expectJson("$.flightId", flight)
                .expectJson("$.passengerId", passenger)
                .expectJson("$.status", "CANCELLED")
                .expectJson("$.priceEur", 77.25);
        get("/api/flights/" + flight + "/bookings").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(id));
    }

    @Test
    void whatDoesNotExistIs404() {
        long flight = flight(10);
        long passenger = passenger("Mikko", "Virtanen");
        post("/api/flights/" + flight + "/bookings").json(bookingJson(passenger, "50")).send().expectStatus(201);
        expectProblem(post("/api/flights/999999/bookings").json(bookingJson(passenger, "50")).send(), 404,
                "because no flight has id 999999");
        expectProblem(post("/api/flights/" + flight + "/bookings").json(bookingJson(999999, "50")).send(), 404,
                "because no passenger has id 999999");
        expectProblem(get("/api/bookings/999999").send(), 404, "because no booking has id 999999");
        expectProblem(get("/api/flights/999999/bookings").send(), 404, "because no flight has id 999999");
        expectProblem(get("/api/passengers/999999/bookings").send(), 404, "because no passenger has id 999999");
        get("/api/passengers/" + passenger + "/bookings").send().expectStatus(200);
    }

    @Test
    void theBodyOfABookingIsChecked() {
        long flight = flight(10);
        long passenger = passenger("Jonas", "Lind");
        String address = "/api/flights/" + flight + "/bookings";
        Response noPassenger = expectProblem(post(address).json("{\"priceEur\":50}").send(), 400,
                "because the body has no passengerId");
        expectFieldErrors(noPassenger, "passengerId");
        Response nullPassenger = expectProblem(post(address).json("{\"passengerId\":null,\"priceEur\":50}").send(),
                400, "because passengerId is null");
        expectFieldErrors(nullPassenger, "passengerId");
        Response noPrice = expectProblem(post(address).json("{\"passengerId\":" + passenger + "}").send(), 400,
                "because the body has no priceEur");
        expectFieldErrors(noPrice, "priceEur");
        Response negative = expectProblem(post(address).json(bookingJson(passenger, "-1")).send(), 400,
                "because a price cannot be negative");
        expectFieldErrors(negative, "priceEur");
        expectProblem(post(address).json("{ not JSON").send(), 400, "because the body is not JSON");
        get(address).send().expectStatus(200).expectJsonArraySize("$", 0);
        post(address).json(bookingJson(passenger, "50")).send()
                .expectStatus(201, "because this body follows every rule");
    }

    @Test
    void theTableBookingsHasItsRules() {
        long flight = flight(10);
        long passenger = passenger("Petra", "Novak");
        bookingRow(flight, passenger, "CONFIRMED", "10.00");
        bookingRow(flight, passenger, "STANDBY", "0");
        Database db = database();
        BigDecimal price = new BigDecimal("10.00");
        db.expectRefused("a booking for flight 999999, which does not exist",
                "flight_id must be the id of an existing flight (a foreign key)",
                INSERT_BOOKING, 999999, passenger, "CONFIRMED", price, time("2027-01-10 12:00:00"));
        db.expectRefused("a booking for passenger 999999, who does not exist",
                "passenger_id must be the id of an existing passenger (a foreign key)",
                INSERT_BOOKING, flight, 999999, "CONFIRMED", price, time("2027-01-10 12:00:00"));
        db.expectRefused("a booking without a flight_id", "every booking belongs to a flight",
                INSERT_BOOKING, null, passenger, "CONFIRMED", price, time("2027-01-10 12:00:00"));
        db.expectRefused("a booking without a passenger_id", "every booking belongs to a passenger",
                INSERT_BOOKING, flight, null, "CONFIRMED", price, time("2027-01-10 12:00:00"));
        db.expectRefused("a booking without a status", "every booking has a status",
                INSERT_BOOKING, flight, passenger, null, price, time("2027-01-10 12:00:00"));
        db.expectRefused("a booking with the status MAYBE", "the status is CONFIRMED, STANDBY or CANCELLED",
                INSERT_BOOKING, flight, passenger, "MAYBE", price, time("2027-01-10 12:00:00"));
        db.expectRefused("a booking without a price_eur", "every booking has a price",
                INSERT_BOOKING, flight, passenger, "CONFIRMED", null, time("2027-01-10 12:00:00"));
        db.expectRefused("a booking with the price -5", "a price is 0 or more",
                INSERT_BOOKING, flight, passenger, "CONFIRMED", new BigDecimal("-5"), time("2027-01-10 12:00:00"));
        db.expectRefused("a booking without a booked_at time", "every booking knows when it was made",
                INSERT_BOOKING, flight, passenger, "CONFIRMED", price, null);
    }

    @Test
    void earlierFeaturesStillWork() {
        get("/api/flights/1").send().expectStatus(200).expectJson("$.flightNumber", "AL101");
        get("/api/timetable").send().expectStatus(200).expectJson("$.page", 0);
    }
}
