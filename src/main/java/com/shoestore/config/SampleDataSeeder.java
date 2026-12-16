package com.shoestore.config;

import com.shoestore.util.FormatUtils;
import com.shoestore.util.PasswordUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Dữ liệu mẫu cho CSDL rỗng. Được {@link DatabaseInitializer} gọi một lần khi bảng users chưa có dòng nào.
 *
 * <p>Dữ liệu có tính tất định: dùng {@link Random} với hạt giống cố định {@link #RANDOM_SEED}, mọi ngày tháng tính
 * tương đối so với ngày chạy nên cửa sổ 90 ngày gần nhất luôn có giao dịch. Lịch sử hóa đơn được mô phỏng theo thứ tự
 * thời gian, áp dụng đúng quy tắc của DiscountService (khuyến mãi → hạng thành viên → giảm tay → đổi điểm), nên
 * cột loyalty_points/total_spent của khách hàng khớp với tổng các hóa đơn đã nạp.</p>
 *
 * <p>Các mẫu mua kèm có chủ đích (giày chạy bộ → tất/lót giày, sneaker → dung dịch vệ sinh, giày da → xi...) giúp
 * Apriori (support 5%, confidence 30%) tìm ra khoảng 10–20 luật.</p>
 */
public final class SampleDataSeeder {
    /** Hạt giống cố định để mỗi lần nạp cho cùng một bộ dữ liệu (so với ngày chạy). */
    public static final long RANDOM_SEED = 20261884L;
    /** Số ngày lịch sử bán hàng được mô phỏng. */
    public static final int HISTORY_DAYS = 90;

    static final long POINT_VALUE_VND = 100L;
    static final long VND_PER_POINT = 10_000L;
    static final long SILVER_MIN_SPENT = 5_000_000L;
    static final long GOLD_MIN_SPENT = 15_000_000L;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String ACTIVE = "Đang kinh doanh";

    private SampleDataSeeder() {
    }

    // ------------------------------------------------------------------ dữ liệu danh mục cố định

    record Emp(String code, String name, String phone, String address, String position, String status) {
    }

    record Cust(String code, String name, String phone, String address) {
    }

    record Cat(String code, String name, String brand, String description) {
    }

    /** id = vị trí trong danh sách + 1. */
    record Prod(String code, String name, int categoryId, String brand, int size, String color,
                long importPrice, long sellingPrice, int stock, int reorderLevel, String imagePath) {
    }

    record Promo(String name, String type, Integer productId, int percent, int buyQty, int freeQty,
                 long minInvoiceTotal, LocalDate start, LocalDate end, boolean active) {
        boolean activeOn(LocalDate day) {
            return active && !day.isBefore(start) && !day.isAfter(end);
        }
    }

    record Line(int productId, int quantity, long unitPrice) {
        long subtotal() {
            return unitPrice * quantity;
        }
    }

    /** Hóa đơn đã tính đủ các cột giảm giá theo quy tắc DiscountService. */
    record Inv(String code, Integer customerId, int employeeId, LocalDateTime createdAt, boolean portalOrder,
               List<Line> lines, long subtotal, long promoDiscount, long tierDiscount, long manualDiscount,
               int pointsUsed, long pointsDiscount, long payable, int pointsEarned, long amountPaid, String note) {
    }

    record ImportItem(int productId, int quantity, long importPrice) {
    }

    record Imp(String code, int employeeId, String supplier, LocalDateTime createdAt, List<ImportItem> items) {
        long totalCost() {
            long sum = 0;
            for (ImportItem it : items) {
                sum += it.importPrice() * it.quantity();
            }
            return sum;
        }
    }

    record Log(Integer userId, String username, String fullName, String role, String action, String module,
               String target, String description, LocalDateTime createdAt) {
    }

    record User(String username, String role, Integer employeeId, Integer customerId) {
    }

    /** Toàn bộ dữ liệu mẫu tính sẵn trong bộ nhớ (dùng cho seed và cho việc kiểm tra/xuất SQL). */
    record Plan(List<Emp> employees, List<Cust> customers, List<User> users, List<Cat> categories,
                List<Prod> products, List<Promo> promotions, List<Imp> imports, List<Inv> invoices,
                long[] customerPoints, long[] customerSpent, List<Log> logs) {
    }

    static final List<Emp> EMPLOYEES = List.of(
            new Emp("NV001", "Trần Minh Quân", "0902345678", "Quận 1, TP. Hồ Chí Minh", "Quản lý cửa hàng", "Đang làm việc"),
            new Emp("NV002", "Trần Thị Mai Anh", "0912345678", "Quận Bình Thạnh, TP. Hồ Chí Minh", "Nhân viên thu ngân", "Đang làm việc"),
            new Emp("NV003", "Lê Hoàng Nam", "0987654321", "Quận Tân Bình, TP. Hồ Chí Minh", "Nhân viên bán hàng", "Đang làm việc"),
            new Emp("NV004", "Phạm Gia Huy", "0933445566", "Quận Phú Nhuận, TP. Hồ Chí Minh", "Nhân viên kho", "Đang làm việc"),
            new Emp("NV005", "Đặng Ngọc Ánh", "0977889900", "Quận 3, TP. Hồ Chí Minh", "Nhân viên bán hàng", "Tạm nghỉ"));

    static final List<Cust> CUSTOMERS = List.of(
            new Cust("KH001", "Võ Minh Khoa", "0901234567", "12 Nguyễn Trãi, Quận 5, TP.HCM"),
            new Cust("KH002", "Nguyễn Văn An", "0912345678", "Quận Cầu Giấy, Hà Nội"),
            new Cust("KH003", "Lê Thị Hương Giang", "0919223344", "45 Lê Văn Sỹ, Quận 3, TP.HCM"),
            new Cust("KH004", "Trần Quốc Bảo", "0938334455", "88 Phan Xích Long, Phú Nhuận, TP.HCM"),
            new Cust("KH005", "Phạm Thanh Thảo", "0972445566", "210 Cộng Hòa, Tân Bình, TP.HCM"),
            new Cust("KH006", "Hoàng Đức Anh", "0965556677", "15 Điện Biên Phủ, Bình Thạnh, TP.HCM"),
            new Cust("KH007", "Đỗ Thị Thu Trang", "0934112233", "27 Hai Bà Trưng, Quận 1, TP.HCM"),
            new Cust("KH008", "Bùi Văn Long", "0908776655", "301 Lý Thường Kiệt, Quận 10, TP.HCM"),
            new Cust("KH009", "Ngô Thị Kim Ngân", "0945667788", "9 Trần Hưng Đạo, Ninh Kiều, Cần Thơ"),
            new Cust("KH010", "Huỳnh Tấn Phát", "0923445566", "56 Quang Trung, Gò Vấp, TP.HCM"),
            new Cust("KH011", "Vũ Ngọc Mai", "0981223344", "120 Võ Văn Ngân, Thủ Đức, TP.HCM"),
            new Cust("KH012", "Phan Quốc Việt", "0967889900", "8 Nguyễn Văn Cừ, Ninh Kiều, Cần Thơ"),
            new Cust("KH013", "Trương Mỹ Linh", "0918990011", "73 Pasteur, Quận 3, TP.HCM"),
            new Cust("KH014", "Lý Gia Hân", "0909112244", "14 Lê Lợi, Quận 1, TP.HCM"));

    /** Số hóa đơn thành viên của từng khách (theo id 1..14) trong 90 ngày; quyết định phân bố hạng Đồng/Bạc/Vàng. */
    private static final int[] MEMBER_INVOICES = {4, 4, 11, 9, 6, 3, 5, 2, 3, 1, 2, 1, 1, 0};
    /** Đơn đặt qua cổng khách hàng của KH002 (tài khoản khachhang) trong tổng số MEMBER_INVOICES[1]. */
    private static final int PORTAL_ORDERS_KH002 = 3;

    static final List<User> USERS = List.of(
            new User("admin", "ADMIN", 1, null),
            new User("staff", "STAFF", 2, null),
            new User("nam.le", "STAFF", 3, null),
            new User("khachhang", "CUSTOMER", null, 2));

    static final List<Cat> CATEGORIES = List.of(
            new Cat("DM001", "Giày Sneaker Thời Trang", "Nike / Converse / Vans / Onitsuka", "Giày thể thao năng động phối đồ dạo phố và đi học"),
            new Cat("DM002", "Giày Chạy Bộ & Thể Thao", "Biti's / Adidas / Asics", "Giày đế êm, thoáng khí chuyên dụng cho chạy bộ và tập luyện"),
            new Cat("DM003", "Giày Da Công Sở", "Pierre Cardin / Clarks", "Giày tây da bò và da lộn lịch lãm dành cho văn phòng và sự kiện"),
            new Cat("DM004", "Giày Boot Cổ Cao", "Timberland / Dr. Martens", "Giày boot cổ lửng và cổ cao cá tính, chống trượt"),
            new Cat("DM005", "Sandal & Dép Thời Trang", "Biti's / Crocs", "Sandal quai hậu và dép đế cao su nhẹ, bền bỉ mùa hè"),
            new Cat("DM006", "Phụ Kiện Giày", "Nike / Vans / Jason Markk / Crep Protect / Kiwi", "Tất thể thao, lót giày, dây giày, dung dịch vệ sinh và bảo quản giày"));

    static final int CAT_SNEAKER = 1;
    static final int CAT_RUNNING = 2;
    static final int CAT_LEATHER = 3;
    static final int CAT_BOOT = 4;
    static final int CAT_SANDAL = 5;

    /** Sản phẩm id 1..14 giữ nguyên mã/tên/giá như phiên bản trước (kiểm thử dựa vào id ổn định). */
    static final List<Prod> PRODUCTS = List.of(
            new Prod("SP001", "Biti's Hunter X Dune 2K24", 2, "Biti's", 41, "Trắng Xám", 680000, 980000, 24, 6, "images/shoes/sp001.png"),
            new Prod("SP002", "Nike Air Force 1 '07 Low", 1, "Nike", 42, "Trắng", 1850000, 2650000, 16, 5, "images/shoes/sp002.png"),
            new Prod("SP003", "Adidas Ultraboost Light", 2, "Adidas", 42, "Đen", 2350000, 3290000, 12, 4, "images/shoes/sp003.png"),
            new Prod("SP004", "Giày Tây Da Bò Oxford Classic", 3, "Pierre Cardin", 41, "Nâu", 1100000, 1690000, 14, 4, "images/shoes/sp004.png"),
            new Prod("SP005", "Converse Chuck 70 High Top", 1, "Converse", 40, "Đen Trắng", 1150000, 1650000, 19, 5, "images/shoes/sp005.png"),
            new Prod("SP006", "Vans Old Skool Classic Skate", 1, "Vans", 41, "Đen", 1050000, 1550000, 15, 5, "images/shoes/sp006.png"),
            new Prod("SP007", "New Balance 550 White Green", 1, "New Balance", 42, "Trắng Xanh", 1950000, 2790000, 4, 5, "images/shoes/sp007.png"),
            new Prod("SP008", "Puma Palermo Leather Gum", 1, "Puma", 39, "Xanh Dương", 1450000, 2150000, 5, 4, "images/shoes/sp008.png"),
            new Prod("SP009", "Chelsea Boot Da Lộn Cổ Lửng", 4, "Dr. Martens", 42, "Nâu Đậm", 1350000, 1950000, 3, 4, "images/shoes/sp009.png"),
            new Prod("SP010", "Sandal Biti's Quai Dù Năng Động", 5, "Biti's", 40, "Xám Đen", 290000, 450000, 30, 8, "images/shoes/sp010.png"),
            new Prod("SP011", "Nike Jordan 1 Low Bred Toe", 1, "Nike", 43, "Đỏ Đen", 2200000, 3150000, 2, 3, "images/shoes/sp011.png"),
            new Prod("SP012", "Asics Gel-Kayano 14 Cream", 2, "Asics", 41, "Kem Bạc", 2450000, 3490000, 9, 3, "images/shoes/sp012.png"),
            new Prod("SP013", "Onitsuka Tiger Mexico 66 Yellow", 1, "Onitsuka Tiger", 40, "Vàng Đen", 2100000, 2950000, 11, 3, "images/shoes/sp013.png"),
            new Prod("SP014", "Clarks Wallabee Suede Maple", 3, "Clarks", 41, "Nâu Kem", 2250000, 3190000, 8, 3, "images/shoes/sp014.png"),
            new Prod("SP015", "Tất thể thao chạy bộ Nike Dri-FIT", 6, "Nike", 40, "Trắng", 110000, 180000, 14, 20, "images/accessories/sp015.png"),
            new Prod("SP016", "Lót giày êm chân Gel Comfort", 6, "Dr. Scholl's", 41, "Xanh Dương", 140000, 240000, 18, 10, "images/accessories/sp016.png"),
            new Prod("SP017", "Dung dịch vệ sinh giày Jason Markk 237ml", 6, "Jason Markk", 40, "Trong Suốt", 210000, 350000, 9, 8, "images/accessories/sp017.png"),
            new Prod("SP018", "Dây giày dẹt cotton 120cm", 6, "Biti's", 40, "Trắng", 25000, 49000, 60, 15, "images/accessories/sp018.png"),
            new Prod("SP019", "Bình xịt nano chống thấm Crep Protect 200ml", 6, "Crep Protect", 40, "Xám Bạc", 230000, 390000, 7, 6, "images/accessories/sp019.png"),
            new Prod("SP020", "Bộ xi đánh giày da Kiwi kèm bàn chải", 6, "Kiwi", 40, "Nâu", 60000, 99000, 22, 8, "images/accessories/sp020.png"),
            new Prod("SP021", "Tất cổ cao Vans Classic Crew", 6, "Vans", 40, "Đen", 85000, 150000, 25, 10, "images/accessories/sp021.png"));

    static final int SOCKS = 15;
    static final int INSOLE = 16;
    static final int CLEANER = 17;
    static final int LACES = 18;
    static final int SPRAY = 19;
    static final int POLISH = 20;
    static final int VANS_SOCKS = 21;
    static final int VANS = 6;

    /** Trọng số chọn đôi giày "chính" của giỏ hàng, theo id 1..14. */
    private static final int[] SHOE_WEIGHTS = {16, 13, 9, 11, 11, 12, 5, 4, 4, 7, 3, 6, 5, 4};

    // ------------------------------------------------------------------ seed

    public static void seed(Connection connection) throws SQLException {
        Plan plan = buildPlan(LocalDate.now());
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            write(connection, plan);
            connection.commit();
        } catch (SQLException | RuntimeException exception) {
            DatabaseConnection.rollbackQuietly(connection);
            throw exception;
        } finally {
            if (previousAutoCommit) {
                DatabaseConnection.restoreAutoCommitQuietly(connection);
            }
        }
    }

    private static void write(Connection c, Plan plan) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO employees (employee_code, full_name, phone, address, position, status) VALUES (?, ?, ?, ?, ?, ?)")) {
            for (Emp e : plan.employees()) {
                ps.setString(1, e.code());
                ps.setString(2, e.name());
                ps.setString(3, e.phone());
                ps.setString(4, e.address());
                ps.setString(5, e.position());
                ps.setString(6, e.status());
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO customers (customer_code, full_name, phone, address, loyalty_points, total_spent) VALUES (?, ?, ?, ?, ?, ?)")) {
            for (int i = 0; i < plan.customers().size(); i++) {
                Cust cu = plan.customers().get(i);
                ps.setString(1, cu.code());
                ps.setString(2, cu.name());
                ps.setString(3, cu.phone());
                ps.setString(4, cu.address());
                ps.setLong(5, plan.customerPoints()[i + 1]);
                ps.setLong(6, plan.customerSpent()[i + 1]);
                ps.addBatch();
            }
            ps.executeBatch();
        }

        String defaultHash = PasswordUtils.hashPassword("123456");
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO users (username, password_hash, role, employee_id, customer_id, active) VALUES (?, ?, ?, ?, ?, 1)")) {
            for (User u : plan.users()) {
                ps.setString(1, u.username());
                ps.setString(2, defaultHash);
                ps.setString(3, u.role());
                setNullableInt(ps, 4, u.employeeId());
                setNullableInt(ps, 5, u.customerId());
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO categories (category_code, name, brand, description) VALUES (?, ?, ?, ?)")) {
            for (Cat cat : plan.categories()) {
                ps.setString(1, cat.code());
                ps.setString(2, cat.name());
                ps.setString(3, cat.brand());
                ps.setString(4, cat.description());
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO products (product_code, name, category_id, brand, size, color, import_price, selling_price,
                                      stock_quantity, status, image_path, barcode, reorder_level)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            for (int i = 0; i < plan.products().size(); i++) {
                Prod p = plan.products().get(i);
                ps.setString(1, p.code());
                ps.setString(2, p.name());
                ps.setInt(3, p.categoryId());
                ps.setString(4, p.brand());
                ps.setInt(5, p.size());
                ps.setString(6, p.color());
                ps.setLong(7, p.importPrice());
                ps.setLong(8, p.sellingPrice());
                ps.setInt(9, p.stock());
                ps.setString(10, ACTIVE);
                ps.setString(11, p.imagePath());
                ps.setString(12, barcodeFor(i + 1));
                ps.setInt(13, p.reorderLevel());
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO promotions (name, type, product_id, percent, buy_qty, free_qty, min_invoice_total, start_date, end_date, active)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            for (Promo pr : plan.promotions()) {
                ps.setString(1, pr.name());
                ps.setString(2, pr.type());
                setNullableInt(ps, 3, pr.productId());
                ps.setInt(4, pr.percent());
                ps.setInt(5, pr.buyQty());
                ps.setInt(6, pr.freeQty());
                ps.setLong(7, pr.minInvoiceTotal());
                ps.setString(8, pr.start().format(DATE_FMT));
                ps.setString(9, pr.end().format(DATE_FMT));
                ps.setInt(10, pr.active() ? 1 : 0);
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement head = c.prepareStatement(
                "INSERT INTO stock_imports (import_code, employee_id, supplier_name, created_at, total_cost) VALUES (?, ?, ?, ?, ?)");
             PreparedStatement item = c.prepareStatement(
                     "INSERT INTO stock_import_items (import_id, product_id, quantity, import_price, subtotal) VALUES (?, ?, ?, ?, ?)")) {
            int importId = 0;
            for (Imp imp : plan.imports()) {
                importId++;
                head.setString(1, imp.code());
                head.setInt(2, imp.employeeId());
                head.setString(3, imp.supplier());
                head.setString(4, imp.createdAt().format(DATETIME_FMT));
                head.setLong(5, imp.totalCost());
                head.executeUpdate();
                for (ImportItem it : imp.items()) {
                    item.setInt(1, importId);
                    item.setInt(2, it.productId());
                    item.setInt(3, it.quantity());
                    item.setLong(4, it.importPrice());
                    item.setLong(5, it.importPrice() * it.quantity());
                    item.addBatch();
                }
            }
            item.executeBatch();
        }

        try (PreparedStatement head = c.prepareStatement("""
                INSERT INTO invoices (invoice_code, customer_id, employee_id, created_at, total_amount, amount_paid, change_amount,
                                      subtotal_amount, promo_discount, tier_discount, manual_discount, points_discount,
                                      points_used, points_earned, promotion_note)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""");
             PreparedStatement item = c.prepareStatement(
                     "INSERT INTO invoice_items (invoice_id, product_id, quantity, unit_price, subtotal) VALUES (?, ?, ?, ?, ?)")) {
            int invoiceId = 0;
            for (Inv inv : plan.invoices()) {
                invoiceId++;
                head.setString(1, inv.code());
                setNullableInt(head, 2, inv.customerId());
                head.setInt(3, inv.employeeId());
                head.setString(4, inv.createdAt().format(DATETIME_FMT));
                head.setLong(5, inv.payable());
                head.setLong(6, inv.amountPaid());
                head.setLong(7, inv.amountPaid() - inv.payable());
                head.setLong(8, inv.subtotal());
                head.setLong(9, inv.promoDiscount());
                head.setLong(10, inv.tierDiscount());
                head.setLong(11, inv.manualDiscount());
                head.setLong(12, inv.pointsDiscount());
                head.setInt(13, inv.pointsUsed());
                head.setInt(14, inv.pointsEarned());
                head.setString(15, inv.note());
                head.executeUpdate();
                for (Line l : inv.lines()) {
                    item.setInt(1, invoiceId);
                    item.setInt(2, l.productId());
                    item.setInt(3, l.quantity());
                    item.setLong(4, l.unitPrice());
                    item.setLong(5, l.subtotal());
                    item.addBatch();
                }
            }
            item.executeBatch();
        }

        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO activity_logs (user_id, username, employee_name, role, action_type, module_name, target_code, description, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            for (Log log : plan.logs()) {
                setNullableInt(ps, 1, log.userId());
                ps.setString(2, log.username());
                ps.setString(3, log.fullName());
                ps.setString(4, log.role());
                ps.setString(5, log.action());
                ps.setString(6, log.module());
                ps.setString(7, log.target());
                ps.setString(8, log.description());
                ps.setString(9, log.createdAt().format(DATETIME_FMT));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value != null) {
            ps.setInt(index, value);
        } else {
            ps.setNull(index, Types.INTEGER);
        }
    }

    // ------------------------------------------------------------------ dựng kế hoạch dữ liệu

    /** Mã vạch EAN-13 (ASCII, 13 chữ số): 893 (Việt Nam) + 6 + mã sản phẩm 8 chữ số + chữ số kiểm tra. */
    static String barcodeFor(int productId) {
        String body = "8936" + String.format("%08d", productId);
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = body.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        return body + ((10 - sum % 10) % 10);
    }

    static List<Promo> promotions(LocalDate today) {
        return List.of(
                new Promo("Giảm 10% Adidas Ultraboost Light", "PRODUCT_PERCENT", 3, 10, 0, 0, 0,
                        today.minusDays(20), today.plusDays(20), true),
                new Promo("Mua 2 tặng 1 tất thể thao Nike", "BUY_X_GET_Y", SOCKS, 0, 2, 1, 0,
                        today.minusDays(45), today.plusDays(30), true),
                new Promo("Giảm 5% hóa đơn từ 3 triệu", "INVOICE_PERCENT", null, 5, 0, 0, 3_000_000,
                        today.minusDays(10), today.plusDays(20), true),
                new Promo("Black Friday giảm 15% Nike Air Force 1", "PRODUCT_PERCENT", 2, 15, 0, 0, 0,
                        today.minusDays(40), today.minusDays(30), true),
                new Promo("Tri ân khách hàng giảm 8% hóa đơn từ 5 triệu", "INVOICE_PERCENT", null, 8, 0, 0, 5_000_000,
                        today.minusDays(75), today.minusDays(61), true),
                new Promo("Mua 3 tặng 1 dây giày cotton", "BUY_X_GET_Y", LACES, 0, 3, 1, 0,
                        today.minusDays(15), today.plusDays(45), false));
    }

    static Plan buildPlan(LocalDate today) {
        return buildPlan(today, RANDOM_SEED);
    }

    static Plan buildPlan(LocalDate today, long randomSeed) {
        Random rnd = new Random(randomSeed);
        List<Promo> promos = promotions(today);

        // 1. Lịch bán hàng: số hóa đơn mỗi ngày (2 ngày đông khách trong mỗi chu kỳ 7 ngày, tính theo khoảng cách
        //    tới hôm nay để tổng số hóa đơn không phụ thuộc ngày chạy), hôm nay chỉ có 2 hóa đơn buổi sáng.
        List<LocalDateTime> slots = new ArrayList<>();
        for (int offset = HISTORY_DAYS - 1; offset >= 1; offset--) {
            LocalDate day = today.minusDays(offset);
            boolean busy = offset % 7 == 2 || offset % 7 == 3;
            int count = 3 + rnd.nextInt(3) + (busy ? 2 : 0);
            List<LocalDateTime> times = new ArrayList<>();
            for (int k = 0; k < count; k++) {
                times.add(day.atTime(8 + rnd.nextInt(13), rnd.nextInt(60), rnd.nextInt(60)));
            }
            Collections.sort(times);
            slots.addAll(times);
        }
        slots.add(today.atTime(8, 12 + rnd.nextInt(20), rnd.nextInt(60)));
        slots.add(today.atTime(9, 5 + rnd.nextInt(40), rnd.nextInt(60)));

        // 2. Gán khách thành viên cho một số slot (phần còn lại là khách lẻ, customer_id NULL).
        Integer[] slotCustomer = new Integer[slots.size()];
        boolean[] slotPortal = new boolean[slots.size()];
        List<Integer> freeSlots = new ArrayList<>();
        for (int i = 0; i < slots.size() - 2; i++) {
            freeSlots.add(i);
        }
        Collections.shuffle(freeSlots, rnd);
        int cursor = 0;
        for (int cid = 1; cid <= MEMBER_INVOICES.length; cid++) {
            for (int k = 0; k < MEMBER_INVOICES[cid - 1]; k++) {
                int slot = freeSlots.get(cursor++);
                slotCustomer[slot] = cid;
                slotPortal[slot] = cid == 2 && k < PORTAL_ORDERS_KH002;
            }
        }
        // Hôm nay: một đơn online của KH002 và một hóa đơn khách lẻ.
        slotCustomer[slots.size() - 2] = 2;
        slotPortal[slots.size() - 2] = true;

        // 3. Mô phỏng từng hóa đơn theo thời gian.
        long[] points = new long[CUSTOMERS.size() + 1];
        long[] spent = new long[CUSTOMERS.size() + 1];
        List<Inv> invoices = new ArrayList<>();
        List<Log> logs = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            LocalDateTime at = slots.get(i);
            Integer cid = slotCustomer[i];
            boolean portal = slotPortal[i];
            List<Line> lines = basket(rnd);
            int employeeId = portal ? 1 : pickSeller(rnd);

            long subtotal = 0;
            for (Line l : lines) {
                subtotal += l.subtotal();
            }
            long promo = 0;
            List<String> notes = new ArrayList<>();
            for (Line l : lines) {
                long best = 0;
                Promo bestPromo = null;
                for (Promo p : promos) {
                    if (!p.activeOn(at.toLocalDate()) || p.productId() == null || p.productId() != l.productId()) {
                        continue;
                    }
                    long amount = 0;
                    if ("PRODUCT_PERCENT".equals(p.type())) {
                        amount = l.subtotal() * p.percent() / 100;
                    } else if ("BUY_X_GET_Y".equals(p.type())) {
                        long free = (long) (l.quantity() / (p.buyQty() + p.freeQty())) * p.freeQty();
                        amount = free * l.unitPrice();
                    }
                    if (amount > best) {
                        best = amount;
                        bestPromo = p;
                    }
                }
                if (bestPromo != null) {
                    promo += best;
                    notes.add(bestPromo.name());
                }
            }
            long invoiceBest = 0;
            Promo invoicePromo = null;
            for (Promo p : promos) {
                if (p.activeOn(at.toLocalDate()) && "INVOICE_PERCENT".equals(p.type()) && subtotal >= p.minInvoiceTotal()) {
                    long amount = (subtotal - promo) * p.percent() / 100;
                    if (amount > invoiceBest) {
                        invoiceBest = amount;
                        invoicePromo = p;
                    }
                }
            }
            if (invoicePromo != null) {
                promo += invoiceBest;
                notes.add(invoicePromo.name());
            }
            long remaining = subtotal - promo;

            long tier = 0;
            long manual = 0;
            int pointsUsed = 0;
            long pointsDiscount = 0;
            if (cid != null) {
                long before = spent[cid];
                int pct = before >= GOLD_MIN_SPENT ? 5 : before >= SILVER_MIN_SPENT ? 3 : 0;
                tier = remaining * pct / 100;
                remaining -= tier;
            }
            if (!portal && rnd.nextInt(100) < 6) {
                manual = Math.min(remaining, (2 + rnd.nextInt(9)) * 10_000L);
                remaining -= manual;
            }
            if (cid != null && points[cid] >= 200 && rnd.nextInt(100) < 35) {
                long requested = Math.min(points[cid], 100L * (2 + rnd.nextInt(6)));
                pointsUsed = (int) Math.min(requested, remaining / POINT_VALUE_VND);
                pointsDiscount = pointsUsed * POINT_VALUE_VND;
                remaining -= pointsDiscount;
            }
            long payable = remaining;
            int earned = cid != null ? (int) (payable / VND_PER_POINT) : 0;
            if (cid != null) {
                points[cid] = points[cid] - pointsUsed + earned;
                spent[cid] += payable;
            }
            long paid = portal ? payable : roundUpCash(payable, rnd);
            String code = String.format("HD%03d", i + 1);
            Inv inv = new Inv(code, cid, employeeId, at, portal, lines, subtotal, promo, tier, manual,
                    pointsUsed, pointsDiscount, payable, earned, paid, String.join(", ", notes));
            invoices.add(inv);

            if (portal) {
                logs.add(new Log(4, "khachhang", CUSTOMERS.get(1).name(), "CUSTOMER", "CUSTOMER_ORDER", "ĐƠN HÀNG KHÁCH", code,
                        "Khách hàng đặt đơn " + code + " — " + lines.size() + " mặt hàng - Tổng thanh toán: "
                                + FormatUtils.formatCurrency(payable), at));
            } else {
                User u = USERS.get(employeeId - 1);
                logs.add(new Log(employeeId, u.username(), EMPLOYEES.get(employeeId - 1).name(), u.role(), "SALE_POS", "HÓA ĐƠN POS", code,
                        "Thanh toán hóa đơn " + code + " — " + lines.size() + " mặt hàng - Tổng thu: "
                                + FormatUtils.formatCurrency(payable), at));
            }
        }

        List<Imp> imports = stockImports(today);
        for (Imp imp : imports) {
            logs.add(new Log(1, "admin", EMPLOYEES.get(0).name(), "ADMIN", "STOCK_IMPORT", "NHẬP KHO", imp.code(),
                    "Nhập kho phiếu " + imp.code() + " từ '" + imp.supplier() + "' - Tổng vốn: "
                            + FormatUtils.formatCurrency(imp.totalCost()), imp.createdAt()));
        }
        addAdministrativeLogs(logs, today, promos);
        logs.sort((a, b) -> a.createdAt().compareTo(b.createdAt()));

        return new Plan(EMPLOYEES, CUSTOMERS, USERS, CATEGORIES, PRODUCTS, promos, imports, invoices, points, spent, logs);
    }

    /** Nhân viên bán: NV002 (staff) và NV003 (nam.le) phần lớn, NV001 (admin) thỉnh thoảng. */
    private static int pickSeller(Random rnd) {
        int r = rnd.nextInt(100);
        if (r < 15) {
            return 1;
        }
        return r < 58 ? 2 : 3;
    }

    private static long roundUpCash(long payable, Random rnd) {
        if (rnd.nextInt(100) < 30) {
            return payable;
        }
        long step = 50_000L;
        return ((payable + step - 1) / step) * step;
    }

    private static int pickShoe(Random rnd) {
        int total = 0;
        for (int w : SHOE_WEIGHTS) {
            total += w;
        }
        int r = rnd.nextInt(total);
        for (int i = 0; i < SHOE_WEIGHTS.length; i++) {
            r -= SHOE_WEIGHTS[i];
            if (r < 0) {
                return i + 1;
            }
        }
        return 1;
    }

    private static boolean chance(Random rnd, int percent) {
        return rnd.nextInt(100) < percent;
    }

    /** Sinh giỏ hàng có mẫu mua kèm theo nhóm giày. */
    private static List<Line> basket(Random rnd) {
        Map<Integer, Integer> qty = new LinkedHashMap<>();
        if (chance(rnd, 9)) {
            // Giỏ chỉ có phụ kiện (khách quay lại mua đồ chăm sóc giày).
            int[] options = {SOCKS, CLEANER, LACES, SPRAY, VANS_SOCKS, INSOLE};
            qty.merge(options[rnd.nextInt(options.length)], 1 + rnd.nextInt(2), Integer::sum);
            if (chance(rnd, 40)) {
                qty.merge(chance(rnd, 50) ? SPRAY : CLEANER, 1, Integer::sum);
            }
        } else {
            int shoe = pickShoe(rnd);
            qty.merge(shoe, chance(rnd, 8) ? 2 : 1, Integer::sum);
            int category = PRODUCTS.get(shoe - 1).categoryId();
            switch (category) {
                case CAT_RUNNING -> {
                    if (chance(rnd, 62)) {
                        int r = rnd.nextInt(100);
                        qty.merge(SOCKS, r < 55 ? 1 : r < 82 ? 2 : 3, Integer::sum);
                    }
                    if (chance(rnd, 38)) {
                        qty.merge(INSOLE, 1, Integer::sum);
                    }
                }
                case CAT_SNEAKER -> {
                    if (shoe == VANS && chance(rnd, 75)) {
                        qty.merge(VANS_SOCKS, 1 + (chance(rnd, 30) ? 1 : 0), Integer::sum);
                    }
                    if (chance(rnd, shoe == 2 ? 60 : 34)) {
                        qty.merge(CLEANER, 1, Integer::sum);
                        if (chance(rnd, 45)) {
                            qty.merge(SPRAY, 1, Integer::sum);
                        }
                    }
                    if (chance(rnd, shoe == 5 ? 70 : 8)) {
                        qty.merge(LACES, 1 + (chance(rnd, 25) ? 1 : 0), Integer::sum);
                    }
                }
                case CAT_LEATHER -> {
                    if (chance(rnd, 80)) {
                        qty.merge(POLISH, 1, Integer::sum);
                    }
                    if (chance(rnd, 20)) {
                        qty.merge(INSOLE, 1, Integer::sum);
                    }
                }
                case CAT_BOOT -> {
                    if (chance(rnd, 65)) {
                        qty.merge(SPRAY, 1, Integer::sum);
                    }
                    if (chance(rnd, 35)) {
                        qty.merge(POLISH, 1, Integer::sum);
                    }
                }
                default -> {
                    if (chance(rnd, 10)) {
                        qty.merge(SOCKS, 1, Integer::sum);
                    }
                }
            }
            if (chance(rnd, 7)) {
                int second = pickShoe(rnd);
                qty.merge(second, 1, Integer::sum);
            }
        }
        List<Line> lines = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : qty.entrySet()) {
            lines.add(new Line(e.getKey(), e.getValue(), PRODUCTS.get(e.getKey() - 1).sellingPrice()));
        }
        return lines;
    }

    private static List<Imp> stockImports(LocalDate today) {
        List<Imp> list = new ArrayList<>();
        list.add(imp("PN001", today.minusDays(88).atTime(9, 15), "Công ty TNHH Biti's Việt Nam",
                new int[][]{{1, 40}, {10, 30}, {18, 80}}));
        list.add(imp("PN002", today.minusDays(80).atTime(14, 20), "Nhà phân phối Thể Thao Sài Gòn Sneaker",
                new int[][]{{2, 30}, {5, 25}, {6, 25}, {7, 12}, {8, 10}, {11, 8}, {13, 10}}));
        list.add(imp("PN003", today.minusDays(74).atTime(10, 5), "Nhà phân phối Giày Quốc Tế Pierre & Clarks",
                new int[][]{{4, 20}, {14, 12}, {9, 10}}));
        list.add(imp("PN004", today.minusDays(60).atTime(15, 40), "Công ty TNHH Phụ Kiện Giày Sài Gòn",
                new int[][]{{15, 120}, {16, 60}, {17, 50}, {19, 40}, {20, 40}, {21, 60}}));
        list.add(imp("PN005", today.minusDays(42).atTime(9, 30), "Tổng kho Giày Quốc Tế Authentic VN",
                new int[][]{{3, 20}, {12, 12}, {2, 15}, {5, 10}}));
        list.add(imp("PN006", today.minusDays(21).atTime(16, 10), "Công ty TNHH Phụ Kiện Giày Sài Gòn",
                new int[][]{{15, 60}, {17, 30}, {21, 30}, {20, 15}}));
        list.add(imp("PN007", today.minusDays(6).atTime(10, 45), "Công ty TNHH Biti's Việt Nam",
                new int[][]{{1, 25}, {10, 20}, {18, 40}}));
        return list;
    }

    private static Imp imp(String code, LocalDateTime at, String supplier, int[][] items) {
        List<ImportItem> list = new ArrayList<>();
        for (int[] it : items) {
            list.add(new ImportItem(it[0], it[1], PRODUCTS.get(it[0] - 1).importPrice()));
        }
        return new Imp(code, 1, supplier, at, list);
    }

    private static void addAdministrativeLogs(List<Log> logs, LocalDate today, List<Promo> promos) {
        String admin = EMPLOYEES.get(0).name();
        logs.add(new Log(1, "admin", admin, "ADMIN", "CREATE", "DANH MỤC", "DM006",
                "Thêm danh mục mới: " + CATEGORIES.get(5).name(), today.minusDays(61).atTime(8, 40, 12)));
        for (int id = 15; id <= PRODUCTS.size(); id++) {
            Prod p = PRODUCTS.get(id - 1);
            logs.add(new Log(1, "admin", admin, "ADMIN", "CREATE", "SẢN PHẨM", p.code(),
                    "Thêm sản phẩm mới: " + p.name(), today.minusDays(61).atTime(9, id, 5)));
        }
        LocalDate[] created = {today.minusDays(20), today.minusDays(45), today.minusDays(10),
                today.minusDays(41), today.minusDays(76), today.minusDays(16)};
        for (int i = 0; i < promos.size(); i++) {
            logs.add(new Log(1, "admin", admin, "ADMIN", "CREATE", "KHUYẾN MÃI", "KM" + String.format("%03d", i + 1),
                    "Tạo chương trình khuyến mãi: " + promos.get(i).name(), created[i].atTime(7, 50, 10 + i)));
        }
        logs.add(new Log(1, "admin", admin, "ADMIN", "UPDATE", "KHUYẾN MÃI", "KM006",
                "Tạm tắt chương trình khuyến mãi: " + promos.get(5).name(), today.minusDays(14).atTime(8, 5, 0)));
        logs.add(new Log(2, "staff", EMPLOYEES.get(1).name(), "STAFF", "CREATE", "KHÁCH HÀNG", "KH014",
                "Thêm khách hàng mới: " + CUSTOMERS.get(13).name() + " - " + CUSTOMERS.get(13).phone(),
                today.minusDays(3).atTime(17, 22, 40)));
        logs.add(new Log(null, "khach_la", "Chưa xác định", "GUEST", "LOGIN_FAILED", "HỆ THỐNG", "khach_la",
                "Đăng nhập thất bại: tài khoản 'khach_la' không tồn tại", today.minusDays(2).atTime(9, 12, 33)));
        // Đăng nhập/đăng xuất của 7 ngày gần nhất.
        for (int offset = 7; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            for (int uid = 1; uid <= 3; uid++) {
                User u = USERS.get(uid - 1);
                String name = EMPLOYEES.get(uid - 1).name();
                logs.add(new Log(uid, u.username(), name, u.role(), "LOGIN", "HỆ THỐNG", u.username(),
                        "Đăng nhập thành công vào hệ thống với vai trò " + u.role(), day.atTime(7, 40 + uid * 3, 10 + offset)));
                if (offset > 0) {
                    logs.add(new Log(uid, u.username(), name, u.role(), "LOGOUT", "HỆ THỐNG", u.username(),
                            "Đăng xuất khỏi phiên làm việc hệ thống", day.atTime(21, 10 + uid * 4, 30)));
                }
            }
        }
    }
}
