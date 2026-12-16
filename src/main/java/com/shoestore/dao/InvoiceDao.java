package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.model.Customer;
import com.shoestore.model.Invoice;
import com.shoestore.model.InvoiceItem;
import com.shoestore.model.Promotion;
import com.shoestore.model.User;
import com.shoestore.service.DiscountService;
import com.shoestore.util.FormatUtils;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class InvoiceDao {
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String BASE_SELECT = """
        SELECT i.id, i.invoice_code, i.customer_id,
               COALESCE(c.full_name, 'Khách lẻ vãng lai') AS customer_name,
               i.employee_id,
               COALESCE(e.full_name, 'Nhân viên') AS employee_name,
               i.created_at, i.total_amount, i.amount_paid, i.change_amount,
               i.subtotal_amount, i.promo_discount, i.tier_discount, i.manual_discount, i.points_discount,
               i.points_used, i.points_earned, i.promotion_note
        FROM invoices i
        LEFT JOIN customers c ON i.customer_id = c.id
        LEFT JOIN employees e ON i.employee_id = e.id
        """;

    public InvoiceDao() {
    }

    public static List<Invoice> findAll() {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Xem danh sách hóa đơn");
        }
        String sql = BASE_SELECT + " ORDER BY i.id DESC";
        List<Invoice> invoices = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                invoices.add(mapInvoice(rs));
            }
            return invoices;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load invoices", exception);
        }
    }

    public static List<Invoice> findByCustomerId(int customerId) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireCustomerOwnOrStaff(customerId);
        }
        String sql = BASE_SELECT + " WHERE i.customer_id = ? ORDER BY i.id DESC";
        List<Invoice> invoices = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    invoices.add(mapInvoice(rs));
                }
            }
            return invoices;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load customer invoices", exception);
        }
    }

    public static List<Invoice> search(String keyword) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireStaffOrAdmin("Tìm kiếm hóa đơn");
        }
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String sql = BASE_SELECT + """
            WHERE LOWER(i.invoice_code) LIKE ? ESCAPE '\\'
               OR LOWER(COALESCE(c.full_name, 'khách lẻ vãng lai')) LIKE ? ESCAPE '\\'
               OR LOWER(COALESCE(e.full_name, '')) LIKE ? ESCAPE '\\'
               OR LOWER(i.created_at) LIKE ? ESCAPE '\\'
            ORDER BY i.id DESC
            """;
        String pattern = ValidationUtils.escapeLikePattern(keyword);
        List<Invoice> invoices = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    invoices.add(mapInvoice(rs));
                }
            }
            return invoices;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to search invoices", exception);
        }
    }

    public static List<InvoiceItem> findItemsByInvoiceId(int invoiceId) {
        User activeUser = SessionManager.isLoggedIn() ? PermissionGuard.requireAuthenticated() : null;
        String ownerSql = "SELECT customer_id FROM invoices WHERE id = ?";
        String sql = """
            SELECT ii.id, ii.invoice_id, ii.product_id,
                   p.product_code, p.name AS product_name, p.size, p.color,
                   ii.quantity, ii.unit_price, ii.subtotal
            FROM invoice_items ii
            JOIN products p ON ii.product_id = p.id
            WHERE ii.invoice_id = ?
            ORDER BY ii.id ASC
            """;
        List<InvoiceItem> items = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (activeUser != null && "CUSTOMER".equalsIgnoreCase(activeUser.getRole())) {
                try (PreparedStatement ownerStmt = connection.prepareStatement(ownerSql)) {
                    ownerStmt.setInt(1, invoiceId);
                    try (ResultSet ownerRs = ownerStmt.executeQuery()) {
                        if (ownerRs.next()) {
                            int rawCust = ownerRs.getInt("customer_id");
                            Integer invoiceCustId = ownerRs.wasNull() ? null : rawCust;
                            if (!Objects.equals(invoiceCustId, activeUser.getCustomerId())) {
                                throw new IllegalStateException("Khách hàng chỉ được phép xem chi tiết đơn hàng của chính mình.");
                            }
                        } else {
                            return items;
                        }
                    }
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, invoiceId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        items.add(new InvoiceItem(
                                rs.getInt("id"),
                                rs.getInt("invoice_id"),
                                rs.getInt("product_id"),
                                rs.getString("product_code"),
                                rs.getString("product_name"),
                                rs.getInt("size"),
                                rs.getString("color"),
                                rs.getInt("quantity"),
                                rs.getLong("unit_price"),
                                rs.getLong("subtotal")
                        ));
                    }
                }
            }
            return items;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load invoice items", exception);
        }
    }

    /** Same as {@link #createInvoice(Invoice, List, long, int)} with no manual discount and no points redeemed. */
    public static int createInvoice(Invoice invoice, List<InvoiceItem> items) {
        return createInvoice(invoice, items, 0L, 0);
    }

    /**
     * Creates an invoice in ONE transaction: stock check, server-side discount calculation
     * (promotions active on the invoice date → membership tier → manual discount → points, see
     * {@link DiscountService}), invoice + items insert, conditional stock deduction and conditional loyalty update
     * ({@code WHERE loyalty_points >= used}). Any failure rolls everything back. The computed breakdown is written
     * back into {@code invoice}.
     *
     * @param manualDiscount extra discount in VND typed by staff (must be 0 for customer-portal orders)
     * @param pointsToUse    points to redeem (customer must own at least that many; walk-in sales cannot redeem)
     * @return generated invoice id
     */
    public static int createInvoice(Invoice invoice, List<InvoiceItem> items, long manualDiscount, int pointsToUse) {
        User activeUser = PermissionGuard.requireAuthenticated();
        if (invoice == null) {
            throw new IllegalArgumentException("Thông tin hóa đơn không hợp lệ.");
        }
        if (manualDiscount < 0) {
            throw new IllegalArgumentException("Số tiền giảm thêm không được âm.");
        }
        if (pointsToUse < 0) {
            throw new IllegalArgumentException("Số điểm đổi không được âm.");
        }
        boolean isCustomerOrder = "CUSTOMER".equalsIgnoreCase(activeUser.getRole());
        if (isCustomerOrder) {
            Integer currentCustomerId = activeUser.getCustomerId();
            if (currentCustomerId == null || !Objects.equals(invoice.getCustomerId(), currentCustomerId)) {
                throw new IllegalStateException("Khách hàng chỉ được phép đặt đơn cho chính tài khoản của mình.");
            }
        } else if (!"ADMIN".equalsIgnoreCase(activeUser.getRole()) && !"STAFF".equalsIgnoreCase(activeUser.getRole())) {
            throw new IllegalStateException("Tài khoản hiện tại không có quyền tạo hóa đơn.");
        }
        if (isCustomerOrder && manualDiscount > 0) {
            throw new IllegalStateException("Khách hàng không được tự áp dụng giảm giá thủ công.");
        }
        boolean hasCustomer = invoice.getCustomerId() != null && invoice.getCustomerId() > 0;
        if (!hasCustomer && pointsToUse > 0) {
            throw new IllegalArgumentException("Khách lẻ không có điểm tích lũy để đổi.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng trống, không thể tạo hóa đơn.");
        }
        ValidationUtils.requireNonNegativeAmount(invoice.getTotalAmount(), "Tổng tiền hóa đơn");
        ValidationUtils.requireNonNegativeAmount(invoice.getAmountPaid(), "Số tiền khách đưa");

        long computedTotal = 0L;
        Map<Integer, Integer> requiredQtyByProduct = new LinkedHashMap<>();
        for (InvoiceItem item : items) {
            if (item == null || item.getProductId() <= 0) {
                throw new IllegalArgumentException("Dòng sản phẩm trong hóa đơn không hợp lệ.");
            }
            ValidationUtils.requirePositiveQuantity(item.getQuantity(), "Số lượng bán");
            ValidationUtils.requirePositiveAmount(item.getUnitPrice(), "Đơn giá bán");

            long lineSubtotal = ValidationUtils.safeMultiply(item.getUnitPrice(), item.getQuantity());
            item.setSubtotal(lineSubtotal);
            computedTotal = ValidationUtils.safeAdd(computedTotal, lineSubtotal);

            int prevQty = requiredQtyByProduct.getOrDefault(item.getProductId(), 0);
            requiredQtyByProduct.put(item.getProductId(), ValidationUtils.safeAddInt(prevQty, item.getQuantity()));
        }

        String createdAt = (invoice.getCreatedAt() == null || invoice.getCreatedAt().isBlank())
                ? LocalDateTime.now().format(DATETIME_FMT)
                : invoice.getCreatedAt().trim();
        LocalDate saleDate = parseSaleDate(createdAt);
        // Promotions are read before the write transaction starts (WAL readers never block the writer).
        List<Promotion> activePromotions = PromotionDao.findActive(saleDate);
        List<DiscountService.CartLine> cartLines = new ArrayList<>();
        for (InvoiceItem item : items) {
            cartLines.add(new DiscountService.CartLine(item.getProductId(), item.getQuantity(), item.getUnitPrice()));
        }
        final long grossTotal = computedTotal;
        DiscountService.DiscountBreakdown breakdown;
        long payable;
        long changeAmount;

        String duplicateCodeSql = "SELECT COUNT(*) FROM invoices WHERE LOWER(invoice_code) = LOWER(?)";
        String checkCustomerSql = "SELECT id, customer_code, full_name, phone, address, loyalty_points, total_spent FROM customers WHERE id = ?";
        String checkStockSql = "SELECT stock_quantity, name, status, selling_price FROM products WHERE id = ?";
        String insertInvoiceSql = """
            INSERT INTO invoices (invoice_code, customer_id, employee_id, created_at, total_amount, amount_paid, change_amount,
                                  subtotal_amount, promo_discount, tier_discount, manual_discount, points_discount,
                                  points_used, points_earned, promotion_note)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        String loyaltySql = """
            UPDATE customers
            SET loyalty_points = loyalty_points - ? + ?, total_spent = total_spent + ?
            WHERE id = ? AND loyalty_points >= ?
            """;
        String insertItemSql = """
            INSERT INTO invoice_items (invoice_id, product_id, quantity, unit_price, subtotal)
            VALUES (?, ?, ?, ?, ?)
            """;
        String deductStockSql = "UPDATE products SET stock_quantity = stock_quantity - ? WHERE id = ? AND stock_quantity >= ?";

        int savedInvoiceId;
        String savedCode = null;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String code = (invoice.getInvoiceCode() == null || invoice.getInvoiceCode().isBlank())
                        ? generateNextCode(connection)
                        : invoice.getInvoiceCode().trim();
                savedCode = code;

                try (PreparedStatement dupStmt = connection.prepareStatement(duplicateCodeSql)) {
                    dupStmt.setString(1, code);
                    try (ResultSet rs = dupStmt.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new IllegalStateException("Mã hóa đơn '" + code + "' đã tồn tại.");
                        }
                    }
                }

                Customer customer = null;
                if (hasCustomer) {
                    try (PreparedStatement custStmt = connection.prepareStatement(checkCustomerSql)) {
                        custStmt.setInt(1, invoice.getCustomerId());
                        try (ResultSet rs = custStmt.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalStateException("Không tìm thấy khách hàng ID " + invoice.getCustomerId() + ".");
                            }
                            customer = new Customer(rs.getInt("id"), rs.getString("customer_code"), rs.getString("full_name"),
                                    rs.getString("phone"), rs.getString("address"));
                            customer.setLoyaltyPoints(rs.getInt("loyalty_points"));
                            customer.setTotalSpent(rs.getLong("total_spent"));
                        }
                    }
                    if (pointsToUse > customer.getLoyaltyPoints()) {
                        throw new IllegalStateException("Điểm tích lũy không đủ: khách hàng chỉ còn "
                                + customer.getLoyaltyPoints() + " điểm.");
                    }
                }

                Map<Integer, Long> dbSellingPrices = new LinkedHashMap<>();
                try (PreparedStatement stockStmt = connection.prepareStatement(checkStockSql)) {
                    for (Map.Entry<Integer, Integer> entry : requiredQtyByProduct.entrySet()) {
                        stockStmt.setInt(1, entry.getKey());
                        try (ResultSet rs = stockStmt.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalStateException("Không tìm thấy sản phẩm ID " + entry.getKey());
                            }
                            int available = rs.getInt("stock_quantity");
                            String productName = rs.getString("name");
                            String status = rs.getString("status");
                            long dbSellingPrice = rs.getLong("selling_price");
                            if (status != null && "Ngừng kinh doanh".equalsIgnoreCase(status.trim())) {
                                throw new IllegalStateException("Sản phẩm '" + productName + "' đã ngừng kinh doanh.");
                            }
                            if (available < entry.getValue()) {
                                throw new IllegalStateException(
                                        "Sản phẩm '" + productName + "' chỉ còn " + available + " đôi trong kho."
                                );
                            }
                            dbSellingPrices.put(entry.getKey(), dbSellingPrice);
                        }
                    }
                }

                if (isCustomerOrder) {
                    for (InvoiceItem item : items) {
                        Long expectedPrice = dbSellingPrices.get(item.getProductId());
                        if (expectedPrice == null || item.getUnitPrice() != expectedPrice) {
                            throw new IllegalArgumentException("Đơn giá sản phẩm không khớp với giá niêm yết hiện tại.");
                        }
                    }
                }

                breakdown = DiscountService.quote(cartLines, activePromotions, saleDate, customer, manualDiscount, pointsToUse);
                payable = breakdown.payable();
                if (invoice.getAmountPaid() < payable) {
                    throw new IllegalArgumentException(
                            "Số tiền khách đưa " + FormatUtils.formatCurrency(invoice.getAmountPaid())
                                    + " nhỏ hơn số tiền phải trả " + FormatUtils.formatCurrency(payable) + ".");
                }
                changeAmount = ValidationUtils.safeSubtract(invoice.getAmountPaid(), payable);

                int employeeId = resolveEmployeeIdForInvoice(connection, invoice.getEmployeeId(), activeUser, isCustomerOrder);
                invoice.setEmployeeId(employeeId);

                int invoiceId;
                try (PreparedStatement invStmt = connection.prepareStatement(insertInvoiceSql, Statement.RETURN_GENERATED_KEYS)) {
                    invStmt.setString(1, code);
                    if (invoice.getCustomerId() != null && invoice.getCustomerId() > 0) {
                        invStmt.setInt(2, invoice.getCustomerId());
                    } else {
                        invStmt.setNull(2, Types.INTEGER);
                    }
                    invStmt.setInt(3, employeeId);
                    invStmt.setString(4, createdAt);
                    invStmt.setLong(5, payable);
                    invStmt.setLong(6, invoice.getAmountPaid());
                    invStmt.setLong(7, changeAmount);
                    invStmt.setLong(8, grossTotal);
                    invStmt.setLong(9, breakdown.promoDiscount());
                    invStmt.setLong(10, breakdown.tierDiscount());
                    invStmt.setLong(11, breakdown.manualDiscount());
                    invStmt.setLong(12, breakdown.pointsDiscount());
                    invStmt.setInt(13, breakdown.pointsUsed());
                    invStmt.setInt(14, breakdown.pointsEarned());
                    invStmt.setString(15, breakdown.promotionNote());
                    invStmt.executeUpdate();
                    try (ResultSet keys = invStmt.getGeneratedKeys()) {
                        invoiceId = keys.next() ? keys.getInt(1) : 0;
                    }
                }
                if (invoiceId <= 0) {
                    throw new IllegalStateException("Không thể tạo mã định danh hóa đơn mới.");
                }

                invoice.setId(invoiceId);
                invoice.setInvoiceCode(code);
                invoice.setCreatedAt(createdAt);
                invoice.setTotalAmount(payable);
                invoice.setChangeAmount(changeAmount);
                applyBreakdown(invoice, breakdown);

                try (PreparedStatement itemStmt = connection.prepareStatement(insertItemSql);
                     PreparedStatement deductStmt = connection.prepareStatement(deductStockSql)) {
                    for (InvoiceItem item : items) {
                        itemStmt.setInt(1, invoiceId);
                        itemStmt.setInt(2, item.getProductId());
                        itemStmt.setInt(3, item.getQuantity());
                        itemStmt.setLong(4, item.getUnitPrice());
                        itemStmt.setLong(5, item.getSubtotal());
                        itemStmt.executeUpdate();

                        deductStmt.setInt(1, item.getQuantity());
                        deductStmt.setInt(2, item.getProductId());
                        deductStmt.setInt(3, item.getQuantity());
                        if (deductStmt.executeUpdate() == 0) {
                            throw new IllegalStateException("Tồn kho không đủ để hoàn tất thanh toán sản phẩm ID " + item.getProductId());
                        }
                    }
                }

                if (customer != null) {
                    try (PreparedStatement loyaltyStmt = connection.prepareStatement(loyaltySql)) {
                        loyaltyStmt.setInt(1, breakdown.pointsUsed());
                        loyaltyStmt.setInt(2, breakdown.pointsEarned());
                        loyaltyStmt.setLong(3, payable);
                        loyaltyStmt.setInt(4, customer.getId());
                        loyaltyStmt.setInt(5, breakdown.pointsUsed());
                        if (loyaltyStmt.executeUpdate() == 0) {
                            throw new IllegalStateException("Điểm tích lũy không đủ để hoàn tất thanh toán.");
                        }
                    }
                }

                connection.commit();
                savedInvoiceId = invoiceId;
            } catch (SQLException | RuntimeException exception) {
                DatabaseConnection.rollbackQuietly(connection);
                if (exception instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                if (exception instanceof SQLException sqlException && DatabaseConnection.isUniqueConstraintViolation(sqlException)) {
                    throw new IllegalStateException("Mã hóa đơn '" + savedCode + "' đã tồn tại.", sqlException);
                }
                throw new IllegalStateException("Failed to create invoice transaction", exception);
            } finally {
                DatabaseConnection.restoreAutoCommitQuietly(connection);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database error during invoice transaction", exception);
        }
        String discountText = breakdown.totalDiscount() > 0
                ? " (giảm " + FormatUtils.formatCurrency(breakdown.totalDiscount()) + ")"
                : "";
        if (isCustomerOrder) {
            ActivityLogDao.log("CUSTOMER_ORDER", "ĐƠN HÀNG KHÁCH", savedCode,
                    "Khách hàng đặt đơn " + savedCode + " — " + items.size() + " mặt hàng - Tổng thanh toán: " + FormatUtils.formatCurrency(payable) + discountText);
        } else {
            ActivityLogDao.log("SALE_POS", "HÓA ĐƠN POS", savedCode,
                    "Thanh toán hóa đơn " + savedCode + " — " + items.size() + " mặt hàng - Tổng thu: " + FormatUtils.formatCurrency(payable) + discountText);
        }
        return savedInvoiceId;
    }

    private static int resolveEmployeeIdForInvoice(Connection connection, int requestedEmpId, User activeUser, boolean isCustomerOrder) throws SQLException {
        int candidate = requestedEmpId;
        if (!isCustomerOrder && "STAFF".equalsIgnoreCase(activeUser.getRole()) && activeUser.getEmployeeId() != null) {
            candidate = activeUser.getEmployeeId();
        } else if (candidate <= 0 && !isCustomerOrder && activeUser.getEmployeeId() != null) {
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
            if (!isCustomerOrder) {
                throw new IllegalStateException("Nhân viên lập hóa đơn ID " + candidate + " không tồn tại hoặc đã nghỉ việc.");
            }
        }
        String fallbackSql = "SELECT id FROM employees WHERE LOWER(TRIM(COALESCE(status, ''))) <> 'đã nghỉ việc' ORDER BY id ASC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(fallbackSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new IllegalStateException("Hệ thống chưa có nhân viên đang làm việc để ghi nhận hóa đơn.");
    }

    public static String generateNextCode() {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return generateNextCode(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to generate invoice code", exception);
        }
    }

    private static String generateNextCode(Connection connection) throws SQLException {
        String maxSql = "SELECT COALESCE(MAX(id), 0) + 1 FROM invoices";
        String existsSql = "SELECT 1 FROM invoices WHERE LOWER(invoice_code) = LOWER(?)";
        try (PreparedStatement maxStmt = connection.prepareStatement(maxSql);
             PreparedStatement existsStmt = connection.prepareStatement(existsSql);
             ResultSet rs = maxStmt.executeQuery()) {
            int candidate = rs.next() ? Math.max(1, rs.getInt(1)) : 1;
            while (true) {
                String code = String.format("HD%03d", candidate);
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

    private static void applyBreakdown(Invoice invoice, DiscountService.DiscountBreakdown breakdown) {
        invoice.setSubtotalAmount(breakdown.subtotal());
        invoice.setPromoDiscount(breakdown.promoDiscount());
        invoice.setTierDiscount(breakdown.tierDiscount());
        invoice.setManualDiscount(breakdown.manualDiscount());
        invoice.setPointsDiscount(breakdown.pointsDiscount());
        invoice.setPointsUsed(breakdown.pointsUsed());
        invoice.setPointsEarned(breakdown.pointsEarned());
        invoice.setPromotionNote(breakdown.promotionNote());
    }

    private static LocalDate parseSaleDate(String createdAt) {
        try {
            return LocalDate.parse(createdAt.substring(0, 10));
        } catch (RuntimeException exception) {
            return LocalDate.now();
        }
    }

    private static Invoice mapInvoice(ResultSet rs) throws SQLException {
        int custId = rs.getInt("customer_id");
        Integer nullableCustomerId = rs.wasNull() ? null : custId;
        Invoice invoice = new Invoice(
                rs.getInt("id"),
                rs.getString("invoice_code"),
                nullableCustomerId,
                rs.getString("customer_name"),
                rs.getInt("employee_id"),
                rs.getString("employee_name"),
                rs.getString("created_at"),
                rs.getLong("total_amount"),
                rs.getLong("amount_paid"),
                rs.getLong("change_amount")
        );
        long subtotal = rs.getLong("subtotal_amount");
        invoice.setSubtotalAmount(subtotal > 0 ? subtotal : invoice.getTotalAmount());
        invoice.setPromoDiscount(rs.getLong("promo_discount"));
        invoice.setTierDiscount(rs.getLong("tier_discount"));
        invoice.setManualDiscount(rs.getLong("manual_discount"));
        invoice.setPointsDiscount(rs.getLong("points_discount"));
        invoice.setPointsUsed(rs.getInt("points_used"));
        invoice.setPointsEarned(rs.getInt("points_earned"));
        invoice.setPromotionNote(rs.getString("promotion_note"));
        return invoice;
    }
}
