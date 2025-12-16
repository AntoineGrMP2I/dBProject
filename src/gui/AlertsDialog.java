import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class AlertsDialog extends JDialog {
    private AlertManager alertManager;
    private JTable alertsTable;
    private JButton applyDiscountsBtn; // Promote to field to access in listeners

    public AlertsDialog(JFrame parent, AlertManager alertManager) throws SQLException {
        super(parent, "Expiration Alerts", true);
        this.alertManager = alertManager;
        initialize();
        loadAlertsData();
    }

    private void initialize() {
        setSize(800, 400);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout());

        // Table
        String[] columns = {"Product ID", "Product Name", "Type", "Quantity", "Expiry Date", "Days Left", "Limit Type", "Current Price", "Action"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        alertsTable = new JTable(model);
        JScrollPane scrollPane = new JScrollPane(alertsTable);

        // Buttons
        JPanel buttonPanel = new JPanel();
        applyDiscountsBtn = new JButton("Apply Automatic Discounts (-30%)"); // Initialize field
        JButton refreshBtn = new JButton("Refresh");
        JButton closeBtn = new JButton("Close");

        applyDiscountsBtn.addActionListener(e -> applyDiscounts());
        
        refreshBtn.addActionListener(e -> {
            try {
                loadAlertsData();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error loading alerts: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        closeBtn.addActionListener(e -> dispose());

        buttonPanel.add(applyDiscountsBtn);
        buttonPanel.add(refreshBtn);
        buttonPanel.add(closeBtn);

        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void loadAlertsData() throws SQLException {
        DefaultTableModel model = (DefaultTableModel) alertsTable.getModel();
        model.setRowCount(0);
        
        List<Object[]> alerts = alertManager.getExpirationAlerts();
        for (Object[] alert : alerts) {
            model.addRow(alert);
        }
        
        if (alerts.isEmpty()) {
            // Optional: Disable button if no alerts exist
            applyDiscountsBtn.setEnabled(false);
            JOptionPane.showMessageDialog(this, "No expiration alerts found.", "Info", JOptionPane.INFORMATION_MESSAGE);
        } else {
            applyDiscountsBtn.setEnabled(true);
        }
    }

    private void applyDiscounts() {
        try {
            int confirm = JOptionPane.showConfirmDialog(this, 
                "Apply 30% discount to all products expiring within 7 days?\n(This will only apply once per day per product)",
                "Confirm Discounts", JOptionPane.YES_NO_OPTION);
            
            if (confirm == JOptionPane.YES_OPTION) {
                alertManager.applyAutomaticDiscounts();
                
                // UX FIX: Disable button to prevent double-clicking
                applyDiscountsBtn.setEnabled(false); 
                applyDiscountsBtn.setText("Discounts Applied");
                
                JOptionPane.showMessageDialog(this, "Automatic discounts applied successfully!");
                loadAlertsData(); // Refresh table to show new prices
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error applying discounts: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}