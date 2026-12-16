package com.shoestore.ui.panel;

import com.shoestore.dao.CustomerDao;
import com.shoestore.model.Customer;
import com.shoestore.service.LoyaltyTier;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.FormatUtils;
import com.shoestore.util.SessionManager;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

public class CustomerPanel extends JPanel {

    private final ActionToolbar toolbar;
    private final List<Customer> customers = new ArrayList<>();

    private JLabel roleNoticeLabel;
    private JLabel detailCodeLabel;
    private JLabel detailNameLabel;
    private JLabel detailPhoneLabel;
    private JLabel detailAddressLabel;
    private JLabel detailTierLabel;
    private JLabel detailSpentLabel;

    private JTable customerTable;
    private DefaultTableModel tableModel;
    private JLabel countSummaryLabel;

    public CustomerPanel() {
        super(new MigLayout("fill, insets 10, gap 8", "[fill,grow]", "[][][fill,grow]"));
        setBackground(UiColors.WORKSPACE_BG);

        toolbar = new ActionToolbar("Tìm mã KH, họ tên, số điện thoại, địa chỉ...");
        toolbar.onAdd(() -> showCustomerFormDialog(null));
        toolbar.onEdit(this::openEditDialog);
        toolbar.onDelete(this::deleteSelectedCustomer);
        toolbar.onDetail(this::openDetailDialog);
        toolbar.onRefresh(this::resetAndRefresh);
        toolbar.onSearch(this::applySearch);

        roleNoticeLabel = new JLabel("Nhân viên bán hàng: Có thể thêm và sửa khách hàng cho giao dịch POS, nhưng không có quyền xóa.");
        roleNoticeLabel.setOpaque(true);
        roleNoticeLabel.setBackground(UiColors.SUBTLE_INSET);
        roleNoticeLabel.setForeground(UiColors.TEXT_MUTED);
        roleNoticeLabel.setFont(UiFonts.semiBold(12.5f));
        roleNoticeLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        roleNoticeLabel.setVisible(false);

        add(toolbar, "growx, wrap");
        add(roleNoticeLabel, "growx, hidemode 3, wrap");
        add(buildSummaryCard(), "growx, wrap");
        add(buildCustomerTablePanel(), "grow");
        toolbar.enableExport(this, customerTable, "Danh sách khách hàng", "danh_sach_khach_hang");

        refreshData();
    }

    private TealHeaderPanel buildSummaryCard() {
        TealHeaderPanel card = new TealHeaderPanel(
                "Thông tin khách hàng đang chọn",
                new MigLayout("fillx, insets 12 16 12 16, gapx 18, gapy 8", "[114!][210!][104!][fill,grow]", "[][][]")
        );

        detailCodeLabel = createValueBox(UiColors.PRIMARY, true);
        detailNameLabel = createValueBox(UiColors.TEXT_PRIMARY, true);
        detailPhoneLabel = createValueBox(UiColors.PRIMARY, true);
        detailAddressLabel = createValueBox(UiColors.TEXT_PRIMARY, false);
        detailTierLabel = createValueBox(UiColors.PRIMARY, true);
        detailSpentLabel = createValueBox(UiColors.TEXT_PRIMARY, true);

        card.getBodyPanel().add(createCaption("Mã khách hàng:"));
        card.getBodyPanel().add(detailCodeLabel, "growx");
        card.getBodyPanel().add(createCaption("Họ và tên:"));
        card.getBodyPanel().add(detailNameLabel, "growx, wrap");

        card.getBodyPanel().add(createCaption("Số điện thoại:"));
        card.getBodyPanel().add(detailPhoneLabel, "growx");
        card.getBodyPanel().add(createCaption("Địa chỉ:"));
        card.getBodyPanel().add(detailAddressLabel, "growx, wrap");

        card.getBodyPanel().add(createCaption("Hạng / Điểm:"));
        card.getBodyPanel().add(detailTierLabel, "growx");
        card.getBodyPanel().add(createCaption("Tổng chi tiêu:"));
        card.getBodyPanel().add(detailSpentLabel, "growx");

        return card;
    }

