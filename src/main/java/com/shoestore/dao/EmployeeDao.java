package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.model.Employee;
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

public class EmployeeDao {
    public EmployeeDao() {
    }

    public static List<Employee> findAll() {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem danh sách nhân viên");
        }
        String sql = "SELECT id, employee_code, full_name, phone, address, position, status FROM employees ORDER BY id ASC";
        List<Employee> employees = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                employees.add(mapRow(rs));
            }
            return employees;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load employees", exception);
        }
    }

    public static Employee findById(int id) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem chi tiết nhân viên");
        }
        String sql = "SELECT id, employee_code, full_name, phone, address, position, status FROM employees WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to find employee", exception);
        }
    }

    public static List<Employee> search(String keyword) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Tìm kiếm nhân viên");
        }
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String sql = """
            SELECT id, employee_code, full_name, phone, address, position, status
            FROM employees
            WHERE LOWER(employee_code) LIKE ? ESCAPE '\\'
               OR LOWER(full_name) LIKE ? ESCAPE '\\'
               OR LOWER(phone) LIKE ? ESCAPE '\\'
               OR LOWER(position) LIKE ? ESCAPE '\\'
               OR LOWER(address) LIKE ? ESCAPE '\\'
            ORDER BY id ASC
            """;
        String pattern = ValidationUtils.escapeLikePattern(keyword);
        List<Employee> employees = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) {
                statement.setString(i, pattern);
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    employees.add(mapRow(rs));
                }
            }
            return employees;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to search employees", exception);
        }
    }

    public static boolean insert(Employee employee) {
        PermissionGuard.requireAdmin("Thêm nhân viên");
        if (employee == null) {
            throw new IllegalArgumentException("Thông tin nhân viên không hợp lệ.");
        }
        String validName = ValidationUtils.requireNonBlank(employee.getFullName(), "Họ tên nhân viên");
        String validPhone = ValidationUtils.requireValidPhone(employee.getPhone());
        String address = employee.getAddress() != null ? employee.getAddress().trim() : "";
        String position = (employee.getPosition() != null && !employee.getPosition().isBlank())
                ? employee.getPosition().trim()
                : "Nhân viên bán hàng";
        String status = (employee.getStatus() != null && !employee.getStatus().isBlank())
                ? employee.getStatus().trim()
                : "Đang làm việc";

        String duplicateSql = "SELECT COUNT(*) FROM employees WHERE LOWER(employee_code) = LOWER(?)";
        String insertSql = "INSERT INTO employees (employee_code, full_name, phone, address, position, status) VALUES (?, ?, ?, ?, ?, ?)";
        boolean inserted;
        String code = null;
        try (Connection connection = DatabaseConnection.getConnection()) {
            code = (employee.getEmployeeCode() == null || employee.getEmployeeCode().isBlank())
                    ? generateNextCode(connection)
                    : employee.getEmployeeCode().trim();
            try (PreparedStatement dupStmt = connection.prepareStatement(duplicateSql)) {
                dupStmt.setString(1, code);
                try (ResultSet rs = dupStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Mã nhân viên '" + code + "' đã tồn tại.");
                    }
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, code);
                statement.setString(2, validName);
                statement.setString(3, validPhone);
                statement.setString(4, address);
                statement.setString(5, position);
                statement.setString(6, status);
                inserted = statement.executeUpdate() > 0;
                if (inserted) {
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (keys.next()) {
                            employee.setId(keys.getInt(1));
                        }
                    }
                    employee.setEmployeeCode(code);
                }
            }
        } catch (SQLException exception) {
            if (DatabaseConnection.isUniqueConstraintViolation(exception)) {
                throw new IllegalStateException("Mã nhân viên '" + code + "' đã tồn tại.", exception);
            }
            throw new IllegalStateException("Failed to insert employee", exception);
        }
        if (inserted) {
            ActivityLogDao.log("CREATE", "NHÂN VIÊN", code,
                    "Thêm nhân viên mới: " + validName + " - Chức vụ: " + position);
        }
        return inserted;
    }

    public static boolean update(Employee employee) {
        PermissionGuard.requireAdmin("Cập nhật nhân viên");
        if (employee == null || employee.getId() <= 0) {
            throw new IllegalArgumentException("Nhân viên cần cập nhật không hợp lệ.");
        }
        String validCode = ValidationUtils.requireNonBlank(employee.getEmployeeCode(), "Mã nhân viên");
        String validName = ValidationUtils.requireNonBlank(employee.getFullName(), "Họ tên nhân viên");
        String validPhone = ValidationUtils.requireValidPhone(employee.getPhone());
        String address = employee.getAddress() != null ? employee.getAddress().trim() : "";
        String position = (employee.getPosition() != null && !employee.getPosition().isBlank())
                ? employee.getPosition().trim()
                : "Nhân viên bán hàng";
        String status = (employee.getStatus() != null && !employee.getStatus().isBlank())
                ? employee.getStatus().trim()
                : "Đang làm việc";

        User currentUser = SessionManager.getCurrentUser();
        if ("Đã nghỉ việc".equalsIgnoreCase(status)
                && currentUser != null
                && currentUser.getEmployeeId() != null
                && currentUser.getEmployeeId() == employee.getId()) {
            throw new IllegalStateException("Không thể chuyển trạng thái 'Đã nghỉ việc' cho chính tài khoản đang đăng nhập.");
        }

        String duplicateSql = "SELECT COUNT(*) FROM employees WHERE LOWER(employee_code) = LOWER(?) AND id <> ?";
        String linkedActiveAdminSql = """
            SELECT COUNT(*) FROM users
            WHERE employee_id = ? AND UPPER(role) = 'ADMIN' AND active = 1
            """;
        String otherActiveAdminSql = """
            SELECT COUNT(*) FROM users u
            LEFT JOIN employees e ON u.employee_id = e.id
            WHERE UPPER(u.role) = 'ADMIN'
              AND u.active = 1
              AND (u.employee_id IS NULL
                   OR (u.employee_id <> ? AND LOWER(TRIM(COALESCE(e.status, ''))) <> 'đã nghỉ việc'))
            """;
        String updateSql = """
            UPDATE employees
            SET employee_code = ?, full_name = ?, phone = ?, address = ?, position = ?, status = ?
            WHERE id = ?
            """;
        String deactivateUsersSql = "UPDATE users SET active = 0 WHERE employee_id = ?";

        boolean updated;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement dupStmt = connection.prepareStatement(duplicateSql)) {
                    dupStmt.setString(1, validCode);
                    dupStmt.setInt(2, employee.getId());
                    try (ResultSet rs = dupStmt.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new IllegalStateException("Mã nhân viên '" + validCode + "' đã tồn tại.");
                        }
                    }
                }

                if ("Đã nghỉ việc".equalsIgnoreCase(status)) {
                    int linkedAdmins = 0;
                    try (PreparedStatement linkedStmt = connection.prepareStatement(linkedActiveAdminSql)) {
                        linkedStmt.setInt(1, employee.getId());
                        try (ResultSet rs = linkedStmt.executeQuery()) {
                            linkedAdmins = rs.next() ? rs.getInt(1) : 0;
                        }
                    }
                    if (linkedAdmins > 0) {
                        int otherAdmins = 0;
                        try (PreparedStatement otherStmt = connection.prepareStatement(otherActiveAdminSql)) {
                            otherStmt.setInt(1, employee.getId());
                            try (ResultSet rs = otherStmt.executeQuery()) {
                                otherAdmins = rs.next() ? rs.getInt(1) : 0;
                            }
                        }
                        if (otherAdmins == 0) {
                            throw new IllegalStateException(
                                    "Không thể chuyển trạng thái 'Đã nghỉ việc' cho nhân viên gắn với tài khoản Quản lý hoạt động cuối cùng."
                            );
                        }
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    statement.setString(1, validCode);
                    statement.setString(2, validName);
                    statement.setString(3, validPhone);
                    statement.setString(4, address);
                    statement.setString(5, position);
                    statement.setString(6, status);
                    statement.setInt(7, employee.getId());
                    updated = statement.executeUpdate() > 0;
                }

                if (updated && "Đã nghỉ việc".equalsIgnoreCase(status)) {
                    try (PreparedStatement deactivateStmt = connection.prepareStatement(deactivateUsersSql)) {
                        deactivateStmt.setInt(1, employee.getId());
                        deactivateStmt.executeUpdate();
                    }
                }

                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                DatabaseConnection.rollbackQuietly(connection);
                if (exception instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                if (exception instanceof SQLException sqlException && DatabaseConnection.isUniqueConstraintViolation(sqlException)) {
                    throw new IllegalStateException("Mã nhân viên '" + validCode + "' đã tồn tại.", sqlException);
                }
                throw new IllegalStateException("Failed to update employee", exception);
            } finally {
                DatabaseConnection.restoreAutoCommitQuietly(connection);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to update employee", exception);
        }
        if (updated) {
            ActivityLogDao.log("UPDATE", "NHÂN VIÊN", validCode,
                    "Cập nhật nhân viên: " + validName + " - Trạng thái: " + status);
        }
        return updated;
    }

    public static boolean delete(int id) {
        PermissionGuard.requireAdmin("Xóa nhân viên");
        if (id <= 0) {
            return false;
        }
        User currentUser = SessionManager.getCurrentUser();
        if (currentUser != null && currentUser.getEmployeeId() != null && currentUser.getEmployeeId() == id) {
            throw new IllegalStateException("Không thể xóa hồ sơ nhân viên đang đăng nhập hiện tại.");
        }

        String findSql = "SELECT id, employee_code, full_name, phone, address, position, status FROM employees WHERE id = ?";
        String refCountSql = """
            SELECT (SELECT COUNT(*) FROM invoices WHERE employee_id = ?) AS inv_cnt,
                   (SELECT COUNT(*) FROM stock_imports WHERE employee_id = ?) AS imp_cnt,
                   (SELECT COUNT(*) FROM users WHERE employee_id = ?) AS usr_cnt,
                   (SELECT COUNT(*) FROM users WHERE employee_id = ? AND UPPER(role) = 'ADMIN') AS admin_cnt
            """;
        String deleteSql = "DELETE FROM employees WHERE id = ?";

        Employee existing = null;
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
                try (PreparedStatement refStmt = connection.prepareStatement(refCountSql)) {
                    refStmt.setInt(1, id);
                    refStmt.setInt(2, id);
                    refStmt.setInt(3, id);
                    refStmt.setInt(4, id);
                    try (ResultSet rs = refStmt.executeQuery()) {
                        if (rs.next()) {
                            int invCount = rs.getInt("inv_cnt");
                            int impCount = rs.getInt("imp_cnt");
                            int usrCount = rs.getInt("usr_cnt");
                            int adminCount = rs.getInt("admin_cnt");
                            if (adminCount > 0) {
                                throw new IllegalStateException(
                                        "Không thể xóa nhân viên đang gắn với tài khoản Quản lý hệ thống."
                                );
                            }
                            if (invCount > 0 || impCount > 0 || usrCount > 0) {
                                throw new IllegalStateException(
                                        "Không thể xóa nhân viên đã lập hóa đơn/phiếu nhập hoặc có tài khoản liên kết. Vui lòng chuyển trạng thái sang 'Đã nghỉ việc' thay vì xóa."
                                );
                            }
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
                        "Không thể xóa nhân viên đã lập hóa đơn hoặc phiếu nhập. Vui lòng chuyển trạng thái sang 'Đã nghỉ việc' thay vì xóa.",
                        exception
                );
            } finally {
                DatabaseConnection.restoreAutoCommitQuietly(connection);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể xóa nhân viên đã lập hóa đơn hoặc phiếu nhập. Vui lòng chuyển trạng thái sang 'Đã nghỉ việc' thay vì xóa.",
                    exception
            );
        }
        if (deleted) {
            String targetCode = existing != null ? existing.getEmployeeCode() : ("ID#" + id);
            String targetName = existing != null ? existing.getFullName() : ("ID " + id);
            ActivityLogDao.log("DELETE", "NHÂN VIÊN", targetCode, "Xóa hồ sơ nhân viên: " + targetName);
        }
        return deleted;
    }

    public static String generateNextCode() {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return generateNextCode(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to generate employee code", exception);
        }
    }

    private static String generateNextCode(Connection connection) throws SQLException {
        String maxSql = "SELECT COALESCE(MAX(id), 0) + 1 FROM employees";
        String existsSql = "SELECT 1 FROM employees WHERE LOWER(employee_code) = LOWER(?)";
        try (PreparedStatement maxStmt = connection.prepareStatement(maxSql);
             PreparedStatement existsStmt = connection.prepareStatement(existsSql);
             ResultSet rs = maxStmt.executeQuery()) {
            int candidate = rs.next() ? Math.max(1, rs.getInt(1)) : 1;
            while (true) {
                String code = String.format("NV%03d", candidate);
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

    private static Employee mapRow(ResultSet rs) throws SQLException {
        return new Employee(
                rs.getInt("id"),
                rs.getString("employee_code"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getString("address"),
                rs.getString("position"),
                rs.getString("status")
        );
    }
}
