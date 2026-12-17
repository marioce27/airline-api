# Airline backend: the roadmap

You are the new backend developer of a small airline. The backend is one Spring Boot application,
and it grows ticket by ticket, the way software grows in a real team.

```
Website / control panel  --->  Airline API (your code)  --->  Database (from stage 5)
```

Each ticket is one small feature with a clear finish line: `./check <stage>.<ticket>` passes.
Later tickets build on the code you wrote for earlier ones, so you keep reading and improving your own code.

A stage is done when all its tickets pass (`./check 1` runs a whole stage).
Stages are built one at a time. Tickets of later stages may still change, based on how the earlier ones went for you.

## Stage 1: The timetable (ready)

After this stage the API can show flights and airports. You learn HTTP, controllers, JSON, path
variables, query parameters and status codes.

| Ticket | Feature | You practise |
|---|---|---|
| [1.1](stage-1/01-status.md) | The API says it is running | first controller, plain text |
| [1.2](stage-1/02-list-flights.md) | List all flights | records, JSON, lists, `LocalDateTime` |
| [1.3](stage-1/03-one-flight.md) | Show one flight, 404 if missing | path variables, 404, list vs hash map |
| [1.4](stage-1/04-search-flights.md) | Search flights by route | optional query parameters, filtering |
| [1.5](stage-1/05-sort-and-limit.md) | Sort and limit the timetable | comparators, defaults, 400 for bad input |
| [1.6](stage-1/06-airports.md) | Airports and the departures board | a second resource, hash map with a natural key |

## Stage 2: Staff can change things (ready)

After this stage staff can manage flights and register passengers. You learn POST, PUT, PATCH, DELETE,
request bodies, 201 and 204, and why the JSON you send out is not always the object you store.

| Ticket | Feature | You practise |
|---|---|---|
| [2.1](stage-2/01-add-flight.md) | Add a flight | POST, request body, 201, `Location` header, generating ids |
| [2.2](stage-2/02-change-flight.md) | Change a flight | PUT as full replacement, 404 |
| [2.3](stage-2/03-delay-or-cancel.md) | Delay or cancel a flight | a `status` field, enums, PATCH for a partial change |
| [2.4](stage-2/04-remove-flight.md) | Remove a flight | DELETE, 204, what "idempotent" means |
| [2.5](stage-2/05-passengers.md) | Register passengers | a third resource, built without guidance |
| [2.6](stage-2/06-hide-passport.md) | The passport number stays inside | request and response DTOs |

## Stage 3: Clean it up the way teams expect (ready)

No new features. The same API, reorganised into layers. This is the stage interviewers ask most about.

| Ticket | Feature | You practise |
|---|---|---|
| [3.1](stage-3/01-flight-service.md) | A service for flights | `@Service`, constructor injection, what a bean is |
| [3.2](stage-3/02-flight-repository.md) | Flight storage behind an interface | repository interface, in-memory `HashMap` implementation |
| [3.3](stage-3/03-passengers-and-airports.md) | The same for passengers and airports | repeating the pattern from memory, no static data, thread safety |
| [3.4](stage-3/04-settings.md) | Settings that are not in the code | `application.properties`, configuration properties |

## Stage 4: Bad data stays out (ready)

After this stage the API refuses nonsense and explains why, in one consistent error format.

| Ticket | Feature | You practise |
|---|---|---|
| [4.1](stage-4/01-flight-validation.md) | A flight needs a number, a route and seats | Bean Validation on request bodies |
| [4.2](stage-4/02-route-rules.md) | A route goes from one airport to a different one | rules that involve several fields or stored data, your own exception class |
| [4.3](stage-4/03-passenger-validation.md) | A passenger needs a name, a real email and a passport number | patterns, validating a second resource |
| [4.4](stage-4/04-error-format.md) | Every error looks the same | `@RestControllerAdvice`, problem details |
| [4.5](stage-4/05-duplicates.md) | No two flights with the same number | 409 Conflict, checking uniqueness |

## Stage 5: Data survives a restart (ready)

Until here everything lived in memory and vanished on restart. Now a database arrives. First you learn
to talk to it directly in SQL, then you design the tables, then you let Java do the talking.

