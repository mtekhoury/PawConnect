package pawconnect.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import pawconnect.db.Database;
import pawconnect.db.QueryResult;
import pawconnect.logic.AdoptionService;
import pawconnect.logic.AgeGroups;

/**
 * Search form for non-expert users. Builds a parameterised SELECT with selection predicates
 * (=, LIKE, BETWEEN) combined by AND (conjunctive) or OR (disjunctive), and shows the generated SQL.
 */
public class AnimalSearchPanel extends JPanel implements Refreshable {

    private final JTextField name = new JTextField(12);
    private final JComboBox<String> species = new JComboBox<>();
    private final JComboBox<String> status = new JComboBox<>(new String[] { "Any", "Available", "On Hold", "Adopted" });
    private final JComboBox<String> sex = new JComboBox<>(new String[] { "Any", "Male", "Female" });
    private final JComboBox<String> ageGroup = new JComboBox<>(new String[] { "Any", "Young", "Adult", "Senior" });
    private final JCheckBox dogs = new JCheckBox("Good with dogs");
    private final JCheckBox cats = new JCheckBox("Good with cats");
    private final JTextField from = new JTextField(9);
    private final JTextField to = new JTextField(9);
    private final JRadioButton all = new JRadioButton("Match ALL conditions (AND)", true);
    private final JRadioButton any = new JRadioButton("Match ANY condition (OR)");
    private final ResultTable results = new ResultTable();
    private final JTextArea sqlView = new JTextArea(3, 40);
    private final JTextArea details = new JTextArea();

    public AnimalSearchPanel() {
        super(new BorderLayout(0, 10));
        setBackground(UI.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));

