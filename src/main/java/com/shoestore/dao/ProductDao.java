package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.config.DatabaseInitializer;
import com.shoestore.util.Code128;
import com.shoestore.model.Product;
import com.shoestore.util.PermissionGuard;
import com.shoestore.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ProductDao {
    private static final String BASE_SELECT = """
        SELECT p.id, p.product_code, p.name, p.category_id,
               COALESCE(c.name, '') AS category_name,
               p.brand, p.size, p.color, p.import_price, p.selling_price,
               p.stock_quantity, p.status, COALESCE(p.image_path, '') AS image_path,
               p.barcode, p.reorder_level
        FROM products p
        LEFT JOIN categories c ON p.category_id = c.id
        """;

    public ProductDao() {
    }

    public static List<Product> findAll() {
        String sql = BASE_SELECT + " ORDER BY p.id ASC";
        List<Product> products = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                products.add(mapRow(rs));
            }
            return products;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load products", exception);
        }
    }

    public static Product findById(int id) {
        String sql = BASE_SELECT + " WHERE p.id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to find product by id", exception);
        }
    }

    public static List<Product> search(String keyword) {
        return search(keyword, null);
    }

    public static List<Product> search(String keyword, Integer categoryId) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (categoryId != null && categoryId > 0) {
            sql.append(" AND p.category_id = ?");
            params.add(categoryId);
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(p.product_code) LIKE ? ESCAPE '\\'"
                    + " OR LOWER(p.name) LIKE ? ESCAPE '\\'"
                    + " OR LOWER(p.brand) LIKE ? ESCAPE '\\'"
                    + " OR LOWER(p.color) LIKE ? ESCAPE '\\'"
                    + " OR LOWER(COALESCE(c.name, '')) LIKE ? ESCAPE '\\'"
                    + " OR LOWER(COALESCE(p.barcode, '')) LIKE ? ESCAPE '\\')");
            String pattern = ValidationUtils.escapeLikePattern(keyword);
            for (int i = 0; i < 6; i++) {
                params.add(pattern);
            }
        }
        sql.append(" ORDER BY p.id ASC");

        List<Product> products = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    products.add(mapRow(rs));
                }
            }
            return products;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to search products", exception);
        }
    }

    /**
     * Exact (case-insensitive) lookup by product code or barcode — used by the POS scanner field (keyboard + Enter).
     * Returns null when nothing matches.
     */
    public static Product findByCodeOrBarcode(String codeOrBarcode) {
        if (codeOrBarcode == null || codeOrBarcode.isBlank()) {
            return null;
        }
        String sql = BASE_SELECT + """
             WHERE LOWER(p.barcode) = LOWER(?) OR LOWER(p.product_code) = LOWER(?)
             ORDER BY CASE WHEN LOWER(p.barcode) = LOWER(?) THEN 0 ELSE 1 END, p.id ASC
             LIMIT 1
            """;
        String key = codeOrBarcode.trim();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, key);
            statement.setString(2, key);
            statement.setString(3, key);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to find product by code or barcode", exception);
        }
    }

    /** Products whose stock is at or below their own reorder_level, lowest stock first. */
    public static List<Product> findBelowReorderLevel() {
        String sql = BASE_SELECT + " WHERE p.stock_quantity <= p.reorder_level ORDER BY p.stock_quantity ASC, p.id ASC";
        List<Product> products = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                products.add(mapRow(rs));
            }
            return products;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to query products below reorder level", exception);
        }
    }

    public static List<Product> findLowStock(int threshold) {
        String sql = BASE_SELECT + " WHERE p.stock_quantity <= ? ORDER BY p.stock_quantity ASC, p.id ASC";
        List<Product> products = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, threshold);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    products.add(mapRow(rs));
                }
            }
            return products;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to query low-stock products", exception);
        }
    }

    public static boolean insert(Product product) {
        PermissionGuard.requireAdmin("Thêm sản phẩm");
        validateProductFields(product);
        String validName = ValidationUtils.requireNonBlank(product.getName(), "Tên sản phẩm");
        String brand = product.getBrand() != null ? product.getBrand().trim() : "";
        String color = product.getColor() != null ? product.getColor().trim() : "";
        String status = (product.getStatus() != null && !product.getStatus().isBlank())
                ? product.getStatus().trim()
                : "Đang kinh doanh";
        String imagePath = product.getImagePath() != null ? product.getImagePath().trim() : "";
        String barcode = normalizeBarcode(product.getBarcode());

        String duplicateSql = "SELECT COUNT(*) FROM products WHERE LOWER(product_code) = LOWER(?)";
        String checkCategorySql = "SELECT 1 FROM categories WHERE id = ?";
        String insertSql = """
            INSERT INTO products (product_code, name, category_id, brand, size, color, import_price, selling_price, stock_quantity, status, image_path, barcode, reorder_level)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        boolean inserted;
        String code = null;
        try (Connection connection = DatabaseConnection.getConnection()) {
            code = (product.getProductCode() == null || product.getProductCode().isBlank())
                    ? generateNextCode(connection)
                    : product.getProductCode().trim();
            try (PreparedStatement dupStmt = connection.prepareStatement(duplicateSql)) {
                dupStmt.setString(1, code);
                try (ResultSet rs = dupStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Mã sản phẩm '" + code + "' đã tồn tại.");
                    }
                }
            }
            try (PreparedStatement catStmt = connection.prepareStatement(checkCategorySql)) {
                catStmt.setInt(1, product.getCategoryId());
                try (ResultSet rs = catStmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Danh mục sản phẩm không tồn tại.");
                    }
                }
            }
            if (barcode != null) {
                requireUniqueBarcode(connection, barcode, 0);
            }
            try (PreparedStatement statement = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, code);
                statement.setString(2, validName);
                statement.setInt(3, product.getCategoryId());
                statement.setString(4, brand);
                statement.setInt(5, product.getSize());
                statement.setString(6, color);
                statement.setLong(7, product.getImportPrice());
                statement.setLong(8, product.getSellingPrice());
                statement.setInt(9, product.getStockQuantity());
                statement.setString(10, status);
                statement.setString(11, imagePath);
                if (barcode != null) {
                    statement.setString(12, barcode);
                } else {
                    statement.setNull(12, Types.VARCHAR);
                }
                statement.setInt(13, product.getReorderLevel());
                inserted = statement.executeUpdate() > 0;
                if (inserted) {
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (keys.next()) {
                            product.setId(keys.getInt(1));
                        }
                    }
                    product.setProductCode(code);
                    product.setImagePath(imagePath);
                }
            }
            if (inserted && barcode == null && product.getId() > 0) {
                barcode = assignDefaultBarcode(connection, product.getId());
            }
            product.setBarcode(barcode);
        } catch (SQLException exception) {
            if (DatabaseConnection.isUniqueConstraintViolation(exception)) {
                String msg = exception.getMessage() != null ? exception.getMessage().toLowerCase() : "";
                if (msg.contains("barcode")) {
                    throw new IllegalStateException("Mã vạch '" + barcode + "' đã được dùng cho sản phẩm khác.", exception);
                }
                throw new IllegalStateException("Mã sản phẩm '" + code + "' đã tồn tại.", exception);
            }
            throw new IllegalStateException("Failed to insert product", exception);
        }
        if (inserted) {
            ActivityLogDao.log("CREATE", "SẢN PHẨM", code,
                    "Thêm mẫu giày mới: " + validName + " - Cỡ " + product.getSize());
        }
        return inserted;
    }

    public static boolean update(Product product) {
        PermissionGuard.requireAdmin("Cập nhật sản phẩm");
        if (product == null || product.getId() <= 0) {
            throw new IllegalArgumentException("Sản phẩm cần cập nhật không hợp lệ.");
        }
        validateProductFields(product);
        String validCode = ValidationUtils.requireNonBlank(product.getProductCode(), "Mã sản phẩm");
        String validName = ValidationUtils.requireNonBlank(product.getName(), "Tên sản phẩm");
        String brand = product.getBrand() != null ? product.getBrand().trim() : "";
        String color = product.getColor() != null ? product.getColor().trim() : "";
        String status = (product.getStatus() != null && !product.getStatus().isBlank())
                ? product.getStatus().trim()
                : "Đang kinh doanh";
        // null = keep the stored barcode; blank = regenerate the default barcode
        String barcode = product.getBarcode() == null ? null
                : (product.getBarcode().isBlank() ? DatabaseInitializer.defaultBarcode(product.getId())
                : normalizeBarcode(product.getBarcode()));

        String duplicateSql = "SELECT COUNT(*) FROM products WHERE LOWER(product_code) = LOWER(?) AND id <> ?";
        String checkCategorySql = "SELECT 1 FROM categories WHERE id = ?";
        String updateSql = """
            UPDATE products
            SET product_code = ?, name = ?, category_id = ?, brand = ?, size = ?, color = ?,
                import_price = ?, selling_price = ?, stock_quantity = ?, status = ?,
                image_path = COALESCE(?, image_path), barcode = COALESCE(?, barcode), reorder_level = ?
            WHERE id = ?
            """;
        boolean updated;
        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement dupStmt = connection.prepareStatement(duplicateSql)) {
                dupStmt.setString(1, validCode);
                dupStmt.setInt(2, product.getId());
                try (ResultSet rs = dupStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Mã sản phẩm '" + validCode + "' đã tồn tại.");
                    }
                }
            }
            try (PreparedStatement catStmt = connection.prepareStatement(checkCategorySql)) {
                catStmt.setInt(1, product.getCategoryId());
                try (ResultSet rs = catStmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Danh mục sản phẩm không tồn tại.");
                    }
                }
            }
            if (barcode != null) {
                requireUniqueBarcode(connection, barcode, product.getId());
            }
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                statement.setString(1, validCode);
                statement.setString(2, validName);
                statement.setInt(3, product.getCategoryId());
                statement.setString(4, brand);
                statement.setInt(5, product.getSize());
                statement.setString(6, color);
                statement.setLong(7, product.getImportPrice());
                statement.setLong(8, product.getSellingPrice());
                statement.setInt(9, product.getStockQuantity());
                statement.setString(10, status);
                if (product.getImagePath() != null) {
                    statement.setString(11, product.getImagePath().trim());
                } else {
                    statement.setNull(11, Types.VARCHAR);
                }
                if (barcode != null) {
                    statement.setString(12, barcode);
                } else {
                    statement.setNull(12, Types.VARCHAR);
                }
                statement.setInt(13, product.getReorderLevel());
                statement.setInt(14, product.getId());
                updated = statement.executeUpdate() > 0;
            }
        } catch (SQLException exception) {
            if (DatabaseConnection.isUniqueConstraintViolation(exception)) {
                String msg = exception.getMessage() != null ? exception.getMessage().toLowerCase() : "";
                if (msg.contains("barcode")) {
                    throw new IllegalStateException("Mã vạch '" + barcode + "' đã được dùng cho sản phẩm khác.", exception);
                }
                throw new IllegalStateException("Mã sản phẩm '" + validCode + "' đã tồn tại.", exception);
            }
            throw new IllegalStateException("Failed to update product", exception);
        }
        if (updated) {
            ActivityLogDao.log("UPDATE", "SẢN PHẨM", validCode,
                    "Cập nhật sản phẩm: " + validName + " - Trạng thái: " + status);
        }
        return updated;
    }

    public static boolean delete(int id) {
        PermissionGuard.requireAdmin("Xóa sản phẩm");
        if (id <= 0) {
            return false;
        }
        String findSql = BASE_SELECT + " WHERE p.id = ?";
        String txCountSql = """
            SELECT (SELECT COUNT(*) FROM invoice_items WHERE product_id = ?)
                 + (SELECT COUNT(*) FROM stock_import_items WHERE product_id = ?)
            """;
        String deleteSql = "DELETE FROM products WHERE id = ?";
        Product existing = null;
        boolean deleted;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement findStmt = connection.prepareStatement(findSql)) {
                    findStmt.setInt(1, id);
                    try (ResultSet rs = findStmt.executeQuery()) {
                        if (rs.next()) {
                            existing = mapRow(rs);
                        }
                    }
                }
                try (PreparedStatement txStmt = connection.prepareStatement(txCountSql)) {
                    txStmt.setInt(1, id);
                    txStmt.setInt(2, id);
                    try (ResultSet rs = txStmt.executeQuery()) {
                        int txCount = rs.next() ? rs.getInt(1) : 0;
                        if (txCount > 0) {
                            throw new IllegalStateException(
                                    "Sản phẩm đã phát sinh giao dịch hóa đơn/nhập kho. Vui lòng chuyển trạng thái sang 'Ngừng kinh doanh' thay vì xóa."
                            );
                        }
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
                    statement.setInt(1, id);
                    deleted = statement.executeUpdate() > 0;
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                DatabaseConnection.rollbackQuietly(connection);
                if (exception instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new IllegalStateException(
                        "Sản phẩm đã phát sinh giao dịch hóa đơn/nhập kho. Vui lòng chuyển trạng thái sang 'Ngừng kinh doanh' thay vì xóa.",
                        exception
                );
            } finally {
                DatabaseConnection.restoreAutoCommitQuietly(connection);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Sản phẩm đã phát sinh giao dịch hóa đơn/nhập kho. Vui lòng chuyển trạng thái sang 'Ngừng kinh doanh' thay vì xóa.",
                    exception
            );
        }
        if (deleted) {
            String targetCode = existing != null ? existing.getProductCode() : ("ID#" + id);
            String targetName = existing != null ? existing.getName() : ("ID " + id);
            ActivityLogDao.log("DELETE", "SẢN PHẨM", targetCode, "Xóa sản phẩm: " + targetName);
        }
        return deleted;
    }

    public static String generateNextCode() {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return generateNextCode(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to generate product code", exception);
        }
    }

    private static String generateNextCode(Connection connection) throws SQLException {
        String maxSql = "SELECT COALESCE(MAX(id), 0) + 1 FROM products";
        String existsSql = "SELECT 1 FROM products WHERE LOWER(product_code) = LOWER(?)";
        try (PreparedStatement maxStmt = connection.prepareStatement(maxSql);
             PreparedStatement existsStmt = connection.prepareStatement(existsSql);
             ResultSet rs = maxStmt.executeQuery()) {
            int candidate = rs.next() ? Math.max(1, rs.getInt(1)) : 1;
            while (true) {
                String code = String.format("SP%03d", candidate);
                existsStmt.setString(1, code);
                try (ResultSet checkRs = existsStmt.executeQuery()) {
                    if (!checkRs.next()) {
                        return code;
                    }
                }
                candidate++;
            }
        }
    }

    private static void validateProductFields(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Thông tin sản phẩm không hợp lệ.");
        }
        ValidationUtils.requireNonBlank(product.getName(), "Tên sản phẩm");
        if (product.getCategoryId() <= 0) {
            throw new IllegalArgumentException("Vui lòng chọn danh mục sản phẩm hợp lệ.");
        }
        ValidationUtils.requireShoeSize(product.getSize());
        ValidationUtils.requireNonNegativeAmount(product.getImportPrice(), "Giá nhập");
        ValidationUtils.requirePositiveAmount(product.getSellingPrice(), "Giá bán");
        ValidationUtils.requireNonNegativeInt(product.getStockQuantity(), "Số lượng tồn kho");
        ValidationUtils.requireNonNegativeInt(product.getReorderLevel(), "Mức tồn tối thiểu");
    }

    /** Trims; null/blank → null; rejects characters Code128-B cannot encode and values longer than 32 chars. */
    private static String normalizeBarcode(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        if (value.length() > 32) {
            throw new IllegalArgumentException("Mã vạch tối đa 32 ký tự.");
        }
        if (!Code128.isEncodable(value)) {
            throw new IllegalArgumentException("Mã vạch chỉ được chứa ký tự ASCII (không dấu, mã 32–126).");
        }
        return value;
    }

    private static void requireUniqueBarcode(Connection connection, String barcode, int excludeId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT product_code FROM products WHERE LOWER(barcode) = LOWER(?) AND id <> ?")) {
            statement.setString(1, barcode);
            statement.setInt(2, excludeId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalStateException("Mã vạch '" + barcode + "' đã được dùng cho sản phẩm " + rs.getString(1) + ".");
                }
            }
        }
    }

    private static String assignDefaultBarcode(Connection connection, int productId) throws SQLException {
        String barcode = DatabaseInitializer.defaultBarcode(productId);
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE products SET barcode = ? WHERE id = ? AND NOT EXISTS (SELECT 1 FROM products WHERE barcode = ?)")) {
            statement.setString(1, barcode);
            statement.setInt(2, productId);
            statement.setString(3, barcode);
            return statement.executeUpdate() > 0 ? barcode : null;
        }
    }

    private static Product mapRow(ResultSet rs) throws SQLException {
        Product product = new Product(
                rs.getInt("id"),
                rs.getString("product_code"),
                rs.getString("name"),
                rs.getInt("category_id"),
                rs.getString("category_name"),
                rs.getString("brand"),
                rs.getInt("size"),
                rs.getString("color"),
                rs.getLong("import_price"),
                rs.getLong("selling_price"),
                rs.getInt("stock_quantity"),
                rs.getString("status"),
                rs.getString("image_path")
        );
        product.setBarcode(rs.getString("barcode"));
        product.setReorderLevel(rs.getInt("reorder_level"));
        return product;
    }
}
