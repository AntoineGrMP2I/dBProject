import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.InputMismatchException;

public class EpicerieApplication {
    private DatabaseManager dbManager;
    private ProductManager productManager;
    private OrderManager orderManager;
    private AlertManager alertManager;
    private LossManager lossManager;
    private ClientManager clientManager;
    
    private Scanner scanner;
    
    public EpicerieApplication() {
        this.dbManager = DatabaseManager.getInstance();
        this.productManager = new ProductManager(dbManager);
        this.orderManager = new OrderManager(dbManager);
        this.alertManager = new AlertManager(dbManager);
        this.lossManager = new LossManager(dbManager);
        this.clientManager = new ClientManager(dbManager);
        this.scanner = new Scanner(System.in);
    }
    
    public void run() {
        System.out.println("=== Application Épicerie 'Au Valaisan' ===");
        
        try {
            dbManager.getConnection();
            
            boolean running = true;
            while (running) {
                displayMainMenu();
                int choice = getIntInput("Choisissez une option: ");
                
                switch (choice) {
                    case 1:
                        consultProducts();
                        break;
                    case 2:
                        placeOrder();
                        break;
                    case 3:
                        viewAlerts();
                        break;
                    case 4:
                        closeOrder();
                        break;
                    case 5:
                        adminMenu();
                        break;
                    case 6:
                        running = false;
                        break;
                    default:
                        System.out.println("Option non reconnue.");
                        break;
                }
            }
            
        } catch (SQLException e) {
            System.err.println("FATAL: Database connection failed: " + e.getMessage());
        } finally {
            dbManager.closeConnection();
            scanner.close();
        }
    }
    
    private void displayMainMenu() {
        System.out.println("\n--- MENU PRINCIPAL ---");
        System.out.println("1. Consulter le catalogue de produits");
        System.out.println("2. Passer une nouvelle commande");
        System.out.println("3. Consulter les alertes de péremption");
        System.out.println("4. Clôturer une commande (Déduction du stock)");
        System.out.println("5. Administration (Pertes / RGPD)");
        System.out.println("6. Quitter");
    }
    
    private void consultProducts() {
        try {
            productManager.consultProducts();
        } catch (SQLException e) {
            System.err.println("Erreur lors de la consultation des produits: " + e.getMessage());
        }
    }
    
    private void placeOrder() {
        try {
            System.out.println("\n--- PASSER COMMANDE ---");
            
            int clientId = getIntInput("Entrez votre ID client (e.g. 1): ");
            
            String modePaiement = "EN_BOUTIQUE";
            String modeRecuperation = getRecuperationMode();
            
            Integer addressId = null;
            if (modeRecuperation.equals("LIVRAISON")) {
                addressId = getIntInput("Entrez l'ID de l'adresse de livraison: ");
            }
            
            List<String> orderLines = new ArrayList<>();
            System.out.println("Ajoutez des produits (tapez 'fin' pour terminer):");
            while (true) {
                System.out.print("ID Produit (ou 'fin'): ");
                String input = scanner.nextLine().trim();
                if (input.equalsIgnoreCase("fin")) break;
                
                try {
                    int productId = Integer.parseInt(input);

                    // Seasonality check
                    String seasonError = productManager.checkSeasonality(productId);
                    if (seasonError != null) {
                        System.out.println("❌ Produit indisponible: " + seasonError);
                        continue; 
                    }

                    System.out.print("Quantité (kg ou u): ");
                    double quantity = scanner.nextDouble();
                    scanner.nextLine(); 
                    
                    System.out.print("Type (VRAC ou PRECOND): ");
                    String type = scanner.nextLine().trim().toUpperCase();
                    
                    if (!type.equals("VRAC") && !type.equals("PRECOND")) {
                        System.out.println("Type invalide. Veuillez réessayer.");
                        continue;
                    }
                    
                    if (productManager.checkProductAvailability(productId, quantity, type.equals("VRAC"))) {
                        orderLines.add(OrderManager.createOrderLine(productId, quantity, type));
                        System.out.println("Ligne ajoutée.");
                    } else {
                        System.out.println("ATTENTION: Stock faible/insuffisant. La commande peut échouer lors de la validation finale.");
                        orderLines.add(OrderManager.createOrderLine(productId, quantity, type));
                    }
                    
                } catch (NumberFormatException | InputMismatchException e) {
                    System.out.println("Entrée invalide.");
                    scanner.nextLine(); 
                } catch (SQLException e) {
                    System.out.println("Erreur SQL lors de la vérification: " + e.getMessage());
                }
            }
            
            if (orderLines.isEmpty()) {
                System.out.println("Commande annulée car vide.");
                return;
            }
            
            int orderId = orderManager.createNewOrder(clientId, modePaiement, modeRecuperation, addressId, orderLines);
            System.out.println("🎉 Commande créée avec succès !");
            System.out.println("📝 NOTEZ VOTRE NUMÉRO DE COMMANDE : " + orderId);
            System.out.println("   (Vous en aurez besoin pour l'étape 'Clôturer')");
            System.out.println("   Statut: EN_PREPARATION.");
            
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création de commande: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Erreur: " + e.getMessage());
        }
    }
    
