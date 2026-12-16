package com.shoestore.ui.panel;

import com.shoestore.dao.AnalyticsDao;
import com.shoestore.dao.ProductDao;
import com.shoestore.dao.StockImportDao;
import com.shoestore.model.Product;
import com.shoestore.model.StockImport;
import com.shoestore.model.StockImportItem;
import com.shoestore.service.AprioriService;
import com.shoestore.service.AprioriService.AssociationRule;
import com.shoestore.service.RestockService;
import com.shoestore.service.RestockService.RestockSuggestion;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TableExport;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.component.UiKit;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.FormatUtils;
import com.shoestore.util.SessionManager;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GraphicsEnvironment;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * ADMIN-only analytics: tab 1 mines association rules (Apriori, level 2) from invoices in a date range;
 * tab 2 suggests restock quantities from average daily sales and creates a stock import from selected rows.
 */
public class AnalyticsPanel extends JPanel {

    private static final String[] SUPPLIERS = {
            "Công ty TNHH SX Hàng Tiêu Dùng Bình Tiên Biti's",
            "Công ty TNHH Nike Việt Nam Distribution",
            "Công ty TNHH Adidas Việt Nam",
            "Nhà phân phối Phụ kiện Giày Sài Gòn"
    };

    private final JTabbedPane tabs = new JTabbedPane();

    // --- association rules tab
    private JSpinner fromDateSpinner;
    private JSpinner toDateSpinner;
    private JSpinner minSupportSpinner;
    private JSpinner minConfidenceSpinner;
    private DefaultTableModel rulesModel;
    private JTable rulesTable;
    private JLabel rulesSummaryLabel;
    private boolean rulesLoaded;

    // --- restock tab
    private JSpinner salesDaysSpinner;
    private JSpinner coverDaysSpinner;
    private DefaultTableModel restockModel;
    private JTable restockTable;
    private JLabel restockSummaryLabel;
    private JComboBox<String> supplierCombo;
    private JTextField notesField;
    private final List<RestockSuggestion> suggestions = new ArrayList<>();
    private boolean restockLoaded;

