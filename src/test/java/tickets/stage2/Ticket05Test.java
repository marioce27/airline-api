package tickets.stage2;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 2.5: passengers, a third resource with full create, read, update and delete. */
class Ticket05Test extends Stage2Support {

    @Test
    void theListOfPassengersIsAJsonArray() {
        Response list = get("/api/passengers").send()
                .expectStatus(200)
                .expectContentType("application/json");
        Object body = list.json("$");
        if (!(body instanceof List)) {
            list.fail(list.request() + " should return a JSON array, but returned: " + list.body());
        }
    }

    @Test
    void registeringAPassengerReturns201LocationAndThePassenger() {
        Response created = post("/api/passengers")
                .json(passengerJson("Arta", "Hoxha", "arta.hoxha@example.com", "AB1234567")).send()
                .expectStatus(201, "because a new passenger was registered")
                .expectContentType("application/json")
                .expectJson("$.firstName", "Arta")
                .expectJson("$.lastName", "Hoxha")
                .expectJson("$.email", "arta.hoxha@example.com");
        long id = idOf(created);
        String location = created.header("Location");
        if (location == null || !location.endsWith("/api/passengers/" + id)) {
            created.fail(created.request() + " should return the Location header /api/passengers/" + id
                    + " (the address of the new passenger), but "
                    + (location == null ? "the response had no Location header." : "returned Location: " + location + "."));
        }
    }

    @Test
    void aRegisteredPassengerCanBeFetchedAndIsInTheList() {
        long id = createPassenger("Mikko", "Virtanen", "mikko@example.com", "FI7654321");
        get("/api/passengers/" + id).send()
                .expectStatus(200, "because passenger " + id + " was just registered")
                .expectJson("$.id", id)
                .expectJson("$.firstName", "Mikko")
                .expectJson("$.lastName", "Virtanen")
                .expectJson("$.email", "mikko@example.com");
        Response list = get("/api/passengers").send().expectStatus(200);
        List<Object> emails = list.json("$[*].email");
        if (!emails.contains("mikko@example.com")) {
            list.fail(list.request() + " should contain the passenger mikko@example.com who was just registered,"
                    + " but returned the emails " + emails + ".");
        }
    }

    @Test
    void passengersGetDifferentIdsAndTheListIsOrderedById() {
        long first = createPassenger("Anna", "Gruber", "anna@example.com", "AT1111111");
        long second = createPassenger("Luca", "Rossi", "luca@example.com", "IT2222222");
        if (first == second) {
            throw new AssertionError("Two passengers registered one after the other should get different ids,"
                    + " but both got id " + first + ".");
        }
        Response list = get("/api/passengers").send().expectStatus(200);
        List<Object> ids = list.json("$[*].id");
        for (int i = 1; i < ids.size(); i++) {
            if (((Number) ids.get(i - 1)).longValue() >= ((Number) ids.get(i)).longValue()) {
                list.fail(list.request() + " should return the passengers ordered by id, smallest first,"
                        + " but the ids were " + ids + ".");
            }
        }
    }

    @Test
    void aPassengerThatDoesNotExistIs404AndABadIdIs400() {
        long id = createPassenger("Elif", "Kaya", "elif@example.com", "TR3333333");
        get("/api/passengers/" + id).send().expectStatus(200, "because passenger " + id + " was just registered");
        get("/api/passengers/99999").send().expectStatus(404, "because no passenger has id 99999");
        get("/api/passengers/abc").send()
                .expectStatus(400, "because \"abc\" is not a number, so the request itself is wrong");
    }

    @Test
    void putReplacesAPassenger() {
        long id = createPassenger("Sara", "Berisha", "sara@example.com", "AL4444444");
        put("/api/passengers/" + id)
                .json(passengerJson("Sara", "Berisha-Kola", "sara.kola@example.com", "AL4444444")).send()
                .expectStatus(200, "because passenger " + id + " exists and was replaced")
                .expectJson("$.id", id)
                .expectJson("$.lastName", "Berisha-Kola")
                .expectJson("$.email", "sara.kola@example.com");
        get("/api/passengers/" + id).send()
                .expectStatus(200)
                .expectJson("$.lastName", "Berisha-Kola");
        put("/api/passengers/99999").json(passengerJson("No", "Body", "nobody@example.com", "XX0000000")).send()
                .expectStatus(404, "because no passenger has id 99999");
    }

    @Test
    void deleteRemovesAPassenger() {
        long id = createPassenger("Jonas", "Lind", "jonas@example.com", "SE5555555");
        Response deleted = delete("/api/passengers/" + id).send()
                .expectStatus(204, "because passenger " + id + " existed and was removed");
        if (!deleted.body().isEmpty()) {
            deleted.fail(deleted.request() + " should return 204 with an empty body, but the body was: "
                    + deleted.body());
        }
        get("/api/passengers/" + id).send()
                .expectStatus(404, "because passenger " + id + " was removed");
        delete("/api/passengers/" + id).send()
                .expectStatus(404, "because passenger " + id + " was already removed");
    }

    @Test
    void flightsAreNotAffected() {
        createPassenger("Petra", "Novak", "petra@example.com", "CZ6666666");
        get("/api/flights/1").send()
                .expectStatus(200, "because the flight endpoints must keep working")
                .expectJson("$.flightNumber", "AL101");
    }
}
