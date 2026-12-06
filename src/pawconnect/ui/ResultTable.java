package pawconnect.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;

import pawconnect.db.QueryResult;

/** Read-only, sortable, filterable JTable backed by a QueryResult. */
public class ResultTable extends JTable {

    private QueryResult data = new QueryResult(java.util.List.of(), java.util.List.of());
    private final Model model = new Model();
    private final TableRowSorter<Model> sorter = new TableRowSorter<>(model);

    public ResultTable() {
        setModel(model);
        setRowSorter(sorter);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setRowHeight(26);
        setFont(UI.BODY);
        setFillsViewportHeight(true);
        setShowVerticalLines(false);
        setGridColor(new Color(0xE4, 0xE0, 0xDE));
        setAutoCreateRowSorter(false);
        getTableHeader().setFont(UI.BODY.deriveFont(Font.BOLD));
        getTableHeader().setReorderingAllowed(false);
        setDefaultRenderer(Object.class, new Renderer());
    }

    public void setData(QueryResult r) {
        this.data = r;
        model.fireTableStructureChanged();
        for (int i = 0; i < getColumnCount(); i++) {
            TableColumn c = getColumnModel().getColumn(i);
            c.setCellRenderer(new Renderer());
            int w = Math.max(70, Math.min(260, r.columns.get(i).length() * 9 + 30));
            for (int row = 0; row < Math.min(50, r.rows.size()); row++) {
                Object v = r.rows.get(row)[i];
                if (v != null) w = Math.max(w, Math.min(320, UI.format(v).length() * 8 + 20));
            }
            c.setPreferredWidth(w);
        }
    }

    public QueryResult getData() { return data; }

    /** Case-insensitive text filter across all columns. */
    public void filter(String text) {
        if (text == null || text.isBlank()) sorter.setRowFilter(null);
        else sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text.trim())));
    }

    /** Value of a column (by name) in the selected row, or null if nothing is selected. */
    public Object selected(String column) {
        int v = getSelectedRow();
        if (v < 0) return null;
        int idx = data.indexOf(column);
        return idx < 0 ? null : data.rows.get(convertRowIndexToModel(v))[idx];
    }

    public Object[] selectedRow() {
        int v = getSelectedRow();
        return v < 0 ? null : data.rows.get(convertRowIndexToModel(v));
    }

    private class Model extends AbstractTableModel {
        @Override public int getRowCount() { return data.rows.size(); }
        @Override public int getColumnCount() { return data.columns.size(); }
        @Override public String getColumnName(int c) { return data.columns.get(c); }
        @Override public Object getValueAt(int r, int c) { return data.rows.get(r)[c]; }
        @Override public Class<?> getColumnClass(int c) {
            for (Object[] row : data.rows) if (row[c] != null) return row[c].getClass();
            return Object.class;
        }
    }

    private static class Renderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, UI.format(v), sel, focus, r, c);
            setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 8, 0, 8));
            setHorizontalAlignment(v instanceof Number ? JLabel.RIGHT : JLabel.LEFT);
            if (!sel) setBackground(r % 2 == 0 ? Color.WHITE : new Color(0xFA, 0xF7, 0xF6));
            if (v == null && !sel) { setText("—"); setForeground(new Color(0xB0, 0xB0, 0xB0)); }
            else if (!sel) setForeground(Color.BLACK);
            String s = v == null ? "" : v.toString();
            if (!sel && (s.equals("Available") || s.equals("Approved"))) setForeground(new Color(0x1E, 0x7B, 0x34));
            if (!sel && (s.equals("Adopted") || s.equals("Declined"))) setForeground(UI.RED);
            if (!sel && (s.equals("On Hold") || s.equals("Under Review"))) setForeground(new Color(0xB2, 0x6A, 0x00));
            return this;
        }
    }
}
