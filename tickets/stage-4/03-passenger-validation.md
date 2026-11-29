# Ticket 4.3: A passenger needs a name, a real email and a passport number

**Time:** about 30 minutes · **Read first:** [Patterns, emails and null](../../../course/part-04/02-patterns-emails-and-null.md)

## Why

The airline sends boarding passes by email and checks passports at the gate. A passenger registered
with the email `asdf` never gets a boarding pass, and nobody finds out until they are standing at the
airport.

This ticket is the second time you validate a body, with less guidance. Doing a thing a second time
without help is how it moves from "I followed the steps" to "I can do this".

## What to build

`POST /api/passengers` and `PUT /api/passengers/{id}` check the body before anything is stored.

| Field | Rule |
|---|---|
| `firstName` | required, not only spaces, at most 50 characters |
| `lastName` | required, not only spaces, at most 50 characters |
| `email` | required, and it has the form of an email address |
| `passportNumber` | required. 6 to 12 characters, each a capital letter or a digit: `AB1234567` |

A body that breaks one or more rules gets `400 Bad Request` and changes nothing.

Rules the check relies on:

- Real names are not refused: `Anne-Marie`, `van der Berg` and `O'Neil` are fine. Do not restrict
  which characters a name may contain.
- A name of exactly 50 characters is allowed, 51 is not.
- An empty text `""` is not an email address.
- A correct passenger is registered exactly as in stage 2, and the passport is still masked in every answer.

## Example

```
POST /api/passengers
Content-Type: application/json

{
  "firstName": "Arta",
  "lastName": "Hoxha",
  "email": "arta.example.com",
  "passportNumber": "AB1234567"
}
```

```
400 Bad Request
```

## See it

In the control panel, under **Passengers**, press **Fill in bad data** and then **Register passenger**.
The request is refused with `400` and the list of passengers does not grow.

## Check

```
./check 4.3
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

The same two steps as ticket 4.1: rules on the record that receives the body, and the switch at the
controller. The new part is that one field can need two rules at once, because most rules say nothing
about a value that is missing.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Patterns, emails and null" has the rule for email addresses and explains which rules let `null` and
the empty text through. If `./check 4.3` reports that an empty email was accepted, that section is the
one to read again.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
on the record that receives a passenger body:
  firstName       : not blank; at most 50 characters
  lastName        : the same
  email           : not blank; has the form of an email address
  passportNumber  : must be present; matches "6 to 12 characters, capital letters or digits"

in the controller: switch the check on for the POST body and for the PUT body
```
</details>
