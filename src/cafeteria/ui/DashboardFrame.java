package cafeteria.ui;

import cafeteria.model.User;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * The window every role gets after logging in: a navy header with the user's name and a Logout
 * button, and tabs underneath. CustomerFrame, KitchenFrame, CashierFrame and AdminFrame extend it
 * and only add their own tabs (inheritance again).
 */
public abstract class DashboardFrame extends JFrame {

    protected final User user;
    private final JTabbedPane tabs = new JTabbedPane();
    private final List<Timer> timers = new ArrayList<>();

    protected DashboardFrame(User user, String roleTitle) {
        super("USIU-Africa Cafeteria - " + roleTitle);
        this.user = user;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1200, 760);
        setMinimumSize(new Dimension(1000, 640));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CREAM);
        root.add(buildHeader(roleTitle), BorderLayout.NORTH);
        tabs.setFont(Theme.font(Font.BOLD, 14f));
        tabs.setBackground(Theme.CREAM);
        tabs.addChangeListener(e -> loadSelected());
        root.add(tabs, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JComponent buildHeader(String roleTitle) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.NAVY);
        header.setBorder(new EmptyBorder(12, 22, 12, 22));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        left.add(new Logo());
        JLabel name = new JLabel("USIU-Africa Cafeteria");
        name.setFont(Theme.font(Font.BOLD, 20f));
        name.setForeground(Theme.CREAM);
        left.add(name);
        header.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        JLabel who = new JLabel(user.getName());
        who.setFont(Theme.font(Font.BOLD, 14f));
        who.setForeground(Theme.CREAM);
        JLabel role = new JLabel(" " + roleTitle + " ");
        role.setOpaque(true);
        role.setBackground(Theme.AMBER);
        role.setForeground(Theme.NAVY);
        role.setFont(Theme.font(Font.BOLD, 12f));
        role.setBorder(new EmptyBorder(3, 8, 3, 8));
        RoundedButton logout = new RoundedButton("Log out", Theme.NAVY_SOFT, Theme.CREAM);
        logout.addActionListener(e -> logout());
        right.add(who);
        right.add(role);
        right.add(logout);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    /** The little amber logo square in the header. */
    private static class Logo extends JComponent {
        Logo() {
            setPreferredSize(new Dimension(34, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.AMBER);
            g2.fillRoundRect(0, 0, 34, 34, 10, 10);
            g2.setColor(Theme.NAVY);
            g2.setFont(Theme.font(Font.BOLD, 20f));
            g2.drawString("U", 10, 25);
            g2.dispose();
        }
    }

    protected void addTab(String title, JComponent panel) {
        tabs.addTab(title, panel);
    }

    protected void setTabTitle(int index, String title) {
        tabs.setTitleAt(index, title);
    }

    protected void selectTab(int index) {
        tabs.setSelectedIndex(index);
    }

    /** Reloads whichever tab is showing. */
    protected void loadSelected() {
        Component c = tabs.getSelectedComponent();
        if (c instanceof Refreshable) {
            ((Refreshable) c).load();
        }
    }

    /** Runs something every few seconds (used to refresh queues automatically). */
    protected void every(int millis, Runnable task) {
        Timer t = new Timer(millis, e -> task.run());
        t.start();
        timers.add(t);
    }

    @Override
    public void dispose() {
        for (Timer t : timers) {
            t.stop();
        }
        super.dispose();
    }

    protected void logout() {
        user.logout();
        dispose();
        new LoginFrame().setVisible(true);
    }
}
