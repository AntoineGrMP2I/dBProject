import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProductManager {
    private DatabaseManager dbManager;
    
    public ProductManager(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }
    
    
    public List<Object[]> getProductCatalogData() throws SQLException {
        List<Object[]> products = new ArrayList<>();
        
        String sql = """
            SELECT 
                p.id_produit, 
                p.nom, 
                p.categorie,
                pv.prix_vente_kg_ttc,
                pp.prix_vente_unite_ttc,
                pp.poids_fixe_g,
                (SELECT NVL(SUM(quantite_kg),0) FROM lot_vrac lv 
                 JOIN lot l ON lv.id_lot = l.id_lot 
                 WHERE lv.id_produit = p.id_produit AND l.date_peremption > SYSDATE AND lv.quantite_kg > 0) as stock_vrac,
                 
                (SELECT NVL(SUM(quantite_unites),0) FROM lot_precond lp 
                 JOIN lot l ON lp.id_lot = l.id_lot 
                 WHERE lp.id_produit = p.id_produit AND l.date_peremption > SYSDATE AND lp.quantite_unites > 0) as stock_precond
            FROM PRODUIT p
            LEFT JOIN PRODUIT_VRAC pv ON p.id_produit = pv.id_produit
            LEFT JOIN PRODUIT_PRECOND pp ON p.id_produit = pp.id_produit
            ORDER BY p.categorie, p.nom
            """;
            
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                double priceVrac = rs.getDouble("prix_vente_kg_ttc");
                double pricePre = rs.getDouble("prix_vente_unite_ttc");
                double stockVrac = rs.getDouble("stock_vrac");
                int stockPre = rs.getInt("stock_precond");
                
                String priceStr;
                if (priceVrac > 0 && pricePre > 0) priceStr = "Vrac & Unit";
                else if (priceVrac > 0) priceStr = String.format("%.2f €/kg", priceVrac);
                else priceStr = String.format("%.2f €/u", pricePre);

                String stockStr = String.format("%.2f kg / %d u", stockVrac, stockPre);
                
                String packaging = "Unknown";
                if (priceVrac > 0 && pricePre > 0) packaging = "Both";
                else if (priceVrac > 0) packaging = "Vrac";
                else if (pricePre > 0) packaging = "Precond";

                products.add(new Object[]{
                    rs.getInt("id_produit"),
                    rs.getString("nom"),
                    rs.getString("categorie"),
                    priceStr,
                    stockStr,
                    packaging,
                    "See detail" 
                });
            }
        }
        return products;
    }

    // Used by Console App
    public void consultProducts() throws SQLException {
        List<Object[]> products = getProductCatalogData();
        
        System.out.println("\n--- CATALOGUE PRODUITS ---");
        if (products.isEmpty()) {
            System.out.println("Aucun produit trouvé.");
            return;
        }

        System.out.printf("%-5s %-25s %-15s %-15s %-15s %s%n", 
            "ID", "Nom", "Catégorie", "Prix", "Stock (kg/u)", "Conditionnement");
        System.out.println("-----------------------------------------------------------------------------------");
        
        for (Object[] product : products) {
            System.out.printf("%-5d %-25s %-15s %-15s %-15s %s%n", 
                product[0], product[1], product[2], product[3], product[4], product[5]);
        }
    }

    public boolean checkProductAvailability(int productId, double quantity, boolean isVrac) throws SQLException {
        String stockColumn = isVrac ? "stock_vrac" : "stock_precond";
        
        String sql = """
            SELECT 
                (SELECT NVL(SUM(quantite_kg),0) FROM lot_vrac lv 
                 JOIN lot l ON lv.id_lot = l.id_lot 
                 WHERE lv.id_produit = ? AND l.date_peremption > SYSDATE AND lv.quantite_kg > 0) as stock_vrac,
                
                (SELECT NVL(SUM(quantite_unites),0) FROM lot_precond lp 
                 JOIN lot l ON lp.id_lot = l.id_lot 
                 WHERE lp.id_produit = ? AND l.date_peremption > SYSDATE AND lp.quantite_unites > 0) as stock_precond
            FROM DUAL
            """;
            
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, productId);
            stmt.setInt(2, productId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                double stockTotal = rs.getDouble(stockColumn);
                return stockTotal >= quantity;
            }
            return false;
        }
    }
    
    public double getProductPrice(int productId, boolean isVrac) throws SQLException {
        String sql;
        if (isVrac) {
            sql = "SELECT prix_vente_kg_ttc FROM produit_vrac WHERE id_produit = ?";
        } else {
            sql = "SELECT prix_vente_unite_ttc FROM produit_precond WHERE id_produit = ?";
        }
        
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getDouble(1);
            }
            throw new SQLException("Product price not found for ID: " + productId);
        }
    }
    
    public boolean isProductVrac(int productId) throws SQLException {
        String sql = "SELECT 1 FROM produit_vrac WHERE id_produit = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        }
    }
    
    public boolean isProductPrecond(int productId) throws SQLException {
        String sql = "SELECT 1 FROM produit_precond WHERE id_produit = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        }
    }

    // --- NEW: Seasonality Check ---
    public String checkSeasonality(int productId) throws SQLException {
        Connection conn = dbManager.getConnection();
        
        // 1. Check if the product has ANY seasonality constraints
        String checkCountSql = "SELECT COUNT(*) FROM produit_saison WHERE id_produit = ?";
        try (PreparedStatement countStmt = conn.prepareStatement(checkCountSql)) {
            countStmt.setInt(1, productId);
            ResultSet rs = countStmt.executeQuery();
            if (rs.next() && rs.getInt(1) == 0) {
                return null; // No constraints = Available all year
            }
        }

        // 2. If constraints exist, check if TODAY matches any of the ranges
        String seasonSql = """
            SELECT debut_mmjj, fin_mmjj 
            FROM produit_saison 
            WHERE id_produit = ? 
            AND (
                (debut_mmjj <= fin_mmjj AND TO_CHAR(SYSDATE, 'MMDD') BETWEEN debut_mmjj AND fin_mmjj)
                OR
                (debut_mmjj > fin_mmjj AND (TO_CHAR(SYSDATE, 'MMDD') >= debut_mmjj OR TO_CHAR(SYSDATE, 'MMDD') <= fin_mmjj))
            )
            """;
            
        try (PreparedStatement stmt = conn.prepareStatement(seasonSql)) {
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return null; // Found a matching season, so it IS available
            } else {
                return getNextSeasonDate(productId);
            }
        }
    }

    private String getNextSeasonDate(int productId) throws SQLException {
        String sql = "SELECT MIN(debut_mmjj) FROM produit_saison WHERE id_produit = ? AND debut_mmjj > TO_CHAR(SYSDATE, 'MMDD')";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next() && rs.getString(1) != null) {
                return "Hors saison. Prochaine dispo: " + rs.getString(1) + " (MMJJ)";
            }
            return "Hors saison. Prochaine dispo: l'année prochaine.";
        }
    }

    
    public double getProductUnitWeight(int productId, boolean isVrac) throws SQLException {
        if (isVrac) {
            return 1.0; 
        }
        
        String sql = "SELECT poids_fixe_g FROM produit_precond WHERE id_produit = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                
                return rs.getDouble("poids_fixe_g") / 1000.0;
            }
            return 0.0;
        }
    }
}