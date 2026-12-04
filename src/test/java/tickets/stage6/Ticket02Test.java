package tickets.stage6;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 6.2: no overbooking, no double booking. */
class Ticket02Test extends Stage6Support {

    @Test
    void aCancelledFlightCannotBeBooked() {
        long passenger = passenger("Arta", "Hoxha");
        confirmed(flight(5), passenger);
        long cancelledFlight = flight(newFlightNumber(), "TIA", "VIE", 5, "CANCELLED");
        Response refused = expectProblem(book(cancelledFlight, passenger), 409,
                "because flight " + cancelledFlight + " is CANCELLED");
        if (database().count("bookings WHERE flight_id = " + cancelledFlight) != 0) {
            refused.fail(refused.request() + " was refused, so the table bookings should have no row for flight "
                    + cancelledFlight + ", but it has one.");
        }
    }

    @Test
    void aPassengerCannotBookTheSameFlightTwice() {
        long flight = flight(5);
        long arta = passenger("Arta", "Hoxha");
        long luca = passenger("Luca", "Rossi");
        confirmed(flight, arta);
        expectProblem(book(flight, arta), 409, "because passenger " + arta + " already has a booking on flight "
                + flight);
        confirmed(flight, luca);
        confirmed(flight(5), arta);
        if (confirmedRows(flight) != 2) {
            Assertions.fail("Flight " + flight + " should have 2 confirmed bookings (two different passengers, the"
                    + " second attempt of the first one was refused), but the table has " + confirmedRows(flight)
                    + ".");
        }
    }

    @Test
    void aFullFlightCannotBeBooked() {
        long flight = flight(2);
        confirmed(flight, passenger("Arta", "Hoxha"));
        confirmed(flight, passenger("Luca", "Rossi"));
        long third = passenger("Sara", "Berisha");
        expectProblem(book(flight, third), 409, "because flight " + flight + " has 2 seats and 2 confirmed bookings");
        if (confirmedRows(flight) != 2) {
            Assertions.fail("Flight " + flight + " has 2 seats, so it should have 2 confirmed bookings, but the table"
                    + " has " + confirmedRows(flight) + ".");
        }
        confirmed(flight(2), third);
    }

    @Test
    void aBookingCanBeCancelledOnce() {
        long flight = flight(5);
        long booking = confirmed(flight, passenger("Elif", "Kaya"));
        cancel(booking)
                .expectStatus(200, "because booking " + booking + " exists and is CONFIRMED")
                .expectJson("$.id", booking)
                .expectJson("$.flightId", flight)
                .expectJson("$.status", "CANCELLED");
        expectStatusOf(booking, "CANCELLED", "after it was cancelled (the row is kept, not deleted)");
        expectProblem(cancel(booking), 409, "because booking " + booking + " is already cancelled");
        expectProblem(cancel(999999), 404, "because no booking has id 999999");
        get("/api/flights/" + flight + "/bookings").send()
                .expectStatus(200)
                .expectJsonList("$[*].status", List.of("CANCELLED"));
    }

    @Test
    void aCancelledBookingFreesItsSeat() {
        long flight = flight(1);
        long arta = passenger("Arta", "Hoxha");
        long luca = passenger("Luca", "Rossi");
        long first = confirmed(flight, arta);
        expectProblem(book(flight, luca), 409, "because the only seat of flight " + flight + " is taken");
        cancel(first).expectStatus(200);
        confirmed(flight, luca);
        expectProblem(book(flight, arta), 409, "because the only seat of flight " + flight + " is taken again");
    }

    @Test
    void afterCancellingAPassengerMayBookTheFlightAgain() {
        long flight = flight(3);
        long arta = passenger("Arta", "Hoxha");
        long first = confirmed(flight, arta);
        cancel(first).expectStatus(200);
        long second = confirmed(flight, arta);
        if (second == first) {
            Assertions.fail("Booking the flight again after a cancellation should create a new booking with a new"
                    + " id, but it got the id " + first + " of the cancelled one.");
        }
        get("/api/flights/" + flight + "/bookings").send()
                .expectStatus(200)
                .expectJsonList("$[*].status", List.of("CANCELLED", "CONFIRMED"));
    }

    @Test
    void theSeatsOfAFlightCanBeAsked() {
        long flight = flight(4);
        get("/api/flights/" + flight + "/seats").send()
                .expectStatus(200)
                .expectJson("$.flightId", flight)
                .expectJson("$.totalSeats", 4)
                .expectJson("$.bookedSeats", 0)
                .expectJson("$.freeSeats", 4);
        confirmed(flight, passenger("Arta", "Hoxha"));
        long second = confirmed(flight, passenger("Luca", "Rossi"));
        long third = confirmed(flight, passenger("Sara", "Berisha"));
        cancel(third).expectStatus(200);
        get("/api/flights/" + flight + "/seats").send()
                .expectStatus(200)
                .expectJson("$.bookedSeats", 2)
                .expectJson("$.freeSeats", 2);
        cancel(second).expectStatus(200);
        get("/api/flights/" + flight + "/seats").send()
                .expectStatus(200)
                .expectJson("$.bookedSeats", 1)
                .expectJson("$.freeSeats", 3);
        expectProblem(get("/api/flights/999999/seats").send(), 404, "because no flight has id 999999");
    }

