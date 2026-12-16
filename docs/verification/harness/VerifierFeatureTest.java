package com.shoestore.verify;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.config.DatabaseInitializer;
import com.shoestore.dao.*;
import com.shoestore.model.*;
import com.shoestore.service.*;
import com.shoestore.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Independent verification harness (owned by `verifier`, NOT part of the product).
 * Copied into an isolated build copy only; never into the project's src/test.
 */
class VerifierFeatureTest {
    private Path prev;

    @BeforeEach
    void setup(@TempDir Path tmp) {
        prev = DatabaseConnection.getDatabasePath();
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(tmp.resolve("verify.db"));
        DatabaseInitializer.initialize();
    }

    @AfterEach
    void teardown() {
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(prev);
    }

    private static User login(String u) {
        User user = UserDao.authenticate(u, "123456");
        assertNotNull(user, "login " + u);
        SessionManager.setCurrentUser(user);
        return user;
    }

    // ---------- Code128 ----------
    @Test
    void code128ChecksumA() {
        assertEquals(34, Code128.checksum("A"));
        assertArrayEquals(new int[]{104, 33, 34, 106}, Code128.symbols("A"));
        assertFalse(Code128.isEncodable("Á"));
        assertNotNull(Code128.render("893600000001", 2, 60, true));
        System.out.println("FACT code128 checksum(A)=" + Code128.checksum("A"));
    }

    // ---------- Discount order ----------
    @Test
    void discountOrderAndNeverNegative() {
        DiscountService.DiscountBreakdown b = DiscountService.calculate(100_000, 20_000, LoyaltyTier.BAC, 10_000, 1000, 1000);
        System.out.println("FACT discount example " + b);
        assertEquals(20_000, b.promoDiscount());
        assertEquals(2_400, b.tierDiscount()); // 3% of 80,000
        assertEquals(10_000, b.manualDiscount());
        assertEquals(676, b.pointsUsed());      // floor(67,600/100)
        assertEquals(67_600, b.pointsDiscount());
        assertEquals(0, b.payable());
        DiscountService.DiscountBreakdown huge = DiscountService.calculate(100_000, 0, null, 500_000, 50, 50);
        assertEquals(0, huge.payable());
        assertEquals(100_000, huge.manualDiscount());
        assertEquals(0, huge.pointsUsed(), "walk-in uses no points");
        assertEquals(0, huge.pointsEarned());
        DiscountService.DiscountBreakdown promoOver = DiscountService.calculate(50_000, 80_000, LoyaltyTier.VANG, 0, 0, 0);
        assertTrue(promoOver.payable() >= 0);
        DiscountService.DiscountBreakdown earn = DiscountService.calculate(1_000_000, 0, LoyaltyTier.DONG, 0, 0, 0);
        assertEquals(100, earn.pointsEarned());
        assertEquals(LoyaltyTier.BAC, LoyaltyTier.fromTotalSpent(5_000_000));
        assertEquals(LoyaltyTier.DONG, LoyaltyTier.fromTotalSpent(4_999_999));
        assertEquals(LoyaltyTier.VANG, LoyaltyTier.fromTotalSpent(15_000_000));
    }

    @Test
    void buyXGetYFloor() {
        Promotion p = new Promotion();
        p.setId(1); p.setName("B2G1"); p.setType(PromotionType.BUY_X_GET_Y); p.setProductId(7);
        p.setBuyQty(2); p.setFreeQty(1); p.setStartDate(LocalDate.now().minusDays(1)); p.setEndDate(LocalDate.now().plusDays(1)); p.setActive(true);
        int[][] cases = {{2, 0}, {3, 1}, {5, 1}, {6, 2}, {8, 2}};
        for (int[] c : cases) {
            DiscountService.PromotionResult r = DiscountService.promotionDiscount(
                    List.of(new DiscountService.CartLine(7, c[0], 100_000)), List.of(p), LocalDate.now());
            assertEquals(c[1] * 100_000L, r.total(), "qty " + c[0]);
        }
        // expired promotion ignored
        p.setEndDate(LocalDate.now().minusDays(1));
        assertEquals(0, DiscountService.promotionDiscount(List.of(new DiscountService.CartLine(7, 6, 100_000)), List.of(p), LocalDate.now()).total());
    }

