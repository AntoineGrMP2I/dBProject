SHELL := /bin/bash
# Variables
JAVAC = javac
JAVA = java
BUILD_DIR = build
LIB = lib/ojdbc11.jar

# Source directories
CLI_SRC = src/cli
GUI_SRC = src/gui

# Classpaths
CP_COMPILE = .:$(LIB)
CP_RUN_CLI = $(BUILD_DIR)/cli:$(LIB)
CP_RUN_GUI = $(BUILD_DIR)/gui:$(LIB)

# Compiler flags
JFLAGS = -cp $(CP_COMPILE) -Xlint:unchecked

# Find all Java source files
CLI_SOURCES = $(wildcard $(CLI_SRC)/*.java)
GUI_SOURCES = $(wildcard $(GUI_SRC)/*.java)

# Default target
all: compile

# Create build directories
$(BUILD_DIR):
	mkdir -p $(BUILD_DIR)/cli $(BUILD_DIR)/gui

# Compile CLI
compile-cli: $(BUILD_DIR) $(CLI_SOURCES)
	@echo "Compiling CLI sources..."
	$(JAVAC) $(JFLAGS) -d $(BUILD_DIR)/cli $(CLI_SOURCES)
	@echo "CLI compilation successful."

# Compile GUI
compile-gui: $(BUILD_DIR) $(GUI_SOURCES)
	@echo "Compiling GUI sources..."
	$(JAVAC) $(JFLAGS) -d $(BUILD_DIR)/gui $(GUI_SOURCES)
	@echo "GUI compilation successful."

# Compile both
compile: compile-cli compile-gui

# Run CLI
run-cli: compile-cli
	@echo "PATH utilisé : $$PATH"
	@echo "Running CLI (MainMenu)..."
	@echo "--------------------------------"
	$(JAVA) -cp $(CP_RUN_CLI) MainMenu

# Run GUI
run-gui: compile-gui
	@echo "Running GUI (EpicerieGUI)..."
	@echo "--------------------------------"
	$(JAVA) -cp $(CP_RUN_GUI) EpicerieGUI

# Run GUI Application (alternative)
run-app: compile-gui
	@echo "Running EpicerieApplication..."
	@echo "--------------------------------"
	$(JAVA) -cp $(CP_RUN_GUI) EpicerieApplication

# Clean build artifacts
clean:
	@echo "Cleaning build directory..."
	rm -rf $(BUILD_DIR)
	@echo "Cleaned."

# Help
help:
	@echo "Available targets:"
	@echo "  make           - Compile everything"
	@echo "  make compile   - Compile CLI and GUI"
	@echo "  make run-cli   - Compile and run CLI version"
	@echo "  make run-gui   - Compile and run GUI version"
	@echo "  make clean     - Remove build directory"

.PHONY: all compile compile-cli compile-gui run-cli run-gui run-app clean help