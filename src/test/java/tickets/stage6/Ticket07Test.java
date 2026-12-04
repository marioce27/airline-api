package tickets.stage6;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/**
 * Ticket 6.7 (stretch): the route with the fewest flights between two airports.
 *
 * Besides the timetable, every test builds its own little network of airports, so the tests do
 * not disturb each other.
 */
class Ticket07Test extends Stage6Support {

    private void airports(String... codes) {
        for (String code : codes) {
            database().run("a new airport " + code, INSERT_AIRPORT, code, code + " Airport", code + " City",
                    "Testland");
        }
    }

    private void leg(String origin, String destination) {
        flight(newFlightNumber(), origin, destination, 100, "SCHEDULED");
    }

    private void cancelledLeg(String origin, String destination) {
        flight(newFlightNumber(), origin, destination, 100, "CANCELLED");
    }

    private Response route(String from, String to) {
        return get("/api/routes").param("from", from).param("to", to).send();
    }

    private void expectRoute(String from, String to, String because, String... airports) {
        route(from, to)
                .expectStatus(200, because)
                .expectContentType("application/json")
                .expectJson("$.from", from)
                .expectJson("$.to", to)
                .expectJson("$.flights", airports.length - 1)
                .expectJsonList("$.airports", List.<Object>of((Object[]) airports));
    }

    @Test
    void aDirectFlightIsARouteOfOneFlight() {
        expectRoute("TIA", "VIE", "because AL101 flies from TIA to VIE", "TIA", "VIE");
        expectRoute("VIE", "HEL", "because AL310 flies from VIE to HEL", "VIE", "HEL");
    }

    @Test
    void aRouteCanChangePlanes() {
        expectRoute("TIA", "HEL", "because AL101 flies from TIA to VIE and AL310 from VIE to HEL",
                "TIA", "VIE", "HEL");
        expectRoute("HEL", "TIA", "because AL311 flies from HEL to VIE and AL102 from VIE to TIA",
                "HEL", "VIE", "TIA");
    }

    @Test
    void aFlightOnlyGoesInItsOwnDirection() {
        route("TIA", "FCO").expectStatus(200, "because AL205 flies from TIA to FCO");
        expectProblem(route("FCO", "TIA"), 404, "because no flight leaves FCO, so there is no way from FCO to TIA");
        expectProblem(route("IST", "VIE"), 404, "because no flight leaves IST");
    }

    @Test
    void aRouteCanHaveManyStops() {
        airports("QAA", "QAB", "QAC", "QAD", "QAE");
        leg("QAA", "QAB");
        leg("QAB", "QAC");
        leg("QAC", "QAD");
        leg("QAD", "QAE");
        expectRoute("QAA", "QAE", "because four flights in a row lead from QAA to QAE",
                "QAA", "QAB", "QAC", "QAD", "QAE");
        expectRoute("QAB", "QAD", "because two flights in a row lead from QAB to QAD", "QAB", "QAC", "QAD");
        expectProblem(route("QAE", "QAA"), 404, "because the flights only go from QAA towards QAE, not back");
    }

    @Test
    void theRouteWithTheFewestFlightsWins() {
        airports("QBA", "QBB", "QBC", "QBD", "QBE");
        leg("QBA", "QBB");
        leg("QBB", "QBC");
        leg("QBC", "QBE");
        leg("QBA", "QBD");
        leg("QBD", "QBE");
        expectRoute("QBA", "QBE", "because the way through QBD needs 2 flights and the way through QBB and QBC"
                + " needs 3", "QBA", "QBD", "QBE");
    }

    @Test
    void amongEquallyShortRoutesTheAlphabeticallyFirstWins() {
        airports("QCA", "QCM", "QCB", "QCZ");
        leg("QCA", "QCM");
        leg("QCM", "QCZ");
        leg("QCA", "QCB");
        leg("QCB", "QCZ");
        expectRoute("QCA", "QCZ", "because QCA-QCB-QCZ and QCA-QCM-QCZ both need 2 flights, and QCB comes before"
                + " QCM in the alphabet", "QCA", "QCB", "QCZ");
        airports("QDA", "QDX", "QDB", "QDC", "QDY", "QDZ");
        leg("QDA", "QDX");
        leg("QDX", "QDB");
        leg("QDA", "QDC");
        leg("QDC", "QDY");
        leg("QDB", "QDZ");
        leg("QDY", "QDZ");
        expectRoute("QDA", "QDZ", "because QDA-QDC-QDY-QDZ and QDA-QDX-QDB-QDZ both need 3 flights, and the lists"
                + " differ first at the second airport, where QDC comes before QDX", "QDA", "QDC", "QDY", "QDZ");
    }

    @Test
    void cancelledFlightsAreNotPartOfARoute() {
        airports("QEA", "QEB", "QEC", "QED");
        cancelledLeg("QEA", "QEC");
        leg("QEA", "QEB");
        leg("QEB", "QED");
        leg("QED", "QEC");
        expectRoute("QEA", "QEC", "because the direct flight from QEA to QEC is CANCELLED, so the way leads"
                + " through QEB and QED", "QEA", "QEB", "QED", "QEC");
        airports("QFA", "QFB");
        cancelledLeg("QFA", "QFB");
        expectProblem(route("QFA", "QFB"), 404, "because the only flight from QFA to QFB is CANCELLED");
    }

    @Test
    void circlesDoNotTrapTheSearch() {
        airports("QGA", "QGB", "QGC", "QGD");
        leg("QGA", "QGB");
        leg("QGB", "QGA");
        leg("QGB", "QGC");
        leg("QGC", "QGA");
        leg("QGC", "QGD");
        expectRoute("QGA", "QGD", "because the way is QGA, QGB, QGC, QGD, even though flights lead back to QGA on"
                + " the way", "QGA", "QGB", "QGC", "QGD");
        expectProblem(route("QGD", "QGA"), 404, "because no flight leaves QGD (and the search must stop although"
                + " the other airports form a circle)");
        airports("QGE");
        expectProblem(route("QGA", "QGE"), 404, "because no flight lands at QGE (the search must stop after it has"
                + " seen every airport it can reach)");
    }

    @Test
    void wrongQuestionsAreRefused() {
        route("TIA", "VIE").expectStatus(200);
        expectProblem(get("/api/routes").param("from", "TIA").send(), 400, "because the parameter \"to\" is missing");
        expectProblem(get("/api/routes").param("to", "VIE").send(), 400, "because the parameter \"from\" is"
                + " missing");
        expectProblem(route("TIA", "TIA"), 400, "because from and to are the same airport");
        expectProblem(route("TIA", "XXX"), 404, "because the airline has no airport XXX");
        expectProblem(route("XXX", "TIA"), 404, "because the airline has no airport XXX");
    }
}
