import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AlertManager {
    private DatabaseManager dbManager;
    
    public AlertManager(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }
    
    public List<Object[]> getExpirationAlerts() throws SQLException {
        List<Object[]> alerts = new ArrayList<>();
        
        String sql = """
            (SELECT 
                'VRAC' as type_lot,
                p.id_produit,
                p.nom,
                l.id_lot,
                lv.quantite_kg as quantite,
                l.date_peremption as date_limite,
                l.type_date_peremption as type_limite,
                TRUNC(l.date_peremption - SYSDATE) as jours_restants,
                pv.prix_vente_kg_ttc as prix_actuel
            FROM lot l
            JOIN lot_vrac lv ON lv.id_lot = l.id_lot
            JOIN produit p ON p.id_produit = lv.id_produit
            JOIN produit_vrac pv ON pv.id_produit = lv.id_produit
            WHERE l.date_peremption BETWEEN SYSDATE AND SYSDATE + 7
                AND lv.quantite_kg > 0)
            
            UNION ALL
            
            (SELECT 
                'PRECOND' as type_lot,
                p.id_produit,
                p.nom,
                l.id_lot,
                lp.quantite_unites as quantite,
                l.date_peremption as date_limite,
                l.type_date_peremption as type_limite,
                TRUNC(l.date_peremption - SYSDATE) as jours_restants,
                pp.prix_vente_unite_ttc as prix_actuel
            FROM lot l
            JOIN lot_precond lp ON lp.id_lot = l.id_lot
            JOIN produit p ON p.id_produit = lp.id_produit
            JOIN produit_precond pp ON pp.id_produit = lp.id_produit
            WHERE l.date_peremption BETWEEN SYSDATE AND SYSDATE + 7
                AND lp.quantite_unites > 0)
            
            ORDER BY jours_restants, date_limite
            """;
            
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                int joursRestants = rs.getInt("jours_restants");
                String action = joursRestants <= 3 ? "RÉDUCTION URGENTE" : "APPLIQUER RÉDUCTION";
                String quantite = rs.getString("type_lot").equals("VRAC") ? 
                    String.format("%.2f kg", rs.getDouble("quantite")) : 
                    String.format("%d unités", rs.getInt("quantite"));
                
                Object[] alert = {
                    rs.getInt("id_produit"),
                    rs.getString("nom"),
                    rs.getString("type_lot"),
                    quantite,
                    rs.getDate("date_limite"),
                    joursRestants,
                    rs.getString("type_limite"),
                    String.format("%.2f€", rs.getDouble("prix_actuel")),
                    action
                };
                alerts.add(alert);
            }
        }
        return alerts;
    }
    
    public void applyAutomaticDiscounts() throws SQLException {
        Connection conn = dbManager.getConnection();
        
        try {
            String sql = "{call generer_alertes_peremption()}";
            try (CallableStatement stmt = conn.prepareCall(sql)) {
                stmt.execute();
            }
            
            conn.commit();
            
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        }
    }
    
    public void displayExpirationAlerts() throws SQLException {
        List<Object[]> alerts = getExpirationAlerts();
        
        System.out.println("\n--- ALERTES DE PÉREMPTION ---");
        if (alerts.isEmpty()) {
            System.out.println("Aucune alerte de péremption pour les 7 prochains jours.");
            return;
        }
        
        System.out.printf("%-5s %-25s %-10s %-12s %-12s %-4s %-12s %-10s %s%n", 
            "ID", "Produit", "Type", "Quantité", "Date limite", "Jours", "Type limite", "Prix actuel", "Action");
        System.out.println("----------------------------------------------------------------------------------------------------------------------------");
        
        for (Object[] alert : alerts) {
            System.out.printf("%-5d %-25s %-10s %-12s %-12s %-4d %-12s %-10s %s%n", alert);
        }
    }
}