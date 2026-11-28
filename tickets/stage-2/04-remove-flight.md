# Ticket 2.4: Remove a flight

**Time:** about 20 minutes · **Read first:** [DELETE and idempotency](../../../course/part-02/06-delete-and-idempotency.md)

## Why

A planner added a flight by mistake. It never should have existed, so cancelling it is wrong: it must
disappear. Removing data is the one operation that cannot be undone, which is why its rules are worth
knowing exactly.

## What to build

| Request | Response |
|---|---|
| `DELETE /api/flights/{id}`, flight exists | `204 No Content`, with an empty body |
| `DELETE /api/flights/{id}`, no flight has that id | `404 Not Found` |

Rules:

- After a successful DELETE the flight is gone everywhere: `GET /api/flights/{id}` gives 404, and it
  is no longer in the list or on any departures board.
- Deleting the same flight a second time gives `404`, because by then it does not exist.
- The id of a removed flight is **never given out again**. If your counter from ticket 2.1 only goes
  up, you already have this. If it does not, fix it now.

## Example

```
DELETE /api/flights/7
```

```
204 No Content
```

```
DELETE /api/flights/7   (again)
```

```
404 Not Found
```

## Interview note

"Is DELETE idempotent?" is asked a lot. The lesson explains why the answer is yes even though the
second call returns a different status code. Be able to say it in two sentences.

## See it

Restart and open <http://localhost:8080>. Add a flight with the form, click it in the table, and press
**Remove flight** in the **Flight details** card. Press it again and the panel shows your `404`.

## Check

```
./check 2.4
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Find, then remove. The only new parts are the HTTP method and a response that has a status but no body.
</details>

<details>
<summary>Hint 2: where to look</summary>

"DELETE and idempotency" removes a drink from the menu and answers 204. A map can remove an entry by
its key, and tells you whether there was one.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
a method answering DELETE on /api/flights/{id}
  if no flight has that id: stop with "not found"
  remove the flight with that id
  answer "no content"
```
</details>
