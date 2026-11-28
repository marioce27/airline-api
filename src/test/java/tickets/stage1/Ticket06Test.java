package tickets.stage1;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.HttpTicketTest;

/** Ticket 1.6: airports, and the departures board of one airport. */
class Ticket06Test extends HttpTicketTest {

    @Test
    void listOfAirportsSortedByCode() {
        get("/api/airports").send()
                .expectStatus(200)
                .expectContentType("application/json")
                .expectJsonList("$[*].code", List.of("FCO", "HEL", "IST", "TIA", "VIE"));
    }

    @Test
    void oneAirportByCode() {
        get("/api/airports/HEL").send()
                .expectStatus(200, "because HEL is one of the airports")
                .expectJson("$.code", "HEL")
                .expectJson("$.name", "Helsinki Airport")
                .expectJson("$.city", "Helsinki")
                .expectJson("$.country", "Finland");
        get("/api/airports/TIA").send()
                .expectStatus(200, "because TIA is one of the airports")
                .expectJson("$.city", "Tirana")
                .expectJson("$.country", "Albania");
    }

    @Test
    void theCodeInThePathMayBeLowerCase() {
        get("/api/airports/vie").send()
                .expectStatus(200, "because airport codes are matched without looking at upper or lower case")
                .expectJson("$.code", "VIE");
    }

    @Test
    void anUnknownAirportIs404() {
        get("/api/airports/HEL").send().expectStatus(200, "because HEL is one of the airports");
        get("/api/airports/XXX").send().expectStatus(404, "because no airport has the code XXX");
    }

    @Test
    void departuresBoardIsSortedByDepartureTime() {
        get("/api/airports/TIA/departures").send()
                .expectStatus(200, "because TIA is one of the airports")
                .expectJsonList("$[*].flightNumber", List.of("AL420", "AL205", "AL101"))
                .expectJson("$[0].destination", "IST")
                .expectJson("$[0].departureTime", "2027-02-28T22:50:00");
        get("/api/airports/vie/departures").send()
                .expectStatus(200, "because airport codes are matched without looking at upper or lower case")
                .expectJsonList("$[*].flightNumber", List.of("AL102", "AL310"));
    }

    @Test
    void anAirportWithoutDeparturesHasAnEmptyBoard() {
        get("/api/airports/IST/departures").send()
                .expectStatus(200, "with an empty list, because IST exists but no flight leaves from it")
                .expectJsonArraySize("$", 0);
    }

    @Test
    void theDeparturesBoardOfAnUnknownAirportIs404() {
        get("/api/airports/TIA/departures").send().expectStatus(200, "because TIA is one of the airports");
        get("/api/airports/XXX/departures").send()
                .expectStatus(404, "because no airport has the code XXX");
    }

    @Test
    void theFlightEndpointsStillWork() {
        get("/api/flights").send()
                .expectStatus(200, "because the earlier tickets must keep working")
                .expectJsonArraySize("$", 6);
    }
}
