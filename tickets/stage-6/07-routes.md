# Ticket 6.7: (Stretch) Find a route

**Time:** about 2 hours · **Optional** · **Read first:** [Graphs and breadth-first search](../../../course/part-06/11-graphs-and-breadth-first-search.md)

**This ticket is optional.** It teaches nothing new about Spring or SQL. It is pure Java data
structures, the kind of problem a coding interview puts on the whiteboard. Stage 6 counts as done
without it, and you can say "next stage" after ticket 6.6. `./progress` will still list it as open, so
you can come back to it whenever you like, for example before an interview.

## Why

A customer in Tirana wants to go to Helsinki. Your timetable has no flight from TIA to HEL, and your
API says so. A real booking site would answer: "fly to Vienna and change there." Finding that answer
means looking at the timetable as a **network**: airports are the points, flights are the arrows
between them.

The same structure is behind "people you may know", the fastest way in a navigation app, and which
packages your Maven build has to download first. It is called a graph, and "find the shortest way
from A to B" is one of the most common tasks in coding interviews. Here it is on data you built
yourself, behind an endpoint you can show.

## What to build

| Request | Response |
|---|---|
| `GET /api/routes?from=TIA&to=HEL` | `200 OK`, the way from one airport to the other that needs the fewest flights |

The response:

| Field | Meaning |
|---|---|
| `from` | the airport code the route starts at |
| `to` | the airport code it ends at |
| `flights` | how many flights the route needs |
| `airports` | the airport codes along the way, in order, starting with `from` and ending with `to` |

Errors, all in the format of ticket 4.4:

| Situation | Status |
|---|---|
| `from` or `to` is missing | 400 |
| `from` and `to` are the same airport | 400 |
| `from` or `to` is a code that is not in `airports` | 404 |
| both airports exist, but no way leads from one to the other | 404 |

Rules the check relies on:

- Only `SCHEDULED` flights count. A cancelled flight is not an arrow.
- A flight only goes in its own direction. A flight from VIE to HEL does not take anybody from HEL to VIE.
- The answer is the way with the **fewest flights**. Departure times do not matter in this ticket.
- When several ways need the same number of flights, the answer is the one whose list of airport codes
  comes first in alphabetical order, compared code by code from the left.
- A route may have any number of stops, not only one.
- Flights may form circles (TIA to VIE and VIE to TIA already do). The search must end, with an answer
  or with `404`.
- `airports` always has one entry more than `flights`.

## Examples

The six flights of the timetable as arrows:

| From | To |
|---|---|
| TIA | VIE, FCO, IST |
| VIE | TIA, HEL |
| HEL | VIE |
| FCO | nowhere |
| IST | nowhere |

```
GET /api/routes?from=TIA&to=HEL
```

```
200 OK
Content-Type: application/json

{ "from": "TIA", "to": "HEL", "flights": 2, "airports": ["TIA", "VIE", "HEL"] }
```

```
GET /api/routes?from=TIA&to=FCO
```

```
200 OK
Content-Type: application/json

{ "from": "TIA", "to": "FCO", "flights": 1, "airports": ["TIA", "FCO"] }
```

No flight leaves from FCO at all, so nothing can be reached from there:

```
GET /api/routes?from=FCO&to=TIA
```

```
404 Not Found
Content-Type: application/problem+json

{
  "status": 404,
  "title": "Not Found",
  "detail": "There is no route from FCO to TIA."
}
```

**Two ways of the same length.** Imagine four airports AAA, BBB, CCC and DDD with these flights:
AAA to CCC, AAA to BBB, BBB to DDD, CCC to DDD. From AAA to DDD there are two ways with 2 flights:

| Way | Compared from the left |
|---|---|
| AAA, BBB, DDD | first codes equal, then BBB comes before CCC: this one wins |
| AAA, CCC, DDD | |

The answer is `"airports": ["AAA", "BBB", "DDD"]`, whichever of the flights was added first.

## Data structure note

