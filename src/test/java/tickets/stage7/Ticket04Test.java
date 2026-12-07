package tickets.stage7;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

/**
 * Ticket 7.4: your data slice tests of the flight queries. This check grades YOUR tests: they must
 * pass on your code and fail on eight broken versions of the database layer.
 */
class Ticket04Test {

    static final String TICKET = "7.4";

    @Test
    void yourTestsAreDataSliceTests() {
        YourTests tests = YourTests.of(TICKET);
        if (!tests.anyAnnotatedWith(DataJpaTest.class)) {
            Assertions.fail(tests.names() + " should be a data slice test, marked with @DataJpaTest. It starts only"
                    + " the database part of the application: your entities, your repositories and your migration"
                    + " scripts, no controllers and no services.");
        }
    }

    @Test
    void yourTestsPassOnYourCode() {
        YourTests.of(TICKET).expectAllPass(6);
    }

    @Test
    void yourTestsNoticeEveryBrokenVersionOfTheQueries() {
        YourTests tests = YourTests.of(TICKET);
        tests.expectAllPass(1);
        List<String> unnoticed = tests.unnoticed(Broken.SQL, true);
        if (!unnoticed.isEmpty()) {
            Assertions.fail("The check ran your tests against " + Broken.SQL.size() + " broken versions of the"
                    + " database layer (it changes the SQL of your flight queries on its way to the database). A"
                    + " good set of tests fails on each of them. " + unnoticed.size() + " went unnoticed:\n   - "
                    + String.join("\n   - ", unnoticed)
                    + "\nFor each one: which rows must be in the table so that the right and the wrong answer"
                    + " differ, and what does the test have to compare?");
        }
    }
}
