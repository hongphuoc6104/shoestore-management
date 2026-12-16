package com.shoestore.ui.panel;

import com.shoestore.dao.EmployeeDao;
import com.shoestore.model.Employee;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.component.UniformBadgeCellRenderer;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.SessionManager;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
import java.awt.Font;
import java.awt.Frame;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

public class EmployeePanel extends JPanel {

    private static final String[] POSITIONS = {
            "Quản lý cửa hàng",
            "Nhân viên thu ngân",
            "Nhân viên bán hàng",
            "Nhân viên kho"
    };
    private static final String[] STATUSES = {
            "Đang làm việc",
            "Tạm nghỉ",
            "Đã nghỉ việc"
    };

    private final ActionToolbar toolbar;
    private final List<Employee> employees = new ArrayList<>();

    private JLabel roleNoticeLabel;
    private JLabel detailCodeLabel;
    private JLabel detailNameLabel;
    private JLabel detailPhoneLabel;
    private JLabel detailPositionLabel;
    private JLabel detailAddressLabel;
    private JLabel detailStatusLabel;

    private JTable employeeTable;
    private DefaultTableModel tableModel;
    private JLabel countSummaryLabel;

    public EmployeePanel() {
        super(new MigLayout("fill, insets 10, gap 8", "[fill,grow]", ""));
        setBackground(UiColors.WORKSPACE_BG);

        toolbar = new ActionToolbar("Tìm mã NV, họ tên, số điện thoại, chức vụ...");
        toolbar.onAdd(this::openAddDialog);
        toolbar.onEdit(this::openEditDialog);
        toolbar.onDelete(this::deleteSelectedEmployee);
        toolbar.onDetail(this::openDetailDialog);
        toolbar.onRefresh(this::resetAndRefresh);
        toolbar.onSearch(this::applySearch);

        roleNoticeLabel = new JLabel("Chế độ chỉ xem: Tài khoản Nhân viên không có quyền thêm, sửa hoặc xóa nhân viên.");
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
        add(buildEmployeeTablePanel(), "grow, push");
        toolbar.enableExport(this, employeeTable, "Danh sách nhân viên", "danh_sach_nhan_vien");

        refreshData();
    }

    private TealHeaderPanel buildSummaryCard() {
        TealHeaderPanel card = new TealHeaderPanel(
                "Thông tin nhân viên đang chọn",
                new MigLayout("fillx, insets 12 16 12 16, gapx 16, gapy 8", "[88!][145!][94!][fill,grow][88!][180!]", "[][]")
        );

        detailCodeLabel = createValueBox(UiColors.PRIMARY, true);
        detailNameLabel = createValueBox(UiColors.TEXT_PRIMARY, true);
        detailPhoneLabel = createValueBox(UiColors.TEXT_PRIMARY, false);
        detailPositionLabel = createValueBox(UiColors.PRIMARY, true);
        detailAddressLabel = createValueBox(UiColors.TEXT_PRIMARY, false);
        detailStatusLabel = createValueBox(UiColors.PRIMARY, true);

        card.getBodyPanel().add(createCaption("Mã NV:"));
        card.getBodyPanel().add(detailCodeLabel, "growx");
        card.getBodyPanel().add(createCaption("Họ và tên:"));
        card.getBodyPanel().add(detailNameLabel, "growx");
        card.getBodyPanel().add(createCaption("Chức vụ:"));
        card.getBodyPanel().add(detailPositionLabel, "growx, wrap");

        card.getBodyPanel().add(createCaption("Điện thoại:"));
        card.getBodyPanel().add(detailPhoneLabel, "growx");
        card.getBodyPanel().add(createCaption("Địa chỉ:"));
        card.getBodyPanel().add(detailAddressLabel, "growx");
        card.getBodyPanel().add(createCaption("Trạng thái:"));
        card.getBodyPanel().add(detailStatusLabel, "growx");

        return card;
    }

