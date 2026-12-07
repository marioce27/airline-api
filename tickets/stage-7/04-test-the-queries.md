# Ticket 7.4: Test your queries

**Time:** about 2 hours · **Read first:** [Data slice tests](../../../course/part-07/07-data-slice-tests.md)

## Why

In ticket 7.2 the repositories were mocks. A mock answers whatever the test tells it to, so those
tests could never find a mistake in a query. And queries are where quiet mistakes live: a filter that
compares the wrong column, a sort that goes the wrong way, a second page that shows the first page
again. Nothing crashes. The timetable is simply wrong, and somebody misses a flight.

A query can only be tested against a database. Spring has a second slice for that: only the data
layer. The database is real (in memory, built by your own Flyway scripts) and the repository is real.
There is no web layer and there are no services. A test puts rows in, asks the repository, and looks
at what comes back.

Together with tickets 7.2 and 7.3 this gives the picture an interviewer wants to hear when they ask
"how would you test this application?": rules with mocks, the web layer in a slice, queries against a
database, and a few tests through everything.

The idea is the same as before: **a test is only worth something if it fails when the code is
wrong.** This time the check breaks the SQL.

## What to build

**A test class of your own** for your flight repository: the search with its filters, the pages of
the timetable, and the lookup of a flight by its number.

- It goes into `airline/src/test/java/airline/...`, in the package of the repository.
- It is a data slice test, as in the lesson. Each test puts its own rows in and asks the repository.

**Tell the check where to look.** Fill in the line of 7.4 in
`airline/tickets/stage-7/my-tests.properties`. With a name like this it would read:

```
7.4.tests=airline.repository.FlightRepositoryTest
```

Use your own name. There is no `code` line for this ticket.

**What your tests need at least:**

- a search by origin, one by destination, one by status
- a sorted result with several rows
- a page whose size is smaller than the number of rows
- a second page
- the total number of rows a paged query reports
- finding a flight by its number: one that exists, and one that does not

**The six flights of the timetable are already there.** Your migration scripts run before the tests,
so the test database contains AL101 to AL420 and the five airports. Either count them in ("six plus
my two") or use rows that stand apart from them, so that your expectation does not depend on them.

**What the check does, in this order:**

1. It looks at your test class. It must be a data slice test.
2. It counts your tests. There must be at least 6.
3. It runs your tests on your code as it is. All must pass.
4. It runs them against eight broken versions of the database layer. Your Java code stays as it is:
   the check rewrites the SQL on its way to the database.

| Broken version | What it does |
|---|---|
| 1 | the filter on origin keeps the wrong flights |
| 2 | the filter on destination keeps the wrong flights |
| 3 | the filter on status keeps the wrong flights |
| 4 | the sort order is turned around |
| 5 | a page returns one row too many |
| 6 | every page is the first page |
| 7 | the total count is one too high |
| 8 | looking up a flight by its number finds the wrong flights |

For each broken version two things must be true:

- **It is reached by some test.** The check can only break a query that one of your tests actually
  runs. If it says that no test ran a query of that kind, for example no query that filters on
  status, then a test for that query is missing. Write it.
- **At least one test fails.** If the query was run and all tests stayed green, a test asks the
  question but does not look closely enough at the answer.

## See it

Run your test class in IntelliJ with the green arrow. In the output you can find the SQL that
Hibernate sent for each test, the same statements you watched in stage 5.

Then break one query on purpose. For example, turn the sort order of the timetable around, or make
the search compare the origin with the wrong value. Run your tests, watch one go red, undo.

If you turned the sort around and everything stayed green, look at how many rows your sorting test
has.

## Check

```
./check 7.4
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Every test here has the same three steps: put rows in, ask the repository, compare. The skill is in
choosing the rows. They must be chosen so that a wrong query gives a **different** answer than a
right one.

For a filter that means: at least one row that must be found and at least one that must not. If every
row in the table matches, a filter that keeps everything looks correct. For a sort it means: several
rows, saved in an order that is not the sorted order. For paging it means: more rows than fit on one
page, and a look at the page after the first.

Each test runs in a transaction that is rolled back at the end, so the rows of one test are gone
before the next starts. The six seeded flights stay.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Data slice tests" builds such a test class for the order repository of the coffee shop: starting
the slice, saving rows, asking the repository, and what happens to the rows after each test.

Things that commonly go wrong:

- Forgetting the six timetable flights when counting. A search for flights from TIA finds your row
  **and** the seeded ones. The message then says "expected 1 but was 4".
- A test of a sorted result with one row. One row is in every order at once, so broken version 4
  cannot be noticed. The same holds for rows that were saved in the sorted order already and are
  compared without looking at the order.
- Only ever asking for the first page. Broken version 6 answers every page with the first one, and
  only a test that asks for a later page and looks at **which** flights are on it can tell.
- Checking a page's rows but never its total, or the total but never the size of the page. Broken
  versions 5 and 7 each change only one of the two.
- A new flight is refused by the database when the test saves it. The table has rules (ticket 5.4):
  the airports must exist, the flight number must be free, no required column may be empty.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
one test class, in the package of the repository, marked as a data slice
  the flight repository: handed in by Spring

a small helper of your own that builds a valid flight from the few values a test cares about

a filter, in words:
  given   two flights saved by this test: one from HEL, one from IST
  when    the search is asked for flights from HEL
  then    the result contains my HEL flight
          and does not contain my IST flight
  (the same for destination and for status)

the sort, in words:
  given   three flights saved with departure times in mixed order
  when    the sorted query is asked
  then    my three flights appear in the order of their departure times

pages, in words:
  given   the six seeded flights plus two of mine: eight rows
  when    page 0 with size 3 is asked     then   it has exactly 3 rows, and the total says 8
  when    page 1 with size 3 is asked     then   it has the 4th, 5th and 6th flight of the sorted order,
                                                 none of them from page 0

by number, in words:
  given   a flight saved with a number of my own
  when    that number is looked up          then   exactly my flight comes back
  when    a number nobody has is looked up  then   nothing comes back
```
</details>
