package tickets.stage7;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Assertions;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

/**
 * The test classes you wrote for one ticket of stage 7, as named in
 * tickets/stage-7/my-tests.properties, and a way to run them from inside a check.
 */
final class YourTests {

    static final Path SETTINGS = Path.of("tickets", "stage-7", "my-tests.properties");

    /** What one run of your tests gave. */
    record Outcome(long tests, long passed, List<String> failures) {

        boolean allPassed() {
            return tests > 0 && failures.isEmpty();
        }
    }

    private final String ticket;
    private final List<Class<?>> classes = new ArrayList<>();

    private YourTests(String ticket) {
        this.ticket = ticket;
    }

    static String setting(String key) {
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(SETTINGS)) {
            properties.load(in);
        } catch (Exception e) {
            Assertions.fail("The file " + SETTINGS + " could not be read: " + e.getMessage());
        }
        return properties.getProperty(key, "").trim();
    }

    /** Finds the test classes of a ticket. Fails with a clear message when they are not named or do not exist. */
    static YourTests of(String ticket) {
        String names = setting(ticket + ".tests");
        if (names.isEmpty()) {
            Assertions.fail("Ticket " + ticket + " checks tests that YOU write. Write your test class, then put its"
                    + " full name after \"" + ticket + ".tests=\" in airline/" + SETTINGS.toString().replace('\\', '/')
                    + " (for example " + ticket + ".tests=airline.service.SomethingTest).");
        }
        YourTests found = new YourTests(ticket);
        for (String name : names.split(",")) {
            String className = name.trim();
            if (className.isEmpty()) {
                continue;
            }
            try {
                found.classes.add(Class.forName(className));
            } catch (ClassNotFoundException | LinkageError e) {
                Assertions.fail("airline/" + SETTINGS.toString().replace('\\', '/') + " names the test class "
                        + className + " for ticket " + ticket + ", but there is no such class. Write the full name"
                        + " with its package (for example airline.service.SomethingTest), and keep the file under"
                        + " src/test/java in the folder that matches the package.");
            }
        }
        return found;
    }

    List<Class<?>> classes() {
        return classes;
    }

    String names() {
        return String.join(", ", classes.stream().map(Class::getSimpleName).toList());
    }

    /** True when one of your test classes carries this annotation. */
    boolean anyAnnotatedWith(Class<? extends Annotation> annotation) {
        return classes.stream().anyMatch(type -> type.isAnnotationPresent(annotation));
    }

    /** The first annotation on your test classes that starts a Spring application, or null. */
    String springTestSupport() {
        for (Class<?> type : classes) {
            for (Annotation annotation : type.getAnnotations()) {
                String name = annotation.annotationType().getName();
                if (name.startsWith("org.springframework.boot") || name.startsWith("org.springframework.test")) {
                    return "@" + annotation.annotationType().getSimpleName();
                }
                if (name.equals("org.junit.jupiter.api.extension.ExtendWith") && annotation.toString().contains(
                        "SpringExtension")) {
                    return "@ExtendWith(SpringExtension.class)";
                }
            }
        }
        return null;
    }

    /** Runs your tests right here, in this Java process. */
    Outcome run() {
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(classes.stream().map(type -> selectClass(type)).toList())
                .build();
        Launcher launcher = LauncherFactory.create();
        SummaryGeneratingListener listener = new SummaryGeneratingListener();
        launcher.execute(request, listener);
        TestExecutionSummary summary = listener.getSummary();
        List<String> failures = new ArrayList<>();
        for (TestExecutionSummary.Failure failure : summary.getFailures()) {
            String message = String.valueOf(failure.getException().getMessage());
            String firstLine = message.lines().findFirst().orElse(message);
            failures.add(failure.getTestIdentifier().getDisplayName() + ": "
                    + (firstLine.length() > 300 ? firstLine.substring(0, 300) + "..." : firstLine));
        }
        return new Outcome(summary.getTestsFoundCount(), summary.getTestsSucceededCount(), failures);
    }

    /** Runs your tests on your unchanged code. They must exist in sufficient number and all pass. */
    Outcome expectAllPass(int atLeast) {
        Broken.switchOff();
        Outcome outcome = run();
        if (outcome.tests() == 0) {
            Assertions.fail(names() + " has no tests. A test is a method marked with @Test (or one row of a"
                    + " parameterized test).");
        }
        if (!outcome.failures().isEmpty()) {
            Assertions.fail("Your own tests must pass on your code before the check can grade them, but "
                    + outcome.failures().size() + " of " + outcome.tests() + " fail in " + names() + ". Run them in"
                    + " IntelliJ and fix them (or the code). The first failures:\n   - "
                    + String.join("\n   - ", outcome.failures().stream().limit(5).toList()));
        }
        if (outcome.tests() < atLeast) {
            Assertions.fail("Ticket " + ticket + " asks for at least " + atLeast + " test cases, but " + names()
                    + " has " + outcome.tests() + ". Each row of a parameterized test counts as one.");
        }
        return outcome;
    }

    /**
     * Runs your tests against each broken version. Returns the descriptions of the ones no test
     * noticed, and of the ones no test even reached.
     */
    List<String> unnoticed(List<Broken> brokenVersions, boolean mustBeReached) {
        List<String> unnoticed = new ArrayList<>();
        try {
            for (Broken broken : brokenVersions) {
                Broken.switchOn(broken);
                Outcome outcome = run();
                int fired = Broken.FIRED.get();
                if (mustBeReached && fired == 0) {
                    unnoticed.add("\"" + broken.description() + "\": none of your tests ran a query of that kind,"
                            + " so a test for it is missing");
                } else if (outcome.failures().isEmpty()) {
                    unnoticed.add("\"" + broken.description() + "\": all " + outcome.tests()
                            + " of your tests still passed");
                }
            }
        } finally {
            Broken.switchOff();
        }
        return unnoticed;
    }
}
