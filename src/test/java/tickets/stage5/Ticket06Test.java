package tickets.stage5;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tickets.support.Response;

/** Ticket 5.6: passengers and airports are stored in the database too, and the search runs in the database. */
class Ticket06Test extends Stage5Support {

    private static final String LET_THE_DATABASE_FILTER = "Do not read the whole table and filter in Java."
            + " Give the conditions to the database, so that it only returns the rows that match.";

    /** Many flights from IST to FCO, written with SQL, so that "loading everything" becomes visible. */
    private void insertManyFlights(String prefix, int howMany) {
        for (int i = 0; i < howMany; i++) {
            database().run("a flight from IST to FCO", INSERT_FLIGHT, prefix + (1000 + i), "IST", "FCO",
                    time("2027-10-01 06:00:00"), 100 + (i % 50), i % 2 == 0 ? "SCHEDULED" : "CANCELLED");
        }
    }

    // ------------------------------------------------------------ passengers

    @Test
    void aPassengerRegisteredThroughTheApiIsARowInTheTable() {
        Response created = post("/api/passengers")
                .json(passengerJson("Arta", "Hoxha", "arta.hoxha@example.com", "AB5600001")).send()
                .expectStatus(201)
                .expectJson("$.passportMasked", "*****0001")
                .expectJsonMissing("$.passportNumber");
        long id = idOf(created);
        List<Map<String, Object>> rows = database().rows("SELECT first_name, last_name, email, passport_number"
                + " FROM passengers WHERE id = ?", id);
        if (rows.size() != 1) {
            created.fail("After " + created.request() + " the table passengers should have a row with id " + id
                    + ", but it has " + rows.size() + ". Passengers must be stored in the database, not in memory.");
        }
        Map<String, Object> row = rows.get(0);
        if (!"Arta".equals(row.get("first_name")) || !"Hoxha".equals(row.get("last_name"))
                || !"arta.hoxha@example.com".equals(row.get("email"))
                || !"AB5600001".equals(row.get("passport_number"))) {
            created.fail("After " + created.request() + " the row should hold Arta, Hoxha, arta.hoxha@example.com"
                    + " and the full passport number AB5600001 (the table stores the real number, only the answers"
                    + " of the API mask it), but it is " + row + ".");
        }
    }

    @Test
    void aPassengerWrittenWithSqlShowsUpInTheApiWithAMaskedPassport() {
        long id = insertPassenger("Luca", "Rossi", "luca@example.com", "IT5600002");
        get("/api/passengers/" + id).send()
                .expectStatus(200, "because a passenger with id " + id + " was inserted into the table with SQL")
                .expectJson("$.firstName", "Luca")
                .expectJson("$.lastName", "Rossi")
                .expectJson("$.email", "luca@example.com")
                .expectJson("$.passportMasked", "*****0002")
                .expectJsonMissing("$.passportNumber");
        Response list = get("/api/passengers").send().expectStatus(200);
        List<Object> ids = list.json("$[*].id");
        if (ids.stream().noneMatch(found -> ((Number) found).longValue() == id)) {
            list.fail(list.request() + " should contain the passenger with id " + id + ", who was inserted into the"
                    + " table with SQL, but returned the ids " + ids + ".");
        }
    }

    @Test
    void changesToAPassengerChangeTheRow() {
        long id = insertPassenger("Sara", "Berisha", "sara@example.com", "AL5600003");
        Response replaced = put("/api/passengers/" + id)
                .json(passengerJson("Sara", "Berisha-Kola", "sara.kola@example.com", "AL5600003")).send()
                .expectStatus(200);
        Map<String, Object> row = database().rows("SELECT last_name, email FROM passengers WHERE id = ?", id).get(0);
        if (!"Berisha-Kola".equals(row.get("last_name")) || !"sara.kola@example.com".equals(row.get("email"))) {
            replaced.fail("After " + replaced.request() + " the row should have the last_name Berisha-Kola and the"
                    + " email sara.kola@example.com, but it is " + row + ".");
        }
        Response removed = delete("/api/passengers/" + id).send().expectStatus(204);
        if (!database().rows("SELECT id FROM passengers WHERE id = ?", id).isEmpty()) {
            removed.fail("After " + removed.request() + " the row of passenger " + id + " should be gone from the"
                    + " table passengers, but it is still there.");
        }
        expectProblem(get("/api/passengers/" + id).send(), 404, "because passenger " + id + " was removed");
    }

    @Test
    void passengersSurviveARestart(@TempDir Path folder) {
        Path file = folder.resolve("airline");
        long id;
        try (RunningApp first = start(file)) {
            String created = first.expect(201, "POST", "/api/passengers",
                    passengerJson("Elif", "Kaya", "elif@example.com", "TR5600004"), "Before the restart");
            id = ((Number) read(created, "$.id")).longValue();
        }
        try (RunningApp second = start(file)) {
            String when = "After the application was stopped and started again with the same database file";
            String found = second.expect(200, "GET", "/api/passengers/" + id, null, when);
            if (!"Elif".equals(read(found, "$.firstName"))) {
                Assertions.fail(when + ", GET /api/passengers/" + id + " should still be Elif Kaya, but returned "
                        + found);
            }
        }
    }

