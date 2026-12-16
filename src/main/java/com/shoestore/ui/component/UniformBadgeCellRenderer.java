package com.shoestore.ui.component;

import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;

import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.util.Objects;
import java.util.function.Function;

public class UniformBadgeCellRenderer extends DefaultTableCellRenderer {

    private static final int DOT_DIAMETER = 6;
    private static final int DOT_GAP = 7;

    public record BadgeStyle(String label, Color background, Color foreground, Color border) {
    }

    private final Function<Object, BadgeStyle> styleMapper;
    private BadgeStyle currentStyle;

    public UniformBadgeCellRenderer(Function<Object, BadgeStyle> styleMapper) {
        this(118, 26, styleMapper);
    }

    public UniformBadgeCellRenderer(int pillWidth, int pillHeight, Function<Object, BadgeStyle> styleMapper) {
        this.styleMapper = Objects.requireNonNull(styleMapper, "styleMapper must not be null");
        setOpaque(true);
        setHorizontalAlignment(SwingConstants.CENTER);
    }

    public static BadgeStyle primaryDot(String label) {
        return new BadgeStyle(label, UiColors.CARD_BG, UiColors.STATUS_ACTIVE, UiColors.CARD_BG);
    }

    public static BadgeStyle steelDot(String label) {
        return new BadgeStyle(label, UiColors.CARD_BG, UiColors.STATUS_LOW_STOCK, UiColors.CARD_BG);
    }

    public static BadgeStyle urgentDot(String label) {
        return new BadgeStyle(label, UiColors.CARD_BG, UiColors.STATUS_URGENT, UiColors.CARD_BG);
    }

    public static BadgeStyle indigo(String label) {
        return primaryDot(label);
    }

    public static BadgeStyle terracotta(String label) {
        return steelDot(label);
    }

    public static BadgeStyle obsidian(String label) {
        return primaryDot(label);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        super.getTableCellRendererComponent(table, "", isSelected, hasFocus, row, column);
        currentStyle = styleMapper.apply(value);
        setBackground(isSelected ? UiColors.TABLE_SELECTION_BG : UiColors.CARD_BG);
        String tip = currentStyle != null && currentStyle.label() != null ? currentStyle.label().trim() : "";
        setToolTipText(tip.isEmpty() ? null : tip);
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (currentStyle == null || currentStyle.label() == null || currentStyle.label().isBlank()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        String text = currentStyle.label().trim();
        g2.setFont(UiFonts.semiBold(12.5f));
        FontMetrics fm = g2.getFontMetrics();
        int textWidth = fm.stringWidth(text);
        int contentWidth = DOT_DIAMETER + DOT_GAP + textWidth;

        int startX;
        if (getHorizontalAlignment() == SwingConstants.LEFT) {
            startX = 10;
        } else {
            startX = Math.max(8, (getWidth() - contentWidth) / 2);
        }

        double dotY = (getHeight() - DOT_DIAMETER) / 2.0;
        int textY = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();

        g2.setColor(currentStyle.foreground());
        g2.fill(new Ellipse2D.Double(startX, dotY, DOT_DIAMETER, DOT_DIAMETER));
        g2.drawString(text, startX + DOT_DIAMETER + DOT_GAP, textY);
        g2.dispose();
    }
}
