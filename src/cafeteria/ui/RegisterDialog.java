package cafeteria.ui;

import cafeteria.dao.DBConnection;
import cafeteria.dao.UserDAO;
import cafeteria.model.Customer;
import cafeteria.util.Validator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.sql.SQLException;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** CREATE a customer account. Staff accounts are created by the admin. */
public class RegisterDialog extends JDialog {

    private final JTextField name = Theme.field(22);
    private final JTextField email = Theme.field(22);
    private final JTextField studentId = Theme.field(22);
    private final JPasswordField password = Theme.passwordField(22);
    private final JPasswordField confirm = Theme.passwordField(22);
    private String registeredEmail;

    public RegisterDialog(Frame owner) {
        super(owner, "Create a customer account", true);
        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Theme.CREAM);
        body.setBorder(new EmptyBorder(22, 28, 22, 28));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(0, 0, 14, 0));
        top.add(Theme.heading("Create your account"), BorderLayout.NORTH);
        top.add(Theme.muted("Students and staff of USIU-Africa can order from the cafeteria."), BorderLayout.SOUTH);
        body.add(top, BorderLayout.NORTH);

        FormPanel form = new FormPanel();
        form.addRow("FULL NAME", name);
        form.addRow("E-MAIL", email);
        form.addRow("STUDENT OR STAFF ID (OPTIONAL)", studentId);
        form.addRow("PASSWORD (AT LEAST 8 CHARACTERS, LETTERS AND NUMBERS)", password);
        form.addRow("CONFIRM PASSWORD", confirm);
        form.finish();
        body.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.setBorder(new EmptyBorder(16, 0, 0, 0));
        RoundedButton cancel = Theme.ghostButton("Cancel");
        cancel.addActionListener(e -> dispose());
        RoundedButton create = Theme.primaryButton("Create account");
        create.addActionListener(e -> create());
        buttons.add(cancel);
        buttons.add(create);
        body.add(buttons, BorderLayout.SOUTH);

        setContentPane(body);
        getRootPane().setDefaultButton(create);
        pack();
        setSize(Math.max(getWidth(), 460), getHeight());
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    public String getRegisteredEmail() {
        return registeredEmail;
    }

    private void create() {
        String n = name.getText().trim();
        String mail = email.getText().trim();
        String pw = new String(password.getPassword());
        if (n.length() < 2) {
            Ui.warn(this, "Please enter your full name.");
            return;
        }
        if (!Validator.isEmail(mail)) {
            Ui.warn(this, "Please enter a valid e-mail address.");
            return;
        }
        String problem = Validator.passwordProblem(pw);
        if (problem != null) {
            Ui.warn(this, problem);
            return;
        }
        if (!pw.equals(new String(confirm.getPassword()))) {
            Ui.warn(this, "The two passwords are not the same.");
            return;
        }
        Customer c = new Customer();
        c.setName(n);
        c.setEmail(mail);
        c.setStudentId(studentId.getText().trim());
        try {
            new UserDAO().create(c, pw);
            registeredEmail = mail.toLowerCase();
            Ui.info(this, "Your account was created. You can sign in now.");
            dispose();
        } catch (SQLException ex) {
            if (DBConnection.isDuplicate(ex)) {
                Ui.warn(this, "An account with this e-mail already exists.");
            } else {
                Ui.error(this, Ui.dbMessage(ex));
            }
        }
    }
}
