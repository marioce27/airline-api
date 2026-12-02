package tickets.stage5;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

/** Ticket 5.1: questions about the old system, part 1. One table per query. */
@TestMethodOrder(MethodOrderer.MethodName.class)
class Ticket01Test {

    @Test
    void query1AllAirports() {
        SqlSupport.check("5.1-1", "code, name, city, country", "code, A to Z");
    }

    @Test
    void query2DeparturesFromTirana() {
        SqlSupport.check("5.1-2", "flight_number, destination, departure_time", "departure_time, earliest first");
    }

    @Test
    void query3NextThreeDeparturesFromVienna() {
        SqlSupport.check("5.1-3", "flight_number, destination, departure_time, status",
                "departure_time, earliest first, and only the first three rows are wanted");
    }

    @Test
    void query4PassengersWithoutEmail() {
        SqlSupport.check("5.1-4", "id, first_name, last_name", "id, smallest first");
    }

    @Test
    void query5PassengersAtExampleOrg() {
        SqlSupport.check("5.1-5", "first_name, last_name, email",
                "last_name, A to Z, and passengers with the same last name by first_name, A to Z");
    }

    @Test
    void query6FlightsIntoTheSnow() {
        SqlSupport.check("5.1-6", "flight_number, destination, departure_time, status",
                "departure_time, earliest first");
    }
}
