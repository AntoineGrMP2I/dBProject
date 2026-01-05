import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class SimpleQuery {

    private static final String URL      = "jdbc:oracle:thin:@localhost:1521/oracle1";
    private static final String USER     = "greniean";
    private static final String PASSWORD = "greniean";

    public static void main(String[] args) {
        System.out.println("=== Test connexion Oracle ===");

        try {
            Class.forName("oracle.jdbc.driver.OracleDriver");
            System.out.println("Driver Oracle chargé.");
        } catch (ClassNotFoundException e) {
            System.err.println("Impossible de charger le driver Oracle.");
            e.printStackTrace();
            return;
        }

        // Connexion + petite requête
        try (
                Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
                Statement stmt  = conn.createStatement();
                ResultSet rs    = stmt.executeQuery(
                        "SELECT table_name FROM user_tables ORDER BY table_name")
        ) {
            System.out.println("Connexion OK.\nTables dans ce schéma :");
            while (rs.next()) {
                System.out.println(" - " + rs.getString(1));
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL : " + e.getMessage());
            e.printStackTrace();
        }
    }
}
