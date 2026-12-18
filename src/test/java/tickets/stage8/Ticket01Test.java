package tickets.stage8;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 8.1: economy and business fares, with different rules for luggage. */
class Ticket01Test extends Stage8Support {

    private Response book(long flight, long passenger, String fareJson) {
        return post("/api/flights/" + flight + "/bookings")
                .json("{\"passengerId\":" + passenger + ",\"priceEur\":100" + fareJson + "}").send();
    }

    private long booked(String fare) {
        return idOf(book(flight(newFlightNumber(), 10), passenger("Arta", "Hoxha"), ",\"fare\":\"" + fare + "\"")
                .expectStatus(201, "because " + fare + " is one of the two fares")
                .expectJson("$.fare", fare));
    }

    private void piece(long booking, int weightKg, int feeEur) {
        post("/api/bookings/" + booking + "/luggage").json("{\"weightKg\":" + weightKg + "}").send()
                .expectStatus(201)
                .expectJson("$.feeEur", feeEur);
    }

    @Test
    void aBookingCanBeBusiness() {
        long booking = booked("BUSINESS");
        get("/api/bookings/" + booking).send()
                .expectStatus(200)
                .expectJson("$.fare", "BUSINESS")
                .expectJson("$.status", "CONFIRMED");
        List<Object> stored = database().column("SELECT fare FROM bookings WHERE id = ?", booking);
        if (!stored.equals(List.of("BUSINESS"))) {
            get("/api/bookings/" + booking).send().fail("The row of booking " + booking + " in the table bookings"
                    + " should have the fare BUSINESS, but it has " + stored + ".");
        }
    }

    @Test
    void withoutAFareABookingIsEconomy() {
        long flight = flight(newFlightNumber(), 10);
        book(flight, passenger("Arta", "Hoxha"), "")
                .expectStatus(201, "because the fare is optional")
                .expectJson("$.fare", "ECONOMY");
        book(flight, passenger("Luca", "Rossi"), ",\"fare\":null")
                .expectStatus(201, "because the fare is optional")
                .expectJson("$.fare", "ECONOMY");
        get("/api/flights/" + flight + "/bookings").send()
                .expectStatus(200)
                .expectJsonList("$[*].fare", List.of("ECONOMY", "ECONOMY"));
    }

    @Test
    void oldBookingsAreEconomy() {
        long old = bookingRow(flight(newFlightNumber(), 10), passenger("Sara", "Berisha"), "CONFIRMED", "80.00");
        get("/api/bookings/" + old).send()
                .expectStatus(200)
                .expectJson("$.fare", "ECONOMY");
    }

    @Test
    void aFareThatDoesNotExistIsRefused() {
        long flight = flight(newFlightNumber(), 10);
        long passenger = passenger("Arta", "Hoxha");
        expectProblem(book(flight, passenger, ",\"fare\":\"FIRST\""), 400,
                "because FIRST is not one of ECONOMY, BUSINESS");
        book(flight, passenger, ",\"fare\":\"ECONOMY\"").expectStatus(201);
        database().expectRefused("a booking with the fare FIRST", "the fare is ECONOMY or BUSINESS",
                "UPDATE bookings SET fare = 'FIRST' WHERE flight_id = ?", flight);
        database().expectRefused("a booking whose fare is removed", "every booking has a fare",
                "UPDATE bookings SET fare = NULL WHERE flight_id = ?", flight);
    }

    @Test
    void economyLuggageWorksAsBefore() {
        long booking = booked("ECONOMY");
        piece(booking, 20, 0);
        piece(booking, 10, 56);
        get("/api/bookings/" + booking + "/luggage").send()
                .expectStatus(200)
                .expectJson("$.freeAllowanceKg", 23)
                .expectJson("$.totalFeeEur", 56);
    }

    @Test
    void businessHasTwiceTheAllowanceAndPaysHalfPerKilo() {
        long booking = booked("BUSINESS");
        piece(booking, 30, 0);
        piece(booking, 16, 0);
        piece(booking, 10, 40);
        get("/api/bookings/" + booking + "/luggage").send()
                .expectStatus(200)
                .expectJson("$.freeAllowanceKg", 46)
                .expectJson("$.totalWeightKg", 56)
                .expectJson("$.totalFeeEur", 40);
    }

    @Test
    void onePieceCanCrossTheBusinessAllowance() {
        long booking = booked("BUSINESS");
        piece(booking, 32, 0);
        piece(booking, 17, 12);
    }
}
