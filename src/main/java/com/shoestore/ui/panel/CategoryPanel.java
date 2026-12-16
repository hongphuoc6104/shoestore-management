package com.shoestore.ui.panel;

import com.shoestore.dao.CategoryDao;
import com.shoestore.model.Category;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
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
import javax.swing.JTextArea;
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

public class CategoryPanel extends JPanel {

    private final ActionToolbar toolbar;
    private final List<Category> categories = new ArrayList<>();

    private JLabel roleNoticeLabel;
    private JLabel detailCodeLabel;
    private JLabel detailNameLabel;
    private JLabel detailBrandLabel;
    private JLabel detailDescriptionLabel;

    private JTable categoryTable;
    private DefaultTableModel tableModel;
    private JLabel countSummaryLabel;

    public CategoryPanel() {
        super(new MigLayout("fill, insets 10, gap 8", "[fill,grow]", ""));
        setBackground(UiColors.WORKSPACE_BG);

        toolbar = new ActionToolbar("Tìm mã danh mục, tên danh mục, thương hiệu...");
        toolbar.onAdd(this::openAddDialog);
        toolbar.onEdit(this::openEditDialog);
        toolbar.onDelete(this::deleteSelectedCategory);
        toolbar.onDetail(this::openDetailDialog);
        toolbar.onRefresh(this::resetAndRefresh);
        toolbar.onSearch(this::applySearch);

        roleNoticeLabel = new JLabel("Chế độ chỉ xem: Tài khoản Nhân viên không có quyền thêm, sửa hoặc xóa danh mục.");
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
        add(buildCategoryTablePanel(), "grow, push");
        toolbar.enableExport(this, categoryTable, "Danh sách danh mục", "danh_sach_danh_muc");

        refreshData();
    }

    private TealHeaderPanel buildSummaryCard() {
        TealHeaderPanel card = new TealHeaderPanel(
                "Thông tin chi tiết danh mục & thương hiệu",
                new MigLayout("fillx, insets 12 16 12 16, gapx 18, gapy 8", "[108!][220:255:290,fill][104!][fill,grow]", "[][]")
        );

        detailCodeLabel = createValueBox(UiColors.PRIMARY, true);
        detailNameLabel = createValueBox(UiColors.TEXT_PRIMARY, true);
        detailBrandLabel = createValueBox(UiColors.PRIMARY, true);
        detailDescriptionLabel = createValueBox(UiColors.TEXT_PRIMARY, false);

        card.getBodyPanel().add(createCaption("Mã danh mục:"));
        card.getBodyPanel().add(detailCodeLabel, "growx, wmin 0");
        card.getBodyPanel().add(createCaption("Tên danh mục:"));
        card.getBodyPanel().add(detailNameLabel, "growx, wmin 0, wrap");

        card.getBodyPanel().add(createCaption("Thương hiệu:"));
        card.getBodyPanel().add(detailBrandLabel, "growx, wmin 0");
        card.getBodyPanel().add(createCaption("Mô tả:"));
        card.getBodyPanel().add(detailDescriptionLabel, "growx, wmin 0");

        return card;
    }

