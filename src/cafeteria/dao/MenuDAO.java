package cafeteria.dao;

import cafeteria.model.Category;
import cafeteria.model.DailySpecial;
import cafeteria.model.MenuItem;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** DAO for the menu: categories, menu items and daily specials (all four CRUD operations). */
public class MenuDAO {

    private Connection cn() throws SQLException {
        return DBConnection.getInstance().get();
    }

    // ------------------------------------------------------------------ categories

    public List<Category> findCategories() throws SQLException {
        List<Category> list = new ArrayList<>();
        try (PreparedStatement ps = cn().prepareStatement("SELECT category_id, name FROM categories ORDER BY name");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(rs.getInt("category_id"), rs.getString("name")));
            }
        }
        return list;
    }

    public int addCategory(String name) throws SQLException {
        try (PreparedStatement ps = cn().prepareStatement("INSERT INTO categories (name) VALUES (?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name.trim());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void renameCategory(int categoryId, String name) throws SQLException {
        try (PreparedStatement ps = cn().prepareStatement("UPDATE categories SET name = ? WHERE category_id = ?")) {
            ps.setString(1, name.trim());
            ps.setInt(2, categoryId);
            ps.executeUpdate();
        }
    }

    /** Items in a deleted category simply become "uncategorised" (the database does this by itself). */
    public void deleteCategory(int categoryId) throws SQLException {
        try (PreparedStatement ps = cn().prepareStatement("DELETE FROM categories WHERE category_id = ?")) {
            ps.setInt(1, categoryId);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------ menu items

    private static final String ITEM_SELECT =
            "SELECT m.item_id, m.name, m.description, m.price, m.available, m.category_id, "
            + "c.name AS category_name, COALESCE(s.discount_percent, 0) AS discount "
            + "FROM menu_items m "
            + "LEFT JOIN categories c ON c.category_id = m.category_id "
            + "LEFT JOIN daily_specials s ON s.item_id = m.item_id AND s.valid_on = ? "
            + "WHERE m.archived = 0 ";

    private static MenuItem mapItem(ResultSet rs) throws SQLException {
        MenuItem m = new MenuItem();
        m.setItemId(rs.getInt("item_id"));
        m.setName(rs.getString("name"));
        m.setDescription(rs.getString("description"));
        m.setPrice(rs.getDouble("price"));
        m.setAvailable(rs.getInt("available") == 1);
        m.setCategoryId(rs.getInt("category_id")); // 0 when NULL
        m.setCategoryName(rs.getString("category_name"));
        m.setDiscountPercent(rs.getDouble("discount"));
        return m;
    }

    private List<MenuItem> queryItems(String extraWhere) throws SQLException {
        List<MenuItem> list = new ArrayList<>();
        String sql = ITEM_SELECT + extraWhere + " ORDER BY c.name, m.name";
        try (PreparedStatement ps = cn().prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(LocalDate.now()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapItem(rs));
                }
            }
        }
        return list;
    }

    /** READ every item, including the ones switched off (admin screen). */
    public List<MenuItem> findAllItems() throws SQLException {
        return queryItems("");
    }

    /** READ only what customers may order right now. */
    public List<MenuItem> findAvailableItems() throws SQLException {
        return queryItems("AND m.available = 1");
    }

    public int addItem(MenuItem m) throws SQLException {
        String sql = "INSERT INTO menu_items (name, description, price, available, category_id) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = cn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindItem(ps, m);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void updateItem(MenuItem m) throws SQLException {
        String sql = "UPDATE menu_items SET name = ?, description = ?, price = ?, available = ?, category_id = ? "
                + "WHERE item_id = ?";
        try (PreparedStatement ps = cn().prepareStatement(sql)) {
            bindItem(ps, m);
            ps.setInt(6, m.getItemId());
            ps.executeUpdate();
        }
    }

    private static void bindItem(PreparedStatement ps, MenuItem m) throws SQLException {
        ps.setString(1, m.getName().trim());
        ps.setString(2, m.getDescription() == null ? "" : m.getDescription().trim());
        ps.setDouble(3, m.getPrice());
        ps.setInt(4, m.isAvailable() ? 1 : 0);
        if (m.getCategoryId() > 0) {
            ps.setInt(5, m.getCategoryId());
        } else {
            ps.setNull(5, Types.INTEGER);
        }
    }

    /**
     * DELETE. An item that was already ordered cannot be erased (old orders still show it),
     * so it is hidden (archived) instead. Returns true if it was really deleted.
     */
    public boolean deleteItem(int itemId) throws SQLException {
        try (PreparedStatement ps = cn().prepareStatement("DELETE FROM menu_items WHERE item_id = ?")) {
            ps.setInt(1, itemId);
            ps.executeUpdate();
            return true;
        } catch (SQLException ex) {
            if (DBConnection.isInUse(ex)) {
                try (PreparedStatement ps = cn().prepareStatement(
                        "UPDATE menu_items SET archived = 1, available = 0 WHERE item_id = ?")) {
                    ps.setInt(1, itemId);
                    ps.executeUpdate();
                }
                return false;
            }
            throw ex;
        }
    }

    // ------------------------------------------------------------------ daily specials

    public List<DailySpecial> findSpecials() throws SQLException {
        List<DailySpecial> list = new ArrayList<>();
        String sql = "SELECT s.special_id, s.item_id, m.name, s.discount_percent, s.valid_on "
                + "FROM daily_specials s JOIN menu_items m ON m.item_id = s.item_id "
                + "ORDER BY s.valid_on DESC, m.name";
        try (PreparedStatement ps = cn().prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                DailySpecial d = new DailySpecial();
                d.setSpecialId(rs.getInt("special_id"));
                d.setItemId(rs.getInt("item_id"));
                d.setItemName(rs.getString("name"));
                d.setDiscountPercent(rs.getDouble("discount_percent"));
                d.setValidOn(rs.getDate("valid_on").toLocalDate());
                list.add(d);
            }
        }
        return list;
    }

    public int addSpecial(DailySpecial d) throws SQLException {
        String sql = "INSERT INTO daily_specials (item_id, discount_percent, valid_on) VALUES (?,?,?)";
        try (PreparedStatement ps = cn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, d.getItemId());
            ps.setDouble(2, d.getDiscountPercent());
            ps.setDate(3, Date.valueOf(d.getValidOn()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void updateSpecial(DailySpecial d) throws SQLException {
        String sql = "UPDATE daily_specials SET item_id = ?, discount_percent = ?, valid_on = ? WHERE special_id = ?";
        try (PreparedStatement ps = cn().prepareStatement(sql)) {
            ps.setInt(1, d.getItemId());
            ps.setDouble(2, d.getDiscountPercent());
            ps.setDate(3, Date.valueOf(d.getValidOn()));
            ps.setInt(4, d.getSpecialId());
            ps.executeUpdate();
        }
    }

    public void deleteSpecial(int specialId) throws SQLException {
        try (PreparedStatement ps = cn().prepareStatement("DELETE FROM daily_specials WHERE special_id = ?")) {
            ps.setInt(1, specialId);
            ps.executeUpdate();
        }
    }
}
