package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.model.Promotion;
import com.shoestore.model.PromotionType;
import com.shoestore.util.PermissionGuard;
import com.shoestore.util.SessionManager;
import com.shoestore.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** CRUD for promotions. Writes require ADMIN; reads are open to every logged-in role (POS and customer portal). */
public final class PromotionDao {
    private static final String BASE_SELECT = """
        SELECT pr.id, pr.name, pr.type, pr.product_id, p.name AS product_name, pr.percent, pr.buy_qty, pr.free_qty,
               pr.min_invoice_total, pr.start_date, pr.end_date, pr.active
        FROM promotions pr
        LEFT JOIN products p ON p.id = pr.product_id
        """;

    private PromotionDao() {
    }

    public static List<Promotion> findAll() {
        requireAdminReader();
        return query(BASE_SELECT + " ORDER BY pr.id DESC", null);
    }

    /** Promotions with active = 1 and start_date &lt;= date &lt;= end_date. Open to any authenticated role (POS + portal). */
    public static List<Promotion> findActive(LocalDate date) {
        requireReader();
        LocalDate day = date == null ? LocalDate.now() : date;
        return query(BASE_SELECT + " WHERE pr.active = 1 AND pr.start_date <= ? AND pr.end_date >= ? ORDER BY pr.id ASC",
                day.toString());
    }

