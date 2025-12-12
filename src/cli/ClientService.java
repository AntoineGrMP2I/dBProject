import java.sql.*;
import java.util.Scanner;

public class ClientService {

    // ====================== LECTURE SÉCURISÉE DES DONNÉES ======================

    private static String lireTexteObligatoire(Scanner sc, String label) {
        while (true) {
            System.out.print(label + " : ");
            String s = sc.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.println("❗ Valeur obligatoire.");
        }
    }

    private static String lireEmail(Scanner sc) {
        while (true) {
            System.out.print("Email : ");
            String email = sc.nextLine().trim();
            if (email.contains("@") && email.contains(".")) return email;

            System.out.println("❗ Email invalide.");
        }
    }

    private static String lireTelephone(Scanner sc) {
        System.out.print("Téléphone (optionnel) : ");
        String tel = sc.nextLine().trim();
        return tel.isEmpty() ? null : tel;
    }

    // ====================== CRÉATION D’UN NOUVEAU CLIENT ======================

    public static int creerNouveauClient(Connection con, Scanner sc) throws SQLException {

        System.out.println("=== Création d'un nouveau client ===");

        String email  = lireEmail(sc);
        String nom    = lireTexteObligatoire(sc, "Nom");
        String prenom = lireTexteObligatoire(sc, "Prénom");
        String tel    = lireTelephone(sc);

        con.setAutoCommit(false);

        try {
            // ---------------------------------------------------------
            // 1) Calcule l’ID suivant (max + 1)
            // ---------------------------------------------------------
            int newId;

            String sqlMax = "SELECT NVL(MAX(id_client), 0) + 1 FROM id_client";
            try (PreparedStatement ps = con.prepareStatement(sqlMax);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                newId = rs.getInt(1);
            }

            // ---------------------------------------------------------
            // 2) Insérer l’ID manuellement dans ID_CLIENT
            // ---------------------------------------------------------
            String sqlInsertId = "INSERT INTO id_client (id_client) VALUES (?)";
            try (PreparedStatement ps = con.prepareStatement(sqlInsertId)) {
                ps.setInt(1, newId);
                ps.executeUpdate();
            }

            // ---------------------------------------------------------
            // 3) Insérer informations personnelles
            // ---------------------------------------------------------
            String sqlInfo = """
                INSERT INTO information_client (id_client, email, nom, prenom, telephone)
                VALUES (?, ?, ?, ?, ?)
                """;

            try (PreparedStatement ps = con.prepareStatement(sqlInfo)) {
                ps.setInt(1, newId);
                ps.setString(2, email);
                ps.setString(3, nom);
                ps.setString(4, prenom);

                if (tel == null) ps.setNull(5, Types.VARCHAR);
                else ps.setString(5, tel);

                ps.executeUpdate();
            }

            con.commit();
            System.out.println("✅ Client créé avec ID = " + newId);
            return newId;

        } catch (SQLException e) {
            con.rollback();
            throw e;
        }
    }

    // ====================== IDENTIFICATION DU CLIENT ======================

    public static int selectionnerOuCreerClient(Connection con, Scanner sc) throws SQLException {

        System.out.println("=== Identification client ===");
        System.out.println("1 - J'ai déjà un ID client");
        System.out.println("2 - Je suis un nouveau client");
        System.out.print("Choix : ");

        String choix = sc.nextLine().trim();

        // ---- EXISTANT ----
        if (choix.equals("1")) {

            while (true) {
                System.out.print("Votre ID client : ");
                String txt = sc.nextLine().trim();

                try {
                    int id = Integer.parseInt(txt);

                    String sql = "SELECT COUNT(*) FROM information_client WHERE id_client = ?";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setInt(1, id);
                        try (ResultSet rs = ps.executeQuery()) {
                            rs.next();
                            if (rs.getInt(1) == 1) {
                                System.out.println("✔ Client trouvé.");
                                return id;
                            }
                        }
                    }

                    System.out.println("❗ Aucun client avec cet ID.");

                } catch (NumberFormatException e) {
                    System.out.println("❗ Format invalide.");
                }
            }
        }

        // ---- NOUVEAU ----
        return creerNouveauClient(con, sc);
    }

    // ====================== ANONYMISATION ======================

    public static void anonymiserClient(Connection conn, Scanner scanner) throws SQLException {

        System.out.println("=== Anonymisation d'un client ===");
        System.out.print("ID_CLIENT : ");
        String txt = scanner.nextLine().trim();

        int id;
        try {
            id = Integer.parseInt(txt);
        } catch (NumberFormatException e) {
            System.out.println("❗ ID invalide.");
            return;
        }

        String sql = """
            UPDATE information_client
               SET email = 'anon_' || id_client || '@example.com',
                   nom = 'ANONYME',
                   prenom = 'ANONYME',
                   telephone = NULL
             WHERE id_client = ?
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);

            int rows = ps.executeUpdate();
            if (rows == 0) System.out.println("❗ Aucun client trouvé.");
            else System.out.println("✔ Données client anonymisées");
        }
    }
}
