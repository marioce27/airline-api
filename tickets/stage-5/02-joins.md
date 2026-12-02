# Ticket 5.2: Questions about the old system, part 2

**Time:** about 60 minutes · **Read first:** [Joins](../../../course/part-05/03-joins.md), [Left joins](../../../course/part-05/04-left-joins.md)

## Why

The questions of ticket 5.1 each needed one table. Real questions rarely do. "Who sits on flight
AL205?" needs the bookings **and** the passengers, because a booking only stores the number of a
passenger, not the name. Putting rows of two tables together is called a join, and it is the reason
data is split into tables in the first place.

In an interview the SQL task is nearly always a join. And the second half of this ticket is what you
do when data looks wrong at work: you ask the database for the rows that have **no** partner in the
other table.

## What to build

Five queries, in `airline/sql/queries/`. The practice database is the same as in ticket 5.1:

| Table | Columns |
|---|---|
| `airports` | `code`, `name`, `city`, `country` |
| `flights` | `id`, `flight_number`, `origin`, `destination`, `departure_time`, `total_seats`, `status` |
| `passengers` | `id`, `first_name`, `last_name`, `email`, `passport_number` |
| `bookings` | `id`, `flight_id`, `passenger_id`, `seat`, `price_eur`, `booked_at` |

How the tables point at each other:

- `bookings.flight_id` holds the `id` of a flight.
- `bookings.passenger_id` holds the `id` of a passenger.
- `flights.origin` and `flights.destination` hold the `code` of an airport.

| File | The question | Tables you need |
|---|---|---|
| `5.2-1.sql` | The passenger list of flight AL205 (the flight with id 3), with seats | bookings, passengers |
| `5.2-2.sql` | Every flight that departs before 2 March 2027, with the **city** it leaves from and the **city** it flies to | flights, and airports twice |
| `5.2-3.sql` | Every flight that Anna Gruber (passenger id 7) booked: the city it goes to, when it leaves, what she paid | bookings, flights, airports |
| `5.2-4.sql` | The flights that nobody booked | flights, bookings |
| `5.2-5.sql` | The flights whose origin is not in the list of airports | flights, airports |

The answer to question 5 is a flight that leaves from an airport that does not exist. The old system
let this happen, because nothing told the database that an origin must be an airport. Ticket 5.4 makes
it impossible.

The rules are those of ticket 5.1: one `SELECT` statement per file, the columns the file asks for in
that order, sorted the way the file says. The names of the result columns do not matter.

## Example

The answer to `5.2-2.sql` has 6 rows and starts like this:

| flight_number | from | to | departure_time |
|---|---|---|---|
| AL420 | Tirana | Istanbul | 2027-02-28 22:50 |
| AL421 | Istanbul | Tirana | 2027-03-01 06:10 |

## See it

```
./sql
```

opens the practice database in your browser. Build a join in steps: first select everything from one
table and run it, then add the second table and run it again, and look at how each row grew wider.
Choose your columns last. When the grid shows the answer, paste the query into its file.

`./sql 5.2-1` runs the query of one file in the terminal.

## Check

```
./check 5.2
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

A join puts a row of one table next to the row of another table that it points at. You say which
rows belong together with a condition: this column of the first table equals that column of the
second. An ordinary join keeps only rows that found a partner. A left join keeps every row of the
first table, and where there is no partner the columns of the second table are empty (`NULL`). That
emptiness is something you can filter on.
</details>

<details>
<summary>Hint 2: where to look</summary>

- When two tables have a column with the same name (both `flights` and `passengers` have `id`), the
  database asks which one you mean. Give each table a short name and put it in front of the column:
  see "Aliases" in the first lesson.
- Question 2 needs two different airports for one flight. One join cannot give you both. See "The
  same table twice".
- Question 3: "Three tables". Join one table at a time and run the query after each step.
- Questions 4 and 5: "Finding rows without a partner" and "Broken pointers" in the second lesson.
  If a query returns no rows at all, you probably used an ordinary join, or compared with `= NULL`.
- If a join returns far too many rows, the condition that says which rows belong together is missing
  or compares the wrong columns.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

Question 3, in words:

```
start from the bookings
next to each booking, put the flight it points at        (booking's flight_id = flight's id)
next to that, put the airport the flight flies to        (flight's destination = airport's code)
keep the rows whose booking belongs to passenger 7
show: flight number, the airport's city, departure time, price
sorted by departure time
```
</details>
