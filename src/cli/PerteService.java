import java.sql.*;
import java.util.Scanner;

public class PerteService {

    public static void declarerPerteInteractif(Connection conn, Scanner scanner) throws SQLException {
        System.out.println("\n=== Déclarer une perte (vol / casse) ===");

        System.out.print("Type de perte (VOL / CASSE) : ");
        String typePerte = scanner.nextLine().trim().toUpperCase();
        if (!typePerte.equals("VOL") && !typePerte.equals("CASSE")) {
            System.out.println("Type de perte invalide.\n");
            return;
        }

        System.out.print("Type d'article (VRAC / PRECOND / CONTENANT) : ");
        String typeArticle = scanner.nextLine().trim().toUpperCase();
        if (!typeArticle.equals("VRAC") && !typeArticle.equals("PRECOND") && !typeArticle.equals("CONTENANT")) {
            System.out.println("Type d'article invalide.\n");
            return;
        }

        int id;
        double quantite;

        if (!typeArticle.equals("CONTENANT")) {
            System.out.print("ID du produit : ");
        } else {
            System.out.print("ID du contenant : ");
        }
        try {
            id = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("ID invalide.\n");
            return;
        }

        System.out.print("Quantité perdue (kg ou unités) : ");
        try {
            quantite = Double.parseDouble(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Quantité invalide.\n");
            return;
        }
        if (quantite <= 0) {
            System.out.println("Quantité doit être > 0.\n");
            return;
        }

        System.out.print("Commentaire (facultatif) : ");
        String commentaire = scanner.nextLine().trim();

        boolean autoCommitOld = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            // 1) Insérer dans PERTE
            String sqlPerte = """
                    INSERT INTO perte (type_perte, date_perte, commentaire)
                    VALUES (?, SYSDATE, ?)
                    """;

            int idPerte;
            try (PreparedStatement ps = conn.prepareStatement(sqlPerte, new String[] { "ID_PERTE" })) {
                ps.setString(1, typePerte);
                if (commentaire.isEmpty()) {
                    ps.setNull(2, Types.VARCHAR);
                } else {
                    ps.setString(2, commentaire);
                }

                ps.executeUpdate();

                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        idPerte = rs.getInt(1);
                    } else {
                        throw new SQLException("Impossible de récupérer l'ID_PERTE généré.");
                    }
                }
            }

            // 2) Insérer dans la table détaillée
            if (typeArticle.equals("VRAC")) {
                String sql = """
                        INSERT INTO perte_vrac (id_perte, quantite_kg, id_produit)
                        VALUES (?, ?, ?)
                        """;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, idPerte);
                    ps.setDouble(2, quantite);
                    ps.setInt(3, id);
                    ps.executeUpdate();
                }
            } else if (typeArticle.equals("PRECOND")) {
                String sql = """
                        INSERT INTO perte_precond (id_perte, quantite_unites, id_produit)
                        VALUES (?, ?, ?)
                        """;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, idPerte);
                    ps.setInt(2, (int) Math.round(quantite));
                    ps.setInt(3, id);
                    ps.executeUpdate();
                }
            } else { // CONTENANT
                String sql = """
                        INSERT INTO perte_contenant (id_perte, quantite_unites, id_contenant)
                        VALUES (?, ?, ?)
                        """;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, idPerte);
                    ps.setInt(2, (int) Math.round(quantite));
                    ps.setInt(3, id);
                    ps.executeUpdate();
                }
            }

            // Ici on ne modifie pas les LOT_* pour rester simple (la logique FIFO est déjà
            // montrée dans PL/SQL pour la clôture de commande).
            conn.commit();
            System.out.println("Perte déclarée avec succès (ID_PERTE = " + idPerte + ").\n");
        } catch (SQLException e) {
            conn.rollback();
            System.err.println("Erreur lors de la déclaration de perte : " + e.getMessage());
            throw e;
        } finally {
            conn.setAutoCommit(autoCommitOld);
        }
    }
}
