# Ticket 8.2: Two people edit the same passenger

**Time:** about one evening · **Read first:** [Optimistic locking](../../../course/part-08/02-optimistic-locking.md)

## Why

Two people at the airline open the same passenger. One corrects the last name and saves. The other
still has the old form open, changes the email and saves too. `PUT` replaces everything, so the first
correction is gone, and nobody gets a message. This is called a lost update.

In ticket 6.2 you solved another clash with a lock: the second request waits. Here waiting does not
help, because the old form may be open for ten minutes. Instead the second person is told that the
data has changed. Knowing **both** ways, and when to use which, is a strong answer for a junior.

## What to build

`passengers` gets a new column in a new migration script:

| Column | Holds | Rules |
|---|---|---|
| `version` | whole number | required; `0` for existing rows and for rows written without it |

| Request | Response |
|---|---|
| any answer with a passenger | has the new field `version` |
| `PUT /api/passengers/{id}` with the `version` that is stored now | `200`, the change is saved, the answer has the next `version` |
| `PUT /api/passengers/{id}` with an older `version` | `409` in your error format, nothing is changed |
| `PUT /api/passengers/{id}` without a `version` | as before: `200`, the change is saved |

Rules the check relies on:

- `version` goes up by exactly one with every change.
- Eight people save at the same moment, all with the same version. Exactly one gets `200`, the other
  seven get `409`.

## Example

```
PUT /api/passengers/3

{ "firstName": "Arta", "lastName": "Kola", "email": "arta@example.com",
  "passportNumber": "AB1234567", "version": 4 }
```

```
409 Conflict
Content-Type: application/problem+json

{ "status": 409, "title": "Conflict",
  "detail": "Passenger 3 was changed by somebody else. Please load it again." }
```

## See it

In the control panel, **Passengers** has a button **Two editors**. It registers a passenger of its own,
saves twice with the version it first saw, shows what happened, and removes the passenger again. Before
this ticket both changes are accepted and the first one is lost. After it, the second gets your `409`.

## Check

```
./check 8.2
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

There are two gaps to close. The long one: minutes between opening the form and saving it. For that the
client sends back the version it saw, and you compare. The short one: milliseconds between your
comparison and the `UPDATE`. For that the database itself must compare, inside the `UPDATE`.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Optimistic locking" has the one annotation that closes the short gap, and names the exception you get.

Things that commonly go wrong:

- Only the annotation and no comparison. Every request loads the passenger fresh, so the version is
  always the newest one and an old form still wins.
- Setting the old version on the loaded object. Hibernate ignores that without a word.
- The exception of the short gap has no place in your error class yet, so seven clients get a `500`.
- The answer shows the old version. The number goes up when the change is really sent to the database,
  which can be later than the line that builds your answer.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
migration: add the column with the default 0
passenger class: a version field, marked so that Hibernate counts and compares it
request: an optional version    answer: the version

service, replace:
  load the passenger
  if the request has a version and it is not the passenger's version -> your conflict exception
  change the fields, save, build the answer from what was really saved

error class: the exception for "somebody was faster" -> 409
```
</details>

## What you may be asked

- What is a lost update? Show me how it happens.
- Why did you lock the row for bookings, but not for passengers?
- What should the client do after the 409?
