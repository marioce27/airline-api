package tickets.stage6;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import tickets.support.Database;
import tickets.support.Response;

/** Ticket 6.4: check in luggage, with a free allowance and a fee for every kilo above it. */
class Ticket04Test extends Stage6Support {

    private long newBooking() {
        return confirmed(flight(20), passenger("Arta", "Hoxha"));
    }

    private void expectPiece(long booking, int weightKg, int feeEur, String because) {
        addLuggage(booking, weightKg)
                .expectStatus(201, "because booking " + booking + " is CONFIRMED and may check in this piece")
                .expectJson("$.bookingId", booking)
                .expectJson("$.weightKg", weightKg)
                .expectJson("$.feeEur", feeEur);
        // the message of expectJson already names the request; "because" documents the rule for the reader
        Assertions.assertNotNull(because);
    }

    @Test
    void aPieceInsideTheFreeAllowanceCostsNothing() {
        long booking = newBooking();
        Response piece = addLuggage(booking, 18)
                .expectStatus(201)
                .expectContentType("application/json")
                .expectJson("$.bookingId", booking)
                .expectJson("$.weightKg", 18)
                .expectJson("$.feeEur", 0);
        idOf(piece);
    }

    @Test
    void everyKiloAboveTheAllowanceCostsTheFee() {
        long booking = newBooking();
        expectPiece(booking, 20, 0, "20 of 23 free kilos used");
        expectPiece(booking, 10, 56, "30 kilos in total: 7 above 23, at 8 EUR");
        expectPiece(booking, 5, 40, "all 5 kilos are above the allowance");
        Response all = get("/api/bookings/" + booking + "/luggage").send()
                .expectStatus(200)
                .expectJson("$.bookingId", booking)
                .expectJsonList("$.pieces[*].weightKg", List.of(20, 10, 5))
                .expectJson("$.totalWeightKg", 35)
                .expectJson("$.totalFeeEur", 96)
                .expectJson("$.freeAllowanceKg", 23);
        List<Object> fees = all.json("$.pieces[*].feeEur");
        if (fees.size() != 3 || !sameNumber(fees.get(0), "0") || !sameNumber(fees.get(1), "56")
                || !sameNumber(fees.get(2), "40")) {
            all.fail(all.request() + " should list the fees 0, 56 and 40 for the pieces of 20, 10 and 5 kg (23 kg are"
                    + " free, each kilo above costs 8 EUR), but listed " + fees + ".");
        }
    }

    @Test
    void theAllowanceItselfIsStillFree() {
        long booking = newBooking();
        expectPiece(booking, 23, 0, "exactly the allowance");
        expectPiece(booking, 1, 8, "one kilo above");
        get("/api/bookings/" + booking + "/luggage").send()
                .expectStatus(200)
                .expectJson("$.totalWeightKg", 24)
                .expectJson("$.totalFeeEur", 8);
    }

    @Test
    void onePieceCanCrossTheAllowanceByItself() {
        long booking = newBooking();
        expectPiece(booking, 30, 56, "7 kilos above");
        expectPiece(booking, 2, 16, "2 more kilos above");
        expectPiece(booking, 1, 8, "1 more kilo above");
        get("/api/bookings/" + booking + "/luggage").send()
                .expectStatus(200)
                .expectJson("$.totalWeightKg", 33)
                .expectJson("$.totalFeeEur", 80);
    }

    @Test
    void aBookingWithoutLuggageHasAnEmptyList() {
        long booking = newBooking();
        get("/api/bookings/" + booking + "/luggage").send()
                .expectStatus(200)
                .expectJson("$.bookingId", booking)
                .expectJsonArraySize("$.pieces", 0)
                .expectJson("$.totalWeightKg", 0)
                .expectJson("$.totalFeeEur", 0)
                .expectJson("$.freeAllowanceKg", 23);
    }

    @Test
    void theWeightIsChecked() {
        long booking = newBooking();
        String address = "/api/bookings/" + booking + "/luggage";
        expectFieldErrors(expectProblem(post(address).json("{}").send(), 400, "because the body has no weightKg"),
                "weightKg");
        expectFieldErrors(expectProblem(addLuggage(booking, 0), 400, "because a piece weighs at least 1 kg"),
                "weightKg");
        expectFieldErrors(expectProblem(addLuggage(booking, -4), 400, "because a piece weighs at least 1 kg"),
                "weightKg");
        expectFieldErrors(expectProblem(addLuggage(booking, 33), 400, "because one piece may weigh at most 32 kg"),
                "weightKg");
        get(address).send().expectStatus(200).expectJsonArraySize("$.pieces", 0);
        addLuggage(booking, 1).expectStatus(201, "because 1 kg is allowed");
        addLuggage(booking, 32).expectStatus(201, "because 32 kg is allowed");
    }

    @Test
    void aBookingHasAtMostThreePieces() {
        long booking = newBooking();
        addLuggage(booking, 5).expectStatus(201);
        addLuggage(booking, 5).expectStatus(201);
        addLuggage(booking, 5).expectStatus(201);
        Response fourth = expectProblem(addLuggage(booking, 5), 409,
                "because booking " + booking + " already has 3 pieces of luggage");
        long rows = database().count("luggage WHERE booking_id = " + booking);
        if (rows != 3) {
            fourth.fail("Booking " + booking + " should have 3 rows in the table luggage after the fourth piece was"
                    + " refused, but it has " + rows + ".");
        }
    }

