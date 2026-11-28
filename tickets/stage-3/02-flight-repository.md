# Ticket 3.2: Flight storage behind an interface

**Time:** about 40 minutes · **Read first:** [Repositories and interfaces](../../../course/part-03/04-repositories-and-interfaces.md)

## Why

Your flights live in a map in memory. In stage 5 they move to a database. If the service is written
against the map class, that move means rewriting the service. If the service is written against a short
list of things storage can do ("find by id", "save", "remove", "give me all"), the move means writing
one new class and changing nothing else.

That short list is an interface. This is the most common use of interfaces in real Java code, and the
answer to the interview question "why do you program against an interface?".

## What to build

| Piece | What it is |
|---|---|
| An interface | says **what** flight storage can do. No map, no annotations, just methods |
| A class marked as a repository | implements the interface with the map and the id counter. This is the only place that knows flights are kept in memory |
| The flight service | asks for the **interface** in its constructor |

Rules the check enforces for every flight endpoint:

- The controller does not use a repository directly. The direction is controller → service → repository.
- The service's constructor asks for an interface, and the object Spring passes in for it is a class
  marked as a repository.
- The service keeps no data itself: no map, list or counter in its fields.
- A flight added through the API is visible everywhere, including the departures board. There is one
  place that stores flights.

The airports code also needs flights. For now it may reach them in any way that keeps the departures
board working. Ticket 3.3 tidies that.

## Data structure note: one object, many threads

Spring creates your repository **once**. Every request uses that same object, and a web server handles
many requests at the same moment, each on its own thread. Two requests adding a flight at the same
instant both write into the same map. `HashMap` was not built for that. Java has a map that was:
`ConcurrentHashMap`. The lesson for ticket 3.3 explains more. "Is a Spring bean thread-safe?" is a
favourite interview question, and "it is a singleton, so only if I make it so" is the answer.

## See it

Restart and open <http://localhost:8080>. In **How your code is wired** the chain for flights now
reads controller → service → repository.

## Check

```
./check 3.2
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Look at what your service calls on the storage class today. Those calls are the interface. Write them
down as method signatures, let the storage class implement them, and change one type in the service.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Repositories and interfaces" does this for the drink menu, including the naming convention for the
interface and the in-memory class. If you rename your existing class in IntelliJ, use Refactor →
Rename so every use follows.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
an interface: find all, find one by id, save, remove, next id (or save hands out the id)

a class marked as a repository, implementing the interface
  holds the map and the counter in its fields (not static)
  fills in the six flights of the timetable when it is created

the service: its constructor parameter and its field have the interface as their type
the controller: no longer mentions storage at all
```
</details>
