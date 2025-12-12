import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.Scanner;
import java.sql.*;

public class ProduitsCommandablesService {

    // Produits VRAC commandables : stock > 0, pas périmé, saison OK
    private static final String SQL_VRAC_COMMANDABLE = """
        WITH params AS (
          SELECT TO_NUMBER(TO_CHAR(SYSDATE,'MMDD')) AS mmdd FROM dual
        )
        SELECT 
            p.id_produit,
            p.nom,
            pv.prix_vente_kg_ttc,
            SUM(lv.quantite_kg) AS stock_kg
        FROM produit p
        JOIN produit_vrac pv    ON pv.id_produit = p.id_produit
        JOIN lot_vrac lv        ON lv.id_produit = p.id_produit
        JOIN lot l              ON l.id_lot      = lv.id_lot
        JOIN params pa          ON 1 = 1
        WHERE l.date_peremption > SYSDATE
          AND (
                -- soit aucune saison définie
                NOT EXISTS (
                    SELECT 1 FROM produit_saison ps
                    WHERE ps.id_produit = p.id_produit
                )
                -- soit au moins une saison qui contient la date du jour
                OR EXISTS (
                    SELECT 1 FROM produit_saison ps
                    WHERE ps.id_produit = p.id_produit
                      AND pa.mmdd BETWEEN TO_NUMBER(ps.debut_mmjj) AND TO_NUMBER(ps.fin_mmjj)
                )
              )
        GROUP BY p.id_produit, p.nom, pv.prix_vente_kg_ttc
        HAVING SUM(lv.quantite_kg) > 0
        ORDER BY p.id_produit
        """;

    // Produits PRECOND commandables : stock > 0, pas périmé, saison OK
    private static final String SQL_PRECOND_COMMANDABLE = """
        WITH params AS (
          SELECT TO_NUMBER(TO_CHAR(SYSDATE,'MMDD')) AS mmdd FROM dual
        )
        SELECT 
            p.id_produit,
            p.nom,
            pp.prix_vente_unite_ttc,
            SUM(lp.quantite_unites) AS stock_unites
        FROM produit p
        JOIN produit_precond pp ON pp.id_produit = p.id_produit
        JOIN lot_precond lp     ON lp.id_produit = p.id_produit
        JOIN lot l              ON l.id_lot      = lp.id_lot
        JOIN params pa          ON 1 = 1
        WHERE l.date_peremption > SYSDATE
          AND (
                -- soit aucune saison définie
                NOT EXISTS (
                    SELECT 1 FROM produit_saison ps
                    WHERE ps.id_produit = p.id_produit
                )
                -- soit au moins une saison qui contient la date du jour
                OR EXISTS (
                    SELECT 1 FROM produit_saison ps
                    WHERE ps.id_produit = p.id_produit
                      AND pa.mmdd BETWEEN TO_NUMBER(ps.debut_mmjj) AND TO_NUMBER(ps.fin_mmjj)
                )
              )
        GROUP BY p.id_produit, p.nom, pp.prix_vente_unite_ttc
        HAVING SUM(lp.quantite_unites) > 0
        ORDER BY p.id_produit
        """;

