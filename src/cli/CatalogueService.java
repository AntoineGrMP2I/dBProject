import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class CatalogueService {

    private static final String SQL_CATALOGUE =
            "SELECT p.id_produit, " +
                    "       p.nom, " +
                    "       p.categorie, " +
                    "       pv.prix_vente_kg_ttc, " +
                    "       pp.prix_vente_unite_ttc " +
                    "FROM   produit p " +
                    "LEFT JOIN produit_vrac   pv ON pv.id_produit = p.id_produit " +
                    "LEFT JOIN produit_precond pp ON pp.id_produit = p.id_produit " +
                    "ORDER BY p.id_produit";

    public static void afficherCatalogue(Connection conn) throws SQLException {
        System.out.println("=== Catalogue produits ===");

        try (PreparedStatement ps = conn.prepareStatement(SQL_CATALOGUE);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("id_produit");
                String nom = rs.getString("nom");
                String categorie = rs.getString("categorie");

                Double prixKg = rs.getDouble("prix_vente_kg_ttc");
                if (rs.wasNull()) prixKg = null;

                Double prixUnite = rs.getDouble("prix_vente_unite_ttc");
                if (rs.wasNull()) prixUnite = null;

                System.out.printf("[%3d] %-25s (%-10s) ",
                        id, nom, categorie);

                if (prixKg != null) {
                    System.out.printf(" VRAC: %.2f €/kg", prixKg);
                }
                if (prixUnite != null) {
                    System.out.printf(" PRECOND: %.2f €/u", prixUnite);
                }
                System.out.println();
            }
        }

        System.out.println(); // ligne vide après le catalogue
    }
}
