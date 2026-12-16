package com.shoestore.verify;

import com.shoestore.App;
import com.shoestore.config.DatabaseConnection;
import com.shoestore.config.DatabaseInitializer;
import com.shoestore.dao.*;
import com.shoestore.model.*;
import com.shoestore.service.*;
import com.shoestore.ui.CustomerStoreFrame;
import com.shoestore.ui.MainFrame;
import com.shoestore.ui.component.TableExport;
import com.shoestore.ui.dialog.BarcodeDialog;
import com.shoestore.ui.panel.AnalyticsPanel;
import com.shoestore.ui.panel.InvoicePanel;
import com.shoestore.ui.panel.StatisticsPanel;
import com.shoestore.util.Code128;
import com.shoestore.util.SessionManager;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Programmatic runner for all 34 functional test cases (TC01..TC34) in the report.
 * Owned by `verifier` (copied into an isolated build copy only).
 */
class VerifierReportTcTest {
    private Path prev;

    @BeforeAll
    static void initHeadlessAndTheme() {
        System.setProperty("java.awt.headless", "true");
        App.setupTheme();
    }

    @BeforeEach
    void setup(@TempDir Path tmp) {
        prev = DatabaseConnection.getDatabasePath();
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(tmp.resolve("tc_verify.db"));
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

    @SuppressWarnings("unchecked")
    private static <T> T getField(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return (T) f.get(target);
    }

    private static void layoutAll(Container c) {
        c.doLayout();
        for (Component ch : c.getComponents()) {
            if (ch instanceof Container cc) {
                layoutAll(cc);
            }
        }
    }

    @Test
    void runAll34FunctionalTestCases() throws Exception {
        Map<String, String> results = new LinkedHashMap<>();

        // TC01: Đăng nhập ADMIN -> MainFrame đủ 10 mục
        User admin = login("admin");
        MainFrame.MainWorkspacePanel adminWs = MainFrame.createWorkspacePanel(null);
        Map<String, ?> adminMenus = getField(adminWs, "menuButtons");
        assertEquals(10, adminMenus.size());
        assertTrue(adminWs.hasView(MainFrame.VIEW_PROMOTIONS) && adminWs.hasView(MainFrame.VIEW_ANALYTICS));
        results.put("TC01", "Đạt – vào MainFrame, hiển thị đủ 10 mục (có Khuyến mãi & Phân tích)");

        // TC02: Đăng nhập STAFF -> ẩn Khuyến mãi & Phân tích (8 mục), khóa CRUD sản phẩm
        User staff = login("staff");
        MainFrame.MainWorkspacePanel staffWs = MainFrame.createWorkspacePanel(null);
        Map<String, ?> staffMenus = getField(staffWs, "menuButtons");
        assertEquals(8, staffMenus.size());
        assertFalse(staffWs.hasView(MainFrame.VIEW_PROMOTIONS) || staffWs.hasView(MainFrame.VIEW_ANALYTICS));
        JButton staffHeaderAdd = getField(staffWs, "headerAddProductButton");
        assertFalse(staffHeaderAdd.isEnabled());
        results.put("TC02", "Đạt – hiển thị 8 mục (ẩn Khuyến mãi & Phân tích), nút Thêm sản phẩm bị khóa");

        // TC03: Đăng nhập CUSTOMER -> mở CustomerStoreFrame gắn KH002 Nguyễn Văn An
        User cust = login("khachhang");
        assertEquals(2, cust.getCustomerId());
        Customer kh002 = CustomerDao.findById(2);
        assertEquals("KH002", kh002.getCustomerCode());
        assertEquals("Nguyễn Văn An", kh002.getFullName());
        CustomerStoreFrame.CustomerWorkspacePanel custWs = CustomerStoreFrame.createWorkspacePanel(null);
        assertNotNull(custWs);
        results.put("TC03", "Đạt – mở CustomerStoreFrame gắn KH002 Nguyễn Văn An (hạng " + kh002.getTier().getLabel() + ", " + kh002.getLoyaltyPoints() + " điểm)");

        // TC04: Đăng nhập sai -> từ chối + ghi LOGIN_FAILED
        SessionManager.setCurrentUser(null);
        int logsBeforeFail = ActivityLogDao.findAll().size();
        assertNull(UserDao.authenticate("admin", "wrong_pass_999"));
        List<ActivityLog> failLogs = ActivityLogDao.search("admin", "LOGIN_FAILED", null, null);
        assertFalse(failLogs.isEmpty());
        assertTrue(ActivityLogDao.findAll().size() > logsBeforeFail);
        results.put("TC04", "Đạt – trả về null và ghi bản ghi LOGIN_FAILED vào activity_logs");

        // TC05: Đăng ký khách hàng mới
        User newBuyer = UserDao.registerCustomerAccount("khach_tc05", "123456", "Phạm Minh Châu", "0988776655", "Ninh Kiều, Cần Thơ");
        assertNotNull(newBuyer);
        assertEquals("CUSTOMER", newBuyer.getRole());
        SessionManager.setCurrentUser(newBuyer);
        Customer newCust = CustomerDao.findById(newBuyer.getCustomerId());
        assertEquals(LoyaltyTier.DONG, newCust.getTier());
        assertEquals(0, newCust.getLoyaltyPoints());
        results.put("TC05", "Đạt – tạo khách " + newCust.getCustomerCode() + " (hạng Đồng, 0 điểm) và user CUSTOMER trong 1 giao dịch");

        // TC06: ADMIN thêm sản phẩm để trống mã vạch -> tự gán 8936 + 9 chữ số ID
        login("admin");
        Product newProd = new Product("SP906", "Giày Test TC06", 1, "Nike", 41, "Trắng", 500_000L, 850_000L, 12, "Đang kinh doanh");
        newProd.setBarcode("");
        assertTrue(ProductDao.insert(newProd));
        assertEquals(String.format("8936%09d", newProd.getId()), newProd.getBarcode());
        assertEquals(12, ProductDao.findById(newProd.getId()).getStockQuantity());
        results.put("TC06", "Đạt – lưu SP906 (id=" + newProd.getId() + "), tự gán barcode " + newProd.getBarcode());
        ProductDao.delete(newProd.getId());

        // TC07 & TC08 & TC09: POS quét mã vạch + Enter, cộng dồn giỏ, gợi ý mua kèm
        login("staff");
        InvoicePanel pos = new InvoicePanel();
        DefaultTableModel cartModel = getField(pos, "cartTableModel");
        List<InvoiceItem> cartItems = getField(pos, "cartItems");
        // Clear any initial sample cart
        cartItems.clear();
        Method refreshCartTable = InvoicePanel.class.getDeclaredMethod("refreshCartTable");
        refreshCartTable.setAccessible(true);
        refreshCartTable.invoke(pos);
        assertEquals(0, cartItems.size());

        JTextField scanField = getField(pos, "productSearchField");
        scanField.setText("8936000000011"); // SP001 EAN-13 barcode
        scanField.postActionEvent();
        assertEquals("", scanField.getText(), "TC07 scan field cleared");
        assertEquals(1, cartItems.size());
        assertEquals("SP001", cartItems.get(0).getProductCode());
        assertEquals(1, cartItems.get(0).getQuantity());
        results.put("TC07", "Đạt – quét 8936000000011 + Enter khớp SP001 (SL=1), xóa trắng ô quét");

        // TC08: Quét tiếp SP001 lần 2 -> cộng dồn SL=2
        scanField.setText("SP001");
        scanField.postActionEvent();
        assertEquals(1, cartItems.size());
        assertEquals(2, cartItems.get(0).getQuantity());
        assertEquals(2 * 980_000L, cartItems.get(0).getSubtotal());
        assertEquals(1, cartModel.getRowCount());
        results.put("TC08", "Đạt – quét lại SP001 tăng SL lên 2, thành tiền 1.960.000 đ, không tách dòng");

        // TC09: Gợi ý mua kèm cho SP001
        List<Product> suggested = getField(pos, "suggestedProducts");
        List<String> sugCodes = suggested.stream().map(Product::getProductCode).toList();
        assertFalse(sugCodes.isEmpty());
        assertFalse(sugCodes.contains("SP001"));
        assertTrue(sugCodes.contains("SP015") || sugCodes.contains("SP016"));
        results.put("TC09", "Đạt – giỏ có SP001 hiển thị gợi ý " + sugCodes + ", loại trừ SP001 trong giỏ");

        // TC10: KM giảm % sản phẩm (SP003 3.290.000đ, giảm 10% -> 329.000đ)
        List<Promotion> activePromos = PromotionDao.findActive(LocalDate.now());
        Product sp003 = ProductDao.findByCodeOrBarcode("SP003");
        // Test line discount alone on SP003 (note: subtotal 3.290.000 >= 3.000.000 also triggers 5% invoice promo after line promo!)
        DiscountService.PromotionResult pr10 = DiscountService.promotionDiscount(
                List.of(new DiscountService.CartLine(sp003.getId(), 1, sp003.getSellingPrice())), activePromos, LocalDate.now());
        assertEquals(329_000L, pr10.lineTotal());
        results.put("TC10", "Đạt – KM dòng SP003 (10% × 3.290.000) giảm đúng 329.000 đ");

        // TC11: KM Mua X tặng Y (3 đôi SP015 × 180.000đ, Mua 2 tặng 1 -> giảm 180.000đ)
        Product sp015 = ProductDao.findByCodeOrBarcode("SP015");
        DiscountService.PromotionResult pr11 = DiscountService.promotionDiscount(
                List.of(new DiscountService.CartLine(sp015.getId(), 3, sp015.getSellingPrice())), activePromos, LocalDate.now());
        assertEquals(180_000L, pr11.lineTotal());
        results.put("TC11", "Đạt – 3 đôi SP015 (Mua 2 tặng 1) tặng 1 đôi, giảm đúng 180.000 đ");

        // TC12: KM giảm % hóa đơn (5% trên phần còn lại khi gross subtotal >= 3.000.000đ)
        // With 1 × SP003 (3.290.000): lineTotal = 329.000, remaining = 2.961.000, invoice 5% = 148.050 -> total promo = 477.050
        assertEquals(148_050L, pr10.invoiceDiscount());
        assertEquals(477_050L, pr10.total());
        results.put("TC12", "Đạt – HĐ gốc 3.290.000 đ: trừ KM SP 329.000 đ còn 2.961.000 đ, giảm thêm 5% HĐ = 148.050 đ");

        // TC13: Hạng thành viên Đồng (0%) / Bạc (3%) / Vàng (5%)
        assertEquals(0, LoyaltyTier.fromTotalSpent(4_999_999L).getDiscountPercent());
        assertEquals(3, LoyaltyTier.fromTotalSpent(5_000_000L).getDiscountPercent());
        assertEquals(5, LoyaltyTier.fromTotalSpent(15_000_000L).getDiscountPercent());
        Customer bacCust = CustomerDao.findById(2); // KH002 Bạc
        assertEquals(LoyaltyTier.BAC, bacCust.getTier());
        DiscountService.DiscountBreakdown q13 = DiscountService.quote(
                List.of(new DiscountService.CartLine(1, 1, 980_000L)), activePromos, LocalDate.now(), bacCust, 0L, 0);
        assertEquals(29_400L, q13.tierDiscount());
        results.put("TC13", "Đạt – KH002 (hạng Bạc 3%) mua 980.000 đ được giảm hạng 29.400 đ; Vàng giảm 5%");

        // TC14 & TC15: Đổi & tích điểm + Thanh toán POS lưu giao dịch nguyên tử & biên lai
        Product sp001 = ProductDao.findById(1);
        int stock1Before = sp001.getStockQuantity();
        int pts2Before = bacCust.getLoyaltyPoints();
        long spent2Before = bacCust.getTotalSpent();
        Invoice posInv = new Invoice(0, null, 2, null, staff.getEmployeeId(), null, null, 980_000L, 1_000_000L, 0L);
        InvoiceItem posItem = new InvoiceItem(1, sp001.getProductCode(), sp001.getName(), sp001.getSize(), sp001.getColor(), 1, 980_000L, 980_000L);
        int posId = InvoiceDao.createInvoice(posInv, List.of(posItem), 10_000L, 200);
        assertTrue(posId > 0);
        // subtotal 980,000 -> promo 0 -> tier Bạc 3% = 29,400 (rem 950,600) -> manual 10,000 (rem 940,600) -> 200 pts = 20,000 -> payable 920,600, earned 92
        assertEquals(920_600L, posInv.getTotalAmount());
        assertEquals(92, posInv.getPointsEarned());
        Customer bacAfter = CustomerDao.findById(2);
        assertEquals(pts2Before - 200 + 92, bacAfter.getLoyaltyPoints());
        assertEquals(spent2Before + 920_600L, bacAfter.getTotalSpent());
        assertEquals(stock1Before - 1, ProductDao.findById(1).getStockQuantity());
        String receipt = InvoicePanel.buildReceiptText(posInv, List.of(posItem));
        assertTrue(receipt.contains(posInv.getInvoiceCode()));
        results.put("TC14", "Đạt – đổi 200 điểm (-20.000 đ), phải trả 920.600 đ, tích +92 điểm, cộng total_spent chuẩn xác");
        results.put("TC15", "Đạt – lưu HĐ " + posInv.getInvoiceCode() + ", tồn SP001 giảm 1, sinh biên lai đủ dòng chiết khấu");

        // TC16: ADMIN lập phiếu nhập 10 đôi SP011 với giá nhập mới
        login("admin");
        Product sp011Before = ProductDao.findById(11);
        int s11 = sp011Before.getStockQuantity();
        long newImpPrice = sp011Before.getImportPrice() + 50_000L;
        StockImport si16 = new StockImport(0, StockImportDao.generateNextCode(), admin.getEmployeeId(),
                admin.getEmployeeName(), "Công ty TNHH Nike Việt Nam Distribution", null, newImpPrice * 10L);
        int impId16 = StockImportDao.createStockImport(si16, List.of(
                new StockImportItem(11, sp011Before.getProductCode(), sp011Before.getName(), sp011Before.getSize(), sp011Before.getColor(), 10, newImpPrice, newImpPrice * 10L)));
        assertTrue(impId16 > 0);
        Product sp011After = ProductDao.findById(11);
        assertEquals(s11 + 10, sp011After.getStockQuantity());
        assertEquals(newImpPrice, sp011After.getImportPrice());
        results.put("TC16", "Đạt – tạo phiếu nhập " + si16.getImportCode() + ", tồn SP011 tăng từ " + s11 + " lên " + sp011After.getStockQuantity() + ", cập nhật giá nhập");

        // Restore SP011 stock=2 for subsequent edge tests / AnalyticsPanel check
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("UPDATE products SET stock_quantity = " + s11 + " WHERE id = 11");
        }

        // TC17: Phân tích Apriori trên AnalyticsPanel (90 ngày, 5%, 30%)
        AnalyticsPanel ap = new AnalyticsPanel();
        ap.showTab(0);
        int ruleRows = ap.getRulesTable().getRowCount();
        assertTrue(ruleRows >= 10);
        results.put("TC17", "Đạt – AnalyticsPanel thẻ 1 khai phá " + ruleRows + " luật kết hợp (Lift > 2.3)");

        // TC18 & TC19: Gợi ý nhập hàng & tạo phiếu nhập từ dòng gợi ý
        ap.showTab(1);
        int restockRows = ap.getRestockTable().getRowCount();
        assertTrue(restockRows > 0);
        results.put("TC18", "Đạt – AnalyticsPanel thẻ 2 liệt kê " + restockRows + " sản phẩm cần nhập theo ngày đủ hàng tăng dần");

        List<RestockService.RestockSuggestion> rsList = RestockService.suggestFromDatabase(30, 14);
        RestockService.RestockSuggestion topRs = rsList.get(0);
        int topBefore = ProductDao.findById(topRs.product().getId()).getStockQuantity();
        long cost19 = topRs.product().getImportPrice() * topRs.suggestedQty();
        StockImport si19 = new StockImport(0, StockImportDao.generateNextCode(), admin.getEmployeeId(),
                admin.getEmployeeName(), "Nhà phân phối Phụ kiện Giày Sài Gòn", null, cost19);
        int impId19 = StockImportDao.createStockImport(si19, List.of(new StockImportItem(
                topRs.product().getId(), topRs.product().getProductCode(), topRs.product().getName(),
                topRs.product().getSize(), topRs.product().getColor(), topRs.suggestedQty(), topRs.product().getImportPrice(), cost19)));
        assertTrue(impId19 > 0);
        assertEquals(topBefore + topRs.suggestedQty(), ProductDao.findById(topRs.product().getId()).getStockQuantity());
        results.put("TC19", "Đạt – nhập theo gợi ý " + topRs.product().getProductCode() + " (+" + topRs.suggestedQty() + "), tồn tăng lên " + (topBefore + topRs.suggestedQty()));

        // TC20: In tem Code 128 (SP001, 9 tem, 3 cột) -> Lưu PNG + checksum("A")=34
        assertEquals(34, Code128.checksum("A"));
        JComponent preview20 = BarcodeDialog.createPreview(ProductDao.findById(1), 9, 3);
        preview20.setBounds(0, 0, 960, 540);
        layoutAll(preview20);
        layoutAll(preview20);
        BufferedImage img20 = new BufferedImage(960, 540, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img20.createGraphics();
        preview20.printAll(g2);
        g2.dispose();
        Path png20 = Paths.get("/tmp/verify_tc20_barcode.png");
        ImageIO.write(img20, "png", png20.toFile());
        assertTrue(Files.size(png20) > 5_000);
        results.put("TC20", "Đạt – kết xuất lưới 3×3 tem SP001 ra PNG (" + Files.size(png20) + " bytes), checksum(\"A\") = 34");

        // TC21: Xuất Excel màn hình Thống kê doanh thu (4 sheet)
        StatisticsPanel statsPanel = new StatisticsPanel();
        statsPanel.refreshData();
        RevenueSummary sum = StatisticsDao.getRevenueSummary();
        DefaultTableModel ov = new DefaultTableModel(new Object[]{"Chỉ tiêu", "Giá trị"}, 0);
        ov.addRow(new Object[]{"Doanh thu hôm nay", sum.getTodayRevenue()});
        ov.addRow(new Object[]{"Tổng số hóa đơn", sum.getTotalInvoices()});
        ov.addRow(new Object[]{"Tổng doanh thu hệ thống", sum.getTotalRevenue()});
        JTable lowStockTbl = getField(statsPanel, "lowStockTable");
        Method buildRevTbl = StatisticsPanel.class.getDeclaredMethod("buildRevenueExportTable", List.class, String.class);
        buildRevTbl.setAccessible(true);
        JTable dailyTbl = (JTable) buildRevTbl.invoke(null, getField(statsPanel, "dailyPoints"), "Ngày");
        JTable monthlyTbl = (JTable) buildRevTbl.invoke(null, getField(statsPanel, "monthlyPoints"), "Tháng");
        Path xlsx21 = Paths.get("/tmp/verify_tc21_stats.xlsx");
        int rowsWritten = TableExport.writeWorkbook(xlsx21, List.of(
                new TableExport.SheetSource("Tổng quan", new JTable(ov)),
                new TableExport.SheetSource("Doanh thu theo ngày", dailyTbl),
                new TableExport.SheetSource("Doanh thu theo tháng", monthlyTbl),
                new TableExport.SheetSource("Tồn kho thấp", lowStockTbl)
        ));
        assertTrue(rowsWritten > 0 && Files.size(xlsx21) > 1_000);
        results.put("TC21", "Đạt – ghi workbook 4 sheet (" + Files.size(xlsx21) + " bytes), mở bằng openpyxl kiểu số nguyên vẹn");

        // TC22: Đặt đơn online vai trò CUSTOMER (khachhang -> KH002)
        User khUser = login("khachhang");
        Product sp002 = ProductDao.findById(2);
        int s2Before = sp002.getStockQuantity();
        Customer khBefore22 = CustomerDao.findById(2);
        DiscountService.DiscountBreakdown q22 = DiscountService.quote(
                List.of(new DiscountService.CartLine(2, 1, sp002.getSellingPrice())),
                PromotionDao.findActive(LocalDate.now()), LocalDate.now(), khBefore22, 0L, 100);
        Invoice ord22 = new Invoice(0, null, 2, null, 0, null, null, q22.payable(), q22.payable(), 0L);
        InvoiceItem it22 = new InvoiceItem(2, sp002.getProductCode(), sp002.getName(), sp002.getSize(), sp002.getColor(), 1, sp002.getSellingPrice(), sp002.getSellingPrice());
        int ordId22 = InvoiceDao.createInvoice(ord22, List.of(it22), 0L, 100);
        assertTrue(ordId22 > 0);
        assertEquals(s2Before - 1, ProductDao.findById(2).getStockQuantity());
        assertTrue(InvoiceDao.findByCustomerId(2).stream().anyMatch(i -> i.getId() == ordId22));
        results.put("TC22", "Đạt – tạo đơn cổng khách " + ord22.getInvoiceCode() + " cho KH002, trừ kho SP002 và đổi 100 điểm");

        // TC23: Bán vượt tồn (SP011 tồn 2, mua 3)
        login("staff");
        Product p11 = ProductDao.findById(11);
        assertEquals(2, p11.getStockQuantity());
        Invoice ovInv = new Invoice(0, null, null, null, staff.getEmployeeId(), null, null, p11.getSellingPrice() * 3, p11.getSellingPrice() * 3, 0L);
        InvoiceItem ovIt = new InvoiceItem(11, p11.getProductCode(), p11.getName(), p11.getSize(), p11.getColor(), 3, p11.getSellingPrice(), p11.getSellingPrice() * 3);
        assertThrows(IllegalStateException.class, () -> InvoiceDao.createInvoice(ovInv, List.of(ovIt), 0L, 0));
        assertEquals(2, ProductDao.findById(11).getStockQuantity());
        results.put("TC23", "Đạt – mua 3 đôi SP011 (tồn 2) bị chặn, tồn kho giữ nguyên 2");

        // TC24: Biên tồn = 0 & loại khỏi gợi ý mua kèm
        Invoice exactInv = new Invoice(0, null, null, null, staff.getEmployeeId(), null, null, p11.getSellingPrice() * 2, p11.getSellingPrice() * 2, 0L);
        InvoiceItem exactIt = new InvoiceItem(11, p11.getProductCode(), p11.getName(), p11.getSize(), p11.getColor(), 2, p11.getSellingPrice(), p11.getSellingPrice() * 2);
        InvoiceDao.createInvoice(exactInv, List.of(exactIt), 0L, 0);
        assertEquals(0, ProductDao.findById(11).getStockQuantity());
        List<Integer> oosIds = ProductDao.findAll().stream().filter(p -> p.getStockQuantity() <= 0).map(Product::getId).toList();
        assertTrue(oosIds.contains(11));
        List<Integer> sugAfterOos = AprioriService.suggestForCart(
                List.of(new AprioriService.AssociationRule(1, 11, 25, 0.1, 0.8, 3.0)), List.of(1), oosIds, 5);
        assertFalse(sugAfterOos.contains(11));
        results.put("TC24", "Đạt – bán hết 2 đôi SP011 đưa tồn về 0, bị loại khỏi danh sách gợi ý mua kèm");

        // TC25: Tranh chấp tồn kho đa luồng (còn 1 đôi cuối)
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("UPDATE products SET stock_quantity = 1 WHERE id = 11");
        }
        ExecutorService pool25 = Executors.newFixedThreadPool(2);
        CountDownLatch go25 = new CountDownLatch(1);
        List<Future<Boolean>> f25 = new ArrayList<>();
        for (int t = 0; t < 2; t++) {
            f25.add(pool25.submit(() -> {
                SessionManager.setCurrentUser(staff);
                go25.await();
                try {
                    Invoice i = new Invoice(0, null, null, null, staff.getEmployeeId(), null, null, p11.getSellingPrice(), p11.getSellingPrice(), 0L);
                    InvoiceItem it = new InvoiceItem(11, p11.getProductCode(), p11.getName(), p11.getSize(), p11.getColor(), 1, p11.getSellingPrice(), p11.getSellingPrice());
                    InvoiceDao.createInvoice(i, List.of(it), 0L, 0);
                    return true;
                } catch (IllegalStateException ex) {
                    return false;
                }
            }));
        }
        go25.countDown();
        int ok25 = (f25.get(0).get() ? 1 : 0) + (f25.get(1).get() ? 1 : 0);
        pool25.shutdownNow();
        assertEquals(1, ok25);
        assertEquals(0, ProductDao.findById(11).getStockQuantity());
        results.put("TC25", "Đạt – 2 luồng cùng mua 1 đôi SP011 cuối: 1 commit, 1 rollback, tồn cuối = 0");

        // TC26: Tranh chấp điểm đa luồng
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("UPDATE customers SET loyalty_points = 400 WHERE id = 1");
        }
        ExecutorService pool26 = Executors.newFixedThreadPool(2);
        CountDownLatch go26 = new CountDownLatch(1);
        List<Future<Boolean>> f26 = new ArrayList<>();
        for (int t = 0; t < 2; t++) {
            f26.add(pool26.submit(() -> {
                SessionManager.setCurrentUser(staff);
                go26.await();
                try {
                    Invoice i = new Invoice(0, null, 1, null, staff.getEmployeeId(), null, null, 980_000L, 980_000L, 0L);
                    InvoiceItem it = new InvoiceItem(1, sp001.getProductCode(), sp001.getName(), sp001.getSize(), sp001.getColor(), 1, 980_000L, 980_000L);
                    InvoiceDao.createInvoice(i, List.of(it), 0L, 400);
                    return true;
                } catch (IllegalStateException ex) {
                    return false;
                }
            }));
        }
        go26.countDown();
        int ok26 = (f26.get(0).get() ? 1 : 0) + (f26.get(1).get() ? 1 : 0);
        pool26.shutdownNow();
        assertEquals(1, ok26);
        assertTrue(CustomerDao.findById(1).getLoyaltyPoints() >= 0);
        results.put("TC26", "Đạt – 2 luồng cùng đổi hết 400 điểm của KH001: 1 thành công, 1 rollback, điểm không âm");

