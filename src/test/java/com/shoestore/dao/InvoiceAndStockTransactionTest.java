package com.shoestore.dao;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.config.DatabaseInitializer;
import com.shoestore.model.Invoice;
import com.shoestore.model.InvoiceItem;
import com.shoestore.model.Product;
import com.shoestore.model.StockImport;
import com.shoestore.model.StockImportItem;
import com.shoestore.model.User;
import com.shoestore.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoiceAndStockTransactionTest {
    private Path previousDbPath;

    @BeforeEach
    void setup(@TempDir Path tempDir) {
        previousDbPath = DatabaseConnection.getDatabasePath();
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(tempDir.resolve("tx_test.db"));
        DatabaseInitializer.initialize();
    }

    @AfterEach
    void teardown() {
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(previousDbPath);
    }

    @Test
    void invoiceRejectsInvalidTotalsOverflowUnderpaymentOversellAndDiscontinuedProducts() {
        User staff = UserDao.authenticate("staff", "123456");
        assertNotNull(staff);
        SessionManager.setCurrentUser(staff);

        Product p1 = ProductDao.findById(1);
        assertNotNull(p1);
        int stockBefore = p1.getStockQuantity();
        int invoicesBefore = InvoiceDao.findAll().size();

        assertThrows(IllegalArgumentException.class, () ->
                InvoiceDao.createInvoice(new Invoice(0, null, 1, null, staff.getEmployeeId(), null, null, 0L, 0L, 0L), List.of()));

        assertThrows(IllegalArgumentException.class, () ->
                InvoiceDao.createInvoice(new Invoice(0, null, 1, null, staff.getEmployeeId(), null, null, 0L, 0L, 0L),
                        List.of(new InvoiceItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), 0, p1.getSellingPrice(), 0L))));

        assertThrows(IllegalArgumentException.class, () ->
                InvoiceDao.createInvoice(new Invoice(0, null, 1, null, staff.getEmployeeId(), null, null, 0L, 0L, 0L),
                        List.of(new InvoiceItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), 1, 0L, 0L))));

        assertThrows(IllegalArgumentException.class, () ->
                InvoiceDao.createInvoice(new Invoice(0, null, 1, null, staff.getEmployeeId(), null, null, 1000L, Long.MAX_VALUE, 0L),
                        List.of(new InvoiceItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), 2, Long.MAX_VALUE, 1000L))));

        assertThrows(IllegalArgumentException.class, () ->
                InvoiceDao.createInvoice(new Invoice(0, null, 1, null, staff.getEmployeeId(), null, null, 1000L, 1000L, 0L),
                        List.of(new InvoiceItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), 1, p1.getSellingPrice(), p1.getSellingPrice()))));

        long oversellTotal = (long) (stockBefore + 10) * p1.getSellingPrice();
        assertThrows(IllegalStateException.class, () ->
                InvoiceDao.createInvoice(new Invoice(0, null, 1, null, staff.getEmployeeId(), null, null, oversellTotal, oversellTotal, 0L),
                        List.of(new InvoiceItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), stockBefore + 10, p1.getSellingPrice(), oversellTotal))));

        assertEquals(stockBefore, ProductDao.findById(1).getStockQuantity());
        assertEquals(invoicesBefore, InvoiceDao.findAll().size());

        User admin = UserDao.authenticate("admin", "123456");
        assertNotNull(admin);
        SessionManager.setCurrentUser(admin);
        p1.setStatus("Ngừng kinh doanh");
        assertTrue(ProductDao.update(p1));
        assertThrows(IllegalStateException.class, () ->
                InvoiceDao.createInvoice(new Invoice(0, null, 1, null, admin.getEmployeeId(), null, null, p1.getSellingPrice(), p1.getSellingPrice(), 0L),
                        List.of(new InvoiceItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), 1, p1.getSellingPrice(), p1.getSellingPrice()))));
    }

    @Test
    void customerOrderBlocksPriceSpoofingAndDeductsStockAtomically() {
        User buyer = UserDao.authenticate("khachhang", "123456");
        assertNotNull(buyer);
        SessionManager.setCurrentUser(buyer);

        Product p2 = ProductDao.findById(2);
        assertNotNull(p2);
        int stockBefore = p2.getStockQuantity();

        assertThrows(IllegalArgumentException.class, () ->
                InvoiceDao.createInvoice(new Invoice(0, null, buyer.getCustomerId(), null, 1, null, null, 1L, 1L, 0L),
                        List.of(new InvoiceItem(2, p2.getProductCode(), p2.getName(), p2.getSize(), p2.getColor(), 1, 1L, 1L))));

        long total = p2.getSellingPrice() * 2L;
        int createdId = InvoiceDao.createInvoice(
                new Invoice(0, null, buyer.getCustomerId(), null, 0, null, null, total, total, 0L),
                List.of(new InvoiceItem(2, p2.getProductCode(), p2.getName(), p2.getSize(), p2.getColor(), 2, p2.getSellingPrice(), total))
        );
        assertTrue(createdId > 0);
        assertEquals(stockBefore - 2, ProductDao.findById(2).getStockQuantity());
    }

    @Test
    void stockImportUpdatesStockAndRollsBackOnOverflowOrInvalidPrice() {
        User admin = UserDao.authenticate("admin", "123456");
        assertNotNull(admin);
        SessionManager.setCurrentUser(admin);

        Product p1 = ProductDao.findById(1);
        assertNotNull(p1);
        int before = p1.getStockQuantity();

        assertThrows(IllegalArgumentException.class, () ->
                StockImportDao.createStockImport(new StockImport(0, null, admin.getEmployeeId(), "", "NCC", "", 0L),
                        List.of(new StockImportItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), 5, 0L, 0L))));

        assertThrows(IllegalArgumentException.class, () ->
                StockImportDao.createStockImport(new StockImport(0, null, admin.getEmployeeId(), "", "NCC", "", 100L),
                        List.of(new StockImportItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), Integer.MAX_VALUE, 1L, Integer.MAX_VALUE))));

        assertEquals(before, ProductDao.findById(1).getStockQuantity());

        long newPrice = 710000L;
        int importId = StockImportDao.createStockImport(
                new StockImport(0, null, admin.getEmployeeId(), "", "NCC Test", "", newPrice * 5L),
                List.of(new StockImportItem(1, p1.getProductCode(), p1.getName(), p1.getSize(), p1.getColor(), 5, newPrice, newPrice * 5L))
        );
        assertTrue(importId > 0);
        Product after = ProductDao.findById(1);
        assertEquals(before + 5, after.getStockQuantity());
        assertEquals(newPrice, after.getImportPrice());
    }

    @Test
    void concurrentCheckoutsNeverOversellLimitedStock() throws Exception {
        User staff = UserDao.authenticate("staff", "123456");
        assertNotNull(staff);
        SessionManager.setCurrentUser(staff);

        Product p11 = ProductDao.findById(11);
        assertNotNull(p11);
        assertEquals(2, p11.getStockQuantity());
        int invoicesBefore = InvoiceDao.findAll().size();

        int threadCount = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int idx = i;
            Callable<Boolean> task = () -> {
                ready.countDown();
                start.await();
                try {
                    Invoice inv = new Invoice(0, "HDC" + idx, 1, null, staff.getEmployeeId(), null, null,
                            p11.getSellingPrice(), p11.getSellingPrice(), 0L);
                    InvoiceItem item = new InvoiceItem(11, p11.getProductCode(), p11.getName(),
                            p11.getSize(), p11.getColor(), 1, p11.getSellingPrice(), p11.getSellingPrice());
                    InvoiceDao.createInvoice(inv, List.of(item));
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
        for (Future<Boolean> future : futures) {
            if (Boolean.TRUE.equals(future.get())) {
                successes++;
            }
        }
        pool.shutdownNow();

        assertEquals(2, successes);
        assertEquals(0, ProductDao.findById(11).getStockQuantity());
        assertEquals(invoicesBefore + 2, InvoiceDao.findAll().size());
    }
}
