package pawconnect.ui;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import pawconnect.db.Database;
import pawconnect.db.QueryResult;
import pawconnect.logic.AdoptionService;
import pawconnect.ui.crud.CrudPanel;
import pawconnect.ui.crud.Specs;

/** Applications list with the adoption workflow (approve, decline, withdraw, return) as transactions. */
public class ApplicationsPanel extends CrudPanel {

    public ApplicationsPanel() {
        super(Specs.applications());
        addRowAction("Mark under review", k -> AdoptionService.setStatus(id(k), "Under Review"));
        addRowAction("Approve adoption", k -> approve(id(k)));
        addRowAction("Decline", k -> {
            if (UI.confirm(this, "Decline application #" + id(k) + "?")) AdoptionService.setStatus(id(k), "Declined");
        });
        addRowAction("Withdraw", k -> {
            if (UI.confirm(this, "Mark application #" + id(k) + " as withdrawn by the adopter?")) AdoptionService.setStatus(id(k), "Withdrawn");
        });
        addRowAction("Record return", k -> recordReturn(id(k)));
    }

    private static int id(Object[] k) { return ((Number) k[0]).intValue(); }

    private void approve(int appId) throws Exception {
        QueryResult r = Database.query(
                "SELECT P.animal_ID, A.name, CONCAT(D.first_Name,' ',D.last_Name) AS adopter, P.status FROM ADOPTION_APPLICATION P, ANIMAL A, ADOPTER D "
              + "WHERE P.animal_ID=A.animal_ID AND P.adopter_ID=D.adopter_ID AND P.application_ID=?", appId);
        if (r.isEmpty()) return;
        int animalId = ((Number) r.get(0, "animal_ID")).intValue();
        String animal = (String) r.get(0, "name");

        String partner = AdoptionService.bondedPartner(animalId);
        if (partner != null && !UI.confirm(this, animal + " is part of a bonded pair with " + partner
                + ".\nBonded animals should be placed together. Continue with this adoption?")) return;

        JTextField date = new JTextField(LocalDate.now().toString(), 12);
        JTextField fee = new JTextField(8);
        JCheckBox declineOthers = new JCheckBox("Decline other open applications for " + animal, true);
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        p.add(new JLabel("Approve " + r.get(0, "adopter") + " adopting " + animal + " (application #" + appId + ")"), g);
        g.gridwidth = 1; g.gridy = 1; p.add(new JLabel("Adoption date"), g);
        g.gridx = 1; p.add(date, g);
        g.gridx = 0; g.gridy = 2; p.add(new JLabel("Adoption fee ($)"), g);
        g.gridx = 1; p.add(fee, g);
        g.gridx = 0; g.gridy = 3; g.gridwidth = 2; p.add(declineOthers, g);

        if (JOptionPane.showConfirmDialog(this, p, "Approve adoption", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            LocalDate d = UI.parseDate("Adoption date", date.getText(), true);
            BigDecimal f = UI.parseDecimal("Adoption fee", fee.getText(), false);
            AdoptionService.approve(appId, d, f, declineOthers.isSelected());
            UI.info(this, animal + " has been adopted. The animal is now marked Adopted.");
        } catch (UI.InputException | AdoptionService.RuleException ex) {
            UI.error(this, ex.getMessage());
        }
    }

    private void recordReturn(int appId) throws Exception {
        JTextField date = new JTextField(LocalDate.now().toString(), 12);
        JTextField reason = new JTextField(28);
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; p.add(new JLabel("Return date"), g);
        g.gridx = 1; p.add(date, g);
        g.gridx = 0; g.gridy = 1; p.add(new JLabel("Reason"), g);
        g.gridx = 1; p.add(reason, g);
        if (JOptionPane.showConfirmDialog(this, p, "Record return for application #" + appId,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            AdoptionService.recordReturn(appId, UI.parseDate("Return date", date.getText(), true), reason.getText());
            UI.info(this, "Return recorded. The animal is Available again.");
        } catch (UI.InputException | AdoptionService.RuleException ex) {
            UI.error(this, ex.getMessage());
        }
    }
}
