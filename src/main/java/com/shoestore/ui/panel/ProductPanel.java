package com.shoestore.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.shoestore.config.DatabaseConnection;
import com.shoestore.dao.CategoryDao;
import com.shoestore.dao.ProductDao;
import com.shoestore.model.Category;
import com.shoestore.model.Product;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TableExport;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.component.UniformBadgeCellRenderer;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.dialog.BarcodeDialog;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.Code128;
import com.shoestore.util.FormatUtils;
import com.shoestore.util.SessionManager;
import com.shoestore.util.ShoeRenderer;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProductPanel extends JPanel {

    private static final String ALL_CATEGORIES_LABEL = "Tất cả danh mục";
    private static final String[] PRODUCT_STATUSES = {"Đang kinh doanh", "Sắp hết hàng", "Ngừng kinh doanh"};

    private static final String TAB_ALL = "ALL";
    private static final String TAB_RUNNING = "RUNNING";
    private static final String TAB_SNEAKER = "SNEAKER";
    private static final String TAB_LEATHER = "LEATHER";
    private static final String TAB_LOW_STOCK = "LOW_STOCK";

    private final List<Product> products = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();
    private final Map<String, JButton> quickTabButtons = new LinkedHashMap<>();

    private boolean reloadingFilters = false;
    private String activeQuickTab = TAB_ALL;

    private JLabel roleNoticeLabel;
    private JTextField searchField;
    private JComboBox<Object> categoryFilterCombo;

    private JLabel previewImageLabel;
    private JLabel previewCodeChip;
    private JLabel previewNameValue;
    private JLabel previewStatusDotLabel;
    private JLabel previewBrandValue;
    private JLabel previewCategoryValue;
    private JLabel previewSizeColorValue;
    private JLabel previewImportPriceValue;
    private JLabel previewSellingPriceValue;
    private JLabel previewStockValue;
    private JLabel previewBarcodeValue;
    private JLabel previewReorderValue;
    private JButton inspectorEditButton;
    private JButton inspectorDetailButton;
    private JButton inspectorDeleteButton;

    private JTable productTable;
    private DefaultTableModel tableModel;

    public ProductPanel() {
        super(new MigLayout("fill, insets 12 14 12 14, gap 12", "[fill,grow]", ""));
        setBackground(UiColors.WORKSPACE_BG);

        roleNoticeLabel = new JLabel("Chế độ chỉ xem: Tài khoản Nhân viên không có quyền thêm, sửa hoặc xóa sản phẩm.");
        roleNoticeLabel.setOpaque(true);
        roleNoticeLabel.setBackground(UiColors.SUBTLE_INSET);
        roleNoticeLabel.setForeground(UiColors.TEXT_MUTED);
        roleNoticeLabel.setFont(UiFonts.semiBold(12.5f));
        roleNoticeLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        roleNoticeLabel.setVisible(false);

        JPanel splitWorkspace = new JPanel(new MigLayout(
                "fill, insets 0, gap 12",
                "[fill,grow][306!]",
                "[fill,grow]"
        ));
        splitWorkspace.setOpaque(false);
        splitWorkspace.add(buildMasterTableCard(), "grow, wmin 0");
        splitWorkspace.add(buildDetailInspectorCard(), "growy, w 306!");

        add(roleNoticeLabel, "growx, hidemode 3, wrap");
        add(splitWorkspace, "grow, push");

        refreshData();
    }

    private JPanel buildMasterTableCard() {
        JPanel card = new JPanel(new MigLayout("fill, insets 0, gap 0", "[fill,grow]", "[][][fill,grow]"));
        card.setBackground(UiColors.CARD_BG);
        card.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        JPanel tabBar = new JPanel(new BorderLayout(6, 0));
        tabBar.setBackground(UiColors.CARD_BG);
        tabBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)
        ));

        JPanel tabStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        tabStrip.setOpaque(false);
        addQuickTab(tabStrip, TAB_ALL, "Tất cả");
        addQuickTab(tabStrip, TAB_RUNNING, "Chạy bộ");
        addQuickTab(tabStrip, TAB_SNEAKER, "Sneaker");
        addQuickTab(tabStrip, TAB_LEATHER, "Giày da");
        addQuickTab(tabStrip, TAB_LOW_STOCK, "Sắp hết hàng");
        tabBar.add(tabStrip, BorderLayout.CENTER);

        JPanel tabRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 3, 7));
        tabRight.setOpaque(false);
        JButton barcodeBtn = new JButton("In tem mã vạch", VectorIcons.barcodeIcon(13, UiColors.PRIMARY));
        JButton excelBtn = new JButton("Xuất Excel", VectorIcons.excelIcon(13, UiColors.PRIMARY));
        excelBtn.setToolTipText(TableExport.EXCEL_TOOLTIP);
        JButton printBtn = new JButton("In / PDF", VectorIcons.printIcon(13, UiColors.PRIMARY));
        printBtn.setToolTipText(TableExport.PRINT_TOOLTIP);
        JButton refreshBtn = new JButton("Làm mới", VectorIcons.refreshIcon(13, UiColors.PRIMARY));
        for (JButton smallButton : new JButton[]{barcodeBtn, excelBtn, printBtn, refreshBtn}) {
            ActionToolbar.styleSecondaryButton(smallButton);
            smallButton.setFont(UiFonts.medium(11.5f));
            smallButton.setMargin(new Insets(4, 7, 4, 7));
            tabRight.add(smallButton);
        }
        barcodeBtn.addActionListener(e -> BarcodeDialog.open(this, getSelectedProduct()));
        excelBtn.addActionListener(e -> TableExport.exportExcel(this, "san_pham", "Sản phẩm", buildExportTable()));
        printBtn.addActionListener(e -> TableExport.printTable(this, buildExportTable(), "Danh sách sản phẩm giày dép"));
        refreshBtn.addActionListener(e -> resetAndRefresh());
        tabBar.add(tabRight, BorderLayout.EAST);

        JPanel filterBar = new JPanel(new MigLayout(
                "fillx, insets 10 14 10 14, gap 10",
                "[fill,grow][168!]",
                "[center]"
        ));
        filterBar.setBackground(UiColors.CARD_BG);

        searchField = new JTextField();
        searchField.setFont(UiFonts.regular(13f));
        searchField.putClientProperty(FlatClientProperties.STYLE,
                "arc: 6; background: #FFFFFF; borderColor: #E2E6EE; focusedBorderColor: #1B365D");
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm mã giày, tên sản phẩm, hãng...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, VectorIcons.searchIcon(15, UiColors.TEXT_MUTED));
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        searchField.addActionListener(e -> applyFilter());
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });

        categoryFilterCombo = new JComboBox<>();
        categoryFilterCombo.setFont(UiFonts.regular(13f));
        categoryFilterCombo.setPrototypeDisplayValue(ALL_CATEGORIES_LABEL);
        categoryFilterCombo.addActionListener(e -> {
            if (!reloadingFilters) {
                if (categoryFilterCombo.getSelectedIndex() > 0 && !TAB_LOW_STOCK.equals(activeQuickTab)) {
                    activeQuickTab = TAB_ALL;
                    updateQuickTabStyles();
                }
                applyFilter();
            }
        });

        filterBar.add(searchField, "h 36!, growx, wmin 100");
        filterBar.add(categoryFilterCombo, "h 36!, w 168!");

        String[] columns = {
                "Ảnh", "Sản phẩm", "Danh mục", "Thương hiệu",
                "Cỡ", "Giá bán", "Tồn", "Trạng thái"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        productTable = TealHeaderPanel.createTable(tableModel);
        productTable.setRowHeight(54);
        productTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        productTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        int[] widths = {52, 200, 82, 92, 38, 104, 42, 130};
        for (int i = 0; i < widths.length; i++) {
            productTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        productTable.getColumnModel().getColumn(0).setMinWidth(50);
        productTable.getColumnModel().getColumn(0).setMaxWidth(56);
        productTable.getColumnModel().getColumn(1).setMinWidth(155);
        productTable.getColumnModel().getColumn(2).setMinWidth(74);
        productTable.getColumnModel().getColumn(3).setMinWidth(82);
        productTable.getColumnModel().getColumn(4).setMinWidth(34);
        productTable.getColumnModel().getColumn(5).setMinWidth(96);
        productTable.getColumnModel().getColumn(6).setMinWidth(36);
        productTable.getColumnModel().getColumn(7).setMinWidth(122);

        DefaultTableCellRenderer thumbRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, "", isSelected, hasFocus, row, column);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setBackground(isSelected ? UiColors.TABLE_SELECTION_BG : (row % 2 == 0 ? UiColors.CARD_BG : UiColors.TABLE_ALT_ROW_BG));
                label.setBorder(BorderFactory.createEmptyBorder(4, 5, 4, 5));
                if (value instanceof Icon icon) {
                    label.setIcon(icon);
                } else {
                    label.setIcon(null);
                }
                return label;
            }
        };

        DefaultTableCellRenderer productSummaryRenderer = new DefaultTableCellRenderer() {
            private String topLine = "";
            private String subLine = "";

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, "", isSelected, hasFocus, row, column);
                setBackground(isSelected ? UiColors.TABLE_SELECTION_BG : (row % 2 == 0 ? UiColors.CARD_BG : UiColors.TABLE_ALT_ROW_BG));
                if (row >= 0 && row < products.size()) {
                    Product p = products.get(row);
                    topLine = p.getName() != null ? p.getName() : "";
                    subLine = p.getProductCode() + "  •  " + p.getColor();
                } else {
                    topLine = value != null ? value.toString() : "";
                    subLine = "";
                }
                return this;
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int padLeft = 8;
                int maxW = Math.max(20, getWidth() - padLeft * 2);

                g2.setFont(UiFonts.semiBold(13f));
                FontMetrics fmTop = g2.getFontMetrics();
                String clippedTop = fitText(topLine, fmTop, maxW);

                g2.setFont(UiFonts.regular(11.5f));
                FontMetrics fmSub = g2.getFontMetrics();
                String clippedSub = fitText(subLine, fmSub, maxW);

                int blockH = fmTop.getHeight() + 2 + fmSub.getHeight();
                int topY = (getHeight() - blockH) / 2 + fmTop.getAscent();
                int subY = topY + fmTop.getDescent() + 2 + fmSub.getAscent();

                g2.setFont(UiFonts.semiBold(13f));
                g2.setColor(UiColors.TEXT_PRIMARY);
                g2.drawString(clippedTop, padLeft, topY);

                g2.setFont(UiFonts.regular(11.5f));
                g2.setColor(UiColors.TEXT_MUTED);
                g2.drawString(clippedSub, padLeft, subY);
                g2.dispose();
            }

            private String fitText(String text, FontMetrics fm, int maxWidth) {
                if (text == null || fm.stringWidth(text) <= maxWidth) {
                    return text != null ? text : "";
                }
                String ellipsis = "...";
                int ellW = fm.stringWidth(ellipsis);
                int end = text.length();
                while (end > 0 && fm.stringWidth(text.substring(0, end)) + ellW > maxWidth) {
                    end--;
                }
                return end > 0 ? text.substring(0, end) + ellipsis : ellipsis;
            }
        };

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                JLabel label = (JLabel) component;
                label.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));

                if (column == 4 || column == 6) {
                    label.setHorizontalAlignment(SwingConstants.CENTER);
                } else if (column == 5) {
                    label.setHorizontalAlignment(SwingConstants.RIGHT);
                } else {
                    label.setHorizontalAlignment(SwingConstants.LEFT);
                }

                if (!isSelected) {
                    label.setBackground(row % 2 == 0 ? UiColors.CARD_BG : UiColors.TABLE_ALT_ROW_BG);
                    label.setForeground(UiColors.TEXT_PRIMARY);
                    label.setFont(UiFonts.regular(13f));

                    if (column == 5) {
                        label.setFont(UiFonts.semiBold(13f));
                        label.setForeground(UiColors.TEXT_PRIMARY);
                    } else if (column == 6 && row < products.size()) {
                        int qty = products.get(row).getStockQuantity();
                        label.setFont(UiFonts.bold(13f));
                        label.setForeground(qty <= 5 ? UiColors.STATUS_URGENT : UiColors.TEXT_PRIMARY);
                    } else if (column == 2 || column == 3) {
                        label.setForeground(UiColors.TEXT_MUTED);
                    }
                }
                return label;
            }
        };

        UniformBadgeCellRenderer statusRenderer = new UniformBadgeCellRenderer(100, 26, value -> {
            String statusText = value != null ? value.toString().trim() : "";
            if (statusText.contains("Ngừng")) {
                return UniformBadgeCellRenderer.urgentDot("Ngừng bán");
            }
            if (statusText.contains("Sắp")) {
                return UniformBadgeCellRenderer.steelDot("Sắp hết");
            }
            return UniformBadgeCellRenderer.primaryDot("Đang bán");
        });

        for (int i = 0; i < columns.length; i++) {
            if (i == 0) {
                productTable.getColumnModel().getColumn(i).setCellRenderer(thumbRenderer);
            } else if (i == 1) {
                productTable.getColumnModel().getColumn(i).setCellRenderer(productSummaryRenderer);
            } else if (i == 7) {
                productTable.getColumnModel().getColumn(i).setCellRenderer(statusRenderer);
            } else {
                productTable.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
            }
        }

        productTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updatePreviewFromSelection();
            }
        });

        productTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && productTable.getSelectedRow() >= 0) {
                    openDetailDialog();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(productTable);
        scrollPane.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiColors.BORDER));
        scrollPane.getViewport().setBackground(UiColors.CARD_BG);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);

        card.add(tabBar, "growx, wrap");
        card.add(filterBar, "growx, wrap");
        card.add(scrollPane, "grow");
        updateQuickTabStyles();
        return card;
    }

    private void addQuickTab(JPanel strip, String tabKey, String label) {
        JButton tab = new JButton(label);
        tab.setMargin(new Insets(0, 0, 0, 0));
        tab.setFocusPainted(false);
        tab.setContentAreaFilled(false);
        tab.setOpaque(false);
        tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tab.addActionListener(e -> {
            activeQuickTab = tabKey;
            reloadingFilters = true;
            if (categoryFilterCombo.getItemCount() > 0) {
                categoryFilterCombo.setSelectedIndex(0);
            }
            reloadingFilters = false;
            updateQuickTabStyles();
            applyFilter();
        });
        quickTabButtons.put(tabKey, tab);
        strip.add(tab);
    }

    private void updateQuickTabStyles() {
        for (Map.Entry<String, JButton> entry : quickTabButtons.entrySet()) {
            boolean selected = entry.getKey().equals(activeQuickTab);
            JButton btn = entry.getValue();
            if (selected) {
                btn.setForeground(UiColors.TEXT_PRIMARY);
                btn.setFont(UiFonts.semiBold(13f));
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 2, 0, UiColors.PRIMARY),
                        BorderFactory.createEmptyBorder(11, 2, 9, 2)
                ));
            } else {
                btn.setForeground(UiColors.TEXT_MUTED);
                btn.setFont(UiFonts.regular(13f));
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 2, 0, UiColors.CARD_BG),
                        BorderFactory.createEmptyBorder(11, 2, 9, 2)
                ));
            }
        }
    }

    private TealHeaderPanel buildDetailInspectorCard() {
        TealHeaderPanel inspectorCard = new TealHeaderPanel(
                "Chi tiết sản phẩm",
                new MigLayout("fill, insets 14 14 14 14, gapy 8", "[fill,grow]", "[164!][][][grow][]")
        );

        previewCodeChip = new JLabel("SP001", SwingConstants.CENTER);
        previewCodeChip.setOpaque(true);
        previewCodeChip.setBackground(UiColors.SUBTLE_INSET);
        previewCodeChip.setForeground(UiColors.TEXT_MUTED);
        previewCodeChip.setFont(UiFonts.mono(12f));
        previewCodeChip.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER, 1),
                BorderFactory.createEmptyBorder(2, 8, 2, 8)
        ));
        inspectorCard.setHeaderRightComponent(previewCodeChip);

        previewImageLabel = new JLabel("", SwingConstants.CENTER);
        previewImageLabel.setOpaque(true);
        previewImageLabel.setBackground(UiColors.SUBTLE_INSET);
        previewImageLabel.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        inspectorCard.getBodyPanel().add(previewImageLabel, "growx, h 164!, wrap");

        previewNameValue = new JLabel("Chưa chọn sản phẩm");
        previewNameValue.setFont(UiFonts.bold(16f));
        previewNameValue.setForeground(UiColors.TEXT_PRIMARY);
        inspectorCard.getBodyPanel().add(previewNameValue, "growx, wmin 0, gaptop 2, wrap");

        previewStatusDotLabel = new JLabel("Đang kinh doanh", VectorIcons.statusDotIcon(6, UiColors.STATUS_ACTIVE), SwingConstants.LEFT);
        previewStatusDotLabel.setIconTextGap(7);
        previewStatusDotLabel.setFont(UiFonts.medium(12.5f));
        previewStatusDotLabel.setForeground(UiColors.STATUS_ACTIVE);
        inspectorCard.getBodyPanel().add(previewStatusDotLabel, "growx, gapbottom 4, wrap");

        JPanel kvRows = new JPanel(new MigLayout("fillx, insets 0, gapy 0", "[fill,grow]", ""));
        kvRows.setOpaque(false);

        previewBrandValue = createInspectorRowValue(true);
        previewCategoryValue = createInspectorRowValue(true);
        previewSizeColorValue = createInspectorRowValue(true);
        previewImportPriceValue = createInspectorRowValue(true);
        previewSellingPriceValue = createInspectorRowValue(true);
        previewStockValue = createInspectorRowValue(true);
        previewBarcodeValue = createInspectorRowValue(false);
        previewBarcodeValue.setFont(UiFonts.mono(12.5f));
        previewReorderValue = createInspectorRowValue(true);

        kvRows.add(buildInspectorKvRow("Thương hiệu:", previewBrandValue), "growx, wrap");
        kvRows.add(buildInspectorKvRow("Danh mục:", previewCategoryValue), "growx, wrap");
        kvRows.add(buildInspectorKvRow("Cỡ & Màu:", previewSizeColorValue), "growx, wrap");
        kvRows.add(buildInspectorKvRow("Giá nhập:", previewImportPriceValue), "growx, wrap");
        kvRows.add(buildInspectorKvRow("Giá bán:", previewSellingPriceValue), "growx, wrap");
        kvRows.add(buildInspectorKvRow("Tồn kho:", previewStockValue), "growx, wrap");
        kvRows.add(buildInspectorKvRow("Ngưỡng đặt lại:", previewReorderValue), "growx, wrap");
        kvRows.add(buildInspectorKvRow("Mã vạch:", previewBarcodeValue), "growx");

        inspectorCard.getBodyPanel().add(kvRows, "growx, aligny top, pushy, wrap");

        JPanel actionRow = new JPanel(new MigLayout("fillx, insets 6 0 0 0, gap 8", "[fill,grow][fill,grow][40!]", "[36!]"));
        actionRow.setOpaque(false);

        inspectorEditButton = new JButton("Chỉnh sửa");
        ActionToolbar.stylePrimaryButton(inspectorEditButton);
        inspectorEditButton.addActionListener(e -> openEditDialog());

        inspectorDetailButton = new JButton("Chi tiết");
        ActionToolbar.styleSecondaryButton(inspectorDetailButton);
        inspectorDetailButton.addActionListener(e -> openDetailDialog());

        inspectorDeleteButton = new JButton(VectorIcons.trashIcon(16, UiColors.STATUS_URGENT));
        ActionToolbar.styleSecondaryButton(inspectorDeleteButton);
        inspectorDeleteButton.setMargin(new Insets(4, 4, 4, 4));
        inspectorDeleteButton.setToolTipText("Xóa sản phẩm");
        inspectorDeleteButton.addActionListener(e -> deleteSelectedProduct());

        actionRow.add(inspectorEditButton, "h 36!, growx");
        actionRow.add(inspectorDetailButton, "h 36!, growx");
        actionRow.add(inspectorDeleteButton, "h 36!, w 40!");
        inspectorCard.getBodyPanel().add(actionRow, "growx, aligny bottom");

        return inspectorCard;
    }

    private JPanel buildInspectorKvRow(String caption, JLabel valueLabel) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(7, 0, 7, 0)
        ));
        JLabel cap = new JLabel(caption);
        cap.setFont(UiFonts.regular(13f));
        cap.setForeground(UiColors.TEXT_MUTED);
        row.add(cap, BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.EAST);
        return row;
    }

    private JLabel createInspectorRowValue(boolean bold) {
        JLabel label = new JLabel("—", SwingConstants.RIGHT);
        label.setFont(bold ? UiFonts.semiBold(13f) : UiFonts.regular(13f));
        label.setForeground(UiColors.TEXT_PRIMARY);
        return label;
    }

    private JLabel createFieldCaption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiFonts.medium(12.5f));
        label.setForeground(UiColors.TEXT_MUTED);
        return label;
    }

    public void refreshData() {
        boolean canEdit = !SessionManager.isLoggedIn() || SessionManager.isAdmin();
        roleNoticeLabel.setVisible(!canEdit);
        inspectorEditButton.setEnabled(canEdit);
        inspectorDeleteButton.setEnabled(canEdit);
        String tip = canEdit ? null : "Chỉ Quản lý mới có quyền sửa hoặc xóa sản phẩm";
        inspectorEditButton.setToolTipText(tip);
        inspectorDeleteButton.setToolTipText(canEdit ? "Xóa sản phẩm" : tip);
        loadCategoryFilter();
        applyFilter();
    }

    private void resetAndRefresh() {
        reloadingFilters = true;
        activeQuickTab = TAB_ALL;
        searchField.setText("");
        if (categoryFilterCombo.getItemCount() > 0) {
            categoryFilterCombo.setSelectedIndex(0);
        }
        reloadingFilters = false;
        updateQuickTabStyles();
        refreshData();
    }

    private void loadCategoryFilter() {
        reloadingFilters = true;
        Object previousSelection = categoryFilterCombo.getSelectedItem();
        categories.clear();
        categories.addAll(CategoryDao.findAll());

        categoryFilterCombo.removeAllItems();
        categoryFilterCombo.addItem(ALL_CATEGORIES_LABEL);
        for (Category category : categories) {
            categoryFilterCombo.addItem(category);
        }

        if (previousSelection instanceof Category prevCat) {
            for (int i = 1; i < categoryFilterCombo.getItemCount(); i++) {
                if (categoryFilterCombo.getItemAt(i) instanceof Category itemCat && itemCat.getId() == prevCat.getId()) {
                    categoryFilterCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        reloadingFilters = false;
    }

    private void applyFilter() {
        if (reloadingFilters) {
            return;
        }
        String keyword = searchField.getText() != null ? searchField.getText().trim() : "";
        Integer categoryId = null;
        Object selectedFilter = categoryFilterCombo.getSelectedItem();
        if (selectedFilter instanceof Category category) {
            categoryId = category.getId();
        }

        List<Product> totalProducts = ProductDao.findAll();
        JButton allTabButton = quickTabButtons.get(TAB_ALL);
        if (allTabButton != null) {
            allTabButton.setText("Tất cả • " + totalProducts.size());
        }

        List<Product> queried = ProductDao.search(keyword, categoryId);
        products.clear();
        for (Product product : queried) {
            if (matchesQuickTab(product)) {
                products.add(product);
            }
        }

        tableModel.setRowCount(0);
        for (Product product : products) {
            tableModel.addRow(new Object[]{
                    ShoeRenderer.createProductImageIcon(product, 46, 34),
                    product.getName(),
                    formatShortCategory(product.getCategoryName()),
                    product.getBrand(),
                    product.getSize(),
                    FormatUtils.formatCurrency(product.getSellingPrice()),
                    product.getStockQuantity(),
                    product.getStatus()
            });
        }

        if (!products.isEmpty()) {
            productTable.setRowSelectionInterval(0, 0);
            updatePreview(products.get(0));
        } else {
            updatePreview(null);
        }
    }

    private String formatShortCategory(String categoryName) {
        if (categoryName == null || categoryName.isBlank()) {
            return "";
        }
        String lower = categoryName.toLowerCase(Locale.ROOT);
        if (lower.contains("sneaker")) {
            return "Sneaker";
        }
        if (lower.contains("chạy bộ")) {
            return "Chạy bộ";
        }
        if (lower.contains("giày da")) {
            return "Giày da";
        }
        if (lower.contains("boot")) {
            return "Giày Boot";
        }
        if (lower.contains("sandal")) {
            return "Sandal";
        }
        return categoryName.trim();
    }

    private boolean matchesQuickTab(Product product) {
        String catLower = product.getCategoryName() != null ? product.getCategoryName().toLowerCase(Locale.ROOT) : "";
        return switch (activeQuickTab) {
            case TAB_RUNNING -> catLower.contains("chạy bộ");
            case TAB_SNEAKER -> catLower.contains("sneaker");
            case TAB_LEATHER -> catLower.contains("giày da");
            case TAB_LOW_STOCK -> product.getStockQuantity() <= product.getReorderLevel()
                    || (product.getStatus() != null && product.getStatus().contains("Sắp"));
            default -> true;
        };
    }

    private Product getSelectedProduct() {
        int row = productTable.getSelectedRow();
        if (row < 0 || row >= products.size()) {
            return null;
        }
        return products.get(row);
    }

    public Product getSelectedOrFirstProduct() {
        Product selected = getSelectedProduct();
        if (selected != null) {
            return selected;
        }
        return products.isEmpty() ? null : products.get(0);
    }

    private JTable buildExportTable() {
        String[] cols = {"Mã SP", "Mã vạch", "Tên sản phẩm", "Danh mục", "Thương hiệu",
                "Cỡ", "Màu", "Giá nhập", "Giá bán", "Tồn kho", "Ngưỡng đặt lại", "Trạng thái"};
        DefaultTableModel exportModel = new DefaultTableModel(cols, 0);
        for (Product product : products) {
            exportModel.addRow(new Object[]{
                    product.getProductCode(),
                    product.getBarcode() != null ? product.getBarcode() : "",
                    product.getName(),
                    product.getCategoryName(),
                    product.getBrand(),
                    product.getSize(),
                    product.getColor(),
                    product.getImportPrice(),
                    product.getSellingPrice(),
                    product.getStockQuantity(),
                    product.getReorderLevel(),
                    product.getStatus()
            });
        }
        JTable exportTable = TealHeaderPanel.createTable(exportModel);
        int[] widths = {75, 130, 220, 120, 110, 48, 80, 105, 105, 70, 95, 120};
        for (int i = 0; i < widths.length; i++) {
            exportTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        return exportTable;
    }

    private void updatePreviewFromSelection() {
        updatePreview(getSelectedProduct());
    }

    private void updatePreview(Product product) {
        if (product == null) {
            previewCodeChip.setText("—");
            previewImageLabel.setIcon(ShoeRenderer.createProductImageIcon(null, 268, 154));
            previewNameValue.setText("Chưa chọn sản phẩm");
            previewStatusDotLabel.setText("Không có dữ liệu");
            previewStatusDotLabel.setIcon(VectorIcons.statusDotIcon(6, UiColors.TEXT_MUTED));
            previewStatusDotLabel.setForeground(UiColors.TEXT_MUTED);
            previewBrandValue.setText("—");
            previewCategoryValue.setText("—");
            previewSizeColorValue.setText("—");
            previewImportPriceValue.setText("—");
            previewSellingPriceValue.setText("—");
            previewStockValue.setText("0 đôi");
            previewBarcodeValue.setText("—");
            previewReorderValue.setText("—");
            return;
        }

        previewCodeChip.setText(product.getProductCode());
        previewImageLabel.setIcon(ShoeRenderer.createProductImageIcon(product, 268, 154));
        previewNameValue.setText(product.getName());
        previewNameValue.setToolTipText(product.getName());
        previewBrandValue.setText(product.getBrand());
        previewCategoryValue.setText(product.getCategoryName());
        previewCategoryValue.setToolTipText(product.getCategoryName());
        previewSizeColorValue.setText("Cỡ " + product.getSize() + "  •  " + product.getColor());
        previewImportPriceValue.setText(FormatUtils.formatCurrency(product.getImportPrice()));
        previewSellingPriceValue.setText(FormatUtils.formatCurrency(product.getSellingPrice()));
        previewStockValue.setText(product.getStockQuantity() + " đôi");
        previewStockValue.setForeground(product.getStockQuantity() <= product.getReorderLevel() ? UiColors.STATUS_URGENT : UiColors.TEXT_PRIMARY);
        previewBarcodeValue.setText(product.getBarcode() != null && !product.getBarcode().isBlank() ? product.getBarcode() : "—");
        previewReorderValue.setText(product.getReorderLevel() + " đôi");

        String statusText = product.getStatus() != null ? product.getStatus() : "Đang kinh doanh";
        Color statusColor;
        if (statusText.contains("Ngừng")) {
            statusColor = UiColors.STATUS_URGENT;
        } else if (statusText.contains("Sắp") || product.getStockQuantity() <= product.getReorderLevel()) {
            statusColor = UiColors.STATUS_LOW_STOCK;
        } else {
            statusColor = UiColors.STATUS_ACTIVE;
        }
        previewStatusDotLabel.setText(statusText);
        previewStatusDotLabel.setIcon(VectorIcons.statusDotIcon(6, statusColor));
        previewStatusDotLabel.setForeground(statusColor);
    }

    public void openAddDialog() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền thêm sản phẩm.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (categories.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng tạo ít nhất một danh mục trước khi thêm sản phẩm.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        showProductFormDialog(null);
    }

    private void openEditDialog() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền chỉnh sửa sản phẩm.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Product selected = getSelectedProduct();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một sản phẩm giày cần chỉnh sửa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        showProductFormDialog(selected);
    }

    private void openDetailDialog() {
        Product selected = getSelectedProduct();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một sản phẩm để xem chi tiết.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null, "Chi tiết sản phẩm giày", true);
        dialog.setSize(600, 470);
        dialog.setLocationRelativeTo(this);

        TealHeaderPanel container = new TealHeaderPanel(
                "Chi tiết sản phẩm: " + selected.getProductCode(),
                new MigLayout("fill, insets 14, gap 14", "[200!][fill,grow]", "[fill,grow][]")
        );

        JLabel bigShoeLabel = new JLabel(ShoeRenderer.createProductImageIcon(selected, 192, 152));
        bigShoeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        bigShoeLabel.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        container.getBodyPanel().add(bigShoeLabel, "grow");

        JPanel details = new JPanel(new MigLayout("fillx, insets 0, gapy 7", "[110!][fill,grow]", ""));
        details.setOpaque(false);
        addDetailRow(details, "Mã sản phẩm:", selected.getProductCode());
        addDetailRow(details, "Tên giày:", selected.getName());
        addDetailRow(details, "Danh mục:", selected.getCategoryName());
        addDetailRow(details, "Thương hiệu:", selected.getBrand());
        addDetailRow(details, "Kích cỡ & Màu:", "Cỡ " + selected.getSize() + "  •  " + selected.getColor());
        addDetailRow(details, "Giá nhập:", FormatUtils.formatCurrency(selected.getImportPrice()));
        addDetailRow(details, "Giá bán:", FormatUtils.formatCurrency(selected.getSellingPrice()));
        addDetailRow(details, "Số lượng tồn:", selected.getStockQuantity() + " đôi");
        addDetailRow(details, "Ngưỡng đặt lại:", selected.getReorderLevel() + " đôi");
        addDetailRow(details, "Mã vạch:", selected.getBarcode());
        addDetailRow(details, "Trạng thái:", selected.getStatus());
        container.getBodyPanel().add(details, "grow, wrap");

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton closeButton = new JButton("Đóng");
        ActionToolbar.stylePrimaryButton(closeButton);
        closeButton.addActionListener(e -> dialog.dispose());
        footer.add(closeButton);
        container.getBodyPanel().add(footer, "span 2, growx");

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

    private void deleteSelectedProduct() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền xóa sản phẩm.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Product selected = getSelectedProduct();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn sản phẩm cần xóa.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn xóa sản phẩm \"" + selected.getName() + "\" — mã " + selected.getProductCode() + " không?",
                "Xác nhận xóa sản phẩm",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            ProductDao.delete(selected.getId());
            refreshData();
            JOptionPane.showMessageDialog(this, "Đã xóa sản phẩm thành công.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Không thể xóa", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showProductFormDialog(Product editingProduct) {
        boolean isEdit = editingProduct != null;
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null,
                isEdit ? "Cập nhật thông tin giày" : "Thêm sản phẩm giày mới", true);
        dialog.setSize(710, 610);
        dialog.setLocationRelativeTo(this);

        TealHeaderPanel container = new TealHeaderPanel(
                isEdit ? "Cập nhật sản phẩm giày" : "Thêm sản phẩm giày mới",
                new MigLayout("fill, insets 14, gap 14", "[210!][fill,grow]", "[fill,grow][]")
        );

        JLabel liveShoePreview = new JLabel();
        liveShoePreview.setHorizontalAlignment(SwingConstants.CENTER);
        liveShoePreview.setVerticalAlignment(SwingConstants.CENTER);
        liveShoePreview.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        liveShoePreview.setOpaque(true);
        liveShoePreview.setBackground(UiColors.SUBTLE_INSET);

        final String[] selectedImagePath = {isEdit ? editingProduct.getImagePath() : null};

        JLabel imageStatusLabel = new JLabel(
                selectedImagePath[0] != null && !selectedImagePath[0].isBlank() ? "Đã gắn ảnh sản phẩm" : "Ảnh minh họa mặc định",
                SwingConstants.CENTER
        );
        imageStatusLabel.setFont(UiFonts.regular(12f));
        imageStatusLabel.setForeground(UiColors.TEXT_MUTED);

        JButton chooseImageButton = new JButton("Chọn ảnh từ máy...", VectorIcons.imageIcon(16, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(chooseImageButton);

        JPanel previewBottom = new JPanel(new MigLayout("fillx, insets 0, gapy 5", "[fill,grow]", "[][]"));
        previewBottom.setOpaque(false);
        previewBottom.add(imageStatusLabel, "growx, wrap");
        previewBottom.add(chooseImageButton, "growx, h 34!, wmin pref");

        JPanel previewColumn = new JPanel(new BorderLayout(0, 8));
        previewColumn.setOpaque(false);
        previewColumn.add(liveShoePreview, BorderLayout.CENTER);
        previewColumn.add(previewBottom, BorderLayout.SOUTH);
        container.getBodyPanel().add(previewColumn, "grow");

        JPanel formPanel = new JPanel(new MigLayout("fillx, insets 0, gap 7", "[108!][fill,grow]", ""));
        formPanel.setOpaque(false);

        JTextField codeField = new JTextField(isEdit ? editingProduct.getProductCode() : ProductDao.generateNextCode());
        JTextField nameField = new JTextField(isEdit ? editingProduct.getName() : "");
        JComboBox<Category> categoryCombo = new JComboBox<>(categories.toArray(new Category[0]));
        if (isEdit) {
            for (int i = 0; i < categories.size(); i++) {
                if (categories.get(i).getId() == editingProduct.getCategoryId()) {
                    categoryCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        JTextField brandField = new JTextField(isEdit ? editingProduct.getBrand() : "");
        int initialSize = isEdit ? Math.max(15, Math.min(55, editingProduct.getSize())) : 41;
        JSpinner sizeSpinner = new JSpinner(new SpinnerNumberModel(initialSize, 15, 55, 1));
        JTextField colorField = new JTextField(isEdit ? editingProduct.getColor() : "Trắng");
        JTextField importPriceField = new JTextField(isEdit ? String.valueOf(editingProduct.getImportPrice()) : "800000");
        JTextField sellingPriceField = new JTextField(isEdit ? String.valueOf(editingProduct.getSellingPrice()) : "1200000");
        JSpinner stockSpinner = new JSpinner(new SpinnerNumberModel(isEdit ? editingProduct.getStockQuantity() : 10, 0, 10000, 1));
        JTextField barcodeField = new JTextField(isEdit && editingProduct.getBarcode() != null ? editingProduct.getBarcode() : "");
        barcodeField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Để trống để hệ thống tự sinh mã");
        barcodeField.setFont(UiFonts.mono(13f));
        JSpinner reorderSpinner = new JSpinner(new SpinnerNumberModel(isEdit ? editingProduct.getReorderLevel() : 5, 0, 1000, 1));
        JComboBox<String> statusCombo = new JComboBox<>(PRODUCT_STATUSES);
        if (isEdit && editingProduct.getStatus() != null) {
            statusCombo.setSelectedItem(editingProduct.getStatus());
        }

        Runnable updateLivePreview = () -> {
            Category selectedCat = (Category) categoryCombo.getSelectedItem();
            String catName = selectedCat != null ? selectedCat.getName() : "Sneaker";
            Product draft = new Product();
            draft.setProductCode(codeField.getText().trim());
            draft.setCategoryName(catName);
            draft.setBrand(brandField.getText().trim());
            draft.setColor(colorField.getText().trim());
            draft.setImagePath(selectedImagePath[0]);
            liveShoePreview.setIcon(ShoeRenderer.createProductImageIcon(draft, 192, 146));
        };
        updateLivePreview.run();

        chooseImageButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Chọn ảnh sản phẩm PNG, JPG, JPEG");
            chooser.setFileFilter(new FileNameExtensionFilter("Ảnh sản phẩm PNG, JPG, JPEG", "png", "jpg", "jpeg"));
            int result = chooser.showOpenDialog(dialog);
            if (result == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null) {
                File sourceFile = chooser.getSelectedFile();
                String lowerName = sourceFile.getName().toLowerCase(Locale.ROOT);
                String ext = ".png";
                if (lowerName.endsWith(".jpg")) {
                    ext = ".jpg";
                } else if (lowerName.endsWith(".jpeg")) {
                    ext = ".jpeg";
                }
                String safeCode = codeField.getText().trim().replaceAll("[^a-zA-Z0-9_-]", "").toLowerCase(Locale.ROOT);
                if (safeCode.isEmpty()) {
                    safeCode = "shoe";
                }
                String targetFileName = safeCode + "_" + System.currentTimeMillis() + ext;
                Path targetDir = DatabaseConnection.getAppHome().resolve("data").resolve("product-images");
                Path targetPath = targetDir.resolve(targetFileName);
                try {
                    Files.createDirectories(targetDir);
                    Files.copy(sourceFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);
                    selectedImagePath[0] = "data/product-images/" + targetFileName;
                    imageStatusLabel.setText(sourceFile.getName());
                    imageStatusLabel.setToolTipText(targetPath.toString());
                    updateLivePreview.run();
                } catch (IOException exception) {
                    JOptionPane.showMessageDialog(dialog, "Không thể sao chép tệp ảnh đã chọn.", "Lỗi tệp ảnh", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        categoryCombo.addActionListener(e -> updateLivePreview.run());
        DocumentListener previewDocListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateLivePreview.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateLivePreview.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateLivePreview.run();
            }
        };
        colorField.getDocument().addDocumentListener(previewDocListener);
        brandField.getDocument().addDocumentListener(previewDocListener);

        formPanel.add(createFieldCaption("Mã giày:"));
        formPanel.add(codeField, "h 32!, wrap");
        formPanel.add(createFieldCaption("Tên giày:"));
        formPanel.add(nameField, "h 32!, wrap");
        formPanel.add(createFieldCaption("Danh mục:"));
        formPanel.add(categoryCombo, "h 32!, wrap");
        formPanel.add(createFieldCaption("Thương hiệu:"));
        formPanel.add(brandField, "h 32!, wrap");
        formPanel.add(createFieldCaption("Kích cỡ:"));
        formPanel.add(sizeSpinner, "h 32!, wrap");
        formPanel.add(createFieldCaption("Màu sắc:"));
        formPanel.add(colorField, "h 32!, wrap");
        formPanel.add(createFieldCaption("Giá nhập:"));
        formPanel.add(importPriceField, "h 32!, wrap");
        formPanel.add(createFieldCaption("Giá bán:"));
        formPanel.add(sellingPriceField, "h 32!, wrap");
        formPanel.add(createFieldCaption("Tồn kho:"));
        formPanel.add(stockSpinner, "h 32!, wrap");
        formPanel.add(createFieldCaption("Ngưỡng đặt lại:"));
        formPanel.add(reorderSpinner, "h 32!, wrap");
        formPanel.add(createFieldCaption("Mã vạch:"));
        formPanel.add(barcodeField, "h 32!, wrap");
        formPanel.add(createFieldCaption("Trạng thái:"));
        formPanel.add(statusCombo, "h 32!, wrap");

        container.getBodyPanel().add(formPanel, "grow, wrap");

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonRow.setOpaque(false);

        JButton cancelButton = new JButton("Hủy bỏ");
        ActionToolbar.styleSecondaryButton(cancelButton);
        cancelButton.addActionListener(e -> dialog.dispose());

        JButton saveButton = new JButton(isEdit ? "Lưu thay đổi" : "Thêm sản phẩm");
        ActionToolbar.stylePrimaryButton(saveButton);

        saveButton.addActionListener(e -> {
            String code = codeField.getText().trim();
            String name = nameField.getText().trim();
            Category selectedCategory = (Category) categoryCombo.getSelectedItem();
            String brand = brandField.getText().trim();
            int size = (Integer) sizeSpinner.getValue();
            String color = colorField.getText().trim();
            long importPrice = FormatUtils.parseCurrency(importPriceField.getText());
            long sellingPrice = FormatUtils.parseCurrency(sellingPriceField.getText());
            int stock = (Integer) stockSpinner.getValue();
            String status = (String) statusCombo.getSelectedItem();
            String barcode = barcodeField.getText().trim();
            int reorderLevel = (Integer) reorderSpinner.getValue();
            if (!barcode.isEmpty() && (!Code128.isEncodable(barcode) || barcode.length() > 32)) {
                JOptionPane.showMessageDialog(dialog, "Mã vạch chỉ được chứa ký tự ASCII không dấu (tối đa 32 ký tự).", "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (code.isBlank() || name.isBlank() || brand.isBlank() || color.isBlank() || selectedCategory == null) {
                JOptionPane.showMessageDialog(dialog, "Vui lòng nhập đầy đủ các trường thông tin bắt buộc.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (importPrice < 0 || sellingPrice <= 0) {
                JOptionPane.showMessageDialog(dialog, "Giá nhập không được âm và giá bán phải lớn hơn 0.", "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (sellingPrice < importPrice) {
                JOptionPane.showMessageDialog(dialog, "Giá bán không được thấp hơn giá nhập.", "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Product payload = new Product(
                    isEdit ? editingProduct.getId() : 0,
                    code,
                    name,
                    selectedCategory.getId(),
                    selectedCategory.getName(),
                    brand,
                    size,
                    color,
                    importPrice,
                    sellingPrice,
                    stock,
                    status,
                    selectedImagePath[0]
            );
            payload.setBarcode(isEdit ? barcode : (barcode.isEmpty() ? null : barcode));
            payload.setReorderLevel(reorderLevel);

            try {
                if (isEdit) {
                    ProductDao.update(payload);
                } else {
                    ProductDao.insert(payload);
                }
                dialog.dispose();
                refreshData();
                JOptionPane.showMessageDialog(
                        this,
                        isEdit ? "Cập nhật sản phẩm thành công." : "Thêm sản phẩm mới thành công.",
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
