# Ticket 8.6: Run on real PostgreSQL

**Time:** one or two evenings · **Read first:** [Profiles and a real database](../../../course/part-08/06-profiles-and-a-real-database.md)

**There is no check for this ticket.** You try it yourself with the list at the end. The course was
built without Docker, so nothing here was tested on a real PostgreSQL server.

## Why

Until now your data lives in H2, a small database inside your application that behaves like PostgreSQL.
Real projects use a database server. "It runs on PostgreSQL in Docker, and the tests run on H2" is an
honest sentence for your CV, once it is true.

## What to build

1. **A Compose file** in the `airline` folder that starts one PostgreSQL server with one command and
   keeps its data when the container is removed.
2. **A profile named `postgres`**: a second settings file with the address, the user and the password
   of that server. Without the profile everything stays as it is, so the tests and
   `./mvnw spring-boot:run` still use H2.
3. **Your migration scripts unchanged.** Flyway creates the same tables on the new server.
4. **Your README** says how to start it both ways.

Rules for yourself:

- No real password in git. `.env` is already in `airline/.gitignore`.
- Do not change scripts that already ran to make PostgreSQL happy. If something has to change, add a new one.

The driver and Flyway's PostgreSQL part are already in `pom.xml`.

## Things to watch for

- **The port.** If a PostgreSQL is already installed on your computer, it uses port 5432. Give your
  container another port on the outside, for example 5433, or you will talk to the wrong server.
- **Optional filters.** Your flight search asks "is this value missing, or does it match?" in one
  query. PostgreSQL wants to know the type of a value even when it is missing, and is stricter about it
  than H2. If the timetable without filters fails, look there first.
- **Settings that beat each other.** A profile file wins over `application.properties`, and an
  environment variable wins over both.

## Try it yourself

- [ ] the application starts with the profile, and the log names PostgreSQL
- [ ] the timetable shows the six flights, with and without filters, sorted, and on its second page
- [ ] a new flight, passenger and booking work, and a wrong one is still refused in your error format
- [ ] a full flight cannot be overbooked, and the standby list moves up
- [ ] manifest and sales report show the same numbers as on H2
- [ ] everything is still there after the container was stopped and started again
- [ ] without the profile, `./check 5` and `./check 6` still pass

## What you may be asked

- Why do your tests run on another database than the application? What is the risk?
- What is a container, and how does it differ from installing PostgreSQL?
- Where do you keep the password in production?
