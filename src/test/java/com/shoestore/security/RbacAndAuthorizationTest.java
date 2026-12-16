package com.shoestore.security;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.config.DatabaseInitializer;
import com.shoestore.dao.ActivityLogDao;
import com.shoestore.dao.AnalyticsDao;
import com.shoestore.dao.CategoryDao;
import com.shoestore.dao.CustomerDao;
import com.shoestore.dao.EmployeeDao;
import com.shoestore.dao.InvoiceDao;
import com.shoestore.dao.ProductDao;
import com.shoestore.dao.PromotionDao;
import com.shoestore.dao.StatisticsDao;
import com.shoestore.dao.StockImportDao;
import com.shoestore.dao.UserDao;
import com.shoestore.model.Category;
import com.shoestore.model.Customer;
import com.shoestore.model.Employee;
import com.shoestore.model.Invoice;
import com.shoestore.model.InvoiceItem;
import com.shoestore.model.Product;
import com.shoestore.model.Promotion;
import com.shoestore.model.StockImport;
import com.shoestore.model.StockImportItem;
import com.shoestore.model.User;
import com.shoestore.service.AprioriService;
import com.shoestore.service.RestockService;
import com.shoestore.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RbacAndAuthorizationTest {
    private Path previousDbPath;

    @BeforeEach
    void setup(@TempDir Path tempDir) {
        previousDbPath = DatabaseConnection.getDatabasePath();
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(tempDir.resolve("rbac_test.db"));
        DatabaseInitializer.initialize();
    }

    @AfterEach
    void teardown() {
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(previousDbPath);
    }

    @Test
    void unauthenticatedSessionCannotMutateButAllowsReadsAndSelfRegistration() {
        assertFalse(UserDao.findAll().isEmpty());
        assertFalse(ProductDao.findAll().isEmpty());
        assertFalse(CategoryDao.findAll().isEmpty());
        assertTrue(StatisticsDao.getRevenueSummary().getTotalInvoices() >= 10);

        Product p1 = ProductDao.findById(1);
        assertNotNull(p1);

        assertThrows(IllegalStateException.class, () ->
                ProductDao.insert(new Product("SP900", "Unauth", 1, "Nike", 40, "Đen", 100, 200, 1, "Đang kinh doanh")));
        assertThrows(IllegalStateException.class, () ->
                CategoryDao.insert(new Category("DM900", "Unauth", "Nike", "D")));
        assertThrows(IllegalStateException.class, () ->
                EmployeeDao.insert(new Employee("NV900", "Unauth", "0901234567", "HCM", "NV", "Đang làm việc")));
        assertThrows(IllegalStateException.class, () ->
                CustomerDao.insert(new Customer("KH900", "Unauth", "0901234567", "HCM")));
        assertThrows(IllegalStateException.class, () ->
                StockImportDao.createStockImport(new StockImport(0, "PN900", 1, "", "NCC", "", 100),
                        List.of(new StockImportItem(1, "SP001", "A", 40, "Đen", 1, 100, 100))));
        assertThrows(IllegalStateException.class, () ->
                InvoiceDao.createInvoice(new Invoice(0, null, 2, null, 1, null, null, p1.getSellingPrice(), p1.getSellingPrice(), 0L),
                        List.of(new InvoiceItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), 1, p1.getSellingPrice(), p1.getSellingPrice()))));
        assertThrows(IllegalStateException.class, () ->
                UserDao.create("unauth_u", "123456", "ADMIN", 1, null));
        assertThrows(IllegalStateException.class, () -> UserDao.setActive(1, false));
        assertThrows(IllegalStateException.class, () -> UserDao.updatePassword(1, "hacked123"));

        User registered = UserDao.registerCustomerAccount("selfbuyer", "secret123", "Khách Tự Đăng Ký", "0912345699", "Q1, TP.HCM");
        assertNotNull(registered);
        assertNotNull(registered.getCustomerId());
    }

    @Test
    void staffCannotPerformAdminOperations() {
        User staff = UserDao.authenticate("staff", "123456");
        assertNotNull(staff);
        SessionManager.setCurrentUser(staff);

        assertThrows(IllegalStateException.class, () ->
                ProductDao.insert(new Product("SP901", "StaffProd", 1, "Nike", 40, "Đen", 100, 200, 1, "Đang kinh doanh")));
        assertThrows(IllegalStateException.class, () ->
                CategoryDao.insert(new Category("DM901", "StaffCat", "Nike", "D")));
        assertThrows(IllegalStateException.class, () ->
                EmployeeDao.insert(new Employee("NV901", "StaffEmp", "0901234567", "HCM", "NV", "Đang làm việc")));
        assertThrows(IllegalStateException.class, () ->
                StockImportDao.createStockImport(new StockImport(0, "PN901", staff.getEmployeeId(), "", "NCC", "", 100),
                        List.of(new StockImportItem(1, "SP001", "A", 40, "Đen", 1, 100, 100))));
        assertThrows(IllegalStateException.class, () ->
                UserDao.create("staff_bad", "123456", "STAFF", 1, null));
        assertThrows(IllegalStateException.class, () -> UserDao.setActive(1, false));

        // Admin-only analytics & promotions management blocked for STAFF
        LocalDate today = LocalDate.now();
        assertThrows(IllegalStateException.class, () -> AnalyticsDao.transactions(today.minusDays(30), today));
        assertThrows(IllegalStateException.class, () -> AnalyticsDao.soldQuantities(30, today));
        assertThrows(IllegalStateException.class, RestockService::suggestFromDatabase);
        assertThrows(IllegalStateException.class, PromotionDao::findAll);
        assertThrows(IllegalStateException.class, () ->
                PromotionDao.insert(Promotion.invoicePercent("StaffPromo", 10, 1_000_000L, today, today.plusDays(7))));
        // POS active promotions & cross-sell rules remain available to STAFF
        assertNotNull(PromotionDao.findActive(today));
        assertNotNull(AprioriService.rulesFromDatabase());

        Customer staffCust = new Customer("KH901", "Khách Của Staff", "0934567890", "HCM");
        assertTrue(CustomerDao.insert(staffCust));
        assertThrows(IllegalStateException.class, () -> CustomerDao.delete(staffCust.getId()));
        assertFalse(CustomerDao.findAll().isEmpty());

        // STAFF cannot spoof another employee's ID on POS invoice
        Product p1 = ProductDao.findById(1);
        Invoice staffInv = new Invoice(0, null, null, null, 1, null, null, p1.getSellingPrice(), p1.getSellingPrice(), 0L);
        InvoiceDao.createInvoice(staffInv, List.of(
                new InvoiceItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), 1, p1.getSellingPrice(), p1.getSellingPrice())));
        assertEquals(staff.getEmployeeId(), staffInv.getEmployeeId());
    }

    @Test
    void customerIsIsolatedToOwnOrdersAndProfile() {
        int otherInvoiceId = InvoiceDao.findAll().stream()
                .filter(inv -> !Objects.equals(inv.getCustomerId(), 2))
                .mapToInt(Invoice::getId)
                .findFirst()
                .orElseThrow();

        User customer = UserDao.authenticate("khachhang", "123456");
        assertNotNull(customer);
        SessionManager.setCurrentUser(customer);

        LocalDate today = LocalDate.now();
        assertThrows(IllegalStateException.class, EmployeeDao::findAll);
        assertThrows(IllegalStateException.class, StockImportDao::findAll);
        assertThrows(IllegalStateException.class, UserDao::findAll);
        assertThrows(IllegalStateException.class, CustomerDao::findAll);
        assertThrows(IllegalStateException.class, InvoiceDao::findAll);
        assertThrows(IllegalStateException.class, StatisticsDao::getRevenueSummary);
        assertThrows(IllegalStateException.class, ActivityLogDao::getStats);
        assertThrows(IllegalStateException.class, () -> AnalyticsDao.transactions(today.minusDays(30), today));
        assertThrows(IllegalStateException.class, () -> AnalyticsDao.soldQuantities(30, today));
        assertThrows(IllegalStateException.class, RestockService::suggestFromDatabase);
        assertThrows(IllegalStateException.class, AprioriService::rulesFromDatabase);
        assertThrows(IllegalStateException.class, PromotionDao::findAll);
        assertThrows(IllegalStateException.class, () ->
                PromotionDao.insert(Promotion.invoicePercent("CustPromo", 10, 500_000L, today, today.plusDays(5))));

        assertThrows(IllegalStateException.class, () -> CustomerDao.findById(3));
        assertThrows(IllegalStateException.class, () -> CustomerDao.updateOwnProfile(3, "Hack", "0901234567", "Hack"));
        assertThrows(IllegalStateException.class, () -> InvoiceDao.findByCustomerId(3));
        assertThrows(IllegalStateException.class, () -> InvoiceDao.findItemsByInvoiceId(otherInvoiceId));
        assertThrows(IllegalStateException.class, () -> UserDao.updatePassword(1, "hacked123"));

        assertNotNull(CustomerDao.findById(2));
        List<Invoice> ownOrders = InvoiceDao.findByCustomerId(2);
        assertFalse(ownOrders.isEmpty());
        assertFalse(InvoiceDao.findItemsByInvoiceId(ownOrders.get(0).getId()).isEmpty());
        assertNotNull(PromotionDao.findActive(today));
        assertTrue(CustomerDao.updateOwnProfile(2, "Nguyễn Văn An Updated", "0912345678", "Hà Nội"));
        assertEquals("Nguyễn Văn An Updated", SessionManager.getCurrentUser().getEmployeeName());
        assertTrue(UserDao.updatePassword(customer.getId(), "newpass123"));
        assertFalse(ActivityLogDao.search("khachhang", null, null, "CUSTOMER").isEmpty());
        assertTrue(ActivityLogDao.findAll().stream().allMatch(log -> Objects.equals(log.getUserId(), customer.getId())));
    }
}
