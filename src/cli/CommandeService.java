import oracle.jdbc.OracleConnection;
import oracle.sql.ARRAY;
import oracle.sql.ArrayDescriptor;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class CommandeService {

    /* ===========================================================
       1) PASSER UNE COMMANDE + FACTURE AUTOMATIQUE
       =========================================================== */
    public static void passerCommandeInteractif(Connection conn,
                                                Scanner sc,
                                                int currentClientId) throws SQLException {

        System.out.println("=== Passer une commande ===");
        System.out.println("Client ID = " + currentClientId);

        System.out.print("Mode de paiement (EN_LIGNE / EN_BOUTIQUE) : ");
        String modePaiement = sc.nextLine().trim().toUpperCase();

        System.out.print("Mode de récupération (RETRAIT / LIVRAISON) : ");
        String modeRecup = sc.nextLine().trim().toUpperCase();

        Integer idAdresse = null;
        if ("LIVRAISON".equals(modeRecup)) {
            System.out.print("ID adresse livraison : ");
            try {
                idAdresse = Integer.parseInt(sc.nextLine().trim());
            } catch (Exception e) {
                System.out.println("❌ ID adresse invalide.");
                return;
            }
        }

        System.out.print("Nombre de lignes de commande : ");
        int nbLignes;
        try {
            nbLignes = Integer.parseInt(sc.nextLine().trim());
        } catch (Exception e) {
            System.out.println("❌ Nombre invalide.");
            return;
        }

        if (nbLignes <= 0) {
            System.out.println("❌ Nombre de lignes doit être > 0.");
            return;
        }

        List<String> lignes = new ArrayList<>();

        for (int i = 1; i <= nbLignes; i++) {
            System.out.println("--- Ligne " + i + " ---");

            System.out.print("ID produit : ");
            int idP;
            try {
                idP = Integer.parseInt(sc.nextLine().trim());
            } catch (Exception e) {
                System.out.println("❌ ID produit invalide.");
                return;
            }

            System.out.print("Quantité : ");
            double q;
            try {
                q = Double.parseDouble(sc.nextLine().trim());
            } catch (Exception e) {
                System.out.println("❌ Quantité invalide.");
                return;
            }

            System.out.print("Type (VRAC / PRECOND) : ");
            String t = sc.nextLine().trim().toUpperCase();
            if (!t.equals("VRAC") && !t.equals("PRECOND")) {
                System.out.println("❌ Type invalide.");
                return;
            }

            lignes.add(idP + ":" + q + ":" + t);
        }

        /* --- Appel PL/SQL passer_commande(...) --- */
        String call = "{ call passer_commande(?, ?, ?, ?, ?) }";
        int newCommandeId;

        try (CallableStatement cs = conn.prepareCall(call)) {

            cs.setInt(1, currentClientId);
            cs.setString(2, modePaiement);
            cs.setString(3, modeRecup);

            if (idAdresse == null) cs.setNull(4, Types.INTEGER);
            else cs.setInt(4, idAdresse);

            OracleConnection ocon = conn.unwrap(OracleConnection.class);
            ArrayDescriptor desc = ArrayDescriptor.createDescriptor("SYS.ODCIVARCHAR2LIST", ocon);
            ARRAY arr = new ARRAY(desc, ocon, lignes.toArray(new String[0]));
            cs.setArray(5, arr);

            cs.execute();
            System.out.println("✔ Commande enregistrée.");

            newCommandeId = recupererDerniereCommande(conn, currentClientId);

        } catch (SQLException e) {
            if (e.getMessage().contains("ORA-20100"))
                System.out.println("❌ Stock insuffisant.");
            else if (e.getMessage().contains("ORA-20101"))
                System.out.println("❌ Produit hors saison.");
            else
                System.out.println("Erreur SQL : " + e.getMessage());
            return;
        }

        afficherFactureCommande(conn, newCommandeId);
    }

    /* ===========================================================
       1.b Récupérer la dernière commande du client
       =========================================================== */
    private static int recupererDerniereCommande(Connection conn, int idClient) throws SQLException {
        String sql = """
            SELECT id_commande
            FROM commande
            WHERE id_client = ?
            ORDER BY id_commande DESC
            FETCH FIRST 1 ROWS ONLY
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idClient);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        }
        return -1;
    }

    /* ===========================================================
       2) FACTURE COMPLÈTE
       =========================================================== */
    public static void afficherFactureCommande(Connection conn, int idCommande) throws SQLException {

        System.out.println("\n===== 🧾 FACTURE COMMANDE " + idCommande + " =====");

        double total = 0;

        /* --- Lignes produits --- */
        String sqlLignes = """
            SELECT lc.rang_ligne,
                   p.nom,
                   COALESCE(lv.quantite_kg, lp.quantite_unites) AS quantite,
                   lc.prix_unitaire_au_moment,
                   lc.sous_total,
                   CASE 
                     WHEN lv.quantite_kg IS NOT NULL THEN 'VRAC'
                     ELSE 'PRECOND'
                   END AS type
            FROM ligne_commande lc
            LEFT JOIN ligne_vrac lv 
                   ON lv.id_commande = lc.id_commande
                  AND lv.rang_ligne = lc.rang_ligne
            LEFT JOIN ligne_precond lp 
                   ON lp.id_commande = lc.id_commande
                  AND lp.rang_ligne = lc.rang_ligne
            JOIN produit p ON p.id_produit = COALESCE(lv.id_produit, lp.id_produit)
            WHERE lc.id_commande = ?
            ORDER BY lc.rang_ligne
            """;

        try (PreparedStatement ps = conn.prepareStatement(sqlLignes)) {
            ps.setInt(1, idCommande);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                int rang = rs.getInt("rang_ligne");
                String type = rs.getString("type");
                String nom = rs.getString("nom");
                double q = rs.getDouble("quantite");
                double pu = rs.getDouble("prix_unitaire_au_moment");
                double st = rs.getDouble("sous_total");

                total += st;

                System.out.printf(
                        "#%-3d %-7s %-25s qte=%-6.2f PU=%6.2f€ ST=%6.2f€%n",
                        rang, type, nom, q, pu, st
                );
            }
        }

        System.out.printf("Sous-total : %.2f €%n", total);

        /* --- Calcul des frais de livraison via ta fonction PL/SQL --- */
        double fraisLivraison = 0;

        String sqlFrais = "SELECT calcul_frais_livraison(?) AS f FROM dual";

        try (PreparedStatement ps = conn.prepareStatement(sqlFrais)) {
            ps.setInt(1, idCommande);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                fraisLivraison = rs.getDouble("f");
                if (!rs.wasNull()) {
                    System.out.printf("Frais de livraison : %.2f €%n", fraisLivraison);
                    total += fraisLivraison;
                }
            }
        }

        System.out.println("----------------------------------");
        System.out.printf("TOTAL À PAYER : %.2f €%n", total);
        System.out.println("==================================\n");
    }

    /* ===========================================================
       3) CLÔTURER UNE COMMANDE
       =========================================================== */
    public static void cloturerCommandeInteractif(Connection conn, Scanner sc) {
        try {
            System.out.println("=== Clôturer une commande ===");
            System.out.print("ID commande : ");

            int id = Integer.parseInt(sc.nextLine().trim());

            try (CallableStatement cs = conn.prepareCall("{call cloturer_commande(?)}")) {
                cs.setInt(1, id);
                cs.execute();
                System.out.println("✔ Commande clôturée.");
            }

        } catch (Exception e) {
            System.out.println("❌ Erreur : " + e.getMessage());
        }
    }

    /* ===========================================================
       4) DÉTAIL D’UNE COMMANDE
       =========================================================== */
    private static final String SQL_DETAILS = """
        SELECT 
            lc.rang_ligne,
            CASE 
              WHEN lv.quantite_kg IS NOT NULL THEN 'VRAC'
              ELSE 'PRECOND'
            END AS type_ligne,
            p.nom,
            COALESCE(lv.quantite_kg, lp.quantite_unites) AS quantite,
            lc.prix_unitaire_au_moment,
            lc.sous_total
        FROM ligne_commande lc
        LEFT JOIN ligne_vrac lv 
               ON lv.id_commande = lc.id_commande AND lv.rang_ligne = lc.rang_ligne
        LEFT JOIN ligne_precond lp 
               ON lp.id_commande = lc.id_commande AND lp.rang_ligne = lc.rang_ligne
        JOIN produit p ON p.id_produit = COALESCE(lv.id_produit, lp.id_produit)
        WHERE lc.id_commande = ?
        ORDER BY lc.rang_ligne
        """;

    public static void afficherDetailsCommande(Connection conn, Scanner sc) {
        System.out.println("=== Détail d'une commande ===");
        System.out.print("ID commande : ");

        int id;
        try {
            id = Integer.parseInt(sc.nextLine().trim());
        } catch (Exception e) {
            System.out.println("❌ ID invalide.");
            return;
        }

        try (PreparedStatement ps = conn.prepareStatement(SQL_DETAILS)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();

            boolean any = false;
            double total = 0;

            while (rs.next()) {
                any = true;

                int rang = rs.getInt("rang_ligne");
                String type = rs.getString("type_ligne");
                String nom = rs.getString("nom");
                double q = rs.getDouble("quantite");
                double pu = rs.getDouble("prix_unitaire_au_moment");
                double st = rs.getDouble("sous_total");

                total += st;

                System.out.printf("#%d %-7s %-25s qte=%.2f PU=%.2f ST=%.2f%n",
                        rang, type, nom, q, pu, st);
            }

            if (!any) System.out.println("❌ Aucune ligne.");
            else System.out.printf("Total lignes : %.2f €%n", total);

        } catch (SQLException e) {
            System.out.println("Erreur SQL : " + e.getMessage());
        }
    }

    /* ===========================================================
       5) ANNULER UNE COMMANDE
       =========================================================== */
    public static void annulerCommandeInteractif(Connection conn, Scanner sc) {
        System.out.println("=== Annuler une commande ===");
        System.out.print("ID commande : ");

        try {
            int id = Integer.parseInt(sc.nextLine().trim());

            try (CallableStatement cs = conn.prepareCall("{ call ANNULER_COMMANDE(?) }")) {
                cs.setInt(1, id);
                cs.execute();
                System.out.println("✔ Commande annulée !");
            }

        } catch (Exception e) {
            System.out.println("❌ Erreur : " + e.getMessage());
        }
    }
}
