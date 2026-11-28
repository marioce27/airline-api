# Ticket 1.1: The API says it is running

**Time:** about 10 minutes · **Read first:** [HTTP requests and responses](../../../course/part-01/01-http-requests-and-responses.md), [Your first controller](../../../course/part-01/02-first-controller.md)

## Why

Every backend has a tiny endpoint that only answers "yes, I am up". Monitoring tools call it every
few seconds. It is also the first thing a new developer adds, to prove the project runs on their machine.
That is you today.

## What to build

| Request | Response |
|---|---|
| `GET /api/status` | `200 OK`, plain text `Airline API is running` |

Create a new class for this in the `airline` package (`airline/src/main/java/airline/`). You choose its name.
Any path that has no endpoint, for example `GET /api/nothing-here`, must still return `404 Not Found`.

## Example

```
GET /api/status
```

```
200 OK
Content-Type: text/plain;charset=UTF-8

Airline API is running
```

## See it

1. Run `AirlineApplication` in IntelliJ (green arrow next to `main`).
2. Open <http://localhost:8080>. This is the airline control panel. The **API status** light at the
   top is red now. When your endpoint works it turns green.
3. Open <http://localhost:8080/api/status> to see the raw response.

After every code change, stop the application (red square) and run it again.

## Check

```
./check 1.1
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Spring ignores a plain class. A class only receives requests when it is marked as a controller, and a
method only answers a request when it is marked with the HTTP method and the path it handles.
</details>

<details>
<summary>Hint 2: where to look</summary>

The worked example in "Your first controller" does exactly this for a coffee shop: one marker on the
class, one on the method, and the method returns text.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a class, marked as a REST controller
  a public method, marked as answering GET on /api/status
    return the message text
```
</details>
