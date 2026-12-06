package pawconnect.db;

import java.util.List;

/** Column names plus rows of a SELECT, detached from the JDBC ResultSet. */
public final class QueryResult {
    public final List<String> columns;
    public final List<Object[]> rows;

    public QueryResult(List<String> columns, List<Object[]> rows) {
        this.columns = columns;
        this.rows = rows;
    }

    public int indexOf(String column) {
        for (int i = 0; i < columns.size(); i++)
            if (columns.get(i).equalsIgnoreCase(column)) return i;
        return -1;
    }

    public Object get(int row, String column) {
        int i = indexOf(column);
        return i < 0 ? null : rows.get(row)[i];
    }

    public boolean isEmpty() { return rows.isEmpty(); }
}
