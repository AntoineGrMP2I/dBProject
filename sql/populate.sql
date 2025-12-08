
-- Zones de livraison
INSERT INTO TARIF_ZONE (ID_TARIF_ZONE, ZONE_CODE, LIBELLE, FRAIS_ZONE, DELAI_LIVRAISON)
VALUES (1, 'METRO',  'France Métropolitaine', 5.90, 2);

INSERT INTO TARIF_ZONE (ID_TARIF_ZONE, ZONE_CODE, LIBELLE, FRAIS_ZONE, DELAI_LIVRAISON)
VALUES (2, 'DOM',    'Outre-Mer',             12.50, 7);

INSERT INTO TARIF_ZONE (ID_TARIF_ZONE, ZONE_CODE, LIBELLE, FRAIS_ZONE, DELAI_LIVRAISON)
VALUES (3, 'EU',     'Union Européenne',      15.00, 5);

INSERT INTO TARIF_ZONE (ID_TARIF_ZONE, ZONE_CODE, LIBELLE, FRAIS_ZONE, DELAI_LIVRAISON)
VALUES (4, 'WORLD',  'International',         25.00, 10);

-- Tranches de poids
INSERT INTO TARIF_POIDS (ID_TARIF_POIDS, POIDS_MIN_G, POIDS_MAX_G, FRAIS_POIDS)
VALUES (1, 0,     1000, 0.00);

INSERT INTO TARIF_POIDS (ID_TARIF_POIDS, POIDS_MIN_G, POIDS_MAX_G, FRAIS_POIDS)
VALUES (2, 1001,  3000, 2.50);

INSERT INTO TARIF_POIDS (ID_TARIF_POIDS, POIDS_MIN_G, POIDS_MAX_G, FRAIS_POIDS)
VALUES (3, 3001,  5000, 4.00);

INSERT INTO TARIF_POIDS (ID_TARIF_POIDS, POIDS_MIN_G, POIDS_MAX_G, FRAIS_POIDS)
VALUES (4, 5001, 10000, 6.50);

INSERT INTO TARIF_POIDS (ID_TARIF_POIDS, POIDS_MIN_G, POIDS_MAX_G, FRAIS_POIDS)
VALUES (5, 10001, 20000, 9.00);

-- Pays
INSERT INTO PAYS (CODE_ISO, NOM, ID_TARIF_ZONE) VALUES ('FR', 'France',        1);
INSERT INTO PAYS (CODE_ISO, NOM, ID_TARIF_ZONE) VALUES ('BE', 'Belgique',      3);
INSERT INTO PAYS (CODE_ISO, NOM, ID_TARIF_ZONE) VALUES ('CH', 'Suisse',        3);
INSERT INTO PAYS (CODE_ISO, NOM, ID_TARIF_ZONE) VALUES ('ES', 'Espagne',       3);
INSERT INTO PAYS (CODE_ISO, NOM, ID_TARIF_ZONE) VALUES ('DE', 'Allemagne',     3);

COMMIT;

-- Activités
INSERT INTO ACTIVITE (ID_ACTIVITE, LIBELLE) VALUES (1, 'Maraîchage');
INSERT INTO ACTIVITE (ID_ACTIVITE, LIBELLE) VALUES (2, 'Élevage bovin');
INSERT INTO ACTIVITE (ID_ACTIVITE, LIBELLE) VALUES (3, 'Fromagerie');
INSERT INTO ACTIVITE (ID_ACTIVITE, LIBELLE) VALUES (4, 'Apiculture');
INSERT INTO ACTIVITE (ID_ACTIVITE, LIBELLE) VALUES (5, 'Viticulture');
INSERT INTO ACTIVITE (ID_ACTIVITE, LIBELLE) VALUES (6, 'Céréales');
INSERT INTO ACTIVITE (ID_ACTIVITE, LIBELLE) VALUES (7, 'Boulangerie');
INSERT INTO ACTIVITE (ID_ACTIVITE, LIBELLE) VALUES (8, 'Aromates et plantes');

COMMIT;

-- 30 producteurs
BEGIN
  FOR i IN 1..30 LOOP
    INSERT INTO PRODUCTEUR (NOM, ADRESSE_COMPLETE, LATITUDE, LONGITUDE, EMAIL)
    VALUES (
      'Producteur ' || i,
      'Adresse ' || i || ' chemin des Champs',
      NULL,
      NULL,
      'prod' || i || '@bio-shop.test'
    );
  END LOOP;
  COMMIT;
END;
/

