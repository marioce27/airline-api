# Ticket 8.4: Free seats over SOAP

**Time:** one to two days · **Read first:** [SOAP](../../../course/part-08/04-soap.md), [XML and JAXB](../../../course/part-08/03-xml-and-jaxb.md)

## Why

Job adverts for bank and insurance projects still list SOAP next to REST, because core banking systems
have offered SOAP services for twenty years and will do so for years to come. A new Java service has to
talk to them.

The idea differs from REST. First there is a contract: an XML schema that says what a request and an
answer look like. A description of the service, the WSDL, is made from it, and a client generates its
code from that. You build the smallest useful example: one operation that tells how many seats of a
flight are free.

## What to build

| What | Where |
|---|---|
| the service | `POST /services` |
| its description | `GET /services/seats.wsdl` |
| the namespace of its elements | `http://airline.example/seats` |

| Element | Contains |
|---|---|
| `getSeatsRequest` | `flightNumber` (text) |
| `getSeatsResponse` | `flightNumber` (text), `totalSeats`, `bookedSeats`, `freeSeats` (whole numbers) |

Rules the check relies on:

- The contract is a schema file (XSD) that you write. The WSDL is made from it by Spring.
- All elements, also the inner ones, belong to the namespace above.
- The numbers are those of `GET /api/flights/{id}/seats`. Use the service you have. The only new
  thing is finding the flight by its number.
- A flight number that does not exist is answered with a SOAP fault. Its code is `Client`, because the
  mistake is in the request, and its message names the flight number.

## Example

```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:s="http://airline.example/seats">
    <soapenv:Body>
        <s:getSeatsRequest>
            <s:flightNumber>AL101</s:flightNumber>
        </s:getSeatsRequest>
    </soapenv:Body>
</soapenv:Envelope>
```

The answer is also an envelope. In its body:

```xml
<getSeatsResponse xmlns="http://airline.example/seats">
    <flightNumber>AL101</flightNumber>
    <totalSeats>180</totalSeats>
    <bookedSeats>0</bookedSeats>
    <freeSeats>180</freeSeats>
</getSeatsResponse>
```

A prefix in front of the names, such as `ns2:getSeatsResponse`, is fine too.

## See it

The control panel has a new section **SOAP**. Type a flight number, press **Ask**, and see the whole
envelope that goes out and the one that comes back. Try `ZZ999` to see your fault. Then open
<http://localhost:8080/services/seats.wsdl> and find your two elements in it.

## Check

```
./check 8.4
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Work in the order of the idea: first the schema file, then the WSDL in the browser, then the code that
answers. A SOAP endpoint is like a controller, but it is not chosen by the address. All requests arrive
at the same address, and the name of the element inside the body decides which method runs.
</details>

<details>
<summary>Hint 2: where to look</summary>

"SOAP" has each of the pieces: the schema, two small settings objects, the endpoint and the fault.

Things that commonly go wrong:

- Many guides on the web tell you to switch web services on with an extra annotation. In this project
  Spring Boot has already done it. With that annotation, Boot steps back and every address is a `404`.
- The WSDL has another name than `seats.wsdl`. The name comes from somewhere in your code; the lesson
  says from where.
- `flightNumber` arrives as `null`, or the inner elements of the answer have no namespace. The
  namespace has to be said for the inner elements as well, not only for the outer one.
- An empty `404` for a `POST` means no method feels responsible: compare the namespace and the element
  name letter by letter.
- Status `500` for a fault is right. That is how SOAP over HTTP works.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
schema file: two elements, each with its inner elements and their types
configuration: one object for the schema, one for the WSDL that is made from it
two classes for the request and the answer, described with JAXB

endpoint:
  responsible for "getSeatsRequest" of your namespace
  takes the flight number out of the request
  asks the booking service for the seats of that flight
  puts the numbers into the answer

the exception for "does not exist": marked so that it becomes a fault of the client
```
</details>

## What you may be asked

- What is a WSDL, and who needs it?
- REST or SOAP: what would you choose for a new service, and when would you choose the other?
- What does "contract first" mean?
