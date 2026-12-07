package tickets.stage7;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Ticket 7.2: your tests of the booking rules, with mocks instead of a database. This check grades
 * YOUR tests: they must pass on your code and fail when a rule is changed in small ways.
 */
class Ticket02Test {

    static final String TICKET = "7.2";

    @Test
    void yourTestsNeedNoSpringAndNoDatabase() {
        YourTests tests = YourTests.of(TICKET);
        String spring = tests.springTestSupport();
        if (spring != null) {
            Assertions.fail(tests.names() + " is marked with " + spring + ", which starts a Spring application."
                    + " This ticket is about testing the service alone: create it yourself with \"new\" and give"
                    + " it mocks where it expects repositories.");
        }
        Pit.Target target = Pit.Target.read(TICKET);
        if (target.methods().size() < 2) {
            Assertions.fail("Ticket " + TICKET + " is about two methods, the one that books and the one that"
                    + " cancels. Name both after \"" + TICKET + ".code=\" in my-tests.properties, for example"
                    + " airline.service.SomeService#book,cancel. It names only " + target.methods() + ".");
        }
    }

    @Test
    void yourTestsPassOnYourCode() {
        YourTests.of(TICKET).expectAllPass(8);
    }

    @Test
    void yourTestsNoticeWhenARuleIsChanged() {
        YourTests tests = YourTests.of(TICKET);
        Pit.Target target = Pit.Target.read(TICKET);
        tests.expectAllPass(1);
        List<Pit.Mutant> mutants = Pit.run(TICKET, target, tests);
        Ticket01Test.expectKilled(TICKET, target, mutants, 10, 80);
    }
}
