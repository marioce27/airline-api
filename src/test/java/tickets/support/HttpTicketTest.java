package tickets.support;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Base class of the ticket tests. It starts the whole airline application (without opening a
 * real network port) and lets a test send requests: get("/api/flights").param("origin", "TIA").send().
 *
 * Every test class gets a freshly started application, so data added by the tests of one ticket
 * never leaks into the tests of another. Tests only look at HTTP responses, never at your classes,
 * so any correct solution passes.
 */
@SpringBootTest(classes = airline.AirlineApplication.class,
        // From stage 5 on: every test class works on its own empty database in memory, never on your real one.
        properties = "spring.datasource.url=jdbc:h2:mem:tickets;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=20000")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class HttpTicketTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private org.springframework.context.ApplicationContext applicationContext;

    /** For the stage 3 tickets, which check how the code is organised. */
    protected Architecture architecture() {
        return new Architecture(applicationContext);
    }

    /** For the stage 5 tickets and later: look into the database of the application with SQL. */
    protected Database database() {
        return new Database(applicationContext);
    }

    protected Request get(String path) {
        return new Request(mockMvc, "GET", path);
    }

    protected Request post(String path) {
        return new Request(mockMvc, "POST", path);
    }

    protected Request put(String path) {
        return new Request(mockMvc, "PUT", path);
    }

    protected Request patch(String path) {
        return new Request(mockMvc, "PATCH", path);
    }

    protected Request delete(String path) {
        return new Request(mockMvc, "DELETE", path);
    }
}