-- Chaque producteur lié à 1 ou 2 activités
BEGIN
  FOR i IN 1..30 LOOP
    INSERT INTO PRODUCTEUR_ACTIVITE (ID_PRODUCTEUR, ID_ACTIVITE)
    VALUES (i, MOD(i-1, 8) + 1);

    IF MOD(i, 2) = 0 THEN
      INSERT INTO PRODUCTEUR_ACTIVITE (ID_PRODUCTEUR, ID_ACTIVITE)
      VALUES (i, MOD(i, 8) + 1);
    END IF;
  END LOOP;
  COMMIT;
END;
/


-- 100 clients, ids fixés de 1 à 100
BEGIN
  FOR i IN 1..100 LOOP
    INSERT INTO ID_CLIENT (ID_CLIENT) VALUES (i);

    -- 1 client sur 10 anonymisé (pas d’info perso)
    IF MOD(i, 10) != 0 THEN
      INSERT INTO INFORMATION_CLIENT (ID_CLIENT, EMAIL, NOM, PRENOM, TELEPHONE)
      VALUES (
        i,
        'client' || i || '@mail.test',
        'NOM' || i,
        'Prenom' || i,
        '06 ' || LPAD(MOD(i * 37, 100), 2, '0') || ' '
               || LPAD(MOD(i * 53, 100), 2, '0') || ' '
               || LPAD(MOD(i * 71, 100), 2, '0')
      );
    END IF;
  END LOOP;
  COMMIT;
END;
/

-- Adresses (environ 2 par client en moyenne)
DECLARE
  TYPE t_ville_tab IS TABLE OF VARCHAR2(100);
  v_villes t_ville_tab := t_ville_tab(
    'PARIS','LYON','MARSEILLE','TOULOUSE','NICE',
    'NANTES','STRASBOURG','BORDEAUX','LILLE','MONTPELLIER'
  );

  v_ville VARCHAR2(100);
BEGIN
  FOR i IN 1..200 LOOP
    
    v_ville := v_villes(MOD(i-1, v_villes.COUNT) + 1);

    INSERT INTO ADRESSE (RUE, VILLE, CODE_POSTAL, CODE_ISO, ID_CLIENT)
    VALUES (
      i || ' rue des Tests',
      v_ville,
      LPAD(75000 + MOD(i, 900), 5, '0'),
      'FR',
      MOD(i-1, 100) + 1
    );
  END LOOP;

  COMMIT;
END;
/



INSERT INTO CONTENANT (ID_CONTENANT, TYPE_CONTENANT, CAPACITE_VALEUR, CAPACITE_UNITE, REUTILISABLE, PRIX_VENTE_TTC)
VALUES (1, 'Bocal verre 500ml',   500, 'ML', 'O', 2.50);

INSERT INTO CONTENANT (ID_CONTENANT, TYPE_CONTENANT, CAPACITE_VALEUR, CAPACITE_UNITE, REUTILISABLE, PRIX_VENTE_TTC)
VALUES (2, 'Bocal verre 1L',     1000, 'ML', 'O', 3.20);

INSERT INTO CONTENANT (ID_CONTENANT, TYPE_CONTENANT, CAPACITE_VALEUR, CAPACITE_UNITE, REUTILISABLE, PRIX_VENTE_TTC)
VALUES (3, 'Sachet papier 1kg',  1000, 'G',  'N', 0.20);

INSERT INTO CONTENANT (ID_CONTENANT, TYPE_CONTENANT, CAPACITE_VALEUR, CAPACITE_UNITE, REUTILISABLE, PRIX_VENTE_TTC)
VALUES (4, 'Filet coton 2kg',    2000, 'G',  'O', 1.80);

INSERT INTO CONTENANT (ID_CONTENANT, TYPE_CONTENANT, CAPACITE_VALEUR, CAPACITE_UNITE, REUTILISABLE, PRIX_VENTE_TTC)
VALUES (5, 'Bouteille verre 75cl', 750, 'ML', 'O', 1.20);

INSERT INTO CONTENANT (ID_CONTENANT, TYPE_CONTENANT, CAPACITE_VALEUR, CAPACITE_UNITE, REUTILISABLE, PRIX_VENTE_TTC)
VALUES (6, 'Pot confiture 250ml', 250, 'ML', 'O', 1.00);

INSERT INTO CONTENANT (ID_CONTENANT, TYPE_CONTENANT, CAPACITE_VALEUR, CAPACITE_UNITE, REUTILISABLE, PRIX_VENTE_TTC)
VALUES (7, 'Boîte fromage 300g',  300, 'G',  'O', 0.80);

INSERT INTO CONTENANT (ID_CONTENANT, TYPE_CONTENANT, CAPACITE_VALEUR, CAPACITE_UNITE, REUTILISABLE, PRIX_VENTE_TTC)
VALUES (8, 'Filet pommes 1,5kg', 1500, 'G',  'O', 2.50);

