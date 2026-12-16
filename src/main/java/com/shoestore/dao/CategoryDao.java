package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.model.Category;
import com.shoestore.util.PermissionGuard;
import com.shoestore.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class CategoryDao {
    public CategoryDao() {
    }

    public static List<Category> findAll() {
        String sql = "SELECT id, category_code, name, brand, description FROM categories ORDER BY id ASC";
        List<Category> categories = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                categories.add(mapRow(rs));
            }
            return categories;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to query categories", exception);
        }
    }

    public static Category findById(int id) {
        String sql = "SELECT id, category_code, name, brand, description FROM categories WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to find category", exception);
        }
    }

    public static List<Category> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String sql = """
            SELECT id, category_code, name, brand, description
            FROM categories
            WHERE LOWER(category_code) LIKE ? ESCAPE '\\'
               OR LOWER(name) LIKE ? ESCAPE '\\'
               OR LOWER(brand) LIKE ? ESCAPE '\\'
               OR LOWER(description) LIKE ? ESCAPE '\\'
            ORDER BY id ASC
            """;
        String pattern = ValidationUtils.escapeLikePattern(keyword);
        List<Category> categories = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    categories.add(mapRow(rs));
                }
            }
            return categories;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to search categories", exception);
        }
    }

    public static boolean insert(Category category) {
        PermissionGuard.requireAdmin("Thêm danh mục");
        if (category == null) {
            throw new IllegalArgumentException("Thông tin danh mục không hợp lệ.");
        }
        String validName = ValidationUtils.requireNonBlank(category.getName(), "Tên danh mục");
        String brand = category.getBrand() != null ? category.getBrand().trim() : "";
        String description = category.getDescription() != null ? category.getDescription().trim() : "";

        String duplicateSql = "SELECT COUNT(*) FROM categories WHERE LOWER(category_code) = LOWER(?)";
        String insertSql = "INSERT INTO categories (category_code, name, brand, description) VALUES (?, ?, ?, ?)";
        boolean inserted;
        String code = null;
        try (Connection connection = DatabaseConnection.getConnection()) {
            code = (category.getCategoryCode() == null || category.getCategoryCode().isBlank())
                    ? generateNextCode(connection)
                    : category.getCategoryCode().trim();
            try (PreparedStatement dupStmt = connection.prepareStatement(duplicateSql)) {
                dupStmt.setString(1, code);
                try (ResultSet rs = dupStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Mã danh mục '" + code + "' đã tồn tại.");
                    }
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, code);
                statement.setString(2, validName);
                statement.setString(3, brand);
                statement.setString(4, description);
                inserted = statement.executeUpdate() > 0;
                if (inserted) {
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (keys.next()) {
                            category.setId(keys.getInt(1));
                        }
                    }
                    category.setCategoryCode(code);
                }
            }
        } catch (SQLException exception) {
            if (DatabaseConnection.isUniqueConstraintViolation(exception)) {
                throw new IllegalStateException("Mã danh mục '" + code + "' đã tồn tại.", exception);
            }
            throw new IllegalStateException("Failed to insert category", exception);
        }
        if (inserted) {
            ActivityLogDao.log("CREATE", "DANH MỤC", code, "Thêm danh mục mới: " + validName);
        }
        return inserted;
    }

    public static boolean update(Category category) {
        PermissionGuard.requireAdmin("Cập nhật danh mục");
        if (category == null || category.getId() <= 0) {
            throw new IllegalArgumentException("Danh mục cần cập nhật không hợp lệ.");
        }
        String validCode = ValidationUtils.requireNonBlank(category.getCategoryCode(), "Mã danh mục");
        String validName = ValidationUtils.requireNonBlank(category.getName(), "Tên danh mục");
        String brand = category.getBrand() != null ? category.getBrand().trim() : "";
        String description = category.getDescription() != null ? category.getDescription().trim() : "";

        String duplicateSql = "SELECT COUNT(*) FROM categories WHERE LOWER(category_code) = LOWER(?) AND id <> ?";
        String updateSql = "UPDATE categories SET category_code = ?, name = ?, brand = ?, description = ? WHERE id = ?";
        boolean updated;
        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement dupStmt = connection.prepareStatement(duplicateSql)) {
                dupStmt.setString(1, validCode);
                dupStmt.setInt(2, category.getId());
                try (ResultSet rs = dupStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Mã danh mục '" + validCode + "' đã tồn tại.");
                    }
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                statement.setString(1, validCode);
                statement.setString(2, validName);
                statement.setString(3, brand);
                statement.setString(4, description);
                statement.setInt(5, category.getId());
                updated = statement.executeUpdate() > 0;
            }
        } catch (SQLException exception) {
            if (DatabaseConnection.isUniqueConstraintViolation(exception)) {
                throw new IllegalStateException("Mã danh mục '" + validCode + "' đã tồn tại.", exception);
            }
            throw new IllegalStateException("Failed to update category", exception);
        }
        if (updated) {
            ActivityLogDao.log("UPDATE", "DANH MỤC", validCode, "Cập nhật danh mục: " + validName);
        }
        return updated;
    }

    public static boolean delete(int id) {
        PermissionGuard.requireAdmin("Xóa danh mục");
        if (id <= 0) {
            return false;
        }
        String findSql = "SELECT id, category_code, name, brand, description FROM categories WHERE id = ?";
        String countProductsSql = "SELECT COUNT(*) FROM products WHERE category_id = ?";
        String deleteSql = "DELETE FROM categories WHERE id = ?";
        Category existing = null;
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
                try (PreparedStatement countStmt = connection.prepareStatement(countProductsSql)) {
                    countStmt.setInt(1, id);
                    try (ResultSet rs = countStmt.executeQuery()) {
                        int count = rs.next() ? rs.getInt(1) : 0;
                        if (count > 0) {
                            throw new IllegalStateException("Không thể xóa danh mục đang chứa " + count + " sản phẩm.");
                        }
                    }
                }
                try (PreparedStatement deleteStmt = connection.prepareStatement(deleteSql)) {
                    deleteStmt.setInt(1, id);
                    deleted = deleteStmt.executeUpdate() > 0;
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                DatabaseConnection.rollbackQuietly(connection);
                if (exception instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new IllegalStateException("Không thể xóa danh mục đang có sản phẩm tham chiếu.", exception);
            } finally {
                DatabaseConnection.restoreAutoCommitQuietly(connection);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể xóa danh mục đang có sản phẩm tham chiếu.", exception);
        }
        if (deleted) {
            String targetCode = existing != null ? existing.getCategoryCode() : ("ID#" + id);
            String targetName = existing != null ? existing.getName() : ("ID " + id);
            ActivityLogDao.log("DELETE", "DANH MỤC", targetCode, "Xóa danh mục: " + targetName);
        }
        return deleted;
    }

    public static String generateNextCode() {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return generateNextCode(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to generate category code", exception);
        }
    }

    private static String generateNextCode(Connection connection) throws SQLException {
        String maxSql = "SELECT COALESCE(MAX(id), 0) + 1 FROM categories";
        String existsSql = "SELECT 1 FROM categories WHERE LOWER(category_code) = LOWER(?)";
        try (PreparedStatement maxStmt = connection.prepareStatement(maxSql);
             PreparedStatement existsStmt = connection.prepareStatement(existsSql);
             ResultSet rs = maxStmt.executeQuery()) {
            int candidate = rs.next() ? Math.max(1, rs.getInt(1)) : 1;
            while (true) {
                String code = String.format("DM%03d", candidate);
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

    private static Category mapRow(ResultSet rs) throws SQLException {
        return new Category(
                rs.getInt("id"),
                rs.getString("category_code"),
                rs.getString("name"),
                rs.getString("brand"),
                rs.getString("description")
        );
    }
}
