package pawconnect.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

import pawconnect.db.Database;
import pawconnect.db.QueryResult;

/** Free SQL for expert users. One statement at a time; autocommit is on. */
public class SqlConsolePanel extends JPanel implements Refreshable {

    private final JTextArea editor = new JTextArea("SELECT * FROM AVAILABLE_ANIMALS;", 6, 60);
    private final ResultTable table = new ResultTable();
    private final JLabel status = new JLabel(" ");

    public SqlConsolePanel() {
        super(new BorderLayout(0, 8));
        setBackground(UI.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));
        add(UI.header("SQL Console", "For expert users: run any single SQL statement (Ctrl+Enter). Changes are committed immediately."),
                BorderLayout.NORTH);

        editor.setFont(UI.MONO);
        editor.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JButton run = UI.primary("Run  (Ctrl+Enter)");
        run.addActionListener(e -> execute());
        editor.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK), "run");
        editor.getActionMap().put("run", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { execute(); }
        });

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        top.add(new JScrollPane(editor), BorderLayout.CENTER);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bar.setOpaque(false);
        bar.add(run);
        top.add(bar, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, top, new JScrollPane(table));
        split.setDividerLocation(180);
        add(split, BorderLayout.CENTER);
        status.setForeground(UI.TEXT_MUTED);
        add(status, BorderLayout.SOUTH);
    }

    private void execute() {
        String sql = editor.getSelectedText() != null ? editor.getSelectedText() : editor.getText();
        sql = sql.trim();
        while (sql.endsWith(";")) sql = sql.substring(0, sql.length() - 1).trim();
        if (sql.isEmpty()) return;
        try {
            long t0 = System.currentTimeMillis();
            Object r = Database.executeRaw(sql);
            long ms = System.currentTimeMillis() - t0;
            if (r instanceof QueryResult q) {
                table.setData(q);
                status.setText(q.rows.size() + " row(s) in " + ms + " ms");
            } else {
                table.setData(new QueryResult(java.util.List.of("Result"), java.util.List.<Object[]>of(new Object[] { r + " row(s) affected" })));
                status.setText("Statement executed in " + ms + " ms");
            }
        } catch (Exception ex) {
            status.setText("Error");
            UI.error(this, ex);
        }
    }

    @Override public void refresh() { }
}
