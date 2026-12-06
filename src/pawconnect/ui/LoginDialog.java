package pawconnect.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import pawconnect.db.Database;

/**
 * MySQL connection details come from db.properties in the project folder (host, port, schema, user, password).
 * On startup the app connects with those values directly; this window only appears if that fails.
 * Values that work are saved back to db.properties.
 */
public class LoginDialog extends JDialog {

    private static final Path CONFIG = Path.of("db.properties");

    private final JTextField host = new JTextField(16);
    private final JTextField port = new JTextField(6);
    private final JTextField schema = new JTextField(16);
    private final JTextField user = new JTextField(16);
    private final JPasswordField password = new JPasswordField(16);
    private final JLabel message = new JLabel(" ");
    private boolean connected;

    public LoginDialog() {
        super((java.awt.Frame) null, "PawConnect - Connect to MySQL", true);
        Properties p = load();
        host.setText(p.getProperty("host", "localhost"));
        port.setText(p.getProperty("port", "3306"));
        schema.setText(p.getProperty("schema", "pawconnect"));
        user.setText(p.getProperty("user", "root"));
        password.setText(p.getProperty("password", "").trim());

        JPanel banner = new JPanel(new BorderLayout());
        banner.setBackground(UI.RED);
        banner.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        JLabel title = new JLabel("PawConnect");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Animal shelter adoption management");
        sub.setForeground(new Color(0xF5, 0xD6, 0xD4));
        banner.add(title, BorderLayout.NORTH);
        banner.add(sub, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 20, 4, 20));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        String[] labels = { "Host", "Port", "Database", "User", "Password" };
        javax.swing.JComponent[] fields = { host, port, schema, user, password };
        for (int i = 0; i < labels.length; i++) {
            g.gridx = 0; g.gridy = i; form.add(new JLabel(labels[i]), g);
            g.gridx = 1; form.add(fields[i], g);
        }
        g.gridx = 0; g.gridy = labels.length; g.gridwidth = 2;
        message.setForeground(UI.RED);
        form.add(message, g);

        JButton connect = UI.primary("Connect");
        JButton cancel = UI.button("Exit");
        connect.addActionListener(e -> tryConnect());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(connect);
        getRootPane().setDefaultButton(connect);

        getContentPane().add(banner, BorderLayout.NORTH);
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    /** Connects silently with db.properties; shows the window only if that fails. */
    public boolean showDialog() {
        if (password.getPassword().length > 0) {
            try {
                Database.connect(host.getText().trim(), Integer.parseInt(port.getText().trim()),
                        schema.getText().trim(), user.getText().trim(), new String(password.getPassword()));
                return true;
            } catch (Exception e) {
                message.setText("<html><div style='width:280px'>" + Database.friendly(e).replace("\n", "<br>") + "</div></html>");
                pack();
            }
        }
        setVisible(true);
        return connected;
    }

    private void tryConnect() {
        try {
            int p = Integer.parseInt(port.getText().trim());
            Database.connect(host.getText().trim(), p, schema.getText().trim(), user.getText().trim(),
                    new String(password.getPassword()));
            save();
            connected = true;
            dispose();
        } catch (NumberFormatException e) {
            message.setText("Port must be a number.");
        } catch (Exception e) {
            message.setText("<html><div style='width:280px'>" + Database.friendly(e).replace("\n", "<br>") + "</div></html>");
            pack();
        }
    }

    private static Properties load() {
        Properties p = new Properties();
        if (Files.exists(CONFIG)) {
            try (InputStream in = new FileInputStream(CONFIG.toFile())) { p.load(in); } catch (Exception ignored) { }
        }
        return p;
    }

    private void save() {
        Properties p = new Properties();
        p.setProperty("host", host.getText().trim());
        p.setProperty("port", port.getText().trim());
        p.setProperty("schema", schema.getText().trim());
        p.setProperty("user", user.getText().trim());
        p.setProperty("password", new String(password.getPassword()));
        try (OutputStream out = new FileOutputStream(CONFIG.toFile())) {
            p.store(out, "PawConnect MySQL connection settings");
        } catch (Exception ignored) { }
    }
}