    // ------------------------------------------------------------ airports

    @Test
    void theAirportsComeFromTheTable() {
        get("/api/airports").send()
                .expectStatus(200)
                .expectJson("$[0].code", "FCO")
                .expectJson("$[0].city", "Rome");
        database().run("a new airport ZRH", INSERT_AIRPORT, "ZRH", "Zurich Airport", "Zurich", "Switzerland");
        get("/api/airports/ZRH").send()
                .expectStatus(200, "because the airport ZRH was inserted into the table airports with SQL")
                .expectJson("$.name", "Zurich Airport")
                .expectJson("$.city", "Zurich")
                .expectJson("$.country", "Switzerland");
        Response list = get("/api/airports").send().expectStatus(200);
        List<Object> codes = list.json("$[*].code");
        List<Object> sorted = codes.stream().map(String::valueOf).sorted().map(Object.class::cast).toList();
        if (!codes.contains("ZRH") || !codes.containsAll(List.of("FCO", "HEL", "IST", "TIA", "VIE"))
                || !codes.equals(sorted)) {
            list.fail(list.request() + " should return the airports of the table in the order of their codes,"
                    + " with FCO, HEL, IST, TIA, VIE and the new ZRH among them, but returned " + codes + ".");
        }
    }

    @Test
    void theRouteRuleUsesTheAirportsOfTheTable() {
        expectProblem(post("/api/flights").json(flightJson("AL5620", "TIA", "OSL", "2027-09-21T08:00:00", 150)).send(),
                400, "because the table airports has no airport OSL yet");
        database().run("a new airport OSL", INSERT_AIRPORT, "OSL", "Oslo Airport", "Oslo", "Norway");
        post("/api/flights").json(flightJson("AL5620", "TIA", "OSL", "2027-09-21T08:00:00", 150)).send()
                .expectStatus(201, "because the airport OSL is now in the table airports");
        long id = insertFlight("AL5621", "OSL", "TIA", "2027-09-21 13:00:00", 150, "SCHEDULED");
        Response board = get("/api/airports/OSL/departures").send().expectStatus(200);
        List<Object> ids = board.json("$[*].id");
        if (ids.size() != 1 || ((Number) ids.get(0)).longValue() != id) {
            board.fail(board.request() + " should return exactly the one flight that starts in OSL (id " + id
                    + "), but returned the ids " + ids + ".");
        }
    }

    // ------------------------------------------------------------ the search runs in the database

    @Test
    void aSearchByOriginOnlyLoadsTheFlightsThatMatch() {
        insertManyFlights("QA", 150);
        Response[] answer = new Response[1];
        OptionalLong loaded = database().rowsLoadedWhile(
                () -> answer[0] = get("/api/flights").param("origin", "HEL").send());
        answer[0].expectStatus(200).expectJsonList("$[*].flightNumber", List.of("AL311"));
        expectAtMostRowsLoaded(loaded, 20, "GET /api/flights?origin=HEL (one flight matches, the table has more than"
                + " 150)", LET_THE_DATABASE_FILTER);
    }

    @Test
    void aSearchByDestinationAndStatusOnlyLoadsTheFlightsThatMatch() {
        insertManyFlights("QB", 150);
        long cancelled = insertFlight("AL5640", "FCO", "HEL", "2027-09-22 08:00:00", 150, "CANCELLED");
        Response[] answer = new Response[1];
        OptionalLong loaded = database().rowsLoadedWhile(() -> answer[0] = get("/api/flights")
                .param("destination", "hel").param("status", "CANCELLED").send());
        answer[0].expectStatus(200).expectJsonList("$[*].id", List.of(cancelled));
        expectAtMostRowsLoaded(loaded, 20, "GET /api/flights?destination=hel&status=CANCELLED (one flight matches)",
                LET_THE_DATABASE_FILTER);
        get("/api/flights").param("origin", "fco").param("destination", "HEL").send()
                .expectStatus(200)
                .expectJsonList("$[*].flightNumber", List.of("AL5640"));
    }

    @Test
    void sortingStillWorksOnTheResultOfTheDatabase() {
        get("/api/flights").param("destination", "VIE").param("sort", "totalSeats").param("order", "asc").send()
                .expectStatus(200)
                .expectJsonList("$[*].flightNumber", List.of("AL311", "AL101"));
        get("/api/flights").param("sort", "departureTime").param("limit", 2).send()
                .expectStatus(200)
                .expectJsonList("$[*].flightNumber", List.of("AL420", "AL205"));
        expectProblem(get("/api/flights").param("sort", "price").send(), 400,
                "because \"price\" is not a field you can sort by");
    }

    @Test
    void theDeparturesBoardOnlyLoadsTheFlightsOfThatAirport() {
        insertManyFlights("QC", 150);
        Response[] answer = new Response[1];
        OptionalLong loaded = database().rowsLoadedWhile(
                () -> answer[0] = get("/api/airports/VIE/departures").send());
        answer[0].expectStatus(200).expectJsonList("$[*].flightNumber", List.of("AL102", "AL310"));
        expectAtMostRowsLoaded(loaded, 20, "GET /api/airports/VIE/departures (two flights start in VIE)",
                LET_THE_DATABASE_FILTER);
    }
}
