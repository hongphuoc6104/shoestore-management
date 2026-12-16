package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.model.User;
import com.shoestore.util.PasswordUtils;
import com.shoestore.util.PermissionGuard;
import com.shoestore.util.SessionManager;
import com.shoestore.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class UserDao {
    public UserDao() {
    }

    public static User authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            String attemptedUser = username != null ? username.trim() : "";
            ActivityLogDao.logAuth(null, attemptedUser, "", "GUEST", "LOGIN_FAILED",
                    "Đăng nhập thất bại: thiếu tên đăng nhập hoặc mật khẩu");
            return null;
        }

        String trimmedUsername = username.trim();
        String sql = """
            SELECT u.id, u.username, u.password_hash, u.role, u.employee_id, u.customer_id,
                   COALESCE(e.full_name, c.full_name, u.username) AS employee_name,
                   u.active,
                   COALESCE(e.status, 'Đang làm việc') AS employee_status
            FROM users u
            LEFT JOIN employees e ON u.employee_id = e.id
            LEFT JOIN customers c ON u.customer_id = c.id
            WHERE LOWER(u.username) = LOWER(?)
            """;

        Integer logUserId = null;
        String logUsername = trimmedUsername;
        String logEmpName = "";
        String logRole = "GUEST";
        String logAction;
        String logDesc;
        User authenticatedUser = null;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, trimmedUsername);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    logAction = "LOGIN_FAILED";
                    logDesc = "Đăng nhập thất bại: tài khoản '" + trimmedUsername + "' không tồn tại";
                } else {
                    int userId = rs.getInt("id");
                    String dbUsername = rs.getString("username");
                    String storedHash = rs.getString("password_hash");
                    String role = rs.getString("role");
                    int rawEmpId = rs.getInt("employee_id");
                    Integer nullableEmpId = rs.wasNull() ? null : rawEmpId;
                    int rawCustId = rs.getInt("customer_id");
                    Integer nullableCustId = rs.wasNull() ? null : rawCustId;
                    String employeeName = rs.getString("employee_name");
                    boolean active = rs.getInt("active") == 1;
                    String employeeStatus = rs.getString("employee_status");

                    logUserId = userId;
                    logUsername = dbUsername;
                    logEmpName = employeeName;
                    logRole = role;

                    if (!PasswordUtils.verifyPassword(password, storedHash)) {
                        logAction = "LOGIN_FAILED";
                        logDesc = "Đăng nhập thất bại: mật khẩu không chính xác cho tài khoản '" + dbUsername + "'";
                    } else if (!active) {
                        logAction = "LOGIN_FAILED";
                        logDesc = "Đăng nhập bị từ chối: tài khoản '" + dbUsername + "' đã bị vô hiệu hóa";
                    } else if (nullableEmpId != null && employeeStatus != null
                            && "Đã nghỉ việc".equalsIgnoreCase(employeeStatus.trim())) {
                        logAction = "LOGIN_FAILED";
                        logDesc = "Đăng nhập bị từ chối: nhân viên '" + employeeName + "' đã nghỉ việc";
                    } else {
                        authenticatedUser = new User(userId, dbUsername, storedHash, role, nullableEmpId, nullableCustId, employeeName, true);
                        logAction = "LOGIN";
                        logDesc = "Đăng nhập thành công vào hệ thống với vai trò " + role;
                    }
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to authenticate user", exception);
        }

        ActivityLogDao.logAuth(logUserId, logUsername, logEmpName, logRole, logAction, logDesc);
        return authenticatedUser;
    }

    public static List<User> findAll() {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem danh sách tài khoản");
        }
        String sql = """
            SELECT u.id, u.username, u.password_hash, u.role, u.employee_id, u.customer_id,
                   COALESCE(e.full_name, c.full_name, u.username) AS employee_name, u.active
            FROM users u
            LEFT JOIN employees e ON u.employee_id = e.id
            LEFT JOIN customers c ON u.customer_id = c.id
            ORDER BY u.id ASC
            """;
        List<User> users = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                users.add(mapRow(rs));
            }
            return users;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load users", exception);
        }
    }

    public static User findById(int id) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem thông tin tài khoản");
        }
        String sql = """
            SELECT u.id, u.username, u.password_hash, u.role, u.employee_id, u.customer_id,
                   COALESCE(e.full_name, c.full_name, u.username) AS employee_name, u.active
            FROM users u
            LEFT JOIN employees e ON u.employee_id = e.id
            LEFT JOIN customers c ON u.customer_id = c.id
            WHERE u.id = ?
            """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to find user", exception);
        }
    }

    public static boolean create(String username, String password, String role, Integer employeeId) {
        return create(username, password, role, employeeId, null);
    }

    public static boolean create(String username, String password, String role, Integer employeeId, Integer customerId) {
        PermissionGuard.requireAdmin("Tạo tài khoản người dùng");
        String validUsername = ValidationUtils.requireValidUsername(username);
        String hashedPassword;
        if (PasswordUtils.isHashed(password)) {
            hashedPassword = password.trim();
        } else {
            ValidationUtils.requireStrongPassword(password);
            hashedPassword = PasswordUtils.hashPassword(password);
        }
        String normalizedRole = (role == null || role.isBlank()) ? "STAFF" : role.trim().toUpperCase(Locale.ROOT);
        if (!"ADMIN".equals(normalizedRole) && !"STAFF".equals(normalizedRole) && !"CUSTOMER".equals(normalizedRole)) {
            throw new IllegalArgumentException("Vai trò người dùng không hợp lệ, chỉ chấp nhận Quản lý, Nhân viên hoặc Khách hàng.");
        }

        String duplicateSql = "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(?)";
        String checkEmpSql = "SELECT status FROM employees WHERE id = ?";
        String checkCustSql = "SELECT 1 FROM customers WHERE id = ?";
        String insertSql = "INSERT INTO users (username, password_hash, role, employee_id, customer_id, active) VALUES (?, ?, ?, ?, ?, 1)";
        boolean created;
        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement dupStmt = connection.prepareStatement(duplicateSql)) {
                dupStmt.setString(1, validUsername);
                try (ResultSet rs = dupStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Tên đăng nhập '" + validUsername + "' đã tồn tại.");
                    }
                }
            }
            if (employeeId != null && employeeId > 0) {
                try (PreparedStatement empStmt = connection.prepareStatement(checkEmpSql)) {
                    empStmt.setInt(1, employeeId);
                    try (ResultSet rs = empStmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Nhân viên liên kết không tồn tại.");
                        }
                        String empStatus = rs.getString("status");
                        if (empStatus != null && "Đã nghỉ việc".equalsIgnoreCase(empStatus.trim())) {
                            throw new IllegalStateException("Không thể cấp tài khoản hoạt động cho nhân viên đã nghỉ việc.");
                        }
                    }
                }
            }
            if (customerId != null && customerId > 0) {
                try (PreparedStatement custStmt = connection.prepareStatement(checkCustSql)) {
                    custStmt.setInt(1, customerId);
                    try (ResultSet rs = custStmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Khách hàng liên kết không tồn tại.");
                        }
                    }
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                statement.setString(1, validUsername);
                statement.setString(2, hashedPassword);
                statement.setString(3, normalizedRole);
                if (employeeId != null && employeeId > 0) {
                    statement.setInt(4, employeeId);
                } else {
                    statement.setNull(4, Types.INTEGER);
                }
                if (customerId != null && customerId > 0) {
                    statement.setInt(5, customerId);
                } else {
                    statement.setNull(5, Types.INTEGER);
                }
                created = statement.executeUpdate() > 0;
            }
        } catch (SQLException exception) {
            if (DatabaseConnection.isUniqueConstraintViolation(exception)) {
                throw new IllegalStateException("Tên đăng nhập '" + validUsername + "' đã tồn tại.", exception);
            }
            throw new IllegalStateException("Failed to create user", exception);
        }

        if (created) {
            ActivityLogDao.log("CREATE", "HỆ THỐNG", validUsername,
                    "Tạo tài khoản hệ thống '" + validUsername + "' với quyền " + normalizedRole);
        }
        return created;
    }

    public static boolean create(User user) {
        if (user == null) {
            throw new IllegalArgumentException("Thông tin tài khoản không được rỗng.");
        }
        return create(user.getUsername(), user.getPasswordHash(), user.getRole(), user.getEmployeeId(), user.getCustomerId());
    }

    public static User registerCustomerAccount(String username, String password, String fullName, String phone, String address) {
        String validUsername = ValidationUtils.requireValidUsername(username);
        ValidationUtils.requireStrongPassword(password);
        String validFullName = ValidationUtils.requireNonBlank(fullName, "Họ và tên");
        String validPhone = ValidationUtils.requireValidPhone(phone);
        String validAddress = ValidationUtils.requireNonBlank(address, "Địa chỉ nhận hàng");
        String hashedPassword = PasswordUtils.hashPassword(password);

        String duplicateSql = "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(?)";
        String insertCustomerSql = "INSERT INTO customers (customer_code, full_name, phone, address) VALUES (?, ?, ?, ?)";
        String insertUserSql = "INSERT INTO users (username, password_hash, role, employee_id, customer_id, active) VALUES (?, ?, 'CUSTOMER', NULL, ?, 1)";

        int newUserId;
        int newCustomerId;
        String customerCode;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement dupStmt = connection.prepareStatement(duplicateSql)) {
                    dupStmt.setString(1, validUsername);
                    try (ResultSet rs = dupStmt.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new IllegalStateException("Tên đăng nhập '" + validUsername + "' đã tồn tại.");
                        }
                    }
                }

                customerCode = CustomerDao.generateNextCode(connection);
                try (PreparedStatement custStmt = connection.prepareStatement(insertCustomerSql, Statement.RETURN_GENERATED_KEYS)) {
                    custStmt.setString(1, customerCode);
                    custStmt.setString(2, validFullName);
                    custStmt.setString(3, validPhone);
                    custStmt.setString(4, validAddress);
                    custStmt.executeUpdate();
                    try (ResultSet keys = custStmt.getGeneratedKeys()) {
                        newCustomerId = keys.next() ? keys.getInt(1) : 0;
                    }
                }
                if (newCustomerId <= 0) {
                    throw new IllegalStateException("Không thể khởi tạo hồ sơ khách hàng mới.");
                }

                try (PreparedStatement userStmt = connection.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                    userStmt.setString(1, validUsername);
                    userStmt.setString(2, hashedPassword);
                    userStmt.setInt(3, newCustomerId);
                    userStmt.executeUpdate();
                    try (ResultSet keys = userStmt.getGeneratedKeys()) {
                        newUserId = keys.next() ? keys.getInt(1) : 0;
                    }
                }
                if (newUserId <= 0) {
                    throw new IllegalStateException("Không thể khởi tạo tài khoản khách hàng mới.");
                }

                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                DatabaseConnection.rollbackQuietly(connection);
                if (exception instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                if (exception instanceof SQLException sqlException && DatabaseConnection.isUniqueConstraintViolation(sqlException)) {
                    throw new IllegalStateException("Tên đăng nhập '" + validUsername + "' đã tồn tại.", sqlException);
                }
                throw new IllegalStateException("Failed to register customer account", exception);
            } finally {
                DatabaseConnection.restoreAutoCommitQuietly(connection);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database error during customer registration", exception);
        }

        ActivityLogDao.logAuth(newUserId, validUsername, validFullName, "CUSTOMER", "REGISTER",
                "Khách hàng mới tự đăng ký tài khoản: " + validFullName + " — " + customerCode);
        return new User(newUserId, validUsername, hashedPassword, "CUSTOMER", null, newCustomerId, validFullName, true);
    }

    public static boolean updatePassword(int userId, String newPassword) {
        User activeUser = SessionManager.requireAuthenticated();
        if (!"ADMIN".equalsIgnoreCase(activeUser.getRole()) && activeUser.getId() != userId) {
            throw new IllegalStateException("Bạn không có quyền đổi mật khẩu cho tài khoản khác.");
        }
        String hashed;
        if (PasswordUtils.isHashed(newPassword)) {
            hashed = newPassword.trim();
        } else {
            ValidationUtils.requireStrongPassword(newPassword);
            hashed = PasswordUtils.hashPassword(newPassword);
        }

        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        boolean updated;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, hashed);
            statement.setInt(2, userId);
            updated = statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to update password", exception);
        }

        if (updated) {
            if (activeUser.getId() == userId) {
                activeUser.setPasswordHash(hashed);
            }
            ActivityLogDao.log("UPDATE", "HỆ THỐNG", "USER#" + userId,
                    "Cập nhật mật khẩu mã hóa SHA-256 cho tài khoản ID " + userId);
        }
        return updated;
    }

    public static boolean setActive(int userId, boolean active) {
        User activeUser = SessionManager.requireAuthenticated();
        PermissionGuard.requireAdmin("Cập nhật trạng thái tài khoản");

        String findSql = """
            SELECT u.role, u.active, COALESCE(e.status, '') AS emp_status
            FROM users u
            LEFT JOIN employees e ON u.employee_id = e.id
            WHERE u.id = ?
            """;
        String otherAdminsSql = """
            SELECT COUNT(*) FROM users u
            LEFT JOIN employees e ON u.employee_id = e.id
            WHERE UPPER(u.role) = 'ADMIN'
              AND u.active = 1
              AND u.id <> ?
              AND (u.employee_id IS NULL OR LOWER(TRIM(COALESCE(e.status, ''))) <> 'đã nghỉ việc')
            """;
        String updateSql = "UPDATE users SET active = ? WHERE id = ?";

        boolean updated;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String targetRole = null;
                String empStatus = "";
                try (PreparedStatement findStmt = connection.prepareStatement(findSql)) {
                    findStmt.setInt(1, userId);
                    try (ResultSet rs = findStmt.executeQuery()) {
                        if (!rs.next()) {
                            connection.commit();
                            return false;
                        }
                        targetRole = rs.getString("role");
                        empStatus = rs.getString("emp_status");
                    }
                }

                if (active && empStatus != null && "Đã nghỉ việc".equalsIgnoreCase(empStatus.trim())) {
                    throw new IllegalStateException("Không thể kích hoạt tài khoản của nhân viên đã nghỉ việc.");
                }

                if (!active) {
                    if (activeUser.getId() == userId) {
                        throw new IllegalStateException("Không thể tự vô hiệu hóa chính tài khoản Quản lý đang đăng nhập.");
                    }
                    if ("ADMIN".equalsIgnoreCase(targetRole)) {
                        int otherActiveAdmins = 0;
                        try (PreparedStatement countStmt = connection.prepareStatement(otherAdminsSql)) {
                            countStmt.setInt(1, userId);
                            try (ResultSet rs = countStmt.executeQuery()) {
                                otherActiveAdmins = rs.next() ? rs.getInt(1) : 0;
                            }
                        }
                        if (otherActiveAdmins == 0) {
                            throw new IllegalStateException("Không thể vô hiệu hóa tài khoản Quản lý hoạt động cuối cùng của hệ thống.");
                        }
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    statement.setInt(1, active ? 1 : 0);
                    statement.setInt(2, userId);
                    updated = statement.executeUpdate() > 0;
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                DatabaseConnection.rollbackQuietly(connection);
                if (exception instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new IllegalStateException("Failed to update user active state", exception);
            } finally {
                DatabaseConnection.restoreAutoCommitQuietly(connection);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to update user active state", exception);
        }

        if (updated) {
            ActivityLogDao.log("UPDATE", "HỆ THỐNG", "USER#" + userId,
                    (active ? "Kích hoạt" : "Khóa") + " tài khoản người dùng ID " + userId);
        }
        return updated;
    }

    private static User mapRow(ResultSet rs) throws SQLException {
        int empId = rs.getInt("employee_id");
        Integer nullableEmpId = rs.wasNull() ? null : empId;
        int custId = rs.getInt("customer_id");
        Integer nullableCustId = rs.wasNull() ? null : custId;
        return new User(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("role"),
                nullableEmpId,
                nullableCustId,
                rs.getString("employee_name"),
                rs.getInt("active") == 1
        );
    }
}