    // ---------- Apriori ----------
    @Test
    void aprioriWorkedExampleAndSuggestions() {
        List<Set<Integer>> tx = List.of(Set.of(1, 2), Set.of(1, 2, 3), Set.of(1, 3), Set.of(2, 4), Set.of(1, 2));
        List<AprioriService.AssociationRule> rules = AprioriService.mine(tx, 0.4, 0.6);
        rules.forEach(r -> System.out.println("FACT toy rule " + r));
        AprioriService.AssociationRule r12 = rules.stream().filter(r -> r.antecedent() == 1 && r.consequent() == 2).findFirst().orElseThrow();
        assertEquals(3, r12.count());
        assertEquals(0.6, r12.support(), 1e-9);
        assertEquals(0.75, r12.confidence(), 1e-9);
        assertEquals(0.75 / 0.8, r12.lift(), 1e-9);
        List<Integer> s = AprioriService.suggestForCart(rules, List.of(1), List.of(2), 5);
        assertFalse(s.contains(1), "cart item excluded");
        assertFalse(s.contains(2), "excluded id excluded");
    }

    @Test
    void aprioriAndRestockOnSeed() {
        login("admin");
        List<AprioriService.AssociationRule> rules = AprioriService.rulesFromDatabase(AprioriService.DEFAULT_DAYS, 0.05, 0.3);
        System.out.println("FACT seed apriori rules (days=" + AprioriService.DEFAULT_DAYS + ", sup 5%, conf 30%) = " + rules.size());
        rules.stream().limit(10).forEach(r -> System.out.println("FACT seed rule " + r));
        List<Set<Integer>> tx = AnalyticsDao.transactions(LocalDate.now().minusDays(AprioriService.DEFAULT_DAYS), LocalDate.now());
        System.out.println("FACT seed transactions (180d) = " + tx.size());
        assertFalse(rules.isEmpty(), "Apriori rules on seed must be non-empty");
        for (AprioriService.AssociationRule r : rules) {
            assertTrue(r.support() >= 0.05 - 1e-9 && r.confidence() >= 0.3 - 1e-9);
            assertNotEquals(r.antecedent(), r.consequent());
        }
        List<RestockService.RestockSuggestion> rs = RestockService.suggestFromDatabase(RestockService.DEFAULT_DAYS, RestockService.DEFAULT_HORIZON);
        System.out.println("FACT seed restock suggestions = " + rs.size());
        rs.forEach(x -> System.out.println("FACT restock " + x.product().getProductCode() + " stock=" + x.product().getStockQuantity()
                + " sold=" + x.soldQty() + " v=" + x.avgDailySales() + " qty=" + x.suggestedQty()));
        assertFalse(rs.isEmpty(), "restock list non-empty on seed");
        rs.forEach(x -> assertTrue(x.suggestedQty() > 0));
    }

    // ---------- Cross-sell exclusion with DB stock ----------
    @Test
    void crossSellExcludesOutOfStock() {
        login("staff");
        List<AprioriService.AssociationRule> rules = AprioriService.rulesFromDatabase(AprioriService.DEFAULT_DAYS, AprioriService.DEFAULT_MIN_SUPPORT, AprioriService.DEFAULT_MIN_CONFIDENCE);
        assertFalse(rules.isEmpty());
        int ante = rules.get(0).antecedent();
        List<Integer> outOfStock = ProductDao.findAll().stream().filter(p -> p.getStockQuantity() <= 0).map(Product::getId).toList();
        List<Integer> s = AprioriService.suggestForCart(rules, List.of(ante), outOfStock, 5);
        System.out.println("FACT cross-sell for product " + ante + " -> " + s);
        assertFalse(s.isEmpty());
        assertFalse(s.contains(ante));
        s.forEach(id -> assertFalse(outOfStock.contains(id)));
    }

