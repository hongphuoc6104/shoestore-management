package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.config.DatabaseInitializer;
import com.shoestore.model.Category;
import com.shoestore.model.Customer;
import com.shoestore.model.Employee;
import com.shoestore.model.Invoice;
import com.shoestore.model.InvoiceItem;
import com.shoestore.model.Product;
import com.shoestore.model.RevenueSummary;
import com.shoestore.model.StockImport;
import com.shoestore.model.StockImportItem;
import com.shoestore.model.User;
import com.shoestore.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchLikeEscapingAndCrudTest {
    private Path previousDbPath;

    @BeforeEach
    void setup(@TempDir Path tempDir) {
        previousDbPath = DatabaseConnection.getDatabasePath();
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(tempDir.resolve("search_crud_test.db"));
        DatabaseInitializer.initialize();
    }

    @AfterEach
    void teardown() {
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(previousDbPath);
    }

    @Test
    void likeSearchEscapesPercentAndUnderscoreAcrossAllDaos() {
        User admin = UserDao.authenticate("admin", "123456");
        assertNotNull(admin);
        SessionManager.setCurrentUser(admin);

        assertTrue(ProductDao.search("%").isEmpty());
        assertTrue(ProductDao.search("_").isEmpty());
        assertTrue(CategoryDao.search("%").isEmpty());
        assertTrue(CustomerDao.search("%").isEmpty());
        assertTrue(EmployeeDao.search("%").isEmpty());
        assertTrue(InvoiceDao.search("%").isEmpty());
        assertTrue(StockImportDao.search("%").isEmpty());
        assertTrue(ActivityLogDao.search("100%_none", null, null, null).isEmpty());

        Product specialProduct = new Product("SP950", "Giày Da 100%_Special", 1, "Nike", 41, "Đen", 1000000, 1500000, 5, "Đang kinh doanh");
        assertTrue(ProductDao.insert(specialProduct));
        List<Product> foundProducts = ProductDao.search("100%_special");
        assertEquals(1, foundProducts.size());
        assertEquals("SP950", foundProducts.get(0).getProductCode());

        assertTrue(CategoryDao.insert(new Category("DM950", "Danh mục 50%_Test", "Nike", "Desc")));
        assertEquals(1, CategoryDao.search("50%_test").size());

        assertTrue(CustomerDao.insert(new Customer("KH950", "Khách_VIP%Test", "0911122233", "HCM")));
        assertEquals(1, CustomerDao.search("VIP%Test").size());

        assertTrue(EmployeeDao.insert(new Employee("NV950", "Nhân_Viên%Test", "0911122244", "HCM", "Thu ngân", "Đang làm việc")));
        assertEquals(1, EmployeeDao.search("Viên%Test").size());

        assertTrue(StockImportDao.createStockImport(
                new StockImport(0, "PN950", admin.getEmployeeId(), "", "NCC_100%_Test", "", 1000000L),
                List.of(new StockImportItem(specialProduct.getId(), "SP950", specialProduct.getName(), 41, "Đen", 1, 1000000L, 1000000L))
        ) > 0);
        assertEquals(1, StockImportDao.search("NCC_100%").size());

        assertFalse(ActivityLogDao.search("100%_Special", null, null, null).isEmpty());

        // Unicode LOWER() Vietnamese diacritics + barcode search + walk-in search
        assertFalse(ProductDao.search("đen").isEmpty());
        assertFalse(EmployeeDao.search("đặng").isEmpty());
        assertFalse(CustomerDao.search("điện biên phủ").isEmpty());
        assertFalse(InvoiceDao.search("vãng lai").isEmpty());
        assertFalse(ProductDao.search(ProductDao.findById(1).getBarcode()).isEmpty());

        // Clearing barcode to "" on update regenerates default barcode
        specialProduct.setBarcode("");
        assertTrue(ProductDao.update(specialProduct));
        assertEquals(DatabaseInitializer.defaultBarcode(specialProduct.getId()),
                ProductDao.findById(specialProduct.getId()).getBarcode());
    }

    @Test
    void duplicateKeysAndForeignKeyDeleteGuardsAreEnforced() {
        User admin = UserDao.authenticate("admin", "123456");
        assertNotNull(admin);
        SessionManager.setCurrentUser(admin);

        assertThrows(IllegalStateException.class, () ->
                ProductDao.insert(new Product("sp001", "Dup SKU", 1, "Nike", 41, "Đen", 1000, 2000, 1, "Đang kinh doanh")));
        assertThrows(IllegalStateException.class, () ->
                CategoryDao.insert(new Category("dm001", "Dup Cat", "Nike", "D")));
        assertThrows(IllegalStateException.class, () ->
                CustomerDao.insert(new Customer("kh001", "Dup Cust", "0912345678", "HCM")));
        assertThrows(IllegalStateException.class, () ->
                EmployeeDao.insert(new Employee("nv001", "Dup Emp", "0912345678", "HCM", "NV", "Đang làm việc")));
        assertThrows(IllegalStateException.class, () ->
                UserDao.create("ADMIN", "123456", "STAFF", 4, null));

        assertThrows(IllegalStateException.class, () -> CategoryDao.delete(1));
        assertThrows(IllegalStateException.class, () -> ProductDao.delete(1));
        assertThrows(IllegalStateException.class, () -> CustomerDao.delete(2));
        assertThrows(IllegalStateException.class, () -> EmployeeDao.delete(2));

        Category unusedCat = new Category(null, "Danh mục tạm", "Test", "Desc");
        assertTrue(CategoryDao.insert(unusedCat));
        assertTrue(CategoryDao.delete(unusedCat.getId()));
    }

    @Test
    void statisticsSummaryAggregatesNewInvoiceInSingleReadSnapshot() {
        User staff = UserDao.authenticate("staff", "123456");
        assertNotNull(staff);
        SessionManager.setCurrentUser(staff);

        RevenueSummary before = StatisticsDao.getRevenueSummary();
        Product p1 = ProductDao.findById(1);
        assertNotNull(p1);
        long grossAmount = p1.getSellingPrice() * 2L;
        Invoice created = new Invoice(0, null, 2, null, staff.getEmployeeId(), null, null, grossAmount, grossAmount, 0L);
        InvoiceDao.createInvoice(
                created,
                List.of(new InvoiceItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), 2, p1.getSellingPrice(), grossAmount))
        );
        long payable = created.getTotalAmount();
        assertTrue(payable > 0 && payable <= grossAmount);

        RevenueSummary after = StatisticsDao.getRevenueSummary();
        assertEquals(before.getTotalInvoices() + 1, after.getTotalInvoices());
        assertEquals(before.getTotalRevenue() + payable, after.getTotalRevenue());
        assertEquals(before.getTodayRevenue() + payable, after.getTodayRevenue());
        assertEquals(before.getMonthRevenue() + payable, after.getMonthRevenue());
    }
}
