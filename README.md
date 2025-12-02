# Database Management System

A database-driven application for transaction processing and inventory management, featuring both command-line and graphical interfaces. Demonstrates core database concepts applicable to financial systems.

## 🎯 What This Project Does

This is a complete database management system built for managing:
- **Products and inventory** with real-time stock tracking
- **Customer orders** with transaction processing
- **Alerts** for expiration dates and automated pricing
- **Data integrity** through normalized schema and constraints

The project showcases two implementations (CLI and GUI) sharing the same database, demonstrating how different interfaces can interact with a single source of truth.

## 💼 Relevance to Finance

This project applies directly to financial systems:

- **Transaction Processing**: Atomic operations with ACID guarantees (critical for trading systems, payment processing)
- **Concurrent Access Control**: Multiple users can safely perform operations simultaneously (essential for high-frequency trading, multi-user platforms)
- **Data Normalization**: Prevents anomalies and ensures data integrity (fundamental for accounting, risk management)
- **Inventory Management**: Track positions, costs, and margins (similar to portfolio management, asset tracking)
- **Real-time Pricing**: Dynamic price adjustments based on conditions (algorithmic pricing, market data systems)

**Skills demonstrated:**
- SQL database design and optimization
- JDBC programming for database connectivity
- Transaction management and concurrency control
- Multi-tier application architecture

## 🛠️ Technologies

- **Database**: Oracle SQL
- **Language**: Java 17+
- **Interfaces**: Swing GUI + Command-line
- **Connectivity**: JDBC

## 📁 Project Structure

```
├── src/cli/          # Command-line interface (text-based menus)
├── src/gui/          # Graphical interface (Swing)
├── sql/              # Database schema and sample data
└── docs/             # Documentation
```

## 🚀 How to Use

### Prerequisites

1. Oracle Database access (available on ENSIMAG computers)
2. Java 17+ installed
3. Oracle JDBC driver (ojdbc8.jar)

### Step 1: Setup the Database

**Using SQL Developer** (on ENSIMAG computers):

1. Open SQL Developer and connect to your Oracle database
2. Open `sql/schema.sql` and run it (F5) to create tables
3. Open `sql/populate.sql` and run it (F5) to load sample data
4. Verify: Run `SELECT COUNT(*) FROM PRODUIT;` - should return a number > 0

### Step 2: Configure Database Connection

**For CLI**: Edit `src/cli/DBConnection.java`
```java
private static final String URL = "jdbc:oracle:thin:@oracle1.ensimag.fr:1521:oracle1";
private static final String USER = "your_ensimag_login";
private static final String PASSWORD = "your_oracle_password";
```

**For GUI**: Edit `src/gui/DatabaseManager.java`
```java
private static final String URL = "jdbc:oracle:thin:@oracle1.ensimag.fr:1521:oracle1";
private static final String USER = "your_ensimag_login";
private static final String PASSWORD = "your_oracle_password";
```

### Step 3: Run the CLI Version

```bash
# Compile
javac -cp /path/to/ojdbc8.jar:. src/cli/*.java

# Run
java -cp /path/to/ojdbc8.jar:src/cli MainMenu
```

**What you can do:**
- View product catalog (option 1)
- Place an order (option 3)
- Check expiration alerts (option 2)
- Close an order (option 4)

**Navigation**: Enter numbers to select menu options, follow prompts.

### Step 4: Run the GUI Version

```bash
# Compile
javac -cp /path/to/ojdbc8.jar:. src/gui/*.java

# Run
java -cp /path/to/ojdbc8.jar:src/gui EpicerieGUI
```

**What you can do:**
- Click **Produits** → **Catalogue** to view products
- Click **Commandes** → **Nouvelle commande** to place an order
- Click **Gestion** → **Alertes** to see expiration warnings
- Point-and-click interface for all operations

**Note**: CLI and GUI work with the same database - changes in one are visible in the other!

## 📊 Key Technical Features

**Database Design:**
- 20+ normalized tables (3NF)
- Foreign key constraints for referential integrity
- Check constraints for business rules
- Triggers for automated updates

**Transaction Management:**
- Atomic operations (all-or-nothing)
- Concurrent access handling
- Automatic rollback on errors
- Proper isolation levels

**Code Architecture:**
- Service layer for business logic (CLI)
- Manager pattern for data access (GUI)
- Prepared statements (SQL injection prevention)
- Error handling and validation

## 🎓 Academic Context

Database Systems Project - ENSIMAG 2024-2025

Demonstrates:
- Entity-Relationship modeling
- Relational schema design
- SQL programming
- JDBC integration
- Multi-tier architecture

---

**Note**: Replace `/path/to/ojdbc8.jar` with the actual path on your system. On ENSIMAG computers, it's typically in `/usr/share/java/`.