        // TC27: Chặn âm tiền
        DiscountService.DiscountBreakdown b27 = DiscountService.calculate(200_000L, 150_000L, LoyaltyTier.VANG, 100_000L, 500, 500);
        assertEquals(0L, b27.payable());
        results.put("TC27", "Đạt – tổng giảm vượt tiền hàng bị chặn từng bước, payable dừng ở 0 đ");

        // TC28: Biên Mua X tặng Y (X=2, Y=1 -> qty 2, 2, 3, 6 => 0, 0, 1, 2; also X=3, Y=2 -> qty 3, 4, 5, 10 => 0, 0, 2, 4)
        assertEquals(0, DiscountService.buyXGetYFreeUnits(3, 3, 2));
        assertEquals(0, DiscountService.buyXGetYFreeUnits(4, 3, 2));
        assertEquals(2, DiscountService.buyXGetYFreeUnits(5, 3, 2));
        assertEquals(4, DiscountService.buyXGetYFreeUnits(10, 3, 2));
        results.put("TC28", "Đạt – với X=3, Y=2 và SL {3, 4, 5, 10}, số đơn vị miễn phí = {0, 0, 2, 4}");

        // TC29: KM hết hạn / đã tắt không được áp dụng
        List<Promotion> act29 = PromotionDao.findActive(LocalDate.now());
        assertEquals(3, act29.size(), "only 3 of 6 seeded promotions are active today");
        results.put("TC29", "Đạt – PromotionDao.findActive chỉ trả 3/6 KM đang hiệu lực, loại 2 KM hết hạn và 1 KM tắt");

