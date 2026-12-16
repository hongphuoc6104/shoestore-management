package com.shoestore.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseSchemaAndSeedTest {
    private Path previousDbPath;

    @BeforeEach
    void capturePath() {
        previousDbPath = DatabaseConnection.getDatabasePath();
    }

    @AfterEach
    void restorePath() {
        DatabaseConnection.setDatabasePath(previousDbPath);
    }

    @Test
    void sqliteSchemaScriptCreatesAllTablesConstraintsAndSeeds(@TempDir Path tempDir) throws Exception {
        Path dbFile = tempDir.resolve("standalone_schema.db");
        String sql = Files.readString(Paths.get("database", "schema_sqlite.sql"), StandardCharsets.UTF_8);

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile);
             Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
            for (String raw : sql.split(";")) {
                String trimmed = raw.trim();
                if (!trimmed.isEmpty()) {
                    st.execute(trimmed);
                }
            }

            try (ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")) {
                assertTrue(rs.next());
                assertEquals(11, rs.getInt(1));
            }

            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM products WHERE image_path LIKE 'images/%'")) {
                assertTrue(rs.next());
                assertTrue(rs.getInt(1) >= 14);
            }

            try (ResultSet rs = st.executeQuery("SELECT role, customer_id FROM users WHERE username = 'khachhang'")) {
                assertTrue(rs.next());
                assertEquals("CUSTOMER", rs.getString(1));
                assertEquals(2, rs.getInt(2));
            }

            assertThrows(SQLException.class, () -> st.executeUpdate(
                    "INSERT INTO users (username, password_hash, role, active) VALUES ('badrole', 'h', 'SUPERUSER', 1)"));
            assertThrows(SQLException.class, () -> st.executeUpdate(
                    "INSERT INTO users (username, password_hash, role, active) VALUES ('ADMIN', 'h', 'STAFF', 1)"));
            assertThrows(SQLException.class, () -> st.executeUpdate(
                    "INSERT INTO products (product_code, name, category_id, brand, size, color, import_price, selling_price, stock_quantity) VALUES ('SPX1', 'Bad Size', 1, 'Nike', 0, 'Den', 100, 200, 1)"));
            assertThrows(SQLException.class, () -> st.executeUpdate(
                    "INSERT INTO products (product_code, name, category_id, brand, size, color, import_price, selling_price, stock_quantity) VALUES ('SPX2', 'Neg Stock', 1, 'Nike', 40, 'Den', 100, 200, -1)"));
            assertThrows(SQLException.class, () -> st.executeUpdate(
                    "INSERT INTO invoice_items (invoice_id, product_id, quantity, unit_price, subtotal) VALUES (1, 1, 0, 100, 0)"));
        }
    }

    @Test
    void allThreeSqlDialectsHaveZeroCommentsAndIdenticalSeedRows() throws Exception {
        String sqliteSql = Files.readString(Paths.get("database", "schema_sqlite.sql"), StandardCharsets.UTF_8);
        String mysqlSql = Files.readString(Paths.get("database", "schema_mysql.sql"), StandardCharsets.UTF_8);
        String mssqlSql = Files.readString(Paths.get("database", "schema_sqlserver.sql"), StandardCharsets.UTF_8);

        for (String content : List.of(sqliteSql, mysqlSql, mssqlSql)) {
            for (String line : content.split("\\R")) {
                String trimmed = line.trim();
                assertFalse(trimmed.startsWith("--"));
                assertFalse(trimmed.contains("/*"));
            }
        }

        assertTrue(mysqlSql.contains("ENUM('ADMIN', 'STAFF', 'CUSTOMER')"));
        assertTrue(mssqlSql.contains("CHECK (role IN ('ADMIN', 'STAFF', 'CUSTOMER'))"));
        assertTrue(mysqlSql.contains("customer_id INT NULL"));
        assertTrue(mssqlSql.contains("customer_id INT NULL"));

        List<String> sqliteInserts = extractNormalizedInserts(sqliteSql);
        List<String> mysqlInserts = extractNormalizedInserts(mysqlSql);
        List<String> mssqlInserts = extractNormalizedInserts(mssqlSql);
        assertEquals(11, sqliteInserts.size());
        assertEquals(sqliteInserts, mysqlInserts);
        assertEquals(sqliteInserts, mssqlInserts);
    }

    @Test
    void databaseInitializerIsIdempotentAndEnablesWalAndForeignKeys(@TempDir Path tempDir) throws Exception {
        Path dbFile = tempDir.resolve("init_idempotent.db");
        DatabaseConnection.setDatabasePath(dbFile);
        DatabaseInitializer.initialize();

        int productsFirst;
        int invoicesFirst;
        int logsFirst;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            productsFirst = queryInt(st, "SELECT COUNT(*) FROM products");
            invoicesFirst = queryInt(st, "SELECT COUNT(*) FROM invoices");
            logsFirst = queryInt(st, "SELECT COUNT(*) FROM activity_logs");
        }

        DatabaseInitializer.initialize();

        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            try (ResultSet rs = st.executeQuery("PRAGMA journal_mode")) {
                assertTrue(rs.next());
                assertEquals("wal", rs.getString(1).toLowerCase());
            }
            try (ResultSet rs = st.executeQuery("PRAGMA foreign_keys")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
            assertEquals(11, queryInt(st, "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'"));
            assertTrue(productsFirst >= 14);
            assertTrue(invoicesFirst >= 10);
            assertTrue(logsFirst >= 17);
            assertEquals(productsFirst, queryInt(st, "SELECT COUNT(*) FROM products"));
            assertEquals(invoicesFirst, queryInt(st, "SELECT COUNT(*) FROM invoices"));
            assertEquals(logsFirst, queryInt(st, "SELECT COUNT(*) FROM activity_logs"));
            assertEquals(0, queryInt(st, "SELECT COUNT(*) FROM products WHERE barcode IS NULL OR TRIM(barcode) = ''"));
        }
    }

    @Test
    void databaseInitializerUpgradesLegacyDatabaseWithoutDataLoss(@TempDir Path tempDir) throws Exception {
        Path legacyDb = tempDir.resolve("legacy_v1.db");
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + legacyDb);
             Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE employees (id INTEGER PRIMARY KEY AUTOINCREMENT, employee_code TEXT NOT NULL UNIQUE, full_name TEXT NOT NULL, phone TEXT NOT NULL, address TEXT NOT NULL, position TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'Đang làm việc')");
            st.execute("CREATE TABLE customers (id INTEGER PRIMARY KEY AUTOINCREMENT, customer_code TEXT NOT NULL UNIQUE, full_name TEXT NOT NULL, phone TEXT NOT NULL, address TEXT NOT NULL)");
            st.execute("CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL UNIQUE COLLATE NOCASE, password_hash TEXT NOT NULL, role TEXT NOT NULL, employee_id INTEGER, active INTEGER NOT NULL DEFAULT 1)");
            st.execute("CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT, category_code TEXT NOT NULL UNIQUE, name TEXT NOT NULL, brand TEXT NOT NULL, description TEXT NOT NULL)");
            st.execute("CREATE TABLE products (id INTEGER PRIMARY KEY AUTOINCREMENT, product_code TEXT NOT NULL UNIQUE, name TEXT NOT NULL, category_id INTEGER NOT NULL, brand TEXT NOT NULL, size INTEGER NOT NULL, color TEXT NOT NULL, import_price INTEGER NOT NULL, selling_price INTEGER NOT NULL, stock_quantity INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL DEFAULT 'Đang kinh doanh')");
            st.execute("CREATE TABLE invoices (id INTEGER PRIMARY KEY AUTOINCREMENT, invoice_code TEXT NOT NULL UNIQUE, customer_id INTEGER, employee_id INTEGER NOT NULL, created_at TEXT NOT NULL, total_amount INTEGER NOT NULL, amount_paid INTEGER NOT NULL, change_amount INTEGER NOT NULL)");
            st.execute("INSERT INTO employees (employee_code, full_name, phone, address, position) VALUES ('NV001', 'Admin', '0901234567', 'HCM', 'QL')");
            st.execute("INSERT INTO users (username, password_hash, role, employee_id, active) VALUES ('admin', 'h', 'ADMIN', 1, 1)");
            st.execute("INSERT INTO categories (category_code, name, brand, description) VALUES ('DM001', 'Giày', 'Nike', 'D')");
            st.execute("INSERT INTO products (product_code, name, category_id, brand, size, color, import_price, selling_price, stock_quantity) VALUES ('SP001', 'Legacy Shoe', 1, 'Nike', 42, 'Trắng', 500000, 900000, 7)");
            st.execute("INSERT INTO invoices (invoice_code, customer_id, employee_id, created_at, total_amount, amount_paid, change_amount) VALUES ('HD001', NULL, 1, '2026-12-01 10:00:00', 900000, 1000000, 100000)");
        }

        DatabaseConnection.setDatabasePath(legacyDb);
        DatabaseInitializer.initialize();

        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            assertEquals(1, queryInt(st, "SELECT COUNT(*) FROM products"));
            try (ResultSet rs = st.executeQuery("SELECT barcode, reorder_level FROM products WHERE id = 1")) {
                assertTrue(rs.next());
                assertEquals("8936000000001", rs.getString("barcode"));
                assertEquals(5, rs.getInt("reorder_level"));
            }
            try (ResultSet rs = st.executeQuery("SELECT subtotal_amount, promo_discount FROM invoices WHERE id = 1")) {
                assertTrue(rs.next());
                assertEquals(900000L, rs.getLong("subtotal_amount"));
                assertEquals(0L, rs.getLong("promo_discount"));
            }
            assertEquals(0, queryInt(st, "SELECT COUNT(*) FROM promotions"));
        }
    }

    private static int queryInt(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            assertTrue(rs.next());
            return rs.getInt(1);
        }
    }

    private static List<String> extractNormalizedInserts(String sqlText) {
        Pattern pattern = Pattern.compile("INSERT INTO\\s+\\w+\\s*\\([^)]+\\)\\s*VALUES\\s*.*?;",
                Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(sqlText);
        List<String> blocks = new ArrayList<>();
        while (matcher.find()) {
            String normalized = matcher.group()
                    .replaceAll("\\bN'", "'")
                    .replaceAll("\\[(\\w+)\\]", "$1")
                    .replaceAll("\\s+", " ")
                    .trim();
            blocks.add(normalized);
        }
        return blocks;
    }
}
