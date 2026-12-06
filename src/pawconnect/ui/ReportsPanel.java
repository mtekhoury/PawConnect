package pawconnect.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;

import pawconnect.db.Database;
import pawconnect.db.QueryResult;

/** Ready-made reports covering the query types of Chapters 5 and 6, with the SQL shown next to the result. */
public class ReportsPanel extends JPanel implements Refreshable {

    private record Report(String group, String title, String sql) {
        @Override public String toString() { return title; }
    }

    private static final Report[] REPORTS = {
        new Report("Selection & projection", "Available animals (name, species)",
            "SELECT name, species FROM ANIMAL WHERE adoption_status='Available' ORDER BY animal_ID"),
        new Report("Selection & projection", "Available cats that are good with dogs (AND)",
            "SELECT * FROM ANIMAL WHERE species='Cat' AND good_with_dogs=1 AND adoption_status='Available'"),
        new Report("Selection & projection", "Cats or adopted animals (OR)",
            "SELECT * FROM ANIMAL WHERE species='Cat' OR adoption_status='Adopted'"),
        new Report("Selection & projection", "Distinct species",
            "SELECT DISTINCT species FROM ANIMAL"),
        new Report("Selection & projection", "Names starting with O (LIKE)",
            "SELECT * FROM ANIMAL WHERE name LIKE 'O%'"),
        new Report("Selection & projection", "Applications Oct-Nov 2026 (BETWEEN)",
            "SELECT * FROM ADOPTION_APPLICATION WHERE application_date BETWEEN '2026-10-01' AND '2026-11-30'"),
        new Report("Selection & projection", "Cats and dogs (IN)",
            "SELECT * FROM ANIMAL WHERE species IN ('Cat','Dog')"),
        new Report("Selection & projection", "Unknown date of birth (IS NULL)",
            "SELECT * FROM ANIMAL WHERE date_of_birth IS NULL"),

        new Report("Aggregation & grouping", "Animals per species (GROUP BY)",
            "SELECT species, COUNT(*) AS total FROM ANIMAL GROUP BY species ORDER BY species"),
        new Report("Aggregation & grouping", "Adoption fee statistics",
            "SELECT SUM(adoption_fee) AS total_fees, AVG(adoption_fee) AS average_fee, MIN(adoption_fee) AS minimum_fee, "
          + "MAX(adoption_fee) AS maximum_fee FROM ADOPTION_APPLICATION"),
        new Report("Aggregation & grouping", "Volunteers with 4+ hours (HAVING)",
            "SELECT V.volunteer_ID, V.first_Name, V.last_Name, SUM(S.hours_worked) AS total_hours FROM VOLUNTEER V, VOLUNTEER_ASSIGNMENT S "
          + "WHERE V.volunteer_ID=S.volunteer_ID GROUP BY V.volunteer_ID, V.first_Name, V.last_Name HAVING SUM(S.hours_worked)>=4"),
        new Report("Aggregation & grouping", "Applications per status",
            "SELECT status, COUNT(*) AS applications FROM ADOPTION_APPLICATION GROUP BY status ORDER BY applications DESC"),

        new Report("Nested queries", "Fees at or above average",
            "SELECT * FROM ADOPTION_APPLICATION WHERE adoption_fee >= (SELECT AVG(adoption_fee) FROM ADOPTION_APPLICATION)"),
        new Report("Nested queries", "Animals with no application (NOT IN)",
            "SELECT * FROM ANIMAL WHERE animal_ID NOT IN (SELECT animal_ID FROM ADOPTION_APPLICATION)"),
        new Report("Nested queries", "Longest assignment (>= ALL)",
            "SELECT * FROM VOLUNTEER_ASSIGNMENT WHERE hours_worked >= ALL (SELECT hours_worked FROM VOLUNTEER_ASSIGNMENT)"),
        new Report("Nested queries", "Above the shortest assignment (> ANY)",
            "SELECT * FROM VOLUNTEER_ASSIGNMENT WHERE hours_worked > ANY (SELECT hours_worked FROM VOLUNTEER_ASSIGNMENT)"),

        new Report("Joins & set operations", "Activities with assignments (NATURAL JOIN)",
            "SELECT activity_ID, activity_name, volunteer_ID, hours_worked FROM VOLUNTEER_ACTIVITY NATURAL JOIN VOLUNTEER_ASSIGNMENT"),
        new Report("Joins & set operations", "Animals with medical records (LEFT OUTER JOIN)",
            "SELECT A.animal_ID, A.name, M.record_type, M.diagnosis FROM ANIMAL A LEFT OUTER JOIN MEDICAL_RECORD M ON A.animal_ID=M.animal_ID"),
        new Report("Joins & set operations", "All contacts: adopters UNION volunteers",
            "SELECT first_Name, last_Name, email FROM ADOPTER UNION SELECT first_Name, last_Name, email FROM VOLUNTEER"),
        new Report("Joins & set operations", "Bonded pairs (self join)",
            "SELECT B.pair_ID, A1.name AS first_animal, A2.name AS second_animal, B.bond_notes FROM BONDED_PAIR B, ANIMAL A1, ANIMAL A2 "
          + "WHERE B.animal_1_ID=A1.animal_ID AND B.animal_2_ID=A2.animal_ID"),
        new Report("Joins & set operations", "Meet & greet schedule (3-table join)",
            "SELECT M.scheduled_at, A.name, D.first_Name, D.last_Name, M.meeting_type, M.outcome FROM MEET_AND_GREET M, ANIMAL A, ADOPTER D "
          + "WHERE M.animal_ID=A.animal_ID AND M.adopter_ID=D.adopter_ID ORDER BY M.scheduled_at"),
        new Report("Joins & set operations", "Vaccinations due within a year",
            "SELECT A.name, V.vaccine_name, V.next_due_date FROM ANIMAL A, VACCINATION V WHERE A.animal_ID=V.animal_ID "
          + "AND V.next_due_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 1 YEAR)"),

        new Report("Views", "ADOPTION_HISTORY",       "SELECT * FROM ADOPTION_HISTORY ORDER BY adoption_date"),
        new Report("Views", "ACTIVE_ADOPTIONS",       "SELECT * FROM ACTIVE_ADOPTIONS"),
        new Report("Views", "Returned adoptions",     "SELECT * FROM ADOPTION_HISTORY WHERE return_date IS NOT NULL"),
        new Report("Views", "AVAILABLE_ANIMALS",      "SELECT * FROM AVAILABLE_ANIMALS"),
        new Report("Views", "AVAILABLE_CATS",         "SELECT * FROM AVAILABLE_CATS"),
        new Report("Views", "ANIMAL_PUBLIC_INFO",     "SELECT * FROM ANIMAL_PUBLIC_INFO"),
        new Report("Views", "VOLUNTEER_HOURS",        "SELECT * FROM VOLUNTEER_HOURS"),

        new Report("Integrity audits (expect 0 rows)", "Animals with more than one active adoption",
            "SELECT animal_ID, COUNT(*) AS active_count FROM ACTIVE_ADOPTIONS GROUP BY animal_ID HAVING COUNT(*)>1"),
        new Report("Integrity audits (expect 0 rows)", "Animals in more than one bonded pair",
            "SELECT B1.pair_ID, B2.pair_ID FROM BONDED_PAIR B1, BONDED_PAIR B2 WHERE B1.pair_ID<B2.pair_ID AND "
          + "(B1.animal_1_ID=B2.animal_1_ID OR B1.animal_1_ID=B2.animal_2_ID OR B1.animal_2_ID=B2.animal_1_ID OR B1.animal_2_ID=B2.animal_2_ID)"),
        new Report("Integrity audits (expect 0 rows)", "Status inconsistent with active adoptions",
            "SELECT animal_ID FROM ANIMAL WHERE (adoption_status='Adopted' AND animal_ID NOT IN (SELECT animal_ID FROM ACTIVE_ADOPTIONS)) "
          + "OR (adoption_status<>'Adopted' AND animal_ID IN (SELECT animal_ID FROM ACTIVE_ADOPTIONS))"),
    };

