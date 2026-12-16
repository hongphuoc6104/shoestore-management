package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.model.StockImport;
import com.shoestore.model.StockImportItem;
import com.shoestore.model.User;
import com.shoestore.util.FormatUtils;
import com.shoestore.util.PermissionGuard;
import com.shoestore.util.SessionManager;
import com.shoestore.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StockImportDao {
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String BASE_SELECT = """
        SELECT si.id, si.import_code, si.employee_id,
               COALESCE(e.full_name, 'Nhân viên kho') AS employee_name,
               si.supplier_name, si.created_at, si.total_cost
        FROM stock_imports si
        LEFT JOIN employees e ON si.employee_id = e.id
        """;

    public StockImportDao() {
    }

    public static List<StockImport> findAll() {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem danh sách phiếu nhập kho");
        }
        String sql = BASE_SELECT + " ORDER BY si.id DESC";
        List<StockImport> imports = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                imports.add(mapImport(rs));
            }
            return imports;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load stock imports", exception);
        }
    }

    public static List<StockImport> search(String keyword) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Tìm kiếm phiếu nhập kho");
        }
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String sql = BASE_SELECT + """
            WHERE LOWER(si.import_code) LIKE ? ESCAPE '\\'
               OR LOWER(si.supplier_name) LIKE ? ESCAPE '\\'
               OR LOWER(COALESCE(e.full_name, '')) LIKE ? ESCAPE '\\'
               OR LOWER(si.created_at) LIKE ? ESCAPE '\\'
            ORDER BY si.id DESC
            """;
        String pattern = ValidationUtils.escapeLikePattern(keyword);
        List<StockImport> imports = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    imports.add(mapImport(rs));
                }
            }
            return imports;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to search stock imports", exception);
        }
    }

    public static List<StockImportItem> findItemsByImportId(int importId) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem chi tiết phiếu nhập kho");
        }
        String sql = """
            SELECT sii.id, sii.import_id, sii.product_id,
                   p.product_code, p.name AS product_name, p.size, p.color,
                   sii.quantity, sii.import_price, sii.subtotal
            FROM stock_import_items sii
            JOIN products p ON sii.product_id = p.id
            WHERE sii.import_id = ?
            ORDER BY sii.id ASC
            """;
        List<StockImportItem> items = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, importId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    items.add(new StockImportItem(
                            rs.getInt("id"),
                            rs.getInt("import_id"),
                            rs.getInt("product_id"),
                            rs.getString("product_code"),
                            rs.getString("product_name"),
                            rs.getInt("size"),
                            rs.getString("color"),
                            rs.getInt("quantity"),
                            rs.getLong("import_price"),
                            rs.getLong("subtotal")
                    ));
                }
            }
            return items;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load stock import items", exception);
        }
    }

    public static int createStockImport(StockImport stockImport, List<StockImportItem> items) {
        PermissionGuard.requireAdmin("Lập phiếu nhập kho");
        User activeUser = PermissionGuard.requireAuthenticated();
        if (stockImport == null) {
            throw new IllegalArgumentException("Thông tin phiếu nhập kho không hợp lệ.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Danh sách mặt hàng nhập trống.");
        }
        ValidationUtils.requireNonNegativeAmount(stockImport.getTotalCost(), "Tổng chi phí nhập");

        long computedTotal = 0L;
        Map<Integer, Integer> incomingQtyByProduct = new LinkedHashMap<>();
        for (StockImportItem item : items) {
            if (item == null || item.getProductId() <= 0) {
                throw new IllegalArgumentException("Dòng sản phẩm nhập kho không hợp lệ.");
            }
            ValidationUtils.requirePositiveQuantity(item.getQuantity(), "Số lượng nhập kho");
            ValidationUtils.requirePositiveAmount(item.getImportPrice(), "Đơn giá nhập kho");

            long sub = ValidationUtils.safeMultiply(item.getImportPrice(), item.getQuantity());
            item.setSubtotal(sub);
            computedTotal = ValidationUtils.safeAdd(computedTotal, sub);

            int prevQty = incomingQtyByProduct.getOrDefault(item.getProductId(), 0);
            incomingQtyByProduct.put(item.getProductId(), ValidationUtils.safeAddInt(prevQty, item.getQuantity()));
        }

        String duplicateCodeSql = "SELECT COUNT(*) FROM stock_imports WHERE LOWER(import_code) = LOWER(?)";
        String checkProductSql = "SELECT stock_quantity FROM products WHERE id = ?";
        String insertImportSql = """
            INSERT INTO stock_imports (import_code, employee_id, supplier_name, created_at, total_cost)
            VALUES (?, ?, ?, ?, ?)
            """;
        String insertItemSql = """
            INSERT INTO stock_import_items (import_id, product_id, quantity, import_price, subtotal)
            VALUES (?, ?, ?, ?, ?)
            """;
        String updateProductSql = """
            UPDATE products
            SET stock_quantity = stock_quantity + ?, import_price = ?
            WHERE id = ?
            """;

        int savedImportId;
        String savedCode = null;
        String savedSupplier;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String code = (stockImport.getImportCode() == null || stockImport.getImportCode().isBlank())
                        ? generateNextCode(connection)
                        : stockImport.getImportCode().trim();
                savedCode = code;

                try (PreparedStatement dupStmt = connection.prepareStatement(duplicateCodeSql)) {
                    dupStmt.setString(1, code);
                    try (ResultSet rs = dupStmt.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new IllegalStateException("Mã phiếu nhập '" + code + "' đã tồn tại.");
                        }
                    }
                }

                try (PreparedStatement checkProdStmt = connection.prepareStatement(checkProductSql)) {
                    for (Map.Entry<Integer, Integer> entry : incomingQtyByProduct.entrySet()) {
                        checkProdStmt.setInt(1, entry.getKey());
                        try (ResultSet rs = checkProdStmt.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalStateException("Không tìm thấy sản phẩm ID " + entry.getKey());
                            }
                            ValidationUtils.safeAddInt(rs.getInt("stock_quantity"), entry.getValue());
                        }
                    }
                }

                String createdAt = (stockImport.getCreatedAt() == null || stockImport.getCreatedAt().isBlank())
                        ? LocalDateTime.now().format(DATETIME_FMT)
                        : stockImport.getCreatedAt().trim();
                int employeeId = resolveEmployeeIdForImport(connection, stockImport.getEmployeeId(), activeUser);
                stockImport.setEmployeeId(employeeId);
                String supplier = (stockImport.getSupplierName() == null || stockImport.getSupplierName().isBlank())
                        ? "Nhà phân phối Giày Chính Hãng"
                        : stockImport.getSupplierName().trim();

                int importId;
                try (PreparedStatement impStmt = connection.prepareStatement(insertImportSql, Statement.RETURN_GENERATED_KEYS)) {
                    impStmt.setString(1, code);
                    impStmt.setInt(2, employeeId);
                    impStmt.setString(3, supplier);
                    impStmt.setString(4, createdAt);
                    impStmt.setLong(5, computedTotal);
                    impStmt.executeUpdate();
                    try (ResultSet keys = impStmt.getGeneratedKeys()) {
                        importId = keys.next() ? keys.getInt(1) : 0;
                    }
                }
                if (importId <= 0) {
                    throw new IllegalStateException("Không thể tạo mã định danh phiếu nhập kho mới.");
                }
                stockImport.setId(importId);
                stockImport.setImportCode(code);
                stockImport.setCreatedAt(createdAt);
                stockImport.setTotalCost(computedTotal);

                try (PreparedStatement itemStmt = connection.prepareStatement(insertItemSql);
                     PreparedStatement prodStmt = connection.prepareStatement(updateProductSql)) {
                    for (StockImportItem item : items) {
                        itemStmt.setInt(1, importId);
                        itemStmt.setInt(2, item.getProductId());
                        itemStmt.setInt(3, item.getQuantity());
                        itemStmt.setLong(4, item.getImportPrice());
                        itemStmt.setLong(5, item.getSubtotal());
                        itemStmt.executeUpdate();

                        prodStmt.setInt(1, item.getQuantity());
                        prodStmt.setLong(2, item.getImportPrice());
                        prodStmt.setInt(3, item.getProductId());
                        prodStmt.executeUpdate();
                    }
                }

                connection.commit();
                savedImportId = importId;
                savedSupplier = supplier;
            } catch (SQLException | RuntimeException exception) {
                DatabaseConnection.rollbackQuietly(connection);
                if (exception instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                if (exception instanceof SQLException sqlException && DatabaseConnection.isUniqueConstraintViolation(sqlException)) {
                    throw new IllegalStateException("Mã phiếu nhập '" + savedCode + "' đã tồn tại.", sqlException);
                }
                throw new IllegalStateException("Failed to create stock import transaction", exception);
            } finally {
                DatabaseConnection.restoreAutoCommitQuietly(connection);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database error during stock import transaction", exception);
        }
        ActivityLogDao.log("STOCK_IMPORT", "NHẬP KHO", savedCode,
                "Nhập kho phiếu " + savedCode + " từ '" + savedSupplier + "' - Tổng vốn: " + FormatUtils.formatCurrency(computedTotal));
        return savedImportId;
    }

    private static int resolveEmployeeIdForImport(Connection connection, int requestedEmpId, User activeUser) throws SQLException {
        int candidate = requestedEmpId;
        if (candidate <= 0 && activeUser.getEmployeeId() != null) {
            candidate = activeUser.getEmployeeId();
        }
        String checkEmpSql = "SELECT 1 FROM employees WHERE id = ? AND LOWER(TRIM(COALESCE(status, ''))) <> 'đã nghỉ việc'";
        if (candidate > 0) {
            try (PreparedStatement ps = connection.prepareStatement(checkEmpSql)) {
                ps.setInt(1, candidate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return candidate;
                    }
                }
            }
            throw new IllegalStateException("Nhân viên lập phiếu nhập ID " + candidate + " không tồn tại hoặc đã nghỉ việc.");
        }
        String fallbackSql = "SELECT id FROM employees WHERE LOWER(TRIM(COALESCE(status, ''))) <> 'đã nghỉ việc' ORDER BY id ASC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(fallbackSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new IllegalStateException("Hệ thống chưa có nhân viên đang làm việc để ghi nhận phiếu nhập kho.");
    }

    public static String generateNextCode() {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return generateNextCode(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to generate import code", exception);
        }
    }

    private static String generateNextCode(Connection connection) throws SQLException {
        String maxSql = "SELECT COALESCE(MAX(id), 0) + 1 FROM stock_imports";
        String existsSql = "SELECT 1 FROM stock_imports WHERE LOWER(import_code) = LOWER(?)";
        try (PreparedStatement maxStmt = connection.prepareStatement(maxSql);
             PreparedStatement existsStmt = connection.prepareStatement(existsSql);
             ResultSet rs = maxStmt.executeQuery()) {
            int candidate = rs.next() ? Math.max(1, rs.getInt(1)) : 1;
            while (true) {
                String code = String.format("PN%03d", candidate);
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

    private static StockImport mapImport(ResultSet rs) throws SQLException {
        return new StockImport(
                rs.getInt("id"),
                rs.getString("import_code"),
                rs.getInt("employee_id"),
                rs.getString("employee_name"),
                rs.getString("supplier_name"),
                rs.getString("created_at"),
                rs.getLong("total_cost")
        );
    }
}
