package tickets.stage7;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;

/**
 * Runs PIT, a mutation testing tool, on one of your classes with your tests. PIT changes the code
 * in one small place at a time (a "mutant") and runs your tests: a good set of tests fails for
 * every mutant.
 */
final class Pit {

    /** One small change PIT made, and whether your tests noticed. */
    record Mutant(String method, int line, String change, String status) {

        boolean killed() {
            return status.equals("KILLED") || status.equals("TIMED_OUT") || status.equals("MEMORY_ERROR");
        }

        boolean notRun() {
            return status.equals("NO_COVERAGE");
        }

        String describe(String sourceFile) {
            return "line " + line + " of " + sourceFile + " (method " + method + "): " + change;
        }
    }

    /** The class and the methods named after "code=" in my-tests.properties. */
    record Target(String className, List<String> methods) {

        static Target read(String ticket) {
            String value = YourTests.setting(ticket + ".code");
            String where = "airline/" + YourTests.SETTINGS.toString().replace('\\', '/');
            if (value.isEmpty() || !value.contains("#")) {
                Assertions.fail("Put the code your tests are about after \"" + ticket + ".code=\" in " + where
                        + ", as the full class name, a # and the method name, for example " + ticket
                        + ".code=airline.service.SomeService#someMethod (several methods: #first,second).");
            }
            String className = value.substring(0, value.indexOf('#')).trim();
            List<String> methods = Arrays.stream(value.substring(value.indexOf('#') + 1).split(","))
                    .map(String::trim).filter(name -> !name.isEmpty()).toList();
            try {
                Class<?> type = Class.forName(className);
                for (String method : methods) {
                    if (Arrays.stream(type.getDeclaredMethods()).noneMatch(m -> m.getName().equals(method))) {
                        Assertions.fail(where + " names the method " + method + " of " + className + " for ticket "
                                + ticket + ", but that class has no method with this name.");
                    }
                }
            } catch (ClassNotFoundException | LinkageError e) {
                Assertions.fail(where + " names the class " + className + " for ticket " + ticket
                        + ", but there is no such class. Write the full name with its package.");
            }
            return new Target(className, methods);
        }

        String sourceFile() {
            return className.substring(className.lastIndexOf('.') + 1) + ".java";
        }

        boolean covers(String method) {
            return methods.stream().anyMatch(name -> method.equals(name) || method.startsWith("lambda$" + name + "$"));
        }
    }

    private Pit() {
    }

    /** Runs PIT in a second Java process and returns the mutants of the target methods. */
    static List<Mutant> run(String ticket, Target target, YourTests tests) {
        Path reports = Path.of("target", "pit-" + ticket).toAbsolutePath();
        Path arguments = Path.of("target", "pit-" + ticket + ".args").toAbsolutePath();
        String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        try {
            deleteRecursively(reports);
            Files.createDirectories(reports);
            Files.writeString(arguments, "-cp\n\"" + classpath.replace("\\", "/") + "\"\n", StandardCharsets.UTF_8);
            List<String> command = new ArrayList<>(List.of(
                    Path.of(System.getProperty("java.home"), "bin", "java").toString(), "@" + arguments,
                    "org.pitest.mutationtest.commandline.MutationCoverageReport",
                    "--reportDir", reports.toString(),
                    "--targetClasses", target.className(),
                    "--targetTests", String.join(",", tests.classes().stream().map(Class::getName).toList()),
                    "--sourceDirs", Path.of("src", "main", "java").toAbsolutePath().toString(),
                    "--outputFormats", "XML",
                    "--timestampedReports", "false",
                    "--threads", "2"));
            File log = reports.resolve("pit.log").toFile();
            Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log).start();
            if (!process.waitFor(10, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                Assertions.fail("The mutation test of ticket " + ticket + " did not finish within 10 minutes."
                        + " Does one of your tests wait for something or loop forever?");
            }
            Path result = reports.resolve("mutations.xml");
            if (!Files.exists(result)) {
                String output = Files.readString(log.toPath());
                String reason = output.lines().filter(line -> line.contains("Exception") || line.contains("No mutations")
                        || line.contains("did not pass") || line.contains("error")).findFirst().orElse("see "
                        + log);
                Assertions.fail("The mutation testing tool could not grade your tests for ticket " + ticket
                        + ". Its message: " + reason.trim() + "  (All of your tests must pass, and "
                        + target.className() + " must be the class they call.)");
            }
            return parse(Files.readString(result), target);
        } catch (java.io.IOException | InterruptedException e) {
            return Assertions.fail("The mutation testing tool could not be started: " + e);
        }
    }

    private static final Pattern MUTATION = Pattern.compile("<mutation [^>]*status='([A-Z_]+)'[^>]*>(.*?)</mutation>",
            Pattern.DOTALL);

    private static List<Mutant> parse(String xml, Target target) {
        List<Mutant> mutants = new ArrayList<>();
        Matcher matcher = MUTATION.matcher(xml);
        while (matcher.find()) {
            String body = matcher.group(2);
            if (!target.className().equals(tag(body, "mutatedClass")) || !target.covers(tag(body, "mutatedMethod"))) {
                continue;
            }
            mutants.add(new Mutant(tag(body, "mutatedMethod"), Integer.parseInt(tag(body, "lineNumber")),
                    plain(tag(body, "description")), matcher.group(1)));
        }
        return mutants;
    }

    private static String tag(String xml, String name) {
        Matcher matcher = Pattern.compile("<" + name + ">(.*?)</" + name + ">", Pattern.DOTALL).matcher(xml);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String plain(String text) {
        return text.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&").replace("&quot;", "\"")
                .replace("&apos;", "'");
    }

    private static void deleteRecursively(Path folder) throws java.io.IOException {
        if (!Files.exists(folder)) {
            return;
        }
        try (var paths = Files.walk(folder)) {
            for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