    // ====== VRAC ======
    public static void afficherProduitsVracCommandables(Connection conn) {
        System.out.println("=== Produits VRAC commandables (stock OK + saison OK) ===");

        try (PreparedStatement ps = conn.prepareStatement(SQL_VRAC_COMMANDABLE);
             ResultSet rs = ps.executeQuery()) {

            boolean any = false;

            while (rs.next()) {
                any = true;
                int id = rs.getInt("id_produit");
                String nom = rs.getString("nom");
                double prix = rs.getDouble("prix_vente_kg_ttc");
                double stockKg = rs.getDouble("stock_kg");

                System.out.printf(
                        "[%-3d] %-25s stock = %.2f kg  | prix = %.2f €/kg%n",
                        id, nom, stockKg, prix
                );
            }

            if (!any) {
                System.out.println("Aucun produit vrac commandable (rupture, périmé ou hors saison).");
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL dans afficherProduitsVracCommandables : " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ====== PRECOND ======
    public static void afficherProduitsPrecondCommandables(Connection conn) {
        System.out.println("=== Produits PRECOND commandables (stock OK + saison OK) ===");

        try (PreparedStatement ps = conn.prepareStatement(SQL_PRECOND_COMMANDABLE);
             ResultSet rs = ps.executeQuery()) {

            boolean any = false;

            while (rs.next()) {
                any = true;
                int id = rs.getInt("id_produit");
                String nom = rs.getString("nom");
                double prix = rs.getDouble("prix_vente_unite_ttc");
                int stockUnites = rs.getInt("stock_unites");

                System.out.printf(
                        "[%-3d] %-25s stock = %d unités | prix = %.2f €/u%n",
                        id, nom, stockUnites, prix
                );
            }

            if (!any) {
                System.out.println("Aucun produit préconditionné commandable (rupture, périmé ou hors saison).");
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL dans afficherProduitsPrecondCommandables : " + e.getMessage());
            e.printStackTrace();
        }
    }
    public static void consulterDisponibiliteProduit(Connection conn, Scanner scanner) throws SQLException {
        System.out.println("\n=== Disponibilité d'un produit ===");
        System.out.print("ID du produit : ");
        String input = scanner.nextLine().trim();

        int idProduit;
        try {
            idProduit = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("ID invalide.\n");
            return;
        }

        // 1) Infos de base du produit
        String sqlProduit = """
                SELECT nom, categorie
                FROM produit
                WHERE id_produit = ?
                """;

        String nom = null;
        String categorie = null;

        try (PreparedStatement ps = conn.prepareStatement(sqlProduit)) {
            ps.setInt(1, idProduit);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    nom = rs.getString("nom");
                    categorie = rs.getString("categorie");
                } else {
                    System.out.println("Produit inexistant.\n");
                    return;
                }
            }
        }

        System.out.println("Produit [" + idProduit + "] " + nom + " (" + categorie + ")");

        // 2) Stock VRAC disponible
        String sqlStockVrac = """
                SELECT NVL(SUM(lv.quantite_kg), 0) AS stock_kg
                FROM lot_vrac lv
                JOIN lot l ON l.id_lot = lv.id_lot
                WHERE lv.id_produit = ?
                  AND l.date_peremption > SYSDATE
                """;
        double stockVrac = 0.0;
        try (PreparedStatement ps = conn.prepareStatement(sqlStockVrac)) {
            ps.setInt(1, idProduit);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stockVrac = rs.getDouble("stock_kg");
                }
            }
        }

        // 3) Stock PRECOND disponible
        String sqlStockPrecond = """
                SELECT NVL(SUM(lp.quantite_unites), 0) AS stock_u
                FROM lot_precond lp
                JOIN lot l ON l.id_lot = lp.id_lot
                WHERE lp.id_produit = ?
                  AND l.date_peremption > SYSDATE
                """;
        int stockPrecond = 0;
        try (PreparedStatement ps = conn.prepareStatement(sqlStockPrecond)) {
            ps.setInt(1, idProduit);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stockPrecond = rs.getInt("stock_u");
                }
            }
        }

        // 4) Vérifier s'il est vrac / précond dans le catalogue
        boolean estVrac;
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM produit_vrac WHERE id_produit = ?")) {
            ps.setInt(1, idProduit);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                estVrac = rs.getInt(1) > 0;
            }
        }

        boolean estPrecond;
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM produit_precond WHERE id_produit = ?")) {
            ps.setInt(1, idProduit);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                estPrecond = rs.getInt(1) > 0;
            }
        }

        System.out.println("\n--- Stock disponible ---");
        if (estVrac) {
            System.out.printf("  VRAC      : %.2f kg disponibles%n", stockVrac);
        } else {
            System.out.println("  VRAC      : (ce produit n'existe pas en vrac)");
        }

        if (estPrecond) {
            System.out.printf("  PRECOND   : %d unités disponibles%n", stockPrecond);
        } else {
            System.out.println("  PRECOND   : (ce produit n'existe pas en préconditionné)");
        }

        // 5) Saisonnalité
        String sqlSaison = """
                SELECT debut_mmjj, fin_mmjj
                FROM produit_saison
                WHERE id_produit = ?
                ORDER BY rang
                """;

        try (PreparedStatement ps = conn.prepareStatement(sqlSaison)) {
            ps.setInt(1, idProduit);
            try (ResultSet rs = ps.executeQuery()) {
                boolean hasSeason = false;
                int today = Integer.parseInt(
                        new java.text.SimpleDateFormat("MMdd").format(new java.util.Date())
                );

                System.out.println("\n--- Saisonnalité ---");
                while (rs.next()) {
                    hasSeason = true;
                    int debut = Integer.parseInt(rs.getString("debut_mmjj"));
                    int fin = Integer.parseInt(rs.getString("fin_mmjj"));

                    String txt = String.format("  Période : %02d/%02d → %02d/%02d",
                            debut / 100, debut % 100, fin / 100, fin % 100);
                    System.out.println(txt);

                    if (today >= debut && today <= fin) {
                        System.out.println("  → Aujourd'hui : DANS la saison.");
                    }
                }

                if (!hasSeason) {
                    System.out.println("  Aucune saison définie : disponible toute l'année (côté saison).");
                }
            }
        }

        // 6) Disponibilité sur commande
        String sqlDispoCommande = """
                SELECT delai_disponibilite
                FROM disponibilite_commande
                WHERE id_produit = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sqlDispoCommande)) {
            ps.setInt(1, idProduit);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n--- Sur commande ---");
                if (rs.next()) {
                    int delai = rs.getInt("delai_disponibilite");
                    System.out.println("  Produit SUR COMMANDE, délai moyen : " + delai + " jours.");
                } else {
                    System.out.println("  Pas de délai spécifique : produit en stock classique.");
                }
            }
        }

        System.out.println();
    }
}
