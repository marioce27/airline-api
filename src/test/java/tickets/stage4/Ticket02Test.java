package tickets.stage4;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 4.2: a route goes from one airport of the airline to a different one. */
class Ticket02Test extends Stage4Support {

    private static Map<String, Object> route(String flightNumber, String origin, String destination) {
        return with(with(flight(flightNumber), "origin", origin), "destination", destination);
    }

    @Test
    void aRouteBetweenTwoDifferentKnownAirportsIsAccepted() {
        post("/api/flights").json(json(route("AL4200", "TIA", "HEL"))).send()
                .expectStatus(201, "because TIA and HEL are two different airports of the airline")
                .expectJson("$.origin", "TIA")
                .expectJson("$.destination", "HEL");
    }

    @Test
    void everyAirportOfTheAirlineCanBeUsed() {
        List<String> codes = List.of("FCO", "HEL", "IST", "TIA", "VIE");
        for (int i = 0; i < codes.size(); i++) {
            String origin = codes.get(i);
            String destination = codes.get((i + 1) % codes.size());
            post("/api/flights").json(json(route("AL421" + i, origin, destination))).send()
                    .expectStatus(201, "because " + origin + " and " + destination
                            + " are two different airports of the airline");
        }
    }

    @Test
    void aFlightCannotLandWhereItStarted() {
        Response refused = post("/api/flights").json(json(route("AL4220", "TIA", "TIA"))).send()
                .expectStatus(400, "because origin and destination are the same airport");
        expectNoFlightWithNumber("AL4220", refused);
    }

    @Test
    void theOriginMustBeAnAirportOfTheAirline() {
        get("/api/airports/JFK").send()
                .expectStatus(404, "because JFK is not one of the airline's airports");
        Response refused = post("/api/flights").json(json(route("AL4230", "JFK", "VIE"))).send()
                .expectStatus(400, "because the airline has no airport with the code JFK (see GET /api/airports)");
        expectNoFlightWithNumber("AL4230", refused);
    }

    @Test
    void theDestinationMustBeAnAirportOfTheAirline() {
        Response refused = post("/api/flights").json(json(route("AL4240", "TIA", "ZRH"))).send()
                .expectStatus(400, "because the airline has no airport with the code ZRH (see GET /api/airports)");
        expectNoFlightWithNumber("AL4240", refused);
    }

    @Test
    void replacingAFlightFollowsTheSameRules() {
        get("/api/flights/3").send().expectStatus(200).expectJson("$.flightNumber", "AL205");
        put("/api/flights/3").json(json(route("AL205", "FCO", "FCO"))).send()
                .expectStatus(400, "because origin and destination are the same airport");
        put("/api/flights/3").json(json(route("AL205", "TIA", "LHR"))).send()
                .expectStatus(400, "because the airline has no airport with the code LHR");
        put("/api/flights/3").json(json(route("AL205", "CDG", "FCO"))).send()
                .expectStatus(400, "because the airline has no airport with the code CDG");
        get("/api/flights/3").send()
                .expectStatus(200)
                .expectJson("$.origin", "TIA")
                .expectJson("$.destination", "FCO");
        put("/api/flights/3").json(json(route("AL205", "TIA", "IST"))).send()
                .expectStatus(200, "because TIA and IST are two different airports of the airline")
                .expectJson("$.destination", "IST");
    }
}