    private String getRecuperationMode() {
        System.out.println("Mode de récupération: (1) RETRAIT, (2) LIVRAISON");
        while (true) {
            int choice = getIntInput("Choisissez (1 ou 2): ");
            if (choice == 1) return "RETRAIT";
            if (choice == 2) return "LIVRAISON";
            System.out.println("Choix invalide.");
        }
    }
    
    private void viewAlerts() {
        try {
            alertManager.displayExpirationAlerts();
        } catch (SQLException e) {
            System.err.println("Erreur lors de la consultation des alertes: " + e.getMessage());
        }
    }
    
    private void closeOrder() {
        try {
            System.out.print("Entrez l'ID de la commande à clôturer: ");
            int orderId = scanner.nextInt();
            scanner.nextLine(); 
            
            orderManager.closeOrder(orderId); 
            System.out.println("Commande " + orderId + " clôturée avec succès (Stock déduit)!");
            
        } catch (SQLException e) {
             System.err.println("Erreur lors de la clôture de commande: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Erreur (Clôture): Veuillez entrer un ID de commande valide: " + e.getMessage());
            scanner.nextLine(); 
        }
    }
    
    private void adminMenu() {
        boolean inAdmin = true;
        while (inAdmin) {
            System.out.println("\n--- ADMINISTRATION ---");
            System.out.println("1. Déclarer une perte (Vol/Casse)");
            System.out.println("2. Anonymiser un client (RGPD)");
            System.out.println("3. Retour au menu principal");
            
            int choice = getIntInput("Choix: ");
            switch (choice) {
                case 1: declareLoss(); break;
                case 2: anonymizeClient(); break;
                case 3: inAdmin = false; break;
                default: System.out.println("Choix invalide.");
            }
        }
    }

    private void declareLoss() {
        try {
            System.out.println("\n--- DÉCLARATION PERTE ---");
            int productId = getIntInput("ID Produit: ");
            
            System.out.print("Quantité (kg ou u): ");
            while (!scanner.hasNextDouble()) {
                System.out.println("Veuillez entrer un nombre valide.");
                scanner.next();
            }
            double quantity = scanner.nextDouble();
            scanner.nextLine(); 
            
            System.out.print("Type (VRAC ou PRECOND): ");
            String type = scanner.nextLine().trim().toUpperCase();
            if (!type.equals("VRAC") && !type.equals("PRECOND")) {
                System.out.println("❌ Type invalide.");
                return;
            }

            System.out.print("Motif (VOL ou CASSE): ");
            String reason = scanner.nextLine().trim().toUpperCase();
            if (!reason.equals("VOL") && !reason.equals("CASSE")) {
                System.out.println("❌ Motif invalide (utilisez VOL ou CASSE).");
                return;
            }
            
            System.out.print("Commentaire: ");
            String comment = scanner.nextLine();

            lossManager.reportLoss(productId, quantity, reason, type, comment);
            System.out.println("✅ Perte enregistrée et stock mis à jour.");

        } catch (SQLException e) {
            System.err.println("Erreur SQL: " + e.getMessage());
        }
    }

    private void anonymizeClient() {
        try {
            System.out.println("\n--- ANONYMISATION CLIENT (RGPD) ---");
            System.out.print("Entrez l'email du client: ");
            String email = scanner.nextLine().trim();
            
            System.out.print("Êtes-vous sûr de vouloir supprimer les données de " + email + "? (O/N): ");
            String confirm = scanner.nextLine().trim();
            
            if (confirm.equalsIgnoreCase("O")) {
                clientManager.anonymizeClient(email);
                System.out.println("✅ Client anonymisé avec succès.");
            } else {
                System.out.println("Opération annulée.");
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de l'anonymisation: " + e.getMessage());
        }
    }
    
    private int getIntInput(String message) {
        System.out.print(message);
        while (!scanner.hasNextInt()) {
            System.out.println("Veuillez entrer un nombre valide!");
            scanner.next();
            System.out.print(message);
        }
        int input = scanner.nextInt();
        scanner.nextLine(); 
        return input;
    }
    
    public static void main(String[] args) {
        EpicerieApplication app = new EpicerieApplication();
        app.run();
    }
}