package tickets.stage5;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import tickets.support.Database;

/** Ticket 5.4: the airline's tables, with the rules built into the tables themselves. */
class Ticket04Test extends Stage5Support {

    private void expectColumns(String table, String... columns) {
        Database db = database();
        db.expectTable(table);
        Set<String> actual = db.columnsOf(table);
        Set<String> expected = new java.util.TreeSet<>(List.of(columns));
        if (!actual.containsAll(expected)) { // later tickets may add columns
            Assertions.fail("The table " + table + " should have the columns " + expected
                    + ", but it has " + actual + ".");
        }
    }

    @Test
    void theThreeTablesExistWithTheirColumns() {
        expectColumns("airports", "code", "name", "city", "country");
        expectColumns("flights", "id", "flight_number", "origin", "destination", "departure_time", "total_seats",
                "status");
        expectColumns("passengers", "id", "first_name", "last_name", "email", "passport_number");
    }

    @Test
    void theTablesWereCreatedByMigrations() {
        Database db = database();
        db.expectTable("flyway_schema_history");
        List<Object> scripts = db.column("SELECT \"script\" FROM \"flyway_schema_history\" WHERE \"success\" = TRUE");
        if (scripts.isEmpty()) {
            Assertions.fail("Flyway should have run at least one migration script from"
                    + " src/main/resources/db/migration, but its history table is empty.");
        }
        db.expectTable("flights");
    }

    @Test
    void theFiveAirportsOfTheAirlineAreInTheTable() {
        Database db = database();
        db.expectTable("airports");
        List<Object> codes = db.column("SELECT code FROM airports WHERE code IN ('FCO', 'HEL', 'IST', 'TIA', 'VIE')"
                + " ORDER BY code");
        if (!codes.equals(list("FCO", "HEL", "IST", "TIA", "VIE"))) {
            Assertions.fail("The table airports should hold the five airports FCO, HEL, IST, TIA, VIE after the"
                    + " migrations ran, but of those five it only holds " + codes + ".");
        }
        Map<String, Object> tia = db.rows("SELECT name, city, country FROM airports WHERE code = 'TIA'").get(0);
        if (!"Tirana International Airport".equals(tia.get("name")) || !"Tirana".equals(tia.get("city"))
                || !"Albania".equals(tia.get("country"))) {
            Assertions.fail("The airport TIA should be Tirana International Airport, Tirana, Albania (as in ticket"
                    + " 1.6), but the row is " + tia + ".");
        }
    }

    @Test
    void theSixFlightsOfTheTimetableAreInTheTableWithIds1To6() {
        Database db = database();
        db.expectTable("flights");
        List<Map<String, Object>> rows = db.rows("SELECT id, flight_number, origin, destination, departure_time,"
                + " total_seats, status FROM flights WHERE id <= 6 ORDER BY id");
        List<String> shown = rows.stream().map(r -> r.get("id") + ":" + r.get("flight_number")).toList();
        if (!shown.equals(List.of("1:AL101", "2:AL102", "3:AL205", "4:AL310", "5:AL311", "6:AL420"))) {
            Assertions.fail("The table flights should hold the six flights of the timetable with the ids 1 to 6"
                    + " (1:AL101, 2:AL102, 3:AL205, 4:AL310, 5:AL311, 6:AL420), but it holds " + shown + ".");
        }
        Map<String, Object> first = rows.get(0);
        String time = String.valueOf(first.get("departure_time")).replace('T', ' ');
        if (!"TIA".equals(first.get("origin")) || !"VIE".equals(first.get("destination"))
                || !time.startsWith("2027-03-01 08:30") || ((Number) first.get("total_seats")).intValue() != 180
                || !"SCHEDULED".equals(first.get("status"))) {
            Assertions.fail("Flight 1 should be AL101 from TIA to VIE at 2027-03-01 08:30 with 180 seats and the"
                    + " status SCHEDULED, but the row is " + first + ".");
        }
        List<Object> statuses = db.column("SELECT DISTINCT status FROM flights WHERE id <= 6");
        if (!statuses.equals(list("SCHEDULED"))) {
            Assertions.fail("All six flights should have the status SCHEDULED, but the statuses are " + statuses + ".");
        }
    }

