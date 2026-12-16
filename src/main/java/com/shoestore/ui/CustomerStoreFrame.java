package com.shoestore.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.shoestore.dao.CategoryDao;
import com.shoestore.dao.CustomerDao;
import com.shoestore.dao.InvoiceDao;
import com.shoestore.dao.ProductDao;
import com.shoestore.dao.PromotionDao;
import com.shoestore.dao.UserDao;
import com.shoestore.model.Category;
import com.shoestore.model.Customer;
import com.shoestore.model.Invoice;
import com.shoestore.model.InvoiceItem;
import com.shoestore.model.Product;
import com.shoestore.model.Promotion;
import com.shoestore.model.User;
import com.shoestore.service.DiscountService;
import com.shoestore.service.LoyaltyTier;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.component.UniformBadgeCellRenderer;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.FormatUtils;
import com.shoestore.util.SessionManager;
import com.shoestore.util.ShoeRenderer;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;

public class CustomerStoreFrame extends JFrame {

    public static final String VIEW_SHOP = "shop";
    public static final String VIEW_CART = "cart";
    public static final String VIEW_ORDERS = "orders";

    private final CustomerWorkspacePanel workspacePanel;

    public CustomerStoreFrame() {
        this(false, null);
    }

    public CustomerStoreFrame(boolean previewMode, Runnable onCloseCallback) {
        super(previewMode
                ? "Shoe Carnival VN - Xem Trước Cửa Hàng"
                : "Shoe Carnival VN - Cửa Hàng Giày Chính Hãng");
        setDefaultCloseOperation(previewMode ? JFrame.DISPOSE_ON_CLOSE : JFrame.EXIT_ON_CLOSE);
        setSize(1366, 820);
        setMinimumSize(new Dimension(1120, 680));
        setLocationRelativeTo(null);

        AtomicBoolean callbackFired = new AtomicBoolean(false);
        Runnable fireCloseCallback = () -> {
            if (onCloseCallback != null && callbackFired.compareAndSet(false, true)) {
                onCloseCallback.run();
            }
        };

        if (previewMode) {
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    fireCloseCallback.run();
                }
            });
            workspacePanel = new CustomerWorkspacePanel(() -> {
                dispose();
                fireCloseCallback.run();
            }, true);
        } else {
            workspacePanel = new CustomerWorkspacePanel(() -> {
                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "Bạn có chắc chắn muốn đăng xuất khỏi cổng mua sắm?",
                        "Xác nhận đăng xuất",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE
                );
                if (confirm == JOptionPane.YES_OPTION) {
                    SessionManager.logout();
                    LoginFrame loginFrame = new LoginFrame();
                    loginFrame.setVisible(true);
                    dispose();
                }
            }, false);
        }
        setContentPane(workspacePanel);
    }

    public void showView(String viewName) {
        workspacePanel.showView(viewName);
    }

    public static CustomerWorkspacePanel createWorkspacePanel(Runnable onLogout) {
        return new CustomerWorkspacePanel(onLogout, false);
    }

    public static class CustomerWorkspacePanel extends JPanel {

        private static final String ALL_BRANDS = "Tất cả thương hiệu";
        private static final String CART_CARD_TABLE = "cart_table";
        private static final String CART_CARD_EMPTY = "cart_empty";
        private static final int HOT_DEALS_TAB_KEY = -99;
        private static final String[] PRICE_RANGES = {
                "Tất cả mức giá",
                "Dưới 1,000,000 VNĐ",
                "1,000,000 – 2,500,000 VNĐ",
                "Trên 2,500,000 VNĐ"
        };
        private static final String[] SORT_OPTIONS = {
                "Phổ biến nhất",
                "Giá: Thấp đến Cao",
                "Giá: Cao đến Thấp",
                "Tên: A - Z"
        };
        private static final int[] BASE_SIZES = {39, 40, 41, 42, 43};
        private static final String[] PAYMENT_METHODS = {
                "Thanh toán khi nhận hàng",
                "Chuyển khoản ngân hàng",
                "Nhận tại cửa hàng"
        };

        private final boolean previewMode;
        private final CardLayout cardLayout = new CardLayout();
        private final JPanel contentContainer = new JPanel(cardLayout);
        private final List<Product> allActiveProducts = new ArrayList<>();
        private final List<Category> allCategories = new ArrayList<>();
        private final List<InvoiceItem> cartItems = new ArrayList<>();
        private final List<Invoice> customerOrders = new ArrayList<>();

        private final Map<Integer, JButton> categoryTabButtons = new LinkedHashMap<>();
        private final Map<String, JButton> sizeTileButtons = new LinkedHashMap<>();
        private final List<QuickCategoryButton> quickCategoryButtons = new ArrayList<>();

        private JTextField globalSearchField;
        private JButton navShopButton;
        private JButton navOrdersButton;
        private JButton navCartButton;
        private JLabel headerGreetingLabel;
        private JPanel categoryTabsContainer;

        private JPanel toastBar;
        private JLabel toastMessageLabel;
        private JButton toastViewCartButton;
        private Timer toastHideTimer;

        private JComboBox<String> brandComboBox;
        private JPanel sizeGridPanel;
        private JComboBox<String> priceRangeComboBox;
        private JCheckBox inStockOnlyCheckBox;
        private JComboBox<String> sortComboBox;
        private JLabel productCountLabel;
        private JPanel productGridPanel;
        private JScrollPane productGridScroll;

        private CardLayout cartBodyCardLayout;
        private JPanel cartBodyCardContainer;
        private JTable cartTable;
        private DefaultTableModel cartTableModel;
        private JButton cartPlusBtn;
        private JButton cartMinusBtn;
        private JButton cartRemoveBtn;
        private JButton cartClearBtn;
        private JButton checkoutSubmitBtn;
        private JLabel cartSummaryCountLabel;
        private JLabel cartSubtotalLabel;
        private JLabel cartTotalPaymentLabel;
        private JTextField checkoutNameField;
        private JTextField checkoutPhoneField;
        private JTextField checkoutAddressField;
        private JComboBox<String> paymentMethodCombo;
        private JLabel cartPromoLabel;
        private JLabel cartPromoNoteLabel;
        private JLabel cartTierCaptionLabel;
        private JLabel cartTierLabel;
        private JCheckBox usePointsCheckBox;
        private JLabel cartPointsLabel;
        private JLabel cartEarnLabel;
        private Customer currentCustomer;
        private final List<Promotion> activePromotions = new ArrayList<>();
        private DiscountService.DiscountBreakdown lastQuote;

        private JLabel memberTierBadge;
        private JLabel profileTierLabel;
        private JLabel profilePointsLabel;
        private JLabel profileSpentLabel;
        private JLabel profileNextTierLabel;
        private JProgressBar profileTierProgress;

        private JLabel memberAvatarLabel;
        private JLabel memberNameLabel;
        private JLabel memberSubtitleLabel;
        private JLabel memberOrderCountBadge;
        private JLabel memberSpentBadge;
        private JLabel ordersHeaderCountLabel;
        private JTable ordersTable;
        private DefaultTableModel ordersTableModel;
        private TealHeaderPanel orderDetailCard;
        private JPanel orderItemsListPanel;
        private JTextField profileCodeField;
        private JTextField profileNameField;
        private JTextField profilePhoneField;
        private JTextField profileAddressField;
        private JPasswordField newPasswordField;
        private JPasswordField confirmPasswordField;

        private Integer selectedCategoryId = null;
        private boolean hotDealsOnly = false;
        private String selectedSizeFilter = "Tất cả";
        private boolean updatingFilters = false;
        private boolean checkoutFieldsPrefilled = false;
        private String activeView = VIEW_SHOP;

        public CustomerWorkspacePanel(Runnable onLogout) {
            this(onLogout, false);
        }

        public CustomerWorkspacePanel(Runnable onLogout, boolean previewMode) {
            super(new BorderLayout());
            this.previewMode = previewMode;
            setBackground(UiColors.CARD_BG);

            JPanel northShell = new JPanel(new BorderLayout());
            northShell.setBackground(UiColors.CARD_BG);
            northShell.add(buildThreeTierHeader(onLogout), BorderLayout.CENTER);
            northShell.add(buildToastBanner(), BorderLayout.SOUTH);
            add(northShell, BorderLayout.NORTH);

            contentContainer.setBackground(UiColors.CARD_BG);
            contentContainer.add(buildShopView(), VIEW_SHOP);
            contentContainer.add(buildCartView(), VIEW_CART);
            contentContainer.add(buildOrdersView(), VIEW_ORDERS);
            add(contentContainer, BorderLayout.CENTER);

            loadCategoriesAndProducts();
            loadCustomerProfileData(true);
            refreshCartView();
            refreshOrdersView();
            showView(VIEW_SHOP);
        }

        public void showView(String viewName) {
            if (VIEW_CART.equals(viewName)) {
                activeView = VIEW_CART;
                loadCategoriesAndProducts();
                reconcileCartWithLiveCatalog();
                loadCustomerProfileData(false);
                refreshCartView();
            } else if (VIEW_ORDERS.equals(viewName)) {
                activeView = VIEW_ORDERS;
                loadCustomerProfileData(false);
                refreshOrdersView();
            } else {
                activeView = VIEW_SHOP;
                loadCategoriesAndProducts();
            }
            cardLayout.show(contentContainer, activeView);
            updateHeaderNavigationState();
            updateCategoryTabStyles();
        }

        public void addSampleItemsForPreview() {
            if (allActiveProducts.isEmpty()) {
                loadCategoriesAndProducts();
            }
            cartItems.clear();
            addSampleProductByCode("SP001");
            addSampleProductByCode("SP002");
            if (cartItems.size() < 2) {
                for (Product product : allActiveProducts) {
                    if (product.getStockQuantity() > 0 && findCartItem(product.getId()) == null) {
                        cartItems.add(createCartItem(product, 1));
                        if (cartItems.size() >= 2) {
                            break;
                        }
                    }
                }
            }
            reloadActivePromotions();
            DiscountService.DiscountBreakdown sampleQuote = computeQuote();
            if (sampleQuote.promoDiscount() == 0L) {
                // Add one product that currently has a line promotion so the preview shows a filled breakdown.
                for (Promotion promotion : activePromotions) {
                    if (promotion.getProductId() == null || findCartItem(promotion.getProductId()) != null) {
                        continue;
                    }
                    Product promoProduct = findActiveProductById(promotion.getProductId());
                    if (promoProduct != null && promoProduct.getStockQuantity() > 0) {
                        int qty = promotion.getBuyQty() > 0 && promotion.getFreeQty() > 0
                                ? Math.min(promoProduct.getStockQuantity(), promotion.getBuyQty() + promotion.getFreeQty())
                                : 1;
                        cartItems.add(createCartItem(promoProduct, Math.max(1, qty)));
                        break;
                    }
                }
            }
            if (usePointsCheckBox != null && currentCustomer != null && currentCustomer.getLoyaltyPoints() > 0) {
                usePointsCheckBox.setSelected(true);
            }
            refreshCartView();
            updateCartBadge();
        }

        private void reloadActivePromotions() {
            activePromotions.clear();
            try {
                activePromotions.addAll(PromotionDao.findActive(LocalDate.now()));
            } catch (RuntimeException exception) {
                // No session / no permission (e.g. preview): quote without promotions.
            }
        }

        private DiscountService.DiscountBreakdown computeQuote() {
            List<DiscountService.CartLine> lines = new ArrayList<>();
            for (InvoiceItem item : cartItems) {
                if (item.getQuantity() > 0) {
                    lines.add(new DiscountService.CartLine(item.getProductId(), item.getQuantity(), item.getUnitPrice()));
                }
            }
            int pointsRequested = usePointsCheckBox != null && usePointsCheckBox.isSelected() && currentCustomer != null
                    ? currentCustomer.getLoyaltyPoints()
                    : 0;
            return DiscountService.quote(lines, activePromotions, LocalDate.now(), currentCustomer, 0L, pointsRequested);
        }

        private void addSampleProductByCode(String code) {
            for (Product product : allActiveProducts) {
                if (code.equalsIgnoreCase(product.getProductCode()) && product.getStockQuantity() > 0) {
                    cartItems.add(createCartItem(product, 1));
                    return;
                }
            }
        }

        private JPanel buildToastBanner() {
            toastBar = new JPanel(new BorderLayout(12, 0));
            toastBar.setBackground(UiColors.PRIMARY_LIGHT);
            toastBar.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.PRIMARY_BORDER),
                    BorderFactory.createEmptyBorder(6, 18, 6, 18)
            ));
            toastMessageLabel = new JLabel();
            toastMessageLabel.setIcon(VectorIcons.checkCircleIcon(15, UiColors.PRIMARY));
            toastMessageLabel.setIconTextGap(8);
            toastMessageLabel.setFont(UiFonts.medium(12.5f));
            toastMessageLabel.setForeground(UiColors.PRIMARY_DARK);

            JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            rightActions.setOpaque(false);

            toastViewCartButton = new JButton("Xem giỏ hàng");
            ActionToolbar.stylePrimaryButton(toastViewCartButton);
            toastViewCartButton.setFont(UiFonts.semiBold(12f));
            toastViewCartButton.setMargin(new Insets(3, 10, 3, 10));
            toastViewCartButton.addActionListener(e -> {
                hideToastBanner();
                showView(VIEW_CART);
            });

            JButton dismissBtn = new JButton("Ẩn");
            ActionToolbar.styleSecondaryButton(dismissBtn);
            dismissBtn.setFont(UiFonts.medium(12f));
            dismissBtn.setMargin(new Insets(3, 10, 3, 10));
            dismissBtn.addActionListener(e -> hideToastBanner());

            rightActions.add(toastViewCartButton);
            rightActions.add(dismissBtn);

            toastBar.add(toastMessageLabel, BorderLayout.CENTER);
            toastBar.add(rightActions, BorderLayout.EAST);
            toastBar.setVisible(false);

            toastHideTimer = new Timer(3200, e -> hideToastBanner());
            toastHideTimer.setRepeats(false);
            return toastBar;
        }

        private void showToast(String message, boolean showCartLink) {
            toastMessageLabel.setText(message);
            toastViewCartButton.setVisible(showCartLink && !VIEW_CART.equals(activeView));
            toastBar.setVisible(true);
            toastHideTimer.restart();
            revalidate();
            repaint();
        }

        private void hideToastBanner() {
            if (toastHideTimer != null) {
                toastHideTimer.stop();
            }
            if (toastBar != null && toastBar.isVisible()) {
                toastBar.setVisible(false);
                revalidate();
                repaint();
            }
        }

        private JPanel buildThreeTierHeader(Runnable onLogout) {
            JPanel headerStack = new JPanel(new MigLayout("fillx, insets 0, gap 0", "[fill,grow]", "[26!][58!][40!]"));
            headerStack.setBackground(UiColors.CARD_BG);

            JPanel promoStrip = new JPanel(new BorderLayout());
            promoStrip.setBackground(UiColors.PRIMARY);
            String promoText = previewMode
                    ? "CHẾ ĐỘ XEM TRƯỚC CỬA HÀNG  •  Miễn phí giao hàng mọi đơn  •  Đổi cỡ trong 30 ngày"
                    : "SHOE PERKS: Miễn phí giao hàng mọi đơn  •  Ưu đãi thành viên đến 20%  •  Đổi cỡ trong 30 ngày";
            JLabel promoLabel = new JLabel(promoText, SwingConstants.CENTER);
            promoLabel.setForeground(Color.WHITE);
            promoLabel.setFont(UiFonts.medium(11.5f));
            promoStrip.add(promoLabel, BorderLayout.CENTER);
            headerStack.add(promoStrip, "growx, wrap");

            JPanel mainHeader = new JPanel(new MigLayout(
                    "fillx, insets 0 18 0 18, gap 10",
                    "[pref!][140:260:,fill,grow][pref!][pref!][pref!][pref!][pref!]",
                    "[center]"
            ));
            mainHeader.setBackground(UiColors.CARD_BG);
            mainHeader.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER));

            JComponent wordmarkLogo = createShoeCarnivalWordmark();
            wordmarkLogo.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    selectedCategoryId = null;
                    hotDealsOnly = false;
                    updateCategoryTabStyles();
                    updateQuickCircleStyles();
                    showView(VIEW_SHOP);
                }
            });

            globalSearchField = new JTextField();
            globalSearchField.setFont(UiFonts.regular(13.5f));
            globalSearchField.setForeground(UiColors.TEXT_PRIMARY);
            globalSearchField.setBackground(UiColors.SUBTLE_INSET);
            globalSearchField.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 6; background: #F3F5F9; borderColor: #E2E6EE; focusedBorderColor: #1B365D");
            globalSearchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,
                    "Tìm tên giày, thương hiệu, màu sắc...");
            globalSearchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                    VectorIcons.searchIcon(16, UiColors.TEXT_MUTED));
            globalSearchField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
            globalSearchField.addActionListener(e -> triggerGlobalSearch());
            globalSearchField.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    if (!updatingFilters && VIEW_SHOP.equals(activeView)) {
                        applyProductFiltersAndRender();
                    }
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    if (!updatingFilters && VIEW_SHOP.equals(activeView)) {
                        applyProductFiltersAndRender();
                    }
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    if (!updatingFilters && VIEW_SHOP.equals(activeView)) {
                        applyProductFiltersAndRender();
                    }
                }
            });

            JButton searchButton = new JButton("Tìm");
            ActionToolbar.stylePrimaryButton(searchButton);
            searchButton.setFont(UiFonts.semiBold(13f));
            searchButton.setMargin(new Insets(6, 16, 6, 16));
            searchButton.addActionListener(e -> triggerGlobalSearch());

            navShopButton = new JButton("Cửa hàng", VectorIcons.shoeIcon(15, UiColors.PRIMARY));
            styleHeaderUtilityButton(navShopButton);
            navShopButton.addActionListener(e -> showView(VIEW_SHOP));

            navOrdersButton = new JButton("Shoe Perks & Đơn mua", VectorIcons.customerIcon(15, UiColors.PRIMARY));
            styleHeaderUtilityButton(navOrdersButton);
            navOrdersButton.addActionListener(e -> showView(VIEW_ORDERS));

            navCartButton = new JButton("Giỏ hàng: 0", VectorIcons.cartIcon(15, UiColors.PRIMARY));
            styleHeaderUtilityButton(navCartButton);
            navCartButton.addActionListener(e -> showView(VIEW_CART));

            String exitLabel = previewMode ? "Đóng xem trước" : "Đăng xuất";
            JButton logoutButton = new JButton(exitLabel, VectorIcons.logoutIcon(15, UiColors.TEXT_PRIMARY));
            ActionToolbar.styleSecondaryButton(logoutButton);
            logoutButton.setMargin(new Insets(6, 12, 6, 12));
            logoutButton.addActionListener(e -> {
                if (onLogout != null) {
                    onLogout.run();
                }
            });

            mainHeader.add(wordmarkLogo);
            mainHeader.add(globalSearchField, "h 36!, growx, wmin 140");
            mainHeader.add(searchButton, "h 36!, wmin pref");
            mainHeader.add(navShopButton, "h 36!, wmin pref");
            mainHeader.add(navOrdersButton, "h 36!, wmin pref");
            mainHeader.add(navCartButton, "h 36!, wmin pref");
            mainHeader.add(logoutButton, "h 36!, wmin pref");
            headerStack.add(mainHeader, "growx, wrap");

            JPanel categoryBar = new JPanel(new BorderLayout(12, 0));
            categoryBar.setBackground(UiColors.CARD_BG);
            categoryBar.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                    BorderFactory.createEmptyBorder(0, 18, 0, 18)
            ));

            categoryTabsContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
            categoryTabsContainer.setOpaque(false);
            categoryBar.add(categoryTabsContainer, BorderLayout.CENTER);

            String greetingPrefix = previewMode ? "Xem trước • " : "Xin chào, ";
            headerGreetingLabel = new JLabel(greetingPrefix + SessionManager.getCurrentDisplayName());
            headerGreetingLabel.setIcon(VectorIcons.customerIcon(14, UiColors.PRIMARY));
            headerGreetingLabel.setIconTextGap(6);
            headerGreetingLabel.setFont(UiFonts.medium(12.5f));
            headerGreetingLabel.setForeground(UiColors.TEXT_PRIMARY);
            categoryBar.add(headerGreetingLabel, BorderLayout.EAST);

            headerStack.add(categoryBar, "growx");
            return headerStack;
        }

        private JComponent createShoeCarnivalWordmark() {
            JComponent logo = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                    int w = getWidth();
                    g2.setColor(UiColors.PRIMARY);
                    g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Arc2D.Double(6, 4, w - 12, 20, 14, 152, Arc2D.OPEN));

                    g2.setFont(UiFonts.bold(16.5f));
                    FontMetrics fm = g2.getFontMetrics();
                    String prefix = "SHOE CARN";
                    String dotLetter = "I";
                    String suffix = "VAL";
                    int totalW = fm.stringWidth(prefix + dotLetter + suffix);
                    int startX = Math.max(4, (w - totalW) / 2);
                    int baselineY = 34;

                    g2.setColor(UiColors.TEXT_PRIMARY);
                    g2.drawString(prefix, startX, baselineY);
                    int iX = startX + fm.stringWidth(prefix);
                    g2.drawString(dotLetter, iX, baselineY);
                    int suffixX = iX + fm.stringWidth(dotLetter);
                    g2.drawString(suffix, suffixX, baselineY);

                    int dotDiameter = 5;
                    int dotX = iX + (fm.stringWidth(dotLetter) - dotDiameter) / 2;
                    int dotY = baselineY - fm.getAscent() - 2;
                    g2.setColor(UiColors.PRIMARY);
                    g2.fill(new Ellipse2D.Double(dotX, dotY, dotDiameter, dotDiameter));
                    g2.dispose();
                }
            };
            logo.setPreferredSize(new Dimension(164, 42));
            logo.setMinimumSize(new Dimension(164, 42));
            logo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            logo.setToolTipText("Shoe Carnival VN - Trang chủ mua sắm");
            return logo;
        }

        private void triggerGlobalSearch() {
            if (!VIEW_SHOP.equals(activeView)) {
                showView(VIEW_SHOP);
            } else {
                applyProductFiltersAndRender();
            }
        }

        private void styleHeaderUtilityButton(JButton button) {
            ActionToolbar.styleSecondaryButton(button);
            button.setMargin(new Insets(6, 12, 6, 12));
            button.setIconTextGap(6);
        }

        private void updateHeaderNavigationState() {
            boolean shopActive = VIEW_SHOP.equals(activeView);
            boolean ordersActive = VIEW_ORDERS.equals(activeView);
            boolean cartActive = VIEW_CART.equals(activeView);

            styleNavButton(navShopButton, shopActive, false, VectorIcons.shoeIcon(15, shopActive ? Color.WHITE : UiColors.PRIMARY));
            styleNavButton(navOrdersButton, ordersActive, false, VectorIcons.customerIcon(15, ordersActive ? Color.WHITE : UiColors.PRIMARY));
            boolean hasItems = !cartItems.isEmpty();
            styleNavButton(navCartButton, cartActive, hasItems, VectorIcons.cartIcon(15, cartActive ? Color.WHITE : UiColors.PRIMARY));
            updateCartBadge();
        }

        private void styleNavButton(JButton button, boolean active, boolean emphasized, javax.swing.Icon icon) {
            button.setIcon(icon);
            if (active) {
                button.setBackground(UiColors.PRIMARY);
                button.setForeground(Color.WHITE);
                button.setFont(UiFonts.semiBold(12.5f));
                button.putClientProperty(
                        FlatClientProperties.STYLE,
                        "arc: 6; borderWidth: 1; borderColor: #1B365D; hoverBackground: #122644"
                );
            } else if (emphasized) {
                button.setBackground(UiColors.PRIMARY_LIGHT);
                button.setForeground(UiColors.PRIMARY);
                button.setFont(UiFonts.semiBold(12.5f));
                button.putClientProperty(
                        FlatClientProperties.STYLE,
                        "arc: 6; borderWidth: 1; borderColor: #6C8AB5; hoverBackground: #E1E9F5"
                );
            } else {
                button.setBackground(UiColors.CARD_BG);
                button.setForeground(UiColors.TEXT_PRIMARY);
                button.setFont(UiFonts.semiBold(12.5f));
                button.putClientProperty(
                        FlatClientProperties.STYLE,
                        "arc: 6; borderWidth: 1; borderColor: #CBD3E1; hoverBackground: #F3F5F9"
                );
            }
        }

        private void updateCartBadge() {
            int totalQty = 0;
            for (InvoiceItem item : cartItems) {
                totalQty = Math.addExact(totalQty, item.getQuantity());
            }
            navCartButton.setText("Giỏ hàng: " + totalQty);
        }

        private void rebuildCategoryTabs() {
            categoryTabsContainer.removeAll();
            categoryTabButtons.clear();

            addCategoryTab(null, "Tất cả giày", "Tất cả danh mục giày chính hãng", false);
            for (Category category : allCategories) {
                addCategoryTab(category.getId(), formatCategoryTabLabel(category.getName()), category.getName(), false);
            }
            addCategoryTab(HOT_DEALS_TAB_KEY, "Ưu đãi hot", "Các mẫu giày đang áp dụng ưu đãi", true);
            updateCategoryTabStyles();
            categoryTabsContainer.revalidate();
            categoryTabsContainer.repaint();
        }

        private String formatCategoryTabLabel(String rawName) {
            if (rawName == null || rawName.isBlank()) {
                return "Danh mục";
            }
            String lower = rawName.toLowerCase(Locale.ROOT);
            if (lower.contains("sneaker")) {
                return "Giày Sneaker";
            }
            if (lower.contains("chạy bộ")) {
                return "Chạy bộ & Thể thao";
            }
            if (lower.contains("giày da")) {
                return "Giày da công sở";
            }
            if (lower.contains("boot")) {
                return "Boot cổ cao";
            }
            if (lower.contains("sandal")) {
                return "Sandal & Dép";
            }
            return rawName.trim();
        }

        private void addCategoryTab(Integer categoryId, String label, String tooltip, boolean isPromoTab) {
            JButton tabButton = new JButton(label);
            tabButton.setToolTipText(tooltip);
            tabButton.setFocusPainted(false);
            tabButton.setContentAreaFilled(false);
            tabButton.setOpaque(true);
            tabButton.setBackground(UiColors.CARD_BG);
            tabButton.setFont(UiFonts.medium(13f));
            tabButton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 2, 0, UiColors.CARD_BG),
                    BorderFactory.createEmptyBorder(9, 4, 7, 4)
            ));
            tabButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tabButton.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (!isTabSelected(categoryId, isPromoTab)) {
                        tabButton.setForeground(isPromoTab ? UiColors.STATUS_URGENT : UiColors.PRIMARY);
                        tabButton.setBorder(BorderFactory.createCompoundBorder(
                                BorderFactory.createMatteBorder(0, 0, 2, 0, UiColors.PRIMARY_BORDER),
                                BorderFactory.createEmptyBorder(9, 4, 7, 4)
                        ));
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    updateCategoryTabStyles();
                }
            });
            tabButton.addActionListener(e -> {
                if (isPromoTab) {
                    hotDealsOnly = true;
                    selectedCategoryId = null;
                } else {
                    hotDealsOnly = false;
                    selectedCategoryId = categoryId;
                }
                if (!VIEW_SHOP.equals(activeView)) {
                    showView(VIEW_SHOP);
                } else {
                    updateCategoryTabStyles();
                    updateQuickCircleStyles();
                    applyProductFiltersAndRender();
                }
            });
            categoryTabButtons.put(categoryId, tabButton);
            categoryTabsContainer.add(tabButton);
        }

        private boolean isTabSelected(Integer key, boolean isPromoTab) {
            if (!VIEW_SHOP.equals(activeView)) {
                return false;
            }
            if (isPromoTab) {
                return hotDealsOnly;
            }
            if (key == null) {
                return !hotDealsOnly && selectedCategoryId == null;
            }
            return !hotDealsOnly && key.equals(selectedCategoryId);
        }

        private void updateCategoryTabStyles() {
            for (Map.Entry<Integer, JButton> entry : categoryTabButtons.entrySet()) {
                Integer key = entry.getKey();
                boolean isPromoTab = key != null && key == HOT_DEALS_TAB_KEY;
                boolean selected = isTabSelected(key, isPromoTab);

                JButton button = entry.getValue();
                if (selected) {
                    Color activeInk = isPromoTab ? UiColors.STATUS_URGENT : UiColors.PRIMARY;
                    button.setForeground(activeInk);
                    button.setFont(UiFonts.semiBold(13f));
                    button.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 2, 0, activeInk),
                            BorderFactory.createEmptyBorder(9, 4, 7, 4)
                    ));
                } else {
                    button.setForeground(isPromoTab ? UiColors.STATUS_URGENT : UiColors.TEXT_PRIMARY);
                    button.setFont(isPromoTab ? UiFonts.semiBold(13f) : UiFonts.medium(13f));
                    button.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 2, 0, UiColors.CARD_BG),
                            BorderFactory.createEmptyBorder(9, 4, 7, 4)
                    ));
                }
            }
        }

        private JPanel buildShopView() {
            JPanel shopPanel = new JPanel(new MigLayout("fill, insets 0, gap 0", "[222!][fill,grow]", "[fill,grow]"));
            shopPanel.setBackground(UiColors.CARD_BG);

            shopPanel.add(buildFacetSidebar(), "growy, w 222!");
            shopPanel.add(buildProductArea(), "grow, wmin 0");
            return shopPanel;
        }

        private JComponent buildFacetSidebar() {
            JPanel sidebar = new JPanel(new MigLayout("fillx, insets 12 14 14 14, gapy 7", "[194!,fill,grow]", ""));
            sidebar.setBackground(UiColors.CARD_BG);

            JLabel titleLabel = new JLabel("Bộ lọc sản phẩm");
            titleLabel.setFont(UiFonts.semiBold(13.5f));
            titleLabel.setForeground(UiColors.TEXT_PRIMARY);
            sidebar.add(titleLabel, "wrap");

            JSeparator topSep = new JSeparator();
            topSep.setForeground(UiColors.BORDER);
            sidebar.add(topSep, "growx, gapbottom 2, wrap");

            sidebar.add(createSectionCaption("Thương hiệu"), "wrap");
            brandComboBox = new JComboBox<>();
            brandComboBox.setFont(UiFonts.regular(13f));
            brandComboBox.setForeground(UiColors.TEXT_PRIMARY);
            brandComboBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            brandComboBox.setPrototypeDisplayValue("Tất cả thương hiệu");
            brandComboBox.addActionListener(e -> {
                if (!updatingFilters) {
                    applyProductFiltersAndRender();
                }
            });
            sidebar.add(brandComboBox, "h 34!, wmin 0, growx, gapbottom 2, wrap");

            sidebar.add(createSectionCaption("Chọn kích cỡ"), "wrap");
            sizeGridPanel = new JPanel(new MigLayout("fillx, insets 0, gap 5", "[60!,fill][60!,fill][60!,fill]", ""));
            sizeGridPanel.setOpaque(false);
            rebuildSizeFilterTiles();
            sidebar.add(sizeGridPanel, "wmin 0, growx, gapbottom 2, wrap");

            sidebar.add(createSectionCaption("Khoảng giá"), "wrap");
            priceRangeComboBox = new JComboBox<>(PRICE_RANGES);
            priceRangeComboBox.setFont(UiFonts.regular(13f));
            priceRangeComboBox.setForeground(UiColors.TEXT_PRIMARY);
            priceRangeComboBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            priceRangeComboBox.setPrototypeDisplayValue("1,000,000 – 2,500,000 VNĐ");
            priceRangeComboBox.addActionListener(e -> {
                if (!updatingFilters) {
                    applyProductFiltersAndRender();
                }
            });
            sidebar.add(priceRangeComboBox, "h 34!, wmin 0, growx, gapbottom 2, wrap");

            sidebar.add(createSectionCaption("Tình trạng kho"), "wrap");
            inStockOnlyCheckBox = new JCheckBox("Chỉ hiện mẫu còn hàng");
            inStockOnlyCheckBox.setOpaque(false);
            inStockOnlyCheckBox.setFont(UiFonts.regular(13f));
            inStockOnlyCheckBox.setForeground(UiColors.TEXT_PRIMARY);
            inStockOnlyCheckBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            inStockOnlyCheckBox.addActionListener(e -> applyProductFiltersAndRender());
            sidebar.add(inStockOnlyCheckBox, "wmin 0, gapbottom 4, wrap");

            JButton resetFiltersButton = new JButton("Đặt lại bộ lọc", VectorIcons.refreshIcon(14, UiColors.PRIMARY));
            ActionToolbar.styleSecondaryButton(resetFiltersButton);
            resetFiltersButton.setMargin(new Insets(5, 8, 5, 8));
            resetFiltersButton.addActionListener(e -> resetShopFilters());
            sidebar.add(resetFiltersButton, "h 34!, wmin 0, growx, wrap");

            JPanel promoCard = new JPanel(new MigLayout("fillx, insets 10 12 10 12, gapy 4", "[170!,fill,grow]", ""));
            promoCard.setBackground(UiColors.PRIMARY_LIGHT);
            promoCard.setBorder(BorderFactory.createLineBorder(UiColors.PRIMARY_BORDER, 1));
            JLabel perkHeading = new JLabel("Shoe Perks Rewards");
            perkHeading.setFont(UiFonts.semiBold(12f));
            perkHeading.setForeground(UiColors.PRIMARY);
            JTextArea perkText = new JTextArea("Tích điểm mỗi đơn hàng Shoe Carnival VN. Miễn phí vận chuyển & đổi cỡ 30 ngày.");
            perkText.setLineWrap(true);
            perkText.setWrapStyleWord(true);
            perkText.setEditable(false);
            perkText.setFocusable(false);
            perkText.setOpaque(false);
            perkText.setBorder(null);
            perkText.setFont(UiFonts.regular(12f));
            perkText.setForeground(UiColors.TEXT_PRIMARY);
            promoCard.add(perkHeading, "wrap");
            promoCard.add(perkText, "wmin 0, growx");
            sidebar.add(promoCard, "gaptop 6, wmin 0, growx");

            JScrollPane sidebarScroll = new JScrollPane(
                    sidebar,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
            );
            sidebarScroll.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UiColors.BORDER));
            sidebarScroll.getViewport().setBackground(UiColors.CARD_BG);
            sidebarScroll.getVerticalScrollBar().setUnitIncrement(18);
            return sidebarScroll;
        }

        private void rebuildSizeFilterTiles() {
            if (sizeGridPanel == null) {
                return;
            }
            Set<Integer> sizes = new TreeSet<>();
            for (int baseSize : BASE_SIZES) {
                sizes.add(baseSize);
            }
            for (Product product : allActiveProducts) {
                if (product.getSize() > 0) {
                    sizes.add(product.getSize());
                }
            }

            List<String> options = new ArrayList<>();
            options.add("Tất cả");
            for (Integer size : sizes) {
                options.add(String.valueOf(size));
            }
            if (!options.contains(selectedSizeFilter)) {
                selectedSizeFilter = "Tất cả";
            }

            sizeGridPanel.removeAll();
            sizeTileButtons.clear();
            for (int i = 0; i < options.size(); i++) {
                String sizeOption = options.get(i);
                JButton tile = new JButton(sizeOption);
                tile.setFont(UiFonts.medium(12.5f));
                tile.setFocusPainted(false);
                tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                tile.setMargin(new Insets(3, 2, 3, 2));
                tile.addActionListener(e -> {
                    selectedSizeFilter = sizeOption;
                    updateSizeTileStyles();
                    applyProductFiltersAndRender();
                });
                sizeTileButtons.put(sizeOption, tile);
                String constraint = (i % 3 == 2) ? "h 31!, wmin 0, wrap" : "h 31!, wmin 0";
                sizeGridPanel.add(tile, constraint);
            }
            updateSizeTileStyles();
            sizeGridPanel.revalidate();
            sizeGridPanel.repaint();
        }

        private void updateSizeTileStyles() {
            for (Map.Entry<String, JButton> entry : sizeTileButtons.entrySet()) {
                boolean selected = entry.getKey().equals(selectedSizeFilter);
                JButton button = entry.getValue();
                if (selected) {
                    button.setBackground(UiColors.PRIMARY);
                    button.setForeground(Color.WHITE);
                    button.putClientProperty(
                            FlatClientProperties.STYLE,
                            "arc: 6; borderWidth: 1; borderColor: #1B365D; hoverBackground: #122644"
                    );
                } else {
                    button.setBackground(UiColors.CARD_BG);
                    button.setForeground(UiColors.TEXT_PRIMARY);
                    button.putClientProperty(
                            FlatClientProperties.STYLE,
                            "arc: 6; borderWidth: 1; borderColor: #CBD3E1; hoverBackground: #F3F5F9"
                    );
                }
            }
        }

        private JComponent buildProductArea() {
            JPanel shopFeedPanel = new JPanel(new MigLayout("wrap 1, fillx, insets 10 16 16 16, gapy 8", "[fill,grow]", ""));
            shopFeedPanel.setBackground(UiColors.CARD_BG);

            shopFeedPanel.add(buildHeroBanner(), "growx, h 142!");
            shopFeedPanel.add(buildQuickCirclesStrip(), "growx");

            JPanel sortBar = new JPanel(new MigLayout("fillx, insets 0 2 0 2, gap 10", "[fill,grow][pref!][176!]", "[center]"));
            sortBar.setOpaque(false);

            productCountLabel = new JLabel("Hiển thị 0 mẫu giày chính hãng");
            productCountLabel.setFont(UiFonts.bold(14.5f));
            productCountLabel.setForeground(UiColors.TEXT_PRIMARY);

            JLabel sortLabel = new JLabel("Sắp xếp:");
            sortLabel.setFont(UiFonts.medium(12.5f));
            sortLabel.setForeground(UiColors.TEXT_MUTED);

            sortComboBox = new JComboBox<>(SORT_OPTIONS);
            sortComboBox.setFont(UiFonts.regular(13f));
            sortComboBox.setForeground(UiColors.TEXT_PRIMARY);
            sortComboBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            sortComboBox.addActionListener(e -> applyProductFiltersAndRender());

            sortBar.add(productCountLabel);
            sortBar.add(sortLabel);
            sortBar.add(sortComboBox, "h 32!");
            shopFeedPanel.add(sortBar, "growx");

            productGridPanel = new JPanel(new MigLayout(
                    "wrap 3, fillx, insets 0, gap 12",
                    "[33%,fill,grow][33%,fill,grow][33%,fill,grow]"
            ));
            productGridPanel.setBackground(UiColors.CARD_BG);
            shopFeedPanel.add(productGridPanel, "growx");

            productGridScroll = new JScrollPane(
                    shopFeedPanel,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
            );
            productGridScroll.setBorder(BorderFactory.createEmptyBorder());
            productGridScroll.getViewport().setBackground(UiColors.CARD_BG);
            productGridScroll.getVerticalScrollBar().setUnitIncrement(18);
            return productGridScroll;
        }

        private JPanel buildHeroBanner() {
            JPanel banner = new JPanel(new MigLayout("fill, insets 14 24 14 24, gap 16", "[fill,grow][pref!]", "[center]")) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setPaint(new LinearGradientPaint(
                            0f, 0f, Math.max(1f, getWidth()), getHeight() * 0.2f,
                            new float[]{0f, 0.55f, 1f},
                            new Color[]{UiColors.HERO_NAVY_START, UiColors.PRIMARY, UiColors.HERO_NAVY_END}
                    ));
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
                    g2.dispose();
                }
            };
            banner.setOpaque(false);

            JPanel leftContent = new JPanel(new MigLayout("insets 0, gapy 6", "[fill,grow]", ""));
            leftContent.setOpaque(false);

            JPanel topBadgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            topBadgeRow.setOpaque(false);
            JLabel hotBadge = new JLabel("ƯU ĐÃI MÙA MỚI") {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(UiColors.ON_NAVY_BORDER);
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, 5, 5));
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            hotBadge.setOpaque(false);
            hotBadge.setForeground(Color.WHITE);
            hotBadge.setFont(UiFonts.semiBold(11f));
            hotBadge.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));

            JLabel subPromo = new JLabel("•  MIỄN PHÍ GIAO HÀNG  •  ĐỔI CỠ 30 NGÀY");
            subPromo.setForeground(UiColors.ON_NAVY_SUBTEXT);
            subPromo.setFont(UiFonts.medium(11.5f));
            topBadgeRow.add(hotBadge);
            topBadgeRow.add(subPromo);

            JLabel headline = new JLabel("<html>Săn giày hiệu chính hãng — Đặc quyền<br>thành viên Shoe Perks</html>");
            headline.setForeground(Color.WHITE);
            headline.setFont(UiFonts.bold(19f));

            JButton exploreBtn = new JButton("Khám phá ngay");
            exploreBtn.setBackground(Color.WHITE);
            exploreBtn.setForeground(UiColors.PRIMARY);
            exploreBtn.setFont(UiFonts.bold(12.5f));
            exploreBtn.setMargin(new Insets(5, 16, 5, 16));
            exploreBtn.setFocusPainted(false);
            exploreBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            exploreBtn.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 6; borderWidth: 0; background: #FFFFFF; foreground: #1B365D; hoverBackground: #EEF2F8");
            exploreBtn.addActionListener(e -> {
                hotDealsOnly = true;
                selectedCategoryId = null;
                updateCategoryTabStyles();
                updateQuickCircleStyles();
                applyProductFiltersAndRender();
            });

            leftContent.add(topBadgeRow, "wrap");
            leftContent.add(headline, "wmin 0, wrap");
            leftContent.add(exploreBtn, "al left, h 32!, w 142!");

            JLabel heroShoePreview = new JLabel(ShoeRenderer.createFloatingHeroIcon("images/shoes/sp011.png", 248, 126));
            heroShoePreview.setOpaque(false);

            banner.add(leftContent, "growx, wmin 0");
            banner.add(heroShoePreview, "w 248!, h 126!");
            return banner;
        }

        private JPanel buildQuickCirclesStrip() {
            JPanel strip = new JPanel(new MigLayout(
                    "fillx, insets 2 0 0 0, gap 8",
                    "[fill,grow][fill,grow][fill,grow][fill,grow][fill,grow][fill,grow]",
                    "[center]"
            ));
            strip.setOpaque(false);
            quickCategoryButtons.clear();

            String[][] presets = {
                    {"Tất cả", "images/shoes/sp002.png", ""},
                    {"Sneaker", "images/shoes/sp005.png", "sneaker"},
                    {"Chạy bộ", "images/shoes/sp001.png", "chạy bộ"},
                    {"Giày da", "images/shoes/sp004.png", "giày da"},
                    {"Boot", "images/shoes/sp009.png", "boot"},
                    {"Sandal", "images/shoes/sp010.png", "sandal"}
            };

            for (String[] preset : presets) {
                QuickCategoryButton circleBtn = new QuickCategoryButton(preset[0], preset[1], preset[2]);
                quickCategoryButtons.add(circleBtn);
                strip.add(circleBtn, "growx");
            }
            updateQuickCircleStyles();
            return strip;
        }

        private void selectCategoryByKeyword(String keyword) {
            hotDealsOnly = false;
            if (keyword == null || keyword.isBlank()) {
                selectedCategoryId = null;
            } else {
                String target = keyword.toLowerCase(Locale.ROOT);
                Integer foundId = null;
                for (Category category : allCategories) {
                    if (safeLower(category.getName()).contains(target)) {
                        foundId = category.getId();
                        break;
                    }
                }
                selectedCategoryId = foundId;
            }
            updateCategoryTabStyles();
            updateQuickCircleStyles();
            applyProductFiltersAndRender();
        }

        private void updateQuickCircleStyles() {
            for (QuickCategoryButton btn : quickCategoryButtons) {
                btn.refreshActiveState();
            }
        }

        private class QuickCategoryButton extends JPanel {

            private final String keyword;
            private final JLabel circleLabel;
            private final JLabel captionLabel;
            private boolean hovered;
            private boolean active;

            QuickCategoryButton(String title, String imagePath, String keyword) {
                super(new MigLayout("fillx, insets 0 4 2 4, gapy 3", "[center]", "[52!][]"));
                this.keyword = keyword;
                setOpaque(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

                ImageIcon circleIcon = ShoeRenderer.createCircularCategoryIcon(imagePath, 48);
                circleLabel = new JLabel() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        int size = Math.min(getWidth(), getHeight()) - 4;
                        int x = (getWidth() - size) / 2;
                        int y = (getHeight() - size) / 2;
                        g2.drawImage(circleIcon.getImage(), x, y, size, size, null);

                        if (active) {
                            g2.setColor(UiColors.PRIMARY);
                            g2.setStroke(new BasicStroke(2.2f));
                        } else if (hovered) {
                            g2.setColor(UiColors.STEEL_BLUE);
                            g2.setStroke(new BasicStroke(1.8f));
                        } else {
                            g2.setColor(UiColors.BORDER);
                            g2.setStroke(new BasicStroke(1.2f));
                        }
                        g2.draw(new Ellipse2D.Double(x, y, size, size));
                        g2.dispose();
                    }
                };
                circleLabel.setPreferredSize(new Dimension(52, 52));

                captionLabel = new JLabel(title, SwingConstants.CENTER);
                captionLabel.setFont(UiFonts.medium(12f));
                captionLabel.setForeground(UiColors.TEXT_PRIMARY);

                add(circleLabel, "w 52!, h 52!, wrap");
                add(captionLabel, "growx");

                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        selectCategoryByKeyword(keyword);
                    }

                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        repaint();
                    }
                });
            }

            void refreshActiveState() {
                if (hotDealsOnly) {
                    active = false;
                } else if (keyword.isBlank()) {
                    active = selectedCategoryId == null;
                } else {
                    active = false;
                    for (Category category : allCategories) {
                        if (selectedCategoryId != null && category.getId() == selectedCategoryId
                                && safeLower(category.getName()).contains(keyword)) {
                            active = true;
                            break;
                        }
                    }
                }
                captionLabel.setForeground(active ? UiColors.PRIMARY : UiColors.TEXT_PRIMARY);
                captionLabel.setFont(active ? UiFonts.semiBold(12f) : UiFonts.medium(12f));
                repaint();
            }
        }

        private void resetShopFilters() {
            updatingFilters = true;
            selectedCategoryId = null;
            hotDealsOnly = false;
            selectedSizeFilter = "Tất cả";
            globalSearchField.setText("");
            if (brandComboBox.getItemCount() > 0) {
                brandComboBox.setSelectedIndex(0);
            }
            priceRangeComboBox.setSelectedIndex(0);
            inStockOnlyCheckBox.setSelected(false);
            sortComboBox.setSelectedIndex(0);
            updatingFilters = false;
            updateCategoryTabStyles();
            updateQuickCircleStyles();
            updateSizeTileStyles();
            applyProductFiltersAndRender();
        }

        private void loadCategoriesAndProducts() {
            reloadActivePromotions();
            updatingFilters = true;
            allCategories.clear();
            allCategories.addAll(CategoryDao.findAll());
            rebuildCategoryTabs();

            allActiveProducts.clear();
            Set<String> brands = new LinkedHashSet<>();
            for (Product product : ProductDao.findAll()) {
                if (product.getStatus() != null && "Ngừng kinh doanh".equalsIgnoreCase(product.getStatus().trim())) {
                    continue;
                }
                allActiveProducts.add(product);
                if (product.getBrand() != null && !product.getBrand().isBlank()) {
                    brands.add(product.getBrand().trim());
                }
            }

            rebuildSizeFilterTiles();

            String previousBrand = (String) brandComboBox.getSelectedItem();
            brandComboBox.removeAllItems();
            brandComboBox.addItem(ALL_BRANDS);
            brands.stream().sorted(String::compareToIgnoreCase).forEach(brandComboBox::addItem);
            if (previousBrand != null) {
                brandComboBox.setSelectedItem(previousBrand);
            }
            if (brandComboBox.getSelectedIndex() < 0 && brandComboBox.getItemCount() > 0) {
                brandComboBox.setSelectedIndex(0);
            }
            updatingFilters = false;

            updateQuickCircleStyles();
            applyProductFiltersAndRender();
        }

        private void applyProductFiltersAndRender() {
            String keyword = globalSearchField.getText() != null
                    ? globalSearchField.getText().trim().toLowerCase(Locale.ROOT)
                    : "";
            String selectedBrand = brandComboBox.getSelectedItem() != null
                    ? brandComboBox.getSelectedItem().toString()
                    : ALL_BRANDS;
            int priceIdx = priceRangeComboBox.getSelectedIndex();
            boolean onlyInStock = inStockOnlyCheckBox.isSelected();

            List<Product> filtered = new ArrayList<>();
            for (Product product : allActiveProducts) {
                if (hotDealsOnly && !isPromoProduct(product)) {
                    continue;
                }
                if (!hotDealsOnly && selectedCategoryId != null && product.getCategoryId() != selectedCategoryId) {
                    continue;
                }
                if (!ALL_BRANDS.equals(selectedBrand)) {
                    String productBrand = product.getBrand() != null ? product.getBrand().trim() : "";
                    if (!selectedBrand.equalsIgnoreCase(productBrand)) {
                        continue;
                    }
                }
                if (!"Tất cả".equals(selectedSizeFilter)) {
                    try {
                        int targetSize = Integer.parseInt(selectedSizeFilter);
                        if (product.getSize() != targetSize) {
                            continue;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
                long price = product.getSellingPrice();
                if (priceIdx == 1 && price >= 1_000_000L) {
                    continue;
                } else if (priceIdx == 2 && (price < 1_000_000L || price > 2_500_000L)) {
                    continue;
                } else if (priceIdx == 3 && price <= 2_500_000L) {
                    continue;
                }
                if (onlyInStock && product.getStockQuantity() <= 0) {
                    continue;
                }
                if (!keyword.isEmpty()) {
                    String haystack = (safeLower(product.getProductCode()) + " "
                            + safeLower(product.getName()) + " "
                            + safeLower(product.getBrand()) + " "
                            + safeLower(product.getCategoryName()) + " "
                            + safeLower(product.getColor()));
                    if (!haystack.contains(keyword)) {
                        continue;
                    }
                }
                filtered.add(product);
            }

            int sortIdx = sortComboBox.getSelectedIndex();
            if (sortIdx == 1) {
                filtered.sort(Comparator.comparingLong(Product::getSellingPrice));
            } else if (sortIdx == 2) {
                filtered.sort(Comparator.comparingLong(Product::getSellingPrice).reversed());
            } else if (sortIdx == 3) {
                filtered.sort(Comparator.comparing(p -> safeLower(p.getName())));
            }

            productCountLabel.setText(hotDealsOnly
                    ? "Ưu đãi Hot Shoe Perks: " + filtered.size() + " mẫu giày giảm giá"
                    : "Hiển thị " + filtered.size() + " mẫu giày chính hãng");
            productGridPanel.removeAll();
            if (filtered.isEmpty()) {
                JPanel emptyCard = new JPanel(new MigLayout("fillx, insets 36 24 36 24, gapy 8", "[center]", ""));
                emptyCard.setBackground(UiColors.CARD_BG);
                emptyCard.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
                JLabel iconLbl = new JLabel(VectorIcons.searchIcon(36, UiColors.STEEL_BLUE));
                JLabel emptyTitle = new JLabel("Không tìm thấy mẫu giày phù hợp với bộ lọc hiện tại");
                emptyTitle.setFont(UiFonts.semiBold(14.5f));
                emptyTitle.setForeground(UiColors.TEXT_PRIMARY);
                JLabel emptySub = new JLabel("Thử thay đổi từ khóa tìm kiếm, kích cỡ hoặc đặt lại bộ lọc để xem toàn bộ sản phẩm.");
                emptySub.setFont(UiFonts.regular(12.5f));
                emptySub.setForeground(UiColors.TEXT_MUTED);
                JButton clearFiltersBtn = new JButton("Đặt lại bộ lọc", VectorIcons.refreshIcon(14, Color.WHITE));
                ActionToolbar.stylePrimaryButton(clearFiltersBtn);
                clearFiltersBtn.addActionListener(e -> resetShopFilters());
                emptyCard.add(iconLbl, "wrap");
                emptyCard.add(emptyTitle, "wrap");
                emptyCard.add(emptySub, "gapbottom 6, wrap");
                emptyCard.add(clearFiltersBtn, "h 34!");
                productGridPanel.add(emptyCard, "span 3, growx");
            } else {
                for (Product product : filtered) {
                    productGridPanel.add(buildProductCard(product), "growx, sg card");
                }
            }
            productGridPanel.revalidate();
            productGridPanel.repaint();
            if (productGridScroll != null) {
                SwingUtilities.invokeLater(() -> productGridScroll.getVerticalScrollBar().setValue(0));
            }
        }

        private Promotion findProductPromotion(Product product) {
            if (product == null) {
                return null;
            }
            LocalDate today = LocalDate.now();
            Promotion best = null;
            long bestScore = 0L;
            for (Promotion p : activePromotions) {
                if (p == null || p.getType() == null || p.getProductId() == null || p.getProductId() != product.getId()) {
                    continue;
                }
                if (!p.isActiveOn(today)) {
                    continue;
                }
                long score = switch (p.getType()) {
                    case PRODUCT_PERCENT -> Math.max(1L, product.getSellingPrice() * p.getPercent() / 100L);
                    case BUY_X_GET_Y -> p.getBuyQty() > 0 && p.getFreeQty() > 0
                            ? Math.max(1L, product.getSellingPrice() * p.getFreeQty() / (p.getBuyQty() + p.getFreeQty()))
                            : 0L;
                    case INVOICE_PERCENT -> 0L;
                };
                if (score > bestScore) {
                    bestScore = score;
                    best = p;
                }
            }
            return best;
        }

        private boolean isPromoProduct(Product product) {
            return product != null && product.getStockQuantity() > 0 && findProductPromotion(product) != null;
        }

        private String resolveProductRating(Product product) {
            int mod = Math.abs(product.getId()) % 4;
            if (mod == 0) {
                return "5.0";
            }
            if (mod == 1) {
                return "4.9";
            }
            if (mod == 2) {
                return "4.8";
            }
            return "4.7";
        }

        private JPanel buildProductCard(Product product) {
            JPanel card = new JPanel(new MigLayout("fillx, insets 0, gap 0", "[fill,grow]", "[138!][]"));
            card.setBackground(UiColors.CARD_BG);
            card.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

            int stock = product.getStockQuantity();
            Promotion productPromo = stock > 0 ? findProductPromotion(product) : null;
            boolean promo = productPromo != null;

            JPanel imageSection = new JPanel(new MigLayout("fillx, insets 6 10 4 10, gapy 2", "[fill,grow]", "[20!][106!]"));
            imageSection.setBackground(UiColors.SUBTLE_INSET);
            imageSection.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER));
            imageSection.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            imageSection.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    openProductDetailDialog(product);
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    card.setBorder(BorderFactory.createLineBorder(UiColors.STEEL_BLUE, 1));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    card.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
                }
            });

            JPanel overlayTop = new JPanel(new BorderLayout());
            overlayTop.setOpaque(false);

            JLabel badgeLabel = new JLabel("", SwingConstants.CENTER);
            badgeLabel.setOpaque(true);
            badgeLabel.setBackground(UiColors.CARD_BG);
            badgeLabel.setFont(UiFonts.bold(10.5f));
            badgeLabel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiColors.BORDER, 1),
                    BorderFactory.createEmptyBorder(1, 7, 1, 7)
            ));
            if (stock <= 0) {
                badgeLabel.setText("HẾT HÀNG");
                badgeLabel.setForeground(UiColors.STATUS_URGENT);
            } else if (promo) {
                String badgeText = productPromo.getType() == com.shoestore.model.PromotionType.BUY_X_GET_Y
                        ? "Mua " + productPromo.getBuyQty() + " tặng " + productPromo.getFreeQty()
                        : "-" + productPromo.getPercent() + "%";
                badgeLabel.setText(badgeText);
                badgeLabel.setForeground(UiColors.STATUS_URGENT);
            } else {
                badgeLabel.setText("SHOE PERKS");
                badgeLabel.setForeground(UiColors.PRIMARY);
            }

            JLabel sizeLabel = new JLabel("Cỡ " + product.getSize(), SwingConstants.RIGHT);
            sizeLabel.setOpaque(false);
            sizeLabel.setForeground(UiColors.TEXT_PRIMARY);
            sizeLabel.setFont(UiFonts.medium(11.5f));

            overlayTop.add(badgeLabel, BorderLayout.WEST);
            overlayTop.add(sizeLabel, BorderLayout.EAST);

            JLabel photoLabel = new JLabel(ShoeRenderer.createProductImageIcon(product, 196, 102), SwingConstants.CENTER);
            imageSection.add(overlayTop, "growx, wrap");
            imageSection.add(photoLabel, "grow");
            card.add(imageSection, "growx, h 138!, wrap");

            JPanel body = new JPanel(new MigLayout("fillx, insets 8 12 10 12, gapy 4", "[fill,grow]", ""));
            body.setBackground(UiColors.CARD_BG);

            JPanel metaRow = new JPanel(new BorderLayout(6, 0));
            metaRow.setOpaque(false);
            String brandLabelText = (product.getBrand() != null && !product.getBrand().isBlank())
                    ? product.getBrand().trim()
                    : "Shoe Carnival";
            JLabel brandColorLabel = new JLabel(brandLabelText + "  •  " + product.getColor());
            brandColorLabel.setFont(UiFonts.regular(12f));
            brandColorLabel.setForeground(UiColors.TEXT_MUTED);

            String stockText;
            Color stockColor;
            if (stock <= 0) {
                stockText = "Tạm hết hàng";
                stockColor = UiColors.STATUS_URGENT;
            } else if (stock <= 5) {
                stockText = "Sắp hết • Còn " + stock;
                stockColor = UiColors.STATUS_LOW_STOCK;
            } else {
                stockText = "Còn " + stock + " đôi";
                stockColor = UiColors.TEXT_MUTED;
            }
            JLabel stockLabel = new JLabel(stockText);
            stockLabel.setFont(UiFonts.medium(12f));
            stockLabel.setForeground(stockColor);

            metaRow.add(brandColorLabel, BorderLayout.WEST);
            metaRow.add(stockLabel, BorderLayout.EAST);
            body.add(metaRow, "growx, wrap");

            JLabel nameLabel = new JLabel(product.getName());
            nameLabel.setFont(UiFonts.bold(13.5f));
            nameLabel.setForeground(UiColors.TEXT_PRIMARY);
            nameLabel.setToolTipText(product.getName());
            nameLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            nameLabel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    openProductDetailDialog(product);
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    nameLabel.setForeground(UiColors.PRIMARY);
                    card.setBorder(BorderFactory.createLineBorder(UiColors.STEEL_BLUE, 1));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    nameLabel.setForeground(UiColors.TEXT_PRIMARY);
                    card.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
                }
            });
            body.add(nameLabel, "growx, wmin 0, h 20!, wrap");

            JLabel ratingLabel = new JLabel(resolveProductRating(product), VectorIcons.starRatingIcon(11, UiColors.PRIMARY, 5), SwingConstants.LEFT);
            ratingLabel.setIconTextGap(6);
            ratingLabel.setFont(UiFonts.medium(11.5f));
            ratingLabel.setForeground(UiColors.TEXT_MUTED);
            body.add(ratingLabel, "growx, wrap");

            JPanel priceRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            priceRow.setOpaque(false);
            boolean percentPromo = promo && productPromo.getType() == com.shoestore.model.PromotionType.PRODUCT_PERCENT;
            long displayPrice = percentPromo
                    ? product.getSellingPrice() - (product.getSellingPrice() * productPromo.getPercent() / 100L)
                    : product.getSellingPrice();
            JLabel priceLabel = new JLabel(FormatUtils.formatCurrency(displayPrice));
            priceLabel.setFont(UiFonts.bold(14.5f));
            priceLabel.setForeground(UiColors.TEXT_PRIMARY);
            priceRow.add(priceLabel);
            if (percentPromo) {
                JLabel msrpLabel = new JLabel(FormatUtils.formatCurrency(product.getSellingPrice()));
                msrpLabel.setFont(UiFonts.strikethrough(11.5f));
                msrpLabel.setForeground(UiColors.MUTED_DOT);
                priceRow.add(msrpLabel);
            }
            body.add(priceRow, "growx, gapbottom 2, wrap");

            JPanel actionRow = new JPanel(new MigLayout("fillx, insets 0, gap 8", "[50%,fill,grow][50%,fill,grow]", ""));
            actionRow.setOpaque(false);

            JButton detailButton = new JButton("Chi tiết");
            ActionToolbar.styleSecondaryButton(detailButton);
            detailButton.setMargin(new Insets(4, 8, 4, 8));
            detailButton.addActionListener(e -> openProductDetailDialog(product));

            String defaultAddText = stock > 0 ? "+ Giỏ hàng" : "Hết hàng";
            JButton addButton = new JButton(defaultAddText);
            ActionToolbar.stylePrimaryButton(addButton);
            addButton.setMargin(new Insets(4, 8, 4, 8));
            addButton.setEnabled(stock > 0);
            addButton.addActionListener(e -> {
                if (addProductToCart(product, 1, true)) {
                    addButton.setText("Đã thêm");
                    Timer resetBtn = new Timer(950, evt -> addButton.setText(defaultAddText));
                    resetBtn.setRepeats(false);
                    resetBtn.start();
                }
            });

            actionRow.add(detailButton, "h 32!, growx, sg cardbtn");
            actionRow.add(addButton, "h 32!, growx, sg cardbtn");
            body.add(actionRow, "growx");

            card.add(body, "growx");
            return card;
        }

        private void openProductDetailDialog(Product product) {
            Product fresh = ProductDao.findById(product.getId());
            Product target = fresh != null ? fresh : product;
            int stock = target.getStockQuantity();
            Promotion productPromo = stock > 0 ? findProductPromotion(target) : null;
            boolean promo = productPromo != null;
            InvoiceItem inCart = findCartItem(target.getId());
            int inCartQty = inCart != null ? inCart.getQuantity() : 0;

            Window owner = SwingUtilities.getWindowAncestor(this);
            JDialog dialog = new JDialog(owner, "Chi tiết sản phẩm - " + target.getProductCode(), JDialog.ModalityType.APPLICATION_MODAL);
            dialog.setLayout(new BorderLayout());
            dialog.setResizable(false);

            TealHeaderPanel panel = new TealHeaderPanel(
                    "Thông tin chi tiết mẫu giày",
                    new MigLayout("fillx, insets 0, gap 16", "[344!][328!,fill,grow]", "[fill]")
            );
            panel.setBodyPadding(16, 18, 16, 18);

            JLabel bigPhoto = new JLabel(ShoeRenderer.createProductImageIcon(target, 340, 224), SwingConstants.CENTER);
            bigPhoto.setPreferredSize(new Dimension(340, 224));
            bigPhoto.setOpaque(true);
            bigPhoto.setBackground(UiColors.SUBTLE_INSET);
            bigPhoto.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
            panel.getBodyPanel().add(bigPhoto, "aligny top");

            JPanel info = new JPanel(new MigLayout("fillx, insets 0, gapy 7", "[106!][fill,grow]", ""));
            info.setOpaque(false);

            String promoTag = !promo ? "SHOE PERKS"
                    : (productPromo.getType() == com.shoestore.model.PromotionType.BUY_X_GET_Y
                    ? "ƯU ĐÃI MUA " + productPromo.getBuyQty() + " TẶNG " + productPromo.getFreeQty()
                    : "ƯU ĐÃI -" + productPromo.getPercent() + "%");
            String badgeTag = stock <= 0 ? "HẾT HÀNG" : promoTag;
            JLabel brandCat = new JLabel((target.getBrand() != null ? target.getBrand().toUpperCase(Locale.ROOT) : "SHOE CARNIVAL")
                    + "  •  " + target.getCategoryName() + "  •  " + badgeTag);
            brandCat.setFont(UiFonts.semiBold(11.5f));
            brandCat.setForeground(stock <= 0 || promo ? UiColors.STATUS_URGENT : UiColors.PRIMARY);
            info.add(brandCat, "span 2, wrap");

            JLabel title = new JLabel("<html><div style='width:300px;'>" + target.getName() + "</div></html>");
            title.setFont(UiFonts.bold(16f));
            title.setForeground(UiColors.TEXT_PRIMARY);
            info.add(title, "span 2, wrap");

            JPanel priceStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            priceStrip.setOpaque(false);
            boolean percentPromo = promo && productPromo.getType() == com.shoestore.model.PromotionType.PRODUCT_PERCENT;
            long displayPrice = percentPromo
                    ? target.getSellingPrice() - (target.getSellingPrice() * productPromo.getPercent() / 100L)
                    : target.getSellingPrice();
            JLabel price = new JLabel(FormatUtils.formatCurrency(displayPrice));
            price.setFont(UiFonts.bold(18f));
            price.setForeground(UiColors.PRIMARY);
            priceStrip.add(price);
            if (percentPromo) {
                JLabel msrpLabel = new JLabel(FormatUtils.formatCurrency(target.getSellingPrice()));
                msrpLabel.setFont(UiFonts.strikethrough(13f));
                msrpLabel.setForeground(UiColors.MUTED_DOT);
                priceStrip.add(msrpLabel);
            }
            info.add(priceStrip, "span 2, gapbottom 4, wrap");

            addDetailLine(info, "Mã sản phẩm:", target.getProductCode());
            addDetailLine(info, "Kích cỡ:", "Cỡ " + target.getSize());
            addDetailLine(info, "Màu sắc:", target.getColor());
            addDetailLine(info, "Tồn kho:", stock > 0 ? "Còn " + stock + " đôi" : "Tạm hết hàng");
            if (inCartQty > 0) {
                addDetailLine(info, "Trong giỏ hàng:", "Đã chọn " + inCartQty + " đôi");
            }
            addDetailLine(info, "Chính sách:", "Đổi cỡ miễn phí trong 30 ngày");

            int remainingAllowed = Math.max(1, stock - inCartQty);
            JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, remainingAllowed, 1));
            qtySpinner.setEnabled(stock > inCartQty);
            qtySpinner.setFont(UiFonts.semiBold(13.5f));

            JLabel qtyCaption = new JLabel("Số lượng mua:");
            qtyCaption.setFont(UiFonts.medium(12.5f));
            qtyCaption.setForeground(UiColors.TEXT_MUTED);
            info.add(qtyCaption);
            info.add(qtySpinner, "w 96!, h 32!, wrap");

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            buttons.setOpaque(false);
            JButton closeBtn = new JButton("Đóng");
            ActionToolbar.styleSecondaryButton(closeBtn);
            closeBtn.addActionListener(e -> dialog.dispose());

            JButton addToCartBtn = new JButton(
                    stock <= 0 ? "Hết hàng" : (stock <= inCartQty ? "Đã đạt giới hạn kho" : "Thêm vào giỏ"),
                    VectorIcons.cartIcon(15, Color.WHITE)
            );
            ActionToolbar.stylePrimaryButton(addToCartBtn);
            addToCartBtn.setEnabled(stock > inCartQty);
            addToCartBtn.addActionListener(e -> {
                int qty = ((Number) qtySpinner.getValue()).intValue();
                if (addProductToCart(target, qty, true)) {
                    dialog.dispose();
                }
            });

            buttons.add(closeBtn);
            buttons.add(addToCartBtn);
            info.add(buttons, "span 2, growx, gaptop 8");

            panel.getBodyPanel().add(info, "grow");
            dialog.add(panel, BorderLayout.CENTER);
            dialog.getRootPane().setDefaultButton(addToCartBtn.isEnabled() ? addToCartBtn : closeBtn);
            dialog.getRootPane().registerKeyboardAction(
                    e -> dialog.dispose(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW
            );
            dialog.pack();
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        }

        private void addDetailLine(JPanel parent, String caption, String value) {
            JLabel cap = new JLabel(caption);
            cap.setFont(UiFonts.medium(12.5f));
            cap.setForeground(UiColors.TEXT_MUTED);
            JLabel val = new JLabel(value);
            val.setFont(UiFonts.regular(13.5f));
            val.setForeground(UiColors.TEXT_PRIMARY);
            parent.add(cap);
            parent.add(val, "wrap");
        }

        private boolean addProductToCart(Product product, int quantityToAdd, boolean showInlineToast) {
            Product fresh = ProductDao.findById(product.getId());
            Product live = fresh != null ? fresh : product;
            if (live.getStatus() != null && "Ngừng kinh doanh".equalsIgnoreCase(live.getStatus().trim())) {
                JOptionPane.showMessageDialog(this, "Sản phẩm này hiện đã ngừng kinh doanh.", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return false;
            }
            if (live.getStockQuantity() <= 0) {
                JOptionPane.showMessageDialog(this, "Sản phẩm này hiện đã hết hàng.", "Hết hàng", JOptionPane.WARNING_MESSAGE);
                return false;
            }
            InvoiceItem existing = findCartItem(live.getId());
            int currentQty = existing != null ? existing.getQuantity() : 0;
            int nextQty = Math.addExact(currentQty, quantityToAdd);
            if (nextQty > live.getStockQuantity()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Số lượng trong giỏ vượt quá tồn kho hiện có " + live.getStockQuantity() + " đôi.",
                        "Không đủ tồn kho",
                        JOptionPane.WARNING_MESSAGE
                );
                return false;
            }
            if (existing != null) {
                existing.setUnitPrice(live.getSellingPrice());
                existing.setQuantity(nextQty);
                existing.setSubtotal(Math.multiplyExact(live.getSellingPrice(), nextQty));
            } else {
                cartItems.add(createCartItem(live, quantityToAdd));
            }
            refreshCartView();
            updateHeaderNavigationState();
            if (showInlineToast) {
                showToast("Đã thêm " + quantityToAdd + " đôi " + live.getName() + " vào giỏ hàng.", true);
            }
            return true;
        }

        private void reconcileCartWithLiveCatalog() {
            if (cartItems.isEmpty()) {
                return;
            }
            boolean adjusted = false;
            List<InvoiceItem> updated = new ArrayList<>();
            for (InvoiceItem item : cartItems) {
                Product live = findActiveProductById(item.getProductId());
                if (live == null
                        || (live.getStatus() != null && "Ngừng kinh doanh".equalsIgnoreCase(live.getStatus().trim()))
                        || live.getStockQuantity() <= 0) {
                    adjusted = true;
                    continue;
                }
                int clampedQty = Math.min(item.getQuantity(), live.getStockQuantity());
                if (clampedQty != item.getQuantity() || live.getSellingPrice() != item.getUnitPrice()) {
                    adjusted = true;
                }
                item.setProductName(live.getName());
                item.setSize(live.getSize());
                item.setColor(live.getColor());
                item.setUnitPrice(live.getSellingPrice());
                item.setQuantity(clampedQty);
                item.setSubtotal(Math.multiplyExact(live.getSellingPrice(), clampedQty));
                updated.add(item);
            }
            if (adjusted) {
                cartItems.clear();
                cartItems.addAll(updated);
                showToast("Giỏ hàng đã được đồng bộ lại theo giá bán và tồn kho mới nhất.", false);
            }
        }

        private InvoiceItem createCartItem(Product product, int quantity) {
            return new InvoiceItem(
                    product.getId(),
                    product.getProductCode(),
                    product.getName(),
                    product.getSize(),
                    product.getColor(),
                    quantity,
                    product.getSellingPrice(),
                    Math.multiplyExact(product.getSellingPrice(), quantity)
            );
        }

        private InvoiceItem findCartItem(int productId) {
            for (InvoiceItem item : cartItems) {
                if (item.getProductId() == productId) {
                    return item;
                }
            }
            return null;
        }

        private Product findActiveProductById(int productId) {
            for (Product product : allActiveProducts) {
                if (product.getId() == productId) {
                    return product;
                }
            }
            return ProductDao.findById(productId);
        }

        private JPanel buildCartView() {
            JPanel cartPanel = new JPanel(new MigLayout("fill, insets 12 16 12 16, gap 12", "[63%,fill,grow][37%,fill,grow]", "[fill,grow]"));
            cartPanel.setBackground(UiColors.WORKSPACE_BG);

            TealHeaderPanel leftCartCard = new TealHeaderPanel("Giỏ hàng của bạn");
            leftCartCard.setBodyPadding(10, 12, 10, 12);

            JLabel freeShipBadge = new JLabel("Miễn phí vận chuyển");
            freeShipBadge.setOpaque(false);
            freeShipBadge.setForeground(UiColors.PRIMARY);
            freeShipBadge.setFont(UiFonts.semiBold(12.5f));
            leftCartCard.setHeaderRightComponent(freeShipBadge);

            String[] columns = {"Mã", "Tên sản phẩm", "Cỡ & Màu", "Đơn giá", "SL", "Thành tiền"};
            cartTableModel = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            cartTable = TealHeaderPanel.createTable(cartTableModel);
            cartTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            cartTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
            cartTable.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            configureColumnWidth(cartTable.getColumnModel().getColumn(0), 58, 64, 78);
            configureColumnWidth(cartTable.getColumnModel().getColumn(1), 165, 196, 360);
            configureColumnWidth(cartTable.getColumnModel().getColumn(2), 132, 148, 180);
            configureColumnWidth(cartTable.getColumnModel().getColumn(3), 112, 120, 144);
            configureColumnWidth(cartTable.getColumnModel().getColumn(4), 46, 52, 64);
            configureColumnWidth(cartTable.getColumnModel().getColumn(5), 116, 124, 152);

            DefaultTableCellRenderer leftAccentRenderer = createAlignedRenderer(SwingConstants.CENTER, true);
            DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER, false);
            DefaultTableCellRenderer leftTextRenderer = createAlignedRenderer(SwingConstants.LEFT, false);
            DefaultTableCellRenderer rightRenderer = createAlignedRenderer(SwingConstants.RIGHT, false);
            cartTable.getColumnModel().getColumn(0).setCellRenderer(leftAccentRenderer);
            cartTable.getColumnModel().getColumn(1).setCellRenderer(leftTextRenderer);
            cartTable.getColumnModel().getColumn(2).setCellRenderer(centerRenderer);
            cartTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);
            cartTable.getColumnModel().getColumn(4).setCellRenderer(centerRenderer);
            cartTable.getColumnModel().getColumn(5).setCellRenderer(rightRenderer);
            cartTable.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    updateCartActionButtonsState();
                }
            });

            JScrollPane tableScroll = new JScrollPane(cartTable);
            tableScroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
            tableScroll.getViewport().setBackground(UiColors.CARD_BG);
            tableScroll.getVerticalScrollBar().setUnitIncrement(18);

            JPanel emptyCartPanel = new JPanel(new MigLayout("fill, insets 24", "[center]", "push[][][][]push"));
            emptyCartPanel.setBackground(UiColors.CARD_BG);
            emptyCartPanel.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
            JLabel emptyCartIcon = new JLabel(VectorIcons.cartIcon(42, UiColors.STEEL_BLUE));
            JLabel emptyCartTitle = new JLabel("Giỏ hàng của bạn đang trống");
            emptyCartTitle.setFont(UiFonts.bold(15f));
            emptyCartTitle.setForeground(UiColors.TEXT_PRIMARY);
            JLabel emptyCartSub = new JLabel("Hãy chọn mẫu giày ưng ý từ cửa hàng để thêm vào giỏ.");
            emptyCartSub.setFont(UiFonts.regular(13f));
            emptyCartSub.setForeground(UiColors.TEXT_MUTED);
            JButton browseShopBtn = new JButton("Khám phá cửa hàng", VectorIcons.shoeIcon(15, Color.WHITE));
            ActionToolbar.stylePrimaryButton(browseShopBtn);
            browseShopBtn.addActionListener(e -> showView(VIEW_SHOP));
            emptyCartPanel.add(emptyCartIcon, "wrap");
            emptyCartPanel.add(emptyCartTitle, "gaptop 6, wrap");
            emptyCartPanel.add(emptyCartSub, "gaptop 2, gapbottom 10, wrap");
            emptyCartPanel.add(browseShopBtn, "h 36!");

            cartBodyCardLayout = new CardLayout();
            cartBodyCardContainer = new JPanel(cartBodyCardLayout);
            cartBodyCardContainer.setBackground(UiColors.CARD_BG);
            cartBodyCardContainer.add(tableScroll, CART_CARD_TABLE);
            cartBodyCardContainer.add(emptyCartPanel, CART_CARD_EMPTY);
            leftCartCard.getBodyPanel().add(cartBodyCardContainer, BorderLayout.CENTER);

            JPanel cartActionBar = new JPanel(new MigLayout(
                    "fillx, insets 8 0 0 0, gap 6",
                    "[pref!][pref!][pref!][pref!][grow][pref!]",
                    "[center]"
            ));
            cartActionBar.setOpaque(false);

            cartPlusBtn = new JButton("+ Tăng SL");
            ActionToolbar.styleSecondaryButton(cartPlusBtn);
            cartPlusBtn.setMargin(new Insets(5, 8, 5, 8));
            cartPlusBtn.addActionListener(e -> adjustSelectedCartQuantity(1));

            cartMinusBtn = new JButton("- Giảm SL");
            ActionToolbar.styleSecondaryButton(cartMinusBtn);
            cartMinusBtn.setMargin(new Insets(5, 8, 5, 8));
            cartMinusBtn.addActionListener(e -> adjustSelectedCartQuantity(-1));

            cartRemoveBtn = new JButton("Xóa món chọn");
            ActionToolbar.styleDangerOutlineButton(cartRemoveBtn);
            cartRemoveBtn.setMargin(new Insets(5, 8, 5, 8));
            cartRemoveBtn.addActionListener(e -> removeSelectedCartItem());

            cartClearBtn = new JButton("Làm trống giỏ");
            ActionToolbar.styleDangerOutlineButton(cartClearBtn);
            cartClearBtn.setMargin(new Insets(5, 8, 5, 8));
            cartClearBtn.addActionListener(e -> confirmClearCart());

            JButton continueBtn = new JButton("Tiếp tục mua sắm");
            ActionToolbar.stylePrimaryButton(continueBtn);
            continueBtn.setMargin(new Insets(5, 10, 5, 10));
            continueBtn.addActionListener(e -> showView(VIEW_SHOP));

            cartActionBar.add(cartPlusBtn, "h 32!, wmin pref");
            cartActionBar.add(cartMinusBtn, "h 32!, wmin pref");
            cartActionBar.add(cartRemoveBtn, "h 32!, wmin pref");
            cartActionBar.add(cartClearBtn, "h 32!, wmin pref");
            cartActionBar.add(new JLabel(), "growx");
            cartActionBar.add(continueBtn, "h 32!, wmin pref");
            leftCartCard.getBodyPanel().add(cartActionBar, BorderLayout.SOUTH);

            TealHeaderPanel rightCheckoutCard = new TealHeaderPanel("Thông tin giao nhận & đặt hàng");
            rightCheckoutCard.setBodyPadding(0, 0, 0, 0);

            class ViewportWidthPanel extends JPanel implements javax.swing.Scrollable {
                ViewportWidthPanel(java.awt.LayoutManager layout) {
                    super(layout);
                }

                @Override
                public Dimension getPreferredScrollableViewportSize() {
                    return getPreferredSize();
                }

                @Override
                public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
                    return 18;
                }

                @Override
                public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
                    return 64;
                }

                @Override
                public boolean getScrollableTracksViewportWidth() {
                    return true;
                }

                @Override
                public boolean getScrollableTracksViewportHeight() {
                    return false;
                }
            }
            JPanel checkoutBody = new ViewportWidthPanel(new MigLayout("fillx, insets 8 14 8 14, gapy 4", "[56%,fill,grow][44%,fill,grow]", ""));
            checkoutBody.setBackground(UiColors.CARD_BG);

            JLabel perkBanner = new JLabel("SHOE PERKS: Miễn phí giao hàng toàn quốc  •  Đổi cỡ 30 ngày", SwingConstants.CENTER);
            perkBanner.setOpaque(true);
            perkBanner.setBackground(UiColors.PRIMARY_LIGHT);
            perkBanner.setForeground(UiColors.PRIMARY_DARK);
            perkBanner.setFont(UiFonts.medium(11.5f));
            perkBanner.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiColors.PRIMARY_BORDER, 1),
                    BorderFactory.createEmptyBorder(6, 8, 6, 8)
            ));
            checkoutBody.add(perkBanner, "span 2, growx, gapbottom 2, wrap");

            checkoutNameField = new JTextField();
            checkoutNameField.setFont(UiFonts.regular(13f));
            checkoutNameField.setForeground(UiColors.TEXT_PRIMARY);
            checkoutPhoneField = new JTextField();
            checkoutPhoneField.setFont(UiFonts.regular(13f));
            checkoutPhoneField.setForeground(UiColors.TEXT_PRIMARY);
            checkoutAddressField = new JTextField();
            checkoutAddressField.setFont(UiFonts.regular(13f));
            checkoutAddressField.setForeground(UiColors.TEXT_PRIMARY);
            paymentMethodCombo = new JComboBox<>(PAYMENT_METHODS);
            paymentMethodCombo.setFont(UiFonts.regular(13f));
            paymentMethodCombo.setForeground(UiColors.TEXT_PRIMARY);
            paymentMethodCombo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            checkoutNameField.addActionListener(e -> checkoutPhoneField.requestFocusInWindow());
            checkoutPhoneField.addActionListener(e -> checkoutAddressField.requestFocusInWindow());
            checkoutAddressField.addActionListener(e -> paymentMethodCombo.requestFocusInWindow());

            checkoutBody.add(createFieldCaption("Họ tên người nhận:"));
            checkoutBody.add(createFieldCaption("Số điện thoại:"), "wrap");
            checkoutBody.add(checkoutNameField, "h 29!, wmin 0, growx");
            checkoutBody.add(checkoutPhoneField, "h 29!, wmin 0, growx, wrap");

            checkoutBody.add(createFieldCaption("Địa chỉ nhận hàng:"), "span 2, wrap");
            checkoutBody.add(checkoutAddressField, "span 2, h 29!, wmin 0, growx, wrap");

            checkoutBody.add(createFieldCaption("Phương thức thanh toán:"), "span 2, wrap");
            checkoutBody.add(paymentMethodCombo, "span 2, h 29!, wmin 0, growx, gapbottom 2, wrap");

            JPanel summaryBox = new JPanel(new MigLayout("fillx, insets 8 12 8 12, gapy 2", "[grow][pref!,right]", ""));
            summaryBox.setBackground(UiColors.SUBTLE_INSET);
            summaryBox.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

            cartSummaryCountLabel = new JLabel("0 đôi", SwingConstants.RIGHT);
            cartSummaryCountLabel.setFont(UiFonts.semiBold(12.5f));
            cartSummaryCountLabel.setForeground(UiColors.TEXT_PRIMARY);

            cartSubtotalLabel = new JLabel("0 VNĐ", SwingConstants.RIGHT);
            cartSubtotalLabel.setFont(UiFonts.semiBold(12.5f));
            cartSubtotalLabel.setForeground(UiColors.TEXT_PRIMARY);

            JLabel shippingValue = new JLabel("Miễn phí • 0 VNĐ", SwingConstants.RIGHT);
            shippingValue.setFont(UiFonts.semiBold(12.5f));
            shippingValue.setForeground(UiColors.PRIMARY);

            JLabel totalCaption = new JLabel("Khách phải trả:");
            totalCaption.setFont(UiFonts.semiBold(13.5f));
            totalCaption.setForeground(UiColors.TEXT_PRIMARY);

            cartTotalPaymentLabel = new JLabel("0 VNĐ", SwingConstants.RIGHT);
            cartTotalPaymentLabel.setFont(UiFonts.bold(15.5f));
            cartTotalPaymentLabel.setForeground(UiColors.PRIMARY);

            cartPromoLabel = createDiscountValueLabel();
            cartPromoNoteLabel = new JLabel(" ");
            cartPromoNoteLabel.setFont(UiFonts.italic(11.5f));
            cartPromoNoteLabel.setForeground(UiColors.TEXT_MUTED);
            cartTierCaptionLabel = createFieldCaption("Giảm theo hạng:");
            cartTierLabel = createDiscountValueLabel();
            cartPointsLabel = createDiscountValueLabel();

            usePointsCheckBox = new JCheckBox("Dùng điểm tích lũy");
            usePointsCheckBox.setOpaque(false);
            usePointsCheckBox.setFont(UiFonts.medium(12.5f));
            usePointsCheckBox.setForeground(UiColors.TEXT_PRIMARY);
            usePointsCheckBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            usePointsCheckBox.setEnabled(false);
            usePointsCheckBox.addActionListener(e -> refreshCartView());

            cartEarnLabel = new JLabel("+0 điểm", SwingConstants.RIGHT);
            cartEarnLabel.setFont(UiFonts.semiBold(12.5f));
            cartEarnLabel.setForeground(UiColors.PRIMARY);

            summaryBox.add(createFieldCaption("Tổng số lượng:"));
            summaryBox.add(cartSummaryCountLabel, "wmin pref, wrap");
            summaryBox.add(createFieldCaption("Tổng tiền hàng:"));
            summaryBox.add(cartSubtotalLabel, "wmin pref, wrap");
            summaryBox.add(createFieldCaption("Khuyến mãi:"));
            summaryBox.add(cartPromoLabel, "wmin pref, wrap");
            summaryBox.add(cartPromoNoteLabel, "span 2, wmin 0, growx, hidemode 3, gaptop 0, wrap");
            summaryBox.add(cartTierCaptionLabel);
            summaryBox.add(cartTierLabel, "wmin pref, wrap");
            summaryBox.add(usePointsCheckBox, "wmin 0");
            summaryBox.add(cartPointsLabel, "wmin pref, wrap");
            summaryBox.add(createFieldCaption("Phí vận chuyển:"));
            summaryBox.add(shippingValue, "wmin pref, wrap");

            JSeparator sumDivider = new JSeparator();
            sumDivider.setForeground(UiColors.BORDER);
            summaryBox.add(sumDivider, "span 2, growx, gaptop 2, gapbottom 2, wrap");

            summaryBox.add(totalCaption);
            summaryBox.add(cartTotalPaymentLabel, "wmin pref, wrap");
            summaryBox.add(createFieldCaption("Điểm sẽ tích:"));
            summaryBox.add(cartEarnLabel, "wmin pref");
            checkoutBody.add(summaryBox, "span 2, growx, wmin 0");

            JScrollPane checkoutScroll = new JScrollPane(
                    checkoutBody,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
            );
            checkoutScroll.setBorder(BorderFactory.createEmptyBorder());
            checkoutScroll.getViewport().setBackground(UiColors.CARD_BG);
            checkoutBody.setPreferredSize(null);
            checkoutScroll.getVerticalScrollBar().setUnitIncrement(18);
            rightCheckoutCard.getBodyPanel().add(checkoutScroll, BorderLayout.CENTER);

            JPanel stickyCheckoutFooter = new JPanel(new BorderLayout());
            stickyCheckoutFooter.setBackground(UiColors.CARD_BG);
            stickyCheckoutFooter.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, UiColors.BORDER),
                    BorderFactory.createEmptyBorder(10, 14, 12, 14)
            ));
            checkoutSubmitBtn = new JButton("Xác nhận đặt mua hàng");
            ActionToolbar.stylePrimaryButton(checkoutSubmitBtn);
            checkoutSubmitBtn.setFont(UiFonts.semiBold(14f));
            checkoutSubmitBtn.setPreferredSize(new Dimension(100, 40));
            checkoutSubmitBtn.addActionListener(e -> placeCustomerOrder());
            stickyCheckoutFooter.add(checkoutSubmitBtn, BorderLayout.CENTER);
            rightCheckoutCard.getBodyPanel().add(stickyCheckoutFooter, BorderLayout.SOUTH);

            cartPanel.add(leftCartCard, "grow, wmin 0");
            cartPanel.add(rightCheckoutCard, "grow, wmin 0");
            return cartPanel;
        }

        private void configureColumnWidth(TableColumn column, int minWidth, int preferredWidth, int maxWidth) {
            column.setMinWidth(minWidth);
            column.setPreferredWidth(preferredWidth);
            if (maxWidth > 0) {
                column.setMaxWidth(maxWidth);
            }
        }

        private void confirmClearCart() {
            if (cartItems.isEmpty()) {
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Bạn có chắc chắn muốn xóa toàn bộ sản phẩm khỏi giỏ hàng?",
                    "Xác nhận làm trống giỏ",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );
            if (confirm == JOptionPane.YES_OPTION) {
                cartItems.clear();
                refreshCartView();
                updateHeaderNavigationState();
            }
        }

        private void adjustSelectedCartQuantity(int delta) {
            int row = cartTable.getSelectedRow();
            if (row < 0 || row >= cartItems.size()) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn một sản phẩm trong giỏ hàng.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            InvoiceItem item = cartItems.get(row);
            int nextQty = Math.addExact(item.getQuantity(), delta);
            if (nextQty <= 0) {
                cartItems.remove(row);
                refreshCartView();
                updateHeaderNavigationState();
                return;
            }
            Product product = ProductDao.findById(item.getProductId());
            if (product != null && nextQty > product.getStockQuantity()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Sản phẩm " + item.getProductName() + " chỉ còn " + product.getStockQuantity() + " đôi trong kho.",
                        "Không đủ tồn kho",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }
            item.setQuantity(nextQty);
            item.setSubtotal(Math.multiplyExact(item.getUnitPrice(), nextQty));
            refreshCartView();
            if (row < cartTable.getRowCount()) {
                cartTable.setRowSelectionInterval(row, row);
            }
            updateHeaderNavigationState();
        }

        private void removeSelectedCartItem() {
            int row = cartTable.getSelectedRow();
            if (row < 0 || row >= cartItems.size()) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng sản phẩm cần xóa.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            cartItems.remove(row);
            refreshCartView();
            updateHeaderNavigationState();
        }

        private void refreshCartView() {
            cartTableModel.setRowCount(0);
            int totalQty = 0;
            long totalAmount = 0L;
            for (InvoiceItem item : cartItems) {
                totalQty = Math.addExact(totalQty, item.getQuantity());
                long lineTotal = Math.multiplyExact(item.getUnitPrice(), item.getQuantity());
                item.setSubtotal(lineTotal);
                totalAmount = Math.addExact(totalAmount, lineTotal);
                cartTableModel.addRow(new Object[]{
                        item.getProductCode(),
                        item.getProductName(),
                        "Cỡ " + item.getSize() + " • " + item.getColor(),
                        FormatUtils.formatCurrency(item.getUnitPrice()),
                        item.getQuantity(),
                        FormatUtils.formatCurrency(lineTotal)
                });
            }
            cartSummaryCountLabel.setText(totalQty + " đôi");
            cartSubtotalLabel.setText(FormatUtils.formatCurrency(totalAmount));
            updateCheckoutBreakdown();
            if (cartBodyCardLayout != null && cartBodyCardContainer != null) {
                cartBodyCardLayout.show(cartBodyCardContainer, cartItems.isEmpty() ? CART_CARD_EMPTY : CART_CARD_TABLE);
            }
            updateCartActionButtonsState();
            updateCartBadge();
        }

        private JLabel createDiscountValueLabel() {
            JLabel label = new JLabel("0 VNĐ", SwingConstants.RIGHT);
            label.setFont(UiFonts.semiBold(12.5f));
            label.setForeground(UiColors.TEXT_PRIMARY);
            return label;
        }

        private static String formatDiscount(long amount) {
            return amount > 0 ? "- " + FormatUtils.formatCurrency(amount) : FormatUtils.formatCurrency(0L);
        }

        /** Recomputes the bill with DiscountService (same engine the server uses when the order is placed). */
        private void updateCheckoutBreakdown() {
            DiscountService.DiscountBreakdown quote;
            try {
                quote = computeQuote();
            } catch (RuntimeException exception) {
                quote = null;
            }
            lastQuote = quote;

            int availablePoints = currentCustomer != null ? currentCustomer.getLoyaltyPoints() : 0;
            usePointsCheckBox.setEnabled(availablePoints > 0 && !cartItems.isEmpty());
            if (availablePoints <= 0 && usePointsCheckBox.isSelected()) {
                usePointsCheckBox.setSelected(false);
            }
            usePointsCheckBox.setText("Dùng điểm tích lũy (" + FormatUtils.formatNumber(availablePoints) + " điểm)");
            usePointsCheckBox.setToolTipText(availablePoints > 0
                    ? "1 điểm = " + FormatUtils.formatCurrency(DiscountService.POINT_VALUE_VND) + " • tối đa bằng số tiền còn lại"
                    : "Bạn chưa có điểm tích lũy");

            if (quote == null) {
                cartPromoLabel.setText(formatDiscount(0L));
                cartPromoNoteLabel.setVisible(false);
                cartTierLabel.setText(formatDiscount(0L));
                cartPointsLabel.setText(formatDiscount(0L));
                cartTotalPaymentLabel.setText(cartSubtotalLabel.getText());
                cartEarnLabel.setText("+0 điểm");
                return;
            }

            cartPromoLabel.setText(formatDiscount(quote.promoDiscount()));
            cartPromoLabel.setForeground(quote.promoDiscount() > 0 ? UiColors.STATUS_URGENT : UiColors.TEXT_PRIMARY);
            String note = quote.promotionNote() == null ? "" : quote.promotionNote().trim();
            cartPromoNoteLabel.setText(note.isEmpty() ? " " : note);
            cartPromoNoteLabel.setToolTipText(note.isEmpty() ? null : note);
            cartPromoNoteLabel.setVisible(!note.isEmpty());

            LoyaltyTier tier = quote.tier();
            cartTierCaptionLabel.setText(tier != null
                    ? "Giảm theo hạng (" + tier.getLabel() + " " + tier.getDiscountPercent() + "%):"
                    : "Giảm theo hạng:");
            cartTierLabel.setText(formatDiscount(quote.tierDiscount()));
            cartTierLabel.setForeground(quote.tierDiscount() > 0 ? UiColors.STATUS_URGENT : UiColors.TEXT_PRIMARY);

            cartPointsLabel.setText(quote.pointsUsed() > 0
                    ? formatDiscount(quote.pointsDiscount()) + " (" + FormatUtils.formatNumber(quote.pointsUsed()) + " điểm)"
                    : formatDiscount(0L));
            cartPointsLabel.setForeground(quote.pointsDiscount() > 0 ? UiColors.STATUS_URGENT : UiColors.TEXT_PRIMARY);

            cartTotalPaymentLabel.setText(FormatUtils.formatCurrency(quote.payable()));
            cartEarnLabel.setText("+" + FormatUtils.formatNumber(quote.pointsEarned()) + " điểm");
        }

        private void updateCartActionButtonsState() {
            boolean hasItems = !cartItems.isEmpty();
            boolean hasSelection = cartTable != null && cartTable.getSelectedRow() >= 0 && cartTable.getSelectedRow() < cartItems.size();
            if (cartPlusBtn != null) {
                cartPlusBtn.setEnabled(hasSelection);
            }
            if (cartMinusBtn != null) {
                cartMinusBtn.setEnabled(hasSelection);
            }
            if (cartRemoveBtn != null) {
                cartRemoveBtn.setEnabled(hasSelection);
            }
            if (cartClearBtn != null) {
                cartClearBtn.setEnabled(hasItems);
            }
            if (checkoutSubmitBtn != null) {
                checkoutSubmitBtn.setEnabled(hasItems);
            }
        }

        private void showPreviewReadOnlyNotice() {
            JOptionPane.showMessageDialog(
                    this,
                    "Đang ở chế độ xem trước cửa hàng. Vui lòng đăng nhập tài khoản khách hàng để đặt đơn hoặc cập nhật hồ sơ.",
                    "Chế độ xem trước",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }

        private void placeCustomerOrder() {
            if (previewMode) {
                showPreviewReadOnlyNotice();
                return;
            }
            if (cartItems.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Giỏ hàng đang trống. Vui lòng chọn giày trước khi đặt hàng.", "Giỏ hàng trống", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String receiverName = checkoutNameField.getText().trim();
            String receiverPhone = checkoutPhoneField.getText().trim();
            String receiverAddress = checkoutAddressField.getText().trim();
            if (receiverName.isEmpty() || receiverPhone.isEmpty() || receiverAddress.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ Họ tên, Số điện thoại và Địa chỉ nhận hàng.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Integer customerId = SessionManager.getCurrentCustomerId();
            if (customerId == null || customerId <= 0) {
                JOptionPane.showMessageDialog(this, "Phiên đăng nhập không gắn với tài khoản khách hàng hợp lệ.", "Lỗi phiên", JOptionPane.ERROR_MESSAGE);
                return;
            }

            for (InvoiceItem item : cartItems) {
                item.setSubtotal(Math.multiplyExact(item.getUnitPrice(), item.getQuantity()));
            }

            try {
                currentCustomer = CustomerDao.findById(customerId);
                reloadActivePromotions();
                DiscountService.DiscountBreakdown quote = computeQuote();
                lastQuote = quote;

                Customer existingProfile = currentCustomer;
                Invoice order = new Invoice(
                        0,
                        null,
                        customerId,
                        receiverName,
                        1,
                        "Hệ thống Đặt hàng Trực tuyến",
                        null,
                        quote.payable(),
                        quote.payable(),
                        0L
                );
                order.setSubtotalAmount(quote.subtotal());
                List<InvoiceItem> orderItems = new ArrayList<>(cartItems);
                // The server recomputes promotions/tier/points, allocates invoiceCode inside the transaction, and fills `order`.
                InvoiceDao.createInvoice(order, orderItems, 0L, quote.pointsUsed());
                if (existingProfile != null
                        && (existingProfile.getPhone() == null || existingProfile.getPhone().isBlank()
                        || existingProfile.getAddress() == null || existingProfile.getAddress().isBlank())) {
                    CustomerDao.updateOwnProfile(
                            customerId,
                            existingProfile.getFullName(),
                            existingProfile.getPhone() == null || existingProfile.getPhone().isBlank() ? receiverPhone : existingProfile.getPhone(),
                            existingProfile.getAddress() == null || existingProfile.getAddress().isBlank() ? receiverAddress : existingProfile.getAddress()
                    );
                }
                usePointsCheckBox.setSelected(false);

                String paymentMethod = paymentMethodCombo.getSelectedItem() != null
                        ? paymentMethodCombo.getSelectedItem().toString()
                        : PAYMENT_METHODS[0];
                showOrderConfirmationDialog(order, orderItems, receiverName, receiverPhone, receiverAddress, paymentMethod);

                cartItems.clear();
                checkoutFieldsPrefilled = false;
                refreshCartView();
                loadCategoriesAndProducts();
                loadCustomerProfileData(true);
                refreshOrdersView();
                showView(VIEW_ORDERS);
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(this, "Không thể hoàn tất đặt hàng: " + exception.getMessage(), "Lỗi đặt hàng", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void showOrderConfirmationDialog(Invoice order, List<InvoiceItem> items,
                                                 String receiverName, String phone, String address, String paymentMethod) {
            Window owner = SwingUtilities.getWindowAncestor(this);
            JDialog dialog = new JDialog(owner, "Đặt hàng thành công - " + order.getInvoiceCode(), JDialog.ModalityType.APPLICATION_MODAL);
            dialog.setLayout(new BorderLayout());
            dialog.setResizable(false);

            TealHeaderPanel box = new TealHeaderPanel(
                    "Phiếu xác nhận đơn đặt hàng",
                    new MigLayout("fillx, insets 0, gapy 10", "[fill,grow]", "")
            );
            box.setBodyPadding(14, 18, 14, 18);

            JPanel banner = new JPanel(new BorderLayout(12, 0));
            banner.setBackground(UiColors.PRIMARY_LIGHT);
            banner.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiColors.PRIMARY_BORDER, 1),
                    BorderFactory.createEmptyBorder(10, 14, 10, 14)
            ));
            JLabel checkIcon = new JLabel(VectorIcons.checkCircleIcon(28, UiColors.PRIMARY));
            JPanel bannerText = new JPanel(new MigLayout("insets 0, gapy 2", "[fill,grow]", ""));
            bannerText.setOpaque(false);
            JLabel okTitle = new JLabel("Đặt hàng thành công • Mã đơn " + order.getInvoiceCode());
            okTitle.setFont(UiFonts.bold(14.5f));
            okTitle.setForeground(UiColors.PRIMARY_DARK);
            JLabel okSub = new JLabel("Thời gian ghi nhận: " + (order.getCreatedAt() != null ? order.getCreatedAt() : "Vừa xong"));
            okSub.setFont(UiFonts.regular(12.5f));
            okSub.setForeground(UiColors.TEXT_MUTED);
            bannerText.add(okTitle, "wrap");
            bannerText.add(okSub);
            banner.add(checkIcon, BorderLayout.WEST);
            banner.add(bannerText, BorderLayout.CENTER);
            box.getBodyPanel().add(banner, "growx, wrap");

            JPanel infoGrid = new JPanel(new MigLayout("fillx, insets 10 12 10 12, gapy 5", "[116!][fill,grow]", ""));
            infoGrid.setBackground(UiColors.SUBTLE_INSET);
            infoGrid.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
            addDetailLine(infoGrid, "Người nhận:", receiverName);
            addDetailLine(infoGrid, "Số điện thoại:", phone);
            addDetailLine(infoGrid, "Địa chỉ nhận:", address);
            addDetailLine(infoGrid, "Thanh toán:", paymentMethod);
            box.getBodyPanel().add(infoGrid, "growx, wrap");

            String[] cols = {"Sản phẩm", "Cỡ & Màu", "SL", "Thành tiền"};
            DefaultTableModel receiptModel = new DefaultTableModel(cols, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            for (InvoiceItem item : items) {
                receiptModel.addRow(new Object[]{
                        item.getProductName(),
                        "Cỡ " + item.getSize() + " • " + item.getColor(),
                        item.getQuantity(),
                        FormatUtils.formatCurrency(item.getSubtotal())
                });
            }
            JTable receiptTable = TealHeaderPanel.createTable(receiptModel);
            receiptTable.setRowSelectionAllowed(false);
            receiptTable.setFocusable(false);
            receiptTable.setRowHeight(34);
            configureColumnWidth(receiptTable.getColumnModel().getColumn(0), 180, 220, 320);
            configureColumnWidth(receiptTable.getColumnModel().getColumn(1), 115, 130, 160);
            configureColumnWidth(receiptTable.getColumnModel().getColumn(2), 42, 48, 56);
            configureColumnWidth(receiptTable.getColumnModel().getColumn(3), 112, 122, 148);
            receiptTable.getColumnModel().getColumn(0).setCellRenderer(createAlignedRenderer(SwingConstants.LEFT, false));
            receiptTable.getColumnModel().getColumn(1).setCellRenderer(createAlignedRenderer(SwingConstants.CENTER, false));
            receiptTable.getColumnModel().getColumn(2).setCellRenderer(createAlignedRenderer(SwingConstants.CENTER, false));
            receiptTable.getColumnModel().getColumn(3).setCellRenderer(createAlignedRenderer(SwingConstants.RIGHT, false));

            JScrollPane receiptScroll = new JScrollPane(receiptTable);
            receiptScroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
            receiptScroll.getViewport().setBackground(UiColors.CARD_BG);
            receiptScroll.getVerticalScrollBar().setUnitIncrement(18);
            box.getBodyPanel().add(receiptScroll, "growx, h 148!, wrap");

            JPanel totalPanel = new JPanel(new MigLayout("fillx, insets 8 12 8 12, gapy 3", "[grow][pref!,right]", ""));
            totalPanel.setBackground(UiColors.SUBTLE_INSET);
            totalPanel.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
            long orderSubtotal = order.getSubtotalAmount() > 0 ? order.getSubtotalAmount() : order.getTotalAmount();
            totalPanel.add(createFieldCaption("Tổng tiền hàng:"));
            totalPanel.add(createReceiptValue(FormatUtils.formatCurrency(orderSubtotal), false), "wrap");
            totalPanel.add(createFieldCaption("Khuyến mãi:"));
            totalPanel.add(createReceiptValue(formatDiscount(order.getPromoDiscount()), order.getPromoDiscount() > 0), "wrap");
            if (order.getPromotionNote() != null && !order.getPromotionNote().isBlank()) {
                JLabel noteLabel = new JLabel(order.getPromotionNote());
                noteLabel.setFont(UiFonts.italic(11.5f));
                noteLabel.setForeground(UiColors.TEXT_MUTED);
                noteLabel.setToolTipText(order.getPromotionNote());
                totalPanel.add(noteLabel, "span 2, wmin 0, w 10:420:420, wrap");
            }
            LoyaltyTier orderTier = currentCustomer != null ? currentCustomer.getTier() : null;
            totalPanel.add(createFieldCaption(orderTier != null && order.getTierDiscount() > 0
                    ? "Giảm theo hạng (" + orderTier.getLabel() + " " + orderTier.getDiscountPercent() + "%):"
                    : "Giảm theo hạng:"));
            totalPanel.add(createReceiptValue(formatDiscount(order.getTierDiscount()), order.getTierDiscount() > 0), "wrap");
            totalPanel.add(createFieldCaption("Đổi điểm" + (order.getPointsUsed() > 0
                    ? " (" + FormatUtils.formatNumber(order.getPointsUsed()) + " điểm):" : ":")));
            totalPanel.add(createReceiptValue(formatDiscount(order.getPointsDiscount()), order.getPointsDiscount() > 0), "wrap");
            JLabel shipVal = new JLabel("Miễn phí • 0 VNĐ", SwingConstants.RIGHT);
            shipVal.setFont(UiFonts.semiBold(12.5f));
            shipVal.setForeground(UiColors.PRIMARY);
            JLabel grandCaption = new JLabel("Khách phải trả:");
            grandCaption.setFont(UiFonts.bold(13.5f));
            grandCaption.setForeground(UiColors.TEXT_PRIMARY);
            JLabel grandVal = new JLabel(FormatUtils.formatCurrency(order.getTotalAmount()), SwingConstants.RIGHT);
            grandVal.setFont(UiFonts.bold(16f));
            grandVal.setForeground(UiColors.PRIMARY);
            totalPanel.add(createFieldCaption("Phí vận chuyển:"));
            totalPanel.add(shipVal, "wrap");
            totalPanel.add(grandCaption);
            totalPanel.add(grandVal, "wrap");
            totalPanel.add(createFieldCaption("Điểm được cộng:"));
            totalPanel.add(createReceiptValue("+" + FormatUtils.formatNumber(order.getPointsEarned()) + " điểm", false), "wrap");
            box.getBodyPanel().add(totalPanel, "growx, wrap");

            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
            footer.setOpaque(false);
            JButton okBtn = new JButton("Hoàn tất");
            ActionToolbar.stylePrimaryButton(okBtn);
            okBtn.addActionListener(e -> dialog.dispose());
            footer.add(okBtn);
            box.getBodyPanel().add(footer, "growx");

            dialog.add(box, BorderLayout.CENTER);
            dialog.getRootPane().setDefaultButton(okBtn);
            dialog.getRootPane().registerKeyboardAction(
                    e -> dialog.dispose(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW
            );
            dialog.setMinimumSize(new Dimension(580, 480));
            dialog.pack();
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        }

        private JLabel createReceiptValue(String text, boolean highlight) {
            JLabel label = new JLabel(text, SwingConstants.RIGHT);
            label.setFont(UiFonts.semiBold(12.5f));
            label.setForeground(highlight ? UiColors.STATUS_URGENT : UiColors.TEXT_PRIMARY);
            return label;
        }

        private JPanel buildOrdersView() {
            JPanel ordersPanel = new JPanel(new MigLayout("fill, insets 12 16 12 16, gap 12", "[62%,fill,grow][38%,fill,grow]", "[][fill,grow]"));
            ordersPanel.setBackground(UiColors.WORKSPACE_BG);

            JPanel memberStrip = new JPanel(new MigLayout("fillx, insets 10 16 10 16, gap 12", "[pref!][fill,grow][pref!][pref!][pref!][pref!][pref!]", "[center]"));
            memberStrip.setBackground(UiColors.SUBTLE_INSET);
            memberStrip.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

            memberAvatarLabel = new JLabel(VectorIcons.userAvatarIcon(38, UiColors.PRIMARY, "KH"));
            JPanel memberTitleStack = new JPanel(new MigLayout("insets 0, gapy 2", "[fill,grow]", "[][]"));
            memberTitleStack.setOpaque(false);
            memberNameLabel = new JLabel("Nguyễn Văn An");
            memberNameLabel.setFont(UiFonts.bold(15.5f));
            memberNameLabel.setForeground(UiColors.TEXT_PRIMARY);
            memberSubtitleLabel = new JLabel("Thành viên Shoe Perks  •  Mã KH---");
            memberSubtitleLabel.setFont(UiFonts.regular(12f));
            memberSubtitleLabel.setForeground(UiColors.TEXT_MUTED);
            memberTitleStack.add(memberNameLabel, "wrap");
            memberTitleStack.add(memberSubtitleLabel);

            memberOrderCountBadge = new JLabel("Tổng đơn: 0 đơn");
            memberOrderCountBadge.setFont(UiFonts.semiBold(13f));
            memberOrderCountBadge.setForeground(UiColors.TEXT_PRIMARY);

            JLabel pipeSep = new JLabel("|");
            pipeSep.setFont(UiFonts.regular(14f));
            pipeSep.setForeground(UiColors.BUTTON_BORDER);

            memberSpentBadge = new JLabel("Tổng chi tiêu: 0 VNĐ");
            memberSpentBadge.setFont(UiFonts.semiBold(13f));
            memberSpentBadge.setForeground(UiColors.TEXT_PRIMARY);

            memberStrip.add(memberAvatarLabel);
            memberStrip.add(memberTitleStack, "growx");
            memberTierBadge = new JLabel("Hạng Đồng • 0 điểm");
            memberTierBadge.setFont(UiFonts.semiBold(13f));
            memberTierBadge.setForeground(UiColors.PRIMARY);
            JLabel pipeSep2 = new JLabel("|");
            pipeSep2.setFont(UiFonts.regular(14f));
            pipeSep2.setForeground(UiColors.BUTTON_BORDER);

            memberStrip.add(memberTierBadge);
            memberStrip.add(pipeSep2);
            memberStrip.add(memberOrderCountBadge);
            memberStrip.add(pipeSep);
            memberStrip.add(memberSpentBadge);

            JPanel leftOrdersSplit = new JPanel(new MigLayout("fill, insets 0, gapy 10", "[fill,grow]", "[52%,fill,grow][48%,fill,grow]"));
            leftOrdersSplit.setOpaque(false);

            TealHeaderPanel historyCard = new TealHeaderPanel("Lịch sử đơn hàng đã mua");
            historyCard.setBodyPadding(8, 12, 10, 12);
            ordersHeaderCountLabel = new JLabel("0 đơn hàng");
            ordersHeaderCountLabel.setForeground(UiColors.TEXT_MUTED);
            ordersHeaderCountLabel.setFont(UiFonts.regular(12.5f));
            historyCard.setHeaderRightComponent(ordersHeaderCountLabel);

            String[] orderCols = {"Mã đơn", "Ngày đặt", "Tổng thanh toán", "Trạng thái"};
            ordersTableModel = new DefaultTableModel(orderCols, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            ordersTable = new JTable(ordersTableModel) {
                @Override
                public Component prepareRenderer(javax.swing.table.TableCellRenderer renderer, int row, int column) {
                    Component comp = super.prepareRenderer(renderer, row, column);
                    if (comp instanceof JComponent jc) {
                        Object value = getValueAt(row, column);
                        String text = value != null ? value.toString().trim() : "";
                        jc.setToolTipText(text.isEmpty() ? null : text);
                    }
                    if (isRowSelected(row)) {
                        comp.setBackground(UiColors.TABLE_SELECTION_BG);
                        comp.setForeground(UiColors.TEXT_PRIMARY);
                    }
                    return comp;
                }
            };
            TealHeaderPanel.styleTable(ordersTable);
            ordersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            ordersTable.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            DefaultTableCellRenderer accentCenterRenderer = createAlignedRenderer(SwingConstants.CENTER, true);
            DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER, false);
            DefaultTableCellRenderer rightRenderer = createAlignedRenderer(SwingConstants.RIGHT, false);
            ordersTable.getColumnModel().getColumn(0).setCellRenderer(accentCenterRenderer);
            ordersTable.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
            ordersTable.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);
            ordersTable.getColumnModel().getColumn(3).setPreferredWidth(132);
            ordersTable.getColumnModel().getColumn(3).setMinWidth(124);
            ordersTable.getColumnModel().getColumn(3).setCellRenderer(new UniformBadgeCellRenderer(118, 26, value -> {
                String label = value != null && !value.toString().isBlank() ? value.toString().trim() : "Hoàn tất";
                return UniformBadgeCellRenderer.primaryDot(label);
            }));
            ordersTable.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    loadSelectedOrderItems();
                }
            });
            JScrollPane ordersScroll = new JScrollPane(ordersTable);
            ordersScroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
            ordersScroll.getViewport().setBackground(UiColors.CARD_BG);
            ordersScroll.getVerticalScrollBar().setUnitIncrement(18);
            historyCard.getBodyPanel().add(ordersScroll, BorderLayout.CENTER);

            orderDetailCard = new TealHeaderPanel("Chi tiết sản phẩm trong đơn");
            orderDetailCard.setBodyPadding(6, 12, 8, 12);

            orderItemsListPanel = new JPanel(new MigLayout("wrap 1, fillx, insets 2 4 2 4, gapy 0", "[fill,grow]", ""));
            orderItemsListPanel.setBackground(UiColors.CARD_BG);

            JScrollPane itemScroll = new JScrollPane(
                    orderItemsListPanel,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
            );
            itemScroll.setBorder(BorderFactory.createEmptyBorder());
            itemScroll.getViewport().setBackground(UiColors.CARD_BG);
            itemScroll.getVerticalScrollBar().setUnitIncrement(18);
            orderDetailCard.getBodyPanel().add(itemScroll, BorderLayout.CENTER);

            leftOrdersSplit.add(historyCard, "grow, wrap");
            leftOrdersSplit.add(orderDetailCard, "grow");

            TealHeaderPanel profileCard = new TealHeaderPanel("Hồ sơ Shoe Perks & Bảo mật");
            profileCard.setBodyPadding(0, 0, 0, 0);

            JPanel profileBody = new JPanel(new MigLayout("fillx, insets 10 14 10 14, gapy 5", "[38%,fill,grow][62%,fill,grow]", ""));
            profileBody.setBackground(UiColors.CARD_BG);

            profileCodeField = new JTextField();
            profileCodeField.setEditable(false);
            profileCodeField.setBackground(UiColors.SUBTLE_INSET);
            profileCodeField.setForeground(UiColors.TEXT_MUTED);
            profileCodeField.setFont(UiFonts.semiBold(13f));

            profileNameField = new JTextField();
            profileNameField.setFont(UiFonts.regular(13f));
            profileNameField.setForeground(UiColors.TEXT_PRIMARY);
            profilePhoneField = new JTextField();
            profilePhoneField.setFont(UiFonts.regular(13f));
            profilePhoneField.setForeground(UiColors.TEXT_PRIMARY);
            profileAddressField = new JTextField();
            profileAddressField.setFont(UiFonts.regular(13f));
            profileAddressField.setForeground(UiColors.TEXT_PRIMARY);

            profileNameField.addActionListener(e -> saveCustomerProfile());
            profilePhoneField.addActionListener(e -> saveCustomerProfile());
            profileAddressField.addActionListener(e -> saveCustomerProfile());

            profileBody.add(buildTierCard(), "span 2, growx, wmin 0, gapbottom 4, wrap");

            profileBody.add(createFieldCaption("Mã thành viên:"));
            profileBody.add(createFieldCaption("Số điện thoại:"), "wrap");
            profileBody.add(profileCodeField, "h 32!, wmin 0, growx");
            profileBody.add(profilePhoneField, "h 32!, wmin 0, growx, wrap");

            profileBody.add(createFieldCaption("Họ và tên:"), "span 2, wrap");
            profileBody.add(profileNameField, "span 2, h 32!, wmin 0, growx, wrap");

            profileBody.add(createFieldCaption("Địa chỉ nhận hàng:"), "span 2, wrap");
            profileBody.add(profileAddressField, "span 2, h 32!, wmin 0, growx, wrap");

            JButton saveProfileBtn = new JButton("Lưu thông tin cá nhân");
            ActionToolbar.stylePrimaryButton(saveProfileBtn);
            saveProfileBtn.addActionListener(e -> saveCustomerProfile());
            profileBody.add(saveProfileBtn, "span 2, h 34!, growx, gaptop 3, wrap");

            JSeparator divider = new JSeparator();
            divider.setForeground(UiColors.BORDER);
            profileBody.add(divider, "span 2, growx, gaptop 5, gapbottom 3, wrap");

            JLabel passSectionTitle = new JLabel("Đổi mật khẩu đăng nhập");
            passSectionTitle.setFont(UiFonts.bold(13f));
            passSectionTitle.setForeground(UiColors.TEXT_PRIMARY);
            profileBody.add(passSectionTitle, "span 2, wrap");

            newPasswordField = new JPasswordField();
            newPasswordField.setFont(UiFonts.regular(13f));
            newPasswordField.setForeground(UiColors.TEXT_PRIMARY);
            newPasswordField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Mật khẩu mới • Tối thiểu 6 ký tự");
            newPasswordField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, VectorIcons.lockIcon(15, UiColors.TEXT_MUTED));
            newPasswordField.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");
            newPasswordField.addActionListener(e -> confirmPasswordField.requestFocusInWindow());

            confirmPasswordField = new JPasswordField();
            confirmPasswordField.setFont(UiFonts.regular(13f));
            confirmPasswordField.setForeground(UiColors.TEXT_PRIMARY);
            confirmPasswordField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập lại mật khẩu mới");
            confirmPasswordField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, VectorIcons.lockIcon(15, UiColors.TEXT_MUTED));
            confirmPasswordField.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");
            confirmPasswordField.addActionListener(e -> updateCustomerPassword());

            profileBody.add(newPasswordField, "span 2, h 32!, wmin 0, growx, gaptop 2, wrap");
            profileBody.add(confirmPasswordField, "span 2, h 32!, wmin 0, growx, wrap");

            JButton updatePassBtn = new JButton("Cập nhật mật khẩu");
            ActionToolbar.styleSecondaryButton(updatePassBtn);
            updatePassBtn.addActionListener(e -> updateCustomerPassword());
            profileBody.add(updatePassBtn, "span 2, h 34!, growx, gaptop 3");

            JScrollPane profileScroll = new JScrollPane(
                    profileBody,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
            );
            profileScroll.setBorder(BorderFactory.createEmptyBorder());
            profileScroll.getViewport().setBackground(UiColors.CARD_BG);
            profileScroll.getVerticalScrollBar().setUnitIncrement(18);
            profileCard.getBodyPanel().add(profileScroll, BorderLayout.CENTER);

            ordersPanel.add(memberStrip, "span 2, growx, wrap");
            ordersPanel.add(leftOrdersSplit, "grow, wmin 0");
            ordersPanel.add(profileCard, "grow, wmin 0");
            return ordersPanel;
        }

        private JPanel buildTierCard() {
            JPanel tierCard = new JPanel(new MigLayout("fillx, insets 10 12 10 12, gapy 4", "[grow][pref!,right]", ""));
            tierCard.setBackground(UiColors.PRIMARY_LIGHT);
            tierCard.setBorder(BorderFactory.createLineBorder(UiColors.PRIMARY_BORDER, 1));

            profileTierLabel = new JLabel("Hạng Đồng");
            profileTierLabel.setFont(UiFonts.bold(14.5f));
            profileTierLabel.setForeground(UiColors.PRIMARY_DARK);
            profilePointsLabel = new JLabel("0 điểm", SwingConstants.RIGHT);
            profilePointsLabel.setFont(UiFonts.bold(14f));
            profilePointsLabel.setForeground(UiColors.PRIMARY);
            profileSpentLabel = new JLabel("Tổng chi tiêu: 0 VNĐ");
            profileSpentLabel.setFont(UiFonts.medium(12.5f));
            profileSpentLabel.setForeground(UiColors.TEXT_PRIMARY);
            profileTierProgress = new JProgressBar(0, 1000);
            profileTierProgress.setForeground(UiColors.PRIMARY);
            profileTierProgress.setBackground(UiColors.CARD_BG);
            profileTierProgress.setBorderPainted(false);
            profileNextTierLabel = new JLabel(" ");
            profileNextTierLabel.setFont(UiFonts.regular(12f));
            profileNextTierLabel.setForeground(UiColors.TEXT_MUTED);

            tierCard.add(profileTierLabel, "growx");
            tierCard.add(profilePointsLabel, "wrap");
            tierCard.add(profileSpentLabel, "span 2, wmin 0, wrap");
            tierCard.add(profileTierProgress, "span 2, growx, h 8!, gaptop 2, wrap");
            tierCard.add(profileNextTierLabel, "span 2, wmin 0");
            return tierCard;
        }

        private void updateTierWidgets(Customer customer) {
            if (memberTierBadge == null || profileTierLabel == null) {
                return;
            }
            if (customer == null) {
                memberTierBadge.setText(previewMode ? "Hạng thành viên: —" : "Hạng Đồng • 0 điểm");
                profileTierLabel.setText("Hạng thành viên: —");
                profilePointsLabel.setText("0 điểm");
                profileSpentLabel.setText("Tổng chi tiêu: " + FormatUtils.formatCurrency(0L));
                profileTierProgress.setValue(0);
                profileNextTierLabel.setText("Đăng nhập tài khoản khách hàng để tích điểm và lên hạng.");
                return;
            }
            LoyaltyTier tier = customer.getTier();
            LoyaltyTier next = tier.next();
            long spent = customer.getTotalSpent();
            String points = FormatUtils.formatNumber(customer.getLoyaltyPoints()) + " điểm";
            memberTierBadge.setText("Hạng " + tier.getLabel() + " • " + points);
            profileTierLabel.setText("Hạng " + tier.getLabel()
                    + (tier.getDiscountPercent() > 0 ? " • giảm " + tier.getDiscountPercent() + "%" : ""));
            profilePointsLabel.setText(points);
            profilePointsLabel.setToolTipText("Giá trị quy đổi: "
                    + FormatUtils.formatCurrency(customer.getLoyaltyPoints() * DiscountService.POINT_VALUE_VND));
            profileSpentLabel.setText("Tổng chi tiêu: " + FormatUtils.formatCurrency(spent));
            if (next == null) {
                profileTierProgress.setValue(profileTierProgress.getMaximum());
                profileNextTierLabel.setText("Bạn đang ở hạng cao nhất. Cảm ơn bạn đã đồng hành!");
            } else {
                long span = Math.max(1L, next.getMinSpent() - tier.getMinSpent());
                long progressed = Math.max(0L, Math.min(span, spent - tier.getMinSpent()));
                profileTierProgress.setValue((int) (progressed * profileTierProgress.getMaximum() / span));
                profileNextTierLabel.setText("Còn " + FormatUtils.formatCurrency(tier.amountToNext(spent))
                        + " để lên hạng " + next.getLabel() + " (giảm " + next.getDiscountPercent() + "%)");
            }
            profileNextTierLabel.setToolTipText(profileNextTierLabel.getText());
        }

        private void loadCustomerProfileData(boolean forceCheckoutSync) {
            Integer customerId = previewMode ? null : SessionManager.getCurrentCustomerId();
            Customer customer = (customerId != null && customerId > 0) ? CustomerDao.findById(customerId) : null;
            currentCustomer = customer;
            reloadActivePromotions();
            updateTierWidgets(customer);
            String displayName = customer != null ? customer.getFullName() : SessionManager.getCurrentDisplayName();
            String code = customer != null ? customer.getCustomerCode() : (previewMode ? "XEM-TRUOC" : "KH---");
            String phone = customer != null && customer.getPhone() != null ? customer.getPhone() : "";
            String address = customer != null && customer.getAddress() != null ? customer.getAddress() : "";

            String greetingPrefix = previewMode ? "Xem trước • " : "Xin chào, ";
            headerGreetingLabel.setText(greetingPrefix + displayName);
            navOrdersButton.setToolTipText(greetingPrefix + displayName);

            boolean shouldSyncCheckout = forceCheckoutSync
                    || !checkoutFieldsPrefilled
                    || (checkoutNameField.getText().isBlank() && checkoutPhoneField.getText().isBlank() && checkoutAddressField.getText().isBlank());
            if (shouldSyncCheckout) {
                checkoutNameField.setText(displayName);
                checkoutPhoneField.setText(phone);
                checkoutAddressField.setText(address);
                checkoutFieldsPrefilled = true;
            }

            profileCodeField.setText(code);
            profileNameField.setText(displayName);
            profilePhoneField.setText(phone);
            profileAddressField.setText(address);

            memberAvatarLabel.setIcon(VectorIcons.userAvatarIcon(38, UiColors.PRIMARY, extractInitials(displayName)));
            memberNameLabel.setText(displayName);
            memberSubtitleLabel.setText(previewMode
                    ? "Chế độ xem trước cửa hàng  •  Không lưu đơn thật"
                    : "Thành viên Shoe Perks hạng " + (customer != null ? customer.getTier().getLabel() : LoyaltyTier.DONG.getLabel())
                    + "  •  Mã " + code);
        }

        private void refreshOrdersView() {
            customerOrders.clear();
            Integer customerId = previewMode ? null : SessionManager.getCurrentCustomerId();
            if (customerId != null && customerId > 0) {
                customerOrders.addAll(InvoiceDao.findByCustomerId(customerId));
            }

            ordersTableModel.setRowCount(0);
            long totalSpent = 0L;
            for (Invoice invoice : customerOrders) {
                totalSpent = Math.addExact(totalSpent, invoice.getTotalAmount());
                ordersTableModel.addRow(new Object[]{
                        invoice.getInvoiceCode(),
                        invoice.getCreatedAt(),
                        FormatUtils.formatCurrency(invoice.getTotalAmount()),
                        "Hoàn tất"
                });
            }

            ordersHeaderCountLabel.setText(customerOrders.size() + " đơn hàng");
            memberOrderCountBadge.setText("Tổng đơn: " + customerOrders.size() + " đơn");
            memberSpentBadge.setText("Tổng chi tiêu: " + FormatUtils.formatCurrency(
                    currentCustomer != null ? currentCustomer.getTotalSpent() : totalSpent));

            if (!customerOrders.isEmpty()) {
                ordersTable.setRowSelectionInterval(0, 0);
                loadSelectedOrderItems();
            } else {
                orderDetailCard.setTitle("Chi tiết sản phẩm trong đơn");
                orderItemsListPanel.removeAll();
                JPanel emptyOrders = new JPanel(new MigLayout("fillx, insets 18 12 18 12, gapy 6", "[center]", ""));
                emptyOrders.setOpaque(false);
                JLabel iconLbl = new JLabel(VectorIcons.posIcon(28, UiColors.STEEL_BLUE));
                JLabel emptyLabel = new JLabel(previewMode
                        ? "Đang ở chế độ xem trước cửa hàng quản trị."
                        : "Chưa có đơn hàng nào được ghi nhận.");
                emptyLabel.setFont(UiFonts.medium(13f));
                emptyLabel.setForeground(UiColors.TEXT_MUTED);
                JButton shopNowBtn = new JButton("Khám phá cửa hàng");
                ActionToolbar.styleSecondaryButton(shopNowBtn);
                shopNowBtn.addActionListener(e -> showView(VIEW_SHOP));
                emptyOrders.add(iconLbl, "wrap");
                emptyOrders.add(emptyLabel, "wrap");
                emptyOrders.add(shopNowBtn, "h 32!, gaptop 4");
                orderItemsListPanel.add(emptyOrders, "growx");
                orderItemsListPanel.revalidate();
                orderItemsListPanel.repaint();
            }
        }

        private void loadSelectedOrderItems() {
            int row = ordersTable.getSelectedRow();
            orderItemsListPanel.removeAll();
            if (row < 0 || row >= customerOrders.size()) {
                orderDetailCard.setTitle("Chi tiết sản phẩm trong đơn");
                orderItemsListPanel.revalidate();
                orderItemsListPanel.repaint();
                return;
            }
            Invoice selected = customerOrders.get(row);
            orderDetailCard.setTitle("Chi tiết sản phẩm trong đơn " + selected.getInvoiceCode());
            List<InvoiceItem> items = InvoiceDao.findItemsByInvoiceId(selected.getId());
            for (int i = 0; i < items.size(); i++) {
                orderItemsListPanel.add(buildOrderDetailItemRow(items.get(i), i < items.size() - 1), "growx");
            }
            if (selected.getTotalDiscount() > 0 || selected.getPointsEarned() > 0) {
                long gross = selected.getSubtotalAmount() > 0 ? selected.getSubtotalAmount() : selected.getTotalAmount();
                StringBuilder summary = new StringBuilder("Tổng tiền hàng ").append(FormatUtils.formatCurrency(gross));
                if (selected.getTotalDiscount() > 0) {
                    summary.append("  •  Giảm ").append(FormatUtils.formatCurrency(selected.getTotalDiscount()));
                }
                summary.append("  •  Đã trả ").append(FormatUtils.formatCurrency(selected.getTotalAmount()));
                if (selected.getPointsUsed() > 0) {
                    summary.append("  •  Dùng ").append(FormatUtils.formatNumber(selected.getPointsUsed())).append(" điểm");
                }
                summary.append("  •  +").append(FormatUtils.formatNumber(selected.getPointsEarned())).append(" điểm");
                JLabel summaryLabel = new JLabel(summary.toString());
                summaryLabel.setFont(UiFonts.semiBold(12.5f));
                summaryLabel.setForeground(UiColors.PRIMARY_DARK);
                summaryLabel.setToolTipText(selected.getPromotionNote() == null || selected.getPromotionNote().isBlank()
                        ? summary.toString() : selected.getPromotionNote());
                summaryLabel.setBorder(BorderFactory.createEmptyBorder(8, 4, 6, 4));
                orderItemsListPanel.add(summaryLabel, "growx, wmin 0");
            }
            orderItemsListPanel.revalidate();
            orderItemsListPanel.repaint();
        }

        private JPanel buildOrderDetailItemRow(InvoiceItem item, boolean showDivider) {
            JPanel row = new JPanel(new MigLayout("fillx, insets 9 4 9 4, gap 12", "[78!][fill,grow][pref!]", "[center]"));
            row.setBackground(UiColors.CARD_BG);
            if (showDivider) {
                row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER));
            }

            Product matched = findActiveProductById(item.getProductId());
            if (matched == null) {
                matched = new Product();
                matched.setProductCode(item.getProductCode());
                matched.setName(item.getProductName());
                matched.setColor(item.getColor());
            }

            JLabel thumb = new JLabel(ShoeRenderer.createProductImageIcon(matched, 74, 54), SwingConstants.CENTER);
            thumb.setOpaque(true);
            thumb.setBackground(UiColors.SUBTLE_INSET);
            thumb.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
            row.add(thumb, "w 76!, h 56!");

            JPanel infoStack = new JPanel(new MigLayout("insets 0, gapy 3", "[fill,grow]", "[][]"));
            infoStack.setOpaque(false);
            JLabel nameLabel = new JLabel(item.getProductName());
            nameLabel.setFont(UiFonts.bold(13.5f));
            nameLabel.setForeground(UiColors.TEXT_PRIMARY);
            JLabel specLabel = new JLabel(item.getProductCode() + "  •  Cỡ " + item.getSize()
                    + "  •  Màu " + item.getColor() + "  •  SL: " + item.getQuantity());
            specLabel.setFont(UiFonts.regular(12.5f));
            specLabel.setForeground(UiColors.TEXT_MUTED);
            infoStack.add(nameLabel, "growx, wrap");
            infoStack.add(specLabel, "growx");
            row.add(infoStack, "growx, wmin 0");

            JPanel priceStack = new JPanel(new MigLayout("insets 0, gapy 3", "[right]", "[][]"));
            priceStack.setOpaque(false);
            JLabel unitLabel = new JLabel(FormatUtils.formatCurrency(item.getUnitPrice()) + " × " + item.getQuantity(), SwingConstants.RIGHT);
            unitLabel.setFont(UiFonts.regular(12.5f));
            unitLabel.setForeground(UiColors.TEXT_MUTED);
            JLabel subtotalLabel = new JLabel(FormatUtils.formatCurrency(item.getSubtotal()), SwingConstants.RIGHT);
            subtotalLabel.setFont(UiFonts.bold(14f));
            subtotalLabel.setForeground(UiColors.TEXT_PRIMARY);
            priceStack.add(unitLabel, "align right, wrap");
            priceStack.add(subtotalLabel, "align right");
            row.add(priceStack, "align right");

            return row;
        }

        private void saveCustomerProfile() {
            if (previewMode) {
                showPreviewReadOnlyNotice();
                return;
            }
            Integer customerId = SessionManager.getCurrentCustomerId();
            if (customerId == null || customerId <= 0) {
                JOptionPane.showMessageDialog(this, "Không xác định được mã khách hàng hiện tại.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            String fullName = profileNameField.getText().trim();
            String phone = profilePhoneField.getText().trim();
            String address = profileAddressField.getText().trim();
            if (fullName.isEmpty() || phone.isEmpty() || address.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ Họ tên, Số điện thoại và Địa chỉ.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                CustomerDao.updateOwnProfile(customerId, fullName, phone, address);
                loadCustomerProfileData(true);
                showToast("Đã cập nhật thông tin cá nhân thành công.", false);
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(this, exception.getMessage(), "Không thể cập nhật", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void updateCustomerPassword() {
            if (previewMode) {
                showPreviewReadOnlyNotice();
                return;
            }
            User current = SessionManager.getCurrentUser();
            if (current == null || current.getId() <= 0) {
                JOptionPane.showMessageDialog(this, "Phiên đăng nhập không hợp lệ.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            String newPass = new String(newPasswordField.getPassword());
            String confirmPass = new String(confirmPasswordField.getPassword());
            if (newPass.length() < 6) {
                JOptionPane.showMessageDialog(this, "Mật khẩu mới phải có ít nhất 6 ký tự.", "Mật khẩu yếu", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!newPass.equals(confirmPass)) {
                JOptionPane.showMessageDialog(this, "Mật khẩu nhập lại không khớp.", "Không khớp", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                UserDao.updatePassword(current.getId(), newPass);
                newPasswordField.setText("");
                confirmPasswordField.setText("");
                showToast("Đổi mật khẩu đăng nhập thành công.", false);
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(this, exception.getMessage(), "Lỗi đổi mật khẩu", JOptionPane.ERROR_MESSAGE);
            }
        }

        private JLabel createSectionCaption(String text) {
            JLabel label = new JLabel(text);
            label.setFont(UiFonts.semiBold(12f));
            label.setForeground(UiColors.TEXT_MUTED);
            return label;
        }

        private JLabel createFieldCaption(String text) {
            JLabel label = new JLabel(text);
            label.setFont(UiFonts.medium(12f));
            label.setForeground(UiColors.TEXT_MUTED);
            return label;
        }

        private DefaultTableCellRenderer createAlignedRenderer(int alignment, boolean leadingSelectionBar) {
            return new DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                               boolean hasFocus, int row, int column) {
                    Component comp = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                    boolean rowSelected = isSelected || (table != null && table.isRowSelected(row));
                    if (comp instanceof JLabel label) {
                        if (leadingSelectionBar && rowSelected) {
                            label.setBorder(BorderFactory.createCompoundBorder(
                                    BorderFactory.createMatteBorder(0, 3, 0, 0, UiColors.PRIMARY),
                                    BorderFactory.createEmptyBorder(0, 5, 0, 8)
                            ));
                        } else {
                            label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                        }
                        label.setHorizontalAlignment(alignment);
                    } else {
                        setHorizontalAlignment(alignment);
                    }
                    if (rowSelected) {
                        comp.setBackground(UiColors.TABLE_SELECTION_BG);
                        comp.setForeground(UiColors.TEXT_PRIMARY);
                    } else {
                        comp.setBackground(row % 2 == 0 ? UiColors.CARD_BG : UiColors.TABLE_ALT_ROW_BG);
                        comp.setForeground(UiColors.TEXT_PRIMARY);
                    }
                    return comp;
                }
            };
        }

        private String extractInitials(String fullName) {
            if (fullName == null || fullName.isBlank()) {
                return "KH";
            }
            String[] parts = fullName.trim().split("\\s+");
            if (parts.length == 1) {
                return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
            }
            String first = parts[0].substring(0, 1);
            String last = parts[parts.length - 1].substring(0, 1);
            return (first + last).toUpperCase(Locale.ROOT);
        }

        private String safeLower(String text) {
            return text != null ? text.toLowerCase(Locale.ROOT) : "";
        }
    }
}
