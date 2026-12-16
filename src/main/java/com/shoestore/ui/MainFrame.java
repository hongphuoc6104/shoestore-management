package com.shoestore.ui;

import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.panel.ActivityLogPanel;
import com.shoestore.ui.panel.AnalyticsPanel;
import com.shoestore.ui.panel.CategoryPanel;
import com.shoestore.ui.panel.CustomerPanel;
import com.shoestore.ui.panel.EmployeePanel;
import com.shoestore.ui.panel.InvoicePanel;
import com.shoestore.ui.panel.ProductPanel;
import com.shoestore.ui.panel.PromotionPanel;
import com.shoestore.ui.panel.StatisticsPanel;
import com.shoestore.ui.panel.StockImportPanel;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.SessionManager;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public class MainFrame extends JFrame {

    public static final String VIEW_PRODUCTS = "products";
    public static final String VIEW_CATEGORIES = "categories";
    public static final String VIEW_INVOICES = "invoices";
    public static final String VIEW_IMPORTS = "imports";
    public static final String VIEW_CUSTOMERS = "customers";
    public static final String VIEW_EMPLOYEES = "employees";
    public static final String VIEW_STATISTICS = "statistics";
    public static final String VIEW_ACTIVITY_LOGS = "activity_logs";
    public static final String VIEW_ANALYTICS = "analytics";
    public static final String VIEW_PROMOTIONS = "promotions";

    private final MainWorkspacePanel workspacePanel;

    public MainFrame() {
        super("Hệ thống Quản lý Cửa hàng Giày Dép");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1366, 820);
        setMinimumSize(new Dimension(1160, 680));
        setLocationRelativeTo(null);

        workspacePanel = new MainWorkspacePanel(() -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Bạn có chắc chắn muốn đăng xuất khỏi hệ thống?",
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
        });
        setContentPane(workspacePanel);
    }

    public void showView(String cardName) {
        workspacePanel.showView(cardName);
    }

    public static MainWorkspacePanel createWorkspacePanel(Runnable onLogout) {
        return new MainWorkspacePanel(onLogout);
    }

    public static class MainWorkspacePanel extends JPanel {

        private final CardLayout cardLayout = new CardLayout();
        private final JPanel contentContainer = new JPanel(cardLayout);
        private final Map<String, SidebarButton> menuButtons = new LinkedHashMap<>();
        private final Map<String, String> viewTitles = new LinkedHashMap<>();
        private final Map<String, Runnable> refreshHooks = new LinkedHashMap<>();

        private final ProductPanel productPanel;
        private final InvoicePanel invoicePanel;
        private final StockImportPanel stockImportPanel;
        private AnalyticsPanel analyticsPanel;
        private PromotionPanel promotionPanel;
        private final JLabel headerTitleLabel;
        private JButton headerAddProductButton;
        private String activeCard = VIEW_PRODUCTS;

        public MainWorkspacePanel(Runnable onLogout) {
            super(new BorderLayout());
            setBackground(UiColors.WORKSPACE_BG);

            productPanel = new ProductPanel();
            CategoryPanel categoryPanel = new CategoryPanel();
            invoicePanel = new InvoicePanel();
            stockImportPanel = new StockImportPanel();
            CustomerPanel customerPanel = new CustomerPanel();
            EmployeePanel employeePanel = new EmployeePanel();
            StatisticsPanel statisticsPanel = new StatisticsPanel();
            ActivityLogPanel activityLogPanel = new ActivityLogPanel();

            registerView(VIEW_PRODUCTS, "Quản lý sản phẩm giày dép", productPanel, productPanel::refreshData);
            registerView(VIEW_CATEGORIES, "Quản lý danh mục & thương hiệu", categoryPanel, categoryPanel::refreshData);
            registerView(VIEW_INVOICES, "Quản lý hóa đơn & bán hàng POS", invoicePanel, invoicePanel::refreshData);
            registerView(VIEW_IMPORTS, "Quản lý nhập hàng vào kho", stockImportPanel, stockImportPanel::refreshData);
            registerView(VIEW_CUSTOMERS, "Quản lý khách hàng", customerPanel, customerPanel::refreshData);
            registerView(VIEW_EMPLOYEES, "Quản lý nhân viên", employeePanel, employeePanel::refreshData);
            registerView(VIEW_STATISTICS, "Thống kê doanh thu & tồn kho", statisticsPanel, statisticsPanel::refreshData);
            registerView(VIEW_ACTIVITY_LOGS, "Nhật ký hoạt động & tương tác", activityLogPanel, activityLogPanel::refreshData);
            if (SessionManager.isAdmin()) {
                promotionPanel = new PromotionPanel();
                analyticsPanel = new AnalyticsPanel();
                registerView(VIEW_PROMOTIONS, "Quản lý chương trình khuyến mãi", promotionPanel, promotionPanel::refreshData);
                registerView(VIEW_ANALYTICS, "Phân tích gợi ý mua kèm & nhập hàng", analyticsPanel, analyticsPanel::refreshData);
            }

            headerTitleLabel = new JLabel(viewTitles.get(VIEW_PRODUCTS));
            headerTitleLabel.setFont(UiFonts.bold(17f));
            headerTitleLabel.setForeground(UiColors.TEXT_PRIMARY);

            JPanel sidebar = buildSidebar(onLogout);
            JPanel centerShell = new JPanel(new BorderLayout());
            centerShell.setBackground(UiColors.WORKSPACE_BG);
            centerShell.add(buildTopHeaderBar(), BorderLayout.NORTH);
            centerShell.add(contentContainer, BorderLayout.CENTER);

            add(sidebar, BorderLayout.WEST);
            add(centerShell, BorderLayout.CENTER);

            showView(VIEW_PRODUCTS);
        }

        private void registerView(String key, String title, JPanel panel, Runnable refreshHook) {
            viewTitles.put(key, title);
            refreshHooks.put(key, refreshHook);
            contentContainer.add(panel, key);
        }

        private JPanel buildTopHeaderBar() {
            JPanel bar = new JPanel(new BorderLayout(12, 0));
            bar.setBackground(UiColors.CARD_BG);
            bar.setPreferredSize(new Dimension(100, 54));
            bar.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                    BorderFactory.createEmptyBorder(0, 18, 0, 18)
            ));

            bar.add(headerTitleLabel, BorderLayout.WEST);

            String dateText = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            JLabel rightInfo = new JLabel("Shoe Carnival VN  •  " + SessionManager.getCurrentRoleDisplay() + "  •  Ngày " + dateText);
            rightInfo.setFont(UiFonts.regular(12.5f));
            rightInfo.setForeground(UiColors.TEXT_MUTED);

            JButton previewStoreButton = new JButton("Xem Cửa Hàng", VectorIcons.shoeIcon(14, UiColors.PRIMARY));
            ActionToolbar.styleSecondaryButton(previewStoreButton);
            previewStoreButton.setFont(UiFonts.semiBold(12f));
            previewStoreButton.setMargin(new Insets(6, 12, 6, 12));
            previewStoreButton.addActionListener(e -> openCustomerStorePreview());

            headerAddProductButton = new JButton("Thêm sản phẩm", VectorIcons.plusIcon(14, Color.WHITE));
            ActionToolbar.stylePrimaryButton(headerAddProductButton);
            headerAddProductButton.setFont(UiFonts.semiBold(12f));
            headerAddProductButton.setMargin(new Insets(6, 13, 6, 13));
            boolean canAddProduct = !SessionManager.isLoggedIn() || SessionManager.isAdmin();
            headerAddProductButton.setEnabled(canAddProduct);
            headerAddProductButton.setToolTipText(canAddProduct ? null : "Chỉ Quản lý mới có quyền thêm sản phẩm");
            headerAddProductButton.addActionListener(e -> productPanel.openAddDialog());

            JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 9));
            rightGroup.setOpaque(false);
            rightGroup.add(rightInfo);
            rightGroup.add(previewStoreButton);
            rightGroup.add(headerAddProductButton);
            bar.add(rightGroup, BorderLayout.EAST);

            return bar;
        }

        private void openCustomerStorePreview() {
            CustomerStoreFrame storeFrame = new CustomerStoreFrame(true, () -> {
                Runnable hook = refreshHooks.get(activeCard);
                if (hook != null) {
                    hook.run();
                }
            });
            storeFrame.setVisible(true);
        }

        private JPanel buildSidebar(Runnable onLogout) {
            JPanel sidebar = new JPanel(new MigLayout(
                    "fill, insets 16 12 14 12, gapy 5",
                    "[206!]",
                    ""
            ));
            sidebar.setBackground(UiColors.SIDEBAR_BG);
            sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UiColors.BORDER));

            JPanel brandRow = new JPanel(new BorderLayout(6, 0));
            brandRow.setOpaque(false);
            JLabel brandTitle = new JLabel("SHOE CARNIVAL");
            brandTitle.setFont(UiFonts.bold(14.5f));
            brandTitle.setForeground(UiColors.TEXT_PRIMARY);

            String roleCode = SessionManager.isStaff() ? "STAFF" : "ADMIN";
            JLabel roleTag = new JLabel(roleCode) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(UiColors.STEEL_BLUE);
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, 5, 5));
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            roleTag.setOpaque(false);
            roleTag.setForeground(UiColors.TEXT_MUTED);
            roleTag.setFont(UiFonts.bold(10.5f));
            roleTag.setBorder(BorderFactory.createEmptyBorder(2, 7, 2, 7));

            JPanel brandWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
            brandWrap.setOpaque(false);
            brandWrap.add(brandTitle);
            brandWrap.add(roleTag);
            brandRow.add(brandWrap, BorderLayout.CENTER);
            sidebar.add(brandRow, "growx, gapbottom 6, wrap");

            sidebar.add(buildUserProfileCard(), "growx, gapbottom 10, wrap");

            addMenuItem(sidebar, VIEW_PRODUCTS, "Sản phẩm giày dép", color -> VectorIcons.shoeIcon(18, color));
            addMenuItem(sidebar, VIEW_CATEGORIES, "Danh mục & Hãng", color -> VectorIcons.categoryIcon(18, color));
            addMenuItem(sidebar, VIEW_INVOICES, "Hóa đơn & Bán hàng", color -> VectorIcons.posIcon(18, color));
            addMenuItem(sidebar, VIEW_IMPORTS, "Nhập hàng vào kho", color -> VectorIcons.importIcon(18, color));
            addMenuItem(sidebar, VIEW_CUSTOMERS, "Khách hàng", color -> VectorIcons.customerIcon(18, color));
            if (viewTitles.containsKey(VIEW_PROMOTIONS)) {
                addMenuItem(sidebar, VIEW_PROMOTIONS, "Khuyến mãi", color -> VectorIcons.tagIcon(18, color));
            }
            addMenuItem(sidebar, VIEW_EMPLOYEES, "Nhân viên", color -> VectorIcons.employeeIcon(18, color));
            addMenuItem(sidebar, VIEW_STATISTICS, "Thống kê doanh thu", color -> VectorIcons.chartIcon(18, color));
            if (viewTitles.containsKey(VIEW_ANALYTICS)) {
                addMenuItem(sidebar, VIEW_ANALYTICS, "Phân tích", color -> VectorIcons.insightIcon(18, color));
            }
            addMenuItem(sidebar, VIEW_ACTIVITY_LOGS, "Nhật ký hoạt động", color -> VectorIcons.activityIcon(18, color));

            JPanel spacer = new JPanel();
            spacer.setOpaque(false);
            sidebar.add(spacer, "grow, pushy, wrap");

            JButton logoutButton = new JButton("Đăng xuất", VectorIcons.logoutIcon(16, UiColors.TEXT_PRIMARY));
            ActionToolbar.styleSecondaryButton(logoutButton);
            logoutButton.setHorizontalAlignment(SwingConstants.CENTER);
            logoutButton.setIconTextGap(8);
            logoutButton.addActionListener(e -> {
                if (onLogout != null) {
                    onLogout.run();
                }
            });
            sidebar.add(logoutButton, "growx, h 38!, wmin pref");

            return sidebar;
        }

        private JPanel buildUserProfileCard() {
            JPanel card = new JPanel(new BorderLayout(10, 0));
            card.setOpaque(false);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                    BorderFactory.createEmptyBorder(4, 2, 12, 2)
            ));

            String displayName = SessionManager.getCurrentDisplayName();
            String initials = extractInitials(displayName);
            JLabel avatarLabel = new JLabel(VectorIcons.userAvatarIcon(38, UiColors.PRIMARY, initials));
            card.add(avatarLabel, BorderLayout.WEST);

            JPanel textStack = new JPanel(new MigLayout("insets 0, gapy 2", "[fill,grow]", ""));
            textStack.setOpaque(false);
            JLabel nameLabel = new JLabel(displayName);
            nameLabel.setFont(UiFonts.semiBold(13.5f));
            nameLabel.setForeground(UiColors.TEXT_PRIMARY);
            nameLabel.setToolTipText(displayName);

            JLabel roleLabel = new JLabel(SessionManager.getCurrentRoleDisplay());
            roleLabel.setFont(UiFonts.regular(12f));
            roleLabel.setForeground(UiColors.TEXT_MUTED);

            textStack.add(nameLabel, "wrap");
            textStack.add(roleLabel);
            card.add(textStack, BorderLayout.CENTER);
            return card;
        }

        private String extractInitials(String fullName) {
            if (fullName == null || fullName.isBlank()) {
                return "NV";
            }
            String[] parts = fullName.trim().split("\\s+");
            if (parts.length == 1) {
                return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
            }
            char first = parts[parts.length - 2].charAt(0);
            char last = parts[parts.length - 1].charAt(0);
            return ("" + first + last).toUpperCase();
        }

        private void addMenuItem(JPanel sidebar, String key, String label, Function<Color, Icon> iconSupplier) {
            SidebarButton button = new SidebarButton(label, iconSupplier);
            button.addActionListener(e -> showView(key));
            menuButtons.put(key, button);
            sidebar.add(button, "growx, h 40!, wrap");
        }

        public void showView(String cardName) {
            if (cardName == null || !viewTitles.containsKey(cardName)) {
                return;
            }
            activeCard = cardName;
            cardLayout.show(contentContainer, cardName);
            headerTitleLabel.setText(viewTitles.get(cardName));

            if (headerAddProductButton != null) {
                boolean isProductView = VIEW_PRODUCTS.equals(cardName);
                boolean canEdit = !SessionManager.isLoggedIn() || SessionManager.isAdmin();
                headerAddProductButton.setVisible(isProductView);
                headerAddProductButton.setEnabled(canEdit);
            }

            for (Map.Entry<String, SidebarButton> entry : menuButtons.entrySet()) {
                entry.getValue().setActive(entry.getKey().equals(cardName));
            }

            Runnable hook = refreshHooks.get(cardName);
            if (hook != null) {
                hook.run();
            }
            revalidate();
            repaint();
        }

        public String getActiveCard() {
            return activeCard;
        }

        public boolean hasView(String cardName) {
            return viewTitles.containsKey(cardName);
        }

        public ProductPanel getProductPanel() {
            return productPanel;
        }

        public InvoicePanel getInvoicePanel() {
            return invoicePanel;
        }

        public StockImportPanel getStockImportPanel() {
            return stockImportPanel;
        }

        public AnalyticsPanel getAnalyticsPanel() {
            return analyticsPanel;
        }

        public PromotionPanel getPromotionPanel() {
            return promotionPanel;
        }
    }

    private static class SidebarButton extends JButton {

        private final Function<Color, Icon> iconSupplier;
        private boolean active;

        private SidebarButton(String text, Function<Color, Icon> iconSupplier) {
            super(text);
            this.iconSupplier = iconSupplier;
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(11);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 10));
            setActive(false);
        }

        private void setActive(boolean active) {
            this.active = active;
            setForeground(UiColors.TEXT_PRIMARY);
            setFont(active ? UiFonts.semiBold(13.5f) : UiFonts.regular(13.5f));
            setIcon(iconSupplier.apply(active ? UiColors.PRIMARY : UiColors.TEXT_MUTED));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (active) {
                g2.setColor(UiColors.CARD_BG);
                g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w - 1.0, h - 1.0, 8, 8));
                g2.setColor(UiColors.BORDER);
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1.0, h - 1.0, 8, 8));
                g2.setColor(UiColors.PRIMARY);
                g2.fill(new RoundRectangle2D.Double(0.5, 5, 3.5, h - 10, 3, 3));
            } else if (getModel().isRollover()) {
                g2.setColor(UiColors.SIDEBAR_HOVER_BG);
                g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w - 1.0, h - 1.0, 8, 8));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
