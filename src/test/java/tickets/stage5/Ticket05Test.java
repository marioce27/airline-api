package tickets.stage5;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tickets.support.Response;

/** Ticket 5.5: flights are stored in the database, and survive a restart. */
class Ticket05Test extends Stage5Support {

    private Map<String, Object> flightRow(String flightNumber, String after) {
        List<Map<String, Object>> rows = database().rows("SELECT id, flight_number, origin, destination,"
                + " departure_time, total_seats, status FROM flights WHERE flight_number = ?", flightNumber);
        if (rows.size() != 1) {
            Assertions.fail("After " + after + ", the table flights should have exactly one row with the"
                    + " flight_number " + flightNumber + ", but it has " + rows.size()
                    + ". The flight must be stored in the database, not in memory.");
        }
        return rows.get(0);
    }

    @Test
    void theTimetableComesFromTheTable() {
        get("/api/flights").send()
                .expectStatus(200)
                .expectJson("$[0].id", 1)
                .expectJson("$[0].flightNumber", "AL101")
                .expectJson("$[0].departureTime", "2027-03-01T08:30:00")
                .expectJson("$[0].status", "SCHEDULED")
                .expectJson("$[5].flightNumber", "AL420");
        database().run("a new time for flight 4 written with SQL",
                "UPDATE flights SET departure_time = ? WHERE id = 4", time("2027-03-02 11:11:00"));
        get("/api/flights/4").send()
                .expectStatus(200)
                .expectJson("$.flightNumber", "AL310")
                .expectJson("$.departureTime", "2027-03-02T11:11:00");
    }

    @Test
    void aFlightAddedThroughTheApiIsARowInTheTable() {
        Response created = post("/api/flights").json(flightJson("AL5510", "TIA", "HEL", "2027-09-10T06:45:00", 160))
                .send().expectStatus(201, "because this flight follows every rule");
        long id = idOf(created);
        Map<String, Object> row = flightRow("AL5510", created.request());
        String time = String.valueOf(row.get("departure_time")).replace('T', ' ');
        if (((Number) row.get("id")).longValue() != id || !"TIA".equals(row.get("origin"))
                || !"HEL".equals(row.get("destination")) || !time.startsWith("2027-09-10 06:45")
                || ((Number) row.get("total_seats")).intValue() != 160 || !"SCHEDULED".equals(row.get("status"))) {
            created.fail("After " + created.request() + " the row in the table flights should be id " + id
                    + ", TIA to HEL, 2027-09-10 06:45, 160 seats, SCHEDULED, but it is " + row + ".");
        }
    }

    @Test
    void aRowWrittenWithSqlShowsUpInTheApi() {
        long id = insertFlight("AL5520", "IST", "HEL", "2027-09-11 09:00:00", 99, "CANCELLED");
        get("/api/flights/" + id).send()
                .expectStatus(200, "because a flight with id " + id + " was inserted into the table flights with SQL")
                .expectJson("$.flightNumber", "AL5520")
                .expectJson("$.origin", "IST")
                .expectJson("$.destination", "HEL")
                .expectJson("$.departureTime", "2027-09-11T09:00:00")
                .expectJson("$.totalSeats", 99)
                .expectJson("$.status", "CANCELLED");
        Response list = get("/api/flights").param("origin", "IST").send().expectStatus(200);
        List<Object> numbers = list.json("$[*].flightNumber");
        if (!numbers.contains("AL5520")) {
            list.fail(list.request() + " should contain AL5520, which was inserted into the table flights with SQL,"
                    + " but returned " + numbers + ". The list must be read from the database.");
        }
    }

    @Test
    void changesThroughTheApiChangeTheRow() {
        long id = insertFlight("AL5530", "TIA", "VIE", "2027-09-12 08:00:00", 150, "SCHEDULED");
        Response replaced = put("/api/flights/" + id)
                .json(flightJson("AL5531", "VIE", "FCO", "2027-09-12T10:30:00", 140)).send().expectStatus(200);
        Map<String, Object> row = flightRow("AL5531", replaced.request());
        if (!"VIE".equals(row.get("origin")) || !"FCO".equals(row.get("destination"))
                || ((Number) row.get("total_seats")).intValue() != 140) {
            replaced.fail("After " + replaced.request() + " the row should be VIE to FCO with 140 seats, but it is "
                    + row + ".");
        }
        Response cancelled = patch("/api/flights/" + id).json("{\"status\":\"CANCELLED\"}").send().expectStatus(200);
        Object status = flightRow("AL5531", cancelled.request()).get("status");
        if (!"CANCELLED".equals(status)) {
            cancelled.fail("After " + cancelled.request() + " the column status of the row should be CANCELLED,"
                    + " but it is " + status + ".");
        }
        long count = database().count("flights");
        Response removed = delete("/api/flights/" + id).send().expectStatus(204);
        if (database().count("flights") != count - 1) {
            removed.fail("After " + removed.request() + " the table flights should have one row less, but it still"
                    + " has " + database().count("flights") + " rows (before: " + count + ").");
        }
        get("/api/flights/" + id).send().expectStatus(404, "because flight " + id + " was removed");
    }

