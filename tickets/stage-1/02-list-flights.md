# Ticket 1.2: List all flights

**Time:** about 30 minutes · **Read first:** [JSON and records](../../../course/part-01/03-json-and-records.md)

## Why

The airline's website needs to show the timetable. The frontend cannot read your Java objects, so the
backend sends the flights as JSON. This endpoint is the heart of the whole system: almost every later
ticket builds on the flight you define here.

## What to build

| Request | Response |
|---|---|
| `GET /api/flights` | `200 OK`, a JSON array with all six flights, ordered by `id` |

Each flight in the JSON has exactly these fields:

| Field | JSON type | Meaning |
|---|---|---|
| `id` | number | unique number of the flight |
| `flightNumber` | text | what is printed on the ticket, such as `AL101` |
| `origin` | text | code of the airport it leaves from |
| `destination` | text | code of the airport it flies to |
| `departureTime` | text | date and time of departure, such as `2027-03-01T08:30:00` |
| `totalSeats` | number | how many seats the plane has |

The timetable. Type this data into your code:

| id | flightNumber | origin | destination | departureTime | totalSeats |
|---|---|---|---|---|---|
| 1 | AL101 | TIA | VIE | 1 March 2027, 08:30 | 180 |
| 2 | AL102 | VIE | TIA | 1 March 2027, 12:15 | 174 |
| 3 | AL205 | TIA | FCO | 1 March 2027, 07:05 | 120 |
| 4 | AL310 | VIE | HEL | 2 March 2027, 09:40 | 150 |
| 5 | AL311 | HEL | VIE | 2 March 2027, 14:20 | 144 |
| 6 | AL420 | TIA | IST | 28 February 2027, 22:50 | 200 |

You decide which classes to create. You need something that describes one flight, somewhere to keep the
six flights, and a controller.

## New Java thing: `LocalDateTime`

A departure is a date and a time. Do not store it as a `String`: you could not sort it or compare it
safely, and ticket 1.5 will need that. Java has a type for exactly this, `java.time.LocalDateTime`
("local" means it carries no time zone). You create a value with its static method `of`, giving year,
month, day, hour and minute as numbers. Spring turns it into JSON text like `2027-03-01T08:30:00`
by itself. That format is called ISO 8601, and nearly every API uses it.

## Example

```
GET /api/flights
```

```
200 OK
Content-Type: application/json

[
  {
    "id": 1,
    "flightNumber": "AL101",
    "origin": "TIA",
    "destination": "VIE",
    "departureTime": "2027-03-01T08:30:00",
    "totalSeats": 180
  },
  ... five more flights ...
]
```

The order of the fields inside one flight does not matter. The order of the flights does.

## See it

Restart the application and open <http://localhost:8080>. The **Flights** table fills with your six
flights. Below the table the panel shows the exact request it sent and the raw JSON your code returned.

## Check

```
./check 1.2
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

When a controller method returns an object instead of text, Spring converts it to JSON. A list of
objects becomes a JSON array. The JSON field names come from the names you give the parts of your
flight type, so they must match the table letter for letter.
</details>

<details>
<summary>Hint 2: where to look</summary>

The lesson "JSON and records" builds a list of drinks the same way. A record is the shortest way to
describe a flight. For the place that keeps the flights, think about what later tickets will ask:
"give me all flights" and "give me the flight with this id".
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a record for one flight, with the six fields of the table (departure as a date-time type)

somewhere, a list holding the six flights from the timetable

a controller
  a method answering GET on /api/flights
    return the list
```
</details>
