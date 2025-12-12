import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AlertsService {

    // Cette requête liste les lots qui périment dans <= 7 jours
    // + le prix actuel du produit (vrac ou précond)
    private static final String SQL_ALERTES =
            "SELECT l.id_lot, p.id_produit, p.nom, " +
                    "       l.date_peremption, " +
                    "       'VRAC' AS type_produit, " +
                    "       pv.prix_vente_kg_ttc AS prix " +
                    "FROM   lot l " +
                    "JOIN   lot_vrac lv ON lv.id_lot = l.id_lot " +
                    "JOIN   produit p   ON p.id_produit = lv.id_produit " +
                    "JOIN   produit_vrac pv ON pv.id_produit = lv.id_produit " +
                    "WHERE  l.date_peremption BETWEEN SYSDATE AND SYSDATE + 7 " +
                    "UNION ALL " +
                    "SELECT l.id_lot, p.id_produit, p.nom, " +
                    "       l.date_peremption, " +
                    "       'PRECOND' AS type_produit, " +
                    "       pp.prix_vente_unite_ttc AS prix " +
                    "FROM   lot l " +
                    "JOIN   lot_precond lp ON lp.id_lot = l.id_lot " +
                    "JOIN   produit p      ON p.id_produit = lp.id_produit " +
                    "JOIN   produit_precond pp ON pp.id_produit = lp.id_produit " +
                    "WHERE  l.date_peremption BETWEEN SYSDATE AND SYSDATE + 7 " +
                    "ORDER BY date_peremption, type_produit, id_lot";

    public static void genererEtAfficherAlertes(Connection conn) throws SQLException {
        System.out.println("=== Alertes de péremption ===");

        // 1) Appel de ta procédure PL/SQL : ajuste les prix (-30%)
        try (CallableStatement cs = conn.prepareCall("{call generer_alertes_peremption}")) {
            cs.execute();
            System.out.println("Procédure PL/SQL generer_alertes_peremption exécutée.");
            System.out.println("(Prix mis à jour pour les lots qui périment bientôt)\n");
        }

        // 2) Afficher les lots concernés + nouveaux prix
        try (PreparedStatement ps = conn.prepareStatement(SQL_ALERTES);
             ResultSet rs = ps.executeQuery()) {

            boolean found = false;

            while (rs.next()) {
                found = true;

                int idLot = rs.getInt("id_lot");
                int idProduit = rs.getInt("id_produit");
                String nom = rs.getString("nom");
                java.sql.Date datePeremp = rs.getDate("date_peremption");
                String type = rs.getString("type_produit");
                double prix = rs.getDouble("prix");

                System.out.printf(
                        "Lot %3d | Produit %3d %-25s | Type %-7s | Péremption %s | Prix : %.2f €%n",
                        idLot, idProduit, nom, type,
                        datePeremp.toString(), prix
                );
            }

            if (!found) {
                System.out.println("Aucun lot à périmer dans les 7 jours.");
            }
        }

        System.out.println();
    }
}
