# Ticket 5.3: Questions about the old system, part 3

**Time:** about 60 minutes · **Read first:** [Grouping](../../../course/part-05/05-grouping.md)

## Why

So far every row of an answer was a row that exists somewhere: a flight, a passenger, a booking.
Managers ask a different kind of question: how many, how much, what is the average, who is the best.
The answer to "how many flights leave from each airport?" has one row per airport, and the number in
it is stored nowhere. The database works it out by putting rows into groups and counting each group.

In Java you would do this with a `HashMap` from airport to counter and a loop. In SQL it is one line,
and it runs inside the database, next to the data, instead of loading every row into your program.
Reports, dashboards and statistics pages are built from queries like these. In interviews, `GROUP BY`
with `HAVING` is the classic second SQL question after the join.

## What to build

Five queries, in `airline/sql/queries/`. The practice database is the same as before:

| Table | Columns |
|---|---|
| `airports` | `code`, `name`, `city`, `country` |
| `flights` | `id`, `flight_number`, `origin`, `destination`, `departure_time`, `total_seats`, `status` |
| `passengers` | `id`, `first_name`, `last_name`, `email`, `passport_number` |
| `bookings` | `id`, `flight_id`, `passenger_id`, `seat`, `price_eur`, `booked_at` |

| File | The question | Tables you need |
|---|---|---|
| `5.3-1.sql` | How many flights leave from each origin | flights |
| `5.3-2.sql` | The flight numbers that more than one flight uses | flights |
| `5.3-3.sql` | The flights with at least 5 bookings: how many bookings, and how much money in total | bookings |
| `5.3-4.sql` | The average ticket price per destination, with the number of bookings behind it | bookings, flights |
| `5.3-5.sql` | The three passengers who spent the most money | passengers, bookings |

The answer to question 2 is a flight number that two different flights carry. The old system let this
happen: your API refuses it since ticket 4.5, but the old database had no rule of its own. Ticket 5.4
gives the database that rule.

The rules are those of ticket 5.1: one `SELECT` statement per file, the columns the file asks for in
that order, sorted the way the file says. The names of the result columns do not matter. Money and
averages are compared with two decimals, so 250 and 250.00 are the same answer.

## Example

The answer to `5.3-1.sql` has 9 rows and starts like this:

| origin | flights |
|---|---|
| TIA | 11 |
| VIE | 5 |
| FCO | 2 |
| HEL | 2 |

FCO and HEL have the same number of flights. The file says which of them comes first.

## See it

```
./sql
```

opens the practice database in your browser. A good way to trust a grouped answer: pick one group,
for example the flights that leave from VIE, select its rows without any grouping and count them
yourself in the grid. Then run the grouped query and compare.

`./sql 5.3-1` runs the query of one file in the terminal.

## Check

```
./check 5.3
```

Then all three SQL tickets together are done. Ticket 5.4 is next: you design tables in which the
wrong rows you found cannot exist.

## Hints

<details>
<summary>Hint 1: the concept</summary>

Grouping folds many rows into one row per group. After that, a row of the answer can only show two
kinds of things: the column you grouped by, and numbers worked out over the whole group (a count, a
sum, an average). A single flight's departure time has no place there, because the group has many.
There are two places to filter. Before the grouping you choose which **rows** take part. After the
grouping you choose which **groups** stay.
</details>

<details>
<summary>Hint 2: where to look</summary>

- "The rule of GROUP BY" in the lesson explains the error you get when you select a column that is
  neither grouped nor worked out over the group.
- Questions 2 and 3 filter on a count. A count does not exist yet when rows are being chosen, so
  that condition cannot go where you put conditions until now. See "HAVING".
- Questions 4 and 5: "Grouping after a join". Write the join first, without grouping, and look at the
  rows. Then decide what to group them by.
- Question 5: two passengers could have the same name. Group by something that is different for
  every passenger, and show the name as well.
- You may sort by a number you worked out. Question 1 needs a second sort column, the example above
  shows why.
- Question 4: you do not need to round the average, the check compares it with two decimals.
- "At least 5" in question 3 includes 5.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

Question 5, in words:

```
start from the passengers
next to each passenger, put each of their bookings      (booking's passenger_id = passenger's id)
make one group per passenger
show per group: first name, last name, the prices added up
sorted by that sum, largest first
keep the first three rows
```
</details>
