# Ticket 8.1: Fare types

**Time:** about one evening · **Read first:** [Polymorphism instead of if](../../../course/part-08/01-polymorphism-instead-of-if.md)

## Why

"What is polymorphism?" is one of the most common questions in a Java interview, and most answers are
about cats and dogs. After this ticket yours is about your own code.

The airline starts selling business tickets. A business passenger may bring more luggage and pays less
for extra kilos. The quick way is an `if` in the luggage service. Then comes a third fare, and a rule
about changing a booking, and the same `if` sits in five places. The other way: each fare is a class
that knows its own rules, and the service does not ask which one it has.

## What to build

**1. The fare of a booking.** `bookings` gets a new column in a **new** migration script:

| Column | Holds | Rules |
|---|---|---|
| `fare` | text | required, `ECONOMY` or `BUSINESS`; a row written without a fare is `ECONOMY` |

| Request | Response |
|---|---|
| `POST /api/flights/{id}/bookings` with `"fare": "BUSINESS"` | `201`, the booking has `"fare": "BUSINESS"` |
| the same without `fare`, or with `null` | `201`, `"fare": "ECONOMY"` |
| the same with a fare that does not exist | `400` in your error format |

Every answer that shows a booking has the new field `fare`.

**2. Luggage depends on the fare.**

| Fare | Free kilos per booking | Every kilo above |
|---|---|---|
| `ECONOMY` | `airline.free-baggage-kg` (23) | `airline.extra-kg-fee-eur` (8) |
| `BUSINESS` | twice that setting (46) | half that fee (4) |

`freeAllowanceKg` in `GET /api/bookings/{id}/luggage` is the allowance of that booking's fare.

Rules:

- Bookings from before this ticket are `ECONOMY`, and everything from ticket 6.4 still holds for them.
- Both numbers still come from the settings. Business is calculated from them.
- **The design is the point of this ticket:** one interface for "what a fare says about luggage", one
  class per fare, and no question "is this business?" in the luggage service. The check cannot see
  this. A reviewer will, and you will show it on screen.

## Example

A business booking checks in 32 kg and then 17 kg. The first piece is free. The second takes the total
to 49 kg, which is 3 above 46, so it costs 12 EUR.

## Your own tests

Your tests of ticket 7.1 call the fee calculation directly. If you move it or give it another
parameter, they no longer compile, or they test the wrong place. That is normal: change the tests with
the code, add cases for business, and update the `7.1` lines in `tickets/stage-7/my-tests.properties`.

## See it

In the control panel, **Bookings** has a fare to choose. Book a business ticket, press **Luggage** next
to it and check in 32 and then 17 kilos.

## Check

```
./check 8.1
```

Then `./check 6` and `./check 7.1`, because you moved their code.

## Hints

<details>
<summary>Hint 1: the concept</summary>

The service needs two answers for a booking: how many kilos are free, and what an extra kilo costs.
Who gives those answers is different for each fare. An interface names the questions; each class
answers them in its own way.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Polymorphism instead of if" shows two ways to find the right object for a value.

Things that commonly go wrong:

- The old rows. A required column cannot be added to a table that has rows, unless the script says
  what the old rows get. The checks of stage 6 also write bookings without a fare.
- A constructor of the booking class or the request record gets one more parameter, and your own tests
  of 7.2 stop compiling. The compiler lists every place.
- Half of 8 euros with whole-number arithmetic works by luck. Half of 5 does not.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
migration: add the column, with a default and a condition on its two values

interface: free kilos? price of an extra kilo? (and: for which fare am I?)
economy class: answers with the two settings
business class: answers with twice the first and half the second

luggage service:
  find the rules that belong to the booking's fare
  do the same calculation as before, with the numbers these rules give
```
</details>

## What you may be asked

- What is the difference between overriding and overloading? Where in this code is which?
- Why an interface here and not an abstract class?
- What would you have to change to add a third fare?
