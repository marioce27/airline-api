# Ticket 6.6: Sales report

**Time:** about 2 hours · **Read first:** [Reports with GROUP BY](../../../course/part-06/10-reports-with-group-by.md)

## Why

Every Monday the head of sales asks the same thing: which flights make money, and which fly half
empty? In ticket 5.3 you answered such questions by hand in a SQL console. Now the answer becomes an
endpoint, so that a dashboard can show it every morning without anybody typing a query.

The way that comes to mind first is to load every booking into Java and add up in a loop. It works
with ten bookings. An airline has millions, and the database can count and sum them where they lie,
in a fraction of the time. So this ticket is `GROUP BY` again, this time sent from Java, with the
result arriving as objects.

It also contains the best-known trap of reporting. A booking has a price and has several pieces of
luggage. Put bookings and luggage side by side in **one** query and add up the prices, and a ticket
with two suitcases is counted twice. The query runs, the numbers look plausible, and the revenue is
wrong. Reports that are wrong in this way have reached real board meetings. The check catches it,
and an interviewer who asks "what happens to a sum when you join a one-to-many table?" wants to hear
that you know why.

## What to build

| Request | Response |
|---|---|
| `GET /api/reports/sales` | `200 OK`, a JSON array with one entry for **every** flight |

One entry:

| Field | Meaning |
|---|---|
| `flightId` | the flight |
| `flightNumber` | its number |
| `totalSeats` | its seats |
| `confirmedBookings` | how many `CONFIRMED` bookings it has |
| `standbyBookings` | how many `STANDBY` bookings it has |
| `ticketRevenueEur` | the `priceEur` of its `CONFIRMED` bookings added up |
| `luggageFeesEur` | the fees of all luggage of its `CONFIRMED` bookings added up |
| `loadFactorPercent` | `confirmedBookings` times 100, divided by `totalSeats`, as a whole number |

Rules the check relies on:

- Every flight has an entry, also a flight without any booking. Its counts and sums are 0.
- Cancelled bookings count nowhere: not in the bookings, not in the revenue, and their luggage not in
  the fees. Standby bookings count only in `standbyBookings`.
- `loadFactorPercent` is rounded to the nearest whole number, and a half goes up. 1 of 8 seats is
  12.5 and becomes 13. 1 of 3 seats is 33.33 and becomes 33. 2 of 3 seats is 66.67 and becomes 67.
- The entries are ordered by `ticketRevenueEur`, highest first. Flights with equal revenue are ordered
  by `flightNumber`, A to Z.
- A ticket's price is counted once, however many pieces of luggage its booking has.
- **The database does the counting and summing.** The check counts the SQL statements for one report:
  at most 4, however many flights and bookings there are. Loading the bookings and adding up in Java
  does not pass.

## Example

Flight AL310 has 150 seats and these bookings:

| Booking | Status | Price | Luggage (fee of each piece) |
|---|---|---|---|
| 1 | `CONFIRMED` | 120.00 | two pieces: 0 and 56 |
| 2 | `CONFIRMED` | 99.50 | none |
| 3 | `CONFIRMED` | 80.00 | none |
| 4 | `CANCELLED` | 150.00 | one piece: 40 |

Its numbers:

| Field | Calculation | Value |
|---|---|---|
| `confirmedBookings` | bookings 1, 2 and 3 | 3 |
| `standbyBookings` | none | 0 |
| `ticketRevenueEur` | 120.00 + 99.50 + 80.00 | 299.50 |
| `luggageFeesEur` | 0 + 56 (the 40 belongs to a cancelled booking) | 56 |
| `loadFactorPercent` | 3 × 100 / 150 = 2 | 2 |

A report that answers 419.50 for the revenue has walked into the trap: booking 1 has two pieces of
luggage, so its 120.00 was counted twice.

If no other flight has bookings, the report starts like this:

```
GET /api/reports/sales
```

```
200 OK
Content-Type: application/json

[
  { "flightId": 4, "flightNumber": "AL310", "totalSeats": 150,
    "confirmedBookings": 3, "standbyBookings": 0,
    "ticketRevenueEur": 299.5, "luggageFeesEur": 56, "loadFactorPercent": 2 },
  { "flightId": 1, "flightNumber": "AL101", "totalSeats": 180,
    "confirmedBookings": 0, "standbyBookings": 0,
    "ticketRevenueEur": 0, "luggageFeesEur": 0, "loadFactorPercent": 0 },
  { "flightId": 2, "flightNumber": "AL102", "totalSeats": 174,
    "confirmedBookings": 0, "standbyBookings": 0,
    "ticketRevenueEur": 0, "luggageFeesEur": 0, "loadFactorPercent": 0 }
]
```

