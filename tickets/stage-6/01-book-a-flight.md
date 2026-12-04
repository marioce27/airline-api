# Ticket 6.1: A passenger books a flight

**Time:** about 2 hours · **Read first:** [A row that points at another](../../../course/part-06/01-a-row-that-points-at-another.md), [Nested addresses](../../../course/part-06/02-nested-addresses.md), [Money](../../../course/part-06/03-money.md)

## Why

Your airline has flights and it has passengers, and the two have never met. Nobody can buy a ticket.
A booking is the thing an airline sells: one passenger, one flight, one price.

It is also your first table that exists only to connect two others. A booking has no name and no
city of its own. It holds the id of a flight, the id of a passenger and a few facts about the sale.
Almost every table of a real system looks like this: orders point at customers, comments point at
posts, payments point at invoices. "How do you map a relationship between two entities?" is a JPA
question in every junior interview, and "why not `double` for money?" is the Java question that
follows it.

## What to build

**1. A new table, `bookings`**, created by a **new** migration script.

| Column | Holds | Rules |
|---|---|---|
| `id` | whole number | the primary key; the database chooses it for new rows |
| `flight_id` | whole number | required; must be the `id` of a flight |
| `passenger_id` | whole number | required; must be the `id` of a passenger |
| `status` | text | required; `CONFIRMED`, `STANDBY` or `CANCELLED` |
| `price_eur` | decimal number | required; 0 or more |
| `booked_at` | date and time | required |

Table and column names must be exactly these. The column types are your choice. All three status
values belong in the rule now, although this ticket only writes `CONFIRMED`. The other two arrive in
tickets 6.2 and 6.3.

Do not edit your scripts V1 and V2. They already ran on your file database, and a script that changed
after it ran stops the application at start-up with a checksum error. A new table is a new script
with the next number. That is the whole point of migrations: the database of every colleague, and the
one in production, gets from where it is to the new state by running only what is new. (While you are
still shaping the new script and it has already run once, deleting the `data` folder is the way out,
as in ticket 5.5.)

**2. Four requests.**

| Request | Response |
|---|---|
| `POST /api/flights/{flightId}/bookings` | `201 Created`, header `Location: /api/bookings/{id}`, body: the new booking |
| `GET /api/bookings/{id}` | `200 OK`, the booking |
| `GET /api/flights/{flightId}/bookings` | `200 OK`, a list of all bookings of that flight |
| `GET /api/passengers/{passengerId}/bookings` | `200 OK`, a list of all bookings of that passenger |

The body of the `POST`:

| Field | Type | Rules |
|---|---|---|
| `passengerId` | number | required |
| `priceEur` | number | required; 0 or more. A price of 0 is allowed |

The flight comes from the address, not from the body.

A booking in every response:

| Field | Type | Meaning |
|---|---|---|
| `id` | number | chosen by the database |
| `flightId` | number | the flight |
| `passengerId` | number | the passenger |
| `status` | text | `CONFIRMED` for a new booking |
| `priceEur` | number | the price in euros, with at most two decimals |
| `bookedAt` | text | date and time of the booking, such as `2027-01-15T10:22:31` |

Errors, all in the format of ticket 4.4:

| Situation | Status | `errors` list |
|---|---|---|
| `POST` to a flight that does not exist | 404 | no |
| `POST` with a `passengerId` that no passenger has | 404 | no |
| `passengerId` missing or `null` | 400 | yes, names `passengerId` |
| `priceEur` missing, `null` or negative | 400 | yes, names `priceEur` |
| `GET /api/bookings/{id}` with an unknown id | 404 | no |
| a list of bookings for a flight or a passenger that does not exist | 404 | no |

Rules the check relies on:

- `bookedAt` is set by the server at the moment of the booking. The client does not send it. The check
  only looks that it is there; it does not compare the value.
- Both lists hold bookings of **every** status and are ordered by id. A flight or a passenger without
  bookings has an empty list, which is `200`, not `404`.
- Every booking is a row of `bookings`. The check writes a booking row with plain SQL and expects it in
  the API, and the other way round.
- The database itself refuses a row that breaks a rule of the table: a `flight_id` or `passenger_id`
  that points at nothing, a missing value, a negative price, an unknown status. The check tries each
  with SQL, past all your Java code.
