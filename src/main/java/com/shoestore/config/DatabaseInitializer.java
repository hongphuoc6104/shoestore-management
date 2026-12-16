package com.shoestore.config;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates the schema, upgrades older databases in place (idempotent ALTER TABLE ... ADD COLUMN only when the
 * column is missing), seeds sample data into an empty database and back-fills derived columns.
 */
public final class DatabaseInitializer {
    /** Prefix of auto-generated 13-digit barcodes: "8936" + 9-digit product id. */
    public static final String BARCODE_PREFIX = "8936";

    private DatabaseInitializer() {
    }

    public static void initialize() {
        try (Connection connection = DatabaseConnection.getConnection()) {
            enableWalMode(connection);
            createTables(connection);
            ensureColumnsExist(connection);
            createIndexes(connection);
            if (isDatabaseEmpty(connection)) {
                SampleDataSeeder.seed(connection);
            }
            backfillDerivedColumns(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to initialize SQLite database", exception);
        }
    }

    private static void enableWalMode(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet ignored = statement.executeQuery("PRAGMA journal_mode = WAL;")) {
        }
    }

    private static void createTables(Connection connection) throws SQLException {
        String[] ddlStatements = {
            """
            CREATE TABLE IF NOT EXISTS employees (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                employee_code TEXT NOT NULL UNIQUE,
                full_name TEXT NOT NULL,
                phone TEXT NOT NULL,
                address TEXT NOT NULL,
                position TEXT NOT NULL,
                status TEXT NOT NULL DEFAULT 'Đang làm việc'
            );
            """,
            """
            CREATE TABLE IF NOT EXISTS customers (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                customer_code TEXT NOT NULL UNIQUE,
                full_name TEXT NOT NULL,
                phone TEXT NOT NULL,
                address TEXT NOT NULL
            );
            """,
            """
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL UNIQUE COLLATE NOCASE,
                password_hash TEXT NOT NULL,
                role TEXT NOT NULL CHECK (role IN ('ADMIN', 'STAFF', 'CUSTOMER')),
                employee_id INTEGER,
                customer_id INTEGER,
                active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
                FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE SET NULL,
                FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL
            );
            """,
            """
            CREATE TABLE IF NOT EXISTS categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category_code TEXT NOT NULL UNIQUE,
                name TEXT NOT NULL,
                brand TEXT NOT NULL,
                description TEXT NOT NULL
            );
            """,
            """
            CREATE TABLE IF NOT EXISTS products (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                product_code TEXT NOT NULL UNIQUE,
                name TEXT NOT NULL,
                category_id INTEGER NOT NULL,
                brand TEXT NOT NULL,
                size INTEGER NOT NULL CHECK (size > 0),
                color TEXT NOT NULL,
                import_price INTEGER NOT NULL CHECK (import_price >= 0),
                selling_price INTEGER NOT NULL CHECK (selling_price >= 0),
                stock_quantity INTEGER NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
                status TEXT NOT NULL DEFAULT 'Đang kinh doanh',
                image_path TEXT NOT NULL DEFAULT '',
                FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT
            );
            """,
            """
            CREATE TABLE IF NOT EXISTS invoices (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                invoice_code TEXT NOT NULL UNIQUE,
                customer_id INTEGER,
                employee_id INTEGER NOT NULL,
                created_at TEXT NOT NULL,
                total_amount INTEGER NOT NULL CHECK (total_amount >= 0),
                amount_paid INTEGER NOT NULL CHECK (amount_paid >= 0),
                change_amount INTEGER NOT NULL CHECK (change_amount >= 0),
                FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL,
                FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE RESTRICT
            );
            """,
            """
            CREATE TABLE IF NOT EXISTS invoice_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                invoice_id INTEGER NOT NULL,
                product_id INTEGER NOT NULL,
                quantity INTEGER NOT NULL CHECK (quantity > 0),
                unit_price INTEGER NOT NULL CHECK (unit_price >= 0),
                subtotal INTEGER NOT NULL CHECK (subtotal >= 0),
                FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE CASCADE,
                FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT
            );
            """,
            """
            CREATE TABLE IF NOT EXISTS stock_imports (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                import_code TEXT NOT NULL UNIQUE,
                employee_id INTEGER NOT NULL,
                supplier_name TEXT NOT NULL,
                created_at TEXT NOT NULL,
                total_cost INTEGER NOT NULL CHECK (total_cost >= 0),
                FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE RESTRICT
            );
            """,
            """
            CREATE TABLE IF NOT EXISTS stock_import_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                import_id INTEGER NOT NULL,
                product_id INTEGER NOT NULL,
                quantity INTEGER NOT NULL CHECK (quantity > 0),
                import_price INTEGER NOT NULL CHECK (import_price >= 0),
                subtotal INTEGER NOT NULL CHECK (subtotal >= 0),
                FOREIGN KEY (import_id) REFERENCES stock_imports(id) ON DELETE CASCADE,
                FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT
            );
            """,
            """
            CREATE TABLE IF NOT EXISTS activity_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER,
                username TEXT NOT NULL,
                employee_name TEXT NOT NULL,
                role TEXT NOT NULL,
                action_type TEXT NOT NULL,
                module_name TEXT NOT NULL,
                target_code TEXT NOT NULL,
                description TEXT NOT NULL,
                created_at TEXT NOT NULL,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
            );
            """,
            """
            CREATE TABLE IF NOT EXISTS promotions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                type TEXT NOT NULL CHECK (type IN ('PRODUCT_PERCENT', 'BUY_X_GET_Y', 'INVOICE_PERCENT')),
                product_id INTEGER,
                percent INTEGER NOT NULL DEFAULT 0 CHECK (percent BETWEEN 0 AND 100),
                buy_qty INTEGER NOT NULL DEFAULT 0 CHECK (buy_qty >= 0),
                free_qty INTEGER NOT NULL DEFAULT 0 CHECK (free_qty >= 0),
                min_invoice_total INTEGER NOT NULL DEFAULT 0 CHECK (min_invoice_total >= 0),
                start_date TEXT NOT NULL,
                end_date TEXT NOT NULL,
                active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
                CHECK (end_date >= start_date),
                FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
            );
            """
        };

        try (Statement statement = connection.createStatement()) {
            for (String ddl : ddlStatements) {
                statement.execute(ddl);
            }
        }
    }

