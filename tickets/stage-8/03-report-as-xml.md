# Ticket 8.3: The sales report as XML

**Time:** about one evening · **Read first:** [XML and JAXB](../../../course/part-08/03-xml-and-jaxb.md)

## Why

Your API speaks JSON. Many systems in banks, insurance and government speak XML, because it was there
first and because a schema can describe exactly what a document must look like. A client like that
wants your sales report too.

You will not build a second address for it. HTTP has an answer: the client says in the `Accept` header
what it can read, and the same address replies in that format. This is called content negotiation.

## What to build

| Request | Response |
|---|---|
| `GET /api/reports/sales` with `Accept: application/xml` | `200`, `Content-Type: application/xml`, the report below |
| the same with `Accept: application/json`, with `*/*`, or without the header | the JSON array, exactly as before |

The XML:

```xml
<salesReport>
    <flight>
        <flightId>4</flightId>
        <flightNumber>AL310</flightNumber>
        <totalSeats>150</totalSeats>
        <confirmedBookings>3</confirmedBookings>
        <standbyBookings>0</standbyBookings>
        <ticketRevenueEur>299.50</ticketRevenueEur>
        <luggageFeesEur>56.00</luggageFeesEur>
        <loadFactorPercent>2</loadFactorPercent>
    </flight>
    <!-- one flight element per flight -->
</salesReport>
```

Rules the check relies on:

- The element names are exactly these. The order of the elements inside a `flight` is up to you.
- The same flights with the same numbers in the same order as in the JSON report.
- The report is calculated once, by the service you have. Only its shape differs.

The library (JAXB) is in `pom.xml`. Reload the Maven project in IntelliJ.

## See it

In the control panel, **Sales report** has a second button, **As XML**. If you open
<http://localhost:8080/api/reports/sales> directly in the browser you will now see XML: browsers list
XML among the things they like to get.

## Check

```
./check 8.3
```

Then `./check 6.6`, to see that the JSON report did not change.

## Hints

<details>
<summary>Hint 1: the concept</summary>

Two methods can answer the same address, if each one says which format it produces. Spring picks by the
`Accept` header. The XML method gives back an object whose class describes the document: what the root
is called, and what each entry is called.
</details>

<details>
<summary>Hint 2: where to look</summary>

"XML and JAXB" shows the annotations and the word that tells Spring what a method produces.

Things that commonly go wrong:

- Your report entry is a record. JAXB cannot write records, so you need small ordinary classes next to
  it, filled from the records.
- A `500` without any explanation usually means JAXB does not like the class: no empty constructor, or
  a field and its getter both want to become the same element.
- Returning a plain list. A document needs exactly one root, so the list goes inside an object.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
class for one flight:   the eight values, an empty constructor, a way to fill it from a report entry
class for the document: root name "salesReport", holds a list whose entries are called "flight"

controller, same address as the JSON report:
  a second method that produces XML
  asks the same service, wraps the result in the document class, returns it
```
</details>

## What you may be asked

- What can XML do that JSON cannot? When would you choose it?
- What is the difference between well-formed and valid?
- What does the `Accept` header do, and what does `Content-Type` do?
