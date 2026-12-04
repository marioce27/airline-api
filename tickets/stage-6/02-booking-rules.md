# Ticket 6.2: No overbooking, no double booking

**Time:** about 2.5 hours · **Read first:** [Rules that depend on stored data](../../../course/part-06/04-rules-that-depend-on-stored-data.md), [Transactions](../../../course/part-06/05-transactions.md), [Two requests at once](../../../course/part-06/06-two-requests-at-once.md)

## Why

Add a flight with 2 seats in the control panel and book it five times. Your airline just sold five
tickets for two seats. Book the same passenger twice: also fine, says your API. And a cancelled flight
still takes bookings.

These are the rules that make an airline an airline, and none of them can be checked by looking at
the request alone. The request is perfect. It is refused because of what is already stored, so the
answer is `409`, as in ticket 4.5.

The last rule of this ticket is of a new kind. Two people press **Book** for the last seat in the same
millisecond. Both requests ask "is there a free seat?", both hear "yes, one", both save. On your
laptop, alone, this never happens. On a real system it happens every day, it is how shops sell the
same concert ticket twice, and no ordinary test finds it. "What is a transaction? What is a race
condition, and how do you prevent one?" separates the candidates who have only followed tutorials
from those who have built something.

## What to build

Do this ticket in two steps. **Step 1:** everything below except the last rule, with requests that
come one at a time. Run `./check 6.2`; only the test about many requests at once should still fail.
**Step 2:** the last rule. It is the hardest idea of the course so far. Give it time and read "Two
requests at once" twice.

**1. Booking can be refused.** `POST /api/flights/{flightId}/bookings` answers `409 Conflict` when

- the flight is `CANCELLED`, or
- the passenger already has a booking on this flight that is `CONFIRMED` or `STANDBY`, or
- the flight is full: it has as many `CONFIRMED` bookings as `totalSeats`.

**2. A booking can be cancelled.**

| Request | Response |
|---|---|
| `POST /api/bookings/{id}/cancel` (no body) | `200 OK`, the booking, now with `"status": "CANCELLED"` |
| the same for an unknown id | `404 Not Found` |
| the same for a booking that is already cancelled | `409 Conflict` |

**3. How full is a flight?**

| Request | Response |
|---|---|
| `GET /api/flights/{id}/seats` | `200 OK`, the object below; `404` when the flight does not exist |

| Field | Meaning |
|---|---|
| `flightId` | the flight |
| `totalSeats` | the seats of the flight |
| `bookedSeats` | how many `CONFIRMED` bookings the flight has |
| `freeSeats` | the rest |

**4. Flights and passengers with bookings are protected.**

| Request | Response |
|---|---|
| `PUT /api/flights/{id}` with a `totalSeats` below the number of confirmed bookings | `409 Conflict` |
| `DELETE /api/flights/{id}` when the flight has any booking, of any status | `409 Conflict` |
| `DELETE /api/passengers/{id}` when the passenger has any booking, of any status | `409 Conflict` |

Rules the check relies on:

- The order of the checks: a body that breaks a field rule is `400` first. Then a flight or passenger
  that does not exist is `404`. Only then `409`.
- A refused request changes nothing: no new row, no changed flight, nothing deleted.
- Cancelling does not delete. The row stays in `bookings` with the status `CANCELLED`, and the lists
  of ticket 6.1 still show it.
- A cancelled booking frees its seat. The same passenger may book the same flight again, and gets a
  new booking with a new id.
- Only `CONFIRMED` bookings take a seat. Cancelled ones do not count.
- A flight or a passenger **without** bookings is deleted as before, with `204`.
- Every `409` uses the error format of ticket 4.4, with `"status": 409`.
- **Many requests at the same moment.** The check creates a flight with 3 free seats and sends 12
  booking requests for 12 different passengers at the same moment, from 12 threads. Afterwards exactly
  3 bookings are `CONFIRMED`. Every one of the 12 requests was answered `201` or `409`, never `500`.
  There are never more confirmed bookings than seats.

## Examples

A flight with 2 seats, both booked:

```
POST /api/flights/7/bookings
Content-Type: application/json

{ "passengerId": 4, "priceEur": 89 }
```

```
409 Conflict
Content-Type: application/problem+json

{
  "status": 409,
  "title": "Conflict",
  "detail": "Flight 7 is full: all 2 seats are booked."
}
```

```
GET /api/flights/7/seats
```

