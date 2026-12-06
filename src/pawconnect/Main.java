package pawconnect;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import pawconnect.db.Database;
import pawconnect.ui.LoginDialog;
import pawconnect.ui.MainFrame;

/**
 * PawConnect - COE 418 Database Systems project.
 * Run this class (Run As > Java Application). Requires MySQL 8.0.16+ with sql/PawConnect.sql loaded
 * and mysql-connector-j on the build path.
 */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) { }

        SwingUtilities.invokeLater(() -> {
            if (!new LoginDialog().showDialog()) {
                System.exit(0);
                return;
            }
            MainFrame f = new MainFrame();
            f.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override public void windowClosing(java.awt.event.WindowEvent e) { Database.close(); }
            });
            f.setVisible(true);
        });
    }
}
