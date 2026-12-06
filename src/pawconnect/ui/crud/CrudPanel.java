package pawconnect.ui.crud;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import pawconnect.db.Database;
import pawconnect.db.QueryResult;
import pawconnect.ui.Refreshable;
import pawconnect.ui.ResultTable;
import pawconnect.ui.UI;

/**
 * Generic list + add / edit / delete screen for one table (Chapter 5 INSERT, UPDATE, DELETE through the GUI).
 * Screens can add extra buttons that act on the selected row.
 */
public class CrudPanel extends JPanel implements Refreshable {

    /** Action on the selected row; receives the selected key values in pkColumns order. */
    public interface RowAction { void run(Object[] key) throws Exception; }

    protected final TableSpec spec;
    protected final ResultTable table = new ResultTable();
    private final JLabel status = new JLabel(" ");
    private final JTextField search = new JTextField(18);
    private final JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));

    public CrudPanel(TableSpec spec) {
        super(new BorderLayout());
        this.spec = spec;
        setBackground(UI.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.header(spec.title, spec.subtitle), BorderLayout.NORTH);

        toolbar.setOpaque(false);
        toolbar.add(new JLabel("Search:"));
        toolbar.add(search);
        if (spec.allowInsert) toolbar.add(action("Add", this::onAdd, true));
        if (spec.allowEdit) toolbar.add(action("Edit", this::onEdit, false));
        if (spec.allowDelete) toolbar.add(action("Delete", this::onDelete, false));
        toolbar.add(action("Refresh", this::refresh, false));
        top.add(toolbar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(new java.awt.Color(0xDD, 0xD8, 0xD5)));
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(10, 0, 6, 0));
        center.add(sp);
        add(center, BorderLayout.CENTER);
        status.setForeground(UI.TEXT_MUTED);
        add(status, BorderLayout.SOUTH);

        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && spec.allowEdit) onEdit();
            }
        });
    }

    private JButton action(String label, Runnable r, boolean primary) {
        JButton b = primary ? UI.primary(label) : UI.button(label);
        b.addActionListener(e -> r.run());
        return b;
    }

    /** Adds a button that works on the selected row and refreshes the list afterwards. */
    public void addRowAction(String label, RowAction action) {
        JButton b = UI.button(label);
        b.addActionListener(e -> {
            Object[] key = selectedKey();
            if (key == null) { UI.error(this, "Select a row first."); return; }
            try { action.run(key); refresh(); }
            catch (Exception ex) { UI.error(this, ex); }
        });
        toolbar.add(b);
    }

    /** Adds a button that does not need a selected row. */
    public void addAction(String label, Runnable r) {
        toolbar.add(action(label, r, false));
    }

    private void applyFilter() {
        table.filter(search.getText());
        status.setText(table.getRowCount() + " of " + table.getData().rows.size() + " rows");
    }

    @Override
    public void refresh() {
        try {
            table.setData(Database.query(spec.listSql));
            applyFilter();
        } catch (Exception ex) {
            status.setText("Could not load: " + Database.friendly(ex));
        }
    }

    protected Object[] selectedKey() {
        if (table.getSelectedRow() < 0) return null;
        Object[] key = new Object[spec.pkColumns.length];
        for (int i = 0; i < key.length; i++) key[i] = table.selected(spec.pkColumns[i]);
        return key;
    }

    private String where() {
        List<String> parts = new ArrayList<>();
        for (String c : spec.pkColumns) parts.add(c + "=?");
        return String.join(" AND ", parts);
    }

    // ---------------------------------------------------------------- actions

    private void onAdd() {
        try {
            Object nextId = spec.autoId ? Database.nextId(spec.table, spec.pkColumns[0]) : null;
            Map<String, Object> v = new FormDialog(this, spec, null, nextId).showDialog();
            if (v == null) return;
            Database.inTransaction(c -> {
                List<String> cols = new ArrayList<>();
                List<Object> vals = new ArrayList<>();
                if (spec.autoId) {
                    cols.add(spec.pkColumns[0]);
                    vals.add(Database.nextId(spec.table, spec.pkColumns[0]));
                }
                for (Map.Entry<String, Object> e : v.entrySet()) { cols.add(e.getKey()); vals.add(e.getValue()); }
                String sql = "INSERT INTO " + spec.table + " (" + String.join(",", cols) + ") VALUES ("
                        + String.join(",", java.util.Collections.nCopies(cols.size(), "?")) + ")";
                run(sql, vals);
                return null;
            });
            refresh();
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void onEdit() {
        Object[] key = selectedKey();
        if (key == null) { UI.error(this, "Select a row to edit."); return; }
        try {
            QueryResult r = Database.query("SELECT * FROM " + spec.table + " WHERE " + where(), key);
            if (r.isEmpty()) { refresh(); return; }
            Map<String, Object> current = new HashMap<>();
            for (int i = 0; i < r.columns.size(); i++) current.put(r.columns.get(i), r.rows.get(0)[i]);
            for (Field f : spec.fields) // case-insensitive column match
                for (String col : r.columns) if (col.equalsIgnoreCase(f.column)) current.put(f.column, current.get(col));
            for (String pk : spec.pkColumns)
                for (String col : r.columns) if (col.equalsIgnoreCase(pk)) current.put(pk, current.get(col));

            Map<String, Object> v = new FormDialog(this, spec, current, null).showDialog();
            if (v == null) return;
            List<String> sets = new ArrayList<>();
            List<Object> vals = new ArrayList<>();
            for (Field f : spec.fields) {
                if (f.pk) continue;
                sets.add(f.column + "=?");
                vals.add(v.get(f.column));
            }
            for (Object k : key) vals.add(k);
            Database.update("UPDATE " + spec.table + " SET " + String.join(",", sets) + " WHERE " + where(), vals.toArray());
            refresh();
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void onDelete() {
        Object[] key = selectedKey();
        if (key == null) { UI.error(this, "Select a row to delete."); return; }
        if (!UI.confirm(this, "Delete the selected " + spec.title.toLowerCase() + " record "
                + java.util.Arrays.toString(key) + "?\nThis cannot be undone.")) return;
        try {
            Database.update("DELETE FROM " + spec.table + " WHERE " + where(), key);
            refresh();
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private static void run(String sql, List<Object> vals) throws Exception {
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            for (int i = 0; i < vals.size(); i++) {
                Object p = vals.get(i);
                if (p == null) ps.setNull(i + 1, java.sql.Types.NULL);
                else if (p instanceof java.time.LocalDate d) ps.setDate(i + 1, java.sql.Date.valueOf(d));
                else if (p instanceof java.time.LocalDateTime t) ps.setTimestamp(i + 1, java.sql.Timestamp.valueOf(t));
                else ps.setObject(i + 1, p);
            }
            ps.executeUpdate();
        }
    }
}
