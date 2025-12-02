# Oracle JDBC Driver Setup

This project requires the Oracle JDBC driver to connect to Oracle databases.

## Download

Download the appropriate JDBC driver for your Java version:

- **Java 8**: ojdbc8.jar
- **Java 11+**: ojdbc11.jar  
- **Java 17+**: ojdbc17.jar (recommended)

Download from: https://www.oracle.com/database/technologies/appdev/jdbc-downloads.html

## Installation

Place the downloaded JAR file in the project root:

```
database-project-clean/
├── ojdbc8.jar       <-- Place here (or ojdbc17.jar)
├── src/
│   ├── cli/
│   └── gui/
├── sql/
└── ...
```

## Usage

When compiling and running, include the JAR in your classpath:

### For CLI Version:
```bash
# Compile
javac -cp .:ojdbc8.jar src/cli/*.java

# Run
java -cp .:ojdbc8.jar:src/cli MainMenu
```

### For GUI Version:
```bash
# Compile
javac -cp .:ojdbc8.jar src/gui/*.java

# Run
java -cp .:ojdbc8.jar:src/gui EpicerieGUI
```

### Windows Users
Replace `:` with `;` in classpath:

```bash
# CLI
javac -cp .;ojdbc8.jar src/cli/*.java
java -cp .;ojdbc8.jar;src/cli MainMenu

# GUI
javac -cp .;ojdbc8.jar src/gui/*.java
java -cp .;ojdbc8.jar;src/gui EpicerieGUI
```

## Why Not Included?

The JDBC driver JAR is not committed to version control because:
- Large file size (4-7 MB)
- Oracle license terms
- Different versions for different Java versions
- Users should use the version matching their environment

## Troubleshooting

**"ClassNotFoundException: oracle.jdbc.driver.OracleDriver"**
- JAR file not in project root
- JAR file not in classpath
- Wrong JAR name in classpath argument

**Solution:** 
1. Verify JAR exists: `ls -l ojdbc*.jar`
2. Check classpath includes it: `-cp .:ojdbc8.jar:src/cli` or `src/gui`
3. Verify JAR name matches exactly what you downloaded

**"UnsupportedClassVersionError"**
- JDBC driver version doesn't match Java version
- Download correct version for your JDK

**Check Java version:**
```bash
java -version
# Java 17 → use ojdbc17.jar
# Java 11 → use ojdbc11.jar
# Java 8 → use ojdbc8.jar
```
