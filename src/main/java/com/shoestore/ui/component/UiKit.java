package com.shoestore.ui.component;

import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Component;

/** Small shared builders used by the newer panels so they match the existing Heritage Navy look. */
public final class UiKit {

    private UiKit() {
    }

    public static JLabel caption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiFonts.medium(12.5f));
        label.setForeground(UiColors.TEXT_MUTED);
        return label;
    }

    public static JLabel value(String text, Color color, boolean bold) {
        JLabel label = new JLabel(text);
        label.setFont(bold ? UiFonts.semiBold(13.5f) : UiFonts.regular(13.5f));
        label.setForeground(color);
        return label;
    }

    public static JLabel notice(String text) {
        JLabel label = new JLabel(text);
        label.setOpaque(true);
        label.setBackground(UiColors.SUBTLE_INSET);
        label.setForeground(UiColors.TEXT_MUTED);
        label.setFont(UiFonts.semiBold(12.5f));
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        return label;
    }

    /** Non-editable table model. */
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = TealHeaderPanel.createTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return table;
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiColors.BORDER, 1));
        scrollPane.getViewport().setBackground(UiColors.CARD_BG);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        return scrollPane;
    }

    public static DefaultTableCellRenderer aligned(int alignment) {
        return aligned(alignment, false);
    }

    public static DefaultTableCellRenderer aligned(int alignment, boolean emphasize) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                label.setHorizontalAlignment(alignment);
                label.setFont(emphasize ? UiFonts.semiBold(13f) : UiFonts.regular(13f));
                if (!isSelected) {
                    label.setBackground(UiColors.CARD_BG);
                    label.setForeground(emphasize ? UiColors.PRIMARY : UiColors.TEXT_PRIMARY);
                }
                return label;
            }
        };
    }

    /** Applies renderers / preferred widths per column: alignments use SwingConstants.LEFT/CENTER/RIGHT. */
    public static void configureColumns(JTable table, int[] widths, int[] alignments) {
        for (int i = 0; i < table.getColumnCount(); i++) {
            if (widths != null && i < widths.length) {
                table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            }
            int alignment = alignments != null && i < alignments.length ? alignments[i] : SwingConstants.LEFT;
            table.getColumnModel().getColumn(i).setCellRenderer(aligned(alignment, i == 0));
        }
    }
}
