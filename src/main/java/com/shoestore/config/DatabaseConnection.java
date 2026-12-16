package com.shoestore.config;

import org.sqlite.Function;
import org.sqlite.SQLiteConfig;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.CodeSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;

public final class DatabaseConnection {
    private static final Path APP_HOME = resolveAppHome();
    private static volatile Path databasePath = resolveDefaultDatabasePath();

    private DatabaseConnection() {
    }

    /** Base directory of the application, independent of the caller's working directory on Windows/Explorer. */
    public static Path getAppHome() {
        return APP_HOME;
    }

    public static void setDatabasePath(Path path) {
        if (path != null) {
            databasePath = path;
        }
    }

    public static Path getDatabasePath() {
        return databasePath;
    }

    public static Connection getConnection() throws SQLException {
        String url = "jdbc:sqlite:" + databasePath.toString();
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setBusyTimeout(5000);
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        Connection connection = DriverManager.getConnection(url, config.toProperties());
        registerUnicodeCaseFunctions(connection);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON;");
            statement.execute("PRAGMA busy_timeout = 5000;");
        }
        return connection;
    }

    /** Replaces SQLite's ASCII-only LOWER/UPPER with full Unicode case folding (needed for Vietnamese diacritics). */
    private static void registerUnicodeCaseFunctions(Connection connection) throws SQLException {
        Function.create(connection, "LOWER", new Function() {
            @Override
            protected void xFunc() throws SQLException {
                if (args() != 1 || value_text(0) == null) {
                    result((String) null);
                } else {
                    result(value_text(0).toLowerCase(Locale.ROOT));
                }
            }
        }, 1, Function.FLAG_DETERMINISTIC);
        Function.create(connection, "UPPER", new Function() {
            @Override
            protected void xFunc() throws SQLException {
                if (args() != 1 || value_text(0) == null) {
                    result((String) null);
                } else {
                    result(value_text(0).toUpperCase(Locale.ROOT));
                }
            }
        }, 1, Function.FLAG_DETERMINISTIC);
    }

    private static Path resolveAppHome() {
        String override = System.getProperty("shoestore.home");
        if (override != null && !override.isBlank()) {
            return Paths.get(override.trim()).toAbsolutePath().normalize();
        }
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        if (Files.exists(cwd.resolve("shoestore.db")) || Files.exists(cwd.resolve("pom.xml"))) {
            return cwd;
        }
        try {
            CodeSource cs = DatabaseConnection.class.getProtectionDomain().getCodeSource();
            if (cs != null && cs.getLocation() != null) {
                URI uri = cs.getLocation().toURI();
                if ("file".equalsIgnoreCase(uri.getScheme())) {
                    Path codePath = Paths.get(uri).toAbsolutePath().normalize();
                    Path dir = Files.isDirectory(codePath) ? codePath : codePath.getParent();
                    if (dir != null) {
                        Path fileName = dir.getFileName();
                        if (fileName != null && "target".equalsIgnoreCase(fileName.toString()) && dir.getParent() != null) {
                            return dir.getParent();
                        }
                        if (fileName != null && "classes".equalsIgnoreCase(fileName.toString())
                                && dir.getParent() != null && dir.getParent().getParent() != null) {
                            return dir.getParent().getParent();
                        }
                        if (Files.isWritable(dir)) {
                            return dir;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return cwd;
    }

    private static Path resolveDefaultDatabasePath() {
        String dbOverride = System.getProperty("shoestore.db");
        if (dbOverride != null && !dbOverride.isBlank()) {
            return Paths.get(dbOverride.trim());
        }
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        if (APP_HOME.equals(cwd)) {
            return Paths.get("shoestore.db");
        }
        return APP_HOME.resolve("shoestore.db");
    }

    public static void rollbackQuietly(Connection connection) {
        if (connection != null) {
            try {
                if (!connection.getAutoCommit()) {
                    connection.rollback();
                }
            } catch (SQLException ignored) {
            }
        }
    }

    public static void restoreAutoCommitQuietly(Connection connection) {
        if (connection != null) {
            try {
                if (!connection.getAutoCommit()) {
                    connection.setAutoCommit(true);
                }
            } catch (SQLException ignored) {
            }
        }
    }

    public static boolean isUniqueConstraintViolation(SQLException exception) {
        SQLException current = exception;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && message.toUpperCase().contains("UNIQUE")) {
                return true;
            }
            if (current.getErrorCode() == 19 && message != null && message.toUpperCase().contains("CONSTRAINT")) {
                return message.toUpperCase().contains("UNIQUE");
            }
            current = current.getNextException();
        }
        return false;
    }
}
