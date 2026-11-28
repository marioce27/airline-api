package tickets.stage2;

import tickets.support.HttpTicketTest;
import tickets.support.Response;

/** Shared helpers of the stage 2 ticket tests: JSON bodies and "create one first" shortcuts. */
abstract class Stage2Support extends HttpTicketTest {

    static String flightJson(String flightNumber, String origin, String destination, String departureTime,
                             int totalSeats) {
        return "{\"flightNumber\":\"" + flightNumber + "\",\"origin\":\"" + origin + "\",\"destination\":\""
                + destination + "\",\"departureTime\":\"" + departureTime + "\",\"totalSeats\":" + totalSeats + "}";
    }

    static String passengerJson(String firstName, String lastName, String email, String passportNumber) {
        return "{\"firstName\":\"" + firstName + "\",\"lastName\":\"" + lastName + "\",\"email\":\"" + email
                + "\",\"passportNumber\":\"" + passportNumber + "\"}";
    }

    /** Reads the id of the resource in a response body, with a clear failure if it is not a number. */
    static long idOf(Response response) {
        Object id = response.json("$.id");
        if (!(id instanceof Number number)) {
            return response.fail(response.request() + " should return JSON where $.id is a number chosen by the server,"
                    + " but it was " + id + ".");
        }
        return number.longValue();
    }

    /** Adds a flight through POST /api/flights (ticket 2.1) and returns its id. */
    long createFlight(String flightNumber, String origin, String destination, String departureTime, int totalSeats) {
        Response response = post("/api/flights")
                .json(flightJson(flightNumber, origin, destination, departureTime, totalSeats)).send()
                .expectStatus(201, "because adding a flight (ticket 2.1) must work for this ticket");
        return idOf(response);
    }

    /** Registers a passenger through POST /api/passengers (ticket 2.5) and returns the id. */
    long createPassenger(String firstName, String lastName, String email, String passportNumber) {
        Response response = post("/api/passengers")
                .json(passengerJson(firstName, lastName, email, passportNumber)).send()
                .expectStatus(201, "because registering a passenger (ticket 2.5) must work for this ticket");
        return idOf(response);
    }
}
