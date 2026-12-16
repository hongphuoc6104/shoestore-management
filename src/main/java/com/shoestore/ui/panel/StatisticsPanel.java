package com.shoestore.ui.panel;

import com.shoestore.dao.ProductDao;
import com.shoestore.dao.StatisticsDao;
import com.shoestore.model.Product;
import com.shoestore.model.RevenuePoint;
import com.shoestore.model.RevenueSummary;
import com.shoestore.ui.component.TableExport;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.component.UniformBadgeCellRenderer;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import com.shoestore.util.FormatUtils;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

public class StatisticsPanel extends JPanel {

    private final List<RevenuePoint> dailyPoints = new ArrayList<>();
    private final List<RevenuePoint> monthlyPoints = new ArrayList<>();

    private boolean showMonthlyInPrimaryChart = false;

    private JLabel todayRevenueValueLabel;
    private JLabel monthRevenueValueLabel;
    private JLabel totalInvoicesValueLabel;
    private JLabel totalRevenueValueLabel;

    private TealHeaderPanel primaryChartContainer;
    private VerticalRevenueChartPanel verticalChartPanel;
    private HorizontalMonthlyChartPanel horizontalChartPanel;
    private JButton dailyToggleButton;
    private JButton monthlyToggleButton;

    private JLabel lowStockBadgeLabel;
    private JTable lowStockTable;
    private DefaultTableModel lowStockTableModel;

    private TealHeaderPanel revenueTableContainer;
    private JTable revenueDetailTable;
    private DefaultTableModel revenueDetailTableModel;

    public StatisticsPanel() {
        super(new MigLayout("fill, insets 10, gap 10", "[fill,grow]", "[96!][51%,fill,grow][49%,fill,grow]"));
        setBackground(UiColors.WORKSPACE_BG);

        add(buildTopKpiRow(), "growx, wrap");
        add(buildCenterChartsRow(), "grow, wrap");
        add(buildBottomTablesRow(), "grow");

        refreshData();
    }

