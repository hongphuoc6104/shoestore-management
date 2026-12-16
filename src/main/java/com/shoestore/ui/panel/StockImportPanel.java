package com.shoestore.ui.panel;

import com.shoestore.dao.ProductDao;
import com.shoestore.dao.StockImportDao;
import com.shoestore.model.Product;
import com.shoestore.model.StockImport;
import com.shoestore.model.StockImportItem;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TableExport;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.FormatUtils;
import com.shoestore.util.SessionManager;
import com.shoestore.util.ShoeRenderer;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class StockImportPanel extends JPanel {

    private static final String[] DEFAULT_SUPPLIERS = {
            "Công ty TNHH SX Hàng Tiêu Dùng Bình Tiên Biti's",
            "Công ty TNHH Nike Việt Nam Distribution",
            "Công ty TNHH Adidas Việt Nam",
            "Nhà phân phối Giày Da Đông Hải TP.HCM",
            "Tổng kho Sneaker Chính Hãng Sài Gòn"
    };

    private final List<Product> availableProducts = new ArrayList<>();
    private final List<StockImportItem> pendingItems = new ArrayList<>();
    private final List<StockImport> historicalImports = new ArrayList<>();

    private JLabel roleNoticeLabel;
    private JTextField productSearchField;
    private JTable productTable;
    private DefaultTableModel productTableModel;

    private JLabel shoeThumbLabel;
    private JTextField selectedCodeField;
    private JTextField selectedNameField;
    private JTextField newImportPriceField;
    private JSpinner importQuantitySpinner;
    private JButton addItemButton;
    private JButton updateQuantityButton;
    private JButton removeLineButton;

    private JTable pendingItemsTable;
    private DefaultTableModel pendingItemsModel;

    private JTextField importCodeField;
    private JTextField employeeNameField;
    private JComboBox<String> supplierCombo;
    private JTextField totalLinesField;
    private JTextField totalPairsField;
    private JLabel totalCostLabel;
    private JButton clearReceiptButton;
    private JButton submitImportButton;

    private JTextField historySearchField;
    private JTable historyMasterTable;
    private DefaultTableModel historyMasterModel;
    private JTable historyDetailTable;
    private DefaultTableModel historyDetailModel;

    public StockImportPanel() {
        super(new MigLayout("fill, insets 8 10 10 10, gap 6", "[fill,grow]", ""));
        setBackground(UiColors.WORKSPACE_BG);

        roleNoticeLabel = new JLabel("Chế độ chỉ xem: Tài khoản Nhân viên chỉ được tra cứu lịch sử nhập kho, không có quyền tạo phiếu nhập mới.");
        roleNoticeLabel.setOpaque(true);
        roleNoticeLabel.setBackground(UiColors.SUBTLE_INSET);
        roleNoticeLabel.setForeground(UiColors.TEXT_MUTED);
        roleNoticeLabel.setFont(UiFonts.semiBold(12.5f));
        roleNoticeLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        roleNoticeLabel.setVisible(false);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(UiFonts.semiBold(13.5f));
        tabbedPane.setBackground(UiColors.CARD_BG);
        tabbedPane.addTab("1. Tạo phiếu nhập kho", VectorIcons.importIcon(16), buildCreateImportTab());
        tabbedPane.addTab("2. Lịch sử phiếu nhập", VectorIcons.detailIcon(16), buildImportHistoryTab());

        add(roleNoticeLabel, "growx, hidemode 3, wrap");
        add(tabbedPane, "grow, push");
        refreshData();
    }

    private JPanel buildCreateImportTab() {
        JPanel createPanel = new JPanel(new MigLayout("fill, insets 8, gap 10", "[fill,grow 63][fill,grow 37]", "[fill,grow]"));
        createPanel.setBackground(UiColors.WORKSPACE_BG);

        createPanel.add(buildLeftImportWorkspace(), "grow, w 0:0:");
        createPanel.add(buildRightImportReceiptCard(), "grow, w 0:0:");
        return createPanel;
    }

    private JPanel buildLeftImportWorkspace() {
        JPanel leftPanel = new JPanel(new MigLayout("fill, insets 0, gap 6", "[fill,grow]", "[46%,fill,grow][][40%,fill,grow]"));
        leftPanel.setOpaque(false);

        leftPanel.add(buildProductSelectorBox(), "grow, wmin 0, hmin 0, wrap");
        leftPanel.add(buildItemInputFormBox(), "growx, wmin 0, wrap");
        leftPanel.add(buildPendingItemsBox(), "grow, wmin 0, hmin 0");
        return leftPanel;
    }

    private TealHeaderPanel buildProductSelectorBox() {
        TealHeaderPanel productBox = new TealHeaderPanel(
                "Chọn mẫu giày để nhập kho",
                new MigLayout("fill, insets 0, gap 6", "[fill,grow]", "[][fill,grow]")
        );
        productBox.setBodyPadding(6, 10, 8, 10);

        JPanel searchRow = new JPanel(new MigLayout("fillx, insets 0, gap 8", "[][fill,grow][pref!]", "[center]"));
        searchRow.setOpaque(false);

        productSearchField = new JTextField();
        productSearchField.setFont(UiFonts.regular(13f));
        productSearchField.putClientProperty("JTextField.placeholderText", "Tìm nhanh theo mã giày, tên giày, hãng sản xuất...");
        productSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                loadProductList();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                loadProductList();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                loadProductList();
            }
        });

        JButton refreshProductsButton = new JButton("Làm mới", VectorIcons.refreshIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(refreshProductsButton);
        refreshProductsButton.addActionListener(event -> {
            productSearchField.setText("");
            loadProductList();
        });

        searchRow.add(createFieldLabel("Tìm sản phẩm:"));
        searchRow.add(productSearchField, "growx, wmin 60, h 30!");
        searchRow.add(refreshProductsButton, "h 30!, wmin pref");

        String[] columns = {"Mã", "Tên giày", "Cỡ • Màu", "Giá nhập cũ", "Tồn kho"};
        productTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        productTable = createImportTable(productTableModel);
        productTable.getColumnModel().getColumn(0).setPreferredWidth(56);
        productTable.getColumnModel().getColumn(0).setMinWidth(52);
        productTable.getColumnModel().getColumn(0).setMaxWidth(64);
        productTable.getColumnModel().getColumn(1).setPreferredWidth(186);
        productTable.getColumnModel().getColumn(1).setMinWidth(144);
        productTable.getColumnModel().getColumn(2).setPreferredWidth(132);
        productTable.getColumnModel().getColumn(2).setMinWidth(114);
        productTable.getColumnModel().getColumn(3).setPreferredWidth(112);
        productTable.getColumnModel().getColumn(3).setMinWidth(106);
        productTable.getColumnModel().getColumn(4).setPreferredWidth(68);
        productTable.getColumnModel().getColumn(4).setMinWidth(64);
        productTable.getColumnModel().getColumn(4).setMaxWidth(78);

        DefaultTableCellRenderer leftRenderer = createAlignedRenderer(SwingConstants.LEFT);
        DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER);
        DefaultTableCellRenderer rightRenderer = createAlignedRenderer(SwingConstants.RIGHT);
        productTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        productTable.getColumnModel().getColumn(1).setCellRenderer(leftRenderer);
        productTable.getColumnModel().getColumn(2).setCellRenderer(centerRenderer);
        productTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);
        productTable.getColumnModel().getColumn(4).setCellRenderer(centerRenderer);

        productTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                populateSelectedProductToForm();
            }
        });

        JScrollPane scrollPane = new JScrollPane(productTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);

        productBox.getBodyPanel().add(searchRow, "growx, wmin 0, wrap");
        productBox.getBodyPanel().add(scrollPane, "grow, wmin 0, hmin 0");
        return productBox;
    }

    private TealHeaderPanel buildItemInputFormBox() {
        TealHeaderPanel formCard = new TealHeaderPanel(
                "Chi tiết mặt hàng đưa vào phiếu nhập",
                new MigLayout("fillx, insets 0, gap 10", "[98!][fill,grow]", "[fill]")
        );
        formCard.setBodyPadding(6, 10, 8, 10);

        shoeThumbLabel = new JLabel("", SwingConstants.CENTER);
        shoeThumbLabel.setPreferredSize(new Dimension(96, 74));
        shoeThumbLabel.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        shoeThumbLabel.setOpaque(true);
        shoeThumbLabel.setBackground(UiColors.WORKSPACE_BG);
        shoeThumbLabel.setIcon(ShoeRenderer.createProductImageIcon(null, 94, 72));

        JPanel fieldsAndButtons = new JPanel(new MigLayout(
                "fillx, insets 0, gapx 8, gapy 4",
                "[right][fill,grow][right][fill,grow]",
                "[][][][]"
        ));
        fieldsAndButtons.setOpaque(false);

        selectedNameField = createReadOnlyField(true);
        selectedCodeField = createReadOnlyField(true);
        selectedCodeField.setForeground(UiColors.PRIMARY);
        newImportPriceField = new JTextField("0");
        newImportPriceField.setFont(UiFonts.semiBold(13f));
        importQuantitySpinner = new JSpinner(new SpinnerNumberModel(10, 1, 2000, 1));
        importQuantitySpinner.setFont(UiFonts.semiBold(13f));

        addItemButton = new JButton("Thêm vào phiếu", VectorIcons.plusIcon(14, Color.WHITE));
        ActionToolbar.stylePrimaryButton(addItemButton);
        addItemButton.setMargin(new Insets(4, 10, 4, 10));
        addItemButton.addActionListener(event -> addSelectedProductToImportList());

        updateQuantityButton = new JButton("Sửa SL", VectorIcons.editIcon(14, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(updateQuantityButton);
        updateQuantityButton.setMargin(new Insets(4, 10, 4, 10));
        updateQuantityButton.addActionListener(event -> updateSelectedPendingItem());

        removeLineButton = new JButton("Xóa dòng", VectorIcons.trashIcon(14, UiColors.STATUS_URGENT));
        ActionToolbar.styleDangerOutlineButton(removeLineButton);
        removeLineButton.setMargin(new Insets(4, 10, 4, 10));
        removeLineButton.addActionListener(event -> removeSelectedPendingItem());

        JPanel buttonBar = new JPanel(new MigLayout("insets 2 0 0 0, gap 6", "[pref!][pref!][pref!]", "[28!]"));
        buttonBar.setOpaque(false);
        buttonBar.add(addItemButton, "growy, wmin pref");
        buttonBar.add(updateQuantityButton, "growy, wmin pref");
        buttonBar.add(removeLineButton, "growy, wmin pref");

        fieldsAndButtons.add(createFieldLabel("Tên giày:"));
        fieldsAndButtons.add(selectedNameField, "span 3, growx, wmin 0, h 24!, wrap");

        fieldsAndButtons.add(createFieldLabel("Mã giày:"));
        fieldsAndButtons.add(selectedCodeField, "growx, wmin 0, h 24!");
        fieldsAndButtons.add(createFieldLabel("SL nhập:"));
        fieldsAndButtons.add(importQuantitySpinner, "growx, wmin 60, h 24!, wrap");

        fieldsAndButtons.add(createFieldLabel("Giá nhập:"));
        fieldsAndButtons.add(newImportPriceField, "span 3, growx, wmin 0, h 24!, wrap");

        fieldsAndButtons.add(buttonBar, "span 4, align right");

        formCard.getBodyPanel().add(shoeThumbLabel, "aligny center");
        formCard.getBodyPanel().add(fieldsAndButtons, "grow, wmin 0");
        return formCard;
    }

    private TealHeaderPanel buildPendingItemsBox() {
        TealHeaderPanel pendingBox = new TealHeaderPanel("Danh sách mặt hàng trong phiếu nhập hiện tại");
        pendingBox.setBodyPadding(6, 10, 8, 10);

        String[] columns = {"Mã", "Tên giày", "Cỡ • Màu", "SL", "Giá nhập", "Thành tiền"};
        pendingItemsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        pendingItemsTable = createImportTable(pendingItemsModel);
        pendingItemsTable.getColumnModel().getColumn(0).setPreferredWidth(54);
        pendingItemsTable.getColumnModel().getColumn(0).setMinWidth(50);
        pendingItemsTable.getColumnModel().getColumn(0).setMaxWidth(62);
        pendingItemsTable.getColumnModel().getColumn(1).setPreferredWidth(156);
        pendingItemsTable.getColumnModel().getColumn(1).setMinWidth(118);
        pendingItemsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        pendingItemsTable.getColumnModel().getColumn(2).setMinWidth(104);
        pendingItemsTable.getColumnModel().getColumn(3).setPreferredWidth(54);
        pendingItemsTable.getColumnModel().getColumn(3).setMinWidth(48);
        pendingItemsTable.getColumnModel().getColumn(3).setMaxWidth(66);
        pendingItemsTable.getColumnModel().getColumn(4).setPreferredWidth(108);
        pendingItemsTable.getColumnModel().getColumn(4).setMinWidth(102);
        pendingItemsTable.getColumnModel().getColumn(5).setPreferredWidth(118);
        pendingItemsTable.getColumnModel().getColumn(5).setMinWidth(112);

        DefaultTableCellRenderer leftRenderer = createAlignedRenderer(SwingConstants.LEFT);
        DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER);
        DefaultTableCellRenderer rightRenderer = createAlignedRenderer(SwingConstants.RIGHT);
        pendingItemsTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        pendingItemsTable.getColumnModel().getColumn(1).setCellRenderer(leftRenderer);
        pendingItemsTable.getColumnModel().getColumn(2).setCellRenderer(centerRenderer);
        pendingItemsTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        pendingItemsTable.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);
        pendingItemsTable.getColumnModel().getColumn(5).setCellRenderer(rightRenderer);

        pendingItemsTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                populateSelectedPendingItemToForm();
            }
        });

        JButton pendingExcelButton = TableExport.createExcelButton();
        pendingExcelButton.addActionListener(event -> TableExport.exportExcel(
                this, "phieu_nhap_dang_lap", "Phiếu nhập đang lập", pendingItemsTable));
        JButton pendingPrintButton = TableExport.createPrintButton();
        pendingPrintButton.addActionListener(event -> TableExport.printTable(
                this, pendingItemsTable, "Phiếu nhập kho đang lập"));
        JPanel pendingActions = new JPanel(new MigLayout("insets 0, gap 6", "[pref!][pref!]", "[center]"));
        pendingActions.setOpaque(false);
        pendingActions.add(pendingExcelButton, "h 28!, wmin pref");
        pendingActions.add(pendingPrintButton, "h 28!, wmin pref");
        pendingBox.setHeaderRightComponent(pendingActions);

        JScrollPane scrollPane = new JScrollPane(pendingItemsTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        pendingBox.getBodyPanel().add(scrollPane, BorderLayout.CENTER);
        return pendingBox;
    }

    private TealHeaderPanel buildRightImportReceiptCard() {
        TealHeaderPanel receiptCard = new TealHeaderPanel("Thông tin phiếu nhập kho");
        receiptCard.setBodyPadding(0, 0, 0, 0);

        JPanel formPanel = new JPanel(new MigLayout(
                "fillx, insets 12 14 12 14, gapy 7",
                "[fill,grow]",
                "[][][][][][][][][grow][][]"
        ));
        formPanel.setBackground(UiColors.CARD_BG);

        importCodeField = createReadOnlyField(true);
        importCodeField.setForeground(UiColors.PRIMARY);

        employeeNameField = createReadOnlyField(false);

        supplierCombo = new JComboBox<>(DEFAULT_SUPPLIERS);
        supplierCombo.setEditable(true);
        supplierCombo.setFont(UiFonts.regular(13f));
        supplierCombo.setPrototypeDisplayValue("Nhà phân phối Giày VN");
        supplierCombo.setPreferredSize(new Dimension(180, 30));
        supplierCombo.setMinimumSize(new Dimension(120, 30));

        totalLinesField = createReadOnlyField(true);
        totalPairsField = createReadOnlyField(true);

        JPanel summaryGrid = new JPanel(new MigLayout("fillx, insets 10 12 10 12, gap 8", "[][fill,grow]", "[][]"));
        summaryGrid.setBackground(UiColors.SUBTLE_INSET);
        summaryGrid.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        summaryGrid.add(createFieldLabel("Số dòng sản phẩm:"));
        summaryGrid.add(totalLinesField, "growx, h 28!, wrap");
        summaryGrid.add(createFieldLabel("Tổng số lượng đôi:"));
        summaryGrid.add(totalPairsField, "growx, h 28!");

        JPanel totalBox = new JPanel(new MigLayout("fillx, insets 12 14 12 14, gap 4", "[fill,grow]", "[][]"));
        totalBox.setBackground(UiColors.PRIMARY_LIGHT);
        totalBox.setBorder(BorderFactory.createLineBorder(UiColors.PRIMARY_BORDER, 1));

        JLabel totalTitle = new JLabel("Tổng tiền nhập kho:");
        totalTitle.setFont(UiFonts.semiBold(12.5f));
        totalTitle.setForeground(UiColors.PRIMARY_DARK);

        totalCostLabel = new JLabel("0 VNĐ");
        totalCostLabel.setFont(UiFonts.bold(20f));
        totalCostLabel.setForeground(UiColors.PRIMARY);

        totalBox.add(totalTitle, "wrap");
        totalBox.add(totalCostLabel);

        clearReceiptButton = new JButton("Làm mới phiếu nhập", VectorIcons.refreshIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(clearReceiptButton);
        clearReceiptButton.addActionListener(event -> resetImportForm());

        submitImportButton = new JButton("Nhập hàng & cập nhật kho");
        ActionToolbar.stylePrimaryButton(submitImportButton);
        submitImportButton.setFont(UiFonts.semiBold(13.5f));
        submitImportButton.addActionListener(event -> submitStockImport());

        formPanel.add(createFieldLabel("Mã phiếu nhập tự động:"), "wrap");
        formPanel.add(importCodeField, "growx, wmin 0, h 30!, wrap");

        formPanel.add(createFieldLabel("Nhân viên nhập kho:"), "wrap");
        formPanel.add(employeeNameField, "growx, wmin 0, h 30!, wrap");

        formPanel.add(createFieldLabel("Nhà cung cấp giày dép:"), "wrap");
        formPanel.add(supplierCombo, "growx, wmin 0, h 30!, wrap");

        formPanel.add(summaryGrid, "growx, wmin 0, gaptop 4, wrap");
        formPanel.add(totalBox, "growx, wmin 0, gaptop 4, wrap");

        formPanel.add(new JLabel(), "growy, pushy, wrap");
        formPanel.add(clearReceiptButton, "growx, wmin 0, h 34!, wrap");
        formPanel.add(submitImportButton, "growx, wmin 0, h 40!");

        JScrollPane formScroll = new JScrollPane(
                formPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.getViewport().setBackground(UiColors.CARD_BG);
        formScroll.getVerticalScrollBar().setUnitIncrement(18);
        receiptCard.getBodyPanel().add(formScroll, BorderLayout.CENTER);
        return receiptCard;
    }

    private JPanel buildImportHistoryTab() {
        JPanel historyPanel = new JPanel(new MigLayout("fill, insets 8, gap 8", "[fill,grow]", "[][52%,fill,grow][48%,fill,grow]"));
        historyPanel.setBackground(UiColors.WORKSPACE_BG);

        JPanel searchBar = new JPanel(new MigLayout("fillx, insets 8 12 8 12, gap 8", "[][fill,grow][pref!][pref!][pref!][pref!][pref!]", "[center]"));
        searchBar.setBackground(UiColors.CARD_BG);
        searchBar.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        historySearchField = new JTextField();
        historySearchField.setFont(UiFonts.regular(13.5f));
        historySearchField.putClientProperty("JTextField.placeholderText", "Tìm theo mã phiếu nhập, tên nhà cung cấp, nhân viên nhập...");
        historySearchField.addActionListener(event -> loadImportHistory());

        JButton searchButton = new JButton("Tìm kiếm", VectorIcons.searchIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(searchButton);
        searchButton.addActionListener(event -> loadImportHistory());

        JButton refreshButton = new JButton("Làm mới", VectorIcons.refreshIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(event -> {
            historySearchField.setText("");
            loadImportHistory();
        });

        JButton viewReceiptButton = new JButton("Xem phiếu nhập kho", VectorIcons.detailIcon(15, Color.WHITE));
        ActionToolbar.stylePrimaryButton(viewReceiptButton);
        viewReceiptButton.addActionListener(event -> previewSelectedImportReceipt());

        searchBar.add(createFieldLabel("Tra cứu phiếu nhập:"));
        searchBar.add(historySearchField, "growx, h 36!");
        searchBar.add(searchButton, "h 36!, wmin pref");
        searchBar.add(refreshButton, "h 36!, wmin pref");
        searchBar.add(viewReceiptButton, "h 36!, wmin pref");

        JButton historyExcelButton = TableExport.createExcelButton();
        historyExcelButton.addActionListener(event -> TableExport.exportExcel(this, "lich_su_nhap_kho", List.of(
                new TableExport.SheetSource("Phiếu nhập kho", historyMasterTable),
                new TableExport.SheetSource("Chi tiết phiếu đang chọn", historyDetailTable))));
        JButton historyPrintButton = TableExport.createPrintButton();
        historyPrintButton.addActionListener(event -> TableExport.printTable(
                this, historyMasterTable, "Danh sách phiếu nhập kho"));
        searchBar.add(historyExcelButton, "h 36!, wmin pref");
        searchBar.add(historyPrintButton, "h 36!, wmin pref");

        TealHeaderPanel masterCard = new TealHeaderPanel("Danh sách phiếu nhập kho");
        masterCard.setBodyPadding(6, 6, 6, 6);
        String[] masterColumns = {"Mã phiếu nhập", "Nhà cung cấp", "Nhân viên nhập", "Ngày nhập kho", "Tổng tiền nhập"};
        historyMasterModel = new DefaultTableModel(masterColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        historyMasterTable = createImportTable(historyMasterModel);

        DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER);
        DefaultTableCellRenderer rightRenderer = createAlignedRenderer(SwingConstants.RIGHT);
        historyMasterTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        historyMasterTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        historyMasterTable.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);

        historyMasterTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                loadSelectedImportItems();
            }
        });

        JScrollPane masterScroll = new JScrollPane(historyMasterTable);
        masterScroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        masterCard.getBodyPanel().add(masterScroll, BorderLayout.CENTER);

        TealHeaderPanel detailCard = new TealHeaderPanel("Chi tiết mặt hàng trong phiếu nhập đã chọn");
        detailCard.setBodyPadding(6, 6, 6, 6);
        String[] detailColumns = {"STT", "Mã giày", "Tên sản phẩm giày", "Kích cỡ", "Màu sắc", "Số lượng nhập", "Đơn giá nhập", "Thành tiền"};
        historyDetailModel = new DefaultTableModel(detailColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        historyDetailTable = createImportTable(historyDetailModel);
        historyDetailTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        historyDetailTable.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
        historyDetailTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        historyDetailTable.getColumnModel().getColumn(4).setCellRenderer(centerRenderer);
        historyDetailTable.getColumnModel().getColumn(5).setCellRenderer(centerRenderer);
        historyDetailTable.getColumnModel().getColumn(6).setCellRenderer(rightRenderer);
        historyDetailTable.getColumnModel().getColumn(7).setCellRenderer(rightRenderer);

        JScrollPane detailScroll = new JScrollPane(historyDetailTable);
        detailScroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        detailCard.getBodyPanel().add(detailScroll, BorderLayout.CENTER);

        historyPanel.add(searchBar, "growx, wrap");
        historyPanel.add(masterCard, "grow, wrap");
        historyPanel.add(detailCard, "grow");
        return historyPanel;
    }

    public void refreshData() {
        boolean canEdit = !SessionManager.isLoggedIn() || SessionManager.isAdmin();
        applyRbacControls(canEdit);

        importCodeField.setText(StockImportDao.generateNextCode());
        employeeNameField.setText(SessionManager.getCurrentDisplayName());

        loadProductList();
        refreshPendingTable();
        loadImportHistory();
    }

    /** Populates a sample pending import line for headless screenshot capture only. */
    public void prepareSampleStateForScreenshot() {
        refreshData();
        pendingItems.clear();
        if (!availableProducts.isEmpty()) {
            Product first = availableProducts.get(0);
            int seedQty = 10;
            pendingItems.add(new StockImportItem(
                    first.getId(),
                    first.getProductCode(),
                    first.getName(),
                    first.getSize(),
                    first.getColor(),
                    seedQty,
                    first.getImportPrice(),
                    Math.multiplyExact((long) seedQty, first.getImportPrice())
            ));
        }
        refreshPendingTable();
    }

    private void applyRbacControls(boolean canEdit) {
        roleNoticeLabel.setVisible(!canEdit);
        String tip = canEdit ? null : "Chỉ Quản lý mới có quyền lập phiếu nhập kho";
        JComponent[] writeControls = {
                addItemButton, updateQuantityButton, removeLineButton,
                clearReceiptButton, submitImportButton, supplierCombo,
                newImportPriceField, importQuantitySpinner
        };
        for (JComponent control : writeControls) {
            if (control != null) {
                control.setEnabled(canEdit);
                control.setToolTipText(tip);
            }
        }
    }

    private void loadProductList() {
        String keyword = productSearchField != null ? productSearchField.getText().trim() : "";
        availableProducts.clear();
        availableProducts.addAll(ProductDao.search(keyword, null));

        productTableModel.setRowCount(0);
        for (Product product : availableProducts) {
            productTableModel.addRow(new Object[]{
                    product.getProductCode(),
                    product.getName(),
                    "Cỡ " + product.getSize() + " • " + product.getColor(),
                    FormatUtils.formatCurrency(product.getImportPrice()),
                    product.getStockQuantity() + " đôi"
            });
        }

        if (!availableProducts.isEmpty()) {
            productTable.setRowSelectionInterval(0, 0);
            populateSelectedProductToForm();
        }
    }

    private void populateSelectedProductToForm() {
        int selectedRow = productTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= availableProducts.size()) {
            return;
        }
        Product product = availableProducts.get(selectedRow);
        shoeThumbLabel.setIcon(ShoeRenderer.createProductImageIcon(product, 94, 72));
        selectedCodeField.setText(product.getProductCode());
        selectedNameField.setText(product.getName());
        selectedNameField.setToolTipText(product.getName());
        selectedNameField.setCaretPosition(0);
        newImportPriceField.setText(FormatUtils.formatNumber(product.getImportPrice()));
        importQuantitySpinner.setValue(10);
    }

    private void populateSelectedPendingItemToForm() {
        int selectedRow = pendingItemsTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= pendingItems.size()) {
            return;
        }
        StockImportItem item = pendingItems.get(selectedRow);
        Product matched = findProductForItem(item);
        shoeThumbLabel.setIcon(ShoeRenderer.createProductImageIcon(matched, 94, 72));
        selectedCodeField.setText(item.getProductCode());
        selectedNameField.setText(item.getProductName());
        selectedNameField.setToolTipText(item.getProductName());
        selectedNameField.setCaretPosition(0);
        newImportPriceField.setText(FormatUtils.formatNumber(item.getImportPrice()));
        importQuantitySpinner.setValue(item.getQuantity());
    }

    private Product findProductForItem(StockImportItem item) {
        for (Product candidate : availableProducts) {
            if (candidate.getId() == item.getProductId()) {
                return candidate;
            }
        }
        Product fallback = new Product();
        fallback.setId(item.getProductId());
        fallback.setProductCode(item.getProductCode());
        fallback.setName(item.getProductName());
        fallback.setColor(item.getColor());
        return fallback;
    }

    private void addSelectedProductToImportList() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền thêm hàng vào phiếu nhập kho.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int selectedRow = productTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= availableProducts.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một sản phẩm giày ở bảng trên để thêm vào phiếu nhập!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Product product = availableProducts.get(selectedRow);
        int quantity = ((Number) importQuantitySpinner.getValue()).intValue();
        long importPrice = FormatUtils.parseCurrency(newImportPriceField.getText());
        if (importPrice <= 0) {
            JOptionPane.showMessageDialog(this, "Giá nhập mới phải lớn hơn 0 VNĐ!", "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
            return;
        }

        for (StockImportItem existing : pendingItems) {
            if (existing.getProductId() == product.getId()) {
                int updatedQty = Math.addExact(existing.getQuantity(), quantity);
                existing.setQuantity(updatedQty);
                existing.setImportPrice(importPrice);
                existing.setSubtotal(Math.multiplyExact((long) updatedQty, importPrice));
                refreshPendingTable();
                return;
            }
        }

        pendingItems.add(new StockImportItem(
                product.getId(),
                product.getProductCode(),
                product.getName(),
                product.getSize(),
                product.getColor(),
                quantity,
                importPrice,
                Math.multiplyExact((long) quantity, importPrice)
        ));
        refreshPendingTable();
    }

    private void updateSelectedPendingItem() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            return;
        }
        int selectedRow = pendingItemsTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= pendingItems.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một dòng trong bảng mặt hàng phiếu nhập bên dưới để sửa số lượng/giá!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int quantity = ((Number) importQuantitySpinner.getValue()).intValue();
        long importPrice = FormatUtils.parseCurrency(newImportPriceField.getText());
        if (importPrice <= 0) {
            JOptionPane.showMessageDialog(this, "Giá nhập mới phải lớn hơn 0 VNĐ!", "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
            return;
        }
        StockImportItem item = pendingItems.get(selectedRow);
        item.setQuantity(quantity);
        item.setImportPrice(importPrice);
        item.setSubtotal(Math.multiplyExact((long) quantity, importPrice));
        refreshPendingTable();
        pendingItemsTable.setRowSelectionInterval(selectedRow, selectedRow);
    }

    private void removeSelectedPendingItem() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            return;
        }
        int selectedRow = pendingItemsTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= pendingItems.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng mặt hàng cần xóa khỏi phiếu nhập!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        pendingItems.remove(selectedRow);
        refreshPendingTable();
    }

    private void refreshPendingTable() {
        pendingItemsModel.setRowCount(0);
        int totalPairs = 0;
        long totalCost = 0L;

        for (StockImportItem item : pendingItems) {
            pendingItemsModel.addRow(new Object[]{
                    item.getProductCode(),
                    item.getProductName(),
                    "Cỡ " + item.getSize() + " • " + item.getColor(),
                    item.getQuantity() + " đôi",
                    FormatUtils.formatCurrency(item.getImportPrice()),
                    FormatUtils.formatCurrency(item.getSubtotal())
            });
            totalPairs += item.getQuantity();
            totalCost = Math.addExact(totalCost, item.getSubtotal());
        }

        totalLinesField.setText(pendingItems.size() + " mặt hàng");
        totalPairsField.setText(totalPairs + " đôi giày");
        totalCostLabel.setText(FormatUtils.formatCurrency(totalCost));
    }

    private void resetImportForm() {
        pendingItems.clear();
        importCodeField.setText(StockImportDao.generateNextCode());
        refreshPendingTable();
    }

    private void submitStockImport() {
        if (SessionManager.isLoggedIn() && !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền lập phiếu nhập kho.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (pendingItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Phiếu nhập kho đang trống! Vui lòng thêm ít nhất 1 mặt hàng giày cần nhập.", "Phiếu nhập trống", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Object supplierObj = supplierCombo.getEditor().getItem();
        String supplierName = supplierObj != null ? supplierObj.toString().trim() : "";
        if (supplierName.isEmpty() && supplierCombo.getSelectedItem() != null) {
            supplierName = supplierCombo.getSelectedItem().toString().trim();
        }
        if (supplierName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn hoặc nhập tên Nhà cung cấp!", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        long totalCost = 0L;
        for (StockImportItem item : pendingItems) {
            totalCost = Math.addExact(totalCost, item.getSubtotal());
        }

        String createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        StockImport stockImport = new StockImport(
                0,
                null,
                SessionManager.getCurrentEmployeeId(),
                SessionManager.getCurrentDisplayName(),
                supplierName,
                createdAt,
                totalCost
        );

        List<StockImportItem> itemsToSave = new ArrayList<>(pendingItems);
        try {
            StockImportDao.createStockImport(stockImport, itemsToSave);
            showImportReceiptDialog(stockImport, itemsToSave);
            resetImportForm();
            loadProductList();
            loadImportHistory();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, "Không thể lưu phiếu nhập kho: " + exception.getMessage(), "Lỗi giao dịch", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadImportHistory() {
        String keyword = historySearchField != null ? historySearchField.getText().trim() : "";
        historicalImports.clear();
        if (keyword.isEmpty()) {
            historicalImports.addAll(StockImportDao.findAll());
        } else {
            historicalImports.addAll(StockImportDao.search(keyword));
        }

        historyMasterModel.setRowCount(0);
        for (StockImport stockImport : historicalImports) {
            historyMasterModel.addRow(new Object[]{
                    stockImport.getImportCode(),
                    stockImport.getSupplierName(),
                    stockImport.getEmployeeName(),
                    stockImport.getCreatedAt(),
                    FormatUtils.formatCurrency(stockImport.getTotalCost())
            });
        }

        if (!historicalImports.isEmpty()) {
            historyMasterTable.setRowSelectionInterval(0, 0);
            loadSelectedImportItems();
        } else {
            historyDetailModel.setRowCount(0);
        }
    }

    private void loadSelectedImportItems() {
        int selectedRow = historyMasterTable.getSelectedRow();
        historyDetailModel.setRowCount(0);
        if (selectedRow < 0 || selectedRow >= historicalImports.size()) {
            return;
        }
        StockImport selectedImport = historicalImports.get(selectedRow);
        List<StockImportItem> items = StockImportDao.findItemsByImportId(selectedImport.getId());
        int index = 1;
        for (StockImportItem item : items) {
            historyDetailModel.addRow(new Object[]{
                    index++,
                    item.getProductCode(),
                    item.getProductName(),
                    "Cỡ " + item.getSize(),
                    item.getColor(),
                    item.getQuantity() + " đôi",
                    FormatUtils.formatCurrency(item.getImportPrice()),
                    FormatUtils.formatCurrency(item.getSubtotal())
            });
        }
    }

    private void previewSelectedImportReceipt() {
        int selectedRow = historyMasterTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= historicalImports.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một phiếu nhập kho trong danh sách để xem!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StockImport selected = historicalImports.get(selectedRow);
        List<StockImportItem> items = StockImportDao.findItemsByImportId(selected.getId());
        showImportReceiptDialog(selected, items);
    }

    private void showImportReceiptDialog(StockImport stockImport, List<StockImportItem> items) {
        StringBuilder receipt = new StringBuilder();
        receipt.append("==============================================================\n");
        receipt.append("            HỆ THỐNG CỬA HÀNG GIÀY DÉP SHOESTORE              \n");
        receipt.append("                 PHIẾU NHẬP KHO HÀNG HÓA                      \n");
        receipt.append("==============================================================\n");
        receipt.append(String.format("Mã phiếu nhập : %-18s Ngày nhập: %s\n", stockImport.getImportCode(), stockImport.getCreatedAt()));
        receipt.append(String.format("Nhà cung cấp  : %s\n", stockImport.getSupplierName()));
        receipt.append(String.format("Nhân viên nhập: %s\n", stockImport.getEmployeeName()));
        receipt.append("--------------------------------------------------------------\n");
        receipt.append(String.format("%-4s %-24s %-6s %-6s %18s\n", "STT", "Tên sản phẩm giày", "Cỡ", "SL", "Thành tiền"));
        receipt.append("--------------------------------------------------------------\n");

        int index = 1;
        for (StockImportItem item : items) {
            String shortName = item.getProductName().length() > 24
                    ? item.getProductName().substring(0, 24)
                    : item.getProductName();
            receipt.append(String.format(
                    "%-4d %-24s %-6d %-6d %18s\n",
                    index++,
                    shortName,
                    item.getSize(),
                    item.getQuantity(),
                    FormatUtils.formatCurrency(item.getSubtotal())
            ));
        }

        receipt.append("--------------------------------------------------------------\n");
        receipt.append(String.format("TỔNG TIỀN NHẬP KHO : %41s\n", FormatUtils.formatCurrency(stockImport.getTotalCost())));
        receipt.append("==============================================================\n");
        receipt.append("   Tồn kho và giá nhập sản phẩm đã được cập nhật thành công!  \n");

        JTextArea textArea = new JTextArea(receipt.toString(), 20, 64);
        textArea.setEditable(false);
        textArea.setFont(UiFonts.mono(12.5f));
        textArea.setBackground(UiColors.SUBTLE_INSET);
        textArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(textArea),
                "Phiếu Nhập Kho - " + stockImport.getImportCode(),
                JOptionPane.PLAIN_MESSAGE
        );
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiFonts.medium(12.5f));
        label.setForeground(UiColors.TEXT_MUTED);
        return label;
    }

    private JTextField createReadOnlyField(boolean bold) {
        JTextField field = new JTextField();
        field.setEditable(false);
        field.setBackground(UiColors.CARD_BG);
        field.setForeground(UiColors.TEXT_PRIMARY);
        field.setFont(bold ? UiFonts.semiBold(13f) : UiFonts.regular(13f));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(2, 6, 3, 6)
        ));
        return field;
    }

    private JTable createImportTable(TableModel model) {
        JTable table = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component component = super.prepareRenderer(renderer, row, column);
                if (component instanceof JComponent jc) {
                    Object value = getValueAt(row, column);
                    String text = value != null ? value.toString().trim() : "";
                    jc.setToolTipText(text.isEmpty() ? null : text);
                }
                return component;
            }
        };
        table.setRowHeight(33);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setGridColor(UiColors.BORDER);
        table.setSelectionBackground(UiColors.TABLE_SELECTION_BG);
        table.setSelectionForeground(UiColors.TEXT_PRIMARY);
        table.setFont(UiFonts.regular(13f));
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setBackground(UiColors.TABLE_HEADER_BG);
        header.setForeground(UiColors.TEXT_MUTED);
        header.setFont(UiFonts.semiBold(12f));
        header.setPreferredSize(new Dimension(100, 35));
        header.setReorderingAllowed(false);
        return table;
    }

    private DefaultTableCellRenderer createAlignedRenderer(int alignment) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                JLabel label = (JLabel) component;
                label.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
                label.setHorizontalAlignment(alignment);
                if (!isSelected) {
                    label.setBackground(row % 2 == 0 ? UiColors.CARD_BG : UiColors.TABLE_ALT_ROW_BG);
                    label.setForeground(UiColors.TEXT_PRIMARY);
                }
                return label;
            }
        };
    }
}
