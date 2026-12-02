package tickets.stage5;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

/** Ticket 5.2: questions about the old system, part 2. Answers that need more than one table. */
@TestMethodOrder(MethodOrderer.MethodName.class)
class Ticket02Test {

    @Test
    void query1PassengerListOfOneFlight() {
        SqlSupport.check("5.2-1", "seat, first_name, last_name", "last_name, A to Z");
    }

    @Test
    void query2FlightsWithCityNames() {
        SqlSupport.check("5.2-2", "flight_number, city of the origin, city of the destination, departure_time",
                "departure_time, earliest first");
    }

    @Test
    void query3FlightsOfOnePassenger() {
        SqlSupport.check("5.2-3", "flight_number, city of the destination, departure_time, price_eur",
                "departure_time, earliest first");
    }

    @Test
    void query4FlightsNobodyBooked() {
        SqlSupport.check("5.2-4", "id, flight_number, status", "id, smallest first");
    }

    @Test
    void query5FlightsFromAnUnknownAirport() {
        SqlSupport.check("5.2-5", "id, flight_number, origin", "id, smallest first");
    }
}
