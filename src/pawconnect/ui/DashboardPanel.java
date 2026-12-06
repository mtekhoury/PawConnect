package pawconnect.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import pawconnect.db.Database;

/** Overview of the shelter: key counts plus what needs attention. */
public class DashboardPanel extends JPanel implements Refreshable {

    private final JPanel cards = new JPanel(new GridLayout(1, 6, 12, 0));
    private final ResultTable upcoming = new ResultTable();
    private final ResultTable open = new ResultTable();
    private final ResultTable due = new ResultTable();

    public DashboardPanel() {
        super(new BorderLayout(0, 14));
        setBackground(UI.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.header("Dashboard", "Shelter at a glance"), BorderLayout.NORTH);
        cards.setOpaque(false);
        top.add(cards, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel lists = new JPanel(new GridLayout(3, 1, 0, 12));
        lists.setOpaque(false);
        lists.add(section("Upcoming meet & greets", upcoming));
        lists.add(section("Open adoption applications", open));
        lists.add(section("Vaccinations due in the next 60 days", due));
        add(lists, BorderLayout.CENTER);
    }

    private JPanel section(String title, ResultTable t) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JLabel l = new JLabel(title);
        l.setFont(UI.BODY.deriveFont(Font.BOLD, 14f));
        p.add(l, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createLineBorder(new Color(0xDD, 0xD8, 0xD5)));
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private JPanel card(String label, Object value, Color accent) {
        JPanel c = new JPanel(new BorderLayout());
        c.setBackground(Color.WHITE);
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accent),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JLabel v = new JLabel(String.valueOf(value));
        v.setFont(new Font("SansSerif", Font.BOLD, 26));
        JLabel l = new JLabel(label);
        l.setForeground(UI.TEXT_MUTED);
        c.add(v, BorderLayout.CENTER);
        c.add(l, BorderLayout.SOUTH);
        return c;
    }

    @Override
    public void refresh() {
        try {
            cards.removeAll();
            cards.add(card("Available now", Database.intScalar("SELECT COUNT(*) FROM AVAILABLE_ANIMALS"), new Color(0x1E, 0x7B, 0x34)));
            cards.add(card("On hold", Database.intScalar("SELECT COUNT(*) FROM ANIMAL WHERE adoption_status='On Hold'"), new Color(0xB2, 0x6A, 0x00)));
            cards.add(card("Adopted (active)", Database.intScalar("SELECT COUNT(*) FROM ACTIVE_ADOPTIONS"), UI.RED));
            cards.add(card("Open applications", Database.intScalar(
                    "SELECT COUNT(*) FROM ADOPTION_APPLICATION WHERE status IN ('Submitted','Under Review')"), UI.RED_LIGHT));
            cards.add(card("Active alerts", Database.intScalar("SELECT COUNT(*) FROM ADOPTION_ALERT WHERE is_active=1"), new Color(0x3C, 0x6E, 0xA8)));
            Object hours = Database.scalar("SELECT COALESCE(SUM(total_hours),0) FROM VOLUNTEER_HOURS");
            cards.add(card("Volunteer hours", hours, new Color(0x6A, 0x4C, 0x93)));
            cards.revalidate();
            cards.repaint();

            upcoming.setData(Database.query(
                    "SELECT M.scheduled_at AS `When`, A.name AS `Animal`, CONCAT(D.first_Name,' ',D.last_Name) AS `Adopter`, "
                  + "M.meeting_type AS `Type` FROM MEET_AND_GREET M, ANIMAL A, ADOPTER D "
                  + "WHERE M.animal_ID=A.animal_ID AND M.adopter_ID=D.adopter_ID AND M.scheduled_at>=NOW() ORDER BY M.scheduled_at"));
            open.setData(Database.query(
                    "SELECT P.application_ID AS `#`, CONCAT(D.first_Name,' ',D.last_Name) AS `Adopter`, A.name AS `Animal`, "
                  + "A.adoption_status AS `Animal status`, P.application_date AS `Applied`, P.status AS `Status` "
                  + "FROM ADOPTION_APPLICATION P, ADOPTER D, ANIMAL A WHERE P.adopter_ID=D.adopter_ID AND P.animal_ID=A.animal_ID "
                  + "AND P.status IN ('Submitted','Under Review') ORDER BY P.application_date"));
            due.setData(Database.query(
                    "SELECT A.name AS `Animal`, V.vaccine_name AS `Vaccine`, V.next_due_date AS `Due` FROM ANIMAL A, VACCINATION V "
                  + "WHERE A.animal_ID=V.animal_ID AND V.next_due_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 60 DAY) "
                  + "ORDER BY V.next_due_date"));
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }
}