    @Test
    void onlyAConfirmedBookingCanCheckInLuggage() {
        long flight = flight(20);
        long confirmedBooking = confirmed(flight, passenger("Arta", "Hoxha"));
        addLuggage(confirmedBooking, 10).expectStatus(201);
        long waiting = bookingRow(flight, passenger("Luca", "Rossi"), "STANDBY", "100.00");
        expectProblem(addLuggage(waiting, 10), 409, "because booking " + waiting + " is STANDBY, not CONFIRMED");
        long cancelled = bookingRow(flight, passenger("Sara", "Berisha"), "CANCELLED", "100.00");
        expectProblem(addLuggage(cancelled, 10), 409, "because booking " + cancelled + " is CANCELLED");
        expectProblem(addLuggage(999999, 10), 404, "because no booking has id 999999");
        expectProblem(get("/api/bookings/999999/luggage").send(), 404, "because no booking has id 999999");
    }

    @Test
    void aPieceIsARowInTheTableLuggage() {
        long booking = newBooking();
        Response created = addLuggage(booking, 28).expectStatus(201);
        long id = idOf(created);
        List<Map<String, Object>> rows = database().rows("SELECT booking_id, weight_kg, fee_eur FROM luggage WHERE"
                + " id = ?", id);
        if (rows.size() != 1 || ((Number) rows.get(0).get("booking_id")).longValue() != booking
                || ((Number) rows.get(0).get("weight_kg")).intValue() != 28
                || new BigDecimal(String.valueOf(rows.get(0).get("fee_eur"))).compareTo(new BigDecimal("40")) != 0) {
            created.fail("After " + created.request() + " the table luggage should have the row id " + id
                    + " with booking_id " + booking + ", weight_kg 28 and fee_eur 40 (5 kilos above 23, at 8 EUR),"
                    + " but found " + rows + ".");
        }
    }

    @Test
    void piecesWrittenWithSqlCount() {
        long booking = newBooking();
        long first = luggageRow(booking, 20, "0");
        Response all = get("/api/bookings/" + booking + "/luggage").send()
                .expectStatus(200)
                .expectJsonList("$.pieces[*].weightKg", List.of(20))
                .expectJson("$.totalWeightKg", 20);
        if (!ids(all, "$.pieces[*].id").equals(List.of(first))) {
            all.fail(all.request() + " should list the piece with id " + first + " that was inserted into the table"
                    + " luggage with SQL, but listed the ids " + ids(all, "$.pieces[*].id") + ".");
        }
        addLuggage(booking, 5)
                .expectStatus(201)
                .expectJson("$.feeEur", 16);
    }

    @Test
    void theTableLuggageHasItsRules() {
        long booking = newBooking();
        luggageRow(booking, 1, "0");
        luggageRow(booking, 32, "72.00");
        Database db = database();
        db.expectRefused("a piece of luggage for booking 999999, which does not exist",
                "booking_id must be the id of an existing booking (a foreign key)", INSERT_LUGGAGE, 999999, 10,
                BigDecimal.ZERO);
        db.expectRefused("a piece of luggage without a booking_id", "every piece belongs to a booking",
                INSERT_LUGGAGE, null, 10, BigDecimal.ZERO);
        db.expectRefused("a piece of luggage of 0 kg", "weight_kg is between 1 and 32", INSERT_LUGGAGE, booking, 0,
                BigDecimal.ZERO);
        db.expectRefused("a piece of luggage of 33 kg", "weight_kg is between 1 and 32", INSERT_LUGGAGE, booking, 33,
                BigDecimal.ZERO);
        db.expectRefused("a piece of luggage without a weight_kg", "every piece has a weight", INSERT_LUGGAGE,
                booking, null, BigDecimal.ZERO);
        db.expectRefused("a piece of luggage with the fee -8", "a fee is 0 or more", INSERT_LUGGAGE, booking, 10,
                new BigDecimal("-8"));
        db.expectRefused("a piece of luggage without a fee_eur", "every piece has a fee, even if it is 0",
                INSERT_LUGGAGE, booking, 10, null);
    }

    @Test
    void theAllowanceAndTheFeeComeFromTheSettings() {
        String when = "When the application is started with airline.free-baggage-kg=30 and"
                + " airline.extra-kg-fee-eur=5";
        try (RunningApp other = start("luggage-settings", "--airline.free-baggage-kg=30",
                "--airline.extra-kg-fee-eur=5")) {
            String passenger = other.expect(201, "POST", "/api/passengers",
                    "{\"firstName\":\"Arta\",\"lastName\":\"Hoxha\",\"email\":\"arta@example.com\","
                            + "\"passportNumber\":\"AB1234567\"}", when);
            Number passengerId = read(passenger, "$.id");
            String booking = other.expect(201, "POST", "/api/flights/1/bookings",
                    bookingJson(passengerId.longValue(), "100"), when);
            Number bookingId = read(booking, "$.id");
            String address = "/api/bookings/" + bookingId + "/luggage";
            String first = other.expect(201, "POST", address, "{\"weightKg\":28}", when);
            if (!sameNumber(read(first, "$.feeEur"), "0")) {
                Assertions.fail(when + ", a first piece of 28 kg should cost 0 (30 kg are free), but the answer was "
                        + first);
            }
            String second = other.expect(201, "POST", address, "{\"weightKg\":10}", when);
            if (!sameNumber(read(second, "$.feeEur"), "40")) {
                Assertions.fail(when + ", a second piece of 10 kg after one of 28 kg should cost 40 (8 kilos above 30,"
                        + " at 5 EUR), but the answer was " + second + ". Both numbers must be read from the"
                        + " settings, not written in the code.");
            }
            String all = other.expect(200, "GET", address, null, when);
            if (!sameNumber(read(all, "$.freeAllowanceKg"), "30") || !sameNumber(read(all, "$.totalFeeEur"), "40")) {
                Assertions.fail(when + ", GET " + address + " should return freeAllowanceKg 30 and totalFeeEur 40,"
                        + " but returned " + all);
            }
        }
    }
}
