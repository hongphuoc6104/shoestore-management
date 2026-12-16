package com.shoestore.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.shoestore.dao.UserDao;
import com.shoestore.model.User;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.dialog.CustomerRegisterDialog;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.SessionManager;
import com.shoestore.util.ShoeRenderer;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRootPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

public class LoginFrame extends JFrame {

    public LoginFrame() {
        super("Đăng nhập - Shoe Carnival VN Retail Desktop");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 620);
        setMinimumSize(new Dimension(900, 580));
        setLocationRelativeTo(null);
        setContentPane(createLoginContent(user -> {
            SessionManager.setCurrentUser(user);
            if (SessionManager.isCustomer()) {
                CustomerStoreFrame storeFrame = new CustomerStoreFrame();
                storeFrame.setVisible(true);
            } else {
                MainFrame mainFrame = new MainFrame();
                mainFrame.setVisible(true);
            }
            dispose();
        }));
    }

    public static JPanel createLoginContent(Consumer<User> onAuthenticated) {
        JPanel root = new JPanel(new MigLayout("fill, insets 0, gap 0", "[46%,fill,grow][54%,fill,grow]", "[fill,grow]"));
        root.setBackground(UiColors.WORKSPACE_BG);
        root.add(buildLeftBrandPanel(onAuthenticated), "grow");
        root.add(buildRightFormPanel(onAuthenticated), "grow");
        return root;
    }

    private static JPanel buildLeftBrandPanel(Consumer<User> onAuthenticated) {
        JPanel panel = new JPanel(new MigLayout("fillx, insets 34 38 28 38, gapy 12", "[fill,grow]", "push[][][][][push][]")) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setPaint(new GradientPaint(0, 0, UiColors.LOGIN_NAVY_START, w, h, UiColors.PRIMARY));
                g2.fillRect(0, 0, w, h);

                RadialGradientPaint glow = new RadialGradientPaint(
                        new Point2D.Float(w * 0.50f, h * 0.42f),
                        Math.max(120f, w * 0.52f),
                        new float[]{0f, 1f},
                        new Color[]{UiColors.LOGIN_GLOW_CENTER, UiColors.LOGIN_GLOW_EDGE}
                );
                g2.setPaint(glow);
                g2.fillRect(0, 0, w, h);
                g2.dispose();
            }
        };
        panel.setOpaque(true);
        panel.setBackground(UiColors.PRIMARY);

        JPanel brandTitleRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        brandTitleRow.setOpaque(false);
        JLabel appTitle = new JLabel("SHOE CARNIVAL VN");
        appTitle.setForeground(Color.WHITE);
        appTitle.setFont(UiFonts.bold(24f));

        JLabel perksBadge = new JLabel("SHOE PERKS") {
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
        perksBadge.setOpaque(false);
        perksBadge.setForeground(Color.WHITE);
        perksBadge.setFont(UiFonts.semiBold(11f));
        perksBadge.setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));
        brandTitleRow.add(appTitle);
        brandTitleRow.add(perksBadge);
        panel.add(brandTitleRow, "align center, gapbottom 6, wrap");

        JLabel pedestalShoeLabel = new JLabel(ShoeRenderer.createPedestalHeroIcon("images/shoes/sp002.png", 360, 210));
        pedestalShoeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        pedestalShoeLabel.setOpaque(false);
        panel.add(pedestalShoeLabel, "w 360!, h 210!, align center, gaptop 6, gapbottom 6, wrap");

        JPanel featureList = new JPanel(new MigLayout("fillx, insets 0 12 0 12, gapy 9", "[fill,grow]", ""));
        featureList.setOpaque(false);
        featureList.add(createFeatureRow("Mua sắm Shoe Perks: lọc theo hãng, cỡ giày, đặt đơn trực tuyến"), "wrap");
        featureList.add(createFeatureRow("Bán hàng POS tại quầy, tính tiền thừa & trừ kho tức thời"), "wrap");
        featureList.add(createFeatureRow("Quản lý danh mục, nhập kho, khách hàng, nhân sự & nhật ký"), "wrap");
        panel.add(featureList, "growx, gaptop 6, gapbottom 8, wrap");

        JButton enterStoreButton = new JButton("Vào cửa hàng mua sắm ngay", VectorIcons.shoeIcon(16, UiColors.PRIMARY));
        enterStoreButton.setBackground(Color.WHITE);
        enterStoreButton.setForeground(UiColors.PRIMARY);
        enterStoreButton.setFont(UiFonts.bold(13.5f));
        enterStoreButton.setIconTextGap(8);
        enterStoreButton.setMargin(new Insets(10, 18, 10, 18));
        enterStoreButton.setFocusPainted(false);
        enterStoreButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        enterStoreButton.putClientProperty(
                FlatClientProperties.STYLE,
                "arc: 6; borderWidth: 0; background: #FFFFFF; foreground: #1B365D; hoverBackground: #EEF2F8"
        );
        enterStoreButton.addActionListener(e -> {
            User customer = UserDao.authenticate("khachhang", "123456");
            if (customer == null) {
                JOptionPane.showMessageDialog(
                        panel,
                        "Không tìm thấy tài khoản khách hàng mặc định khachhang.",
                        "Thông báo",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }
            if (onAuthenticated != null) {
                onAuthenticated.accept(customer);
            } else {
                SessionManager.setCurrentUser(customer);
                CustomerStoreFrame storeFrame = new CustomerStoreFrame();
                storeFrame.setVisible(true);
                Window window = SwingUtilities.getWindowAncestor(panel);
                if (window != null) {
                    window.dispose();
                }
            }
        });
        panel.add(enterStoreButton, "h 44!, growx, gapleft 12, gapright 12, gaptop 4, wrap");

        JPanel bottomSpacer = new JPanel();
        bottomSpacer.setOpaque(false);
        panel.add(bottomSpacer, "growy, pushy, wrap");

        JLabel versionLabel = new JLabel("Shoe Carnival Retail Desktop 2.0", SwingConstants.CENTER);
        versionLabel.setForeground(UiColors.ON_NAVY_MUTED);
        versionLabel.setFont(UiFonts.regular(12f));
        panel.add(versionLabel, "align center, gaptop 8");

        return panel;
    }

    private static JLabel createFeatureRow(String text) {
        JLabel label = new JLabel("•  " + text);
        label.setForeground(UiColors.ON_NAVY_LIST_TEXT);
        label.setFont(UiFonts.regular(13f));
        return label;
    }

    private static JPanel buildRightFormPanel(Consumer<User> onAuthenticated) {
        JPanel outer = new JPanel(new MigLayout("fill, insets 24 32 24 32", "[fill,grow]", "push[]push"));
        outer.setBackground(UiColors.WORKSPACE_BG);

        JPanel card = new JPanel(new MigLayout("fillx, insets 28 30 28 30, gapy 8", "[fill,grow]", ""));
        card.setBackground(UiColors.CARD_BG);
        card.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        JPanel headerRow = new JPanel(new BorderLayout(12, 0));
        headerRow.setOpaque(false);
        JLabel iconLabel = new JLabel(VectorIcons.shoeIcon(30, UiColors.PRIMARY));
        JPanel titleStack = new JPanel(new MigLayout("fillx, insets 0, gapy 3", "[fill,grow]", ""));
        titleStack.setOpaque(false);
        JLabel heading = new JLabel("Đăng nhập hệ thống");
        heading.setFont(UiFonts.bold(21f));
        heading.setForeground(UiColors.TEXT_PRIMARY);
        JLabel subHeading = new JLabel("Đăng nhập tài khoản quản lý, nhân viên hoặc Shoe Perks");
        subHeading.setFont(UiFonts.regular(12.5f));
        subHeading.setForeground(UiColors.TEXT_MUTED);
        titleStack.add(heading, "wmin 0, growx, wrap");
        titleStack.add(subHeading, "wmin 0, growx");
        headerRow.add(iconLabel, BorderLayout.WEST);
        headerRow.add(titleStack, BorderLayout.CENTER);
        card.add(headerRow, "wmin 0, growx, gapbottom 8, wrap");

        JLabel usernameLabel = new JLabel("Tên đăng nhập");
        usernameLabel.setFont(UiFonts.semiBold(13.5f));
        usernameLabel.setForeground(UiColors.TEXT_PRIMARY);

        JTextField usernameField = new JTextField("admin");
        usernameField.setFont(UiFonts.regular(14f));
        usernameField.setForeground(UiColors.TEXT_PRIMARY);
        usernameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập tên đăng nhập: admin, staff hoặc khachhang");
        usernameField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, VectorIcons.customerIcon(16, UiColors.TEXT_MUTED));

        JLabel passwordLabel = new JLabel("Mật khẩu");
        passwordLabel.setFont(UiFonts.semiBold(13.5f));
        passwordLabel.setForeground(UiColors.TEXT_PRIMARY);

        JPasswordField passwordField = new JPasswordField("123456");
        passwordField.setFont(UiFonts.regular(14f));
        passwordField.setForeground(UiColors.TEXT_PRIMARY);
        passwordField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập mật khẩu...");
        passwordField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, VectorIcons.lockIcon(16, UiColors.TEXT_MUTED));
        passwordField.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");

        JLabel feedbackLabel = new JLabel(" ");
        feedbackLabel.setFont(UiFonts.regular(12.5f));
        feedbackLabel.setForeground(UiColors.STATUS_URGENT);

        JButton loginButton = new JButton("Đăng nhập");
        ActionToolbar.stylePrimaryButton(loginButton);
        loginButton.setFont(UiFonts.semiBold(14f));

        loginButton.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && loginButton.isShowing()) {
                JRootPane rootPane = SwingUtilities.getRootPane(loginButton);
                if (rootPane != null) {
                    rootPane.setDefaultButton(loginButton);
                }
            }
        });

        Runnable submitAction = () -> {
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword());
            if (username.isBlank() || password.isBlank()) {
                feedbackLabel.setForeground(UiColors.STATUS_URGENT);
                feedbackLabel.setText("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
                return;
            }
            try {
                User authenticated = UserDao.authenticate(username, password);
                if (authenticated == null) {
                    feedbackLabel.setForeground(UiColors.STATUS_URGENT);
                    feedbackLabel.setText("Sai thông tin đăng nhập hoặc tài khoản đã bị vô hiệu hóa.");
                    JOptionPane.showMessageDialog(
                            card,
                            "Tên đăng nhập, mật khẩu không đúng hoặc tài khoản không còn hoạt động.",
                            "Đăng nhập thất bại",
                            JOptionPane.ERROR_MESSAGE
                    );
                    return;
                }
                feedbackLabel.setText(" ");
                if (onAuthenticated != null) {
                    onAuthenticated.accept(authenticated);
                }
            } catch (RuntimeException exception) {
                feedbackLabel.setForeground(UiColors.STATUS_URGENT);
                feedbackLabel.setText(exception.getMessage());
                JOptionPane.showMessageDialog(card, exception.getMessage(), "Đăng nhập thất bại", JOptionPane.ERROR_MESSAGE);
            }
        };

        loginButton.addActionListener(e -> submitAction.run());
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> submitAction.run());

        card.add(usernameLabel, "wrap");
        card.add(usernameField, "h 40!, wmin 0, growx, wrap");
        card.add(passwordLabel, "gaptop 2, wrap");
        card.add(passwordField, "h 40!, wmin 0, growx, wrap");
        card.add(feedbackLabel, "wmin 0, growx, wrap");
        card.add(loginButton, "h 42!, gaptop 2, growx, wrap");

        JSeparator separator = new JSeparator();
        separator.setForeground(UiColors.BORDER);
        card.add(separator, "gaptop 6, gapbottom 2, growx, wrap");

        JLabel demoTitle = new JLabel("Tài khoản mẫu kiểm thử phân quyền • Mật khẩu: 123456");
        demoTitle.setFont(UiFonts.regular(12.5f));
        demoTitle.setForeground(UiColors.TEXT_MUTED);
        card.add(demoTitle, "wmin 0, growx, wrap");

        JPanel quickRow = new JPanel(new MigLayout("fillx, insets 0, gap 6", "[fill,grow][fill,grow][fill,grow]", ""));
        quickRow.setOpaque(false);

        JButton adminDemoButton = createQuickDemoButton("Quản lý • admin");
        adminDemoButton.addActionListener(e -> {
            usernameField.setText("admin");
            passwordField.setText("123456");
            feedbackLabel.setForeground(UiColors.PRIMARY);
            feedbackLabel.setText("Đã chọn tài khoản Quản lý. Nhấn Enter hoặc Đăng nhập.");
            loginButton.requestFocusInWindow();
        });

        JButton staffDemoButton = createQuickDemoButton("Nhân viên • staff");
        staffDemoButton.addActionListener(e -> {
            usernameField.setText("staff");
            passwordField.setText("123456");
            feedbackLabel.setForeground(UiColors.PRIMARY);
            feedbackLabel.setText("Đã chọn tài khoản Nhân viên. Nhấn Enter hoặc Đăng nhập.");
            loginButton.requestFocusInWindow();
        });

        JButton buyerDemoButton = createQuickDemoButton("Khách mua • khachhang");
        buyerDemoButton.addActionListener(e -> {
            usernameField.setText("khachhang");
            passwordField.setText("123456");
            feedbackLabel.setForeground(UiColors.PRIMARY);
            feedbackLabel.setText("Đã chọn tài khoản Khách mua hàng. Nhấn Enter hoặc Đăng nhập.");
            loginButton.requestFocusInWindow();
        });

        quickRow.add(adminDemoButton, "h 36!, wmin pref");
        quickRow.add(staffDemoButton, "h 36!, wmin pref");
        quickRow.add(buyerDemoButton, "h 36!, wmin pref");
        card.add(quickRow, "growx, wrap");

        JButton registerButton = new JButton("Đăng ký thành viên Shoe Perks mới", VectorIcons.plusIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(registerButton);
        registerButton.setForeground(UiColors.TEXT_PRIMARY);
        registerButton.setFont(UiFonts.semiBold(13f));
        registerButton.addActionListener(e -> {
            CustomerRegisterDialog dialog = new CustomerRegisterDialog(
                    SwingUtilities.getWindowAncestor(card),
                    registeredUser -> {
                        if (onAuthenticated != null) {
                            onAuthenticated.accept(registeredUser);
                        }
                    }
            );
            dialog.setVisible(true);
        });
        card.add(registerButton, "h 38!, growx, gaptop 4");

        outer.add(card, "wmin 440, wmax 500, align center");
        return outer;
    }

    private static JButton createQuickDemoButton(String label) {
        JButton button = new JButton(label);
        ActionToolbar.styleSecondaryButton(button);
        button.setFont(UiFonts.medium(12f));
        button.setMargin(new Insets(5, 6, 5, 6));
        return button;
    }
}
