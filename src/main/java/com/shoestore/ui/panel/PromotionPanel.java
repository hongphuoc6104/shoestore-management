package com.shoestore.ui.panel;

import com.shoestore.dao.ProductDao;
import com.shoestore.dao.PromotionDao;
import com.shoestore.model.Product;
import com.shoestore.model.Promotion;
import com.shoestore.model.PromotionType;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.component.UiKit;
import com.shoestore.ui.component.UniformBadgeCellRenderer;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.FormatUtils;
import com.shoestore.util.SessionManager;
import net.miginfocom.swing.MigLayout;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** ADMIN-only management of the 3 promotion types (giảm % sản phẩm, mua X tặng Y, giảm % hóa đơn). */
public class PromotionPanel extends JPanel {

    public static final String STATUS_RUNNING = "Đang áp dụng";
    public static final String STATUS_UPCOMING = "Chưa bắt đầu";
    public static final String STATUS_EXPIRED = "Hết hạn";
    public static final String STATUS_DISABLED = "Đã tắt";

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String ALL_STATUS = "Tất cả trạng thái";

    private final ActionToolbar toolbar;
    private final List<Promotion> promotions = new ArrayList<>();
    private List<Promotion> visibleRows = new ArrayList<>();
    private final DefaultTableModel tableModel;
    private final JTable promotionTable;
    private final JLabel countLabel;
    private final JLabel runningLabel;

