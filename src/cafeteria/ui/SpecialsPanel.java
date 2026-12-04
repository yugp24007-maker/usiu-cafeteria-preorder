package cafeteria.ui;

import cafeteria.dao.DBConnection;
import cafeteria.dao.MenuDAO;
import cafeteria.model.DailySpecial;
import cafeteria.model.MenuItem;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;

/** CRUD for daily specials: a percentage discount on one item for one day. */
public class SpecialsPanel extends CrudPanel {

    private final MenuDAO dao = new MenuDAO();
    private final List<MenuItem> items = new ArrayList<>();
    private final List<DailySpecial> specials = new ArrayList<>();
    private final JComboBox<String> item = new JComboBox<>();
    private final JSpinner discount = new JSpinner(new SpinnerNumberModel(10, 1, 90, 1));
    private final JSpinner day = new JSpinner(new SpinnerDateModel());

    public SpecialsPanel() {
        super("Daily specials", "Give an item a percentage discount for one day. Customers see it on the menu.",
                "id", "Item", "Discount", "Date", "Status");
        table.getColumn("Discount").setCellRenderer(new TableRenderers.NumberCell());
        table.getColumn("Status").setCellRenderer(new TableRenderers.Status());
        day.setEditor(new JSpinner.DateEditor(day, "dd MMM yyyy"));
        form.addRow("ITEM", item);
        form.addRow("DISCOUNT (%)", discount);
        form.addRow("DATE", day);
        form.finish();
    }

    private static LocalDate toLocal(Object spinnerValue) {
        return ((Date) spinnerValue).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static Date toDate(LocalDate d) {
        return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    @Override
    public void load() {
        Ui.safe(this, () -> {
            items.clear();
            items.addAll(dao.findAllItems());
            String keep = (String) item.getSelectedItem();
            item.removeAllItems();
            for (MenuItem m : items) {
                item.addItem(m.getName());
            }
            if (keep != null) {
                item.setSelectedItem(keep);
            }
            specials.clear();
            specials.addAll(dao.findSpecials());
            List<Object[]> rows = new ArrayList<>();
            for (DailySpecial d : specials) {
                rows.add(new Object[]{d.getSpecialId(), d.getItemName(), Math.round(d.getDiscountPercent()),
                    d.getValidOn().toString(), d.statusText()});
            }
            setRows(rows);
        });
    }

    private DailySpecial read() {
        int idx = item.getSelectedIndex();
        if (idx < 0 || idx >= items.size()) {
            Ui.warn(this, "Please choose an item.");
            return null;
        }
        DailySpecial d = new DailySpecial();
        d.setItemId(items.get(idx).getItemId());
        d.setDiscountPercent(((Number) discount.getValue()).doubleValue());
        d.setValidOn(toLocal(day.getValue()));
        return d;
    }

    private boolean save(DailySpecial d, boolean isNew) throws SQLException {
        try {
            if (isNew) {
                dao.addSpecial(d);
            } else {
                dao.updateSpecial(d);
            }
            return true;
        } catch (SQLException ex) {
            if (DBConnection.isDuplicate(ex)) {
                Ui.warn(this, "That item already has a special on that date.");
                return false;
            }
            throw ex;
        }
    }

    @Override
    protected boolean add() throws Exception {
        DailySpecial d = read();
        return d != null && save(d, true);
    }

    @Override
    protected boolean update(int id) throws Exception {
        DailySpecial d = read();
        if (d == null) {
            return false;
        }
        d.setSpecialId(id);
        return save(d, false);
    }

    @Override
    protected void delete(int id) throws Exception {
        dao.deleteSpecial(id);
    }

    @Override
    protected String deleteQuestion(int id) {
        return "Remove this special?";
    }

    @Override
    protected void show(int id) {
        for (DailySpecial d : specials) {
            if (d.getSpecialId() == id) {
                item.setSelectedItem(d.getItemName());
                discount.setValue((int) Math.round(d.getDiscountPercent()));
                day.setValue(toDate(d.getValidOn()));
            }
        }
    }

    @Override
    protected void resetForm() {
        discount.setValue(10);
        day.setValue(toDate(LocalDate.now()));
        if (item.getItemCount() > 0) {
            item.setSelectedIndex(0);
        }
    }
}
