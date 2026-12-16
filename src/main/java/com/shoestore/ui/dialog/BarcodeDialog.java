package com.shoestore.ui.dialog;

import com.shoestore.model.Product;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.component.UiKit;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.Code128;
import com.shoestore.util.FormatUtils;
import net.miginfocom.swing.MigLayout;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;

/**
 * "In tem mã vạch": a grid of N Code128 labels (product name, bars, human-readable code, price)
 * that can be printed through {@link PrinterJob} or saved as a PNG image.
 */
public class BarcodeDialog extends JDialog {

    public static final int LABEL_WIDTH = 210;
    public static final int LABEL_HEIGHT = 118;
    private static final int GAP = 12;

    private final Product product;
    private final String code;
    private final LabelSheet sheet;
    private final JSpinner countSpinner;
    private final JSpinner columnsSpinner;

    private BarcodeDialog(Window owner, Product product, String code, int initialCount) {
        super(owner, "In tem mã vạch - " + product.getProductCode(), ModalityType.APPLICATION_MODAL);
        this.product = product;
        this.code = code;

        sheet = new LabelSheet(product, code, initialCount, 3);
        countSpinner = new JSpinner(new SpinnerNumberModel(initialCount, 1, 120, 1));
        columnsSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 6, 1));
        countSpinner.addChangeListener(e -> updateSheet());
        columnsSpinner.addChangeListener(e -> updateSheet());

        TealHeaderPanel container = new TealHeaderPanel("Tem mã vạch Code 128 - " + product.getName());
        container.setBodyPadding(10, 12, 12, 12);

        JPanel controls = new JPanel(new MigLayout("fillx, insets 0 0 8 0, gap 8", "[][70!]14[][60!][grow][][][]", "[center]"));
        controls.setOpaque(false);
        controls.add(UiKit.caption("Số tem:"));
        controls.add(countSpinner, "h 32!");
        controls.add(UiKit.caption("Số cột:"));
        controls.add(columnsSpinner, "h 32!");
        controls.add(UiKit.caption("Mã: " + code + "  •  Giá: " + FormatUtils.formatCurrency(product.getSellingPrice())), "growx, gapleft 12");

        JButton saveButton = new JButton("Lưu PNG", VectorIcons.imageIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(saveButton);
        saveButton.addActionListener(e -> savePng());
        JButton printButton = new JButton("In tem", VectorIcons.printIcon(15, Color.WHITE));
        ActionToolbar.stylePrimaryButton(printButton);
        printButton.addActionListener(e -> print());
        JButton closeButton = new JButton("Đóng");
        ActionToolbar.styleSecondaryButton(closeButton);
        closeButton.addActionListener(e -> dispose());
        controls.add(saveButton, "h 32!");
        controls.add(printButton, "h 32!");
        controls.add(closeButton, "h 32!");

        JScrollPane scroll = new JScrollPane(sheet);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        scroll.getViewport().setBackground(UiColors.SUBTLE_INSET);
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        container.getBodyPanel().add(controls, BorderLayout.NORTH);
        container.getBodyPanel().add(scroll, BorderLayout.CENTER);
        setContentPane(container);
        setSize(800, 600);
        setLocationRelativeTo(owner);
    }

    /** Opens the dialog, or shows an error if the product code cannot be encoded in Code 128 (non-ASCII). */
    public static void open(Component parent, Product product) {
        if (product == null) {
            JOptionPane.showMessageDialog(parent, "Vui lòng chọn một sản phẩm để in tem mã vạch.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String code = codeOf(product);
        if (code.isEmpty() || !Code128.isEncodable(code)) {
            JOptionPane.showMessageDialog(parent,
                    "Mã \"" + code + "\" chứa ký tự không hỗ trợ. Code 128 chỉ mã hóa ký tự ASCII (32–126), không dấu tiếng Việt.",
                    "Không thể tạo mã vạch", JOptionPane.ERROR_MESSAGE);
            return;
        }
        Window owner = parent instanceof Window w ? w : javax.swing.SwingUtilities.getWindowAncestor(parent);
        new BarcodeDialog(owner, product, code, 12).setVisible(true);
    }

    /** Text encoded into the label: the product barcode, or the product code when no barcode is set. */
    public static String codeOf(Product product) {
        String barcode = product.getBarcode();
        if (barcode != null && !barcode.isBlank()) {
            return barcode.trim();
        }
        return product.getProductCode() != null ? product.getProductCode().trim() : "";
    }

    /** Preview component used by the headless screenshot mode. */
    public static JComponent createPreview(Product product, int count, int columns) {
        String code = codeOf(product);
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(UiColors.WORKSPACE_BG);
        outer.setBorder(BorderFactory.createEmptyBorder(16, 18, 18, 18));

        TealHeaderPanel container = new TealHeaderPanel(
                "In tem mã vạch Code 128 - " + product.getName() + "  (" + product.getProductCode() + " • " + code + ")");
        container.setBodyPadding(12, 16, 16, 16);

        JPanel infoBar = new JPanel(new MigLayout("fillx, insets 0 0 10 0, gap 10", "[][grow][][][]", "[center]"));
        infoBar.setOpaque(false);
        infoBar.add(UiKit.notice("Chuẩn Code 128B (ASCII 32–126)  •  Số lượng tem: " + count
                + " (" + columns + " cột)  •  Giá bán: " + FormatUtils.formatCurrency(product.getSellingPrice())), "growx");
        JButton saveBtn = new JButton("Lưu PNG", VectorIcons.imageIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(saveBtn);
        JButton printBtn = new JButton("In tem", VectorIcons.printIcon(15, Color.WHITE));
        ActionToolbar.stylePrimaryButton(printBtn);
        infoBar.add(saveBtn, "h 34!");
        infoBar.add(printBtn, "h 34!");

        LabelSheet labelSheet = new LabelSheet(product, code, count, columns);
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 18));
        holder.setBackground(UiColors.SUBTLE_INSET);
        holder.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        holder.add(labelSheet);

        container.getBodyPanel().add(infoBar, BorderLayout.NORTH);
        container.getBodyPanel().add(holder, BorderLayout.CENTER);
        outer.add(container, BorderLayout.CENTER);
        return outer;
    }

    private void updateSheet() {
        sheet.setLayoutParams(((Number) countSpinner.getValue()).intValue(), ((Number) columnsSpinner.getValue()).intValue());
    }

    private void savePng() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Lưu tem mã vạch (PNG)");
        chooser.setFileFilter(new FileNameExtensionFilter("Ảnh PNG (*.png)", "png"));
        chooser.setSelectedFile(new File("tem_" + product.getProductCode() + ".png"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".png")) {
            file = new File(file.getParentFile(), file.getName() + ".png");
        }
        try {
            ImageIO.write(sheet.renderImage(2), "png", file);
            JOptionPane.showMessageDialog(this, "Đã lưu tem mã vạch: " + file.getAbsolutePath(), "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(this, "Không thể lưu PNG: " + exception.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void print() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Tem ma vach " + product.getProductCode());
        int count = ((Number) countSpinner.getValue()).intValue();
        job.setPrintable(new LabelPrintable(product, code, count));
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException exception) {
                JOptionPane.showMessageDialog(this, "Không thể in: " + exception.getMessage(), "Lỗi in ấn", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /** Paints one label inside the rectangle (x, y, w, h) in the current Graphics units. */
    static void paintLabel(Graphics2D g2, Product product, String code, BufferedImage bars, double x, double y, double w, double h) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fill(new java.awt.geom.Rectangle2D.Double(x, y, w, h));
        g2.setColor(UiColors.BUTTON_BORDER);
        g2.draw(new java.awt.geom.Rectangle2D.Double(x, y, w, h));

        double pad = h * 0.06;
        Font nameFont = UiFonts.semiBold((float) (h * 0.105));
        g2.setFont(nameFont);
        g2.setColor(UiColors.TEXT_PRIMARY);
        FontMetrics fm = g2.getFontMetrics();
        String name = fit(product.getName() + " - cỡ " + product.getSize(), fm, (int) (w - 2 * pad));
        g2.drawString(name, (float) (x + (w - fm.stringWidth(name)) / 2), (float) (y + pad + fm.getAscent()));

        double barsTop = y + pad + fm.getHeight() + h * 0.02;
        double barsHeight = h * 0.44;
        double barsWidth = w - 2 * pad;
        double scale = Math.min(barsWidth / bars.getWidth(), barsHeight / bars.getHeight());
        double drawW = bars.getWidth() * scale;
        Object oldInterp = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(bars, (int) Math.round(x + (w - drawW) / 2), (int) Math.round(barsTop),
                (int) Math.round(drawW), (int) Math.round(barsHeight), null);
        if (oldInterp != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
        }

        Font codeFont = UiFonts.mono((float) (h * 0.095));
        g2.setFont(codeFont);
        g2.setColor(UiColors.TEXT_PRIMARY);
        fm = g2.getFontMetrics();
        double codeBaseline = barsTop + barsHeight + fm.getAscent() + h * 0.01;
        g2.drawString(code, (float) (x + (w - fm.stringWidth(code)) / 2), (float) codeBaseline);

        Font priceFont = UiFonts.bold((float) (h * 0.12));
        g2.setFont(priceFont);
        g2.setColor(UiColors.PRIMARY);
        fm = g2.getFontMetrics();
        String price = FormatUtils.formatCurrency(product.getSellingPrice());
        g2.drawString(price, (float) (x + (w - fm.stringWidth(price)) / 2), (float) (y + h - pad - fm.getDescent()));
    }

    private static String fit(String text, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end) + ellipsis) > maxWidth) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }

    /** Swing component that lays labels out in a grid. */
    static final class LabelSheet extends JComponent {
        private final Product product;
        private final String code;
        private final BufferedImage bars;
        private int count;
        private int columns;

        LabelSheet(Product product, String code, int count, int columns) {
            this.product = product;
            this.code = code;
            this.bars = Code128.render(code, 2, 60, false);
            setLayoutParams(count, columns);
        }

        void setLayoutParams(int count, int columns) {
            this.count = Math.max(1, count);
            this.columns = Math.max(1, columns);
            Dimension size = sheetSize();
            setPreferredSize(size);
            setSize(size);
            revalidate();
            repaint();
        }

        private Dimension sheetSize() {
            int rows = (count + columns - 1) / columns;
            return new Dimension(GAP + columns * (LABEL_WIDTH + GAP), GAP + rows * (LABEL_HEIGHT + GAP));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            paintSheet(g2);
            g2.dispose();
        }

        private void paintSheet(Graphics2D g2) {
            Dimension size = sheetSize();
            g2.setColor(UiColors.SUBTLE_INSET);
            g2.fillRect(0, 0, size.width, size.height);
            for (int i = 0; i < count; i++) {
                int row = i / columns;
                int col = i % columns;
                int x = GAP + col * (LABEL_WIDTH + GAP);
                int y = GAP + row * (LABEL_HEIGHT + GAP);
                paintLabel(g2, product, code, bars, x, y, LABEL_WIDTH, LABEL_HEIGHT);
            }
        }

        BufferedImage renderImage(int scale) {
            Dimension size = sheetSize();
            BufferedImage image = new BufferedImage(size.width * scale, size.height * scale, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            g2.scale(scale, scale);
            paintSheet(g2);
            g2.dispose();
            return image;
        }
    }

    /** Printable that flows labels over as many pages as needed (label 180 x 100 pt). */
    static final class LabelPrintable implements Printable {
        private static final double W = 180;
        private static final double H = 100;
        private static final double PRINT_GAP = 8;
        private final Product product;
        private final String code;
        private final int count;
        private final BufferedImage bars;

        LabelPrintable(Product product, String code, int count) {
            this.product = product;
            this.code = code;
            this.count = count;
            this.bars = Code128.render(code, 3, 90, false);
        }

        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) {
            int cols = Math.max(1, (int) ((pageFormat.getImageableWidth() + PRINT_GAP) / (W + PRINT_GAP)));
            int rows = Math.max(1, (int) ((pageFormat.getImageableHeight() + PRINT_GAP) / (H + PRINT_GAP)));
            int perPage = cols * rows;
            int first = pageIndex * perPage;
            if (first >= count) {
                return NO_SUCH_PAGE;
            }
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            for (int i = first; i < Math.min(count, first + perPage); i++) {
                int local = i - first;
                double x = (local % cols) * (W + PRINT_GAP);
                double y = (local / cols) * (H + PRINT_GAP);
                paintLabel(g2, product, code, bars, x, y, W, H);
            }
            g2.dispose();
            return PAGE_EXISTS;
        }
    }
}
