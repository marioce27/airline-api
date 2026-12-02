package tickets.stage5;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Checks the SQL tickets of stage 5 (5.1, 5.2 and 5.3).
 *
 * For one question it builds a fresh practice database in memory from sql/old-system.sql, runs the query
 * the learner wrote in sql/queries/&lt;id&gt;.sql and compares the rows that come back with the expected rows
 * in src/test/resources/tickets/stage5/expected/&lt;id&gt;.csv. Only the values are compared: the names of the
 * columns do not matter, their number and order do.
 */
final class SqlSupport {

    private static final String DATABASE_SCRIPT = "sql/old-system.sql";
    private static final String QUERY_DIRECTORY = System.getProperty("airline.sql.dir", "sql") + "/queries";
    private static final AtomicInteger DATABASES = new AtomicInteger();
    private static final DateTimeFormatter MINUTES = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int MAX_ROWS = 500;

    private SqlSupport() {
    }

    /**
     * @param id      the question, such as "5.1-3"
     * @param columns the columns the result must have, in order, as the question names them
     * @param order   how the rows must be sorted, in words that complete "They must be sorted by ..."
     */
    static void check(String id, String columns, String order) {
        String name = "Query " + id;
        String file = "sql/queries/" + id + ".sql";
        Path path = Path.of(QUERY_DIRECTORY, id + ".sql");
        if (!Files.isRegularFile(path)) {
            fail(name + ": the file " + file + " is missing. It should hold the question as a comment and your"
                    + " SELECT statement below it.");
        }
        String sql = statementOf(name, file, read(path));
        List<List<String>> expected = expectedRows(id);
        List<String> expectedColumns = List.of(columns.split("\\s*,\\s*"));

        Result actual = run(name, sql);

        if (actual.columns.size() != expectedColumns.size()) {
            fail(name + " should return " + count(expectedColumns.size(), "column") + " (" + columns + "), but returned "
                    + count(actual.columns.size(), "column") + " (" + String.join(", ", actual.columns) + ").");
        }
        if (actual.rows.equals(expected)) {
            return;
        }
        if (actual.rows.isEmpty()) {
            fail(name + " should return " + count(expected.size(), "row") + ", but returned no rows at all."
                    + " The first expected row is: " + show(expected.get(0)));
        }
        if (sameRowsInAnyOrder(expected, actual.rows)) {
            int at = firstDifference(expected, actual.rows);
            fail(name + " returned the right " + count(expected.size(), "row") + ", only their order is wrong."
                    + " They must be sorted by " + order + "."
                    + rowLines(at, expected.get(at), actual.rows.get(at)));
        }
        int at = firstDifference(expected, actual.rows);
        String counts = expected.size() == actual.rows.size()
                ? name + " returned " + count(expected.size(), "row") + ", which is the right number, but row "
                        + (at + 1) + " is wrong."
                : name + " should return " + count(expected.size(), "row") + ", but returned "
                        + count(actual.rows.size(), "row") + (actual.truncated ? " or more" : "") + ". The first"
                        + " difference is at row " + (at + 1) + ".";
        fail(counts + rowLines(at, at < expected.size() ? expected.get(at) : null,
                at < actual.rows.size() ? actual.rows.get(at) : null)
                + "\n      (The rows must be sorted by " + order + ".)");
    }

    // ---------------------------------------------------------------- the learner's statement

    /** The one SELECT statement of a query file, without comments and without the closing semicolon. */
    private static String statementOf(String name, String file, String text) {
        String sql = withoutComments(text).strip();
        while (sql.endsWith(";")) {
            sql = sql.substring(0, sql.length() - 1).strip();
        }
        if (sql.isEmpty()) {
            fail(name + " (" + file + ") has no SQL yet. Write one SELECT statement under the comment.");
        }
        if (hasSemicolonOutsideQuotes(sql)) {
            fail(name + " (" + file + ") contains more than one statement. Keep exactly one SELECT statement in the"
                    + " file (a semicolon ends a statement).");
        }
        String firstWord = sql.split("[\\s(]+", 2)[0].toUpperCase(Locale.ROOT);
        if (!firstWord.equals("SELECT") && !firstWord.equals("WITH")) {
            fail(name + " (" + file + ") must be one SELECT statement, but it starts with "
                    + (firstWord.isEmpty() ? "a bracket" : firstWord) + ". The questions only read data.");
        }
        return sql;
    }

