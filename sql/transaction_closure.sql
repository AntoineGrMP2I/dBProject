
CREATE OR REPLACE PROCEDURE cloturer_commande(
    p_id_commande IN NUMBER
) AS
    v_mode_recup     VARCHAR2(20);
    v_mode_paiement  VARCHAR2(20);
    v_statut         VARCHAR2(20);

    v_poids_vrac        NUMBER := 0;
    v_poids_precond     NUMBER := 0;
    v_poids_contenants  NUMBER := 0;
    v_poids_total       NUMBER := 0;

    v_frais_livraison   NUMBER := 0;

    e_stock_insuffisant EXCEPTION;

BEGIN
    ----------------------------------------------------------------------
    -- 1) VERROUILLAGE DE LA COMMANDE
    ----------------------------------------------------------------------
    BEGIN
        SELECT mode_recuperation, mode_paiement, statut
        INTO   v_mode_recup, v_mode_paiement, v_statut
        FROM   commande
        WHERE  id_commande = p_id_commande
        FOR UPDATE;
    EXCEPTION WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20501,'Commande inexistante.');
    END;

    IF v_statut NOT IN ('EN_PREPARATION','EN_LIVRAISON') THEN
        RAISE_APPLICATION_ERROR(-20300,
          'Commande déjà clôturée (statut actuel : '||v_statut||')');
    END IF;


    ----------------------------------------------------------------------
    -- 2) FIFO : VRAC
    ----------------------------------------------------------------------
    DECLARE
        CURSOR c_vrac IS
            SELECT id_produit, quantite_kg
            FROM ligne_vrac
            WHERE id_commande = p_id_commande;
    BEGIN
        FOR l IN c_vrac LOOP
            DECLARE
                v_rest NUMBER := l.quantite_kg;
            BEGIN
                FOR lot IN (
                    SELECT lv.id_lot, lv.quantite_kg
                    FROM lot_vrac lv
                    JOIN lot lo ON lo.id_lot=lv.id_lot
                    WHERE lv.id_produit=l.id_produit
                    AND   lo.date_peremption > SYSDATE
                    ORDER BY lo.date_reception
                    FOR UPDATE
                )
                LOOP
                    EXIT WHEN v_rest = 0;

                    IF lot.quantite_kg >= v_rest THEN
                        UPDATE lot_vrac
                        SET quantite_kg = quantite_kg - v_rest
                        WHERE id_lot = lot.id_lot;

                        v_rest := 0;

                    ELSE
                        v_rest := v_rest - lot.quantite_kg;
                        UPDATE lot_vrac SET quantite_kg = 0 WHERE id_lot=lot.id_lot;
                    END IF;
                END LOOP;

                IF v_rest > 0 THEN
                    RAISE e_stock_insuffisant;
                END IF;

                v_poids_vrac := v_poids_vrac + l.quantite_kg;
            END;
        END LOOP;
    END;


    ----------------------------------------------------------------------
    -- 3) FIFO : PRECOND
    ----------------------------------------------------------------------
    DECLARE
        CURSOR c_pre IS
            SELECT lp.id_produit, lp.quantite_unites, pp.poids_fixe_g
            FROM ligne_precond lp
            JOIN produit_precond pp ON pp.id_produit=lp.id_produit
            WHERE lp.id_commande = p_id_commande;
    BEGIN
        FOR l IN c_pre LOOP
            DECLARE
                v_rest NUMBER := l.quantite_unites;
            BEGIN
                FOR lot IN (
                    SELECT lp.id_lot, lp.quantite_unites
                    FROM lot_precond lp
                    JOIN lot lo ON lo.id_lot=lp.id_lot
                    WHERE lp.id_produit=l.id_produit
                    AND   lo.date_peremption > SYSDATE
                    ORDER BY lo.date_reception
                    FOR UPDATE
                )
                LOOP
                    EXIT WHEN v_rest = 0;

                    IF lot.quantite_unites >= v_rest THEN
                        UPDATE lot_precond
                        SET quantite_unites = quantite_unites - v_rest
                        WHERE id_lot = lot.id_lot;

                        v_rest := 0;

                    ELSE
                        v_rest := v_rest - lot.quantite_unites;
                        UPDATE lot_precond SET quantite_unites = 0 WHERE id_lot=lot.id_lot;
                    END IF;
                END LOOP;

                IF v_rest > 0 THEN
                    RAISE e_stock_insuffisant;
                END IF;

                v_poids_precond :=
                    v_poids_precond + (l.quantite_unites * l.poids_fixe_g / 1000);
            END;
        END LOOP;
    END;


    ----------------------------------------------------------------------
    -- 4) FIFO : CONTENANTS
    ----------------------------------------------------------------------
    DECLARE
        CURSOR c_cont IS
            SELECT lc.id_contenant, lc.quantite_unites, c.capacite_valeur
            FROM ligne_contenant lc
            JOIN contenant c ON c.id_contenant = lc.id_contenant
            WHERE id_commande = p_id_commande;
    BEGIN
        FOR l IN c_cont LOOP

            DECLARE
                v_rest NUMBER := l.quantite_unites;
            BEGIN
                FOR lot IN (
                    SELECT lc.id_lot, lc.quantite_unites
                    FROM lot_contenant lc
                    JOIN lot lo ON lo.id_lot=lc.id_lot
                    WHERE lc.id_contenant=l.id_contenant
                    ORDER BY lo.date_reception
                    FOR UPDATE
                )
                LOOP
                    EXIT WHEN v_rest = 0;

                    IF lot.quantite_unites >= v_rest THEN
                        UPDATE lot_contenant
                        SET quantite_unites = quantite_unites - v_rest
                        WHERE id_lot = lot.id_lot;

                        v_rest := 0;

                    ELSE
                        v_rest := v_rest - lot.quantite_unites;
                        UPDATE lot_contenant SET quantite_unites = 0 WHERE id_lot=lot.id_lot;
                    END IF;
                END LOOP;

                IF v_rest > 0 THEN RAISE e_stock_insuffisant; END IF;
            END;

            -- poids d'un contenant ≈ capacité en grammes ?
            v_poids_contenants := v_poids_contenants + l.quantite_unites * (l.capacite_valeur);
        END LOOP;
    END;


    ----------------------------------------------------------------------
    -- 5) CALCUL POIDS TOTAL
    ----------------------------------------------------------------------
    v_poids_total :=
          NVL(v_poids_vrac,0)
        + NVL(v_poids_precond,0)
        + NVL(v_poids_contenants,0);


    UPDATE commande_livraison
    SET poids_total = v_poids_total
    WHERE id_commande = p_id_commande;


    ----------------------------------------------------------------------
    -- 6) PAIEMENT + MISE À JOUR DES STATUTS
    ----------------------------------------------------------------------
    IF v_mode_paiement = 'EN_BOUTIQUE' THEN
        INSERT INTO paiement_boutique(id_commande,date_paiement)
        VALUES(p_id_commande, SYSDATE);
    END IF;


    IF v_mode_recup = 'LIVRAISON' THEN
        v_frais_livraison := calcul_frais_livraison(p_id_commande);

        UPDATE commande_livraison
        SET date_livraison_effective = SYSDATE
        WHERE id_commande = p_id_commande;

    ELSE
        UPDATE commande_retrait
        SET date_retrait_effective = SYSDATE
        WHERE id_commande = p_id_commande;
    END IF;

    UPDATE commande
    SET statut = 'RECUPEREE'
    WHERE id_commande = p_id_commande;


    COMMIT;


EXCEPTION

    WHEN e_stock_insuffisant THEN
        ROLLBACK;
        UPDATE commande SET statut='ANNULEE' WHERE id_commande = p_id_commande;
        COMMIT;
        DBMS_OUTPUT.PUT_LINE('Stock insuffisant → Commande annulée.');
    
    WHEN OTHERS THEN
        ROLLBACK;
        RAISE;

END;
/

