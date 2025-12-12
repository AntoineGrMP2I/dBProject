import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class HistoriqueService {

    private static final String SQL_HISTO_CLIENT = """
        SELECT 
            c.id_commande,
            c.date_heure,
            c.statut,
            c.mode_paiement,
            c.mode_recuperation,
            NVL(SUM(lc.sous_total), 0) AS montant_total
        FROM commande c
        LEFT JOIN ligne_commande lc 
            ON lc.id_commande = c.id_commande
        WHERE c.id_client = ?
        GROUP BY c.id_commande, c.date_heure, c.statut, c.mode_paiement, c.mode_recuperation
        ORDER BY c.date_heure DESC
        """;

    public static void afficherHistoriqueClient(Connection conn, Scanner scanner) {
        System.out.println("=== Historique des commandes d'un client ===");
        System.out.print("ID client : ");
        int idClient;
        try {
            idClient = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("ID client invalide.");
            return;
        }

        try (PreparedStatement ps = conn.prepareStatement(SQL_HISTO_CLIENT)) {
            ps.setInt(1, idClient);

            try (ResultSet rs = ps.executeQuery()) {
                boolean any = false;

                while (rs.next()) {
                    any = true;
                    int idCommande = rs.getInt("id_commande");
                    String dateHeure = rs.getString("date_heure");
                    String statut = rs.getString("statut");
                    String modePaiement = rs.getString("mode_paiement");
                    String modeRecup = rs.getString("mode_recuperation");
                    double montant = rs.getDouble("montant_total");

                    System.out.printf(
                            "Commande %-5d | %s | statut=%-13s | payement=%-10s | recup=%-8s | total=%.2f €%n",
                            idCommande, dateHeure, statut, modePaiement, modeRecup, montant
                    );
                }

                if (!any) {
                    System.out.println("Aucune commande trouvée pour ce client.");
                }
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL dans afficherHistoriqueClient : " + e.getMessage());
            e.printStackTrace();
        }
    }
}
