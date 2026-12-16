package com.shoestore.ui.component;

import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.LayoutManager;

public class TealHeaderPanel extends JPanel {

    private final JLabel titleLabel;
    private final JPanel headerPanel;
    private final JPanel bodyPanel;

    public TealHeaderPanel(String title) {
        this(title, new BorderLayout());
    }

    public TealHeaderPanel(String title, LayoutManager bodyLayout) {
        super(new BorderLayout());
        setBackground(UiColors.CARD_BG);
        setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));

        headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(UiColors.CARD_BG);
        headerPanel.setPreferredSize(new Dimension(100, 40));
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));

        titleLabel = new JLabel(title != null ? title : "");
        titleLabel.setForeground(UiColors.TEXT_PRIMARY);
        titleLabel.setFont(UiFonts.semiBold(13.5f));
        headerPanel.add(titleLabel, BorderLayout.WEST);

        bodyPanel = new JPanel(bodyLayout);
        bodyPanel.setBackground(UiColors.CARD_BG);
        bodyPanel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        super.add(headerPanel, BorderLayout.NORTH);
        super.add(bodyPanel, BorderLayout.CENTER);
    }

    public TealHeaderPanel(String title, Component content) {
        this(title, new BorderLayout());
        if (content != null) {
            bodyPanel.add(content, BorderLayout.CENTER);
        }
    }

    public JPanel getBodyPanel() {
        return bodyPanel;
    }

    public JPanel getContentPanel() {
        return bodyPanel;
    }

    public void setBodyPadding(int top, int left, int bottom, int right) {
        bodyPanel.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
    }

    public void setTitle(String title) {
        titleLabel.setText(title != null ? title : "");
    }

    public void setHeaderRightComponent(JComponent component) {
        if (component instanceof JLabel label && !label.isOpaque() && Color.WHITE.equals(label.getForeground())) {
            label.setForeground(UiColors.TEXT_MUTED);
        }
        headerPanel.add(component, BorderLayout.EAST);
    }

    public static JTable createTable(TableModel model) {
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
        styleTable(table);
        return table;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(40);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setGridColor(UiColors.BORDER);
        table.setSelectionBackground(UiColors.TABLE_SELECTION_BG);
        table.setSelectionForeground(UiColors.TEXT_PRIMARY);
        table.setFont(UiFonts.regular(13.5f));
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.setBackground(UiColors.TABLE_HEADER_BG);
            header.setForeground(UiColors.TEXT_MUTED);
            header.setFont(UiFonts.semiBold(12.5f));
            header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
            header.setReorderingAllowed(false);
        }
    }
}
