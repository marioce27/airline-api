# Ticket 5.1: Questions about the old system, part 1

**Time:** about 45 minutes · **Read first:** [Tables and SELECT](../../../course/part-05/01-tables-and-select.md), [Sorting and limiting](../../../course/part-05/02-sorting-and-limiting.md)

## Why

Your API keeps everything in memory, so every restart wipes the airline. A database is coming. Before
you design its tables, you get to know one: the airline's **old system** was exported into a practice
database, and the operations team has questions about it.

This is daily work in a backend job. A colleague asks "which flights leave Tirana tomorrow?", a bug
report says "some passengers got no email", and nobody builds an endpoint for that. You open a SQL
console, write a query and answer in two minutes. It is also how you debug: when the API returns
something strange, the first thing you do is look at the rows. And every junior backend interview has
a SQL part.

No Java in this ticket. No Spring either. Only SQL.

## What to build

Six queries, one for each question below. You write each one into its own file.

### The practice database

Four tables. You do not need to open the script that creates them (`airline/sql/old-system.sql`),
everything is in this table:

| Table | Columns | One row is |
|---|---|---|
| `airports` | `code`, `name`, `city`, `country` | an airport, such as `TIA`, Tirana International Airport, Tirana, Albania |
| `flights` | `id`, `flight_number`, `origin`, `destination`, `departure_time`, `total_seats`, `status` | one flight. `origin` and `destination` hold airport codes. `status` is `SCHEDULED` or `CANCELLED` |
| `passengers` | `id`, `first_name`, `last_name`, `email`, `passport_number` | a person who can book |
| `bookings` | `id`, `flight_id`, `passenger_id`, `seat`, `price_eur`, `booked_at` | one passenger's seat on one flight, and what it cost |

There are 8 airports, 26 flights, 24 passengers and 70 bookings. The flights depart between
28 February and 7 March 2027. This ticket needs only `airports`, `flights` and `passengers`, one table
per query.

Table and column names are written in lower case with underscores (`departure_time`). That is the
habit in SQL, where Java would write `departureTime`.

### The questions

| File in `airline/sql/queries/` | The question |
|---|---|
| `5.1-1.sql` | The list of all airports |
| `5.1-2.sql` | Every flight that leaves from TIA, earliest first |
| `5.1-3.sql` | The next three flights that leave from VIE on 3 March 2027 or later |
| `5.1-4.sql` | The passengers who have no email address |
| `5.1-5.sql` | The passengers whose email address ends with `example.org` |
| `5.1-6.sql` | The flights to VIE, HEL or IST that depart from 2 March up to and including 5 March 2027 |

Each file starts with a comment: the question in the words of the colleague who asked, the columns
the answer must have and how it must be sorted. Write your query under the comment.

Rules the check relies on:

- One `SELECT` statement per file. A semicolon at the end is fine.
- The columns the file asks for, in that order, and no others.
- The rows sorted the way the file says. Without `ORDER BY` a database may return rows in any order
  it likes, so "it happened to come out right" does not count.
- The names of the result columns do not matter. Only the values are compared.

## Example

The answer to `5.1-2.sql` has 11 rows and starts like this:

| flight_number | destination | departure_time |
|---|---|---|
| AL420 | IST | 2027-02-28 22:50 |
| AL205 | FCO | 2027-03-01 07:05 |
| AL101 | VIE | 2027-03-01 08:30 |

Look closer at the full answer once you have it. Two things in it should not be possible in an
airline. The old system let them happen. Keep them in mind for ticket 5.4.

## See it

```
./sql
```

opens the practice database in your browser. The four tables are listed on the left: click a table
name to see its columns. Type a query into the big box, press **Run**, and the result appears as a
grid underneath. Work on each query there until the grid looks right, then paste the query into
its file.

The database lives in memory and is rebuilt every time you start `./sql`, so you cannot break
anything. Press Ctrl+C in the terminal to stop it.

If you prefer the terminal, `./sql 5.1-2` runs the query in that file and prints the result.

## Check

```
./check 5.1
```

When a query is wrong, the check tells you which row it expected and which row came back.

## Hints

<details>
<summary>Hint 1: the concept</summary>

A query answers four questions, always in the same order: which columns do I want, from which table,
which rows do I keep, and in which order do I want them. You already do this in Java with a stream:
a filter, a sort, a limit. SQL says the same thing, only you describe the result and the database
decides how to get it.
</details>

<details>
<summary>Hint 2: where to look</summary>

- Text goes in single quotes, and it must match exactly: capital letters count. Double quotes mean
  something else in SQL.
- A date and time is written as text in single quotes, year first. A date without a time means
  midnight at the **start** of that day. That matters for question 6: read "IN and BETWEEN" in the
  second lesson again and think about where 5 March ends.
- "No value" is not compared with `=`. See "NULL: no value" in the second lesson for question 4.
- Question 5: "LIKE" in the second lesson. Two passengers share a last name, so one sort column is
  not enough to fix the order.
- Question 3: "LIMIT" in the second lesson. The limit only means something after the sort.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

Question 6, in words:

```
the four columns the file names
from the flights table
keep a row when
    its destination is one of the three codes
    and its departure lies between the first minute of 2 March and the last minute of 5 March
sorted by departure
```
</details>