    /** Removes "-- to the end of the line" and "slash-star ... star-slash" comments, leaving quoted text alone. */
    private static String withoutComments(String text) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\'' || c == '"') {
                int end = text.indexOf(c, i + 1);
                end = end < 0 ? text.length() - 1 : end;
                out.append(text, i, end + 1);
                i = end + 1;
            } else if (text.startsWith("--", i)) {
                int end = text.indexOf('\n', i);
                i = end < 0 ? text.length() : end;
            } else if (text.startsWith("/*", i)) {
                int end = text.indexOf("*/", i + 2);
                i = end < 0 ? text.length() : end + 2;
                out.append(' ');
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static boolean hasSemicolonOutsideQuotes(String sql) {
        char quote = 0;
        for (char c : sql.toCharArray()) {
            if (quote != 0) {
                quote = c == quote ? 0 : quote;
            } else if (c == '\'' || c == '"') {
                quote = c;
            } else if (c == ';') {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- running it

    private record Result(List<String> columns, List<List<String>> rows, boolean truncated) {
    }

    private static Result run(String name, String sql) {
        String url = "jdbc:h2:mem:old_system_" + DATABASES.incrementAndGet() + "_" + System.nanoTime()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH";
        try (Connection connection = DriverManager.getConnection(url, "sa", "")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("RUNSCRIPT FROM '" + Path.of(DATABASE_SCRIPT).toAbsolutePath().toString()
                        .replace('\\', '/').replace("'", "''") + "'");
            } catch (SQLException e) {
                throw new IllegalStateException("The practice database " + DATABASE_SCRIPT + " could not be loaded: "
                        + firstLine(e), e);
            }
            try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
                ResultSetMetaData meta = result.getMetaData();
                List<String> columns = new ArrayList<>();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    columns.add(meta.getColumnLabel(i).toLowerCase(Locale.ROOT));
                }
                List<List<String>> rows = new ArrayList<>();
                boolean more = false;
                while (result.next()) {
                    if (rows.size() == MAX_ROWS) {
                        more = true;
                        break;
                    }
                    List<String> row = new ArrayList<>();
                    for (int i = 1; i <= columns.size(); i++) {
                        row.add(normalise(result.getObject(i)));
                    }
                    rows.add(row);
                }
                return new Result(columns, rows, more);
            } catch (SQLException e) {
                fail(name + " could not be run. The database said: " + firstLine(e));
                throw new IllegalStateException(e);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("The practice database could not be opened: " + firstLine(e), e);
        }
    }

    /** H2 puts the statement and an error code after the first line of its message. The first line is the useful part. */
    private static String firstLine(SQLException e) {
        String message = e.getMessage() == null ? e.toString() : e.getMessage();
        String line = message.lines().findFirst().orElse(message).strip();
        if (line.endsWith("; SQL statement:")) {
            line = line.substring(0, line.length() - "; SQL statement:".length());
        }
        return line;
    }

    /**
     * One value as comparable text: numbers by their value with at most two decimals (65 and 65.00 are the same,
     * an average is rounded to two decimals), date-times to the minute, a missing value as NULL, text as it is.
     */
    static String normalise(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number number) {
            BigDecimal decimal = number instanceof BigDecimal big ? big : new BigDecimal(number.toString());
            decimal = decimal.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
            return decimal.signum() == 0 ? "0" : decimal.toPlainString();
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return MINUTES.format(timestamp.toLocalDateTime());
        }
        if (value instanceof LocalDateTime dateTime) {
            return MINUTES.format(dateTime);
        }
        if (value instanceof OffsetDateTime dateTime) {
            return MINUTES.format(dateTime.toLocalDateTime());
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().toString();
        }
        if (value instanceof LocalDate date) {
            return date.toString();
        }
        return value.toString();
    }

    // ---------------------------------------------------------------- comparing

    private static boolean sameRowsInAnyOrder(List<List<String>> expected, List<List<String>> actual) {
        if (expected.size() != actual.size()) {
            return false;
        }
        List<List<String>> left = new ArrayList<>(actual);
        for (List<String> row : expected) {
            if (!left.remove(row)) {
                return false;
            }
        }
        return true;
    }

    private static int firstDifference(List<List<String>> expected, List<List<String>> actual) {
        int i = 0;
        while (i < expected.size() && i < actual.size() && expected.get(i).equals(actual.get(i))) {
            i++;
        }
        return i;
    }

    private static String rowLines(int at, List<String> expected, List<String> actual) {
        return "\n      row " + (at + 1) + " expected: " + (expected == null ? "(no more rows)" : show(expected))
                + "\n      row " + (at + 1) + " returned: " + (actual == null ? "(no more rows)" : show(actual));
    }

    private static String show(List<String> row) {
        return String.join(" | ", row);
    }

    private static String count(int number, String noun) {
        return number + " " + noun + (number == 1 ? "" : "s");
    }

    private static void fail(String message) {
        throw new AssertionError(message);
    }

    // ---------------------------------------------------------------- files

    private static String read(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + path + ": " + e.getMessage(), e);
        }
    }

    /** The expected rows: one line per row, values separated by commas, text with commas or quotes in double quotes. */
    private static List<List<String>> expectedRows(String id) {
        String resource = "/tickets/stage5/expected/" + id + ".csv";
        String text;
        try (InputStream in = SqlSupport.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("The expected result " + resource + " is missing from the course files.");
            }
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + resource, e);
        }
        List<List<String>> rows = new ArrayList<>();
        for (String line : text.split("\\R")) {
            if (!line.isEmpty()) {
                rows.add(parseCsvLine(line));
            }
        }
        return rows;
    }

    private static List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    value.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    value.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                values.add(value.toString());
                value.setLength(0);
            } else {
                value.append(c);
            }
        }
        values.add(value.toString());
        return values;
    }
}