| Ticket | Feature | You practise |
|---|---|---|
| [5.1](stage-5/01-select.md) | Questions about the old system, part 1 | SELECT, WHERE, ORDER BY, LIMIT |
| [5.2](stage-5/02-joins.md) | Questions about the old system, part 2 | JOIN and LEFT JOIN across flights, airports, passengers and bookings |
| [5.3](stage-5/03-grouping.md) | Questions about the old system, part 3 | GROUP BY, HAVING, aggregates |
| [5.4](stage-5/04-tables.md) | Design the airline's tables | CREATE TABLE, primary and foreign keys, constraints, Flyway migrations |
| [5.5](stage-5/05-flights-in-the-database.md) | Flights are stored in the database | `@Entity`, Spring Data JPA repository, a database in a file |
| [5.6](stage-5/06-search-in-the-database.md) | Passengers and airports too, and the search runs in the database | derived queries, `@Query`, `Sort` |
| [5.7](stage-5/07-pages.md) | The timetable comes in pages | `Pageable`, `Page`, a new endpoint `GET /api/timetable` |

## Stage 6: Bookings and luggage (ready)

The real business. This stage has the rules that make an airline an airline.

| Ticket | Feature | You practise |
|---|---|---|
| [6.1](stage-6/01-book-a-flight.md) | A passenger books a flight | a table that points at two others, `@ManyToOne`, nested addresses, `BigDecimal` |
| [6.2](stage-6/02-booking-rules.md) | No overbooking, no double booking | business rules, 409, `@Transactional`, two requests at once and a lock |
| [6.3](stage-6/03-standby.md) | Standby list when a flight is full | a queue in a table, who gets the seat when someone cancels |
| [6.4](stage-6/04-luggage.md) | Check in luggage, with a free allowance and fees | one-to-many, calculations in the service, settings |
| [6.5](stage-6/05-manifest.md) | The passenger manifest of a flight | reading across tables through JPA, the N+1 problem |
| [6.6](stage-6/06-sales-report.md) | Sales report | GROUP BY from Java, load factor per flight |
| [6.7](stage-6/07-routes.md) | (Stretch, optional) Find a route | a graph and breadth-first search |

## Stage 7: Prove it works, then ship it (ready)

You have been relying on my tests. Now you write your own, and make the project presentable.

| Ticket | Feature | You practise |
|---|---|---|
| [7.1](stage-7/01-test-the-fee.md) | Test the luggage fee | JUnit, AssertJ, edge cases, parameterized tests |
| [7.2](stage-7/02-test-the-rules.md) | Test the booking rules without a database | Mockito |
| [7.3](stage-7/03-test-the-endpoints.md) | Test the flight endpoints | web slice tests with MockMvc |
| [7.4](stage-7/04-test-the-queries.md) | Test your queries | data slice tests |
| [7.5](stage-7/05-ship-it.md) | Ship it | API documentation with OpenAPI, README, continuous integration with GitHub Actions |

Your tests in stage 7 are graded by running them against your code and against broken versions of it.
A test is only worth something if it fails when the code is wrong.

## Stage 8: Enterprise extras (optional, ready)

Six small features around things that banks, insurers and consulting firms ask for. They do not depend
on each other; only 8.3 helps with 8.4.

| Ticket | Feature | You practise |
|---|---|---|
| [8.1](stage-8/01-fare-types.md) | Economy and business fares | polymorphism: an interface with one class per fare |
| [8.2](stage-8/02-two-editors.md) | Two people edit the same passenger | optimistic locking, compared with the lock of 6.2 |
| [8.3](stage-8/03-report-as-xml.md) | The sales report as XML | XML, JAXB, content negotiation |
| [8.4](stage-8/04-seats-over-soap.md) | Free seats over SOAP | XSD, WSDL, contract first |
| [8.5](stage-8/05-read-xbrl.md) | Read an XBRL file | XBRL, reading XML from outside safely |
| [8.6](stage-8/06-postgresql.md) | Run on real PostgreSQL (not checked) | Docker Compose, Spring profiles |
