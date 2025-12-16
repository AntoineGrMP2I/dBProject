import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.sql.SQLException; 

public class NewOrderDialog extends JDialog {
    private OrderManager orderManager;
    private ProductManager productManager;
    private List<OrderItem> orderItems;
    private DefaultListModel<String> orderListModel;
    private JComboBox<String> clientComboBox;
    private JComboBox<String> addressComboBox;
    private JComboBox<String> deliveryModeBox;
    private Map<String, Integer> clientMap;
    private Map<String, Integer> addressMap;

    public NewOrderDialog(JFrame parent, OrderManager orderManager, ProductManager productManager) {
        super(parent, "Create New Order", true);
        this.orderManager = orderManager;
        this.productManager = productManager;
        this.orderItems = new ArrayList<>();
        this.clientMap = new HashMap<>();
        this.addressMap = new HashMap<>();
        initialize();
        loadClients();
    }

    private void initialize() {
        setSize(700, 600);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout());

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Client info panel
        JPanel clientPanel = new JPanel(new GridLayout(3, 2, 5, 5));
        clientPanel.setBorder(BorderFactory.createTitledBorder("Client and Delivery Info"));
        
        clientComboBox = new JComboBox<>();
        clientPanel.add(new JLabel("Client (Email):"));
        clientPanel.add(clientComboBox);
        
        addressComboBox = new JComboBox<>();
        addressComboBox.setEnabled(false);
        clientPanel.add(new JLabel("Delivery Address:"));
        clientPanel.add(addressComboBox);
        
        deliveryModeBox = new JComboBox<>(new String[]{"RETRAIT", "LIVRAISON"}); 
        clientPanel.add(new JLabel("Delivery Mode:"));
        clientPanel.add(deliveryModeBox);
        
        deliveryModeBox.addActionListener(e -> {
            boolean isDelivery = "LIVRAISON".equals(deliveryModeBox.getSelectedItem());
            addressComboBox.setEnabled(isDelivery);
        });

        clientComboBox.addActionListener(e -> {
            try {
                loadAddresses((String) clientComboBox.getSelectedItem());
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
            }
        });
        
        mainPanel.add(clientPanel, BorderLayout.NORTH);

        // Product list
        JPanel itemPanel = new JPanel(new BorderLayout(5, 5));
        itemPanel.setBorder(BorderFactory.createTitledBorder("Order Items"));

        orderListModel = new DefaultListModel<>();
        JList<String> orderItemsList = new JList<>(orderListModel);
        itemPanel.add(new JScrollPane(orderItemsList), BorderLayout.CENTER);

        // Add Item Controls
        JPanel addItemPanel = new JPanel(new GridLayout(2, 4, 5, 5));
        JTextField productIdField = new JTextField();
        JTextField quantityField = new JTextField();
        JComboBox<String> typeBox = new JComboBox<>(new String[]{"VRAC", "PRECOND"});
        JButton addButton = new JButton("Add Item");

        addItemPanel.add(new JLabel("Product ID:"));
        addItemPanel.add(productIdField);
        addItemPanel.add(new JLabel("Quantity (kg/u):"));
        addItemPanel.add(quantityField);
        addItemPanel.add(new JLabel("Type:"));
        addItemPanel.add(typeBox);
        addItemPanel.add(addButton);
        
        itemPanel.add(addItemPanel, BorderLayout.SOUTH);
        mainPanel.add(itemPanel, BorderLayout.CENTER);

        // Buttons
        JPanel buttonPanel = new JPanel();
        JButton placeOrderBtn = new JButton("Calculate & Place Order");
        JButton closeBtn = new JButton("Cancel");

        placeOrderBtn.addActionListener(e -> placeOrder());
        closeBtn.addActionListener(e -> dispose());
        addButton.addActionListener(e -> addItem(productIdField, quantityField, (String)typeBox.getSelectedItem()));

