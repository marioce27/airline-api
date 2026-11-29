package tickets.stage4;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 4.1: a flight needs a number, a route and seats. */
class Ticket01Test extends Stage4Support {

    @Test
    void aFlightThatFollowsEveryRuleIsStillAccepted() {
        post("/api/flights").json(json(flight("AL4100"))).send()
                .expectStatus(201, "because this flight follows every rule")
                .expectJson("$.flightNumber", "AL4100");
        put("/api/flights/1").json(json(with(flight("AL101"), "totalSeats", 181))).send()
                .expectStatus(200, "because this body follows every rule")
                .expectJson("$.totalSeats", 181);
    }

    @Test
    void aFlightNumberIsTwoCapitalLettersAndThreeOrFourDigits() {
        post("/api/flights").json(json(flight("AL410"))).send()
                .expectStatus(201, "because AL410 is two capital letters followed by three digits");
        post("/api/flights").json(json(flight("AL4101"))).send()
                .expectStatus(201, "because AL4101 is two capital letters followed by four digits");
        for (Object bad : Arrays.asList("", "   ", "al411", "A4112", "AL41", "AL41133", "ALB411", "AL 411", "AL41X",
                null, MISSING)) {
            Response refused = post("/api/flights").json(json(with(flight("AL4199"), "flightNumber", bad))).send()
                    .expectStatus(400, "because the flightNumber (" + show(bad)
                            + ") is not two capital letters followed by 3 or 4 digits");
            if (bad instanceof String) {
                expectNoFlightWithNumber(bad, refused);
            }
        }
    }

    @Test
    void originIsThreeCapitalLetters() {
        for (Object bad : Arrays.asList("", "tia", "TI", "TIAA", "T1A", " TIA", null, MISSING)) {
            Response refused = post("/api/flights").json(json(with(flight("AL4120"), "origin", bad))).send()
                    .expectStatus(400, "because the origin (" + show(bad) + ") is not three capital letters");
            expectNoFlightWithNumber("AL4120", refused);
        }
    }

    @Test
    void destinationIsThreeCapitalLetters() {
        for (Object bad : Arrays.asList("", "vie", "VI", "VIEN", "V-E", null, MISSING)) {
            Response refused = post("/api/flights").json(json(with(flight("AL4130"), "destination", bad))).send()
                    .expectStatus(400, "because the destination (" + show(bad) + ") is not three capital letters");
            expectNoFlightWithNumber("AL4130", refused);
        }
    }

    @Test
    void theDepartureTimeIsRequired() {
        for (Object bad : Arrays.asList(null, MISSING)) {
            Response refused = post("/api/flights").json(json(with(flight("AL4140"), "departureTime", bad))).send()
                    .expectStatus(400, "because the departureTime is " + show(bad) + " and a flight needs one");
            expectNoFlightWithNumber("AL4140", refused);
        }
    }

    @Test
    void aFlightHasBetween1And850Seats() {
        post("/api/flights").json(json(with(flight("AL4150"), "totalSeats", 1))).send()
                .expectStatus(201, "because 1 seat is allowed (the limits themselves are valid)");
        post("/api/flights").json(json(with(flight("AL4151"), "totalSeats", 850))).send()
                .expectStatus(201, "because 850 seats is allowed (the limits themselves are valid)");
        for (int bad : List.of(0, -5, 851, 100000)) {
            Response refused = post("/api/flights").json(json(with(flight("AL4159"), "totalSeats", bad))).send()
                    .expectStatus(400, "because totalSeats must be between 1 and 850 and was " + bad);
            expectNoFlightWithNumber("AL4159", refused);
        }
    }

    @Test
    void severalMistakesAtOnceAreStill400() {
        Map<String, Object> body = flight("nope");
        body.put("origin", "t");
        body.put("totalSeats", 0);
        post("/api/flights").json(json(body)).send()
                .expectStatus(400, "because the flightNumber, the origin and totalSeats all break a rule");
    }

    @Test
    void aRefusedFlightIsNotStored() {
        int before = flightNumbers().size();
        Response refused = post("/api/flights").json(json(with(flight("AL4160"), "totalSeats", 0))).send()
                .expectStatus(400, "because totalSeats must be between 1 and 850 and was 0");
        int after = flightNumbers().size();
        if (after != before) {
            refused.fail(refused.request() + " was refused, so nothing should be stored. But GET /api/flights returned "
                    + before + " flights before the request and " + after + " after it.");
        }
    }

    @Test
    void replacingAFlightFollowsTheSameRules() {
        get("/api/flights/2").send().expectStatus(200).expectJson("$.flightNumber", "AL102");
        put("/api/flights/2").json(json(with(flight("AL102"), "totalSeats", 0))).send()
                .expectStatus(400, "because totalSeats must be between 1 and 850 and was 0");
        put("/api/flights/2").json(json(with(flight("AL102"), "flightNumber", "wrong"))).send()
                .expectStatus(400, "because the flightNumber (\"wrong\") is not two capital letters followed by"
                        + " 3 or 4 digits");
        put("/api/flights/2").json(json(with(flight("AL102"), "origin", null))).send()
                .expectStatus(400, "because the origin is null");
        get("/api/flights/2").send()
                .expectStatus(200)
                .expectJson("$.flightNumber", "AL102")
                .expectJson("$.origin", "VIE")
                .expectJson("$.destination", "TIA")
                .expectJson("$.totalSeats", 174);
    }
}
