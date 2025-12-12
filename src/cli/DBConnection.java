import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    // ⚠️ ADAPTE CES 3 CONSTANTES À TON ORACLE XE WINDOWS
    private static final String URL = "jdbc:oracle:thin:@oracle1.ensimag.fr:1521:oracle1";
    private static final String USER = "elhanafa";      // ou ton user projet
    private static final String PASSWORD = "elhanafa"; // mets ton vrai mot de passe

    static {
        try {
            Class.forName("oracle.jdbc.driver.OracleDriver");
            System.out.println("Driver Oracle chargé.");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Impossible de charger le driver Oracle", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
