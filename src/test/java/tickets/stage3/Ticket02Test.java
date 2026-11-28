package tickets.stage3;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Architecture;
import tickets.support.Architecture.Endpoint;
import tickets.support.HttpTicketTest;
import tickets.support.Response;

/** Ticket 3.2: flight storage sits behind an interface, and only the service talks to it. */
class Ticket02Test extends HttpTicketTest {

    private List<Endpoint> flightEndpoints(Architecture architecture) {
        return List.of(
                architecture.endpoint("GET", "/api/flights"),
                architecture.endpoint("GET", "/api/flights/1"),
                architecture.endpoint("POST", "/api/flights"),
                architecture.endpoint("PUT", "/api/flights/1"),
                architecture.endpoint("PATCH", "/api/flights/1"),
                architecture.endpoint("DELETE", "/api/flights/1"));
    }

    @Test
    void theFlightControllerDoesNotTalkToStorageDirectly() {
        Architecture architecture = architecture();
        for (Endpoint endpoint : flightEndpoints(architecture)) {
            architecture.controllerReceivesAService(endpoint);
            architecture.controllerDoesNotUseARepository(endpoint);
        }
    }

    @Test
    void theFlightServiceReachesStorageThroughAnInterface() {
        Architecture architecture = architecture();
        for (Endpoint endpoint : flightEndpoints(architecture)) {
            architecture.servicesUseStorageThroughAnInterface(endpoint);
        }
    }

    @Test
    void everyPartOfTheApplicationSeesTheSameFlights() {
        architecture().servicesUseStorageThroughAnInterface(architecture().endpoint("GET", "/api/flights"));
        Response created = post("/api/flights")
                .json("{\"flightNumber\":\"AL910\",\"origin\":\"TIA\",\"destination\":\"VIE\","
                        + "\"departureTime\":\"2027-08-02T08:00:00\",\"totalSeats\":150}")
                .send().expectStatus(201, "because the behaviour of stage 2 must not change");
        Object id = created.json("$.id");
        get("/api/flights/" + id).send()
                .expectStatus(200, "because flight " + id + " was just added")
                .expectJson("$.flightNumber", "AL910");
        Response board = get("/api/airports/TIA/departures").send().expectStatus(200);
        List<Object> numbers = board.json("$[*].flightNumber");
        if (!numbers.contains("AL910")) {
            board.fail(board.request() + " should contain the new flight AL910 that leaves from TIA, but returned "
                    + numbers + ". There must be exactly one place that stores flights, shared by everything.");
        }
        delete("/api/flights/" + id).send().expectStatus(204, "because flight " + id + " existed");
        get("/api/flights/" + id).send().expectStatus(404, "because flight " + id + " was removed");
    }
}
