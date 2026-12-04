package tickets.stage6;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 6.6: the sales report, one line per flight. */
class Ticket06Test extends Stage6Support {

    /** The line of one flight in the report. */
    private Map<String, Object> line(Response report, long flightId) {
        List<Map<String, Object>> lines = report.json("$[*]");
        for (Map<String, Object> entry : lines) {
            if (entry.get("flightId") instanceof Number id && id.longValue() == flightId) {
                return entry;
            }
        }
        return report.fail(report.request() + " should have one entry for every flight, but it has none with"
                + " \"flightId\": " + flightId + ".");
    }

    private void expectLine(Response report, long flightId, int totalSeats, int confirmed, int standby,
                            String revenue, String luggageFees, int loadPercent, String because) {
        Map<String, Object> entry = line(report, flightId);
        boolean right = sameNumber(entry.get("totalSeats"), String.valueOf(totalSeats))
                && sameNumber(entry.get("confirmedBookings"), String.valueOf(confirmed))
                && sameNumber(entry.get("standbyBookings"), String.valueOf(standby))
                && sameNumber(entry.get("ticketRevenueEur"), revenue)
                && sameNumber(entry.get("luggageFeesEur"), luggageFees)
                && sameNumber(entry.get("loadFactorPercent"), String.valueOf(loadPercent));
        if (!right) {
            report.fail(report.request() + " should report for flight " + flightId + ": totalSeats " + totalSeats
                    + ", confirmedBookings " + confirmed + ", standbyBookings " + standby + ", ticketRevenueEur "
                    + revenue + ", luggageFeesEur " + luggageFees + ", loadFactorPercent " + loadPercent + " ("
                    + because + "), but its entry was " + entry + ".");
        }
    }

    private Response report() {
        return get("/api/reports/sales").send().expectStatus(200).expectContentType("application/json");
    }

    @Test
    void aFlightWithoutBookingsIsInTheReportWithZeros() {
        long empty = flight(90);
        Response report = report();
        expectLine(report, empty, 90, 0, 0, "0", "0", 0, "nobody booked it");
        Map<String, Object> entry = line(report, empty);
        if (!flightNumberOf(empty).equals(entry.get("flightNumber"))) {
            report.fail(report.request() + " should carry the flightNumber " + flightNumberOf(empty) + " in the entry"
                    + " of flight " + empty + ", but the entry was " + entry + ".");
        }
        line(report, 1);
        line(report, 6);
    }

    @Test
    void confirmedBookingsMakeTheRevenue() {
        long flight = flight(8);
        bookingRow(flight, passenger("Arta", "Hoxha"), "CONFIRMED", "100.00");
        bookingRow(flight, passenger("Luca", "Rossi"), "CONFIRMED", "80.50");
        bookingRow(flight, passenger("Sara", "Berisha"), "CONFIRMED", "120.00");
        bookingRow(flight, passenger("Elif", "Kaya"), "CANCELLED", "500.00");
        bookingRow(flight, passenger("Mikko", "Virtanen"), "STANDBY", "60.00");
        expectLine(report(), flight, 8, 3, 1, "300.50", "0", 38,
                "three confirmed tickets of 100.00, 80.50 and 120.00; the cancelled 500.00 and the standby 60.00 do"
                        + " not count as revenue; 3 of 8 seats is 37.5 percent, rounded to 38");
    }

    @Test
    void luggageDoesNotMultiplyTheTicketRevenue() {
        long flight = flight(10);
        long withLuggage = bookingRow(flight, passenger("Arta", "Hoxha"), "CONFIRMED", "200.00");
        luggageRow(withLuggage, 20, "0");
        luggageRow(withLuggage, 10, "56.00");
        luggageRow(withLuggage, 5, "40.00");
        bookingRow(flight, passenger("Luca", "Rossi"), "CONFIRMED", "100.00");
        long cancelled = bookingRow(flight, passenger("Sara", "Berisha"), "CANCELLED", "150.00");
        luggageRow(cancelled, 30, "56.00");
        expectLine(report(), flight, 10, 2, 0, "300.00", "96.00", 20,
                "two confirmed tickets of 200.00 and 100.00; the first has three pieces of luggage with fees of 0,"
                        + " 56 and 40, and its ticket still counts once; the luggage of the cancelled booking does"
                        + " not count");
    }