    private TealHeaderPanel buildEmployeeTablePanel() {
        TealHeaderPanel tableCard = new TealHeaderPanel("Danh sách nhân viên cửa hàng");
        tableCard.setBodyPadding(10, 12, 12, 12);

        countSummaryLabel = new JLabel("Tổng: 0 nhân viên");
        countSummaryLabel.setForeground(UiColors.TEXT_MUTED);
        countSummaryLabel.setFont(UiFonts.semiBold(12.5f));
        tableCard.setHeaderRightComponent(countSummaryLabel);

        String[] columns = {"Mã NV", "Họ và tên", "Số điện thoại", "Địa chỉ", "Chức vụ", "Trạng thái"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        employeeTable = TealHeaderPanel.createTable(tableModel);
        employeeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        int[] widths = {85, 198, 125, 274, 165, 138};
        for (int i = 0; i < widths.length; i++) {
            employeeTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        employeeTable.getColumnModel().getColumn(5).setMinWidth(134);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                JLabel label = (JLabel) component;
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (column == 0 || column == 2) {
                    label.setHorizontalAlignment(SwingConstants.CENTER);
                } else {
                    label.setHorizontalAlignment(SwingConstants.LEFT);
                }
                if (!isSelected) {
                    label.setBackground(row % 2 == 0 ? UiColors.CARD_BG : UiColors.TABLE_ALT_ROW_BG);
                    label.setForeground(UiColors.TEXT_PRIMARY);
                    label.setFont(UiFonts.regular(13.5f));
                    if (column == 0) {
                        label.setForeground(UiColors.PRIMARY);
                        label.setFont(UiFonts.semiBold(13.5f));
                    } else if (column == 1) {
                        label.setFont(UiFonts.semiBold(13.5f));
                    }
                }
                return label;
            }
        };

        UniformBadgeCellRenderer statusRenderer = new UniformBadgeCellRenderer(118, 26, value -> {
            String text = value != null ? value.toString().trim() : "";
            if (text.contains("Đang")) {
                return UniformBadgeCellRenderer.primaryDot("Đang làm việc");
            }
            if (text.contains("Tạm")) {
                return UniformBadgeCellRenderer.steelDot("Tạm nghỉ");
            }
            return UniformBadgeCellRenderer.urgentDot("Đã nghỉ việc");
        });

        for (int i = 0; i < columns.length; i++) {
            employeeTable.getColumnModel().getColumn(i).setCellRenderer(i == 5 ? statusRenderer : renderer);
        }

        employeeTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSummary(getSelectedEmployee());
            }
        });

        employeeTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && employeeTable.getSelectedRow() >= 0) {
                    if (!SessionManager.isLoggedIn() || SessionManager.isAdmin()) {
                        openEditDialog();
                    } else {
                        openDetailDialog();
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(employeeTable);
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
        boolean canEdit = !SessionManager.isLoggedIn() || SessionManager.isAdmin();
        toolbar.setCrudButtonsEnabled(canEdit, "Chỉ Quản lý mới có quyền quản lý nhân viên");
        roleNoticeLabel.setVisible(!canEdit);
        applySearch();
    }

    private void resetAndRefresh() {
        toolbar.clearSearch();
        refreshData();
    }

    private void applySearch() {
        employees.clear();
        employees.addAll(EmployeeDao.search(toolbar.getSearchText()));

        tableModel.setRowCount(0);
        for (Employee employee : employees) {
            tableModel.addRow(new Object[]{
                    employee.getEmployeeCode(),
                    employee.getFullName(),
                    employee.getPhone(),
                    employee.getAddress(),
                    employee.getPosition(),
                    employee.getStatus()
            });
        }

        countSummaryLabel.setText("Tổng: " + employees.size() + " nhân viên");
        if (!employees.isEmpty()) {
            employeeTable.setRowSelectionInterval(0, 0);
            updateSummary(employees.get(0));
        } else {
            updateSummary(null);
        }
    }

    private Employee getSelectedEmployee() {
        int row = employeeTable.getSelectedRow();
        if (row < 0 || row >= employees.size()) {
            return null;
        }
        return employees.get(row);
    }

    private void updateSummary(Employee employee) {
        if (employee == null) {
            detailCodeLabel.setText("—");
            detailNameLabel.setText("Chưa chọn nhân viên");
            detailPhoneLabel.setText("—");
            detailPositionLabel.setText("—");
            detailAddressLabel.setText("—");
            detailStatusLabel.setText("—");
            return;
        }
        detailCodeLabel.setText(employee.getEmployeeCode());
        detailNameLabel.setText(employee.getFullName());
        detailNameLabel.setToolTipText(employee.getFullName());
        detailPhoneLabel.setText(employee.getPhone());
        detailPositionLabel.setText(employee.getPosition());
        detailAddressLabel.setText(employee.getAddress());
        detailAddressLabel.setToolTipText(employee.getAddress());
        detailStatusLabel.setText(employee.getStatus());
        if (employee.getStatus().contains("Đang")) {
            detailStatusLabel.setForeground(UiColors.STATUS_ACTIVE);
        } else if (employee.getStatus().contains("Tạm")) {
            detailStatusLabel.setForeground(UiColors.STATUS_LOW_STOCK);
        } else {
            detailStatusLabel.setForeground(UiColors.STATUS_URGENT);
        }
    }

    private void openAddDialog() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền thêm nhân viên.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        showEmployeeFormDialog(null);
    }

    private void openEditDialog() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền sửa thông tin nhân viên.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Employee selected = getSelectedEmployee();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên cần chỉnh sửa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        showEmployeeFormDialog(selected);
    }

    private void openDetailDialog() {
        Employee selected = getSelectedEmployee();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một nhân viên để xem chi tiết.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null, "Chi tiết nhân viên", true);
        dialog.setSize(520, 360);
        dialog.setLocationRelativeTo(this);

        TealHeaderPanel container = new TealHeaderPanel(
                "Chi tiết nhân viên: " + selected.getEmployeeCode(),
                new MigLayout("fillx, insets 14, gapy 7", "[110!][fill,grow]", "")
        );

        addDetailRow(container.getBodyPanel(), "Mã nhân viên:", selected.getEmployeeCode());
        addDetailRow(container.getBodyPanel(), "Họ và tên:", selected.getFullName());
        addDetailRow(container.getBodyPanel(), "Số điện thoại:", selected.getPhone());
        addDetailRow(container.getBodyPanel(), "Địa chỉ:", selected.getAddress());
        addDetailRow(container.getBodyPanel(), "Chức vụ:", selected.getPosition());
        addDetailRow(container.getBodyPanel(), "Trạng thái:", selected.getStatus());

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

    private void deleteSelectedEmployee() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền xóa nhân viên.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Employee selected = getSelectedEmployee();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn nhân viên cần xóa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn xóa nhân viên \"" + selected.getFullName() + "\" — mã " + selected.getEmployeeCode() + " không?",
                "Xác nhận xóa nhân viên",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            EmployeeDao.delete(selected.getId());
            refreshData();
            JOptionPane.showMessageDialog(this, "Đã xóa nhân viên thành công.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Không thể xóa", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showEmployeeFormDialog(Employee editingEmployee) {
        boolean isEdit = editingEmployee != null;
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null,
                isEdit ? "Cập nhật nhân viên" : "Thêm nhân viên mới", true);
        dialog.setSize(500, 400);
        dialog.setLocationRelativeTo(this);

        TealHeaderPanel container = new TealHeaderPanel(
                isEdit ? "Cập nhật thông tin nhân viên" : "Thêm nhân viên mới",
                new MigLayout("fillx, insets 14, gap 10", "[115!][fill,grow]", "")
        );

        JTextField codeField = new JTextField(isEdit ? editingEmployee.getEmployeeCode() : EmployeeDao.generateNextCode());
        JTextField nameField = new JTextField(isEdit ? editingEmployee.getFullName() : "");
        JTextField phoneField = new JTextField(isEdit ? editingEmployee.getPhone() : "");
        JTextField addressField = new JTextField(isEdit ? editingEmployee.getAddress() : "");
        JComboBox<String> positionCombo = new JComboBox<>(POSITIONS);
        positionCombo.setEditable(true);
        if (isEdit && editingEmployee.getPosition() != null) {
            positionCombo.setSelectedItem(editingEmployee.getPosition());
        }
        JComboBox<String> statusCombo = new JComboBox<>(STATUSES);
        if (isEdit && editingEmployee.getStatus() != null) {
            statusCombo.setSelectedItem(editingEmployee.getStatus());
        }

        container.getBodyPanel().add(createCaption("Mã NV:"));
        container.getBodyPanel().add(codeField, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Họ và tên:"));
        container.getBodyPanel().add(nameField, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Số điện thoại:"));
        container.getBodyPanel().add(phoneField, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Địa chỉ:"));
        container.getBodyPanel().add(addressField, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Chức vụ:"));
        container.getBodyPanel().add(positionCombo, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Trạng thái:"));
        container.getBodyPanel().add(statusCombo, "h 34!, wrap");

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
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
            Object posVal = positionCombo.isEditable() ? positionCombo.getEditor().getItem() : positionCombo.getSelectedItem();
            String position = posVal != null ? posVal.toString().trim() : "";
            String status = (String) statusCombo.getSelectedItem();

            if (code.isBlank() || fullName.isBlank() || phone.isBlank() || position.isBlank()) {
                JOptionPane.showMessageDialog(dialog, "Vui lòng nhập đầy đủ mã nhân viên, họ tên, số điện thoại và chức vụ.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Employee payload = new Employee(
                    isEdit ? editingEmployee.getId() : 0,
                    code,
                    fullName,
                    phone,
                    address,
                    position,
                    status
            );

            try {
                if (isEdit) {
                    EmployeeDao.update(payload);
                } else {
                    EmployeeDao.insert(payload);
                }
                dialog.dispose();
                refreshData();
                JOptionPane.showMessageDialog(
                        this,
                        isEdit ? "Cập nhật nhân viên thành công." : "Thêm nhân viên mới thành công.",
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
