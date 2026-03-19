import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.util.Locale;
import java.util.List;

// ProductManagementSystemUI
// Mao ni main UI saatoang System, gamit ni siya sa pag display sa atoang mga products, ug para ma add, update, delete ang mga products sa atoang system.
// - Gamit kog CardLayout para ma switch siya between Main Menu to Manage Products and vice versa
// - Ang kaning JTable kay para ma display ang mga products sa atoang system, ug para ma select pud siya sa pag update or delete sa product.
// - Gi gamit ang ProductManager para ma manipulate ang mga products sa atoang system, ang UI kay mo call lang siya sa ProductManager para ma add, view, update, delete ang mga products. 
public class ProductManagementSystemUI extends JFrame {
    // Mga ngalan sa cards nga gigamit sa CardLayout (dapat mo-match ni sa names nga gi-add sa cards.add(...)).
    private static final String CARD_MAIN_MENU = "MAIN_MENU";
    private static final String CARD_MANAGE_PRODUCTS = "MANAGE_PRODUCTS";

    // Core/service nga nag-store ug nag-manage sa products.
    private final ProductManager productManager;

    // CardLayout para dali ra mag-ilis ug screen/panel without mo-open ug laing window.
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);

    // Input fields para sa product details.
    private final JTextField nameField = new JTextField(20);
    private final JTextField priceField = new JTextField(20);
    private final JTextField categoryField = new JTextField(20);
    private final JTextField stockQuantityField = new JTextField(20);
    private final JTextField dateAddedField = new JTextField(20);

    // ID dili na nato i-display sa Product Details.
    // Pero need gihapon nato internally para Update/Delete sakto ang product.
    private String selectedProductId = "";

    // Table model nga nag-hold sa rows para sa JTable.
    // Gi-override ang isCellEditable para read-only ang table (ang pag-edit kay sa form ra buhaton).
    private final DefaultTableModel tableModel = new DefaultTableModel(new Object[]{"Name", "ID", "Price", "Category", "Stock Qty", "Date Added"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public ProductManagementSystemUI() {
        super("Product Management System");
        this.productManager = new ProductManager();

        // Basic setup sa window.
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 480));
        setLocationRelativeTo(null);

        // I-register ang mga screens/panels sa CardLayout container.
        cards.add(buildMainMenuPanel(), CARD_MAIN_MENU);
        cards.add(buildManageProductsPanel(), CARD_MANAGE_PRODUCTS);
        setContentPane(cards);

        // Ensure data is persisted when the window is closing.
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                productManager.flush();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                productManager.flush();
            }
        });

        // Kung mo-select ang user ug row sa table, i-copy ang values ngadto sa form fields.
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(this::onTableSelectionChanged);

        configureTableAppearance();

        // I-load ang existing products (kung naa) ngadto sa table.
        refreshTable();

        // Ipakita ang starting screen.
        showMainMenu();
    }

    private void configureTableAppearance() {
        table.setFillsViewportHeight(true);
        table.setRowHeight(24);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.getTableHeader().setReorderingAllowed(false);

        // Column sizing (light touch; keeps UI clean without hiding information)
        if (table.getColumnModel().getColumnCount() >= 6) {
            table.getColumnModel().getColumn(0).setPreferredWidth(220); // Name
            table.getColumnModel().getColumn(1).setPreferredWidth(70);  // ID
            table.getColumnModel().getColumn(2).setPreferredWidth(90);  // Price
            table.getColumnModel().getColumn(3).setPreferredWidth(140); // Category
            table.getColumnModel().getColumn(4).setPreferredWidth(90);  // Stock
            table.getColumnModel().getColumn(5).setPreferredWidth(110); // Date
        }
    }

    // Mohimo sa first screen: simple landing page nga adunay 2 ka buttons.
    private JPanel buildMainMenuPanel() {
        JPanel main = new JPanel(new GridBagLayout());
        main.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Product Management System", SwingConstants.CENTER);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));

        JButton manageBtn = new JButton("Manage Products");
        manageBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        manageBtn.addActionListener(e -> showManageProducts());

        JButton exitBtn = new JButton("Exit");
        exitBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        exitBtn.addActionListener(e -> dispose());

        Dimension buttonSize = new Dimension(200, 34);
        manageBtn.setMaximumSize(buttonSize);
        exitBtn.setMaximumSize(buttonSize);

        content.add(title);
        content.add(Box.createVerticalStrut(24));
        content.add(manageBtn);
        content.add(Box.createVerticalStrut(10));
        content.add(exitBtn);

        main.add(content);
        return main;
    }

    // Mohimo sa Manage Products screen (form + table + action buttons).
    private JPanel buildManageProductsPanel() {
        JPanel manage = new JPanel(new BorderLayout(12, 12));
        manage.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel headerPanel = new JPanel(new BorderLayout());
        JLabel header = new JLabel("Manage Products");
        header.setFont(header.getFont().deriveFont(Font.BOLD, 16f));
        headerPanel.add(header, BorderLayout.WEST);

        JLabel hint = new JLabel("Select a row to update or delete");
        hint.setFont(hint.getFont().deriveFont(Font.PLAIN, 12f));
        hint.setHorizontalAlignment(SwingConstants.RIGHT);
        headerPanel.add(hint, BorderLayout.EAST);

        manage.add(headerPanel, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(12, 12));
        center.add(buildFormPanel(), BorderLayout.NORTH);
        center.add(buildTablePanel(), BorderLayout.CENTER);
        manage.add(center, BorderLayout.CENTER);

        manage.add(buildManageMenuButtonsPanel(), BorderLayout.SOUTH);

        return manage;
    }

    // Mohimo sa input form (Name, Price, Category, Stock Quantity, Date Added). (Ang Product ID matik ug dili na i-display.)
    private JPanel buildFormPanel() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Product Details"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.anchor = GridBagConstraints.LINE_END;
        gbc.fill = GridBagConstraints.NONE;

        Dimension fieldSize = new Dimension(260, 28);
        nameField.setPreferredSize(fieldSize);
        priceField.setPreferredSize(fieldSize);
        categoryField.setPreferredSize(fieldSize);
        stockQuantityField.setPreferredSize(fieldSize);
        dateAddedField.setPreferredSize(fieldSize);

        addFormRow(form, gbc, 0, "Product Name", nameField);
        addFormRow(form, gbc, 1, "Product Price", priceField);
        addFormRow(form, gbc, 2, "Category", categoryField);
        addFormRow(form, gbc, 3, "Stock Quantity", stockQuantityField);
        addFormRow(form, gbc, 4, "Date Added (YYYY-MM-DD)", dateAddedField);

        return form;
    }

    private void addFormRow(JPanel parent, GridBagConstraints gbcBase, int row, String label, JComponent field) {
        GridBagConstraints gbc = (GridBagConstraints) gbcBase.clone();
        gbc.gridy = row;
        gbc.gridx = 0;
        JLabel jLabel = new JLabel(label);
        parent.add(jLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;
        parent.add(field, gbc);
    }

    // I-wrap ang JTable sa scroll pane para maka-scroll kung daghan na ang products.
    private JScrollPane buildTablePanel() {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Products"));
        scrollPane.getViewport().setBackground(table.getBackground());
        return scrollPane;
    }

    // Mga buttons para sa CRUD functionalities (Add/View/Update/Delete).
    private JPanel buildManageMenuButtonsPanel() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));

        JButton addBtn = new JButton("Add Product");
        JButton updateBtn = new JButton("Update Product");
        JButton deleteBtn = new JButton("Delete Product");
        JButton backBtn = new JButton("Back");

        addBtn.addActionListener(e -> onAdd());
        updateBtn.addActionListener(e -> onUpdate());
        deleteBtn.addActionListener(e -> onDelete());
        backBtn.addActionListener(e -> showMainMenu());

        buttons.add(addBtn);
        buttons.add(updateBtn);
        buttons.add(deleteBtn);
        buttons.add(backBtn);

        // Make buttons feel consistent
        Dimension size = new Dimension(130, 32);
        addBtn.setPreferredSize(size);
        updateBtn.setPreferredSize(size);
        deleteBtn.setPreferredSize(size);
        backBtn.setPreferredSize(new Dimension(90, 32));

        return buttons;
    }

    // Table selection event handler: kung naay row nga gi-select, pun-on ang form fields gamit ang data sa row.
    private void onTableSelectionChanged(ListSelectionEvent e) {
        if (e.getValueIsAdjusting()) {
            return;
        }
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }

        // Convert view row -> model row (safe bisag gi-hide nato ang ID column sa view).
        int modelRow = table.convertRowIndexToModel(row);
        nameField.setText(String.valueOf(tableModel.getValueAt(modelRow, 0)));
        selectedProductId = String.valueOf(tableModel.getValueAt(modelRow, 1));
        priceField.setText(String.valueOf(tableModel.getValueAt(modelRow, 2)));
        categoryField.setText(String.valueOf(tableModel.getValueAt(modelRow, 3)));
        stockQuantityField.setText(String.valueOf(tableModel.getValueAt(modelRow, 4)));
        dateAddedField.setText(String.valueOf(tableModel.getValueAt(modelRow, 5)));
    }

    // Handler sa Add button.
    // I-validate sa una ang inputs, dayon mo call sa ProductManager.addProduct(...).
    private void onAdd() {
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        String priceText = priceField.getText() == null ? "" : priceField.getText().trim();
        String category = categoryField.getText() == null ? "" : categoryField.getText().trim();
        String stockText = stockQuantityField.getText() == null ? "" : stockQuantityField.getText().trim();
        String dateText = dateAddedField.getText() == null ? "" : dateAddedField.getText().trim();

        // Basic validations (parehas sa logic sa console, pero pinaagi sa dialog messages).
        if (name.isEmpty()) {
            showError("Product name cannot be empty.");
            return;
        }

        if (category.isEmpty()) {
            showError("Category cannot be empty.");
            return;
        }

        Double price = parsePrice(priceText);
        if (price == null) {
            return;
        }

        Integer stockQuantity = parseStockQuantity(stockText);
        if (stockQuantity == null) {
            return;
        }

        String dateAdded = parseDateAdded(dateText);
        if (dateAdded == null) {
            return;
        }

        if (existsName(name, null)) {
            showError("Duplicate detected: Product name already exists.");
            return;
        }

        // Product ID matik na (system-generated). I-generate ni sa ProductManager.
        Product product = new Product(name, "", price, category, stockQuantity, dateAdded);

        // I-add ang product, dayon i-refresh ang table para makita ang bagong data.
        int before = productManager.getProducts().size();
        productManager.addProduct(product);
        int after = productManager.getProducts().size();

        refreshTable();
        if (after > before) {
            String id = product.getProductId();
            selectRowById(id);
            showInfo("Product added successfully!");
            clearFormAndSelection();
        } else {
            showError("Product was not added. Please check inputs.");
        }
    }

    // Handler sa Update button.
    // Kinahanglan existing nga Product ID, dayon validate name/price, dayon update.
    private void onUpdate() {
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        String priceText = priceField.getText() == null ? "" : priceField.getText().trim();
        String category = categoryField.getText() == null ? "" : categoryField.getText().trim();
        String stockText = stockQuantityField.getText() == null ? "" : stockQuantityField.getText().trim();
        String dateText = dateAddedField.getText() == null ? "" : dateAddedField.getText().trim();

        // Update kinahanglan naay selected product sa table.
        if (table.getSelectedRow() < 0) {
            showError("Please select a product to update.");
            return;
        }

        // ID kuhaon nato internally gikan sa selected row.
        String id = selectedProductId == null ? "" : selectedProductId.trim();
        if (id.isEmpty()) {
            showError("Product ID not found for selected product.");
            return;
        }

        if (name.isEmpty()) {
            showError("Product name cannot be empty.");
            return;
        }

        if (category.isEmpty()) {
            showError("Category cannot be empty.");
            return;
        }

        Double price = parsePrice(priceText);
        if (price == null) {
            return;
        }

        Integer stockQuantity = parseStockQuantity(stockText);
        if (stockQuantity == null) {
            return;
        }

        String dateAdded = parseDateAdded(dateText);
        if (dateAdded == null) {
            return;
        }

        if (!existsId(id)) {
            showError("Product not found!");
            return;
        }

        if (existsName(name, id)) {
            showError("Duplicate detected: Product name already exists.");
            return;
        }

        productManager.updateProduct(id, name, price, category, stockQuantity, dateAdded);
        refreshTable();
        selectRowById(id);
        showInfo("Product updated successfully!");
        clearFormAndSelection();
    }

    // Handler sa Delete button.
    // Mag-delete base sa Product ID.
    private void onDelete() {
        // Delete kinahanglan naay selected product sa table.
        if (table.getSelectedRow() < 0) {
            showError("Please select a product to delete.");
            return;
        }

        String id = selectedProductId == null ? "" : selectedProductId.trim();
        if (id.isEmpty()) {
            showError("Product ID not found for selected product.");
            return;
        }


        if (!existsId(id)) {
            showError("Product not found!");
            return;
        }

        productManager.deleteProduct(id);
        refreshTable();
        clearFormAndSelection();
        showInfo("Product deleted successfully!");
    }

    // Ipakita ang Main Menu card/screen.
    private void showMainMenu() {
        clearFormAndSelection();
        cardLayout.show(cards, CARD_MAIN_MENU);
    }

    // Ipakita ang Manage Products card/screen.
    private void showManageProducts() {
        refreshTable();
        clearFormAndSelection();
        cardLayout.show(cards, CARD_MANAGE_PRODUCTS);
    }

    // I-parse ug i-validate ang price nga string.
    // Mobalik ug null kung invalid (ug mo show ug error dialog), kung okay kay mobalik ang numeric value.
    private Double parsePrice(String priceText) {
        if (priceText.isEmpty()) {
            showError("Product price cannot be empty.");
            return null;
        }
        try {
            double price = Double.parseDouble(priceText);
            if (price < 0) {
                showError("Price cannot be negative.");
                return null;
            }
            return price;
        } catch (NumberFormatException ex) {
            showError("Invalid price. Please enter a number.");
            return null;
        }
    }

    private Integer parseStockQuantity(String stockText) {
        if (stockText.isEmpty()) {
            showError("Stock quantity cannot be empty.");
            return null;
        }
        try {
            int qty = Integer.parseInt(stockText);
            if (qty < 0) {
                showError("Stock quantity cannot be negative.");
                return null;
            }
            return qty;
        } catch (NumberFormatException ex) {
            showError("Invalid stock quantity. Please enter a whole number.");
            return null;
        }
    }

    private String parseDateAdded(String dateText) {
        if (dateText.isEmpty()) {
            showError("Date added cannot be empty.");
            return null;
        }
        try {
            // ISO format: YYYY-MM-DD
            return LocalDate.parse(dateText).toString();
        } catch (Exception ex) {
            showError("Invalid date. Use YYYY-MM-DD.");
            return null;
        }
    }

    // Helper: mo-check kung naa na ba existing nga product with the same ID.
    private boolean existsId(String id) {
        List<Product> products = productManager.getProducts();
        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getProductId().equalsIgnoreCase(id.trim())) {
                return true;
            }
        }
        return false;
    }

    // Helper: mo-check kung ang product name naa na ba existing.
    // excludeProductId gigamit during update: para pwede ang current product mag-keep sa iyang own name.
    private boolean existsName(String name, String excludeProductId) {
        String needle = name == null ? "" : name.trim();
        if (needle.isEmpty()) {
            return false;
        }
        String exclude = excludeProductId == null ? "" : excludeProductId.trim();
        for (Product p : productManager.getProducts()) {
            if (!exclude.isEmpty() && p.getProductId() != null && p.getProductId().equalsIgnoreCase(exclude)) {
                continue;
            }
            if (p.getProductName() != null && p.getProductName().trim().equalsIgnoreCase(needle)) {
                return true;
            }
        }
        return false;
    }

    // I-refresh ang JTable rows base sa list gikan sa ProductManager.
    private void refreshTable() {
        tableModel.setRowCount(0);
        for (Product p : productManager.getProducts()) {
            tableModel.addRow(new Object[]{
                    p.getProductName(),
                    p.getProductId(),
                    p.getProductPrice(),
                    p.getCategory(),
                    p.getStockQuantity(),
                    p.getDateAdded()
            });
        }
    }

    // Convenience: mo-select ug mo-scroll ngadto sa row base sa product ID.
    private void selectRowById(String id) {
        String needle = id == null ? "" : id.trim();
        if (needle.isEmpty()) {
            return;
        }
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            Object value = tableModel.getValueAt(row, 1);
            if (value != null && value.toString().equalsIgnoreCase(needle)) {
                table.setRowSelectionInterval(row, row);
                table.scrollRectToVisible(table.getCellRect(row, 0, true));
                return;
            }
        }
    }

    // I-clear ang form fields ug i-unselect ang bisan unsang table row.
    private void clearFormAndSelection() {
        table.clearSelection();
        nameField.setText("");
        priceField.setText("");
        categoryField.setText("");
        stockQuantityField.setText("");
        dateAddedField.setText("");
        selectedProductId = "";
        nameField.requestFocusInWindow();
    }

    // Mo display ug modal error dialog.
    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // Mo display ug modal info dialog.
    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Info", JOptionPane.INFORMATION_MESSAGE);
    }

    // App entry para i-launch ang UI.
    // Ang SwingUtilities.invokeLater kay para ang Swing components ma-create sa Event Dispatch Thread (EDT).
    public static void launch() {
        SwingUtilities.invokeLater(() -> {
            configureLookAndFeel();
            ProductManagementSystemUI ui = new ProductManagementSystemUI();
            ui.setVisible(true);
        });
    }

    private static void configureLookAndFeel() {
        try {
            // Prefer Nimbus if available for a more modern, clean default.
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if (info.getName() != null && info.getName().toLowerCase(Locale.ROOT).contains("nimbus")) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // If Look & Feel fails, fall back to defaults.
        }
    }
}
