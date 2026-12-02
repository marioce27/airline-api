# Ticket 5.5: Flights are stored in the database

**Time:** about 2 hours · **Read first:** [Entities and repositories](../../../course/part-05/08-entities-and-repositories.md), [Migrations](../../../course/part-05/07-migrations.md)

## Why

Add a flight in the control panel, stop the application, start it again. The flight is gone. Every
real backend keeps its data in a database, so that a restart, a crash or a new version loses nothing.

This is the ticket stage 3 prepared you for. Your services talk to storage through an interface. Now
you swap what is behind the interface, from a `HashMap` to a table, and the controllers do not notice.
It is also the biggest change so far. Take it in small steps and run `./check` often.

JPA, Hibernate and Spring Data are the three names every Java job advert lists. After this ticket you
have used all three.

## What to build

Every request about flights reads from and writes to the table `flights` of ticket 5.4.

| Request | Where the data comes from or goes |
|---|---|
| `GET /api/flights`, `GET /api/flights/{id}` | rows of the table |
| `POST /api/flights` | a new row; the database chooses the id |
| `PUT` and `PATCH /api/flights/{id}` | the row is changed |
| `DELETE /api/flights/{id}` | the row is deleted |

And the database moves to a file. In `application.properties`:

- change `spring.datasource.url` from `jdbc:h2:mem:airline` to `jdbc:h2:file:./data/airline` and keep
  `;MODE=PostgreSQL`
- add `spring.jpa.hibernate.ddl-auto=validate`

Rules the check relies on:

- The API answers exactly as before. Same JSON fields, same status codes, same error format. All earlier
  stages must still pass.
- The check writes rows into the table with SQL and expects them in the API, and the other way round.
  A copy of the flights in memory does not pass.
- The six flights of the timetable come from your migration script, once. They are not inserted by Java
  code, and not a second time on the next start.
- The rules of stage 4 still answer first: a duplicate flight number is a `409` in your error format,
  not an error from the database.
- An id is never used twice, also after a flight was removed.
- Passengers and airports may stay in memory until ticket 5.6.

Two things you will meet on the way:

- A JPA entity cannot be a record. The lesson says why and what to use instead. The JSON must keep the
  same field names.
- With `validate`, the application refuses to start when your class and your table do not fit. The
  message names the table and the column. Read it; it is the fastest help you get in this ticket.

## The database file

The file appears in a folder `data` next to where the application runs. It is ignored by git: a
database is never committed. If you change a migration script that already ran, the application stops
at start-up with a checksum error. At a job you would add a new script instead. Here, while you are
still building, you may delete the `data` folder and start fresh.

## See it

In the control panel: add a flight, stop the application, start it, reload the page. The flight is
still there. Cancel a flight and restart again: still cancelled.

Then look at the same data from the other side. Open <http://localhost:8080/h2-console> with the JDBC
URL `jdbc:h2:file:./data/airline`, user `sa`, no password, and run a `SELECT` on `flights`. Change a
departure time there with an `UPDATE` and reload the control panel.

## Check

```
./check 5.5
```

Then the earlier stages:

```
./check 1
./check 2
./check 3
./check 4
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Three pieces. A class that describes one row of the table, marked so that JPA knows which table and
which column each field belongs to. A repository interface for which Spring Data writes the
implementation itself. And your service, which keeps its logic and calls the new repository. The
in-memory class for flights is no longer needed when you are done.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Entities and repositories" builds all three pieces for the coffee shop's drinks.

Things that commonly go wrong:

- Your repository interface from stage 3 has methods you wrote yourself. The interface Spring Data
  gives you already has methods for the same jobs, with slightly different names and return types.
  Decide which ones you keep, and let the compiler show you every place in the service that must follow.
- "Is this flight number taken?" was a search through a map. Now it is a question to the table. Ticket
  5.6 has a whole lesson on such questions, but one small method is enough here: the lesson shows how a
  method name alone becomes a query.
- If a new flight gets no id, or the database complains about a missing id, the class does not say
  that the database chooses the id.
- If stage 3's check now complains about a controller or a service, read which rule it names. Nothing
  about the layers has to change in this ticket.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
the flight class:
  becomes an ordinary class marked as an entity of the table "flights"
  one field per column; the id field is marked as the key and as "chosen by the database"
  the status field is stored as its name (text), not as a number
  an empty constructor for JPA, getters for JSON, a way to change the fields that PUT and PATCH change

the flight repository:
  an interface that extends Spring Data's repository interface for (flight class, type of the id)
  plus one method that finds a flight by its flight number

the flight service:
  add     -> build a flight without an id, save it, return what save gives back (it has the id)
  replace -> find the row, change its fields, save
  remove  -> delete the row if it exists
  the checks of stage 4 stay where they are

settings: the file URL and the validate line
delete the in-memory flight storage
```
</details>
