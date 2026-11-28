package tickets.stage1;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.HttpTicketTest;

/** Ticket 1.5: sort the flight list and limit its length. */
class Ticket05Test extends HttpTicketTest {

    @Test
    void sortByDepartureTime() {
        get("/api/flights").param("sort", "departureTime").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(6, 3, 1, 2, 4, 5));
    }

    @Test
    void sortByTotalSeatsDescending() {
        get("/api/flights").param("sort", "totalSeats").param("order", "desc").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(6, 1, 2, 4, 5, 3));
    }

    @Test
    void sortByFlightNumberInBothDirections() {
        get("/api/flights").param("sort", "flightNumber").param("order", "asc").send()
                .expectStatus(200)
                .expectJsonList("$[*].flightNumber", List.of("AL101", "AL102", "AL205", "AL310", "AL311", "AL420"));
        get("/api/flights").param("sort", "flightNumber").param("order", "desc").send()
                .expectStatus(200)
                .expectJsonList("$[*].flightNumber", List.of("AL420", "AL311", "AL310", "AL205", "AL102", "AL101"));
    }

    @Test
    void orderAloneAppliesToTheDefaultSortById() {
        get("/api/flights").param("order", "desc").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(6, 5, 4, 3, 2, 1));
    }

    @Test
    void limitKeepsOnlyTheFirstFlightsAfterSorting() {
        get("/api/flights").param("sort", "departureTime").param("limit", 2).send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(6, 3));
        get("/api/flights").param("limit", 4).send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(1, 2, 3, 4));
        get("/api/flights").param("limit", 50).send()
                .expectStatus(200, "because a limit larger than the list simply returns everything")
                .expectJsonArraySize("$", 6);
    }

    @Test
    void sortingWorksTogetherWithTheFiltersOfTicket4() {
        get("/api/flights").param("origin", "TIA").param("sort", "departureTime").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(6, 3, 1));
        get("/api/flights").param("origin", "TIA").param("sort", "totalSeats").param("order", "desc")
                .param("limit", 1).send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(6));
    }

    @Test
    void anUnknownSortValueIs400() {
        get("/api/flights").param("sort", "departureTime").send().expectStatus(200);
        get("/api/flights").param("sort", "price").send()
                .expectStatus(400, "because \"price\" is not one of id, flightNumber, departureTime, totalSeats");
    }

    @Test
    void anUnknownOrderValueIs400() {
        get("/api/flights").param("order", "desc").send()
                .expectStatus(200)
                .expectJson("$[0].id", 6);
        get("/api/flights").param("order", "upwards").send()
                .expectStatus(400, "because order must be asc or desc");
    }

    @Test
    void aLimitBelowOneIs400() {
        get("/api/flights").param("limit", 3).send().expectStatus(200).expectJsonArraySize("$", 3);
        get("/api/flights").param("limit", 0).send()
                .expectStatus(400, "because a limit below 1 makes no sense");
        get("/api/flights").param("limit", -5).send()
                .expectStatus(400, "because a limit below 1 makes no sense");
    }
}
