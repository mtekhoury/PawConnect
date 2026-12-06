package pawconnect.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import pawconnect.db.Database;
import pawconnect.ui.crud.CrudPanel;
import pawconnect.ui.crud.Specs;

/** Main window: dark sidebar navigation on the left, screens in a CardLayout on the right. */
public class MainFrame extends JFrame {

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, Component> screens = new LinkedHashMap<>();
    private final Map<String, JLabel> navItems = new LinkedHashMap<>();
    private final JPanel sidebar = new JPanel();

    public MainFrame() {
        super("PawConnect");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        setSize(1320, 800);
        setLocationRelativeTo(null);

        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(UI.SIDEBAR);
        sidebar.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JPanel brand = new JPanel(new BorderLayout());
        brand.setBackground(UI.RED);
        brand.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel name = new JLabel("PawConnect");
        name.setFont(new Font("SansSerif", Font.BOLD, 20));
        name.setForeground(Color.WHITE);
        JLabel tag = new JLabel("Shelter adoptions");
        tag.setForeground(new Color(0xF5, 0xD6, 0xD4));
        brand.add(name, BorderLayout.NORTH);
        brand.add(tag, BorderLayout.SOUTH);
        sidebar.add(brand);

        section("OVERVIEW");
        screen("Dashboard", new DashboardPanel());
        screen("Find an Animal", new AnimalSearchPanel());
        section("ADOPTIONS");
        screen("Animals", new CrudPanel(Specs.animals()));
        screen("Adopters", new CrudPanel(Specs.adopters()));
        screen("Applications", new ApplicationsPanel());
        screen("Meet & Greets", new CrudPanel(Specs.meetAndGreets()));
        screen("Bonded Pairs", new CrudPanel(Specs.bondedPairs()));
        screen("Adoption Alerts", new AlertsPanel());
        section("HEALTH");
        screen("Medical Records", new CrudPanel(Specs.medicalRecords()));
        screen("Vaccinations", new CrudPanel(Specs.vaccinations()));
        section("VOLUNTEERS");
        screen("Volunteers", new CrudPanel(Specs.volunteers()));
        screen("Activities", new CrudPanel(Specs.activities()));
        screen("Volunteer Hours", new CrudPanel(Specs.assignments()));
        section("EXPERT");
        screen("Reports & Queries", new ReportsPanel());
        screen("SQL Console", new SqlConsolePanel());
        sidebar.add(Box.createVerticalGlue());
        JLabel conn = new JLabel("<html>Connected:<br>" + Database.description() + "</html>");
        conn.setForeground(new Color(0x8A, 0x8A, 0x8A));
        conn.setFont(conn.getFont().deriveFont(11f));
        conn.setBorder(BorderFactory.createEmptyBorder(8, 18, 0, 10));
        conn.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(conn);

        JScrollPane side = new JScrollPane(sidebar);
        side.setBorder(null);
        side.setPreferredSize(new Dimension(220, 0));
        side.getVerticalScrollBar().setUnitIncrement(16);
        side.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        getContentPane().add(side, BorderLayout.WEST);
        getContentPane().add(content, BorderLayout.CENTER);
        show("Dashboard");
    }

    private void section(String title) {
        JLabel l = new JLabel(title);
        l.setForeground(new Color(0x9A, 0x9A, 0x9A));
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setBorder(BorderFactory.createEmptyBorder(16, 18, 4, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(l);
    }

    private void screen(String name, Component panel) {
        screens.put(name, panel);
        content.add(panel, name);
        JLabel item = new JLabel(name, SwingConstants.LEFT);
        item.setOpaque(true);
        item.setBackground(UI.SIDEBAR);
        item.setForeground(new Color(0xE6, 0xE6, 0xE6));
        item.setFont(UI.BODY);
        item.setBorder(BorderFactory.createEmptyBorder(8, 26, 8, 10));
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        item.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { show(name); }
            @Override public void mouseEntered(MouseEvent e) { if (item.getBackground() != UI.RED) item.setBackground(UI.SIDEBAR_HOVER); }
            @Override public void mouseExited(MouseEvent e) { if (item.getBackground() != UI.RED) item.setBackground(UI.SIDEBAR); }
        });
        navItems.put(name, item);
        sidebar.add(item);
    }

    private void show(String name) {
        navItems.forEach((n, l) -> l.setBackground(n.equals(name) ? UI.RED : UI.SIDEBAR));
        cards.show(content, name);
        Component c = screens.get(name);
        if (c instanceof Refreshable r) r.refresh();
    }
}
