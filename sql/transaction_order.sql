CREATE OR REPLACE PROCEDURE passer_commande(
    p_id_client         IN ID_CLIENT.ID_CLIENT%TYPE,
    p_mode_paiement     IN COMMANDE.MODE_PAIEMENT%TYPE,
    p_mode_recuperation IN COMMANDE.MODE_RECUPERATION%TYPE,
    p_id_adresse        IN ADRESSE.ID_ADRESSE%TYPE DEFAULT NULL,
    -- Format de chaque élément : 'IDPRODUIT:QUANTITE:VRAC' ou 'IDPRODUIT:QUANTITE:PRECOND'
    p_lignes_commande   IN SYS.ODCIVARCHAR2LIST
) AS
    
    
    
    TYPE ligne_commande_rec IS RECORD (
        id_produit PRODUIT.ID_PRODUIT%TYPE,
        quantite   NUMBER,
        type_ligne VARCHAR2(10)   -- 'VRAC' ou 'PRECOND'
    );

    TYPE lignes_table IS TABLE OF ligne_commande_rec;

    v_lignes         lignes_table := lignes_table();

    v_id_commande    COMMANDE.ID_COMMANDE%TYPE;
    v_total_commande NUMBER := 0;
    v_poids_total    NUMBER := 0;  -- en grammes

    e_stock_insuffisant EXCEPTION;
    e_hors_saison       EXCEPTION;