    @Test
    void theDatabaseChoosesTheIdOfANewFlight() {
        long first = insertFlight("AL5401", "TIA", "VIE", "2027-09-01 08:00:00", 150, "SCHEDULED");
        long second = insertFlight("AL5402", "VIE", "TIA", "2027-09-01 12:00:00", 150, "SCHEDULED");
        if (first <= 6 || second <= 6 || first == second) {
            Assertions.fail("Two flights inserted without an id should get two new ids above 6 from the database,"
                    + " but they got " + first + " and " + second + ". The counter of the id column must continue"
                    + " after the six flights of the timetable.");
        }
    }

    @Test
    void theDatabaseChoosesTheIdOfANewPassenger() {
        long first = insertPassenger("Arta", "Hoxha", "arta@example.com", "AB1234567");
        long second = insertPassenger("Arta", "Hoxha", "arta@example.com", "AB1234567");
        if (first < 1 || first == second) {
            Assertions.fail("Two passengers inserted without an id should get two different ids from the database"
                    + " (and the same email and passport number twice is allowed), but they got " + first + " and "
                    + second + ".");
        }
    }

    @Test
    void aFlightNeedsEveryColumn() {
        insertFlight("AL5410", "TIA", "VIE", "2027-09-01 08:00:00", 150, "SCHEDULED");
        Timestamp when = time("2027-09-01 08:00:00");
        Database db = database();
        db.expectRefused("a flight without a flight_number", "every flight needs a number",
                INSERT_FLIGHT, null, "TIA", "VIE", when, 150, "SCHEDULED");
        db.expectRefused("a flight without an origin", "every flight starts somewhere",
                INSERT_FLIGHT, "AL5411", null, "VIE", when, 150, "SCHEDULED");
        db.expectRefused("a flight without a destination", "every flight lands somewhere",
                INSERT_FLIGHT, "AL5412", "TIA", null, when, 150, "SCHEDULED");
        db.expectRefused("a flight without a departure_time", "every flight needs a departure time",
                INSERT_FLIGHT, "AL5413", "TIA", "VIE", null, 150, "SCHEDULED");
        db.expectRefused("a flight without total_seats", "every flight needs a number of seats",
                INSERT_FLIGHT, "AL5414", "TIA", "VIE", when, null, "SCHEDULED");
        db.expectRefused("a flight without a status", "every flight has a status",
                INSERT_FLIGHT, "AL5415", "TIA", "VIE", when, 150, null);
    }

    @Test
    void noTwoFlightsHaveTheSameNumber() {
        insertFlight("AL5420", "TIA", "VIE", "2027-09-01 08:00:00", 150, "SCHEDULED");
        database().expectRefused("a second flight with the number AL5420", "a flight number is unique",
                INSERT_FLIGHT, "AL5420", "VIE", "HEL", time("2027-09-02 08:00:00"), 150, "SCHEDULED");
        database().expectRefused("a second flight with the number AL101", "a flight number is unique",
                INSERT_FLIGHT, "AL101", "VIE", "HEL", time("2027-09-02 08:00:00"), 150, "SCHEDULED");
    }

    @Test
    void aFlightGoesBetweenTwoDifferentAirportsOfTheAirline() {
        insertFlight("AL5430", "HEL", "IST", "2027-09-01 08:00:00", 150, "SCHEDULED");
        Timestamp when = time("2027-09-01 08:00:00");
        Database db = database();
        db.expectRefused("a flight from JFK, which is not in the table airports",
                "origin must be the code of an existing airport (a foreign key)",
                INSERT_FLIGHT, "AL5431", "JFK", "VIE", when, 150, "SCHEDULED");
        db.expectRefused("a flight to ZRH, which is not in the table airports",
                "destination must be the code of an existing airport (a foreign key)",
                INSERT_FLIGHT, "AL5432", "TIA", "ZRH", when, 150, "SCHEDULED");
        db.expectRefused("a flight from TIA to TIA", "origin and destination must differ",
                INSERT_FLIGHT, "AL5433", "TIA", "TIA", when, 150, "SCHEDULED");
    }

