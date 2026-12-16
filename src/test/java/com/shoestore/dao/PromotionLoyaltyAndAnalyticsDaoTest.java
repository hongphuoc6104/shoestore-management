package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.config.DatabaseInitializer;
import com.shoestore.model.Customer;
import com.shoestore.model.Invoice;
import com.shoestore.model.InvoiceItem;
import com.shoestore.model.Product;
import com.shoestore.model.Promotion;
import com.shoestore.model.User;
import com.shoestore.service.AprioriService;
import com.shoestore.service.LoyaltyTier;
import com.shoestore.service.RestockService;
import com.shoestore.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromotionLoyaltyAndAnalyticsDaoTest {
    private Path previousDbPath;

    @BeforeEach
    void setup(@TempDir Path tempDir) {
        previousDbPath = DatabaseConnection.getDatabasePath();
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(tempDir.resolve("promo_loyalty_test.db"));
        DatabaseInitializer.initialize();
    }

    @AfterEach
    void teardown() {
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(previousDbPath);
    }

    @Test
    void promotionCrudDateFilteringAndBarcodeLookup() {
        User admin = UserDao.authenticate("admin", "123456");
        assertNotNull(admin);
        SessionManager.setCurrentUser(admin);

        LocalDate today = LocalDate.now();
        Promotion p = Promotion.productPercent("Flash Sale SP001", 1, 20, today, today.plusDays(3));
        assertTrue(PromotionDao.insert(p));
        assertTrue(p.getId() > 0);
        assertNotNull(PromotionDao.findById(p.getId()));
        assertTrue(PromotionDao.findActive(today).stream().anyMatch(x -> x.getId() == p.getId()));
        assertFalse(PromotionDao.findActive(today.minusDays(1)).stream().anyMatch(x -> x.getId() == p.getId()));

        assertTrue(PromotionDao.setActive(p.getId(), false));
        assertFalse(PromotionDao.findActive(today).stream().anyMatch(x -> x.getId() == p.getId()));

        p.setActive(true);
        p.setPercent(25);
        assertTrue(PromotionDao.update(p));
        assertEquals(25, PromotionDao.findById(p.getId()).getPercent());
        assertTrue(PromotionDao.delete(p.getId()));
        assertNull(PromotionDao.findById(p.getId()));

        // Validation guards
        assertThrows(IllegalArgumentException.class, () ->
                PromotionDao.insert(Promotion.productPercent("Bad %", 1, 0, today, today)));
        assertThrows(IllegalArgumentException.class, () ->
                PromotionDao.insert(Promotion.buyXGetY("Bad XY", 1, 2, 0, today, today)));
        assertThrows(IllegalArgumentException.class, () ->
                PromotionDao.insert(Promotion.invoicePercent("Bad dates", 10, 0, today.plusDays(2), today)));

        // Barcode lookup + uniqueness + non-ASCII rejection
        Product p1 = ProductDao.findById(1);
        assertNotNull(p1.getBarcode());
        assertEquals(1, ProductDao.findByCodeOrBarcode(p1.getBarcode()).getId());
        assertEquals(1, ProductDao.findByCodeOrBarcode("sp001").getId());
        assertNull(ProductDao.findByCodeOrBarcode("NOT-EXIST-999"));

        Product custom = new Product("SP990", "Barcode Test Shoe", 1, "Nike", 42, "Đen", 500_000L, 900_000L, 10, "Đang kinh doanh");
        custom.setBarcode("BAR-990-OK");
        custom.setReorderLevel(8);
        assertTrue(ProductDao.insert(custom));
        assertEquals(custom.getId(), ProductDao.findByCodeOrBarcode("bar-990-ok").getId());
        assertEquals(8, ProductDao.findById(custom.getId()).getReorderLevel());

        Product dupBarcode = new Product("SP991", "Dup Barcode", 1, "Nike", 42, "Đen", 500_000L, 900_000L, 5, "Đang kinh doanh");
        dupBarcode.setBarcode("BAR-990-OK");
        assertThrows(IllegalStateException.class, () -> ProductDao.insert(dupBarcode));

        Product nonAscii = new Product("SP992", "Bad Barcode", 1, "Nike", 42, "Đen", 500_000L, 900_000L, 5, "Đang kinh doanh");
        nonAscii.setBarcode("MÃ_CÓ_DẤU");
        assertThrows(IllegalArgumentException.class, () -> ProductDao.insert(nonAscii));
    }

    @Test
    void invoiceTransactionPersistsDiscountBreakdownUpdatesCustomerAndRollsBackOnInsufficientPoints() throws Exception {
        User admin = UserDao.authenticate("admin", "123456");
        SessionManager.setCurrentUser(admin);

        // Clean promotions so our numbers are exact; create a dedicated test product + BAC customer
        for (Promotion existing : PromotionDao.findAll()) {
            PromotionDao.delete(existing.getId());
        }
        Product prod = new Product("SP980", "Test Runner", 1, "Nike", 42, "Trắng", 600_000L, 1_000_000L, 20, "Đang kinh doanh");
        assertTrue(ProductDao.insert(prod));

        LocalDate today = LocalDate.now();
        assertTrue(PromotionDao.insert(Promotion.productPercent("Giảm 10% SP980", prod.getId(), 10, today.minusDays(1), today.plusDays(1))));

        Customer cust = new Customer("KH980", "Khách Test Hạng Bạc", "0918887766", "TP.HCM");
        assertTrue(CustomerDao.insert(cust));
        setCustomerLoyalty(cust.getId(), 500, 6_000_000L); // BAC (3%), 500 pts = 50,000đ

        // Buy 2 x 1,000,000 = 2,000,000:
        // promo 10% = 200,000 -> 1,800,000; BAC 3% = 54,000 -> 1,746,000; manual = 46,000 -> 1,700,000;
        // redeem 300 pts = 30,000 -> payable = 1,670,000; earn = floor(1,670,000 / 10,000) = 167 pts
        Invoice inv = new Invoice(0, null, cust.getId(), null, admin.getEmployeeId(), null, null, 0L, 1_700_000L, 0L);
        List<InvoiceItem> items = List.of(
                new InvoiceItem(prod.getId(), prod.getProductCode(), prod.getName(), 42, "Trắng", 2, 1_000_000L, 2_000_000L)
        );
        int invoiceId = InvoiceDao.createInvoice(inv, items, 46_000L, 300);
        assertTrue(invoiceId > 0);
        assertEquals(2_000_000L, inv.getSubtotalAmount());
        assertEquals(200_000L, inv.getPromoDiscount());
        assertEquals(54_000L, inv.getTierDiscount());
        assertEquals(46_000L, inv.getManualDiscount());
        assertEquals(30_000L, inv.getPointsDiscount());
        assertEquals(300, inv.getPointsUsed());
        assertEquals(167, inv.getPointsEarned());
        assertEquals(1_670_000L, inv.getTotalAmount());
        assertEquals(30_000L, inv.getChangeAmount());

        Customer updated = CustomerDao.findById(cust.getId());
        assertEquals(500 - 300 + 167, updated.getLoyaltyPoints()); // 367
        assertEquals(6_000_000L + 1_670_000L, updated.getTotalSpent());
        assertEquals(LoyaltyTier.BAC, updated.getTier());
        assertEquals(18, ProductDao.findById(prod.getId()).getStockQuantity());

        // Customer Dao update must preserve loyalty_points and total_spent
        updated.setAddress("Quận 1, TP.HCM");
        updated.setLoyaltyPoints(0);
        updated.setTotalSpent(0L);
        assertTrue(CustomerDao.update(updated));
        Customer reloaded = CustomerDao.findById(cust.getId());
        assertEquals(367, reloaded.getLoyaltyPoints());
        assertEquals(7_670_000L, reloaded.getTotalSpent());

        // Insufficient points (requesting 999 > 367) rolls back stock & invoice
        Invoice badPoints = new Invoice(0, null, cust.getId(), null, admin.getEmployeeId(), null, null, 0L, 2_000_000L, 0L);
        assertThrows(IllegalStateException.class, () ->
                InvoiceDao.createInvoice(badPoints, List.of(
                        new InvoiceItem(prod.getId(), prod.getProductCode(), prod.getName(), 42, "Trắng", 1, 1_000_000L, 1_000_000L)
                ), 0L, 999));
        assertEquals(18, ProductDao.findById(prod.getId()).getStockQuantity());
        assertEquals(367, CustomerDao.findById(cust.getId()).getLoyaltyPoints());

        // Customer role cannot pass manualDiscount > 0
        User buyer = UserDao.authenticate("khachhang", "123456");
        SessionManager.setCurrentUser(buyer);
        Invoice spoofManual = new Invoice(0, null, buyer.getCustomerId(), null, 0, null, null, 0L, 2_000_000L, 0L);
        assertThrows(IllegalStateException.class, () ->
                InvoiceDao.createInvoice(spoofManual, List.of(
                        new InvoiceItem(prod.getId(), prod.getProductCode(), prod.getName(), 42, "Trắng", 1, 1_000_000L, 1_000_000L)
                ), 10_000L, 0));
    }

    @Test
    void concurrentPointRedemptionsNeverDriveCustomerPointsNegative() throws Exception {
        User admin = UserDao.authenticate("admin", "123456");
        SessionManager.setCurrentUser(admin);

        Product prod = new Product("SP985", "Race Test Shoe", 1, "Nike", 42, "Đen", 500_000L, 1_000_000L, 20, "Đang kinh doanh");
        assertTrue(ProductDao.insert(prod));

        Customer cust = new Customer("KH985", "Khách Đua Điểm", "0918887700", "TP.HCM");
        assertTrue(CustomerDao.insert(cust));
        setCustomerLoyalty(cust.getId(), 500, 0L); // 500 points total; each thread asks for 450 points

        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            Callable<Boolean> task = () -> {
                ready.countDown();
                start.await();
                try {
                    Invoice inv = new Invoice(0, "HDRACE" + idx, cust.getId(), null, admin.getEmployeeId(), null, null,
                            1_000_000L, 1_000_000L, 0L);
                    InvoiceItem item = new InvoiceItem(prod.getId(), prod.getProductCode(), prod.getName(),
                            42, "Đen", 1, 1_000_000L, 1_000_000L);
                    InvoiceDao.createInvoice(inv, List.of(item), 0L, 450);
                    return true;
                } catch (IllegalStateException exception) {
                    return false;
                }
            };
            futures.add(pool.submit(task));
        }

        ready.await();
        start.countDown();
        int successes = 0;
        for (Future<Boolean> f : futures) {
            if (Boolean.TRUE.equals(f.get())) {
                successes++;
            }
        }
        pool.shutdownNow();

        assertEquals(1, successes);
        assertEquals(19, ProductDao.findById(prod.getId()).getStockQuantity());
        assertTrue(CustomerDao.findById(cust.getId()).getLoyaltyPoints() >= 0);
    }

    @Test
    void seededDatabaseYieldsNonEmptyAprioriRulesAndRestockSuggestions() {
        User admin = UserDao.authenticate("admin", "123456");
        SessionManager.setCurrentUser(admin);

        List<AprioriService.AssociationRule> rules = AprioriService.rulesFromDatabase();
        assertFalse(rules.isEmpty(), "Seeded database should yield Apriori rules at default 90d / 5% / 30%");

        List<RestockService.RestockSuggestion> restock = RestockService.suggestFromDatabase();
        assertFalse(restock.isEmpty(), "Seeded database should yield restock suggestions");
    }

    private static void setCustomerLoyalty(int customerId, int points, long spent) throws Exception {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE customers SET loyalty_points = ?, total_spent = ? WHERE id = ?")) {
            ps.setInt(1, points);
            ps.setLong(2, spent);
            ps.setInt(3, customerId);
            ps.executeUpdate();
        }
    }
}
