package tickets.stage2;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 2.3: delay or cancel a flight with PATCH, and the new status field. */
class Ticket03Test extends Stage2Support {

    @Test
    void everyFlightHasAStatusAndStartsAsScheduled() {
        get("/api/flights/1").send()
                .expectStatus(200)
                .expectJson("$.status", "SCHEDULED");
        Response list = get("/api/flights").send().expectStatus(200);
        List<Object> statuses = list.json("$[*].status");
        for (Object status : statuses) {
            if (!"SCHEDULED".equals(status) && !"CANCELLED".equals(status)) {
                list.fail(list.request() + " should return a status of SCHEDULED or CANCELLED for every flight,"
                        + " but one flight had status " + status + ".");
            }
        }
        long id = createFlight("AL700", "TIA", "VIE", "2027-06-01T08:00:00", 150);
        get("/api/flights/" + id).send()
                .expectStatus(200)
                .expectJson("$.status", "SCHEDULED");
    }

    @Test
    void cancellingChangesOnlyTheStatus() {
        patch("/api/flights/2").json("{\"status\":\"CANCELLED\"}").send()
                .expectStatus(200, "because flight 2 exists and was changed")
                .expectJson("$.id", 2)
                .expectJson("$.status", "CANCELLED")
                .expectJson("$.flightNumber", "AL102")
                .expectJson("$.origin", "VIE")
                .expectJson("$.destination", "TIA")
                .expectJson("$.departureTime", "2027-03-01T12:15:00")
                .expectJson("$.totalSeats", 174);
        get("/api/flights/2").send()
                .expectStatus(200)
                .expectJson("$.status", "CANCELLED");
    }

    @Test
    void delayingChangesOnlyTheDepartureTime() {
        patch("/api/flights/4").json("{\"departureTime\":\"2027-03-02T11:10:00\"}").send()
                .expectStatus(200, "because flight 4 exists and was changed")
                .expectJson("$.departureTime", "2027-03-02T11:10:00")
                .expectJson("$.status", "SCHEDULED")
                .expectJson("$.flightNumber", "AL310")
                .expectJson("$.totalSeats", 150);
        get("/api/flights/4").send()
                .expectStatus(200)
                .expectJson("$.departureTime", "2027-03-02T11:10:00")
                .expectJson("$.status", "SCHEDULED");
    }

    @Test
    void bothFieldsCanBeChangedInOneRequest() {
        patch("/api/flights/6").json("{\"departureTime\":\"2027-03-01T00:20:00\",\"status\":\"CANCELLED\"}").send()
                .expectStatus(200, "because flight 6 exists and was changed")
                .expectJson("$.departureTime", "2027-03-01T00:20:00")
                .expectJson("$.status", "CANCELLED")
                .expectJson("$.flightNumber", "AL420");
    }

    @Test
    void aCancelledFlightCanBeScheduledAgain() {
        patch("/api/flights/3").json("{\"status\":\"CANCELLED\"}").send()
                .expectStatus(200, "because flight 3 exists and was changed")
                .expectJson("$.status", "CANCELLED");
        patch("/api/flights/3").json("{\"status\":\"SCHEDULED\"}").send()
                .expectStatus(200, "because flight 3 exists and was changed")
                .expectJson("$.status", "SCHEDULED");
    }

    @Test
    void patchOnAFlightThatDoesNotExistIs404() {
        patch("/api/flights/1").json("{\"status\":\"SCHEDULED\"}").send()
                .expectStatus(200, "because flight 1 exists");
        patch("/api/flights/999").json("{\"status\":\"CANCELLED\"}").send()
                .expectStatus(404, "because no flight has id 999");
    }

    @Test
    void aStatusThatDoesNotExistIs400AndChangesNothing() {
        patch("/api/flights/1").json("{\"status\":\"SCHEDULED\"}").send()
                .expectStatus(200, "because flight 1 exists");
        patch("/api/flights/1").json("{\"status\":\"FLYING\"}").send()
                .expectStatus(400, "because FLYING is not one of SCHEDULED, CANCELLED");
        get("/api/flights/1").send()
                .expectStatus(200)
                .expectJson("$.status", "SCHEDULED");
    }

    @Test
    void theListCanBeFilteredByStatus() {
        long id = createFlight("AL701", "HEL", "FCO", "2027-06-02T07:00:00", 140);
        patch("/api/flights/" + id).json("{\"status\":\"CANCELLED\"}").send()
                .expectStatus(200, "because flight " + id + " exists and was changed");

        Response cancelled = get("/api/flights").param("status", "CANCELLED").send().expectStatus(200);
        List<Object> cancelledNumbers = cancelled.json("$[*].flightNumber");
        List<Object> cancelledStatuses = cancelled.json("$[*].status");
        if (!cancelledNumbers.contains("AL701")) {
            cancelled.fail(cancelled.request() + " should contain the cancelled flight AL701, but returned the flights "
                    + cancelledNumbers + ".");
        }
        if (cancelledStatuses.stream().anyMatch(s -> !"CANCELLED".equals(s))) {
            cancelled.fail(cancelled.request() + " should return only cancelled flights, but the statuses were "
                    + cancelledStatuses + ".");
        }

        Response scheduled = get("/api/flights").param("status", "SCHEDULED").send().expectStatus(200);
        List<Object> scheduledNumbers = scheduled.json("$[*].flightNumber");
        if (scheduledNumbers.contains("AL701")) {
            scheduled.fail(scheduled.request() + " should not contain the cancelled flight AL701, but it did.");
        }
        if (!scheduledNumbers.contains("AL101")) {
            scheduled.fail(scheduled.request() + " should contain the scheduled flight AL101, but returned the flights "
                    + scheduledNumbers + ".");
        }

        get("/api/flights").param("status", "FLYING").send()
                .expectStatus(400, "because FLYING is not one of SCHEDULED, CANCELLED");
    }

    @Test
    void putDoesNotChangeTheStatus() {
        patch("/api/flights/5").json("{\"status\":\"CANCELLED\"}").send()
                .expectStatus(200, "because flight 5 exists and was changed");
        put("/api/flights/5").json(flightJson("AL311", "HEL", "VIE", "2027-03-02T16:00:00", 144)).send()
                .expectStatus(200, "because flight 5 exists and was replaced")
                .expectJson("$.departureTime", "2027-03-02T16:00:00")
                .expectJson("$.status", "CANCELLED");
    }
}
