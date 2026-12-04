package tickets.support;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.TreeSet;

import javax.sql.DataSource;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Assertions;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;

/**
 * Lets a ticket test look into the database of the application with plain SQL, next to the
 * requests it sends. From stage 5 on a feature is only done when the data is really in the tables.
 *
 * The tests use table and column names only, never your Java classes.
 */
public final class Database {

    private final ApplicationContext context;
    private final JdbcTemplate jdbc;

    Database(ApplicationContext context) {
        this.context = context;
        DataSource dataSource = context.getBeanProvider(DataSource.class).getIfAvailable();
        if (dataSource == null) {
            Assertions.fail("The application has no database connection. Reload the Maven project in IntelliJ"
                    + " (the database libraries are in pom.xml) and check spring.datasource.url in"
                    + " application.properties.");
        }
        this.jdbc = new JdbcTemplate(dataSource);
    }

    /** The rows of a query. Column names are in lower case. */
    public List<Map<String, Object>> rows(String sql, Object... args) {
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            for (Map<String, Object> row : jdbc.queryForList(sql, args)) {
                Map<String, Object> lower = new LinkedHashMap<>();
                row.forEach((name, value) -> lower.put(name.toLowerCase(Locale.ROOT), value));
                result.add(lower);
            }
        } catch (DataAccessException e) {
            Assertions.fail("The check ran this SQL on your database: " + sql + "  It failed. The database said: "
                    + reason(e));
        }
        return result;
    }

    /** The values of the first column of a query. */
    public List<Object> column(String sql, Object... args) {
        return rows(sql, args).stream().map(row -> row.values().iterator().next()).toList();
    }

    public long count(String table) {
        return ((Number) column("SELECT COUNT(*) FROM " + table).get(0)).longValue();
    }

    /** Fails with a clear message when the table does not exist. */
    public void expectTable(String table) {
        if (columnsOf(table).isEmpty()) {
            Assertions.fail("The database should have a table named " + table + ", but it has none. The tables are: "
                    + tables() + ".");
        }
    }

    public Set<String> tables() {
        Set<String> names = new TreeSet<>();
        column("SELECT table_name FROM information_schema.tables WHERE UPPER(table_schema) = 'PUBLIC'")
                .forEach(name -> names.add(String.valueOf(name).toLowerCase(Locale.ROOT)));
        return names;
    }

    /** The column names of a table in lower case, or an empty set when there is no such table. */
    public Set<String> columnsOf(String table) {
        Set<String> names = new TreeSet<>();
        column("SELECT column_name FROM information_schema.columns WHERE UPPER(table_schema) = 'PUBLIC'"
                + " AND UPPER(table_name) = UPPER(?)", table)
                .forEach(name -> names.add(String.valueOf(name).toLowerCase(Locale.ROOT)));
        return names;
    }

    /** Runs a statement that must work, for example an INSERT of a correct row. */
    public int run(String what, String sql, Object... args) {
        try {
            return jdbc.update(sql, args);
        } catch (DataAccessException e) {
            return Assertions.fail("The database should accept " + what + ", but it refused. The check ran: " + sql
                    + "  with the values " + List.of(describe(args)) + ". The database said: " + reason(e));
        }
    }

    /** Runs an INSERT that must work and returns the id the database chose for the new row. */
    public long insert(String what, String sql, Object... args) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        try {
            jdbc.update(connection -> {
                PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                for (int i = 0; i < args.length; i++) {
                    statement.setObject(i + 1, args[i]);
                }
                return statement;
            }, keys);
        } catch (DataAccessException e) {
            return Assertions.fail("The database should accept " + what + ", but it refused. The check ran: " + sql
                    + "  with the values " + List.of(describe(args)) + ". The database said: " + reason(e));
        }
        Map<String, Object> generated = keys.getKeyList().isEmpty() ? Map.of() : keys.getKeyList().get(0);
        for (Map.Entry<String, Object> entry : generated.entrySet()) {
            if (entry.getKey().equalsIgnoreCase("id") && entry.getValue() instanceof Number number) {
                return number.longValue();
            }
        }
        return Assertions.fail("When the check inserted " + what + " without an id, the database should have chosen"
                + " the id itself (an identity column named id), but it gave back no id. The check ran: " + sql);
    }

    /**
     * Runs a statement that the database itself must refuse because of a rule of the table
     * (a key or a constraint).
     *
     * @param what    the row or change, for example "a flight without a flight_number"
     * @param because the rule, for example "every flight needs a number"
     */
    public void expectRefused(String what, String because, String sql, Object... args) {
        try {
            jdbc.update(sql, args);
        } catch (DataIntegrityViolationException e) {
            return; // refused by a rule of the table: what we want
        } catch (DataAccessException e) {
            Assertions.fail("The check tried to store " + what + " to see whether the table refuses it. The statement"
                    + " could not be run at all: " + sql + "  The database said: " + reason(e));
        }
        Assertions.fail("The database should refuse " + what + " because " + because
                + ", but it stored the row. The table is missing that rule. The check ran: " + sql
                + "  with the values " + List.of(describe(args)) + ".");
    }

    /**
     * Runs the action and tells how many rows the application turned into objects while it ran.
     * Empty when the application does not use JPA entities.
     */
    public OptionalLong rowsLoadedWhile(Runnable action) {
        EntityManagerFactory factory = context.getBeanProvider(EntityManagerFactory.class).getIfAvailable();
        if (factory == null) {
            action.run();
            return OptionalLong.empty();
        }
        Statistics statistics = factory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        long before = statistics.getEntityLoadCount();
        action.run();
        return OptionalLong.of(statistics.getEntityLoadCount() - before);
    }

    /**
     * Runs the action and tells how many SQL statements the application sent to the database while
     * it ran. Empty when the application does not use JPA.
     */
    public OptionalLong statementsWhile(Runnable action) {
        EntityManagerFactory factory = context.getBeanProvider(EntityManagerFactory.class).getIfAvailable();
        if (factory == null) {
            action.run();
            return OptionalLong.empty();
        }
        Statistics statistics = factory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        long before = statistics.getPrepareStatementCount();
        action.run();
        return OptionalLong.of(statistics.getPrepareStatementCount() - before);
    }

    private static Object[] describe(Object[] args) {
        Object[] shown = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            shown[i] = args[i] == null ? "NULL" : args[i];
        }
        return shown;
    }

    private static String reason(DataAccessException e) {
        Throwable cause = e.getMostSpecificCause();
        String message = String.valueOf(cause.getMessage());
        int end = message.indexOf("; SQL statement");
        return end > 0 ? message.substring(0, end) : message.lines().findFirst().orElse(message);
    }
}
