package tickets.stage4;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 4.5: no two flights with the same number. */
class Ticket05Test extends Stage4Support {

    private void expectExactlyOne(String flightNumber, Response after) {
        List<Object> numbers = flightNumbers();
        long count = numbers.stream().filter(flightNumber::equals).count();
        if (count != 1) {
            after.fail("After " + after.request() + ", GET /api/flights should contain exactly one flight with the"
                    + " number " + flightNumber + ", but it contains " + count + ". The numbers were " + numbers + ".");
        }
    }

    @Test
    void aNumberOfTheTimetableCannotBeUsedAgain() {
        Response refused = post("/api/flights").json(json(flight("AL101"))).send()
                .expectStatus(409, "because the timetable already has a flight AL101");
        expectExactlyOne("AL101", refused);
    }

    @Test
    void aNumberAddedEarlierCannotBeUsedAgain() {
        post("/api/flights").json(json(flight("AL4510"))).send()
                .expectStatus(201, "because no flight has the number AL4510 yet");
        Response refused = post("/api/flights").json(json(with(flight("AL4510"), "destination", "HEL"))).send()
                .expectStatus(409, "because a flight AL4510 was added a moment ago");
        expectExactlyOne("AL4510", refused);
    }

    @Test
    void aFlightCannotTakeTheNumberOfAnotherFlight() {
        get("/api/flights/2").send().expectStatus(200).expectJson("$.flightNumber", "AL102");
        put("/api/flights/2").json(json(flight("AL310"))).send()
                .expectStatus(409, "because AL310 is the number of another flight (id 4)");
        get("/api/flights/2").send()
                .expectStatus(200)
                .expectJson("$.flightNumber", "AL102")
                .expectJson("$.origin", "VIE");
    }

    @Test
    void aFlightMayKeepItsOwnNumber() {
        put("/api/flights/5").json(json(with(with(with(flight("AL311"), "origin", "HEL"), "destination", "VIE"),
                        "totalSeats", 160))).send()
                .expectStatus(200, "because flight 5 keeps its own number AL311, which is no duplicate")
                .expectJson("$.flightNumber", "AL311")
                .expectJson("$.totalSeats", 160);
    }

    @Test
    void theNumberOfARemovedFlightIsFreeAgain() {
        long id = createFlight(flight("AL4540"));
        delete("/api/flights/" + id).send().expectStatus(204);
        post("/api/flights").json(json(flight("AL4540"))).send()
                .expectStatus(201, "because the only flight AL4540 was removed, so the number is free again");
    }

    @Test
    void afterARenameTheOldNumberIsFreeAndTheNewOneIsTaken() {
        long id = createFlight(flight("AL4550"));
        put("/api/flights/" + id).json(json(flight("AL4551"))).send()
                .expectStatus(200, "because no other flight has the number AL4551")
                .expectJson("$.flightNumber", "AL4551");
        post("/api/flights").json(json(flight("AL4551"))).send()
                .expectStatus(409, "because flight " + id + " now has the number AL4551");
        post("/api/flights").json(json(flight("AL4550"))).send()
                .expectStatus(201, "because flight " + id + " was renamed to AL4551, so AL4550 is free again");
    }

    @Test
    void theConflictUsesTheErrorFormatOfTicket44() {
        expectProblem(post("/api/flights").json(json(flight("AL205"))).send(), 409,
                "because the timetable already has a flight AL205");
    }

    @Test
    void aBodyThatBreaksARuleIsStill400() {
        post("/api/flights").json(json(with(flight("AL420"), "totalSeats", 0))).send()
                .expectStatus(400, "because totalSeats must be between 1 and 850 (a body that breaks a rule is"
                        + " refused before the number is looked up)");
    }
}