        buttonPanel.add(placeOrderBtn);
        buttonPanel.add(closeBtn);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }
    
    // ... (Keep loadClients and loadAddresses methods exactly as before) ...
    private void loadClients() {
        clientMap.put("client1@test.com", 1);
        clientMap.put("client2@test.com", 2);
        clientMap.put("client3@test.com", 3);
        clientComboBox.removeAllItems();
        for (String email : clientMap.keySet()) clientComboBox.addItem(email);
    }

    private void loadAddresses(String selectedClient) throws SQLException {
        addressComboBox.removeAllItems();
        addressMap.clear();
        Integer clientId = clientMap.get(selectedClient);
        if (clientId == null) return;
        List<Object[]> addresses = orderManager.getClientAddresses(clientId);
        for (Object[] address : addresses) {
            Integer id = (Integer) address[0];
            String formattedAddress = (String) address[1];
            addressComboBox.addItem(formattedAddress);
            addressMap.put(formattedAddress, id);
        }
    }

    private void addItem(JTextField idField, JTextField qteField, String type) {
        try {
            int productId = Integer.parseInt(idField.getText().trim());
            double quantity = Double.parseDouble(qteField.getText().trim());
            
            if (quantity <= 0) {
                 JOptionPane.showMessageDialog(this, "Quantity must be positive.");
                return;
            }

            // Seasonality Check
            String seasonError = productManager.checkSeasonality(productId);
            if (seasonError != null) {
                JOptionPane.showMessageDialog(this, "Unavailable: " + seasonError, "Seasonality", JOptionPane.WARNING_MESSAGE);
                return; 
            }

            boolean isVrac = "VRAC".equals(type);
            if ((isVrac && !productManager.isProductVrac(productId)) || (!isVrac && !productManager.isProductPrecond(productId))) {
                JOptionPane.showMessageDialog(this, "Invalid packaging type for this product.");
                return;
            }

            OrderItem item = new OrderItem(productId, quantity, type);
            orderItems.add(item);
            orderListModel.addElement(String.format("ID %d | Qte: %.2f | Type: %s", productId, quantity, type));
            
            idField.setText("");
            qteField.setText("");
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    private void placeOrder() {
        if (orderItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Order is empty.");
            return;
        }
        
        String selectedClient = (String) clientComboBox.getSelectedItem();
        String deliveryMode = (String) deliveryModeBox.getSelectedItem(); 
        
        if (selectedClient == null) {
            JOptionPane.showMessageDialog(this, "Select a client.");
            return;
        }

        try {
            Integer clientId = clientMap.get(selectedClient);
            Integer addressId = null;
            double deliveryFee = 0.0;
            double totalWeight = 0.0;

            // 1. Calculate Total Weight
            for (OrderItem item : orderItems) {
                boolean isVrac = "VRAC".equals(item.type);
                double unitWeight = productManager.getProductUnitWeight(item.productId, isVrac);
                
                if (isVrac) {
                    totalWeight += item.quantity; // item.quantity is in kg
                } else {
                    totalWeight += (item.quantity * unitWeight); // quantity * kg_per_unit
                }
            }

            // 2. Calculate Delivery Fee if applicable
            if ("LIVRAISON".equals(deliveryMode)) {
                String selectedAddress = (String) addressComboBox.getSelectedItem();
                addressId = addressMap.get(selectedAddress);
                if (addressId == null) throw new Exception("Select a valid address.");

                deliveryFee = orderManager.getEstimatedDeliveryFee(addressId, totalWeight);
            }

            // 3. Show Confirmation with Fees
            String msg = String.format("Confirm Order?\n\nItems: %d\nTotal Weight: %.2f kg\n\nDelivery Fee: %.2f €\n", 
                orderItems.size(), totalWeight, deliveryFee);
            
            int confirm = JOptionPane.showConfirmDialog(this, msg, "Confirm Order & Fees", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;

            // 4. Create Order
            List<String> orderLines = new ArrayList<>();
            for (OrderItem item : orderItems) {
                orderLines.add(OrderManager.createOrderLine(item.productId, item.quantity, item.type));
            }

            int newOrderId = orderManager.createNewOrder(clientId, "EN_BOUTIQUE", deliveryMode, addressId, orderLines);
            
            String successMsg = String.format("Order Placed!\nID: %d\nFee Applied: %.2f €", newOrderId, deliveryFee);
            JOptionPane.showMessageDialog(this, successMsg, "Success", JOptionPane.INFORMATION_MESSAGE);
            dispose();
            
        } catch (SQLException e) {
             JOptionPane.showMessageDialog(this, "DB Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static class OrderItem {
        int productId;
        double quantity;
        String type;
        OrderItem(int p, double q, String t) { productId = p; quantity = q; type = t; }
    }
}