package cafeteria.ui;

import cafeteria.dao.DBConnection;
import cafeteria.dao.UserDAO;
import cafeteria.model.User;
import cafeteria.util.Validator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** UPDATE / DELETE for the account holder: change name, e-mail or password, or close the account. */
public class ProfilePanel extends JPanel implements Refreshable {

    private final User user;
    private final Runnable onClosed;
    private final JTextField name = Theme.field(24);
    private final JTextField email = Theme.field(24);
    private final JPasswordField newPassword = Theme.passwordField(24);
    private final JPasswordField confirmPassword = Theme.passwordField(24);

    public ProfilePanel(User user, Runnable onClosed) {
        this.user = user;
        this.onClosed = onClosed;
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.title("My account"), BorderLayout.NORTH);
        top.add(Theme.muted("Keep your details up to date. Leave the password boxes empty to keep your password."),
                BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        RoundedPanel card = new RoundedPanel(new GridBagLayout());
        card.setBorder(new EmptyBorder(22, 26, 22, 26));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 0, 2, 0);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        int row = 0;
        Object[][] fields = {{"FULL NAME", name}, {"EMAIL", email}, {"NEW PASSWORD", newPassword},
            {"CONFIRM NEW PASSWORD", confirmPassword}};
        for (Object[] f : fields) {
            c.gridy = row++;
            c.insets = new Insets(10, 0, 2, 0);
            card.add(Theme.fieldLabel((String) f[0]), c);
            c.gridy = row++;
            c.insets = new Insets(0, 0, 0, 0);
            card.add((java.awt.Component) f[1], c);
        }
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        RoundedButton save = Theme.primaryButton("Save changes");
        RoundedButton close = Theme.dangerButton("Close my account");
        save.addActionListener(e -> save());
        close.addActionListener(e -> closeAccount());
        buttons.add(save);
        buttons.add(close);
        c.gridy = row;
        c.insets = new Insets(20, 0, 0, 0);
        card.add(buttons, c);

        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 16));
        wrap.setOpaque(false);
        card.setPreferredSize(new java.awt.Dimension(480, 440));
        wrap.add(card);
        add(wrap, BorderLayout.CENTER);
        fillFields();
    }

    private void fillFields() {
        name.setText(user.getName());
        email.setText(user.getEmail());
        newPassword.setText("");
        confirmPassword.setText("");
    }

    @Override
    public void load() {
        fillFields();
    }

    private void save() {
        String n = name.getText().trim();
        String mail = email.getText().trim().toLowerCase();
        String p1 = new String(newPassword.getPassword());
        String p2 = new String(confirmPassword.getPassword());
        if (Validator.isBlank(n)) {
            Ui.warn(this, "Please enter your name.");
            return;
        }
        if (!Validator.isEmail(mail)) {
            Ui.warn(this, "Please enter a valid e-mail address.");
            return;
        }
        if (!p1.isEmpty()) {
            String problem = Validator.passwordProblem(p1);
            if (problem != null) {
                Ui.warn(this, problem);
                return;
            }
            if (!p1.equals(p2)) {
                Ui.warn(this, "The two passwords are not the same.");
                return;
            }
        }
        Ui.safe(this, () -> {
            UserDAO dao = new UserDAO();
            if (dao.emailTaken(mail, user.getUserId())) {
                Ui.warn(this, "Another account already uses that e-mail.");
                return;
            }
            user.setName(n);
            user.setEmail(mail);
            dao.update(user);
            if (!p1.isEmpty()) {
                dao.updatePassword(user.getUserId(), p1);
            }
            fillFields();
            Ui.info(this, "Your details were saved.");
        });
    }

    private void closeAccount() {
        if (!Ui.confirm(this, "Close your account? You will not be able to log in again.\n"
                + "Your past orders are kept for the cafeteria's records.")) {
            return;
        }
        Ui.safe(this, () -> {
            new UserDAO().setActive(user.getUserId(), false);
            Ui.info(this, "Your account was closed. Goodbye!");
            onClosed.run();
        });
    }
}