Three structures work together here, and all three are from MOOC.fi.

- **The graph: a map from an airport to its neighbours.** `HashMap` from a code to the collection of
  codes you can reach with one scheduled flight. Building it takes one walk over the flights. After
  that, "where can I go from VIE?" is one lookup, where a scan of the flight list would be O(n) every
  time.
- **A queue of airports still to look at.** You start with `from`. You take the airport at the front,
  and put its neighbours at the back. Because a queue is first in, first out, every airport that is one
  flight away is handled before any that is two flights away, and those before any that is three away.
  So the first time you reach `to`, no shorter way can exist. This is breadth-first search. With a
  stack in place of the queue the search would run deep into one direction first and could return a
  long way round.
- **A set of airports already seen.** Without it, TIA sends you to VIE, VIE sends you back to TIA, and
  the search never ends. A `HashSet` answers "have I been here?" in O(1). An airport that was seen is
  never put into the queue again.

One thing is still missing: when the search arrives at `to`, you need the whole way, not only the
fact that there is one. A common trick is to note, for every airport, from which airport it was
reached first, and to walk these notes backwards from `to` at the end.

The search touches every airport and every flight at most once: O(airports + flights).

## See it

The control panel has a new section **Route finder**. Choose TIA and HEL: the panel shows
TIA → VIE → HEL, 2 flights. Now cancel flight AL310 (VIE to HEL) in the timetable and search again.
The route is gone, and you get your `404` message. Add a flight from IST to HEL and search once more.
There is a route again, through Istanbul.

## Check

```
./check 6.7
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Two steps that have nothing to do with each other. First turn the scheduled flights into the map of
neighbours. Then search the map, and forget about flights, Spring and the database while you do.
The search is a loop that runs as long as the queue is not empty. The lesson walks through it on
paper, and doing the TIA to HEL example by hand with a pencil, writing down the queue and the set
after every step, is the fastest way to understand it.

The tie-break needs no extra search. The order in which you put the neighbours of an airport into
the queue decides which of two equally short ways is found first.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Graphs and breadth-first search": the section "A graph in Java" builds the graph for the delivery
routes of the coffee shop, "Breadth-first search" has the loop on paper, "Which way was it?" has
the notes that give you the list of stops, and its last paragraph is about the order of
neighbours.

Things that commonly go wrong:

- The search never ends, or the check runs into its time limit. An airport is marked as seen too late:
  mark it at the moment it goes **into** the queue, not when it comes out.
- The alphabetical rule fails although the number of flights is right. The neighbours of an airport
  are visited in the order the flights happen to come from the database. Keep them in a collection
  that is sorted, or sort them once after the graph is built.
- Both directions were added to the map for one flight. Then HEL to TIA looks fine, but so does FCO
  to TIA, which must be `404`.
- An airport without any departing flight is not a key of the map, and looking up its neighbours gives
  nothing, which your loop must survive.
- Unknown airport and "no way" are both `404`, but an unknown code must be `404` even when the graph
  is never searched. Check both codes against the airports table first.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a record for the answer: from, to, flights, airports

route service, find(from, to):
  from or to missing, or both equal -> your "request breaks a rule" exception
  from or to not an airport of the table -> "not found"

  graph = empty map: code -> sorted collection of codes
  for each SCHEDULED flight (one question to the database):
      add its destination to the neighbours of its origin

  queue = [from]        seen = {from}        came from = empty map: code -> code
  while the queue is not empty:
      here = take the front of the queue
      if here is "to" -> stop the loop, a way was found
      for each neighbour of here, in alphabetical order:
          if it is not in seen:
              add it to seen
              note: came from[neighbour] = here
              put it at the back of the queue

  "to" was never reached -> "not found"

  walk backwards: start at "to", follow came from until you stand at "from", collecting the codes
  turn the collected codes around
  answer: from, to, number of codes minus 1, the codes

controller: GET /api/routes with two parameters that may be missing; call the service
```
</details>