    private JPanel buildTopKpiRow() {
        JPanel kpiRow = new JPanel(new MigLayout("fill, insets 0, gap 10", "[25%,fill,grow][25%,fill,grow][25%,fill,grow][25%,fill,grow]", "[fill,grow]"));
        kpiRow.setOpaque(false);

        todayRevenueValueLabel = new JLabel("0 VNĐ");
        monthRevenueValueLabel = new JLabel("0 VNĐ");
        totalInvoicesValueLabel = new JLabel("0 hóa đơn");
        totalRevenueValueLabel = new JLabel("0 VNĐ");

        kpiRow.add(createKpiCard(
                "Doanh thu hôm nay",
                todayRevenueValueLabel,
                "Doanh thu bán hàng trong ngày",
                VectorIcons.posIcon(22, UiColors.PRIMARY)
        ), "grow, wmin 0, sg kpi");
        kpiRow.add(createKpiCard(
                "Doanh thu tháng này",
                monthRevenueValueLabel,
                "Tổng doanh số tháng hiện tại",
                VectorIcons.chartIcon(22, UiColors.PRIMARY)
        ), "grow, wmin 0, sg kpi");
        kpiRow.add(createKpiCard(
                "Tổng số hóa đơn",
                totalInvoicesValueLabel,
                "Tổng số đơn hàng đã thanh toán",
                VectorIcons.detailIcon(22, UiColors.PRIMARY)
        ), "grow, wmin 0, sg kpi");
        kpiRow.add(createKpiCard(
                "Tổng doanh thu hệ thống",
                totalRevenueValueLabel,
                "Doanh thu lũy kế toàn cửa hàng",
                VectorIcons.shoeIcon(22, UiColors.PRIMARY)
        ), "grow, wmin 0, sg kpi");

        return kpiRow;
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, String subtitle, Icon icon) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(UiColors.CARD_BG);
        card.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        JPanel content = new JPanel(new MigLayout("fill, insets 10 16 10 16", "[fill,grow][44!]", "[][][]"));
        content.setOpaque(false);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiFonts.semiBold(12f));
        titleLabel.setForeground(UiColors.TEXT_MUTED);

        valueLabel.setFont(UiFonts.bold(19.5f));
        valueLabel.setForeground(UiColors.TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(UiFonts.regular(12f));
        subtitleLabel.setForeground(UiColors.TEXT_MUTED);

        JLabel iconBadge = new JLabel(icon, SwingConstants.CENTER);
        iconBadge.setOpaque(true);
        iconBadge.setBackground(UiColors.SUBTLE_INSET);
        iconBadge.setPreferredSize(new Dimension(42, 42));
        iconBadge.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        content.add(titleLabel, "growx");
        content.add(iconBadge, "spany 3, aligny center, wrap");
        content.add(valueLabel, "growx, wrap");
        content.add(subtitleLabel, "growx");

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildCenterChartsRow() {
        JPanel centerRow = new JPanel(new MigLayout("fill, insets 0, gap 10", "[60%,fill,grow][40%,fill,grow]", "[fill,grow]"));
        centerRow.setOpaque(false);

        primaryChartContainer = new TealHeaderPanel("Biểu đồ doanh thu theo ngày gần đây");
        primaryChartContainer.setBodyPadding(10, 10, 10, 10);

        JPanel toggleBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        toggleBar.setOpaque(false);

        dailyToggleButton = createHeaderToggleButton("Theo ngày");
        dailyToggleButton.addActionListener(event -> switchPrimaryChartMode(false));

        monthlyToggleButton = createHeaderToggleButton("Theo tháng");
        monthlyToggleButton.addActionListener(event -> switchPrimaryChartMode(true));

        JButton refreshButton = createHeaderToggleButton("Làm mới");
        refreshButton.setIcon(VectorIcons.refreshIcon(13, UiColors.PRIMARY));
        refreshButton.setBackground(UiColors.CARD_BG);
        refreshButton.setForeground(UiColors.TEXT_PRIMARY);
        refreshButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BUTTON_BORDER, 1),
                BorderFactory.createEmptyBorder(3, 10, 3, 10)
        ));
        refreshButton.addActionListener(event -> refreshData());

        toggleBar.add(dailyToggleButton);
        toggleBar.add(monthlyToggleButton);
        toggleBar.add(refreshButton);
        primaryChartContainer.setHeaderRightComponent(toggleBar);

        verticalChartPanel = new VerticalRevenueChartPanel();
        primaryChartContainer.getBodyPanel().add(verticalChartPanel, BorderLayout.CENTER);

        TealHeaderPanel monthlyBreakdownContainer = new TealHeaderPanel("Thống kê doanh thu theo tháng");
        monthlyBreakdownContainer.setBodyPadding(10, 10, 10, 10);
        horizontalChartPanel = new HorizontalMonthlyChartPanel();
        monthlyBreakdownContainer.getBodyPanel().add(horizontalChartPanel, BorderLayout.CENTER);

        updateToggleButtonsStyle();

        centerRow.add(primaryChartContainer, "grow");
        centerRow.add(monthlyBreakdownContainer, "grow");
        return centerRow;
    }

    private JButton createHeaderToggleButton(String text) {
        JButton button = new JButton(text);
        button.setFont(UiFonts.semiBold(12f));
        button.setMargin(new Insets(3, 10, 3, 10));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private JPanel buildBottomTablesRow() {
        JPanel bottomRow = new JPanel(new MigLayout("fill, insets 0, gap 10", "[56%,fill,grow][44%,fill,grow]", "[fill,grow]"));
        bottomRow.setOpaque(false);

        TealHeaderPanel lowStockCard = new TealHeaderPanel("Cảnh báo tồn kho thấp");
        lowStockCard.setBodyPadding(8, 8, 8, 8);

        lowStockBadgeLabel = new JLabel("0 mặt hàng cần chú ý");
        lowStockBadgeLabel.setOpaque(false);
        lowStockBadgeLabel.setForeground(UiColors.STATUS_URGENT);
        lowStockBadgeLabel.setFont(UiFonts.semiBold(12.5f));
        lowStockCard.setHeaderRightComponent(lowStockBadgeLabel);

        String[] lowStockColumns = {"Mã", "Sản phẩm", "Hãng", "Cỡ • Màu", "Tồn", "Cảnh báo"};
        lowStockTableModel = new DefaultTableModel(lowStockColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        lowStockTable = createStatsTable(lowStockTableModel);
        lowStockTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        lowStockTable.getColumnModel().getColumn(0).setPreferredWidth(52);
        lowStockTable.getColumnModel().getColumn(0).setMinWidth(48);
        lowStockTable.getColumnModel().getColumn(0).setMaxWidth(60);
        lowStockTable.getColumnModel().getColumn(1).setPreferredWidth(148);
        lowStockTable.getColumnModel().getColumn(1).setMinWidth(112);
        lowStockTable.getColumnModel().getColumn(2).setPreferredWidth(78);
        lowStockTable.getColumnModel().getColumn(2).setMinWidth(64);
        lowStockTable.getColumnModel().getColumn(3).setPreferredWidth(114);
        lowStockTable.getColumnModel().getColumn(3).setMinWidth(92);
        lowStockTable.getColumnModel().getColumn(4).setPreferredWidth(48);
        lowStockTable.getColumnModel().getColumn(4).setMinWidth(44);
        lowStockTable.getColumnModel().getColumn(4).setMaxWidth(56);
        lowStockTable.getColumnModel().getColumn(5).setPreferredWidth(102);
        lowStockTable.getColumnModel().getColumn(5).setMinWidth(96);
        lowStockTable.getColumnModel().getColumn(5).setMaxWidth(112);

        DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER);
        DefaultTableCellRenderer leftRenderer = createAlignedRenderer(SwingConstants.LEFT);
        lowStockTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        lowStockTable.getColumnModel().getColumn(1).setCellRenderer(leftRenderer);
        lowStockTable.getColumnModel().getColumn(2).setCellRenderer(leftRenderer);
        lowStockTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        lowStockTable.getColumnModel().getColumn(4).setCellRenderer(centerRenderer);
        lowStockTable.getColumnModel().getColumn(5).setCellRenderer(new UniformBadgeCellRenderer(98, 26, value -> {
            String text = value != null ? value.toString().trim() : "";
            if (text.contains("Hết")) {
                return UniformBadgeCellRenderer.urgentDot("Hết hàng");
            }
            if (text.contains("gấp")) {
                return UniformBadgeCellRenderer.urgentDot("Nhập gấp");
            }
            return UniformBadgeCellRenderer.steelDot("Tồn thấp");
        }));

        JScrollPane lowStockScroll = new JScrollPane(lowStockTable);
        lowStockScroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        lowStockScroll.getVerticalScrollBar().setUnitIncrement(18);
        lowStockCard.getBodyPanel().add(lowStockScroll, BorderLayout.CENTER);

        revenueTableContainer = new TealHeaderPanel("Bảng chi tiết doanh thu theo ngày / tháng");
        revenueTableContainer.setBodyPadding(8, 8, 8, 8);

        String[] revenueColumns = {"Thời gian", "Số hóa đơn", "Tổng doanh thu", "Trung bình / HĐ"};
        revenueDetailTableModel = new DefaultTableModel(revenueColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        revenueDetailTable = createStatsTable(revenueDetailTableModel);
        revenueDetailTable.getColumnModel().getColumn(0).setPreferredWidth(92);
        revenueDetailTable.getColumnModel().getColumn(0).setMinWidth(84);
        revenueDetailTable.getColumnModel().getColumn(1).setPreferredWidth(78);
        revenueDetailTable.getColumnModel().getColumn(1).setMinWidth(70);
        revenueDetailTable.getColumnModel().getColumn(2).setPreferredWidth(128);
        revenueDetailTable.getColumnModel().getColumn(2).setMinWidth(114);
        revenueDetailTable.getColumnModel().getColumn(3).setPreferredWidth(124);
        revenueDetailTable.getColumnModel().getColumn(3).setMinWidth(110);

        DefaultTableCellRenderer rightRenderer = createAlignedRenderer(SwingConstants.RIGHT);
        revenueDetailTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        revenueDetailTable.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
        revenueDetailTable.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);
        revenueDetailTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);

        JScrollPane revenueScroll = new JScrollPane(revenueDetailTable);
        revenueScroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        revenueScroll.getVerticalScrollBar().setUnitIncrement(18);
        revenueTableContainer.getBodyPanel().add(revenueScroll, BorderLayout.CENTER);

        JButton excelButton = TableExport.createExcelButton();
        excelButton.setMargin(new Insets(2, 8, 2, 8));
        excelButton.addActionListener(event -> exportStatisticsWorkbook());
        JButton printButton = TableExport.createPrintButton();
        printButton.setMargin(new Insets(2, 8, 2, 8));
        printButton.addActionListener(event -> TableExport.printTable(this, revenueDetailTable,
                showMonthlyInPrimaryChart ? "Doanh thu theo tháng" : "Doanh thu theo ngày"));
        JPanel exportBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        exportBar.setOpaque(false);
        exportBar.add(excelButton);
        exportBar.add(printButton);
        revenueTableContainer.setHeaderRightComponent(exportBar);

        bottomRow.add(lowStockCard, "grow, wmin 0");
        bottomRow.add(revenueTableContainer, "grow, wmin 0");
        return bottomRow;
    }

    private void switchPrimaryChartMode(boolean monthly) {
        this.showMonthlyInPrimaryChart = monthly;
        updateToggleButtonsStyle();
        if (monthly) {
            primaryChartContainer.setTitle("Biểu đồ doanh thu theo tháng");
            revenueTableContainer.setTitle("Bảng chi tiết doanh thu theo tháng");
            verticalChartPanel.setPoints(monthlyPoints, UiColors.STEEL_BLUE);
            populateRevenueDetailTable(monthlyPoints);
        } else {
            primaryChartContainer.setTitle("Biểu đồ doanh thu theo ngày gần đây");
            revenueTableContainer.setTitle("Bảng chi tiết doanh thu theo ngày / tháng");
            verticalChartPanel.setPoints(dailyPoints, UiColors.STEEL_BLUE);
            populateRevenueDetailTable(dailyPoints);
        }
    }

    private void updateToggleButtonsStyle() {
        if (showMonthlyInPrimaryChart) {
            monthlyToggleButton.setBackground(UiColors.PRIMARY);
            monthlyToggleButton.setForeground(Color.WHITE);
            monthlyToggleButton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiColors.PRIMARY, 1),
                    BorderFactory.createEmptyBorder(2, 9, 2, 9)
            ));
            dailyToggleButton.setBackground(Color.WHITE);
            dailyToggleButton.setForeground(UiColors.TEXT_PRIMARY);
            dailyToggleButton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiColors.BUTTON_BORDER, 1),
                    BorderFactory.createEmptyBorder(2, 9, 2, 9)
            ));
        } else {
            dailyToggleButton.setBackground(UiColors.PRIMARY);
            dailyToggleButton.setForeground(Color.WHITE);
            dailyToggleButton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiColors.PRIMARY, 1),
                    BorderFactory.createEmptyBorder(2, 9, 2, 9)
            ));
            monthlyToggleButton.setBackground(Color.WHITE);
            monthlyToggleButton.setForeground(UiColors.TEXT_PRIMARY);
            monthlyToggleButton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiColors.BUTTON_BORDER, 1),
                    BorderFactory.createEmptyBorder(2, 9, 2, 9)
            ));
        }
    }

    public void refreshData() {
        RevenueSummary summary = StatisticsDao.getRevenueSummary();
        todayRevenueValueLabel.setText(FormatUtils.formatCurrency(summary.getTodayRevenue()));
        monthRevenueValueLabel.setText(FormatUtils.formatCurrency(summary.getMonthRevenue()));
        totalInvoicesValueLabel.setText(summary.getTotalInvoices() + " hóa đơn");
        totalRevenueValueLabel.setText(FormatUtils.formatCurrency(summary.getTotalRevenue()));

        dailyPoints.clear();
        if (summary.getDailyPoints() != null) {
            dailyPoints.addAll(summary.getDailyPoints());
        }

        monthlyPoints.clear();
        if (summary.getMonthlyPoints() != null) {
            monthlyPoints.addAll(summary.getMonthlyPoints());
        }

        horizontalChartPanel.setPoints(monthlyPoints);
        switchPrimaryChartMode(showMonthlyInPrimaryChart);
        loadLowStockProducts();
    }

    /** One workbook: KPI overview, daily revenue, monthly revenue and the low-stock table. */
    private void exportStatisticsWorkbook() {
        RevenueSummary summary = StatisticsDao.getRevenueSummary();
        DefaultTableModel overviewModel = new DefaultTableModel(new Object[]{"Chỉ tiêu", "Giá trị"}, 0);
        overviewModel.addRow(new Object[]{"Doanh thu hôm nay", summary.getTodayRevenue()});
        overviewModel.addRow(new Object[]{"Doanh thu tháng này", summary.getMonthRevenue()});
        overviewModel.addRow(new Object[]{"Tổng số hóa đơn", summary.getTotalInvoices()});
        overviewModel.addRow(new Object[]{"Tổng doanh thu hệ thống", summary.getTotalRevenue()});
        overviewModel.addRow(new Object[]{"Số mặt hàng tồn kho thấp", lowStockTableModel.getRowCount()});

        JTable overviewTable = new JTable(overviewModel);
        overviewTable.getColumnModel().getColumn(0).setPreferredWidth(220);
        overviewTable.getColumnModel().getColumn(1).setPreferredWidth(140);

        TableExport.exportExcel(this, "thong_ke_doanh_thu", List.of(
                new TableExport.SheetSource("Tổng quan", overviewTable),
                new TableExport.SheetSource("Doanh thu theo ngày", buildRevenueExportTable(dailyPoints, "Ngày")),
                new TableExport.SheetSource("Doanh thu theo tháng", buildRevenueExportTable(monthlyPoints, "Tháng")),
                new TableExport.SheetSource("Tồn kho thấp", lowStockTable)
        ));
    }

    private static JTable buildRevenueExportTable(List<RevenuePoint> points, String periodHeader) {
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{periodHeader, "Số hóa đơn", "Tổng doanh thu (VNĐ)", "Trung bình / HĐ (VNĐ)"}, 0);
        for (RevenuePoint point : points) {
            long avg = point.getInvoiceCount() > 0 ? point.getRevenue() / point.getInvoiceCount() : 0L;
            model.addRow(new Object[]{point.getLabel(), point.getInvoiceCount(), point.getRevenue(), avg});
        }
        JTable table = new JTable(model);
        int[] widths = {120, 100, 170, 170};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        return table;
    }

    private void populateRevenueDetailTable(List<RevenuePoint> points) {
        revenueDetailTableModel.setRowCount(0);
        for (int i = points.size() - 1; i >= 0; i--) {
            RevenuePoint point = points.get(i);
            long avg = point.getInvoiceCount() > 0 ? point.getRevenue() / point.getInvoiceCount() : 0L;
            revenueDetailTableModel.addRow(new Object[]{
                    point.getLabel(),
                    point.getInvoiceCount() + " đơn",
                    FormatUtils.formatCurrency(point.getRevenue()),
                    FormatUtils.formatCurrency(avg)
            });
        }
    }

    private void loadLowStockProducts() {
        List<Product> lowStockList = ProductDao.findLowStock(5);
        if (lowStockList.isEmpty()) {
            lowStockList = ProductDao.findLowStock(15);
        }

        lowStockTableModel.setRowCount(0);
        for (Product product : lowStockList) {
            int stock = product.getStockQuantity();
            String badge;
            if (stock <= 0) {
                badge = "Hết hàng";
            } else if (stock <= 2) {
                badge = "Nhập gấp";
            } else {
                badge = "Tồn thấp";
            }
            lowStockTableModel.addRow(new Object[]{
                    product.getProductCode(),
                    product.getName(),
                    product.getBrand(),
                    "Cỡ " + product.getSize() + " • " + product.getColor(),
                    stock + " đôi",
                    badge
            });
        }

        lowStockBadgeLabel.setText(lowStockList.size() + " mặt hàng cần chú ý");
    }

    private JTable createStatsTable(TableModel model) {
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
        table.setRowHeight(38);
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
        header.setFont(UiFonts.semiBold(12.5f));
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

    private static String formatCompactVnd(long value) {
        if (value >= 1_000_000L) {
            double millions = value / 1_000_000.0;
            return String.format("%.2f Tr", millions);
        }
        if (value >= 1_000L) {
            return (value / 1_000L) + "K";
        }
        return String.valueOf(value);
    }

    private static final class VerticalRevenueChartPanel extends JPanel {
        private List<RevenuePoint> points = new ArrayList<>();
        private Color barColor = UiColors.PRIMARY;

        private VerticalRevenueChartPanel() {
            setBackground(UiColors.CARD_BG);
            setPreferredSize(new Dimension(440, 200));
        }

        private void setPoints(List<RevenuePoint> newPoints, Color color) {
            this.points = newPoints != null ? new ArrayList<>(newPoints) : new ArrayList<>();
            this.barColor = color != null ? color : UiColors.PRIMARY;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int leftPad = 64;
            int rightPad = 18;
            int topPad = 24;
            int bottomPad = 34;

            int chartWidth = Math.max(60, width - leftPad - rightPad);
            int chartHeight = Math.max(40, height - topPad - bottomPad);

            long maxRevenue = 1_000_000L;
            for (RevenuePoint point : points) {
                if (point.getRevenue() > maxRevenue) {
                    maxRevenue = point.getRevenue();
                }
            }
            maxRevenue = ((maxRevenue / 500_000L) + 1L) * 500_000L;

            g2.setFont(UiFonts.regular(11.5f));
            FontMetrics fm = g2.getFontMetrics();

            int gridLines = 4;
            for (int i = 0; i <= gridLines; i++) {
                int y = topPad + chartHeight - (i * chartHeight / gridLines);
                g2.setColor(UiColors.BORDER);
                g2.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 4f}, 0f));
                g2.drawLine(leftPad, y, leftPad + chartWidth, y);

                long yVal = (maxRevenue * i) / gridLines;
                String yLabel = formatCompactVnd(yVal);
                g2.setColor(UiColors.TEXT_MUTED);
                g2.drawString(yLabel, leftPad - fm.stringWidth(yLabel) - 8, y + fm.getAscent() / 2 - 1);
            }

            g2.setColor(UiColors.BORDER);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawLine(leftPad, topPad, leftPad, topPad + chartHeight);
            g2.drawLine(leftPad, topPad + chartHeight, leftPad + chartWidth, topPad + chartHeight);

            if (points.isEmpty()) {
                g2.setColor(UiColors.TEXT_MUTED);
                g2.setFont(UiFonts.italic(13f));
                String emptyMsg = "Chưa có dữ liệu doanh thu";
                g2.drawString(emptyMsg, leftPad + (chartWidth - g2.getFontMetrics().stringWidth(emptyMsg)) / 2, topPad + chartHeight / 2);
                g2.dispose();
                return;
            }

            int count = points.size();
            double slotWidth = (double) chartWidth / count;
            int barWidth = Math.max(18, Math.min(44, (int) (slotWidth * 0.50)));

            int[] centerXs = new int[count];
            int[] topYs = new int[count];

            for (int i = 0; i < count; i++) {
                RevenuePoint point = points.get(i);
                int centerX = leftPad + (int) (i * slotWidth + slotWidth / 2.0);
                int barX = centerX - barWidth / 2;
                int barH = (int) Math.round((point.getRevenue() * 1.0 / maxRevenue) * (chartHeight - 10));
                barH = Math.max(4, barH);
                int barY = topPad + chartHeight - barH;

                centerXs[i] = centerX;
                topYs[i] = barY;

                boolean isLatest = (i == count - 1);
                g2.setColor(isLatest ? UiColors.PRIMARY : barColor);
                g2.fill(new RoundRectangle2D.Double(barX, barY, barWidth, barH, 4, 4));

                g2.setColor(UiColors.TEXT_PRIMARY);
                g2.setFont(UiFonts.semiBold(11.5f));
                FontMetrics valFm = g2.getFontMetrics();
                String valText = formatCompactVnd(point.getRevenue());
                g2.drawString(valText, centerX - valFm.stringWidth(valText) / 2, Math.max(12, barY - 8));

                g2.setColor(UiColors.TEXT_MUTED);
                g2.setFont(UiFonts.medium(12f));
                FontMetrics lblFm = g2.getFontMetrics();
                String xLabel = point.getLabel() != null ? point.getLabel() : "";
                if (xLabel.length() == 10 && xLabel.charAt(4) == '-') {
                    xLabel = xLabel.substring(8, 10) + "/" + xLabel.substring(5, 7);
                }
                g2.drawString(xLabel, centerX - lblFm.stringWidth(xLabel) / 2, topPad + chartHeight + 19);
            }

            if (count > 1) {
                g2.setColor(UiColors.TREND_LINE);
                g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
                for (int i = 0; i < count - 1; i++) {
                    g2.draw(new Line2D.Double(centerXs[i], topYs[i], centerXs[i + 1], topYs[i + 1]));
                }
                for (int i = 0; i < count; i++) {
                    g2.setColor(Color.WHITE);
                    g2.fill(new Ellipse2D.Double(centerXs[i] - 3.5, topYs[i] - 3.5, 7, 7));
                    g2.setColor(UiColors.TREND_LINE);
                    g2.draw(new Ellipse2D.Double(centerXs[i] - 3.5, topYs[i] - 3.5, 7, 7));
                }
            }

            g2.dispose();
        }
    }

    private static final class HorizontalMonthlyChartPanel extends JPanel {
        private List<RevenuePoint> points = new ArrayList<>();

        private HorizontalMonthlyChartPanel() {
            setBackground(UiColors.CARD_BG);
            setPreferredSize(new Dimension(300, 200));
        }

        private void setPoints(List<RevenuePoint> newPoints) {
            this.points = newPoints != null ? new ArrayList<>(newPoints) : new ArrayList<>();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();

            if (points.isEmpty()) {
                g2.setColor(UiColors.TEXT_MUTED);
                g2.setFont(UiFonts.italic(13f));
                String msg = "Chưa có dữ liệu theo tháng";
                g2.drawString(msg, (width - g2.getFontMetrics().stringWidth(msg)) / 2, height / 2);
                g2.dispose();
                return;
            }

            long maxRevenue = 1_000_000L;
            for (RevenuePoint point : points) {
                if (point.getRevenue() > maxRevenue) {
                    maxRevenue = point.getRevenue();
                }
            }

            int padX = 14;
            int topY = 10;
            int availableH = Math.max(60, height - 16);
            int count = Math.min(points.size(), 6);
            int rowHeight = Math.max(32, availableH / count);

            for (int i = 0; i < count; i++) {
                RevenuePoint point = points.get(points.size() - count + i);
                int y = topY + i * rowHeight;

                g2.setFont(UiFonts.semiBold(12.5f));
                g2.setColor(UiColors.TEXT_PRIMARY);
                String monthLabel = "Tháng " + point.getLabel() + " • " + point.getInvoiceCount() + " HĐ";
                g2.drawString(monthLabel, padX, y + 15);

                String amountLabel = FormatUtils.formatCurrency(point.getRevenue());
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(UiColors.TEXT_PRIMARY);
                g2.drawString(amountLabel, width - padX - fm.stringWidth(amountLabel), y + 15);

                int barY = y + 21;
                int barMaxW = Math.max(40, width - padX * 2);
                int barH = 8;

                g2.setColor(UiColors.CHART_TRACK);
                g2.fill(new RoundRectangle2D.Double(padX, barY, barMaxW, barH, 6, 6));

                int fillW = (int) Math.round((point.getRevenue() * 1.0 / maxRevenue) * barMaxW);
                fillW = Math.max(8, fillW);
                g2.setColor(UiColors.PRIMARY);
                g2.fill(new RoundRectangle2D.Double(padX, barY, fillW, barH, 6, 6));
            }

            g2.dispose();
        }
    }
}
