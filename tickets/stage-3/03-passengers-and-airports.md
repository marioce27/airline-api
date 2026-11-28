# Ticket 3.3: The same for passengers and airports

**Time:** about 60 minutes · **Read first:** [One instance, shared by everyone](../../../course/part-03/05-one-instance-shared-by-everyone.md)

## Why

A code base where flights are layered and passengers are not is harder to work in than one that is
consistently messy, because nobody knows where to look. Teams apply a structure to everything.

It is also repetition on purpose. You did this once with guidance. Doing it twice more without guidance
is what moves it from "I followed the steps" to "I know how to do this".

## What to build

Give passengers and airports the same three layers as flights.

Rules the check enforces for **every** endpoint under `/api/passengers` and `/api/airports`
(and still for `/api/flights`):

- The controller receives a service through its constructor, uses constructor injection only, keeps no
  data, and does not use a repository directly.
- A service behind the endpoint asks for storage as an interface, implemented by a class marked as a
  repository. The service keeps no data.
- **No class in the application has a static field that can change.** Constants are fine
  (`static final` numbers, texts, read-only lists). Maps, lists and counters that change belong in
  the fields of a repository object.
- Everything from stages 1 and 2 still behaves the same.

The departures board needs airports and flights. A service may use more than one repository, and a
service may use another service. Choose one and be able to say why.

## Data structure note

Now is a good moment to look at the map and the counter in each repository and decide whether they are
safe when two requests arrive together. The lesson tells you what to use.

## See it

Restart and open <http://localhost:8080>. **How your code is wired** now shows three controllers,
each pointing at a service, each service pointing at storage. If any arrow goes from a controller
straight to storage, the check will tell you which one.

## Check

```
./check 3.3
```

Then everything so far:

```
./check 1
./check 2
./check 3
```

## Hints

<details>
<summary>Hint 1: the one hint</summary>

Do passengers first, start to finish, and run `./check 2` before you touch airports. For each
resource the order that hurts least is: interface → repository class implements it → service that
takes the interface → controller that takes the service.
</details>
