# Ticket 5.7: The timetable comes in pages

**Time:** about 60 minutes · **Read first:** [Pages](../../../course/part-05/10-pages.md)

## Why

`GET /api/flights` returns every flight the airline has. That works with six and breaks with sixty
thousand: the answer takes seconds, the phone app runs out of memory, and nobody reads past the first
screen anyway.

Every list endpoint of a real API returns one page at a time and says how many there are in total. You
have used this as a customer on every shop website. "How would you paginate this endpoint?" is a
standard interview question, and Spring Data has it built in.

## What to build

A new endpoint. `GET /api/flights` stays exactly as it is.

| Request | Response |
|---|---|
| `GET /api/timetable` | `200 OK`, one page of flights as a JSON object |

Query parameters, all optional:

| Parameter | Meaning | Default |
|---|---|---|
| `page` | which page, counting from 0 | `0` |
| `size` | flights per page, from 1 to 50 | `5` |
| `origin`, `destination`, `status` | the same filters as the flight search | no filter |

The response:

| Field | Meaning |
|---|---|
| `content` | the flights of this page, each with the same fields as in `GET /api/flights` |
| `page` | the page number that was asked for |
| `size` | the page size that was asked for |
| `totalElements` | how many flights match the filters in total |
| `totalPages` | how many pages that makes with this size |

Rules the check relies on:

- The flights are ordered by departure time, earliest first. Flights with the same departure time are
  ordered by id. Without the second rule a flight could show up on two pages.
- A page behind the last one is not an error: `200` with an empty `content` and the real totals.
- When nothing matches the filters, `totalElements` and `totalPages` are 0.
- `page` below 0, or `size` below 1 or above 50, is `400` in your error format. So is a `page` or `size`
  that is not a number, and an unknown `status`.
- The database returns only the flights of the page. The check fills the table with 150 extra flights
  and counts how many rows become Java objects for one page of 10.
- The response is an object of your own with exactly the five fields above.

## Example

```
GET /api/timetable?page=1&size=2
```

```
200 OK
Content-Type: application/json

{
  "content": [
    { "id": 1, "flightNumber": "AL101", "origin": "TIA", "destination": "VIE",
      "departureTime": "2027-03-01T08:30:00", "totalSeats": 180, "status": "SCHEDULED" },
    { "id": 2, "flightNumber": "AL102", "origin": "VIE", "destination": "TIA",
      "departureTime": "2027-03-01T12:15:00", "totalSeats": 174, "status": "SCHEDULED" }
  ],
  "page": 1,
  "size": 2,
  "totalElements": 6,
  "totalPages": 3
}
```

## See it

The control panel has a new section **Timetable**, with **Previous** and **Next** buttons and a page
size. Add a few flights and walk through the pages. The line under the table shows "page 2 of 4, 17
flights" from your numbers.

## Check

```
./check 5.7
```

Then the whole stage and the earlier ones:

```
./check 5
./check 1
./check 2
./check 3
./check 4
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

You describe the page you want (number, size, sort order) as one object and pass it to a repository
method. The method hands back an object that holds the rows of that page and the totals. Spring Data
asks the database twice for you: once for the rows of the page, once for the count.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Pages" shows the request object, the result object and its getters, and why the answer of your API is
a small record of your own. Your search query from ticket 5.6 already has the three filters. A second
repository method can use the same query and take a page request where the other one takes a sort order.

If `totalPages` is right but the same flight appears on two pages, the sort order has only one rule.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a record for the answer: content, page, size, totalElements, totalPages

flight repository:
  a method with the filter query of ticket 5.6 that takes a page request and returns a page of flights

flight service:
  if page < 0, or size < 1, or size > 50 -> throw your "request breaks a rule" exception
  build the page request: page, size, sort by departure time and then id
  call the repository method

controller, GET /api/timetable:
  read page (default 0), size (default 5) and the three optional filters
  call the service, copy the five values from the page object into your record
```
</details>
