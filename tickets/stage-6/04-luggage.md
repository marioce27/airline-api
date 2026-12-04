# Ticket 6.4: Check in luggage

**Time:** about 2 hours · **Read first:** [One to many](../../../course/part-06/08-one-to-many.md), [Money](../../../course/part-06/03-money.md)

## Why

`GET /api/info` has promised "23 kg of free baggage" since stage 3, and nothing ever used the number.
Now a passenger arrives at the desk with three suitcases, and the airline wants money for every kilo
above the allowance. Luggage fees are a large part of what a low-cost airline earns.

Two things to practise. A booking **has many** pieces of luggage: the second kind of relationship,
seen from the other side than in ticket 6.1. And a calculation with edges. The fee is easy when a
suitcase is far below or far above the limit. The bugs live exactly at 23 kilos, and in the piece that
is partly free and partly paid. Finding the edge cases of a rule before the customer does is what a
junior developer is asked to show, in the interview and in the first code review. In stage 7 you will
write your own tests for this very calculation.

## What to build

**1. A new setting.** Add this line to `src/main/resources/application.properties`, next to
`airline.free-baggage-kg`:

```
airline.extra-kg-fee-eur=8
```

**2. A new table, `luggage`**, in a new migration script.

| Column | Holds | Rules |
|---|---|---|
| `id` | whole number | the primary key; the database chooses it for new rows |
| `booking_id` | whole number | required; must be the `id` of a booking |
| `weight_kg` | whole number | required; between 1 and 32 |
| `fee_eur` | decimal number | required; 0 or more |

**3. Two requests.**

| Request | Response |
|---|---|
| `POST /api/bookings/{bookingId}/luggage` | `201 Created`, the new piece |
| `GET /api/bookings/{bookingId}/luggage` | `200 OK`, all pieces of the booking with totals |

The body of the `POST`:

| Field | Type | Rules |
|---|---|---|
| `weightKg` | whole number | required; from 1 to 32 |

The piece in the `201` answer:

| Field | Meaning |
|---|---|
| `id` | chosen by the database |
| `bookingId` | the booking it belongs to |
| `weightKg` | its weight |
| `feeEur` | what this piece costs |

The answer of the `GET`:

| Field | Meaning |
|---|---|
| `bookingId` | the booking |
| `pieces` | a list of `{ id, weightKg, feeEur }`, ordered by id |
| `totalWeightKg` | the weights added up |
| `totalFeeEur` | the fees added up |
| `freeAllowanceKg` | the free kilos per booking, from the setting |

Errors of the `POST`, in the format of ticket 4.4:

| Situation | Status |
|---|---|
| `weightKg` missing, below 1 or above 32 | 400, with `errors` naming `weightKg` |
| the booking does not exist | 404 |
| the booking is not `CONFIRMED` (it is `STANDBY` or `CANCELLED`) | 409 |
| the booking already has 3 pieces | 409 |

**The fee.** Every booking may check in `airline.free-baggage-kg` kilos **in total** for free, however
many pieces that is. Every kilo above costs `airline.extra-kg-fee-eur`. The `feeEur` of a piece is what
that piece adds to the total fee of the booking.

Rules the check relies on:

- The allowance belongs to the booking, not to each piece. Three pieces of 20 kilos are not free.
- A piece that takes the booking to exactly the allowance is free. The first kilo above it costs.
- The fee of a piece is decided when it is checked in and stored in its row. Earlier pieces keep their fee.
- Both numbers come from the settings. Started with `airline.free-baggage-kg=30` and
  `airline.extra-kg-fee-eur=5`, the fees follow, and `freeAllowanceKg` says 30.
- `GET` for a booking without luggage is `200` with an empty `pieces` list, `totalWeightKg` 0 and
  `totalFeeEur` 0. `GET` for a booking that does not exist is `404`.
- Each piece is a row of `luggage`, and the database refuses rows that break the rules of the table.
- A refused piece changes nothing.

## Examples

With 23 kilos free and 8 euros per kilo, one booking checks in three pieces:

| Piece | Weight | Total so far | Kilos over the allowance so far | This piece adds | `feeEur` |
|---|---|---|---|---|---|
| 1 | 20 | 20 | 0 | 0 kilos | 0 |
| 2 | 10 | 30 | 7 | 7 kilos | 56 |
| 3 | 5 | 35 | 12 | 5 kilos | 40 |

