package cafeteria.ui;

import cafeteria.model.Admin;

/** The administrator's window: reports, menu, categories, specials, users and all orders. */
public class AdminFrame extends DashboardFrame {

    public AdminFrame(Admin admin) {
        super(admin, "Admin");
        addTab("Reports", new ReportsPanel(admin));
        addTab("Menu items", new MenuItemsPanel());
        addTab("Categories", new CategoriesPanel());
        addTab("Daily specials", new SpecialsPanel());
        addTab("Users", new UsersPanel(admin));
        addTab("All orders", new AllOrdersPanel());
        loadSelected();
    }
}
