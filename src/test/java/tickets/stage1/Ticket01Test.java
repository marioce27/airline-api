package tickets.stage1;

import org.junit.jupiter.api.Test;
import tickets.support.HttpTicketTest;

/** Ticket 1.1: the API reports that it is running. */
class Ticket01Test extends HttpTicketTest {

    @Test
    void statusReturns200() {
        get("/api/status").send().expectStatus(200);
    }

    @Test
    void statusReturnsTheMessageAsPlainText() {
        get("/api/status").send()
                .expectStatus(200)
                .expectContentType("text/plain")
                .expectBody("Airline API is running");
    }

    @Test
    void pathsThatDoNotExistAreStillNotFound() {
        get("/api/status").send().expectStatus(200);
        get("/api/nothing-here").send().expectStatus(404, "because no endpoint has that path");
    }
}