    private TealHeaderPanel buildCustomerTablePanel() {
        TealHeaderPanel tableCard = new TealHeaderPanel("Danh sách khách hàng");
        tableCard.setBodyPadding(10, 12, 12, 12);

        countSummaryLabel = new JLabel("Tổng: 0 khách hàng");
        countSummaryLabel.setForeground(UiColors.TEXT_MUTED);
        countSummaryLabel.setFont(UiFonts.semiBold(12.5f));
        tableCard.setHeaderRightComponent(countSummaryLabel);

        String[] columns = {"Mã KH", "Họ và tên", "Số điện thoại", "Địa chỉ", "Hạng", "Điểm", "Tổng chi tiêu"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        customerTable = TealHeaderPanel.createTable(tableModel);
        customerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        int[] widths = {76, 185, 115, 275, 76, 78, 152};
        for (int i = 0; i < widths.length; i++) {
            customerTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                JLabel label = (JLabel) component;
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (column == 0 || column == 2 || column == 4) {
                    label.setHorizontalAlignment(SwingConstants.CENTER);
                } else if (column == 5 || column == 6) {
                    label.setHorizontalAlignment(SwingConstants.RIGHT);
                } else {
                    label.setHorizontalAlignment(SwingConstants.LEFT);
                }
                if (!isSelected) {
                    label.setBackground(row % 2 == 0 ? UiColors.CARD_BG : UiColors.TABLE_ALT_ROW_BG);
                    if (column == 0) {
                        label.setForeground(UiColors.PRIMARY);
                        label.setFont(UiFonts.semiBold(13.5f));
                    } else if (column == 1) {
                        label.setForeground(UiColors.TEXT_PRIMARY);
                        label.setFont(UiFonts.semiBold(13.5f));
                    } else if (column == 4) {
                        label.setForeground(UiColors.PRIMARY);
                        label.setFont(UiFonts.semiBold(13.5f));
                    } else {
                        label.setForeground(UiColors.TEXT_PRIMARY);
                        label.setFont(UiFonts.regular(13.5f));
                    }
                }
                return label;
            }
        };

        for (int i = 0; i < columns.length; i++) {
            customerTable.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        customerTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSummary(getSelectedCustomer());
            }
        });

        customerTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && customerTable.getSelectedRow() >= 0) {
                    openEditDialog();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(customerTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        scrollPane.getViewport().setBackground(UiColors.CARD_BG);
        tableCard.getBodyPanel().add(scrollPane, BorderLayout.CENTER);
        return tableCard;
    }

    private JLabel createCaption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiFonts.medium(12.5f));
        label.setForeground(UiColors.TEXT_MUTED);
        return label;
    }

    private JLabel createValueBox(Color fg, boolean bold) {
        JLabel label = new JLabel("—");
        label.setFont(bold ? UiFonts.semiBold(13.5f) : UiFonts.regular(13.5f));
        label.setForeground(fg);
        label.setOpaque(true);
        label.setBackground(UiColors.CARD_BG);
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(4, 4, 5, 8)
        ));
        return label;
    }

    public void refreshData() {
        boolean isStaff = SessionManager.isLoggedIn() && !SessionManager.isAdmin();
        roleNoticeLabel.setVisible(isStaff);
        if (isStaff) {
            toolbar.setDeleteButtonEnabled(false, "Chỉ Quản lý mới có quyền xóa khách hàng");
        } else {
            toolbar.setDeleteButtonEnabled(true, null);
        }
        applySearch();
    }

    private void resetAndRefresh() {
        toolbar.clearSearch();
        refreshData();
    }

    private void applySearch() {
        customers.clear();
        customers.addAll(CustomerDao.search(toolbar.getSearchText()));

        tableModel.setRowCount(0);
        for (Customer customer : customers) {
            tableModel.addRow(new Object[]{
                    customer.getCustomerCode(),
                    customer.getFullName(),
                    customer.getPhone(),
                    customer.getAddress(),
                    customer.getTier().getLabel(),
                    FormatUtils.formatNumber(customer.getLoyaltyPoints()),
                    FormatUtils.formatCurrency(customer.getTotalSpent())
            });
        }

        countSummaryLabel.setText("Tổng: " + customers.size() + " khách hàng");
        if (!customers.isEmpty()) {
            customerTable.setRowSelectionInterval(0, 0);
            updateSummary(customers.get(0));
        } else {
            updateSummary(null);
        }
    }

    private Customer getSelectedCustomer() {
        int row = customerTable.getSelectedRow();
        if (row < 0 || row >= customers.size()) {
            return null;
        }
        return customers.get(row);
    }

    private void updateSummary(Customer customer) {
        if (customer == null) {
            detailCodeLabel.setText("—");
            detailNameLabel.setText("Chưa chọn khách hàng");
            detailPhoneLabel.setText("—");
            detailAddressLabel.setText("—");
            detailTierLabel.setText("—");
            detailSpentLabel.setText("—");
            detailSpentLabel.setToolTipText(null);
            return;
        }
        detailCodeLabel.setText(customer.getCustomerCode());
        detailNameLabel.setText(customer.getFullName());
        detailNameLabel.setToolTipText(customer.getFullName());
        detailPhoneLabel.setText(customer.getPhone());
        detailAddressLabel.setText(customer.getAddress());
        detailAddressLabel.setToolTipText(customer.getAddress());
        LoyaltyTier tier = customer.getTier();
        detailTierLabel.setText(tier.getLabel() + " · " + FormatUtils.formatNumber(customer.getLoyaltyPoints()) + " điểm");
        detailSpentLabel.setText(FormatUtils.formatCurrency(customer.getTotalSpent()));
        detailSpentLabel.setToolTipText(tierProgressText(customer));
    }

    private static String tierProgressText(Customer customer) {
        LoyaltyTier tier = customer.getTier();
        LoyaltyTier next = tier.next();
        if (next == null) {
            return "Đã đạt hạng cao nhất (" + tier.getLabel() + " – giảm " + tier.getDiscountPercent() + "%)";
        }
        return "Còn " + FormatUtils.formatCurrency(tier.amountToNext(customer.getTotalSpent()))
                + " để lên hạng " + next.getLabel() + " (giảm " + next.getDiscountPercent() + "%)";
    }

    private void openEditDialog() {
        Customer selected = getSelectedCustomer();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một khách hàng cần chỉnh sửa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        showCustomerFormDialog(selected);
    }

    private void openDetailDialog() {
        Customer selected = getSelectedCustomer();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một khách hàng để xem chi tiết.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null, "Chi tiết khách hàng", true);
        dialog.setSize(480, 400);
        dialog.setLocationRelativeTo(this);

        TealHeaderPanel container = new TealHeaderPanel(
                "Chi tiết khách hàng: " + selected.getCustomerCode(),
                new MigLayout("fillx, insets 14, gapy 7", "[110!][fill,grow]", "")
        );

        addDetailRow(container.getBodyPanel(), "Mã khách hàng:", selected.getCustomerCode());
        addDetailRow(container.getBodyPanel(), "Họ và tên:", selected.getFullName());
        addDetailRow(container.getBodyPanel(), "Số điện thoại:", selected.getPhone());
        addDetailRow(container.getBodyPanel(), "Địa chỉ:", selected.getAddress());
        addDetailRow(container.getBodyPanel(), "Hạng thành viên:", selected.getTier().getLabel()
                + " (giảm " + selected.getTier().getDiscountPercent() + "%)");
        addDetailRow(container.getBodyPanel(), "Điểm tích lũy:", FormatUtils.formatNumber(selected.getLoyaltyPoints()) + " điểm");
        addDetailRow(container.getBodyPanel(), "Tổng chi tiêu:", FormatUtils.formatCurrency(selected.getTotalSpent()));
        addDetailRow(container.getBodyPanel(), "Lên hạng:", tierProgressText(selected));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton closeButton = new JButton("Đóng");
        ActionToolbar.stylePrimaryButton(closeButton);
        closeButton.addActionListener(e -> dialog.dispose());
        footer.add(closeButton);
        container.getBodyPanel().add(footer, "span 2, growx, gaptop 8");

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                javax.swing.KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        dialog.setContentPane(container);
        dialog.setVisible(true);
    }

    private void addDetailRow(JPanel panel, String caption, String value) {
        JLabel capLabel = new JLabel(caption);
        capLabel.setFont(UiFonts.semiBold(12.5f));
        capLabel.setForeground(UiColors.TEXT_MUTED);
        JLabel valLabel = new JLabel(value != null ? value : "");
        valLabel.setFont(UiFonts.regular(13.5f));
        valLabel.setForeground(UiColors.TEXT_PRIMARY);
        panel.add(capLabel);
        panel.add(valLabel, "wrap");
    }

    private void deleteSelectedCustomer() {
        Customer selected = getSelectedCustomer();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn khách hàng cần xóa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn xóa khách hàng \"" + selected.getFullName() + "\" — mã " + selected.getCustomerCode() + " không?",
                "Xác nhận xóa khách hàng",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            CustomerDao.delete(selected.getId());
            refreshData();
            JOptionPane.showMessageDialog(this, "Đã xóa khách hàng thành công.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Không thể xóa", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showCustomerFormDialog(Customer editingCustomer) {
        boolean isEdit = editingCustomer != null;
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null,
                isEdit ? "Cập nhật khách hàng" : "Thêm khách hàng mới", true);
        dialog.setSize(480, isEdit ? 420 : 330);
        dialog.setLocationRelativeTo(this);

        TealHeaderPanel container = new TealHeaderPanel(
                isEdit ? "Cập nhật thông tin khách hàng" : "Thêm khách hàng mới",
                new MigLayout("fillx, insets 14, gap 10", "[115!][fill,grow]", "")
        );

        JTextField codeField = new JTextField(isEdit ? editingCustomer.getCustomerCode() : CustomerDao.generateNextCode());
        JTextField nameField = new JTextField(isEdit ? editingCustomer.getFullName() : "");
        JTextField phoneField = new JTextField(isEdit ? editingCustomer.getPhone() : "");
        JTextField addressField = new JTextField(isEdit ? editingCustomer.getAddress() : "");

        container.getBodyPanel().add(createCaption("Mã KH:"));
        container.getBodyPanel().add(codeField, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Họ và tên:"));
        container.getBodyPanel().add(nameField, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Số điện thoại:"));
        container.getBodyPanel().add(phoneField, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Địa chỉ:"));
        container.getBodyPanel().add(addressField, "h 34!, wrap");
        if (isEdit) {
            JTextField tierField = new JTextField(editingCustomer.getTier().getLabel()
                    + " · " + FormatUtils.formatNumber(editingCustomer.getLoyaltyPoints()) + " điểm");
            JTextField spentField = new JTextField(FormatUtils.formatCurrency(editingCustomer.getTotalSpent()));
            for (JTextField readOnly : new JTextField[]{tierField, spentField}) {
                readOnly.setEditable(false);
                readOnly.setFocusable(false);
                readOnly.setForeground(UiColors.TEXT_MUTED);
                readOnly.setToolTipText("Tự động cập nhật theo hóa đơn – không thể chỉnh sửa");
            }
            container.getBodyPanel().add(createCaption("Hạng / Điểm:"));
            container.getBodyPanel().add(tierField, "h 34!, wrap");
            container.getBodyPanel().add(createCaption("Tổng chi tiêu:"));
            container.getBodyPanel().add(spentField, "h 34!, wrap");
        }

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttonRow.setOpaque(false);

        JButton cancelButton = new JButton("Hủy bỏ");
        ActionToolbar.styleSecondaryButton(cancelButton);
        cancelButton.addActionListener(e -> dialog.dispose());

        JButton saveButton = new JButton(isEdit ? "Lưu thay đổi" : "Thêm mới");
        ActionToolbar.stylePrimaryButton(saveButton);
        saveButton.addActionListener(e -> {
            String code = codeField.getText().trim();
            String fullName = nameField.getText().trim();
            String phone = phoneField.getText().trim();
            String address = addressField.getText().trim();

            if (code.isBlank() || fullName.isBlank() || phone.isBlank()) {
                JOptionPane.showMessageDialog(dialog, "Vui lòng nhập đầy đủ mã khách hàng, họ tên và số điện thoại.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Customer payload = new Customer(
                    isEdit ? editingCustomer.getId() : 0,
                    code,
                    fullName,
                    phone,
                    address
            );
            if (isEdit) {
                // Points / spending are maintained by invoices only: keep the stored values.
                payload.setLoyaltyPoints(editingCustomer.getLoyaltyPoints());
                payload.setTotalSpent(editingCustomer.getTotalSpent());
            }

            try {
                if (isEdit) {
                    CustomerDao.update(payload);
                } else {
                    CustomerDao.insert(payload);
                }
                dialog.dispose();
                refreshData();
                JOptionPane.showMessageDialog(
                        this,
                        isEdit ? "Cập nhật khách hàng thành công." : "Thêm khách hàng mới thành công.",
                        "Thành công",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(dialog, exception.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        });

        buttonRow.add(cancelButton);
        buttonRow.add(saveButton);
        container.getBodyPanel().add(buttonRow, "span 2, growx");

        dialog.setContentPane(container);
        dialog.setVisible(true);
    }
}
