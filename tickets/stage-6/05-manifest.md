# Ticket 6.5: The passenger manifest of a flight

**Time:** about 90 minutes · **Read first:** [The N+1 problem](../../../course/part-06/09-the-n-plus-one-problem.md)

## Why

Before a flight leaves, the crew gets the manifest: one sheet with everybody who is on board and how
much luggage is in the hold. It is the first answer of your API that needs **four** tables at once:
the flight, its bookings, their passengers, their luggage.

With JPA this is dangerously easy to write. You load the bookings, and for each one you ask for its
passenger and its luggage. It works, and the answer is correct. Behind your back Hibernate sends one
SQL statement for the bookings and then one or two more **for every passenger**. For a flight of 180
people that is several hundred trips to the database for one sheet of paper. With six rows on your
laptop nobody notices. In production the page takes seconds.

This is called the N+1 problem. It is the most famous JPA performance mistake, reviewers look for it,
and "what is the N+1 problem and how do you fix it?" is close to a certain interview question for any
job that lists Hibernate. After this ticket you have caused it, seen it and fixed it yourself.

## What to build

| Request | Response |
|---|---|
| `GET /api/flights/{id}/manifest` | `200 OK`, the manifest; `404` when the flight does not exist |

The manifest:

| Field | Meaning |
|---|---|
| `flightId` | the flight |
| `flightNumber`, `origin`, `destination`, `departureTime` | as in the flight itself |
| `passengerCount` | how many entries `passengers` has |
| `passengers` | a list with one entry per `CONFIRMED` booking |

One entry of `passengers`:

| Field | Meaning |
|---|---|
| `bookingId` | the booking |
| `passengerId` | the passenger |
| `firstName`, `lastName` | the passenger's name |
| `passportMasked` | the passport, masked as everywhere (ticket 2.6) |
| `luggagePieces` | how many pieces this booking has checked in |
| `luggageWeightKg` | their weights added up |

Rules the check relies on:

- Only `CONFIRMED` bookings are on the manifest. Standby and cancelled bookings are not.
- The entries are sorted by `lastName`, then `firstName`, then `bookingId`.
- A booking without luggage has `luggagePieces` 0 and `luggageWeightKg` 0.
- A flight nobody has booked has `passengerCount` 0 and an empty list. That is `200`.
- The real passport number appears nowhere in the answer.
- **The database is asked a small, fixed number of times.** The check puts 30 passengers on a flight
  and counts the SQL statements your application sends for one manifest. At most 6 pass. One or two
  statements per passenger do not.

## Example

```
GET /api/flights/4/manifest
```

```
200 OK
Content-Type: application/json

{
  "flightId": 4,
  "flightNumber": "AL310",
  "origin": "VIE",
  "destination": "HEL",
  "departureTime": "2027-03-02T09:40:00",
  "passengerCount": 2,
  "passengers": [
    { "bookingId": 9, "passengerId": 2, "firstName": "Arta", "lastName": "Hoxha",
      "passportMasked": "*****4567", "luggagePieces": 2, "luggageWeightKg": 30 },
    { "bookingId": 6, "passengerId": 5, "firstName": "Mika", "lastName": "Virtanen",
      "passportMasked": "****8812", "luggagePieces": 0, "luggageWeightKg": 0 }
  ]
}
```

## Watch the statements yourself

Do not wait for the check to count. While you work on this ticket, add the setting
`spring.jpa.show-sql=true` to your `application.properties` (you met it in lesson 5.9). Every statement
Hibernate sends is then printed in the console of IntelliJ. Book five passengers on a flight, clear
the console, ask for the manifest once and count the lines.

Build the simple version first and look at what it prints. Seeing the same statement five times with
five different ids is the lesson of this ticket. Then make it a fixed number. Remove the setting
again when you are done, or the console gets noisy.

## See it

The control panel has a new section **Manifest**. Choose a flight that has bookings with luggage. The
list is sorted by last name, with the masked passport and the luggage of each passenger, and the
number of passengers on top. Cancel one of the bookings under **Bookings** and load the manifest
again: one line fewer.

## Check

```
./check 6.5
```

The message of a failed count tells you how many statements were sent. A number that grows with the
passengers (31, 61, 62) is N+1. A small number above 6 means one of your steps can be merged.

## Hints

<details>
<summary>Hint 1: the concept</summary>

A booking that points at a passenger does not have to carry the passenger when it is loaded. JPA can
fetch the other row later, at the moment your code first touches it, with one more statement. In a
loop over 30 bookings that is 30 statements. The cure is always the same idea: tell the database
**up front** everything you are going to need, so that it comes back in one answer (or in two or
three, but never in one per row).

There are several ways to say that, and all of them pass. You can ask for the bookings together with
their passengers. Or you can skip the entities and ask for exactly the columns the manifest shows. The
luggage numbers are a count and a sum per booking, which is a job you know from ticket 5.3.
</details>

<details>
<summary>Hint 2: where to look</summary>

"The N+1 problem" shows the trap on the coffee shop's orders, then three cures in the three sections
whose names start with "Cure 1", "Cure 2" and "Cure 3". Pick one. The section "The other symptom"
explains the exception named below.

Things that commonly go wrong:

- An exception with "lazy" and "no session" in its name. A relation was touched after the service
  method had finished, typically in the controller or while the JSON was written. Everything the
  manifest needs must be read inside the service, and what leaves the service is a finished record.
- The passengers are fixed, and the luggage is still asked per booking inside a loop. That is N+1
  again, one layer down. The luggage numbers of **all** bookings of the flight can come from one
  question, and a map from booking id to its numbers puts them in place.
- Bookings without luggage disappear from the manifest. That happens when one query connects bookings
  and luggage in the way that keeps only rows with a partner (ticket 5.2).
- Sorting in the database by the passenger's names is fine, and so is sorting the finished list in
  Java. Forgetting the third sort rule is not: two people called Hoxha, Arta are told apart by their
  booking id.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

One way of several, in words:

```
two records for the answer: the manifest, and one line of it

manifest(flight id)                                   <- one service method, one read-only transaction
  statement 1: find the flight -> not there: "not found"
  statement 2: the CONFIRMED bookings of the flight, each loaded together with its passenger
  statement 3: for the bookings of this flight that have luggage:
               booking id, number of pieces, sum of weights   (grouped by booking)
  put the result of statement 3 into a map: booking id -> (pieces, weight)

  for each booking of statement 2:
      look its luggage numbers up in the map; not in the map means 0 and 0
      build one line: ids, names, the masked passport, the two numbers
  sort the lines: last name, first name, booking id
  answer: the flight's five fields, the number of lines, the lines
```
</details>
