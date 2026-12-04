package cafeteria.dao;

import cafeteria.model.Customer;
import cafeteria.model.Role;
import cafeteria.model.User;
import cafeteria.model.UserFactory;
import cafeteria.util.PasswordUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO (Data Access Object) pattern: all the SQL about users lives in this one class.
 * The screens never write SQL themselves; they just call these methods.
 */
public class UserDAO {

    private static final String COLUMNS = "user_id, full_name, email, password_hash, salt, role, student_id, active";

    private Connection cn() throws SQLException {
        return DBConnection.getInstance().get();
    }

    private static User map(ResultSet rs) throws SQLException {
        User u = UserFactory.create(Role.valueOf(rs.getString("role")));
        u.setUserId(rs.getInt("user_id"));
        u.setName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setSalt(rs.getString("salt"));
        u.setActive(rs.getInt("active") == 1);
        if (u instanceof Customer) {
            ((Customer) u).setStudentId(rs.getString("student_id"));
        }
        return u;
    }

    private static String studentIdOf(User u) {
        return (u instanceof Customer) ? ((Customer) u).getStudentId() : null;
    }

    /** CREATE. The password is salted and hashed before it is stored. Returns the new user id. */
    public int create(User u, String plainPassword) throws SQLException {
        u.setSalt(PasswordUtil.newSalt());
        u.setPasswordHash(PasswordUtil.hash(plainPassword, u.getSalt()));
        String sql = "INSERT INTO users (full_name, email, password_hash, salt, role, student_id, active) "
                + "VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement ps = cn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getName().trim());
            ps.setString(2, u.getEmail().trim().toLowerCase());
            ps.setString(3, u.getPasswordHash());
            ps.setString(4, u.getSalt());
            ps.setString(5, u.getRole().name());
            String sid = studentIdOf(u);
            if (sid == null || sid.trim().isEmpty()) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, sid.trim());
            }
            ps.setInt(7, u.isActive() ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    u.setUserId(keys.getInt(1));
                }
            }
        }
        return u.getUserId();
    }

    /** READ one user by e-mail (used by the login screen). Returns null when there is no such user. */
    public User findByEmail(String email) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE LOWER(email) = LOWER(?)";
        try (PreparedStatement ps = cn().prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public User findById(int userId) throws SQLException {
        try (PreparedStatement ps = cn().prepareStatement("SELECT " + COLUMNS + " FROM users WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** READ all users (admin screen). */
    public List<User> findAll() throws SQLException {
        List<User> list = new ArrayList<>();
        try (PreparedStatement ps = cn().prepareStatement("SELECT " + COLUMNS + " FROM users ORDER BY role, full_name");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public int count() throws SQLException {
        try (PreparedStatement ps = cn().prepareStatement("SELECT COUNT(*) FROM users");
                ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** UPDATE the details of a user (not the password). */
    public void update(User u) throws SQLException {
        String sql = "UPDATE users SET full_name = ?, email = ?, role = ?, student_id = ?, active = ? WHERE user_id = ?";
        try (PreparedStatement ps = cn().prepareStatement(sql)) {
            ps.setString(1, u.getName().trim());
            ps.setString(2, u.getEmail().trim().toLowerCase());
            ps.setString(3, u.getRole().name());
            String sid = studentIdOf(u);
            if (sid == null || sid.trim().isEmpty()) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, sid.trim());
            }
            ps.setInt(5, u.isActive() ? 1 : 0);
            ps.setInt(6, u.getUserId());
            ps.executeUpdate();
        }
    }

    public void updatePassword(int userId, String plainPassword) throws SQLException {
        String salt = PasswordUtil.newSalt();
        try (PreparedStatement ps = cn().prepareStatement("UPDATE users SET password_hash = ?, salt = ? WHERE user_id = ?")) {
            ps.setString(1, PasswordUtil.hash(plainPassword, salt));
            ps.setString(2, salt);
            ps.setInt(3, userId);
            ps.executeUpdate();
        }
    }

    public void setActive(int userId, boolean active) throws SQLException {
        try (PreparedStatement ps = cn().prepareStatement("UPDATE users SET active = ? WHERE user_id = ?")) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    /**
     * DELETE. A user who already has orders cannot be erased (the orders would lose their owner),
     * so the account is deactivated instead. Returns true if it was really deleted.
     */
    public boolean delete(int userId) throws SQLException {
        try (PreparedStatement ps = cn().prepareStatement("DELETE FROM users WHERE user_id = ?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
            return true;
        } catch (SQLException ex) {
            if (DBConnection.isInUse(ex)) {
                setActive(userId, false);
                return false;
            }
            throw ex;
        }
    }

    /** True when another user already uses this e-mail address. */
    public boolean emailTaken(String email, int exceptUserId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?) AND user_id <> ?";
        try (PreparedStatement ps = cn().prepareStatement(sql)) {
            ps.setString(1, email.trim());
            ps.setInt(2, exceptUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}
