package tickets.stage4;

import java.util.Map;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 4.4: every error looks the same. */
class Ticket04Test extends Stage4Support {

    @Test
    void aFlightThatDoesNotExist() {
        get("/api/flights/1").send().expectStatus(200);
        expectProblem(get("/api/flights/9999").send(), 404, "because no flight has id 9999");
        expectProblem(put("/api/flights/9999").json(json(flight("AL4400"))).send(), 404,
                "because no flight has id 9999");
        expectProblem(patch("/api/flights/9999").json("{\"status\":\"CANCELLED\"}").send(), 404,
                "because no flight has id 9999");
        expectProblem(delete("/api/flights/9999").send(), 404, "because no flight has id 9999");
    }

    @Test
    void aPassengerThatDoesNotExist() {
        get("/api/passengers").send().expectStatus(200);
        expectProblem(get("/api/passengers/9999").send(), 404, "because no passenger has id 9999");
        expectProblem(put("/api/passengers/9999").json(json(passenger("PA4410000"))).send(), 404,
                "because no passenger has id 9999");
        expectProblem(delete("/api/passengers/9999").send(), 404, "because no passenger has id 9999");
    }

    @Test
    void anAirportThatDoesNotExist() {
        get("/api/airports/TIA").send().expectStatus(200);
        expectProblem(get("/api/airports/XXX").send(), 404, "because the airline has no airport XXX");
        expectProblem(get("/api/airports/XXX/departures").send(), 404, "because the airline has no airport XXX");
    }

    @Test
    void aSearchThatMakesNoSense() {
        get("/api/flights").param("sort", "departureTime").send().expectStatus(200);
        expectProblem(get("/api/flights").param("sort", "price").send(), 400,
                "because \"price\" is not a field you can sort by");
        expectProblem(get("/api/flights").param("order", "sideways").send(), 400,
                "because the order is asc or desc");
        expectProblem(get("/api/flights").param("limit", 0).send(), 400, "because the limit must be 1 or more");
    }

    @Test
    void aFlightThatBreaksTwoRulesNamesBothFields() {
        Map<String, Object> body = with(with(flight("AL4420"), "flightNumber", "nope"), "totalSeats", 0);
        Response refused = expectProblem(post("/api/flights").json(json(body)).send(), 400,
                "because the flightNumber and totalSeats break a rule");
        expectFieldErrors(refused, "flightNumber", "totalSeats");
    }

    @Test
    void aFlightThatBreaksOneRuleNamesOnlyThatField() {
        Response refused = expectProblem(
                post("/api/flights").json(json(with(flight("AL4430"), "origin", "tirana"))).send(), 400,
                "because the origin is not three capital letters");
        expectFieldErrors(refused, "origin");
        Response replaced = expectProblem(
                put("/api/flights/1").json(json(with(flight("AL101"), "departureTime", null))).send(), 400,
                "because the departureTime is null");
        expectFieldErrors(replaced, "departureTime");
    }

    @Test
    void aPassengerThatBreaksRulesNamesTheFields() {
        Map<String, Object> body = with(with(passenger("PA4440000"), "email", "not-an-email"), "firstName", "");
        Response refused = expectProblem(post("/api/passengers").json(json(body)).send(), 400,
                "because the email and the firstName break a rule");
        expectFieldErrors(refused, "email", "firstName");
    }

    @Test
    void aRouteThatBreaksARuleOfTicket42() {
        Map<String, Object> body = with(with(flight("AL4450"), "origin", "VIE"), "destination", "VIE");
        expectProblem(post("/api/flights").json(json(body)).send(), 400,
                "because origin and destination are the same airport");
        expectProblem(post("/api/flights").json(json(with(flight("AL4451"), "destination", "JFK"))).send(), 400,
                "because the airline has no airport with the code JFK");
    }

    @Test
    void requestsThatSpringRefusesBeforeYourCodeRuns() {
        expectProblem(post("/api/flights").json("{ this is not JSON").send(), 400,
                "because the body is not valid JSON");
        expectProblem(patch("/api/flights/1").json("{\"status\":\"FLYING\"}").send(), 400,
                "because FLYING is not one of SCHEDULED, CANCELLED");
        expectProblem(get("/api/flights/abc").send(), 400, "because \"abc\" is not a number");
    }

    @Test
    void successfulAnswersDoNotChange() {
        get("/api/flights/1").send()
                .expectStatus(200)
                .expectContentType("application/json")
                .expectJson("$.flightNumber", "AL101")
                .expectJsonMissing("$.title");
    }
}
