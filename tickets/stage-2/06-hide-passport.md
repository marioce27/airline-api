# Ticket 2.6: The passport number stays inside

**Time:** about 30 minutes · **Read first:** [DTOs](../../../course/part-02/07-dtos.md)

## Why

Open <http://localhost:8080/api/passengers> after ticket 2.5. Every passport number of every passenger
is on the screen, for anyone who can call the API. That is a data leak, and at a real company it is
the kind of bug that reaches the newspapers.

The cause is ordinary: the object you **store** went straight out as the response. The fix is a habit
every backend team has: what you store and what you send are two different types.

## What to build

No new endpoints. Change what the passenger endpoints **return**.

A passenger in any response (POST, GET one, GET list, PUT) now has exactly these fields:

| Field | JSON type | Meaning |
|---|---|---|
| `id` | number | as before |
| `firstName` | text | as before |
| `lastName` | text | as before |
| `email` | text | as before |
| `passportMasked` | text | the passport number with every character replaced by `*`, except the last four |

Rules:

- `passportNumber` no longer appears in any response.
- Requests do not change: POST and PUT bodies still send `passportNumber`, and the backend still
  stores the full number. Stage 6 needs it for check-in.
- Masking keeps the length: `AB1234567` (9 characters) becomes `*****4567`, `TR9001` becomes `**9001`.

## Example

```
GET /api/passengers/1
```

```
200 OK
Content-Type: application/json

{
  "id": 1,
  "firstName": "Arta",
  "lastName": "Hoxha",
  "email": "arta.hoxha@example.com",
  "passportMasked": "*****4567"
}
```

## Interview note

"What is a DTO and why would you use one?" is one of the most common junior questions. After this
ticket you have a real answer from your own project: the stored passenger has a passport number, the
passenger you send does not, so they cannot be the same class.

## See it

Restart and open <http://localhost:8080>. In the **Passengers** list the passport column changes from
"exposed" in red to a masked value.

## Check

```
./check 2.6
```

Then the whole stage:

```
./check 2
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

You need a second type that describes a passenger as the outside world may see it, and one place that
turns a stored passenger into it. Every endpoint returns the second type. The stored type does not change.
</details>

<details>
<summary>Hint 2: where to look</summary>

"DTOs" masks a loyalty card number the same way. `String` can repeat a text a number of times and can
give you the end of a text from a position onwards.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a record for the response: id, first name, last name, email, masked passport

one method that turns a stored passenger into that record
  masked = as many stars as the passport has characters minus four, then its last four characters

every passenger endpoint: do the work as before, then convert before returning
  (for the list: convert each passenger)
```
</details>
