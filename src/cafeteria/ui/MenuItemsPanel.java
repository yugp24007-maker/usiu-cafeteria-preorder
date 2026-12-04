package cafeteria.ui;

import cafeteria.dao.DBConnection;
import cafeteria.dao.MenuDAO;
import cafeteria.model.Category;
import cafeteria.model.MenuItem;
import cafeteria.util.Validator;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JTextField;

/** CRUD for menu items (the Admin's "manage menu" use case). */
public class MenuItemsPanel extends CrudPanel {

    private static final String NONE = "(no category)";

    private final MenuDAO dao = new MenuDAO();
    private final List<MenuItem> items = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();
    private final JTextField name = Theme.field(18);
    private final JTextField description = Theme.field(18);
    private final JTextField price = Theme.field(18);
    private final JComboBox<String> category = new JComboBox<>();
    private final JCheckBox available = new JCheckBox("Available to order", true);

    public MenuItemsPanel() {
        super("Menu items", "Add, change or remove what the cafeteria sells. Untick Available to hide an item for today.",
                "id", "Item", "Category", "Description", "Price", "Available");
        table.getColumn("Price").setCellRenderer(new TableRenderers.MoneyCell());
        table.getColumn("Available").setCellRenderer(new TableRenderers.Status());
        table.getColumn("Description").setPreferredWidth(280);
        available.setOpaque(false);
        available.setFont(Theme.font(java.awt.Font.PLAIN, 14f));
        form.addRow("NAME", name);
        form.addRow("DESCRIPTION", description);
        form.addRow("PRICE (KSh)", price);
        form.addRow("CATEGORY", category);
        form.addPlain(available, 12);
        form.finish();
    }

    @Override
    public void load() {
        Ui.safe(this, () -> {
            items.clear();
            items.addAll(dao.findAllItems());
            categories.clear();
            categories.addAll(dao.findCategories());
            String keep = (String) category.getSelectedItem();
            category.removeAllItems();
            category.addItem(NONE);
            for (Category c : categories) {
                category.addItem(c.getName());
            }
            if (keep != null) {
                category.setSelectedItem(keep);
            }
            List<Object[]> rows = new ArrayList<>();
            for (MenuItem m : items) {
                rows.add(new Object[]{m.getItemId(), m.getName(),
                    m.getCategoryName() == null ? "-" : m.getCategoryName(), m.getDescription(),
                    m.getPrice(), m.isAvailable() ? "Yes" : "No"});
            }
            setRows(rows);
        });
    }

    /** Reads and checks the form; returns null (after telling the user) when something is wrong. */
    private MenuItem read() {
        String n = name.getText().trim();
        if (n.isEmpty()) {
            Ui.warn(this, "Please type the item name.");
            return null;
        }
        double p = Validator.parsePrice(price.getText());
        if (p < 0) {
            Ui.warn(this, "Please type a valid price greater than 0, for example 150 or 149.50.");
            return null;
        }
        MenuItem m = new MenuItem();
        m.setName(n);
        m.setDescription(description.getText().trim());
        m.setPrice(p);
        m.setAvailable(available.isSelected());
        int idx = category.getSelectedIndex();
        m.setCategoryId(idx <= 0 || idx > categories.size() ? 0 : categories.get(idx - 1).getCategoryId());
        return m;
    }

    @Override
    protected boolean add() throws Exception {
        MenuItem m = read();
        if (m == null) {
            return false;
        }
        try {
            dao.addItem(m);
            return true;
        } catch (SQLException ex) {
            if (DBConnection.isDuplicate(ex)) {
                Ui.warn(this, "An item called \"" + m.getName() + "\" already exists.");
                return false;
            }
            throw ex;
        }
    }

    @Override
    protected boolean update(int id) throws Exception {
        MenuItem m = read();
        if (m == null) {
            return false;
        }
        m.setItemId(id);
        try {
            dao.updateItem(m);
            return true;
        } catch (SQLException ex) {
            if (DBConnection.isDuplicate(ex)) {
                Ui.warn(this, "An item called \"" + m.getName() + "\" already exists.");
                return false;
            }
            throw ex;
        }
    }

    @Override
    protected void delete(int id) throws Exception {
        boolean erased = dao.deleteItem(id);
        if (!erased) {
            Ui.info(this, "This item appears in past orders, so it was archived instead of erased.\n"
                    + "It no longer shows on the menu.");
        }
    }

    @Override
    protected String deleteQuestion(int id) {
        return "Delete this menu item?";
    }

    @Override
    protected void show(int id) {
        for (MenuItem m : items) {
            if (m.getItemId() == id) {
                name.setText(m.getName());
                description.setText(m.getDescription());
                price.setText(String.valueOf(m.getPrice()));
                available.setSelected(m.isAvailable());
                category.setSelectedItem(m.getCategoryName() == null ? NONE : m.getCategoryName());
            }
        }
    }

    @Override
    protected void resetForm() {
        name.setText("");
        description.setText("");
        price.setText("");
        available.setSelected(true);
        category.setSelectedIndex(0);
    }
}
