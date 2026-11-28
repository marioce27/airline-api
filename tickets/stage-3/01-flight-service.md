# Ticket 3.1: A service for flights

**Time:** about 60 minutes · **Read first:** [Beans and the container](../../../course/part-03/01-beans-and-the-container.md), [Constructor injection](../../../course/part-03/02-constructor-injection.md), [The service layer](../../../course/part-03/03-the-service-layer.md)

## Why

Open the class that answers `GET /api/flights`. It reads query parameters, decides which sort values are
allowed, filters, sorts, limits, picks status codes, hands out ids and builds flights. It works. It is also
the kind of class a reviewer sends back with one comment: "controller is doing everything".

The reason is practical. In stage 6 a booking must check a flight's seats and status. That code will
not be a controller, so it cannot ask your controller. The rules have to live somewhere **every** part of
the application can reach. That place is a service.

This stage adds almost no new behaviour. The same requests give the same answers. What changes is where
the code lives, and that is exactly what interviewers ask about: "explain the layers of a Spring application".

## What to build

Split the flight code into two jobs:

| Layer | Job | Knows about |
|---|---|---|
| Controller | read the request, call the service, choose the status code and the response shape | HTTP |
| Service | the rules and decisions: filtering, sorting, limiting, what "cancel" and "delay" mean, building and replacing flights | flights |

Rules the check enforces for every flight endpoint (`GET`, `POST`, `PUT`, `PATCH`, `DELETE` under `/api/flights`):

- The class that answers the request **receives a service through its constructor**: a class marked as a
  service, created by Spring, passed in by Spring.
- That class uses constructor injection only. No field is filled in by an injection annotation.
- That class keeps no data itself: no map, list or counter in its fields.
- Everything from stages 1 and 2 still behaves the same.

Where storage lives is not checked in this ticket. Your storage class can stay as it is for now;
the service uses it. Ticket 3.2 deals with it.

You decide the names. You decide how many methods the service has.

## What goes where: a rule of thumb

Ask of each line: "would this line still be needed if the request came from a command-line tool
instead of HTTP?" If yes, it belongs in the service. If it only exists because of HTTP (paths, query
parameters, status codes, `Location`, JSON shapes), it stays in the controller.

For "not found" the service has to tell the controller somehow that there is nothing. The lesson shows
one way. Pick one way and use it everywhere.

## See it

Restart and open <http://localhost:8080>. The new section **How your code is wired** lists the objects
Spring created from your classes and what each one needs. Before this ticket your flight controller
points straight at storage. After it, a service sits in between.

## Check

```
./check 3.1
```

And because this ticket moves a lot of working code:

```
./check 1
./check 2
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Three things have to be true. There is a new class that Spring knows is a service. The controller has
a constructor that takes it and keeps it in a final field. The controller's methods have become short:
each one calls one service method and turns the result into an HTTP answer.
</details>

<details>
<summary>Hint 2: where to look</summary>

"The service layer" shows a fat controller method split in two for a drink order. "Constructor
injection" shows the constructor and the final field. Start with one endpoint, the simplest one, run
the application, then move the next. Do not move everything at once.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a class marked as a service
  its constructor takes whatever stores the flights today
  one method per thing the airline can do with flights:
    search (origin, destination, status, sort, order, limit) -> list of flights
    find one, add, replace, change part, remove

the controller
  its constructor takes the service (and nothing that stores data)
  each endpoint: read the request -> call one service method -> build the response
```
</details>
