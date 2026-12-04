package cafeteria.ui;

import cafeteria.dao.MenuDAO;
import cafeteria.model.Cart;
import cafeteria.model.MenuItem;
import cafeteria.util.Money;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** READ: the menu the customer browses. Search, filter by category, see today's specials, add to cart. */
public class MenuPanel extends JPanel implements Refreshable {

    private static final String ALL = "All categories";

    private final Cart cart;
    private final DefaultTableModel model = Theme.readOnlyModel("id", "Item", "Category", "Description", "Price", "Offer");
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final JTextField search = Theme.field(18);
    private final JComboBox<String> category = new JComboBox<>();
    private final JCheckBox specialsOnly = new JCheckBox("Today's specials only");
    private final JSpinner qty = new JSpinner(new SpinnerNumberModel(1, 1, Cart.MAX_PER_ITEM, 1));
    private final JLabel status = new JLabel(" ");
    private final List<MenuItem> items = new ArrayList<>();
    private boolean loading;

    public MenuPanel(Cart cart) {
        this.cart = cart;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // ---- top: heading and filters
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        JLabel title = Theme.title("Today's menu");
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = Theme.muted("Pick what you like, add it to your cart, then pay. Prices already include today's specials.");
        sub.setAlignmentX(LEFT_ALIGNMENT);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        filters.setAlignmentX(LEFT_ALIGNMENT);
        filters.setBorder(new EmptyBorder(12, 0, 0, 0));
        category.setFont(Theme.font(Font.PLAIN, 14f));
        category.setPreferredSize(new java.awt.Dimension(190, 38));
        specialsOnly.setOpaque(false);
        specialsOnly.setFont(Theme.font(Font.PLAIN, 14f));
        RoundedButton refresh = Theme.ghostButton("Refresh");
        refresh.addActionListener(e -> load());
        filters.add(Theme.fieldLabel("SEARCH"));
        filters.add(search);
        filters.add(category);
        filters.add(specialsOnly);
        filters.add(refresh);
        north.add(title);
        north.add(sub);
        north.add(filters);
        add(north, BorderLayout.NORTH);

        // ---- middle: the table
        Theme.styleTable(table);
        table.setRowSorter(sorter);
        Ui.hideFirstColumn(table);
        table.getColumn("Price").setCellRenderer(new TableRenderers.MoneyCell());
        table.getColumn("Offer").setCellRenderer(new TableRenderers.Status() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                java.awt.Component comp = super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                setForeground(Theme.GREEN);
                return comp;
            }
        });
        table.getColumn("Item").setPreferredWidth(190);
        table.getColumn("Category").setPreferredWidth(110);
        table.getColumn("Description").setPreferredWidth(300);
        table.getColumn("Price").setPreferredWidth(120);
        table.getColumn("Offer").setPreferredWidth(230);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    addToCart(); // double-click adds the item
                }
            }
        });
        add(Theme.scroll(table), BorderLayout.CENTER);

        // ---- bottom: quantity and the Add button
        RoundedPanel bar = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        bar.setBorder(new EmptyBorder(12, 16, 12, 16));
        qty.setFont(Theme.font(Font.PLAIN, 15f));
        qty.setPreferredSize(new java.awt.Dimension(70, 38));
        RoundedButton add = Theme.primaryButton("Add to cart");
        add.addActionListener(e -> addToCart());
        status.setFont(Theme.font(Font.BOLD, 13f));
        status.setForeground(Theme.GREEN);
        bar.add(Theme.fieldLabel("QUANTITY"));
        bar.add(qty);
        bar.add(add);
        bar.add(status);
        add(bar, BorderLayout.SOUTH);

        Ui.onTextChange(search, this::applyFilter);
        category.addActionListener(e -> applyFilter());
        specialsOnly.addActionListener(e -> applyFilter());
    }

    @Override
    public void load() {
        Ui.safe(this, () -> fill(new MenuDAO().findAvailableItems()));
    }

    private void fill(List<MenuItem> list) {
        int keep = Ui.selectedId(table);
        items.clear();
        items.addAll(list);
        model.setRowCount(0);
        Set<String> names = new TreeSet<>();
        for (MenuItem m : list) {
            String cat = m.getCategoryName() == null ? "Other" : m.getCategoryName();
            names.add(cat);
            String offer = m.hasSpecial()
                    ? "-" + Math.round(m.getDiscountPercent()) + "% today (was " + Money.fmt(m.getPrice()) + ")" : "";
            model.addRow(new Object[]{m.getItemId(), m.getName(), cat, m.getDescription(), m.getEffectivePrice(), offer});
        }
        loading = true;
        String selected = (String) category.getSelectedItem();
        category.removeAllItems();
        category.addItem(ALL);
        for (String n : names) {
            category.addItem(n);
        }
        category.setSelectedItem(selected != null && names.contains(selected) ? selected : ALL);
        loading = false;
        applyFilter();
        Ui.selectById(table, keep);
    }

    private void applyFilter() {
        if (loading) {
            return;
        }
        List<RowFilter<DefaultTableModel, Integer>> filters = new ArrayList<>();
        String q = search.getText().trim();
        if (!q.isEmpty()) {
            filters.add(RowFilter.<DefaultTableModel, Integer>regexFilter("(?i)" + Pattern.quote(q), 1, 2, 3));
        }
        String cat = (String) category.getSelectedItem();
        if (cat != null && !ALL.equals(cat)) {
            filters.add(RowFilter.<DefaultTableModel, Integer>regexFilter("^" + Pattern.quote(cat) + "$", 2));
        }
        if (specialsOnly.isSelected()) {
            filters.add(RowFilter.<DefaultTableModel, Integer>regexFilter("%", 5));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    private void addToCart() {
        int id = Ui.selectedId(table);
        if (id < 0) {
            Ui.info(this, "Please click an item in the menu first.");
            return;
        }
        MenuItem item = null;
        for (MenuItem m : items) {
            if (m.getItemId() == id) {
                item = m;
            }
        }
        if (item == null) {
            return;
        }
        int q = (Integer) qty.getValue();
        if (cart.add(item, q)) {
            status.setText("Added " + q + " x " + item.getName() + " to your cart.");
            qty.setValue(1);
        } else {
            Ui.warn(this, "You can order at most " + Cart.MAX_PER_ITEM + " of the same item.");
        }
    }
}
