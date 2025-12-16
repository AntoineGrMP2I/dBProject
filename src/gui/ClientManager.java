import java.sql.*;

public class ClientManager {
    private DatabaseManager dbManager;

    public ClientManager(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public Integer getClientIdByEmail(String email) throws SQLException {
        String sql = "SELECT id_client FROM information_client WHERE email = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("id_client");
            }
            return null;
        }
    }

    // Uses the stored procedure from anonymiser.sql [cite: 1]
    public void anonymizeClient(String email) throws SQLException {
        Integer clientId = getClientIdByEmail(email);
        
        if (clientId == null) {
            throw new SQLException("Client introuvable avec l'email: " + email);
        }

        Connection conn = dbManager.getConnection();
        String sql = "{call anonymiser_client(?)}";

        try (CallableStatement stmt = conn.prepareCall(sql)) {
            stmt.setInt(1, clientId);
            stmt.execute();
            // Commit is handled inside the procedure [cite: 1]
            System.out.println("Client " + clientId + " anonymized.");
        } catch (SQLException e) {
            System.err.println("Error anonymizing client: " + e.getMessage());
            throw e;
        }
    }
}