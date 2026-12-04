package cafeteria.model;

import cafeteria.dao.MenuDAO;
import cafeteria.dao.OrderDAO;
import cafeteria.dao.UserDAO;
import java.sql.SQLException;
import java.time.LocalDate;

/** Runs the cafeteria: menu, daily specials, users and reports. */
public class Admin extends User {

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    /** Gives access to Create, Read, Update and Delete for menu items, categories and specials. */
    public MenuDAO manageMenu() {
        return new MenuDAO();
    }

    /** Gives access to Create, Read, Update and Delete for user accounts. */
    public UserDAO manageUsers() {
        return new UserDAO();
    }

    public SalesReport generateReport(LocalDate from, LocalDate to) throws SQLException {
        return new OrderDAO().salesReport(from, to);
    }
}