    @Test
    void aFlightCannotShrinkBelowItsBookings() {
        long flight = flight(5);
        String number = flightNumberOf(flight);
        confirmed(flight, passenger("Arta", "Hoxha"));
        confirmed(flight, passenger("Luca", "Rossi"));
        long third = confirmed(flight, passenger("Sara", "Berisha"));
        expectProblem(put("/api/flights/" + flight).json(flightJson(number, 2)).send(), 409,
                "because flight " + flight + " has 3 confirmed bookings and cannot go down to 2 seats");
        get("/api/flights/" + flight).send().expectStatus(200).expectJson("$.totalSeats", 5);
        put("/api/flights/" + flight).json(flightJson(number, 3)).send()
                .expectStatus(200, "because 3 seats are enough for 3 confirmed bookings")
                .expectJson("$.totalSeats", 3);
        cancel(third).expectStatus(200);
        put("/api/flights/" + flight).json(flightJson(number, 2)).send()
                .expectStatus(200, "because after one cancellation 2 seats are enough for 2 confirmed bookings");
    }

    @Test
    void aFlightWithBookingsCannotBeRemoved() {
        long flight = flight(5);
        long booking = confirmed(flight, passenger("Arta", "Hoxha"));
        expectProblem(delete("/api/flights/" + flight).send(), 409, "because flight " + flight + " has a booking");
        get("/api/flights/" + flight).send().expectStatus(200, "because the refused DELETE removed nothing");
        cancel(booking).expectStatus(200);
        expectProblem(delete("/api/flights/" + flight).send(), 409,
                "because flight " + flight + " still has a booking, even if it is cancelled");
        long empty = flight(5);
        delete("/api/flights/" + empty).send().expectStatus(204, "because flight " + empty + " has no bookings");
    }

    @Test
    void aPassengerWithBookingsCannotBeRemoved() {
        long passenger = passenger("Arta", "Hoxha");
        long booking = confirmed(flight(5), passenger);
        expectProblem(delete("/api/passengers/" + passenger).send(), 409,
                "because passenger " + passenger + " has a booking");
        get("/api/passengers/" + passenger).send().expectStatus(200, "because the refused DELETE removed nothing");
        cancel(booking).expectStatus(200);
        expectProblem(delete("/api/passengers/" + passenger).send(), 409,
                "because passenger " + passenger + " still has a booking, even if it is cancelled");
        long free = passenger("Luca", "Rossi");
        delete("/api/passengers/" + free).send().expectStatus(204, "because passenger " + free + " has no bookings");
    }

    @Test
    void theChecksComeInOrder() {
        long full = flight(1);
        long arta = passenger("Arta", "Hoxha");
        confirmed(full, arta);
        expectProblem(post("/api/flights/" + full + "/bookings").json("{\"priceEur\":50}").send(), 400,
                "because the body has no passengerId (a wrong body is refused before anything else is looked at)");
        expectProblem(post("/api/flights/" + full + "/bookings").json(bookingJson(999999, "50")).send(), 404,
                "because no passenger has id 999999 (what does not exist is reported before the flight being full)");
    }

    @Test
    void manyRequestsAtTheSameMomentNeverOverbook() throws Exception {
        int seats = 3;
        int travellers = 12;
        long flight = flight(seats);
        List<Long> passengers = new ArrayList<>();
        for (int i = 0; i < travellers; i++) {
            passengers.add(passenger("Traveller", "Number" + i));
        }
        ExecutorService pool = Executors.newFixedThreadPool(travellers);
        CountDownLatch ready = new CountDownLatch(travellers);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> answers = new ArrayList<>();
        try {
            for (long passenger : passengers) {
                answers.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return book(flight, passenger).status();
                }));
            }
            ready.await(10, TimeUnit.SECONDS);
            go.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> answer : answers) {
                statuses.add(answer.get(60, TimeUnit.SECONDS));
            }
            long confirmedRows = confirmedRows(flight);
            if (confirmedRows != seats) {
                Assertions.fail(travellers + " passengers tried to book flight " + flight + " at the same moment. It"
                        + " has " + seats + " seats, so exactly " + seats + " bookings should be CONFIRMED, but the"
                        + " table bookings has " + confirmedRows + " confirmed rows for it. The answers were "
                        + statuses + ". Two requests must not both see the same free seat.");
            }
            long created = statuses.stream().filter(status -> status == 201).count();
            long refused = statuses.stream().filter(status -> status == 409).count();
            if (created != seats || refused != travellers - seats) {
                Assertions.fail(travellers + " passengers tried to book flight " + flight + " (" + seats + " seats)"
                        + " at the same moment. " + seats + " requests should be answered 201 and " + (travellers
                        + -seats) + " should be answered 409, but the answers were " + statuses + ".");
            }
        } finally {
            pool.shutdownNow();
        }
        get("/api/flights/" + flight + "/seats").send()
                .expectStatus(200)
                .expectJson("$.bookedSeats", seats)
                .expectJson("$.freeSeats", 0);
    }
}
