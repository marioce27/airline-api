# Ticket 5.6: Passengers and airports too, and the search runs in the database

**Time:** about 90 minutes · **Read first:** [Queries in the repository](../../../course/part-05/09-queries-in-the-repository.md)

## Why

Two jobs in this ticket.

First, finish the move. Passengers still vanish on restart, and the airports are still typed into a
Java class although the table `airports` has them. Doing the entity and the repository a second and a
third time, without a walkthrough, is what makes it yours.

Second, look at how your flight search works now. It probably asks the database for **all** flights and
then filters them in Java with a stream. With six flights nobody notices. An airline has hundreds of
thousands of rows. Loading them all to return three is the most common performance mistake of people
new to JPA, and reviewers look for it. The database has indexes and is built for filtering. Your job is
to hand it the question.

## What to build

**1. Passengers** are stored in the table `passengers`. All five passenger requests read and write rows.

- The table holds the real passport number. The API still answers with `passportMasked` only.

**2. Airports** are read from the table `airports`.

- `GET /api/airports` returns them in the order of their codes.
- The route rule of ticket 4.2 uses the airports of the table. A new row in `airports` is at once a
  valid origin and destination.

**3. The database filters.**

| Request | The database returns only |
|---|---|
| `GET /api/flights` with `origin`, `destination` and/or `status` | the flights that match |
| `GET /api/airports/{code}/departures` | the flights that start at that airport |

Rules the check relies on:

- All answers are the same as before: filters still ignore upper and lower case, combine with each
  other, and work together with `sort`, `order` and `limit`.
- The check fills the table with a few hundred flights and counts how many rows your application turns
  into Java objects for one search. Loading the whole table does not pass.
- No in-memory storage is left when you are done.
- Passengers survive a restart.

## See it

Register a passenger in the control panel, restart, reload: still there. In the H2 console, run
`SELECT * FROM passengers` and compare the passport column with what the control panel shows.

Then insert an airport of your choice into `airports` with SQL and reload the control panel. It shows
up under **Airports**, and **Add a flight** accepts it as a destination, with no change to your code.

## Check

```
./check 5.6
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

A repository method can carry a condition to the database in two ways: through its name, or through a
query you write on top of it. The search has three filters that may each be missing, so one query has
to cope with "no value given" for each of them. Sorting can be handed to the database as well, as an
extra argument of the method.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Queries in the repository" shows method names that become queries (enough for the departures board),
a written query with an optional filter (the pattern the search needs), and how to pass the sort order.

Things that commonly go wrong:

- The query is written with the names of your Java class and its fields, not with the names of the
  table and its columns. A wrong name stops the application at start-up, and the message quotes the query.
- Your `sort` parameter is text from a client. Keep the check from stage 1 that only known field names
  are accepted, before the value goes anywhere near the database.
- The key of an airport is its code, a text. The repository interface needs to know that type.
- The airport class has no id the database chooses. Its key is given.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
passenger: entity class for the table "passengers", repository interface, service uses it
airport:   entity class for the table "airports" (key: code), repository interface, service uses it
           delete both in-memory storage classes

flight repository:
  a method for the departures board: flights with a given origin, ordered by departure time
  a method for the search, with a written query:
      flights where (no origin given OR origin matches, ignoring case)
                and (no destination given OR destination matches, ignoring case)
                and (no status given OR status matches)
      plus an argument that carries the sort order

flight service, search:
  check sort, order and limit as before
  build the sort order from sort and order
  call the repository method; apply limit to what comes back
```
</details>
