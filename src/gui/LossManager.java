import java.sql.*;

public class LossManager {
    private DatabaseManager dbManager;

    public LossManager(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    // Uses the stored procedure from GestionPerte.sql [cite: 2]
    public void reportLoss(int productId, double quantity, String reason, String type, String comment) throws SQLException {
        Connection conn = dbManager.getConnection();
        
        // Procedure signature: declarer_perte(p_type_perte, p_commentaire, p_id_produit, p_quantite, p_type_produit)
        String sql = "{call declarer_perte(?, ?, ?, ?, ?)}";

        try (CallableStatement stmt = conn.prepareCall(sql)) {
            stmt.setString(1, reason);      // 'VOL' or 'CASSE'
            stmt.setString(2, comment);     // Commentaire
            stmt.setInt(3, productId);      // ID
            stmt.setDouble(4, quantity);    // Quantité
            stmt.setString(5, type);        // 'VRAC' or 'PRECOND'
            
            stmt.execute();
            // Commit is handled inside the stored procedure, but safe to ensure here if auto-commit is off
            // dbManager.commit(); 
            System.out.println("Loss reported successfully via stored procedure.");
        } catch (SQLException e) {
            System.err.println("SQL Error reporting loss: " + e.getMessage());
            throw e;
        }
    }
}