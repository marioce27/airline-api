package tickets.stage3;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Architecture;
import tickets.support.Architecture.Endpoint;
import tickets.support.HttpTicketTest;

/** Ticket 3.3: passengers and airports get the same layers, and no data is static. */
class Ticket03Test extends HttpTicketTest {

    private void checkLayers(Architecture architecture, Endpoint endpoint) {
        architecture.controllerReceivesAService(endpoint);
        architecture.noFieldInjection(endpoint.controller(), "controller");
        architecture.keepsNoData(endpoint.controller(), "controller",
                "A controller only speaks HTTP. Data lives in storage, behind the service.");
        architecture.controllerDoesNotUseARepository(endpoint);
        architecture.servicesUseStorageThroughAnInterface(endpoint);
    }

    @Test
    void thePassengerEndpointsAreLayered() {
        Architecture architecture = architecture();
        for (Endpoint endpoint : List.of(
                architecture.endpoint("GET", "/api/passengers"),
                architecture.endpoint("GET", "/api/passengers/1"),
                architecture.endpoint("POST", "/api/passengers"),
                architecture.endpoint("PUT", "/api/passengers/1"),
                architecture.endpoint("DELETE", "/api/passengers/1"))) {
            checkLayers(architecture, endpoint);
        }
    }

    @Test
    void theAirportEndpointsAreLayered() {
        Architecture architecture = architecture();
        for (Endpoint endpoint : List.of(
                architecture.endpoint("GET", "/api/airports"),
                architecture.endpoint("GET", "/api/airports/TIA"),
                architecture.endpoint("GET", "/api/airports/TIA/departures"))) {
            checkLayers(architecture, endpoint);
        }
    }

    @Test
    void theFlightEndpointsAreStillLayered() {
        Architecture architecture = architecture();
        for (Endpoint endpoint : List.of(
                architecture.endpoint("GET", "/api/flights"),
                architecture.endpoint("POST", "/api/flights"))) {
            checkLayers(architecture, endpoint);
        }
    }

    @Test
    void noDataIsKeptInStaticFields() {
        Architecture architecture = architecture();
        checkLayers(architecture, architecture.endpoint("GET", "/api/passengers"));
        architecture.noStaticState("airline");
    }

    @Test
    void everythingStillWorks() {
        Architecture architecture = architecture();
        checkLayers(architecture, architecture.endpoint("GET", "/api/airports"));
        post("/api/passengers")
                .json("{\"firstName\":\"Arta\",\"lastName\":\"Hoxha\",\"email\":\"arta@example.com\","
                        + "\"passportNumber\":\"AB1234567\"}")
                .send()
                .expectStatus(201, "because the behaviour of stage 2 must not change")
                .expectJson("$.passportMasked", "*****4567")
                .expectJsonMissing("$.passportNumber");
        get("/api/passengers/99999").send().expectStatus(404, "because no passenger has id 99999");
        get("/api/airports/vie").send()
                .expectStatus(200, "because the behaviour of stage 1 must not change")
                .expectJson("$.code", "VIE");
        get("/api/airports/XXX/departures").send().expectStatus(404, "because no airport has the code XXX");
        get("/api/airports/TIA/departures").send()
                .expectStatus(200, "because the behaviour of stage 1 must not change")
                .expectJsonList("$[*].flightNumber", List.of("AL420", "AL205", "AL101"));
    }
}
