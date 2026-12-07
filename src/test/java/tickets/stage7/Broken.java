package tickets.stage7;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The broken versions the checks of tickets 7.3 and 7.4 switch on, one at a time, to see whether
 * your tests notice. Nothing in here is active while you run your own tests or the application.
 */
public record Broken(String id, String description) {

    /** The system property that names the broken version that is switched on, if any. */
    static final String PROPERTY = "airline.check.broken";

    /** How often the broken version that is switched on really changed something. */
    static final AtomicInteger FIRED = new AtomicInteger();

    static final List<Broken> API = List.of(
            new Broken("api-404", "a flight that does not exist is answered 200 instead of 404"),
            new Broken("api-201", "a created flight is answered 200 instead of 201"),
            new Broken("api-location", "the Location header of a created flight is missing"),
            new Broken("api-400", "a body that breaks a rule is answered 200 instead of 400"),
            new Broken("api-409", "a conflict is answered 400 instead of 409"),
            new Broken("api-204", "a removed flight is answered 200 instead of 204"),
            new Broken("api-field", "the JSON field flightNumber is called number"),
            new Broken("api-problem", "an error is sent as application/json instead of application/problem+json"));

    static final List<Broken> SQL = List.of(
            new Broken("sql-origin", "the filter on origin keeps the wrong flights"),
            new Broken("sql-destination", "the filter on destination keeps the wrong flights"),
            new Broken("sql-status", "the filter on status keeps the wrong flights"),
            new Broken("sql-order", "the sort order is turned around"),
            new Broken("sql-size", "a page returns one row too many"),
            new Broken("sql-offset", "every page is the first page"),
            new Broken("sql-count", "the total count is one too high"),
            new Broken("sql-number", "looking up a flight by its number finds the wrong flights"));

    static String active() {
        return System.getProperty(PROPERTY, "");
    }

    static void switchOn(Broken broken) {
        FIRED.set(0);
        System.setProperty(PROPERTY, broken.id());
    }

    static void switchOff() {
        System.clearProperty(PROPERTY);
    }
}
