# Ticket 4.1: A flight needs a number, a route and seats

**Time:** about 45 minutes · **Read first:** [Validation with annotations](../../../course/part-04/01-validation-with-annotations.md), [Patterns, emails and null](../../../course/part-04/02-patterns-emails-and-null.md)

## Why

Right now your API stores anything. Try it in the control panel: add a flight with an empty number and
zero seats. It gets an id and shows up in the timetable. In a real airline that row would reach the
booking page, the departures board and the invoices before anybody noticed.

A backend never trusts what it receives. The control panel is not the only client: anybody can send a
request with a tool, and other programs have bugs. Checking the data at the door is the first thing a
reviewer looks for in a `POST` endpoint, and "how do you validate a request body in Spring?" is a
standard junior interview question.

## What to build

`POST /api/flights` and `PUT /api/flights/{id}` check the body before anything is stored.

| Field | Rule |
|---|---|
| `flightNumber` | required. Two capital letters followed by 3 or 4 digits: `AL101`, `AL4100` |
| `origin` | required. Exactly three capital letters: `TIA` |
| `destination` | required. Exactly three capital letters |
| `departureTime` | required |
| `totalSeats` | between 1 and 850, both included |

"Required" means: leaving the field out, or sending `null`, breaks the rule.

| Request | Response |
|---|---|
| a body that follows every rule | as before: `201 Created` for `POST`, `200 OK` for `PUT` |
| a body that breaks one or more rules | `400 Bad Request` |

Rules the check relies on:

- A refused request changes nothing. No flight is added, and a refused `PUT` leaves the flight as it was.
- A body that follows the rules works exactly as in stage 2. Run `./check 2` to be sure.
- Only the status code is checked in this ticket. What the error body looks like is ticket 4.4.
- `PATCH` stays as it is.

The library you need (`spring-boot-starter-validation`) is already in `pom.xml`. Reload the Maven
project in IntelliJ once so it is downloaded.

## Examples

```
POST /api/flights
Content-Type: application/json

{
  "flightNumber": "al-7",
  "origin": "TIA",
  "destination": "VIE",
  "departureTime": "2027-09-01T08:00:00",
  "totalSeats": 150
}
```

```
400 Bad Request
```

The same answer for `"totalSeats": 0`, for `"origin": "Tirana"`, and for a body without `departureTime`.

## See it

Restart and open <http://localhost:8080>. In **Add a flight**, press **Fill in bad data** and then
**Add flight**. Before this ticket the flight is created. After it, the panel shows `400` and the
timetable stays clean.

## Check

```
./check 4.1
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

You do not write `if` statements for these rules. You describe each rule next to the field it belongs
to, on the record that receives the body. Then you tell Spring, at the place where the body arrives,
that it must be checked. Spring answers 400 by itself when a rule is broken, and your method never runs.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Validation with annotations" covers required fields and number limits, and the one word that switches
the check on. "Patterns, emails and null" covers the shape of a text (capital letters, digits, how
many). If every bad request is still accepted, the switch at the controller method is what is missing.
Remember there are two methods that receive a flight body.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
on the record that receives a flight body:
  flightNumber   : must be present; must match "two capital letters, then 3 or 4 digits"
  origin         : must be present; must match "three capital letters"
  destination    : the same
  departureTime  : must be present
  totalSeats     : at least 1, at most 850

in the controller, on the body parameter of the POST method and of the PUT method:
  mark the parameter so that Spring checks the rules before calling the method
```
</details>