        JPanel filters = new JPanel(new GridLayout(3, 1, 0, 4));
        filters.setOpaque(false);
        JPanel r1 = row(), r2 = row(), r3 = row();
        r1.add(new JLabel("Name contains")); r1.add(name);
        r1.add(new JLabel("Species")); r1.add(species);
        r1.add(new JLabel("Status")); r1.add(status);
        r1.add(new JLabel("Sex")); r1.add(sex);
        r2.add(new JLabel("Age group")); r2.add(ageGroup);
        r2.add(dogs); r2.add(cats);
        r2.add(new JLabel("Arrived between")); r2.add(from); r2.add(new JLabel("and")); r2.add(to);
        ButtonGroup bg = new ButtonGroup(); bg.add(all); bg.add(any);
        all.setOpaque(false); any.setOpaque(false); dogs.setOpaque(false); cats.setOpaque(false);
        r3.add(all); r3.add(any);
        JButton go = UI.primary("Search");
        JButton clear = UI.button("Clear");
        r3.add(go); r3.add(clear);
        filters.add(r1); filters.add(r2); filters.add(r3);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.header("Find an Animal", "Pick any filters and press Search. Age is computed from date of birth or estimated age."), BorderLayout.NORTH);
        top.add(filters, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        sqlView.setFont(UI.MONO);
        sqlView.setEditable(false);
        sqlView.setLineWrap(true);
        sqlView.setBackground(new Color(0xFB, 0xFA, 0xF9));
        details.setEditable(false);
        details.setFont(UI.BODY);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(results), new JScrollPane(details));
        split.setResizeWeight(0.72);
        add(split, BorderLayout.CENTER);
        JScrollPane sqlScroll = new JScrollPane(sqlView);
        sqlScroll.setBorder(BorderFactory.createTitledBorder("Generated SQL"));
        add(sqlScroll, BorderLayout.SOUTH);

        go.addActionListener(e -> search());
        clear.addActionListener(e -> {
            name.setText(""); from.setText(""); to.setText("");
            species.setSelectedIndex(0); status.setSelectedIndex(0); sex.setSelectedIndex(0); ageGroup.setSelectedIndex(0);
            dogs.setSelected(false); cats.setSelected(false); all.setSelected(true);
            search();
        });
        results.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showDetails(); });
    }

    private static JPanel row() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        p.setOpaque(false);
        return p;
    }

    @Override
    public void refresh() {
        try {
            Object sel = species.getSelectedItem();
            species.removeAllItems();
            species.addItem("Any");
            for (Object[] r : Database.query("SELECT DISTINCT species FROM ANIMAL ORDER BY species").rows) species.addItem((String) r[0]);
            if (sel != null) species.setSelectedItem(sel);
            search();
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void search() {
        try {
            List<String> conds = new ArrayList<>();
            List<Object> params = new ArrayList<>();
            if (!name.getText().isBlank()) { conds.add("name LIKE ?"); params.add("%" + name.getText().trim() + "%"); }
            if (!"Any".equals(species.getSelectedItem()) && species.getSelectedItem() != null) { conds.add("species = ?"); params.add(species.getSelectedItem()); }
            if (!"Any".equals(status.getSelectedItem())) { conds.add("adoption_status = ?"); params.add(status.getSelectedItem()); }
            if (!"Any".equals(sex.getSelectedItem())) { conds.add("sex = ?"); params.add(sex.getSelectedItem()); }
            if (dogs.isSelected()) conds.add("good_with_dogs = 1");
            if (cats.isSelected()) conds.add("good_with_cats = 1");
            LocalDate f = UI.parseDate("'Arrived from'", from.getText(), false);
            LocalDate t = UI.parseDate("'Arrived to'", to.getText(), false);
            if (f != null || t != null) {
                conds.add("arrival_date BETWEEN ? AND ?");
                params.add(f == null ? LocalDate.of(1900, 1, 1) : f);
                params.add(t == null ? LocalDate.of(9999, 12, 31) : t);
            }
            String sql = "SELECT animal_ID, name, species, breed, sex, color, date_of_birth, estimated_age, arrival_date, "
                    + "adoption_status, good_with_dogs, good_with_cats FROM ANIMAL"
                    + (conds.isEmpty() ? "" : " WHERE " + String.join(any.isSelected() ? " OR " : " AND ", conds))
                    + " ORDER BY name";
            sqlView.setText(sql + (params.isEmpty() ? "" : "\n-- parameters: " + params));

            List<String> cols = List.of("animal_ID", "Name", "Species", "Breed", "Sex", "Color", "Age", "Age group",
                    "Status", "Dogs", "Cats");
            String wanted = (String) ageGroup.getSelectedItem();
            boolean ageFilter = !"Any".equals(wanted);
            boolean orMode = any.isSelected();
            if (ageFilter) sqlView.append("\n-- age group '" + wanted + "' is computed in Java and combined with "
                    + (orMode ? "OR" : "AND"));

            // SQL part
            java.util.Set<Object> sqlMatches = new java.util.HashSet<>();
            if (!(orMode && ageFilter && conds.isEmpty()))
                for (Object[] r : Database.query(sql, params.toArray()).rows) sqlMatches.add(r[0]);

            // Java part (age group), evaluated over all animals
            QueryResult every = Database.query("SELECT animal_ID, name, species, breed, sex, color, date_of_birth, estimated_age, "
                    + "arrival_date, adoption_status, good_with_dogs, good_with_cats FROM ANIMAL ORDER BY name");
            List<Object[]> rows = new ArrayList<>();
            LocalDate today = LocalDate.now();
            for (Object[] r : every.rows) {
                Integer months = AgeGroups.ageInMonths((LocalDate) r[6], r[7] == null ? null : ((Number) r[7]).intValue(), (LocalDate) r[8], today);
                String group = AgeGroups.group(months);
                boolean ageOk = ageFilter && wanted.equals(group);
                boolean inSql = sqlMatches.contains(r[0]);
                boolean keep;
                if (!ageFilter) keep = inSql;
                else if (orMode) keep = ageOk || (inSql && !conds.isEmpty());
                else keep = inSql && ageOk;
                if (keep) rows.add(new Object[] { r[0], r[1], r[2], r[3], r[4], r[5], AgeGroups.describe(months),
                        group == null ? "Unknown" : group, r[9], yn(r[10]), yn(r[11]) });
            }
            results.setData(new QueryResult(cols, rows));
            details.setText(rows.size() + " animal(s) found.\n\nSelect a row to see medical, vaccination and bonding details.");
        } catch (UI.InputException ex) {
            UI.error(this, ex.getMessage());
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private static String yn(Object o) {
        return o == null ? "Unknown" : ((Number) o).intValue() == 1 ? "Yes" : "No";
    }

    private void showDetails() {
        Object id = results.selected("animal_ID");
        if (id == null) return;
        try {
            int animalId = ((Number) id).intValue();
            StringBuilder sb = new StringBuilder();
            sb.append(results.selected("Name")).append("  (#").append(animalId).append(")\n");
            sb.append(results.selected("Species")).append(" · ").append(results.selected("Age")).append(" · ")
              .append(results.selected("Status")).append("\n\n");
            String partner = AdoptionService.bondedPartner(animalId);
            if (partner != null) sb.append("BONDED WITH: ").append(partner).append("\n\n");
            sb.append("Medical records:\n");
            QueryResult m = Database.query("SELECT record_date, record_type, diagnosis, treatment, notes FROM MEDICAL_RECORD WHERE animal_ID=? ORDER BY record_date", animalId);
            if (m.isEmpty()) sb.append("  none\n");
            for (Object[] r : m.rows) sb.append("  ").append(r[0]).append("  ").append(r[1])
                    .append(r[2] == null ? "" : " - " + r[2]).append(r[3] == null ? "" : " / " + r[3])
                    .append(r[4] == null ? "" : " (" + r[4] + ")").append('\n');
            sb.append("\nVaccinations:\n");
            QueryResult v = Database.query("SELECT vaccine_name, date_given, next_due_date FROM VACCINATION WHERE animal_ID=? ORDER BY date_given", animalId);
            if (v.isEmpty()) sb.append("  none\n");
            for (Object[] r : v.rows) sb.append("  ").append(r[0]).append(" given ").append(r[1])
                    .append(r[2] == null ? "" : ", next due " + r[2]).append('\n');
            sb.append("\nApplications:\n");
            QueryResult a = Database.query("SELECT P.application_ID, CONCAT(D.first_Name,' ',D.last_Name), P.status FROM ADOPTION_APPLICATION P, ADOPTER D "
                    + "WHERE P.adopter_ID=D.adopter_ID AND P.animal_ID=? ORDER BY P.application_date", animalId);
            if (a.isEmpty()) sb.append("  none\n");
            for (Object[] r : a.rows) sb.append("  #").append(r[0]).append(" ").append(r[1]).append(" - ").append(r[2]).append('\n');
            details.setText(sb.toString());
            details.setCaretPosition(0);
        } catch (Exception ex) {
            details.setText(Database.friendly(ex));
        }
    }
}
