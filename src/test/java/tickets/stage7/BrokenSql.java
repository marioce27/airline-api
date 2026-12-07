package tickets.stage7;

import java.util.Locale;

import org.hibernate.resource.jdbc.spi.StatementInspector;

/**
 * Ticket 7.4: sees every SQL statement on its way to the database and spoils the queries on the
 * table flights in one chosen way while a check has a broken version switched on. Otherwise it
 * passes every statement through untouched.
 */
public final class BrokenSql implements StatementInspector {

    @Override
    public String inspect(String sql) {
        String broken = Broken.active();
        if (!broken.startsWith("sql-") || sql == null) {
            return sql;
        }
        String lower = sql.toLowerCase(Locale.ROOT);
        boolean flightsQuery = lower.startsWith("select") && lower.contains(" flights ")
                && !lower.contains("bookings") && !lower.contains("luggage");
        if (!flightsQuery) {
            return sql;
        }
        boolean counts = lower.contains("count(");
        String changed = switch (broken) {
            case "sql-origin" -> sql.replaceAll("(?i)(\\.origin\\)?)\\s*=", "$1<>");
            case "sql-destination" -> sql.replaceAll("(?i)(\\.destination\\)?)\\s*=", "$1<>");
            case "sql-status" -> sql.replaceAll("(?i)(\\.status\\)?)\\s*=", "$1<>");
            case "sql-number" -> sql.replaceAll("(?i)(\\.flight_number\\)?)\\s*=", "$1<>");
            case "sql-order" -> counts ? sql
                    : sql.replaceAll("(?i)\\sorder by\\s.+?(?=\\soffset\\s|\\sfetch\\s|\\slimit\\s|\\sfor update|$)",
                            " order by 1 desc");
            case "sql-size" -> sql.replaceAll("(?i)fetch first \\? rows only", "fetch first (?+1) rows only");
            case "sql-offset" -> sql.replaceAll("(?i)offset \\? rows", "offset (?*0) rows");
            case "sql-count" -> counts ? sql.replaceFirst("(?i)count\\(([^)]*)\\)", "count($1)+1") : sql;
            default -> sql;
        };
        if (!changed.equals(sql)) {
            Broken.FIRED.incrementAndGet();
        }
        return changed;
    }
}