    @Test
    void theLoadFactorIsRoundedToAWholePercent() {
        long third = flight(3);
        bookingRow(third, passenger("Arta", "Hoxha"), "CONFIRMED", "10.00");
        long twoThirds = flight(3);
        bookingRow(twoThirds, passenger("Luca", "Rossi"), "CONFIRMED", "10.00");
        bookingRow(twoThirds, passenger("Sara", "Berisha"), "CONFIRMED", "10.00");
        long eighth = flight(8);
        bookingRow(eighth, passenger("Elif", "Kaya"), "CONFIRMED", "10.00");
        long full = flight(2);
        bookingRow(full, passenger("Mikko", "Virtanen"), "CONFIRMED", "10.00");
        bookingRow(full, passenger("Jonas", "Lind"), "CONFIRMED", "10.00");
        Response report = report();
        expectLine(report, third, 3, 1, 0, "10.00", "0", 33, "1 of 3 seats is 33.3 percent");
        expectLine(report, twoThirds, 3, 2, 0, "20.00", "0", 67, "2 of 3 seats is 66.7 percent");
        expectLine(report, eighth, 8, 1, 0, "10.00", "0", 13, "1 of 8 seats is 12.5 percent, and a half rounds up");
        expectLine(report, full, 2, 2, 0, "20.00", "0", 100, "both seats are sold");
    }

    @Test
    void theReportIsSortedByRevenueThenFlightNumber() {
        long cheap = flight(10);
        bookingRow(cheap, passenger("Arta", "Hoxha"), "CONFIRMED", "40.00");
        long rich = flight(10);
        bookingRow(rich, passenger("Luca", "Rossi"), "CONFIRMED", "9000.00");
        long sameA = flight(10);
        long sameB = flight(10);
        bookingRow(sameB, passenger("Sara", "Berisha"), "CONFIRMED", "777.00");
        bookingRow(sameA, passenger("Elif", "Kaya"), "CONFIRMED", "777.00");
        Response report = report();
        List<Map<String, Object>> lines = report.json("$[*]");
        for (int i = 1; i < lines.size(); i++) {
            BigDecimal before = new BigDecimal(String.valueOf(lines.get(i - 1).get("ticketRevenueEur")));
            BigDecimal here = new BigDecimal(String.valueOf(lines.get(i).get("ticketRevenueEur")));
            String numberBefore = String.valueOf(lines.get(i - 1).get("flightNumber"));
            String numberHere = String.valueOf(lines.get(i).get("flightNumber"));
            if (before.compareTo(here) < 0 || (before.compareTo(here) == 0 && numberBefore.compareTo(numberHere) > 0)) {
                report.fail(report.request() + " should be sorted by ticketRevenueEur, highest first, and flights"
                        + " with the same revenue by flightNumber from A to Z. But " + numberBefore + " (revenue "
                        + before + ") comes directly before " + numberHere + " (revenue " + here + ").");
            }
        }
        List<Object> ids = report.json("$[*].flightId");
        List<Long> order = ids.stream().map(id -> ((Number) id).longValue()).toList();
        if (order.indexOf(rich) != 0) {
            report.fail(report.request() + " should start with flight " + rich + ", which has a revenue of 9000.00,"
                    + " but it is at position " + (order.indexOf(rich) + 1) + ".");
        }
        if (order.indexOf(sameA) + 1 != order.indexOf(sameB) || order.indexOf(sameB) > order.indexOf(cheap)) {
            report.fail(report.request() + " should list flight " + sameA + " (" + flightNumberOf(sameA)
                    + ") directly before flight " + sameB + " (" + flightNumberOf(sameB) + "), because both have a"
                    + " revenue of 777.00, and both before flight " + cheap + " with 40.00. The order of the flight"
                    + " ids was " + order + ".");
        }
    }

    @Test
    void cancellingABookingChangesTheReport() {
        long flight = flight(4);
        long first = confirmed(flight, passenger("Arta", "Hoxha"));
        confirmed(flight, passenger("Luca", "Rossi"));
        expectLine(report(), flight, 4, 2, 0, "200.00", "0", 50, "two confirmed tickets of 100.00");
        post("/api/bookings/" + first + "/cancel").send().expectStatus(200);
        expectLine(report(), flight, 4, 1, 0, "100.00", "0", 25, "one of the two tickets was cancelled");
    }

    @Test
    void theDatabaseDoesTheCounting() {
        long last = 0;
        for (int i = 0; i < 40; i++) {
            last = flight(20);
            long booking = bookingRow(last, passenger("Traveller", "Name" + i), "CONFIRMED", "50.00");
            bookingRow(last, passenger("Second", "Name" + i), "CONFIRMED", "25.00");
            luggageRow(booking, 30, "56.00");
        }
        Response[] answer = new Response[1];
        OptionalLong statements = database().statementsWhile(
                () -> answer[0] = get("/api/reports/sales").send());
        answer[0].expectStatus(200);
        expectLine(answer[0], last, 20, 2, 0, "75.00", "56.00", 10, "two confirmed tickets of 50.00 and 25.00, one"
                + " piece of luggage with a fee of 56.00");
        expectAtMostStatements(statements, 4, "GET /api/reports/sales (more than 40 flights)",
                "Your code asks the database again for every flight. Let the database group, count and add up: one"
                        + " query for the bookings of all flights, one for the luggage fees of all flights.");
    }
}
