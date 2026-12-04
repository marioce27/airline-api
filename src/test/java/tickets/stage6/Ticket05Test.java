package tickets.stage6;

import java.util.List;
import java.util.OptionalLong;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 6.5: the passenger manifest of a flight. */
class Ticket05Test extends Stage6Support {

    @Test
    void theManifestListsTheFlightAndItsPassengers() {
        long flight = flight(newFlightNumber(), "HEL", "IST", 50, "SCHEDULED");
        String number = flightNumberOf(flight);
        long arta = passenger("Arta", "Hoxha", "AB1234567");
        long luca = passenger("Luca", "Rossi", "IT2222222");
        long artaBooking = confirmed(flight, arta);
        long lucaBooking = confirmed(flight, luca);
        luggageRow(artaBooking, 20, "0");
        luggageRow(artaBooking, 9, "48");
        get("/api/flights/" + flight + "/manifest").send()
                .expectStatus(200)
                .expectContentType("application/json")
                .expectJson("$.flightId", flight)
                .expectJson("$.flightNumber", number)
                .expectJson("$.origin", "HEL")
                .expectJson("$.destination", "IST")
                .expectJson("$.departureTime", "2027-11-05T09:00:00")
                .expectJson("$.passengerCount", 2)
                .expectJsonArraySize("$.passengers", 2)
                .expectJson("$.passengers[0].bookingId", artaBooking)
                .expectJson("$.passengers[0].passengerId", arta)
                .expectJson("$.passengers[0].firstName", "Arta")
                .expectJson("$.passengers[0].lastName", "Hoxha")
                .expectJson("$.passengers[0].passportMasked", "*****4567")
                .expectJson("$.passengers[0].luggagePieces", 2)
                .expectJson("$.passengers[0].luggageWeightKg", 29)
                .expectJson("$.passengers[1].bookingId", lucaBooking)
                .expectJson("$.passengers[1].lastName", "Rossi")
                .expectJson("$.passengers[1].passportMasked", "*****2222")
                .expectJson("$.passengers[1].luggagePieces", 0)
                .expectJson("$.passengers[1].luggageWeightKg", 0)
                .expectJsonMissing("$.passengers[0].passportNumber");
    }

    @Test
    void onlyConfirmedBookingsAreOnTheManifest() {
        long flight = flight(50);
        long confirmedBooking = confirmed(flight, passenger("Arta", "Hoxha"));
        bookingRow(flight, passenger("Luca", "Rossi"), "STANDBY", "100.00");
        bookingRow(flight, passenger("Sara", "Berisha"), "CANCELLED", "100.00");
        long later = confirmed(flight, passenger("Elif", "Kaya"));
        Response manifest = get("/api/flights/" + flight + "/manifest").send()
                .expectStatus(200)
                .expectJson("$.passengerCount", 2)
                .expectJsonList("$.passengers[*].lastName", List.of("Hoxha", "Kaya"));
        if (!ids(manifest, "$.passengers[*].bookingId").equals(List.of(confirmedBooking, later))) {
            manifest.fail(manifest.request() + " should list the two CONFIRMED bookings " + List.of(confirmedBooking,
                    later) + " and leave out the STANDBY and the CANCELLED one, but listed the bookings "
                    + ids(manifest, "$.passengers[*].bookingId") + ".");
        }
        long second = flight(50);
        confirmed(second, passenger("Mikko", "Virtanen"));
        long leaving = confirmed(second, passenger("Jonas", "Lind"));
        post("/api/bookings/" + leaving + "/cancel").send().expectStatus(200);
        get("/api/flights/" + second + "/manifest").send()
                .expectStatus(200)
                .expectJson("$.passengerCount", 1)
                .expectJsonList("$.passengers[*].lastName", List.of("Virtanen"));
    }

    @Test
    void theManifestIsSortedByLastNameThenFirstNameThenBooking() {
        long flight = flight(50);
        long rossiMarco = confirmed(flight, passenger("Marco", "Rossi"));
        long hoxha = confirmed(flight, passenger("Arta", "Hoxha"));
        long rossiAnnaFirst = confirmed(flight, passenger("Anna", "Rossi"));
        long berisha = confirmed(flight, passenger("Sara", "Berisha"));
        long rossiAnnaSecond = confirmed(flight, passenger("Anna", "Rossi"));
        Response manifest = get("/api/flights/" + flight + "/manifest").send().expectStatus(200);
        List<Long> expected = List.of(berisha, hoxha, rossiAnnaFirst, rossiAnnaSecond, rossiMarco);
        if (!ids(manifest, "$.passengers[*].bookingId").equals(expected)) {
            manifest.fail(manifest.request() + " should list the bookings in the order " + expected
                    + " (Berisha Sara, Hoxha Arta, Rossi Anna, Rossi Anna, Rossi Marco: by last name, then first"
                    + " name, then booking id), but listed them as " + ids(manifest, "$.passengers[*].bookingId")
                    + ".");
        }
    }

    @Test
    void aFlightWithoutBookingsHasAnEmptyManifest() {
        long flight = flight(50);
        get("/api/flights/" + flight + "/manifest").send()
                .expectStatus(200)
                .expectJson("$.flightId", flight)
                .expectJson("$.passengerCount", 0)
                .expectJsonArraySize("$.passengers", 0);
        expectProblem(get("/api/flights/999999/manifest").send(), 404, "because no flight has id 999999");
    }

    @Test
    void theManifestOfABigFlightNeedsOnlyAFewQueries() {
        long flight = flight(200);
        for (int i = 0; i < 30; i++) {
            long passenger = passenger("Traveller", String.format("Name%02d", i));
            long booking = bookingRow(flight, passenger, "CONFIRMED", "100.00");
            luggageRow(booking, 10 + (i % 5), "0");
            luggageRow(booking, 12, "0");
        }
        Response[] answer = new Response[1];
        OptionalLong statements = database().statementsWhile(
                () -> answer[0] = get("/api/flights/" + flight + "/manifest").send());
        answer[0].expectStatus(200)
                .expectJson("$.passengerCount", 30)
                .expectJsonArraySize("$.passengers", 30)
                .expectJson("$.passengers[0].lastName", "Name00")
                .expectJson("$.passengers[0].luggagePieces", 2)
                .expectJson("$.passengers[0].luggageWeightKg", 22)
                .expectJson("$.passengers[29].lastName", "Name29")
                .expectJson("$.passengers[29].luggageWeightKg", 26);
        expectAtMostStatements(statements, 6, "GET /api/flights/" + flight + "/manifest (a flight with 30 passengers)",
                "Your code asks the database again for every passenger or every booking: the N+1 problem. Fetch"
                        + " the bookings together with their passengers in one query, and the luggage numbers in"
                        + " one more.");
    }
}
