# Ticket 2.3: Delay or cancel a flight

**Time:** about 45 minutes · **Read first:** [PATCH and enums](../../../course/part-02/05-patch-and-enums.md)

## Why

Fog in Vienna. Operations must push a departure back by ninety minutes, or cancel the flight. They
know one thing: the new time, or the word "cancelled". Making them send all five fields again, as PUT
demands, invites mistakes: one wrong digit in the seats and the plane shrinks.

Cancelled flights are also not removed. Passengers still need to see them, marked as cancelled.
So a flight gets a **status**.

## What to build

**1. A new field on every flight**

| Field | JSON type | Values |
|---|---|---|
| `status` | text | `SCHEDULED` or `CANCELLED` |

- Every flight of the timetable starts as `SCHEDULED`. So does every flight added with POST.
- The field appears wherever a flight appears: the list, one flight, the departures board, the
  responses of POST and PUT.
- POST and PUT bodies do **not** contain a status. PUT keeps the status the flight already has.

**2. A partial change**

| Request | Response |
|---|---|
| `PATCH /api/flights/{id}` with a JSON body, flight exists | `200 OK`, the flight after the change |
| `PATCH /api/flights/{id}`, no flight has that id | `404 Not Found` |
| `PATCH /api/flights/{id}` with a status that does not exist, such as `FLYING` | `400 Bad Request`, nothing changes |

The body may contain `departureTime`, `status`, or both. A field that is not in the body stays as it is.

**3. A filter**

`GET /api/flights` gets one more optional query parameter:

| Parameter | Effect |
|---|---|
| `status` | keep only flights with this status, written exactly `SCHEDULED` or `CANCELLED`. Any other value gives `400 Bad Request` |

## Examples

```
PATCH /api/flights/2
Content-Type: application/json

{ "status": "CANCELLED" }
```

```
200 OK

{
  "id": 2,
  "flightNumber": "AL102",
  "origin": "VIE",
  "destination": "TIA",
  "departureTime": "2027-03-01T12:15:00",
  "totalSeats": 174,
  "status": "CANCELLED"
}
```

```
PATCH /api/flights/4
Content-Type: application/json

{ "departureTime": "2027-03-02T11:10:00" }
```

returns flight 4 with the new departure time and its status unchanged.

```
GET /api/flights?status=CANCELLED
```

returns only the cancelled flights.

## Data structure note: a fixed set of values

A status could be a `String`. Then `"CANCELED"` (one L), `"cancelled"` and `"Cancelled"` are all
different texts, and the compiler helps with none of them. An `enum` lists the allowed values once.
A typo in your code no longer compiles, and a wrong value from a client is rejected before your
method even runs. "Why an enum and not a String?" is a common interview question.

## See it

Restart and open <http://localhost:8080>. The flights table has a **Status** column. Click a flight,
then use **Cancel flight**, **Schedule again** or **Delay** in the **Flight details** card. The
**Status** filter above the table uses the new query parameter.

## Check

```
./check 2.3
```

Stage 1 must still pass after you add the field:

```
./check 1
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Three small jobs. Give the flight a status of an enum type. Write a request type for PATCH whose two
fields may be absent, and treat "absent" as "leave it alone". Let the status filter take the enum type
directly, so a wrong value is refused for you.
</details>

<details>
<summary>Hint 2: where to look</summary>

"PATCH and enums" shows a partial change to an order and how an enum travels in JSON. For the filter,
remember from ticket 1.3 what Spring does when a value in the request cannot be converted to the type
of your parameter.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
an enum with the two statuses; the flight gets a field of that type
every place that creates a flight decides its status:
  timetable and POST: scheduled      PUT: the status the old flight had

a record for the PATCH body: a departure time and a status, both may be absent

a method answering PATCH on /api/flights/{id}
  if no flight has that id: stop with "not found"
  new time   = the time from the body if it was sent, otherwise the flight's current time
  new status = the status from the body if it was sent, otherwise the flight's current status
  store a flight with those two values and everything else unchanged, and return it

the list method takes one more optional parameter, of the enum type
  if it was given: keep only flights with that status
```
</details>