- Money never passes through a `double`. A price of `129.50` comes back as the same number.
- The requests of the earlier stages answer exactly as before.

## Example

```
POST /api/flights/1/bookings
Content-Type: application/json

{ "passengerId": 3, "priceEur": 129.50 }
```

```
201 Created
Location: /api/bookings/1
Content-Type: application/json

{
  "id": 1,
  "flightId": 1,
  "passengerId": 3,
  "status": "CONFIRMED",
  "priceEur": 129.5,
  "bookedAt": "2027-01-15T10:22:31"
}
```

`129.5` and `129.50` are the same JSON number. Either is fine.

```
POST /api/flights/1/bookings
Content-Type: application/json

{ "priceEur": -5 }
```

```
400 Bad Request
Content-Type: application/problem+json

{
  "status": 400,
  "title": "Bad Request",
  "detail": "2 fields of the request broke a rule.",
  "errors": [
    { "field": "passengerId", "message": "is required" },
    { "field": "priceEur", "message": "must be 0 or more" }
  ]
}
```

## See it

The control panel at <http://localhost:8080> has a new section **Bookings**. Register a passenger if
you have none. Choose a flight and the passenger, type a price and press **Book**. The booking appears
in the list under the form.

Then look at the row. Open <http://localhost:8080/h2-console> with the JDBC URL
`jdbc:h2:file:./data/airline`, user `sa`, no password, and select everything from `bookings`. You see
two plain numbers where the API user thinks "this flight" and "this passenger". Try to insert a
booking for flight 9999 there. The database should refuse it.

## Check

```
./check 6.1
```

When the application does not start, read the first `Caused by` line. Flyway names the script and the
line of an SQL error. Hibernate names the table and the column when your class and your table do not
fit.

## Hints

<details>
<summary>Hint 1: the concept</summary>

Four pieces, three of which you have built before. A migration script. A class that describes one row
of `bookings`. A repository interface. A service and a controller.

The new idea sits in the class. In the table, a booking holds the **number** of its flight. In Java, a
booking can hold the **flight itself**, and JPA translates between the two when you tell it which
column carries the number. What you send to the client is a third thing again: a small answer with
plain ids, built from the booking.
</details>

<details>
<summary>Hint 2: where to look</summary>

"A row that points at another" has the script for the coffee shop in the section "The table first"
and the class in "Two ways to write it in Java". "Nested addresses" shows a controller method that
reads an id from the middle of an address. "Money" names the type for prices and the rule for
"0 or more".

Things that commonly go wrong:

- Returning the booking class itself as JSON. The client then gets a whole flight and a whole passenger
  inside every booking (with the real passport number), or an error about something that could not be
  loaded. The answer must be a record of your own with the six fields of the table above.
- A `passengerId` that no passenger has ends as a `500`, because the database refused the row. The
  database is the last line of defence, not the first. Your code looks the passenger up before it saves
  and answers `404` itself.
- A missing `priceEur` or `passengerId` slips through as 0. That happens when the field of the request
  record has a type that cannot be empty. The same trap was in ticket 4.1.
- The application stops at start-up and names `price_eur`: the type of the column and the type of the
  field do not fit. A decimal column with a fixed number of digits after the point fits the money type
  of the lesson.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
migration script (new file, next number):
  bookings: id is the key and chosen by the database
            flight_id required, points at flights.id
            passenger_id required, points at passengers.id
            status required, with a condition on its three allowed values
            price_eur required, with a condition "not below 0"
            booked_at required

the booking class:
  an entity of the table "bookings"
  its flight and its passenger are fields of your flight and passenger classes,
    each marked as "many bookings point at one of these" and with the name of its column
  status is stored as its name, price has the money type, booked-at is a date and time

the request record: passengerId and priceEur, both with their rules
the answer record: the six fields, with a way to build it from a booking

booking service, book(flight id, request):
  find the flight      -> not there: your "not found" exception
  find the passenger   -> not there: your "not found" exception
  build a booking: this flight, this passenger, CONFIRMED, the price, the time right now
  save it, return what save gives back

booking repository:
  two more methods: the bookings of one flight ordered by id, the bookings of one passenger ordered by id

controller:
  POST   -> validate the body, call the service, answer 201 with the Location header
  3 GETs -> for the two lists, first make sure the flight or the passenger exists
```
</details>