`totalWeightKg` is 35 and `totalFeeEur` is 96, which is 12 kilos times 8.

The edge, on another booking:

| Piece | Weight | Total so far | Kilos over the allowance so far | This piece adds | `feeEur` |
|---|---|---|---|---|---|
| 1 | 23 | 23 | 0 | 0 kilos | 0 |
| 2 | 1 | 24 | 1 | 1 kilo | 8 |

And one that starts above the allowance:

| Piece | Weight | Total so far | Kilos over the allowance so far | This piece adds | `feeEur` |
|---|---|---|---|---|---|
| 1 | 30 | 30 | 7 | 7 kilos | 56 |
| 2 | 2 | 32 | 9 | 2 kilos | 16 |

The second piece of the first table as a request:

```
POST /api/bookings/5/luggage
Content-Type: application/json

{ "weightKg": 10 }
```

```
201 Created
Content-Type: application/json

{ "id": 2, "bookingId": 5, "weightKg": 10, "feeEur": 56 }
```

And after the third piece:

```
GET /api/bookings/5/luggage
```

```
200 OK
Content-Type: application/json

{
  "bookingId": 5,
  "pieces": [
    { "id": 1, "weightKg": 20, "feeEur": 0 },
    { "id": 2, "weightKg": 10, "feeEur": 56 },
    { "id": 3, "weightKg": 5, "feeEur": 40 }
  ],
  "totalWeightKg": 35,
  "totalFeeEur": 96,
  "freeAllowanceKg": 23
}
```

## See it

The control panel has a new section **Luggage**. Choose a booking, enter a weight and press the
button. Each piece is listed with its fee, and the totals stand under the list. Check in 20, 10 and 5
kilos and compare with the first table above. Try a fourth piece, a piece of 40 kilos, and a piece for
a cancelled booking.

Then change the two `airline.` settings, restart, and check in the same three pieces on a fresh
booking. With 30 kilos free and 5 euros per kilo they cost 0, 0 and 25.

## Check

```
./check 6.4
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

The fee of a new piece depends on what the booking has already checked in, so the service needs one
number from the table before it can calculate: the weight so far. From there, think in **kilos over
the allowance**, not in pieces. How many kilos was the booking over before this piece? How many is it
over with this piece? The difference is what this piece pays for. Neither number can go below zero.

The relationship is the one of ticket 6.1 again: the piece points at its booking. You do not need a
list of pieces inside the booking class to make this work.
</details>

<details>
<summary>Hint 2: where to look</summary>

"One to many" builds the pointing side for the coffee shop and has, in the section "You often do not
need the list", the repository methods that list and count the rows of one parent. "Money", section
"BigDecimal", shows how to multiply with the money type. Your settings class from ticket 3.4 is where
the new number arrives.

Things that commonly go wrong:

- Comparing each piece with the allowance by itself. Then 20, 10 and 5 kilos cost nothing, and the
  check says the second piece should cost 56.
- Charging the whole piece once the booking is over the limit. The piece of 10 kilos in the first table
  pays for 7 kilos, not for 10.
- Off by one at the edge: the piece that reaches exactly 23 is free.
- The fee passes through a `double` on its way. Keep kilos as whole numbers and money in the money type.
- The new setting is `null` or 0 at start-up: the name of the field in your settings class and the name
  in the properties file do not match the way Spring pairs them (ticket 3.4).
- The "3 pieces" rule and the "must be CONFIRMED" rule are `409`, not `400`. The request is fine; the
  stored data says no.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
migration script (new file): the table luggage with its four columns and their rules
settings: one more value, the price per extra kilo
the luggage class: entity of "luggage", points at its booking; weight, fee
repository: the pieces of one booking ordered by id; how many pieces a booking has

luggage service, check in(booking id, weight)        <- one transaction
  find the booking -> not there: "not found"
  booking is not CONFIRMED -> "conflict"
  booking has 3 pieces already -> "conflict"
  before = the weights of its pieces added up
  after  = before + the new weight
  over before = before - free kilos, but not below 0
  over after  = after  - free kilos, but not below 0
  fee = (over after - over before) times the price per kilo
  save the piece with this fee

luggage service, overview(booking id)
  find the booking -> not there: "not found"
  load its pieces in id order
  add up the weights, add up the fees
  answer with the pieces, both sums and the free kilos from the settings

controller: POST validates weightKg (required, 1 to 32) and answers 201; GET answers the overview
```
</details>
