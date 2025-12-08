CREATE OR REPLACE PROCEDURE generer_alertes_peremption AS
BEGIN
    DBMS_OUTPUT.PUT_LINE('--- Début génération alertes de péremption ---');

    ----------------------------------------------------------------------
    -- 1. ALERTES POUR PRODUITS VRAC
    ----------------------------------------------------------------------
    FOR r IN (
        SELECT 
            l.id_lot,
            lv.id_produit,
            p.nom AS nom_produit,
            l.date_peremption,
            pv.prix_vente_kg_ttc
        FROM lot l
        JOIN lot_vrac lv ON lv.id_lot = l.id_lot
        JOIN produit p ON p.id_produit = lv.id_produit
        JOIN produit_vrac pv ON pv.id_produit = lv.id_produit
        WHERE l.date_peremption BETWEEN SYSDATE AND SYSDATE + 7
    ) LOOP
        DBMS_OUTPUT.PUT_LINE(' Alerte VRAC : Lot ' || r.id_lot 
            || ' - Produit : ' || r.nom_produit
            || ' - Péremption le : ' || TO_CHAR(r.date_peremption,'DD/MM/YYYY'));

        -- Mise à jour du prix vrac (réduction -30%)
        UPDATE produit_vrac
        SET prix_vente_kg_ttc = ROUND(prix_vente_kg_ttc * 0.7, 2)
        WHERE id_produit = r.id_produit;

    END LOOP;


    ----------------------------------------------------------------------
    -- 2. ALERTES POUR PRODUITS PRECOND
    ----------------------------------------------------------------------
    FOR r IN (
        SELECT 
            l.id_lot,
            lp.id_produit,
            p.nom AS nom_produit,
            l.date_peremption,
            pp.prix_vente_unite_ttc
        FROM lot l
        JOIN lot_precond lp ON lp.id_lot = l.id_lot
        JOIN produit p ON p.id_produit = lp.id_produit
        JOIN produit_precond pp ON pp.id_produit = lp.id_produit
        WHERE l.date_peremption BETWEEN SYSDATE AND SYSDATE + 7
    ) LOOP
        DBMS_OUTPUT.PUT_LINE('Alerte PRECOND : Lot ' || r.id_lot 
            || ' - Produit : ' || r.nom_produit
            || ' - Péremption le : ' || TO_CHAR(r.date_peremption,'DD/MM/YYYY'));

        -- Mise à jour du prix préconditionné (réduction -30%)
        UPDATE produit_precond
        SET prix_vente_unite_ttc = ROUND(prix_vente_unite_ttc * 0.7, 2)
        WHERE id_produit = r.id_produit;

    END LOOP;


    ----------------------------------------------------------------------
    -- 3. FIN
    ----------------------------------------------------------------------
    COMMIT;
    DBMS_OUTPUT.PUT_LINE('--- Fin génération alertes de péremption ---');
END;
/
