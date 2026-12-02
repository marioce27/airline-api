package tickets.stage5;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

/** Ticket 5.3: questions about the old system, part 3. Counting, adding up and averaging per group. */
@TestMethodOrder(MethodOrderer.MethodName.class)
class Ticket03Test {

    @Test
    void query1FlightsPerOrigin() {
        SqlSupport.check("5.3-1", "origin, number of flights",
                "the number of flights, largest first, and origins with the same number by origin, A to Z");
    }

    @Test
    void query2FlightNumbersUsedTwice() {
        SqlSupport.check("5.3-2", "flight_number, number of flights", "flight_number, A to Z");
    }

    @Test
    void query3FlightsThatSellWell() {
        SqlSupport.check("5.3-3", "flight_id, number of bookings, sum of price_eur",
                "the sum of price_eur, largest first");
    }

    @Test
    void query4AveragePricePerDestination() {
        SqlSupport.check("5.3-4", "destination, number of bookings, average price_eur",
                "the average price, largest first");
    }

    @Test
    void query5ThreeBestCustomers() {
        SqlSupport.check("5.3-5", "first_name, last_name, sum of price_eur",
                "the sum of price_eur, largest first, and only the first three rows are wanted");
    }
}
