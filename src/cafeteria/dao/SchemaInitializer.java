package cafeteria.dao;

import cafeteria.model.Admin;
import cafeteria.model.Cashier;
import cafeteria.model.Customer;
import cafeteria.model.DailySpecial;
import cafeteria.model.KitchenStaff;
import cafeteria.model.MenuItem;
import cafeteria.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

/**
 * Runs once when the program starts: creates the database and tables if they do not exist
 * yet and fills them with demo data. (The same SQL is also in database/cafeteria_db.sql,
 * in case you prefer to create everything by hand in phpMyAdmin.)
 */
public final class SchemaInitializer {

    private static final String[] TABLES = {
        "CREATE TABLE IF NOT EXISTS users ("
            + " user_id INT AUTO_INCREMENT PRIMARY KEY,"
            + " full_name VARCHAR(100) NOT NULL,"
            + " email VARCHAR(120) NOT NULL UNIQUE,"
            + " password_hash VARCHAR(128) NOT NULL,"
            + " salt VARCHAR(64) NOT NULL,"
            + " role ENUM('CUSTOMER','KITCHEN','CASHIER','ADMIN') NOT NULL DEFAULT 'CUSTOMER',"
            + " student_id VARCHAR(30) NULL,"
            + " active TINYINT(1) NOT NULL DEFAULT 1,"
            + " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

        "CREATE TABLE IF NOT EXISTS categories ("
            + " category_id INT AUTO_INCREMENT PRIMARY KEY,"
            + " name VARCHAR(60) NOT NULL UNIQUE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

        "CREATE TABLE IF NOT EXISTS menu_items ("
            + " item_id INT AUTO_INCREMENT PRIMARY KEY,"
            + " name VARCHAR(100) NOT NULL,"
            + " description VARCHAR(255) NOT NULL DEFAULT '',"
            + " price DECIMAL(10,2) NOT NULL,"
            + " available TINYINT(1) NOT NULL DEFAULT 1,"
            + " archived TINYINT(1) NOT NULL DEFAULT 0,"
            + " category_id INT NULL,"
            + " FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE SET NULL"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

        "CREATE TABLE IF NOT EXISTS daily_specials ("
            + " special_id INT AUTO_INCREMENT PRIMARY KEY,"
            + " item_id INT NOT NULL,"
            + " discount_percent DECIMAL(5,2) NOT NULL,"
            + " valid_on DATE NOT NULL,"
            + " UNIQUE KEY one_special_per_day (item_id, valid_on),"
            + " FOREIGN KEY (item_id) REFERENCES menu_items(item_id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

        "CREATE TABLE IF NOT EXISTS orders ("
            + " order_id INT AUTO_INCREMENT PRIMARY KEY,"
            + " customer_id INT NOT NULL,"
            + " status ENUM('PLACED','PAID','PREPARING','READY','COLLECTED','CANCELLED') NOT NULL DEFAULT 'PLACED',"
            + " total DECIMAL(10,2) NOT NULL,"
            + " created_at DATETIME NOT NULL,"
            + " updated_at DATETIME NOT NULL,"
            + " FOREIGN KEY (customer_id) REFERENCES users(user_id)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

        "CREATE TABLE IF NOT EXISTS order_items ("
            + " order_item_id INT AUTO_INCREMENT PRIMARY KEY,"
            + " order_id INT NOT NULL,"
            + " item_id INT NOT NULL,"
            + " quantity INT NOT NULL,"
            + " unit_price DECIMAL(10,2) NOT NULL,"
            + " FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,"
            + " FOREIGN KEY (item_id) REFERENCES menu_items(item_id)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

        "CREATE TABLE IF NOT EXISTS payments ("
            + " payment_id INT AUTO_INCREMENT PRIMARY KEY,"
            + " order_id INT NOT NULL UNIQUE,"
            + " method ENUM('MPESA','CASH') NOT NULL,"
            + " amount DECIMAL(10,2) NOT NULL,"
            + " status ENUM('PENDING','PAID','REFUND_DUE','REFUNDED') NOT NULL DEFAULT 'PENDING',"
            + " phone VARCHAR(20) NULL,"
            + " reference VARCHAR(40) NULL,"
            + " paid_at DATETIME NULL,"
            + " FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
    };

