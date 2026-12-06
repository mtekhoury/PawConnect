package pawconnect.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import pawconnect.db.Database;

/** Shared colours, fonts, parsing and message helpers. */
public final class UI {

    private UI() { }

    public static final Color RED = new Color(0xA6, 0x1E, 0x22);
    public static final Color RED_LIGHT = new Color(0xCD, 0x5C, 0x55);
    public static final Color SIDEBAR = new Color(0x1F, 0x1F, 0x1F);
    public static final Color SIDEBAR_HOVER = new Color(0x33, 0x33, 0x33);
    public static final Color BG = new Color(0xF6, 0xF4, 0xF3);
    public static final Color TEXT_MUTED = new Color(0x6B, 0x6B, 0x6B);

    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font SUBTITLE = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    public static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static JPanel header(String title, String subtitle) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(TITLE);
        p.add(t, BorderLayout.NORTH);
        if (subtitle != null) {
            JLabel s = new JLabel(subtitle);
            s.setFont(SUBTITLE);
            s.setForeground(TEXT_MUTED);
            p.add(s, BorderLayout.SOUTH);
        }
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        return p;
    }

    public static JButton button(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton primary(String text) {
        JButton b = button(text);
        b.setBackground(RED);
        b.setForeground(Color.WHITE);
        b.setContentAreaFilled(false); // paint our own flat background on every look-and-feel
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        b.setFont(b.getFont().deriveFont(Font.BOLD));
        return b;
    }

    // ------------------------------------------------------------- messages

    public static void error(Component parent, Throwable t) {
        String msg = Database.friendly(t);
        JTextArea area = new JTextArea(msg, Math.min(12, msg.split("\n").length + 1), 50);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setFont(BODY);
        JOptionPane.showMessageDialog(parent, new JScrollPane(area), "PawConnect", JOptionPane.ERROR_MESSAGE);
    }

    public static void error(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "PawConnect", JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "PawConnect", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String msg) {
        return JOptionPane.showConfirmDialog(parent, msg, "PawConnect",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    // -------------------------------------------------------------- parsing

    public static class InputException extends Exception {
        public InputException(String m) { super(m); }
    }

    public static LocalDate parseDate(String label, String s, boolean required) throws InputException {
        if (s == null || s.isBlank()) {
            if (required) throw new InputException(label + " is required.");
            return null;
        }
        try { return LocalDate.parse(s.trim()); }
        catch (DateTimeParseException e) { throw new InputException(label + " must be a date like 2026-12-06."); }
    }

    public static LocalDateTime parseDateTime(String label, String s, boolean required) throws InputException {
        if (s == null || s.isBlank()) {
            if (required) throw new InputException(label + " is required.");
            return null;
        }
        try { return LocalDateTime.parse(s.trim(), DATETIME); }
        catch (DateTimeParseException e) { throw new InputException(label + " must look like 2026-12-13 10:00."); }
    }

    public static Integer parseInt(String label, String s, boolean required) throws InputException {
        if (s == null || s.isBlank()) {
            if (required) throw new InputException(label + " is required.");
            return null;
        }
        try { return Integer.valueOf(s.trim()); }
        catch (NumberFormatException e) { throw new InputException(label + " must be a whole number."); }
    }

    public static BigDecimal parseDecimal(String label, String s, boolean required) throws InputException {
        if (s == null || s.isBlank()) {
            if (required) throw new InputException(label + " is required.");
            return null;
        }
        try { return new BigDecimal(s.trim()); }
        catch (NumberFormatException e) { throw new InputException(label + " must be a number such as 40 or 2.5."); }
    }

    public static String format(Object v) {
        if (v == null) return "";
        if (v instanceof LocalDateTime t) return t.format(DATETIME);
        return v.toString();
    }
}
