package tickets.stage6;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 6.3: a standby list when a flight is full. */
class Ticket03Test extends Stage6Support {

    private void expectStandbyList(long flight, List<Long> bookingIds, String because) {
        Response list = get("/api/flights/" + flight + "/standby").send().expectStatus(200);
        List<Long> found = ids(list, "$[*].id");
        if (!found.equals(bookingIds)) {
            list.fail(list.request() + " should return the standby bookings " + bookingIds + " in this order "
                    + because + ", but returned " + found + ".");
        }
    }

    @Test
    void aFullFlightTakesStandbyBookings() {
        long flight = flight(1);
        confirmed(flight, passenger("Arta", "Hoxha"));
        long luca = passenger("Luca", "Rossi");
        Response waiting = bookOrWait(flight, luca)
                .expectStatus(201, "because flight " + flight + " is full and the request says \"standby\": true")
                .expectJson("$.status", "STANDBY")
                .expectJson("$.flightId", flight)
                .expectJson("$.passengerId", luca);
        expectStatusOf(idOf(waiting), "STANDBY", "because the flight was full");
        if (confirmedRows(flight) != 1) {
            waiting.fail("Flight " + flight + " has 1 seat, so it should still have 1 confirmed booking, but the"
                    + " table has " + confirmedRows(flight) + ".");
        }
    }

    @Test
    void standbyOnlyHappensWhenTheFlightIsFullAndTheRequestAsksForIt() {
        long flight = flight(1);
        bookOrWait(flight, passenger("Arta", "Hoxha"))
                .expectStatus(201)
                .expectJson("$.status", "CONFIRMED");
        long luca = passenger("Luca", "Rossi");
        expectProblem(book(flight, luca), 409, "because flight " + flight + " is full and the request did not ask"
                + " for standby");
        expectProblem(post("/api/flights/" + flight + "/bookings")
                        .json("{\"passengerId\":" + luca + ",\"priceEur\":100,\"standby\":false}").send(), 409,
                "because flight " + flight + " is full and the request says \"standby\": false");
        waiting(flight, luca);
    }

    @Test
    void theStandbyListIsInTheOrderOfJoining() {
        long flight = flight(1);
        confirmed(flight, passenger("Arta", "Hoxha"));
        long first = waiting(flight, passenger("Luca", "Rossi"));
        long second = waiting(flight, passenger("Sara", "Berisha"));
        long third = waiting(flight, passenger("Elif", "Kaya"));
        expectStandbyList(flight, List.of(first, second, third), "(who joined first is first)");
        get("/api/flights/" + flight + "/standby").send()
                .expectStatus(200)
                .expectJsonList("$[*].status", List.of("STANDBY", "STANDBY", "STANDBY"));
        expectStandbyList(flight(5), List.of(), "(nobody is waiting for a flight with free seats)");
        expectProblem(get("/api/flights/999999/standby").send(), 404, "because no flight has id 999999");
    }

    @Test
    void whenASeatIsCancelledTheFirstOfTheListGetsIt() {
        long flight = flight(1);
        long seat = confirmed(flight, passenger("Arta", "Hoxha"));
        long first = waiting(flight, passenger("Luca", "Rossi"));
        long second = waiting(flight, passenger("Sara", "Berisha"));
        cancel(seat).expectStatus(200).expectJson("$.status", "CANCELLED");
        expectStatusOf(first, "CONFIRMED", "because it was first on the standby list when a seat became free");
        expectStatusOf(second, "STANDBY", "because only one seat became free");
        expectStandbyList(flight, List.of(second), "(the first one got the seat)");
        get("/api/flights/" + flight + "/seats").send()
                .expectStatus(200)
                .expectJson("$.bookedSeats", 1)
                .expectJson("$.freeSeats", 0)
                .expectJson("$.standby", 1);
    }

