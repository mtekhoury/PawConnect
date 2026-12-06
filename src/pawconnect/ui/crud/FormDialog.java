package pawconnect.ui.crud;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import pawconnect.db.Database;
import pawconnect.db.QueryResult;
import pawconnect.ui.UI;

/** Modal add/edit form generated from a TableSpec. */
public class FormDialog extends JDialog {

    /** Combo entry: database value + label shown to the user. */
    public static final class Item {
        public final Object id;
        public final String label;
        public Item(Object id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label; }
        @Override public boolean equals(Object o) { return o instanceof Item i && Objects.equals(id, i.id); }
        @Override public int hashCode() { return Objects.hashCode(id); }
    }

    private final TableSpec spec;
    private final boolean editing;
    private final Map<Field, JComponent> inputs = new LinkedHashMap<>();
    private Map<String, Object> result;

    public FormDialog(Component parent, TableSpec spec, Map<String, Object> current, Object autoId) throws Exception {
        super(SwingUtilities.getWindowAncestor(parent), (current == null ? "Add " : "Edit ") + singular(spec.title),
                ModalityType.APPLICATION_MODAL);
        this.spec = spec;
        this.editing = current != null;

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        int row = 0;

        if (spec.autoId) {
            addRow(form, g, row++, "ID", new JLabel(editing ? String.valueOf(current.get(spec.pkColumns[0])) : autoId + " (new)"), null);
        }
        for (Field f : spec.fields) {
            JComponent c = build(f);
            if (f.pk && editing) c.setEnabled(false);
            inputs.put(f, c);
            if (current != null) setValue(f, c, current.get(f.column));
            addRow(form, g, row++, f.label + (f.required ? " *" : ""), c, f.hint);
        }

        JButton save = UI.primary("Save");
        JButton cancel = UI.button("Cancel");
        save.addActionListener(e -> onSave());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JLabel req = new JLabel("* required");
        req.setForeground(UI.TEXT_MUTED);
        buttons.add(req);
        buttons.add(cancel);
        buttons.add(save);
        getRootPane().setDefaultButton(save);

        JScrollPane sp = new JScrollPane(form);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        getContentPane().add(sp, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        pack();
        setSize(Math.max(getWidth(), 520), Math.min(getHeight(), 680));
        setLocationRelativeTo(parent);
    }

    /** Shows the dialog; returns column→value of the saved form, or null if cancelled. */
    public Map<String, Object> showDialog() {
        setVisible(true);
        return result;
    }

    private static String singular(String title) {
        switch (title) {
            case "Applications & Adoptions": return "Application";
            case "Meet & Greets": return "Meet & Greet";
            case "Volunteer Hours": return "Volunteer Hours Entry";
            case "Activities": return "Activity";
            default: return title.endsWith("s") ? title.substring(0, title.length() - 1) : title;
        }
    }

    private void addRow(JPanel p, GridBagConstraints g, int row, String label, JComponent c, String hint) {
        g.gridx = 0; g.gridy = row; g.weightx = 0; g.fill = GridBagConstraints.NONE;
        g.anchor = c instanceof JScrollPane ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
        p.add(new JLabel(label), g);
        g.gridx = 1; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
        p.add(c, g);
        if (hint != null) {
            g.gridx = 2; g.weightx = 0; g.fill = GridBagConstraints.NONE;
            JLabel h = new JLabel(hint);
            h.setForeground(UI.TEXT_MUTED);
            p.add(h, g);
        }
    }

    private JComponent build(Field f) throws Exception {
        switch (f.kind) {
            case LONGTEXT: {
                JTextArea a = new JTextArea(3, 28);
                a.setLineWrap(true);
                a.setWrapStyleWord(true);
                return new JScrollPane(a);
            }
            case BOOL: return new JCheckBox();
            case TRIBOOL: return new JComboBox<>(new Item[] {
                    new Item(null, "Unknown"), new Item(1, "Yes"), new Item(0, "No") });
            case CHOICE: {
                JComboBox<Item> cb = new JComboBox<>();
                if (!f.required) cb.addItem(new Item(null, "(not specified)"));
                for (String o : f.options) cb.addItem(new Item(o, o));
                cb.setEditable(f.editableChoice);
                return cb;
            }
            case FK: {
                JComboBox<Item> cb = new JComboBox<>();
                if (!f.required) cb.addItem(new Item(null, "(none)"));
                QueryResult r = Database.query(f.lookupSql);
                for (Object[] row : r.rows) cb.addItem(new Item(row[0], String.valueOf(row[1])));
                return cb;
            }
            default: {
                JTextField t = new JTextField(f.kind == Field.Kind.INT || f.kind == Field.Kind.DECIMAL ? 10 : 28);
                if (!editing && f.kind == Field.Kind.DATE && f.required) t.setText(LocalDate.now().toString());
                return t;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void setValue(Field f, JComponent c, Object v) {
        switch (f.kind) {
            case LONGTEXT -> ((JTextArea) ((JScrollPane) c).getViewport().getView()).setText(v == null ? "" : v.toString());
            case BOOL -> ((JCheckBox) c).setSelected(v != null && ((Number) v).intValue() == 1);
            case TRIBOOL, CHOICE, FK -> {
                JComboBox<Item> cb = (JComboBox<Item>) c;
                Object key = v instanceof Number n && f.kind == Field.Kind.TRIBOOL ? (Object) n.intValue() : v;
                Item it = new Item(key, String.valueOf(key));
                boolean found = false;
                for (int i = 0; i < cb.getItemCount(); i++)
                    if (cb.getItemAt(i).equals(it)) { cb.setSelectedIndex(i); found = true; break; }
                if (!found && v != null) { cb.addItem(it); cb.setSelectedItem(it); }
            }
            default -> ((JTextField) c).setText(UI.format(v));
        }
    }

    @SuppressWarnings("unchecked")
    private Object getValue(Field f, JComponent c) throws UI.InputException {
        switch (f.kind) {
            case LONGTEXT: {
                String s = ((JTextArea) ((JScrollPane) c).getViewport().getView()).getText().trim();
                if (s.isEmpty() && f.required) throw new UI.InputException(f.label + " is required.");
                return s.isEmpty() ? null : s;
            }
            case BOOL: return ((JCheckBox) c).isSelected() ? 1 : 0;
            case TRIBOOL: case FK: case CHOICE: {
                JComboBox<Item> cb = (JComboBox<Item>) c;
                Object sel = cb.isEditable() ? cb.getEditor().getItem() : cb.getSelectedItem();
                Object v;
                if (sel instanceof Item it) v = it.id;
                else v = sel == null || sel.toString().isBlank() || sel.toString().equals("(not specified)") ? null : sel.toString().trim();
                if (v == null && f.required) throw new UI.InputException(f.label + " is required.");
                return v;
            }
            case INT: return UI.parseInt(f.label, ((JTextField) c).getText(), f.required);
            case DECIMAL: return UI.parseDecimal(f.label, ((JTextField) c).getText(), f.required);
            case DATE: return UI.parseDate(f.label, ((JTextField) c).getText(), f.required);
            case DATETIME: return UI.parseDateTime(f.label, ((JTextField) c).getText(), f.required);
            default: {
                String s = ((JTextField) c).getText().trim();
                if (s.isEmpty() && f.required) throw new UI.InputException(f.label + " is required.");
                return s.isEmpty() ? null : s;
            }
        }
    }

    private void onSave() {
        try {
            Map<String, Object> values = new LinkedHashMap<>();
            for (Map.Entry<Field, JComponent> e : inputs.entrySet())
                values.put(e.getKey().column, getValue(e.getKey(), e.getValue()));
            if (spec.beforeSave != null) spec.beforeSave.apply(values);
            result = values;
            dispose();
        } catch (UI.InputException ex) {
            UI.error(this, ex.getMessage());
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }
}