BEGIN
   
    -- 0. Contrôles simples sur les paramètres
   
    IF p_lignes_commande IS NULL OR p_lignes_commande.COUNT = 0 THEN
        RAISE_APPLICATION_ERROR(-20000, 'Aucune ligne de commande fournie');
    END IF;

    IF p_mode_recuperation = 'LIVRAISON' AND p_id_adresse IS NULL THEN
        RAISE_APPLICATION_ERROR(-20003, 'Adresse obligatoire pour une commande en livraison');
    END IF;

    
    -- 1. Parsing des lignes : 'PRODUIT:QTE:TYPE'
    
    FOR i IN 1 .. p_lignes_commande.COUNT LOOP
        v_lignes.EXTEND;

        DECLARE
            v_txt VARCHAR2(1000) := p_lignes_commande(i);
            p1    PLS_INTEGER;
            p2    PLS_INTEGER;
        BEGIN
            p1 := INSTR(v_txt, ':', 1, 1);
            p2 := INSTR(v_txt, ':', 1, 2);

            IF p1 = 0 OR p2 = 0 THEN
                RAISE_APPLICATION_ERROR(-20001, 'Format de ligne invalide : ' || v_txt);
            END IF;

            v_lignes(i).id_produit := TO_NUMBER(SUBSTR(v_txt, 1, p1 - 1));
            v_lignes(i).quantite   := TO_NUMBER(SUBSTR(v_txt, p1 + 1, p2 - p1 - 1));
            v_lignes(i).type_ligne := UPPER(TRIM(SUBSTR(v_txt, p2 + 1)));

            IF v_lignes(i).quantite <= 0 THEN
                RAISE_APPLICATION_ERROR(-20004, 'Quantité non valide pour la ligne : ' || v_txt);
            END IF;

            IF v_lignes(i).type_ligne NOT IN ('VRAC', 'PRECOND') THEN
                RAISE_APPLICATION_ERROR(-20005, 'Type de ligne inconnu : ' || v_lignes(i).type_ligne);
            END IF;
        END;
    END LOOP;

    
    -- 2. Vérification saisonnalité + stock pour chaque ligne

    FOR i IN 1 .. v_lignes.COUNT LOOP
      
        -- 2.1 Saisonnalité
       
        DECLARE
            v_nb_saisons NUMBER;
            v_nb_ok      NUMBER;
            v_mmdd       NUMBER := TO_NUMBER(TO_CHAR(SYSDATE, 'MMDD'));
        BEGIN
            -- Produit a-t-il une saison définie ?
            SELECT COUNT(*)
            INTO   v_nb_saisons
            FROM   PRODUIT_SAISON
            WHERE  ID_PRODUIT = v_lignes(i).id_produit;

            IF v_nb_saisons > 0 THEN
                -- Au moins une saison qui contient la date du jour ?
                SELECT COUNT(*)
                INTO   v_nb_ok
                FROM   PRODUIT_SAISON
                WHERE  ID_PRODUIT = v_lignes(i).id_produit
                AND    v_mmdd BETWEEN TO_NUMBER(DEBUT_MMJJ) AND TO_NUMBER(FIN_MMJJ);

                IF v_nb_ok = 0 THEN
                    RAISE e_hors_saison;
                END IF;
            END IF;
        END;

        
        -- 2.2 Stock disponible
      
        IF v_lignes(i).type_ligne = 'VRAC' THEN
            DECLARE
                v_stock_dispo NUMBER;
            BEGIN
                SELECT NVL(SUM(lv.QUANTITE_KG), 0)
                INTO   v_stock_dispo
                FROM   LOT_VRAC lv
                JOIN   LOT l ON l.ID_LOT = lv.ID_LOT
                WHERE  lv.ID_PRODUIT = v_lignes(i).id_produit
                AND    l.DATE_PEREMPTION > SYSDATE;

                IF v_stock_dispo < v_lignes(i).quantite THEN
                    RAISE e_stock_insuffisant;
                END IF;
            END;
        ELSIF v_lignes(i).type_ligne = 'PRECOND' THEN
            DECLARE
                v_stock_dispo NUMBER;
            BEGIN
                SELECT NVL(SUM(lp.QUANTITE_UNITES), 0)
                INTO   v_stock_dispo
                FROM   LOT_PRECOND lp
                JOIN   LOT l ON l.ID_LOT = lp.ID_LOT
                WHERE  lp.ID_PRODUIT = v_lignes(i).id_produit
                AND    l.DATE_PEREMPTION > SYSDATE;

                IF v_stock_dispo < v_lignes(i).quantite THEN
                    RAISE e_stock_insuffisant;
                END IF;
            END;
        END IF;
    END LOOP;


    -- 3. Création de la commande
   
    INSERT INTO COMMANDE (
        DATE_HEURE, STATUT, MODE_PAIEMENT, MODE_RECUPERATION, ID_CLIENT
    )
    VALUES (
        SYSTIMESTAMP,
        'EN_PREPARATION',
        p_mode_paiement,
        p_mode_recuperation,
        p_id_client
    )
    RETURNING ID_COMMANDE INTO v_id_commande;

    ----------------------------------------------------------------
    -- 4. Insertion des lignes + calcul du poids total & montant
    ----------------------------------------------------------------
    FOR i IN 1 .. v_lignes.COUNT LOOP
        DECLARE
            v_prix_unitaire NUMBER;
            v_sous_total    NUMBER;
            v_poids_unite_g NUMBER;
        BEGIN
            IF v_lignes(i).type_ligne = 'VRAC' THEN
                -- Prix au kg
                SELECT PRIX_VENTE_KG_TTC
                INTO   v_prix_unitaire
                FROM   PRODUIT_VRAC
                WHERE  ID_PRODUIT = v_lignes(i).id_produit;

                v_sous_total   := v_prix_unitaire * v_lignes(i).quantite;
                v_poids_total  := v_poids_total + v_lignes(i).quantite * 1000; -- kg → g

                INSERT INTO LIGNE_COMMANDE (
                    ID_COMMANDE, RANG_LIGNE, PRIX_UNITAIRE_AU_MOMENT, SOUS_TOTAL
                ) VALUES (
                    v_id_commande, i, v_prix_unitaire, v_sous_total
                );

                INSERT INTO LIGNE_VRAC (
                    ID_COMMANDE, RANG_LIGNE, QUANTITE_KG, ID_PRODUIT
                ) VALUES (
                    v_id_commande, i, v_lignes(i).quantite, v_lignes(i).id_produit
                );

            

            ELSIF v_lignes(i).type_ligne = 'PRECOND' THEN
                -- Prix à l'unité + poids fixe
                SELECT PRIX_VENTE_UNITE_TTC, POIDS_FIXE_G
                INTO   v_prix_unitaire, v_poids_unite_g
                FROM   PRODUIT_PRECOND
                WHERE  ID_PRODUIT = v_lignes(i).id_produit;

                v_sous_total   := v_prix_unitaire * v_lignes(i).quantite;
                v_poids_total  := v_poids_total + v_poids_unite_g * v_lignes(i).quantite;

                INSERT INTO LIGNE_COMMANDE (
                    ID_COMMANDE, RANG_LIGNE, PRIX_UNITAIRE_AU_MOMENT, SOUS_TOTAL
                ) VALUES (
                    v_id_commande, i, v_prix_unitaire, v_sous_total
                );

                INSERT INTO LIGNE_PRECOND (
                    ID_COMMANDE, RANG_LIGNE, QUANTITE_UNITES, ID_PRODUIT
                ) VALUES (
                    v_id_commande, i, v_lignes(i).quantite, v_lignes(i).id_produit
                );

                -- TODO : décrémenter les LOT_PRECOND du produit (stratégie FIFO section 2.5)
            END IF;

            v_total_commande := v_total_commande + v_sous_total;
        END;
    END LOOP;

    ----------------------------------------------------------------
    -- 5. Livraison ou retrait : calcul des frais et création sous-type
    ----------------------------------------------------------------
    IF p_mode_recuperation = 'LIVRAISON' THEN
        DECLARE
            v_id_tarif_zone  TARIF_ZONE.ID_TARIF_ZONE%TYPE;
            v_id_tarif_poids TARIF_POIDS.ID_TARIF_POIDS%TYPE;
            v_frais_zone     TARIF_ZONE.FRAIS_ZONE%TYPE;
            v_frais_poids    TARIF_POIDS.FRAIS_POIDS%TYPE;
            v_date_estimee   DATE;
        BEGIN
            -- Zone tarifaire via l'adresse
            SELECT p.ID_TARIF_ZONE
            INTO   v_id_tarif_zone
            FROM   ADRESSE a
            JOIN   PAYS p ON p.CODE_ISO = a.CODE_ISO
            WHERE  a.ID_ADRESSE = p_id_adresse;

            -- Tranche de poids
            SELECT ID_TARIF_POIDS, FRAIS_POIDS
            INTO   v_id_tarif_poids, v_frais_poids
            FROM   TARIF_POIDS
            WHERE  v_poids_total BETWEEN POIDS_MIN_G AND POIDS_MAX_G;

            -- Frais de zone + délai
            SELECT FRAIS_ZONE, SYSDATE + DELAI_LIVRAISON
            INTO   v_frais_zone, v_date_estimee
            FROM   TARIF_ZONE
            WHERE  ID_TARIF_ZONE = v_id_tarif_zone;

            v_total_commande := v_total_commande + v_frais_zone + v_frais_poids;

            INSERT INTO COMMANDE_LIVRAISON (
                ID_COMMANDE, POIDS_TOTAL,
                DATE_LIVRAISON_ESTIMEE, DATE_LIVRAISON_EFFECTIVE,
                ID_ADRESSE, ID_TARIF_POIDS, ID_TARIF_ZONE
            ) VALUES (
                v_id_commande, v_poids_total,
                v_date_estimee, NULL,
                p_id_adresse, v_id_tarif_poids, v_id_tarif_zone
            );
        END;
    ELSE
        INSERT INTO COMMANDE_RETRAIT (
            ID_COMMANDE, DATE_RETRAIT_ESTIMEE, DATE_RETRAIT_EFFECTIVE
        ) VALUES (
            v_id_commande, SYSDATE + 1, NULL
        );
    END IF;

    ----------------------------------------------------------------
    -- 6. Fin de transaction
    ----------------------------------------------------------------
    COMMIT;

    DBMS_OUTPUT.PUT_LINE(
        'Commande ' || v_id_commande ||
        ' créée. Total = ' || TO_CHAR(v_total_commande, 'FM9999990.00') || ' €'
    );

EXCEPTION
    WHEN e_stock_insuffisant THEN
        ROLLBACK;
        DBMS_OUTPUT.PUT_LINE('ERREUR : stock insuffisant pour au moins un produit.');
        RAISE_APPLICATION_ERROR(-20100, 'Stock insuffisant pour au moins un produit');

    WHEN e_hors_saison THEN
        ROLLBACK;
        DBMS_OUTPUT.PUT_LINE('ERREUR : produit hors saison.');
        RAISE_APPLICATION_ERROR(-20101, 'Produit hors saison');

    WHEN OTHERS THEN
        ROLLBACK;
        DBMS_OUTPUT.PUT_LINE('ERREUR inattendue dans passer_commande : ' || SQLERRM);
        RAISE;
END passer_commande;
/
COMMIT;