    @Test
    void severalCancellationsMoveTheListUpOneByOne() {
        long flight = flight(2);
        long seatA = confirmed(flight, passenger("Arta", "Hoxha"));
        long seatB = confirmed(flight, passenger("Luca", "Rossi"));
        long first = waiting(flight, passenger("Sara", "Berisha"));
        long second = waiting(flight, passenger("Elif", "Kaya"));
        long third = waiting(flight, passenger("Mikko", "Virtanen"));
        cancel(seatB).expectStatus(200);
        expectStatusOf(first, "CONFIRMED", "after the first cancellation");
        expectStandbyList(flight, List.of(second, third), "after the first cancellation");
        cancel(seatA).expectStatus(200);
        expectStatusOf(second, "CONFIRMED", "after the second cancellation");
        expectStandbyList(flight, List.of(third), "after the second cancellation");
        cancel(first).expectStatus(200);
        expectStatusOf(third, "CONFIRMED", "after the third cancellation");
        expectStandbyList(flight, List.of(), "after the third cancellation");
        get("/api/flights/" + flight + "/seats").send()
                .expectStatus(200)
                .expectJson("$.bookedSeats", 2)
                .expectJson("$.standby", 0);
    }

    @Test
    void leavingTheStandbyListMovesNobodyToASeat() {
        long flight = flight(1);
        long seat = confirmed(flight, passenger("Arta", "Hoxha"));
        long first = waiting(flight, passenger("Luca", "Rossi"));
        long second = waiting(flight, passenger("Sara", "Berisha"));
        cancel(first).expectStatus(200).expectJson("$.status", "CANCELLED");
        expectStatusOf(seat, "CONFIRMED", "because cancelling a standby booking frees no seat");
        expectStatusOf(second, "STANDBY", "because cancelling a standby booking frees no seat");
        expectStandbyList(flight, List.of(second), "(the first one left the list)");
    }

    @Test
    void moreSeatsGoToTheStandbyListInOrder() {
        long flight = flight(1);
        String number = flightNumberOf(flight);
        confirmed(flight, passenger("Arta", "Hoxha"));
        long first = waiting(flight, passenger("Luca", "Rossi"));
        long second = waiting(flight, passenger("Sara", "Berisha"));
        long third = waiting(flight, passenger("Elif", "Kaya"));
        put("/api/flights/" + flight).json(flightJson(number, 3)).send()
                .expectStatus(200)
                .expectJson("$.totalSeats", 3);
        expectStatusOf(first, "CONFIRMED", "because the flight grew from 1 to 3 seats and it was first on the list");
        expectStatusOf(second, "CONFIRMED", "because the flight grew from 1 to 3 seats and it was second on the list");
        expectStatusOf(third, "STANDBY", "because only two seats were added");
        expectStandbyList(flight, List.of(third), "after two more seats were added");
        get("/api/flights/" + flight + "/seats").send()
                .expectStatus(200)
                .expectJson("$.totalSeats", 3)
                .expectJson("$.bookedSeats", 3)
                .expectJson("$.freeSeats", 0)
                .expectJson("$.standby", 1);
    }

    @Test
    void aPassengerIsOnTheListOnlyOnce() {
        long flight = flight(1);
        confirmed(flight, passenger("Arta", "Hoxha"));
        long luca = passenger("Luca", "Rossi");
        long sara = passenger("Sara", "Berisha");
        long first = waiting(flight, luca);
        long second = waiting(flight, sara);
        expectProblem(bookOrWait(flight, luca), 409,
                "because passenger " + luca + " is already on the standby list of flight " + flight);
        cancel(first).expectStatus(200);
        long again = waiting(flight, luca);
        expectStandbyList(flight, List.of(second, again), "(who leaves and joins again is last)");
    }

    @Test
    void theSeatsAnswerCountsWhoIsWaiting() {
        long flight = flight(2);
        get("/api/flights/" + flight + "/seats").send()
                .expectStatus(200)
                .expectJson("$.standby", 0);
        confirmed(flight, passenger("Arta", "Hoxha"));
        confirmed(flight, passenger("Luca", "Rossi"));
        waiting(flight, passenger("Sara", "Berisha"));
        waiting(flight, passenger("Elif", "Kaya"));
        get("/api/flights/" + flight + "/seats").send()
                .expectStatus(200)
                .expectJson("$.totalSeats", 2)
                .expectJson("$.bookedSeats", 2)
                .expectJson("$.freeSeats", 0)
                .expectJson("$.standby", 2);
    }
}
