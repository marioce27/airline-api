# Ticket 1.4: Search flights by route

**Time:** about 30 minutes · **Read first:** [Query parameters](../../../course/part-01/05-query-parameters.md)

## Why

Nobody reads a whole timetable. A customer picks "from Tirana" and "to Vienna" and expects only the
matching flights. The website sends those choices to the backend as query parameters.

## What to build

Extend `GET /api/flights` with two optional query parameters:

| Parameter | Effect |
|---|---|
| `origin` | keep only flights that leave from this airport code |
| `destination` | keep only flights that fly to this airport code |

Rules:

- Both are optional. Without them the endpoint behaves as in ticket 1.2 and returns all flights.
- With both, a flight must match both.
- Upper and lower case do not matter: `tia`, `Tia` and `TIA` are the same airport.
- If nothing matches, return `200 OK` with an empty array `[]`. A search that finds nothing is not an error.
- The result stays ordered by `id`.

## Examples

```
GET /api/flights?origin=TIA
```

returns flights 1, 3 and 6.

```
GET /api/flights?origin=tia&destination=vie
```

returns flight 1 only.

```
GET /api/flights?origin=IST
```

```
200 OK

[]
```

## See it

Restart and open <http://localhost:8080>. Choose an origin and a destination above the **Flights**
table. The table shrinks to the matching flights, and the request line under it shows the query
parameters the page sent.

## Check

```
./check 1.4
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

A query parameter that may be missing has to be declared as not required. When it is missing, your
method receives "nothing" for it. Filtering then means: for each parameter that was given, keep only
the flights that match it.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Query parameters" shows an optional parameter and the check for its absence. You already filtered
lists with streams in MOOC.fi. `String` has a method that compares two texts while ignoring case.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
the list method takes two optional text parameters: origin and destination
  start with all flights
  if origin was given: keep flights whose origin equals it, ignoring case
  if destination was given: keep flights whose destination equals it, ignoring case
  return what is left
```
</details>
