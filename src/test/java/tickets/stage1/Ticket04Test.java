package tickets.stage1;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.HttpTicketTest;

/** Ticket 1.4: search flights by origin and destination. */
class Ticket04Test extends HttpTicketTest {

    @Test
    void filterByOrigin() {
        get("/api/flights").param("origin", "TIA").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(1, 3, 6));
    }

    @Test
    void filterByDestination() {
        get("/api/flights").param("destination", "VIE").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(1, 5));
    }

    @Test
    void bothFiltersTogetherMustBothMatch() {
        get("/api/flights").param("origin", "TIA").param("destination", "VIE").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(1));
        get("/api/flights").param("origin", "VIE").param("destination", "HEL").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(4));
    }

    @Test
    void upperAndLowerCaseDoNotMatter() {
        get("/api/flights").param("origin", "vie").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(2, 4));
        get("/api/flights").param("origin", "Tia").param("destination", "fco").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(3));
    }

    @Test
    void noMatchIsAnEmptyListNotAnError() {
        get("/api/flights").param("origin", "IST").send()
                .expectStatus(200, "with an empty list, because a search that finds nothing is not an error")
                .expectJsonArraySize("$", 0);
        get("/api/flights").param("origin", "HEL").param("destination", "TIA").send()
                .expectStatus(200, "with an empty list, because a search that finds nothing is not an error")
                .expectJsonArraySize("$", 0);
    }

    @Test
    void withoutFiltersAllFlightsAreReturned() {
        get("/api/flights").param("origin", "TIA").send()
                .expectStatus(200)
                .expectJsonArraySize("$", 3);
        get("/api/flights").send()
                .expectStatus(200)
                .expectJsonList("$[*].id", List.of(1, 2, 3, 4, 5, 6));
    }
}