```
200 OK
Content-Type: application/json

{ "flightId": 7, "totalSeats": 2, "bookedSeats": 2, "freeSeats": 0 }
```

```
POST /api/bookings/12/cancel
```

```
200 OK
Content-Type: application/json

{
  "id": 12,
  "flightId": 7,
  "passengerId": 2,
  "status": "CANCELLED",
  "priceEur": 75,
  "bookedAt": "2027-01-15T10:22:31"
}
```

After this, `GET /api/flights/7/seats` answers with `"bookedSeats": 1, "freeSeats": 1`.

## See it

In **Bookings**, every booking of the chosen flight has a **Cancel** button, and a line under the list
reads your seats endpoint: "seats: 2 of 2 booked, 0 free". Add a flight with 2 seats, book it for
three passengers and watch the third get your `409` message. Cancel one and book again.

Keep the H2 console open next to it and select the rows of `bookings` before and after a cancel. The
row does not disappear. One word in it changes.

Then try to remove the flight in the timetable. The panel shows your `409`.

The race of step 2 cannot be produced by clicking. Nobody is fast enough. The check does it for you.

## Check

```
./check 6.2
```

Run it several times when you work on step 2. A race that is not closed fails on some runs and passes
on others. That is its nature, and the reason it is so expensive at work.

Then the earlier stages, because this ticket changes how flights and passengers can be changed and
removed:

```
./check 1
./check 2
./check 3
./check 4
./check 5
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Step 1: every rule is a question to the table, asked in the service before anything is saved. "How
many confirmed bookings does this flight have?" "Does this passenger have a live booking on this
flight?" "Does this flight have any booking at all?" Each is one small repository method, and each
"no" is an exception your error class turns into a `409`.

Step 2: booking is "look, then write". Between the look and the write of one request, another request
can look too. The cure has two parts. The look and the write of one request must be one unit of work
for the database: a transaction. And a second request that wants to book the same flight must wait
until the first has finished, so that it looks **after** the first has written. Something has to act
as the door that only one passes at a time. The flight's own row is a good door.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Rules that depend on stored data" has the counting questions as repository methods. "Transactions"
shows how a service method becomes one unit of work, in the section "All or nothing". "Two requests at
once" shows the race step by step in the section "The race", and then, in "A lock on the row", how
one transaction reads a row in a way that makes the others wait for it.

Things that commonly go wrong:

- The rule is checked in one transaction and the booking is saved in another, for example because the
  controller calls the service twice, or the check lives in a different method that opens its own unit
  of work. Then the gap is still open. Look, decide and write belong in one service method.
- The lock is asked for outside a transaction. A lock lives exactly as long as its transaction. Without
  one it is given back at once (or the application complains), and nobody ever waits.
- The service method is marked as a transaction but is called from another method of the same class,
  or is not public. The mark then does nothing, and no warning tells you. "Transactions", section
  "How Spring does it", explains why.
- Deleting a flight that has bookings now meets the foreign key of `bookings`, and the database error
  becomes a `500`. The answer must be a `409` from your own code: ask first, delete after.
- The seat rule counts all bookings where it should count only `CONFIRMED` ones. Then a cancelled
  booking never frees its seat.
- `PUT` on a full flight that keeps the same `totalSeats` must still work. Only **below** the number
  of confirmed bookings is a conflict.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
booking repository, new questions:
  how many bookings of this flight have a given status
  is there a booking of this flight and this passenger with one of these statuses
  is there any booking of this flight / of this passenger

booking service, book(flight id, request)          <- the whole method is ONE transaction
  find the flight, in the way that locks its row until the transaction ends   (step 2)
      not there -> "not found"
  find the passenger -> not there: "not found"
  flight is cancelled -> "conflict"
  passenger has a CONFIRMED or STANDBY booking on this flight -> "conflict"
  count the CONFIRMED bookings of the flight
  count is not below the flight's total seats -> "conflict"
  save the new booking

booking service, cancel(booking id)                <- one transaction
  find the booking -> not there: "not found"
  already CANCELLED -> "conflict"
  set its status to CANCELLED, save

seats(flight id):
  find the flight, count its CONFIRMED bookings, answer with the four numbers

flight service, replace:  new total seats below the confirmed count -> "conflict"
flight service, remove:   flight has any booking -> "conflict"
passenger service, remove: passenger has any booking -> "conflict"

a new exception for these conflicts, and its line in your error class -> 409
```
</details>