    public static Promotion findById(int id) {
        requireAdminReader();
        String sql = BASE_SELECT + " WHERE pr.id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load promotion", exception);
        }
    }

    /** Inserts and sets the generated id on {@code promotion}. */
    public static boolean insert(Promotion promotion) {
        PermissionGuard.requireAdmin("Thêm khuyến mãi");
        validate(promotion);
        String sql = """
            INSERT INTO promotions (name, type, product_id, percent, buy_qty, free_qty, min_invoice_total, start_date, end_date, active)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection connection = DatabaseConnection.getConnection()) {
            requireProductExists(connection, promotion);
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                bind(statement, promotion);
                if (statement.executeUpdate() == 0) {
                    return false;
                }
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        promotion.setId(keys.getInt(1));
                    }
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to insert promotion", exception);
        }
        ActivityLogDao.log("CREATE", "KHUYẾN MÃI", "KM" + promotion.getId(),
                "Thêm khuyến mãi: " + promotion.getName() + " - " + promotion.describeRule());
        return true;
    }

    public static boolean update(Promotion promotion) {
        PermissionGuard.requireAdmin("Cập nhật khuyến mãi");
        validate(promotion);
        if (promotion.getId() <= 0) {
            throw new IllegalArgumentException("Khuyến mãi cần cập nhật không hợp lệ.");
        }
        String sql = """
            UPDATE promotions
            SET name = ?, type = ?, product_id = ?, percent = ?, buy_qty = ?, free_qty = ?, min_invoice_total = ?,
                start_date = ?, end_date = ?, active = ?
            WHERE id = ?
            """;
        boolean updated;
        try (Connection connection = DatabaseConnection.getConnection()) {
            requireProductExists(connection, promotion);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, promotion);
                statement.setInt(11, promotion.getId());
                updated = statement.executeUpdate() > 0;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to update promotion", exception);
        }
        if (updated) {
            ActivityLogDao.log("UPDATE", "KHUYẾN MÃI", "KM" + promotion.getId(),
                    "Cập nhật khuyến mãi: " + promotion.getName() + " - " + promotion.describeRule());
        }
        return updated;
    }

    public static boolean delete(int id) {
        PermissionGuard.requireAdmin("Xóa khuyến mãi");
        boolean deleted;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM promotions WHERE id = ?")) {
            statement.setInt(1, id);
            deleted = statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to delete promotion", exception);
        }
        if (deleted) {
            ActivityLogDao.log("DELETE", "KHUYẾN MÃI", "KM" + id, "Xóa khuyến mãi ID " + id);
        }
        return deleted;
    }

    public static boolean setActive(int id, boolean active) {
        PermissionGuard.requireAdmin("Bật/tắt khuyến mãi");
        boolean updated;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("UPDATE promotions SET active = ? WHERE id = ?")) {
            statement.setInt(1, active ? 1 : 0);
            statement.setInt(2, id);
            updated = statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to toggle promotion", exception);
        }
        if (updated) {
            ActivityLogDao.log("UPDATE", "KHUYẾN MÃI", "KM" + id, (active ? "Bật" : "Tắt") + " khuyến mãi ID " + id);
        }
        return updated;
    }

    /** Validates type-dependent fields; normalizes unused fields to 0/null. */
    public static void validate(Promotion promotion) {
        if (promotion == null) {
            throw new IllegalArgumentException("Thông tin khuyến mãi không hợp lệ.");
        }
        promotion.setName(ValidationUtils.requireNonBlank(promotion.getName(), "Tên khuyến mãi"));
        PromotionType type = promotion.getType();
        if (type == null) {
            throw new IllegalArgumentException("Vui lòng chọn loại khuyến mãi.");
        }
        if (promotion.getStartDate() == null || promotion.getEndDate() == null) {
            throw new IllegalArgumentException("Vui lòng nhập ngày bắt đầu và ngày kết thúc.");
        }
        if (promotion.getEndDate().isBefore(promotion.getStartDate())) {
            throw new IllegalArgumentException("Ngày kết thúc phải sau hoặc bằng ngày bắt đầu.");
        }
        switch (type) {
            case PRODUCT_PERCENT -> {
                requireProduct(promotion);
                requirePercent(promotion.getPercent());
                promotion.setBuyQty(0);
                promotion.setFreeQty(0);
                promotion.setMinInvoiceTotal(0L);
            }
            case BUY_X_GET_Y -> {
                requireProduct(promotion);
                if (promotion.getBuyQty() <= 0 || promotion.getFreeQty() <= 0) {
                    throw new IllegalArgumentException("Số lượng mua (X) và số lượng tặng (Y) phải lớn hơn 0.");
                }
                promotion.setPercent(0);
                promotion.setMinInvoiceTotal(0L);
            }
            case INVOICE_PERCENT -> {
                requirePercent(promotion.getPercent());
                ValidationUtils.requireNonNegativeAmount(promotion.getMinInvoiceTotal(), "Giá trị hóa đơn tối thiểu");
                promotion.setProductId(null);
                promotion.setBuyQty(0);
                promotion.setFreeQty(0);
            }
        }
    }

    private static void requireProduct(Promotion promotion) {
        if (promotion.getProductId() == null || promotion.getProductId() <= 0) {
            throw new IllegalArgumentException("Vui lòng chọn sản phẩm áp dụng khuyến mãi.");
        }
    }

    private static void requirePercent(int percent) {
        if (percent < 1 || percent > 100) {
            throw new IllegalArgumentException("Phần trăm giảm phải từ 1 đến 100.");
        }
    }

    private static void requireProductExists(Connection connection, Promotion promotion) throws SQLException {
        if (promotion.getProductId() == null) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM products WHERE id = ?")) {
            statement.setInt(1, promotion.getProductId());
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Sản phẩm áp dụng khuyến mãi không tồn tại.");
                }
            }
        }
    }

    private static void requireAdminReader() {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireAdmin("Xem danh sách quản trị khuyến mãi");
        }
    }

    private static void requireReader() {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireAuthenticated();
        }
    }

    private static void bind(PreparedStatement statement, Promotion promotion) throws SQLException {
        statement.setString(1, promotion.getName());
        statement.setString(2, promotion.getType().name());
        if (promotion.getProductId() != null) {
            statement.setInt(3, promotion.getProductId());
        } else {
            statement.setNull(3, Types.INTEGER);
        }
        statement.setInt(4, promotion.getPercent());
        statement.setInt(5, promotion.getBuyQty());
        statement.setInt(6, promotion.getFreeQty());
        statement.setLong(7, promotion.getMinInvoiceTotal());
        statement.setString(8, promotion.getStartDate().toString());
        statement.setString(9, promotion.getEndDate().toString());
        statement.setInt(10, promotion.isActive() ? 1 : 0);
    }

    private static List<Promotion> query(String sql, String dateParam) {
        List<Promotion> list = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (dateParam != null) {
                statement.setString(1, dateParam);
                statement.setString(2, dateParam);
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load promotions", exception);
        }
        return list;
    }

    private static Promotion mapRow(ResultSet rs) throws SQLException {
        int productId = rs.getInt("product_id");
        Integer nullableProductId = rs.wasNull() ? null : productId;
        return new Promotion(
                rs.getInt("id"),
                rs.getString("name"),
                PromotionType.fromCode(rs.getString("type")),
                nullableProductId,
                rs.getString("product_name"),
                rs.getInt("percent"),
                rs.getInt("buy_qty"),
                rs.getInt("free_qty"),
                rs.getLong("min_invoice_total"),
                LocalDate.parse(rs.getString("start_date").trim().substring(0, 10)),
                LocalDate.parse(rs.getString("end_date").trim().substring(0, 10)),
                rs.getInt("active") == 1
        );
    }
}
