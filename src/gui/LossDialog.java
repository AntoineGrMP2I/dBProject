import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

public class LossDialog extends JDialog {
    private LossManager lossManager;

    public LossDialog(JFrame parent, DatabaseManager dbManager) {
        super(parent, "Déclarer une Perte (Vol/Casse)", true);
        this.lossManager = new LossManager(dbManager);
        initialize();
    }

    private void initialize() {
        setSize(450, 350);
        setLocationRelativeTo(getParent());
        setLayout(new GridLayout(6, 2, 10, 10));

        add(new JLabel("ID Produit:"));
        JTextField idField = new JTextField();
        add(idField);

        add(new JLabel("Quantité (kg/unités):"));
        JTextField qtyField = new JTextField();
        add(qtyField);

        add(new JLabel("Type de Produit:"));
        // Matches p_type_produit params in SQL [cite: 2]
        JComboBox<String> typeBox = new JComboBox<>(new String[]{"VRAC", "PRECOND"}); 
        add(typeBox);

        add(new JLabel("Motif (Type Perte):"));
        // Matches p_type_perte params in SQL [cite: 2]
        JComboBox<String> reasonBox = new JComboBox<>(new String[]{"CASSE", "VOL"}); 
        add(reasonBox);
        
        add(new JLabel("Commentaire:"));
        JTextField commentField = new JTextField();
        add(commentField);

        JButton submitBtn = new JButton("Valider");
        submitBtn.addActionListener(e -> {
            try {
                int id = Integer.parseInt(idField.getText());
                double qty = Double.parseDouble(qtyField.getText());
                String type = (String) typeBox.getSelectedItem();
                String reason = (String) reasonBox.getSelectedItem();
                String comment = commentField.getText();
                
                lossManager.reportLoss(id, qty, reason, type, comment);
                JOptionPane.showMessageDialog(this, "Perte enregistrée avec succès (Stock mis à jour).");
                dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Veuillez entrer des nombres valides pour l'ID et la quantité.");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Erreur Base de Données: " + ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        });
        add(submitBtn);

        JButton cancelBtn = new JButton("Annuler");
        cancelBtn.addActionListener(e -> dispose());
        add(cancelBtn);
    }
}