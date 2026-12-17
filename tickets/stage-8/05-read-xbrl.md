# Ticket 8.5: Read an XBRL file (optional)

**Time:** about one evening · **Read first:** [Reading XML safely, and XBRL](../../../course/part-08/05-reading-xml-and-xbrl.md)

## Why

Banks report their numbers to the supervisor every quarter. Stock-market companies publish their yearly
report. Both use XBRL: XML in which every number is tagged with what it means, for which date, and in
which currency. Software that writes, checks and reads such files is everyday work in consulting for
banks, and very few juniors have ever opened one.

This ticket has little to do with the airline. It is a small exercise in a technology of that world.

## What to build

| Request | Response |
|---|---|
| `POST /api/xbrl/facts`, `Content-Type: application/xml`, the body is an XBRL document | `200`, a JSON array with one entry per fact, in the order of the document |
| a body that is not well-formed XML | `400` in your error format |
| a body that contains a `DOCTYPE` | `400` in your error format |

| Field | Meaning |
|---|---|
| `concept` | the name of the element, without its prefix |
| `value` | its text, without spaces around it |
| `unit` | the text of `measure` in the unit it names, for example `iso4217:EUR`; `null` when it names none |
| `period` | from the context it names: one date, or `2026-01-01/2026-12-31` for a period with start and end |

A **fact** is an element directly under the root that has the attribute `contextRef`.

Rules the check relies on:

- Contexts and units may stand before or after the facts that name them.
- The prefixes (`xbrli:`, `bank:`) are different in every file. Only the namespace behind a prefix counts.
- The `DOCTYPE` is refused because of an attack, not because of taste. The lesson shows it.

## Example

The file `airline/xbrl/sample-bank.xml` holds a made-up bank with seven facts. One of them:

```xml
<bank:TotalAssets contextRef="end2026" unitRef="eur" decimals="0">1250000</bank:TotalAssets>
```

becomes

```json
{ "concept": "TotalAssets", "value": "1250000", "unit": "iso4217:EUR", "period": "2026-12-31" }
```

## Data structure note

A fact only holds the *id* of its context. Searching all contexts again for each fact works for seven
facts. A real report has tens of thousands. Put contexts and units into maps from id to value first,
and each fact finds its own in one step.

## See it

The control panel has a section **XBRL reader** with a small document to start from. Change a value or
a date and read it again.

## Check

```
./check 8.5
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

Two passes over the children of the root. The first collects contexts and units by their id. The second
takes the facts and looks up what they refer to.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Reading XML safely, and XBRL" reads a document with Java's own parser and shows the setting that refuses a
`DOCTYPE`.

Things that commonly go wrong:

- The parser does not know about namespaces until you tell it, and then the name without prefix is `null`.
- The children of an element include the line breaks between the elements.
- The exception of the parser is none of those your error class knows, so the client gets a `500`.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
read the body with a parser that knows namespaces and refuses a DOCTYPE
  if that fails -> your "bad request" exception

for each element directly under the root:
  a context -> remember id -> period text
  a unit    -> remember id -> measure text
for each element directly under the root with a contextRef:
  one entry: name, trimmed text, unit from the map (or nothing), period from the map
```
</details>

## What you may be asked

- What is XBRL, and who uses it?
- What is an XXE attack, and how did you prevent it?
- When would you not load the whole document into memory?