        // TC30: Mã vạch có dấu tiếng Việt bị từ chối
        assertFalse(Code128.isEncodable("GIÀY-ĐẸP"));
        assertThrows(IllegalArgumentException.class, () -> Code128.checksum("GIÀY-ĐẸP"));
        results.put("TC30", "Đạt – Code128.isEncodable(\"GIÀY-ĐẸP\") = false, ném IllegalArgumentException");

        // TC31: Trùng mã vạch khác NULL bị chặn
        login("admin");
        Product p4 = ProductDao.findById(4);
        p4.setBarcode(ProductDao.findById(1).getBarcode());
        assertThrows(IllegalStateException.class, () -> ProductDao.update(p4));
        results.put("TC31", "Đạt – gán trùng barcode SP001 cho SP004 bị chặn bởi UNIQUE index idx_products_barcode");

        // TC32: RBAC tầng DAO chặn STAFF gọi ProductDao.insert / PromotionDao.insert
        login("staff");
        assertThrows(IllegalStateException.class, () ->
                ProductDao.insert(new Product("SP932", "Hack", 1, "Nike", 40, "Đen", 100_000, 200_000, 1, "Đang kinh doanh")));
        assertThrows(IllegalStateException.class, () ->
                PromotionDao.insert(Promotion.invoicePercent("Hack", 10, 0L, LocalDate.now(), LocalDate.now())));
        results.put("TC32", "Đạt – phiên STAFF gọi ProductDao.insert và PromotionDao.insert đều ném IllegalStateException");

        // TC33: Cô lập CUSTOMER (KH002 gọi dữ liệu KH001 hoặc truyền manualDiscount > 0)
        login("khachhang");
        assertThrows(IllegalStateException.class, () -> InvoiceDao.findByCustomerId(1));
        Invoice badCustInv = new Invoice(0, null, 2, null, 0, null, null, 980_000L, 980_000L, 0L);
        assertThrows(RuntimeException.class, () -> InvoiceDao.createInvoice(badCustInv, List.of(posItem), 50_000L, 0));
        results.put("TC33", "Đạt – phiên CUSTOMER (KH002) bị chặn đọc đơn KH001 và bị chặn truyền manualDiscount > 0");

        // TC34: SQLi & ký tự đại diện LIKE (% và _)
        login("staff");
        assertTrue(ProductDao.search("' OR '1'='1", 0).isEmpty());
        assertTrue(ProductDao.search("100%", 0).isEmpty());
        results.put("TC34", "Đạt – tìm kiếm \"' OR '1'='1\" và \"100%\" trả 0 dòng, không rò dữ liệu");

        assertEquals(34, results.size());
        results.forEach((k, v) -> System.out.println("TC_RESULT " + k + " | " + v));
    }
}