    // ---------- Barcode lookup ----------
    @Test
    void barcodeLookup() {
        login("staff");
        Product p = ProductDao.findById(1);
        assertNotNull(p.getBarcode());
        assertEquals(1, ProductDao.findByCodeOrBarcode(p.getBarcode()).getId());
        assertEquals(1, ProductDao.findByCodeOrBarcode(p.getProductCode().toLowerCase()).getId());
        assertNull(ProductDao.findByCodeOrBarcode(p.getBarcode().substring(0, 6)), "exact match only");
        long distinct = ProductDao.findAll().stream().map(Product::getBarcode).distinct().count();
        assertEquals(ProductDao.findAll().size(), distinct, "barcodes unique");
    }

    // ---------- Points race / stock ----------
    private static int customerWithPoints() throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("UPDATE customers SET loyalty_points = 500 WHERE id = 1");
        }
        return 1;
    }

    @Test
    void pointsRaceRollsBack() throws Exception {
        User staff = login("staff");
        int cid = customerWithPoints();
        Product p = ProductDao.findAll().stream().filter(x -> x.getStockQuantity() >= 10 && x.getSellingPrice() >= 500_000).findFirst().orElseThrow();
        int stockBefore = p.getStockQuantity();
        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> fs = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            fs.add(pool.submit(() -> {
                SessionManager.setCurrentUser(staff);
                go.await();
                try {
                    Invoice inv = new Invoice(0, null, cid, null, staff.getEmployeeId(), null, null, p.getSellingPrice(), p.getSellingPrice(), 0L);
                    InvoiceItem it = new InvoiceItem(p.getId(), p.getProductCode(), p.getName(), p.getSize(), p.getColor(), 1, p.getSellingPrice(), p.getSellingPrice());
                    InvoiceDao.createInvoice(inv, List.of(it), 0L, 500);
                    return true;
                } catch (RuntimeException e) {
                    System.out.println("FACT race rejected: " + e.getMessage());
                    return false;
                }
            }));
        }
        go.countDown();
        int ok = 0;
        for (Future<Boolean> f : fs) if (f.get()) ok++;
        pool.shutdownNow();
        assertEquals(1, ok, "only one invoice may spend the same 500 points");
        Customer c = CustomerDao.findById(cid);
        assertTrue(c.getLoyaltyPoints() >= 0);
        assertEquals(stockBefore - 1, ProductDao.findById(p.getId()).getStockQuantity(), "rolled-back invoices must not deduct stock");
    }

    @Test
    void insufficientPointsAndCustomerManualDiscountRejected() throws Exception {
        User staff = login("staff");
        customerWithPoints();
        Product p = ProductDao.findById(1);
        int stock = p.getStockQuantity();
        Invoice inv = new Invoice(0, null, 1, null, staff.getEmployeeId(), null, null, p.getSellingPrice(), p.getSellingPrice(), 0L);
        InvoiceItem it = new InvoiceItem(1, p.getProductCode(), p.getName(), p.getSize(), p.getColor(), 1, p.getSellingPrice(), p.getSellingPrice());
        assertThrows(RuntimeException.class, () -> InvoiceDao.createInvoice(inv, List.of(it), 0L, 501));
        assertEquals(stock, ProductDao.findById(1).getStockQuantity());
        assertEquals(500, CustomerDao.findById(1).getLoyaltyPoints());
        // successful one fills breakdown and updates points/total_spent
        long spentBefore = CustomerDao.findById(1).getTotalSpent();
        Invoice ok = new Invoice(0, null, 1, null, staff.getEmployeeId(), null, null, p.getSellingPrice(), p.getSellingPrice(), 0L);
        InvoiceDao.createInvoice(ok, List.of(it), 0L, 100);
        Customer after = CustomerDao.findById(1);
        System.out.println("FACT invoice breakdown subtotal=" + ok.getSubtotalAmount() + " promo=" + ok.getPromoDiscount() + " tier=" + ok.getTierDiscount()
                + " points=" + ok.getPointsDiscount() + " payable=" + ok.getTotalAmount() + " earned=" + ok.getPointsEarned());
        assertEquals(100, ok.getPointsUsed());
        assertEquals(500 - 100 + ok.getPointsEarned(), after.getLoyaltyPoints());
        assertEquals(spentBefore + ok.getTotalAmount(), after.getTotalSpent());
        assertEquals(ok.getSubtotalAmount() - ok.getTotalDiscount(), ok.getTotalAmount());

        User cust = login("khachhang");
        Product p2 = ProductDao.findById(2);
        Invoice ci = new Invoice(0, null, cust.getCustomerId(), null, 0, null, null, p2.getSellingPrice(), p2.getSellingPrice(), 0L);
        InvoiceItem it2 = new InvoiceItem(2, p2.getProductCode(), p2.getName(), p2.getSize(), p2.getColor(), 1, p2.getSellingPrice(), p2.getSellingPrice());
        assertThrows(RuntimeException.class, () -> InvoiceDao.createInvoice(ci, List.of(it2), 50_000L, 0));
    }

    @Test
    void stockNeverNegativeViaConditionalUpdate() throws Exception {
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement()) {
            assertThrows(SQLException.class, () -> st.executeUpdate("UPDATE products SET stock_quantity = -1 WHERE id = 1"),
                    "schema CHECK(stock_quantity>=0) expected");
            assertThrows(SQLException.class, () -> st.executeUpdate("UPDATE customers SET loyalty_points = -1 WHERE id = 1"),
                    "schema CHECK(loyalty_points>=0) expected");
        }
    }

    @Test
    void customerUpdateKeepsPoints() throws Exception {
        login("admin");
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("UPDATE customers SET loyalty_points = 321, total_spent = 7654321 WHERE id = 1");
        }
        Customer cu = new Customer(1, CustomerDao.findById(1).getCustomerCode(), "Tên mới", CustomerDao.findById(1).getPhone(), "Địa chỉ");
        assertTrue(CustomerDao.update(cu));
        Customer after = CustomerDao.findById(1);
        assertEquals(321, after.getLoyaltyPoints());
        assertEquals(7_654_321L, after.getTotalSpent());
        assertEquals(LoyaltyTier.BAC, after.getTier());
    }

    // ---------- RBAC ----------
    @Test
    void rbacPromotionsAndAnalytics() {
        Promotion p = new Promotion();
        p.setName("X"); p.setType(PromotionType.INVOICE_PERCENT); p.setPercent(5); p.setMinInvoiceTotal(0);
        p.setStartDate(LocalDate.now()); p.setEndDate(LocalDate.now()); p.setActive(true);
        for (String u : List.of("staff", "khachhang")) {
            login(u);
            assertThrows(RuntimeException.class, PromotionDao::findAll, u + " findAll promo");
            assertThrows(RuntimeException.class, () -> PromotionDao.findById(1), u + " findById promo");
            assertThrows(RuntimeException.class, () -> PromotionDao.insert(p), u + " insert promo");
            assertThrows(RuntimeException.class, () -> PromotionDao.delete(1), u + " delete promo");
            assertThrows(RuntimeException.class, () -> PromotionDao.setActive(1, false), u + " toggle promo");
            assertThrows(RuntimeException.class, () -> AnalyticsDao.transactions(LocalDate.now().minusDays(30), LocalDate.now()), u + " analytics tx");
            assertThrows(RuntimeException.class, () -> AnalyticsDao.soldQuantities(30, LocalDate.now()), u + " soldQuantities");
            assertThrows(RuntimeException.class, () -> RestockService.suggestFromDatabase(30, 14), u + " restock");
        }
        login("khachhang");
        assertThrows(RuntimeException.class, () -> AnalyticsDao.transactionsForPos(LocalDate.now().minusDays(30), LocalDate.now()));
        SessionManager.setCurrentUser(null);
        assertThrows(RuntimeException.class, () -> PromotionDao.insert(p));
        assertThrows(RuntimeException.class, () -> PromotionDao.delete(1));
        assertThrows(RuntimeException.class, () -> PromotionDao.setActive(1, false));
        login("admin");
        assertTrue(PromotionDao.insert(p) || p.getId() > 0);
        assertTrue(p.getId() > 0);
        System.out.println("FACT seed promotions = " + PromotionDao.findAll().size() + " active today = " + PromotionDao.findActive(LocalDate.now()).size());
    }

    // ---------- Seed consistency ----------
    @Test
    void seedInvoicesConsistentWithDiscountRules() throws Exception {
        List<String> problems = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement()) {
            Map<Integer, Long> spent = new HashMap<>();
            Map<Integer, Long> pts = new HashMap<>();
            int n = 0;
            try (ResultSet rs = st.executeQuery("SELECT i.*, (SELECT COALESCE(SUM(subtotal),0) FROM invoice_items ii WHERE ii.invoice_id=i.id) AS items_sum "
                    + "FROM invoices i ORDER BY created_at, id")) {
                while (rs.next()) {
                    n++;
                    String code = rs.getString("invoice_code");
                    long sub = rs.getLong("subtotal_amount"), promo = rs.getLong("promo_discount"), tier = rs.getLong("tier_discount"),
                            man = rs.getLong("manual_discount"), pd = rs.getLong("points_discount"), tot = rs.getLong("total_amount");
                    int used = rs.getInt("points_used"), earned = rs.getInt("points_earned");
                    Integer cid = (Integer) rs.getObject("customer_id");
                    if (rs.getLong("items_sum") != sub) problems.add(code + " items_sum " + rs.getLong("items_sum") + " != subtotal " + sub);
                    if (sub - promo - tier - man - pd != tot) problems.add(code + " subtotal-discounts != total");
                    if (pd != used * 100L) problems.add(code + " points_discount != used*100");
                    if (tot < 0) problems.add(code + " negative total");
                    if (cid == null) {
                        if (tier != 0 || used != 0 || earned != 0) problems.add(code + " walk-in has tier/points");
                    } else {
                        long before = spent.getOrDefault(cid, 0L);
                        long expTier = (sub - promo) * LoyaltyTier.fromTotalSpent(before).getDiscountPercent() / 100;
                        if (tier != expTier) problems.add(code + " tier " + tier + " expected " + expTier + " (spent before " + before + ")");
                        if (earned != tot / 10_000) problems.add(code + " earned " + earned + " expected " + tot / 10_000);
                        spent.merge(cid, tot, Long::sum);
                        pts.merge(cid, (long) earned - used, Long::sum);
                    }
                }
            }
            try (ResultSet rs = st.executeQuery("SELECT id, customer_code, loyalty_points, total_spent FROM customers")) {
                while (rs.next()) {
                    int id = rs.getInt(1);
                    if (rs.getLong(4) != spent.getOrDefault(id, 0L)) problems.add(rs.getString(2) + " total_spent " + rs.getLong(4) + " != sum " + spent.getOrDefault(id, 0L));
                    if (rs.getLong(3) != pts.getOrDefault(id, 0L)) problems.add(rs.getString(2) + " points " + rs.getLong(3) + " != earned-used " + pts.getOrDefault(id, 0L));
                }
            }
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM products WHERE stock_quantity < 0")) {
                rs.next();
                if (rs.getInt(1) > 0) problems.add("negative stock rows");
            }
            System.out.println("FACT seed invoices checked = " + n);
        }
        problems.forEach(p -> System.out.println("FACT seed problem: " + p));
        assertTrue(problems.isEmpty(), "seed inconsistencies: " + problems.size());
    }

    // ---------- XLSX ----------
    @Test
    void xlsxExport() throws Exception {
        XlsxWriter w = new XlsxWriter();
        XlsxWriter.Sheet s = w.addSheet("Doanh thu");
        s.header("Mã", "Tên sản phẩm", "Số lượng", "Doanh thu");
        s.row("SP001", "Giày <Nike> & \"Air\"", 3, 2_550_000L);
        s.row("SP002", "Dép Biti's", 12, 1_200_000L);
        s.row("LIFT", "double value", 0.4567, 1.25d);
        s.columnWidths(10, 30, 10, 15);
        Path out = Paths.get(System.getProperty("verify.xlsx", "/tmp/verify_export.xlsx"));
        w.write(out);
        assertTrue(Files.size(out) > 0);
        System.out.println("FACT xlsx written " + out);
    }
}
