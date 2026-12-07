# Ticket 7.3: Test the flight endpoints

**Time:** about 2 hours · **Read first:** [Web slice tests](../../../course/part-07/06-web-slice-tests.md)

## Why

Your services are tested. But a customer of your API never sees a service. They see a status code, a
header and some JSON, and that is a layer with bugs of its own. The service says "not found" and the
answer is `200` with an empty body. A field is renamed in Java, and every app that reads
`flightNumber` breaks, while all service tests stay green.

The promise your API makes to the outside is called its **contract**: addresses, status codes,
headers, field names, the error format. Teams that build the website or the mobile app rely on it,
and they cannot see your code. A test of the contract is what stops a harmless-looking change from
breaking them.

For this, Spring can start a **slice** of the application: only the web layer. The controller is
real. So are the JSON conversion, the validation of request bodies and your error handler. The
service behind the controller is a mock, so no database is needed and the test decides what "the
service" says. "What does a web slice test load, and what not?" is a common interview question
about Spring testing.

And once more: **a test is only worth something if it fails when the code is wrong.** This time the
check does not change single lines. It runs your tests against eight broken versions of the API.

## What to build

**A test class of your own** for the controller that answers `/api/flights`.

- It goes into `airline/src/test/java/airline/...`, in the package of the controller.
- It is a web slice test for that controller, as in the lesson. The service is replaced by a mock.
  Requests are sent to the slice the way the lesson shows. No database, no real service.

**Tell the check where to look.** Fill in the line of 7.3 in
`airline/tickets/stage-7/my-tests.properties`. With a name like this it would read:

```
7.3.tests=airline.controller.FlightControllerTest
```

Use your own name. There is no `code` line for this ticket.

**What your tests need at least:**

| Request | What to check |
|---|---|
| `GET` one flight that exists | the status and the fields of the body, by name and value |
| `GET` one flight that does not exist | `404`, and the content type of the error |
| `POST` a valid flight | `201`, the `Location` header, the body |
| `POST` a body that breaks a rule | `400` |
| `POST` a flight whose number is taken | `409` |
| `DELETE` a flight | `204` |

**What the check does, in this order:**

1. It looks at your test class. It must be a web slice test.
2. It counts your tests. There must be at least 8.
3. It runs your tests on your code as it is. All must pass.
4. It runs them against eight broken versions of the API. For each one, at least one test must fail.

| Broken version | What it does |
|---|---|
| 1 | a flight that does not exist is answered `200` instead of `404` |
| 2 | a created flight is answered `200` instead of `201` |
| 3 | the `Location` header of a created flight is missing |
| 4 | a body that breaks a rule is answered `200` instead of `400` |
| 5 | a conflict is answered `400` instead of `409` |
| 6 | a removed flight is answered `200` instead of `204` |
| 7 | the JSON field `flightNumber` is called `number` |
| 8 | an error is sent as `application/json` instead of `application/problem+json` |

The check names every broken version that no test noticed. Each name tells you directly which
assertion is missing: if version 3 slips through, no test of yours looks at the `Location` header.

## See it

Run your test class in IntelliJ with the green arrow. It takes a little longer than the tests of
ticket 7.2, because a small piece of Spring starts, and far less than a ticket test of the course.

Then break one endpoint on purpose. For example, make the controller answer `200` where it answers
`201`, or rename one field of the flight's JSON. Run your tests, watch one go red, read its message,
undo.

Compare with the control panel: after the renamed field, the timetable there would show empty cells.
Your test just told you the same thing in a second, without a browser.

## Check

```
./check 7.3
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

In a slice test you play both sides of the controller. Behind it, you script the mock service: "asked
for flight 7, answer with this flight" or "asked for flight 99, throw your not-found exception". In
front of it, you send an HTTP request and look at everything that comes back: status, headers, body.

What you test is the translation. A flight object becomes JSON with certain field names. An exception
becomes a status and a problem body. A created object becomes `201` with a `Location`. The rules of
the airline are not tested here. They live in the service, and the service is not there.

Every row of the table of broken versions is one sentence of your API's contract. Read each row and
ask: which of my tests would notice?
</details>

<details>
<summary>Hint 2: where to look</summary>

"Web slice tests" builds such a test class for the menu endpoints of the coffee shop: starting the
slice, replacing the service, sending requests and checking status, headers and JSON fields.

Things that commonly go wrong:

- Forgetting to tell the mock what to answer. The controller then gets nothing back, and the test
  shows an empty body, a `404` or a `500` that has nothing to do with your controller.
- Expecting the real rules of the service. "Flight number taken" and "unknown airport" are decided in
  the service, and the service is a mock: it refuses only when the test tells it to throw. Rules
  written on the request body itself are different. Those are checked by the web layer, and they work
  in the slice without any script.
- Leaving the errors out. Your error handler is part of the slice, so the error format can and should
  be tested: the status, the content type, the fields of the problem body. Broken versions 5 and 8
  are caught only there.
- The slice does not start, and the message says something your controller needs is missing. Every
  object the controller's constructor asks for must be there, not only the flight service. A settings
  record is not part of a web slice by itself; "Web slice tests" shows what to do under "When the slice
  does not start".
- Checking only the status of a `GET`. Broken version 7 changes a field name and leaves the status
  alone.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
one test class, in the package of the controller, marked as a web slice for that one controller
  the tool that sends requests: handed in by Spring
  the service (and whatever else the controller needs): replaced by mocks

one flight that exists, in words:
  given   the service answers the question for flight 7 with a flight AL777 from TIA to VIE
  when    GET /api/flights/7 is sent
  then    the status is 200
          and the JSON has flightNumber "AL777", origin "TIA", destination "VIE"

one that does not, in words:
  given   the service throws your "not found" exception for flight 99
  when    GET /api/flights/99 is sent
  then    the status is 404
          and the content type is the one of problem details

creating, in words:
  given   the service answers "create" with a flight that has id 12
  when    POST /api/flights is sent with a valid JSON body
  then    the status is 201, the Location header ends with /api/flights/12,
          and the body has the id and the fields

the others follow the same three lines:
  POST with a body that breaks a field rule (no script needed)  -> 400
  POST when the service throws your "number taken" exception    -> 409
  DELETE of a flight                                             -> 204
```
</details>
