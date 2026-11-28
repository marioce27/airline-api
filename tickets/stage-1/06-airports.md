# Ticket 1.6: Airports and the departures board

**Time:** about 40 minutes · **Read first:** [Organising controllers](../../../course/part-01/07-organising-controllers.md)

## Why

So far a flight only knows airport codes like `TIA`. The website wants to show "Tirana, Albania", and
every airport wants a departures board: all flights leaving from it, earliest first.

Airports are a second kind of thing in the system, a second **resource**. In a real code base each
resource gets its own controller. This ticket has no step-by-step guidance on classes. Decide yourself.

## What to build

| Request | Response |
|---|---|
| `GET /api/airports` | `200 OK`, all airports, ordered by `code` |
| `GET /api/airports/{code}` | `200 OK`, that airport. `404 Not Found` if the code is unknown |
| `GET /api/airports/{code}/departures` | `200 OK`, the flights whose `origin` is this airport, ordered by `departureTime`, earliest first. `404 Not Found` if the code is unknown |

Rules:

- The code in the path may be in any case: `/api/airports/vie` finds `VIE`.
- An airport that exists but has no departures gives `200 OK` with `[]`.
- The flights in the departures board have the same six fields as everywhere else.
- Organise the code as one controller per resource, with the shared path prefix written once per
  controller. The tests cannot see this. Your future teammates can.

The airports:

| code | name | city | country |
|---|---|---|---|
| FCO | Rome Fiumicino Airport | Rome | Italy |
| HEL | Helsinki Airport | Helsinki | Finland |
| IST | Istanbul Airport | Istanbul | Turkey |
| TIA | Tirana International Airport | Tirana | Albania |
| VIE | Vienna International Airport | Vienna | Austria |

An airport in JSON has exactly the fields `code`, `name`, `city` and `country`, all text.

## Examples

```
GET /api/airports/hel
```

```
200 OK
Content-Type: application/json

{
  "code": "HEL",
  "name": "Helsinki Airport",
  "city": "Helsinki",
  "country": "Finland"
}
```

```
GET /api/airports/TIA/departures
```

returns flights AL420, AL205 and AL101, in that order.

```
GET /api/airports/IST/departures
```

```
200 OK

[]
```

```
GET /api/airports/XXX/departures
```

```
404 Not Found
```

## Data structure note: a natural key

Flights have a number as id. Airports already have a unique code, so the code itself is the key.
A map from code to airport makes "does this airport exist?" a single lookup. Think about which case
the keys are stored in, and what you do to the code from the path before you look it up.

One more thing to notice: the airports controller needs flights. For now, reach the flight data in
whatever way works. It will feel a little awkward. Stage 3 exists to fix exactly that feeling.

## See it

Restart and open <http://localhost:8080>. The **Airports** section lists the five airports. Click one
to see its departures board.

## Check

```
./check 1.6
```

When it passes, run the whole stage to make sure no earlier ticket broke:

```
./check 1
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

A path prefix written on the controller class applies to every method in it, so each method only
names the rest of the path. "Unknown airport" is the same situation as "unknown flight" in ticket 1.3,
and the departures board is a filter plus a sort, as in tickets 1.4 and 1.5.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Organising controllers" shows the class-level prefix and one controller per resource. For the
departures board, check for the airport first: an unknown airport must be 404 even though filtering
flights by an unknown code would simply give an empty list.
</details>
