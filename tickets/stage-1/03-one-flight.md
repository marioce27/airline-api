# Ticket 1.3: Show one flight

**Time:** about 25 minutes · **Read first:** [Path variables](../../../course/part-01/04-path-variables.md), [Status codes](../../../course/part-01/06-status-codes.md)

## Why

When a customer clicks a flight in the timetable, the website shows a page for that one flight. It asks
the backend for it by id. Sometimes the id is wrong: an old bookmark, a typo, a flight that was removed.
The backend must then say clearly "that does not exist" instead of crashing or sending something empty.

## What to build

| Request | Response |
|---|---|
| `GET /api/flights/{id}` when the flight exists | `200 OK`, that flight as a JSON object |
| `GET /api/flights/{id}` when no flight has that id | `404 Not Found` |
| `GET /api/flights/abc` (id is not a number) | `400 Bad Request` |

The JSON object has the same six fields as in ticket 1.2. `GET /api/flights` must keep working.

## Examples

```
GET /api/flights/3
```

```
200 OK
Content-Type: application/json

{
  "id": 3,
  "flightNumber": "AL205",
  "origin": "TIA",
  "destination": "FCO",
  "departureTime": "2027-03-01T07:05:00",
  "totalSeats": 120
}
```

```
GET /api/flights/99
```

```
404 Not Found
```

## Data structure note: list or map?

To find flight 3 in a `List` you look at the flights one by one until the id matches. With six flights
nobody notices. With six million, every request walks through millions of entries.

A `HashMap` from id to flight jumps straight to the right entry, however many there are. Interviewers
ask about exactly this difference ("what is the cost of a lookup in a list and in a hash map?").
Either choice passes this ticket. Pick one on purpose, and be ready to say why.

## See it

Restart and open <http://localhost:8080>. Click a row in the **Flights** table: the **Flight details**
card shows that flight. Then type `99` into the id box and press **Look up**: the panel shows the
`404` your code returned.

## Check

```
./check 1.3
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Two ideas meet here. The id is part of the path, so the method reads it as a path variable, and Spring
converts the text to a number for you (that is also why `abc` gives 400 without any work from you).
For 404, your code must notice that nothing was found and tell Spring which status to send.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Path variables" shows how a placeholder in the path arrives as a method parameter. "Status codes"
shows an exception that carries a status, thrown when a drink is not on the menu.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a method answering GET on /api/flights/{id}, taking the id from the path as a number
  look for the flight with that id
  if there is none: stop with "not found"
  otherwise return the flight
```
</details>
