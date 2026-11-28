package tickets.stage2;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 2.4: remove a flight with DELETE. */
class Ticket04Test extends Stage2Support {

    @Test
    void deleteReturns204WithoutABody() {
        long id = createFlight("AL800", "TIA", "VIE", "2027-07-01T08:00:00", 150);
        Response deleted = delete("/api/flights/" + id).send()
                .expectStatus(204, "because flight " + id + " existed and was removed");
        if (!deleted.body().isEmpty()) {
            deleted.fail(deleted.request() + " should return 204 with an empty body, but the body was: "
                    + deleted.body());
        }
    }

    @Test
    void aRemovedFlightIsGone() {
        long id = createFlight("AL801", "VIE", "IST", "2027-07-02T08:00:00", 150);
        delete("/api/flights/" + id).send()
                .expectStatus(204, "because flight " + id + " existed and was removed");
        get("/api/flights/" + id).send()
                .expectStatus(404, "because flight " + id + " was removed");
        Response list = get("/api/flights").send().expectStatus(200);
        List<Object> numbers = list.json("$[*].flightNumber");
        if (numbers.contains("AL801")) {
            list.fail(list.request() + " should no longer contain the removed flight AL801, but it did.");
        }
    }

    @Test
    void removingAFlightLeavesTheOthersAlone() {
        delete("/api/flights/3").send()
                .expectStatus(204, "because flight 3 existed and was removed");
        get("/api/flights/3").send().expectStatus(404, "because flight 3 was removed");
        get("/api/flights/1").send().expectStatus(200).expectJson("$.flightNumber", "AL101");
        get("/api/flights/2").send().expectStatus(200).expectJson("$.flightNumber", "AL102");
        get("/api/flights/4").send().expectStatus(200).expectJson("$.flightNumber", "AL310");
    }

    @Test
    void deletingTheSameFlightTwiceGives404TheSecondTime() {
        long id = createFlight("AL802", "FCO", "HEL", "2027-07-03T08:00:00", 150);
        delete("/api/flights/" + id).send()
                .expectStatus(204, "because flight " + id + " existed and was removed");
        delete("/api/flights/" + id).send()
                .expectStatus(404, "because flight " + id + " was already removed");
    }

    @Test
    void deletingAFlightThatNeverExistedIs404() {
        long id = createFlight("AL803", "HEL", "TIA", "2027-07-04T08:00:00", 150);
        delete("/api/flights/" + id).send()
                .expectStatus(204, "because flight " + id + " existed and was removed");
        delete("/api/flights/999").send()
                .expectStatus(404, "because no flight has id 999");
    }

    @Test
    void theIdOfARemovedFlightIsNeverGivenOutAgain() {
        long first = createFlight("AL804", "TIA", "FCO", "2027-07-05T08:00:00", 150);
        long second = createFlight("AL805", "TIA", "HEL", "2027-07-05T09:00:00", 150);
        delete("/api/flights/" + second).send()
                .expectStatus(204, "because flight " + second + " existed and was removed");
        Response created = post("/api/flights")
                .json(flightJson("AL806", "TIA", "IST", "2027-07-05T10:00:00", 150)).send()
                .expectStatus(201, "because a new flight was created");
        long third = idOf(created);
        if (third == second || third == first) {
            created.fail(created.request() + " should give the new flight an id that was never used before, but it got id "
                    + third + ". Flight " + second + " was removed just before, and its id must not come back:"
                    + " an old link to /api/flights/" + second + " would silently show a different flight.");
        }
    }

    @Test
    void aRemovedFlightLeavesTheDeparturesBoard() {
        get("/api/airports/TIA/departures").send()
                .expectStatus(200, "because the departures board of ticket 1.6 must keep working");
        long id = createFlight("AL807", "TIA", "VIE", "2027-07-06T08:00:00", 150);
        Response before = get("/api/airports/TIA/departures").send().expectStatus(200);
        List<Object> numbersBefore = before.json("$[*].flightNumber");
        if (!numbersBefore.contains("AL807")) {
            before.fail(before.request() + " should contain the new flight AL807 that leaves from TIA,"
                    + " but returned the flights " + numbersBefore + ". Do the airports read the same flight data"
                    + " as the flight endpoints?");
        }
        delete("/api/flights/" + id).send()
                .expectStatus(204, "because flight " + id + " existed and was removed");
        Response after = get("/api/airports/TIA/departures").send().expectStatus(200);
        List<Object> numbersAfter = after.json("$[*].flightNumber");
        if (numbersAfter.contains("AL807")) {
            after.fail(after.request() + " should no longer contain the removed flight AL807, but it did.");
        }
    }
}
