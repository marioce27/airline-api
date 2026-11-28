# Ticket 2.1: Add a flight

**Time:** about 45 minutes · **Read first:** [POST and request bodies](../../../course/part-02/01-post-and-request-bodies.md), [Ids and state in memory](../../../course/part-02/02-ids-and-state-in-memory.md), [ResponseEntity](../../../course/part-02/03-response-entity.md)

## Why

Until now the timetable was typed into the code. To add a flight, a developer had to change the program
and restart it. The airline's planners want to add flights themselves, from the control panel.

This is the first time your backend **changes** something. Three questions come with that, and every
backend developer answers them daily: where does the new data arrive (the request body), who decides
its id (the server), and how do you tell the client it worked and where the new thing lives (201 and
the `Location` header).

## What to build

| Request | Response |
|---|---|
| `POST /api/flights` with a JSON body | `201 Created`, a `Location` header with the address of the new flight, and the stored flight as JSON |

The request body:

| Field | JSON type |
|---|---|
| `flightNumber` | text |
| `origin` | text |
| `destination` | text |
| `departureTime` | text in the form `2027-04-10T06:45:00` |
| `totalSeats` | number |

Rules:

- The **server** chooses the `id`. The body has no `id`. If a client sends one anyway, it is ignored.
- The id is one that no flight has ever had. See the data structure note.
- The `Location` header is `/api/flights/{id}` with the new id.
- The response body is the flight as stored, with all six fields including the new `id`.
- After the request, the new flight is part of everything: `GET /api/flights`, `GET /api/flights/{id}`,
  the filters, the sorting, the departures board.
- Do not check whether the data makes sense yet (empty number, zero seats). That is stage 4.

Your flight data from stage 1 may be stored in a way that cannot be changed. Changing that is part of
this ticket.

## Good to know: a 400 you did not write

If a correct-looking POST comes back as `400 Bad Request`, look at the type you used for the request
body. When that type has a field of a primitive number type (`int`, `long`) and the JSON has no value
for it, Spring refuses the whole request before your method runs. A stored flight has an `id`, and the
body does not. That is one more reason the body gets a type of its own.

Two other automatic answers you may meet while trying things by hand: JSON that is cut off or
misspelled gives `400`, and a body sent without the header `Content-Type: application/json` gives
`415 Unsupported Media Type`. The control panel always sends the header.

## Example

```
POST /api/flights
Content-Type: application/json

{
  "flightNumber": "AL500",
  "origin": "TIA",
  "destination": "HEL",
  "departureTime": "2027-04-10T06:45:00",
  "totalSeats": 160
}
```

```
201 Created
Location: /api/flights/7
Content-Type: application/json

{
  "id": 7,
  "flightNumber": "AL500",
  "origin": "TIA",
  "destination": "HEL",
  "departureTime": "2027-04-10T06:45:00",
  "totalSeats": 160
}
```

The id does not have to be 7. It has to be new.

## Data structure note: who hands out ids?

A tempting idea is "the new id is the number of flights plus one". It works until ticket 2.4 lets staff
remove a flight: remove flight 3 of 7, add a new one, and it gets id 7, which already exists.
"Highest id plus one" has a quieter problem: remove the newest flight and its id is given out again,
so an old link to that flight now shows a different one.

The usual answer is a counter that only ever goes up and is never reset. Think about where it starts,
given that six flights already exist.

## See it

Restart and open <http://localhost:8080>. The **Add a flight** form sends this request. Fill it in and
press **Add flight**: the response appears under the form, and the new flight shows up in the
**Flights** table. Restart the application and it is gone again. Memory is not a database. That is
stage 5.

## Check

```
./check 2.1
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

The JSON body becomes a Java object when a method parameter is marked as the request body. The body
has no id, so its shape is not the shape of a stored flight: it deserves its own small type. Your
method then builds the real flight from the body plus a fresh id, stores it, and answers with a
response where you set the status and a header yourself.
</details>

<details>
<summary>Hint 2: where to look</summary>

"POST and request bodies" shows the request record and the body parameter for a drink order.
"Ids and state in memory" shows the counter and the map. "ResponseEntity" shows how to answer
201 with a Location header.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a record for the request body: the five fields a client sends

a method answering POST on /api/flights, taking the request body
  ask the counter for the next id
  build a flight from that id and the five fields
  store it where the other flights are
  answer "created", with the address /api/flights/{new id} and the flight as body
```
</details>
