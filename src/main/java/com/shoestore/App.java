package com.shoestore;

import com.formdev.flatlaf.FlatLightLaf;
import com.shoestore.config.DatabaseConnection;
import com.shoestore.config.DatabaseInitializer;
import com.shoestore.dao.ProductDao;
import com.shoestore.dao.UserDao;
import com.shoestore.model.Product;
import com.shoestore.model.User;
import com.shoestore.ui.CustomerStoreFrame;
import com.shoestore.ui.LoginFrame;
import com.shoestore.ui.MainFrame;
import com.shoestore.ui.dialog.BarcodeDialog;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.SessionManager;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class App {

    private static final int DEFAULT_SCREENSHOT_WIDTH = 1366;
    private static final int DEFAULT_SCREENSHOT_HEIGHT = 820;

    private App() {
    }

    public static void main(String[] args) {
        boolean initDbOnly = hasFlag(args, "--init-db");
        boolean captureOnly = hasCaptureFlag(args);
        if ((initDbOnly || captureOnly) && System.getProperty("java.awt.headless") == null) {
            System.setProperty("java.awt.headless", "true");
        }
        if (initDbOnly) {
            DatabaseInitializer.initialize();
            System.out.println("[OK] Đã khởi tạo CSDL: " + DatabaseConnection.getDatabasePath().toAbsolutePath());
            return;
        }

        runOnEdt(App::setupTheme);

        try {
            DatabaseInitializer.initialize();
        } catch (RuntimeException exception) {
            System.err.println("Lỗi khởi tạo CSDL SQLite: " + exception.getMessage());
            if (!GraphicsEnvironment.isHeadless()) {
                runOnEdt(() -> JOptionPane.showMessageDialog(
                        null,
                        "Không thể khởi tạo cơ sở dữ liệu SQLite tại:\n"
                                + DatabaseConnection.getDatabasePath().toAbsolutePath()
                                + "\n\nChi tiết: " + exception.getMessage(),
                        "Lỗi khởi tạo cơ sở dữ liệu",
                        JOptionPane.ERROR_MESSAGE
                ));
            }
            System.exit(1);
            return;
        }

        if (captureOnly) {
            Path outputDir = resolveScreenshotDir(args);
            Dimension size = resolveScreenshotSize(args);
            captureScreenshots(outputDir, size.width, size.height);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }

    private static void runOnEdt(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(task);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted on Swing EDT", exception);
            } catch (InvocationTargetException exception) {
                Throwable cause = exception.getCause();
                if (cause instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw new IllegalStateException("Failed on Swing EDT", cause);
            }
        }
    }

    public static void setupTheme() {
        UiFonts.registerAll();
        FlatLightLaf.setup();
        UIManager.put("defaultFont", UiFonts.regular(13.5f));
        UIManager.put("Panel.background", UiColors.WORKSPACE_BG);
        UIManager.put("Label.foreground", UiColors.TEXT_PRIMARY);
        UIManager.put("Button.foreground", UiColors.TEXT_PRIMARY);
        UIManager.put("TextField.foreground", UiColors.TEXT_PRIMARY);
        UIManager.put("TextField.caretForeground", UiColors.PRIMARY);
        UIManager.put("PasswordField.foreground", UiColors.TEXT_PRIMARY);
        UIManager.put("PasswordField.caretForeground", UiColors.PRIMARY);
        UIManager.put("TextArea.foreground", UiColors.TEXT_PRIMARY);
        UIManager.put("TextArea.caretForeground", UiColors.PRIMARY);
        UIManager.put("ComboBox.foreground", UiColors.TEXT_PRIMARY);
        UIManager.put("CheckBox.foreground", UiColors.TEXT_PRIMARY);
        UIManager.put("Spinner.foreground", UiColors.TEXT_PRIMARY);
        UIManager.put("List.foreground", UiColors.TEXT_PRIMARY);
        UIManager.put("Table.foreground", UiColors.TEXT_PRIMARY);
        UIManager.put("OptionPane.messageForeground", UiColors.TEXT_PRIMARY);
        UIManager.put("TitledBorder.titleColor", UiColors.TEXT_PRIMARY);
        UIManager.put("Component.borderColor", UiColors.BUTTON_BORDER);
        UIManager.put("Component.focusedBorderColor", UiColors.PRIMARY);
        UIManager.put("TextComponent.selectionBackground", UiColors.TABLE_SELECTION_BG);
        UIManager.put("TextComponent.selectionForeground", UiColors.TEXT_PRIMARY);
        UIManager.put("Table.rowHeight", 40);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", UiColors.BORDER);
        UIManager.put("Table.selectionBackground", UiColors.TABLE_SELECTION_BG);
        UIManager.put("Table.selectionForeground", UiColors.TEXT_PRIMARY);
        UIManager.put("Table.selectionInactiveBackground", UiColors.TABLE_SELECTION_BG);
        UIManager.put("Table.selectionInactiveForeground", UiColors.TEXT_PRIMARY);
        UIManager.put("TableHeader.background", UiColors.TABLE_HEADER_BG);
        UIManager.put("TableHeader.foreground", UiColors.TEXT_MUTED);
        UIManager.put("Button.arc", 6);
        UIManager.put("Component.arc", 6);
        UIManager.put("TextComponent.arc", 6);
        UIManager.put("ProgressBar.arc", 6);
        UIManager.put("CheckBox.arc", 4);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("Component.accentColor", UiColors.PRIMARY);
        UIManager.put("Component.focusColor", UiColors.PRIMARY);
        UIManager.put("TabbedPane.selectedForeground", UiColors.PRIMARY_DARK);
        UIManager.put("TabbedPane.underlineColor", UiColors.PRIMARY);
        UIManager.put("OptionPane.yesButtonText", "Có");
        UIManager.put("OptionPane.noButtonText", "Không");
        UIManager.put("OptionPane.cancelButtonText", "Hủy");
        UIManager.put("OptionPane.okButtonText", "Đồng ý");
    }

    public static void captureScreenshots(Path outputDir) {
        captureScreenshots(outputDir, DEFAULT_SCREENSHOT_WIDTH, DEFAULT_SCREENSHOT_HEIGHT);
    }

    public static void captureScreenshots(Path outputDir, int width, int height) {
        try {
            Files.createDirectories(outputDir);
            Runnable captureTask = () -> {
                try {
                    JPanel loginContent = LoginFrame.createLoginContent(null);
                    renderToPng(loginContent, outputDir.resolve("01_login.png"), width, height);

                    User admin = UserDao.authenticate("admin", "123456");
                    if (admin != null) {
                        SessionManager.setCurrentUser(admin);
                    }

                    MainFrame.MainWorkspacePanel workspace = MainFrame.createWorkspacePanel(null);
                    captureWorkspaceView(workspace, MainFrame.VIEW_PRODUCTS, outputDir.resolve("02_products.png"), width, height);
                    captureWorkspaceView(workspace, MainFrame.VIEW_CATEGORIES, outputDir.resolve("03_categories.png"), width, height);

                    workspace.showView(MainFrame.VIEW_INVOICES);
                    workspace.getInvoicePanel().prepareSampleStateForScreenshot();
                    renderToPng(workspace, outputDir.resolve("04_invoices_pos.png"), width, height);

                    workspace.showView(MainFrame.VIEW_IMPORTS);
                    workspace.getStockImportPanel().prepareSampleStateForScreenshot();
                    renderToPng(workspace, outputDir.resolve("05_stock_imports.png"), width, height);
                    captureWorkspaceView(workspace, MainFrame.VIEW_CUSTOMERS, outputDir.resolve("06_customers.png"), width, height);
                    captureWorkspaceView(workspace, MainFrame.VIEW_EMPLOYEES, outputDir.resolve("07_employees.png"), width, height);
                    captureWorkspaceView(workspace, MainFrame.VIEW_STATISTICS, outputDir.resolve("08_statistics.png"), width, height);
                    captureWorkspaceView(workspace, MainFrame.VIEW_ACTIVITY_LOGS, outputDir.resolve("09_activity_logs.png"), width, height);

                    captureWorkspaceView(workspace, MainFrame.VIEW_PROMOTIONS, outputDir.resolve("13_promotions.png"), width, height);

                    workspace.showView(MainFrame.VIEW_ANALYTICS);
                    if (workspace.getAnalyticsPanel() != null) {
                        workspace.getAnalyticsPanel().showTab(0);
                    }
                    renderToPng(workspace, outputDir.resolve("14_analytics_apriori.png"), width, height);

                    if (workspace.getAnalyticsPanel() != null) {
                        workspace.getAnalyticsPanel().showTab(1);
                    }
                    renderToPng(workspace, outputDir.resolve("15_analytics_restock.png"), width, height);

                    Product sampleProduct = workspace.getProductPanel().getSelectedOrFirstProduct();
                    if (sampleProduct == null) {
                        var allProducts = ProductDao.findAll();
                        if (!allProducts.isEmpty()) {
                            sampleProduct = allProducts.get(0);
                        }
                    }
                    if (sampleProduct != null) {
                        JComponent barcodePreview = BarcodeDialog.createPreview(sampleProduct, 15, 5);
                        renderToPng(barcodePreview, outputDir.resolve("16_barcode_labels.png"), width, height);
                    }

                    SessionManager.logout();

                    User customer = UserDao.authenticate("khachhang", "123456");
                    if (customer != null) {
                        SessionManager.setCurrentUser(customer);
                    }
                    CustomerStoreFrame.CustomerWorkspacePanel buyerWorkspace = CustomerStoreFrame.createWorkspacePanel(null);
                    captureBuyerWorkspaceView(buyerWorkspace, CustomerStoreFrame.VIEW_SHOP, outputDir.resolve("10_customer_shop.png"), width, height);
                    buyerWorkspace.addSampleItemsForPreview();
                    captureBuyerWorkspaceView(buyerWorkspace, CustomerStoreFrame.VIEW_CART, outputDir.resolve("11_customer_cart_checkout.png"), width, height);
                    captureBuyerWorkspaceView(buyerWorkspace, CustomerStoreFrame.VIEW_ORDERS, outputDir.resolve("12_customer_orders_profile.png"), width, height);
                    SessionManager.logout();
                } catch (IOException exception) {
                    throw new IllegalStateException("Failed to write screenshots", exception);
                }
            };

            if (SwingUtilities.isEventDispatchThread()) {
                captureTask.run();
            } else {
                SwingUtilities.invokeAndWait(captureTask);
            }
        } catch (IOException | InterruptedException | InvocationTargetException exception) {
            throw new IllegalStateException("Failed to capture application screenshots", exception);
        }
    }

    private static void captureWorkspaceView(MainFrame.MainWorkspacePanel workspace, String viewName,
                                             Path outputFile, int width, int height) throws IOException {
        workspace.showView(viewName);
        renderToPng(workspace, outputFile, width, height);
    }

    private static void captureBuyerWorkspaceView(CustomerStoreFrame.CustomerWorkspacePanel workspace, String viewName,
                                                  Path outputFile, int width, int height) throws IOException {
        workspace.showView(viewName);
        renderToPng(workspace, outputFile, width, height);
    }

    private static void renderToPng(JComponent component, Path outputFile, int width, int height) throws IOException {
        component.setBounds(0, 0, width, height);
        component.setPreferredSize(new Dimension(width, height));
        layoutRecursively(component);
        layoutRecursively(component);

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, width, height);
        component.printAll(g2);
        g2.dispose();

        ImageIO.write(image, "png", outputFile.toFile());
    }

    private static void layoutRecursively(Container container) {
        if (container instanceof JScrollPane scrollPane
                && scrollPane.getViewport() != null
                && scrollPane.getViewport().getView() instanceof JTable table
                && table.getTableHeader() != null) {
            if (scrollPane.getColumnHeader() == null || scrollPane.getColumnHeader().getView() == null) {
                scrollPane.setColumnHeaderView(table.getTableHeader());
            }
        }
        container.invalidate();
        container.doLayout();
        if (container instanceof JScrollPane scrollPane
                && scrollPane.getViewport() != null
                && scrollPane.getHorizontalScrollBarPolicy() == javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER) {
            scrollPane.getViewport().doLayout();
            Component view = scrollPane.getViewport().getView();
            int vw = scrollPane.getViewport().getWidth();
            if (view != null && vw > 0) {
                view.setSize(vw, Math.max(scrollPane.getViewport().getHeight(), view.getPreferredSize().height));
            }
        }
        for (Component child : container.getComponents()) {
            if (child instanceof Container childContainer) {
                layoutRecursively(childContainer);
            }
        }
        container.validate();
    }

    private static boolean hasCaptureFlag(String[] args) {
        return hasFlag(args, "--capture-screenshots");
    }

    private static boolean hasFlag(String[] args, String flag) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if (flag.equalsIgnoreCase(arg)) {
                return true;
            }
        }
        return false;
    }

    private static Path resolveScreenshotDir(String[] args) {
        for (int i = 0; i < args.length - 1; i++) {
            if ("--capture-screenshots".equalsIgnoreCase(args[i]) && !args[i + 1].startsWith("--")) {
                return Paths.get(args[i + 1]);
            }
        }
        return Paths.get("docs", "screenshots");
    }

    private static Dimension resolveScreenshotSize(String[] args) {
        if (args != null) {
            for (int i = 0; i < args.length - 1; i++) {
                if ("--resolution".equalsIgnoreCase(args[i])) {
                    String[] parts = args[i + 1].toLowerCase().split("x");
                    if (parts.length == 2) {
                        try {
                            int w = Integer.parseInt(parts[0].trim());
                            int h = Integer.parseInt(parts[1].trim());
                            if (w >= 800 && h >= 600) {
                                return new Dimension(w, h);
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        return new Dimension(DEFAULT_SCREENSHOT_WIDTH, DEFAULT_SCREENSHOT_HEIGHT);
    }
}
