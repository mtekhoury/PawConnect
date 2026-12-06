package pawconnect.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import pawconnect.db.QueryResult;
import pawconnect.logic.AlertMatcher;
import pawconnect.ui.crud.CrudPanel;
import pawconnect.ui.crud.Specs;

/** Adoption alerts plus matching against currently available animals. */
public class AlertsPanel extends CrudPanel {

    public AlertsPanel() {
        super(Specs.alerts());
        addRowAction("Find matches", k -> show(((Number) k[0]).intValue()));
        addAction("Match all active alerts", () -> {
            try { show(null); } catch (Exception ex) { UI.error(this, ex); }
        });
    }

    private void show(Integer alertId) throws Exception {
        QueryResult r = AlertMatcher.matches(alertId);
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(this),
                alertId == null ? "Matches for all active alerts" : "Matches for alert #" + alertId);
        ResultTable t = new ResultTable();
        t.setData(r);
        JLabel note = new JLabel("  " + r.rows.size() + " match(es). Inactive alerts and animals that are adopted or on hold are excluded.");
        note.setForeground(UI.TEXT_MUTED);
        d.getContentPane().add(note, BorderLayout.NORTH);
        d.getContentPane().add(new JScrollPane(t), BorderLayout.CENTER);
        d.setSize(new Dimension(900, 380));
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }
}