    private static void ensureColumnsExist(Connection connection) throws SQLException {
        if (!hasColumn(connection, "products", "image_path")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE products ADD COLUMN image_path TEXT NOT NULL DEFAULT ''");
            }
        }
        if (!hasColumn(connection, "users", "customer_id")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE users ADD COLUMN customer_id INTEGER REFERENCES customers(id) ON DELETE SET NULL");
            }
        }
        // Loyalty program
        addColumnIfMissing(connection, "customers", "loyalty_points", "INTEGER NOT NULL DEFAULT 0 CHECK (loyalty_points >= 0)");
        addColumnIfMissing(connection, "customers", "total_spent", "INTEGER NOT NULL DEFAULT 0 CHECK (total_spent >= 0)");
        // Barcode + restock threshold
        addColumnIfMissing(connection, "products", "barcode", "TEXT");
        addColumnIfMissing(connection, "products", "reorder_level", "INTEGER NOT NULL DEFAULT 5 CHECK (reorder_level >= 0)");
        // Discount breakdown (total_amount stays the amount actually payable)
        addColumnIfMissing(connection, "invoices", "subtotal_amount", "INTEGER NOT NULL DEFAULT 0 CHECK (subtotal_amount >= 0)");
        addColumnIfMissing(connection, "invoices", "promo_discount", "INTEGER NOT NULL DEFAULT 0 CHECK (promo_discount >= 0)");
        addColumnIfMissing(connection, "invoices", "tier_discount", "INTEGER NOT NULL DEFAULT 0 CHECK (tier_discount >= 0)");
        addColumnIfMissing(connection, "invoices", "manual_discount", "INTEGER NOT NULL DEFAULT 0 CHECK (manual_discount >= 0)");
        addColumnIfMissing(connection, "invoices", "points_discount", "INTEGER NOT NULL DEFAULT 0 CHECK (points_discount >= 0)");
        addColumnIfMissing(connection, "invoices", "points_used", "INTEGER NOT NULL DEFAULT 0 CHECK (points_used >= 0)");
        addColumnIfMissing(connection, "invoices", "points_earned", "INTEGER NOT NULL DEFAULT 0 CHECK (points_earned >= 0)");
        addColumnIfMissing(connection, "invoices", "promotion_note", "TEXT NOT NULL DEFAULT ''");
    }

    private static void addColumnIfMissing(Connection connection, String table, String column, String definition) throws SQLException {
        if (!hasColumn(connection, table, column)) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            }
        }
    }

    private static void createIndexes(Connection connection) throws SQLException {
        String[] ddl = {
            "CREATE UNIQUE INDEX IF NOT EXISTS idx_products_barcode ON products(barcode) WHERE barcode IS NOT NULL",
            "CREATE INDEX IF NOT EXISTS idx_invoices_created_at ON invoices(created_at)",
            "CREATE INDEX IF NOT EXISTS idx_invoices_customer ON invoices(customer_id)",
            "CREATE INDEX IF NOT EXISTS idx_invoice_items_invoice ON invoice_items(invoice_id)",
            "CREATE INDEX IF NOT EXISTS idx_invoice_items_product ON invoice_items(product_id)",
            "CREATE INDEX IF NOT EXISTS idx_promotions_dates ON promotions(active, start_date, end_date)"
        };
        try (Statement statement = connection.createStatement()) {
            for (String sql : ddl) {
                statement.execute(sql);
            }
        }
    }

    /** Fills columns that older databases (or minimal seeds) leave empty. Safe to run on every start. */
    private static void backfillDerivedColumns(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE products SET barcode = '" + BARCODE_PREFIX
                    + "' || printf('%09d', id) WHERE (barcode IS NULL OR TRIM(barcode) = '')"
                    + " AND NOT EXISTS (SELECT 1 FROM products p2 WHERE p2.barcode = '" + BARCODE_PREFIX
                    + "' || printf('%09d', products.id))");
            statement.executeUpdate("""
                UPDATE invoices
                SET subtotal_amount = total_amount + promo_discount + tier_discount + manual_discount + points_discount
                WHERE subtotal_amount = 0 AND total_amount > 0
                """);
        }
    }

    /** Barcode assigned automatically to a product that has none. */
    public static String defaultBarcode(int productId) {
        return BARCODE_PREFIX + String.format("%09d", productId);
    }

    private static boolean hasColumn(Connection connection, String tableName, String columnName) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("PRAGMA table_info(" + tableName + ")")) {
            while (rs.next()) {
                if (columnName.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isDatabaseEmpty(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM users")) {
            return !resultSet.next() || resultSet.getInt(1) == 0;
        }
    }
}