    private TealHeaderPanel buildCategoryTablePanel() {
        TealHeaderPanel tableCard = new TealHeaderPanel("Danh sách danh mục & thương hiệu giày");
        tableCard.setBodyPadding(10, 12, 12, 12);

        countSummaryLabel = new JLabel("Tổng: 0 danh mục");
        countSummaryLabel.setForeground(UiColors.TEXT_MUTED);
        countSummaryLabel.setFont(UiFonts.semiBold(12.5f));
        tableCard.setHeaderRightComponent(countSummaryLabel);

        String[] columns = {"Mã danh mục", "Tên danh mục", "Thương hiệu", "Mô tả"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        categoryTable = TealHeaderPanel.createTable(tableModel);
        categoryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        int[] widths = {105, 240, 220, 445};
        for (int i = 0; i < widths.length; i++) {
            categoryTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                JLabel label = (JLabel) component;
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                label.setHorizontalAlignment(column == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
                if (!isSelected) {
                    label.setBackground(row % 2 == 0 ? UiColors.CARD_BG : UiColors.TABLE_ALT_ROW_BG);
                    if (column == 0) {
                        label.setForeground(UiColors.PRIMARY);
                        label.setFont(UiFonts.semiBold(13.5f));
                    } else if (column == 1) {
                        label.setForeground(UiColors.TEXT_PRIMARY);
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
            categoryTable.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        categoryTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSummary(getSelectedCategory());
            }
        });

        categoryTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && categoryTable.getSelectedRow() >= 0) {
                    if (!SessionManager.isLoggedIn() || SessionManager.isAdmin()) {
                        openEditDialog();
                    } else {
                        openDetailDialog();
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(categoryTable);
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
        toolbar.setCrudButtonsEnabled(canEdit, "Chỉ Quản lý mới có quyền quản lý danh mục");
        roleNoticeLabel.setVisible(!canEdit);
        applySearch();
    }

    private void resetAndRefresh() {
        toolbar.clearSearch();
        refreshData();
    }

    private void applySearch() {
        categories.clear();
        categories.addAll(CategoryDao.search(toolbar.getSearchText()));

        tableModel.setRowCount(0);
        for (Category category : categories) {
            tableModel.addRow(new Object[]{
                    category.getCategoryCode(),
                    category.getName(),
                    category.getBrand(),
                    category.getDescription()
            });
        }

        countSummaryLabel.setText("Tổng: " + categories.size() + " danh mục");
        if (!categories.isEmpty()) {
            categoryTable.setRowSelectionInterval(0, 0);
            updateSummary(categories.get(0));
        } else {
            updateSummary(null);
        }
    }

    private Category getSelectedCategory() {
        int row = categoryTable.getSelectedRow();
        if (row < 0 || row >= categories.size()) {
            return null;
        }
        return categories.get(row);
    }

    private void updateSummary(Category category) {
        if (category == null) {
            detailCodeLabel.setText("—");
            detailNameLabel.setText("Chưa chọn danh mục");
            detailBrandLabel.setText("—");
            detailDescriptionLabel.setText("—");
            return;
        }
        detailCodeLabel.setText(category.getCategoryCode());
        detailNameLabel.setText(category.getName());
        detailNameLabel.setToolTipText(category.getName());
        detailBrandLabel.setText(category.getBrand());
        detailBrandLabel.setToolTipText(category.getBrand());
        detailDescriptionLabel.setText(category.getDescription());
        detailDescriptionLabel.setToolTipText(category.getDescription());
    }

    private void openAddDialog() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền thêm danh mục.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        showCategoryFormDialog(null);
    }

    private void openEditDialog() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền sửa danh mục.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Category selected = getSelectedCategory();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một danh mục cần chỉnh sửa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        showCategoryFormDialog(selected);
    }

    private void openDetailDialog() {
        Category selected = getSelectedCategory();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một danh mục để xem chi tiết.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null, "Chi tiết danh mục", true);
        dialog.setSize(500, 320);
        dialog.setLocationRelativeTo(this);

        TealHeaderPanel container = new TealHeaderPanel(
                "Chi tiết danh mục: " + selected.getCategoryCode(),
                new MigLayout("fillx, insets 14, gapy 7", "[110!][fill,grow]", "")
        );

        addDetailRow(container.getBodyPanel(), "Mã danh mục:", selected.getCategoryCode());
        addDetailRow(container.getBodyPanel(), "Tên danh mục:", selected.getName());
        addDetailRow(container.getBodyPanel(), "Thương hiệu:", selected.getBrand());
        addDetailRow(container.getBodyPanel(), "Mô tả:", selected.getDescription());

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

    private void deleteSelectedCategory() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền xóa danh mục.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Category selected = getSelectedCategory();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn danh mục cần xóa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn xóa danh mục \"" + selected.getName() + "\" không?",
                "Xác nhận xóa danh mục",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            CategoryDao.delete(selected.getId());
            refreshData();
            JOptionPane.showMessageDialog(this, "Đã xóa danh mục thành công.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Không thể xóa", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showCategoryFormDialog(Category editingCategory) {
        boolean isEdit = editingCategory != null;
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null,
                isEdit ? "Cập nhật danh mục" : "Thêm danh mục mới", true);
        dialog.setSize(500, 370);
        dialog.setLocationRelativeTo(this);

        TealHeaderPanel container = new TealHeaderPanel(
                isEdit ? "Cập nhật danh mục sản phẩm" : "Thêm danh mục sản phẩm mới",
                new MigLayout("fill, insets 14, gap 10", "[115!][fill,grow]", "[][][][grow][]")
        );

        JTextField codeField = new JTextField(isEdit ? editingCategory.getCategoryCode() : CategoryDao.generateNextCode());
        JTextField nameField = new JTextField(isEdit ? editingCategory.getName() : "");
        JTextField brandField = new JTextField(isEdit ? editingCategory.getBrand() : "");
        JTextArea descriptionArea = new JTextArea(isEdit ? editingCategory.getDescription() : "", 4, 20);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(UiFonts.regular(13.5f));

        container.getBodyPanel().add(createCaption("Mã danh mục:"));
        container.getBodyPanel().add(codeField, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Tên danh mục:"));
        container.getBodyPanel().add(nameField, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Thương hiệu:"));
        container.getBodyPanel().add(brandField, "h 34!, wrap");
        container.getBodyPanel().add(createCaption("Mô tả:"), "top");
        container.getBodyPanel().add(new JScrollPane(descriptionArea), "grow, wrap");

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonRow.setOpaque(false);

        JButton cancelButton = new JButton("Hủy bỏ");
        ActionToolbar.styleSecondaryButton(cancelButton);
        cancelButton.addActionListener(e -> dialog.dispose());

        JButton saveButton = new JButton(isEdit ? "Lưu thay đổi" : "Thêm mới");
        ActionToolbar.stylePrimaryButton(saveButton);
        saveButton.addActionListener(e -> {
            String code = codeField.getText().trim();
            String name = nameField.getText().trim();
            String brand = brandField.getText().trim();
            String description = descriptionArea.getText().trim();

            if (code.isBlank() || name.isBlank() || brand.isBlank()) {
                JOptionPane.showMessageDialog(dialog, "Vui lòng nhập đầy đủ mã danh mục, tên danh mục và thương hiệu.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Category payload = new Category(
                    isEdit ? editingCategory.getId() : 0,
                    code,
                    name,
                    brand,
                    description
            );

            try {
                if (isEdit) {
                    CategoryDao.update(payload);
                } else {
                    CategoryDao.insert(payload);
                }
                dialog.dispose();
                refreshData();
                JOptionPane.showMessageDialog(
                        this,
                        isEdit ? "Cập nhật danh mục thành công." : "Thêm danh mục mới thành công.",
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
