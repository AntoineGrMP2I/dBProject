import java.sql.*;
import java.util.*;
import oracle.jdbc.OracleConnection;

public class OrderManager {
    private DatabaseManager dbManager;

    public OrderManager(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

   
    public int createNewOrder(int clientId, String modePaiement, String modeRecuperation, 
                             Integer adresseId, List<String> orderLines) throws SQLException {
        
        Connection conn = dbManager.getConnection();
        
        String sql = "{call passer_commande(?, ?, ?, ?, ?, ?)}";

        try (CallableStatement stmt = conn.prepareCall(sql)) {
            stmt.setInt(1, clientId);
            stmt.setString(2, modePaiement);
            stmt.setString(3, modeRecuperation);
            
            if (adresseId != null) {
                stmt.setInt(4, adresseId);
            } else {
                stmt.setNull(4, Types.NUMERIC);
            }

            String[] data = orderLines.toArray(new String[0]);
            if (conn.isWrapperFor(OracleConnection.class)) {
                OracleConnection oraConn = conn.unwrap(OracleConnection.class);
                java.sql.Array sqlArray = oraConn.createOracleArray("SYS.ODCIVARCHAR2LIST", data);
                stmt.setArray(5, sqlArray);
            } else {
                throw new SQLException("La connexion n'est pas une instance de OracleConnection.");
            }

            stmt.registerOutParameter(6, Types.NUMERIC);
            
            stmt.execute();
            
            int newOrderId = stmt.getInt(6);
            
            dbManager.commit(); 
            System.out.println("Commande créée avec succès. ID: " + newOrderId);
            
            return newOrderId;
            
        } catch (SQLException e) {
            dbManager.rollback(); 
            System.err.println("Erreur SQL lors de la création de la commande : " + e.getMessage());
            throw e; 
        }
    }
    
    
    public void closeOrder(int orderId) throws SQLException {
        Connection conn = dbManager.getConnection();
        String sql = "{call cloturer_commande(?)}";

        try (CallableStatement stmt = conn.prepareCall(sql)) {
            stmt.setInt(1, orderId);
            stmt.execute();
            dbManager.commit();
            System.out.println("Commande " + orderId + " clôturée avec succès (Stocks déduits).");
        } catch (SQLException e) {
            dbManager.rollback();
            throw e;
        }
    }
    
    public static String createOrderLine(int productId, double quantity, String lineType) {
        return productId + ":" + quantity + ":" + lineType;
    }
    
    public List<Object[]> getClientAddresses(int clientId) throws SQLException {
        List<Object[]> addresses = new ArrayList<>();
        String sql = "SELECT id_adresse, rue, ville, code_postal FROM adresse WHERE id_client = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, clientId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Object[] row = {
                    rs.getInt("id_adresse"),
                    rs.getString("rue") + ", " + rs.getString("code_postal") + " " + rs.getString("ville")
                };
                addresses.add(row);
            }
        }
        return addresses;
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
public double getEstimatedDeliveryFee(int addressId, double totalWeightKg) throws SQLException {
    // Logic based on Schema: 
    // 1. Fee based on Weight (TARIF_POIDS) [cite: 56]
    // 2. Fee based on Zone (TARIF_ZONE) linked to Country [cite: 58, 22]
    
    double weightGrams = totalWeightKg * 1000;
    
    String sql = """
        SELECT 
            (SELECT COALESCE(MAX(frais_poids), 0) 
             FROM tarif_poids 
             WHERE ? BETWEEN poids_min_g AND poids_max_g) 
            + 
            (SELECT COALESCE(MAX(tz.frais_zone), 0) 
             FROM tarif_zone tz 
             JOIN pays p ON p.code_iso = tz.zone_code 
             JOIN adresse a ON a.code_iso = p.code_iso 
             WHERE a.id_adresse = ?) 
        as total_frais FROM DUAL
        """;

    try (java.sql.Connection conn = dbManager.getConnection();
         java.sql.PreparedStatement stmt = conn.prepareStatement(sql)) {
        
        stmt.setDouble(1, weightGrams);
        stmt.setInt(2, addressId);
        
        java.sql.ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            return rs.getDouble(1);
        }
        return 0.0;
    }
}
}