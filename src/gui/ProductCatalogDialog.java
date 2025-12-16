import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList;

public class ProductCatalogDialog extends JDialog {
    private ProductManager productManager;
    private JTable productTable;

    public ProductCatalogDialog(JFrame parent, ProductManager productManager) throws SQLException {
        super(parent, "Product Catalog", true);
        this.productManager = productManager;
        initialize();
        loadProductData();
    }

    private void initialize() {
        setSize(900, 500);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout());

        // Table
        String[] columns = {"ID", "Name", "Category", "Price", "Stock", "Packaging", "Seasonality"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Make table non-editable
            }
        };
        productTable = new JTable(model);
        JScrollPane scrollPane = new JScrollPane(productTable);

        // Refresh button
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> {
            try {
                loadProductData();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error loading products: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Close button
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(refreshButton);
        buttonPanel.add(closeButton);

        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void loadProductData() throws SQLException {
    DefaultTableModel model = (DefaultTableModel) productTable.getModel();
    model.setRowCount(0); // Clear existing data
    
    List<Object[]> products = productManager.getProductCatalogData();
    for (Object[] product : products) {
        model.addRow(product);
    }
    
    if (products.isEmpty()) {
        JOptionPane.showMessageDialog(this, "No products found in database.",
            "Info", JOptionPane.INFORMATION_MESSAGE);
    }
}
}