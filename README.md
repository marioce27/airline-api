# Airline API

A REST API for a small airline, built with **Java 25, Spring Boot, Spring Data JPA (Hibernate), Flyway and H2**.
It manages flights, a paged timetable, passengers, bookings that cannot be oversold, a standby list,
luggage fees, passenger manifests and sales reports.

This is a learning project, built ticket by ticket through a Spring Boot and SQL course.

## Run it

Requires Java 25. From this folder:

```bash
./mvnw spring-boot:run
```

The API starts on `http://localhost:8080`.

- **API documentation (try every endpoint in the browser):** `http://localhost:8080/swagger-ui/index.html`
- OpenAPI description as JSON: `http://localhost:8080/v3/api-docs`

The database is an H2 file database created by Flyway migrations on first start, with six seed flights.

## What it does

- **Bookings are never oversold.** A full flight answers `409 Conflict`, also when twelve requests
  arrive at the same moment for the last three seats: the flight row is locked (`SELECT ... FOR UPDATE`)
  before the seats are counted.
- **Standby list.** A passenger can join the waiting list of a full flight. When a confirmed booking is
  cancelled, the first one on the list gets the seat in the same transaction.
- **Luggage fees.** Every booking has a free allowance; each kilo above it is charged. The fee is
  calculated when a piece is checked in and stored with it.
- **Passenger manifest** for a flight with masked passports and luggage, in 3 SQL queries whatever the
  number of passengers (no N+1).
- **Sales report** per flight: confirmed and standby bookings, ticket revenue, luggage fees and load
  factor, computed with `GROUP BY` in the database.
- **Errors** follow RFC 9457 (`application/problem+json`): 400 with a list of broken fields, 404, 409.

## Endpoints (overview)

| Method | Address | What it does |
|---|---|---|
| GET | `/api/flights` | search flights by origin, destination, status |
| GET | `/api/timetable` | timetable, one page at a time |
| GET / POST / PUT / PATCH / DELETE | `/api/flights/{id}` | one flight |
| GET | `/api/airports/{code}/departures` | departures of an airport |
| POST / GET | `/api/passengers` | register and list passengers |
| POST | `/api/flights/{id}/bookings` | book a flight (or join standby) |
| POST | `/api/bookings/{id}/cancel` | cancel a booking |
| GET | `/api/flights/{id}/seats` | booked, free and waiting seats |
| POST / GET | `/api/bookings/{id}/luggage` | check in luggage, see fees |
| GET | `/api/flights/{id}/manifest` | passenger manifest |
| GET | `/api/reports/sales` | sales report per flight |

Every endpoint is described in the Swagger UI.

## Tests

```bash
./mvnw test
```

- **My own tests** are in `src/test/java/airline`:
  - `LuggageFeeTest`: the fee calculation and its edge cases (plain JUnit)
  - `BookingServiceTest`: booking and cancelling rules with Mockito mocks, no database
  - `FlightControllerTest`: the HTTP contract of the flight endpoints (`@WebMvcTest`)
  - `FlightRepositoryTest`: filters, sorting and paging against a real database (`@DataJpaTest`)

  They were checked with mutation testing (PIT): the code was broken on purpose in many small ways,
  and the tests had to fail for each change.
- **The course's tests** are in `src/test/java/tickets`. They came with the course and check every ticket
  end to end.

GitHub Actions runs all tests on every push.

## Tech

Java 25 · Spring Boot 4 · Spring Web MVC · Spring Data JPA / Hibernate · Bean Validation · Flyway · H2 ·
springdoc-openapi · JUnit 5 · AssertJ · Mockito · PIT

## What I learned

The hardest and most useful part was what a single endpoint does not show: two requests racing for the
same seat, a query that runs 62 times instead of 3, and a sum that counts a ticket twice when you join
a one-to-many table. Next, I want to run the airline on PostgreSQL with Docker Compose.