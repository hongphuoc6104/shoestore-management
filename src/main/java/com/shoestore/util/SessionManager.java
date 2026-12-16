package com.shoestore.util;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.dao.ActivityLogDao;
import com.shoestore.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class SessionManager {
    private static volatile User currentUser;

    private SessionManager() {
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static boolean isAdmin() {
        User user = currentUser;
        return user != null && "ADMIN".equalsIgnoreCase(user.getRole());
    }

    public static boolean isStaff() {
        User user = currentUser;
        return user != null && "STAFF".equalsIgnoreCase(user.getRole());
    }

    public static boolean isCustomer() {
        User user = currentUser;
        return user != null && "CUSTOMER".equalsIgnoreCase(user.getRole());
    }

    public static Integer getCurrentCustomerId() {
        User user = currentUser;
        if (user != null && user.getCustomerId() != null) {
            return user.getCustomerId();
        }
        return null;
    }

    public static int getCurrentEmployeeId() {
        User user = currentUser;
        if (user != null && user.getEmployeeId() != null && user.getEmployeeId() > 0) {
            return user.getEmployeeId();
        }
        return 1;
    }

    public static String getCurrentDisplayName() {
        User user = currentUser;
        if (user == null) {
            return "Chưa đăng nhập";
        }
        if (user.getEmployeeName() != null && !user.getEmployeeName().isBlank()) {
            return user.getEmployeeName();
        }
        return user.getUsername();
    }

    public static String getRoleDisplayName(String role) {
        if ("ADMIN".equalsIgnoreCase(role)) {
            return "Quản lý";
        }
        if ("CUSTOMER".equalsIgnoreCase(role)) {
            return "Khách hàng";
        }
        return "Nhân viên";
    }

    public static String getCurrentRoleDisplay() {
        if (isAdmin()) {
            return "Quản lý";
        }
        if (isCustomer()) {
            return "Khách hàng";
        }
        return "Nhân viên";
    }

    public static User requireAuthenticated() {
        User sessionUser = currentUser;
        if (sessionUser == null || sessionUser.getId() <= 0) {
            currentUser = null;
            throw new IllegalStateException("Vui lòng đăng nhập để thực hiện thao tác này.");
        }
        return refreshAndValidateSession(sessionUser);
    }

    public static boolean isSessionValid() {
        if (currentUser == null) {
            return false;
        }
        try {
            requireAuthenticated();
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private static User refreshAndValidateSession(User sessionUser) {
        String sql = """
            SELECT u.id, u.username, u.password_hash, u.role, u.employee_id, u.customer_id,
                   COALESCE(e.full_name, c.full_name, u.username) AS employee_name,
                   u.active,
                   COALESCE(e.status, 'Đang làm việc') AS employee_status
            FROM users u
            LEFT JOIN employees e ON u.employee_id = e.id
            LEFT JOIN customers c ON u.customer_id = c.id
            WHERE u.id = ?
            """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, sessionUser.getId());
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    currentUser = null;
                    throw new IllegalStateException("Phiên đăng nhập không còn hợp lệ hoặc tài khoản không tồn tại.");
                }
                boolean active = rs.getInt("active") == 1;
                int rawEmpId = rs.getInt("employee_id");
                Integer nullableEmpId = rs.wasNull() ? null : rawEmpId;
                int rawCustId = rs.getInt("customer_id");
                Integer nullableCustId = rs.wasNull() ? null : rawCustId;
                String employeeStatus = rs.getString("employee_status");
                if (!active) {
                    currentUser = null;
                    throw new IllegalStateException("Tài khoản đã bị vô hiệu hóa, phiên làm việc đã kết thúc.");
                }
                if (nullableEmpId != null && employeeStatus != null
                        && "Đã nghỉ việc".equalsIgnoreCase(employeeStatus.trim())) {
                    currentUser = null;
                    throw new IllegalStateException("Nhân viên đã nghỉ việc, phiên làm việc đã bị khóa.");
                }
                sessionUser.setUsername(rs.getString("username"));
                sessionUser.setPasswordHash(rs.getString("password_hash"));
                sessionUser.setRole(rs.getString("role"));
                sessionUser.setEmployeeId(nullableEmpId);
                sessionUser.setCustomerId(nullableCustId);
                sessionUser.setEmployeeName(rs.getString("employee_name"));
                sessionUser.setActive(true);
                return sessionUser;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể xác thực trạng thái phiên đăng nhập.", exception);
        }
    }

    public static void logout() {
        User exitingUser = currentUser;
        if (exitingUser != null) {
            currentUser = null;
            ActivityLogDao.logAuth(
                    exitingUser.getId(),
                    exitingUser.getUsername(),
                    exitingUser.getEmployeeName(),
                    exitingUser.getRole(),
                    "LOGOUT",
                    "Đăng xuất khỏi phiên làm việc hệ thống"
            );
        }
    }
}
