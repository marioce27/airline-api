# Ticket 4.5: No two flights with the same number

**Time:** about 45 minutes · **Read first:** [Conflict: 409](../../../course/part-04/06-conflict-409.md)

## Why

Add a flight `AL101` in the control panel. Your timetable now has two of them. A passenger who books
"AL101" could be on either one, and the gate agent searching for it gets two rows.

The request itself is perfect: every field follows the rules. It is refused because of what is
**already stored**. HTTP has its own status code for that, `409 Conflict`, and "when do you answer 400
and when 409?" is a question interviewers like because it shows whether you think about the data or
only about the request.

## What to build

| Situation | Response |
|---|---|
| `POST /api/flights` with a `flightNumber` that a flight already has | `409 Conflict` |
| `PUT /api/flights/{id}` with a `flightNumber` that **another** flight has | `409 Conflict` |
| `PUT /api/flights/{id}` that keeps the flight's own number | `200 OK`, as before |

Rules the check relies on:

- A refused request changes nothing.
- When a flight is removed, its number is free again.
- When a flight gets a new number through `PUT`, the old number is free again and the new one is taken.
- A body that breaks a field rule is still `400`, even if its number is also taken.
- The `409` answer uses the error format of ticket 4.4, with `"status": 409`.
- The rule is decided in the service and signalled with an exception, like the route rules.

## Example

```
POST /api/flights
Content-Type: application/json

{ "flightNumber": "AL101", "origin": "TIA", "destination": "HEL",
  "departureTime": "2027-09-01T08:00:00", "totalSeats": 150 }
```

```
409 Conflict
Content-Type: application/problem+json

{
  "status": 409,
  "title": "Conflict",
  "detail": "There is already a flight with the number AL101."
}
```

## Data structure note

"Is this number taken?" can be answered in two ways.

- **Look at every flight** and compare numbers. Simple, always correct, and the time grows with the
  number of flights: O(n).
- **Keep a second structure keyed by flight number** (a `HashSet` of numbers, or a `HashMap` from number
  to flight). The answer comes in one step, O(1). The price: every add, rename and remove must update
  both structures, and the day one of them is forgotten the two disagree. The last two rules above
  catch exactly that mistake.

With a few hundred flights both are fine. Choose one and be able to explain the choice. In stage 5 the
database takes over this job with a unique index, which is the second idea built into the storage.

## See it

Add `AL101` in the control panel. The panel shows `409` with your message, and the timetable keeps one
`AL101`. The **Error report** section gets a green row for the conflict.

## Check

```
./check 4.5
```

Then the whole stage, and the earlier ones, because this stage changed how requests are refused:

```
./check 4
./check 1
./check 2
./check 3
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Before saving, the service asks storage whether a flight with this number exists. For `POST`, any hit
is a conflict. For `PUT`, a hit is only a conflict when the flight found is a different one from the
flight being replaced. A conflict is a third kind of problem, so it gets its own exception and its own
line in your error class.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Conflict: 409" walks through the same check for a coffee shop menu. The question "is there a flight
with this number?" is a question to storage, so it belongs in the repository interface, next to the
other ways of finding a flight. If `PUT` on a flight with its own number answers 409, compare ids.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
repository interface: a new way to look up a flight, by its number (it may find nothing)
in-memory repository: implement it

a new exception class for "this number is taken"

flight service, add:
  if storage finds a flight with this number -> throw it
flight service, replace flight with id X:
  if storage finds a flight with this number and that flight's id is not X -> throw it

error class: when "number is taken" arrives -> problem body with status 409
```
</details>
