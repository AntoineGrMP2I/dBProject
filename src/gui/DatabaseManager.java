import java.sql.*;
import java.util.Properties;

public class DatabaseManager {
    private static DatabaseManager instance;
    private Connection conn;
    
    private static final String URL = "jdbc:oracle:thin:@oracle1.ensimag.fr:1521:oracle1";
    private static final String USERNAME = "ouaddahf"; 
    private static final String PASSWORD = "ouaddahf"; 
    
    private DatabaseManager() {
    }
    
    public static DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }
    
    public Connection getConnection() throws SQLException {
        if (conn == null || conn.isClosed()) {
            connect();
        }
        return conn;
    }
    
    private void connect() throws SQLException {
        try {
            Class.forName("oracle.jdbc.OracleDriver");
            
            conn = DriverManager.getConnection(URL, USERNAME, PASSWORD);
            conn.setAutoCommit(false); 
            
            System.out.println("Connected to Oracle database successfully");
            
        } catch (ClassNotFoundException e) {
            throw new SQLException("Oracle JDBC Driver not found", e);
        }
    }
    
    public void closeConnection() {
        if (conn != null) {
            try {
                conn.close();
                System.out.println("Database connection closed");
            } catch (SQLException e) {
                System.err.println("Error closing connection: " + e.getMessage());
            }
        }
    }
    
    public void commit() throws SQLException {
        if (conn != null && !conn.getAutoCommit()) {
            conn.commit();
        }
    }
    
    public void rollback() throws SQLException {
        if (conn != null && !conn.getAutoCommit()) {
            conn.rollback();
        }
    }
}