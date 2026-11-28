package tickets.stage2;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 2.1: add a flight. */
class Ticket01Test extends Stage2Support {

    @Test
    void addingAFlightReturns201AndTheStoredFlight() {
        post("/api/flights").json(flightJson("AL500", "TIA", "HEL", "2027-04-10T06:45:00", 160)).send()
                .expectStatus(201, "because a new flight was created")
                .expectContentType("application/json")
                .expectJson("$.flightNumber", "AL500")
                .expectJson("$.origin", "TIA")
                .expectJson("$.destination", "HEL")
                .expectJson("$.departureTime", "2027-04-10T06:45:00")
                .expectJson("$.totalSeats", 160);
    }

    @Test
    void theServerChoosesAnIdThatNoOtherFlightHas() {
        Response first = post("/api/flights").json(flightJson("AL501", "VIE", "FCO", "2027-04-11T10:00:00", 150))
                .send().expectStatus(201, "because a new flight was created");
        Response second = post("/api/flights").json(flightJson("AL502", "FCO", "VIE", "2027-04-11T15:30:00", 150))
                .send().expectStatus(201, "because a new flight was created");
        long firstId = idOf(first);
        long secondId = idOf(second);
        if (firstId >= 1 && firstId <= 6) {
            first.fail(first.request() + " should give the new flight an id no other flight has, but it got id "
                    + firstId + ", which belongs to a flight of the timetable.");
        }
        if (firstId == secondId) {
            second.fail("Two flights added one after the other should get different ids, but both got id "
                    + firstId + ".");
        }
    }

    @Test
    void theLocationHeaderIsTheAddressOfTheNewFlight() {
        Response created = post("/api/flights").json(flightJson("AL503", "HEL", "IST", "2027-04-12T08:20:00", 170))
                .send().expectStatus(201, "because a new flight was created");
        long id = idOf(created);
        String location = created.header("Location");
        if (location == null) {
            created.fail(created.request() + " should return a Location header with the address of the new flight"
                    + " (/api/flights/" + id + "), but the response had no Location header.");
        }
        if (!location.endsWith("/api/flights/" + id)) {
            created.fail(created.request() + " should return the Location header /api/flights/" + id
                    + " (the address of the new flight), but returned Location: " + location + ".");
        }
        get("/api/flights/" + id).send()
                .expectStatus(200, "because that is the address the Location header pointed to")
                .expectJson("$.flightNumber", "AL503");
    }

    @Test
    void theNewFlightCanBeFetchedAndIsInTheList() {
        long id = createFlight("AL504", "IST", "TIA", "2027-04-13T19:05:00", 200);
        get("/api/flights/" + id).send()
                .expectStatus(200, "because flight " + id + " was just added")
                .expectJson("$.id", id)
                .expectJson("$.flightNumber", "AL504")
                .expectJson("$.origin", "IST")
                .expectJson("$.totalSeats", 200);
        Response list = get("/api/flights").send().expectStatus(200);
        List<Object> numbers = list.json("$[*].flightNumber");
        if (!numbers.contains("AL504")) {
            list.fail(list.request() + " should contain the flight AL504 that was just added, but returned the flights "
                    + numbers + ".");
        }
        get("/api/flights").param("origin", "IST").send()
                .expectStatus(200)
                .expectJsonList("$[*].flightNumber", List.of("AL504"));
    }

    @Test
    void anIdSentByTheClientIsIgnored() {
        Response created = post("/api/flights")
                .json("{\"id\":1,\"flightNumber\":\"AL505\",\"origin\":\"FCO\",\"destination\":\"HEL\","
                        + "\"departureTime\":\"2027-04-14T12:00:00\",\"totalSeats\":120}")
                .send().expectStatus(201, "because a new flight was created (the id in the body is simply ignored)");
        long id = idOf(created);
        if (id == 1) {
            created.fail(created.request() + " should ignore the id in the body and choose its own,"
                    + " but the new flight got id 1.");
        }
        get("/api/flights/1").send()
                .expectStatus(200)
                .expectJson("$.flightNumber", "AL101");
    }

    @Test
    void theTimetableOfStage1IsStillThere() {
        get("/api/flights").send()
                .expectStatus(200)
                .expectJson("$[0].flightNumber", "AL101")
                .expectJson("$[5].flightNumber", "AL420");
    }
}
