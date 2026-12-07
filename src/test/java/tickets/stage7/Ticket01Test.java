package tickets.stage7;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Ticket 7.1: your tests of the luggage fee. This check grades YOUR tests: they must pass on your
 * code and fail when the fee calculation is changed in small ways.
 */
class Ticket01Test {

    static final String TICKET = "7.1";

    @Test
    void yourTestsArePlainJUnitTests() {
        YourTests tests = YourTests.of(TICKET);
        String spring = tests.springTestSupport();
        if (spring != null) {
            Assertions.fail(tests.names() + " is marked with " + spring + ", which starts a Spring application. The"
                    + " fee calculation needs no Spring and no database: create the object yourself with \"new\""
                    + " and call the method.");
        }
        Pit.Target.read(TICKET);
    }

    @Test
    void yourTestsPassOnYourCode() {
        YourTests.of(TICKET).expectAllPass(6);
    }

    @Test
    void yourTestsNoticeEveryChangeToTheCalculation() {
        YourTests tests = YourTests.of(TICKET);
        Pit.Target target = Pit.Target.read(TICKET);
        tests.expectAllPass(1);
        List<Pit.Mutant> mutants = Pit.run(TICKET, target, tests);
        expectKilled(TICKET, target, mutants, 3, 100);
    }

    /** Shared by the tickets 7.1 and 7.2: enough mutants, none unrun, enough of them killed. */
    static void expectKilled(String ticket, Pit.Target target, List<Pit.Mutant> mutants, int atLeastMutants,
                             int percentToKill) {
        if (mutants.size() < atLeastMutants) {
            Assertions.fail("The mutation testing tool found only " + mutants.size() + " places to change in "
                    + target.className() + "#" + String.join(",", target.methods()) + ". Is that really the code"
                    + " ticket " + ticket + " is about? Name the method(s) that hold the logic after \"" + ticket
                    + ".code=\" in my-tests.properties.");
        }
        List<Pit.Mutant> notRun = mutants.stream().filter(Pit.Mutant::notRun).toList();
        if (!notRun.isEmpty()) {
            Assertions.fail("Your tests never run some lines of the code under test, so nothing checks them:\n   - "
                    + String.join("\n   - ", notRun.stream().map(m -> "line " + m.line() + " of "
                    + target.sourceFile() + " (method " + m.method() + ")").distinct().limit(8).toList())
                    + "\nWrite a test for the situation in which each of these lines runs.");
        }
        List<Pit.Mutant> survivors = mutants.stream().filter(m -> !m.killed()).toList();
        long killed = mutants.size() - survivors.size();
        long percent = killed * 100 / mutants.size();
        if (percent < percentToKill) {
            Assertions.fail("The check changed your code in " + mutants.size() + " small ways, one at a time. Your"
                    + " tests noticed " + killed + " of them (" + percent + " percent; ticket " + ticket + " asks"
                    + " for " + percentToKill + "). These changes went unnoticed, all your tests still passed:\n   - "
                    + String.join("\n   - ", survivors.stream().map(m -> m.describe(target.sourceFile())).limit(12)
                    .toList())
                    + "\nFor each one, ask: which situation would give a different result after this change? That"
                    + " situation needs a test, or an existing test needs to check one more thing.");
        }
    }
}
