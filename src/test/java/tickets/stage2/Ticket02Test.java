package tickets.stage2;

import org.junit.jupiter.api.Test;

/** Ticket 2.2: change a flight with PUT. */
class Ticket02Test extends Stage2Support {

    @Test
    void putReplacesTheFlightAndReturnsIt() {
        long id = createFlight("AL600", "TIA", "VIE", "2027-05-01T09:00:00", 150);
        put("/api/flights/" + id).json(flightJson("AL601", "TIA", "FCO", "2027-05-02T10:30:00", 180)).send()
                .expectStatus(200, "because flight " + id + " exists and was replaced")
                .expectJson("$.id", id)
                .expectJson("$.flightNumber", "AL601")
                .expectJson("$.origin", "TIA")
                .expectJson("$.destination", "FCO")
                .expectJson("$.departureTime", "2027-05-02T10:30:00")
                .expectJson("$.totalSeats", 180);
    }

    @Test
    void theChangeIsStored() {
        put("/api/flights/2").json(flightJson("AL102", "VIE", "TIA", "2027-03-01T13:45:00", 190)).send()
                .expectStatus(200, "because flight 2 exists and was replaced");
        get("/api/flights/2").send()
                .expectStatus(200)
                .expectJson("$.id", 2)
                .expectJson("$.departureTime", "2027-03-01T13:45:00")
                .expectJson("$.totalSeats", 190);
    }

    @Test
    void otherFlightsAreNotTouchedAndNothingIsAdded() {
        int before = get("/api/flights").send().expectStatus(200).<java.util.List<Object>>json("$").size();
        put("/api/flights/4").json(flightJson("AL310", "VIE", "HEL", "2027-03-02T09:55:00", 150)).send()
                .expectStatus(200, "because flight 4 exists and was replaced");
        get("/api/flights").send()
                .expectStatus(200)
                .expectJsonArraySize("$", before);
        get("/api/flights/1").send()
                .expectStatus(200)
                .expectJson("$.flightNumber", "AL101")
                .expectJson("$.departureTime", "2027-03-01T08:30:00");
    }

    @Test
    void putOnAFlightThatDoesNotExistIs404AndCreatesNothing() {
        put("/api/flights/5").json(flightJson("AL311", "HEL", "VIE", "2027-03-02T14:20:00", 144)).send()
                .expectStatus(200, "because flight 5 exists and was replaced");
        put("/api/flights/999").json(flightJson("AL999", "TIA", "VIE", "2027-06-01T08:00:00", 100)).send()
                .expectStatus(404, "because no flight has id 999 (PUT changes a flight, it never creates one here)");
        get("/api/flights/999").send()
                .expectStatus(404, "because the PUT to /api/flights/999 must not have created a flight");
    }

    @Test
    void theIdComesFromThePathNotFromTheBody() {
        put("/api/flights/3")
                .json("{\"id\":6,\"flightNumber\":\"AL206\",\"origin\":\"TIA\",\"destination\":\"FCO\","
                        + "\"departureTime\":\"2027-03-01T07:35:00\",\"totalSeats\":120}")
                .send()
                .expectStatus(200, "because flight 3 exists and was replaced")
                .expectJson("$.id", 3)
                .expectJson("$.flightNumber", "AL206");
        get("/api/flights/6").send()
                .expectStatus(200)
                .expectJson("$.flightNumber", "AL420");
    }
}
