package com.shoestore.ui.panel;

import com.shoestore.dao.CategoryDao;
import com.shoestore.dao.CustomerDao;
import com.shoestore.dao.InvoiceDao;
import com.shoestore.dao.ProductDao;
import com.shoestore.dao.PromotionDao;
import com.shoestore.model.Category;
import com.shoestore.model.Customer;
import com.shoestore.model.Invoice;
import com.shoestore.model.InvoiceItem;
import com.shoestore.model.Product;
import com.shoestore.model.Promotion;
import com.shoestore.model.PromotionType;
import com.shoestore.service.AprioriService;
import com.shoestore.service.AprioriService.AssociationRule;
import com.shoestore.service.DiscountService;
import com.shoestore.service.DiscountService.CartLine;
import com.shoestore.service.DiscountService.DiscountBreakdown;
import com.shoestore.service.LoyaltyTier;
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
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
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
import javax.swing.SwingUtilities;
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
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.print.PrinterException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class InvoicePanel extends JPanel {

    private static final int CROSS_SELL_DAYS = 90;
    private static final double CROSS_SELL_MIN_SUPPORT = 0.05;
    private static final double CROSS_SELL_MIN_CONFIDENCE = 0.30;
    private static final int CROSS_SELL_MAX_ITEMS = 5;

    private final JTabbedPane tabbedPane;

    private final List<Product> catalogProducts = new ArrayList<>();
    private final Map<Integer, Product> allProductsById = new HashMap<>();
    private final List<AssociationRule> cachedRules = new ArrayList<>();
    private final List<Promotion> activePromotions = new ArrayList<>();
    private final List<Product> suggestedProducts = new ArrayList<>();
    private final List<InvoiceItem> cartItems = new ArrayList<>();
    private final List<Invoice> historicalInvoices = new ArrayList<>();

    private boolean updatingCombos = false;
    private boolean suppressSearchFilter = false;
    private boolean updatingBreakdownControls = false;

    private JLabel shoePreviewLabel;
    private JTextField productCodeField;
    private JTextField productNameField;
    private JTextField categoryBrandField;
    private JTextField sizeColorField;
    private JTextField sellingPriceField;
    private JTextField stockQuantityField;

    private JComboBox<Category> categoryFilterCombo;
    private JTextField productSearchField;
    private JSpinner quantitySpinner;
    private JTable productCatalogTable;
    private DefaultTableModel productCatalogModel;

    private JTable crossSellTable;
    private DefaultTableModel crossSellModel;
    private JLabel crossSellHintLabel;

    private JTable cartTable;
    private DefaultTableModel cartTableModel;

    private JTextField invoiceCodeField;
    private JComboBox<Customer> customerCombo;
    private JLabel customerTierInfoLabel;
    private JTextField employeeNameField;

    private JLabel subtotalValueLabel;
    private JLabel promoDiscountValueLabel;
    private JLabel tierDiscountValueLabel;
    private JTextField manualDiscountField;
    private JCheckBox usePointsCheckBox;
    private JSpinner pointsToUseSpinner;
    private JLabel pointsDiscountValueLabel;
    private JLabel payableAmountLabel;
    private JLabel pointsEarnedValueLabel;
    private JTextField amountPaidField;
    private JTextField changeAmountField;

    private DiscountBreakdown currentBreakdown = DiscountService.calculate(0L, 0L, null, 0L, 0, 0);

    private JTextField invoiceHistorySearchField;
    private JTable invoiceHistoryTable;
    private DefaultTableModel invoiceHistoryModel;
    private JTable invoiceItemsDetailTable;
    private DefaultTableModel invoiceItemsDetailModel;

    public InvoicePanel() {
        super(new BorderLayout());
        setBackground(UiColors.WORKSPACE_BG);
        setBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10));

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(UiFonts.semiBold(13.5f));
        tabbedPane.setBackground(UiColors.CARD_BG);
        tabbedPane.addTab("1. Lập hóa đơn bán hàng", VectorIcons.posIcon(16), buildPosTab());
        tabbedPane.addTab("2. Danh sách & lịch sử hóa đơn", VectorIcons.detailIcon(16), buildHistoryTab());

        add(tabbedPane, BorderLayout.CENTER);
        refreshData();
    }

    public void showTab(int index) {
        tabbedPane.setSelectedIndex(index);
    }

    private JPanel buildPosTab() {
        JPanel posPanel = new JPanel(new MigLayout("fill, insets 8, gap 10", "[58%,fill,grow][42%,fill,grow]", "[fill,grow]"));
        posPanel.setBackground(UiColors.WORKSPACE_BG);

        posPanel.add(buildPosLeftArea(), "grow, wmin 0");
        posPanel.add(buildPosRightArea(), "grow, wmin 0");
        return posPanel;
    }

    private JPanel buildPosLeftArea() {
        JPanel leftPanel = new JPanel(new MigLayout("fill, insets 0, gap 6", "[fill,grow]", "[][][fill,grow][172:188:206,fill]"));
        leftPanel.setOpaque(false);

        leftPanel.add(buildShoePreviewBox(), "growx, wrap");
        leftPanel.add(buildPosCatalogToolbar(), "growx, wrap");
        leftPanel.add(buildProductCatalogBox(), "grow, wrap");
        leftPanel.add(buildCrossSellBox(), "growx");
        return leftPanel;
    }

    private TealHeaderPanel buildShoePreviewBox() {
        TealHeaderPanel previewCard = new TealHeaderPanel(
                "Thông tin sản phẩm giày",
                new MigLayout("fillx, insets 0, gap 10", "[112!][fill,grow]", "[fill]")
        );
        previewCard.setBodyPadding(6, 10, 6, 10);

        shoePreviewLabel = new JLabel("", SwingConstants.CENTER);
        shoePreviewLabel.setPreferredSize(new Dimension(110, 88));
        shoePreviewLabel.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        shoePreviewLabel.setOpaque(true);
        shoePreviewLabel.setBackground(UiColors.WORKSPACE_BG);
        shoePreviewLabel.setIcon(ShoeRenderer.createProductImageIcon(null, 108, 86));

        JPanel fieldsPanel = new JPanel(new MigLayout(
                "fillx, insets 0, gapx 8, gapy 3",
                "[right][46%,fill,grow][right][54%,fill,grow]",
                "[][][][]"
        ));
        fieldsPanel.setOpaque(false);

        productNameField = createReadOnlyField(true);
        categoryBrandField = createReadOnlyField(false);
        productCodeField = createReadOnlyField(true);
        productCodeField.setForeground(UiColors.PRIMARY);
        sizeColorField = createReadOnlyField(false);
        sellingPriceField = createReadOnlyField(true);
        sellingPriceField.setForeground(UiColors.TEXT_PRIMARY);
        stockQuantityField = createReadOnlyField(true);
        stockQuantityField.setForeground(UiColors.PRIMARY);

        fieldsPanel.add(createFieldLabel("Tên giày:"));
        fieldsPanel.add(productNameField, "span 3, growx, wmin 0, wrap");

        fieldsPanel.add(createFieldLabel("Danh mục:"));
        fieldsPanel.add(categoryBrandField, "span 3, growx, wmin 0, wrap");

        fieldsPanel.add(createFieldLabel("Mã / Barcode:"));
        fieldsPanel.add(productCodeField, "growx, wmin 0");
        fieldsPanel.add(createFieldLabel("Cỡ & Màu:"));
        fieldsPanel.add(sizeColorField, "growx, wmin 0, wrap");

        fieldsPanel.add(createFieldLabel("Giá bán:"));
        fieldsPanel.add(sellingPriceField, "growx, wmin 0");
        fieldsPanel.add(createFieldLabel("Tồn kho:"));
        fieldsPanel.add(stockQuantityField, "growx, wmin 0");

        previewCard.getBodyPanel().add(shoePreviewLabel, "aligny center");
        previewCard.getBodyPanel().add(fieldsPanel, "grow, wmin 0");
        return previewCard;
    }

    private JPanel buildPosCatalogToolbar() {
        JPanel toolbar = new JPanel(new MigLayout(
                "fillx, insets 4 6 4 6, gap 4",
                "[108!][20:60:,fill,grow][pref!][pref!][44!][pref!]",
                "[center]"
        ));
        toolbar.setBackground(UiColors.CARD_BG);
        toolbar.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        categoryFilterCombo = new JComboBox<>();
        categoryFilterCombo.setFont(UiFonts.regular(13f));
        categoryFilterCombo.setPrototypeDisplayValue(new Category(0, "ALL", "Tất cả danh mục", "", ""));
        categoryFilterCombo.addActionListener(event -> {
            if (!updatingCombos) {
                loadProductCatalog();
            }
        });

        productSearchField = new JTextField();
        productSearchField.setFont(UiFonts.regular(13f));
        productSearchField.putClientProperty("JTextField.placeholderText", "Quét mã vạch / nhập mã SP + Enter, hoặc tìm tên...");
        productSearchField.addActionListener(event -> handleSearchOrBarcodeEnter());
        productSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                if (!suppressSearchFilter) {
                    loadProductCatalog();
                }
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                if (!suppressSearchFilter) {
                    loadProductCatalog();
                }
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                if (!suppressSearchFilter) {
                    loadProductCatalog();
                }
            }
        });

        JButton refreshButton = new JButton(VectorIcons.refreshIcon(16, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(refreshButton);
        refreshButton.setMargin(new Insets(5, 8, 5, 8));
        refreshButton.setToolTipText("Làm mới danh sách sản phẩm");
        refreshButton.addActionListener(event -> {
            productSearchField.setText("");
            if (categoryFilterCombo.getItemCount() > 0) {
                categoryFilterCombo.setSelectedIndex(0);
            }
            loadProductCatalog();
        });

        quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        quantitySpinner.setFont(UiFonts.semiBold(13f));

        JButton addToCartButton = new JButton("Thêm giỏ", VectorIcons.plusIcon(15, Color.WHITE));
        ActionToolbar.stylePrimaryButton(addToCartButton);
        addToCartButton.setMargin(new Insets(5, 8, 5, 8));
        addToCartButton.addActionListener(event -> addSelectedProductToCart());

        toolbar.add(categoryFilterCombo, "w 108!, h 31!");
        toolbar.add(productSearchField, "growx, wmin 20, h 31!");
        toolbar.add(refreshButton, "h 31!, wmin 30");
        toolbar.add(createFieldLabel("SL:"));
        toolbar.add(quantitySpinner, "w 44!, h 31!");
        toolbar.add(addToCartButton, "h 31!, wmin pref");
        return toolbar;
    }

    private TealHeaderPanel buildProductCatalogBox() {
        TealHeaderPanel catalogCard = new TealHeaderPanel("Danh mục sản phẩm trong kho");
        catalogCard.setBodyPadding(6, 6, 6, 6);

        String[] columns = {"Mã", "Tên sản phẩm", "Hãng", "Cỡ • Màu", "Đơn giá", "Tồn"};
        productCatalogModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        productCatalogTable = createPosTable(productCatalogModel);
        productCatalogTable.setRowHeight(32);
        productCatalogTable.getColumnModel().getColumn(0).setPreferredWidth(58);
        productCatalogTable.getColumnModel().getColumn(0).setMinWidth(54);
        productCatalogTable.getColumnModel().getColumn(0).setMaxWidth(70);
        productCatalogTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        productCatalogTable.getColumnModel().getColumn(1).setMinWidth(140);
        productCatalogTable.getColumnModel().getColumn(2).setPreferredWidth(76);
        productCatalogTable.getColumnModel().getColumn(2).setMinWidth(60);
        productCatalogTable.getColumnModel().getColumn(3).setPreferredWidth(116);
        productCatalogTable.getColumnModel().getColumn(3).setMinWidth(100);
        productCatalogTable.getColumnModel().getColumn(4).setPreferredWidth(108);
        productCatalogTable.getColumnModel().getColumn(4).setMinWidth(98);
        productCatalogTable.getColumnModel().getColumn(5).setPreferredWidth(56);
        productCatalogTable.getColumnModel().getColumn(5).setMinWidth(48);
        productCatalogTable.getColumnModel().getColumn(5).setMaxWidth(66);

        DefaultTableCellRenderer leftRenderer = createAlignedRenderer(SwingConstants.LEFT);
        DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER);
        DefaultTableCellRenderer rightRenderer = createAlignedRenderer(SwingConstants.RIGHT);
        productCatalogTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        productCatalogTable.getColumnModel().getColumn(1).setCellRenderer(leftRenderer);
        productCatalogTable.getColumnModel().getColumn(2).setCellRenderer(leftRenderer);
        productCatalogTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        productCatalogTable.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);
        productCatalogTable.getColumnModel().getColumn(5).setCellRenderer(centerRenderer);

        productCatalogTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateSelectedProductPreview();
            }
        });

        productCatalogTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && productCatalogTable.getSelectedRow() >= 0) {
                    addSelectedProductToCart();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(productCatalogTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        catalogCard.getBodyPanel().add(scrollPane, BorderLayout.CENTER);
        return catalogCard;
    }

    private TealHeaderPanel buildCrossSellBox() {
        TealHeaderPanel suggestionCard = new TealHeaderPanel("Gợi ý mua kèm (Apriori • 90 ngày gần nhất)");
        suggestionCard.setBodyPadding(5, 6, 5, 6);

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerRight.setOpaque(false);
        crossSellHintLabel = new JLabel("Nhấp đúp để thêm vào giỏ");
        crossSellHintLabel.setFont(UiFonts.regular(11.5f));
        crossSellHintLabel.setForeground(UiColors.TEXT_MUTED);

        JButton addSuggestedButton = new JButton("Thêm món chọn", VectorIcons.plusIcon(13, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(addSuggestedButton);
        addSuggestedButton.setFont(UiFonts.semiBold(11.5f));
        addSuggestedButton.setMargin(new Insets(2, 8, 2, 8));
        addSuggestedButton.addActionListener(e -> addSelectedSuggestionToCart());

        headerRight.add(crossSellHintLabel);
        headerRight.add(addSuggestedButton);
        suggestionCard.setHeaderRightComponent(headerRight);

        String[] columns = {"Mã", "Sản phẩm gợi ý mua kèm", "Đơn giá", "Tồn", "Luật gợi ý (Conf • Lift)"};
        crossSellModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        crossSellTable = createPosTable(crossSellModel);
        crossSellTable.setRowHeight(28);
        crossSellTable.getTableHeader().setPreferredSize(new Dimension(100, 28));
        crossSellTable.getColumnModel().getColumn(0).setPreferredWidth(58);
        crossSellTable.getColumnModel().getColumn(0).setMaxWidth(68);
        crossSellTable.getColumnModel().getColumn(1).setPreferredWidth(210);
        crossSellTable.getColumnModel().getColumn(2).setPreferredWidth(96);
        crossSellTable.getColumnModel().getColumn(3).setPreferredWidth(46);
        crossSellTable.getColumnModel().getColumn(3).setMaxWidth(56);
        crossSellTable.getColumnModel().getColumn(4).setPreferredWidth(185);

        DefaultTableCellRenderer leftRenderer = createAlignedRenderer(SwingConstants.LEFT);
        DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER);
        DefaultTableCellRenderer rightRenderer = createAlignedRenderer(SwingConstants.RIGHT);
        crossSellTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        crossSellTable.getColumnModel().getColumn(1).setCellRenderer(leftRenderer);
        crossSellTable.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);
        crossSellTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        crossSellTable.getColumnModel().getColumn(4).setCellRenderer(leftRenderer);

        crossSellTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && crossSellTable.getSelectedRow() >= 0) {
                    addSelectedSuggestionToCart();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(crossSellTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        suggestionCard.getBodyPanel().add(scrollPane, BorderLayout.CENTER);
        return suggestionCard;
    }

    private JPanel buildPosRightArea() {
        JPanel rightPanel = new JPanel(new MigLayout("fill, insets 0, gap 5", "[fill,grow]", "[20%,fill,grow][80%,fill,grow]"));
        rightPanel.setOpaque(false);

        rightPanel.add(buildCartBox(), "grow, wmin 0, hmin 0, wrap");
        rightPanel.add(buildCheckoutFormBox(), "grow, wmin 0, hmin 0");
        return rightPanel;
    }

    private TealHeaderPanel buildCartBox() {
        TealHeaderPanel cartCard = new TealHeaderPanel("Giỏ hàng hiện tại");
        cartCard.setBodyPadding(5, 6, 5, 6);

        JButton removeSelectedButton = new JButton("Xóa món chọn", VectorIcons.trashIcon(13, UiColors.STATUS_URGENT));
        ActionToolbar.styleDangerOutlineButton(removeSelectedButton);
        removeSelectedButton.setFont(UiFonts.semiBold(11.5f));
        removeSelectedButton.setMargin(new Insets(3, 8, 3, 8));
        removeSelectedButton.addActionListener(event -> removeSelectedCartItem());

        JButton clearCartButton = new JButton("Làm trống giỏ", VectorIcons.refreshIcon(13, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(clearCartButton);
        clearCartButton.setFont(UiFonts.semiBold(11.5f));
        clearCartButton.setMargin(new Insets(3, 8, 3, 8));
        clearCartButton.addActionListener(event -> {
            cartItems.clear();
            refreshCartTable();
        });

        String[] columns = {"Mã", "Tên sản phẩm", "Cỡ", "SL", "Đơn giá", "Thành tiền"};
        cartTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        cartTable = createPosTable(cartTableModel);
        cartTable.setRowHeight(30);
        cartTable.getTableHeader().setPreferredSize(new Dimension(100, 30));
        cartTable.getColumnModel().getColumn(0).setPreferredWidth(54);
        cartTable.getColumnModel().getColumn(0).setMaxWidth(64);
        cartTable.getColumnModel().getColumn(1).setPreferredWidth(155);
        cartTable.getColumnModel().getColumn(2).setPreferredWidth(34);
        cartTable.getColumnModel().getColumn(2).setMaxWidth(42);
        cartTable.getColumnModel().getColumn(3).setPreferredWidth(32);
        cartTable.getColumnModel().getColumn(3).setMaxWidth(40);
        cartTable.getColumnModel().getColumn(4).setPreferredWidth(82);
        cartTable.getColumnModel().getColumn(5).setPreferredWidth(92);

        DefaultTableCellRenderer leftRenderer = createAlignedRenderer(SwingConstants.LEFT);
        DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER);
        DefaultTableCellRenderer rightRenderer = createAlignedRenderer(SwingConstants.RIGHT);
        cartTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        cartTable.getColumnModel().getColumn(1).setCellRenderer(leftRenderer);
        cartTable.getColumnModel().getColumn(2).setCellRenderer(centerRenderer);
        cartTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        cartTable.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);
        cartTable.getColumnModel().getColumn(5).setCellRenderer(rightRenderer);

        JScrollPane scrollPane = new JScrollPane(cartTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        actionRow.setOpaque(false);
        actionRow.add(clearCartButton);
        actionRow.add(removeSelectedButton);

        cartCard.getBodyPanel().add(scrollPane, BorderLayout.CENTER);
        cartCard.getBodyPanel().add(actionRow, BorderLayout.SOUTH);
        return cartCard;
    }

    private TealHeaderPanel buildCheckoutFormBox() {
        TealHeaderPanel checkoutCard = new TealHeaderPanel("Thanh toán & ưu đãi hóa đơn");
        checkoutCard.setBodyPadding(0, 0, 0, 0);

        JPanel formPanel = new JPanel(new MigLayout(
                "fillx, insets 5 10 6 12, gapx 6, gapy 2",
                "[112!][50:120:,fill,grow]",
                ""
        ));
        formPanel.setBackground(UiColors.CARD_BG);

        invoiceCodeField = createReadOnlyField(true);
        invoiceCodeField.setForeground(UiColors.PRIMARY);
        employeeNameField = createReadOnlyField(false);

        JPanel metaRow = new JPanel(new MigLayout("fillx, insets 0, gap 6", "[fill,grow][pref!][fill,grow]", "[]"));
        metaRow.setOpaque(false);
        metaRow.add(invoiceCodeField, "growx, wmin 0, h 24!");
        metaRow.add(createFieldLabel("NV:"));
        metaRow.add(employeeNameField, "growx, wmin 0, h 24!");

        customerCombo = new JComboBox<>();
        customerCombo.setFont(UiFonts.regular(12.5f));
        customerCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Customer customer) {
                    if (customer.getId() <= 0) {
                        setText("Khách lẻ vãng lai (Không tích điểm)");
                    } else {
                        LoyaltyTier tier = customer.getTier();
                        setText(customer.getCustomerCode() + " - " + customer.getFullName()
                                + " [" + tier.getLabel() + " • " + FormatUtils.formatNumber(customer.getLoyaltyPoints()) + " điểm]");
                    }
                }
                return this;
            }
        });
        customerCombo.addActionListener(e -> {
            if (!updatingCombos) {
                onCustomerSelectionChanged();
            }
        });

        JButton quickAddCustomerButton = new JButton("+");
        ActionToolbar.styleSecondaryButton(quickAddCustomerButton);
        quickAddCustomerButton.setMargin(new Insets(2, 8, 2, 8));
        quickAddCustomerButton.setToolTipText("Thêm nhanh khách hàng thành viên");
        quickAddCustomerButton.addActionListener(event -> openQuickAddCustomerDialog());

        JPanel customerRow = new JPanel(new MigLayout("fillx, insets 0, gap 4", "[50:110:,fill,grow][28!]", "[]"));
        customerRow.setOpaque(false);
        customerRow.add(customerCombo, "growx, wmin 0, h 25!");
        customerRow.add(quickAddCustomerButton, "h 25!, w 28!");

        customerTierInfoLabel = new JLabel("Khách lẻ vãng lai • Không áp dụng hạng & đổi điểm");
        customerTierInfoLabel.setFont(UiFonts.semiBold(11.5f));
        customerTierInfoLabel.setForeground(UiColors.PRIMARY);

        subtotalValueLabel = createBreakdownValueLabel(false, UiColors.TEXT_PRIMARY);
        promoDiscountValueLabel = createBreakdownValueLabel(false, UiColors.STATUS_ACTIVE);
        tierDiscountValueLabel = createBreakdownValueLabel(false, UiColors.STATUS_ACTIVE);

        manualDiscountField = new JTextField("0");
        manualDiscountField.setFont(UiFonts.regular(12.5f));
        manualDiscountField.setHorizontalAlignment(SwingConstants.RIGHT);
        manualDiscountField.getDocument().addDocumentListener(simpleDocListener(() -> {
            if (!updatingBreakdownControls) {
                recalculateBreakdown();
            }
        }));

        usePointsCheckBox = new JCheckBox("Đổi điểm");
        usePointsCheckBox.setOpaque(false);
        usePointsCheckBox.setFont(UiFonts.medium(12f));
        usePointsCheckBox.setEnabled(false);

        pointsToUseSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 1_000_000, 10));
        pointsToUseSpinner.setFont(UiFonts.regular(12f));
        pointsToUseSpinner.setEnabled(false);

        pointsDiscountValueLabel = createBreakdownValueLabel(false, UiColors.STATUS_ACTIVE);

        usePointsCheckBox.addActionListener(e -> {
            Customer member = getSelectedMemberCustomer();
            boolean active = usePointsCheckBox.isSelected() && member != null && member.getLoyaltyPoints() > 0;
            pointsToUseSpinner.setEnabled(active);
            if (active && ((Number) pointsToUseSpinner.getValue()).intValue() <= 0) {
                updatingBreakdownControls = true;
                pointsToUseSpinner.setValue(member.getLoyaltyPoints());
                updatingBreakdownControls = false;
            }
            recalculateBreakdown();
        });
        pointsToUseSpinner.addChangeListener(e -> {
            if (!updatingBreakdownControls) {
                recalculateBreakdown();
            }
        });

        JPanel pointsRow = new JPanel(new MigLayout("fillx, insets 0, gap 6", "[pref!][76!][fill,grow]", "[]"));
        pointsRow.setOpaque(false);
        pointsRow.add(usePointsCheckBox);
        pointsRow.add(pointsToUseSpinner, "h 24!");
        pointsRow.add(pointsDiscountValueLabel, "growx");

        payableAmountLabel = new JLabel("0 VNĐ", SwingConstants.RIGHT);
        payableAmountLabel.setFont(UiFonts.bold(15.5f));
        payableAmountLabel.setForeground(UiColors.PRIMARY);

        pointsEarnedValueLabel = createBreakdownValueLabel(true, UiColors.PRIMARY);

        amountPaidField = new JTextField("0");
        amountPaidField.setFont(UiFonts.semiBold(13f));
        amountPaidField.setHorizontalAlignment(SwingConstants.RIGHT);
        amountPaidField.getDocument().addDocumentListener(simpleDocListener(this::recalculateChangeAmount));

        JPanel quickCashPanel = new JPanel(new MigLayout("fillx, insets 0, gap 4", "[32%,fill,grow][22%,fill,grow][23%,fill,grow][23%,fill,grow]", "[]"));
        quickCashPanel.setOpaque(false);
        quickCashPanel.add(createQuickCashButton("Đúng số trả", -1L), "growx, wmin pref, h 25!");
        quickCashPanel.add(createQuickCashButton("1 Tr", 1_000_000L), "growx, wmin 0, h 25!");
        quickCashPanel.add(createQuickCashButton("2 Tr", 2_000_000L), "growx, wmin 0, h 25!");
        quickCashPanel.add(createQuickCashButton("5 Tr", 5_000_000L), "growx, wmin 0, h 25!");

        changeAmountField = createReadOnlyField(true);
        changeAmountField.setHorizontalAlignment(SwingConstants.RIGHT);
        changeAmountField.setFont(UiFonts.semiBold(13f));
        changeAmountField.setForeground(UiColors.TEXT_PRIMARY);

        JButton cancelButton = new JButton("Hủy bỏ");
        ActionToolbar.styleDangerOutlineButton(cancelButton);
        cancelButton.addActionListener(event -> resetPosForm());

        JButton checkoutButton = new JButton("Thanh toán & lưu hóa đơn");
        ActionToolbar.stylePrimaryButton(checkoutButton);
        checkoutButton.addActionListener(event -> performCheckout());

        JPanel bottomButtons = new JPanel(new MigLayout("fillx, insets 3 0 0 0, gap 8", "[pref!][fill,grow]", "[32!]"));
        bottomButtons.setOpaque(false);
        bottomButtons.add(cancelButton, "growy, wmin pref");
        bottomButtons.add(checkoutButton, "grow, wmin pref");

        formPanel.add(createFieldLabel("Mã HĐ:"));
        formPanel.add(metaRow, "growx, wmin 0, wrap");

        formPanel.add(createFieldLabel("Khách hàng:"));
        formPanel.add(customerRow, "growx, wmin 0, wrap");

        formPanel.add(createFieldLabel("Hạng & điểm:"));
        formPanel.add(customerTierInfoLabel, "growx, wmin 0, wrap");

        formPanel.add(createFieldLabel("Tổng tiền hàng:"));
        formPanel.add(subtotalValueLabel, "growx, wmin 0, wrap");

        formPanel.add(createFieldLabel("Khuyến mãi:"));
        formPanel.add(promoDiscountValueLabel, "growx, wmin 0, wrap");

        formPanel.add(createFieldLabel("Giảm theo hạng:"));
        formPanel.add(tierDiscountValueLabel, "growx, wmin 0, wrap");

        formPanel.add(createFieldLabel("Giảm thêm (VNĐ):"));
        formPanel.add(manualDiscountField, "growx, wmin 0, h 23!, wrap");

        formPanel.add(createFieldLabel("Đổi điểm (1đ=100đ):"));
        formPanel.add(pointsRow, "growx, wmin 0, wrap");

        formPanel.add(createFieldLabel("Khách phải trả:"));
        formPanel.add(payableAmountLabel, "growx, wmin 0, wrap");

        formPanel.add(createFieldLabel("Điểm sẽ tích:"));
        formPanel.add(pointsEarnedValueLabel, "growx, wmin 0, wrap");

        formPanel.add(createFieldLabel("Tiền khách đưa:"));
        formPanel.add(amountPaidField, "growx, wmin 0, h 24!, wrap");

        formPanel.add(createFieldLabel("Tiền mặt nhanh:"));
        formPanel.add(quickCashPanel, "growx, wmin 0, wrap");

        formPanel.add(createFieldLabel("Tiền thối:"));
        formPanel.add(changeAmountField, "growx, wmin 0, h 23!, wrap");

        formPanel.add(bottomButtons, "span 2, growx, pushy, aligny bottom");

        JScrollPane formScroll = new JScrollPane(
                formPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.getViewport().setBackground(UiColors.CARD_BG);
        formScroll.getVerticalScrollBar().setUnitIncrement(18);
        checkoutCard.getBodyPanel().add(formScroll, BorderLayout.CENTER);
        return checkoutCard;
    }

    private JButton createQuickCashButton(String text, long amount) {
        JButton button = new JButton(text);
        ActionToolbar.styleSecondaryButton(button);
        button.setFont(UiFonts.medium(11f));
        button.setMargin(new Insets(2, 4, 2, 4));
        button.addActionListener(event -> {
            long target = amount < 0 ? currentBreakdown.payable() : amount;
            amountPaidField.setText(FormatUtils.formatNumber(target));
        });
        return button;
    }

    private JPanel buildHistoryTab() {
        JPanel historyPanel = new JPanel(new MigLayout("fill, insets 8, gap 8", "[fill,grow]", "[][54%,fill,grow][46%,fill,grow]"));
        historyPanel.setBackground(UiColors.WORKSPACE_BG);

        JPanel searchBar = new JPanel(new MigLayout("fillx, insets 10 14 10 14, gap 8",
                "[][fill,grow][pref!][pref!][pref!][pref!][pref!]", "[center]"));
        searchBar.setBackground(UiColors.CARD_BG);
        searchBar.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        invoiceHistorySearchField = new JTextField();
        invoiceHistorySearchField.setFont(UiFonts.regular(13.5f));
        invoiceHistorySearchField.putClientProperty("JTextField.placeholderText", "Tìm theo mã hóa đơn, tên khách hàng, tên nhân viên...");
        invoiceHistorySearchField.addActionListener(event -> loadInvoiceHistory());

        JButton searchButton = new JButton("Tìm kiếm", VectorIcons.searchIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(searchButton);
        searchButton.addActionListener(event -> loadInvoiceHistory());

        JButton refreshHistoryButton = new JButton("Làm mới", VectorIcons.refreshIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(refreshHistoryButton);
        refreshHistoryButton.addActionListener(event -> {
            invoiceHistorySearchField.setText("");
            loadInvoiceHistory();
        });

        JButton excelHistoryButton = TableExport.createExcelButton();
        excelHistoryButton.addActionListener(event -> TableExport.exportExcel(
                this,
                "hoa_don_ban_hang",
                List.of(
                        new TableExport.SheetSource("Danh sách hóa đơn", invoiceHistoryTable),
                        new TableExport.SheetSource("Chi tiết hóa đơn chọn", invoiceItemsDetailTable)
                )
        ));

        JButton printHistoryButton = TableExport.createPrintButton();
        printHistoryButton.addActionListener(event -> TableExport.printTable(
                this, invoiceHistoryTable, "Danh sách hóa đơn bán hàng"));

        JButton viewReceiptButton = new JButton("Xem phiếu in hóa đơn", VectorIcons.detailIcon(15, Color.WHITE));
        ActionToolbar.stylePrimaryButton(viewReceiptButton);
        viewReceiptButton.addActionListener(event -> previewSelectedHistoryReceipt());

        searchBar.add(createFieldLabel("Tra cứu hóa đơn:"));
        searchBar.add(invoiceHistorySearchField, "growx, h 36!");
        searchBar.add(searchButton, "h 36!, wmin pref");
        searchBar.add(refreshHistoryButton, "h 36!, wmin pref");
        searchBar.add(excelHistoryButton, "h 36!, wmin pref");
        searchBar.add(printHistoryButton, "h 36!, wmin pref");
        searchBar.add(viewReceiptButton, "h 36!, wmin pref");

        TealHeaderPanel masterCard = new TealHeaderPanel("Danh sách hóa đơn bán hàng");
        masterCard.setBodyPadding(6, 6, 6, 6);
        String[] invoiceColumns = {"Mã HĐ", "Khách hàng", "Nhân viên bán", "Ngày lập",
                "Tiền hàng", "Tổng giảm", "Khách trả", "Khách đưa", "Tiền thối"};
        invoiceHistoryModel = new DefaultTableModel(invoiceColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        invoiceHistoryTable = createPosTable(invoiceHistoryModel);

        DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER);
        DefaultTableCellRenderer rightRenderer = createAlignedRenderer(SwingConstants.RIGHT);
        invoiceHistoryTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        invoiceHistoryTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        for (int col = 4; col <= 8; col++) {
            invoiceHistoryTable.getColumnModel().getColumn(col).setCellRenderer(rightRenderer);
        }

        invoiceHistoryTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                loadSelectedInvoiceItems();
            }
        });

        JScrollPane masterScroll = new JScrollPane(invoiceHistoryTable);
        masterScroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        masterCard.getBodyPanel().add(masterScroll, BorderLayout.CENTER);

        TealHeaderPanel detailCard = new TealHeaderPanel("Chi tiết mặt hàng trong hóa đơn đã chọn");
        detailCard.setBodyPadding(6, 6, 6, 6);
        String[] detailColumns = {"STT", "Mã SP", "Tên sản phẩm", "Kích cỡ", "Màu sắc", "Số lượng", "Đơn giá bán", "Thành tiền"};
        invoiceItemsDetailModel = new DefaultTableModel(detailColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        invoiceItemsDetailTable = createPosTable(invoiceItemsDetailModel);
        invoiceItemsDetailTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        invoiceItemsDetailTable.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
        invoiceItemsDetailTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        invoiceItemsDetailTable.getColumnModel().getColumn(4).setCellRenderer(centerRenderer);
        invoiceItemsDetailTable.getColumnModel().getColumn(5).setCellRenderer(centerRenderer);
        invoiceItemsDetailTable.getColumnModel().getColumn(6).setCellRenderer(rightRenderer);
        invoiceItemsDetailTable.getColumnModel().getColumn(7).setCellRenderer(rightRenderer);

        JScrollPane detailScroll = new JScrollPane(invoiceItemsDetailTable);
        detailScroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        detailCard.getBodyPanel().add(detailScroll, BorderLayout.CENTER);

        historyPanel.add(searchBar, "growx, wrap");
        historyPanel.add(masterCard, "grow, wrap");
        historyPanel.add(detailCard, "grow");
        return historyPanel;
    }

    public void refreshData() {
        reloadAllProductsAndAnalyticsCache();

        updatingCombos = true;
        Category selectedCategory = (Category) categoryFilterCombo.getSelectedItem();
        Integer selectedCategoryId = selectedCategory != null ? selectedCategory.getId() : null;

        categoryFilterCombo.removeAllItems();
        categoryFilterCombo.addItem(new Category(0, "ALL", "Tất cả danh mục", "", ""));
        for (Category category : CategoryDao.findAll()) {
            categoryFilterCombo.addItem(category);
            if (selectedCategoryId != null && category.getId() == selectedCategoryId) {
                categoryFilterCombo.setSelectedItem(category);
            }
        }

        Customer selectedCustomer = (Customer) customerCombo.getSelectedItem();
        Integer selectedCustomerId = selectedCustomer != null ? selectedCustomer.getId() : null;

        customerCombo.removeAllItems();
        Customer walkInOption = new Customer(0, "KH000", "Khách lẻ vãng lai", "---", "---");
        customerCombo.addItem(walkInOption);
        for (Customer customer : CustomerDao.findAll()) {
            if (customer.getId() <= 0) {
                continue;
            }
            customerCombo.addItem(customer);
            if (selectedCustomerId != null && customer.getId() == selectedCustomerId) {
                customerCombo.setSelectedItem(customer);
            }
        }
        if (selectedCustomerId == null || selectedCustomerId <= 0) {
            customerCombo.setSelectedIndex(0);
        }
        updatingCombos = false;

        invoiceCodeField.setText(InvoiceDao.generateNextCode());
        employeeNameField.setText(SessionManager.getCurrentDisplayName());
        onCustomerSelectionChanged();

        loadProductCatalog();
        refreshCartTable();

        loadInvoiceHistory();
    }

    /**
     * Populates a rich POS preview state for headless screenshot capture:
     * a sample cart with cross-sell suggestions, an active promotion, a member customer with tier + points redemption,
     * and a manual discount so every breakdown row is visible.
     */
    public void prepareSampleStateForScreenshot() {
        tabbedPane.setSelectedIndex(0);
        refreshData();
        cartItems.clear();

        Set<Integer> addedIds = new HashSet<>();
        for (Promotion promo : activePromotions) {
            if (promo.getProductId() != null) {
                Product promoProduct = allProductsById.get(promo.getProductId());
                if (promoProduct != null && promoProduct.getStockQuantity() > 0 && !isDiscontinued(promoProduct)) {
                    int qty = promo.getType() == PromotionType.BUY_X_GET_Y
                            ? Math.min(promoProduct.getStockQuantity(), Math.max(1, promo.getBuyQty() + promo.getFreeQty()))
                            : 1;
                    cartItems.add(toCartItem(promoProduct, qty));
                    addedIds.add(promoProduct.getId());
                    break;
                }
            }
        }

        for (AssociationRule rule : cachedRules) {
            Product ant = allProductsById.get(rule.antecedent());
            Product cons = allProductsById.get(rule.consequent());
            if (ant != null && cons != null
                    && !addedIds.contains(ant.getId())
                    && !addedIds.contains(cons.getId())
                    && ant.getStockQuantity() > 0 && cons.getStockQuantity() > 0
                    && !isDiscontinued(ant) && !isDiscontinued(cons)) {
                cartItems.add(toCartItem(ant, 1));
                addedIds.add(ant.getId());
                break;
            }
        }

        if (cartItems.isEmpty()) {
            for (Product product : catalogProducts) {
                if (product.getStockQuantity() > 0 && !isDiscontinued(product)) {
                    cartItems.add(toCartItem(product, 1));
                    if (cartItems.size() >= 2) {
                        break;
                    }
                }
            }
        }

        Customer bestMember = null;
        int bestIndex = 0;
        for (int i = 0; i < customerCombo.getItemCount(); i++) {
            Customer candidate = customerCombo.getItemAt(i);
            if (candidate != null && candidate.getId() > 0) {
                if (bestMember == null
                        || (candidate.getTier().getDiscountPercent() > bestMember.getTier().getDiscountPercent())
                        || (candidate.getLoyaltyPoints() > 0 && bestMember.getLoyaltyPoints() == 0)) {
                    bestMember = candidate;
                    bestIndex = i;
                }
            }
        }
        if (bestMember != null) {
            customerCombo.setSelectedIndex(bestIndex);
            onCustomerSelectionChanged();
            if (bestMember.getLoyaltyPoints() > 0) {
                usePointsCheckBox.setSelected(true);
                pointsToUseSpinner.setEnabled(true);
                updatingBreakdownControls = true;
                pointsToUseSpinner.setValue(Math.min(bestMember.getLoyaltyPoints(), 500));
                updatingBreakdownControls = false;
            }
        }

        updatingBreakdownControls = true;
        manualDiscountField.setText("20,000");
        updatingBreakdownControls = false;

        refreshCartTable();
        long payable = currentBreakdown.payable();
        long cash = payable <= 0 ? 500_000L : ((payable / 500_000L) + 1L) * 500_000L;
        amountPaidField.setText(FormatUtils.formatNumber(cash));
    }

    private void reloadAllProductsAndAnalyticsCache() {
        allProductsById.clear();
        for (Product product : ProductDao.findAll()) {
            allProductsById.put(product.getId(), product);
        }
        activePromotions.clear();
        try {
            activePromotions.addAll(PromotionDao.findActive(LocalDate.now()));
        } catch (RuntimeException ignored) {
        }
        cachedRules.clear();
        try {
            cachedRules.addAll(AprioriService.rulesFromDatabase(
                    CROSS_SELL_DAYS, CROSS_SELL_MIN_SUPPORT, CROSS_SELL_MIN_CONFIDENCE));
        } catch (RuntimeException ignored) {
        }
    }

    private void handleSearchOrBarcodeEnter() {
        String raw = productSearchField != null && productSearchField.getText() != null
                ? productSearchField.getText().trim()
                : "";
        if (!raw.isEmpty()) {
            Product exact = ProductDao.findByCodeOrBarcode(raw);
            if (exact != null) {
                showProductInPreview(exact);
                int requestedQty = ((Number) quantitySpinner.getValue()).intValue();
                if (addProductToCart(exact, requestedQty)) {
                    suppressSearchFilter = true;
                    productSearchField.setText("");
                    suppressSearchFilter = false;
                    loadProductCatalog();
                    productSearchField.requestFocusInWindow();
                }
                return;
            }
        }
        loadProductCatalog();
    }

    private void loadProductCatalog() {
        String keyword = productSearchField != null ? productSearchField.getText().trim() : "";
        Category selectedCategory = categoryFilterCombo != null ? (Category) categoryFilterCombo.getSelectedItem() : null;
        Integer categoryId = (selectedCategory != null && selectedCategory.getId() > 0) ? selectedCategory.getId() : null;

        catalogProducts.clear();
        List<Product> matches = ProductDao.search(keyword, categoryId);
        if (matches.isEmpty() && !keyword.isEmpty()) {
            Product byBarcode = ProductDao.findByCodeOrBarcode(keyword);
            if (byBarcode != null && (categoryId == null || byBarcode.getCategoryId() == categoryId)) {
                matches = List.of(byBarcode);
            }
        }
        catalogProducts.addAll(matches);

        productCatalogModel.setRowCount(0);
        for (Product product : catalogProducts) {
            productCatalogModel.addRow(new Object[]{
                    product.getProductCode(),
                    product.getName(),
                    product.getBrand(),
                    "Cỡ " + product.getSize() + " • " + product.getColor(),
                    FormatUtils.formatCurrency(product.getSellingPrice()),
                    product.getStockQuantity() + " đôi"
            });
        }

        if (!catalogProducts.isEmpty()) {
            productCatalogTable.setRowSelectionInterval(0, 0);
            updateSelectedProductPreview();
        } else {
            clearProductPreview();
        }
    }

    private void updateSelectedProductPreview() {
        int selectedRow = productCatalogTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= catalogProducts.size()) {
            clearProductPreview();
            return;
        }
        showProductInPreview(catalogProducts.get(selectedRow));
    }

    private void showProductInPreview(Product product) {
        shoePreviewLabel.setIcon(ShoeRenderer.createProductImageIcon(product, 108, 86));
        String codeText = product.getBarcode() != null && !product.getBarcode().isBlank()
                ? product.getProductCode() + " • " + product.getBarcode()
                : product.getProductCode();
        productCodeField.setText(codeText);
        productCodeField.setToolTipText(codeText);
        productCodeField.setCaretPosition(0);
        productNameField.setText(product.getName());
        productNameField.setToolTipText(product.getName());
        productNameField.setCaretPosition(0);
        String catBrand = (product.getCategoryName() != null ? product.getCategoryName() : "") + "  •  " + product.getBrand();
        categoryBrandField.setText(catBrand);
        categoryBrandField.setToolTipText(catBrand);
        categoryBrandField.setCaretPosition(0);
        String sizeColor = "Cỡ " + product.getSize() + " • " + product.getColor();
        sizeColorField.setText(sizeColor);
        sizeColorField.setToolTipText(sizeColor);
        sizeColorField.setCaretPosition(0);
        sellingPriceField.setText(FormatUtils.formatCurrency(product.getSellingPrice()));
        sellingPriceField.setCaretPosition(0);
        stockQuantityField.setText(product.getStockQuantity() + " đôi");
    }

    private void clearProductPreview() {
        shoePreviewLabel.setIcon(ShoeRenderer.createProductImageIcon(null, 108, 86));
        productCodeField.setText("");
        productNameField.setText("");
        categoryBrandField.setText("");
        sizeColorField.setText("");
        sellingPriceField.setText("");
        stockQuantityField.setText("");
    }

    private void addSelectedProductToCart() {
        int selectedRow = productCatalogTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= catalogProducts.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một sản phẩm trong bảng để thêm vào giỏ!",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Product product = catalogProducts.get(selectedRow);
        int requestedQty = ((Number) quantitySpinner.getValue()).intValue();
        addProductToCart(product, requestedQty);
    }

    private void addSelectedSuggestionToCart() {
        int row = crossSellTable.getSelectedRow();
        if (row < 0 || row >= suggestedProducts.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một sản phẩm trong ô Gợi ý mua kèm!",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        addProductToCart(suggestedProducts.get(row), 1);
    }

    private boolean addProductToCart(Product product, int requestedQty) {
        if (product == null) {
            return false;
        }
        if (isDiscontinued(product)) {
            JOptionPane.showMessageDialog(this, "Sản phẩm " + product.getName() + " đã ngừng kinh doanh!",
                    "Ngừng kinh doanh", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (product.getStockQuantity() <= 0) {
            JOptionPane.showMessageDialog(this, "Sản phẩm " + product.getName() + " hiện đã hết hàng trong kho!",
                    "Hết hàng", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        InvoiceItem existingItem = null;
        for (InvoiceItem item : cartItems) {
            if (item.getProductId() == product.getId()) {
                existingItem = item;
                break;
            }
        }

        int newTotalQty = requestedQty + (existingItem != null ? existingItem.getQuantity() : 0);
        if (newTotalQty > product.getStockQuantity()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Số lượng yêu cầu (" + newTotalQty + ") vượt quá tồn kho hiện tại (" + product.getStockQuantity() + ")!",
                    "Vượt tồn kho",
                    JOptionPane.WARNING_MESSAGE
            );
            return false;
        }

        if (existingItem != null) {
            existingItem.setQuantity(newTotalQty);
            existingItem.setSubtotal(Math.multiplyExact((long) newTotalQty, existingItem.getUnitPrice()));
        } else {
            cartItems.add(toCartItem(product, requestedQty));
        }

        quantitySpinner.setValue(1);
        refreshCartTable();
        long currentPaid = FormatUtils.parseCurrency(amountPaidField.getText());
        long payable = currentBreakdown.payable();
        if (currentPaid < payable) {
            amountPaidField.setText(FormatUtils.formatNumber(payable));
        }
        return true;
    }

    private static InvoiceItem toCartItem(Product product, int qty) {
        return new InvoiceItem(
                product.getId(),
                product.getProductCode(),
                product.getName(),
                product.getSize(),
                product.getColor(),
                qty,
                product.getSellingPrice(),
                Math.multiplyExact((long) qty, product.getSellingPrice())
        );
    }

    private static boolean isDiscontinued(Product product) {
        return product.getStatus() != null && product.getStatus().toLowerCase(Locale.ROOT).contains("ngừng");
    }

    private void removeSelectedCartItem() {
        int selectedRow = cartTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= cartItems.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng sản phẩm trong giỏ hàng cần xóa!",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        cartItems.remove(selectedRow);
        refreshCartTable();
    }

    private void refreshCartTable() {
        if (cartTableModel == null) {
            return;
        }
        cartTableModel.setRowCount(0);
        for (InvoiceItem item : cartItems) {
            cartTableModel.addRow(new Object[]{
                    item.getProductCode(),
                    item.getProductName(),
                    item.getSize(),
                    item.getQuantity(),
                    FormatUtils.formatNumber(item.getUnitPrice()),
                    FormatUtils.formatNumber(item.getSubtotal())
            });
        }
        updateCrossSellSuggestions();
        recalculateBreakdown();
    }

    private void updateCrossSellSuggestions() {
        if (crossSellModel == null) {
            return;
        }
        crossSellModel.setRowCount(0);
        suggestedProducts.clear();

        if (cartItems.isEmpty()) {
            crossSellHintLabel.setText("Thêm sản phẩm vào giỏ để xem gợi ý");
            return;
        }

        Set<Integer> cartIds = new LinkedHashSet<>();
        for (InvoiceItem item : cartItems) {
            cartIds.add(item.getProductId());
        }
        Set<Integer> excludeIds = new HashSet<>(cartIds);
        for (Product product : allProductsById.values()) {
            if (product.getStockQuantity() <= 0 || isDiscontinued(product)) {
                excludeIds.add(product.getId());
            }
        }

        List<Integer> suggestedIds = AprioriService.suggestForCart(
                cachedRules, cartIds, excludeIds, CROSS_SELL_MAX_ITEMS);
        for (Integer productId : suggestedIds) {
            Product product = allProductsById.get(productId);
            if (product == null || product.getStockQuantity() <= 0 || isDiscontinued(product)) {
                continue;
            }
            AssociationRule bestRule = findBestRuleForTarget(cartIds, productId);
            String ruleText = formatRuleReason(bestRule);
            suggestedProducts.add(product);
            crossSellModel.addRow(new Object[]{
                    product.getProductCode(),
                    product.getName(),
                    FormatUtils.formatCurrency(product.getSellingPrice()),
                    product.getStockQuantity(),
                    ruleText
            });
        }

        if (suggestedProducts.isEmpty()) {
            crossSellHintLabel.setText("Chưa có gợi ý phù hợp cho giỏ hiện tại");
        } else {
            crossSellHintLabel.setText("Top " + suggestedProducts.size() + " gợi ý • Nhấp đúp để thêm");
            crossSellTable.setRowSelectionInterval(0, 0);
        }
    }

    private AssociationRule findBestRuleForTarget(Set<Integer> cartIds, int consequentId) {
        for (AssociationRule rule : cachedRules) {
            if (rule.consequent() == consequentId && cartIds.contains(rule.antecedent())) {
                return rule;
            }
        }
        return null;
    }

    private String formatRuleReason(AssociationRule rule) {
        if (rule == null) {
            return "Gợi ý mua kèm";
        }
        Product ant = allProductsById.get(rule.antecedent());
        String antCode = ant != null ? ant.getProductCode() : ("#" + rule.antecedent());
        return String.format(Locale.US, "Từ %s (%.0f%% • Lift %.2f)",
                antCode, rule.confidence() * 100.0, rule.lift());
    }

    private Customer getSelectedMemberCustomer() {
        if (customerCombo == null) {
            return null;
        }
        Customer selected = (Customer) customerCombo.getSelectedItem();
        return (selected != null && selected.getId() > 0) ? selected : null;
    }

    private void onCustomerSelectionChanged() {
        Customer member = getSelectedMemberCustomer();
        updatingBreakdownControls = true;
        if (member == null) {
            customerTierInfoLabel.setText("Khách lẻ vãng lai • Không áp dụng hạng & đổi điểm");
            customerTierInfoLabel.setForeground(UiColors.TEXT_MUTED);
            usePointsCheckBox.setSelected(false);
            usePointsCheckBox.setEnabled(false);
            usePointsCheckBox.setToolTipText("Khách lẻ vãng lai không sử dụng điểm tích lũy");
            pointsToUseSpinner.setValue(0);
            pointsToUseSpinner.setEnabled(false);
        } else {
            LoyaltyTier tier = member.getTier();
            int availPoints = Math.max(0, member.getLoyaltyPoints());
            customerTierInfoLabel.setText("Hạng " + tier.getLabel() + " (-" + tier.getDiscountPercent() + "%)  •  "
                    + FormatUtils.formatNumber(availPoints) + " điểm ("
                    + FormatUtils.formatCurrency((long) availPoints * DiscountService.POINT_VALUE_VND) + ")");
            customerTierInfoLabel.setForeground(UiColors.PRIMARY);

            boolean hasPoints = availPoints > 0;
            usePointsCheckBox.setEnabled(hasPoints);
            usePointsCheckBox.setToolTipText(hasPoints
                    ? "1 điểm = " + FormatUtils.formatCurrency(DiscountService.POINT_VALUE_VND)
                    : "Khách hàng hiện có 0 điểm tích lũy");
            if (!hasPoints) {
                usePointsCheckBox.setSelected(false);
            }
            int currentVal = ((Number) pointsToUseSpinner.getValue()).intValue();
            int clamped = hasPoints ? (currentVal > 0 ? Math.min(currentVal, availPoints) : availPoints) : 0;
            pointsToUseSpinner.setModel(new SpinnerNumberModel(clamped, 0, Math.max(0, availPoints), 10));
            pointsToUseSpinner.setEnabled(usePointsCheckBox.isSelected() && hasPoints);
        }
        updatingBreakdownControls = false;
        recalculateBreakdown();
    }

    private List<CartLine> buildCartLines() {
        List<CartLine> lines = new ArrayList<>(cartItems.size());
        for (InvoiceItem item : cartItems) {
            lines.add(new CartLine(item.getProductId(), item.getQuantity(), item.getUnitPrice()));
        }
        return lines;
    }

    private void recalculateBreakdown() {
        if (subtotalValueLabel == null) {
            return;
        }
        Customer member = getSelectedMemberCustomer();
        long requestedManual = Math.max(0L, FormatUtils.parseCurrency(manualDiscountField.getText()));
        int requestedPoints = (member != null && usePointsCheckBox.isSelected())
                ? Math.max(0, ((Number) pointsToUseSpinner.getValue()).intValue())
                : 0;

        currentBreakdown = DiscountService.quote(
                buildCartLines(),
                activePromotions,
                LocalDate.now(),
                member,
                requestedManual,
                requestedPoints
        );

        subtotalValueLabel.setText(FormatUtils.formatCurrency(currentBreakdown.subtotal()));

        if (currentBreakdown.promoDiscount() > 0) {
            String note = currentBreakdown.promotionNote();
            promoDiscountValueLabel.setText("-" + FormatUtils.formatCurrency(currentBreakdown.promoDiscount()));
            promoDiscountValueLabel.setToolTipText(note != null && !note.isBlank() ? note : null);
        } else {
            promoDiscountValueLabel.setText("0 VNĐ");
            promoDiscountValueLabel.setToolTipText(null);
        }

        if (member != null && currentBreakdown.tier() != null) {
            String tierPrefix = currentBreakdown.tierDiscount() > 0 ? "-" : "";
            tierDiscountValueLabel.setText(tierPrefix + FormatUtils.formatCurrency(currentBreakdown.tierDiscount())
                    + " (" + currentBreakdown.tier().getLabel() + " " + currentBreakdown.tier().getDiscountPercent() + "%)");
        } else {
            tierDiscountValueLabel.setText("0 VNĐ");
        }

        if (currentBreakdown.pointsDiscount() > 0) {
            pointsDiscountValueLabel.setText("-" + FormatUtils.formatCurrency(currentBreakdown.pointsDiscount())
                    + " (" + currentBreakdown.pointsUsed() + "đ)");
        } else {
            pointsDiscountValueLabel.setText("0 VNĐ");
        }

        payableAmountLabel.setText(FormatUtils.formatCurrency(currentBreakdown.payable()));
        if (member != null) {
            pointsEarnedValueLabel.setText("+" + FormatUtils.formatNumber(currentBreakdown.pointsEarned()) + " điểm");
            pointsEarnedValueLabel.setForeground(UiColors.PRIMARY);
        } else {
            pointsEarnedValueLabel.setText("0 điểm (khách lẻ)");
            pointsEarnedValueLabel.setForeground(UiColors.TEXT_MUTED);
        }

        recalculateChangeAmount();
    }

    private void recalculateChangeAmount() {
        if (changeAmountField == null || amountPaidField == null) {
            return;
        }
        long payable = currentBreakdown.payable();
        long paid = FormatUtils.parseCurrency(amountPaidField.getText());
        long change = paid - payable;
        if (payable == 0L && paid == 0L && cartItems.isEmpty()) {
            changeAmountField.setText("0 VNĐ");
            changeAmountField.setForeground(UiColors.TEXT_MUTED);
        } else if (change >= 0) {
            changeAmountField.setText(FormatUtils.formatCurrency(change));
            changeAmountField.setForeground(UiColors.TEXT_PRIMARY);
        } else {
            changeAmountField.setText("Thiếu " + FormatUtils.formatCurrency(Math.abs(change)));
            changeAmountField.setForeground(UiColors.STATUS_URGENT);
        }
    }

    private void resetPosForm() {
        cartItems.clear();
        invoiceCodeField.setText(InvoiceDao.generateNextCode());
        updatingBreakdownControls = true;
        manualDiscountField.setText("0");
        usePointsCheckBox.setSelected(false);
        pointsToUseSpinner.setEnabled(false);
        updatingBreakdownControls = false;
        amountPaidField.setText("0");
        refreshCartTable();
    }

    private void performCheckout() {
        if (cartItems.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Giỏ hàng đang trống! Vui lòng thêm ít nhất 1 sản phẩm trước khi thanh toán.",
                    "Giỏ hàng trống", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String manualRaw = manualDiscountField.getText() != null ? manualDiscountField.getText().trim() : "";
        if (manualRaw.contains("-")) {
            JOptionPane.showMessageDialog(this, "Số tiền giảm thêm không được là số âm!",
                    "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
            return;
        }
        long requestedManual = FormatUtils.parseCurrency(manualRaw);

        Customer selectedMember = getSelectedMemberCustomer();
        Customer freshMember = selectedMember != null ? CustomerDao.findById(selectedMember.getId()) : null;
        int requestedPoints = (freshMember != null && usePointsCheckBox.isSelected())
                ? Math.max(0, ((Number) pointsToUseSpinner.getValue()).intValue())
                : 0;

        List<Promotion> freshPromotions = PromotionDao.findActive(LocalDate.now());
        DiscountBreakdown quote = DiscountService.quote(
                buildCartLines(), freshPromotions, LocalDate.now(), freshMember, requestedManual, requestedPoints);

        long amountPaid = FormatUtils.parseCurrency(amountPaidField.getText());
        if (amountPaid < quote.payable()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Số tiền khách đưa (" + FormatUtils.formatCurrency(amountPaid)
                            + ") nhỏ hơn số tiền khách phải trả (" + FormatUtils.formatCurrency(quote.payable()) + ")!",
                    "Chưa đủ tiền thanh toán",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        Integer customerId = freshMember != null ? freshMember.getId() : null;
        String customerName = freshMember != null ? freshMember.getFullName() : "Khách lẻ vãng lai";
        String createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        long changeAmount = amountPaid - quote.payable();

        Invoice invoice = new Invoice(
                0,
                null,
                customerId,
                customerName,
                SessionManager.getCurrentEmployeeId(),
                SessionManager.getCurrentDisplayName(),
                createdAt,
                quote.payable(),
                amountPaid,
                changeAmount
        );

        List<InvoiceItem> itemsToSave = new ArrayList<>(cartItems);
        try {
            InvoiceDao.createInvoice(invoice, itemsToSave, quote.manualDiscount(), quote.pointsUsed());
            showInvoiceReceiptDialog(invoice, itemsToSave);
            resetPosForm();
            refreshData();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, "Không thể lưu hóa đơn: " + exception.getMessage(),
                    "Lỗi giao dịch", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openQuickAddCustomerDialog() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null, "Thêm Nhanh Khách Hàng Mới", true);
        dialog.setLayout(new BorderLayout());

        TealHeaderPanel card = new TealHeaderPanel(
                "Thông tin khách hàng mới",
                new MigLayout("fillx, insets 14, gap 10", "[right][260!,fill,grow]", "[][][][][]")
        );

        JTextField codeField = createReadOnlyField(true);
        codeField.setText(CustomerDao.generateNextCode());
        JTextField nameField = new JTextField();
        JTextField phoneField = new JTextField();
        JTextField addressField = new JTextField();

        card.getBodyPanel().add(createFieldLabel("Mã khách hàng:"));
        card.getBodyPanel().add(codeField, "h 32!, wrap");
        card.getBodyPanel().add(createFieldLabel("Họ và tên:"));
        card.getBodyPanel().add(nameField, "h 32!, wrap");
        card.getBodyPanel().add(createFieldLabel("Số điện thoại:"));
        card.getBodyPanel().add(phoneField, "h 32!, wrap");
        card.getBodyPanel().add(createFieldLabel("Địa chỉ:"));
        card.getBodyPanel().add(addressField, "h 32!, wrap");

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonRow.setOpaque(false);
        JButton cancelButton = new JButton("Đóng");
        ActionToolbar.styleSecondaryButton(cancelButton);
        cancelButton.addActionListener(event -> dialog.dispose());

        JButton saveButton = new JButton("Lưu khách hàng");
        ActionToolbar.stylePrimaryButton(saveButton);
        saveButton.addActionListener(event -> {
            String fullName = nameField.getText().trim();
            String phone = phoneField.getText().trim();
            String address = addressField.getText().trim();
            if (fullName.isEmpty() || phone.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Vui lòng nhập đầy đủ Họ tên và Số điện thoại khách hàng!",
                        "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Customer newCustomer = new Customer(codeField.getText().trim(), fullName, phone,
                    address.isEmpty() ? "TP. Hồ Chí Minh" : address);
            try {
                CustomerDao.insert(newCustomer);
                dialog.dispose();
                refreshData();
                for (int i = 0; i < customerCombo.getItemCount(); i++) {
                    Customer item = customerCombo.getItemAt(i);
                    if (item.getCustomerCode().equals(newCustomer.getCustomerCode())) {
                        customerCombo.setSelectedIndex(i);
                        break;
                    }
                }
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(dialog, exception.getMessage(),
                        "Không thể lưu khách hàng", JOptionPane.ERROR_MESSAGE);
            }
        });

        buttonRow.add(cancelButton);
        buttonRow.add(saveButton);
        card.getBodyPanel().add(buttonRow, "span 2, growx");

        dialog.add(card, BorderLayout.CENTER);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void loadInvoiceHistory() {
        String keyword = invoiceHistorySearchField != null ? invoiceHistorySearchField.getText().trim() : "";
        historicalInvoices.clear();
        if (keyword.isEmpty()) {
            historicalInvoices.addAll(InvoiceDao.findAll());
        } else {
            historicalInvoices.addAll(InvoiceDao.search(keyword));
        }

        invoiceHistoryModel.setRowCount(0);
        for (Invoice invoice : historicalInvoices) {
            long subtotal = invoice.getSubtotalAmount() > 0
                    ? invoice.getSubtotalAmount()
                    : invoice.getTotalAmount() + invoice.getTotalDiscount();
            invoiceHistoryModel.addRow(new Object[]{
                    invoice.getInvoiceCode(),
                    invoice.getCustomerName() != null ? invoice.getCustomerName() : "Khách lẻ vãng lai",
                    invoice.getEmployeeName(),
                    invoice.getCreatedAt(),
                    FormatUtils.formatCurrency(subtotal),
                    FormatUtils.formatCurrency(invoice.getTotalDiscount()),
                    FormatUtils.formatCurrency(invoice.getTotalAmount()),
                    FormatUtils.formatCurrency(invoice.getAmountPaid()),
                    FormatUtils.formatCurrency(invoice.getChangeAmount())
            });
        }

        if (!historicalInvoices.isEmpty()) {
            invoiceHistoryTable.setRowSelectionInterval(0, 0);
            loadSelectedInvoiceItems();
        } else {
            invoiceItemsDetailModel.setRowCount(0);
        }
    }

    private void loadSelectedInvoiceItems() {
        int selectedRow = invoiceHistoryTable.getSelectedRow();
        invoiceItemsDetailModel.setRowCount(0);
        if (selectedRow < 0 || selectedRow >= historicalInvoices.size()) {
            return;
        }
        Invoice selectedInvoice = historicalInvoices.get(selectedRow);
        List<InvoiceItem> items = InvoiceDao.findItemsByInvoiceId(selectedInvoice.getId());
        int index = 1;
        for (InvoiceItem item : items) {
            invoiceItemsDetailModel.addRow(new Object[]{
                    index++,
                    item.getProductCode(),
                    item.getProductName(),
                    "Cỡ " + item.getSize(),
                    item.getColor(),
                    item.getQuantity() + " đôi",
                    FormatUtils.formatCurrency(item.getUnitPrice()),
                    FormatUtils.formatCurrency(item.getSubtotal())
            });
        }
    }

    private void previewSelectedHistoryReceipt() {
        int selectedRow = invoiceHistoryTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= historicalInvoices.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một hóa đơn trong danh sách để xem phiếu in!",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Invoice selectedInvoice = historicalInvoices.get(selectedRow);
        List<InvoiceItem> items = InvoiceDao.findItemsByInvoiceId(selectedInvoice.getId());
        showInvoiceReceiptDialog(selectedInvoice, items);
    }

    public static String buildReceiptText(Invoice invoice, List<InvoiceItem> items) {
        long subtotal = invoice.getSubtotalAmount() > 0
                ? invoice.getSubtotalAmount()
                : invoice.getTotalAmount() + invoice.getTotalDiscount();

        StringBuilder receipt = new StringBuilder();
        receipt.append("==============================================================\n");
        receipt.append("           HỆ THỐNG CỬA HÀNG GIÀY DÉP SHOE CARNIVAL           \n");
        receipt.append("         ĐC: 12 Nguyễn Văn Bảo, P.4, Gò Vấp, TP.HCM          \n");
        receipt.append("==============================================================\n");
        receipt.append("                  PHIẾU HÓA ĐƠN BÁN HÀNG                      \n");
        receipt.append("--------------------------------------------------------------\n");
        receipt.append(String.format("Mã hóa đơn : %-22s Ngày: %s\n", invoice.getInvoiceCode(), invoice.getCreatedAt()));
        receipt.append(String.format("Khách hàng : %s\n",
                invoice.getCustomerName() != null ? invoice.getCustomerName() : "Khách lẻ vãng lai"));
        receipt.append(String.format("Thu ngân   : %s\n", invoice.getEmployeeName()));
        receipt.append("--------------------------------------------------------------\n");
        receipt.append(String.format("%-4s %-24s %-5s %-4s %21s\n", "STT", "Tên sản phẩm", "Cỡ", "SL", "Thành tiền"));
        receipt.append("--------------------------------------------------------------\n");

        int index = 1;
        for (InvoiceItem item : items) {
            String shortName = item.getProductName().length() > 24
                    ? item.getProductName().substring(0, 24)
                    : item.getProductName();
            receipt.append(String.format(
                    "%-4d %-24s %-5d %-4d %21s\n",
                    index++,
                    shortName,
                    item.getSize(),
                    item.getQuantity(),
                    FormatUtils.formatCurrency(item.getSubtotal())
            ));
        }

        receipt.append("--------------------------------------------------------------\n");
        receipt.append(String.format("TỔNG TIỀN HÀNG         : %37s\n", FormatUtils.formatCurrency(subtotal)));
        receipt.append(String.format("Giảm khuyến mãi        : %37s\n", formatDiscountLine(invoice.getPromoDiscount())));
        if (invoice.getPromotionNote() != null && !invoice.getPromotionNote().isBlank()) {
            receipt.append(String.format("  (%s)\n", invoice.getPromotionNote().trim()));
        }
        receipt.append(String.format("Giảm theo hạng TV      : %37s\n", formatDiscountLine(invoice.getTierDiscount())));
        receipt.append(String.format("Giảm thêm              : %37s\n", formatDiscountLine(invoice.getManualDiscount())));
        String pointsLabel = invoice.getPointsUsed() > 0
                ? String.format("Đổi điểm (%d điểm)", invoice.getPointsUsed())
                : "Đổi điểm tích lũy";
        receipt.append(String.format("%-22s : %37s\n", pointsLabel, formatDiscountLine(invoice.getPointsDiscount())));
        receipt.append("--------------------------------------------------------------\n");
        receipt.append(String.format("KHÁCH PHẢI TRẢ         : %37s\n", FormatUtils.formatCurrency(invoice.getTotalAmount())));
        receipt.append(String.format("TIỀN KHÁCH ĐƯA         : %37s\n", FormatUtils.formatCurrency(invoice.getAmountPaid())));
        receipt.append(String.format("TIỀN THỐI TRẢ KHÁCH    : %37s\n", FormatUtils.formatCurrency(invoice.getChangeAmount())));
        if (invoice.getCustomerId() != null) {
            receipt.append(String.format("Điểm tích lũy cộng thêm: %37s\n", "+" + invoice.getPointsEarned() + " điểm"));
        }
        receipt.append("==============================================================\n");
        receipt.append("      Cảm ơn Quý khách đã mua sắm tại Cửa hàng Giày Dép!      \n");
        return receipt.toString();
    }

    private static String formatDiscountLine(long amount) {
        return amount > 0 ? ("-" + FormatUtils.formatCurrency(amount)) : "0 VNĐ";
    }

    private void showInvoiceReceiptDialog(Invoice invoice, List<InvoiceItem> items) {
        JTextArea receiptArea = new JTextArea(buildReceiptText(invoice, items), 26, 64);
        receiptArea.setEditable(false);
        receiptArea.setFont(UiFonts.mono(12.5f));
        receiptArea.setBackground(UiColors.SUBTLE_INSET);
        receiptArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null,
                "Phiếu Hóa Đơn Bán Hàng - " + invoice.getInvoiceCode(), true);
        dialog.setLayout(new BorderLayout(0, 8));

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBackground(UiColors.CARD_BG);
        content.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        content.add(new JScrollPane(receiptArea), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton printButton = new JButton("In / PDF hóa đơn", VectorIcons.printIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(printButton);
        printButton.addActionListener(e -> {
            if (!GraphicsEnvironment.isHeadless()) {
                try {
                    receiptArea.print();
                } catch (PrinterException exception) {
                    JOptionPane.showMessageDialog(dialog, "Không thể in phiếu: " + exception.getMessage(),
                            "Lỗi in ấn", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        JButton closeButton = new JButton("Đóng");
        ActionToolbar.stylePrimaryButton(closeButton);
        closeButton.addActionListener(e -> dialog.dispose());
        buttons.add(printButton);
        buttons.add(closeButton);
        content.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private static DocumentListener simpleDocListener(Runnable callback) {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                callback.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                callback.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                callback.run();
            }
        };
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiFonts.medium(12f));
        label.setForeground(UiColors.TEXT_MUTED);
        return label;
    }

    private JLabel createBreakdownValueLabel(boolean bold, Color foreground) {
        JLabel label = new JLabel("0 VNĐ", SwingConstants.RIGHT);
        label.setFont(bold ? UiFonts.semiBold(13f) : UiFonts.semiBold(12.5f));
        label.setForeground(foreground);
        return label;
    }

    private JTextField createReadOnlyField(boolean bold) {
        JTextField field = new JTextField();
        field.setEditable(false);
        field.setBackground(UiColors.CARD_BG);
        field.setForeground(UiColors.TEXT_PRIMARY);
        field.setFont(bold ? UiFonts.semiBold(12.5f) : UiFonts.regular(12.5f));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(2, 6, 2, 6)
        ));
        return field;
    }

    private JTable createPosTable(TableModel model) {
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
        table.setRowHeight(34);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setGridColor(UiColors.BORDER);
        table.setSelectionBackground(UiColors.TABLE_SELECTION_BG);
        table.setSelectionForeground(UiColors.TEXT_PRIMARY);
        table.setFont(UiFonts.regular(12.5f));
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setBackground(UiColors.TABLE_HEADER_BG);
        header.setForeground(UiColors.TEXT_MUTED);
        header.setFont(UiFonts.semiBold(11.5f));
        header.setPreferredSize(new Dimension(100, 32));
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
