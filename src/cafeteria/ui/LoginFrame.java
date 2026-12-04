package cafeteria.ui;

import cafeteria.dao.UserDAO;
import cafeteria.model.Admin;
import cafeteria.model.Cashier;
import cafeteria.model.Customer;
import cafeteria.model.KitchenStaff;
import cafeteria.model.User;
import cafeteria.util.PasswordUtil;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** The first screen: sign in, or create a customer account. */
public class LoginFrame extends JFrame {

    private final JTextField email = Theme.field(20);
    private final JPasswordField password = Theme.passwordField(20);
    private final JCheckBox showPassword = new JCheckBox("Show password");
    private final char defaultEcho = password.getEchoChar();

    public LoginFrame() {
        super("USIU-Africa Cafeteria - Sign in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(960, 600);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildBrandPanel(), BorderLayout.WEST);
        root.add(buildFormPanel(), BorderLayout.CENTER);
        setContentPane(root);
    }

    /** The navy panel on the left with the name of the system. */
    private JPanel buildBrandPanel() {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, Theme.NAVY, 0, getHeight(), new Color(0x0C1630)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(242, 165, 65, 40));
                g2.fillOval(-90, getHeight() - 220, 320, 320);
                g2.setColor(new Color(242, 165, 65, 28));
                g2.fillOval(getWidth() - 150, -70, 230, 230);
                g2.dispose();
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setPreferredSize(new Dimension(420, 600));
        p.setBorder(new EmptyBorder(70, 48, 40, 40));

        JLabel small = new JLabel("USIU-AFRICA");
        small.setFont(Theme.font(Font.BOLD, 14f));
        small.setForeground(Theme.AMBER);
        JLabel big = new JLabel("<html>Cafeteria<br>Pre-Order</html>");
        big.setFont(Theme.font(Font.BOLD, 46f));
        big.setForeground(Theme.CREAM);
        JLabel tag = new JLabel("<html>Skip the queue.<br>Order ahead, pay, collect.</html>");
        tag.setFont(Theme.font(Font.PLAIN, 18f));
        tag.setForeground(new Color(0xD5DBE8));

        p.add(small);
        p.add(javax.swing.Box.createVerticalStrut(10));
        p.add(big);
        p.add(javax.swing.Box.createVerticalStrut(18));
        p.add(tag);
        p.add(javax.swing.Box.createVerticalGlue());
        p.add(point("Browse today's menu and daily specials"));
        p.add(javax.swing.Box.createVerticalStrut(10));
        p.add(point("Pay with M-Pesa or cash"));
        p.add(javax.swing.Box.createVerticalStrut(10));
        p.add(point("Collect when your order is ready"));
        return p;
    }

    private JLabel point(String text) {
        JLabel l = new JLabel("•  " + text);
        l.setFont(Theme.font(Font.PLAIN, 15f));
        l.setForeground(Theme.CREAM);
        return l;
    }

    private JPanel buildFormPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Theme.CREAM);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(360, 440));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;

        int y = 0;
        c.gridy = y++;
        form.add(Theme.title("Welcome back"), c);
        c.gridy = y++;
        c.insets = new Insets(4, 0, 26, 0);
        form.add(Theme.muted("Sign in to order, cook or manage the cafeteria."), c);
        c.insets = new Insets(0, 0, 4, 0);
        c.gridy = y++;
        form.add(Theme.fieldLabel("E-MAIL"), c);
        c.gridy = y++;
        c.insets = new Insets(0, 0, 14, 0);
        form.add(email, c);
        c.gridy = y++;
        c.insets = new Insets(0, 0, 4, 0);
        form.add(Theme.fieldLabel("PASSWORD"), c);
        c.gridy = y++;
        c.insets = new Insets(0, 0, 6, 0);
        form.add(password, c);

        showPassword.setOpaque(false);
        showPassword.setFont(Theme.font(Font.PLAIN, 13f));
        showPassword.setForeground(Theme.MUTED);
        showPassword.addActionListener(e -> password.setEchoChar(showPassword.isSelected() ? (char) 0 : defaultEcho));
        c.gridy = y++;
        c.insets = new Insets(0, 0, 18, 0);
        form.add(showPassword, c);

        RoundedButton signIn = Theme.primaryButton("Sign in");
        signIn.setFont(Theme.font(Font.BOLD, 15f));
        signIn.addActionListener(e -> signIn());
        c.gridy = y++;
        c.insets = new Insets(0, 0, 10, 0);
        form.add(signIn, c);

        RoundedButton register = Theme.ghostButton("Create a customer account");
        register.addActionListener(e -> openRegister());
        c.gridy = y++;
        form.add(register, c);

        RoundedButton demo = new RoundedButton("Demo accounts", Theme.CREAM, Theme.MUTED);
        demo.setFont(Theme.font(Font.PLAIN, 13f));
        demo.addActionListener(e -> Ui.info(this,
                "Demo accounts (created automatically the first time the program runs):\n\n"
                + "Customer:  student@usiu.ac.ke   /  Student@123\n"
                + "Kitchen:   kitchen@usiu.ac.ke   /  Kitchen@123\n"
                + "Cashier:   cashier@usiu.ac.ke   /  Cashier@123\n"
                + "Admin:     admin@usiu.ac.ke     /  Admin@123"));
        c.gridy = y++;
        c.insets = new Insets(14, 0, 0, 0);
        form.add(demo, c);

        getRootPane().setDefaultButton(signIn); // pressing Enter signs in
        outer.add(form);
        return outer;
    }

    private void openRegister() {
        RegisterDialog dialog = new RegisterDialog(this);
        dialog.setVisible(true);
        if (dialog.getRegisteredEmail() != null) {
            email.setText(dialog.getRegisteredEmail());
            password.setText("");
            password.requestFocusInWindow();
        }
    }

    private void signIn() {
        String mail = email.getText().trim();
        String pw = new String(password.getPassword());
        if (mail.isEmpty() || pw.isEmpty()) {
            Ui.warn(this, "Please enter your e-mail and your password.");
            return;
        }
        Ui.safe(this, () -> {
            User u = new UserDAO().findByEmail(mail);
            if (u == null || !PasswordUtil.verify(pw, u.getSalt(), u.getPasswordHash())) {
                Ui.warn(this, "Wrong e-mail or password.");
                password.setText("");
                return;
            }
            if (!u.isActive()) {
                Ui.warn(this, "This account has been deactivated. Please contact the cafeteria admin.");
                return;
            }
            u.login(pw);
            open(u);
        });
    }

    /** Opens the right window for the role of the user (polymorphism again). */
    private void open(User u) {
        JFrame next;
        switch (u.getRole()) {
            case KITCHEN:
                next = new KitchenFrame((KitchenStaff) u);
                break;
            case CASHIER:
                next = new CashierFrame((Cashier) u);
                break;
            case ADMIN:
                next = new AdminFrame((Admin) u);
                break;
            default:
                next = new CustomerFrame((Customer) u);
                break;
        }
        dispose();
        next.setVisible(true);
    }
}
