# Ticket 2.5: Register passengers

**Time:** about 50 minutes · **Read first:** nothing new. This ticket repeats 2.1 to 2.4 on a new resource.

## Why

An airline without passengers is a cargo company. Before anyone can book a seat (stage 6), the system
must know who they are.

This is also how a normal working day looks: "we need the same thing as flights, but for passengers".
There is no step-by-step guidance and there are no lessons to read. You have built every piece of this
once. Build it again without looking at the old code more than you must. That repetition is what makes
it stick.

## What to build

| Request | Response |
|---|---|
| `POST /api/passengers` with a JSON body | `201 Created`, `Location: /api/passengers/{id}`, the passenger as JSON |
| `GET /api/passengers` | `200 OK`, all passengers, ordered by `id` |
| `GET /api/passengers/{id}` | `200 OK`, that passenger. `404` if unknown, `400` if the id is not a number |
| `PUT /api/passengers/{id}` with a JSON body | `200 OK`, the passenger after the change. `404` if unknown |
| `DELETE /api/passengers/{id}` | `204 No Content`. `404` if unknown, also the second time |

The body of POST and PUT:

| Field | JSON type |
|---|---|
| `firstName` | text |
| `lastName` | text |
| `email` | text |
| `passportNumber` | text |

A passenger in a response has those four fields plus `id`.

Rules:

- There are no passengers when the application starts. The list is `[]` until someone registers.
- The server chooses the id, as for flights. Passengers have their own ids, separate from flight ids.
- Do not check whether the data makes sense yet (that is stage 4).

## Example

```
POST /api/passengers
Content-Type: application/json

{
  "firstName": "Arta",
  "lastName": "Hoxha",
  "email": "arta.hoxha@example.com",
  "passportNumber": "AB1234567"
}
```

```
201 Created
Location: /api/passengers/1
Content-Type: application/json

{
  "id": 1,
  "firstName": "Arta",
  "lastName": "Hoxha",
  "email": "arta.hoxha@example.com",
  "passportNumber": "AB1234567"
}
```

## Something to notice

While you write this, you will feel that you are typing the flight code a second time with different
names. Good. Notice **which parts** are the same. Stage 3 is about what to do with that feeling.

## See it

Restart and open <http://localhost:8080>. The **Passengers** section has a registration form and a
list. Register two people, then remove one.

## Check

```
./check 2.5
```

## Hints

<details>
<summary>Hint 1: the one hint</summary>

Write down the five endpoints of the table, and next to each one the flight ticket where you built
the same thing. Then build them in that order, running the application after each one.
</details>