INSERT INTO CONTENANT (ID_CONTENANT, TYPE_CONTENANT, CAPACITE_VALEUR, CAPACITE_UNITE, REUTILISABLE, PRIX_VENTE_TTC)
VALUES (9, 'Sachet kraft 2kg',   2000, 'G',  'N', 0.35);

INSERT INTO CONTENANT (ID_CONTENANT, TYPE_CONTENANT, CAPACITE_VALEUR, CAPACITE_UNITE, REUTILISABLE, PRIX_VENTE_TTC)
VALUES (10, 'Bouteille huile 50cl', 500, 'ML', 'O', 2.80);

COMMIT;


-- 200 produits avec ID_PRODUIT = 1..200
BEGIN
  FOR i IN 1..200 LOOP
    INSERT INTO PRODUIT (
      ID_PRODUIT, NOM, CATEGORIE, DESCRIPTION,
      BIO, LABEL, ALLERGENES, ORIGINE_GEO, ID_PRODUCTEUR
    )
    VALUES (
      i,
      'Produit ' || i,
      CASE MOD(i, 5)
        WHEN 0 THEN 'FRUIT'
        WHEN 1 THEN 'LEGUME'
        WHEN 2 THEN 'CEREALE'
        WHEN 3 THEN 'LAITIER'
        ELSE        'EPICERIE'
      END,
      'Description du produit ' || i,
      CASE WHEN MOD(i,3) = 0 THEN 'N' ELSE 'O' END,
      'LABEL' || MOD(i, 4),
      CASE
        WHEN MOD(i, 8) = 0 THEN 'GLUTEN'
        WHEN MOD(i, 8) = 1 THEN 'LAIT'
        WHEN MOD(i, 8) = 2 THEN 'FRUITS_A_COQUE'
        ELSE NULL
      END,
      'Origine-' || MOD(i, 10),
      MOD(i-1, 30) + 1   -- producteur 1..30
    );
  END LOOP;
  COMMIT;
END;
/

-- Spécialisations : vrac (ID pairs) et précond (ID multiples de 3)
BEGIN
  FOR i IN 1..200 LOOP
    -- Produits vrac : ID pairs
    IF MOD(i,2) = 0 THEN
      INSERT INTO PRODUIT_VRAC (ID_PRODUIT, PRIX_ACHAT_KG, PRIX_VENTE_KG_TTC)
      VALUES (
        i,
        1 + i/20,
        2 + i/15
      );
    END IF;

    -- Produits préconditionnés : ID multiples de 3
    IF MOD(i,3) = 0 THEN
      INSERT INTO PRODUIT_PRECOND (ID_PRODUIT, POIDS_FIXE_G, PRIX_ACHAT_UNITE, PRIX_VENTE_UNITE_TTC)
      VALUES (
        i,
        250 + 10 * i,
        1 + i/25,
        2 + i/18
      );
    END IF;

    -- Produits sur commande : 1 sur 5
    IF MOD(i,5) = 0 THEN
      INSERT INTO DISPONIBILITE_COMMANDE (ID_PRODUIT, DELAI_DISPONIBILITE)
      VALUES (i, MOD(i,7)+1);
    END IF;

    -- Saisonnalité : 1 sur 7
    IF MOD(i,7) = 0 THEN
      INSERT INTO PRODUIT_SAISON (ID_PRODUIT, RANG, DEBUT_MMJJ, FIN_MMJJ)
      VALUES (i, 1, '0104', '3010');
    END IF;
  END LOOP;
  COMMIT;
END;
/


DECLARE
  v_id_commande   COMMANDE.ID_COMMANDE%TYPE;
  v_nb_lignes     PLS_INTEGER;
  v_type_ligne    PLS_INTEGER;
  v_id_produit    NUMBER;
  v_id_contenant  NUMBER;
  v_id_adresse    NUMBER;
