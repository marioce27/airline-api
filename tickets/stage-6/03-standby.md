# Ticket 6.3: Standby list when a flight is full

**Time:** about 90 minutes · **Read first:** [A queue in a table](../../../course/part-06/07-a-queue-in-a-table.md), [Transactions](../../../course/part-06/05-transactions.md)

## Why

Since ticket 6.2 a full flight says `409` and that is the end of it. Then somebody cancels, and the
seat flies empty unless another customer happens to try again at the right moment. Airlines do not
leave that to luck. A passenger can join the standby list, and when a seat becomes free, whoever has
waited longest gets it.

Two things to learn here. The first is a data structure you know from MOOC.fi, the queue, kept in a
database table where it survives a restart. The second is a request that changes **two** rows: one
booking is cancelled and another is confirmed. If the application stops between the two, a seat is
lost or sold twice. Both changes must happen together or not at all. That is what a transaction is
for, and "give me an example where you needed a transaction" is a question you can now answer from
your own project.

## What to build

**1. The booking body gets a third field.**

| Field | Type | Rules |
|---|---|---|
| `standby` | true or false | optional. Missing or `false` means no |

| Situation | Response |
|---|---|
| the flight is full, `"standby": true` | `201 Created`, a booking with `"status": "STANDBY"` |
| the flight has a free seat, `"standby": true` | `201 Created`, a normal `CONFIRMED` booking |
| the flight is full, no `standby` or `false` | `409 Conflict`, as in ticket 6.2 |

**2. The list.**

| Request | Response |
|---|---|
| `GET /api/flights/{id}/standby` | `200 OK`, the `STANDBY` bookings of the flight; `404` when the flight does not exist |

Each entry is a booking with the same fields as everywhere. The one who joined first is first.

**3. `GET /api/flights/{id}/seats` gains a field:** `standby`, how many are waiting.

Rules the check relies on:

- When a `CONFIRMED` booking is cancelled and the standby list is not empty, the first of the list
  becomes `CONFIRMED` in the same request. The others keep their order.
- Cancelling a `STANDBY` booking takes it off the list. Nobody moves up to a seat, because no seat
  became free.
- When `PUT /api/flights/{id}` raises `totalSeats`, as many standby bookings as now fit become
  `CONFIRMED`, in list order.
- A standby booking takes no seat: `bookedSeats` still counts only `CONFIRMED` bookings.
- The rules of ticket 6.2 still hold. A passenger who is on the standby list of a flight cannot book
  that flight a second time (`409`), and a cancelled flight takes no standby bookings either.
- A booking that moves up is the same booking with the same id. Only its status changes, in its row
  of `bookings`.

## Example

Flight 7 has 2 seats. Passengers 1 and 2 hold them (bookings 11 and 12). Passenger 3 and then
passenger 4 join the standby list:

```
POST /api/flights/7/bookings
Content-Type: application/json

{ "passengerId": 3, "priceEur": 95, "standby": true }
```

```
201 Created
Location: /api/bookings/13
Content-Type: application/json

{
  "id": 13,
  "flightId": 7,
  "passengerId": 3,
  "status": "STANDBY",
  "priceEur": 95,
  "bookedAt": "2027-01-16T09:00:05"
}
```

```
GET /api/flights/7/seats
```

```
200 OK
Content-Type: application/json

{ "flightId": 7, "totalSeats": 2, "bookedSeats": 2, "freeSeats": 0, "standby": 2 }
```

Now passenger 1 cancels with `POST /api/bookings/11/cancel`. In that one request:

| Booking | Passenger | Before | After |
|---|---|---|---|
| 11 | 1 | `CONFIRMED` | `CANCELLED` |
| 12 | 2 | `CONFIRMED` | `CONFIRMED` |
| 13 | 3 | `STANDBY`, first in line | `CONFIRMED` |
| 14 | 4 | `STANDBY`, second in line | `STANDBY`, now first in line |

The seats answer is then `"bookedSeats": 2, "freeSeats": 0, "standby": 1`.

## Data structure note

A standby list is a **queue**: first in, first out. In MOOC.fi you would reach for an `ArrayDeque`,
add at the back and take from the front, both in O(1).

Do not keep one here. A queue object in memory is empty after every restart, and from then on it
disagrees with the table. The table already is the queue, if you can answer two questions about it:

- **Who is in it?** The bookings of the flight with the status `STANDBY`.
- **In which order?** By something that only grows as bookings arrive. The table has such a column.

"Take from the front" becomes "find the first such row and change its status". "Add at the back"
is an ordinary insert. This is how job queues, print queues and waiting lists are built in many real
systems: a status column, an order column, and a transaction around every move.

## See it

In **Bookings**, tick **join the standby list if full** before you press **Book** on a full flight.
The line under the list now reads "seats: 2 of 2 booked, 0 free, 1 waiting", and the standby list is
shown in its order below it.

Put two passengers on the list, then press **Cancel** on a confirmed booking and watch the first one
move up while the second stays. Do it again with the H2 console open and select the rows of
`bookings` before and after: one request, two rows changed.

Then change the flight's seats from 2 to 4 in the timetable and reload the bookings.

## Check

```
./check 6.3
```

Then ticket 6.2 again and the earlier stages, because cancelling and changing a flight do more now:

```
./check 6.2
./check 1
./check 2
./check 3
./check 4
./check 5
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

There are exactly three moments at which the picture changes: somebody books, somebody cancels, the
number of seats grows. At each of them your service asks the same question, "is there a free seat and
somebody waiting?", and acts on it. Booking decides between a seat, the list and a refusal. Cancelling
and growing hand free seats to the front of the list. Each of the three is one transaction, so that
nobody ever sees the half-done state.
</details>

<details>
<summary>Hint 2: where to look</summary>

"A queue in a table" shows the two questions of the note above as a repository method, in the section
"Who is next?". "Transactions", section "All or nothing", is why cancel-and-move-up belongs
in one service method.

Things that commonly go wrong:

- Moving somebody up after **every** cancel. A cancelled standby booking frees no seat. Look at what
  the status was before you changed it.
- Ordering the list by passenger id or by price. The order is the order of joining.
- Moving up only one booking when the seats of a flight grow by three.
- The move-up happens in a second service call from the controller. Then it is a second transaction,
  and a crash between the two leaves an empty seat with people waiting.
- `standby` missing in the body must mean "no". A field type that cannot be empty, or one that can be
  empty and is then used without a look, both end in trouble.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
request record: a third field for standby, which may be missing

booking repository:
  the STANDBY bookings of a flight, in the order they joined

a helper in the booking service, fill free seats(flight):
  free = total seats - number of CONFIRMED bookings
  take the standby list of the flight in order
  the first "free" entries of it (if there are that many) become CONFIRMED

book (still one transaction, still with the locked flight row):
  ... checks of ticket 6.2 up to "is the flight full?"
  full and standby wanted     -> save the booking as STANDBY
  full and standby not wanted -> "conflict", as before
  not full                    -> save as CONFIRMED

cancel (one transaction):
  remember the old status
  set CANCELLED
  if the old status was CONFIRMED -> fill free seats(flight of the booking)

flight service, replace (one transaction):
  after the flight is saved -> fill free seats(flight)

seats: one more count, the STANDBY bookings
GET standby: flight must exist, then the list from the repository
```
</details>
