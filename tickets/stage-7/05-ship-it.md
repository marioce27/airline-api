# Ticket 7.5: Ship it

**Time:** about 3 hours · **Read first:** [Documenting the API](../../../course/part-07/08-documenting-the-api.md), [README and CI](../../../course/part-07/09-readme-and-ci.md)

## Why

The airline works, and you have tests that prove it. One thing is missing: nobody but you can tell.

A hiring manager who opens your GitHub repository gives it about two minutes. They do not clone it
and they do not read your services. They read the README, look for a green tick, and perhaps click
one link. Today the README says "This file is a placeholder", there is no tick, and the only way to
learn what your API offers is to read the controllers.

Three things change that, and all three are everyday work in a backend team:

- **API documentation** that is generated from the code and can be tried in the browser. Teams that
  use your API read this page, not your Java.
- **A README** that says what the project is and how to run it.
- **Continuous integration (CI):** a machine that runs every test after every push. In stage 7 you
  learned that a test is only worth something if it fails when the code is wrong. CI adds the second
  half: it is only worth something if it is **run**. A test that nobody runs protects nobody.

"Have you used CI? How do you document an API? Tell me about a project you built." After this ticket
you answer all three with a link.

## What to build

Four parts. Do them in this order.

### Part 1: API documentation

The library that does the work, springdoc, is already in `airline/pom.xml`. Start the application
and two new addresses answer without any code of yours:

| Request | Response |
|---|---|
| `GET /v3/api-docs` | the OpenAPI description of your API: every address, parameter and response as JSON |
| `GET /swagger-ui/index.html` | the same as a web page, with a button to try each request |

What you add:

- a **title** for the API that contains the word "Airline"
- a **description** and a **version** of your own, not the defaults the library fills in
- a **one-line summary** for at least 12 operations (an operation is one method on one address, for
  example `GET /api/flights/{id}`)

The lesson shows where these go.

### Part 2: The README

Rewrite `airline/README.md`. It is still the placeholder from stage 1. It must contain:

- what the project is
- the technologies it uses
- how to run it: `./mvnw spring-boot:run`
- where the API documentation is: `/swagger-ui/index.html`
- an overview of the endpoints
- how to run the tests
- an honest sentence on what you learned, or on what comes next

It has at least 300 words. The check looks for:

- the placeholder sentence is gone
- the words Spring Boot, JPA (or Hibernate) and Flyway
- the run command `./mvnw spring-boot:run`
- the address `/swagger-ui/index.html`
- at least five different `/api/...` addresses

The check cannot judge whether it reads well. That part is yours. Some advice:

- **Write for a hiring manager with two minutes.** The first three lines say what it is and what it
  is built with. How to run it comes early. Nobody scrolls for it.
- **Show, do not praise.** "Bookings are refused when the flight is full, also when twelve requests
  arrive at the same moment" says more than "robust and scalable".
- **Be honest about what it is:** a learning project, built ticket by ticket. That is no weakness. It
  is exactly what a junior position asks for.
- **Say whose tests are whose.** The ticket tests in `src/test/java/tickets` came with the course.
  The tests in `src/test/java/airline` are your own. Saying so is a strength, not a weakness: it
  shows you know the difference, and it points the reader to the part that is entirely yours.
- The README is public. No real email address, no paths of your own computer.

### Part 3: Continuous integration

Create a GitHub Actions workflow in the file

```
airline/.github/workflows/ci.yml
```

It goes there, and not into the course folder, because the `airline` folder is the root of your
GitHub repository. GitHub looks for workflows only in `.github/workflows` at the root.

The workflow must

- run on every push,
- set up Java 25,
- run `./mvnw verify` (or `./mvnw test`).

The lesson explains the parts of such a file for the coffee shop.

### Part 4: Push, and look

This part is not checked by the course. You check it with your own eyes. From inside `airline`:

```
git add .
git commit -m "Stage 7: my own tests, API documentation, README and CI"
git push
```

