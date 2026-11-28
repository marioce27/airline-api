# Ticket 3.4: Settings that are not in the code

**Time:** about 30 minutes · **Read first:** [Configuration properties](../../../course/part-03/06-configuration-properties.md)

## Why

The airline's name, its home airport and how many kilos of luggage fly for free are not logic. They are
settings. The test environment uses a different name than production, and marketing changes the luggage
allowance every season. Nobody wants to change Java code, rebuild and redeploy for that.

Every real backend has a file of settings and reads them at start-up. Stage 6 will use the luggage
allowance to calculate fees.

## What to build

**1. Three settings** in `airline/src/main/resources/application.properties`:

| Key | Value |
|---|---|
| `airline.name` | `Albatross Air` |
| `airline.hub` | `TIA` |
| `airline.free-baggage-kg` | `23` |

**2. An endpoint that shows them**

| Request | Response |
|---|---|
| `GET /api/info` | `200 OK`, a JSON object with the fields `name` (text), `hub` (text) and `freeBaggageKg` (number) |

Rules:

- The values come from the settings. When the application is started with other values, `/api/info`
  shows the other values. The check starts your application a second time with
  `airline.name=Test Wings`, `airline.hub=HEL` and `airline.free-baggage-kg=30` to see this.
- The settings arrive in your code as one typed object, passed in by Spring like any other bean.
- Switching that object on means adding one annotation to `AirlineApplication`. It is your file: change it.

## Example

```
GET /api/info
```

```
200 OK
Content-Type: application/json

{
  "name": "Albatross Air",
  "hub": "TIA",
  "freeBaggageKg": 23
}
```

## Try this

After the ticket passes, start the application with a different name without touching any file. In
IntelliJ: Run → Edit Configurations → Program arguments, and enter `--airline.name=Night Owl Air`.
Restart and look at the top of the control panel.

## See it

Restart and open <http://localhost:8080>. The title of the control panel shows the airline's name and
hub from your settings.

## Check

```
./check 3.4
```

Then the whole stage:

```
./check 3
```

## Hints

<details>
<summary>Hint 1: the concept</summary>

A group of settings with a common prefix is read into one record. The record's parts have the names of
the keys after the prefix, with dashes turned into camel case. Spring builds that record at start-up
once you tell it the record exists.
</details>

<details>
<summary>Hint 2: where to look</summary>

"Configuration properties" does this for a coffee shop's name and opening hours, including the one
extra annotation that switches the record on. If the application fails to start with a message about
a missing bean, that switch is what is missing.
</details>

<details>
<summary>Hint 3: the shape of the answer</summary>

```
three lines in application.properties, all starting with "airline."

a record with three parts, marked as configuration properties with the prefix "airline"
the switch that tells Spring to create it (see the lesson for where it goes)

a controller method answering GET on /api/info
  it gets the settings record through the constructor of its class
  it returns the three values under the names name, hub, freeBaggageKg
```
</details>
