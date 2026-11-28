package tickets.stage1;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.HttpTicketTest;
import tickets.support.Response;

/** Ticket 1.2: list all flights as JSON. */
class Ticket02Test extends HttpTicketTest {

    @Test
    void listReturns200AndJson() {
        get("/api/flights").send()
                .expectStatus(200)
                .expectContentType("application/json");
    }

    @Test
    void listContainsTheSixFlightsOfTheTimetableInIdOrder() {
        get("/api/flights").send()
                .expectStatus(200)
                .expectJsonArraySize("$", 6)
                .expectJsonList("$[*].id", List.of(1, 2, 3, 4, 5, 6))
                .expectJsonList("$[*].flightNumber", List.of("AL101", "AL102", "AL205", "AL310", "AL311", "AL420"));
    }

    @Test
    void everyFieldOfTheFirstFlightIsThere() {
        get("/api/flights").send()
                .expectStatus(200)
                .expectJson("$[0].id", 1)
                .expectJson("$[0].flightNumber", "AL101")
                .expectJson("$[0].origin", "TIA")
                .expectJson("$[0].destination", "VIE")
                .expectJson("$[0].totalSeats", 180);
    }

    @Test
    void originsDestinationsAndSeatsMatchTheTimetable() {
        get("/api/flights").send()
                .expectStatus(200)
                .expectJsonList("$[*].origin", List.of("TIA", "VIE", "TIA", "VIE", "HEL", "TIA"))
                .expectJsonList("$[*].destination", List.of("VIE", "TIA", "FCO", "HEL", "VIE", "IST"))
                .expectJsonList("$[*].totalSeats", List.of(180, 174, 120, 150, 144, 200));
    }

    @Test
    void departureTimeIsADateAndTimeInIsoFormat() {
        Response response = get("/api/flights").send().expectStatus(200);
        Object first = response.json("$[0].departureTime");
        if (!(first instanceof String)) {
            response.fail(response.request() + " should return departureTime as text such as \"2027-03-01T08:30:00\""
                    + " (this is what a date-and-time value becomes in JSON), but it was " + first
                    + ". Check which Java type the field has.");
        }
        response.expectJsonList("$[*].departureTime", List.of(
                "2027-03-01T08:30:00", "2027-03-01T12:15:00", "2027-03-01T07:05:00",
                "2027-03-02T09:40:00", "2027-03-02T14:20:00", "2027-02-28T22:50:00"));
    }
}
