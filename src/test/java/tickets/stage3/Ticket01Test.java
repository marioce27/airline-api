package tickets.stage3;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Architecture;
import tickets.support.Architecture.Endpoint;
import tickets.support.HttpTicketTest;

/** Ticket 3.1: the flight endpoints hand their work to a service. */
class Ticket01Test extends HttpTicketTest {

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
    void theFlightControllerReceivesAServiceThroughItsConstructor() {
        Architecture architecture = architecture();
        for (Endpoint endpoint : flightEndpoints(architecture)) {
            architecture.controllerReceivesAService(endpoint);
        }
    }

    @Test
    void theFlightControllerUsesConstructorInjectionOnly() {
        Architecture architecture = architecture();
        for (Endpoint endpoint : flightEndpoints(architecture)) {
            architecture.noFieldInjection(endpoint.controller(), "controller");
        }
    }

    @Test
    void theFlightControllerKeepsNoData() {
        Architecture architecture = architecture();
        for (Endpoint endpoint : flightEndpoints(architecture)) {
            architecture.keepsNoData(endpoint.controller(), "controller",
                    "A controller only speaks HTTP. Data lives in storage, behind the service.");
        }
    }

    @Test
    void everythingStillWorks() {
        architecture().controllerReceivesAService(architecture().endpoint("GET", "/api/flights"));
        get("/api/flights").param("origin", "TIA").param("sort", "departureTime").send()
                .expectStatus(200, "because the behaviour of stage 1 must not change")
                .expectJsonList("$[*].id", List.of(6, 3, 1));
        get("/api/flights/99").send().expectStatus(404, "because no flight has id 99");
        get("/api/flights").param("sort", "price").send()
                .expectStatus(400, "because \"price\" is not a field you can sort by");
        post("/api/flights")
                .json("{\"flightNumber\":\"AL900\",\"origin\":\"TIA\",\"destination\":\"HEL\","
                        + "\"departureTime\":\"2027-08-01T08:00:00\",\"totalSeats\":150}")
                .send()
                .expectStatus(201, "because the behaviour of stage 2 must not change")
                .expectJson("$.status", "SCHEDULED");
        patch("/api/flights/2").json("{\"status\":\"CANCELLED\"}").send()
                .expectStatus(200, "because the behaviour of stage 2 must not change")
                .expectJson("$.status", "CANCELLED");
    }
}
