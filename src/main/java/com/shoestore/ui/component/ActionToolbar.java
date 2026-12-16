package com.shoestore.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Insets;

public class ActionToolbar extends JPanel {

    private final JButton addButton;
    private final JButton editButton;
    private final JButton deleteButton;
    private final JButton detailButton;
    private final JButton refreshButton;
    private final JButton excelButton;
    private final JButton printButton;
    private final JLabel filterLabel;
    private final JComboBox<Object> filterComboBox;
    private final JTextField searchField;
    private final JButton searchButton;

    public ActionToolbar(String searchPlaceholder) {
        super(new MigLayout(
                "fillx, insets 8 10 8 10, gap 5",
                "[pref!][pref!][pref!][pref!][pref!][pref!][pref!][4::,grow][pref!][122!][80:180:,fill,grow][pref!]",
                "[center]"
        ));
        setBackground(UiColors.CARD_BG);
        setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        addButton = createToolbarPrimaryButton("Thêm mới", VectorIcons.plusIcon(19, Color.WHITE));
        editButton = createToolbarSecondaryButton("Sửa", VectorIcons.editIcon(19, UiColors.PRIMARY));
        deleteButton = createToolbarDangerButton("Xóa", VectorIcons.trashIcon(19, UiColors.STATUS_URGENT));
        detailButton = createToolbarSecondaryButton("Chi tiết", VectorIcons.detailIcon(19, UiColors.PRIMARY));
        refreshButton = createToolbarSecondaryButton("Làm mới", VectorIcons.refreshIcon(19, UiColors.PRIMARY));
        excelButton = createToolbarSecondaryButton("Xuất Excel", VectorIcons.excelIcon(19, UiColors.PRIMARY));
        excelButton.setToolTipText(TableExport.EXCEL_TOOLTIP);
        excelButton.setVisible(false);
        printButton = createToolbarSecondaryButton("In / PDF", VectorIcons.printIcon(19, UiColors.PRIMARY));
        printButton.setToolTipText(TableExport.PRINT_TOOLTIP);
        printButton.setVisible(false);

        filterLabel = new JLabel("Lọc:");
        filterLabel.setFont(UiFonts.semiBold(12.5f));
        filterLabel.setForeground(UiColors.TEXT_MUTED);
        filterLabel.setVisible(false);

        filterComboBox = new JComboBox<>();
        filterComboBox.setFont(UiFonts.regular(13f));
        filterComboBox.setVisible(false);

        searchField = new JTextField();
        searchField.setFont(UiFonts.regular(13.5f));
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, searchPlaceholder);
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, VectorIcons.searchIcon(16, UiColors.TEXT_MUTED));
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        searchButton = new JButton("Tìm kiếm");
        stylePrimaryButton(searchButton);

        add(addButton, "h 48!, wmin 72");
        add(editButton, "h 48!, wmin 56");
        add(deleteButton, "h 48!, wmin 56");
        add(detailButton, "h 48!, wmin 64");
        add(refreshButton, "h 48!, wmin 68");
        add(excelButton, "h 48!, wmin 70, hidemode 3");
        add(printButton, "h 48!, wmin 62, hidemode 3");
        add(new JLabel(), "growx, wmin 2");
        add(filterLabel, "hidemode 3");
        add(filterComboBox, "h 35!, hidemode 3");
        add(searchField, "h 35!, wmin 80");
        add(searchButton, "h 35!, wmin pref");
    }

    private JButton createToolbarPrimaryButton(String text, Icon icon) {
        JButton button = createVerticalBaseButton(text, icon);
        button.setForeground(Color.WHITE);
        button.setBackground(UiColors.PRIMARY);
        button.putClientProperty(
                FlatClientProperties.STYLE,
                "arc: 6; borderWidth: 1; borderColor: #1B365D; hoverBackground: #122644; disabledBackground: #EEF2F8; disabledText: #6C8AB5"
        );
        return button;
    }

    private JButton createToolbarSecondaryButton(String text, Icon icon) {
        JButton button = createVerticalBaseButton(text, icon);
        button.setForeground(UiColors.TEXT_PRIMARY);
        button.setBackground(UiColors.CARD_BG);
        button.putClientProperty(
                FlatClientProperties.STYLE,
                "arc: 6; borderWidth: 1; borderColor: #CBD3E1; hoverBackground: #F3F5F9; disabledBackground: #F7F8FA; disabledText: #6C8AB5"
        );
        return button;
    }

    private JButton createToolbarDangerButton(String text, Icon icon) {
        JButton button = createVerticalBaseButton(text, icon);
        button.setForeground(UiColors.TEXT_PRIMARY);
        button.setBackground(UiColors.CARD_BG);
        button.putClientProperty(
                FlatClientProperties.STYLE,
                "arc: 6; borderWidth: 1; borderColor: #CBD3E1; hoverBackground: #F3F5F9; disabledBackground: #F7F8FA; disabledText: #6C8AB5"
        );
        return button;
    }

    private JButton createVerticalBaseButton(String text, Icon icon) {
        JButton button = new JButton(text, icon);
        button.setVerticalTextPosition(SwingConstants.BOTTOM);
        button.setHorizontalTextPosition(SwingConstants.CENTER);
        button.setIconTextGap(3);
        button.setMargin(new Insets(4, 7, 4, 7));
        button.setFont(UiFonts.semiBold(12f));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static void stylePrimaryButton(JButton button) {
        button.setBackground(UiColors.PRIMARY);
        button.setForeground(Color.WHITE);
        button.setFont(UiFonts.semiBold(12.5f));
        button.setMargin(new Insets(7, 14, 7, 14));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.putClientProperty(
                FlatClientProperties.STYLE,
                "arc: 6; borderWidth: 1; borderColor: #1B365D; hoverBackground: #122644; disabledBackground: #EEF2F8; disabledText: #6C8AB5"
        );
    }

    public static void styleSecondaryButton(JButton button) {
        button.setBackground(UiColors.CARD_BG);
        button.setForeground(UiColors.TEXT_PRIMARY);
        button.setFont(UiFonts.semiBold(12.5f));
        button.setMargin(new Insets(7, 14, 7, 14));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.putClientProperty(
                FlatClientProperties.STYLE,
                "arc: 6; borderWidth: 1; borderColor: #CBD3E1; hoverBackground: #F3F5F9; disabledBackground: #F7F8FA; disabledText: #6C8AB5"
        );
    }

    public static void styleDangerOutlineButton(JButton button) {
        button.setBackground(UiColors.CARD_BG);
        button.setForeground(UiColors.TEXT_PRIMARY);
        button.setFont(UiFonts.semiBold(12.5f));
        button.setMargin(new Insets(7, 14, 7, 14));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.putClientProperty(
                FlatClientProperties.STYLE,
                "arc: 6; borderWidth: 1; borderColor: #CBD3E1; hoverBackground: #F3F5F9; disabledBackground: #F7F8FA; disabledText: #6C8AB5"
        );
    }

    public void configureFilter(String labelText, Object[] items) {
        filterLabel.setText(labelText);
        filterLabel.setVisible(true);
        filterComboBox.removeAllItems();
        if (items != null) {
            for (Object item : items) {
                filterComboBox.addItem(item);
            }
        }
        filterComboBox.setVisible(true);
    }

    public void onAdd(Runnable action) {
        addButton.addActionListener(e -> action.run());
    }

    public void onEdit(Runnable action) {
        editButton.addActionListener(e -> action.run());
    }

    public void onDelete(Runnable action) {
        deleteButton.addActionListener(e -> action.run());
    }

    public void onDetail(Runnable action) {
        detailButton.addActionListener(e -> action.run());
    }

    public void onRefresh(Runnable action) {
        refreshButton.addActionListener(e -> action.run());
    }

    /** Shows the "Xuất Excel" and "In / PDF" buttons and wires them to the given actions. */
    public void enableExport(Runnable excelAction, Runnable printAction) {
        excelButton.addActionListener(e -> excelAction.run());
        printButton.addActionListener(e -> printAction.run());
        excelButton.setVisible(true);
        printButton.setVisible(true);
    }

    /** Convenience: export / print a single table. */
    public void enableExport(java.awt.Component parent, javax.swing.JTable table, String title, String baseFileName) {
        enableExport(
                () -> TableExport.exportExcel(parent, baseFileName, title, table),
                () -> TableExport.printTable(parent, table, title)
        );
    }

    public JButton getExcelButton() {
        return excelButton;
    }

    public JButton getPrintButton() {
        return printButton;
    }

    public void onSearch(Runnable action) {
        javax.swing.Timer debounceTimer = new javax.swing.Timer(180, e -> action.run());
        debounceTimer.setRepeats(false);
        Runnable runNow = () -> {
            debounceTimer.stop();
            action.run();
        };
        searchButton.addActionListener(e -> runNow.run());
        searchField.addActionListener(e -> runNow.run());
        filterComboBox.addActionListener(e -> runNow.run());
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                debounceTimer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                debounceTimer.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                debounceTimer.restart();
            }
        });
    }

    public void setCrudButtonsEnabled(boolean enabled) {
        setCrudButtonsEnabled(enabled, "Chỉ Quản lý mới có quyền thực hiện thao tác này");
    }

    public void setCrudButtonsEnabled(boolean enabled, String disabledTooltip) {
        addButton.setEnabled(enabled);
        editButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
        String tip = enabled ? null : disabledTooltip;
        addButton.setToolTipText(tip);
        editButton.setToolTipText(tip);
        deleteButton.setToolTipText(tip);
    }

    public void setDeleteButtonEnabled(boolean enabled, String disabledTooltip) {
        deleteButton.setEnabled(enabled);
        deleteButton.setToolTipText(enabled ? null : disabledTooltip);
    }

    public String getSearchText() {
        return searchField.getText() != null ? searchField.getText().trim() : "";
    }

    public void clearSearch() {
        searchField.setText("");
        if (filterComboBox.getItemCount() > 0) {
            filterComboBox.setSelectedIndex(0);
        }
    }

    public JButton getAddButton() {
        return addButton;
    }

    public JButton getEditButton() {
        return editButton;
    }

    public JButton getDeleteButton() {
        return deleteButton;
    }

    public JButton getDetailButton() {
        return detailButton;
    }

    public JButton getRefreshButton() {
        return refreshButton;
    }

    public JComboBox<Object> getFilterComboBox() {
        return filterComboBox;
    }

    public JTextField getSearchField() {
        return searchField;
    }
}
