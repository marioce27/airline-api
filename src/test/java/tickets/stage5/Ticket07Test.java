package tickets.stage5;

import java.util.List;
import java.util.OptionalLong;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/**
 * Ticket 5.7: the timetable comes in pages.
 *
 * This class keeps the flights table at the six flights of the timetable, except inside single
 * tests that clean up after themselves, so the page numbers below stay true in any order.
 */
class Ticket07Test extends Stage5Support {

    private static void expectPage(Response page, int number, int size, long totalElements, int totalPages) {
        page.expectStatus(200)
                .expectContentType("application/json")
                .expectJson("$.page", number)
                .expectJson("$.size", size)
                .expectJson("$.totalElements", totalElements)
                .expectJson("$.totalPages", totalPages);
    }

    private void removeFlightsAbove6() {
        database().run("removing the flights this test added", "DELETE FROM flights WHERE id > 6");
    }

    @Test
    void theFirstPageHasFiveFlightsInOrderOfDeparture() {
        Response page = get("/api/timetable").send();
        expectPage(page, 0, 5, 6, 2);
        page.expectJsonList("$.content[*].flightNumber", List.of("AL420", "AL205", "AL101", "AL102", "AL310"))
                .expectJson("$.content[0].id", 6)
                .expectJson("$.content[0].origin", "TIA")
                .expectJson("$.content[0].destination", "IST")
                .expectJson("$.content[0].departureTime", "2027-02-28T22:50:00")
                .expectJson("$.content[0].totalSeats", 200)
                .expectJson("$.content[0].status", "SCHEDULED");
    }

    @Test
    void theSecondPageHasTheRest() {
        Response page = get("/api/timetable").param("page", 1).send();
        expectPage(page, 1, 5, 6, 2);
        page.expectJsonList("$.content[*].flightNumber", List.of("AL311"));
    }

    @Test
    void theSizeOfAPageCanBeChosen() {
        Response second = get("/api/timetable").param("page", 1).param("size", 2).send();
        expectPage(second, 1, 2, 6, 3);
        second.expectJsonList("$.content[*].flightNumber", List.of("AL101", "AL102"));
        Response all = get("/api/timetable").param("size", 50).send();
        expectPage(all, 0, 50, 6, 1);
        all.expectJsonArraySize("$.content", 6);
        Response four = get("/api/timetable").param("size", 4).send();
        expectPage(four, 0, 4, 6, 2);
    }

    @Test
    void aPageBehindTheLastOneIsEmptyButNotAnError() {
        Response page = get("/api/timetable").param("page", 7).send();
        expectPage(page, 7, 5, 6, 2);
        page.expectJsonArraySize("$.content", 0);
    }

    @Test
    void theFiltersOfTheSearchWorkOnPagesToo() {
        Response fromTirana = get("/api/timetable").param("origin", "TIA").param("size", 2).send();
        expectPage(fromTirana, 0, 2, 3, 2);
        fromTirana.expectJsonList("$.content[*].flightNumber", List.of("AL420", "AL205"));
        Response rest = get("/api/timetable").param("origin", "tia").param("size", 2).param("page", 1).send();
        expectPage(rest, 1, 2, 3, 2);
        rest.expectJsonList("$.content[*].flightNumber", List.of("AL101"));
        Response toVienna = get("/api/timetable").param("destination", "VIE").param("status", "SCHEDULED").send();
        expectPage(toVienna, 0, 5, 2, 1);
        toVienna.expectJsonList("$.content[*].flightNumber", List.of("AL101", "AL311"));
        Response none = get("/api/timetable").param("status", "CANCELLED").send();
        expectPage(none, 0, 5, 0, 0);
        none.expectJsonArraySize("$.content", 0);
    }

    @Test
    void flightsWithTheSameDepartureTimeComeInOrderOfTheirId() {
        try {
            long a = insertFlight("AL5750", "HEL", "IST", "2027-02-01 06:00:00", 150, "SCHEDULED");
            long b = insertFlight("AL5751", "IST", "HEL", "2027-02-01 06:00:00", 150, "SCHEDULED");
            long c = insertFlight("AL5752", "FCO", "HEL", "2027-02-01 06:00:00", 150, "SCHEDULED");
            Response page = get("/api/timetable").param("size", 3).send();
            expectPage(page, 0, 3, 9, 3);
            page.expectJsonList("$.content[*].id", List.of(a, b, c));
        } finally {
            removeFlightsAbove6();
        }
    }

    @Test
    void aNewFlightAppearsOnItsPage() {
        try {
            post("/api/flights").json(flightJson("AL5760", "TIA", "HEL", "2027-12-24T18:00:00", 160)).send()
                    .expectStatus(201);
            Response last = get("/api/timetable").param("page", 1).send();
            expectPage(last, 1, 5, 7, 2);
            last.expectJsonList("$.content[*].flightNumber", List.of("AL311", "AL5760"));
        } finally {
            removeFlightsAbove6();
        }
    }

    @Test
    void pageAndSizeMustMakeSense() {
        get("/api/timetable").send().expectStatus(200);
        expectProblem(get("/api/timetable").param("page", -1).send(), 400, "because a page number cannot be negative");
        expectProblem(get("/api/timetable").param("size", 0).send(), 400, "because a page needs at least 1 flight");
        expectProblem(get("/api/timetable").param("size", 51).send(), 400,
                "because 50 is the largest page a client may ask for");
        expectProblem(get("/api/timetable").param("size", "many").send(), 400, "because \"many\" is not a number");
        expectProblem(get("/api/timetable").param("status", "FLYING").send(), 400,
                "because FLYING is not one of SCHEDULED, CANCELLED");
    }

    @Test
    void onlyThePageIsLoadedFromTheDatabase() {
        try {
            for (int i = 0; i < 150; i++) {
                database().run("a flight from IST to FCO", INSERT_FLIGHT, "QP" + (1000 + i), "IST", "FCO",
                        time("2027-10-01 06:00:00"), 120, "SCHEDULED");
            }
            Response[] answer = new Response[1];
            OptionalLong loaded = database().rowsLoadedWhile(
                    () -> answer[0] = get("/api/timetable").param("page", 3).param("size", 10).send());
            expectPage(answer[0], 3, 10, 156, 16);
            answer[0].expectJsonArraySize("$.content", 10);
            expectAtMostRowsLoaded(loaded, 10, "GET /api/timetable?page=3&size=10 (the table has 156 flights)",
                    "Do not read the whole table and cut out the page in Java. Tell the database which page you"
                            + " want, so that it only returns those 10 rows, and let it count the total.");
        } finally {
            removeFlightsAbove6();
        }
    }

    @Test
    void theListOfAllFlightsIsStillAnArray() {
        get("/api/flights").send()
                .expectStatus(200)
                .expectJson("$[0].flightNumber", "AL101")
                .expectJsonMissing("$.content");
    }
}