and goes on with AL205, AL311 and AL420: equal revenue, so by flight number.

## Data structure note

The safe way out of the trap is to ask two separate questions: one about bookings per flight, one
about luggage fees per flight. Now you hold two results and must bring them together, flight by
flight.

- **A loop inside a loop:** for each row of the first result, search the second result for the same
  flight. With n flights that is n times n steps, O(n²).
- **A map:** put the second result into a `HashMap` from flight id to its fee sum, once. Then walk the
  first result and look each flight up in one step. O(n) in total.

With six flights both are instant. With 50,000 flights the first makes 2,500,000,000 comparisons and
the second 100,000 steps. "Merge two lists by a key" is a small interview task in its own right, and
the map is the expected answer. Remember that a flight without luggage is simply not in the map.

## See it

The control panel has a new section **Sales report**: a table of your entries with a bar for the load
factor of each flight. Add a flight with 4 seats, book 3 of them, and its bar stands at 75 percent.
Give one booking two pieces of heavy luggage and reload. The luggage fees go up. The ticket revenue
must not move.

Then check your own endpoint the way you checked queries in stage 5. In the H2 console, select the
bookings of one flight, add up the prices of the confirmed ones by hand and compare.

## Check

```
./check 6.6
```

Then the whole stage:

```
./check 6
```

Ticket 6.7 is optional. It stays red in that list until you do it, and the stage counts as done
without it.

And the earlier stages, because this stage changed how flights and passengers can be changed and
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

A repository method can carry a grouped query, and each row of its result can arrive as a small
object of your own: one per flight, with the numbers worked out by the database. To make flights
without bookings appear, the query must start from the flights and attach bookings in the way that
keeps a flight even when nothing matches (ticket 5.2). Counting only some of the attached rows, the
confirmed ones or the standby ones, is done inside the counting itself.

The luggage fees are a second question with a second grouped query. Java then merges the two results,
works out the percentage and sorts.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Reports with GROUP BY" has, for the coffee shop: a grouped query in a repository in the section
"Let the database count", the join that keeps empty groups in "Groups with nothing in them", the
trap of this ticket with a table of the doubled rows in "The fan-out trap", and the way out in "The
fix: one question per query". "A percentage" shows dividing and rounding without a `double`.

The lesson has no example of counting only the bookings with one status. Hint 1 says where that
happens. Remember from "Groups with nothing in them" that a count skips what has no value.

Things that commonly go wrong:

- The doubled revenue. If the check says a flight earned more than its tickets cost, one query is
  connecting bookings **and** luggage and then summing prices. Split it.
- Flights without bookings are missing. Either the join drops them, or a condition on the booking's
  status was written in the place where it throws away the whole flight row instead of only the
  bookings that do not match.
- A sum over nothing is not 0 in SQL, it is "no value", and arrives in Java as `null`. Empty flights
  then break the sorting or the JSON. Decide where you turn "no value" into 0.
- Whole-number division. 3 times 100 divided by 8 is 37 in `int` arithmetic, and the rule says 38.
- Luggage of cancelled bookings is counted in the fees. The second query needs the status too.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a record for one entry of the report (the eight fields)
two small result types: (flight id, number, seats, confirmed, standby, revenue) and (flight id, fees)

repository, query 1, one row per flight:
  start from all flights
  attach each flight's bookings, keeping flights that have none
  per flight: how many attached bookings are CONFIRMED, how many are STANDBY,
              the prices of the CONFIRMED ones added up (nothing to add up counts as 0)

repository, query 2, one row per flight that has luggage on confirmed bookings:
  start from the luggage, go to its booking, keep CONFIRMED bookings
  per flight of the booking: the fees added up

report service:
  run query 2 and put it into a map: flight id -> fees
  run query 1; for each row:
      fees = the map's value for this flight, or 0 when it has none
      load factor = confirmed × 100 / total seats, rounded half up to a whole number
      build the entry
  sort the entries: revenue from high to low, then flight number
  return the list
```
</details>
