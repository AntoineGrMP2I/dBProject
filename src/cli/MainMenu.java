import java.sql.Connection;
import java.sql.SQLException;
import java.util.Scanner;

public class MainMenu {

    public static void main(String[] args) {

        System.out.println("=== Bio-Shop - Démonstrateur JDBC ===");

        try (Connection conn = DBConnection.getConnection();
             Scanner scanner = new Scanner(System.in)) {
            System.out.println("Utilisateur Oracle: " + conn.getMetaData().getUserName());

            // ---------------------------------------------------------
            // Identification client AVANT le menu
            // ---------------------------------------------------------
            int currentClientId = ClientService.selectionnerOuCreerClient(conn, scanner);
            System.out.println("\n✔ Vous êtes connecté avec ID_CLIENT = " + currentClientId + "\n");

            boolean running = true;
            while (running) {

                System.out.println("------- MENU -------");
                System.out.println("1 - Afficher le catalogue produits");
                System.out.println("2 - Consulter les alertes de péremption");
                System.out.println("3 - Passer une commande");
                System.out.println("4 - Clôturer une commande");
                System.out.println("5 - Lister les produits vrac commandables");
                System.out.println("6 - Produits PRECOND commandables");
                System.out.println("7 - Historique des commandes d'un client");
                System.out.println("8 - Détail d'une commande");
                System.out.println("9 - Anonymiser un client");
                System.out.println("10 - Disponibilité détaillée d'un produit");
                System.out.println("11 - Déclarer une perte (vol / casse)");
                System.out.println("12 - Annuler une commande");
                System.out.println("0 - Quitter");
                System.out.print("Choix : ");

                String choix = scanner.nextLine().trim();
                System.out.println();

                try {
                    switch (choix) {

                        case "1" -> CatalogueService.afficherCatalogue(conn);

                        case "2" -> AlertsService.genererEtAfficherAlertes(conn);

                        case "3" ->
                                CommandeService.passerCommandeInteractif(conn, scanner, currentClientId);

                        case "4" ->
                                CommandeService.cloturerCommandeInteractif(conn, scanner);

                        case "5" ->
                                ProduitsCommandablesService.afficherProduitsVracCommandables(conn);

                        case "6" ->
                                ProduitsCommandablesService.afficherProduitsPrecondCommandables(conn);

                        case "7" ->
                                HistoriqueService.afficherHistoriqueClient(conn, scanner);

                        case "8" ->
                                CommandeService.afficherDetailsCommande(conn, scanner);

                        case "9" ->
                                ClientService.anonymiserClient(conn, scanner);

                        case "10" ->
                                ProduitsCommandablesService.consulterDisponibiliteProduit(conn, scanner);

                        case "11" ->
                                PerteService.declarerPerteInteractif(conn, scanner);
                        case "12" -> CommandeService.annulerCommandeInteractif(conn, scanner);

                        case "0" -> {
                            running = false;
                            System.out.println("Au revoir !");
                        }

                        default -> System.out.println("Choix invalide.\n");
                    }

                } catch (SQLException e) {
                    System.out.println("Erreur SQL : " + e.getMessage());
                }
            }

        } catch (SQLException e) {
            System.out.println("Impossible de se connecter à Oracle : " + e.getMessage());
            e.printStackTrace();
        }
    }
}
