# Ticket 1.5: Sort the timetable and limit its length

**Time:** about 40 minutes · **Read first:** [Putting it together](../../../course/part-01/09-putting-it-together.md)

## Why

Airport screens show the next few departures, earliest first. The sales team wants the biggest planes
on top. Same data, different order. The backend should offer the order as an option, not force every
client to sort for itself.

This ticket also teaches a habit that matters in every job: **reject requests you do not understand**.
If a client asks to sort by something that does not exist, silently ignoring it hides their bug.

## What to build

Extend `GET /api/flights` with three more optional query parameters:

| Parameter | Allowed values | Default | Effect |
|---|---|---|---|
| `sort` | `id`, `flightNumber`, `departureTime`, `totalSeats` | `id` | the field to sort by |
| `order` | `asc`, `desc` | `asc` | ascending or descending |
| `limit` | a whole number, 1 or more | no limit | return at most this many flights |

Rules:

- The steps happen in this order: filter (ticket 1.4), then sort, then limit.
- `order` without `sort` applies to the default sort by `id`.
- A `limit` larger than the number of flights just returns them all.
- `sort` and `order` values are written exactly as in the table.
- An unknown `sort` value, an unknown `order` value, or a `limit` below 1 gives `400 Bad Request`.

## Examples

```
GET /api/flights?sort=departureTime&limit=2
```

returns flights 6 and 3, in that order (the two earliest departures).

```
GET /api/flights?origin=TIA&sort=totalSeats&order=desc
```

returns flights 6, 1 and 3, in that order.

```
GET /api/flights?sort=price
```

```
400 Bad Request
```

## Data structure note: comparators

Sorting needs a rule that says which of two flights comes first. In Java that rule is a `Comparator`.
You met it in MOOC.fi. Here you pick one of four rules at run time, depending on a text the client sent.
Think about where the "text to rule" decision lives so that an unknown text has an obvious place to fail.

## See it

Restart and open <http://localhost:8080>. Use the **Sort by**, **Order** and **Limit** controls above
the **Flights** table. Try the **Send a bad sort value** button: the panel shows the `400` you returned.

## Check

```
./check 1.5
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Use default values for `sort` and `order`, so your code always has a value to work with. Turn the
`sort` text into a comparator, and treat "no comparator for this text" as a bad request. Reversing a
comparator gives descending order. `limit` is optional with no default, so it can be absent.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Putting it together" builds a stream step by step: filters first, then `sorted`, then `limit`, and
shows how to reject a bad value with 400. A `LocalDateTime` can be compared directly, which is why
ticket 1.2 did not store the departure as text.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
if limit was given and is below 1: stop with "bad request"
choose the comparing rule from the sort text; if the text is unknown: stop with "bad request"
if order is "desc": reverse the rule; if it is neither "asc" nor "desc": stop with "bad request"

start with all flights
apply the filters of ticket 1.4
sort with the rule
if limit was given: keep only the first "limit" flights
return the result
```
</details>
