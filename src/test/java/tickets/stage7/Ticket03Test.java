package tickets.stage7;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

/**
 * Ticket 7.3: your web slice tests of the flight endpoints. This check grades YOUR tests: they
 * must pass on your code and fail on eight broken versions of the API.
 */
class Ticket03Test {

    static final String TICKET = "7.3";

    @Test
    void yourTestsAreWebSliceTests() {
        YourTests tests = YourTests.of(TICKET);
        if (!tests.anyAnnotatedWith(WebMvcTest.class)) {
            Assertions.fail(tests.names() + " should be a web slice test, marked with @WebMvcTest for the controller"
                    + " that answers /api/flights, with the service replaced by a mock. It starts only the web"
                    + " layer, no database.");
        }
    }

    @Test
    void yourTestsPassOnYourCode() {
        YourTests.of(TICKET).expectAllPass(8);
    }

    @Test
    void yourTestsNoticeEveryBrokenVersionOfTheApi() {
        YourTests tests = YourTests.of(TICKET);
        tests.expectAllPass(1);
        List<String> unnoticed = tests.unnoticed(Broken.API, false);
        if (!unnoticed.isEmpty()) {
            Assertions.fail("The check ran your tests against " + Broken.API.size() + " broken versions of the API."
                    + " A good set of tests fails on each of them. " + unnoticed.size() + " went unnoticed:\n   - "
                    + String.join("\n   - ", unnoticed)
                    + "\nFor each one: which request shows that mistake, and which part of the answer (status,"
                    + " header, content type or body) does a test have to look at?");
        }
    }
}
