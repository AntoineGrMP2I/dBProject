# Quick Testing Guide

## ⚡ How to Verify Everything Works

### 1. Database Setup (5 minutes)

```bash
# Connect to Oracle
sqlplus your_username/your_password@your_database

# Run schema creation
@sql/schema.sql

# Load sample data
@sql/populate.sql

# Verify tables were created
SELECT table_name FROM user_tables ORDER BY table_name;
# You should see 20+ tables

# Quick data check
SELECT COUNT(*) FROM PRODUIT;
SELECT COUNT(*) FROM ID_CLIENT;
# Should return positive numbers
```

### 2. Configure Database Connection

**For CLI version** - Edit `src/cli/DBConnection.java` (lines ~5-7):
```java
private static final String URL = "jdbc:oracle:thin:@your_host:1521:your_sid";
private static final String USER = "your_username";
private static final String PASSWORD = "your_password";
```

**For GUI version** - Edit `src/gui/DatabaseManager.java` (lines ~8-10):
```java
private static final String URL = "jdbc:oracle:thin:@your_host:1521:your_sid";
private static final String USER = "your_username";
private static final String PASSWORD = "your_password";
```

### 3. Test CLI Version (2 minutes)

```bash
# Download ojdbc8.jar and place in project root

# Compile
javac -cp .:ojdbc8.jar src/cli/*.java

# Run
java -cp .:ojdbc8.jar:src/cli MainMenu
```

**Expected result:**
```
=== Bio-Shop - Démonstrateur JDBC ===
Connexion Oracle OK.

------- MENU -------
1 - Afficher le catalogue produits
2 - Consulter les alertes de péremption
...
```

**Quick test workflow:**
1. Choose option 1 (Catalogue) → Should list products
2. Choose option 3 (Passer commande) → Follow prompts to create order
3. Exit and verify in database:
   ```sql
   SELECT * FROM COMMANDE ORDER BY DATE_COMMANDE DESC;
   ```

### 4. Test GUI Version (2 minutes)

```bash
# Compile
javac -cp .:ojdbc8.jar src/gui/*.java

# Run
java -cp .:ojdbc8.jar:src/gui EpicerieGUI
```

**Expected result:**
- GUI window opens with menu bar
- Menu shows: "Fichier", "Produits", "Commandes", "Clients", "Gestion"

**Quick test workflow:**
1. Click "Produits" → "Catalogue" → Should show product list
2. Click "Commandes" → "Nouvelle commande" → Dialog opens
3. Try placing an order through GUI

### 5. Test Both Versions Simultaneously

**Terminal 1 (CLI):**
```bash
java -cp .:ojdbc8.jar:src/cli MainMenu
# Place an order for Product ID 1
```

**Terminal 2 (GUI):**
```bash
java -cp .:ojdbc8.jar:src/gui EpicerieGUI
# Click "Produits" → "Catalogue" → Should see updated stock
```

**Expected:** Changes in one interface visible in the other (shared database)

### 6. Test Transactions

**Test expiration alerts:**
```bash
# CLI version
java -cp .:ojdbc8.jar:src/cli MainMenu
# Choose option 2 (Alerts)
```

**Test concurrent orders (2 terminals):**

Terminal 1:
```bash
java -cp .:ojdbc8.jar:src/cli MainMenu
# Start placing order
```

Terminal 2:
```bash
java -cp .:ojdbc8.jar:src/cli MainMenu
# Try ordering same product simultaneously
```

**Expected:** Both complete without deadlock or data corruption

## ✅ Success Checklist

### Database
- [ ] Schema created (20+ tables visible)
- [ ] Sample data loaded (queries return rows)

### CLI Version
- [ ] Code compiles without errors
- [ ] Application launches
- [ ] Can view product catalog
- [ ] Can place an order
- [ ] Order appears in database
- [ ] No SQLException errors

### GUI Version
- [ ] Code compiles without errors
- [ ] GUI window opens
- [ ] Menus are visible and clickable
- [ ] Product catalog dialog shows data
- [ ] Can create new order via dialog
- [ ] No exceptions in console

### Integration
- [ ] Both versions can run simultaneously
- [ ] Changes in CLI visible in GUI (refresh)
- [ ] Changes in GUI visible in CLI
- [ ] Both share same database

## 🐛 Common Issues & Fixes

**"ClassNotFoundException: oracle.jdbc.driver.OracleDriver"**
- Download ojdbc8.jar from Oracle website
- Place in project root
- Include in classpath: `-cp .:ojdbc8.jar:src/cli` or `src/gui`

**"ORA-01017: invalid username/password"**
- Check DBConnection.java (CLI) or DatabaseManager.java (GUI)
- Verify credentials with: `sqlplus user/pass@database`

**"ORA-00942: table or view does not exist"**
- Run sql/schema.sql first
- Check you're connected to correct schema
- Verify with: `SELECT * FROM user_tables;`

**"package does not exist" when compiling**
- Make sure you're in the right directory
- Use correct classpath for CLI vs GUI
- CLI: `javac -cp .:ojdbc8.jar src/cli/*.java`
- GUI: `javac -cp .:ojdbc8.jar src/gui/*.java`

**GUI doesn't show (Linux)**
- Check DISPLAY variable: `echo $DISPLAY`
- Try CLI version first to verify database works
- May need X11 forwarding for SSH

**Compilation errors about "record" or "sealed"**
- Update Java to version 17+
- Check: `java -version`
- Download from: https://adoptium.net/

## 🎯 Minimal Working Test (1 minute each)

### CLI Test:
```bash
# Setup (one-time)
sqlplus user/pass@db @sql/schema.sql
sqlplus user/pass@db @sql/populate.sql

# Edit src/cli/DBConnection.java with credentials

# Test
javac -cp .:ojdbc8.jar src/cli/*.java
java -cp .:ojdbc8.jar:src/cli MainMenu
# Choose option 1 → See products = ✅ SUCCESS
```

### GUI Test:
```bash
# Edit src/gui/DatabaseManager.java with credentials

# Test
javac -cp .:ojdbc8.jar src/gui/*.java
java -cp .:ojdbc8.jar:src/gui EpicerieGUI
# Click Produits → Catalogue → See products = ✅ SUCCESS
```

## 📊 Performance Check

**Load test (optional):**
```sql
-- Check query performance
SET TIMING ON
SELECT * FROM PRODUIT_VRAC;
SELECT * FROM COMMANDE WHERE STATUT = 'EN_PREPARATION';
```

**Concurrent test:**
- Open 3-5 CLI terminals
- All place orders simultaneously
- Check for deadlocks or errors
- Verify all orders succeeded

## 🔍 Debugging Tips

**Enable SQL logging (CLI):**
- Add to DBConnection.java:
  ```java
  DriverManager.setLogWriter(new PrintWriter(System.out));
  ```

**Enable SQL logging (GUI):**
- Add to DatabaseManager.java:
  ```java
  DriverManager.setLogWriter(new PrintWriter(System.out));
  ```

**Check Oracle sessions:**
```sql
SELECT username, status, machine FROM v$session WHERE username = 'YOUR_USER';
```

**Monitor locks:**
```sql
SELECT * FROM v$lock WHERE type = 'TM';
```

That's it! If both CLI and GUI show product catalogs, everything works! 🎉
