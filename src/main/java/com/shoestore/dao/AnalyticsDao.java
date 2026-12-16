package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.util.PermissionGuard;
import com.shoestore.util.SessionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Read-only queries feeding Apriori (cross-sell) and restock suggestions. */
public final class AnalyticsDao {
    private AnalyticsDao() {
    }

    /**
     * One set of distinct product ids per invoice created between {@code from} and {@code to} (inclusive dates),
     * ordered by invoice id. Includes POS and customer-portal orders. ADMIN only when a session is active.
     */
    public static List<Set<Integer>> transactions(LocalDate from, LocalDate to) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireAdmin("Xem dữ liệu phân tích giỏ hàng");
        }
        return queryTransactions(from, to);
    }

    /**
     * Transaction sets for the POS cross-sell widget (STAFF or ADMIN). Does not expose arbitrary historical windows
     * to customer accounts while keeping {@link #transactions(LocalDate, LocalDate)} restricted to ADMIN.
     */
    public static List<Set<Integer>> transactionsForPos(LocalDate from, LocalDate to) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem gợi ý mua kèm tại quầy");
        }
        return queryTransactions(from, to);
    }

    private static List<Set<Integer>> queryTransactions(LocalDate from, LocalDate to) {
        requireRange(from, to);
        String sql = """
            SELECT ii.invoice_id, ii.product_id
            FROM invoice_items ii
            JOIN invoices i ON i.id = ii.invoice_id
            WHERE SUBSTR(i.created_at, 1, 10) BETWEEN ? AND ?
            ORDER BY ii.invoice_id ASC, ii.product_id ASC
            """;
        Map<Integer, Set<Integer>> byInvoice = new LinkedHashMap<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, from.toString());
            statement.setString(2, to.toString());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    byInvoice.computeIfAbsent(rs.getInt(1), k -> new LinkedHashSet<>()).add(rs.getInt(2));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load sales transactions", exception);
        }
        return new ArrayList<>(byInvoice.values());
    }

    /**
     * Quantity sold per product id during the {@code days} days ending at {@code asOf} (inclusive).
     * Products without sales are absent from the map. ADMIN only when a session is active.
     */
    public static Map<Integer, Integer> soldQuantities(int days, LocalDate asOf) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireAdmin("Xem thống kê tốc độ bán");
        }
        if (days <= 0) {
            throw new IllegalArgumentException("Số ngày thống kê phải lớn hơn 0.");
        }
        LocalDate to = asOf == null ? LocalDate.now() : asOf;
        LocalDate from = to.minusDays(days - 1L);
        String sql = """
            SELECT ii.product_id, SUM(ii.quantity)
            FROM invoice_items ii
            JOIN invoices i ON i.id = ii.invoice_id
            WHERE SUBSTR(i.created_at, 1, 10) BETWEEN ? AND ?
            GROUP BY ii.product_id
            ORDER BY ii.product_id
            """;
        Map<Integer, Integer> result = new LinkedHashMap<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, from.toString());
            statement.setString(2, to.toString());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getInt(1), rs.getInt(2));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load sold quantities", exception);
        }
        return result;
    }

    private static void requireRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Vui lòng chọn khoảng thời gian phân tích.");
        }
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("Ngày kết thúc phải sau hoặc bằng ngày bắt đầu.");
        }
    }
}
