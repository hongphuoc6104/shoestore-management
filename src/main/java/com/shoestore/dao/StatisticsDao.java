package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.model.RevenuePoint;
import com.shoestore.model.RevenueSummary;
import com.shoestore.util.PermissionGuard;
import com.shoestore.util.SessionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StatisticsDao {
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    public StatisticsDao() {
    }

    public static RevenueSummary getRevenueSummary() {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem thống kê doanh thu");
        }
        int totalInvoices = 0;
        long totalRevenue = 0L;
        long todayRevenue = 0L;
        long monthRevenue = 0L;

        LocalDate today = LocalDate.now();
        String todayPrefix = today.format(DAY_FMT);
        String monthPrefix = today.format(MONTH_FMT);

        String totalsSql = "SELECT COUNT(*) AS cnt, COALESCE(SUM(total_amount), 0) AS rev FROM invoices";
        String prefixSql = "SELECT COALESCE(SUM(total_amount), 0) FROM invoices WHERE SUBSTR(created_at, 1, ?) = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = connection.prepareStatement(totalsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalInvoices = rs.getInt("cnt");
                    totalRevenue = rs.getLong("rev");
                }
            }
            try (PreparedStatement ps = connection.prepareStatement(prefixSql)) {
                ps.setInt(1, 10);
                ps.setString(2, todayPrefix);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        todayRevenue = rs.getLong(1);
                    }
                }
                ps.setInt(1, 7);
                ps.setString(2, monthPrefix);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        monthRevenue = rs.getLong(1);
                    }
                }
            }
            List<RevenuePoint> dailyPoints = getDailyRevenue(connection, 7);
            List<RevenuePoint> monthlyPoints = getMonthlyRevenue(connection, 6);
            return new RevenueSummary(totalInvoices, totalRevenue, todayRevenue, monthRevenue, dailyPoints, monthlyPoints);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to compute revenue summary", exception);
        }
    }

    public static List<RevenuePoint> getDailyRevenue(int limit) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem thống kê doanh thu ngày");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            return getDailyRevenue(connection, limit);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to query daily revenue", exception);
        }
    }

    private static List<RevenuePoint> getDailyRevenue(Connection connection, int limit) throws SQLException {
        String sql = """
            SELECT SUBSTR(created_at, 1, 10) AS day_label,
                   COUNT(*) AS invoice_count,
                   COALESCE(SUM(total_amount), 0) AS revenue
            FROM invoices
            GROUP BY SUBSTR(created_at, 1, 10)
            ORDER BY day_label DESC
            LIMIT ?
            """;
        List<RevenuePoint> points = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, Math.max(1, limit));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    points.add(new RevenuePoint(
                            rs.getString("day_label"),
                            rs.getInt("invoice_count"),
                            rs.getLong("revenue")
                    ));
                }
            }
        }
        Collections.reverse(points);
        return points;
    }

    public static List<RevenuePoint> getMonthlyRevenue(int limit) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem thống kê doanh thu tháng");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            return getMonthlyRevenue(connection, limit);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to query monthly revenue", exception);
        }
    }

    private static List<RevenuePoint> getMonthlyRevenue(Connection connection, int limit) throws SQLException {
        String sql = """
            SELECT SUBSTR(created_at, 1, 7) AS month_label,
                   COUNT(*) AS invoice_count,
                   COALESCE(SUM(total_amount), 0) AS revenue
            FROM invoices
            GROUP BY SUBSTR(created_at, 1, 7)
            ORDER BY month_label DESC
            LIMIT ?
            """;
        List<RevenuePoint> points = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, Math.max(1, limit));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    points.add(new RevenuePoint(
                            rs.getString("month_label"),
                            rs.getInt("invoice_count"),
                            rs.getLong("revenue")
                    ));
                }
            }
        }
        Collections.reverse(points);
        return points;
    }
}