BEGIN
  FOR i IN 1..50 LOOP
    -- Création de la commande
    INSERT INTO COMMANDE (
      DATE_HEURE, STATUT, MODE_PAIEMENT, MODE_RECUPERATION, ID_CLIENT
    )
    VALUES (
      SYSTIMESTAMP - NUMTODSINTERVAL(i, 'DAY'),
      CASE MOD(i,5)
        WHEN 0 THEN 'EN_PREPARATION'
        WHEN 1 THEN 'PRETE'
        WHEN 2 THEN 'EN_LIVRAISON'
        WHEN 3 THEN 'RECUPEREE'
        ELSE        'ANNULEE'
      END,
      CASE WHEN MOD(i,3) = 0 THEN 'EN_BOUTIQUE' ELSE 'EN_LIGNE' END,
      CASE WHEN MOD(i,2) = 0 THEN 'LIVRAISON'   ELSE 'RETRAIT'  END,
      MOD(i-1,100) + 1
    )
    RETURNING ID_COMMANDE INTO v_id_commande;

    -- 1 à 4 lignes par commande
    v_nb_lignes := 1 + MOD(i,4);

    FOR j IN 1..v_nb_lignes LOOP
      v_type_ligne := MOD(j,3) + 1; -- 1 = vrac, 2 = précond, 3 = contenant

      IF v_type_ligne = 1 THEN
        -- Produit vrac : ID pair entre 2 et 200
        v_id_produit := 2 * TRUNC(DBMS_RANDOM.VALUE(1, 101)); -- 2..200

        INSERT INTO LIGNE_COMMANDE (ID_COMMANDE, RANG_LIGNE, PRIX_UNITAIRE_AU_MOMENT, SOUS_TOTAL)
        VALUES (v_id_commande, j, 3 + j, (3 + j) * (0.5 + MOD(j,3)));

        INSERT INTO LIGNE_VRAC (ID_COMMANDE, RANG_LIGNE, QUANTITE_KG, ID_PRODUIT)
        VALUES (v_id_commande, j, 0.5 + MOD(j,5), v_id_produit);

      ELSIF v_type_ligne = 2 THEN
        -- Produit précond : multiple de 3 entre 3 et 198
        v_id_produit := 3 * TRUNC(DBMS_RANDOM.VALUE(1, 67)); -- 3..198

        INSERT INTO LIGNE_COMMANDE (ID_COMMANDE, RANG_LIGNE, PRIX_UNITAIRE_AU_MOMENT, SOUS_TOTAL)
        VALUES (v_id_commande, j, 4 + j, (4 + j) * (1 + MOD(j,2)));

        INSERT INTO LIGNE_PRECOND (ID_COMMANDE, RANG_LIGNE, QUANTITE_UNITES, ID_PRODUIT)
        VALUES (v_id_commande, j, 1 + MOD(j,4), v_id_produit);

      ELSE
        -- Contenant : ID 1..10
        v_id_contenant := TRUNC(DBMS_RANDOM.VALUE(1, 11)); -- 1..10

        INSERT INTO LIGNE_COMMANDE (ID_COMMANDE, RANG_LIGNE, PRIX_UNITAIRE_AU_MOMENT, SOUS_TOTAL)
        VALUES (v_id_commande, j, 1.50 + j, (1.50 + j) * (1 + MOD(j,3)));

        INSERT INTO LIGNE_CONTENANT (ID_COMMANDE, RANG_LIGNE, QUANTITE_UNITES, ID_CONTENANT)
        VALUES (v_id_commande, j, 1 + MOD(j,3), v_id_contenant);
      END IF;
    END LOOP;

    -- Spécialisation livraison/retrait
    IF MOD(i,2) = 0 THEN
      -- LIVRAISON : on prend une adresse au hasard
      SELECT id_adresse
      INTO   v_id_adresse
      FROM   (
               SELECT id_adresse
               FROM   adresse
               ORDER BY DBMS_RANDOM.VALUE
             )
      WHERE  ROWNUM = 1;

      INSERT INTO COMMANDE_LIVRAISON (
        ID_COMMANDE, POIDS_TOTAL,
        DATE_LIVRAISON_ESTIMEE, DATE_LIVRAISON_EFFECTIVE,
        ID_ADRESSE, ID_TARIF_POIDS, ID_TARIF_ZONE
      )
      VALUES (
        v_id_commande,
        1000 + 250 * v_nb_lignes,
        TRUNC(SYSDATE + MOD(i,5)),
        NULL,
        v_id_adresse,
        TRUNC(DBMS_RANDOM.VALUE(1, 6)),  -- 1..5
        TRUNC(DBMS_RANDOM.VALUE(1, 5))   -- 1..4
      );
    ELSE
      -- RETRAIT
      INSERT INTO COMMANDE_RETRAIT (
        ID_COMMANDE, DATE_RETRAIT_ESTIMEE, DATE_RETRAIT_EFFECTIVE
      )
      VALUES (
        v_id_commande,
        TRUNC(SYSDATE + MOD(i,3)),
        NULL
      );
    END IF;
  END LOOP;

  COMMIT;
END;
/

DECLARE
  v_id_lot NUMBER;