    @Test
    void anAirportWithFlightsCannotBeDeleted() {
        Database db = database();
        db.run("a new airport ZAG", INSERT_AIRPORT, "ZAG", "Zagreb Airport", "Zagreb", "Croatia");
        db.run("deleting the airport ZAG, which no flight uses", "DELETE FROM airports WHERE code = 'ZAG'");
        db.expectRefused("deleting the airport TIA while flights still start there",
                "flights point at it (a foreign key protects the rows it points at)",
                "DELETE FROM airports WHERE code = 'TIA'");
    }

    @Test
    void seatsAndStatusMustMakeSense() {
        insertFlight("AL5440", "TIA", "VIE", "2027-09-01 08:00:00", 1, "SCHEDULED");
        insertFlight("AL5441", "TIA", "VIE", "2027-09-01 08:00:00", 850, "CANCELLED");
        Timestamp when = time("2027-09-01 08:00:00");
        Database db = database();
        db.expectRefused("a flight with 0 seats", "total_seats is between 1 and 850",
                INSERT_FLIGHT, "AL5442", "TIA", "VIE", when, 0, "SCHEDULED");
        db.expectRefused("a flight with -3 seats", "total_seats is between 1 and 850",
                INSERT_FLIGHT, "AL5443", "TIA", "VIE", when, -3, "SCHEDULED");
        db.expectRefused("a flight with 851 seats", "total_seats is between 1 and 850",
                INSERT_FLIGHT, "AL5444", "TIA", "VIE", when, 851, "SCHEDULED");
        db.expectRefused("a flight with the status FLYING", "the status is SCHEDULED or CANCELLED",
                INSERT_FLIGHT, "AL5445", "TIA", "VIE", when, 150, "FLYING");
    }

    @Test
    void anAirportNeedsAUniqueCodeAndEveryColumn() {
        Database db = database();
        db.run("a new airport ATH", INSERT_AIRPORT, "ATH", "Athens International Airport", "Athens", "Greece");
        db.expectRefused("a second airport with the code ATH", "the code is the primary key of airports",
                INSERT_AIRPORT, "ATH", "Another Airport", "Athens", "Greece");
        db.expectRefused("an airport without a code", "the code is the primary key of airports",
                INSERT_AIRPORT, null, "Nameless Airport", "Nowhere", "Nowhere");
        db.expectRefused("an airport without a name", "every airport needs a name",
                INSERT_AIRPORT, "BER", null, "Berlin", "Germany");
        db.expectRefused("an airport without a city", "every airport needs a city",
                INSERT_AIRPORT, "BER", "Berlin Brandenburg Airport", null, "Germany");
        db.expectRefused("an airport without a country", "every airport needs a country",
                INSERT_AIRPORT, "BER", "Berlin Brandenburg Airport", "Berlin", null);
    }

    @Test
    void aPassengerNeedsEveryColumn() {
        insertPassenger("Mikko", "Virtanen", "mikko@example.com", "FI7654321");
        Database db = database();
        db.expectRefused("a passenger without a first_name", "every passenger needs a first name",
                INSERT_PASSENGER, null, "Virtanen", "mikko@example.com", "FI7654321");
        db.expectRefused("a passenger without a last_name", "every passenger needs a last name",
                INSERT_PASSENGER, "Mikko", null, "mikko@example.com", "FI7654321");
        db.expectRefused("a passenger without an email", "every passenger needs an email",
                INSERT_PASSENGER, "Mikko", "Virtanen", null, "FI7654321");
        db.expectRefused("a passenger without a passport_number", "every passenger needs a passport number",
                INSERT_PASSENGER, "Mikko", "Virtanen", "mikko@example.com", null);
    }

    @Test
    void theApiStillWorksAsBefore() {
        get("/api/flights").send()
                .expectStatus(200)
                .expectJson("$[0].flightNumber", "AL101")
                .expectJson("$[5].flightNumber", "AL420");
    }
}
