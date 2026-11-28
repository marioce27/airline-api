package tickets.stage1;

import org.junit.jupiter.api.Test;
import tickets.support.HttpTicketTest;

/** Ticket 1.3: show one flight, or 404 when it does not exist. */
class Ticket03Test extends HttpTicketTest {

    @Test
    void flight3IsReturnedWithAllItsFields() {
        get("/api/flights/3").send()
                .expectStatus(200, "because flight 3 is in the timetable")
                .expectContentType("application/json")
                .expectJson("$.id", 3)
                .expectJson("$.flightNumber", "AL205")
                .expectJson("$.origin", "TIA")
                .expectJson("$.destination", "FCO")
                .expectJson("$.departureTime", "2027-03-01T07:05:00")
                .expectJson("$.totalSeats", 120);
    }

    @Test
    void theFirstAndTheLastFlightCanBeFetched() {
        get("/api/flights/1").send()
                .expectStatus(200, "because flight 1 is in the timetable")
                .expectJson("$.flightNumber", "AL101");
        get("/api/flights/6").send()
                .expectStatus(200, "because flight 6 is in the timetable")
                .expectJson("$.flightNumber", "AL420");
    }

    @Test
    void aFlightThatDoesNotExistIs404() {
        get("/api/flights/1").send().expectStatus(200, "because flight 1 is in the timetable");
        get("/api/flights/99").send().expectStatus(404, "because no flight has id 99");
        get("/api/flights/0").send().expectStatus(404, "because no flight has id 0");
    }

    @Test
    void anIdThatIsNotANumberIs400() {
        get("/api/flights/1").send().expectStatus(200, "because flight 1 is in the timetable");
        get("/api/flights/abc").send()
                .expectStatus(400, "because \"abc\" is not a number, so the request itself is wrong");
    }

    @Test
    void theListStillWorks() {
        get("/api/flights").send()
                .expectStatus(200, "because ticket 1.2 must keep working")
                .expectJsonArraySize("$", 6);
    }
}