Then open your repository on GitHub and go to the **Actions** tab. A run with your commit message has
started. It executes every test of the project, the course's ticket tests included, on a fresh Linux
machine, so it takes several minutes. Do not worry while the yellow dot turns.

When it ends, there is a green tick next to your commit on the front page of the repository. If there
is a red cross, click it: the log shows which step failed, the same way the output of `./check` does.

## See it

Start the application and open <http://localhost:8080/swagger-ui/index.html>. Your title stands at
the top, and every endpoint of six stages is listed with your summaries. Find one, for example
`GET /api/flights/{id}`, press **Try it out**, enter an id and press **Execute**. The page sends the
request to your running application and shows the answer. The control panel has a link to this page.

Then open your repository on GitHub in a private browser window, the way a stranger sees it. Read
the README from the top. Is it clear within two minutes what this is and how to run it?

## Check

```
./check 7.5
```

Then the whole stage and your overview:

```
./check 7
./progress
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

The documentation is not a text you write next to the code. The library reads your controllers at
start-up, the same way Spring does, and describes what it finds: addresses, parameters, the fields of
your request and response types. That is why it cannot go out of date. Your part is the little that
no library can know: what the API is called, and what each operation is **for**, in one line.

The README is the opposite: all of it is written by you, for a reader who knows nothing.

The CI file is a recipe for a computer that has never seen your project: fetch the code, install
Java, run one command. Everything your laptop has "anyway" must be written down.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Documenting the API" shows the generated description of the coffee shop, where the title,
description and version are set, and how one operation gets its summary. "README and CI" takes a
README apart section by section and explains a workflow file step by step.

Things that commonly go wrong:

- The workflow file is in the wrong folder: in the course folder above `airline`, or in a folder
  whose name is not exactly `.github/workflows`. GitHub then shows no run at all, and no error
  either.
- The Maven wrapper is not executable on GitHub's Linux machines, and the run fails at once with
  "permission denied". Windows does not know this kind of permission, so it never showed on your
  laptop. "README and CI" has the fix.
- A README that lists features but not how to run the project. The run command is one of the things
  the check looks for, and the first thing a curious reader needs.
- Fewer than 12 summaries. An operation is counted per method and address, so a controller with five
  methods has five operations. `/v3/api-docs` shows what the library found: search it for the word
  "summary".
- The title is still the library's default. Reload `/v3/api-docs` after a restart and read its first
  lines.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
documentation:
  one place in your configuration that describes the API as a whole:
      title (with "Airline" in it), description, version
  on at least 12 controller methods: one line that says what the operation does
  start, open /v3/api-docs, see your words in it

README, from top to bottom:
  title and two or three sentences: what it is, for whom, built with what
  technologies (Java 25, Spring Boot, JPA, Flyway, H2, ...)
  how to run it: the command, then the addresses to open (control panel, Swagger page)
  the endpoints: a table of the most important /api/... addresses and what they do
  tests: how to run them; which are the course's and which are yours; what yours cover
  what I learned / what comes next: a few honest sentences

workflow, in words:
  name of the workflow
  when: on every push
  one job on a Linux machine:
      fetch the code of the repository
      install Java 25
      make sure the wrapper may be run
      run the wrapper with "verify"

then: add, commit, push; open the Actions tab; wait for the tick
```
</details>

## You are done

When `./check 7` is green, every stage of the course has passed. You started with one class and a
"hello". You now have an airline with a timetable, passengers, bookings that cannot be oversold,
luggage fees, reports, a database with migrations, your own tests, documentation and CI, in a public
repository with your name on every commit.

What now:

- [What next](../../../course/what-next.md) has suggestions for the weeks after the course and for
  talking about this project in an interview.
- The optional [ticket 6.7](../stage-6/07-routes.md), the route finder, is still there if you skipped
  it. It is the kind of problem a coding interview puts on the whiteboard.
- A possible next step of your own: run the airline on a real PostgreSQL with Docker Compose in place
  of H2. The course does not cover or check this. Docker was not available on the machine the course
  was built on, so nothing about it could be verified. You would be on your own with the
  documentation, which is how most things are learned at work.
