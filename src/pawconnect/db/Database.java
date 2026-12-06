package pawconnect.db;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Central JDBC access point for PawConnect.
 * All statements that take user input go through PreparedStatement (no string concatenation of values).
 */
public final class Database {

    private static Connection conn;
    private static String connectedUrl = "";

    private Database() { }

    /** Opens the single application-wide connection (MySQL Connector/J). */
    public static void connect(String host, int port, String schema, String user, String password) throws SQLException {
        String url = "jdbc:mysql://" + host + ":" + port + "/" + schema
                + "?useSSL=false&allowPublicKeyRetrieval=true";
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver not found.\n"
                    + "Add mysql-connector-j-x.x.x.jar to the project's build path (see README).", e);
        }
        close();
        conn = DriverManager.getConnection(url, user, password);
        conn.setAutoCommit(true);
        connectedUrl = host + ":" + port + "/" + schema + " as " + user;
    }

    public static String description() { return connectedUrl; }

    public static Connection get() throws SQLException {
        if (conn == null || conn.isClosed()) throw new SQLException("Not connected to the database.");
        return conn;
    }

    public static void close() {
        try { if (conn != null) conn.close(); } catch (SQLException ignored) { }
        conn = null;
    }

    // ------------------------------------------------------------------ queries

    /** Runs a SELECT and returns column names and rows. */
    public static QueryResult query(String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = get().prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return read(rs);
            }
        }
    }

    /** Runs INSERT / UPDATE / DELETE and returns the number of affected rows. */
    public static int update(String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = get().prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    /** Returns the first column of the first row, or null. */
    public static Object scalar(String sql, Object... params) throws SQLException {
        QueryResult r = query(sql, params);
        return r.rows.isEmpty() ? null : r.rows.get(0)[0];
    }

    public static int intScalar(String sql, Object... params) throws SQLException {
        Object o = scalar(sql, params);
        return o == null ? 0 : ((Number) o).intValue();
    }

    /** The schema assigns IDs explicitly (no AUTO_INCREMENT), so the application computes MAX+1. */
    public static int nextId(String table, String idColumn) throws SQLException {
        return intScalar("SELECT COALESCE(MAX(" + idColumn + "),0)+1 FROM " + table) ;
    }

    /** Executes arbitrary SQL typed by an expert user (SQL console). */
    public static Object executeRaw(String sql) throws SQLException {
        try (Statement st = get().createStatement()) {
            boolean hasResult = st.execute(sql);
            if (hasResult) {
                try (ResultSet rs = st.getResultSet()) { return read(rs); }
            }
            return st.getUpdateCount();
        }
    }

    // ------------------------------------------------------------- transactions

    @FunctionalInterface
    public interface Work<T> { T run(Connection c) throws Exception; }

    /** Runs work as one transaction: COMMIT on success, ROLLBACK on any failure. */
    public static <T> T inTransaction(Work<T> work) throws Exception {
        Connection c = get();
        c.setAutoCommit(false);
        try {
            T result = work.run(c);
            c.commit();
            return result;
        } catch (Exception e) {
            try { c.rollback(); } catch (SQLException ignored) { }
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            int idx = i + 1;
            if (p == null) ps.setNull(idx, Types.NULL);
            else if (p instanceof LocalDate d) ps.setDate(idx, java.sql.Date.valueOf(d));
            else if (p instanceof LocalDateTime t) ps.setTimestamp(idx, java.sql.Timestamp.valueOf(t));
            else if (p instanceof Boolean b) ps.setInt(idx, b ? 1 : 0);
            else if (p instanceof BigDecimal bd) ps.setBigDecimal(idx, bd);
            else ps.setObject(idx, p);
        }
    }

    private static QueryResult read(ResultSet rs) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int n = md.getColumnCount();
        List<String> cols = new ArrayList<>();
        for (int i = 1; i <= n; i++) cols.add(md.getColumnLabel(i));
        List<Object[]> rows = new ArrayList<>();
        while (rs.next()) {
            Object[] row = new Object[n];
            for (int i = 1; i <= n; i++) {
                Object v = rs.getObject(i);
                if (v instanceof java.sql.Date d) v = d.toLocalDate();
                else if (v instanceof java.sql.Timestamp t) v = t.toLocalDateTime();
                row[i - 1] = v;
            }
            rows.add(row);
        }
        return new QueryResult(cols, rows);
    }

    /** Translates MySQL error codes into messages a non-expert user can understand. */
    public static String friendly(Throwable t) {
        if (t instanceof SQLException e) {
            String m = e.getMessage() == null ? "" : e.getMessage();
            switch (e.getErrorCode()) {
                case 1062: return "This record already exists (duplicate key).\n\n" + m;
                case 1451: return "This record cannot be deleted or changed because other records refer to it "
                        + "(e.g. applications, medical records or vaccinations).\n\n" + m;
                case 1452: return "The referenced record does not exist (foreign key violation).\n\n" + m;
                case 3819: return "The data breaks a business rule of the database (CHECK constraint).\n\n" + m;
                case 1048: return "A required field is empty.\n\n" + m;
                case 1406: return "One of the values is too long for its field.\n\n" + m;
                case 1292: return "A date or number has an invalid format.\n\n" + m;
                case 1369: return "The change violates the view's WITH CHECK OPTION.\n\n" + m;
                case 1045: return "Access denied: check the MySQL user name and password.";
                case 1049: return "The database does not exist. Run sql/PawConnect.sql first.";
                case 0:
                    if (m.contains("Communications link failure"))
                        return "Cannot reach the MySQL server. Is it running on that host and port?";
                    return m;
                default: return m;
            }
        }
        return t.getMessage() == null ? t.toString() : t.getMessage();
    }
}
