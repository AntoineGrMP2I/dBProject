import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;

public class EpicerieGUI {
    private JFrame mainFrame;
    private DatabaseManager dbManager;
    private ProductManager productManager;
    private OrderManager orderManager;
    private AlertManager alertManager;
    private ClientManager clientManager;

    public EpicerieGUI() {
        this.dbManager = DatabaseManager.getInstance();
        this.productManager = new ProductManager(dbManager);
        this.orderManager = new OrderManager(dbManager);
        this.alertManager = new AlertManager(dbManager);
        this.clientManager = new ClientManager(dbManager);
        initialize();
    }

    private void initialize() {
        mainFrame = new JFrame("Épicerie 'Au Valaisan'");
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainFrame.setSize(800, 600);
        mainFrame.setLocationRelativeTo(null);

        createMenuBar();
        createMainPanel();

        // Test database connection
        try {
            dbManager.getConnection();
            JOptionPane.showMessageDialog(mainFrame, "Connected to database successfully!");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(mainFrame, "Database connection failed: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
        }

        mainFrame.setVisible(true);
    }

    private void createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu productsMenu = new JMenu("Products");
        JMenuItem viewProductsItem = new JMenuItem("View Catalog");
        viewProductsItem.addActionListener(e -> showProductCatalog());
        productsMenu.add(viewProductsItem);

        JMenu ordersMenu = new JMenu("commandes");
        JMenuItem newOrderItem = new JMenuItem("Nouvell commande");
        newOrderItem.addActionListener(e -> createNewOrder());
        ordersMenu.add(newOrderItem);

        JMenuItem closeOrderItem = new JMenuItem("Cloturer commande");
        closeOrderItem.addActionListener(e -> closeOrder());
        ordersMenu.add(closeOrderItem);

        JMenu alertsMenu = new JMenu("Alerts");
        JMenuItem viewAlertsItem = new JMenuItem("Alertes de préremption");
        viewAlertsItem.addActionListener(e -> showAlerts());
        alertsMenu.add(viewAlertsItem);

        
        JMenu adminMenu = new JMenu("Administration");
        JMenuItem lossItem = new JMenuItem("Déclarer Perte (Vol/Casse)");
        lossItem.addActionListener(e -> new LossDialog(mainFrame, dbManager).setVisible(true));
        
        JMenuItem gdprItem = new JMenuItem("Anonymiser Client (RGPD)");
        gdprItem.addActionListener(e -> showAnonymizeDialog());
        
        adminMenu.add(lossItem);
        adminMenu.add(gdprItem);
        menuBar.add(adminMenu);

        mainFrame.setJMenuBar(menuBar);
    }

    private void createMainPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout());
        
        // Welcome label
        JLabel welcomeLabel = new JLabel("Épicerie 'Au Valaisan'", JLabel.CENTER);
        welcomeLabel.setFont(new Font("Arial", Font.BOLD, 24));
        welcomeLabel.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));
        
        // Quick action buttons
        JPanel buttonPanel = new JPanel(new GridLayout(2, 2, 11, 11));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(20, 50, 20, 50));
        
        JButton viewCatalogBtn = new JButton("Voir le Catalog");
        viewCatalogBtn.addActionListener(e -> showProductCatalog());
        
        JButton newOrderBtn = new JButton("Créer nouvelle commande");
        newOrderBtn.addActionListener(e -> createNewOrder());
        
        JButton viewAlertsBtn = new JButton("Consulter Alerte de préremption");
        viewAlertsBtn.addActionListener(e -> showAlerts());
        
        JButton closeOrderBtn = new JButton("Cloturer commande");
        closeOrderBtn.addActionListener(e -> closeOrder());
        
        buttonPanel.add(viewCatalogBtn);
        buttonPanel.add(newOrderBtn);
        buttonPanel.add(viewAlertsBtn);
        buttonPanel.add(closeOrderBtn);
        
        mainPanel.add(welcomeLabel, BorderLayout.NORTH);
        mainPanel.add(buttonPanel, BorderLayout.CENTER);
        
        mainFrame.add(mainPanel);
    }

    private void showProductCatalog() {
        try {
            ProductCatalogDialog dialog = new ProductCatalogDialog(mainFrame, productManager);
            dialog.setVisible(true);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(mainFrame, "Error loading products: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void createNewOrder() {
        NewOrderDialog dialog = new NewOrderDialog(mainFrame, orderManager, productManager);
        dialog.setVisible(true);
    }

    private void showAlerts() {
        try {
            AlertsDialog dialog = new AlertsDialog(mainFrame, alertManager);
            dialog.setVisible(true);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(mainFrame, "Error loading alerts: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void closeOrder() {
        String orderIdStr = JOptionPane.showInputDialog(mainFrame, "Entrer ID de la commande :");
        if (orderIdStr != null && !orderIdStr.trim().isEmpty()) {
            try {
                int orderId = Integer.parseInt(orderIdStr);
                orderManager.closeOrder(orderId);
                JOptionPane.showMessageDialog(mainFrame, "Commande " + orderId + " cloturée!");
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(mainFrame, "Entrer un ID  de commande valide",
                    "Error", JOptionPane.ERROR_MESSAGE);
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(mainFrame, "Erreur de cloture de commande: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAnonymizeDialog() {
        String email = JOptionPane.showInputDialog(mainFrame, "Email du client à anonymiser (Irréversible):");
        if (email != null && !email.trim().isEmpty()) {
            int confirm = JOptionPane.showConfirmDialog(mainFrame, 
                "Êtes-vous sûr de vouloir supprimer les données personnelles de " + email + " ?",
                "Confirmation RGPD", JOptionPane.YES_NO_OPTION);
                
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    clientManager.anonymizeClient(email);
                    JOptionPane.showMessageDialog(mainFrame, "Client anonymisé avec succès.");
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(mainFrame, "Erreur: " + ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new EpicerieGUI();
        });
    }
}