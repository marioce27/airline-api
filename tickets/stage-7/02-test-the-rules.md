# Ticket 7.2: Test the booking rules without a database

**Time:** about 2.5 hours · **Read first:** [Mocks](../../../course/part-07/04-mocks.md), [Testing rules and what was saved](../../../course/part-07/05-testing-rules-and-what-was-saved.md), [Tests that can fail](../../../course/part-07/03-tests-that-can-fail.md)

## Why

The fee was easy to test: numbers in, a number out. Your booking rules are not like that. "Is the
flight full?" is a question to the database, and the result of booking is not only an answer, it is a
row that gets saved.

You could start the whole application with a database for every test. The course's tests do that, and
you have seen how long `./check 6` takes. At work the rules of a service are tested another way: the
service is real, and everything it talks to is replaced by a stand-in that the test controls. Such a
stand-in is called a **mock**. The test tells it "when you are asked for flight 7, answer with this
cancelled flight", and then looks at what the service does. Hundreds of such tests run in a second.

"What is a mock? What is the difference between a unit test and an integration test? Why do you
inject dependencies through the constructor?" Here the last question finally pays off: because your
services receive their repositories through the constructor (stage 3), a test can hand them
stand-ins.

The idea of the stage stays the same: **a test is only worth something if it fails when the code is
wrong.** The check breaks your booking rules, one small change at a time, and your tests must notice.

## What to build

**A test class of your own** for two methods of your booking service: the one that books and the one
that cancels.

- It goes into `airline/src/test/java/airline/...`, in the package of the service.
- The test creates the service itself with `new` and gives it mocks for the repositories (and for
  anything else its constructor asks for).
- No Spring starts and no database is opened.

**Tell the check where to look.** Fill in the two lines of 7.2 in
`airline/tickets/stage-7/my-tests.properties`. With names like these it would read:

```
7.2.tests=airline.service.BookingServiceTest
7.2.code=airline.service.BookingService#book,cancel
```

Use your own names. After the `#` come at least two method names, separated by a comma: the booking
method and the cancelling method.

**What good tests cover.** A checklist, one test case or more for each line:

- [ ] a booking that works: the answer has the right status, **and** the booking was saved with it
- [ ] the flight does not exist
- [ ] the passenger does not exist
- [ ] the flight is cancelled
- [ ] the passenger already has a booking on this flight
- [ ] the flight is full and no standby was asked for
- [ ] the flight is full and standby was asked for
- [ ] cancelling: the status changes, and the change is saved
- [ ] cancelling a booking that is already cancelled
- [ ] cancelling a booking that does not exist
- [ ] cancelling a confirmed booking lets the first of the standby list move up

For a refused request, a good test checks two things: the right kind of error came out, and nothing
was saved.

**What the check does, in this order:**

1. It looks at your test class. It must not use any Spring test support.
2. It counts your test cases. There must be at least 8.
3. It runs your tests on your code as it is. All must pass.
4. Mutation testing with PIT on the methods you named, as in ticket 7.1.

Two rules decide step 4:

- **The 80 percent rule.** At least 80 percent of the mutants must be killed, which means: made at
  least one test fail. In ticket 7.1 it was every one. A service method has more places where a small
  change is hard to notice, so here a few survivors are allowed. The check still lists them all.
- **No line left unrun.** Every line of the named methods must be run by at least one test. A line
  that no test ever reaches cannot be checked by anybody. If the check names such a line, read it and
  ask: which situation leads here? That situation is on the checklist above and has no test yet.

The typical survivors of this ticket are "negated conditional" on a rule nobody tested from both
sides, and "removed call to ..." on a step whose effect no test looks at: a status that was set, a
standby passenger who should have moved up. They live when a test looks only at what the method gives
back and never asks what was changed or saved.

## See it

Run your test class in IntelliJ with the green arrow. Look at the time next to each test: a few
milliseconds. No application started. Compare that with a ticket test of stage 6.

Then break one rule on purpose. For example, turn the "flight is full" question around, or remove the
line that refuses a cancelled flight. Run your tests. One must go red, and its name should tell you
which rule broke. Undo, run again, green.

Good test names make this pleasant. When the red line reads like a sentence about the airline, you
know what is broken before you open the code.

## Check

```
./check 7.2
```

It takes about a minute, because PIT runs your tests many times.

## Hints

<details>
<summary>Hint 1: the concept</summary>

A mock does nothing by itself. Asked anything, it gives back "nothing": no object, an empty answer, 0
or false. Each test therefore starts by scripting the scene: for this id, answer with this flight;
for the counting question, answer 2. Only what this one test needs.

Then come two kinds of looking. First, what did the method give back, or which error did it throw?
Second, what did the service **do** to its repositories? Was save called? With what: a booking of
which status, for which flight? Was it never called? The second kind is new, and it is the one this
ticket is about. A booking service that answers "confirmed" and forgets to save has sold nothing.

One test, one situation. The checklist has eleven lines, so expect about eleven tests, most of them
short.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Mocks" creates stand-ins for the repositories of the coffee shop's order service and scripts their
answers. "Testing rules and what was saved" tests a rule that refuses, and shows how to ask a mock
afterwards what it was called with. "Tests that can fail" explains the survivors.

Things that commonly go wrong:

- A test checks the answer but not what was changed or saved. Then a "removed call to ..." mutant
  survives, for cancelling and for the standby passenger who moves up.
- A test scripts answers on a mock that the service then never asks for, because the method stopped
  earlier. Mockito complains about the unused script and fails the test. Script only what this
  situation reaches.
- Scripting a different question than the service asks. If your service finds the flight with the
  locking method of ticket 6.2, the mock must be scripted for that method. Scripted for another one,
  it answers "nothing" and every test ends in "flight not found".
- Starting Spring "to get the service". The check refuses the class in step 1. The service is an
  ordinary object: create it by hand.
- An entity in a test has no id, because in real life the database chooses it, and the service then
  trips over the missing number. "Mocks" shows the ways out.
- A line left unrun in the middle of the booking method. One of the refusals has no test. Compare the
  checklist with your test names.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
one test class, in the package of the booking service

before each test:
  a fresh mock for everything the constructor of the service asks for
  the service, created by hand with these mocks

a booking that works, in words:
  given   the flight question answers with a scheduled flight of 2 seats
          the passenger question answers with a passenger
          "does this passenger have a booking here?" answers no
          "how many confirmed bookings?" answers 1
          saving answers with what it was given
  when    this passenger books this flight
  then    the answer says CONFIRMED
          and save was called once, with a CONFIRMED booking of this flight and this passenger

a refusal, in words:
  given   the same scene, but the count answers 2
  when    the passenger books without standby
  then    your "conflict" error comes out
          and save was never called

the standby move, in words:
  given   a confirmed booking, and a standby list whose first entry is another booking
  when    the confirmed booking is cancelled
  then    the cancelled booking was saved as CANCELLED
          and the first of the list was saved as CONFIRMED

the same pattern for every line of the checklist: change one answer of the scene, expect one outcome
```
</details>