BEGIN
  FOR i IN 1..100 LOOP
    INSERT INTO LOT (
      DATE_RECEPTION, TYPE_DATE_PEREMPTION, DATE_PEREMPTION, REFERENCE_FOURNISSEUR
    )
    VALUES (
      TRUNC(SYSDATE - MOD(i, 60)),
      CASE WHEN MOD(i,3) = 0 THEN 'DLC' ELSE 'DLUO' END,
      TRUNC(SYSDATE + MOD(i, 120)),
      'LOT-' || TO_CHAR(i, 'FM000')
    )
    RETURNING ID_LOT INTO v_id_lot;

    IF MOD(i,3) = 1 THEN
      -- Lot vrac
      INSERT INTO LOT_VRAC (ID_LOT, QUANTITE_KG, ID_PRODUIT)
      VALUES (
        v_id_lot,
        10 + MOD(i, 30),
        2 * TRUNC(DBMS_RANDOM.VALUE(1, 101)) -- produit vrac
      );

    ELSIF MOD(i,3) = 2 THEN
      -- Lot précond
      INSERT INTO LOT_PRECOND (ID_LOT, QUANTITE_UNITES, ID_PRODUIT)
      VALUES (
        v_id_lot,
        5 + MOD(i, 25),
        3 * TRUNC(DBMS_RANDOM.VALUE(1, 67)) -- produit précond
      );

    ELSE
      -- Lot contenant
      INSERT INTO LOT_CONTENANT (ID_LOT, QUANTITE_UNITES, ID_CONTENANT)
      VALUES (
        v_id_lot,
        20 + MOD(i, 40),
        TRUNC(DBMS_RANDOM.VALUE(1, 11)) -- 1..10
      );
    END IF;
  END LOOP;

  COMMIT;
END;
/


DECLARE
  v_id_perte NUMBER;
BEGIN
  FOR i IN 1..40 LOOP
    INSERT INTO PERTE (TYPE_PERTE, DATE_PERTE, COMMENTAIRE)
    VALUES (
      CASE WHEN MOD(i,3) = 0 THEN 'VOL' ELSE 'CASSE' END,
      TRUNC(SYSDATE - MOD(i, 30)),
      'Perte ' || i
    )
    RETURNING ID_PERTE INTO v_id_perte;

    IF MOD(i,3) = 1 THEN
      INSERT INTO PERTE_VRAC (ID_PERTE, QUANTITE_KG, ID_PRODUIT)
      VALUES (
        v_id_perte,
        0.5 + MOD(i, 5),
        2 * TRUNC(DBMS_RANDOM.VALUE(1, 101))  -- produit vrac
      );

    ELSIF MOD(i,3) = 2 THEN
      INSERT INTO PERTE_PRECOND (ID_PERTE, QUANTITE_UNITES, ID_PRODUIT)
      VALUES (
        v_id_perte,
        1 + MOD(i, 10),
        3 * TRUNC(DBMS_RANDOM.VALUE(1, 67))   -- produit précond
      );

    ELSE
      INSERT INTO PERTE_CONTENANT (ID_PERTE, QUANTITE_UNITES, ID_CONTENANT)
      VALUES (
        v_id_perte,
        1 + MOD(i, 5),
        TRUNC(DBMS_RANDOM.VALUE(1, 11))       -- 1..10
      );
    END IF;
  END LOOP;

  COMMIT;
END;
/


DECLARE
  v_n NUMBER;
BEGIN
  FOR t IN (
    SELECT table_name
    FROM   user_tables
    WHERE  table_name IN (
      'PRODUCTEUR','ACTIVITE','PRODUCTEUR_ACTIVITE',
      'TARIF_ZONE','TARIF_POIDS','PAYS',
      'ID_CLIENT','INFORMATION_CLIENT','ADRESSE',
      'PRODUIT','PRODUIT_VRAC','PRODUIT_PRECOND',
      'PRODUIT_SAISON','DISPONIBILITE_COMMANDE',
      'CONTENANT',
      'COMMANDE','LIGNE_COMMANDE','LIGNE_VRAC',
      'LIGNE_PRECOND','LIGNE_CONTENANT',
      'COMMANDE_LIVRAISON','COMMANDE_RETRAIT',
      'LOT','LOT_VRAC','LOT_PRECOND','LOT_CONTENANT',
      'PERTE','PERTE_VRAC','PERTE_PRECOND','PERTE_CONTENANT'
    )
    ORDER BY table_name
  ) LOOP
    EXECUTE IMMEDIATE 'SELECT COUNT(*) FROM ' || t.table_name INTO v_n;
    DBMS_OUTPUT.PUT_LINE(RPAD(t.table_name, 25) || ' : ' || v_n);
  END LOOP;
END;
/