# Ticket 4.2: A route goes from one airport to a different one

**Time:** about 45 minutes · **Read first:** [Rules in the service](../../../course/part-04/03-rules-in-the-service.md)

## Why

After ticket 4.1 a flight from `TIA` to `TIA` is still accepted, and so is a flight to `ZRH`, an airport
your airline does not serve. Both bodies are well formed. Each field alone is fine. The mistake only
shows when you compare two fields, or compare a field with data the application holds.

These are business rules, and they are where most of the real work of a backend developer is.
Annotations check the shape of the data. The service checks whether it makes sense for the airline.
This is also why you built a service layer in stage 3: it is the one place where such a rule lives, no
matter which controller the request came through.

## What to build

`POST /api/flights` and `PUT /api/flights/{id}` also refuse these bodies:

| Broken rule | Response |
|---|---|
| `origin` and `destination` are the same | `400 Bad Request` |
| `origin` is not the code of one of the airline's airports | `400 Bad Request` |
| `destination` is not the code of one of the airline's airports | `400 Bad Request` |

The airline's airports are the ones `GET /api/airports` returns: `FCO`, `HEL`, `IST`, `TIA`, `VIE`.

Rules the check relies on:

- The list of airports is not typed a second time. The rule uses the airports your application already stores.
- A refused request changes nothing.
- The rules of ticket 4.1 still hold, and a correct flight is still accepted.
- The rule is decided in the service. The service signals a broken rule with an exception class that
  you write yourself. (The check only sees the 400. Your reviewer sees the rest.)

## Examples

```
POST /api/flights
Content-Type: application/json

{
  "flightNumber": "AL777",
  "origin": "TIA",
  "destination": "TIA",
  "departureTime": "2027-09-01T08:00:00",
  "totalSeats": 150
}
```

```
400 Bad Request
```

The same answer when `destination` is `ZRH`.

## See it

In the control panel, add a flight from `TIA` to `TIA`, then one from `TIA` to `ZRH`. Both are refused
with `400`. A flight from `TIA` to `HEL` still appears in the timetable and on the departures board.

## Check

```
./check 4.2
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

An annotation on one field cannot see another field or the airports in storage. So this check is
ordinary Java in the service, run before the flight is saved. When the rule is broken the service does
not return anything: it throws an exception that says what is wrong. Somebody further out turns that
exception into a 400.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Rules in the service" shows a rule that compares two things, your own exception class, and how the
controller turns it into a status code for now. To know which airports exist, the flight service needs
something it does not have yet. Think about how a service gets what it needs (stage 3), and take care
that two services do not need each other.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a new exception class of your own, for "this request breaks a rule of the airline"

flight service, at the start of "add a flight" and of "replace a flight":
  if origin equals destination -> throw your exception with a message
  if airport storage has no airport with the code origin -> throw your exception
  the same for destination

flight controller:
  when the service throws your exception -> answer 400
```
</details>
