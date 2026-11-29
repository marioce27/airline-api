# Ticket 4.4: Every error looks the same

**Time:** about 75 minutes · **Read first:** [One place for errors](../../../course/part-04/04-one-place-for-errors.md), [Problem details](../../../course/part-04/05-problem-details.md)

## Why

Your API now says `400` to bad data, but it does not say **what** is wrong. The person filling in the
form sees "something failed". The developer of the booking website has to guess which of five fields
to mark in red.

Look at your controllers too. The knowledge of "what becomes a 404, what becomes a 400" is spread over
many methods. Every new endpoint has to repeat it, and the day one of them does it differently the API
has two error formats.

Teams solve both with one decision: **one error format for the whole API, produced in one place.**
There is an internet standard for the format, called problem details, and Spring supports it. This
ticket is the biggest of the stage and the one you will be asked about most.

## What to build

Every error answer of the API has the same JSON body, with the content type `application/problem+json`.

| Field | Meaning |
|---|---|
| `status` | number. The same as the status code of the response |
| `title` | text, not empty. The short name of the kind of problem, for example `Not Found` |
| `detail` | text, not empty. One sentence for a human: what was wrong with this request |
| `errors` | only for bodies that break a rule of ticket 4.1 or 4.3: a list with one entry per broken field |

Each entry of `errors` is an object with two texts: `field`, the name of the field as it is written in
the JSON body, and `message`, what is wrong with it.

Which errors:

| Situation | Status | `errors` list |
|---|---|---|
| a flight, passenger or airport that does not exist (any method) | 404 | no |
| a search that makes no sense: unknown `sort`, bad `order`, `limit` below 1 | 400 | no |
| a body that breaks a field rule (tickets 4.1 and 4.3) | 400 | yes |
| a route that breaks a rule of ticket 4.2 | 400 | no |
| a body that is not JSON, an unknown status such as `FLYING`, an id such as `abc` | 400 | no |

Rules the check relies on:

- `errors` names exactly the fields that broke a rule. Two broken fields give entries for both. One
  broken field gives no entry for the others.
- A field that breaks two rules at once may appear twice.
- The wording of `title`, `detail` and `message` is yours. Write them for a person.
- Successful answers do not change at all.
- All of this is produced in one class. When you are done, no controller decides what an error looks like.

## Examples

```
GET /api/flights/9999
```

```
404 Not Found
Content-Type: application/problem+json

{
  "status": 404,
  "title": "Not Found",
  "detail": "There is no flight with id 9999."
}
```

```
POST /api/flights
Content-Type: application/json

{ "flightNumber": "nope", "origin": "TIA", "destination": "VIE",
  "departureTime": "2027-09-01T08:00:00", "totalSeats": 0 }
```

```
400 Bad Request
Content-Type: application/problem+json

{
  "status": 400,
  "title": "Bad Request",
  "detail": "2 fields of the request broke a rule.",
  "errors": [
    { "field": "flightNumber", "message": "must be two capital letters followed by 3 or 4 digits" },
    { "field": "totalSeats", "message": "must be at least 1" }
  ]
}
```

Spring's own format may add the fields `type` and `instance`. They are allowed.

## See it

Two things change in the control panel:

- In **Add a flight** and **Passengers**, a refused request now marks each broken field in red and shows
  its message next to it. The panel reads them from your `errors` list.
- The new section **Error report** sends eight wrong requests and shows, for each one, whether the answer
  has the agreed format. Before this ticket most rows are red.

## Check

```
./check 4.4
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Controllers and services stop building error responses. They only throw an exception that says what
went wrong. One separate class listens for exceptions from all controllers and builds the response:
one method per kind of exception. Spring already has a class for the body, with exactly the fields of
the table above and room for extra ones such as `errors`.
</details>

<details>
<summary>Hint 2: where to look</summary>

"One place for errors" shows the listening class. "Problem details" shows the body class, how to get
the list of broken fields out of the exception Spring throws for a body that fails validation, and two
ways to let Spring format the errors it raises by itself (the last row of the table).

Three things that commonly go wrong:

- A 404 with an empty body means the exception is still turned into a response the old way, and never
  reaches your class.
- If the application no longer starts and the message says a handler is *ambiguous*, two methods claim
  the same exception. This happens when you build on Spring's base class for error handling and also
  write your own method for an exception that the base class already handles. The base class has a
  method for it that you replace instead.
- If field rules give a 400 in the right format but without your `errors` list, Spring's own handler
  answered before yours. That happens when the setting that makes Spring format its own errors is
  switched on and you also wrote a method for the validation exception. The lesson says which
  combination works.
- Stage 3's check wants controllers to stay free of data and storage. Run `./check 3` at the end.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
exception classes of your own, one per kind of problem you can cause:
  "not found" (a flight, passenger or airport)
  "request breaks a rule" (you have this one from ticket 4.2; a search that makes no sense fits here too)

controllers:
  where they answered 404 or 400 themselves, they now throw one of these and nothing else

one class marked as the listener for all controllers:
  when "not found" arrives        -> problem body with status 404 and the exception's message as detail
  when "breaks a rule" arrives    -> problem body with status 400
  when a body failed validation   -> problem body with status 400,
                                     plus "errors": for each broken field, its name and its message
  errors Spring raises by itself (unreadable JSON, wrong type in the address)
                                  -> also a problem body with status 400
                                     (write methods for them, or let Spring's base class do it)

every problem body gets a title
```
</details>
