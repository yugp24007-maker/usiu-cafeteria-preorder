package cafeteria.ui;

import cafeteria.dao.DBConnection;
import cafeteria.dao.UserDAO;
import cafeteria.model.Customer;
import cafeteria.model.Role;
import cafeteria.model.User;
import cafeteria.model.UserFactory;
import cafeteria.util.Validator;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** CRUD for user accounts (the Admin's "manage users" use case). */
public class UsersPanel extends CrudPanel {

    private final UserDAO dao = new UserDAO();
    private final User current;
    private final List<User> users = new ArrayList<>();
    private final JTextField name = Theme.field(18);
    private final JTextField email = Theme.field(18);
    private final JComboBox<Role> role = new JComboBox<>(Role.values());
    private final JTextField studentId = Theme.field(18);
    private final JPasswordField password = Theme.passwordField(18);
    private final JCheckBox active = new JCheckBox("Account is active", true);

    public UsersPanel(User current) {
        super("Users", "Create staff accounts, edit details, reset passwords or switch an account off.",
                "id", "Name", "Email", "Role", "Student ID", "Active");
        this.current = current;
        table.getColumn("Active").setCellRenderer(new TableRenderers.Status());
        table.getColumn("Email").setPreferredWidth(230);
        active.setOpaque(false);
        active.setFont(Theme.font(java.awt.Font.PLAIN, 14f));
        form.addRow("FULL NAME", name);
        form.addRow("EMAIL", email);
        form.addRow("ROLE", role);
        form.addRow("STUDENT ID (customers)", studentId);
        form.addRow("PASSWORD (leave empty to keep)", password);
        form.addPlain(active, 12);
        form.finish();
    }

    @Override
    public void load() {
        Ui.safe(this, () -> {
            users.clear();
            users.addAll(dao.findAll());
            List<Object[]> rows = new ArrayList<>();
            for (User u : users) {
                String sid = (u instanceof Customer && ((Customer) u).getStudentId() != null)
                        ? ((Customer) u).getStudentId() : "";
                rows.add(new Object[]{u.getUserId(), u.getName(), u.getEmail(), u.getRole().label(), sid,
                    u.isActive() ? "Yes" : "No"});
            }
            setRows(rows);
        });
    }

    private boolean valid(boolean passwordRequired) {
        if (Validator.isBlank(name.getText())) {
            Ui.warn(this, "Please type the full name.");
            return false;
        }
        if (!Validator.isEmail(email.getText().trim())) {
            Ui.warn(this, "Please type a valid e-mail address.");
            return false;
        }
        String pw = new String(password.getPassword());
        if (passwordRequired || !pw.isEmpty()) {
            String problem = Validator.passwordProblem(pw);
            if (problem != null) {
                Ui.warn(this, problem);
                return false;
            }
        }
        return true;
    }

    private User build(Role r) {
        User u = UserFactory.create(r); // Factory pattern: the right subclass for the chosen role
        u.setName(name.getText().trim());
        u.setEmail(email.getText().trim().toLowerCase());
        u.setActive(active.isSelected());
        if (u instanceof Customer) {
            ((Customer) u).setStudentId(studentId.getText().trim());
        }
        return u;
    }

    @Override
    protected boolean add() throws Exception {
        if (!valid(true)) {
            return false;
        }
        User u = build((Role) role.getSelectedItem());
        if (dao.emailTaken(u.getEmail(), 0)) {
            Ui.warn(this, "Another account already uses that e-mail.");
            return false;
        }
        try {
            dao.create(u, new String(password.getPassword()));
            return true;
        } catch (SQLException ex) {
            if (DBConnection.isDuplicate(ex)) {
                Ui.warn(this, "That e-mail or student ID is already in use.");
                return false;
            }
            throw ex;
        }
    }

    @Override
    protected boolean update(int id) throws Exception {
        if (!valid(false)) {
            return false;
        }
        User old = find(id);
        if (old == null) {
            return false;
        }
        if (id == current.getUserId() && !active.isSelected()) {
            Ui.warn(this, "You cannot switch off your own account.");
            return false;
        }
        User u = build(old.getRole()); // the role of an existing account is not changed
        u.setUserId(id);
        if (dao.emailTaken(u.getEmail(), id)) {
            Ui.warn(this, "Another account already uses that e-mail.");
            return false;
        }
        try {
            dao.update(u);
            String pw = new String(password.getPassword());
            if (!pw.isEmpty()) {
                dao.updatePassword(id, pw);
            }
            password.setText("");
            return true;
        } catch (SQLException ex) {
            if (DBConnection.isDuplicate(ex)) {
                Ui.warn(this, "That e-mail or student ID is already in use.");
                return false;
            }
            throw ex;
        }
    }

    @Override
    protected void delete(int id) throws Exception {
        if (id == current.getUserId()) {
            Ui.warn(this, "You cannot delete the account you are logged in with.");
            return;
        }
        if (!dao.delete(id)) {
            Ui.info(this, "This person has orders on record, so the account was switched off instead of erased.");
        }
    }

    @Override
    protected String deleteQuestion(int id) {
        return "Delete this user? (If they have orders, the account is switched off instead.)";
    }

    private User find(int id) {
        for (User u : users) {
            if (u.getUserId() == id) {
                return u;
            }
        }
        return null;
    }

    @Override
    protected void show(int id) {
        User u = find(id);
        if (u == null) {
            return;
        }
        name.setText(u.getName());
        email.setText(u.getEmail());
        role.setSelectedItem(u.getRole());
        role.setEnabled(false);
        studentId.setText(u instanceof Customer && ((Customer) u).getStudentId() != null
                ? ((Customer) u).getStudentId() : "");
        active.setSelected(u.isActive());
        password.setText("");
    }

    @Override
    protected void resetForm() {
        name.setText("");
        email.setText("");
        role.setEnabled(true);
        role.setSelectedItem(Role.CASHIER);
        studentId.setText("");
        password.setText("");
        active.setSelected(true);
    }
}