    @Test
    void aRowDeletedWithSqlIsGoneFromTheApi() {
        long id = insertFlight("AL5540", "TIA", "IST", "2027-09-13 08:00:00", 150, "SCHEDULED");
        get("/api/flights/" + id).send().expectStatus(200);
        database().run("deleting flight " + id, "DELETE FROM flights WHERE id = ?", id);
        get("/api/flights/" + id).send()
                .expectStatus(404, "because the row of flight " + id + " was deleted from the table flights");
    }

    @Test
    void theRulesOfStage4AskTheDatabase() {
        insertFlight("AL5550", "TIA", "VIE", "2027-09-14 08:00:00", 150, "SCHEDULED");
        expectProblem(post("/api/flights").json(flightJson("AL5550", "HEL", "IST", "2027-09-15T08:00:00", 150)).send(),
                409, "because the table flights already has a flight AL5550 (inserted with SQL)");
        expectProblem(post("/api/flights").json(flightJson("AL5551", "TIA", "TIA", "2027-09-15T08:00:00", 150)).send(),
                400, "because origin and destination are the same airport");
        expectProblem(get("/api/flights/99999").send(), 404, "because no flight has id 99999");
    }

    @Test
    void idsAreNeverUsedTwice() {
        Response first = post("/api/flights").json(flightJson("AL5560", "TIA", "VIE", "2027-09-16T08:00:00", 150))
                .send().expectStatus(201);
        long firstId = idOf(first);
        delete("/api/flights/" + firstId).send().expectStatus(204);
        Response second = post("/api/flights").json(flightJson("AL5561", "TIA", "VIE", "2027-09-16T09:00:00", 150))
                .send().expectStatus(201);
        if (idOf(second) <= firstId) {
            second.fail("A flight added after flight " + firstId + " was removed should get a new, higher id,"
                    + " but it got id " + idOf(second) + ".");
        }
    }

    @Test
    void yourSettingsStoreTheDatabaseInAFile() throws Exception {
        Properties settings = new Properties();
        try (InputStream in = getClass().getResourceAsStream("/application.properties")) {
            if (in != null) {
                settings.load(in);
            }
        }
        String url = settings.getProperty("spring.datasource.url", "");
        if (!url.startsWith("jdbc:h2:file:")) {
            Assertions.fail("The setting spring.datasource.url in src/main/resources/application.properties should"
                    + " point at a file (it starts with jdbc:h2:file:), so that the data is still there after a"
                    + " restart. It is: " + (url.isEmpty() ? "(not set)" : url));
        }
        if (!url.contains("MODE=PostgreSQL")) {
            Assertions.fail("The setting spring.datasource.url should keep the option ;MODE=PostgreSQL. It is: " + url);
        }
    }

    @Test
    void theDataSurvivesARestart(@TempDir Path folder) {
        Path file = folder.resolve("airline");
        long addedId;
        try (RunningApp first = start(file)) {
            String list = first.expect(200, "GET", "/api/flights", null, "On the first start with an empty database");
            List<Object> numbers = read(list, "$[*].flightNumber");
            if (!numbers.equals(List.of("AL101", "AL102", "AL205", "AL310", "AL311", "AL420"))) {
                Assertions.fail("On the first start with an empty database, GET /api/flights should return the six"
                        + " flights of the timetable, but returned " + numbers + ".");
            }
            String created = first.expect(201, "POST", "/api/flights",
                    flightJson("AL5590", "TIA", "HEL", "2027-09-20T06:45:00", 160), "Before the restart");
            addedId = ((Number) read(created, "$.id")).longValue();
            first.expect(200, "PATCH", "/api/flights/2", "{\"status\":\"CANCELLED\"}", "Before the restart");
            first.expect(204, "DELETE", "/api/flights/6", null, "Before the restart");
        }
        try (RunningApp second = start(file)) {
            String when = "After the application was stopped and started again with the same database file";
            String list = second.expect(200, "GET", "/api/flights", null, when);
            List<Object> numbers = read(list, "$[*].flightNumber");
            if (!numbers.equals(List.of("AL101", "AL102", "AL205", "AL310", "AL311", "AL5590"))) {
                Assertions.fail(when + ", GET /api/flights should return AL101, AL102, AL205, AL310, AL311 and the"
                        + " added AL5590 (AL420 was removed before the restart), but returned " + numbers
                        + ". Check that the data is in the database, and that the timetable is only inserted once,"
                        + " not on every start.");
            }
            String added = second.expect(200, "GET", "/api/flights/" + addedId, null, when);
            if (!"AL5590".equals(read(added, "$.flightNumber"))) {
                Assertions.fail(when + ", GET /api/flights/" + addedId + " should still be AL5590, but returned "
                        + added);
            }
            String cancelled = second.expect(200, "GET", "/api/flights/2", null, when);
            if (!"CANCELLED".equals(read(cancelled, "$.status"))) {
                Assertions.fail(when + ", flight 2 should still be CANCELLED, but GET /api/flights/2 returned "
                        + cancelled);
            }
            second.expect(404, "GET", "/api/flights/6", null, when);
        }
    }
}
