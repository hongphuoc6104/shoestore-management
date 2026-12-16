package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.model.ActivityLog;
import com.shoestore.model.ActivityStats;
import com.shoestore.model.User;
import com.shoestore.util.PermissionGuard;
import com.shoestore.util.SessionManager;
import com.shoestore.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ActivityLogDao {
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public ActivityLogDao() {
    }

    public static void log(String actionType, String moduleName, String targetCode, String description) {
        User currentUser = SessionManager.getCurrentUser();
        Integer userId = currentUser != null && currentUser.getId() > 0 ? currentUser.getId() : null;
        String username = currentUser != null && currentUser.getUsername() != null && !currentUser.getUsername().isBlank()
                ? currentUser.getUsername()
                : "system";
        String employeeName = currentUser != null
                ? SessionManager.getCurrentDisplayName()
                : "Hệ thống tự động";
        String role = currentUser != null && currentUser.getRole() != null && !currentUser.getRole().isBlank()
                ? currentUser.getRole()
                : "SYSTEM";
        insertRecord(userId, username, employeeName, role, actionType, moduleName, targetCode, description);
    }

    public static void logAuth(Integer userId, String username, String employeeName, String role, String actionType, String description) {
        String safeUsername = (username != null && !username.isBlank()) ? username.trim() : "unknown";
        String safeEmployeeName = (employeeName != null && !employeeName.isBlank()) ? employeeName.trim() : "Chưa xác định";
        String safeRole = (role != null && !role.isBlank()) ? role.trim() : "GUEST";
        insertRecord(userId, safeUsername, safeEmployeeName, safeRole, actionType, "HỆ THỐNG", safeUsername, description);
    }

    public static List<ActivityLog> findAll() {
        return search(null, null, null, null);
    }

    public static List<ActivityLog> search(String keyword, String actionType, String moduleName, String role) {
        User actor = SessionManager.isLoggedIn() ? SessionManager.requireAuthenticated() : null;
        StringBuilder sql = new StringBuilder("""
            SELECT id, user_id, username, employee_name, role, action_type, module_name, target_code, description, created_at
            FROM activity_logs
            WHERE 1=1
            """);
        List<Object> params = new ArrayList<>();
        if (actor != null && "CUSTOMER".equalsIgnoreCase(actor.getRole())) {
            sql.append(" AND user_id = ?");
            params.add(actor.getId());
        }

        if (isEffectiveFilter(actionType)) {
            sql.append(" AND UPPER(action_type) = UPPER(?)");
            params.add(actionType.trim());
        }
        if (isEffectiveFilter(moduleName)) {
            sql.append(" AND LOWER(module_name) = LOWER(?)");
            params.add(moduleName.trim());
        }
        if (isEffectiveFilter(role)) {
            sql.append(" AND UPPER(role) = UPPER(?)");
            params.add(role.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append("""
                 AND (LOWER(username) LIKE ? ESCAPE '\\'
                   OR LOWER(employee_name) LIKE ? ESCAPE '\\'
                   OR LOWER(target_code) LIKE ? ESCAPE '\\'
                   OR LOWER(description) LIKE ? ESCAPE '\\'
                   OR LOWER(module_name) LIKE ? ESCAPE '\\'
                   OR LOWER(action_type) LIKE ? ESCAPE '\\'
                   OR LOWER(created_at) LIKE ? ESCAPE '\\')
                """);
            String pattern = ValidationUtils.escapeLikePattern(keyword);
            for (int i = 0; i < 7; i++) {
                params.add(pattern);
            }
        }
        sql.append(" ORDER BY created_at DESC, id DESC");

        List<ActivityLog> logs = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapRow(rs));
                }
            }
            return logs;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to query activity logs", exception);
        }
    }

    public static ActivityStats getStats() {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem thống kê nhật ký hoạt động");
        }
        String todayPrefix = LocalDate.now().format(DAY_FMT);
        String sql = """
            SELECT COUNT(*) AS total_actions,
                   COALESCE(SUM(CASE WHEN SUBSTR(created_at, 1, 10) = ? THEN 1 ELSE 0 END), 0) AS today_actions,
                   COALESCE(SUM(CASE WHEN action_type = 'LOGIN' THEN 1 ELSE 0 END), 0) AS login_events,
                   COALESCE(SUM(CASE WHEN action_type IN ('SALE_POS', 'CUSTOMER_ORDER', 'STOCK_IMPORT') THEN 1 ELSE 0 END), 0) AS business_tx
            FROM activity_logs
            """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, todayPrefix);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return new ActivityStats(
                            rs.getInt("total_actions"),
                            rs.getInt("today_actions"),
                            rs.getInt("login_events"),
                            rs.getInt("business_tx")
                    );
                }
            }
            return new ActivityStats(0, 0, 0, 0);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to compute activity stats", exception);
        }
    }

    private static boolean isEffectiveFilter(String filterValue) {
        if (filterValue == null || filterValue.isBlank()) {
            return false;
        }
        String normalized = filterValue.trim().toLowerCase(Locale.ROOT);
        return !normalized.startsWith("tất cả") && !"all".equals(normalized);
    }

    private static void insertRecord(Integer userId, String username, String employeeName, String role,
                                     String actionType, String moduleName, String targetCode, String description) {
        String sql = """
            INSERT INTO activity_logs (user_id, username, employee_name, role, action_type, module_name, target_code, description, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (userId != null && userId > 0) {
                statement.setInt(1, userId);
            } else {
                statement.setNull(1, Types.INTEGER);
            }
            statement.setString(2, safeText(username, 50));
            statement.setString(3, safeText(employeeName, 100));
            statement.setString(4, safeText(role, 20));
            statement.setString(5, safeText(actionType, 30));
            statement.setString(6, safeText(moduleName, 50));
            statement.setString(7, safeText(targetCode, 50));
            statement.setString(8, safeText(description, 500));
            statement.setString(9, LocalDateTime.now().format(DATETIME_FMT));
            statement.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    private static String safeText(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }

    private static ActivityLog mapRow(ResultSet rs) throws SQLException {
        int rawUserId = rs.getInt("user_id");
        Integer nullableUserId = rs.wasNull() ? null : rawUserId;
        return new ActivityLog(
                rs.getInt("id"),
                nullableUserId,
                rs.getString("username"),
                rs.getString("employee_name"),
                rs.getString("role"),
                rs.getString("action_type"),
                rs.getString("module_name"),
                rs.getString("target_code"),
                rs.getString("description"),
                rs.getString("created_at")
        );
    }
}
