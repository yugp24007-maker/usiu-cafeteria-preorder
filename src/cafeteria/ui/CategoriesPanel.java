package cafeteria.ui;

import cafeteria.dao.DBConnection;
import cafeteria.dao.MenuDAO;
import cafeteria.model.Category;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JTextField;

/** CRUD for menu categories. */
public class CategoriesPanel extends CrudPanel {

    private final MenuDAO dao = new MenuDAO();
    private final JTextField name = Theme.field(18);

    public CategoriesPanel() {
        super("Categories", "Groups that organise the menu, such as Meals, Snacks and Drinks.", "id", "Category");
        form.addRow("CATEGORY NAME", name);
        form.finish();
    }

    @Override
    public void load() {
        Ui.safe(this, () -> {
            List<Object[]> rows = new ArrayList<>();
            for (Category c : dao.findCategories()) {
                rows.add(new Object[]{c.getCategoryId(), c.getName()});
            }
            setRows(rows);
        });
    }

    private String checked() {
        String n = name.getText().trim();
        if (n.isEmpty()) {
            Ui.warn(this, "Please type a category name.");
            return null;
        }
        return n;
    }

    @Override
    protected boolean add() throws Exception {
        String n = checked();
        if (n == null) {
            return false;
        }
        try {
            dao.addCategory(n);
            return true;
        } catch (SQLException ex) {
            if (DBConnection.isDuplicate(ex)) {
                Ui.warn(this, "A category called \"" + n + "\" already exists.");
                return false;
            }
            throw ex;
        }
    }

    @Override
    protected boolean update(int id) throws Exception {
        String n = checked();
        if (n == null) {
            return false;
        }
        try {
            dao.renameCategory(id, n);
            return true;
        } catch (SQLException ex) {
            if (DBConnection.isDuplicate(ex)) {
                Ui.warn(this, "A category called \"" + n + "\" already exists.");
                return false;
            }
            throw ex;
        }
    }

    @Override
    protected void delete(int id) throws Exception {
        dao.deleteCategory(id);
    }

    @Override
    protected String deleteQuestion(int id) {
        return "Delete this category? Items in it will become uncategorised.";
    }

    @Override
    protected void show(int id) {
        for (int r = 0; r < model.getRowCount(); r++) {
            if (Integer.parseInt(String.valueOf(model.getValueAt(r, 0))) == id) {
                name.setText(String.valueOf(model.getValueAt(r, 1)));
            }
        }
    }

    @Override
    protected void resetForm() {
        name.setText("");
    }
}
