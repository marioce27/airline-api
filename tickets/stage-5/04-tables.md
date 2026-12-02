# Ticket 5.4: Design the airline's tables

**Time:** about 75 minutes · **Read first:** [Creating tables](../../../course/part-05/06-creating-tables.md), [Migrations](../../../course/part-05/07-migrations.md)

## Why

In tickets 5.2 and 5.3 you found the dirt of the old system: two flights with one number, a flight from
an airport that does not exist, a flight with no seats. The old tables had no rules, so nothing stopped
those rows.

Your Java code already refuses such data (stage 4). That is not enough. Other programs write to the
same database, people fix data by hand with SQL, and code has bugs. The table is the last line of
defence, and it is the only one that every writer has to pass. "What is a primary key, a foreign key, a
unique constraint?" is asked in every junior backend interview.

You also learn how teams create tables at all: never by hand, always with numbered scripts that run
the same way on every computer.

## What to build

**1. Tell the application where its database is.** Add this line to
`src/main/resources/application.properties`:

```
spring.datasource.url=jdbc:h2:mem:airline;MODE=PostgreSQL
```

`mem` means the database lives in memory for now: it is empty at every start, so you can change your
scripts as often as you like. Ticket 5.5 moves it to a file.

**2. Migration scripts** in `src/main/resources/db/migration` that create three tables and fill two of them.

Table `airports`

| Column | Holds | Rules |
|---|---|---|
| `code` | text, three letters | the primary key |
| `name` | text | required |
| `city` | text | required |
| `country` | text | required |

Table `flights`

| Column | Holds | Rules |
|---|---|---|
| `id` | whole number | the primary key; the database chooses it for new rows |
| `flight_number` | text | required; no two flights have the same |
| `origin` | text | required; must be the `code` of an airport |
| `destination` | text | required; must be the `code` of an airport; differs from `origin` |
| `departure_time` | date and time | required |
| `total_seats` | whole number | required; between 1 and 850 |
| `status` | text | required; `SCHEDULED` or `CANCELLED` |

Table `passengers`

| Column | Holds | Rules |
|---|---|---|
| `id` | whole number | the primary key; the database chooses it for new rows |
| `first_name` | text | required |
| `last_name` | text | required |
| `email` | text | required |
| `passport_number` | text | required |

Table and column names must be exactly these. The column types are your choice.

**3. The data the airline starts with**, also in a migration script:

- the five airports of ticket 1.6 (`FCO`, `HEL`, `IST`, `TIA`, `VIE`) with the same names, cities and countries
- the six flights of ticket 1.2 with the ids 1 to 6, all `SCHEDULED`
- no passengers

Rules the check relies on:

- The database itself refuses a row that breaks a rule of the tables above. The check writes rows with
  plain SQL, past all your Java code.
- A flight inserted without an id gets an id above 6. The counter of the id column must not start again
  at 1 after your six flights.
- An airport that flights still use cannot be deleted.
- Two passengers may have the same email or passport number.
- The scripts are run by Flyway. Nothing else creates tables.
- The API does not change in this ticket. Your application still answers from memory; the tables wait for ticket 5.5.

## See it

Restart the application and open <http://localhost:8080/h2-console>. In the login form enter the JDBC
URL `jdbc:h2:mem:airline`, the user name `sa` and no password. Your three tables are in the list on the
left, next to `flyway_schema_history`, where Flyway notes which scripts it ran.

Try to break your own rules there, for example with an `INSERT` of a flight from `XXX`. The database
should answer with an error.

## Check

```
./check 5.4
```

When the application does not start, read the first `Caused by` line in the console. Flyway names the
script and the line of the SQL error.

## Hints

<details>
<summary>Hint 1: the concept</summary>

Every rule in the tables above is one piece of a `CREATE TABLE` statement: some are written next to a
column, one compares two columns and is written after the columns. The order of the tables matters: a
table that points at another one can only be created after it. The same holds for the rows you insert.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Creating tables" has one example of each kind of rule on the coffee shop's tables. "Migrations" has
the folder, the file names and a script that inserts rows.

Two things that commonly go wrong:

- If you insert the six flights **with** their ids written out, the id counter of the table does not
  notice and starts at 1 for the next flight. The check reports an id of 6 or below, or the database
  refuses the row. Either let the database number the six rows itself, or move the counter afterwards.
- If the check says a table is missing although your script looks right, look at the file name. Flyway
  ignores files that do not follow its naming pattern, without an error.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
script 1: create tables
  airports:    code is the key; three more required text columns
  flights:     id is the key and chosen by the database
               flight_number required and unique
               origin and destination required, each points at airports.code
               departure_time required
               total_seats required, with a condition on its range
               status required, with a condition on its two allowed values
               one more condition for the whole row: origin is not destination
  passengers:  id is the key and chosen by the database; four required text columns

script 2: the starting data
  five rows into airports first
  six rows into flights, in the order of the ids 1 to 6
```
</details>
