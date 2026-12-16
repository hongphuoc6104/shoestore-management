package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.model.Customer;
import com.shoestore.model.User;
import com.shoestore.util.PermissionGuard;
import com.shoestore.util.SessionManager;
import com.shoestore.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CustomerDao {
    public CustomerDao() {
    }

    public static List<Customer> findAll() {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem danh sách khách hàng");
        }
        String sql = "SELECT id, customer_code, full_name, phone, address, loyalty_points, total_spent FROM customers ORDER BY id ASC";
        List<Customer> customers = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                customers.add(mapRow(rs));
            }
            return customers;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load customers", exception);
        }
    }

    public static Customer findById(int id) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireCustomerOwnOrStaff(id);
        }
        String sql = "SELECT id, customer_code, full_name, phone, address, loyalty_points, total_spent FROM customers WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to find customer", exception);
        }
    }

    public static List<Customer> search(String keyword) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Tìm kiếm khách hàng");
        }
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String sql = """
            SELECT id, customer_code, full_name, phone, address, loyalty_points, total_spent
            FROM customers
            WHERE LOWER(customer_code) LIKE ? ESCAPE '\\'
               OR LOWER(full_name) LIKE ? ESCAPE '\\'
               OR LOWER(phone) LIKE ? ESCAPE '\\'
               OR LOWER(address) LIKE ? ESCAPE '\\'
            ORDER BY id ASC
            """;
        String pattern = ValidationUtils.escapeLikePattern(keyword);
        List<Customer> customers = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    customers.add(mapRow(rs));
                }
            }
            return customers;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to search customers", exception);
        }
    }

    public static boolean insert(Customer customer) {
        PermissionGuard.requireStaffOrAdmin("Thêm khách hàng");
        if (customer == null) {
            throw new IllegalArgumentException("Thông tin khách hàng không hợp lệ.");
        }
        String validName = ValidationUtils.requireNonBlank(customer.getFullName(), "Họ tên khách hàng");
        String validPhone = ValidationUtils.requireValidPhone(customer.getPhone());
        String address = customer.getAddress() != null ? customer.getAddress().trim() : "";

        String duplicateSql = "SELECT COUNT(*) FROM customers WHERE LOWER(customer_code) = LOWER(?)";
        String insertSql = "INSERT INTO customers (customer_code, full_name, phone, address) VALUES (?, ?, ?, ?)";
        boolean inserted;
        String code = null;
        try (Connection connection = DatabaseConnection.getConnection()) {
            code = (customer.getCustomerCode() == null || customer.getCustomerCode().isBlank())
                    ? generateNextCode(connection)
                    : customer.getCustomerCode().trim();
            try (PreparedStatement dupStmt = connection.prepareStatement(duplicateSql)) {
                dupStmt.setString(1, code);
                try (ResultSet rs = dupStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Mã khách hàng '" + code + "' đã tồn tại.");
                    }
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, code);
                statement.setString(2, validName);
                statement.setString(3, validPhone);
                statement.setString(4, address);
                inserted = statement.executeUpdate() > 0;
                if (inserted) {
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (keys.next()) {
                            customer.setId(keys.getInt(1));
                        }
                    }
                    customer.setCustomerCode(code);
                }
            }
        } catch (SQLException exception) {
            if (DatabaseConnection.isUniqueConstraintViolation(exception)) {
                throw new IllegalStateException("Mã khách hàng '" + code + "' đã tồn tại.", exception);
            }
            throw new IllegalStateException("Failed to insert customer", exception);
        }
        if (inserted) {
            ActivityLogDao.log("CREATE", "KHÁCH HÀNG", code,
                    "Thêm khách hàng mới: " + validName + " - " + validPhone);
        }
        return inserted;
    }

    public static boolean update(Customer customer) {
        PermissionGuard.requireStaffOrAdmin("Cập nhật khách hàng");
        if (customer == null || customer.getId() <= 0) {
            throw new IllegalArgumentException("Khách hàng cần cập nhật không hợp lệ.");
        }
        String validCode = ValidationUtils.requireNonBlank(customer.getCustomerCode(), "Mã khách hàng");
        String validName = ValidationUtils.requireNonBlank(customer.getFullName(), "Họ tên khách hàng");
        String validPhone = ValidationUtils.requireValidPhone(customer.getPhone());
        String address = customer.getAddress() != null ? customer.getAddress().trim() : "";

        String duplicateSql = "SELECT COUNT(*) FROM customers WHERE LOWER(customer_code) = LOWER(?) AND id <> ?";
        String updateSql = "UPDATE customers SET customer_code = ?, full_name = ?, phone = ?, address = ? WHERE id = ?";
        boolean updated;
        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement dupStmt = connection.prepareStatement(duplicateSql)) {
                dupStmt.setString(1, validCode);
                dupStmt.setInt(2, customer.getId());
                try (ResultSet rs = dupStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Mã khách hàng '" + validCode + "' đã tồn tại.");
                    }
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                statement.setString(1, validCode);
                statement.setString(2, validName);
                statement.setString(3, validPhone);
                statement.setString(4, address);
                statement.setInt(5, customer.getId());
                updated = statement.executeUpdate() > 0;
            }
        } catch (SQLException exception) {
            if (DatabaseConnection.isUniqueConstraintViolation(exception)) {
                throw new IllegalStateException("Mã khách hàng '" + validCode + "' đã tồn tại.", exception);
            }
            throw new IllegalStateException("Failed to update customer", exception);
        }
        if (updated) {
            ActivityLogDao.log("UPDATE", "KHÁCH HÀNG", validCode,
                    "Cập nhật thông tin khách hàng: " + validName);
        }
        return updated;
    }

    public static boolean updateOwnProfile(int customerId, String fullName, String phone, String address) {
        User activeUser = PermissionGuard.requireAuthenticated();
        boolean isAdmin = "ADMIN".equalsIgnoreCase(activeUser.getRole());
        boolean isOwningCustomer = "CUSTOMER".equalsIgnoreCase(activeUser.getRole())
                && Objects.equals(activeUser.getCustomerId(), customerId);
        if (!isAdmin && !isOwningCustomer) {
            throw new IllegalStateException("Bạn không có quyền cập nhật hồ sơ khách hàng này.");
        }
        if (customerId <= 0) {
            throw new IllegalArgumentException("Mã khách hàng không hợp lệ.");
        }
        String validName = ValidationUtils.requireNonBlank(fullName, "Họ tên khách hàng");
        String validPhone = ValidationUtils.requireValidPhone(phone);
        String validAddress = address != null ? address.trim() : "";

        Customer existing = findById(customerId);
        if (existing == null) {
            throw new IllegalStateException("Không tìm thấy hồ sơ khách hàng.");
        }

        String sql = "UPDATE customers SET full_name = ?, phone = ?, address = ? WHERE id = ?";
        boolean updated;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, validName);
            statement.setString(2, validPhone);
            statement.setString(3, validAddress);
            statement.setInt(4, customerId);
            updated = statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to update customer profile", exception);
        }

        if (updated) {
            User latestSessionUser = SessionManager.getCurrentUser();
            if (latestSessionUser != null && Objects.equals(latestSessionUser.getCustomerId(), customerId)) {
                latestSessionUser.setEmployeeName(validName);
            }
            ActivityLogDao.log("UPDATE", "KHÁCH HÀNG", existing.getCustomerCode(),
                    "Cập nhật thông tin hồ sơ khách hàng: " + validName);
        }
        return updated;
    }

    public static boolean delete(int id) {
        PermissionGuard.requireAdmin("Xóa khách hàng");
        if (id <= 0) {
            return false;
        }
        String findSql = "SELECT id, customer_code, full_name, phone, address, loyalty_points, total_spent FROM customers WHERE id = ?";
        String countInvoicesSql = "SELECT COUNT(*) FROM invoices WHERE customer_id = ?";
        String deleteSql = "DELETE FROM customers WHERE id = ?";
        Customer existing = null;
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
                try (PreparedStatement invStmt = connection.prepareStatement(countInvoicesSql)) {
                    invStmt.setInt(1, id);
                    try (ResultSet rs = invStmt.executeQuery()) {
                        int invoiceCount = rs.next() ? rs.getInt(1) : 0;
                        if (invoiceCount > 0) {
                            throw new IllegalStateException("Không thể xóa khách hàng đã có lịch sử mua hàng.");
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
                throw new IllegalStateException("Không thể xóa khách hàng đã có lịch sử mua hàng.", exception);
            } finally {
                DatabaseConnection.restoreAutoCommitQuietly(connection);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể xóa khách hàng đã có lịch sử mua hàng.", exception);
        }
        if (deleted) {
            String targetCode = existing != null ? existing.getCustomerCode() : ("ID#" + id);
            String targetName = existing != null ? existing.getFullName() : ("ID " + id);
            ActivityLogDao.log("DELETE", "KHÁCH HÀNG", targetCode, "Xóa khách hàng: " + targetName);
        }
        return deleted;
    }

    public static String generateNextCode() {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return generateNextCode(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to generate customer code", exception);
        }
    }

    public static String generateNextCode(Connection connection) throws SQLException {
        String maxSql = "SELECT COALESCE(MAX(id), 0) + 1 FROM customers";
        String existsSql = "SELECT 1 FROM customers WHERE LOWER(customer_code) = LOWER(?)";
        try (PreparedStatement maxStmt = connection.prepareStatement(maxSql);
             PreparedStatement existsStmt = connection.prepareStatement(existsSql);
             ResultSet rs = maxStmt.executeQuery()) {
            int candidate = rs.next() ? Math.max(1, rs.getInt(1)) : 1;
            while (true) {
                String code = String.format("KH%03d", candidate);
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

    private static Customer mapRow(ResultSet rs) throws SQLException {
        Customer customer = new Customer(
                rs.getInt("id"),
                rs.getString("customer_code"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getString("address")
        );
        customer.setLoyaltyPoints(rs.getInt("loyalty_points"));
        customer.setTotalSpent(rs.getLong("total_spent"));
        return customer;
    }
}
