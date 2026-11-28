# Ticket 2.2: Change a flight

**Time:** about 25 minutes · **Read first:** [PUT](../../../course/part-02/04-put.md)

## Why

A planner typed 150 seats and the plane has 180. Or the flight moves to another day. Staff need to
correct a flight without removing it and adding it again, because that would give it a new id and
break every link to it.

## What to build

| Request | Response |
|---|---|
| `PUT /api/flights/{id}` with a JSON body, flight exists | `200 OK`, the flight after the change |
| `PUT /api/flights/{id}`, no flight has that id | `404 Not Found`, and nothing is created |

The body has the same five fields as in ticket 2.1.

Rules:

- PUT **replaces** the flight: all five fields are taken from the body.
- The id comes from the path and never changes. An `id` inside the body is ignored.
- No other flight is touched, and the number of flights stays the same.

## Example

```
PUT /api/flights/2
Content-Type: application/json

{
  "flightNumber": "AL102",
  "origin": "VIE",
  "destination": "TIA",
  "departureTime": "2027-03-01T13:45:00",
  "totalSeats": 190
}
```

```
200 OK
Content-Type: application/json

{
  "id": 2,
  "flightNumber": "AL102",
  "origin": "VIE",
  "destination": "TIA",
  "departureTime": "2027-03-01T13:45:00",
  "totalSeats": 190
}
```

```
PUT /api/flights/999   (with a valid body)
```

```
404 Not Found
```

## Data structure note: records cannot be changed

If your flight is a record, it has no setters. You cannot change its seats. You make a **new** flight
with the same id and put it where the old one was. With a map from id to flight that is one call, and
it is one of the reasons a map fits this job better than a list.

## See it

Restart and open <http://localhost:8080>. Click a flight in the table, press **Edit** in the
**Flight details** card, change something and press **Save changes**.

## Check

```
./check 2.2
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

This is ticket 1.3 and ticket 2.1 combined: find the flight by the id in the path (404 if it is not
there), then build a flight from the body, this time with the id from the path, and store it in the
old one's place.
</details>

<details>
<summary>Hint 2: where to look</summary>

"PUT" shows a drink being replaced. You can reuse the request record of ticket 2.1: the body has the
same shape.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a method answering PUT on /api/flights/{id}, taking the id from the path and the request body
  if no flight has that id: stop with "not found"
  build a flight from the path id and the five fields of the body
  store it under that id, replacing the old one
  return it
```
</details>
