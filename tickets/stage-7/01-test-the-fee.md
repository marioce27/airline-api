# Ticket 7.1: Test the luggage fee

**Time:** about 90 minutes · **Read first:** [Your first test](../../../course/part-07/01-your-first-test.md), [Edge cases](../../../course/part-07/02-edge-cases.md), [Tests that can fail](../../../course/part-07/03-tests-that-can-fail.md)

## Why

For six stages the course's tests checked your code. This stage turns that around. **You write the
tests, and the check grades your tests.**

How do you grade a test? Not by counting lines. A test that is green tells you nothing by itself: a
test that checks nothing is green too. So the check does what a suspicious colleague would do. It
breaks your code on purpose, in one small place, and runs your tests. If a test goes red, good: your
tests noticed. If everything stays green, your tests would also stay green on the day somebody breaks
that line for real. Then it repairs the code and breaks the next place.

That is the idea of the whole stage: **a test is only worth something if it fails when the code is
wrong.**

At work nobody hands you tests. You write them with your code, and a pull request without tests is
sent back. "How do you test your code? What is a unit test? What makes a test good?" are asked in
every junior interview, and "I wrote these myself, and here is how I know they catch bugs" is a
strong answer.

You start with the smallest piece: the calculation of the luggage fee from ticket 6.4. It is numbers
in, a number out. No Spring, no database, no web. Ticket 6.4 promised you would test "this very
calculation". Here it is.

## What to build

**A test class of your own** for the method that calculates the fee of a piece of luggage.

- **Where it goes.** Your tests live in `airline/src/test/java/airline/...`, in the same package as
  the class they test. A test of a class in `airline.service` goes into
  `airline/src/test/java/airline/service/`. Because it shares the package, it can call methods that
  are not public. The folder `src/test/java/tickets` stays the course's. Do not put your tests there.
- **Plain tests.** The test creates the object itself with `new`, gives it the settings it needs, and
  calls the method. No Spring starts, no database is opened, nothing is replaced by a stand-in.
- **If the calculation cannot be called that way** because it is woven into code that reads the
  database, make it callable first: a method that takes numbers and gives back the fee. Code that is
  hard to test is telling you something. Run `./check 6.4` afterwards to see that nothing broke.

**Tell the check where to look.** Open `airline/tickets/stage-7/my-tests.properties` and fill in the
two lines of 7.1. With names like these it would read:

```
7.1.tests=airline.service.LuggageFeeTest
7.1.code=airline.service.LuggageService#feeFor
```

Use your own names. `tests` is the full name of your test class, package included. `code` is the
class under test, a `#`, and the name of the method that calculates the fee.

**What good tests cover.** One test case or more for each of these:

- a piece that stays inside the free allowance
- a piece that takes the booking to exactly the allowance
- a piece that takes it one kilo above
- a piece that crosses the allowance by itself: partly free, partly paid
- a piece when the allowance is already used up
- other settings: another allowance, another fee per kilo

The tables in ticket 6.4 are a ready source of numbers you already trust.

**What the check does, in this order:**

1. It looks at your test class. It must not use any Spring test support.
2. It counts your test cases. There must be at least 6. Each row of a parameterized test counts as one.
3. It runs your tests on your code as it is. All must pass.
4. Mutation testing. A tool called PIT changes the method you named in small ways, one at a time. For
   example a `-` becomes a `+`, a result becomes 0, or a call is removed. Each changed version is
   called a mutant. After every change PIT runs your tests. Every mutant must make at least one test
   fail.

A mutant that no test notices **survives**. The check lists each survivor with the line it sits on and
what was changed.

**How to read a survivor.** Open your class at that line and make the same change in your head. Then
ask: which input would give a different result now? That input is the test you are missing. A survivor
is never a reason to change the method. It is a question your tests have not asked yet.

## See it

There is nothing new in the control panel for this ticket. What you see is in IntelliJ.

Open your test class and press the green arrow next to its name. The window at the bottom lists every
test case with a green tick. This is your own safety net, for the first time.

Now do the experiment the check does, by hand:

1. Open the fee calculation and break it on purpose. For example, change the comparison with the
   allowance so that the kilo at the border is treated the other way.
2. Run your tests again. At least one must turn red, and its message should tell you what was expected
   and what came out.
3. Undo the change. Run again. Green.

If nothing went red in step 2, you have found a hole in your tests before the check did. That small
experiment is the idea of this stage.

To run the class without IntelliJ, inside `airline`:

```
./mvnw test -Dtest=LuggageFeeTest
```

(with the name of your class).

## Check

```
./check 7.1
```

It takes about a minute, because PIT runs your tests many times.

## Hints

<details>
<summary>Hint 1: the concept</summary>

A test has three parts: set the scene, do one thing, compare the result with what you expect. For a
calculation the scene is small: the two settings and how many kilos the booking has already checked
in. The one thing is the call. The comparison is one number.

Do not pick inputs at random. A rule with a limit has three interesting places: just below the limit,
exactly on it, just above it. Far away from the limit the code is rarely wrong. Mutation testing
agrees with this: most of its small changes only matter at the limit, so a test far from the limit
cannot notice them.

Many cases with the same shape and different numbers are a table. The lessons show how one test
method can run once for every row of a table.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Your first test" builds a plain test for a price calculation of the coffee shop, from the empty file
to the green tick. "Edge cases" shows how to find the borders of a rule and how to write many cases
as rows. "Tests that can fail" explains mutants and survivors.

Things that commonly go wrong:

- The check cannot find your test class. The name in `my-tests.properties` lacks the package: it must
  be the full name, as in the example above, and the file must be saved.
- A test compares two decimal numbers with the wrong kind of equality, and fails although both sides
  are the same amount of money. "Your first test" says which comparison to use for money.
- A survivor at the comparison with the allowance. No test of yours stands exactly on the border.
  Being near it is not enough: one case must reach the allowance exactly, and one must be one kilo
  above.
- A survivor in the arithmetic that only shows with other settings. If every test uses 23 kilos and 8
  euros, a mutant that happens to give the same result for those two numbers lives on.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
one test class, in the test folder, in the package of the class it tests

before the cases: create the object under test by hand,
                  with settings you choose (free kilos, price per extra kilo)

one case, in words:
  given   the booking has already checked in 20 kilos, 23 are free, a kilo costs 8
  when    the fee of a piece of 10 kilos is calculated
  then    the fee is the price of 7 kilos

the same three lines for every entry of the checklist:
  inside the allowance / exactly at it / one kilo above /
  crossing it in one piece / allowance already used up

cases that differ only in numbers: one test method, one row of numbers per case
  (kilos before, kilos of the piece, expected fee)

one more group: the object created with other settings, and two or three cases for it
```
</details>