    private final JList<Report> list = new JList<>(REPORTS);
    private final JTextArea sql = new JTextArea(4, 40);
    private final ResultTable table = new ResultTable();
    private final JLabel status = new JLabel(" ");

    public ReportsPanel() {
        super(new BorderLayout());
        setBackground(UI.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));
        add(UI.header("Reports & Queries", "Expert test queries from the SQL script, runnable with one click"), BorderLayout.NORTH);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(-1);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean f) {
                Report r = (Report) v;
                boolean first = i == 0 || !REPORTS[i - 1].group().equals(r.group());
                String html = "<html>" + (first ? "<div style='color:#A61E22;font-weight:bold;margin-top:6px'>" + r.group() + "</div>" : "")
                        + "<div style='margin-left:8px'>" + r.title() + "</div></html>";
                return super.getListCellRendererComponent(l, html, i, sel, f);
            }
        });

        sql.setFont(UI.MONO);
        sql.setLineWrap(true);
        sql.setWrapStyleWord(true);
        sql.setEditable(false);
        sql.setBackground(new Color(0xFB, 0xFA, 0xF9));
        sql.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        JPanel right = new JPanel(new BorderLayout(0, 8));
        right.setOpaque(false);
        right.add(new JScrollPane(sql), BorderLayout.NORTH);
        right.add(new JScrollPane(table), BorderLayout.CENTER);
        status.setForeground(UI.TEXT_MUTED);
        status.setFont(UI.BODY.deriveFont(Font.ITALIC));
        right.add(status, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(list), right);
        split.setDividerLocation(330);
        add(split, BorderLayout.CENTER);

        list.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) run(); });
    }

    private void run() {
        Report r = list.getSelectedValue();
        if (r == null) return;
        sql.setText(r.sql());
        try {
            QueryResult res = Database.query(r.sql());
            table.setData(res);
            status.setText(res.rows.size() + " row(s)");
        } catch (Exception ex) {
            table.setData(new QueryResult(java.util.List.of(), java.util.List.of()));
            status.setText(Database.friendly(ex));
        }
    }

    @Override
    public void refresh() {
        if (list.getSelectedIndex() < 0) list.setSelectedIndex(0);
        else run();
    }
}