    public PromotionPanel() {
        super(new MigLayout("fill, insets 10, gap 8", "[fill,grow]", "[][][fill,grow]"));
        setBackground(UiColors.WORKSPACE_BG);

        toolbar = new ActionToolbar("Tìm tên chương trình, sản phẩm...");
        toolbar.configureFilter("Trạng thái:", new Object[]{ALL_STATUS, STATUS_RUNNING, STATUS_UPCOMING, STATUS_EXPIRED, STATUS_DISABLED});
        toolbar.onAdd(() -> showFormDialog(null));
        toolbar.onEdit(this::editSelected);
        toolbar.onDelete(this::deleteSelected);
        toolbar.onDetail(this::toggleSelected);
        toolbar.getDetailButton().setText("Bật/Tắt");
        toolbar.getDetailButton().setIcon(VectorIcons.checkCircleIcon(19, UiColors.PRIMARY));
        toolbar.onRefresh(() -> {
            toolbar.clearSearch();
            refreshData();
        });
        toolbar.onSearch(this::applyFilter);

        JLabel notice = UiKit.notice("Thứ tự áp dụng: KM sản phẩm (giảm % / mua X tặng Y) > KM hóa đơn > Giảm theo hạng > Giảm thêm > Đổi điểm (1 KM tốt nhất/dòng).");

        TealHeaderPanel tableCard = new TealHeaderPanel("Danh sách chương trình khuyến mãi");
        tableCard.setBodyPadding(10, 12, 12, 12);
        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        headerRight.setOpaque(false);
        runningLabel = UiKit.value("", UiColors.PRIMARY, true);
        runningLabel.setFont(UiFonts.semiBold(12.5f));
        countLabel = UiKit.value("", UiColors.TEXT_MUTED, true);
        countLabel.setFont(UiFonts.semiBold(12.5f));
        headerRight.add(runningLabel);
        headerRight.add(countLabel);
        tableCard.setHeaderRightComponent(headerRight);

        tableModel = UiKit.readOnlyModel("Mã", "Tên chương trình", "Loại", "Sản phẩm áp dụng", "Điều kiện / mức giảm",
                "Từ ngày", "Đến ngày", "Trạng thái");
        promotionTable = UiKit.table(tableModel);
        UiKit.configureColumns(promotionTable,
                new int[]{48, 185, 114, 165, 195, 84, 84, 138},
                new int[]{SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.LEFT,
                        SwingConstants.LEFT, SwingConstants.CENTER, SwingConstants.CENTER, SwingConstants.LEFT});
        promotionTable.getColumnModel().getColumn(7).setCellRenderer(new UniformBadgeCellRenderer(value -> {
            String text = value == null ? "" : value.toString();
            return switch (text) {
                case STATUS_RUNNING -> UniformBadgeCellRenderer.primaryDot(text);
                case STATUS_EXPIRED -> UniformBadgeCellRenderer.urgentDot(text);
                default -> UniformBadgeCellRenderer.steelDot(text);
            };
        }));
        promotionTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && promotionTable.getSelectedRow() >= 0) {
                    editSelected();
                }
            }
        });
        tableCard.getBodyPanel().add(UiKit.scroll(promotionTable), BorderLayout.CENTER);

        toolbar.enableExport(this, promotionTable, "Danh sách chương trình khuyến mãi", "khuyen_mai");

        add(toolbar, "growx, wrap");
        add(notice, "growx, wrap");
        add(tableCard, "grow");

        refreshData();
    }

    public JTable getTable() {
        return promotionTable;
    }

    public void refreshData() {
        boolean admin = SessionManager.isAdmin();
        toolbar.setCrudButtonsEnabled(admin, "Chỉ Quản lý mới có quyền quản lý khuyến mãi");
        toolbar.getDetailButton().setEnabled(admin);
        promotions.clear();
        try {
            promotions.addAll(PromotionDao.findAll());
        } catch (RuntimeException exception) {
            // Non-admin sessions should never reach this panel; keep an empty list instead of crashing.
        }
        applyFilter();
    }

    private void applyFilter() {
        String keyword = toolbar.getSearchText().toLowerCase(Locale.ROOT);
        Object statusFilter = toolbar.getFilterComboBox().getSelectedItem();
        LocalDate today = LocalDate.now();
        List<Promotion> visible = new ArrayList<>();
        int running = 0;
        for (Promotion promotion : promotions) {
            String status = statusOf(promotion, today);
            if (STATUS_RUNNING.equals(status)) {
                running++;
            }
            if (statusFilter != null && !ALL_STATUS.equals(statusFilter) && !statusFilter.equals(status)) {
                continue;
            }
            String haystack = (promotion.getName() + " " + nullToEmpty(promotion.getProductName()) + " "
                    + promotion.getType().getLabel()).toLowerCase(Locale.ROOT);
            if (!keyword.isEmpty() && !haystack.contains(keyword)) {
                continue;
            }
            visible.add(promotion);
        }

        tableModel.setRowCount(0);
        for (Promotion promotion : visible) {
            tableModel.addRow(new Object[]{
                    "KM" + String.format("%03d", promotion.getId()),
                    promotion.getName(),
                    promotion.getType().getLabel(),
                    promotion.getType() == PromotionType.INVOICE_PERCENT ? "Toàn bộ hóa đơn" : nullToEmpty(promotion.getProductName()),
                    describe(promotion),
                    format(promotion.getStartDate()),
                    format(promotion.getEndDate()),
                    statusOf(promotion, today)
            });
        }
        visibleRows = visible;
        countLabel.setText("Tổng: " + visible.size() + " chương trình");
        runningLabel.setText("Đang áp dụng: " + running);
        if (!visible.isEmpty()) {
            promotionTable.setRowSelectionInterval(0, 0);
        }
    }

    public static String statusOf(Promotion promotion, LocalDate today) {
        if (!promotion.isActive()) {
            return STATUS_DISABLED;
        }
        if (promotion.getStartDate() != null && today.isBefore(promotion.getStartDate())) {
            return STATUS_UPCOMING;
        }
        if (promotion.getEndDate() != null && today.isAfter(promotion.getEndDate())) {
            return STATUS_EXPIRED;
        }
        return STATUS_RUNNING;
    }

    public static String describe(Promotion promotion) {
        return switch (promotion.getType()) {
            case PRODUCT_PERCENT -> "Giảm " + promotion.getPercent() + "% giá sản phẩm";
            case BUY_X_GET_Y -> "Mua " + promotion.getBuyQty() + " tặng " + promotion.getFreeQty();
            case INVOICE_PERCENT -> "Giảm " + promotion.getPercent() + "% khi HĐ từ "
                    + FormatUtils.formatCurrency(promotion.getMinInvoiceTotal());
        };
    }

    private Promotion getSelected() {
        int row = promotionTable.getSelectedRow();
        if (row < 0 || row >= visibleRows.size()) {
            return null;
        }
        return visibleRows.get(promotionTable.convertRowIndexToModel(row));
    }

    private void editSelected() {
        Promotion selected = getSelected();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một chương trình khuyến mãi.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        showFormDialog(selected);
    }

    private void toggleSelected() {
        Promotion selected = getSelected();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một chương trình khuyến mãi.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            PromotionDao.setActive(selected.getId(), !selected.isActive());
            refreshData();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Không thể cập nhật", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelected() {
        Promotion selected = getSelected();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn chương trình cần xóa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Xóa chương trình \"" + selected.getName() + "\"? Hóa đơn cũ vẫn giữ nguyên số tiền đã giảm.",
                "Xác nhận xóa", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            PromotionDao.delete(selected.getId());
            refreshData();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Không thể xóa", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showFormDialog(Promotion editing) {
        boolean isEdit = editing != null;
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null,
                isEdit ? "Cập nhật khuyến mãi" : "Thêm chương trình khuyến mãi", true);

        TealHeaderPanel container = new TealHeaderPanel(
                isEdit ? "Cập nhật chương trình khuyến mãi" : "Thêm chương trình khuyến mãi mới",
                new MigLayout("fillx, insets 14, gap 10", "[150!][320!,fill]", "")
        );

        JTextField nameField = new JTextField(isEdit ? editing.getName() : "");
        JComboBox<PromotionType> typeCombo = new JComboBox<>(PromotionType.values());
        typeCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof PromotionType type) {
                    setText(type.getLabel());
                }
                return this;
            }
        });

        JComboBox<Product> productCombo = new JComboBox<>();
        for (Product product : ProductDao.findAll()) {
            productCombo.addItem(product);
        }
        productCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Product product) {
                    setText(product.getProductCode() + " - " + product.getName() + " (cỡ " + product.getSize() + ")");
                }
                return this;
            }
        });

        JSpinner percentSpinner = new JSpinner(new SpinnerNumberModel(10, 1, 100, 1));
        JSpinner buySpinner = new JSpinner(new SpinnerNumberModel(2, 1, 99, 1));
        JSpinner freeSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        JTextField minTotalField = new JTextField("0");
        JSpinner startSpinner = createDateSpinner(isEdit && editing.getStartDate() != null ? editing.getStartDate() : LocalDate.now());
        JSpinner endSpinner = createDateSpinner(isEdit && editing.getEndDate() != null ? editing.getEndDate() : LocalDate.now().plusDays(30));
        JCheckBox activeCheck = new JCheckBox("Đang bật (cho phép áp dụng)", !isEdit || editing.isActive());
        activeCheck.setOpaque(false);

        if (isEdit) {
            typeCombo.setSelectedItem(editing.getType());
            if (editing.getProductId() != null) {
                for (int i = 0; i < productCombo.getItemCount(); i++) {
                    if (productCombo.getItemAt(i).getId() == editing.getProductId()) {
                        productCombo.setSelectedIndex(i);
                        break;
                    }
                }
            }
            if (editing.getPercent() >= 1) {
                percentSpinner.setValue(editing.getPercent());
            }
            if (editing.getBuyQty() >= 1) {
                buySpinner.setValue(editing.getBuyQty());
            }
            if (editing.getFreeQty() >= 1) {
                freeSpinner.setValue(editing.getFreeQty());
            }
            minTotalField.setText(FormatUtils.formatNumber(editing.getMinInvoiceTotal()));
        }

        Runnable updateEnabled = () -> {
            PromotionType type = (PromotionType) typeCombo.getSelectedItem();
            productCombo.setEnabled(type != PromotionType.INVOICE_PERCENT);
            percentSpinner.setEnabled(type != PromotionType.BUY_X_GET_Y);
            buySpinner.setEnabled(type == PromotionType.BUY_X_GET_Y);
            freeSpinner.setEnabled(type == PromotionType.BUY_X_GET_Y);
            minTotalField.setEnabled(type == PromotionType.INVOICE_PERCENT);
        };
        typeCombo.addActionListener(e -> updateEnabled.run());
        updateEnabled.run();

        JPanel body = container.getBodyPanel();
        body.add(UiKit.caption("Tên chương trình:"));
        body.add(nameField, "h 32!, wrap");
        body.add(UiKit.caption("Loại khuyến mãi:"));
        body.add(typeCombo, "h 32!, wrap");
        body.add(UiKit.caption("Sản phẩm áp dụng:"));
        body.add(productCombo, "h 32!, wrap");
        body.add(UiKit.caption("Phần trăm giảm (%):"));
        body.add(percentSpinner, "h 32!, wrap");
        body.add(UiKit.caption("Mua X / Tặng Y:"));
        JPanel xyRow = new JPanel(new MigLayout("insets 0, gap 8", "[fill,grow][][fill,grow]", ""));
        xyRow.setOpaque(false);
        xyRow.add(buySpinner, "h 32!");
        xyRow.add(UiKit.caption("tặng"));
        xyRow.add(freeSpinner, "h 32!");
        body.add(xyRow, "wrap");
        body.add(UiKit.caption("Hóa đơn tối thiểu (VNĐ):"));
        body.add(minTotalField, "h 32!, wrap");
        body.add(UiKit.caption("Từ ngày:"));
        body.add(startSpinner, "h 32!, wrap");
        body.add(UiKit.caption("Đến ngày (bao gồm):"));
        body.add(endSpinner, "h 32!, wrap");
        body.add(new JLabel());
        body.add(activeCheck, "wrap");

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttonRow.setOpaque(false);
        JButton cancelButton = new JButton("Hủy bỏ");
        ActionToolbar.styleSecondaryButton(cancelButton);
        cancelButton.addActionListener(e -> dialog.dispose());
        JButton saveButton = new JButton(isEdit ? "Lưu thay đổi" : "Thêm mới");
        ActionToolbar.stylePrimaryButton(saveButton);
        saveButton.addActionListener(e -> {
            PromotionType type = (PromotionType) typeCombo.getSelectedItem();
            String name = nameField.getText().trim();
            int percent = ((Number) percentSpinner.getValue()).intValue();
            int buyQty = ((Number) buySpinner.getValue()).intValue();
            int freeQty = ((Number) freeSpinner.getValue()).intValue();
            LocalDate start = toLocalDate(startSpinner);
            LocalDate end = toLocalDate(endSpinner);
            Product product = (Product) productCombo.getSelectedItem();
            long minTotal;
            try {
                minTotal = type == PromotionType.INVOICE_PERCENT ? FormatUtils.parseCurrencyStrict(minTotalField.getText()) : 0L;
            } catch (IllegalArgumentException exception) {
                JOptionPane.showMessageDialog(dialog, "Hóa đơn tối thiểu: " + exception.getMessage(), "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String error = validate(name, type, product, percent, buyQty, freeQty, start, end);
            if (error != null) {
                JOptionPane.showMessageDialog(dialog, error, "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }
            boolean needsProduct = type != PromotionType.INVOICE_PERCENT;
            Promotion payload = new Promotion(
                    isEdit ? editing.getId() : 0,
                    name,
                    type,
                    needsProduct ? product.getId() : null,
                    needsProduct ? product.getName() : null,
                    type == PromotionType.BUY_X_GET_Y ? 0 : percent,
                    type == PromotionType.BUY_X_GET_Y ? buyQty : 0,
                    type == PromotionType.BUY_X_GET_Y ? freeQty : 0,
                    minTotal,
                    start,
                    end,
                    activeCheck.isSelected()
            );
            try {
                if (isEdit) {
                    PromotionDao.update(payload);
                } else {
                    PromotionDao.insert(payload);
                }
                dialog.dispose();
                refreshData();
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(dialog, exception.getMessage(), "Không thể lưu", JOptionPane.ERROR_MESSAGE);
            }
        });
        buttonRow.add(cancelButton);
        buttonRow.add(saveButton);
        body.add(buttonRow, "span 2, growx");

        dialog.setContentPane(container);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /** Returns a Vietnamese error message, or null when the promotion data is valid. */
    public static String validate(String name, PromotionType type, Product product, int percent, int buyQty, int freeQty,
                                  LocalDate start, LocalDate end) {
        if (name == null || name.isBlank()) {
            return "Vui lòng nhập tên chương trình.";
        }
        if (type == null) {
            return "Vui lòng chọn loại khuyến mãi.";
        }
        if (type != PromotionType.INVOICE_PERCENT && product == null) {
            return "Vui lòng chọn sản phẩm áp dụng.";
        }
        if (type != PromotionType.BUY_X_GET_Y && (percent < 1 || percent > 100)) {
            return "Phần trăm giảm phải từ 1 đến 100.";
        }
        if (type == PromotionType.BUY_X_GET_Y && (buyQty <= 0 || freeQty <= 0)) {
            return "Số lượng mua X và tặng Y phải lớn hơn 0.";
        }
        if (start == null || end == null) {
            return "Vui lòng chọn ngày bắt đầu và ngày kết thúc.";
        }
        if (end.isBefore(start)) {
            return "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu.";
        }
        return null;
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

    private static String format(LocalDate date) {
        return date == null ? "" : date.format(DATE_FORMAT);
    }

    private static String nullToEmpty(String text) {
        return text == null ? "" : text;
    }
}