    public AnalyticsPanel() {
        super(new BorderLayout());
        setBackground(UiColors.WORKSPACE_BG);
        setBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10));

        tabs.setFont(UiFonts.semiBold(13.5f));
        tabs.setBackground(UiColors.CARD_BG);
        tabs.addTab("1. Gợi ý mua kèm (Apriori)", VectorIcons.insightIcon(16, UiColors.PRIMARY), buildRulesTab());
        tabs.addTab("2. Gợi ý nhập hàng", VectorIcons.importIcon(16), buildRestockTab());
        tabs.addChangeListener(e -> ensureTabLoaded());
        add(tabs, BorderLayout.CENTER);
    }

    public void refreshData() {
        rulesLoaded = false;
        restockLoaded = false;
        ensureTabLoaded();
    }

    public void showTab(int index) {
        tabs.setSelectedIndex(index);
        ensureTabLoaded();
    }

    private void ensureTabLoaded() {
        if (!SessionManager.isAdmin()) {
            return;
        }
        if (tabs.getSelectedIndex() == 0 && !rulesLoaded) {
            runRules();
        } else if (tabs.getSelectedIndex() == 1 && !restockLoaded) {
            runRestock();
        }
    }

    public JTable getRulesTable() {
        return rulesTable;
    }

    public JTable getRestockTable() {
        return restockTable;
    }

    // ------------------------------------------------------------------ rules tab

    private JPanel buildRulesTab() {
        JPanel panel = new JPanel(new MigLayout("fill, insets 8, gap 8", "[fill,grow]", "[][][fill,grow]"));
        panel.setBackground(UiColors.WORKSPACE_BG);

        LocalDate today = LocalDate.now();
        fromDateSpinner = createDateSpinner(today.minusDays(AprioriService.DEFAULT_DAYS - 1L));
        toDateSpinner = createDateSpinner(today);
        minSupportSpinner = new JSpinner(new SpinnerNumberModel(AprioriService.DEFAULT_MIN_SUPPORT * 100.0, 0.5, 100.0, 0.5));
        minConfidenceSpinner = new JSpinner(new SpinnerNumberModel(AprioriService.DEFAULT_MIN_CONFIDENCE * 100.0, 1.0, 100.0, 5.0));

        JButton runButton = new JButton("Chạy phân tích", VectorIcons.insightIcon(15, Color.WHITE));
        ActionToolbar.stylePrimaryButton(runButton);
        runButton.addActionListener(e -> runRules());
        JButton excelButton = TableExport.createExcelButton();
        excelButton.addActionListener(e -> TableExport.exportExcel(this, "luat_mua_kem", "Luật mua kèm", rulesTable));
        JButton printButton = TableExport.createPrintButton();
        printButton.addActionListener(e -> TableExport.printTable(this, rulesTable, "Luật kết hợp mua kèm (Apriori)"));

        JPanel toolbar = new JPanel(new MigLayout("fillx, insets 8 12 8 12, gap 6",
                "[][104!][][104!]10[][64!][][64!][grow][pref!][pref!][pref!]", "[center]"));
        toolbar.setBackground(UiColors.CARD_BG);
        toolbar.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        for (JButton b : new JButton[]{runButton, excelButton, printButton}) {
            b.setMargin(new java.awt.Insets(5, 10, 5, 10));
        }
        toolbar.add(UiKit.caption("Từ ngày:"));
        toolbar.add(fromDateSpinner, "h 32!");
        toolbar.add(UiKit.caption("Đến ngày:"));
        toolbar.add(toDateSpinner, "h 32!");
        toolbar.add(UiKit.caption("Min Support (%):"));
        toolbar.add(minSupportSpinner, "h 32!");
        toolbar.add(UiKit.caption("Min Conf (%):"));
        toolbar.add(minConfidenceSpinner, "h 32!");
        toolbar.add(new JLabel(), "growx");
        toolbar.add(runButton, "h 32!");
        toolbar.add(excelButton, "h 32!");
        toolbar.add(printButton, "h 32!");

        JLabel explain = UiKit.notice("Support = số HĐ chứa cả A và B / tổng số HĐ;  Confidence = P(B | A);  "
                + "Lift = Confidence / Support(B) (> 1: mua A tăng khả năng mua B). Dùng cho ô \"Gợi ý mua kèm\" tại POS.");

        TealHeaderPanel card = new TealHeaderPanel("Luật kết hợp A  >  B (sắp xếp theo Lift, Confidence)");
        card.setBodyPadding(8, 10, 10, 10);
        rulesSummaryLabel = UiKit.value("", UiColors.TEXT_MUTED, true);
        rulesSummaryLabel.setFont(UiFonts.semiBold(12.5f));
        card.setHeaderRightComponent(rulesSummaryLabel);

        rulesModel = UiKit.readOnlyModel("STT", "Nếu khách mua (A)", "Gợi ý mua kèm (B)", "Số HĐ", "Support (%)", "Confidence (%)", "Lift");
        rulesTable = UiKit.table(rulesModel);
        UiKit.configureColumns(rulesTable,
                new int[]{46, 275, 275, 68, 96, 108, 72},
                new int[]{SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.CENTER,
                        SwingConstants.RIGHT, SwingConstants.RIGHT, SwingConstants.RIGHT});
        card.getBodyPanel().add(UiKit.scroll(rulesTable), BorderLayout.CENTER);

        panel.add(toolbar, "growx, wrap");
        panel.add(explain, "growx, wrap");
        panel.add(card, "grow");
        return panel;
    }

    private record RulesComputation(int txCount, List<AssociationRule> rules, Map<Integer, Product> productById) {
    }

    private void runRules() {
        LocalDate from = toLocalDate(fromDateSpinner);
        LocalDate to = toLocalDate(toDateSpinner);
        if (from == null || to == null || to.isBefore(from)) {
            JOptionPane.showMessageDialog(this, "Khoảng ngày không hợp lệ: ngày kết thúc phải sau hoặc bằng ngày bắt đầu.",
                    "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
            return;
        }
        double minSupport = ((Number) minSupportSpinner.getValue()).doubleValue() / 100.0;
        double minConfidence = ((Number) minConfidenceSpinner.getValue()).doubleValue() / 100.0;
        if (GraphicsEnvironment.isHeadless()) {
            try {
                applyRulesResult(computeRules(from, to, minSupport, minConfidence));
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(this, "Không thể phân tích: " + exception.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }
        rulesSummaryLabel.setText("Đang phân tích...");
        new SwingWorker<RulesComputation, Void>() {
            @Override
            protected RulesComputation doInBackground() {
                return computeRules(from, to, minSupport, minConfidence);
            }

            @Override
            protected void done() {
                try {
                    applyRulesResult(get());
                } catch (Exception exception) {
                    Throwable cause = exception.getCause() != null ? exception.getCause() : exception;
                    rulesSummaryLabel.setText("");
                    JOptionPane.showMessageDialog(AnalyticsPanel.this, "Không thể phân tích: " + cause.getMessage(),
                            "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static RulesComputation computeRules(LocalDate from, LocalDate to, double minSupport, double minConfidence) {
        List<Set<Integer>> transactions = AnalyticsDao.transactions(from, to);
        List<AssociationRule> rules = AprioriService.mine(transactions, minSupport, minConfidence);
        return new RulesComputation(transactions.size(), rules, productMap());
    }

    private void applyRulesResult(RulesComputation data) {
        rulesModel.setRowCount(0);
        int index = 1;
        for (AssociationRule rule : data.rules()) {
            rulesModel.addRow(new Object[]{
                    index++,
                    productLabel(data.productById(), rule.antecedent()),
                    productLabel(data.productById(), rule.consequent()),
                    rule.count(),
                    String.format(Locale.US, "%.2f", rule.support() * 100.0),
                    String.format(Locale.US, "%.2f", rule.confidence() * 100.0),
                    String.format(Locale.US, "%.2f", rule.lift())
            });
        }
        rulesSummaryLabel.setText(data.txCount() + " hóa đơn  •  " + data.rules().size() + " luật");
        rulesLoaded = true;
    }

    // ------------------------------------------------------------------ restock tab

    private JPanel buildRestockTab() {
        JPanel panel = new JPanel(new MigLayout("fill, insets 8, gap 8", "[fill,grow]", "[][fill,grow][]"));
        panel.setBackground(UiColors.WORKSPACE_BG);

        salesDaysSpinner = new JSpinner(new SpinnerNumberModel(RestockService.DEFAULT_DAYS, 7, 365, 1));
        coverDaysSpinner = new JSpinner(new SpinnerNumberModel(RestockService.DEFAULT_HORIZON, 1, 120, 1));
        JButton runButton = new JButton("Tính gợi ý", VectorIcons.refreshIcon(15, Color.WHITE));
        ActionToolbar.stylePrimaryButton(runButton);
        runButton.addActionListener(e -> runRestock());
        JButton excelButton = TableExport.createExcelButton();
        excelButton.addActionListener(e -> TableExport.exportExcel(this, "goi_y_nhap_hang", "Gợi ý nhập hàng", restockTable));
        JButton printButton = TableExport.createPrintButton();
        printButton.addActionListener(e -> TableExport.printTable(this, restockTable, "Gợi ý nhập hàng"));

        JPanel toolbar = new JPanel(new MigLayout("fillx, insets 8 12 8 12, gap 8",
                "[pref!][68!][pref!][68!][fill,grow][pref!][pref!][pref!]", "[center]"));
        toolbar.setBackground(UiColors.CARD_BG);
        toolbar.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        for (JButton b : new JButton[]{runButton, excelButton, printButton}) {
            b.setMargin(new java.awt.Insets(5, 10, 5, 10));
        }
        toolbar.add(UiKit.caption("Xét bán (ngày):"));
        toolbar.add(salesDaysSpinner, "h 32!, w 68!");
        toolbar.add(UiKit.caption("Đủ hàng (ngày):"), "gapleft 6");
        toolbar.add(coverDaysSpinner, "h 32!, w 68!");
        toolbar.add(UiKit.caption("SL đề xuất = ceil(TB/ngày x số ngày) + ngưỡng - tồn"), "growx, gapleft 10");
        toolbar.add(runButton, "h 32!");
        toolbar.add(excelButton, "h 32!");
        toolbar.add(printButton, "h 32!");

        TealHeaderPanel card = new TealHeaderPanel("Sản phẩm nên nhập thêm (sắp xếp theo số ngày đủ bán tăng dần)");
        card.setBodyPadding(8, 10, 10, 10);
        restockSummaryLabel = UiKit.value("", UiColors.TEXT_MUTED, true);
        restockSummaryLabel.setFont(UiFonts.semiBold(12.5f));
        card.setHeaderRightComponent(restockSummaryLabel);

        restockModel = new DefaultTableModel(new String[]{"Chọn", "Mã", "Tên sản phẩm", "Cỡ", "Tồn", "Ngưỡng", "Đã bán",
                "TB/ngày", "Đủ bán (ngày)", "SL đề xuất", "Giá nhập", "Thành tiền", "Lý do"}, 0) {
            @Override
            public Class<?> getColumnClass(int column) {
                return switch (column) {
                    case 0 -> Boolean.class;
                    case 9 -> Integer.class;
                    default -> Object.class;
                };
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0 || column == 9;
            }

            @Override
            public void setValueAt(Object value, int row, int column) {
                if (column == 9) {
                    int qty = value instanceof Number n ? n.intValue() : 0;
                    super.setValueAt(Math.max(1, Math.min(9999, qty)), row, column);
                    long price = row < suggestions.size() ? suggestions.get(row).product().getImportPrice() : 0L;
                    super.setValueAt(FormatUtils.formatNumber(price * Math.max(1, qty)), row, 11);
                    updateRestockSummary();
                    return;
                }
                super.setValueAt(value, row, column);
                updateRestockSummary();
            }
        };
        restockTable = TealHeaderPanel.createTable(restockModel);
        restockTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] widths = {44, 58, 195, 42, 46, 58, 56, 66, 86, 76, 88, 98, 165};
        int[] aligns = {SwingConstants.CENTER, SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.CENTER,
                SwingConstants.CENTER, SwingConstants.CENTER, SwingConstants.CENTER, SwingConstants.RIGHT,
                SwingConstants.RIGHT, SwingConstants.CENTER, SwingConstants.RIGHT, SwingConstants.RIGHT, SwingConstants.LEFT};
        for (int i = 0; i < widths.length; i++) {
            restockTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            if (i != 0 && i != 9) {
                restockTable.getColumnModel().getColumn(i).setCellRenderer(UiKit.aligned(aligns[i], i == 1));
            }
        }
        card.getBodyPanel().add(UiKit.scroll(restockTable), BorderLayout.CENTER);

        supplierCombo = new JComboBox<>(SUPPLIERS);
        supplierCombo.setEditable(true);
        notesField = new JTextField();
        notesField.putClientProperty("JTextField.placeholderText", "Ghi chú phiếu nhập (tùy chọn)");
        JButton selectAllButton = new JButton("Chọn tất cả");
        ActionToolbar.styleSecondaryButton(selectAllButton);
        selectAllButton.addActionListener(e -> setAllSelected(true));
        JButton clearButton = new JButton("Bỏ chọn");
        ActionToolbar.styleSecondaryButton(clearButton);
        clearButton.addActionListener(e -> setAllSelected(false));
        JButton createImportButton = new JButton("Tạo phiếu nhập", VectorIcons.importIcon(15, Color.WHITE));
        ActionToolbar.stylePrimaryButton(createImportButton);
        createImportButton.addActionListener(e -> createStockImport());

        JPanel footer = new JPanel(new MigLayout("fillx, insets 8 12 8 12, gap 8",
                "[pref!][pref!][pref!][215!][pref!][fill,grow][pref!]", "[center]"));
        footer.setBackground(UiColors.CARD_BG);
        footer.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        footer.add(selectAllButton, "h 32!");
        footer.add(clearButton, "h 32!");
        footer.add(UiKit.caption("Nhà cung cấp:"), "gapleft 4");
        footer.add(supplierCombo, "h 32!, w 215!");
        footer.add(UiKit.caption("Ghi chú:"), "gapleft 4");
        footer.add(notesField, "h 32!, growx, wmin 80");
        footer.add(createImportButton, "h 32!");

        panel.add(toolbar, "growx, wrap");
        panel.add(card, "grow, wrap");
        panel.add(footer, "growx");
        return panel;
    }

    private void runRestock() {
        int days = ((Number) salesDaysSpinner.getValue()).intValue();
        int horizon = ((Number) coverDaysSpinner.getValue()).intValue();
        if (GraphicsEnvironment.isHeadless()) {
            try {
                applyRestockResult(RestockService.suggestFromDatabase(days, horizon));
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(this, "Không thể tính gợi ý nhập hàng: " + exception.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }
        restockSummaryLabel.setText("Đang tính gợi ý...");
        new SwingWorker<List<RestockSuggestion>, Void>() {
            @Override
            protected List<RestockSuggestion> doInBackground() {
                return RestockService.suggestFromDatabase(days, horizon);
            }

            @Override
            protected void done() {
                try {
                    applyRestockResult(get());
                } catch (Exception exception) {
                    Throwable cause = exception.getCause() != null ? exception.getCause() : exception;
                    restockSummaryLabel.setText("");
                    JOptionPane.showMessageDialog(AnalyticsPanel.this, "Không thể tính gợi ý nhập hàng: " + cause.getMessage(),
                            "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void applyRestockResult(List<RestockSuggestion> fresh) {
        suggestions.clear();
        suggestions.addAll(fresh);
        restockModel.setRowCount(0);
        for (RestockSuggestion suggestion : suggestions) {
            Product product = suggestion.product();
            boolean urgent = product.getStockQuantity() <= product.getReorderLevel();
            restockModel.addRow(new Object[]{
                    urgent,
                    product.getProductCode(),
                    product.getName(),
                    product.getSize(),
                    product.getStockQuantity(),
                    product.getReorderLevel(),
                    suggestion.soldQty(),
                    String.format(Locale.US, "%.2f", suggestion.avgDailySales()),
                    Double.isInfinite(suggestion.daysOfCover()) ? "Chưa bán"
                            : String.format(Locale.US, "%.1f", suggestion.daysOfCover()),
                    suggestion.suggestedQty(),
                    FormatUtils.formatNumber(product.getImportPrice()),
                    FormatUtils.formatNumber(product.getImportPrice() * suggestion.suggestedQty()),
                    sanitizeGlyphs(suggestion.reason())
            });
        }
        restockLoaded = true;
        updateRestockSummary();
    }

    private void setAllSelected(boolean selected) {
        for (int row = 0; row < restockModel.getRowCount(); row++) {
            restockModel.setValueAt(selected, row, 0);
        }
    }

    private void updateRestockSummary() {
        if (restockSummaryLabel == null) {
            return;
        }
        int selected = 0;
        long cost = 0L;
        for (int row = 0; row < restockModel.getRowCount() && row < suggestions.size(); row++) {
            if (Boolean.TRUE.equals(restockModel.getValueAt(row, 0))) {
                selected++;
                Object qty = restockModel.getValueAt(row, 9);
                cost += suggestions.get(row).product().getImportPrice() * (qty instanceof Number n ? n.longValue() : 0L);
            }
        }
        restockSummaryLabel.setText(suggestions.size() + " sản phẩm cần nhập  •  đã chọn " + selected
                + "  •  dự kiến " + FormatUtils.formatCurrency(cost));
    }

    private void createStockImport() {
        if (restockTable.isEditing()) {
            restockTable.getCellEditor().stopCellEditing();
        }
        List<StockImportItem> items = new ArrayList<>();
        long totalCost = 0L;
        for (int row = 0; row < restockModel.getRowCount() && row < suggestions.size(); row++) {
            if (!Boolean.TRUE.equals(restockModel.getValueAt(row, 0))) {
                continue;
            }
            Product product = suggestions.get(row).product();
            Object qtyValue = restockModel.getValueAt(row, 9);
            int qty = qtyValue instanceof Number n ? n.intValue() : 0;
            if (qty <= 0) {
                continue;
            }
            long subtotal = Math.multiplyExact(product.getImportPrice(), (long) qty);
            totalCost = Math.addExact(totalCost, subtotal);
            items.add(new StockImportItem(product.getId(), product.getProductCode(), product.getName(),
                    product.getSize(), product.getColor(), qty, product.getImportPrice(), subtotal));
        }
        if (items.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng tích chọn ít nhất một sản phẩm cần nhập.", "Chưa chọn sản phẩm",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        Object supplierValue = supplierCombo.getEditor().getItem();
        String supplier = supplierValue != null ? supplierValue.toString().trim() : "";
        if (supplier.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập tên nhà cung cấp.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Tạo phiếu nhập " + items.size() + " sản phẩm, tổng " + FormatUtils.formatCurrency(totalCost)
                        + "\nNhà cung cấp: " + supplier + " ?",
                "Xác nhận tạo phiếu nhập", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        String createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String notes = notesField.getText().trim();
        String supplierWithNote = notes.isEmpty() ? supplier : supplier + " (" + notes + ")";
        StockImport stockImport = new StockImport(0, null, SessionManager.getCurrentEmployeeId(),
                SessionManager.getCurrentDisplayName(), supplierWithNote, createdAt, totalCost);
        try {
            StockImportDao.createStockImport(stockImport, items);
            JOptionPane.showMessageDialog(this, "Đã tạo phiếu nhập " + stockImport.getImportCode() + " với " + items.size()
                    + " sản phẩm, tổng " + FormatUtils.formatCurrency(totalCost) + ".", "Thành công", JOptionPane.INFORMATION_MESSAGE);
            notesField.setText("");
            runRestock();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, "Không thể tạo phiếu nhập: " + exception.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static String sanitizeGlyphs(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("≤", "<=").replace("≥", ">=").replace("→", ">").replace("−", "-");
    }

    private static Map<Integer, Product> productMap() {
        Map<Integer, Product> map = new HashMap<>();
        for (Product product : ProductDao.findAll()) {
            map.put(product.getId(), product);
        }
        return map;
    }

    private static String productLabel(Map<Integer, Product> productById, int productId) {
        Product product = productById.get(productId);
        if (product == null) {
            return "Sản phẩm #" + productId;
        }
        return product.getProductCode() + " - " + product.getName();
    }

    private static JSpinner createDateSpinner(LocalDate initial) {
        Date date = Date.from(initial.atStartOfDay(ZoneId.systemDefault()).toInstant());
        JSpinner spinner = new JSpinner(new SpinnerDateModel(date, null, null, Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "dd/MM/yyyy"));
        return spinner;
    }

    private static LocalDate toLocalDate(JSpinner spinner) {
        Object value = spinner.getValue();
        if (value instanceof Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        return null;
    }
}