    private SchemaInitializer() {
    }

    public static void init() throws SQLException {
        try (Connection server = DBConnection.openServerConnection(); Statement st = server.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DBConnection.DATABASE
                    + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }
        Connection cn = DBConnection.getInstance().get();
        try (Statement st = cn.createStatement()) {
            for (String sql : TABLES) {
                st.executeUpdate(sql);
            }
        }
        seedUsers();
        seedMenu(cn);
    }

    private static void seedUsers() throws SQLException {
        UserDAO dao = new UserDAO();
        if (dao.count() > 0) {
            return;
        }
        addUser(dao, new Admin(), "Cafeteria Admin", "admin@usiu.ac.ke", "Admin@123");
        addUser(dao, new KitchenStaff(), "Kitchen Staff", "kitchen@usiu.ac.ke", "Kitchen@123");
        addUser(dao, new Cashier(), "Cashier", "cashier@usiu.ac.ke", "Cashier@123");
        Customer student = new Customer();
        student.setStudentId("USIU-000001");
        addUser(dao, student, "Demo Student", "student@usiu.ac.ke", "Student@123");
    }

    private static void addUser(UserDAO dao, User u, String name, String email, String password) throws SQLException {
        u.setName(name);
        u.setEmail(email);
        dao.create(u, password);
    }

    private static void seedMenu(Connection cn) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT COUNT(*) FROM categories");
                ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }
        MenuDAO menu = new MenuDAO();
        int meals = menu.addCategory("Meals");
        int snacks = menu.addCategory("Snacks");
        int drinks = menu.addCategory("Drinks");
        int desserts = menu.addCategory("Desserts");

        menu.addItem(item("Chapati & Beans", "Two soft chapatis with a bowl of beans", 180, meals));
        int pilau = menu.addItem(item("Beef Pilau", "Spiced rice cooked with beef, with kachumbari", 250, meals));
        menu.addItem(item("Ugali & Beef Stew", "Ugali served with beef stew and greens", 280, meals));
        menu.addItem(item("Chicken Curry & Rice", "Chicken curry with steamed rice", 300, meals));
        int samosa = menu.addItem(item("Samosa (2 pieces)", "Crispy beef samosas", 80, snacks));
        menu.addItem(item("Mandazi (3 pieces)", "Freshly fried mandazi", 50, snacks));
        menu.addItem(item("Chips", "Golden fries with a pinch of salt", 150, snacks));
        menu.addItem(item("Meat Pie", "Warm pie with a beef filling", 100, snacks));
        menu.addItem(item("Soda (300ml)", "Cold soda, assorted flavours", 60, drinks));
        menu.addItem(item("Masala Chai", "Hot spiced tea with milk", 50, drinks));
        menu.addItem(item("Fresh Juice", "Mango, passion or mixed fruit", 120, drinks));
        menu.addItem(item("Bottled Water (500ml)", "Still drinking water", 50, drinks));
        menu.addItem(item("Fruit Salad", "Seasonal fruit cup", 120, desserts));
        menu.addItem(item("Cake Slice", "Vanilla or chocolate cake", 150, desserts));

        // two example daily specials for today
        menu.addSpecial(special(pilau, 15));
        menu.addSpecial(special(samosa, 10));
    }

    private static MenuItem item(String name, String description, double price, int categoryId) {
        MenuItem m = new MenuItem();
        m.setName(name);
        m.setDescription(description);
        m.setPrice(price);
        m.setCategoryId(categoryId);
        return m;
    }

    private static DailySpecial special(int itemId, double percent) {
        DailySpecial d = new DailySpecial();
        d.setItemId(itemId);
        d.setDiscountPercent(percent);
        d.setValidOn(LocalDate.now());
        return d;
    }
}
