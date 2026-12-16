package com.shoestore.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.shoestore.dao.ActivityLogDao;
import com.shoestore.model.ActivityLog;
import com.shoestore.model.ActivityStats;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TableExport;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.component.UniformBadgeCellRenderer;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ActivityLogPanel extends JPanel {

    private record FilterOption(String code, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final String[] MODULE_OPTIONS = {
            "Tất cả phân hệ",
            "HỆ THỐNG",
            "SẢN PHẨM",
            "DANH MỤC",
            "HÓA ĐƠN POS",
            "ĐƠN HÀNG KHÁCH",
            "NHẬP KHO",
            "KHUYẾN MÃI",
            "KHÁCH HÀNG",
            "NHÂN VIÊN"
    };

    private static final FilterOption[] ACTION_OPTIONS = {
            new FilterOption("ALL", "Tất cả thao tác"),
            new FilterOption("LOGIN", "Đăng nhập"),
            new FilterOption("LOGOUT", "Đăng xuất"),
            new FilterOption("LOGIN_FAILED", "Sai mật khẩu"),
            new FilterOption("SALE_POS", "Bán tại quầy"),
            new FilterOption("CUSTOMER_ORDER", "Khách đặt mua"),
            new FilterOption("STOCK_IMPORT", "Nhập kho"),
            new FilterOption("CREATE", "Thêm mới"),
            new FilterOption("REGISTER", "Đăng ký"),
            new FilterOption("UPDATE", "Cập nhật"),
            new FilterOption("DELETE", "Xóa bỏ")
    };

    private static final FilterOption[] ROLE_OPTIONS = {
            new FilterOption("ALL", "Tất cả vai trò"),
            new FilterOption("ADMIN", "Quản lý"),
            new FilterOption("STAFF", "Nhân viên"),
            new FilterOption("CUSTOMER", "Khách hàng"),
            new FilterOption("GUEST", "Khách chưa đăng nhập")
    };

    private final List<ActivityLog> logs = new ArrayList<>();
    private boolean resettingFilters = false;

    private JLabel totalActionsValueLabel;
    private JLabel todayActionsValueLabel;
    private JLabel loginEventsValueLabel;
    private JLabel businessTransactionsValueLabel;

    private JComboBox<String> moduleCombo;
    private JComboBox<FilterOption> actionCombo;
    private JComboBox<FilterOption> roleCombo;
    private JTextField searchField;

    private JTable logTable;
    private DefaultTableModel tableModel;
    private JLabel countSummaryLabel;

    private JLabel detailTimeLabel;
    private JLabel detailActorLabel;
    private JLabel detailRoleModuleLabel;
    private JLabel detailActionTargetLabel;
    private JLabel detailDescriptionLabel;

    public ActivityLogPanel() {
        super(new MigLayout("fill, insets 10, gap 8", "[fill,grow]", "[94!][][fill,grow][]"));
        setBackground(UiColors.WORKSPACE_BG);

        add(buildTopKpiRow(), "growx, wrap");
        add(buildFilterBar(), "growx, wrap");
        add(buildLogTablePanel(), "grow, wrap");
        add(buildSelectedRecordDetailPanel(), "growx");

        refreshData();
    }

    private JPanel buildTopKpiRow() {
        JPanel kpiRow = new JPanel(new MigLayout(
                "fill, insets 0, gap 8",
                "[25%,fill,grow][25%,fill,grow][25%,fill,grow][25%,fill,grow]",
                "[fill,grow]"
        ));
        kpiRow.setOpaque(false);

        totalActionsValueLabel = new JLabel("0 lượt");
        todayActionsValueLabel = new JLabel("0 thao tác");
        loginEventsValueLabel = new JLabel("0 phiên");
        businessTransactionsValueLabel = new JLabel("0 giao dịch");

        kpiRow.add(createKpiCard(
                "Tổng lượt tương tác",
                totalActionsValueLabel,
                "Tổng bản ghi lưu vết hệ thống",
                VectorIcons.activityIcon(20, UiColors.PRIMARY)
        ), "grow, wmin 0, sg kpi");
        kpiRow.add(createKpiCard(
                "Hoạt động hôm nay",
                todayActionsValueLabel,
                "Thao tác phát sinh trong ngày",
                VectorIcons.chartIcon(20, UiColors.PRIMARY)
        ), "grow, wmin 0, sg kpi");
        kpiRow.add(createKpiCard(
                "Lượt đăng nhập",
                loginEventsValueLabel,
                "Xác thực phiên làm việc",
                VectorIcons.shieldIcon(20, UiColors.PRIMARY)
        ), "grow, wmin 0, sg kpi");
        kpiRow.add(createKpiCard(
                "Giao dịch bán & nhập",
                businessTransactionsValueLabel,
                "Chứng từ POS & nhập kho",
                VectorIcons.posIcon(20, UiColors.PRIMARY)
        ), "grow, wmin 0, sg kpi");

        return kpiRow;
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, String subtitle, Icon icon) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(UiColors.CARD_BG);
        card.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        JPanel content = new JPanel(new MigLayout("fill, insets 10 14 10 14", "[fill,grow][38!]", "[][][]"));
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
        iconBadge.setPreferredSize(new Dimension(38, 38));
        iconBadge.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        content.add(titleLabel, "growx, wmin 0");
        content.add(iconBadge, "spany 3, aligny center, wrap");
        content.add(valueLabel, "growx, wmin 0, wrap");
        content.add(subtitleLabel, "growx, wmin 0");

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFilterBar() {
        JPanel bar = new JPanel(new MigLayout(
                "fillx, insets 8 12 8 12, gap 8",
                "[][120:136:148][][122:138:150][][100:114:128][80:140:,fill,grow][pref!][pref!][pref!]",
                "[center]"
        ));
        bar.setBackground(UiColors.CARD_BG);
        bar.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        moduleCombo = new JComboBox<>(MODULE_OPTIONS);
        moduleCombo.setFont(UiFonts.regular(13f));
        moduleCombo.setPrototypeDisplayValue("Tất cả phân hệ");

        actionCombo = new JComboBox<>(ACTION_OPTIONS);
        actionCombo.setFont(UiFonts.regular(13f));
        actionCombo.setPrototypeDisplayValue(ACTION_OPTIONS[0]);

        roleCombo = new JComboBox<>(ROLE_OPTIONS);
        roleCombo.setFont(UiFonts.regular(13f));
        roleCombo.setPrototypeDisplayValue(ROLE_OPTIONS[0]);

        searchField = new JTextField();
        searchField.setFont(UiFonts.regular(13f));
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm tài khoản, nhân viên, mã ĐT...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, VectorIcons.searchIcon(15, UiColors.TEXT_MUTED));
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        JButton refreshButton = new JButton("Làm mới", VectorIcons.refreshIcon(15, UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(refreshButton);
        refreshButton.setMargin(new Insets(6, 10, 6, 10));
        refreshButton.addActionListener(e -> resetFiltersAndReload());

        Runnable filterTrigger = () -> {
            if (!resettingFilters) {
                loadFilteredLogs();
            }
        };

        moduleCombo.addActionListener(e -> filterTrigger.run());
        actionCombo.addActionListener(e -> filterTrigger.run());
        roleCombo.addActionListener(e -> filterTrigger.run());
        searchField.addActionListener(e -> filterTrigger.run());
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filterTrigger.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filterTrigger.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filterTrigger.run();
            }
        });

        bar.add(createCaption("Phân hệ:"));
        bar.add(moduleCombo, "h 32!, wmin 116");
        bar.add(createCaption("Thao tác:"));
        bar.add(actionCombo, "h 32!, wmin 118");
        bar.add(createCaption("Vai trò:"));
        bar.add(roleCombo, "h 32!, wmin 96");
        bar.add(searchField, "growx, wmin 80, h 32!");
        bar.add(refreshButton, "h 32!, wmin pref");

        JButton excelButton = TableExport.createExcelButton();
        excelButton.addActionListener(e -> TableExport.exportExcel(this, "nhat_ky_hoat_dong", "Nhật ký hoạt động", logTable));
        JButton printButton = TableExport.createPrintButton();
        printButton.addActionListener(e -> TableExport.printTable(this, logTable, "Nhật ký hoạt động người dùng"));
        bar.add(excelButton, "h 32!, wmin pref");
        bar.add(printButton, "h 32!, wmin pref");

        return bar;
    }

    private TealHeaderPanel buildLogTablePanel() {
        TealHeaderPanel tableCard = new TealHeaderPanel("Danh sách nhật ký tương tác người dùng");
        tableCard.setBodyPadding(10, 12, 12, 12);

        countSummaryLabel = new JLabel("Tổng: 0 bản ghi");
        countSummaryLabel.setForeground(UiColors.TEXT_MUTED);
        countSummaryLabel.setFont(UiFonts.semiBold(12.5f));
        tableCard.setHeaderRightComponent(countSummaryLabel);

        String[] columns = {
                "Thời gian", "Tài khoản", "Nhân viên", "Vai trò",
                "Loại thao tác", "Phân hệ", "Mã ĐT", "Mô tả chi tiết"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        logTable = TealHeaderPanel.createTable(tableModel);
        logTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        logTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        int[] widths = {142, 88, 134, 108, 126, 98, 78, 240};
        for (int i = 0; i < widths.length; i++) {
            logTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        logTable.getColumnModel().getColumn(0).setMinWidth(138);
        logTable.getColumnModel().getColumn(1).setMinWidth(82);
        logTable.getColumnModel().getColumn(2).setMinWidth(122);
        logTable.getColumnModel().getColumn(3).setMinWidth(104);
        logTable.getColumnModel().getColumn(4).setMinWidth(122);
        logTable.getColumnModel().getColumn(5).setMinWidth(92);
        logTable.getColumnModel().getColumn(6).setMinWidth(72);

        DefaultTableCellRenderer standardRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Object displayValue = (column == 5) ? formatModuleLabel(value != null ? value.toString() : "") : value;
                Component component = super.getTableCellRendererComponent(table, displayValue, isSelected, hasFocus, row, column);
                JLabel label = (JLabel) component;
                label.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));

                if (column == 0 || column == 1 || column == 5 || column == 6) {
                    label.setHorizontalAlignment(SwingConstants.CENTER);
                } else {
                    label.setHorizontalAlignment(SwingConstants.LEFT);
                }

                if (!isSelected) {
                    label.setBackground(row % 2 == 0 ? UiColors.CARD_BG : UiColors.TABLE_ALT_ROW_BG);
                    label.setForeground(UiColors.TEXT_PRIMARY);
                    label.setFont(UiFonts.regular(13f));

                    if (column == 1) {
                        label.setFont(UiFonts.semiBold(13f));
                        label.setForeground(UiColors.PRIMARY);
                    } else if (column == 2) {
                        label.setFont(UiFonts.semiBold(13f));
                    } else if (column == 5) {
                        label.setFont(UiFonts.medium(12.5f));
                        label.setForeground(UiColors.PRIMARY);
                    } else if (column == 6) {
                        label.setFont(UiFonts.semiBold(13f));
                        label.setForeground(UiColors.TEXT_PRIMARY);
                    }
                }
                return label;
            }
        };

        UniformBadgeCellRenderer roleBadgeRenderer = new UniformBadgeCellRenderer(100, 26, ActivityLogPanel::mapRoleBadge);
        UniformBadgeCellRenderer actionBadgeRenderer = new UniformBadgeCellRenderer(118, 26, ActivityLogPanel::mapActionBadge);
        for (int i = 0; i < columns.length; i++) {
            if (i == 3) {
                logTable.getColumnModel().getColumn(i).setCellRenderer(roleBadgeRenderer);
            } else if (i == 4) {
                logTable.getColumnModel().getColumn(i).setCellRenderer(actionBadgeRenderer);
            } else {
                logTable.getColumnModel().getColumn(i).setCellRenderer(standardRenderer);
            }
        }

        logTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSelectedDetail();
            }
        });

        JScrollPane scrollPane = new JScrollPane(logTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        scrollPane.getViewport().setBackground(UiColors.CARD_BG);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        tableCard.getBodyPanel().add(scrollPane, BorderLayout.CENTER);
        return tableCard;
    }

    private TealHeaderPanel buildSelectedRecordDetailPanel() {
        TealHeaderPanel detailCard = new TealHeaderPanel(
                "Chi tiết bản ghi tương tác đang chọn",
                new MigLayout(
                        "fillx, insets 0, gapx 12, gapy 5",
                        "[72!][194:212:,fill,grow][68!][200:220:,fill,grow][64!][180:200:,fill,grow]",
                        "[][]"
                )
        );
        detailCard.setBodyPadding(8, 14, 10, 14);

        detailTimeLabel = createValueBox(UiColors.TEXT_PRIMARY, true);
        detailActorLabel = createValueBox(UiColors.PRIMARY, true);
        detailRoleModuleLabel = createValueBox(UiColors.PRIMARY, true);
        detailActionTargetLabel = createValueBox(UiColors.TERRACOTTA, true);
        detailDescriptionLabel = createValueBox(UiColors.TEXT_PRIMARY, false);

        JPanel body = detailCard.getBodyPanel();
        body.add(createCaption("Thời gian:"));
        body.add(detailTimeLabel, "growx, wmin 0");
        body.add(createCaption("Thực hiện:"));
        body.add(detailActorLabel, "growx, wmin 0");
        body.add(createCaption("Phân hệ:"));
        body.add(detailRoleModuleLabel, "growx, wmin 0, wrap");

        body.add(createCaption("Thao tác:"));
        body.add(detailActionTargetLabel, "growx, wmin 0");
        body.add(createCaption("Nội dung:"));
        body.add(detailDescriptionLabel, "span 3, growx, wmin 0");

        return detailCard;
    }

    private JLabel createCaption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiFonts.medium(12.5f));
        label.setForeground(UiColors.TEXT_MUTED);
        return label;
    }

    private JLabel createValueBox(Color fg, boolean bold) {
        JLabel label = new JLabel("—");
        label.setFont(bold ? UiFonts.semiBold(13f) : UiFonts.regular(13f));
        label.setForeground(fg);
        label.setOpaque(true);
        label.setBackground(UiColors.CARD_BG);
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(3, 4, 4, 8)
        ));
        return label;
    }

    public void refreshData() {
        ActivityStats stats = ActivityLogDao.getStats();
        totalActionsValueLabel.setText(stats.getTotalActions() + " lượt");
        todayActionsValueLabel.setText(stats.getTodayActions() + " thao tác");
        loginEventsValueLabel.setText(stats.getLoginEvents() + " phiên");
        businessTransactionsValueLabel.setText(stats.getBusinessTransactions() + " giao dịch");
        loadFilteredLogs();
    }

    private void resetFiltersAndReload() {
        resettingFilters = true;
        moduleCombo.setSelectedIndex(0);
        actionCombo.setSelectedIndex(0);
        roleCombo.setSelectedIndex(0);
        searchField.setText("");
        resettingFilters = false;
        refreshData();
    }

    private void loadFilteredLogs() {
        String keyword = searchField.getText() != null ? searchField.getText().trim() : "";
        FilterOption selectedAction = (FilterOption) actionCombo.getSelectedItem();
        String action = selectedAction != null ? selectedAction.code() : null;
        String module = (String) moduleCombo.getSelectedItem();
        FilterOption selectedRole = (FilterOption) roleCombo.getSelectedItem();
        String role = selectedRole != null ? selectedRole.code() : null;

        logs.clear();
        logs.addAll(ActivityLogDao.search(keyword, action, module, role));

        tableModel.setRowCount(0);
        for (ActivityLog log : logs) {
            String target = (log.getTargetCode() == null || log.getTargetCode().isBlank()) ? "—" : log.getTargetCode();
            tableModel.addRow(new Object[]{
                    log.getCreatedAt(),
                    log.getUsername(),
                    log.getEmployeeName(),
                    log.getRole(),
                    log.getActionType(),
                    log.getModuleName(),
                    target,
                    log.getDescription()
            });
        }

        countSummaryLabel.setText("Tổng: " + logs.size() + " bản ghi");
        if (!logs.isEmpty()) {
            logTable.setRowSelectionInterval(0, 0);
            updateDetailView(logs.get(0));
        } else {
            updateDetailView(null);
        }
    }

    private void updateSelectedDetail() {
        int row = logTable.getSelectedRow();
        if (row < 0 || row >= logs.size()) {
            updateDetailView(null);
            return;
        }
        updateDetailView(logs.get(row));
    }

    private void updateDetailView(ActivityLog log) {
        if (log == null) {
            detailTimeLabel.setText("—");
            detailActorLabel.setText("Chưa chọn bản ghi");
            detailRoleModuleLabel.setText("—");
            detailActionTargetLabel.setText("—");
            detailDescriptionLabel.setText("Chọn một dòng trong bảng nhật ký để xem đầy đủ thông tin kiểm toán.");
            detailDescriptionLabel.setToolTipText(null);
            return;
        }

        String timeText = "#" + log.getId() + " • " + (log.getCreatedAt() != null ? log.getCreatedAt() : "");
        String actorText = (log.getEmployeeName() != null ? log.getEmployeeName() : "") + " • " + log.getUsername();
        String roleLabel = mapRoleBadge(log.getRole()).label();
        String roleModuleText = roleLabel + " • " + formatModuleLabel(log.getModuleName());
        String targetCode = (log.getTargetCode() == null || log.getTargetCode().isBlank()) ? "—" : log.getTargetCode();
        String actionLabel = mapActionBadge(log.getActionType()).label();
        String actionTargetText = actionLabel + " • " + targetCode;
        String descText = log.getDescription() != null ? log.getDescription() : "";

        detailTimeLabel.setText(timeText);
        detailTimeLabel.setToolTipText(timeText);
        detailActorLabel.setText(actorText);
        detailActorLabel.setToolTipText(actorText);
        detailRoleModuleLabel.setText(roleModuleText);
        detailRoleModuleLabel.setToolTipText(roleModuleText);
        detailActionTargetLabel.setText(actionTargetText);
        detailActionTargetLabel.setToolTipText(actionTargetText);
        detailDescriptionLabel.setText(descText);
        detailDescriptionLabel.setToolTipText(descText);
    }

    private static String formatModuleLabel(String rawModule) {
        if (rawModule == null || rawModule.isBlank()) {
            return "Hệ thống";
        }
        String normalized = rawModule.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "ĐƠN HÀNG KHÁCH" -> "Đơn mua";
            case "HÓA ĐƠN POS" -> "Hóa đơn POS";
            case "SẢN PHẨM" -> "Sản phẩm";
            case "DANH MỤC" -> "Danh mục";
            case "NHẬP KHO" -> "Nhập kho";
            case "KHUYẾN MÃI" -> "Khuyến mãi";
            case "KHÁCH HÀNG" -> "Khách hàng";
            case "NHÂN VIÊN" -> "Nhân viên";
            case "HỆ THỐNG" -> "Hệ thống";
            default -> rawModule.trim();
        };
    }

    private static UniformBadgeCellRenderer.BadgeStyle mapRoleBadge(Object value) {
        String code = value != null ? value.toString().trim().toUpperCase(Locale.ROOT) : "";
        return switch (code) {
            case "ADMIN" -> UniformBadgeCellRenderer.primaryDot("Quản lý");
            case "STAFF" -> UniformBadgeCellRenderer.steelDot("Nhân viên");
            case "CUSTOMER" -> UniformBadgeCellRenderer.steelDot("Khách hàng");
            case "GUEST" -> UniformBadgeCellRenderer.steelDot("Khách lẻ");
            default -> UniformBadgeCellRenderer.primaryDot(code);
        };
    }

    private static UniformBadgeCellRenderer.BadgeStyle mapActionBadge(Object value) {
        String code = value != null ? value.toString().trim().toUpperCase(Locale.ROOT) : "";
        return switch (code) {
            case "SALE_POS" -> UniformBadgeCellRenderer.primaryDot("Bán tại quầy");
            case "CUSTOMER_ORDER" -> UniformBadgeCellRenderer.primaryDot("Khách đặt mua");
            case "LOGIN" -> UniformBadgeCellRenderer.primaryDot("Đăng nhập");
            case "STOCK_IMPORT" -> UniformBadgeCellRenderer.primaryDot("Nhập kho");
            case "CREATE" -> UniformBadgeCellRenderer.primaryDot("Thêm mới");
            case "REGISTER" -> UniformBadgeCellRenderer.primaryDot("Đăng ký");
            case "UPDATE" -> UniformBadgeCellRenderer.steelDot("Cập nhật");
            case "LOGOUT" -> UniformBadgeCellRenderer.steelDot("Đăng xuất");
            case "DELETE" -> UniformBadgeCellRenderer.urgentDot("Xóa bỏ");
            case "LOGIN_FAILED" -> UniformBadgeCellRenderer.urgentDot("Sai mật khẩu");
            default -> UniformBadgeCellRenderer.primaryDot(code);
        };
    }
}
